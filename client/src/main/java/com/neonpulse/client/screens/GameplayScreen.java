package com.neonpulse.client.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.model.RunTally;
import com.neonpulse.client.level.LevelRenderer;
import com.neonpulse.client.objects.player.Player;
import com.neonpulse.client.progression.ProgressionManager;
import com.neonpulse.client.rhythm.BeatJudgementEngine;
import com.neonpulse.client.rhythm.Judgement;
import com.neonpulse.client.rhythm.JudgementResult;
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.rhythm.StrictJudgementStrategy;
import com.neonpulse.client.systems.SongClock;
import com.neonpulse.client.systems.SongConfig;
import com.neonpulse.client.ui.GameplayHud;
import com.neonpulse.game.CollisionDetector;
import com.neonpulse.game.GameManager;
import com.neonpulse.game.RhythmJudge;
import com.neonpulse.game.ScoreManager;

import java.util.UUID;

public class GameplayScreen extends ScreenAdapter {

    private static final float RESULTS_DELAY_SECONDS = 2.0f;
    private static final float BUTTON_WIDTH = 260f;
    private static final float BUTTON_HEIGHT = 46f;

    private final Game game;
    private final GameManager gameManager = new GameManager();
    private final ScoreManager scoreManager;
    private final int levelIndex;
    private final LevelData.DifficultyConfig difficulty;
    private final LevelData levelData;
    private final JudgementStrategy initialStrategy;

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private LevelRenderer levelRenderer;
    private GameplayHud hud;
    private SongClock songClock;
    private BeatJudgementEngine judgementEngine;
    private RhythmJudge rhythmJudge;
    private Player player;

    private float cameraX = 0f;
    private float resultsTimer = 0f;
    private boolean resultsOpened = false;
    private boolean disposed = false;
    private int lastMissCount = 0;

    private float screenWidth;
    private float screenHeight;

    public GameplayScreen(Game game) {
        this(game, 1);
    }

    public GameplayScreen(Game game, int levelIndex) {
        this(game, levelIndex, new StandardJudgementStrategy());
    }

    public GameplayScreen(Game game, int levelIndex, JudgementStrategy strategy) {
        this(game, levelIndex,
                LevelData.createStageLevel(normalizedConfig(levelIndex)),
                strategy);
    }

    public GameplayScreen(Game game, LevelData levelData) {
        this(game, 1, levelData, new StandardJudgementStrategy());
    }

    public GameplayScreen(Game game, LevelData levelData, JudgementStrategy strategy) {
        this(game, 1, levelData, strategy);
    }

    public GameplayScreen(Game game, int levelIndex, LevelData levelData,
                          JudgementStrategy strategy) {
        this.game = game;
        this.levelIndex = Math.max(0, Math.min(2, levelIndex));
        this.difficulty = LevelData.getDifficulty(this.levelIndex);
        SongConfig expectedConfig = normalizedConfig(this.levelIndex);
        this.levelData = levelData != null
                && Math.abs(levelData.getConfig().getBpm() - expectedConfig.getBpm()) < 0.01f
                && Math.abs(levelData.getConfig().getEndBar() - expectedConfig.getEndBar()) < 0.01f
                ? levelData
                : LevelData.createStageLevel(expectedConfig);
        this.initialStrategy = strategy;
        this.scoreManager = gameManager.getScoreManager();
    }

    static SongConfig normalizedConfig(int levelIndex) {
        int index = Math.max(0, Math.min(2, levelIndex));
        SongConfig base = index <= 0 ? SongConfig.stage1() : SongConfig.stage2();
        float bpm = LevelData.getDifficulty(index).bpm;
        String musicKey = base.getMusicKey();
        if (Math.abs(bpm - SongConfig.stage1().getBpm()) < 0.01f) {
            musicKey = SongConfig.stage1().getMusicKey();
        }
        return new SongConfig(
                base.getId(),
                base.getTitle(),
                base.getSubtitle(),
                musicKey,
                bpm,
                base.getBeatsPerBar(),
                base.getBar1OffsetSeconds(),
                base.getStartBar(),
                base.getEndBar(),
                base.getPixelsPerBeat(),
                base.getJumpDurationBeats()
        );
    }

