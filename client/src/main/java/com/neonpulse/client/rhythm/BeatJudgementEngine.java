package com.neonpulse.client.rhythm;

import com.neonpulse.client.level.BeatCue;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.systems.SongConfig;
import com.neonpulse.game.ScoreManager;

public class BeatJudgementEngine {

    private static final float FEEDBACK_DURATION_SEC = 0.80f;

    private final LevelData level;
    private final ScoreManager scoreManager;
    private JudgementStrategy strategy;

    private JudgementResult latestResult;
    private float feedbackTimer = 0f;

    public BeatJudgementEngine(LevelData level, ScoreManager scoreManager, JudgementStrategy strategy) {
        this.level = level;
        this.scoreManager = scoreManager;
        this.strategy = strategy;
    }

    public void setStrategy(JudgementStrategy strategy) {
        this.strategy = strategy;
    }

    public JudgementStrategy getStrategy() {
        return strategy;
    }


    public JudgementResult evaluateInput(float effectiveSongTime, boolean canAcceptJumpInput) {
        SongConfig config = level.getConfig();
        float maxCueGrabSec = Math.min(config.getSecondsPerBeat() * 0.48f, strategy.getMissWindowMs() / 1000f);

        BeatCue closestCue = null;
        float closestAbsSec = Float.MAX_VALUE;
        float closestSignedSec = 0f;

        if (canAcceptJumpInput) {
            for (BeatCue cue : level.getBeatCues()) {
                if (cue.isResolved()) {
                    continue;
                }
                float cueTime = config.beatToSongTime(cue.getBeat());
                float signedSec = effectiveSongTime - cueTime;
                float absSec = Math.abs(signedSec);
                if (absSec <= maxCueGrabSec && absSec < closestAbsSec) {
                    closestAbsSec = absSec;
                    closestSignedSec = signedSec;
                    closestCue = cue;
                }
            }
        }

        if (closestCue != null) {
            JudgementResult result = strategy.evaluate(
                    closestSignedSec * 1000f,
                    closestCue.getBeat(),
                    closestCue.getBar(),
                    closestCue.getBeatInBar(),
                    true
            );
            closestCue.markJudged(result.judgement());
            recordScoredResult(result);
            return result;
        }

        float currentBeat = config.songTimeToBeat(effectiveSongTime);
        float nearestBeat = Math.round(currentBeat);
        float beatTime = config.beatToSongTime(nearestBeat);
        float signedMs = (effectiveSongTime - beatTime) * 1000f;
        float absMs = Math.abs(signedMs);

        int bar = config.beatToBarNumber(nearestBeat);
        float beatInBar = config.beatToBeatInBar(nearestBeat);

        if (!canAcceptJumpInput || absMs > strategy.getFreeJumpMaxDelayMs()) {
            int penalty = strategy.getSpamPenaltyPoints();
            scoreManager.applyPenalty(penalty);
            JudgementResult penaltyResult = new JudgementResult(
                    Judgement.MISS,
                    signedMs,
                    nearestBeat,
                    bar,
                    beatInBar,
                    false,
                    penalty
            );
            showFeedbackOnly(penaltyResult);
            return penaltyResult;
        }

        JudgementResult onBeatHop = new JudgementResult(
                Judgement.GOOD,
                signedMs,
                nearestBeat,
                bar,
                beatInBar,
                false,
                0
        );
        showFeedbackOnly(onBeatHop);
        return onBeatHop;
    }

    public void update(float effectiveSongTime, float delta) {
        if (feedbackTimer > 0f) {
            feedbackTimer = Math.max(0f, feedbackTimer - delta);
        }

        SongConfig config = level.getConfig();
        float missWindowSec = strategy.getMissWindowMs() / 1000f;

        for (BeatCue cue : level.getBeatCues()) {
            if (cue.isResolved()) {
                continue;
            }
            float cueTime = config.beatToSongTime(cue.getBeat());
            if (effectiveSongTime > cueTime + missWindowSec) {
                cue.markMissed();
                JudgementResult miss = new JudgementResult(
                        Judgement.MISS,
                        strategy.getMissWindowMs(),
                        cue.getBeat(),
                        cue.getBar(),
                        cue.getBeatInBar(),
                        true,
                        0
                );
                recordScoredResult(miss);
            }
        }
    }

    private void recordScoredResult(JudgementResult result) {
        switch (result.judgement()) {
            case PERFECT -> scoreManager.registerPerfect();
            case GOOD -> scoreManager.registerGood();
            case MISS -> scoreManager.registerMiss();
        }
        showFeedbackOnly(result);
    }

    private void showFeedbackOnly(JudgementResult result) {
        latestResult = result;
        feedbackTimer = FEEDBACK_DURATION_SEC;
    }

    public void reset() {
        level.resetCues();
        latestResult = null;
        feedbackTimer = 0f;
    }

    public JudgementResult getLatestResult() { return latestResult; }
    public float getFeedbackAlpha() { return feedbackTimer / FEEDBACK_DURATION_SEC; }
    public boolean hasActiveFeedback() { return latestResult != null && feedbackTimer > 0f; }
}