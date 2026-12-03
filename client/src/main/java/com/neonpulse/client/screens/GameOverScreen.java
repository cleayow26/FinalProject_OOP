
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

public class GameOverScreen extends ScreenAdapter {

    private final Game game;
    private final int finalScore;

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private float time = 0f;

    private float screenWidth;
    private float screenHeight;

    private final float buttonWidth = 260f;
    private final float buttonHeight = 55f;

    private float retryX;
    private float retryY;

    private float menuX;
    private float menuY;

    private boolean disposed = false;

    private final Color background =
            new Color(0.025f, 0.02f, 0.07f, 1f);

    private final Color cyan =
            new Color(0f, 0.85f, 1f, 1f);

    private final Color magenta =
            new Color(1f, 0.12f, 0.4f, 1f);

    private final Color purple =
            new Color(0.65f, 0.15f, 1f, 1f);

    public GameOverScreen(Game game, int finalScore) {
        this.game = game;
        this.finalScore = Math.max(0, finalScore);
    }

    @Override
    public void show() {

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        layout = new GlyphLayout();

        updateButtonPositions();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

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

                float x = screenX;
                float y = Gdx.graphics.getHeight() - screenY;

                if (insideButton(
                        x, y,
                        retryX, retryY,
                        buttonWidth, buttonHeight
                )) {

                    retryGame();
                    return true;
                }

                if (insideButton(
                        x, y,
                        menuX, menuY,
                        buttonWidth, buttonHeight
                )) {

                    returnToMenu();
                    return true;
                }

                return false;
            }
        });
    }

    private void updateButtonPositions() {

        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();

        retryX = screenWidth / 2f - buttonWidth / 2f;
        retryY = screenHeight / 2f - 65f;

        menuX = screenWidth / 2f - buttonWidth / 2f;
        menuY = screenHeight / 2f - 135f;
    }

    private boolean insideButton(
            float x,
            float y,
            float bx,
            float by,
            float width,
            float height
    ) {

        return x >= bx &&
                x <= bx + width &&
                y >= by &&
                y <= by + height;
    }

    @Override
    public void render(float delta) {

        time += delta;

        updateButtonPositions();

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
    }

    private void drawBackground() {

        shapes.begin(ShapeRenderer.ShapeType.Line);

        // Neon background grid
        shapes.setColor(
                0.15f,
                0.08f,
                0.28f,
                0.5f
        );

        for (int x = 0; x < screenWidth; x += 60) {
            shapes.line(x, 0, x, screenHeight);
        }

        for (int y = 0; y < screenHeight; y += 60) {
            shapes.line(0, y, screenWidth, y);
        }

        // Animated neon line
        float pulse = 0.5f +
                0.5f * (float) Math.sin(time * 3f);

        shapes.setColor(
                magenta.r,
                magenta.g,
                magenta.b,
                0.3f + pulse * 0.7f
        );

        shapes.rectLine(
                0,
                90,
                screenWidth,
                90,
                3
        );

        shapes.end();
    }

    private void drawPanel() {

        float panelWidth = 460f;
        float panelHeight = 410f;

        float panelX = screenWidth / 2f - panelWidth / 2f;
        float panelY = screenHeight / 2f - panelHeight / 2f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Main panel
        shapes.setColor(
                0.08f,
                0.045f,
                0.16f,
                1f
        );

        shapes.rect(
                panelX,
                panelY,
                panelWidth,
                panelHeight
        );

        // Top neon border
        shapes.setColor(magenta);

        shapes.rect(
                panelX,
                panelY + panelHeight - 4,
                panelWidth,
                4
        );

        // Bottom neon border
        shapes.setColor(cyan);

        shapes.rect(
                panelX,
                panelY,
                panelWidth,
                3
        );

        shapes.end();
    }

    private void drawContent() {

        batch.begin();

        // GAME OVER title
        font.getData().setScale(3.5f);
        font.setColor(magenta);

        drawCenteredText(
                "GAME OVER",
                screenHeight / 2f + 125f
        );

        // Subtitle
        font.getData().setScale(1.1f);
        font.setColor(Color.LIGHT_GRAY);

        drawCenteredText(
                "DON'T GIVE UP!",
                screenHeight / 2f + 75f
        );

        // Score label
        font.getData().setScale(1.2f);
        font.setColor(cyan);

        drawCenteredText(
                "FINAL SCORE",
                screenHeight / 2f + 25f
        );

        // Final score
        font.getData().setScale(2.5f);
        font.setColor(Color.WHITE);

        drawCenteredText(
                String.valueOf(finalScore),
                screenHeight / 2f - 15f
        );

        // Keyboard instructions
        font.getData().setScale(0.85f);
        font.setColor(Color.LIGHT_GRAY);

        drawCenteredText(
                "R : RETRY     M : MAIN MENU",
                35f
        );

        batch.end();
    }

    private void drawButtons() {

        drawButton(
                "RETRY",
                retryX,
                retryY,
                buttonWidth,
                buttonHeight,
                cyan
        );

        drawButton(
                "MAIN MENU",
                menuX,
                menuY,
                buttonWidth,
                buttonHeight,
                purple
        );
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

        // Button background
        shapes.setColor(
                0.18f,
                0.07f,
                0.30f,
                1f
        );

        shapes.rect(x, y, width, height);

        // Neon top border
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

    private void drawCenteredText(
            String text,
            float y
    ) {

        layout.setText(font, text);

        font.draw(
                batch,
                text,
                (screenWidth - layout.width) / 2f,
                y
        );
    }

    private void retryGame() {

        game.setScreen(new GameplayScreen(game));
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
    }
}
