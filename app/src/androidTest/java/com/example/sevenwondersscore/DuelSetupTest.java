package com.example.sevenwondersscore;

import android.content.Intent;
import android.view.View;
import android.widget.AutoCompleteTextView;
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
public class DuelSetupTest {
    @Test
    public void duelRequiresTwoNamesAndKeepsTheScoreSheetOnRecreation() {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), NewGameActivity.class)
                .putExtra("gameType", "7wondersduel");
        try (ActivityScenario<NewGameActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(game -> {
                assertEquals(View.GONE, game.findViewById(R.id.playerCountRow).getVisibility());
                assertTrue(game.findViewById(R.id.expansionSetup).isShown());
                LinearLayout players = game.findViewById(R.id.playerNames);
                assertEquals(2, players.getChildCount());
                AutoCompleteTextView first = players.getChildAt(0).findViewById(R.id.playerName);
                AutoCompleteTextView second = players.getChildAt(1).findViewById(R.id.playerName);
                first.setText("  anna-maria ");
                game.findViewById(R.id.btnConfirmPlayers).performClick();
                assertNotNull(second.getError());
                assertEquals(0, game.tableMain.getChildCount());

                second.setText("luca d'angelo");
                game.findViewById(R.id.btnConfirmPlayers).performClick();
                TableRow header = (TableRow) game.tableMain.getChildAt(0);
                assertEquals("Anna-Maria", ((TextView) header.getChildAt(1)).getText().toString());
                assertEquals("Luca D'Angelo", ((TextView) header.getChildAt(2)).getText().toString());
                assertEquals(8, game.scoreCells.length);
                game.scoreCells[0][1].setText("12");
                game.duelCheckboxes.get(1).performClick();
            });

            scenario.recreate();
            scenario.onActivity(game -> {
                assertEquals("12", game.scoreCells[0][1].getText().toString());
                assertTrue(game.duelCheckboxes.get(1).isChecked());
                game.getOnBackPressedDispatcher().onBackPressed();
                assertTrue(game.playerSetup.isShown());
                LinearLayout players = game.findViewById(R.id.playerNames);
                TextView first = players.getChildAt(0).findViewById(R.id.playerName);
                assertEquals("Anna-Maria", first.getText().toString());
            });
        }
    }
}
