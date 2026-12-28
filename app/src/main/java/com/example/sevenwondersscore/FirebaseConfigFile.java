package com.example.sevenwondersscore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class FirebaseConfigFile {
    private FirebaseConfigFile() {}

    static FirebaseConfig read(InputStream source, String packageName) throws IOException, JSONException {
        if (source == null) throw new IOException("Missing configuration");
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int count;
        while ((count = source.read(buffer)) != -1) {
            if (data.size() + count > 256 * 1024) throw new IOException("Configuration too large");
            data.write(buffer, 0, count);
        }
        JSONObject root = new JSONObject(data.toString(StandardCharsets.UTF_8.name()));
        JSONObject project = root.getJSONObject("project_info");
        JSONArray clients = root.getJSONArray("client");
        for (int i = 0; i < clients.length(); i++) {
            JSONObject client = clients.getJSONObject(i);
            JSONObject info = client.getJSONObject("client_info");
            JSONObject android = info.optJSONObject("android_client_info");
            if (android != null && packageName.equals(android.optString("package_name"))) {
                return new FirebaseConfig(project.optString("firebase_url"), project.getString("project_id"),
                        info.getString("mobilesdk_app_id"),
                        client.getJSONArray("api_key").getJSONObject(0).getString("current_key"));
            }
        }
        throw new IOException("No matching Android client");
    }
}
