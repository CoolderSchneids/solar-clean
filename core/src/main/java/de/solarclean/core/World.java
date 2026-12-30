package de.solarclean.core;

import java.util.Random;

/**
 * Der Solarpark. Panels liegen als flache Arrays vor (schnell bei 200.000 Stück).
 * Strang s besteht aus den Panels s*10 bis s*10+9; Stränge liegen in einem Raster.
 */
public final class World {
    public static final int STRING_LENGTH = 10;
    public static final float PANEL_PITCH = 1.3f;
    public static final float STRING_PITCH = STRING_LENGTH * PANEL_PITCH + 2f;
    public static final float ROW_PITCH = 4f;

    /** Grundfläche eines Panels für die Kollision (halbe Breite und halbe Tiefe). */
    public static final float PANEL_HALF_WIDTH = 0.64f;
    public static final float PANEL_HALF_DEPTH = 0.86f;

    /** Lage der Glasfläche, passend zum 3D-Modell: Höhe in der Mitte, Neigung, halbe Ausmaße im Grundriss. */
    public static final float GLASS_HEIGHT = 1.165f;
    public static final float GLASS_SLOPE = 0.57735f; // 30 Grad
    public static final float GLASS_HALF_DEPTH = 0.823f;
    public static final float GLASS_HALF_WIDTH = 0.6f;

    /** Wird für jedes Panel im Umkreis aufgerufen. */
    public interface PanelVisitor {
        void visit(int panel, float distance);
    }

    private final WorldSize size;
    private final long seed;
    private final int columns, rows;
    private final float[] dirt;
    private final byte[] type;
    private final int[] dirtyInString;
    private int cleaned;

    private World(WorldSize size, long seed) {
        this.size = size;
        this.seed = seed;
        int strings = size.panels / STRING_LENGTH;
        columns = (int) Math.ceil(Math.sqrt(strings * ROW_PITCH / STRING_PITCH));
        rows = (strings + columns - 1) / columns;
        dirt = new float[size.panels];
        type = new byte[size.panels];
        dirtyInString = new int[strings];
    }

    public static World generate(WorldSize size, long seed) {
        World w = new World(size, seed);
        Random random = new Random(seed);
        float half = w.halfWidth();
        DirtType[] types = DirtType.values();
        for (int i = 0; i < size.panels; i++) {
            // Entfernung vom Start bestimmt die Dreckart, mit etwas Zufall an den Grenzen.
            double t = Math.hypot(w.x(i), w.z(i)) / half + (random.nextDouble() - 0.5) * 0.2;
            DirtType d = t < 0.35 ? types[0] : t < 0.6 ? types[1] : t < 0.8 ? types[2] : types[3];
            w.type[i] = (byte) d.ordinal();
            w.dirt[i] = d.hardness * (0.8f + 0.4f * random.nextFloat());
            w.dirtyInString[i / STRING_LENGTH]++;
        }
        return w;
    }

    public WorldSize size() { return size; }
    public long seed() { return seed; }
    public int panelCount() { return dirt.length; }
    public int stringCount() { return dirtyInString.length; }
    public int columns() { return columns; }
    public int cleanedCount() { return cleaned; }
    public int stringOf(int panel) { return panel / STRING_LENGTH; }
    public boolean stringClean(int string) { return dirtyInString[string] == 0; }
    public float dirt(int panel) { return dirt[panel]; }
    public DirtType type(int panel) { return DirtType.values()[type[panel]]; }
    public float halfWidth() { return Math.max(columns * STRING_PITCH, rows * ROW_PITCH) / 2f; }

    public float x(int panel) {
        int column = (panel / STRING_LENGTH) % columns;
        return column * STRING_PITCH + (panel % STRING_LENGTH) * PANEL_PITCH - columns * STRING_PITCH / 2f;
    }

    public float z(int panel) {
        return (panel / STRING_LENGTH) / columns * ROW_PITCH - rows * ROW_PITCH / 2f;
    }

    public double totalDirt() {
        double sum = 0;
        for (float d : dirt) sum += d;
        return sum;
    }

    /** Entfernt Dreck. @return true, wenn das Panel genau dadurch sauber wurde. */
    boolean scrub(int panel, float amount) {
        if (dirt[panel] <= 0 || amount <= 0) return false;
        dirt[panel] -= amount;
        if (dirt[panel] > 0) return false;
        dirt[panel] = 0;
        cleaned++;
        dirtyInString[stringOf(panel)]--;
        return true;
    }

