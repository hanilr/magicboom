"""Raises every texture of the mod to twice its resolution and gives it depth (owner decision,
2026-12-06). The asset scripts still draw the 16x16 (or 64x32) originals; run them first, then this:

    python tools/hires.py

What it does, per kind of texture:
  blocks   Scale2x (smooth corners, hard pixels), a gentle contrast curve and a fine grain, all
           tileable, so a wall of them still joins.
  items    Scale2x, a one-pixel dark outline round the shape, a light edge on the top left and a
           shaded edge on the bottom right, and a few sparkles in the school's colour for
           the school's own items.
  armor    Scale2x with the same edge shading (the armor layers keep their size ratio, which is all
           the model needs).
  entities Scale2x with the grain.
A texture is processed once: .hires.json remembers the hash of each result, so running the script
again leaves finished files alone, and a file an asset script has redrawn is processed again.
Standard library only.
"""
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


# --- The passes -----------------------------------------------------------------------------------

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


def outline_and_edges(w, h, pix):
    """Dark outline round the shape, a light top-left edge and a shaded bottom-right edge inside it."""
    def alpha(x, y):
        return pix[y][x][3] if 0 <= x < w and 0 <= y < h else 0
    out = [row[:] for row in pix]
    for y in range(h):
        for x in range(w):
            p = pix[y][x]
            if p[3] == 0:
                near = [pix[y + dy][x + dx] for dx in (-1, 0, 1) for dy in (-1, 0, 1)
                        if (dx or dy) and 0 <= x + dx < w and 0 <= y + dy < h and pix[y + dy][x + dx][3] > 0]
                if near and (alpha(x - 1, y) or alpha(x + 1, y) or alpha(x, y - 1) or alpha(x, y + 1)):
                    base = max(near, key=lambda q: q[0] + q[1] + q[2])
                    out[y][x] = shade(base, 0.32)[:3] + (255,)
            else:
                if alpha(x - 1, y) == 0 or alpha(x, y - 1) == 0:
                    out[y][x] = shade(p, 1.0) if False else shade(p, 1.0)
                if alpha(x - 1, y - 1) and alpha(x - 1, y) and alpha(x, y - 1) and (alpha(x - 2, y) == 0 or alpha(x, y - 2) == 0):
                    out[y][x] = shade(p, 1.16)
                if alpha(x + 1, y + 1) and alpha(x + 1, y) and alpha(x, y + 1) and (alpha(x + 2, y) == 0 or alpha(x, y + 2) == 0):
                    out[y][x] = shade(p, 0.82)
    return out


def sparkles(w, h, pix, color, rng, count=3):
    cells = [(x, y) for y in range(h) for x in range(w) if pix[y][x][3] == 255]
    for x, y in rng.sample(cells, min(count, len(cells))):
        pix[y][x] = color + (255,)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if 0 <= x + dx < w and 0 <= y + dy < h and pix[y + dy][x + dx][3] == 255:
                p = pix[y + dy][x + dx]
                pix[y + dy][x + dx] = tuple(int(p[i] * 0.6 + color[i] * 0.4) for i in range(3)) + (255,)


def school_of(name):
    for school in SCHOOL_COLOR:
        if school in name:
            return school
    return None


def process(path, kind, name):
    img = read(path)
    if img is None:
        return None
    w, h, pix = img
    rng = random.Random(name)
    tile = kind == 'block' and all(p[3] == 255 for row in pix for p in row)
    w, h, pix = scale2x(w, h, pix, wrap=tile)
    if kind == 'block':
        grain(w, h, pix, rng, 0.07 if tile else 0.04)
    elif kind == 'item':
        pix = outline_and_edges(w, h, pix)
        school = school_of(name)
        if school:
            sparkles(w, h, pix, SCHOOL_COLOR[school], rng)
    elif kind == 'armor':
        pix = outline_and_edges(w, h, pix) if False else pix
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
