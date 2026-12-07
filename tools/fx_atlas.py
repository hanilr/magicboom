"""The sprite sheet of the spell effects (client/fx/FxStage), drawn from zero with noise fields.

    python tools/fx_atlas.py [preview.png]

Two sheets of 4x4 cells, 128 pixels each, in the order of FxStage.Tex:
fx/glow.png is for additive light (the brightness is in the colour, alpha is opaque),
fx/soft.png is for matter such as smoke, rock and leaves (white or shaded colour, shape in alpha).
Needs numpy and scipy.
"""
import os
import struct
import sys
import zlib

import numpy as np
from scipy import ndimage as ndi

C = 128
Y, X = np.mgrid[0:C, 0:C]
X = (X + 0.5) / C * 2 - 1
Y = (Y + 0.5) / C * 2 - 1
R = np.hypot(X, Y)
A = np.arctan2(Y, X)
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom', 'textures', 'fx')


def noise(seed, cells, octaves=4):
    rng = np.random.default_rng(seed)
    out = np.zeros((C, C))
    amp, total = 1.0, 0.0
    for o in range(octaves):
        n = cells * 2 ** o
        grid = rng.random((n, n))
        out += amp * ndi.zoom(grid, C / n, order=3, mode='grid-wrap', grid_mode=True)
        total += amp
        amp *= 0.55
    return np.clip(out / total, 0, 1)


def warp(field, seed, strength):
    dx = (noise(seed, 4) - 0.5) * strength * C
    dy = (noise(seed + 1, 4) - 0.5) * strength * C
    yy, xx = np.mgrid[0:C, 0:C]
    return ndi.map_coordinates(field, [yy + dy, xx + dx], order=1, mode='constant')


def fade(r=1.0, p=1.0):
    return np.clip(1 - R / r, 0, 1) ** p


def line(x0, y0, x1, y1, w):
    px, py = X - x0, Y - y0
    dx, dy = x1 - x0, y1 - y0
    t = np.clip((px * dx + py * dy) / (dx * dx + dy * dy + 1e-9), 0, 1)
    return np.clip(1 - np.hypot(px - dx * t, py - dy * t) / w, 0, 1)


def glow():
    return np.clip(np.exp(-(R / 0.34) ** 2) + 0.45 * fade(1, 2.2), 0, 1) * (R < 1)


def spark():
    # A streak: hot head at the top, thinning tail below. The engine lays it along the velocity.
    t = (Y + 1) / 2
    width = 0.05 + 0.13 * (1 - t) ** 1.5
    core = np.exp(-(X / width) ** 2) * np.clip(1 - t, 0, 1) ** 0.6 * np.clip(t * 14, 0, 1)
    head = np.exp(-((X / 0.17) ** 2 + ((Y + 0.78) / 0.17) ** 2))
    return np.clip(core + head, 0, 1)


def smoke(seed):
    body = fade(0.95, 0.8)
    puff = warp(body, seed, 0.38) * (0.45 + 0.75 * noise(seed + 7, 4))
    return np.clip(ndi.gaussian_filter(puff, 1.0) * 1.15, 0, 1) * fade(1, 0.25)


def flame(seed):
    tongue = np.clip(1 - np.hypot(X / (0.62 * np.clip((Y + 1.25) / 1.7, 0.12, 1)), (Y - 0.18) / 0.8), 0, 1)
    f = warp(tongue, seed, 0.42) * (0.55 + 0.9 * noise(seed + 3, 5))
    return np.clip(f ** 1.25 * 2.1, 0, 1) * fade(1.05, 0.3)


def shard():
    # A faceted crystal: two lit faces and a bright edge.
    inside = (np.abs(X) / 0.3 + np.abs(Y) / 0.95) < 1
    face = np.where(X < 0, 0.95, 0.55) * (0.8 + 0.2 * noise(5, 6))
    edge = np.clip(1 - np.abs((np.abs(X) / 0.3 + np.abs(Y) / 0.95) - 0.97) * 14, 0, 1)
    return np.clip(inside * face + edge * inside + line(0, -0.9, 0, 0.9, 0.04), 0, 1)


