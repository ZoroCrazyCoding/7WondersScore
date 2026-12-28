package com.example.sevenwondersscore;

import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

final class ConnectionStatus implements DefaultLifecycleObserver, ValueEventListener {
    private final TextView label;
    private DatabaseReference connection;

    static void bind(AppCompatActivity activity) {
        activity.getLifecycle().addObserver(new ConnectionStatus(activity.findViewById(R.id.connectionStatus)));
    }

    private ConnectionStatus(TextView label) {
        this.label = label;
    }

    @Override
    public void onStart(LifecycleOwner owner) {
        connection = FirebaseDatabase.getInstance(
                "https://sevenwondersscore-default-rtdb.europe-west1.firebasedatabase.app"
        ).getReference(".info/connected");
        connection.addValueEventListener(this);
    }

    @Override
    public void onStop(LifecycleOwner owner) {
        connection.removeEventListener(this);
    }

    @Override
    public void onDataChange(DataSnapshot snapshot) {
        show(Boolean.TRUE.equals(snapshot.getValue()));
    }

    @Override
    public void onCancelled(DatabaseError error) {
        show(false);
    }

    private void show(boolean connected) {
        label.setText(connected ? R.string.db_connected : R.string.db_offline);
        label.setCompoundDrawablesRelativeWithIntrinsicBounds(
                connected ? R.drawable.ic_connected : R.drawable.ic_disconnected, 0, 0, 0);
    }
}
