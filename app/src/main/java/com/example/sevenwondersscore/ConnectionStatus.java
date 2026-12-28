package com.example.sevenwondersscore;

import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

final class ConnectionStatus implements DefaultLifecycleObserver, ValueEventListener {
    private final TextView label;
    private DatabaseReference connection;
    private boolean started;
    private int revision;

    static ConnectionStatus bind(AppCompatActivity activity) {
        ConnectionStatus status = new ConnectionStatus(activity.findViewById(R.id.connectionStatus));
        activity.getLifecycle().addObserver(status);
        return status;
    }

    private ConnectionStatus(TextView label) {
        this.label = label;
    }

    @Override
    public void onStart(LifecycleOwner owner) {
        started = true;
        refresh();
    }

    void refresh() {
        detach();
        if (!started) return;
        GameDatabase current = GameDatabase.current(label.getContext());
        if (current == null) {
            show(R.string.db_unconfigured);
            return;
        }
        show(R.string.db_checking);
        connection = current.database.getReference(".info/connected");
        connection.addValueEventListener(this);
    }

    @Override
    public void onStop(LifecycleOwner owner) {
        started = false;
        detach();
    }

    void detach() {
        revision++;
        if (connection != null) connection.removeEventListener(this);
        connection = null;
    }

    @Override
    public void onDataChange(DataSnapshot snapshot) {
        int request = ++revision;
        if (!Boolean.TRUE.equals(snapshot.getValue())) {
            show(R.string.db_offline);
            return;
        }
        GameDatabase current = GameDatabase.current(label.getContext());
        if (current == null) return;
        show(R.string.db_checking);
        current.checkAccess().addOnCompleteListener(task -> {
            if (request == revision) {
                show(task.isSuccessful() ? R.string.db_connected : R.string.db_denied);
            }
        });
    }

    @Override
    public void onCancelled(DatabaseError error) {
        revision++;
        show(R.string.db_offline);
    }

    private void show(int message) {
        label.setText(message);
        label.setCompoundDrawablesRelativeWithIntrinsicBounds(
                message == R.string.db_connected ? R.drawable.ic_connected : R.drawable.ic_disconnected,
                0, 0, 0);
    }
}
