"""Hand-built 64x64 pixel art for every block of the mod (the items moved to pixel_items.py) (owner decision, 2026-12-06:
"draw them from zero, 64x64, in the plans' designs and pleasing to the eye").

    python tools/art64.py                 draws everything into the textures folder
    python tools/art64.py arena_vent ...  only these textures
    python tools/art64.py --sheet out.png [--scale 3] names...   a contact sheet of finished files

Nothing is scaled from the old 16x16 files: every texture is built here from shapes, ramps of colour
(dark to light, with a cool shadow and a warm light), a light from the top left and, for items, a dark
outline. Items moved to pixel_items.py on 2026-12-08 (16x16, vanilla style). Blocks are tileable and kept low in contrast (easy on the eyes). The blocks live in
art64_blocks.py, the items in art64_items.py. Needs numpy and scipy.
"""
import colorsys
import hashlib
import os
import struct
import sys
import zlib

import numpy as np
from scipy import ndimage as ndi

N = 64
Y, X = np.mgrid[0:N, 0:N]
PX, PY = X + 0.5, Y + 0.5
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom', 'textures')


# --- Colour -----------------------------------------------------------------------------------------

def hexc(s):
    s = s.lstrip('#')
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def ramp(base, n=5, step=0.065, cool=0.12, warm=0.07):
    """n colours from dark to light round `base` (the middle one): shadows lean toward blue-violet and
    a little more saturated, lights toward warm yellow and a little paler."""
    if isinstance(base, str):
        base = hexc(base)
    h, l, s = colorsys.rgb_to_hls(*(c / 255 for c in base[:3]))
    out = []
    mid = (n - 1) / 2
    for i in range(n):
        t = (i - mid) / mid
        li = min(0.96, max(0.04, l + t * step * mid))
        target = 0.72 if t < 0 else 0.12
        d = ((target - h + 0.5) % 1) - 0.5
        hh = (h + d * (cool if t < 0 else warm) * abs(t)) % 1
        ss = min(1.0, max(0.0, s * (1 - t * 0.14)))
        out.append([c * 255 for c in colorsys.hls_to_rgb(hh, li, ss)])
    return np.array(out, dtype=float)


def mix(a, b, t):
    return np.array(a, dtype=float) * (1 - t) + np.array(b, dtype=float) * t


# --- Fields -----------------------------------------------------------------------------------------

def rng_for(name):
    return np.random.default_rng(int(hashlib.sha256(name.encode()).hexdigest()[:8], 16))


def tile_noise(rng, cy, cx):
    """Smooth noise (cy by cx cells) that wraps round the edges, so tiles join."""
    g = rng.random((cy, cx))
    return ndi.zoom(g, (N / cy, N / cx), order=3, mode='grid-wrap', grid_mode=True)[:N, :N]


def rank01(f):
    flat = f.ravel()
    out = np.empty(flat.size)
    out[np.argsort(flat, kind='stable')] = np.linspace(0, 1, flat.size)
    return out.reshape(f.shape)


def _bayer(n):
    m = np.array([[0]])
    while m.shape[0] < n:
        m = np.block([[4 * m, 4 * m + 2], [4 * m + 3, 4 * m + 1]])
    return (m + 0.5) / (n * n)


