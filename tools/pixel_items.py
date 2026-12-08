"""Item icons and worn uniforms in a detailed vanilla Minecraft style (owner decisions, 2026-12-08: the
smooth 64x64 art did not fit the game; then "more detail"). Icons are 32x32, armor layers 64x32: hard
pixels, five shades per material, an outline in the material's own colour, light from the top left.
Standard library only.

    python tools/pixel_items.py

This is the only tool that should write these files; the older *_assets.py tools and art64_items.py
hold earlier art and would overwrite it.
"""
import colorsys
import math
import os
import random
import struct
import zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom', 'textures')
N = 32


def png(path, w, h, px):
    rows = b''.join(b'\x00' + b''.join(bytes(px.get((x, y), (0, 0, 0, 0))) for x in range(w)) for y in range(h))

    def chunk(kind, data):
        return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data) & 0xFFFFFFFF)

    with open(os.path.join(ROOT, path), 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(rows, 9)) + chunk(b'IEND', b''))


def ramp(base):
    """Five shades, outline to highlight; shadows lean to blue and gain colour, lights wash out."""
    r, g, b = (int(base[i:i + 2], 16) / 255 for i in (0, 2, 4))
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    out = []
    for dl, ds, dh in ((0.32, 1.1, 1.0), (0.66, 1.1, 0.5), (1.0, 1.0, 0.0), (1.26, 0.95, -0.2), (1.62, 0.9, -0.4)):
        light = l * dl if dl <= 1 else l + (1 - l) * (dl - 1)
        toward = 0.66 if dh > 0 else 0.14
        hue = h + ((toward - h + 0.5) % 1 - 0.5) * abs(dh) * 0.12
        c = colorsys.hls_to_rgb(hue % 1, min(light, 0.97), min(s * ds, 1))
        out.append(tuple(round(v * 255) for v in c) + (255,))
    return out


# --- Shapes: sets of pixels ------------------------------------------------------------------------

def where(test):
    return {(x, y) for y in range(N) for x in range(N) if test(x + 0.5, y + 0.5)}


def disc(cx, cy, r, ry=None):
    ry = ry or r
    return where(lambda x, y: ((x - cx) / r) ** 2 + ((y - cy) / ry) ** 2 <= 1)


def poly(*pts):
    pts = list(pts)

    def inside(x, y):
        hit = False
        for (ax, ay), (bx, by) in zip(pts, pts[1:] + pts[:1]):
            if (ay > y) != (by > y) and x < ax + (y - ay) / (by - ay) * (bx - ax):
                hit = not hit
        return hit
    return where(inside)


def line(a, b, w=1.0, w2=None):
    """A stroke from a to b, w wide at a and w2 wide at b."""
    (ax, ay), (bx, by) = a, b
    dx, dy = bx - ax, by - ay
    w2 = w if w2 is None else w2

    def inside(x, y):
        t = max(0.0, min(1.0, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy or 1)))
        return math.hypot(x - ax - t * dx, y - ay - t * dy) <= (w + (w2 - w) * t) / 2 + 0.2
    return where(inside)


def path(pts, w):
    return set().union(*(line(a, b, w) for a, b in zip(pts, pts[1:])))


class Icon:
    def __init__(self, name):
        self.px, self.rng = {}, random.Random(name)

    def part(self, mask, base, grain=0.0, flat=None):
        """Paints a shape: outline, a lit top-left rim, a shaded bottom-right rim and a diagonal fall of light."""
        c = ramp(base)
        if not mask:
            return mask
        if flat is not None:
            self.px.update({p: c[flat] for p in mask})
            return mask
        lo = min(x + y for x, y in mask)
        span = max(1, max(x + y for x, y in mask) - lo)
        for x, y in sorted(mask):
            def out(dx, dy):
                return (x + dx, y + dy) not in mask
            if out(1, 0) or out(0, 1):
                i = 0
            elif out(-1, 0) or out(0, -1):
                i = 1
            elif out(-2, 0) or out(0, -2) or out(-1, -1):
                i = 4 if (x + y - lo) / span < 0.35 else 3
            elif out(2, 0) or out(0, 2) or out(1, 1):
                i = 1
            else:
                t = (x + y - lo) / span + ((x + y) % 2) * 0.06  # dithered band edges
                i = 3 if t < 0.36 else 2 if t < 0.74 else 1
                if grain and self.rng.random() < grain:
                    i = max(1, min(3, i + self.rng.choice((-1, 1))))
            self.px[(x, y)] = c[i]
        return mask

    def dots(self, pts, base, i):
        c = ramp(base)
        self.px.update({p: c[i] for p in pts if 0 <= p[0] < N and 0 <= p[1] < N})

    def spark(self, x, y, base):
        self.dots([(x, y)], base, 4)
        self.dots([(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)], base, 3)

    def gem(self, cx, cy, r, base):
        self.part(disc(cx, cy, r), base)
        self.px[(int(cx - r * 0.4), int(cy - r * 0.4))] = (255, 255, 255, 255)

    def save(self, name, folder='item'):
        png(f'{folder}/{name}.png', N, N, self.px)


