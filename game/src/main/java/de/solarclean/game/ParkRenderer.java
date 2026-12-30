package de.solarclean.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Camera;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import de.solarclean.core.World;

/**
 * Zeichnet alle Panels per Instancing. Der Park ist in Kacheln geteilt; gezeichnet wird nur,
 * was nah genug und im Bild ist, hochgeladen nur, was sich geändert hat.
 */
final class ParkRenderer implements Disposable {
    private static final int CHUNK_COLUMNS = 4, CHUNK_ROWS = 16;

    private final class Chunk {
        final int firstColumn, firstRow;
        final Vector3 center = new Vector3();
        float[] data;
        Mesh mesh;
        int instances;
        boolean changed = true;

        Chunk(int column, int row) {
            firstColumn = column;
            firstRow = row;
            float x = (column + CHUNK_COLUMNS / 2f) * World.STRING_PITCH - world.columns() * World.STRING_PITCH / 2f;
            float z = (row + CHUNK_ROWS / 2f) * World.ROW_PITCH - rows * World.ROW_PITCH / 2f;
            center.set(x, 1, z);
        }
    }

    private final World world;
    private final int rows, chunksX, chunksZ;
    private final Chunk[] chunks;
    private final float[] glow;
    private final ShaderProgram shader = Shaders.panel();
    private final float radius = (float) Math.hypot(CHUNK_COLUMNS * World.STRING_PITCH, CHUNK_ROWS * World.ROW_PITCH) / 2;
    private int glowing;

    ParkRenderer(World world) {
        this.world = world;
        rows = (world.stringCount() + world.columns() - 1) / world.columns();
        chunksX = (world.columns() + CHUNK_COLUMNS - 1) / CHUNK_COLUMNS;
        chunksZ = (rows + CHUNK_ROWS - 1) / CHUNK_ROWS;
        chunks = new Chunk[chunksX * chunksZ];
        for (int z = 0; z < chunksZ; z++) {
            for (int x = 0; x < chunksX; x++) chunks[z * chunksX + x] = new Chunk(x * CHUNK_COLUMNS, z * CHUNK_ROWS);
        }
        glow = new float[world.stringCount()];
    }

    void changed(int string) {
        int column = string % world.columns(), row = string / world.columns();
        chunks[row / CHUNK_ROWS * chunksX + column / CHUNK_COLUMNS].changed = true;
    }

    void flash(int string) {
        if (glow[string] <= 0) glowing++;
        glow[string] = 1;
        changed(string);
    }

    void update(float dt) {
        if (glowing == 0) return;
        for (int s = 0; s < glow.length; s++) {
            if (glow[s] <= 0) continue;
            glow[s] = Math.max(0, glow[s] - dt * 1.2f);
            if (glow[s] == 0) glowing--;
            changed(s);
        }
    }

    private void upload(Chunk chunk) {
        if (chunk.mesh == null) {
            int capacity = CHUNK_COLUMNS * CHUNK_ROWS * World.STRING_LENGTH;
            chunk.data = new float[capacity * 4];
            chunk.mesh = Meshes.panel();
            chunk.mesh.enableInstancedRendering(false, capacity, new VertexAttribute(Usage.Generic, 4, "i_panel"));
        }
        int n = 0;
        for (int r = chunk.firstRow; r < chunk.firstRow + CHUNK_ROWS; r++) {
            for (int c = chunk.firstColumn; c < Math.min(chunk.firstColumn + CHUNK_COLUMNS, world.columns()); c++) {
                int string = r * world.columns() + c;
                if (string >= world.stringCount()) continue;
                for (int k = 0; k < World.STRING_LENGTH; k++) {
                    int i = string * World.STRING_LENGTH + k;
                    chunk.data[n++] = world.x(i);
                    chunk.data[n++] = world.z(i);
                    float share = world.dirt(i) <= 0 ? 0 : Math.min(1, 0.15f + world.dirt(i) / world.type(i).hardness * 0.65f);
                    chunk.data[n++] = share;
                    chunk.data[n++] = world.type(i).ordinal() * 10 + glow[string];
                }
            }
        }
        chunk.instances = n / 4;
        chunk.mesh.setInstanceData(chunk.data, 0, n);
        chunk.changed = false;
    }

    void render(Camera camera, float range, boolean shadows, float time, Vector4 aim) {
        shader.bind();
        shader.setUniformMatrix("u_viewProj", camera.combined);
        shader.setUniformf("u_eye", camera.position);
        shader.setUniformf("u_range", range);
        shader.setUniformf("u_time", time);
        shader.setUniformf("u_aim", aim.x, aim.y, aim.z, aim.w);
        int uploads = 0;
        for (Chunk chunk : chunks) {
            float distance = chunk.center.dst(camera.position);
            if (distance - radius > range || !camera.frustum.sphereInFrustum(chunk.center, radius)) continue;
            // Höchstens ein paar neue Kacheln pro Bild, damit nichts ruckelt.
            if (chunk.changed && (chunk.mesh != null || uploads++ < 6)) upload(chunk);
            if (chunk.mesh == null || chunk.instances == 0) continue;
            if (shadows && distance - radius < 90) {
                Gdx.gl.glEnable(GL20.GL_BLEND);
                Gdx.gl.glDepthMask(false);
                shader.setUniformf("u_shadow", 1);
                chunk.mesh.render(shader, GL20.GL_TRIANGLES);
                Gdx.gl.glDepthMask(true);
                Gdx.gl.glDisable(GL20.GL_BLEND);
            }
            shader.setUniformf("u_shadow", 0);
            chunk.mesh.render(shader, GL20.GL_TRIANGLES);
        }
    }

    @Override
    public void dispose() {
        for (Chunk chunk : chunks) if (chunk.mesh != null) chunk.mesh.dispose();
        shader.dispose();
    }
}
