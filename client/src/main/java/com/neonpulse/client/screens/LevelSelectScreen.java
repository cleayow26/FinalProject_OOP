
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

public class LevelSelectScreen extends ScreenAdapter {

    private final Game game;

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private float width;
    private float height;
    private float time;

    private int selectedLevel = 0;

    private final String[] levelNames = {
            "NEON CITY",
            "CYBER RUSH",
            "PULSE DIMENSION"
    };

    private final String[] descriptions = {
            "ENTER THE NEON WORLD",
            "FEEL THE SPEED",
            "MASTER THE RHYTHM"
    };

    private final String[] difficulties = {
            "EASY",
            "NORMAL",
            "HARD"
    };

    private final Color[] accents = {
            new Color(0f, 0.85f, 1f, 1f),
            new Color(0.7f, 0.2f, 1f, 1f),
            new Color(1f, 0.15f, 0.45f, 1f)
    };

    private final float cardWidth = 260f;
    private final float cardHeight = 300f;

    private float cardStartX;
    private float cardY;

    private float playX;
    private float playY;
    private float backX;
    private float backY;

    private boolean disposed = false;

    public LevelSelectScreen(Game game) {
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
                    goBack();
                    return true;
                }

                if (keycode == Input.Keys.LEFT) {
                    selectedLevel = Math.max(0, selectedLevel - 1);
                    return true;
                }

                if (keycode == Input.Keys.RIGHT) {
                    selectedLevel = Math.min(2, selectedLevel + 1);
                    return true;
                }

