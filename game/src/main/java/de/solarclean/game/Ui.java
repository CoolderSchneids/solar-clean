package de.solarclean.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import de.solarclean.core.CloseUp;
import de.solarclean.core.Device;
import de.solarclean.core.DirtType;
import de.solarclean.core.Game;
import de.solarclean.core.Upgrade;
import de.solarclean.core.World;
import de.solarclean.core.WorldSize;
import de.solarclean.game.Hud.Size;

/** Alle Bildschirme und Anzeigen über der 3D-Ansicht. */
final class Ui {
    private static final Color DIM = new Color(0.02f, 0.05f, 0.09f, 0.55f);
    private static final Color BACK = new Color(0.03f, 0.07f, 0.12f, 0.92f);
    private static final Color CARD = new Color(0.09f, 0.16f, 0.25f, 0.98f);
    private static final Color EDGE = new Color(0.30f, 0.50f, 0.70f, 0.9f);
    private static final Color BLUE = new Color(0.13f, 0.33f, 0.54f, 1f);
    private static final Color ACTIVE = new Color(0.20f, 0.50f, 0.78f, 1f);
    private static final Color GREEN = new Color(0.12f, 0.55f, 0.28f, 1f);
    private static final Color GREY = new Color(0.20f, 0.23f, 0.28f, 1f);
    private static final Color GOLD = new Color(1f, 0.85f, 0.35f, 1f);
    private static final Color WATER = new Color(0.25f, 0.65f, 1f, 1f);
    private static final Color SOFT = new Color(0.76f, 0.83f, 0.91f, 1f);
    private static final Color CYAN = new Color(0.55f, 0.95f, 1f, 1f);

    private final SolarCleanApp app;
    private final Hud hud;
    private final Texts texts;
    /** Gewählter Reiter im Upgrade-Menü. */
    Device tab = Device.SPRAY_BOTTLE;

    Ui(SolarCleanApp app, Hud hud) {
        this.app = app;
        this.hud = hud;
        this.texts = app.texts;
    }

    private String t(String german, String english) {
        return texts.t(german, english);
    }

    void draw() {
        hud.begin(!Gdx.input.isCursorCatched());
        switch (app.screen) {
            case TITLE -> title();
            case NEW_GAME -> newGame();
            case SETTINGS -> settings();
            case HELP -> help();
            case CREDITS -> credits();
            case PLAY -> play();
            case CLEAN -> clean();
            case PAUSE -> pause();
            case UPGRADES -> upgrades();
            case MAP -> map();
        }
        hud.draw();
    }

    // --- Startbildschirm -----------------------------------------------------------------

    private void title() {
        float w = hud.width, h = hud.height, cx = w / 2;
        hud.box(0, 0, w, h, new Color(0.02f, 0.05f, 0.09f, 0.32f));
        hud.box(cx - 340, 0, 680, h, new Color(0.02f, 0.05f, 0.09f, 0.5f));
        hud.center(cx, h - 42, Size.TITLE, GOLD, "Solar Clean");
        hud.center(cx, h - 140, Size.NORMAL, Color.WHITE,
                t("Bring Onkel Herberts Solarpark zum Glänzen", "Make Uncle Herbert's solar park shine"));
        float y = h - 196;
        if (app.hasSave) {
            Game g = app.game;
            hud.center(cx, y, Size.SMALL, SOFT, t("Spielstand: Welt ", "Save: world ")
                    + texts.size(g.world().size()) + " · " + texts.percent(share()) + t(" sauber", " clean"));
        }
        y -= 34;
        if (app.hasSave) y = menuButton(cx, y, t("Weiterspielen", "Continue"), GREEN, app::continueGame);
        y = menuButton(cx, y, t("Neues Spiel", "New game"), app.hasSave ? BLUE : GREEN,
                () -> app.open(Screen.NEW_GAME));
        y = menuButton(cx, y, t("So wird gespielt", "How to play"), BLUE, () -> app.openSub(Screen.HELP));
        y = menuButton(cx, y, t("Einstellungen", "Settings"), BLUE, () -> app.openSub(Screen.SETTINGS));
        y = menuButton(cx, y, "Credits", BLUE, () -> app.openSub(Screen.CREDITS));
        menuButton(cx, y, t("Beenden", "Quit"), GREY, () -> Gdx.app.exit());
        hud.text(14, 28, Size.SMALL, SOFT, t("Prototyp 0.4", "Prototype 0.4"));
    }

    private float menuButton(float cx, float top, String label, Color color, Runnable action) {
        hud.button(cx - 190, top - 54, 380, 54, label, Size.NORMAL, color, action);
        return top - 66;
    }

