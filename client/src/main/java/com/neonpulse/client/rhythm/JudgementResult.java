package com.neonpulse.client.rhythm;

public record JudgementResult(
        Judgement judgement,
        float signedOffsetMs,
        float targetBeat,
        int targetBar,
        float beatInBar,
        boolean scored
) {
    public String getHeaderLabel() {
        return scored ? judgement.name() : "FREE JUMP";
    }

    public String getTimingLabel() {
        if (Math.abs(signedOffsetMs) < 10f) {
            return "ON BEAT";
        }
        int rounded = Math.round(signedOffsetMs);
        return rounded < 0 ? (rounded + "ms EARLY") : ("+" + rounded + "ms LATE");
    }
}