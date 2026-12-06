package com.neonpulse.client.backend;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;

/** Probes the backend's public health endpoint. */
public final class BackendHealth {

    private static final int TIMEOUT_MILLIS = 1000;

    private BackendHealth() {
    }

    public static boolean isAvailable(String baseUrl) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(baseUrl)
                    .resolve("/actuator/health")
                    .toURL()
                    .openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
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
