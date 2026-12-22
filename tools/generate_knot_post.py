"""Створює текстури, модель скриньки й звуки Вузлярського та Поштового ладів.
Старих файлів не чіпає. Потрібні numpy, Pillow та ffmpeg. Запуск з кореня: python3 tools/generate_knot_post.py"""
import json
import os
import subprocess

import numpy as np
from PIL import Image, ImageDraw

ROOT = 'src/main/resources/assets/bellwardens/'
rng = np.random.default_rng(77)
PATINA = np.array([(134, 190, 168), (104, 164, 146), (84, 142, 126), (62, 112, 102)], float)
PAPER = np.array([(240, 230, 206), (230, 217, 188), (216, 200, 168)], float)
KRAFT = np.array([(196, 154, 104), (182, 140, 92), (166, 124, 80)], float)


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
COLORS = {'r': (208, 92, 102), 'R': (150, 50, 62), 'w': (244, 232, 210), 'W': (206, 186, 154), 'k': (122, 70, 44),
          'm': (134, 190, 168), 'M': (76, 130, 116), 'a': (240, 176, 78), 'b': (112, 146, 206), 'B': (66, 92, 150), 'c': (190, 144, 96)}
ICONS = {
    'gui/ability/lasso': ['....rrrrrr......', '..rrr....rrr....', '.rr........rr...', '.r..........r...', '.r..........r...', '.rr........rr...',
                          '..rrr....rrR....', '....rrrrrraa....', '..........aa....', '...........R....', '...........rR...', '............r...',
                          '...........rR...', '.........rrR....', '......rrrR......', '...rrrR.........'],
    'gui/ability/trip_line': ['................', '................', '...........aa...', '..........aa....', '.a....a.........', '..a..a..........',
                              '.kk..........kk.', '.kk..........kk.', '.rrr........rrr.', '.rrrrrrrrrrrrrr.', '.kkRRrrrrrrRRkk.', '.kk..RRRRRR..kk.',
                              '.kk..........kk.', '.kk..........kk.', 'mmmmmmmmmmmmmmmm', '.M..M...M..M..M.'],
    'gui/ability/swing': ['mmmmmmmmmmmmmmmm', 'MMMMMMMMaaMMMMMM', '.......a..a.....', '........aa......', '........rR......', '.......rR.......',
                          '......rR........', '......rR........', '.....rR.........', '....rR..........', '....rR.......a..', '...wwR......aaa.',
                          '..wwww.....a.a.a', '...ww........a..', '............a...', '.....aaaaaaa....'],
    'gui/ability/net': ['.r..............', '.rr...r...r.....', '..rrrrrrrrrrr...', '...r.r.r.r.rrr..', '...rr.r.r.r.rr..', '..rr.r.r.r.r.r..',
                        '..r.r.r.r.r.rrr.', '..rr.r.r.r.r.rr.', '.rr.r.r.r.r.r.r.', '.r.r.r.r.r.r.rr.', '.rr.r.r.r.r.r.r.', '.r.r.r.r.r.r.rrr',
                        'rrrrrrrrrrrrrrrr', 'a..a..a..a..a..a', 'aa.aa.aa.aa.aa.a', '................'],
    'gui/ability/cinch': ['................', '................', '.....rrr..rrr...', '....rr.rrrr.rr..', '....r...rr...r..', '....rr.rRRr.rr..',
                          'rrr..rrrRRrrr...', '..rrrrrRaaRrrrrr', '....RRrRaaRrRR..', '..rrrrrrRRrrrrrr', 'rrR..rrrRRrr..RR', '....rr.rrrr.rr..',
                          '....r...rr...r..', '....rr.rrrr.rr..', '.....rrr..rrr...', '................'],
    'gui/ability/letters': ['......wwwwwwwww.', '......wW.....Ww.', '......w.W...W.w.', '..wwwwwwwWaW..w.', '..wW.....Wa...w.', '..w.W...W.w...w.',
                            'wwwwwwwWaWwwwww.', 'wW.....Wa.w.....', 'w.W...W.w.w.....', 'w..WaaW.wWw.....', 'w..aaaa.ww......', 'w..aaaa.w.......',
                            'w...aa..w.......', 'wwwwwwwww.......', '.........b.b.b..', '........b.b.b...'],
    'gui/ability/mailbox': ['....bbbbbbbb....', '...bbbbbbbbbb...', '..bbbbbbbbbbBB.a', '..bbbbbbbbbbBBaa', '..bkkkkkkkkbBBa.', '..bbbbbbbbbbBB..',
                            '..bbwwwwwwbbBB..', '..bbwWaaWwbbBB..', '..bbwwwwwwbbBB..', '..bbbbbbbbbbBB..', '..BBBBBBBBBBBB..', '......kkkk......',
                            '......kkkk......', '......kkkk......', '......kkkk......', '....mmmmmmmm....'],
    'gui/ability/tube': ['................', 'mmmm............', 'MMMMmm..........', '....MMm.........', 'mmm...Mm........', 'MMMm...Mm.......',
                         '...Mm...m.......', '....m...Mm......', '....m..aaaa.....', '....m.awwwba....', '......awwwba....', '......awwwba....',
                         '......abbbBa....', '.......aaaa.....', '........a.......', '......a...a.....'],
    'gui/ability/parcel': ['.......r..r.....', '......r.rr.r....', '.......rrrr.....', '..cccccc rrcccc.'.replace(' ', 'c'), '.ccccccrrcccccc.', '.cccccc rrccccck'.replace(' ', 'c'),
                           '.ccccccrrccccckk', '.rrrrrrrrrrrrrRk', '.RRRRRRrrRRRRRRk', '.ccccccrrccccckk', '.cwwwccrrccccckk', '.cwbwccrrccccckk',
                           '.cwwwccrrccccckk', '.ccccccrrcccckk.', '..kkkkkRRkkkkk..', '................'],
    'gui/ability/forwarding': ['................', '..wwwwwwwwwwww..', '..wW........Ww..', '..w.W......W.w..', '..w..W....W..w..', '..w...WaaW...w..',
                               '..w...aaaa...w..', '..w....aa....w..', '..wwwwwwwwwwww..', '................', '.....b..........', '....bb......b...',
                               '...bbbbbbb..bb..', '....bb..bbbbbbb.', '.....b......bb..', '............b...'],
    'mob_effect/tangled': ['......mmmm......', '.....mmmmmm.....', '.....mmmmmm.....', '......mmmm......', '..rrrrrrrrrrrr..', '...mmmmmmmmmm...',
                           '..rrrrrrrrrrRr..', '...m.mmmmmm.m...', '..RrrrrrrrrrrR..', '.....mmmmmm.....', '....rrrrrrrr....', '.....mm..mm.....',
                           '.....mm..mm.....', '....rrrrrrrr....', '....mm....mm....', '................'],
}


