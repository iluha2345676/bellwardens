#version 150

// Небо обширів: 0 «Дно без моря», 1 «Тисяча вікон», 2 «Гончарня велетнів», 3 «Ткацький стан», 4 «Остання адреса», 5 «Тринадцята година», 6 «Вулик літа», 7 «Довга ніч», 8 «Цвинтар машин». Під час зіткнення видно обидва простори й межу між ними.

uniform float Time;
uniform float Kind;
uniform float RivalKind;
uniform float Mood;
uniform float Balance;

in vec3 direction;
out vec4 fragColor;

const vec3 AMBER = vec3(1.0, 0.68, 0.28);
const vec3 PATINA = vec3(0.36, 0.78, 0.72);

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
    return 0.5 * noise(p) + 0.25 * noise(p * 2.03 + 7.1) + 0.125 * noise(p * 4.1 + 3.7);
}

// Сітка світла, яку кидає на дно поверхня води.
float caustics(vec2 p) {
    vec2 warp = vec2(fbm(p * 0.7 + Time * 0.06), fbm(p * 0.7 - Time * 0.05 + 5.0)) * 3.0;
    float line = abs(sin((p.x + warp.x) * 1.7) + cos((p.y + warp.y) * 1.9)) * 0.5;
    return smoothstep(0.28, 0.0, line);
}

// Далекий корабель у своїй клітинці неба: x силует, y ліхтар.
vec2 ship(float azimuth, float elevation) {
    float cell = floor(azimuth * 11.0);
    float seed = hash(vec2(cell, 4.0));
    if (seed < 0.35) return vec2(0.0);
    float x = (fract(azimuth * 11.0) - 0.5) * 0.55;
    float y = elevation - 0.24 - 0.28 * hash(vec2(cell, 9.0)) - 0.006 * sin(Time * 0.5 + seed * 20.0);
    float size = 0.10 + 0.10 * seed;
    float hull = step(0.0, y) * step(y, size * 0.28) * step(abs(x), size * (0.55 + 1.3 * y / size));
    float chain = step(abs(x), 0.0016) * step(y, 0.0) * step(0.35, fract(elevation * 60.0));
    float lamp = smoothstep(0.012, 0.0, length(vec2(abs(x) - size * 0.55, y + 0.012)));
    return vec2(max(hull, chain * 0.7), lamp);
}

vec3 seabed(vec3 d, float sea) {
    float azimuth = atan(d.z, d.x) / 6.2831853 + 0.5;
    vec3 fog = mix(vec3(0.075, 0.18, 0.19), vec3(0.05, 0.32, 0.36), sea);
    vec3 zenith = mix(vec3(0.020, 0.070, 0.085), vec3(0.09, 0.42, 0.45), sea);
    vec3 color = mix(fog, zenith, smoothstep(0.02, 0.75, max(d.y, 0.0)));
    // Тепла смуга над обрієм, наче за туманом горить порт.
    color += AMBER * 0.10 * (1.0 - sea) * exp(-abs(d.y - 0.05) * 14.0) * (0.5 + 0.5 * noise(vec2(azimuth * 12.0, 1.0)));

    if (d.y > 0.04) {
        vec2 ceiling = d.xz / (d.y + 0.12) * 2.6;
        float light = caustics(ceiling) * smoothstep(0.05, 0.5, d.y);
        color += PATINA * light * (0.16 + 0.55 * sea);
        // Кола від далекого дзвона біжать по поверхні, якої вже немає.
        float distance = length(d.xz / (d.y + 0.12));
        float age = fract(Time / 8.0);
        color += AMBER * 0.22 * (1.0 - age) * smoothstep(0.10, 0.0, abs(distance - age * 7.0)) * smoothstep(0.05, 0.3, d.y);

        vec2 far = ship(azimuth, asin(d.y));
        color = mix(color, fog * 0.38, far.x * 0.85);
        color += AMBER * far.y * 0.9;
    }
    return color;
}

// Стіна будинків із вікнами: x силует, y світло у вікні. Кожен ряд стоїть далі й вищий за попередній.
vec2 facade(float azimuth, float elevation, float row) {
    float houses = 14.0 + row * 9.0;
    float house = floor(azimuth * houses);
    float seed = hash(vec2(house, row * 7.0 + 3.0));
    float top = 0.16 + row * 0.20 + 0.24 * seed;
    if (elevation > top) return vec2(0.0);
    float columns = houses * (5.0 + floor(seed * 3.0));
    float floors = 26.0 + row * 12.0;
    vec2 cell = vec2(floor(azimuth * columns), floor(elevation * floors));
    vec2 p = vec2(fract(azimuth * columns), fract(elevation * floors));
    float pane = step(0.24, p.x) * step(p.x, 0.76) * step(0.20, p.y) * step(p.y, 0.82);
    // Перехрестя рами.
    pane *= step(0.035, abs(p.x - 0.5)) * step(0.03, abs(p.y - 0.58));
    float own = hash(cell + row * 31.0);
    // У вікнах повільно гасне й запалюється світло, а перед спалахом загоряється дедалі більше.
    float shift = floor(Time * 0.11 + own * 9.0);
    float lit = step(0.74 - 0.5 * Mood, hash(cell * 1.7 + shift));
    return vec2(1.0, pane * lit * (0.45 + 0.55 * own) * (1.0 - row * 0.22));
}

