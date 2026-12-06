package com.neonpulse.client.ui;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * Design-space viewport shared by every hand-drawn screen.
 *
 * <p>Screens draw in a fixed 1280x720 coordinate system. {@link FitViewport}
 * scales that system uniformly and adds letterbox space when the window has a
 * different aspect ratio, so shapes and text keep their proportions instead of
 * being stretched.</p>
 */
public final class GameViewport {

    public static final float WIDTH = 1280f;
    public static final float HEIGHT = 720f;

    private static final OrthographicCamera CAMERA = new OrthographicCamera();
    private static final FitViewport VIEWPORT =
            new FitViewport(WIDTH, HEIGHT, CAMERA);
    private static final Vector2 POINT = new Vector2();

    private GameViewport() {
    }

    public static void update(int screenWidth, int screenHeight) {
        VIEWPORT.update(screenWidth, screenHeight, true);
    }

    public static void apply() {
        VIEWPORT.apply();
    }

    public static Matrix4 projection() {
        return CAMERA.combined;
    }

    /**
     * Converts a raw window touch/click into the shared design space.
     * The returned vector is reused, so read its values immediately.
     */
    public static Vector2 unproject(int screenX, int screenY) {
        POINT.set(screenX, screenY);
        return VIEWPORT.unproject(POINT);
    }
}
