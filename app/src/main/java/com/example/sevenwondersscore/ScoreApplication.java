package com.example.sevenwondersscore;

import android.app.Application;

import androidx.lifecycle.ProcessLifecycleOwner;

public final class ScoreApplication extends Application {
    private ConnectionStatus connectionStatus;
    GameStore games;

    @Override
    public void onCreate() {
        super.onCreate();
        games = new GameStore(this);
        connectionStatus = new ConnectionStatus(this);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(connectionStatus);
    }

    ConnectionStatus connectionStatus() {
        return connectionStatus;
    }
}
