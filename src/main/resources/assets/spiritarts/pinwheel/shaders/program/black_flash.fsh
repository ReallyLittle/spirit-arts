// Black Flash impact frames: space pinches toward the hit, colour splits, and the world
// flips to black and red for a few frames, like the show's inverted impact shots.
uniform sampler2D DiffuseSampler0;
uniform sampler2D DiffuseDepthSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec2 d = texCoord - 0.5;
    float r = length(d * vec2(1.6, 1.0));
    float pinch = 0.16 * exp(-r * 5.0);                // pull space toward the crosshair
    vec2 uv = 0.5 + d * (1.0 - pinch);
    vec2 split = d * 0.012;                             // chromatic split, strongest at the edges
    float cr = texture(DiffuseSampler0, uv + split).r;
    float cg = texture(DiffuseSampler0, uv).g;
    float cb = texture(DiffuseSampler0, uv - split).b;
    float luma = dot(vec3(cr, cg, cb), vec3(0.299, 0.587, 0.114));
    float inv = 1.0 - luma;                              // inverted: light becomes dark
    vec3 c = mix(vec3(0.0), vec3(0.95, 0.10, 0.14), smoothstep(0.25, 0.85, inv));
    c += vec3(1.0, 0.85, 0.85) * smoothstep(0.92, 1.0, inv) * 0.6; // hot cores
    float edge = smoothstep(0.35, 0.8, r);
    c = mix(c, vec3(0.0), edge * 0.7);
    fragColor = vec4(c, 1.0);
    gl_FragDepth = texture(DiffuseDepthSampler, texCoord).r;
}
