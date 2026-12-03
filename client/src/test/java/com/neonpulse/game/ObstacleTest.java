
package com.neonpulse.game;

import com.badlogic.gdx.math.Rectangle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ObstacleTest {

    @Test
    void testSpikeCollision() {
        Obstacle spike = new Obstacle(
                Obstacle.Type.SPIKE, 10, 10, 20, 20
        );

        Rectangle player = new Rectangle(15, 15, 20, 20);

        assertTrue(spike.collidesWith(player));
    }

    @Test
    void testNoCollision() {
        Obstacle spike = new Obstacle(
                Obstacle.Type.SPIKE, 100, 100, 20, 20
        );

        Rectangle player = new Rectangle(0, 0, 20, 20);

        assertFalse(spike.collidesWith(player));
    }

    @Test
    void testSpikeIsHazard() {
        Obstacle spike = new Obstacle(
                Obstacle.Type.SPIKE, 10, 10, 20, 20
        );

        assertTrue(spike.isHazard());
    }

    @Test
    void testPlatformIsNotHazard() {
        Obstacle platform = new Obstacle(
                Obstacle.Type.PLATFORM, 0, 0, 100, 20
        );

        assertFalse(platform.isHazard());
    }

    @Test
    void testInvalidObstacle() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Obstacle(
                        Obstacle.Type.SPIKE, 0, 0, -10, 20
                )
        );
    }
}