def rock(seed):
    rim = 0.62 + 0.3 * (noise(seed, 3, 2) - 0.5) * 2
    inside = np.clip((rim - R) * 24, 0, 1)
    tex = noise(seed + 2, 6)
    light = np.clip(0.65 - 0.4 * (X + Y) + 0.6 * (tex - 0.5), 0.2, 1)
    return light, inside


def leaf():
    half = 0.46 * np.cos(np.clip(Y, -0.95, 0.95) / 0.95 * np.pi / 2) ** 0.9
    inside = np.clip((half - np.abs(X + 0.12 * Y * Y)) * 30, 0, 1) * (np.abs(Y) < 0.95)
    light = np.clip(0.75 - 0.3 * X + 0.35 * (noise(11, 6) - 0.5), 0, 1)
    light = np.maximum(light, line(0, -0.9, -0.1, 0.9, 0.05))
    for y in (-0.45, -0.1, 0.25, 0.55):
        light = np.maximum(light, np.maximum(line(0, y, 0.36, y - 0.22, 0.035), line(0, y, -0.36, y - 0.22, 0.035)))
    return light, inside


def flake():
    out = np.zeros((C, C))
    for k in range(6):
        a = k * np.pi / 3
        c, s = np.cos(a), np.sin(a)
        out = np.maximum(out, line(0, 0, c * 0.92, s * 0.92, 0.075))
        for d in (0.42, 0.66):
            for side in (-1, 1):
                b = a + side * np.pi / 3.4
                out = np.maximum(out, line(c * d, s * d, c * d + np.cos(b) * 0.24, s * d + np.sin(b) * 0.24, 0.05))
    return np.clip(out * 1.4 + 0.35 * fade(0.5, 1.5), 0, 1)


def ring():
    wave = np.exp(-((R - 0.84) / 0.06) ** 2) + 0.55 * np.clip((R - 0.35) / 0.49, 0, 1) ** 3 * (R < 0.84)
    return np.clip(wave * (0.7 + 0.55 * noise(21, 8)), 0, 1) * (R < 0.99)


def sigil(seed):
    # A casting circle: three rings, runes between the outer two, a star inside.
    rng = np.random.default_rng(seed)
    out = np.zeros((C, C))
    for r, w in ((0.95, 0.025), (0.72, 0.022), (0.30, 0.02)):
        out = np.maximum(out, np.clip(1 - np.abs(R - r) / w, 0, 1))
    n = 12
    for k in range(n):
        a = k * 2 * np.pi / n
        u = np.array([np.cos(a), np.sin(a)])
        v = np.array([-u[1], u[0]])
        pts = [u * (0.77 + 0.13 * rng.random()) + v * (rng.random() - 0.5) * 0.17 for _ in range(4)]
        for p, q in zip(pts, pts[1:]):
            out = np.maximum(out, line(p[0], p[1], q[0], q[1], 0.026))
    m = 5 + seed % 3
    star = [(0.72 * np.cos(k * 2 * np.pi / m), 0.72 * np.sin(k * 2 * np.pi / m)) for k in range(m)]
    for k in range(m):
        p, q = star[k], star[(k + 2) % m]
        out = np.maximum(out, line(p[0], p[1], q[0], q[1], 0.018))
    return np.clip(out + 0.5 * ndi.gaussian_filter(out, 3.5), 0, 1)


def rune(seed):
    rng = np.random.default_rng(seed)
    out = np.zeros((C, C))
    pts = [(x, y) for x in (-0.4, 0.0, 0.4) for y in (-0.65, -0.2, 0.2, 0.65)]
    chosen = [pts[i] for i in rng.choice(len(pts), 6, replace=False)]
    out = np.maximum(out, line(0, -0.7, 0, 0.7, 0.085))
    for p, q in zip(chosen, chosen[1:]):
        out = np.maximum(out, line(p[0], p[1], q[0], q[1], 0.075))
    return np.clip(out * 1.3 + 0.8 * ndi.gaussian_filter(out, 5), 0, 1)


