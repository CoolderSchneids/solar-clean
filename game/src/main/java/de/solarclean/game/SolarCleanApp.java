package de.solarclean.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Plane;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.Ray;
import de.solarclean.core.Game;
import de.solarclean.core.SaveStore;
import de.solarclean.core.Upgrade;
import de.solarclean.core.World;
import de.solarclean.core.WorldSize;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/** Spielschleife: Eingabe, Figur, Kamera, Zeichnen, Menü, Speichern. */
final class SolarCleanApp extends ApplicationAdapter {
    private static final float[] RANGES = {110, 180, 280, 420};
    private static final String[][] QUALITY = {{"Niedrig", "Low"}, {"Mittel", "Medium"}, {"Hoch", "High"}, {"Ultra", "Ultra"}};
    private static final Color PANEL = new Color(0.03f, 0.07f, 0.12f, 0.78f);
    private static final Color ROW = new Color(0.1f, 0.2f, 0.32f, 0.9f);
    private static final Color ROW_READY = new Color(0.1f, 0.45f, 0.24f, 0.95f);
    private static final Color GOLD = new Color(1f, 0.85f, 0.35f, 1f);
    private static final Color WATER = new Color(0.25f, 0.65f, 1f, 1f);

    private static final float PLAYER_RADIUS = 0.3f;

    private final String screenshots;
    private final Texts texts = new Texts();
    private final Plane ground = new Plane(new Vector3(0, 1, 0), 0);
    private final Matrix4 model = new Matrix4();
    private final Vector3 player = new Vector3(0, 0, 2);
    private final Vector3 target = new Vector3(0, 0, -1);
    private final Vector3 nozzle = new Vector3();
    private final Vector3 tmp = new Vector3();

    private Game game;
    private SaveStore store;
    private PerspectiveCamera camera;
    private ShaderProgram solid, sky;
    private ParkRenderer park;
    private Particles particles;
    private Hud hud;
    private Mesh body, leg, shadow, tufts, screen, hydrant, pigeon, ground3d, ring, drone, rotor;
    private Sounds sounds;
    private int lastStep;
    private float walkPhase, stride;
    private float yaw = 0, pitch = 31, distance = 8, heading, time, saveTimer, messageTimer;
    private String message = "";
    private boolean menu, spraying;
    private int quality = 1;
    private int lastX, lastY, frame;

    SolarCleanApp(String screenshots) {
        this.screenshots = screenshots;
    }

