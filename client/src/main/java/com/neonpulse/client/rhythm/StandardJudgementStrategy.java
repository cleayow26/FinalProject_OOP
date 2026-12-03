package com.neonpulse.client.rhythm;

public class StandardJudgementStrategy implements JudgementStrategy {

    @Override
    public String getName() { return "STANDARD"; }

    @Override
    public float getPerfectWindowMs() { return 65f; }

    @Override
    public float getGoodWindowMs() { return 130f; }

    @Override
    public float getMissWindowMs() { return 190f; }
}