"""Створює текстури та звуки Інеєвого й Іржавого ладів.
Старих файлів не чіпає. Потрібні numpy, Pillow та ffmpeg. Запуск з кореня: python3 tools/generate_rime_rust.py"""
import math
import os
import subprocess

import numpy as np
from PIL import Image

ROOT = 'src/main/resources/assets/bellwardens/'
rng = np.random.default_rng(73)
RUST = np.array([(176, 98, 52), (150, 80, 44), (126, 66, 40), (196, 116, 60)], float)
STEEL = np.array([(196, 198, 200), (178, 180, 184), (160, 162, 168)], float)
ICE = np.array([(214, 238, 248), (188, 224, 242), (164, 208, 234), (232, 247, 252)], float)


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
COLORS = {'w': (246, 252, 255), 'i': (170, 216, 240), 'I': (104, 158, 200), 'b': (146, 106, 72), 'B': (102, 72, 50), 's': (190, 194, 198),
          'S': (138, 142, 150), 'k': (48, 44, 46), 'r': (214, 72, 58), 'R': (158, 44, 42), 'y': (242, 196, 100), 'Y': (190, 140, 58),
          'o': (200, 112, 58), 'O': (138, 74, 42)}
ICONS = {
    'gui/ability/fern': [
        '.......w........', '......wiw.......', '...w...i...w....', '...iw..i..wi....',
        '....iw.i.wi.....', '.....i.i.i......', '.w....iii....w..', '.iw....i....wi..',
        '..iw...i...wi...', '...ii..i..ii....', '.....iiiii......', '.......i........',
        '.w.....i.....w..', '.iiw...i...wii..', '...iiiiiiiii....', '.......I........',
    ],
    'gui/ability/eaves': [
        '.......ww.......', '.....wwwwww.....', '...wwwwwwwwww...', '.wwwwwwwwwwwwww.',
        'wwbbbbbbbbbbbbww', 'bBBBBBBBBBBBBBBb', '.ii.ii.iii.ii.i.', '.iI.iI.iwI.iI.i.',
        '.iI.iI.iwI.iI.i.', '.i..iI.iwI.iI...', '.i...I.iwI..I...', '.....I..wI..I...',
        '........i.......', '........i.......', '................', '........i.......',
    ],
    'gui/ability/hoarfrost': [
        '.............wii', '............wiis', '...........wiis.', '..i.......wiis..',
        '.iwi.....wiis...', '..i.....wiis....', '.......wiis..i..', '......wiis..iwi.',
        '.i...wiis....i..', '.bb.wiis........', '..bbiis...i.....', '...bbs...iwi....',
        '..kkbb....i.....', '.kk..bb.........', 'kk....b.........', 'k...............',
    ],
    'gui/ability/blizzard': [
        '................', '...wwwwwwww.....', '..w........ww...', '............ww..',
        '.iiiiiiiii..ww..', 'i.........iww...', '..wwwwwwwwww....', '.w.........i....',
        '...iiiiiiii.....', '.ii.......i.w...', 'i....wwww..iw...', '...ww....w.iw...',
        '..w..iii..ww....', '....i...i.......', '.....i..........', '................',
    ],
    'gui/ability/icebreaker': [
        '.......w........', '.......wi.......', '..w....wi....w..', '..wi..wwiI...wi.',
        '..wi..wwiI..wwi.', '..wwi.wwiI..wiI.', '.wwiI.wwiI..wiI.', '.wwiIwwwiiI.wiI.',
        '.wwiIwwwiiIwwiiI', 'wwwiIwwwiiIwwiiI', 'wwwiiwwwiiIwwiiI', 'wwwiiwwwiiiwwiiI',
        'IwwiIIwwiiIIwiII', '.IIIIIIIIIIIIII.', '..I...II..I..I..', '................',
    ],
    'gui/ability/magnet': [
        '....rrrrrr......', '..rrrrrrrrrr....', '.rrrrrrrrrRrr...', '.rrrrRRRRrRRr...',
        'rrrr......RRRr..', 'rrr........RRr..', 'rrr........RRr..', 'rrr........RRr..',
        'rrr........RRr..', 'rrr........RRr..', 'www........wws..', 'wws........sss..',
        'wws........sss..', '................', '.y...y..y...y...', '...y......y.....',
    ],
    'gui/ability/beam': [
        '................', '...s........s...', '...S........S...', '...s........s...',
        'oooooooooooooooo', 'oyyyyyyyyyyyyyyo', 'OOOOOOOOOOOOOOOO', '..oooooooooooo..',
        '..ooOoooooOooo..', '..oOOOoooOOooo..', '..oooooooooooo..', 'oooooooooooooooo',
        'oyyyyyyyyyyyyyyo', 'OOOOOOOOOOOOOOOO', '................', '.k..kk..k..kk...',
    ],
    'gui/ability/corrosion': [
        '..ssssssssss....', '.sSSSSSSSSSSs...', '.sSwwSSSSSoSs...', '.sSwSSSSSooOs...',
        '.sSSSSSSoooOs...', '.sSSSSoooOOOs...', '.sSSSSooOO.Os...', '..sSSoooO..O....',
        '..sSooOO..o.....', '...soOO..oO..o..', '...sOO.o........', '....O....o..O...',
        '......o.....o...', '...o....O.......', '......o....o....', '................',
    ],
    'gui/ability/conveyor': [
        '................', '......oooooo....', '......owwwwo....', '......owoowo....',
        '......owwwwo....', '......oooooo....', '................', '.ssssssssssssss.',
        'sSyySSyySSyySSys', '.ssssssssssssss.', 'sS..SssS..SssS.s', 's.kk.ss.kk.ss.ks',
        'sS..SssS..SssS.s', '.ssssssssssssss.', '..k..........k..', '..k..........k..',
    ],
    'gui/ability/crane': [
        'oooooooooooooooo', 'O.oO.oO.oO.oO.oO', 'oooooooooooooooo', '.......s........',
        '.......S........', '.......s........', '.......S........', '......ooo.......',
        '......oOo.......', '.......s........', '.......ss.......', '........ss......',
        '...s.....s......', '...ss...ss......', '....sssss.......', '.....sss........',
    ],
    'mob_effect/chilled': [
        '.......i........', '.....i.i.i......', '......iii.......', '..i....i....i...',
        '.ii....i....ii..', '..iii..i..iii...', '....iiiiiii.....', '......iwi.......',
        '....iiiiiii.....', '..iii..i..iii...', '.ii....i....ii..', '..i....i....i...',
        '......iii.......', '.....i.i.i......', '.......i........', '................',
    ],
    'mob_effect/scrap': [
        '................', '......oooo......', '.....oOkkOo.....', '.....oO..Oo.....',
        '......oooo......', '.......OO.......', '..ss...oo.......', '.sSSs..OO..yyy..',
        'ssSSSs.oo.yYYy..', 'sS..Ss.OO.yYyy..', 'sS..Ss....yyy...', 'ssSSs..kk.......',
        '.sss..kssk......', '......kssk..oo..', '.......kk..oOo..', '................',
    ],
}