    private void newGame() {
        float w = hud.width, h = hud.height, cx = w / 2;
        hud.box(0, 0, w, h, DIM);
        if (app.pendingSize != null) {
            hud.panel(cx - 320, h / 2 - 120, 640, 240, BACK, EDGE);
            hud.center(cx, h / 2 + 90, Size.LARGE, GOLD, t("Neu anfangen?", "Start over?"));
            hud.center(cx, h / 2 + 30, Size.NORMAL, Color.WHITE,
                    t("Dein alter Spielstand wird überschrieben.", "Your old save will be overwritten."));
            hud.button(cx - 290, h / 2 - 90, 280, 54, t("Ja, neu anfangen", "Yes, start over"), Size.NORMAL, GREEN,
                    () -> app.startNew(app.pendingSize));
            hud.button(cx + 10, h / 2 - 90, 280, 54, t("Abbrechen", "Cancel"), Size.NORMAL, GREY,
                    () -> app.pendingSize = null);
            return;
        }
        hud.center(cx, h - 50, Size.LARGE, GOLD, t("Wähle die Größe der Welt", "Choose the world size"));
        float x = cx - 540, y = h / 2 - 190;
        for (WorldSize size : WorldSize.values()) {
            hud.panel(x, y, 340, 390, CARD, EDGE);
            hud.center(x + 170, y + 366, Size.LARGE, Color.WHITE, texts.size(size));
            hud.center(x + 170, y + 306, Size.NORMAL, CYAN, texts.number(size.panels) + " Panels");
            hud.center(x + 170, y + 264, Size.NORMAL, GOLD,
                    t("ca. ", "approx. ") + texts.plannedHours(size) + t(" Stunden", " hours"));
            String about = switch (size) {
                case SMALL -> t("Zum Kennenlernen oder für ein langes Wochenende.",
                        "To get to know the game, or for a long weekend.");
                case MEDIUM -> t("Die normale Partie mit allen Werkzeugen und vielen Drohnen.",
                        "The regular run with all tools and lots of drones.");
                case LARGE -> t("Der komplette Solarpark. Für alle, die nicht aufhören können.",
                        "The whole solar park. For those who cannot stop.");
            };
            hud.wrapped(x + 24, y + 210, 292, Size.SMALL, SOFT, about);
            hud.button(x + 30, y + 24, 280, 58, t("Starten", "Start"), Size.NORMAL, GREEN, () -> app.choose(size));
            x += 370;
        }
        hud.center(cx, y - 24, Size.SMALL, SOFT, t(
                "Die Stundenangaben sind das Ziel. Das Feintuning für lange Partien kommt noch.",
                "The hours are the goal. Fine tuning for long runs is still to come."));
        hud.button(24, 24, 220, 52, t("Zurück [Esc]", "Back [Esc]"), Size.NORMAL, GREY, app::back);
    }

    private void settings() {
        float w = hud.width, h = hud.height, cx = w / 2, top = h / 2 + 294;
        Settings s = app.settings;
        hud.box(0, 0, w, h, DIM);
        hud.panel(cx - 350, top - 588, 700, 588, BACK, EDGE);
        hud.center(cx, top - 24, Size.LARGE, GOLD, t("Einstellungen", "Settings"));
        float y = top - 100;
        row(cx, y, t("Grafik", "Graphics"));
        stepper(cx, y, texts.quality(s.quality),
                () -> s.quality = Math.max(0, s.quality - 1),
                () -> s.quality = Math.min(Settings.RANGES.length - 1, s.quality + 1));
        y -= 68;
        row(cx, y, t("Sprache", "Language"));
        toggle(cx, y, s.english ? "English" : "Deutsch", () -> s.english = !s.english);
        y -= 68;
        row(cx, y, t("Ton", "Sound"));
        toggle(cx, y, s.sound ? t("An", "On") : t("Aus", "Off"), () -> s.sound = !s.sound);
        y -= 68;
        row(cx, y, t("Lautstärke", "Volume"));
        stepper(cx, y, s.volume + " %",
                () -> s.volume = Math.max(0, s.volume - 10),
                () -> s.volume = Math.min(100, s.volume + 10));
        y -= 68;
        row(cx, y, t("Vollbild (F11)", "Fullscreen (F11)"));
        toggle(cx, y, s.fullscreen ? t("An", "On") : t("Aus", "Off"), app::toggleFullscreen);
        y -= 68;
        row(cx, y, t("Ego-Ansicht (V)", "First person (V)"));
        toggle(cx, y, s.firstPerson ? t("An", "On") : t("Aus", "Off"), app::toggleFirstPerson);
        hud.button(cx - 130, top - 568, 260, 54, t("Zurück [Esc]", "Back [Esc]"), Size.NORMAL, GREEN, app::back);
    }

