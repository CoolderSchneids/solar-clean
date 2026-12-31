package de.solarclean.game;

import de.solarclean.core.Device;
import de.solarclean.core.Game;
import de.solarclean.core.Tool;
import de.solarclean.core.Upgrade;
import de.solarclean.core.WorldSize;
import java.util.Locale;

/** Alle sichtbaren Namen und Erklärungen, Deutsch (Standard) und Englisch. */
final class Texts {
    boolean english;

    String t(String german, String englishText) {
        return english ? englishText : german;
    }

    /** Große Zahlen lesbar machen. */
    String number(double value) {
        Locale locale = locale();
        if (value >= 1e12) return String.format(locale, "%.2f " + t("Bio.", "T"), value / 1e12);
        if (value >= 1e9) return String.format(locale, "%.2f " + t("Mrd.", "B"), value / 1e9);
        if (value >= 1e6) return String.format(locale, "%.2f " + t("Mio.", "M"), value / 1e6);
        return String.format(locale, "%,d", (long) value);
    }

    private Locale locale() {
        return english ? Locale.US : Locale.GERMANY;
    }

    private String decimal(double value, int digits) {
        return String.format(locale(), "%." + digits + "f", value);
    }

    String percent(double share) {
        return decimal(share * 100, 2) + " %";
    }

    String tool(Tool tool) {
        return switch (tool) {
            case SPRAY_BOTTLE -> t("Sprühflasche", "Spray bottle");
            case WATERING_CAN -> t("Gießkanne", "Watering can");
            case HOSE -> t("Gartenschlauch", "Garden hose");
            case PRESSURE_WASHER -> t("Hochdruckreiniger", "Pressure washer");
        };
    }

    String tab(Device device) {
        return switch (device) {
            case SPRAY_BOTTLE -> t("Flasche", "Bottle");
            case WATERING_CAN -> t("Gießkanne", "Can");
            case HOSE -> t("Schlauch", "Hose");
            case PRESSURE_WASHER -> t("Hochdruck", "Washer");
            case DRONE -> t("Drohnen", "Drones");
            case GEAR -> t("Ausrüstung", "Gear");
            case PARK -> t("Solarpark", "Park");
        };
    }

    String about(Device device) {
        return switch (device) {
            case SPRAY_BOTTLE -> t("Dein erstes Werkzeug. Klein und schwach, aber treu.",
                    "Your first tool. Small and weak, but loyal.");
            case WATERING_CAN -> t("Breiterer Pinsel als die Flasche und putzt 2 Panels auf einmal.",
                    "A wider brush than the bottle and 2 panels at once.");
            case HOSE -> t("Viel Druck, großer Pinsel, 4 Panels auf einmal.",
                    "Strong pressure, big brush, 4 panels at once.");
            case PRESSURE_WASHER -> t("Die große Keule: riesiger Pinsel, sehr viel Kraft, 8 Panels auf einmal.",
                    "The big one: huge brush, lots of power, 8 panels at once.");
            case DRONE -> t("Drohnen fliegen selbstständig los und putzen, während du etwas anderes machst.",
                    "Drones fly off on their own and clean while you do something else.");
            case GEAR -> t("Alles, was deine Figur schneller und ausdauernder macht.",
                    "Everything that makes you faster and last longer.");
            case PARK -> t("Mehr Geld und stärkere Kettenreaktionen für den ganzen Park.",
                    "More money and stronger chain reactions for the whole park.");
        };
    }

