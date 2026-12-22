"""Створює текстури, моделі зозулі й будильника та звуки Годинникового й Пасічницького ладів.
Старих файлів не чіпає. Потрібні numpy, Pillow та ffmpeg. Запуск з кореня: python3 tools/generate_clock_hive.py"""
import json
import math
import os
import subprocess

import numpy as np
from PIL import Image, ImageDraw

ROOT = 'src/main/resources/assets/bellwardens/'
rng = np.random.default_rng(91)
PATINA = np.array([(134, 190, 168), (104, 164, 146), (84, 142, 126), (62, 112, 102)], float)
BRASS = np.array([(232, 186, 92), (214, 164, 72), (196, 146, 60), (172, 124, 48)], float)
WOOD = np.array([(126, 90, 58), (112, 78, 50), (98, 66, 42)], float)
IVORY = np.array([(244, 234, 210), (236, 224, 196), (228, 214, 184)], float)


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
COLORS = {'y': (240, 192, 92), 'Y': (184, 134, 54), 'k': (58, 42, 30), 'w': (246, 236, 212), 'W': (204, 188, 154),
          'm': (134, 190, 168), 'M': (76, 130, 116), 'r': (206, 78, 66), 'b': (122, 82, 50), 'B': (88, 58, 38),
          'h': (255, 206, 84), 'H': (230, 156, 40), 's': (206, 204, 196), 'S': (150, 148, 142), 'g': (112, 160, 82), 'p': (214, 130, 176)}
