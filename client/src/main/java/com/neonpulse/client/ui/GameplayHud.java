package com.neonpulse.client.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * NEON PULSE gameplay HUD.
 * Uses the same 1280 x 720 virtual coordinate system as GameplayScreen.
 */
public class GameplayHud {

    private static final float WIDTH = 1280f;
    private static final float HEIGHT = 720f;

    private final ShapeRenderer shapes;
    private final SpriteBatch batch;
    private final BitmapFont font;
    private final BitmapFont valueFont;
    private final BitmapFont judgementFont;
    private final GlyphLayout layout;

    private final OrthographicCamera camera;
    private final FitViewport viewport;

    private int score;
    private int combo;
    private int maxCombo;
    private int bpm = 120;

    private float progress;
    private float beatPhase;
    private float judgementTimer;
    private float scorePulse;

    private String judgement = "";
    private Color judgementColor = Color.WHITE.cpy();

    private boolean disposed;

    private final Color panel = new Color(0.018f, 0.025f, 0.075f, 0.92f);
    private final Color panelHighlight = new Color(0.07f, 0.09f, 0.18f, 0.96f);
    private final Color cyan = new Color(0.10f, 0.88f, 1f, 1f);
    private final Color purple = new Color(0.66f, 0.32f, 1f, 1f);
    private final Color pink = new Color(1f, 0.22f, 0.70f, 1f);
    private final Color green = new Color(0.22f, 1f, 0.65f, 1f);
    private final Color gold = new Color(1f, 0.78f, 0.22f, 1f);
    private final Color red = new Color(1f, 0.24f, 0.34f, 1f);
    private final Color muted = new Color(0.56f, 0.66f, 0.80f, 1f);

    public GameplayHud() {
        this(null, null);
    }

    public GameplayHud(FitViewport viewport, OrthographicCamera camera) {
        this.viewport = viewport;
        this.camera = camera;

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        valueFont = new BitmapFont();
        judgementFont = new BitmapFont();
        layout = new GlyphLayout();

        font.getData().setScale(1.05f);
        valueFont.getData().setScale(1.65f);
        judgementFont.getData().setScale(2.0f);
    }

    public void setScore(int score) {
        this.score = Math.max(0, score);
    }

    public void addScore(int amount) {
        score = Math.max(0, score + amount);
        scorePulse = 0.18f;
    }

    public void setCombo(int combo) {
        this.combo = Math.max(0, combo);
        maxCombo = Math.max(maxCombo, this.combo);
    }

    public void resetCombo() {
        combo = 0;
    }

    public void setBpm(int bpm) {
        this.bpm = Math.max(1, bpm);
    }

    public void setProgress(float progress) {
        this.progress = MathUtils.clamp(progress, 0f, 1f);
    }

    public void setBeatPhase(float phase) {
        beatPhase = MathUtils.clamp(phase, 0f, 1f);
    }

    public void showJudgement(String judgement) {
        this.judgement = judgement == null ? "" : judgement;
        judgementTimer = 0.68f;

        switch (this.judgement.toUpperCase()) {
            case "PERFECT": judgementColor = gold.cpy(); break;
            case "GREAT": judgementColor = green.cpy(); break;
            case "GOOD": judgementColor = cyan.cpy(); break;
            case "MISS": judgementColor = red.cpy(); break;
            default: judgementColor = Color.WHITE.cpy(); break;
        }
    }

    public void update(float delta) {
        float safeDelta = Math.min(delta, 0.05f);
        judgementTimer = Math.max(0f, judgementTimer - safeDelta);
        scorePulse = Math.max(0f, scorePulse - safeDelta);
    }

    public int getScore() { return score; }
    public int getCombo() { return combo; }
    public int getMaxCombo() { return maxCombo; }

    public void render() {
        if (disposed) return;

        if (camera != null) {
            batch.setProjectionMatrix(camera.combined);
            shapes.setProjectionMatrix(camera.combined);
        } else {
            batch.getProjectionMatrix().setToOrtho2D(0f, 0f, WIDTH, HEIGHT);
            shapes.setProjectionMatrix(batch.getProjectionMatrix());
        }

        drawTopPanels();
        drawBeatCore();
        drawProgressBar();
        drawLabels();
        drawJudgement();
    }

