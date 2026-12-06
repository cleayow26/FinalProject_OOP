package com.neonpulse.client.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;

import java.util.HashMap;
import java.util.Map;

/**
 * Generates UI fonts from the bundled TrueType font and caches them by pixel
 * size, so every screen shares one texture per size.
 */
public final class Fonts {

    /** Pixel size of the stock LibGDX font the screens were designed around. */
    public static final int BASE_SIZE = 15;

    private static final String FONT_FILE = "fonts/LiberationSans-Regular.ttf";

    private static final Map<Integer, BitmapFont> CACHE = new HashMap<>();

    private static FreeTypeFontGenerator generator;

    private Fonts() {
    }

    public static BitmapFont get(float scale) {
        return get(Math.max(1, Math.round(BASE_SIZE * scale)));
    }

    public static BitmapFont get(int pixelSize) {
        BitmapFont font = CACHE.get(pixelSize);

        if (font == null) {
            font = generate(pixelSize);
            CACHE.put(pixelSize, font);
        }

        return font;
    }

    private static BitmapFont generate(int pixelSize) {

        if (generator == null) {
            generator = new FreeTypeFontGenerator(
                    Gdx.files.internal(FONT_FILE));
        }

        FreeTypeFontParameter parameter = new FreeTypeFontParameter();
        parameter.size = pixelSize;
        parameter.minFilter = Texture.TextureFilter.Linear;
        parameter.magFilter = Texture.TextureFilter.Linear;

        BitmapFont font = generator.generateFont(parameter);
        font.setUseIntegerPositions(false);

        return font;
    }

    public static void dispose() {

        for (BitmapFont font : CACHE.values()) {
            font.dispose();
        }

        CACHE.clear();

        if (generator != null) {
            generator.dispose();
            generator = null;
        }
    }
}
