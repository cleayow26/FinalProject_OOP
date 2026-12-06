package com.neonpulse.client.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

abstract class DesktopPanelScreen extends ScreenAdapter {
    private static final Color BACKGROUND = new Color(0.025f, 0.025f, 0.075f, 1f);
    private static final Color PANEL = new Color(0.09f, 0.055f, 0.19f, 1f);
    protected static final Color CYAN = new Color(0f, 0.85f, 1f, 1f);
    protected static final Color INFO = new Color(0.78f, 0.77f, 0.88f, 1f);
    protected static final Color ERROR = new Color(1f, 0.57f, 0.68f, 1f);

    private final List<Actor> focusOrder = new ArrayList<>();
    private final Map<Actor, Runnable> actions = new LinkedHashMap<>();
    private final Vector2 pointer = new Vector2();
    private Cursor.SystemCursor cursor = Cursor.SystemCursor.Arrow;
    private Stage stage;
    private BitmapFont font;
    private Texture pixel;
    private TextureRegionDrawable base;
    protected boolean disposed;

    @Override
    public final void show() {
        stage = new Stage(new FitViewport(800, 540));
        font = new BitmapFont();
        Pixmap color = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        color.setColor(Color.WHITE);
        color.fill();
        pixel = new Texture(color);
        color.dispose();
        base = new TextureRegionDrawable(pixel);

        Table root = new Table();
        root.setFillParent(true);
        stage.addActor(root);
        Table panel = new Table();
        panel.setBackground(fill(PANEL));
        panel.pad(22, 30, 18, 30);
        root.add(panel).width(580);
        Table stripe = new Table();
        stripe.setBackground(fill(CYAN));
        panel.add(stripe).width(520).height(3).padBottom(18).row();

        buildPanel(panel);
        stage.addCaptureListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int key) {
                if (key == Input.Keys.ESCAPE) {
                    event.stop();
                    escape();
                    return true;
                }
                if (key == Input.Keys.TAB) {
                    event.stop();
                    boolean reverse = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)
                            || Gdx.input.isKeyPressed(Input.Keys.SHIFT_RIGHT);
                    cycleFocus(reverse ? -1 : 1);
                    return true;
                }
                Actor selected = stage.getKeyboardFocus();
                if (key == Input.Keys.ENTER || key == Input.Keys.SPACE && !(selected instanceof TextField)) {
                    event.stop();
                    Runnable action = actions.get(selected);
                    if (action != null && canFocus(selected)) {
                        action.run();
                    } else if (key == Input.Keys.ENTER && selected instanceof TextField field && canFocus(field)) {
                        submitField();
                    }
                    return true;
                }
                return false;
            }
        });
        Gdx.input.setInputProcessor(stage);
    }

    protected abstract void buildPanel(Table panel);

    protected abstract void escape();

    protected void submitField() {
    }

    protected final void focus(Actor actor) {
        stage.setKeyboardFocus(actor);
    }

    private void cycleFocus(int direction) {
        int current = focusOrder.indexOf(stage.getKeyboardFocus());
        if (current < 0 && direction < 0) {
            current = 0;
        }
        for (int step = 1; step <= focusOrder.size(); step++) {
            Actor candidate = focusOrder.get(Math.floorMod(current + step * direction, focusOrder.size()));
            if (canFocus(candidate)) {
                focus(candidate);
                return;
            }
        }
    }

    private boolean canFocus(Actor actor) {
        if (actor instanceof TextField field) {
            return !field.isDisabled();
        }
        return actor instanceof TextButton button && !button.isDisabled();
    }

    protected final TextField field(int maxLength) {
        var style = new TextField.TextFieldStyle(font, Color.WHITE, fill(CYAN),
                fill(new Color(0.31f, 0.24f, 0.51f, 1f)), padded(fill(BACKGROUND)));
        style.focusedBackground = padded(fill(new Color(0.15f, 0.16f, 0.31f, 1f)));
        style.disabledFontColor = INFO;
        TextField field = new TextField("", style);
        field.setOnlyFontChars(false);
        field.setTextFieldFilter((input, character) -> !Character.isISOControl(character));
        field.setMaxLength(maxLength);
        field.setFocusTraversal(false);
        focusOrder.add(field);
        return field;
    }

    protected final TextButton button(String text, Runnable action) {
        var style = new TextButton.TextButtonStyle(fill(new Color(0.22f, 0.13f, 0.39f, 1f)),
                fill(new Color(0.12f, 0.48f, 0.50f, 1f)), null, font);
        style.over = fill(new Color(0.35f, 0.23f, 0.55f, 1f));
        style.focused = fill(new Color(0.07f, 0.40f, 0.52f, 1f));
        style.disabled = fill(PANEL);
        style.fontColor = Color.WHITE;
        style.disabledFontColor = INFO;
        TextButton button = new TextButton(text, style);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!button.isDisabled()) {
                    focus(button);
                    action.run();
                }
            }
        });
        focusOrder.add(button);
        actions.put(button, action);
        return button;
    }

    protected final Label label(String text, Color color, float scale) {
        Label label = new Label(text, new Label.LabelStyle(font, color));
        label.setFontScale(scale);
        return label;
    }

    protected final String readable(String text) {
        StringBuilder visible = new StringBuilder();
        text.codePoints().forEach(codePoint -> visible.append(
                codePoint <= Character.MAX_VALUE && !Character.isISOControl(codePoint)
                        && font.getData().hasGlyph((char) codePoint) ? (char) codePoint : '?'));
        return visible.toString();
    }

    private Drawable fill(Color color) {
        return base.tint(color);
    }

    private Drawable padded(Drawable drawable) {
        drawable.setLeftWidth(12);
        drawable.setRightWidth(12);
        drawable.setTopHeight(6);
        drawable.setBottomHeight(6);
        return drawable;
    }

    @Override
    public final void render(float delta) {
        ScreenUtils.clear(BACKGROUND);
        stage.getViewport().apply();
        stage.act(delta);
        stage.draw();
        stage.screenToStageCoordinates(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        Actor actor = stage.hit(pointer.x, pointer.y, true);
        while (actor != null && !(actor instanceof TextField) && !actions.containsKey(actor)) {
            actor = actor.getParent();
        }
        Cursor.SystemCursor next = actor == null ? Cursor.SystemCursor.Arrow
                : !canFocus(actor) ? Cursor.SystemCursor.NotAllowed
                : actor instanceof TextField ? Cursor.SystemCursor.Ibeam : Cursor.SystemCursor.Hand;
        if (next != cursor) {
            cursor = next;
            Gdx.graphics.setSystemCursor(cursor);
        }
    }

    @Override
    public final void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public final void hide() {
        if (Gdx.input.getInputProcessor() == stage) {
            Gdx.input.setInputProcessor(null);
        }
        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
    }

    @Override
    public final void dispose() {
        disposed = true;
        stage.dispose();
        pixel.dispose();
        font.dispose();
    }
}
