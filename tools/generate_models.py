"""Створює моделі, анімації й текстури ладів. Запуск з кореня: python3 tools/generate_models.py"""
import json
import os

import numpy as np
from PIL import Image

ROOT = 'src/main/resources/assets/bellwardens/'
rng = np.random.default_rng(21)
PATINA = np.array([(134, 190, 168), (104, 164, 146), (84, 142, 126), (62, 112, 102)], float)
BRONZE = np.array([(214, 150, 62), (182, 118, 48), (150, 92, 40)], float)


def path(name):
    full = ROOT + name
    os.makedirs(os.path.dirname(full), exist_ok=True)
    return full


def save(array, name):
    Image.fromarray(np.clip(array, 0, 255).astype(np.uint8), 'RGBA').save(path(name))


def metal(alpha=255):
    """Аркуш 64x64: згори патина з потьоками, у нижній чверті чиста бронза."""
    img = np.zeros((64, 64, 4))
    for y in range(64):
        for x in range(64):
            palette = BRONZE if y >= 48 else PATINA
            streak = 0.5 + 0.5 * np.sin(x * 1.7 + np.sin(x * 0.6) * 3)
            index = int(np.clip(rng.random() * 1.6 + streak * (len(palette) - 1.6), 0, len(palette) - 1))
            img[y, x] = (*palette[index], alpha)
    # Сліди водоростей і насічки.
    for _ in range(26):
        x, y, length = rng.integers(0, 64), rng.integers(0, 40), rng.integers(2, 7)
        img[y:y + length, x, :3] = (44, 84, 66)
    return img


def cube(origin, size, uv):
    return {'origin': origin, 'size': size, 'uv': uv}


def geo(name, bones, width, height, texture=64):
    data = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.' + name, 'texture_width': texture, 'texture_height': texture,
                        'visible_bounds_width': width, 'visible_bounds_height': height, 'visible_bounds_offset': [0, height / 2, 0]},
        'bones': bones}]}
    json.dump(data, open(path(f'geo/entity/{name}.geo.json'), 'w'), indent=2)


def animations(name, clips):
    json.dump({'format_version': '1.8.0', 'animations': clips}, open(path(f'animations/entity/{name}.animation.json'), 'w'), indent=2)


def anchor():
    geo('anchor', [
        {'name': 'anchor', 'pivot': [0, 8, 0], 'cubes': [
            cube([-1, 2, -1], [2, 13, 2], [0, 0]),
            cube([-6, 11, -1], [12, 2, 2], [8, 0]),
            cube([-5, 0, -1], [10, 2, 2], [8, 6]),
            cube([-7, 1, -1], [2, 4, 2], [0, 18]),
            cube([5, 1, -1], [2, 4, 2], [0, 18]),
            cube([-8, 4, -1], [2, 3, 2], [10, 18]),
            cube([6, 4, -1], [2, 3, 2], [10, 18]),
            cube([-2, 15, -0.5], [4, 1, 1], [0, 50]),
            cube([-2, 18, -0.5], [4, 1, 1], [0, 50]),
            cube([-2, 16, -0.5], [1, 2, 1], [12, 50]),
            cube([1, 16, -0.5], [1, 2, 1], [12, 50])]}], 2, 2)
    animations('anchor', {
        'anchor.fly': {'loop': True, 'animation_length': 0.6, 'bones': {'anchor': {
            'rotation': {'0.0': [0, 0, 0], '0.6': [360, 0, 0]}}}},
        'anchor.settle': {'loop': 'hold_on_last_frame', 'animation_length': 0.35, 'bones': {'anchor': {
            'rotation': {'0.0': [40, 0, 0], '0.12': [-14, 0, 12], '0.35': [0, 0, 8]},
            'position': {'0.0': [0, 6, 0], '0.12': [0, -3, 0], '0.35': [0, -2, 0]}}}}})
    save(metal(), 'textures/entity/anchor.png')


