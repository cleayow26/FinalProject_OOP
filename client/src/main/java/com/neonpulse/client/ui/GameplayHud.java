
package com.neonpulse.client.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

public class GameplayHud {

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private BitmapFont titleFont;
    private GlyphLayout layout;

    private int score = 0;
    private int combo = 0;
    private int maxCombo = 0;

    private float progress = 0f;
    private float beatPhase = 0f;

    private String judgement = "";
    private Color judgementColor = Color.WHITE.cpy();

    private float judgementTimer = 0f;
    private final float judgementDuration = 0.65f;

    private boolean disposed = false;

    private final Color panel =
            new Color(0.035f, 0.045f, 0.12f, 0.96f);

    private final Color cyan =
            new Color(0.1f, 0.85f, 1f, 1f);

    private final Color purple =
            new Color(0.68f, 0.35f, 1f, 1f);

    private final Color green =
            new Color(0.2f, 1f, 0.65f, 1f);

    private final Color gold =
            new Color(1f, 0.78f, 0.2f, 1f);

    private final Color red =
            new Color(1f, 0.25f, 0.35f, 1f);

    private final Color muted =
            new Color(0.55f, 0.62f, 0.75f, 1f);

    public GameplayHud() {
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        font = new BitmapFont();
        titleFont = new BitmapFont();

        font.getData().setScale(1.1f);
        titleFont.getData().setScale(1.5f);

        layout = new GlyphLayout();
    }

    public void reset() {
        score = 0;
        combo = 0;
        maxCombo = 0;
        progress = 0f;
        beatPhase = 0f;
        judgement = "";
        judgementTimer = 0f;
    }

    public void setScore(int score) {
        this.score = Math.max(0, score);
    }

    public void addScore(int amount) {
        score = Math.max(0, score + amount);
    }

    public void setCombo(int combo) {
        this.combo = Math.max(0, combo);
        maxCombo = Math.max(maxCombo, this.combo);
    }

    public void resetCombo() {
        combo = 0;
    }

    public void setProgress(float progress) {
        this.progress = MathUtils.clamp(progress, 0f, 1f);
    }

    public void setBeatPhase(float phase) {
        beatPhase = MathUtils.clamp(phase, 0f, 1f);
    }

    public void showJudgement(String judgement) {
        this.judgement = judgement;
        judgementTimer = judgementDuration;

        switch (judgement.toUpperCase()) {
            case "PERFECT":
                judgementColor = gold.cpy();
                break;
            case "GREAT":
                judgementColor = green.cpy();
                break;
            case "GOOD":
                judgementColor = cyan.cpy();
                break;
            case "MISS":
                judgementColor = red.cpy();
                break;
            default:
                judgementColor = Color.WHITE.cpy();
                break;
        }
    }

    public void update(float delta) {
        if (judgementTimer > 0f) {
            judgementTimer = Math.max(0f, judgementTimer - delta);
        }
    }

    public int getScore() {
        return score;
    }

    public int getCombo() {
        return combo;
    }

    public int getMaxCombo() {
        return maxCombo;
    }

    public void render() {
        if (disposed) return;

        float width = Gdx.graphics.getWidth();
        float height = Gdx.graphics.getHeight();

        batch.getProjectionMatrix().setToOrtho2D(
                0, 0, width, height
        );

        shapes.setProjectionMatrix(batch.getProjectionMatrix());

        drawPanels(width, height);
        drawProgress(width);
        drawBeatVisualizer(width, height);
        drawText(width, height);
        drawJudgement(width, height);
    }

    private void drawPanels(float width, float height) {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Score panel
        shapes.setColor(panel);
        shapes.rect(20, height - 100, 205, 80);

        // Combo panel
        shapes.rect(width - 225, height - 100, 205, 80);

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        // Neon borders
        shapes.setColor(purple);
        shapes.rect(20, height - 100, 205, 80);

        shapes.setColor(cyan);
        shapes.rect(width - 225, height - 100, 205, 80);

        shapes.end();
    }

    private void drawProgress(float width) {

        float barWidth = width - 100;
        float x = 50;
        float y = 35;
        float barHeight = 9;

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(panel);
        shapes.rect(x, y, barWidth, barHeight);

        shapes.setColor(purple);
        shapes.rect(x, y, barWidth * progress, barHeight);

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(cyan);
        shapes.rect(x, y, barWidth, barHeight);

        shapes.end();
    }

    private void drawBeatVisualizer(float width, float height) {

        float centerX = width / 2f;
        float centerY = height - 135f;

        float pulse = 1f - beatPhase;
        float radius = 18f + pulse * 24f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(panel);
        shapes.circle(centerX, centerY, 32f);

        shapes.setColor(purple);
        shapes.circle(centerX, centerY, 7f);

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(cyan);
        shapes.circle(centerX, centerY, 32f);

        shapes.setColor(
                purple.r,
                purple.g,
                purple.b,
                0.4f + pulse * 0.6f
        );

        shapes.circle(centerX, centerY, radius);

        shapes.end();
    }

    private void drawText(float width, float height) {

        batch.begin();

        font.setColor(muted);
        font.draw(batch, "TOTAL SCORE", 38, height - 42);
        font.draw(batch, "CURRENT COMBO", width - 207, height - 42);

        titleFont.setColor(Color.WHITE);
        titleFont.draw(
                batch,
                String.format("%06d", score),
                38,
                height - 77
        );

        titleFont.setColor(cyan);
        titleFont.draw(
                batch,
                combo + "x",
                width - 207,
                height - 77
        );

        font.setColor(muted);
        font.draw(batch, "LEVEL PROGRESS", 50, 62);

        font.setColor(Color.WHITE);
        font.draw(
                batch,
                Math.round(progress * 100) + "%",
                width - 85,
                62
        );

        batch.end();
    }

    private void drawJudgement(float width, float height) {

        if (judgementTimer <= 0f || judgement.isEmpty()) {
            return;
        }

        float elapsed = judgementDuration - judgementTimer;
        float progress = elapsed / judgementDuration;

        float scale;

        if (progress < 0.2f) {
            scale = MathUtils.lerp(
                    0.7f,
                    1.4f,
                    progress / 0.2f
            );
        } else {
            scale = MathUtils.lerp(
                    1.4f,
                    1f,
                    MathUtils.clamp(
                            (progress - 0.2f) / 0.8f,
                            0f,
                            1f
                    )
            );
        }

        float alpha = 1f;

        if (progress > 0.55f) {
            alpha = 1f - (progress - 0.55f) / 0.45f;
        }

        alpha = MathUtils.clamp(alpha, 0f, 1f);

        float shakeX = 0f;

        if (judgement.equalsIgnoreCase("MISS")) {
            shakeX = MathUtils.sin(elapsed * 45f)
                    * 7f * (1f - progress);
        }

        float oldScaleX = titleFont.getData().scaleX;
        float oldScaleY = titleFont.getData().scaleY;

        batch.begin();

        titleFont.getData().setScale(scale);
        titleFont.setColor(
                judgementColor.r,
                judgementColor.g,
                judgementColor.b,
                alpha
        );

        layout.setText(titleFont, judgement);

        float x = (width - layout.width) / 2f + shakeX;
        float y = height / 2f;

        titleFont.draw(batch, judgement, x, y);

        titleFont.getData().setScale(oldScaleX, oldScaleY);

        batch.end();
    }

    public void dispose() {

        if (disposed) return;

        disposed = true;

        shapes.dispose();
        batch.dispose();
        font.dispose();
        titleFont.dispose();
    }
}
