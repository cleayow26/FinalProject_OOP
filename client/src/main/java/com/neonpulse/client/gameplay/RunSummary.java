package com.neonpulse.client.gameplay;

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
