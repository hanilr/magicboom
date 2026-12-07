"""The 78 item textures at 64x64 (see art64.py): medallions, keys, books, materials, branches, wands and
the uniforms of the six schools. Every one is drawn from shapes, lit from the top left, and outlined."""
import numpy as np

from art64 import *

S = {
    'arcanum': dict(metal='f2c300', disc='4a2276', cloth='7b3fa0', trim='f2c300', gem='d9b8ff', glow=(180, 110, 255), emblem='cba6ff'),
    'ignis': dict(metal='e8962a', disc='5a1216', cloth='b01e23', trim='f2a030', gem='ff7a24', glow=(255, 120, 40), emblem='ff8a2a'),
    'terra': dict(metal='d4a82a', disc='1e4a2a', cloth='2f7d36', trim='8a5a30', gem='9ae070', glow=(120, 230, 110), emblem='8ee26a'),
    'aer': dict(metal='e6d58a', disc='4a6a8a', cloth='e8c040', trim='6b7b8c', gem='eaf6ff', glow=(220, 240, 255), emblem='eef8ff'),
    'lumen': dict(metal='f6e28a', disc='dcd6c0', cloth='f2f0e6', trim='e0b84a', gem='ffe680', glow=(255, 245, 200), emblem='ffe27a'),
    'umbra': dict(metal='9fe3dc', disc='241838', cloth='2e2e3c', trim='6a4c93', gem='b48cff', glow=(150, 100, 230), emblem='c6a4ff'),
}


def soft(mask, s=1.1):
    return ndi.gaussian_filter(mask.astype(float), s) > 0.5


def smooth_noise(rng, cells=8):
    return ndi.zoom(rng.random((cells, cells)), N / cells, order=3)[:N, :N]


def star_poly(cx, cy, n, r_out, r_in, rot=-np.pi / 2):
    pts = []
    for i in range(n * 2):
        a = rot + i * np.pi / n
        r = r_out if i % 2 == 0 else r_in
        pts.append((cx + np.cos(a) * r, cy + np.sin(a) * r))
    return pts


def mirror(pts):
    return pts + [(64 - x, y) for x, y in reversed(pts)]


# --- Medallions -----------------------------------------------------------------------------------------------

def emblem(img, school, cx, cy, ep, gp):
    if school == 'arcanum':
        img.shape(poly(star_poly(cx, cy, 8, 15, 7.5)), ep, bevel=3, base=0.55)
        img.shape(disc(cx, cy, 6), gp, bevel=3, base=0.6, k=1.2)
        img.flat(disc(cx - 1.4, cy - 1.4, 1.5), gp[4])
    elif school == 'ignis':
        outer = poly(spline([(cx + 1, cy - 16), (cx + 5, cy - 8), (cx + 9, cy), (cx + 8, cy + 9), (cx + 2, cy + 15), (cx - 4, cy + 15), (cx - 9, cy + 9), (cx - 8, cy), (cx - 4, cy - 6), (cx - 2, cy - 11)], True))
        img.shape(outer, ep, bevel=4, base=0.5)
        inner = poly(spline([(cx, cy - 4), (cx + 3.5, cy + 2), (cx + 4.5, cy + 8), (cx, cy + 12), (cx - 4.5, cy + 8), (cx - 3, cy + 2)], True))
        img.shape(inner, gp, bevel=3, base=0.6)
        img.flat(disc(cx, cy + 8, 2.2), gp[4])
    elif school == 'terra':
        leaf = poly(spline([(cx, cy - 16), (cx + 8, cy - 8), (cx + 11, cy + 2), (cx + 6, cy + 11), (cx, cy + 15), (cx - 6, cy + 11), (cx - 11, cy + 2), (cx - 8, cy - 8)], True))
        img.shape(leaf, ep, bevel=4, base=0.55)
        img.flat(seg((cx, cy - 12), (cx, cy + 18), 1.8, 1.2), gp[0])
        for k in range(3):
            y = cy - 6 + k * 6
            img.flat(seg((cx, y + 2), (cx - 7, y - 3), 1.2) & leaf, gp[1])
            img.flat(seg((cx, y + 2), (cx + 7, y - 3), 1.2) & leaf, gp[1])
    elif school == 'aer':
        pts = [(cx + (1.5 + t * 1.6) * np.cos(t), cy + (1.5 + t * 1.6) * np.sin(t)) for t in np.linspace(0.2, 3.3 * np.pi, 26)]
        img.shape(pline(pts, 2.4, 4.6), ep, bevel=2, base=0.6, k=0.9)
        img.shape(pline([pts[-1], (pts[-1][0] + 5, pts[-1][1] - 3), (pts[-1][0] + 9, pts[-1][1] - 2)], 4.2, 2.0), ep, bevel=2, base=0.6)
        img.shape(pline([(cx - 12, cy + 12), (cx - 6, cy + 15), (cx + 3, cy + 14)], 2.0, 3.4), ep, bevel=2, base=0.6)
    elif school == 'lumen':
        for k in range(8):
            a = k * np.pi / 4
            r0, r1 = 8.5, 16 if k % 2 == 0 else 13
            p = [(cx + np.cos(a - 0.2) * r0, cy + np.sin(a - 0.2) * r0), (cx + np.cos(a) * r1, cy + np.sin(a) * r1), (cx + np.cos(a + 0.2) * r0, cy + np.sin(a + 0.2) * r0)]
            img.shape(poly(p), ep, bevel=2, base=0.6)
        img.shape(disc(cx, cy, 8.5), ep, bevel=4, base=0.6, k=1.1)
        img.flat(disc(cx - 2, cy - 2, 2.4), gp[4])
    else:
        moon = disc(cx - 2, cy, 13) & ~disc(cx + 4, cy - 3, 10.5)
        img.shape(moon, ep, bevel=4, base=0.6, k=1.1)
        for (sx, sy, r) in ((cx + 9, cy - 8, 3.8), (cx + 12, cy + 5, 2.8), (cx + 4, cy + 12, 2.2)):
            img.shape(poly(star_poly(sx, sy, 4, r, r * 0.3)), gp, bevel=1.5, base=0.7)


