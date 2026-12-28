package com.example.sevenwondersscore;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

final class PlayerNameStore {
    private final Context app;
    private final DatabaseReference namesRef;
    private final DatabaseReference resultsRef;
    private final PlayerNames names = new PlayerNames();

    PlayerNameStore(Context context, DatabaseReference resultsRef) {
        app = context.getApplicationContext();
        this.resultsRef = resultsRef;
        namesRef = resultsRef.getRoot().child("player_names/7wonders");
    }

    List<String> suggestions() {
        return names.sorted();
    }

    void load(Runnable onChanged) {
        namesRef.get().addOnSuccessListener(snapshot -> {
            List<String> saved = new ArrayList<>();
            for (DataSnapshot entry : snapshot.child("entries").getChildren()) {
                Object value = entry.getValue();
                if (value instanceof String) saved.add((String) value);
            }
            names.addAll(saved);
            onChanged.run();
            if (!snapshot.hasChild("historyImported")) importPreviousPlayers(onChanged);
        }).addOnFailureListener(this::onLoadFailed);
    }

    // Import pre-existing games once, without modifying their results.
    private void importPreviousPlayers(Runnable onChanged) {
        resultsRef.get().addOnSuccessListener(results -> {
            List<String> previous = new ArrayList<>();
            for (DataSnapshot game : results.getChildren()) {
                for (DataSnapshot player : game.child("players").getChildren()) {
                    Object name = player.child("name").getValue();
                    if (name instanceof String) previous.add((String) name);
                }
            }
            Map<String, Object> updates = names.addAll(previous);
            updates.put("historyImported", true);
            write(updates);
            onChanged.run();
        }).addOnFailureListener(this::onLoadFailed);
    }

    void save(String[] players) {
        write(names.addAll(Arrays.asList(players)));
    }

    private void write(Map<String, Object> updates) {
        if (updates.isEmpty()) return;
        namesRef.updateChildren(updates).addOnFailureListener(error -> {
            names.discard(updates);
            Log.e("PlayerNameStore", "Error saving player names", error);
            Toast.makeText(app, R.string.player_names_save_error, Toast.LENGTH_SHORT).show();
        });
    }

    private void onLoadFailed(Exception error) {
        Log.e("PlayerNameStore", "Error loading player names", error);
        Toast.makeText(app, R.string.player_names_load_error, Toast.LENGTH_SHORT).show();
    }
}
