package com.example.sevenwondersscore;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/** A single mode's results, observed only while the screen is active. */
final class GameHistory extends LiveData<GameHistory.Page> {
    static final class Page {
        final String source;
        final int message;
        final List<GameResult> games = new ArrayList<>();

        Page(String source, int message) {
            this.source = source;
            this.message = message;
        }
    }

    private final GameStore store;
    private final String mode;
    private final Observer<String> sourceObserver = this::refresh;
    private DatabaseReference reference;
    private ValueEventListener listener;

    GameHistory(GameStore store, String mode) {
        this.store = store;
        this.mode = mode;
    }

    @Override
    protected void onActive() {
        store.source.observeForever(sourceObserver);
    }

    @Override
    protected void onInactive() {
        store.source.removeObserver(sourceObserver);
        detach();
    }

    private void detach() {
        if (listener != null) reference.removeEventListener(listener);
        listener = null;
        reference = null;
    }

    private void refresh(String source) {
        detach();
        if (source == null) {
            setValue(new Page(null, store.unavailableMessage()));
        } else if (GameStore.LOCAL.equals(source)) {
            Page page = new Page(source, 0);
            page.games.addAll(store.localGames().games(mode).values());
            setValue(page);
        } else {
            setValue(new Page(null, R.string.db_checking));
            reference = store.onlineGames(mode);
            listener = new ValueEventListener() {
                @Override
                public void onDataChange(DataSnapshot snapshot) {
                    if (listener != this) return;
                    Page page = new Page(source, 0);
                    try {
                        for (DataSnapshot entry : snapshot.getChildren()) {
                            GameResult game = entry.getValue(GameResult.class);
                            if (game != null) {
                                game.gameId = entry.getKey();
                                page.games.add(game);
                            }
                        }
                    } catch (DatabaseException error) {
                        setValue(new Page(null, R.string.db_check_failed));
                        return;
                    }
                    setValue(page);
                }

                @Override
                public void onCancelled(DatabaseError error) {
                    if (listener == this) setValue(new Page(null, R.string.db_denied));
                }
            };
            reference.addValueEventListener(listener);
        }
    }
}
