package com.example.sevenwondersscore;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import androidx.lifecycle.MutableLiveData;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.database.DatabaseReference;

import java.util.UUID;

final class GameStore {
    static final String LOCAL = "local";
    enum Sync { NONE, BUSY, CHOOSE, DEFERRED, FAILED, READ_ERROR }

    // A null source means saving is unavailable. Otherwise it identifies the
    // device or the specific Firebase URL that supplied the displayed results.
    final MutableLiveData<String> source = new MutableLiveData<>();
    final MutableLiveData<Sync> sync = new MutableLiveData<>(Sync.NONE);
    private final Context context;
    private final SharedPreferences preferences;
    private final LocalGames disk;
    private int connection = R.string.db_checking;
    private DatabaseReference remote;
    private GameArchive local;
    private GameTransfer pending;
    private GameTransfer uploading;
    private int localEdits;

    static GameStore get(Context context) {
        return ((ScoreApplication) context.getApplicationContext()).games;
    }

    GameStore(Context context) {
        this(context, new LocalGames(context),
                context.getSharedPreferences("game_storage", Context.MODE_PRIVATE));
    }

    GameStore(Context context, LocalGames disk, SharedPreferences preferences) {
        this.context = context;
        this.preferences = preferences;
        this.disk = disk;
        loadLocal();
    }

    boolean localEnabled() {
        return preferences.getBoolean("local", false);
    }

    void setLocalEnabled(boolean enabled) {
        preferences.edit().putBoolean("local", enabled).apply();
        publishSource();
    }

    void connectionChanged(int status) {
        connection = status;
        GameDatabase db = status == R.string.db_connected ? GameDatabase.current(context) : null;
        remote = db == null ? null : db.database.getReference("game_results");
        // A replaced Firebase client is closed and may never acknowledge its write.
        if (uploading != null && (status == R.string.db_unconfigured || (remote != null
                && remote.getDatabase() != uploading.online.getRef().getDatabase()))) {
            uploading = null;
        }
        pending = null;
        publishSource();
        checkForTransfer();
    }

    private void publishSource() {
        if (remote != null) source.setValue(remote.toString());
        else if (connection != R.string.db_checking && localEnabled() && local != null) {
            source.setValue(LOCAL);
        } else source.setValue(null);
    }

    int unavailableMessage() {
        if (connection == R.string.db_checking) return R.string.db_checking;
        if (localEnabled()) return sync.getValue() == Sync.READ_ERROR
                ? R.string.local_read_error : R.string.db_checking;
        if (connection == R.string.db_unconfigured) return R.string.db_setup_required;
        return connection;
    }

    GameHistory history(String mode) {
        return new GameHistory(this, mode);
    }

    GameArchive localGames() {
        return local;
    }

    DatabaseReference onlineGames(String mode) {
        return remote.child(mode);
    }

    Task<?> save(GameResult result) {
        if (remote != null) {
            DatabaseReference game = onlineGames(result.gameType).push();
            result.gameId = game.getKey();
            return game.setValue(result);
        }
        if (!LOCAL.equals(source.getValue())) return unavailable();
        result.gameId = UUID.randomUUID().toString();
        return editLocal(archive -> archive.games(result.gameType).put(result.gameId, result));
    }

    Task<?> delete(String mode, String gameId, String originalSource) {
        if (originalSource == null || !originalSource.equals(source.getValue())) return unavailable();
        if (remote != null) {
            DatabaseReference games = onlineGames(mode);
            return (gameId == null ? games : games.child(gameId)).removeValue();
        }
        return editLocal(archive -> {
            if (gameId == null) archive.games(mode).clear();
            else archive.games(mode).remove(gameId);
        });
    }

    private Task<Void> unavailable() {
        return Tasks.forException(new IllegalStateException(context.getString(R.string.storage_changed)));
    }

    private void loadLocal() {
        disk.load().addOnSuccessListener(this::localChanged)
                .addOnFailureListener(error -> {
                    sync.setValue(Sync.READ_ERROR);
                    publishSource();
                });
    }

    private Task<GameArchive> editLocal(LocalGames.Edit edit) {
        localEdits++;
        return disk.update(edit).addOnCompleteListener(task -> {
            localEdits--;
            if (task.isSuccessful()) localChanged(task.getResult());
            else checkForTransfer();
        });
    }

    private void localChanged(GameArchive archive) {
        local = archive;
        if (remote == null) publishSource();
        checkForTransfer();
    }

    void review() {
        if (local == null) loadLocal();
        else checkForTransfer();
    }

    private void checkForTransfer() {
        if (uploading != null || localEdits > 0 || local == null) return;
        pending = null;
        if (remote == null || local.size() == 0) {
            sync.setValue(Sync.NONE);
            return;
        }

        DatabaseReference target = remote;
        GameArchive snapshot = local;
        sync.setValue(Sync.BUSY);
        target.get().addOnCompleteListener(task -> {
            if (target != remote || snapshot != local) return;
            if (!task.isSuccessful()) {
                transferFailed();
                return;
            }
            pending = new GameTransfer(snapshot, task.getResult());
            if (pending.hasOnlineGames()) sync.setValue(Sync.CHOOSE);
            else resolve(pending, GameTransfer.Choice.IF_EMPTY);
        });
    }

    GameTransfer takePrompt() {
        if (sync.getValue() != Sync.CHOOSE) return null;
        sync.setValue(Sync.DEFERRED);
        return pending;
    }

    void resolve(GameTransfer transfer, GameTransfer.Choice choice) {
        if (transfer == null || transfer != pending || uploading != null) {
            Toast.makeText(context, R.string.storage_changed, Toast.LENGTH_LONG).show();
            return;
        }
        pending = null;
        DatabaseReference target = remote;
        uploading = transfer;
        sync.setValue(Sync.BUSY);
        transfer.apply(choice).addOnCompleteListener(task -> {
            if (uploading != transfer) return;
            uploading = null;
            if (!task.isSuccessful() || !Boolean.TRUE.equals(task.getResult())
                    || (choice == GameTransfer.Choice.KEEP_ONLINE && target != remote)) {
                if (target != remote || (task.isSuccessful() && choice != GameTransfer.Choice.KEEP_ONLINE)) {
                    checkForTransfer();
                } else transferFailed();
                return;
            }
            localEdits++;
            disk.update(archive -> archive.remove(transfer.local)).addOnCompleteListener(cleanup -> {
                localEdits--;
                if (cleanup.isSuccessful()) {
                    localChanged(cleanup.getResult());
                    Toast.makeText(context, choice == GameTransfer.Choice.KEEP_ONLINE
                            ? R.string.local_discarded : R.string.local_uploaded, Toast.LENGTH_SHORT).show();
                } else {
                    transferFailed();
                }
            });
        });
    }

    private void transferFailed() {
        sync.setValue(Sync.FAILED);
        Toast.makeText(context, R.string.sync_failed, Toast.LENGTH_LONG).show();
    }
}
