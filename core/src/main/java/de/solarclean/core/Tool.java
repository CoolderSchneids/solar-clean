package de.solarclean.core;

/** Handwerkzeuge: Strahlradius, Kraft, Liter je Dreckeinheit, Panels gleichzeitig. */
public enum Tool {
    SPRAY_BOTTLE(0.55f, 0.5f, 1.5f, 1),
    WATERING_CAN(0.95f, 1.5f, 1.2f, 2),
    HOSE(1.7f, 4f, 0.8f, 4),
    PRESSURE_WASHER(2.6f, 12f, 0.5f, 8);

    public final float radius, power, liters;
    public final int panels;

    Tool(float radius, float power, float liters, int panels) {
        this.radius = radius;
        this.power = power;
        this.liters = liters;
        this.panels = panels;
    }
}