SCHOOLS = {  # cloth, trim, gem
    'arcanum': ('7b3fa0', 'e8b923', 'c79bff'),
    'ignis': ('a82a24', 'e8902a', 'ff8a2a'),
    'terra': ('3d7a34', '8a6233', '7ee05a'),
    'aer': ('d9b441', '8493a8', 'dff2ff'),
    'lumen': ('e6e2d2', 'e0b23c', 'ffe45c'),
    'umbra': ('3a3450', '7a55b0', '58d8cc'),
}


def emblem(i, school, cx, cy, base, k=1.0):
    """The school's sign, about 9k pixels across."""
    def p(x, y):
        return cx + x * k, cy + y * k
    if school == 'arcanum':
        m = poly(p(0, -5), p(1.4, -1.4), p(5, 0), p(1.4, 1.4), p(0, 5), p(-1.4, 1.4), p(-5, 0), p(-1.4, -1.4))
    elif school == 'ignis':
        m = poly(p(0.5, -5), p(3.5, -0.5), p(3, 3), p(0, 5), p(-3, 3), p(-3.5, 0), p(-1.5, -1.5), p(-1, -0.5))
    elif school == 'terra':
        m = poly(p(0, -5), p(3.5, -1.5), p(3, 2), p(0, 4), p(-3, 2), p(-3.5, -1.5)) | line(p(0, 2), p(0, 5), 1.0)
    elif school == 'aer':
        m = path([p(-4.5, -2), p(2, -2.5), p(3, -4), p(1, -4.5)], 1.0) | path([p(-4, 0.8), p(4, 0.5), p(4.5, 2.5), p(2.5, 3)], 1.0) | line(p(-3, 3.5), p(0, 3.5), 1.0)
    elif school == 'lumen':
        m = disc(cx, cy, 2.6 * k) | set().union(*(line(p(0, 0), p(5 * math.cos(a), 5 * math.sin(a)), 0.8) for a in (n * math.pi / 4 for n in range(8))))
    else:
        m = disc(cx, cy, 4.5 * k) - disc(cx + 2.4 * k, cy - 1.4 * k, 3.8 * k)
    i.dots([(x + 1, y + 1) for x, y in m], base, 0)
    i.dots(m, base, 3)
    i.dots([q for q in m if (q[0] - 1, q[1]) not in m or (q[0], q[1] - 1) not in m], base, 4)


# --- Icons ------------------------------------------------------------------------------------------

def crystal(school, base):
    i = Icon(school)
    for pts in (((6, 17), (10, 15), (13, 20), (12, 28), (8, 27)), ((21, 14), (26, 17), (24, 27), (19, 28), (19, 19))):
        i.part(poly(*pts), base)
    body = i.part(poly((16, 2), (22, 8), (21, 26), (16, 30), (11, 26), (10, 8)), base)
    i.part(poly((11, 9), (15, 11), (15, 28), (12, 25)) & body, base, flat=3)
    i.part(poly((17, 11), (21, 9), (20, 25), (17, 28)) & body, base, flat=1)
    i.part(poly((16, 3), (21, 8), (16, 10), (11, 8)), base, flat=3)
    i.dots(line((16, 10), (16, 29), 0.6) & body, base, 4)
    i.dots([(13, 11), (13, 12), (13, 13), (14, 7), (15, 6)], base, 4)
    i.spark(25, 7, base)
    i.spark(6, 10, base)
    i.save(f'{school}_crystal')


def medallion(school, metal, gem):
    i = Icon(school)
    i.part(disc(16, 5, 4.5) - disc(16, 5, 2.0), metal)
    i.part(disc(16, 19, 12), metal, grain=0.08)
    for n in range(12):
        a = n * math.pi / 6
        i.dots([(int(16 + 10 * math.cos(a)), int(19 + 10 * math.sin(a)))], metal, 4)
        i.dots([(int(16 + 10 * math.cos(a)) + 1, int(19 + 10 * math.sin(a)) + 1)], metal, 0)
    dark = {'lumen': '8a6a20', 'aer': '3c6488', 'umbra': '241c3c', 'ignis': '5a1414', 'terra': '1c4424', 'arcanum': '34185a'}[school]
    i.part(disc(16, 19, 8.2), dark)
    emblem(i, school, 16, 19, gem, 1.25)
    i.save(f'artifact_{school}')


def key(school, metal, gem):
    i = Icon(school)
    i.part(line((17, 15), (5, 27), 3.6), metal)
    for a, b in (((6, 25), (11, 30)), ((10, 21), (14, 25))):
        i.part(line(a, b, 3.0), metal)
    i.part(line((16, 13), (19, 16), 4.4), metal)
    i.part(disc(22, 10, 8) - disc(22, 10, 3.4), metal, grain=0.06)
    for x, y in ((22, 2.5), (29.5, 10), (27.5, 4.5)):
        i.part(disc(x, y, 2.0), metal)
    i.gem(22, 10, 3.6, gem)
    i.save(f'school_key_{school}')


