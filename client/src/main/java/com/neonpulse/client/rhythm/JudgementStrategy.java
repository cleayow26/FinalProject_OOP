package com.neonpulse.client.rhythm;

public interface JudgementStrategy {

    String getName();

    float getPerfectWindowMs();

    float getGoodWindowMs();

    float getMissWindowMs();

    float getFreeJumpMaxDelayMs();

    int getSpamPenaltyPoints();

    JudgementResult evaluate(
            float signedOffsetMs,
            float targetBeat,
            int bar,
            float beatInBar,
            boolean scored
    );
}