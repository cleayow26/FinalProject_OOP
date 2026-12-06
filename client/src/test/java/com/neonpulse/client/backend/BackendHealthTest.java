package com.neonpulse.client.backend;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackendHealthTest {

    @Test
    void reportsAReachableBackend() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/actuator/health", exchange -> {
            byte[] body = "{\"status\":\"UP\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            assertTrue(BackendHealth.isAvailable(url));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void reportsAnUnreachableBackend() {
        assertFalse(BackendHealth.isAvailable("http://127.0.0.1:1"));
    }

    @Test
    void reportsAMalformedUrlAsUnavailable() {
        assertFalse(BackendHealth.isAvailable("not a url"));
    }
}
