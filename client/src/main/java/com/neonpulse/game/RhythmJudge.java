package com.neonpulse.game;

public class RhythmJudge {

    private static final float BPM = 120f;
    private static final float PERFECT_WINDOW = 0.08f;
    private static final float GOOD_WINDOW = 0.16f;

    private final ScoreManager scoreManager;

    public RhythmJudge(ScoreManager scoreManager) {
        this.scoreManager = scoreManager;
    }

    public String judge(float elapsedTime) {
        float beatDuration = 60f / BPM;
        float timeInBeat = elapsedTime % beatDuration;

        float distanceFromBeat = Math.min(
            timeInBeat,
            beatDuration - timeInBeat
        );

        if (distanceFromBeat <= PERFECT_WINDOW) {
            scoreManager.registerPerfect();
            return "PERFECT";
        }

        if (distanceFromBeat <= GOOD_WINDOW) {
            scoreManager.registerGood();
            return "GOOD";
        }

        scoreManager.registerMiss();
        return "MISS";
    }
}
