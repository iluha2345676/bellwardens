#version 150

// Нічне затоплене село: сяйво, чотири шари паралаксу, вода й хвилі відгону, що розступаються перед курсором.

uniform float Time;
uniform vec2 Size;
uniform vec2 Mouse;
uniform float Pixel;
uniform float Detail;

in vec2 texCoord0;
out vec4 fragColor;

const float HORIZON = 0.27;
const vec3 AMBER = vec3(1.0, 0.68, 0.28);
const vec3 PATINA = vec3(0.36, 0.78, 0.65);

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x),
               mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

float fbm(vec2 p) {
    float sum = 0.5 * noise(p) + 0.25 * noise(p * 2.03 + 7.1);
    return Detail > 0.5 ? sum + 0.125 * noise(p * 4.1 + 3.7) + 0.0625 * noise(p * 8.2) : sum * 1.2;
}

// Дахи села: повертає x = силует, y = світло у вікні.
vec2 village(vec2 p) {
    float cell = floor(p.x / 0.17);
    float seed = hash(vec2(cell, 3.0));
    if (seed < 0.3) return vec2(0.0);
    float x = abs(fract(p.x / 0.17) - 0.5) * 0.17;
    float wall = 0.045 + 0.035 * seed;
    float roof = wall + 0.055 * (1.0 - x / 0.075);
    float body = (x < 0.052 && p.y < wall) || (x < 0.075 && p.y > wall && p.y < roof) ? 1.0 : 0.0;
    float window = x < 0.010 && abs(p.y - wall * 0.55) < 0.011 && seed > 0.62 ? 1.0 : 0.0;
    return vec2(body, window * (0.75 + 0.25 * noise(vec2(Time * 1.7, cell))));
}

// Дзвіниця: x = силует, y = сяйво дзвона.
vec2 tower(vec2 p) {
    float x = abs(p.x);
    float y = p.y;
    float shape = 0.0;
    if (y < 0.24 && x < 0.062 - 0.05 * y) shape = 1.0;
    if (y > 0.235 && y < 0.25 && x < 0.066) shape = 1.0;
    if (y >= 0.25 && y < 0.35 && x > 0.036 && x < 0.048) shape = 1.0;
    if (y > 0.345 && y < 0.358 && x < 0.066) shape = 1.0;
    if (y >= 0.358 && y < 0.50 && x < 0.062 * (1.0 - (y - 0.358) / 0.142)) shape = 1.0;
    float swing = sin(Time * 0.9) * 0.010;
    vec2 b = vec2(p.x - swing * (0.345 - y) / 0.07, y - 0.272);
    float half_width = b.y > 0.055 ? 0.0 : 0.024 - 0.26 * b.y + 0.9 * max(0.0, 0.012 - b.y);
    float bell = b.y > 0.0 && abs(b.x) < half_width ? 1.0 : 0.0;
    return vec2(shape, bell);
}

