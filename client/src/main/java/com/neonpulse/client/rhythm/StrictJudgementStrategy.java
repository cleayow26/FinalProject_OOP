package com.neonpulse.client.rhythm;

public class StrictJudgementStrategy implements JudgementStrategy {

    @Override
    public String getName() { return "STRICT"; }

    @Override
    public float getPerfectWindowMs() { return 40f; }

    @Override
    public float getGoodWindowMs() { return 90f; }

    @Override
    public float getMissWindowMs() { return 150f; }
}