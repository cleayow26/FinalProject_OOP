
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
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.StageCatalog;
import com.neonpulse.client.progression.ProgressionManager;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.systems.SongConfig;

public class LevelSelectScreen extends ScreenAdapter {

    private static final float VIRTUAL_WIDTH = 1280f;
    private static final float VIRTUAL_HEIGHT = 720f;

    private OrthographicCamera camera;
    private FitViewport viewport;
    private final Vector3 touchPoint = new Vector3();

    private final Game game;

    private ShapeRenderer shape;
    private SpriteBatch batch;

    private BitmapFont titleFont;
    private BitmapFont font;
    private BitmapFont smallFont;

    private GlyphLayout layout;

    private final Color background =
            new Color(0.012f, 0.018f, 0.055f, 1f);

    private final Color cyan =
            new Color(0.1f, 0.9f, 1f, 1f);

    private final Color purple =
            new Color(0.65f, 0.35f, 1f, 1f);

    private final Color green =
            new Color(0.2f, 1f, 0.65f, 1f);

    private final Color gold =
            new Color(1f, 0.75f, 0.2f, 1f);

    private final Color pink =
            new Color(1f, 0.2f, 0.72f, 1f);

    private final Color muted =
            new Color(0.55f, 0.62f, 0.75f, 1f);

    private final String[] levelNames = {
            "NEON CITY",
            "CYBER RUSH",
            "PULSE DIMENSION"
    };

    private final String[] difficulties = {
            "EASY",
            "NORMAL",
            "HARD"
    };

    private final String[] descriptions = {
            "Start your rhythm journey.",
            "Challenge your timing and reflexes.",
            "Master the ultimate rhythm challenge."
    };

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

    private int selectedLevel = 0;

    private boolean transitioning = false;
    private boolean disposed = false;

    private float transitionTimer = 0f;
    private float elapsedTime = 0f;

    private final float transitionDuration = 0.3f;

    public LevelSelectScreen(Game game) {
        this.game = game;
        initialize();
    }

