package de.solarclean.game;

import com.badlogic.gdx.graphics.glutils.ShaderProgram;

/** Alle GLSL-Programme. */
final class Shaders {
    static void setupVersion() {
        ShaderProgram.pedantic = false;
        ShaderProgram.prependVertexCode = "#version 330\n#define attribute in\n#define varying out\n";
        ShaderProgram.prependFragmentCode = "#version 330\n#define varying in\n#define texture2D texture\n"
                + "#define gl_FragColor fragColor\nout vec4 fragColor;\n";
    }

    private static final String LIGHT = """
            uniform vec3 u_eye;
            const vec3 SUN = normalize(vec3(0.35, 0.8, 0.5));
            const vec3 SKY = vec3(0.62, 0.76, 0.92);
            vec3 sky(vec3 d) {
                float h = clamp(d.y, 0.0, 1.0);
                vec3 c = mix(SKY, vec3(0.22, 0.45, 0.82), pow(h, 0.6));
                return c + vec3(1.0, 0.9, 0.65) * pow(max(dot(d, SUN), 0.0), 120.0);
            }
            vec3 fog(vec3 color, vec3 world, float range) {
                float d = length(world - u_eye) / range;
                return mix(color, SKY, smoothstep(0.55, 1.0, d));
            }
            """;

    private static final String PANEL_VERTEX = """
            attribute vec3 a_position;
            attribute vec3 a_normal;
            attribute vec2 a_texCoord0;
            attribute vec4 i_panel; // x, z, Dreckanteil, Dreckart + Leuchten
            uniform mat4 u_viewProj;
            uniform float u_shadow;
            varying vec3 v_world;
            varying vec3 v_normal;
            varying vec2 v_uv;
            varying float v_dirt;
            varying float v_type;
            varying float v_glow;
            void main() {
                vec3 p = a_position + vec3(i_panel.x, 0.0, i_panel.y);
                if (u_shadow > 0.5) {
                    vec3 sun = normalize(vec3(0.35, 0.8, 0.5));
                    p -= sun * ((p.y - 0.02) / sun.y);
                }
                v_world = p;
                v_normal = a_normal;
                v_uv = a_texCoord0;
                v_dirt = i_panel.z;
                v_type = floor(i_panel.w / 10.0);
                v_glow = mod(i_panel.w, 10.0);
                gl_Position = u_viewProj * vec4(p, 1.0);
            }
            """;

    private static final String PANEL_FRAGMENT = """
            varying vec3 v_world;
            varying vec3 v_normal;
            varying vec2 v_uv;
            varying float v_dirt;
            varying float v_type;
            varying float v_glow;
            uniform float u_shadow;
            uniform float u_range;
            uniform float u_time;
            float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
            float noise(vec2 p) {
                vec2 i = floor(p), f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
            }
            void main() {
                if (u_shadow > 0.5) { gl_FragColor = vec4(0.0, 0.02, 0.05, 0.32); return; }
                vec3 n = normalize(v_normal);
                vec3 view = normalize(u_eye - v_world);
                float diff = max(dot(n, SUN), 0.0);
                // Rasterlinien weich zeichnen und in der Ferne zum Mittelwert ausblenden (kein Flimmern).
                vec2 grid = v_uv * vec2(6.0, 10.0);
                vec2 fw = max(fwidth(grid), vec2(0.001));
                vec3 color;
                if (v_uv.x < 0.0) {
                    color = vec3(0.55, 0.57, 0.6) * (0.45 + 0.6 * diff); // Gestell und Rahmen
                } else {
                    vec2 cell = abs(fract(grid - 0.025 + 0.5) - 0.5);
                    vec2 edge = 1.0 - smoothstep(vec2(0.025), vec2(0.025) + fw, cell);
                    float line = mix(max(edge.x, edge.y), 0.1, smoothstep(0.2, 0.7, max(fw.x, fw.y)));
                    vec3 glass = mix(vec3(0.02, 0.07, 0.22), vec3(0.55, 0.62, 0.72), line);
                    vec3 r = reflect(-view, n);
                    float fresnel = 0.12 + 0.6 * pow(1.0 - max(dot(n, view), 0.0), 3.0);
                    vec3 clean = glass * (0.5 + 0.7 * diff) + sky(r) * fresnel
                            + vec3(1.0, 0.95, 0.8) * pow(max(dot(r, SUN), 0.0), 40.0) * 0.8;
                    vec3 dirtColor = v_type < 0.5 ? vec3(0.62, 0.52, 0.36)    // Staub
                            : v_type < 1.5 ? vec3(0.78, 0.68, 0.12)           // Pollen
                            : v_type < 2.5 ? vec3(0.30, 0.19, 0.10)           // Schlamm
                            : vec3(0.82, 0.80, 0.74);                         // Kalk
                    float blot = noise(v_uv * vec2(5.0, 8.0) + v_world.xz * 3.1) * 0.7
                            + noise(v_uv * vec2(17.0, 27.0) + v_world.xz) * 0.3;
                    // Je weniger Dreck, desto kleiner die Flecken.
                    float cover = v_dirt <= 0.0 ? 0.0 : smoothstep(1.0 - v_dirt * 1.25 - 0.06, 1.0 - v_dirt * 1.25 + 0.14, blot);
                    color = mix(clean, dirtColor * (0.45 + 0.65 * diff), cover * 0.96);
                    float sweep = fract((v_world.x + v_world.z) * 0.03 - u_time * 0.25);
                    if (v_dirt <= 0.0) color += vec3(0.5, 0.65, 0.8) * smoothstep(0.985, 1.0, sweep);
                }
                color += vec3(1.0, 0.85, 0.3) * v_glow;
                gl_FragColor = vec4(fog(color, v_world, u_range), 1.0);
            }
            """;