    private void row(float cx, float y, String label) {
        hud.text(cx - 310, y - 12, Size.NORMAL, Color.WHITE, label);
    }

    private void toggle(float cx, float y, String value, Runnable action) {
        hud.button(cx + 40, y - 50, 270, 50, value, Size.NORMAL, BLUE, () -> {
            action.run();
            app.applySettings();
        });
    }

    private void stepper(float cx, float y, String value, Runnable less, Runnable more) {
        hud.button(cx + 40, y - 50, 56, 50, "–", Size.LARGE, BLUE, () -> {
            less.run();
            app.applySettings();
        });
        hud.center(cx + 175, y - 12, Size.NORMAL, CYAN, value);
        hud.button(cx + 254, y - 50, 56, 50, "+", Size.LARGE, BLUE, () -> {
            more.run();
            app.applySettings();
        });
    }

    private void help() {
        float w = hud.width, h = hud.height;
        float x = w / 2 - 570, y = h / 2 - 340;
        hud.box(0, 0, w, h, DIM);
        hud.panel(x, y, 1140, 680, BACK, EDGE);
        hud.center(w / 2, y + 660, Size.LARGE, GOLD, t("So wird gespielt", "How to play"));
        String[][] left = {
            {t("Dein Ziel", "Your goal"), t("Putze alle Solarpanels im Park. Jedes saubere Panel bringt Geld und "
                    + "liefert danach laufend Strom.",
                    "Clean every solar panel. Each clean panel pays money and then keeps producing power.")},
            {t("Putzen", "Cleaning"), t("Klicke ein Panel an (blau markiert, höchstens 7 m entfernt). In der "
                    + "Großansicht Maustaste halten und jeden Fleck wegschrubben. Esc geht zurück.",
                    "Click a panel (blue, at most 7 m away). In the close-up hold the mouse button and scrub off "
                    + "every stain. Esc goes back.")},
            {t("Steuerung", "Controls"), t("WASD laufen · rechte Maustaste drehen · Mausrad Zoom · V Ego-Ansicht "
                    + "· Esc Pause", "WASD walk · right mouse rotates · wheel zooms · V first person · Esc pauses")},
            {t("Wasser", "Water"), t("Wasser wird nur verbraucht, wenn wirklich Dreck abgeht. Am roten Hydranten "
                    + "tankst du für 0,20 € je Liter. Ohne Geld gibt es eine kleine Notfüllung.",
                    "Water is only used when dirt comes off. Red hydrants refill for €0.20 per litre. "
                    + "Without money you get a small emergency fill.")},
        };
        String[][] right = {
            {t("Kettenreaktion", "Chain reaction"), t("Zehn Panels bilden einen Strang. Ist er komplett sauber, "
                    + "gibt es eine Prämie und eine Welle putzt die Nachbarn an.",
                    "Ten panels form a string. Finish it for a bonus and a wave that cleans its neighbours.")},
            {t("Upgrades (U)", "Upgrades (U)"), t("Jedes Werkzeug hat eigene Verbesserungen. Später kaufst du "
                    + "Drohnen, die für dich putzen.",
                    "Every tool has its own upgrades. Later you buy drones that clean for you.")},
            {t("Karte (M)", "Map (M)"), t("Zeigt den ganzen Park von oben. Orange ist noch schmutzig. Ein Klick "
                    + "setzt eine Markierung, die dich hinführt.",
                    "Shows the whole park. Orange is still dirty. Click to set a marker that guides you.")},
            {t("Gisela, die Taube", "Gisela the pigeon"), t("Manchmal verschmutzt sie einen sauberen Strang. "
                    + "Putzt du ihn in 60 Sekunden, gibt es fünffachen Lohn.",
                    "Sometimes she soils a clean string. Clean it within 60 seconds for 5x reward.")},
        };
        sections(x + 40, y + 590, left);
        sections(x + 590, y + 590, right);
        hud.button(w / 2 - 130, y + 20, 260, 54, t("Zurück [Esc]", "Back [Esc]"), Size.NORMAL, GREEN, app::back);
    }

    private void sections(float x, float top, String[][] sections) {
        for (String[] section : sections) {
            hud.text(x, top, Size.NORMAL, CYAN, section[0]);
            float height = hud.wrapped(x, top - 34, 510, Size.SMALL, Color.WHITE, section[1]);
            top -= Math.max(122, height + 52);
        }
    }

