"""High resolution skins (4x the vanilla layout) of the magic golem and the three magic animals, painted per face
of each box of the vanilla models."""
import math
import os
import random

from world_assets import ROOT, png

K = 4


def noise(seed, x, y, scale):
    """Smooth value noise in 0..1."""
    def at(i, j):
        return random.Random(seed * 1000003 + i * 8191 + j).random()
    fx, fy = x / scale, y / scale
    i, j = int(math.floor(fx)), int(math.floor(fy))
    u, v = fx - i, fy - j
    u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return (at(i, j) * (1 - u) + at(i + 1, j) * u) * (1 - v) + (at(i, j + 1) * (1 - u) + at(i + 1, j + 1) * u) * v


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(p + (q - p) * t) for p, q in zip(a, b))


def lit(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def box(px, u, v, w, h, d, paint, part):
    """Paints the six faces of a box at texOffs(u, v): paint(part, face, x, y, width, height, seed) -> color."""
    faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
             'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
    for n, (face, (fx, fy, fw, fh)) in enumerate(faces.items()):
        W, H = fw * K, fh * K
        for y in range(H):
            for x in range(W):
                c = paint(part, face, x, y, W, H, u * 31 + v * 7 + n)
                edge = min(x, y, W - 1 - x, H - 1 - y)
                light = {'top': 1.12, 'bottom': 0.7}.get(face, 1.08 - 0.22 * y / H)
                if sum(c) < 520:
                    c = lit(c, light * (0.82 if edge == 0 else 0.92 if edge == 1 else 1.0))
                px[fx * K + x, fy * K + y] = c + (255,)


def skin(name, size, parts, paint):
    px = {}
    for part, u, v, w, h, d in parts:
        box(px, u, v, w, h, d, paint, part)
    png(os.path.join(ROOT, 'textures', 'entity', name + '.png'), (size[0] * K, size[1] * K), px)


def eye(x, y, cx, cy, r, iris):
    """A round eye with a dark rim, a glowing iris, a pupil and a glint; None outside it."""
    d = math.hypot(x - cx, y - cy)
    if d > r:
        return None
    if math.hypot(x - cx + r * 0.3, y - cy + r * 0.35) < r * 0.22:
        return (255, 255, 255)
    if d > r * 0.78:
        return (14, 8, 22)
    if d < r * 0.32:
        return lit(iris, 0.25)
    return mix(lit(iris, 1.25), iris, d / r)


def facets(seed, x, y, cell):
    """Cracked stone: (distance to the nearest crack, this stone's own brightness)."""
    best, second, tone = 1e9, 1e9, 0.0
    ci, cj = x // cell, y // cell
    for i in range(ci - 1, ci + 2):
        for j in range(cj - 1, cj + 2):
            r = random.Random(seed * 7919 + i * 131 + j)
            d = math.hypot(x - (i + r.random()) * cell, y - (j + r.random()) * cell)
            if d < best:
                best, second, tone = d, best, r.random()
            elif d < second:
                second = d
    return second - best, tone


def golem(part, face, x, y, W, H, seed):
    gap, tone = facets(seed, x, y, 11)
    c = mix((18, 10, 32), (52, 30, 82), tone * 0.8 + noise(seed, x, y, 3) * 0.3)
    glow = noise(seed + 5, x, y, 17)
    if gap < 1.4:
        c = mix((8, 4, 16), (190, 80, 255), (glow - 0.5) * 4)
    # Tears: bright drips running down from the cracks.
    column = random.Random(seed * 53 + x // 3)
    if face not in ('top', 'bottom') and column.random() < 0.16:
        start, length = column.randrange(max(1, H)), column.randrange(8, 24)
        if start <= y < start + length and x % 3 != 2:
            c = mix((92, 28, 170), (222, 150, 255), (y - start) / length)
    if part == 'body' and face == 'front':
        d = math.hypot(x - W / 2, y - H * 0.5)
        a = math.atan2(y - H * 0.5, x - W / 2)
        if 14 <= d < 17 or 7 <= d < 8.5 or (8.5 <= d < 14 and abs(math.sin(a * 3)) < 0.18):
            c = (178, 96, 255)
        if d < 5:
            c = mix((250, 225, 255), (160, 60, 240), d / 5)
    if part == 'head' and face == 'front':
        if 12 <= y < 16:
            c = lit(c, 0.55)
        for cx in (W * 0.28, W * 0.72):
            c = eye(x, y, cx, 20, 4.6, (214, 110, 255)) or c
        if 30 <= y < 33 and 8 <= x < W - 8:
            c = (170, 80, 240) if x % 5 else (24, 12, 40)
    return c


def hooves(c, face, y, H, tone):
    return mix(tone, c, 0.1) if (face != 'top' and y >= H - 9) or face == 'bottom' else c


def mooncalf(part, face, x, y, W, H, seed):
    strand = noise(seed, x * 3, y, 5)
    c = mix((30, 36, 78), (68, 82, 140), strand * 0.7 + noise(seed + 1, x, y, 9) * 0.4)
    patch = noise(seed + 2, x, y, 14) + noise(seed + 3, x, y, 5) * 0.25
    if patch > 0.74:
        c = mix((186, 198, 238), (244, 248, 255), strand)
    elif patch > 0.70:
        c = (130, 146, 200)
    elif random.Random(seed * 977 + x // 2 * 131 + y // 2).random() < 0.012:
        c = (255, 244, 180)
    if part == 'head' and face == 'front':
        # A crescent on the brow, eyes, and a soft muzzle.
        if math.hypot(x - W / 2, y - 7) < 5.5 and math.hypot(x - W / 2 - 3, y - 5.5) >= 4.5:
            c = (255, 236, 150)
        for cx in (7, W - 8):
            c = eye(x, y, cx, 14, 4.2, (110, 240, 232)) or c
        if y >= 21 and 5 <= x < W - 5:
            c = mix((196, 170, 214), (150, 122, 178), (y - 21) / 11)
            if math.hypot(x - 10, y - 25) < 2.4 or math.hypot(x - W + 11, y - 25) < 2.4:
                c = (60, 36, 78)
    if part == 'horn':
        c = mix((255, 244, 196), (196, 160, 104), y / max(1, H) + (0.12 if y % 4 == 0 else 0))
    if part == 'udder':
        c = mix((206, 168, 220), (160, 120, 190), noise(seed, x, y, 4))
    if part == 'leg':
        c = hooves(c, face, y, H, (22, 18, 36))
    return c


def boar(part, face, x, y, W, H, seed):
    bristle = noise(seed, x * 4, y, 4)
    c = mix((30, 20, 20), (86, 54, 46), bristle * 0.8 + noise(seed + 1, x, y, 8) * 0.3)
    gap, _ = facets(seed + 9, x, y, 15)
    heat = noise(seed + 2, x, y, 13)
    if gap < 2.2 and heat > 0.52:
        c = mix((190, 50, 12), (255, 214, 80), (heat - 0.52) * 4 - gap * 0.2)
    elif random.Random(seed * 977 + x * 131 + y).random() < 0.008:
        c = (255, 170, 50)
    if part == 'head' and face == 'front':
        if 9 <= y < 12 and (x < 13 or x >= W - 13):
            c = (24, 14, 14)
        for cx in (7, W - 8):
            c = eye(x, y, cx, 15, 3.8, (255, 180, 40)) or c
        for cx in (6, W - 7):
            if 22 <= y < 31 and abs(x - cx) <= (31 - y) * 0.1 + (y - 22) * 0.28:
                c = mix((250, 236, 206), (190, 164, 128), (31 - y) / 9)
    if part == 'snout':
        c = mix((168, 86, 70), (112, 52, 46), noise(seed, x, y, 5))
        if face == 'front' and (math.hypot(x - 4.5, y - 6) < 2.5 or math.hypot(x - W + 5.5, y - 6) < 2.5):
            c = (255, 120, 30)
    if part == 'leg':
        c = hooves(c, face, y, H, (20, 12, 12))
    return c


def fowl(part, face, x, y, W, H, seed):
    # Overlapping feathers: scalloped rows, each tip lighter.
    row = y // 6
    fx = (x + (row % 2) * 4) % 8 - 3.5
    drop = y % 6 + fx * fx * 0.22
    c = mix((18, 96, 118), (96, 226, 196), drop / 7.5 + noise(seed, x, y, 10) * 0.35 - 0.15)
    if 5.0 < drop < 6.2:
        c = (190, 255, 224)
    elif random.Random(seed * 977 + x // 2 * 131 + y // 2).random() < 0.015:
        c = (255, 240, 150)
    if part == 'head':
        if face == 'top' and abs(x - W / 2) < 3:
            c = (255, 214, 90)
        if face == 'front':
            for cx in (3.5, W - 4.5):
                c = eye(x, y, cx, 7, 3.4, (255, 200, 60)) or c
        if face in ('left', 'right'):
            c = eye(x, y, W / 2, 7, 3.2, (255, 200, 60)) or c
    if part in ('beak', 'leg'):
        c = mix((255, 214, 80), (190, 130, 30), y / H + (0.2 if part == 'leg' and y % 4 == 0 else 0))
        if part == 'beak' and face == 'front' and abs(y - H // 2) < 1:
            c = (130, 84, 20)
    if part == 'wattle':
        c = mix((236, 90, 170), (170, 40, 120), y / H)
    if part == 'wing' and face in ('left', 'right') and y > H - 7 and x % 5 == 0:
        c = (12, 60, 80)
    return c


skin('magic_golem', (128, 128), [
    ('head', 0, 0, 8, 10, 8), ('nose', 24, 0, 2, 4, 2), ('body', 0, 40, 18, 12, 11), ('waist', 0, 70, 9, 5, 6),
    ('arm', 60, 21, 4, 30, 6), ('arm', 60, 58, 4, 30, 6), ('leg', 37, 0, 6, 16, 5), ('leg', 60, 0, 6, 16, 5)], golem)
skin('mooncalf', (64, 32), [
    ('head', 0, 0, 8, 8, 6), ('horn', 22, 0, 1, 3, 1), ('body', 18, 4, 12, 18, 10), ('udder', 52, 0, 4, 6, 1),
    ('leg', 0, 16, 4, 12, 4)], mooncalf)
skin('ember_boar', (64, 32), [
    ('head', 0, 0, 8, 8, 8), ('snout', 16, 16, 4, 3, 1), ('body', 28, 8, 10, 16, 8), ('leg', 0, 16, 4, 6, 4)], boar)
skin('glimmerfowl', (64, 32), [
    ('head', 0, 0, 4, 6, 3), ('beak', 14, 0, 4, 2, 2), ('wattle', 14, 4, 2, 2, 2), ('body', 0, 9, 6, 8, 6),
    ('leg', 26, 0, 3, 5, 3), ('wing', 24, 13, 1, 4, 6)], fowl)