def drowned_bell():
    # Низ дзвона на висоті 6, щоб під ним було видно язик.
    geo('drowned_bell', [
        {'name': 'root', 'pivot': [0, 0, 0]},
        {'name': 'bell', 'parent': 'root', 'pivot': [0, 25, 0], 'cubes': [
            cube([-7, 6, -7], [14, 2, 14], [0, 0]),
            cube([-6, 8, -6], [12, 5, 12], [0, 4]),
            cube([-5, 13, -5], [10, 6, 10], [4, 10]),
            cube([-4, 19, -4], [8, 3, 8], [8, 14]),
            cube([-2, 22, -1], [1, 3, 2], [0, 50]),
            cube([1, 22, -1], [1, 3, 2], [0, 50]),
            cube([-2, 25, -1], [4, 1, 2], [8, 50])]},
        {'name': 'clapper', 'parent': 'bell', 'pivot': [0, 18, 0], 'cubes': [
            cube([-0.5, 7, -0.5], [1, 11, 1], [24, 48]),
            cube([-1.5, 3, -1.5], [3, 4, 3], [32, 50])]}], 3, 4)
    swing = {'0.0': [0, 0, 0], '0.2': [14, 0, 0], '0.4': [0, 0, 0], '0.6': [-14, 0, 0], '0.8': [0, 0, 0]}
    clap = {'0.0': [0, 0, 0], '0.2': [-10, 0, 0], '0.4': [26, 0, 0], '0.6': [10, 0, 0], '0.8': [0, 0, 0]}
    animations('drowned_bell', {
        'drowned_bell.rise': {'animation_length': 0.8, 'bones': {'root': {
            'position': {'0.0': [0, -28, 0], '0.6': [0, 3, 0], '0.8': [0, 0, 0]},
            'rotation': {'0.0': [0, -90, 0], '0.8': [0, 0, 0]}}}},
        'drowned_bell.toll': {'loop': True, 'animation_length': 0.8, 'bones': {
            'bell': {'rotation': swing}, 'clapper': {'rotation': clap}}},
        'drowned_bell.sink': {'loop': 'hold_on_last_frame', 'animation_length': 0.8, 'bones': {'root': {
            'position': {'0.0': [0, 0, 0], '0.8': [0, -28, 0]}, 'rotation': {'0.0': [0, 0, 0], '0.8': [0, 60, 0]}}}}})
    save(metal(225), 'textures/entity/drowned_bell.png')


def water():
    """Безшовна вода: світлі прожилки, як сонце на дні."""
    y, x = np.mgrid[0:64, 0:64] / 64 * 2 * np.pi
    a = np.sin(x + 1.3 * np.sin(y)) + np.sin(2 * y + 1.1 * np.sin(x + 1)) + np.sin(x - y + np.sin(2 * x))
    veins = np.exp(-np.abs(a) * 3.2)
    levels = np.round(veins * 4) / 4
    img = np.zeros((64, 64, 4))
    img[..., :3] = (170 + 85 * levels)[..., None]
    img[..., 3] = 190 + 65 * levels
    save(img, 'textures/entity/tidewater.png')


def chain():
    rows = ['..####..', '.##..##.', '.#....#.', '.#....#.', '.#....#.', '.#....#.', '.#....#.', '.#....#.',
            '.#....#.', '.#....#.', '.#....#.', '.#....#.', '.#....#.', '.#....#.', '.##..##.', '..####..']
    img = np.zeros((16, 8, 4))
    for r, row in enumerate(rows):
        for c, cell in enumerate(row):
            if cell == '#':
                img[r, c] = (*PATINA[(c > 3) + (r > 8)], 255)
    save(img, 'textures/entity/chain.png')


def particles():
    y, x = np.mgrid[0:128, 0:128]
    d = np.hypot(x - 63.5, y - 63.5)
    ring = np.exp(-((d - 59) / 2.2) ** 2) + 0.35 * np.exp(-((d - 50) / 1.6) ** 2)
    img = np.full((128, 128, 4), 255.0)
    img[..., 3] = 255 * np.clip(ring, 0, 1)
    save(img, 'textures/particle/ring.png')
    for name, rows, colors in (
            ('droplet', ['...##...', '...##...', '..####..', '..#+##..', '.##+###.', '.######.', '..####..', '........'],
             {'#': (111, 208, 176), '+': (240, 250, 235)}),
            ('foam', ['........', '..##....', '.####...', '.###.##.', '..#.####', '....####', '.##..##.', '.##.....'],
             {'#': (236, 248, 240)})):
        img = np.zeros((8, 8, 4))
        for r, row in enumerate(rows):
            for c, cell in enumerate(row):
                if cell in colors:
                    img[r, c] = (*colors[cell], 255)
        save(img, f'textures/particle/{name}.png')
    # Насічки: три уламки дзвонарського письма.
    for i, rows in enumerate((['...##...', '...##...', '.####...', '...##...', '...####.', '...##...', '...##...', '........'],
                              ['..##....', '..##....', '..#####.', '..##....', '..##....', '..####..', '..##....', '..##..#.'],
                              ['....##..', '.#####..', '....##..', '....##..', '.#####..', '....##..', '....##..', '..#.....'])):
        img = np.zeros((8, 8, 4))
        for r, row in enumerate(rows):
            for c, cell in enumerate(row):
                if cell == '#':
                    img[r, c] = (255, 214 - 10 * r, 130 - 9 * r, 255)
        save(img, f'textures/particle/notch_{i}.png')


