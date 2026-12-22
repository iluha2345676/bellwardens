#version 150

// Перехід між екранами: коло темряви з дрижачим краєм, мов звук від удару.

uniform float Radius;
uniform float Aspect;
uniform float Inverted;

in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec2 p = (texCoord0 - 0.5) * vec2(Aspect, 1.0);
    float angle = atan(p.y, p.x);
    float wobble = min(1.0, Radius * 1.6);
    float edge = Radius + wobble * (0.006 * sin(angle * 18.0 + Radius * 40.0) + 0.004 * sin(angle * 31.0 - Radius * 25.0));
    float d = length(p) - edge;
    float dark = Inverted > 0.5 ? step(0.0, d) : step(d, 0.0);
    float ring = smoothstep(0.022, 0.0, abs(d)) + 0.4 * smoothstep(0.010, 0.0, abs(d + (Inverted > 0.5 ? 0.05 : -0.05)));
    vec3 color = mix(vec3(0.010, 0.020, 0.024), vec3(1.0, 0.70, 0.30), clamp(ring, 0.0, 1.0));
    float a = clamp(max(dark, ring * 0.9), 0.0, 1.0);
    if (Radius <= 0.0) a = Inverted > 0.5 ? 1.0 : 0.0;
    if (a < 0.004) discard;
    fragColor = vec4(color, a);
}
