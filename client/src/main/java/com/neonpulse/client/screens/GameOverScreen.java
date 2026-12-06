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
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.neonpulse.client.progression.ProgressionManager;
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.ui.GameViewport;

public class GameOverScreen extends ScreenAdapter {

    private final Game game;

    private final int finalScore;
    private final int bestCombo;

    private final int perfectCount;
    private final int greatCount;
    private final int goodCount;
    private final int missCount;

    private final float accuracy;
    private final String grade;
    private final int completedLevelIndex;
    private JudgementStrategy strategy = new StandardJudgementStrategy();
    private final boolean levelCompleted;

    private ShapeRenderer shapes;
    private SpriteBatch batch;

    private BitmapFont titleFont;
    private BitmapFont scoreFont;
    private BitmapFont font;
    private BitmapFont smallFont;

    private GlyphLayout layout;

    private final Rectangle retryButton = new Rectangle();
    private final Rectangle menuButton = new Rectangle();

    private float screenWidth;
    private float screenHeight;

    private float time = 0f;

    private boolean transitioning = false;
    private boolean disposed = false;

    private float transitionTimer = 0f;

    private final float transitionDuration = 0.3f;

    private Runnable transitionAction;

    private final Color background =
            new Color(0.025f, 0.02f, 0.07f, 1f);

    private final Color cyan =
            new Color(0f, 0.85f, 1f, 1f);

    private final Color magenta =
            new Color(1f, 0.12f, 0.4f, 1f);

    private final Color purple =
            new Color(0.65f, 0.15f, 1f, 1f);

    private final Color muted =
            new Color(0.55f, 0.62f, 0.75f, 1f);

    public GameOverScreen(
            Game game,
            int finalScore,
            int bestCombo,
            int perfectCount,
            int greatCount,
            int goodCount,
            int missCount,
            float accuracy,
            String grade,
            int completedLevelIndex,
            JudgementStrategy strategy
    ) {
        this(game, finalScore, bestCombo, perfectCount, greatCount,
                goodCount, missCount, accuracy, grade, completedLevelIndex, true);
        this.strategy = strategy;
    }

    public GameOverScreen(
            Game game,
            int finalScore,
            int bestCombo,
            int perfectCount,
            int greatCount,
            int goodCount,
            int missCount,
            float accuracy,
            String grade,
            int completedLevelIndex,
            boolean levelCompleted
    ) {

        this.game = game;

        this.finalScore = Math.max(0, finalScore);
        this.bestCombo = Math.max(0, bestCombo);

        this.perfectCount = Math.max(0, perfectCount);
        this.greatCount = Math.max(0, greatCount);
        this.goodCount = Math.max(0, goodCount);
        this.missCount = Math.max(0, missCount);

        this.accuracy = MathUtils.clamp(accuracy, 0f, 100f);
        this.grade = grade == null ? "D" : grade;
        this.completedLevelIndex = Math.max(0, Math.min(2, completedLevelIndex));
        this.levelCompleted = levelCompleted;
    }

    public GameOverScreen(
            Game game,
            int finalScore,
            int bestCombo,
            int perfectCount,
            int greatCount,
            int goodCount,
            int missCount,
            float accuracy,
            String grade,
            int completedLevelIndex
    ) {
        this(game, finalScore, bestCombo, perfectCount, greatCount,
                goodCount, missCount, accuracy, grade, completedLevelIndex,
                new StandardJudgementStrategy());
    }

    // Backward-compatible constructor for older calls.
    public GameOverScreen(Game game, int finalScore, int bestCombo,
                          int perfectCount, int greatCount, int goodCount,
                          int missCount, float accuracy, String grade) {
        this(game, finalScore, bestCombo, perfectCount, greatCount,
                goodCount, missCount, accuracy, grade, 0);
    }

    public GameOverScreen(Game game, int finalScore) {
        this(game, finalScore, 0, 0, 0, 0, 0, 0f, "D", 0);
    }

