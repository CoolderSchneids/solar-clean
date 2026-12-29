package de.solarclean.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Der Spielstand als Datei. Schreibt über eine Zwischendatei, damit nie ein halber Stand bleibt. */
public final class SaveStore {
    private final Path file;
    private boolean broken;

    public SaveStore(Path file) {
        this.file = file;
    }

    /** true, wenn beim letzten Laden eine kaputte Datei beiseitegelegt wurde. */
    public boolean broken() {
        return broken;
    }

    public void save(Game game) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (OutputStream out = Files.newOutputStream(temp)) {
            SaveGame.write(game, out);
        }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** @return den Spielstand oder null, wenn es keinen (lesbaren) gibt */
    public Game load() {
        broken = false;
        if (!Files.exists(file)) return null;
        try (InputStream in = Files.newInputStream(file)) {
            return SaveGame.read(in);
        } catch (IOException e) {
            broken = true;
        }
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // Die Datei bleibt liegen; das nächste Speichern überschreibt sie.
        }
        return null;
    }
}
