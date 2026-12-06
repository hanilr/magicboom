"""Engine for the creature skins and armor layers (owner decision, 2026-12-06: "draw the mobs and armor
from zero, more realistic, pleasing to the eye"). Used by mob_skins.py and armor_skins.py.

A skin is a Sheet in vanilla pixel units (64x64 or 64x32) drawn at S times the resolution. Each
cuboid of a model is a box() whose six faces are painted one by one by a function that gets a Face:
the face has its size in vanilla pixels, and everything on it (materials, eyes, trim) is placed in
those units, so the art keeps its proportions at any S. Needs numpy and scipy.
"""
import os
import struct
import zlib

import numpy as np
from scipy import ndimage as ndi

from art64 import ramp, rank01, rng_for, hexc, mix

S = 4
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom', 'textures')

FACE_LIGHT = {'top': 1.14, 'front': 1.0, 'left': 0.92, 'right': 0.86, 'back': 0.78, 'bottom': 0.6}


def _fit(z, H, W):
    z = z[:H, :W]
    return np.pad(z, ((0, H - z.shape[0]), (0, W - z.shape[1])), mode='edge')


def cnoise(rng, W, H, cw, ch):
    """Smooth noise with cells of about cw x ch vanilla pixels."""
    gx = max(2, int(round(W / S / cw)) + 1)
    gy = max(2, int(round(H / S / ch)) + 1)
    g = rng.random((gy, gx))
    return _fit(ndi.zoom(g, (H / gy, W / gx), order=3, mode='nearest'), H, W)


class Face:
    def __init__(self, name, w, h, part=''):
        self.name, self.w, self.h, self.part = name, w, h, part
        self.W, self.H = int(round(w * S)), int(round(h * S))
        yy, xx = np.mgrid[0:self.H, 0:self.W]
        self.x, self.y = (xx + 0.5) / S, (yy + 0.5) / S
        self.rgb = np.zeros((self.H, self.W, 3))
        self.a = np.ones((self.H, self.W))

    # masks in vanilla units
    def rect(self, x0, y0, x1, y1):
        return (self.x >= x0) & (self.x < x1) & (self.y >= y0) & (self.y < y1)

    def disc(self, cx, cy, r):
        return (self.x - cx) ** 2 + (self.y - cy) ** 2 <= r * r

    def ell(self, cx, cy, rx, ry):
        return ((self.x - cx) / rx) ** 2 + ((self.y - cy) / ry) ** 2 <= 1

    def line(self, p0, p1, t=0.3):
        p0, p1 = np.array(p0, float), np.array(p1, float)
        d = p1 - p0
        ll = max(float(d @ d), 1e-9)
        k = np.clip(((self.x - p0[0]) * d[0] + (self.y - p0[1]) * d[1]) / ll, 0, 1)
        return np.hypot(self.x - (p0[0] + k * d[0]), self.y - (p0[1] + k * d[1])) <= t / 2

    def poly(self, pts):
        pts = np.asarray(pts, float)
        m = np.zeros((self.H, self.W), bool)
        x0, y0 = pts[:, 0], pts[:, 1]
        x1, y1 = np.roll(x0, -1), np.roll(y0, -1)
        for a, b, c, d in zip(x0, y0, x1, y1):
            if b == d:
                continue
            cond = ((b <= self.y) & (self.y < d)) | ((d <= self.y) & (self.y < b))
            m ^= cond & (self.x < a + (self.y - b) * (c - a) / (d - b))
        return m

    def fill(self, mask, color, alpha=1.0):
        self.rgb[mask] = self.rgb[mask] * (1 - alpha) + np.array(color, float) * alpha

    def glow(self, mask, color, radius=0.8, strength=0.5):
        """The colour of a lit shape bleeding a little into what is round it."""
        soft = ndi.gaussian_filter(mask.astype(float), radius * S)
        k = np.clip(soft * 2.0, 0, 1)[..., None] * strength
        self.rgb = self.rgb * (1 - k) + np.array(color, float) * k

    def material(self, kind, rp, rng, part_ramp=None):
        self.rgb = rp[material_idx(kind, self.W, self.H, rng, self.x, self.y)]

    def light(self, strength=1.0):
        f = FACE_LIGHT.get(self.name, 1.0)
        f = 1 + (f - 1) * strength
        grad = 1 + (0.5 - self.y / self.h) * 0.10 * strength
        edge_l = np.minimum(self.x, self.y)
        edge_r = np.minimum(self.w - self.x, self.h - self.y)
        edge = np.where(edge_l < 0.5, 1.06, np.where(edge_r < 0.5, 0.90, 1.0))
        self.rgb = np.clip(self.rgb * (f * grad * edge)[..., None], 0, 255)