ICONS = {
    'gui/ability/gear': ['......yyyy......', '..yy..yyyy..yy..', '.yyyyyyyyyyyyyy.', '.yyyyyyyyyyyyYy.', '..yyyyYYYYyyyY..', '..yyyYkkkkYyyY..',
                         'yyyyYkkmmkkYyyyy', 'yyyyYkmmmmkYyyYy', 'yyyyYkmmmmkYyyYy', 'yyyyYkkmmkkYyyYY', '..yyyYkkkkYyyY..', '..yyyyYYYYyyyY..',
                         '.yyyyyyyyyyyyYY.', '.yyYYYYyyYYYYyY.', '..YY..yyyY..YY..', '......YYYY......'],
    'gui/ability/pendulum': ['bbbbbbbbbbbbbbbb', 'BBBBBBByyBBBBBBB', '.......yy.......', '......yy........', '......Yy....w...', '.....yy......w..',
                             '.....Yy.......w.', '....yy........w.', '...yyyy........w', '..yyyyyy.......w', '.yywwyyyY.......', '.ywwyyyyY.....w.',
                             '.yyyyyyyY...w...', '.yyyyyyYY.w.....', '..yyyYYY........', '...YYYY.........'],
    'gui/ability/oil': ['................', '.............y..', '............yy..', '...mm......yy...', '..mmmm....yy....', '.mm..mm..yy.....',
                        '.m..mmmmmy......', '.m.mmmmmmmm.....', '.mmmmmmmmmmm....', '..mmwmmmmmmM....', '..mmwmmmmmMM....', '..mmmmmmmMMM..h.',
                        '..MMMMMMMMMM..h.', '...MMMMMMMM..hhh', '.............hHh', '..............h.'],
    'gui/ability/cuckoo': ['................', '.....yyyy.......', '....yywwyy......', '....ywkkwyrr....', '....ywkkwyrrrr..', '....yywwyyrr....',
                           '...myyyyyy......', '..mmmyyyyyy.....', '.mmmmmyyyyyy....', 'mmmmmmmyyyYy..Y.', '.MMMMMMyyyYyyYYY', '..MMMMyyyyYYyyY.',
                           '....yyyyyYY..Y..', '.....YYYYY......', '......b..b......', '.....bb.bb......'],
    'gui/ability/alarm': ['..yyy......yyy..', '.yyyyy.kk.yyyyy.', '.yyYy.kkkk.yYyy.', '..Yy.mmmmmm.yY..', '....mmwwwwmm....', '...mmwwwwwwmm...',
                          '..mmwwwkwwwwmm..', '..mwwwwkwwwwwm..', '..mwwwwkwwwwwm..', '..mwwwwkkkwwwM..', '..mmwwwwwwwwMM..', '...mmwwwwwwMM...',
                          '....mMwwwwMM....', '.....MMMMMM.....', '....kk....kk....', '...kk......kk...'],
    'gui/ability/sting': ['................', '...ww....ww.....', '..wWWw..wWWw....', '..wWWWwwWWWw....', '...wWWwwWWw.....', '....hhkkhh......',
                          '...hhhkkhhkk....', '..khhhkkhhkkh...', '..khhhkkhhkkhh..', '...hhHkkHhkkHHk.', '....HHkkHHkkH.kk', '.....H..H..H...k',
                          '................', '.r..r..r........', '..r..r..r.......', '................'],
    'gui/ability/smoker': ['........ss......', '......sssSs.....', '.....ssSsss.ss..', '......sss.ssSs..', '........sssss...', '......mm.ss.....',
                           '.....mmm........', '....mmmm........', '...yyyyyy..bb...', '...mmmmmM.bBBb..', '...mwmmmMbbBBbb.', '...mwmmmMbBbbBb.',
                           '...mwmmmMbbBBbb.', '...mmmmmM.bBBb..', '...yyyyyy..bb...', '................'],
    'gui/ability/comb': ['.....HHHHH......', '....HhhhhhH.....', '...Hhwhhhhh.....', '...HhhhhhhHHHH..', '...Hhhhhhhhhhh..', '....HhhhhHhwhhH.',
                         '.HHHHHHHHhhhhhhH', 'HhhhhhH.HhhhhhhH', 'hwhhhhhHHHhhhhH.', 'hhhhhhhHhhHHHH..', 'HhhhhhHhwhhhH...', '.HHHHHHhhhhhhH..',
                         '......HhhhhhhH..', '.......HhhhhH...', '........HHHH....', '................'],
    'gui/ability/harvest': ['................', '..p..p..........', '.ppppp....bbbb..', '..pyyp...bbbbbb.', '.ppyypp..wwwwww.', '..pppp..wwwwwwww',
                            '..p.gp..whhhhhhw', '....g...whhhhhhw', '.gg.g...whkhhhHw', '..ggg.g.whhhhhHw', '....ggg.whhhhhHw', '....g...whhhhHHw',
                            '....g...whhhHHHw', '....g...wwwwwwww', '....g....WWWWWW.', '................'],
    'gui/ability/swarming': ['..hk.......hk...', '.hkh...hk...hkh.', '......hkh.......', '.hk....SSSS..hk.', '..kh..SSSSSS..kh', '......SSkSkS....',
                             'hk....SSSSSS..hk', 'khh....SSSS..hkh', '...hk.SSSSSS....', '..hkhSSSSSSSShk.', '.....SSSSSSSS.kh', '.hk..SSSSSSSS...',
                             'hkh...SSSSSS.hk.', '......SS..SS..kh', '..hk..SS..SS....', '...kh......hk...'],
    'mob_effect/wound': ['......yyyy......', '....yyyyyyyy....', '...yy......yy...', '..yy..YYYY..yy..', '..y..YYYYYY..y..', '.yy.YY....YY.yy.',
                         '.y..Y..yy..Y..y.', '.y..Y.yyyy.Y..y.', '.y..Y.yy.y.Y..y.', '.y..YY...yYY..y.', '.yy..YYYYYY..yy.', '..y....YY....y..',
                         '..yy........yyy.', '...yyy....yyyyyy', '.....yyyyyy..yy.', '................'],
    'mob_effect/smoked': ['................', '.....ssss.......', '...sssssss..ss..', '..ssSSsssssssss.', '..sS..SsssSSsss.', '..ss...sss..Sss.',
                          '...sssssss..sss.', '.....sssssssss..', '..ss..SSSSSS....', '.sssss....sss...', '.sSSsssssssSss..', '..s..SSssSS.ss..',
                          '..ss...ss...ss..', '...sssssssss....', '.....SSSSS......', '................'],
}


