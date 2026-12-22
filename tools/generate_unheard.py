"""Створює моделі, анімації, текстури й звуки п'ятнадцяти Нечутих.
Старих файлів не чіпає. Потрібні numpy, Pillow та ffmpeg. Запуск з кореня: python3 tools/generate_unheard.py"""
import json
import math
import os
import subprocess

import numpy as np
from PIL import Image

ROOT = 'src/main/resources/assets/bellwardens/'
DATA = 'src/main/resources/data/bellwardens/'
rng = np.random.default_rng(1010)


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
            'description': {'identifier': f'geometry.{self.name}', 'texture_width': side, 'texture_height': side, 'visible_bounds_width': 6,
                            'visible_bounds_height': 6, 'visible_bounds_offset': [0, 1.5, 0]}, 'bones': self.bones}]}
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


FOUR = ('leg_a', 'leg_b', 'leg_c', 'leg_d')


def match():
    m = Model('match')
    m.bone('body', 'root', (0, 4, 0), ((-1, 4, -1), (3, 10, 3), pale, {'front': eyes(1, 1, 2, (70, 40, 30))}), *thread(-1, 7, -1, 3, 3))
    m.bone('head', 'body', (0.5, 14, 0.5), ((-2, 13, -2), (5, 4, 5), heat), ((-1, 17, -1), (3, 1, 3), glow))
    m.bone('arm_left', 'body', (2, 11, 0.5), ((2, 6, 0), (1, 5, 1), pale))
    m.bone('arm_right', 'body', (-1, 11, 0.5), ((-2, 6, 0), (1, 5, 1), pale))
    m.bone('leg_a', 'root', (1.5, 4, 0.5), ((1, 0, 0), (1, 4, 1), pale))
    m.bone('leg_b', 'root', (-0.5, 4, 0.5), ((-1, 0, 0), (1, 4, 1), pale))
    two = ('leg_a', 'leg_b')
    m.clip('idle', 1.6, body={'r': swing(2, 5, 1.6), 'p': bob(0.4, 1.6)}, arm_left={'r': swing(2, 10, 1.6, 0, (0, 0, -20))}, arm_right={'r': swing(2, 10, 1.6, 0, (0, 0, 20))})
    m.clip('walk', 0.4, body={'r': swing(2, 9, 0.4, 0, (14, 0, 0)), 'p': bob(1.2, 0.2) | {0.4: (0, 0, 0)}}, arm_left={'r': {0: (-120, 0, -30)}}, arm_right={'r': {0: (-120, 0, 30)}}, **legs(two, 50, 0.4))
    m.clip('attack', 0.35, False, body={'r': {0: (0, 0, 0), 0.1: (-24, 0, 0), 0.2: (50, 0, 0), 0.35: (0, 0, 0)}})
    m.clip('windup', 0.8, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 0.7: (-20, 0, 0)}, 's': {0: (1, 1, 1), 0.7: (1.1, 0.82, 1.1), 0.8: (1, 1.1, 1)}},
           head={'s': {0: (1, 1, 1), 0.7: (1.5, 1.5, 1.5), 0.8: (2, 2, 2)}}, arm_left={'r': {0: (0, 0, -20), 0.7: (0, 0, -150)}}, arm_right={'r': {0: (0, 0, 20), 0.7: (0, 0, 150)}})
    m.clip('act', 0.3, head={'s': {0: (2, 2, 2), 0.15: (1.5, 1.7, 1.5), 0.3: (2, 2, 2)}}, arm_left={'r': {0: (0, 0, -150)}}, arm_right={'r': {0: (0, 0, 150)}})
    m.clip('calm', 2, body={'r': swing(2, 3, 2, 0, (8, 0, 0)), 'p': {0: (0, -2, 0)}}, leg_a={'r': {0: (-80, 0, 0)}}, leg_b={'r': {0: (-80, 0, 0)}})
    m.leave()
    m.save(True)


def mitten():
    m = Model('mitten')
    m.bone('body', 'root', (0, 0, 0), ((-4, 3, -2), (8, 7, 4), wool, {'front': both(eyes(2, 2, 2, (40, 34, 30)), spot(3, 5, 2, 1, REDS))}), ((-3, 10, -2), (6, 2, 4), wool),
           ((-5, 0, -3), (10, 3, 6), knit(LINEN)))
    m.bone('thumb', 'body', (4, 4, 0), ((4, 3, -1), (3, 6, 3), wool), rotation=(0, 0, -28))
    m.bone('yarn', 'body', (-5, 1, 1), ((-9, 1, 1), (5, 1, 1), red), ((-9, 0, 1), (1, 2, 1), red))
    m.bone('yarn_end', 'yarn', (-9, 1, 1), ((-13, 0, 1), (4, 1, 1), red), ((-15, -0, 0), (2, 1, 3), red))
    m.clip('idle', 2, body={'s': {0: (1, 1, 1), 1: (1.05, 0.94, 1.05), 2: (1, 1, 1)}}, thumb={'r': swing(2, 14, 2)}, yarn={'r': swing(1, 20, 2)})
    m.clip('walk', 0.5, body={'p': {0: (0, 0, 0), 0.25: (0, 5, 0), 0.5: (0, 0, 0)}, 's': {0: (1.18, 0.75, 1.18), 0.2: (0.88, 1.18, 0.88), 0.5: (1.18, 0.75, 1.18)}, 'r': {0: (0, 0, 0), 0.25: (22, 0, 0), 0.5: (0, 0, 0)}},
           thumb={'r': swing(2, 30, 0.5)}, yarn={'r': swing(1, 35, 0.5)}, yarn_end={'r': swing(1, 35, 0.5, 0.2)})
    m.clip('attack', 0.35, False, body={'r': {0: (0, 0, 0), 0.12: (-30, 0, 0), 0.22: (60, 0, 0), 0.35: (0, 0, 0)}})
    m.clip('windup', 0.5, 'hold_on_last_frame', body={'s': {0: (1, 1, 1), 0.45: (1.3, 0.55, 1.3)}, 'r': {0: (0, 0, 0), 0.45: (-14, 0, 0)}})
    m.clip('act', 0.4, body={'r': {0: (55, 0, 0)}, 's': {0: (0.95, 1.1, 0.95), 0.2: (1.05, 1, 1.05), 0.4: (0.95, 1.1, 0.95)}}, thumb={'r': swing(2, 40, 0.4)}, yarn={'r': swing(1, 40, 0.4)})
    m.clip('calm', 2.4, body={'s': {0: (1.06, 0.88, 1.06), 1.2: (1.1, 0.83, 1.1), 2.4: (1.06, 0.88, 1.06)}, 'r': swing(2, 4, 2.4)}, thumb={'r': {0: (0, 0, 40)}})
    m.leave()
    m.save(False)


