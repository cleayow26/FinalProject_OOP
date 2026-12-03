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
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.rhythm.StrictJudgementStrategy;
import com.neonpulse.client.systems.SongConfig;

public class LevelSelectScreen extends ScreenAdapter {

    private final Game game;
    private final SongConfig[] stages = {
            SongConfig.stage1(),
            SongConfig.stage2()
    };

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private int selectedStageIndex = 0;
    private boolean strictMode = false;

    private float screenWidth;
    private float screenHeight;

    public LevelSelectScreen(Game game) {
        this.game = game;
    }

    @Override
    public void show() {
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        layout = new GlyphLayout();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.LEFT || keycode == Input.Keys.A || keycode == Input.Keys.NUM_1) {
                    selectedStageIndex = 0;
                    return true;
                }
                if (keycode == Input.Keys.RIGHT || keycode == Input.Keys.D || keycode == Input.Keys.NUM_2) {
                    selectedStageIndex = 1;
                    return true;
                }
                if (keycode == Input.Keys.TAB || keycode == Input.Keys.UP || keycode == Input.Keys.DOWN) {
                    strictMode = !strictMode;
                    return true;
                }
                if (keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE) {
                    launchSelectedStage();
                    return true;
                }
                if (keycode == Input.Keys.ESCAPE) {
                    returnToMenu();
                    return true;
                }
                return false;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                float x = screenX;
                float y = Gdx.graphics.getHeight() - screenY;

                float cardW = 290f;
                float cardH = 150f;
                float gap = 36f;
                float totalW = cardW * 2f + gap;
                float startX = (screenWidth - totalW) / 2f;
                float cardY = screenHeight * 0.52f;

                if (inside(x, y, startX, cardY, cardW, cardH)) {
                    selectedStageIndex = 0;
                    return true;
                }
                if (inside(x, y, startX + cardW + gap, cardY, cardW, cardH)) {
                    selectedStageIndex = 1;
                    return true;
                }

                float diffW = 220f;
                float diffH = 54f;
                float diffStartX = (screenWidth - (diffW * 2f + 24f)) / 2f;
                float diffY = screenHeight * 0.34f;

                if (inside(x, y, diffStartX, diffY, diffW, diffH)) {
                    strictMode = false;
                    return true;
                }
                if (inside(x, y, diffStartX + diffW + 24f, diffY, diffW, diffH)) {
                    strictMode = true;
                    return true;
                }

                float btnW = 260f;
                float btnH = 54f;
                float btnX = (screenWidth - btnW) / 2f;

                if (inside(x, y, btnX, screenHeight * 0.19f, btnW, btnH)) {
                    launchSelectedStage();
                    return true;
                }
                if (inside(x, y, btnX, screenHeight * 0.09f, btnW, btnH)) {
                    returnToMenu();
                    return true;
                }

