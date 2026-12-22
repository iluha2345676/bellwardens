"""Створює текстури, модель і звуки обітниць та Безголосих.
Старих файлів не чіпає. Потрібні numpy, Pillow та ffmpeg. Запуск з кореня: python3 tools/generate_vows.py"""
import json
import math
import os
import subprocess

import numpy as np
from PIL import Image

ROOT = 'src/main/resources/assets/bellwardens/'
rng = np.random.default_rng(88)
BARK = np.array([(232, 224, 204), (222, 212, 190), (212, 200, 176), (240, 233, 216)], float)
ROPE = np.array([(168, 134, 88), (152, 118, 74), (134, 102, 62), (182, 148, 100)], float)
WOOL = np.array([(244, 238, 224), (234, 226, 208), (226, 216, 196), (250, 246, 236)], float)
PATINA = np.array([(92, 158, 134), (78, 140, 118), (108, 174, 148), (70, 122, 104)], float)


def path(name):
    os.makedirs(os.path.dirname(ROOT + name), exist_ok=True)
    return ROOT + name


def save(array, name):
    Image.fromarray(np.clip(array, 0, 255).astype(np.uint8), 'RGBA').save(path(name))


def speckle(width, height, palette):
    img = np.full((height, width, 4), 255.0)
    img[..., :3] = palette[rng.integers(0, len(palette), (height, width))]
    return img


# --- Іконки 16x16 ---
COLORS = {'w': (250, 246, 236), 'W': (222, 212, 192), 'G': (176, 164, 142), 'k': (52, 46, 44), 'b': (150, 112, 68), 'B': (108, 78, 48),
          'p': (108, 174, 148), 'P': (70, 122, 104), 'y': (242, 190, 96), 'r': (196, 84, 58), 'g': (120, 124, 122)}
ICONS = {
    'gui/ability/wool_ball': [
        '................', '.....wwwwww.....', '...wwWWwwWWww...', '..wWWwwWWwwWWw..',
        '..WwwWWwwWWwwW..', '.wwWWwwWWwwWWww.', '.wWwwWWwwWWwwWw.', '.WwwWWwwWWwwWWw.',
        '.wWWwwWWwwWWwwG.', '.WwwWWwwWWwwWGG.', '..wWWwwWWwwWGG..', '..GwwWWwwWGGG...',
        '...GGWwwGGGG.w..', '.....GGGGG....w.', '..........wwww..', '........ww......',
    ],
    'gui/ability/footsteps': [
        '..........ww....', '.........wwww...', '.........wwww...', '.........wwwW...',
        '..........wW....', '.........wwW....', '....gg....WW....', '...gggg.........',
        '...gggg.........', '...gggg.........', '....gg..........', '....ggg....g....',
        '....gg....ggg...', '...........g....', '................', '................',
    ],
    'gui/ability/nook': [
        'bbbbbbbbbbbbbbbb', '.b....b..b....b.', '.wwWWww..wwWWww.', '.wWwwWw..rWwwWr.',
        '.WwwwwW..WwrrwW.', '.WwwwwW..WwrrwW.', '.wWwwWw..rWwwWr.', '.wwWWww..wwWWww.',
        '.rWwwWr..wWwwWw.', '.WwrrwW..WwwwwW.', '.WwrrwW..WwwwwW.', '.rWwwWr..wWwwWw.',
        '.wwWWww..wwWWww.', '..GGGG....GGGG..', '................', '................',
    ],
    'gui/ability/sidestep': [
        '................', '......kkkk......', '.....kkkkkk.....', '.....kkkkkk.....',
        '......kkkk......', '.....kkkkkk.....', '....kkkkkkkk....', '....kkkkkkkk....',
        '.w...kkkkkk...w.', 'ww....kkkk....ww', '.ww...k..k...ww.', '..ww..k..k..ww..',
        '...www....www...', '.....wwwwww.....', '................', '................',
    ],
    'gui/ability/great_hush': [
        '.......bb.......', '......bbbb......', '.....pppppp.....', '....pppppppP....',
        '....pppppppP....', '...pppppppPPP...', '...wwwwwwwwww...', '...WWwwWWwwWW...',
        '..wwWWwwWWwwWW..', '..WWwwWWwwWWww..', '.wwWWwwWWwwWWww.', '.PPPPPPPPPPPPPP.',
        '......wwww......', '......WWWW......', 'g.g..........g.g', '................',
    ],
    'mob_effect/muffled': [
        '................', '.....kkkkkk.....', '....kkkkkkkk....', '...kkkkkkkkkk...',
        '..wwwwwwwwwwww..', '.wwWWwwWWwwWWww.', '.WWwwWWwwWWwwWW.', '.wwWWwwWWwwWWww.',
        '..wwwwwwwwwwww..', '...kkkkkkkkkk...', '...kkrkkkkrkk...', '....kkrkkrkk....',
        '....kkkrrkkk....', '.....kkkkkk.....', '................', '................',
    ],
}