    private void credits() {
        float w = hud.width, h = hud.height, cx = w / 2;
        hud.box(0, 0, w, h, DIM);
        hud.panel(cx - 360, h / 2 - 180, 720, 360, BACK, EDGE);
        hud.center(cx, h / 2 + 152, Size.LARGE, GOLD, "Credits");
        String[] lines = {
            t("Spielidee: Tim", "Game idea: Tim"),
            t("Programmierung: Claude", "Programming: Claude"),
            t("Technik: Java und libGDX", "Built with Java and libGDX"),
            t("Schrift: DejaVu Sans", "Font: DejaVu Sans"),
            t("Grafik und Geräusche: im Spiel selbst erzeugt", "Graphics and sounds: generated by the game"),
        };
        for (int i = 0; i < lines.length; i++) {
            hud.center(cx, h / 2 + 80 - i * 36, Size.NORMAL, Color.WHITE, lines[i]);
        }
        hud.button(cx - 130, h / 2 - 160, 260, 54, t("Zurück [Esc]", "Back [Esc]"), Size.NORMAL, GREEN, app::back);
    }

    private void pause() {
        float w = hud.width, h = hud.height, cx = w / 2, top = h / 2 + 280;
        hud.box(0, 0, w, h, DIM);
        hud.panel(cx - 230, top - 560, 460, 560, BACK, EDGE);
        hud.center(cx, top - 22, Size.LARGE, GOLD, "Pause");
        float y = top - 80;
        y = menuButton(cx, y, t("Weiterspielen", "Continue"), GREEN, app::continueGame);
        y = menuButton(cx, y, "Upgrades [U]", BLUE, () -> app.open(Screen.UPGRADES));
        y = menuButton(cx, y, t("Karte [M]", "Map [M]"), BLUE, () -> app.open(Screen.MAP));
        y = menuButton(cx, y, t("Einstellungen", "Settings"), BLUE, () -> app.openSub(Screen.SETTINGS));
        y = menuButton(cx, y, t("So wird gespielt", "How to play"), BLUE, () -> app.openSub(Screen.HELP));
        y = menuButton(cx, y, t("Hauptmenü", "Main menu"), GREY, app::toTitle);
        menuButton(cx, y, t("Speichern und beenden", "Save and quit"), GREY, () -> Gdx.app.exit());
    }

    // --- Anzeige im Spiel ----------------------------------------------------------------

    private double share() {
        return app.game.cleanedPanels() / (double) app.game.world().panelCount();
    }

    private boolean affordable(Device device) {
        Game g = app.game;
        for (Upgrade u : Upgrade.values()) {
            if (device != null && u.device != device) continue;
            if (g.available(u) && g.level(u) < u.maxLevel && g.money() >= g.cost(u)) return true;
        }
        return false;
    }

