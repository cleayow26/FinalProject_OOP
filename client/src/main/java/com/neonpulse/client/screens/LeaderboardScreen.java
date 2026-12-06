
package com.neonpulse.client.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.model.LeaderboardRow;
import com.neonpulse.client.ui.Fonts;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class LeaderboardScreen extends ScreenAdapter {

    private final NeonPulseGame game;

    private ShapeRenderer shape;
    private SpriteBatch batch;
    private BitmapFont titleFont;
    private BitmapFont headerFont;
    private BitmapFont normalFont;
    private BitmapFont smallFont;
    private GlyphLayout layout;

    private final Color background = new Color(0.025f, 0.035f, 0.075f, 1f);
    private final Color panelColor = new Color(0.055f, 0.075f, 0.13f, 1f);
    private final Color cyan = new Color(0.12f, 0.85f, 1f, 1f);
    private final Color purple = new Color(0.68f, 0.43f, 1f, 1f);
    private final Color muted = new Color(0.55f, 0.62f, 0.73f, 1f);
    private final Color white = new Color(0.92f, 0.95f, 1f, 1f);

    private final Rectangle backButton = new Rectangle();
    private boolean disposed;

    private static final int ROW_LIMIT = 7;
    private static final String[][] NO_ROWS = new String[0][];

    private String[][] leaderboard = NO_ROWS;
    private String footer = "LOADING...";
    private Source source = Source.LOCAL;

    public LeaderboardScreen(NeonPulseGame game) {
        this.game = game;

        shape = new ShapeRenderer();
        batch = new SpriteBatch();

        titleFont = Fonts.get(3.2f);

        headerFont = Fonts.get(0.95f);

        normalFont = Fonts.get(1.15f);

        smallFont = Fonts.get(0.85f);

        layout = new GlyphLayout();

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.ESCAPE ||
                        keycode == Input.Keys.BACK) {
                    goBack();
                    return true;
                }
                return false;
            }

            @Override
            public boolean touchDown(int screenX, int screenY,
                                     int pointer, int button) {
                com.badlogic.gdx.math.Vector3 touch = ScreenViewport.unproject(screenX, screenY);
                float x = touch.x;
                float y = touch.y;

                if (backButton.contains(x, y)) {
                    goBack();
                    return true;
                }

                return false;
            }
        });

        loadBoard();
    }

    @Override
    public void render(float delta) {

        Gdx.gl.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());

        Gdx.gl.glClearColor(
                background.r,
                background.g,
                background.b,
                background.a
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        ScreenViewport.apply(shape, batch);

        drawBackground();
        drawHeader();
        drawTable();
        drawBackButton();
        drawFooter();
    }

    private void drawBackground() {
        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        shape.begin(ShapeRenderer.ShapeType.Line);
        shape.setColor(0.09f, 0.16f, 0.25f, 1f);

        for (int x = 0; x < width; x += 52) {
            shape.line(x, 0, x, height);
        }

        for (int y = 0; y < height; y += 52) {
            shape.line(0, y, width, y);
        }

        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(0.04f, 0.35f, 0.45f, 1f);
        shape.circle(width - 55, height - 55, 65);

        shape.setColor(0.22f, 0.08f, 0.42f, 1f);
        shape.circle(55, 65, 75);

        shape.end();
    }

    private void drawHeader() {
        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        batch.begin();

        titleFont.setColor(white);
        layout.setText(titleFont, "LEADERBOARD");

        titleFont.draw(
                batch,
                "LEADERBOARD",
                (width - layout.width) / 2f,
                height - 72
        );

        headerFont.setColor(cyan);
        String subtitle = "GLOBAL PLAYER RANKING";
        layout.setText(headerFont, subtitle);

        headerFont.draw(
                batch,
                subtitle,
                (width - layout.width) / 2f,
                height - 108
        );

        batch.end();

        shape.begin(ShapeRenderer.ShapeType.Filled);
        shape.setColor(cyan);
        shape.rect(width * 0.25f, height - 128, width * 0.5f, 2);
        shape.end();
    }

    private void drawTable() {
        float width = ScreenViewport.WIDTH;
        float height = ScreenViewport.HEIGHT;

        float tableWidth = Math.min(900, width * 0.82f);
        float tableX = (width - tableWidth) / 2f;
        float tableTop = height - 155;

        float headerHeight = 48;
        float rowHeight = 54;
        float tableHeight = headerHeight + leaderboard.length * rowHeight;
        float tableBottom = tableTop - tableHeight;

        // Main table panel
        shape.begin(ShapeRenderer.ShapeType.Filled);

        shape.setColor(panelColor);
        shape.rect(tableX, tableBottom, tableWidth, tableHeight);

        // Header background
        shape.setColor(0.08f, 0.12f, 0.21f, 1f);
        shape.rect(
                tableX,
                tableTop - headerHeight,
                tableWidth,
                headerHeight
        );

        // Subtle podium highlights
        for (int i = 0; i < Math.min(3, leaderboard.length); i++) {
            float rowY = tableTop - headerHeight - ((i + 1) * rowHeight);

            if (i == 0) {
                shape.setColor(0.32f, 0.24f, 0.09f, 1f);
            } else if (i == 1) {
                shape.setColor(0.17f, 0.20f, 0.27f, 1f);
            } else {
                shape.setColor(0.25f, 0.15f, 0.10f, 1f);
            }

            shape.rect(tableX, rowY, tableWidth, rowHeight);
        }

        shape.end();

        // Table borders and row separators
        shape.begin(ShapeRenderer.ShapeType.Line);

        shape.setColor(0.16f, 0.27f, 0.39f, 1f);
        shape.rect(tableX, tableBottom, tableWidth, tableHeight);

        for (int i = 0; i <= leaderboard.length; i++) {
            float y = tableTop - headerHeight - (i * rowHeight);

            shape.line(
                    tableX,
                    y,
                    tableX + tableWidth,
                    y
            );
        }

        shape.end();

        drawTableText(tableX, tableTop, tableWidth, headerHeight, rowHeight);
    }

    private void drawTableText(float tableX, float tableTop,
                               float tableWidth, float headerHeight,
                               float rowHeight) {

        batch.begin();

        headerFont.setColor(cyan);

        headerFont.draw(batch, "RANK", tableX + 28, tableTop - 30);
        headerFont.draw(batch, "PLAYER", tableX + 125, tableTop - 30);

        headerFont.draw(
                batch,
                "TOTAL SCORE",
                tableX + tableWidth - 260,
                tableTop - 30
        );

        headerFont.draw(
                batch,
                "BEST COMBO",
                tableX + tableWidth - 125,
                tableTop - 30
        );

        for (int i = 0; i < leaderboard.length; i++) {
            float textY = tableTop - headerHeight - (i * rowHeight) - 35;

            if (i == 0) {
                normalFont.setColor(new Color(1f, 0.79f, 0.28f, 1f));
            } else if (i == 1) {
                normalFont.setColor(new Color(0.82f, 0.87f, 0.96f, 1f));
            } else if (i == 2) {
                normalFont.setColor(new Color(1f, 0.62f, 0.38f, 1f));
            } else {
                normalFont.setColor(white);
            }

            normalFont.draw(batch, leaderboard[i][0], tableX + 28, textY);
            normalFont.draw(batch, leaderboard[i][1], tableX + 125, textY);

            normalFont.setColor(cyan);
            normalFont.draw(
                    batch,
                    leaderboard[i][2],
                    tableX + tableWidth - 260,
                    textY
            );

            normalFont.setColor(purple);
            normalFont.draw(
                    batch,
                    leaderboard[i][3],
                    tableX + tableWidth - 125,
                    textY
            );
        }

        batch.end();
    }

    private void drawBackButton() {
        backButton.set(45, 35, 150, 48);

        shape.begin(ShapeRenderer.ShapeType.Filled);
        shape.setColor(0.07f, 0.10f, 0.18f, 1f);
        shape.rect(
                backButton.x,
                backButton.y,
                backButton.width,
                backButton.height
        );
        shape.end();

        shape.begin(ShapeRenderer.ShapeType.Line);
        shape.setColor(cyan);
        shape.rect(
                backButton.x,
                backButton.y,
                backButton.width,
                backButton.height
        );
        shape.end();

        batch.begin();

        normalFont.setColor(white);
        normalFont.draw(
                batch,
                "< BACK",
                backButton.x + 38,
                backButton.y + 31
        );

        batch.end();
    }

    private void drawFooter() {
        float width = ScreenViewport.WIDTH;

        batch.begin();

        smallFont.setColor(source == Source.LIVE ? cyan : muted);

        layout.setText(smallFont, footer);

        smallFont.draw(
                batch,
                footer,
                (width - layout.width) / 2f,
                55
        );

        batch.end();
    }

    private void loadBoard() {
        CompletableFuture.supplyAsync(this::fetchBoard).whenComplete((loaded, failure) -> {
            if (failure != null) {
                return;
            }
            Gdx.app.postRunnable(() -> {
                if (disposed) {
                    return;
                }
                leaderboard = loaded.rows();
                source = loaded.source();
                footer = loaded.footer();
            });
        });
    }

    /** Backend scores when connected, the local SQLite store otherwise. */
    private Board fetchBoard() {
        if (game.isBackendConnected()) {
            try {
                List<LeaderboardRow> online = game.activeScores().getLeaderboard(ROW_LIMIT);
                return board(online, Source.LIVE, "LIVE  |  GLOBAL SCORES FROM BACKEND");
            } catch (RuntimeException ignored) {
                // Backend unreachable or session expired: show this device's scores.
            }
        }
        try {
            return board(game.scores().getLeaderboard(ROW_LIMIT), Source.LOCAL,
                    "LOCAL SCORES  |  SAVED ON THIS DEVICE");
        } catch (RuntimeException ignored) {
            return new Board(NO_ROWS, Source.LOCAL, "SCORES UNAVAILABLE");
        }
    }

    private static Board board(List<LeaderboardRow> entries, Source source, String footer) {
        if (entries.isEmpty()) {
            return new Board(NO_ROWS, source, "NO SCORES YET  |  FINISH A RUN TO APPEAR HERE");
        }
        return new Board(toRows(entries), source, footer);
    }

    private static String[][] toRows(List<LeaderboardRow> entries) {
        String[][] rows = new String[entries.size()][];
        for (int i = 0; i < entries.size(); i++) {
            LeaderboardRow entry = entries.get(i);
            rows[i] = new String[] {
                    String.format("%02d", entry.rank()),
                    displayName(entry.username()),
                    String.format("%,d", entry.score()),
                    "--"
            };
        }
        return rows;
    }

    private static String displayName(String username) {
        if (username == null || username.isBlank()) {
            return "UNKNOWN";
        }
        return username.length() <= 24 ? username : username.substring(0, 21) + "...";
    }

    private enum Source {
        LOCAL,
        LIVE
    }

    private record Board(String[][] rows, Source source, String footer) {
    }

    private void goBack() {
        game.setScreen(new MainMenuScreen(game));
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

        if (shape != null) shape.dispose();
        if (batch != null) batch.dispose();
    }
}