BAYER = np.tile(_bayer(8), (N // 8, N // 8))


def quant(f, n, dither=0.0):
    """A field in 0..1 to ramp indices 0..n-1, optionally with an ordered dither."""
    return np.clip(np.rint(f * (n - 1) + (BAYER - 0.5) * dither), 0, n - 1).astype(int)


# --- Shapes (boolean masks, pixel centres) --------------------------------------------------------

def disc(cx, cy, r):
    return (PX - cx) ** 2 + (PY - cy) ** 2 <= r * r


def ring(cx, cy, r0, r1):
    d = (PX - cx) ** 2 + (PY - cy) ** 2
    return (d <= r1 * r1) & (d >= r0 * r0)


def ell(cx, cy, rx, ry, ang=0.0):
    c, s = np.cos(ang), np.sin(ang)
    dx, dy = PX - cx, PY - cy
    return ((dx * c + dy * s) / rx) ** 2 + ((-dx * s + dy * c) / ry) ** 2 <= 1


def rect(x0, y0, x1, y1):
    return (PX >= x0) & (PX < x1) & (PY >= y0) & (PY < y1)


def rrect(x0, y0, x1, y1, r):
    return rect(x0 + r, y0, x1 - r, y1) | rect(x0, y0 + r, x1, y1 - r) | disc(x0 + r, y0 + r, r) | disc(x1 - r, y0 + r, r) \
        | disc(x0 + r, y1 - r, r) | disc(x1 - r, y1 - r, r)


def poly(pts):
    pts = np.asarray(pts, float)
    m = np.zeros((N, N), bool)
    x0, y0 = pts[:, 0], pts[:, 1]
    x1, y1 = np.roll(x0, -1), np.roll(y0, -1)
    for a, b, c, d in zip(x0, y0, x1, y1):
        if b == d:
            continue
        cond = ((b <= PY) & (PY < d)) | ((d <= PY) & (PY < b))
        m ^= cond & (PX < a + (PY - b) * (c - a) / (d - b))
    return m


def seg(p0, p1, w0, w1=None):
    """A line with round ends; the width goes from w0 to w1."""
    w1 = w0 if w1 is None else w1
    p0, p1 = np.array(p0, float), np.array(p1, float)
    d = p1 - p0
    ll = max(float(d @ d), 1e-9)
    t = np.clip(((PX - p0[0]) * d[0] + (PY - p0[1]) * d[1]) / ll, 0, 1)
    dist = np.hypot(PX - (p0[0] + t * d[0]), PY - (p0[1] + t * d[1]))
    return dist <= (w0 + (w1 - w0) * t) / 2


def pline(pts, w0, w1=None):
    w1 = w0 if w1 is None else w1
    pts = [np.array(p, float) for p in pts]
    lens = [np.linalg.norm(pts[i + 1] - pts[i]) for i in range(len(pts) - 1)]
    total, run, m = max(sum(lens), 1e-9), 0.0, np.zeros((N, N), bool)
    for i, ln in enumerate(lens):
        a = w0 + (w1 - w0) * run / total
        b = w0 + (w1 - w0) * (run + ln) / total
        m |= seg(pts[i], pts[i + 1], a, b)
        run += ln
    return m


def spline(pts, closed=False, per=12):
    """Catmull-Rom curve through the points."""
    p = [np.array(q, float) for q in pts]
    if closed:
        p = [p[-1]] + p + [p[0], p[1]]
    else:
        p = [p[0]] + p + [p[-1]]
    out = []
    for i in range(1, len(p) - 2):
        for k in range(per):
            t = k / per
            out.append(0.5 * ((2 * p[i]) + (-p[i - 1] + p[i + 1]) * t + (2 * p[i - 1] - 5 * p[i] + 4 * p[i + 1] - p[i + 2]) * t * t
                              + (-p[i - 1] + 3 * p[i] - 3 * p[i + 1] + p[i + 2]) * t ** 3))
    out.append(p[-2])
    return out


def blob(pts):
    """A smooth closed shape through the points."""
    return poly(spline(pts, closed=True))


def edge_of(mask):
    return mask & ~ndi.binary_erosion(mask, border_value=0)


# --- Lighting -----------------------------------------------------------------------------------------

def relief(mask, bevel=4.0, light=(-1.0, -1.0), k=1.0, soft=0.8):
    """A lit height for a shape: a soft bevel at the edge, the light from the top left. Roughly -0.4..0.4."""
    d = ndi.distance_transform_edt(np.pad(mask, 1))[1:-1, 1:-1]
    h = np.minimum(d, bevel) / bevel
    if soft:
        h = ndi.gaussian_filter(h, soft)
    gy, gx = np.gradient(h)
    l = np.array(light, float) / np.hypot(*light)
    return -(gx * l[0] + gy * l[1]) * bevel * k * 0.55


def tilt_field(mask, light=(-1.0, -1.0)):
    """0 at the lit side of the shape, 1 at the far side."""
    l = np.array(light, float) / np.hypot(*light)
    v = PX * l[0] + PY * l[1]
    lo, hi = v[mask].min(), v[mask].max()
    return (v - lo) / max(hi - lo, 1e-9)


class Img:
    """A 64x64 picture built from shaded shapes; item textures get an outline."""

    def __init__(self):
        self.rgb = np.zeros((N, N, 3))
        self.a = np.zeros((N, N))

    def flat(self, mask, color, alpha=1.0):
        self.rgb[mask] = color
        self.a[mask] = alpha

    def shape(self, mask, rp, bevel=4.0, base=0.5, k=1.0, light=(-1.0, -1.0), tex=None, tex_amp=0.0, tilt=0.0, dither=0.0, soft=0.8):
        f = base + relief(mask, bevel, light, k, soft)
        if tilt:
            f = f + tilt * (0.5 - tilt_field(mask, light))
        if tex is not None:
            f = f + (tex - 0.5) * tex_amp
        idx = quant(f, len(rp), dither)
        self.rgb[mask] = rp[idx][mask]
        self.a[mask] = 1.0

    def glow(self, cx, cy, r, color, strength=0.6, only=None):
        """A soft round glow added over what is there (dithered into steps so it stays pixel art)."""
        d = np.hypot(PX - cx, PY - cy) / r
        f = np.clip(1 - d, 0, 1) ** 1.6 * strength
        f = np.clip(np.rint(f * 5 + (BAYER - 0.5) * 0.8), 0, 5) / 5
        if only is not None:
            f = f * only
        self.rgb = self.rgb * (1 - f[..., None]) + np.array(color, float) * f[..., None]
        self.a = np.maximum(self.a, np.where(f > 0, 1.0, 0.0) * (only if only is not None else 1))

    def outline(self, thick=2, dark=0.30, lift=(4, 2, 10)):
        solid = self.a > 0.5
        d, (iy, ix) = ndi.distance_transform_edt(~solid, return_indices=True)
        ring_ = (~solid) & (d <= thick + 0.01)
        cols = np.clip(self.rgb[iy, ix] * dark + np.array(lift), 0, 255)
        self.rgb[ring_] = cols[ring_]
        self.a[ring_] = 1.0

    def sparkle(self, cx, cy, r, color=(255, 255, 255), core=None):
        """A four-point glint of pixels."""
        for dx in range(-r, r + 1):
            for dy in (0,):
                self._px(cx + dx, cy + dy, color if abs(dx) < r else mix(color, self.rgb[0, 0], 0.5))
        for dy in range(-r, r + 1):
            self._px(cx, cy + dy, color if abs(dy) < r else mix(color, self.rgb[0, 0], 0.5))
        self._px(cx, cy, core if core is not None else (255, 255, 255))

    def _px(self, x, y, color):
        if 0 <= x < N and 0 <= y < N:
            self.rgb[y, x] = color
            self.a[y, x] = 1.0


# --- Files ------------------------------------------------------------------------------------------------

def save_png(path, rgb, a):
    arr = np.dstack([np.clip(rgb, 0, 255).round().astype(np.uint8), np.clip(a * 255, 0, 255).round().astype(np.uint8)])
    raw = b''.join(b'\x00' + arr[y].tobytes() for y in range(N))

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xFFFFFFFF)
    open(path, 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', N, N, 8, 6, 0, 0, 0))
                           + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def load_png(path):
    import hires
    w, h, pix = hires.read(path)
    arr = np.array(pix, dtype=float)
    return arr[..., :3], arr[..., 3] / 255.0


def sheet(names, out, scale=3, cols=6):
    tiles = []
    for n in names:
        kind = 'block' if os.path.exists(os.path.join(ROOT, 'block', n + '.png')) else 'item'
        rgb, a = load_png(os.path.join(ROOT, kind, n + '.png'))
        if rgb.shape[0] != N:
            rgb = np.kron(rgb, np.ones((N // rgb.shape[0], N // rgb.shape[0], 1)))
            a = np.kron(a, np.ones((N // a.shape[0], N // a.shape[0])))
        tiles.append((rgb, a))
    T = N * scale + 6
    rows = (len(tiles) + cols - 1) // cols
    cv = np.zeros((rows * T, cols * T, 3)) + np.array([52, 52, 62])
    for i, (rgb, a) in enumerate(tiles):
        big = np.kron(rgb, np.ones((scale, scale, 1)))
        al = np.kron(a, np.ones((scale, scale)))[..., None]
        y0, x0 = (i // cols) * T + 3, (i % cols) * T + 3
        cv[y0:y0 + N * scale, x0:x0 + N * scale] = cv[y0:y0 + N * scale, x0:x0 + N * scale] * (1 - al) + big * al
    arr = np.clip(cv, 0, 255).round().astype(np.uint8)
    h, w = arr.shape[:2]
    raw = b''.join(b'\x00' + np.concatenate([arr[y], np.full((w, 1), 255, np.uint8)], axis=1).tobytes() for y in range(h))

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xFFFFFFFF)
    open(out, 'wb').write(b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0))
                          + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b''))


def main(argv):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    if argv and argv[0] == '--sheet':
        out, rest, scale = argv[1], argv[2:], 3
        if rest and rest[0] == '--scale':
            scale, rest = int(rest[1]), rest[2:]
        sheet(rest, out, scale)
        return
    import art64_blocks
    # Items are no longer drawn here: tools/pixel_items.py owns them (vanilla style, 16x16).
    jobs = [('block', n, f) for n, f in art64_blocks.all_blocks().items()]
    done = 0
    for kind, name, fn in jobs:
        if argv and name not in argv:
            continue
        rgb, a = fn(name)
        save_png(os.path.join(ROOT, kind, name + '.png'), rgb, a)
        done += 1
    print('drew %d textures' % done)


if __name__ == '__main__':
    main(sys.argv[1:])