def medallion(name, school):
    t = S[school]
    img = Img()
    mp, dp = ramp(t['metal'], 5, 0.08), ramp(t['disc'], 5, 0.07)
    ep, gp = ramp(t['emblem'], 5, 0.08), ramp(t['gem'], 5, 0.08)
    cx, cy = 32, 37
    img.shape(ring(32, 8.5, 3.0, 6.2), mp, bevel=1.8, k=1.1)
    img.shape(disc(cx, cy, 24), mp, bevel=6, base=0.52, k=1.1)
    for k in range(12):
        a = k * np.pi / 6 + 0.26
        rx, ry = cx + np.cos(a) * 21.3, cy + np.sin(a) * 21.3
        img.flat(disc(rx, ry, 1.5), mp[1])
        img.flat(disc(rx - 0.4, ry - 0.4, 0.8), mp[4])
    img.flat(ring(cx, cy, 18.6, 19.9), mp[0])
    img.shape(disc(cx, cy, 18.6), dp, bevel=7, base=0.45, k=1.0, light=(1, 1))
    img.glow(cx, cy, 19, t['glow'], 0.55, only=disc(cx, cy, 18.4).astype(float))
    emblem(img, school, cx, cy, ep, gp)
    arc = ring(cx, cy, 21.5, 23.4) & ((PX - cx) + (PY - cy) < -14) & ((PX - cx) < 6) & ((PY - cy) < 6)
    img.flat(arc, mp[4])
    img.outline(2, 0.30)
    return img.rgb, img.a


# --- Keys ----------------------------------------------------------------------------------------------------------

def bow_masks(school, cx, cy):
    if school == 'arcanum':
        hexp = lambda r: poly([(cx + np.cos(k * np.pi / 3 + 0.5) * r, cy + np.sin(k * np.pi / 3 + 0.5) * r) for k in range(6)])
        return hexp(13), hexp(7)
    if school == 'ignis':
        pts = [(cx + np.cos(a) * 11.5 * (1 + 0.45 * max(0, np.cos(a + 2.35)) ** 3), cy + np.sin(a) * 11.5 * (1 + 0.45 * max(0, np.cos(a + 2.35)) ** 3)) for a in np.linspace(0, 2 * np.pi, 28, endpoint=False)]
        sm = lambda f: poly([(cx + (x - cx) * f, cy + (y - cy) * f) for x, y in pts])
        return sm(1.0), sm(0.5)
    if school == 'terra':
        return ell(cx, cy, 14, 9, -np.pi / 4), ell(cx, cy, 8, 4.2, -np.pi / 4)
    if school == 'aer':
        o = disc(cx - 6, cy, 6.8) | disc(cx + 6, cy, 6.8) | disc(cx, cy - 6, 6.8) | disc(cx, cy + 6, 6.8) | disc(cx, cy, 8)
        return o, disc(cx, cy, 4.8)
    if school == 'lumen':
        spikes = np.zeros((N, N), bool)
        for k in range(8):
            a = k * np.pi / 4
            spikes |= poly([(cx + np.cos(a - 0.22) * 10, cy + np.sin(a - 0.22) * 10), (cx + np.cos(a) * 15, cy + np.sin(a) * 15), (cx + np.cos(a + 0.22) * 10, cy + np.sin(a + 0.22) * 10)])
        return disc(cx, cy, 11.5) | spikes, disc(cx, cy, 6)
    return disc(cx, cy, 12.5) & ~disc(cx + 4, cy - 4, 6.5) | disc(cx - 1, cy + 1, 9), disc(cx, cy, 5.5)


def school_key(name, school):
    t = S[school]
    img = Img()
    mp = ramp(t['metal'], 5, 0.08)
    gp = ramp(t['gem'], 5, 0.08)
    cx, cy = 19, 19
    outer, hole = bow_masks(school, cx, cy)
    img.shape(outer & ~hole, mp, bevel=3.2, base=0.55, k=1.1)
    img.shape(pline([(27, 27), (55, 55)], 6.0, 5.2), mp, bevel=2.6, base=0.55, k=1.1)
    for tt in (0.17, 0.62):
        x, y = 27 + 28 * tt, 27 + 28 * tt
        img.shape(seg((x - 3.2, y + 3.2), (x + 3.2, y - 3.2), 3.0), mp, bevel=1.4, base=0.6)
    img.shape(seg((44, 44), (36, 52), 4.6), mp, bevel=2, base=0.5)
    img.shape(seg((52, 52), (42, 62), 4.6), mp, bevel=2, base=0.5)
    img.shape(seg((55, 55), (56.5, 56.5), 5.4), mp, bevel=2, base=0.6)
    img.shape(disc(30, 30, 3.4), gp, bevel=2.5, base=0.6, k=1.2)
    img.flat(disc(29, 29, 1.0), gp[4])
    img.outline(2, 0.30)
    return img.rgb, img.a


# --- Books -----------------------------------------------------------------------------------------------------------

BOOKS = {
    'coal': ('34343c', '7a7a88', '8a90a4', False),
    'iron': ('8a92a2', 'dde2ea', 'f0e8e0', False),
    'gold': ('d49a1c', 'fff0a0', 'e84a4a', False),
    'diamond': ('2fb4c0', 'b0f6ff', 'ffffff', False),
    'netherite': ('4a3a42', '9a7a88', 'ff7a30', False),
    'forbidden': ('1c1226', '7a2a9a', 'ff2a50', True),
}


