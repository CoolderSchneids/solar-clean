package de.solarclean.core;

/** Kaufbare Verbesserungen. Preis = base * growth^Stufe. */
public enum Upgrade {
    BOTTLE_PUMP(Device.SPRAY_BOTTLE, 10, 1.55, 25),
    BOTTLE_CONE(Device.SPRAY_BOTTLE, 25, 1.7, 10),
    BOTTLE_VALVE(Device.SPRAY_BOTTLE, 20, 1.6, 8),

    CAN_UNLOCK(Device.WATERING_CAN, 50, 1, 1),
    CAN_SPOUT(Device.WATERING_CAN, 60, 1.55, 25),
    CAN_ROSE(Device.WATERING_CAN, 90, 1.7, 10),
    CAN_RACK(Device.WATERING_CAN, 70, 1.8, 6),

    HOSE_UNLOCK(Device.HOSE, 800, 1, 1),
    HOSE_PRESSURE(Device.HOSE, 400, 1.55, 25),
    HOSE_FAN(Device.HOSE, 600, 1.7, 12),
    HOSE_RACK(Device.HOSE, 500, 1.8, 8),

    WASHER_UNLOCK(Device.PRESSURE_WASHER, 24000, 1, 1),
    WASHER_PUMP(Device.PRESSURE_WASHER, 5000, 1.6, 30),
    WASHER_SURFACE(Device.PRESSURE_WASHER, 6000, 1.7, 15),
    WASHER_RACK(Device.PRESSURE_WASHER, 3000, 1.8, 8),
    WASHER_FOAM(Device.PRESSURE_WASHER, 5000, 1.7, 10),

    DRONE(Device.DRONE, 15000, 2.1, 30),
    DRONE_ROTOR(Device.DRONE, 3000, 1.8, 10),
    DRONE_NOZZLE(Device.DRONE, 3500, 1.7, 20),
    DRONE_BOOM(Device.DRONE, 20000, 3, 4),

    BOOTS(Device.GEAR, 30, 1.8, 15),
    TANK(Device.GEAR, 20, 1.6, 25),
    COUPLING(Device.GEAR, 40, 1.8, 10),

    TARIFF(Device.PARK, 60, 1.65, 40),
    CHAIN(Device.PARK, 120, 1.9, 20),
    BONUS(Device.PARK, 100, 1.8, 20);

    public final Device device;
    public final double base, growth;
    public final int maxLevel;

    Upgrade(Device device, double base, double growth, int maxLevel) {
        this.device = device;
        this.base = base;
        this.growth = growth;
        this.maxLevel = maxLevel;
    }

    /** Schaltet dieses Upgrade ein neues Werkzeug frei? */
    public boolean isUnlock() {
        return this == CAN_UNLOCK || this == HOSE_UNLOCK || this == WASHER_UNLOCK;
    }

    /** Das Freischalt-Upgrade eines Werkzeugs, null für die Sprühflasche (von Anfang an da). */
    public static Upgrade unlockOf(Tool tool) {
        return switch (tool) {
            case SPRAY_BOTTLE -> null;
            case WATERING_CAN -> CAN_UNLOCK;
            case HOSE -> HOSE_UNLOCK;
            case PRESSURE_WASHER -> WASHER_UNLOCK;
        };
    }
}
