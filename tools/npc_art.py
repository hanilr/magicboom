"""Painter for the villager-model skins (64x64) of the Keeper, the Island Guardian, the school
masters and the ground's wizards. Hard pixels, shaded by hand, seeded so files never change.
Standard library only.

The villager model's UV layout (see net.minecraft.client.model.VillagerModel):
    head 8x10x8 at (0, 0), nose 2x4x2 at (24, 0), hat 8x10x8 at (32, 0), hat rim 16x16x1 at (30, 47),
    body 8x12x6 at (16, 20), robe 8x20x6 at (0, 38), arms 4x8x4 at (44, 22), crossed arms 8x4x4
    at (40, 38), legs 4x12x4 at (0, 22).
"""
import random


def shade(color, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in color[:3]) + (color[3] if len(color) > 3 else 255,)


def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3)) + (255,)


class Canvas:
    def __init__(self, seed):
        self.p = {}
        self.rng = random.Random(seed)

    def rect(self, x0, y0, x1, y1, fn):
        """Paints the box x0..x1, y0..y1 (inclusive) with fn(x, y, u, v) -> color or None;
        u and v run 0..1 across the box."""
        w = max(1, x1 - x0)
        h = max(1, y1 - y0)
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                color = fn(x, y, (x - x0) / w, (y - y0) / h)
                if color is not None:
                    self.p[(x, y)] = color

    def flat(self, x0, y0, x1, y1, color):
        self.rect(x0, y0, x1, y1, lambda x, y, u, v: color)

    def dot(self, x, y, color):
        self.p[(x, y)] = color