    private static final String SOLID_VERTEX = """
            attribute vec3 a_position;
            attribute vec3 a_normal;
            attribute vec4 a_color;
            uniform mat4 u_viewProj;
            uniform mat4 u_model;
            varying vec3 v_world;
            varying vec3 v_normal;
            varying vec4 v_color;
            void main() {
                vec4 p = u_model * vec4(a_position, 1.0);
                v_world = p.xyz;
                v_normal = mat3(u_model) * a_normal;
                v_color = a_color;
                gl_Position = u_viewProj * p;
            }
            """;

    private static final String SOLID_FRAGMENT = """
            varying vec3 v_world;
            varying vec3 v_normal;
            varying vec4 v_color;
            uniform float u_range;
            uniform float u_ground;
            uniform float u_rowZ; // z der ersten Panelreihe
            float hash(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }
            float noise(vec2 p) {
                vec2 i = floor(p), f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
            }
            void main() {
                vec3 color = v_color.rgb;
                if (u_ground > 0.5) {
                    float big = noise(v_world.xz * 0.06), fine = noise(v_world.xz * 2.3);
                    color = mix(vec3(0.21, 0.34, 0.11), vec3(0.38, 0.45, 0.17), big) * (0.82 + 0.32 * fine);
                    float path = step(abs(mod(v_world.z - u_rowZ, 4.0) - 2.0), 0.55);
                    color = mix(color, vec3(0.50, 0.43, 0.31) * (0.85 + 0.25 * fine), path * 0.55);
                }
                float diff = max(dot(normalize(v_normal), SUN), 0.0);
                gl_FragColor = vec4(fog(color * (0.5 + 0.65 * diff), v_world, u_range), v_color.a);
            }
            """;

    private static final String DROP_VERTEX = """
            attribute vec3 a_position;
            attribute vec4 i_drop; // Position, Größe
            uniform mat4 u_viewProj;
            void main() {
                gl_Position = u_viewProj * vec4(a_position * i_drop.w + i_drop.xyz, 1.0);
            }
            """;

    private static final String DROP_FRAGMENT = """
            void main() { gl_FragColor = vec4(0.72, 0.87, 1.0, 0.75); }
            """;

    static ShaderProgram panel() { return compile(PANEL_VERTEX, LIGHT + PANEL_FRAGMENT); }
    static ShaderProgram solid() { return compile(SOLID_VERTEX, LIGHT + SOLID_FRAGMENT); }
    static ShaderProgram drop() { return compile(DROP_VERTEX, DROP_FRAGMENT); }

    private static ShaderProgram compile(String vertex, String fragment) {
        ShaderProgram program = new ShaderProgram(vertex, fragment);
        if (!program.isCompiled()) throw new IllegalStateException("Shader: " + program.getLog());
        return program;
    }
}
