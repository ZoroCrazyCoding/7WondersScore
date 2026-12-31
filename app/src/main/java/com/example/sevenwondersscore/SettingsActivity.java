package com.example.sevenwondersscore;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class SettingsActivity extends AppCompatActivity {
    private DatabaseForm databaseForm;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_settings);
        SyncPrompt.bind(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.settings);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        if (toolbar.getNavigationIcon() != null) {
            toolbar.getNavigationIcon().setTint(getColor(R.color.gold));
        }
        toolbar.setNavigationOnClickListener(v -> finish());
        databaseForm = new DatabaseForm(this, ConnectionStatus.bind(this));
        if (state != null) databaseForm.setEditing(state.getBoolean("editingDatabase"));
        setupLocalGames();

        DeletionPassword password = new DeletionPassword(this);
        Button editPassword = findViewById(R.id.btnEditPassword);
        editPassword.setText(password.isSet() ? R.string.change_password : R.string.set_password);
        editPassword.setOnClickListener(v -> password.edit(this, () -> {
            editPassword.setText(R.string.change_password);
            Toast.makeText(this, R.string.password_saved, Toast.LENGTH_SHORT).show();
        }));

        SharedPreferences preferences = getSharedPreferences(Expansion.PREFERENCES, MODE_PRIVATE);
        for (Expansion expansion : Expansion.values()) {
            LinearLayout group = findViewById(expansion.duel
                    ? R.id.duelExpansions : R.id.wondersExpansions);
            CheckBox option = (CheckBox) getLayoutInflater().inflate(R.layout.expansion_option, group, false);
            option.setText(expansion.label);
            option.setEnabled(expansion.supported());
            if (!option.isEnabled()) option.setAlpha(0.55f);
            option.setChecked(expansion.supported() && preferences.getBoolean(expansion.name(), false));
            option.setOnCheckedChangeListener((button, checked) ->
                    preferences.edit().putBoolean(expansion.name(), checked).apply());
            group.addView(option);
        }
    }

    private void setupLocalGames() {
        GameStore store = GameStore.get(this);
        CheckBox enabled = findViewById(R.id.saveLocally);
        enabled.setChecked(store.localEnabled());
        enabled.setOnCheckedChangeListener((button, checked) -> store.setLocalEnabled(checked));
        Button review = findViewById(R.id.reviewLocalGames);
        review.setOnClickListener(v -> store.review());
        TextView status = findViewById(R.id.localGameStatus);
        store.sync.observe(this, sync -> {
            boolean retry = sync == GameStore.Sync.FAILED || sync == GameStore.Sync.READ_ERROR;
            boolean deferred = sync == GameStore.Sync.DEFERRED;
            review.setText(retry ? R.string.sync_retry : R.string.sync_review);
            review.setVisibility(retry || deferred ? View.VISIBLE : View.GONE);
            if (sync == GameStore.Sync.READ_ERROR) status.setText(R.string.local_read_error);
            else if (sync == GameStore.Sync.FAILED) status.setText(R.string.sync_failed);
            else if (sync == GameStore.Sync.BUSY) status.setText(R.string.sync_busy);
            else {
                GameArchive games = store.localGames();
                int count = games == null ? 0 : games.size();
                status.setText(getString(R.string.local_count, count));
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("editingDatabase", databaseForm.isEditing());
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        databaseForm.cancelPending();
        super.onDestroy();
    }
}
