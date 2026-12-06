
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
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.ui.Fonts;

public class MainMenuScreen extends ScreenAdapter {

    private final NeonPulseGame game;

    private ShapeRenderer shape;
    private SpriteBatch batch;

    private BitmapFont titleFont;
    private BitmapFont subtitleFont;
    private BitmapFont buttonFont;
    private GlyphLayout layout;

    private final Color background =
            new Color(0.012f, 0.018f, 0.055f, 1f);

    private final Color cyan =
            new Color(0.12f, 0.9f, 1f, 1f);

    private final Color purple =
            new Color(0.65f, 0.3f, 1f, 1f);

    private final Color pink =
            new Color(1f, 0.2f, 0.72f, 1f);

    private final Color emerald =
            new Color(0.12f, 1f, 0.65f, 1f);

    private final Color muted =
            new Color(0.55f, 0.65f, 0.8f, 1f);

    private final Rectangle startButton = new Rectangle();
    private final Rectangle leaderboardButton = new Rectangle();
    private final Rectangle settingsButton = new Rectangle();
    private final Rectangle signOutButton = new Rectangle();
    private final Rectangle exitButton = new Rectangle();

    private static final float TRANSITION_DURATION = 0.3f;

    private boolean transitioning = false;
    private boolean disposed = false;

    private float transitionTimer = 0f;
    private float elapsedTime = 0f;

    private Runnable transitionAction;

    public MainMenuScreen(NeonPulseGame game) {
        this.game = game;
        initialize();
    }

    public MainMenuScreen(Game game) {
        this((NeonPulseGame) game);
    }

