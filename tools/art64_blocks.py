"""The 77 block textures at 64x64 (see art64.py). Every full-block texture is tileable and calm."""
import numpy as np

from art64 import *

ONE = np.ones((N, N))


def out(rgb, a=None):
    return rgb, (ONE if a is None else a)


def paint(idx, rp):
    return rp[idx]


# --- Trees ---------------------------------------------------------------------------------------------------

def planks(name, base):
    rng = rng_for(name)
    rp = ramp(base, 5, 0.05)
    grain = 0.55 * tile_noise(rng, 40, 2) + 0.30 * tile_noise(rng, 64, 4) + 0.15 * tile_noise(rng, 16, 8)
    idx = np.digitize(rank01(grain), [0.04, 0.25, 0.75, 0.96])
    shifts = rng.permutation([-1, 0, 0, 1])
    res = np.zeros((N, N), int)
    for i in range(4):
        y0 = i * 16
        board = np.clip(idx[y0:y0 + 16] + shifts[i], 0, 4)
        sj = int(rng.integers(12, 52))
        board[0] = np.maximum(board[0], 3)
        board[14] = 1
        board[15] = 0
        board[2:14, sj] = 0
        board[1:14, sj + 1] = np.maximum(board[1:14, sj + 1], 3)
        for nx in (sj - 6, sj + 7):
            board[7:9, nx:nx + 2] = 0
            board[7, nx] = 3
        res[y0:y0 + 16] = board
    return out(paint(res, rp))


def bark(rng, rp, knot=False):
    f = 0.7 * tile_noise(rng, 2, 12) + 0.3 * tile_noise(rng, 8, 28)
    idx = np.digitize(rank01(f), [0.14, 0.38, 0.72, 0.92])
    left = np.roll(idx, 1, axis=1)
    idx = np.where(idx > left, np.minimum(idx + 1, 4), idx)
    for _ in range(5):
        cx, cy, w = int(rng.integers(2, 52)), int(rng.integers(2, 60)), int(rng.integers(5, 10))
        idx[cy:cy + 2, cx:cx + w] = 0
        idx[cy + 2:cy + 3, cx:cx + w] = np.minimum(idx[cy + 2:cy + 3, cx:cx + w], 1)
    if knot:
        kx, ky = int(rng.integers(14, 48)), int(rng.integers(14, 48))
        m = ell(kx, ky, 5, 7)
        idx[m] = 1
        idx[ell(kx, ky, 3, 5)] = 2
        idx[ell(kx - 1, ky - 1, 1.5, 2.5)] = 0
    return idx


def log_side(name, base):
    rng = rng_for(name)
    return out(paint(bark(rng, None, knot=rng.random() < 0.5), ramp(base, 5, 0.05)))


def log_top(name, bark_base, wood_base):
    rng = rng_for(name)
    bp, wp = ramp(bark_base, 5, 0.05), ramp(wood_base, 5, 0.05)
    full = bark(rng, bp)
    dx, dy = X - 31.5, Y - 31.5
    cheb = np.maximum(np.abs(dx), np.abs(dy))
    r = (np.abs(dx) ** 3 + np.abs(dy) ** 3) ** (1 / 3)
    t = (r + 3.2 * tile_noise(rng, 6, 6)) / 4.7
    fr = t - np.floor(t)
    inner = np.where(fr < 0.15, 1, np.where(fr < 0.32, 2, 3))
    inner = np.where((fr > 0.55) & (fr < 0.7) & (rank01(tile_noise(rng, 24, 24)) > 0.6), 4, inner)
    inner = np.where(r < 3, 1, inner)
    ang = rng.uniform(0, 6.28)
    crack = (np.abs(-dx * np.sin(ang) + dy * np.cos(ang)) < 0.7) & ((dx * np.cos(ang) + dy * np.sin(ang)) > 3)
    inner = np.where(crack, 1, inner)
    rim = cheb >= 26.5
    rimidx = np.where(cheb >= 30.5, np.minimum(full, 2), full)
    rgb = np.where(rim[..., None], bp[rimidx], wp[inner])
    # a shaded step between the bark and the wood
    step = (cheb >= 24.5) & (cheb < 26.5)
    rgb = np.where(step[..., None], bp[1], rgb)
    return out(rgb)


