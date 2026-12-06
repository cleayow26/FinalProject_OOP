
package com.neonpulse.client;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.neonpulse.client.backend.AuthGateway;
import com.neonpulse.client.backend.BackendHealth;
import com.neonpulse.client.backend.BackendUrlSettings;
import com.neonpulse.client.backend.DesktopDataPaths;
import com.neonpulse.client.backend.HttpBackendAdapter;
import com.neonpulse.client.backend.ScoreGateway;
import com.neonpulse.client.backend.SessionTokenStore;
import com.neonpulse.client.backend.SqliteScoreStore;
import com.neonpulse.client.settings.GameSettings;

public class DesktopLauncher {

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();

        config.setTitle("NEON PULSE");
        config.setWindowedMode(1280, 720);
        config.setWindowSizeLimits(640, 500, -1, -1);
        config.setResizable(true);
        config.useVsync(true);
        config.setForegroundFPS(60);

        ScoreGateway scores = new SqliteScoreStore();
        var tokens = new SessionTokenStore();
        BackendUrlSettings urlSettings =
                new BackendUrlSettings(DesktopDataPaths.settingsFile());
        GameSettings settings = new GameSettings(DesktopDataPaths.settingsFile());
        settings.load();
        String backendUrl = urlSettings.load();
        AuthGateway auth = BackendHealth.isAvailable(backendUrl)
                ? new HttpBackendAdapter(backendUrl, tokens)
                : null;
        new Lwjgl3Application(new NeonPulseGame(scores, auth, tokens, urlSettings, backendUrl, settings), config);
    }
}
