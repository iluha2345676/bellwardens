"""Будує п'ять місць світу з блоків і записує їх у .nbt разом із людьми, здобиччю та правилами розміщення.
Потрібен лише numpy. Запуск з кореня: python3 tools/generate_structures.py"""
import gzip
import json
import math
import os
import struct

import numpy as np

OUT = 'src/main/resources/data/'
rng = np.random.default_rng(1212)


# --- Запис NBT ---
class Byte(int):
    pass


def tag(value):
    """Повертає (тип, байти) для значення Python."""
    if isinstance(value, Byte):
        return 1, struct.pack('>b', value)
    if isinstance(value, int):
        return 3, struct.pack('>i', value)
    if isinstance(value, float):
        return 6, struct.pack('>d', value)
    if isinstance(value, str):
        return 8, text(value)
    if isinstance(value, dict):
        return 10, b''.join(bytes([tag(v)[0]]) + text(k) + tag(v)[1] for k, v in value.items()) + b'\0'
    items = [tag(v) for v in value]
    return 9, bytes([items[0][0] if items else 0]) + struct.pack('>i', len(items)) + b''.join(body for _, body in items)


def text(value):
    raw = value.encode()
    return struct.pack('>H', len(raw)) + raw


class Build:
    """Коробка з блоків. Клітинки, яких не торкалися, лишають землю такою, як була."""

    def __init__(self, w, h, d):
        self.size = (w, h, d)
        self.blocks = {}
        self.nbt = {}
        self.entities = []

    def set(self, x, y, z, state, nbt=None):
        w, h, d = self.size
        if 0 <= x < w and 0 <= y < h and 0 <= z < d:
            if isinstance(state, (list, tuple)):
                state = state[rng.integers(len(state))]
            self.blocks[x, y, z] = state if ':' in state else 'minecraft:' + state
            self.nbt.pop((x, y, z), None)
            if nbt:
                self.nbt[x, y, z] = nbt

    def fill(self, x1, y1, z1, x2, y2, z2, state):
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for y in range(min(y1, y2), max(y1, y2) + 1):
                for z in range(min(z1, z2), max(z1, z2) + 1):
                    self.set(x, y, z, state)

    def walls(self, x1, y1, z1, x2, y2, z2, state):
        self.fill(x1, y1, z1, x2, y2, z1, state)
        self.fill(x1, y1, z2, x2, y2, z2, state)
        self.fill(x1, y1, z1, x1, y2, z2, state)
        self.fill(x2, y1, z1, x2, y2, z2, state)

    def clear(self, x1, y1, z1, x2, y2, z2):
        self.fill(x1, y1, z1, x2, y2, z2, 'air')

    def barrel(self, x, y, z, loot, facing='up'):
        self.set(x, y, z, f'barrel[facing={facing}]', {'id': 'minecraft:barrel', 'LootTable': f'bellwardens:chests/{loot}'})

    def jigsaw(self, x, y, z, facing, name, pool, final):
        self.set(x, y, z, f'jigsaw[orientation={facing}_up]', {'id': 'minecraft:jigsaw', 'name': f'bellwardens:{name}', 'target': 'bellwardens:door', 'pool': pool if ':' in pool else f'bellwardens:{pool}',
                                                             'final_state': f'minecraft:{final}' if ':' not in final else final, 'joint': 'aligned', 'selection_priority': 0, 'placement_priority': 0})

    def entity(self, x, y, z, kind):
        self.entities.append({'pos': [float(x), float(y), float(z)], 'blockPos': [int(x), int(y), int(z)],
                              'nbt': {'id': f'bellwardens:{kind}', 'PersistenceRequired': Byte(1)}})

    def gable(self, x1, x2, z1, z2, y, stairs, block, axis='x', eave=1):
        """Двосхилий дах. axis це напрямок гребеня."""
        low, high = (z1, z2) if axis == 'x' else (x1, x2)
        near, far = ('south', 'north') if axis == 'x' else ('east', 'west')
        for i in range((high - low) // 2 + eave + 1):
            a, b, level = low - eave + i, high + eave - i, y + i
            for along in range((x1 if axis == 'x' else z1) - eave, (x2 if axis == 'x' else z2) + eave + 1):
                put = (lambda c, s: self.set(along, level, c, s)) if axis == 'x' else (lambda c, s: self.set(c, level, along, s))
                if a == b:
                    put(a, block)
                elif a < b:
                    put(a, f'{stairs}[facing={near},half=bottom]')
                    put(b, f'{stairs}[facing={far},half=bottom]')

    def save(self, name):
        palette, index, blocks = [], {}, []
        for pos, state in sorted(self.blocks.items(), key=lambda each: (each[0][1], each[0][2], each[0][0])):
            if state not in index:
                index[state] = len(palette)
                block, _, props = state.partition('[')
                entry = {'Name': block}
                if props:
                    entry['Properties'] = dict(p.split('=') for p in props.rstrip(']').split(','))
                palette.append(entry)
            block = {'pos': list(pos), 'state': index[state]}
            if pos in self.nbt:
                block['nbt'] = self.nbt[pos]
            blocks.append(block)
        entities = []
        for each in self.entities:
            nbt = dict(each['nbt'], Pos=each['pos'])
            entities.append({'pos': each['pos'], 'blockPos': each['blockPos'], 'nbt': nbt})
        root = {'DataVersion': 3955, 'size': list(self.size), 'palette': palette, 'blocks': blocks, 'entities': entities}
        file = OUT + f'bellwardens/structure/{name}.nbt'
        os.makedirs(os.path.dirname(file), exist_ok=True)
        with open(file, 'wb') as out:
            out.write(gzip.compress(b'\x0a' + text('') + tag(root)[1], mtime=0))


# --- Матеріали ---
BRICK = ('bricks', 'bricks', 'bricks', 'granite', 'mud_bricks')
YARD = ('gravel', 'coarse_dirt', 'dirt_path', 'dirt_path', 'packed_mud')
COPPER = ('waxed_weathered_cut_copper', 'waxed_weathered_cut_copper', 'waxed_oxidized_cut_copper')
SALT = ('bellwardens:salt_block', 'bellwardens:salt_block', 'bellwardens:salt_bricks', 'calcite', 'bellwardens:salt_block')
ROUGH = ('bellwardens:salt_block', 'calcite', 'diorite', 'bellwardens:salt_block', 'tuff')
LAMP = 'bellwardens:salt_lamp'
FLOOR = ('bellwardens:salt_bricks', 'bellwardens:salt_bricks', 'polished_diorite', 'calcite')


def round_yard(b, cx, cz, rx, rz, y, state, top):
    """Витоптаний двір із нерівним краєм: над ним прибрано все, що могло б стирчати з пагорба."""
    w, h, d = b.size
    for x in range(w):
        for z in range(d):
            far = math.hypot((x - cx) / rx, (z - cz) / rz) + 0.07 * math.sin(x * 1.7 + z) + 0.05 * math.cos(z * 2.1)
            if far < 1:
                # Кожен ґрунт лежить плямами, а не впереміш.
                patch = math.sin(x * 0.55 + z * 0.3) + math.cos(z * 0.6 - x * 0.2) + rng.uniform(-0.35, 0.35)
                b.set(x, y, z, state[min(len(state) - 1, int((patch + 2.4) / 4.8 * len(state)))])
                b.clear(x, y + 1, z, x, top, z)
            elif far < 1.12:
                b.set(x, y, z, ('grass_block', 'coarse_dirt', 'grass_block'))
                b.clear(x, y + 1, z, x, y + 4, z)


def foundry():
    """Дзвоноливня на Броді: ливарний навіс, яма з глиняною формою, рама з дзвонами й стіна прохань."""
    b = Build(33, 17, 29)
    round_yard(b, 16, 14, 16, 14, 0, YARD, 12)
    # Навіс: цегляний цоколь, березові стовпи, мідний дах. Південний бік відкритий.
    b.fill(3, 0, 3, 17, 0, 11, ('bricks', 'granite', 'polished_granite', 'mud_bricks'))
    b.fill(3, 1, 3, 17, 1, 3, BRICK)
    b.fill(3, 1, 3, 3, 1, 10, BRICK)
    b.fill(17, 1, 3, 17, 1, 8, BRICK)
    b.fill(3, 2, 3, 17, 4, 3, 'birch_planks')
    b.fill(3, 2, 3, 3, 4, 9, 'birch_planks')
    for x in (6, 10, 14):
        b.fill(x, 3, 3, x + 1, 3, 3, 'glass_pane[east=true,west=true]')
    for x, z in ((3, 3), (10, 3), (17, 3), (3, 11), (10, 11), (17, 11), (3, 7), (17, 7)):
        b.fill(x, 1, z, x, 5, z, 'stripped_birch_log')
    for z in (3, 7, 11):
        b.fill(3, 5, z, 17, 5, z, 'stripped_birch_log[axis=x]')
    for x in (3, 10, 17):
        b.fill(x, 5, 4, x, 5, 10, 'stripped_birch_log[axis=z]')
    b.gable(3, 17, 3, 11, 6, 'waxed_weathered_cut_copper_stairs', 'waxed_oxidized_cut_copper')
    for i in range(5):
        for x in (3, 17):
            b.fill(x, 6 + i, 3 + i, x, 6 + i, 11 - i, 'birch_planks')
    # Горно з димарем: вогонь за ґратами, тепле й невгасиме.
    b.fill(4, 1, 4, 8, 3, 7, BRICK)
    b.fill(5, 1, 6, 7, 2, 7, 'air')
    b.fill(5, 0, 5, 7, 0, 7, 'deepslate_bricks')
    b.fill(5, 1, 5, 7, 1, 6, 'magma_block')
    b.set(6, 1, 5, 'netherrack')
    b.set(6, 2, 5, 'fire')
    for x in (5, 7):
        b.set(x, 2, 5, 'shroomlight')
    b.fill(5, 1, 7, 7, 1, 7, 'iron_bars[east=true,west=true]')
    for x in (5, 6, 7):
        b.set(x, 3, 7, 'chiseled_copper' if x == 6 else 'cut_copper')
    for i, y in enumerate(range(4, 15)):
        half = 2 if y < 6 else 1
        b.fill(6 - half, y, 5 - half + 1, 6 + half, y, 5 + half, BRICK)
        b.set(6, y, 5, 'air' if y > 6 else 'bricks')
    b.set(6, 13, 5, 'campfire[lit=true,signal_fire=true]')
    for x, z, f in ((5, 5, 'east'), (7, 5, 'west'), (6, 4, 'south'), (6, 6, 'north')):
        b.set(x, 15, z, f'brick_stairs[facing={f},half=bottom]')
    b.set(9, 1, 5, 'coal_block')
    b.set(9, 1, 4, 'coal_block')
    b.set(9, 2, 4, 'blast_furnace[facing=south]')
    b.set(11, 1, 4, 'bellwardens:casting_table')
    b.set(12, 1, 4, 'anvil[facing=west]')
    b.barrel(14, 1, 4, 'foundry')
    b.barrel(15, 1, 4, 'foundry', 'south')
    b.set(15, 2, 4, 'lantern')
    b.set(16, 1, 5, 'raw_copper_block')
    b.set(16, 1, 4, 'raw_copper_block')
    b.set(16, 2, 4, 'cut_copper')
    b.set(4, 1, 9, 'water_cauldron[level=3]')
    b.set(4, 1, 10, 'stonecutter')
    for x in (7, 13):
        b.set(x, 4, 7, 'lantern[hanging=true]')
    # Ливарна яма: кільце цегли, пісок і форма майбутнього дзвона заввишки з людину.
    for x in range(19, 28):
        for z in range(4, 13):
            far = math.hypot(x - 23, z - 8)
            if far < 4.4:
                b.set(x, 0, z, ('red_sand', 'red_sandstone', 'packed_mud'))
            if 3.5 <= far < 4.4:
                b.set(x, 1, z, BRICK)
    b.clear(23, 1, 12, 23, 1, 12)
    b.set(23, 1, 12, 'brick_stairs[facing=north]')
    b.fill(22, 1, 7, 24, 1, 9, 'packed_mud')
    b.fill(22, 2, 7, 24, 2, 9, 'terracotta')
    for x, z, f in ((23, 7, 'south'), (23, 9, 'north'), (22, 8, 'east'), (24, 8, 'west')):
        b.set(x, 3, z, f'mud_brick_stairs[facing={f}]')
    b.set(23, 3, 8, 'packed_mud')
    b.set(23, 4, 8, 'bellwardens:bell_mould')
    for x, z in ((20, 5), (26, 11), (26, 5)):
        b.set(x, 1, z, 'bellwardens:bell_mould' if z == 5 else 'clay')
    # Журавель над ямою.
    b.fill(28, 1, 8, 28, 8, 8, 'stripped_birch_log')
    b.fill(22, 8, 8, 28, 8, 8, 'stripped_birch_log[axis=x]')
    b.set(27, 7, 8, 'birch_stairs[facing=east,half=top]')
    b.fill(23, 6, 8, 23, 7, 8, 'chain')
    b.set(23, 5, 8, 'lightning_rod[facing=down]')
    # Рама з готовими дзвонами: кожен чекає на своє село.
    for x in (3, 7, 11):
        b.fill(x, 1, 16, x, 4, 16, 'birch_log')
        b.set(x, 5, 16, 'waxed_weathered_cut_copper_slab')
    b.fill(3, 4, 16, 11, 4, 16, 'stripped_birch_log[axis=x]')
    for x in (4, 6, 8, 10):
        b.set(x, 3, 16, 'bell[attachment=ceiling,facing=south]' if x != 6 else 'chain')
    b.set(6, 2, 16, 'bell[attachment=ceiling,facing=south]')
    b.set(5, 1, 16, 'birch_slab')
    b.set(9, 1, 16, 'bellwardens:bell_bronze_block')
    # Стіна прохань під власним дашком.
    for x in (18, 22):
        b.fill(x, 1, 16, x, 4, 16, 'birch_log')
    b.fill(19, 1, 16, 21, 1, 16, 'birch_planks')
    b.fill(19, 2, 16, 21, 3, 16, 'bellwardens:request_board[facing=south]')
    for x in range(17, 24):
        b.set(x, 5, 15, 'waxed_weathered_cut_copper_stairs[facing=south]')
        b.set(x, 5, 17, 'waxed_weathered_cut_copper_stairs[facing=north]')
        b.set(x, 5, 16, 'waxed_oxidized_cut_copper')
        b.set(x, 4, 16, 'stripped_birch_log[axis=x]')
    b.set(17, 4, 17, 'lantern[hanging=true]')
    b.set(23, 4, 17, 'lantern[hanging=true]')
    # Хатина Мокрини: побілені стіни й стоси вовни.
    b.fill(21, 0, 19, 29, 0, 25, 'birch_planks')
    b.clear(21, 1, 19, 29, 4, 25)
    b.walls(21, 1, 19, 29, 3, 25, ('calcite', 'calcite', 'calcite', 'diorite'))
    for x, z in ((21, 19), (29, 19), (21, 25), (29, 25)):
        b.fill(x, 1, z, x, 3, z, 'birch_log')
    b.fill(21, 4, 19, 29, 4, 19, 'stripped_birch_log[axis=x]')
    b.fill(21, 4, 25, 29, 4, 25, 'stripped_birch_log[axis=x]')
    b.gable(21, 29, 19, 25, 4, 'waxed_oxidized_cut_copper_stairs', 'waxed_oxidized_cut_copper')
    for i in range(4):
        for x in (21, 29):
            b.fill(x, 4 + i, 19 + i, x, 4 + i, 25 - i, 'birch_planks')
    b.set(21, 1, 22, 'birch_door[facing=east,half=lower,hinge=left]')
    b.set(21, 2, 22, 'birch_door[facing=east,half=upper,hinge=left]')
    for x in (24, 26):
        b.set(x, 2, 19, 'glass_pane[east=true,west=true]')
        b.set(x, 2, 25, 'glass_pane[east=true,west=true]')
        b.set(x, 1, 26, 'flowering_azalea')
    b.set(28, 1, 20, 'red_bed[facing=north,part=head]')
    b.set(28, 1, 21, 'red_bed[facing=north,part=foot]')
    b.set(28, 1, 24, 'loom[facing=north]')
    for x, y, z, color in ((25, 1, 24, 'white'), (26, 1, 24, 'red'), (25, 2, 24, 'orange'), (27, 1, 24, 'light_gray')):
        b.set(x, y, z, color + '_wool')
    b.barrel(22, 1, 24, 'hearth')
    b.set(23, 1, 20, 'crafting_table')
    b.set(24, 1, 20, 'potted_poppy')
    b.fill(24, 1, 22, 26, 1, 22, 'red_carpet')
    b.set(25, 3, 22, 'lantern[hanging=true]')
    # Стіл просто неба, де всі їдять разом.
    for x in range(11, 15):
        b.set(x, 1, 21, 'birch_slab[type=top]')
        b.set(x, 1, 20, 'birch_stairs[facing=south]')
        b.set(x, 1, 22, 'birch_stairs[facing=north]')
    b.set(12, 2, 21, 'lantern')
    b.set(13, 2, 21, 'flower_pot')
    b.set(8, 1, 22, 'campfire[lit=true]')
    for x, z in ((6, 22), (8, 24)):
        b.set(x, 1, z, 'stripped_birch_log[axis=x]')
    # Ворота з мідною перекладиною.
    for x in (14, 18):
        b.fill(x, 1, 27, x, 4, 27, 'birch_log')
        b.set(x, 5, 27, 'waxed_weathered_cut_copper_slab')
        b.set(x, 3, 28, 'lantern')
        b.set(x, 2, 28, 'birch_fence')
        b.set(x, 1, 28, 'birch_fence')
    b.fill(14, 4, 27, 18, 4, 27, 'stripped_birch_log[axis=x]')
    b.set(16, 3, 27, 'bell[attachment=ceiling,facing=south]')
    b.entity(12.5, 1, 7.5, 'odarka')
    b.entity(20.5, 1, 18.5, 'yukhym')
    b.entity(24.5, 1, 21.5, 'mokryna')
    b.save('foundry')


def cart_wheel(b, x, y, z):
    """Колесо: обід із люків довкола маточини."""
    b.set(x, y + 1, z, 'stripped_spruce_log[axis=z]')
    side = 'north' if z < 5 else 'south'
    for dx, dy in ((-1, 0), (1, 0), (-1, 1), (1, 1), (-1, 2), (1, 2), (0, 0), (0, 2)):
        b.set(x + dx, y + dy, z, f'spruce_trapdoor[facing={side},open=true,half=bottom]')


def bell_wagon():
    """Мандрівний дзвін: великий віз, що загруз на півдорозі, намет із вовни й вогнище."""
    b = Build(19, 11, 13)
    round_yard(b, 9, 6, 9.4, 6.4, 0, ('coarse_dirt', 'dirt_path', 'grass_block', 'coarse_dirt', 'podzol'), 9)
    b.fill(1, 0, 3, 17, 0, 3, ('mud', 'packed_mud', 'coarse_dirt'))
    b.fill(1, 0, 7, 17, 0, 7, ('mud', 'packed_mud', 'coarse_dirt'))
    # Поміст воза.
    b.fill(4, 2, 4, 12, 2, 6, 'spruce_slab[type=top]')
    b.fill(4, 2, 5, 12, 2, 5, 'stripped_spruce_log[axis=x]')
    for x in (5, 11):
        cart_wheel(b, x, 1, 3)
        cart_wheel(b, x, 1, 7)
        b.fill(x, 1, 4, x, 1, 6, 'stripped_spruce_log[axis=z]')
    for x in range(4, 13):
        if x not in (7, 8, 9):
            for z, f in ((4, 'south'), (6, 'north')):
                b.set(x, 3, z, f'spruce_trapdoor[facing={"north" if z == 4 else "south"},open=true,half=bottom]')
    # Голобля лежить на землі.
    b.fill(13, 1, 5, 16, 1, 5, 'stripped_spruce_log[axis=x]')
    b.fill(16, 1, 4, 16, 1, 6, 'spruce_fence[east=true,west=true]')
    # Рама з дзвоном посередині.
    for x in (7, 9):
        b.fill(x, 3, 5, x, 5, 5, 'birch_fence')
    b.fill(7, 6, 5, 9, 6, 5, 'stripped_birch_log[axis=x]')
    for z, f in ((4, 'south'), (6, 'north')):
        b.fill(6, 7, z, 10, 7, z, f'waxed_weathered_cut_copper_stairs[facing={f}]')
    b.fill(6, 8, 5, 10, 8, 5, 'waxed_oxidized_cut_copper_slab')
    b.fill(7, 7, 5, 9, 7, 5, 'stripped_birch_log[axis=x]')
    b.set(8, 5, 5, 'bell[attachment=ceiling,facing=north]')
    b.set(8, 3, 5, 'red_carpet')
    # Полотняний верх над задньою частиною.
    for x in (4, 5, 6):
        for z in (4, 6):
            b.fill(x, 4, z, x, 5, z, 'white_wool' if x != 5 else 'light_gray_wool')
        b.set(x, 6, 5, 'white_wool' if x != 5 else 'red_wool')
        b.set(x, 6, 4, 'birch_slab')
        b.set(x, 6, 6, 'birch_slab')
    b.barrel(4, 3, 5, 'wagon', 'east')
    b.set(5, 5, 5, 'lantern[hanging=true]')
    b.barrel(11, 3, 5, 'wagon')
    b.set(12, 3, 5, 'hay_block')
    b.set(10, 3, 5, 'decorated_pot')
    b.set(12, 4, 5, 'lantern')
    # Сходинка й місце біля вогню.
    b.set(9, 1, 7, 'spruce_stairs[facing=north]')
    b.set(9, 0, 10, 'gravel')
    b.set(9, 1, 10, 'campfire[lit=true]')
    b.set(7, 1, 10, 'stripped_spruce_log[axis=z]')
    b.set(11, 1, 10, 'spruce_stairs[facing=west]')
    b.set(13, 1, 9, 'bellwardens:request_board[facing=south]')
    b.set(14, 1, 9, 'hay_block[axis=x]')
    b.set(3, 1, 9, 'white_carpet')
    b.set(4, 1, 9, 'red_carpet')
    b.set(3, 1, 10, 'chest[facing=north]', {'id': 'minecraft:chest', 'LootTable': 'bellwardens:chests/wagon'})
    b.entity(10.5, 1, 9.5, 'sava')
    b.save('bell_wagon')


def waiting_house():
    """Хата, де чекають: стіл накрито на шістьох, а свічка на вікні давно згасла."""
    b = Build(17, 13, 15)
    round_yard(b, 8, 7, 8.4, 7.4, 0, ('grass_block', 'podzol', 'coarse_dirt', 'grass_block'), 11)
    b.fill(3, 0, 3, 13, 0, 11, 'spruce_planks')
    b.walls(3, 0, 3, 13, 0, 11, ('cobblestone', 'mossy_cobblestone', 'stone_bricks'))
    b.clear(4, 1, 4, 12, 9, 10)
    b.walls(3, 1, 3, 13, 1, 11, ('mossy_cobblestone', 'cobblestone'))
    b.walls(3, 2, 3, 13, 4, 11, ('stripped_spruce_log[axis=x]', 'stripped_spruce_log[axis=x]', 'spruce_planks'))
    b.fill(3, 2, 3, 3, 4, 11, ('stripped_spruce_log[axis=z]', 'spruce_planks', 'stripped_spruce_log[axis=z]'))
    b.fill(13, 2, 3, 13, 4, 11, ('stripped_spruce_log[axis=z]', 'spruce_planks', 'stripped_spruce_log[axis=z]'))
    for x, z in ((3, 3), (13, 3), (3, 11), (13, 11)):
        b.fill(x, 1, z, x, 5, z, 'spruce_log')
    # Стріха з сіна, подекуди продірявлена.
    for i in range(7):
        for x in (3, 13):
            b.fill(x, 5 + i, min(3 + i, 7), x, 5 + i, max(11 - i, 7), 'spruce_planks')
        for x in range(2, 15):
            for z in {2 + i, 12 - i}:
                hole = i in (2, 3) and x in (10, 11) and z > 7
                if not hole:
                    b.set(x, 5 + i, z, 'hay_block[axis=x]' if (x * 7 + i * 3) % 5 else 'moss_block')
    b.fill(3, 5, 3, 13, 5, 3, 'spruce_log[axis=x]')
    b.fill(3, 5, 11, 13, 5, 11, 'spruce_log[axis=x]')
    for x in (5, 8, 11):
        b.fill(x, 5, 4, x, 5, 10, 'stripped_spruce_log[axis=z]')
    # Двері й широке вікно зі свічкою.
    b.set(5, 1, 11, 'spruce_door[facing=north,half=lower,hinge=left,open=true]')
    b.set(5, 2, 11, 'spruce_door[facing=north,half=upper,hinge=left,open=true]')
    b.set(5, 0, 12, 'cobblestone_stairs[facing=north]')
    b.fill(9, 2, 11, 11, 3, 11, 'glass_pane[east=true,west=true]')
    b.set(10, 3, 11, 'air')
    for x in (8, 12):
        b.fill(x, 2, 12, x, 3, 12, f'spruce_trapdoor[facing=south,open=true]')
    b.fill(9, 1, 10, 11, 1, 10, 'spruce_slab[type=top]')
    b.set(10, 2, 10, 'bellwardens:window_candle')
    for z in (6, 7):
        b.set(3, 3, z, 'glass_pane[north=true,south=true]')
        b.set(13, 3, z, 'glass_pane[north=true,south=true]')
    # Стіл на шістьох. Одне місце порожнє: там чекають.
    for x in (7, 8, 9, 10):
        b.set(x, 1, 7, 'spruce_slab[type=top]')
    for x, z, f in ((7, 6, 'south'), (9, 6, 'south'), (10, 6, 'south'), (7, 8, 'north'), (9, 8, 'north')):
        b.set(x, 1, z, f'spruce_stairs[facing={f}]')
    b.set(11, 1, 8, 'spruce_stairs[facing=east]')
    b.set(7, 2, 7, 'flower_pot')
    b.set(8, 2, 7, 'candle[candles=2,lit=false]')
    b.set(9, 2, 7, 'cake[bites=3]')
    b.set(10, 2, 7, 'potted_dead_bush')
    # Піч, ліжко, скриня.
    b.fill(4, 1, 4, 6, 2, 5, 'bricks')
    b.set(5, 1, 5, 'furnace[facing=south]')
    b.set(5, 2, 5, 'mud_bricks')
    b.fill(5, 3, 4, 5, 12, 4, 'bricks')
    b.set(12, 1, 4, 'brown_bed[facing=north,part=head]')
    b.set(12, 1, 5, 'brown_bed[facing=north,part=foot]')
    b.barrel(11, 1, 4, 'waiting_house', 'south')
    b.set(9, 1, 4, 'bookshelf')
    b.set(9, 2, 4, 'cobweb')
    b.set(4, 4, 10, 'cobweb')
    b.set(12, 4, 9, 'cobweb')
    b.fill(7, 1, 9, 7, 1, 9, 'brown_carpet')
    b.set(4, 1, 8, 'barrel[facing=east]')
    b.set(4, 2, 8, 'lantern[hanging=false]')
    # Подвір'я: паркан, лава, ріпа, яку не викопали.
    for x in range(1, 16):
        if x not in (4, 5, 6, 11):
            b.set(x, 1, 14, 'spruce_fence[east=true,west=true]')
    b.set(2, 1, 13, 'spruce_fence')
    b.fill(8, 1, 13, 9, 1, 13, 'spruce_stairs[facing=north]')
    b.set(12, 1, 13, 'sweet_berry_bush[age=3]')
    b.set(14, 1, 12, 'sweet_berry_bush[age=2]')
    b.set(1, 1, 5, 'composter')
    b.save('waiting_house')


def word_well():
    """Криниця слів. Земля в цій коробці на четвертому шарі, нижче самий колодязь."""
    b = Build(11, 13, 11)
    g = 4
    round_yard(b, 5, 5, 5.4, 5.4, g, ('dirt_path', 'gravel', 'mossy_cobblestone', 'grass_block', 'coarse_dirt'), 12)
    b.fill(3, 0, 3, 7, g, 7, ('stone_bricks', 'mossy_stone_bricks', 'cracked_stone_bricks'))
    b.fill(4, 1, 4, 6, g, 6, 'water')
    # Цямрина: камінь, а по кутах мідні плити з насічками.
    b.walls(3, g + 1, 3, 7, g + 1, 7, ('stone_bricks', 'mossy_stone_bricks', 'calcite'))
    b.clear(4, g + 1, 4, 6, g + 1, 6)
    for x, z in ((3, 3), (7, 3), (3, 7), (7, 7)):
        b.set(x, g + 1, z, 'waxed_weathered_chiseled_copper')
        b.fill(x, g + 2, z, x, g + 4, z, 'stripped_birch_log')
    b.fill(3, g + 5, 3, 7, g + 5, 7, 'waxed_weathered_cut_copper_slab[type=top]')
    for x in range(2, 9):
        b.set(x, g + 5, 2, 'waxed_weathered_cut_copper_stairs[facing=south]')
        b.set(x, g + 5, 8, 'waxed_weathered_cut_copper_stairs[facing=north]')
    for z in range(3, 8):
        b.set(2, g + 5, z, 'waxed_weathered_cut_copper_stairs[facing=east]')
        b.set(8, g + 5, z, 'waxed_weathered_cut_copper_stairs[facing=west]')
    for x in range(3, 8):
        b.set(x, g + 6, 3, 'waxed_oxidized_cut_copper_stairs[facing=south]')
        b.set(x, g + 6, 7, 'waxed_oxidized_cut_copper_stairs[facing=north]')
    for z in range(4, 7):
        b.set(3, g + 6, z, 'waxed_oxidized_cut_copper_stairs[facing=east]')
        b.set(7, g + 6, z, 'waxed_oxidized_cut_copper_stairs[facing=west]')
    b.fill(4, g + 6, 4, 6, g + 6, 6, 'waxed_oxidized_cut_copper')
    b.set(5, g + 7, 5, 'lightning_rod[facing=up]')
    b.fill(5, g + 3, 5, 5, g + 4, 5, 'chain')
    b.set(5, g + 2, 5, 'bell[attachment=ceiling,facing=south]')
    b.set(5, g + 2, 7, 'bellwardens:word_bucket')
    # Лави довкола: тут сиділи й мовчали разом.
    b.fill(4, g + 1, 10, 6, g + 1, 10, 'birch_stairs[facing=south]')
    b.fill(1, g + 1, 4, 1, g + 1, 5, 'birch_stairs[facing=west]')
    b.set(9, g + 1, 5, 'potted_cornflower')
    b.set(9, g + 1, 4, 'mossy_cobblestone')
    b.barrel(9, g + 1, 6, 'word_well')
    b.set(2, g + 1, 9, 'lantern')
    b.set(8, g + 1, 2, 'azalea')
    b.save('word_well')


# --- Соляна Луна: хатинка над копальнею й кімнати, які гра складає щоразу по-іншому ---
def shell(w, h, d, wall=SALT, floor=FLOOR):
    """Кімната з товстими стінами: порожнина всередині, соляна долівка."""
    b = Build(w, h, d)
    b.fill(0, 0, 0, w - 1, h - 1, d - 1, wall)
    b.fill(1, 0, 1, w - 2, 0, d - 2, floor)
    b.clear(1, 1, 1, w - 2, h - 2, d - 2)
    return b


def door(b, side, pool, name='door', final='bellwardens:salt_bricks'):
    """Прохід 3×3 посередині стіни. Стиковий блок ховається в порозі."""
    w, _, d = b.size
    mid = (w if side in ('north', 'south') else d) // 2
    for off in (-1, 0, 1):
        for y in (1, 2, 3):
            x, z = {'north': (mid + off, 0), 'south': (mid + off, d - 1), 'west': (0, mid + off), 'east': (w - 1, mid + off)}[side]
            b.set(x, y, z, 'air')
    x, z = {'north': (mid, 0), 'south': (mid, d - 1), 'west': (0, mid), 'east': (w - 1, mid)}[side]
    b.jigsaw(x, 0, z, side, name, pool, final)


def crystals(b, count):
    """Соляні друзи по кутках і стелі."""
    w, h, d = b.size
    for _ in range(count):
        x, z = int(rng.integers(1, w - 1)), int(rng.integers(1, d - 1))
        if rng.random() < 0.5 and b.blocks.get((x, h - 2, z)) == 'minecraft:air':
            b.set(x, h - 2, z, ('bellwardens:salt_block', LAMP, 'amethyst_cluster[facing=down]'))
        elif min(x, w - 1 - x) < 2 and min(z, d - 1 - z) < 3 and b.blocks.get((x, 1, z)) == 'minecraft:air':
            b.set(x, 1, z, ('bellwardens:salt_block', 'calcite', 'diorite_slab', 'amethyst_cluster[facing=up]'))


def salt_hut():
    """Надшахтна хатинка й гвинтові сходи на вісімнадцять блоків униз."""
    g = 18
    b = Build(13, 28, 13)
    b.fill(2, 0, 2, 10, g, 10, ROUGH)
    # Шахта сходів: стовп посередині, сходинки довкола.
    b.clear(4, 1, 4, 8, g, 8)
    b.fill(5, 0, 5, 7, g - 1, 7, SALT)
    ring = [(4, z) for z in range(4, 8)] + [(x, 8) for x in range(4, 8)] + [(8, z) for z in range(8, 4, -1)] + [(x, 4) for x in range(8, 4, -1)]
    level, at = 1, 0
    # Від дна вгору: на кутах сходовий майданчик, на прямих сходинка.
    toward = {0: 'south', 1: 'east', 2: 'north', 3: 'west'}
    while level < g:
        x, z = ring[at % 16]
        side = at % 16 // 4
        corner = at % 4 == 0
        if corner:
            b.set(x, level - 1, z, 'bellwardens:salt_bricks')
        else:
            b.set(x, level, z, f'polished_diorite_stairs[facing={toward[side]},half=bottom]')
            b.set(x, level - 1, z, 'bellwardens:salt_bricks')
            level += 1
        at += 1
    for y in (4, 9, 14):
        for x, z in ((6, 5), (6, 7), (5, 6), (7, 6)):
            b.set(x, y, z, LAMP)
    # Нижній майданчик із виходом на північ.
    b.fill(3, 1, 0, 9, 5, 3, SALT)
    b.fill(3, 0, 0, 9, 0, 3, FLOOR)
    b.clear(5, 1, 0, 7, 3, 3)
    b.jigsaw(6, 0, 0, 'north', 'door', 'salt_echo/crossroads', 'bellwardens:salt_bricks')
    # Хатинка.
    b.fill(1, g, 1, 11, g, 11, ('cobblestone', 'diorite', 'cobblestone'))
    b.clear(4, g, 4, 8, g, 8)
    b.fill(5, g, 5, 7, g, 7, 'bellwardens:salt_bricks')
    # Остання сходинка врівень із підлогою, над рештою нижчих лишається отвір.
    for i in range(at + 1, at + 11):
        b.set(ring[i % 16][0], g, ring[i % 16][1], 'spruce_planks')
    x, z = ring[at % 16]
    b.set(x, g, z, f'polished_diorite_stairs[facing={toward[at % 16 // 4]},half=bottom]')
    b.clear(1, g + 1, 1, 11, g + 8, 11)
    b.walls(1, g + 1, 1, 11, g + 1, 11, ('cobblestone', 'diorite'))
    b.walls(1, g + 2, 1, 11, g + 4, 11, 'spruce_planks')
    for x, z in ((1, 1), (11, 1), (1, 11), (11, 11)):
        b.fill(x, g + 1, z, x, g + 5, z, 'stripped_spruce_log')
    b.gable(1, 11, 1, 11, g + 5, 'diorite_stairs', 'diorite', 'z', 0)
    for i in range(1, 6):
        for z in (1, 11):
            b.fill(1 + i, g + 5 + i, z, 11 - i, g + 5 + i, z, 'spruce_planks')
    b.fill(1, g + 5, 1, 1, g + 5, 11, 'diorite_stairs[facing=east]')
    b.fill(11, g + 5, 1, 11, g + 5, 11, 'diorite_stairs[facing=west]')
    b.clear(5, g + 1, 11, 7, g + 3, 11)
    b.set(4, g + 3, 12, 'lantern')
    b.fill(4, g + 1, 12, 4, g + 2, 12, 'spruce_fence')
    b.fill(3, g, 12, 9, g, 12, ('gravel', 'cobblestone'))
    for z in (5, 7):
        for x in (1, 11):
            b.set(x, g + 3, z, 'glass_pane[north=true,south=true]')
    b.set(2, g + 1, 2, 'bellwardens:salt_block')
    b.set(3, g + 1, 2, 'bellwardens:salt_block')
    b.set(2, g + 2, 2, 'bellwardens:salt_block')
    b.barrel(10, g + 1, 2, 'salt_store', 'south')
    b.set(10, g + 1, 3, 'crafting_table')
    b.set(2, g + 1, 10, 'cauldron')
    b.set(10, g + 1, 10, LAMP)
    b.set(6, g + 6, 6, 'chain')
    b.set(6, g + 5, 6, 'lantern[hanging=true]')
    b.save('salt_echo/hut')


def crossroads():
    """Перехрестя: соляний стовп, вогники й Гнат, що чекає на стук."""
    b = shell(17, 9, 17)
    b.fill(7, 1, 7, 9, 7, 9, SALT)
    for y in (2, 5):
        for x, z in ((8, 7), (8, 9), (7, 8), (9, 8)):
            b.set(x, y, z, LAMP)
    for x, z in ((3, 3), (13, 3), (3, 13), (13, 13)):
        b.fill(x, 1, z, x, 7, z, 'stripped_spruce_log')
        b.set(x, 4, z, LAMP)
    b.fill(3, 7, 3, 13, 7, 3, 'stripped_spruce_log[axis=x]')
    b.fill(3, 7, 13, 13, 7, 13, 'stripped_spruce_log[axis=x]')
    # Гнатів куток.
    b.set(2, 1, 11, 'campfire[lit=true]')
    b.set(1, 1, 13, 'white_bed[facing=west,part=head]')
    b.set(2, 1, 13, 'white_bed[facing=west,part=foot]')
    b.barrel(1, 1, 14, 'salt_store', 'east')
    b.set(1, 1, 12, 'crafting_table')
    b.set(4, 1, 11, 'spruce_stairs[facing=east]')
    crystals(b, 30)
    door(b, 'south', 'minecraft:empty')
    door(b, 'north', 'salt_echo/vault')
    door(b, 'east', 'salt_echo/rooms')
    door(b, 'west', 'salt_echo/rooms')
    b.entity(4.5, 1, 9.5, 'hnat')
    b.save('salt_echo/crossroads')


def gallery():
    """Штольня: кріплення, вагонетка солі, далі ще кімнати."""
    b = shell(9, 7, 17, ROUGH)
    for z in (3, 8, 13):
        for x in (1, 7):
            b.fill(x, 1, z, x, 4, z, 'spruce_fence')
        b.fill(1, 5, z, 7, 5, z, 'stripped_spruce_log[axis=x]')
        b.set(4, 4, z, 'lantern[hanging=true]')
    b.fill(2, 1, 2, 2, 1, 14, 'rail[shape=north_south]')
    b.barrel(6, 1, 6, 'salt_store', 'west')
    b.set(6, 1, 5, 'bellwardens:salt_block')
    b.set(6, 2, 5, 'bellwardens:salt_block')
    b.set(6, 1, 11, 'decorated_pot')
    crystals(b, 14)
    door(b, 'south', 'minecraft:empty')
    door(b, 'north', 'salt_echo/ends')
    b.entity(4.5, 1, 10.5, 'mitten')
    b.save('salt_echo/gallery')


def bunkroom():
    """Комора солярів: ліжка застелено, ніхто не повернувся."""
    b = shell(13, 7, 13)
    for z in (2, 5, 9):
        b.set(1, 1, z, 'white_bed[facing=west,part=head]')
        b.set(2, 1, z, 'white_bed[facing=west,part=foot]')
        b.set(1, 2, z + 1, 'candle[candles=1,lit=true]') if z == 5 else None
        b.set(1, 1, z + 1, 'spruce_planks')
    b.fill(9, 1, 5, 9, 1, 8, 'spruce_slab[type=top]')
    for z in (5, 7):
        b.set(8, 1, z, 'spruce_stairs[facing=east]')
        b.set(10, 1, z + 1, 'spruce_stairs[facing=west]')
    b.set(9, 2, 6, 'lantern')
    b.barrel(11, 1, 1, 'salt_store', 'south')
    b.barrel(11, 1, 11, 'salt_vault', 'north')
    b.set(1, 1, 1, LAMP)
    b.set(11, 5, 11, LAMP)
    crystals(b, 18)
    door(b, 'south', 'minecraft:empty')
    b.entity(6.5, 1, 4.5, 'key')
    b.entity(5.5, 1, 8.5, 'inkwell')
    b.save('salt_echo/bunkroom')


def brine():
    """Ропа: тихе озеро, у якому відбиваються вогники."""
    b = shell(17, 10, 17, ROUGH)
    for x in range(1, 16):
        for z in range(1, 16):
            far = math.hypot(x - 8, z - 7) + 0.6 * math.sin(x * 1.3 + z)
            if far < 5:
                b.set(x, 0, z, 'water')
            if far > 6.6 and z < 14:
                b.fill(x, 1, z, x, int(min(8, (far - 6) * 2.4)), z, ROUGH)
    # Під озером лишається дно, тому кімнату піднято на шар.
    lifted = Build(17, 11, 17)
    lifted.fill(0, 0, 0, 16, 0, 16, SALT)
    for (x, y, z), state in b.blocks.items():
        lifted.set(x, y + 1, z, state)
    b = lifted
    b.fill(7, 2, 6, 9, 2, 8, 'bellwardens:salt_block')
    b.set(8, 3, 7, 'bell[attachment=floor,facing=south]')
    for x, z in ((4, 11), (12, 11), (8, 3)):
        b.set(x, 2, z, LAMP)
    b.clear(7, 2, 14, 9, 4, 15)
    b.barrel(12, 2, 12, 'salt_vault', 'north')
    mid = 8
    for off in (-1, 0, 1):
        for y in (2, 3, 4):
            b.set(mid + off, y, 16, 'air')
    b.jigsaw(mid, 1, 16, 'south', 'door', 'minecraft:empty', 'bellwardens:salt_bricks')
    b.entity(8.5, 3.5, 10.5, 'kite')
    b.save('salt_echo/brine')


def vault():
    """Зала луни: відлунник перед соляною плівкою, а за нею те, що соляри ховали від тиші."""
    b = shell(19, 11, 25)
    for z in (4, 9):
        for x in (3, 15):
            b.fill(x, 1, z, x, 9, z, SALT)
            b.set(x, 3, z, LAMP)
            b.set(x, 7, z, LAMP)
    for x in (1, 17):
        for z in (15, 20):
            b.set(x, 4, z, LAMP)
    # Перегородка з плівкою.
    b.fill(1, 1, 12, 17, 9, 12, SALT)
    b.fill(7, 1, 12, 11, 5, 12, 'bellwardens:salt_seal')
    b.set(7, 5, 12, 'bellwardens:salt_bricks')
    b.set(11, 5, 12, 'bellwardens:salt_bricks')
    # Відлунник на підвищенні.
    b.fill(8, 0, 16, 10, 0, 18, 'polished_diorite')
    b.set(9, 1, 17, 'chiseled_quartz_block')
    b.set(9, 2, 17, 'bellwardens:echo_stone')
    for x, z in ((8, 16), (10, 16), (8, 18), (10, 18)):
        b.set(x, 1, z, 'diorite_slab')
    # Схованка: дзвін на підвищенні, бочки й лампи.
    b.fill(6, 1, 4, 12, 1, 8, 'polished_diorite')
    b.fill(7, 2, 5, 11, 2, 7, 'bellwardens:salt_bricks')
    b.set(9, 3, 6, 'bellwardens:bell_bronze_block')
    b.set(9, 4, 6, 'bell[attachment=floor,facing=south]')
    for x in (7, 11):
        b.set(x, 3, 6, LAMP)
    b.barrel(6, 2, 4, 'salt_vault')
    b.barrel(12, 2, 4, 'salt_vault')
    b.barrel(9, 3, 5, 'salt_treasure', 'south')
    for x in (6, 12):
        b.set(x, 1, 9, 'diorite_stairs[facing=north]')
    b.fill(7, 1, 9, 11, 1, 9, 'diorite_stairs[facing=north]')
    crystals(b, 40)
    door(b, 'south', 'minecraft:empty')
    b.entity(4.5, 1, 20.5, 'match')
    b.entity(14.5, 1, 15.5, 'mitten')
    b.save('salt_echo/vault')


for build in (foundry, bell_wagon, waiting_house, word_well, salt_hut, crossroads, gallery, bunkroom, brine, vault):
    build()


# --- Правила: з чого складається споруда, де стоїть і як часто трапляється ---
def data(name, value):
    file = OUT + name
    os.makedirs(os.path.dirname(file), exist_ok=True)
    json.dump(value, open(file, 'w'), indent=2)


def pool(name, *pieces, fallback='minecraft:empty'):
    data(f'bellwardens/worldgen/template_pool/{name}.json', {'fallback': fallback, 'elements': [{'weight': weight, 'element': {
        'element_type': 'minecraft:single_pool_element', 'location': f'bellwardens:{piece}', 'projection': 'rigid', 'processors': 'minecraft:empty'}} for piece, weight in pieces]})


PLAINS = ['minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:meadow', 'minecraft:savanna']
WOODS = ['minecraft:forest', 'minecraft:flower_forest', 'minecraft:birch_forest', 'minecraft:old_growth_birch_forest', 'minecraft:taiga', 'minecraft:snowy_taiga', 'minecraft:old_growth_spruce_taiga', 'minecraft:old_growth_pine_taiga', 'minecraft:dark_forest']
HILLS = ['minecraft:windswept_hills', 'minecraft:windswept_forest', 'minecraft:windswept_gravelly_hills', 'minecraft:savanna_plateau', 'minecraft:grove', 'minecraft:stony_peaks']
COLD = ['minecraft:snowy_plains', 'minecraft:snowy_slopes']
DRY = ['minecraft:desert', 'minecraft:badlands', 'minecraft:wooded_badlands']
PLACES = {  # назва: (біоми, крок, найменша відстань, вирівнювання землі, висота відносно поверхні, глибина складання)
    'foundry': (PLAINS + WOODS[:4], 40, 16, 'beard_thin', 0, 1),
    'bell_wagon': (PLAINS + WOODS[:6] + COLD + DRY[:1], 28, 10, 'beard_thin', 0, 1),
    'waiting_house': (WOODS + PLAINS[2:3] + HILLS[1:2], 22, 8, 'beard_thin', 0, 1),
    'word_well': (PLAINS + WOODS + COLD + HILLS[:2], 18, 6, 'none', -4, 1),
    'salt_echo': (PLAINS + HILLS + COLD + DRY + WOODS[4:6], 34, 14, 'none', -18, 4),
}
for i, (name, (biomes, spacing, separation, beard, height, depth)) in enumerate(PLACES.items()):
    start = 'salt_echo/hut' if name == 'salt_echo' else name
    pool(start, (start, 1))
    data(f'bellwardens/tags/worldgen/biome/has_structure/{name}.json', {'values': biomes})
    data(f'bellwardens/tags/worldgen/structure/{name}.json', {'values': [f'bellwardens:{name}']})
    data(f'bellwardens/worldgen/structure/{name}.json', {
        'type': 'minecraft:jigsaw', 'biomes': f'#bellwardens:has_structure/{name}', 'step': 'surface_structures', 'spawn_overrides': {}, 'terrain_adaptation': beard,
        'start_pool': f'bellwardens:{start}', 'size': depth, 'start_height': {'absolute': height}, 'project_start_to_heightmap': 'WORLD_SURFACE_WG',
        'max_distance_from_center': 80, 'use_expansion_hack': False})
    data(f'bellwardens/worldgen/structure_set/{name}.json', {'structures': [{'structure': f'bellwardens:{name}', 'weight': 1}],
                                                            'placement': {'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': separation, 'salt': 120412 + 7919 * i}})
pool('salt_echo/crossroads', ('salt_echo/crossroads', 1))
pool('salt_echo/vault', ('salt_echo/vault', 1))
pool('salt_echo/ends', ('salt_echo/bunkroom', 1), ('salt_echo/brine', 1))
pool('salt_echo/rooms', ('salt_echo/gallery', 3), ('salt_echo/bunkroom', 1), ('salt_echo/brine', 1))


# --- Здобич: (предмет, вага, від, до) ---
def loot(name, rolls, *items, sure=()):
    entry = lambda item, weight, low, high: {'type': 'minecraft:item', 'name': item if ':' in item else 'minecraft:' + item, 'weight': weight,
                                            'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]}
    pools = [{'rolls': {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]}, 'entries': [entry(*each) for each in items]}]
    pools += [{'rolls': 1, 'entries': [entry(*each)]} for each in sure]
    data(f'bellwardens/loot_table/{name}.json', {'type': 'minecraft:chest', 'pools': pools})


B = 'bellwardens:'
REMINDERS = [(B + f'reminder_{boss}', 1, 1, 1) for boss in ('field_watch', 'fair', 'classroom', 'switchman')]
loot('chests/foundry', (4, 6), ('copper_ingot', 6, 3, 9), ('coal', 5, 3, 8), (B + 'raw_chime', 4, 1, 3), ('clay_ball', 4, 4, 10), ('iron_ingot', 3, 1, 4), (B + 'bell_bronze_ingot', 2, 1, 2), ('bread', 3, 1, 3))
loot('chests/hearth', (3, 5), ('white_wool', 5, 1, 3), ('string', 5, 2, 6), (B + 'quiet_yarn', 3, 1, 2), ('honey_bottle', 3, 1, 2), ('bread', 4, 1, 4), ('apple', 3, 1, 3))
loot('chests/wagon', (3, 5), ('bread', 5, 1, 4), ('carrot', 4, 2, 6), ('torch', 4, 4, 10), ('emerald', 3, 1, 3), (B + 'raw_chime', 3, 1, 2), (B + 'quiet_yarn', 2, 1, 2), ('lead', 2, 1, 1), ('map', 2, 1, 1))
loot('chests/waiting_house', (4, 6), ('candle', 5, 1, 4), ('paper', 5, 1, 4), ('string', 4, 1, 4), ('bread', 4, 1, 2), ('emerald', 3, 1, 4), (B + 'raw_chime', 3, 1, 2), ('book', 3, 1, 2), ('name_tag', 1, 1, 1))
loot('chests/word_well', (2, 4), (B + 'raw_chime', 5, 1, 2), ('paper', 4, 1, 3), ('emerald', 3, 1, 3), ('glow_berries', 3, 1, 4), ('lily_of_the_valley', 2, 1, 2), sure=[(B + 'raw_chime', 1, 1, 1)])
loot('chests/salt_store', (3, 5), (B + 'salt_block', 5, 2, 6), ('torch', 5, 3, 9), ('bread', 4, 1, 3), ('coal', 4, 2, 6), ('iron_ingot', 3, 1, 3), ('raw_copper', 3, 2, 6), (B + 'raw_chime', 2, 1, 2))
loot('chests/salt_vault', (3, 5), (B + 'raw_chime', 5, 1, 3), ('emerald', 4, 2, 5), ('amethyst_shard', 4, 2, 6), ('gold_ingot', 3, 1, 4), (B + 'bell_bronze_ingot', 3, 1, 3), (B + 'quiet_yarn', 2, 1, 2), ('diamond', 1, 1, 2))
loot('chests/salt_treasure', (1, 1), *REMINDERS, sure=[(B + 'bell_bronze_ingot', 1, 4, 8), ('diamond', 1, 2, 4), ('emerald', 1, 6, 12)])
loot('gameplay/waiting_gift', (2, 3), ('emerald', 4, 2, 5), (B + 'raw_chime', 4, 2, 4), (B + 'bell_bronze_ingot', 3, 1, 3), ('golden_apple', 2, 1, 1), ('book', 2, 1, 2), *REMINDERS[:3])
