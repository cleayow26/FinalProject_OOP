
package com.neonpulse.game;

import com.badlogic.gdx.math.Rectangle;

public class Obstacle {

    public enum Type {
        SPIKE,
        PLATFORM
    }

    private final Type type;
    private final Rectangle hitbox;

    public Obstacle(Type type, float x, float y,
                    float width, float height) {

        if (type == null || width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Invalid obstacle");
        }

        this.type = type;
        this.hitbox = new Rectangle(x, y, width, height);
    }

    public boolean collidesWith(Rectangle player) {
        return CollisionDetector.isColliding(player, hitbox);
    }

    public boolean isHazard() {
        return type == Type.SPIKE;
    }

    public Type getType() {
        return type;
    }

    public Rectangle getHitbox() {
        return new Rectangle(hitbox);
    }
}