def icons():
    effects = {'mob_effect/wound': 'wound', 'mob_effect/smoked': 'smoked', 'gui/ability/oil': 'oiled', 'gui/ability/comb': 'waxed'}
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


def gear():
    """Шестерня 64x64: дванадцять зубців, шість шпиць, патина на западинах."""
    img = np.zeros((64, 64, 4))
    for y in range(64):
        for x in range(64):
            dx, dy = x - 31.5, y - 31.5
            r = math.hypot(dx, dy)
            turn = (math.atan2(dy, dx) / (2 * math.pi)) % 1
            tooth = (turn * 12) % 1 < 0.55 and r <= 31
            spoke = abs(((turn * 6 + 0.5) % 1 - 0.5) * 2 * math.pi * r / 6) < 2.6
            if not (r <= 26 and (r > 18 or r < 8 or spoke) or tooth and r > 20):
                continue
            if r < 3:
                continue
            palette = PATINA if 18 < r < 20 or 7 < r < 8.5 else BRASS
            shade = palette[rng.integers(0, 3)] * (1.1 if dx + dy < -10 else 0.86 if dx + dy > 18 else 1)
            if r > 24.5 and not tooth or r > 29.5:
                shade = BRASS[3] * 0.8
            img[y, x] = (*shade, 255)
    save(img, 'textures/entity/gear.png')


def brass():
    img = speckle(32, 32, BRASS)
    img[:2, :, :3] *= 1.1
    img[-2:, :, :3] *= 0.72
    img[:, :1, :3] *= 1.08
    img[:, -1:, :3] *= 0.76
    # Насічки дзвонарів уздовж середини.
    for x in range(3, 30, 6):
        img[13:19, x:x + 2, :3] = (112, 76, 34)
        img[15:17, x:x + 2, :3] = (134, 190, 168)
    save(img, 'textures/entity/brass.png')


def bee():
    """Тільце 32x32 вздовж осі: угорі ніс, унизу жало. Смуги світла й тіні."""
    img = np.zeros((32, 32, 4))
    stripes = [(58, 38, 24)] * 6 + [(255, 214, 104)] * 5 + [(74, 46, 24)] * 4 + [(255, 198, 76)] * 5 + [(74, 46, 24)] * 4 + [(255, 184, 60)] * 5 + [(74, 46, 24)] * 3
    for y, color in enumerate(stripes):
        img[y] = (*color, 255)
    img[..., :3] += rng.integers(-8, 9, (32, 32, 1))
    for x in (2, 12, 18, 28):
        img[2:5, x:x + 3, :3] = (246, 240, 214)
    save(img, 'textures/entity/bee.png')


def honey():
    img = speckle(16, 16, np.array([(255, 196, 66), (248, 176, 48), (236, 156, 34)], float))
    img[2:7, 3:5, :3] = (255, 240, 180)
    img[2:7, 11:13, :3] = (255, 240, 180)
    save(img, 'textures/entity/honey.png')


# --- Моделі GeckoLib ---
def cube(origin, size, uv, **more):
    return {'origin': origin, 'size': size, 'uv': uv, **more}


def model(name, bones, clips, width, height, box):
    data = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': f'geometry.{name}', 'texture_width': width, 'texture_height': height, 'visible_bounds_width': box,
                        'visible_bounds_height': box, 'visible_bounds_offset': [0, 1, 0]}, 'bones': bones}]}
    json.dump(data, open(path(f'geo/entity/{name}.geo.json'), 'w'), indent=2)
    json.dump({'format_version': '1.8.0', 'animations': clips}, open(path(f'animations/entity/{name}.animation.json'), 'w'), indent=2)


