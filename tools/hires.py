"""Raises every texture of the mod to high resolution (owner decisions, 2026-12-06). The asset
scripts still draw the 16x16 (or 64x32) originals; run them first, then this:

    python tools/hires.py            (needs numpy, like tools/sounds.py)

  items    256x256. The shape is rounded by smooth (Catmull-Rom) scaling, then lit like a small relief
           from the top left: shading, a specular glint, seams where the colours of the original
           meet, brushed lines on metal, a soft outline, and four-point glints in the school's
           colour on the school's own items.
  blocks   256x256, easy on the eyes: smooth scaling, softened contrast and colour, a faint mottling
           and no hard speckle. Tiles stay tileable (the scaling wraps round the edges).
  armor    4x (256x128) by Scale2x twice with a faint grain, so the cube faces of the layer stay crisp.
  entities 2x (Scale2x with a grain).
A texture is processed once: .hires.json remembers the hash of each result, so running again leaves
finished files alone, and a file an asset script has redrawn is processed again.
"""
import numpy as np
import hashlib
import json
import os
import random
import struct
import zlib

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'common', 'src', 'main', 'resources', 'assets', 'magicboom', 'textures')
STATE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '.hires.json')

SCHOOL_COLOR = {'arcanum': (190, 110, 255), 'ignis': (255, 140, 50), 'terra': (110, 220, 90),
                'aer': (255, 235, 90), 'lumen': (255, 255, 235), 'umbra': (150, 90, 220)}


# --- PNG in and out -------------------------------------------------------------------------------

def read(path):
    data = open(path, 'rb').read()
    pos, idat, header = 8, b'', None
    while pos < len(data):
        n = struct.unpack('>I', data[pos:pos + 4])[0]
        kind = data[pos + 4:pos + 8]
        body = data[pos + 8:pos + 8 + n]
        if kind == b'IHDR':
            header = struct.unpack('>IIBBBBB', body)
        elif kind == b'IDAT':
            idat += body
        pos += 12 + n
    w, h, depth, ctype, _, _, interlace = header
    if depth != 8 or ctype not in (2, 6) or interlace:
        return None
    bpp = 4 if ctype == 6 else 3
    raw = zlib.decompress(idat)
    rows, prev, i = [], bytearray(w * bpp), 0
    for _ in range(h):
        f = raw[i]
        line = bytearray(raw[i + 1:i + 1 + w * bpp])
        i += 1 + w * bpp
        for k in range(len(line)):
            a = line[k - bpp] if k >= bpp else 0
            b = prev[k]
            c = prev[k - bpp] if k >= bpp else 0
            if f == 1:
                line[k] = (line[k] + a) & 255
            elif f == 2:
                line[k] = (line[k] + b) & 255
            elif f == 3:
                line[k] = (line[k] + (a + b) // 2) & 255
            elif f == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                line[k] = (line[k] + (a if pa <= pb and pa <= pc else b if pb <= pc else c)) & 255
        rows.append(line)
        prev = line
    pix = [[tuple(r[x * bpp:x * bpp + bpp]) + ((255,) if bpp == 3 else ()) for x in range(w)] for r in rows]
    return w, h, pix


def write(path, w, h, pix):
    raw = b''.join(b'\x00' + b''.join(bytes(p) for p in row) for row in pix)

    def chunk(kind, body):
        return struct.pack('>I', len(body)) + kind + body + struct.pack('>I', zlib.crc32(kind + body) & 0xFFFFFFFF)
    out = b'\x89PNG\r\n\x1a\n' + chunk(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)) + chunk(b'IDAT', zlib.compress(raw, 9)) + chunk(b'IEND', b'')
    open(path, 'wb').write(out)
    return hashlib.sha256(out).hexdigest()