    @Override
    public void create() {
        Shaders.setupVersion();
        solid = Shaders.solid();
        particles = new Particles();
        sounds = new Sounds();
        hud = new Hud();
        sky = Shaders.sky();
        body = Meshes.body();
        leg = Meshes.leg();
        shadow = Meshes.shadow();
        tufts = Meshes.tufts();
        screen = Meshes.screen();
        drone = Meshes.drone();
        rotor = Meshes.rotor();
        hydrant = Meshes.hydrant();
        pigeon = Meshes.pigeon();
        ground3d = Meshes.ground(900);
        ring = Meshes.ring();
        camera = new PerspectiveCamera(60, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.near = 0.3f;
        store = new SaveStore(savePath());
        Game loaded = screenshots == null ? store.load() : null;
        if (loaded != null) start(loaded);
        else {
            start(new Game(screenshots == null ? WorldSize.MEDIUM : WorldSize.SMALL, screenshots == null ? System.nanoTime() : 1));
            intro();
            if (store.broken()) {
                say(texts.t("Alter Spielstand war beschädigt und wurde als .bak gesichert.",
                        "The old save was damaged and kept as .bak."), 10);
            }
        }
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int x, int y, int pointer, int button) {
                lastX = x;
                lastY = y;
                float uy = Gdx.graphics.getHeight() - y;
                if (button == Buttons.LEFT && !hud.click(x, uy) && !menu && !hud.covers(x, uy)) spraying = true;
                return true;
            }

            @Override
            public boolean touchUp(int x, int y, int pointer, int button) {
                if (button == Buttons.LEFT) spraying = false;
                return true;
            }

            @Override
            public boolean touchDragged(int x, int y, int pointer) {
                if (Gdx.input.isButtonPressed(Buttons.RIGHT) && !menu) {
                    yaw -= (x - lastX) * 0.3f;
                    pitch = MathUtils.clamp(pitch + (y - lastY) * 0.25f, 4, 75);
                }
                lastX = x;
                lastY = y;
                return true;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                distance = MathUtils.clamp(distance * (1 + 0.12f * amountY), 5, 45);
                return true;
            }

            @Override
            public boolean keyDown(int key) {
                if (key == Keys.ESCAPE) menu = !menu;
                if (!menu && key >= Keys.NUM_1 && key < Keys.NUM_1 + Upgrade.values().length) buy(Upgrade.values()[key - Keys.NUM_1]);
                if (key == Keys.F11) toggleFullscreen();
                return true;
            }
        });
    }

    private static Path savePath() {
        String appData = System.getenv("APPDATA");
        return appData != null ? Path.of(appData, "SolarClean", "save.dat")
                : Path.of(System.getProperty("user.home"), ".solarclean", "save.dat");
    }

    private void start(Game next) {
        game = next;
        if (park != null) park.dispose();
        park = new ParkRenderer(game.world());
        // Start in der Gasse zwischen zwei Reihen.
        float row = game.world().z(0);
        player.set(0, 0, row + World.ROW_PITCH * Math.round(-row / World.ROW_PITCH) + World.ROW_PITCH / 2);
        target.set(player.x, 0, player.z - 2);
        game.setListener(new Game.Listener() {
            @Override
            public void panelCleaned(int panel) {
                World w = game.world();
                park.changed(w.stringOf(panel));
                if (tmp.set(w.x(panel), 0, w.z(panel)).dst2(player) < 900) {
                    particles.sparkle(w.x(panel), w.z(panel));
                    sounds.clean();
                }
            }

            @Override
            public void stringCompleted(int string) {
                park.flash(string);
                int first = string * World.STRING_LENGTH;
                if (tmp.set(game.world().x(first), 0, game.world().z(first)).dst2(player) < 2500) sounds.stringDone();
                say(texts.t("Strang sauber! Kettenreaktion!", "String clean! Chain reaction!"), 2);
            }

            @Override
            public void stringChanged(int string) {
                park.changed(string);
            }

            @Override
            public void pigeonArrived(int string) {
                park.flash(string);
                sounds.pigeon();
                say(texts.t("Gisela die Taube war da! 60 Sekunden lang 5-facher Lohn.",
                        "Gisela the pigeon struck! 5x reward for 60 seconds."), 6);
            }
        });
    }

    private void intro() {
        say(texts.t("Du hast Onkel Herberts Solarpark geerbt. Er hat ihn nie geputzt. Nie.",
                "You inherited Uncle Herbert's solar park. He never cleaned it. Ever."), 9);
    }

    private void say(String text, float seconds) {
        message = text;
        messageTimer = seconds;
    }

    private void buy(Upgrade u) {
        if (!game.buy(u)) return;
        sounds.bought();
        if (u == Upgrade.TOOL) say(texts.t("Neu: ", "New: ") + texts.tool(game.tool()), 4);
    }

    private void toggleFullscreen() {
        if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1280, 720);
        else Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
    }

    private void save() {
        if (screenshots != null) return;
        try {
            store.save(game);
        } catch (IOException e) {
            say(texts.t("Speichern fehlgeschlagen: ", "Saving failed: ") + e.getMessage(), 8);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (width == 0 || height == 0) return;
        camera.viewportWidth = width;
        camera.viewportHeight = height;
    }

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        if (screenshots != null) {
            dt = 1 / 30f;
            script();
        }
        sounds.update(dt);
        if (menu) sounds.spraying(false);
        else simulate(dt);
        draw(dt);
        if (screenshots != null) capture();
    }

    private void simulate(float dt) {
        time += dt;
        float forward = (pressed(Keys.W, Keys.UP) ? 1 : 0) - (pressed(Keys.S, Keys.DOWN) ? 1 : 0);
        float side = (pressed(Keys.D, Keys.RIGHT) ? 1 : 0) - (pressed(Keys.A, Keys.LEFT) ? 1 : 0);
        boolean walking = forward != 0 || side != 0;
        stride += ((walking ? 1 : 0) - stride) * Math.min(1, dt * 10);
        if (walking) {
            float sin = MathUtils.sinDeg(yaw), cos = MathUtils.cosDeg(yaw);
            tmp.set(-sin * forward + cos * side, 0, -cos * forward - sin * side).nor().scl(game.speed() * dt);
            float[] next = game.world().walk(player.x, player.z, tmp.x, tmp.z, PLAYER_RADIUS);
            player.x = next[0];
            player.z = next[1];
            walkPhase += dt * game.speed() * 2.4f;
            int steps = (int) (walkPhase / MathUtils.PI);
            if (steps != lastStep) {
                lastStep = steps;
                sounds.step();
            }
            float limit = game.world().halfWidth() + 15;
            player.x = MathUtils.clamp(player.x, -limit, limit);
            player.z = MathUtils.clamp(player.z, -limit, limit);
            heading = MathUtils.atan2Deg(-tmp.x, -tmp.z);
        }
        placeCamera();
        if (screenshots == null) aim(Gdx.input.getX(), Gdx.input.getY());
        if (spraying) {
            heading = MathUtils.atan2Deg(-(target.x - player.x), -(target.z - player.z));
            if (game.water() > 0) {
                game.spray(target.x, target.z, dt);
                nozzle.set(0.36f, 1.1f, -0.85f).rotate(Vector3.Y, heading).add(player);
                particles.spray(nozzle, target.x, target.z, game.radius() * 0.8f, 14 + game.level(Upgrade.TOOL) * 6);
                markSprayed();
            } else {
                say(texts.t("Tank leer! Lauf zu einem Hydranten (roter Pfosten).",
                        "Tank empty! Walk to a hydrant (red post)."), 2);
            }
        }
        sounds.spraying(spraying && game.water() > 0);
        if (game.nearHydrant(player.x, player.z)) game.refill(dt);
        game.update(dt);
        for (Game.Drone d : game.drones()) {
            if (d.spraying() && tmp.set(d.x(), 0, d.z()).dst2(player) < 1600) {
                nozzle.set(d.x(), 2.5f, d.z());
                particles.spray(nozzle, d.x(), d.z(), 0.5f, 3);
            }
        }
        park.update(dt);
        messageTimer -= dt;
        saveTimer += dt;
        if (saveTimer > 30) {
            saveTimer = 0;
            save();
        }
    }

    private void markSprayed() {
        game.world().forEachInRadius(target.x, target.z, game.radius(),
                (panel, d) -> park.changed(game.world().stringOf(panel)));
    }

    private static boolean pressed(int a, int b) {
        return Gdx.input.isKeyPressed(a) || Gdx.input.isKeyPressed(b);
    }

    private void placeCamera() {
        float flat = distance * MathUtils.cosDeg(pitch);
        camera.position.set(player.x + MathUtils.sinDeg(yaw) * flat, 1.2f + distance * MathUtils.sinDeg(pitch),
                player.z + MathUtils.cosDeg(yaw) * flat);
        camera.up.set(Vector3.Y);
        camera.lookAt(player.x, 1.2f + distance * 0.15f, player.z);
        camera.far = RANGES[quality] + 60;
        camera.update();
    }

    /** Mauszeiger auf Panelhöhe projizieren und auf die Reichweite begrenzen. */
    private void aim(int screenX, int screenY) {
        Ray ray = camera.getPickRay(screenX, screenY);
        ground.d = -1.1f;
        if (!Intersector.intersectRayPlane(ray, ground, tmp)) return;
        float dx = tmp.x - player.x, dz = tmp.z - player.z;
        float length = (float) Math.hypot(dx, dz), reach = game.tool().reach;
        if (length > reach) {
            dx *= reach / length;
            dz *= reach / length;
        }
        target.set(player.x + dx, 0, player.z + dz);
    }

    private void draw(float dt) {
        int width = Gdx.graphics.getWidth(), height = Gdx.graphics.getHeight();
        float range = RANGES[quality];
        placeCamera();
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        Gdx.gl.glClearColor(0.62f, 0.76f, 0.92f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        drawSky(range);
        solid.bind();
        solid.setUniformMatrix("u_viewProj", camera.combined);
        solid.setUniformf("u_eye", camera.position);
        solid.setUniformf("u_range", range);
        solid.setUniformf("u_ground", 1);
        solid.setUniformf("u_rowZ", game.world().z(0));
        solid(ground3d, model.idt().setToTranslation(player.x, 0, player.z));
        solid.setUniformf("u_ground", 0);
        if (quality > 0) drawTufts();

        float spacing = Game.HYDRANT_SPACING;
        int reach = (int) (Math.min(range, 140) / spacing) + 1;
        int hx = Math.round(player.x / spacing), hz = Math.round(player.z / spacing);
        for (int x = hx - reach; x <= hx + reach; x++) {
            for (int z = hz - reach; z <= hz + reach; z++) {
                // Am Rand des Wegs, damit er weder Figur noch Ziel verdeckt.
                float px = game.hydrantX(x * spacing), pz = game.hydrantZ(z * spacing) + 0.75f;
                if (camera.frustum.sphereInFrustum(tmp.set(px, 1, pz), 1.5f)) {
                    solid(hydrant, model.idt().setToTranslation(px, 0, pz));
                }
            }
        }
        drawFigure();
        solid(ring, model.idt().setToTranslation(target.x, 1.7f, target.z).scale(game.radius(), 1, game.radius()));
        int s = game.pigeonString();
        if (s >= 0) {
            int panel = s * World.STRING_LENGTH + World.STRING_LENGTH / 2;
            float y = 2.8f + MathUtils.sin(time * 4) * 0.25f;
            solid(pigeon, model.idt().setToTranslation(game.world().x(panel), y, game.world().z(panel))
                    .rotate(Vector3.Y, time * 40));
        }

        drawDrones(range);

        park.render(camera, range, quality > 0, time);
        particles.render(camera, menu ? 0 : dt);

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        hud.begin();
        if (menu) drawMenu(width, height);
        else drawHud(width, height);
        hud.draw(width, height);
    }

    private void drawSky(float range) {
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        sky.bind();
        sky.setUniformMatrix("u_inverse", camera.invProjectionView);
        sky.setUniformf("u_eye", camera.position);
        sky.setUniformf("u_time", time);
        screen.render(sky, GL20.GL_TRIANGLES);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
    }

    /** Wiesenstücke rund um die Figur, am Reihenraster ausgerichtet. */
    private void drawTufts() {
        float row = game.world().z(0);
        int reach = quality + 1;
        int cx = MathUtils.floor(player.x / 16), cz = MathUtils.floor((player.z - row) / 16);
        for (int x = cx - reach; x <= cx + reach; x++) {
            for (int z = cz - reach; z <= cz + reach; z++) {
                if (camera.frustum.sphereInFrustum(tmp.set(x * 16 + 8, 0, row + z * 16 + 8), 12)) {
                    solid(tufts, model.idt().setToTranslation(x * 16, 0, row + z * 16));
                }
            }
        }
    }

    private void drawFigure() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glDepthMask(false);
        solid(shadow, model.idt().setToTranslation(player.x, 0, player.z));
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        float swing = MathUtils.sin(walkPhase) * 34 * stride;
        float bob = Math.abs(MathUtils.cos(walkPhase)) * 0.06f * stride + MathUtils.sin(time * 2) * 0.008f;
        for (int side = -1; side <= 1; side += 2) {
            solid(leg, model.idt().setToTranslation(player.x, 0, player.z).rotate(Vector3.Y, heading)
                    .translate(side * 0.13f, 0.86f + bob * 0.5f, 0).rotate(Vector3.X, swing * side));
        }
        solid(body, model.idt().setToTranslation(player.x, bob, player.z).rotate(Vector3.Y, heading));
    }

    private void drawDrones(float range) {
        int i = 0;
        for (Game.Drone d : game.drones()) {
            float y = 2.9f + MathUtils.sin(time * 3 + i++) * 0.08f;
            if (!camera.frustum.sphereInFrustum(tmp.set(d.x(), y, d.z()), 1) || tmp.dst2(player) > range * range) {
                continue;
            }
            solid(drone, model.idt().setToTranslation(d.x(), y, d.z()));
            for (int k = 0; k < 4; k++) {
                float x = k % 2 == 0 ? -0.52f : 0.52f, z = k < 2 ? -0.52f : 0.52f;
                solid(rotor, model.idt().setToTranslation(d.x() + x, y + 0.15f, d.z() + z)
                        .rotate(Vector3.Y, time * 1400 + k * 37));
            }
        }
    }

    private void solid(Mesh mesh, Matrix4 transform) {
        solid.bind();
        solid.setUniformMatrix("u_model", transform);
        mesh.render(solid, GL20.GL_TRIANGLES);
    }

    private String number(double value) {
        Locale locale = texts.english ? Locale.US : Locale.GERMANY;
        if (value >= 1e9) return String.format(locale, "%.2f " + texts.t("Mrd.", "B"), value / 1e9);
        if (value >= 1e6) return String.format(locale, "%.2f " + texts.t("Mio.", "M"), value / 1e6);
        return String.format(locale, "%,d", (long) value);
    }

    private void drawHud(int width, int height) {
        hud.box(12, height - 118, 330, 106, PANEL);
        hud.text(24, height - 22, 1.7f, GOLD, texts.t("Geld: ", "Money: ") + number(game.money()));
        hud.text(24, height - 52, 1.1f, Color.WHITE, texts.t("Sauber: ", "Clean: ") + number(game.cleanedPanels())
                + " / " + number(game.world().panelCount()));
        hud.text(24, height - 74, 1.1f, Color.WHITE, texts.tool(game.tool()));
        hud.box(24, height - 106, 300, 12, ROW);
        hud.box(24, height - 106, 300 * game.water() / game.tankCapacity(), 12, WATER);

        float x = width - 312, y = height - 46;
        int rows = Upgrade.values().length;
        hud.box(x - 8, height - 56 - rows * 46, 308, rows * 46 + 46, PANEL);
        hud.text(x, height - 18, 1.2f, Color.WHITE, texts.t("Verbesserungen (Tasten 1-8)", "Upgrades (keys 1-8)"));
        for (Upgrade u : Upgrade.values()) {
            boolean max = game.level(u) >= u.maxLevel, ready = !max && game.money() >= game.cost(u);
            float rowY = y - 40;
            hud.button(x, rowY, 292, 40, ready ? ROW_READY : ROW, () -> buy(u));
            String name = (u.ordinal() + 1) + "  " + texts.upgrade(u);
            hud.text(x + 8, rowY + 34, 1.05f, Color.WHITE, name);
            String price = max ? "MAX" : number(game.cost(u));
            hud.text(x + 8, rowY + 17, 0.95f, GOLD, texts.t("Stufe ", "Level ") + game.level(u) + "   " + price);
            y -= 46;
        }

        if (game.water() < game.tankCapacity() * 0.25f) {
            float dx = game.hydrantX(player.x) - player.x, dz = game.hydrantZ(player.z) - player.z;
            hud.text(24, height - 130, 1.2f, WATER, texts.t("Nächster Hydrant: ", "Nearest hydrant: ")
                    + Math.round(Math.hypot(dx, dz)) + " m");
        }
        if (messageTimer > 0) {
            hud.box(width / 2f - 300, 56, 600, 34, PANEL);
            hud.text(width / 2f - 286, 80, 1.1f, GOLD, message);
        }
        hud.text(14, 26, 0.95f, Color.WHITE, texts.t(
                "WASD laufen  |  Linke Maus spritzen  |  Rechte Maus drehen  |  Mausrad Zoom  |  Esc Menü",
                "WASD move  |  Left mouse spray  |  Right mouse rotate  |  Wheel zoom  |  Esc menu"));
    }

    private void drawMenu(int width, int height) {
        float x = width / 2f - 200;
        float[] y = {height - 110};
        hud.box(0, 0, width, height, PANEL);
        hud.text(x, height - 40, 2.6f, GOLD, "Solar Clean");
        entry(x, y, texts.t("Weiterspielen", "Continue"), () -> menu = false);
        for (WorldSize size : WorldSize.values()) {
            entry(x, y, texts.t("Neues Spiel: ", "New game: ") + texts.size(size)
                    + texts.t(" (überschreibt)", " (overwrites)"), () -> {
                start(new Game(size, System.nanoTime()));
                intro();
                menu = false;
                save();
            });
        }
        entry(x, y, texts.t("Grafik: ", "Graphics: ") + QUALITY[quality][texts.english ? 1 : 0],
                () -> quality = (quality + 1) % RANGES.length);
        entry(x, y, texts.t("Sprache: Deutsch", "Language: English"), () -> texts.english = !texts.english);
        entry(x, y, sounds.on ? texts.t("Ton: an", "Sound: on") : texts.t("Ton: aus", "Sound: off"),
                () -> sounds.on = !sounds.on);
        entry(x, y, texts.t("Vollbild (F11)", "Fullscreen (F11)"), this::toggleFullscreen);
        entry(x, y, texts.t("Speichern und beenden", "Save and quit"), () -> Gdx.app.exit());
    }

    private void entry(float x, float[] y, String label, Runnable action) {
        hud.button(x, y[0] - 40, 400, 40, ROW, action);
        hud.text(x + 14, y[0] - 13, 1.2f, Color.WHITE, label);
        y[0] -= 50;
    }

    // --- Testbilder ----------------------------------------------------------------------

    private void script() {
        frame++;
        if (frame == 2) {
            int columns = game.world().columns();
            int middle = game.world().stringOf(game.world().nearestDirty(0, 0));
            game.cleanString(middle - 1);
            game.cleanString(middle - columns);
            pitch = 31;
        }
        if (frame >= 40 && frame < 75) {
            spraying = true;
            game.refill(1);
            target.set(1.5f, 0, -0.5f);
        }
        if (frame == 90) {
            spraying = false;
            game.addMoney(1e7);
            for (int k = 0; k < 4; k++) game.buy(Upgrade.DRONE);
            for (int s = 0; s < 400; s++) game.cleanString(s + game.world().stringCount() / 2 - 200);
            distance = 45;
            pitch = 38;
        }
        if (frame >= 128 && frame < 148) {
            distance = 5;
            pitch = 17;
            yaw = 145;
            walkPhase = 1.1f;
            stride = 1;
        }
        if (frame == 150) menu = true;
    }

    private void capture() {
        String name = frame == 25 ? "1-start" : frame == 70 ? "2-spritzen" : frame == 125 ? "3-weitblick"
                : frame == 145 ? "5-figur" : frame == 155 ? "4-menue" : null;
        if (name != null) {
            Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(),
                    Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(Path.of(screenshots, name + ".png").toAbsolutePath().toString()),
                    image, 6, true);
            image.dispose();
        }
        if (frame >= 160) Gdx.app.exit();
    }

    @Override
    public void pause() {
        save();
    }

    @Override
    public void dispose() {
        save();
        park.dispose();
        particles.dispose();
        sounds.dispose();
        drone.dispose();
        rotor.dispose();
        hud.dispose();
        solid.dispose();
        sky.dispose();
        body.dispose();
        leg.dispose();
        shadow.dispose();
        tufts.dispose();
        screen.dispose();
        hydrant.dispose();
        pigeon.dispose();
        ground3d.dispose();
        ring.dispose();
    }
}
