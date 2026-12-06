"""The villager-layout skins (wizards, masters, keeper, guardian), the ghast-layout wisps and the animal
skins (hound, Pyraxis, crawler, beast, falcon). See mob_skins.py."""
import numpy as np

from mobart import *  # noqa: F403
from mob_skins import seeded, rv, emblem, lames, rivet, outlined


# --- Villager layout (64x64) ------------------------------------------------------------------------------------

def villager(name, st):
    sh = Sheet(64, 64)
    skin = ramp(st.get('skin', 'd8a77f'), 5, 0.035, cool=0.03, warm=0.03)
    robe, trim = rv(st['robe'], 0.06), rv(st['trim'], 0.07)
    hat = rv(st['hat'], 0.06) if st.get('hat') else None
    beard = rv(st['beard'], 0.05) if st.get('beard') else None
    apron = rv(st['apron'], 0.06) if st.get('apron') else None
    rmat = st.get('mat', 'cloth')
    iris = st.get('eye', (74, 54, 36))
    glow = st.get('glow')
    extra = st.get('extra', [])

    def head(f):
        r = seeded(name, 'head', f.name)
        void = st.get('void')
        f.material('hide', skin, r)
        if hat is not None and f.name != 'bottom':
            top = 3.2
            if f.name == 'top':
                f.material('cloth', hat, r)
                if 'stars' in extra:
                    for _ in range(7):
                        f.fill(f.disc(r.uniform(1, 7), r.uniform(1, 7), 0.28), (236, 236, 255))
            else:
                f.rgb[f.rect(0, 0, 8, top)] = hat[np.clip(np.digitize(cnoise(r, f.W, f.H, 1.5, 1.5)[f.rect(0, 0, 8, top)], [0.25, 0.5, 0.8]) + 1, 0, 4)]
                f.fill(f.rect(0, top - 0.7, 8, top), trim[2])
                f.fill(f.rect(0, top, 8, top + 0.55), skin[0] * 0.78)
                if f.name == 'front':
                    gem = f.disc(4, top - 0.35, 0.5)
                    f.fill(gem, np.array(glow or (255, 224, 120), float))
        if st.get('hood') and f.name in ('left', 'right', 'back'):
            f.material('cloth', hat, r)
        if f.name == 'front':
            if st.get('hood') or void is not None:
                f.fill(f.rect(0, 0, 1.0, 10) | f.rect(7.0, 0, 8, 10) | f.rect(0, 0, 8, 2.2), hat[2])
                if void is not None:
                    f.fill(f.rect(1.0, 2.2, 7.0, 10), np.array(void, float))
            if void is None:
                f.fill(f.rect(1.3, 4.0, 3.2, 4.4), skin[0] * 0.7)
                f.fill(f.rect(4.8, 4.0, 6.7, 4.4), skin[0] * 0.7)
            if 'goggles' in extra:
                f.fill(f.rect(0, 3.3, 8, 4.1), trim[1])
                for sx in (2.2, 5.8):
                    f.fill(f.disc(sx, 4.8, 1.15), trim[3])
                    f.fill(f.disc(sx, 4.8, 0.8), (120, 220, 210))
                    f.fill(f.disc(sx - 0.25, 4.55, 0.25), (255, 255, 255))
                f.fill(f.rect(3.4, 4.6, 4.6, 4.95), trim[1])
            else:
                if void is None or glow is None:
                    eyes(f, 'round' if void is None else 'glow', iris if void is None else glow, 4, 5.0, 1.8, 0.8)
                else:
                    eyes(f, 'glow', glow, 4, 5.0, 1.7, 1.0)
            if 'glasses' in extra:
                for sx in (2.2, 5.8):
                    ring_ = f.disc(sx, 5.0, 1.25) & ~f.disc(sx, 5.0, 0.98)
                    f.fill(ring_, trim[3])
                f.fill(f.rect(3.45, 4.85, 4.55, 5.15), trim[3])
            if beard is not None:
                m = f.poly([(0.7, 6.0), (7.3, 6.0), (7.7, 8.0), (4, 10), (0.3, 8.0)])
                f.rgb[m] = beard[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.35, 1.5)[m], [0.2, 0.45, 0.75]) + 1, 0, 4)]
                f.fill(f.rect(1.5, 6.5, 6.5, 7.1), beard[1])
                f.fill(f.line((4, 7.4), (4, 9.6), 0.2), beard[1])
            elif void is None:
                f.fill(f.rect(3.0, 7.8, 5.0, 8.15), skin[0] * 0.6)
            if 'stubble' in extra:
                m = (cnoise(r, f.W, f.H, 0.25, 0.25) > 0.55) & f.rect(1, 6.3, 7, 9.5)
                f.fill(m, skin[0] * 0.8, 0.6)
        if f.name in ('left', 'right') and beard is not None:
            f.fill(f.rect(0, 5.5, 8, 9), beard[2])
        if f.name == 'back' and st.get('hair'):
            hp = rv(st['hair'], 0.05)
            f.fill(f.rect(0, 3.2, 8, 7.5), hp[2])
        f.light()

    def nose(f):
        f.material('hide', skin, seeded(name, 'nose', f.name))
        f.rgb = f.rgb * 0.92
        f.light()

    def body(f):
        f.material('cloth', robe * 0.8, seeded(name, 'body', f.name))
        f.light()

    def robe_painter(f):
        r = seeded(name, 'robe', f.name)
        f.material(rmat, robe, r)
        if f.name in ('front', 'back'):
            back = f.name == 'back'
            for fx in (1.3, 2.7, 5.3, 6.7):
                f.fill(f.line((fx, 1.5), (fx + (0.25 if fx < 4 else -0.25), 17), 0.28), robe[1])
            f.fill(f.line((4, 1.0), (4, 17), 0.3), robe[1] if back else robe[0])
            if not back:
                v = f.poly([(2.2, 0), (5.8, 0), (4, 2.7)])
                f.fill(v, skin[1] if not st.get('collar_dark') else (14, 10, 18))
                f.fill(f.poly([(1.4, 0), (2.2, 0), (4, 3.0), (3.6, 3.3)]) | f.poly([(6.6, 0), (5.8, 0), (4, 3.0), (4.4, 3.3)]), trim[3])
            if 'mantle' in extra:
                f.fill(f.rect(0, 0, 8, 2.0), trim[2])
                f.fill(f.rect(0, 1.7, 8, 2.1), trim[0])
            if apron is not None and not back:
                f.material('cloth', apron, r)
                f.fill(f.rect(0, 0, 1.8, 18) | f.rect(6.2, 0, 8, 18) | f.rect(0, 0, 8, 4.4), robe[2])
                m = f.rect(1.8, 4.4, 6.2, 16.4)
                f.rgb[m] = apron[np.clip(np.digitize(cnoise(r, f.W, f.H, 1.2, 4)[m], [0.25, 0.5, 0.78]) + 1, 0, 4)]
                f.fill(f.rect(2.4, 9.0, 3.8, 10.4), apron[0])
                f.fill(f.rect(4.2, 9.0, 5.6, 10.4), apron[0])
                f.fill(f.line((1.8, 4.4), (4, 3.0), 0.3) | f.line((6.2, 4.4), (4, 3.0), 0.3), apron[0])
            band(f, 7.4, 8.8, trim, r, studs=False)
            if not back:
                f.fill(f.rect(3.4, 7.4, 4.6, 8.8), trim[4])
                f.fill(f.rect(3.7, 7.7, 4.3, 8.5), trim[1])
                if 'bottles' in extra:
                    for k, c in enumerate(((90, 220, 120), (200, 90, 220), (240, 190, 70))):
                        bx = 1.0 + k * 1.1
                        f.fill(f.rect(bx, 8.6, bx + 0.7, 10.4), c)
                        f.fill(f.rect(bx + 0.1, 8.3, bx + 0.6, 8.7), (120, 90, 60))
                if 'quill' in extra:
                    f.fill(f.line((6.5, 4.5), (5.2, 1.2), 0.5), (236, 230, 214))
                    f.fill(f.line((6.5, 4.5), (6.7, 5.2), 0.3), (40, 30, 24))
                if st.get('emblem'):
                    emblem(f, st['emblem'], 4, 5.0, 1.9, trim)
            if st.get('emblem') and back:
                emblem(f, st['emblem'], 4, 6.5, 2.8, trim)
            band(f, 15.8, 18, trim, r)
            if 'runes' in extra:
                runes(f, r, glow or (190, 255, 255), 4, (1.2, 2.0, 6.8, 15))
        else:
            f.fill(f.line((f.w / 2, 1), (f.w / 2, 17), 0.28), robe[1])
            band(f, 7.4, 8.8, trim, r)
            band(f, 15.8, 18, trim, r)
        f.light()

    def arm(f):
        r = seeded(name, 'arm', f.name)
        f.material(rmat, robe, r)
        if f.name not in ('top', 'bottom'):
            band(f, 5.6, 8, trim, r)
            f.fill(f.line((f.w / 2, 0.5), (f.w / 2, 5.4), 0.26), robe[1])
        if f.name == 'top':
            f.fill(f.rect(0, 0, f.w, f.h), trim[2])
        f.light()

    def bar(f):
        r = seeded(name, 'bar', f.name)
        f.material(rmat, robe, r)
        if f.name == 'front':
            f.fill(f.rect(0, 0, 1.6, 4) | f.rect(6.4, 0, 8, 4), trim[2])
            f.fill(f.rect(1.8, 0.6, 6.2, 3.4), skin[2])
            f.fill(f.rect(1.8, 0.6, 6.2, 0.95), skin[1])
            for sx in (2.9, 4.0, 5.1):
                f.fill(f.line((sx, 2.0), (sx, 3.3), 0.14), skin[1])
        f.light()

    def leg(f):
        r = seeded(name, 'leg', f.name)
        f.material('cloth', robe * 0.62, r)
        if f.name not in ('top', 'bottom'):
            boot = f.rect(0, 9.0, f.w, 12)
            bp = rv(st.get('boot', '3a2a20'))
            f.rgb[boot] = bp[np.clip(np.rint(2 + (0.5 - (f.y[boot] - 9) / 3) * 2), 0, 4).astype(int)]
            f.fill(f.rect(0, 9.0, f.w, 9.35), trim[2])
        f.light()

    sh.box(0, 0, 8, 10, 8, head, 'head')
    sh.box(24, 0, 2, 4, 2, nose, 'nose')
    sh.box(16, 20, 8, 12, 6, body, 'body')
    sh.box(0, 38, 8, 18, 6, robe_painter, 'robe')
    sh.box(44, 22, 4, 8, 4, arm, 'arm')
    sh.box(40, 38, 8, 4, 4, bar, 'bar')
    sh.box(0, 22, 4, 12, 4, leg, 'leg')
    return sh


