"""Skins of the forest stalkers and the ruin warden (zombie layout, 64x64), painted with npc_art.Canvas."""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from world_assets import ROOT, png  # noqa: E402
from npc_art import Canvas, shade  # noqa: E402


def stalker(base, accent, glow, plate=None, seed='s'):
    c = Canvas(seed)
    rng = c.rng

    def body(x, y, u, v):
        return shade(base, 0.8 + 0.4 * rng.random() - 0.15 * v)
    c.rect(0, 0, 63, 63, body)
    # Head: face with glowing eyes and a jagged mouth.
    c.rect(8, 8, 15, 15, lambda x, y, u, v: shade(base, 1.0 - 0.1 * v + 0.1 * rng.random()))
    for ex in (9, 13):
        c.flat(ex, 11, ex + 1, 11, glow)
    c.flat(10, 14, 13, 14, shade(base, 0.35))
    for x in (10, 12):
        c.dot(x, 15, accent)
    # Streaks of accent down the limbs and torso (growths, veins, rags).
    for x in range(0, 64):
        for y in range(16, 64):
            if (x * 5 + y * 3) % 11 == 0:
                c.dot(x, y, accent)
    if plate:
        # Armor plates on torso, shoulders and shins.
        for (x0, y0, x1, y1) in ((20, 20, 27, 31), (28, 20, 35, 31), (40, 16, 55, 19), (0, 26, 15, 29)):
            c.rect(x0, y0, x1, y1, lambda x, y, u, v: shade(plate, 1.1 - 0.3 * v) if (x + y) % 7 else shade(plate, 0.6))
    return c.p


FILES = {
    'lurker': lambda: stalker((0x16, 0x12, 0x20), (0x3A, 0x2A, 0x5A), (0xB8, 0x8A, 0xFF, 255), seed='lurker'),
    'reaver': lambda: stalker((0x5A, 0x14, 0x18), (0x2A, 0x08, 0x0C), (0xFF, 0xC8, 0x40, 255), seed='reaver'),
    'phantom': lambda: stalker((0xB4, 0xBC, 0xD0), (0x78, 0x88, 0xA8), (0x40, 0xE0, 0xFF, 255), seed='phantom'),
    'ruin_warden': lambda: stalker((0x44, 0x42, 0x4A), (0x2A, 0x4A, 0x36), (0xE0, 0x80, 0x30, 255),
                                   plate=(0x6A, 0x68, 0x72, 255), seed='warden'),
}

if __name__ == '__main__':
    for name, make in FILES.items():
        png(os.path.join(ROOT, 'textures', 'entity', name + '.png'), (64, 64), make())
    print('wrote', len(FILES))
