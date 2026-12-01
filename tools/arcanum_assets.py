"""Writes the placeholder art for the Arcanum spells (docs/roadmap.md section 3): the icons of the
Marked, Confused, and Mirror Ward effects. Standard library only; the PNG writer is shared with
tools/world_assets.py.

    python tools/arcanum_assets.py          write every file
    python tools/arcanum_assets.py --check  fail if any file is missing
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from world_assets import ROOT, png  # noqa: E402

ARCANUM = (0x7B, 0x3F, 0xA0, 255)
ARCANUM_LIGHT = (0xC9, 0x9C, 0xE8, 255)
PALE = (0xE8, 0xE0, 0xF4, 255)


def marked_pixels():
    """A violet target ring with a bright center (18x18)."""
    pixels = {}
    for y in range(18):
        for x in range(18):
            d = ((x - 8.5) ** 2 + (y - 8.5) ** 2) ** 0.5
            if 6.0 <= d < 7.5:
                pixels[(x, y)] = ARCANUM
            elif 3.0 <= d < 4.0:
                pixels[(x, y)] = ARCANUM_LIGHT
            elif d < 1.5:
                pixels[(x, y)] = PALE
    return pixels


def confused_pixels():
    """Two arrows pointing at each other, one above the other (18x18)."""
    pixels = {}
    for x in range(3, 15):
        pixels[(x, 5)] = ARCANUM_LIGHT
        pixels[(x, 12)] = ARCANUM
    for i in range(3):
        pixels[(14 - i, 5 - i)] = ARCANUM_LIGHT
        pixels[(14 - i, 5 + i)] = ARCANUM_LIGHT
        pixels[(3 + i, 12 - i)] = ARCANUM
        pixels[(3 + i, 12 + i)] = ARCANUM
    return pixels


def mirror_ward_pixels():
    """A pale diamond pane with a violet frame (18x18)."""
    pixels = {}
    for y in range(18):
        for x in range(18):
            d = abs(x - 8.5) + abs(y - 8.5)
            if 7.0 <= d < 8.0:
                pixels[(x, y)] = ARCANUM
            elif d < 7.0:
                pixels[(x, y)] = PALE if (x + y) % 5 else ARCANUM_LIGHT
    return pixels


def files():
    """Every file this script writes, as (path, writer)."""
    icon = lambda name: os.path.join(ROOT, 'textures', 'mob_effect', name + '.png')
    return [
        (icon('marked'), lambda path: png(path, (18, 18), marked_pixels())),
        (icon('confused'), lambda path: png(path, (18, 18), confused_pixels())),
        (icon('mirror_ward'), lambda path: png(path, (18, 18), mirror_ward_pixels())),
    ]


def main():
    if '--check' in sys.argv:
        missing = [path for path, _ in files() if not os.path.exists(path)]
        for path in missing:
            print('missing: ' + os.path.relpath(path))
        sys.exit(1 if missing else 0)
    for path, writer in files():
        writer(path)
    print('wrote %d files' % len(files()))


if __name__ == '__main__':
    main()