def icons():
    effects = {'mob_effect/chilled': 'chilled', 'gui/ability/hoarfrost': 'hoarfrost', 'mob_effect/scrap': 'scrap', 'gui/ability/corrosion': 'corroded'}
    for name, rows in ICONS.items():
        img = np.zeros((16, 16, 4))
        assert len(rows) == 16, name
        for r, row in enumerate(rows):
            assert len(row) == 16, (name, r, len(row))
            for c, cell in enumerate(row):
                if cell != '.':
                    img[r, c] = (*COLORS[cell], 255)
        if name.startswith('gui/'):
            save(img, f'textures/{name}.png')
        if name in effects:
            padded = np.zeros((18, 18, 4))
            padded[1:17, 1:17] = img
            save(padded, f'textures/mob_effect/{effects[name]}.png')


def frost_fern():
    """Морозний листок 64x64, що росте знизу догори: стебло, бічні пера й дрібні голочки на них."""
    img = np.zeros((64, 64, 4))

    def dot(x, y, strength):
        column, row = int(round(x)), int(round(y))
        if 0 <= column < 64 and 0 <= row < 64:
            shade = ICE[rng.integers(0, 4)] if strength < 0.95 else ICE[3]
            if img[row, column, 3] < 255 * strength:
                img[row, column] = (*shade, 255 * strength)

    def needle(x, y, angle, length, depth):
        steps = int(length * 2)
        for s in range(steps):
            t = s / max(1, steps)
            bend = angle + 0.35 * t * (1 if math.cos(angle) > 0 else -1) * (depth > 0)
            px, py = x + math.cos(bend) * s / 2, y - math.sin(bend) * s / 2
            dot(px, py, 1 - 0.55 * t if depth else 1)
            if depth < 2 and s % (15 if depth == 0 else 7) == 4:
                reach = length * 0.52 * (1 - t) ** 0.7 * min(1, 0.45 + t * 4) if depth == 0 else (length - s / 2) * 0.36
                for side in (-1, 1):
                    if reach > 1.2:
                        needle(px, py, bend + side * (0.95 if depth == 0 else 0.85), reach, depth + 1)

    needle(31.5, 62, math.pi / 2, 58, 0)
    # Легка паморозь довкола листка, щоб він не висів у повітрі.
    for y in range(64):
        for x in range(64):
            distance = math.hypot(x - 31.5, y - 33) / 31
            if img[y, x, 3] == 0 and distance < 1 and rng.random() < 0.34 * (1 - distance):
                img[y, x] = (*ICE[rng.integers(0, 4)], 120 * (1 - distance) + 30)
    save(img, 'textures/entity/frost_fern.png')