    /** Setzt den Dreck direkt (Taube, Laden) und hält die Zähler richtig. */
    void setDirt(int panel, float value) {
        boolean wasClean = dirt[panel] == 0, isClean = value <= 0;
        dirt[panel] = isClean ? 0 : value;
        if (wasClean == isClean) return;
        cleaned += isClean ? 1 : -1;
        dirtyInString[stringOf(panel)] += isClean ? -1 : 1;
    }

    /** Mitte des Wegs zwischen zwei Panelreihen, der z am nächsten liegt. */
    public float laneZ(float z) {
        float first = -rows * ROW_PITCH / 2f + ROW_PITCH / 2f;
        return first + Math.round((z - first) / ROW_PITCH) * ROW_PITCH;
    }

    /** @return true, wenn ein Kreis mit diesem Radius in ein Panel ragt */
    public boolean blocked(float px, float pz, float radius) {
        float left = columns * STRING_PITCH / 2f, top = rows * ROW_PITCH / 2f;
        int row = Math.round((pz + top) / ROW_PITCH);
        if (row < 0 || row >= rows || Math.abs(pz - (row * ROW_PITCH - top)) >= PANEL_HALF_DEPTH + radius) {
            return false;
        }
        float length = (STRING_LENGTH - 1) * PANEL_PITCH;
        int column = (int) Math.floor((px + left + PANEL_HALF_WIDTH + radius) / STRING_PITCH);
        if (column < 0 || column >= columns || row * columns + column >= stringCount()) return false;
        float local = px + left - column * STRING_PITCH;
        return local > -PANEL_HALF_WIDTH - radius && local < length + PANEL_HALF_WIDTH + radius;
    }

    /**
     * Bewegt einen Kreis um (dx, dz), ohne in Panels zu geraten. An Reihen gleitet er entlang;
     * wer knapp neben einer Lücke dagegenläuft, wird in die Lücke geschoben.
     * @return neue Position als {x, z}
     */
    public float[] walk(float px, float pz, float dx, float dz, float radius) {
        if (blocked(px, pz, radius)) return new float[] {px + dx, pz + dz}; // nie festklemmen
        float x = blocked(px + dx, pz, radius) ? px : px + dx;
        float z = pz;
        if (!blocked(x, pz + dz, radius)) {
            z = pz + dz;
        } else if (Math.abs(dx) < Math.abs(dz) * 0.3f) {
            float left = columns * STRING_PITCH / 2f;
            float gap = (STRING_LENGTH - 1) * PANEL_PITCH + STRING_PITCH / 2f - (STRING_LENGTH - 1) * PANEL_PITCH / 2f;
            float centre = Math.round((x + left - gap) / STRING_PITCH) * STRING_PITCH + gap - left;
            float off = centre - x;
            if (Math.abs(off) < 1.5f) {
                float step = Math.signum(off) * Math.min(Math.abs(off), Math.abs(dz));
                if (!blocked(x + step, pz, radius)) x += step;
            }
        }
        return new float[] {x, z};
    }

