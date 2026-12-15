// The jackpot's gold screen: a warm grade, richer colour, and a glowing gold edge.
uniform sampler2D DiffuseSampler0;
uniform sampler2D DiffuseDepthSampler;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec4 main = texture(DiffuseSampler0, texCoord);
    vec3 c = main.rgb;
    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(luma), c, 1.25);                         // a little more saturated
    c *= vec3(1.08, 1.0, 0.86);                           // warm
    c += vec3(0.10, 0.07, 0.0) * smoothstep(0.6, 1.0, luma); // gold highlights
    vec2 d = texCoord - 0.5;
    float edge = smoothstep(0.35, 0.75, length(d * vec2(1.2, 1.0)));
    c = mix(c, vec3(1.0, 0.78, 0.25), edge * 0.35);
    fragColor = vec4(clamp(c, 0.0, 1.0), main.a);
    gl_FragDepth = texture(DiffuseDepthSampler, texCoord).r;
}
