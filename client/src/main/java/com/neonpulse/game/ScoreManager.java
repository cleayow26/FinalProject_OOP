package com.neonpulse.game;

public class ScoreManager {

    private static final int PERFECT_POINTS = 100;
    private static final int GOOD_POINTS = 50;

    private int score;
    private int combo;
    private int maxCombo;
    private int perfectCount;
    private int goodCount;
    private int missCount;
    private int penaltyCount;

    public ScoreManager() {
        reset();
    }

    public void registerPerfect() {
        perfectCount++;
        combo++;
        if (combo > maxCombo) {
            maxCombo = combo;
        }
        score += PERFECT_POINTS + Math.min(combo * 5, 100);
    }

    public void registerGood() {
        goodCount++;
        combo++;
        if (combo > maxCombo) {
            maxCombo = combo;
        }
        score += GOOD_POINTS + Math.min(combo * 2, 50);
    }

    public void registerMiss() {
        missCount++;
        combo = 0;
    }

    public void applyPenalty(int points) {
        if (points <= 0) {
            return;
        }
        score = Math.max(0, score - points);
        combo = 0;
        penaltyCount++;
    }

    public void reset() {
        score = 0;
        combo = 0;
        maxCombo = 0;
        perfectCount = 0;
        goodCount = 0;
        missCount = 0;
        penaltyCount = 0;
    }

    public double getAccuracy() {
        int totalCues = perfectCount + goodCount + missCount;
        if (totalCues == 0) {
            return 100.0;
        }
        double weighted = perfectCount * 1.0 + goodCount * 0.5;
        return (weighted / totalCues) * 100.0;
    }

    public int getScore() { return score; }
    public int getCombo() { return combo; }
    public int getMaxCombo() { return maxCombo; }
    public int getPerfectCount() { return perfectCount; }
    public int getGoodCount() { return goodCount; }
    public int getMissCount() { return missCount; }
    public int getPenaltyCount() { return penaltyCount; }
}