    @Override
    public void resize(int width, int height) {
        GameViewport.update(width, height);
        GameViewport.apply();
        shapes.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());
    }

    @Override
    public void show() {

        if (levelCompleted) {
            ProgressionManager.unlockNextLevel(completedLevelIndex);
        }

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        titleFont = new BitmapFont();
        titleFont.getData().setScale(2.5f);

        scoreFont = new BitmapFont();
        scoreFont.getData().setScale(2.5f);

        font = new BitmapFont();
        font.getData().setScale(1.05f);

        smallFont = new BitmapFont();
        smallFont.getData().setScale(0.85f);

        layout = new GlyphLayout();

        GameViewport.apply();
        shapes.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());

        updateLayout();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (transitioning) return true;

                if (keycode == Input.Keys.R) {
                    retryGame();
                    return true;
                }

                if (keycode == Input.Keys.M ||
                        keycode == Input.Keys.ESCAPE) {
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

                if (transitioning) return true;

                Vector2 point = GameViewport.unproject(screenX, screenY);
                float x = point.x;
                float y = point.y;

                if (retryButton.contains(x, y)) {
                    retryGame();
                    return true;
                }

                if (menuButton.contains(x, y)) {
                    returnToMenu();
                    return true;
                }

                return false;
            }
        });
    }

    private void updateLayout() {

        screenWidth = GameViewport.WIDTH;
        screenHeight = GameViewport.HEIGHT;

        float buttonWidth = 220f;
        float buttonHeight = 42f;

        retryButton.set(
                screenWidth / 2f - buttonWidth / 2f,
                65f,
                buttonWidth,
                buttonHeight
        );

        menuButton.set(
                screenWidth / 2f - buttonWidth / 2f,
                15f,
                buttonWidth,
                buttonHeight
        );
    }

    @Override
    public void render(float delta) {

        GameViewport.apply();
        shapes.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());

        time += Math.min(delta, 0.05f);

        Gdx.gl.glClearColor(
                background.r,
                background.g,
                background.b,
                background.a
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        drawBackground();
        drawPanel();
        drawContent();
        drawButtons();

        if (transitioning) {

            transitionTimer += Math.min(delta, 0.05f);

            float alpha = MathUtils.clamp(
                    transitionTimer / transitionDuration,
                    0f,
                    1f
            );

            drawTransition(alpha);

            if (transitionTimer >= transitionDuration) {

                Runnable action = transitionAction;
                transitionAction = null;

                if (action != null) {
                    action.run();
                }
            }
        }
    }

    private void drawBackground() {

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(0.15f, 0.08f, 0.28f, 0.4f);

        for (int x = 0; x < screenWidth; x += 64) {
            shapes.line(x, 0, x, screenHeight);
        }

        for (int y = 0; y < screenHeight; y += 64) {
            shapes.line(0, y, screenWidth, y);
        }

        float pulse = 0.5f +
                0.5f * (float) Math.sin(time * 2.5f);

        shapes.setColor(
                magenta.r,
                magenta.g,
                magenta.b,
                0.3f + pulse * 0.4f
        );

        shapes.rectLine(0, 65, screenWidth, 65, 2);

        shapes.end();
    }

    private void drawPanel() {

        float panelWidth = Math.min(540f, screenWidth - 30f);
        float panelHeight = Math.min(490f, screenHeight - 110f);

        float panelX = (screenWidth - panelWidth) / 2f;
        float panelY = (screenHeight - panelHeight) / 2f + 25f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.07f, 0.045f, 0.15f, 1f);

        shapes.rect(
                panelX,
                panelY,
                panelWidth,
                panelHeight
        );

        shapes.setColor(magenta);

        shapes.rect(
                panelX,
                panelY + panelHeight - 4,
                panelWidth,
                4
        );

        shapes.setColor(cyan);
        shapes.rect(panelX, panelY, panelWidth, 3);

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(purple);

        shapes.rect(
                panelX,
                panelY,
                panelWidth,
                panelHeight
        );

        shapes.end();
    }

    private void drawContent() {

        float centerX = screenWidth / 2f;
        float centerY = screenHeight / 2f;

        batch.begin();

        titleFont.setColor(magenta);

        drawCentered(
                titleFont,
                levelCompleted ? "LEVEL COMPLETE" : "RUN FAILED",
                centerX,
                centerY + 190f
        );

        smallFont.setColor(muted);

        drawCentered(
                smallFont,
                "YOUR FINAL SCORE",
                centerX,
                centerY + 150f
        );

        scoreFont.setColor(Color.WHITE);

        drawCentered(
                scoreFont,
                String.format("%06d", finalScore),
                centerX,
                centerY + 112f
        );

        font.setColor(cyan);

        drawCentered(
                font,
                "BEST COMBO: " + bestCombo + "x",
                centerX,
                centerY + 72f
        );

        drawCentered(
                font,
                String.format("ACCURACY: %.2f%%", accuracy),
                centerX,
                centerY + 38f
        );

        // Grade is highlighted separately to make the result easy to read.
        Color gradeColor = getGradeColor();
        titleFont.setColor(gradeColor);

        drawCentered(
                titleFont,
                "GRADE " + grade,
                centerX,
                centerY - 5f
        );

        float leftX = centerX - 125f;
        float rightX = centerX + 20f;

        font.setColor(new Color(1f, 0.78f, 0.2f, 1f));
        font.draw(
                batch,
                "PERFECT: " + perfectCount,
                leftX,
                centerY - 48f
        );

        font.setColor(new Color(0.2f, 1f, 0.65f, 1f));
        font.draw(
                batch,
                "GREAT: " + greatCount,
                rightX,
                centerY - 48f
        );

        font.setColor(cyan);
        font.draw(
                batch,
                "GOOD: " + goodCount,
                leftX,
                centerY - 82f
        );

        font.setColor(magenta);
        font.draw(
                batch,
                "MISS: " + missCount,
                rightX,
                centerY - 82f
        );

        smallFont.setColor(muted);

        drawCentered(
                smallFont,
                "KEEP PRACTICING AND BEAT YOUR RECORD!",
                centerX,
                centerY - 125f
        );

        drawCentered(
                smallFont,
                "R : RETRY          M : MAIN MENU",
                centerX,
                3f
        );

        batch.end();
    }

    private Color getGradeColor() {

        switch (grade.toUpperCase()) {
            case "S":
                return new Color(1f, 0.82f, 0.2f, 1f);
            case "A":
                return new Color(0.2f, 1f, 0.65f, 1f);
            case "B":
                return cyan;
            case "C":
                return purple;
            default:
                return magenta;
        }
    }

    private void drawCentered(
            BitmapFont targetFont,
            String text,
            float centerX,
            float centerY
    ) {

        layout.setText(targetFont, text);

        targetFont.draw(
                batch,
                text,
                centerX - layout.width / 2f,
                centerY + layout.height / 2f
        );
    }

    private void drawButtons() {

        drawButton(retryButton, "RETRY", cyan);
        drawButton(menuButton, "MAIN MENU", purple);
    }

    private void drawButton(
            Rectangle button,
            String label,
            Color accent
    ) {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.12f, 0.07f, 0.23f, 1f);

        shapes.rect(
                button.x,
                button.y,
                button.width,
                button.height
        );

        shapes.setColor(accent);

        shapes.rect(
                button.x,
                button.y + button.height - 3,
                button.width,
                3
        );

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(accent);

        shapes.rect(
                button.x,
                button.y,
                button.width,
                button.height
        );

        shapes.end();

        batch.begin();

        font.setColor(Color.WHITE);

        layout.setText(font, label);

        font.draw(
                batch,
                label,
                button.x + (button.width - layout.width) / 2f,
                button.y + (button.height + layout.height) / 2f
        );

        batch.end();
    }

    private void drawTransition(float alpha) {

        Gdx.gl.glEnable(GL20.GL_BLEND);

        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0f, 0f, 0f, alpha);

        shapes.rect(
                0,
                0,
                screenWidth,
                screenHeight
        );

        shapes.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void startTransition(Runnable action) {

        if (transitioning) return;

        transitioning = true;
        transitionTimer = 0f;
        transitionAction = action;
    }

    private void retryGame() {

        startTransition(
                () -> game.setScreen(
                        new GameplayScreen(game, completedLevelIndex, strategy))
        );
    }

    private void returnToMenu() {

        startTransition(
                () -> game.setScreen(new MainMenuScreen(game))
        );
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

        if (titleFont != null) titleFont.dispose();
        if (scoreFont != null) scoreFont.dispose();
        if (font != null) font.dispose();
        if (smallFont != null) smallFont.dispose();
    }
}
