package com.neonpulse.client.rhythm;

public class StandardJudgementStrategy implements JudgementStrategy {

    private static final float PERFECT_MS = 60f;
    private static final float GOOD_MS = 130f;
    private static final float MISS_MS = 210f;
    private static final float FREE_JUMP_MAX_DELAY_MS = 85f;
    private static final int SPAM_PENALTY_POINTS = 50;

    @Override
    public String getName() {
        return "STANDARD";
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