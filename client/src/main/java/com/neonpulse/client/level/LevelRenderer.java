package com.neonpulse.client.level;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.client.rhythm.Judgement;
import com.neonpulse.game.Obstacle;

/**
 * Draws the world geometry with the original simple neon silhouettes.
 * Spike/chart visual states are intentionally not part of the renderer.
 */
public class LevelRenderer {

    private static final float WARNING_LEAD_BEATS = 2.0f;

    private final ShapeRenderer shapes;

    private final Color cyan = new Color(0f, 0.85f, 1f, 1f);
    private final Color magenta = new Color(1f, 0.12f, 0.45f, 1f);
    private final Color purple = new Color(0.55f, 0.15f, 0.9f, 1f);
    private final Color groundColor = new Color(0.12f, 0.1f, 0.22f, 1f);

    public LevelRenderer(ShapeRenderer shapes) {
        this.shapes = shapes;
    }

    public void render(LevelData levelData, float cameraX, float currentBeat, float beatPulse,
                       float screenWidth, float screenHeight) {

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapes.begin(ShapeRenderer.ShapeType.Line);

        int beatsPerBar = levelData.getConfig().getBeatsPerBar();
        float pixelsPerBeat = levelData.getConfig().getPixelsPerBeat();
        int firstVisibleBeat = (int) Math.floor(currentBeat) - 2;
        int lastVisibleBeat = (int) Math.ceil(currentBeat + screenWidth / pixelsPerBeat) + 1;

        for (int beat = firstVisibleBeat; beat <= lastVisibleBeat; beat++) {
            float sx = levelData.beatToWorldX(beat) - cameraX;
            if (sx < 0 || sx > screenWidth) {
                continue;
            }
            boolean isBarDownbeat = Math.floorMod(beat, beatsPerBar) == 0;
            if (isBarDownbeat) {
                shapes.setColor(0f, 0.85f, 1f, 0.24f + beatPulse * 0.22f);
            } else {
                shapes.setColor(0.55f, 0.25f, 0.9f, 0.11f + beatPulse * 0.10f);
            }
            shapes.line(sx, LevelData.GROUND_Y, sx, screenHeight);
        }

        for (BeatCue cue : levelData.getBeatCues()) {
            float sx = cue.getWorldX() - cameraX;
            if (sx < -80 || sx > screenWidth + 80) {
                continue;
            }
            float beatsUntil = cue.getBeat() - currentBeat;
            if (!cue.isResolved() && beatsUntil > -0.25f && beatsUntil <= WARNING_LEAD_BEATS) {
                float progress = Math.max(0f, Math.min(1f, beatsUntil / WARNING_LEAD_BEATS));
                float radius = 16f + progress * 46f;
                boolean inSweetSpot = Math.abs(beatsUntil) <= 0.18f;

                if (inSweetSpot) {
                    shapes.setColor(1f, 0.92f, 0.25f, 0.95f);
                } else {
                    shapes.setColor(0f, 0.9f, 1f, 0.85f - progress * 0.55f);
                }
                drawDiamondOutline(sx, cue.getY() + 20f, radius);
            }
        }

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(groundColor);
        shapes.rect(0, 70, screenWidth, LevelData.GROUND_Y - 70);

        shapes.setColor(0f, 0.85f + beatPulse * 0.15f, 1f, 1f);
        shapes.rect(0, LevelData.GROUND_Y, screenWidth, 4f + beatPulse * 3f);

        for (Obstacle platform : levelData.getPlatforms()) {
            Rectangle box = platform.getHitbox();
            float x = box.x - cameraX;
            if (x + box.width < 0 || x > screenWidth) {
                continue;
            }
            shapes.setColor(purple);
            shapes.rect(x, box.y, box.width, box.height);
            shapes.setColor(cyan);
            shapes.rect(x, box.y + box.height - 3f, box.width, 3f);
        }

        for (Rectangle spike : levelData.getSpikeVisuals()) {
            float x = spike.x - cameraX;
            if (x + spike.width < 0 || x > screenWidth) {
                continue;
            }
            shapes.setColor(magenta);
            shapes.triangle(
                    x, spike.y,
                    x + spike.width / 2f, spike.y + spike.height,
                    x + spike.width, spike.y
            );
        }

        for (BeatCue cue : levelData.getBeatCues()) {
            float sx = cue.getWorldX() - cameraX;
            if (sx < -40 || sx > screenWidth + 40) {
                continue;
            }
            float padY = cue.getY();
            if (!cue.isResolved()) {
                float beatsUntil = Math.abs(cue.getBeat() - currentBeat);
                if (beatsUntil <= 0.18f) {
                    shapes.setColor(1f, 0.92f, 0.25f, 1f);
                } else {
                    shapes.setColor(0f, 0.9f, 1f, 0.85f);
                }
            } else if (cue.getResult() == Judgement.PERFECT) {
                shapes.setColor(0f, 1f, 0.85f, 0.9f);
            } else if (cue.getResult() == Judgement.GOOD) {
                shapes.setColor(0.45f, 1f, 0.35f, 0.85f);
            } else {
                shapes.setColor(1f, 0.2f, 0.3f, 0.85f);
            }

            shapes.rect(sx - 18f, padY - 2f, 36f, 6f);
            shapes.triangle(sx - 9f, padY + 6f, sx, padY + 18f, sx + 9f, padY + 6f);
        }

        shapes.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawDiamondOutline(float cx, float cy, float r) {
        shapes.line(cx, cy + r, cx + r, cy);
        shapes.line(cx + r, cy, cx, cy - r);
        shapes.line(cx, cy - r, cx - r, cy);
        shapes.line(cx - r, cy, cx, cy + r);
    }
}