vec3 scene(vec2 p, vec2 shift, float aspect) {
    float up = max(p.y - HORIZON, 0.0);
    vec3 color = mix(vec3(0.075, 0.17, 0.17), vec3(0.012, 0.030, 0.052), smoothstep(0.0, 0.55, up));

    vec2 star = floor(p * 190.0 + shift * 4.0);
    float twinkle = step(0.9965, hash(star)) * (0.5 + 0.5 * sin(Time * 1.6 + hash(star + 9.0) * 40.0));
    color += twinkle * vec3(0.72, 0.85, 0.80) * smoothstep(0.05, 0.3, up);

    float band = fbm(vec2(p.x * 1.6 + Time * 0.02, Time * 0.04));
    float curtain = exp(-pow((up - 0.28 - 0.22 * band) * 6.0, 2.0));
    curtain *= 0.45 + 0.55 * noise(vec2(p.x * 26.0 + band * 9.0, Time * 0.25));
    color += curtain * mix(PATINA, vec3(0.30, 0.55, 0.75), up * 1.6) * 0.42;

    float bellX = aspect * 0.5 + aspect * 0.29;

    // Шар 1: далекі пагорби.
    float hill = 0.07 + 0.09 * noise(vec2((p.x + shift.x * 0.02) * 2.4, 1.0)) + 0.02 * noise(vec2(p.x * 11.0, 4.0));
    if (up < hill) color = mix(vec3(0.050, 0.125, 0.128), vec3(0.075, 0.17, 0.165), 1.0 - up / hill);

    // Шар 2: село.
    vec2 houses = village(vec2(p.x + shift.x * 0.05 + 20.0, up));
    if (houses.x > 0.0) color = vec3(0.026, 0.066, 0.072);
    color = mix(color, AMBER, houses.y * 0.9);

    // Туман між шарами.
    float mist = fbm(vec2(p.x * 2.2 - Time * 0.035, up * 7.0 + Time * 0.015));
    color = mix(color, vec3(0.17, 0.30, 0.28), mist * 0.75 * exp(-up * 11.0));

    // Шар 3: дзвіниця та коло звуку від неї.
    vec2 t = vec2(p.x + shift.x * 0.09 - bellX, up);
    float d = length(t - vec2(0.0, 0.295));
    color += AMBER * 0.13 * exp(-d * 9.0) * (0.85 + 0.15 * sin(Time * 0.9));
    float age = fract(Time / 7.0);
    color += AMBER * 0.28 * (1.0 - age) * smoothstep(0.008, 0.0, abs(d - age * 1.1));
    vec2 building = tower(t);
    if (building.x > 0.0) color = vec3(0.014, 0.038, 0.044);
    if (building.y > 0.0) color = mix(vec3(0.62, 0.34, 0.12), AMBER, clamp((t.x + 0.03) * 18.0, 0.0, 1.0));
    return color;
}

void main() {
    float aspect = Size.x / Size.y;
    vec2 uv = (floor(texCoord0 * Size / Pixel) + 0.5) * Pixel / Size;
    uv.y = 1.0 - uv.y;
    vec2 p = vec2(uv.x * aspect, uv.y);
    vec2 mouse = vec2(Mouse.x * aspect, 1.0 - Mouse.y);
    vec2 shift = Mouse - 0.5;

    // Біля курсора простір злегка вигинається.
    vec2 away = p - mouse;
    float near = exp(-dot(away, away) * 26.0);
    vec2 bent = p + normalize(away + 1e-4) * near * 0.012 * sin(length(away) * 70.0 - Time * 5.0);

    vec3 color;
    if (bent.y >= HORIZON) {
        color = scene(bent, shift, aspect);
    } else {
        float depth = HORIZON - bent.y;
        float ripple = (noise(vec2(bent.x * 9.0, depth * 90.0 - Time * 1.3)) - 0.5) * 0.045 * (0.3 + depth * 4.0);
        color = scene(vec2(bent.x + ripple, HORIZON + depth * 1.25), shift, aspect) * vec3(0.50, 0.62, 0.62);
        color += PATINA * 0.05 * smoothstep(0.72, 0.9, noise(vec2(bent.x * 6.0, depth * 130.0 - Time)));
    }

    // Хвилі відгону: відштовхуються від курсора.
    vec2 flow = p + normalize(away + 1e-4) * exp(-dot(away, away) * 12.0) * 0.16;
    float bendy = fbm(vec2(flow.x * 1.5 - Time * 0.06, flow.y * 1.8)) * 7.0;
    float line = abs(sin(flow.y * 13.0 + bendy + Time * 0.35));
    float wave = smoothstep(0.10, 0.0, line) * (0.35 + 0.65 * noise(flow * 3.0 + Time * 0.1));
    color += mix(PATINA, AMBER, smoothstep(0.35, 0.0, length(away))) * wave * 0.20;

    // Шар 4: очерет на передньому плані.
    float reedX = p.x + shift.x * 0.16;
    float column = floor(reedX * 85.0);
    float edge = abs(uv.x - 0.5) * 2.0;
    float height = (0.05 + 0.20 * hash(vec2(column, 8.0))) * smoothstep(0.35, 1.0, edge) * step(0.35, hash(vec2(column, 2.0)));
    float lean = sin(Time * 0.8 + column * 0.3) * 0.25 * p.y;
    if (abs(fract(reedX * 85.0 + lean) - 0.5) < 0.28 && p.y < height) color = vec3(0.008, 0.022, 0.026);

    vec2 v = uv - 0.5;
    color *= 1.0 - dot(v, v) * 0.85;
    fragColor = vec4(color, 1.0);
}
