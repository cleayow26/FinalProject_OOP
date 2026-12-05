package com.neonpulse.client.effects;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Animated, level-specific parallax backgrounds for NEON PULSE.
 * Coordinates use the dimensions supplied by GameplayScreen (ideally 1280x720 virtual units).
 */
public class BackgroundRenderer {

    private final ShapeRenderer shapes;
    private float time = 0f;

    public BackgroundRenderer(ShapeRenderer shapes) {
        this.shapes = shapes;
    }

    public void render(int levelIndex, float cameraX, float width, float height, float delta) {
        time += Math.min(Math.max(delta, 0f), 0.05f);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        if (levelIndex == 0) {
            drawNeonCity(cameraX, width, height);
        } else if (levelIndex == 1) {
            drawCyberRush(cameraX, width, height);
        } else {
            drawPulseDimension(cameraX, width, height);
        }
        shapes.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void drawNeonCity(float cameraX, float w, float h) {
        // Night sky and luminous horizon.
        rect(0.008f, 0.012f, 0.055f, 1f, 0, 0, w, h);
        rect(0.055f, 0.018f, 0.105f, 1f, 0, h * 0.36f, w, h * 0.64f);
        ellipse(0.12f, 0.025f, 0.32f, 0.24f, w * 0.48f, h * 0.48f, w * 0.72f, h * 0.36f);
        ellipse(0.02f, 0.22f, 0.42f, 0.18f, w * 0.18f, h * 0.42f, w * 0.48f, h * 0.23f);

        // Giant neon moon behind the skyline.
        float moonX = w * 0.76f - cameraX * 0.025f % 90f;
        float moonY = h * 0.73f;
        float moonR = h * 0.19f;
        circle(0.10f, 0.36f, 0.68f, 0.12f, moonX, moonY, moonR * 1.55f);
        circle(0.28f, 0.24f, 0.62f, 0.42f, moonX, moonY, moonR * 1.18f);
        circle(0.62f, 0.48f, 0.92f, 0.92f, moonX, moonY, moonR);
        circle(0.44f, 0.43f, 0.72f, 0.65f, moonX - moonR * 0.28f, moonY + moonR * 0.22f, moonR * 0.13f);
        circle(0.42f, 0.43f, 0.70f, 0.55f, moonX + moonR * 0.30f, moonY - moonR * 0.18f, moonR * 0.09f);

        // Distant and near skyline layers.
        drawCityLayer(cameraX * 0.12f, w, h, 92f, 13, 0.018f, 0.035f, 0.105f, 0.55f);
        drawCityLayer(cameraX * 0.25f, w, h, 72f, 17, 0.012f, 0.022f, 0.075f, 0.78f);
        drawCityLayer(cameraX * 0.42f, w, h, 48f, 22, 0.008f, 0.015f, 0.045f, 0.98f);

        // Holographic skyscraper beams.
        for (int i = 0; i < 9; i++) {
            float x = wrap(i * 173f - cameraX * 0.34f, w + 100f) - 50f;
            float pulse = 0.45f + 0.55f * MathUtils.sin(time * 2.2f + i * 1.7f);
            rect(0.05f, 0.75f, 1f, 0.12f + pulse * 0.25f, x, h * 0.22f, 3f, h * (0.28f + (i % 3) * 0.09f));
            rect(0.85f, 0.12f, 0.72f, 0.12f + pulse * 0.25f, x + 7f, h * 0.24f, 2f, h * 0.18f);
        }

        // Flying traffic lanes and light trails.
        for (int i = 0; i < 12; i++) {
            float x = wrap(i * 151f - cameraX * (0.65f + (i % 3) * 0.12f) + time * (35f + i * 4f), w + 180f) - 90f;
            float y = h * (0.34f + (i % 5) * 0.075f) + MathUtils.sin(time * 1.8f + i) * 9f;
            float len = 22f + (i % 4) * 13f;
            rect(i % 2 == 0 ? 0.05f : 0.95f, i % 2 == 0 ? 0.78f : 0.18f, 1f, 0.75f, x, y, len, 3f);
            circle(0.15f, 0.82f, 1f, 0.9f, x + len, y + 1f, 3f);
        }

        // Foreground road grid.
        rect(0.006f, 0.012f, 0.035f, 1f, 0, 0, w, 86f);
        rect(0.08f, 0.52f, 0.95f, 0.75f, 0, 84f, w, 2f);
        for (int i = -1; i < 18; i++) {
            float x = wrap(i * 95f - cameraX * 0.85f, w + 100f) - 50f;
            rect(0.03f, 0.30f, 0.68f, 0.55f, x, 0, 2f, 82f);
        }
        for (int i = 0; i < 24; i++) {
            float x = wrap(i * 67f - cameraX * 0.18f, w);
            float y = 105f + (i * 43f % Math.max(100f, h * 0.48f));
            float p = 0.5f + 0.5f * MathUtils.sin(time * 3f + i);
            circle(0.08f, 0.75f, 1f, 0.3f + p * 0.55f, x, y, 1.5f + p * 2.5f);
        }
    }

    private void drawCityLayer(float offset, float w, float h, float baseWidth, int count,
                               float r, float g, float b, float alpha) {
        float unit = w / 7.5f;
        for (int i = -2; i < count; i++) {
            float bw = baseWidth + (i * 29f % 44f + 44f) % 44f;
            float bh = h * (0.20f + ((i * 37f % 100f + 100f) % 100f) / 180f);
            float x = wrap(i * unit - offset, w + unit * 2f) - unit;
            rect(r, g, b, alpha, x, 86f, bw, bh);
            rect(0.04f, 0.35f, 0.75f, alpha * 0.75f, x, 86f + bh, bw, 2f);
            for (int row = 0; row < 7; row++) {
                for (int col = 0; col < 3; col++) {
                    float pulse = 0.35f + 0.65f * MathUtils.sin(time * 2f + i + row * 0.7f + col);
                    if ((row + col + i) % 3 != 0) continue;
                    float wx = x + 9f + col * 17f;
                    float wy = 105f + row * 23f;
                    if (wy < 82f + bh) {
                        rect(0.05f + pulse * 0.12f, 0.55f, 0.95f, alpha, wx, wy, 5f, 9f);
                    }
                }
            }
        }
    }

    private void drawCyberRush(float cameraX, float w, float h) {
        // Industrial magenta-blue sky.
        rect(0.012f, 0.006f, 0.045f, 1f, 0, 0, w, h);
        rect(0.12f, 0.012f, 0.20f, 1f, 0, h * 0.38f, w, h * 0.62f);
        ellipse(0.40f, 0.015f, 0.32f, 0.32f, w * 0.52f, h * 0.56f, w * 0.75f, h * 0.42f);
        ellipse(0.015f, 0.12f, 0.34f, 0.45f, w * 0.15f, h * 0.48f, w * 0.55f, h * 0.33f);

        // Huge industrial sun and concentric energy rings.
        float sx = w * 0.73f - cameraX * 0.018f % 120f;
        float sy = h * 0.72f;
        circle(0.62f, 0.04f, 0.35f, 0.10f, sx, sy, h * 0.27f);
        circle(0.95f, 0.12f, 0.40f, 0.45f, sx, sy, h * 0.19f);
        circle(0.98f, 0.35f, 0.68f, 0.95f, sx, sy, h * 0.135f);
        circle(0.20f, 0.025f, 0.10f, 1f, sx, sy, h * 0.105f);
        for (int ring = 0; ring < 4; ring++) {
            float radius = h * (0.17f + ring * 0.055f);
            float pulse = 0.5f + 0.5f * MathUtils.sin(time * 1.8f + ring);
            shapes.setColor(0.95f, 0.20f + ring * 0.08f, 0.65f, 0.24f + pulse * 0.24f);
            shapes.circle(sx, sy, radius, 64);
            shapes.setColor(0.012f, 0.006f, 0.045f, 1f);
            shapes.circle(sx, sy, radius - 2.5f, 64);
        }

        // Giant refinery silhouettes, smokestacks and pipes.
        drawFactoryLayer(cameraX * 0.16f, w, h, 0.025f, 0.018f, 0.09f, 0.92f);
        drawFactoryLayer(cameraX * 0.38f, w, h, 0.012f, 0.009f, 0.052f, 1f);

        // Tall chimneys with animated steam plumes.
        for (int i = 0; i < 7; i++) {
            float x = wrap(i * 218f - cameraX * 0.30f, w + 220f) - 110f;
            float chimneyH = h * (0.36f + (i % 3) * 0.10f);
            rect(0.035f, 0.025f, 0.11f, 1f, x, 86f, 28f, chimneyH);
            rect(0.88f, 0.08f, 0.45f, 1f, x - 3f, 86f + chimneyH, 34f, 5f);
            for (int s = 0; s < 4; s++) {
                float drift = MathUtils.sin(time * 0.7f + i + s) * 15f;
                float y = 86f + chimneyH + 18f + s * 23f + (time * 12f % 23f);
                circle(0.42f, 0.30f, 0.60f, 0.10f, x + 12f + drift, y, 9f + s * 2f);
            }
        }

        // Moving elevated highway lanes.
        for (int lane = 0; lane < 4; lane++) {
            float y = h * (0.28f + lane * 0.105f);
            rect(0.025f, 0.018f, 0.075f, 0.95f, 0, y, w, 7f);
            rect(0.95f, 0.10f, 0.58f, 0.8f, 0, y + 7f, w, 2f);
            for (int j = 0; j < 8; j++) {
                float x = wrap(j * 190f - cameraX * (0.8f + lane * 0.15f) + time * (70f + lane * 20f), w + 80f) - 40f;
                rect(lane % 2 == 0 ? 0.05f : 0.95f, 0.20f, 1f, 0.9f, x, y + 12f, 36f, 4f);
            }
        }

        // Sparks, warning lights and diagonal energy beams.
        for (int i = 0; i < 38; i++) {
            float x = wrap(i * 61f - cameraX * (0.25f + (i % 4) * 0.12f), w);
            float y = 100f + (i * 71f % Math.max(120f, h * 0.72f));
            float p = 0.5f + 0.5f * MathUtils.sin(time * (3f + i % 3) + i);
            circle(1f, 0.16f + p * 0.25f, 0.55f, 0.35f + p * 0.6f, x, y, 1.5f + p * 2.5f);
        }
        for (int i = 0; i < 5; i++) {
            float x = wrap(i * 290f - cameraX * 0.52f, w + 200f) - 100f;
            rect(0.95f, 0.12f, 0.48f, 0.24f, x, h * 0.48f, 3f, h * 0.18f);
        }
    }

    private void drawFactoryLayer(float offset, float w, float h, float r, float g, float b, float a) {
        for (int i = -2; i < 15; i++) {
            float x = wrap(i * 145f - offset, w + 180f) - 90f;
            float bw = 90f + (i * 23f % 45f + 45f) % 45f;
            float bh = h * (0.22f + ((i * 17f % 100f + 100f) % 100f) / 190f);
            rect(r, g, b, a, x, 86f, bw, bh);
            rect(0.48f, 0.045f, 0.24f, a, x + 8f, 86f + bh * 0.55f, bw - 16f, 3f);
            for (int k = 0; k < 4; k++) {
                float py = 105f + k * 34f;
                if (py < 86f + bh) rect(0.85f, 0.08f, 0.48f, a, x + 12f, py, 7f, 13f);
            }
        }
    }

    private void drawPulseDimension(float cameraX, float w, float h) {
        // Deep cosmic void with layered nebula clouds.
        rect(0.004f, 0.003f, 0.025f, 1f, 0, 0, w, h);
        rect(0.035f, 0.008f, 0.12f, 1f, 0, h * 0.25f, w, h * 0.75f);
        ellipse(0.22f, 0.018f, 0.42f, 0.34f, w * 0.20f - cameraX * 0.012f, h * 0.56f, w * 0.58f, h * 0.42f);
        ellipse(0.04f, 0.08f, 0.38f, 0.42f, w * 0.70f - cameraX * 0.02f, h * 0.45f, w * 0.62f, h * 0.45f);
        ellipse(0.32f, 0.018f, 0.30f, 0.35f, w * 0.48f, h * 0.24f, w * 0.80f, h * 0.25f);

        // Massive eclipsed planet with rings.
        float px = w * 0.72f - cameraX * 0.018f % 180f;
        float py = h * 0.72f;
        circle(0.18f, 0.025f, 0.38f, 0.24f, px, py, h * 0.28f);
        circle(0.35f, 0.10f, 0.68f, 0.95f, px, py, h * 0.205f);
        circle(0.035f, 0.008f, 0.09f, 1f, px - 18f, py + 15f, h * 0.17f);
        for (int ring = 0; ring < 5; ring++) {
            float radius = h * (0.22f + ring * 0.045f);
            shapes.setColor(0.52f + ring * 0.06f, 0.18f, 1f, 0.22f + 0.12f * MathUtils.sin(time * 1.5f + ring));
            shapes.circle(px, py, radius, 72);
            shapes.setColor(0.035f, 0.008f, 0.09f, 1f);
            shapes.circle(px, py, radius - 3f, 72);
        }

        // Distant floating monoliths at different parallax speeds.
        for (int i = 0; i < 11; i++) {
            float x = wrap(i * 151f - cameraX * (0.10f + (i % 3) * 0.045f), w + 100f) - 50f;
            float y = h * (0.25f + (i % 4) * 0.13f) + MathUtils.sin(time + i) * 12f;
            float tall = h * (0.18f + (i % 3) * 0.075f);
            rect(0.075f, 0.018f, 0.19f, 0.8f, x, y, 22f, tall);
            rect(0.38f, 0.12f, 0.95f, 0.85f, x + 4f, y + tall * 0.25f, 3f, tall * 0.52f);
            triangle(0.22f, 0.06f, 0.55f, 0.8f, x - 8f, y + tall, x + 11f, y + tall + 23f, x + 30f, y + tall);
        }

        // Rotating-looking energy gates and dimensional arcs.
        for (int i = 0; i < 4; i++) {
            float gx = wrap(i * 390f - cameraX * 0.48f, w + 250f) - 125f;
            float gy = h * (0.40f + (i % 2) * 0.22f);
            float pulse = 0.5f + 0.5f * MathUtils.sin(time * 2.4f + i);
            shapes.setColor(0.28f, 0.10f, 1f, 0.22f + pulse * 0.22f);
            shapes.circle(gx, gy, 55f + pulse * 8f, 48);
            shapes.setColor(0.018f, 0.006f, 0.055f, 1f);
            shapes.circle(gx, gy, 49f + pulse * 8f, 48);
            shapes.setColor(0.08f, 0.82f, 1f, 0.8f);
            shapes.rect(gx - 2f, gy - 68f, 4f, 136f);
        }

        // Star field with twinkle and occasional shooting comets.
        for (int i = 0; i < 150; i++) {
            float speed = 0.025f + (i % 5) * 0.018f;
            float x = wrap(i * 97f + 13f - cameraX * speed, w);
            float y = 100f + (i * 67f % Math.max(100f, h - 115f));
            float p = 0.35f + 0.65f * (0.5f + 0.5f * MathUtils.sin(time * (2f + i % 4) + i));
            float size = i % 13 == 0 ? 3.5f : 1.2f + p * 1.5f;
            circle(0.58f + p * 0.35f, 0.55f, 1f, 0.25f + p * 0.75f, x, y, size);
        }
        for (int i = 0; i < 3; i++) {
            float progress = (time * (95f + i * 22f) + i * 310f) % (w + 180f);
            float x = w - progress;
            float y = h * (0.78f - i * 0.16f);
            rect(0.55f, 0.78f, 1f, 0.8f, x, y, 75f, 2.5f);
            circle(0.55f, 0.85f, 1f, 0.9f, x, y, 3f);
        }

        // Cosmic floor glow.
        rect(0.025f, 0.008f, 0.075f, 1f, 0, 0, w, 92f);
        rect(0.32f, 0.06f, 0.92f, 0.65f, 0, 89f, w, 3f);
    }

    private void rect(float r, float g, float b, float a, float x, float y, float width, float height) {
        shapes.setColor(r, g, b, a);
        shapes.rect(x, y, width, height);
    }

    private void circle(float r, float g, float b, float a, float x, float y, float radius) {
        shapes.setColor(r, g, b, a);
        shapes.circle(x, y, radius, 32);
    }

    private void ellipse(float r, float g, float b, float a, float x, float y, float width, float height) {
        shapes.setColor(r, g, b, a);
        shapes.ellipse(x, y, width, height, 48);
    }

    private void triangle(float r, float g, float b, float a,
                          float x1, float y1, float x2, float y2, float x3, float y3) {
        shapes.setColor(r, g, b, a);
        shapes.triangle(x1, y1, x2, y2, x3, y3);
    }

    private float wrap(float value, float range) {
        return ((value % range) + range) % range;
    }
}
