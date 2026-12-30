package de.solarclean.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import de.solarclean.core.World;

/** Die Vogelperspektive: ein Bild des ganzen Parks, ein Bildpunkt pro Panel. */
final class MapView implements Disposable {
    /** Bis zu so vielen schmutzigen Strängen wird jeder einzeln markiert. */
    static final int MARKER_LIMIT = 300;
    private static final int PIXELS_X = World.STRING_LENGTH + 1, PIXELS_Z = 3;

    private Pixmap pixmap;
    private Texture texture;
    private final int[] markers = new int[MARKER_LIMIT];
    private int dirtyStrings;

    Texture texture() { return texture; }
    int dirtyStrings() { return dirtyStrings; }
    int marker(int i) { return markers[i]; }
    int markerCount() { return dirtyStrings <= MARKER_LIMIT ? dirtyStrings : 0; }

    static int rows(World world) {
        return (world.stringCount() + world.columns() - 1) / world.columns();
    }

    /** Ausdehnung des Parks in Metern (Breite, Tiefe). Die linke obere Ecke liegt bei minus der Hälfte. */
    static float width(World world) { return world.columns() * World.STRING_PITCH; }
    static float depth(World world) { return rows(world) * World.ROW_PITCH; }

    void refresh(World world) {
        int w = world.columns() * PIXELS_X, h = rows(world) * PIXELS_Z;
        if (pixmap == null || pixmap.getWidth() != w || pixmap.getHeight() != h) {
            dispose();
            pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
            pixmap.setBlending(Pixmap.Blending.None);
        }
        int ground = Color.rgba8888(0.10f, 0.20f, 0.12f, 1);
        int clean = Color.rgba8888(0.16f, 0.36f, 0.62f, 1);
        int dirty = Color.rgba8888(1.0f, 0.62f, 0.12f, 1);
        pixmap.setColor(ground);
        pixmap.fill();
        dirtyStrings = 0;
        for (int s = 0; s < world.stringCount(); s++) {
            int column = s % world.columns(), row = s / world.columns();
            for (int k = 0; k < World.STRING_LENGTH; k++) {
                int color = world.dirt(s * World.STRING_LENGTH + k) > 0 ? dirty : clean;
                int x = column * PIXELS_X + k, y = row * PIXELS_Z;
                pixmap.drawPixel(x, y, color);
                pixmap.drawPixel(x, y + 1, color);
            }
            if (!world.stringClean(s)) {
                if (dirtyStrings < MARKER_LIMIT) markers[dirtyStrings] = s;
                dirtyStrings++;
            }
        }
        if (texture == null) {
            texture = new Texture(pixmap);
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        } else {
            texture.draw(pixmap, 0, 0);
        }
    }

    @Override
    public void dispose() {
        if (texture != null) texture.dispose();
        if (pixmap != null) pixmap.dispose();
        texture = null;
        pixmap = null;
    }
}
