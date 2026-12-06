package com.neonpulse.client.gameplay;

import com.neonpulse.client.rhythm.JudgementResult;
import com.neonpulse.client.rhythm.JudgementStrategy;


public record GameplaySnapshot(
        int score,
        int combo,
        float progress,
        float beatPhase,
        boolean beatGuide,
        String stageName,
        int bar,
        int beatInBar,
        int beatsPerBar,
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
