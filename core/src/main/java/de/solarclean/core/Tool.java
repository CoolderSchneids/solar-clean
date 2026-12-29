package de.solarclean.core;

/** Handwerkzeuge der ersten Spielstunde: Strahlradius (m), Kraft/s, Liter/s, Reichweite (m). */
public enum Tool {
    SPRAY_BOTTLE(0.8f, 0.4f, 1.0f, 3f),
    WATERING_CAN(1.3f, 0.6f, 1.6f, 3.5f),
    HOSE(2.2f, 1.2f, 3.0f, 6f),
    PRESSURE_WASHER(3.2f, 3.0f, 5.0f, 8f);

    public final float radius, power, flow, reach;

    Tool(float radius, float power, float flow, float reach) {
        this.radius = radius;
        this.power = power;
        this.flow = flow;
        this.reach = reach;
    }
}