def branch(name, leaf, bloom):
    i = Icon(name)
    wood = '7a5230'
    i.part(line((3, 30), (18, 14), 3.6, 2.4), wood, grain=0.15)
    for a, b in (((10, 22), (8, 11)), ((15, 17), (25, 17)), ((18, 14), (21, 6))):
        i.part(line(a, b, 2.4, 1.6), wood)

    def blade(cx, cy, dx, dy):
        n = math.hypot(dx, dy)
        ux, uy = dx / n, dy / n
        m = poly((cx, cy), (cx + ux * 4 - uy * 2.8, cy + uy * 4 + ux * 2.8), (cx + ux * 9, cy + uy * 9),
                 (cx + ux * 4 + uy * 2.8, cy + uy * 4 - ux * 2.8))
        i.part(m, leaf)
        i.dots(line((cx + ux, cy + uy), (cx + ux * 7, cy + uy * 7), 0.6) & m, leaf, 1)

    for args in ((8, 12, -1, -0.3), (8, 11, 0, -1), (24, 17, 1, 0.5), (24, 17, 0.4, -1), (21, 7, 1, -0.4), (20, 7, -0.7, -0.8), (13, 20, 0.3, 1)):
        blade(*args)
    for x, y in ((9, 10), (22, 6), (25, 17)):
        for n in range(5):
            a = n * 2 * math.pi / 5 - 1.5
            i.part(disc(x + 2.1 * math.cos(a), y + 2.1 * math.sin(a), 1.7), bloom)
        i.part(disc(x, y, 1.3), 'f0d040', flat=3)
    i.save(f'{name}_branch')


def book(name, cover, jewel):
    i = Icon(name)
    i.part(poly((5, 6), (9, 2), (29, 2), (29, 26), (25, 30), (5, 30)), cover)
    pages = poly((25, 6), (28, 3), (28, 25), (25, 29))
    i.part(pages, 'e8dcc0', flat=3)
    i.dots([q for q in pages if q[1] % 3 == 0], 'e8dcc0', 1)
    i.part(poly((4, 6), (26, 6), (26, 30), (4, 30)), cover, grain=0.12)
    i.part(poly((4, 6), (9, 6), (9, 30), (4, 30)), cover)
    for y in (9, 18, 25):
        i.part(poly((4, y), (9, y), (9, y + 3), (4, y + 3)), 'c8a040')
    for x, y, sx, sy in ((11, 8, 1, 1), (23, 8, -1, 1), (11, 27, 1, -1), (23, 27, -1, -1)):
        i.dots([(x + sx * d, y) for d in range(4)] + [(x, y + sy * d) for d in range(4)], 'd8b050', 3)
        i.dots([(x, y)], 'd8b050', 4)
    i.part(disc(17, 18, 6), 'd8b050')
    i.part(disc(17, 18, 4.2), cover, flat=1)
    if name == 'forbidden':  # an eye instead of the set stone
        i.part(poly((12, 18), (17, 14), (22, 18), (17, 22)), jewel)
        i.dots([(x, y) for x in (16, 17) for y in range(16, 20)], '200808', 0)
    else:
        i.gem(17, 18, 3.4, jewel)
    i.part(poly((19, 29), (22, 29), (22, 32), (20.5, 30), (19, 32)), 'b02828', flat=2)
    i.save(f'{name}_spell_book')


def potion(name, liquid):
    i = Icon(name)
    i.part(disc(16, 21, 10.5, 10) | poly((13, 7), (19, 7), (19, 14), (13, 14)), 'a8cce4')
    fill = disc(16, 21, 8.6, 8.2) & where(lambda x, y: y > 17 + math.sin(x * 0.7))
    i.part(fill, liquid)
    i.dots([q for q in fill if (q[0], q[1] - 1) not in fill], liquid, 4)
    i.dots([(14, 23), (19, 20), (17, 26), (21, 24)], liquid, 4)
    i.dots([(9, 19), (9, 20), (9, 21), (10, 17), (10, 18), (10, 23), (11, 25), (14, 10), (14, 11), (14, 12)], 'e8f6ff', 4)
    i.part(poly((11, 6), (21, 6), (21, 9), (11, 9)), 'a8cce4')
    i.part(poly((13, 1), (19, 1), (19, 7), (13, 7)), '9a6434', grain=0.3)
    i.part(line((13, 11), (19, 11), 2), 'c8a040')
    i.save(name)


def rune(name, glow, strokes):
    i = Icon(name)
    stone = '84808a'
    body = poly((9, 5), (21, 3), (28, 9), (30, 20), (24, 28), (11, 30), (3, 23), (3, 12))
    i.part(body, stone, grain=0.22)
    for a, b in (((5, 20), (9, 22)), ((23, 6), (25, 11)), ((20, 27), (24, 24))):
        i.dots(line(a, b, 0.6), stone, 1)
    mark = set().union(*(path(s, 1.8) for s in strokes)) & body
    i.dots([(x + 1, y + 1) for x, y in mark], stone, 0)
    i.dots([(x - 1, y) for x, y in mark if (x - 1, y) not in mark], glow, 1)
    i.dots(mark, glow, 3)
    i.dots([q for q in mark if (q[0] + q[1]) % 3 == 0], glow, 4)
    i.save(name)