def icons():
    for name, rows in ICONS.items():
        img = np.zeros((16, 16, 4))
        for r, row in enumerate(rows):
            assert len(row) == 16, (name, r, len(row))
            for c, cell in enumerate(row):
                if cell in COLORS:
                    img[r, c] = (*COLORS[cell], 255)
        if name.startswith('gui/'):
            save(img, f'textures/{name}.png')
        effect = {'gui/ability/forwarding': 'forwarding', 'mob_effect/tangled': 'tangled'}.get(name)
        if effect:
            padded = np.zeros((18, 18, 4))
            padded[1:17, 1:17] = img
            save(padded, f'textures/mob_effect/{effect}.png')


def rope():
    """Одна грань мотузки: навскісні пасма, червоні з бурштиновою жилкою. Повторюється вздовж."""
    img = np.zeros((16, 8, 4))
    shades = [(196, 78, 88), (168, 58, 70), (128, 40, 52), (184, 68, 78)]
    for y in range(16):
        for x in range(8):
            band = (y + x) % 8
            img[y, x] = (*shades[band // 2], 255)
            if band == 0:
                img[y, x, :3] = (232, 172, 104)
    save(img, 'textures/entity/rope.png')


def stamp():
    """Марка 32x32: зубчастий край, дзвін і хвилі погашення."""
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle((2, 2, 29, 29), fill=(244, 234, 210, 255))
    for i in range(3, 30, 4):
        for box in ((i, 1, i + 1, 2), (i, 29, i + 1, 30), (1, i, 2, i + 1), (29, i, 30, i + 1)):
            d.rectangle(box, fill=(0, 0, 0, 0))
    d.rectangle((5, 5, 26, 26), fill=(70, 100, 160, 255), outline=(44, 66, 116, 255))
    d.polygon([(15, 8), (16, 8), (19, 11), (20, 18), (23, 21), (8, 21), (11, 18), (12, 11)], fill=(240, 184, 92, 255))
    d.rectangle((14, 22, 17, 23), fill=(250, 218, 140, 255))
    for k in range(3):
        d.line([(x, 9 + k * 6 + round(1.3 * np.sin(x * 0.7))) for x in range(3, 29)], fill=(34, 38, 60, 255))
    img.save(path('textures/entity/stamp.png'))
    small = img.resize((16, 16), Image.NEAREST)
    padded = Image.new('RGBA', (18, 18), (0, 0, 0, 0))
    padded.paste(small, (1, 1))
    padded.save(path('textures/mob_effect/stamped.png'))


def envelope():
    """Конверт 48x64: угорі лице з адресою та маркою, внизу спинка з клапаном і сургучем."""
    img = Image.fromarray(speckle(48, 64, PAPER).astype(np.uint8), 'RGBA')
    d = ImageDraw.Draw(img)
    edge, ink = (150, 128, 96, 255), (74, 80, 112, 255)
    for top in (0, 32):
        d.rectangle((0, top, 47, top + 31), outline=edge)
    # Смугаста облямівка авіапошти.
    for x in range(0, 48, 6):
        for y in (1, 30):
            d.line((x, y, x + 2, y), fill=(186, 74, 82, 255))
            d.line((x + 3, y, x + 5, y), fill=(78, 110, 176, 255))
    d.rectangle((36, 5, 43, 13), fill=(78, 110, 176, 255), outline=(244, 238, 222, 255))
    for y, end in ((12, 24), (17, 30), (22, 20)):
        for x in range(8, end, 3):
            d.line((x, y, x + 1, y + int(rng.integers(0, 2))), fill=ink)
    d.line((0, 32, 24, 51), fill=edge)
    d.line((47, 32, 24, 51), fill=edge)
    d.line((0, 63, 17, 46), fill=(188, 168, 134, 255))
    d.line((47, 63, 31, 46), fill=(188, 168, 134, 255))
    d.ellipse((19, 46, 28, 55), fill=(178, 52, 58, 255), outline=(120, 30, 40, 255))
    d.line((23, 48, 23, 53), fill=(232, 150, 120, 255))
    d.line((21, 51, 26, 51), fill=(232, 150, 120, 255))
    img.save(path('textures/entity/envelope.png'))


def parcel():
    img = Image.fromarray(speckle(32, 32, KRAFT).astype(np.uint8), 'RGBA')
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, 31, 31), outline=(120, 86, 54, 255))
    for a, b in (((14, 0), (17, 31)), ((0, 14), (31, 17))):
        d.rectangle((*a, *b), fill=(178, 66, 76, 255))
    d.line((14, 0, 14, 31), fill=(214, 104, 108, 255))
    d.line((0, 14, 31, 14), fill=(214, 104, 108, 255))
    d.rectangle((12, 12, 19, 19), fill=(140, 44, 56, 255), outline=(222, 120, 120, 255))
    d.rectangle((22, 3, 28, 10), fill=(78, 110, 176, 255), outline=(244, 234, 210, 255))
    d.rectangle((3, 21, 11, 28), fill=(240, 230, 206, 255))
    d.line((5, 23, 9, 23), fill=(74, 80, 112, 255))
    d.line((5, 26, 8, 26), fill=(74, 80, 112, 255))
    img.save(path('textures/entity/parcel.png'))