VILLAGERS = {
    'wizard_alchemist': dict(robe='4a8a6a', trim='c9a23a', hat='3a6a52', apron='a07a4a', skin='d8a77f', extra=['goggles', 'bottles'], boot='4a3a28'),
    'wizard_elder': dict(robe='e6e2f0', trim='c9a23a', hat='5a5aa8', beard='f0f0f2', skin='dcb48e', eye=(120, 160, 210), extra=['stars', 'mantle'], boot='6a5a48'),
    'wizard_scribe': dict(robe='2f4f8a', trim='e8d9a8', hat='1f2f55', skin='e2bc98', extra=['glasses', 'quill'], boot='2a2a3a'),
    'wizard_villager': dict(robe='8a7a66', trim='5a4a3a', hat='6a5a4a', skin='d6a57c', hair='4a3426', extra=[], boot='3a2a20'),
    'wizard_wanderer': dict(robe='5a6a3a', trim='a03a30', hat='4a5a32', hood=True, skin='c9946c', extra=['stubble', 'mantle'], hair='3a2a20', boot='3a2e22'),
    'wizard_woodwright': dict(robe='6b4a2a', trim='c9b27a', hat='5a7a3a', beard='6a4a2a', apron='8a6a3a', skin='d2a074', extra=['stubble'], boot='3a2a1a'),
    'keeper': dict(robe='1a1424', trim='a050e8', hat='1a1424', hood=True, void=(6, 4, 10), glow=(190, 100, 255), skin='1a1424', extra=['runes', 'mantle'], boot='120e18', collar_dark=True),
    'island_guardian': dict(robe='8a8f86', trim='56604c', hat='6c726a', mat='stone', void=(14, 18, 20), glow=(110, 232, 255), skin='6c726a', extra=['runes'], boot='3c4036', collar_dark=True),
    'master_arcanum': dict(robe='7b3fa0', trim='f2c300', hat='4a2276', beard='d8d4e8', skin='ddb894', emblem='arcane', eye=(150, 90, 255), extra=['stars', 'mantle'], boot='2a1a3a'),
    'master_ignis': dict(robe='b01e23', trim='f2a030', hat='5a1216', beard='2a1a18', skin='c8946c', emblem='flame', eye=(255, 140, 40), extra=['mantle'], boot='1a1210'),
    'master_terra': dict(robe='2f7d36', trim='8a5a30', hat='1e4a2a', beard='6a4a2a', skin='cf9c70', emblem='leaf', eye=(110, 200, 90), extra=['mantle'], boot='3a2a1a'),
    'master_aer': dict(robe='e8c040', trim='6b7b8c', hat='4a6a8a', beard='f2f4f8', skin='e0bf9a', emblem='wind', eye=(130, 190, 240), extra=['stars', 'mantle'], boot='5a6a82'),
    'master_lumen': dict(robe='f2f0e6', trim='e0b84a', hat='d8c070', beard='f0e6c0', skin='e6c8a2', emblem='sun', eye=(255, 220, 120), extra=['mantle'], boot='8a7a50'),
    'master_umbra': dict(robe='2e2e3c', trim='6a4c93', hat='241838', hood=True, void=(6, 4, 12), glow=(180, 130, 255), skin='241838', emblem='moon', extra=['mantle'], boot='120e18', collar_dark=True),
}


