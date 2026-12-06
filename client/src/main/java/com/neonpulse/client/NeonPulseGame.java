
package com.neonpulse.client;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.neonpulse.client.backend.AuthGateway;
import com.neonpulse.client.backend.ScoreGateway;
import com.neonpulse.client.backend.TokenStore;
import com.neonpulse.client.model.PlayerAccount;
import com.neonpulse.client.model.RunResult;
import com.neonpulse.client.model.RunTally;
import com.neonpulse.client.rhythm.JudgementStrategy;
import com.neonpulse.client.screens.AccountScreen;
import com.neonpulse.client.screens.GameplayScreen;
import com.neonpulse.client.screens.MainMenuScreen;
import com.neonpulse.client.screens.ScorePanelScreen;
import com.neonpulse.client.systems.AudioManager;
import com.neonpulse.client.ui.Fonts;

import java.util.concurrent.CompletableFuture;

public class NeonPulseGame extends Game {
    private final ScoreGateway scores;
    private final AuthGateway auth;
    private final TokenStore tokens;
    private PlayerAccount account;

    public NeonPulseGame(ScoreGateway scores, AuthGateway auth, TokenStore tokens) {
        this.scores = scores;
        this.auth = auth;
        this.tokens = tokens;
    }

    public ScoreGateway scores() {
        return scores;
    }

    public boolean isBackendConnected() {
        return auth != null;
    }

    public PlayerAccount account() {
        return account != null ? account : new PlayerAccount("local-player", "");
    }

    @Override
    public void create() {
        AudioManager.getInstance().init();
        if (auth == null) {
            showMenu();
        } else {
            changeScreen(new AccountScreen(this));
        }
    }

    public CompletableFuture<PlayerAccount> authenticate(String username, String password, boolean register) {
        return CompletableFuture.supplyAsync(() -> register
                ? auth.register(username, password)
                : auth.login(username, password));
    }

    public void signIn(PlayerAccount account) {
        this.account = account;
        showMenu();
    }

    public void signOut() {
        account = null;
        tokens.clear();
        if (auth == null) {
            showMenu();
        } else {
            changeScreen(new AccountScreen(this));
        }
    }

    public CompletableFuture<RunResult> saveScore(RunTally tally) {
        PlayerAccount player = account();
        return CompletableFuture.supplyAsync(() -> scores.submitRun(player, tally));
    }

    public void showMenu() {
        changeScreen(new MainMenuScreen(this));
    }

    public void showResult(RunTally tally, boolean completed, int levelIndex, JudgementStrategy strategy) {
        Runnable retry = () -> changeScreen(new GameplayScreen(this, levelIndex, strategy));
        changeScreen(ScorePanelScreen.result(this, scores, tally, completed, retry));
    }

    public void showLeaderboard() {
        changeScreen(ScorePanelScreen.leaderboard(this, scores));
    }

    private void changeScreen(Screen next) {
        Screen previous = getScreen();
        setScreen(next);
        if (previous != null) {
            previous.dispose();
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        AudioManager.getInstance().dispose();
        if (getScreen() != null) {
            getScreen().dispose();
        }
        Fonts.dispose();
        tokens.clear();
    }
    
}