    private void play() {
        float w = hud.width, h = hud.height;
        Game g = app.game;

        // Links: Geld, Werkzeug, Wasser
        hud.panel(12, h - 140, 320, 128, BACK, EDGE);
        hud.text(26, h - 22, Size.LARGE, GOLD, "€ " + texts.number(g.money()));
        hud.text(26, h - 66, Size.SMALL, Color.WHITE, texts.tool(g.tool()) + " · " + g.panelsAtOnce()
                + (g.panelsAtOnce() == 1 ? " Panel" : " Panels"));
        waterBar(26, h - 128, 292);
        float left = h - 152;
        if (g.water() < g.tankCapacity() * 0.25f && !app.atHydrant) {
            float dx = g.hydrantX(app.player.x) - app.player.x, dz = g.hydrantZ(app.player.z) - app.player.z;
            hud.text(16, left, Size.NORMAL, WATER, t("Hydrant: ", "Hydrant: ")
                    + Math.round(Math.hypot(dx, dz)) + " m " + app.arrow(dx, dz));
            left -= 32;
        }
        if (app.atHydrant) {
            hud.text(16, left, Size.NORMAL, WATER, g.money() > 0
                    ? t("Tanken: 0,20 € je Liter", "Refilling: €0.20 per litre")
                    : t("Notfüllung (kostenlos, bis 25 %)", "Emergency fill (free, up to 25%)"));
            left -= 32;
        }
        if (app.waypoint != null) {
            float dx = app.waypoint.x - app.player.x, dz = app.waypoint.y - app.player.z;
            hud.text(16, left, Size.NORMAL, GOLD, t("Markierung: ", "Marker: ")
                    + Math.round(Math.hypot(dx, dz)) + " m " + app.arrow(dx, dz));
        }
        if (app.settings.firstPerson) {
            hud.box(w / 2 - 10, h / 2 - 1.5f, 20, 3, Color.WHITE);
            hud.box(w / 2 - 1.5f, h / 2 - 10, 3, 20, Color.WHITE);
        }
        String prompt = g.water() <= 0 ? t("Tank leer! Lauf zu einem Hydranten (roter Pfosten).",
                "Tank empty! Walk to a hydrant (red post).") : switch (app.hoverState) {
            case 1 -> t("Klick: Panel putzen", "Click: clean panel");
            case 2 -> t("Zu weit weg", "Too far away");
            case 3 -> t("Schon sauber", "Already clean");
            default -> null;
        };
        if (prompt != null) hud.center(w / 2, 190, Size.NORMAL, g.water() <= 0 ? WATER : Color.WHITE, prompt);

        // Mitte: Fortschritt
        float bar = Math.min(400, w - 880), bx = w / 2 - bar / 2;
        hud.panel(bx - 10, h - 92, bar + 20, 80, BACK, EDGE);
        hud.center(w / 2, h - 20, Size.NORMAL, Color.WHITE, texts.percent(share()) + t(" sauber", " clean"));
        hud.box(bx, h - 62, bar, 14, GREY);
        hud.box(bx, h - 62, (float) (bar * share()), 14, GREEN);
        hud.center(w / 2, h - 66, Size.SMALL, SOFT,
                texts.number(g.cleanedPanels()) + " / " + texts.number(g.world().panelCount()) + " Panels");

        // Rechts: Knöpfe
        hud.button(w - 428, h - 62, 164, 50, "Upgrades [U]", Size.SMALL, affordable(null) ? GREEN : BLUE,
                () -> app.open(Screen.UPGRADES));
        hud.button(w - 256, h - 62, 118, 50, t("Karte [M]", "Map [M]"), Size.SMALL, BLUE,
                () -> app.open(Screen.MAP));
        hud.button(w - 130, h - 62, 118, 50, t("Menü [Esc]", "Menu [Esc]"), Size.SMALL, BLUE,
                () -> app.open(Screen.PAUSE));

        if (app.messageTimer > 0) {
            float text = hud.measure(720, Size.NORMAL, app.message);
            hud.panel(w / 2 - 376, 52, 752, text + 32, BACK, EDGE);
            hud.wrapped(w / 2 - 360, 52 + text + 17, 720, Size.NORMAL, GOLD, app.message);
        }
        hud.text(14, 30, Size.SMALL, Color.WHITE, app.settings.firstPerson
                ? t("WASD laufen · Maus umsehen · Klick putzen · V Außenansicht · U Upgrades · M Karte · Esc Menü",
                        "WASD walk · Mouse look · Click clean · V third person · U upgrades · M map · Esc menu")
                : t("WASD laufen · Klick auf Panel putzen · Rechte Maus drehen · V Ego-Ansicht · U Upgrades · M Karte",
                        "WASD walk · Click panel to clean · Right mouse rotate · V first person · U upgrades · M map"));
    }

    private void waterBar(float x, float y, float width) {
        Game g = app.game;
        hud.box(x, y, width, 26, GREY);
        hud.box(x, y, width * Math.min(1, g.water() / g.tankCapacity()), 26, BLUE);
        hud.center(x + width / 2, y + 20, Size.SMALL, Color.WHITE, t("Wasser ", "Water ")
                + Math.round(g.water()) + " / " + Math.round(g.tankCapacity()) + " l");
    }

    // --- Großansicht eines Panels --------------------------------------------------------

    private String dirtName(DirtType type) {
        return switch (type) {
            case DUST -> t("Staub", "Dust");
            case POLLEN -> t("Blütenpollen", "Pollen");
            case MUD -> t("Schlamm", "Mud");
            case LIMESCALE -> t("Kalk", "Limescale");
        };
    }

