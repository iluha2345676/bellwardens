"""Створює моделі, анімації, текстури, музику й звуки п'яти великих обіцянок та їхні предмети.
Зі старих файлів дописує лише icons.png. Потрібні numpy, Pillow та ffmpeg. Запуск з кореня: python3 tools/generate_bosses.py"""
import json
import math
import os
import subprocess

import numpy as np
from PIL import Image

ROOT = 'src/main/resources/assets/bellwardens/'
DATA = 'src/main/resources/data/bellwardens/'
rng = np.random.default_rng(1111)


def path(name):
    os.makedirs(os.path.dirname(ROOT + name), exist_ok=True)
    return ROOT + name


# --- Матеріали. Кожен заповнює грань кубика w на h пікселів ---
def pal(*colors):
    return np.array(colors, float)


WOOD = pal((150, 112, 72), (140, 102, 64), (160, 122, 80), (130, 94, 58))
DARK = pal((92, 66, 46), (84, 60, 42), (100, 74, 52), (76, 54, 38))
PALE = pal((206, 180, 136), (198, 170, 126), (214, 190, 148), (188, 160, 116))
BRASS = pal((196, 150, 76), (182, 136, 64), (210, 168, 92), (168, 122, 56))
IRON = pal((98, 104, 102), (88, 94, 92), (108, 114, 112), (80, 84, 84))
PATINA = pal((92, 158, 134), (78, 140, 118), (108, 174, 148), (70, 122, 104))
STONE = pal((142, 140, 132), (130, 128, 122), (152, 150, 142), (120, 118, 112))
PAPER = pal((232, 224, 204), (224, 214, 192), (238, 232, 214), (216, 204, 180))
CREAM = pal((226, 216, 196), (218, 206, 184), (232, 224, 206))
LINEN = pal((236, 230, 214), (228, 220, 202), (242, 238, 226))
REDS = pal((166, 58, 46), (152, 48, 40), (178, 70, 54))
WOOLS = pal((92, 122, 150), (82, 110, 138), (102, 134, 162))
INK = pal((34, 36, 52), (28, 30, 44), (42, 46, 66))
STRAW = pal((206, 170, 92), (190, 152, 78), (220, 186, 110))
BLACK = pal((20, 18, 18), (26, 22, 22))
GLOW = pal((255, 214, 122), (255, 200, 100), (255, 228, 150))
HEAT = pal((255, 150, 70), (255, 128, 52), (255, 176, 92))
EYE = (255, 196, 96)


def plain(palette):
    return lambda w, h, face: palette[rng.integers(0, len(palette), (h, w))]