def key():
    m = Model('key')
    m.bone('body', 'root', (0, 8, 0), ((-4, 8, -1), (8, 2, 2), brass), ((-4, 13, -1), (8, 2, 2), brass), ((-4, 10, -1), (2, 3, 2), brass), ((2, 10, -1), (2, 3, 2), brass),
           ((-2, 10, 0), (4, 3, 1), dark, {'front': eyes(1, 0, 1)}), ((-1, 0, -1), (2, 8, 2), brass), ((1, 0, -1), (3, 2, 1), brass), ((1, 3, -1), (2, 1, 1), brass), ((-2, 7, -2), (4, 1, 4), iron))
    m.bone('tag', 'body', (-3, 9, 0), ((-4, 5, 0), (1, 4, 1), red), ((-6, 1, 0), (4, 4, 1), paper, {'front': spot(1, 1, 2, 2, INK)}))
    m.clip('idle', 2, body={'p': bob(1.4, 2), 'r': swing(1, 26, 2)}, tag={'r': swing(2, 18, 2, 0.2)})
    m.clip('walk', 1, body={'p': bob(1, 1), 'r': swing(2, 12, 1, 0, (28, 0, 0))}, tag={'r': swing(2, 28, 1, 0, (30, 0, 0))})
    m.clip('attack', 0.4, False, body={'r': {0: (0, 0, 0), 0.4: (0, 0, 360)}})
    m.clip('windup', 0.6, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 0.6: (90, 0, -90)}, 'p': {0: (0, 0, 0), 0.6: (0, 0, 5)}})
    m.clip('act', 0.4, body={'r': {0: (90, 0, -90), 0.4: (90, 0, 270)}}, tag={'r': swing(0, 40, 0.4)})
    m.clip('calm', 3, body={'p': swing(1, 0.6, 3, 0, (0, -4, 0)), 'r': swing(2, 6, 3)}, tag={'r': swing(2, 8, 3)})
    m.leave()
    m.save(False)


def inkwell():
    m = Model('inkwell')
    m.bone('body', 'root', (0, 6, 0), ((-5, 5, -5), (10, 8, 10), ink, {'front': eyes(2, 2)}), ((-6, 6, -4), (12, 5, 8), ink), ((-4, 6, -6), (8, 5, 12), ink, {'front': eyes(1, 2)}),
           ((-3, 13, -3), (6, 2, 6), brass), ((-2, 14, -2), (4, 1, 4), ink, {'inflate': 0.1}), *thread(-3, 14, -3, 6, 6))
    m.bone('quill', 'body', (0, 14, 1), ((0, 14, 1), (1, 12, 1), pale), ((0, 18, 0), (1, 9, 4), paper), rotation=(-20, 0, -18))
    for i, (x, z) in enumerate(((4, -4), (-4, -4), (4, 4), (-4, 4))):
        turn = math.degrees(math.atan2(z, x))
        m.bone(FOUR[i], 'root', (x * 0.9, 7, z * 0.9), ((x - 0.5, 0, z - 0.5), (1, 8, 1), pale), ((x - 0.5, 2, z - 1.5), (1, 4, 3), paper), rotation=(18 * (-1 if z < 0 else 1) * -1, 0, 18 * (1 if x > 0 else -1)))
    m.clip('idle', 2.4, body={'p': bob(0.6, 2.4), 'r': swing(2, 3, 2.4)}, quill={'r': swing(2, 6, 2.4)})
    m.clip('walk', 0.5, body={'p': bob(1, 0.25) | {0.5: (0, 0, 0)}, 'r': swing(2, 7, 0.5)}, quill={'r': swing(2, 12, 0.5)}, **legs(FOUR, 34, 0.5))
    m.clip('attack', 0.4, False, body={'r': {0: (0, 0, 0), 0.1: (-20, 0, 0), 0.22: (34, 0, 0), 0.4: (0, 0, 0)}})
    m.clip('windup', 0.7, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 0.6: (-34, 0, 0)}, 's': {0: (1, 1, 1), 0.6: (1.14, 0.9, 1.14)}}, quill={'r': {0: (0, 0, 0), 0.6: (-40, 0, 0)}})
    m.clip('act', 0.25, body={'r': {0: (40, 0, 0), 0.12: (20, 0, 0), 0.25: (40, 0, 0)}}, quill={'r': swing(2, 16, 0.25)})
    m.clip('calm', 2, body={'p': {0: (0, -3, 0)}, 'r': swing(2, 2, 2)}, quill={'r': {0: (0, 0, 0), 0.5: (16, 0, 12), 1: (4, 0, -14), 1.5: (18, 0, 6), 2: (0, 0, 0)}},
           leg_a={'r': {0: (-20, 0, 30)}}, leg_b={'r': {0: (-20, 0, -30)}}, leg_c={'r': {0: (20, 0, 30)}}, leg_d={'r': {0: (20, 0, -30)}})
    m.leave()
    m.save(False)


def rocking_chair():
    m = Model('rocking_chair')
    m.bone('body', 'root', (0, 0, 0), ((-7, 0, -8), (2, 2, 18), dark), ((5, 0, -8), (2, 2, 18), dark), ((-7, 1, -10), (2, 2, 3), dark), ((5, 1, -10), (2, 2, 3), dark),
           ((-7, 1, 9), (2, 2, 3), dark), ((5, 1, 9), (2, 2, 3), dark),
           ((-7, 2, -5), (2, 7, 2), wood), ((5, 2, -5), (2, 7, 2), wood), ((-7, 2, 5), (2, 7, 2), wood), ((5, 2, 5), (2, 7, 2), wood),
           ((-7, 9, -6), (14, 2, 14), wood), ((-6, 11, -5), (12, 1, 11), scarf), ((-6, 8, -7), (12, 3, 1), scarf),
           ((-8, 16, -6), (2, 2, 13), wood), ((6, 16, -6), (2, 2, 13), wood), ((-7, 11, -5), (1, 5, 2), wood), ((6, 11, -5), (1, 5, 2), wood))
    m.bone('back', 'body', (0, 11, 7), ((-7, 11, 6), (2, 17, 2), wood), ((5, 11, 6), (2, 17, 2), wood), ((-5, 13, 6), (2, 10, 1), wood), ((-1, 13, 6), (2, 10, 1), wood), ((3, 13, 6), (2, 10, 1), wood),
           ((-6, 22, 5), (12, 5, 3), dark, {'front': eyes(1, 4)}), ((-8, 20, 8), (16, 8, 1), wool), *thread(-7, 19, 5, 3, 3), rotation=(-8, 0, 0))
    rock = lambda a, s: {0: (0, 0, 0), s / 4: (a, 0, 0), s / 2: (0, 0, 0), 3 * s / 4: (-a, 0, 0), s: (0, 0, 0)}
    m.clip('idle', 3, body={'r': rock(5, 3)})
    m.clip('walk', 0.8, body={'r': rock(14, 0.8), 'p': {0: (0, 0, 0), 0.2: (0, 1.5, 0), 0.4: (0, 0, 0), 0.6: (0, 1.5, 0), 0.8: (0, 0, 0)}})
    m.clip('attack', 0.45, False, body={'r': {0: (0, 0, 0), 0.15: (-24, 0, 0), 0.28: (32, 0, 0), 0.45: (0, 0, 0)}})
    m.clip('windup', 1.5, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 0.25: (12, 0, 0), 0.5: (-14, 0, 0), 0.75: (18, 0, 0), 1: (-20, 0, 0), 1.2: (22, 0, 0), 1.5: (-28, 0, 0)}})
    m.clip('act', 0.4, body={'r': {0: (16, 0, 0), 0.2: (24, 0, 3), 0.4: (16, 0, 0)}})
    m.clip('calm', 4, body={'r': rock(7, 4)})
    m.leave()
    m.save(False)