def cuckoo():
    """Пташка дзьобом до -Z: дерев'яне тільце, мідні крила, латунна голова й ключик на спині."""
    bones = [
        {'name': 'root', 'pivot': [0, 4, 0]},
        {'name': 'body', 'parent': 'root', 'pivot': [0, 4, 0], 'cubes': [cube([-2.5, 2, -4], [5, 5, 8], [0, 0]), cube([-1.5, 4, 4], [3, 1, 5], [28, 0])]},
        {'name': 'head', 'parent': 'body', 'pivot': [0, 6, -3], 'cubes': [cube([-2, 5, -7], [4, 4, 4], [0, 14]), cube([-0.5, 6, -10], [1, 1, 3], [18, 14]),
                                                                        cube([-0.5, 9, -6], [1, 2, 3], [28, 8])]},
        {'name': 'wing_left', 'parent': 'body', 'pivot': [2.5, 6, 0], 'cubes': [cube([2.5, 5.5, -3], [8, 1, 6], [0, 24])]},
        {'name': 'wing_right', 'parent': 'body', 'pivot': [-2.5, 6, 0], 'cubes': [cube([-10.5, 5.5, -3], [8, 1, 6], [0, 24], mirror=True)]},
        {'name': 'key', 'parent': 'body', 'pivot': [0, 7, 1], 'cubes': [cube([-0.5, 7, 0.5], [1, 2, 1], [30, 24]), cube([-2, 9, 0.5], [4, 2, 1], [36, 24])]}]
    clips = {
        'cuckoo.fly': {'loop': True, 'animation_length': 0.4, 'bones': {
            'wing_left': {'rotation': {'0.0': [0, 0, 40], '0.2': [0, 0, -35], '0.4': [0, 0, 40]}},
            'wing_right': {'rotation': {'0.0': [0, 0, -40], '0.2': [0, 0, 35], '0.4': [0, 0, -40]}},
            'body': {'position': {'0.0': [0, 0, 0], '0.2': [0, 1, 0], '0.4': [0, 0, 0]}},
            'key': {'rotation': {'0.0': [0, 0, 0], '0.4': [0, 180, 0]}}}},
        'cuckoo.peck': {'animation_length': 0.3, 'bones': {
            'body': {'rotation': {'0.0': [0, 0, 0], '0.08': [55, 0, 0], '0.3': [-20, 0, 0]}},
            'head': {'rotation': {'0.0': [0, 0, 0], '0.08': [40, 0, 0], '0.3': [0, 0, 0]}},
            'wing_left': {'rotation': {'0.0': [0, 0, 60], '0.3': [0, 0, -30]}},
            'wing_right': {'rotation': {'0.0': [0, 0, -60], '0.3': [0, 0, 30]}}}}}
    model('cuckoo', bones, clips, 64, 32, 2)
    img = speckle(64, 32, WOOD)
    img[0:13, 0:26, :3] = np.array([(166, 112, 66), (150, 100, 58), (136, 88, 50)], float)[rng.integers(0, 3, (13, 26))]
    img[14:22, 0:16, :3] = BRASS[rng.integers(0, 3, (8, 16))]
    # Очі на щоках і на чолі.
    for x in (1, 5, 9, 13):
        img[18:20, x:x + 2, :3] = (250, 244, 224)
        img[19, x, :3] = (30, 26, 30)
    img[14:18, 18:26, :3] = (206, 78, 66)
    img[8:13, 28:36, :3] = (206, 78, 66)
    img[0:6, 28:44, :3] = PATINA[rng.integers(0, 4, (6, 16))]
    img[24:32, 0:28, :3] = PATINA[rng.integers(0, 4, (8, 28))]
    for x in range(2, 28, 4):
        img[25:32, x, :3] = PATINA[3] * 0.8
    img[24:28, 30:48, :3] = BRASS[rng.integers(0, 4, (4, 18))]
    save(img, 'textures/entity/cuckoo.png')


