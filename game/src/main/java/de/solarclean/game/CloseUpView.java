package de.solarclean.game;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Disposable;
import de.solarclean.core.CloseUp;
import de.solarclean.core.DirtType;
import de.solarclean.core.Game;
import java.nio.ByteBuffer;
import java.util.Random;

/** Ein Panel im Großformat: Bild mit Dreckflecken, Schrubben, Spritzer und Abschluss. */
final class CloseUpView implements Disposable {
    private static final int W = 192, H = 304;
    static final int DROPS = 90;

    private final Pixmap image = new Pixmap(W, H, Pixmap.Format.RGBA8888);
    private final Texture texture = new Texture(image);
    private final float[] glass = new float[W * H * 3];
    private final float[] grain = new float[W * H];
    private final float[] warpX = new float[W * H], warpY = new float[W * H];
    private final Random random = new Random(11);
    /** Spritzer: x, y (je 0 bis 1 im Panel), vx, vy, Restzeit. */
    final float[] drops = new float[DROPS * 5];
    private int nextDrop;

    CloseUp view;
    private float startDirt;
    /** Beim Putzen dieses Panels verdientes Geld. */
    double earned;
    private float doneTimer;
    boolean done;
    /** Geht gerade Dreck ab? (für das Geräusch) */
    boolean removing;