# --- Ghast layout (64x32) ----------------------------------------------------------------------------------------

def ghast(name, st):
    sh = Sheet(64, 32)
    rp, tp = rv(st['ramp']), rv(st['trim'])
    glow = st['glow']

    def body(f):
        r = seeded(name, 'body', f.name)
        f.material(st['mat'], rp, r)
        pat = st.get('pattern')
        if pat == 'streaks':
            for k in range(-2, 6):
                f.fill(f.line((-1, k * 4.0), (17, k * 4.0 + 9), 1.1), tp[3], 0.5)
                f.fill(f.line((-1, k * 4.0 + 1.2), (17, k * 4.0 + 10.2), 0.3), tp[4], 0.7)
        elif pat == 'swirl':
            for k in range(3):
                a = np.linspace(0.3, 5.2, 24)
                rr = 1.0 + a * 1.35
                pts = list(zip(8 + rr * np.cos(a + k * 2.09), 8 + rr * np.sin(a + k * 2.09)))
                for p0, p1 in zip(pts, pts[1:]):
                    f.fill(f.line(p0, p1, 0.55), tp[3], 0.55)
        elif pat == 'wings' and f.name != 'front':
            for (cx, cy, rr) in ((4.4, 5, 3.3), (11.6, 5, 3.3), (4.4, 11.5, 2.6), (11.6, 11.5, 2.6)):
                f.fill(f.disc(cx, cy, rr), tp[1])
                f.fill(f.disc(cx, cy, rr * 0.72), tp[3])
                f.fill(f.disc(cx, cy, rr * 0.4), (30, 22, 20))
                f.fill(f.disc(cx - rr * 0.15, cy - rr * 0.15, rr * 0.14), (255, 255, 255))
        elif pat == 'cracks':
            cracks(f, r, glow, 4)
        elif pat == 'wisps':
            for k in range(5):
                x = 1.5 + k * 3.3
                f.fill(f.line((x, 0), (x + 1.2 * np.sin(k), 8), 0.7), tp[3], 0.35)
                f.fill(f.line((x + 1.2 * np.sin(k), 8), (x - 0.8, 16), 0.5), tp[3], 0.25)
        if f.name == 'front':
            if st.get('face') == 'imp':
                eyes(f, st['eyes'], glow, 8, 6.8, 3.4, 2.4)
                f.fill(f.rect(3.2, 10.6, 12.8, 14.2), (22, 8, 8))
                for k in range(8):
                    x = 3.6 + k * 1.15
                    f.fill(f.poly([(x, 10.6), (x + 1.0, 10.6), (x + 0.5, 12.4)]), (240, 232, 214))
                    f.fill(f.poly([(x + 0.5, 14.2), (x + 1.5, 14.2), (x + 1.0, 12.8)]), (240, 232, 214))
                f.glow(f.rect(3.2, 10.6, 12.8, 14.2), glow, 1.0, 0.3)
            else:
                eyes(f, st['eyes'], glow, 8, 7.4, 3.4, 2.4)
                if st.get('mouth') == 'grim':
                    f.fill(f.poly([(3.4, 11.2), (8, 12.8), (12.6, 11.2), (12.0, 13.8), (8, 15.0), (4.0, 13.8)]), (6, 8, 10))
                    f.glow(f.poly([(3.4, 11.2), (8, 12.8), (12.6, 11.2)]), glow, 0.8, 0.25)
        f.light(0.8)

    def tentacle(f):
        r = seeded(name, 'tentacle', f.name)
        f.material(st['mat'], rp, r)
        if f.name not in ('top', 'bottom'):
            tip = f.rect(0, f.h - 3.0, f.w, f.h)
            if st.get('tip_glow'):
                f.rgb[tip] = np.array(glow, float) * (0.6 + 0.4 * (f.y[tip] - (f.h - 3)) / 3)[..., None]
            else:
                f.rgb[tip] = rp[1]
        f.light(0.6)

    sh.box(0, 0, 16, 16, 16, body, 'body')
    sh.box(0, 0, 2, 11, 2, tentacle, 'tentacle')
    return sh