def capsule():
    """Мідний циліндр 64x64: скляне вікно посередині, два обручі з насічками."""
    img = speckle(64, 64, PATINA)
    img[22:42, :, :3] = (176, 220, 214)
    img[22:42, :, 3] = 120
    for x in range(0, 64, 16):
        img[22:42, x:x + 3] = (*PATINA[2], 255)
    for y in (17, 18, 19, 44, 45, 46):
        img[y, :] = (214, 150, 62, 255)
    for y in (18, 45):
        img[y, ::4] = (120, 74, 32, 255)
    # Усередині видно згорнуті листи.
    img[28:36, 6:14] = (236, 226, 202, 220)
    img[27:35, 38:46] = (236, 226, 202, 220)
    save(img, 'textures/entity/capsule.png')


def cube(origin, size, uv):
    return {'origin': origin, 'size': size, 'uv': uv}


def mailbox():
    """Скринька на ніжці. Щілина й марка дивляться на -Z. Прапорець праворуч піднімається, коли лист відправлено."""
    bones = [
        {'name': 'root', 'pivot': [0, 0, 0], 'cubes': [cube([-1.5, 0, -1.5], [3, 14, 3], [0, 40]), cube([-4, 0, -4], [8, 1, 8], [16, 48])]},
        {'name': 'box', 'parent': 'root', 'pivot': [0, 14, 0], 'cubes': [
            cube([-6, 14, -5], [12, 11, 10], [0, 0]), cube([-5, 25, -5], [10, 2, 10], [0, 22]), cube([-3, 27, -5], [6, 1, 10], [64, 0]),
            cube([-4, 22, -5.4], [8, 1, 1], [64, 20]), cube([-3, 16, -5.3], [6, 4, 1], [64, 24])]},
        {'name': 'lid', 'parent': 'box', 'pivot': [0, 24, -5.6], 'cubes': [cube([-5, 23, -6], [10, 1, 1], [64, 32])]},
        {'name': 'flag', 'parent': 'box', 'pivot': [6.5, 18, 0], 'cubes': [cube([6, 17.5, -0.5], [1, 6, 1], [64, 38]), cube([6, 21, -4], [1, 3, 4], [72, 38])]}]
    data = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.mailbox', 'texture_width': 128, 'texture_height': 64, 'visible_bounds_width': 3,
                        'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]}, 'bones': bones}]}
    json.dump(data, open(path('geo/entity/mailbox.geo.json'), 'w'), indent=2)
    clips = {
        'mailbox.rise': {'animation_length': 0.5, 'bones': {'root': {
            'position': {'0.0': [0, -26, 0], '0.3': [0, 2, 0], '0.5': [0, 0, 0]}, 'rotation': {'0.0': [0, 200, 0], '0.35': [0, 0, 0]}}}},
        'mailbox.idle': {'loop': True, 'animation_length': 2, 'bones': {
            'box': {'rotation': {'0.0': [0, 0, -1.5], '1.0': [0, 0, 1.5], '2.0': [0, 0, -1.5]}}}},
        'mailbox.send': {'animation_length': 0.5, 'bones': {
            'box': {'scale': {'0.0': [1, 1, 1], '0.12': [1.12, 0.85, 1.12], '0.22': [0.92, 1.15, 0.92], '0.5': [1, 1, 1]}},
            'lid': {'rotation': {'0.0': [0, 0, 0], '0.15': [-75, 0, 0], '0.5': [0, 0, 0]}},
            'flag': {'rotation': {'0.0': [0, 0, 0], '0.15': [80, 0, 0], '0.5': [0, 0, 0]}}}},
        'mailbox.shut': {'loop': 'hold_on_last_frame', 'animation_length': 0.4, 'bones': {
            'box': {'scale': {'0.0': [1, 1, 1], '0.12': [1.2, 0.8, 1.2], '0.4': [1.06, 0.97, 1.06]}},
            'flag': {'rotation': {'0.0': [0, 0, 0], '0.4': [100, 0, 0]}}, 'lid': {'position': {'0.0': [0, 0, 0], '0.4': [0, -1.6, 0]}}}},
        'mailbox.fold': {'loop': 'hold_on_last_frame', 'animation_length': 0.4, 'bones': {'root': {
            'position': {'0.0': [0, 0, 0], '0.1': [0, 2, 0], '0.4': [0, -30, 0]}}}}}
    json.dump({'format_version': '1.8.0', 'animations': clips}, open(path('animations/entity/mailbox.animation.json'), 'w'), indent=2)
    blue = np.array([(92, 124, 184), (82, 112, 172), (72, 100, 156)], float)
    img = speckle(128, 64, blue)
    wood = np.array([(126, 90, 58), (112, 78, 50), (98, 66, 42)], float)
    img[40:, :16, :3] = wood[rng.integers(0, 3, (24, 16))]
    img[48:, 16:48, :3] = PATINA[rng.integers(0, 4, (16, 32))]
    # Кути й нижній край корпуса оббито міддю.
    for x in (0, 9, 10, 21, 22, 31, 32, 43):
        img[10:21, x, :3] = PATINA[1]
    img[20, :44, :3] = PATINA[2]
    img[22:34, :40, :3] = PATINA[rng.integers(0, 4, (12, 40))]
    img[0:11, 64:96, :3] = PATINA[rng.integers(1, 4, (11, 32))]
    img[20:22, 64:84, :3] = (22, 26, 38)
    img[24:30, 64:80, :3] = (240, 230, 206)
    img[26:28, 67:69, :3] = (178, 52, 58)
    img[32:34, 64:88, :3] = (214, 150, 62)
    img[38:46, 64:84, :3] = (206, 70, 70)
    save(img, 'textures/entity/mailbox.png')