def villager_skin(robe, trim, skin=(0xB8, 0x9A, 0x86, 255), eyes=(0xC9, 0x9C, 0xE8, 255), hair=None, beard=None,
                  hat=None, belt=None, seed='npc'):
    """A robed villager: a shaded robe with folds and trim, a face with eyes, brows and mouth, optional hair, beard,
    hat and belt. robe, trim, skin and the rest are RGBA tuples."""
    c = Canvas(seed + str(robe))
    rng = c.rng
    skin_dark = shade(skin, 0.82)
    skin_light = shade(skin, 1.08)

    def robe_fn(x, y, u, v):
        fold = 0.86 if (x % 4 == 0) else (1.07 if (x % 4 == 2) else 1.0)
        noise = 0.96 if rng.random() < 0.12 else 1.0
        return shade(robe, fold * noise * (1.1 - 0.25 * v))

    # Everything starts as robe, so the arms, legs and body read as one garment.
    c.rect(0, 0, 63, 63, robe_fn)
    # The hat box and its rim stay clear unless there is a hat (a bare box would show as a cube).
    for y in range(0, 18):
        for x in range(32, 64):
            c.p.pop((x, y), None)
    for y in range(47, 64):
        for x in range(30, 64):
            c.p.pop((x, y), None)
    # Legs and feet: darker, with boots.
    c.rect(0, 22, 15, 37, lambda x, y, u, v: shade(robe, 0.6) if v < 0.75 else shade((0x30, 0x24, 0x1C, 255), 1.0 - 0.1 * (x % 2)))
    # Robe layer (0, 38): the long gown, a trim at the hem and down the front.
    c.rect(0, 38, 27, 63, robe_fn)
    c.flat(0, 61, 27, 62, trim)
    c.flat(0, 63, 27, 63, shade(trim, 0.7))
    for y in range(44, 62):
        c.dot(9, y, trim)
        c.dot(10, y, shade(trim, 0.85))
    if belt:
        c.flat(6, 52, 13, 53, belt)
        c.dot(9, 52, shade(belt, 1.3))
        c.dot(10, 52, shade(belt, 1.3))
        c.flat(0, 52, 5, 53, belt)
        c.flat(14, 52, 19, 53, belt)
        c.flat(20, 52, 27, 53, belt)
    # Body (16, 20): the same robe with a collar of trim at the neck.
    c.rect(16, 20, 43, 37, robe_fn)
    c.flat(22, 26, 29, 26, trim)
    c.flat(36, 26, 43, 26, trim)
    c.flat(16, 37, 43, 37, trim)
    # Arms: sleeves with cuffs.
    c.rect(44, 22, 59, 33, robe_fn)
    c.flat(44, 32, 59, 33, trim)
    c.rect(40, 38, 59, 45, robe_fn)
    c.flat(40, 38, 59, 38, trim)
    # Hands in the crossed arms: skin on the outer strip.
    c.flat(44, 43, 51, 43, skin)
    # Head: skin on every face, shaded toward the edges.
    def skin_fn(x, y, u, v):
        edge = min(u, 1 - u)
        return shade(skin, 0.9 + 0.2 * edge * 2 - 0.04 * v)
    c.rect(8, 0, 15, 7, lambda x, y, u, v: skin_light)            # top
    c.rect(16, 0, 23, 7, lambda x, y, u, v: skin_dark)            # bottom
    c.rect(0, 8, 7, 17, skin_fn)                                  # right
    c.rect(8, 8, 15, 17, skin_fn)                                 # front
    c.rect(16, 8, 23, 17, skin_fn)                                # left
    c.rect(24, 8, 31, 17, lambda x, y, u, v: shade(skin, 0.9))    # back
    # Nose.
    c.rect(24, 0, 31, 5, lambda x, y, u, v: shade(skin, 1.0 - 0.1 * v))
    # Face on the front (8..15, 8..17): brows, eyes, mouth.
    brow = shade(hair, 0.8) if hair else shade(skin, 0.55)
    c.flat(9, 11, 10, 11, brow)
    c.flat(13, 11, 14, 11, brow)
    for ex in (9, 13):
        c.dot(ex, 12, (0xF0, 0xF0, 0xF0, 255))
        c.dot(ex + 1, 12, eyes)
    c.dot(9, 13, shade(skin, 0.75))
    c.dot(14, 13, shade(skin, 0.75))
    c.flat(11, 16, 12, 16, shade(skin, 0.6))
    c.dot(10, 16, shade(skin, 0.78))
    c.dot(13, 16, shade(skin, 0.78))
    if beard:
        beard_dark = shade(beard, 0.8)
        for y in range(15, 18):
            for x in range(8, 16):
                if y > 15 or x in (8, 9, 14, 15):
                    c.dot(x, y, beard if (x + y) % 3 else beard_dark)
        c.flat(11, 16, 12, 17, beard_dark)
        c.flat(0, 15, 7, 17, beard)       # right side
        c.flat(16, 15, 23, 17, beard)     # left side
        c.flat(24, 15, 31, 17, beard)     # back
        c.flat(22, 33, 29, 35, beard)     # over the robe
        c.flat(24, 36, 27, 37, beard_dark)
    if hair:
        for (x0, y0, x1, y1) in ((8, 0, 15, 7), (0, 8, 7, 10), (8, 8, 15, 9), (16, 8, 23, 10), (24, 8, 31, 14)):
            c.rect(x0, y0, x1, y1, lambda x, y, u, v: shade(hair, 0.85 + 0.3 * rng.random()))
    if hat:
        hat_dark = shade(hat, 0.7)
        hat_light = shade(hat, 1.2)
        # The hat box (32, 0): a cap over the forehead and crown, a band, and the wide brim below it.
        c.rect(40, 0, 47, 7, lambda x, y, u, v: shade(hat, 1.1 - 0.2 * v))      # top
        for (x0, x1) in ((32, 39), (40, 47), (48, 55), (56, 63)):
            c.rect(x0, 8, x1, 11, lambda x, y, u, v: shade(hat, 1.0 - 0.1 * v))
            c.flat(x0, 11, x1, 11, hat_dark)
        c.flat(40, 10, 47, 10, trim)                                              # a band of trim
        c.flat(32, 10, 39, 10, trim)
        c.flat(48, 10, 55, 10, trim)
        c.flat(56, 10, 63, 10, trim)
        # Brim (30, 47): 16x16 flat on top, darker underneath.
        def brim_fn(x, y, u, v):
            d = ((x - 38.5) ** 2 + (y - 54.5) ** 2) ** 0.5
            if d > 8.4:
                return None
            if d < 4.2:
                return hat_dark
            return shade(hat, 1.05 - 0.15 * (d - 4.2) / 4.2)
        c.rect(31, 47, 46, 62, brim_fn)
        c.rect(47, 47, 62, 62, lambda x, y, u, v: shade(hat, 0.6) if ((x - 54.5) ** 2 + (y - 54.5) ** 2) ** 0.5 <= 8.4 else None)
        c.dot(40, 47, hat_light)
    return c.p
