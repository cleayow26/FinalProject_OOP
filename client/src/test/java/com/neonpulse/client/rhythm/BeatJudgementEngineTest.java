package com.neonpulse.client.rhythm;

import com.neonpulse.client.level.BeatCue;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.systems.SongConfig;
import com.neonpulse.game.ScoreManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BeatJudgementEngineTest {

    private static final SongConfig CONFIG = SongConfig.stage1();
    private static final float CUE_BEAT = 4f; // bar 2, beat 1
    private static final float CUE_TIME = CONFIG.beatToSongTime(CUE_BEAT);

    @Test
    void perfectTimingScoresPerfect() {
        LevelData level = levelWithOneCue();
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        JudgementResult result = engine.evaluateInput(CUE_TIME + 0.040f, true);

        assertEquals(Judgement.PERFECT, result.judgement());
        assertTrue(result.scored());
        assertFalse(result.isPenalty());
        assertEquals("PERFECT", result.getHeaderLabel());
        assertEquals(1, scores.getPerfectCount());
        assertEquals(1, scores.getCombo());
        assertTrue(scores.getScore() > 0);
    }

    @Test
    void goodTimingScoresGood() {
        LevelData level = levelWithOneCue();
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        JudgementResult result = engine.evaluateInput(CUE_TIME + 0.100f, true);

        assertEquals(Judgement.GOOD, result.judgement());
        assertTrue(result.scored());
        assertEquals("GOOD", result.getHeaderLabel());
        assertEquals(1, scores.getGoodCount());
        assertEquals(1, scores.getCombo());
        assertTrue(scores.getScore() > 0);
    }

    @Test
    void lateButInsideMissWindowScoresMiss() {
        LevelData level = levelWithOneCue();
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        JudgementResult result = engine.evaluateInput(CUE_TIME + 0.180f, true);

        assertEquals(Judgement.MISS, result.judgement());
        assertTrue(result.scored());
        assertEquals("MISS", result.getHeaderLabel());
        assertEquals(1, scores.getMissCount());
        assertEquals(0, scores.getCombo());
        assertTrue(level.getBeatCues().get(0).isResolved());
    }

    @Test
    void strictModeUsesTighterWindows() {
        LevelData standardLevel = levelWithOneCue();
        BeatJudgementEngine standard = new BeatJudgementEngine(
                standardLevel, new ScoreManager(), new StandardJudgementStrategy());
        assertEquals(
                Judgement.GOOD,
                standard.evaluateInput(CUE_TIME + 0.100f, true).judgement()
        );

        LevelData strictLevel = levelWithOneCue();
        BeatJudgementEngine strict = new BeatJudgementEngine(
                strictLevel, new ScoreManager(), new StrictJudgementStrategy());
        assertEquals(
                Judgement.MISS,
                strict.evaluateInput(CUE_TIME + 0.100f, true).judgement()
        );
    }

    @Test
    void pressOutsideCueWindowAppliesSpamPenaltyThenAutoMisses() {
        LevelData level = levelWithOneCue();
        BeatCue cue = level.getBeatCues().get(0);
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        JudgementResult result = engine.evaluateInput(CUE_TIME + 0.250f, true);

        assertTrue(result.isPenalty());
        assertEquals(Judgement.MISS, result.judgement());
        assertFalse(result.scored());
        assertEquals(50, result.penaltyPoints());
        assertEquals(1, scores.getPenaltyCount());
        assertFalse(cue.isResolved());

        engine.update(CUE_TIME + 0.250f, 0.016f);

        assertTrue(cue.isResolved());
        assertEquals(Judgement.MISS, cue.getResult());
        assertEquals(1, scores.getMissCount());
        assertEquals(1, scores.getPenaltyCount());
    }

    @Test
    void onBeatHopIsFreeAndUnscored() {
        LevelData level = emptyLevel();
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        JudgementResult result = engine.evaluateInput(CUE_TIME + 0.030f, true);

        assertEquals(Judgement.GOOD, result.judgement());
        assertFalse(result.scored());
        assertFalse(result.isPenalty());
        assertEquals("ON-BEAT HOP", result.getHeaderLabel());
        assertEquals(0, scores.getScore());
        assertEquals(0, scores.getCombo());
        assertEquals(0, scores.getPerfectCount());
        assertEquals(0, scores.getGoodCount());
    }

    @Test
    void offBeatPressWithoutACueAppliesSpamPenalty() {
        LevelData level = emptyLevel();
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        JudgementResult result = engine.evaluateInput(CUE_TIME + 0.200f, true);

        assertTrue(result.isPenalty());
        assertEquals(50, result.penaltyPoints());
        assertEquals("OFF-BEAT SPAM -50", result.getHeaderLabel());
        assertEquals(1, scores.getPenaltyCount());
        assertEquals(0, scores.getCombo());
    }

    @Test
    void resolvedCueCannotBeScoredTwice() {
        LevelData level = levelWithOneCue();
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        engine.evaluateInput(CUE_TIME, true);
        JudgementResult second = engine.evaluateInput(CUE_TIME, true);

        assertFalse(second.scored());
        assertEquals("ON-BEAT HOP", second.getHeaderLabel());
        assertEquals(1, scores.getPerfectCount());
        assertEquals(1, scores.getCombo());
    }

    @Test
    void autoMissOnlyCountsOnce() {
        LevelData level = levelWithOneCue();
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        engine.update(CUE_TIME + 0.211f, 0.016f);
        engine.update(CUE_TIME + 0.400f, 0.016f);

        assertEquals(1, scores.getMissCount());
        assertEquals(Judgement.MISS, level.getBeatCues().get(0).getResult());
    }

    @Test
    void resetClearsCueStateAndFeedback() {
        LevelData level = levelWithOneCue();
        ScoreManager scores = new ScoreManager();
        BeatJudgementEngine engine = new BeatJudgementEngine(
                level, scores, new StandardJudgementStrategy());

        engine.evaluateInput(CUE_TIME, true);
        assertTrue(engine.hasActiveFeedback());
        assertTrue(level.getBeatCues().get(0).isResolved());

        engine.reset();
        scores.reset();

        assertFalse(engine.hasActiveFeedback());
        assertFalse(level.getBeatCues().get(0).isResolved());
        assertNotNull(engine.getStrategy());

        engine.evaluateInput(CUE_TIME, true);
        assertEquals(1, scores.getPerfectCount());
    }

    @Test
    void accuracyWeightsPerfectGoodAndMiss() {
        ScoreManager scores = new ScoreManager();
        scores.registerPerfect();
        scores.registerGood();
        scores.registerMiss();

        assertEquals(50.0, scores.getAccuracy(), 0.001);
    }

    private LevelData levelWithOneCue() {
        LevelData.Builder builder = new LevelData.Builder(CONFIG);
        builder.addBeatCueAt(2, 1, LevelData.GROUND_Y);
        return builder.build();
    }

    private LevelData emptyLevel() {
        return new LevelData.Builder(CONFIG).build();
    }
}
