package de.solarclean.game;

import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

/** Wassertropfen und Funkeln. Feste Anzahl, keine Speicheranforderung pro Bild. */
final class Particles implements Disposable {
    private static final int MAX = 3000;
    private static final float GRAVITY = 14f;

    private final float[] state = new float[MAX * 8]; // Position, Geschwindigkeit, Restzeit, Größe
    private final float[] data = new float[MAX * 4];
    private final Mesh mesh = Meshes.droplet();
    private final ShaderProgram shader = Shaders.drop();
    private int next;

    Particles() {
        mesh.enableInstancedRendering(false, MAX, new VertexAttribute(Usage.Generic, 4, "i_drop"));
    }

    private void add(float x, float y, float z, float vx, float vy, float vz, float life, float size) {
        int i = next * 8;
        next = (next + 1) % MAX;
        state[i] = x; state[i + 1] = y; state[i + 2] = z;
        state[i + 3] = vx; state[i + 4] = vy; state[i + 5] = vz;
        state[i + 6] = life; state[i + 7] = size;
    }

    /** Strahl von der Düse in einem Bogen auf den Zielkreis. */
    void spray(Vector3 from, float tx, float ty, float tz, float spread, int count) {
        for (int k = 0; k < count; k++) {
            float angle = MathUtils.random(MathUtils.PI2), r = spread * (float) Math.sqrt(MathUtils.random());
            float x = tx + MathUtils.cos(angle) * r, z = tz + MathUtils.sin(angle) * r;
            float t = 0.28f + MathUtils.random(0.07f);
            add(from.x, from.y, from.z, (x - from.x) / t, (ty - from.y) / t + GRAVITY * t / 2, (z - from.z) / t,
                    t, 0.045f + MathUtils.random(0.04f));
        }
    }

    /** Kleine Spritzer, wenn ein Panel fertig ist. */
    void sparkle(float x, float z) {
        for (int k = 0; k < 10; k++) {
            add(x + MathUtils.random(-0.5f, 0.5f), 1.3f, z + MathUtils.random(-0.6f, 0.6f),
                    MathUtils.random(-1f, 1f), MathUtils.random(2f, 4.5f), MathUtils.random(-1f, 1f), 0.6f, 0.05f);
        }
    }

    void render(Camera camera, float dt) {
        int n = 0;
        for (int i = 0; i < state.length; i += 8) {
            if (state[i + 6] <= 0) continue;
            state[i + 6] -= dt;
            state[i + 4] -= GRAVITY * dt;
            state[i] += state[i + 3] * dt;
            state[i + 1] += state[i + 4] * dt;
            state[i + 2] += state[i + 5] * dt;
            data[n++] = state[i];
            data[n++] = state[i + 1];
            data[n++] = state[i + 2];
            data[n++] = state[i + 7];
        }
        if (n == 0) return;
        mesh.setInstanceData(data, 0, n);
        com.badlogic.gdx.Gdx.gl.glEnable(GL20.GL_BLEND);
        shader.bind();
        shader.setUniformMatrix("u_viewProj", camera.combined);
        mesh.render(shader, GL20.GL_TRIANGLES);
        com.badlogic.gdx.Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    @Override
    public void dispose() {
        mesh.dispose();
        shader.dispose();
    }
}
