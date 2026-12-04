package com.neonpulse.client.level;

import com.neonpulse.client.rhythm.Judgement;

public class BeatCue {

    private final float beat;
    private final int bar;
    private final float beatInBar;
    private final float worldX;
    private final float y;

    private Judgement result;

    public BeatCue(float beat, int bar, float beatInBar, float worldX, float y) {
        this.beat = beat;
        this.bar = bar;
        this.beatInBar = beatInBar;
        this.worldX = worldX;
        this.y = y;
    }

    public boolean isResolved() {
        return result != null;
    }

    public void markJudged(Judgement judgement) {
        this.result = judgement;
    }

    public void markMissed() {
        this.result = Judgement.MISS;
    }

    public void reset() {
        this.result = null;
    }

    public float getBeat() { return beat; }
    public int getBar() { return bar; }
    public float getBeatInBar() { return beatInBar; }
    public float getWorldX() { return worldX; }
    public float getY() { return y; }
    public Judgement getResult() { return result; }
}