def kite():
    m = Model('kite')
    face = both(eyes(5, 4, 2, (60, 44, 40)), spot(0, 0, 7, 1, REDS), spot(0, 13, 14, 1, REDS))
    m.bone('body', 'root', (0, 8, 0), rotation=(38, 0, 0))
    m.bone('sail', 'body', (0, 8, 0), ((-7, 1, 0), (14, 14, 1), paper, {'front': face}), ((-7, 1, -1), (3, 3, 1), scarf), ((4, 12, -1), (3, 3, 1), wool), rotation=(0, 0, 45))
    m.bone('sticks', 'body', (0, 8, 1), ((-9, 9, 1), (18, 1, 1), dark), ((0, -1, 1), (1, 18, 1), dark))
    last, y = 'body', -2
    for i in range(4):
        m.bone(f'tail_{i}', last, (0.5, y, 1), ((0, y - 5, 1), (1, 5, 1), red), ((-2, y - 4, 1), (5, 2, 1), scarf if i % 2 else wool))
        last, y = f'tail_{i}', y - 5
    tail = lambda a, s: {f'tail_{i}': {'r': {t: (12 + v[0], 0, v[2]) for t, v in swing(2, a, s, -i * 0.15).items()}} for i in range(4)}
    m.clip('idle', 2, body={'r': swing(2, 10, 2), 'p': bob(2, 2)}, **tail(18, 2))
    m.clip('walk', 1, body={'r': swing(2, 18, 1, 0, (10, 0, 0))}, **tail(26, 1))
    m.clip('attack', 0.4, False, body={'r': {0: (0, 0, 0), 0.4: (0, 0, 360)}})
    m.clip('windup', 0.8, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 0.7: (-60, 0, 0)}, 'p': {0: (0, 0, 0), 0.7: (0, 4, 4)}}, **tail(30, 0.8))
    m.clip('act', 0.3, body={'r': swing(2, 10, 0.3, 0, (52, 0, 0))}, **tail(8, 0.3))
    m.clip('calm', 3, body={'r': swing(2, 5, 3, 0, (-30, 0, 0)), 'p': {0: (0, 6, 0)}}, **tail(8, 3))
    m.leave()
    m.save(False)


def carousel_horse():
    m = Model('carousel_horse')
    coat = plain(CREAM)
    m.bone('pole', 'root', (0, 0, 0), ((-1, 6, -1), (2, 30, 2), brass), ((-2, 35, -2), (4, 3, 4), brass), ((-2, 4, -2), (4, 2, 4), brass))
    m.bone('body', 'root', (0, 18, 0), ((-4, 14, -9), (8, 9, 18), coat), ((-5, 15, -4), (10, 9, 9), folds), ((-5, 23, 3), (10, 3, 2), brass), ((-5, 17, -9), (10, 2, 1), brass), ((-4, 13, -3), (8, 1, 6), folds))
    m.bone('neck', 'body', (0, 21, -7), ((-2, 20, -10), (5, 12, 6), coat), ((-1, 20, -4), (2, 14, 2), straw), *thread(-3, 22, -11, 7, 8), rotation=(22, 0, 0))
    m.bone('head', 'neck', (0.5, 31, -8), ((-2, 29, -16), (5, 5, 11), coat, {'front': spot(1, 2, 3, 2, REDS)}), ((-3, 30, -12), (7, 2, 1), brass), ((-3, 32, -10), (1, 2, 2), dark), ((3, 32, -10), (1, 2, 2), dark),
           ((-2, 34, -7), (1, 3, 1), coat), ((2, 34, -7), (1, 3, 1), coat), ((0, 34, -11), (1, 3, 6), straw))
    m.bone('tail', 'body', (0, 22, 9), ((-1, 10, 9), (2, 13, 3), straw), rotation=(18, 0, 0))
    bend = {'leg_a': (3, -7, -40), 'leg_b': (-4, -7, 20), 'leg_c': (3, 7, 30), 'leg_d': (-4, 7, -14)}
    for name, (x, z, angle) in bend.items():
        m.bone(name, 'body', (x + 0.5, 15, z), ((x - 1, 8, z - 1), (3, 8, 3), coat), rotation=(angle, 0, 0))
        m.bone(name + '_low', name, (x + 0.5, 8, z), ((x - 1, 2, z - 1), (3, 6, 3), coat), ((x - 1, 0, z - 1), (3, 2, 3), brass), rotation=(-angle * 0.9, 0, 0))
    m.clip('idle', 3, body={'p': bob(2, 3)}, head={'r': swing(0, 4, 3)}, tail={'r': swing(2, 8, 3)})
    m.clip('walk', 0.9, body={'p': {0: (0, -2, 0), 0.45: (0, 5, 0), 0.9: (0, -2, 0)}, 'r': swing(0, 7, 0.9)}, tail={'r': swing(0, 16, 0.9)}, **legs(FOUR, 24, 0.9))
    m.clip('attack', 0.4, False, neck={'r': {0: (0, 0, 0), 0.12: (-26, 0, 0), 0.24: (34, 0, 0), 0.4: (0, 0, 0)}})
    m.clip('windup', 0.7, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 0.6: (-32, 0, 0)}, 'p': {0: (0, 0, 0), 0.6: (0, 5, 3)}}, leg_a={'r': {0: (0, 0, 0), 0.6: (-50, 0, 0)}}, leg_b={'r': {0: (0, 0, 0), 0.6: (-50, 0, 0)}})
    m.clip('act', 0.4, body={'r': {0: (12, 0, 0)}, 'p': bob(4, 0.4)}, neck={'r': {0: (24, 0, 0)}}, tail={'r': {0: (50, 0, 0)}}, **legs(FOUR, 50, 0.4))
    m.clip('calm', 5, body={'p': swing(1, 1.5, 5)}, neck={'r': {0: (26, 0, 0), 2.5: (32, 0, 0), 5: (26, 0, 0)}}, tail={'r': swing(2, 5, 5)})
    m.leave()
    m.save(False)


