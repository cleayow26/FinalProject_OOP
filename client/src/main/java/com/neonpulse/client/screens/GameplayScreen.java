package com.neonpulse.client.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.gameplay.GameplayInputController;
import com.neonpulse.client.gameplay.GameplaySession;
import com.neonpulse.client.gameplay.GameplaySnapshot;
import com.neonpulse.client.gameplay.RunSummary;
import com.neonpulse.client.level.LevelData;
import com.neonpulse.client.level.StageCatalog;
import com.neonpulse.client.model.RunTally;
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.rhythm.StandardJudgementStrategy;
import com.neonpulse.client.ui.GameViewport;
import com.neonpulse.client.ui.GameplayHud;
import com.neonpulse.client.ui.GameplayOverlay;
import com.neonpulse.client.ui.GameplayWorldRenderer;

/**
 * Lifecycle and rendering shell for one run.
 *
 * <p>Game rules live in {@link GameplaySession}, input in
 * {@link GameplayInputController}, drawing in the world/HUD/overlay renderers.
 * This screen now only wires those collaborators together.</p>
 */
public class GameplayScreen extends ScreenAdapter {

    private static final float RESULTS_DELAY_SECONDS = 2.0f;

    private final Game game;
    private final int levelIndex;
    private final LevelData levelData;
    private final JudgementStrategy initialStrategy;

    private GameplaySession session;
    private GameplayWorldRenderer worldRenderer;
    private GameplayHud hud;
    private GameplayOverlay overlay;
    private GameplayInputController input;

    private float resultsTimer = 0f;
    private boolean resultsOpened = false;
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
                        this::openResults,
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
        } else if (session.isCompleted() && !resultsOpened) {
            overlay.renderComplete(session.summary());
            resultsTimer += delta;
            if (resultsTimer >= RESULTS_DELAY_SECONDS) {
                openResults();
            }
        }
    }

    private void restartLevel() {
        session.restart();
        resultsTimer = 0f;
        resultsOpened = false;
        hud.updateLayout();
    }

    private void openResults() {
        if (resultsOpened) {
            return;
        }
        resultsOpened = true;

        RunSummary summary = session.summary();
        RunTally tally = session.tally();
        boolean completed = session.isCompleted();
        JudgementStrategy strategy = session.strategy();
        session.stop();

        if (game instanceof NeonPulseGame app) {
            app.showResult(tally, completed, levelIndex, strategy);
            return;
        }

        game.setScreen(new GameOverScreen(
                game,
                summary.score(),
                summary.maxCombo(),
                summary.perfect(),
                0,
                summary.good(),
                summary.miss() + summary.penalty(),
                summary.accuracy(),
                calculateGrade(summary.accuracy()),
                levelIndex,
                strategy
        ));
        dispose();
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

    private String calculateGrade(float accuracy) {
        if (accuracy >= 95f) {
            return "S";
        }
        if (accuracy >= 85f) {
            return "A";
        }
        if (accuracy >= 70f) {
            return "B";
        }
        if (accuracy >= 50f) {
            return "C";
        }
        return "D";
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
