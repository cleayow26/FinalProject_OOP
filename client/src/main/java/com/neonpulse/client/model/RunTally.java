package com.neonpulse.client.model;

public record RunTally(
        String clientRunId,
        String level,
        int perfect,
        int good,
        int miss,
        long durationMs,
        boolean completed
) {
    /** The score the leaderboard records: the backend and the local store use the same formula. */
    public static int score(int perfect, int good, boolean completed) {
        return perfect * 100 + good * 50 + (completed ? 500 : 0);
    }

    public int score() {
        return score(perfect, good, completed);
    }
}