def kettle():
    m = Model('kettle')
    grate = both(eyes(3, 4, 3), spot(5, 9, 6, 1, HEAT, True))
    m.bone('body', 'root', (0, 6, 0), ((-7, 5, -7), (14, 11, 14), patina, {'front': both(eyes(2, 4, 3), spot(4, 8, 6, 1, HEAT, True))}), ((-8, 7, -6), (16, 7, 12), patina), ((-6, 7, -8), (12, 7, 16), patina, {'front': both(eyes(1, 4, 3), spot(3, 6, 6, 1, HEAT, True))}),
           ((-5, 16, -5), (10, 1, 10), brass), *thread(-5, 17, -5, 10, 10))
    m.bone('lid', 'body', (0, 17, 3), ((-4, 17, -4), (8, 2, 8), patina), ((-1, 19, -1), (2, 2, 2), glow))
    m.bone('spout', 'body', (7, 9, 0), ((7, 9, -2), (5, 4, 4), patina), ((10, 12, -1), (3, 6, 3), patina), ((9, 18, -2), (5, 1, 5), brass))
    m.bone('handle', 'body', (0, 17, 0), ((-7, 16, -1), (1, 8, 2), iron), ((6, 16, -1), (1, 8, 2), iron), ((-7, 24, -1), (14, 2, 2), wood))
    for i, (x, z) in enumerate(((4, -5), (-6, -5), (4, 3), (-6, 3))):
        m.bone(FOUR[i], 'root', (x + 1, 6, z + 1), ((x, 1, z), (2, 5, 2), iron), ((x - 0.5, 0, z - 1), (3, 1, 3), iron))
    m.clip('idle', 2.6, body={'s': {0: (1, 1, 1), 1.3: (1.03, 0.97, 1.03), 2.6: (1, 1, 1)}}, lid={'r': swing(0, 3, 2.6)}, handle={'r': swing(0, 6, 2.6)})
    m.clip('walk', 0.8, body={'r': swing(2, 8, 0.8)}, lid={'p': bob(1, 0.4) | {0.8: (0, 0, 0)}}, handle={'r': swing(0, 16, 0.8)}, **legs(FOUR, 30, 0.8))
    m.clip('attack', 0.45, False, body={'r': {0: (0, 0, 0), 0.15: (-16, 0, 0), 0.28: (30, 0, 0), 0.45: (0, 0, 0)}}, lid={'r': {0: (0, 0, 0), 0.28: (-40, 0, 0), 0.45: (0, 0, 0)}})
    shake = {i * 0.1: (0, 0, 4 * (-1) ** i) for i in range(12)}
    m.clip('windup', 1.2, 'hold_on_last_frame', body={'r': shake, 's': {0: (1, 1, 1), 1.1: (1.16, 1.06, 1.16)}}, lid={'p': {i * 0.1: (0, i % 2 * 2, 0) for i in range(12)}})
    m.clip('act', 0.3, body={'r': {0: (6, -80, 3), 0.15: (6, -80, -3), 0.3: (6, -80, 3)}}, lid={'p': {0: (0, 4, 0), 0.15: (0, 6, 0), 0.3: (0, 4, 0)}, 'r': spin(1, 0.25, 0.3)})
    m.clip('calm', 3, body={'s': {0: (1, 1, 1), 1.5: (1.05, 0.95, 1.05), 3: (1, 1, 1)}, 'p': {0: (0, -3, 0)}}, lid={'p': bob(1, 3)},
           **{leg: {'p': {0: (0, 0, 0)}, 'r': {0: (0, 0, 40 if i % 2 == 0 else -40)}} for i, leg in enumerate(FOUR)})
    m.leave()
    m.save(True)


def wardrobe():
    m = Model('wardrobe')
    m.bone('body', 'root', (0, 0, 0), ((-10, 3, 5), (20, 33, 1), black, {'front': both(eyes(6, 6, 3), eyes(15, 3, 2), eyes(23, 9, 2))}), ((-10, 3, -6), (1, 33, 11), dark), ((9, 3, -6), (1, 33, 11), dark),
           ((-10, 2, -6), (20, 2, 12), dark), ((-11, 35, -7), (22, 2, 14), dark), ((-8, 37, -5), (16, 2, 2), wood), ((-3, 39, -5), (6, 1, 2), wood), ((-10, 3, 6), (20, 33, 1), dark),
           ((-9, 31, 0), (18, 1, 1), brass))
    m.bone('coat', 'body', (0, 31, 0), ((-4, 14, -1), (8, 16, 3), scarf), ((-6, 28, 0), (12, 1, 1), brass))
    m.bone('door_left', 'body', (10, 20, -6), ((0, 4, -7), (10, 31, 1), wood, {'front': both(spot(2, 3, 6, 11, DARK), spot(2, 17, 6, 11, DARK))}), ((1, 18, -8), (1, 3, 1), brass))
    m.bone('door_right', 'body', (-10, 20, -6), ((-10, 4, -7), (10, 31, 1), wood, {'front': both(spot(2, 3, 6, 11, DARK), spot(2, 17, 6, 11, DARK))}), ((-2, 18, -8), (1, 3, 1), brass), ((-2, 16, -8), (1, 2, 1), red))
    for i, (x, z) in enumerate(((7, -6), (-10, -6), (7, 3), (-10, 3))):
        m.bone(FOUR[i], 'root', (x + 1.5, 3, z + 1), ((x, 0, z), (3, 3, 3), dark))
    still = {0: (0, 0, 0)}
    m.clip('idle', 6, body={'r': {0: (0, 0, 0), 5.5: (0, 0, 0), 5.6: (0, 0, 0.8), 5.7: (0, 0, -0.8), 5.8: (0, 0, 0), 6: (0, 0, 0)}}, door_left={'r': still}, door_right={'r': still})
    m.clip('walk', 1, body={'r': swing(2, 9, 1), 'p': bob(1, 0.5) | {1: (0, 0, 0)}}, door_left={'r': {0: (0, 0, 0), 0.5: (0, -22, 0), 1: (0, 0, 0)}}, door_right={'r': {0: (0, 22, 0), 0.5: (0, 0, 0), 1: (0, 22, 0)}}, **legs(FOUR, 30, 1))
    m.clip('attack', 0.5, False, door_left={'r': {0: (0, 0, 0), 0.18: (0, -95, 0), 0.32: (0, 0, 0)}}, door_right={'r': {0: (0, 0, 0), 0.18: (0, 95, 0), 0.32: (0, 0, 0)}}, body={'r': {0: (0, 0, 0), 0.18: (-10, 0, 0), 0.32: (16, 0, 0), 0.5: (0, 0, 0)}})
    m.clip('windup', 0.8, 'hold_on_last_frame', door_left={'r': {0: (0, 0, 0), 0.3: (0, -20, 0), 0.8: (0, -120, 0)}}, door_right={'r': {0: (0, 0, 0), 0.3: (0, 20, 0), 0.8: (0, 120, 0)}}, body={'r': {0: (0, 0, 0), 0.8: (-6, 0, 0)}})
    m.clip('act', 0.4, door_left={'r': swing(1, 10, 0.4, 0, (0, -118, 0))}, door_right={'r': swing(1, 10, 0.4, 0.5, (0, 118, 0))}, body={'r': {0: (4, 0, 1), 0.2: (4, 0, -1), 0.4: (4, 0, 1)}}, coat={'r': {0: (34, 0, 6), 0.2: (40, 0, -6), 0.4: (34, 0, 6)}})
    m.clip('calm', 4, door_left={'r': swing(1, 6, 4, 0, (0, -60, 0))}, door_right={'r': swing(1, 6, 4, 0.5, (0, 60, 0))}, coat={'r': swing(2, 4, 4)})
    m.leave(door_left={'r': {0: (0, -60, 0), 1: (0, -130, 0)}}, door_right={'r': {0: (0, 60, 0), 1: (0, 130, 0)}})
    m.save(True)


