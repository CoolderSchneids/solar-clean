package de.solarclean.core;

/** Die drei Weltgrößen. */
public enum WorldSize {
    SMALL(20_000), MEDIUM(80_000), LARGE(200_000);

    public final int panels;

    WorldSize(int panels) {
        this.panels = panels;
    }
}