vec3 windows(vec3 d, float charge) {
    float azimuth = atan(d.z, d.x) / 6.2831853 + 0.5;
    float elevation = asin(clamp(d.y, -1.0, 1.0));
    vec3 color = mix(vec3(0.075, 0.085, 0.16), vec3(0.018, 0.020, 0.055), smoothstep(0.0, 0.9, d.y));
    // Розсіяне світло від невидимої зали згори.
    color += vec3(0.10, 0.15, 0.22) * fbm(d.xz / (abs(d.y) + 0.25) * 1.6 + Time * 0.012) * smoothstep(0.1, 0.8, d.y);
    for (int i = 2; i >= 0; i--) {
        float row = float(i);
        vec2 wall = facade(fract(azimuth + row * 0.037), elevation, row);
        color = mix(color, vec3(0.030, 0.036, 0.075) * (1.0 + row * 0.55), wall.x);
        vec3 lamp = mix(AMBER, vec3(0.66, 0.90, 0.95), step(0.72, hash(vec2(floor(azimuth * 60.0), row))));
        color += lamp * wall.y * 0.9;
    }
    // Імла біля підлоги.
    color = mix(color, vec3(0.045, 0.055, 0.11) + vec3(0.05, 0.03, 0.0) * charge, smoothstep(0.10, -0.06, d.y));
    return color;
}

// Силует глека на полиці в межах своєї клітинки.
float jug(vec2 p, float seed) {
    if (seed < 0.25 || p.y < 0.0) return 0.0;
    float tall = 0.45 + 0.4 * seed;
    float t = p.y / tall;
    if (t > 1.0) return 0.0;
    float belly = 0.16 + 0.15 * sin(clamp(t * (3.4 + seed), 0.0, 3.6));
    return step(abs(p.x - 0.5), belly);
}

vec3 workshop(vec3 d, float heat) {
    float azimuth = atan(d.z, d.x) / 6.2831853 + 0.5;
    float elevation = asin(clamp(d.y, -1.0, 1.0));
    vec3 color = mix(vec3(0.19, 0.125, 0.085), vec3(0.055, 0.034, 0.026), smoothstep(0.0, 1.0, d.y));
    // Три полиці з глеками на стінах.
    for (int i = 0; i < 3; i++) {
        float base = 0.20 + float(i) * 0.30;
        float cells = 22.0 - float(i) * 5.0;
        float cell = floor(azimuth * cells);
        vec2 p = vec2(fract(azimuth * cells), (elevation - base) * cells / 6.2831853);
        float shape = jug(p, hash(vec2(cell, float(i) + 11.0)));
        vec3 pot = mix(vec3(0.17, 0.085, 0.045), vec3(0.24, 0.13, 0.07), hash(vec2(cell, 2.0))) * (0.75 + 0.5 * p.x);
        color = mix(color, pot * (1.0 + heat * 0.7), shape);
        color = mix(color, vec3(0.085, 0.05, 0.03), step(abs(elevation - base + 0.012), 0.012));
    }
    // Скісне світло з високого вікна й порошинки в ньому.
    float shaft = smoothstep(0.35, 0.0, abs(d.x * 0.8 + d.y * 0.6 - 0.55)) * smoothstep(0.0, 0.5, d.y);
    color += vec3(0.95, 0.78, 0.50) * shaft * (0.10 + 0.05 * noise(d.xy * 9.0 + Time * 0.1));
    // Заграва печі стоїть на півночі, там само, де її устя.
    float glow = pow(max(dot(normalize(vec3(d.x, d.y * 0.8, d.z)), vec3(0.0, 0.05, -1.0)), 0.0), 5.0);
    float flicker = 0.85 + 0.15 * noise(vec2(Time * 3.0, 1.0));
    color += vec3(1.0, 0.42, 0.12) * glow * flicker * (0.25 + 1.1 * heat);
    color += vec3(0.30, 0.10, 0.02) * heat * smoothstep(0.7, -0.1, d.y);
    return color;
}

// Нитки основи йдуть від обрію до навою вгорі, упоперек них повільно росте візерунок.
vec3 loom(vec3 d, float lift) {
    float azimuth = atan(d.z, d.x) / 6.2831853 + 0.5;
    float elevation = asin(clamp(d.y, -1.0, 1.0));
    vec3 color = mix(vec3(0.22, 0.085, 0.10), vec3(0.055, 0.022, 0.045), smoothstep(0.0, 1.0, d.y));
    color += vec3(0.30, 0.13, 0.05) * exp(-abs(d.y - 0.06) * 9.0);
    // Два ряди ниток: дальній густіший і тьмяніший.
    for (int i = 1; i >= 0; i--) {
        float count = i == 0 ? 90.0 : 170.0;
        float sway = 0.0007 * sin(Time * 0.6 + elevation * 6.0 + float(i) * 2.0);
        float at = (azimuth + sway) * count;
        float id = floor(at);
        float own = hash(vec2(id, float(i) + 3.0));
        float line = smoothstep(0.16, 0.05, abs(fract(at) - 0.5));
        float twist = 0.75 + 0.25 * sin(elevation * 220.0 + own * 20.0);
        vec3 dye = own < 0.45 ? vec3(0.74, 0.20, 0.24) : own < 0.88 ? vec3(0.86, 0.76, 0.62) : vec3(0.95, 0.66, 0.28);
        float fade = smoothstep(-0.05, 0.10, d.y) * smoothstep(1.45, 0.9, elevation);
        color = mix(color, dye * twist * (i == 0 ? 0.62 + 0.35 * lift : 0.28), line * fade);
    }
    // Готове полотно висить угорі: ромби червоним по білому.
    if (elevation > 0.62) {
        vec2 p = vec2(azimuth * 72.0, (elevation - 0.62) * 34.0 - Time * 0.05);
        vec2 cell = abs(fract(p * vec2(1.0, 0.5)) - 0.5);
        float rhomb = step(cell.x + cell.y, 0.34) - step(cell.x + cell.y, 0.16);
        float hem = step(0.80, fract(p.y * 0.125));
        vec3 cloth = mix(vec3(0.50, 0.43, 0.36), vec3(0.52, 0.12, 0.16), max(rhomb, hem));
        cloth *= 0.82 + 0.18 * sin(p.x * 25.0) * sin(p.y * 25.0);
        color = mix(color, cloth * (0.7 + 0.25 * lift), smoothstep(0.62, 0.64, elevation) * smoothstep(1.35, 0.85, elevation));
    }
    return color;
}