GHASTS = {
    'mirror_wisp': dict(mat='metal', ramp='b9b4d6', trim='ece8ff', glow=(176, 110, 255), eyes='round', pattern='streaks'),
    'ember_imp': dict(mat='hide', ramp='a8321f', trim='ff9a2a', glow=(255, 190, 60), eyes='glow', pattern='cracks', face='imp', tip_glow=True),
    'gale_wisp': dict(mat='ghost', ramp='c4def0', trim='ffffff', glow=(255, 244, 150), eyes='slit', pattern='swirl'),
    'radiant_moth': dict(mat='fur', ramp='ecdca8', trim='d9b24a', glow=(255, 214, 90), eyes='round', pattern='wings'),
    'grave_wisp': dict(mat='shadow', ramp='26343c', trim='5fd6c8', glow=(100, 255, 220), eyes='hollow', pattern='wisps', mouth='grim', tip_glow=True),
}


# --- Animals -------------------------------------------------------------------------------------------------------

def simple(name, mat, rp, deco=None, lightness=1.0):
    def painter(f):
        r = seeded(name, f.part, f.name, str(f.w))
        f.material(mat, rp, r)
        if deco:
            deco(f, r)
        f.light(lightness)
    return painter


def hound(name):
    sh = Sheet(64, 32)
    fur, ember = rv('3a3230', 0.05), rv('ff7a20', 0.08)
    glow = (255, 128, 40)

    def head(f, r):
        if f.name == 'front':
            eyes(f, 'glow', glow, 3, 2.4, 1.55, 0.8)
            f.fill(f.rect(2.4, 4.4, 3.6, 5.0), (16, 12, 12))
        elif f.name == 'top':
            cracks(f, r, glow, 1)

    def snout(f, r):
        if f.name == 'front':
            f.fill(f.rect(0.8, 0.2, 2.2, 1.2), (14, 10, 10))
            f.fill(f.line((1.5, 1.2), (1.5, 2.6), 0.15), (14, 10, 10))
        f.rgb = f.rgb * 0.88

    def mane(f, r):
        cracks(f, r, glow, 2)
        if f.name == 'top':
            f.glow(f.rect(1, 1, 7, 6), glow, 1.0, 0.25)

    def bodyd(f, r):
        if f.name in ('top', 'left', 'right'):
            cracks(f, r, glow, 1)
        if f.name == 'bottom':
            f.rgb = f.rgb * 1.3

    def leg(f, r):
        if f.name not in ('top', 'bottom'):
            paw = f.rect(0, 5.8, f.w, 8)
            f.rgb[paw] = rv('26201e')[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.3, 0.3)[paw], [0.3, 0.6, 0.85]) + 1, 0, 4)]

    def tail(f, r):
        if f.name not in ('top', 'bottom'):
            tip = f.rect(0, 5.0, f.w, 8)
            f.rgb[tip] = ember[np.clip(np.rint(1 + (f.y[tip] - 5) * 1.3), 0, 4).astype(int)]

    def ear(f, r):
        f.rgb = f.rgb * 0.95
        if f.name == 'front':
            f.fill(f.rect(0.4, 0.4, 1.6, 1.6), (90, 30, 24))
    sh.box(0, 0, 6, 6, 4, simple(name, 'fur', fur, head), 'head')
    sh.box(16, 14, 2, 2, 1, simple(name, 'fur', fur, ear), 'ear')
    sh.box(0, 10, 3, 3, 4, simple(name, 'fur', fur * 0.9, snout), 'snout')
    sh.box(18, 14, 6, 9, 6, simple(name, 'fur', fur, bodyd), 'body')
    sh.box(21, 0, 8, 6, 7, simple(name, 'fur', fur * 1.05, mane), 'mane')
    sh.box(0, 18, 2, 8, 2, simple(name, 'fur', fur, leg), 'leg')
    sh.box(9, 18, 2, 8, 2, simple(name, 'fur', fur, tail), 'tail')
    return sh


