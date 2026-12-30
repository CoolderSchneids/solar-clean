package de.solarclean.core;

/** Handwerkzeuge: Strahlradius (m), Kraft/s, Liter/s, Reichweite (m). */
public enum Tool {
    SPRAY_BOTTLE(0.55f, 0.5f, 1.0f, 3f),
    WATERING_CAN(0.95f, 1.5f, 1.3f, 3.5f),
    HOSE(1.7f, 4f, 2.0f, 6f),
    PRESSURE_WASHER(2.6f, 12f, 3.0f, 8f);

    public final float radius, power, flow, reach;

    Tool(float radius, float power, float flow, float reach) {
        this.radius = radius;
        this.power = power;
        this.flow = flow;
        this.reach = reach;
    }
}