// Стіни комірок до самого верху: у деяких жевріє лампа, а між стінами пролітають листи.
vec3 postHall(vec3 d, float journey) {
    float azimuth = atan(d.z, d.x) / 6.2831853 + 0.5;
    float elevation = asin(clamp(d.y, -1.0, 1.0));
    vec3 color = mix(vec3(0.16, 0.15, 0.18), vec3(0.030, 0.034, 0.065), smoothstep(0.0, 0.95, d.y));
    float columns = 96.0;
    vec2 p = vec2(azimuth * columns, tan(min(elevation, 1.25)) * 13.0);
    vec2 cell = floor(p);
    vec2 f = fract(p);
    float own = hash(cell);
    float frame = max(step(f.x, 0.10), step(f.y, 0.13));
    vec3 wood = vec3(0.20, 0.135, 0.095) * (0.8 + 0.4 * noise(p * vec2(3.0, 14.0)));
    vec3 hole = vec3(0.035, 0.030, 0.045);
    // У комірках лежать стоси конвертів різної висоти.
    float stack = step(f.y, 0.13 + 0.62 * hash(cell + 7.0)) * step(0.35, own) * step(0.18, f.x) * step(f.x, 0.92);
    hole = mix(hole, vec3(0.42, 0.38, 0.31) * (0.65 + 0.35 * step(0.5, fract(f.y * 9.0))), stack);
    float lamp = step(0.93 - 0.10 * journey, hash(cell * 1.3 + floor(Time * 0.09 + own * 7.0)));
    hole += AMBER * lamp * (0.75 - 0.5 * length(f - 0.55));
    vec3 wall = mix(hole, wood, frame);
    // Кожен восьмий ряд оббито міддю.
    wall = mix(wall, vec3(0.20, 0.34, 0.30), step(f.y, 0.13) * step(mod(cell.y, 8.0), 0.5));
    float depth = smoothstep(-0.02, 0.05, d.y) * smoothstep(1.2, 0.55, elevation);
    color = mix(color, wall * (1.0 - 0.45 * smoothstep(0.1, 1.0, elevation)), depth);
    // Далекі листи: маленькі світлі прямокутники, що пливуть колами.
    for (int i = 0; i < 3; i++) {
        float row = float(i);
        vec2 q = vec2((azimuth + Time * (0.004 + 0.003 * row)) * (26.0 + 10.0 * row), elevation * 9.0 + 0.35 * sin(Time * 0.5 + azimuth * 30.0));
        vec2 at = floor(q);
        float seed = hash(at + row * 17.0);
        vec2 local = fract(q) - 0.5 - 0.25 * vec2(hash(at + 1.0) - 0.5, hash(at + 2.0) - 0.5);
        float tilt = seed * 6.0 + Time * 0.7;
        local = vec2(local.x * cos(tilt) - local.y * sin(tilt), local.x * sin(tilt) + local.y * cos(tilt));
        float paper = step(abs(local.x), 0.13) * step(abs(local.y), 0.085) * step(0.80, seed) * smoothstep(0.05, 0.2, d.y);
        color = mix(color, vec3(0.90, 0.85, 0.74) * (0.75 - 0.18 * row), paper);
    }
    return color;
}

// Одна шестерня на площині: x колір (0 порожньо, 1 метал), y відтінок.
vec2 cog(vec2 p, float radius, float teeth, float turn) {
    float r = length(p);
    float angle = atan(p.y, p.x) / 6.2831853 + turn;
    float edge = radius * (0.90 + 0.10 * step(0.5, fract(angle * teeth)));
    float rim = step(r, edge) * step(radius * 0.68, r);
    float hub = step(r, radius * 0.26) * step(radius * 0.08, r);
    float spoke = step(r, radius * 0.75) * step(abs(fract(angle * 5.0) - 0.5) * r * 1.2566, radius * 0.055);
    return vec2(max(max(rim, hub), spoke), 0.75 + 0.25 * sin(angle * 25.0) + 0.3 * smoothstep(radius * 0.70, radius * 0.9, r));
}

// Нутро велетенського годинника: три шари шестерень, що крутяться назустріч, і тепле світло крізь них.
vec3 clockCase(vec3 d, float wound) {
    vec3 color = mix(vec3(0.27, 0.165, 0.07), vec3(0.055, 0.040, 0.035), smoothstep(0.0, 0.9, d.y));
    color += AMBER * (0.35 + 0.25 * wound) * exp(-abs(d.y - 0.12) * 5.0);
    float azimuth = atan(d.z, d.x) / 6.2831853 + 0.5;
    float elevation = asin(clamp(d.y, -1.0, 1.0));
    for (int layer = 2; layer >= 0; layer--) {
        float depth = float(layer);
        float cells = 14.0 + depth * 6.0;
        vec2 p = vec2(azimuth * cells, elevation * cells / 6.2831853 * 1.05 + depth * 0.37);
        vec2 cell = floor(p);
        float own = hash(vec2(mod(cell.x, cells), cell.y + depth * 9.0));
        float side = mod(cell.x + cell.y, 2.0) * 2.0 - 1.0;
        vec2 shape = cog(fract(p) - 0.5, 0.36 + 0.13 * own, 10.0 + floor(own * 5.0) * 2.0, side * Time * (0.018 + 0.02 * own) + own);
        vec3 metal = own < 0.35 ? vec3(0.30, 0.46, 0.40) : own < 0.8 ? vec3(0.62, 0.43, 0.19) : vec3(0.50, 0.27, 0.17);
        float seen = shape.x * smoothstep(-0.03, 0.05, d.y) * smoothstep(1.35, 0.85, elevation);
        color = mix(color, metal * shape.y * (0.80 - 0.24 * depth) * (0.75 + 0.35 * wound), seen);
    }
    // Угорі висить велика шестерня з круглим отвором.
    if (d.y > 0.55) {
        vec2 shape = cog(d.xz / d.y, 0.95, 28.0, Time * 0.012);
        color = mix(color, vec3(0.58, 0.40, 0.18) * shape.y * (0.7 + 0.3 * wound), shape.x);
    }
    return color;
}