    private void initialize() {

        shape = new ShapeRenderer();
        batch = new SpriteBatch();

        titleFont = Fonts.get(5f);

        subtitleFont = Fonts.get(1.15f);

        buttonFont = Fonts.get(1.35f);

        layout = new GlyphLayout();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (transitioning) return true;

                if (keycode == Input.Keys.NUM_1) {
                    startGame();
                    return true;
                }

                if (keycode == Input.Keys.NUM_2) {
                    openLeaderboard();
                    return true;
                }

                if (keycode == Input.Keys.NUM_3) {
                    openSettings();
                    return true;
                }

                if (keycode == Input.Keys.NUM_4) {
                    signOut();
                    return true;
                }

                if (keycode == Input.Keys.ESCAPE) {
                    exitGame();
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

                com.badlogic.gdx.math.Vector3 touch = ScreenViewport.unproject(screenX, screenY);
                float x = touch.x;
                float y = touch.y;

                if (startButton.contains(x, y)) {
                    startGame();
                    return true;
                }

                if (leaderboardButton.contains(x, y)) {
                    openLeaderboard();
                    return true;
                }

                if (settingsButton.contains(x, y)) {
                    openSettings();
                    return true;
                }

                if (signOutButton.contains(x, y)) {
                    signOut();
                    return true;
                }

                if (exitButton.contains(x, y)) {
                    exitGame();
                    return true;
                }

                return false;
            }
        });
    }

    @Override

    public void render(float delta) {


        float safeDelta = Math.min(delta, 0.05f);
        elapsedTime += safeDelta;

        Gdx.gl.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        Gdx.gl.glClearColor(
                background.r,
                background.g,
                background.b,
                background.a
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        ScreenViewport.apply(shape, batch);

        drawBackground();
        drawMoon();
        drawForest();
        drawAtmosphere();
        drawButterflies();
        drawFloatingSpores();
        drawMushrooms();
        drawGrass();
        drawTitle();
        drawMenuButtons();
        drawFooter();

        if (transitioning) {

            transitionTimer += safeDelta;

            float alpha = MathUtils.clamp(
                    transitionTimer / TRANSITION_DURATION,
                    0f,
                    1f
            );

            drawTransition(alpha);

            if (transitionTimer >= TRANSITION_DURATION) {

                Runnable action = transitionAction;
                transitionAction = null;

                if (action != null) {
                    action.run();
                }
            }
        }
    }

    private void drawBackground() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0.012f, 0.018f, 0.055f, 1f);
        shape.rect(0, 0, width, height);

        shape.setColor(0.025f, 0.035f, 0.12f, 0.55f);
        shape.rect(0, height * 0.35f, width, height * 0.65f);

        float pulse = 0.5f +
                0.5f * MathUtils.sin(elapsedTime * 0.5f);

        shape.setColor(
                0.35f,
                0.08f,
                0.65f,
                0.035f + pulse * 0.025f
        );

        shape.circle(
                width * 0.5f,
                height * 0.65f,
                height * 0.48f
        );

        shape.setColor(0.02f, 0.55f, 0.75f, 0.045f);

        shape.circle(
                width * 0.18f,
                height * 0.48f,
                height * 0.32f
        );

        shape.setColor(0.55f, 0.05f, 0.55f, 0.045f);

        shape.circle(
                width * 0.85f,
                height * 0.5f,
                height * 0.35f
        );

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(0.08f, 0.35f, 0.55f, 0.10f);

        for (int x = 0; x < width; x += 80) {
            shape.line(x, 0, x, height);
        }

        for (int y = 0; y < height; y += 80) {
            shape.line(0, y, width, y);
        }

        shape.end();

        disableBlend();
    }

    private void drawMoon() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        float moonX = width * 0.78f;
        float moonY = height * 0.76f;
        float moonRadius = height * 0.30f;

        float pulse = 0.5f +
                0.5f * MathUtils.sin(elapsedTime * 0.45f);

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        // Large atmospheric halo.
        shape.setColor(
                0.32f,
                0.28f,
                0.85f,
                0.025f + pulse * 0.015f
        );

        shape.circle(
                moonX,
                moonY,
                moonRadius * 1.8f
        );

        shape.setColor(0.42f, 0.45f, 1f, 0.045f);

        shape.circle(
                moonX,
                moonY,
                moonRadius * 1.35f
        );

        // Main faded moon.
        shape.setColor(0.58f, 0.62f, 0.88f, 0.16f);

        shape.circle(
                moonX,
                moonY,
                moonRadius
        );

        // Subtle surface craters.
        shape.setColor(0.35f, 0.39f, 0.68f, 0.10f);

        shape.circle(
                moonX - moonRadius * 0.28f,
                moonY + moonRadius * 0.28f,
                moonRadius * 0.16f
        );

        shape.circle(
                moonX + moonRadius * 0.30f,
                moonY + moonRadius * 0.05f,
                moonRadius * 0.11f
        );

        shape.circle(
                moonX - moonRadius * 0.05f,
                moonY - moonRadius * 0.35f,
                moonRadius * 0.09f
        );

        shape.circle(
                moonX + moonRadius * 0.38f,
                moonY - moonRadius * 0.32f,
                moonRadius * 0.07f
        );

        shape.end();

        // Very subtle moon outline.
        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(
                0.65f,
                0.72f,
                1f,
                0.12f + pulse * 0.04f
        );

        shape.circle(
                moonX,
                moonY,
                moonRadius
        );

        shape.end();

        disableBlend();
    }

    private void drawForest() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        // Distant forest silhouettes.
        for (int i = 0; i < 16; i++) {

            float x = i * width / 15f;
            float treeHeight = height * (0.18f + (i % 4) * 0.055f);

            shape.setColor(0.015f, 0.045f, 0.085f, 0.95f);

            shape.triangle(
                    x - 100,
                    0,
                    x,
                    treeHeight,
                    x + 100,
                    0
            );
        }

        shape.end();

        // Foreground trees.
        drawTree(0.04f, height * 0.95f, 0f, cyan);
        drawTree(0.13f, height * 0.72f, 1.2f, purple);
        drawTree(0.24f, height * 0.62f, 2.4f, cyan);

        drawTree(0.96f, height * 0.95f, 1.4f, purple);
        drawTree(0.87f, height * 0.72f, 0.5f, cyan);
        drawTree(0.76f, height * 0.62f, 2f, pink);

        disableBlend();
    }

    private void drawTree(
            float position,
            float treeHeight,
            float phase,
            Color accent
    ) {

        float width = ScreenViewport.WIDTH;
        float x = width * position;

        float sway = MathUtils.sin(
                elapsedTime * 0.65f + phase
        ) * 13f;

        // Trunk and branches.
        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(0.025f, 0.13f, 0.2f, 0.95f);

        shape.line(
                x,
                0,
                x + sway,
                treeHeight
        );

        for (int i = 1; i <= 5; i++) {

            float progress = i / 6f;
            float branchY = treeHeight * progress;

            float branchLength =
                    treeHeight * (0.18f + progress * 0.12f);

            float branchEndX = x + sway * progress;

            shape.line(
                    branchEndX,
                    branchY,
                    branchEndX - branchLength,
                    branchY + branchLength * 0.55f
            );

            shape.line(
                    branchEndX,
                    branchY,
                    branchEndX + branchLength,
                    branchY + branchLength * 0.55f
            );
        }

        shape.end();

        // Glowing foliage.
        shape.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < 5; i++) {

            float progress = i / 5f;

            float leafY =
                    treeHeight * (0.55f + progress * 0.09f);

            float leafX = x + sway * (leafY / treeHeight);

            float leafSize =
                    treeHeight * (0.11f - progress * 0.008f);

            float wave =
                    MathUtils.sin(elapsedTime * 0.8f + phase + i) * 9f;

            shape.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    0.035f
            );

            shape.circle(
                    leafX + wave,
                    leafY,
                    leafSize * 1.8f
            );

            shape.setColor(
                    accent.r,
                    accent.g,
                    accent.b,
                    0.09f
            );

            shape.circle(
                    leafX + wave,
                    leafY,
                    leafSize
            );

            shape.setColor(0.12f, 0.5f, 0.65f, 0.12f);

            shape.circle(
                    leafX + wave,
                    leafY,
                    leafSize * 0.55f
            );
        }

        shape.end();

        // Neon trunk outline.
        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(
                accent.r,
                accent.g,
                accent.b,
                0.35f
        );

        shape.line(
                x,
                0,
                x + sway,
                treeHeight
        );

        shape.end();
    }

    private void drawAtmosphere() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        // Moving fog layers.
        for (int i = 0; i < 7; i++) {

            float fogX =
                    (elapsedTime * (18f + i * 5f) + i * 230f)
                            % (width + 300f) - 150f;

            float fogY =
                    height * (0.17f + i * 0.055f);

            shape.setColor(
                    i % 2 == 0 ? 0.18f : 0.38f,
                    0.12f,
                    0.65f,
                    0.035f
            );

            shape.ellipse(
                    fogX,
                    fogY,
                    220f,
                    35f + i * 3f
            );
        }

        // Fireflies.
        for (int i = 0; i < 35; i++) {

            float x =
                    MathUtils.sin(elapsedTime * 0.45f + i * 2.1f)
                            * width * 0.42f + width * 0.5f;

            float y =
                    MathUtils.sin(elapsedTime * 0.8f + i * 1.7f)
                            * height * 0.28f + height * 0.42f;

            float twinkle =
                    0.25f + 0.75f *
                            (0.5f + 0.5f *
                                    MathUtils.sin(elapsedTime * 3f + i));

            float radius = 2f + twinkle * 2f;

            Color fireflyColor =
                    i % 3 == 0 ? pink :
                            (i % 3 == 1 ? cyan : purple);

            shape.setColor(
                    fireflyColor.r,
                    fireflyColor.g,
                    fireflyColor.b,
                    0.12f * twinkle
            );

            shape.circle(x, y, radius * 3f);

            shape.setColor(
                    fireflyColor.r,
                    fireflyColor.g,
                    fireflyColor.b,
                    0.8f * twinkle
            );

            shape.circle(x, y, radius);
        }

        shape.end();

        disableBlend();
    }

    private void drawButterflies() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < 5; i++) {

            float phase =
                    elapsedTime * (0.65f + i * 0.08f) + i * 2.4f;

            float x =
                    width * (0.2f + i * 0.14f)
                            + MathUtils.sin(phase) * 45f;

            float y =
                    height * (0.3f + (i % 3) * 0.13f)
                            + MathUtils.cos(phase * 1.3f) * 28f;

            float wing =
                    4f + Math.abs(
                            MathUtils.sin(elapsedTime * 8f + i)
                    ) * 5f;

            Color butterflyColor =
                    i % 3 == 0 ? cyan :
                            i % 3 == 1 ? pink : purple;

            shape.setColor(
                    butterflyColor.r,
                    butterflyColor.g,
                    butterflyColor.b,
                    0.12f
            );

            shape.circle(x - wing, y, wing * 1.8f);
            shape.circle(x + wing, y, wing * 1.8f);

            shape.setColor(
                    butterflyColor.r,
                    butterflyColor.g,
                    butterflyColor.b,
                    0.8f
            );

            shape.circle(x - wing, y, wing);
            shape.circle(x + wing, y, wing);

            shape.setColor(0.85f, 0.95f, 1f, 0.85f);

            shape.rect(
                    x - 1f,
                    y - 5f,
                    2f,
                    10f
            );
        }

        shape.end();

        disableBlend();
    }

    private void drawFloatingSpores() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < 65; i++) {

            float x =
                    (i * 97f +
                            MathUtils.sin(elapsedTime * 0.4f + i) * 22f)
                            % width;

            float y =
                    (i * 53f +
                            elapsedTime * (9f + i % 5 * 4f))
                            % height;

            float pulse =
                    0.3f + 0.7f *
                            (0.5f + 0.5f *
                                    MathUtils.sin(elapsedTime * 2f + i));

            float radius = 1f + (i % 3) * 0.7f;

            Color particleColor =
                    i % 3 == 0 ? cyan :
                            i % 3 == 1 ? purple : pink;

            shape.setColor(
                    particleColor.r,
                    particleColor.g,
                    particleColor.b,
                    0.12f * pulse
            );

            shape.circle(x, y, radius * 3f);

            shape.setColor(
                    particleColor.r,
                    particleColor.g,
                    particleColor.b,
                    0.65f * pulse
            );

            shape.circle(x, y, radius);
        }

        shape.end();

        disableBlend();
    }

    private void drawMushrooms() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        for (int i = 0; i < 9; i++) {

            float x = width * (0.035f + i * 0.115f);

            float y =
                    height * (0.035f + (i % 3) * 0.025f);

            float pulse =
                    0.55f + 0.45f *
                            MathUtils.sin(elapsedTime * 2f + i * 1.7f);

            float mushroomSize = 5f + (i % 3) * 2f;

            Color mushroomColor =
                    i % 3 == 0 ? cyan :
                            i % 3 == 1 ? pink : emerald;

            // Mushroom glow.
            shape.setColor(
                    mushroomColor.r,
                    mushroomColor.g,
                    mushroomColor.b,
                    0.08f * pulse
            );

            shape.circle(
                    x,
                    y + 5f,
                    mushroomSize * 4f
            );

            // Stem.
            shape.setColor(0.45f, 0.55f, 0.7f, 0.75f);

            shape.rect(
                    x - 1.5f,
                    y,
                    3f,
                    mushroomSize
            );

            // Cap.
            shape.setColor(
                    mushroomColor.r,
                    mushroomColor.g,
                    mushroomColor.b,
                    0.85f * pulse
            );

            shape.ellipse(
                    x - mushroomSize,
                    y + mushroomSize * 0.55f,
                    mushroomSize * 2f,
                    mushroomSize
            );
        }

        shape.end();

        disableBlend();
    }

    private void drawGrass() {

        float width = ScreenViewport.WIDTH;

        shape.begin(ShapeRenderer.ShapeType.Line);

        for (int i = 0; i < 100; i++) {

            float x = i * width / 100f;
            float grassHeight = 8f + (i % 5) * 4f;

            float sway =
                    MathUtils.sin(elapsedTime * 2f + i * 0.45f) * 5f;

            Color grassColor =
                    i % 3 == 0 ? cyan :
                            i % 3 == 1 ? emerald : purple;

            shape.setColor(
                    grassColor.r,
                    grassColor.g,
                    grassColor.b,
                    0.35f
            );

            shape.line(
                    x,
                    0,
                    x + sway,
                    grassHeight
            );
        }

        shape.end();
    }

    private void drawTitle() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        float pulse =
                0.7f + 0.3f *
                        MathUtils.sin(elapsedTime * 2f);

        batch.begin();

        layout.setText(titleFont, "NEON PULSE");

        float titleX = (width - layout.width) / 2f;
        float titleY = height * 0.83f;

        titleFont.setColor(
                purple.r,
                purple.g,
                purple.b,
                0.3f * pulse
        );

        titleFont.draw(
                batch,
                "NEON PULSE",
                titleX - 2f,
                titleY + 2f
        );

        titleFont.setColor(0.85f, 0.95f, 1f, 1f);

        titleFont.draw(
                batch,
                "NEON PULSE",
                titleX,
                titleY
        );

        String subtitle =
                "FEEL THE BEAT. OWN THE RHYTHM.";

        layout.setText(subtitleFont, subtitle);

        subtitleFont.setColor(cyan);

        subtitleFont.draw(
                batch,
                subtitle,
                (width - layout.width) / 2f,
                height * 0.75f
        );

        batch.end();

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(
                purple.r,
                purple.g,
                purple.b,
                0.15f
        );

        shape.rect(
                width * 0.28f,
                height * 0.705f,
                width * 0.44f,
                3f
        );

        shape.setColor(
                cyan.r,
                cyan.g,
                cyan.b,
                0.9f
        );

        shape.rect(
                width * 0.38f,
                height * 0.705f,
                width * 0.24f,
                2f
        );

        shape.end();

        disableBlend();
    }

    private void drawMenuButtons() {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        float buttonWidth = 300f;
        float buttonHeight = 52f;
        float gap = 16f;

        float x = (width - buttonWidth) / 2f;
        float firstY = height * 0.57f;

        startButton.set(
                x,
                firstY,
                buttonWidth,
                buttonHeight
        );

        leaderboardButton.set(
                x,
                firstY - buttonHeight - gap,
                buttonWidth,
                buttonHeight
        );

        settingsButton.set(
                x,
                firstY - (buttonHeight + gap) * 2,
                buttonWidth,
                buttonHeight
        );

        signOutButton.set(
                x,
                firstY - (buttonHeight + gap) * 3,
                buttonWidth,
                buttonHeight
        );

        exitButton.set(
                x,
                firstY - (buttonHeight + gap) * 4,
                buttonWidth,
                buttonHeight
        );

        drawButton(startButton, "START GAME", cyan);
        drawButton(leaderboardButton, "LEADERBOARD", purple);
        drawButton(settingsButton, "SETTINGS", cyan);
        drawButton(
                signOutButton,
                "SIGN OUT",
                game.isBackendConnected() ? cyan : muted
        );
        drawButton(exitButton, "EXIT", pink);
    }

    private void drawButton(
            Rectangle button,
            String label,
            Color accent
    ) {

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(
                accent.r,
                accent.g,
                accent.b,
                0.07f
        );

        shape.rect(
                button.x - 5f,
                button.y - 5f,
                button.width + 10f,
                button.height + 10f
        );

        shape.setColor(0.025f, 0.035f, 0.09f, 0.92f);

        shape.rect(
                button.x,
                button.y,
                button.width,
                button.height
        );

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(
                accent.r,
                accent.g,
                accent.b,
                0.85f
        );

        shape.rect(
                button.x,
                button.y,
                button.width,
                button.height
        );

        shape.end();

        batch.begin();

        buttonFont.setColor(0.9f, 0.95f, 1f, 1f);

        layout.setText(buttonFont, label);

        buttonFont.draw(
                batch,
                label,
                button.x + (button.width - layout.width) / 2f,
                button.y + (button.height + layout.height) / 2f
        );

        batch.end();

        disableBlend();
    }

    private void drawFooter() {

        float width = ScreenViewport.WIDTH;

        batch.begin();

        subtitleFont.setColor(muted);

        String footer =
                "1 START GAME     2 LEADERBOARD     3 SETTINGS     4 SIGN OUT     ESC EXIT";

        layout.setText(subtitleFont, footer);

        subtitleFont.draw(
                batch,
                footer,
                (width - layout.width) / 2f,
                25f
        );

        batch.end();
    }

    private void drawTransition(float alpha) {

        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        enableBlend();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0f, 0f, 0f, alpha);

        shape.rect(
                0,
                0,
                width,
                height
        );

        shape.end();

        disableBlend();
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

    private void startTransition(Runnable action) {

        if (transitioning) return;

        transitioning = true;
        transitionTimer = 0f;
        transitionAction = action;
    }

    private void startGame() {
        startTransition(
                () -> game.setScreen(new LevelSelectScreen(game))
        );
    }

    private void openLeaderboard() {
        startTransition(
                () -> game.setScreen(new LeaderboardScreen(game))
        );
    }

    private void openSettings() {
        startTransition(
                () -> game.setScreen(new SettingsScreen(game))
        );
    }

    private void signOut() {
        if (!game.isBackendConnected()) {
            return;
        }
        startTransition(game::signOut);
    }

    private void exitGame() {
        Gdx.app.exit();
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
    }
}
