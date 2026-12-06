package com.neonpulse.client.gameplay;

import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.StageCatalog;
import com.neonpulse.client.model.RunTally;
import com.neonpulse.client.objects.player.Player;
import com.neonpulse.client.progression.ProgressionManager;
import com.neonpulse.client.rhythm.BeatJudgementEngine;
import com.neonpulse.client.rhythm.JudgementResult;
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.systems.SongClock;
import com.neonpulse.client.systems.SongConfig;
import com.neonpulse.game.CollisionDetector;
import com.neonpulse.game.GameManager;
import com.neonpulse.game.ScoreManager;

import java.util.UUID;


public final class GameplaySession {

    private final int levelIndex;
    private final LevelData levelData;
    private final SongConfig config;
    private final GameManager gameManager;
    private final ScoreManager scoreManager;
    private final Player player;
    private final SongClock songClock;
    private final BeatJudgementEngine judgementEngine;

    private boolean beatGuide = true;

    private float cameraX;

    public GameplaySession(
            int levelIndex,
            LevelData levelData,
            JudgementStrategy strategy
    ) {
        this.levelIndex = StageCatalog.clamp(levelIndex);
        this.levelData = levelData != null
                ? levelData
                : StageCatalog.levelFor(this.levelIndex);
        this.config = this.levelData.getConfig();
        this.gameManager = new GameManager();
        this.scoreManager = gameManager.getScoreManager();
        this.player = new Player(this.levelData);
        this.songClock = new SongClock(config);
        this.judgementEngine = new BeatJudgementEngine(
                this.levelData,
                scoreManager,
                strategy != null ? strategy : new StandardJudgementStrategy()
        );
    }

    public void start() {
        gameManager.startGame();
        songClock.start();
    }

    public void restart() {
        gameManager.resetGame();
        gameManager.startGame();
        judgementEngine.reset();
        player.reset();
        songClock.start();
        cameraX = 0f;
    }

    public void update(float delta) {
        if (!gameManager.isPlaying()) {
            return;
        }

        songClock.update(delta);
        cameraX = songClock.getCurrentBeat() * config.getPixelsPerBeat();
        player.setX(cameraX + LevelData.PLAYER_X);
        player.update(delta);
        judgementEngine.update(songClock.getEffectiveSongTime(), delta);

        if (CollisionDetector.isFallingOut(player.getHitbox(), 0f)
                || player.isDead()) {
            gameManager.endGame();
            songClock.pause();
        } else if (songClock.isFinished()) {
            gameManager.completeLevel();
            songClock.stop();
            ProgressionManager.unlockNextLevel(levelIndex);
        }
    }

    /**
     * Evaluates one jump input and applies it when the player can jump.
     * Returns the judgement produced by the active strategy.
     */
    public JudgementResult pressJump() {
        if (!gameManager.isPlaying()) {
            return null;
        }

        boolean canJump = player.canAcceptJumpInput();
        JudgementResult result = judgementEngine.evaluateInput(
                songClock.getEffectiveSongTime(),
                canJump
        );
        if (canJump) {
            player.jump();
        }
        return result;
    }

    public void togglePause() {
        if (gameManager.isPlaying()) {
            gameManager.pauseGame();
            songClock.pause();
        } else if (gameManager.getCurrentState() == GameManager.GameState.PAUSED) {
            gameManager.resumeGame();
            songClock.resume();
        }
    }

    public void adjustOffset(float deltaMs) {
        songClock.adjustCalibrationMs(deltaMs);
    }

    public void setBeatGuide(boolean beatGuide) {
        this.beatGuide = beatGuide;
    }

    public void setStrategy(JudgementStrategy strategy) {
        if (strategy != null) {
            judgementEngine.setStrategy(strategy);
        }
    }

    public GameplaySnapshot snapshot() {
        float beat = songClock.getCurrentBeat();
        boolean feedbackActive = judgementEngine.hasActiveFeedback();

        return new GameplaySnapshot(
                scoreManager.getScore(),
                scoreManager.getCombo(),
                songClock.getProgress(),
                songClock.getBeatProgress(),
                beatGuide,
                StageCatalog.stage(levelIndex).name(),
                config.beatToBarNumber(beat),
                (int) Math.floor(config.beatToBeatInBar(beat)),
                config.getBeatsPerBar(),
                config.getBpm(),
                judgementEngine.getStrategy().getName(),
                songClock.getCalibrationMs(),
                (float) scoreManager.getAccuracy(),
                judgementEngine.getStrategy(),
                config.getSecondsPerBeat(),
                feedbackActive ? judgementEngine.getLatestResult() : null,
                feedbackActive ? judgementEngine.getFeedbackAlpha() : 0f
        );
    }

    public RunSummary summary() {
        return new RunSummary(
                RunTally.score(
                        scoreManager.getPerfectCount(),
                        scoreManager.getGoodCount(),
                        isCompleted()
                ),
                scoreManager.getMaxCombo(),
                scoreManager.getPerfectCount(),
                scoreManager.getGoodCount(),
                scoreManager.getMissCount(),
                scoreManager.getPenaltyCount(),
                (float) scoreManager.getAccuracy()
        );
    }

    public RunTally tally() {
        long durationMs = Math.max(
                1L,
                Math.round(songClock.getEffectiveSongTime() * 1000f)
        );
        return new RunTally(
                UUID.randomUUID().toString(),
                config.getId(),
                scoreManager.getPerfectCount(),
                scoreManager.getGoodCount(),
                scoreManager.getMissCount(),
                durationMs,
                isCompleted()
        );
    }

    public void stop() {
        songClock.stop();
    }

    public boolean isPlaying() {
        return gameManager.isPlaying();
    }

    public boolean isPaused() {
        return gameManager.getCurrentState() == GameManager.GameState.PAUSED;
    }

    public boolean isGameOver() {
        return gameManager.getCurrentState() == GameManager.GameState.GAME_OVER;
    }

    public boolean isCompleted() {
        return gameManager.getCurrentState() == GameManager.GameState.LEVEL_COMPLETED;
    }

    public LevelData levelData() {
        return levelData;
    }

    public Player player() {
        return player;
    }

    public JudgementStrategy strategy() {
        return judgementEngine.getStrategy();
    }

    public int levelIndex() {
        return levelIndex;
    }

    public float cameraX() {
        return cameraX;
    }

    public float currentBeat() {
        return songClock.getCurrentBeat();
    }

    public float beatPulse() {
        return songClock.getBeatPulse();
    }
}
