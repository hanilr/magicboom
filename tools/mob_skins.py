"""All creature skins, drawn from zero (see mobart.py). Layouts follow the vanilla models the mod reuses:
zombie (64x64: 19 creatures), villager (64x64: wizards, masters, keeper, guardian), ghast (64x32: the
wisps), and the wolf, blaze, spider, pig and chicken for the hound, Pyraxis, crawler, beast and falcon.

    python tools/mob_skins.py                 draws them all into textures/entity
    python tools/mob_skins.py name ...        only these
    python tools/mob_skins.py --preview out.png name ...   front views to look at
"""
import hashlib
import os
import sys

import numpy as np
from scipy import ndimage as ndi

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mobart import *  # noqa: E402,F403
import mobart  # noqa: E402

OUT = os.path.join(ROOT, 'entity')


def seeded(name, *parts):
    return np.random.default_rng(int(hashlib.sha256(('|'.join((name,) + parts)).encode()).hexdigest()[:8], 16))


def rv(color, step=0.06):
    return ramp(color, 5, step)


# --- Decorations that several creatures share ------------------------------------------------------------------

def lames(f, ys, rp, x0=0.35, x1=None):
    x1 = f.w - 0.35 if x1 is None else x1
    for y in ys:
        f.fill(f.rect(x0, y, x1, y + 0.25), rp[0])
        f.fill(f.rect(x0, y + 0.25, x1, y + 0.6), np.minimum(rp[4] * 0.95, 255))


def rivet(f, x, y, rp):
    f.fill(f.disc(x, y, 0.32), rp[0] * 0.8)
    f.fill(f.disc(x - 0.08, y - 0.08, 0.18), rp[4])


def outlined(f, mask, color_rp, edge=0.9):
    grown = ndi.binary_dilation(mask, iterations=max(1, int(S * 0.2)))
    f.fill(grown & ~mask, color_rp[0] * 0.7)
    idx = np.clip(np.rint(2.2 + (0.5 - (f.y - f.y[mask].min()) / max(np.ptp(f.y[mask]), 0.1)) * 2.4), 1, 4).astype(int)
    f.rgb[mask] = color_rp[idx][mask]


def emblem(f, kind, cx, cy, s, rp):
    t = np.zeros((f.H, f.W), bool)
    if kind == 'arcane':
        pts = []
        for i in range(16):
            a = -np.pi / 2 + i * np.pi / 8
            r = s if i % 2 == 0 else s * 0.45
            pts.append((cx + np.cos(a) * r, cy + np.sin(a) * r))
        t = f.poly(pts)
    elif kind == 'flame':
        t = f.poly([(cx, cy - s), (cx + s * 0.55, cy - s * 0.2), (cx + s * 0.7, cy + s * 0.5), (cx, cy + s), (cx - s * 0.7, cy + s * 0.5), (cx - s * 0.5, cy - s * 0.1), (cx - s * 0.15, cy - s * 0.35)])
    elif kind == 'leaf':
        t = f.ell(cx, cy, s * 0.62, s) & f.poly([(cx, cy - s), (cx + s, cy), (cx, cy + s), (cx - s, cy)]) | f.line((cx, cy), (cx, cy + s * 1.3), 0.3)
    elif kind == 'wind':
        for k in range(3):
            a = np.linspace(0.3, 2 * np.pi * 0.9, 14)
            r = s * (0.25 + 0.75 * a / (2 * np.pi))
            pts = list(zip(cx + r * np.cos(a + k * 2.09), cy + r * np.sin(a + k * 2.09)))
            for p0, p1 in zip(pts, pts[1:]):
                t |= f.line(p0, p1, 0.4)
    elif kind == 'sun':
        t = f.disc(cx, cy, s * 0.5)
        for k in range(8):
            a = k * np.pi / 4
            t |= f.poly([(cx + np.cos(a - 0.25) * s * 0.6, cy + np.sin(a - 0.25) * s * 0.6), (cx + np.cos(a) * s, cy + np.sin(a) * s), (cx + np.cos(a + 0.25) * s * 0.6, cy + np.sin(a + 0.25) * s * 0.6)])
    elif kind == 'moon':
        t = f.disc(cx - s * 0.15, cy, s) & ~f.disc(cx + s * 0.45, cy - s * 0.25, s * 0.8)
    outlined(f, t, rp)
    return t