def spell_book(name, kind):
    cover, metal, gem, eye = BOOKS[kind]
    rng = rng_for(name)
    img = Img()
    cp, mp, gp = ramp(cover, 5, 0.07), ramp(metal, 5, 0.08), ramp(gem, 5, 0.08)
    pp = ramp('ece2c8', 5, 0.05)
    pages = rect(14, 8, 56, 61)
    img.shape(pages, pp, bevel=2, base=0.55, k=0.8)
    for y in range(11, 59, 3):
        img.flat(rect(50, y, 56, y + 1) & pages, pp[1])
    for x in range(18, 50, 3):
        img.flat(rect(x, 58, x + 1, 61) & pages, pp[1])
    body = rrect(8, 3, 52, 58, 3)
    tex = smooth_noise(rng, 16) * 0.6 + rng.random((N, N)) * 0.4
    img.shape(body, cp, bevel=4, base=0.52, k=1.0, tex=tex, tex_amp=0.2, tilt=0.3)
    img.shape(rect(8, 3, 17, 58) & body, cp, bevel=2, base=0.32, k=0.6, tex=tex, tex_amp=0.1)
    for y in (13, 28, 43):
        img.shape(rect(8, y, 17, y + 3), mp, bevel=1.2, base=0.6)
    frame = rrect(21, 8, 48, 53, 2) & ~rrect(22.6, 9.6, 46.4, 51.4, 1)
    img.flat(frame, mp[2])
    for (px, py, d) in ((8, 3, 1), (52, 3, 2), (8, 58, 3), (52, 58, 4)):
        sx = 1 if px == 8 else -1
        sy = 1 if py == 3 else -1
        tri = poly([(px, py), (px + sx * 11, py), (px, py + sy * 11)])
        img.shape(tri & body, mp, bevel=2, base=0.58, k=1.1)
    cxx, cyy = 34, 30.5
    if eye:
        almond = poly(spline([(cxx - 11, cyy), (cxx - 4, cyy - 6), (cxx + 4, cyy - 6), (cxx + 11, cyy), (cxx + 4, cyy + 6), (cxx - 4, cyy + 6)], True))
        img.shape(ring(cxx, cyy, 12.5, 15) | almond, mp, bevel=2, base=0.5)
        img.shape(almond, gp, bevel=3, base=0.6)
        img.flat(ell(cxx, cyy, 1.6, 5, 0), gp[0])
        img.glow(cxx, cyy, 16, (255, 60, 90), 0.4, only=disc(cxx, cyy, 15).astype(float))
        img.flat(ell(cxx, cyy, 1.6, 5, 0), (20, 6, 14))
        img.flat(disc(cxx - 4, cyy - 1.5, 0.9), gp[4])
    else:
        img.shape(ring(cxx, cyy, 7.2, 10.4), mp, bevel=1.6, base=0.55, k=1.1)
        img.shape(disc(cxx, cyy, 6.6), gp, bevel=3, base=0.6, k=1.2)
        img.flat(disc(cxx - 1.8, cyy - 1.8, 1.6), gp[4])
        for a in (0, np.pi / 2, np.pi, 3 * np.pi / 2):
            img.flat(disc(cxx + np.cos(a) * 12.5, cyy + np.sin(a) * 12.5, 1.5), mp[4])
    img.outline(2, 0.30)
    return img.rgb, img.a


# --- Materials ------------------------------------------------------------------------------------------------------

def dread_essence(name):
    rng = rng_for(name)
    img = Img()
    gl = ramp('b8c8e0', 5, 0.06)
    liq = ramp('5a1c8a', 5, 0.08)
    body = ell(32, 41, 17.5, 16.5) | rrect(26, 13, 38, 30, 2)
    img.shape(rect(24, 9, 40, 14), gl, bevel=1.5, base=0.6)
    img.shape(body, gl, bevel=4, base=0.62, k=0.9)
    inner = (ell(32, 41.5, 14.2, 13.4) | rrect(28.5, 20, 35.5, 32, 1)) & (PY > 24)
    img.shape(inner, liq, bevel=5, base=0.5, k=0.9, light=(1, 1), tex=smooth_noise(rng, 8), tex_amp=0.5)
    sw = spline([(22, 46), (28, 38), (36, 44), (42, 36)], False, 8)
    img.flat(pline(sw, 1.6, 2.4) & inner, liq[4])
    img.flat(pline(spline([(24, 52), (32, 47), (40, 51)], False, 8), 1.4, 1.8) & inner, liq[3])
    img.glow(32, 42, 13, (200, 90, 255), 0.55, only=inner.astype(float))
    for (x, y) in ((27, 33), (36, 36), (30, 47), (38, 49)):
        img.flat(disc(x, y, 1.1), (236, 214, 255))
    img.flat(ring(32, 41, 15.6, 17) & (PX - 32 + PY - 41 < -10) & (PX < 34), (240, 246, 255))
    img.flat(seg((28.5, 17), (28.5, 27), 1.6), (240, 246, 255))
    img.shape(rrect(27, 3, 37, 11, 2), ramp('9a6a3a', 5, 0.07), bevel=2, base=0.55)
    img.flat(rect(24, 12, 40, 14), gl[1])
    img.outline(2, 0.30)
    return img.rgb, img.a


def mana_potion(name, liquid, glow, level):
    """A corked flask; `level` is how high the liquid stands."""
    rng = rng_for(name)
    img = Img()
    gl = ramp('b8c8e0', 5, 0.06)
    liq = ramp(liquid, 5, 0.08)
    body = ell(32, 42, 17, 16) | rrect(26, 14, 38, 32, 2)
    img.shape(rect(24, 10, 40, 15), gl, bevel=1.5, base=0.6)
    img.shape(body, gl, bevel=4, base=0.62, k=0.9)
    inner = (ell(32, 42.5, 13.8, 13) | rrect(28.5, 21, 35.5, 33, 1)) & (PY > level)
    img.shape(inner, liq, bevel=5, base=0.52, k=0.9, light=(1, 1), tex=smooth_noise(rng, 8), tex_amp=0.4)
    img.glow(32, 44, 13, glow, 0.5, only=inner.astype(float))
    for (x, y) in ((27, 40), (37, 45), (31, 50)):
        img.flat(disc(x, y, 1.2) & inner, (255, 255, 255))
    img.flat(ring(32, 42, 15, 16.4) & (PX - 32 + PY - 42 < -10) & (PX < 34), (240, 246, 255))
    img.shape(rrect(27, 4, 37, 12, 2), ramp('9a6a3a', 5, 0.07), bevel=2, base=0.55)
    img.outline(2, 0.30)
    return img.rgb, img.a


def nether_star_fragment(name):
    img = Img()
    shard = star_poly(32, 32, 4, 27, 8, rot=-1.1)
    img.shape(poly(shard), ramp('e8e4c0', 5, 0.07), bevel=4, base=0.62)
    img.flat(disc(30, 30, 3), (255, 255, 255))
    img.outline(2, 0.30)
    return img.rgb, img.a


