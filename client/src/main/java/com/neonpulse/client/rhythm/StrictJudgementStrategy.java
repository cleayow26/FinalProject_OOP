package com.neonpulse.client.rhythm;

public class StrictJudgementStrategy implements JudgementStrategy {

    private static final float PERFECT_MS = 35f;
    private static final float GOOD_MS = 80f;
    private static final float MISS_MS = 150f;
    private static final float FREE_JUMP_MAX_DELAY_MS = 55f;
    private static final int SPAM_PENALTY_POINTS = 100;

    @Override
    public String getName() {
        return "STRICT";
    }

    @Override
    public float getPerfectWindowMs() {
        return PERFECT_MS;
    }

    @Override
    public float getGoodWindowMs() {
        return GOOD_MS;
    }

    @Override
    public float getMissWindowMs() {
        return MISS_MS;
    }

    @Override
    public float getFreeJumpMaxDelayMs() {
        return FREE_JUMP_MAX_DELAY_MS;
    }

    @Override
    public int getSpamPenaltyPoints() {
        return SPAM_PENALTY_POINTS;
    }

    @Override
    public JudgementResult evaluate(
            float signedOffsetMs,
            float targetBeat,
            int bar,
            float beatInBar,
            boolean scored
    ) {
        float absMs = Math.abs(signedOffsetMs);
        Judgement judgement;
        if (absMs <= PERFECT_MS) {
            judgement = Judgement.PERFECT;
        } else if (absMs <= GOOD_MS) {
            judgement = Judgement.GOOD;
        } else {
            judgement = Judgement.MISS;
        }
        return new JudgementResult(judgement, signedOffsetMs, targetBeat, bar, beatInBar, scored, 0);
    }
}