def icons():
    for name, rows in ICONS.items():
        img = np.zeros((16, 16, 4))
        assert len(rows) == 16, name
        for r, row in enumerate(rows):
            assert len(row) == 16, (name, r, len(row))
            for c, cell in enumerate(row):
                if cell != '.':
                    img[r, c] = (*COLORS[cell], 255)
        if name.startswith('mob_effect/'):
            padded = np.zeros((18, 18, 4))
            padded[1:17, 1:17] = img
            img = padded
        save(img, f'textures/{name}.png')


def bell_mute():
    """Дзвін Безголосого: той самий контур, але вінця обмотані вовною, а язика немає."""
    bell = np.array(Image.open(ROOT + 'textures/gui/hud/bell.png').convert('RGBA'), float)
    shape = bell[..., 3] > 0
    grey = bell[..., :3].mean(axis=2, keepdims=True)
    bell[..., :3] = grey * 0.75 + np.array([46, 44, 40])
    bell[31:33] = 0
    for y in range(26, 31):
        columns = np.where(shape[min(y, 29)])[0]
        for x in range(columns.min(), columns.max() + 1):
            shade = WOOL[(x // 2 + y) % 3] * (1 if y < 30 else 0.82)
            bell[y, x] = (*shade, 255)
    save(bell, 'textures/gui/hud/bell_mute.png')


def footprint():
    """Відбиток лівого чобота, носок угору."""
    rows = ['................', '.....####.......', '....######......', '....#######.....', '....#######.....', '....#######.....', '....#######.....',
            '.....#####......', '.....#####......', '......###.......', '................', '.....####.......', '.....#####......', '.....#####......',
            '......###.......', '................']
    img = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        for x, cell in enumerate(row):
            if cell == '#':
                img[y, x] = (*(np.array([66, 58, 50]) + rng.integers(-8, 9)), 235)
                if y in (4, 6, 13) and x % 2 == 0:
                    img[y, x, :3] = (232, 224, 206)
    save(img, 'textures/entity/footprint.png')


def quilt():
    """Стьобана ковдра 32x32: латки з трьох тканин, шви й біла вата по краю."""
    cloth = [np.array([(226, 216, 194), (216, 204, 180)], float), np.array([(150, 74, 60), (138, 66, 54)], float),
             np.array([(88, 128, 118), (78, 116, 106)], float), np.array([(196, 156, 92), (184, 144, 82)], float)]
    img = np.full((32, 32, 4), 255.0)
    order = [0, 1, 0, 2, 3, 0, 2, 0, 0, 2, 0, 1, 1, 0, 3, 0]
    for patch, kind in enumerate(order):
        y, x = patch // 4 * 8, patch % 4 * 8
        img[y:y + 8, x:x + 8, :3] = cloth[kind][rng.integers(0, 2, (8, 8))]
        # Латка посередині пухкіша, тому світліша.
        img[y + 2:y + 6, x + 2:x + 6, :3] *= 1.07
        img[y, x:x + 8, :3] *= 0.78
        img[y:y + 8, x, :3] *= 0.78
        for step in range(1, 8, 2):
            img[y + 1, x + step, :3] = (246, 240, 226)
            img[y + step, x + 1, :3] = (246, 240, 226)
    img[30:, :, :3] = WOOL[rng.integers(0, 4, (2, 32))]
    save(img, 'textures/entity/quilt.png')


def hush_floor():
    """Підлога Великої тиші 128x128: кола звуку, що завмерли й розірвалися, поверх молочного туману."""
    yy, xx = np.mgrid[0:128, 0:128]
    dx, dy = (xx - 63.5) / 63.5, (yy - 63.5) / 63.5
    distance, angle = np.hypot(dx, dy), np.arctan2(dy, dx)
    img = np.zeros((128, 128, 4))
    img[..., :3] = (238, 230, 212)
    img[..., 3] = 58 + 26 * np.sin(distance * 9) + rng.uniform(-8, 8, (128, 128))
    for ring in range(1, 8):
        radius = ring / 7.4
        gaps = np.sin(angle * (2 + ring % 3) + ring * 1.7) + 0.4 * np.sin(angle * 7 + ring)
        line = (np.abs(distance - radius) < 0.012) & (gaps > -0.35)
        img[line] = (92, 84, 74, 215)
        inner = (np.abs(distance - radius + 0.02) < 0.008) & (gaps > -0.1)
        img[inner] = (255, 252, 242, 190)
    img[distance > 1, 3] = 0
    save(img, 'textures/entity/hush_floor.png')


def particles():
    shapes = {'lint_0': ['........', '..##....', '.####...', '.##+##..', '..####..', '...##...', '........', '........'],
              'lint_1': ['........', '........', '...##...', '..#+#...', '..###...', '........', '........', '........']}
    for name, rows in shapes.items():
        img = np.zeros((8, 8, 4))
        for r, row in enumerate(rows):
            for c, cell in enumerate(row):
                if cell != '.':
                    img[r, c] = (*(WOOL[1] if cell == '#' else WOOL[3]), 235)
        save(img, f'textures/particle/{name}.png')


# --- Модель GeckoLib ---
def cube(origin, size, uv, **more):
    return {'origin': origin, 'size': size, 'uv': uv, **more}


def broken_word():
    """Порушене слово лицем до -Z: сувій берести замість голови, зашитий рот, у грудях дзвін без язика, руки й поділ з мотузок."""
    bones = [
        {'name': 'root', 'pivot': [0, 0, 0]},
        {'name': 'body', 'parent': 'root', 'pivot': [0, 13, 0], 'cubes': [
            cube([-4, 12, -2], [8, 13, 5], [0, 0]), cube([-4.5, 13, -2.5], [9, 1, 6], [64, 0]), cube([-4.5, 23, -2.5], [9, 1, 6], [64, 0]),
            cube([-5.5, 22, -2], [11, 3, 5], [0, 44], inflate=0.2)]},
        {'name': 'bell', 'parent': 'body', 'pivot': [0, 22, -3], 'cubes': [cube([-1.5, 19, -4], [3, 3, 2], [0, 64]), cube([-2.5, 16, -4.5], [5, 3, 3], [0, 72])]},
        {'name': 'head', 'parent': 'body', 'pivot': [0, 25, 0.5], 'cubes': [
            cube([-3.5, 25, -3], [7, 8, 7], [0, 20]), cube([-3, 27, -3.4], [6, 1, 1], [64, 30]),
            cube([-2.6, 30, -3.2], [1, 2, 1], [32, 64]), cube([1.6, 30, -3.2], [1, 2, 1], [32, 64])]},
        {'name': 'curl', 'parent': 'head', 'pivot': [-3, 33, 0], 'cubes': [cube([-3.5, 33, -2], [6, 4, 1], [0, 36]), cube([-1, 33, 1], [4, 3, 1], [0, 36])]},
    ]
    for side, x in (('left', 4.5), ('right', -6.5)):
        bones.append({'name': f'arm_{side}', 'parent': 'body', 'pivot': [x + 1, 24, 0.5], 'cubes': [
            cube([x, 16, -0.5], [2, 8, 2], [64, 10])]})
        bones.append({'name': f'hand_{side}', 'parent': f'arm_{side}', 'pivot': [x + 1, 16, 0.5], 'cubes': [
            cube([x, 8, -0.5], [2, 8, 2], [64, 10]), cube([x - 0.5, 5, -1], [3, 4, 3], [30, 0]),
            cube([x + 0.5, 2, 0], [1, 4, 1], [90, 10])]})
    for index, (x, z, length) in enumerate(((-3.5, -1.5, 11), (1.5, -1.5, 10), (-3, 1, 10), (1, 1.2, 12), (-1, 0, 9))):
        bones.append({'name': f'tail_{index}', 'parent': 'body', 'pivot': [x + 1, 13, z + 0.5], 'cubes': [cube([x, 13 - length, z], [2, length, 1], [76, 10])]})
    names = [f'tail_{i}' for i in range(5)]

    def sway(amount, seconds, lean=0):
        return {name: {'rotation': {'0.0': [lean + amount * math.sin(i), 0, amount * math.cos(i * 2)],
                                    f'{seconds / 2:.2f}': [lean - amount * math.sin(i), 0, -amount * math.cos(i * 2)],
                                    f'{seconds:.2f}': [lean + amount * math.sin(i), 0, amount * math.cos(i * 2)]}} for i, name in enumerate(names)}

    clips = {
        'broken_word.idle': {'loop': True, 'animation_length': 3, 'bones': {
            'body': {'position': {'0.0': [0, 0, 0], '1.5': [0, 1, 0], '3.0': [0, 0, 0]}, 'rotation': {'0.0': [8, 0, -2], '1.5': [10, 0, 2], '3.0': [8, 0, -2]}},
            'head': {'rotation': {'0.0': [6, 0, 8], '1.4': [4, 0, -6], '1.5': [4, 0, 12], '3.0': [6, 0, 8]}},
            'arm_left': {'rotation': {'0.0': [-6, 0, -4], '1.5': [4, 0, -8], '3.0': [-6, 0, -4]}},
            'arm_right': {'rotation': {'0.0': [4, 0, 8], '1.5': [-6, 0, 4], '3.0': [4, 0, 8]}},
            'bell': {'rotation': {'0.0': [0, 0, -6], '1.5': [0, 0, 6], '3.0': [0, 0, -6]}}, **sway(5, 3)}},
        'broken_word.drift': {'loop': True, 'animation_length': 1.2, 'bones': {
            'body': {'position': {'0.0': [0, 1, 0], '0.6': [0, 2, 0], '1.2': [0, 1, 0]}, 'rotation': {'0.0': [22, 0, -5], '0.6': [24, 0, 5], '1.2': [22, 0, -5]}},
            'head': {'rotation': {'0.0': [-14, 0, 5], '0.6': [-14, 0, -5], '1.2': [-14, 0, 5]}},
            'arm_left': {'rotation': {'0.0': [-62, 0, -8], '0.6': [-48, 0, -4], '1.2': [-62, 0, -8]}},
            'arm_right': {'rotation': {'0.0': [-48, 0, 4], '0.6': [-62, 0, 8], '1.2': [-48, 0, 4]}},
            'hand_left': {'rotation': {'0.0': [-18, 0, 0], '0.6': [12, 0, 0], '1.2': [-18, 0, 0]}},
            'hand_right': {'rotation': {'0.0': [12, 0, 0], '0.6': [-18, 0, 0], '1.2': [12, 0, 0]}},
            'bell': {'rotation': {'0.0': [-20, 0, -14], '0.6': [-20, 0, 14], '1.2': [-20, 0, -14]}}, **sway(12, 1.2, 26)}},
        'broken_word.speak': {'loop': True, 'animation_length': 2, 'bones': {
            'body': {'position': {'0.0': [0, 0, 0], '1.0': [0, 1.5, 0], '2.0': [0, 0, 0]}, 'rotation': {'0.0': [4, 0, 0]}},
            'head': {'rotation': {'0.0': [0, -6, 0], '0.5': [-8, 6, 4], '1.0': [2, -4, -4], '1.5': [-6, 5, 0], '2.0': [0, -6, 0]}},
            'arm_left': {'rotation': {'0.0': [-52, 24, 0], '1.0': [-66, 34, 0], '2.0': [-52, 24, 0]}},
            'arm_right': {'rotation': {'0.0': [-52, -24, 0], '1.0': [-66, -34, 0], '2.0': [-52, -24, 0]}},
            'hand_left': {'rotation': {'0.0': [-46, 0, 0], '1.0': [-34, 0, 0], '2.0': [-46, 0, 0]}},
            'hand_right': {'rotation': {'0.0': [-46, 0, 0], '1.0': [-34, 0, 0], '2.0': [-46, 0, 0]}},
            'bell': {'scale': {'0.0': [1, 1, 1], '1.0': [1.15, 1.15, 1.15], '2.0': [1, 1, 1]}}, **sway(4, 2)}},
        'broken_word.lash': {'animation_length': 0.5, 'bones': {
            'arm_right': {'rotation': {'0.0': [0, 0, 0], '0.12': [-150, 0, 20], '0.24': [-35, 0, -20], '0.5': [0, 0, 0]}},
            'arm_left': {'rotation': {'0.0': [0, 0, 0], '0.12': [-120, 0, -20], '0.28': [-25, 0, 16], '0.5': [0, 0, 0]}},
            'head': {'rotation': {'0.0': [0, 0, 0], '0.12': [-22, 0, 0], '0.24': [18, 0, 0], '0.5': [0, 0, 0]}}}},
        'broken_word.leave': {'loop': 'hold_on_last_frame', 'animation_length': 1.2, 'bones': {
            'root': {'position': {'0.0': [0, 0, 0], '1.2': [0, 14, 0]}, 'scale': {'0.0': [1, 1, 1], '0.7': [0.9, 1.1, 0.9], '1.2': [0, 0, 0]}},
            'arm_left': {'rotation': {'0.0': [-40, 0, 0], '0.8': [-30, 0, -110]}}, 'arm_right': {'rotation': {'0.0': [-40, 0, 0], '0.8': [-30, 0, 110]}},
            'head': {'rotation': {'0.0': [0, 0, 0], '0.8': [-35, 0, 0]}}, 'curl': {'rotation': {'0.0': [0, 0, 0], '1.0': [0, 0, 80]}}}}}
    data = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.broken_word', 'texture_width': 128, 'texture_height': 128, 'visible_bounds_width': 4,
                        'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1, 0]}, 'bones': bones}]}
    json.dump(data, open(path('geo/entity/broken_word.geo.json'), 'w'), indent=2)
    json.dump({'format_version': '1.8.0', 'animations': clips}, open(path('animations/entity/broken_word.animation.json'), 'w'), indent=2)

    img = np.zeros((128, 128, 4))
    img[0:64, 0:64] = speckle(64, 64, BARK)
    # Чорні риски берести й темні прошви від часу.
    for _ in range(110):
        x, y, length = rng.integers(0, 58), rng.integers(0, 64), rng.integers(2, 7)
        img[y, x:x + length, :3] = (62, 52, 46) if rng.random() < 0.7 else (150, 118, 86)
    img[13:18, 0:26, :3] *= 0.7
    img[31:35, 0:28, :3] *= 0.8
    img[0:7, 30:42, :3] *= 0.86
    # Обличчя: слово, яке закреслили.
    img[27:35, 7:14, :3] *= 0.94
    for step in range(5):
        img[29 + step % 2, 8 + step, :3] = (70, 58, 50)
    img[0:48, 64:128] = speckle(64, 48, ROPE)
    for y in range(48):
        for x in range(64, 128):
            if (x + y) % 4 == 0:
                img[y, x, :3] *= 0.72
    img[64:84, 0:32] = speckle(32, 20, PATINA)
    img[78:80, 0:32, :3] *= 1.2
    img[64:70, 32:44] = (255, 196, 96, 255)
    save(img, 'textures/entity/broken_word.png')


icons()
bell_mute()
footprint()
quilt()
hush_floor()
particles()
broken_word()

# --- Звуки ---
RATE = 44100


def tone(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def noise(seconds, low, high):
    n = int(RATE * seconds)
    spectrum = np.fft.rfft(rng.normal(size=n))
    f = np.fft.rfftfreq(n, 1 / RATE)
    spectrum[(f < low) | (f > high)] = 0
    wave = np.fft.irfft(spectrum, n)
    return wave / np.abs(wave).max()


def write(wave, name, peak=0.7):
    data = (wave / np.abs(wave).max() * peak * 32767).astype('<i2')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(RATE), '-ac', '1', '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', '3', path('sounds/' + name)], input=data.tobytes(), check=True)


def mixed(seconds, *parts):
    """Складає звуки з різним початком: (хвиля, початок у секундах, гучність)."""
    out = np.zeros(int(RATE * seconds))
    for wave, start, gain in parts:
        at = int(RATE * start)
        piece = wave[:max(0, len(out) - at)]
        out[at:at + len(piece)] += piece * gain
    return out


def tick(freq, seconds=0.09):
    """Клац анкера: дуже короткий дзенькіт із сухим поштовхом."""
    t = tone(seconds)
    return (np.sin(2 * np.pi * freq * t) + 0.6 * np.sin(2 * np.pi * freq * 2.3 * t)) * np.exp(-t * 70) + 0.7 * noise(seconds, 1500, 8000) * np.exp(-t * 160)


def bell(freq, seconds, decay):
    t = tone(seconds)
    return sum(a * np.sin(2 * np.pi * freq * k * t) * np.exp(-decay * d * t) for k, a, d in
               ((0.5, 0.5, 0.6), (1, 1, 1), (1.19, 0.5, 1.4), (1.5, 0.35, 1.8), (2, 0.6, 2.2), (2.74, 0.3, 3.4), (4.1, 0.15, 5)))


def thump(freq, seconds=0.5, decay=14):
    t = tone(seconds)
    return np.sin(2 * np.pi * (freq * t + freq * 0.12 * (1 - np.exp(-t * 30)))) * np.exp(-decay * t) + 0.4 * noise(seconds, 200, 2400) * np.exp(-t * 60)


def shape(wave, points, values):
    return wave * np.interp(np.arange(len(wave)) / RATE, points, values)


def crackle(seconds, count, low=1800, high=5200):
    """Лід тріщить: багато коротких клацань урозкид."""
    parts = [(tick(float(f), 0.06), float(s), float(g)) for f, s, g in zip(rng.uniform(low, high, count), rng.uniform(0, seconds - 0.07, count), rng.uniform(0.3, 1, count))]
    return mixed(seconds, *parts)


def wind(seconds, low, high, gusts):
    n = int(RATE * seconds)
    swell = np.interp(np.arange(n), np.linspace(0, n, len(gusts)), gusts)
    return noise(seconds, low, high) * swell


def glassy(freq, seconds, decay=5):
    """Крижаний дзенькіт: високі негармонійні тони."""
    t = tone(seconds)
    return sum(a * np.sin(2 * np.pi * freq * k * t) * np.exp(-decay * d * t) for k, a, d in ((1, 1, 1), (2.32, 0.6, 1.5), (3.85, 0.4, 2.2), (5.9, 0.2, 3)))


def clang(freq, seconds, decay=4):
    """Удар по залізу: густі негармонійні тони з шорстким початком."""
    t = tone(seconds)
    wave = sum(a * np.sin(2 * np.pi * freq * k * t + p) * np.exp(-decay * d * t) for k, a, d, p in
               ((1, 1, 1, 0), (1.47, 0.8, 1.2, 1), (2.09, 0.7, 1.5, 2), (2.56, 0.5, 1.9, 0.5), (3.93, 0.35, 2.8, 1.5), (5.4, 0.2, 4, 0)))
    return wave + 0.8 * noise(seconds, 800, 7000) * np.exp(-t * 45)


def groan(seconds, start, end):
    """Скрип старого металу під вагою."""
    t = tone(seconds)
    phase = np.cumsum(np.interp(t, [0, seconds], [start, end]) * (1 + 0.03 * np.sin(2 * np.pi * 7 * t))) / RATE
    rasp = 0.55 + 0.45 * np.sign(np.sin(2 * np.pi * 31 * t))
    return sum(np.sin(2 * np.pi * phase * k) / k for k in range(1, 7)) * rasp * np.sin(np.pi * t / seconds) ** 0.6


def motor(seconds, freq):
    t = tone(seconds)
    return sum(np.sin(2 * np.pi * freq * k * t + k) / k for k in range(1, 8)) * (0.75 + 0.25 * np.sin(2 * np.pi * 9 * t))


def creak(seconds, start, end):
    """Мотузка скрипить під натягом: шорсткі уривчасті клацання."""
    t = tone(seconds)
    phase = np.cumsum(np.interp(t, [0, seconds], [start, end])) / RATE
    return np.sign(np.sin(2 * np.pi * phase)) * noise(seconds, 300, 2600) * np.sin(np.pi * t / seconds)


def whisper(seconds, syllables):
    """Нерозбірливий шепіт: шум із формантами, що змінюються на кожному складі."""
    parts = []
    for i in range(syllables):
        low = rng.uniform(500, 1400)
        piece = noise(seconds / syllables * 1.3, low, low * 2.4) * np.sin(np.pi * np.linspace(0, 1, int(RATE * (seconds / syllables * 1.3)))) ** 1.5
        parts.append((piece, i * seconds / syllables * 0.96, rng.uniform(0.5, 1)))
    return mixed(seconds, *parts)


def soft(freq, seconds, decay):
    """Удар крізь вату: лише низ, без дзенькоту."""
    t = tone(seconds)
    return (np.sin(2 * np.pi * freq * t) + 0.4 * np.sin(2 * np.pi * freq * 1.5 * t)) * np.exp(-decay * t) + 0.3 * noise(seconds, 60, 500) * np.exp(-t * decay * 2)


write(mixed(2.0, (creak(0.7, 26, 60), 0, 0.7), (thump(130, 0.4), 0.62, 0.6), (bell(261.63, 1.4, 2.2), 0.62, 0.7), (bell(392, 1.2, 2.6), 0.7, 0.3)), 'vow/swear.ogg', 0.6)
write(mixed(0.9, (creak(0.55, 70, 30), 0, 0.8), (tick(520, 0.12), 0.5, 1), (noise(0.25, 900, 5000) * np.exp(-tone(0.25) * 18), 0.5, 0.7)), 'vow/fray.ogg', 0.6)
write(mixed(2.6, (tick(300, 0.2), 0, 1), (noise(0.4, 500, 5000) * np.exp(-tone(0.4) * 9), 0, 0.8), (bell(98, 2.4, 1.2), 0.05, 1), (bell(103.8, 2.4, 1.3), 0.05, 0.8), (thump(44, 1.0, 5), 0.02, 0.9)), 'vow/break.ogg', 0.8)
write(mixed(2.4, *[(bell(f, 1.8, 1.8), s, 0.6) for f, s in ((329.63, 0), (415.3, 0.16), (493.88, 0.32), (659.25, 0.5))]), 'vow/kept.ogg', 0.6)
write(mixed(2.6, (wind(2.4, 80, 700, [0, 0.4, 1, 0.3, 0]), 0, 0.9), (creak(1.6, 18, 44), 0.5, 0.5), (whisper(1.8, 9), 0.6, 0.6), (bell(77.8, 2.0, 1.6), 0.4, 0.6)), 'word/rise.ogg', 0.7)
write(mixed(1.6, (whisper(1.5, 8), 0, 1), (wind(1.5, 150, 600, [0, 0.6, 0.4, 0]), 0, 0.3)), 'word/whisper.ogg', 0.45)
write(mixed(3.0, (whisper(1.2, 5), 0, 0.4), (bell(220, 2.6, 1.2), 0.3, 0.7), (bell(277.18, 2.4, 1.3), 0.45, 0.5), (bell(329.63, 2.2, 1.4), 0.6, 0.5), (wind(2.6, 900, 4000, [0, 0.5, 0.3, 0]), 0.3, 0.25)), 'word/rest.ogg', 0.6)
write(mixed(3.0, (bell(196, 0.9, 5), 0, 0.8), (soft(98, 1.4, 4), 0.35, 1), (soft(82.4, 1.6, 4), 0.95, 0.8), (soft(65.4, 1.6, 4), 1.6, 0.6), (noise(1.6, 100, 700) * np.linspace(1, 0, int(RATE * 1.6)), 0.2, 0.25)), 'voiceless/vow.ogg', 0.65)
write(mixed(0.7, (soft(120, 0.6, 12), 0, 1), (noise(0.2, 300, 1600) * np.exp(-tone(0.2) * 22), 0, 0.5)), 'voiceless/catch.ogg', 0.6)
write(mixed(0.6, (noise(0.5, 200, 1500) * np.exp(-tone(0.5) * 9), 0, 1), (soft(90, 0.4, 14), 0, 0.6)), 'voiceless/wool.ogg', 0.45)
write(mixed(0.35, (thump(105, 0.25, 26), 0, 0.9), (noise(0.18, 500, 2500) * np.exp(-tone(0.18) * 24), 0.02, 0.6)), 'voiceless/step.ogg', 0.6)
write(mixed(1.3, *[(noise(0.3, 150, 1300) * np.sin(np.pi * np.linspace(0, 1, int(RATE * 0.3))), 0.1 * i, 0.7) for i in range(8)], (soft(70, 0.6, 8), 0.7, 0.7)), 'voiceless/drape.ogg', 0.5)
write(mixed(0.6, (wind(0.55, 250, 1800, [0, 1, 0.3, 0]), 0, 1), (soft(140, 0.25, 20), 0.3, 0.4)), 'voiceless/slip.ogg', 0.4)
write(mixed(2.2, (bell(174.6, 0.7, 7), 0, 0.7), (soft(58, 1.8, 2.4), 0.1, 1), (noise(2.0, 60, 400) * np.linspace(1, 0, RATE * 2) ** 2, 0.1, 0.4)), 'voiceless/hush.ogg', 0.6)
write(mixed(2.8, (shape(noise(0.4, 200, 3000), [0, 0.36, 0.4], [0, 1, 0]), 0, 0.5), (thump(42, 1.4, 3.4), 0.36, 1.3), (bell(110, 2.3, 1.4), 0.36, 0.9), (bell(146.8, 2.0, 1.8), 0.4, 0.6), (bell(233.1, 1.6, 2.4), 0.46, 0.4), (noise(1.0, 200, 5000) * np.exp(-tone(1.0) * 5), 0.36, 0.7)), 'voiceless/return.ogg', 0.85)
