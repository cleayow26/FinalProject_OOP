package com.neonpulse.client.model;

import java.util.UUID;

public record ScoreSubmission(UUID runId, String displayName, int score) {
    public static final int MAX_DISPLAY_NAME_LENGTH = 32;

    public ScoreSubmission {
        if (runId == null) {
            throw new IllegalArgumentException("A run ID is required");
        }
        if (displayName == null) {
            throw new IllegalArgumentException("Enter a display name");
        }
        displayName = displayName.strip();
        if (displayName.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c))) {
            throw new IllegalArgumentException("Enter a display name");
        }
        if (displayName.codePointCount(0, displayName.length()) > MAX_DISPLAY_NAME_LENGTH) {
            throw new IllegalArgumentException("Use at most " + MAX_DISPLAY_NAME_LENGTH + " characters");
        }
        if (displayName.codePoints().anyMatch(ScoreSubmission::invalidNameCharacter)) {
            throw new IllegalArgumentException("The display name contains an invalid character");
        }
        if (score < 0) {
            throw new IllegalArgumentException("Score must not be negative");
        }
    }

    private static boolean invalidNameCharacter(int codePoint) {
        int type = Character.getType(codePoint);
        return Character.isISOControl(codePoint)
                || type == Character.SURROGATE
                || type == Character.LINE_SEPARATOR
                || type == Character.PARAGRAPH_SEPARATOR;
    }
}
