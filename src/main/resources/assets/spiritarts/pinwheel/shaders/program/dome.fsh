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
        // Inside a pachinko machine. v: 0 = top of the dome, 1 = bottom. phase loops every 4 seconds.
        float u = texCoord.x, v = texCoord.y, phase = vertexColor.g;
        // Cabinet: deep indigo overhead, a magenta glow at eye level, dark below.
        vec3 col = mix(vec3(0.05, 0.02, 0.13), vec3(0.30, 0.04, 0.26), smoothstep(0.05, 0.5, v));
        col = mix(col, vec3(0.03, 0.01, 0.05), smoothstep(0.52, 0.62, v));
        if (v > 0.14 && v < 0.47) {
            // Silver pins in a staggered lattice.
            vec2 g = vec2(u * 150.0, v * 60.0);
            g.x += mod(floor(g.y), 2.0) * 0.5;
            vec2 f = fract(g) - 0.5;
            float pin = 1.0 - smoothstep(0.10, 0.16, length(f));
            col = mix(col, vec3(0.75, 0.78, 0.85) + 0.25 * step(length(f - vec2(-0.04, -0.04)), 0.05), pin);
            // Steel balls dropping between the pins.
            float lane = floor(u * 50.0);
            float speed = 1.0 + floor(hash(vec2(lane, 3.0)) * 3.0);
            float y = fract(v * 5.0 + phase * speed + hash(vec2(lane, 7.0)));
            vec2 b = vec2((fract(u * 50.0) - 0.5) * 2.4, (y - 0.5) * 9.0);
            float ball = 1.0 - smoothstep(0.55, 0.7, length(b));
            float shine = 1.0 - smoothstep(0.0, 0.3, length(b - vec2(-0.2, -0.25)));
            col = mix(col, vec3(0.62, 0.65, 0.72) + 0.4 * shine, ball * step(0.55, hash(vec2(lane, 11.0))));
        }
        // Neon tubes, pulsing pink and cyan.
        float pulse = 0.6 + 0.4 * sin(6.2831 * (phase * 2.0 + u * 4.0));
        vec3 neon = mix(vec3(1.0, 0.25, 0.75), vec3(0.25, 0.95, 1.0), step(0.5, fract(u * 8.0 + phase)));
        float tube = (1.0 - smoothstep(0.0, 0.006, abs(v - 0.11))) + (1.0 - smoothstep(0.0, 0.006, abs(v - 0.495)));
        col += neon * tube * pulse * 1.4;
        col += neon * 0.25 * pulse * (exp(-abs(v - 0.495) * 60.0) + exp(-abs(v - 0.11) * 60.0));
        // Rows of chasing bulbs.
        float bandA = step(abs(v - 0.075), 0.008), bandB = step(abs(v - 0.525), 0.008);
        if (bandA + bandB > 0.0) {
            float bulb = step(0.5, fract(u * 72.0 - phase * 8.0));
            col = mix(col, mix(vec3(0.5, 0.35, 0.05), vec3(1.0, 0.86, 0.35), bulb), 0.9);
        }
        // Arcade carpet underfoot.
        if (v > 0.6) {
            vec2 c = floor(vec2(u * 48.0, v * 30.0));
            float check = mod(c.x + c.y, 2.0);
            col = mix(vec3(0.16, 0.02, 0.07), vec3(0.07, 0.01, 0.04), check);
            vec2 d = fract(vec2(u * 48.0, v * 30.0)) - 0.5;
            col += vec3(0.8, 0.6, 0.15) * (1.0 - smoothstep(0.05, 0.1, length(d))) * 0.6;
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
