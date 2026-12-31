package com.example.sevenwondersscore;

import android.content.Intent;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ScoreSymbolTest {
    @Test
    public void classicScoreEntryShowsTheSameIconOnBothSides() {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), NewGameActivity.class)
                .putExtra("gameType", "7wonders");
        try (ActivityScenario<NewGameActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(game -> {
                ((TextView) game.findViewById(R.id.etNumPlayers)).setText("3");
                LinearLayout players = game.findViewById(R.id.playerNames);
                for (int i = 0; i < 3; i++) {
                    TextView name = players.getChildAt(i).findViewById(R.id.playerName);
                    name.setText("Player " + (i + 1));
                }
                game.findViewById(R.id.btnConfirmPlayers).performClick();
                int[] icons = {R.drawable.score_classic_wonders, R.drawable.score_classic_coins,
                        R.drawable.score_classic_military, R.drawable.score_classic_civilian,
                        R.drawable.score_classic_commercial, R.drawable.score_classic_scientific,
                        R.drawable.score_classic_guilds};
                for (int i = 0; i < icons.length; i++) {
                    TableRow row = (TableRow) game.tableMain.getChildAt(i + 1);
                    assertIcon(row.getChildAt(0), icons[i]);
                    assertIcon(row.getChildAt(4), icons[i]);
                }
            });
        }
    }

    @Test
    public void savedDuelUsesItsOwnCardsAndTokensWithOrWithoutPantheon() {
        checkDuel(false, R.drawable.score_duel_civilian, R.drawable.score_duel_scientific,
                R.drawable.score_duel_commercial, R.drawable.score_duel_guilds,
                R.drawable.score_duel_wonders, R.drawable.score_duel_progress,
                R.drawable.score_duel_coins, R.drawable.score_duel_military);
        checkDuel(true, R.drawable.score_duel_civilian, R.drawable.score_duel_scientific,
                R.drawable.score_duel_commercial, R.drawable.score_duel_grand_temples,
                R.drawable.score_duel_divinities, R.drawable.score_duel_wonders,
                R.drawable.score_duel_progress, R.drawable.score_duel_coins,
                R.drawable.score_duel_military);
    }

    private void checkDuel(boolean pantheon, int... icons) {
        GameResult result = new GameResult("test", 0, "7wondersduel", "Ada", "points", 2);
        if (pantheon) result.expansions.add("Pantheon");
        ScoreSheet sheet = ScoreSheet.forGame(true, result.expansions);
        result.players.add(sheet.playerResult("Ada", new int[icons.length]));
        result.players.add(sheet.playerResult("Leo", new int[icons.length]));
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), GameDetailActivity.class)
                .putExtra("gameType", result.gameType).putExtra("gameResult", result);
        try (ActivityScenario<GameDetailActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(game -> {
                // Each category row in the detail table is followed by a divider.
                for (int i = 0; i < icons.length; i++) {
                    TableRow row = (TableRow) game.tableDetail.getChildAt(1 + 2 * i);
                    assertIcon(row.getChildAt(0), icons[i]);
                }
            });
        }
    }

    private static void assertIcon(View view, int expectedId) {
        assertTrue(view instanceof ImageView);
        ImageView icon = (ImageView) view;
        BitmapDrawable expected = (BitmapDrawable) view.getContext().getDrawable(expectedId);
        BitmapDrawable actual = (BitmapDrawable) icon.getDrawable();
        assertTrue(view.getResources().getResourceEntryName(expectedId),
                expected.getBitmap().sameAs(actual.getBitmap()));
        assertFalse(icon.getContentDescription().toString().isEmpty());
    }
}
