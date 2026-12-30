package de.solarclean.game;

import de.solarclean.core.Game;
import de.solarclean.core.World;

/**
 * NUR ZUM TESTEN. Zum Entfernen: CHEATS auf false setzen, oder diese Datei löschen und die Stellen
 * entfernen, die der Compiler dann meldet.
 */
final class Dev {
    static final boolean CHEATS = true;

    /** Verzehnfacht das Geld, gibt mindestens 1000 dazu. */
    static void money(Game game) {
        game.addMoney(Math.max(1000, game.money() * 9));
    }

    /** Putzt ungefähr 95 % aller noch schmutzigen Stränge, um Karte und Endspiel zu testen. */
    static void cleanMost(Game game) {
        World world = game.world();
        for (int s = 0; s < world.stringCount(); s++) {
            if (!world.stringClean(s) && (s * 7919L) % 100 >= 5) game.cleanString(s);
        }
    }
}
