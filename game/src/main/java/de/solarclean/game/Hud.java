package de.solarclean.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.List;

/**
 * Zeichenfläche der Oberfläche: Kästen, Bilder, Text und Knöpfe in der Reihenfolge ihres Aufrufs.
 * Gerechnet wird in einem festen Maßstab (mindestens 1200 x 720), Ursprung unten links.
 */
final class Hud implements Disposable {
    enum Size {
        SMALL(19, false), NORMAL(23, true), LARGE(32, true), TITLE(84, true);

        final int pixels;
        final boolean bold;

        Size(int pixels, boolean bold) {
            this.pixels = pixels;
            this.bold = bold;
        }
    }

    private record Item(Texture texture, float x, float y, float w, float h, Color color,
                        BitmapFont font, String text, float wrap, int align) { }
    private record Button(float x, float y, float w, float h, Runnable action) { }

    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont[] fonts = new BitmapFont[Size.values().length];
    private final GlyphLayout layout = new GlyphLayout();
    private final Texture white, ring;
    private final List<Item> items = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private float scale, mouseX, mouseY;
    float width = 1280, height = 720;

    Hud() {
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        white = new Texture(pixel);
        pixel.dispose();
        Pixmap circle = new Pixmap(256, 256, Pixmap.Format.RGBA8888);
        circle.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
                float d = (float) Math.hypot(x - 127.5f, y - 127.5f);
                float edge = Math.max(0, Math.min(1, 3 - Math.abs(d - 119)));
                float alpha = d < 119 ? Math.max(edge, 0.14f) : edge;
                circle.drawPixel(x, y, 0xffffff00 | (int) (alpha * 255));
            }
        }
        ring = new Texture(circle);
        ring.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        circle.dispose();
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    /** Schriften in passender Pixelgröße erzeugen, damit sie in jeder Fenstergröße scharf sind. */
    void resize(int screenWidth, int screenHeight) {
        if (screenWidth <= 0 || screenHeight <= 0) return;
        float next = Math.min(screenHeight / 720f, screenWidth / 1200f);
        width = screenWidth / next;
        height = screenHeight / next;
        if (Math.abs(next - scale) < 0.001f) return;
        scale = next;
        for (Size size : Size.values()) {
            FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
                    Gdx.files.classpath(size.bold ? "fonts/DejaVuSans-Bold.ttf" : "fonts/DejaVuSans.ttf"));
            FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
            p.size = Math.max(8, Math.round(size.pixels * scale));
            p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "–—•…„“”’€←↑→↓↖↗↘↙";
            p.minFilter = Texture.TextureFilter.Linear;
            p.magFilter = Texture.TextureFilter.Linear;
            p.shadowOffsetX = p.shadowOffsetY = Math.max(1, Math.round(scale * (size == Size.TITLE ? 4 : 1.5f)));
            p.shadowColor = new Color(0, 0, 0, 0.55f);
            BitmapFont old = fonts[size.ordinal()];
            fonts[size.ordinal()] = generator.generateFont(p);
            generator.dispose();
            fonts[size.ordinal()].setUseIntegerPositions(false);
            fonts[size.ordinal()].getData().setScale(1 / scale);
            if (old != null) old.dispose();
        }
    }

    float toX(int screenX) { return screenX / scale; }
    float toY(int screenY) { return (Gdx.graphics.getHeight() - screenY) / scale; }

    /** @param pointer false: Mauszeiger ist gefangen, nichts hervorheben */
    void begin(boolean pointer) {
        items.clear();
        buttons.clear();
        mouseX = pointer ? toX(Gdx.input.getX()) : -1e6f;
        mouseY = pointer ? toY(Gdx.input.getY()) : -1e6f;
    }

    /** Ring mit leicht gefüllter Mitte (Pinsel im Großformat). */
    void circle(float cx, float cy, float radius, Color color) {
        float half = radius * 128 / 122f;
        items.add(new Item(ring, cx - half, cy - half, half * 2, half * 2, color, null, null, 0, 0));
    }

    void box(float x, float y, float w, float h, Color color) {
        items.add(new Item(white, x, y, w, h, color, null, null, 0, 0));
    }

    /** Kasten mit hellem Rand. */
    void panel(float x, float y, float w, float h, Color fill, Color edge) {
        box(x, y, w, h, edge);
        box(x + 2, y + 2, w - 4, h - 4, fill);
    }

    void image(Texture texture, float x, float y, float w, float h) {
        items.add(new Item(texture, x, y, w, h, Color.WHITE, null, null, 0, 0));
    }

    /** y ist die Oberkante der Schrift. */
    void text(float x, float y, Size size, Color color, String text) {
        items.add(new Item(null, x, y, 0, 0, color, fonts[size.ordinal()], text, 0, Align.left));
    }

    void center(float x, float y, Size size, Color color, String text) {
        items.add(new Item(null, x, y, 0, 0, color, fonts[size.ordinal()], text, 0, Align.center));
    }

    /** Umbrochener Text. @return benötigte Höhe */
    float wrapped(float x, float y, float w, Size size, Color color, String text) {
        BitmapFont font = fonts[size.ordinal()];
        layout.setText(font, text, color, w, Align.left, true);
        items.add(new Item(null, x, y, 0, 0, color, font, text, w, Align.left));
        return layout.height;
    }

    float textWidth(Size size, String text) {
        layout.setText(fonts[size.ordinal()], text);
        return layout.width;
    }

    /** Höhe eines umbrochenen Textes, ohne ihn zu zeichnen. */
    float measure(float w, Size size, String text) {
        layout.setText(fonts[size.ordinal()], text, Color.WHITE, w, Align.left, true);
        return layout.height;
    }

    float mouseX() { return toX(Gdx.input.getX()); }
    float mouseY() { return toY(Gdx.input.getY()); }

    boolean hovered(float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    /** Unsichtbare Klickfläche. */
    void area(float x, float y, float w, float h, Runnable action) {
        buttons.add(new Button(x, y, w, h, action));
    }

    /** Knopf mit mittiger Beschriftung; action == null zeigt ihn ausgegraut. */
    void button(float x, float y, float w, float h, String label, Size size, Color color, Runnable action) {
        boolean hover = action != null && hovered(x, y, w, h);
        if (hover) box(x - 2, y - 2, w + 4, h + 4, Color.WHITE);
        box(x, y, w, h, color);
        if (hover) box(x, y, w, h, new Color(1, 1, 1, 0.12f));
        center(x + w / 2, y + h / 2 + size.pixels * 0.37f, size,
                action == null ? new Color(0.65f, 0.68f, 0.72f, 1) : Color.WHITE, label);
        if (action != null) area(x, y, w, h, action);
    }

    /** @return true, wenn der Klick einen Knopf getroffen hat (Koordinaten der Oberfläche) */
    boolean click(float x, float y) {
        for (int i = buttons.size() - 1; i >= 0; i--) {
            Button b = buttons.get(i);
            if (x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h) {
                b.action.run();
                return true;
            }
        }
        return false;
    }

    void draw() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        batch.enableBlending();
        batch.begin();
        for (Item i : items) {
            if (i.text == null) {
                batch.setColor(i.color);
                batch.draw(i.texture, i.x, i.y, i.w, i.h);
            } else {
                BitmapFont font = i.font;
                font.setColor(i.color);
                if (i.wrap > 0) {
                    font.draw(batch, i.text, i.x, i.y, i.wrap, i.align, true);
                } else if (i.align == Align.center) {
                    font.draw(batch, i.text, i.x, i.y, 0, Align.center, false);
                } else {
                    font.draw(batch, i.text, i.x, i.y);
                }
            }
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    @Override
    public void dispose() {
        batch.dispose();
        white.dispose();
        ring.dispose();
        for (BitmapFont font : fonts) font.dispose();
    }
}
