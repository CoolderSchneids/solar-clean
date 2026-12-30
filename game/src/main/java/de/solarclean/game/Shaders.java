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
            const vec3 SUN = normalize(vec3(0.35, 0.55, -0.62));
            const vec3 SUNLIGHT = vec3(1.08, 0.98, 0.84);
            const vec3 HAZE = vec3(0.74, 0.83, 0.93);
            // Licht für die Panelflächen: steiler von vorn, sonst lägen sie im Gegenlicht.
            const vec3 FILL = normalize(vec3(0.35, 0.8, 0.45));
            vec3 sky(vec3 d) {
                float h = clamp(d.y, 0.0, 1.0);
                vec3 c = mix(HAZE, vec3(0.36, 0.62, 0.94), smoothstep(0.0, 0.18, h));
                c = mix(c, vec3(0.13, 0.33, 0.72), smoothstep(0.15, 0.9, h));
                float s = max(dot(d, SUN), 0.0);
                return c + vec3(1.0, 0.82, 0.52) * (pow(s, 6.0) * 0.22 + pow(s, 80.0) * 0.45)
                        + vec3(1.0, 0.95, 0.82) * smoothstep(0.9993, 0.9996, s);
            }
            vec3 ambient(vec3 n) {
                return mix(vec3(0.34, 0.30, 0.22), vec3(0.46, 0.55, 0.74), n.y * 0.5 + 0.5);
            }
            vec3 fog(vec3 color, vec3 world, float range) {
                float d = length(world - u_eye) / range;
                return mix(color, HAZE, smoothstep(0.45, 1.0, d));
            }
            """;

    private static final String SKY_VERTEX = """
            attribute vec3 a_position;
            uniform mat4 u_inverse;
            uniform vec3 u_eye;
            varying vec3 v_ray;
            void main() {
                vec4 far = u_inverse * vec4(a_position.xy, 1.0, 1.0);
                v_ray = far.xyz / far.w - u_eye;
                gl_Position = vec4(a_position.xy, 0.0, 1.0);
            }
            """;

    /** Himmel mit ziehenden Wolken, Bergketten und Windrädern am Horizont. */
    private static final String SKY_FRAGMENT = """
            varying vec3 v_ray;
            uniform float u_time;
            float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
            float noise(vec2 p) {
                vec2 i = floor(p), f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
            }
            float fbm(vec2 p) {
                float v = 0.0, a = 0.5;
                for (int k = 0; k < 5; k++) { v += a * noise(p); p = p * 2.03 + 11.3; a *= 0.5; }
                return v;
            }
            float segment(vec2 p, vec2 a, vec2 b) {
                vec2 pa = p - a, ba = b - a;
                return length(pa - ba * clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0));
            }
            float ridge(float angle, float scale, float seed) {
                // Auf dem Kreis abgetastet, damit es keine Naht gibt.
                vec2 p = vec2(cos(angle), sin(angle)) * scale + seed;
                return fbm(p);
            }
            void main() {
                vec3 d = normalize(v_ray);
                vec3 color = sky(d);
                if (d.y > 0.0) {
                    vec2 uv = d.xz / (d.y + 0.12) * 1.4 + vec2(u_time * 0.012, u_time * 0.005);
                    float n = fbm(uv);
                    float cloud = smoothstep(0.48, 0.74, n);
                    float lit = clamp((n - fbm(uv + SUN.xz * 0.18)) * 3.0 + 0.6, 0.0, 1.0);
                    vec3 white = mix(vec3(0.70, 0.76, 0.88), vec3(1.05, 1.02, 0.97), lit);
                    color = mix(color, white, cloud * smoothstep(0.0, 0.16, d.y) * 0.95);
                }
                float angle = atan(d.z, d.x);
                float farH = 0.012 + ridge(angle, 3.0, 4.0) * 0.085;
                if (d.y < farH) color = mix(HAZE, vec3(0.42, 0.55, 0.74), smoothstep(-0.01, 0.03, d.y));
                // Windräder vor der hinteren Bergkette
                float sector = floor(angle * 3.0);
                if (hash(vec2(sector, 7.0)) > 0.35) {
                    float centre = (sector + 0.5) / 3.0;
                    float size = 0.030 + 0.022 * hash(vec2(sector, 3.0));
                    vec2 p = vec2(atan(sin(angle - centre), cos(angle - centre)), d.y);
                    vec2 hub = vec2(0.0, 0.025 + size * 1.5);
                    float dist = segment(p, vec2(0.0, 0.0), hub) - 0.0012;
                    for (int k = 0; k < 3; k++) {
                        float a = u_time * 0.7 + sector * 1.7 + float(k) * 2.0944;
                        dist = min(dist, segment(p, hub, hub + vec2(cos(a), sin(a)) * size)
                                - 0.0016 * (1.0 - length(p - hub) / size * 0.8));
                    }
                    color = mix(color, vec3(0.93, 0.95, 0.98), 1.0 - smoothstep(0.0, fwidth(d.y) * 1.2, dist));
                }
                float nearH = -0.004 + ridge(angle, 6.0, 9.0) * 0.045;
                if (d.y < nearH) {
                    float trees = noise(vec2(angle * 160.0, d.y * 400.0));
                    vec3 hill = vec3(0.30, 0.45, 0.36) * (0.85 + 0.3 * trees);
                    color = mix(HAZE, hill, smoothstep(-0.012, 0.012, d.y) * 0.8);
                }
                if (d.y < -0.012) color = HAZE;
                gl_FragColor = vec4(color, 1.0);
            }
            """;

    /** Zielkreis, senkrecht auf alles darunter projiziert: genau das, was der Strahl trifft. */
    private static final String AIM = """
            uniform vec4 u_aim; // x, z, Radius, Zustand (0 aus, 1 in Reichweite, 2 am Anschlag)
            vec3 aim(vec3 color, vec3 world) {
                if (u_aim.w < 0.5) return color;
                float d = distance(world.xz, u_aim.xy);
                float soft = max(fwidth(d), 0.012);
                vec3 tone = u_aim.w < 1.5 ? vec3(0.55, 0.95, 1.0) : vec3(1.0, 0.72, 0.25);
                float inside = 1.0 - smoothstep(u_aim.z - soft, u_aim.z + soft, d);
                color = mix(color, tone, inside * 0.14);
                float ring = 1.0 - smoothstep(0.035, 0.035 + soft, abs(d - u_aim.z));
                return mix(color, tone, ring * 0.95);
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
                    vec3 sun = normalize(vec3(0.35, 0.8, 0.45));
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
                float diff = max(dot(n, FILL), 0.0);
                // Rasterlinien weich zeichnen und in der Ferne zum Mittelwert ausblenden (kein Flimmern).
                vec2 grid = v_uv * vec2(6.0, 10.0);
                vec2 fw = max(fwidth(grid), vec2(0.001));
                vec3 color;
                if (dot(n, view) < 0.0) {
                    color = vec3(0.30, 0.32, 0.37) * (0.85 + 0.15 * step(0.04, abs(v_uv.x - 0.5))); // Rückseite
                } else if (v_uv.x < 0.0) {
                    color = vec3(0.66, 0.68, 0.72) * (ambient(n) + SUNLIGHT * diff * 0.6); // Gestell und Rahmen
                } else {
                    vec2 cell = abs(fract(grid - 0.025 + 0.5) - 0.5);
                    vec2 edge = 1.0 - smoothstep(vec2(0.025), vec2(0.025) + fw, cell);
                    float line = mix(max(edge.x, edge.y), 0.1, smoothstep(0.2, 0.7, max(fw.x, fw.y)));
                    vec3 glass = mix(vec3(0.02, 0.07, 0.22), vec3(0.55, 0.62, 0.72), line);
                    vec3 r = reflect(-view, n);
                    float fresnel = 0.16 + 0.6 * pow(1.0 - max(dot(n, view), 0.0), 3.0);
                    // Weiche Wolkenschlieren und ein leichter Blauverlauf im Glas.
                    float streak = noise(r.xz / (abs(r.y) + 0.25) * 3.0 + v_world.xz * 0.05);
                    glass += (1.0 - line) * (vec3(0.02, 0.05, 0.09) * v_uv.y + 0.10 * smoothstep(0.5, 0.85, streak));
                    vec3 clean = glass * (0.55 + 0.65 * diff) + sky(r) * fresnel
                            + SUNLIGHT * pow(max(dot(r, SUN), 0.0), 60.0) * 0.9;
                    vec3 dirtColor = v_type < 0.5 ? vec3(0.82, 0.66, 0.42)    // Staub
                            : v_type < 1.5 ? vec3(0.95, 0.80, 0.10)           // Pollen
                            : v_type < 2.5 ? vec3(0.42, 0.25, 0.12)           // Schlamm
                            : vec3(0.82, 0.80, 0.74);                         // Kalk
                    float blot = noise(v_uv * vec2(5.0, 8.0) + v_world.xz * 3.1) * 0.7
                            + noise(v_uv * vec2(17.0, 27.0) + v_world.xz) * 0.3;
                    // Je weniger Dreck, desto kleiner die Flecken.
                    float cover = v_dirt <= 0.0 ? 0.0 : smoothstep(1.0 - v_dirt * 1.25 - 0.06, 1.0 - v_dirt * 1.25 + 0.14, blot);
                    float grain = noise(v_uv * vec2(70.0, 110.0) + v_world.xz * 7.0);
                    dirtColor *= 0.8 + 0.28 * blot + 0.18 * grain;
                    color = mix(clean, dirtColor * (ambient(n) * 0.8 + SUNLIGHT * diff * 0.55), cover * 0.95);
                    float sweep = fract((v_world.x + v_world.z) * 0.03 - u_time * 0.25);
                    if (v_dirt <= 0.0) color += vec3(0.5, 0.65, 0.8) * smoothstep(0.985, 1.0, sweep);
                }
                color += vec3(1.0, 0.85, 0.3) * v_glow * 0.4;
                gl_FragColor = vec4(aim(fog(color, v_world, u_range), v_world), 1.0);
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
                vec3 n = normalize(v_normal);
                if (u_ground > 0.5) {
                    float big = noise(v_world.xz * 0.05), mid = noise(v_world.xz * 0.45), fine = noise(v_world.xz * 4.0);
                    color = mix(vec3(0.24, 0.43, 0.10), vec3(0.47, 0.60, 0.17), big);
                    color *= 0.86 + 0.18 * mid + 0.14 * fine;
                    float off = abs(mod(v_world.z - u_rowZ, 4.0) - 2.0) + (noise(v_world.xz * 1.7) - 0.5) * 0.35;
                    float path = 1.0 - smoothstep(0.38, 0.62, off);
                    vec3 earth = vec3(0.66, 0.54, 0.36) * (0.82 + 0.24 * fine + 0.12 * mid);
                    color = mix(color, earth, path * 0.8);
                }
                float diff = max(dot(n, SUN), 0.0);
                vec3 lit = color * (ambient(n) + SUNLIGHT * diff * 0.62);
                if (u_ground < 0.5) {
                    // Zartes Gegenlicht am Rand, damit sich Figuren vom Hintergrund abheben.
                    float rim = pow(1.0 - max(dot(n, normalize(u_eye - v_world)), 0.0), 3.0);
                    lit += vec3(0.20, 0.24, 0.30) * rim * step(0.99, v_color.a);
                }
                vec3 result = fog(lit, v_world, u_range);
                if (u_ground > 0.5) result = aim(result, v_world);
                gl_FragColor = vec4(result, v_color.a);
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
            void main() { gl_FragColor = vec4(0.76, 0.91, 1.0, 0.8); }
            """;

    static ShaderProgram sky() { return compile(SKY_VERTEX, LIGHT + SKY_FRAGMENT); }
    static ShaderProgram panel() { return compile(PANEL_VERTEX, LIGHT + AIM + PANEL_FRAGMENT); }
    static ShaderProgram solid() { return compile(SOLID_VERTEX, LIGHT + AIM + SOLID_FRAGMENT); }
    static ShaderProgram drop() { return compile(DROP_VERTEX, DROP_FRAGMENT); }

    private static ShaderProgram compile(String vertex, String fragment) {
        ShaderProgram program = new ShaderProgram(vertex, fragment);
        if (!program.isCompiled()) throw new IllegalStateException("Shader: " + program.getLog());
        return program;
    }
}
