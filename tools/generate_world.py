"""Створює людей, речі тихої зони, блоки, предмети й звуки світу. Самі споруди будує generate_structures.py.
Зі старих файлів дописує лише icons.png. Потрібні numpy, Pillow та ffmpeg. Запуск з кореня: python3 tools/generate_world.py"""
import json
import math
import os
import subprocess

import numpy as np
from PIL import Image

ROOT = 'src/main/resources/assets/bellwardens/'
DATA = 'src/main/resources/data/bellwardens/'
rng = np.random.default_rng(1213)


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


VOID = pal((14, 16, 24), (18, 20, 30))
void = plain(VOID)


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


SKIN = pal((222, 178, 142), (216, 170, 134), (228, 186, 150))
TAN = pal((190, 140, 104), (182, 132, 96), (198, 148, 112))
GREY = pal((176, 174, 168), (164, 162, 156), (188, 186, 180))
HAIR = pal((104, 70, 44), (94, 62, 38), (116, 80, 52))
LEATHER = pal((116, 80, 54), (106, 72, 48), (126, 88, 60))
SOOT = pal((70, 62, 58), (62, 54, 52), (80, 70, 64))
MOSS = pal((92, 108, 78), (84, 98, 70), (102, 118, 86))
SHEEP = pal((214, 202, 178), (204, 190, 166), (224, 214, 192))
SALTY = pal((226, 224, 220), (214, 212, 210), (236, 234, 230), (206, 200, 200))
DUSK = pal((92, 98, 128), (84, 90, 118), (102, 108, 140))
PLUM = pal((128, 74, 92), (118, 66, 84), (140, 84, 102))
SACK = pal((172, 146, 104), (162, 136, 94), (182, 156, 114))
skin, tan, grey, hair, soot = plain(SKIN), plain(TAN), plain(GREY), plain(HAIR), coat(SOOT)
leather, moss, sheep, salty, dusk, plum, sack = plain(LEATHER), coat(MOSS), knit(SHEEP), plain(SALTY), coat(DUSK), coat(PLUM), coat(SACK)
amber = plain(GLOW)
GLOWING = (glow, heat, amber)
HOLD = 'hold_on_last_frame'


def face(palette, brow=HAIR, closed=False, beard=None, tired=False):
    """Людське обличчя: очі з білком, брови, ніс і рот. Насічки замість очей мають лише Нечуті."""
    def paint(img, mask):
        w = img.shape[1]
        mid = w // 2
        for side in (-1, 1):
            x = mid + (1 if side > 0 else -3)
            if closed:
                img[4, x:x + 2] = palette[0] * 0.6
            else:
                img[4, x:x + 2] = (240, 236, 228)
                img[4, x + (0 if side > 0 else 1)] = (58, 44, 38)
            img[2 if not tired else 3, x:x + 2] = brow[0]
        img[5:6, mid - 1:mid + 1] = palette[1] * 0.86
        if beard is None:
            img[7, mid - 1:mid + 1] = palette[1] * 0.62
        else:
            img[6:, 1:w - 1] = beard[rng.integers(0, len(beard), (img.shape[0] - 6, w - 2))]
            img[7, mid - 1:mid + 1] = palette[1] * 0.55
    return paint


def person(name, flesh, looks, top, sleeve, bottom, shoe, wide=8, skirt=None):
    """Основа людини: ноги або спідниця, тулуб, руки й голова. Далі кожен дістає своє вбрання."""
    m = Model(name)
    m.bone('body', 'root', (0, 11, 0), ((-wide / 2, 11, -3), (wide, 11, 6), top))
    m.bone('head', 'body', (0, 22, 0), ((-4, 22, -4), (8, 8, 8), flesh, {'front': looks}), ((-1, 24, -5), (2, 2, 1), flesh))
    for side, label in ((1, 'left'), (-1, 'right')):
        x = wide / 2 if side > 0 else -wide / 2 - 3
        m.bone(f'arm_{label}', 'body', (side * (wide / 2 + 1), 21, 0), ((x, 12, -2), (3, 10, 4), sleeve), ((x, 9, -2), (3, 3, 4), flesh))
        if skirt is None:
            leg = 0 if side > 0 else -4
            m.bone(f'leg_{label}', 'root', (side * 2, 11, 0), ((leg, 3, -2), (4, 8, 4), bottom), ((leg, 0, -3), (4, 3, 5), shoe))
        else:
            leg = 1 if side > 0 else -3
            m.bone(f'leg_{label}', 'root', (side * 2, 5, 0), ((leg, 0, -3), (2, 4, 5), shoe))
    if skirt is not None:
        m.bone('skirt', 'root', (0, 12, 0), ((-wide / 2 - 0.5, 8, -3.5), (wide + 1, 4, 7), skirt), ((-wide / 2 - 1.5, 2, -4.5), (wide + 3, 6, 9), skirt))
    return m


def moves(m, slow=1.0, greet=None, extra_idle=None, extra_walk=None, stoop=0, skirt=False):
    """Спільні рухи: стоять, дихаючи, ходять і вітаються кожен по-своєму."""
    s = round(3.2 * slow, 2)
    w = round(0.9 * slow, 2)
    m.clip('idle', s, body={'r': swing(2, 1.2, s, 0, (stoop, 0, 0)), 'p': bob(-0.25, s)}, arm_left={'r': swing(0, 3, s, 0, (0, 0, 4))}, arm_right={'r': swing(0, -3, s, 0, (0, 0, -4))}, **(extra_idle or {}))
    walk = {'leg_left': {'r': swing(0, 26, w, 0.25)}, 'leg_right': {'r': swing(0, 26, w, 0.75)}}
    if skirt:
        walk['skirt'] = {'r': swing(2, 4, w)}
    m.clip('walk', w, body={'r': swing(2, 2, w, 0, (stoop + 2, 0, 0)), 'p': bob(0.6, w / 2) | {w: (0, 0, 0)}}, arm_left={'r': swing(0, 22, w, 0.75, (0, 0, 4))}, arm_right={'r': swing(0, 22, w, 0.25, (0, 0, -4))}, **walk, **(extra_walk or {}))
    m.clip('greet', 1.4, False, **(greet or {'arm_right': {'r': {0: (0, 0, -4), 0.3: (-20, 0, -150), 0.6: (-20, 0, -125), 0.9: (-20, 0, -150), 1.4: (0, 0, -4)}}}))


