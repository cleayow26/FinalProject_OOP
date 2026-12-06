
package com.neonpulse.client.objects.player;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.neonpulse.client.effects.NeonTrail;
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

    private final NeonTrail neonTrail = new NeonTrail();

    private float animationTime = 0f;
    private int jumpStartCount = 0;

    private static final int JUMP_PARTICLE_COUNT = 18;
    private final float[] particleX = new float[JUMP_PARTICLE_COUNT];
    private final float[] particleY = new float[JUMP_PARTICLE_COUNT];
    private final float[] particleVelocityX = new float[JUMP_PARTICLE_COUNT];
    private final float[] particleVelocityY = new float[JUMP_PARTICLE_COUNT];
    private final float[] particleLife = new float[JUMP_PARTICLE_COUNT];
    private final float[] particleMaxLife = new float[JUMP_PARTICLE_COUNT];

    private float jumpFlashTimer = 0f;
    private float jumpRingTimer = 0f;
    private float jumpRingDuration = 0.32f;
    private float launchSquashTimer = 0f;
    private float jumpEffectOriginY = 0f;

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

        animationTime = 0f;
        jumpStartCount = 0;
        jumpFlashTimer = 0f;
        jumpRingTimer = 0f;
        launchSquashTimer = 0f;
        jumpEffectOriginY = y;

        for (int i = 0; i < JUMP_PARTICLE_COUNT; i++) {
            particleLife[i] = 0f;
            particleMaxLife[i] = 0f;
        }

        neonTrail.reset();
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

    /** Returns how many real jumps have started, excluding buffered requests. */
    public int getJumpStartCount() {
        return jumpStartCount;
    }

    @Override
    public void update(float delta) {

        if (isDead()) {
            return;
        }

        state.update(this, delta);

        bufferTimer = Math.max(
                0f,
                bufferTimer - delta
        );

        animationTime += delta;
        jumpFlashTimer = Math.max(0f, jumpFlashTimer - delta);
        jumpRingTimer = Math.max(0f, jumpRingTimer - delta);
        launchSquashTimer = Math.max(0f, launchSquashTimer - delta);

        updateJumpParticles(delta);

        neonTrail.update(
                delta,
                x + width / 2f,
                y + height / 2f
        );

        if (state instanceof JumpingState || state instanceof FallingState) {
            rotationDeg -= (360f / airtimeSeconds) * delta;
        }

        hitbox.set(x, y, width, height);
        if (levelData.touchesSpike(hitbox)) {
            die();
        }
    }

    @Override
    public void render(
            ShapeRenderer shapes,
            float cameraX
    ) {

        float screenX = x - cameraX;
        float halfW = width / 2f;
        float halfH = height / 2f;

        float pulse = 0.5f +
                0.5f * (float) Math.sin(animationTime * 7f);

        // JUMP BURST, ENERGY RING AND DUST PARTICLES
        renderJumpEffects(shapes, screenX);

        // AFTERIMAGE TRAIL
        neonTrail.render(
                shapes,
                cameraX,
                width
        );

        // OUTER CYAN GLOW
        shapes.setColor(
                0f,
                0.85f,
                1f,
                0.10f + pulse * 0.08f
        );

        shapes.rect(
                screenX - 12,
                y - 12,
                width + 24,
                height + 24
        );

        // PURPLE GLOW
        shapes.setColor(
                0.65f,
                0.15f,
                1f,
                0.22f + pulse * 0.08f
        );

        shapes.rect(
                screenX - 7,
                y - 7,
                width + 14,
                height + 14
        );

        // BLUE INNER GLOW
        shapes.setColor(
                0.1f,
                0.45f,
                1f,
                0.45f
        );

        shapes.rect(
                screenX - 3,
                y - 3,
                width + 6,
                height + 6
        );

        // SMALL STRETCH/SQUASH FEEL DURING TAKE-OFF
        float squash = launchSquashTimer > 0f
                ? (launchSquashTimer / 0.12f) : 0f;
        float bodyWidth = width * (1f + squash * 0.16f);
        float bodyHeight = height * (1f - squash * 0.12f);
        float bodyX = screenX - (bodyWidth - width) / 2f;
        float bodyY = y;

        // MAIN PLAYER BODY
        shapes.setColor(
                0.1f,
                0.85f,
                1f,
                1f
        );

        shapes.rect(
                bodyX,
                bodyY,
                bodyWidth,
                bodyHeight
        );

        // INNER LIGHT
        shapes.setColor(
                0.8f,
                0.95f,
                1f,
                0.9f
        );

        shapes.rect(
                bodyX + bodyWidth * 0.22f,
                bodyY + bodyHeight * 0.22f,
                bodyWidth * 0.56f,
                bodyHeight * 0.56f
        );

        // CENTER ENERGY
        shapes.setColor(
                1f,
                1f,
                1f,
                0.95f
        );

        shapes.rect(
                bodyX + bodyWidth * 0.40f,
                bodyY + bodyHeight * 0.40f,
                bodyWidth * 0.20f,
                bodyHeight * 0.20f
        );
    }

    private void triggerJumpEffect() {
        jumpFlashTimer = 0.13f;
        jumpRingTimer = jumpRingDuration;
        launchSquashTimer = 0.12f;
        jumpEffectOriginY = y;

        for (int i = 0; i < JUMP_PARTICLE_COUNT; i++) {
            double angle = (Math.PI * 2.0 * i) / JUMP_PARTICLE_COUNT;
            float speed = 65f + (i % 4) * 18f;

            particleX[i] = x + width / 2f;
            particleY[i] = y + 3f;
            particleVelocityX[i] = (float) Math.cos(angle) * speed;
            particleVelocityY[i] = (float) Math.sin(angle) * speed * 0.55f - 8f;
            particleLife[i] = 0.28f + (i % 3) * 0.045f;
            particleMaxLife[i] = particleLife[i];
        }
    }

    private void updateJumpParticles(float delta) {
        for (int i = 0; i < JUMP_PARTICLE_COUNT; i++) {
            if (particleLife[i] <= 0f) continue;

            particleLife[i] = Math.max(0f, particleLife[i] - delta);
            particleX[i] += particleVelocityX[i] * delta;
            particleY[i] += particleVelocityY[i] * delta;
            particleVelocityY[i] -= 150f * delta;
        }
    }

    private void renderJumpEffects(ShapeRenderer shapes, float screenX) {
        float centerX = screenX + width / 2f;
        float groundY = jumpEffectOriginY + 2f;

        // Expanding cyan/purple dotted shockwave at the take-off point.
        if (jumpRingTimer > 0f) {
            float progress = 1f - jumpRingTimer / jumpRingDuration;
            float radiusX = 12f + progress * 42f;
            float radiusY = 3f + progress * 10f;
            float alpha = (1f - progress) * 0.8f;

            for (int i = 0; i < 20; i++) {
                double angle = Math.PI * 2.0 * i / 20.0;
                float px = centerX + (float) Math.cos(angle) * radiusX;
                float py = groundY + (float) Math.sin(angle) * radiusY;
                shapes.setColor(0.12f, 0.88f, 1f, alpha);
                shapes.circle(px, py, 2.2f * (1f - progress * 0.35f));
            }
        }

        // Bright launch flash directly beneath the player.
        if (jumpFlashTimer > 0f) {
            float alpha = jumpFlashTimer / 0.13f;
            shapes.setColor(0.55f, 0.25f, 1f, alpha * 0.55f);
            shapes.ellipse(centerX - 23f, groundY - 4f, 46f, 10f);
            shapes.setColor(0.25f, 0.9f, 1f, alpha * 0.8f);
            shapes.ellipse(centerX - 13f, groundY - 2f, 26f, 5f);
        }

        // Individual sparks spread outward and fade away.
        for (int i = 0; i < JUMP_PARTICLE_COUNT; i++) {
            if (particleLife[i] <= 0f) continue;

            float alpha = particleLife[i] / particleMaxLife[i];
            float size = 1.5f + alpha * 2.2f;
            float px = particleX[i] - (x - screenX);
            float py = particleY[i];

            if (i % 3 == 0) {
                shapes.setColor(1f, 0.25f, 0.78f, alpha);
            } else if (i % 3 == 1) {
                shapes.setColor(0.2f, 0.9f, 1f, alpha);
            } else {
                shapes.setColor(0.65f, 0.35f, 1f, alpha);
            }

            shapes.circle(px, py, size);
        }
    }

    void changeState(PlayerState newState) {
        state = newState;
        state.onEnter(this);

        if (newState instanceof JumpingState) {
            jumpStartCount++;
            triggerJumpEffect();
        }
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