RUNES = {
    'rune_chain': ('40e8d0', [[(9, 10), (16, 10), (16, 17), (9, 17), (9, 10)], [(15, 15), (23, 15), (23, 23), (15, 23), (15, 15)]]),
    'rune_haste': ('f8d838', [[(20, 7), (11, 17), (20, 16), (11, 26)]]),
    'rune_power': ('f05040', [[(16, 26), (16, 8)], [(10, 14), (16, 7), (22, 14)], [(11, 21), (16, 17), (21, 21)]]),
    'rune_reach': ('48c0f0', [[(16, 9), (23, 16), (16, 23), (9, 16), (16, 9)], [(16, 15), (16, 17)], [(6, 16), (8, 16)], [(24, 16), (26, 16)]]),
    'rune_thrift': ('60e070', [[(11, 11), (9, 16), (11, 22), (16, 24), (21, 22), (23, 16), (21, 11)], [(16, 6), (16, 17)]]),
    'rune_fragment': ('70d8f8', [[(16, 8), (16, 25)], [(9, 10), (16, 17), (23, 10)], [(12, 24), (16, 20)]]),
}


def talisman(name, metal, core, school):
    i = Icon(name)
    i.dots(path([(13, 3), (7, 1)], 0.8) | path([(19, 3), (25, 1)], 0.8), '9a7040', 2)
    i.part(disc(16, 4, 3.6) - disc(16, 4, 1.4), metal)
    i.part(poly((16, 6), (25, 11), (27, 20), (16, 31), (5, 20), (7, 11)), metal, grain=0.1)
    i.part(poly((16, 10), (22, 13), (23, 19), (16, 27), (9, 19), (10, 13)), metal, flat=1)
    i.dots([(8, 13), (24, 13), (16, 8), (16, 29)], core, 4)
    emblem(i, school, 16, 18, core, 1.15)
    i.save(name)


def uniform(school, cloth, trim, gem):
    i = Icon(school + 'hood')
    i.part(poly((6, 29), (7, 14), (12, 7), (22, 2), (28, 3), (24, 6), (23, 9), (26, 15), (27, 29)), cloth, grain=0.07)
    i.part(poly((9, 29), (10, 17), (13, 13), (20, 13), (23, 17), (24, 29)), trim)
    face = poly((12, 31), (12, 18), (14, 15), (19, 15), (21, 18), (21, 31))
    for q in face:
        i.px.pop(q, None)
    i.dots(line((13, 9), (22, 4), 0.6) | line((8, 18), (8, 24), 0.6), cloth, 4)
    i.dots(line((18, 8), (24, 15), 0.6), cloth, 1)
    i.part(poly((5, 26), (12, 26), (12, 30), (5, 30)), trim)
    i.part(poly((21, 26), (28, 26), (28, 30), (21, 30)), trim)
    i.gem(16.5, 11, 2.2, gem)
    i.save(f'uniform_{school}_hood')

    i = Icon(school + 'robe')
    for pts in (((9, 4), (3, 9), (1, 21), (8, 23), (11, 11)), ((23, 4), (29, 9), (31, 21), (24, 23), (21, 11))):
        i.part(poly(*pts), cloth, grain=0.06)
    i.part(poly((1, 19), (9, 21), (8, 24), (1, 22)), trim)
    i.part(poly((23, 21), (31, 19), (31, 22), (24, 24)), trim)
    i.part(poly((9, 3), (23, 3), (23, 18), (26, 30), (6, 30), (9, 18)), cloth, grain=0.08)
    i.part(poly((11, 3), (21, 3), (16, 11)), trim)
    i.part(poly((13, 3), (19, 3), (16, 8)), cloth, flat=0)
    for a, b in (((11, 22), (9, 29)), ((21, 22), (23, 29)), ((16, 22), (16, 29))):
        i.dots(line(a, b, 0.6), cloth, 1)
        i.dots(line((a[0] - 1, a[1]), (b[0] - 1, b[1]), 0.6), cloth, 3)
    i.part(poly((8, 18), (24, 18), (24, 21), (8, 21)), trim)
    i.gem(16, 19.5, 2.3, gem)
    i.part(poly((6, 28), (26, 28), (26, 31), (6, 31)), trim)
    emblem(i, school, 16, 14, gem, 0.62)
    i.save(f'uniform_{school}_robe')

    i = Icon(school + 'leggings')
    i.part(poly((7, 3), (25, 3), (27, 30), (18, 30), (17, 13), (15, 13), (14, 30), (5, 30)), cloth, grain=0.08)
    i.part(poly((7, 3), (25, 3), (25, 8), (7, 8)), trim)
    i.gem(16, 6, 2.2, gem)
    for a, b in (((10, 10), (9, 23)), ((22, 10), (23, 23))):
        i.dots(line(a, b, 0.6), cloth, 1)
        i.dots(line((a[0] - 1, a[1]), (b[0] - 1, b[1]), 0.6), cloth, 3)
    for pts in (((5, 24), (15, 24), (14, 28), (5, 28)), ((17, 24), (27, 24), (27, 28), (18, 28))):
        i.part(poly(*pts), trim)
    i.save(f'uniform_{school}_leggings')

    i = Icon(school + 'boots')
    for x in (4, 19):
        i.part(poly((x, 10), (x + 9, 10), (x + 9, 30), (x - 3, 30), (x - 3, 24), (x, 22)), cloth, grain=0.08)
        i.part(poly((x - 1, 8), (x + 10, 8), (x + 10, 13), (x - 1, 13)), trim)
        i.part(poly((x - 3, 27), (x + 9, 27), (x + 9, 30), (x - 3, 30)), '4a3828')
        i.dots([(x + 2 + d, y) for y in (16, 19, 22) for d in (0, 4)], trim, 3)
        i.dots([(x + 3 + d, y) for y in (16, 19, 22) for d in (0, 1, 2)], trim, 1)
        i.gem(x + 4.5, 10.5, 1.9, gem)
    i.save(f'uniform_{school}_boots')


