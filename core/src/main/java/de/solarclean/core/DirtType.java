package de.solarclean.core;

/** Dreckarten. hardness = Arbeitsaufwand und zugleich Wert beim Reinigen. */
public enum DirtType {
    DUST(1f), POLLEN(2.5f), MUD(6f), LIMESCALE(15f);

    public final float hardness;

    DirtType(float hardness) {
        this.hardness = hardness;
    }
}
