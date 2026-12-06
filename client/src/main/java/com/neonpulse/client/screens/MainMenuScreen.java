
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
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.ui.GameViewport;

public class MainMenuScreen extends ScreenAdapter {

    private final NeonPulseGame game;

    private ShapeRenderer shape;
    private SpriteBatch batch;

    private BitmapFont titleFont;
    private BitmapFont subtitleFont;
    private BitmapFont buttonFont;

    private GlyphLayout layout;

    private final Color background =
            new Color(0.025f, 0.035f, 0.09f, 1f);

    private final Color cyan =
            new Color(0.1f, 0.9f, 1f, 1f);

    private final Color purple =
            new Color(0.65f, 0.35f, 1f, 1f);

    private final Color muted =
            new Color(0.55f, 0.62f, 0.75f, 1f);

    private final Rectangle startButton = new Rectangle();
    private final Rectangle leaderboardButton = new Rectangle();
    private final Rectangle settingsButton = new Rectangle();
    private final Rectangle signOutButton = new Rectangle();
    private final Rectangle exitButton = new Rectangle();

    private static final float TRANSITION_DURATION = 0.3f;

    private boolean transitioning = false;
    private boolean disposed = false;

    private float transitionTimer = 0f;
    private float time = 0f;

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

        titleFont = new BitmapFont();
        titleFont.getData().setScale(5f);

        subtitleFont = new BitmapFont();
        subtitleFont.getData().setScale(1.15f);

        buttonFont = new BitmapFont();
        buttonFont.getData().setScale(1.35f);

        layout = new GlyphLayout();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (transitioning) {
                    return true;
                }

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
                    if (game.isBackendConnected()) {
                        startTransition(game::signOut);
                    }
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

                if (transitioning) {
                    return true;
                }

                Vector2 point = GameViewport.unproject(screenX, screenY);
                float x = point.x;
                float y = point.y;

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
                    if (game.isBackendConnected()) {
                        startTransition(game::signOut);
                    }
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
    public void resize(int width, int height) {
        GameViewport.update(width, height);
        GameViewport.apply();
        shape.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());
        titleFont.getData().setScale(5f);
        subtitleFont.getData().setScale(1.15f);
        buttonFont.getData().setScale(1.35f);
    }

    @Override
    public void render(float delta) {

        GameViewport.apply();
        shape.setProjectionMatrix(GameViewport.projection());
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
        drawTitle();
        drawMenuButtons();
        drawFooter();

        if (transitioning) {

            transitionTimer += Math.min(delta, 0.05f);

            float alpha = MathUtils.clamp(
                    transitionTimer / TRANSITION_DURATION,
                    0f,
                    1f
            );

            drawTransition(alpha);

            // Ganti screen setelah seluruh proses rendering selesai.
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

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(0.08f, 0.2f, 0.32f, 0.4f);

        // Grid sederhana.
        for (int x = 0; x < width; x += 64) {
            shape.line(x, 0, x, height);
        }

        for (int y = 0; y < height; y += 64) {
            shape.line(0, y, width, y);
        }

        float pulse = 0.5f + 0.5f * (float) Math.sin(time * 2f);

        shape.setColor(
                cyan.r,
                cyan.g,
                cyan.b,
                0.4f + pulse * 0.6f
        );

        shape.rectLine(0, LevelData.GROUND_Y, width, LevelData.GROUND_Y, 3);

        shape.end();
    }

    private void drawTitle() {

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        batch.begin();

        titleFont.setColor(Color.WHITE);

        layout.setText(titleFont, "NEON PULSE");

        titleFont.draw(
                batch,
                "NEON PULSE",
                (width - layout.width) / 2f,
                height * 0.83f
        );

        subtitleFont.setColor(cyan);

        String subtitle = "FEEL THE BEAT. OWN THE RHYTHM.";

        layout.setText(subtitleFont, subtitle);

        subtitleFont.draw(
                batch,
                subtitle,
                (width - layout.width) / 2f,
                height * 0.75f
        );

        String tagline = "JUMP. DODGE. SYNC.";

        layout.setText(subtitleFont, tagline);

        subtitleFont.setColor(cyan);

        subtitleFont.draw(
                batch,
                tagline,
                (width - layout.width) / 2f,
                height * 0.675f
        );

        batch.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(purple);

        shape.rect(
                width * 0.28f,
                height * 0.705f,
                width * 0.44f,
                2
        );

        shape.end();
    }

    private void drawMenuButtons() {

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        float buttonWidth = Math.min(300, width - 24);
        float buttonHeight = Math.min(52, height * 0.09f);
        float gap = Math.min(16, height * 0.018f);

        float x = (width - buttonWidth) / 2f;
        float firstY = height * 0.55f;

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

        exitButton.set(x, firstY - (buttonHeight + gap) * 4, buttonWidth, buttonHeight);

        drawButton(startButton, "START GAME", cyan);
        drawButton(leaderboardButton, "LEADERBOARD", purple);
        drawButton(settingsButton, "SETTINGS", cyan);
        drawButton(signOutButton, "SIGN OUT", cyan, !game.isBackendConnected());
        drawButton(exitButton, "EXIT", purple);
    }

    private void drawButton(
            Rectangle button,
            String label,
            Color accent
    ) {
        drawButton(button, label, accent, false);
    }

    private void drawButton(
            Rectangle button,
            String label,
            Color accent,
            boolean disabled
    ) {

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0.055f, 0.075f, 0.15f, 1f);

        shape.rect(
                button.x,
                button.y,
                button.width,
                button.height
        );

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(disabled ? muted : accent);

        shape.rect(
                button.x,
                button.y,
                button.width,
                button.height
        );

        shape.end();

        batch.begin();

        buttonFont.setColor(disabled ? muted : Color.WHITE);

        layout.setText(buttonFont, label);

        buttonFont.draw(
                batch,
                label,
                button.x + (button.width - layout.width) / 2f,
                button.y + (button.height + layout.height) / 2f
        );

        batch.end();
    }

    private void drawFooter() {

        float width = GameViewport.WIDTH;

        batch.begin();

        subtitleFont.setColor(muted);

        String footer =
                "1 PLAY  /  2 SCORES  /  3 SETTINGS  /  4 SIGN OUT  /  ESC EXIT";

        layout.setText(subtitleFont, footer);

        subtitleFont.draw(
                batch,
                footer,
                (width - layout.width) / 2f,
                25
        );

        batch.end();
    }

    private void drawTransition(float alpha) {

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        Gdx.gl.glEnable(GL20.GL_BLEND);

        Gdx.gl.glBlendFunc(
                GL20.GL_SRC_ALPHA,
                GL20.GL_ONE_MINUS_SRC_ALPHA
        );

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0f, 0f, 0f, alpha);

        shape.rect(0, 0, width, height);

        shape.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void startTransition(Runnable action) {

        if (transitioning) {
            return;
        }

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
        startTransition(game::showLeaderboard);
    }

    private void openSettings() {
        startTransition(
                () -> game.setScreen(new SettingsScreen(game))
        );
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

        if (disposed) {
            return;
        }

        disposed = true;

        if (shape != null) shape.dispose();
        if (batch != null) batch.dispose();

        if (titleFont != null) titleFont.dispose();
        if (subtitleFont != null) subtitleFont.dispose();
        if (buttonFont != null) buttonFont.dispose();
    }
}