def odarka():
    m = person('odarka', tan, face(TAN, SOOT), linen, linen, None, soot, 10, plain(SOOT))
    # Шкіряний фартух зі слідами іскор, закасані рукави, хустка вузлом наперед.
    m.bone('apron', 'body', (0, 20, -3), ((-4, 11, -4), (8, 9, 1), leather, {'front': both(spot(1, 5, 1, 1, HEAT), spot(5, 3, 1, 1, HEAT), spot(3, 7, 1, 1, SOOT))}), ((-5, 11, -3.4), (10, 1, 7), leather, {'inflate': 0.3}))
    m.bone('apron_low', 'skirt', (0, 12, -4), ((-4, 3, -5.4), (8, 9, 1), leather))
    m.bone('scarf', 'head', (0, 28, 0), ((-4, 27, -4), (8, 4, 8), red, {'inflate': 0.6}), ((-4, 23, 2), (8, 5, 3), red, {'inflate': 0.4}), ((-2, 30, -6), (2, 2, 2), red), ((1, 31, -6), (2, 1, 2), red))
    for side, label in ((1, 'left'), (-1, 'right')):
        x = 5 if side > 0 else -8
        m.bone(f'glove_{label}', f'arm_{label}', (side * 6, 12, 0), ((x, 9, -2), (3, 5, 4), leather, {'inflate': 0.35}))
    # Ливарний ківш на довгому держаку.
    m.bone('ladle', 'arm_right', (-6, 10, 0), ((-7, 10, -14), (1, 1, 18), iron), ((-9, 7, -18), (5, 4, 4), iron), ((-8, 10, -17), (3, 1, 2), heat))
    moves(m, 1, {'arm_right': {'r': {0: (0, 0, -4), 0.35: (-60, 0, -10), 0.7: (-40, 0, -10), 1: (-60, 0, -10), 1.4: (0, 0, -4)}}, 'head': {'r': {0: (0, 0, 0), 0.4: (10, 0, 0), 1: (10, 0, 0), 1.4: (0, 0, 0)}}}, skirt=True)
    m.save(True)


def yukhym():
    m = person('yukhym', skin, face(SKIN, GREY, beard=GREY), moss, moss, dark, black, 8)
    # Довга свита, вуса, солом'яний бриль і зв'язка карбованих паличок.
    for side, label in ((1, 'left'), (-1, 'right')):
        x = 0 if side > 0 else -4
        m.bone(f'tail_{label}', 'body', (side * 2, 12, 0), ((x, 4, -3.4), (4, 8, 7), moss))
    m.bone('belt', 'body', (0, 13, 0), ((-4, 12, -3), (8, 2, 6), red, {'inflate': 0.4}))
    m.bone('tally', 'belt', (4, 13, -3), *[((3 + i * 0.7, 7 + i % 2, -5 + i * 0.9), (1, 7, 1), pale) for i in range(4)])
    m.bone('moustache', 'head', (0, 24, -4), ((-4, 23, -5), (3, 1, 1), grey), ((1, 23, -5), (3, 1, 1), grey), ((-5, 21, -5), (1, 3, 1), grey), ((4, 21, -5), (1, 3, 1), grey))
    m.bone('hat', 'head', (0, 29, 0), ((-7, 29, -7), (14, 1, 14), weave), ((-4, 30, -4), (8, 3, 8), weave), ((-4, 30, -4), (8, 1, 8), red, {'inflate': 0.2}), ((3, 30, -5), (1, 5, 1), pale))
    m.bone('tablet', 'arm_left', (5, 10, -2), ((2, 8, -6), (7, 9, 1), pale, {'front': both(spot(1, 1, 1, 6, SOOT), spot(3, 2, 3, 1, REDS), spot(3, 4, 2, 1, SOOT), spot(3, 6, 3, 1, SOOT))}))
    idle = {'arm_left': {'r': {0: (-42, 0, 8)}}, 'arm_right': {'r': {0: (-40, 12, -4), 0.8: (-46, 26, -4), 1.6: (-40, 12, -4), 2.2: (-46, 26, -4), 3.2: (-40, 12, -4)}}}
    m.clip('idle', 3.2, body={'r': swing(2, 1, 3.2), 'p': bob(-0.25, 3.2)}, tail_left={'r': swing(0, 2, 3.2)}, tail_right={'r': swing(0, -2, 3.2)}, **idle)
    m.clip('walk', 1, body={'r': {0: (3, 0, 0)}, 'p': bob(0.6, 0.5) | {1: (0, 0, 0)}}, arm_left={'r': {0: (-42, 0, 8)}}, arm_right={'r': swing(0, 22, 1, 0.25)}, leg_left={'r': swing(0, 26, 1, 0.25)}, leg_right={'r': swing(0, 26, 1, 0.75)}, tail_left={'r': swing(0, 14, 1, 0.25)}, tail_right={'r': swing(0, 14, 1, 0.75)})
    m.clip('greet', 1.4, False, arm_right={'r': {0: (-40, 12, -4), 0.35: (-150, 0, 20), 0.8: (-150, 0, 20), 1.4: (-40, 12, -4)}}, hat={'p': {0: (0, 0, 0), 0.35: (0, 0, 0), 0.6: (0, 4, 0), 0.8: (0, 4, 0), 1.1: (0, 0, 0)}, 'r': {0: (0, 0, 0), 0.6: (-14, 0, 0), 1.1: (0, 0, 0)}}, head={'r': {0: (0, 0, 0), 0.6: (12, 0, 0), 1.4: (0, 0, 0)}}, arm_left={'r': {0: (-42, 0, 8)}})
    m.save(False)


def mokryna():
    m = person('mokryna', skin, face(SKIN, GREY), embroidered, embroidered, None, red, 10, plum)
    # Кругла, у трьох хустках, коси навколо голови, у вузлі веретено, під рукою кошик із мотками.
    m.bone('shawl', 'body', (0, 21, 0), ((-6, 16, -4), (12, 6, 8), scarf, {'inflate': 0.3}), ((-3, 11, -4), (6, 5, 1), scarf, {'inflate': 0.2}))
    m.bone('apron', 'skirt', (0, 12, -4), ((-4, 3, -5.3), (8, 8, 1), embroidered))
    m.bone('hair', 'head', (0, 29, 0), ((-4, 28, -4), (8, 3, 8), grey, {'inflate': 0.4}), ((-4, 22, 2), (8, 6, 3), grey, {'inflate': 0.3}), ((-2, 30, 0), (5, 4, 5), knit(GREY)), ((-6, 32, 2), (13, 1, 1), pale), ((6, 31, 1), (2, 3, 3), wool))
    m.bone('basket', 'arm_left', (6, 11, -2), ((3, 5, -7), (9, 5, 8), weave), ((4, 9, -6), (4, 3, 4), knit(WOOLS)), ((8, 9, -4), (3, 4, 3), scarf), ((5, 9, -2), (4, 3, 3), sheep), ((7, 10, -7), (1, 6, 1), dark), ((7, 10, 0), (1, 6, 1), dark), ((7, 15, -7), (1, 1, 8), dark))
    m.clip('idle', 3.6, body={'r': swing(2, 1.5, 3.6), 'p': bob(-0.3, 3.6)}, arm_left={'r': {0: (-28, 0, -6)}}, arm_right={'r': {0: (-52, 34, 0), 0.6: (-60, 26, 0), 1.2: (-52, 34, 0), 1.8: (-60, 26, 0), 2.4: (-52, 34, 0), 3: (-60, 26, 0), 3.6: (-52, 34, 0)}}, head={'r': swing(2, 2, 3.6)})
    m.clip('walk', 1, body={'r': swing(2, 4, 1), 'p': bob(0.5, 0.5) | {1: (0, 0, 0)}}, skirt={'r': swing(2, 5, 1)}, arm_left={'r': {0: (-28, 0, -6)}}, arm_right={'r': swing(0, 18, 1, 0.25)}, leg_left={'r': swing(0, 22, 1, 0.25)}, leg_right={'r': swing(0, 22, 1, 0.75)})
    m.clip('greet', 1.4, False, arm_left={'r': {0: (-28, 0, -6)}}, arm_right={'r': {0: (-52, 34, 0), 0.4: (-80, -30, -20), 1: (-80, -30, -20), 1.4: (-52, 34, 0)}}, body={'r': {0: (0, 0, 0), 0.5: (12, 0, 0), 1: (12, 0, 0), 1.4: (0, 0, 0)}})
    m.save(False)