def leaves(name, base, accent=None, blooms=0, spread=0.06):
    rng = rng_for(name)
    rp = ramp(base, 5, spread)
    idx = np.where(rank01(tile_noise(rng, 8, 8)) < 0.6, 0, 1)
    items = []
    for _ in range(100):
        level = int(rng.choice([1, 2, 3, 4], p=[0.20, 0.38, 0.30, 0.12]))
        items.append((level, rng.uniform(0, N), rng.uniform(0, N), rng.uniform(0, np.pi), rng.uniform(6.5, 9.0), rng.uniform(3.3, 4.6)))
    items.sort(key=lambda t: t[0])
    for level, cx, cy, ang, ln, wd in items:
        dx = ((PX - cx + 32) % 64) - 32
        dy = ((PY - cy + 32) % 64) - 32
        c, s = np.cos(ang), np.sin(ang)
        u, v = dx * c + dy * s, -dx * s + dy * c
        m = (u / (ln / 2)) ** 2 + (v / (wd / 2)) ** 2 <= 1
        lvl = np.full((N, N), level)
        lvl = np.where((dx + dy) < -0.3 * ln, np.minimum(level + 1, 4), lvl)
        lvl = np.where((dx + dy) > 0.45 * ln, np.maximum(level - 1, 0), lvl)
        lvl = np.where((np.abs(v) < 0.5) & (np.abs(u) < ln * 0.34), np.maximum(lvl - 1, 0), lvl)
        idx = np.where(m, lvl, idx)
    rgb = paint(idx, rp)
    if accent is not None:
        ap = ramp(accent, 5, 0.07)
        for _ in range(int(blooms * 0.8)):
            cx, cy = int(rng.integers(2, 62)), int(rng.integers(2, 62))
            for ox, oy in ((0, 0), (1, 0), (0, 1), (1, 1), (-1, 0), (0, -1)):
                rgb[(cy + oy) % N, (cx + ox) % N] = ap[2]
            rgb[cy % N, cx % N] = ap[3]
            rgb[(cy + 1) % N, (cx + 1) % N] = ap[1]
    return out(rgb)


def plant_leaf(img, cx, cy, rx, ry, ang, lp, rib=True, base=0.55):
    m = ell(cx, cy, rx, ry, ang)
    img.shape(m, lp, bevel=3, base=base, tilt=0.25)
    if rib:
        c, s = np.cos(ang), np.sin(ang)
        img.flat(seg((cx - c * rx * 0.85, cy - s * rx * 0.85), (cx + c * rx * 0.85, cy + s * rx * 0.85), 1.1) & m, lp[1])
    return m


def sapling(name, leaf, bark_base, bloom=None):
    img = Img()
    lp, bp = ramp(leaf, 5, 0.07), ramp(bark_base, 5, 0.06)
    img.shape(pline([(32, 62), (31, 53), (33, 43), (32, 33)], 4.6, 2.6), bp, bevel=2, k=1.1)
    for (cx, cy, rx, ry, ang) in ((21, 53, 9, 4, 0.45), (43, 51, 9, 4, -0.45), (22, 41, 8.5, 4, 0.5), (42, 39, 8.5, 4, -0.5)):
        plant_leaf(img, cx, cy, rx, ry, ang, lp, base=0.5)
    for (cx, cy, rx, ry, ang) in ((24, 27, 8, 4.5, 0.75), (40, 27, 8, 4.5, -0.75), (32, 19, 5, 9, 0.0)):
        plant_leaf(img, cx, cy, rx, ry, ang, lp, base=0.6)
    if bloom is not None:
        bl = ramp(bloom, 5, 0.08)
        for (cx, cy) in ((32, 11), (24, 20), (40, 20)):
            img.flat(disc(cx, cy, 2.6), bl[3])
            img.flat(disc(cx - 0.6, cy - 0.6, 1.2), bl[4])
    img.outline(1, 0.28)
    return img.rgb, img.a


def echinacea(name):
    img = Img()
    gp, pp, cp = ramp('4f7a35', 5, 0.07), ramp('d273b2', 5, 0.07), ramp('8a4a1c', 5, 0.07)
    img.shape(pline([(32, 63), (33, 50), (31, 36), (32, 26)], 3.4, 2.4), gp, bevel=2, k=1.1)
    plant_leaf(img, 20, 52, 12, 3.6, 0.5, gp)
    plant_leaf(img, 45, 47, 11, 3.4, -0.55, gp)
    for k in range(13):
        a = -0.35 + k * (np.pi * 1.3 / 12) + np.pi * 0.0
        ang = a + np.pi * 0.95
        px, py = 32 + np.cos(ang) * 8.5, 19 + np.sin(ang) * 7.0
        pet = ell(px, py, 8.5, 2.9, ang)
        pet &= ~disc(32, 19, 5.2)
        img.shape(pet, pp, bevel=2, base=0.55 + 0.1 * np.cos(ang - 2.2), k=0.9)
    cone = disc(32, 18, 7.2)
    img.shape(cone, cp, bevel=5, base=0.55, k=1.2, dither=0.3)
    rng = rng_for(name)
    for _ in range(18):
        a, r = rng.uniform(0, 6.28), rng.uniform(1.5, 5.8)
        img._px(int(32 + np.cos(a) * r), int(18 + np.sin(a) * r), cp[4] if rng.random() < 0.5 else cp[0])
    img.outline(1, 0.28)
    return img.rgb, img.a