    CloseUpView() {
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        float[][] coarse = new float[2][26 * 40];
        for (float[] c : coarse) {
            for (int i = 0; i < c.length; i++) c[i] = random.nextFloat() - 0.5f;
        }
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int i = y * W + x;
                grain[i] = random.nextFloat();
                warpX[i] = smooth(coarse[0], x / 8f, y / 8f) * 1.6f;
                warpY[i] = smooth(coarse[1], x / 8f, y / 8f) * 1.6f;
                // Sauberes Glas: blauer Verlauf, 6 x 10 Zellen und ein schräger Glanzstreifen.
                float fx = x % 32, fy = y % 30.4f;
                boolean line = fx < 1.5f || fy < 1.5f || x > W - 2 || y > H - 2;
                float shine = Math.max(0, 1 - Math.abs((x + y * 0.55f) - 150) / 34f) * 0.22f
                        + Math.max(0, 1 - Math.abs((x + y * 0.55f) - 215) / 10f) * 0.16f;
                float depth = y / (float) H;
                glass[i * 3] = line ? 0.62f : 0.04f + 0.04f * depth + shine;
                glass[i * 3 + 1] = line ? 0.70f : 0.16f + 0.10f * depth + shine;
                glass[i * 3 + 2] = line ? 0.82f : 0.40f + 0.16f * depth + shine;
            }
        }
    }

    private static float smooth(float[] c, float x, float y) {
        int i = (int) x, j = (int) y;
        float fx = x - i, fy = y - j;
        float top = c[j * 26 + i] * (1 - fx) + c[j * 26 + i + 1] * fx;
        float bottom = c[(j + 1) * 26 + i] * (1 - fx) + c[(j + 1) * 26 + i + 1] * fx;
        return top * (1 - fy) + bottom * fy;
    }

    void start(Game game, CloseUp next) {
        view = next;
        startDirt = game.world().dirt(next.panel());
        earned = 0;
        done = false;
        removing = false;
        doneTimer = 0;
        for (int i = 4; i < drops.length; i += 5) drops[i] = 0;
        paint(game);
    }

    /** Wie viel dieses Panels seit dem Öffnen sauber geworden ist, 0 bis 1. */
    float progress(Game game) {
        return startDirt <= 0 ? 1 : Math.max(0, 1 - game.world().dirt(view.panel()) / startDirt);
    }

    DirtType type(Game game) {
        return game.world().type(view.panel());
    }

    /**
     * @param u,v Mausposition auf dem Panel von links oben, 0 bis 1
     * @return true, wenn die Ansicht geschlossen werden kann
     */
    boolean update(Game game, boolean pressed, float u, float v, float dt) {
        removing = false;
        moveDrops(dt);
        if (done) {
            doneTimer += dt;
            return doneTimer > 1.1f;
        }
        if (pressed && u > -0.15f && u < 1.15f && v > -0.1f && v < 1.1f) {
            double before = game.money();
            removing = game.scrub(view, u, v, dt) > 0;
            earned += game.money() - before;
            if (removing) {
                splash(game, u, v);
                paint(game);
            }
        }
        if (game.world().dirt(view.panel()) <= 0) {
            done = true;
            paint(game);
        }
        return false;
    }

    private void splash(Game game, float u, float v) {
        float spread = game.brush() / CloseUp.WIDTH;
        for (int k = 0; k < 3; k++) {
            int i = nextDrop * 5;
            nextDrop = (nextDrop + 1) % DROPS;
            float angle = random.nextFloat() * 6.283f;
            drops[i] = u + (float) Math.cos(angle) * spread * random.nextFloat();
            drops[i + 1] = v + (float) Math.sin(angle) * spread * 0.6f * random.nextFloat();
            drops[i + 2] = (float) Math.cos(angle) * 0.25f;
            drops[i + 3] = (float) Math.sin(angle) * 0.18f - 0.05f;
            drops[i + 4] = 0.25f + random.nextFloat() * 0.3f;
        }
    }

    private void moveDrops(float dt) {
        for (int i = 0; i < drops.length; i += 5) {
            if (drops[i + 4] <= 0) continue;
            drops[i + 4] -= dt;
            drops[i + 3] += 0.9f * dt;
            drops[i] += drops[i + 2] * dt;
            drops[i + 1] += drops[i + 3] * dt;
        }
    }

    private void paint(Game game) {
        boolean clean = game.world().dirt(view.panel()) <= 0;
        DirtType type = type(game);
        float r, g, b;
        switch (type) {
            case DUST -> { r = 0.80f; g = 0.66f; b = 0.45f; }
            case POLLEN -> { r = 0.92f; g = 0.78f; b = 0.12f; }
            case MUD -> { r = 0.42f; g = 0.26f; b = 0.13f; }
            default -> { r = 0.84f; g = 0.82f; b = 0.76f; }
        }
        ByteBuffer pixels = image.getPixels();
        pixels.clear();
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int i = y * W + x;
                float alpha = 0;
                if (!clean) {
                    float share = sample((x + 0.5f) * CloseUp.COLUMNS / W - 0.5f + warpX[i],
                            (y + 0.5f) * CloseUp.ROWS / H - 0.5f + warpY[i]) / type.hardness;
                    if (share > 0.01f) {
                        alpha = Math.min(1, share * 12) * Math.min(0.97f, 0.42f + 0.5f * share)
                                * (0.85f + 0.3f * grain[i]);
                        alpha = Math.min(1, alpha);
                    }
                }
                float shade = 0.82f + 0.3f * grain[i] + 0.25f * warpX[i] * 0.5f;
                put(pixels, glass[i * 3] * (1 - alpha) + r * shade * alpha);
                put(pixels, glass[i * 3 + 1] * (1 - alpha) + g * shade * alpha);
                put(pixels, glass[i * 3 + 2] * (1 - alpha) + b * shade * alpha);
                pixels.put((byte) 255);
            }
        }
        pixels.flip();
        texture.draw(image, 0, 0);
    }

    private static void put(ByteBuffer pixels, float value) {
        pixels.put((byte) (Math.max(0, Math.min(1, value)) * 255));
    }

    private float sample(float x, float y) {
        x = Math.max(0, Math.min(CloseUp.COLUMNS - 1.001f, x));
        y = Math.max(0, Math.min(CloseUp.ROWS - 1.001f, y));
        int i = (int) x, j = (int) y;
        float fx = x - i, fy = y - j;
        float top = view.cell(i, j) * (1 - fx) + view.cell(i + 1, j) * fx;
        float bottom = view.cell(i, j + 1) * (1 - fx) + view.cell(i + 1, j + 1) * fx;
        return top * (1 - fy) + bottom * fy;
    }

    Texture texture() { return texture; }

    // Lage des großen Panels auf der Oberfläche (Ursprung unten links).
    static float height(Hud hud) { return Math.min(hud.height - 120, 620); }
    static float width(Hud hud) { return height(hud) * CloseUp.WIDTH / CloseUp.HEIGHT; }
    static float left(Hud hud) { return (hud.width - width(hud)) / 2; }
    static float bottom(Hud hud) { return (hud.height - height(hud)) / 2 - 20; }

    @Override
    public void dispose() {
        texture.dispose();
        image.dispose();
    }
}