def sava():
    m = person('sava', tan, face(TAN, HAIR, beard=HAIR), linen, linen, plain(DUSK), leather, 8)
    # Кожушок навстіж, висока повстяна шапка, торба через плече й ґирлиґа з малим дзвоником.
    m.bone('coat', 'body', (0, 21, 0), ((-4, 9, -3), (3, 13, 6), sheep, {'inflate': 0.5}), ((1, 9, -3), (3, 13, 6), sheep, {'inflate': 0.5}), ((-4, 9, 1), (8, 13, 2), sheep, {'inflate': 0.55}))
    m.bone('hat', 'head', (0, 29, 0), ((-4, 28, -4), (8, 3, 8), sheep, {'inflate': 0.7}), ((-3, 31, -3), (6, 5, 6), soot), ((-2, 36, -1), (4, 2, 4), soot))
    m.bone('bag', 'body', (4, 14, 3), ((3, 6, -1), (4, 7, 6), sack), ((3, 11, -1.4), (4, 3, 6), sack, {'inflate': 0.3}), ((-3, 14, -3.8), (7, 1, 1), leather))
    m.bone('staff', 'arm_right', (-5, 10, -2), ((-6, 0, -4), (1, 34, 1), dark), ((-6, 33, -4), (1, 1, 5), dark), ((-6, 31, 0), (1, 3, 1), dark))
    m.bone('small_bell', 'staff', (-5.5, 33, -3.5), ((-6.5, 29, -7), (3, 3, 3), brass), ((-7, 28, -7.5), (4, 1, 4), brass), ((-6, 32, -6), (1, 2, 1), leather))
    bell_ = lambda s, a: {'small_bell': {'r': swing(0, a, s)}}
    m.clip('idle', 3.4, body={'r': swing(2, 1.5, 3.4, 0, (2, 0, 0)), 'p': bob(-0.25, 3.4)}, arm_right={'r': {0: (-24, 0, -6)}}, staff={'r': {0: (22, 0, 6)}}, arm_left={'r': swing(0, 4, 3.4, 0, (0, 0, 6))}, **bell_(3.4, 6))
    m.clip('walk', 1, body={'r': {0: (4, 0, 0)}, 'p': bob(0.7, 0.5) | {1: (0, 0, 0)}}, arm_right={'r': swing(0, 16, 1, 0.25, (-20, 0, -6))}, staff={'r': {0: (16, 0, 6)}}, arm_left={'r': swing(0, 24, 1, 0.75)}, leg_left={'r': swing(0, 28, 1, 0.25)}, leg_right={'r': swing(0, 28, 1, 0.75)}, bag={'r': swing(2, 6, 1)}, **bell_(1, 24))
    m.clip('greet', 1.4, False, arm_right={'r': {0: (-24, 0, -6), 0.3: (-60, 0, -6), 0.5: (-20, 0, -6), 0.8: (-60, 0, -6), 1: (-20, 0, -6), 1.4: (-24, 0, -6)}}, staff={'r': {0: (22, 0, 6), 0.3: (56, 0, 6), 0.5: (18, 0, 6), 0.8: (56, 0, 6), 1: (18, 0, 6), 1.4: (22, 0, 6)}}, small_bell={'r': swing(0, 50, 0.35) | {0.7: (0, 0, 40), 1: (0, 0, -30), 1.4: (0, 0, 0)}})
    m.save(False)


def hnat():
    m = person('hnat', salty, face(SALTY, GREY, tired=True), dusk, dusk, plain(SOOT), black, 9)
    # Сіль наросла на плечах і бровах, рот замотано шарфом, на касці свічка. Говорить молотком.
    m.bone('crust', 'body', (0, 21, 0), ((-6, 20, -3), (4, 3, 5), salty), ((2, 21, -2), (5, 2, 5), salty), ((-2, 18, 2), (5, 5, 2), salty), ((4, 23, -1), (2, 3, 2), salty), ((-5, 22, 0), (2, 2, 2), salty))
    m.bone('muffler', 'head', (0, 23, 0), ((-4, 21, -4), (8, 4, 8), scarf, {'inflate': 0.7}), ((1, 14, -6), (3, 8, 1), scarf))
    m.bone('helmet', 'head', (0, 29, 0), ((-4, 28, -4), (8, 3, 8), leather, {'inflate': 0.6}), ((-5, 28, -7), (10, 1, 3), leather), ((-1, 31, -5), (2, 1, 2), brass), ((-1, 32, -5), (2, 3, 2), linen), ((-0.5, 35, -4.5), (1, 2, 1), amber))
    m.bone('hammer', 'arm_right', (-6, 10, -1), ((-7, 9, -9), (1, 1, 10), wood), ((-9, 7, -12), (5, 5, 3), iron))
    tap = {0: (-20, 0, -4), 1.8: (-20, 0, -4), 2.0: (-66, 0, -4), 2.12: (-26, 0, -4), 2.32: (-66, 0, -4), 2.44: (-26, 0, -4), 2.64: (-66, 0, -4), 2.76: (-26, 0, -4), 4: (-20, 0, -4)}
    m.clip('idle', 4, body={'r': swing(2, 1, 4, 0, (8, 0, 0)), 'p': bob(-0.25, 4)}, head={'r': {0: (-6, 0, 0)}}, arm_right={'r': tap}, arm_left={'r': {0: (-46, 24, 4)}})
    m.clip('walk', 1.2, body={'r': swing(2, 3, 1.2, 0, (12, 0, 0)), 'p': bob(0.4, 0.6) | {1.2: (0, 0, 0)}}, head={'r': {0: (-10, 0, 0)}}, arm_left={'r': swing(0, 16, 1.2, 0.75)}, arm_right={'r': swing(0, 14, 1.2, 0.25, (-16, 0, -4))}, leg_left={'r': swing(0, 20, 1.2, 0.25)}, leg_right={'r': swing(0, 20, 1.2, 0.75)})
    m.clip('greet', 1.4, False, body={'r': {0: (8, 0, 0)}}, arm_left={'r': {0: (-46, 24, 4), 0.2: (-80, 24, 4), 1.2: (-80, 24, 4), 1.4: (-46, 24, 4)}}, arm_right={'r': {0: (-20, 0, -4), 0.25: (-100, 20, 0), 0.4: (-70, 20, 0), 0.6: (-100, 20, 0), 0.75: (-70, 20, 0), 1.4: (-20, 0, -4)}})
    m.save(True)


