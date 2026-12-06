package com.neonpulse.client.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.LevelRenderer;
import com.neonpulse.client.objects.player.Player;

/**
 * Draws only the world layer: background grid, level geometry and player.
 * HUD and overlays have their own renderers.
 */
public final class GameplayWorldRenderer {

    private final ShapeRenderer shapes;
    private final LevelRenderer levelRenderer;

    public GameplayWorldRenderer() {
        shapes = new ShapeRenderer();
        levelRenderer = new LevelRenderer(shapes);
    }

    public void resize() {
        shapes.setProjectionMatrix(GameViewport.projection());
    }

    public void render(
            LevelData levelData,
            Player player,
            float cameraX,
            float currentBeat,
            float beatPulse,
            float screenWidth,
            float screenHeight
    ) {
        drawBackground(beatPulse, screenWidth, screenHeight);
        levelRenderer.render(
                levelData,
                cameraX,
                currentBeat,
                beatPulse,
                screenWidth,
                screenHeight
        );
        drawPlayer(player, cameraX);
    }

    private void drawBackground(float beatPulse, float screenWidth, float screenHeight) {
        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(0.08f, 0.2f, 0.32f, 0.35f);
        for (int x = 0; x < screenWidth; x += 64) {
            shapes.line(x, 0, x, screenHeight);
        }

        shapes.setColor(
                0.13f + beatPulse * 0.05f,
                0.09f,
                0.25f + beatPulse * 0.07f,
                0.4f
        );
        for (int y = (int) LevelData.GROUND_Y; y < screenHeight; y += 60) {
            shapes.line(0, y, screenWidth, y);
        }

        shapes.end();
    }

    private void drawPlayer(Player player, float cameraX) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        player.render(shapes, cameraX);
        shapes.end();
    }

    public void dispose() {
        shapes.dispose();
    }
}
