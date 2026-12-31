package com.example.sevenwondersscore;

import java.util.Locale;
import java.util.regex.Pattern;

final class FirebaseConfig {
    // Only the HTTPS root of a Realtime Database is a valid Firebase SDK endpoint.
    private static final Pattern DATABASE_URL = Pattern.compile(
            "https://[a-z0-9][a-z0-9-]*\\.(firebaseio\\.com|[a-z0-9-]+\\.firebasedatabase\\.app)");

    final String url;
    final String projectId;
    final String appId;
    final String apiKey;

    FirebaseConfig(String url, String projectId, String appId, String apiKey) {
        this.url = url.trim().toLowerCase(Locale.ROOT).replaceFirst("/$", "");
        this.projectId = projectId.trim();
        this.appId = appId.trim();
        this.apiKey = apiKey.trim();
    }

    boolean validUrl() {
        return DATABASE_URL.matcher(url).matches();
    }

    boolean validProject() {
        return projectId.matches("[a-z][a-z0-9-]*[a-z0-9]")
                && appId.matches("1:[0-9]+:android:[a-fA-F0-9]+")
                && apiKey.matches("AIza[A-Za-z0-9_-]{35}");
    }
}