def lighthouse():
    m = Model('lighthouse')
    band = stripes(CREAM, PATINA, 5)
    m.bone('body', 'root', (0, 6, 0), ((-11, 5, -11), (22, 5, 22), brick), ((-9, 10, -9), (18, 10, 18), band, {'front': both(eyes(3, 6, 3), spot(8, 7, 3, 1, INK))}), ((-7, 20, -7), (14, 10, 14), band),
           ((-3, 5, -12), (6, 7, 1), dark), ((-10, 30, -10), (20, 2, 20), iron), *thread(-7, 25, -7, 14, 14))
    rails = [((x, 32, z), (1, 4, 1), iron) for x in (-10, 9) for z in (-10, -1, 9)] + [((-1, 32, z), (1, 4, 1), iron) for z in (-10, 9)]
    m.bone('rail', 'body', (0, 32, 0), *rails, ((-10, 36, -10), (20, 1, 1), iron), ((-10, 36, 9), (20, 1, 1), iron), ((-10, 36, -9), (1, 1, 18), iron), ((9, 36, -9), (1, 1, 18), iron))
    m.bone('lamp', 'body', (0, 32, 0), ((-4, 32, -4), (8, 11, 8), glow), ((-5, 32, -5), (1, 11, 1), brass), ((4, 32, -5), (1, 11, 1), brass), ((-5, 32, 4), (1, 11, 1), brass), ((4, 32, 4), (1, 11, 1), brass))
    m.bone('roof', 'body', (0, 43, 0), ((-7, 43, -7), (14, 2, 14), folds), ((-5, 45, -5), (10, 2, 10), folds), ((-3, 47, -3), (6, 2, 6), folds), ((-1, 49, -1), (2, 3, 2), brass))
    for i, (x, z) in enumerate(((5, -11), (-11, -11), (5, 5), (-11, 5))):
        m.bone(FOUR[i], 'root', (x + 3, 7, z + 3), ((x, 0, z), (6, 7, 6), stone), ((x - 0.5, 0, z - 1), (7, 2, 8), stone))
    m.clip('idle', 5, body={'r': swing(2, 1.5, 5)}, lamp={'r': spin(1, 1, 5)}, roof={'p': bob(0.6, 5)})
    m.clip('walk', 1.6, body={'r': swing(2, 5, 1.6), 'p': bob(1, 0.8) | {1.6: (0, 0, 0)}}, lamp={'r': spin(1, 0.25, 1.6)}, roof={'r': swing(2, 4, 1.6, 0.5)}, **legs(FOUR, 26, 1.6))
    m.clip('attack', 0.6, False, body={'r': {0: (0, 0, 0), 0.2: (-12, 0, 0), 0.36: (26, 0, 0), 0.6: (0, 0, 0)}})
    m.clip('windup', 1.3, 'hold_on_last_frame', body={'s': {0: (1, 1, 1), 1: (1.04, 0.94, 1.04), 1.3: (1, 1, 1)}}, roof={'p': {0: (0, 0, 0), 1.2: (0, 4, 0)}}, lamp={'s': {0: (1, 1, 1), 1: (0.6, 1, 0.6), 1.3: (1.15, 1.1, 1.15)}})
    m.clip('act', 0.8, roof={'p': {0: (0, 4, 0)}, 'r': spin(1, 1, 0.8)}, lamp={'r': spin(1, 1, 0.8), 's': {0: (1.15, 1.1, 1.15)}})
    m.clip('calm', 4, body={'p': {0: (0, -4, 0)}, 'r': swing(2, 1.5, 4)}, lamp={'s': {0: (0.9, 1, 0.9), 2: (1.08, 1, 1.08), 4: (0.9, 1, 0.9)}})
    m.leave()
    m.save(True)


def accordion():
    m = Model('accordion')
    m.bone('body', 'root', (0, 4, 0))
    m.bone('left', 'body', (10, 13, 0), ((9, 4, -8), (6, 20, 16), folds, {'front': both(eyes(3, 0, 1), spot(1, 10, 4, 1, BRASS), spot(1, 12, 4, 1, BRASS), spot(1, 14, 4, 1, BRASS))}), ((15, 5, -6), (2, 17, 5), piano), ((8, 3, -9), (1, 22, 18), brass))
    m.bone('right', 'body', (-10, 13, 0), ((-15, 4, -8), (6, 20, 16), folds, {'front': both(eyes(3, 0, 1), spot(1, 10, 4, 1, BRASS), spot(1, 12, 4, 1, BRASS), spot(1, 14, 4, 1, BRASS))}), ((-9, 3, -9), (1, 22, 18), brass), ((-16, 8, -4), (1, 12, 8), dark))
    order = []
    for i in range(8):
        big = i % 2 == 0
        size, y, z = ((2, 18, 14), 5, -7) if big else ((2, 15, 11), 6, -5)
        m.bone(f'fold_{i}', 'body', (-7 + i * 2, 13, 0), ((-8 + i * 2, y, z), size, scarf if big else dark))
        order.append(f'fold_{i}')
    m.bone('strap', 'left', (12, 24, 0), ((10, 24, -1), (2, 3, 2), red), ((13, 24, -1), (2, 2, 2), red))
    for i, (x, z, parent) in enumerate(((10, -7, 'left'), (-13, -7, 'right'), (10, 4, 'left'), (-13, 4, 'right'))):
        m.bone(FOUR[i], parent, (x + 1.5, 4, z + 1.5), ((x, 0, z), (3, 4, 3), dark))

    def stretch(keys):
        """Розсуває міхи: секунда: зсув кожного боку, а складки діляться порівну."""
        out = {'left': {'p': {t: (v, 0, 0) for t, v in keys.items()}}, 'right': {'p': {t: (-v, 0, 0) for t, v in keys.items()}}}
        for i, name in enumerate(order):
            share = (i - 3.5) / 4.5
            out[name] = {'p': {t: (round(v * share, 2), 0, 0) for t, v in keys.items()}}
        return out

    m.clip('idle', 3, **stretch({0: 0, 1.5: 3, 3: 0}))
    m.clip('walk', 0.9, body={'r': swing(2, 6, 0.9)}, **stretch({0: -3, 0.45: 5, 0.9: -3}), **legs(FOUR, 30, 0.9))
    m.clip('attack', 0.5, False, body={'r': {0: (0, 0, 0), 0.15: (-16, 0, 0), 0.3: (24, 0, 0), 0.5: (0, 0, 0)}})
    m.clip('windup', 0.9, 'hold_on_last_frame', body={'s': {0: (1, 1, 1), 0.8: (0.95, 0.6, 1.15)}}, **stretch({0: 0, 0.8: -5}))
    m.clip('act', 0.6, body={'r': swing(0, 10, 0.6)}, **stretch({0: 9, 0.3: 5, 0.6: 9}))
    m.clip('calm', 4, body={'r': swing(2, 3, 4)}, **stretch({0: -1, 1: 3, 2: 0, 3: 5, 4: -1}))
    m.leave()
    m.save(False)


