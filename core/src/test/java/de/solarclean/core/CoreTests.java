package de.solarclean.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Kleine Testsuite ohne Fremdbibliotheken. Start: java ... de.solarclean.core.CoreTests */
public final class CoreTests {
    private static int failed;
    private static int passed;

    public static void main(String[] args) {
        test("hydrants stand on a lane and refill", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            for (float at = -90; at <= 90; at += 45) {
                check(!g.world().blocked(g.hydrantX(at), g.hydrantZ(at), 0.3f), "free at " + at);
                check(g.nearHydrant(g.hydrantX(at), g.hydrantZ(at)), "near " + at);
            }
        });
        test("drones clean on their own", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            g.update(1f);
            check(g.drones().isEmpty() && g.cleanedPanels() == 0, "no drone without upgrade");
            g.addMoney(1e6);
            check(g.buy(Upgrade.DRONE) && g.buy(Upgrade.DRONE), "bought");
            for (int i = 0; i < 1800; i++) g.update(1 / 30f);
            check(g.drones().size() == 2, "two drones");
            check(g.cleanedPanels() >= 10, "cleaned " + g.cleanedPanels());
            check(g.drones().get(0).string() != g.drones().get(1).string(), "different strings");
        });
        test("panels block walking", () -> {
            World w = World.generate(WorldSize.SMALL, 1);
            float x = w.x(5), row = w.z(5), pz = row - 2f;
            for (int i = 0; i < 200; i++) pz = w.walk(x, pz, 0, 0.1f, 0.3f)[1];
            check(pz < row - World.PANEL_HALF_DEPTH, "stopped in front, z=" + (pz - row));
            check(!w.blocked(x, pz, 0.3f) && w.blocked(x, row, 0.3f), "blocked state");
        });
        test("gaps between strings are walkable", () -> {
            World w = World.generate(WorldSize.SMALL, 1);
            float gap = (w.x(9) + w.x(10)) / 2, row = w.z(5), pz = row - 2f;
            for (int i = 0; i < 40; i++) pz = w.walk(gap, pz, 0, 0.1f, 0.3f)[1];
            check(pz > row + 1.5f, "walked through, z=" + (pz - row));
        });
        test("walking slides along a row and into a near gap", () -> {
            World w = World.generate(WorldSize.SMALL, 1);
            float row = w.z(5), front = row - World.PANEL_HALF_DEPTH - 0.31f;
            float[] p = w.walk(w.x(5), front, 0.2f, 0.2f, 0.3f);
            check(p[0] > w.x(5) + 0.1f && p[1] == front, "slides");
            float gap = (w.x(9) + w.x(10)) / 2, px = gap - 1f, pz = front;
            for (int i = 0; i < 60; i++) {
                float[] n = w.walk(px, pz, 0, 0.1f, 0.3f);
                px = n[0];
                pz = n[1];
            }
            check(pz > row + 1f, "guided through the gap, z=" + (pz - row));
        });
        test("world has exact panel count and strings of 10", () -> {
            for (WorldSize s : WorldSize.values()) {
                World w = World.generate(s, 1L);
                check(w.panelCount() == s.panels, "count " + s);
                check(w.stringCount() == s.panels / World.STRING_LENGTH, "strings " + s);
            }
        });
        test("world is deterministic per seed", () -> {
            World a = World.generate(WorldSize.SMALL, 7), b = World.generate(WorldSize.SMALL, 7);
            World c = World.generate(WorldSize.SMALL, 8);
            int diff = 0;
            for (int i = 0; i < a.panelCount(); i++) {
                check(a.x(i) == b.x(i) && a.dirt(i) == b.dirt(i) && a.type(i) == b.type(i), "same " + i);
                if (a.dirt(i) != c.dirt(i)) diff++;
            }
            check(diff > 0, "other seed differs");
        });
        test("dirt is light near start and tough far out", () -> {
            World w = World.generate(WorldSize.LARGE, 3);
            float near = 0, far = 0; int nn = 0, nf = 0;
            for (int i = 0; i < w.panelCount(); i++) {
                double d = Math.hypot(w.x(i), w.z(i));
                if (d < 40) { near += w.type(i).hardness; nn++; }
                if (d > w.halfWidth() * 0.9) { far += w.type(i).hardness; nf++; }
            }
            check(near / nn == 1f, "start zone is dust only");
            check(far / nf > 4f, "outer zone is tough");
        });
        test("area query outside park finds nothing", () -> {
            World w = World.generate(WorldSize.SMALL, 1);
            int[] n = {0};
            w.forEachInRadius(1e6f, -1e6f, 5, (i, d) -> n[0]++);
            check(n[0] == 0, "nothing");
        });
        test("spraying cleans a panel, costs water and earns money", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            int p = g.world().nearestDirty(0, 0);
            float water = g.water();
            for (int i = 0; i < 600 && g.world().dirt(p) > 0; i++) g.spray(g.world().x(p), g.world().z(p), 1 / 60f);
            check(g.world().dirt(p) == 0, "clean");
            check(g.water() < water, "water used");
            check(g.money() > 0, "earned");
        });
        test("first panel takes a few seconds, not instant", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            int p = g.world().nearestDirty(0, 0);
            float t = 0;
            while (g.cleanedPanels() == 0 && t < 30) { g.spray(g.world().x(p), g.world().z(p), 1 / 60f); t += 1 / 60f; }
            check(t > 1f && t < 8f, "seconds=" + t);
        });
        test("huge time step never drains below zero", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            g.spray(0, 0, 10_000f);
            g.update(10_000f);
            check(g.water() >= 0, "water " + g.water());
        });
        test("empty tank cleans nothing, well refills", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            g.spray(-500, -500, 10_000f);
            check(g.water() == 0, "empty");
            int p = g.world().nearestDirty(0, 0);
            float before = g.world().dirt(p);
            g.spray(g.world().x(p), g.world().z(p), 1f);
            check(g.world().dirt(p) == before, "dry");
            g.refill(100f);
            check(g.water() == g.tankCapacity(), "full");
        });
        test("completed string pays bonus once and starts a wave", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            int s = g.world().stringOf(g.world().nearestDirty(0, 0));
            int[] done = {0};
            g.setListener(new Game.Listener() {
                @Override public void stringCompleted(int id) { if (id == s) done[0]++; }
            });
            g.cleanString(s);
            double dirtBefore = g.world().totalDirt();
            g.cleanString(s);
            check(done[0] == 1, "once, was " + done[0]);
            g.update(5f);
            check(g.world().totalDirt() < dirtBefore, "wave cleaned neighbours");
        });
        test("max chain across the whole world ends and pays once per string", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            g.setLevel(Upgrade.CHAIN, 1000);
            int[] done = {0};
            g.setListener(new Game.Listener() {
                @Override public void stringCompleted(int id) { done[0]++; }
            });
            g.cleanString(0);
            for (int i = 0; i < 100_000 && g.pendingWaves() > 0; i++) g.update(1f);
            check(g.pendingWaves() == 0, "ended");
            check(done[0] <= g.world().stringCount(), "once each " + done[0]);
        });
        test("buying costs money, raises level, price grows", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            check(!g.buy(Upgrade.BOTTLE_PUMP), "no money");
            g.addMoney(1e9);
            double first = g.cost(Upgrade.BOTTLE_PUMP);
            float power = g.power();
            check(g.buy(Upgrade.BOTTLE_PUMP), "bought");
            check(g.cost(Upgrade.BOTTLE_PUMP) > first, "dearer");
            check(g.power() > power, "stronger");
        });
        test("tools are unlocked in order, equipped and switchable", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            g.addMoney(1e18);
            check(!g.buy(Upgrade.HOSE_UNLOCK), "can first");
            check(!g.buy(Upgrade.CAN_ROSE) && !g.equip(Tool.WATERING_CAN), "not owned");
            check(g.buy(Upgrade.CAN_UNLOCK) && g.tool() == Tool.WATERING_CAN, "can equipped");
            check(!g.buy(Upgrade.CAN_UNLOCK), "only once");
            float radius = g.radius();
            check(g.buy(Upgrade.CAN_ROSE) && g.radius() > radius, "own upgrade counts");
            check(g.equip(Tool.SPRAY_BOTTLE) && g.radius() == Tool.SPRAY_BOTTLE.radius, "bottle unaffected");
            check(g.buy(Upgrade.HOSE_UNLOCK) && g.buy(Upgrade.WASHER_UNLOCK), "rest");
            check(g.tool() == Tool.PRESSURE_WASHER, "washer");
        });
        test("every tool is stronger than the one before", () -> {
            Tool[] tools = Tool.values();
            for (int i = 1; i < tools.length; i++) {
                check(tools[i].power >= 2 * tools[i - 1].power && tools[i].radius > tools[i - 1].radius, "" + tools[i]);
            }
        });
        test("what the circle touches gets cleaned, even off centre", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            World w = g.world();
            int p = 5;
            float before = w.dirt(p);
            g.spray(w.x(p), w.z(p) + World.GLASS_HALF_DEPTH + 0.4f, 0.5f); // nur der Kreisrand liegt auf dem Panel
            check(w.dirt(p) < before, "edge counts");
            float other = w.dirt(p);
            g.spray(w.x(p), w.z(p) + World.GLASS_HALF_DEPTH + 0.7f, 0.5f);
            check(w.dirt(p) == other, "outside the circle");
        });
        test("aiming ray hits the tilted glass, not a plane below it", () -> {
            World w = World.generate(WorldSize.SMALL, 1);
            int p = 205;
            for (float lz : new float[] {-0.7f, 0f, 0.7f}) {
                float tx = w.x(p), tz = w.z(p) + lz, ty = World.GLASS_HEIGHT - lz * World.GLASS_SLOPE;
                float ox = tx + 1, oy = 6, oz = tz + 7;
                float[] hit = w.pick(ox, oy, oz, tx - ox, ty - oy, tz - oz);
                check(Math.hypot(hit[0] - tx, hit[2] - tz) < 0.01 && Math.abs(hit[1] - ty) < 0.01, "hit " + lz);
                check(w.panelAt(hit[0], hit[2]) == p, "panel " + lz);
            }
            float lane = w.z(p) + 2;
            float[] ground = w.pick(w.x(p), 8, lane, 0, -1, 0);
            check(ground[1] == 0 && w.panelAt(ground[0], ground[2]) == -1, "ground in the lane");
            check(w.pick(0, 5, 0, 0, 0.5f, 1) == null, "sky");
        });
        test("saves of the first prototype still load", () -> {
            try {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                World w = World.generate(WorldSize.SMALL, 5);
                try (java.io.DataOutputStream out = new java.io.DataOutputStream(new java.util.zip.GZIPOutputStream(bytes))) {
                    out.writeInt(0x534F4C43);
                    out.writeInt(1);
                    out.writeUTF("SMALL");
                    out.writeLong(5);
                    out.writeDouble(321);
                    out.writeFloat(4);
                    String[] names = {"TOOL", "PRESSURE", "NOZZLE", "TANK", "BOOTS", "CHAIN", "TARIFF", "DRONE"};
                    int[] levels = {2, 3, 1, 4, 0, 0, 2, 2};
                    out.writeInt(names.length);
                    for (int i = 0; i < names.length; i++) {
                        out.writeUTF(names[i]);
                        out.writeInt(levels[i]);
                    }
                    out.writeInt(-1);
                    out.writeFloat(0);
                    out.writeFloat(100);
                    for (int i = 0; i < w.panelCount(); i++) out.writeFloat(i < 10 ? 0 : w.dirt(i));
                    for (int s = 0; s < w.stringCount(); s++) out.writeBoolean(false);
                    out.writeInt(0);
                }
                Game g = load(bytes.toByteArray());
                check(g.money() == 321 && g.cleanedPanels() == 10, "state");
                check(g.tool() == Tool.HOSE && g.level(Upgrade.HOSE_PRESSURE) == 3 && g.level(Upgrade.HOSE_FAN) == 1, "tool");
                check(g.level(Upgrade.TANK) == 4 && g.level(Upgrade.DRONE) == 2, "rest");
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        });
        test("pigeon dirties a clean string for a bonus and leaves without penalty", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            check(!g.spawnPigeon(), "needs a clean string");
            g.cleanString(0);
            for (int i = 0; i < 100; i++) g.update(1f);
            check(g.spawnPigeon(), "spawned");
            int s = g.pigeonString();
            check(!g.world().stringClean(s), "dirty");
            g.update(Game.PIGEON_SECONDS + 1);
            check(g.pigeonString() == -1 && g.world().stringClean(s), "gone, clean again");
        });
        test("save and load round trip keeps state, pigeon included", () -> {
            Game g = new Game(WorldSize.SMALL, 5);
            g.addMoney(12345);
            g.buy(Upgrade.BOTTLE_PUMP);
            g.cleanString(3);
            g.update(5f);
            g.spawnPigeon();
            Game h = load(save(g));
            check(h.money() == g.money(), "money");
            check(h.level(Upgrade.BOTTLE_PUMP) == 1, "level");
            check(h.cleanedPanels() == g.cleanedPanels(), "cleaned");
            check(h.pigeonString() == g.pigeonString(), "pigeon");
            check(h.world().totalDirt() == g.world().totalDirt(), "dirt");
        });
        test("broken or foreign save file is rejected cleanly", () -> {
            byte[] good = save(new Game(WorldSize.SMALL, 1));
            byte[] cut = java.util.Arrays.copyOf(good, good.length / 2);
            for (byte[] bad : new byte[][] {new byte[0], "hello world".getBytes(), cut}) {
                try {
                    load(bad);
                    check(false, "accepted " + bad.length);
                } catch (IllegalStateException expected) {
                    // genau so
                }
            }
        });
        test("wave and pigeon report every changed string", () -> {
            Game g = new Game(WorldSize.SMALL, 1);
            java.util.Set<Integer> changed = new java.util.HashSet<>();
            g.setListener(new Game.Listener() {
                @Override public void stringChanged(int id) { changed.add(id); }
            });
            g.cleanString(0);
            g.update(1f);
            check(changed.contains(1), "wave neighbour");
            changed.clear();
            check(g.spawnPigeon(), "pigeon");
            int s = g.pigeonString();
            check(changed.contains(s), "arrives");
            changed.clear();
            g.update(Game.PIGEON_SECONDS + 1);
            check(changed.contains(s), "leaves");
        });
        test("save store: round trip, missing file, broken file is kept as backup", () -> {
            try {
                java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("solar");
                java.nio.file.Path file = dir.resolve("sub/save.dat");
                SaveStore store = new SaveStore(file);
                check(store.load() == null && !store.broken(), "missing");
                Game g = new Game(WorldSize.SMALL, 9);
                g.addMoney(77);
                store.save(g);
                check(store.load().money() == g.money(), "round trip");
                java.nio.file.Files.writeString(file, "kaputt");
                check(store.load() == null && store.broken(), "broken");
                check(java.nio.file.Files.exists(dir.resolve("sub/save.dat.bak")), "backup");
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        });
        test("pacing of the first hour: slow start, then clearly faster", () -> {
            BalanceBot bot = BalanceBot.run(WorldSize.LARGE, 1);
            System.out.println(bot.report());
            check(bot.firstBuy > 0 && bot.firstBuy <= 120, "first upgrade " + bot.firstBuy);
            double can = bot.toolAt[1] / 60, hose = bot.toolAt[2] / 60, washer = bot.toolAt[3] / 60;
            check(bot.toolAt[1] > 0 && can >= 2 && can <= 10, "watering can " + can);
            check(bot.toolAt[2] > 0 && hose >= 10 && hose <= 30, "hose " + hose);
            check(bot.toolAt[3] > 0 && washer >= 30 && washer <= 55, "washer " + washer);
            int[] c = bot.cleanedEvery10Min;
            check(c[5] >= 2_000 && c[5] <= 25_000, "after 60 min " + c[5]);
            check(c[5] - c[4] >= 4 * c[0], "speeds up " + c[0] + " vs " + (c[5] - c[4]));
        });
        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static byte[] save(Game g) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            SaveGame.write(g, out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static Game load(byte[] data) {
        try {
            return SaveGame.read(new ByteArrayInputStream(data));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void test(String name, Runnable body) {
        try {
            body.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL " + name + ": " + t);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
