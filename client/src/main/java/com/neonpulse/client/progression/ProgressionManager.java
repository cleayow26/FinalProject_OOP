package com.neonpulse.client.progression;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Stores the highest unlocked level locally on this device.
 * Level indices are zero-based: 0 = Neon City, 1 = Cyber Rush, 2 = Pulse Dimension.
 */
public final class ProgressionManager {
    private static final String PREFERENCES_NAME = "neon_pulse_progress";
    private static final String KEY_MAX_UNLOCKED = "max_unlocked_level";
    private static final int LAST_LEVEL_INDEX = 2;

    private ProgressionManager() {
    }

    public static int getMaxUnlockedLevel() {
        Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        return Math.max(0, Math.min(LAST_LEVEL_INDEX,
                preferences.getInteger(KEY_MAX_UNLOCKED, 0)));
    }

    public static boolean isUnlocked(int levelIndex) {
        return levelIndex >= 0 && levelIndex <= getMaxUnlockedLevel();
    }

    public static void unlockNextLevel(int completedLevelIndex) {
        int nextLevel = Math.min(LAST_LEVEL_INDEX, completedLevelIndex + 1);
        Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        int currentMax = getMaxUnlockedLevel();

        if (nextLevel > currentMax) {
            preferences.putInteger(KEY_MAX_UNLOCKED, nextLevel);
            preferences.flush();
        }
    }

    // Useful during development when you want to reset progression.
    public static void resetProgress() {
        Preferences preferences = Gdx.app.getPreferences(PREFERENCES_NAME);
        preferences.putInteger(KEY_MAX_UNLOCKED, 0);
        preferences.flush();
    }
}