    private void clean() {
        float w = hud.width, h = hud.height;
        Game g = app.game;
        CloseUpView view = app.closeUp;
        CloseUp panel = view.view;
        float px = CloseUpView.left(hud), py = CloseUpView.bottom(hud);
        float pw = CloseUpView.width(hud), ph = CloseUpView.height(hud);
        hud.box(0, 0, w, h, new Color(0.02f, 0.05f, 0.09f, 0.78f));

        // Überschrift und Fortschritt dieses Panels
        float share = view.progress(g);
        hud.center(w / 2, h - 16, Size.NORMAL, Color.WHITE, dirtName(view.type(g)) + " · "
                + (int) (share * 100) + " %" + t(" geschafft", " done"));
        hud.box(w / 2 - 200, h - 62, 400, 14, GREY);
        hud.box(w / 2 - 200, h - 62, 400 * share, 14, GREEN);

        hud.box(px - 12, py - 12, pw + 24, ph + 24, new Color(0.72f, 0.76f, 0.82f, 1));
        hud.box(px - 4, py - 4, pw + 8, ph + 8, new Color(0.30f, 0.33f, 0.38f, 1));
        hud.image(view.texture(), px, py, pw, ph);
        for (int i = 0; i < view.drops.length; i += 5) {
            if (view.drops[i + 4] <= 0) continue;
            hud.box(px + view.drops[i] * pw - 2, py + (1 - view.drops[i + 1]) * ph - 3, 4, 7,
                    new Color(0.80f, 0.93f, 1f, 0.9f));
        }

        // Links: Werkzeug und Wasser
        float side = Math.min(300, px - 60), lx = px - 36 - side;
        hud.panel(lx, py + ph - 190, side, 190, BACK, EDGE);
        hud.text(lx + 16, py + ph - 14, Size.LARGE, GOLD, "€ " + texts.number(g.money()));
        hud.text(lx + 16, py + ph - 60, Size.SMALL, Color.WHITE, texts.tool(g.tool()));
        waterBar(lx + 16, py + ph - 118, side - 32);
        hud.text(lx + 16, py + ph - 140, Size.SMALL, SOFT, t("Am Hydranten: 0,20 €/Liter", "At hydrants: €0.20 per litre"));

        // Rechts: mitgeputzte Panels und Zurück
        float rx = px + pw + 36;
        if (panel.helperCount() > 0) {
            hud.panel(rx, py + ph - 190, side, 190, BACK, EDGE);
            hud.text(rx + 16, py + ph - 14, Size.NORMAL, CYAN, "+" + panel.helperCount()
                    + (panel.helperCount() == 1 ? t(" Panel nebenan", " panel next to it")
                            : t(" Panels nebenan", " panels next to it")));
            hud.text(rx + 16, py + ph - 48, Size.SMALL, SOFT, t("werden mitgeputzt", "are cleaned along"));
            for (int i = 0; i < Math.min(16, panel.helperCount()); i++) {
                float x = rx + 16 + (i % 8) * 32, y = py + ph - 122 - (i / 8) * 46;
                float dirt = g.world().dirt(panel.helper(i)) / g.world().type(panel.helper(i)).hardness;
                hud.box(x, y, 24, 38, new Color(0.62f, 0.70f, 0.82f, 1));
                hud.box(x + 2, y + 2, 20, 34, new Color(0.08f, 0.24f, 0.48f, 1));
                hud.box(x + 2, y + 2, 20, 34 * Math.min(1, dirt), new Color(0.80f, 0.62f, 0.30f, 0.9f));
            }
        }
        hud.button(rx, py, side, 58, t("Zurück [Esc]", "Back [Esc]"), Size.NORMAL, GREY, app::back);

        if (view.done) {
            hud.panel(w / 2 - 200, h / 2 - 70, 400, 130, BACK, GOLD);
            hud.center(w / 2, h / 2 + 40, Size.LARGE, GOLD, t("Sauber!", "Clean!"));
            hud.center(w / 2, h / 2 - 12, Size.NORMAL, Color.WHITE, "+ € " + texts.number(view.earned));
        } else {
            if (g.water() <= 0) {
                hud.panel(w / 2 - 260, h / 2 - 50, 520, 90, BACK, WATER);
                hud.center(w / 2, h / 2 + 22, Size.NORMAL, WATER,
                        t("Tank leer! Zurück und am Hydranten tanken.", "Tank empty! Go back and refill."));
                hud.center(w / 2, h / 2 - 16, Size.SMALL, SOFT, "[Esc]");
            } else {
                float radius = g.brush() * ph / CloseUp.HEIGHT;
                hud.circle(hud.mouseX(), hud.mouseY(), radius, new Color(0.75f, 0.95f, 1f, 0.95f));
            }
            hud.center(w / 2, py - 18, Size.SMALL, Color.WHITE,
                    t("Maustaste halten und über den Dreck schrubben", "Hold the mouse button and scrub the dirt"));
        }
    }

    // --- Upgrades ------------------------------------------------------------------------

