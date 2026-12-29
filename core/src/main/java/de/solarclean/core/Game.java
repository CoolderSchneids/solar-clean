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
    private static final float DRONE_POWER = 0.4f;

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

    public boolean buy(Upgrade u) {
        double price = cost(u);
        if (level(u) >= u.maxLevel || money < price) return false;
        money -= price;
        levels[u.ordinal()]++;
        return true;
    }

    public Tool tool() { return Tool.values()[level(Upgrade.TOOL)]; }
    public float power() { return (float) (tool().power * Math.pow(1.15, level(Upgrade.PRESSURE))); }
    public float radius() { return tool().radius * (1f + 0.08f * level(Upgrade.NOZZLE)); }
    public float tankCapacity() { return (float) (20 * Math.pow(1.35, level(Upgrade.TANK))); }
    public float speed() { return 4f + 0.4f * level(Upgrade.BOOTS); }
    private double value() { return Math.pow(1.15, level(Upgrade.TARIFF)); }
    private float waveStrength() { return 0.1f + 0.05f * level(Upgrade.CHAIN); }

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
        float flow = tool().flow;
        float usable = Math.min(dt, water / flow);
        water = usable < dt ? 0 : Math.max(0, water - flow * usable);
        float radius = radius(), strength = power() * usable;
        world.forEachInRadius(x, z, radius, (i, d) -> clean(i, strength * (1f - 0.5f * d / radius)));
    }

    /** Am Hydranten auffüllen: in drei Sekunden voll. */
    public void refill(float dt) {
        water = Math.min(tankCapacity(), water + tankCapacity() * dt / 3f);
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
            money += 5 * reward;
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
        float distance = (float) Math.hypot(dx, dz), step = DRONE_SPEED * dt;
        if (distance > step) {
            d.x += dx / distance * step;
            d.z += dz / distance * step;
            return;
        }
        d.x = world.x(panel);
        d.z = world.z(panel);
        d.spraying = true;
        int string = d.string;
        clean(panel, power() * DRONE_POWER * dt);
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
