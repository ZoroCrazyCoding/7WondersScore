package com.example.sevenwondersscore;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

final class ConnectionStatus implements DefaultLifecycleObserver, ValueEventListener {
    private static final long INITIAL_OFFLINE_DELAY_MS = 2000;
    private final Application application;
    private final MutableLiveData<Integer> state = new MutableLiveData<>(R.string.db_checking);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable reportOffline = () -> state.setValue(R.string.db_offline);
    private DatabaseReference connection;
    private DatabaseReference foregroundSubscription;
    private boolean started;
    private int revision;

    ConnectionStatus(Application application) {
        this.application = application;
    }

    static ConnectionStatus bind(AppCompatActivity activity) {
        ConnectionStatus status = ((ScoreApplication) activity.getApplication()).connectionStatus();
        TextView label = activity.findViewById(R.id.connectionStatus);
        status.state.observe(activity, message -> {
            if (message == R.string.db_checking) {
                label.setVisibility(View.INVISIBLE);
                return;
            }
            label.setText(message);
            label.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    message == R.string.db_connected ? R.drawable.ic_connected : R.drawable.ic_disconnected,
                    0, 0, 0);
            label.setVisibility(View.VISIBLE);
        });
        return status;
    }

    @Override
    public void onStart(LifecycleOwner owner) {
        started = true;
        refresh();
    }

    void refresh() {
        detach();
        if (!started) return;
        GameDatabase current = GameDatabase.current(application);
        if (current == null) {
            state.setValue(R.string.db_unconfigured);
            return;
        }
        // .info/connected is local metadata. Listen under the existing read rules
        // on a reserved, empty child, separate from the queries used by checkAccess().
        // No value is written and no game data is downloaded by this subscription.
        foregroundSubscription = current.database.getReference("game_results/7wonders/_connection");
        foregroundSubscription.keepSynced(true);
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
        handler.removeCallbacks(reportOffline);
        if (connection != null) connection.removeEventListener(this);
        if (foregroundSubscription != null) foregroundSubscription.keepSynced(false);
        connection = null;
        foregroundSubscription = null;
        state.setValue(R.string.db_checking);
    }

    @Override
    public void onDataChange(DataSnapshot snapshot) {
        if (connection == null) return;
        int request = ++revision;
        handler.removeCallbacks(reportOffline);
        if (!Boolean.TRUE.equals(snapshot.getValue())) {
            // Firebase initially reports false even while opening a healthy connection.
            if (state.getValue() == R.string.db_checking) {
                handler.postDelayed(reportOffline, INITIAL_OFFLINE_DELAY_MS);
            } else {
                reportOffline.run();
            }
            return;
        }
        GameDatabase current = GameDatabase.current(application);
        if (current == null) return;
        state.setValue(R.string.db_checking);
        current.checkAccess().addOnCompleteListener(task -> {
            if (request == revision) {
                state.setValue(task.isSuccessful() ? R.string.db_connected : R.string.db_denied);
            }
        });
    }

    @Override
    public void onCancelled(DatabaseError error) {
        revision++;
        handler.removeCallbacks(reportOffline);
        reportOffline.run();
    }
}