# --- One-off icons ----------------------------------------------------------------------------------

def sundries():
    i = Icon('ember')
    coal = poly((4, 24), (9, 17), (17, 15), (25, 19), (29, 26), (23, 30), (9, 30))
    i.part(coal, '4a3430', grain=0.3)
    for s in ([(9, 24), (13, 21), (16, 25), (21, 22), (25, 26)], [(13, 21), (15, 17)], [(16, 25), (15, 29)]):
        i.dots(path(s, 1.0) & coal, 'f87818', 3)
    for pts, base in ((((15, 2), (21, 10), (21, 17), (16, 21), (11, 17), (10, 11), (14, 9)), 'e84818'),
                      (((16, 9), (19, 14), (18, 18), (14, 18), (13, 15)), 'f8a020'), (((16, 13), (18, 16), (16, 19), (14, 16)), 'fce060')):
        i.part(poly(*pts), base)
    for x, y in ((6, 11), (24, 7), (26, 15), (9, 5)):
        i.spark(x, y, 'f89020')
    i.save('ember')

    i = Icon('helper_charm')
    i.part(disc(16, 5, 4.4) - disc(16, 5, 2.0), 'c8a040')
    i.part(disc(16, 19, 11.5, 11), '6a4c93', grain=0.1)
    i.part(poly((11, 7), (21, 7), (21, 11), (11, 11)), 'c8a040')
    i.part(disc(16, 20, 7.5), 'c8a040')
    i.part(disc(16, 20, 5.8), '3a2458', flat=1)
    for x in (13, 18):  # the helper's eyes
        i.part(poly((x, 17), (x + 2, 17), (x + 2, 21), (x, 21)), 'f8d848', flat=4)
    i.dots(path([(13, 23), (16, 24), (19, 23)], 0.8), 'f8d848', 2)
    i.save('helper_charm')

    i = Icon('light_shard')
    body = i.part(poly((27, 2), (29, 8), (19, 22), (7, 30), (4, 27), (12, 13)), 'f0d478')
    i.part(poly((26, 3), (14, 14), (6, 27), (11, 20), (22, 11)) & body, 'f0d478', flat=4)
    i.dots(line((26, 4), (8, 28), 0.6) & body, 'f0d478', 2)
    for x, y in ((8, 8), (25, 20), (20, 27)):
        i.spark(x, y, 'f8e070')
    i.save('light_shard')

    i = Icon('living_root')
    for s, w in (([(4, 30), (10, 23), (9, 18), (17, 14), (19, 8), (24, 5)], 3.8), ([(10, 23), (18, 24), (22, 19), (28, 20)], 2.8),
                 ([(17, 14), (23, 15), (26, 11)], 2.4), ([(9, 18), (4, 13), (6, 7)], 2.4)):
        i.part(path(s, w), '8a5c30', grain=0.2)
    for x, y in ((25, 5), (28, 10), (7, 6), (28, 20)):
        i.part(disc(x, y, 3.2, 2.4), '58a838')
        i.dots([(x - 1, y - 1)], '58a838', 4)
    i.save('living_root')

    i = Icon('nether_star_fragment')
    star = poly((16, 1), (20, 11), (31, 13), (22, 19), (25, 31), (16, 23), (6, 29), (10, 19), (1, 12), (12, 11))
    i.part(star, 'd8d8c4')
    for tip in ((16, 2), (30, 13), (24, 29), (7, 28), (2, 12)):
        i.dots(line((16, 16), tip, 0.6) & star, 'd8d8c4', 1)
    i.gem(16, 16, 3.6, 'f4f4d0')
    i.spark(26, 5, 'f4f4d0')
    i.save('nether_star_fragment')

    i = Icon('storm_feather')
    vane = poly((29, 1), (30, 9), (24, 20), (14, 26), (7, 25), (9, 16), (18, 6))
    i.part(vane, 'a8c4ec')
    for k in range(5, 25, 3):
        i.dots(line((28 - k, 3 + k), (28 - k + 7, 3 + k - 1), 0.6) & vane, 'a8c4ec', 1)
        i.dots(line((28 - k, 3 + k), (28 - k - 1, 3 + k - 7), 0.6) & vane, 'a8c4ec', 4)
    i.part(line((28, 3), (3, 30), 1.2, 2.0), 'e8e0c8', flat=3)
    i.part(poly((23, 5), (16, 15), (19, 15), (15, 23), (25, 12), (21, 12), (26, 5)), 'f0c828')
    i.save('storm_feather')

    i = Icon('umbral_ash')
    i.part(poly((2, 29), (7, 22), (12, 20), (16, 13), (21, 19), (26, 22), (30, 29), (24, 31), (8, 31)), '4c4262', grain=0.45)
    i.dots(path([(16, 14), (14, 9), (17, 6), (15, 2)], 1.0), '4c4262', 2)
    for x, y in ((9, 15), (23, 13), (20, 6), (10, 8), (14, 24), (21, 26)):
        i.spark(x, y, 'a878f0')
    i.save('umbral_ash')

    i = Icon('forbidden_wand')
    shaft = i.part(line((3, 29), (21, 11), 3.6, 3.0), '3c2430', grain=0.15)
    i.dots(path([(4, 28), (9, 25), (9, 21), (14, 20), (14, 16), (19, 15)], 0.8) & shaft, 'c02848', 3)
    for k in (5, 17):
        i.part(line((k, 29 - k), (k + 2, 31 - k), 2.4), 'b0a8a0')
    i.part(path([(19, 13), (17, 7), (21, 2)], 2.2), '3c2430')
    i.part(path([(21, 13), (28, 15), (30, 9)], 2.2), '3c2430')
    i.gem(24, 8, 5.6, '9828d0')
    i.dots([(24, y) for y in range(5, 12)], '200830', 0)
    i.spark(29, 3, 'c060f0')
    i.save('forbidden_wand')