                if (keycode == Input.Keys.ENTER ||
                        keycode == Input.Keys.SPACE) {
                    startLevel();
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

                for (int i = 0; i < 3; i++) {

                    float cardX = cardStartX +
                            i * (cardWidth + 25f);

                    if (inside(
                            x, y,
                            cardX, cardY,
                            cardWidth, cardHeight
                    )) {

                        selectedLevel = i;
                        return true;
                    }
                }

                if (inside(x, y, playX, playY, 230, 52)) {
                    startLevel();
                    return true;
                }

                if (inside(x, y, backX, backY, 150, 45)) {
                    goBack();
                    return true;
                }

                return false;
            }
        });
    }

    private void updateLayout() {

        width = Gdx.graphics.getWidth();
        height = Gdx.graphics.getHeight();

        float totalWidth = cardWidth * 3 + 25f * 2;

        cardStartX = (width - totalWidth) / 2f;
        cardY = height / 2f - 90f;

        playX = width / 2f - 115f;
        playY = 85f;

        backX = 35f;
        backY = 35f;
    }

    private boolean inside(
            float x,
            float y,
            float bx,
            float by,
            float bw,
            float bh
    ) {

        return x >= bx && x <= bx + bw
                && y >= by && y <= by + bh;
    }

    @Override
    public void render(float delta) {

        time += delta;

        updateLayout();

        Gdx.gl.glClearColor(
                0.018f,
                0.018f,
                0.055f,
                1f
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        drawBackground();
        drawHeader();
        drawCards();
        drawSelectedInfo();
        drawButtons();
    }

    private void drawBackground() {

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(0.12f, 0.08f, 0.25f, 0.4f);

        for (int x = 0; x < width; x += 55) {
            shapes.line(x, 0, x, height);
        }

        for (int y = 0; y < height; y += 55) {
            shapes.line(0, y, width, y);
        }

        shapes.end();

        float pulse = 0.5f +
                0.5f * (float) Math.sin(time * 2.5f);

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(
                0f,
                0.85f,
                1f,
                0.3f + pulse * 0.5f
        );

        shapes.rect(0, height - 8, width, 2);

        shapes.end();
    }

    private void drawHeader() {

        batch.begin();

        font.getData().setScale(2.8f);
        font.setColor(Color.CYAN);

        drawCentered(
                "SELECT YOUR LEVEL",
                height - 65
        );

        font.getData().setScale(0.95f);
        font.setColor(Color.LIGHT_GRAY);

        drawCentered(
                "CHOOSE YOUR NEXT CHALLENGE",
                height - 100
        );

        batch.end();
    }

    private void drawCards() {

        for (int i = 0; i < 3; i++) {

            float x = cardStartX +
                    i * (cardWidth + 25f);

            boolean selected = i == selectedLevel;

            Color accent = accents[i];

            shapes.begin(ShapeRenderer.ShapeType.Filled);

            // Card background
            shapes.setColor(
                    selected
                            ? new Color(0.12f, 0.08f, 0.27f, 1f)
                            : new Color(0.055f, 0.045f, 0.13f, 1f)
            );

            shapes.rect(
                    x,
                    cardY,
                    cardWidth,
                    cardHeight
            );

            // Card accent
            shapes.setColor(accent);

            shapes.rect(
                    x,
                    cardY + cardHeight - 5,
                    cardWidth,
                    5
            );

            // Decorative visual block
            shapes.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    0.12f
            );

            shapes.rect(
                    x + 15,
                    cardY + 125,
                    cardWidth - 30,
                    115
            );

            // Decorative geometric lines
            shapes.setColor(accent);

            shapes.rect(
                    x + 25,
                    cardY + 140,
                    cardWidth - 50,
                    2
            );

            shapes.rect(
                    x + 25,
                    cardY + 165,
                    cardWidth - 90,
                    2
            );

            shapes.end();

            // Selection border
            if (selected) {

                shapes.begin(ShapeRenderer.ShapeType.Line);

                shapes.setColor(accent);

                shapes.rect(
                        x - 3,
                        cardY - 3,
                        cardWidth + 6,
                        cardHeight + 6
                );

                shapes.end();
            }

            drawCardText(i, x, selected);
        }
    }

    private void drawCardText(
            int index,
            float x,
            boolean selected
    ) {

        batch.begin();

        Color accent = accents[index];

        font.getData().setScale(1.65f);
        font.setColor(accent);

        drawCenteredAt(
                String.format("0%d", index + 1),
                x + cardWidth / 2f,
                cardY + 205
        );

        font.getData().setScale(1.25f);
        font.setColor(Color.WHITE);

        drawCenteredAt(
                levelNames[index],
                x + cardWidth / 2f,
                cardY + 105
        );

        font.getData().setScale(0.75f);
        font.setColor(Color.LIGHT_GRAY);

        drawCenteredAt(
                descriptions[index],
                x + cardWidth / 2f,
                cardY + 78
        );

        font.getData().setScale(0.9f);
        font.setColor(accent);

        drawCenteredAt(
                difficulties[index],
                x + cardWidth / 2f,
                cardY + 35
        );

        if (selected) {

            font.getData().setScale(0.7f);
            font.setColor(Color.WHITE);

            drawCenteredAt(
                    "SELECTED",
                    x + cardWidth / 2f,
                    cardY + 15
            );
        }

        batch.end();
    }

    private void drawSelectedInfo() {

        batch.begin();

        font.getData().setScale(0.85f);
        font.setColor(Color.LIGHT_GRAY);

        drawCentered(
                "SELECTED: " + levelNames[selectedLevel],
                165
        );

        batch.end();
    }

    private void drawButtons() {

        drawButton(
                "PLAY LEVEL",
                playX,
                playY,
                230,
                52,
                accents[selectedLevel]
        );

        drawButton(
                "BACK",
                backX,
                backY,
                150,
                45,
                Color.MAGENTA
        );
    }

    private void drawButton(
            String text,
            float x,
            float y,
            float w,
            float h,
            Color accent
    ) {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.09f, 0.055f, 0.22f, 1f);

        shapes.rect(x, y, w, h);

        shapes.setColor(accent);

        shapes.rect(x, y + h - 3, w, 3);

        shapes.end();

        batch.begin();

        font.getData().setScale(1.15f);
        font.setColor(Color.WHITE);

        layout.setText(font, text);

        font.draw(
                batch,
                text,
                x + (w - layout.width) / 2f,
                y + (h + layout.height) / 2f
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

    private void drawCenteredAt(
            String text,
            float centerX,
            float y
    ) {

        layout.setText(font, text);

        font.draw(
                batch,
                text,
                centerX - layout.width / 2f,
                y
        );
    }

    private void startLevel() {

        // Current gameplay prototype uses one shared level.
        // Individual level loading will be integrated later.
        game.setScreen(new GameplayScreen(game));
    }

    private void goBack() {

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

        if (disposed) return;

        disposed = true;

        if (shapes != null) shapes.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
    }
}