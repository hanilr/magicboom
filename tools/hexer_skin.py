"""The hexer's skin on the pillager's 64x64 layout: a near-black robe and hood, a grey face, violet eyes and runes."""
import os
import random
import struct
import zlib

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom', 'textures', 'entity')
ROBE, HOOD, TRIM, SKIN, DARK, GLOW = (28, 20, 38), (18, 12, 26), (92, 40, 128), (92, 96, 104), (8, 5, 12), (214, 110, 255)
rng = random.Random(11)
skin = [[(0, 0, 0, 0)] * 64 for _ in range(64)]
eyes = [[(0, 0, 0, 0)] * 64 for _ in range(64)]


def paint(x, y, w, h, color, noise=5):
    for j in range(y, y + h):
        for i in range(x, x + w):
            n = rng.randint(-noise, noise)
            skin[j][i] = tuple(max(0, min(255, c + n)) for c in color) + (255,)


def box(u, v, w, h, d, color):
    paint(u + d, v, w * 2, d, color)
    paint(u, v + d, 2 * (w + d), h, color)


box(0, 0, 8, 10, 8, SKIN)            # head
box(24, 0, 2, 4, 2, (78, 80, 90))    # nose
box(32, 0, 8, 12, 8, HOOD)           # hood
for j in range(11, 19):              # the hood's opening, in the front face
    for i in range(41, 47):
        skin[j][i] = (0, 0, 0, 0)
paint(40, 19, 8, 1, TRIM)
box(16, 20, 8, 12, 6, ROBE)          # body
box(0, 38, 8, 20, 6, ROBE)           # long coat
box(44, 22, 4, 8, 4, ROBE)           # crossed arms
box(40, 38, 8, 4, 4, ROBE)
box(40, 46, 4, 12, 4, ROBE)          # free arms
paint(40, 59, 16, 3, SKIN)           # hands
box(0, 22, 4, 12, 4, DARK)           # legs
paint(0, 55, 28, 3, TRIM)            # coat hem
for x in (9, 10):                    # a rune seam down the coat and a sash
    paint(x, 45, 1, 10, TRIM)
paint(0, 52, 28, 1, DARK)
for x, y in ((9, 47), (10, 50), (22, 29), (23, 28), (24, 29)):
    skin[y][x] = GLOW + (255,)
paint(9, 12, 6, 1, DARK)             # brow
for x in (9, 10, 13, 14):            # eyes
    skin[13][x] = GLOW + (255,)
    eyes[13][x] = GLOW + (255,)


def save(name, pixels):
    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))
    rows = b''.join(bytes(1) + bytes(c for p in row for c in p) for row in pixels)
    with open(os.path.join(OUT, name), 'wb') as f:
        f.write(bytes((137, 80, 78, 71, 13, 10, 26, 10)) + chunk(b'IHDR', struct.pack('>IIBBBBB', 64, 64, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(rows)) + chunk(b'IEND', b''))


save('hexer.png', skin)
save('hexer_eyes.png', eyes)
