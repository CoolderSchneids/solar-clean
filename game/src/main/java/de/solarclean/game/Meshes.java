package de.solarclean.game;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.FloatArray;

/** Erzeugt alle Modelle per Code. */
final class Meshes {
    /** Ein Solarpanel: geneigte Glasfläche (mit UV), Rahmen und zwei Pfosten (UV negativ). */
    static Mesh panel() {
        FloatArray v = new FloatArray();
        float w = 0.6f, tilt = (float) Math.toRadians(30), half = 0.95f;
        float dy = (float) Math.sin(tilt) * half, dz = (float) Math.cos(tilt) * half, cy = 1.15f;
        Vector3 n = new Vector3(0, (float) Math.cos(tilt), (float) Math.sin(tilt));
        // Rahmen etwas größer und knapp darunter
        quad(v, n, -w - 0.04f, cy - dy - 0.03f, dz + 0.04f, w + 0.04f, cy + dy - 0.01f, -dz - 0.04f, false);
        quad(v, n, -w, cy - dy + 0.015f, dz, w, cy + dy + 0.015f, -dz, true);
        for (float px : new float[] {-0.4f, 0.4f}) {
            Vector3 front = new Vector3(0, 0, 1);
            quad(v, front, px - 0.04f, 0, 0, px + 0.04f, cy, 0, false);
        }
        Mesh mesh = new Mesh(true, v.size / 8, 0, VertexAttribute.Position(), VertexAttribute.Normal(),
                VertexAttribute.TexCoords(0));
        mesh.setVertices(v.toArray());
        return mesh;
    }

    private static void quad(FloatArray v, Vector3 n, float x0, float y0, float z0, float x1, float y1, float z1,
            boolean uv) {
        float u0 = uv ? 0 : -1, u1 = uv ? 1 : -1, t0 = uv ? 0 : -1, t1 = uv ? 1 : -1;
        put(v, n, x0, y0, z0, u0, t0);
        put(v, n, x1, y0, z0, u1, t0);
        put(v, n, x1, y1, z1, u1, t1);
        put(v, n, x0, y0, z0, u0, t0);
        put(v, n, x1, y1, z1, u1, t1);
        put(v, n, x0, y1, z1, u0, t1);
    }

    private static void put(FloatArray v, Vector3 n, float x, float y, float z, float u, float t) {
        v.add(x, y, z);
        v.add(n.x, n.y, n.z);
        v.add(u, t);
    }

    /** Sammelt farbige Quader zu einem Mesh. */
    static final class Boxes {
        private final FloatArray v = new FloatArray();