def scale2x(w, h, pix, wrap):
    """EPX: each pixel becomes four, corners following the neighbours. wrap=True treats the image as
    a tile, so the edges join their opposite sides."""
    def at(x, y):
        if wrap:
            return pix[y % h][x % w]
        return pix[min(max(y, 0), h - 1)][min(max(x, 0), w - 1)]
    out = [[None] * (w * 2) for _ in range(h * 2)]
    for y in range(h):
        for x in range(w):
            p, a, b, c, d = at(x, y), at(x, y - 1), at(x + 1, y), at(x - 1, y), at(x, y + 1)
            e = [p, p, p, p]
            if c == a and c != d and a != b:
                e[0] = a
            if a == b and a != c and b != d:
                e[1] = b
            if d == c and d != b and c != a:
                e[2] = c
            if b == d and b != a and d != c:
                e[3] = d
            out[2 * y][2 * x], out[2 * y][2 * x + 1], out[2 * y + 1][2 * x], out[2 * y + 1][2 * x + 1] = e
    return w * 2, h * 2, out


def shade(p, f):
    return (max(0, min(255, int(p[0] * f))), max(0, min(255, int(p[1] * f))), max(0, min(255, int(p[2] * f))), p[3])


def grain(w, h, pix, rng, amount):
    """Contrast curve and a fine grain, per pixel (a tile stays a tile: nothing looks at the edges)."""
    for y in range(h):
        for x in range(w):
            p = pix[y][x]
            if p[3] == 0:
                continue
            lum = (p[0] + p[1] + p[2]) / 3.0
            f = 1.0 + (lum - 128.0) / 128.0 * 0.12 + (rng.random() - 0.5) * amount
            pix[y][x] = shade(p, f)


def school_of(name):
    for school in SCHOOL_COLOR:
        if school in name:
            return school
    return None


# --- Numpy passes ----------------------------------------------------------------------------------

def to_array(pix):
    return np.array(pix, dtype=np.float64)


def to_pixels(arr):
    arr = np.clip(arr, 0, 255).round().astype(np.uint8)
    return [[tuple(int(c) for c in px) for px in row] for row in arr]


def catmull(a, factor, wrap):
    """Catmull-Rom upscaling of an (h, w, c) array by an integer factor."""
    h, w = a.shape[:2]

    def weights(n):
        u = (np.arange(n * factor) + 0.5) / factor - 0.5
        i0 = np.floor(u).astype(int)
        t = u - i0
        idx = np.stack([i0 - 1, i0, i0 + 1, i0 + 2], axis=1)
        idx = idx % n if wrap else np.clip(idx, 0, n - 1)
        wt = np.stack([-0.5 * t ** 3 + t ** 2 - 0.5 * t, 1.5 * t ** 3 - 2.5 * t ** 2 + 1, -1.5 * t ** 3 + 2 * t ** 2 + 0.5 * t, 0.5 * t ** 3 - 0.5 * t ** 2], axis=1)
        return idx, wt
    yi, yw = weights(h)
    xi, xw = weights(w)
    out = np.zeros((h * factor, w * factor, a.shape[2]))
    for dy in range(4):
        rows = a[yi[:, dy]]
        for dx in range(4):
            out += rows[:, xi[:, dx]] * (yw[:, dy][:, None, None] * xw[:, dx][None, :, None])
    return out


def blur(a, sigma, wrap=False):
    """Separable gaussian blur of an (h, w) or (h, w, c) array."""
    radius = int(sigma * 3)
    k = np.exp(-0.5 * (np.arange(-radius, radius + 1) / sigma) ** 2)
    k /= k.sum()
    for axis in (0, 1):
        padded = np.pad(a, [(radius, radius) if i == axis else (0, 0) for i in range(a.ndim)], mode='wrap' if wrap else 'edge')
        out = np.zeros_like(a)
        for i, weight in enumerate(k):
            sl = [slice(None)] * a.ndim
            sl[axis] = slice(i, i + a.shape[axis])
            out += padded[tuple(sl)] * weight
        a = out
    return a


def smoothstep(lo, hi, x):
    t = np.clip((x - lo) / (hi - lo), 0, 1)
    return t * t * (3 - 2 * t)