# --- Zombie layout (64x64) --------------------------------------------------------------------------------------

def humanoid(name, st):
    sh = Sheet(64, 64)
    rp, tp = rv(st['ramp']), rv(st['trim'], 0.07)
    skin = rv(st.get('skin', st['ramp']), 0.05)
    glow, void = st['glow'], np.array(st.get('void', (10, 7, 14)), float)
    mat, extra = st['mat'], st.get('extra', [])
    arm_h = 14 if st.get('stalker') else 12

    def seeds(f, part):
        return seeded(name, part, f.name)

    def finish(f, r, part):
        if 'cracks' in extra and f.name in ('front', 'back', 'left', 'right') and part in ('head', 'body', 'arm', 'leg'):
            cracks(f, r, glow, 1 if part != 'body' else 2, glow=True)
        if 'moss' in extra:
            m = (cnoise(r, f.W, f.H, 1.5, 1.5) > 0.62) & (f.y < f.h * 0.55 if f.name != 'top' else True)
            mp = rv(st.get('moss', '4f7a35'), 0.07)
            f.rgb[m] = mp[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.6, 0.6)[m], [0.3, 0.55, 0.8]) + 1, 0, 4)]
        f.light()

    def head(f):
        r = seeds(f, 'head')
        hm = st.get('head')
        f.material('hide' if hm is None else st.get('head_mat', mat), skin if hm is None else rp, r)
        if f.name == 'front':
            if hm == 'hood':
                op = f.rect(1.3, 1.8, 6.7, 7.8)
                f.fill(op, void)
                f.fill(f.rect(0.8, 1.3, 7.2, 8) & ~op, tp[2])
                f.fill(f.rect(0.8, 1.3, 7.2, 1.8) | f.rect(0.8, 1.3, 1.3, 8) | f.rect(6.7, 1.3, 7.2, 8), tp[3])
            elif hm == 'helm':
                f.fill(f.rect(0.9, 2.7, 7.1, 4.5), void)
                f.fill(f.rect(3.55, 2.7, 4.45, 6.6), rp[3])
                f.fill(f.rect(0.9, 4.5, 7.1, 8), rp[1])
                lames(f, [5.3, 6.0, 6.7], rp, 1.3, 3.2)
                lames(f, [5.3, 6.0, 6.7], rp, 4.8, 6.7)
                f.fill(f.rect(0.9, 2.3, 7.1, 2.7), tp[3])
            elif hm == 'mask':
                f.fill(f.rect(0.5, 0.5, 7.5, 8), rp[1])
                f.fill(f.ell(4, 4.2, 3.2, 3.7), rp[3])
                f.fill(f.line((4, 4.8), (3.8, 6.0), 0.25), rp[1])
                f.fill(f.ell(4, 4.2, 3.2, 3.7) & ~f.ell(4, 4.2, 2.9, 3.4), rp[4])
                f.fill(f.rect(0.5, 0.5, 7.5, 1.0), tp[3])
            else:
                f.fill(f.rect(1.4, 3.15, 3.0, 3.5), skin[0])
                f.fill(f.rect(5.0, 3.15, 6.6, 3.5), skin[0])
                f.fill(f.line((4, 4.6), (4, 5.7), 0.5), skin[1])
            eyes(f, st['eyes'], glow, 4, 4.0 if hm in ('hood', 'mask', None) else 3.6, 1.5)
            mouth(f, st.get('mouth'), 4, 6.4)
        elif f.name == 'top':
            if hm in ('helm', 'hood'):
                f.fill(f.rect(3.6, 0, 4.4, 8), tp[3])
        elif hm in ('hood', 'helm', 'mask') and f.name in ('left', 'right', 'back'):
            f.fill(f.rect(0, 7.1, 8, 8), tp[2])
            if hm == 'helm' and f.name != 'back':
                f.fill(f.rect(2.8, 2.6, 5.2, 4.2), void)
        finish(f, r, 'head')

    def hat(f):
        f.a = np.zeros((f.H, f.W))
        kind = st.get('hat')
        if kind is None:
            return
        hp = tp if st.get('hat_trim', True) else rp
        r = seeds(f, 'hat')
        if kind == 'crown':
            m = f.rect(0, 0, 8, 2.1) if f.name not in ('top', 'bottom') else (f.rect(0, 0, 8, 1.4) | f.rect(0, 0, 1.4, 8) | f.rect(6.6, 0, 8, 8) | f.rect(0, 6.6, 8, 8))
            if f.name == 'bottom':
                return
            f.a[m] = 1
            f.rgb[m] = hp[np.clip(np.rint(3 - (f.y[m] / 2.1) * 1.4), 1, 4).astype(int)]
            if f.name == 'front':
                f.fill(f.disc(4, 1.0, 0.55), np.array(glow, float))
                f.glow(f.disc(4, 1.0, 0.55), glow, 0.6, 0.4)
        elif kind == 'spikes':
            if f.name == 'bottom':
                return
            m = f.rect(0, 0, 8, 1.0)
            for k in range(4):
                cx = 1 + k * 2
                m |= f.poly([(cx - 0.9, 3.0), (cx, 0), (cx + 0.9, 3.0)]) if f.name != 'top' else f.rect(cx - 0.6, 0, cx + 0.6, 8)
            f.a[m] = 1
            f.rgb[m] = hp[np.clip(np.rint(2 + (1 - f.y[m] / 3) * 1.8), 0, 4).astype(int)]
        elif kind == 'hair':
            hc = rv(st.get('hair', '2a2020'), 0.05)
            if f.name == 'bottom':
                return
            if f.name == 'front':
                m = f.rect(0, 0, 8, 2.0) | f.rect(0, 0, 1.0, 5) | f.rect(7.0, 0, 8, 5)
                m &= ~f.poly([(2, 2.0), (3, 2.7), (4.5, 2.1), (6, 2.8), (6, 2.0)])
            elif f.name in ('left', 'right'):
                m = f.rect(0, 0, 8, 3.0) | f.rect(0, 0, 2.5, 8 if st.get('long_hair') else 6)
            else:
                m = f.rect(0, 0, 8, 8 if st.get('long_hair') else 6.5)
            if f.name == 'top':
                m = f.rect(0, 0, 8, 8)
            f.a[m] = 1
            f.rgb[m] = hc[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.4, 1.4)[m], [0.2, 0.45, 0.75]) + 1, 0, 4)]
        elif kind == 'crest':
            if f.name in ('top',):
                m = f.rect(3.2, 0, 4.8, 8)
            elif f.name in ('front', 'back'):
                m = f.rect(3.0, 0, 5.0, 2.6)
            else:
                m = f.rect(0, 0, 8, 1.6)
            f.a[m] = 1
            f.rgb[m] = hp[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.4, 0.8)[m], [0.2, 0.5, 0.8]) + 1, 0, 4)]
        f.light()

    def body(f):
        r = seeds(f, 'body')
        bm = st.get('body', 'plate')
        f.material(st.get('body_mat', mat), rp, r)
        if f.name in ('front', 'back'):
            back = f.name == 'back'
            if bm == 'plate':
                if not back:
                    for cx0 in (0.7, 4.2):
                        pl = f.rect(cx0, 0.7, cx0 + 3.1, 5.2)
                        f.rgb[pl] = np.clip(rp[np.clip(np.rint(2.6 + (0.5 - (f.y[pl] - 0.7) / 4.5) * 1.8), 1, 4).astype(int)], 0, 255)
                        f.fill(pl & (f.x < cx0 + 0.25), rp[4])
                        f.fill(f.rect(cx0, 5.0, cx0 + 3.1, 5.3), rp[0])
                    f.fill(f.rect(3.75, 0, 4.25, 6.0), rp[0])
                    lames(f, [6.3, 7.1, 7.9], rp, 0.6, 7.4)
                else:
                    f.fill(f.rect(3.7, 0, 4.3, 9), rp[0])
                    for cx0 in (0.6, 4.3):
                        f.fill(f.rect(cx0, 0.6, cx0 + 3.1, 5.8), rp[3])
                        f.fill(f.rect(cx0, 5.6, cx0 + 3.1, 5.9), rp[0])
                band(f, 8.9, 10.3, tp, r, studs=True)
                lames(f, [10.5, 11.2], tp, 0.2)
                gem = f.disc(4, 9.6, 0.55)
                f.glow(gem, glow, 0.6, 0.5)
                f.fill(gem, np.array(glow, float))
                for (rx, ry) in ((0.5, 0.5), (7.5, 0.5), (0.5, 5.7), (7.5, 5.7)):
                    rivet(f, rx, ry, rp)
            elif bm == 'robe':
                for fx in (1.3, 2.7, 5.3, 6.7):
                    f.fill(f.line((fx, 1.5), (fx + (0.2 if fx < 4 else -0.2), 11.5), 0.28), rp[1])
                f.fill(f.line((4, 1.0), (4, 11.5), 0.3), rp[0] if not back else rp[1])
                if not back:
                    v = f.poly([(2.2, 0), (5.8, 0), (4, 2.6)])
                    f.fill(v, void)
                    f.fill(f.poly([(1.6, 0), (2.2, 0), (4, 2.9), (3.7, 3.2)]) | f.poly([(6.4, 0), (5.8, 0), (4, 2.9), (4.3, 3.2)]), tp[3])
                band(f, 8.0, 9.2, tp, r, studs=False)
                band(f, 11.0, 12, tp, r)
                if not back:
                    f.fill(f.rect(2.3, 8.0, 5.7, 9.2) & f.disc(4, 8.6, 0.75), np.array(glow, float))
            elif bm == 'ribs':
                f.fill(f.rect(0, 0, 8, 12), rp[0])
                for k, y in enumerate((1.3, 2.9, 4.5, 6.1, 7.7)):
                    w = 3.4 - k * 0.2
                    for sgn in (-1, 1):
                        pts = [(4 + sgn * 0.5, y), (4 + sgn * w * 0.7, y - 0.4), (4 + sgn * w, y + 0.7)]
                        for a, b in zip(pts, pts[1:]):
                            f.fill(f.line(a, b, 0.55), rp[4])
                            f.fill(f.line((a[0], a[1] + 0.3), (b[0], b[1] + 0.3), 0.3), rp[2])
                f.fill(f.rect(3.7, 0.5, 4.3, 10), rp[3])
                band(f, 10.3, 12, tp, r)
            elif bm == 'rags':
                f.fill(f.rect(0, 0, 8, 12), skin[2])
                cl = f.poly([(0, 0), (8, 0), (8, 9.5), (6.5, 8.6), (5.2, 10.4), (3.6, 8.8), (2.0, 10.2), (0.8, 8.9), (0, 9.6)])
                f.rgb[cl] = rv(st.get('rag', '3c3a3f'))[np.clip(np.digitize(cnoise(r, f.W, f.H, 1.0, 3)[cl], [0.25, 0.5, 0.78]) + 1, 0, 4)]
                f.fill(f.line((2, 0.5), (3.4, 4), 0.35), rp[0])
                f.fill(f.rect(2.5, 9.4, 5.5, 9.9) & ~cl, rp[0])
            else:   # bare
                f.fill(f.line((4, 1.0), (4, 7.5), 0.3), skin[1])
                for k in range(3):
                    f.fill(f.line((1.8, 3.6 + k * 1.5), (6.2, 3.6 + k * 1.5), 0.25), skin[1])
                f.fill(f.ell(2.4, 2.2, 1.7, 1.2), skin[3]) if not back else None
                f.fill(f.ell(5.6, 2.2, 1.7, 1.2), skin[3]) if not back else None
                band(f, 9.4, 10.6, tp, r, studs=True)
            if 'runes' in extra:
                runes(f, r, glow, 4 if not back else 5, (1.0, 1.0, 7.0, 8.0))
            if 'emblem' in extra and not back:
                emblem(f, st.get('emblem', 'arcane'), 4, 3.0, 1.9, tp)
            if 'emblem' in extra and back:
                emblem(f, st.get('emblem', 'arcane'), 4, 4.0, 2.6, tp)
            if 'cape' in extra and back:
                cp = rv(st.get('cape', '2a2438'))
                f.material('cloth', cp, r)
                f.fill(f.line((2.0, 0.5), (1.4, 11.8), 0.3), cp[1])
                f.fill(f.line((6.0, 0.5), (6.6, 11.8), 0.3), cp[1])
                band(f, 10.8, 12, tp, r)
            if 'threads' in extra and not back:
                for k in range(-4, 9):
                    f.fill(f.line((k, 0), (k + 6, 12), 0.18), tp[4])
        else:
            if bm in ('plate',):
                lames(f, [3.0, 5.2, 7.4], rp, 0.2)
                band(f, 8.9, 10.3, tp, r, studs=False)
                lames(f, [10.5, 11.2], tp, 0.2)
            elif bm == 'robe':
                f.fill(f.line((f.w / 2, 1), (f.w / 2, 11.5), 0.28), rp[1])
                band(f, 8.0, 9.2, tp, r)
                band(f, 11.0, 12, tp, r)
            elif bm == 'ribs':
                for y in (1.3, 3.1, 4.9, 6.7):
                    f.fill(f.line((0.3, y), (f.w - 0.3, y + 0.5), 0.5), rp[3])
        finish(f, r, 'body')

    def arm(f):
        r = seeds(f, 'arm')
        am = st.get('arms', 'pauldron')
        f.material(st.get('arm_mat', mat), skin if am in ('bare', 'claws') else rp, r)
        if am == 'pauldron' and f.name != 'bottom':
            band(f, 0, 3.0, tp, r)
            f.fill(f.line((0.3, 3.0), (f.w - 0.3, 3.0), 0.25), tp[0])
            rivet(f, f.w / 2, 1.4, tp)
            band(f, arm_h - 3.6, arm_h, tp, r, studs=False)
            lames(f, [arm_h - 3.6], tp, 0.1)
        elif am == 'sleeve' and f.name != 'bottom':
            band(f, arm_h - 3.0, arm_h, tp, r)
            f.fill(f.rect(0, arm_h - 3.0, f.w, arm_h - 2.7), tp[0])
            f.fill(f.line((f.w / 2, 0.5), (f.w / 2 + 0.2, arm_h - 3.2), 0.26), rp[1])
        elif am == 'claws' and f.name != 'bottom':
            f.fill(f.rect(0, arm_h - 3.0, f.w, arm_h), skin[1])
            if f.name == 'front':
                for k in range(4):
                    f.fill(f.poly([(0.3 + k, arm_h - 0.2), (0.8 + k, arm_h), (1.0 + k * 0.0, arm_h - 0.2)]), (230, 224, 206))
        elif am == 'bare':
            f.fill(f.line((f.w / 2, 1), (f.w / 2 + 0.3, arm_h - 3), 0.3), skin[1])
        if f.name == 'bottom':
            f.fill(f.rect(0, 0, f.w, f.h), skin[2])
        if 'runes' in extra and f.name in ('front', 'back'):
            runes(f, r, glow, 2, (0.8, 3.2, 3.2, arm_h - 4))
        finish(f, r, 'arm')

    def leg(f):
        r = seeds(f, 'leg')
        lm = st.get('legs', 'greaves')
        f.material(st.get('leg_mat', mat), skin if lm == 'bare' else rp, r)
        if lm == 'greaves' and f.name not in ('top', 'bottom'):
            band(f, 5.2, 6.8, tp, r)
            f.fill(f.disc(f.w / 2, 6.0, 0.9) if f.name == 'front' else f.rect(0, 0, 0, 0), tp[4])
            boot = f.rect(0, 9.0, f.w, 12)
            f.rgb[boot] = rv(st.get('boot', '2a2420'))[np.clip(np.rint(2 + (0.5 - (f.y[boot] - 9) / 3) * 2), 0, 4).astype(int)]
            f.fill(f.rect(0, 9.0, f.w, 9.3), tp[3])
            f.fill(f.rect(0, 11.5, f.w, 12), (14, 12, 12))
        elif lm == 'robe' and f.name not in ('top', 'bottom'):
            band(f, 9.8, 12, tp, r)
            f.fill(f.line((f.w / 2, 0), (f.w / 2, 9.5), 0.26), rp[1])
        elif lm == 'bare' and f.name not in ('top', 'bottom'):
            f.fill(f.rect(0, 9.5, f.w, 12), skin[1])
        if f.name == 'bottom':
            f.fill(f.rect(0, 0, f.w, f.h), (24, 20, 20))
        finish(f, r, 'leg')

    sh.box(0, 0, 8, 8, 8, head, 'head')
    sh.box(32, 0, 8, 8, 8, hat, 'hat')
    sh.box(16, 16, 8, 12, 4, body, 'body')
    sh.box(40, 16, 4, arm_h, 4, arm, 'arm')
    if not st.get('stalker'):
        sh.box(32, 48, 4, 12, 4, arm, 'arm')
    sh.box(0, 16, 4, 12, 4, leg, 'leg')
    sh.box(16, 48, 4, 12, 4, leg, 'leg')
    if st.get('stalker'):
        def horn(f):
            f.material('bone', rv(st.get('horn', 'd8d0b8')), seeded(name, 'horn', f.name))
            f.light()
        sh.box(56, 0, 2, 4, 2, horn, 'horn')
    return sh


