package com.example.sevenwondersscore;

import android.content.Context;
import android.os.Build;
import android.system.ErrnoException;
import android.system.Os;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.gson.Gson;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class LocalGames {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private final File file;
    private final Gson gson = new Gson();

    LocalGames(Context context) {
        this(new File(context.getNoBackupFilesDir(), "game_results.json"));
    }

    LocalGames(File path) {
        file = path;
    }

    Task<GameArchive> load() {
        return Tasks.call(IO, this::read);
    }

    private GameArchive read() throws IOException {
        try (Reader input = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            GameArchive archive = gson.fromJson(input, GameArchive.class);
            if (archive == null || !archive.valid()) throw new IOException("Invalid game archive");
            return archive;
        } catch (FileNotFoundException e) {
            if (file.exists()) throw e;
            return new GameArchive();
        }
    }

    interface Edit {
        void apply(GameArchive archive);
    }

    // All reads, edits and atomic replacements share a single queue. A failed
    // read must never be treated as permission to overwrite the previous file.
    Task<GameArchive> update(Edit edit) {
        return Tasks.call(IO, () -> {
            GameArchive archive = read();
            edit.apply(archive);
            if (!archive.valid()) throw new IOException("Invalid game archive");
            byte[] data = gson.toJson(archive).getBytes(StandardCharsets.UTF_8);
            File temp = new File(file.getParentFile(), file.getName() + ".tmp");
            try {
                try (FileOutputStream out = new FileOutputStream(temp)) {
                    out.write(data);
                    out.getFD().sync();
                }
                // Both paths are in the same private directory. Report success
                // only when the atomic replacement itself has succeeded.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE,
                            StandardCopyOption.REPLACE_EXISTING);
                } else {
                    Os.rename(temp.getPath(), file.getPath());
                }
            } catch (ErrnoException error) {
                throw new IOException(error);
            } finally {
                if (temp.exists()) temp.delete();
            }
            return archive;
        });
    }
}
