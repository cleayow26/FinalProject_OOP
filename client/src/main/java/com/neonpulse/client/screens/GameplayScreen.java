
package com.neonpulse.client.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;

import com.neonpulse.client.effects.BackgroundRenderer;
import com.neonpulse.client.objects.player.Player;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.LevelRenderer;
import com.neonpulse.client.ui.GameplayHud;

import com.neonpulse.game.CollisionDetector;
import com.neonpulse.game.GameManager;

public class GameplayScreen extends ScreenAdapter {

    private static final float VIRTUAL_WIDTH = 1280f;
    private static final float VIRTUAL_HEIGHT = 720f;

    private final Game game;
    private final GameManager gameManager = new GameManager();

    private OrthographicCamera camera;
    private FitViewport viewport;

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private LevelRenderer levelRenderer;
    private BackgroundRenderer backgroundRenderer;

    private GameplayHud hud;
    private Player player;

    private float elapsedTime = 0f;
    private float cameraX = 0f;

    private boolean resultsOpened = false;
    private boolean disposed = false;

    private final float playerX = 150f;

    private float screenWidth = VIRTUAL_WIDTH;
    private float screenHeight = VIRTUAL_HEIGHT;

    private final int levelIndex;

    private final LevelData.DifficultyConfig difficulty;
    private final float beatInterval;

    private int lastJudgedBeat = -1;
    private int nextBeatToExpire = 1;
    private int processedJumpStartCount = 0;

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
        camera = new OrthographicCamera();
        viewport = new FitViewport(
                VIRTUAL_WIDTH,
                VIRTUAL_HEIGHT,
                camera
        );

        viewport.update(
                Gdx.graphics.getWidth(),
                Gdx.graphics.getHeight(),
                true
        );

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        font = new BitmapFont();
        layout = new GlyphLayout();

        levelRenderer = new LevelRenderer(shapes);
        backgroundRenderer = new BackgroundRenderer(shapes);

        hud = new GameplayHud(viewport, camera);
        player = new Player();

        gameManager.startGame();

