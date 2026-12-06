package com.neonpulse.client.gameplay;

import com.neonpulse.client.rhythm.JudgementResult;
import com.neonpulse.client.rhythm.JudgementStrategy;

/**
 * Immutable read model passed from the gameplay session to the HUD.
 * The HUD never reaches back into player, score or judgement internals.
 */
public record GameplaySnapshot(
        int score,
        int combo,
        float progress,
        float beatPhase,
        String stageName,
        int bar,
        int beatInBar,
        float bpm,
        String strategyName,
        float offsetMs,
        float accuracy,
        JudgementStrategy strategy,
        float secondsPerBeat,
        JudgementResult hitResult,
        float hitAlpha
) {
}