def ember(name):
    rng = rng_for(name)
    img = Img()
    cp = ramp('3a3238', 5, 0.06)
    lump = poly(spline([(12, 44), (16, 30), (28, 24), (42, 26), (52, 36), (52, 48), (42, 56), (24, 57), (14, 52)], True))
    img.shape(lump, cp, bevel=6, base=0.5, k=1.1, tex=smooth_noise(rng, 12), tex_amp=0.35)
    op = ramp('ff8a1c', 5, 0.08)
    cracks = [[(20, 36), (28, 42), (26, 50)], [(28, 42), (38, 40), (46, 46)], [(38, 40), (40, 31)], [(30, 31), (28, 42)]]
    for c in cracks:
        m = pline(spline(c, False, 6), 2.6, 1.6) & lump
        img.glow(32, 42, 20, (255, 120, 30), 0.12, only=lump.astype(float))
        img.flat(m, op[3])
        img.flat(pline(spline(c, False, 6), 1.2) & lump, op[4])
    img.flat(disc(28, 42, 3.2), (255, 232, 150))
    img.flat(disc(28, 42, 1.8), (255, 250, 220))
    flame = poly(spline([(32, 8), (38, 17), (41, 25), (36, 30), (28, 30), (24, 24), (27, 17)], True))
    img.shape(flame, op, bevel=3, base=0.55)
    img.flat(poly(spline([(32, 16), (35, 23), (34, 29), (30, 29), (28, 23)], True)), (255, 226, 120))
    for (x, y) in ((14, 18), (50, 14), (46, 24), (10, 28)):
        img.flat(disc(x, y, 1.3), op[4])
    img.outline(2, 0.28)
    return img.rgb, img.a


def light_shard(name):
    img = Img()
    gp = ramp('ffe9a0', 5, 0.07)
    outline = [(32, 3), (43, 15), (46, 40), (34, 61), (21, 45), (20, 17)]
    shard = poly(outline)
    img.shape(shard, gp, bevel=3, base=0.55)
    left = poly([(32, 3), (20, 17), (21, 45), (34, 61), (32, 30)])
    right = poly([(32, 3), (43, 15), (46, 40), (34, 61), (32, 30)])
    img.flat(left & shard, gp[3])
    img.flat(right & shard, gp[1])
    img.flat(poly([(32, 3), (43, 15), (32, 30), (20, 17)]) & shard, gp[4])
    img.flat(seg((32, 30), (34, 61), 1.2) & shard, gp[2])
    img.glow(32, 30, 18, (255, 250, 220), 0.7, only=shard.astype(float))
    img.flat(poly([(30, 12), (34, 12), (33, 26), (31, 26)]), (255, 255, 250))
    img.outline(2, 0.30, lift=(10, 6, 0))
    for (x, y, r) in ((9, 14, 4), (56, 28, 3), (50, 54, 4)):
        img.sparkle(x, y, r, (255, 250, 210))
    return img.rgb, img.a


def living_root(name):
    rng = rng_for(name)
    img = Img()
    bp = ramp('7a5230', 5, 0.065)
    gp = ramp('5fb050', 5, 0.07)
    path = spline([(10, 58), (20, 46), (16, 34), (28, 26), (42, 30), (50, 16)], False, 10)
    img.shape(pline(path, 8.5, 4.6), bp, bevel=3.4, base=0.52, k=1.1, tex=smooth_noise(rng, 16), tex_amp=0.4)
    img.shape(pline(spline([(18, 48), (8, 46), (6, 38)], False, 8), 3.4, 1.8), bp, bevel=1.5, base=0.5)
    img.shape(pline(spline([(34, 28), (40, 40), (48, 46)], False, 8), 3.2, 1.6), bp, bevel=1.5, base=0.5)
    for c in ((20, 44), (30, 26), (14, 36)):
        img.shape(ell(c[0], c[1], 5, 2.8, 0.6), gp, bevel=2, base=0.5)
    img.flat(pline(spline([(12, 54), (21, 44), (17, 34)], False, 8), 1.0), bp[4])
    for (cx, cy, a) in ((52, 12, -0.9), (47, 15, 0.2), (56, 18, -0.2)):
        plant = ell(cx, cy, 6.5, 3.2, a)
        img.shape(plant, gp, bevel=2.4, base=0.6, tilt=0.2)
        img.flat(seg((cx - np.cos(a) * 5, cy - np.sin(a) * 5), (cx + np.cos(a) * 5, cy + np.sin(a) * 5), 0.9) & plant, gp[1])
    img.flat(disc(24, 36, 1.5), (150, 255, 160))
    img.outline(2, 0.28)
    return img.rgb, img.a


def rune_fragment(name):
    rng = rng_for(name)
    img = Img()
    sp = ramp('7c7a8a', 5, 0.065)
    shard = poly([(14, 18), (28, 6), (46, 9), (55, 26), (47, 50), (32, 59), (15, 47), (9, 31)])
    img.shape(shard, sp, bevel=5, base=0.52, k=1.1, tex=smooth_noise(rng, 10), tex_amp=0.3)
    img.flat(poly([(28, 6), (46, 9), (40, 22), (24, 18)]) & shard, sp[3])
    img.flat(poly([(55, 26), (47, 50), (32, 59), (40, 38)]) & shard, sp[1])
    for c in ([(14, 18), (22, 28), (20, 38)], [(46, 9), (42, 18)], [(47, 50), (40, 44)]):
        img.flat(pline(c, 1.4) & shard, sp[0])
    cy = ramp('7ae8ff', 5, 0.08)
    img.glow(32, 33, 17, (90, 220, 255), 0.55, only=shard.astype(float))
    img.flat(seg((32, 48), (32, 18), 3.4, 3.0), cy[2])
    img.flat(seg((32, 33), (23, 21), 3.0), cy[2])
    img.flat(seg((32, 33), (41, 21), 3.0), cy[2])
    img.flat(seg((32, 46), (32, 20), 1.4), cy[4])
    img.flat(seg((32, 33), (24, 22), 1.2), cy[4])
    img.flat(seg((32, 33), (40, 22), 1.2), cy[4])
    img.outline(2, 0.28)
    return img.rgb, img.a


