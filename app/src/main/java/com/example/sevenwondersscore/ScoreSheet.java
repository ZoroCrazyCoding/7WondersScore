package com.example.sevenwondersscore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.example.sevenwondersscore.ScoreSheet.Category.*;

enum ScoreSheet {
    CLASSIC(WONDERS, COINS, MILITARY, BLUE, ORANGE, GREEN, GUILDS),
    DUEL(BLUE, GREEN, YELLOW, GUILDS, WONDERS, PROGRESS, COINS, MILITARY),
    PANTHEON(BLUE, GREEN, YELLOW, GRAND_TEMPLES, DIVINITIES, WONDERS, PROGRESS, COINS, MILITARY);

    enum Category {
        WONDERS("⛰"), COINS("🪙"), MILITARY("⚔️"), BLUE("🟦"), ORANGE("🟧"), GREEN("🟩"),
        GUILDS("🟪"), YELLOW("🟨"), PROGRESS("🟢"), GRAND_TEMPLES(null), DIVINITIES(null);

        final String symbol;

        Category(String symbol) {
            this.symbol = symbol;
        }
    }

    final List<Category> rows;

    ScoreSheet(Category... rows) {
        this.rows = Collections.unmodifiableList(Arrays.asList(rows));
    }

    static ScoreSheet forGame(boolean duel, List<String> expansions) {
        if (!duel) return CLASSIC;
        return expansions != null && expansions.contains(Expansion.PANTHEON.label) ? PANTHEON : DUEL;
    }

    // Keep the original Firebase positions. Pantheon leaves the Guilds slot at zero
    // and stores its two extra scores separately, including when either score is zero.
    private List<Category> baseRows() {
        return this == PANTHEON ? DUEL.rows : rows;
    }

    GameResult.PlayerResult playerResult(String name, int[] scores) {
        if (scores.length != rows.size()) throw new IllegalArgumentException("Invalid score count");
        List<Integer> baseScores = new ArrayList<>(Collections.nCopies(baseRows().size(), 0));
        GameResult.PlayerResult player = new GameResult.PlayerResult(name, 0, baseScores);
        for (int i = 0; i < scores.length; i++) {
            Category category = rows.get(i);
            int points = scores[i];
            if (category == GRAND_TEMPLES) player.grandTemples = points;
            else if (category == DIVINITIES) player.divinities = points;
            else baseScores.set(baseRows().indexOf(category), points);
            player.totalScore += points;
        }
        return player;
    }

    int points(GameResult.PlayerResult player, Category category) {
        Integer score;
        if (category == GRAND_TEMPLES) score = player.grandTemples;
        else if (category == DIVINITIES) score = player.divinities;
        else {
            int index = baseRows().indexOf(category);
            List<Integer> scores = player.getCategoryScores();
            if (scores == null || index < 0 || index >= scores.size()) return 0;
            score = scores.get(index);
        }
        return score == null ? 0 : score;
    }
}