def pyraxis(name):
    sh = Sheet(64, 32)
    rock, ember = rv('3a2428', 0.05), rv('ff8a24', 0.08)
    glow = (255, 150, 40)

    def head(f, r):
        cracks(f, r, glow, 3)
        if f.name == 'front':
            eyes(f, 'glow', (255, 220, 120), 4, 3.4, 1.9, 1.2)
            f.fill(f.rect(1.8, 5.5, 6.2, 7.2), (14, 6, 6))
            for k in range(5):
                f.fill(f.poly([(2.0 + k * 0.9, 5.5), (2.9 + k * 0.9, 5.5), (2.45 + k * 0.9, 6.5)]), (236, 220, 200))
            f.fill(f.poly([(0.4, 0), (1.4, 2.0), (2.4, 0)]) | f.poly([(5.6, 0), (6.6, 2.0), (7.6, 0)]), rock[4])
    def rod(f, r):
        m = f.rect(0, 0, f.w, f.h)
        f.rgb[m] = ember[np.clip(np.rint(3.2 - np.abs(f.x[m] - f.w / 2) * 1.4 - (np.sin(f.y[m] * 2.4) > 0.6) * 1.2), 0, 4).astype(int)]
        f.fill(f.rect(0, 0, f.w, 0.4), (255, 240, 180))
    sh.box(0, 0, 8, 8, 8, simple(name, 'stone', rock, head), 'head')
    sh.box(0, 16, 2, 8, 2, simple(name, 'stone', ember, rod, 0.3), 'rod')
    return sh


