package com.neonpulse.client.objects.player;

public class RunningState implements PlayerState {

    @Override
    public void jump(Player player) {
        player.changeState(new JumpingState());
    }

    @Override
    public void update(Player player, float delta) {
        if (player.surfaceBelow(player.getY()) < player.getY()) {
            player.changeState(new FallingState());
        }
    }
}