def particles():
    shapes = {
        'thread_0': (['........', '.##.....', '...#....', '....#...', '....#...', '...#....', '...##...', '.....#..'], {'#': (212, 94, 104)}),
        'thread_1': (['........', '.....#..', '....#...', '..##....', '.#......', '.#..+...', '..##....', '........'], {'#': (178, 62, 74), '+': (232, 172, 104)}),
        'paper_0': (['........', '.#####..', '.#++##..', '.####+#.', '..#++##.', '..#####.', '...##...', '........'], {'#': (242, 232, 208), '+': (120, 128, 160)}),
        'paper_1': (['........', '...##...', '..####..', '.##+###.', '..###...', '...#....', '........', '........'], {'#': (228, 214, 184), '+': (178, 52, 58)}),
    }
    for name, (rows, colors) in shapes.items():
        img = np.zeros((8, 8, 4))
        for r, row in enumerate(rows):
            for c, cell in enumerate(row):
                if cell in colors:
                    img[r, c] = (*colors[cell], 255)
        save(img, f'textures/particle/{name}.png')


icons()
rope()
stamp()
envelope()
parcel()
capsule()
mailbox()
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


def string(freq, seconds, bright=0.996):
    """Щипок натягнутої струни (алгоритм Карплуса й Стронга)."""
    size = int(RATE / freq)
    line = rng.uniform(-1, 1, size)
    out = np.zeros(int(RATE * seconds))
    for start in range(0, len(out), size):
        piece = line[:len(out) - start]
        out[start:start + size] = piece
        line = bright * 0.5 * (line + np.roll(line, 1))
    return out


