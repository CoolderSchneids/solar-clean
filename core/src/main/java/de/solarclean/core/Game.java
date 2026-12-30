package de.solarclean.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Spielzustand und Regeln. Die Darstellung ruft spray/refill/update pro Frame auf. */
public final class Game {
    public static final float PIGEON_SECONDS = 60f;
    public static final float HYDRANT_SPACING = 45f;
    public static final float HYDRANT_RADIUS = 3f;
    static final float PIGEON_INTERVAL = 240f;
    private static final float WAVE_DELAY = 0.4f;
    private static final double PASSIVE_PER_PANEL = 0.001;
    private static final double PIGEON_REWARD = 5;
    private static final float DRONE_SPEED = 9f;
    private static final float DRONE_POWER = 0.8f;

    /** Ereignisse für Effekte und Sounds. */
    public interface Listener {
        default void panelCleaned(int panel) { }
        default void stringCompleted(int string) { }
        default void pigeonArrived(int string) { }
        /** Dreck eines Strangs hat sich ohne Sprühen geändert (Welle, Taube). */
        default void stringChanged(int string) { }
    }

    static final class Wave {
        final int string;
        float delay;

        Wave(int string, float delay) {
            this.string = string;
            this.delay = delay;
        }
    }

    /** Selbstständige Putzdrohne: fliegt zum nächsten schmutzigen Strang und reinigt Panel für Panel. */
    public static final class Drone {
        float x, z, wait;
        int string = -1;
        boolean spraying;

        public float x() { return x; }
        public float z() { return z; }
        public boolean spraying() { return spraying; }
        public int string() { return string; }
    }

    private final List<Drone> drones = new ArrayList<>();
    private final World world;
    private final int[] levels = new int[Upgrade.values().length];
    final boolean[] bonusPaid;
    final ArrayDeque<Wave> waves = new ArrayDeque<>();
    private final Random random;
    private Listener listener = new Listener() { };
    Tool equipped = Tool.SPRAY_BOTTLE;
    double money;
    float water;
    int pigeonString = -1;
    float pigeonTime;
    float pigeonCooldown = PIGEON_INTERVAL;

    public Game(WorldSize size, long seed) {
        world = World.generate(size, seed);
        bonusPaid = new boolean[world.stringCount()];
        random = new Random(seed ^ 0x50AAL);
        water = tankCapacity();
    }

    public World world() { return world; }
    public double money() { return money; }
    public float water() { return water; }
    public int cleanedPanels() { return world.cleanedCount(); }
    public int pendingWaves() { return waves.size(); }
    public int pigeonString() { return pigeonString; }
    public void setListener(Listener l) { listener = l; }
    public void addMoney(double amount) { money += amount; }

    public List<Drone> drones() { return Collections.unmodifiableList(drones); }

    public int level(Upgrade u) { return levels[u.ordinal()]; }

    void setLevel(Upgrade u, int level) {
        levels[u.ordinal()] = Math.max(0, Math.min(u.maxLevel, level));
    }

    public double cost(Upgrade u) { return u.base * Math.pow(u.growth, level(u)); }

    public boolean owns(Tool tool) {
        Upgrade unlock = Upgrade.unlockOf(tool);
        return unlock == null || level(unlock) > 0;
    }

    /** Upgrades eines Werkzeugs gibt es erst, wenn man es besitzt; Werkzeuge kommen der Reihe nach. */
    public boolean available(Upgrade u) {
        Tool tool = u.device.tool;
        if (tool == null) return true;
        return u.isUnlock() ? owns(Tool.values()[tool.ordinal() - 1]) : owns(tool);
    }

    public boolean buy(Upgrade u) {
        double price = cost(u);
        if (!available(u) || level(u) >= u.maxLevel || money < price) return false;
        money -= price;
        levels[u.ordinal()]++;
        if (u.isUnlock()) equipped = u.device.tool;
        return true;
    }

    public boolean equip(Tool tool) {
        if (!owns(tool)) return false;
        equipped = tool;
        return true;
    }

