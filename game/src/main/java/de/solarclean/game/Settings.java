package de.solarclean.game;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Einstellungen des Spielers, unabhängig vom Spielstand. */
final class Settings {
    static final float[] RANGES = {110, 180, 280, 420};

    int quality = 1;
    boolean english;
    boolean sound = true;
    int volume = 80; // Prozent
    boolean fullscreen;
    boolean firstPerson;

    private final Path file;

    /** @param file null: nichts laden und nichts speichern (Testbilder) */
    Settings(Path file) {
        this.file = file;
        if (file == null || !Files.exists(file)) return;
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file)) {
            p.load(in);
            quality = Math.clamp(Integer.parseInt(p.getProperty("quality", "1")), 0, RANGES.length - 1);
            english = Boolean.parseBoolean(p.getProperty("english", "false"));
            sound = Boolean.parseBoolean(p.getProperty("sound", "true"));
            volume = Math.clamp(Integer.parseInt(p.getProperty("volume", "80")), 0, 100);
            fullscreen = Boolean.parseBoolean(p.getProperty("fullscreen", "false"));
            firstPerson = Boolean.parseBoolean(p.getProperty("firstPerson", "false"));
        } catch (IOException | IllegalArgumentException e) {
            // Kaputte Einstellungen sind kein Drama: Standardwerte benutzen.
        }
    }

    void save() {
        if (file == null) return;
        Properties p = new Properties();
        p.setProperty("quality", Integer.toString(quality));
        p.setProperty("english", Boolean.toString(english));
        p.setProperty("sound", Boolean.toString(sound));
        p.setProperty("volume", Integer.toString(volume));
        p.setProperty("fullscreen", Boolean.toString(fullscreen));
        p.setProperty("firstPerson", Boolean.toString(firstPerson));
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (Writer out = Files.newBufferedWriter(file)) {
                p.store(out, "Solar Clean");
            }
        } catch (IOException e) {
            System.err.println("Einstellungen nicht gespeichert: " + e.getMessage());
        }
    }
}
