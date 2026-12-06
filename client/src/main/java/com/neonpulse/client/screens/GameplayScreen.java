package com.neonpulse.client.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.gameplay.GameplayInputController;
import com.neonpulse.client.gameplay.GameplaySession;
import com.neonpulse.client.gameplay.GameplaySnapshot;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.StageCatalog;
import com.neonpulse.client.model.RunTally;
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.ui.GameViewport;
import com.neonpulse.client.ui.GameplayHud;
import com.neonpulse.client.ui.GameplayOverlay;
import com.neonpulse.client.ui.GameplayWorldRenderer;

public class GameplayScreen extends ScreenAdapter {

    private final Game game;
    private final int levelIndex;
    private final LevelData levelData;
    private final JudgementStrategy initialStrategy;

    private GameplaySession session;
    private GameplayWorldRenderer worldRenderer;
    private GameplayHud hud;
    private GameplayOverlay overlay;
    private GameplayInputController input;

    private RunTally pendingTally;
    private boolean saving = false;
    private boolean saved = false;
    private boolean disposed = false;

    public GameplayScreen(Game game) {
        this(game, 0);
    }

    public GameplayScreen(Game game, int levelIndex) {
        this(game, levelIndex, (JudgementStrategy) null);
    }

    public GameplayScreen(Game game, int levelIndex, JudgementStrategy strategy) {
        this(game, levelIndex, null, strategy);
    }

    public GameplayScreen(Game game, LevelData levelData) {
        this(game, StageCatalog.indexOf(levelData.getConfig()), levelData, null);
    }

    public GameplayScreen(Game game, LevelData levelData, JudgementStrategy strategy) {
        this(game, StageCatalog.indexOf(levelData.getConfig()), levelData, strategy);
    }

    public GameplayScreen(
            Game game,
            int levelIndex,
            LevelData levelData,
            JudgementStrategy strategy
    ) {
        this.game = game;
        this.levelIndex = StageCatalog.clamp(levelIndex);
        this.levelData = levelData != null
                ? levelData
                : StageCatalog.levelFor(this.levelIndex);
        this.initialStrategy = strategy != null
                ? strategy
                : new StandardJudgementStrategy();
    }

    @Override
    public void show() {
        session = new GameplaySession(levelIndex, levelData, initialStrategy);
        if (game instanceof NeonPulseGame app) {
            session.adjustOffset(app.settings().rhythmOffset());
            session.setBeatGuide(app.settings().beatGuide());
        }
        worldRenderer = new GameplayWorldRenderer();
        hud = new GameplayHud();
        overlay = new GameplayOverlay();

        session.start();
        hud.updateLayout();

        input = new GameplayInputController(
                session,
                hud,
                overlay,
                new GameplayInputController.Commands(
                        this::restartLevel,
                        this::saveScore,
                        this::openLevelSelect,
                        this::returnToMenu
                )
        );
        Gdx.input.setInputProcessor(input);

        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void resize(int width, int height) {
        GameViewport.update(width, height);
        GameViewport.apply();
        if (worldRenderer != null) {
            worldRenderer.resize();
        }
        if (hud != null) {
            hud.updateLayout();
        }
        if (overlay != null) {
            overlay.resize();
        }
    }

    @Override
    public void render(float rawDelta) {
        float delta = Math.min(rawDelta, 0.05f);

        GameViewport.apply();

        session.update(delta);
        GameplaySnapshot snapshot = session.snapshot();

        Gdx.gl.glClearColor(0.025f, 0.025f, 0.075f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        worldRenderer.render(
                levelData,
                session.player(),
                session.cameraX(),
                session.currentBeat(),
                session.beatPulse(),
                GameViewport.WIDTH,
                GameViewport.HEIGHT
        );

        hud.render(snapshot);

        if (session.isPaused()) {
            overlay.renderPaused();
        } else if (session.isGameOver()) {
            overlay.renderGameOver(session.summary());
        } else if (session.isCompleted()) {
            overlay.renderComplete(session.summary());
        }
    }

    private void restartLevel() {
        session.restart();
        pendingTally = null;
        saving = false;
        saved = false;
        overlay.resetSaveStatus();
        hud.updateLayout();
    }

    /** Saves the finished run once; a failed save can be retried with the same run id. */
    private void saveScore() {
        if (!(game instanceof NeonPulseGame app) || saving || saved) {
            return;
        }
        if (pendingTally == null) {
            pendingTally = session.tally();
        }
        saving = true;
        overlay.setSaveStatus("SAVING...", "Saving score...", false);
        var gdx = Gdx.app;
        app.saveScore(pendingTally).whenComplete((result, failure) -> gdx.postRunnable(() -> {
            if (disposed) {
                return;
            }
            saving = false;
            if (failure != null) {
                Throwable cause = failure.getCause() != null ? failure.getCause() : failure;
                String reason = cause.getMessage() == null
                        ? "Could not save the score. Try again."
                        : cause.getMessage();
                overlay.setSaveStatus("RETRY SAVE", reason, true);
                return;
            }
            saved = true;
            overlay.setSaveStatus("SAVED", "Saved " + result.score() + " pts "
                    + (app.isBackendConnected() ? "to the global leaderboard." : "on this device."), false);
        }));
    }

    private void openLevelSelect() {
        session.stop();
        game.setScreen(new LevelSelectScreen(game));
        dispose();
    }

    private void returnToMenu() {
        session.stop();
        if (game instanceof NeonPulseGame app) {
            app.showMenu();
            return;
        }
        game.setScreen(new MainMenuScreen(game));
        dispose();
    }

    @Override
    public void hide() {
        disposeResources();
    }

    @Override
    public void dispose() {
        disposeResources();
    }

    private void disposeResources() {
        if (disposed) {
            return;
        }
        disposed = true;

        if (session != null) {
            session.stop();
        }
        if (worldRenderer != null) {
            worldRenderer.dispose();
        }
        if (hud != null) {
            hud.dispose();
        }
        if (overlay != null) {
            overlay.dispose();
        }
        if (input != null && Gdx.input.getInputProcessor() == input) {
            Gdx.input.setInputProcessor(null);
        }
    }
}
