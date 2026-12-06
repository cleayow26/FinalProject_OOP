
package com.neonpulse.client.effects;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class NeonTrail {

    private static final float TRAIL_LIFETIME = 0.24f;
    private static final float SPAWN_INTERVAL = 0.04f;
    private static final int MAX_POINTS = 7;

    private static final Color CYAN =
            new Color(0f, 0.9f, 1f, 1f);

    private static final Color BLUE =
            new Color(0.15f, 0.35f, 1f, 1f);

    private static final Color PURPLE =
            new Color(0.65f, 0.15f, 1f, 1f);

    private static final Color PINK =
            new Color(1f, 0.1f, 0.55f, 1f);

    private final List<TrailPoint> points = new ArrayList<>();

    private float spawnTimer;
    private float lastX;
    private float lastY;
    private boolean hasLastPosition;

    public void update(float delta, float x, float y) {

        Iterator<TrailPoint> iterator = points.iterator();

        while (iterator.hasNext()) {
            TrailPoint point = iterator.next();
            point.age += delta;

            if (point.age >= TRAIL_LIFETIME) {
                iterator.remove();
            }
        }

        spawnTimer += delta;

        float dx = x - lastX;
        float dy = y - lastY;

        boolean moved = dx * dx + dy * dy > 4f;

        if (!hasLastPosition || (moved && spawnTimer >= SPAWN_INTERVAL)) {

            points.add(new TrailPoint(x, y));

            if (points.size() > MAX_POINTS) {
                points.remove(0);
            }

            lastX = x;
            lastY = y;
            spawnTimer = 0f;
            hasLastPosition = true;
        }
    }

    public void render(
            ShapeRenderer shapes,
            float cameraX,
            float playerSize
    ) {

        for (TrailPoint point : points) {

            float progress = point.age / TRAIL_LIFETIME;

            // Smooth fade-out
            float fade = 1f - progress;
            float alpha = fade * fade;

            // Smaller and softer afterimages
            float size = playerSize * (0.48f - progress * 0.22f);

            float screenX = point.x - cameraX;
            float screenY = point.y;

            Color color = getGradientColor(1f - progress);

            // Very subtle outer glow
            shapes.setColor(
                    color.r,
                    color.g,
                    color.b,
                    alpha * 0.045f
            );

            shapes.rect(
                    screenX - size * 0.8f,
                    screenY - size * 0.8f,
                    size * 1.6f,
                    size * 1.6f
            );

            // Soft transparent afterimage
            shapes.setColor(
                    color.r,
                    color.g,
                    color.b,
                    alpha * 0.13f
            );

            shapes.rect(
                    screenX - size / 2f,
                    screenY - size / 2f,
                    size,
                    size
            );
        }
    }

    private Color getGradientColor(float progress) {

        if (progress < 0.33f) {
            return CYAN.cpy().lerp(BLUE, progress / 0.33f);
        }

        if (progress < 0.66f) {
            return BLUE.cpy().lerp(
                    PURPLE,
                    (progress - 0.33f) / 0.33f
            );
        }

        return PURPLE.cpy().lerp(
                PINK,
                (progress - 0.66f) / 0.34f
        );
    }

    public void reset() {
        points.clear();
        spawnTimer = 0f;
        hasLastPosition = false;
    }

    private static class TrailPoint {

        float x;
        float y;
        float age;

        TrailPoint(float x, float y) {
            this.x = x;
            this.y = y;
            this.age = 0f;
        }
    }
}