# Іконки 16x16: '#' світла вода, 'o' глибока вода, 'a' бурштин, 'm' патина.
COLORS = {'#': (216, 244, 228), 'o': (78, 159, 184), 'a': (240, 176, 78), 'm': (134, 190, 168),
          # скло, тінь скла, жар, глина, темна глина, біла полива
          'g': (190, 238, 232), 'd': (96, 168, 176), 'r': (240, 120, 50), 'c': (190, 116, 70), 'k': (122, 70, 44), 'w': (244, 232, 210)}
ICONS = {
    'gui/ability/shore_wave': ['................', '......####......', '....########....', '...###oooo###...', '..##ooo...o##...', '..#ooo.....##...',
                               '.##oo...##.##...', '.#ooo...####....', '.#oooo..........', '##ooooo.........', '#oooooooo.......', '#ooooooooooo....',
                               'oooooooooooooooo', '................', 'a.aa.aaa.aa.aa.a', '................'],
    'gui/ability/anchor': ['......aaaa......', '......a..a......', '......aaaa......', '.......mm.......', '...mmmmmmmmmm...', '...mmmmmmmmmm...',
                           '.......mm.......', '.......mm.......', '.......mm.......', '.m.....mm.....m.', 'mmm....mm....mmm', '.m.....mm.....m.',
                           '.mm....mm....mm.', '..mmm..mm..mmm..', '....mmmmmmmm....', '......mmmm......'],
    'gui/ability/shallows': ['................', '................', '.......#........', '......##........', '......###.......', '.......#...a....',
                             '...a............', '....########....', '..##oooooooo##..', '.#oooo####oooo#.', '#ooo##oooo##ooo#', '#oo#oooooooo#oo#',
                             '#ooo##oooo##ooo#', '.#oooo####oooo#.', '..##oooooooo##..', '....########....'],
    'gui/ability/heavy_step': ['....mmmmm.......', '....mmmmm.......', '....mmmmm.......', '....mmmmm.......', '....mmmmm.......', '....mmmmmm......',
                               '....mmmmmmmmm...', '....mmmmmmmmmm..', '....mmmmmmmmmm..', '....aaaaaaaaaa..', '................', '.##..........##.',
                               '#..##......##..#', '.....######.....', '..oo........oo..', '....oooooooo....'],
    'gui/ability/drowned_bell': ['.......mm.......', '......m..m......', '.....mmmmmm.....', '....mmmmmmmm....', '....mmmmmmmm....', '#...mmmmmmmm...#',
                                 '#...mmmmmmmm...#', '#..mmmmmmmmmm..#', '...mmmmmmmmmm...', '..mmmmmmmmmmmm..', '..aaaaaaaaaaaa..', '.......aa.......',
                                 'oo.....aa.....oo', '..ooo......ooo..', '.....oooooo.....', '................'],
    'mob_effect/stagger': ['................', '.......mm.......', '......mmmm......', '.....mmmmmm.....', '..a..mmmmmm..a..', '.a..mmmmmmmm..a.',
                           '.a..mmmmmmmm..a.', '.a..mmmmmmmm..a.', '..a.mmmmmmmm.a..', '....mmmmmmmm....', '...mmmmmmmmmm...', '..aaaaaaaaaaaa..',
                           '........aa......', '.........aa.....', '..........a.....', '................'],
    'gui/ability/shard_fan': ['.......g........', '.......gg.......', '.g.....gg.....g.', '.gg....gg....gg.', '..gg...dg...gg..', '..dgg..dg..ggd..',
                              '...dg..dg..gd...', '...dgg.dg.ggd...', '....dg.dg.gd....', 'gg...d.dd.d...gg', '.ggg.........gg.', '..ddgg....ggdd..',
                              '....ddg..gdd....', '................', '.......aa.......', '......aaaa......'],
    'gui/ability/pane': ['mmmmmmmmmmmmmmmm', 'mggggggmmggggggm', 'mgg#gggmmgg#gggm', 'mg#ggggmmg#ggggm', 'mgggggdmmgggggdm', 'mggggddmmggggddm',
                         'mmmmmmmmmmmmmmmm', 'mggggggmmggggggm', 'mgg#gggmmggagggm', 'mg#ggggmmaaaaaaa', 'mgggggdmmgaggddm', 'mggggddmmggaaddm',
                         'mmmmmmmmmmmmmmmm', 'mm............mm', 'mm............mm', '................'],
    'gui/ability/bubble': ['.....gggggg.....', '...gg......gg...', '..g..##......g..', '.g..##........g.', '.g.##.........g.', 'g..#...........g',
                           'g..............g', 'g..............g', 'g.............dg', 'g............ddg', '.g..........ddg.', '.g...rr....ddg..',
                           '..gr.rrrr.ddg...', '...grrrrrrgg....', '.....aarr.......', '......aa........'],
    'gui/ability/lens': ['....mmmmmmmm....', '..mmggggggggmm..', '.mgg##ggggggggm.', '.mgggggggggdddm.', '..mmggggggggmm..', '....mmmmmmmm....',
                         '...a........a...', '....a..aa..a....', '....a..aa..a....', '.....a.aa.a.....', '.....a.aa.a.....', '......aaaa......',
                         '......raar......', '...r..rrrr..r...', '....r.rrrr.r....', '..kkkkkkkkkkkk..'],
    'gui/ability/singing_glass': ['..a..........a..', '.a...a....a...a.', '.a..a......a..a.', '.a..gggggggg..a.', '....g##ggggd....', '....g#gggggd....',
                                  '....g#ggggdd....', '.....ggggdd.....', '......gddd......', '.......gd.......', '.......gd.......', '.......gd.......',
                                  '.......gd.......', '......gggd......', '....ggggdddd....', '................'],
    'gui/ability/clay_lump': ['................', '..........ccc...', '........ccccccc.', '.......ccwcccck.', '.......cwcccckk.', '.......ccccckkk.',
                              '........ckkkkk..', '...c......kkk...', '.....c..........', '..c.....c.......', '................', '....cccccc......',
                              '..cccccccckk....', '.ccckkcckkkkkk..', 'ck.kkk..kk..kkk.', '................'],
    'gui/ability/makitra': ['....cccccccc....', '...ckkkkkkkkc...', '....cccccccc....', '..cccccccccccc..', 'c.cwwcwwcwwcwc.c', 'cccccccccccccccc',
                            'c.ccaaccccaacc.c', '..ccaaccccaakc..', '..cccccccccckc..', '..ccckkkkkkkkc..', '...cccccccckk...', '....cccccckk....',
                            '.....cc..kk.....', '.....cc..kk.....', '....ccc..kkk....', '................'],
    'gui/ability/potters_wheel': ['................', '......cccc......', '.....ckkkkc.....', '......cccc......', '.....ccccck.....', '....cccccckk....',
                                  '....cccccckk....', '.....ccccck.....', '..mmmmmmmmmmmm..', '.mwwmmmmmmmmwwm.', 'mmmmmmkkkkmmmmmm', '.mwwmmmmmmmmwwm.',
                                  '..mmmmmmmmmmmm..', '.......kk.......', '.......kk.......', '.....kkkkkk.....'],
    'gui/ability/clay_coat': ['................', '...ccc....ccc...', '..cccccwwccccck.', '.cccccccccccckk.', '.ccc.cccccck.kk.', '.cc..cwwwwck..k.',
                              '.cc..ccccckk..k.', '.....cwwwwck....', '.....ccccckk....', '.....cwwwwck....', '.....ccccckk....', '.....ccccckk....',
                              '....cccccckkk...', '....cc.cck.kk...', '.....c..k...k...', '................'],
    'gui/ability/kiln': ['.......kk.......', '......ckkc......', '......ckkc......', '....cccccccc....', '...cccccccckk...', '..cccccccccckk..',
                         '..ccckkkkkkckk..', '.ccckkrrrrkkckk.', '.cckkrraarrkkkk.', '.cckrraaaarrkkk.', '.cckraaaaaarkkk.', '.cckrawwwwarkkk.',
                         '.cckkkkkkkkkkkk.', 'cccccccccccckkkk', 'kkkkkkkkkkkkkkkk', '................'],
    'mob_effect/shards': ['................', '......mmmm......', '.....mmmmmm.....', '.....mmmmmm.....', '......mmmm......', '..gg...mm...gg..',
                          '...gg.mmmm.gg...', '....ggmmmmgg....', '.....gmmmmg.....', '....mmmmmmmm....', '..gggdmmmmdggg..', '.gg...mmmm...gg.',
                          '......mmmm......', '.....mm..mm.....', '.....mm..mm.....', '................'],
    'mob_effect/clayed': ['................', '......mmmm......', '.....mmmmmm.....', '.....ccmmcc.....', '......cccc......', '....cccccccc....',
                          '...ccmcccckmc...', '...cc.cccck.k...', '...c..cccck.k...', '......ccckk.....', '.....cccckkk....', '.....cc.ckk.....',
                          '....cc...kkk....', '...ccc....kkk...', '..cccccccckkkk..', '................'],
    'mob_effect/baked': ['......mmmm......', '.....mmmmmm.....', '.....mmmmmm.....', '....cccccccc....', '.....cccccc.....', '...ccccccccck...',
                         '..cwwcwwcwwckk..', '..cccccccccckk..', '..ccck.ccccckk..', '..cccckccccckk..', '..ccckcccccckk..', '...ccccccccck...',
                         '....cccccckk....', '.....ccccck.....', '....cccccckk....', '................'],
}