def storm_feather(name):
    img = Img()
    fp = ramp('eaf0ff', 5, 0.06)
    yp = ramp('ffd83a', 5, 0.07)
    spine = spline([(9, 58), (23, 43), (38, 27), (54, 8)], False, 12)
    pts = np.array(spine)
    tang = np.gradient(pts, axis=0)
    tang /= np.linalg.norm(tang, axis=1, keepdims=True)
    norm = np.stack([-tang[:, 1], tang[:, 0]], axis=1)
    tt = np.linspace(0, 1, len(pts))
    wv = np.sin(np.pi * np.clip(tt * 1.05 + 0.02, 0, 1)) ** 0.75 * 12.5 + 1.0
    left = [tuple(p + n * w) for p, n, w in zip(pts, norm, wv)]
    right = [tuple(p - n * w * 0.9) for p, n, w in zip(pts, norm, wv)]
    vane = poly(left + right[::-1])
    for k in range(2, len(pts) - 6, 5):   # barbs: little notches in the edges
        for side, off in ((left, 1), (right, -1)):
            vane &= ~disc(side[k][0], side[k][1], 1.5)
    img.shape(vane, fp, bevel=3, base=0.55, tilt=0.3)
    half = poly(right + list(pts[::-1]))
    img.flat(half & vane, fp[1])
    img.flat(pline(spine, 2.0, 1.2), (120, 130, 150))
    img.flat(pline(spine, 1.0, 0.8), (230, 236, 250))
    bolt = poly([(36, 18), (44, 18), (39, 29), (45, 29), (31, 47), (35, 34), (29, 34)])
    img.shape(bolt, yp, bevel=2, base=0.6, k=1.2)
    img.flat(poly([(37, 20), (41, 20), (37, 30)]), yp[4])
    img.outline(2, 0.30)
    return img.rgb, img.a


def umbral_ash(name):
    rng = rng_for(name)
    img = Img()
    ap = ramp('4c4660', 5, 0.06)
    heap = poly(spline([(6, 57), (10, 49), (18, 42), (26, 36), (32, 31), (40, 35), (48, 42), (55, 49), (59, 57)], True))
    heap &= PY <= 57
    img.shape(heap, ap, bevel=6, base=0.5, k=1.1, tex=smooth_noise(rng, 20), tex_amp=0.5, dither=0.3)
    for _ in range(46):
        x, y = int(rng.integers(8, 56)), int(rng.integers(32, 56))
        if heap[y, x]:
            img._px(x, y, ap[4] if rng.random() < 0.5 else ap[0])
    vp = ramp('a074ff', 5, 0.08)
    for (x, y) in ((22, 48), (34, 40), (43, 50), (29, 53), (49, 54)):
        img.flat(disc(x, y, 1.6), vp[3])
        img._px(x, y, (236, 220, 255))
    for (c, w) in (([(30, 28), (27, 22), (31, 17)], 2.4), ([(40, 31), (43, 26), (40, 22)], 1.8)):
        img.shape(pline(spline(c, False, 8), w, 1.0), ap, bevel=1.2, base=0.8)
    img.outline(2, 0.28)
    return img.rgb, img.a


# --- Branches -------------------------------------------------------------------------------------------------------

BRANCHES = {
    'atriplex': ('8a8070', '9cb0a0', 'e8f2ec'), 'celtis': ('7a6e62', '4f7a35', None), 'echinacea': ('4f7a35', '4f7a35', 'd273b2'),
    'fraxinus': ('9c9a8a', '6e9a45', None), 'genista': ('6e5a2e', 'b9a238', 'ffe45a'), 'photinia': ('5a3a2a', 'b0402f', 'ff8a4a'),
    'stevia': ('5e7a34', '7fbf4f', 'f6f2a0'), 'vitex': ('4a3a4f', '7b5a9c', 'd6b4ff'),
}


def branch(name, kind):
    bark_c, leaf_c, bloom_c = BRANCHES[kind]
    rng = rng_for(name)
    img = Img()
    bp, lp = ramp(bark_c, 5, 0.06), ramp(leaf_c, 5, 0.07)
    T = lambda q: (30 + (q[0] - 30) * 0.82, 40 + (q[1] - 40) * 0.82)
    main = spline([T(q) for q in [(7, 58), (18, 47), (28, 38), (39, 25), (51, 11)]], False, 10)
    img.shape(pline(main, 6.0, 3.0), bp, bevel=2.4, base=0.52, k=1.1, tex=smooth_noise(rng, 16), tex_amp=0.45)
    twigs = [([(20, 45), (15, 36), (11, 28)], 2.8), ([(31, 35), (41, 38), (49, 36)], 2.6), ([(40, 24), (34, 14), (31, 6)], 2.4)]
    for pts, w in twigs:
        img.shape(pline(spline([T(q) for q in pts], False, 8), w, 1.4), bp, bevel=1.4, base=0.52)
    img.flat(pline(main, 1.0, 0.8) & ~ndi.binary_erosion(pline(main, 6.0, 3.0), iterations=2), bp[4])
    tips = [(51, 11, -0.9), (11, 28, -2.2), (49, 36, -0.1), (31, 6, -1.6)]
    for (x, y, a) in tips:
        x, y = T((x, y))
        for k, da in enumerate((-0.7, 0.0, 0.7)):
            ang = a + da
            cx, cy = x + np.cos(ang) * 5.5, y + np.sin(ang) * 5.5
            lf = ell(cx, cy, 6.2, 3.1, ang)
            img.shape(lf, lp, bevel=2.2, base=0.55 + 0.08 * (k - 1), tilt=0.25)
            img.flat(seg((x, y), (cx + np.cos(ang) * 4, cy + np.sin(ang) * 4), 0.9) & lf, lp[1])
    if bloom_c:
        bl = ramp(bloom_c, 5, 0.08)
        for (x, y) in [T(q) for q in ((52, 5), (14, 21), (50, 28), (36, 6))]:
            for k in range(5):
                a = k * 2 * np.pi / 5 - 1.57
                img.flat(disc(x + np.cos(a) * 2.5, y + np.sin(a) * 2.5, 1.7), bl[3])
            img.flat(disc(x, y, 1.6), (255, 226, 110) if kind != 'atriplex' else (250, 240, 170))
    img.outline(2, 0.28)
    return img.rgb, img.a


# --- Wands ------------------------------------------------------------------------------------------------------------

H0 = np.array([6.0, 58.0])
DIR = np.array([0.7071, -0.7071])
WAND_LEN = {'mini': 28, 'small': 38, 'medium': 50, 'large': 62}
TIP_R = {'mini': 4.6, 'small': 5.6, 'medium': 6.6, 'large': 7.6}


