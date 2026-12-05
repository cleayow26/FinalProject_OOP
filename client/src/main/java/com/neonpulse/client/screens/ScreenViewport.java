package com.neonpulse.client.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;

/** Shared 16:9 virtual coordinate system for all menu/result screens. */
public final class ScreenViewport {
    public static final float WIDTH = 1280f;
    public static final float HEIGHT = 720f;

    private static final OrthographicCamera CAMERA = new OrthographicCamera();
    private static final FitViewport VIEWPORT = new FitViewport(WIDTH, HEIGHT, CAMERA);
    private static final Vector3 TOUCH = new Vector3();

    private ScreenViewport() { }

    public static void apply(ShapeRenderer shapes, SpriteBatch batch) {
        VIEWPORT.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        VIEWPORT.apply();
        CAMERA.update();
        if (shapes != null) shapes.setProjectionMatrix(CAMERA.combined);
        if (batch != null) batch.setProjectionMatrix(CAMERA.combined);
    }

    public static Vector3 unproject(int screenX, int screenY) {
        VIEWPORT.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        TOUCH.set(screenX, screenY, 0f);
        return VIEWPORT.unproject(TOUCH);
    }
}