def icons():
    for name, rows in ICONS.items():
        img = np.zeros((16, 16, 4))
        for r, row in enumerate(rows):
            assert len(row) == 16, (name, r)
            for c, cell in enumerate(row):
                if cell in COLORS:
                    img[r, c] = (*COLORS[cell], 255)
        if name.startswith('gui/'):
            save(img, f'textures/{name}.png')
        effect = {'gui/ability/heavy_step': 'heavy_step', 'gui/ability/shallows': 'wading',
                  'gui/ability/clay_coat': 'clay_coat'}.get(name)
        if name.startswith('mob_effect/'):
            effect = name.split('/')[1]
        if effect:
            padded = np.zeros((18, 18, 4))
            padded[1:17, 1:17] = img
            save(padded, f'textures/mob_effect/{effect}.png')


anchor()
drowned_bell()
water()
chain()
particles()
icons()


def small_circle():
    """Стрічка 128x16: темна смужка з бурштиновими насічками дзвонаря, краї світлі."""
    img = np.zeros((16, 128, 4))
    img[2:14, :] = (*PATINA[3], 90)
    img[1, :] = img[14, :] = (*PATINA[0], 255)
    for i in range(12):
        x = 5 + i * 128 // 12
        img[3:13, x] = (240, 176, 78, 255)
        for row in range(4, 12, 2):
            kind = rng.integers(0, 4)
            if kind & 1:
                img[row, x - 3:x] = (240, 201, 138, 255)
            if kind & 2:
                img[row, x + 1:x + 4] = (240, 201, 138, 255)
    save(img, 'textures/entity/small_circle.png')


