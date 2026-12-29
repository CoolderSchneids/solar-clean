package de.solarclean.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Speichert und lädt den Spielstand (komprimiert, mit Kennung und Version). */
public final class SaveGame {
    private static final int MAGIC = 0x534F4C43; // "SOLC"
    private static final int VERSION = 1;

    private SaveGame() { }

    public static void write(Game g, OutputStream target) throws IOException {
        GZIPOutputStream zip = new GZIPOutputStream(target);
        DataOutputStream out = new DataOutputStream(zip);
        World w = g.world();
        out.writeInt(MAGIC);
        out.writeInt(VERSION);
        out.writeUTF(w.size().name());
        out.writeLong(w.seed());
        out.writeDouble(g.money);
        out.writeFloat(g.water);
        out.writeInt(Upgrade.values().length);
        for (Upgrade u : Upgrade.values()) {
            out.writeUTF(u.name());
            out.writeInt(g.level(u));
        }
        out.writeInt(g.pigeonString);
        out.writeFloat(g.pigeonTime);
        out.writeFloat(g.pigeonCooldown);
        for (int i = 0; i < w.panelCount(); i++) out.writeFloat(w.dirt(i));
        for (boolean paid : g.bonusPaid) out.writeBoolean(paid);
        out.writeInt(g.waves.size());
        for (Game.Wave wave : g.waves) {
            out.writeInt(wave.string);
            out.writeFloat(wave.delay);
        }
        out.flush();
        zip.finish();
    }

    /** @throws IOException bei fremden, abgeschnittenen oder kaputten Dateien */
    public static Game read(InputStream source) throws IOException {
        try {
            DataInputStream in = new DataInputStream(new GZIPInputStream(source));
            if (in.readInt() != MAGIC) throw new IOException("Keine Solar-Clean-Speicherdatei");
            if (in.readInt() != VERSION) throw new IOException("Unbekannte Speicherversion");
            WorldSize size = WorldSize.valueOf(in.readUTF());
            Game g = new Game(size, in.readLong());
            g.money = in.readDouble();
            float water = in.readFloat();
            for (int n = in.readInt(); n > 0; n--) {
                Upgrade u = Upgrade.valueOf(in.readUTF());
                g.setLevel(u, in.readInt());
            }
            g.water = Math.max(0, Math.min(g.tankCapacity(), water));
            g.pigeonString = in.readInt();
            if (g.pigeonString < -1 || g.pigeonString >= g.world().stringCount()) {
                throw new IOException("Ungültiger Strang");
            }
            g.pigeonTime = in.readFloat();
            g.pigeonCooldown = in.readFloat();
            for (int i = 0; i < size.panels; i++) g.world().setDirt(i, in.readFloat());
            for (int s = 0; s < g.bonusPaid.length; s++) g.bonusPaid[s] = in.readBoolean();
            for (int n = in.readInt(); n > 0; n--) {
                int string = in.readInt();
                if (string < 0 || string >= g.world().stringCount()) throw new IOException("Ungültige Welle");
                g.waves.add(new Game.Wave(string, in.readFloat()));
            }
            return g;
        } catch (IllegalArgumentException e) {
            throw new IOException("Speicherdatei beschädigt", e);
        }
    }
}
