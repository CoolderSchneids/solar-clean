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
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.Vector4;
import com.badlogic.gdx.math.collision.Ray;
import de.solarclean.core.CloseUp;
import de.solarclean.core.Game;
import de.solarclean.core.SaveStore;
import de.solarclean.core.Tool;
import de.solarclean.core.Upgrade;
import de.solarclean.core.World;
import de.solarclean.core.WorldSize;
import java.io.IOException;
import java.nio.file.Path;

/** Spielschleife: Eingabe, Figur, Kamera, 3D-Zeichnen, Bildschirmwechsel, Speichern. */
final class SolarCleanApp extends ApplicationAdapter {
    private static final float PLAYER_RADIUS = 0.3f;

    private final String screenshots;
    final Texts texts = new Texts();
    private final Matrix4 model = new Matrix4();
    final Vector3 player = new Vector3(0, 0, 2);
    private final Vector3 nozzle = new Vector3();
    private final Vector3 tmp = new Vector3();
    /** Markiertes Panel für die Shader: x, z, frei, Zustand. */
    private final Vector4 aim = new Vector4();

    Game game;
    Settings settings;
    MapView map;
    Screen screen = Screen.TITLE;
    /** Wohin "Zurück" aus Einstellungen, Hilfe und Credits führt. */
    private Screen returnTo = Screen.TITLE;
    /** Gewählte Weltgröße, die noch bestätigt werden muss. */
    WorldSize pendingSize;
    /** Gibt es einen echten Spielstand (nicht nur die Kulisse im Startbildschirm)? */
    boolean hasSave;
    /** Panel unter dem Mauszeiger (oder Fadenkreuz), -1 wenn keines. */
    private int hoverPanel = -1;
    /** 0 nichts, 1 wählbar, 2 zu weit weg, 3 schon sauber. */
    int hoverState;
    boolean atHydrant;
    CloseUpView closeUp;
    /** Blickwinkel nach unten in der Ego-Ansicht. */
    private float lookDown = 12;
    /** Markierung von der Karte als (x, z) oder null. */
    Vector2 waypoint;
    private SaveStore store;
    private Ui ui;
    private PerspectiveCamera camera;
    private ShaderProgram solid, sky;
    private ParkRenderer park;
    private Particles particles;
    private Hud hud;
    private Mesh body, leg, shadow, tufts, screenQuad, hydrant, pigeon, ground3d, drone, rotor, beacon, fence;
    private Sounds sounds;
    private int lastStep;
    private float walkPhase, stride;
    float yaw = 0;
    private float pitch = 31, distance = 8, heading, saveTimer, mapTimer;
    float time, messageTimer;
    String message = "";
    private boolean scrubbing, muted;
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
        map = new MapView();
        sky = Shaders.sky();
        body = Meshes.body();
        leg = Meshes.leg();
        shadow = Meshes.shadow();
        tufts = Meshes.tufts();
        screenQuad = Meshes.screen();
        drone = Meshes.drone();
        rotor = Meshes.rotor();
        hydrant = Meshes.hydrant();
        pigeon = Meshes.pigeon();
        ground3d = Meshes.ground(900);
        beacon = Meshes.beacon();
        camera = new PerspectiveCamera(60, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        settings = new Settings(screenshots == null ? savePath().resolveSibling("settings.properties") : null);
        applySettings();
        if (settings.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        ui = new Ui(this, hud);
        closeUp = new CloseUpView();
        store = new SaveStore(savePath());
        Game loaded = screenshots == null ? store.load() : null;
        hasSave = loaded != null;
        start(loaded != null ? loaded : backdrop());
        if (screenshots == null && store.broken()) {
            say(texts.t("Alter Spielstand war beschädigt und wurde als .bak gesichert.",
                    "The old save was damaged and kept as .bak."), 10);
        }
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean touchDown(int x, int y, int pointer, int button) {
                lastX = x;
                lastY = y;
                if (screen == Screen.PLAY && Gdx.input.isCursorCatched()) {
                    if (button == Buttons.LEFT) select();
                } else if (button == Buttons.LEFT) {
                    if (!hud.click(hud.toX(x), hud.toY(y))) {
                        if (screen == Screen.CLEAN) scrubbing = true;
                        else if (screen == Screen.PLAY) {
                            hover(x, y);
                            select();
                        }
                    }
                } else if (button == Buttons.RIGHT && screen == Screen.CLEAN) {
                    back();
                }
                return true;
            }

            @Override
            public boolean touchUp(int x, int y, int pointer, int button) {
                if (button == Buttons.LEFT) scrubbing = false;
                return true;
            }

            @Override
            public boolean touchDragged(int x, int y, int pointer) {
                if (Gdx.input.isCursorCatched()) {
                    look(x, y);
                } else if (Gdx.input.isButtonPressed(Buttons.RIGHT) && screen == Screen.PLAY) {
                    yaw -= (x - lastX) * 0.3f;
                    pitch = MathUtils.clamp(pitch + (y - lastY) * 0.25f, 4, 75);
                }
                lastX = x;
                lastY = y;
                return true;
            }

            @Override
            public boolean mouseMoved(int x, int y) {
                if (Gdx.input.isCursorCatched()) look(x, y);
                lastX = x;
                lastY = y;
                return true;
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                if (screen == Screen.PLAY) distance = MathUtils.clamp(distance * (1 + 0.12f * amountY), 5, 45);
                return true;
            }

            @Override
            public boolean keyDown(int key) {
                key(key);
                return true;
            }
        });
    }

    /** Umsehen in der Ego-Ansicht. Große Sprünge (Zeiger neu gefangen) zählen nicht. */
    private void look(int x, int y) {
        int dx = x - lastX, dy = y - lastY;
        if (screen != Screen.PLAY || Math.abs(dx) > 200 || Math.abs(dy) > 200) return;
        yaw -= dx * 0.15f;
        lookDown = MathUtils.clamp(lookDown + dy * 0.15f, -60, 80);
    }

    /** In der Ego-Ansicht gehört die Maus zum Umsehen, in Menüs ist sie wieder frei. */
    private void updateCursor() {
        boolean want = settings.firstPerson && screen == Screen.PLAY && screenshots == null;
        if (Gdx.input.isCursorCatched() == want) return;
        Gdx.input.setCursorCatched(want);
        if (!want) Gdx.input.setCursorPosition(Gdx.graphics.getWidth() / 2, Gdx.graphics.getHeight() / 2);
        lastX = Gdx.input.getX();
        lastY = Gdx.input.getY();
    }

    void toggleFirstPerson() {
        settings.firstPerson = !settings.firstPerson;
        settings.save();
    }

    private void key(int key) {
        boolean inGame = screen.running() || screen == Screen.PAUSE;
        if (key == Keys.ESCAPE) {
            if (screen == Screen.PLAY) open(Screen.PAUSE);
            else back();
        } else if ((key == Keys.U || key == Keys.TAB) && inGame) {
            open(screen == Screen.UPGRADES ? Screen.PLAY : Screen.UPGRADES);
        } else if (key == Keys.M && inGame) {
            open(screen == Screen.MAP ? Screen.PLAY : Screen.MAP);
        } else if (key == Keys.E && screen == Screen.PLAY) {
            select();
        } else if (key == Keys.E && screen == Screen.CLEAN) {
            back();
        } else if (key == Keys.V && screen == Screen.PLAY) {
            toggleFirstPerson();
        } else if (key == Keys.F11) {
            toggleFullscreen();
        } else if (Dev.CHEATS && inGame && key == Keys.F8) {
            cheatMoney();
        } else if (Dev.CHEATS && inGame && key == Keys.F9) {
            cheatClean();
        }
    }

    /** Das markierte Panel im Großformat öffnen. */
    private void select() {
        if (hoverState == 2) {
            say(texts.t("Zu weit weg. Geh näher ran.", "Too far away. Get closer."), 2);
        } else if (hoverState == 3) {
            say(texts.t("Das Panel ist schon sauber.", "This panel is already clean."), 2);
        } else if (hoverState == 1) {
            openPanel(hoverPanel);
        }
    }

    private void openPanel(int panel) {
        CloseUp view = game.open(panel);
        if (view == null) return;
        float dx = game.world().x(panel) - player.x, dz = game.world().z(panel) - player.z;
        heading = MathUtils.atan2Deg(-dx, -dz);
        closeUp.start(game, view);
        messageTimer = 0;
        open(Screen.CLEAN);
    }

    // --- Wechsel zwischen den Bildschirmen -----------------------------------------------

    void open(Screen next) {
        scrubbing = false;
        pendingSize = null;
        screen = next;
        if (next == Screen.MAP) map.refresh(game.world());
    }

    /** Einstellungen, Hilfe, Credits: merkt sich, woher man kam. */
    void openSub(Screen next) {
        returnTo = screen;
        open(next);
    }

    void back() {
        switch (screen) {
            case SETTINGS -> {
                settings.save();
                open(returnTo);
            }
            case HELP, CREDITS -> open(returnTo);
            case NEW_GAME -> {
                if (pendingSize != null) pendingSize = null;
                else open(Screen.TITLE);
            }
            case CLEAN, PAUSE, UPGRADES, MAP -> open(Screen.PLAY);
            default -> { }
        }
    }

    void continueGame() {
        open(Screen.PLAY);
    }

    void toTitle() {
        save();
        open(Screen.TITLE);
    }

    void choose(WorldSize size) {
        if (hasSave) pendingSize = size;
        else startNew(size);
    }

    void startNew(WorldSize size) {
        start(new Game(size, screenshots == null ? System.nanoTime() : 1));
        hasSave = true;
        yaw = 0;
        pitch = 31;
        distance = 8;
        ui.tab = de.solarclean.core.Device.SPRAY_BOTTLE;
        open(Screen.PLAY);
        intro();
        save();
    }

    /** Kulisse für den Startbildschirm, solange es keinen Spielstand gibt. */
    private Game backdrop() {
        Game demo = new Game(WorldSize.SMALL, 7);
        int columns = demo.world().columns();
        int middle = demo.world().stringOf(demo.world().nearestDirty(0, 0));
        for (int row = -3; row <= 2; row++) {
            for (int column = -1; column <= 0; column++) demo.cleanString(middle + row * columns + column);
        }
        return demo;
    }

    void applySettings() {
        texts.english = settings.english;
        sounds.on = settings.sound;
        sounds.volume = settings.volume / 100f;
    }

    private static Path savePath() {
        String appData = System.getenv("APPDATA");
        return appData != null ? Path.of(appData, "SolarClean", "save.dat")
                : Path.of(System.getProperty("user.home"), ".solarclean", "save.dat");
    }

    private void start(Game next) {
        game = next;
        waypoint = null;
        messageTimer = 0;
        if (park != null) park.dispose();
        park = new ParkRenderer(game.world());
        if (fence != null) fence.dispose();
        World world = game.world();
        fence = Meshes.fence(world.fenceMinX(), world.fenceMaxX(), world.fenceMinZ(), world.fenceMaxZ());
        hoverPanel = -1;
        hoverState = 0;
        // Start in der Gasse zwischen zwei Reihen.
        float row = game.world().z(0);
        player.set(0, 0, row + World.ROW_PITCH * Math.round(-row / World.ROW_PITCH) + World.ROW_PITCH / 2);
        game.setListener(new Game.Listener() {
            @Override
            public void panelCleaned(int panel) {
                World w = game.world();
                park.changed(w.stringOf(panel));
                if (!muted && tmp.set(w.x(panel), 0, w.z(panel)).dst2(player) < 900) {
                    particles.sparkle(w.x(panel), w.z(panel));
                    sounds.clean();
                }
            }

            @Override
            public void stringCompleted(int string) {
                if (muted) return;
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

    void buy(Upgrade u) {
        if (!game.buy(u)) return;
        sounds.bought();
        if (u.isUnlock()) say(texts.t("Neu ausgerüstet: ", "Now equipped: ") + texts.tool(game.tool()), 4);
    }

    void equip(Tool tool) {
        if (game.equip(tool)) sounds.bought();
    }

    void cheatMoney() {
        Dev.money(game);
    }

    void cheatClean() {
        muted = true;
        Dev.cleanMost(game);
        muted = false;
        if (screen == Screen.MAP) map.refresh(game.world());
    }

    void setWaypoint(float x, float z) {
        waypoint = new Vector2(x, z);
    }

    void markNearest() {
        int panel = game.world().nearestDirty(player.x, player.z);
        if (panel >= 0) setWaypoint(game.world().x(panel), game.world().z(panel));
    }

    /** Pfeil in Richtung (dx, dz), bezogen auf die Blickrichtung der Kamera. */
    String arrow(float dx, float dz) {
        float angle = MathUtils.atan2Deg(dx, -dz) + yaw; // 0 = geradeaus, 90 = rechts
        int sector = Math.floorMod(Math.round(angle / 45), 8);
        return String.valueOf("↑↗→↘↓↙←↖".charAt(sector));
    }

    void toggleFullscreen() {
        settings.fullscreen = !settings.fullscreen;
        if (settings.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        else Gdx.graphics.setWindowedMode(1280, 720);
        settings.save();
    }

    private void save() {
        if (screenshots != null || !hasSave) return;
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
        hud.resize(width, height);
    }

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        if (screenshots != null) {
            dt = 1 / 30f;
            script();
        }
        time += dt;
        sounds.update(dt);
        updateCursor();
        atHydrant = false;
        if (screen.running()) simulate(dt);
        else sounds.spraying(false);
        draw(dt);
        if (screenshots != null) capture();
    }

    private void simulate(float dt) {
        if (screen == Screen.PLAY) control(dt);
        else stride = 0;
        if (screen == Screen.CLEAN && screenshots == null) scrub(dt);
        else sounds.spraying(false);
        game.update(dt);
        if (screen == Screen.PLAY) {
            for (Game.Drone d : game.drones()) {
                if (d.spraying() && tmp.set(d.x(), 0, d.z()).dst2(player) < 1600) {
                    nozzle.set(d.x(), 2.5f, d.z());
                    particles.spray(nozzle, d.x(), 1.2f, d.z(), 0.5f, 3);
                }
            }
        }
        park.update(dt);
        // Drohnen putzen weiter, während die Karte offen ist: jede Sekunde neu zeichnen.
        mapTimer += dt;
        if (screen == Screen.MAP && mapTimer > 1) {
            mapTimer = 0;
            map.refresh(game.world());
        }
        messageTimer -= dt;
        saveTimer += dt;
        if (saveTimer > 30) {
            saveTimer = 0;
            save();
        }
    }

    /** Laufen, Zielen und Auffüllen. */
    private void control(float dt) {
        float forward = (pressed(Keys.W, Keys.UP) ? 1 : 0) - (pressed(Keys.S, Keys.DOWN) ? 1 : 0);
        float side = (pressed(Keys.D, Keys.RIGHT) ? 1 : 0) - (pressed(Keys.A, Keys.LEFT) ? 1 : 0);
        boolean walking = forward != 0 || side != 0;
        stride += ((walking ? 1 : 0) - stride) * Math.min(1, dt * 10);
        if (walking) {
            float sin = MathUtils.sinDeg(yaw), cos = MathUtils.cosDeg(yaw);
            tmp.set(-sin * forward + cos * side, 0, -cos * forward - sin * side).nor().scl(game.speed() * dt);
            float[] move = World.alongRows(tmp.x, tmp.z);
            World world = game.world();
            float[] next = world.walk(player.x, player.z, move[0], move[1], PLAYER_RADIUS);
            player.x = MathUtils.clamp(next[0], world.fenceMinX() + 0.5f, world.fenceMaxX() - 0.5f);
            player.z = MathUtils.clamp(next[1], world.fenceMinZ() + 0.5f, world.fenceMaxZ() - 0.5f);
            walkPhase += dt * game.speed() * 2.4f;
            int steps = (int) (walkPhase / MathUtils.PI);
            if (steps != lastStep) {
                lastStep = steps;
                sounds.step();
            }
            heading = MathUtils.atan2Deg(-move[0], -move[1]);
        }
        if (waypoint != null && waypoint.dst(player.x, player.z) < 5) waypoint = null;
        placeCamera(yaw, pitch, distance, settings.firstPerson);
        if (screenshots == null) {
            if (Gdx.input.isCursorCatched()) hover(Gdx.graphics.getWidth() / 2, Gdx.graphics.getHeight() / 2);
            else hover(Gdx.input.getX(), Gdx.input.getY());
        }
        if (game.nearHydrant(player.x, player.z)) {
            atHydrant = game.water() < game.tankCapacity();
            game.refill(dt);
        }
    }

    /** Schrubben in der Großansicht. */
    private void scrub(float dt) {
        float u = (hud.mouseX() - CloseUpView.left(hud)) / CloseUpView.width(hud);
        float v = 1 - (hud.mouseY() - CloseUpView.bottom(hud)) / CloseUpView.height(hud);
        boolean close = closeUp.update(game, scrubbing, u, v, dt);
        sounds.spraying(closeUp.removing);
        if (close) open(Screen.PLAY);
    }

    private static boolean pressed(int a, int b) {
        return Gdx.input.isKeyPressed(a) || Gdx.input.isKeyPressed(b);
    }

    /** @param eyes true: aus den Augen der Figur (Ego-Ansicht) */
    private void placeCamera(float yaw, float pitch, float distance, boolean eyes) {
        float flat = distance * MathUtils.cosDeg(pitch);
        camera.position.set(player.x + MathUtils.sinDeg(yaw) * flat, 1.2f + distance * MathUtils.sinDeg(pitch),
                player.z + MathUtils.cosDeg(yaw) * flat);
        camera.up.set(Vector3.Y);
        camera.near = 0.3f;
        camera.lookAt(player.x, 1.2f + distance * 0.15f, player.z);
        if (eyes) { // Augen der Figur statt Kamera hinter ihr
            camera.near = 0.08f;
            camera.position.set(player.x, 1.95f, player.z);
            float level = MathUtils.cosDeg(lookDown);
            camera.up.set(Vector3.Y);
            camera.direction.set(-MathUtils.sinDeg(yaw) * level, -MathUtils.sinDeg(lookDown),
                    -MathUtils.cosDeg(yaw) * level);
        }
        camera.far = Settings.RANGES[settings.quality] + 60;
        camera.update();
    }

    /** Welches Panel liegt unter diesem Bildschirmpunkt, und kann man es von hier putzen? */
    private void hover(int screenX, int screenY) {
        Ray ray = camera.getPickRay(screenX, screenY);
        World world = game.world();
        float[] hit = world.pick(ray.origin.x, ray.origin.y, ray.origin.z,
                ray.direction.x, ray.direction.y, ray.direction.z);
        hoverPanel = hit == null ? -1 : world.panelAt(hit[0], hit[2]);
        if (hoverPanel < 0) {
            hoverState = 0;
        } else if (Math.hypot(world.x(hoverPanel) - player.x, world.z(hoverPanel) - player.z) > Game.SELECT_REACH) {
            hoverState = 2;
        } else {
            hoverState = world.dirt(hoverPanel) > 0 ? 1 : 3;
        }
    }

    private void draw(float dt) {
        float range = Settings.RANGES[settings.quality];
        boolean sub = screen == Screen.SETTINGS || screen == Screen.HELP || screen == Screen.CREDITS;
        boolean title = screen == Screen.TITLE || screen == Screen.NEW_GAME || sub && returnTo == Screen.TITLE;
        // Im Startbildschirm kreist die Kamera langsam über den Park.
        if (title) placeCamera(time * 3, 24, 24, false);
        else placeCamera(yaw, pitch, distance, settings.firstPerson);
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        Gdx.gl.glClearColor(0.62f, 0.76f, 0.92f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        if (screen == Screen.PLAY && hoverState > 0) {
            aim.set(game.world().x(hoverPanel), game.world().z(hoverPanel), 0, hoverState);
        } else {
            aim.set(0, 0, 0, 0);
        }

        drawSky(range);
        solid.bind();
        solid.setUniformMatrix("u_viewProj", camera.combined);
        solid.setUniformf("u_eye", camera.position);
        solid.setUniformf("u_range", range);
        solid.setUniformf("u_ground", 1);
        solid.setUniformf("u_rowZ", game.world().z(0));
        solid(ground3d, model.idt().setToTranslation(player.x, 0, player.z));
        solid.setUniformf("u_ground", 0);
        if (settings.quality > 0) drawTufts();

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
        solid(fence, model.idt());
        if (!settings.firstPerson || title) drawFigure();
        int s = game.pigeonString();
        if (s >= 0) {
            int panel = s * World.STRING_LENGTH + World.STRING_LENGTH / 2;
            float y = 2.8f + MathUtils.sin(time * 4) * 0.25f;
            solid(pigeon, model.idt().setToTranslation(game.world().x(panel), y, game.world().z(panel))
                    .rotate(Vector3.Y, time * 40));
        }

        drawDrones(range);

        park.render(camera, range, settings.quality > 0, time, aim);
        if (waypoint != null && !title) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glDepthMask(false);
            solid.bind();
            solid.setUniformf("u_range", 100000); // die Säule soll auch in der Ferne nicht im Dunst verschwinden
            solid(beacon, model.idt().setToTranslation(waypoint.x, 0, waypoint.y));
            solid.setUniformf("u_range", range);
            Gdx.gl.glDepthMask(true);
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
        particles.render(camera, screen == Screen.PAUSE ? 0 : dt);

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        ui.draw();
    }

    private void drawSky(float range) {
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        sky.bind();
        sky.setUniformMatrix("u_inverse", camera.invProjectionView);
        sky.setUniformf("u_eye", camera.position);
        sky.setUniformf("u_time", time);
        screenQuad.render(sky, GL20.GL_TRIANGLES);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
    }

    /** Wiesenstücke rund um die Figur, am Reihenraster ausgerichtet. */
    private void drawTufts() {
        float row = game.world().z(0);
        int reach = settings.quality + 1;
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

    // --- Testbilder ----------------------------------------------------------------------

    private void script() {
        frame++;
        if (frame == 20) open(Screen.NEW_GAME);
        if (frame == 26) openSub(Screen.HELP);
        if (frame == 32) {
            open(Screen.TITLE);
            openSub(Screen.SETTINGS);
        }
        if (frame == 38) {
            returnTo = Screen.TITLE;
            startNew(WorldSize.SMALL);
            game.addMoney(1500);
            game.buy(Upgrade.CAN_UNLOCK);
            game.buy(Upgrade.HOSE_UNLOCK);
            messageTimer = 0;
        }
        if (frame >= 40 && frame <= 47) hover(690, 330); // echter Weg vom Mauszeiger auf die Panelfläche
        if (frame == 48) {
            openPanel(hoverState == 1 ? hoverPanel : game.world().nearestDirty(player.x, player.z));
        }
        if (frame >= 49 && frame < 64) { // ein paar Striche über das Panel
            float t = (frame - 49) / 15f;
            closeUp.update(game, true, 0.15f + 0.7f * (t * 3 % 1), 0.15f + 0.45f * t, 1 / 20f);
        }
        if (frame >= 68 && frame < 82 && screen == Screen.CLEAN) { // alles fertig schrubben
            for (int k = 0; k < 40 && !closeUp.done; k++) {
                game.refill(1);
                closeUp.update(game, true, (k % 5) / 4f, ((frame * 40 + k) / 5 % 9) / 8f, 0.2f);
            }
        }
        if (frame == 86) {
            open(Screen.PLAY);
            game.addMoney(2500);
            for (int s = 0; s < game.world().stringCount() / 3; s++) game.cleanString(s * 3);
            settings.firstPerson = true;
            yaw = 20;
            lookDown = 24;
            messageTimer = 0;
        }
        if (frame >= 88 && frame < 94) hover(640, 360);
        if (frame == 94) {
            settings.firstPerson = false;
            open(Screen.UPGRADES);
            ui.tab = de.solarclean.core.Device.WATERING_CAN;
        }
        if (frame == 100) {
            ui.tab = de.solarclean.core.Device.DRONE;
            game.addMoney(80000);
            game.buy(Upgrade.DRONE);
            game.buy(Upgrade.DRONE);
        }
        if (frame == 106) ui.tab = de.solarclean.core.Device.PRESSURE_WASHER;
        if (frame == 112) {
            cheatClean();
            setWaypoint(40, -60);
            open(Screen.MAP);
        }
        if (frame == 118) open(Screen.PAUSE);
        if (frame == 124) { // an den Zaun stellen
            open(Screen.PLAY);
            messageTimer = 0;
            waypoint = null;
            player.set(game.world().fenceMinX() + 4, 0, game.world().fenceMaxZ() - 3);
            yaw = 40;
            pitch = 24;
            distance = 12;
        }
    }

    private void capture() {
        String name = switch (frame) {
            case 16 -> "01-titel";
            case 24 -> "02-neues-spiel";
            case 30 -> "03-hilfe";
            case 36 -> "04-einstellungen";
            case 46 -> "05-panel-waehlen";
            case 66 -> "06-grossansicht";
            case 83 -> "07-sauber";
            case 92 -> "08-ego-ansicht";
            case 98 -> "09-upgrades-kanne";
            case 104 -> "10-upgrades-drohnen";
            case 110 -> "11-upgrades-gesperrt";
            case 116 -> "12-karte";
            case 122 -> "13-pause";
            case 134 -> "14-zaun";
            default -> null;
        };
        if (name != null) {
            Pixmap image = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(),
                    Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(Path.of(screenshots, name + ".png").toAbsolutePath().toString()),
                    image, 6, true);
            image.dispose();
        }
        if (frame >= 140) Gdx.app.exit();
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
        closeUp.dispose();
        fence.dispose();
        solid.dispose();
        sky.dispose();
        body.dispose();
        leg.dispose();
        shadow.dispose();
        tufts.dispose();
        screenQuad.dispose();
        map.dispose();
        beacon.dispose();
        hydrant.dispose();
        pigeon.dispose();
        ground3d.dispose();
    }
}
