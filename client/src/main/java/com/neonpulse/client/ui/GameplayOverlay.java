package com.neonpulse.client.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.neonpulse.client.gameplay.RunSummary;

import java.util.Locale;


public final class GameplayOverlay {

    public enum Mode {
        PAUSED,
        LEVEL_COMPLETE,
        GAME_OVER
    }

    public enum Action {
        NONE,
        RESUME,
        RESTART,
        SAVE,
        LEVEL_SELECT,
        MENU
    }

    private static final float BUTTON_WIDTH = 260f;
    private static final float BUTTON_HEIGHT = 46f;

    // Button row offsets from the screen's vertical centre. Shared by
    // rendering and hit testing so the two can never drift apart.
    private static final float[] PAUSED_ROWS = {22f, -35f, -92f, -149f};
    private static final float[] RESULT_ROWS = {20f, -45f, -110f, -175f};

    private String saveLabel = "SAVE SCORE";
    private String saveMessage = "";
    private boolean saveFailed;

    private final ShapeRenderer shapes;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final GlyphLayout layout;

    private final Color cyan = new Color(0f, 0.85f, 1f, 1f);
    private final Color magenta = new Color(1f, 0.12f, 0.45f, 1f);
    private final Color yellow = new Color(1f, 0.85f, 0.2f, 1f);
    private final Color purple = new Color(0.65f, 0.35f, 1f, 1f);
    private final Color muted = new Color(0.55f, 0.62f, 0.75f, 1f);

    private boolean disposed = false;

    public GameplayOverlay() {
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = Fonts.get(1.2f);
        layout = new GlyphLayout();
    }

    /** Button label and status line shown under the buttons of the finish menu. */
    public void setSaveStatus(String buttonLabel, String message, boolean failed) {
        this.saveLabel = buttonLabel;
        this.saveMessage = message;
        this.saveFailed = failed;
    }

    public void resetSaveStatus() {
        setSaveStatus("SAVE SCORE", "", false);
    }

    private void drawSaveMessage(float height, float width) {
        if (saveMessage.isEmpty()) {
            return;
        }
        drawText(saveMessage, height / 2f - 188f,
                saveFailed ? magenta : cyan, 0.9f, width);
    }

