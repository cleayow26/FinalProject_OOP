package com.neonpulse.client.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Align;
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.backend.BackendException;

import java.util.concurrent.CompletionException;

public final class AccountScreen extends DesktopPanelScreen {
    private final NeonPulseGame game;
    private TextField username;
    private TextField password;
    private TextButton signIn;
    private TextButton register;
    private Label status;
    private boolean busy;

    public AccountScreen(NeonPulseGame game) {
        this.game = game;
    }

    @Override
    protected void buildPanel(Table panel) {
        panel.add(label("NEON PULSE", CYAN, 2.7f)).row();
        panel.add(label("Sign in to play", INFO, 1.2f)).padTop(6).row();

        panel.add(label("Username", Color.WHITE, 1.1f)).left().padTop(18).row();
        username = field(50);
        panel.add(username).width(520).height(44).padTop(5).row();
        panel.add(label("Password", Color.WHITE, 1.1f)).left().padTop(10).row();
        password = field(128);
        password.setPasswordCharacter('*');
        password.setPasswordMode(true);
        panel.add(password).width(520).height(44).padTop(5).row();

        status = label("", INFO, 1.1f);
        status.setAlignment(Align.center);
        status.setWrap(true);
        panel.add(status).width(520).height(60).row();

        Table controls = new Table();
        signIn = button("Sign in", () -> authenticate(false));
        register = button("Create account", () -> authenticate(true));
        controls.add(signIn).size(156, 46).padRight(10);
        controls.add(register).size(156, 46).padRight(10);
        controls.add(button("Exit", this::escape)).size(156, 46);
        panel.add(controls).row();
        panel.add(label("Tab: move focus   /   Enter: select   /   Esc: exit", INFO, 0.9f)).padTop(12);
        focus(username);
    }

    @Override
    protected void submitField() {
        authenticate(false);
    }

    @Override
    protected void escape() {
        Gdx.app.exit();
    }

    private void authenticate(boolean createAccount) {
        if (busy) {
            return;
        }
        String name = username.getText();
        String secret = password.getText();
        if (name.isBlank() || secret.isBlank()) {
            setStatus("Enter your username and password.", ERROR);
            focus(name.isBlank() ? username : password);
            return;
        }

        password.setText("");
        setBusy(true);
        setStatus(createAccount ? "Creating account..." : "Signing in...", INFO);
        var app = Gdx.app;
        game.authenticate(name, secret, createAccount).whenComplete((account, failure) -> app.postRunnable(() -> {
            if (disposed) {
                return;
            }
            if (failure == null) {
                game.signIn(account);
                return;
            }
            setBusy(false);
            setStatus(authError(failure), ERROR);
            focus(password);
        }));
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        username.setDisabled(busy);
        password.setDisabled(busy);
        signIn.setDisabled(busy);
        register.setDisabled(busy);
        if (busy) {
            focus(null);
        }
    }

    private void setStatus(String message, Color color) {
        status.setText(message);
        status.setColor(color);
    }

    private static String authError(Throwable failure) {
        Throwable cause = failure instanceof CompletionException ? failure.getCause() : failure;
        if (cause instanceof BackendException error) {
            return switch (error.kind()) {
                case UNAUTHORIZED -> "Username or password is incorrect.";
                case CONFLICT -> "That username already exists. Sign in or choose another username.";
                case INVALID -> "The account request was rejected. Check your username and password.";
                case TRANSPORT -> "Cannot reach the sign-in server. Check the connection and try again.";
                case SERVER -> "The sign-in server could not complete the request. Try again.";
            };
        }
        return "Could not sign in. Check NEONPULSE_BACKEND_URL and try again.";
    }
}