def noise(rng, size, cells, wrap=True):
    base = rng.random((cells, cells, 1))
    return catmull(base, size // cells, wrap)[:, :, 0]


def luminance(rgb):
    return rgb[..., 0] * 0.3 + rgb[..., 1] * 0.59 + rgb[..., 2] * 0.11


def star(size, cx, cy, radius, color):
    """A four-point glint: an additive layer of shape (size, size, 3)."""
    y, x = np.mgrid[0:size, 0:size]
    dx, dy = np.abs(x - cx), np.abs(y - cy)
    arm = np.exp(-(np.minimum(dx, dy) / (radius * 0.12)) ** 2) * np.clip(1 - np.maximum(dx, dy) / radius, 0, 1) ** 1.5
    core = np.exp(-((dx ** 2 + dy ** 2) / (radius * 0.28) ** 2))
    k = np.clip(arm + core, 0, 1)
    return k[..., None] * np.array(color, dtype=float)[None, None, :]


def make_item(w, h, pix, name, size=256):
    rng = np.random.default_rng(int(hashlib.sha256(name.encode()).hexdigest()[:8], 16))
    src = to_array(pix)
    alpha = src[..., 3:4] / 255.0
    pre = np.concatenate([src[..., :3] * alpha, alpha], axis=2)
    up = catmull(pre, size // w, wrap=False)
    a_up = np.clip(up[..., 3], 0, 1)
    mask = smoothstep(0.42, 0.58, a_up)
    rgb = np.clip(up[..., :3] / np.maximum(a_up[..., None], 1e-3), 0, 255)
    # Colour seams: where the original's colours meet, a thin darker line, like ink.
    gx = np.gradient(luminance(rgb), axis=1)
    gy = np.gradient(luminance(rgb), axis=0)
    seam = smoothstep(2.0, 9.0, np.hypot(gx, gy))
    rgb = rgb * (1 - 0.30 * seam[..., None])
    # Lighting: the shape is a soft relief; the light comes from the top left.
    height = blur(mask, size / 22.0)
    hx, hy = np.gradient(height, axis=1), np.gradient(height, axis=0)
    k = size / 5.0
    normal = np.stack([-hx * k, -hy * k, np.ones_like(hx)], axis=2)
    normal /= np.linalg.norm(normal, axis=2, keepdims=True)
    light = np.array([-0.55, -0.62, 0.56])
    light /= np.linalg.norm(light)
    diffuse = normal @ light
    shade = 1.0 + 1.05 * (diffuse - light[2])
    half = light + np.array([0, 0, 1.0])
    half /= np.linalg.norm(half)
    spec = np.clip(normal @ half, 0, 1) ** 18
    sat = (rgb.max(axis=2) - rgb.min(axis=2)) / np.maximum(rgb.max(axis=2), 1)
    shiny = np.clip(luminance(rgb) / 255 * 1.2, 0.15, 1) * (1.0 - 0.5 * sat)
    rgb = rgb * shade[..., None] + (spec * shiny * 90)[..., None]
    # Material: fine grain everywhere, brushed lines on pale low-colour (metal) areas.
    grain = (noise(rng, size, 64, wrap=False) - 0.5) * 0.10 + (rng.random((size, size)) - 0.5) * 0.04
    y, x = np.mgrid[0:size, 0:size]
    brushed = np.sin((x * 0.9 + y * 0.35) * 0.9 + noise(rng, size, 16, wrap=False) * 9) * 0.035
    metal = smoothstep(0.55, 0.8, luminance(rgb) / 255) * (1 - smoothstep(0.25, 0.5, sat))
    rgb = rgb * (1 + grain + brushed * metal)[..., None]
    # A soft dark outline round the shape.
    near = blur(mask, size / 70.0)
    ring = smoothstep(0.02, 0.35, near) * (1 - mask)
    spread = blur(pre[..., :3].repeat(size // w, 0).repeat(size // w, 1) / 255.0, size / 26.0)
    spread_a = blur(np.clip(pre[..., 3], 0, 1).repeat(size // w, 0).repeat(size // w, 1), size / 26.0)
    edge_color = np.clip(spread / np.maximum(spread_a[..., None], 1e-3), 0, 1) * 255 * 0.28
    out_a = np.clip(np.maximum(mask, ring), 0, 1)
    out_rgb = np.where(mask[..., None] > 0.5, rgb, edge_color)
    out_rgb = out_rgb * mask[..., None] + edge_color * (1 - mask[..., None])
    school = school_of(name)
    if school:
        cells = np.argwhere(mask > 0.9)
        if len(cells):
            for _ in range(3):
                cy, cx = cells[rng.integers(len(cells))]
                out_rgb = out_rgb + star(size, cx, cy, size * rng.uniform(0.05, 0.085), SCHOOL_COLOR[school]) * 0.9
    result = np.concatenate([np.clip(out_rgb, 0, 255), (out_a * 255)[..., None]], axis=2)
    return size, size, to_pixels(result)


def make_block(w, h, pix, name, size=256):
    rng = np.random.default_rng(int(hashlib.sha256(name.encode()).hexdigest()[:8], 16))
    src = to_array(pix)
    alpha = src[..., 3] / 255.0
    binary = bool(np.all((alpha == 0) | (alpha == 1)))
    solid = bool(np.all(alpha == 1))
    if solid:
        # Smooth scaling that wraps (a tile stays a tile), then everything softened.
        rgb = catmull(src[..., :3], size // w, wrap=True)
        rgb = blur(rgb, size / 120.0, wrap=True)
        lum = luminance(rgb)
        mean = lum.mean()
        rgb = rgb + ((mean - lum) * 0.30)[..., None]           # contrast pulled in
        lum = luminance(rgb)
        rgb = lum[..., None] + (rgb - lum[..., None]) * 0.92    # colour a little calmer
        mottle = (noise(rng, size, 8) - 0.5) * 0.05 + (noise(rng, size, 32) - 0.5) * 0.025 + (rng.random((size, size)) - 0.5) * 0.015
        rgb = rgb * (1 + mottle)[..., None]
        out = np.concatenate([np.clip(rgb, 0, 255), np.full((size, size, 1), 255.0)], axis=2)
        return size, size, to_pixels(out)
    pre = np.concatenate([src[..., :3] * alpha[..., None], alpha[..., None]], axis=2)
    up = catmull(pre, size // w, wrap=False)
    a_up = np.clip(up[..., 3], 0, 1)
    if binary:
        a_up = smoothstep(0.42, 0.58, a_up)
    rgb = np.clip(up[..., :3] / np.maximum(a_up[..., None], 1e-3), 0, 255)
    lum = luminance(rgb)
    rgb = rgb + ((lum.mean() - lum) * 0.20)[..., None]
    rgb = rgb * (1 + (noise(rng, size, 16, wrap=False) - 0.5) * 0.05)[..., None]
    out = np.concatenate([np.clip(rgb, 0, 255), (a_up * 255)[..., None]], axis=2)
    return size, size, to_pixels(out)


def process(path, kind, name):
    img = read(path)
    if img is None:
        return None
    w, h, pix = img
    if kind == 'item':
        return make_item(w, h, pix, name)
    if kind == 'block':
        return make_block(w, h, pix, name)
    rng = random.Random(name)
    w, h, pix = scale2x(w, h, pix, wrap=False)
    if kind == 'armor':
        w, h, pix = scale2x(w, h, pix, wrap=False)
        grain(w, h, pix, rng, 0.05)
    else:
        grain(w, h, pix, rng, 0.04)
    return w, h, pix


def main():
    state = json.load(open(STATE)) if os.path.exists(STATE) else {}
    done = skipped = 0
    for folder, kind in (('block', 'block'), ('item', 'item'), (os.path.join('models', 'armor'), 'armor'), ('entity', 'entity')):
        base = os.path.join(ROOT, folder)
        if not os.path.isdir(base):
            continue
        for fn in sorted(os.listdir(base)):
            if not fn.endswith('.png'):
                continue
            path = os.path.join(base, fn)
            key = os.path.join(folder, fn).replace(os.sep, '/')
            digest = hashlib.sha256(open(path, 'rb').read()).hexdigest()
            if state.get(key) == digest:
                skipped += 1
                continue
            result = process(path, kind, fn[:-4])
            if result is None:
                skipped += 1
                continue
            state[key] = write(path, *result)
            done += 1
    json.dump(state, open(STATE, 'w'), indent=1, sort_keys=True)
    print('raised %d textures, left %d alone' % (done, skipped))


if __name__ == '__main__':
    main()