    public void resize() {
        shapes.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());
    }

    public void renderPaused() {
        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;
        drawOverlay(width, height);
        drawPanel(width / 2f - 180f, height / 2f - 175f, 360f, 355f);
        drawTitle("PAUSED", height / 2f + 135f, width);

        drawButton("RESUME", height / 2f + PAUSED_ROWS[0], cyan, width);
        drawButton("RESTART", height / 2f + PAUSED_ROWS[1], magenta, width);
        drawButton("STAGE SELECT", height / 2f + PAUSED_ROWS[2], yellow, width);
        drawButton("MAIN MENU", height / 2f + PAUSED_ROWS[3], purple, width);
    }

    public void renderComplete(RunSummary summary) {
        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;
        drawOverlay(width, height);
        drawPanel(width / 2f - 220f, height / 2f - 205f, 440f, 420f);
        drawTitle("LEVEL COMPLETE!", height / 2f + 175f, width);

        drawText(
                String.format(
                        Locale.US,
                        "SCORE: %d | MAX COMBO: %d | ACC: %.1f%%",
                        summary.score(),
                        summary.maxCombo(),
                        summary.accuracy()
                ),
                height / 2f + 125f,
                cyan,
                1.0f,
                width
        );

        drawText(
                String.format(
                        Locale.US,
                        "PERFECT: %d | GOOD: %d | MISS: %d | SPAM: %d",
                        summary.perfect(),
                        summary.good(),
                        summary.miss(),
                        summary.penalty()
                ),
                height / 2f + 100f,
                Color.LIGHT_GRAY,
                0.95f,
                width
        );

        drawButton(saveLabel, height / 2f + RESULT_ROWS[0], cyan, width);
        drawButton("RETRY", height / 2f + RESULT_ROWS[1], magenta, width);
        drawButton("STAGE SELECT", height / 2f + RESULT_ROWS[2], yellow, width);
        drawButton("MAIN MENU", height / 2f + RESULT_ROWS[3], purple, width);
        drawSaveMessage(height, width);
    }

    public void renderGameOver(RunSummary summary) {
        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;
        drawOverlay(width, height);
        drawPanel(width / 2f - 220f, height / 2f - 205f, 440f, 420f);
        drawTitle("GAME OVER", height / 2f + 175f, width);

        drawText(
                String.format(
                        Locale.US,
                        "SCORE: %d | MAX COMBO: %d | ACC: %.1f%%",
                        summary.score(),
                        summary.maxCombo(),
                        summary.accuracy()
                ),
                height / 2f + 125f,
                cyan,
                1.0f,
                width
        );

        drawText(
                "SAVE YOUR RUN OR TRY AGAIN",
                height / 2f + 100f,
                muted,
                0.9f,
                width
        );

        drawButton(saveLabel, height / 2f + RESULT_ROWS[0], cyan, width);
        drawButton("RETRY", height / 2f + RESULT_ROWS[1], magenta, width);
        drawButton("STAGE SELECT", height / 2f + RESULT_ROWS[2], yellow, width);
        drawButton("MAIN MENU", height / 2f + RESULT_ROWS[3], purple, width);
        drawSaveMessage(height, width);
    }

    /**
     * Semantic hit test. Coordinates use LibGDX's bottom-left origin.
     */
    public Action hitTest(Mode mode, float x, float y) {
        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        return switch (mode) {
            case PAUSED -> hitTestRows(
                    x, y, height, width, PAUSED_ROWS,
                    new Action[]{
                            Action.RESUME,
                            Action.RESTART,
                            Action.LEVEL_SELECT,
                            Action.MENU
                    }
            );
            case LEVEL_COMPLETE, GAME_OVER -> hitTestRows(
                    x, y, height, width, RESULT_ROWS,
                    new Action[]{
                            Action.SAVE,
                            Action.RESTART,
                            Action.LEVEL_SELECT,
                            Action.MENU
                    }
            );
        };
    }

    private Action hitTestRows(
            float x,
            float y,
            float height,
            float screenWidth,
            float[] rows,
            Action[] actions
    ) {
        for (int i = 0; i < rows.length; i++) {
            if (insideButton(x, y, height / 2f + rows[i], screenWidth)) {
                return actions[i];
            }
        }
        return Action.NONE;
    }

    private boolean insideButton(float x, float y, float buttonY, float screenWidth) {
        float buttonX = screenWidth / 2f - BUTTON_WIDTH / 2f;
        return x >= buttonX
                && x <= buttonX + BUTTON_WIDTH
                && y >= buttonY
                && y <= buttonY + BUTTON_HEIGHT;
    }

    private void drawOverlay(float width, float height) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.8f);
        shapes.rect(0f, 0f, width, height);
        shapes.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawPanel(float x, float y, float width, float height) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.09f, 0.055f, 0.19f, 1f);
        shapes.rect(x, y, width, height);
        shapes.setColor(cyan);
        shapes.rect(x, y + height - 4f, width, 4f);
        shapes.end();
    }

    private void drawButton(String text, float y, Color accent, float screenWidth) {
        float x = screenWidth / 2f - BUTTON_WIDTH / 2f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.20f, 0.09f, 0.34f, 1f);
        shapes.rect(x, y, BUTTON_WIDTH, BUTTON_HEIGHT);
        shapes.setColor(accent);
        shapes.rect(x, y + BUTTON_HEIGHT - 3f, BUTTON_WIDTH, 3f);
        shapes.end();

        batch.begin();
        font.setColor(Color.WHITE);
        layout.setText(font, text);
        font.draw(
                batch,
                text,
                x + (BUTTON_WIDTH - layout.width) / 2f,
                y + (BUTTON_HEIGHT + layout.height) / 2f
        );
        batch.end();
    }

    private void drawTitle(String text, float y, float screenWidth) {
        drawText(text, y, Color.WHITE, 2.1f, screenWidth);
    }

    private void drawText(
            String text,
            float y,
            Color color,
            float scale,
            float screenWidth
    ) {
        BitmapFont textFont = Fonts.get(scale);

        batch.begin();
        textFont.setColor(color);
        layout.setText(textFont, text);
        textFont.draw(batch, text, (screenWidth - layout.width) / 2f, y);
        batch.end();
    }

    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;

        shapes.dispose();
        batch.dispose();
    }
}
