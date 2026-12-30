package com.example.sevenwondersscore;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.database.*;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ResultsActivity extends AppCompatActivity {

    LinearLayout layoutResults;
    DatabaseReference resultsRef;
    private ValueEventListener resultsListener;
    String gameType;
    ProgressBar progressBar;
    TextView tvNoData;

    @Override
    protected void onDestroy() {
        if (resultsListener != null) resultsRef.removeEventListener(resultsListener);
        super.onDestroy();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_results);

        // Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if(getSupportActionBar() != null){
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        if(toolbar.getNavigationIcon() != null){
            toolbar.getNavigationIcon().setTint(Color.parseColor("#FFD700"));
        }

        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        // Ricevi tipo di gioco
        gameType = getIntent().getStringExtra("gameType");
        if(gameType == null) gameType = "7wonders";

        layoutResults = findViewById(R.id.layoutResults);
        progressBar = findViewById(R.id.progressBar);
        tvNoData = findViewById(R.id.tvNoData);

        resultsRef = GameDatabase.results(this, gameType);
        if (resultsRef == null) {
            tvNoData.setText(R.string.db_setup_required);
            tvNoData.setVisibility(View.VISIBLE);
            return;
        }

        Log.d("ResultsActivity", "Loading results for: " + gameType);

        loadResults();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (resultsRef == null) return false;
        // Aggiungi il pulsante Reset nella toolbar
        MenuItem resetItem = menu.add(Menu.NONE, 1, Menu.NONE, "Reset");
        resetItem.setIcon(android.R.drawable.ic_menu_delete);
        resetItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);

        // Colora l'icona di oro
        if(resetItem.getIcon() != null) {
            resetItem.getIcon().setTint(Color.parseColor("#FFD700"));
        }

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if(item.getItemId() == 1) {
            // Pulsante Reset premuto
            showFirstConfirmationDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showFirstConfirmationDialog() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Delete All Data")
                .setMessage("Do you want to delete all data in game results?")
                .setPositiveButton("Yes", null) // Gestito manualmente
                .setNegativeButton("No", (dialogInterface, which) -> {
                    dialogInterface.dismiss();
                })
                .setCancelable(true)
                .create();

        // Personalizza i colori del dialog
        dialog.setOnShowListener(dialogInterface -> {
            // Colora il titolo
            TextView titleView = dialog.findViewById(androidx.appcompat.R.id.alertTitle);
            if (titleView != null) {
                titleView.setTextColor(Color.parseColor("#FFD700"));
            }

            // Colora il messaggio
            TextView messageView = dialog.findViewById(android.R.id.message);
            if (messageView != null) {
                messageView.setTextColor(Color.parseColor("#FFFFFF"));
            }

            // Colora i pulsanti
            android.widget.Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            android.widget.Button negativeButton = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

            if (positiveButton != null) {
                positiveButton.setTextColor(Color.parseColor("#FFD700"));
                positiveButton.setOnClickListener(v -> {
                    dialog.dismiss();
                    DeletionPassword.confirm(this, this::deleteAllGameResults);
                });
            }
            if (negativeButton != null) {
                negativeButton.setTextColor(Color.parseColor("#B0B0B0"));
            }
        });

        dialog.show();
    }

    private void deleteAllGameResults() {
        progressBar.setVisibility(View.VISIBLE);

        resultsRef.removeValue().addOnCompleteListener(task -> {
            progressBar.setVisibility(View.GONE);

            if(task.isSuccessful()) {
                Log.d("ResultsActivity", "All game results deleted successfully");

                // Mostra dialog di conferma eliminazione e torna al menu
                showDataDeletedDialog();
            } else {
                Log.e("ResultsActivity", "Error deleting game results", task.getException());
                Toast.makeText(this, "Error deleting data: " +
                                (task.getException() != null ? task.getException().getMessage() : "Unknown error"),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showDataDeletedDialog() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Success")
                .setMessage("All data has been deleted")
                .setPositiveButton("OK", (dialogInterface, which) -> {
                    dialogInterface.dismiss();
                    // Torna al GameMenuActivity
                    finish();
                })
                .setCancelable(false)
                .create();

        // Personalizza i colori del dialog
        dialog.setOnShowListener(dialogInterface -> {
            // Colora il titolo in verde
            TextView titleView = dialog.findViewById(androidx.appcompat.R.id.alertTitle);
            if (titleView != null) {
                titleView.setTextColor(Color.parseColor("#FFD700"));
            }

            // Colora il messaggio
            TextView messageView = dialog.findViewById(android.R.id.message);
            if (messageView != null) {
                messageView.setTextColor(Color.parseColor("#FFFFFF"));
            }

            // Colora il pulsante OK
            android.widget.Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positiveButton != null) {
                positiveButton.setTextColor(Color.parseColor("#FFD700"));
            }
        });

        dialog.show();
    }

    private void loadResults() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoData.setVisibility(View.GONE);

        resultsListener = resultsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);
                layoutResults.removeAllViews();

                if (!snapshot.exists() || !snapshot.hasChildren()) {
                    tvNoData.setVisibility(View.VISIBLE);
                    return;
                }

                tvNoData.setVisibility(View.GONE);

                // Raccogli tutti i risultati
                List<GameResult> results = new ArrayList<>();
                for(DataSnapshot gameSnap : snapshot.getChildren()){
                    GameResult result = gameSnap.getValue(GameResult.class);
                    if(result != null) {
                        results.add(result);
                    }
                }

                // Ordina per data (più recenti prima)
                Collections.sort(results, (r1, r2) ->
                        Long.compare(r2.getTimestamp(), r1.getTimestamp()));

                // Crea le card per ogni risultato
                for(GameResult result : results) {
                    addResultCard(result);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Log.e("ResultsActivity", "Error loading results", error.toException());
                Toast.makeText(ResultsActivity.this,
                        "Error loading results: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void addResultCard(GameResult result) {
        // Card container con sfondo scuro
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(Color.parseColor("#2C2C2C"));
        card.setPadding(32, 24, 32, 24);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        cardParams.setMargins(16, 16, 16, 16);
        card.setLayoutParams(cardParams);
        card.setClickable(true);
        card.setFocusable(true);

        // Data - testo chiaro
        TextView tvDate = new TextView(this);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        tvDate.setText(sdf.format(new Date(result.getTimestamp())));
        tvDate.setTextSize(14);
        tvDate.setTextColor(Color.parseColor("#B0B0B0"));
        card.addView(tvDate);

        // Winner - testo oro
        TextView tvWinner = new TextView(this);
        String winnerText;
        // Se winnerName contiene "&" o "," significa che ci sono più vincitori
        if(result.getWinnerName() != null && (result.getWinnerName().contains(" & ") || result.getWinnerName().contains(", "))) {
            winnerText = "🏆 Winners: " + result.getWinnerName();
        } else {
            winnerText = "🏆 Winner: " + result.getWinnerName();
        }
        String expansions = result.expansionLabel();
        if (!expansions.isEmpty()) winnerText += "  ·  " + expansions;
        tvWinner.setText(winnerText);
        tvWinner.setTextSize(18);
        tvWinner.setTextColor(Color.parseColor("#FFD700"));
        tvWinner.setTypeface(null, android.graphics.Typeface.BOLD);
        tvWinner.setPadding(0, 8, 0, 0);
        card.addView(tvWinner);

        // Victory type (se non è vittoria ai punti)
        if(result.getVictoryType() != null && !result.getVictoryType().equals("points")) {
            TextView tvVictoryType = new TextView(this);
            String typeText = "";
            if(result.getVictoryType().equals("military")) {
                typeText = "⚔️ Military Supremacy";
                tvVictoryType.setTextColor(Color.parseColor("#FF6B6B"));
            } else if(result.getVictoryType().equals("scientific")) {
                typeText = "🔬 Scientific Supremacy";
                tvVictoryType.setTextColor(Color.parseColor("#008F39"));
            }
            tvVictoryType.setText(typeText);
            tvVictoryType.setTextSize(14);
            tvVictoryType.setPadding(0, 4, 0, 0);
            card.addView(tvVictoryType);
        }

        // Numero giocatori - MOSTRA SOLO SE NON È DUEL (2 giocatori)
        if(result.getNumPlayers() != 2) {
            TextView tvPlayers = new TextView(this);
            tvPlayers.setText(result.getNumPlayers() + " players");
            tvPlayers.setTextSize(14);
            tvPlayers.setTextColor(Color.parseColor("#B0B0B0"));
            tvPlayers.setPadding(0, 4, 0, 0);
            card.addView(tvPlayers);
        }

        // Click listener per aprire i dettagli
        card.setOnClickListener(v -> {
            Intent intent = new Intent(ResultsActivity.this, GameDetailActivity.class);
            intent.putExtra("gameResult", result);
            intent.putExtra("gameType", gameType);
            startActivity(intent);
        });

        layoutResults.addView(card);
    }
}