small_circle()


# --- Склярський і Гончарний лади ---
# Власний генератор чисел: старі текстури не змінюються, коли додаються нові.
rng6 = np.random.default_rng(66)
RAW = np.array([(168, 142, 122), (150, 124, 104), (130, 106, 88), (108, 86, 72)], float)
FIRED = np.array([(206, 124, 74), (188, 106, 62), (164, 88, 52), (134, 70, 44)], float)
SOOT = np.array([(96, 60, 46), (72, 46, 38), (52, 34, 30)], float)


def grain(size, palette, bands=0.0):
    """Шорстка глина: дрібне зерно й легкі горизонтальні сліди пальців."""
    img = np.zeros((size, size, 4))
    rows = 0.5 + 0.5 * np.sin(np.arange(size) * 0.9)
    index = rng6.random((size, size)) * (len(palette) - 1) * (1 - bands) + rows[:, None] * bands * (len(palette) - 1)
    img[..., :3] = palette[np.clip(np.round(index), 0, len(palette) - 1).astype(int)]
    img[..., 3] = 255
    return img


def glass_sheet():
    """Майже біле скло з навскісними відблисками; колір і прозорість додає код."""
    y, x = np.mgrid[0:32, 0:32]
    streak = ((x + y) % 32 < 5) | ((x + y - 9) % 32 < 2)
    img = np.full((32, 32, 4), 255.0)
    img[..., :3] = np.where(streak, 255, 222)[..., None]
    img[..., 3] = np.where(streak, 255, 205)
    save(img, 'textures/entity/glass.png')


def clay_sheets():
    save(grain(32, RAW, 0.35), 'textures/entity/clay.png')
    fired = grain(32, FIRED, 0.35)
    # Пояс білого розпису: риски, крапки й хвилька.
    for x in range(32):
        fired[9, x, :3] = fired[17, x, :3] = (236, 222, 196)
        fired[13 + int(round(1.6 * np.sin(x * np.pi / 4))), x, :3] = (236, 222, 196)
        if x % 4 == 1:
            fired[20:23, x, :3] = (84, 46, 34)
    save(fired, 'textures/entity/fired_clay.png')


def potters_wheel():
    """Диск 128x128: борозни від пальців закручені спіраллю, край темний."""
    y, x = np.mgrid[0:128, 0:128] - 63.5
    d = np.hypot(x, y)
    turn = np.arctan2(y, x) / (2 * np.pi)
    groove = (d / 9 - turn) % 1
    shade = np.where(groove < 0.18, 3, np.where(groove < 0.5, 1, np.where(groove < 0.62, 0, 2)))
    img = np.zeros((128, 128, 4))
    img[..., :3] = RAW[shade] * np.array([1.12, 0.94, 0.82]) + rng6.normal(0, 5, (128, 128, 1))
    img[d > 59, :3] = (92, 66, 48)
    # Дві темні риски видають обертання.
    spokes = (np.abs(np.sin(np.arctan2(y, x) - d * 0.035)) < 0.035) & (d > 10) & (d < 59)
    img[spokes, :3] *= 0.72
    img[..., 3] = np.where(d < 63.4, 255, 0)
    save(img, 'textures/entity/potters_wheel.png')


