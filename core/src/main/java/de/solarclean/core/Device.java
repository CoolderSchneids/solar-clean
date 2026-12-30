package de.solarclean.core;

/** Ein Reiter im Upgrade-Menü. Die ersten vier sind Handwerkzeuge. */
public enum Device {
    SPRAY_BOTTLE(Tool.SPRAY_BOTTLE),
    WATERING_CAN(Tool.WATERING_CAN),
    HOSE(Tool.HOSE),
    PRESSURE_WASHER(Tool.PRESSURE_WASHER),
    DRONE(null),
    GEAR(null),
    PARK(null);

    /** Das zugehörige Werkzeug oder null. */
    public final Tool tool;

    Device(Tool tool) {
        this.tool = tool;
    }
}
