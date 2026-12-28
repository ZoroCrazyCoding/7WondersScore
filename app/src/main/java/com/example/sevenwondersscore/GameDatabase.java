package com.example.sevenwondersscore;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.UUID;

final class GameDatabase {
    private static final String PREFERENCES = "firebase_connection";
    private final FirebaseApp app;
    final FirebaseDatabase database;

    private GameDatabase(FirebaseApp app) {
        this.app = app;
        database = FirebaseDatabase.getInstance(app);
    }

    private static GameDatabase open(Context context, String name, FirebaseConfig config) {
        FirebaseOptions options = new FirebaseOptions.Builder()
                .setProjectId(config.projectId)
                .setApplicationId(config.appId)
                .setApiKey(config.apiKey)
                .setDatabaseUrl(config.url)
                .build();
        return new GameDatabase(FirebaseApp.initializeApp(context.getApplicationContext(), options, name));
    }

    // Test a separate client so a failed login cannot replace a working connection.
    static GameDatabase candidate(Context context, FirebaseConfig config) {
        return open(context, UUID.randomUUID().toString(), config);
    }

    static GameDatabase current(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        String name = prefs.getString("client", null);
        if (name == null) return null;
        for (FirebaseApp app : FirebaseApp.getApps(context)) {
            if (name.equals(app.getName())) return new GameDatabase(app);
        }
        FirebaseConfig config = new FirebaseConfig(prefs.getString("url", ""),
                prefs.getString("project", ""), prefs.getString("app", ""), prefs.getString("key", ""));
        if (!config.validUrl() || !config.validProject()) return null;
        return open(context, name, config);
    }

    static DatabaseReference results(Context context, String gameType) {
        GameDatabase current = current(context);
        return current == null ? null : current.database.getReference("game_results")
                .child(gameType == null ? "7wonders" : gameType);
    }

    FirebaseOptions options() {
        return app.getOptions();
    }

    FirebaseAuth auth() {
        return FirebaseAuth.getInstance(app);
    }

    Task<Void> checkAccess() {
        DatabaseReference results = database.getReference("game_results");
        return Tasks.whenAll(results.child("7wonders").limitToFirst(1).get(),
                results.child("7wondersduel").limitToFirst(1).get());
    }

    void select(Context context) {
        GameDatabase previous = current(context);
        FirebaseOptions options = options();
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
                .putString("client", app.getName())
                .putString("url", options.getDatabaseUrl())
                .putString("project", options.getProjectId())
                .putString("app", options.getApplicationId())
                .putString("key", options.getApiKey())
                .apply();
        if (previous != null && previous.app != app) previous.close();
    }

    static void disconnect(Context context) {
        GameDatabase previous = current(context);
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().clear().apply();
        if (previous != null) previous.close();
    }

    void close() {
        database.goOffline();
        auth().signOut();
        app.delete();
    }
}
