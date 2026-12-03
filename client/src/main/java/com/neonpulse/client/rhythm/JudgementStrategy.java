package com.neonpulse.client.rhythm;

public interface JudgementStrategy {

    String getName();

    float getPerfectWindowMs();

    float getGoodWindowMs();

    float getMissWindowMs();

    default JudgementResult evaluate(float signedOffsetMs, float targetBeat, int targetBar, float beatInBar, boolean scored) {
        float absMs = Math.abs(signedOffsetMs);
        if (absMs <= getPerfectWindowMs()) {
            return new JudgementResult(Judgement.PERFECT, signedOffsetMs, targetBeat, targetBar, beatInBar, scored);
        }
        if (absMs <= getGoodWindowMs()) {
            return new JudgementResult(Judgement.GOOD, signedOffsetMs, targetBeat, targetBar, beatInBar, scored);
        }
        return new JudgementResult(Judgement.MISS, signedOffsetMs, targetBeat, targetBar, beatInBar, scored);
    }
}