def material_idx(kind, W, H, rng, X, Y):
    u = lambda cw, ch: cnoise(rng, W, H, cw, ch)
    if kind == 'stone':
        f = 0.5 * u(3, 3) + 0.3 * u(1.2, 1.2) + 0.2 * u(0.45, 0.45)
        idx = np.digitize(rank01(f), [0.10, 0.32, 0.72, 0.92])
        idx = np.where(np.abs(u(2.4, 2.4) - 0.5) < 0.016, 0, idx)
    elif kind == 'cloth':
        weave = (((X * 2).astype(int) + (Y * 2).astype(int)) % 2) * 0.05
        f = 0.42 * u(2.6, 9) + 0.30 * u(1.0, 4) + 0.28 * u(0.5, 0.5) + weave
        idx = np.digitize(rank01(f), [0.12, 0.34, 0.74, 0.93])
    elif kind == 'hide':
        f = 0.55 * u(3, 3) + 0.30 * u(1, 1) + 0.15 * u(0.35, 0.35)
        idx = np.digitize(rank01(f), [0.10, 0.30, 0.74, 0.94])
    elif kind == 'bark':
        f = 0.65 * u(0.8, 7) + 0.35 * u(2.5, 2.5)
        idx = np.digitize(rank01(f), [0.16, 0.38, 0.72, 0.92])
    elif kind == 'fur':
        f = 0.45 * u(0.5, 2.0) + 0.35 * u(0.3, 0.9) + 0.2 * u(2.5, 2.5)
        idx = np.digitize(rank01(f), [0.14, 0.40, 0.74, 0.93])
    elif kind == 'metal':
        f = 0.5 * u(7, 0.5) + 0.3 * u(2, 2) + 0.2 * u(0.4, 0.4)
        idx = np.digitize(rank01(f), [0.06, 0.28, 0.76, 0.95])
    elif kind == 'ghost':
        f = 0.6 * u(2.5, 6) + 0.4 * u(1.0, 2)
        idx = np.digitize(rank01(f), [0.15, 0.36, 0.70, 0.90])
    elif kind == 'shadow':
        f = 0.6 * u(2.0, 7) + 0.4 * u(0.8, 3)
        idx = np.digitize(rank01(f), [0.20, 0.50, 0.82, 0.96])
    elif kind == 'bone':
        f = 0.55 * u(2.5, 2.5) + 0.45 * u(0.6, 0.6)
        idx = np.digitize(rank01(f), [0.08, 0.30, 0.72, 0.95])
    elif kind == 'scale':
        cx, cy = 1.1, 0.9
        row = np.floor(Y / (cy * 0.5))
        off = (row % 2) * cx / 2
        dx = ((X + off) % cx) - cx / 2
        dy = (Y % cy) - cy / 2
        d = np.hypot(dx / (cx / 2), dy / (cy * 0.9))
        f = 0.6 * (1 - np.clip(d, 0, 1)) + 0.4 * u(2, 2)
        idx = np.digitize(f, [0.18, 0.4, 0.62, 0.8])
    elif kind == 'feather':
        f = 0.5 * u(0.7, 1.6) + 0.5 * u(2.5, 3)
        idx = np.digitize(rank01(f), [0.14, 0.36, 0.72, 0.92])
    else:
        idx = np.full((H, W), 2)
    return np.clip(idx, 0, 4)