def whoosh(seconds, low, high, spin=0):
    t = tone(seconds)
    return noise(seconds, low, high) * np.sin(np.pi * t / seconds) ** 2 * (1 + 0.8 * np.sin(2 * np.pi * spin * t))


def creak(seconds, freq):
    """Скрип мотузки під вагою: рідкі сухі поштовхи, що частішають."""
    t = tone(seconds)
    pulse = np.sin(2 * np.pi * np.cumsum(freq * (1 + 0.8 * t / seconds)) / RATE)
    return np.maximum(0, pulse) ** 12 * noise(seconds, 300, 2600) * np.sin(np.pi * t / seconds)


def rustle(seconds, density=26):
    """Шурхіт паперу: шум із нерівними сплесками."""
    n = int(RATE * seconds)
    knots = max(3, int(seconds * density))
    swell = np.interp(np.arange(n), np.linspace(0, n, knots), rng.random(knots) ** 2)
    return noise(seconds, 1800, 9000) * swell * np.minimum(1, (seconds - tone(seconds)) / 0.08)


def thump(freq, seconds=0.5, decay=14):
    t = tone(seconds)
    return np.sin(2 * np.pi * (freq * t + freq * 0.12 * (1 - np.exp(-t * 30)))) * np.exp(-decay * t) + 0.4 * noise(seconds, 200, 2400) * np.exp(-t * 60)


def ding(freq, seconds=0.8, decay=5):
    t = tone(seconds)
    return (np.sin(2 * np.pi * freq * t) + 0.5 * np.sin(2 * np.pi * freq * 2.76 * t) * np.exp(-t * 6)) * np.exp(-decay * t)