    private boolean isGameOver() {
        return gameManager.getCurrentState() == GameManager.GameState.GAME_OVER;
    }

    private boolean isPaused() {
        return gameManager.getCurrentState() == GameManager.GameState.PAUSED;
    }

    private boolean isCompleted() {
        return gameManager.getCurrentState() == GameManager.GameState.LEVEL_COMPLETED;
    }

    @Override
    public void show() {
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        layout = new GlyphLayout();

        levelRenderer = new LevelRenderer(shapes);
        hud = new GameplayHud();
        songClock = new SongClock(levelData.getConfig());
        judgementEngine = new BeatJudgementEngine(
                levelData, scoreManager, initialStrategy);
        player = new Player(levelData);

        gameManager.startGame();
        rhythmJudge = new RhythmJudge(scoreManager);
        songClock.start();
        syncHud();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (keycode == Input.Keys.SPACE && gameManager.isPlaying()) {
                    boolean canJump = player.canAcceptJumpInput();
                    JudgementResult result = judgementEngine.evaluateInput(
                            songClock.getEffectiveSongTime(), canJump);
                    if (canJump) {
                        player.jump();
                    }
                    showResultOnHud(result);
                    return true;
                }

                if (keycode == Input.Keys.ESCAPE
                        && !isCompleted() && !isGameOver()) {
                    togglePause();
                    return true;
                }

                if (keycode == Input.Keys.R && !resultsOpened) {
                    restartLevel();
                    return true;
                }

                if (keycode == Input.Keys.ENTER && isCompleted()) {
                    openResults();
                    return true;
                }

                if (keycode == Input.Keys.ENTER && isGameOver()) {
                    openResults();
                    return true;
                }

                if (keycode == Input.Keys.L
                        && (isPaused() || isCompleted() || isGameOver())) {
                    openLevelSelect();
                    return true;
                }

                if (keycode == Input.Keys.M
                        && (isPaused() || isCompleted() || isGameOver())) {
                    returnToMenu();
                    return true;
                }

                if (keycode == Input.Keys.LEFT_BRACKET) {
                    songClock.adjustCalibrationMs(-10f);
                    return true;
                }

                if (keycode == Input.Keys.RIGHT_BRACKET) {
                    songClock.adjustCalibrationMs(10f);
                    return true;
                }

                if (keycode == Input.Keys.NUM_1) {
                    judgementEngine.setStrategy(new StandardJudgementStrategy());
                    return true;
                }

                if (keycode == Input.Keys.NUM_2) {
                    judgementEngine.setStrategy(new StrictJudgementStrategy());
                    return true;
                }

                return false;
            }