    String upgrade(Upgrade u) {
        return switch (u) {
            case BOTTLE_PUMP -> t("Pumpzerstäuber", "Pump sprayer");
            case BOTTLE_CONE -> t("Sprühkegel", "Spray cone");
            case BOTTLE_VALVE -> t("Sparventil", "Saver valve");
            case CAN_UNLOCK -> t("Gießkanne kaufen", "Buy watering can");
            case CAN_SPOUT -> t("Weiter Ausguss", "Wide spout");
            case CAN_ROSE -> t("Brausekopf", "Rose head");
            case CAN_RACK -> t("Zweite Tülle", "Second spout");
            case HOSE_UNLOCK -> t("Gartenschlauch kaufen", "Buy garden hose");
            case HOSE_PRESSURE -> t("Leitungsdruck", "Line pressure");
            case HOSE_FAN -> t("Fächerdüse", "Fan nozzle");
            case HOSE_RACK -> t("Verteilerstück", "Splitter");
            case WASHER_UNLOCK -> t("Hochdruckreiniger kaufen", "Buy pressure washer");
            case WASHER_PUMP -> t("Turbopumpe", "Turbo pump");
            case WASHER_SURFACE -> t("Flächenreiniger", "Surface cleaner");
            case WASHER_RACK -> t("Breiter Waschbalken", "Wide wash bar");
            case WASHER_FOAM -> t("Aktivschaum", "Active foam");
            case DRONE -> t("Neue Drohne", "New drone");
            case DRONE_ROTOR -> t("Starke Rotoren", "Strong rotors");
            case DRONE_NOZZLE -> t("Drohnendüse", "Drone nozzle");
            case DRONE_BOOM -> t("Sprühbalken", "Spray boom");
            case BOOTS -> t("Schnelle Stiefel", "Fast boots");
            case TANK -> t("Größerer Tank", "Bigger tank");
            case COUPLING -> t("Schnellkupplung", "Quick coupling");
            case TARIFF -> t("Stromtarif", "Power tariff");
            case CHAIN -> t("Stärkere Kette", "Stronger chain");
            case BONUS -> t("Strangprämie", "String bonus");
        };
    }

    String explain(Upgrade u) {
        return switch (u) {
            case BOTTLE_PUMP, CAN_SPOUT, HOSE_PRESSURE, WASHER_PUMP -> t(
                    "Mehr Putzkraft: Jedes Panel wird schneller sauber.", "More power: every panel gets clean faster.");
            case BOTTLE_CONE, CAN_ROSE, HOSE_FAN, WASHER_SURFACE -> t(
                    "Größerer Pinsel: In der Großansicht schrubbst du mehr Fläche auf einmal.",
                    "Bigger brush: you scrub more area at once in the close-up.");
            case CAN_RACK, HOSE_RACK, WASHER_RACK -> t(
                    "Beim Schrubben wird ein weiteres Panel in der Reihe mitgeputzt.",
                    "One more panel in the row is cleaned while you scrub.");
            case BOTTLE_VALVE -> t("Weniger Wasserverbrauch: Du musst seltener zum Hydranten.",
                    "Less water use: fewer trips to the hydrant.");
            case CAN_UNLOCK -> t("Breiterer Pinsel, mehr Kraft, 2 Panels gleichzeitig. Wird sofort ausgerüstet.",
                    "Wider brush, more power, 2 panels at once. Equipped right away.");
            case HOSE_UNLOCK -> t("Großer Pinsel, viel Kraft, 4 Panels gleichzeitig. Wird sofort ausgerüstet.",
                    "Big brush, lots of power, 4 panels at once. Equipped right away.");
            case WASHER_UNLOCK -> t("Das stärkste Werkzeug im Park: 8 Panels gleichzeitig. Wird sofort ausgerüstet.",
                    "The strongest tool in the park: 8 panels at once. Equipped right away.");
            case WASHER_FOAM -> t("Schlamm und Kalk lösen sich schneller.", "Mud and limescale come off faster.");
            case DRONE -> t("Eine weitere Drohne, die selbstständig schmutzige Stränge sucht und putzt.",
                    "Another drone that finds and cleans dirty strings on its own.");
            case DRONE_ROTOR -> t("Drohnen fliegen schneller zum nächsten Strang.",
                    "Drones fly to the next string faster.");
            case DRONE_NOZZLE -> t("Drohnen putzen kräftiger.", "Drones clean harder.");
            case DRONE_BOOM -> t("Drohnen putzen mehrere Panels gleichzeitig.",
                    "Drones clean several panels at once.");
            case BOOTS -> t("Du läufst schneller durch den Park.", "You walk faster through the park.");
            case TANK -> t("Mehr Wasser pro Füllung.", "More water per fill.");
            case COUPLING -> t("Am Hydranten ist der Tank schneller voll.", "The tank fills faster at hydrants.");
            case TARIFF -> t("Jedes saubere Panel bringt mehr Geld, auch das laufende Einkommen.",
                    "Every clean panel earns more, including passive income.");
            case CHAIN -> t("Ist ein Strang komplett sauber, putzt die Welle die Nachbarstränge stärker mit.",
                    "A finished string sends a stronger wave over its neighbours.");
            case BONUS -> t("Höhere Prämie, wenn du einen ganzen Strang fertig hast.",
                    "Higher reward when you finish a whole string.");
        };
    }