def ice():
    img = speckle(32, 32, ICE)
    for start in (3, 11, 20, 27):
        for y in range(32):
            x = (start + y // 3) % 32
            img[y, x, :3] = (246, 253, 255)
            img[y, (x + 1) % 32, :3] = (142, 192, 224)
    img[:, :, :3] *= np.linspace(1.04, 0.86, 32)[:, None, None]
    save(img, 'textures/entity/ice.png')


def iron():
    """Світла сталь без кольору: її тонує код, від червоного магніта до темної стрічки."""
    img = speckle(32, 32, STEEL * 1.18)
    img[:2, :, :3] *= 1.08
    img[-2:, :, :3] *= 0.72
    img[:, :1, :3] *= 1.05
    img[:, -1:, :3] *= 0.76
    for _ in range(9):
        x, y = rng.integers(2, 26, 2)
        img[y, x:x + int(rng.integers(2, 6)), :3] *= 0.86
    save(img, 'textures/entity/iron.png')


def rusted():
    """Іржава сталь: плями ростуть від країв, по кутах заклепки, посередині насічки дзвонарів."""
    img = speckle(32, 32, STEEL * 0.78)
    field = np.zeros((32, 32))
    for _ in range(16):
        cx, cy, radius = rng.uniform(0, 32), rng.uniform(0, 32), rng.uniform(3, 8)
        yy, xx = np.mgrid[0:32, 0:32]
        field += np.exp(-((xx - cx) ** 2 + (yy - cy) ** 2) / radius ** 2)
    mask = field + rng.uniform(-0.2, 0.2, (32, 32)) > 1.15
    img[mask, :3] = RUST[rng.integers(0, 4, mask.sum())]
    edge = (field > 0.9) & ~mask
    img[edge, :3] = RUST[2] * 0.85
    img[:2, :, :3] *= 1.12
    img[-2:, :, :3] *= 0.7
    img[:, -1:, :3] *= 0.76
    for x in (3, 27):
        for y in (3, 27):
            img[y:y + 2, x:x + 2, :3] = (210, 206, 200)
            img[y + 1, x + 1, :3] = (92, 74, 64)
    save(img, 'textures/entity/rusted.png')


def particles():
    shapes = {
        'flake_0': (['...#....', '.#.#.#..', '..###...', '###+###.', '..###...', '.#.#.#..', '...#....', '........'], {'#': (198, 230, 246), '+': (255, 255, 255)}),
        'flake_1': (['........', '...#....', '..#+#...', '.#+++#..', '..#+#...', '...#....', '........', '........'], {'#': (170, 214, 240), '+': (244, 252, 255)}),
        'rust_0': (['........', '..##....', '.##+#...', '.#++##..', '..#+##..', '...##...', '........', '........'], {'#': (166, 88, 46), '+': (214, 128, 66)}),
        'rust_1': (['........', '........', '...##...', '..#+#...', '..##....', '........', '........', '........'], {'#': (142, 74, 42), '+': (200, 112, 58)}),
    }
    for name, (rows, colors) in shapes.items():
        img = np.zeros((8, 8, 4))
        for r, row in enumerate(rows):
            for c, cell in enumerate(row):
                if cell in colors:
                    img[r, c] = (*colors[cell], 255)
        save(img, f'textures/particle/{name}.png')


icons()
frost_fern()
ice()
iron()
rusted()
particles()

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


write(mixed(1.2, (crackle(1.0, 46), 0, 0.9), (glassy(1318.5, 1.0), 0.05, 0.3), (glassy(1760, 0.9), 0.25, 0.25), (wind(1.1, 500, 3000, [0, 1, 0.4, 0]), 0, 0.35)), 'rime/fern.ogg', 0.6)
write(mixed(1.2, (thump(110, 0.5), 0, 0.8), (noise(0.6, 200, 1400) * np.exp(-tone(0.6) * 7), 0.03, 0.7), *[(glassy(1500 + 170 * i, 0.6, 8), 0.12 + 0.07 * i, 0.25) for i in range(7)]), 'rime/eaves.ogg', 0.6)
write(mixed(0.7, (glassy(2093, 0.6, 8), 0, 0.8), (crackle(0.4, 16, 2500, 6500), 0, 1), (thump(190, 0.25, 26), 0, 0.5)), 'rime/icicle.ogg', 0.6)
write(mixed(1.4, (wind(1.0, 900, 5000, [0, 1, 0.5, 0]), 0, 0.8), (crackle(0.9, 26), 0.35, 0.5), (glassy(987.77, 1.0), 0.4, 0.35)), 'rime/hoar.ogg', 0.55)
write(mixed(3.0, (wind(3.0, 200, 1600, [0, 0.8, 0.5, 1, 0.6, 0.9, 0]), 0, 1), (wind(3.0, 1800, 6000, [0, 0.4, 1, 0.3, 0.8, 0.3, 0]), 0, 0.35)), 'rime/blizzard.ogg', 0.65)
write(mixed(1.8, (thump(58, 0.9, 6), 0, 1), (crackle(0.7, 60, 1200, 6000), 0, 1.1), *[(glassy(f, 1.2, 4), s, 0.35) for f, s in ((783.99, 0.02), (1174.66, 0.08), (1567.98, 0.15), (2349.3, 0.22))]), 'rime/shatter.ogg', 0.8)
write(mixed(1.1, (shape(motor(1.0, 96), [0, 0.2, 1.0], [0, 1, 0]), 0, 0.6), (clang(523.25, 0.9, 6), 0, 0.5), (wind(0.7, 300, 1500, [0, 1, 0]), 0, 0.5)), 'rust/magnet.ogg', 0.6)
write(mixed(0.8, (clang(392, 0.8, 7), 0, 1), (thump(150, 0.3, 20), 0, 0.5)), 'rust/clank.ogg', 0.6)
write(mixed(2.0, (clang(110, 2.0, 2.4), 0, 1), (clang(164.81, 1.4, 4), 0.015, 0.5), (thump(46, 1.0, 5), 0, 1.1), (clang(131, 0.9, 7), 0.2, 0.35)), 'rust/beam.ogg', 0.85)
write(mixed(1.2, (noise(1.1, 1500, 7000) * np.interp(tone(1.1), [0, 0.12, 0.5, 1.1], [0, 1, 0.5, 0]) * rng.uniform(0.3, 1, int(RATE * 1.1)), 0, 1), (crackle(0.9, 34, 700, 2200), 0.1, 0.5)), 'rust/corrode.ogg', 0.5)
write(mixed(2.2, (shape(motor(2.2, 62), [0, 0.3, 1.8, 2.2], [0, 1, 0.8, 0]), 0, 0.8), *[(tick(420 + 60 * (i % 2), 0.12), 0.2 + 0.14 * i, 0.5) for i in range(13)], (clang(220, 0.6, 9), 0, 0.5)), 'rust/belt.ogg', 0.6)
write(mixed(1.6, *[(tick(640 + 40 * (i % 3), 0.1), 0.06 * i, 0.6) for i in range(16)], (groan(1.3, 120, 82), 0.2, 0.55), (clang(330, 0.6, 9), 1.0, 0.3)), 'rust/crane.ogg', 0.6)
write(mixed(3.6, (wind(3.6, 120, 900, [0, 0.3, 0.6, 1, 0.9, 0]), 0, 1), (shape(noise(3.6, 2500, 7000), [0, 3.2, 3.6], [0, 0.3, 0]), 0, 0.5), *[(tick(900, 0.1), s, 0.4) for s in (0.4, 0.55, 1.3, 1.42, 2.2, 2.3, 2.42)]), 'expanse/night_warn.ogg', 0.6)
write(mixed(3.4, (bell(73.42, 3.4, 1), 0, 0.9), (thump(40, 1.4, 3.4), 0, 1), (wind(2.6, 300, 4000, [1, 0.8, 0.3, 0]), 0, 0.8), (crackle(1.6, 60), 0.1, 0.5), (glassy(1046.5, 1.8, 2.4), 0.1, 0.2)), 'expanse/night_fall.ogg', 0.8)
write(mixed(3.0, *[(shape(motor(0.55, 220), [0, 0.05, 0.45, 0.55], [0, 1, 1, 0]), s, 0.6) for s in (0, 0.9, 1.8)], (shape(motor(3.0, 48), [0, 2.6, 3.0], [0.1, 1, 0]), 0, 0.7), (groan(1.2, 70, 110), 1.6, 0.4)), 'expanse/yard_warn.ogg', 0.6)
write(mixed(3.2, (thump(38, 1.4, 3.4), 0, 1.2), (clang(82.4, 3.0, 1.7), 0, 1), (clang(123.5, 2.0, 3), 0.03, 0.6), (shape(motor(1.4, 55), [0, 0.1, 1.4], [0, 1, 0]), 0, 0.6), (noise(1.0, 400, 3000) * np.exp(-tone(1.0) * 4), 0.02, 0.5)), 'expanse/yard_strike.ogg', 0.85)


def ambience(name, length, base, events):
    """Тло без шва: хвости звуків переходять на початок."""
    n = RATE * length
    mix = base(np.arange(n) / RATE, length)
    for wave, start, gain in events:
        np.add.at(mix, (int(start * RATE) + np.arange(len(wave))) % n, wave * gain)
    write(mix, name, 0.42)


t = tone(24)
swell = 0.55 + 0.25 * np.sin(2 * np.pi * t * 2 / 24) + 0.2 * np.sin(2 * np.pi * t * 5 / 24 + 1)
ambience('expanse/night_ambient.ogg', 24, lambda _, length: 0.5 * noise(length, 100, 700) * swell + 0.1 * noise(length, 2500, 6000) * (1 - swell),
         [(glassy(float(f), 2.5, 2), float(s), 0.05) for f, s in zip(rng.choice([880, 987.77, 1174.66, 1318.5], 8), rng.uniform(0, 23, 8))]
         + [(crackle(0.6, 8), s, 0.12) for s in (3, 9.4, 16.2)] + [(bell(f, 4, 1.2), s, 0.09) for f, s in ((146.83, 6), (130.81, 18))])
ambience('expanse/yard_ambient.ogg', 24, lambda t, length: 0.22 * noise(length, 40, 260) + 0.16 * sum(np.sin(2 * np.pi * f * t + f) for f in (48, 49, 72, 96)) * (0.7 + 0.3 * np.sin(2 * np.pi * t * 4 / 24)),
         [(groan(2.2, a, b), s, 0.07) for a, b, s in ((90, 70, 2), (64, 88, 10), (110, 78, 17.5))]
         + [(clang(float(f), 1.4, 5), float(s), 0.09) for f, s in zip(rng.uniform(160, 420, 9), rng.uniform(0, 23, 9))]
         + [(tick(500, 0.12), s * 1.5, 0.08) for s in range(16)])