    public Tool tool() { return equipped; }

    /**
     * Der Wert, den ein Upgrade auf einer bestimmten Stufe liefert, in der Einheit der jeweiligen Anzeige
     * (Kraft/s, Meter, Liter, Sekunden, Prozent, Stückzahl). Regeln und Menü benutzen dieselbe Formel.
     */
    public double effect(Upgrade u, int level) {
        Tool tool = u.device.tool;
        return switch (u) {
            case BOTTLE_PUMP, CAN_SPOUT, HOSE_PRESSURE, WASHER_PUMP -> tool.power * Math.pow(1.15, level);
            case BOTTLE_CONE, CAN_ROSE, HOSE_FAN, WASHER_SURFACE -> tool.radius * (1 + 0.08 * level);
            case CAN_ARM, HOSE_REEL, WASHER_LANCE -> tool.reach + 0.5 * level;
            case BOTTLE_VALVE -> tool.flow * (1 - 0.07 * level);
            case CAN_UNLOCK, HOSE_UNLOCK, WASHER_UNLOCK, DRONE -> level;
            case WASHER_FOAM -> 20 * level;
            case DRONE_ROTOR -> DRONE_SPEED * (1 + 0.12 * level);
            case DRONE_NOZZLE -> DRONE_POWER * Math.pow(1.2, level);
            case DRONE_BOOM -> 1 + level;
            case BOOTS -> 4 + 0.4 * level;
            case TANK -> 20 * Math.pow(1.35, level);
            case COUPLING -> 3 / (1 + 0.25 * level);
            case TARIFF -> 100 * Math.pow(1.15, level);
            case CHAIN -> 0.1 + 0.05 * level;
            case BONUS -> 5 * (1 + 0.5 * level);
        };
    }

    private float effect(Upgrade u) { return (float) effect(u, level(u)); }

    public float power() { return power(equipped); }

    public float power(Tool tool) {
        return effect(switch (tool) {
            case SPRAY_BOTTLE -> Upgrade.BOTTLE_PUMP;
            case WATERING_CAN -> Upgrade.CAN_SPOUT;
            case HOSE -> Upgrade.HOSE_PRESSURE;
            case PRESSURE_WASHER -> Upgrade.WASHER_PUMP;
        });
    }

    public float radius() { return radius(equipped); }

    public float radius(Tool tool) {
        return effect(switch (tool) {
            case SPRAY_BOTTLE -> Upgrade.BOTTLE_CONE;
            case WATERING_CAN -> Upgrade.CAN_ROSE;
            case HOSE -> Upgrade.HOSE_FAN;
            case PRESSURE_WASHER -> Upgrade.WASHER_SURFACE;
        });
    }

    public float reach() { return reach(equipped); }

    public float reach(Tool tool) {
        return switch (tool) {
            case SPRAY_BOTTLE -> tool.reach;
            case WATERING_CAN -> effect(Upgrade.CAN_ARM);
            case HOSE -> effect(Upgrade.HOSE_REEL);
            case PRESSURE_WASHER -> effect(Upgrade.WASHER_LANCE);
        };
    }

    /** Wasserverbrauch in Litern je Sekunde. */
    public float flow(Tool tool) {
        return tool == Tool.SPRAY_BOTTLE ? effect(Upgrade.BOTTLE_VALVE) : tool.flow;
    }

    public float tankCapacity() { return effect(Upgrade.TANK); }
    public float speed() { return effect(Upgrade.BOOTS); }
    public float refillSeconds() { return effect(Upgrade.COUPLING); }
    public double value() { return effect(Upgrade.TARIFF, level(Upgrade.TARIFF)) / 100; }
    public float waveStrength() { return effect(Upgrade.CHAIN); }
    public double stringBonus() { return effect(Upgrade.BONUS, level(Upgrade.BONUS)); }
    public float droneSpeed() { return effect(Upgrade.DRONE_ROTOR); }
    public float dronePower() { return effect(Upgrade.DRONE_NOZZLE); }
    public int droneWidth() { return 1 + level(Upgrade.DRONE_BOOM); }