// Відстань до стінки найближчої шестикутної чарунки та її власне число.
vec2 comb(vec2 p) {
    vec2 size = vec2(1.0, 1.7320508);
    vec2 a = mod(p, size) - size * 0.5;
    vec2 b = mod(p - size * 0.5, size) - size * 0.5;
    vec2 near = dot(a, a) < dot(b, b) ? a : b;
    vec2 q = abs(near);
    return vec2(0.5 - max(q.x, dot(q, size * 0.5)), hash(floor((p - near) * 4.0 + 0.5)));
}

// Соти, крізь які світить літнє сонце. За стінками ворушаться тіні бджіл.
vec3 hive(vec3 d, float stir) {
    float azimuth = atan(d.z, d.x) / 6.2831853 + 0.5;
    float elevation = asin(clamp(d.y, -1.0, 1.0));
    vec3 color = mix(vec3(0.98, 0.70, 0.27), vec3(0.72, 0.38, 0.10), smoothstep(-0.05, 0.9, d.y));
    vec3 sun = normalize(vec3(0.45, 0.62, -0.5));
    float shine = max(0.0, dot(d, sun));
    color += vec3(0.55, 0.42, 0.18) * pow(shine, 7.0);
    // До зеніту стовпчики чарунок зійшлися б, тому вище соти лежать на стелі.
    float roof = smoothstep(0.86, 0.90, elevation);
    vec2 cell = roof > 0.5 ? comb(d.xz / max(d.y, 0.1) * 6.5) : comb(vec2(azimuth * 72.0, elevation * 11.46));
    float wall = smoothstep(0.075, 0.035, cell.x);
    float full = step(0.42, cell.y);
    vec3 honey = mix(vec3(0.52, 0.25, 0.05), vec3(1.0, 0.66, 0.17), cell.y) * (0.70 + 0.55 * pow(shine, 3.0));
    honey *= 0.82 + 0.4 * smoothstep(0.05, 0.42, cell.x);
    vec3 hollow = vec3(0.20, 0.095, 0.03);
    vec3 filled = mix(hollow, honey, full);
    // У деяких чарунках хтось ворушиться.
    float busy = step(0.80 - 0.18 * stir, cell.y) * step(0.5, fract(cell.y * 13.0 + Time * (0.25 + 0.5 * stir)));
    filled = mix(filled, vec3(0.16, 0.085, 0.04), busy * smoothstep(0.16, 0.28, cell.x));
    vec3 wax = vec3(0.93, 0.64, 0.27) * (0.75 + 0.45 * pow(shine, 4.0));
    color = mix(color, mix(filled, wax, wall), smoothstep(-0.02, 0.10, d.y) * 0.94);
    color += vec3(0.40, 0.24, 0.06) * exp(-abs(d.y) * 7.0) * (0.8 + 0.5 * stir);
    return color;
}

// Зимова ніч: зорі, місяць у морозному колі й сяйво, яке темрява поволі гасить.
vec3 longNight(vec3 d, float dark) {
    vec3 color = mix(vec3(0.10, 0.17, 0.29), vec3(0.012, 0.022, 0.065), smoothstep(0.0, 0.7, d.y));
    float azimuth = atan(d.z, d.x);
    // Зорі лежать на гранях куба, тому не збігаються в зеніті.
    vec3 side = abs(d);
    vec2 face = side.y > side.x && side.y > side.z ? d.xz / side.y : side.x > side.z ? d.yz / side.x + 7.0 : d.xy / side.z + 19.0;
    vec2 grid = face * 26.0;
    float own = hash(floor(grid));
    vec2 spot = fract(grid) - 0.5 - (vec2(own, fract(own * 57.0)) - 0.5) * 0.6;
    float twinkle = 0.65 + 0.35 * sin(Time * (1.0 + own * 2.0) + own * 40.0);
    color += vec3(0.80, 0.90, 1.0) * step(0.80, own) * smoothstep(0.075, 0.0, length(spot)) * twinkle * smoothstep(0.02, 0.25, d.y);
    // Завіси сяйва: три хвилясті смуги з променями вгору.
    for (int i = 0; i < 3; i++) {
        float n = float(i);
        float wave = sin(azimuth * (2.0 + n) + Time * 0.05 * (n + 1.0) + n * 2.0) * 0.10 + sin(azimuth * 5.0 - Time * 0.07 + n) * 0.035;
        float height = d.y - 0.30 - n * 0.15 - wave;
        float curtain = smoothstep(0.0, 0.025, height) * exp(-max(height, 0.0) * 7.5);
        float rays = 0.65 + 0.35 * sin(azimuth * 42.0 + sin(azimuth * 11.0 + Time * 0.15) * 3.0);
        color += mix(vec3(0.20, 0.72, 0.55), vec3(0.34, 0.36, 0.80), n * 0.5) * curtain * rays * 0.42 * (1.0 - 0.85 * dark);
    }
    vec3 moon = normalize(vec3(-0.45, 0.52, -0.62));
    float near = dot(d, moon);
    color += vec3(0.88, 0.93, 1.0) * smoothstep(0.9975, 0.9981, near);
    color += vec3(0.30, 0.40, 0.56) * smoothstep(0.012, 0.0, abs(acos(clamp(near, -1.0, 1.0)) - 0.30)) * 0.35;
    color += vec3(0.22, 0.30, 0.45) * pow(max(near, 0.0), 40.0) * 0.5;
    return color * (1.0 - 0.55 * dark);
}

