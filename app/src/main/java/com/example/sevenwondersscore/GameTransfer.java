package com.example.sevenwondersscore;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;
import com.google.gson.Gson;

import java.util.Objects;

import static com.example.sevenwondersscore.GameArchive.CLASSIC;
import static com.example.sevenwondersscore.GameArchive.DUEL;

/** One decision applies to a specific pair of local and online archives. */
final class GameTransfer {
    enum Choice { IF_EMPTY, MERGE, REPLACE, KEEP_ONLINE }

    final GameArchive local;
    final DataSnapshot online;

    GameTransfer(GameArchive local, DataSnapshot online) {
        this.local = local;
        this.online = online;
    }

    boolean hasOnlineGames() {
        return online.hasChild(CLASSIC) || online.hasChild(DUEL);
    }

    Task<Boolean> apply(Choice choice) {
        DatabaseReference root = online.getRef();
        if (choice == Choice.KEEP_ONLINE) {
            // Do not discard the device copy if the online archive disappeared.
            return root.get().continueWith(task -> {
                DataSnapshot current = task.getResult();
                return current.hasChild(CLASSIC) || current.hasChild(DUEL);
            });
        }

        TaskCompletionSource<Boolean> result = new TaskCompletionSource<>();
        root.runTransaction(new Transaction.Handler() {
            @Override
            public Transaction.Result doTransaction(MutableData current) {
                if (!update(current, choice)) return Transaction.abort();
                return Transaction.success(current);
            }

            @Override
            public void onComplete(DatabaseError error, boolean committed, DataSnapshot snapshot) {
                if (error != null) result.setException(error.toException());
                else result.setResult(committed);
            }
        }, false);
        return result.getTask();
    }

    // Firebase can retry this function with newer data. Never overwrite an
    // intervening save during automatic upload or after password confirmation.
    boolean update(MutableData current, Choice choice) {
        if (choice == Choice.KEEP_ONLINE) return false;
        if (choice == Choice.IF_EMPTY && (current.hasChild(CLASSIC) || current.hasChild(DUEL))) {
            return false;
        }
        // The first pass may see an empty client cache. The server checks its
        // hash and retries with the actual archive if it is nonempty.
        if (choice == Choice.REPLACE && current.hasChildren()
                && !Objects.equals(online.getValue(), current.getValue())) return false;
        for (String mode : new String[]{CLASSIC, DUEL}) {
            MutableData games = current.child(mode);
            if (choice == Choice.MERGE) {
                for (GameResult game : local.games(mode).values()) merge(games, game);
            } else {
                games.setValue(local.games(mode));
            }
        }
        return true;
    }

    private static void merge(MutableData games, GameResult game) {
        // Keep stable IDs across retries, including a previous successful upload
        // followed by a failed local cleanup. Preserve unrelated ID collisions.
        String id = game.gameId;
        if (!games.hasChild(id)) {
            games.child(id).setValue(game);
            return;
        }
        Gson gson = new Gson();
        GameResult copy = gson.fromJson(gson.toJson(game), GameResult.class);
        while (games.hasChild(copy.gameId)) {
            GameResult existing = games.child(copy.gameId).getValue(GameResult.class);
            if (gson.toJsonTree(copy).equals(gson.toJsonTree(existing))) return;
            copy.gameId += "-local";
        }
        games.child(copy.gameId).setValue(copy);
    }
}
