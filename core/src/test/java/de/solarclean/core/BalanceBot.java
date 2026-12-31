package de.solarclean.core;

/**
 * Spielt die erste Stunde automatisch: nächstes schmutziges Panel anlaufen, öffnen, immer die
 * schmutzigste Stelle schrubben, am nächsten Hydranten tanken, das billigste Upgrade kaufen.
 */
final class BalanceBot {
    /** Zeit zum Anklicken eines Panels und zum Zurückschalten. */
    private static final float SELECT_SECONDS = 1.8f;
    /** Ein Mensch trifft nicht immer die schmutzigste Stelle. */
    private static final float SKILL = 0.6f;

    double firstBuy = -1;
    final double[] toolAt = new double[Tool.values().length];
    final int[] cleanedEvery10Min = new int[6];

    static void scrubWorst(Game g, CloseUp view, float dt) {
        int column = 0, row = 0;
        float worst = 0;
        for (int r = 0; r < CloseUp.ROWS; r++) {
            for (int c = 0; c < CloseUp.COLUMNS; c++) {
                if (view.cell(c, r) > worst) {
                    worst = view.cell(c, r);
                    column = c;
                    row = r;
                }
            }
        }
        g.scrub(view, (column + 0.5f) / CloseUp.COLUMNS, (row + 0.5f) / CloseUp.ROWS, dt);
    }

    static BalanceBot run(WorldSize size, long seed) {
        BalanceBot bot = new BalanceBot();
        Game g = new Game(size, seed);
        float x = 0, z = 0, dt = 0.1f, pause = 0;
        int target = -1;
        CloseUp view = null;
        boolean refilling = false;
        for (int step = 0; step < 36_000; step++) {
            double time = step * (double) dt;
            if (g.water() <= 0) {
                refilling = true;
                view = null;
            }
            if (refilling && (g.water() >= g.tankCapacity()
                    || (g.money() <= 0 && g.water() >= g.tankCapacity() * Game.EMERGENCY_FILL - 0.01f))) {
                refilling = false;
            }
            if (view != null && g.world().dirt(view.panel()) <= 0) view = null;
            if (refilling) {
                float tx = g.hydrantX(x), tz = g.hydrantZ(z);
                float distance = (float) Math.hypot(tx - x, tz - z);
                if (distance > Game.HYDRANT_RADIUS * 0.9f) {
                    float move = Math.min(g.speed() * dt, distance);
                    x += (tx - x) / distance * move;
                    z += (tz - z) / distance * move;
                } else {
                    g.refill(dt);
                }
            } else if (view != null) {
                scrubWorst(g, view, dt * SKILL);
            } else {
                if (target < 0 || g.world().dirt(target) <= 0) {
                    target = g.world().nearestDirty(x, z);
                    pause = SELECT_SECONDS;
                }
                float tx = g.world().x(target), tz = g.world().z(target);
                float distance = (float) Math.hypot(tx - x, tz - z);
                if (distance > Game.SELECT_REACH) {
                    float move = Math.min(g.speed() * dt, distance);
                    x += (tx - x) / distance * move;
                    z += (tz - z) / distance * move;
                } else if ((pause -= dt) <= 0) {
                    view = g.open(target);
                }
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