def crawler(name):
    sh = Sheet(64, 32)
    bark = rv('4a3a2a', 0.06)
    green = (155, 224, 112)

    def head(f, r):
        if f.name == 'front':
            eyes(f, 'multi', (255, 70, 48), 4, 3.6, 1.7, 1.0)
            f.fill(f.rect(1.6, 6.4, 2.4, 8) | f.rect(5.6, 6.4, 6.4, 8), (230, 224, 206))
        mossy(f, r)

    def mossy(f, r):
        m = (cnoise(r, f.W, f.H, 1.4, 1.4) > 0.64)
        mp = rv('4f7a35', 0.07)
        f.rgb[m] = mp[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.6, 0.6)[m], [0.3, 0.55, 0.8]) + 1, 0, 4)]

    def bodyd(f, r):
        mossy(f, r)
        cracks(f, r, green, 1)

    def leg(f, r):
        if f.name not in ('left', 'right'):
            for x in np.arange(2.0, f.w, 3.2):
                f.fill(f.rect(x, 0, x + 0.45, f.h), bark[0])
            f.fill(f.rect(f.w - 2.0, 0, f.w, f.h), rv('4f7a35')[2])
        mossy(f, r) if f.name == 'top' else None
    sh.box(32, 4, 8, 8, 8, simple(name, 'bark', bark, head), 'head')
    sh.box(0, 0, 6, 6, 6, simple(name, 'bark', bark, bodyd), 'body0')
    sh.box(0, 12, 10, 8, 12, simple(name, 'bark', bark, bodyd), 'body1')
    sh.box(18, 0, 16, 2, 2, simple(name, 'bark', bark * 0.95, leg), 'leg')
    return sh