// Сутінки над звалищем: дим, крізь який світить руде сонце, і темні обриси кранів на обрії.
vec3 machineYard(vec3 d, float power) {
    float azimuth = atan(d.z, d.x) / 6.2831853 + 0.5;
    vec3 color = mix(vec3(0.68, 0.36, 0.15), vec3(0.17, 0.115, 0.10), smoothstep(-0.02, 0.75, d.y));
    vec3 sun = normalize(vec3(0.75, 0.20, -0.62));
    float near = max(0.0, dot(d, sun));
    color += vec3(0.90, 0.45, 0.15) * smoothstep(0.990, 0.993, near) * 0.8 + vec3(0.55, 0.24, 0.07) * pow(near, 9.0) * 0.8;
    float smoke = 0.0;
    vec2 flow = vec2(d.x, d.z) / (abs(d.y) + 0.28) * 1.4 + vec2(Time * 0.02, Time * 0.008);
    float size = 0.5;
    for (int i = 0; i < 4; i++) {
        vec2 cell = floor(flow);
        vec2 f = fract(flow);
        f = f * f * (3.0 - 2.0 * f);
        smoke += size * mix(mix(hash(cell), hash(cell + vec2(1.0, 0.0)), f.x), mix(hash(cell + vec2(0.0, 1.0)), hash(cell + vec2(1.0, 1.0)), f.x), f.y);
        flow = flow * 2.03 + 3.7;
        size *= 0.5;
    }
    color = mix(color, vec3(0.115, 0.085, 0.08), smoothstep(0.42, 0.78, smoke) * smoothstep(0.02, 0.35, d.y) * 0.8);
    // Крани: щогла, стріла з ґратами й гак на тросі.
    for (int layer = 1; layer >= 0; layer--) {
        float n = float(layer);
        float count = 7.0 + n * 4.0;
        float at = azimuth * count + n * 0.4;
        float own = hash(vec2(mod(floor(at), count), 3.0 + n));
        float x = (fract(at) - 0.5) * (own > 0.5 ? 1.0 : -1.0);
        float top = 0.20 + 0.17 * own - 0.05 * n;
        float mast = step(abs(x + 0.18), 0.022) * step(d.y, top + 0.05);
        float jib = step(abs(d.y - top), 0.010) * step(-0.36, x) * step(x, 0.40);
        float stay = step(abs(d.y - top - 0.05 + abs(x + 0.18) * (x > -0.18 ? 0.10 : 0.30)), 0.004) * step(-0.34, x) * step(x, 0.32);
        float swing = 0.24 + 0.05 * sin(Time * 0.3 + own * 20.0);
        float cable = step(abs(x - swing), 0.004) * step(d.y, top) * step(top - 0.13, d.y);
        float hook = step(abs(x - swing), 0.022) * step(abs(d.y - top + 0.14), 0.013);
        float seen = max(max(max(mast, jib), max(stay, cable)), hook) * step(-0.02, d.y);
        color = mix(color, mix(vec3(0.10, 0.060, 0.048), vec3(0.30, 0.17, 0.10), n * 0.65), seen);
        // На верхівці блимає вогник, частіше перед ударом машини.
        float lamp = smoothstep(0.020, 0.0, length(vec2((x + 0.18) * 0.8, d.y - top - 0.055)));
        color += vec3(1.0, 0.25, 0.10) * lamp * step(0.5, fract(Time * (0.5 + power) + own * 5.0));
    }
    float heap = 0.045 + 0.03 * sin(azimuth * 88.0) + 0.018 * sin(azimuth * 214.0 + 1.0);
    color = mix(color, vec3(0.135, 0.080, 0.055), step(d.y, heap));
    return color * (1.0 + 0.15 * power);
}