    private void initialize() {

        camera = new OrthographicCamera();
        viewport = new FitViewport(VIRTUAL_WIDTH, VIRTUAL_HEIGHT, camera);
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        shape = new ShapeRenderer();
        batch = new SpriteBatch();

        titleFont = new BitmapFont();
        titleFont.getData().setScale(3f);

        font = new BitmapFont();
        font.getData().setScale(1.3f);

        smallFont = new BitmapFont();
        smallFont.getData().setScale(0.95f);

        layout = new GlyphLayout();

        selectedLevel = MathUtils.clamp(
                selectedLevel,
                0,
                ProgressionManager.getMaxUnlockedLevel()
        );

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (transitioning) return true;

                if (keycode == Input.Keys.LEFT ||
                        keycode == Input.Keys.A) {

                    selectedLevel = Math.max(0, selectedLevel - 1);
                    return true;
                }

                if (keycode == Input.Keys.RIGHT ||
                        keycode == Input.Keys.D) {

                    selectedLevel = Math.min(
                            ProgressionManager.getMaxUnlockedLevel(),
                            selectedLevel + 1
                    );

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

                touchPoint.set(screenX, screenY, 0f);
                viewport.unproject(touchPoint);
                float x = touchPoint.x;
                float y = touchPoint.y;

                for (int i = 0; i < levelCards.length; i++) {

                    if (levelCards[i].contains(x, y)) {

                        if (ProgressionManager.isUnlocked(i)) {
                            selectedLevel = i;
                        }

                        return true;
                    }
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
    public void render(float delta) {

        Gdx.gl.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        viewport.apply();
        camera.update();
        shape.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        float safeDelta = Math.min(delta, 0.05f);
        elapsedTime += safeDelta;

        drawBackground();
        drawForest();
        drawMoon();
        drawAtmosphere();
        drawHeader();
        drawLevelCards();
        drawSelectedInformation();
        drawButtons();

        if (transitioning) {

            transitionTimer += safeDelta;

            float alpha = MathUtils.clamp(
                    transitionTimer / transitionDuration,
                    0f,
                    1f
            );

            drawTransition(alpha);

            if (transitionTimer >= transitionDuration) {
                game.setScreen(
                        new GameplayScreen(game, selectedLevel)
                );
            }
        }
    }

    private void enableBlend() {

        Gdx.gl.glEnable(GL20.GL_BLEND);

        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );
    }

    private void disableBlend() {
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawBackground() {

        float width = VIRTUAL_WIDTH;
        float height = VIRTUAL_HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0.012f, 0.018f, 0.055f, 1f);
        shape.rect(0, 0, width, height);

        shape.setColor(0.025f, 0.035f, 0.12f, 0.65f);
        shape.rect(0, height * 0.35f, width, height * 0.65f);

        float pulse = 0.5f +
                0.5f * MathUtils.sin(elapsedTime * 0.5f);

        shape.setColor(0.35f, 0.08f, 0.65f, 0.04f + pulse * 0.02f);
        shape.circle(width * 0.5f, height * 0.65f, height * 0.48f);

        shape.setColor(0.02f, 0.55f, 0.75f, 0.05f);
        shape.circle(width * 0.15f, height * 0.45f, height * 0.3f);

        shape.setColor(0.55f, 0.05f, 0.55f, 0.05f);
        shape.circle(width * 0.85f, height * 0.5f, height * 0.35f);

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(0.08f, 0.35f, 0.55f, 0.1f);

        for (int x = 0; x < width; x += 75) {
            shape.line(x, 0, x, height);
        }

        for (int y = 0; y < height; y += 75) {
            shape.line(0, y, width, y);
        }

        shape.end();

        disableBlend();
    }

    private void drawForest() {

        float width = VIRTUAL_WIDTH;
        float height = VIRTUAL_HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < 14; i++) {

            float x = i * width / 13f;
            float treeHeight = height * (0.15f + (i % 4) * 0.05f);

            shape.setColor(0.015f, 0.045f, 0.085f, 0.95f);

            shape.triangle(
                    x - 90, 0,
                    x, treeHeight,
                    x + 90, 0
            );
        }

        shape.end();

        drawTree(0.035f, height * 0.8f, 0f, cyan);
        drawTree(0.12f, height * 0.65f, 1.2f, purple);
        drawTree(0.23f, height * 0.5f, 2.2f, cyan);

        drawTree(0.965f, height * 0.8f, 1.5f, purple);
        drawTree(0.88f, height * 0.65f, 0.4f, cyan);
        drawTree(0.77f, height * 0.5f, 2.4f, pink);

        disableBlend();
    }

    private void drawTree(
            float position,
            float treeHeight,
            float phase,
            Color accent
    ) {

        float width = VIRTUAL_WIDTH;
        float x = width * position;

        float sway = MathUtils.sin(
                elapsedTime * 0.65f + phase
        ) * 11f;

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(0.025f, 0.13f, 0.2f, 0.9f);

        shape.line(x, 0, x + sway, treeHeight);

        for (int i = 1; i <= 4; i++) {

            float progress = i / 5f;
            float branchY = treeHeight * progress;
            float branchLength = treeHeight * 0.22f;
            float branchX = x + sway * progress;

            shape.line(
                    branchX,
                    branchY,
                    branchX - branchLength,
                    branchY + branchLength * 0.45f
            );

            shape.line(
                    branchX,
                    branchY,
                    branchX + branchLength,
                    branchY + branchLength * 0.45f
            );
        }

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < 4; i++) {

            float progress = i / 4f;
            float leafY = treeHeight * (0.55f + progress * 0.09f);
            float leafX = x + sway * progress;
            float leafSize = treeHeight * 0.09f;

            float movement = MathUtils.sin(
                    elapsedTime * 0.8f + phase + i
            ) * 8f;

            shape.setColor(accent.r, accent.g, accent.b, 0.04f);
            shape.circle(leafX + movement, leafY, leafSize * 1.8f);

            shape.setColor(accent.r, accent.g, accent.b, 0.1f);
            shape.circle(leafX + movement, leafY, leafSize);
        }

        shape.end();
    }

