#version 150

// Ефекти екрана. Усе тут є звуком: кола від удару гнуть картинку, розладнаний дзвін двоїться міддю й патиною,
// ривок тягне краї за собою, а коли мало здоров'я, краї затягує береста.

uniform sampler2D Sampler0;
uniform float Time;
uniform float Aspect;
// Кола: радіус, сила, товщина. Радіус міряється у висотах екрана.
uniform vec4 Ring0;
uniform vec4 Ring1;
uniform vec4 Ring2;
uniform vec3 Tint0;
uniform vec3 Tint1;
uniform vec3 Tint2;
uniform float Detune;
uniform float Rush;
uniform float Frailty;
uniform float Hush;
uniform float Samples;

in vec2 texCoord0;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(41.3, 289.1))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

// Три тонкі гребені хвилі: головний і два слабші за ним.
float crest(float d, vec4 ring) {
    float x = (d - ring.x) / max(ring.z, 0.001);
    return ring.y * (exp(-x * x * 9.0) + 0.5 * exp(-(x + 0.9) * (x + 0.9) * 14.0) + 0.25 * exp(-(x + 1.7) * (x + 1.7) * 18.0));
}

vec3 picture(vec2 uv) {
    return texture(Sampler0, clamp(uv, vec2(0.001), vec2(0.999))).rgb;
}

vec3 blurred(vec2 uv, vec2 pull) {
    if (Rush < 0.01) return picture(uv);
    vec3 sum = vec3(0.0);
    int count = int(max(Samples, 2.0));
    for (int i = 0; i < count; i++) {
        sum += picture(uv - pull * float(i) / float(count));
    }
    return sum / float(count);
}

void main() {
    vec2 uv = vec2(texCoord0.x, 1.0 - texCoord0.y);
    vec2 p = (uv - 0.5) * vec2(Aspect, 1.0);
    float d = length(p);
    vec2 dir = d > 0.0001 ? p / d : vec2(0.0);

    float c0 = crest(d, Ring0);
    float c1 = crest(d, Ring1);
    float c2 = crest(d, Ring2);
    uv -= dir / vec2(Aspect, 1.0) * (c0 + c1 + c2) * 0.022;

    vec2 pull = (uv - 0.5) * 0.11 * Rush * smoothstep(0.12, 0.7, d);
    vec3 color;
    if (Detune > 0.01) {
        // Рядки дрижать, мов стінка тріснутого дзвона: мідний голос іде в один бік, патиновий у другий.
        float shake = Detune * 0.011 * (0.6 + 0.4 * sin(uv.y * 34.0 + Time * 26.0));
        vec3 copper = blurred(uv + vec2(shake, 0.0), pull) * vec3(1.16, 1.0, 0.84);
        vec3 patina = blurred(uv - vec2(shake, 0.0), pull) * vec3(0.84, 1.0, 1.16);
        color = 0.5 * (copper + patina);
    } else {
        color = blurred(uv, pull);
    }
    color += (Tint0 * c0 + Tint1 * c1 + Tint2 * c2) * 0.17;

    float grey = dot(color, vec3(0.30, 0.59, 0.11));
    color = mix(color, vec3(grey) * vec3(0.98, 1.0, 1.02), clamp(0.55 * Frailty + 0.4 * Hush, 0.0, 0.8));

    if (Frailty > 0.01) {
        // Береста: довгі волокна вздовж екрана й темні риски, як на корі.
        vec2 q = texCoord0 - 0.5;
        float edge = max(abs(q.x) * 1.02, abs(q.y)) * 2.0;
        float fibre = noise(vec2(texCoord0.x * 7.0, texCoord0.y * 64.0)) * 0.6 + noise(vec2(texCoord0.x * 23.0, texCoord0.y * 170.0)) * 0.4;
        float beat = 0.5 + 0.5 * sin(Time * 3.6);
        float reach = 0.98 - Frailty * (0.32 + 0.05 * beat) + 0.22 * (fibre - 0.5);
        float bark = smoothstep(reach, reach + 0.22, edge);
        float mark = step(0.80, noise(vec2(texCoord0.x * 9.0, floor(texCoord0.y * 46.0) * 3.7))) * step(0.5, fract(texCoord0.y * 46.0));
        vec3 skin = mix(vec3(0.80, 0.75, 0.66), vec3(0.62, 0.56, 0.48), fibre);
        skin = mix(skin, vec3(0.13, 0.11, 0.10), mark * 0.85) * (0.6 + 0.4 * grey);
        // Перед берестою лягає тінь, наче кора загортається.
        float shadow = smoothstep(reach - 0.30, reach + 0.05, edge);
        color = mix(color * (1.0 - 0.55 * shadow), skin, bark * 0.9);
    }
    fragColor = vec4(color, 1.0);
}