// Обшир Польового Сторожа: останнє світло над полем, пусті жердини на обрії й зграї птахів.
vec3 endlessField(vec3 d, float watch) {
    float azimuth = atan(d.z, d.x) / 6.28318;
    vec3 color = mix(vec3(0.93, 0.52, 0.20), vec3(0.34, 0.17, 0.24), smoothstep(-0.02, 0.30, d.y));
    color = mix(color, vec3(0.055, 0.050, 0.11), smoothstep(0.18, 0.75, d.y));
    vec2 flow = vec2(azimuth * 26.0 + Time * 0.02, d.y * 22.0);
    color = mix(color, vec3(0.28, 0.12, 0.15), smoothstep(0.50, 0.72, fbm(flow)) * smoothstep(0.65, 0.05, d.y) * 0.7);
    // Половина сонця, що ніяк не сяде.
    float sun = length(vec2(d.z, d.y - 0.02) * vec2(1.0, 1.0)) + (1.0 - step(0.0, d.x));
    color = mix(color, vec3(1.0, 0.80, 0.46), smoothstep(0.155, 0.145, sun));
    color += vec3(0.9, 0.42, 0.12) * exp(-sun * 4.5) * 0.45;
    // Птахи: галочки, що махають крильми.
    for (int flock = 0; flock < 3; flock++) {
        vec2 p = vec2(fract(azimuth + 0.33 * float(flock) + Time * 0.0045) - 0.5, d.y - 0.28 - 0.10 * float(flock)) * vec2(60.0, 22.0);
        vec2 cell = floor(p);
        vec2 f = fract(p) - 0.5;
        float flap = 0.35 + 0.35 * sin(Time * 7.0 + hash(cell) * 30.0);
        float bird = step(abs(f.y - abs(f.x) * flap + 0.05), 0.045) * step(abs(f.x), 0.28) * step(0.55, hash(cell + 3.0)) * step(abs(p.x), 4.5) * step(abs(p.y), 2.0);
        color = mix(color, vec3(0.05, 0.04, 0.06), bird);
    }
    // Порожні жердини вздовж обрію.
    float at = azimuth * 22.0;
    float own = hash(vec2(mod(floor(at), 22.0), 5.0));
    float x = fract(at) - 0.5;
    float tall = 0.05 + 0.07 * own;
    float post = max(step(abs(x), 0.020) * step(d.y, tall), step(abs(d.y - tall * 0.78), 0.006) * step(abs(x), 0.16));
    color = mix(color, vec3(0.13, 0.07, 0.07), post * step(0.25, own) * step(-0.01, d.y));
    float wheat = 0.012 + 0.010 * sin(azimuth * 420.0 + sin(Time * 0.7) * 2.0) + 0.012 * noise(vec2(azimuth * 90.0, 1.0));
    color = mix(color, vec3(0.30, 0.17, 0.07), step(d.y, wheat));
    return color * (1.0 - 0.45 * watch);
}

// Обшир Ярмарку: ніч у гірляндах, колесо огляду й кульки, які хтось відпустив.
vec3 lastFair(vec3 d, float game) {
    float azimuth = atan(d.z, d.x) / 6.28318;
    vec3 color = mix(vec3(0.30, 0.13, 0.27), vec3(0.045, 0.030, 0.10), smoothstep(-0.05, 0.6, d.y));
    vec2 grid = vec2(azimuth * 90.0, d.y * 34.0);
    float star = step(0.965, hash(floor(grid))) * smoothstep(0.20, 0.0, length(fract(grid) - 0.5));
    color += vec3(0.9, 0.8, 1.0) * star * (0.5 + 0.5 * sin(Time * 2.0 + hash(floor(grid)) * 40.0)) * 0.6;
    // Колесо огляду.
    vec2 w = vec2(fract(azimuth + 0.75) - 0.5, d.y - 0.30) * vec2(6.28318, 1.0);
    float r = length(w);
    float turn = atan(w.y, w.x) + Time * 0.12;
    float spokes = step(abs(sin(turn * 6.0)), 0.05 / max(r * 6.0, 0.05)) * step(r, 0.26);
    float rim = max(step(abs(r - 0.26), 0.006), step(abs(r - 0.21), 0.003));
    float legs = step(abs(abs(w.x) - (0.30 - w.y) * 0.32 + 0.095), 0.006) * step(w.y, 0.0);
    color = mix(color, vec3(0.20, 0.10, 0.20), max(max(spokes, rim), legs));
    float bulb = smoothstep(0.35, 0.0, abs(fract(turn * 24.0 / 6.28318) - 0.5)) * smoothstep(0.012, 0.0, abs(r - 0.26));
    color += mix(vec3(1.0, 0.72, 0.30), vec3(1.0, 0.30, 0.22), step(0.5, fract(turn * 12.0 / 6.28318 + Time))) * bulb;
    float cabin = floor(turn * 12.0 / 6.28318);
    float hang = (cabin + 0.5) * 6.28318 / 12.0 - Time * 0.12;
    vec2 c = w - 0.26 * vec2(cos(hang), sin(hang)) + vec2(0.0, 0.025);
    color = mix(color, mod(cabin, 2.0) < 0.5 ? vec3(0.62, 0.20, 0.18) : vec3(0.75, 0.68, 0.55), step(abs(c.x), 0.020) * step(abs(c.y), 0.018));
    // Гірлянди в три ряди.
    for (int row = 0; row < 3; row++) {
        float n = float(row);
        float span = azimuth * (9.0 + 3.0 * n) + n * 0.37;
        float sag = 0.13 + 0.12 * n + 0.09 * pow(abs(fract(span) - 0.5) * 2.0, 2.0);
        color = mix(color, vec3(0.10, 0.06, 0.10), step(abs(d.y - sag), 0.0022));
        float lamp = fract(span * 8.0) - 0.5;
        float shine = length(vec2(lamp * 0.055, d.y - sag + 0.010));
        float on = 0.55 + 0.45 * sin(floor(span * 8.0) * 2.4 + Time * (2.0 + game * 6.0));
        color += mix(vec3(1.0, 0.75, 0.35), vec3(0.40, 0.85, 0.85), step(0.5, hash(vec2(floor(span * 8.0), n)))) * smoothstep(0.016, 0.0, shine) * on;
    }
    // Кульки пливуть угору.
    vec2 b = vec2(azimuth * 26.0, d.y * 5.0 - Time * 0.05);
    vec2 cell = floor(b);
    vec2 f = fract(b) - vec2(0.5 + 0.2 * sin(Time * 0.5 + hash(cell) * 9.0), 0.55);
    float ball = smoothstep(0.13, 0.11, length(f * vec2(1.0, 0.85))) * step(0.80, hash(cell + 11.0)) * step(0.15, d.y);
    color = mix(color, mix(vec3(0.66, 0.20, 0.20), vec3(0.22, 0.48, 0.52), step(0.5, hash(cell))), ball * 0.85);
    return color * (1.0 - 0.35 * game);
}