def windmill():
    m = Model('windmill')
    m.bone('body', 'root', (0, 14, 0), ((-9, 14, -8), (18, 14, 17), wood), ((-8, 28, -7), (16, 11, 15), wood, {'front': eyes(3, 6, 3)}), ((-3, 14, -9), (6, 10, 1), dark), ((-10, 12, -9), (20, 2, 19), dark),
           ((-10, 38, -8), (20, 2, 17), straw), ((-8, 40, -7), (16, 4, 15), straw), ((-5, 44, -6), (10, 3, 13), straw), ((-2, 47, -5), (4, 2, 11), dark), *thread(-8, 27, -7, 16, 15))
    m.bone('sack', 'body', (9, 24, 3), ((9, 16, 0), (4, 8, 6), linen))
    m.bone('blades', 'body', (0, 33, -9), ((-2, 31, -12), (4, 4, 4), brass))
    for i in range(4):
        m.bone(f'blade_{i}', 'blades', (0, 33, -10), ((-1, 34, -11), (1, 21, 1), dark), ((0, 38, -11), (5, 17, 1), lattice), rotation=(0, 0, 90 * i + 45))
    for name, x in (('leg_a', 3), ('leg_b', -8)):
        m.bone(name, 'root', (x + 2.5, 13, 0), ((x, 3, -2), (5, 10, 5), dark), ((x - 0.5, 0, -6), (6, 3, 10), dark))
    two = ('leg_a', 'leg_b')
    m.clip('idle', 6, body={'r': swing(2, 2, 6)}, blades={'r': spin(2, 1, 6)}, sack={'r': swing(2, 5, 6)})
    m.clip('walk', 1.6, body={'r': swing(2, 8, 1.6), 'p': bob(1.5, 0.8) | {1.6: (0, 0, 0)}}, blades={'r': spin(2, 1, 1.6)}, sack={'r': swing(2, 14, 1.6)}, **legs(two, 32, 1.6))
    m.clip('attack', 0.6, False, body={'r': {0: (0, 0, 0), 0.2: (-14, 0, 0), 0.36: (28, 0, 0), 0.6: (0, 0, 0)}})
    m.clip('windup', 1, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 0.9: (-10, 0, 0)}}, blades={'r': {0: (0, 0, 0), 0.7: (0, 0, -120), 1: (0, 0, 90)}})
    m.clip('act', 0.4, body={'r': {0: (6, 0, 2), 0.2: (6, 0, -2), 0.4: (6, 0, 2)}}, blades={'r': spin(2, 1, 0.4)}, sack={'r': swing(2, 24, 0.4)})
    m.clip('calm', 8, body={'p': {0: (0, 0, 0)}, 'r': swing(2, 2, 8)}, blades={'r': spin(2, 0.5, 8)})
    m.leave(blades={'r': spin(2, 2, 1.3)})
    m.save(False)


def bridge():
    m = Model('bridge')
    m.bone('body', 'root', (0, 18, 0), ((-13, 20, -16), (26, 3, 38), grain(WOOD, 4)), ((-13, 18, -18), (4, 2, 42), dark), ((9, 18, -18), (4, 2, 42), dark), ((-10, 14, -12), (20, 6, 6), brick), ((-10, 14, 10), (20, 6, 6), brick))
    planks = [((-12, 21, -18), (7, 2, 2), pale), ((1, 21, -19), (5, 2, 3), pale), ((8, 21, -22), (4, 2, 6), pale)]
    m.bone('front', 'body', (0, 20, -16), ((-11, 10, -22), (22, 9, 5), brick, {'front': both(eyes(2, 10, 3), spot(8, 6, 6, 1, INK))}), ((-13, 19, -22), (3, 3, 6), dark), *planks)
    posts = [((x, 23, z), (2, 9, 2), wood) for x in (-13, 11) for z in (-14, -1, 12)]
    m.bone('rails', 'body', (0, 23, 0), *posts, ((-13, 30, -12), (1, 2, 24), wood), ((12, 30, -12), (1, 2, 11), wood), ((-13, 26, -12), (1, 1, 24), wood), ((-13, 32, -14), (2, 1, 2), brass), *thread(11, 28, -14, 2, 2))
    m.bone('lantern', 'body', (12, 32, -14), ((11, 32, -18), (1, 1, 6), iron), ((10, 27, -19), (3, 4, 3), plain(GLOW * 0.85)), ((10, 31, -19), (3, 1, 3), iron))
    m.bone('tail', 'body', (0, 20, 22), ((-12, 20, 22), (6, 2, 4), pale), ((3, 20, 22), (5, 2, 3), pale))
    for i, (x, z) in enumerate(((5, -13), (-13, -13), (5, 8), (-13, 8))):
        m.bone(FOUR[i], 'root', (x + 4, 18, z + 4), ((x, 4, z), (8, 14, 8), brick), ((x - 1, 0, z - 1), (10, 4, 10), brick))
    m.clip('idle', 4, body={'p': bob(1, 4)}, front={'r': swing(0, 3, 4)}, lantern={'r': swing(2, 8, 4)})
    m.clip('walk', 1.6, body={'r': swing(2, 3, 1.6), 'p': bob(1.4, 0.8) | {1.6: (0, 0, 0)}}, front={'r': swing(0, 5, 1.6)}, lantern={'r': swing(2, 22, 1.6)}, **legs(FOUR, 24, 1.6))
    m.clip('attack', 0.6, False, front={'r': {0: (0, 0, 0), 0.2: (-26, 0, 0), 0.36: (30, 0, 0), 0.6: (0, 0, 0)}}, body={'p': {0: (0, 0, 0), 0.2: (0, 3, 3), 0.36: (0, 0, -4), 0.6: (0, 0, 0)}})
    m.clip('windup', 1.4, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 0.5: (6, 0, 0), 1.3: (-9, 0, 0)}, 'p': {0: (0, 0, 0), 1.3: (0, 0, 6)}}, leg_a={'r': {0: (0, 0, 0), 0.4: (-40, 0, 0), 0.7: (0, 0, 0), 1: (-40, 0, 0), 1.3: (0, 0, 0)}})
    m.clip('act', 0.5, body={'r': swing(2, 4, 0.5, 0, (6, 0, 0)), 'p': bob(2, 0.25) | {0.5: (0, 0, 0)}}, front={'r': {0: (10, 0, 0)}}, lantern={'r': swing(2, 30, 0.5)}, **legs(FOUR, 40, 0.5))
    m.clip('calm', 5, body={'p': swing(1, 0.7, 5, 0, (0, -2, 0))}, front={'r': {0: (14, 0, 0)}}, lantern={'r': swing(2, 6, 5)})
    m.leave()
    m.save(False)


