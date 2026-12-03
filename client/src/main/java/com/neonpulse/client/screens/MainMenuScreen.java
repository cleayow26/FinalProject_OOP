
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

public class MainMenuScreen extends ScreenAdapter {

    private final Game game;

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private float time = 0f;
    private float width;
    private float height;

    private final float buttonWidth = 260f;
    private final float buttonHeight = 55f;

    private float startX, startY;
    private float settingsX, settingsY;
    private float exitX, exitY;

    private boolean disposed = false;

    private final Color cyan =
            new Color(0f, 0.85f, 1f, 1f);

    private final Color purple =
            new Color(0.65f, 0.15f, 1f, 1f);

    private final Color pink =
            new Color(1f, 0.15f, 0.48f, 1f);

    private final Color background =
            new Color(0.018f, 0.018f, 0.055f, 1f);

    public MainMenuScreen(Game game) {
        this.game = game;
    }

    @Override
    public void show() {

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        layout = new GlyphLayout();

        updateLayout();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (keycode == Input.Keys.ESCAPE) {
                    Gdx.app.exit();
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

                if (inside(x, y, startX, startY)) {
                    game.setScreen(new LevelSelectScreen(game));
                    return true;
                }

                if (inside(x, y, settingsX, settingsY)) {
                    game.setScreen(new SettingsScreen(game));
                    return true;
                }

                if (inside(x, y, exitX, exitY)) {
                    Gdx.app.exit();
                    return true;
                }

                return false;
            }
        });
    }

    private void updateLayout() {

        width = Gdx.graphics.getWidth();
        height = Gdx.graphics.getHeight();

        float centerX = width / 2f;
        float centerY = height / 2f;

        startX = centerX - buttonWidth / 2f;
        startY = centerY - 30f;

        settingsX = centerX - buttonWidth / 2f;
        settingsY = centerY - 100f;

        exitX = centerX - buttonWidth / 2f;
        exitY = centerY - 170f;
    }

    private boolean inside(
            float x,
            float y,
            float bx,
            float by
    ) {

        return x >= bx && x <= bx + buttonWidth
                && y >= by && y <= by + buttonHeight;
    }

    @Override
    public void render(float delta) {

        time += delta;

        updateLayout();

        Gdx.gl.glClearColor(
                background.r,
                background.g,
                background.b,
                background.a
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        drawBackground();
        drawDecorations();
        drawTitle();
        drawButtons();
        drawFooter();
    }

    private void drawBackground() {

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(0.13f, 0.08f, 0.28f, 0.4f);

        for (int x = 0; x < width; x += 60) {
            shapes.line(x, 0, x, height);
        }

        for (int y = 0; y < height; y += 60) {
            shapes.line(0, y, width, y);
        }

        shapes.end();
    }

    private void drawDecorations() {

        float pulse = 0.5f +
                0.5f * (float) Math.sin(time * 3f);

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(
                cyan.r,
                cyan.g,
                cyan.b,
                0.3f + pulse * 0.5f
        );

        shapes.rect(0, 85, width, 3);

        shapes.setColor(purple);

        shapes.rect(0, height - 20, width, 2);

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(0.4f, 0.15f, 0.8f, 0.6f);

        shapes.circle(
                width * 0.15f,
                height * 0.65f,
                65 + pulse * 8
        );

        shapes.circle(
                width * 0.85f,
                height * 0.65f,
                65 + pulse * 8
        );

        shapes.end();
    }

    private void drawTitle() {

        batch.begin();

        font.getData().setScale(4.2f);
        font.setColor(cyan);

        drawCentered(
                "NEON PULSE",
                height * 0.82f
        );

        font.getData().setScale(1.15f);
        font.setColor(pink);

        drawCentered(
                "JUMP. DODGE. SYNC.",
                height * 0.72f
        );

        font.getData().setScale(0.9f);
        font.setColor(Color.LIGHT_GRAY);

        drawCentered(
                "A 2D RHYTHM PLATFORMER",
                height * 0.66f
        );

        batch.end();
    }

    private void drawButtons() {

        drawButton("START GAME", startX, startY, cyan);

        drawButton("SETTINGS", settingsX, settingsY, purple);

        drawButton("EXIT", exitX, exitY, pink);
    }

    private void drawButton(
            String text,
            float x,
            float y,
            Color accent
    ) {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.08f, 0.055f, 0.20f, 1f);

        shapes.rect(
                x,
                y,
                buttonWidth,
                buttonHeight
        );

        shapes.setColor(accent);

        shapes.rect(
                x,
                y + buttonHeight - 3,
                buttonWidth,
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
                x + (buttonWidth - layout.width) / 2f,
                y + (buttonHeight + layout.height) / 2f
        );

        batch.end();
    }

    private void drawFooter() {

        batch.begin();

        font.getData().setScale(0.8f);
        font.setColor(Color.GRAY);

        drawCentered(
                "NEON PULSE | OOP FINAL PROJECT",
                35f
        );

        batch.end();
    }

    private void drawCentered(String text, float y) {

        layout.setText(font, text);

        font.draw(
                batch,
                text,
                (width - layout.width) / 2f,
                y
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
        if (font != null) font.dispose();
    }
}