def star():
    rays = np.exp(-(X / 0.035) ** 2) * fade(1, 1.4) + np.exp(-(Y / 0.035) ** 2) * fade(1, 1.4)
    d1, d2 = (X + Y) / 1.414, (X - Y) / 1.414
    rays += 0.45 * (np.exp(-(d1 / 0.03) ** 2) + np.exp(-(d2 / 0.03) ** 2)) * fade(0.7, 1.4)
    return np.clip(rays + np.exp(-(R / 0.17) ** 2), 0, 1)


def crack():
    rng = np.random.default_rng(31)
    out = np.zeros((C, C))
    for k in range(9):
        a = k * 2 * np.pi / 9 + rng.random() * 0.4
        x, y = 0.0, 0.0
        for step in range(5):
            a += (rng.random() - 0.5) * 0.9
            nx, ny = x + np.cos(a) * 0.19, y + np.sin(a) * 0.19
            out = np.maximum(out, line(x, y, nx, ny, 0.06 - step * 0.009))
            x, y = nx, ny
    return np.clip(out * 1.5 + 0.5 * fade(0.4, 1), 0, 1) * (R < 0.99)


def droplet():
    body = np.clip((0.4 - np.hypot(X, Y - 0.3)) * 20, 0, 1)
    tip = np.clip((0.4 * np.clip((Y + 0.8) / 1.1, 0, 1) ** 1.4 - np.abs(X)) * 20, 0, 1) * (Y < 0.3) * (Y > -0.8)
    shine = np.exp(-(((X + 0.13) / 0.09) ** 2 + ((Y - 0.2) / 0.13) ** 2))
    inside = np.clip(body + tip, 0, 1)
    return np.clip(0.55 + 0.45 * shine - 0.25 * X, 0, 1), inside


def png(path, rgba):
    h, w = rgba.shape[:2]
    raw = b''.join(b'\0' + rgba[y].tobytes() for y in range(h))
    chunk = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    with open(path, 'wb') as f:
        f.write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def main():
    # Order matters: FxStage.Tex counts cells left to right, top to bottom.
    light_cells = [glow(), spark(), flame(40), flame(90), ring(), sigil(1), sigil(2), rune(3),
                   rune(8), star(), crack(), flake(), shard(), smoke(60), rune(15), glow()]
    glow_sheet = np.zeros((C * 4, C * 4, 4), np.uint8)
    glow_sheet[..., 3] = 255
    for i, cell in enumerate(light_cells):
        y, x = divmod(i, 4)
        glow_sheet[y * C:(y + 1) * C, x * C:(x + 1) * C, :3] = (np.clip(cell, 0, 1)[..., None] * 255).astype(np.uint8)

    white = np.ones((C, C))
    matter = [(white, smoke(60)), (white, smoke(130)), rock(70), rock(170), leaf(), droplet(), (shard(), np.clip(shard() * 2, 0, 1)),
              (white, flake()), (white, crack()), (white, glow()), (white, smoke(200)), (white, rune(3)),
              (white, rune(8)), (white, rune(15)), (white, ring()), (white, glow())]
    soft_sheet = np.zeros((C * 4, C * 4, 4), np.uint8)
    for i, (light, alpha) in enumerate(matter):
        y, x = divmod(i, 4)
        tile = soft_sheet[y * C:(y + 1) * C, x * C:(x + 1) * C]
        tile[..., :3] = (np.clip(light, 0, 1)[..., None] * 255).astype(np.uint8)
        tile[..., 3] = (np.clip(alpha, 0, 1) * 255).astype(np.uint8)

    os.makedirs(ROOT, exist_ok=True)
    png(os.path.join(ROOT, 'glow.png'), glow_sheet)
    png(os.path.join(ROOT, 'soft.png'), soft_sheet)
    if len(sys.argv) > 1:
        back = np.array([40, 40, 52], float)
        a = soft_sheet[..., 3:] / 255
        over = soft_sheet[..., :3] * a + back * (1 - a)
        lit = np.clip(glow_sheet[..., :3] * np.array([0.6, 0.8, 1.0]) + back, 0, 255)
        both = np.concatenate([lit, over], axis=1).astype(np.uint8)
        png(sys.argv[1], np.dstack([both, np.full(both.shape[:2], 255, np.uint8)]))


if __name__ == '__main__':
    main()