// Обшир Порожнього Класу: замість неба дошка, на якій крейдою малювали всі, хто тут вчився.
vec3 blackboard(vec3 d, float task) {
    float azimuth = atan(d.z, d.x) / 6.28318;
    float up = d.y;
    vec3 color = mix(vec3(0.085, 0.165, 0.140), vec3(0.040, 0.085, 0.085), smoothstep(0.0, 0.9, up));
    color *= 0.86 + 0.28 * fbm(vec2(azimuth * 24.0, up * 9.0));
    float ink = 0.0;
    // Зошитові лінійки.
    ink += step(abs(fract(up * 14.0) - 0.5), 0.012) * 0.16;
    ink += step(abs(fract(azimuth * 12.0) - 0.02), 0.0025) * 0.25;
    // Рядки, що ніколи не складаються в слова.
    vec2 page = vec2(azimuth * 150.0, up * 28.0);
    float row = floor(page.y);
    float word = step(0.30, hash(vec2(floor(page.x / 5.0), row)));
    float wave = 0.5 + 0.22 * sin(page.x * 5.0 + hash(vec2(floor(page.x), row)) * 6.0) * hash(vec2(floor(page.x * 2.0), row + 4.0));
    ink += smoothstep(0.14, 0.04, abs(fract(page.y) - wave)) * word * step(0.45, hash(vec2(floor(azimuth * 12.0), floor(row / 5.0)))) * step(0.08, up) * 0.75;
    // Дитячі малюнки: сонце, хата, людина за руку з людиною.
    vec2 pic = vec2(fract(azimuth * 6.0) - 0.5, up - 0.34) * vec2(1.05, 1.0);
    float which = mod(floor(azimuth * 6.0 + 6.0), 3.0);
    float r = length(pic);
    float clean = smoothstep(0.24, 0.20, r);
    ink *= 1.0 - clean;
    float a = atan(pic.y, pic.x);
    float drawn;
    if (which < 0.5) {
        drawn = max(step(abs(r - 0.075), 0.005), step(abs(sin(a * 5.0 + Time * 0.2)), 0.10) * step(0.10, r) * step(r, 0.16));
    } else if (which < 1.5) {
        vec2 q = abs(pic);
        drawn = max(step(abs(max(q.x, abs(pic.y + 0.04) * 1.2) - 0.09), 0.005), step(abs(pic.y - 0.13 + q.x * 0.72), 0.006) * step(q.x, 0.13));
        drawn = max(drawn, step(abs(max(abs(pic.x - 0.03), abs(pic.y + 0.03)) - 0.025), 0.004));
    } else {
        drawn = step(abs(pic.y - 0.005 - 0.012 * cos(pic.x * 60.0)), 0.004) * step(abs(pic.x), 0.13);
        for (int i = 0; i < 3; i++) {
            vec2 q = pic - vec2(float(i - 1) * 0.10, 0.0);
            drawn = max(drawn, step(abs(length(q - vec2(0.0, 0.055)) - 0.022), 0.004));
            drawn = max(drawn, step(abs(q.x), 0.0035) * step(abs(q.y + 0.01), 0.043));
            drawn = max(drawn, step(abs(abs(q.x) + (q.y + 0.05) * 0.5), 0.004) * step(abs(q.y + 0.08), 0.03));
        }
    }
    ink += drawn * 0.95 * step(0.05, up + 0.3);
    ink *= 0.72 + 0.5 * noise(vec2(azimuth * 900.0, up * 260.0));
    color = mix(color, vec3(0.90, 0.92, 0.86), clamp(ink, 0.0, 1.0) * 0.72 * smoothstep(-0.25, 0.02, up));
    // Під час завдання дошку застилає тінь від краю.
    return color * (1.0 - 0.5 * task * smoothstep(0.0, 0.7, up));
}

// Обшир Стрілочника: дроти, ліхтарі й поїзди, що минають один одного на обрії.
vec3 nightLine(vec3 d, float train) {
    float azimuth = atan(d.z, d.x) / 6.28318;
    vec3 color = mix(vec3(0.40, 0.19, 0.11), vec3(0.030, 0.040, 0.075), smoothstep(-0.04, 0.42, d.y));
    color = mix(color, vec3(0.10, 0.075, 0.085), smoothstep(0.40, 0.75, fbm(vec2(azimuth * 18.0 + Time * 0.05, d.y * 12.0 - Time * 0.03))) * smoothstep(0.75, 0.05, d.y) * 0.75);
    // Стовпи й дроти.
    float at = azimuth * 18.0;
    float x = fract(at) - 0.5;
    for (int wire = 0; wire < 3; wire++) {
        float height = 0.235 - 0.026 * float(wire) - 0.045 * (0.25 - x * x) * 4.0;
        color = mix(color, vec3(0.025, 0.022, 0.030), step(abs(d.y - height), 0.0018));
    }
    float pole = max(step(0.488, abs(x)) * step(d.y, 0.26), step(0.445, abs(x)) * step(abs(d.y - 0.235), 0.004));
    color = mix(color, vec3(0.025, 0.022, 0.030), pole);
    // Семафорні вогні: зелені, а перед потягом усі червоніють.
    float lamp = length(vec2((fract(at * 0.5) - 0.5) * 0.65, d.y - 0.155));
    vec3 signal = mix(vec3(0.25, 0.95, 0.60), vec3(1.0, 0.22, 0.14), max(train, step(0.7, hash(vec2(mod(floor(at * 0.5), 9.0), 2.0)))));
    color += signal * (smoothstep(0.011, 0.004, lamp) + 0.25 * exp(-lamp * 45.0));
    // Далекі потяги: стрічки вікон у різні боки.
    for (int line = 0; line < 2; line++) {
        float way = line == 0 ? 1.0 : -1.0;
        float run = fract(azimuth * 2.0 - way * Time * (0.022 + 0.05 * train) + 0.3 * float(line));
        float inside = step(run, 0.42);
        float y = d.y - 0.030 - 0.034 * float(line);
        color = mix(color, vec3(0.045, 0.040, 0.050), inside * step(abs(y), 0.0135));
        float window = step(0.30, fract(run * 42.0)) * step(abs(y - 0.001), 0.0055) * step(0.12, fract(run * 6.0));
        color = mix(color, vec3(1.0, 0.76, 0.40), inside * window * 0.95);
    }
    color = mix(color, vec3(0.035, 0.030, 0.035), step(d.y, 0.012 + 0.006 * noise(vec2(azimuth * 160.0, 3.0))));
    return color * (1.0 + 0.12 * train * sin(Time * 9.0));
}

