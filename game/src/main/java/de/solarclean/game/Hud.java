package de.solarclean.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayList;
import java.util.List;

/** Einfache Oberfläche: Kästen, Text und anklickbare Zeilen. Ursprung unten links. */
final class Hud implements Disposable {
    private record Box(float x, float y, float w, float h, Color color) { }
    private record Label(float x, float y, float scale, Color color, String text) { }
    private record Button(float x, float y, float w, float h, Runnable action) { }

    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final BitmapFont font = new BitmapFont();
    private final List<Box> boxes = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();

    Hud() {
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        font.setUseIntegerPositions(false);
    }

    void begin() {
        boxes.clear();
        labels.clear();
        buttons.clear();
    }

    void box(float x, float y, float w, float h, Color color) {
        boxes.add(new Box(x, y, w, h, color));
    }

    /** y ist die Oberkante der Schrift. */
    void text(float x, float y, float scale, Color color, String text) {
        labels.add(new Label(x, y, scale, color, text));
    }

    void button(float x, float y, float w, float h, Color color, Runnable action) {
        box(x, y, w, h, color);
        buttons.add(new Button(x, y, w, h, action));
    }

    /** @return true, wenn der Klick auf der Oberfläche gelandet ist */
    boolean click(float x, float y) {
        for (Button b : buttons) {
            if (x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h) {
                b.action.run();
                return true;
            }
        }
        return false;
    }

    boolean covers(float x, float y) {
        for (Box b : boxes) {
            if (x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h) return true;
        }
        return false;
    }

    void draw(int width, int height) {
        com.badlogic.gdx.Gdx.gl.glEnable(GL20.GL_BLEND);
        shapes.setProjectionMatrix(new com.badlogic.gdx.math.Matrix4().setToOrtho2D(0, 0, width, height));
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (Box b : boxes) {
            shapes.setColor(b.color);
            shapes.rect(b.x, b.y, b.w, b.h);
        }
        shapes.end();
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        batch.begin();
        for (Label l : labels) {
            font.getData().setScale(l.scale);
            font.setColor(l.color);
            font.draw(batch, l.text, l.x, l.y);
        }
        batch.end();
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapes.dispose();
        font.dispose();
    }
}