def choir():
    m = Model('choir')
    m.bone('stage', 'root', (0, 0, 0), ((-20, 2, -9), (40, 3, 20), wood), ((-18, 5, 2), (36, 4, 9), dark), *[((x, 0, z), (3, 2, 3), dark) for x in (-19, 16) for z in (-8, 7)])
    m.bone('stand', 'stage', (0, 5, -7), ((-1, 5, -7), (1, 9, 1), brass), ((-5, 14, -8), (9, 6, 1), songbook), ((-1, 14, -9), (1, 7, 1), red), rotation=(-6, 0, 0))
    coats = (scarf, wool, plain(CREAM), knit(PATINA))
    singers = ((-15, 5, -3), (7, 5, -3), (-9, 9, 5), (1, 9, 5))
    for i, (x, y, z) in enumerate(singers):
        m.bone(f'singer_{i}', 'stage', (x + 4, y, z + 3), ((x, y, z), (8, 5, 6), embroidered), ((x + 1, y + 5, z), (6, 13, 5), coats[i]), ((x, y + 15, z), (8, 3, 5), coats[i]), ((x + 1, y + 9, z), (6, 1, 5), red, {'inflate': 0.2}))
        m.bone(f'sleeve_left_{i}', f'singer_{i}', (x + 8, y + 17, z + 2), ((x + 8, y + 7, z + 1), (2, 11, 3), embroidered), rotation=(-12, 0, -8))
        m.bone(f'sleeve_right_{i}', f'singer_{i}', (x, y + 17, z + 2), ((x - 2, y + 7, z + 1), (2, 11, 3), embroidered), rotation=(-12, 0, 8))
        m.bone(f'flame_{i}', f'singer_{i}', (x + 4, y + 19, z + 2.5), ((x + 2, y + 18, z + 1), (4, 1, 4), straw), ((x + 3, y + 19, z + 2), (2, 3, 2), linen), ((x + 3, y + 22, z + 2), (2, 3, 2), glow))
    def sing(seconds, lift, open_, order=0):
        out = {}
        for i in range(4):
            out[f'singer_{i}'] = {'r': swing(2, 4, seconds, i * order), 'p': {t: (0, max(0, v[1]), 0) for t, v in swing(1, lift, seconds, i * order).items()}}
            out[f'sleeve_left_{i}'] = {'r': swing(0, open_ * 0.2, seconds, i * order, (-open_, 0, 0))}
            out[f'sleeve_right_{i}'] = {'r': swing(0, open_ * 0.2, seconds, i * order, (-open_, 0, 0))}
            out[f'flame_{i}'] = {'s': {0: (1, 1, 1), seconds * 0.3: (0.92, 1.12, 0.92), seconds * 0.6: (1.06, 0.9, 1.06), seconds: (1, 1, 1)}}
        return out
    m.clip('idle', 4, **sing(4, 0.6, 8, 0.1))
    m.clip('walk', 1.2, stage={'r': swing(2, 3, 1.2), 'p': bob(1, 0.6) | {1.2: (0, 0, 0)}}, **sing(1.2, 1, 12, 0.25))
    m.clip('attack', 0.6, False, stage={'r': {0: (0, 0, 0), 0.2: (-10, 0, 0), 0.36: (20, 0, 0), 0.6: (0, 0, 0)}})
    m.clip('windup', 1.2, 'hold_on_last_frame', **{f'sleeve_{s}_{i}': {'r': {0: (0, 0, 0), 1.1: (-110, 0, 0)}} for s in ('left', 'right') for i in range(4)},
           **{f'singer_{i}': {'p': {0: (0, 0, 0), 1.1: (0, 2, 0)}} for i in range(4)})
    m.clip('act', 4.4, **sing(4.4, 5, 100, 0.25))
    m.clip('calm', 5, **sing(5, 1.2, 40, 0.12))
    m.leave()
    m.save(True)


def long_table():
    m = Model('long_table')
    m.bone('body', 'root', (0, 18, 0), ((-22, 19, -10), (44, 2, 20), wood), ((-20, 16, -8), (40, 3, 16), dark))
    m.bone('cloth', 'body', (0, 21, 0), ((-20, 21, -10), (40, 1, 20), linen), ((-20, 13, -11), (40, 8, 1), embroidered, {'front': eyes(1, 10, 3, (150, 60, 44))}), ((-20, 13, 10), (40, 8, 1), embroidered))
    m.bone('dishes', 'body', (0, 22, 0), *[((x, 22, z), (5, 1, 5), plain(CREAM)) for x in (-18, -8, 3, 13) for z in (-9, 4)], ((-2, 22, -2), (5, 7, 5), brick), ((-1, 29, -1), (3, 1, 3), dark),
           ((6, 22, -2), (7, 4, 5), straw), ((-13, 22, -1), (2, 5, 2), linen), ((-13, 27, -1), (2, 2, 2), plain(GLOW)), *thread(-2, 26, -2, 5, 5))
    for i, (x, z) in enumerate(((17, -8), (-20, -8), (17, 5), (-20, 5))):
        m.bone(FOUR[i], 'root', (x + 1.5, 17, z + 1.5), ((x, 10, z), (3, 7, 3), dark), ((x - 0.5, 7, z - 0.5), (4, 3, 4), wood), ((x, 0, z), (3, 7, 3), dark), ((x - 1, 0, z - 1), (5, 2, 5), wood))
    m.clip('idle', 4, body={'p': bob(0.8, 4)}, cloth={'s': {0: (1, 1, 1), 2: (1.01, 1.04, 1.02), 4: (1, 1, 1)}}, dishes={'p': bob(0.3, 4)})
    m.clip('walk', 1, body={'r': swing(2, 4, 1), 'p': bob(1.5, 0.5) | {1: (0, 0, 0)}}, dishes={'p': {0: (0, 0, 0), 0.25: (0, 2, 0), 0.5: (0, 0, 0), 0.75: (0, 2, 0), 1: (0, 0, 0)}}, **legs(FOUR, 32, 1))
    m.clip('attack', 0.6, False, body={'r': {0: (0, 0, 0), 0.2: (-18, 0, 0), 0.36: (26, 0, 0), 0.6: (0, 0, 0)}}, dishes={'p': {0: (0, 0, 0), 0.36: (0, 6, 0), 0.6: (0, 0, 0)}})
    m.clip('windup', 1.1, 'hold_on_last_frame', body={'r': {0: (0, 0, 0), 1: (-14, 0, 0)}, 'p': {0: (0, 0, 0), 1: (0, -3, 0)}}, dishes={'p': {i * 0.1: (0, i % 2 * 1.5, 0) for i in range(11)}})
    m.clip('act', 0.45, body={'r': {0: (-14, 0, 0), 0.2: (18, 0, 0), 0.45: (-14, 0, 0)}}, dishes={'p': {0: (0, 0, 0), 0.2: (0, 7, -3), 0.45: (0, 0, 0)}})
    m.clip('calm', 5, body={'p': swing(1, 0.5, 5, 0, (0, -1, 0))}, cloth={'s': {0: (1, 1, 1), 2.5: (1.01, 1.05, 1.02), 5: (1, 1, 1)}})
    m.leave(dishes={'p': {0: (0, 0, 0), 1.3: (0, 14, 0)}})
    m.save(False)


KINDS = [match, mitten, key, inkwell, rocking_chair, kite, carousel_horse, kettle, wardrobe, lighthouse, accordion, windmill, bridge, choir, long_table]
for make in KINDS:
    make()
    json.dump({'parent': 'minecraft:item/template_spawn_egg'}, open(path(f'models/item/{make.__name__}_spawn_egg.json'), 'w'), indent=2)

# --- Здобич: дзвінець за рангом і річ, що нагадує про обіцянку ---
RANKS = [('whisper', 0, 1), ('murmur', 0, 2), ('call', 1, 3), ('roar', 2, 5), ('deep', 5, 9)]
KEEPSAKES = {'match': ('stick', 0, 1), 'mitten': ('string', 0, 2), 'key': ('copper_ingot', 0, 1), 'inkwell': ('ink_sac', 1, 2), 'rocking_chair': ('oak_planks', 1, 3),
             'kite': ('paper', 1, 3), 'carousel_horse': ('gold_nugget', 3, 8), 'kettle': ('copper_ingot', 2, 4), 'wardrobe': ('dark_oak_planks', 2, 6), 'lighthouse': ('glowstone_dust', 4, 8),
             'accordion': ('leather', 2, 5), 'windmill': ('bread', 2, 5), 'bridge': ('stone_bricks', 8, 16), 'choir': ('glowstone_dust', 6, 12), 'long_table': ('golden_carrot', 4, 8)}


