package de.solarclean.core;

/** Kaufbare Verbesserungen. Preis = base * growth^Stufe. */
public enum Upgrade {
    TOOL(80, 12, Tool.values().length - 1),
    PRESSURE(15, 1.55, 30),
    NOZZLE(25, 1.7, 20),
    TANK(20, 1.6, 25),
    BOOTS(30, 1.8, 15),
    CHAIN(120, 1.9, 20),
    TARIFF(60, 1.65, 40),
    DRONE(4000, 2.0, 30);

    public final double base, growth;
    public final int maxLevel;

    Upgrade(double base, double growth, int maxLevel) {
        this.base = base;
        this.growth = growth;
        this.maxLevel = maxLevel;
    }
}