    /** Wirkung als Text, z. B. "Zielkreis: 0,55 m → 0,59 m". */
    String change(Game game, Upgrade u) {
        int level = game.level(u);
        String label = switch (u) {
            case BOTTLE_PUMP, CAN_SPOUT, HOSE_PRESSURE, WASHER_PUMP, DRONE_NOZZLE -> t("Putzkraft", "Power");
            case BOTTLE_CONE, CAN_ROSE, HOSE_FAN, WASHER_SURFACE -> t("Pinselbreite", "Brush width");
            case CAN_RACK, HOSE_RACK, WASHER_RACK, DRONE_BOOM -> t("Panels gleichzeitig", "Panels at once");
            case BOTTLE_VALVE -> t("Wasser je Staubpanel", "Water per dusty panel");
            case CAN_UNLOCK, HOSE_UNLOCK, WASHER_UNLOCK -> "";
            case WASHER_FOAM -> t("Bonus auf Schlamm und Kalk", "Bonus on mud and limescale");
            case DRONE -> t("Drohnen", "Drones");
            case DRONE_ROTOR, BOOTS -> t("Tempo", "Speed");
            case TANK -> t("Tank", "Tank");
            case COUPLING -> t("Füllzeit", "Fill time");
            case TARIFF -> t("Einnahmen", "Income");
            case CHAIN -> t("Wellenstärke", "Wave strength");
            case BONUS -> t("Prämie", "Bonus");
        };
        if (u.isUnlock()) return "";
        String now = amount(u, game.effect(u, level));
        if (level >= u.maxLevel) return label + ": " + now;
        return label + ": " + now + "  →  " + amount(u, game.effect(u, level + 1));
    }

    private String amount(Upgrade u, double v) {
        return switch (u) {
            case BOTTLE_PUMP, CAN_SPOUT, HOSE_PRESSURE, WASHER_PUMP, DRONE_NOZZLE, CHAIN -> decimal(v, 2);
            case BOTTLE_CONE, CAN_ROSE, HOSE_FAN, WASHER_SURFACE -> decimal(v * Game.BRUSH_SCALE * 200, 0) + " cm";
            case CAN_RACK, HOSE_RACK, WASHER_RACK -> decimal(v, 0);
            case BOTTLE_VALVE -> decimal(v, 2) + " l";
            case CAN_UNLOCK, HOSE_UNLOCK, WASHER_UNLOCK, DRONE, DRONE_BOOM -> decimal(v, 0);
            case WASHER_FOAM, TARIFF -> decimal(v, 0) + " %";
            case DRONE_ROTOR, BOOTS -> decimal(v, 1) + " m/s";
            case TANK -> number(v) + " l";
            case COUPLING -> decimal(v, 1) + " s";
            case BONUS -> decimal(v, 1) + "×";
        };
    }

    String size(WorldSize size) {
        return switch (size) {
            case SMALL -> t("Klein", "Small");
            case MEDIUM -> t("Mittel", "Medium");
            case LARGE -> t("Groß", "Large");
        };
    }

    int plannedHours(WorldSize size) {
        return switch (size) {
            case SMALL -> 4;
            case MEDIUM -> 12;
            case LARGE -> 24;
        };
    }

    String quality(int q) {
        return switch (q) {
            case 0 -> t("Niedrig", "Low");
            case 1 -> t("Mittel", "Medium");
            case 2 -> t("Hoch", "High");
            default -> "Ultra";
        };
    }
}
