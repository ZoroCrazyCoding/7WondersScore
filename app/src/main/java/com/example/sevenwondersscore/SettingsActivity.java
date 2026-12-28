package com.example.sevenwondersscore;

import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class SettingsActivity extends AppCompatActivity {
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
        ConnectionStatus.bind(this);

        DeletionPassword password = new DeletionPassword(this);
        Button editPassword = findViewById(R.id.btnEditPassword);
        editPassword.setText(password.isSet() ? R.string.change_password : R.string.set_password);
        editPassword.setOnClickListener(v -> password.edit(this, () -> {
            editPassword.setText(R.string.change_password);
            Toast.makeText(this, R.string.password_saved, Toast.LENGTH_SHORT).show();
        }));
    }
}