    /** Hydranten stehen im Raster, immer mitten auf einem Weg (nie in einer Panelreihe). */
    public float hydrantX(float x) {
        return Math.round(x / HYDRANT_SPACING) * HYDRANT_SPACING;
    }

    public float hydrantZ(float z) {
        return world.laneZ(Math.round(z / HYDRANT_SPACING) * HYDRANT_SPACING);
    }

    public boolean nearHydrant(float x, float z) {
        return Math.hypot(x - hydrantX(x), z - hydrantZ(z)) <= HYDRANT_RADIUS;
    }

    /** Wasserstrahl auf den Zielpunkt. */
    public void spray(float x, float z, float dt) {
        if (water <= 0 || dt <= 0) return;
        float flow = flow(equipped);
        float usable = Math.min(dt, water / flow);
        water = usable < dt ? 0 : Math.max(0, water - flow * usable);
        float radius = radius(), strength = power() * usable;
        float foam = equipped == Tool.PRESSURE_WASHER ? 0.2f * level(Upgrade.WASHER_FOAM) : 0;
        world.forEachTouching(x, z, radius, (i, d) -> {
            boolean hard = world.type(i) == DirtType.MUD || world.type(i) == DirtType.LIMESCALE;
            clean(i, strength * (1f - 0.5f * d / radius) * (hard ? 1 + foam : 1));
        });
    }

    /** Am Hydranten auffüllen. */
    public void refill(float dt) {
        water = Math.min(tankCapacity(), water + tankCapacity() * dt / refillSeconds());
    }

    public void cleanString(int string) {
        for (int k = 0; k < World.STRING_LENGTH; k++) {
            clean(string * World.STRING_LENGTH + k, Float.MAX_VALUE);
        }
    }

    private void clean(int panel, float amount) {
        if (!world.scrub(panel, amount)) return;
        int string = world.stringOf(panel);
        double reward = world.type(panel).hardness * value();
        money += string == pigeonString ? reward * PIGEON_REWARD : reward;
        listener.panelCleaned(panel);
        if (!world.stringClean(string)) return;
        if (string == pigeonString) {
            pigeonString = -1;
        } else if (!bonusPaid[string]) {
            bonusPaid[string] = true;
            money += stringBonus() * reward;
            waves.add(new Wave(string, WAVE_DELAY));
            listener.stringCompleted(string);
        }
    }

    public void update(float dt) {
        if (dt <= 0) return;
        money += world.cleanedCount() * PASSIVE_PER_PANEL * value() * dt;
        // Nur die jetzt vorhandenen Wellen abarbeiten; neue kommen beim nächsten Aufruf dran.
        for (int n = waves.size(); n > 0; n--) {
            Wave wave = waves.poll();
            wave.delay -= dt;
            if (wave.delay > 0) waves.add(wave);
            else applyWave(wave.string);
        }
        while (drones.size() < level(Upgrade.DRONE)) drones.add(new Drone());
        for (Drone d : drones) fly(d, dt);
        if (pigeonString >= 0) {
            pigeonTime -= dt;
            if (pigeonTime <= 0) removePigeon();
        } else {
            pigeonCooldown -= dt;
            if (pigeonCooldown <= 0) spawnPigeon();
        }
    }

    private void fly(Drone d, float dt) {
        d.spraying = false;
        if (d.string >= 0 && world.stringClean(d.string)) d.string = -1;
        if (d.string < 0) {
            d.wait -= dt;
            if (d.wait > 0) return;
            d.string = findString(d.x, d.z);
            if (d.string < 0) {
                d.wait = 1f;
                return;
            }
        }
        int panel = d.string * World.STRING_LENGTH;
        while (world.dirt(panel) <= 0) panel++;
        float dx = world.x(panel) - d.x, dz = world.z(panel) - d.z;
        float distance = (float) Math.hypot(dx, dz), step = droneSpeed() * dt;
        if (distance > step) {
            d.x += dx / distance * step;
            d.z += dz / distance * step;
            return;
        }
        d.x = world.x(panel);
        d.z = world.z(panel);
        d.spraying = true;
        int string = d.string;
        float amount = dronePower() * dt;
        // Der Sprühbalken nimmt die nächsten schmutzigen Panels des Strangs gleich mit.
        int left = droneWidth();
        for (int i = panel; i < (string + 1) * World.STRING_LENGTH && left > 0; i++) {
            if (world.dirt(i) <= 0) continue;
            clean(i, amount);
            left--;
        }
        listener.stringChanged(string);
    }

