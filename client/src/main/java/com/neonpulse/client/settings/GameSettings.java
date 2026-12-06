package com.neonpulse.client.settings;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * User-adjustable desktop settings, persisted in the same properties file as
 * the backend URL.
 *
 * <p>Each field falls back to its default when the saved value is missing,
 * unparsable or out of range.
 */
public final class GameSettings {

    public static final float DEFAULT_MUSIC_VOLUME = 0.75f;
    public static final float DEFAULT_SFX_VOLUME = 0.85f;
    public static final float DEFAULT_RHYTHM_OFFSET_MS = 0f;
    public static final boolean DEFAULT_BEAT_GUIDE = true;

    static final String KEY_MUSIC_VOLUME = "musicVolume";
    static final String KEY_SFX_VOLUME = "sfxVolume";
    static final String KEY_RHYTHM_OFFSET = "rhythmOffset";
    static final String KEY_BEAT_GUIDE = "beatGuide";

    private static final float MIN_VOLUME = 0f;
    private static final float MAX_VOLUME = 1f;
    private static final float MIN_RHYTHM_OFFSET_MS = -100f;
    private static final float MAX_RHYTHM_OFFSET_MS = 100f;

    private final Path file;

    private float musicVolume = DEFAULT_MUSIC_VOLUME;
    private float sfxVolume = DEFAULT_SFX_VOLUME;
    private float rhythmOffset = DEFAULT_RHYTHM_OFFSET_MS;
    private boolean beatGuide = DEFAULT_BEAT_GUIDE;

    public GameSettings(Path file) {
        this.file = file;
    }

    public Path file() {
        return file;
    }

    /** Loads saved values, keeping the default for any missing or invalid field. */
    public void load() {
        Properties properties = read();
        musicVolume = clamp(
                parseFloat(properties.getProperty(KEY_MUSIC_VOLUME), DEFAULT_MUSIC_VOLUME),
                MIN_VOLUME,
                MAX_VOLUME);
        sfxVolume = clamp(
                parseFloat(properties.getProperty(KEY_SFX_VOLUME), DEFAULT_SFX_VOLUME),
                MIN_VOLUME,
                MAX_VOLUME);
        rhythmOffset = clamp(
                parseFloat(properties.getProperty(KEY_RHYTHM_OFFSET), DEFAULT_RHYTHM_OFFSET_MS),
                MIN_RHYTHM_OFFSET_MS,
                MAX_RHYTHM_OFFSET_MS);
        beatGuide = parseBoolean(properties.getProperty(KEY_BEAT_GUIDE), DEFAULT_BEAT_GUIDE);
    }

    /** Writes every value, preserving unrelated keys such as the backend URL. */
    public void save() throws IOException {
        Properties properties = read();
        properties.setProperty(KEY_MUSIC_VOLUME, Float.toString(musicVolume));
        properties.setProperty(KEY_SFX_VOLUME, Float.toString(sfxVolume));
        properties.setProperty(KEY_RHYTHM_OFFSET, Float.toString(rhythmOffset));
        properties.setProperty(KEY_BEAT_GUIDE, Boolean.toString(beatGuide));

        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            properties.store(writer, "NEON PULSE desktop settings");
        }
    }

    public float musicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(float value) {
        musicVolume = clamp(value, MIN_VOLUME, MAX_VOLUME);
    }

    public float sfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(float value) {
        sfxVolume = clamp(value, MIN_VOLUME, MAX_VOLUME);
    }

    public float rhythmOffset() {
        return rhythmOffset;
    }

    public void setRhythmOffset(float value) {
        rhythmOffset = clamp(value, MIN_RHYTHM_OFFSET_MS, MAX_RHYTHM_OFFSET_MS);
    }

    public boolean beatGuide() {
        return beatGuide;
    }

    public void setBeatGuide(boolean value) {
        beatGuide = value;
    }

    private Properties read() {
        Properties properties = new Properties();
        if (!Files.isRegularFile(file)) {
            return properties;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException ignored) {
            // Treat an unreadable file as empty; defaults apply.
        }
        return properties;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float parseFloat(String raw, float fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            float value = Float.parseFloat(raw.trim());
            return Float.isFinite(value) ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static boolean parseBoolean(String raw, boolean fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String value = raw.trim();
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        return fallback;
    }
}
