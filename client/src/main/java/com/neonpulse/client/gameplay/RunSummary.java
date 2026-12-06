package com.neonpulse.client.gameplay;

/** Score snapshot used by the pause, game-over and level-complete overlays. */
public record RunSummary(
        int score,
        int maxCombo,
        int perfect,
        int good,
        int miss,
        int penalty,
        float accuracy
) {
}
