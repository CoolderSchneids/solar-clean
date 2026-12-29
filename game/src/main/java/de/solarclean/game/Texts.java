package de.solarclean.game;

import de.solarclean.core.Tool;
import de.solarclean.core.Upgrade;
import de.solarclean.core.WorldSize;

/** Alle sichtbaren Texte, Deutsch (Standard) und Englisch. */
final class Texts {
    boolean english;

    String t(String german, String englishText) {
        return english ? englishText : german;
    }

    String upgrade(Upgrade u) {
        return switch (u) {
            case TOOL -> t("Neues Werkzeug", "New tool");
            case PRESSURE -> t("Wasserdruck", "Water pressure");
            case NOZZLE -> t("Breitere Düse", "Wider nozzle");
            case TANK -> t("Größerer Tank", "Bigger tank");
            case BOOTS -> t("Schnelle Stiefel", "Fast boots");
            case CHAIN -> t("Stärkere Kette", "Stronger chain");
            case TARIFF -> t("Stromtarif", "Power tariff");
            case DRONE -> t("Putzdrohne", "Cleaning drone");
        };
    }

    String tool(Tool tool) {
        return switch (tool) {
            case SPRAY_BOTTLE -> t("Sprühflasche", "Spray bottle");
            case WATERING_CAN -> t("Gießkanne", "Watering can");
            case HOSE -> t("Gartenschlauch", "Garden hose");
            case PRESSURE_WASHER -> t("Hochdruckreiniger", "Pressure washer");
        };
    }

    String size(WorldSize size) {
        return switch (size) {
            case SMALL -> t("Klein", "Small");
            case MEDIUM -> t("Mittel", "Medium");
            case LARGE -> t("Groß", "Large");
        };
    }
}