    public void forEachInRadius(float px, float pz, float radius, PanelVisitor visitor) {
        float left = columns * STRING_PITCH / 2f, top = rows * ROW_PITCH / 2f;
        int r0 = Math.max(0, (int) Math.ceil((pz - radius + top) / ROW_PITCH));
        int r1 = Math.min(rows - 1, (int) Math.floor((pz + radius + top) / ROW_PITCH));
        int c0 = Math.max(0, (int) Math.floor((px - radius + left) / STRING_PITCH));
        int c1 = Math.min(columns - 1, (int) Math.floor((px + radius + left) / STRING_PITCH));
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                int string = r * columns + c;
                if (string >= stringCount()) continue;
                for (int i = string * STRING_LENGTH; i < (string + 1) * STRING_LENGTH; i++) {
                    float dist = (float) Math.hypot(x(i) - px, z(i) - pz);
                    if (dist <= radius) visitor.visit(i, dist);
                }
            }
        }
    }

    /** Alle Panels, deren Fläche der Kreis berührt. Die Entfernung ist die bis zum Panelrand (0 = darüber). */
    public void forEachTouching(float px, float pz, float radius, PanelVisitor visitor) {
        float left = columns * STRING_PITCH / 2f, top = rows * ROW_PITCH / 2f;
        float reachZ = radius + GLASS_HALF_DEPTH, reachX = radius + GLASS_HALF_WIDTH;
        int r0 = Math.max(0, (int) Math.ceil((pz - reachZ + top) / ROW_PITCH));
        int r1 = Math.min(rows - 1, (int) Math.floor((pz + reachZ + top) / ROW_PITCH));
        int c0 = Math.max(0, (int) Math.floor((px - reachX + left) / STRING_PITCH));
        int c1 = Math.min(columns - 1, (int) Math.floor((px + reachX + left) / STRING_PITCH));
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                int string = r * columns + c;
                if (string >= stringCount()) continue;
                for (int i = string * STRING_LENGTH; i < (string + 1) * STRING_LENGTH; i++) {
                    float dx = Math.max(0, Math.abs(x(i) - px) - GLASS_HALF_WIDTH);
                    float dz = Math.max(0, Math.abs(z(i) - pz) - GLASS_HALF_DEPTH);
                    float dist = (float) Math.hypot(dx, dz);
                    if (dist <= radius) visitor.visit(i, dist);
                }
            }
        }
    }

    /** Panel, das im Grundriss unter diesem Punkt liegt (Spalte zwischen Nachbarn zählt mit), oder -1. */
    public int panelAt(float px, float pz) {
        float left = columns * STRING_PITCH / 2f, top = rows * ROW_PITCH / 2f;
        int row = Math.round((pz + top) / ROW_PITCH);
        if (row < 0 || row >= rows || Math.abs(pz - (row * ROW_PITCH - top)) > GLASS_HALF_DEPTH) return -1;
        int column = (int) Math.floor((px + left + PANEL_PITCH / 2) / STRING_PITCH);
        if (column < 0 || column >= columns || row * columns + column >= stringCount()) return -1;
        int k = Math.round((px + left - column * STRING_PITCH) / PANEL_PITCH);
        if (k < 0 || k >= STRING_LENGTH) return -1;
        return (row * columns + column) * STRING_LENGTH + k;
    }

    /** Höhe der sichtbaren Oberfläche: Panelglas oder Boden. */
    public float surfaceHeight(float px, float pz) {
        int panel = panelAt(px, pz);
        return panel < 0 ? 0 : GLASS_HEIGHT - (pz - z(panel)) * GLASS_SLOPE;
    }

    /**
     * Wo trifft ein Blickstrahl zuerst? Auf einem Panel oder sonst auf dem Boden.
     * @return {x, y, z} oder null, wenn der Strahl nach oben geht
     */
    public float[] pick(float ox, float oy, float oz, float dx, float dy, float dz) {
        if (dy >= -1e-4f) return null;
        float top = rows * ROW_PITCH / 2f;
        float highest = GLASS_HEIGHT + GLASS_HALF_DEPTH * GLASS_SLOPE;
        float enter = Math.max(0, (highest - oy) / dy), ground = -oy / dy;
        float za = oz + dz * enter, zb = oz + dz * ground;
        int r0 = Math.max(0, (int) Math.floor((Math.min(za, zb) + top) / ROW_PITCH));
        int r1 = Math.min(rows - 1, (int) Math.ceil((Math.max(za, zb) + top) / ROW_PITCH));
        float best = ground;
        float denominator = dy + GLASS_SLOPE * dz;
        if (Math.abs(denominator) > 1e-5f) {
            for (int r = r0; r <= r1; r++) {
                float row = r * ROW_PITCH - top;
                float t = (GLASS_HEIGHT - oy - GLASS_SLOPE * (oz - row)) / denominator;
                if (t <= 0 || t >= best) continue;
                float z = oz + dz * t;
                if (Math.abs(z - row) <= GLASS_HALF_DEPTH && panelAt(ox + dx * t, z) >= 0) best = t;
            }
        }
        return new float[] {ox + dx * best, oy + dy * best, oz + dz * best};
    }

    /** Nächstes schmutziges Panel oder -1. Sucht erst in der Nähe, dann überall. */
    public int nearestDirty(float px, float pz) {
        int[] best = {-1};
        float[] bestDistance = {Float.MAX_VALUE};
        PanelVisitor pick = (i, d) -> {
            if (dirt[i] > 0 && d < bestDistance[0]) {
                best[0] = i;
                bestDistance[0] = d;
            }
        };
        for (float radius = 8; radius <= 64 && best[0] < 0; radius *= 2) forEachInRadius(px, pz, radius, pick);
        if (best[0] < 0) {
            for (int i = 0; i < dirt.length; i++) {
                if (dirt[i] > 0) pick.visit(i, (float) Math.hypot(x(i) - px, z(i) - pz));
            }
        }
        return best[0];
    }
}
