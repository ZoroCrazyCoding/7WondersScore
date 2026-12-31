package com.example.sevenwondersscore;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONException;

import java.io.IOException;
import java.io.InputStream;

final class DatabaseForm {
    private final AppCompatActivity activity;
    private final ConnectionStatus status;
    private final ViewGroup form;
    private final Button configure;
    private final Button disconnect;
    private final TextView message;
    private final EditText url, project, appId, apiKey, email, password;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> fail(R.string.db_timeout);
    private GameDatabase pending;

    DatabaseForm(AppCompatActivity activity, ConnectionStatus status) {
        this.activity = activity;
        this.status = status;
        form = activity.findViewById(R.id.dbForm);
        configure = activity.findViewById(R.id.btnConfigure);
        disconnect = activity.findViewById(R.id.btnDisconnect);
        message = form.findViewById(R.id.dbMessage);
        url = form.findViewById(R.id.dbUrl);
        project = form.findViewById(R.id.projectId);
        appId = form.findViewById(R.id.appId);
        apiKey = form.findViewById(R.id.apiKey);
        email = form.findViewById(R.id.dbEmail);
        password = form.findViewById(R.id.dbPassword);

        ActivityResultLauncher<String[]> picker = activity.registerForActivityResult(
                new ActivityResultContracts.OpenDocument(), this::importFile);
        form.findViewById(R.id.btnImport).setOnClickListener(v ->
                picker.launch(new String[]{"application/json", "text/plain", "application/octet-stream"}));
        form.findViewById(R.id.btnConnect).setOnClickListener(v -> connect());
        activity.findViewById(R.id.btnDatabaseInfo).setOnClickListener(v -> showGuide());
        configure.setOnClickListener(v -> setEditing(!isEditing()));
        disconnect.setOnClickListener(v -> confirmDisconnect());
        showCurrent();
    }

    private void showCurrent() {
        GameDatabase current = GameDatabase.current(activity);
        TextView summary = activity.findViewById(R.id.currentDatabase);
        disconnect.setVisibility(current == null ? View.GONE : View.VISIBLE);
        if (current == null) {
            summary.setText(R.string.firebase_optional);
            fill(new FirebaseConfig("", "", "", ""));
            email.setText("");
        } else {
            FirebaseOptions options = current.options();
            summary.setText(options.getDatabaseUrl());
            fill(new FirebaseConfig(options.getDatabaseUrl(), options.getProjectId(),
                    options.getApplicationId(), options.getApiKey()));
            FirebaseUser user = current.auth().getCurrentUser();
            email.setText(user == null ? "" : user.getEmail());
        }
    }

    boolean isEditing() {
        return form.getVisibility() == View.VISIBLE;
    }

    void setEditing(boolean editing) {
        form.setVisibility(editing ? View.VISIBLE : View.GONE);
        configure.setText(editing ? android.R.string.cancel : R.string.configure);
        message.setVisibility(View.GONE);
        password.setText("");
        if (!editing) showCurrent();
    }

    private void fill(FirebaseConfig config) {
        url.setText(config.url);
        project.setText(config.projectId);
        appId.setText(config.appId);
        apiKey.setText(config.apiKey);
    }

    private void importFile(Uri uri) {
        if (uri == null) return;
        busy(true);
        new Thread(() -> {
            try (InputStream source = activity.getContentResolver().openInputStream(uri)) {
                FirebaseConfig config = FirebaseConfigFile.read(source, activity.getPackageName());
                activity.runOnUiThread(() -> {
                    if (activity.isDestroyed()) return;
                    busy(false);
                    fill(config);
                    email.setText("");
                    password.setText("");
                    message.setVisibility(View.GONE);
                    if (config.url.isEmpty()) {
                        url.requestFocus();
                        url.setError(activity.getString(R.string.import_url_required));
                    }
                });
            } catch (IOException | JSONException | SecurityException error) {
                activity.runOnUiThread(() -> {
                    if (activity.isDestroyed()) return;
                    busy(false);
                    showMessage(R.string.import_failed);
                });
            }
        }, "firebase-config-import").start();
    }

    private void connect() {
        FirebaseConfig config = new FirebaseConfig(url.getText().toString(), project.getText().toString(),
                appId.getText().toString(), apiKey.getText().toString());
        String user = email.getText().toString().trim();
        String credentials = password.getText().toString();
        if (!config.validUrl()) {
            url.requestFocus();
            url.setError(activity.getString(R.string.invalid_db_url));
            return;
        }
        if (!config.validProject()) {
            showMessage(R.string.invalid_db_project);
            return;
        }
        if (user.isEmpty() != credentials.isEmpty()) {
            showMessage(R.string.missing_db_credentials);
            return;
        }

        busy(true);
        showMessage(R.string.db_checking);
        handler.postDelayed(timeout, 20000);
        try {
            GameDatabase candidate = GameDatabase.candidate(activity, config);
            pending = candidate;
            if (user.isEmpty()) {
                verify(candidate);
            } else {
                candidate.auth().signInWithEmailAndPassword(user, credentials).addOnCompleteListener(task -> {
                    if (candidate != pending) return;
                    if (task.isSuccessful()) verify(candidate);
                    else fail(R.string.db_login_failed);
                });
            }
        } catch (IllegalArgumentException | IllegalStateException error) {
            fail(R.string.invalid_db_project);
        }
    }

    private void verify(GameDatabase candidate) {
        candidate.checkAccess().addOnCompleteListener(task -> {
            if (candidate != pending) return;
            if (!task.isSuccessful()) {
                fail(R.string.db_check_failed);
                return;
            }
            handler.removeCallbacks(timeout);
            pending = null;
            status.detach();
            candidate.select(activity);
            status.refresh();
            busy(false);
            setEditing(false);
            Toast.makeText(activity, R.string.db_saved, Toast.LENGTH_SHORT).show();
        });
    }

    private void busy(boolean busy) {
        configure.setEnabled(!busy);
        disconnect.setEnabled(!busy);
        for (int i = 0; i < form.getChildCount(); i++) form.getChildAt(i).setEnabled(!busy);
    }

    private void showMessage(int text) {
        message.setText(text);
        message.setVisibility(View.VISIBLE);
    }

    private void fail(int error) {
        cancelPending();
        busy(false);
        showMessage(error);
    }

    void cancelPending() {
        handler.removeCallbacks(timeout);
        if (pending != null) {
            pending.close();
            pending = null;
        }
    }

    private void confirmDisconnect() {
        new AlertDialog.Builder(activity)
                .setTitle(R.string.disconnect)
                .setMessage(R.string.confirm_disconnect)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.disconnect, (dialog, which) -> {
                    status.detach();
                    GameDatabase.disconnect(activity);
                    status.refresh();
                    setEditing(false);
                }).show();
    }

    private void showGuide() {
        String rules = activity.getString(R.string.db_rules);
        new AlertDialog.Builder(activity)
                .setTitle(R.string.db_guide_title)
                .setMessage(activity.getString(R.string.db_guide) + "\n\n" + rules)
                .setNeutralButton(R.string.copy_rules, (dialog, which) ->
                        activity.getSystemService(ClipboardManager.class)
                                .setPrimaryClip(ClipData.newPlainText("Firebase rules", rules)))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}