            @Override
            public boolean touchDown(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {

                float x = screenX;
                float y = Gdx.graphics.getHeight() - screenY;
                float buttonX = screenWidth / 2f - BUTTON_WIDTH / 2f;

                if (isCompleted() && !resultsOpened) {

                    if (insideButton(x, y, buttonX,
                            screenHeight / 2f + 22f,
                            BUTTON_WIDTH, BUTTON_HEIGHT)) {
                        openResults();
                        return true;
                    }

                    if (insideButton(x, y, buttonX,
                            screenHeight / 2f - 45f,
                            BUTTON_WIDTH, BUTTON_HEIGHT)) {
                        restartLevel();
                        return true;
                    }

                    if (insideButton(x, y, buttonX,
                            screenHeight / 2f - 102f,
                            BUTTON_WIDTH, BUTTON_HEIGHT)) {
                        openLevelSelect();
                        return true;
                    }

                    if (insideButton(x, y, buttonX,
                            screenHeight / 2f - 159f,
                            BUTTON_WIDTH, BUTTON_HEIGHT)) {
                        returnToMenu();
                        return true;
                    }

                    return true;
                }

                if (isGameOver() && !resultsOpened
                        && insideButton(x, y, buttonX,
                        screenHeight / 2f + 22f,
                        BUTTON_WIDTH, BUTTON_HEIGHT)) {
                    openResults();
                    return true;
                }

                if (isPaused()) {

                    if (insideButton(x, y, buttonX,
                            screenHeight / 2f + 22f,
                            BUTTON_WIDTH, BUTTON_HEIGHT)) {
                        togglePause();
                        return true;
                    }

                    if (insideButton(x, y, buttonX,
                            screenHeight / 2f - 35f,
                            BUTTON_WIDTH, BUTTON_HEIGHT)) {
                        restartLevel();
                        return true;
                    }

                    if (insideButton(x, y, buttonX,
                            screenHeight / 2f - 92f,
                            BUTTON_WIDTH, BUTTON_HEIGHT)) {
                        openLevelSelect();
                        return true;
                    }

                    if (insideButton(x, y, buttonX,
                            screenHeight / 2f - 149f,
                            BUTTON_WIDTH, BUTTON_HEIGHT)) {
                        returnToMenu();
                        return true;
                    }

                    return true;
                }

                if (gameManager.isPlaying()
                        && insideButton(x, y,
                        screenWidth - 85f, screenHeight - 65f, 55f, 45f)) {
                    togglePause();
                    return true;
                }

                return false;
            }
        });
    }

    @Override
    public void resize(int width, int height) {
        HdpiUtils.glViewport(0, 0, width, height);
        shapes.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        shapes.updateMatrices();
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
    }

    private void togglePause() {
        if (gameManager.isPlaying()) {
            gameManager.pauseGame();
            songClock.pause();
        } else if (isPaused()) {
            gameManager.resumeGame();
            songClock.resume();
        }
    }

    private void syncHud() {
        hud.setScore(scoreManager.getScore());
        hud.setCombo(scoreManager.getCombo());
    }

    private void showResultOnHud(JudgementResult result) {
        String label;

        if (result.isPenalty()) {
            label = "MISS";
        } else if (!result.scored()) {
            label = "GOOD";
        } else if (result.judgement() == Judgement.GOOD
                && Math.abs(result.signedOffsetMs())
                <= (judgementEngine.getStrategy().getPerfectWindowMs()
                    + judgementEngine.getStrategy().getGoodWindowMs()) / 2f) {
            label = "GREAT";
        } else {
            label = result.judgement().name();
        }

        hud.showJudgement(label);
        syncHud();
    }

    private boolean insideButton(
            float x,
            float y,
            float bx,
            float by,
            float width,
            float height
    ) {
        return x >= bx && x <= bx + width && y >= by && y <= by + height;
    }

    @Override
    public void render(float rawDelta) {

        float delta = Math.min(rawDelta, 0.05f);
        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();

        if (gameManager.isPlaying()) {
            songClock.update(delta);

            float currentBeat = songClock.getCurrentBeat();
            cameraX = currentBeat * levelData.getConfig().getPixelsPerBeat();

            player.setX(cameraX + LevelData.PLAYER_X);
            player.update(delta);

            judgementEngine.update(songClock.getEffectiveSongTime(), delta);

            if (scoreManager.getMissCount() > lastMissCount) {
                lastMissCount = scoreManager.getMissCount();
                hud.showJudgement("MISS");
            }

            if (CollisionDetector.isFallingOut(player.getHitbox(), 0f)
                    || player.isDead()) {
                gameManager.endGame();
                songClock.pause();
            } else if (songClock.isFinished()) {
                gameManager.completeLevel();
                songClock.stop();
                ProgressionManager.unlockNextLevel(levelIndex);
            }

            updateHud();
            hud.update(delta);
        } else if (isCompleted() && !resultsOpened) {
            hud.update(delta);
            resultsTimer += delta;
        }

        Gdx.gl.glClearColor(0.025f, 0.025f, 0.075f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        float currentBeat = songClock.getCurrentBeat();
        float beatPulse = songClock.getBeatPulse();

        drawBackground(beatPulse);
        levelRenderer.render(levelData, cameraX, currentBeat, beatPulse,
                screenWidth, screenHeight);
        drawPlayer();

        hud.render();

        drawProgress();
        drawStats();
        drawRhythmPulseBar(songClock.getBeatProgress(), beatPulse);
        drawJudgementPopup();
        drawPauseButton();

        if (isGameOver()) {
            drawOverlay();
            drawText(
                    "GAME OVER - ENTER: SAVE SCORE | R: RESTART"
                            + " | L: STAGE SELECT | M: MENU",
                    screenHeight / 2f + 100f,
                    Color.RED,
                    1.15f
            );
            drawButton("SAVE SCORE", screenWidth / 2f - BUTTON_WIDTH / 2f,
                    screenHeight / 2f + 22f,
                    BUTTON_WIDTH, BUTTON_HEIGHT, Color.CYAN);
        }

        if (isPaused()) {
            drawPauseMenu();
        }

        if (isCompleted() && !resultsOpened) {
            drawLevelComplete();
        }

        if (isCompleted() && !resultsOpened
                && resultsTimer >= RESULTS_DELAY_SECONDS) {
            openResults();
        }
    }

    private void updateHud() {
        hud.setProgress(songClock.getProgress());
        hud.setBeatPhase(songClock.getBeatProgress());
        syncHud();
    }

    private void drawBackground(float beatPulse) {
        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(0.08f, 0.2f, 0.32f, 0.35f);
        for (int x = 0; x < screenWidth; x += 64) {
            shapes.line(x, 0, x, screenHeight);
        }

        shapes.setColor(
                0.13f + beatPulse * 0.05f,
                0.09f,
                0.25f + beatPulse * 0.07f,
                0.4f
        );
        for (int y = (int) LevelData.GROUND_Y; y < screenHeight; y += 60) {
            shapes.line(0, y, screenWidth, y);
        }

        shapes.end();
    }

    private void drawPlayer() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        player.render(shapes, cameraX);
        shapes.end();
    }

    private void drawProgress() {
        float barWidth = screenWidth - 60f;
        float barY = screenHeight - 185f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.18f, 0.12f, 0.3f, 1f);
        shapes.rect(30f, barY, barWidth, 8f);
        shapes.setColor(0f, 0.85f, 1f, 1f);
        shapes.rect(30f, barY, barWidth * songClock.getProgress(), 8f);
        shapes.end();
    }

    private void drawStats() {
        SongConfig cfg = levelData.getConfig();

        batch.begin();

        font.getData().setScale(1.25f);
        font.setColor(Color.WHITE);
        String title = "NEON PULSE - " + cfg.getTitle();
        layout.setText(font, title);
        font.draw(batch, title,
                (screenWidth - layout.width) / 2f, screenHeight - 205f);

        font.getData().setScale(0.92f);
        font.setColor(Color.CYAN);
        String stats = String.format(
                "BAR %d.%d | SCORE: %d | COMBO: %dx | ACC: %.1f%% | [%s] | BPM: %.0f | OFFSET: %+.0fms",
                cfg.beatToBarNumber(songClock.getCurrentBeat()),
                (int) Math.floor(cfg.beatToBeatInBar(songClock.getCurrentBeat())),
                scoreManager.getScore(),
                scoreManager.getCombo(),
                scoreManager.getAccuracy(),
                judgementEngine.getStrategy().getName(),
                cfg.getBpm(),
                songClock.getCalibrationMs()
        );
        layout.setText(font, stats);
        font.draw(batch, stats,
                (screenWidth - layout.width) / 2f, screenHeight - 228f);

        font.getData().setScale(0.85f);
        font.setColor(Color.LIGHT_GRAY);
        String hint = "SPACE: JUMP ON BEAT | ESC: PAUSE | R: RESTART | L: STAGE SELECT"
                + " | M: MENU | 1/2: MODE | [/]: OFFSET";
        layout.setText(font, hint);
        font.draw(batch, hint,
                (screenWidth - layout.width) / 2f, screenHeight - 250f);

        batch.end();
    }

    private void drawRhythmPulseBar(float beatProgress, float beatPulse) {
        float barWidth = Math.min(460f, screenWidth - 80f);
        float barHeight = 20f;
        float barX = (screenWidth - barWidth) / 2f;
        float barY = 54f;
        float centerX = barX + barWidth / 2f;
        float halfBar = barWidth / 2f;

        JudgementStrategy strategy = judgementEngine.getStrategy();
        float maxBarMs = Math.max(strategy.getMissWindowMs(),
                levelData.getConfig().getSecondsPerBeat() * 500f);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.06f, 0.04f, 0.14f, 0.9f);
        shapes.rect(barX, barY, barWidth, barHeight);

        float goodHalfPx = (strategy.getGoodWindowMs() / maxBarMs) * halfBar;
        shapes.setColor(0.3f, 0.85f, 0.35f, 0.20f);
        shapes.rect(centerX - goodHalfPx, barY, goodHalfPx * 2f, barHeight);

        float perfectHalfPx = (strategy.getPerfectWindowMs() / maxBarMs) * halfBar;
        shapes.setColor(0f, 0.9f, 1f, 0.30f + beatPulse * 0.20f);
        shapes.rect(centerX - perfectHalfPx, barY, perfectHalfPx * 2f, barHeight);

        for (int i = 0; i < 2; i++) {
            float beatsRemaining = (1f - beatProgress) + i;
            float norm = beatsRemaining / 2f;
            float offset = norm * halfBar;
            float alpha = 1f - norm * 0.65f;
            float tickW = 4f + (1f - norm) * 3f;

            shapes.setColor(0f, 0.9f, 1f, alpha);
            shapes.rect(centerX - offset - tickW / 2f, barY - 4f, tickW, barHeight + 8f);
            shapes.rect(centerX + offset - tickW / 2f, barY - 4f, tickW, barHeight + 8f);
        }

        float receptorW = 4f + beatPulse * 6f;
        shapes.setColor(1f, 0.95f, 0.4f, 0.95f);
        shapes.rect(centerX - receptorW / 2f, barY - 6f, receptorW, barHeight + 12f);

        if (judgementEngine.hasActiveFeedback()) {
            JudgementResult res = judgementEngine.getLatestResult();
            float clampedMs = Math.max(-maxBarMs, Math.min(maxBarMs, res.signedOffsetMs()));
            float hitX = centerX + (clampedMs / maxBarMs) * halfBar;
            Color c = judgementColor(res);
            shapes.setColor(c.r, c.g, c.b, judgementEngine.getFeedbackAlpha());
            shapes.rect(hitX - 3f, barY - 8f, 6f, barHeight + 16f);
        }

        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawJudgementPopup() {
        if (!judgementEngine.hasActiveFeedback()) {
            return;
        }
        JudgementResult res = judgementEngine.getLatestResult();
        float alpha = judgementEngine.getFeedbackAlpha();
        float rise = (1f - alpha) * 28f;
        Color baseColor = judgementColor(res);

        batch.begin();

        font.getData().setScale(res.scored() || res.isPenalty() ? 2.0f : 1.4f);
        font.setColor(baseColor.r, baseColor.g, baseColor.b, alpha);
        String label = res.getHeaderLabel();
        layout.setText(font, label);
        font.draw(batch, label, (screenWidth - layout.width) / 2f, screenHeight * 0.72f + rise);

        font.getData().setScale(1.05f);
        font.setColor(1f, 1f, 1f, alpha * 0.9f);
        String timing = res.getTimingLabel();
        layout.setText(font, timing);
        font.draw(batch, timing, (screenWidth - layout.width) / 2f, screenHeight * 0.72f - 28f + rise);

        batch.end();
    }

    private Color judgementColor(JudgementResult result) {
        if (result.isPenalty()) {
            return Color.ORANGE;
        }
        if (!result.scored()) {
            return Color.LIGHT_GRAY;
        }
        return switch (result.judgement()) {
            case PERFECT -> Color.CYAN;
            case GOOD -> Color.LIME;
            case MISS -> Color.SCARLET;
        };
    }

    private void drawPauseButton() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.35f, 0.12f, 0.55f, 1f);
        shapes.rect(screenWidth - 85f, screenHeight - 65f, 55f, 45f);
        shapes.end();

        batch.begin();
        font.getData().setScale(1.2f);
        font.setColor(Color.WHITE);
        font.draw(batch, "II", screenWidth - 68f, screenHeight - 35f);
        batch.end();
    }

    private void drawPauseMenu() {
        drawOverlay();
        drawPanel(screenWidth / 2f - 180f, screenHeight / 2f - 175f, 360f, 355f);

        drawButton("RESUME", screenWidth / 2f - 130f, screenHeight / 2f + 22f,
                BUTTON_WIDTH, BUTTON_HEIGHT, Color.CYAN);
        drawButton("RESTART", screenWidth / 2f - 130f, screenHeight / 2f - 35f,
                BUTTON_WIDTH, BUTTON_HEIGHT, Color.MAGENTA);
        drawButton("STAGE SELECT", screenWidth / 2f - 130f, screenHeight / 2f - 92f,
                BUTTON_WIDTH, BUTTON_HEIGHT, Color.YELLOW);
        drawButton("MAIN MENU", screenWidth / 2f - 130f, screenHeight / 2f - 149f,
                BUTTON_WIDTH, BUTTON_HEIGHT, Color.PURPLE);

        drawTitle("PAUSED", screenHeight / 2f + 135f);
    }

    private void drawLevelComplete() {
        drawOverlay();
        drawPanel(screenWidth / 2f - 220f, screenHeight / 2f - 200f, 440f, 420f);

        drawTitle("LEVEL COMPLETE!", screenHeight / 2f + 165f);

        drawText(
                String.format("SCORE: %d | MAX COMBO: %d | ACC: %.1f%%",
                        scoreManager.getScore(), scoreManager.getMaxCombo(),
                        scoreManager.getAccuracy()),
                screenHeight / 2f + 110f,
                Color.CYAN,
                1.0f
        );

        drawText(
                String.format("PERFECT: %d | GOOD: %d | MISS: %d | SPAM: %d",
                        scoreManager.getPerfectCount(),
                        scoreManager.getGoodCount(), scoreManager.getMissCount(),
                        scoreManager.getPenaltyCount()),
                screenHeight / 2f + 78f,
                Color.LIGHT_GRAY,
                0.95f
        );

        drawButton("VIEW RESULTS", screenWidth / 2f - 130f, screenHeight / 2f + 22f,
                BUTTON_WIDTH, BUTTON_HEIGHT, Color.CYAN);
        drawButton("RETRY", screenWidth / 2f - 130f, screenHeight / 2f - 45f,
                BUTTON_WIDTH, BUTTON_HEIGHT, Color.MAGENTA);
        drawButton("STAGE SELECT", screenWidth / 2f - 130f, screenHeight / 2f - 102f,
                BUTTON_WIDTH, BUTTON_HEIGHT, Color.YELLOW);
        drawButton("MAIN MENU", screenWidth / 2f - 130f, screenHeight / 2f - 159f,
                BUTTON_WIDTH, BUTTON_HEIGHT, Color.PURPLE);
    }

    private void drawOverlay() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.8f);
        shapes.rect(0f, 0f, screenWidth, screenHeight);
        shapes.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawPanel(float x, float y, float width, float height) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.055f, 0.19f, 1f);
        shapes.rect(x, y, width, height);
        shapes.setColor(Color.CYAN);
        shapes.rect(x, y + height - 4f, width, 4f);
        shapes.end();
    }

    private void drawButton(String text, float x, float y, float width, float height,
                            Color accent) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.20f, 0.09f, 0.34f, 1f);
        shapes.rect(x, y, width, height);
        shapes.setColor(accent);
        shapes.rect(x, y + height - 3f, width, 3f);
        shapes.end();

        batch.begin();
        font.getData().setScale(1.2f);
        font.setColor(Color.WHITE);
        layout.setText(font, text);
        font.draw(batch, text,
                x + (width - layout.width) / 2f,
                y + (height + layout.height) / 2f);
        batch.end();
    }

    private void drawTitle(String text, float y) {
        drawText(text, y, Color.WHITE, 2.1f);
    }

    private void drawText(String text, float y, Color color, float scale) {
        batch.begin();
        font.getData().setScale(scale);
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, text, (screenWidth - layout.width) / 2f, y);
        batch.end();
    }

    private String calculateGrade(float accuracy) {
        if (accuracy >= 95f) {
            return "S";
        }
        if (accuracy >= 85f) {
            return "A";
        }
        if (accuracy >= 70f) {
            return "B";
        }
        if (accuracy >= 50f) {
            return "C";
        }
        return "D";
    }

    private void restartLevel() {
        gameManager.resetGame();
        gameManager.startGame();
        scoreManager.reset();
        rhythmJudge = new RhythmJudge(scoreManager);
        judgementEngine.reset();
        player.reset();
        songClock.start();

        hud.setScore(0);
        hud.setCombo(0);
        hud.resetCombo();

        cameraX = 0f;
        resultsTimer = 0f;
        resultsOpened = false;
        lastMissCount = 0;
        syncHud();
    }

    private void openResults() {
        if (resultsOpened) {
            return;
        }
        resultsOpened = true;
        long durationMs = Math.max(1L, Math.round(songClock.getEffectiveSongTime() * 1000f));
        songClock.stop();

        if (game instanceof NeonPulseGame app) {
            RunTally tally = new RunTally(
                    UUID.randomUUID().toString(),
                    levelData.getConfig().getId(),
                    scoreManager.getPerfectCount(),
                    scoreManager.getGoodCount(),
                    scoreManager.getMissCount(),
                    durationMs,
                    isCompleted());
            app.showResult(tally, isCompleted(), levelIndex, judgementEngine.getStrategy());
            return;
        }

        float accuracy = (float) Math.max(0f,
                Math.min(100f, scoreManager.getAccuracy()));
        int good = scoreManager.getGoodCount();
        int miss = scoreManager.getMissCount() + scoreManager.getPenaltyCount();

        game.setScreen(new GameOverScreen(
                game,
                scoreManager.getScore(),
                scoreManager.getMaxCombo(),
                scoreManager.getPerfectCount(),
                0,
                good,
                miss,
                accuracy,
                calculateGrade(accuracy),
                levelIndex,
                judgementEngine.getStrategy()
        ));
        dispose();
    }

    private void openLevelSelect() {
        songClock.stop();
        game.setScreen(new LevelSelectScreen(game));
        dispose();
    }

    private void returnToMenu() {
        songClock.stop();
        if (game instanceof NeonPulseGame app) {
            app.showMenu();
        } else {
            game.setScreen(new MainMenuScreen(game));
        }
        dispose();
    }

    @Override
    public void hide() {
        disposeResources();
    }

    @Override
    public void dispose() {
        disposeResources();
    }

    private void disposeResources() {
        if (disposed) {
            return;
        }
        disposed = true;

        if (judgementEngine != null) {
            judgementEngine.reset();
        }
        if (songClock != null) {
            songClock.stop();
        }
        if (shapes != null) shapes.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
        if (hud != null) hud.dispose();
    }
}