# --- Plants: the inventory icons of the saplings and the echinacea flower ----------------------------

def plants():
    for name, leaf, wood in (('atriplex', '9fb8a8', '7a6a58'), ('blackwood', '4a4456', '241c1c'), ('bloodwood', 'a8242c', '5a2420'),
                             ('celtis', '4f8a32', '6a4a2c'), ('fraxinus', '74963c', '7a6244'), ('genista', 'c8b028', '6a5430'),
                             ('ghostwood', 'c8d8dc', '8a94a0'), ('photinia', 'c04828', '6a3a28'), ('stevia', '58a848', '5a7034'),
                             ('vitex', '8a68b8', '6a5440')):
        i = Icon(name)
        i.part(line((16, 31), (15, 15), 3.4, 2.2), wood, grain=0.2)
        for a, b in (((16, 26), (7, 19)), ((16, 23), (25, 16))):
            i.part(line(a, b, 2.0, 1.4), wood)
        for x, y, r in ((7, 17, 5), (25, 15, 5), (11, 11, 5.5), (21, 9, 5.5), (15, 6, 5), (16, 15, 4.5)):
            i.part(disc(x, y, r, r * 0.85), leaf, grain=0.3)
            i.dots([(x - 2, y - 1), (x - 1, y - 2)], leaf, 4)
            i.dots([(x + 1, y + 1), (x, y + 2)], leaf, 1)
        i.save(f'{name}_sapling')

    i = Icon('echinacea')
    i.part(line((16, 31), (16, 13), 2.2), '4c8a34')
    for pts in (((16, 28), (8, 26), (4, 19), (12, 22)), ((16, 25), (23, 23), (28, 17), (20, 19))):
        i.part(poly(*pts), '4c8a34')
    for n in range(9):  # drooping petals
        a = math.pi * (n / 8) * 1.3 - 0.15 * math.pi
        i.part(line((16, 10), (16 + 12 * math.cos(a), 10 + 9 * math.sin(a)), 3.0, 2.0), 'd862a4')
    i.part(disc(16, 9, 5.5, 5), 'b85818', grain=0.5)
    i.dots([(14, 6), (16, 7), (13, 8), (18, 8), (15, 9)], 'f0a030', 3)
    i.save('echinacea')


