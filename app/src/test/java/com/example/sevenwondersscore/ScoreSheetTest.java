package com.example.sevenwondersscore;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static com.example.sevenwondersscore.ScoreSheet.Category.*;
import static org.junit.Assert.*;

public class ScoreSheetTest {
    @Test
    public void baseGamesKeepTheirOriginalCategoriesAndStorageOrder() {
        assertEquals(Arrays.asList(WONDERS, COINS, MILITARY, BLUE, ORANGE, GREEN, GUILDS),
                ScoreSheet.forGame(false, Collections.singletonList("Pantheon")).rows);
        assertEquals(Arrays.asList(BLUE, GREEN, YELLOW, GUILDS, WONDERS, PROGRESS, COINS, MILITARY),
                ScoreSheet.forGame(true, null).rows);
        GameResult.PlayerResult player = ScoreSheet.DUEL.playerResult("Anna",
                new int[]{1, 2, 3, 4, 5, 6, 7, 8});
        assertEquals(Arrays.asList(1, 2, 3, 4, 5, 6, 7, 8), player.categoryScores);
        assertEquals(36, player.totalScore);
        assertNull(player.grandTemples);
        assertNull(player.divinities);
    }

    @Test
    public void pantheonReplacesGuildsAndKeepsLaterScoresInTheirOriginalSlots() {
        ScoreSheet sheet = ScoreSheet.forGame(true, Collections.singletonList("Pantheon"));
        assertEquals(Arrays.asList(BLUE, GREEN, YELLOW, GRAND_TEMPLES, DIVINITIES,
                WONDERS, PROGRESS, COINS, MILITARY), sheet.rows);
        int[] scores = {1, 2, 3, 12, 9, 4, 5, 6, 7};
        GameResult.PlayerResult player = sheet.playerResult("Anna", scores);
        assertEquals(49, player.totalScore);
        assertEquals(Arrays.asList(1, 2, 3, 0, 4, 5, 6, 7), player.categoryScores);
        assertEquals(Integer.valueOf(12), player.grandTemples);
        assertEquals(Integer.valueOf(9), player.divinities);
        for (int i = 0; i < scores.length; i++) {
            assertEquals(scores[i], sheet.points(player, sheet.rows.get(i)));
        }
    }

    @Test
    public void expansionsAreReadFromEachGameAndCanBeCombined() {
        GameResult result = new GameResult();
        assertEquals("", result.expansionLabel());
        assertSame(ScoreSheet.DUEL, ScoreSheet.forGame(true, result.expansions));
        result.expansions = Arrays.asList("Pantheon", "Agora");
        assertEquals("Pantheon + Agora", result.expansionLabel());
        assertSame(ScoreSheet.PANTHEON, ScoreSheet.forGame(true, result.expansions));
    }

    @Test
    public void missingScoresAndSupremacyGamesCanBeDisplayed() {
        GameResult.PlayerResult old = new GameResult.PlayerResult("Luca", 3, Arrays.asList(3, null));
        assertEquals(3, ScoreSheet.DUEL.points(old, BLUE));
        assertEquals(0, ScoreSheet.DUEL.points(old, GREEN));
        assertEquals(0, ScoreSheet.DUEL.points(old, MILITARY));
        GameResult.PlayerResult player = ScoreSheet.PANTHEON.playerResult("Luca", new int[9]);
        assertEquals(0, player.totalScore);
        assertEquals(Integer.valueOf(0), player.grandTemples);
        assertEquals(Integer.valueOf(0), player.divinities);
    }
}
