// Spirit Arts dome. vertexColor.r: 1 = seen from inside, 0 = from outside. vertexColor.g: twinkle phase (0..1).
uniform vec4 ColorModulator;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

void main() {
    bool arcade = vertexColor.b > 0.5; // Idle Death Gamble
    if (arcade && vertexColor.r > 0.5) {
        // Inside a pachinko machine: dark violet cabinet, neon grid, rows of chasing bulbs.
        vec2 g = texCoord * vec2(96.0, 48.0);
        vec2 f = abs(fract(g) - 0.5);
        float grid = step(0.46, max(f.x, f.y));
        vec3 neon = mix(vec3(1.0, 0.2, 0.7), vec3(0.2, 0.9, 1.0), step(0.5, fract(texCoord.y * 6.0)));
        vec3 col = vec3(0.05, 0.01, 0.09) + grid * neon * 0.55;
        float band = fract(texCoord.y * 12.0);
        if (band < 0.08) {
            float bulb = step(0.5, fract(texCoord.x * 64.0 - vertexColor.g * 8.0));
            col = mix(col, vec3(1.0, 0.85, 0.3), bulb);
        }
        fragColor = vec4(col, 1.0) * ColorModulator;
        return;
    }
    if (vertexColor.r < 0.5) {
        if (arcade) {
            float sheenA = 0.03 + 0.08 * pow(1.0 - texCoord.y, 4.0);
            fragColor = vec4(vec3(0.02, 0.01, 0.02) + sheenA * vec3(1.0, 0.75, 0.2), 1.0) * ColorModulator;
            return;
        }
        // Outside: a near-black ball with a faint violet sheen toward the top.
        float sheen = 0.03 + 0.06 * pow(1.0 - texCoord.y, 4.0);
        fragColor = vec4(vec3(0.015, 0.012, 0.03) + sheen * vec3(0.45, 0.3, 0.85), 1.0) * ColorModulator;
        return;
    }
    // Inside: endless black space full of stars, in pixel-sized cells to match the game.
    vec2 grid = texCoord * vec2(160.0, 80.0);
    vec2 cell = floor(grid);
    vec2 f = fract(grid) - 0.5;
    float h = hash(cell);
    float star = 0.0;
    if (h > 0.94) {
        vec2 off = vec2(hash(cell + 1.7), hash(cell + 9.3)) - 0.5;
        star = step(max(abs(f.x - off.x * 0.5), abs(f.y - off.y * 0.5)), 0.12 + 0.1 * hash(cell + 4.1));
    }
    float twinkle = 0.55 + 0.45 * sin(6.2831 * (vertexColor.g + h * 7.0));
    vec3 tint = mix(vec3(0.7, 0.8, 1.0), vec3(1.0, 0.85, 0.95), hash(cell + 2.2));
    vec3 col = vec3(0.008, 0.006, 0.018) + star * twinkle * tint;
    fragColor = vec4(col, 1.0) * ColorModulator;
}