HUMANOIDS = {
    'rune_construct': dict(mat='stone', ramp='7a7490', trim='3c3850', glow=(184, 128, 255), eyes='glow', head=None, hat=None, body='plate', arms='pauldron', legs='greaves',
                           extra=['runes', 'cracks'], skin='6f6a84', boot='34304a'),
    'thread_weaver': dict(mat='cloth', ramp='6a4a9a', trim='cfc6e6', glow=(232, 220, 255), eyes='multi', head='hood', hat=None, body='robe', arms='sleeve', legs='robe',
                          extra=['threads'], void=(14, 8, 24)),
    'aetheron': dict(mat='cloth', ramp='e8e4f2', trim='6a3fb5', glow=(167, 124, 255), eyes='hollow', head='mask', hat='crown', body='robe', arms='sleeve', legs='robe',
                     extra=['runes'], step=0.05),
    'flame_warden': dict(mat='metal', ramp='34302f', trim='b8341f', glow=(255, 154, 42), eyes='visor', head='helm', hat='spikes', body='plate', arms='pauldron', legs='greaves',
                         extra=['cracks'], boot='1a1514'),
    'stone_sentinel': dict(mat='stone', ramp='7a7d70', trim='56604c', glow=(155, 224, 112), eyes='glow', head=None, hat=None, body='plate', arms='pauldron', legs='greaves',
                           extra=['moss'], skin='6c7064', boot='3c4034'),
    'terramach': dict(mat='stone', ramp='5d5a4c', trim='4a6a30', glow=(184, 240, 96), eyes='glow', head=None, hat='spikes', hat_trim=False, body='bare', arms='claws', legs='greaves',
                      extra=['moss', 'runes', 'cracks'], skin='5a5748', moss='4a7a30', boot='2e2c24'),
    'tempest_herald': dict(mat='metal', ramp='9fb4cc', trim='f4f8ff', glow=(255, 228, 90), eyes='visor', head='helm', hat='crest', body='plate', arms='pauldron', legs='greaves',
                           extra=['emblem'], emblem='wind', boot='5a6a82'),
    'zephyros': dict(mat='cloth', ramp='a8c8e6', trim='e0b84a', glow=(180, 225, 255), eyes='glow', head=None, hat='hair', hair='f0f0f4', long_hair=True, body='robe', arms='sleeve', legs='robe',
                     extra=['emblem'], emblem='wind', skin='e0c4a0', mouth='grim'),
    'dawn_sentinel': dict(mat='metal', ramp='e9e4d2', trim='d9b24a', glow=(159, 216, 255), eyes='visor', head='helm', hat='crest', body='plate', arms='pauldron', legs='greaves',
                          extra=['emblem'], emblem='sun', boot='8a7a50'),
    'light_warden': dict(mat='metal', ramp='f4efdc', trim='f0c24a', glow=(255, 243, 160), eyes='hollow', head='mask', hat='crown', body='plate', arms='pauldron', legs='greaves',
                         extra=['emblem', 'cape'], emblem='sun', cape='e8e2cc', boot='a08a50'),
    'solara': dict(mat='metal', ramp='f0d070', trim='fff2b8', glow=(255, 255, 255), eyes='hollow', head='mask', hat='spikes', body='plate', arms='pauldron', legs='greaves',
                   extra=['emblem'], emblem='sun', boot='b08a30', step=0.07),
    'shade': dict(mat='shadow', ramp='2a2438', trim='3e3452', glow=(232, 240, 255), eyes='hollow', head='hood', hat=None, body='rags', arms='bare', legs='bare',
                  extra=[], skin='221c30', rag='1e1a2a', void=(4, 3, 8)),
    'hollow_knight': dict(mat='metal', ramp='3e3a46', trim='6a4c93', glow=(160, 112, 255), eyes='visor', head='helm', hat='crest', body='plate', arms='pauldron', legs='greaves',
                          extra=['cracks', 'cape'], cape='241e30', boot='1a1620'),
    'tenebris': dict(mat='shadow', ramp='241d30', trim='8a5ad0', glow=(190, 130, 255), eyes='glow', head=None, hat='spikes', body='plate', arms='pauldron', legs='greaves',
                     extra=['cracks', 'cape', 'runes'], cape='1a1424', skin='1c1626', boot='120e18'),
    'dread_enemy': dict(mat='hide', ramp='6c7880', trim='3c3a3f', glow=(255, 80, 48), eyes='glow', head=None, hat=None, body='rags', arms='claws', legs='bare',
                        extra=[], skin='6c7880', mouth='teeth'),
    'lurker': dict(mat='bark', ramp='2c2632', trim='4a4056', glow=(232, 240, 255), eyes='glow', head=None, hat=None, body='ribs', arms='claws', legs='bare',
                   extra=[], skin='2c2632', stalker=True, mouth='teeth', horn='cfc8d8'),
    'reaver': dict(mat='hide', ramp='7a1c22', trim='4a0e12', glow=(255, 176, 64), eyes='slit', head=None, hat=None, body='ribs', arms='claws', legs='bare',
                   extra=['cracks'], skin='7a1c22', stalker=True, mouth='teeth', horn='e8d8c0'),
    'phantom': dict(mat='ghost', ramp='c4d2d6', trim='94a6ac', glow=(160, 255, 240), eyes='hollow', head=None, hat=None, body='rags', arms='bare', legs='bare',
                    extra=[], skin='b8c8cc', rag='8e9ea6', stalker=True, mouth='grim', horn='dce6e8', step=0.05),
    # The marauders of the villages' war (docs/world.md section 4.4).
    'marauder': dict(mat='hide', ramp='54382c', trim='a03228', glow=(255, 150, 60), eyes='slit', head='mask', hat=None, body='plate', arms='pauldron', legs='greaves',
                     extra=['cape'], cape='3a1a1a', skin='b08c72', boot='2a1e18'),
    'hexer': dict(mat='cloth', ramp='3c2a52', trim='c060e0', glow=(210, 120, 255), eyes='glow', head='hood', hat=None, body='robe', arms='sleeve', legs='robe',
                  extra=['runes'], skin='8a7a9a', void=(10, 4, 18)),
    'warlord': dict(mat='metal', ramp='4a3836', trim='d0502a', glow=(255, 120, 40), eyes='visor', head='helm', hat='spikes', body='plate', arms='pauldron', legs='greaves',
                    extra=['cape', 'cracks'], cape='5a1214', boot='1e1414'),
    'ruin_warden': dict(mat='stone', ramp='8a8472', trim='b8903a', glow=(255, 192, 64), eyes='glow', head=None, hat=None, body='plate', arms='pauldron', legs='greaves',
                        extra=['moss', 'runes'], skin='7c7664', stalker=True, horn='b8a888', boot='4a4638', moss='56783a'),
}