def grain(palette, board=5):
    """Дерево: прожилки вздовж довшого боку й шви між дошками."""
    def fill(w, h, face):
        tall = h >= w
        long, short = (h, w) if tall else (w, h)
        img = np.repeat(palette[rng.integers(0, len(palette), short)][:, None], long, 1)
        img = img * rng.uniform(0.94, 1.05, (short, long, 1))
        if short > board + 1:
            img[board - 1::board] *= 0.62
        for _ in range(short * long // 60):
            img[rng.integers(short), rng.integers(long)] *= 0.6
        return img.transpose(1, 0, 2) if tall else img
    return fill


def knit(palette):
    """В'язання: ряди косих петель."""
    def fill(w, h, face):
        img = palette[rng.integers(0, len(palette), (h, w))]
        y, x = np.mgrid[0:h, 0:w]
        return img * np.where((x + y * (1 - 2 * (x // 2 % 2))) % 3 == 0, 0.78, 1)[..., None]
    return fill


def metal(palette):
    def fill(w, h, face):
        img = palette[rng.integers(0, len(palette), (h, w))]
        img[:, w // 3:w // 3 + 1] *= 1.18
        for _ in range(w * h // 40):
            img[rng.integers(h), rng.integers(w)] = PATINA[rng.integers(4)]
        return img
    return fill


def brick(w, h, face):
    img = STONE[rng.integers(0, len(STONE), (h, w))]
    for y in range(h):
        for x in range(w):
            if y % 4 == 3 or (x + y // 4 % 2 * 3) % 7 == 6:
                img[y, x] *= 0.66
    return img


def stripes(first, second, size):
    def fill(w, h, face):
        a, b = plain(first)(w, h, face), plain(second)(w, h, face)
        return np.where((np.arange(h) // size % 2 == 0)[:, None, None], a, b)
    return fill


def embroidered(w, h, face):
    """Полотно з червоною вишивкою понизу."""
    img = plain(LINEN)(w, h, face)
    if h >= 6:
        for x in range(w):
            for y, on in ((h - 2, True), (h - 3, x % 4 in (0, 2)), (h - 4, x % 4 == 1), (h - 5, x % 4 in (0, 2)), (h - 6, True)):
                if on:
                    img[y, x] = REDS[(x + y) % 3]
    return img


def folds(w, h, face):
    img = REDS[rng.integers(0, 3, (h, w))]
    return img * np.where((np.arange(h) + np.arange(w)[:, None]).T % 4 == 0, 0.8, 1)[..., None]


def piano(w, h, face):
    img = plain(LINEN)(w, h, face)
    img[2::3] *= 0.55
    img[1::6, :max(1, w // 2)] = BLACK[0]
    return img


def lattice(w, h, face):
    """Крило вітряка: дерев'яна решітка з латками полотна."""
    img = grain(DARK, 9)(w, h, face)
    for y in range(h):
        for x in range(w):
            if y % 4 not in (0,) and x not in (0, w - 1):
                img[y, x] = LINEN[(x * 3 + y) % 3] * (0.9 if x % 3 else 0.8)
    return img


def songbook(w, h, face):
    img = plain(PAPER)(w, h, face)
    for y in range(1, h - 1, 2):
        img[y, 1:w - 1] *= 0.6
    return img


wood, dark, pale = grain(WOOD), grain(DARK), grain(PALE)
brass, iron, patina = metal(BRASS), metal(IRON), metal(PATINA)
paper, linen, red, ink = plain(PAPER), plain(LINEN), plain(REDS), plain(INK)
wool, straw, stone, black = knit(WOOLS), grain(STRAW, 3), plain(STONE), plain(BLACK)
scarf = knit(REDS)
glow, heat = plain(GLOW), plain(HEAT)
GLOWING = (glow, heat)


def eyes(y, gap, size=2, color=EYE):
    """Дві скісні насічки замість очей: знак, спільний для всіх Нечутих."""
    def paint(img, mask):
        w = img.shape[1]
        for side in (0, 1):
            x = (w - gap) // 2 - 2 if side == 0 else w - (w - gap) // 2
            for i in range(size):
                for j in range(2):
                    column = x + (j if side == 0 else 1 - j)
                    row = y + i + (j if size > 1 else 0)
                    if 0 <= column < w and 0 <= row < img.shape[0]:
                        img[row, column] = color
                        mask[row, column] = True
    return paint


def spot(x, y, w, h, colors, shine=False):
    def paint(img, mask):
        img[y:y + h, x:x + w] = plain(colors)(w, h, '')
        if shine:
            mask[y:y + h, x:x + w] = True
    return paint


def both(*paints):
    def paint(img, mask):
        for each in paints:
            each(img, mask)
    return paint


# --- Модель: кістки з кубиків, розкладка текстури складається сама ---
class Model:
    def __init__(self, name):
        self.name = name
        self.bones = []
        self.pieces = {}
        self.clips = {}
        self.bone('root', None, (0, 0, 0))

    def bone(self, name, parent, pivot, *cubes, rotation=None):
        bone = {'name': name, 'pivot': list(pivot)}
        if parent:
            bone['parent'] = parent
        if rotation:
            bone['rotation'] = list(rotation)
        if cubes:
            bone['cubes'] = [self.cube(*each) for each in cubes]
        self.bones.append(bone)

    def cube(self, origin, size, material, extra=None):
        extra = dict(extra or {})
        front = extra.pop('front', None)
        key = (tuple(size), id(material), id(front) if front else None)
        self.pieces.setdefault(key, [size, material, front, []])
        result = {'origin': list(origin), 'size': list(size), **extra}
        self.pieces[key][3].append(result)
        return result

    def pack(self):
        """Розкладає розгортки полицями, від найвищої, у найменший квадрат, куди вони влазять."""
        order = sorted(self.pieces.values(), key=lambda p: (-(p[0][1] + p[0][2]), -(p[0][0] + p[0][2])))
        for side in (32, 64, 128, 256, 512):
            x = y = shelf = 0
            places = []
            for size, *_ in order:
                w, h = 2 * (size[0] + size[2]), size[1] + size[2]
                if x + w > side:
                    x, y, shelf = 0, y + shelf, 0
                shelf = max(shelf, h)
                places.append((x, y))
                x += w
                if w > side or y + shelf > side:
                    break
            else:
                return side, list(zip(order, places))
        raise ValueError(self.name)

    def save(self, glowing):
        side, placed = self.pack()
        texture = np.zeros((side, side, 4))
        mask = np.zeros((side, side, 4))
        for (size, material, front, cubes), (u, v) in placed:
            dx, dy, dz = size
            faces = {'up': (dz, 0, dx, dz, 1.08), 'down': (dz + dx, 0, dx, dz, 0.68), 'east': (0, dz, dz, dy, 0.88), 'north': (dz, dz, dx, dy, 1),
                     'west': (dz + dx, dz, dz, dy, 0.88), 'south': (2 * dz + dx, dz, dx, dy, 0.92)}
            for face, (fx, fy, w, h, shade) in faces.items():
                shining = material in GLOWING
                img = np.array(material(w, h, face), float) * (1 if shining else shade)
                lit = np.full((h, w), shining)
                if not shining and w > 4 and h > 4:
                    img[0] *= 1.08
                    img[-1] *= 0.8
                    img[:, 0] *= 0.88
                    img[:, -1] *= 0.88
                if front and face == 'north':
                    front(img, lit)
                img = np.clip(img, 0, 255)
                texture[v + fy:v + fy + h, u + fx:u + fx + w, :3] = img
                texture[v + fy:v + fy + h, u + fx:u + fx + w, 3] = 255
                part = mask[v + fy:v + fy + h, u + fx:u + fx + w]
                part[lit, :3] = img[lit]
                part[lit, 3] = 255
            for cube in cubes:
                cube['uv'] = [u, v]
        Image.fromarray(texture.astype(np.uint8), 'RGBA').save(path(f'textures/entity/{self.name}.png'))
        if glowing:
            Image.fromarray(mask.astype(np.uint8), 'RGBA').save(path(f'textures/entity/{self.name}_glowmask.png'))
        geometry = {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': f'geometry.{self.name}', 'texture_width': side, 'texture_height': side, 'visible_bounds_width': 12,
                            'visible_bounds_height': 10, 'visible_bounds_offset': [0, 1.5, 0]}, 'bones': self.bones}]}
        json.dump(geometry, open(path(f'geo/entity/{self.name}.geo.json'), 'w'), indent=1)
        json.dump({'format_version': '1.8.0', 'animations': self.clips}, open(path(f'animations/entity/{self.name}.animation.json'), 'w'), indent=1)

    # --- Анімації ---
    def clip(self, name, seconds, loop=True, **bones):
        """Кістка=dict(r=…, p=…, s=…): поворот, зсув і масштаб, кожен як словник «секунда: значення»."""
        names = {'r': 'rotation', 'p': 'position', 's': 'scale'}
        body = {'animation_length': seconds, 'bones': {bone: {names[k]: {f'{t:.2f}': list(v) for t, v in keys.items()} for k, keys in each.items()}
                                                       for bone, each in bones.items()}}
        if loop:
            body['loop'] = loop
        self.clips[f'{self.name}.{name}'] = body

    def leave(self, **bones):
        self.clip('leave', 1.3, 'hold_on_last_frame', root={'p': {0: (0, 0, 0), 1.3: (0, 16, 0)},
                                                            's': {0: (1, 1, 1), 0.35: (1.06, 0.94, 1.06), 0.8: (0.9, 1.15, 0.9), 1.3: (0, 0, 0)}}, **bones)


def swing(axis, amount, seconds, phase=0, base=(0, 0, 0)):
    """Плавне гойдання довкола базового положення: чотири ключі на коло."""
    keys = {}
    for i in range(5):
        value = list(base)
        value[axis] += round(amount * math.sin(math.tau * (i / 4 + phase)), 3)
        keys[seconds * i / 4] = value
    return keys


def spin(axis, turns, seconds):
    end = [0, 0, 0]
    end[axis] = 360 * turns
    return {0: (0, 0, 0), seconds: end}


def bob(amount, seconds):
    return {0: (0, 0, 0), seconds / 2: (0, amount, 0), seconds: (0, 0, 0)}


def legs(names, amount, seconds, base=(0, 0, 0)):
    return {name: {'r': swing(0, amount, seconds, 0.25 if i in (0, 3) else 0.75, base)} for i, name in enumerate(names)}


def thread(x, y, z, w, d):
    """Червоний вузлик на пам'ять: хтось зав'язав його, щоб не забути, і забув."""
    return [((x, y, z), (w, 1, d), red, {'inflate': 0.15}), ((x + w // 2 - 1, y - 1, z - 1), (1, 2, 1), red), ((x + w // 2 + 1, y - 2, z - 1), (1, 3, 1), red)]


CROW = pal((34, 34, 44), (28, 28, 36), (44, 44, 58))
CHALK = pal((44, 74, 62), (40, 68, 56), (50, 82, 68))
NAVY = pal((44, 58, 76), (38, 50, 66), (52, 68, 88))
SMOKE = pal((86, 92, 104), (78, 84, 96), (98, 104, 116))
SLATE = pal((58, 62, 74), (50, 54, 66), (68, 72, 84))
VOID = pal((14, 16, 24), (18, 20, 30))
RED_LIGHT = pal((255, 92, 62), (255, 116, 80))
GREEN_LIGHT = pal((120, 240, 170), (150, 250, 190))
COLD = pal((176, 214, 255), (200, 228, 255))


def columns(first, second, size):
    """Смуги згори донизу, як на ярмарковому наметі."""
    def fill(w, h, face):
        a, b = plain(first)(w, h, face), plain(second)(w, h, face)
        return np.where((np.arange(w) // size % 2 == 0)[None, :, None], a, b)
    return fill


def shingles(palette):
    """Гонта: ряди дощечок зі зсувом."""
    def fill(w, h, face):
        img = palette[rng.integers(0, len(palette), (h, w))]
        for y in range(h):
            for x in range(w):
                if y % 4 == 3 or (x + y // 4 % 2 * 2) % 5 == 4:
                    img[y, x] *= 0.6
        return img
    return fill


def coat(palette):
    """Цупка тканина зі швами й латкою."""
    def fill(w, h, face):
        img = palette[rng.integers(0, len(palette), (h, w))] * rng.uniform(0.93, 1.05, (1, w, 1))
        if w > 8 and h > 12:
            img[h // 2:h // 2 + 5, w - 6:w - 2] = LINEN[1] * 0.75
            img[h // 2:h // 2 + 5, w - 6] *= 0.6
            img[:, w // 2] *= 0.7
        return img
    return fill


def weave(w, h, face):
    """Плетена солома: косий ряд через ряд."""
    img = STRAW[rng.integers(0, len(STRAW), (h, w))]
    y, x = np.mgrid[0:h, 0:w]
    return img * np.where(y % 3 == 2, 0.66, np.where((x + y // 3) % 3 == 0, 0.86, 1))[..., None]


def chalkboard(w, h, face):
    img = CHALK[rng.integers(0, len(CHALK), (h, w))]
    # Сліди від ганчірки.
    for _ in range(w * h // 90):
        y, x = rng.integers(h), rng.integers(max(1, w - 5))
        img[y, x:x + 5] += 14
    return img


cloth, uniform, crow, roof = coat(SMOKE), coat(NAVY), plain(CROW), shingles(SLATE)
board, void = chalkboard, plain(VOID)
awning, skirt = columns(REDS, LINEN, 3), columns(REDS, LINEN, 4)
amber, crimson, green, cold = plain(GLOW), plain(RED_LIGHT), plain(GREEN_LIGHT), plain(COLD)
GLOWING = (glow, heat, amber, crimson, green, cold)
HOLD = 'hold_on_last_frame'
STAND = {0: (0, 0, 0)}


def farewell(model, **bones):
    """Велика обіцянка відходить поволі: здригається, випростується й тане вгору."""
    model.clip('leave', 3, HOLD, root={'p': {0: (0, 0, 0), 1.2: (0, 0, 0), 3: (0, 26, 0)}, 'r': {0: (0, 0, 0), 0.2: (0, 0, 4), 0.4: (0, 0, -4), 0.6: (0, 0, 2), 0.8: (0, 0, 0)},
                                       's': {0: (1, 1, 1), 1.2: (1, 1.04, 1), 2.2: (0.8, 1.2, 0.8), 3: (0, 0, 0)}}, **bones)


def gather(model, **bones):
    model.clip('gather', 2.2, HOLD, root={'p': {0: (0, -8, 0), 0.8: (0, 3, 0), 1.1: (0, 0, 0)}, 's': {0: (1.1, 0.75, 1.1), 0.8: (0.95, 1.1, 0.95), 1.1: (1, 1, 1), 1.8: (1, 1, 1), 2: (1.08, 1.05, 1.08), 2.2: (1, 1, 1)},
                                          'r': {0: (0, 0, 0), 1.2: (0, 0, 0), 1.3: (0, 0, 2), 1.4: (0, 0, -2), 1.5: (0, 0, 2), 1.6: (0, 0, -2), 1.7: (0, 0, 0)}}, **bones)


def field_watch():
    m = Model('field_watch')
    m.bone('pole', 'root', (0, 0, 0), ((-2, 0, -2), (4, 24, 4), dark), ((-1, 24, -1), (2, 28, 2), dark), *thread(-2, 16, -2, 4, 4))
    m.bone('body', 'pole', (0, 24, 0), ((-7, 24, -5), (14, 24, 10), cloth), ((-3, 25, -6), (6, 20, 1), linen), ((-4, 47, -4), (8, 3, 8), straw))
    for i, (x, z, w) in enumerate(((-7, -5, 5), (-2, -5, 5), (3, -5, 4), (-7, 3, 5), (-2, 3, 5), (3, 3, 4))):
        long = 8 + i * 5 % 7
        m.bone(f'hem_{i}', 'body', (x + w / 2, 25, z + 1), ((x, 25 - long, z), (w, long, 2), cloth))
    for side, name in ((1, 'left'), (-1, 'right')):
        x = 7 if side > 0 else -23
        m.bone(f'arm_{name}', 'body', (7 * side, 44, 0), ((x, 41, -3), (16, 7, 6), cloth), ((x + (16 if side > 0 else -5), 43, -1), (5, 2, 2), dark),
               ((x + (15 if side > 0 else -1), 40, -2), (2, 9, 4), straw))
        m.bone(f'cuff_{name}', f'arm_{name}', (20 * side, 41, 0), ((20 * side - 3, 33, -1), (6, 8, 2), cloth))
    m.bone('lantern', 'arm_left', (26, 43, 0), ((25, 38, -1), (1, 5, 1), iron), ((22, 28, -4), (8, 9, 8), amber), ((21, 37, -5), (10, 2, 10), iron), ((21, 27, -5), (10, 1, 10), iron),
           ((21, 28, -5), (1, 9, 1), iron), ((30, 28, -5), (1, 9, 1), iron), ((21, 28, 4), (1, 9, 1), iron), ((30, 28, 4), (1, 9, 1), iron))
    m.bone('rattle', 'arm_right', (-26, 43, 0), ((-27, 34, 0), (1, 9, 1), wood), ((-31, 28, -1), (9, 6, 2), pale), ((-29, 27, -3), (5, 5, 1), wood), ((-29, 27, 2), (5, 5, 1), wood))
    m.bone('head', 'body', (0, 50, 0), ((-6, 50, -6), (12, 4, 12), weave, {'inflate': 0.6}), ((-6, 54, -6), (12, 5, 12), weave, {'front': both(spot(1, 0, 10, 5, VOID), eyes(1, 3, 3))}), ((-5, 59, -5), (10, 2, 10), weave))
    m.bone('hat', 'head', (0, 60, 0), ((-11, 60, -11), (22, 1, 22), straw), ((-5, 61, -5), (10, 4, 10), straw), ((-5, 61, -5), (10, 1, 10), red, {'inflate': 0.3}))
    m.bone('crow_a', 'arm_right', (-14, 48, 0), ((-16, 48, -3), (4, 4, 7), crow), ((-15, 51, -5), (3, 3, 3), crow, {'front': spot(1, 1, 1, 1, GLOW, True)}), ((-14, 52, -7), (1, 1, 2), brass), ((-15, 49, 4), (2, 1, 4), crow))
    m.bone('crow_b', 'hat', (4, 65, 2), ((2, 65, 0), (4, 4, 6), crow), ((3, 68, -2), (3, 3, 3), crow, {'front': spot(1, 1, 1, 1, GLOW, True)}), ((4, 69, -4), (1, 1, 2), brass))
    hems = lambda amount, s, base=0: {f'hem_{i}': {'r': swing(0, amount, s, i / 6, (base, 0, 0))} for i in range(6)}
    hang = lambda amount, s: {'lantern': {'r': swing(2, amount, s)}, 'rattle': {'r': swing(2, amount * 1.3, s, 0.3)}, 'cuff_left': {'r': swing(0, amount, s)}, 'cuff_right': {'r': swing(0, amount, s, 0.4)}}
    m.clip('idle', 4, pole={'r': swing(2, 2.5, 4)}, head={'r': swing(1, 24, 4)}, crow_a={'r': swing(1, 20, 4, 0.2)}, crow_b={'r': swing(1, 26, 4, 0.6)}, **hems(5, 4), **hang(5, 4))
    m.clip('walk', 0.7, pole={'p': {0: (0, 0, 0), 0.3: (0, 9, 0), 0.6: (0, 0, 0), 0.7: (0, -1, 0)}, 'r': {0: (6, 0, 4), 0.35: (-4, 0, -4), 0.7: (6, 0, 4)}}, head={'r': swing(0, 6, 0.7)}, **hems(26, 0.7), **hang(24, 0.7))
    m.clip('attack', 0.5, False, body={'r': {0: (0, 0, 0), 0.15: (0, -50, 0), 0.3: (0, 70, 0), 0.5: (0, 0, 0)}})
    m.clip('stunned', 2, pole={'r': swing(2, 6, 2, 0, (14, 0, 0))}, head={'r': {0: (30, 0, 10)}}, arm_left={'r': {0: (0, 0, -38)}}, arm_right={'r': {0: (0, 0, 38)}}, crow_a={'p': bob(5, 0.5) | {1: (0, 5, 0), 1.5: (0, 0, 0), 2: (0, 0, 0)}}, **hems(4, 2))
    m.clip('rattle_windup', 1.1, HOLD, arm_right={'r': {0: (0, 0, 0), 0.9: (0, 0, -80)}}, pole={'r': {0: (0, 0, 0), 0.9: (0, 0, -10)}}, rattle={'r': {0: (0, 0, 0), 0.9: (0, 0, 80)}}, **hems(8, 1.1))
    m.clip('rattle', 0.55, arm_right={'r': {0: (0, 0, -80), 0.15: (0, 0, -40), 0.55: (0, 0, -80)}}, rattle={'r': {0: (0, 0, 80), 0.1: (90, 0, 60), 0.2: (-90, 0, 60), 0.3: (90, 0, 60), 0.4: (-90, 0, 70), 0.55: (0, 0, 80)}}, pole={'p': {0: (0, 0, 0), 0.1: (0, -2, 0), 0.4: (0, 0, 0)}})
    m.clip('reap_windup', 1.2, HOLD, body={'r': {0: (0, 0, 0), 1: (0, -110, 0)}}, head={'r': {0: (0, 0, 0), 1: (0, 100, 0)}}, arm_left={'r': {0: (0, 0, 0), 1: (0, 0, 8)}}, **hems(6, 1.2))
    m.clip('reap', 0.5, body={'r': {0: (0, 0, 0), 0.5: (0, 360, 0)}}, lantern={'r': {0: (0, 0, 70)}}, rattle={'r': {0: (0, 0, -70)}}, cuff_left={'r': {0: (0, 0, 70)}}, cuff_right={'r': {0: (0, 0, -70)}}, **{f'hem_{i}': {'r': {0: (-40 if i < 3 else 40, 0, 0)}} for i in range(6)})
    m.clip('vault_windup', 1.3, HOLD, pole={'r': {0: (0, 0, 0), 1: (-24, 0, 0), 1.25: (-28, 0, 0), 1.3: (20, 0, 0)}, 'p': {0: (0, 0, 0), 1.1: (0, -10, 0), 1.3: (0, 0, 0)}}, arm_left={'r': {0: (0, 0, 0), 1.1: (0, 0, 30)}}, arm_right={'r': {0: (0, 0, 0), 1.1: (0, 0, -30)}})
    m.clip('vault', 1.3, pole={'r': {0: (30, 0, 0), 0.8: (-20, 0, 0), 1: (0, 0, 0), 1.3: (0, 0, 0)}, 'p': {0: (0, 0, 0), 0.9: (0, 0, 0), 1: (0, -7, 0), 1.3: (0, 0, 0)}}, arm_left={'r': swing(2, 40, 1.3)}, arm_right={'r': swing(2, -40, 1.3)}, **hems(40, 1.3))
    gather(m, arm_left={'r': {0: (0, 0, -70), 1: (0, 0, 20), 1.6: (0, 0, 0)}}, arm_right={'r': {0: (0, 0, 70), 1: (0, 0, -20), 1.6: (0, 0, 0)}}, lantern={'r': swing(2, 30, 2.2)})
    farewell(m, arm_left={'r': {0: (0, 0, 0), 1.2: (0, 0, -60)}}, arm_right={'r': {0: (0, 0, 0), 1.2: (0, 0, 60)}}, crow_a={'p': {0: (0, 0, 0), 1: (0, 0, 0), 3: (-60, 60, 0)}}, crow_b={'p': {0: (0, 0, 0), 1: (0, 0, 0), 3: (50, 70, 20)}})
    m.save(True)


def wheel(m, name, parent, x, y, z, radius):
    """Колесо: обід із восьми відрізків і шпиці."""
    m.bone(name, parent, (x, y, z), ((x - 1, y - radius, z - 1), (2, radius * 2, 2), wood), ((x - 1, y - 1, z - radius), (2, 2, radius * 2), wood), ((x - 2, y - 2, z - 2), (4, 4, 4), brass))
    for i in range(4):
        m.bone(f'{name}_rim_{i}', name, (x, y, z), ((x - 1, y + radius - 2, z - round(radius * 0.45)), (2, 2, round(radius * 0.9)), dark), ((x - 1, y - radius, z - round(radius * 0.45)), (2, 2, round(radius * 0.9)), dark), rotation=(45 * i, 0, 0))


def fair():
    m = Model('fair')
    m.bone('body', 'root', (0, 12, 0), ((-17, 10, -13), (34, 3, 26), dark), ((-15, 13, -11), (30, 15, 22), skirt, {'front': spot(12, 8, 6, 7, VOID)}), ((-16, 27, -12), (32, 2, 24), brass),
           *thread(-15, 24, -11, 6, 4), ((-13, 29, -9), (2, 8, 2), wood), ((11, 29, -9), (2, 8, 2), wood), ((-13, 29, 7), (2, 8, 2), wood), ((11, 29, 7), (2, 8, 2), wood), ((-3, 29, -3), (6, 9, 6), brass))
    for name, x, z in (('wheel_a', 18, -8), ('wheel_b', -18, -8), ('wheel_c', 18, 8), ('wheel_d', -18, 8)):
        wheel(m, name, 'root', x, 8, z, 8)
    m.bone('top', 'body', (0, 37, 0), ((-20, 37, -20), (40, 3, 40), awning), ((-15, 40, -15), (30, 4, 30), awning), ((-10, 44, -10), (20, 4, 20), awning), ((-5, 48, -5), (10, 4, 10), awning), ((-1, 52, -1), (2, 5, 2), dark))
    m.bone('flag', 'top', (0, 56, 0), ((0, 53, 0), (9, 4, 1), red))
    for i in range(4):
        m.bone(f'lights_{i}', 'top', (0, 37, 0), *[((x, 35, -20), (2, 2, 2), amber) for x in (-14, -5, 4, 13)], rotation=(0, 90 * i, 0))
    m.bone('horn', 'body', (0, 20, -11), ((-1, 19, -15), (3, 3, 5), brass), ((-3, 17, -18), (7, 7, 3), brass), ((-5, 15, -21), (11, 11, 3), brass, {'front': spot(2, 2, 7, 7, VOID)}), ((-7, 13, -22), (15, 15, 1), brass, {'front': both(spot(2, 2, 11, 11, VOID), eyes(5, 3, 4))}))
    for i in range(8):
        turn = 45 * i
        m.bone(f'spoke_{i}', 'top', (0, 38, 0), rotation=(0, turn, 0))
        m.bone(f'swing_{i}', f'spoke_{i}', (0, 38, -18), ((-2, 20, -18), (1, 18, 1), iron), ((2, 20, -18), (1, 18, 1), iron), ((-3, 18, -20), (7, 2, 5), red if i % 2 else wool), ((-3, 20, -16), (7, 4, 1), red if i % 2 else wool))
    seats = lambda angle, s, wave=4: {f'swing_{i}': {'r': swing(0, wave, s, i / 8, (angle, 0, 0))} for i in range(8)}
    wheels = lambda s, turns: {f'wheel_{c}': {'r': spin(0, turns, s)} for c in 'abcd'}
    m.clip('idle', 4, body={'p': bob(0.8, 4)}, horn={'r': swing(1, 14, 4)}, top={'r': spin(1, 0.25, 4)}, flag={'r': swing(1, 30, 4)}, **seats(6, 4))
    m.clip('walk', 1, body={'r': swing(2, 3, 1), 'p': bob(1.2, 0.5) | {1: (0, 0, 0)}}, horn={'r': swing(0, 6, 1)}, top={'r': spin(1, 0.125, 1)}, flag={'r': swing(1, 40, 1)}, **seats(12, 1, 10), **wheels(1, 1))
    m.clip('attack', 0.5, False, body={'r': {0: (0, 0, 0), 0.15: (-14, 0, 0), 0.28: (18, 0, 0), 0.5: (0, 0, 0)}}, horn={'s': {0: (1, 1, 1), 0.28: (1.4, 1.4, 1.5), 0.5: (1, 1, 1)}})
    m.clip('stunned', 2, body={'r': swing(2, 5, 2, 0, (10, 0, 8))}, horn={'r': {0: (44, 0, 0)}}, top={'r': {0: (8, 0, -10)}}, **seats(0, 2, 12))
    m.clip('hoops_windup', 1, HOLD, body={'r': {0: (0, 0, 0), 0.9: (-16, 0, 0)}}, horn={'r': {0: (0, 0, 0), 0.9: (-40, 0, 0)}, 's': {0: (1, 1, 1), 0.9: (1.25, 1.25, 1.1)}}, **seats(10, 1))
    m.clip('hoops', 0.4, body={'r': {0: (-14, 0, 0), 0.1: (-6, 0, 0), 0.4: (-14, 0, 0)}}, horn={'r': {0: (-50, 0, 0)}, 's': {0: (1.1, 1.1, 1), 0.08: (1.5, 1.5, 1.5), 0.4: (1.1, 1.1, 1)}}, **seats(14, 0.4))
    m.clip('swings_windup', 1.4, HOLD, top={'r': {0: (0, 0, 0), 0.5: (0, -30, 0), 1.4: (0, 200, 0)}}, body={'p': {0: (0, 0, 0), 1.4: (0, 3, 0)}}, **{f'swing_{i}': {'r': {0: (6, 0, 0), 1.4: (58, 0, 0)}} for i in range(8)})
    m.clip('swings', 1.35, top={'r': spin(1, 1, 1.35), 'p': {0: (0, 3, 0)}}, body={'r': swing(2, 2.5, 1.35), 'p': {0: (0, 3, 0)}}, flag={'r': {0: (0, 90, 0)}}, **{f'swing_{i}': {'r': {0: (76, 0, 0)}, 's': {0: (1, 2.2, 1)}} for i in range(8)})
    m.clip('roll_windup', 1.3, HOLD, body={'r': {0: (0, 0, 0), 0.6: (-10, 0, 0), 1.2: (-14, 0, 0), 1.3: (8, 0, 0)}, 'p': {0: (0, 0, 0), 1.2: (0, 0, 10), 1.3: (0, 0, 0)}}, wheel_a={'r': {0: (0, 0, 0), 1.3: (-720, 0, 0)}}, wheel_b={'r': {0: (0, 0, 0), 1.3: (-720, 0, 0)}}, wheel_c={'r': {0: (0, 0, 0), 1.3: (-720, 0, 0)}}, wheel_d={'r': {0: (0, 0, 0), 1.3: (-720, 0, 0)}})
    m.clip('roll', 0.4, body={'r': swing(2, 4, 0.4, 0, (9, 0, 0)), 'p': bob(1.6, 0.4)}, horn={'r': {0: (-10, 0, 0)}, 's': {0: (1.2, 1.2, 1.2)}}, **seats(-40, 0.4, 8), **wheels(0.4, 1))
    gather(m, top={'r': {0: (0, 0, 0), 2.2: (0, 360, 0)}}, horn={'s': {0: (0.6, 0.6, 0.6), 1.8: (1, 1, 1), 2: (1.6, 1.6, 1.4), 2.2: (1, 1, 1)}}, **seats(40, 2.2, 10))
    farewell(m, top={'r': {0: (0, 0, 0), 3: (0, 540, 0)}}, **seats(30, 3, 6))
    m.save(True)


def fair_tent():
    m = Model('fair_tent')
    m.bone('tent', 'root', (0, 0, 0), ((-15, 0, -13), (3, 30, 26), skirt), ((12, 0, -13), (3, 30, 26), skirt), ((-13, 0, 12), (26, 30, 3), skirt), ((-13, 24, -15), (26, 6, 3), skirt), ((-12, 0, 4), (24, 28, 2), void, {'front': eyes(7, 6, 5)}),
           ((-17, 30, -17), (34, 3, 34), awning), ((-12, 33, -12), (24, 5, 24), awning), ((-7, 38, -7), (14, 5, 14), awning), ((-3, 43, -3), (6, 4, 6), awning), ((-2, 47, -2), (4, 4, 4), amber))
    m.bone('flap_left', 'tent', (13, 12, -14), ((0, 0, -15), (13, 24, 2), skirt))
    m.bone('flap_right', 'tent', (-13, 12, -14), ((-13, 0, -15), (13, 24, 2), skirt))
    m.clip('idle', 2, tent={'s': {0: (1, 1, 1), 1: (1.02, 0.98, 1.02), 2: (1, 1, 1)}})
    m.clip('open', 0.5, HOLD, flap_left={'r': {0: (0, 0, 0), 0.5: (0, 110, 0)}}, flap_right={'r': {0: (0, 0, 0), 0.5: (0, -110, 0)}}, tent={'s': {0: (1, 1, 1), 0.25: (1.06, 1.05, 1.06), 0.5: (1, 1, 1)}})
    m.save(True)


def classroom():
    m = Model('classroom')
    m.bone('body', 'root', (0, 18, 0), ((-15, 22, -7), (30, 3, 16), wood), ((-14, 16, -6), (28, 6, 14), wood, {'front': spot(11, 2, 6, 2, BRASS)}), ((-14, 25, 4), (5, 3, 3), red), ((-14, 28, 4), (5, 2, 3), wool))
    legs4 = ('leg_a', 'leg_b', 'leg_c', 'leg_d')
    for name, x, z in zip(legs4, (12, -12, 12, -12), (-5, -5, 7, 7)):
        side, face = (1 if x > 0 else -1), (1 if z > 0 else -1)
        m.bone(name, 'root', (x, 18, z), ((x - 1, 8, z - 1), (3, 10, 3), pale))
        m.bone(name + '_shin', name, (x, 9, z), ((x - 1 + side * 2, 0, z - 1 + face * 2), (3, 10, 3), dark), ((x - 2 + side * 2, 0, z - 2 + face * 2), (5, 1, 5), iron))
    m.bone('board', 'body', (0, 26, -4), ((-18, 28, -6), (36, 24, 3), board, {'front': eyes(1, 14, 3, (240, 240, 232))}), ((-20, 26, -7), (40, 2, 5), wood), ((-20, 52, -7), (40, 2, 5), wood), ((-20, 28, -7), (2, 24, 5), wood), ((18, 28, -7), (2, 24, 5), wood),
           ((-6, 28, -8), (3, 1, 1), linen), ((4, 28, -8), (4, 1, 1), linen), ((9, 28, -9), (6, 2, 2), wool), *thread(18, 46, -7, 2, 5))
    m.bone('bell', 'board', (0, 58, -4), ((-1, 54, -5), (2, 5, 2), iron), ((-3, 55, -8), (6, 5, 3), brass))
    m.bone('pointer', 'board', (-20, 44, -4), ((-22, 42, -6), (3, 4, 4), brass), ((-21, 45, -5), (1, 30, 1), pale), ((-22, 73, -6), (3, 3, 3), red))
    m.bone('globe', 'board', (15, 54, -4), ((14, 54, -5), (2, 3, 2), brass), ((11, 57, -8), (8, 8, 8), wool, {'front': spot(2, 2, 3, 4, PATINA)}))
    m.bone('orbit', 'root', (0, 24, 0))
    for i, turn in enumerate((0, 120, 240)):
        m.bone(f'desk_{i}', 'orbit', (0, 24, 0), rotation=(0, turn, 0))
        m.bone(f'seat_{i}', f'desk_{i}', (0, 26, 32), ((-6, 28, 28), (12, 2, 8), wood), ((-5, 20, 29), (1, 8, 1), iron), ((4, 20, 29), (1, 8, 1), iron), ((-5, 20, 34), (1, 8, 1), iron), ((4, 20, 34), (1, 8, 1), iron), ((-2, 30, 30), (4, 1, 3), paper))
    seats = lambda s: {f'seat_{i}': {'p': swing(1, 3, s, i / 3), 'r': swing(2, 8, s, i / 3)} for i in range(3)}
    m.clip('idle', 4, body={'p': bob(0.8, 4)}, board={'r': swing(2, 1.5, 4)}, pointer={'r': swing(2, 8, 4)}, globe={'r': spin(1, 1, 4)}, orbit={'r': spin(1, 0.3333, 4)}, **seats(4))
    m.clip('walk', 0.8, body={'p': bob(1.2, 0.4) | {0.8: (0, 0, 0)}, 'r': swing(2, 3, 0.8)}, board={'r': swing(0, 3, 0.8)}, bell={'r': swing(2, 20, 0.8)}, globe={'r': spin(1, 1, 0.8)}, orbit={'r': {0: (0, 0, 0)}}, **legs(legs4, 28, 0.8))
    m.clip('attack', 0.5, False, board={'r': {0: (0, 0, 0), 0.15: (-18, 0, 0), 0.28: (34, 0, 0), 0.5: (0, 0, 0)}})
    m.clip('stunned', 2, body={'r': {0: (0, 0, 7)}, 'p': {0: (0, -4, 0)}}, board={'r': swing(0, 4, 2, 0, (-16, 0, 0))}, bell={'r': swing(2, 40, 0.5) | {2: (0, 0, 0)}}, pointer={'r': {0: (0, 0, 140)}}, orbit={'p': {0: (0, -18, 0)}})
    m.clip('chalk_windup', 0.9, HOLD, board={'r': {0: (0, 0, 0), 0.8: (-20, 0, 0)}}, pointer={'r': {0: (0, 0, 0), 0.8: (-50, 0, 20)}})
    m.clip('chalk', 0.45, board={'r': {0: (-6, 0, 0), 0.08: (12, 0, 0), 0.45: (-6, 0, 0)}}, pointer={'r': swing(0, 20, 0.45, 0, (-40, 0, 20))})
    m.clip('pointer_windup', 1.2, HOLD, pointer={'r': {0: (0, 0, 0), 1: (-50, 0, 0), 1.15: (-60, 0, 0), 1.2: (90, 0, -20)}, 's': {0: (1, 1, 1), 1: (1.4, 2.2, 1.4)}}, board={'r': {0: (0, 0, 0), 1: (0, 24, 0), 1.2: (0, -14, 0)}})
    m.clip('pointer', 0.8, pointer={'r': {0: (100, 0, -20)}, 's': {0: (1.4, 4.4, 1.4), 0.4: (1.4, 4.4, 1.4), 0.8: (1, 1, 1)}}, board={'r': {0: (6, -14, 0)}})
    m.clip('desks_windup', 1.1, HOLD, orbit={'p': {0: (0, 0, 0), 1: (0, 30, 0)}, 'r': {0: (0, 0, 0), 1.1: (0, 270, 0)}}, board={'r': {0: (0, 0, 0), 1: (-14, 0, 0)}})
    m.clip('desks', 0.6, orbit={'p': {0: (0, 34, 0)}, 'r': spin(1, 0.3333, 0.6)}, board={'r': swing(0, 5, 0.6, 0, (-14, 0, 0))}, bell={'r': swing(2, 26, 0.6)})
    m.clip('dictation_windup', 0.6, HOLD, pointer={'r': {0: (0, 0, 0), 0.6: (60, 0, -70)}}, board={'s': {0: (1, 1, 1), 0.6: (1.06, 1.06, 1)}})
    m.clip('dictation', 0.5, pointer={'r': swing(2, 14, 0.5, 0, (60, 0, -70))})
    gather(m, orbit={'r': {0: (0, 0, 0), 2.2: (0, 480, 0)}, 's': {0: (0.3, 0.3, 0.3), 1: (1, 1, 1)}}, bell={'r': swing(2, 30, 2.2)})
    farewell(m, orbit={'r': {0: (0, 0, 0), 3: (0, 300, 0)}}, bell={'r': swing(2, 24, 3)})
    m.save(True)


def switchman():
    m = Model('switchman')
    m.bone('cart', 'root', (0, 6, 0), ((-10, 5, -13), (20, 3, 26), dark), ((-11, 4, -14), (22, 2, 2), iron), ((-11, 4, 12), (22, 2, 2), iron), ((-7, 8, 6), (14, 6, 5), wood))
    for name, x, z in (('wheel_a', 9, -8), ('wheel_b', -9, -8), ('wheel_c', 9, 8), ('wheel_d', -9, 8)):
        wheel(m, name, 'cart', x, 4, z, 4)
    m.bone('body', 'cart', (0, 8, 0), ((-3, 8, -3), (6, 52, 6), iron), ((-4, 12, -4), (8, 2, 8), patina), ((-4, 20, -4), (8, 2, 8), patina),
           ((-8, 24, -5), (16, 24, 10), uniform, {'front': both(spot(3, 4, 1, 1, BRASS), spot(12, 4, 1, 1, BRASS), spot(3, 9, 1, 1, BRASS), spot(12, 9, 1, 1, BRASS), spot(3, 14, 1, 1, BRASS), spot(12, 14, 1, 1, BRASS))}),
           ((-4, 33, -7), (8, 8, 2), brass, {'front': spot(1, 1, 6, 6, PAPER)}), ((-10, 46, -6), (20, 4, 12), uniform), *thread(-3, 54, -3, 6, 6))
    m.bone('tail', 'body', (0, 25, 5), ((-8, 12, 4), (7, 13, 1), uniform), ((1, 12, 4), (7, 13, 1), uniform))
    m.bone('head', 'body', (0, 58, 0), ((-5, 58, -5), (10, 9, 10), iron, {'front': eyes(1, 4, 2)}), ((-4, 60, -8), (3, 5, 3), crimson), ((1, 60, -8), (3, 5, 3), green), ((-6, 67, -6), (12, 3, 12), uniform), ((-6, 66, -10), (12, 1, 4), crow), ((-2, 68, -7), (4, 2, 1), brass), ((-1, 70, -1), (2, 4, 2), iron))
    for side, name in ((1, 'left'), (-1, 'right')):
        near = 0 if side > 0 else -30
        m.bone(f'arm_{name}', 'body', (9 * side, 50, 0), ((9 * side - 3, 47, -3), (6, 6, 6), brass), ((9 * side + (near if side < 0 else 0), 47, -1), (30, 6, 2), columns(REDS, LINEN, 6)), ((9 * side + (30 if side > 0 else -34), 46, -1), (4, 8, 2), red))
    m.bone('lever', 'cart', (0, 8, -9), ((-1, 8, -10), (2, 14, 2), iron), ((-4, 21, -10), (8, 2, 2), wood))
    wheels = lambda s, turns: {f'wheel_{c}': {'r': spin(0, turns, s)} for c in 'abcd'}
    down = lambda left, right: {'arm_left': {'r': {0: (0, 0, left)}}, 'arm_right': {'r': {0: (0, 0, right)}}}
    m.clip('idle', 4, body={'r': swing(2, 1.5, 4)}, head={'r': swing(1, 26, 4)}, arm_left={'r': swing(2, 5, 4, 0, (0, 0, -56))}, arm_right={'r': swing(2, 5, 4, 0.3, (0, 0, 56))}, tail={'r': swing(0, 6, 4, 0, (4, 0, 0))}, lever={'r': swing(0, 5, 4)})
    m.clip('walk', 0.8, body={'r': swing(0, 4, 0.8, 0, (4, 0, 0))}, lever={'r': swing(0, 30, 0.8)}, arm_left={'r': swing(2, 8, 0.8, 0, (0, 0, -60))}, arm_right={'r': swing(2, 8, 0.8, 0.5, (0, 0, 60))}, tail={'r': swing(0, 14, 0.8, 0, (24, 0, 0))}, **wheels(0.8, 1))
    m.clip('attack', 0.5, False, body={'r': {0: (0, 0, 0), 0.15: (-10, 0, 0), 0.3: (16, 0, 0), 0.5: (0, 0, 0)}}, arm_right={'r': {0: (0, 0, 56), 0.15: (0, 0, -40), 0.3: (0, 60, 60), 0.5: (0, 0, 56)}})
    m.clip('stunned', 2, body={'r': swing(2, 4, 2, 0, (0, 0, 14))}, head={'r': swing(1, 60, 2, 0, (20, 0, 0))}, tail={'r': {0: (4, 0, 0)}}, **down(-88, 88))
    m.clip('signal_left_windup', 1.2, HOLD, arm_left={'r': {0: (0, 0, -56), 0.8: (0, 0, 70)}, 's': {0: (1, 1, 1), 1: (1.7, 1.3, 1.3)}}, arm_right={'r': {0: (0, 0, 56)}}, body={'r': {0: (0, 0, 0), 1: (0, 0, 8)}})
    m.clip('signal_left', 0.7, arm_left={'r': {0: (0, 0, -40), 0.1: (0, 0, -62), 0.7: (0, 0, -56)}, 's': {0: (3, 1.5, 1.5), 0.7: (2, 1.3, 1.3)}}, arm_right={'r': {0: (0, 0, 40)}}, body={'r': {0: (0, 0, -12)}})
    m.clip('signal_right_windup', 1.2, HOLD, arm_right={'r': {0: (0, 0, 56), 0.8: (0, 0, -70)}, 's': {0: (1, 1, 1), 1: (1.7, 1.3, 1.3)}}, arm_left={'r': {0: (0, 0, -56)}}, body={'r': {0: (0, 0, 0), 1: (0, 0, -8)}})
    m.clip('signal_right', 0.7, arm_right={'r': {0: (0, 0, 40), 0.1: (0, 0, 62), 0.7: (0, 0, 56)}, 's': {0: (3, 1.5, 1.5), 0.7: (2, 1.3, 1.3)}}, arm_left={'r': {0: (0, 0, -40)}}, body={'r': {0: (0, 0, 12)}})
    m.clip('handcar_windup', 1.1, HOLD, body={'r': {0: (0, 0, 0), 0.9: (-16, 0, 0), 1.1: (14, 0, 0)}}, cart={'p': {0: (0, 0, 0), 0.9: (0, 0, 8), 1.1: (0, 0, 0)}}, lever={'r': {0: (0, 0, 0), 0.3: (40, 0, 0), 0.6: (-40, 0, 0), 0.9: (40, 0, 0)}}, **down(-70, 70))
    m.clip('handcar', 0.3, body={'r': swing(2, 4, 0.3, 0, (18, 0, 0))}, lever={'r': swing(0, 40, 0.3)}, tail={'r': {0: (60, 0, 0)}}, **down(-20, 20), **wheels(0.3, 1))
    m.clip('trolley_windup', 1, HOLD, arm_left={'r': {0: (0, 0, -56), 0.8: (0, 0, 78)}}, arm_right={'r': {0: (0, 0, 56), 0.8: (0, 0, -78)}}, head={'r': {0: (0, 0, 0), 0.8: (-20, 0, 0)}})
    m.clip('trolley', 0.5, arm_left={'r': swing(2, 10, 0.5, 0, (0, 0, 60))}, arm_right={'r': swing(2, 10, 0.5, 0.5, (0, 0, -60))}, head={'r': {0: (-20, 0, 0)}})
    gather(m, arm_left={'r': {0: (0, 0, -88), 1: (0, 0, 0), 2: (0, 0, 60)}}, arm_right={'r': {0: (0, 0, 88), 1: (0, 0, 0), 2: (0, 0, -60)}}, head={'r': {0: (0, 0, 0), 2.2: (0, 360, 0)}})
    farewell(m, arm_left={'r': {0: (0, 0, -56), 1.2: (0, 0, 0)}}, arm_right={'r': {0: (0, 0, 56), 1.2: (0, 0, 0)}})
    m.save(True)


def silent():
    m = Model('silent')
    posts = ('post_a', 'post_b', 'post_c', 'post_d')
    for name, x, z in zip(posts, (13, -13, 13, -13), (-13, -13, 13, 13)):
        side, face = (1 if x > 0 else -1), (1 if z > 0 else -1)
        m.bone(name, 'root', (x, 40, z), ((x - 2, 20, z - 2), (5, 22, 5), dark))
        m.bone(name + '_foot', name, (x, 21, z), ((x - 1 + side, 0, z - 1 + face), (4, 22, 4), wood), ((x - 3 + side, 0, z - 3 + face), (8, 3, 8), stone), ((x - 2 + side, 9, z - 2 + face), (6, 2, 6), iron))
    m.bone('body', 'root', (0, 40, 0), ((-17, 36, -17), (34, 4, 34), dark), ((-15, 40, -15), (30, 20, 30), grain(PALE, 6)), ((-16, 40, -16), (3, 20, 3), dark), ((13, 40, -16), (3, 20, 3), dark), ((-16, 40, 13), (3, 20, 3), dark), ((13, 40, 13), (3, 20, 3), dark),
           ((-18, 60, -18), (36, 3, 36), roof), ((-14, 63, -14), (3, 18, 3), dark), ((11, 63, -14), (3, 18, 3), dark), ((-14, 63, 11), (3, 18, 3), dark), ((11, 63, 11), (3, 18, 3), dark), ((-12, 63, -12), (24, 2, 24), wood))
    m.bone('shutter_left', 'body', (9, 50, -15), ((0, 42, -17), (9, 15, 2), wood))
    m.bone('shutter_right', 'body', (-9, 50, -15), ((-9, 42, -17), (9, 15, 2), wood))
    m.bone('lock', 'body', (0, 51, -17), ((-3, 45, -19), (6, 6, 2), brass, {'front': spot(2, 2, 2, 3, VOID)}), ((-2, 51, -19), (4, 3, 1), iron), ((-10, 49, -18), (20, 2, 1), iron))
    # Замість дзвона під дахом висить темрява, і в ній дві насічки.
    m.bone('gap', 'body', (0, 79, 0), ((-6, 68, -6), (12, 10, 12), void, {'front': eyes(3, 4, 4, (190, 222, 255))}), ((-7, 66, -7), (14, 3, 14), void), ((-1, 78, -1), (2, 3, 2), iron))
    m.bone('rope', 'gap', (0, 67, 0), ((-1, 56, -1), (2, 11, 2), straw), *thread(-1, 60, -1, 2, 2), ((-2, 53, -2), (4, 3, 4), straw))
    m.bone('roof', 'body', (0, 81, 0), ((-19, 81, -19), (38, 3, 38), roof), ((-15, 84, -15), (30, 4, 30), roof), ((-11, 88, -11), (22, 4, 22), roof), ((-7, 92, -7), (14, 5, 14), roof), ((-3, 97, -3), (6, 6, 6), roof), ((-1, 103, -1), (2, 6, 2), brass), ((-4, 107, -1), (8, 1, 2), brass))
    step = {name: {'r': swing(0, 18, 1.6, 0.25 if i in (0, 3) else 0.75)} for i, name in enumerate(posts)}
    m.clip('idle', 5, body={'p': bob(1, 5), 'r': swing(2, 1, 5)}, gap={'r': swing(2, 7, 5)}, rope={'r': swing(2, 14, 5, 0.1)}, lock={'r': swing(2, 2, 5)})
    m.clip('walk', 1.6, body={'p': bob(2, 0.8) | {1.6: (0, 0, 0)}, 'r': swing(2, 4, 1.6)}, gap={'r': swing(2, 16, 1.6)}, rope={'r': swing(2, 26, 1.6, 0.1)}, **step)
    m.clip('attack', 0.6, False, body={'r': {0: (0, 0, 0), 0.2: (-8, 0, 0), 0.35: (12, 0, 0), 0.6: (0, 0, 0)}}, post_a={'r': {0: (0, 0, 0), 0.2: (-50, 0, 0), 0.35: (14, 0, 0), 0.6: (0, 0, 0)}})
    crouched = lambda angle: {name: {'r': {0: (angle if i < 2 else -angle, 0, 0)}} for i, name in enumerate(posts)}
    m.clip('stunned', 2, body={'p': {0: (0, -5, 0)}, 'r': swing(2, 3, 2, 0, (5, 0, 0))}, shutter_left={'r': {0: (0, 115, 0)}}, shutter_right={'r': {0: (0, -115, 0)}}, lock={'p': {0: (0, -8, -3)}, 'r': swing(2, 12, 2)}, gap={'r': swing(2, 26, 2)}, **crouched(-16))
    m.clip('stomp_windup', 1.3, HOLD, body={'r': {0: (0, 0, 0), 1: (-14, 0, 0), 1.3: (3, 0, 0)}, 'p': {0: (0, 0, 0), 1: (0, 6, 0), 1.3: (0, -3, 0)}}, post_a={'r': {0: (0, 0, 0), 1: (-46, 0, 0), 1.3: (0, 0, 0)}}, post_b={'r': {0: (0, 0, 0), 1: (-46, 0, 0), 1.3: (0, 0, 0)}}, gap={'r': {0: (0, 0, 0), 1: (30, 0, 0), 1.3: (-30, 0, 0)}})
    m.clip('stomp', 0.75, body={'p': {0: (0, -4, 0), 0.4: (0, 5, 0), 0.7: (0, 5, 0), 0.75: (0, -4, 0)}, 'r': {0: (4, 0, 0), 0.4: (-6, 0, 0), 0.75: (4, 0, 0)}}, post_a={'r': {0: (0, 0, 0), 0.45: (-34, 0, 0), 0.75: (0, 0, 0)}}, post_b={'r': {0: (0, 0, 0), 0.45: (-34, 0, 0), 0.75: (0, 0, 0)}})
    m.clip('lash_windup', 1.2, HOLD, rope={'r': {0: (0, 0, 0), 1.1: (0, 0, -80)}, 's': {0: (1, 1, 1), 1.1: (1.3, 2.4, 1.3)}}, body={'r': {0: (0, 0, 0), 1.1: (0, 0, -7)}, 'p': {0: (0, 0, 0), 1.1: (0, -4, 0)}})
    m.clip('lash', 1.8, rope={'s': {0: (0, 0, 0)}}, gap={'r': spin(1, 1, 1.8)}, body={'p': {0: (0, -4, 0)}, 'r': swing(2, 4, 1.8)})
    m.clip('hush_windup', 1.7, HOLD, shutter_left={'r': {0: (0, 0, 0), 1.5: (0, 40, 0), 1.7: (0, 125, 0)}}, shutter_right={'r': {0: (0, 0, 0), 1.5: (0, -40, 0), 1.7: (0, -125, 0)}}, lock={'s': {0: (1, 1, 1), 1.4: (1, 1, 1), 1.5: (0, 0, 0)}}, body={'s': {0: (1, 1, 1), 1.5: (0.92, 1.04, 0.92), 1.7: (1.08, 0.98, 1.08)}}, gap={'s': {0: (1, 1, 1), 1.5: (0.6, 0.6, 0.6), 1.7: (1.5, 1.5, 1.5)}})
    m.clip('hush', 0.5, shutter_left={'r': {0: (0, 125, 0)}}, shutter_right={'r': {0: (0, -125, 0)}}, lock={'s': {0: (0, 0, 0)}}, gap={'s': {0: (1.5, 1.5, 1.5), 0.5: (1, 1, 1)}})
    m.clip('shingles_windup', 1, HOLD, roof={'p': {0: (0, 0, 0), 0.9: (0, 5, 0)}, 'r': {0: (0, 0, 0), 0.9: (0, 30, 0)}}, body={'p': {0: (0, 0, 0), 0.9: (0, -5, 0)}})
    m.clip('shingles', 0.35, roof={'p': swing(1, 2, 0.35, 0, (0, 4, 0)), 'r': swing(1, 14, 0.35)}, body={'r': swing(2, 2, 0.35)})
    gather(m, roof={'p': {0: (0, 0, 0), 1: (0, 0, 0), 1.6: (0, 7, 0), 2: (0, 0, 0)}}, gap={'s': {0: (0, 0, 0), 1.4: (0.3, 0.3, 0.3), 2: (1.4, 1.4, 1.4), 2.2: (1, 1, 1)}})
    farewell(m, shutter_left={'r': {0: (0, 0, 0), 1: (0, 120, 0)}}, shutter_right={'r': {0: (0, 0, 0), 1: (0, -120, 0)}}, lock={'p': {0: (0, 0, 0), 0.8: (0, -46, -4)}}, gap={'r': swing(2, 40, 3)})
    m.save(True)


for build in (field_watch, fair, fair_tent, classroom, switchman, silent):
    build()


# --- Предмети: малюнок літерами, кожна літера це колір ---
INKS = {'.': None, 'k': (34, 28, 30), 'w': (150, 112, 72), 'W': (112, 80, 52), 'p': (214, 190, 148), 's': (214, 178, 98), 'S': (170, 134, 64), 'b': (204, 158, 82), 'B': (146, 106, 48), 'r': (184, 66, 50), 'R': (128, 42, 36),
        'l': (240, 234, 218), 'L': (196, 188, 170), 'g': (92, 158, 134), 'G': (56, 104, 88), 'n': (60, 78, 100), 'N': (38, 50, 66), 'c': (48, 48, 64), 'C': (28, 28, 38), 'y': (255, 214, 122), 'h': (255, 240, 200), 'i': (120, 128, 128), 'I': (76, 82, 84), 'o': (240, 130, 70), 'v': (150, 190, 230)}
ITEMS = {
    'reminder_field_watch': '''......ssss......
.....sSssSs.....
......s..s......
.....ss.ss......
....rrrrr.......
.....ssSs.......
....sSssSs......
...ssSsSss......
...sSssSsSs.....
..sssSsSssS.....
..sSssSssSs.....
.sssSssSsSss....
.sSssSssSssS....
.s.Ss.sS.s.S....
.s..s..s..s.....
................''',
    'reminder_fair': '''................
......rrr.......
....rrlllrr.....
...rlllrllll....
..rllrllllrlr...
..llllllrllll...
..rlrlllllrlr...
...lllllllll....
...WrlrlrlrW....
....W.....W.....
....W.....W.....
....wwwwwww.....
....wBwwwBw.....
....wwwwwww.....
................
................''',
    'reminder_classroom': '''................
.....bb.........
....bbbb........
...bByybb.......
...bByybb.......
...bByybb.......
..bbByybbb......
.bbbbbbbbbb.....
.BBBBBBBBBB.....
.....yy.........
.....BB..rr.....
........r..r....
.........rr.....
........r..r....
................
................''',
    'reminder_switchman': '''................
..LLLLLLLLLLL...
..LllllllllllL..
..LlnnnllnnlL...
..LlllllllllL...
..LlnnnnnlllL...
..Lllllllll.l...
..LlnnlnnnlL....
..LlllllllllL...
..LrrrlllnnlL...
..LrRrlllllllL..
..LrrrllnnnlL...
..LlllllllllL...
..LL.LLL.LLL....
................
................''',
    'reminder_silent': '''.......ii.......
......i..i......
......i..i......
.......ii.......
......bbbb......
.....bBbbbb.....
.....bBbbbb.....
....bbBkbbbb....
....bBbkkbbb....
....bBbbkbbb....
...bbBbkkbbbb...
...bBbbkbbbbb...
..bbbbbbkbbbbb..
..BBBBBkkBBBBB..
........k.......
................''',
    'crow_feather': '''.............cc.
...........cccC.
.........cccCc..
........ccCCcc..
.......ccCccc...
......ccCccc....
.....ccCccc.....
....ccCccC......
....cCccc.......
...cCcccr.......
...Ccc.r.r......
..Lcc...r.......
..L.............
.L..............
L...............
................''',
    'fair_ticket': '''................
................
................
.rrrrrrrrrrrr...
.rllllrllllllr..
..lrrllrlrrll...
.rlrrlrllllllr..
..lllllrlrrrl...
.rlrrlrllllllr..
..llllllrlrrl...
.rrrrrrrrrrrrr..
................
................
................
................
................''',
    'chalk_stub': '''................
................
..........ll....
.........lhll...
........lhllL...
.......lhllL....
......lhllL.....
.....rrllL......
....rRrrL.......
....vrRr........
...vhvr.........
...vvvL.........
...L.L..........
..L..L..........
................
................''',
    'signal_lens': '''................
.....iiiiii.....
....iIIIIIIi....
...iIrrrrrrIi...
..iIroohhorrIi..
..iIrohhoorrIi..
..iIroohoorrIi..
..iIroooorrrIi..
..iIrroorrrRIi..
..iIrrrrrrRRIi..
...iIrrrRRRIi...
....iIIIIIIi....
.....iiiiii.....
......bBBb......
.......bb.......
................''',
    'torn_rope': '''.....sS.........
.....Ss.........
.....sS.........
....rrrr........
...r.sS.r.......
...r.Ss.rr......
....rrrr........
.....sS.........
.....Ss.........
.....sSs........
....sSsS........
....S.s.s.......
...s..S.s.......
...s.s...S......
.....s..........
................'''}


def item(name, art):
    rows = [row.ljust(16, '.')[:16] for row in art.split('\n')]
    img = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if INKS[letter]:
                img[y, x] = (*[min(255, int(c * rng.uniform(0.94, 1.06))) for c in INKS[letter]], 255)
    # Темний обрис знизу й праворуч, щоб річ не губилася на світлому тлі.
    solid = img[..., 3] > 0
    for y in range(16):
        for x in range(16):
            if not solid[y, x] and (y and solid[y - 1, x] or x and solid[y, x - 1]):
                img[y, x] = (30, 24, 24, 255)
    Image.fromarray(img, 'RGBA').save(path(f'textures/item/{name}.png'))
    model = {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'bellwardens:item/{name}'}}
    json.dump(model, open(path(f'models/item/{name}.json'), 'w'), indent=2)


for name, art in ITEMS.items():
    item(name, art)
for name in ('field_watch', 'fair', 'classroom', 'switchman', 'silent'):
    json.dump({'parent': 'minecraft:item/template_spawn_egg'}, open(path(f'models/item/{name}_spawn_egg.json'), 'w'), indent=2)


# --- Смуга боса: карбована мідь, між насічками лишається місце для здоров'я ---
def boss_bar():
    img = np.zeros((64, 256, 4))
    w, h, left, top, inner, tall = 216, 20, 10, 7, 196, 6
    def put(x, y, color, alpha=255):
        if 0 <= x < 256 and 0 <= y < 64:
            img[y, x] = (*color, alpha)
    for x in range(left - 3, left + inner + 3):
        for dy, tone_ in ((-3, 0.45), (-2, 1.15), (-1, 0.7), (tall, 0.8), (tall + 1, 1), (tall + 2, 0.4)):
            base = PATINA[(x * 7 + dy) % 4] if (x // 9 + dy) % 5 else BRASS[x % 4]
            put(x, top + dy, np.clip(base * tone_, 0, 255))
        if x % 12 == 4:
            put(x, top - 2, (240, 190, 100))
            put(x, top + tall + 1, (240, 190, 100))
    # Торці: два дзвоники, повернуті боком.
    profile = (2, 3, 3, 4, 4, 5, 6, 7, 7)
    for side in (0, 1):
        for i, half in enumerate(profile):
            x = i if side == 0 else w - 1 - i
            for y in range(top + tall // 2 - half, top + tall // 2 + half):
                edge = y in (top + tall // 2 - half, top + tall // 2 + half - 1) or i in (0, len(profile) - 1)
                put(x, y, BRASS[(x + y) % 4] * (0.5 if edge else 1.1 if y < top + 2 else 0.85))
    # Посередині згори знак із насічок.
    cx = w // 2
    for dy in range(-6, 0):
        for dx in range(-5 - dy // 2 * 0, 6):
            if abs(dx) <= 5 + dy // 2 + 2 and top + dy >= 0:
                put(cx + dx, top + dy, BRASS[(dx + dy) % 4] * (0.55 if abs(dx) == 5 + dy // 2 + 2 or dy == -6 else 1))
    for dx, dy in ((0, -5), (0, -4), (0, -3), (0, -2), (-2, -4), (2, -3)):
        put(cx + dx, top + dy, (40, 30, 26))
    for x in range(inner):
        for y in range(tall):
            value = (1.0, 0.95, 0.84, 0.78, 0.7, 0.58)[y] * (0.88 if (x + y) % 7 == 0 else 1)
            put(x, 32 + y, np.array((255, 255, 255)) * value)
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA').save(path('textures/gui/boss_bar.png'))


boss_bar()


def codex_icon():
    """Сьома іконка кодексу: дзвіниця без дзвона. Решта рядка лишається, як була."""
    file = path('textures/gui/codex/icons.png')
    old = Image.open(file).convert('RGBA')
    new = Image.new('RGBA', (112, 16))
    new.paste(old.crop((0, 0, 96, 16)), (0, 0))
    art = '''.......##.......
......####......
.....######.....
....########....
...##########...
....#......#....
....#..##..#....
....#..##..#....
....#......#....
...##########...
....########....
....#..##..#....
...##..##..##...
...#...##...#...
..##........##..
..#..........#..'''.split('\n')
    for y, row in enumerate(art):
        for x, letter in enumerate(row):
            if letter == '#':
                new.putpixel((96 + x, y), (255, 255, 255, 255))
    new.save(file)


codex_icon()


# --- Дані: здобич, рецепти нагадувань, види тіл ---
def data(name, value):
    file = 'src/main/resources/data/' + name
    os.makedirs(os.path.dirname(file), exist_ok=True)
    json.dump(value, open(file, 'w'), indent=2)


def loot(name, trophy, bronze, extra, count):
    pool = lambda item_, low, high: {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item_, 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]}]}
    data(f'bellwardens/loot_table/entities/{name}.json', {'type': 'minecraft:entity', 'pools': [pool('bellwardens:' + trophy, 1, 1), pool('bellwardens:bell_bronze_ingot', *bronze), pool(extra, *count)]})


loot('field_watch', 'crow_feather', (5, 8), 'minecraft:hay_block', (4, 8))
loot('fair', 'fair_ticket', (5, 8), 'minecraft:gold_ingot', (4, 9))
loot('classroom', 'chalk_stub', (6, 9), 'minecraft:book', (4, 8))
loot('switchman', 'signal_lens', (6, 9), 'minecraft:iron_ingot', (8, 14))
loot('silent', 'torn_rope', (10, 16), 'minecraft:amethyst_shard', (8, 14))


def recipe(name, rows, key):
    data(f'bellwardens/recipe/reminder_{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'result': {'id': f'bellwardens:reminder_{name}'},
                                                     'key': {k: {'tag': v[1:]} if v[0] == '#' else {'item': v} for k, v in key.items()}})


recipe('field_watch', ['HHH', 'RCR', 'HHH'], {'H': 'minecraft:wheat', 'R': 'minecraft:string', 'C': 'bellwardens:raw_chime'})
recipe('fair', ['WGW', 'SCS', 'WSW'], {'W': '#minecraft:wool', 'G': 'minecraft:gold_ingot', 'S': 'minecraft:sugar', 'C': 'bellwardens:raw_chime'})
recipe('classroom', [' B ', 'PCP', ' K '], {'B': 'bellwardens:bell_bronze_ingot', 'P': 'minecraft:paper', 'K': 'minecraft:book', 'C': 'bellwardens:raw_chime'})
recipe('switchman', ['PPP', 'ICI', 'PRP'], {'P': 'minecraft:paper', 'I': 'minecraft:iron_ingot', 'R': 'minecraft:rail', 'C': 'bellwardens:raw_chime'})
recipe('silent', ['BSB', 'BCB', 'B B'], {'B': 'bellwardens:bell_bronze_ingot', 'S': 'minecraft:string', 'C': 'minecraft:echo_shard'})
KINDS = ['bellwardens:' + name for name in ('field_watch', 'fair', 'classroom', 'switchman', 'silent')]
data('minecraft/tags/entity_type/can_breathe_under_water.json', {'values': KINDS})
data('minecraft/tags/entity_type/fall_damage_immune.json', {'values': KINDS})
data('c/tags/entity_type/bosses.json', {'values': KINDS})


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


def pluck(freq, seconds, bright=0.5):
    """Щипок струни: шум у петлі, яка щоразу глухне."""
    n, period = int(RATE * seconds), max(2, int(RATE / freq))
    loop_ = rng.uniform(-1, 1, period)
    out = np.empty(n)
    for start in range(0, n, period):
        piece = loop_[:min(period, n - start)]
        out[start:start + len(piece)] = piece
        loop_ = 0.996 * (bright * loop_ + (1 - bright) * np.roll(loop_, 1))
    return out


def organ(freq, seconds, detune=0.006):
    """Розладнана катеринка: дві труби, що не сходяться."""
    t = tone(seconds)
    wave = sum(a * (np.sin(2 * np.pi * freq * k * t) + np.sin(2 * np.pi * freq * (1 + detune) * k * t + 1)) for k, a in ((1, 1), (2, 0.5), (3, 0.35), (4, 0.2), (6, 0.12)))
    return shape(wave, [0, 0.02, max(0.03, seconds - 0.05), seconds], [0, 1, 0.8, 0])


def recorder(freq, seconds):
    t = tone(seconds)
    phase = 2 * np.pi * freq * t + 0.12 * np.sin(2 * np.pi * 5.2 * t) * np.minimum(1, t * 3)
    return shape(np.sin(phase) + 0.22 * np.sin(2 * phase) + 0.05 * noise(seconds, 1200, 5000), [0, 0.05, max(0.06, seconds - 0.08), seconds], [0, 1, 0.75, 0])


def pad(freqs, seconds, edge=0.8):
    t = tone(seconds)
    wave = sum(np.sin(2 * np.pi * f * k * t * (1 + d)) / k ** 1.6 for f in freqs for k in (1, 2, 3) for d in (-0.002, 0.0023))
    return shape(wave, [0, edge, max(edge + 0.01, seconds - edge), seconds], [0, 1, 1, 0])


def brass_note(freq, seconds):
    t = tone(seconds)
    grow = np.minimum(1, t * 14)
    return shape(sum(np.sin(2 * np.pi * freq * k * t) / k * grow ** k for k in range(1, 9)), [0, 0.03, max(0.04, seconds - 0.06), seconds], [0, 1, 0.6, 0])


def note(name):
    """Нота з назвою на кшталт D4 або F#3."""
    return 440 * 2 ** (('C C#D D#E F F#G G#A A#B '.index(name[:-1].ljust(2)) // 2 + 12 * int(name[-1]) - 57) / 12)


def drum(freq=62):
    return thump(freq, 0.5, 9)


def shaker():
    return noise(0.09, 4000, 11000) * np.exp(-tone(0.09) * 45)


def music(name, length, events, peak=0.55):
    """Музика без шва: хвости звуків переходять на початок."""
    n = int(RATE * length)
    mix = np.zeros(n)
    for wave, start, gain in events:
        np.add.at(mix, (int(start * RATE) + np.arange(len(wave))) % n, wave / np.abs(wave).max() * gain)
    # М'яке стискання, щоб удари не глушили мелодію.
    mix = np.tanh(mix / np.abs(mix).max() * 2.2)
    write(mix, f'music/boss/{name}.ogg', peak)


def line(text, beat, start, voice, gain, hold=0.92):
    """Мелодія рядком: «D4:1 F4:0.5 -:1», де число це тривалість у долях."""
    events, at = [], start
    for word in text.split():
        name, beats = word.split(':')
        if name != '-':
            events.append((voice(note(name), max(0.08, float(beats) * beat * hold)), at, gain))
        at += float(beats) * beat
    return events


def field_music():
    beat, bar = 60 / 104, 5 * 60 / 104
    events = []
    bass = ('D2', 'D2', 'A#1', 'C2', 'D2', 'F2', 'G2', 'A1') * 2
    first = 'D4:1 F4:0.5 G4:0.5 A4:2 G4:1 F4:1 E4:0.5 F4:0.5 D4:3 F4:1 G4:0.5 A4:0.5 A#4:2 A4:1 G4:1.5 E4:0.5 C4:3'
    second = 'A4:1.5 C5:0.5 D5:2 C5:1 A4:1 G4:1 F4:3 G4:1 A4:0.5 G4:0.5 F4:2 E4:1 E4:1 C#4:1 D4:3'
    for i, root in enumerate(bass):
        at = i * bar
        for step in (0, 1.5, 3, 4):
            events.append((pluck(note(root), 1.2, 0.4), at + step * beat, 0.7))
        events += [(drum(58), at, 0.9), (drum(70), at + 3 * beat, 0.6)]
        # Калатало: сухе дерево на слабких долях.
        events += [(tick(700 + 90 * (k % 3), 0.07), at + k * beat / 2, 0.16 if k % 2 else 0.3) for k in range(10) if k not in (0, 6)]
        events.append((pad([note(root) * 2, note(root) * 3], bar * 1.05), at, 0.22))
    events += line(first, beat, 0, recorder, 0.5) + line(second, beat, 4 * bar, recorder, 0.55)
    events += line(first, beat, 8 * bar, lambda f, s: pluck(f, s + 0.6, 0.55), 0.55) + line(second, beat, 12 * bar, lambda f, s: recorder(f * 2, s) + 0.7 * recorder(f, s), 0.55)
    music('field_watch', 16 * bar, events)


def fair_music():
    beat = 60 / 168
    bar = 3 * beat
    events = []
    chords = (('G2', 'A#3', 'D4'), ('G2', 'A#3', 'D4'), ('D2', 'F#3', 'C4'), ('D2', 'A3', 'C4'), ('C2', 'D#3', 'G3'), ('G2', 'A#3', 'D4'), ('A2', 'C#4', 'G3'), ('D2', 'F#3', 'C4')) * 4
    for i, (low, a, b) in enumerate(chords):
        at = i * bar
        events.append((organ(note(low), beat * 0.9), at, 0.55))
        for k in (1, 2):
            events.append((organ(note(a), beat * 0.5) + organ(note(b), beat * 0.5), at + k * beat, 0.32))
        events += [(drum(66), at, 0.55), (shaker(), at + beat, 0.2), (shaker(), at + 2 * beat, 0.2)]
        if i % 8 == 7:
            events.append((glassy(1568, 1.4, 4), at, 0.25))
    tune = 'D5:2 A#4:1 G4:2 A4:1 A#4:1 A4:1 G4:1 F#4:3 D5:2 C5:1 A4:2 F#4:1 G4:1 A4:1 A#4:1 G4:3'
    tune2 = 'G5:1 F#5:1 G5:1 D5:3 D#5:1 D5:1 C5:1 A#4:3 C5:1 D5:1 D#5:1 C#5:2 A4:1 D5:1 C5:1 A4:1 G4:3'
    tune3 = 'G4:3 A#4:3 A4:3 F#4:3 D#5:3 D5:3 C#5:2 A4:1 D5:3'
    events += line(tune, beat, 0, organ, 0.5, 0.8) + line(tune, beat, 8 * bar, lambda f, s: organ(f, s) + 0.4 * organ(f * 2, s, 0.011), 0.5, 0.8)
    events += line(tune2, beat, 16 * bar, lambda f, s: organ(f, s, 0.012), 0.5, 0.8) + line(tune3, beat, 24 * bar, organ, 0.45) + line(tune3, beat, 24 * bar + beat / 2, lambda f, s: glassy(f * 2, 0.9, 5), 0.2)
    music('fair', 32 * bar, events)


def class_music():
    beat = 60 / 116
    bar = 4 * beat
    events = []
    roots = ('E2', 'E2', 'C2', 'B1', 'E2', 'G2', 'A2', 'B1') * 2
    scale = ('E4', 'F#4', 'G4', 'A4', 'B4', 'C5', 'D5', 'E5')
    for i, root in enumerate(roots):
        at = i * bar
        # Гама, яку хтось розучує й раз по раз збивається.
        order = [0, 1, 2, 3, 4, 3, 2, 1] if i % 2 == 0 else [4, 5, 6, 7, 6, 4, 2, 0]
        for k, degree in enumerate(order):
            wrong = i % 4 == 3 and k == 5
            events.append((pluck(note(scale[degree]) * (1.06 if wrong else 1), 1, 0.62), at + k * beat / 2, 0.42))
        events += [(pluck(note(root), 1.6, 0.35), at + k * beat, 0.65) for k in (0, 1.5, 2.5)]
        events += [(drum(54), at, 0.85), (drum(54), at + 2.5 * beat, 0.6), (clang(310, 0.25, 14), at + beat, 0.16), (clang(310, 0.25, 14), at + 3 * beat, 0.2)]
        events += [(noise(0.12, 2500, 7000) * np.exp(-tone(0.12) * 30), at + k * beat / 4, 0.1 if k % 4 else 0.16) for k in range(16)]
        events.append((pad([note(root) * 2, note(root) * 3, note(root) * 4 * 1.2], bar * 1.05), at, 0.2))
    tune = 'B4:1 E5:1.5 D5:0.5 B4:1 C5:1 A4:1 G4:2 F#4:1 G4:0.5 A4:0.5 B4:2 A4:1 F#4:1 E4:2'
    events += line(tune, beat, 4 * bar, recorder, 0.5) + line(tune, beat, 12 * bar, lambda f, s: recorder(f * 2, s) + 0.8 * recorder(f, s), 0.55)
    events.append((bell(1318.5, 2, 3), 15 * bar + 2 * beat, 0.2))
    music('classroom', 16 * bar, events)


def train_music():
    beat = 60 / 138
    bar = 4 * beat
    events = []
    roots = ('C2', 'C2', 'D#2', 'F2', 'C2', 'G#1', 'A#1', 'G1') * 2
    for i, root in enumerate(roots):
        at = i * bar
        # Стукіт на стиках рейок: два короткі, пауза.
        for k in range(4):
            events += [(drum(78), at + k * beat, 0.7), (drum(92), at + (k + 0.25) * beat, 0.4), (clang(190, 0.2, 18), at + (k + 0.5) * beat, 0.14), (shaker(), at + (k + 0.75) * beat, 0.14)]
        for k, up in enumerate((1, 1, 1.5, 1, 1.2, 1, 1.5, 2)):
            events.append((brass_note(note(root) * up, beat * 0.42), at + k * beat / 2, 0.42))
        events.append((pad([note(root) * 4, note(root) * 6, note(root) * 4.76], bar), at, 0.16))
        if i % 8 == 4:
            events.append((shape(sum(organ(f, 1.7) for f in (466.2, 554.4, 698.5)), [0, 0.2, 1.3, 1.7], [0, 1, 0.8, 0]), at, 0.22))
    tune = 'G4:1.5 C5:0.5 D#5:2 D5:1 C5:1 G4:2 G#4:1.5 A#4:0.5 C5:2 A#4:1 G#4:1 G4:2'
    events += line(tune, beat, 4 * bar, brass_note, 0.45) + line(tune, beat, 8 * bar, lambda f, s: brass_note(f, s) + 0.7 * brass_note(f * 1.5, s), 0.42) + line(tune, beat, 12 * bar, lambda f, s: brass_note(f, s) + 0.6 * organ(f * 2, s), 0.5)
    music('switchman', 16 * bar, events)


def silent_music():
    beat = 60 / 84
    bar = 3 * beat
    events = []
    roots = ('A1', 'A1', 'F1', 'G1', 'A1', 'C2', 'D2', 'E1') * 2
    for i, root in enumerate(roots):
        at = i * bar
        events += [(drum(44), at, 1), (drum(44), at + 1.5 * beat, 0.45), (soft(note(root) * 2, bar, 1.6), at, 0.6), (pad([note(root) * 2, note(root) * 3, note(root) * 4], bar * 1.1, 0.5), at, 0.34)]
        # Дзвін, пущений навпаки: звук наростає й уривається там, де мав би вдарити.
        if i % 2 == 1:
            events.append((bell(note(root) * 8, bar, 1.4)[::-1], at, 0.4))
        if i >= 8:
            events += [(pluck(note(root) * 4 * up, 1.4, 0.5), at + k * beat / 2, 0.34) for k, up in enumerate((1, 1.5, 2, 2.4, 2, 1.5))]
            events += [(drum(60), at + 2.5 * beat, 0.5), (noise(0.2, 1200, 6000) * np.exp(-tone(0.2) * 18), at + 2 * beat, 0.2)]
    tune = 'A4:2 C5:1 B4:3 A4:1 G4:1 E4:1 G4:3 A4:2 E5:1 D5:2 C5:1 B4:1 C5:1 D5:1 E5:3'
    voice = lambda f, s: pad([f, f * 1.003], s, min(0.2, s / 3))
    events += line(tune, beat, 0, voice, 0.42) + line(tune, beat, 8 * bar, lambda f, s: voice(f, s) + 0.5 * voice(f * 1.5, s) + 0.6 * voice(f * 2, s), 0.5)
    music('silent', 16 * bar, events, 0.6)


for compose in (field_music, fair_music, class_music, train_music, silent_music):
    compose()

SOUNDS = {
    'rise': (mixed(3.4, (groan(3.0, 40, 66), 0, 0.8), (wind(3.2, 60, 900, [0, 0.5, 1, 0]), 0, 0.8), (bell(73.42, 2.6, 1.2), 0.7, 0.9), (whisper(2.4, 9), 0.6, 0.35), (thump(40, 1.2, 4), 0.7, 0.9)), 0.8),
    'stun': (mixed(1.6, (clang(210, 1.2, 4), 0, 0.8), (thump(70, 0.7), 0, 0.9), (crackle(1.0, 24, 500, 2600), 0.1, 0.5), (bell(311, 1.4, 3), 0.05, 0.5)), 0.7),
    'fall': (mixed(5.0, *[(bell(f, 4.0, 0.9), s, 0.5) for f, s in ((110, 0), (164.81, 0.35), (220, 0.7), (277.18, 1.1))], (whisper(2.6, 8), 0.2, 0.4), (wind(4.6, 200, 3000, [0.4, 1, 0.5, 0]), 0, 0.5)), 0.75),
    'rattle': (mixed(0.7, *[(tick(480 + 60 * (i % 2), 0.1), 0.07 * i, 1 - 0.1 * i) for i in range(6)], (thump(120, 0.4), 0, 0.7)), 0.65),
    'sweep': (mixed(0.8, (wind(0.7, 200, 2400, [0, 1, 0.3, 0]), 0, 1), (creak(0.4, 40, 80), 0.05, 0.3)), 0.6),
    'stomp': (mixed(1.4, (thump(46, 1.2, 4.5), 0, 1.2), (thump(90, 0.4), 0, 0.6), (crackle(0.8, 26, 300, 1700), 0.04, 0.5)), 0.85),
    'crows': (mixed(1.5, *[(shape(motor(0.22, 330 + 40 * i) * noise(0.22, 300, 3000), [0, 0.05, 0.22], [0, 1, 0]), 0.24 * i, 0.9) for i in range(4)], *[(noise(0.1, 300, 2200) * np.exp(-tone(0.1) * 30), 0.08 * i, 0.5) for i in range(14)]), 0.55),
    'hoop': (mixed(0.6, (glassy(1180, 0.5, 9), 0, 0.7), (wind(0.4, 700, 4000, [0, 1, 0]), 0, 0.5)), 0.45),
    'barker': (mixed(1.8, *[(organ(f, 0.22), 0.16 * i, 0.6) for i, f in enumerate((392, 392, 523.25, 392, 622.25, 587.33))], (drum(70), 0, 0.7), (drum(70), 0.96, 0.9)), 0.55),
    'chalk': (mixed(1.0, *[(noise(0.1, 1800, 7000) * np.sin(np.pi * np.linspace(0, 1, int(RATE * 0.1))), 0.15 * i, 0.6 + 0.4 * (i % 2)) for i in range(6)], *[(tick(1500, 0.05), 0.15 * i, 0.5) for i in range(6)]), 0.5),
    'school_bell': (mixed(1.8, *[(glassy(1240 if i % 2 else 1310, 0.3, 8), 0.06 * i, 0.7) for i in range(24)]), 0.5),
    'whistle': (mixed(1.6, *[(shape(np.sin(2 * np.pi * f * tone(1.5) + 0.5 * np.sin(2 * np.pi * 6 * tone(1.5))), [0, 0.1, 1.1, 1.5], [0, 1, 0.8, 0]), 0, 0.5) for f in (622.25, 739.99, 932.33)], (wind(1.4, 1500, 6000, [0, 1, 0.5, 0]), 0, 0.3)), 0.55),
    'train': (mixed(3.2, (wind(3.0, 50, 900, [0, 0.4, 1, 1, 0.4, 0]), 0, 1), (shape(motor(3.0, 46), [0, 1.0, 2.2, 3.0], [0, 1, 0.8, 0]), 0, 0.7), *[(clang(150, 0.3, 14), 0.5 + 0.11 * i, 0.45) for i in range(18)]), 0.8),
    'switch': (mixed(0.9, (clang(260, 0.7, 8), 0.12, 0.9), (thump(110, 0.3), 0.12, 0.8), (creak(0.14, 60, 140), 0, 0.7)), 0.6),
    'hush': (mixed(2.4, (shape(noise(1.0, 80, 1200), [0, 0.95, 1.0], [0, 1, 0]), 0, 0.7), (soft(46, 1.4, 2.2), 0.98, 1.2), (bell(196, 1.0, 1.5)[::-1], 0, 0.5)), 0.75),
    'note': (bell(329.63, 2.6, 1.6), 0.6),
}
for name, (wave, peak) in SOUNDS.items():
    write(wave, f'boss/{name}.ogg', peak)
