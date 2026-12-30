package de.solarclean.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Alle Geräusche werden beim Start selbst berechnet; es gibt keine fremden Klangdateien. */
final class Sounds implements Disposable {
    private static final int RATE = 22050;

    /** Ein Klang als Funktion der Zeit in Sekunden, Werte von -1 bis 1. */
    private interface Wave {
        double at(double t);
    }

    private final List<Sound> all = new ArrayList<>();
    private final Sound spray, ding, chime, buy, coo, step;
    boolean on = true;
    float volume = 0.8f;
    private boolean spraying;
    private float sinceDing = 1, comboTime;
    private int combo;

    Sounds() {
        try {
            Path folder = Files.createTempDirectory("solarclean-sound");
            folder.toFile().deleteOnExit();
            spray = load(folder, "spray", hiss(1.2));
            ding = load(folder, "ding", render(0.22, t -> Math.exp(-t * 22)
                    * (Math.sin(t * 2 * Math.PI * 880) + 0.35 * Math.sin(t * 2 * Math.PI * 1760)) * 0.55));
            chime = load(folder, "chime", render(0.8, t -> note(t, 0, 523) + note(t, 0.09, 659)
                    + note(t, 0.18, 784) + note(t, 0.27, 1047)));
            buy = load(folder, "buy", render(0.35, t -> note(t, 0, 660) + note(t, 0.07, 990)));
            coo = load(folder, "coo", render(0.9, t -> {
                double phrase = t % 0.45;
                double swell = Math.sin(Math.PI * Math.min(1, phrase / 0.38));
                double pitch = 430 - 90 * phrase + 14 * Math.sin(t * 2 * Math.PI * 24);
                return 0.5 * swell * swell * Math.sin(phrase * 2 * Math.PI * pitch);
            }));
            Random random = new Random(3);
            step = load(folder, "step", render(0.09, t -> Math.exp(-t * 60)
                    * (random.nextDouble() * 0.5 + Math.sin(t * 2 * Math.PI * 110)) * 0.4));
        } catch (IOException e) {
            throw new IllegalStateException("Sounds konnten nicht erzeugt werden", e);
        }
    }

    private static double note(double t, double start, double pitch) {
        double s = t - start;
        if (s < 0) return 0;
        return 0.28 * Math.min(1, s * 200) * Math.exp(-s * 8) * Math.sin(s * 2 * Math.PI * pitch);
    }

    private static double[] render(double seconds, Wave wave) {
        double[] out = new double[(int) (seconds * RATE)];
        for (int i = 0; i < out.length; i++) out[i] = wave.at(i / (double) RATE);
        return out;
    }

    /** Wasserrauschen, Anfang und Ende überblendet, damit die Schleife nicht knackt. */
    private static double[] hiss(double seconds) {
        Random random = new Random(7);
        int length = (int) (seconds * RATE), fade = RATE / 10;
        double[] raw = new double[length + fade];
        double low = 0, lower = 0;
        for (int i = 0; i < raw.length; i++) {
            double white = random.nextDouble() * 2 - 1;
            low += (white - low) * 0.55;
            lower += (low - lower) * 0.08;
            raw[i] = (low - lower) * 0.55;
        }
        double[] out = new double[length];
        System.arraycopy(raw, 0, out, 0, length);
        for (int i = 0; i < fade; i++) {
            double k = i / (double) fade;
            out[i] = raw[i] * k + raw[length + i] * (1 - k);
        }
        return out;
    }

    private Sound load(Path folder, String name, double[] samples) throws IOException {
        ByteBuffer wav = ByteBuffer.allocate(44 + samples.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes()).putInt(36 + samples.length * 2).put("WAVEfmt ".getBytes());
        wav.putInt(16).putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE * 2)
                .putShort((short) 2).putShort((short) 16);
        wav.put("data".getBytes()).putInt(samples.length * 2);
        for (double s : samples) wav.putShort((short) (Math.max(-1, Math.min(1, s)) * 32000));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        bytes.write(wav.array());
        Path file = folder.resolve(name + ".wav");
        Files.write(file, bytes.toByteArray());
        file.toFile().deleteOnExit();
        Sound sound = Gdx.audio.newSound(Gdx.files.absolute(file.toAbsolutePath().toString()));
        all.add(sound);
        return sound;
    }

    void update(float dt) {
        sinceDing += dt;
        comboTime -= dt;
        if (comboTime <= 0) combo = 0;
    }

    void spraying(boolean now) {
        now = now && on;
        if (now == spraying) return;
        spraying = now;
        if (now) spray.loop(0.35f * volume);
        else spray.stop();
    }

    /** Je schneller Panels sauber werden, desto höher klingt es. */
    void clean() {
        if (!on || sinceDing < 0.07f) return;
        sinceDing = 0;
        comboTime = 1.2f;
        ding.play(0.4f * volume, 1f + Math.min(16, combo++) * 0.045f, 0);
    }

    void stringDone() { play(chime, 0.6f); }
    void bought() { play(buy, 0.7f); }
    void pigeon() { play(coo, 0.8f); }
    void step() { play(step, 0.25f); }

    private void play(Sound sound, float loudness) {
        if (on) sound.play(loudness * this.volume);
    }

    @Override
    public void dispose() {
        for (Sound sound : all) sound.dispose();
    }
}