def crack_lines(mask, centre, count, reach):
    """Ламані тріщини, що розходяться від точки удару."""
    height, width = mask.shape
    for k in range(count):
        angle = 2 * np.pi * k / count + rng6.uniform(-0.3, 0.3)
        px, py = centre
        for _ in range(int(reach)):
            px += np.cos(angle)
            py += np.sin(angle)
            if rng6.random() < 0.16:
                angle += rng6.uniform(-0.7, 0.7)
            if 0 <= int(px) < width and 0 <= int(py) < height:
                mask[int(py), int(px)] = True


def framed_glass(width, height, columns, rows, tint, alpha, seed):
    """Мідна рама з перехрестям і скло з відблисками."""
    y, x = np.mgrid[0:height, 0:width]
    img = np.zeros((height, width, 4))
    streak = ((x + y + seed) % 23 < 4) | ((x + y + seed - 7) % 23 < 1)
    img[..., :3] = np.array(tint) * np.where(streak, 1.0, 0.84)[..., None]
    img[..., 3] = np.where(streak, min(255, alpha + 60), alpha)
    bar = np.zeros((height, width), bool)
    for c in range(columns + 1):
        at = min(width - 1, round(c * (width - 1) / columns))
        bar |= np.abs(x - at) <= (1 if 0 < c < columns else 3)
    for r in range(rows + 1):
        at = min(height - 1, round(r * (height - 1) / rows))
        bar |= np.abs(y - at) <= (1 if 0 < r < rows else 3)
    shades = PATINA[rng6.integers(0, 4, (height, width))]
    img[bar, :3] = shades[bar]
    img[bar, 3] = 255
    return img, bar


def panes():
    frames = []
    base, bar = framed_glass(64, 56, 2, 2, (206, 242, 238), 120, 0)
    mask = np.zeros((56, 64), bool)
    for stage in range(5):
        img = base.copy()
        if stage:
            crack_lines(mask, (rng6.uniform(14, 50), rng6.uniform(12, 44)), 5, 14)
        lines = mask & ~bar
        img[lines] = (255, 255, 255, 235)
        frames.append(img)
    save(np.concatenate(frames, axis=1), 'textures/entity/pane.png')


def windows():
    whole, bar = framed_glass(48, 96, 2, 3, (255, 226, 168), 150, 5)
    # Тепле світло всередині кожної шибки густішає до середини.
    y, x = np.mgrid[0:96, 0:48]
    warmth = np.abs(np.sin(x / 47 * 2 * np.pi)) * np.abs(np.sin(y / 95 * 3 * np.pi))
    glass = ~bar
    whole[glass, 3] = np.clip(whole[glass, 3] + 70 * warmth[glass], 0, 255)
    # Кілька кольорових шибок угорі.
    top = glass & (y < 32)
    whole[top & (x < 24), :3] *= (0.62, 0.92, 1.0)
    whole[top & (x >= 24), :3] *= (1.0, 0.74, 0.55)
    save(whole, 'textures/entity/window.png')
    broken = whole.copy()
    # Від скла лишилися зубці вздовж рами.
    edge = np.minimum(np.minimum(x % 24, 23 - x % 24), np.minimum(y % 32, 31 - y % 32))
    teeth = edge < 3 + 4 * np.abs(np.sin(x * 0.9 + y * 0.7))
    broken[glass & ~teeth] = 0
    broken[glass & teeth, :3] *= 0.55
    save(broken, 'textures/entity/window_broken.png')


def paint(img, box, color):
    x, y, w, h = box
    img[y:y + h, x:x + w, :3] = color


