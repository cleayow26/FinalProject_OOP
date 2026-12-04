
package com.neonpulse.client.objects.player;

import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.game.CollisionDetector;
import com.neonpulse.game.Obstacle;

public class FallingState implements PlayerState {

    @Override
    public void update(Player player, float delta) {

        float previousY = player.getY();
        player.applyGravity(delta);

        Rectangle playerHitbox = new Rectangle(
                player.getX(),
                player.getY(),
                player.getWidth(),
                player.getHeight()
        );

        // Check landing on platforms
        for (float[] data : LevelData.PLATFORMS) {

            Obstacle platform = new Obstacle(
                    Obstacle.Type.PLATFORM,
                    data[0], data[1], data[2], data[3]
            );

            Rectangle platformHitbox = platform.getHitbox();

            if (CollisionDetector.isLanding(
                    playerHitbox, platformHitbox, previousY)) {

                player.land(
                        platformHitbox.y + platformHitbox.height
                );
                return;
            }
        }

        // Check landing on ground
        if (player.getY() <= LevelData.GROUND_Y) {
            player.land(LevelData.GROUND_Y);
        }
    }
}