def stray():
    m = person('stray', skin, face(SKIN, HAIR, tired=True), linen, linen, linen, skin, 8)
    # Вийшли з хати в чому були: сорочка, ковдра на плечах, один чобіт і погаслий ліхтар.
    m.bone('blanket', 'body', (0, 21, 1), ((-6, 6, -2), (12, 16, 6), knit(WOOLS), {'inflate': 0.2}), ((-6, 18, -4), (4, 4, 3), knit(WOOLS), {'inflate': 0.2}), ((2, 18, -4), (4, 4, 3), knit(WOOLS), {'inflate': 0.2}))
    m.bone('hair', 'head', (0, 29, 0), ((-4, 28, -4), (8, 3, 8), hair, {'inflate': 0.4}), ((-4, 22, 2), (8, 6, 2), hair, {'inflate': 0.4}), ((2, 30, -3), (3, 2, 3), hair))
    m.bone('boot', 'leg_left', (2, 3, 0), ((0, 0, -3), (4, 5, 5), leather, {'inflate': 0.35}))
    m.bone('lantern', 'arm_right', (-5, 10, 0), ((-7, 3, -3), (5, 6, 5), iron), ((-6, 4, -2.5), (3, 4, 4), void, {'inflate': 0.6}), ((-5, 9, -1), (1, 2, 1), iron))
    huddle = {'arm_left': {'r': {0: (-70, -34, 0)}}, 'arm_right': {'r': {0: (-20, 0, -4)}}}
    m.clip('sit', 3, root={'p': {0: (0, -8, 0)}}, body={'r': swing(0, 2, 3, 0, (10, 0, 0))}, head={'r': swing(1, 10, 3, 0, (12, 0, 0))}, leg_left={'r': {0: (-84, -12, 0)}}, leg_right={'r': {0: (-78, 14, 0)}}, blanket={'r': {0: (-8, 0, 0)}, 's': {0: (1.05, 0.72, 1.05)}, 'p': {0: (0, 3, 0)}}, **huddle)
    m.clip('idle', 2.6, body={'r': swing(2, 2, 2.6, 0, (6, 0, 0)), 'p': bob(-0.3, 1.3) | {2.6: (0, 0, 0)}}, head={'r': swing(1, 16, 2.6)}, lantern={'r': swing(0, 6, 2.6)}, **huddle)
    m.clip('walk', 0.9, body={'r': swing(2, 4, 0.9, 0, (8, 0, 0)), 'p': bob(0.8, 0.45) | {0.9: (0, 0, 0)}}, blanket={'r': swing(0, 5, 0.9, 0, (8, 0, 0))}, lantern={'r': swing(0, 26, 0.9)}, leg_left={'r': swing(0, 28, 0.9, 0.25)}, leg_right={'r': swing(0, 28, 0.9, 0.75)}, **huddle)
    m.save(False)


def muffled_bell():
    m = Model('muffled_bell')
    m.bone('frame', 'root', (0, 0, 0), ((-11, 0, -2), (3, 30, 4), pale), ((8, 0, -2), (3, 30, 4), pale), ((-12, 29, -2), (24, 3, 4), wood), ((-12, 0, -5), (5, 2, 10), dark), ((7, 0, -5), (5, 2, 10), dark), ((-1, 32, -1), (2, 1, 2), brass))
    m.bone('bell', 'frame', (0, 29, 0), ((-1, 25, -1), (2, 4, 2), iron), ((-3, 23, -3), (6, 3, 6), patina), ((-4, 14, -4), (8, 9, 8), patina, {'front': both(spot(1, 3, 1, 4, BRASS), spot(3, 2, 2, 5, BRASS), spot(6, 3, 1, 4, BRASS))}),
           ((-5, 11, -5), (10, 3, 10), patina), ((-6, 9, -6), (12, 2, 12), brass))
    m.bone('clapper', 'bell', (0, 22, 0), ((-0.5, 9, -0.5), (1, 11, 1), iron), ((-1.5, 6, -1.5), (3, 3, 3), brass))
    # Чотири шари вовни: зовнішній четвертий знімають першим.
    for layer, (y, h, half, thick) in enumerate(((21, 5, 4, SHEEP), (16, 6, 5, GREY), (11, 6, 6, SHEEP), (7, 5, 7, GREY)), 1):
        m.bone(f'wool{layer}', 'bell', (0, y, 0), ((-half, y, -half), (half * 2, h, half * 2), knit(thick), {'inflate': 0.6}), ((half - 1, y - 3, -half - 1), (2, 5, 2), knit(thick)), ((-half, y + 1, -half - 1), (half * 2, 1, 1), red))
    m.clip('idle', 4, bell={'r': swing(2, 1.5, 4)})
    m.clip('tug', 0.35, False, bell={'r': {0: (0, 0, 0), 0.08: (0, 0, 16), 0.18: (0, 0, -10), 0.35: (0, 0, 0)}}, frame={'r': {0: (0, 0, 0), 0.08: (0, 0, 2), 0.35: (0, 0, 0)}})
    m.clip('ring', 1.6, bell={'r': swing(0, 24, 1.6)}, clapper={'r': swing(0, -34, 1.6, 0.06)})
    m.save(False)