def makitra():
    # Лице дивиться на -Z. Очі й розпис окремі тонкі кубики зі своїми ділянками текстури.
    body = [
        cube([-5, 4, -5], [10, 2, 10], [0, 0]),
        cube([-7, 6, -7], [14, 4, 14], [0, 12]),
        cube([-8, 10, -8], [16, 5, 16], [0, 30]),
        cube([-7, 15, -7], [14, 3, 14], [0, 12]),
        cube([-5, 18, -5], [10, 2, 10], [0, 0]),
        cube([-6, 20, -6], [12, 2, 12], [64, 0]),
        cube([-5, 21.9, -5], [10, 0.2, 10], [64, 16]),
        cube([-4.5, 11, -8.4], [3, 3, 1], [64, 32]),
        cube([1.5, 11, -8.4], [3, 3, 1], [64, 32]),
        cube([-3.5, 12, -8.6], [1, 1, 1], [76, 32]),
        cube([2.5, 12, -8.6], [1, 1, 1], [76, 32]),
        cube([-2, 8.4, -7.4], [4, 1, 1], [64, 38])]
    geo('makitra', [
        {'name': 'root', 'pivot': [0, 0, 0]},
        {'name': 'body', 'parent': 'root', 'pivot': [0, 4, 0], 'cubes': body},
        {'name': 'ear_left', 'parent': 'body', 'pivot': [8, 14, 0], 'cubes': [
            cube([8, 13, -1.5], [3, 2, 3], [64, 44]), cube([10, 9, -1.5], [2, 6, 3], [80, 44]), cube([8, 8, -1.5], [3, 2, 3], [64, 44])]},
        {'name': 'ear_right', 'parent': 'body', 'pivot': [-8, 14, 0], 'cubes': [
            cube([-11, 13, -1.5], [3, 2, 3], [64, 44]), cube([-12, 9, -1.5], [2, 6, 3], [80, 44]), cube([-11, 8, -1.5], [3, 2, 3], [64, 44])]},
        {'name': 'leg_left', 'parent': 'root', 'pivot': [3, 5, 0], 'cubes': [cube([1.5, 0, -2], [4, 5, 4], [96, 44])]},
        {'name': 'leg_right', 'parent': 'root', 'pivot': [-3, 5, 0], 'cubes': [cube([-5.5, 0, -2], [4, 5, 4], [96, 44])]}], 2, 2, 128)
    animations('makitra', {
        'makitra.appear': {'animation_length': 0.7, 'bones': {
            'root': {'scale': {'0.0': [1.4, 0.05, 1.4], '0.35': [0.8, 1.25, 0.8], '0.55': [1.08, 0.92, 1.08], '0.7': [1, 1, 1]},
                     'rotation': {'0.0': [0, 540, 0], '0.45': [0, 0, 0]}}}},
        'makitra.idle': {'loop': True, 'animation_length': 2, 'bones': {
            'body': {'scale': {'0.0': [1, 1, 1], '1.0': [1.03, 0.97, 1.03], '2.0': [1, 1, 1]}},
            'ear_left': {'rotation': {'0.0': [0, 0, 0], '1.0': [0, 0, 6], '2.0': [0, 0, 0]}},
            'ear_right': {'rotation': {'0.0': [0, 0, 0], '1.0': [0, 0, -6], '2.0': [0, 0, 0]}}}},
        'makitra.walk': {'loop': True, 'animation_length': 0.5, 'bones': {
            'body': {'rotation': {'0.0': [0, 0, -7], '0.25': [0, 0, 7], '0.5': [0, 0, -7]},
                     'position': {'0.0': [0, 0, 0], '0.125': [0, 1, 0], '0.25': [0, 0, 0], '0.375': [0, 1, 0], '0.5': [0, 0, 0]}},
            'leg_left': {'rotation': {'0.0': [38, 0, 0], '0.25': [-38, 0, 0], '0.5': [38, 0, 0]}},
            'leg_right': {'rotation': {'0.0': [-38, 0, 0], '0.25': [38, 0, 0], '0.5': [-38, 0, 0]}}}},
        'makitra.butt': {'animation_length': 0.45, 'bones': {
            'body': {'rotation': {'0.0': [0, 0, 0], '0.12': [-22, 0, 0], '0.22': [48, 0, 0], '0.45': [0, 0, 0]},
                     'position': {'0.0': [0, 0, 0], '0.12': [0, 1, 3], '0.22': [0, 2, -6], '0.45': [0, 0, 0]}}}}})
    for name, palette in (('makitra', RAW), ('makitra_fired', FIRED)):
        img = grain(128, palette, 0.3)
        paint(img, (74, 16, 10, 11), SOOT[1])
        paint(img, (64, 32, 12, 6), (34, 24, 22))
        paint(img, (76, 32, 6, 4), (255, 190, 84))
        paint(img, (64, 38, 12, 3), (50, 32, 28))
        if palette is FIRED:
            cream = (240, 226, 198)
            # Найширший пояс: бічні грані куба 16x5 починаються на висоті 30 + 16.
            for x in range(0, 64):
                img[46, x, :3] = img[50, x, :3] = cream
                if x % 4 < 2:
                    img[48, x, :3] = cream
                    img[47 + (x // 2) % 2 * 2, x, :3] = (92, 48, 34)
            paint(img, (64, 12, 48, 1), cream)
            for x in range(0, 56, 7):
                img[27:30, x:x + 2, :3] = (92, 48, 34)
        save(img, f'textures/entity/{name}.png')


def kiln():
    geo('kiln', [
        {'name': 'root', 'pivot': [0, 0, 0]},
        {'name': 'dome', 'parent': 'root', 'pivot': [0, 0, 0], 'cubes': [
            cube([-12, 0, -12], [24, 9, 24], [0, 0]),
            cube([-10, 9, -10], [20, 5, 20], [0, 34]),
            cube([-7, 14, -7], [14, 4, 14], [0, 60]),
            cube([-3, 18, -3], [6, 7, 6], [60, 60]),
            cube([-4, 24, -4], [8, 2, 8], [60, 76]),
            cube([-7, 0, -13], [14, 2, 2], [0, 82]),
            cube([-7, 2, -13], [2, 7, 2], [34, 82]),
            cube([5, 2, -13], [2, 7, 2], [34, 82]),
            cube([-6, 9, -13], [12, 2, 2], [0, 88])]},
        {'name': 'fire', 'parent': 'dome', 'pivot': [0, 2, -12], 'cubes': [cube([-5, 2, -12.4], [10, 7, 0.6], [0, 96])]}], 3, 3, 128)
    animations('kiln', {
        'kiln.rise': {'animation_length': 0.7, 'bones': {'root': {
            'position': {'0.0': [0, -28, 0], '0.5': [0, 2, 0], '0.7': [0, 0, 0]}}}},
        'kiln.breathe': {'loop': True, 'animation_length': 1.0, 'bones': {
            'dome': {'scale': {'0.0': [1, 1, 1], '0.35': [0.96, 1.03, 0.96], '0.5': [1.08, 0.97, 1.08], '1.0': [1, 1, 1]}},
            'fire': {'scale': {'0.0': [1, 0.9, 1], '0.25': [1, 1.05, 1], '0.5': [1.05, 1.1, 1], '0.75': [1, 0.95, 1], '1.0': [1, 0.9, 1]}}}},
        'kiln.sink': {'loop': 'hold_on_last_frame', 'animation_length': 0.7, 'bones': {'root': {
            'position': {'0.0': [0, 0, 0], '0.7': [0, -30, 0]}}}}})
    img = grain(128, FIRED, 0.1)
    # Цеглини: кожен ряд зсунутий на пів цеглини.
    for y in range(0, 96):
        for x in range(128):
            if y % 4 == 3 or (x + (y // 4) % 2 * 4) % 8 == 7:
                img[y, x, :3] = SOOT[0] * 1.25
    paint(img, (66, 60, 6, 6), SOOT[2])
    paint(img, (0, 82, 64, 14), SOOT[0])
    glow = np.zeros((128, 128, 4))
    for y in range(96, 106):
        for x in range(0, 24):
            t = np.clip((y - 97) / 7 + rng6.uniform(-0.25, 0.25), 0, 1)
            color = np.array((255, 232, 150)) * t + np.array((214, 66, 22)) * (1 - t)
            img[y, x] = glow[y, x] = (*color, 255)
    save(img, 'textures/entity/kiln.png')
    save(glow, 'textures/entity/kiln_glowmask.png')


def shard_particles():
    shapes = {
        'shard_0': (['...#....', '...##...', '..+##...', '..+###..', '..+###..', '...##...', '...#....', '........'], {'#': (178, 234, 228), '+': (246, 255, 252)}),
        'shard_1': (['........', '.##.....', '.+###...', '..+###..', '...+####', '....+##.', '.....+..', '........'], {'#': (142, 214, 210), '+': (240, 255, 250)}),
        'clay_0': (['........', '..###...', '.#####..', '.####++.', '..###++.', '...+++..', '........', '........'], {'#': (164, 126, 100), '+': (118, 86, 68)}),
        'clay_1': (['........', '........', '...##...', '..####..', '..###+..', '...++...', '........', '........'], {'#': (150, 112, 88), '+': (110, 80, 62)}),
        'potsherd_0': (['........', '.#####..', '.wwwww#.', '..#####.', '..####..', '...##...', '........', '........'], {'#': (196, 112, 66), 'w': (238, 224, 196)}),
        'potsherd_1': (['........', '...###..', '..####..', '.####...', '.###....', '..#.....', '........', '........'], {'#': (170, 92, 54)}),
        'ember_0': (['........', '........', '...##...', '..#++#..', '..#++#..', '...##...', '........', '........'], {'#': (244, 122, 44), '+': (255, 226, 140)}),
    }
    for name, (rows, colors) in shapes.items():
        img = np.zeros((8, 8, 4))
        for r, row in enumerate(rows):
            for c, cell in enumerate(row):
                if cell in colors:
                    img[r, c] = (*colors[cell], 255)
        save(img, f'textures/particle/{name}.png')


glass_sheet()
clay_sheets()
potters_wheel()
panes()
windows()
makitra()
kiln()
shard_particles()