def beast(name):
    sh = Sheet(64, 32)
    bark = rv('5a4a32', 0.06)
    bone = (226, 216, 190)

    def thorns(f, r, n):
        for _ in range(n):
            x, y = r.uniform(0.6, f.w - 0.6), r.uniform(0.6, f.h - 0.6)
            f.fill(f.poly([(x - 0.35, y + 0.5), (x, y - 0.7), (x + 0.35, y + 0.5)]), bone)
            f.fill(f.line((x - 0.3, y + 0.55), (x + 0.3, y + 0.55), 0.18), bark[0])

    def moss(f, r):
        m = (cnoise(r, f.W, f.H, 1.6, 1.6) > 0.66) & (f.y < f.h * 0.6)
        mp = rv('4f7a35', 0.07)
        f.rgb[m] = mp[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.6, 0.6)[m], [0.3, 0.55, 0.8]) + 1, 0, 4)]

    def head(f, r):
        moss(f, r)
        if f.name == 'front':
            eyes(f, 'glow', (255, 190, 60), 4, 3.3, 2.5, 0.85)
            f.fill(f.poly([(0, 6.2), (1.0, 8), (1.4, 6.2)]) | f.poly([(8, 6.2), (7.0, 8), (6.6, 6.2)]), bone)
        if f.name in ('top', 'left', 'right'):
            thorns(f, r, 4)

    def snout(f, r):
        f.rgb = rv('3a2e22')[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.5, 0.5), [0.3, 0.6, 0.85]) + 1, 0, 4)]
        if f.name == 'front':
            f.fill(f.rect(0.9, 1.0, 1.5, 1.9), (10, 8, 6))
            f.fill(f.rect(2.5, 1.0, 3.1, 1.9), (10, 8, 6))

    def bodyd(f, r):
        moss(f, r)
        if f.name in ('top', 'left', 'right', 'back'):
            thorns(f, r, int(f.w * f.h / 9))
        if f.name == 'bottom':
            f.rgb = f.rgb * 0.8

    def leg(f, r):
        if f.name not in ('top', 'bottom'):
            f.fill(f.rect(0, 4.4, f.w, 6), rv('2e2418')[2])
    sh.box(0, 0, 8, 8, 8, simple(name, 'bark', bark, head), 'head')
    sh.box(16, 16, 4, 3, 1, simple(name, 'bark', bark, snout), 'snout')
    sh.box(28, 8, 10, 16, 8, simple(name, 'bark', bark, bodyd), 'body')
    sh.box(0, 16, 4, 6, 4, simple(name, 'bark', bark, leg), 'leg')
    return sh


