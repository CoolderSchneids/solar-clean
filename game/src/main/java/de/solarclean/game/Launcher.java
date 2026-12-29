package de.solarclean.game;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

/** Startpunkt. Mit --screenshots=ORDNER werden nur Testbilder erzeugt. */
public final class Launcher {
    public static void main(String[] args) {
        String shots = null;
        for (String a : args) {
            if (a.startsWith("--screenshots=")) shots = a.substring("--screenshots=".length());
        }
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Solar Clean");
        config.setWindowedMode(1280, 720);
        config.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.GL30, 3, 3);
        config.setBackBufferConfig(8, 8, 8, 0, 24, 0, shots == null ? 4 : 0);
        config.useVsync(true);
        config.setForegroundFPS(120);
        config.disableAudio(shots != null); // Testläufe haben keine Soundkarte
        new Lwjgl3Application(new SolarCleanApp(shots), config);
    }
}