# --- Previews ----------------------------------------------------------------------------------------------------

def preview_humanoid(sh, layout='zombie'):
    """A front view assembled from the faces, to judge the look."""
    def crop(x, y, w, h):
        return sh.rgb[int(y * S):int((y + h) * S), int(x * S):int((x + w) * S)], sh.a[int(y * S):int((y + h) * S), int(x * S):int((x + w) * S)]
    parts = [((8, 8, 8, 8), (4, 0)), ((20, 20, 8, 12), (4, 8)), ((44, 20, 4, 12), (0, 8)), ((36, 52, 4, 12), (12, 8)),
             ((4, 20, 4, 12), (4, 20)), ((20, 52, 4, 12), (8, 20))]
    if layout == 'villager':
        parts = [((8, 8, 8, 10), (4, 0)), ((6, 44, 8, 18), (4, 10)), ((48, 26, 4, 8), (0, 12)), ((48, 26, 4, 8), (12, 12))]
    W, H = 16 * S, 32 * S
    rgb, a = np.zeros((H, W, 3)), np.zeros((H, W))
    for (sx, sy, sw, sh_), (dx, dy) in parts:
        c, al = crop(sx, sy, sw, sh_)
        y0, x0 = int(dy * S), int(dx * S)
        rgb[y0:y0 + c.shape[0], x0:x0 + c.shape[1]] = np.where(al[..., None] > 0, c, rgb[y0:y0 + c.shape[0], x0:x0 + c.shape[1]])
        a[y0:y0 + c.shape[0], x0:x0 + c.shape[1]] = np.maximum(a[y0:y0 + c.shape[0], x0:x0 + c.shape[1]], al)
    if layout == 'zombie':
        c, al = crop(40, 8, 8, 8)
        rgb[0:8 * S, 4 * S:12 * S] = np.where(al[..., None] > 0, c, rgb[0:8 * S, 4 * S:12 * S])
    return rgb, a