def along(t):
    return tuple(H0 + DIR * t)


def wand_shaft(name, size, style):
    rng = rng_for(name)
    L = WAND_LEN[size]
    img = Img()
    wp = ramp('9c6b3a', 5, 0.06)
    gp = ramp('e8b830', 5, 0.08)
    lp = ramp('5a3a28', 5, 0.06)
    dx, dy = PX - H0[0], PY - H0[1]
    s_ = dx * DIR[0] + dy * DIR[1]
    c_ = dx * -DIR[1] + dy * DIR[0]
    grain = 0.5 + 0.5 * np.sin(c_ * 1.3 + 2.4 * smooth_noise(rng, 6))
    end = L
    if style == 'thin':
        shaft = pline([along(0), along(end)], 4.4, 3.4)
        img.shape(shaft, wp, bevel=2.2, base=0.52, k=1.1, tex=grain, tex_amp=0.35)
        wrap = pline([along(3), along(15)], 5.0)
        img.shape(wrap, lp, bevel=2, base=0.5, tex=(np.sin(s_ * 0.9) * 0.5 + 0.5), tex_amp=0.4)
        img.shape(disc(*along(-1.5), 3.4), gp, bevel=2.4, base=0.58, k=1.2)
        img.shape(seg(along(end - 4), along(end - 1.5), 6.0), gp, bevel=1.5, base=0.58)
    elif style == 'thick':
        shaft = pline([along(0), along(end)], 8.0, 6.2)
        img.shape(shaft, wp, bevel=3.4, base=0.52, k=1.1, tex=grain, tex_amp=0.35)
        wrap = pline([along(3), along(min(20, end * 0.5))], 8.6)
        img.shape(wrap, lp, bevel=3, base=0.5, tex=(np.sin(s_ * 0.8) * 0.5 + 0.5), tex_amp=0.45)
        for t in (min(20, end * 0.5) + 1.5, end - 6):
            img.shape(seg(along(t - 1.2), along(t + 1.2), 9.6), gp, bevel=1.4, base=0.58)
        img.shape(disc(*along(-1.8), 5.0), gp, bevel=3, base=0.58, k=1.2)
        img.shape(seg(along(end - 3.5), along(end - 1), 9.0), gp, bevel=1.5, base=0.58)
    elif style == 'smooth':
        shaft = pline([along(0), along(end)], 5.8, 4.2)
        img.shape(shaft, wp, bevel=2.6, base=0.56, k=1.2, tex=grain, tex_amp=0.12)
        img.flat(seg(along(5), along(end - 4), 1.0) & shaft & (c_ < -0.6), wp[4])
        for t in (9, end * 0.48, end - 6):
            img.shape(seg(along(t - 1.4), along(t + 1.4), 7.4 if t < 20 else 6.2), gp, bevel=1.4, base=0.58)
        img.shape(disc(*along(-1.5), 4.2), gp, bevel=2.8, base=0.58, k=1.2)
        img.flat(disc(along(-2.2)[0], along(-2.2)[1], 1.0), gp[4])
        img.shape(seg(along(end - 3.5), along(end - 1), 6.4), gp, bevel=1.5, base=0.58)
    else:
        jitter = [0.0, 2.2, -1.8, 2.0, -1.4, 0.0]
        ts = np.linspace(0, end, len(jitter))
        pts = [tuple(H0 + DIR * t + np.array([-DIR[1], DIR[0]]) * j) for t, j in zip(ts, jitter)]
        shaft = pline(spline(pts, False, 8), 6.6, 4.0)
        img.shape(shaft, wp, bevel=2.6, base=0.5, k=1.2, tex=grain, tex_amp=0.5)
        for t in (end * 0.3, end * 0.62):
            p = pts[min(len(pts) - 1, int(t / end * (len(pts) - 1)))]
            img.shape(disc(p[0] + 1, p[1] - 1, 3.0), wp, bevel=2, base=0.4)
        for (t, side) in ((end * 0.38, -1), (end * 0.72, 1)):
            b = np.array(along(t)) + np.array([-DIR[1], DIR[0]]) * (jitter[2] if t < end * 0.5 else jitter[3])
            nrm = np.array([-DIR[1], DIR[0]]) * side
            e = b + nrm * 8 + DIR * 3
            img.shape(pline(spline([tuple(b), tuple(b + nrm * 4 + DIR * 1), tuple(e)], False, 6), 3.0, 1.4), wp, bevel=1.2, base=0.5)
            lg = ramp('5fa04a', 5, 0.07)
            lf = ell(e[0] + nrm[0] * 2, e[1] + nrm[1] * 2, 4.4, 2.2, np.arctan2(nrm[1], nrm[0]))
            img.shape(lf, lg, bevel=1.6, base=0.6)
        for off in (-3.6, 3.6):
            a0 = np.array(along(end - 5)) + np.array([-DIR[1], DIR[0]]) * off * 0.7
            a1 = np.array(along(end + 1)) + np.array([-DIR[1], DIR[0]]) * off * 1.1
            img.shape(seg(tuple(a0), tuple(a1), 2.4, 1.6), wp, bevel=1, base=0.5)
        img.shape(disc(*along(-1.5), 3.8), wp, bevel=2.4, base=0.45)
    img.outline(2, 0.30)
    return img.rgb, img.a


def wand_tip(name, size):
    L, r = WAND_LEN[size], TIP_R[size]
    cx, cy = along(L + r * 0.45)
    img = Img()
    gray = np.array([(78, 78, 82), (140, 140, 144), (196, 196, 200), (236, 236, 238), (255, 255, 255)], float)
    halo = disc(cx, cy, r + 2.6) & ~disc(cx, cy, r)
    img.flat(halo, (190, 190, 190), 0.0)
    img.shape(disc(cx, cy, r), gray, bevel=r * 0.7, base=0.58, k=1.3)
    img.flat(disc(cx - r * 0.35, cy - r * 0.35, max(1.1, r * 0.22)), (255, 255, 255))
    img.flat(disc(cx + r * 0.3, cy + r * 0.3, r * 0.2), gray[1])
    img.outline(2, 0.42, lift=(0, 0, 0))
    for (ox, oy) in ((r + 4, -r), (-r - 3, -r - 1), (r + 2, r + 2)):
        x, y = int(cx + ox), int(cy + oy)
        if 3 <= x <= 60 and 3 <= y <= 60:
            img.sparkle(x, y, 2, (240, 240, 240))
    return img.rgb, img.a


