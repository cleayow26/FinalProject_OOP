package com.neonpulse.client.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.utils.Align;
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.backend.ScoreGateway;
import com.neonpulse.client.model.LeaderboardRow;
import com.neonpulse.client.model.RunResult;
import com.neonpulse.client.model.RunTally;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public final class ScorePanelScreen extends DesktopPanelScreen {
    private static final int BOARD_LIMIT = 6;

    private final NeonPulseGame game;
    private final ScoreGateway scores;
    private final RunTally run;
    private final boolean completed;
    private final Runnable retry;

    private Label status;
    private Table rows;
    private TextButton primary;
    private TextButton back;
    private TextButton playAgain;
    private boolean busy;
    private boolean saved;

    public static ScorePanelScreen result(
            NeonPulseGame game, ScoreGateway scores, RunTally run, boolean completed, Runnable retry) {
        return new ScorePanelScreen(game, scores, run, completed, retry);
    }

    public static ScorePanelScreen leaderboard(NeonPulseGame game, ScoreGateway scores) {
        return new ScorePanelScreen(game, scores, null, false, null);
    }

    private ScorePanelScreen(
            NeonPulseGame game, ScoreGateway scores, RunTally run, boolean completed, Runnable retry) {
        this.game = game;
        this.scores = scores;
        this.run = run;
        this.completed = completed;
        this.retry = retry;
    }

    @Override
    protected void buildPanel(Table panel) {
        status = label("", INFO, 1.1f);
        status.setWrap(true);
        status.setAlignment(Align.center);

        if (run != null) {
            panel.add(label(completed ? "Level complete" : "Run over", INFO, 1.35f)).row();
            panel.add(label(run.perfect() + " perfect  /  " + run.good() + " good  /  "
                    + run.miss() + " miss", CYAN, 1.4f)).padTop(8).row();
            setStatus(game.isBackendConnected()
                    ? "This score is saved to the global leaderboard."
                    : "This score stays on this device.", INFO);
        } else {
            panel.add(label("Leaderboard", CYAN, 2.2f)).padBottom(8).row();
        }
        panel.add(status).width(520).height(60).row();
        if (run == null) {
            rows = new Table();
            rows.top();
            panel.add(rows).width(520).height(228).row();
        }

        Table controls = new Table();
        primary = run == null ? button("Refresh", this::loadBoard) : button("Save score", this::saveScore);
        controls.add(primary).size(156, 46).padRight(10);
        if (run != null) {
            playAgain = button("Play again", retry);
            controls.add(playAgain).size(156, 46).padRight(10);
        }
        back = button("Main menu", game::showMenu);
        controls.add(back).size(156, 46);
        panel.add(controls).row();
        panel.add(label("Tab: move focus   /   Enter: select   /   Esc: menu", INFO, 0.9f)).padTop(12);
        focus(primary);
        if (run == null) {
            loadBoard();
        }
    }

    @Override
    protected void escape() {
        if (!busy) {
            game.showMenu();
        }
    }

    private void saveScore() {
        if (busy || saved) {
            return;
        }
        setBusy(true);
        setStatus("Saving score...", INFO);
        var app = Gdx.app;
        game.saveScore(run).whenComplete((result, failure) -> app.postRunnable(() -> {
            if (disposed) {
                return;
            }
            saved = failure == null;
            setBusy(false);
            if (failure != null) {
                primary.setText("Retry save");
                setStatus(message(failure), ERROR);
                focus(primary);
                return;
            }
            setStatus("Saved " + result.score() + (game.isBackendConnected()
                    ? " pts to the global leaderboard."
                    : " pts on this device."), CYAN);
            primary.setText("Saved");
            focus(playAgain);
        }));
    }

    private void loadBoard() {
        if (busy) {
            return;
        }
        setBusy(true);
        rows.clearChildren();
        setStatus("Loading scores...", INFO);
        var app = Gdx.app;
        var board = CompletableFuture.supplyAsync(() -> scores.getLeaderboard(BOARD_LIMIT));
        board.whenComplete((entries, failure) -> app.postRunnable(() -> {
            if (disposed) {
                return;
            }
            setBusy(false);
            if (failure != null) {
                setStatus(message(failure), ERROR);
                return;
            }
            setStatus("On this device", CYAN);
            if (entries.isEmpty()) {
                rows.add(label("No scores yet.", INFO, 1.2f)).colspan(3).padTop(24);
                return;
            }
            addBoardRow("Rank", "Player", "Score", INFO);
            for (LeaderboardRow entry : entries) {
                addBoardRow(Long.toString(entry.rank()), readable(entry.username()),
                        Integer.toString(entry.score()), Color.WHITE);
            }
        }));
    }

    private void addBoardRow(String rank, String player, String points, Color color) {
        rows.add(label(rank, color, 1.15f)).width(62).height(32).left();
        Label username = label(player, color, 1.15f);
        username.setEllipsis(true);
        rows.add(username).width(350).height(32).left();
        rows.add(label(points, color, 1.15f)).width(90).height(32).right().row();
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        primary.setDisabled(busy || saved);
        back.setDisabled(busy);
        if (playAgain != null) {
            playAgain.setDisabled(busy);
        }
    }

    private void setStatus(String text, Color color) {
        status.setText(text);
        status.setColor(color);
    }

    private static String message(Throwable failure) {
        Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                ? failure.getCause() : failure;
        return cause.getMessage() == null ? "Could not load or save scores. Try again." : cause.getMessage();
    }
}