def alarm_clock():
    """Будильник лицем до -Z: корпус, циферблат, стрілки, два дзвоники з молоточком і дві ніжки."""
    bones = [
        {'name': 'root', 'pivot': [0, 0, 0]},
        {'name': 'body', 'parent': 'root', 'pivot': [0, 5, 0], 'cubes': [
            cube([-5, 5, -3], [10, 10, 6], [0, 0]), cube([-4, 4, -2.5], [8, 12, 5], [0, 16]), cube([-6, 6, -2.5], [12, 8, 5], [32, 0]),
            cube([-4, 6, -3.4], [8, 8, 1], [32, 16])]},
        {'name': 'hand', 'parent': 'body', 'pivot': [0, 10, -3.6], 'cubes': [cube([-0.5, 10, -3.9], [1, 3, 1], [52, 16])]},
        {'name': 'bell_left', 'parent': 'body', 'pivot': [3, 15, 0], 'cubes': [cube([1.5, 16, -2], [4, 3, 4], [0, 34])]},
        {'name': 'bell_right', 'parent': 'body', 'pivot': [-3, 15, 0], 'cubes': [cube([-5.5, 16, -2], [4, 3, 4], [0, 34], mirror=True)]},
        {'name': 'hammer', 'parent': 'body', 'pivot': [0, 15, 0], 'cubes': [cube([-0.5, 15, -0.5], [1, 4, 1], [18, 34]), cube([-1, 18, -1], [2, 1, 2], [24, 34])]},
        {'name': 'leg_left', 'parent': 'root', 'pivot': [2.5, 5, 0], 'cubes': [cube([2, 1, -0.5], [1, 5, 1], [34, 34]), cube([1.5, 0, -2.5], [2, 1, 4], [40, 34])]},
        {'name': 'leg_right', 'parent': 'root', 'pivot': [-2.5, 5, 0], 'cubes': [cube([-3, 1, -0.5], [1, 5, 1], [34, 34]), cube([-3.5, 0, -2.5], [2, 1, 4], [40, 34])]}]
    shake = {f'{i * 0.05:.2f}': [0, 0, (12 if i % 2 else -12) * (1 if i else 0)] for i in range(14)}
    clips = {
        'alarm_clock.stand': {'animation_length': 0.4, 'bones': {
            'root': {'position': {'0.0': [0, -5, 0], '0.25': [0, 3, 0], '0.4': [0, 0, 0]}},
            'body': {'scale': {'0.0': [1.2, 0.7, 1.2], '0.25': [0.9, 1.15, 0.9], '0.4': [1, 1, 1]}}}},
        'alarm_clock.run': {'loop': True, 'animation_length': 0.4, 'bones': {
            'leg_left': {'rotation': {'0.0': [45, 0, 0], '0.2': [-45, 0, 0], '0.4': [45, 0, 0]}},
            'leg_right': {'rotation': {'0.0': [-45, 0, 0], '0.2': [45, 0, 0], '0.4': [-45, 0, 0]}},
            'body': {'rotation': {'0.0': [6, 0, 6], '0.2': [6, 0, -6], '0.4': [6, 0, 6]},
                     'position': {'0.0': [0, 0, 0], '0.1': [0, 1, 0], '0.2': [0, 0, 0], '0.3': [0, 1, 0], '0.4': [0, 0, 0]}},
            'hand': {'rotation': {'0.0': [0, 0, 0], '0.4': [0, 0, 360]}}}},
        'alarm_clock.ring': {'loop': 'hold_on_last_frame', 'animation_length': 0.65, 'bones': {
            'root': {'position': {'0.0': [0, 0, 0], '0.15': [0, 6, 0], '0.3': [0, 0, 0], '0.42': [0, 4, 0], '0.55': [0, 0, 0]},
                     'scale': {'0.0': [1.15, 1.15, 1.15], '0.5': [1.25, 1.25, 1.25], '0.65': [0, 0, 0]}},
            'body': {'rotation': shake},
            'hammer': {'rotation': {k: [0, 0, v[2] * 3] for k, v in shake.items()}},
            'bell_left': {'rotation': {k: [0, 0, -v[2]] for k, v in shake.items()}},
            'bell_right': {'rotation': {k: [0, 0, -v[2]] for k, v in shake.items()}}}}}
    model('alarm_clock', bones, clips, 64, 64, 3)
    img = speckle(64, 64, PATINA)
    img[34:48, 0:16, :3] = BRASS[rng.integers(0, 3, (14, 16))]
    img[34:44, 18:33, :3] = BRASS[rng.integers(2, 4, (10, 15))]
    img[34:44, 33:64, :3] = (58, 48, 42)
    # Циферблат: лице куба 8x8 лежить у (33, 17).
    img[16:26, 32:52, :3] = IVORY[rng.integers(0, 3, (10, 20))]
    for x, y in ((36, 17), (37, 17), (36, 24), (37, 24), (33, 20), (33, 21), (40, 20), (40, 21)):
        img[y, x, :3] = (58, 42, 30)
    img[16:22, 52:58, :3] = (206, 78, 66)
    save(img, 'textures/entity/alarm_clock.png')


