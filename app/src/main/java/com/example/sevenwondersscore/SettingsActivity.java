package com.example.sevenwondersscore;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class SettingsActivity extends AppCompatActivity {
    private DatabaseForm databaseForm;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_settings);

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