    private void upgrades() {
        float w = hud.width, h = hud.height;
        float x = w / 2 - 590, y = h / 2 - 345;
        Game g = app.game;
        hud.box(0, 0, w, h, DIM);
        hud.panel(x, y, 1180, 690, BACK, EDGE);
        hud.text(x + 24, y + 672, Size.LARGE, Color.WHITE, "Upgrades");
        hud.text(x + 260, y + 672, Size.LARGE, GOLD, "€ " + texts.number(g.money()));
        if (Dev.CHEATS) {
            hud.button(x + 700, y + 630, 190, 46, t("TEST: + Geld [F8]", "TEST: + money [F8]"), Size.SMALL,
                    new Color(0.55f, 0.2f, 0.55f, 1), app::cheatMoney);
        }
        hud.button(x + 934, y + 630, 222, 46, t("Schließen [U]", "Close [U]"), Size.NORMAL, GREY, app::continueGame);

        float tabWidth = (1180 - 48 - 6 * 6) / 7f, tx = x + 24;
        for (Device device : Device.values()) {
            boolean selected = device == tab;
            hud.button(tx, y + 560, tabWidth, 50, texts.tab(device), Size.NORMAL, selected ? ACTIVE : GREY,
                    () -> tab = device);
            if (selected) hud.box(tx, y + 554, tabWidth, 6, GOLD);
            if (affordable(device)) hud.box(tx + tabWidth - 14, y + 596, 10, 10, GOLD);
            tx += tabWidth + 6;
        }

        boolean locked = tab.tool != null && !g.owns(tab.tool);
        hud.wrapped(x + 24, y + 536, 860, Size.SMALL, SOFT, texts.about(tab));
        if (tab.tool != null && !locked) {
            boolean equipped = g.tool() == tab.tool;
            hud.button(x + 934, y + 500, 222, 44,
                    equipped ? t("Ausgerüstet", "Equipped") : t("Ausrüsten", "Equip"), Size.NORMAL,
                    equipped ? GREY : GREEN, equipped ? null : () -> app.equip(tab.tool));
        }

        float top = y + 484;
        StringBuilder later = new StringBuilder();
        for (Upgrade u : Upgrade.values()) {
            if (u.device != tab) continue;
            // Freischalt-Karte nur solange das Werkzeug fehlt, die anderen Karten erst danach.
            if (u.isUnlock() != locked) {
                if (locked) later.append(later.isEmpty() ? "" : " · ").append(texts.upgrade(u));
                continue;
            }
            card(x + 24, top, u);
            top -= 114;
        }
        if (locked) {
            hud.wrapped(x + 24, top - 10, 1100, Size.NORMAL, SOFT,
                    t("Danach verfügbar: ", "Unlocks afterwards: ") + later);
        }
    }

    private void card(float x, float top, Upgrade u) {
        Game g = app.game;
        boolean max = g.level(u) >= u.maxLevel, available = g.available(u);
        hud.panel(x, top - 106, 1132, 106, CARD, EDGE);
        String name = texts.upgrade(u);
        hud.text(x + 18, top - 12, Size.NORMAL, Color.WHITE, name);
        if (!u.isUnlock()) {
            hud.text(x + 34 + hud.textWidth(Size.NORMAL, name), top - 15, Size.SMALL, GOLD,
                    t("Stufe ", "Level ") + g.level(u) + " / " + u.maxLevel);
        }
        hud.wrapped(x + 18, top - 46, 850, Size.SMALL, SOFT, texts.explain(u));
        hud.text(x + 18, top - 76, Size.SMALL, CYAN, texts.change(g, u));
        String label;
        if (!available) {
            label = t("Erst: ", "First: ") + texts.tab(Device.values()[u.device.ordinal() - 1]);
        } else if (max) {
            label = t("Maximal", "Max");
        } else {
            label = "€ " + texts.number(Math.ceil(g.cost(u)));
        }
        boolean ready = available && !max && g.money() >= g.cost(u);
        hud.button(x + 896, top - 82, 218, 58, label, Size.NORMAL, ready ? GREEN : GREY,
                ready ? () -> app.buy(u) : null);
    }

    // --- Karte ---------------------------------------------------------------------------