def bundle():
    m = Model('bundle')
    m.bone('sack', 'root', (0, 0, 0), ((-6, 0, -5), (12, 7, 10), sack), ((-5, 7, -4), (10, 2, 8), sack), ((-6, 2, -5), (12, 1, 10), red, {'inflate': 0.15}), ((3, 3, -6), (3, 3, 1), scarf))
    m.bone('knot', 'sack', (0, 9, 0), ((-2, 8, -2), (4, 3, 4), sack), ((-6, 9, -1), (4, 2, 2), sack), ((2, 9, -1), (4, 2, 2), sack))
    m.bone('stick', 'root', (0, 9, 0), ((-13, 9, 2), (24, 1, 1), dark), rotation=(0, 24, 8))
    m.clip('idle', 2, sack={'s': {0: (1, 1, 1), 1: (1.02, 0.98, 1.02), 2: (1, 1, 1)}})
    m.clip('open', 0.6, HOLD, knot={'r': {0: (0, 0, 0), 0.3: (-60, 0, 20), 0.6: (-110, 0, 40)}, 'p': {0: (0, 0, 0), 0.3: (0, 4, 2), 0.6: (4, -7, 8)}, 's': {0: (1, 1, 1), 0.6: (1.2, 0.5, 1.2)}}, sack={'s': {0: (1, 1, 1), 0.3: (1.05, 1.1, 1.05), 0.6: (1.12, 0.62, 1.12)}})
    m.save(False)


for build in (odarka, yukhym, mokryna, sava, hnat, stray, muffled_bell, bundle):
    build()


# --- Туман: м'які клапті й смуга, яка безшовно повторюється по колу ---
def cloud(w, h, scale, wrap_x=True):
    """Плавний шум із кількох хвиль, що сходяться на краях."""
    y, x = np.mgrid[0:h, 0:w]
    out = np.zeros((h, w))
    for i in range(1, 7):
        for _ in range(3):
            fx, fy, p = int(rng.integers(-i, i + 1)), int(rng.integers(-i, i + 1)), rng.uniform(0, math.tau)
            out += np.sin(math.tau * (fx * x / w * scale + fy * y / h) + p) / i
    return (out - out.min()) / (out.max() - out.min())


def mist():
    y, x = np.mgrid[0:64, 0:64]
    soft_ = np.clip(1 - np.hypot(x - 31.5, y - 31.5) / 31, 0, 1) ** 1.4
    img = np.full((64, 64, 4), 255.0)
    img[..., 3] = np.clip(soft_ * (0.35 + 0.9 * cloud(64, 64, 1)), 0, 1) * 235
    Image.fromarray(img.astype(np.uint8), 'RGBA').save(path('textures/entity/mist.png'))
    rise = np.linspace(0, 1, 64)[:, None]
    wall = np.full((64, 128, 4), 255.0)
    wall[..., 3] = np.clip(rise ** 1.3 * (0.25 + 1.1 * cloud(128, 64, 1)) * np.clip(rise * 1.6, 0, 1), 0, 1) * 235
    Image.fromarray(wall.astype(np.uint8), 'RGBA').save(path('textures/entity/mist_wall.png'))


mist()


# --- Блоки ---
def block_image(name, img):
    alpha = img if img.shape[2] == 4 else np.dstack([img, np.full(img.shape[:2], 255.0)])
    Image.fromarray(np.clip(alpha, 0, 255).astype(np.uint8), 'RGBA').save(path(f'textures/block/{name}.png'))


def salt_grain():
    """Сіль: світлі грані кристалів із рожевуватими прожилками."""
    img = SALTY[rng.integers(0, 4, (16, 16))] * rng.uniform(0.97, 1.03, (16, 16, 1))
    for _ in range(7):
        y, x, w, h = rng.integers(0, 13), rng.integers(0, 13), rng.integers(3, 6), rng.integers(3, 6)
        img[y:y + h, x:x + w] *= rng.uniform(0.93, 1.05)
        img[y, x:x + w] = np.minimum(255, img[y, x:x + w] * 1.08)
        img[y:y + h, x:x + 1] *= 0.93
    for _ in range(9):
        img[rng.integers(16), rng.integers(16)] = (222, 190, 186)
    return img