        Boxes box(float cx, float cy, float cz, float sx, float sy, float sz, Color c) {
            float x0 = cx - sx / 2, x1 = cx + sx / 2, y0 = cy - sy / 2, y1 = cy + sy / 2;
            float z0 = cz - sz / 2, z1 = cz + sz / 2;
            face(c, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
            face(c, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
            face(c, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
            face(c, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
            face(c, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
            face(c, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
            return this;
        }

        /** Runder Körper (Kugel, Ei). */
        Boxes ball(float cx, float cy, float cz, float rx, float ry, float rz, Color c) {
            int around = 14, down = 9;
            for (int j = 0; j < down; j++) {
                double a0 = Math.PI * j / down - Math.PI / 2, a1 = Math.PI * (j + 1) / down - Math.PI / 2;
                for (int i = 0; i < around; i++) {
                    double b0 = Math.PI * 2 * i / around, b1 = Math.PI * 2 * (i + 1) / around;
                    double[][] q = {{a0, b0}, {a1, b0}, {a1, b1}, {a0, b0}, {a1, b1}, {a0, b1}};
                    for (double[] p : q) {
                        float x = (float) (Math.cos(p[0]) * Math.cos(p[1])), y = (float) Math.sin(p[0]);
                        float z = (float) (Math.cos(p[0]) * Math.sin(p[1]));
                        vertex(cx + x * rx, cy + y * ry, cz + z * rz, x / rx, y / ry, z / rz, c);
                    }
                }
            }
            return this;
        }

        /** Rohr mit runden Enden von a nach b; r0 und r1 sind die Radien. */
        Boxes tube(float ax, float ay, float az, float bx, float by, float bz, float r0, float r1, Color c) {
            Vector3 axis = new Vector3(bx - ax, by - ay, bz - az).nor();
            Vector3 u = new Vector3(Math.abs(axis.y) < 0.9f ? Vector3.Y : Vector3.X).crs(axis).nor();
            Vector3 w = new Vector3(axis).crs(u);
            int sides = 12;
            for (int i = 0; i < sides; i++) {
                double a0 = Math.PI * 2 * i / sides, a1 = Math.PI * 2 * (i + 1) / sides;
                Vector3 n0 = new Vector3(u).scl((float) Math.cos(a0)).mulAdd(w, (float) Math.sin(a0));
                Vector3 n1 = new Vector3(u).scl((float) Math.cos(a1)).mulAdd(w, (float) Math.sin(a1));
                vertex(ax + n0.x * r0, ay + n0.y * r0, az + n0.z * r0, n0.x, n0.y, n0.z, c);
                vertex(ax + n1.x * r0, ay + n1.y * r0, az + n1.z * r0, n1.x, n1.y, n1.z, c);
                vertex(bx + n1.x * r1, by + n1.y * r1, bz + n1.z * r1, n1.x, n1.y, n1.z, c);
                vertex(ax + n0.x * r0, ay + n0.y * r0, az + n0.z * r0, n0.x, n0.y, n0.z, c);
                vertex(bx + n1.x * r1, by + n1.y * r1, bz + n1.z * r1, n1.x, n1.y, n1.z, c);
                vertex(bx + n0.x * r1, by + n0.y * r1, bz + n0.z * r1, n0.x, n0.y, n0.z, c);
            }
            ball(ax, ay, az, r0, r0, r0, c);
            return ball(bx, by, bz, r1, r1, r1, c);
        }

        /** Ein Grashalm als Dreieck; die Normale zeigt nach oben, damit er wie der Boden leuchtet. */
        void blade(float x0, float z0, float x1, float h, float z1, float half, Color c) {
            vertex(x0 - half, 0, z0, 0, 1, 0, c);
            vertex(x0 + half, 0, z0, 0, 1, 0, c);
            vertex(x1, h, z1, 0, 1, 0, c);
        }

        private void vertex(float x, float y, float z, float nx, float ny, float nz, Color c) {
            v.add(x, y, z);
            v.add(nx, ny, nz);
            v.add(c.r, c.g, c.b, c.a);
        }

        private void face(Color c, float nx, float ny, float nz, float... p) {
            for (int i : new int[] {0, 1, 2, 0, 2, 3}) {
                v.add(p[i * 3], p[i * 3 + 1], p[i * 3 + 2]);
                v.add(nx, ny, nz);
                v.add(c.r, c.g, c.b, c.a);
            }
        }

        Mesh build() {
            Mesh mesh = new Mesh(true, v.size / 10, 0, VertexAttribute.Position(), VertexAttribute.Normal(),
                    new VertexAttribute(Usage.ColorUnpacked, 4, "a_color"));
            mesh.setVertices(v.toArray());
            return mesh;
        }
    }

    private static final Color TROUSERS = new Color(0.17f, 0.24f, 0.40f, 1);
    private static final Color BOOT = new Color(0.24f, 0.15f, 0.09f, 1);
    private static final Color SHIRT = new Color(0.20f, 0.52f, 0.78f, 1);
    private static final Color VEST = new Color(1.0f, 0.48f, 0.05f, 1);
    private static final Color REFLECT = new Color(0.90f, 0.95f, 0.75f, 1);
    private static final Color SKIN = new Color(0.94f, 0.70f, 0.54f, 1);
    private static final Color HAIR = new Color(0.36f, 0.20f, 0.09f, 1);
    private static final Color CAP = new Color(0.98f, 0.80f, 0.10f, 1);
    private static final Color GLOVE = new Color(0.20f, 0.22f, 0.24f, 1);
    private static final Color METAL = new Color(0.55f, 0.59f, 0.64f, 1);
    private static final Color TANK = new Color(0.10f, 0.60f, 0.86f, 1);
    private static final Color DARK = new Color(0.06f, 0.05f, 0.05f, 1);

    /** Oberkörper der Figur: Blick nach -z, Hüfte bei y=0.8. */
    static Mesh body() {
        Boxes b = new Boxes();
        // Rumpf mit Warnweste
        b.tube(0, 0.88f, 0, 0, 1.30f, 0, 0.23f, 0.27f, SHIRT);
        b.tube(0, 0.98f, 0, 0, 1.28f, 0, 0.255f, 0.285f, VEST);
        b.tube(0, 1.08f, 0, 0, 1.12f, 0, 0.275f, 0.28f, REFLECT);
        b.ball(0, 0.87f, 0, 0.23f, 0.13f, 0.20f, TROUSERS);
        // Kopf, Haare, Gesicht
        b.ball(0, 1.68f, 0, 0.25f, 0.26f, 0.25f, SKIN);
        b.ball(0, 1.72f, 0.05f, 0.265f, 0.24f, 0.25f, HAIR);
        for (float x : new float[] {-0.095f, 0.095f}) {
            b.ball(x, 1.70f, -0.232f, 0.045f, 0.055f, 0.03f, Color.WHITE);
            b.ball(x, 1.697f, -0.258f, 0.025f, 0.033f, 0.018f, DARK);
        }
        b.ball(0, 1.63f, -0.255f, 0.045f, 0.038f, 0.045f, SKIN);
        // Kappe mit Schirm
        b.ball(0, 1.85f, 0.01f, 0.27f, 0.14f, 0.27f, CAP);
        b.ball(0, 1.83f, -0.24f, 0.18f, 0.03f, 0.17f, CAP);
        // Wassertank mit Gurten
        b.tube(0, 0.98f, 0.38f, 0, 1.36f, 0.38f, 0.19f, 0.19f, TANK);
        b.tube(0, 1.54f, 0.38f, 0, 1.60f, 0.38f, 0.07f, 0.07f, METAL);
        b.tube(0, 1.10f, 0.38f, 0, 1.13f, 0.38f, 0.205f, 0.205f, METAL);
        for (float x : new float[] {-0.14f, 0.14f}) b.tube(x, 1.00f, -0.25f, x, 1.38f, -0.17f, 0.035f, 0.035f, GLOVE);
        // Arme halten die Lanze auf der rechten Seite
        b.tube(0.27f, 1.34f, 0, 0.40f, 1.10f, -0.10f, 0.095f, 0.075f, SHIRT);
        b.tube(0.40f, 1.10f, -0.10f, 0.36f, 1.10f, -0.36f, 0.075f, 0.062f, SKIN);
        b.ball(0.36f, 1.10f, -0.40f, 0.085f, 0.085f, 0.085f, GLOVE);
        b.tube(-0.27f, 1.34f, 0, -0.24f, 1.08f, -0.22f, 0.095f, 0.075f, SHIRT);
        b.tube(-0.24f, 1.08f, -0.22f, 0.28f, 1.08f, -0.30f, 0.075f, 0.062f, SKIN);
        b.ball(0.31f, 1.08f, -0.31f, 0.085f, 0.085f, 0.085f, GLOVE);
        // Lanze und Schlauch
        b.tube(0.36f, 1.10f, -0.22f, 0.36f, 1.10f, -0.85f, 0.035f, 0.032f, METAL);
        b.tube(0.36f, 1.10f, -0.83f, 0.36f, 1.10f, -0.90f, 0.06f, 0.075f, CAP);
        b.tube(0.36f, 1.05f, -0.24f, 0.30f, 0.82f, 0.10f, 0.03f, 0.03f, DARK);
        b.tube(0.30f, 0.82f, 0.10f, 0.08f, 0.98f, 0.40f, 0.03f, 0.03f, DARK);
        return b.build();
    }

    /** Ein Bein, Hüfte im Ursprung, Fuß bei y=-0.85 (wird beim Laufen geschwenkt). */
    static Mesh leg() {
        Boxes b = new Boxes();
        b.tube(0, 0, 0, 0, -0.66f, 0, 0.115f, 0.085f, TROUSERS);
        b.tube(0, -0.62f, 0, 0, -0.76f, 0, 0.105f, 0.11f, BOOT);
        b.ball(0, -0.78f, -0.06f, 0.115f, 0.085f, 0.18f, BOOT);
        return b.build();
    }

    /** Weicher runder Schatten unter der Figur. */
    static Mesh shadow() {
        Boxes b = new Boxes();
        for (int k = 0; k < 3; k++) {
            float r = 0.55f - k * 0.12f;
            b.ball(0, 0.012f + k * 0.004f, 0, r, 0.002f, r, new Color(0, 0.02f, 0.04f, 0.16f));
        }
        return b.build();
    }

    static Mesh hydrant() {
        Color red = new Color(0.88f, 0.12f, 0.08f, 1), cap = new Color(0.2f, 0.62f, 0.98f, 1);
        Boxes b = new Boxes();
        b.tube(0, 0.04f, 0, 0, 0.12f, 0, 0.30f, 0.28f, METAL);
        b.tube(0, 0.14f, 0, 0, 0.80f, 0, 0.20f, 0.18f, red);
        b.ball(0, 0.86f, 0, 0.23f, 0.17f, 0.23f, red);
        b.tube(-0.30f, 0.55f, 0, 0.30f, 0.55f, 0, 0.09f, 0.09f, red);
        b.ball(-0.36f, 0.55f, 0, 0.06f, 0.11f, 0.11f, METAL);
        b.ball(0.36f, 0.55f, 0, 0.06f, 0.11f, 0.11f, METAL);
        b.tube(0, 0.98f, 0, 0, 1.70f, 0, 0.025f, 0.025f, METAL); // Mast, damit man ihn von weitem sieht
        b.ball(0, 1.80f, 0, 0.09f, 0.11f, 0.09f, cap);
        b.tube(0, 1.86f, 0, 0, 1.98f, 0, 0.055f, 0.0f, cap);
        return b.build();
    }

    static Mesh pigeon() {
        Color grey = new Color(0.60f, 0.62f, 0.72f, 1), wing = new Color(0.42f, 0.45f, 0.55f, 1);
        Color beak = new Color(0.98f, 0.65f, 0.1f, 1), neck = new Color(0.30f, 0.62f, 0.52f, 1);
        Boxes b = new Boxes();
        b.ball(0, 0, 0.05f, 0.38f, 0.34f, 0.55f, grey);
        b.ball(0, 0.22f, -0.34f, 0.24f, 0.26f, 0.22f, neck);
        b.ball(0, 0.48f, -0.46f, 0.25f, 0.24f, 0.25f, grey);
        b.tube(0, 0.44f, -0.68f, 0, 0.42f, -0.90f, 0.07f, 0.01f, beak);
        for (float x : new float[] {-0.13f, 0.13f}) {
            b.ball(x, 0.55f, -0.66f, 0.075f, 0.08f, 0.05f, Color.WHITE);
            b.ball(x, 0.55f, -0.708f, 0.035f, 0.04f, 0.02f, DARK);
        }
        b.ball(0.46f, 0.06f, 0.08f, 0.30f, 0.07f, 0.34f, wing);
        b.ball(-0.46f, 0.06f, 0.08f, 0.30f, 0.07f, 0.34f, wing);
        b.ball(0, 0.08f, 0.66f, 0.22f, 0.05f, 0.24f, wing);
        return b.build();
    }

    /**
     * Grasbüschel und Blumen für ein Stück Wiese: 16 m breit, vier Reihenabstände tief.
     * z=0 liegt auf einer Panelreihe, die Wege (z=2, 6, ...) bleiben frei.
     */
    static Mesh tufts() {
        Color[] greens = {new Color(0.30f, 0.52f, 0.12f, 1), new Color(0.45f, 0.66f, 0.18f, 1),
            new Color(0.58f, 0.70f, 0.24f, 1)};
        Color yellow = new Color(1f, 0.84f, 0.16f, 1), white = new Color(0.97f, 0.97f, 0.92f, 1);
        java.util.Random random = new java.util.Random(5);
        Boxes b = new Boxes();
        for (int k = 0; k < 260; k++) {
            float x = random.nextFloat() * 16, z = random.nextFloat() * 16;
            float lane = Math.abs(z % 4 - 2);
            if (lane < 0.65f) continue;
            Color green = greens[random.nextInt(greens.length)];
            for (int blade = 0; blade < 4; blade++) {
                float dx = random.nextFloat() * 0.22f - 0.11f, dz = random.nextFloat() * 0.22f - 0.11f;
                float h = 0.10f + random.nextFloat() * 0.17f;
                b.blade(x + dx * 0.4f, z + dz * 0.4f, x + dx, h, z + dz, 0.028f, green);
            }
            if (random.nextInt(7) == 0) {
                Color petal = random.nextBoolean() ? yellow : white;
                b.blade(x, z, x, 0.2f, z, 0.012f, green);
                b.box(x, 0.21f, z, 0.075f, 0.025f, 0.075f, petal);
            }
        }
        return b.build();
    }

    static Mesh drone() {
        Color white = new Color(0.95f, 0.96f, 0.98f, 1);
        Boxes b = new Boxes();
        b.ball(0, 0, 0, 0.34f, 0.18f, 0.34f, white);
        b.ball(0, 0.10f, 0, 0.20f, 0.14f, 0.20f, TANK);
        b.ball(0, 0.03f, -0.31f, 0.09f, 0.07f, 0.05f, DARK);
        b.tube(-0.52f, 0.04f, -0.52f, 0.52f, 0.04f, 0.52f, 0.035f, 0.035f, METAL);
        b.tube(-0.52f, 0.04f, 0.52f, 0.52f, 0.04f, -0.52f, 0.035f, 0.035f, METAL);
        for (float x : new float[] {-0.52f, 0.52f}) {
            for (float z : new float[] {-0.52f, 0.52f}) b.tube(x, 0.02f, z, x, 0.13f, z, 0.07f, 0.05f, VEST);
        }
        b.tube(0, -0.14f, 0, 0, -0.30f, 0, 0.05f, 0.08f, CAP);
        return b.build();
    }

    /** Ein Rotor, Drehachse im Ursprung. */
    static Mesh rotor() {
        Color blade = new Color(0.22f, 0.25f, 0.30f, 1);
        return new Boxes()
                .box(0, 0, 0, 0.62f, 0.012f, 0.06f, blade)
                .box(0, 0, 0, 0.06f, 0.012f, 0.62f, blade)
                .build();
    }

    /** Holzzaun rund um den Park: Pfosten alle drei Meter und zwei Latten je Seite. */
    static Mesh fence(float minX, float maxX, float minZ, float maxZ) {
        Color post = new Color(0.42f, 0.27f, 0.14f, 1), rail = new Color(0.62f, 0.43f, 0.22f, 1);
        Boxes b = new Boxes();
        float width = maxX - minX, depth = maxZ - minZ;
        int across = Math.max(1, Math.round(width / 3)), down = Math.max(1, Math.round(depth / 3));
        for (int i = 0; i <= across; i++) {
            float x = minX + width * i / across;
            b.box(x, 0.75f, minZ, 0.18f, 1.5f, 0.18f, post);
            b.box(x, 0.75f, maxZ, 0.18f, 1.5f, 0.18f, post);
        }
        for (int i = 1; i < down; i++) {
            float z = minZ + depth * i / down;
            b.box(minX, 0.75f, z, 0.18f, 1.5f, 0.18f, post);
            b.box(maxX, 0.75f, z, 0.18f, 1.5f, 0.18f, post);
        }
        float middleX = (minX + maxX) / 2, middleZ = (minZ + maxZ) / 2;
        for (float y : new float[] {0.65f, 1.2f}) {
            b.box(middleX, y, minZ, width, 0.13f, 0.07f, rail);
            b.box(middleX, y, maxZ, width, 0.13f, 0.07f, rail);
            b.box(minX, y, middleZ, 0.07f, 0.13f, depth, rail);
            b.box(maxX, y, middleZ, 0.07f, 0.13f, depth, rail);
        }
        return b.build();
    }

    static Mesh ground(float half) {
        return new Boxes().box(0, -0.55f, 0, half * 2, 1f, half * 2, Color.WHITE).build();
    }

    /** Bildschirmfüllendes Dreieck für den Himmel. */
    static Mesh screen() {
        Mesh mesh = new Mesh(true, 3, 0, VertexAttribute.Position());
        mesh.setVertices(new float[] {-1, -1, 0, 3, -1, 0, -1, 3, 0});
        return mesh;
    }

    /** Senkrechte Markierung, die von weitem den Kartenpunkt zeigt. */
    static Mesh beacon() {
        Boxes b = new Boxes();
        b.box(0, 30, 0, 0.6f, 60, 0.6f, new Color(1f, 0.85f, 0.25f, 0.6f)); // Maße sind ganze Kantenlängen: 0 bis 60 m hoch
        return b.build();
    }

    static Mesh droplet() {
        float[] v = {0, 1, 0, 1, 0, 0, 0, 0, 1, 0, 1, 0, 0, 0, 1, -1, 0, 0, 0, 1, 0, -1, 0, 0, 0, 0, -1,
            0, 1, 0, 0, 0, -1, 1, 0, 0, 0, -1, 0, 0, 0, 1, 1, 0, 0, 0, -1, 0, -1, 0, 0, 0, 0, 1,
            0, -1, 0, 0, 0, -1, -1, 0, 0, 0, -1, 0, 1, 0, 0, 0, 0, -1};
        Mesh mesh = new Mesh(true, v.length / 3, 0, VertexAttribute.Position());
        mesh.setVertices(v);
        return mesh;
    }
}
