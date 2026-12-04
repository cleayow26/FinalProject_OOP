
package com.neonpulse.client;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.neonpulse.client.backend.AuthGateway;
import com.neonpulse.client.backend.HttpBackendAdapter;
import com.neonpulse.client.backend.ScoreGateway;
import com.neonpulse.client.backend.SessionTokenStore;
import com.neonpulse.client.backend.SqliteScoreStore;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;

public class DesktopLauncher {

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();

        config.setTitle("NEON PULSE");
        config.setWindowedMode(1280, 720);
        config.setWindowSizeLimits(640, 500, -1, -1);
        config.useVsync(true);
        config.setForegroundFPS(60);

        ScoreGateway scores = new SqliteScoreStore();
        var tokens = new SessionTokenStore();
        String backendUrl = System.getenv("NEONPULSE_BACKEND_URL");
        if (backendUrl == null || backendUrl.isBlank()) {
            backendUrl = "http://localhost:8080";
        }
        AuthGateway auth = backendAvailable(backendUrl) ? new HttpBackendAdapter(backendUrl, tokens) : null;
        new Lwjgl3Application(new NeonPulseGame(scores, auth, tokens), config);
    }

    private static boolean backendAvailable(String baseUrl) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(baseUrl).resolve("/actuator/health")
                    .toURL().openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(1000);
            connection.setReadTimeout(1000);
            int status = connection.getResponseCode();
            return status >= 200 && status < 300;
        } catch (IOException | IllegalArgumentException e) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
