package com.example.sevenwondersscore;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.text.method.PasswordTransformationMethod;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.security.GeneralSecurityException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class DeletionPassword {
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private final SharedPreferences preferences;

    DeletionPassword(Context context) {
        preferences = context.getSharedPreferences("deletion_password", Context.MODE_PRIVATE);
    }

    boolean isSet() {
        return preferences.contains("hash");
    }

    static void confirm(AppCompatActivity activity, Runnable onConfirmed) {
        DeletionPassword password = new DeletionPassword(activity);
        if (!password.isSet()) {
            Toast.makeText(activity, R.string.set_password_first, Toast.LENGTH_LONG).show();
            return;
        }
        password.show(activity, false, onConfirmed);
    }

    void edit(AppCompatActivity activity, Runnable onSaved) {
        show(activity, true, onSaved);
    }

    private void show(AppCompatActivity activity, boolean editing, Runnable onSuccess) {
        View form = activity.getLayoutInflater().inflate(R.layout.dialog_deletion_password, null);
        EditText current = form.findViewById(R.id.currentPassword);
        EditText next = form.findViewById(R.id.newPassword);
        EditText repeat = form.findViewById(R.id.repeatPassword);
        current.setVisibility(isSet() ? View.VISIBLE : View.GONE);
        if (!editing) {
            next.setVisibility(View.GONE);
            repeat.setVisibility(View.GONE);
        }
        CheckBox reveal = form.findViewById(R.id.showPassword);
        reveal.setOnCheckedChangeListener((button, checked) -> {
            for (EditText field : new EditText[]{current, next, repeat}) {
                field.setTransformationMethod(checked ? null : PasswordTransformationMethod.getInstance());
                field.setSelection(field.length());
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(editing ? R.string.deletion_password : R.string.confirm_deletion)
                .setView(form)
                .setPositiveButton(editing ? R.string.save_password : R.string.delete, null)
                .setNegativeButton(android.R.string.cancel, null)
                .show();
        Button submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        submit.setOnClickListener(v -> {
            String entered = current.getText().toString();
            String replacement = next.getText().toString();
            if (editing && replacement.trim().isEmpty()) {
                next.setError(activity.getString(R.string.empty_password));
                return;
            }
            if (editing && !replacement.equals(repeat.getText().toString())) {
                repeat.setError(activity.getString(R.string.password_mismatch));
                return;
            }
            submit.setEnabled(false);
            dialog.setCancelable(false);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
            WORKER.execute(() -> {
                int error = verifyOrChange(entered, editing ? replacement : null);
                activity.runOnUiThread(() -> {
                    if (activity.isDestroyed() || activity.isFinishing() || !dialog.isShowing()) return;
                    submit.setEnabled(true);
                    dialog.setCancelable(true);
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                    if (error != 0) {
                        if (error == R.string.wrong_password) {
                            current.requestFocus();
                            current.setError(activity.getString(error));
                        } else {
                            Toast.makeText(activity, error, Toast.LENGTH_LONG).show();
                        }
                        return;
                    }
                    dialog.dismiss();
                    onSuccess.run();
                });
            });
        });
    }

    private int verifyOrChange(String entered, String replacement) {
        try {
            if (isSet()) {
                PasswordHash saved = new PasswordHash(
                        Base64.decode(preferences.getString("salt", ""), Base64.NO_WRAP),
                        Base64.decode(preferences.getString("hash", ""), Base64.NO_WRAP),
                        preferences.getBoolean("legacy", false));
                if (!saved.matches(entered)) return R.string.wrong_password;
            } else if (replacement == null) {
                return R.string.set_password_first;
            }
            if (replacement != null) {
                PasswordHash updated = PasswordHash.create(replacement, Build.VERSION.SDK_INT < 26);
                boolean stored = preferences.edit()
                        .putString("salt", Base64.encodeToString(updated.salt, Base64.NO_WRAP))
                        .putString("hash", Base64.encodeToString(updated.hash, Base64.NO_WRAP))
                        .putBoolean("legacy", updated.legacy)
                        .commit();
                if (!stored) return R.string.password_error;
            }
            return 0;
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return R.string.password_error;
        }
    }
}