    /** Nächster schmutzige Strang, den noch keine andere Drohne anfliegt, oder -1. */
    private int findString(float x, float z) {
        int columns = world.columns(), rows = (world.stringCount() + columns - 1) / columns;
        int c0 = Math.max(0, Math.min(columns - 1,
                Math.round((x + columns * World.STRING_PITCH / 2f) / World.STRING_PITCH - 0.4f)));
        int r0 = Math.max(0, Math.min(rows - 1, Math.round((z + rows * World.ROW_PITCH / 2f) / World.ROW_PITCH)));
        // In wachsenden Kästen suchen; Reihen liegen dichter als Spalten.
        for (int ring = 0; ring <= Math.max(columns, rows); ring++) {
            int best = -1;
            float bestDistance = Float.MAX_VALUE;
            for (int r = Math.max(0, r0 - ring * 3); r <= Math.min(rows - 1, r0 + ring * 3); r++) {
                for (int c = Math.max(0, c0 - ring); c <= Math.min(columns - 1, c0 + ring); c++) {
                    if (ring > 0 && Math.abs(r - r0) <= (ring - 1) * 3 && Math.abs(c - c0) < ring) continue;
                    int string = r * columns + c;
                    if (string >= world.stringCount() || world.stringClean(string) || claimed(string)) continue;
                    int first = string * World.STRING_LENGTH;
                    float distance = (float) Math.hypot(world.x(first) - x, world.z(first) - z);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = string;
                    }
                }
            }
            if (best >= 0) return best;
        }
        return -1;
    }

    private boolean claimed(int string) {
        for (Drone d : drones) if (d.string == string) return true;
        return false;
    }

    private void applyWave(int string) {
        int columns = world.columns();
        int[] neighbours = {
            string % columns > 0 ? string - 1 : -1,
            string % columns < columns - 1 ? string + 1 : -1,
            string - columns,
            string + columns
        };
        float strength = waveStrength();
        for (int n : neighbours) {
            if (n < 0 || n >= world.stringCount() || world.stringClean(n)) continue;
            for (int k = 0; k < World.STRING_LENGTH; k++) clean(n * World.STRING_LENGTH + k, strength);
            listener.stringChanged(n);
        }
    }

    /** Die Taube verschmutzt einen sauberen Strang: 60 Sekunden lang fünffacher Lohn. */
    public boolean spawnPigeon() {
        pigeonCooldown = PIGEON_INTERVAL;
        if (pigeonString >= 0) return false;
        int count = world.stringCount(), start = random.nextInt(count);
        for (int k = 0; k < count; k++) {
            int string = (start + k) % count;
            if (!world.stringClean(string)) continue;
            for (int i = string * World.STRING_LENGTH; i < (string + 1) * World.STRING_LENGTH; i++) {
                world.setDirt(i, world.type(i).hardness * 0.5f);
            }
            pigeonString = string;
            pigeonTime = PIGEON_SECONDS;
            listener.stringChanged(string);
            listener.pigeonArrived(string);
            return true;
        }
        return false;
    }

    /** Ohne Strafe: Der Strang ist danach wieder sauber, nur der Bonus entfällt. */
    private void removePigeon() {
        for (int k = 0; k < World.STRING_LENGTH; k++) world.setDirt(pigeonString * World.STRING_LENGTH + k, 0);
        listener.stringChanged(pigeonString);
        pigeonString = -1;
    }
}
