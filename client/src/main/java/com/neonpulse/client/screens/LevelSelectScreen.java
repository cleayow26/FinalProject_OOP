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
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.StageCatalog;
import com.neonpulse.client.progression.ProgressionManager;
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.rhythm.StrictJudgementStrategy;
import com.neonpulse.client.ui.GameViewport;

public class LevelSelectScreen extends ScreenAdapter {

    private final Game game;

    private ShapeRenderer shape;
    private SpriteBatch batch;
    private BitmapFont titleFont;
    private BitmapFont font;
    private BitmapFont smallFont;
    private GlyphLayout layout;

    private final Color background =
            new Color(0.025f, 0.035f, 0.09f, 1f);

    private final Color cyan =
            new Color(0.1f, 0.9f, 1f, 1f);

    private final Color purple =
            new Color(0.65f, 0.35f, 1f, 1f);

    private final Color green =
            new Color(0.2f, 1f, 0.65f, 1f);

    private final Color gold =
            new Color(1f, 0.75f, 0.2f, 1f);

    private final Color muted =
            new Color(0.55f, 0.62f, 0.75f, 1f);

    private final Color[] levelColors = {
            cyan,
            purple,
            gold
    };

    private final Rectangle[] levelCards = {
            new Rectangle(),
            new Rectangle(),
            new Rectangle()
    };

    private final Rectangle playButton = new Rectangle();
    private final Rectangle backButton = new Rectangle();
    private final Rectangle standardButton = new Rectangle();
    private final Rectangle strictButton = new Rectangle();

    private boolean strictMode = false;

    private int selectedLevel = 0;

    private boolean transitioning = false;
    private boolean disposed = false;

    private float transitionTimer = 0f;

    private final float transitionDuration = 0.3f;

    public LevelSelectScreen(Game game) {
        this.game = game;
        initialize();
    }