TREES = {
    #            planks     bark       wood(top)  leaves     accent (bloom colour, count)
    'atriplex': ('c4bca8', '8a8070', 'c4bca8', '9cb0a0', ('e8f2ec', 14)),
    'blackwood': ('2a2634', '16141c', '2e2a3a', '1e1a2a', ('6a5aa8', 10)),
    'bloodwood': ('8a1c22', '5a1014', '8a1c22', 'a81c28', ('ff9a5a', 12)),
    'celtis': ('b59a74', '7a6e62', 'b59a74', '4f7a35', None),
    'fraxinus': ('d6c8a4', '9c9a8a', 'd6c8a4', '6e9a45', None),
    'genista': ('c9b07a', '6e5a2e', 'c9b07a', 'b9a238', ('ffe45a', 22)),
    'ghostwood': ('d8d8e4', 'b8b8c4', 'd8d8e4', 'a8b4cc', ('f4fbff', 12)),
    'photinia': ('a86a50', '5a3a2a', 'a86a50', 'b0402f', ('ff8a4a', 14)),
    'stevia': ('b8c98a', '5e7a34', 'b8c98a', '7fbf4f', ('f6f2a0', 10)),
    'vitex': ('8e7496', '4a3a4f', '8e7496', '7b5a9c', ('d6b4ff', 18)),
}
SAPLING_BLOOM = {'genista': 'ffd23a', 'photinia': 'ff6a3a', 'vitex': 'c89aff', 'bloodwood': 'ff7a4a', 'ghostwood': 'eaf6ff', 'stevia': 'fff2a0'}


# --- Sands ---------------------------------------------------------------------------------------------------

def sand(name, base, dark, light, glints=0, glint=None, ripple=0.10):
    rng = rng_for(name)
    rp = ramp(base, 5, 0.045)
    f = 0.55 * tile_noise(rng, 16, 16) + 0.30 * tile_noise(rng, 32, 32) + 0.15 * rng.random((N, N))
    f = f + ripple * np.sin(2 * np.pi * 2 * X / N + 3 * tile_noise(rng, 4, 4))
    idx = np.digitize(rank01(f), [0.10, 0.32, 0.70, 0.90])
    rgb = rp[idx]
    for _ in range(26):
        cx, cy = int(rng.integers(0, N)), int(rng.integers(0, N))
        for k in range(int(rng.integers(1, 4))):
            rgb[(cy + int(rng.integers(0, 2))) % N, (cx + k) % N] = dark
    for _ in range(14):
        rgb[int(rng.integers(0, N)), int(rng.integers(0, N))] = light
    if glints and glint is not None:
        for _ in range(glints):
            cx, cy = int(rng.integers(2, N - 2)), int(rng.integers(2, N - 2))
            rgb[cy, cx] = glint
            for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                rgb[cy + oy, cx + ox] = mix(rgb[cy + oy, cx + ox], glint, 0.45)
    return out(rgb)


# --- Arena floors and altars --------------------------------------------------------------------------------

def bevel_tiles(idx, cs, gap=1, rim=2):
    cx, cy = X % cs, Y % cs
    dl, dt, dr, db = cx, cy, cs - 1 - cx, cs - 1 - cy
    gapm = np.minimum.reduce([dl, dt, dr, db]) < gap
    hi = ((dt < gap + rim) | (dl < gap + rim)) & ~gapm
    lo = ((db < gap + rim) | (dr < gap + rim)) & ~gapm & ~hi
    idx = np.where(hi, idx + 1, idx)
    idx = np.where(lo, idx - 1, idx)
    return np.where(gapm, 0, np.clip(idx, 0, 4))


def stone(rng, lo=1, hi=3, cells=(10, 10)):
    """Calm stone texture: indices lo..hi."""
    u = rank01(0.7 * tile_noise(rng, *cells) + 0.3 * rng.random((N, N)))
    return np.digitize(u, np.linspace(0, 1, hi - lo + 2)[1:-1]) + lo


