package com.example.sevenwondersscore;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import android.graphics.Color;
import android.util.Log;

import androidx.lifecycle.Observer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class NewGameActivity extends AppCompatActivity {

    TableLayout tableMain;
    LinearLayout layoutContainer, playerSetup;
    private final ArrayList<String> selectedExpansions = new ArrayList<>();
    private LinearLayout nameRows;
    private AutoCompleteTextView[] nameFields;
    private ListPopupWindow savedNamesPopup;
    private EditText[] playerHeaders;
    private GameHistory namesListener;
    EditText[][] scoreCells;
    Button btnFinished;
    int numPlayers;
    boolean isDuel = false;
    String gameType;

    List<CheckBox> duelCheckboxes = new ArrayList<>();
    private GameStore store;

    private ScoreSheet sheet;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.new_game_activity);
        SyncPrompt.bind(this);

        // Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if(getSupportActionBar()!=null){
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        if (toolbar.getNavigationIcon() != null) toolbar.getNavigationIcon().setTint(Color.parseColor("#FFD700"));
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        layoutContainer = findViewById(R.id.layoutContainer);
        playerSetup = findViewById(R.id.playerSetup);
        tableMain = findViewById(R.id.tableMain);

        gameType = getIntent().getStringExtra("gameType");
        if (gameType == null) gameType = GameArchive.CLASSIC;
        isDuel = "7wondersduel".equals(gameType);

        Log.d("FirebaseResults", "=== NewGameActivity onCreate ===");
        Log.d("FirebaseResults", "Game Type received: " + gameType);
        Log.d("FirebaseResults", "Is Duel: " + isDuel);

        store = GameStore.get(this);
        setupExpansions(savedInstanceState);
        setupPlayerFields(savedInstanceState);

        if (savedInstanceState != null && savedInstanceState.containsKey("scoreNames")) {
            showScores(savedInstanceState.getStringArray("scoreNames"));
            for (int i = 0; i < scoreCells.length; i++) {
                String[] row = savedInstanceState.getStringArray("scores" + i);
                for (int j = 0; j < numPlayers; j++) scoreCells[i][j].setText(row[j]);
            }
            int victory = savedInstanceState.getInt("supremacy", -1);
            if (victory >= 0) duelCheckboxes.get(victory).setChecked(true);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (playerSetup.getVisibility() == View.VISIBLE) listenForPlayerNames();
    }

    @Override
    protected void onStop() {
        stopListeningForPlayerNames();
        super.onStop();
    }

    private void listenForPlayerNames() {
        namesListener = store.history(gameType);
        namesListener.observe(this, page -> {
            List<String> saved = new ArrayList<>();
            for (GameResult game : page.games) {
                if (game.players == null) continue;
                for (GameResult.PlayerResult player : game.players) {
                    if (player != null && player.name != null) saved.add(player.name);
                }
            }
            refreshSuggestions(PlayerNames.suggestions(saved));
        });
    }

    private void stopListeningForPlayerNames() {
        savedNamesPopup.dismiss();
        if (namesListener == null) return;
        namesListener.removeObservers(this);
        namesListener = null;
        refreshSuggestions(Collections.emptyList());
    }

    private void setupExpansions(Bundle state) {
        LinearLayout group = findViewById(R.id.expansionSetup);
        SharedPreferences preferences = getSharedPreferences(Expansion.PREFERENCES, MODE_PRIVATE);
        List<String> draft = state == null ? null : state.getStringArrayList("selectedExpansions");
        for (Expansion expansion : Expansion.values()) {
            if (!expansion.availableFor(isDuel, preferences.getBoolean(expansion.name(), false))) continue;
            CheckBox option = (CheckBox) getLayoutInflater().inflate(R.layout.expansion_option, group, false);
            option.setText(expansion.label);
            option.setOnCheckedChangeListener((button, checked) -> {
                if (checked) selectedExpansions.add(expansion.label);
                else selectedExpansions.remove(expansion.label);
            });
            option.setChecked(draft != null && draft.contains(expansion.label));
            group.addView(option);
            group.setVisibility(View.VISIBLE);
        }
        if (isDuel && group.getVisibility() == View.GONE) {
            group.setVisibility(View.VISIBLE);
            findViewById(R.id.noExpansions).setVisibility(View.VISIBLE);
        }
    }

    private void setupPlayerFields(Bundle state) {
        nameRows = findViewById(R.id.playerNames);
        savedNamesPopup = new ListPopupWindow(this);
        savedNamesPopup.setModal(true);
        savedNamesPopup.setBackgroundDrawable(getDrawable(R.color.dark_card));
        String[] drafts = state == null ? null : state.getStringArray("playerNames");
        nameFields = new AutoCompleteTextView[isDuel ? 2 : 7];
        for (int i = 0; i < nameFields.length; i++) {
            View row = getLayoutInflater().inflate(R.layout.player_name_input, nameRows, false);
            AutoCompleteTextView field = row.findViewById(R.id.playerName);
            field.setHint(getString(R.string.player_number, i + 1));
            View arrow = row.findViewById(R.id.btnSavedNames);
            arrow.setContentDescription(getString(R.string.show_saved_names, i + 1));
            arrow.setOnClickListener(v -> showSavedNames(row, field));
            row.setVisibility(isDuel ? View.VISIBLE : View.GONE);
            if (drafts != null) field.setText(drafts[i], false);
            nameRows.addView(row);
            nameFields[i] = field;
        }
        refreshSuggestions(Collections.emptyList());

        findViewById(R.id.btnConfirmPlayers).setOnClickListener(v -> confirmPlayers());
        if (isDuel) {
            numPlayers = nameFields.length;
            findViewById(R.id.playerCountRow).setVisibility(View.GONE);
            findViewById(R.id.playersHeading).setVisibility(View.VISIBLE);
            return;
        }

        EditText count = findViewById(R.id.etNumPlayers);
        count.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override public void afterTextChanged(Editable text) {
                int value = text.length() == 1 ? Character.digit(text.charAt(0), 10) : 0;
                numPlayers = value >= 3 && value <= nameFields.length ? value : 0;
                for (int i = 0; i < nameFields.length; i++) {
                    nameRows.getChildAt(i).setVisibility(i < numPlayers ? View.VISIBLE : View.GONE);
                }
            }
        });
    }

    private static String[] texts(EditText[] fields) {
        String[] values = new String[fields.length];
        for (int i = 0; i < fields.length; i++) values[i] = fields[i].getText().toString();
        return values;
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putStringArrayList("selectedExpansions", new ArrayList<>(selectedExpansions));
        state.putStringArray("playerNames", texts(nameFields));
        if (playerSetup.getVisibility() == View.GONE) {
            state.putStringArray("scoreNames", texts(playerHeaders));
            for (int i = 0; i < scoreCells.length; i++) {
                state.putStringArray("scores" + i, texts(scoreCells[i]));
            }
            for (int i = 0; i < duelCheckboxes.size(); i++) {
                if (duelCheckboxes.get(i).isChecked()) state.putInt("supremacy", i);
            }
        }
        super.onSaveInstanceState(state);
    }

    private void confirmPlayers() {
        if (numPlayers == 0) {
            Toast.makeText(this, R.string.invalid_player_count, Toast.LENGTH_SHORT).show();
            return;
        }
        String[] names = new String[numPlayers];
        for (int i = 0; i < numPlayers; i++) {
            names[i] = PlayerNames.normalize(nameFields[i].getText().toString());
            if (names[i].isEmpty()) {
                nameFields[i].requestFocus();
                nameFields[i].setError(getString(R.string.missing_player_names));
                return;
            }
        }
        showScores(names);
    }

    private void showScores(String[] names) {
        numPlayers = names.length;
        stopListeningForPlayerNames();
        playerSetup.setVisibility(View.GONE);
        createTable(names);
        setupFinishedButton();
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                remove();
                returnToPlayerSetup();
            }
        });
    }

    private void showSavedNames(View row, AutoCompleteTextView field) {
        // The autocomplete popup can close below its typing threshold, even after showDropDown().
        for (AutoCompleteTextView input : nameFields) input.dismissDropDown();
        savedNamesPopup.setAnchorView(row);
        savedNamesPopup.setOnItemClickListener((parent, view, position, id) -> {
            String name = (String) parent.getItemAtPosition(position);
            field.setText(name, false);
            field.setSelection(name.length());
            savedNamesPopup.dismiss();
        });
        savedNamesPopup.show();
    }

    void refreshSuggestions(List<String> names) {
        if (names.isEmpty()) savedNamesPopup.dismiss();
        savedNamesPopup.setAdapter(new ArrayAdapter<>(this, R.layout.player_name_option, names));
        for (int i = 0; i < nameFields.length; i++) {
            AutoCompleteTextView field = nameFields[i];
            View arrow = nameRows.getChildAt(i).findViewById(R.id.btnSavedNames);
            arrow.setEnabled(!names.isEmpty());
            arrow.setAlpha(names.isEmpty() ? 0.4f : 1f);
            if (names.isEmpty()) {
                field.dismissDropDown();
                field.setOnClickListener(null);
                field.setAdapter(null);
                continue;
            }

            // Each field needs its own filter, even though the source list is shared.
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.player_name_option, names);
            field.setAdapter(adapter);
            // Tapping the text still reopens suggestions for editing an existing name.
            field.setOnClickListener(v -> adapter.getFilter().filter(null, count -> {
                if (count > 0 && field.hasFocus() && field.isShown()
                        && field.getAdapter() == adapter && !savedNamesPopup.isShowing()) {
                    field.showDropDown();
                }
            }));
            if (field.hasFocus() && field.length() > 0) {
                adapter.getFilter().filter(field.getText(), field);
            }
        }
    }

    private void returnToPlayerSetup() {
        for (int i = 0; i < numPlayers; i++) {
            nameFields[i].setText(playerHeaders[i].getText(), false);
        }
        tableMain.removeAllViews();
        layoutContainer.removeView(btnFinished);
        playerSetup.setVisibility(View.VISIBLE);
        listenForPlayerNames();
    }

    private void createTable(String[] names) {
        tableMain.removeAllViews();
        duelCheckboxes.clear();

        sheet = ScoreSheet.forGame(isDuel, selectedExpansions);
        int rows = sheet.rows.size();
        scoreCells = new EditText[rows][numPlayers];
        playerHeaders = new EditText[numPlayers];

        // Header
        TableRow headerRow = new TableRow(this);
        headerRow.setBackgroundColor(Color.parseColor("#2C2C2C"));
        headerRow.setPadding(0, 16, 0, 16);
        headerRow.setGravity(Gravity.CENTER);

        TextView tvHeaderSymbol = new TextView(this);
        tvHeaderSymbol.setText("Category");
        tvHeaderSymbol.setGravity(Gravity.CENTER);
        tvHeaderSymbol.setPadding(16, 8, 16, 8);
        tvHeaderSymbol.setTypeface(null, android.graphics.Typeface.BOLD);
        tvHeaderSymbol.setTextSize(16);
        tvHeaderSymbol.setTextColor(Color.parseColor("#FFD700"));
        headerRow.addView(tvHeaderSymbol);

        for(int j=0;j<numPlayers;j++){
            EditText etName = new EditText(this);
            etName.setHint(getString(R.string.player_number, j + 1));
            playerHeaders[j] = etName;
            etName.setText(names[j]);
            etName.setGravity(Gravity.CENTER);
            etName.setPadding(16, 8, 16, 8);
            etName.setBackgroundColor(Color.TRANSPARENT);
            etName.setTypeface(null, android.graphics.Typeface.BOLD);
            etName.setTextSize(14);
            etName.setTextColor(Color.parseColor("#FFFFFF"));
            etName.setHintTextColor(Color.parseColor("#808080"));
            etName.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    etName.setText(PlayerNames.normalize(etName.getText().toString()));
                }
            });
            TableRow.LayoutParams params = new TableRow.LayoutParams(
                    TableRow.LayoutParams.WRAP_CONTENT,
                    TableRow.LayoutParams.WRAP_CONTENT
            );
            params.gravity = Gravity.CENTER;
            etName.setLayoutParams(params);
            headerRow.addView(etName);
        }

        if(!isDuel){
            TextView tvHeaderSymbolEnd = new TextView(this);
            tvHeaderSymbolEnd.setText("Category");
            tvHeaderSymbolEnd.setGravity(Gravity.CENTER);
            tvHeaderSymbolEnd.setPadding(16, 8, 16, 8);
            tvHeaderSymbolEnd.setTypeface(null, android.graphics.Typeface.BOLD);
            tvHeaderSymbolEnd.setTextSize(16);
            tvHeaderSymbolEnd.setTextColor(Color.parseColor("#FFD700"));
            headerRow.addView(tvHeaderSymbolEnd);
        }

        tableMain.addView(headerRow);

        // Righe punteggi
        for(int i=0;i<rows;i++){
            TableRow row = new TableRow(this);
            row.setPadding(0, 8, 0, 8);
            row.setGravity(Gravity.CENTER);

            ScoreSheet.Category category = sheet.rows.get(i);
            row.addView(ScoreSymbol.create(this, sheet, category));

            for(int j=0;j<numPlayers;j++){
                EditText etScore = new EditText(this);
                etScore.setHint("0");

                boolean isBattleRowIn7Wonders = !isDuel && category == ScoreSheet.Category.MILITARY;
                if(isBattleRowIn7Wonders) {
                    etScore.setInputType(android.text.InputType.TYPE_CLASS_NUMBER |
                            android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
                } else {
                    etScore.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                }

                etScore.setGravity(Gravity.CENTER);
                etScore.setPadding(16, 8, 16, 8);
                etScore.setBackgroundColor(Color.TRANSPARENT);
                etScore.setTextSize(16);
                etScore.setTextColor(Color.parseColor("#FFFFFF"));
                etScore.setHintTextColor(Color.parseColor("#808080"));
                TableRow.LayoutParams params = new TableRow.LayoutParams(
                        TableRow.LayoutParams.WRAP_CONTENT,
                        TableRow.LayoutParams.WRAP_CONTENT
                );
                params.gravity = Gravity.CENTER;
                etScore.setLayoutParams(params);

                etScore.addTextChangedListener(new android.text.TextWatcher(){
                    public void afterTextChanged(android.text.Editable s){ updateTotals(); }
                    public void beforeTextChanged(CharSequence s,int start,int count,int after){}
                    public void onTextChanged(CharSequence s,int start,int before,int count){}
                });
                row.addView(etScore);
                scoreCells[i][j] = etScore;
            }

            if (!isDuel) row.addView(ScoreSymbol.create(this, sheet, category));

            tableMain.addView(row);
        }

        // Riga totale
        TableRow totalRow = new TableRow(this);
        totalRow.setBackgroundColor(Color.parseColor("#1E1E1E"));
        totalRow.setPadding(0, 16, 0, 16);
        totalRow.setGravity(Gravity.CENTER);

        TextView tvSum = new TextView(this);
        tvSum.setText("∑");
        tvSum.setTextSize(22);
        tvSum.setTypeface(null, android.graphics.Typeface.BOLD);
        tvSum.setGravity(Gravity.CENTER);
        tvSum.setPadding(16, 8, 16, 8);
        tvSum.setTextColor(Color.parseColor("#FFD700"));
        totalRow.addView(tvSum);

        for(int j=0;j<numPlayers;j++){
            TextView tvTotal = new TextView(this);
            tvTotal.setText("0");
            tvTotal.setGravity(Gravity.CENTER);
            tvTotal.setPadding(16, 8, 16, 8);
            tvTotal.setTextSize(18);
            tvTotal.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTotal.setTextColor(Color.parseColor("#FFFFFF"));
            tvTotal.setId(1000+j);
            totalRow.addView(tvTotal);
        }

        if(!isDuel){
            TextView tvSumEnd = new TextView(this);
            tvSumEnd.setText("∑");
            tvSumEnd.setTextSize(22);
            tvSumEnd.setTypeface(null, android.graphics.Typeface.BOLD);
            tvSumEnd.setGravity(Gravity.CENTER);
            tvSumEnd.setPadding(16, 8, 16, 8);
            tvSumEnd.setTextColor(Color.parseColor("#FFD700"));
            totalRow.addView(tvSumEnd);
        }

        tableMain.addView(totalRow);

        // Checkbox Duel
        if(isDuel){
            TableRow cbRow = new TableRow(this);
            cbRow.setPadding(0, 16, 0, 0);
            cbRow.setGravity(Gravity.CENTER);

            TextView tvEmpty = new TextView(this);
            tvEmpty.setText(" ");
            tvEmpty.setPadding(16, 8, 16, 8);
            cbRow.addView(tvEmpty);

            for(int j=0;j<numPlayers;j++){
                LinearLayout ll = new LinearLayout(this);
                ll.setOrientation(LinearLayout.VERTICAL);
                ll.setGravity(Gravity.CENTER);
                TableRow.LayoutParams llParams = new TableRow.LayoutParams(
                        TableRow.LayoutParams.WRAP_CONTENT,
                        TableRow.LayoutParams.WRAP_CONTENT
                );
                llParams.gravity = Gravity.CENTER;
                ll.setLayoutParams(llParams);

                CheckBox cbRed = new CheckBox(this);
                CheckBox cbGreen = new CheckBox(this);

                cbRed.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#B90E0A")));
                cbGreen.setButtonTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#02971F")));

                cbRed.setOnClickListener(v -> { if(cbRed.isChecked()) { for(CheckBox cb:duelCheckboxes) if(cb!=cbRed) cb.setChecked(false); } });
                cbGreen.setOnClickListener(v -> { if(cbGreen.isChecked()) { for(CheckBox cb:duelCheckboxes) if(cb!=cbGreen) cb.setChecked(false); } });

                ll.addView(cbRed);
                ll.addView(cbGreen);
                cbRow.addView(ll);

                duelCheckboxes.add(cbRed);
                duelCheckboxes.add(cbGreen);
            }
            tableMain.addView(cbRow);
        }
    }

    private void updateTotals(){
        for(int j=0;j<numPlayers;j++){
            int sum=0;
            for(int i=0;i<scoreCells.length;i++){
                String s = scoreCells[i][j].getText().toString().trim();
                if(!s.isEmpty() && !s.equals("-")) {
                    try {
                        sum += Integer.parseInt(s);
                    } catch (NumberFormatException e) {
                        // ignora input incompleto
                    }
                }
            }
            TextView tv = findViewById(1000+j);
            tv.setText(String.valueOf(sum));
        }
    }

    private void setupFinishedButton(){
        btnFinished = new Button(this);
        btnFinished.setText("Finished");
        btnFinished.setBackgroundColor(Color.parseColor("#FFD700"));
        btnFinished.setTextColor(Color.parseColor("#000000"));
        btnFinished.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.topMargin = 20;
        btnFinished.setLayoutParams(params);
        layoutContainer.addView(btnFinished);
        btnFinished.setOnClickListener(v-> finishGame());
    }

    private void finishGame() {
        // ===== VALIDAZIONE =====

        // 1. Tutti i nomi compilati
        String[] names = new String[numPlayers];
        for (int j = 0; j < numPlayers; j++) {
            names[j] = PlayerNames.normalize(playerHeaders[j].getText().toString());
            if (names[j].isEmpty()) {
                showErrorDialog(getString(R.string.missing_player_names));
                return;
            }
        }

        // 2. Per 7 Wonders: tutti i campi compilati
        if (!isDuel) {
            for (int i = 0; i < scoreCells.length; i++) {
                for (int j = 0; j < numPlayers; j++) {
                    if (scoreCells[i][j].getText().toString().trim().isEmpty()) {
                        showErrorDialog("Please fill in all score fields.");
                        return;
                    }
                }
            }
        }

        // 3. Per Duel: controlla supremazia
        boolean hasSupremacy = false;
        if (isDuel) {
            for (CheckBox cb : duelCheckboxes) {
                if (cb.isChecked()) { hasSupremacy = true; break; }
            }
            if (!hasSupremacy) {
                for (int i = 0; i < scoreCells.length; i++) {
                    for (int j = 0; j < numPlayers; j++) {
                        if (scoreCells[i][j].getText().toString().trim().isEmpty()) {
                            showErrorDialog("Error: missing data\n\nPlease fill in all score fields or select a supremacy victory.");
                            return;
                        }
                    }
                }
            }
        }

        // ===== CALCOLO VINCITORE =====

        String winner = "";
        int winnerColumn = -1;
        int winnerCheckIndex = -1;
        String victoryType = "points";
        List<String> winners = new ArrayList<>();

        // Supremazia Duel
        if (isDuel) {
            for (int i = 0; i < duelCheckboxes.size(); i++) {
                if (duelCheckboxes.get(i).isChecked()) {
                    int playerIndex = i / 2;
                    winnerColumn = playerIndex;
                    winnerCheckIndex = i % 2;
                    winner = names[playerIndex];
                    victoryType = (winnerCheckIndex == 0) ? "military" : "scientific";
                    winners.add(winner);
                    Log.d("FirebaseResults", "Supremacy victory for: " + winner + " (" + victoryType + ")");
                    break;
                }
            }
        }

        // Nessuna supremazia: calcola per punteggio con spareggio
        if (winnerColumn == -1) {
            // Raccogli totali
            int[] totals = new int[numPlayers];
            int maxScore = Integer.MIN_VALUE;

            for (int j = 0; j < numPlayers; j++) {
                TextView tvTotal = findViewById(1000 + j);
                totals[j] = Integer.parseInt(tvTotal.getText().toString());
                if (totals[j] > maxScore) maxScore = totals[j];
            }

            // Trova i giocatori con punteggio massimo
            List<Integer> tiedColumns = new ArrayList<>();
            for (int j = 0; j < numPlayers; j++) {
                if (totals[j] == maxScore) tiedColumns.add(j);
            }

            if (tiedColumns.size() == 1) {
                // Nessun pareggio
                int col = tiedColumns.get(0);
                winners.add(names[col]);
                Log.d("FirebaseResults", "Winner: " + names[col] + " with " + maxScore);
            } else {
                // PAREGGIO: applica spareggio
                Log.d("FirebaseResults", "Tie detected among " + tiedColumns.size() + " players");

                int tieBreakRow = sheet.rows.indexOf(isDuel
                        ? ScoreSheet.Category.BLUE : ScoreSheet.Category.COINS);

                int maxTieBreak = Integer.MIN_VALUE;
                for (int col : tiedColumns) {
                    String raw = scoreCells[tieBreakRow][col].getText().toString().trim();
                    int val = raw.isEmpty() ? 0 : Integer.parseInt(raw);
                    if (val > maxTieBreak) maxTieBreak = val;
                }

                List<Integer> stillTied = new ArrayList<>();
                for (int col : tiedColumns) {
                    String raw = scoreCells[tieBreakRow][col].getText().toString().trim();
                    int val = raw.isEmpty() ? 0 : Integer.parseInt(raw);
                    if (val == maxTieBreak) stillTied.add(col);
                }

                if (stillTied.size() == 1) {
                    // Lo spareggio ha risolto il pareggio
                    int col = stillTied.get(0);
                    winners.add(names[col]);
                    String tieBreakSymbol = isDuel ? "🟦 blue cards" : "🪙 coins";
                    Log.d("FirebaseResults", "Tie-break resolved by " + tieBreakSymbol + ": " + names[col]);
                } else {
                    // Ancora pari → vittoria condivisa
                    for (int col : stillTied) {
                        winners.add(names[col]);
                    }
                    Log.d("FirebaseResults", "Shared victory among " + stillTied.size() + " players");
                }
            }
        }

        // ===== MESSAGGIO RISULTATO =====

        String message;
        if (isDuel && winnerColumn != -1) {
            String type = (winnerCheckIndex == 0) ? "military supremacy" : "scientific supremacy";
            message = "The winner is: " + winners.get(0) + " (" + type + ")";
        } else if (winners.size() == 1) {
            message = "The winner is: " + winners.get(0);
        } else {
            StringBuilder sb = new StringBuilder("The winners are: ");
            for (int i = 0; i < winners.size(); i++) {
                if (i > 0) sb.append(i == winners.size() - 1 ? " & " : ", ");
                sb.append(winners.get(i));
            }
            message = sb.toString();
        }

        List<String> finalWinners = new ArrayList<>(winners);
        String finalVictoryType = victoryType;

        // Checkbox "Save results"
        CheckBox cbSaveResults = new CheckBox(this);
        cbSaveResults.setTextColor(Color.WHITE);
        cbSaveResults.setChecked(true);

        LinearLayout dialogLayout = new LinearLayout(this);
        dialogLayout.setOrientation(LinearLayout.VERTICAL);
        dialogLayout.setPadding(50, 20, 50, 10);
        dialogLayout.addView(cbSaveResults);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Game finished")
                .setMessage(message)
                .setView(dialogLayout)
                .setPositiveButton("Done", null)
                .setNeutralButton("Rematch", null)
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .setCancelable(false)
                .create();

        Observer<String> destination = new Observer<String>() {
            private boolean save = true;

            @Override
            public void onChanged(String source) {
                if (cbSaveResults.isEnabled()) save = cbSaveResults.isChecked();
                cbSaveResults.setEnabled(source != null);
                cbSaveResults.setChecked(source != null && save);
                int messageId = source == null ? store.unavailableMessage() : 0;
                boolean checking = messageId == R.string.db_checking;
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!checking);
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(!checking);
                if (source == null) {
                    cbSaveResults.setText(checking || messageId == R.string.local_read_error
                            ? messageId : R.string.db_save_disabled);
                } else {
                    cbSaveResults.setText(GameStore.LOCAL.equals(source) ? R.string.save_local : R.string.save_online);
                }
            }
        };
        dialog.setOnDismissListener(d -> store.source.removeObserver(destination));
        dialog.setOnShowListener(dialogInterface -> {
            TextView titleView = dialog.findViewById(androidx.appcompat.R.id.alertTitle);
            if (titleView != null) titleView.setTextColor(Color.parseColor("#FFD700"));

            TextView messageView = dialog.findViewById(android.R.id.message);
            if (messageView != null) messageView.setTextColor(Color.parseColor("#FFFFFF"));

            android.widget.Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            android.widget.Button neutralButton = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            android.widget.Button negativeButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

            if (positiveButton != null) positiveButton.setTextColor(Color.parseColor("#FFD700"));
            if (neutralButton != null) neutralButton.setTextColor(Color.parseColor("#FFD700"));
            if (negativeButton != null) negativeButton.setTextColor(Color.parseColor("#B0B0B0"));

            store.source.observe(this, destination);
            View.OnClickListener complete = button -> {
                Runnable next = () -> {
                    dialog.dismiss();
                    if (button == positiveButton) finish();
                    else createTable(names);
                };
                if (!cbSaveResults.isEnabled() || !cbSaveResults.isChecked()) {
                    next.run();
                    return;
                }
                boolean local = GameStore.LOCAL.equals(store.source.getValue());
                store.source.removeObserver(destination);
                cbSaveResults.setEnabled(false);
                positiveButton.setEnabled(false);
                neutralButton.setEnabled(false);
                negativeButton.setEnabled(false);
                store.save(buildResult(names, finalWinners, finalVictoryType)).addOnCompleteListener(task -> {
                    if (isDestroyed() || isFinishing()) return;
                    if (task.isSuccessful()) {
                        Toast.makeText(this, R.string.game_saved, Toast.LENGTH_SHORT).show();
                        next.run();
                    } else {
                        Toast.makeText(this, local ? R.string.local_write_error : R.string.db_write_failed,
                                Toast.LENGTH_LONG).show();
                        store.source.observe(this, destination);
                        negativeButton.setEnabled(true);
                    }
                });
            };
            positiveButton.setOnClickListener(complete);
            neutralButton.setOnClickListener(complete);
        });

        dialog.show();
    }

    private void showErrorDialog(String message) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Error")
                .setMessage(message)
                .setPositiveButton("OK", (d, w) -> d.dismiss())
                .setCancelable(true)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            TextView titleView = dialog.findViewById(androidx.appcompat.R.id.alertTitle);
            if (titleView != null) titleView.setTextColor(Color.parseColor("#FFD700"));

            TextView messageView = dialog.findViewById(android.R.id.message);
            if (messageView != null) messageView.setTextColor(Color.parseColor("#FFFFFF"));

            android.widget.Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positiveButton != null) positiveButton.setTextColor(Color.parseColor("#FFD700"));
        });

        dialog.show();
    }

    private GameResult buildResult(String[] names, List<String> winners, String victoryType) {
        long timestamp = System.currentTimeMillis();

        String winnerName;
        if (winners.size() == 1) {
            winnerName = winners.get(0);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < winners.size(); i++) {
                if (i > 0) sb.append(i == winners.size() - 1 ? " & " : ", ");
                sb.append(winners.get(i));
            }
            winnerName = sb.toString();
        }

        GameResult gameResult = new GameResult(null, timestamp, gameType, winnerName, victoryType, numPlayers);
        gameResult.expansions = new ArrayList<>(selectedExpansions);

        for (int j = 0; j < numPlayers; j++) {
            int[] scores = new int[scoreCells.length];
            for (int i = 0; i < scoreCells.length; i++) {
                String scoreText = scoreCells[i][j].getText().toString();
                scores[i] = scoreText.isEmpty() ? 0 : Integer.parseInt(scoreText);
            }
            gameResult.getPlayers().add(sheet.playerResult(names[j], scores));
        }

        return gameResult;
    }
}
