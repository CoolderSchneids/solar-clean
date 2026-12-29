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
