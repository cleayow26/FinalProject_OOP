package com.neonpulse.client.gameplay;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.math.Vector2;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.rhythm.StrictJudgementStrategy;
import com.neonpulse.client.ui.GameViewport;
import com.neonpulse.client.ui.GameplayHud;
import com.neonpulse.client.ui.GameplayOverlay;

/**
 * Translates raw keys/touches into semantic gameplay actions.
 * The screen no longer contains a 200-line anonymous InputAdapter.
 */
public final class GameplayInputController extends InputAdapter {

    public record Commands(
            Runnable restart,
            Runnable results,
            Runnable levelSelect,
            Runnable menu
    ) {
    }

    private final GameplaySession session;
    private final GameplayHud hud;
    private final GameplayOverlay overlay;
    private final Commands commands;

    public GameplayInputController(
            GameplaySession session,
            GameplayHud hud,
            GameplayOverlay overlay,
            Commands commands
    ) {
        this.session = session;
        this.hud = hud;
        this.overlay = overlay;
        this.commands = commands;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.SPACE && session.isPlaying()) {
            session.pressJump();
            return true;
        }

        if (keycode == Input.Keys.ESCAPE
                && !session.isCompleted()
                && !session.isGameOver()) {
            session.togglePause();
            return true;
        }

        if (keycode == Input.Keys.R) {
            commands.restart().run();
            return true;
        }

        if (keycode == Input.Keys.ENTER
                && (session.isCompleted() || session.isGameOver())) {
            commands.results().run();
            return true;
        }

        if (keycode == Input.Keys.L
                && (session.isPaused()
                || session.isCompleted()
                || session.isGameOver())) {
            commands.levelSelect().run();
            return true;
        }

        if (keycode == Input.Keys.M
                && (session.isPaused()
                || session.isCompleted()
                || session.isGameOver())) {
            commands.menu().run();
            return true;
        }

        if (keycode == Input.Keys.LEFT_BRACKET) {
            session.adjustOffset(-10f);
            return true;
        }

        if (keycode == Input.Keys.RIGHT_BRACKET) {
            session.adjustOffset(10f);
            return true;
        }

        if (keycode == Input.Keys.NUM_1) {
            session.setStrategy(new StandardJudgementStrategy());
            return true;
        }

        if (keycode == Input.Keys.NUM_2) {
            session.setStrategy(new StrictJudgementStrategy());
            return true;
        }

        return false;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        Vector2 point = GameViewport.unproject(screenX, screenY);
        float x = point.x;
        float y = point.y;

        if (session.isCompleted()) {
            handleOverlay(GameplayOverlay.Mode.LEVEL_COMPLETE, x, y);
            return true;
        }

        if (session.isGameOver()) {
            handleOverlay(GameplayOverlay.Mode.GAME_OVER, x, y);
            return true;
        }

        if (session.isPaused()) {
            handleOverlay(GameplayOverlay.Mode.PAUSED, x, y);
            return true;
        }

        if (session.isPlaying() && hud.getPauseButtonBounds().contains(x, y)) {
            session.togglePause();
            return true;
        }

        return false;
    }

    private void handleOverlay(GameplayOverlay.Mode mode, float x, float y) {
        GameplayOverlay.Action action = overlay.hitTest(mode, x, y);
        switch (action) {
            case RESUME -> session.togglePause();
            case RESTART -> commands.restart().run();
            case RESULTS -> commands.results().run();
            case LEVEL_SELECT -> commands.levelSelect().run();
            case MENU -> commands.menu().run();
            case NONE -> {

            }
        }
    }
}
