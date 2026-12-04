package com.neonpulse.client.rhythm;

public record JudgementResult(
        Judgement judgement,
        float signedOffsetMs,
        float targetBeat,
        int bar,
        float beatInBar,
        boolean scored,
        int penaltyPoints
) {

    public boolean isPenalty() {
        return penaltyPoints > 0;
    }

    public String getHeaderLabel() {
        if (isPenalty()) {
            return "OFF-BEAT SPAM -" + penaltyPoints;
        }
        if (!scored) {
            return "ON-BEAT HOP";
        }
        return judgement.name();
    }

    public String getTimingLabel() {
        float absMs = Math.abs(signedOffsetMs);
        String direction = absMs < 3f ? "ON BEAT"
                : (signedOffsetMs < 0f ? String.format("%.0fms EARLY", absMs)
                : String.format("%.0fms LATE", absMs));
        return String.format("BAR %d.%d | %s", bar, (int) Math.floor(beatInBar), direction);
    }
}