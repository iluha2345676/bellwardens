"""Створює текстури, моделі, рецепти, здобич і звуки артефактів.
Старих файлів не чіпає. Потрібні numpy, Pillow та ffmpeg. Запуск з кореня: python3 tools/generate_artifacts.py"""
import json
import math
import os
import subprocess

import numpy as np
from PIL import Image

ROOT = 'src/main/resources/assets/bellwardens/'
DATA = 'src/main/resources/data/'
rng = np.random.default_rng(99)
MOD = 'bellwardens:'
SHARDS = ['dawn', 'bread', 'road', 'well', 'lamp', 'letter', 'fence', 'song', 'coat', 'game', 'tooth', 'name']


def path(name):
    os.makedirs(os.path.dirname(ROOT + name), exist_ok=True)
    return ROOT + name


def save(array, name):
    Image.fromarray(np.clip(array, 0, 255).astype(np.uint8), 'RGBA').save(path(name))


def dump(data, name, root=ROOT):
    os.makedirs(os.path.dirname(root + name), exist_ok=True)
    with open(root + name, 'w') as file:
        json.dump(data, file, indent=2)


def pal(*colors):
    return np.array(colors, float)


def speckle(width, height, palette):
    img = np.full((height, width, 4), 255.0)
    img[..., :3] = palette[rng.integers(0, len(palette), (height, width))]
    return img


# --- Матеріали: шістнадцять клаптиків 16x16 на одній текстурі для зброї й столу ---
WOOD = pal((150, 108, 66), (140, 98, 58), (160, 118, 74))
MATERIALS = {
    'wood': WOOD, 'dark_wood': pal((92, 62, 42), (82, 54, 36), (102, 70, 48)), 'bronze': pal((206, 146, 76), (190, 130, 64), (222, 166, 96)),
    'patina': pal((108, 174, 148), (92, 158, 134), (126, 190, 164)), 'iron': pal((132, 134, 136), (118, 120, 124), (150, 152, 154)),
    'rope': pal((186, 152, 102), (164, 130, 84), (204, 172, 122)), 'glow': pal((255, 214, 120), (255, 226, 150), (252, 196, 92)),
    'chalk': pal((244, 240, 228), (232, 228, 214), (252, 250, 242)), 'brass': pal((226, 184, 92), (208, 164, 76), (240, 204, 120)),
    'red': pal((176, 62, 48), (160, 52, 40), (192, 78, 58)), 'water': pal((92, 158, 190), (112, 178, 206), (78, 140, 176)),
    'bark': pal((232, 224, 204), (218, 208, 186), (240, 234, 218)), 'leather': pal((122, 80, 52), (110, 70, 44), (134, 90, 60)),
    'clay': pal((176, 104, 72), (164, 94, 64), (188, 116, 82)), 'coal': pal((52, 44, 42), (42, 36, 34), (62, 52, 48)),
    'cloth': pal((214, 200, 170), (204, 188, 156), (224, 212, 184))}
NAMES = list(MATERIALS)


