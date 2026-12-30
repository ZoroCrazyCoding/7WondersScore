package com.example.sevenwondersscore;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.CheckBox;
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
public class PantheonTest {
    @Test
    public void pantheonIsOptInForEachGameAndBothRowsCount() {
        Context context = ApplicationProvider.getApplicationContext();
        SharedPreferences prefs = context.getSharedPreferences(Expansion.PREFERENCES, Context.MODE_PRIVATE);
        String key = Expansion.PANTHEON.name();
        boolean previous = prefs.getBoolean(key, false);
        prefs.edit().putBoolean(key, true).apply();
        Intent intent = new Intent(context, NewGameActivity.class).putExtra("gameType", "7wondersduel");
        try (ActivityScenario<NewGameActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(game -> {
                LinearLayout group = game.findViewById(R.id.expansionSetup);
                CheckBox option = (CheckBox) group.getChildAt(group.getChildCount() - 1);
                assertEquals("Pantheon", option.getText().toString());
                assertFalse(option.isChecked());
                option.performClick();
                LinearLayout names = game.findViewById(R.id.playerNames);
                TextView first = names.getChildAt(0).findViewById(R.id.playerName);
                TextView second = names.getChildAt(1).findViewById(R.id.playerName);
                first.setText("Ada");
                second.setText("Leo");
                game.findViewById(R.id.btnConfirmPlayers).performClick();
                assertEquals(9, game.scoreCells.length);
                game.scoreCells[3][0].setText("12");
                game.scoreCells[4][0].setText("4");
                game.scoreCells[8][0].setText("5");
            });
            scenario.recreate();
            scenario.onActivity(game -> {
                TableRow totals = (TableRow) game.tableMain.getChildAt(10);
                assertEquals("21", ((TextView) totals.getChildAt(1)).getText().toString());
                assertEquals("0", ((TextView) totals.getChildAt(2)).getText().toString());
                game.getOnBackPressedDispatcher().onBackPressed();
                LinearLayout group = game.findViewById(R.id.expansionSetup);
                CheckBox option = (CheckBox) group.getChildAt(group.getChildCount() - 1);
                assertTrue(option.isChecked());
                option.performClick();
                game.findViewById(R.id.btnConfirmPlayers).performClick();
                assertEquals(8, game.scoreCells.length);
            });
        } finally {
            prefs.edit().putBoolean(key, previous).apply();
        }
    }
}