def forbidden_wand(name):
    rng = rng_for(name)
    img = Img()
    dp = ramp('2e2438', 5, 0.06)
    vp = ramp('a050e8', 5, 0.08)
    pts = [(8, 57), (17, 49), (22, 40), (31, 34), (37, 25), (47, 17)]
    path = spline(pts, False, 10)
    img.shape(pline(path, 6.2, 3.4), dp, bevel=2.4, base=0.5, k=1.2, tex=smooth_noise(rng, 14), tex_amp=0.5)
    for (t, w) in ((0.25, 7), (0.5, 6)):
        p = path[int(len(path) * t)]
        img.shape(disc(p[0], p[1], w / 2 - 0.6), dp, bevel=2, base=0.4)
    for (x, y) in ((13, 52), (25, 39), (34, 31)):
        img.flat(disc(x, y, 1.2), (255, 60, 90))
    for (a0, a1) in (((44, 22), (52, 24)), ((46, 18), (54, 12))):
        img.shape(seg(a0, a1, 2.6, 1.4), dp, bevel=1, base=0.5)
    gem = poly([(52, 3), (58, 9), (55, 19), (49, 21), (44, 14), (46, 7)])
    img.glow(51, 12, 15, (190, 90, 255), 0.7, only=disc(51, 12, 15).astype(float) * (~gem))
    img.shape(gem, vp, bevel=3, base=0.55)
    img.flat(poly([(52, 3), (58, 9), (51, 13), (46, 7)]) & gem, vp[4])
    img.flat(poly([(51, 13), (58, 9), (55, 19), (49, 21)]) & gem, vp[1])
    img.flat(disc(50.5, 9, 1.4), (250, 235, 255))
    img.outline(2, 0.30)
    img.sparkle(58, 24, 3, (220, 170, 255))
    return img.rgb, img.a


# --- Uniforms -----------------------------------------------------------------------------------------------------------

def cloth(img, mask, cp, rng, base=0.52, bevel=4.0):
    tex = smooth_noise(rng, 16) * 0.5 + rng.random((N, N)) * 0.5
    img.shape(mask, cp, bevel=bevel, base=base, k=1.0, tex=tex, tex_amp=0.2, tilt=0.35, dither=0.2)


def fold(img, pts, color, w=1.2):
    img.flat(pline(spline(pts, False, 8), w, w * 0.7), color)


def gem(img, x, y, r, gp):
    img.shape(disc(x, y, r), gp, bevel=r * 0.8, base=0.58, k=1.3)
    img.flat(disc(x - r * 0.35, y - r * 0.35, max(0.8, r * 0.3)), gp[4])


def chest_mark(img, school, x, y, ep, gp):
    if school == 'arcanum':
        img.shape(poly(star_poly(x, y, 8, 6.5, 3.2)), ep, bevel=1.6, base=0.6)
    elif school == 'ignis':
        img.shape(poly(spline([(x, y - 7), (x + 4, y - 1), (x + 4, y + 4), (x, y + 7), (x - 4, y + 4), (x - 3, y - 2)], True)), ep, bevel=2, base=0.6)
    elif school == 'terra':
        img.shape(poly(spline([(x, y - 7), (x + 5, y - 1), (x + 3, y + 5), (x, y + 7), (x - 3, y + 5), (x - 5, y - 1)], True)), ep, bevel=2, base=0.6)
    elif school == 'aer':
        pts = [(x + (0.8 + t * 0.9) * np.cos(t), y + (0.8 + t * 0.9) * np.sin(t)) for t in np.linspace(0.2, 3.2 * np.pi, 18)]
        img.shape(pline(pts, 1.8, 3.0), ep, bevel=1.2, base=0.62)
    elif school == 'lumen':
        img.shape(poly(star_poly(x, y, 8, 7, 3.0)), ep, bevel=1.6, base=0.6)
    else:
        img.shape(disc(x - 1, y, 6) & ~disc(x + 2, y - 2, 5), ep, bevel=2, base=0.6)


def hood(name, school):
    t = S[school]
    rng = rng_for(name)
    img = Img()
    cp, tp, gp = ramp(t['cloth'], 5, 0.07), ramp(t['trim'], 5, 0.08), ramp(t['gem'], 5, 0.08)
    outer = soft(poly(spline([(8, 57), (7, 46), (11, 33), (18, 20), (28, 10), (40, 6), (52, 5), (58, 7), (50, 12), (46, 20), (48, 30), (54, 40), (58, 50), (58, 57)], True, 6)))
    outer &= PY <= 57
    cloth(img, outer, cp, rng)
    opening = ell(32.5, 36, 11.5, 13.5)
    img.shape(opening, cp, bevel=6, base=0.18, k=0.8, light=(1, 1), tex=rng.random((N, N)), tex_amp=0.1)
    ringm = ell(32.5, 36, 14.2, 16.6) & ~ell(32.5, 36, 11.4, 13.4) & outer
    img.shape(ringm, tp, bevel=1.6, base=0.55, k=1.1)
    img.shape(rect(8, 50, 59, 57) & outer, tp, bevel=2, base=0.55, k=1.1)
    fold(img, [(20, 24), (15, 36), (14, 46)], cp[1])
    fold(img, [(47, 22), (52, 34), (54, 44)], cp[1])
    fold(img, [(34, 9), (42, 8), (52, 6)], cp[3], 1.0)
    gem(img, 33, 53.5, 3.1, gp)
    img.outline(2, 0.30)
    return img.rgb, img.a