def materials():
    img = np.zeros((64, 64, 4))
    for i, name in enumerate(NAMES):
        patch = speckle(16, 16, MATERIALS[name])
        if name in ('wood', 'dark_wood'):
            patch[:, ::4, :3] *= 0.86
        elif name == 'rope':
            for y in range(16):
                patch[y, [(y + k) % 16 for k in (0, 4, 8, 12)], :3] *= 0.72
        elif name == 'bark':
            for _ in range(7):
                y, x = rng.integers(0, 16), rng.integers(0, 12)
                patch[y, x:x + rng.integers(2, 5), :3] = (70, 58, 50)
        elif name in ('bronze', 'brass', 'iron', 'patina'):
            patch[0, :, :3] *= 1.14
            patch[-1, :, :3] *= 0.8
        img[i // 4 * 16:i // 4 * 16 + 16, i % 4 * 16:i % 4 * 16 + 16] = patch
    save(img, 'textures/item/gear_materials.png')
    save(img, 'textures/block/gear_materials.png')


def el(start, end, material, rotation=None, glow=False):
    """Коробка моделі: один піксель текстури на одиницю розміру."""
    index = NAMES.index(material)
    u0, v0 = index % 4 * 4, index // 4 * 4
    size = [end[i] - start[i] for i in range(3)]
    faces = {}
    for face, (w, h) in {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}.items():
        width, height = min(4, max(0.25, size[w] / 4)), min(4, max(0.25, size[h] / 4))
        faces[face] = {'uv': [u0, v0, round(u0 + width, 3), round(v0 + height, 3)], 'texture': '#gear'}
    result = {'from': start, 'to': end, 'faces': faces}
    if glow:
        result['shade'] = False
        result['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    if rotation:
        axis, angle, origin = rotation
        result['rotation'] = {'axis': axis, 'angle': angle, 'origin': origin}
    return result


def weapon(name, elements, gui=0.55, shift=(0, 0), hold=0.0, size=0.85):
    """Руків'я йде вздовж осі Y, долоня тримає його біля y = 8 + hold."""
    third = [0, 3 - hold * size, 1]
    first = [-1.5, 4.2 - hold * 0.42, -2.5]
    dump({'textures': {'gear': MOD + 'item/gear_materials', 'particle': MOD + 'item/gear_materials'}, 'elements': elements, 'gui_light': 'front', 'display': {
        'thirdperson_righthand': {'rotation': [0, -90, -28], 'translation': third, 'scale': [size] * 3},
        'thirdperson_lefthand': {'rotation': [0, 90, 28], 'translation': third, 'scale': [size] * 3},
        'firstperson_righthand': {'rotation': [0, -90, 14], 'translation': first, 'scale': [0.42] * 3},
        'firstperson_lefthand': {'rotation': [0, 90, -14], 'translation': first, 'scale': [0.42] * 3},
        'ground': {'translation': [0, 3, 0], 'scale': [0.5] * 3},
        'fixed': {'rotation': [0, 180, 45], 'scale': [gui * 1.1] * 3},
        'gui': {'rotation': [0, 0, -45], 'translation': [shift[0], shift[1], 0], 'scale': [gui] * 3}}}, f'models/item/{name}.json')


def bucket(x, y):
    """Відерце на мотузці, пригвинчене до кінця коромисла."""
    return [el([x + 2, y + 4.5, 7.6], [x + 2.6, y + 7, 8.2], 'rope'), el([x, y, 5.5], [x + 5, y + 4.5, 10.5], 'wood'),
            el([x - 0.2, y + 1, 5.3], [x + 5.2, y + 1.7, 10.7], 'bronze'), el([x + 0.6, y + 4.4, 6.1], [x + 4.4, y + 4.6, 9.9], 'water')]


def weapons():
    weapon('yoke', [el([7, -8, 7], [9, 4, 9], 'wood', ('z', 22.5, [8, 4, 8])), el([7, 4, 7], [9, 14, 9], 'wood'),
                    el([7, 14, 7], [9, 26, 9], 'wood', ('z', -22.5, [8, 14, 8])), el([6.7, 7, 6.7], [9.3, 11, 9.3], 'leather'),
                    *bucket(12.5, 17), *bucket(12, -11)], 0.5, (-1.5, 0.5))
    weapon('guide_lantern', [el([7.2, -12, 7.2], [8.8, 24, 8.8], 'dark_wood'), el([7, 4, 7], [9, 9, 9], 'leather'), el([7, -13, 7], [9, -11, 9], 'bronze'),
                             el([7, 23, 7], [9, 25.5, 9], 'bronze'), el([9, 23.5, 7.5], [15, 24.5, 8.5], 'bronze'), el([13.6, 21.5, 7.6], [14.4, 23.5, 8.4], 'iron'),
                             el([11.5, 20.5, 5.5], [16.5, 21.5, 10.5], 'bronze'), el([12.2, 15.5, 6.2], [15.8, 20.5, 9.8], 'glow', glow=True),
                             el([11.5, 14.5, 5.5], [16.5, 15.5, 10.5], 'bronze'),
                             *[el([x, 15.5, z], [x + 0.6, 20.5, z + 0.6], 'bronze') for x in (11.7, 15.7) for z in (5.7, 9.7)]], 0.5, (-1.5, -0.5), -2)
    weapon('weathervane', [el([7.4, -7, 7.4], [8.6, 17, 8.6], 'iron'), el([7, -1, 7], [9, 5, 9], 'leather'), el([6.7, 5, 6.7], [9.3, 6, 9.3], 'bronze'),
                           el([3, 12.4, 7.5], [13, 13.4, 8.5], 'bronze'), el([2, 11.6, 7.4], [3.2, 14.2, 8.6], 'brass'), el([12.8, 11.6, 7.4], [14, 14.2, 8.6], 'brass'),
                           # Півень: хвіст, тулуб, шия, голова, гребінь, дзьоб.
                           el([4, 17, 7.6], [12, 21, 8.4], 'patina'), el([1.5, 19, 7.6], [4.5, 25, 8.4], 'patina', ('z', 22.5, [4, 20, 8])),
                           el([3.4, 20, 7.65], [5.4, 26, 8.35], 'bronze', ('z', 22.5, [5, 20, 8])), el([10, 20, 7.6], [12.6, 25, 8.4], 'patina'),
                           el([10, 24, 7.5], [13.4, 27, 8.5], 'patina'), el([10.4, 27, 7.7], [12.6, 28.4, 8.3], 'red'),
                           el([13.4, 25, 7.7], [15.2, 26, 8.3], 'brass'), el([6, 15.6, 7.7], [10, 17, 8.3], 'bronze')], 0.56, (-1.5, -1), -3)
    weapon('ferry_oar', [el([7.2, -13, 7.2], [8.8, 17, 8.8], 'wood'), el([6.4, -14, 7], [9.6, -12, 9], 'dark_wood'), el([7, 2, 7], [9, 7, 9], 'rope'),
                         el([5.5, 16, 7.4], [10.5, 30, 8.6], 'wood'), el([5, 18, 7.5], [11, 29, 8.5], 'wood'), el([4.9, 20, 7.3], [11.1, 21.5, 8.7], 'red'),
                         el([4.9, 23, 7.3], [11.1, 24, 8.7], 'bark'), el([4.8, 29, 7.3], [11.2, 30.5, 8.7], 'bronze')], 0.46, (0, 0), -2)
    weapon('chalk_rod', [el([7.2, -4, 7.2], [8.8, 21, 8.8], 'bark'), *[el([7, y, 7], [9, y + 0.6, 9], 'coal') for y in (10, 13, 16)], el([7, 0, 7], [9, 5, 9], 'leather'),
                         el([6.6, 20, 6.6], [9.4, 22.5, 9.4], 'brass'), el([7, 22.5, 7], [9, 26, 9], 'chalk'), el([7.4, 26, 7.4], [8.6, 27.5, 8.6], 'chalk'),
                         el([6.6, -5, 6.6], [9.4, -4, 9.4], 'brass'), el([9, 6, 7.6], [11, 6.6, 8.2], 'rope'), el([10.4, 0, 7.6], [11, 6, 8.2], 'rope'),
                         el([9.8, -1.5, 7], [11.6, 0.4, 8.8], 'brass')], 0.62, (0, 0), -4)


def casting_table():
    legs = [el([x, 0, z], [x + 3, 7, z + 3], 'dark_wood') for x in (0.5, 12.5) for z in (0.5, 12.5)]
    top = [el([0, 7, 0], [16, 10, 16], 'wood'), el([0, 10, 0], [16, 13, 1.5], 'dark_wood'), el([0, 10, 14.5], [16, 13, 16], 'dark_wood'),
           el([0, 10, 1.5], [1.5, 13, 14.5], 'dark_wood'), el([14.5, 10, 1.5], [16, 13, 14.5], 'dark_wood'),
           # Глиняна форма з порожниною у вигляді дзвона.
           el([1.5, 10, 1.5], [14.5, 11.6, 14.5], 'clay'), el([2, 11.6, 3], [3.6, 12.4, 13], 'clay'), el([8.4, 11.6, 3], [10, 12.4, 13], 'clay'),
           el([3.6, 11.6, 3], [8.4, 12.4, 4.4], 'clay'), el([3.6, 11.65, 11], [8.4, 11.9, 13], 'glow', glow=True), el([4.4, 11.65, 6], [7.6, 11.9, 11], 'glow', glow=True),
           el([5.2, 11.65, 4.4], [6.8, 11.9, 6], 'glow', glow=True), el([3.6, 11.6, 6], [4.4, 12.4, 11], 'clay'), el([7.6, 11.6, 6], [8.4, 12.4, 11], 'clay'),
           # Тигель і злиток.
           el([10.6, 11.6, 3], [14, 14.2, 6.4], 'coal'), el([11.1, 14.05, 3.5], [13.5, 14.25, 5.9], 'glow', glow=True), el([10.8, 11.6, 9], [13.6, 12.9, 13.4], 'bronze')]
    dump({'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'gear': MOD + 'block/gear_materials', 'particle': MOD + 'block/gear_materials'},
          'elements': legs + top}, 'models/block/casting_table.json')
    turns = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    dump({'variants': {f'facing={side}': {'model': MOD + 'block/casting_table', **({'y': turn} if turn else {})} for side, turn in turns.items()}}, 'blockstates/casting_table.json')
    dump({'parent': MOD + 'block/casting_table'}, 'models/item/casting_table.json')


# --- Блоки ---
def blocks():
    stone, deep = pal((126, 126, 126), (118, 118, 118), (136, 136, 136), (108, 108, 108)), pal((78, 78, 84), (70, 70, 76), (88, 88, 94), (60, 60, 66))
    # Прожилки руди вигнуті дугами, як кола звуку.
    for name, base in (('chime_ore', stone), ('deepslate_chime_ore', deep)):
        img = speckle(16, 16, base)
        yy, xx = np.mgrid[0:16, 0:16]
        for cx, cy, radius in ((3, 12, 4.6), (3, 12, 8.0), (13, 2, 4.0)):
            ring = np.abs(np.hypot(xx - cx, yy - cy) - radius) < 0.62
            gaps = (np.arctan2(yy - cy, xx - cx) * 5).astype(int) % 5 != 0
            spots = ring & gaps
            img[spots, :3] = MATERIALS['bronze'][rng.integers(0, 3, spots.sum())]
            shade = np.roll(spots, 1, 0) & ~spots
            img[shade, :3] *= 0.72
        for x, y in ((3, 12), (4, 12), (3, 13), (13, 2), (12, 2)):
            img[y, x, :3] = (126, 190, 164)
        save(img, f'textures/block/{name}.png')
    img = speckle(16, 16, MATERIALS['bronze'])
    img[0], img[:, 0] = img[0] * 1.12, img[:, 0] * 1.12
    img[15, :, :3] *= 0.7
    img[:, 15, :3] *= 0.7
    for x in (3, 7, 11):
        img[5:11, x + 0, :3] = (126, 84, 40)
        img[4 + x % 3 * 2, x + 1, :3] = (126, 84, 40)
    img[..., 3] = 255
    save(img, 'textures/block/bell_bronze_block.png')
    for name in ('chime_ore', 'deepslate_chime_ore', 'bell_bronze_block'):
        dump({'parent': 'minecraft:block/cube_all', 'textures': {'all': MOD + 'block/' + name}}, f'models/block/{name}.json')
        dump({'variants': {'': {'model': MOD + 'block/' + name}}}, f'blockstates/{name}.json')
        dump({'parent': MOD + 'block/' + name}, f'models/item/{name}.json')


# --- Іконки 16x16 ---
INK = {'k': (52, 40, 34), 'b': (206, 146, 76), 'B': (156, 102, 48), 'h': (240, 196, 124), 'p': (108, 174, 148), 'P': (70, 122, 104), 'w': (240, 232, 212),
       'W': (206, 192, 164), 'g': (150, 134, 108), 'r': (184, 70, 52), 'R': (128, 44, 34), 'l': (134, 90, 60), 'L': (92, 60, 40), 'y': (244, 206, 118), 's': (96, 100, 106)}
ICONS = {
    'raw_chime': ['................', '................', '.....BBB........', '....BbbhB.......', '...BbhbbbB..B...', '...BbbpbbBBBhB..', '..BbhbppbbbbbB..', '..BbbbpPbhbbbB..',
                  '..BBbbbbbbbpbB..', '.BbbBbbbbbppBB..', '.BbhbBBbbbbPbB..', '.BbbbbbBbhbbbB..', '..BBbbbbbbbBB...', '....BBBBBBB.....', '................', '................'],
    'bell_bronze_ingot': ['................', '................', '................', '.........BBB....', '......BBBhhbB...', '...BBBhhhhbbbB..', '..BhhhhhbbbbbB..', '..BbbbkbbbbbBB..',
                          '..BbkbkbbbbBbB..', '..BbkbbbbBBbbB..', '..BbbbbBBbbBB...', '..BBBBBbbBB.....', '....BBBBB.......', '................', '................', '................'],
    'hood': ['................', '................', '.....aaaaa......', '....aAAAAAa.....', '...aAAAAAAAa....', '...aAAdddAAa....', '..aAAdkkkdAAa...', '..aAAkkkkkAAa...',
             '..aAAkkkkkAAa...', '..aAAkkkkkAAa...', '..aAAdkkkdAAa...', '...aAttttAAa....', '...aaAAAAAaa....', '....aaaaaaa.....', '................', '................'],
    'coat': ['................', '..aaa......aaa..', '.aAAAaaaaaaAAAa.', '.aAAAAtAAtAAAAa.', '.aAAAAAttAAAAAa.', '.aAdAAAttAAAdAa.', '.aaaAAAttAAAaaa.', '...aAAAttAAAa...',
             '...aAdAttAdAa...', '...aAAAttAAAa...', '...atttttttta...', '...aAAAttAAAa...', '...aAAAttAAAa...', '...aAAAttAAAa...', '...aaaaaaaaaa...', '................'],
    'trousers': ['................', '................', '...aaaaaaaaaa...', '...atttttttta...', '...aAAAAAAAAa...', '...aAAAAAAAAa...', '...aAAAaaAAAa...', '...aAAa..aAAa...',
                 '...aAAa..aAAa...', '...aAda..adAa...', '...aAAa..aAAa...', '...aAAa..aAAa...', '...atta..atta...', '...aaaa..aaaa...', '................', '................'],
    'boots': ['................', '................', '................', '................', '..aaaa....aaaa..', '..aAAa....aAAa..', '..atta....atta..', '..aAAa....aAAa..',
              '..aAda....adAa..', '..aAAaa..aaAAa..', '.aaAAAa..aAAAaa.', '.aAAAAa..aAAAAa.', '.addddda.addddda', '.aaaaaa..aaaaaa.', '................', '................'],
    'helm': ['................', '................', '.....aaaaaa.....', '....aAAhhAAa....', '...aAAhAAAAAa...', '...aAhAAAAAAa...', '...attttttttta..', '...aAAAAAAAAa...',
             '...akkkAAkkka...', '...akkkAAkkka...', '...aAAAAAAAAa...', '...aAdAAAAdAa...', '...aAAaaaaAAa...', '...aaa....aaa...', '................', '................'],
    'apron': ['................', '..aaaa....aaaa..', '.aAhAAa..aAAhAa.', '.aAAAAaaaaAAAAa.', '.aAAlllllllAAAa.', '.aaalLlllLlaaaa.', '...alllllllla...', '...alttttttla...',
              '...alllllllla...', '...allLLLLlla...', '...allLllLlla...', '...allLLLLlla...', '...alllllllla...', '...alllllllla...', '...aaaaaaaaaa...', '................'],
    'memory_knot': ['................', '....rr...rr.....', '...r..r.r..r....', '...r...r...r....', '....r.rrr.r.....', '.....rrRrr......', '....rrRRRrr.....', '...rr.rRr.rr....',
                    '..rr..r.r..rr...', '..r...r.r...r...', '..r...r..r..r...', '..rr..r..r.rr...', '...r..R..R.r....', '......RR.RR.....', '................', '................'],
    'clapper_pendant': ['................', '...gg.....gg....', '..g..g...g..g...', '..g...g.g...g...', '..g....g....g...', '...g...B...g....', '....g..b..g.....', '.....g.b.g......',
                        '......BbB.......', '.......b........', '.......b........', '......BhB.......', '.....BhbbB......', '.....BbbbB......', '......BBB.......', '................'],
    'stray_button': ['................', '................', '.....PPPPPP.....', '...PPppppppPP...', '...PphpppppppP..', '..PphpPPPPpppP..', '..PppPppppPppP..', '..PpPpkppkpPpP..',
                     '..PpPprrrrpPpP..', '..PpPpkppkpPpP..', '..PppPpprpPppP..', '..PpppPPrPpppP..', '...PpppprrppP...', '...PPppppprPP...', '.....PPPPPPrr...', '............r...'],
    'shard_belt': ['................', '................', '..LLLL....LLLL..', '.LllllLLLLllllL.', '.LlhllllllllhlL.', '.Ll.LLllllLL.lL.', '.LlL..LbbL..LlL.', '.Lll..BhhB..llL.',
                   '..LlLLBhhBLLlL..', '..LllkBbbBkllL..', '...LlkkBBkklL...', '...LlllLLlllL...', '....LLppllLL....', '......PpLL......', '................', '................']}
SETS = {'ringer': {'hood': 'hood', 'coat': 'coat', 'trousers': 'trousers', 'boots': 'boots'},
        'founder': {'helm': 'helm', 'apron': 'apron', 'trousers': 'trousers', 'boots': 'boots'}}
# a край, A тло, d тінь, t оздоба
CLOTH = {'ringer': {'a': (112, 92, 72), 'A': (222, 208, 178), 'd': (186, 168, 136), 't': (226, 160, 72)},
         'founder': {'a': (62, 74, 66), 'A': (106, 160, 138), 'd': (78, 124, 106), 't': (206, 146, 76)}}


def icon(rows, extra=None):
    assert len(rows) == 16, len(rows)
    colors = {**INK, **(extra or {})}
    img = np.zeros((16, 16, 4))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, row, len(row))
        for x, cell in enumerate(row):
            if cell != '.':
                img[y, x] = (*colors[cell], 255)
    return img


def item(name, img):
    save(img, f'textures/item/{name}.png')
    dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': MOD + 'item/' + name}}, f'models/item/{name}.json')


def items():
    for name in ('raw_chime', 'bell_bronze_ingot', 'memory_knot', 'clapper_pendant', 'stray_button', 'shard_belt'):
        item(name, icon(ICONS[name]))
    for kind, pieces in SETS.items():
        for piece, shape in pieces.items():
            colors = dict(CLOTH[kind])
            if kind == 'founder' and shape == 'trousers':
                colors.update({'A': (122, 80, 52), 'd': (92, 60, 40)})
            item(f'{kind}_{piece}', icon(ICONS[shape], colors))


# --- Броня на тілі: 64x32 ---
def armor():
    linen, wool = pal((222, 208, 178), (214, 198, 166), (230, 218, 190)), pal((150, 132, 104), (140, 122, 94), (160, 142, 114))
    plate, hide = MATERIALS['patina'], MATERIALS['leather']

    def part(img, x, y, width, height, palette):
        img[y:y + height, x:x + width] = speckle(width, height, palette)

    # Дзвонарський стрій: полотняна свита з насічками на подолі, вовняний каптур.
    one = np.zeros((32, 64, 4))
    part(one, 0, 0, 32, 16, wool)
    one[8:16, 8:16] = 0
    one[8:10, 8:16] = speckle(8, 2, wool)
    one[10:16, 8] = (*wool[1], 255)
    one[10:16, 15] = (*wool[1], 255)
    one[14:16, 8:16, :3], one[14:16, 8:16, 3] = (226, 160, 72), 255
    one[0:8, 0:8] = one[0:8, 24:32] = 0
    part(one, 16, 16, 24, 16, linen)
    one[20:32, 23:25, :3] = (226, 160, 72)
    for x in range(16, 40, 3):
        one[28:30, x, :3] = (150, 74, 52)
        one[27 + x % 2, x + 1, :3] = (150, 74, 52)
    one[30:32, 16:40, :3] = (150, 74, 52)
    part(one, 40, 16, 16, 16, linen)
    one[20:22, 40:56, :3] = wool[0]
    one[29:32, 40:56, :3] = (226, 160, 72)
    part(one, 0, 16, 16, 16, wool)
    one[16:26, 0:16] = 0
    one[26, 0:16, :3] = (150, 74, 52)
    save(one, 'textures/models/armor/ringer_layer_1.png')
    two = np.zeros((32, 64, 4))
    part(two, 0, 16, 16, 16, wool)
    two[28:30, 0:16, :3] = (222, 208, 178)
    part(two, 16, 16, 24, 16, wool)
    two[16:27, 16:40] = 0
    two[27:29, 16:40, :3] = (150, 74, 52)
    save(two, 'textures/models/armor/ringer_layer_2.png')

    # Ливарницький стрій: мідні пластини поверх шкіряного фартуха, глуха маска зі щілинами.
    one = np.zeros((32, 64, 4))
    part(one, 0, 0, 32, 16, plate)
    one[0:8, 0:8] = one[0:8, 24:32] = 0
    one[7:9, 0:32, :3] = np.where(one[7:9, 0:32, 3:] > 0, (206, 146, 76), 0)
    one[11:13, 9:11] = one[11:13, 13:15] = (36, 26, 24, 255)
    one[14, 10:14, :3] = (62, 74, 66)
    part(one, 16, 16, 24, 16, hide)
    part(one, 20, 20, 8, 4, plate)
    one[23, 20:28, :3] = (206, 146, 76)
    part(one, 32, 20, 8, 5, plate)
    one[27:31, 21:27, :3] *= 0.75
    part(one, 40, 16, 16, 16, plate)
    one[24:32, 40:56] = speckle(16, 8, hide)
    one[23, 40:56, :3] = (206, 146, 76)
    part(one, 0, 16, 16, 16, plate)
    one[16:25, 0:16] = 0
    one[25, 0:16, :3] = (206, 146, 76)
    save(one, 'textures/models/armor/founder_layer_1.png')
    two = np.zeros((32, 64, 4))
    part(two, 0, 16, 16, 16, hide)
    part(two, 4, 22, 4, 4, plate)
    part(two, 16, 16, 24, 16, hide)
    two[16:27, 16:40] = 0
    two[27:29, 16:40, :3] = (206, 146, 76)
    save(two, 'textures/models/armor/founder_layer_2.png')


# --- Перший Дзвін: дванадцять клинів, що розходяться від місця удару ---
def shards():
    size, center = 128, (64.0, 72.0)
    yy, xx = np.mgrid[0:size, 0:size] + 0.5
    profile = np.interp(np.arange(size), [0, 5, 13, 14, 20, 34, 70, 96, 108, 112, 122, 123, 128], [0, 9, 9, 16, 27, 34, 40, 47, 56, 61, 61, 0, 0])
    half = profile[:, None]
    dx = xx - center[0]
    body = np.abs(dx) < half
    body &= ~((np.hypot(dx, yy - 8) < 4) & (yy < 13))
    bell = np.zeros((size, size, 4))
    light = 0.62 + 0.5 * np.cos(np.clip(dx / np.maximum(half, 1), -1, 1) * 1.4 - 0.5)
    grain = rng.random((size // 2, size // 2)).repeat(2, 0).repeat(2, 1)
    base = np.where((grain > 0.72)[..., None], np.array([92, 146, 124.0]), np.array([176, 122, 64.0]))
    base = np.where((np.sin(xx * 0.23) + np.sin(yy * 0.17 + 1) + grain * 1.6 > 1.5)[..., None], np.array([104, 166, 142.0]), base)
    for low, high in ((38, 41), (58, 60), (92, 95), (109, 112)):
        band = (yy > low) & (yy < high)
        base[band] = (232, 188, 108)
    # Насічки між поясками.
    for i, x in enumerate(range(20, 112, 9)):
        top = 44 + i * 5 % 4
        base[top:top + 11, x:x + 2] = (74, 50, 30)
        base[top + 2 + i % 3 * 3:top + 4 + i % 3 * 3, x + 2:x + 6] = (74, 50, 30)
    bell[..., :3] = base * light[..., None]
    bell[..., 3] = 255 * body
    radius = np.hypot(dx, yy - center[1])
    turn = np.arctan2(dx, center[1] - yy) / (2 * np.pi) * 12
    # Кожна тріщина ламана: її кут змінюється що кілька пікселів від середини.
    noise = np.cumsum(rng.uniform(-0.13, 0.13, (12, 24)), axis=1)
    noise -= noise.mean(axis=1, keepdims=True)
    owner = np.zeros((size, size), int)
    step = np.minimum(23, (radius / 4.5).astype(int))
    nearest = np.floor(turn + 0.5)
    for index in range(12):
        edge = np.mod(turn - index + 6, 12) - 6
        low, high = noise[(index - 1) % 12][step], noise[index][step]
        owner[(edge > -0.5 + low) & (edge <= 0.5 + high)] = index
    # Крихітна пробоїна там, куди вдарило.
    hole = radius < 5 + 2 * np.sin(turn * 3)
    bell[hole, 3] = 0
    atlas = np.zeros((size * 3, size * 4, 4))
    for index, name in enumerate(SHARDS):
        piece = bell.copy()
        mask = (owner == index) & (bell[..., 3] > 0)
        inner = mask & np.roll(mask, 1, 0) & np.roll(mask, -1, 0) & np.roll(mask, 1, 1) & np.roll(mask, -1, 1)
        piece[~mask] = 0
        piece[mask & ~inner, :3] *= 0.45
        row, column = index // 4 * size, index % 4 * size
        atlas[row:row + size, column:column + size] = piece
        ys, xs = np.where(mask)
        crop = Image.fromarray(piece[ys.min():ys.max() + 1, xs.min():xs.max() + 1].clip(0, 255).astype(np.uint8), 'RGBA')
        scale = 15 / max(crop.size)
        small = np.array(crop.resize((max(4, round(crop.width * scale)), max(4, round(crop.height * scale))), Image.BOX), float)
        solid = small[..., 3] > 110
        img = np.zeros((16, 16, 4))
        oy, ox = (16 - small.shape[0]) // 2, (16 - small.shape[1]) // 2
        spot = img[oy:oy + small.shape[0], ox:ox + small.shape[1]]
        spot[solid, :3], spot[solid, 3] = small[solid, :3] * 1.12, 255
        filled = img[..., 3] > 0
        rim = filled & ~(np.roll(filled, 1, 0) & np.roll(filled, -1, 0) & np.roll(filled, 1, 1) & np.roll(filled, -1, 1))
        img[rim, :3] *= 0.6
        item('shard_' + name, img)
    save(atlas, 'textures/gui/codex/bell_shards.png')


# --- Дані гри ---
def tag(name, values):
    dump({'values': values}, name, DATA)


def data():
    own = 'bellwardens/'
    silk = [{'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]
    for ore in ('chime_ore', 'deepslate_chime_ore'):
        dump({'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': MOD + ore, 'conditions': silk},
            {'type': 'minecraft:item', 'name': MOD + 'raw_chime', 'functions': [
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                {'function': 'minecraft:explosion_decay'}]}]}]}]}, own + f'loot_table/blocks/{ore}.json', DATA)
    for block in ('bell_bronze_block', 'casting_table'):
        dump({'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': MOD + block}],
                                                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}, own + f'loot_table/blocks/{block}.json', DATA)
    ores = [MOD + 'chime_ore', MOD + 'deepslate_chime_ore']
    tag(own + 'tags/block/chime_ores.json', ores)
    tag(own + 'tags/block/hot.json', ['#minecraft:fire', '#minecraft:campfires', 'minecraft:lava', 'minecraft:magma_block', 'minecraft:furnace', 'minecraft:blast_furnace',
                                     'minecraft:smoker', 'minecraft:lava_cauldron', MOD + 'casting_table'])
    tag('minecraft/tags/block/mineable/pickaxe.json', ores + [MOD + 'bell_bronze_block'])
    tag('minecraft/tags/block/mineable/axe.json', [MOD + 'casting_table'])
    tag('minecraft/tags/block/needs_iron_tool.json', ores + [MOD + 'bell_bronze_block'])
    for kind in ('block', 'item'):
        tag(f'c/tags/{kind}/ores/chime.json', ores)
        tag(f'c/tags/{kind}/ores.json', ['#c:ores/chime'])
    tag('c/tags/item/ingots/bell_bronze.json', [MOD + 'bell_bronze_ingot'])
    tag('c/tags/item/ingots.json', ['#c:ingots/bell_bronze'])
    tag('minecraft/tags/item/swords.json', [MOD + x for x in ('yoke', 'guide_lantern', 'weathervane', 'ferry_oar', 'chalk_rod')])
    for slot, pieces in {'head': ('ringer_hood', 'founder_helm'), 'chest': ('ringer_coat', 'founder_apron'), 'leg': ('ringer_trousers', 'founder_trousers'),
                         'foot': ('ringer_boots', 'founder_boots')}.items():
        tag(f'minecraft/tags/item/{slot}_armor.json', [MOD + x for x in pieces])
    for slot, trinket in {'bracelet': 'memory_knot', 'necklace': 'clapper_pendant', 'charm': 'stray_button', 'belt': 'shard_belt'}.items():
        tag(f'curios/tags/item/{slot}.json', [MOD + trinket])
    dump({'entities': ['minecraft:player'], 'slots': ['bracelet', 'necklace', 'charm', 'belt']}, own + 'curios/entities/warden.json', DATA)

    # Рецепти.
    for kind, time in (('smelting', 200), ('blasting', 100)):
        dump({'type': f'minecraft:{kind}', 'category': 'misc', 'ingredient': [{'item': MOD + x} for x in ('raw_chime', *(o[len(MOD):] for o in ores))],
              'result': {'id': MOD + 'bell_bronze_ingot'}, 'experience': 0.8, 'cookingtime': time}, own + f'recipe/bell_bronze_{kind}.json', DATA)
    dump({'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['###', '###', '###'], 'key': {'#': {'item': MOD + 'bell_bronze_ingot'}},
          'result': {'id': MOD + 'bell_bronze_block'}}, own + 'recipe/bell_bronze_block.json', DATA)
    dump({'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': MOD + 'bell_bronze_block'}], 'result': {'id': MOD + 'bell_bronze_ingot', 'count': 9}},
         own + 'recipe/bell_bronze_ingot.json', DATA)
    dump({'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['BCB', 'PPP', 'L L'], 'result': {'id': MOD + 'casting_table'}, 'key': {
        'B': {'item': MOD + 'bell_bronze_ingot'}, 'C': {'item': 'minecraft:clay'}, 'P': {'tag': 'minecraft:planks'}, 'L': {'tag': 'minecraft:logs'}}}, own + 'recipe/casting_table.json', DATA)
    casts = {
        'yoke': (44, [('b', 4), ('minecraft:bucket', 2), ('#minecraft:logs', 2)]), 'guide_lantern': (48, [('b', 4), ('minecraft:lantern', 1), ('minecraft:stick', 3)]),
        'weathervane': (38, [('b', 6), ('minecraft:feather', 4), ('minecraft:lightning_rod', 1)]), 'ferry_oar': (50, [('b', 3), ('#minecraft:boats', 1), ('minecraft:lead', 1)]),
        'chalk_rod': (36, [('b', 3), ('minecraft:calcite', 4), ('minecraft:string', 3)]),
        'ringer_hood': (44, [('b', 1), ('#minecraft:wool', 4)]), 'ringer_coat': (44, [('b', 3), ('#minecraft:wool', 6), ('minecraft:string', 4)]),
        'ringer_trousers': (44, [('b', 2), ('#minecraft:wool', 5)]), 'ringer_boots': (44, [('b', 1), ('minecraft:leather', 3)]),
        'founder_helm': (40, [('b', 5), ('minecraft:leather', 1)]), 'founder_apron': (40, [('b', 8), ('minecraft:leather', 4)]),
        'founder_trousers': (40, [('b', 7), ('minecraft:leather', 3)]), 'founder_boots': (40, [('b', 4), ('minecraft:leather', 2)]),
        'memory_knot': (44, [('b', 1), ('minecraft:string', 6), ('minecraft:red_dye', 1)]), 'clapper_pendant': (44, [('b', 4), ('minecraft:amethyst_shard', 2), ('minecraft:string', 2)]),
        'stray_button': (44, [('b', 3), ('#minecraft:wooden_buttons', 1), ('minecraft:golden_apple', 1)]), 'shard_belt': (44, [('b', 6), ('minecraft:leather', 5), ('minecraft:iron_ingot', 2)])}
    for name, (fill, needs) in casts.items():
        listed = [{**({'tag': x[1:]} if x[0] == '#' else {'item': MOD + 'bell_bronze_ingot' if x == 'b' else x}), 'count': n} for x, n in needs]
        dump({'type': MOD + 'casting', 'ingredients': listed, 'result': {'id': MOD + name}, 'fill': fill}, own + f'recipe/casting/{name}.json', DATA)

    # Руда у світі.
    def feature(size):
        return {'type': 'minecraft:ore', 'config': {'size': size, 'discard_chance_on_air_exposure': 0.2, 'targets': [
            {'target': {'predicate_type': 'minecraft:tag_match', 'tag': f'minecraft:{kind}_ore_replaceables'}, 'state': {'Name': MOD + ore}}
            for kind, ore in (('stone', 'chime_ore'), ('deepslate', 'deepslate_chime_ore'))]}}

    dump(feature(6), own + 'worldgen/configured_feature/chime_ore.json', DATA)
    dump({'feature': MOD + 'chime_ore', 'placement': [{'type': 'minecraft:count', 'count': 6}, {'type': 'minecraft:in_square'}, {'type': 'minecraft:height_range', 'height': {
        'type': 'minecraft:trapezoid', 'min_inclusive': {'absolute': -48}, 'max_inclusive': {'absolute': 56}}}, {'type': 'minecraft:biome'}]}, own + 'worldgen/placed_feature/chime_ore.json', DATA)
    dump({'type': 'neoforge:add_features', 'biomes': '#minecraft:is_overworld', 'features': MOD + 'chime_ore', 'step': 'underground_ores'}, own + 'neoforge/biome_modifier/chime_ore.json', DATA)

    # Уламки в скринях: у кожного своє місце.
    places = {'dawn': ('desert_pyramid', 0.35), 'bread': ('village/village_plains_house', 0.12), 'road': ('abandoned_mineshaft', 0.2), 'well': ('underwater_ruin_big', 0.35),
              'lamp': ('ancient_city', 0.2), 'letter': ('shipwreck_map', 0.5), 'fence': ('pillager_outpost', 0.6), 'song': ('jungle_temple', 0.6), 'coat': ('igloo_chest', 0.8),
              'game': ('simple_dungeon', 0.25), 'tooth': ('nether_bridge', 0.25), 'name': ('stronghold_library', 0.6)}
    for shard, (chest, chance) in places.items():
        dump({'type': 'minecraft:chest', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': MOD + 'shard_' + shard}],
                                                   'conditions': [{'condition': 'minecraft:random_chance', 'chance': chance}]}]}, own + f'loot_table/shards/{shard}.json', DATA)
        dump({'type': 'neoforge:add_table', 'table': MOD + 'shards/' + shard, 'conditions': [{'condition': 'neoforge:loot_table_id', 'loot_table_id': 'minecraft:chests/' + chest}]},
             own + f'loot_modifiers/shard_{shard}.json', DATA)
    dump({'replace': False, 'entries': [MOD + 'shard_' + shard for shard in SHARDS]}, 'neoforge/loot_modifiers/global_loot_modifiers.json', DATA)


