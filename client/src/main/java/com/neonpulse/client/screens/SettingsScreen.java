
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
import com.badlogic.gdx.math.Vector2;
import com.neonpulse.client.NeonPulseGame;
import com.neonpulse.client.backend.BackendUrlSettings;
import com.neonpulse.client.settings.GameSettings;
import com.neonpulse.client.systems.AudioManager;
import com.neonpulse.client.ui.GameViewport;

import java.io.IOException;

public class SettingsScreen extends ScreenAdapter {

    private final NeonPulseGame game;
    private final GameSettings settings;

    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private BitmapFont font;
    private GlyphLayout layout;

    private final AudioManager audio = AudioManager.getInstance();

    private float time = 0f;

    private float width;
    private float height;

    private float panelX;
    private float panelY;
    private float panelWidth;
    private float panelHeight;

    private float musicSliderX;
    private float sfxSliderX;
    private float offsetSliderX;

    private float sliderWidth = 300f;

    private float musicSliderY;
    private float sfxSliderY;
    private float offsetSliderY;

    private float beatToggleX;
    private float beatToggleY;

    private float backX;
    private float backY;

    private float urlFieldX;
    private float urlFieldY;
    private float urlFieldWidth;
    private float urlFieldHeight;

    private float saveButtonX;
    private float saveButtonY;
    private float saveButtonWidth;
    private float saveButtonHeight;

    private String backendUrlText = "";
    private boolean editingBackendUrl = false;
    private boolean backendUrlSelected = false;
    private long lastTypedAt = Long.MIN_VALUE / 2;
    private String backendStatus = "";
    private Color backendStatusColor = Color.LIGHT_GRAY;

    private boolean draggingMusic = false;
    private boolean draggingSfx = false;
    private boolean draggingOffset = false;

    private final Color background =
            new Color(0.018f, 0.018f, 0.055f, 1f);

    private final Color cyan =
            new Color(0f, 0.85f, 1f, 1f);

    private final Color purple =
            new Color(0.55f, 0.2f, 1f, 1f);

    private final Color pink =
            new Color(1f, 0.15f, 0.48f, 1f);

    private final Color muted =
            new Color(0.45f, 0.45f, 0.55f, 1f);

    private final Color success =
            new Color(0.35f, 1f, 0.55f, 1f);

    public SettingsScreen(NeonPulseGame game) {
        this.game = game;
        this.settings = game.settings();
    }

