#version 150

// Логотип: пульсуюче сяйво і збій, коли смуги зсуваються, а канали кольору розходяться.

uniform sampler2D Sampler0;
uniform float Time;
uniform float Glitch;

in vec2 texCoord0;
out vec4 fragColor;

float hash(float n) {
    return fract(sin(n * 91.3458) * 47453.5453);
}

void main() {
    float tick = floor(Time * 18.0);
    float slice = floor(texCoord0.y * 14.0);
    float jump = step(0.55, hash(slice + tick * 3.1)) * (hash(slice * 7.7 + tick) - 0.5);
    vec2 uv = texCoord0 + vec2(jump * 0.09 * Glitch, 0.0);
    float split = (0.0012 + 0.014 * Glitch) * (0.7 + 0.3 * sin(Time * 2.0));

    vec4 r = texture(Sampler0, uv + vec2(split, 0.0));
    vec4 g = texture(Sampler0, uv);
    vec4 b = texture(Sampler0, uv - vec2(split, 0.0));
    vec3 color = vec3(r.r * r.a, g.g * g.a, b.b * b.a);
    float alpha = max(g.a, max(r.a, b.a) * 0.7);

    float glow = 0.0;
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 0.5236;
        vec2 dir = vec2(cos(a) / 6.0, sin(a));
        glow += texture(Sampler0, uv + dir * 0.07).a + texture(Sampler0, uv + dir * 0.14).a * 0.6;
    }
    glow = glow / 19.2 * (0.32 + 0.14 * sin(Time * 1.7)) * (1.0 - alpha);
    color += vec3(0.95, 0.66, 0.30) * glow;
    color *= 1.0 - 0.35 * Glitch * step(0.8, hash(tick));

    float a = clamp(alpha + glow, 0.0, 1.0);
    if (a < 0.004) discard;
    fragColor = vec4(color / a, a);
}
