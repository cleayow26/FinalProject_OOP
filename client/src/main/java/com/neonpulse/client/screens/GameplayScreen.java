package com.neonpulse.client.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.LevelRenderer;
import com.neonpulse.client.objects.player.Player;
import com.neonpulse.client.rhythm.BeatJudgementEngine;
import com.neonpulse.client.rhythm.JudgementResult;
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.rhythm.StrictJudgementStrategy;
import com.neonpulse.client.systems.SongClock;
import com.neonpulse.client.systems.SongConfig;
import com.neonpulse.game.CollisionDetector;
import com.neonpulse.game.ScoreManager;

public class GameplayScreen extends ScreenAdapter {

    private final Game game;
    private final LevelData levelData;

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private LevelRenderer levelRenderer;
    private SongClock songClock;
    private ScoreManager scoreManager;
    private BeatJudgementEngine judgementEngine;
    private Player player;

    private boolean gameOver = false;
    private float cameraX = 0f;

    private boolean paused = false;
    private boolean completed = false;

    private float screenWidth;
    private float screenHeight;

    public GameplayScreen(Game game) {
        this(game, LevelData.createStageLevel(SongConfig.stage1()));
    }

    public GameplayScreen(Game game, LevelData levelData) {
        this.game = game;
        this.levelData = levelData;
    }

