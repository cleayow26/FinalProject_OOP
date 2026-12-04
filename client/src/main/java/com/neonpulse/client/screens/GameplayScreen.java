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
import com.neonpulse.client.objects.player.Player;
import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.game.CollisionDetector;
import com.neonpulse.game.GameManager;
import com.neonpulse.game.RhythmJudge;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.LevelRenderer;
import com.neonpulse.client.ui.GameplayHud;

public class GameplayScreen extends ScreenAdapter {

    private final Game game;
    private final GameManager gameManager = new GameManager();
    private RhythmJudge rhythmJudge;

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private LevelRenderer levelRenderer;
    private GameplayHud hud;
    private Player player;

    private float elapsedTime = 0f;
    private float cameraX = 0f;

    private boolean paused = false;
    private boolean completed = false;
    private boolean resultsOpened = false;
    private boolean disposed = false;

    private final float playerX = 150f;

    private float screenWidth;
    private float screenHeight;

    private final int levelIndex;
    private final LevelData.DifficultyConfig difficulty;
    private final float beatInterval;

    private int lastJudgedBeat = -1;
    private int nextBeatToExpire = 0;

    // Rhythm statistics
    private int perfectCount = 0;
    private int greatCount = 0;
    private int goodCount = 0;
    private int missCount = 0;

    private int bestCombo = 0;

    public GameplayScreen(Game game) {
        this(game, 1);
    }

    public GameplayScreen(Game game, int levelIndex) {
        this.game = game;
        this.levelIndex = levelIndex;
        this.difficulty = LevelData.getDifficulty(levelIndex);
        this.beatInterval = difficulty.getBeatInterval();
    }

    private boolean isGameOver() {
        return gameManager.getCurrentState()
                == GameManager.GameState.GAME_OVER;
    }

    private boolean isPaused() {
        return gameManager.getCurrentState()
                == GameManager.GameState.PAUSED;
    }

    private boolean isCompleted() {
        return gameManager.getCurrentState()
                == GameManager.GameState.LEVEL_COMPLETED;
    }