    @Override
    public void show() {

        backendUrlText = game.backendUrl();

        shapes = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        layout = new GlyphLayout();

        updateLayout();

        Gdx.input.setInputProcessor(new InputAdapter() {

            @Override
            public boolean keyDown(int keycode) {

                if (keycode == Input.Keys.ESCAPE) {
                    goBack();
                    return true;
                }

                if (editingBackendUrl) {
                    boolean pasteKey = (keycode == Input.Keys.V
                            && (Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
                            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT)))
                            || (keycode == Input.Keys.INSERT
                            && (Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT)));

                    if (pasteKey) {
                        insertText(Gdx.app.getClipboard().getContents());
                        return true;
                    }

                    if (keycode == Input.Keys.BACKSPACE) {
                        if (backendUrlSelected) {
                            backendUrlText = "";
                            backendUrlSelected = false;
                        } else if (!backendUrlText.isEmpty()) {
                            backendUrlText = backendUrlText.substring(
                                    0,
                                    backendUrlText.length() - 1
                            );
                        }
                        return true;
                    }

                    if (keycode == Input.Keys.ENTER) {
                        // A paste through the X selection can end with a
                        // newline, which arrives as Enter; ignore Enter
                        // that immediately follows typed characters.
                        if (System.nanoTime() - lastTypedAt
                                >= 50_000_000L) {
                            saveBackendUrl();
                        }
                        return true;
                    }
                }

                return false;
            }

            @Override
            public boolean keyTyped(char character) {

                if (!editingBackendUrl
                        || character < 32
                        || character == 127) {
                    return false;
                }

                insertText(String.valueOf(character));

                return true;
            }

            @Override
            public boolean touchDown(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {

                Vector2 point = GameViewport.unproject(screenX, screenY);
                float x = point.x;
                float y = point.y;

                if (inside(
                        x, y,
                        backX, backY,
                        180, 48
                )) {
                    goBack();
                    return true;
                }

                if (inside(
                        x, y,
                        beatToggleX, beatToggleY,
                        70, 32
                )) {
                    settings.setBeatGuide(!settings.beatGuide());
                    saveSettings();
                    return true;
                }

                if (inside(
                        x, y,
                        urlFieldX, urlFieldY,
                        urlFieldWidth, urlFieldHeight
                )) {
                    editingBackendUrl = true;
                    backendUrlSelected = true;
                    return true;
                }

                if (inside(
                        x, y,
                        saveButtonX, saveButtonY,
                        saveButtonWidth, saveButtonHeight
                )) {
                    saveBackendUrl();
                    return true;
                }

                if (insideSlider(x, y, musicSliderY)) {
                    draggingMusic = true;
                    updateSlider(x, "music");
                    return true;
                }

                if (insideSlider(x, y, sfxSliderY)) {
                    draggingSfx = true;
                    updateSlider(x, "sfx");
                    return true;
                }

                if (insideSlider(x, y, offsetSliderY)) {
                    draggingOffset = true;
                    updateSlider(x, "offset");
                    return true;
                }

                return false;
            }

            @Override
            public boolean touchDragged(
                    int screenX,
                    int screenY,
                    int pointer
            ) {

                float x = GameViewport.unproject(screenX, screenY).x;

                if (draggingMusic) {
                    updateSlider(x, "music");
                    return true;
                }

                if (draggingSfx) {
                    updateSlider(x, "sfx");
                    return true;
                }

                if (draggingOffset) {
                    updateSlider(x, "offset");
                    return true;
                }

                return false;
            }

            @Override
            public boolean touchUp(
                    int screenX,
                    int screenY,
                    int pointer,
                    int button
            ) {

                draggingMusic = false;
                draggingSfx = false;
                draggingOffset = false;

                saveSettings();

                return true;
            }
        });
    }

    private void updateLayout() {

        width = GameViewport.WIDTH;
        height = GameViewport.HEIGHT;

        panelWidth = Math.min(620f, width - 50f);
        panelHeight = Math.min(680f, height - 40f);

        panelX = (width - panelWidth) / 2f;
        panelY = (height - panelHeight) / 2f;

        musicSliderX = panelX + 75;
        sfxSliderX = panelX + 75;
        offsetSliderX = panelX + 75;

        musicSliderY = panelY + panelHeight - 220;
        sfxSliderY = panelY + panelHeight - 315;
        offsetSliderY = panelY + panelHeight - 410;

        urlFieldX = panelX + 75;
        urlFieldY = offsetSliderY - 100;
        urlFieldWidth = 330;
        urlFieldHeight = 34;

        saveButtonX = urlFieldX + urlFieldWidth + 15;
        saveButtonY = urlFieldY;
        saveButtonWidth = 100;
        saveButtonHeight = urlFieldHeight;

        beatToggleX = panelX + panelWidth - 150;
        beatToggleY = panelY + 90;

        backX = panelX + (panelWidth - 180) / 2f;
        backY = panelY + 25;
    }

    private boolean inside(
            float x,
            float y,
            float bx,
            float by,
            float bw,
            float bh
    ) {

        return x >= bx && x <= bx + bw
                && y >= by && y <= by + bh;
    }

    private boolean insideSlider(float x, float y, float sliderY) {

        return x >= musicSliderX - 15
                && x <= musicSliderX + sliderWidth + 15
                && y >= sliderY - 20
                && y <= sliderY + 20;
    }

    private void updateSlider(float x, String type) {

        float value = Math.max(
                0f,
                Math.min(1f, (x - musicSliderX) / sliderWidth)
        );

        switch (type) {

            case "music":
                settings.setMusicVolume(value);
                audio.setMusicVolume(value);
                break;

            case "sfx":
                settings.setSfxVolume(value);
                audio.setSfxVolume(value);
                break;

            case "offset":
                settings.setRhythmOffset(-100f + value * 200f);
                break;
        }
    }

    @Override
    public void resize(int width, int height) {
        GameViewport.update(width, height);
        GameViewport.apply();
        shapes.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());
    }

    @Override
    public void render(float delta) {

        GameViewport.apply();
        shapes.setProjectionMatrix(GameViewport.projection());
        batch.setProjectionMatrix(GameViewport.projection());

        time += delta;

        updateLayout();

        Gdx.gl.glClearColor(
                background.r,
                background.g,
                background.b,
                background.a
        );

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        drawBackground();
        drawPanel();
        drawHeader();
        drawAudioSettings();
        drawNetworkSettings();
        drawGameplaySettings();
        drawBackButton();
    }

    private void drawBackground() {

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(0.12f, 0.08f, 0.25f, 0.5f);

        for (int x = 0; x < width; x += 55) {
            shapes.line(x, 0, x, height);
        }

        for (int y = 0; y < height; y += 55) {
            shapes.line(0, y, width, y);
        }

        float pulse = 0.5f +
                0.5f * (float) Math.sin(time * 2.5f);

        shapes.setColor(
                cyan.r,
                cyan.g,
                cyan.b,
                0.3f + pulse * 0.7f
        );

        shapes.rectLine(0, 70, width, 70, 2);

        shapes.end();
    }

    private void drawPanel() {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.055f, 0.045f, 0.13f, 1f);

        shapes.rect(
                panelX,
                panelY,
                panelWidth,
                panelHeight
        );

        shapes.setColor(0.12f, 0.08f, 0.25f, 1f);

        shapes.rect(
                panelX + 15,
                panelY + 15,
                panelWidth - 30,
                panelHeight - 30
        );

        shapes.setColor(cyan);

        shapes.rect(
                panelX,
                panelY + panelHeight - 3,
                panelWidth,
                3
        );

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(0.25f, 0.2f, 0.45f, 1f);

        shapes.rect(
                panelX + 15,
                panelY + 15,
                panelWidth - 30,
                panelHeight - 30
        );

        shapes.end();
    }

    private void drawHeader() {

        batch.begin();

        font.getData().setScale(2.7f);
        font.setColor(cyan);

        drawCentered(
                "SETTINGS",
                panelY + panelHeight - 85
        );

        font.getData().setScale(0.9f);
        font.setColor(Color.LIGHT_GRAY);

        drawCentered(
                "CUSTOMIZE YOUR EXPERIENCE",
                panelY + panelHeight - 115
        );

        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(purple);

        shapes.line(
                panelX + 40,
                panelY + panelHeight - 140,
                panelX + panelWidth - 40,
                panelY + panelHeight - 140
        );

        shapes.end();
    }

    private void drawAudioSettings() {

        batch.begin();

        font.getData().setScale(1.3f);
        font.setColor(pink);

        font.draw(
                batch,
                "AUDIO",
                musicSliderX,
                musicSliderY + 65
        );

        font.setColor(Color.WHITE);
        font.getData().setScale(1.05f);

        font.draw(
                batch,
                "Music Volume",
                musicSliderX,
                musicSliderY + 32
        );

        font.draw(
                batch,
                "Sound Effects",
                sfxSliderX,
                sfxSliderY + 32
        );

        font.getData().setScale(0.95f);
        font.setColor(Color.LIGHT_GRAY);

        font.draw(
                batch,
                "RHYTHM OFFSET",
                offsetSliderX,
                offsetSliderY + 50
        );

        font.getData().setScale(0.9f);
        font.setColor(cyan);

        String offsetText =
                String.format("%+.0f ms", settings.rhythmOffset());

        font.draw(
                batch,
                offsetText,
                offsetSliderX + sliderWidth + 15,
                offsetSliderY + 5
        );

        batch.end();

        drawSlider(musicSliderX, musicSliderY, audio.getMusicVolume(), cyan, true);

        drawSlider(sfxSliderX, sfxSliderY, audio.getSfxVolume(), pink, true);

        float offsetValue = (settings.rhythmOffset() + 100f) / 200f;

        drawSlider(offsetSliderX, offsetSliderY, offsetValue, purple, false);
    }

    private void drawSlider(
            float x,
            float y,
            float value,
            Color accent,
            boolean showPercentage
    ) {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        // Slider track
        shapes.setColor(0.2f, 0.16f, 0.3f, 1f);

        shapes.rect(
                x,
                y,
                sliderWidth,
                7
        );

        // Filled track
        shapes.setColor(accent);

        shapes.rect(
                x,
                y,
                sliderWidth * value,
                7
        );

        // Slider knob
        float knobX = x + sliderWidth * value;

        shapes.circle(
                knobX,
                y + 3.5f,
                10
        );

        shapes.end();

        if (!showPercentage) {
            return;
        }

        batch.begin();

        font.getData().setScale(0.85f);
        font.setColor(Color.LIGHT_GRAY);

        String percentage = String.format(
                "%.0f%%",
                value * 100f
        );

        font.draw(
                batch,
                percentage,
                x + sliderWidth + 18,
                y + 6
        );

        batch.end();
    }

    private void drawGameplaySettings() {

        batch.begin();

        font.getData().setScale(1.15f);
        font.setColor(pink);

        font.draw(
                batch,
                "GAMEPLAY",
                musicSliderX,
                urlFieldY - 34
        );

        font.getData().setScale(1f);
        font.setColor(Color.WHITE);

        font.draw(
                batch,
                "Beat Guide",
                musicSliderX,
                beatToggleY + 20
        );

        font.getData().setScale(0.8f);
        font.setColor(Color.LIGHT_GRAY);

        font.draw(
                batch,
                "Show visual rhythm indicators",
                musicSliderX,
                beatToggleY - 5
        );

        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(
                settings.beatGuide() ? cyan : Color.DARK_GRAY
        );

        shapes.rect(
                beatToggleX,
                beatToggleY,
                70,
                32
        );

        shapes.setColor(
                settings.beatGuide() ? purple : Color.GRAY
        );

        float knobX = settings.beatGuide()
                ? beatToggleX + 52
                : beatToggleX + 18;

        shapes.circle(
                knobX,
                beatToggleY + 16,
                11
        );

        shapes.end();
    }

    private void drawNetworkSettings() {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.07f, 0.06f, 0.14f, 1f);

        shapes.rect(
                urlFieldX,
                urlFieldY,
                urlFieldWidth,
                urlFieldHeight
        );

        shapes.setColor(0.15f, 0.08f, 0.3f, 1f);

        shapes.rect(
                saveButtonX,
                saveButtonY,
                saveButtonWidth,
                saveButtonHeight
        );

        shapes.setColor(cyan);

        shapes.rect(
                saveButtonX,
                saveButtonY + saveButtonHeight - 3,
                saveButtonWidth,
                3
        );

        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);

        shapes.setColor(editingBackendUrl ? cyan : muted);

        shapes.rect(
                urlFieldX,
                urlFieldY,
                urlFieldWidth,
                urlFieldHeight
        );

        shapes.setColor(cyan);

        shapes.rect(
                saveButtonX,
                saveButtonY,
                saveButtonWidth,
                saveButtonHeight
        );

        shapes.end();

        batch.begin();

        font.getData().setScale(1.15f);
        font.setColor(pink);

        font.draw(
                batch,
                "NETWORK",
                urlFieldX,
                urlFieldY + 56
        );

        if (!backendStatus.isEmpty()) {
            font.getData().setScale(0.85f);
            font.setColor(backendStatusColor);
            layout.setText(font, backendStatus);
            font.draw(
                    batch,
                    backendStatus,
                    panelX + panelWidth - 75 - layout.width,
                    urlFieldY + 56
            );
        }

        if (backendUrlText.isEmpty()) {
            font.getData().setScale(1f);
            font.setColor(Color.LIGHT_GRAY);

            font.draw(
                    batch,
                    "Backend URL",
                    urlFieldX + 9,
                    urlFieldY + 24
            );
        }

        font.getData().setScale(0.9f);
        font.setColor(
                backendUrlSelected ? cyan
                        : editingBackendUrl ? Color.WHITE
                        : Color.LIGHT_GRAY
        );

        layout.setText(font, backendUrlText);

        float textX = urlFieldX + 9;
        float overflow = layout.width - (urlFieldWidth - 18);
        if (overflow > 0) {
            textX -= overflow;
        }

        font.draw(
                batch,
                backendUrlText,
                textX,
                urlFieldY + 23
        );

        if (editingBackendUrl
                && ((int) (time * 2)) % 2 == 0) {
            font.setColor(cyan);
            font.draw(
                    batch,
                    "|",
                    textX + layout.width + 2,
                    urlFieldY + 23
            );
        }

        font.getData().setScale(1f);
        font.setColor(Color.WHITE);

        layout.setText(font, "SAVE");

        font.draw(
                batch,
                "SAVE",
                saveButtonX + (saveButtonWidth - layout.width) / 2f,
                saveButtonY + saveButtonHeight / 2f + 5
        );

        batch.end();
    }

    private void insertText(String text) {

        String cleaned = BackendUrlSettings.sanitize(text);

        if (cleaned.isEmpty()) {
            return;
        }

        if (backendUrlSelected) {
            backendUrlText = "";
            backendUrlSelected = false;
        }

        int room = 120 - backendUrlText.length();

        if (room > 0) {
            backendUrlText += cleaned.length() <= room
                    ? cleaned
                    : cleaned.substring(0, room);
        }

        lastTypedAt = System.nanoTime();
    }

    private void saveBackendUrl() {

        NeonPulseGame.BackendUrlResult result =
                game.saveBackendUrl(backendUrlText);

        backendUrlText = game.backendUrl();

        switch (result) {

            case CONNECTED -> {
                editingBackendUrl = false;
                backendUrlSelected = false;
                backendStatus = "CONNECTED";
                backendStatusColor = success;
                Gdx.app.postRunnable(game::showAccount);
            }

            case UNREACHABLE -> {
                backendStatus = "UNREACHABLE";
                backendStatusColor = pink;
            }

            case INVALID -> {
                backendStatus = "INVALID URL";
                backendStatusColor = pink;
            }

            case SAVE_FAILED -> {
                backendStatus = "SAVE FAILED";
                backendStatusColor = pink;
            }
        }
    }

    private void drawBackButton() {

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(0.15f, 0.08f, 0.3f, 1f);

        shapes.rect(
                backX,
                backY,
                180,
                48
        );

        shapes.setColor(cyan);

        shapes.rect(
                backX,
                backY + 45,
                180,
                3
        );

        shapes.end();

        batch.begin();

        font.getData().setScale(1.1f);
        font.setColor(Color.WHITE);

        drawCentered(
                "BACK",
                backY + 31,
                backX + 90
        );

        batch.end();
    }

    private void drawCentered(
            String text,
            float y
    ) {

        layout.setText(font, text);

        font.draw(
                batch,
                text,
                (width - layout.width) / 2f,
                y
        );
    }

    private void drawCentered(
            String text,
            float y,
            float centerX
    ) {

        layout.setText(font, text);

        font.draw(
                batch,
                text,
                centerX - layout.width / 2f,
                y
        );
    }

    private void goBack() {

        game.setScreen(new MainMenuScreen(game));
    }

    private void saveSettings() {
        try {
            settings.save();
        } catch (IOException e) {
            Gdx.app.error("SettingsScreen", "Could not save settings", e);
        }
    }

    @Override
    public void dispose() {

        saveSettings();

        if (shapes != null) shapes.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
    }
}