def arena_altar(name):
    rng = rng_for(name)
    sp = ramp('2a2238', 5, 0.045)
    idx = bevel_tiles(stone(rng, 1, 3), 16)
    rgb = sp[idx]
    line = ((X % 16 <= 0) | (X % 16 >= 15) | (Y % 16 <= 0) | (Y % 16 >= 15))
    halo = ((X % 16 <= 1) | (X % 16 >= 14) | (Y % 16 <= 1) | (Y % 16 >= 14))
    vp = ramp('a063f0', 5, 0.08)
    rgb = np.where(halo[..., None], mix(rgb, vp[2], 0.28), rgb)
    rgb = np.where(line[..., None], vp[3], rgb)
    dx, dy = ((X + 8) % 16) - 8, ((Y + 8) % 16) - 8
    d1 = np.abs(dx + 0.5) + np.abs(dy + 0.5)
    rgb = np.where((d1 <= 4.2)[..., None], vp[2], rgb)
    rgb = np.where((d1 <= 3.0)[..., None], vp[4], rgb)
    rgb = np.where((d1 <= 1.4)[..., None], (250, 240, 255), rgb)
    return out(rgb)


def arena_flash(name):
    rng = rng_for(name)
    cream, gold = ramp('e8dec0', 5, 0.045, warm=0.02), ramp('d6bc7e', 5, 0.045, warm=0.02)
    cell = ((X // 16) + (Y // 16)) % 2
    base = np.where(cell[..., None] == 0, cream[2], gold[2])
    idx = bevel_tiles(stone(rng, 1, 3, (12, 12)), 16)
    rgb = np.where(cell[..., None] == 0, cream[idx], gold[idx])
    dx, dy = ((X + 8) % 16) - 8 + 0.5, ((Y + 8) % 16) - 8 + 0.5
    dx, dy = ((X % 16) - 7.5), ((Y % 16) - 7.5)
    d1 = np.abs(dx) + np.abs(dy)
    inl = np.where(cell[..., None] == 0, gold[3], cream[3])
    rgb = np.where(((d1 <= 5.2) & (d1 >= 3.6))[..., None], inl, rgb)
    rgb = np.where((d1 <= 2.0)[..., None], np.where(cell[..., None] == 0, gold[4], (255, 250, 230)), rgb)
    return out(rgb)


def arena_gust(name):
    rng = rng_for(name)
    mp = ramp('c6dcee', 5, 0.045)
    cell = ((X // 16) + (Y // 16)) % 2
    base = stone(rng, 1, 3, (14, 14)) + cell
    warp = tile_noise(rng, 4, 4)
    wind = np.sin(2 * np.pi * (3 * X + 2 * Y) / N + 5 * warp)
    idx = np.where(wind > 0.9, 4, base)
    idx = bevel_tiles(np.clip(idx, 0, 3), 16)
    rgb = mp[idx]
    rgb = np.where((wind > 0.93)[..., None] & (idx > 0)[..., None], (246, 251, 255), rgb)
    return out(rgb)


def arena_quicksand(name):
    rng = rng_for(name)
    sp = ramp('d0bc86', 5, 0.04, warm=0.02)
    dx, dy = ((X + 16) % 32) - 15.5, ((Y + 16) % 32) - 15.5
    r = np.hypot(dx, dy)
    ang = np.arctan2(dy, dx)
    s = np.sin(r * 0.62 - ang * 2 + 2 * tile_noise(rng, 4, 4))
    idx = np.digitize(s, [-0.5, -0.1, 0.35, 0.8]) + 0
    idx = np.clip(idx + np.where(rng.random((N, N)) < 0.08, 1, 0), 0, 4)
    idx = np.where(r < 2.5, 0, idx)
    return out(sp[idx])


def arena_rift(name):
    rng = rng_for(name)
    rp = ramp('6a3aa8', 5, 0.085)
    dx, dy = ((X + 16) % 32) - 15.5, ((Y + 16) % 32) - 15.5
    d1 = np.abs(dx) + np.abs(dy)
    idx = np.digitize(d1 + 2.0 * tile_noise(rng, 6, 6), [3.0, 8.5, 13.5, 18.5])[...]
    idx = 4 - idx
    rgb = rp[np.clip(idx, 0, 4)]
    rgb = np.where((d1 < 3.2)[..., None], (244, 236, 255), rgb)
    rgb = np.where(((d1 >= 3.2) & (d1 < 4.6))[..., None], rp[4], rgb)
    edge = (np.abs(dx) > 14.5) | (np.abs(dy) > 14.5)
    rgb = np.where(edge[..., None], rp[0] * 0.75, rgb)
    return out(rgb)


def arena_shadow(name):
    rng = rng_for(name)
    a, b = ramp('2e2640', 5, 0.045), ramp('241d34', 5, 0.045)
    cell = ((X // 16) + (Y // 16)) % 2
    idx = bevel_tiles(stone(rng, 1, 3, (12, 12)), 16)
    rgb = np.where(cell[..., None] == 0, a[idx], b[idx])
    mist = np.sin(2 * np.pi * (2 * X - 3 * Y) / N + 6 * tile_noise(rng, 4, 4))
    rgb = np.where((mist > 0.88)[..., None] & (idx > 0)[..., None], mix(rgb, (120, 90, 190), 0.4), rgb)
    return out(rgb)


def arena_vent(name):
    rng = rng_for(name)
    bp = ramp('3a3640', 5, 0.045)
    idx = stone(rng, 1, 3, (10, 10))
    cb = np.maximum(np.abs(X - 31.5), np.abs(Y - 31.5))
    idx = np.where(cb >= 29, np.where(cb >= 30.5, 0, 1), idx)
    idx = np.where((cb >= 27) & (cb < 29), 3, idx)
    rgb = bp[np.clip(idx, 0, 4)]
    op = ramp('ff9a30', 5, 0.08)
    dx, dy = X - 31.5, Y - 31.5
    diag = np.minimum(np.abs(np.abs(dx) - np.abs(dy)), 99)
    arm = (diag < 2.3) & (np.hypot(dx, dy) > 8) & (cb < 26)
    slat = arm & (((X + Y) % 6) == 0)
    heat = np.clip(1 - np.hypot(dx, dy) / 30, 0, 1)
    ai = np.clip(np.rint(1 + heat * 3.2 + (BAYER - 0.5)), 0, 4).astype(int)
    rgb = np.where(arm[..., None], op[ai], rgb)
    rgb = np.where(slat[..., None], bp[0], rgb)
    rgb = np.where((cb < 7)[..., None], op[3], rgb)
    rgb = np.where((cb < 5)[..., None], op[4], rgb)
    rgb = np.where((cb < 3)[..., None], (255, 244, 200), rgb)
    rgb = np.where(((cb >= 7) & (cb < 8.5))[..., None], op[1], rgb)
    return out(rgb)


def ascent_pad(name):
    rng = rng_for(name)
    sp, vp = ramp('2c2440', 5, 0.045), ramp('a063f0', 5, 0.08)
    idx = stone(rng, 1, 3, (10, 10))
    cb = np.maximum(np.abs(X - 31.5), np.abs(Y - 31.5))
    idx = np.where(cb >= 29.5, 0, np.where(cb >= 27.5, 3, idx))
    rgb = sp[np.clip(idx, 0, 4)]
    for p in (6, 17, 28, 39, 50, 59):   # rivets along the border
        for (rx, ry) in ((p, 4), (p, 59), (4, p), (59, p)):
            rgb[ry:ry + 2, rx:rx + 2] = vp[1]
            rgb[ry, rx] = vp[3]
    r = np.hypot(X - 31.5, Y - 31.5)
    rgb = np.where(((r > 19) & (r <= 22))[..., None], vp[1], rgb)
    rgb = np.where(((r > 20) & (r <= 21.5))[..., None], vp[3], rgb)
    rgb = np.where(((r > 11) & (r <= 13))[..., None], vp[2], rgb)
    ang = np.arctan2(Y - 31.5, X - 31.5)
    rune = ((r > 14) & (r < 18)) & (np.abs(np.sin(ang * 4)) < 0.16)
    rgb = np.where(rune[..., None], vp[3], rgb)
    rgb = np.where((r < 6.5)[..., None], vp[3], rgb)
    rgb = np.where((r < 4.5)[..., None], (236, 224, 255), rgb)
    rgb = np.where((r < 2.2)[..., None], (255, 255, 255), rgb)
    return out(rgb)


def dark_altar(name, charged=False):
    rng = rng_for(name)
    sp = ramp('1c1824', 5, 0.04)
    idx = bevel_tiles(stone(rng, 1, 3, (12, 12)), 16)
    rgb = sp[idx]
    vp = ramp('9a60e8', 5, 0.08)
    r = np.hypot(X - 31.5, Y - 31.5)
    rgb = np.where((r < 12)[..., None], sp[0] * 0.8, rgb)
    rgb = np.where(((r >= 10.5) & (r < 12))[..., None], vp[3] if charged else sp[3], rgb)
    if charged:
        line = ((X % 16 <= 0) | (X % 16 >= 15) | (Y % 16 <= 0) | (Y % 16 >= 15))
        rgb = np.where(line[..., None], vp[2], rgb)
        rgb = np.where((r < 9)[..., None], vp[1], rgb)
        rgb = np.where((r < 6)[..., None], vp[3], rgb)
        rgb = np.where((r < 3.4)[..., None], (240, 230, 255), rgb)
    else:
        rgb = np.where((r < 4)[..., None], sp[1], rgb)
    return out(rgb)


def force_wall(name):
    rng = rng_for(name)
    gp = ramp('7fd890', 5, 0.055)
    cb = np.maximum(np.abs(X - 31.5), np.abs(Y - 31.5))
    f = 0.35 + 0.2 * (1 - cb / 32) + 0.05 * tile_noise(rng, 6, 6)
    idx = quant(f * 1.5, 5, 0.5)
    # a hex lattice, faint
    hx = np.sin(2 * np.pi * X / 16) + np.sin(2 * np.pi * (X / 2 + Y * 0.866) / 16 * 2 ** 0.0) * 0 + np.sin(2 * np.pi * Y / 18.5)
    lat = (np.abs(np.sin(np.pi * (X / 8.0 + Y / 9.2))) < 0.07) | (np.abs(np.sin(np.pi * (X / 8.0 - Y / 9.2))) < 0.07)
    idx = np.where(lat, np.maximum(idx - 1, 0), idx)
    idx = np.where(cb >= 28.5, 4, np.where(cb >= 26, 1, idx))
    idx = np.where(cb >= 30.5, 3, idx)
    rgb = gp[np.clip(idx, 0, 4)]
    for sx in (-1, 1):
        for sy in (-1, 1):
            cx, cy = 31.5 + sx * 22, 31.5 + sy * 22
            rgb = np.where((disc(cx, cy, 2.6))[..., None], gp[4], rgb)
    return out(rgb)


def magic_light(name):
    cp, gp = ramp('f4ead0', 5, 0.04, warm=0.02), ramp('e8cc80', 5, 0.055, warm=0.02)
    cb = np.maximum(np.abs(X - 31.5), np.abs(Y - 31.5))
    r = np.hypot(X - 31.5, Y - 31.5)
    f = np.clip(0.78 - r / 70, 0, 1)
    idx = quant(f * 1.15, 5, 0.6)
    rgb = cp[idx]
    rgb = np.where((cb >= 28.5)[..., None], gp[2], rgb)
    rgb = np.where((cb >= 30.5)[..., None], gp[1], rgb)
    rgb = np.where(((cb >= 26) & (cb < 28.5))[..., None], gp[3], rgb)
    rgb = np.where(((r > 15) & (r <= 19))[..., None], gp[3], rgb)
    rgb = np.where(((r > 16.3) & (r <= 17.7))[..., None], gp[4], rgb)
    ang = np.arctan2(Y - 31.5, X - 31.5)
    rays = (np.abs(np.sin(ang * 4)) < 0.13) & (r > 5) & (r < 13)
    rgb = np.where(rays[..., None], gp[3], rgb)
    rgb = np.where((r < 6)[..., None], (255, 250, 232), rgb)
    rgb = np.where((r < 3.5)[..., None], (255, 255, 250), rgb)
    return out(rgb)


def mana_pool(name):
    rng = rng_for(name)
    rp = ramp('6a44c8', 5, 0.075)
    w = tile_noise(rng, 5, 5)
    s = np.sin(2 * np.pi * (2 * X + 1 * Y) / N + 7 * w) + 0.6 * np.sin(2 * np.pi * (1 * X - 2 * Y) / N + 5 * tile_noise(rng, 4, 4))
    idx = np.digitize(s, [-1.0, -0.3, 0.5, 1.15])
    rgb = rp[idx]
    caustic = np.abs(s - 0.95) < 0.1
    rgb = np.where(caustic[..., None], rp[4], rgb)
    for _ in range(9):
        cx, cy = int(rng.integers(3, 61)), int(rng.integers(3, 61))
        rgb[cy, cx] = (240, 230, 255)
        for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            rgb[cy + oy, cx + ox] = mix(rgb[cy + oy, cx + ox], (220, 200, 255), 0.5)
    alpha = 0.80 + 0.04 * idx
    return rgb, alpha


def regnum_portal(name):
    rng = rng_for(name)
    rp = ramp('8a3ae0', 5, 0.085)
    w = tile_noise(rng, 6, 3)
    s = np.sin(2 * np.pi * (X + 2 * Y) / N * 1 + 6 * w) + 0.7 * np.sin(2 * np.pi * (2 * X - Y) / N + 4 * tile_noise(rng, 3, 6))
    idx = np.digitize(s, [-1.1, -0.35, 0.45, 1.1])
    rgb = rp[idx]
    rgb = np.where((np.abs(s - 0.9) < 0.09)[..., None], (232, 200, 255), rgb)
    for _ in range(16):
        cx, cy = int(rng.integers(1, 63)), int(rng.integers(1, 63))
        rgb[cy, cx] = (255, 245, 255)
    alpha = 0.78 + 0.05 * idx
    return rgb, alpha


def school_vault(name):
    rng = rng_for(name)
    sp, gp = ramp('3a2e52', 5, 0.045), ramp('e8b820', 5, 0.07)
    idx = stone(rng, 1, 3, (10, 10))
    rgb = sp[bevel_tiles(idx, 16, gap=1, rim=1)]
    cb = np.maximum(np.abs(X - 31.5), np.abs(Y - 31.5))
    rgb = np.where((cb >= 26)[..., None], gp[2], rgb)
    rgb = np.where((cb >= 27.5)[..., None], gp[3], rgb)
    rgb = np.where((cb >= 30)[..., None], gp[1], rgb)
    rgb = np.where(((cb >= 26) & (cb < 27.5) & (X % 2 == 0))[..., None], gp[1], rgb)
    for sx in (-1, 1):
        for sy in (-1, 1):
            rgb = np.where(disc(31.5 + sx * 22, 31.5 + sy * 22, 3.2)[..., None], gp[3], rgb)
            rgb = np.where(disc(31.5 + sx * 22 - 0.8, 31.5 + sy * 22 - 0.8, 1.3)[..., None], gp[4], rgb)
    plate = rrect(19, 19, 45, 45, 4)
    img = Img()
    img.rgb, img.a = rgb, np.ones((N, N))
    img.shape(plate, gp, bevel=3, base=0.55, k=1.2)
    img.flat(disc(32, 30, 4.6), sp[0])
    img.flat(poly([(29.6, 32), (34.4, 32), (35.4, 41), (28.6, 41)]), sp[0])
    img.flat(disc(31, 28.6, 1.6), sp[2])
    return out(img.rgb)


def table_side(name, base, inlay):
    rng = rng_for(name)
    rgb, _ = planks(name, base)
    ip = ramp(inlay, 5, 0.07)
    band = (Y >= 29) & (Y < 35)
    rgb = np.where(band[..., None], ip[2], rgb)
    rgb = np.where(((Y == 29) | (Y == 30))[..., None] & band[..., None], ip[3], rgb)
    rgb = np.where((Y == 34)[..., None] & band[..., None], ip[0], rgb)
    for rx in (6, 25, 44, 57):
        rgb = np.where(disc(rx + 0.5, 32, 1.6)[..., None], ip[4], rgb)
    return out(rgb)


def table_top(name, base, inlay):
    rng = rng_for(name)
    wp, ip = ramp(base, 5, 0.05), ramp(inlay, 5, 0.075)
    grain = 0.6 * tile_noise(rng, 36, 3) + 0.4 * tile_noise(rng, 60, 5)
    idx = np.digitize(rank01(grain), [0.06, 0.28, 0.74, 0.94])
    cb = np.maximum(np.abs(X - 31.5), np.abs(Y - 31.5))
    idx = np.where(cb >= 29.5, 1, np.where(cb >= 26.5, np.where(cb >= 28, 2, 3), idx))
    rgb = wp[idx]
    d1 = np.abs(X - 31.5) + np.abs(Y - 31.5)
    rgb = np.where(((d1 <= 21) & (d1 >= 16))[..., None], ip[2], rgb)
    rgb = np.where(((d1 <= 21) & (d1 >= 19.2))[..., None], ip[1], rgb)
    rgb = np.where(((d1 <= 17.5) & (d1 >= 16))[..., None], ip[3], rgb)
    rgb = np.where((d1 <= 11)[..., None], wp[1] * 0.85, rgb)
    rgb = np.where((d1 <= 9)[..., None], ip[1], rgb)
    rgb = np.where((d1 <= 6)[..., None], ip[3], rgb)
    rgb = np.where((d1 <= 2.6)[..., None], ip[4], rgb)
    for sx in (-1, 1):
        for sy in (-1, 1):
            rgb = np.where(disc(31.5 + sx * 22.5, 31.5 + sy * 22.5, 1.6)[..., None], ip[3], rgb)
    return out(rgb)


def quest_front(name):
    rng = rng_for(name)
    img = Img()
    wp = ramp('7a4a26', 5, 0.05)
    cp = ramp('c9a068', 5, 0.045)
    img.rgb, img.a = cp[np.digitize(rank01(0.6 * tile_noise(rng, 40, 3) + 0.4 * tile_noise(rng, 14, 14)), [0.06, 0.28, 0.74, 0.94])], np.ones((N, N))
    cb = np.maximum(np.abs(X - 31.5), np.abs(Y - 31.5))
    frame = cb >= 26.5
    f = 0.5 + 0.05 * tile_noise(rng, 20, 2)
    fidx = np.where(cb >= 30, 0, np.where(cb >= 28, 2, np.where(((X < 31) & (Y < 31) & (np.minimum(X, Y) < 29)) | (cb < 27.5), 3, 2)))
    img.rgb = np.where(frame[..., None], wp[np.clip(np.digitize(rank01(0.7 * tile_noise(rng, 30, 2) + 0.3 * rng.random((N, N))), [0.1, 0.35, 0.8]) + 0, 0, 3)], img.rgb)
    img.rgb = np.where(((cb >= 26.5) & (cb < 28))[..., None], wp[4], img.rgb)
    img.rgb = np.where((cb >= 30.5)[..., None], wp[0], img.rgb)
    pp = ramp('ede0c0', 5, 0.045)
    notes = [(11, 11, 17, 21, -0.05), (34, 9, 18, 14, 0.06), (13, 36, 15, 17, 0.07), (33, 31, 17, 22, -0.06)]
    for k, (x0, y0, w, h, rot) in enumerate(notes):
        m = rect(x0, y0, x0 + w, y0 + h)
        sh = rect(x0 + 2, y0 + 2, x0 + w + 2, y0 + h + 2)
        img.rgb = np.where((sh & ~m)[..., None], img.rgb * 0.7, img.rgb)
        img.shape(m, pp, bevel=2, base=0.55, k=0.8)
        for ly in range(y0 + 5, y0 + h - 2, 3):
            ln = int(rng.integers(w - 9, w - 3))
            img.rgb = np.where((rect(x0 + 3, ly, x0 + 3 + ln, ly + 1))[..., None], ramp('6b5233', 3)[1], img.rgb)
        pin = ramp(['c0392b', '2d6fb0', 'c0392b', '2e8b57'][k], 5, 0.08)
        px, py = x0 + w // 2, y0 + 2
        img.flat(disc(px, py, 2.1), pin[2])
        img.flat(disc(px - 0.6, py - 0.6, 0.9), pin[4])
    return out(img.rgb)


def quest_side(name):
    rng = rng_for(name)
    rgb, _ = planks(name, '6b4423')
    cb = np.maximum(np.abs(X - 31.5), np.abs(Y - 31.5))
    wp = ramp('6b4423', 5, 0.05)
    rgb = np.where((X < 3)[..., None], wp[1], np.where((X >= 61)[..., None], wp[1], rgb))
    return out(rgb)


# --- Registry ---------------------------------------------------------------------------------------------------------

def all_blocks():
    b = {}
    for t, (pl, bk, wd, lf, acc) in TREES.items():
        b[t + '_planks'] = (lambda n, pl=pl: planks(n, pl))
        b[t + '_log'] = (lambda n, bk=bk: log_side(n, bk))
        b[t + '_log_top'] = (lambda n, bk=bk, wd=wd: log_top(n, bk, wd))
        b[t + '_leaves'] = (lambda n, lf=lf, acc=acc: leaves(n, lf, acc[0] if acc else None, acc[1] if acc else 0))
        b[t + '_sapling'] = (lambda n, lf=lf, bk=bk, t=t: sapling(n, lf, bk, SAPLING_BLOOM.get(t)))
    b['echinacea'] = echinacea
    b['echinacea_planks'] = lambda n: planks(n, 'c9a0b8')
    b['dread_sand'] = lambda n: sand(n, '5a6674', (30, 36, 46), (150, 160, 176), 6, (190, 200, 214))
    b['ghost_sand'] = lambda n: sand(n, 'b4d4d8', (96, 120, 130), (246, 255, 255), 8, (255, 255, 255))
    b['blood_sand'] = lambda n: sand(n, '7a1c22', (38, 8, 12), (196, 70, 70), 8, (255, 120, 100))
    b['umbral_sand'] = lambda n: sand(n, '3a2456', (12, 6, 20), (110, 76, 170), 10, (170, 120, 255))
    b.update({'arena_altar': arena_altar, 'arena_flash': arena_flash, 'arena_gust': arena_gust, 'arena_quicksand': arena_quicksand,
              'arena_rift': arena_rift, 'arena_shadow': arena_shadow, 'arena_vent': arena_vent, 'ascent_pad': ascent_pad,
              'dark_altar': dark_altar, 'dark_altar_charged': lambda n: dark_altar(n, True), 'force_wall': force_wall,
              'magic_light': magic_light, 'mana_pool': mana_pool, 'regnum_portal': regnum_portal, 'school_vault': school_vault,
              'quest_board_front': quest_front, 'quest_board_side': quest_side,
              'wand_crafting_table_side': lambda n: table_side(n, 'c4a068', '8a4ad0'),
              'wand_crafting_table_top': lambda n: table_top(n, 'c4a068', '8a4ad0'),
              'wand_repair_table_side': lambda n: table_side(n, 'c4a068', '8a96a6'),
              'wand_repair_table_top': lambda n: table_top(n, 'c4a068', '8a96a6')})
    return b