def preview_sheet(items, out, scale=3, cols=6):
    tiles = []
    for rgb, a in items:
        k = max(1, int(round(scale * 4 / S))) if rgb.shape[1] <= 16 * S else 1
        tiles.append((np.kron(rgb, np.ones((k, k, 1))), np.kron(a, np.ones((k, k)))))
    th = max(t[0].shape[0] for t in tiles) + 6
    tw = max(t[0].shape[1] for t in tiles) + 6
    rows = (len(tiles) + cols - 1) // cols
    cv = np.zeros((rows * th, cols * tw, 3)) + np.array([60, 62, 72])
    for i, (rgb, a) in enumerate(tiles):
        y0, x0 = (i // cols) * th + 3, (i % cols) * tw + 3
        al = a[..., None]
        cv[y0:y0 + rgb.shape[0], x0:x0 + rgb.shape[1]] = cv[y0:y0 + rgb.shape[0], x0:x0 + rgb.shape[1]] * (1 - al) + rgb * al
    s = Sheet(1, 1)
    s.rgb, s.a = cv, np.ones(cv.shape[:2])
    s.save(out)


# --- Registry & main ---------------------------------------------------------------------------------------------

def all_skins():
    d = {n: (lambda n=n, st=st: humanoid(n, st)) for n, st in HUMANOIDS.items()}
    try:
        import mob_skins2
        d.update(mob_skins2.all_skins())
    except ImportError:
        pass
    return d


def main(argv):
    skins = all_skins()
    if argv and argv[0] == '--preview':
        out, names = argv[1], argv[2:] or list(skins)
        items = []
        for n in names:
            sh = skins[n]()
            if n in HUMANOIDS:
                items.append(preview_humanoid(sh))
            elif n.startswith(('wizard_', 'master_', 'keeper', 'island')):
                items.append(preview_humanoid(sh, 'villager'))
            else:
                items.append((sh.rgb, sh.a))
        preview_sheet(items, out)
        return
    done = 0
    for n, fn in skins.items():
        if argv and n not in argv:
            continue
        fn().save(os.path.join(OUT, n + '.png'))
        done += 1
    print('drew %d skins' % done)


if __name__ == '__main__':
    main(sys.argv[1:])