    private void drawMoon() {

        float width = VIRTUAL_WIDTH;
        float height = VIRTUAL_HEIGHT;

        float x = width * 0.83f;
        float y = height * 0.84f;

        float pulse = 0.5f +
                0.5f * MathUtils.sin(elapsedTime * 1.1f);

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0.35f, 0.2f, 0.9f, 0.035f);
        shape.circle(x, y, 100f + pulse * 12f);

        shape.setColor(0.4f, 0.65f, 1f, 0.09f);
        shape.circle(x, y, 65f);

        shape.setColor(0.72f, 0.76f, 1f, 0.8f);
        shape.circle(x, y, 35f);

        shape.end();

        disableBlend();
    }

    private void drawAtmosphere() {

        float width = VIRTUAL_WIDTH;
        float height = VIRTUAL_HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        // Moving fog.
        for (int i = 0; i < 7; i++) {

            float fogX = (elapsedTime * (15f + i * 5f) + i * 210f)
                    % (width + 300f) - 150f;

            float fogY = height * (0.15f + i * 0.06f);

            shape.setColor(
                    i % 2 == 0 ? 0.18f : 0.38f,
                    0.12f,
                    0.65f,
                    0.035f
            );

            shape.ellipse(
                    fogX,
                    fogY,
                    190f,
                    32f
            );
        }

        // Floating fireflies.
        for (int i = 0; i < 55; i++) {

            float x = MathUtils.sin(elapsedTime * 0.45f + i * 2.1f)
                    * width * 0.46f + width * 0.5f;

            float y = MathUtils.sin(elapsedTime * 0.8f + i * 1.7f)
                    * height * 0.35f + height * 0.42f;

            float twinkle = 0.25f + 0.75f *
                    (0.5f + 0.5f * MathUtils.sin(elapsedTime * 3f + i));

            Color c = i % 3 == 0 ? cyan :
                    i % 3 == 1 ? purple : pink;

            shape.setColor(c.r, c.g, c.b, 0.12f * twinkle);
            shape.circle(x, y, 7f);

            shape.setColor(c.r, c.g, c.b, 0.8f * twinkle);
            shape.circle(x, y, 2f);
        }

        shape.end();

        disableBlend();
    }

    private void drawHeader() {

        float width = VIRTUAL_WIDTH;
        float height = VIRTUAL_HEIGHT;

        batch.begin();

        String title = "SELECT YOUR DESTINATION";

        layout.setText(titleFont, title);

        titleFont.setColor(0.85f, 0.95f, 1f, 1f);

        titleFont.draw(
                batch,
                title,
                (width - layout.width) / 2f,
                height - 55f
        );

        String subtitle = "ENTER THE PORTALS. FEEL THE RHYTHM.";

        layout.setText(smallFont, subtitle);

        smallFont.setColor(cyan);

        smallFont.draw(
                batch,
                subtitle,
                (width - layout.width) / 2f,
                height - 90f
        );

        batch.end();

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(purple.r, purple.g, purple.b, 0.2f);
        shape.rect(width * 0.32f, height - 108f, width * 0.36f, 2f);

        shape.setColor(cyan);
        shape.rect(width * 0.43f, height - 108f, width * 0.14f, 2f);

        shape.end();

        disableBlend();
    }

    private void drawLevelCards() {

        float width = VIRTUAL_WIDTH;
        float height = VIRTUAL_HEIGHT;

        float cardWidth = Math.min(250f, width * 0.27f);
        float cardHeight = 205f;
        float gap = Math.min(28f, width * 0.025f);

        float totalWidth = cardWidth * 3f + gap * 2f;
        float startX = (width - totalWidth) / 2f;

        float y = height * 0.40f;

        for (int i = 0; i < 3; i++) {

            float x = startX + i * (cardWidth + gap);

            levelCards[i].set(
                    x,
                    y,
                    cardWidth,
                    cardHeight
            );

            boolean selected = selectedLevel == i;
            boolean unlocked = ProgressionManager.isUnlocked(i);

            Color accent = levelColors[i];

            drawPortalCard(
                    x,
                    y,
                    cardWidth,
                    cardHeight,
                    i,
                    selected,
                    unlocked,
                    accent
            );

            drawPortal(
                    x + cardWidth / 2f,
                    y + cardHeight * 0.68f,
                    selected ? 58f : 45f,
                    i,
                    selected,
                    unlocked,
                    accent
            );

            drawCardText(
                    x,
                    y,
                    cardWidth,
                    cardHeight,
                    i,
                    selected,
                    unlocked,
                    accent
            );
        }
    }

    private void drawPortalCard(
            float x,
            float y,
            float cardWidth,
            float cardHeight,
            int index,
            boolean selected,
            boolean unlocked,
            Color accent
    ) {

        float pulse = 0.5f +
                0.5f * MathUtils.sin(elapsedTime * 2f + index);

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0.015f, 0.025f, 0.075f, 0.92f);
        shape.rect(x, y, cardWidth, cardHeight);

        if (selected && unlocked) {

            shape.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    0.035f + pulse * 0.035f
            );

            shape.rect(
                    x,
                    y,
                    cardWidth,
                    cardHeight
            );
        }

        if (!unlocked) {

            shape.setColor(0.005f, 0.008f, 0.025f, 0.55f);
            shape.rect(x, y, cardWidth, cardHeight);
        }

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(
                accent.r,
                accent.g,
                accent.b,
                unlocked ? (selected ? 0.95f : 0.45f) : 0.18f
        );

        shape.rect(x, y, cardWidth, cardHeight);

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(
                accent.r,
                accent.g,
                accent.b,
                selected && unlocked ? 0.9f : 0.4f
        );

        shape.rect(
                x,
                y + cardHeight - 4f,
                cardWidth,
                4f
        );

        shape.end();

        disableBlend();
    }

    private void drawPortal(
            float centerX,
            float centerY,
            float radius,
            int index,
            boolean selected,
            boolean unlocked,
            Color accent
    ) {

        float pulse = 0.5f +
                0.5f * MathUtils.sin(elapsedTime * 2.5f + index);

        float rotation = elapsedTime * (selected ? 55f : 25f);

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        if (unlocked) {

            shape.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    selected ? 0.09f + pulse * 0.05f : 0.035f
            );

            shape.circle(
                    centerX,
                    centerY,
                    radius * 1.8f
            );

            shape.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    selected ? 0.1f : 0.045f
            );

            shape.circle(
                    centerX,
                    centerY,
                    radius * 1.35f
            );

            shape.setColor(0.015f, 0.025f, 0.07f, 0.95f);

            shape.circle(
                    centerX,
                    centerY,
                    radius * 0.85f
            );

            shape.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    0.12f + pulse * 0.12f
            );

            shape.circle(
                    centerX,
                    centerY,
                    radius * 0.55f
            );

        } else {

            shape.setColor(0.15f, 0.17f, 0.25f, 0.2f);

            shape.circle(
                    centerX,
                    centerY,
                    radius * 1.5f
            );

            shape.setColor(0.015f, 0.02f, 0.045f, 0.95f);

            shape.circle(
                    centerX,
                    centerY,
                    radius * 0.8f
            );
        }

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        if (unlocked) {

            shape.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    selected ? 0.95f : 0.65f
            );

            shape.circle(
                    centerX,
                    centerY,
                    radius
            );

            shape.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    0.35f
            );

            shape.circle(
                    centerX,
                    centerY,
                    radius * 1.18f
            );

            // Rotating orbit marks.
            for (int i = 0; i < 8; i++) {

                float angle = rotation + i * 45f;
                float radians = angle * MathUtils.degreesToRadians;

                float px = centerX +
                        MathUtils.cos(radians) * radius * 1.18f;

                float py = centerY +
                        MathUtils.sin(radians) * radius * 1.18f;

                shape.setColor(
                        accent.r,
                        accent.g,
                        accent.b,
                        selected ? 0.95f : 0.5f
                );

                shape.circle(px, py, selected ? 3f : 2f);
            }

        } else {

            shape.setColor(0.35f, 0.38f, 0.5f, 0.3f);

            shape.circle(
                    centerX,
                    centerY,
                    radius
            );
        }

        shape.end();

        // Orbiting energy particles.
        if (unlocked) {

            shape.begin(ShapeRenderer.ShapeType.Filled);

            for (int i = 0; i < 4; i++) {

                float angle = rotation * 1.5f + i * 90f;
                float radians = angle * MathUtils.degreesToRadians;

                float px = centerX +
                        MathUtils.cos(radians) * radius * 1.38f;

                float py = centerY +
                        MathUtils.sin(radians) * radius * 1.38f;

                shape.setColor(
                        accent.r,
                        accent.g,
                        accent.b,
                        selected ? 0.9f : 0.45f
                );

                shape.circle(
                        px,
                        py,
                        selected ? 3.5f : 2f
                );
            }

            shape.end();
        }

        disableBlend();

        if (!unlocked) {
            drawLock(centerX, centerY);
        }
    }

    private void drawLock(float x, float y) {

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(0.65f, 0.68f, 0.8f, 0.7f);

        shape.arc(
                x,
                y + 6f,
                9f,
                0f,
                180f
        );

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0.45f, 0.48f, 0.6f, 0.85f);

        shape.rect(
                x - 10f,
                y - 12f,
                20f,
                17f
        );

        shape.setColor(0.03f, 0.04f, 0.08f, 1f);

        shape.circle(x, y - 5f, 2f);

        shape.end();

        disableBlend();
    }

    private void drawCardText(
            float x,
            float y,
            float cardWidth,
            float cardHeight,
            int index,
            boolean selected,
            boolean unlocked,
            Color accent
    ) {

        batch.begin();

        smallFont.setColor(
                accent.r,
                accent.g,
                accent.b,
                unlocked ? 1f : 0.4f
        );

        smallFont.draw(
                batch,
                "PORTAL 0" + (index + 1),
                x + 15f,
                y + cardHeight - 17f
        );

        font.setColor(
                unlocked ? Color.WHITE : muted
        );

        layout.setText(font, levelNames[index]);

        font.draw(
                batch,
                levelNames[index],
                x + (cardWidth - layout.width) / 2f,
                y + 58f
        );

        smallFont.setColor(
                unlocked ? accent : muted
        );

        String cardMeta = difficulties[index] + "  |  " +
                StageCatalog.song(index).getBpm() + " BPM";

        layout.setText(smallFont, cardMeta);

        smallFont.draw(
                batch,
                cardMeta,
                x + (cardWidth - layout.width) / 2f,
                y + 35f
        );

        if (unlocked) {

            smallFont.setColor(green);

            String status = selected ? "SELECTED" : "UNLOCKED";

            layout.setText(smallFont, status);

            smallFont.draw(
                    batch,
                    status,
                    x + (cardWidth - layout.width) / 2f,
                    y + 16f
            );

        } else {

            smallFont.setColor(gold);

            String status = "LOCKED";

            layout.setText(smallFont, status);

            smallFont.draw(
                    batch,
                    status,
                    x + (cardWidth - layout.width) / 2f,
                    y + 16f
            );
        }

        batch.end();
    }

    private void drawSelectedInformation() {

        float width = VIRTUAL_WIDTH;
        float height = VIRTUAL_HEIGHT;

        float centerX = width / 2f;

        SongConfig config = StageCatalog.song(selectedLevel);

        batch.begin();

        smallFont.setColor(muted);

        String heading = "CURRENT DESTINATION";

        layout.setText(smallFont, heading);

        smallFont.draw(
                batch,
                heading,
                centerX - layout.width / 2f,
                height * 0.315f
        );

        font.setColor(levelColors[selectedLevel]);

        String selectedName = levelNames[selectedLevel];

        layout.setText(font, selectedName);

        font.draw(
                batch,
                selectedName,
                centerX - layout.width / 2f,
                height * 0.275f
        );

        smallFont.setColor(muted);

        String bpmInfo = config.getBpm() + " BPM  |  " +
                String.format(
                        java.util.Locale.US,
                        "%.2f",
                        new StandardJudgementStrategy().getGoodWindowMs() / 1000f
                ) + "s GOOD WINDOW";

        layout.setText(smallFont, bpmInfo);

        smallFont.draw(
                batch,
                bpmInfo,
                centerX - layout.width / 2f,
                height * 0.235f
        );

        batch.end();
    }

    private void drawButtons() {

        float width = VIRTUAL_WIDTH;
        float height = VIRTUAL_HEIGHT;

        float playWidth = 230f;
        float playHeight = 48f;

        playButton.set(
                (width - playWidth) / 2f,
                height * 0.13f,
                playWidth,
                playHeight
        );

        backButton.set(
                30f,
                30f,
                110f,
                42f
        );

        drawButton(
                playButton,
                "ENTER PORTAL",
                cyan,
                true
        );

        drawButton(
                backButton,
                "BACK",
                purple,
                false
        );

        batch.begin();

        smallFont.setColor(muted);

        String instruction =
                "ARROW KEYS TO SELECT     ENTER TO PLAY     ESC TO RETURN";

        layout.setText(smallFont, instruction);

        smallFont.draw(
                batch,
                instruction,
                (width - layout.width) / 2f,
                22f
        );

        batch.end();
    }

    private void drawButton(
            Rectangle rectangle,
            String label,
            Color accent,
            boolean filled
    ) {

        float pulse = 0.5f +
                0.5f * MathUtils.sin(elapsedTime * 2.5f);

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(
                accent.r,
                accent.g,
                accent.b,
                filled ? 0.07f + pulse * 0.035f : 0.04f
        );

        shape.rect(
                rectangle.x - 5f,
                rectangle.y - 5f,
                rectangle.width + 10f,
                rectangle.height + 10f
        );

        shape.setColor(0.025f, 0.035f, 0.09f, 0.95f);

        shape.rect(
                rectangle.x,
                rectangle.y,
                rectangle.width,
                rectangle.height
        );

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(
                accent.r,
                accent.g,
                accent.b,
                filled ? 0.7f + pulse * 0.3f : 0.8f
        );

        shape.rect(
                rectangle.x,
                rectangle.y,
                rectangle.width,
                rectangle.height
        );

        shape.end();

        disableBlend();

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

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0f, 0f, 0f, alpha);

        shape.rect(
                0,
                0,
                VIRTUAL_WIDTH,
                VIRTUAL_HEIGHT
        );

        shape.end();

        disableBlend();
    }

    private void startLevel() {

        if (transitioning ||
                !ProgressionManager.isUnlocked(selectedLevel)) {
            return;
        }

        transitioning = true;
        transitionTimer = 0f;
    }

    private void goBack() {

        if (transitioning) return;

        game.setScreen(new MainMenuScreen(game));
    }

    @Override
    public void resize(int width, int height) {
        if (viewport != null) {
            viewport.update(width, height, true);
            viewport.apply();
            camera.update();
            shape.setProjectionMatrix(camera.combined);
            batch.setProjectionMatrix(camera.combined);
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

        if (shape != null) shape.dispose();
        if (batch != null) batch.dispose();

        if (titleFont != null) titleFont.dispose();
        if (font != null) font.dispose();
        if (smallFont != null) smallFont.dispose();
    }
}