def drop(item, low, high):
    return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}]}


os.makedirs(DATA + 'loot_table/entities', exist_ok=True)
for index, make in enumerate(KINDS):
    rank, low, high = RANKS[index // 3]
    pools = [drop('bellwardens:raw_chime', low, high), drop('minecraft:' + KEEPSAKES[make.__name__][0], *KEEPSAKES[make.__name__][1:])]
    if rank == 'deep':
        pools.append(drop('bellwardens:bell_bronze_ingot', 2, 4))
    json.dump({'type': 'minecraft:entity', 'pools': pools}, open(DATA + f'loot_table/entities/{make.__name__}.json', 'w'), indent=2)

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


SOUNDS = {
    'voice/whisper': (mixed(1.1, (whisper(1.0, 4), 0, 1), (tick(880, 0.12), 0.1, 0.3)), 0.4),
    'voice/murmur': (mixed(1.5, (whisper(1.3, 6), 0, 0.8), (creak(0.7, 60, 90), 0.4, 0.5)), 0.45),
    'voice/call': (mixed(1.9, (whisper(1.6, 5), 0, 0.5), (groan(1.4, 150, 110), 0.1, 0.5), (bell(246.94, 1.4, 3), 0.3, 0.4)), 0.5),
    'voice/roar': (mixed(2.6, (groan(2.2, 96, 60), 0, 0.8), (creak(1.6, 20, 46), 0.4, 0.5), (bell(130.81, 2.0, 2), 0.3, 0.5)), 0.6),
    'voice/deep': (mixed(3.6, (groan(3.0, 58, 38), 0, 0.8), (wind(3.4, 60, 500, [0, 0.6, 1, 0.4, 0]), 0, 0.7), (bell(65.41, 3.0, 1.2), 0.4, 0.8), (whisper(2.4, 9), 0.7, 0.35)), 0.7),
    'hurt': (mixed(0.5, (creak(0.3, 90, 50), 0, 0.8), (thump(150, 0.3, 20), 0, 0.7), (tick(620, 0.12), 0.02, 0.5)), 0.55),
    'fade': (mixed(1.8, (whisper(1.2, 5), 0, 0.6), (bell(185, 1.6, 3), 0, 0.5), (wind(1.6, 300, 2400, [0.6, 1, 0.3, 0]), 0, 0.6)), 0.55),
    'gift': (mixed(1.2, *[(bell(f, 1.0, 4), s, 0.5) for f, s in ((523.25, 0), (659.25, 0.1), (783.99, 0.2))], (soft(200, 0.3, 16), 0, 0.5)), 0.5),
    'whistle': (mixed(1.9, (shape(np.sin(2 * np.pi * np.cumsum(np.interp(tone(1.8), [0, 1.0, 1.8], [900, 2100, 2250]) + 25 * np.sin(2 * np.pi * 21 * tone(1.8))) / RATE), [0, 1.0, 1.7, 1.8], [0, 0.7, 1, 0]), 0, 0.6),
                      (wind(1.8, 1500, 6000, [0, 0.5, 1, 0]), 0, 0.5)), 0.5),
    'act/match': (mixed(0.9, (crackle(0.25, 40, 1500, 6000), 0, 1), (noise(0.8, 400, 5000) * np.exp(-tone(0.8) * 5), 0.08, 1)), 0.6),
    'act/mitten': (mixed(0.5, (noise(0.4, 200, 1500) * np.exp(-tone(0.4) * 10), 0, 1), (soft(110, 0.3, 14), 0, 0.7)), 0.5),
    'act/key': (mixed(0.7, (tick(1400, 0.1), 0, 0.8), (tick(1150, 0.1), 0.09, 0.7), (clang(880, 0.5, 9), 0.18, 0.5), (thump(220, 0.15, 30), 0.18, 0.5)), 0.55),
    'act/inkwell': (mixed(0.5, (soft(260, 0.15, 24), 0, 1), (noise(0.35, 300, 2200) * np.exp(-tone(0.35) * 14), 0.05, 0.8)), 0.5),
    'act/rocking_chair': (mixed(0.9, (creak(0.5, 40, 120), 0, 0.9), (thump(95, 0.5), 0.1, 0.8), (thump(120, 0.4), 0.45, 0.6)), 0.65),
    'act/kite': (mixed(1.0, (wind(0.9, 500, 4000, [0, 1, 0.6, 0]), 0, 1), (crackle(0.7, 26, 900, 3500), 0, 0.4)), 0.55),
    'act/carousel_horse': (mixed(1.5, *[(bell(f, 0.7, 6), 0.11 * i, 0.4) for i, f in enumerate((523.25, 392, 440, 349.23, 392, 293.66))], *[(thump(130, 0.2, 26), 0.2 * i, 0.6) for i in range(6)]), 0.6),
    'act/kettle': (mixed(2.0, (wind(1.9, 900, 7000, [0, 1, 0.9, 0.7, 0]), 0, 1), (motor(1.8, 70), 0, 0.2)), 0.6),
    'act/wardrobe': (mixed(1.7, (creak(0.8, 30, 90), 0, 0.8), (wind(1.6, 80, 700, [0, 0.6, 1, 0]), 0.1, 1), (thump(70, 0.6), 0.02, 0.5)), 0.65),
    'act/lighthouse': (mixed(2.8, (shape(motor(2.7, 58), [0, 0.3, 2.2, 2.7], [0, 1, 0.8, 0]), 0, 0.7), (bell(98, 2.4, 1.6), 0, 0.7), (soft(82.4, 2.4, 1.2), 0.1, 0.7)), 0.7),
    'act/accordion': (mixed(1.6, *[(shape(motor(1.4, f), [0, 0.15, 1.0, 1.4], [0, 1, 0.7, 0]), 0, 0.4) for f in (146.83, 174.61, 220)], (thump(60, 0.7), 0, 0.7)), 0.6),
    'act/windmill': (mixed(3.0, (wind(3.0, 100, 1400, [0, 1, 0.6, 1, 0.6, 1, 0]), 0, 1), *[(creak(0.3, 50, 34), 0.3 + 0.5 * i, 0.4) for i in range(5)]), 0.65),
    'act/bridge': (mixed(2.2, (groan(1.6, 70, 44), 0, 0.7), *[(thump(48, 0.6, 9), 0.32 * i, 1) for i in range(5)], (crackle(1.6, 40, 300, 1800), 0, 0.5)), 0.8),
    'act/choir': (mixed(2.4, *[(bell(f, 2.2, 1.6), s, 0.5) for f, s in ((196, 0), (293.66, 0.02), (392, 0.04))], *[(shape(soft(f, 2.0, 0.8), [0, 0.3, 2.0], [0, 1, 0]), 0, 0.4) for f in (196, 293.66)]), 0.7),
    'act/long_table': (mixed(1.6, (thump(80, 0.6), 0, 1), *[(glassy(900 + 140 * i, 0.4, 12), 0.05 + 0.07 * i, 0.35) for i in range(6)], (crackle(0.6, 20, 900, 3000), 0.1, 0.5)), 0.65),
}
for name, (wave, peak) in SOUNDS.items():
    write(wave, f'unheard/{name}.ogg', peak)
