"""Створює кам'яний майданчик 17x7x17 для перевірок здібностей. Запуск з кореня: python3 tools/generate_test_arena.py"""
import gzip
import struct

SIZE = (17, 7, 17)


def text(value):
    data = value.encode()
    return struct.pack('>H', len(data)) + data


def int_list(name, values):
    return b'\x09' + text(name) + b'\x03' + struct.pack('>i', len(values)) + b''.join(struct.pack('>i', v) for v in values)


def compounds(name, items):
    return b'\x09' + text(name) + b'\x0a' + struct.pack('>i', len(items)) + b''.join(item + b'\0' for item in items)


blocks = [int_list('pos', (x, 0, z)) + b'\x03' + text('state') + struct.pack('>i', 0) for x in range(SIZE[0]) for z in range(SIZE[2])]
palette = [b'\x08' + text('Name') + text('minecraft:stone')]
root = (b'\x0a' + text('') + b'\x03' + text('DataVersion') + struct.pack('>i', 3955) + int_list('size', SIZE)
        + compounds('blocks', blocks) + compounds('entities', []) + compounds('palette', palette) + b'\0')
with gzip.open('src/gametest/resources/data/bellwardens/structure/arena.nbt', 'wb') as file:
    file.write(root)
