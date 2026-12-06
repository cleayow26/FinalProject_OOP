package com.neonpulse.client.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.client.gameplay.GameplaySnapshot;
import com.neonpulse.client.rhythm.Judgement;
import com.neonpulse.client.rhythm.JudgementResult;
import com.neonpulse.client.rhythm.JudgementStrategy;

import java.util.Locale;


public class GameplayHud {

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private BitmapFont titleFont;
    private BitmapFont smallFont;
    private GlyphLayout layout;

    private int score = 0;
    private int combo = 0;

    private float progress = 0f;
    private float beatPhase = 0f;
    private boolean beatGuide = true;
    private int beatsPerBar = 4;

    private String stageName = "";
    private int bar = 1;
    private int beatInBar = 1;
    private float bpm = 120f;
    private String strategyName = "";
    private float offsetMs = 0f;
    private float accuracy = 100f;

    private JudgementStrategy strategy;
    private float secondsPerBeat = 0.5f;
    private JudgementResult hitResult;
    private float hitAlpha = 0f;

    private final Rectangle pauseButton = new Rectangle();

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

        font = Fonts.get(1.1f);
        titleFont = Fonts.get(1.5f);
        smallFont = Fonts.get(0.8f);

        layout = new GlyphLayout();
    }

    public Rectangle getPauseButtonBounds() {
        return pauseButton;
    }

    public void updateLayout() {

        pauseButton.set(
                GameViewport.WIDTH - 76f,
                GameViewport.HEIGHT - 90f,
                46f,
                36f
        );
    }

    public void render(GameplaySnapshot snapshot) {
        if (disposed) {
            return;
        }

        apply(snapshot);

        float width = GameViewport.WIDTH;
        float height = GameViewport.HEIGHT;

        batch.setProjectionMatrix(GameViewport.projection());
        shapes.setProjectionMatrix(GameViewport.projection());

        updateLayout();

        drawPanels(width, height);
        drawProgress(width);
        drawTimingBar(width);
        drawText(width, height);
        drawPauseButton();
        drawJudgement(width, height);
    }

    private void apply(GameplaySnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        score = snapshot.score();
        combo = snapshot.combo();
        progress = MathUtils.clamp(snapshot.progress(), 0f, 1f);
        beatPhase = MathUtils.clamp(snapshot.beatPhase(), 0f, 1f);
        beatGuide = snapshot.beatGuide();
        beatsPerBar = Math.max(1, snapshot.beatsPerBar());
        stageName = snapshot.stageName() == null ? "" : snapshot.stageName();
        bar = Math.max(1, snapshot.bar());
        beatInBar = Math.max(1, snapshot.beatInBar());
        bpm = snapshot.bpm() > 0f ? snapshot.bpm() : 120f;
        strategyName = snapshot.strategyName() == null ? "" : snapshot.strategyName();
        offsetMs = snapshot.offsetMs();
        accuracy = MathUtils.clamp(snapshot.accuracy(), 0f, 100f);
        strategy = snapshot.strategy();
        secondsPerBeat = Math.max(0.05f, snapshot.secondsPerBeat());
        hitResult = snapshot.hitResult();
        hitAlpha = MathUtils.clamp(snapshot.hitAlpha(), 0f, 1f);
    }

    private void drawPanels(float width, float height) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(panel);
        shapes.rect(20, height - 100, 205, 80);
        shapes.rect(width - 225, height - 100, 205, 80);

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(purple);
        shapes.rect(20, height - 100, 205, 80);

        shapes.setColor(cyan);
        shapes.rect(width - 225, height - 100, 205, 80);

        shapes.end();
    }

    private void drawProgress(float width) {
        float barWidth = width - 60f;
        float x = 30f;
        float y = 22f;
        float barHeight = 6f;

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

    private void drawTimingBar(float width) {
        if (strategy == null) {
            return;
        }

        float barWidth = Math.min(520f, width - 80f);
        float barHeight = 18f;
        float barX = (width - barWidth) / 2f;
        float barY = 64f;
        float centerX = barX + barWidth / 2f;
        float halfBar = barWidth / 2f;

        float maxBarMs = Math.max(
                strategy.getMissWindowMs(),
                secondsPerBeat * 500f
        );

        float pulse = MathUtils.clamp(1f - beatPhase, 0f, 1f);
        pulse = pulse * pulse * pulse;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.06f, 0.04f, 0.14f, 0.9f);
        shapes.rect(barX, barY, barWidth, barHeight);

        float goodHalfPx = (strategy.getGoodWindowMs() / maxBarMs) * halfBar;
        shapes.setColor(0.3f, 0.85f, 0.35f, 0.20f);
        shapes.rect(centerX - goodHalfPx, barY, goodHalfPx * 2f, barHeight);

        float perfectHalfPx = (strategy.getPerfectWindowMs() / maxBarMs) * halfBar;
        shapes.setColor(0f, 0.9f, 1f, 0.30f + (beatGuide ? pulse * 0.20f : 0f));
        shapes.rect(centerX - perfectHalfPx, barY, perfectHalfPx * 2f, barHeight);

        if (beatGuide) {
            drawBeatTicks(centerX, halfBar, barY, barHeight);
            drawBeatPips(centerX, barY + barHeight + 14f, pulse);
        }

        float receptorW = beatGuide ? 4f + pulse * 6f : 4f;
        shapes.setColor(1f, 0.95f, 0.4f, 0.95f);
        shapes.rect(centerX - receptorW / 2f, barY - 6f, receptorW, barHeight + 12f);

        if (hitResult != null && hitAlpha > 0f) {
            float clampedMs = MathUtils.clamp(
                    hitResult.signedOffsetMs(),
                    -maxBarMs,
                    maxBarMs
            );
            float hitX = centerX + (clampedMs / maxBarMs) * halfBar;
            Color color = colourFor(hitResult);

            shapes.setColor(color.r, color.g, color.b, hitAlpha);
            shapes.rect(hitX - 3f, barY - 8f, 6f, barHeight + 16f);
        }

        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawBeatTicks(
            float centerX,
            float halfBar,
            float barY,
            float barHeight
    ) {
        for (int i = 0; i < 2; i++) {
            float beatsRemaining = (1f - beatPhase) + i;
            float norm = beatsRemaining / 2f;
            float offset = norm * halfBar;
            float alpha = 1f - norm * 0.65f;
            float tickW = 4f + (1f - norm) * 3f;

            shapes.setColor(0f, 0.9f, 1f, alpha);
            shapes.rect(centerX - offset - tickW / 2f, barY - 4f, tickW, barHeight + 8f);
            shapes.rect(centerX + offset - tickW / 2f, barY - 4f, tickW, barHeight + 8f);
        }
    }

    private void drawBeatPips(float centerX, float y, float pulse) {
        float gap = 16f;
        float startX = centerX - (beatsPerBar - 1) * gap / 2f;
        int currentIndex = Math.floorMod(beatInBar - 1, beatsPerBar);

        for (int i = 0; i < beatsPerBar; i++) {
            if (i == currentIndex) {
                shapes.setColor(gold.r, gold.g, gold.b, 0.95f);
                shapes.circle(startX + i * gap, y, 4f + pulse * 3f, 12);
            } else {
                shapes.setColor(muted.r, muted.g, muted.b, 0.5f);
                shapes.circle(startX + i * gap, y, 3f, 12);
            }
        }
    }

    private void drawText(float width, float height) {
        batch.begin();

        font = Fonts.get(1.1f);
        font.setColor(muted);
        font.draw(batch, "TOTAL SCORE", 38, height - 42);
        font.draw(batch, "CURRENT COMBO", width - 207, height - 42);

        titleFont.setColor(Color.WHITE);
        titleFont.draw(
                batch,
                String.format(Locale.US, "%06d", score),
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

        font = Fonts.get(1.2f);
        font.setColor(Color.WHITE);
        String title = "NEON PULSE - " + stageName;
        layout.setText(font, title);
        font.draw(batch, title, (width - layout.width) / 2f, height - 50f);

        font = Fonts.get(0.9f);
        font.setColor(cyan);
        String stats = String.format(
                Locale.US,
                "BAR %d.%d | ACC %.1f%% | MODE %s | BPM %.0f | OFFSET %+.0fms",
                bar,
                beatInBar,
                accuracy,
                strategyName,
                bpm,
                offsetMs
        );
        layout.setText(font, stats);
        font.draw(batch, stats, (width - layout.width) / 2f, height - 122f);

        smallFont = Fonts.get(0.8f);
        smallFont.setColor(muted);
        String hint = "SPACE: JUMP ON BEAT | ESC: PAUSE | R: RESTART"
                + " | L: STAGE SELECT | M: MENU | 1/2: MODE | [/]: OFFSET";
        layout.setText(smallFont, hint);
        smallFont.draw(batch, hint, (width - layout.width) / 2f, height - 144f);

        font = Fonts.get(0.85f);
        font.setColor(muted);
        font.draw(batch, "LEVEL PROGRESS", 30, 50);

        font.setColor(Color.WHITE);
        String percentage = Math.round(progress * 100f) + "%";
        layout.setText(font, percentage);
        font.draw(batch, percentage, width - 30f - layout.width, 50);

        smallFont = Fonts.get(0.75f);
        smallFont.setColor(muted);
        String timingLabel = "BEAT TIMING";
        layout.setText(smallFont, timingLabel);
        smallFont.draw(
                batch,
                timingLabel,
                (width - layout.width) / 2f,
                116f
        );

        batch.end();
    }

    private void drawPauseButton() {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.35f, 0.12f, 0.55f, 1f);
        shapes.rect(
                pauseButton.x,
                pauseButton.y,
                pauseButton.width,
                pauseButton.height
        );
        shapes.end();

        batch.begin();
        font = Fonts.get(1.1f);
        font.setColor(Color.WHITE);
        layout.setText(font, "II");
        font.draw(
                batch,
                "II",
                pauseButton.x + (pauseButton.width - layout.width) / 2f,
                pauseButton.y + (pauseButton.height + layout.height) / 2f
        );
        batch.end();
    }

    private void drawJudgement(float width, float height) {
        if (hitResult == null || hitAlpha <= 0f) {
            return;
        }

        float elapsed = 1f - hitAlpha;
        float scale;
        if (elapsed < 0.2f) {
            scale = MathUtils.lerp(0.7f, 1.4f, elapsed / 0.2f);
        } else {
            scale = MathUtils.lerp(
                    1.4f,
                    1f,
                    MathUtils.clamp((elapsed - 0.2f) / 0.8f, 0f, 1f)
            );
        }

        float rise = elapsed * 28f;
        Color baseColor = colourFor(hitResult);

        float shakeX = 0f;
        if (hitResult.judgement() == Judgement.MISS && hitResult.scored()) {
            shakeX = MathUtils.sin(elapsed * 45f) * 7f * (1f - elapsed);
        }

        BitmapFont judgementFont = Fonts.get(2.1f);

        judgementFont.getData().setScale(1.5f * scale / 2.1f);

        batch.begin();

        judgementFont.setColor(baseColor.r, baseColor.g, baseColor.b, hitAlpha);
        String label = hitResult.getHeaderLabel();
        layout.setText(judgementFont, label);
        judgementFont.draw(
                batch,
                label,
                (width - layout.width) / 2f + shakeX,
                height * 0.72f + rise
        );

        font = Fonts.get(1.05f);
        font.setColor(1f, 1f, 1f, hitAlpha * 0.9f);
        String timing = hitResult.getTimingLabel();
        layout.setText(font, timing);
        font.draw(
                batch,
                timing,
                (width - layout.width) / 2f,
                height * 0.72f - 28f + rise
        );

        judgementFont.getData().setScale(1f);

        batch.end();
    }

    private Color colourFor(JudgementResult result) {
        if (result.isPenalty()) {
            return Color.ORANGE;
        }
        if (!result.scored()) {
            return Color.LIGHT_GRAY;
        }
        return switch (result.judgement()) {
            case PERFECT -> gold;
            case GOOD -> green;
            case MISS -> red;
        };
    }

    public void dispose() {
        if (disposed) {
            return;
        }

        disposed = true;

        shapes.dispose();
        batch.dispose();
    }
}