    private void map() {
        float w = hud.width, h = hud.height;
        World world = app.game.world();
        MapView view = app.map;
        hud.box(0, 0, w, h, BACK);
        hud.text(30, h - 22, Size.LARGE, GOLD, t("Karte", "Map"));
        hud.text(160, h - 30, Size.NORMAL, Color.WHITE, t("Noch ", "Still ")
                + texts.number(world.panelCount() - world.cleanedCount()) + t(" Panels in ", " panels in ")
                + texts.number(view.dirtyStrings()) + t(" Strängen schmutzig", " strings dirty"));

        float areaW = w - 380, areaH = h - 100;
        float meters = MapView.width(world), deep = MapView.depth(world);
        float scale = Math.min(areaW / meters, areaH / deep);
        float mw = meters * scale, mh = deep * scale;
        float mx = 30 + (areaW - mw) / 2, my = 24 + (areaH - mh) / 2;
        hud.panel(mx - 4, my - 4, mw + 8, mh + 8, Color.BLACK, EDGE);
        hud.image(view.texture(), mx, my, mw, mh);
        hud.area(mx, my, mw, mh, () -> app.setWaypoint(
                (hud.mouseX() - mx) / scale - meters / 2, deep / 2 - (hud.mouseY() - my) / scale));

        float pulse = 9 + 3 * (float) Math.sin(app.time * 6);
        for (int i = 0; i < view.markerCount(); i++) {
            int panel = view.marker(i) * World.STRING_LENGTH + World.STRING_LENGTH / 2;
            dot(mx + (world.x(panel) + meters / 2) * scale, my + (deep / 2 - world.z(panel)) * scale, pulse,
                    new Color(1f, 0.95f, 0.2f, 1));
        }
        for (Game.Drone d : app.game.drones()) {
            dot(mx + (d.x() + meters / 2) * scale, my + (deep / 2 - d.z()) * scale, 6, CYAN);
        }
        if (app.waypoint != null) {
            float px = mx + (app.waypoint.x + meters / 2) * scale, py = my + (deep / 2 - app.waypoint.y) * scale;
            hud.box(px - 14, py - 2, 28, 4, Color.WHITE);
            hud.box(px - 2, py - 14, 4, 28, Color.WHITE);
        }
        float px = mx + clamp((app.player.x + meters / 2) * scale, 0, mw);
        float py = my + clamp((deep / 2 - app.player.z) * scale, 0, mh);
        dot(px, py, 16, Color.WHITE);
        dot(px, py, 10, new Color(0.9f, 0.15f, 0.15f, 1));
        float yaw = app.yaw * (float) Math.PI / 180;
        dot(px - (float) Math.sin(yaw) * 15, py + (float) Math.cos(yaw) * 15, 7, Color.WHITE);

        float sx = w - 326, sy = h - 90;
        sy = legend(sx, sy, new Color(1f, 0.62f, 0.12f, 1), t("Noch schmutzig", "Still dirty"));
        sy = legend(sx, sy, new Color(0.16f, 0.36f, 0.62f, 1), t("Sauber", "Clean"));
        sy = legend(sx, sy, new Color(0.9f, 0.15f, 0.15f, 1), t("Du (Punkt = Blick)", "You (dot = view)"));
        sy = legend(sx, sy, CYAN, t("Drohnen", "Drones"));
        sy -= 10;
        sy -= hud.wrapped(sx, sy, 296, Size.SMALL, SOFT, t("Klicke auf die Karte, um eine Markierung zu setzen. "
                + "Im Spiel zeigt dir eine gelbe Säule den Weg.",
                "Click the map to set a marker. A yellow beam shows the way in game.")) + 24;
        hud.button(sx, sy - 50, 296, 50, t("Nächsten Dreck markieren", "Mark nearest dirt"), Size.SMALL, BLUE,
                app::markNearest);
        sy -= 62;
        hud.button(sx, sy - 50, 296, 50, t("Markierung löschen", "Remove marker"), Size.SMALL, GREY,
                app.waypoint == null ? null : () -> app.waypoint = null);
        sy -= 62;
        if (Dev.CHEATS) {
            hud.button(sx, sy - 50, 296, 50, t("TEST: 95 % putzen [F9]", "TEST: clean 95 % [F9]"), Size.SMALL,
                    new Color(0.55f, 0.2f, 0.55f, 1), app::cheatClean);
        }
        hud.button(sx, 24, 296, 54, t("Schließen [M]", "Close [M]"), Size.NORMAL, GREEN, app::continueGame);
    }

    private static float clamp(float v, float low, float high) {
        return Math.max(low, Math.min(high, v));
    }

    private void dot(float x, float y, float size, Color color) {
        hud.box(x - size / 2, y - size / 2, size, size, color);
    }

    private float legend(float x, float y, Color color, String label) {
        hud.box(x, y - 20, 20, 20, color);
        hud.text(x + 32, y - 2, Size.SMALL, Color.WHITE, label);
        return y - 34;
    }
}
