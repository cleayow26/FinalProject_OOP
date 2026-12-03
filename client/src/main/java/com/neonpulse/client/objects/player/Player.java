package com.neonpulse.client.objects.player;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.objects.GameObject;
import com.neonpulse.client.systems.SongConfig;

public class Player extends GameObject {

    private static final float JUMP_HEIGHT = 130f;
    private static final float BUFFER_SECONDS = 0.1f;
    private static final float LANDING_BUFFER_REACH_PX = 45f;

    private final LevelData levelData;
    private final float airtimeSeconds;
    private final float gravity;
    private final float jumpVelocity;

    private PlayerState state;
    private float velocityY;
    private float bufferTimer;
    private float rotationDeg;
    private final Rectangle hitbox = new Rectangle();

    public Player() {
        this(LevelData.createStageLevel(SongConfig.stage1()));
    }

    public Player(LevelData levelData) {
        super(LevelData.PLAYER_X, LevelData.GROUND_Y,
                LevelData.PLAYER_SIZE, LevelData.PLAYER_SIZE);
        this.levelData = levelData;
        this.airtimeSeconds = Math.max(0.25f, levelData.getConfig().getJumpDurationSeconds());
        this.gravity = 8f * JUMP_HEIGHT / (airtimeSeconds * airtimeSeconds);
        this.jumpVelocity = 4f * JUMP_HEIGHT / airtimeSeconds;
        reset();
    }

    public void reset() {
        x = LevelData.PLAYER_X;
        y = LevelData.GROUND_Y;
        velocityY = 0f;
        bufferTimer = 0f;
        rotationDeg = 0f;
        changeState(new RunningState());
    }

    public void setX(float x) {
        this.x = x;
    }

    public boolean canAcceptJumpInput() {
        float distanceToSurface = y - surfaceBelow(y);

        if (state instanceof RunningState) {
            return Math.abs(distanceToSurface) <= 0.5f;
        }

        if (state instanceof FallingState) {
            return distanceToSurface >= 0f
                    && distanceToSurface <= LANDING_BUFFER_REACH_PX;
        }

        return false;
    }

    public void jump() {
        state.jump(this);
    }

    @Override
    public void update(float delta) {
        if (isDead()) {
            return;
        }
        state.update(this, delta);
        bufferTimer = Math.max(0f, bufferTimer - delta);

        if (state instanceof JumpingState || state instanceof FallingState) {
            rotationDeg -= (360f / airtimeSeconds) * delta;
        }

        hitbox.set(x, y, width, height);
        if (levelData.touchesSpike(hitbox)) {
            die();
        }
    }

    @Override
    public void render(ShapeRenderer shapes, float cameraX) {
        float screenX = x - cameraX;
        float halfW = width / 2f;
        float halfH = height / 2f;

        shapes.setColor(0.45f, 0.1f, 0.8f, 1f);
        shapes.rect(screenX - 5, y - 5, halfW + 5, halfH + 5, width + 10, height + 10, 1f, 1f, rotationDeg);

        shapes.setColor(0.8f, 0.2f, 1f, 1f);
        shapes.rect(screenX, y, halfW, halfH, width, height, 1f, 1f, rotationDeg);
    }

    void changeState(PlayerState newState) {
        state = newState;
        state.onEnter(this);
    }

    void bufferJump() {
        bufferTimer = BUFFER_SECONDS;
    }

    void land(float surfaceY) {
        y = surfaceY;
        velocityY = 0f;
        rotationDeg = Math.round(rotationDeg / 90f) * 90f;
        changeState(new RunningState());

        if (bufferTimer > 0f) {
            bufferTimer = 0f;
            jump();
        }
    }

    void applyGravity(float delta) {
        y += velocityY * delta - 0.5f * gravity * delta * delta;
        velocityY -= gravity * delta;
    }

    float surfaceBelow(float fromY) {
        return levelData.surfaceBelow(x, width, fromY);
    }

    float getJumpVelocity() { return jumpVelocity; }
    float getVelocityY() { return velocityY; }
    void setVelocityY(float velocityY) { this.velocityY = velocityY; }
    LevelData getLevelData() { return levelData; }

    public Rectangle getHitbox() {
        hitbox.set(x, y, width, height);
        return hitbox;
    }

    public void die() {
        if (!isDead()) {
            changeState(new DeadState());
        }
    }

    public boolean isDead() { return state instanceof DeadState; }
    public PlayerState getState() { return state; }
}