def salt_brick():
    img = salt_grain()
    for y in range(16):
        for x in range(16):
            if y % 8 == 7 or (x + (y // 8) * 8) % 16 == 15:
                img[y, x] = img[y, x] * 0.72
            elif y % 8 == 0:
                img[y, x] = np.minimum(255, img[y, x] * 1.05)
    return img


def lamp():
    y, x = np.mgrid[0:16, 0:16]
    far = np.hypot(x - 7.5, y - 7.5)[..., None]
    img = np.array((255, 176, 104)) * np.clip(1.15 - far / 22, 0, 1.2) * rng.uniform(0.95, 1.05, (16, 16, 1))
    for i in range(0, 16, 5):
        img[:, i] *= 0.86
        img[(i + 3) % 16] *= 0.9
    img[5:11, 6:10] = np.minimum(255, img[5:11, 6:10] * 1.2 + 24)
    return img


def seal():
    img = np.zeros((16, 16, 4))
    img[..., :3] = SALTY[rng.integers(0, 4, (16, 16))]
    y, x = np.mgrid[0:16, 0:16]
    img[..., 3] = 120 + 60 * ((x + 2 * y) % 7 == 0) + 40 * ((3 * x - y) % 11 == 0)
    # Насічки, викарбувані на плівці: стукіт, який вона чекає.
    for i, (cx, cy) in enumerate(((3, 4), (8, 3), (12, 6), (5, 10), (10, 11))):
        img[cy:cy + 3, cx] = (*PATINA[i % 4], 230)
    return img


def echo(phase):
    img = salt_grain()
    color = {'still': PATINA[3] * 0.8, 'knocking': PATINA[2], 'listening': np.array((255, 196, 96)), 'answered': np.array((255, 236, 190))}[phase]
    y, x = np.mgrid[0:16, 0:16]
    far = np.hypot(x - 7.5, y - 7.5)
    rings = {'still': (6,), 'knocking': (3, 6), 'listening': (2.6, 5, 7.2), 'answered': (1.5, 3.4, 5.3, 7.2)}[phase]
    for r in rings:
        img[np.abs(far - r) < 0.55] = color
    if phase == 'answered':
        img[far < 1.6] = (255, 250, 230)
    img[7:9, 7:9] = color * 0.9
    img[0] *= 0.86
    img[-1] *= 0.76
    return img


def clay_mould():
    img = pal((168, 120, 84), (158, 110, 76), (178, 130, 92))[rng.integers(0, 3, (16, 16))]
    for y in range(16):
        img[y] *= 1 + 0.07 * math.sin(y * 1.9)
    img[4::7] *= 0.82
    for x in range(1, 15, 3):
        img[9:12, x] *= 0.7
    return img


def board_front():
    """Дошка з берестяними бирками на цвяшках і червоних нитках."""
    img = grain(WOOD, 4)(16, 16, '') * 0.82
    for x, y, w, h, tilt in ((1, 2, 5, 6, 0), (7, 1, 4, 5, 1), (12, 3, 3, 6, 0), (2, 9, 4, 5, 1), (7, 8, 6, 6, 0), (13, 11, 2, 4, 0)):
        tag_ = PALE[rng.integers(0, 4, (h, w))]
        img[y:y + h, x:x + w] = tag_
        img[y + h - 1, x:x + w] *= 0.8
        img[y, x + w // 2] = REDS[0]
        for row in range(y + 2, y + h - 1, 2):
            img[row, x + 1:x + w - 1 - (row + tilt) % 2] = (74, 58, 48)
    return img


def rough(palette, size=16):
    return lambda: grain(palette, 5)(size, size, '')


block_image('salt_block', salt_grain())
block_image('salt_bricks', salt_brick())
block_image('salt_lamp', lamp())
block_image('salt_seal', seal())
for phase in ('still', 'knocking', 'listening', 'answered'):
    block_image(f'echo_stone_{phase}', echo(phase))
block_image('bell_mould', clay_mould())
block_image('request_board', board_front())
block_image('request_board_frame', grain(PALE, 5)(16, 16, ''))
block_image('word_bucket', grain(WOOD, 4)(16, 16, '') * np.where(np.isin(np.arange(16), (3, 11))[:, None, None], 0.55, 1))
WAX = pal((236, 224, 196), (228, 214, 184), (242, 232, 208))
wax = WAX[rng.integers(0, 3, (16, 16))]
wax[:, ::5] *= 0.92
block_image('window_candle', wax)
block_image('window_candle_flame', np.where((np.arange(16) < 7)[:, None, None], np.array((255, 226, 140.0)), np.array((255, 160, 70.0))) * np.ones((16, 16, 1)))
block_image('window_candle_saucer', BRASS[rng.integers(0, 4, (16, 16))])


def model(name, value):
    json.dump(value, open(path(f'models/block/{name}.json'), 'w'), indent=2)


def state(name, value):
    json.dump(value, open(path(f'blockstates/{name}.json'), 'w'), indent=2)


def held(name, parent=None):
    json.dump({'parent': f'bellwardens:block/{parent or name}'}, open(path(f'models/item/{name}.json'), 'w'), indent=2)


def box(x1, y1, z1, x2, y2, z2, texture, **own):
    faces = {}
    for side in ('north', 'south', 'east', 'west', 'up', 'down'):
        a, b = {'north': (x2 - x1, y2 - y1), 'south': (x2 - x1, y2 - y1), 'east': (z2 - z1, y2 - y1), 'west': (z2 - z1, y2 - y1), 'up': (x2 - x1, z2 - z1), 'down': (x2 - x1, z2 - z1)}[side]
        faces[side] = {'uv': [0, 0, min(16, a), min(16, b)], 'texture': '#' + own.get(side, texture)}
    return {'from': [x1, y1, z1], 'to': [x2, y2, z2], 'faces': faces}


def shaped(name, textures, *boxes, render=None):
    value = {'parent': 'minecraft:block/block', 'textures': {k: f'bellwardens:block/{v}' for k, v in textures.items()}, 'elements': list(boxes)}
    if render:
        value['render_type'] = render
    model(name, value)


for name in ('salt_block', 'salt_bricks', 'salt_lamp', 'salt_seal'):
    model(name, {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'bellwardens:block/{name}'}} | ({'render_type': 'minecraft:translucent'} if name == 'salt_seal' else {}))
    state(name, {'variants': {'': {'model': f'bellwardens:block/{name}'}}})
    held(name)
for phase in ('still', 'knocking', 'listening', 'answered'):
    model(f'echo_stone_{phase}', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'bellwardens:block/echo_stone_{phase}'}})
state('echo_stone', {'variants': {f'phase={p}': {'model': f'bellwardens:block/echo_stone_{p}'} for p in ('still', 'knocking', 'listening', 'answered')}})
held('echo_stone', 'echo_stone_listening')
# Форма дзвона: глиняні кільця, вужчі догори, і вушко.
shaped('bell_mould', {'clay': 'bell_mould', 'particle': 'bell_mould'}, box(1, 0, 1, 15, 3, 15, 'clay'), box(2, 3, 2, 14, 6, 14, 'clay'), box(3, 6, 3, 13, 11, 13, 'clay'), box(5, 11, 5, 11, 14, 11, 'clay'), box(7, 14, 7, 9, 16, 9, 'clay'))
state('bell_mould', {'variants': {'': {'model': 'bellwardens:block/bell_mould'}}})
held('bell_mould')
shaped('request_board', {'front': 'request_board', 'frame': 'request_board_frame', 'particle': 'request_board'}, box(0, 0, 6.5, 16, 16, 9.5, 'frame', north='front', south='front'), box(0, 14.5, 6, 16, 16, 10, 'frame'), box(0, 0, 6, 16, 1.5, 10, 'frame'))
state('request_board', {'variants': {f'facing={f}': {'model': 'bellwardens:block/request_board', 'y': y} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}})
held('request_board')
for lit in (False, True):
    parts = [box(4, 0, 4, 12, 1, 12, 'saucer'), box(6, 1, 6, 10, 8 if lit else 6, 10, 'wax'), box(5, 1, 5, 7, 3, 7, 'wax'), box(11, 1, 7, 13, 3, 9, 'saucer')]
    if lit:
        parts.append(box(7, 8.5, 7, 9, 12, 9, 'flame'))
    shaped('window_candle_lit' if lit else 'window_candle', {'wax': 'window_candle', 'saucer': 'window_candle_saucer', 'flame': 'window_candle_flame', 'particle': 'window_candle'}, *parts)
state('window_candle', {'variants': {f'phase={p}': {'model': 'bellwardens:block/window_candle' + ('' if p == 'out' else '_lit')} for p in ('out', 'waiting', 'met')}})
held('window_candle', 'window_candle_lit')
shaped('word_bucket', {'wood': 'word_bucket', 'band': 'window_candle_saucer', 'particle': 'word_bucket'}, box(4, 0, 4, 12, 1, 12, 'wood'), box(3, 1, 3, 13, 9, 4, 'wood'), box(3, 1, 12, 13, 9, 13, 'wood'), box(3, 1, 4, 4, 9, 12, 'wood'), box(12, 1, 4, 13, 9, 12, 'wood'),
       box(2.7, 9, 7.5, 3.7, 14, 8.5, 'band'), box(12.3, 9, 7.5, 13.3, 14, 8.5, 'band'), box(2.7, 14, 7.5, 13.3, 15, 8.5, 'band'))
state('word_bucket', {'variants': {'': {'model': 'bellwardens:block/word_bucket'}}})
held('word_bucket')