    @Override
    public void show() {
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        font = new BitmapFont();
        layout = new GlyphLayout();

        levelRenderer = new LevelRenderer(shapes);
        hud = new GameplayHud();
        player = new Player();

        gameManager.startGame();
        rhythmJudge = new RhythmJudge(gameManager.getScoreManager());

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (keycode == Input.Keys.SPACE
                        && gameManager.isPlaying()) {

                    player.jump();
                    rhythmJudge.judge(elapsedTime);
                    return true;
                }

                if (keycode == Input.Keys.ESCAPE) {

                    if (gameManager.isPlaying()) {
                        gameManager.pauseGame();
                    } else if (isPaused()) {
                        gameManager.resumeGame();
                    }

                    return true;
                }

                if (keycode == Input.Keys.R && !resultsOpened) {
                    restartLevel();
                    return true;
                }

                if (keycode == Input.Keys.M
                        && (isPaused() || isCompleted())) {
                    returnToMenu();
                    return true;
                }

                if (keycode == Input.Keys.SPACE &&
                        !paused && !completed) {
                    judgeRhythmInput();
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

                // Level Complete buttons
                if (isCompleted()) {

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

                // Pause menu buttons
                if (isPaused()) {

                    if (insideButton(
                            x, y,
                            width / 2f - 130,
                            height / 2f + 5,
                            260, 50)) {
                        gameManager.resumeGame();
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

                // Pause button
                if (gameManager.isPlaying()
                        && insideButton(
                        x, y,
                        width - 85,
                        height - 65,
                        55, 45)) {

                    gameManager.pauseGame();
                    return true;
                }

                return false;
            }
        });
    }

    private void judgeRhythmInput() {

        int nearestBeat = Math.round(elapsedTime / beatInterval);

        if (nearestBeat == lastJudgedBeat) {
            return;
        }

        float targetBeatTime = nearestBeat * beatInterval;

        float timingDifference =
                Math.abs(elapsedTime - targetBeatTime);

        lastJudgedBeat = nearestBeat;

        if (timingDifference <= difficulty.perfectWindow) {

            perfectCount++;

            hud.showJudgement("PERFECT");
            hud.addScore(1000);
            hud.setCombo(hud.getCombo() + 1);

        } else if (timingDifference <= difficulty.greatWindow) {

            greatCount++;

            hud.showJudgement("GREAT");
            hud.addScore(500);
            hud.setCombo(hud.getCombo() + 1);

        } else if (timingDifference <= difficulty.goodWindow) {

            goodCount++;

            hud.showJudgement("GOOD");
            hud.addScore(250);
            hud.setCombo(hud.getCombo() + 1);

        } else {

            missCount++;

            hud.showJudgement("MISS");
            hud.resetCombo();
        }

        bestCombo = Math.max(bestCombo, hud.getCombo());
    }

    /**
     * Marks beats as MISS when their complete GOOD timing window has passed
     * without the player judging that beat.
     */
    private void processExpiredBeats() {

        while (true) {

            float beatTime = nextBeatToExpire * beatInterval;
            float expirationTime = beatTime + difficulty.goodWindow;

            if (elapsedTime <= expirationTime) {
                break;
            }

            if (lastJudgedBeat != nextBeatToExpire) {
                missCount++;
                hud.showJudgement("MISS");
                hud.resetCombo();
            }

            nextBeatToExpire++;
        }
    }

    private float calculateAccuracy() {

        int totalJudgements =
                perfectCount + greatCount + goodCount + missCount;

        if (totalJudgements == 0) {
            return 0f;
        }

        float weightedScore =
                (perfectCount * 100f) +
                        (greatCount * 75f) +
                        (goodCount * 50f);

        return weightedScore / totalJudgements;
    }

    private String calculateGrade(float accuracy) {

        if (accuracy >= 95f) {
            return "S";
        } else if (accuracy >= 85f) {
            return "A";
        } else if (accuracy >= 70f) {
            return "B";
        } else if (accuracy >= 50f) {
            return "C";
        }

        return "D";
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
    public void render(float delta) {

        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();

        if (gameManager.isPlaying()) {

            elapsedTime += delta;
            processExpiredBeats();

            float maxCameraX = Math.max(0f, LevelData.LEVEL_LENGTH - screenWidth);
            cameraX = Math.min(elapsedTime * difficulty.cameraSpeed, maxCameraX);

            // Update player position and collision
            player.setX(cameraX + playerX);
            player.update(delta);

            Rectangle playerHitbox = new Rectangle(
                    player.getX(),
                    player.getY(),
                    player.getWidth(),
                    player.getHeight()
            );

            // Check falling out of the level
            if (CollisionDetector.isFallingOut(
                    playerHitbox, 0f)) {

                gameManager.endGame();
            }

            // Check if player hits a hazard
            if (player.isDead()) {

                gameManager.endGame();

            } else if (gameManager.isPlaying()
                    && cameraX >= maxCameraX) {

                gameManager.completeLevel();
            }

            hud.update(delta);
        }

        Gdx.gl.glClearColor(
                0.025f,
                0.025f,
                0.075f,
                1f
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        drawBackground();

        levelRenderer.render(cameraX, screenWidth);

        drawPlayer();

        updateAndDrawHUD();

        if (isGameOver()) {
            drawOverlay();

            drawText(
                    "GAME OVER - PRESS R TO RESTART",
                    screenHeight / 2f,
                    Color.RED,
                    1.3f
            );
        }

        if (isPaused()) {
            drawPauseMenu();
        }

        // Switch screen only after rendering is finished.
        if (completed && !resultsOpened) {

            resultsOpened = true;

            float accuracy = calculateAccuracy();
            String grade = calculateGrade(accuracy);

            game.setScreen(
                    new GameOverScreen(
                            game,
                            hud.getScore(),
                            bestCombo,
                            perfectCount,
                            greatCount,
                            goodCount,
                            missCount,
                            accuracy,
                            grade,
                            levelIndex
                    )
            );
        }
    }

    private void drawBackground() {

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(
                0.13f,
                0.09f,
                0.25f,
                0.4f
        );

        for (int x = 0; x < screenWidth; x += 60) {
            shapes.line(x, 0, x, screenHeight);
        }

        for (int y = 0; y < screenHeight; y += 60) {
            shapes.line(0, y, screenWidth, y);
        }

        shapes.end();
    }

    private void drawPlayer() {

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        player.render(shapes, cameraX);
        shapes.end();
    }

    private void updateAndDrawHUD() {

        float maxCameraX = Math.max(
                1f,
                LevelData.LEVEL_LENGTH - screenWidth
        );

        float progress = Math.min(
                cameraX / maxCameraX,
                1f
        );

        float beatPhase =
                (elapsedTime % beatInterval) / beatInterval;

        hud.setProgress(progress);
        hud.setBeatPhase(beatPhase);

        hud.render();

        drawPauseButton();
    }

    private void drawPauseButton() {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(
                0.35f,
                0.12f,
                0.55f,
                1f
        );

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
        shapes.rect(x, y + height - 4, width, 4);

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
        shapes.rect(x, y + height - 3, width, 3);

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

        player.reset();

        gameManager.resetGame();
        gameManager.startGame();
        rhythmJudge = new RhythmJudge(gameManager.getScoreManager());

        elapsedTime = 0f;
        cameraX = 0f;
    }

    private void returnToMenu() {
        game.setScreen(new MainMenuScreen(game));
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

        if (shapes != null) shapes.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
        if (hud != null) hud.dispose();
    }
}