        applyProjection();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.SPACE
                        && gameManager.isPlaying()) {
                    player.jump();
                    processActualJumpEvents();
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

                return false;
            }

            @Override
            public boolean touchDown(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {
                Vector3 touch = new Vector3(screenX, screenY, 0f);
                viewport.unproject(touch);

                float x = touch.x;
                float y = touch.y;

                float width = VIRTUAL_WIDTH;
                float height = VIRTUAL_HEIGHT;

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

    private void applyProjection() {
        if (camera == null || viewport == null) return;

        viewport.apply();
        camera.update();

        if (shapes != null) {
            shapes.setProjectionMatrix(camera.combined);
        }

        if (batch != null) {
            batch.setProjectionMatrix(camera.combined);
        }
    }

    /**
     * A judgement is created only when the player actually enters JumpingState.
     * A buffered jump is judged when it really launches after landing, not when
     * the early button press was buffered.
     */
    private void processActualJumpEvents() {
        if (player == null) return;

        while (processedJumpStartCount < player.getJumpStartCount()) {
            processedJumpStartCount++;
            judgeRhythmInput();
        }
    }

    private void judgeRhythmInput() {
        int nearestBeat = Math.max(1, Math.round(elapsedTime / beatInterval));
        float targetBeatTime = nearestBeat * beatInterval;
        float timingDifference = Math.abs(elapsedTime - targetBeatTime);

        // A beat that has already expired cannot be scored again.
        boolean beatAlreadyExpired = nearestBeat < nextBeatToExpire;
        boolean sameBeatUsed = nearestBeat == lastJudgedBeat;

        if (beatAlreadyExpired || sameBeatUsed
                || timingDifference > difficulty.goodWindow) {
            missCount++;
            hud.showJudgement("MISS");
            hud.resetCombo();
            return;
        }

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

        } else {
            goodCount++;
            hud.showJudgement("GOOD");
            hud.addScore(250);
            hud.setCombo(hud.getCombo() + 1);
        }

        bestCombo = Math.max(bestCombo, hud.getCombo());
    }

    /**
     * Beats that pass without a real jump are misses. Beat zero is a count-in;
     * the first playable beat occurs after one complete beat interval.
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
                (perfectCount * 100f)
                        + (greatCount * 75f)
                        + (goodCount * 50f);

        return weightedScore / totalJudgements;
    }

    private String calculateGrade(float accuracy) {
        if (accuracy >= 95f) return "S";
        if (accuracy >= 85f) return "A";
        if (accuracy >= 70f) return "B";
        if (accuracy >= 50f) return "C";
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
        screenWidth = VIRTUAL_WIDTH;
        screenHeight = VIRTUAL_HEIGHT;

        if (gameManager.isPlaying()) {
            elapsedTime += delta;

            processExpiredBeats();

            float maxCameraX = Math.max(
                    0f,
                    LevelData.LEVEL_LENGTH - screenWidth
            );

            cameraX = Math.min(
                    elapsedTime * difficulty.cameraSpeed,
                    maxCameraX
            );

            player.setX(cameraX + playerX);
            player.update(delta);
            processActualJumpEvents();

            Rectangle playerHitbox = new Rectangle(
                    player.getX(),
                    player.getY(),
                    player.getWidth(),
                    player.getHeight()
            );

            if (CollisionDetector.isFallingOut(
                    playerHitbox, 0f)) {
                gameManager.endGame();
            }

            if (player.isDead()) {
                gameManager.endGame();

            } else if (gameManager.isPlaying()
                    && cameraX >= maxCameraX) {
                gameManager.completeLevel();
            }

            hud.update(delta);
        }

        Gdx.gl.glViewport(
                0,
                0,
                Gdx.graphics.getWidth(),
                Gdx.graphics.getHeight()
        );

        Gdx.gl.glClearColor(0.015f, 0.015f, 0.06f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        applyProjection();

        backgroundRenderer.render(
                levelIndex,
                cameraX,
                screenWidth,
                screenHeight,
                delta
        );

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

        if ((isGameOver() || isCompleted()) && !resultsOpened) {
            openResults(isCompleted());
        }
    }

    private void drawPlayer() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        player.render(shapes, cameraX);
        shapes.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void updateAndDrawHUD() {
        float maxCameraX = Math.max(
                1f,
                LevelData.LEVEL_LENGTH - screenWidth
        );

        float progress = Math.min(cameraX / maxCameraX, 1f);

        float beatPhase =
                (elapsedTime % beatInterval) / beatInterval;

        hud.setProgress(progress);
        hud.setBeatPhase(beatPhase);
        hud.render();

        drawPauseButton();
    }

    private void drawPauseButton() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);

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
                260, 50, Color.CYAN
        );

        drawButton(
                "RESTART",
                screenWidth / 2f - 130,
                screenHeight / 2f - 60,
                260, 50, Color.MAGENTA
        );

        drawButton(
                "MAIN MENU",
                screenWidth / 2f - 130,
                screenHeight / 2f - 125,
                260, 50, Color.PURPLE
        );

        drawTitle("PAUSED", screenHeight / 2f + 115);
    }

    private void drawOverlay() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.8f);
        shapes.rect(0, 0, screenWidth, screenHeight);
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

    private void openResults(boolean levelCompleted) {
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
                        levelIndex,
                        levelCompleted
                )
        );
    }

    private void restartLevel() {
        player.reset();

        gameManager.resetGame();
        gameManager.startGame();

        elapsedTime = 0f;
        cameraX = 0f;

        lastJudgedBeat = -1;
        nextBeatToExpire = 1;
        processedJumpStartCount = 0;

        perfectCount = 0;
        greatCount = 0;
        goodCount = 0;
        missCount = 0;

        bestCombo = 0;
        resultsOpened = false;

        hud.reset();
    }

    private void returnToMenu() {
        game.setScreen(new MainMenuScreen(game));
    }

    @Override
    public void resize(int width, int height) {
        if (viewport != null) {
            viewport.update(width, height, true);
            applyProjection();
        }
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
        if (disposed) return;

        disposed = true;

        if (shapes != null) shapes.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
        if (hud != null) hud.dispose();
    }
}
