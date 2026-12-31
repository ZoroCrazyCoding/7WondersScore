package com.example.sevenwondersscore;

import android.content.Intent;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.matcher.RootMatchers.isPlatformPopup;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static androidx.test.espresso.matcher.ViewMatchers.withHint;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class PlayerNameDropdownTest {
    @Test
    public void classicCanChooseFromAnEmptyField() {
        chooseSavedName("7wonders");
    }

    @Test
    public void duelCanChooseFromAnEmptyField() {
        chooseSavedName("7wondersduel");
    }

    @Test
    public void arrowReopensAllNamesAfterChoosingATypedSuggestion() {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), NewGameActivity.class)
                .putExtra("gameType", "7wondersduel");
        try (ActivityScenario<NewGameActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(game -> game.refreshSuggestions(Arrays.asList("Ada", "Zoe")));
            onView(withHint("Player 1")).perform(click(), typeText("Ad"));
            scenario.onActivity(game -> {
                LinearLayout rows = game.findViewById(R.id.playerNames);
                AutoCompleteTextView field = rows.getChildAt(0).findViewById(R.id.playerName);
                assertEquals(1, field.getAdapter().getCount());
                assertEquals("Ada", field.getAdapter().getItem(0));
            });
            onData(is("Ada")).inRoot(isPlatformPopup()).perform(click());
            onView(withContentDescription("Show saved names for player 1")).perform(click());
            scenario.onActivity(game -> {
                LinearLayout rows = game.findViewById(R.id.playerNames);
                View row = rows.getChildAt(0);
                AutoCompleteTextView field = row.findViewById(R.id.playerName);
                assertEquals("Ada", field.getText().toString());
            });
            onData(is("Zoe")).inRoot(isPlatformPopup()).perform(click());
            scenario.onActivity(game -> {
                LinearLayout rows = game.findViewById(R.id.playerNames);
                AutoCompleteTextView field = rows.getChildAt(0).findViewById(R.id.playerName);
                assertEquals("Zoe", field.getText().toString());
            });
        }
    }

    private void chooseSavedName(String gameType) {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), NewGameActivity.class)
                .putExtra("gameType", gameType);
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= 50; i++) names.add("Name " + i);
        names.add("Zoe");

        try (ActivityScenario<NewGameActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(game -> {
                LinearLayout rows = game.findViewById(R.id.playerNames);
                if (!game.isDuel) {
                    ((EditText) game.findViewById(R.id.etNumPlayers)).setText("3");
                    assertEquals(View.GONE, rows.getChildAt(3).getVisibility());
                }
                View arrow = rows.getChildAt(1).findViewById(R.id.btnSavedNames);
                game.refreshSuggestions(Collections.emptyList());
                assertFalse(arrow.isEnabled());
                game.refreshSuggestions(names);
                assertTrue(arrow.isShown());
                assertTrue(arrow.isEnabled());
            });

            // Tap the arrow before any name field has been touched or filled in.
            onView(withContentDescription("Show saved names for player 2")).perform(click());
            onData(is("Zoe")).inRoot(isPlatformPopup()).perform(click());
            scenario.onActivity(game -> {
                LinearLayout rows = game.findViewById(R.id.playerNames);
                AutoCompleteTextView first = rows.getChildAt(0).findViewById(R.id.playerName);
                AutoCompleteTextView second = rows.getChildAt(1).findViewById(R.id.playerName);
                assertEquals("", first.getText().toString());
                assertEquals("Zoe", second.getText().toString());
            });
        }
    }
}