    private void initialize() {

        shape = new ShapeRenderer();
        batch = new SpriteBatch();

        titleFont = new BitmapFont();
        titleFont.getData().setScale(3f);

        font = new BitmapFont();
        font.getData().setScale(1.3f);

        smallFont = new BitmapFont();
        smallFont.getData().setScale(0.95f);

        layout = new GlyphLayout();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (transitioning) return true;

                if (keycode == Input.Keys.LEFT ||
                        keycode == Input.Keys.A) {

                    selectedLevel =
                            Math.max(0, selectedLevel - 1);

                    return true;
                }

                if (keycode == Input.Keys.RIGHT ||
                        keycode == Input.Keys.D) {

                    selectedLevel =
                            Math.min(ProgressionManager.getMaxUnlockedLevel(), selectedLevel + 1);

                    return true;
                }

                if (keycode == Input.Keys.NUM_1) {
                    selectedLevel = 0;
                    return true;
                }

                if (keycode == Input.Keys.NUM_2) {
                    selectedLevel = Math.min(1,
                            ProgressionManager.getMaxUnlockedLevel());
                    return true;
                }

                if (keycode == Input.Keys.NUM_3) {
                    selectedLevel = Math.min(2,
                            ProgressionManager.getMaxUnlockedLevel());
                    return true;
                }

                if (keycode == Input.Keys.TAB ||
                        keycode == Input.Keys.UP ||
                        keycode == Input.Keys.DOWN) {
                    strictMode = !strictMode;
                    return true;
                }

                if (keycode == Input.Keys.ENTER ||
                        keycode == Input.Keys.SPACE) {

                    startLevel();
                    return true;
                }

                if (keycode == Input.Keys.ESCAPE) {
                    goBack();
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

                for (int i = 0; i < levelCards.length; i++) {

                    if (levelCards[i].contains(x, y)) {
                        selectedLevel = i;
                        return true;
                    }
                }

                if (standardButton.contains(x, y)) {
                    strictMode = false;
                    return true;
                }

                if (strictButton.contains(x, y)) {
                    strictMode = true;
                    return true;
                }

                if (playButton.contains(x, y)) {
                    startLevel();
                    return true;
                }

                if (backButton.contains(x, y)) {
                    goBack();
                    return true;
                }

                return false;
            }
        });
    }

    @Override
    public void resize(int width, int height) {
        GameViewport.update(width, height);
        GameViewport.apply();
        shape.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());
    }

    @Override
    public void render(float delta) {

        GameViewport.apply();
        shape.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());

        Gdx.gl.glClearColor(
                background.r,
                background.g,
                background.b,
                background.a
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        drawBackground();
        drawHeader();
        drawLevelCards();
        drawSelectedInformation();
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
                game.setScreen(new GameplayScreen(game, selectedLevel,
                            createStageLevel(), createStrategy()));
            }
        }
    }

    private void drawBackground() {

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(0.08f, 0.2f, 0.32f, 0.35f);

        for (int x = 0; x < width; x += 64) {
            shape.line(x, 0, x, height);
        }

        for (int y = 0; y < height; y += 64) {
            shape.line(0, y, width, y);
        }

        shape.end();
    }

    private void drawHeader() {

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        batch.begin();

        titleFont.setColor(Color.WHITE);

        String title = "SELECT LEVEL";

        layout.setText(titleFont, title);

        titleFont.draw(
                batch,
                title,
                (width - layout.width) / 2f,
                height - 65
        );

        smallFont.setColor(cyan);

        String subtitle = "CHOOSE YOUR RHYTHM CHALLENGE";

        layout.setText(smallFont, subtitle);

        smallFont.draw(
                batch,
                subtitle,
                (width - layout.width) / 2f,
                height - 105
        );

        batch.end();
    }

    private void drawLevelCards() {

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        float cardWidth = Math.min(250f, width * 0.27f);
        float cardHeight = 205f;
        float gap = Math.min(28f, width * 0.025f);

        float totalWidth = cardWidth * 3 + gap * 2;
        float startX = (width - totalWidth) / 2f;

        float y = height * 0.43f;

        for (int i = 0; i < 3; i++) {

            float x = startX + i * (cardWidth + gap);

            levelCards[i].set(
                    x,
                    y,
                    cardWidth,
                    cardHeight
            );

            boolean selected = selectedLevel == i;

            Color accent = levelColors[i];
            StageCatalog.Stage stage = StageCatalog.stage(i);

            shape.begin(ShapeRenderer.ShapeType.Filled);

            shape.setColor(
                    selected
                            ? new Color(0.09f, 0.09f, 0.19f, 1f)
                            : new Color(0.045f, 0.055f, 0.12f, 1f)
            );

            shape.rect(x, y, cardWidth, cardHeight);

            shape.end();

            shape.begin(ShapeRenderer.ShapeType.Line);

            shape.setColor(
                    selected ? accent : muted
            );

            shape.rect(x, y, cardWidth, cardHeight);

            shape.end();

            shape.begin(ShapeRenderer.ShapeType.Filled);

            shape.setColor(accent);

            shape.rect(
                    x,
                    y + cardHeight - 5,
                    cardWidth,
                    5
            );

            shape.end();

            batch.begin();

            font.setColor(accent);

            layout.setText(font, "0" + (i + 1));

            font.draw(
                    batch,
                    "0" + (i + 1),
                    x + 18,
                    y + cardHeight - 35
            );

            font.setColor(Color.WHITE);

            layout.setText(font, stage.name());

            font.draw(
                    batch,
                    stage.name(),
                    x + 18,
                    y + cardHeight - 82
            );

            font.setColor(accent);

            smallFont.setColor(accent);

            smallFont.draw(
                    batch,
                    stage.difficulty(),
                    x + 18,
                    y + 62
            );

            if (!ProgressionManager.isUnlocked(i)) {
                smallFont.setColor(gold);
                smallFont.draw(batch, "LOCKED", x + cardWidth - 85, y + cardHeight - 35);
            } else {
                smallFont.setColor(green);
                smallFont.draw(batch, "UNLOCKED", x + cardWidth - 105, y + cardHeight - 35);
            }

            smallFont.setColor(muted);

            smallFont.draw(
                    batch,
                    stage.description(),
                    x + 18,
                    y + 32
            );

            if (selected) {

                font.setColor(Color.WHITE);

                font.draw(
                        batch,
                        "SELECTED",
                        x + 18,
                        y + 15
                );
            }

            batch.end();
        }
    }

    private void drawSelectedInformation() {

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        float centerX = width / 2f;

        batch.begin();

        smallFont.setColor(muted);

        String text = "CURRENT SELECTION";

        layout.setText(smallFont, text);

        smallFont.draw(
                batch,
                text,
                centerX - layout.width / 2f,
                height * 0.34f
        );

        font.setColor(levelColors[selectedLevel]);

        String selectedName = StageCatalog.stage(selectedLevel).name();

        layout.setText(font, selectedName);

        font.draw(
                batch,
                selectedName,
                centerX - layout.width / 2f,
                height * 0.29f
        );

        JudgementStrategy strategy = createStrategy();
        smallFont.setColor(muted);
        String bpmInfo = Math.round(
                StageCatalog.stage(selectedLevel).song().getBpm()) + " BPM  |  " +
                String.format(java.util.Locale.US, "%.3f",
                        strategy.getGoodWindowMs() / 1000f) +
                "s GOOD WINDOW";
        layout.setText(smallFont, bpmInfo);
        smallFont.draw(
                batch,
                bpmInfo,
                centerX - layout.width / 2f,
                height * 0.245f
        );

        String ruleSummary = String.format(
                java.util.Locale.US,
                "%s: +/-%.0fms PERFECT | +/-%.0fms GOOD | -%d SPAM",
                strategy.getName(),
                strategy.getPerfectWindowMs(),
                strategy.getGoodWindowMs(),
                strategy.getSpamPenaltyPoints()
        );
        layout.setText(smallFont, ruleSummary);
        smallFont.setColor(muted);
        smallFont.draw(
                batch,
                ruleSummary,
                centerX - layout.width / 2f,
                height * 0.215f
        );

        batch.end();
    }

    private void drawButtons() {

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        float playWidth = 230f;
        float playHeight = 48f;
        float toggleWidth = Math.min(118f, Math.max(70f, (width - playWidth - 72f) / 2f));
        float gap = 12f;
        float rowWidth = toggleWidth * 2f + playWidth + gap * 2f;
        float rowX = (width - rowWidth) / 2f;

        standardButton.set(
                rowX,
                height * 0.13f,
                toggleWidth,
                playHeight
        );

        playButton.set(
                rowX + toggleWidth + gap,
                height * 0.13f,
                playWidth,
                playHeight
        );

        strictButton.set(
                rowX + toggleWidth + gap + playWidth + gap,
                height * 0.13f,
                toggleWidth,
                playHeight
        );

        backButton.set(
                30,
                30,
                110,
                42
        );

        drawButton(
                standardButton,
                "STANDARD",
                strictMode ? muted : cyan,
                !strictMode
        );

        drawButton(
                playButton,
                "PLAY LEVEL",
                cyan,
                true
        );

        drawButton(
                strictButton,
                "STRICT",
                strictMode ? gold : muted,
                strictMode
        );

        drawButton(
                backButton,
                "BACK",
                purple,
                false
        );

        batch.begin();

        smallFont.setColor(muted);

        String instruction = "1/2/3 STAGE     TAB MODE     ARROWS SELECT     ENTER PLAY     ESC BACK";

        layout.setText(smallFont, instruction);

        smallFont.draw(
                batch,
                instruction,
                (width - layout.width) / 2f,
                22
        );

        batch.end();
    }

    private void drawButton(
            Rectangle rectangle,
            String label,
            Color accent,
            boolean filled
    ) {

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(
                filled
                        ? new Color(0.07f, 0.09f, 0.18f, 1f)
                        : new Color(0.045f, 0.055f, 0.12f, 1f)
        );

        shape.rect(
                rectangle.x,
                rectangle.y,
                rectangle.width,
                rectangle.height
        );

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(accent);

        shape.rect(
                rectangle.x,
                rectangle.y,
                rectangle.width,
                rectangle.height
        );

        shape.end();

        batch.begin();

        font.setColor(Color.WHITE);

        layout.setText(font, label);

        font.draw(
                batch,
                label,
                rectangle.x + (rectangle.width - layout.width) / 2f,
                rectangle.y + (rectangle.height + layout.height) / 2f
        );

        batch.end();
    }

    private void drawTransition(float alpha) {

        Gdx.gl.glEnable(GL20.GL_BLEND);

        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0f, 0f, 0f, alpha);

        shape.rect(
                0,
                0,
                GameViewport.WIDTH,
                GameViewport.HEIGHT
        );

        shape.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private LevelData createStageLevel() {
        return StageCatalog.levelFor(selectedLevel);
    }

    private JudgementStrategy createStrategy() {
        return strictMode
                ? new StrictJudgementStrategy()
                : new StandardJudgementStrategy();
    }

    private void startLevel() {

        if (transitioning || !ProgressionManager.isUnlocked(selectedLevel)) return;

        transitioning = true;
        transitionTimer = 0f;
    }

    private void goBack() {

        if (transitioning) return;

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

        if (shape != null) shape.dispose();
        if (batch != null) batch.dispose();

        if (titleFont != null) titleFont.dispose();
        if (font != null) font.dispose();
        if (smallFont != null) smallFont.dispose();
    }
}