def falcon(name):
    sh = Sheet(64, 32)
    slate, white, gold = rv('4a5a7a', 0.06), rv('e8eef8', 0.04), rv('e8b830', 0.07)
    zig = (255, 226, 70)

    def head(f, r):
        if f.name in ('front', 'left', 'right', 'back'):
            f.fill(f.rect(0, 0, f.w, 1.4), rv('2a3248')[2])
        if f.name == 'front':
            f.rgb[f.rect(0.4, 2.6, 3.6, 5.8)] = white[2]
            eyes(f, 'round', (255, 214, 60), 2, 2.2, 1.0, 0.75)
        f.fill(f.poly([(1.2, 0), (2, -0.5), (2.8, 0), (2, 1.6)]), zig) if f.name == 'top' else None

    def beak(f, r):
        f.material('hide', gold, r)
        if f.name == 'front':
            f.fill(f.line((0.4, 1.3), (3.6, 1.3), 0.2), gold[0])

    def bodyd(f, r):
        if f.name == 'front':
            f.rgb[f.rect(0.8, 0.8, 5.2, 7.5)] = white[np.clip(np.digitize(cnoise(r, f.W, f.H, 0.6, 1.0)[f.rect(0.8, 0.8, 5.2, 7.5)], [0.25, 0.5, 0.8]) + 1, 0, 4)]
            f.fill(f.poly([(2.8, 1.5), (4.2, 1.5), (3.4, 3.6), (4.4, 3.6), (2.4, 6.5), (3.0, 4.2), (2.0, 4.2)]), zig)
        if f.name == 'back':
            f.fill(f.poly([(2.2, 1.0), (3.8, 1.0), (3.0, 3.4), (4.2, 3.4), (2.0, 6.6), (2.7, 4.4), (1.8, 4.4)]), zig, 0.9)

    def leg(f, r):
        f.material('hide', gold, r)
        if f.name == 'front':
            f.fill(f.rect(0, 4.0, 3, 5), gold[3])
            for x in (0.4, 1.4, 2.4):
                f.fill(f.rect(x, 4.2, x + 0.3, 5), gold[0])

    def wing(f, r):
        f.material('feather', rv('3a4a6a', 0.06), r)
        if f.name in ('right', 'left'):
            for k in range(3):
                f.fill(f.line((0.5, 0.8 + k * 1.8), (5.5, 1.2 + k * 1.8), 0.4), zig, 0.9)
    sh.box(0, 0, 4, 6, 3, simple(name, 'feather', slate, head), 'head')
    sh.box(14, 0, 4, 2, 2, simple(name, 'hide', gold, beak), 'beak')
    sh.box(14, 4, 2, 2, 2, simple(name, 'hide', rv('f0902a', 0.07)), 'wattle')
    sh.box(0, 9, 6, 8, 6, simple(name, 'feather', slate, bodyd), 'body')
    sh.box(26, 0, 3, 5, 3, simple(name, 'hide', gold, leg), 'leg')
    sh.box(24, 13, 1, 4, 6, simple(name, 'feather', rv('3a4a6a', 0.06), wing), 'wing')
    return sh


def all_skins():
    d = {n: (lambda n=n, st=st: villager(n, st)) for n, st in VILLAGERS.items()}
    d.update({n: (lambda n=n, st=st: ghast(n, st)) for n, st in GHASTS.items()})
    d.update({'cinder_hound': lambda: hound('cinder_hound'), 'pyraxis': lambda: pyraxis('pyraxis'), 'root_crawler': lambda: crawler('root_crawler'),
              'thorn_beast': lambda: beast('thorn_beast'), 'storm_falcon': lambda: falcon('storm_falcon')})
    return d
