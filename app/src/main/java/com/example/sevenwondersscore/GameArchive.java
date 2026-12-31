package com.example.sevenwondersscore;

import com.google.gson.annotations.SerializedName;

import java.util.LinkedHashMap;
import java.util.Map;

final class GameArchive {
    static final String CLASSIC = "7wonders";
    static final String DUEL = "7wondersduel";

    @SerializedName(CLASSIC)
    private final Map<String, GameResult> classic = new LinkedHashMap<>();
    @SerializedName(DUEL)
    private final Map<String, GameResult> duel = new LinkedHashMap<>();

    Map<String, GameResult> games(String mode) {
        if (DUEL.equals(mode)) return duel;
        if (CLASSIC.equals(mode)) return classic;
        throw new IllegalArgumentException("Invalid game mode");
    }

    int size() {
        return classic.size() + duel.size();
    }

    boolean valid() {
        for (String mode : new String[]{CLASSIC, DUEL}) {
            if (games(mode) == null) return false;
            for (Map.Entry<String, GameResult> entry : games(mode).entrySet()) {
                GameResult game = entry.getValue();
                if (game == null || !mode.equals(game.gameType) || !entry.getKey().equals(game.gameId)
                        || !game.gameId.matches("[a-zA-Z0-9_-]+") || game.players == null
                        || game.players.contains(null)) return false;
            }
        }
        return true;
    }

    // Only remove the games included in this upload. More games can have been
    // saved offline while Firebase was acknowledging the write.
    void remove(GameArchive uploaded) {
        classic.keySet().removeAll(uploaded.classic.keySet());
        duel.keySet().removeAll(uploaded.duel.keySet());
    }
}
