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

        Rectangle playerHitbox = player.getHitbox();

        for (Obstacle platform : player.getLevelData().getPlatforms()) {
            Rectangle platformHitbox = platform.getHitbox();
            if (CollisionDetector.isLanding(playerHitbox, platformHitbox, previousY)) {
                player.land(platformHitbox.y + platformHitbox.height);
                return;
            }
        }

        if (player.getY() <= LevelData.GROUND_Y) {
            player.land(LevelData.GROUND_Y);
        }
    }
}