def robe(name, school):
    t = S[school]
    rng = rng_for(name)
    img = Img()
    cp, tp, gp, ep = ramp(t['cloth'], 5, 0.07), ramp(t['trim'], 5, 0.08), ramp(t['gem'], 5, 0.08), ramp(t['emblem'], 5, 0.08)
    body = soft(poly([(24, 7), (40, 7), (49, 11), (58, 18), (61, 33), (58, 48), (47, 48), (46, 38), (46, 58), (18, 58), (18, 38), (17, 48), (6, 48), (3, 33), (6, 18), (15, 11)]), 1.2)
    cloth(img, body, cp, rng)
    img.flat(ell(32, 8, 7.5, 6) & (PY < 13), cp[0] * 0.8)
    img.shape(ell(32, 9, 10.5, 8.2) & ~ell(32, 8.4, 7.4, 5.6) & body, tp, bevel=1.5, base=0.55, k=1.1)
    img.shape(rect(6, 43, 17, 49) & body, tp, bevel=1.6, base=0.55, k=1.1)
    img.shape(rect(47, 43, 58, 49) & body, tp, bevel=1.6, base=0.55, k=1.1)
    img.shape(rect(18, 38, 46, 44) & body, tp, bevel=1.8, base=0.55, k=1.1)
    img.shape(rect(18, 54, 46, 59) & body, tp, bevel=1.6, base=0.55, k=1.1)
    img.flat(seg((32, 14), (32, 38), 1.0), cp[1])
    fold(img, [(24, 46), (23, 51), (24, 54)], cp[1])
    fold(img, [(40, 46), (41, 51), (40, 54)], cp[1])
    fold(img, [(11, 24), (9, 33), (10, 41)], cp[1])
    fold(img, [(53, 24), (55, 33), (54, 41)], cp[1])
    gem(img, 32, 41, 3.4, gp)
    chest_mark(img, school, 32, 27, ep, gp)
    img.outline(2, 0.30)
    return img.rgb, img.a


def leggings(name, school):
    t = S[school]
    rng = rng_for(name)
    img = Img()
    cp, tp, gp = ramp(t['cloth'], 5, 0.07), ramp(t['trim'], 5, 0.08), ramp(t['gem'], 5, 0.08)
    legs = rect(13, 8, 51, 26) | poly([(13, 24), (31, 24), (29.5, 58), (14, 58)]) | poly([(33, 24), (51, 24), (50, 58), (34.5, 58)])
    body = soft(legs, 1.2)
    cloth(img, body, cp, rng)
    img.shape(rect(13, 8, 51, 16) & body, tp, bevel=2, base=0.55, k=1.1)
    img.shape(rect(13, 51, 31, 58) & body, tp, bevel=1.8, base=0.55, k=1.1)
    img.shape(rect(33, 51, 51, 58) & body, tp, bevel=1.8, base=0.55, k=1.1)
    fold(img, [(22, 26), (21, 36), (22, 46)], cp[1])
    fold(img, [(42, 26), (43, 36), (42, 46)], cp[1])
    fold(img, [(27, 26), (27, 38), (26, 48)], cp[3], 1.0)
    img.flat(seg((32, 25), (32, 33), 1.2), cp[0])
    gem(img, 32, 12, 3.2, gp)
    img.outline(2, 0.30)
    return img.rgb, img.a


def boots(name, school):
    t = S[school]
    rng = rng_for(name)
    img = Img()
    cp, tp, gp = ramp(t['cloth'], 5, 0.07), ramp(t['trim'], 5, 0.08), ramp(t['gem'], 5, 0.08)
    sole = ramp('3a2a22', 5, 0.06)

    def one(dx, dy, cpr, front):
        pts = [(12, 9), (30, 9), (31, 32), (40, 37), (52, 36), (58, 43), (55, 52), (12, 52)]
        m = soft(poly([(x + dx, y + dy) for x, y in pts]), 1.3)
        cloth(img, m, cpr, rng, base=0.52 if front else 0.4, bevel=3.4)
        img.shape(rect(12 + dx, 9 + dy, 31 + dx, 17 + dy) & m, tp, bevel=1.8, base=0.55 if front else 0.42, k=1.1)
        img.shape(rect(12 + dx, 48 + dy, 59 + dx, 53 + dy) & m, sole, bevel=1.6, base=0.5)
        fold(img, [(14 + dx, 24 + dy), (15 + dx, 34 + dy), (14 + dx, 44 + dy)], cpr[1])
        if front:
            gem(img, 22 + dx, 30 + dy, 3.0, gp)
            img.flat(seg((34 + dx, 40 + dy), (50 + dx, 38 + dy), 1.0), cpr[3])
    one(-3, -5, cp * 0.78, False)
    img.outline(1, 0.30)
    one(5, 3, cp, True)
    img.outline(2, 0.30)
    return img.rgb, img.a


# --- Registry ---------------------------------------------------------------------------------------------------------------

def all_items():
    d = {}
    for sc in S:
        d['artifact_' + sc] = (lambda n, sc=sc: medallion(n, sc))
        d['school_key_' + sc] = (lambda n, sc=sc: school_key(n, sc))
        d['uniform_%s_hood' % sc] = (lambda n, sc=sc: hood(n, sc))
        d['uniform_%s_robe' % sc] = (lambda n, sc=sc: robe(n, sc))
        d['uniform_%s_leggings' % sc] = (lambda n, sc=sc: leggings(n, sc))
        d['uniform_%s_boots' % sc] = (lambda n, sc=sc: boots(n, sc))
    for k in BOOKS:
        d[k + '_spell_book'] = (lambda n, k=k: spell_book(n, k))
    for k in BRANCHES:
        d[k + '_branch'] = (lambda n, k=k: branch(n, k))
    for n, liquid, glow, level in (('potio_minor', '2f78d8', (110, 190, 255), 40), ('potio_maior', '2546c8', (90, 140, 255), 27),
                                   ('elixir', 'b03aa8', (255, 130, 240), 25), ('potio_growth', '2f9a58', (130, 255, 160), 27)):
        d[n] = (lambda m, liquid=liquid, glow=glow, level=level: mana_potion(m, liquid, glow, level))
    d['nether_star_fragment'] = nether_star_fragment
    d.update({'dread_essence': dread_essence, 'ember': ember, 'light_shard': light_shard, 'living_root': living_root,
              'rune_fragment': rune_fragment, 'storm_feather': storm_feather, 'umbral_ash': umbral_ash, 'forbidden_wand': forbidden_wand})
    for size in WAND_LEN:
        d['wand_tip_' + size] = (lambda n, size=size: wand_tip(n, size))
        for style in ('thin', 'thick', 'smooth', 'branchy'):
            d['wand_%s_%s' % (size, style)] = (lambda n, size=size, style=style: wand_shaft(n, size, style))
    return d
