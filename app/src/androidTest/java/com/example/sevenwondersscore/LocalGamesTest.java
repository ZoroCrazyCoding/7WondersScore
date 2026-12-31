package com.example.sevenwondersscore;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Task;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static com.example.sevenwondersscore.GameArchive.CLASSIC;
import static com.example.sevenwondersscore.GameArchive.DUEL;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class LocalGamesTest {
    private final Context context = ApplicationProvider.getApplicationContext();
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();

    @Rule public TemporaryFolder folder = new TemporaryFolder(context.getCacheDir());

    private <T> Task<T> waitFor(Task<T> task) throws InterruptedException {
        CountDownLatch done = new CountDownLatch(1);
        task.addOnCompleteListener(Runnable::run, ignored -> done.countDown());
        assertTrue(done.await(10, TimeUnit.SECONDS));
        instrumentation.waitForIdleSync();
        return task;
    }

    @Test
    public void disabledByDefaultThenSavesAndDeletesOnlyWithinTheSelectedMode() throws Exception {
        File path = new File(folder.getRoot(), "game_results.json");
        LocalGames disk = new LocalGames(path);
        SharedPreferences settings = context.getSharedPreferences("test_storage", Context.MODE_PRIVATE);
        settings.edit().clear().commit();
        AtomicReference<GameStore> instance = new AtomicReference<>();
        instrumentation.runOnMainSync(() -> instance.set(new GameStore(context, disk, settings)));
        GameStore store = instance.get();
        // Queue a read after initialisation so the first load is delivered.
        waitFor(disk.load());
        GameResult duel = new GameResult(null, 42, DUEL, "Ada", "military", 2);
        GameResult classic = new GameResult(null, 43, CLASSIC, "Leo", "points", 3);
        AtomicReference<Task<?>> write = new AtomicReference<>();
        instrumentation.runOnMainSync(() -> {
            store.connectionChanged(R.string.db_unconfigured);
            assertNull(store.source.getValue());
            assertFalse(store.save(duel).isSuccessful());
            assertFalse(path.exists());
            store.setLocalEnabled(true);
            assertEquals(GameStore.LOCAL, store.source.getValue());
            write.set(store.save(duel));
        });
        assertTrue(waitFor(write.get()).isSuccessful());
        instrumentation.runOnMainSync(() -> {
            store.connectionChanged(R.string.db_offline);
            write.set(store.save(classic));
        });
        assertTrue(waitFor(write.get()).isSuccessful());
        GameArchive reopened = waitFor(new LocalGames(path).load()).getResult();
        assertEquals(2, reopened.size());
        assertEquals("military", reopened.games(DUEL).get(duel.gameId).victoryType);
        instrumentation.runOnMainSync(() -> {
            store.setLocalEnabled(false);
            assertFalse(store.delete(DUEL, duel.gameId, GameStore.LOCAL).isSuccessful());
            store.setLocalEnabled(true);
            assertFalse(store.delete(CLASSIC, null, "other-source").isSuccessful());
            write.set(store.delete(CLASSIC, null, GameStore.LOCAL));
        });
        assertTrue(waitFor(write.get()).isSuccessful());
        assertEquals(1, waitFor(disk.load()).getResult().size());
        instrumentation.runOnMainSync(() -> write.set(store.delete(DUEL, duel.gameId, GameStore.LOCAL)));
        assertTrue(waitFor(write.get()).isSuccessful());
        assertEquals(0, waitFor(disk.load()).getResult().size());
        settings.edit().clear().commit();
    }

    @Test
    public void unreadableArchiveIsNeverOverwrittenByAnEdit() throws Exception {
        File path = folder.newFile("game_results.json");
        try (FileOutputStream stream = new FileOutputStream(path)) {
            stream.write('{');
        }
        LocalGames disk = new LocalGames(path);
        assertFalse(waitFor(disk.load()).isSuccessful());
        assertFalse(waitFor(disk.update(archive -> archive.games(DUEL).clear())).isSuccessful());
        assertEquals(1, path.length());
    }
}
