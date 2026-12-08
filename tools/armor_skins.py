"""The school uniform layers worn on the body, drawn per body part (owner decision, 2026-12-06: the old
layers were one flat grid of tiles and looked wrong on the model). 64x32 layout like the vanilla armor:

  layer_1  hood (head), robe (body and arms), boots (the lower legs)
  layer_2  leggings (the waist and the legs)

Transparent pixels show what is underneath: the face through the hood, the hands below the sleeves.

    python tools/armor_skins.py [--preview out.png]
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mobart import *  # noqa: E402,F403
from mob_skins import seeded, rv, emblem, rivet, preview_sheet  # noqa: E402
from art64_items import S as SCHOOLS  # noqa: E402

EMBLEM = {'arcanum': 'arcane', 'ignis': 'flame', 'terra': 'leaf', 'aer': 'wind', 'lumen': 'sun', 'umbra': 'moon'}
BOOT = {'arcanum': '2a1a3a', 'ignis': '1a1210', 'terra': '3a2a1a', 'aer': '5a6a82', 'lumen': '8a7a50', 'umbra': '120e18'}
MAT = {'umbra': 'shadow'}


def armor(school, layer):
    t = SCHOOLS[school]
    name = 'uniform_%s_%d' % (school, layer)
    sh = Sheet(64, 32)
    cp, tp, gp = rv(t['cloth'], 0.065), rv(t['trim'], 0.07), rv(t['gem'], 0.08)
    bp = rv(BOOT[school], 0.06)
    glow = np.array(t['glow'], float)
    mat = MAT.get(school, 'cloth')

    def base(f, part):
        r = seeded(name, part, f.name)
        f.material(mat, cp, r)
        return r

    def gem(f, x, y, rr=0.55):
        m = f.disc(x, y, rr)
        f.glow(m, gp[4], 0.5, 0.3)
        f.fill(m, gp[3])
        f.fill(f.disc(x - rr * 0.3, y - rr * 0.3, rr * 0.35), gp[4])

    def folds(f, x0, x1, y0, y1, n):
        for k in range(1, n):
            x = x0 + (x1 - x0) * k / n
            f.fill(f.line((x, y0), (x + (0.15 if k % 2 else -0.15), y1), 0.26), cp[1])
            f.fill(f.line((x + 0.4, y0 + 0.5), (x + 0.5, y1 - 0.6), 0.14), cp[3], 0.6)

    def head(f):
        r = base(f, 'head')
        if f.name == 'bottom':
            f.a[:] = 0
            return
        if f.name == 'top':
            f.fill(f.rect(3.7, 0, 4.3, 8), cp[0])
            f.fill(f.rect(0, 0, 8, 0.6) | f.rect(0, 7.4, 8, 8) | f.rect(0, 0, 0.6, 8) | f.rect(7.4, 0, 8, 8), tp[2])
        elif f.name == 'front':
            op = f.rect(1.7, 2.6, 6.3, 8)
            f.fill(f.rect(1.1, 2.0, 6.9, 8) & ~op, tp[2])
            f.fill(f.rect(1.1, 2.0, 6.9, 2.5) | f.rect(1.1, 2.0, 1.6, 8) | f.rect(6.4, 2.0, 6.9, 8), tp[3])
            f.fill(f.rect(1.1, 2.4, 6.9, 2.6) | f.rect(1.6, 2.6, 1.8, 8) | f.rect(6.2, 2.6, 6.4, 8), tp[0])
            gem(f, 4, 1.1, 0.6)
            f.a[op] = 0
        else:
            f.fill(f.rect(0, 7.0, 8, 8), tp[2])
            f.fill(f.rect(0, 7.0, 8, 7.3), tp[3])
            if f.name == 'back':
                f.fill(f.line((4, 0), (4, 7), 0.28), cp[0])
                gem(f, 4, 6.2, 0.45)
            else:
                f.fill(f.line((1.0, 0.6), (1.6, 6.8), 0.26), cp[1])
        f.light()

    def robe(f):
        r = base(f, 'robe')
        if f.name == 'bottom':
            f.a[:] = 0
            return
        if f.name == 'top':
            f.fill(f.rect(0, 0, 8, 0.7) | f.rect(0, 3.3, 8, 4) | f.rect(0, 0, 0.7, 4) | f.rect(7.3, 0, 8, 4), tp[2])
            f.light()
            return
        if f.name in ('front', 'back'):
            back = f.name == 'back'
            folds(f, 0.4, 7.6, 1.5, 11.5, 6)
            if not back:
                f.fill(f.poly([(2.2, 0), (5.8, 0), (4, 2.7)]), cp[0] * 0.5)
                f.fill(f.poly([(1.5, 0), (2.2, 0), (4, 3.0), (3.6, 3.3)]) | f.poly([(6.5, 0), (5.8, 0), (4, 3.0), (4.4, 3.3)]), tp[3])
                f.fill(f.line((4, 3.0), (4, 11.5), 0.28), cp[0])
                emblem(f, EMBLEM[school], 4, 5.0, 1.8, tp)
            else:
                emblem(f, EMBLEM[school], 4, 4.6, 2.9, tp)
            band(f, 8.0, 9.4, tp, r, studs=True)
            gem(f, 4, 8.7, 0.6) if not back else None
            band(f, 10.6, 12, tp, r)
            f.fill(f.rect(0, 10.6, 8, 10.9), tp[0])
        else:
            folds(f, 0, 4, 1.5, 11.5, 3)
            band(f, 8.0, 9.4, tp, r)
            band(f, 10.6, 12, tp, r)
        f.light()

    def arm(f):
        r = base(f, 'arm')
        if f.name == 'bottom':
            f.a[:] = 0
            return
        if f.name == 'top':
            f.fill(f.rect(0, 0, f.w, f.h), tp[2])
            f.light()
            return
        band(f, 0, 1.6, tp, r)
        f.fill(f.rect(0, 1.6, f.w, 1.85), tp[0])
        f.fill(f.line((f.w / 2, 2.2), (f.w / 2 + 0.1, 8.0), 0.26), cp[1])
        band(f, 8.2, 10.2, tp, r)
        f.fill(f.rect(0, 8.2, f.w, 8.45), tp[0])
        if f.name == 'front':
            gem(f, f.w / 2, 9.2, 0.42)
        f.a[f.rect(0, 10.2, f.w, 12)] = 0
        f.light()

    def boot(f):
        r = base(f, 'boot')
        if f.name == 'top':
            f.a[:] = 0
            return
        f.material('hide', bp, r)
        if f.name == 'bottom':
            f.rgb = bp[0] * np.ones((f.H, f.W, 3))
            return
        f.a[f.rect(0, 0, f.w, 7.4)] = 0
        band(f, 7.4, 8.6, tp, r)
        f.fill(f.rect(0, 7.4, f.w, 7.65), tp[4])
        f.fill(f.rect(0, 11.1, f.w, 12), bp[0] * 0.8)
        if f.name == 'front':
            gem(f, f.w / 2, 8.0, 0.4)
            f.fill(f.line((0.5, 10.0), (3.5, 10.0), 0.2), bp[4])
        f.light()

    def waist(f):
        r = base(f, 'waist')
        if f.name in ('top', 'bottom'):
            f.a[:] = 0
            return
        band(f, 0, 2.2, tp, r, studs=True)
        f.fill(f.rect(0, 2.2, f.w, 2.5), tp[0])
        f.a[f.rect(0, 2.5, f.w, 12)] = 0
        if f.name == 'front':
            gem(f, 4, 1.1, 0.7)
        f.light()

    def leg(f):
        r = base(f, 'leg')
        if f.name == 'top':
            f.light()
            return
        if f.name == 'bottom':
            f.a[:] = 0
            return
        folds(f, 0.2, f.w - 0.2, 1.5, 9.4, 3)
        f.fill(f.line((f.w / 2, 0), (f.w / 2, 9.4), 0.26), cp[1]) if f.name == 'front' else None
        band(f, 9.6, 12, tp, r)
        f.fill(f.rect(0, 9.6, f.w, 9.85), tp[0])
        if f.name == 'front':
            f.fill(f.rect(0, 0, f.w, 0.3), tp[3])
            gem(f, f.w / 2, 5.4, 0.45)
        f.light()

    if layer == 1:
        sh.box(0, 0, 8, 8, 8, head, 'head')
        sh.box(16, 16, 8, 12, 4, robe, 'body')
        sh.box(40, 16, 4, 12, 4, arm, 'arm')
        sh.box(0, 16, 4, 12, 4, boot, 'boot')
    else:
        sh.box(16, 16, 8, 12, 4, waist, 'waist')
        sh.box(0, 16, 4, 12, 4, leg, 'leg')
    return sh


def main(argv):
    out = os.path.join(ROOT, 'models', 'armor')
    if argv and argv[0] == '--preview':
        items = []
        for sc in SCHOOLS:
            for layer in (1, 2):
                a = armor(sc, layer)
                items.append((a.rgb, a.a))
        preview_sheet(items, argv[1], scale=1, cols=4)
        return
    sys.exit('superseded: tools/pixel_items.py draws the uniform layers now')
    for sc in SCHOOLS:
        for layer in (1, 2):
            armor(sc, layer).save(os.path.join(out, 'uniform_%s_layer_%d.png' % (sc, layer)))
    print('drew 12 armor layers')


if __name__ == '__main__':
    main(sys.argv[1:])