// Обшир Мовчальника: звук застиг колами в сірому небі, а над площею висить порожнє місце у формі дзвона.
vec3 unrung(vec3 d, float hush) {
    float azimuth = atan(d.z, d.x) / 6.28318;
    vec3 color = mix(vec3(0.36, 0.40, 0.48), vec3(0.085, 0.10, 0.155), smoothstep(-0.05, 0.75, d.y));
    color *= 0.90 + 0.20 * fbm(vec2(azimuth * 20.0, d.y * 7.0 + Time * 0.01));
    // Кола розходяться від зеніту, але на півдорозі стають.
    float reach = acos(clamp(d.y, -1.0, 1.0));
    float ripple = reach * 17.0 - 0.6 * sin(Time * 0.35) + 0.35 * noise(vec2(azimuth * 40.0, reach * 6.0));
    float ring = smoothstep(0.80, 1.0, cos(ripple * 2.0));
    float broken = step(0.32, noise(vec2(azimuth * 34.0 + floor(ripple / 3.14159) * 7.0, floor(ripple / 3.14159))));
    color += vec3(0.42, 0.48, 0.60) * ring * broken * 0.36 * smoothstep(1.55, 0.7, reach);
    // Порожнеча у формі дзвона.
    vec2 p = vec2(fract(azimuth + 0.25) - 0.5, d.y - 0.50) * vec2(6.28318 * max(0.2, sqrt(1.0 - d.y * d.y)), 1.0);
    float body = 0.10 + 0.14 * smoothstep(0.20, -0.16, p.y) + 0.06 * smoothstep(-0.08, -0.18, p.y);
    float shape = step(abs(p.x), body * step(p.y, 0.20)) * step(-0.18, p.y);
    float edge = smoothstep(0.018, 0.0, abs(abs(p.x) - body)) * step(-0.18, p.y) * step(p.y, 0.20) + smoothstep(0.010, 0.0, abs(p.y + 0.18)) * step(abs(p.x), 0.31);
    color = mix(color, vec3(0.020, 0.024, 0.045), shape * 0.94);
    color += vec3(0.62, 0.74, 0.95) * edge * (0.25 + 0.55 * hush);
    vec2 inner = floor(d.xy * 90.0 + d.z * 40.0);
    color += vec3(0.7, 0.8, 1.0) * shape * step(0.985, hash(inner)) * 0.6;
    // Дахи сонного міста.
    float at = azimuth * 34.0;
    float own = hash(vec2(mod(floor(at), 34.0), 8.0));
    float x = abs(fract(at) - 0.5);
    float roof = 0.030 + 0.045 * own + max(0.0, 0.42 - x) * 0.11;
    color = mix(color, vec3(0.085, 0.095, 0.125), step(d.y, roof * step(x, 0.44)) * step(-0.02, d.y));
    color = mix(color, vec3(0.085, 0.095, 0.125), step(d.y, 0.014));
    return color * (1.0 - 0.55 * hush);
}

vec3 space(float kind, vec3 d, float mood) {
    if (kind < 0.5) return seabed(d, mood);
    if (kind < 1.5) return windows(d, mood);
    if (kind < 2.5) return workshop(d, mood);
    if (kind < 3.5) return loom(d, mood);
    if (kind < 4.5) return postHall(d, mood);
    if (kind < 5.5) return clockCase(d, mood);
    if (kind < 6.5) return hive(d, mood);
    if (kind < 7.5) return longNight(d, mood);
    if (kind < 8.5) return machineYard(d, mood);
    if (kind < 9.5) return endlessField(d, mood);
    if (kind < 10.5) return lastFair(d, mood);
    if (kind < 11.5) return blackboard(d, mood);
    if (kind < 12.5) return nightLine(d, mood);
    return unrung(d, mood);
}

void main() {
    vec3 d = normalize(direction);
    vec3 color = space(Kind, d, Mood);
    if (Balance >= 0.0) {
        // Два простори проїдають один одного: рваний край іде небом від сходу до заходу.
        float side = d.x * 0.5 + 0.5 + (fbm(vec2(d.y * 5.0 + Time * 0.12, d.z * 5.0 - Time * 0.09)) - 0.43) * 0.42;
        color = mix(color, space(RivalKind, d, 0.35), smoothstep(-0.01, 0.01, side - Balance));
        color += vec3(1.0, 0.93, 0.78) * smoothstep(0.022, 0.0, abs(side - Balance)) * (0.7 + 0.3 * noise(vec2(Time * 9.0, d.y * 20.0)));
    }
    fragColor = vec4(color, 1.0);
}
