package de.solarclean.core;

/**
 * Ein Panel im Großformat: Der Dreck liegt auf einem feinen Raster, der Spieler schrubbt ihn
 * Fleck für Fleck weg. Zeile 0 ist oben. Die Werte sind in derselben Einheit wie World.dirt,
 * ihr Mittelwert ist der Dreck des Panels.
 */
public final class CloseUp {
    public static final int COLUMNS = 24, ROWS = 38;
    /** Maße der Glasfläche in Metern. */
    public static final float WIDTH = 1.2f, HEIGHT = 1.9f;

    final int panel;
    final int[] helpers;
    final float[] cells;

    CloseUp(int panel, int[] helpers, float[] cells) {
        this.panel = panel;
        this.helpers = helpers;
        this.cells = cells;
    }

    public int panel() { return panel; }
    /** Panels, die beim Schrubben gleich mitgeputzt werden. */
    public int helperCount() { return helpers.length; }
    public int helper(int i) { return helpers[i]; }
    public float cell(int column, int row) { return cells[row * COLUMNS + column]; }

    float mean() {
        double sum = 0;
        for (float c : cells) sum += c;
        return (float) (sum / cells.length);
    }
}
