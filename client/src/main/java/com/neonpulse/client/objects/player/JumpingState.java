package com.neonpulse.client.objects.player;

public class JumpingState implements PlayerState {

    @Override
    public void onEnter(Player player) {
        player.setVelocityY(player.getJumpVelocity());
    }

    @Override
    public void update(Player player, float delta) {
        player.applyGravity(delta);
        if (player.getVelocityY() <= 0f) {
            player.changeState(new FallingState());
        }
    }
}