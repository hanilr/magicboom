"""The Regnum's purple sun (mixin/client/PurpleSunMixin): a granulated disc and, apart, its corona of rays."""
import math
import os

from animal_skins import mix, noise
from world_assets import ROOT, png

N = 256


def disc(r, a, x, y):
    if r > 0.47:
        return (210, 130, 255, int(255 * max(0.0, 1 - (r - 0.47) / 0.08)))
    grain = noise(1, x, y, 9) * 0.6 + noise(2, x, y, 4) * 0.4
    spot = noise(3, x, y, 28)
    c = mix((126, 36, 204), (232, 160, 255), (grain - 0.25) * 1.9)
    if spot > 0.68:
        c = mix(c, (70, 12, 130), (spot - 0.68) * 5)
    c = mix(c, (255, 236, 255), (0.2 - r) * 3.5)
    c = mix(c, (255, 190, 255), (r - 0.40) * 14)
    return c + (255,)


def corona(r, a, x, y):
    long_rays = max(0.0, math.cos(a * 8)) ** 12
    short_rays = max(0.0, math.cos(a * 8 + math.pi)) ** 24 * 0.7
    wisps = noise(4, x, y, 20) * 0.5 + noise(5, x, y, 7) * 0.2
    halo = max(0.0, 1 - (r - 0.25) / 0.45) ** 2
    ray = long_rays * max(0.0, 1 - r) + short_rays * max(0.0, 1 - r / 0.75)
    alpha = min(1.0, halo * (0.45 + wisps) + ray * 0.9)
    if 0.66 < r < 0.675 and math.sin(a * 36) > -0.4:
        alpha = max(alpha, 0.55)  # a thin broken ring of runes
    return mix((236, 180, 255), (110, 36, 220), (r - 0.25) * 1.6) + (int(255 * alpha * (r < 1)),)


for name, paint, scale in (('purple_sun', disc, 0.55), ('purple_corona', corona, 1.0)):
    pixels = {}
    for y in range(N):
        for x in range(N):
            dx, dy = (x + 0.5) / N * 2 - 1, (y + 0.5) / N * 2 - 1
            r = math.hypot(dx, dy) * (scale if name == 'purple_sun' else 1.0)
            color = paint(r, math.atan2(dy, dx), x, y)
            if color[3]:
                pixels[x, y] = color
    png(os.path.join(ROOT, 'textures', 'environment', name + '.png'), (N, N), pixels)
