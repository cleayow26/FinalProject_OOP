
package com.neonpulse.client;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import com.neonpulse.client.backend.AuthGateway;
import com.neonpulse.client.backend.BackendHealth;
import com.neonpulse.client.backend.BackendUrlSettings;
import com.neonpulse.client.backend.HttpBackendAdapter;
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
import com.neonpulse.client.settings.GameSettings;
import com.neonpulse.client.systems.AudioManager;
import com.neonpulse.client.ui.Fonts;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

public class NeonPulseGame extends Game {

    public enum BackendUrlResult {
        CONNECTED,
        UNREACHABLE,
        INVALID,
        SAVE_FAILED
    }

    private final ScoreGateway scores;
    private final TokenStore tokens;
    private final BackendUrlSettings urlSettings;
    private final GameSettings settings;
    private AuthGateway auth;
    private String backendUrl;
    private PlayerAccount account;

    public NeonPulseGame(
            ScoreGateway scores,
            AuthGateway auth,
            TokenStore tokens,
            BackendUrlSettings urlSettings,
            String backendUrl,
            GameSettings settings
    ) {
        this.scores = scores;
        this.auth = auth;
        this.tokens = tokens;
        this.urlSettings = urlSettings;
        this.backendUrl = backendUrl;
        this.settings = settings;
    }

    public ScoreGateway scores() {
        return scores;
    }

    /**
     * Where scores are saved and read: the backend when connected, the local
     * SQLite store otherwise. Saving and reading must use the same one.
     */
    public ScoreGateway activeScores() {
        return auth instanceof ScoreGateway backend ? backend : scores;
    }

    public GameSettings settings() {
        return settings;
    }

    public String backendUrl() {
        return backendUrl;
    }

    public boolean isBackendConnected() {
        return auth != null;
    }

    /**
     * Validates, persists and applies a new backend URL.
     *
     * <p>A reachable backend installs a fresh {@link HttpBackendAdapter} and
     * clears the old session; an unreachable one leaves the game offline but
     * keeps the saved URL for the next launch.
     */
    public BackendUrlResult saveBackendUrl(String raw) {
        String normalized;
        try {
            normalized = BackendUrlSettings.normalize(raw);
        } catch (IllegalArgumentException e) {
            return BackendUrlResult.INVALID;
        }
        try {
            urlSettings.save(normalized);
        } catch (IOException e) {
            return BackendUrlResult.SAVE_FAILED;
        }
        backendUrl = normalized;
        account = null;
        tokens.clear();
        auth = BackendHealth.isAvailable(normalized)
                ? new HttpBackendAdapter(normalized, tokens)
                : null;
        return auth != null ? BackendUrlResult.CONNECTED : BackendUrlResult.UNREACHABLE;
    }

    public void showAccount() {
        if (auth == null) {
            showMenu();
            return;
        }
        changeScreen(new AccountScreen(this));
    }

    public PlayerAccount account() {
        return account != null ? account : new PlayerAccount("local-player", "");
    }

    @Override
    public void create() {
        AudioManager audio = AudioManager.getInstance();
        audio.init();
        audio.setMusicVolume(settings.musicVolume());
        audio.setSfxVolume(settings.sfxVolume());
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
        ScoreGateway target = activeScores();
        return CompletableFuture.supplyAsync(() -> target.submitRun(player, tally));
    }

    public void showMenu() {
        changeScreen(new MainMenuScreen(this));
    }

    public void showResult(RunTally tally, boolean completed, int levelIndex, JudgementStrategy strategy) {
        Runnable retry = () -> changeScreen(new GameplayScreen(this, levelIndex, strategy));
        changeScreen(ScorePanelScreen.result(this, activeScores(), tally, completed, retry));
    }

    public void showLeaderboard() {
        changeScreen(ScorePanelScreen.leaderboard(this, activeScores()));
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