class Sheet:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.rgb = np.zeros((h * S, w * S, 3))
        self.a = np.zeros((h * S, w * S))

    def put(self, x, y, face):
        x0, y0 = int(round(x * S)), int(round(y * S))
        h, w = face.a.shape
        self.rgb[y0:y0 + h, x0:x0 + w] = np.where(face.a[..., None] > 0, face.rgb, self.rgb[y0:y0 + h, x0:x0 + w])
        self.a[y0:y0 + h, x0:x0 + w] = np.where(face.a > 0, face.a, self.a[y0:y0 + h, x0:x0 + w])

    def box(self, u, v, w, h, d, painter, part=''):
        """Paints the six faces of a cuboid with the vanilla layout. `painter(face)` gets each face."""
        faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
                 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}
        for name, (fx, fy, fw, fh) in faces.items():
            f = Face(name, fw, fh, part)
            painter(f)
            self.put(fx, fy, f)

    def save(self, path):
        arr = np.dstack([np.clip(self.rgb, 0, 255).round().astype(np.uint8), np.clip(self.a * 255, 0, 255).round().astype(np.uint8)])
        h, w = arr.shape[:2]
        raw = b''.join(b'\x00' + arr[y].tobytes() for y in range(h))

        def chunk(kind, body):
            return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xFFFFFFFF)
        open(path, 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                               + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


# --- Shared decoration -----------------------------------------------------------------------------------------

def eyes(f, kind, glow, cx=4.0, cy=4.0, gap=1.5, k=1.0):
    """Eyes on a head's front face (vanilla units; cx is the middle of the face, k scales the size)."""
    g = np.array(glow, float)
    hi = np.minimum(g * 1.25 + 40, 255)
    if kind == 'glow':
        for s in (-1, 1):
            m = f.rect(cx + s * gap - 0.75 * k, cy - 0.45 * k, cx + s * gap + 0.75 * k, cy + 0.55 * k)
            f.glow(m, g, 0.9 * k, 0.55)
            f.fill(m, g)
            f.fill(f.rect(cx + s * gap - 0.45 * k, cy - 0.3 * k, cx + s * gap + 0.45 * k, cy + 0.1 * k), hi)
    elif kind == 'slit':
        for s in (-1, 1):
            m = f.poly([(cx + s * (gap + 1.4 * k), cy - 0.55 * k), (cx + s * (gap - 0.5 * k), cy), (cx + s * (gap + 1.4 * k), cy + 0.35 * k)])
            f.glow(m, g, 0.8 * k, 0.5)
            f.fill(m, hi)
    elif kind == 'hollow':
        for s in (-1, 1):
            m = f.rect(cx + s * gap - 0.8 * k, cy - 0.7 * k, cx + s * gap + 0.8 * k, cy + 0.9 * k)
            f.fill(m, (8, 6, 12))
            f.glow(f.rect(cx + s * gap - 0.2 * k, cy - 0.2 * k, cx + s * gap + 0.4 * k, cy + 0.4 * k), g, 0.7 * k, 0.5)
            f.fill(f.rect(cx + s * gap - 0.2 * k, cy - 0.2 * k, cx + s * gap + 0.4 * k, cy + 0.4 * k), g)
    elif kind == 'round':
        for s in (-1, 1):
            f.fill(f.disc(cx + s * gap, cy, 0.95 * k), (236, 236, 232))
            f.fill(f.disc(cx + s * gap - s * 0.1 * k, cy + 0.05 * k, 0.6 * k), g)
            f.fill(f.disc(cx + s * gap - s * 0.1 * k, cy + 0.05 * k, 0.3 * k), (14, 10, 12))
            f.fill(f.disc(cx + s * gap - 0.25 * k, cy - 0.3 * k, 0.2 * k), (255, 255, 255))
    elif kind == 'multi':
        for s in (-1, 1):
            for dy, r, ox in ((-0.9, 0.5, 0.0), (0.5, 0.42, 0.5)):
                m = f.disc(cx + s * (gap + ox) * k, cy + dy * k, r * k)
                f.glow(m, g, 0.6 * k, 0.5)
                f.fill(m, g)
                f.fill(f.disc(cx + s * (gap + ox) * k - 0.12 * k, cy + (dy - 0.12) * k, r * 0.4 * k), hi)
    elif kind == 'visor':
        f.fill(f.rect(cx - gap - 1.6 * k, cy - 0.45 * k, cx + gap + 1.6 * k, cy + 0.6 * k), (8, 6, 12))
        m = f.rect(cx - gap - 1.2 * k, cy - 0.15 * k, cx - 0.5 * k, cy + 0.3 * k) | f.rect(cx + 0.5 * k, cy - 0.15 * k, cx + gap + 1.2 * k, cy + 0.3 * k)
        f.glow(m, g, 0.8 * k, 0.5)
        f.fill(m, g)


def mouth(f, kind, cx=4.0, cy=6.2, dark=(20, 8, 10), tooth=(232, 226, 210)):
    if kind == 'teeth':
        f.fill(f.rect(cx - 1.8, cy - 0.35, cx + 1.8, cy + 0.7), dark)
        for k in range(-3, 4):
            if k % 2 == 0:
                f.fill(f.rect(cx + k * 0.5 - 0.22, cy - 0.35, cx + k * 0.5 + 0.22, cy + 0.4), tooth)
            else:
                f.fill(f.rect(cx + k * 0.5 - 0.22, cy + 0.25, cx + k * 0.5 + 0.22, cy + 0.7), tooth)
    elif kind == 'grim':
        f.fill(f.rect(cx - 1.4, cy, cx + 1.4, cy + 0.35), dark)
    elif kind == 'slit':
        f.fill(f.poly([(cx - 1.8, cy - 0.2), (cx, cy + 0.5), (cx + 1.8, cy - 0.2), (cx, cy + 0.15)]), dark)


def runes(f, rng, color, count=5, region=None, thick=0.28):
    """Little angular glowing marks."""
    x0, y0, x1, y1 = region or (0.8, 0.8, f.w - 0.8, f.h - 0.8)
    c = np.array(color, float)
    for _ in range(count):
        cx, cy = rng.uniform(x0, x1), rng.uniform(y0, y1)
        sz = rng.uniform(0.9, 1.5)
        kind = int(rng.integers(0, 4))
        segs = [[(0, -1), (0, 1)], [(0, -1), (0, 1), (-0.8, -0.2)], [(-0.8, -1), (0.8, 0), (-0.8, 1)], [(-0.8, 0.8), (0, -1), (0.8, 0.8)]][kind]
        m = np.zeros((f.H, f.W), bool)
        for (ax, ay), (bx, by) in zip(segs, segs[1:]):
            m |= f.line((cx + ax * sz * 0.6, cy + ay * sz * 0.6), (cx + bx * sz * 0.6, cy + by * sz * 0.6), thick)
        f.glow(m, c, 0.5, 0.45)
        f.fill(m, c)


def cracks(f, rng, color, count=2, glow=True):
    c = np.array(color, float)
    for _ in range(count):
        x, y = rng.uniform(0.5, f.w - 0.5), rng.uniform(0, f.h * 0.4)
        pts = [(x, y)]
        for _ in range(int(rng.integers(3, 6))):
            x = float(np.clip(x + rng.uniform(-1.0, 1.0), 0.3, f.w - 0.3))
            y += rng.uniform(0.6, 1.6)
            pts.append((x, y))
        m = np.zeros((f.H, f.W), bool)
        for a, b in zip(pts, pts[1:]):
            m |= f.line(a, b, 0.24)
        if glow:
            f.glow(m, c, 0.5, 0.4)
        f.fill(m, c)


def band(f, y0, y1, rp, rng=None, studs=False):
    """A horizontal strip of trim (belt, cuff, hem)."""
    m = f.rect(0, y0, f.w, y1)
    idx = np.clip(np.rint(2 + (0.5 - (f.y - y0) / max(y1 - y0, 0.01)) * 2.4), 0, 4).astype(int)
    f.rgb[m] = rp[idx][m]
    if studs:
        for sx in np.arange(0.9, f.w, 1.8):
            f.fill(f.disc(sx, (y0 + y1) / 2, 0.28), rp[4])