def particles():
    shapes = {
        'cog_0': (['...##...', '.#.##.#.', '..####..', '###..###', '###..###', '..####..', '.#.##.#.', '...##...'], {'#': (232, 184, 88)}),
        'cog_1': (['........', '..###...', '.#...#..', '.#.#.#..', '.#.##...', '..#.....', '...###..', '........'], {'#': (214, 164, 72)}),
        'wax_0': (['........', '...#....', '..###...', '..#+##..', '.##+##..', '.#####..', '..###...', '........'], {'#': (242, 178, 58), '+': (255, 236, 170)}),
        'wax_1': (['........', '........', '..###...', '.#+###..', '.#####..', '..###...', '........', '........'], {'#': (230, 156, 44), '+': (255, 226, 150)}),
        'pollen_0': (['........', '........', '...#....', '..#+#...', '...#....', '........', '........', '........'], {'#': (255, 206, 84), '+': (255, 246, 206)}),
        'pollen_1': (['........', '........', '........', '...++...', '...++...', '........', '........', '........'], {'+': (255, 228, 140)}),
    }
    for name, (rows, colors) in shapes.items():
        img = np.zeros((8, 8, 4))
        for r, row in enumerate(rows):
            for c, cell in enumerate(row):
                if cell in colors:
                    img[r, c] = (*colors[cell], 255)
        save(img, f'textures/particle/{name}.png')


icons()
gear()
brass()
bee()
honey()
cuckoo()
alarm_clock()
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


def pipe(freq, seconds):
    """Свисток зозулі: м'який тон із подихом міха."""
    t = tone(seconds)
    swell = np.minimum(1, t / 0.03) * np.minimum(1, (seconds - t) / 0.06)
    return (np.sin(2 * np.pi * freq * t + 0.15 * np.sin(2 * np.pi * 5 * t)) + 0.2 * np.sin(4 * np.pi * freq * t) + 0.12 * noise(seconds, 800, 5000)) * swell


def buzz(seconds, freq, wander=0.05):
    """Дзижчання: пилка з тремтінням висоти, як у справжніх крил."""
    t = tone(seconds)
    drift = np.interp(t, np.linspace(0, seconds, max(4, int(seconds * 9))), rng.normal(0, wander, max(4, int(seconds * 9))))
    phase = np.cumsum(freq * (1 + drift) * (1 + 0.012 * np.sin(2 * np.pi * 23 * t))) / RATE
    return sum(np.sin(2 * np.pi * phase * k) / k ** 1.15 for k in range(1, 9))


