// Hollow Purple, drawn additively on camera-facing squares. texCoord: -1..1 across the square.
// vertexColor.b: layer (0 halo, 0.5 swirl, 1 core). vertexColor.r: swirl seed.
uniform vec4 ColorModulator;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x);
    float b = mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x);
    return mix(a, b, f.y);
}

void main() {
    vec2 uv = texCoord;
    float d = length(uv);
    vec3 purple = vec3(0.55, 0.10, 1.0);
    vec3 pink = vec3(1.0, 0.35, 0.95);
    vec3 blue = vec3(0.25, 0.35, 1.0);
    vec3 col = vec3(0.0);
    if (vertexColor.b < 0.25) {
        // Halo: a soft purple glow and a bright ring where the sphere's edge sits.
        float glow = exp(-d * d * 5.0) * 0.9;
        float ring = exp(-pow((d - 0.42) * 14.0, 2.0)) * 0.7;
        col = purple * glow + pink * ring;
    } else if (vertexColor.b < 0.75) {
        // Swirl: churning streaks of purple, pink and blue.
        if (d > 1.0) discard;
        float a = atan(uv.y, uv.x);
        float seed = vertexColor.r * 10.0;
        float s = noise(vec2(a * 3.0 + d * 6.0 + seed, d * 8.0 - seed));
        float streak = pow(0.5 + 0.5 * sin(a * 4.0 + d * 12.0 + seed + s * 4.0), 3.0);
        float body = 1.0 - smoothstep(0.6, 1.0, d);
        col = mix(purple, mix(pink, blue, s), streak) * body * (0.35 + 0.9 * streak);
    } else {
        // Core: white-hot centre, a crackling bright rim.
        if (d > 1.0) discard;
        float core = exp(-d * d * 9.0) * 1.6;
        float crackle = noise(uv * 9.0) * 0.6 + 0.4;
        float rim = smoothstep(0.80, 0.97, d) * (1.0 - smoothstep(0.97, 1.0, d)) * crackle;
        col = vec3(1.0, 0.92, 1.0) * core + pink * rim * 1.4 + purple * 0.25 * (1.0 - d);
    }
    fragColor = vec4(col, 1.0) * ColorModulator;
}