# --- Предмети ---
INKS = {'.': None, 'k': (34, 28, 30), 'w': (150, 112, 72), 'W': (112, 80, 52), 'p': (214, 190, 148), 's': (214, 178, 98), 'S': (170, 134, 64), 'b': (204, 158, 82), 'B': (146, 106, 48), 'r': (184, 66, 50), 'R': (128, 42, 36),
        'l': (240, 234, 218), 'L': (196, 188, 170), 'g': (92, 158, 134), 'G': (56, 104, 88), 'i': (170, 176, 176), 'I': (110, 118, 118)}
ITEMS = {
    'quiet_yarn': '''................
.....llll.......
...llLLllll.....
..lLllllLLll....
..llllLLllLl....
.lLLllllllllL...
.llllLLLllLLl...
.lrrrrrrrrrrl...
.llLLllllLLll...
.lLllllLLlllL...
..lllLLllllL....
..lLllllLLll....
...llLLlllL..l..
.....lLLl..ll...
.........ll.....
................''',
    'small_boot': '''................
................
.....wwww.......
....wWwwWw......
....wwwwww......
....wrwwrw......
....wwrrww......
....wrwwrw......
....wwwwww......
....wwwwwww.....
...wwwwwwwwww...
...wwwwwwwwwww..
...wwwWwwwwwww..
...WWWWWWWWWWW..
...kkk.kkkkkkk..
................''',
    'named_spoon': '''................
...........www..
..........wpppw.
..........wppppw
..........wppppw
..........wpppw.
.........wwppw..
........wrwww...
.......www......
......wrw.......
.....www........
....wrw.........
...www..........
..www...........
..ww............
................''',
    'wooden_comb': '''................
................
.....pppppp.....
...pppprrpppp...
..pprpprrpprpp..
..pppprpprpppp..
..pprpprrpprpp..
..pppppppppppp..
..p.p.p.p.p.pp..
..p.p.p.p.p.p...
..p.p.p...p.p...
..p.p.p...p.p...
..p.p.p.p.p.p...
..w.w.w.w.w.w...
................
................''',
    'recipe_scrap': '''................
...lllllll......
..lllllllllll...
..lrrrlllllll...
..lllllkkkkll...
..lkkkkkllll....
..lllllllllll...
..lkkklkkkkll...
..llllllllLLl...
..lkkkkklLssL...
..lllllllLssL...
..lkkklllLLLl...
..lllllllllll...
...llllll.lll...
.....ll.........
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
for name in ('odarka', 'yukhym', 'mokryna', 'sava', 'hnat'):
    json.dump({'parent': 'minecraft:item/template_spawn_egg'}, open(path(f'models/item/{name}_spawn_egg.json'), 'w'), indent=2)


def codex_icon():
    """Восьма іконка кодексу: берестяна бирка на нитці. Решта рядка лишається, як була."""
    file = path('textures/gui/codex/icons.png')
    old = Image.open(file).convert('RGBA')
    new = Image.new('RGBA', (128, 16))
    new.paste(old.crop((0, 0, 112, 16)), (0, 0))
    art = '''.......##.......
......#..#......
.......##.......
....########....
...##......##...
...#...##...#...
...#........#...
...#.######.#...
...#........#...
...#.####...#...
...#........#...
...#.######.#...
...#........#...
...##......##...
....########....
................'''.split('\n')
    for y, row in enumerate(art):
        for x, letter in enumerate(row):
            if letter == '#':
                new.putpixel((112 + x, y), (255, 255, 255, 255))
    new.save(file)


codex_icon()


# --- Дані: рецепти, здобич із блоків, чим їх копають ---
def data(name, value):
    file = 'src/main/resources/data/' + name
    os.makedirs(os.path.dirname(file), exist_ok=True)
    json.dump(value, open(file, 'w'), indent=2)


def recipe(name, rows, key, count=1):
    data(f'bellwardens/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': rows, 'result': {'id': f'bellwardens:{name}', 'count': count},
                                            'key': {k: {'tag': v[1:]} if v[0] == '#' else {'item': v} for k, v in key.items()}})


recipe('request_board', ['PPP', 'WWW', 'S S'], {'P': 'minecraft:paper', 'W': '#minecraft:planks', 'S': 'minecraft:stick'})
recipe('quiet_yarn', ['WSW', 'SCS', 'WSW'], {'W': '#minecraft:wool', 'S': 'minecraft:string', 'C': 'bellwardens:raw_chime'}, 3)
recipe('salt_bricks', ['SS', 'SS'], {'S': 'bellwardens:salt_block'}, 4)
recipe('salt_lamp', [' S ', 'STS', ' S '], {'S': 'bellwardens:salt_block', 'T': 'minecraft:torch'}, 2)
for name in ('request_board', 'bell_mould', 'salt_block', 'salt_bricks', 'salt_lamp', 'window_candle', 'word_bucket'):
    data(f'bellwardens/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'bellwardens:{name}'}],
                                                                                         'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
data('minecraft/tags/block/mineable/pickaxe.json', {'values': ['bellwardens:' + name for name in ('chime_ore', 'deepslate_chime_ore', 'bell_bronze_block', 'casting_table', 'salt_block', 'salt_bricks', 'salt_lamp', 'bell_mould')]})
data('minecraft/tags/block/mineable/axe.json', {'values': ['bellwardens:request_board', 'bellwardens:word_bucket']})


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


def pad(freqs, seconds, edge=0.8):
    t = tone(seconds)
    wave = sum(np.sin(2 * np.pi * f * k * t * (1 + d)) / k ** 1.6 for f in freqs for k in (1, 2, 3) for d in (-0.002, 0.0023))
    return shape(wave, [0, edge, max(edge + 0.01, seconds - edge), seconds], [0, 1, 1, 0])


def mumble(seconds, base, syllables, wobble=0.18, breath=0.25):
    """Голос без слів: гудіння з двома формантами, що змінюються на кожному складі."""
    parts = []
    step = seconds / syllables
    for i in range(syllables):
        length = step * rng.uniform(0.9, 1.25)
        t = tone(length)
        freq = base * (1 + rng.uniform(-wobble, wobble)) * np.interp(t, [0, length], [1.04, 0.94])
        phase = 2 * np.pi * np.cumsum(freq) / RATE
        first, second = rng.uniform(350, 750), rng.uniform(900, 1900)
        wave = sum(np.sin(phase * k) * (math.exp(-((base * k - first) / 180) ** 2) + 0.5 * math.exp(-((base * k - second) / 260) ** 2) + 0.12 / k) for k in range(1, 16))
        wave = wave + breath * noise(length, second * 0.7, second * 1.5)
        parts.append((shape(wave, [0, 0.03, length * 0.6, length], [0, 1, 0.8, 0]), i * step, rng.uniform(0.7, 1)))
    return mixed(seconds + 0.2, *parts)


def knock(freq=180, seconds=0.35):
    """Стук кісточками по камені або дереву."""
    return thump(freq, seconds, 22) + 0.5 * tick(freq * 3.1, seconds)


def cloth(seconds):
    return shape(noise(seconds, 300, 3400), [0, seconds * 0.3, seconds], [0, 1, 0]) * (0.7 + 0.3 * np.sin(2 * np.pi * 23 * tone(seconds)))


def ambient():
    """Тиша, від якої дзвенить у вухах. Кінець плавно переходить у початок."""
    length, over = 12, 2
    t = tone(length + over)
    wave = wind(length + over, 60, 260, [0.5, 0.8, 0.6, 0.9, 0.5]) * 0.8 + 0.12 * np.sin(2 * np.pi * 3520 * t) * (0.5 + 0.5 * np.sin(2 * np.pi * t / 7)) + 0.35 * np.sin(2 * np.pi * 55 * t) * (0.6 + 0.4 * np.sin(2 * np.pi * t / 4))
    n, m = int(RATE * length), int(RATE * over)
    fade = np.linspace(0, 1, m)
    wave[:m] = wave[:m] * fade + wave[n:n + m] * (1 - fade)
    return wave[:n]


SOUNDS = {
    'zone/ambient': (ambient(), 0.4),
    'zone/unwrap': (mixed(0.7, (cloth(0.5), 0, 0.9), (soft(210, 0.6, 7), 0.08, 0.6)), 0.55),
    'zone/free': (mixed(4.0, (bell(293.66, 3.8, 1.0), 0.06, 1), (bell(440, 3.2, 1.4), 0.1, 0.4), (cloth(0.5), 0, 0.5), (wind(2.4, 300, 3000, [0, 1, 0.3, 0]), 0.1, 0.35)), 0.8),
    'zone/lift': (mixed(4.5, *[(bell(f, 3.6, 1.0), s, 0.5) for f, s in ((220, 0), (329.63, 0.3), (440, 0.6))], (wind(4.2, 200, 4200, [0, 0.4, 1, 0.5, 0]), 0, 0.7)), 0.75),
    'zone/lose': (mixed(2.0, (soft(70, 1.8, 2.4), 0, 1), (whisper(1.4, 5), 0.1, 0.5), (bell(207.65, 1.6, 2)[::-1], 0, 0.3)), 0.65),
    'zone/bundle': (mixed(0.9, (cloth(0.6), 0, 1), (creak(0.3, 60, 90), 0.1, 0.4), (thump(130, 0.3), 0.45, 0.5)), 0.55),
    'bell_night/fall': (mixed(6.0, (bell(146.83, 1.6, 1.2), 0, 1), (shape(bell(146.83, 1.4, 0.4), [0, 0.1, 1.4], [1, 0.5, 0]), 1.6, 0.35), (soft(62, 2.6, 1.6), 2.6, 1), (whisper(3.0, 9), 2.4, 0.5), (wind(5.6, 60, 700, [0, 0.2, 0.6, 1, 0]), 0, 0.6)), 0.8),
    'bell_night/dawn': (mixed(6.5, *[(bell(f, 4.5, 0.8), s, g) for f, s, g in ((146.83, 0, 1), (220, 0.7, 0.7), (293.66, 1.4, 0.8), (369.99, 2.1, 0.6), (440, 2.8, 0.7))], (pad([146.83, 220, 293.66], 5.5, 1.5), 0.6, 0.25)), 0.8),
    'quest/take': (mixed(0.8, (noise(0.12, 1500, 6000) * np.exp(-tone(0.12) * 26), 0, 0.6), (knock(240, 0.25), 0.1, 0.8), (pluck(329.63, 0.6), 0.14, 0.5)), 0.55),
    'quest/step': (mixed(1.4, (pluck(440, 1.0), 0, 0.7), (pluck(587.33, 1.2), 0.13, 0.7)), 0.55),
    'quest/done': (mixed(3.0, *[(pluck(f, 1.8), 0.13 * i, 0.6) for i, f in enumerate((293.66, 369.99, 440, 587.33))], (bell(587.33, 2.4, 2), 0.5, 0.45)), 0.65),
    'folk/wake': (mixed(1.1, (shape(noise(0.5, 700, 3200), [0, 0.4, 0.5], [0, 1, 0]), 0, 0.6), (mumble(0.5, 210, 2), 0.4, 0.8)), 0.55),
    'folk/trade': (mixed(0.6, *[(glassy(f, 0.4, 12), s, 0.5) for f, s in ((1650, 0), (2050, 0.07), (1820, 0.15))], (cloth(0.3), 0, 0.4)), 0.45),
    'folk/rest': (mixed(4.0, (pad([196, 246.94, 293.66], 3.8, 1.2), 0, 0.7), (crackle(2.6, 18, 500, 2200), 0.2, 0.25), (pluck(392, 1.6), 0.6, 0.35), (pluck(493.88, 1.6), 1.1, 0.35)), 0.5),
    'echo/knock': (mixed(1.3, (knock(150, 0.4), 0, 1), (knock(150, 0.4), 0.22, 0.25), (knock(150, 0.4), 0.44, 0.1), (glassy(900, 0.8, 6), 0, 0.2)), 0.75),
    'echo/open': (mixed(3.4, (crackle(2.4, 70, 1200, 5200), 0, 0.7), (bell(261.63, 3.0, 1.2), 0.4, 0.7), (wind(2.8, 400, 5000, [0, 1, 0.4, 0]), 0, 0.5), (thump(60, 0.8, 6), 0, 0.7)), 0.75),
    'house/knock': (mixed(2.0, *[(knock(120, 0.4), 0.34 * i, 1) for i in range(3)], (creak(0.8, 30, 55), 1.05, 0.5)), 0.75),
    'well/answer': (mixed(3.6, (thump(300, 0.3, 18), 0, 0.4), (whisper(2.4, 8), 0.5, 0.6), (whisper(2.4, 8), 0.72, 0.3), (bell(174.61, 3.0, 1.2), 0.3, 0.6), *[(glassy(f, 0.5, 9), s, 0.25) for f, s in ((1100, 0.9), (1400, 1.6), (980, 2.3))]), 0.65),
    'folk/voice/odarka': (mumble(0.9, 185, 4, 0.16), 0.5),
    'folk/voice/yukhym': (mumble(1.1, 118, 5, 0.12, 0.35), 0.5),
    'folk/voice/mokryna': (mumble(1.0, 235, 6, 0.24), 0.45),
    'folk/voice/sava': (mumble(0.9, 98, 4, 0.2), 0.55),
    'folk/voice/hnat': (mixed(1.0, *[(knock(210, 0.3), at, 0.9) for at in (0, 0.18, 0.5)]), 0.55),
}
for name, (wave, peak) in SOUNDS.items():
    write(wave, name + '.ogg', peak)