    @Override
    public void show() {

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        layout = new GlyphLayout();

        levelRenderer = new LevelRenderer(shapes);
        songClock = new SongClock(levelData.getConfig());
        scoreManager = new ScoreManager();
        judgementEngine = new BeatJudgementEngine(
                levelData,
                scoreManager,
                new StandardJudgementStrategy()
        );
        player = new Player(levelData);

        songClock.start();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (keycode == Input.Keys.SPACE
                        && !paused && !completed && !gameOver) {
                    if (player.canAcceptJumpInput()) {
                        judgementEngine.evaluateInput(songClock.getEffectiveSongTime());
                    }
                    player.jump();
                    return true;
                }

                if (keycode == Input.Keys.ESCAPE && !completed && !gameOver) {
                    paused = !paused;
                    if (paused) {
                        songClock.pause();
                    } else {
                        songClock.resume();
                    }
                    return true;
                }

                if (keycode == Input.Keys.R) {
                    restartLevel();
                    return true;
                }

                if (keycode == Input.Keys.M && (paused || completed || gameOver)) {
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

                float width = Gdx.graphics.getWidth();
                float height = Gdx.graphics.getHeight();

                if (completed) {

                    if (insideButton(
                            x, y,
                            width / 2f - 130,
                            height / 2f - 65,
                            260, 55)) {

                        restartLevel();
                        return true;
                    }

                    if (insideButton(
                            x, y,
                            width / 2f - 130,
                            height / 2f - 135,
                            260, 55)) {

                        returnToMenu();
                        return true;
                    }

                    return true;
                }

                if (paused) {

                    if (insideButton(
                            x, y,
                            width / 2f - 130,
                            height / 2f + 5,
                            260, 50)) {

                        paused = false;
                        songClock.resume();
                        return true;
                    }

                    if (insideButton(
                            x, y,
                            width / 2f - 130,
                            height / 2f - 60,
                            260, 50)) {

                        restartLevel();
                        return true;
                    }

                    if (insideButton(
                            x, y,
                            width / 2f - 130,
                            height / 2f - 125,
                            260, 50)) {

                        returnToMenu();
                        return true;
                    }

                    return true;
                }


                if (!gameOver && insideButton(
                        x, y,
                        width - 85,
                        height - 65,
                        55, 45)) {

                    paused = true;
                    songClock.pause();
                    return true;
                }

                return false;
            }
        });
    }

    private boolean insideButton(
            float x,
            float y,
            float bx,
            float by,
            float width,
            float height
    ) {

        return x >= bx
                && x <= bx + width
                && y >= by
                && y <= by + height;
    }

    @Override
    public void render(float rawDelta) {

        float delta = Math.min(rawDelta, 0.05f);
        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();

        if (!paused && !completed && !gameOver) {
            songClock.update(delta);
            float currentBeat = songClock.getCurrentBeat();

            cameraX = currentBeat * levelData.getConfig().getPixelsPerBeat();

            player.setX(cameraX + LevelData.PLAYER_X);
            player.update(delta);

            judgementEngine.update(songClock.getEffectiveSongTime(), delta);

            if (CollisionDetector.isFallingOut(player.getHitbox(), 0f)) {
                gameOver = true;
                songClock.pause();
            }

            if (player.isDead()) {
                gameOver = true;
                songClock.pause();
            } else if (!gameOver && songClock.isFinished()) {
                completed = true;
                songClock.stop();
            }
        }

        Gdx.gl.glClearColor(
                0.025f,
                0.025f,
                0.075f,
                1f
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        float currentBeat = songClock.getCurrentBeat();
        float beatPulse = songClock.getBeatPulse();

        drawBackground(beatPulse);

        levelRenderer.render(levelData, cameraX, currentBeat, beatPulse, screenWidth, screenHeight);

        drawPlayer();

        drawRhythmPulseBar(songClock.getBeatProgress(), beatPulse);

        drawJudgementPopup();

        drawHUD(currentBeat);

        if (gameOver) {
            drawOverlay();
            drawText(
                    "GAME OVER - PRESS R TO RESTART",
                    screenHeight / 2f,
                    Color.RED,
                    1.3f
            );
        }

        if (paused) {
            drawPauseMenu();
        }

        if (completed) {
            drawLevelComplete();
        }
    }

    private void drawBackground(float beatPulse) {

        shapes.begin(ShapeRenderer.ShapeType.Line);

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

    /**
     * Bottom rhythm pulse bar inside y = 0..70 (below your ground strip).
     * Paired beat ticks glide inward and collide at center on every beat.
     */
    private void drawRhythmPulseBar(float beatProgress, float beatPulse) {
        float barWidth = Math.min(460f, screenWidth - 80f);
        float barHeight = 20f;
        float barX = (screenWidth - barWidth) / 2f;
        float barY = 24f;
        float centerX = barX + barWidth / 2f;
        float halfBar = barWidth / 2f;

        JudgementStrategy strategy = judgementEngine.getStrategy();
        float maxBarMs = Math.max(strategy.getMissWindowMs(), levelData.getConfig().getSecondsPerBeat() * 500f);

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

        font.getData().setScale(res.scored() ? 2.1f : 1.5f);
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
        if (!result.scored()) {
            return Color.LIGHT_GRAY;
        }
        return switch (result.judgement()) {
            case PERFECT -> Color.CYAN;
            case GOOD -> Color.LIME;
            case MISS -> Color.SCARLET;
        };
    }

    private void drawHUD(float currentBeat) {

        SongConfig cfg = levelData.getConfig();
        float progress = songClock.getProgress();

        batch.begin();

        font.getData().setScale(1.5f);
        font.setColor(Color.WHITE);

        font.draw(
                batch,
                "NEON PULSE — " + cfg.getTitle(),
                30,
                screenHeight - 30
        );

        font.getData().setScale(1.2f);

        String percentage =
                String.format("%d%%", (int) (progress * 100));

        layout.setText(font, percentage);

        font.draw(
                batch,
                percentage,
                screenWidth - 150,
                screenHeight - 30
        );

        font.getData().setScale(0.95f);
        font.setColor(Color.CYAN);

        String stats = String.format(
                "BAR %d.%d  |  SCORE: %d  |  COMBO: %dx  |  ACC: %.1f%%  |  [%s]  |  BPM: %.0f  |  OFFSET: %+.0fms",
                cfg.beatToBarNumber(currentBeat),
                (int) Math.floor(cfg.beatToBeatInBar(currentBeat)),
                scoreManager.getScore(),
                scoreManager.getCombo(),
                scoreManager.getAccuracy(),
                judgementEngine.getStrategy().getName(),
                cfg.getBpm(),
                songClock.getCalibrationMs()
        );

        font.draw(
                batch,
                stats,
                30,
                screenHeight - 62
        );

        font.getData().setScale(0.85f);
        font.setColor(Color.LIGHT_GRAY);
        font.draw(
                batch,
                "SPACE: JUMP ON BEAT  |  ESC: PAUSE  |  R: RESTART  |  1/2: MODE  |  [/]: OFFSET",
                30,
                screenHeight - 108
        );

        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.18f, 0.12f, 0.3f, 1f);

        shapes.rect(
                30,
                screenHeight - 90,
                screenWidth - 60,
                8
        );

        shapes.setColor(0f, 0.85f, 1f, 1f);

        shapes.rect(
                30,
                screenHeight - 90,
                (screenWidth - 60) * progress,
                8
        );

        shapes.setColor(0.35f, 0.12f, 0.55f, 1f);

        shapes.rect(
                screenWidth - 85,
                screenHeight - 65,
                55,
                45
        );

        shapes.end();

        batch.begin();

        font.getData().setScale(1.2f);
        font.setColor(Color.WHITE);

        font.draw(
                batch,
                "II",
                screenWidth - 68,
                screenHeight - 35
        );

        batch.end();
    }

    private void drawPauseMenu() {

        drawOverlay();

        drawPanel(
                screenWidth / 2f - 180,
                screenHeight / 2f - 160,
                360,
                320
        );

        drawButton(
                "RESUME",
                screenWidth / 2f - 130,
                screenHeight / 2f + 5,
                260,
                50,
                Color.CYAN
        );

        drawButton(
                "RESTART",
                screenWidth / 2f - 130,
                screenHeight / 2f - 60,
                260,
                50,
                Color.MAGENTA
        );

        drawButton(
                "MAIN MENU",
                screenWidth / 2f - 130,
                screenHeight / 2f - 125,
                260,
                50,
                Color.PURPLE
        );

        drawTitle(
                "PAUSED",
                screenHeight / 2f + 115
        );
    }

    private void drawLevelComplete() {

        drawOverlay();

        drawPanel(
                screenWidth / 2f - 220,
                screenHeight / 2f - 170,
                440,
                340
        );

        drawTitle(
                "LEVEL COMPLETE!",
                screenHeight / 2f + 115
        );

        drawText(
                String.format("SCORE: %d  |  MAX COMBO: %d  |  ACC: %.1f%%",
                        scoreManager.getScore(), scoreManager.getMaxCombo(), scoreManager.getAccuracy()),
                screenHeight / 2f + 62,
                Color.CYAN,
                1.05f
        );

        drawText(
                String.format("PERFECT: %d   GOOD: %d   MISS: %d",
                        scoreManager.getPerfectCount(), scoreManager.getGoodCount(), scoreManager.getMissCount()),
                screenHeight / 2f + 30,
                Color.LIGHT_GRAY,
                1.0f
        );

        drawButton(
                "RETRY",
                screenWidth / 2f - 130,
                screenHeight / 2f - 65,
                260,
                55,
                Color.CYAN
        );

        drawButton(
                "MAIN MENU",
                screenWidth / 2f - 130,
                screenHeight / 2f - 135,
                260,
                55,
                Color.MAGENTA
        );
    }

    private void drawOverlay() {

        Gdx.gl.glEnable(GL20.GL_BLEND);

        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0f, 0f, 0f, 0.8f);

        shapes.rect(
                0,
                0,
                screenWidth,
                screenHeight
        );

        shapes.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawPanel(
            float x,
            float y,
            float width,
            float height
    ) {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.09f, 0.055f, 0.19f, 1f);

        shapes.rect(x, y, width, height);

        shapes.setColor(Color.CYAN);

        shapes.rect(
                x,
                y + height - 4,
                width,
                4
        );

        shapes.end();
    }

    private void drawButton(
            String text,
            float x,
            float y,
            float width,
            float height,
            Color accent
    ) {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.20f, 0.09f, 0.34f, 1f);

        shapes.rect(x, y, width, height);

        shapes.setColor(accent);

        shapes.rect(
                x,
                y + height - 3,
                width,
                3
        );

        shapes.end();

        batch.begin();

        font.getData().setScale(1.3f);
        font.setColor(Color.WHITE);

        layout.setText(font, text);

        font.draw(
                batch,
                text,
                x + (width - layout.width) / 2f,
                y + (height + layout.height) / 2f
        );

        batch.end();
    }

    private void drawTitle(String text, float y) {

        drawText(text, y, Color.WHITE, 2.3f);
    }

    private void drawText(
            String text,
            float y,
            Color color,
            float scale
    ) {

        batch.begin();

        font.getData().setScale(scale);
        font.setColor(color);

        layout.setText(font, text);

        font.draw(
                batch,
                text,
                (screenWidth - layout.width) / 2f,
                y
        );

        batch.end();
    }

    private void restartLevel() {

        scoreManager.reset();
        judgementEngine.reset();
        player.reset();
        gameOver = false;

        cameraX = 0f;

        paused = false;
        completed = false;
        songClock.start();
    }

    private void returnToMenu() {

        songClock.stop();
        game.setScreen(new MainMenuScreen(game));
        dispose();
    }

    @Override
    public void dispose() {

        if (shapes != null) shapes.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
    }
}