def mana_surge():
    px = {}
    drop = {(x, y) for y in range(18) for x in range(18)
            if (x - 8.5) ** 2 + (y - 11) ** 2 <= 30 or (1 <= y < 9 and abs(x - 8.5) <= (y - 1) * 0.55)}
    c = ramp('3070e0')
    for x, y in drop:
        edge = any((x + dx, y + dy) not in drop for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        px[(x, y)] = c[0] if edge else c[3] if x + y < 16 else c[1] if x + y > 23 else c[2]
    for q in ((6, 10), (6, 11), (7, 9)):
        px[q] = (255, 255, 255, 255)
    png('mob_effect/mana_surge.png', 18, 18, px)


def icons():
    for school, (cloth, trim, gem) in SCHOOLS.items():
        crystal(school, {'lumen': 'd8dce8', 'umbra': '4a3a66', 'aer': 'e0c030'}.get(school, cloth))
        medallion(school, '7ab8b4' if school == 'umbra' else 'e0a820', gem)
        key(school, 'b08a30' if school == 'terra' else trim, gem)
        uniform(school, cloth, trim, gem)
    for name, leaf, bloom in (('atriplex', '9fb8a8', 'd8e0d0'), ('celtis', '4f8a32', 'a8c860'), ('echinacea', '4f8a32', 'd86aa8'),
                              ('fraxinus', '74963c', 'c8d888'), ('genista', '6a8a30', 'e8c828'), ('photinia', 'a83a28', 'f0d8c8'),
                              ('stevia', '58a040', 'e8f0d8'), ('vitex', '5a7a50', '9a70c8')):
        branch(name, leaf, bloom)
    for name, cover, jewel in (('coal', '4a4a50', '9a9aa4'), ('iron', 'a8aeb8', 'e8eef8'), ('gold', 'e0a820', 'e04838'),
                               ('diamond', '34b8c0', 'c8fcff'), ('netherite', '4c3c40', 'e86030'), ('forbidden', '3a1850', 'e02850')):
        book(name, cover, jewel)
    for name, liquid in (('potio_minor', '4a9ae8'), ('potio_maior', '2a48d0'), ('potio_growth', '3cb850'),
                         ('elixir', 'd848b0'), ('dread_essence', '6a1e90')):
        potion(name, liquid)
    for name, (glow, strokes) in RUNES.items():
        rune(name, glow, strokes)
    talisman('ember_talisman', '8a3a2a', 'ff9020', 'ignis')
    talisman('light_talisman', 'c8a850', 'fff080', 'lumen')
    talisman('root_talisman', '6a5030', '70d850', 'terra')
    sundries()
    plants()
    mana_surge()


# --- Wands: the shaft is layer0, the white tip (tinted by the client with the wand's colour) layer1 ----

LENGTHS = {'mini': 16, 'small': 20, 'medium': 24, 'large': 28}


def wands():
    for size, length in LENGTHS.items():
        end = (length - 5, 34 - length)  # where the shaft meets the tip
        for kind in ('thin', 'thick', 'branchy', 'smooth'):
            wood = {'thin': '8a6234', 'thick': '6a4424', 'branchy': '76502c', 'smooth': 'c8a470'}[kind]
            width = {'thin': 2.4, 'thick': 4.2, 'branchy': 3.0, 'smooth': 3.0}[kind]
            i = Icon(size + kind)
            shaft = i.part(line((3, 29), end, width, width * 0.85), wood, grain=0.3 if kind != 'smooth' else 0.0)
            i.part(disc(3, 29, width * 0.65), wood)
            run = end[0] - 3
            if kind == 'thick':  # a leather grip
                for k in range(2, max(3, run // 2), 2):
                    i.dots(line((3 + k - 2, 29 - k - 2), (3 + k + 2, 29 - k + 2), 0.6) & shaft, '4a2a1c', 1)
            if kind == 'branchy':
                for n, k in enumerate(range(4, run - 2, 5)):
                    x, y = 3 + k, 29 - k
                    tx, ty = (x - 4, y - 2) if n % 2 == 0 else (x + 2, y + 4)
                    i.part(line((x, y), (tx, ty), 1.6), wood)
                    i.part(disc(tx, ty, 2.1, 1.8), '5c9a38')
            if kind == 'smooth':
                for k in (3, 6, run - 2):
                    i.part(line((3 + k - 1.2, 29 - k - 1.2), (3 + k + 1.2, 29 - k + 1.2), 1.6), 'e0a820')
            i.part(line((end[0] - 1, end[1] + 1), (end[0] + 0.5, end[1] - 0.5), width + 1.4), 'b8a060')
            i.save(f'wand_{size}_{kind}')

        # Greyscale, so the tint keeps its shading.
        r = {'mini': 2.8, 'small': 3.4, 'medium': 3.8, 'large': 4.2}[size]
        cx, cy = end[0] + r * 0.7, end[1] - r * 0.7
        shade = [(v, v, v, 255) for v in (90, 150, 200, 235, 255)]
        gem = disc(cx, cy, r)
        px = {}
        for x, y in gem:
            d = (x - cx) + (y - cy)
            edge = (x + 1, y) not in gem or (x, y + 1) not in gem
            px[(x, y)] = shade[0 if edge else 3 if d < -1.5 else 2 if d < 1 else 1]
        px[(int(cx - r * 0.4), int(cy - r * 0.4))] = shade[4]
        px[(int(cx - r * 0.4) + 1, int(cy - r * 0.4))] = shade[4]
        png(f'item/wand_tip_{size}.png', N, N, px)


# --- Worn uniforms, in the vanilla 64x32 armor layout ------------------------------------------------

def armor(school, cloth, trim, gem):
    c, t, g = ramp(cloth), ramp(trim), ramp(gem)
    boot = ramp({'arcanum': '3a2450', 'ignis': '2e1c18', 'terra': '4a3420', 'aer': '5a6a84', 'lumen': '9a8650', 'umbra': '1e1828'}[school])
    rng = random.Random(school)
    px = {}

    def rect(x, y, w, h, col):
        for j in range(y, y + h):
            for i in range(x, x + w):
                px[(i, j)] = col

    def cloth_face(x, y, w, h, base=2):
        """Woven cloth with a lit left edge, a shaded right edge and a few folds."""
        for j in range(y, y + h):
            for i in range(x, x + w):
                roll = rng.random()
                px[(i, j)] = c[base - 1] if roll < 0.1 else c[base + 1] if roll > 0.93 else c[base]
        rect(x, y, 1, h, c[base + 1])
        rect(x + w - 1, y, 1, h, c[base - 1])
        for i in range(2, w - 1, 3):
            rect(x + i, y + h // 2, 1, h - h // 2, c[base - 1])

    def band(x, y, w, studs=True):
        """A two pixel trim: lit above, shaded below, with studs."""
        rect(x, y, w, 1, t[3])
        rect(x, y + 1, w, 1, t[1])
        if studs:
            for i in range(x + 1, x + w, 3):
                px[(i, y)] = t[4]

    # layer 1: hood, robe, sleeves, boots
    cloth_face(8, 0, 8, 8, 3)                              # head top
    rect(11, 0, 2, 8, t[2])
    for x in (0, 8, 16, 24):
        cloth_face(x, 8, 8, 8, 2 if x != 24 else 1)
        band(x, 14, 8)
    rect(9, 10, 6, 6, t[3])                                # the face opening and its hem
    rect(9, 11, 1, 5, t[2])
    rect(14, 11, 1, 5, t[1])
    for j in range(11, 16):
        for i in range(10, 14):
            del px[(i, j)]
    rect(11, 8, 2, 2, g[2])
    px[(11, 8)] = g[4]
    for x, y in ((3, 10), (19, 10)):                       # side clasps
        rect(x, y, 2, 2, t[2])
        px[(x, y)] = t[4]

    cloth_face(20, 16, 8, 4, 3)                            # shoulders
    rect(20, 16, 8, 1, t[2])
    for x, w, base in ((16, 4, 1), (20, 8, 2), (28, 4, 1), (32, 8, 2)):
        cloth_face(x, 20, w, 12, base)
        band(x, 28, w)                                     # belt
        band(x, 30, w, False)                              # hem
    for i in range(4):                                     # collar
        px[(20 + i, 20 + i)] = px[(27 - i, 20 + i)] = t[3]
        px[(21 + i, 20 + i)] = px[(26 - i, 20 + i)] = t[1]
    for y in (24, 26):                                     # buttons
        px[(23, y)], px[(24, y)] = t[4], t[1]
    rect(23, 28, 2, 2, g[2])
    px[(23, 28)] = g[4]
    for dx, dy, s in ((0, -2, 3), (0, -1, 3), (-2, 0, 3), (-1, 0, 4), (0, 0, 4), (1, 0, 3), (2, 0, 2), (0, 1, 3), (0, 2, 2),
                      (-1, -1, 2), (1, 1, 2), (1, -1, 2), (-1, 1, 2)):  # mark on the back
        px[(36 + dx, 24 + dy)] = g[s]

    cloth_face(44, 16, 4, 4, 3)                            # sleeves; hands stay bare
    rect(44, 16, 4, 1, t[3])
    for x, base in ((40, 1), (44, 2), (48, 1), (52, 1)):
        cloth_face(x, 20, 4, 10, base)
        band(x, 20, 4)
        band(x, 28, 4)
    rect(45, 23, 2, 2, g[2])
    px[(45, 23)] = g[4]

    for x in (0, 4, 8, 12):                                # boots
        band(x, 26, 4)
        rect(x, 28, 4, 3, boot[2])
        rect(x, 28, 1, 3, boot[3])
        rect(x + 3, 28, 1, 3, boot[1])
        rect(x, 31, 4, 1, boot[0])
    rect(8, 16, 4, 4, boot[0])                             # soles
    for y in (28, 30):                                     # laces
        px[(5, y)], px[(6, y)] = t[3], t[2]
    png(f'models/armor/uniform_{school}_layer_1.png', 64, 32, px)

    # layer 2: waist and legs
    px = {}
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)):
        cloth_face(x, 29, w, 3, 1)
        band(x, 27, w)
    rect(23, 27, 2, 2, g[2])
    px[(23, 27)] = g[4]
    cloth_face(4, 16, 4, 4, 2)
    for x, base in ((0, 1), (4, 2), (8, 1), (12, 1)):
        cloth_face(x, 20, 4, 12, base)
        band(x, 29, 4)
    rect(5, 24, 2, 2, t[2])                                # knee patch
    px[(5, 24)] = t[4]
    png(f'models/armor/uniform_{school}_layer_2.png', 64, 32, px)


if __name__ == '__main__':
    icons()
    wands()
    for name, colors in SCHOOLS.items():
        armor(name, *colors)
    print('drew item icons and armor layers')
