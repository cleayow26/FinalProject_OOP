package com.neonpulse.client.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackendUrlSettingsTest {

    @TempDir
    Path directory;

    private BackendUrlSettings settings() {
        return new BackendUrlSettings(directory.resolve("settings.properties"));
    }

    @Test
    void defaultsWhenNothingIsSaved() {
        assertEquals(BackendUrlSettings.DEFAULT_URL, settings().load());
    }

    @Test
    void savedUrlWinsOverEnvironment() throws Exception {
        settings().save("http://localhost:18080");
        assertEquals(
                "http://localhost:18080",
                BackendUrlSettings.resolve("http://localhost:18080", "http://env:9090"));
    }

    @Test
    void environmentSeedsTheUrlWhenNothingIsSaved() {
        assertEquals(
                "http://env:9090",
                BackendUrlSettings.resolve(null, "http://env:9090/"));
    }

    @Test
    void invalidSavedUrlFallsBackToEnvironment() {
        assertEquals(
                "http://env:9090",
                BackendUrlSettings.resolve("not a url", "http://env:9090"));
    }

    @Test
    void invalidEverywhereFallsBackToDefault() {
        assertEquals(
                BackendUrlSettings.DEFAULT_URL,
                BackendUrlSettings.resolve("ftp://nope", "not a url"));
    }

    @Test
    void environmentHostWithoutSchemeGetsOne() {
        assertEquals(
                "http://localhost:8080",
                BackendUrlSettings.resolve(null, "localhost:8080"));
    }

    @Test
    void roundTripsThroughTheFile() throws Exception {
        BackendUrlSettings settings = settings();
        settings.save("https://neon.example.com/api");

        assertEquals("https://neon.example.com/api", settings.load());
        assertTrue(Files.isRegularFile(settings.file()));
    }

    @Test
    void savingNormalizesTheValue() throws Exception {
        BackendUrlSettings settings = settings();
        settings.save("  http://localhost:18080/  ");

        assertEquals("http://localhost:18080", settings.load());
    }

    @Test
    void normalizeTrimsWhitespaceAndTrailingSlashes() {
        assertEquals(
                "http://localhost:8080",
                BackendUrlSettings.normalize(" http://localhost:8080/ "));
    }

    @Test
    void normalizeAddsHttpsForHostNames() {
        assertEquals(
                "https://neonpulse.fazuh.com",
                BackendUrlSettings.normalize("neonpulse.fazuh.com"));
    }

    @Test
    void normalizeAddsHttpForLoopbackHosts() {
        assertEquals(
                "http://localhost:18080",
                BackendUrlSettings.normalize("localhost:18080"));
        assertEquals(
                "http://127.0.0.1:9000",
                BackendUrlSettings.normalize("127.0.0.1:9000"));
    }

    @Test
    void normalizeDropsInvisibleCharacters() {
        assertEquals(
                "https://neonpulse.fazuh.com",
                BackendUrlSettings.normalize("https://neonpulse.fazuh.com\u00A0"));
        assertEquals(
                "https://neonpulse.fazuh.com",
                BackendUrlSettings.normalize("https://neonpulse.fazuh.com\u200B"));
    }

    @Test
    void normalizeRejectsUnusableValues() {
        assertThrows(IllegalArgumentException.class, () -> BackendUrlSettings.normalize(null));
        assertThrows(IllegalArgumentException.class, () -> BackendUrlSettings.normalize(" "));
        assertThrows(IllegalArgumentException.class, () -> BackendUrlSettings.normalize("ftp://localhost:8080"));
        assertThrows(IllegalArgumentException.class, () -> BackendUrlSettings.normalize("http://"));
        assertThrows(IllegalArgumentException.class, () -> BackendUrlSettings.normalize("http://host?query=1"));
        assertThrows(IllegalArgumentException.class, () -> BackendUrlSettings.normalize("http://user:pass@host"));
    }
}