write(mixed(0.8, (whoosh(0.8, 300, 2600, 9), 0, 1), (creak(0.4, 30), 0.1, 0.5)), 'knot/throw.ogg', 0.55)
write(mixed(0.9, (thump(120, 0.5), 0, 0.9), (creak(0.7, 40), 0.05, 1.2), (string(98, 0.8, 0.98), 0, 0.5)), 'knot/snare.ogg', 0.65)
write(mixed(1.3, (creak(0.9, 26), 0, 1.3), (string(146.83, 0.7), 0.6, 0.9)), 'knot/stretch.ogg', 0.6)
write(mixed(1.2, (string(110, 1.2), 0, 1), (string(164.81, 1.0), 0.02, 0.5), (thump(80, 0.4), 0.12, 0.8)), 'knot/pluck.ogg', 0.7)
write(mixed(1.2, (string(196, 0.7, 0.99), 0, 0.7), (whoosh(1.1, 250, 2200), 0.05, 1), (creak(0.6, 34), 0.1, 0.6)), 'knot/swing.ogg', 0.6)
write(mixed(1.5, *[(string(f, 0.9), d, 0.6) for f, d in ((110, 0), (146.83, 0.08), (196, 0.16), (261.63, 0.24))], (creak(0.8, 44), 0.3, 1.2), (thump(65, 0.6, 9), 0.5, 1)), 'knot/cinch.ogg', 0.75)
write(mixed(0.6, (rustle(0.45), 0, 1), (whoosh(0.5, 900, 5000), 0.05, 0.5)), 'post/letter.ogg', 0.5)
write(mixed(0.6, (thump(130, 0.5, 18), 0, 1), (noise(0.06, 800, 6000) * np.linspace(1, 0, int(RATE * 0.06)), 0, 0.6)), 'post/stamp.ogg', 0.65)
write(mixed(1.1, (thump(95, 0.5), 0, 0.9), (ding(622.25), 0.08, 0.5), (rustle(0.4), 0.15, 0.4), (thump(160, 0.3, 24), 0.32, 0.6)), 'post/box.ogg', 0.65)
t = tone(1.5)
write(mixed(1.5, (thump(70, 0.5), 0, 1), (noise(1.5, 200, 1800) * np.interp(t, [0, 0.12, 1.1, 1.5], [0, 1, 0.5, 0]), 0, 0.9),
            (np.sin(2 * np.pi * (180 * t + 160 * t ** 2)) * np.interp(t, [0, 0.2, 1.0, 1.5], [0, 0.4, 0.2, 0]), 0, 1)), 'post/tube.ogg', 0.65)
write(mixed(0.7, (thump(75, 0.6, 10), 0, 1), (rustle(0.5), 0.03, 0.7)), 'post/parcel.ogg', 0.6)
write(mixed(1.4, (thump(58, 0.8, 7), 0, 1.2), (noise(0.7, 500, 6000) * np.exp(-tone(0.7) * 9), 0, 0.8), (rustle(1.2, 34), 0.15, 0.9)), 'post/burst.ogg', 0.8)
write(mixed(3.4, *[(string(f, 1.8, 0.998), 0.2 * i, 0.4 + 0.05 * i) for i, f in enumerate((98, 110, 130.81, 146.83, 164.81, 196, 220, 261.63, 293.66, 329.63))],
            (creak(2.8, 18), 0, 0.9)), 'expanse/loom_lift.ogg', 0.65)
write(mixed(2.4, (thump(42, 1.4, 4), 0.12, 1.4), (whoosh(0.4, 300, 4000), 0, 0.8), (thump(110, 0.5, 12), 0.14, 0.8), (string(65.41, 2.0), 0.14, 0.8), (string(98, 1.8), 0.14, 0.5)), 'expanse/loom_beat.ogg', 0.85)
write(mixed(3.0, *[(rustle(0.7, 30), 0.18 * i, 0.6) for i in range(9)], *[(thump(150 + 12 * i, 0.3, 22), 0.15 * i, 0.5) for i in range(8)], (ding(440, 2.0, 2), 0, 0.6), (ding(587.33, 1.8, 2), 0.3, 0.5)), 'expanse/hall_dispatch.ogg', 0.65)


def ambience(name, length, base, events):
    """Тло без шва: хвости звуків переходять на початок."""
    n = RATE * length
    mix = base(np.arange(n) / RATE, length)
    for wave, start, gain in events:
        np.add.at(mix, (int(start * RATE) + np.arange(len(wave))) % n, wave * gain)
    write(mix, name, 0.42)


ambience('expanse/loom_ambient.ogg', 24, lambda t, length: 0.4 * noise(length, 60, 420) * (0.7 + 0.3 * np.sin(2 * np.pi * t * 3 / length)),
         [(thump(62, 0.7, 8), s, 0.45) for s in (2, 5, 8, 11, 14, 17, 20, 23)] + [(creak(1.4, 14), s, 0.7) for s in (3.2, 9.4, 15.1, 21.3)]
         + [(string(f, 2.4, 0.998), s, 0.16) for f, s in ((146.83, 6.5), (196, 7.1), (130.81, 13), (220, 18.6), (174.61, 19.2))])
ambience('expanse/hall_ambient.ogg', 24, lambda t, length: 0.35 * noise(length, 80, 600) * (0.7 + 0.3 * np.sin(2 * np.pi * t * 2 / length)),
         [(rustle(1.1), float(s), 0.28) for s in rng.uniform(0, 23, 9)] + [(thump(170, 0.3, 24), float(s), 0.3) for s in rng.uniform(0, 23, 14)]
         + [(ding(f, 2.5, 1.8), s, 0.12) for f, s in ((523.25, 4), (659.25, 12.4), (440, 19))])
