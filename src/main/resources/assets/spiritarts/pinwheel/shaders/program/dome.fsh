// Spirit Arts dome. vertexColor.r: 1 = seen from inside, 0 = from outside. vertexColor.g: twinkle phase (0..1).
uniform vec4 ColorModulator;

in vec2 texCoord;
in vec4 vertexColor;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

void main() {
    bool arcade = vertexColor.b > 0.75; // Idle Death Gamble
    bool hands = vertexColor.b > 0.25 && !arcade; // Self-Embodiment of Perfection
    if (hands) {
        if (vertexColor.r < 0.5) {
            // From outside: a dark grey ball.
            float sheenH = 0.10 + 0.05 * pow(1.0 - texCoord.y, 3.0);
            fragColor = vec4(vec3(sheenH, sheenH * 0.95, sheenH * 1.05), 1.0) * ColorModulator;
            return;
        }
        // From inside: dim purple-black with a faint grain; the reaching hands are real models (ClientHands).
        vec3 bg = vec3(0.05, 0.035, 0.06) + 0.03 * hash(floor(texCoord * vec2(320.0, 160.0)));
        fragColor = vec4(bg, 1.0) * ColorModulator;
        return;
    }
    if (arcade && vertexColor.r > 0.5) {
        // Idle Death Gamble from inside: a soft, even white glow.
        fragColor = vec4(vec3(0.97), 1.0) * ColorModulator;
        return;
    }
    if (vertexColor.r < 0.5) {
        if (arcade) {
            // From outside: a glowing white ball, a touch brighter toward the top.
            float sheenA = 0.86 + 0.12 * pow(1.0 - texCoord.y, 2.0);
            fragColor = vec4(vec3(sheenA), 1.0) * ColorModulator;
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