    private void drawTopPanels() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(panel);
        shapes.rect(24, HEIGHT - 108, 250, 84);
        shapes.rect(WIDTH - 274, HEIGHT - 108, 250, 84);
        shapes.setColor(panelHighlight);
        shapes.rect(24, HEIGHT - 108, 250, 4);
        shapes.rect(WIDTH - 274, HEIGHT - 108, 250, 4);
        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(purple);
        shapes.rect(24, HEIGHT - 108, 250, 84);
        shapes.setColor(cyan);
        shapes.rect(WIDTH - 274, HEIGHT - 108, 250, 84);
        shapes.end();
    }

    private void drawBeatCore() {
        float centerX = WIDTH * 0.5f;
        float centerY = HEIGHT - 145f;
        float pulse = 1f - beatPhase;
        float radius = 24f + pulse * 17f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(panel);
        shapes.circle(centerX, centerY, 39f);
        shapes.setColor(0.28f, 0.10f, 0.48f, 0.25f);
        shapes.circle(centerX, centerY, radius + 8f);
        shapes.setColor(purple);
        shapes.circle(centerX, centerY, 6f);
        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(cyan);
        shapes.circle(centerX, centerY, 39f);
        shapes.setColor(purple.r, purple.g, purple.b, 0.45f + pulse * 0.45f);
        shapes.circle(centerX, centerY, radius);
        shapes.end();

        batch.begin();
        font.setColor(muted);
        String bpmText = bpm + " BPM";
        layout.setText(font, bpmText);
        font.draw(batch, bpmText, centerX - layout.width / 2f, centerY - 52f);
        batch.end();
    }

    private void drawProgressBar() {
        float x = 48f;
        float y = 34f;
        float width = WIDTH - 96f;
        float height = 10f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(panelHighlight);
        shapes.rect(x, y, width, height);
        shapes.setColor(purple);
        shapes.rect(x, y, width * progress, height);
        shapes.setColor(cyan);
        shapes.circle(x + width * progress, y + height / 2f, 5f);
        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(cyan);
        shapes.rect(x, y, width, height);
        shapes.end();
    }

    private void drawLabels() {
        batch.begin();

        font.setColor(muted);
        font.draw(batch, "TOTAL SCORE", 43f, HEIGHT - 45f);
        font.draw(batch, "CURRENT COMBO", WIDTH - 253f, HEIGHT - 45f);

        float scoreScale = 1.65f + scorePulse * 0.45f;
        valueFont.getData().setScale(scoreScale);
        valueFont.setColor(Color.WHITE);
        valueFont.draw(batch, String.format(java.util.Locale.US, "%07d", score), 43f, HEIGHT - 83f);
        valueFont.getData().setScale(1.65f);

        valueFont.setColor(combo >= 10 ? gold : cyan);
        valueFont.draw(batch, combo + "x", WIDTH - 253f, HEIGHT - 83f);

        font.setColor(muted);
        font.draw(batch, "BEST " + maxCombo, WIDTH - 253f, HEIGHT - 96f);
        font.draw(batch, "LEVEL PROGRESS", 48f, 65f);

        String percent = Math.round(progress * 100f) + "%";
        layout.setText(font, percent);
        font.setColor(Color.WHITE);
        font.draw(batch, percent, WIDTH - 48f - layout.width, 65f);

        batch.end();
    }

    private void drawJudgement() {
        if (judgementTimer <= 0f || judgement.isEmpty()) return;

        float elapsed = 0.68f - judgementTimer;
        float t = elapsed / 0.68f;
        float scale = t < 0.2f
                ? MathUtils.lerp(0.72f, 1.35f, t / 0.2f)
                : MathUtils.lerp(1.35f, 1f, MathUtils.clamp((t - 0.2f) / 0.8f, 0f, 1f));
        float alpha = t > 0.55f ? 1f - (t - 0.55f) / 0.45f : 1f;
        float shake = judgement.equalsIgnoreCase("MISS")
                ? MathUtils.sin(elapsed * 48f) * 6f * (1f - t) : 0f;

        batch.begin();
        judgementFont.getData().setScale(scale);
        judgementFont.setColor(judgementColor.r, judgementColor.g, judgementColor.b,
                MathUtils.clamp(alpha, 0f, 1f));
        layout.setText(judgementFont, judgement);
        judgementFont.draw(batch, judgement,
                (WIDTH - layout.width) / 2f + shake,
                HEIGHT * 0.53f);
        judgementFont.getData().setScale(2f);
        batch.end();
    }

    public void reset() {
        score = 0;
        combo = 0;
        maxCombo = 0;
        progress = 0f;
        beatPhase = 0f;
        judgement = "";
        judgementTimer = 0f;
        scorePulse = 0f;
        judgementColor = Color.WHITE.cpy();
    }

    public void dispose() {
        if (disposed) return;
        disposed = true;
        shapes.dispose();
        batch.dispose();
        font.dispose();
        valueFont.dispose();
        judgementFont.dispose();
    }
}
