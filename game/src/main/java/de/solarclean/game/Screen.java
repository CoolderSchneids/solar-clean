package de.solarclean.game;

/** Welche Oberfläche gerade zu sehen ist. */
enum Screen {
    TITLE, NEW_GAME, SETTINGS, HELP, CREDITS, PLAY, PAUSE, UPGRADES, MAP;

    /** Läuft die Spielwelt weiter (Drohnen, Einkommen)? */
    boolean running() {
        return this == PLAY || this == UPGRADES || this == MAP;
    }
}
