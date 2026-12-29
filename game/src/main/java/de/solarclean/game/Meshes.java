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

    /** Figur, Blick nach -z, Füße bei y=0. */
    static Mesh figure() {
        Color trousers = new Color(0.16f, 0.2f, 0.3f, 1), jacket = new Color(0.95f, 0.45f, 0.08f, 1);
        Color skin = new Color(0.86f, 0.65f, 0.5f, 1), hat = new Color(0.95f, 0.85f, 0.15f, 1);
        Color tank = new Color(0.12f, 0.45f, 0.8f, 1), metal = new Color(0.3f, 0.32f, 0.35f, 1);
        return new Boxes()
                .box(-0.14f, 0.4f, 0, 0.2f, 0.8f, 0.24f, trousers)
                .box(0.14f, 0.4f, 0, 0.2f, 0.8f, 0.24f, trousers)
                .box(0, 1.12f, 0, 0.56f, 0.66f, 0.32f, jacket)
                .box(0, 1.62f, 0, 0.3f, 0.3f, 0.3f, skin)
                .box(0, 1.81f, 0, 0.42f, 0.12f, 0.42f, hat)
                .box(0, 1.15f, 0.3f, 0.4f, 0.55f, 0.28f, tank)
                .box(0.36f, 1.1f, -0.12f, 0.14f, 0.14f, 0.42f, jacket)
                .box(0.36f, 1.1f, -0.55f, 0.07f, 0.07f, 0.6f, metal)
                .build();
    }

    static Mesh hydrant() {
        Color red = new Color(0.85f, 0.1f, 0.08f, 1), cap = new Color(0.2f, 0.55f, 0.95f, 1);
        return new Boxes()
                .box(0, 0.45f, 0, 0.45f, 0.9f, 0.45f, red)
                .box(0, 0.6f, 0, 0.75f, 0.2f, 0.25f, red)
                .box(0, 1.0f, 0, 0.55f, 0.2f, 0.55f, cap)
                .box(0, 1.55f, 0, 0.07f, 0.9f, 0.07f, cap) // Mast, damit man ihn von weitem sieht
                .box(0, 2.05f, 0, 0.34f, 0.2f, 0.07f, cap)
                .build();
    }

    static Mesh pigeon() {
        Color grey = new Color(0.55f, 0.57f, 0.65f, 1), beak = new Color(0.95f, 0.65f, 0.1f, 1);
        Color white = new Color(0.95f, 0.95f, 0.95f, 1), black = new Color(0.05f, 0.05f, 0.05f, 1);
        return new Boxes()
                .box(0, 0, 0, 0.7f, 0.6f, 1.0f, grey)
                .box(0, 0.45f, -0.5f, 0.45f, 0.45f, 0.45f, grey)
                .box(0, 0.42f, -0.82f, 0.14f, 0.12f, 0.24f, beak)
                .box(0.17f, 0.56f, -0.73f, 0.14f, 0.14f, 0.04f, white)
                .box(-0.17f, 0.56f, -0.73f, 0.14f, 0.14f, 0.04f, white)
                .box(0.17f, 0.56f, -0.76f, 0.06f, 0.06f, 0.02f, black)
                .box(-0.17f, 0.56f, -0.76f, 0.06f, 0.06f, 0.02f, black)
                .box(0.55f, 0.1f, 0.05f, 0.4f, 0.1f, 0.6f, grey)
                .box(-0.55f, 0.1f, 0.05f, 0.4f, 0.1f, 0.6f, grey)
                .box(0, 0.1f, 0.65f, 0.4f, 0.08f, 0.35f, grey)
                .build();
    }

    static Mesh ground(float half) {
        return new Boxes().box(0, -0.55f, 0, half * 2, 1f, half * 2, Color.WHITE).build();
    }

    /** Ziel-Ring mit Radius 1 am Boden. */
    static Mesh ring() {
        Boxes b = new Boxes();
        Color c = new Color(0.6f, 0.9f, 1f, 1);
        for (int i = 0; i < 40; i++) {
            float a = (float) (i * Math.PI * 2 / 40);
            b.box((float) Math.cos(a), 0, (float) Math.sin(a), 0.08f, 0.03f, 0.08f, c);
        }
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