def swarm(seconds, count, low=170, high=260):
    return sum(buzz(seconds, float(rng.uniform(low, high)), 0.08) for _ in range(count)) / count


def shape(wave, points, values):
    return wave * np.interp(np.arange(len(wave)) / RATE, points, values)


def drip(freq, seconds=0.25):
    t = tone(seconds)
    return np.sin(2 * np.pi * (freq * t + freq * 1.6 * t ** 2)) * np.exp(-t * 16)


def sticky(seconds):
    n = int(RATE * seconds)
    knots = max(4, int(seconds * 30))
    return noise(seconds, 200, 1500) * np.interp(np.arange(n), np.linspace(0, n, knots), rng.random(knots) ** 2) * np.minimum(1, (seconds - tone(seconds)) / 0.1)


write(mixed(0.5, *[(tick(1500 + 90 * i), 0.055 * i, 0.7 + 0.05 * i) for i in range(6)]), 'clock/wind.ogg', 0.5)
write(mixed(0.25, (tick(1900, 0.12), 0, 1), (thump(210, 0.2, 30), 0, 0.4)), 'clock/tick.ogg', 0.5)
write(mixed(1.2, (thump(90, 0.5), 0, 0.9), *[(tick(900 + 60 * (i % 3)), 0.07 * i, 0.8 - 0.05 * i) for i in range(14)], (bell(392, 0.9, 6), 0, 0.25)), 'clock/gear.ogg', 0.65)
write(mixed(1.8, (bell(130.81, 1.8, 2.4), 0, 0.8), (thump(62, 0.8, 7), 0, 1), (tick(800, 0.15), 0, 0.8)), 'clock/pendulum.ogg', 0.7)
write(mixed(1.2, *[(drip(f), s, 0.8) for f, s in ((420, 0), (560, 0.16), (480, 0.3))], (sticky(0.7), 0.05, 0.4), *[(tick(1700 + 160 * i), 0.5 + 0.05 * i, 0.4) for i in range(8)]), 'clock/oil.ogg', 0.55)
write(mixed(0.9, (tick(1300, 0.12), 0, 0.5), (pipe(783.99, 0.24), 0.06, 1), (pipe(622.25, 0.42), 0.36, 1)), 'clock/cuckoo.ogg', 0.6)
write(mixed(1.6, *[(bell(1244.5 if i % 2 else 1396.9, 0.5, 9), 0.045 * i, 0.8 - 0.02 * i) for i in range(20)], (thump(120, 0.4), 0, 0.8), (bell(311.13, 1.5, 3), 0, 0.5)), 'clock/alarm.ogg', 0.8)
write(shape(swarm(0.9, 3, 200, 290), [0, 0.1, 0.5, 0.9], [0, 1, 0.7, 0]), 'hive/buzz.ogg', 0.5)
write(mixed(0.4, (shape(buzz(0.25, 330), [0, 0.02, 0.25], [0.5, 1, 0]), 0, 0.5), (tick(2400, 0.08), 0.12, 0.8)), 'hive/sting.ogg', 0.5)
write(mixed(1.6, (shape(noise(0.6, 150, 1600), [0, 0.15, 0.6], [0, 1, 0]), 0, 0.9), (shape(noise(0.9, 150, 1200), [0, 0.2, 0.9], [0, 0.9, 0]), 0.6, 0.9), (thump(80, 0.3), 0, 0.4)), 'hive/smoke.ogg', 0.6)
write(mixed(1.1, (sticky(0.9), 0, 1), (drip(330), 0.1, 0.4), (drip(280), 0.45, 0.4), (bell(523.25, 0.9, 5), 0.2, 0.2)), 'hive/wax.ogg', 0.6)
write(mixed(0.8, (tick(700, 0.15), 0, 1), (sticky(0.5), 0.03, 0.9), (drip(520), 0.1, 0.7), (drip(400), 0.22, 0.5)), 'hive/cell.ogg', 0.65)
write(mixed(0.9, (drip(620), 0, 0.7), (bell(659.25, 0.8, 5), 0.05, 0.4), (bell(987.77, 0.7, 6), 0.14, 0.3)), 'hive/honey.ogg', 0.5)
write(shape(swarm(2.4, 9), [0, 0.5, 1.6, 2.4], [0.1, 1, 0.8, 0]), 'hive/swarm.ogg', 0.7)
write(mixed(3.6, *[(tick(700 + 22 * i, 0.12), 3.4 * (1 - (1 - i / 34) ** 0.7), 0.5 + 0.015 * i) for i in range(34)], (shape(noise(3.4, 60, 300), [0, 3, 3.4], [0, 1, 0]), 0, 0.5)), 'expanse/dial_wind.ogg', 0.6)
t = tone(1.1)
write(mixed(4.5, (bell(87.31, 4.5, 0.9), 0, 1.2), (bell(130.81, 3.6, 1.2), 0.02, 0.5), (thump(44, 1.2, 4), 0, 1), (noise(1.1, 200, 2600) * np.sin(np.pi * t / 1.1) ** 2, 0.05, 0.7)), 'expanse/dial_strike.ogg', 0.85)
write(shape(swarm(2.4, 6, 150, 210), [0, 2.1, 2.4], [0.05, 1, 0]), 'expanse/comb_warn.ogg', 0.55)
write(mixed(2.2, (shape(swarm(2.2, 12, 160, 300), [0, 0.12, 1.0, 2.2], [0.2, 1, 0.6, 0]), 0, 1.2), (thump(70, 0.8, 7), 0.02, 0.35)), 'expanse/comb_swarm.ogg', 0.75)