                return false;
            }
        });
    }

    private boolean inside(float x, float y, float bx, float by, float w, float h) {
        return x >= bx && x <= bx + w && y >= by && y <= by + h;
    }

    @Override
    public void render(float delta) {
        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();

        Gdx.gl.glClearColor(0.025f, 0.025f, 0.075f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        drawGrid();

        drawCenteredText("SELECT STAGE & RHYTHM", screenHeight * 0.88f, Color.WHITE, 2.0f);
        drawCenteredText("CHOOSE TRACK TEMPO AND TIMING DIFFICULTY", screenHeight * 0.81f, Color.CYAN, 1.0f);

        float cardW = 290f;
        float cardH = 150f;
        float gap = 36f;
        float totalW = cardW * 2f + gap;
        float startX = (screenWidth - totalW) / 2f;
        float cardY = screenHeight * 0.52f;

        for (int i = 0; i < stages.length; i++) {
            drawStageCard(stages[i], startX + i * (cardW + gap), cardY, cardW, cardH, i == selectedStageIndex);
        }

        float diffW = 220f;
        float diffH = 54f;
        float diffStartX = (screenWidth - (diffW * 2f + 24f)) / 2f;
        float diffY = screenHeight * 0.34f;

        drawToggleButton("STANDARD MODE", diffStartX, diffY, diffW, diffH, !strictMode, Color.CYAN);
        drawToggleButton("STRICT MODE", diffStartX + diffW + 24f, diffY, diffW, diffH, strictMode, Color.MAGENTA);

        String ruleSummary = strictMode
                ? "STRICT: +/-35ms PERFECT | +/-80ms GOOD | -100 OFF-BEAT SPAM"
                : "STANDARD: +/-60ms PERFECT | +/-130ms GOOD | -50 OFF-BEAT SPAM";
        drawCenteredText(ruleSummary, screenHeight * 0.30f, Color.LIGHT_GRAY, 0.95f);

        float btnW = 260f;
        float btnH = 54f;
        float btnX = (screenWidth - btnW) / 2f;

        drawActionButton("PLAY STAGE", btnX, screenHeight * 0.19f, btnW, btnH, Color.CYAN);
        drawActionButton("MAIN MENU", btnX, screenHeight * 0.09f, btnW, btnH, Color.PURPLE);
    }

    private void drawGrid() {
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(0.13f, 0.09f, 0.25f, 0.45f);
        for (int x = 0; x < screenWidth; x += 60) {
            shapes.line(x, 0, x, screenHeight);
        }
        for (int y = 0; y < screenHeight; y += 60) {
            shapes.line(0, y, screenWidth, y);
        }
        shapes.end();
    }

    private void drawStageCard(SongConfig cfg, float x, float y, float w, float h, boolean selected) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(selected ? 0.16f : 0.09f, selected ? 0.09f : 0.055f, selected ? 0.32f : 0.19f, 1f);
        shapes.rect(x, y, w, h);

        shapes.setColor(selected ? Color.CYAN : new Color(0.35f, 0.2f, 0.55f, 1f));
        shapes.rect(x, y + h - 5f, w, 5f);
        if (selected) {
            shapes.rect(x, y, w, 3f);
        }
        shapes.end();

        batch.begin();
        font.getData().setScale(1.45f);
        font.setColor(selected ? Color.CYAN : Color.WHITE);
        layout.setText(font, cfg.getTitle());
        font.draw(batch, cfg.getTitle(), x + (w - layout.width) / 2f, y + h - 24f);

        font.getData().setScale(1.0f);
        font.setColor(Color.WHITE);
        layout.setText(font, cfg.getSubtitle());
        font.draw(batch, cfg.getSubtitle(), x + (w - layout.width) / 2f, y + h - 62f);

        String barsInfo = String.format("BARS %.0f - %.0f", cfg.getStartBar(), cfg.getEndBar());
        font.getData().setScale(0.95f);
        font.setColor(Color.LIGHT_GRAY);
        layout.setText(font, barsInfo);
        font.draw(batch, barsInfo, x + (w - layout.width) / 2f, y + h - 92f);

        String tag = selected ? "[ SELECTED ]" : "CLICK TO SELECT";
        font.setColor(selected ? Color.YELLOW : Color.GRAY);
        layout.setText(font, tag);
        font.draw(batch, tag, x + (w - layout.width) / 2f, y + 26f);
        batch.end();
    }

    private void drawToggleButton(String text, float x, float y, float w, float h, boolean active, Color accent) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(active ? 0.24f : 0.12f, active ? 0.11f : 0.06f, active ? 0.42f : 0.24f, 1f);
        shapes.rect(x, y, w, h);
        shapes.setColor(active ? accent : Color.DARK_GRAY);
        shapes.rect(x, y + h - 4f, w, 4f);
        shapes.end();

        batch.begin();
        font.getData().setScale(1.1f);
        font.setColor(active ? Color.WHITE : Color.LIGHT_GRAY);
        layout.setText(font, text);
        font.draw(batch, text, x + (w - layout.width) / 2f, y + (h + layout.height) / 2f);
        batch.end();
    }

    private void drawActionButton(String text, float x, float y, float w, float h, Color accent) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.20f, 0.09f, 0.34f, 1f);
        shapes.rect(x, y, w, h);
        shapes.setColor(accent);
        shapes.rect(x, y + h - 3f, w, 3f);
        shapes.end();

        batch.begin();
        font.getData().setScale(1.25f);
        font.setColor(Color.WHITE);
        layout.setText(font, text);
        font.draw(batch, text, x + (w - layout.width) / 2f, y + (h + layout.height) / 2f);
        batch.end();
    }

    private void drawCenteredText(String text, float y, Color color, float scale) {
        batch.begin();
        font.getData().setScale(scale);
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, text, (screenWidth - layout.width) / 2f, y);
        batch.end();
    }

    private void launchSelectedStage() {
        SongConfig selectedConfig = stages[selectedStageIndex];
        LevelData levelData = LevelData.createStageLevel(selectedConfig);
        JudgementStrategy strategy = strictMode
                ? new StrictJudgementStrategy()
                : new StandardJudgementStrategy();
        game.setScreen(new GameplayScreen(game, levelData, strategy));
        dispose();
    }

    private void returnToMenu() {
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