materials()
weapons()
casting_table()
blocks()
items()
armor()
shards()
data()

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


write(mixed(2.4, *[(bell(f, 1.8, 2.4), s, v) for f, s, v in ((523.25, 0, 0.4), (587.33, 0.22, 0.35), (698.46, 0.5, 0.3), (523.25, 0.9, 0.18))], (wind(2.2, 200, 900, [0, 0.4, 0]), 0, 0.2)), 'ore/answer.ogg', 0.45)
write(mixed(2.4, (noise(2.2, 200, 1400) * np.interp(tone(2.2), [0, 0.2, 2, 2.2], [0, 1, 0.7, 0]), 0, 0.6), (wind(2.2, 60, 260, [0, 1, 0.8, 0]), 0, 0.7), (crackle(2.0, 18), 0.1, 0.3)), 'casting/pour.ogg', 0.45)
write(mixed(2.4, (noise(0.5, 3000, 9000) * np.exp(-tone(0.5) * 9), 0, 0.5), (bell(440, 2.2, 1.6), 0.18, 0.8), (bell(659.25, 1.8, 2), 0.18, 0.4)), 'casting/ring.ogg', 0.6)
write(mixed(1.0, (noise(0.5, 2000, 7000) * np.exp(-tone(0.5) * 9), 0, 0.5), (thump(150, 0.5, 12), 0.18, 1), (clang(0.5, 210), 0.18, 0.3)), 'casting/dull.ogg', 0.6)
write(mixed(1.4, (noise(1.1, 400, 3600) * np.exp(-tone(1.1) * 4), 0.05, 0.9), (thump(90, 0.5, 9), 0, 0.7), (noise(0.7, 1500, 6000) * np.exp(-tone(0.7) * 6), 0.3, 0.4)), 'gear/yoke.ogg', 0.6)
write(mixed(1.6, (thump(110, 0.4, 12), 0, 0.9), (clang(0.5, 720), 0.08, 0.25), (wind(1.4, 200, 900, [0, 0.8, 0.2, 0]), 0.15, 0.5), (bell(784, 1.2, 3), 0.2, 0.25)), 'gear/lantern.ogg', 0.55)
write(mixed(1.8, (wind(1.7, 250, 2200, [0, 1, 0.6, 0]), 0, 1), (clang(0.4, 940), 0.02, 0.22), (clang(0.4, 880), 0.22, 0.18)), 'gear/vane.ogg', 0.6)
write(mixed(1.0, (thump(75, 0.5, 9), 0, 1), (noise(0.8, 300, 2800) * np.exp(-tone(0.8) * 5), 0.04, 0.8)), 'gear/oar.ogg', 0.65)
write(mixed(0.45, (noise(0.35, 1800, 7000) * np.interp(tone(0.35), [0, 0.05, 0.3, 0.35], [0, 1, 0.6, 0]), 0, 0.8), (thump(220, 0.15, 30), 0, 0.5)), 'gear/chalk.ogg', 0.45)
write(mixed(1.3, (noise(0.5, 1800, 7000) * np.exp(-tone(0.5) * 7), 0, 0.6), (bell(349.23, 1.2, 3), 0.05, 0.6), (thump(120, 0.4, 12), 0, 0.6)), 'gear/chalk_close.ogg', 0.55)
write(mixed(1.5, *[(bell(f, 0.9, 5), s, 0.4) for f, s in ((1046.5, 0), (1174.7, 0.07), (1396.9, 0.13), (1046.5, 0.22), (1568, 0.3), (1174.7, 0.42))]), 'gear/bells.ogg', 0.45)
write(mixed(3.2, (bell(174.61, 3, 1.1), 0, 0.8), (bell(261.63, 2.6, 1.3), 0.4, 0.5), (crackle(0.8, 30), 0, 0.3)), 'shard/find.ogg', 0.65)
write(mixed(1.0, (clang(0.5, 620), 0, 0.35), (bell(392, 0.9, 4), 0.05, 0.7)), 'shard/wear.ogg', 0.55)
write(mixed(6.0, (crackle(1.6, 40), 0, 0.4), *[(bell(f, 4.6, 0.7), 1.3, v) for f, v in ((87.31, 1), (130.81, 0.7), (174.61, 0.6), (220, 0.4), (261.63, 0.4))], (thump(43, 1.8, 2.6), 1.3, 1)), 'shard/whole.ogg', 0.85)