def ambience(name, length, base, events):
    """Тло без шва: хвости звуків переходять на початок."""
    n = RATE * length
    mix = base(np.arange(n) / RATE, length)
    for wave, start, gain in events:
        np.add.at(mix, (int(start * RATE) + np.arange(len(wave))) % n, wave * gain)
    write(mix, name, 0.42)


ambience('expanse/dial_ambient.ogg', 24, lambda t, length: 0.35 * noise(length, 50, 300) * (0.7 + 0.3 * np.sin(2 * np.pi * t * 3 / length)),
         [(tick(620 if s % 2 else 760, 0.16), float(s), 0.4) for s in range(24)] + [(tick(1500, 0.08), s / 2 + 0.25, 0.1) for s in range(48)]
         + [(thump(56, 0.8, 7), float(s), 0.3) for s in range(0, 24, 3)] + [(bell(f, 4, 1.2), s, 0.1) for f, s in ((196, 4), (174.61, 12), (146.83, 20))])
t = tone(24)
hum = sum(np.sin(2 * np.pi * round(f * 24) / 24 * t + p) * (0.6 + 0.4 * np.sin(2 * np.pi * t * k / 24 + p)) for f, k, p in
          ((174.6, 2, 0), (176.2, 3, 1), (220, 1, 2), (261.6, 2, 3), (349.2, 3, 4), (351, 1, 5)))
ambience('expanse/comb_ambient.ogg', 24, lambda _, length: 0.16 * hum + 0.12 * noise(length, 300, 1500),
         [(shape(buzz(1.6, float(f)), [0, 0.7, 1.6], [0, 1, 0]), float(s), 0.07) for f, s in zip(rng.uniform(190, 300, 9), rng.uniform(0, 23, 9))]
         + [(drip(float(f)), float(s), 0.14) for f, s in zip(rng.uniform(280, 520, 8), rng.uniform(0, 23, 8))]
         + [(bell(f, 3, 2), s, 0.07) for f, s in ((523.25, 5), (659.25, 11), (587.33, 18))])
