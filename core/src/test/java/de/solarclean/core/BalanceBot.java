package de.solarclean.core;

/**
 * Spielt die erste Stunde automatisch: nächstes schmutziges Panel ansteuern, sprühen,
 * am nächsten Hydranten tanken, immer das billigste Upgrade kaufen.
 */
final class BalanceBot {
    double firstBuy = -1;
    final double[] toolAt = new double[Tool.values().length];
    final int[] cleanedEvery10Min = new int[6];

    static BalanceBot run(WorldSize size, long seed) {
        BalanceBot bot = new BalanceBot();
        Game g = new Game(size, seed);
        float x = 0, z = 0, dt = 0.1f;
        int target = -1;
        boolean refilling = false;
        for (int step = 0; step < 36_000; step++) {
            double time = step * (double) dt;
            if (g.water() <= 0) refilling = true;
            if (g.water() >= g.tankCapacity()) refilling = false;
            float tx, tz, reach;
            if (refilling) {
                tx = g.hydrantX(x);
                tz = g.hydrantZ(z);
                reach = Game.HYDRANT_RADIUS * 0.9f;
            } else {
                if (target < 0 || g.world().dirt(target) <= 0) target = g.world().nearestDirty(x, z);
                tx = g.world().x(target);
                tz = g.world().z(target);
                reach = g.reach();
            }
            float distance = (float) Math.hypot(tx - x, tz - z);
            if (distance > reach) {
                float move = Math.min(g.speed() * dt, distance - reach * 0.95f);
                x += (tx - x) / distance * move;
                z += (tz - z) / distance * move;
            } else if (refilling) {
                g.refill(dt);
            } else {
                g.spray(tx, tz, dt);
            }
            g.update(dt);
            bot.shop(g, time);
            if ((step + 1) % 6000 == 0) bot.cleanedEvery10Min[step / 6000] = g.cleanedPanels();
        }
        return bot;
    }

    private void shop(Game g, double time) {
        Upgrade unlock = null;
        for (Tool tool : Tool.values()) {
            if (!g.owns(tool)) {
                unlock = Upgrade.unlockOf(tool);
                break;
            }
        }
        if (unlock != null && g.money() >= g.cost(unlock)) {
            g.buy(unlock);
            if (firstBuy < 0) firstBuy = time;
            toolAt[g.tool().ordinal()] = time;
            return;
        }
        // Auf das nächste Werkzeug sparen, wenn schon ein Drittel beisammen ist.
        if (unlock != null && g.money() > g.cost(unlock) / 3) return;
        Upgrade best = null;
        for (Upgrade u : Upgrade.values()) {
            if (u.isUnlock() || (u.device.tool != null && u.device.tool != g.tool()) || g.level(u) >= u.maxLevel) continue;
            if (best == null || g.cost(u) < g.cost(best)) best = u;
        }
        if (best != null && g.buy(best) && firstBuy < 0) firstBuy = time;
    }

    String report() {
        StringBuilder s = new StringBuilder("erstes Upgrade nach " + Math.round(firstBuy) + " s");
        for (int t = 1; t < toolAt.length; t++) {
            s.append(", ").append(Tool.values()[t]).append(' ').append(Math.round(toolAt[t] / 60)).append(" min");
        }
        return s + ", sauber je 10 min: " + java.util.Arrays.toString(cleanedEvery10Min);
    }
}
