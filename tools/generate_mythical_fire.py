#!/usr/bin/env python3
"""The mythical beasts of fire: Encore, the Curtain Call, and Moltilda, the Slow Burn. All art here is original.

Writes their models, textures, glows, animations, items, loot and names. Run from anywhere:
python3 tools/generate_mythical_fire.py  (needs Pillow). The building tools are the ones in generate_mythical_beasts.py:
one model pixel is one texture pixel is 1/16 block, +y is up, a beast faces -z, +x is its left. Bones named "hoard..."
are its weak spot.
"""
import json, math
from PIL import Image, ImageDraw
import generate_mythical_beasts as g
from generate_mythical_beasts import ASSETS, TEX, S, bar, bone, box, clip, ease, flank, limb, pairs, patch, pulse, ramp, smooth, tone, write

CRIMSON = ramp('1a0610 36091a 610e22 921a24 c22f22 e2532b f48a50')
FLAME = ramp('6a1606 ae340a e4601a fa942c ffc24e ffe490 fffbe2')
SOOT = ramp('0c0910 19131d 2a202c 3f303d 5a4550 7c6268 a78b8a')
IVORY = ramp('64493f 8f6f5d b8977c d9bd9e efdcc0 fbf0de fffdf6')
GILT = ramp('3f1d0c 72400f ac6c18 dba032 f6cc58 ffe998 fffbe0')
ASH = ramp('2a282b 45424a 625e66 827d83 a39d9f c4bfbe e4e1dd')
# The colour of the phoenix's fire shows what it has learned: nothing yet, blades, arrows, magic. One glow sheet for each.
LEARNED = [FLAME, ramp('22303c 3f5a70 6a8ea8 9cc0d4 c6e0ec e8f5fa ffffff'), ramp('0d3316 1b6128 309442 5cc052 9ae074 d0f5a2 f8ffe6'), ramp('2c0d56 521d9c 7d3cd6 a767f5 cc9bff e7d0ff fcf6ff')]

# Moltilda: molten rock, cold basalt over it, volcanic glass, a pale belly and peridots, which really do grow in basalt.
MAGMA = ramp('230a12 47101a 7a1a1c b22d1c e4501c fb8424 ffb83a ffe070 fff8cc')
BASALT = ramp('0c1017 181e28 27303c 394654 526270 788990 aebab6')
GLASS = ramp('0d0816 1c1129 301c46 4b2d66 6f4a8e 9c79b6 d3b6de')
CREAM = ramp('4b2a30 744547 9f6b60 c4957f dfbd9f f2dcbf fdf3dd')
PERIDOT = ramp('10260f 21501b 3a7f24 63b031 9bd94d cbf281 f6ffd6')

# ---------------------------------------------------------------- shapes
def norm(v): l = math.hypot(*v) or 1; return [c / l for c in v]
def cross(a, b): return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
def add(p, d, k): return [p[i] + d[i] * k for i in range(3)]
def lerp(a, b, t): return [a[i] + (b[i] - a[i]) * t for i in range(len(a))]
def aim(d, n):
    """Turns for a box whose far end (-z) should point along d while its top looks along n."""
    d = norm(d); k = sum(d[i] * n[i] for i in range(3)); n = norm([n[i] - d[i] * k for i in range(3)])
    z, y = (d[0], -d[1], -d[2]), (-n[0], n[1], n[2]); x = cross(y, z)
    return [-math.degrees(math.atan2(y[2], z[2])), -math.degrees(-math.asin(max(-1, min(1, x[2])))), math.degrees(math.atan2(x[1], x[0]))]
def quill(b, p, d, n, length, width, look, thick=.5, a0=0., a1=1., **info):
    """One feather (or a length of one) growing from p along d, its upper side toward n."""
    box(b, [p[0] - width / 2, p[1] - thick / 2, p[2] - length], [width, thick, length], 'feather', aim(d, n), p, faces=('up', 'down'), look=look, a0=round(a0, 2), a1=round(a1, 2), **info)
def plume(b, p, d, n, length, width, look, bend=(0, -.5, 0), parts=3, thick=.5, **info):
    """A long feather that curves: each part leans a little further along bend. b may be a list with a bone for each part."""
    d = norm(d)
    for i in range(parts):
        quill(b if isinstance(b, str) else b[min(i, len(b) - 1)], p, d, n, length / parts + .6, width, look, thick, i / parts, (i + 1) / parts, **info)
        p = add(p, d, length / parts); q = norm(add(d, bend, 1 / parts)); n = norm(add(n, norm(d), -sum(q[k] * n[k] for k in range(3)))); d = q
    return p
def mirrored(fn, b, p, d, n, *a, **k):
    for s, m in (('left', 1), ('right', -1)):
        fn(b.format(s=s) if isinstance(b, str) else [x.format(s=s) for x in b], [p[0] * m, *p[1:]], [d[0] * m, *d[1:]], [n[0] * m, *n[1:]], *a, **{q: ([v[0] * m, *v[1:]] if q == 'bend' else v) for q, v in k.items()})

# ---------------------------------------------------------------- paint
def cell(i, j, s): return ((i * 73856093 ^ j * 19349663 ^ s * 83492791) >> 5) % 101 / 100
def feather(w, h, face, info, seed):
    """A vane of slanting barbs either side of a pale shaft. The upper side is silk, the underside smoulders."""
    img, heat = Image.new('RGBA', (w, h)), Image.new('L', (w, h)); look, a0, a1 = info['look'], info['a0'], info['a1']; full = h / max(.01, a1 - a0)
    for j in range(h):
        s = 1 - (j + .5) / h if face == 'up' else (j + .5) / h; a = a0 + (a1 - a0) * s; along = a * full
        for i in range(w):
            x = (i + .5) - w / 2; e = abs(x) / (w / 2); hot = 0
            round_ = .78 if look in ('flight', 'train') else .6
            reach = 1 if a < round_ else math.sqrt(max(0, 1 - ((a - round_) / (1 - round_)) ** 2)); reach = min(reach, .55 + a * 4)
            split = cell(int(along - e * w * .5) // 3, 0 if x < 0 else 1, seed + 7)                    # barbs part here and there
            if e > reach + .02 or w > 5 and e > .7 and split < .16: continue
            barb = (along - abs(x) * 1.1) % 4; chip = patch(i, int(along), seed); edge = e > reach - 1.6 / w; shaft = abs(x) < (.6 if w % 2 else 1.1) and a < .94
            v = 3.1 + (.5 if barb < 1 else -.45 if barb >= 3 else 0) + (.35 if x < 0 else -.45) + .35 * chip - 1.6 * max(0, .3 - a) / .3
            if face == 'down' and look != 'ruff':
                c = tone(SOOT, v - .5 + 1.2 * a); rim = (a - .35) * 5 + chip
                if shaft and a > .3: c = tone(FLAME, 3.2 * a - .6 + .5 * chip); hot = 200
                elif edge and rim > 1: c = tone(FLAME, rim); hot = 255
                elif barb < 1 and a > .55 and cell(i, int(along), seed) < (a - .5): c = tone(FLAME, 1 + 2 * a); hot = 200
            elif look == 'ruff':
                c = tone(IVORY, v + .9 + 1.1 * a + (.8 if shaft else 0))
                if a > .8 and edge: c = tone(GILT, 4.2 + chip)
            elif look == 'soot':
                c = tone(SOOT, v + .7 * a + (.9 if shaft else .6 if edge else 0))
                if edge and a > .72: c = tone(FLAME, 2 + 2 * a + chip); hot = 255
            else:
                turn = {'flight': .5, 'covert': .56, 'scale': .66, 'train': .58, 'crest': .3}[look]; f = (a - turn) / (1 - turn) + .16 * chip + .12 * (1 - e)
                c = tone(CRIMSON, v - .5 + 2.6 * a + (1.1 if shaft else .5 if edge else 0))
                if look in ('flight', 'train') and .52 < f <= .68: c = tone(SOOT, v - .6 + (1 if shaft else 0))          # a dark bar before the burning end
                elif f > (0 if look != 'scale' else .45): c = tone(FLAME, {'flight': 1 + 4.3 * f * f, 'train': .8 + 4.6 * f * f, 'covert': .3 + 3.4 * f, 'scale': .2 + 3 * f, 'crest': .6 + 5 * f}[look] + (.6 if barb < 1 else -.5 if barb >= 3 else 0) - .5 * e + .4 * chip); hot = 255
                if look == 'train' and .12 < f < .5 and abs(e - .5) < .22: c = tone(GILT, 3.4 + 2 * (.5 - e) + chip); hot = 0     # gold braid down the curtain
            img.putpixel((i, j), c)
            if hot: heat.putpixel((i, j), hot)
    return img, heat

def paint(w, h, mat, face, info, seed):
    if mat == 'feather': return feather(w, h, face, info, seed)
    if mat in ROCKS: return rock(w, h, mat, face, info, seed)
    img, heat = Image.new('RGBA', (w, h)), Image.new('L', (w, h)); lift = {'up': .9, 'down': -1.4}.get(face, 0); side = lift == 0
    crack = {}
    if mat in ('shell',) and min(w, h) > 4:
        for a in range(max(w, h) * 2):
            t = a / (max(w, h) * 2); x = t * w; y = h * (.5 + .3 * math.sin(t * 6 + seed * 2.3) + .14 * math.sin(t * 19 + seed)); crack[int(x), int(y)] = 1
            if t > .4: crack[int(x), int(y + (t - .4) * h * (1 if seed % 2 else -1))] = .6
    for j in range(h):
        for i in range(w):
            down = j / max(1, h - 1) if side else .4; chip = patch(i, j, seed); rim = 1.1 if j == 0 else -1 if j == h - 1 else .4 if i == 0 else -.4 if i == w - 1 else 0; hot = 0
            run = {'north': 1, 'south': 0, 'east': 1 - i / max(1, w - 1), 'west': i / max(1, w - 1)}.get(face, 1 - j / max(1, h - 1)); run = info.get('r0', 0) + (info.get('r1', 1) - info.get('r0', 0)) * run if info.get('taper') else 0     # 0 at the root, 1 at the tip
            if mat in ('velvet', 'sootdown'):                 # small lapped feathers, each lit along its lower rim
                u, y = (j, i) if info.get('along') and face in ('east', 'west') else (i, j); row = y // 5; k = (u + row % 2 * 3) % 6 - 2.5; low = y % 5 - (1.4 + 3 * (1 - (k / 3) ** 2))
                v = 3 - 1.5 * down + lift + .35 * chip + (-1.3 if low > .3 else .8 if low > -.9 else .2 if abs(k) < 1 else -.25); c = tone(CRIMSON if mat == 'velvet' else SOOT, v)
            elif mat == 'mask':                               # lacquered ivory with a gilt edge
                v = 4.6 - 1.3 * down + lift + .35 * chip + rim * .5; c = tone(IVORY, v)
                if j in (0, h - 1) or i in (0, w - 1): c = tone(GILT, 3.8 - 1.4 * down + lift + .5 * chip)
            elif mat == 'gilt': c = tone(GILT, 3.3 - 1.6 * down + lift + .5 * chip + rim * .8 + 1.2 * run)
            elif mat == 'beak': c = tone(GILT, 1.2 + 3 * run - down + lift + .4 * chip + rim * .6) if run < .72 + .08 * chip else tone(SOOT, 2.6 + lift - down + rim)
            elif mat == 'shank':                              # ringed scales
                ring = (i if face in ('east', 'west') else j) % 4 if face not in ('north', 'south') else 1; v = 3 + lift - .5 * down + (1 if ring == 0 else -1.2 if ring == 3 else .1) + .4 * chip + (.5 if i == w // 2 else 0); c = tone(GILT, v - .5)
            elif mat == 'claw': c = tone(SOOT, 1 + 4 * (1 - run) + lift * .5) if run > .3 else tone(GILT, 2.6 + lift)
            elif mat == 'eye':
                c = tone(FLAME, 6 if abs(i - w / 2 + .5) + abs(j - h / 2 + .5) < 1.6 else 4); hot = 255
            elif mat == 'socket': c = tone(SOOT, .6 + lift * .5)
            elif mat == 'ember':                              # fire you could hold: white in the middle
                edge = min(i, w - 1 - i, j, h - 1 - j) / max(1, (min(w, h) - 1) / 2); c = tone(FLAME, 2.6 + 3 * edge + 1.4 * run + .6 * chip); hot = 255
            elif mat == 'throat': c = tone(FLAME, 1.8 + chip); hot = 180
            elif mat == 'ash': c = tone(ASH, 3 - 1.7 * down + lift + 1.1 * chip + rim * .4); hot = 0
            elif mat == 'shell':
                c = tone(SOOT, 3 - 1.5 * down + lift + .9 * chip + rim * .7); q = max((crack.get((i + dx, j + dy), 0) * (1 if dx == dy == 0 else .5) for dx in (-1, 0, 1) for dy in (-1, 0, 1)), default=0)
                if q > .8: c = tone(FLAME, 5.6); hot = 255
                elif q >= .5: c = tone(FLAME, 3 + chip); hot = 255
                elif q > .2: c = tone(FLAME, 1); hot = 200
            img.putpixel((i, j), c)
            if hot: heat.putpixel((i, j), hot)
    return img, heat

# ---------------------------------------------------------------- Encore, the Curtain Call
ARM, ELBOW, WRIST, HAND = (13, 67, -15), (52, 69, -9), (92, 69, -20), (120, 69, -12)
NAPE = [(0, 70, -22), (0, 84, -32), (0, 98, -33), (0, 110, -36)]
TAILS = [(0, 56, 22), (0, 53, 52), (0, 45, 84)]

def encore():
    bone('root', None, (0, 0, 0)); bone('body', 'root', (0, 58, 0)); bone('chest', 'body', (0, 62, -10)); bone('hips', 'body', (0, 56, 14))
    for i in range(3): bone(f'neck{i + 1}', f'neck{i}' if i else 'chest', NAPE[i])
    bone('head', 'neck3', NAPE[3]); bone('lowerjaw', 'head', (0, 107, -46)); bone('crest', 'head', (0, 119, -38))
    for i in range(3): bone(f'tail{i + 1}', f'tail{i}' if i else 'hips', TAILS[i])
    pairs('{s}wing', 'chest', ARM); pairs('{s}wingfore', '{s}wing', ELBOW); pairs('{s}wingtip', '{s}wingfore', WRIST)
    pairs('{s}leg', 'hips', (10, 50, 2)); pairs('{s}legfore', '{s}leg', (12, 33, 12)); pairs('{s}foot', '{s}legfore', (13, 7, 1))
    bone('hoardheart', 'chest', (0, 60, -30)); bone('hoardegg', 'root', (0, 0, 0))
    out = (0, 1, 0)

    # A deep keel of a breast that tapers to the tail, dressed in overlapping feathers.
    flank('chest', (0, 61, 4), (0, 64, -24), 36, 40, 'velvet'); flank('body', (0, 58, 16), (0, 60, -6), 33, 35, 'velvet'); flank('hips', (0, 56, 30), (0, 57, 12), 25, 24, 'velvet', 2)
    for row, (z, y, r, l, wide) in enumerate(((22, 58, 13, 19, 10), (13, 59, 16, 20, 11), (4, 60, 18, 21, 11), (-5, 62, 19.5, 21, 12), (-14, 64, 20, 20, 12))):
        for k in range(9):                                   # shingled down both flanks from the spine
            t = (k - 4 + (row % 2) * .5) / 4 * 128
            if abs(t) > 132: continue
            u = math.radians(t); n = (math.sin(u), math.cos(u), -.12); p = (n[0] * r, y + n[1] * r * 1.02, z)
            quill('chest' if row > 2 else 'body' if row else 'hips', p, (n[0] * .12, -.16 + n[1] * .14, 1), n, l, wide, 'scale' if abs(t) < 100 else 'soot', .6)
    for row in range(4):                                      # the breast: rows hanging from the ruff, parted over the heart
        for k in range(-3, 4):
            if row in (1, 2) and k == 0: continue
            u = (k + (.5 if row % 2 else 0)) * .36; n = (math.sin(u), -.25 + row * -.12, -math.cos(u)); p = (math.sin(u) * 19, 78 - row * 8.5, -13 - math.cos(u) * (17 - row * .8))
            quill('chest', p, (math.sin(u) * .1, -1, .12 + row * .16), n, 17, 10, 'soot' if row == 3 else 'scale', .6)
    # Its heart shows: fire in a cage of gilt ribs.
    box('hoardheart', [-5.5, 53, -34], [11, 14, 8], 'ember'); box('hoardheart', [-4, 50.5, -33], [8, 19, 6], 'ember')
    for m in (1, -1):
        for y in (53, 58.5, 64): bar('hoardheart', (8.5 * m, y + 2, -29), (1.4 * m, y, -36), 2.2, 2.2, 'gilt')
    bar('hoardheart', (0, 70, -33), (0, 49, -34), 2.4, 2.4, 'gilt')
    # The ruff: three tiers of stiff ivory feathers, like an actor's collar.
    for tier, (count, length, tilt, y) in enumerate(((16, 25, .12, 78), (14, 20, .42, 80), (12, 14, .85, 82))):
        for k in range(count):
            u = (k + tier * .5) / count * math.tau; o = (math.sin(u), 0, -math.cos(u)); d = (o[0], tilt - .2 * o[2] * -1, o[2]); quill('neck1', (o[0] * 9, y - 5 + o[2] * 3, -27 + o[2] * 9), d, (-o[0] * tilt * .4, 1, -o[2] * tilt * .4), length, 9 - tilt * 2, 'ruff', .7)
    # Neck: slim, sooty at the front, crimson behind.
    for i in range(3):
        p, q = NAPE[i], NAPE[i + 1]; w = (19, 15, 13)[i]; flank(f'neck{i + 1}', p, q, w, w + 1, 'velvet', 2.5)
        for m in (1, -1):
            for k in range(3): t = (k + .5) / 3; c = lerp(p, q, t); quill(f'neck{i + 1}', (m * w * .42, c[1] + 2, c[2] + 1), (m * .22, -1, .55), (m, .2, .1), 13, 7, 'soot' if (i + k) % 2 else 'scale')
        for k in range(2): c = lerp(p, q, (k + .7) / 2); quill(f'neck{i + 1}', (0, c[1] + 2, c[2] + w * .48), (0, -1, .7), (0, .5, 1), 14, 9, 'scale')
    # Head: a hooked bill behind an ivory half mask, brows swept back into plumes.
    flank('head', (0, 112, -28), (0, 112, -46), 18, 18, 'velvet', 1); box('head', [-7, 107, -52], [14, 12, 10], 'sootdown')
    bar('head', (0, 113, -48), (0, 111, -62), 9, 10, 'beak', 1, taper=1, r1=.45); bar('head', (0, 112.5, -60), (0, 107, -69), 6, 7, 'beak', .6, taper=1, r0=.45, r1=.8); bar('head', (0, 108, -67.5), (0, 101, -70), 3.6, 4, 'beak', .4, taper=1, r0=.8)
    bar('lowerjaw', (0, 106.5, -46), (0, 105, -61), 6.5, 3.4, 'beak', .6, taper=1); box('lowerjaw', [-2.4, 107.4, -59], [4.8, 1, 12], 'throat')
    for m in (1, -1):
        box('head', [m * 8.6 - 1.6, 107.5, -51], [3.2, 11, 15], 'mask', [0, m * 9, 0]); box('head', [m * 6 - 3, 114.6, -54.4], [6, 5, 5], 'mask', [-16, m * 12, 0]); box('head', [m * 9.7 - 1.2, 111, -48], [2.6, 5, 6.4], 'socket', [0, m * 9, 0]); box('head', [m * 10.3 - 1.1, 112, -47], [2.4, 3.2, 4], 'eye', [0, m * 9, 0])
        bar('head', (m * 6, 118.5, -53), (m * 12.4, 119, -36), 3, 3.2, 'gilt', .4, taper=1)                                          # brow
        for k, (y, l, r) in enumerate(((119, 27, .35), (116.5, 22, .12), (113, 17, -.12))): plume('head', (m * 10.6, y, -38), (m * .3, r, 1), (m, .5, 0), l, 5.5, 'ruff' if k == 1 else 'crest', (0, .25, 0), 2)
    for k in range(7):                                        # the crest: seven tongues of fire
        t = (k - 3) / 3; plume('crest', (t * 5, 120 - abs(t) * 1.4, -41 + abs(t) * 5), (t * .42, 1, .42 + abs(t) * .5), (0, .5, -1), 34 - abs(t) * 11, 6.5, 'crest', (t * .2, -.55, 1.1), 3)
    for k in range(5): t = (k - 2) / 2; quill('crest', (t * 5, 119, -45), (t * .5, 1, .25), (0, .2, -1), 14, 6, 'ruff')
    # Legs of a wader in feathered breeches.
    limb('{s}leg', (10, 53, 0), (12, 34, 11), 14, 17, 'sootdown'); limb('{s}legfore', (12, 34, 12), (13, 7, 1), 6, 6.6, 'shank', 1)
    for k in range(7):
        u = k / 7 * math.tau; mirrored(quill, '{s}leg', (11 + math.sin(u) * 6.5, 44, 6 - math.cos(u) * 7), (math.sin(u) * .24, -1, .35 - math.cos(u) * .16), (math.sin(u), .1, -math.cos(u)), 17, 8, 'soot' if k % 2 else 'scale')
    for s, m in (('left', 1), ('right', -1)):
        b = f'{s}foot'; box(b, [m * 13 - 4, 1.5, -4], [8, 6, 9], 'shank')
        for k, (dx, dz, l) in enumerate(((-.55, -1, 15), (0, -1, 18), (.55, -1, 15), (0, 1, 11))):
            d = norm((dx * m, 0, dz)); a, c, e = (m * 13, 3.6, 0), add((m * 13, 2.6, 0), d, l), add((m * 13, .4, 0), d, l + 6.5); bar(b, a, c, 4.4, 4.6, 'shank', .5); bar(b, add((m * 13, 4.4, 0), d, l - 1), e, 2.8, 3.4, 'claw', .3, taper=1)
        bar(f'{s}legfore', (m * 12.6, 15, 6), (m * 12.6, 17, 15), 3, 3, 'claw', 0, taper=1)     # spur

    # Wings. Bones first, then the long feathers, then two rows of coverts and a sleeve of small ones on top.
    for s, m in (('left', 1), ('right', -1)):
        P = [(x * m, y, z) for x, y, z in (ARM, ELBOW, WRIST, HAND)]
        for part, a, c, w in ((f'{s}wing', P[0], P[1], 11), (f'{s}wingfore', P[1], P[2], 8.5), (f'{s}wingtip', P[2], P[3], 6)): bar(part, a, c, w, w * .8, 'velvet', 1.5); bar(part, a, c, w * .7, w * 1.05, 'velvet', 1)
        bar(f'{s}wing', add(P[0], (0, 4.4, -2), 1), add(P[1], (0, 3.6, -1), 1), 5, 2.4, 'gilt', 0); bar(f'{s}wingfore', add(P[1], (0, 3.6, -1), 1), add(P[2], (0, 3, -.5), 1), 4, 2, 'gilt', 0)
        for part, a, c, n, l0, l1, t0, t1 in ((f'{s}wing', P[0], P[1], 6, 44, 50, .02, .1), (f'{s}wingfore', P[1], P[2], 7, 52, 62, .1, .42)):
            for k in range(n):
                t = (k + .5) / n; p = lerp(a, c, t); l = l0 + (l1 - l0) * t; d = (m * (t0 + (t1 - t0) * t), 0, 1); dy = .28 * (k % 2)
                plume(part, add(p, (0, -1.4 - dy, 0), 1), add(d, (0, -.03, 0), 1), out, l, 10.5, 'flight', (0, -.12, 0), 2)
                quill(part, add(p, (0, .4 + dy, 0), 1), add(d, (0, -.02, 0), 1), out, l * .6, 9.5, 'covert'); quill(part, add(p, (0, 1.9 + dy, 0), 1), add(d, (0, -.03, 0), 1), out, l * .36, 8.6, 'scale')
                quill(part, add(p, (0, 3.6 + dy, -3), 1), add(d, (0, -.07, 0), 1), out, 13, 8, 'scale')
        for k in range(10):                                   # the hand: ten fingers of fire, spread like a fan
            t = k / 9; p = lerp(P[2], P[3], min(1, t * 1.05)); u = math.radians(26 + 66 * t); d = (m * math.sin(u), 0, math.cos(u)); l = 62 + 22 * math.sin(t * 2.6) - 12 * t; dy = .3 * (k % 2)
            plume(f'{s}wingtip', add(p, (0, -1.2 - dy - k * .05, 0), 1), d, out, l, 10.5 - 2 * t, 'flight', (0, -.1, 0), 2)
            quill(f'{s}wingtip', add(p, (0, .6 + dy, 0), 1), add(d, (0, -.02, 0), 1), out, l * .52, 9 - 2 * t, 'covert'); quill(f'{s}wingtip', add(p, (0, 2 + dy, 0), 1), add(d, (0, -.04, 0), 1), out, l * .28, 8 - 2 * t, 'scale')
        quill(f'{s}wingtip', add(P[2], (0, 2, -3), 1), (m * .8, .1, -.75), out, 20, 6, 'crest')                                          # thumb
    # The train: a curtain of nine long feathers hemmed in fire, under two shorter tiers.
    tails = ['tail1', 'tail2', 'tail3']
    for k in range(9):
        t = (k - 4) / 4; plume(tails, (t * 7, 57 - abs(t) * 2, 20), (t * .5, -.05, 1), (t * .3, 1, 0), 108 - abs(t) * 26, 13, 'train', (t * .1, -.42, 0), 3)
    for k in range(8): t = (k - 3.5) / 3.5; plume(['tail1', 'tail2'], (t * 8, 60.5 - abs(t) * 2.4, 18), (t * .56, 0, 1), (t * .35, 1, 0), 62 - abs(t) * 14, 11.5, 'covert', (0, -.2, 0), 2)
    for k in range(7): t = (k - 3) / 3; quill('tail1', (t * 8, 63 - abs(t) * 3, 15), (t * .6, .02, 1), (t * .4, 1, 0), 34 - abs(t) * 6, 11, 'scale')
    for m in (1, -1):                                         # two ribbons, each carrying a lantern of its own fire
        x, y, z = plume(tails, (m * 5, 61, 20), (m * .3, .16, 1), (0, 1, 0), 126, 6, 'crest', (m * .22, -.3, 0), 3); box('tail3', [x - 4, y - 5, z - 5], [8, 8, 8], 'ember', [20, 30, 10]); box('tail3', [x - 2.6, y - 3, z - 3.6], [5.2, 13, 5.2], 'ember', [0, 45, 0])
    # What is left between lives: an egg of cooling coals in a bed of ash.
    for a in range(10): u = a / 10 * math.tau; r = 21 + a % 3 * 3; box('hoardegg', [math.sin(u) * r - 8, -1.5, math.cos(u) * r - 7], [16, 5 + a % 3 * 2, 14], 'ash', [math.cos(u) * -13, a * 23, math.sin(u) * 13])
    for a in range(12): u = a / 12 * math.tau; quill('hoardegg', (math.sin(u) * 17, 4, math.cos(u) * 17), (math.sin(u), .55 + a % 3 * .3, math.cos(u)), (-math.sin(u), 1, -math.cos(u)), 22 + a % 3 * 5, 9, ('soot', 'scale', 'covert')[a % 3])
    for y, w, h in ((1, 25, 38), (4, 31, 31), (9, 34, 19)): box('hoardegg', [-w / 2, y, -w / 2], [w, h, w], 'shell')
    for y, w, h in ((3, 28, 34), (8, 32, 22)): box('hoardegg', [-w / 2, y, -w / 2], [w, h, w], 'shell', [0, 45, 0])
    for k in range(6): u = k / 6 * math.tau; quill('hoardegg', (math.sin(u) * 6, 37, math.cos(u) * 6), (math.sin(u) * .4, 1, math.cos(u) * .4), (math.sin(u), .3, math.cos(u)), 15, 7, 'crest')
    return 'encore', encore_moves()

# Turns of the left arm, forearm and hand when it wears its wings like a cloak.
CLOAK = ((4, -30, -30), (0, -30, 96), (0, -34, 18))
def encore_moves():
    R, P, Z = 'rotation', 'position', 'scale'; A = {}; NONE = .001
    parts = ('{s}wing', '{s}wingfore', '{s}wingtip')
    def cloak(k=lambda t: 1, up=0, fore=0, tip=0, lift=lambda t: 0):
        """k: 1 wrapped, 0 spread. up, fore and tip lift each part of the spread wing."""
        o = (up, fore, tip)
        return {(n, R): (lambda i: lambda t: [CLOAK[i][0] * k(t), CLOAK[i][1] * k(t), CLOAK[i][2] * k(t) - o[i] * (1 - k(t)) - lift(t) * (1 if i == 0 else .5)])(i) for i, n in enumerate(parts)}
    def train(w, a, up=0): return {(f'tail{i}', R): (lambda i: lambda t: [up + 2 * S(w * t - i * .8), a * i * .6 * S(w * t - i * .8), 0])(i) for i in (1, 2, 3)}
    def flames(w): return {('crest', R): lambda t: [4 * S(w * t), 3 * S(w * t * 2), 0], ('hoardheart', Z): lambda t: [1 + .07 * S(w * t * 2)] * 3}
    hold = lambda t, a, b, c, d: ease(t, a, b) * (1 - ease(t, c, d))
    w = math.tau / 4
    A['idle'] = clip(4, True, {**cloak(lift=lambda t: 2 * S(w * t)), **train(w, 5), **flames(w), ('chest', Z): lambda t: [1 + .012 * S(w * t), 1 + .018 * S(w * t), 1], ('neck1', R): lambda t: [2 * S(w * t), 0, 0], ('neck3', R): lambda t: [0, 8 * S(w * t), 0], ('head', R): lambda t: [3 * S(w * t - 1), 8 * S(w * t - .5), 5 * S(w * t)]})
    def strut(length, stride, k, lean):
        w = math.tau / length; c = {**cloak(lambda t: k, 24, 6, 6, lambda t: 3 * S(2 * w * t)), **train(w, 7), **flames(w), ('body', P): lambda t: [0, 1.6 * S(2 * w * t), 0], ('body', R): lambda t: [lean, 0, 2.5 * S(w * t)], ('neck1', R): lambda t: [-lean * .6 + 5 * S(2 * w * t), 0, 0], ('neck3', R): lambda t: [-5 * S(2 * w * t), 0, 0], ('head', R): lambda t: [-lean * .4 + 4 * S(2 * w * t + 1), 0, 0]}
        for s, o in (('left', 0), ('right', math.pi)):
            c[s + 'leg', R] = (lambda o: lambda t: [stride * S(w * t + o), 0, 0])(o); c[s + 'legfore', R] = (lambda o: lambda t: [-stride * 1.5 * max(0, -math.cos(w * t + o)), 0, 0])(o); c[s + 'foot', R] = (lambda o: lambda t: [-stride * .7 * S(w * t + o) + stride * 1.3 * max(0, -math.cos(w * t + o)), 0, 0])(o)
        return clip(length, True, c)
    A['walk'] = strut(1.5, 24, .92, 2); A['dash'] = strut(.7, 40, .45, 12)
    TUCK = {('{s}leg', R): lambda t: [62, 0, 0], ('{s}legfore', R): lambda t: [22, 0, 0], ('{s}foot', R): lambda t: [38, 0, 0]}
    def beat(length, amp, body, base=8):
        w = math.tau / length
        return {**{(n, R): (lambda i: lambda t: [0, 0, -base * (1 if i == 0 else .4) + amp * (1, .62, .5)[i] * S(w * t - i * .8)])(i) for i, n in enumerate(parts)}, **TUCK, **train(w, 3, 6), **flames(w), ('body', P): lambda t: [0, -amp * .2 * S(w * t), 0], ('body', R): lambda t: [body, 0, 0], ('neck1', R): lambda t: [18 - body * .4, 0, 0], ('neck2', R): lambda t: [12 - body * .2, 0, 0], ('head', R): lambda t: [-22 - body * .4, 0, 0]}
    A['fly'] = clip(1.4, True, beat(1.4, 32, 0)); A['hover'] = clip(1.2, True, beat(1.2, 38, -30))
    def act(length, extra, base=None): return clip(length, False, {**(base or {**cloak(), **train(math.tau / 2, 4), **flames(math.tau / 2)}), **extra})
    A['peck'] = act(1, {('neck1', R): lambda t: [-20 * pulse(t, 0, .3, .5) + 44 * pulse(t, .3, .5, 1), 0, 0], ('neck2', R): lambda t: [-14 * pulse(t, 0, .3, .5) + 34 * pulse(t, .3, .5, 1), 0, 0], ('head', R): lambda t: [10 * pulse(t, 0, .3, .5) - 34 * pulse(t, .3, .5, .95), 0, 0], ('lowerjaw', R): lambda t: [26 * pulse(t, .1, .36, .52), 0, 0], ('body', R): lambda t: [-6 * pulse(t, 0, .3, .5) + 14 * pulse(t, .3, .5, 1), 0, 0], ('body', P): lambda t: [0, 0, -9 * pulse(t, .3, .5, 1)]})    # .5
    q = lambda t: hold(t, 0, .5, 1.2, 1.7)
    A['fan'] = act(1.7, {**{(n, R): (lambda i: lambda t: [CLOAK[i][0] * (1 - q(t)), CLOAK[i][1] * (1 - q(t)) + (34, 26, 18)[i] * pulse(t, .55, .85, 1.5), CLOAK[i][2] * (1 - q(t)) - (46, 14, 10)[i] * pulse(t, .1, .5, .9) + (6, 14, 14)[i] * pulse(t, .6, .9, 1.5)])(i) for i, n in enumerate(parts)}, ('body', R): lambda t: [-20 * pulse(t, 0, .5, .85) + 8 * pulse(t, .6, .9, 1.5), 0, 0], ('neck1', R): lambda t: [-10 * pulse(t, 0, .5, .8), 0, 0]})    # .8
    A['quills'] = act(1.9, {**cloak(lambda t: 1 - q(t), 34, 10, 12), **{(f'tail{i}', R): (lambda i: lambda t: [(34 if i == 1 else 14) * hold(t, .1, .7, 1.3, 1.9), 0, 0])(i) for i in (1, 2, 3)}, ('body', R): lambda t: [12 * q(t), 0, 0], ('neck1', R): lambda t: [-14 * q(t), 0, 0]})    # .8
    A['bow'] = act(2.4, {**cloak(lambda t: 1 - hold(t, .1, .7, 1.7, 2.3), 10, -6, -6), ('body', R): lambda t: [28 * hold(t, .3, .9, 1.6, 2.3), 0, 0], ('neck1', R): lambda t: [30 * hold(t, .3, .9, 1.6, 2.3), 0, 0], ('neck2', R): lambda t: [22 * hold(t, .3, .9, 1.6, 2.3), 0, 0], ('{s}leg', R): lambda t: [-28 * hold(t, .3, .9, 1.6, 2.3), 0, 0]})
    A['arrive'] = act(2.6, {**cloak(lambda t: ease(t, 1.7, 2.5), 40, 14, 14), ('root', P): lambda t: [0, 120 * (1 - ease(t, 0, .9)), 0], ('body', R): lambda t: [-22 * hold(t, 0, .3, .9, 1.3), 0, 0], ('neck1', R): lambda t: [-16 * hold(t, .9, 1.3, 1.8, 2.4), 0, 0], ('lowerjaw', R): lambda t: [30 * hold(t, 1, 1.2, 1.8, 2.1), 0, 0]})
    # The finale: up on its toes with everything open, shaking.
    e = lambda t: ease(t, 0, .8)
    A['finale'] = act(5, {**cloak(lambda t: 1 - e(t), 52, 12, 16, lambda t: e(t) * 2 * S(t * 24)), **{(f'tail{i}', R): (lambda i: lambda t: [(26 if i == 1 else 12) * e(t), 0, 0])(i) for i in (1, 2, 3)}, ('body', P): lambda t: [.4 * S(t * 31) * e(t), 6 * e(t), 0], ('body', R): lambda t: [-18 * e(t), 0, 0], ('{s}leg', R): lambda t: [18 * e(t), 0, 0], ('neck1', R): lambda t: [-12 * e(t), 0, 0], ('head', R): lambda t: [-14 * e(t), 0, 0], ('lowerjaw', R): lambda t: [30 * e(t), 0, 0], ('hoardheart', Z): lambda t: [1 + .1 * t + .1 * abs(S(t * 7))] * 3, ('crest', Z): lambda t: [1, 1 + .14 * t, 1]})
    # Falling: a hand to the brow, a stagger, and down. The game then swaps the body for the egg.
    d = lambda t: ease(t, .5, 1.3)
    fall = {('body', P): lambda t: [0, -38 * d(t), 0], ('body', R): lambda t: [-16 * pulse(t, 0, .4, .9) + 12 * d(t), 0, 8 * d(t)], ('{s}leg', R): lambda t: [64 * d(t), 0, 0], ('{s}legfore', R): lambda t: [-96 * d(t), 0, 0], ('{s}foot', R): lambda t: [40 * d(t), 0, 0], ('neck1', R): lambda t: [-34 * pulse(t, 0, .45, 1) + 40 * d(t), 0, 0], ('neck2', R): lambda t: [30 * d(t), 14 * d(t), 0], ('head', R): lambda t: [-20 * pulse(t, 0, .4, .9) + 14 * d(t), 0, 16 * d(t)], ('lowerjaw', R): lambda t: [26 * pulse(t, 0, .4, 1.2) + 8 * d(t), 0, 0],
            **cloak(lambda t: 1 - .8 * pulse(t, 0, .4, 1.2) - .35 * d(t), 40, 0, 0), **{(f'tail{i}', R): lambda t: [9 * d(t), 0, 0] for i in (1, 2, 3)}}
    A['fall'] = act(1.6, {**fall, ('body', Z): lambda t: [1 - .999 * ease(t, 1.3, 1.6)] * 3})
    A['rebirth'] = act(1.6, {**cloak(lambda t: ease(t, .9, 1.5), 58, 16, 18), ('body', Z): lambda t: [max(NONE, ease(t, 0, .35))] * 3, ('body', P): lambda t: [0, -30 * (1 - ease(t, 0, .5)) + 8 * pulse(t, .2, .5, 1), 0], ('neck1', R): lambda t: [-22 * hold(t, .1, .5, 1, 1.5), 0, 0], ('lowerjaw', R): lambda t: [34 * hold(t, .1, .4, 1, 1.4), 0, 0]})
    A['snuffed'] = act(1.6, {**fall, ('body', Z): lambda t: [max(NONE, ease(t, 0, .3))] * 3, ('hoardheart', Z): lambda t: [1 - .5 * d(t + 1)] * 3, ('crest', Z): lambda t: [1, 1 - .75 * ease(t, 0, .8), 1], **{k: (lambda f: lambda t: f(t + 1.3))(f) for k, f in fall.items()}})
    A['death'] = act(6, {**cloak(lambda t: 1 - hold(t, .2, 1, 2.4, 3.4) , 8, -8, -8), ('body', R): lambda t: [30 * hold(t, .5, 1.4, 2.2, 3), 0, 9 * ease(t, 2.6, 3.8)], ('neck1', R): lambda t: [32 * ease(t, .5, 1.4), 0, 0], ('neck2', R): lambda t: [24 * ease(t, .5, 1.4), 0, 0], ('head', R): lambda t: [10 * ease(t, 2, 3), 0, 12 * ease(t, 2, 3)], ('body', P): lambda t: [0, -38 * ease(t, 2.4, 3.6), 0], ('{s}leg', R): lambda t: [-30 * hold(t, .5, 1.4, 2.2, 2.6) + 64 * ease(t, 2.4, 3.6), 0, 0], ('{s}legfore', R): lambda t: [-96 * ease(t, 2.4, 3.6), 0, 0], ('{s}foot', R): lambda t: [40 * ease(t, 2.4, 3.6), 0, 0], ('crest', Z): lambda t: [1, max(.05, 1 - ease(t, 3, 5)), 1], ('hoardheart', Z): lambda t: [max(.05, 1 + .5 * pulse(t, 2, 3.4, 4.2) - .95 * ease(t, 3.6, 5.2))] * 3, ('body', Z): lambda t: [1 - .35 * ease(t, 4.4, 6)] * 3})
    # Two poses for the second layer: with a body, or as an egg.
    A['whole'] = clip(1, True, {('hoardegg', Z): lambda t: [NONE] * 3}); A['egg'] = clip(1, True, {('body', Z): lambda t: [NONE] * 3, ('hoardegg', Z): lambda t: [1 + .035 * abs(S(math.pi * t)), 1 + .05 * abs(S(math.pi * t)), 1 + .035 * abs(S(math.pi * t))]})
    return A

# ---------------------------------------------------------------- Moltilda, the Slow Burn
def scute(b, p, d, n, length, width, thick=3.4, **info):
    """A plate of basalt with its corners knocked off, lapped over a glowing seam. It grows from p along d, its face toward n."""
    r = aim(d, n)
    box(b, [p[0] - width / 2 + .7, p[1] - thick, p[2] - length - .9], [width - 1.4, thick - 1, length], 'seam', r, p)
    box(b, [p[0] - width / 2, p[1] - thick / 2 - .3, p[2] - length * .76], [width, thick, length * .76], 'basalt', r, p, tip=.76, **info)
    box(b, [p[0] - width * .33, p[1] - thick / 2, p[2] - length], [width * .66, thick, length], 'basalt', r, p, **info)
def pane(b, p, d, n, length, width, a0=0., a1=1., mat='glass'):
    """A sheet of volcanic glass, or a frond of a gill: as quill(), in another stuff."""
    box(b, [p[0] - width / 2, p[1] - .4, p[2] - length], [width, .8, length], mat, aim(d, n), p, faces=('up', 'down'), a0=a0, a1=a1)
def gem(b, p, d, length, w):
    d = norm(d); q = add(p, d, length); m = add(p, d, length * .72); bar(b, p, m, w, w, 'peridot'); bar(b, p, q, w * .6, w * .6, 'peridot'); bar(b, p, add(p, d, length * .5), w * 1.3, w * .7, 'peridot')

ROCKS = ('basalt', 'seam', 'hide', 'cream', 'glass', 'frond', 'molten', 'peridot', 'nail', 'gaze', 'pad')
def rock(w, h, mat, face, info, seed):
    img, heat = Image.new('RGBA', (w, h)), Image.new('L', (w, h)); lift = {'up': .9, 'down': -1.3}.get(face, 0); side = lift == 0
    # Columns: basalt cools into uneven cells. Each pixel belongs to the nearest seed point.
    seeds = [((a + .2 + .6 * cell(a, b, seed)) * 6, (b + .2 + .6 * cell(b, a, seed + 3)) * 6, cell(a, b, seed + 9)) for a in range(-1, w // 6 + 2) for b in range(-1, h // 6 + 2)] if mat in ('basalt', 'hide', 'cream') else []
    for j in range(h):
        for i in range(w):
            down = j / max(1, h - 1) if side else .35; chip = patch(i, j, seed); roll = smooth(i * .5, j * .5, seed); hot = 0; edge = min(i, w - 1 - i, j, h - 1 - j)
            run = {'north': 1, 'south': 0, 'east': 1 - i / max(1, w - 1), 'west': i / max(1, w - 1)}.get(face, 1 - j / max(1, h - 1))
            if seeds: near = sorted(((i - a) ** 2 + (j - b) ** 2, k) for a, b, k in seeds)[:2]; gap = math.sqrt(near[1][0]) - math.sqrt(near[0][0]); lot = near[0][1]
            if mat == 'basalt':
                v = 2.9 - 1.4 * down + lift + .9 * (lot - .5) + .3 * chip + (1.2 if j == 0 or face == 'up' and edge == 0 else -.9 if j == h - 1 and side else 0); c = tone(BASALT, v)
                if gap < .8: c = tone(BASALT, v - 1.5)
                elif roll > .62 and lot > .55: c = tone(GLASS, v + .4)                       # a bloom of violet glass
                rim = run - .72 + .1 * chip                                                 # the free end of a plate is still hot
                if face in ('up', 'down') and gap < .8 and rim > 0: c = tone(MAGMA, 3 + 9 * rim); hot = 150 if rim < .14 else 100
                if face == 'north' and j > h * .55: c = tone(MAGMA, 4 + chip); hot = 120
            elif mat == 'seam': c = tone(MAGMA, 4.8 + 1.4 * roll + .5 * chip); hot = 130
            elif mat == 'hide':                                                             # living rock under the plates, warmer the lower it is
                v = 2.2 + 1.5 * down + .6 * lift + .6 * roll + .5 * (lot - .5); c = tone(MAGMA, v * .8)
                if gap < .8: c = tone(MAGMA, 3.9 + 1.5 * roll + down); hot = 70 if roll > .25 else 30
                elif lot > .5 and down < .8: c = tone(BASALT, 2 - down + lift * .6 + .4 * chip)
            elif mat == 'cream':
                v = 4.4 - 1.5 * down + .5 * lift + .4 * roll + .7 * (lot - .5) - (1.3 if gap < .7 else 0); c = tone(CREAM, v)
                if side and j % 7 == 5: c = tone(CREAM, v - 1.5)
            elif mat in ('glass', 'frond'):
                a0, a1 = info['a0'], info['a1']; s = 1 - (j + .5) / h if face == 'up' else (j + .5) / h; a = a0 + (a1 - a0) * s; x = i + .5 - w / 2; e = abs(x) / (w / 2); y = a * h / max(.01, a1 - a0)
                if mat == 'glass':
                    reach = 1 if a < .6 else math.sqrt(max(0, 1 - ((a - .6) / .4) ** 2))
                    if e > reach + .02: continue
                    rib = abs((x + y * .25) % 5 - 2.5) < .6; v = 1.4 + 2.2 * a + (.9 if rib else 0) + .5 * roll; c = tone(GLASS, v); glint = (x * 1.2 + y) % 17
                    if glint < 1.6 and a > .2: c = tone(GLASS, v + 2)
                    f = max(a - .5 + .1 * chip, (e - reach * .7) * .9 * a)                      # the rim runs molten
                    if a < .14: c = tone(MAGMA, 5 - 12 * a); hot = 130
                    elif f > .14: c = tone(MAGMA, 1.6 + 10 * (f - .1)); hot = 60 if f < .26 else 110 if f < .36 else 160
                else:                                                                       # feathery gill: a stalk with side branches
                    branch = (y - abs(x) * .9) % 4 < 2; reach = min(1, a * 6 + .3) * (1 if a < .5 else 1 - (a - .5) * 1.3)
                    if not (abs(x) < 1.2 or branch) or e > reach: continue
                    c = tone(MAGMA, 3 + 4.6 * a + (1 if abs(x) < 1.2 else 0) + 1.6 * e + .4 * chip); hot = 90 + round(100 * a)
            elif mat == 'molten':
                d = math.sin(i * .7 + math.sin(j * .5 + seed) * 2) + math.sin(j * .8 + math.sin(i * .4) * 2 + seed); c = tone(MAGMA, 6 + 1.3 * d); hot = 200
                if d < -1.35: c = tone(BASALT, 1.5); hot = 0                                 # skin on the pool
            elif mat == 'peridot': v = 3.4 - 1.3 * down + lift + 1.6 * run + (1.2 if i < w * .35 else -.7 if i > w * .7 else 0) + .3 * chip; c = tone(PERIDOT, v); hot = 90 if run > .55 else 0
            elif mat == 'nail': c = tone(GLASS, 1.2 + 4 * run * run + lift * .6 + (.8 if i == w // 3 else 0)) if run > .22 else tone(BASALT, 3 + lift)
            elif mat == 'pad': c = tone(MAGMA, 5 + chip); hot = 100
            elif mat == 'gaze': c = tone(GLASS, 0) if abs(i - w / 2 + .5) < 1 and 0 < j < h - 1 else tone(MAGMA, 7.4 - 2.6 * down + (.8 if i == w // 4 and j < 2 else 0)); hot = 255
            img.putpixel((i, j), c)
            if hot: heat.putpixel((i, j), hot)
    return img, heat

SPINE = [(0, 31, 42), (0, 29, 68), (0, 27, 96), (0, 25, 124), (0, 24, 154)]
def moltilda():
    bone('root', None, (0, 0, 0)); bone('body', 'root', (0, 26, 4)); bone('chest', 'body', (0, 28, -12)); bone('hips', 'body', (0, 27, 20))
    bone('neck', 'chest', (0, 29, -36)); bone('head', 'neck', (0, 29, -48)); bone('lowerjaw', 'head', (0, 23, -52)); bone('throat', 'neck', (0, 18, -44))
    for i in range(4): bone(f'tail{i + 1}', f'tail{i}' if i else 'hips', SPINE[i])
    for i, (y, z) in enumerate(((39, -47), (34, -45), (28, -44))): pairs(f'{{s}}gill{i + 1}', 'neck', (19, y, z))
    pairs('{s}arm', 'chest', (20, 26, -26)); pairs('{s}armfore', '{s}arm', (38, 19, -29)); pairs('{s}hand', '{s}armfore', (44, 5, -32))
    pairs('{s}leg', 'hips', (18, 25, 28)); pairs('{s}legfore', '{s}leg', (36, 20, 25)); pairs('{s}foot', '{s}legfore', (42, 5, 29))
    bone('hoardkiln', 'chest', (0, 44, -12))

    # A low, broad body: living rock, a pale belly, and plates lapped from tail to nape.
    flank('chest', (0, 28, 4), (0, 29, -38), 50, 32, 'hide'); flank('body', (0, 27, 22), (0, 28, -4), 47, 31, 'hide'); flank('hips', (0, 27, 44), (0, 27, 16), 38, 28, 'hide')
    for part, z0, z1, w in (('chest', 2, -38, 38), ('body', 22, -2, 37), ('hips', 42, 18, 30)): bar(part, (0, 15, z0), (0, 15.6, z1), w, 9, 'cream', 2); bar(part, (0, 12.6, z0), (0, 13.2, z1), w * .7, 7, 'cream', 1)
    rows = [('hips', 44, 14, 17, 15), ('hips', 34, 16, 20, 16), ('body', 23, 17, 23.5, 17), ('body', 12, 17.5, 25, 18), ('body', 1, 18, 26, 18), ('chest', -10, 18, 26.5, 18), ('chest', -21, 17.5, 26, 17), ('chest', -31, 16.5, 24, 16)]
    for row, (part, z, ry, rx, l) in enumerate(rows):
        for k in range(7):
            t = (k - 3 + (row % 2) * .5) * 25
            if abs(t) > 84 or abs(t) < 9 and part == 'chest' and z > -24: continue
            u = math.radians(t); n = norm((math.sin(u) / rx * ry, math.cos(u), -.12)); p = (math.sin(u) * rx, 27 + math.cos(u) * ry, z - 6)
            scute(part, p, (n[0] * .16, -.05 + n[1] * .18, 1), n, l, 13.5 - abs(t) * .03, 3.6)
    # The kiln: a crater on her shoulders with a pool in it, and peridots grown round the lip.
    for k in range(11):
        u = (k + .5) / 11 * math.tau; o = (math.sin(u), 0, math.cos(u)); scute('hoardkiln', (o[0] * 16, 43, -12 + o[2] * 17), (-o[0] * .62, 1, -o[2] * .62), (o[0], .6, o[2]), 13 + k % 3 * 1.6, 10.5, 4.4)
    box('hoardkiln', [-9.5, 44, -22], [19, 7.4, 20], 'molten'); box('hoardkiln', [-7, 44, -24.6], [14, 7, 25.2], 'molten'); box('hoardkiln', [-12, 42, -19], [24, 7, 14], 'molten')
    for u, l, w in ((.5, 15, 5), (1.15, 10, 4), (2.2, 13, 4.6), (2.75, 8, 3.6), (3.7, 11, 4), (4.4, 16, 5.4), (5.1, 9, 3.6), (5.9, 12, 4.4)):
        o = (math.sin(u), 0, math.cos(u)); gem('hoardkiln', (o[0] * 14.5, 48, -12 + o[2] * 15), (o[0] * .75, 1, o[2] * .75), l, w); gem('hoardkiln', (o[0] * 16 + 2, 46, -12 + o[2] * 16), (o[0] * 1.3 + .3, .8, o[2] * 1.2 - .2), l * .55, w * .7)
    # The sail: sheets of volcanic glass between spines, all that shows when she swims.
    for k in range(9):
        z = 6 + k * 5; part = 'body' if k < 4 else 'hips'; l = 25 - abs(k - 2.4) * 2.1; base = 44 - max(0, k - 3) * .7
        pane(part, (.35 * (k % 2) - .2, base - 1, z), (0, 1, .62), (1, 0, 0), l, 13); bar(part, (0, base - 1, z - 4), add((0, base - 1, z - 4), norm((0, 1, .62)), l * .8), 2.8, 3, 'basalt', 1)
    for k in range(3): z = -29 - k * 6; pane('chest' if k < 2 else 'neck', (0, 43 - k * 2, z), (0, 1, .7), (1, 0, 0), 15 - k * 2, 9)

    # Tail: flattened like a newt's, with a fin above and below.
    for i in range(4):
        p, q = SPINE[i], SPINE[i + 1]; w, h = ((30, 25), (23, 22), (16, 18), (10, 13))[i]; b = f'tail{i + 1}'; flank(b, p, q, w, h, 'hide', 2); bar(b, (0, p[1] - h * .42, p[2]), (0, q[1] - h * .36, q[2]), w * .6, h * .3, 'cream', 1)
        for r in range(3):
            c = lerp(p, q, (r + .1) / 3)
            for t in (-62, -21, 21, 62) if r % 2 else (-44, 0, 44): u = math.radians(t); f = 1 - (i * 3 + r) * .012; n = (math.sin(u), math.cos(u), 0); scute(b, (n[0] * w * .5, c[1] + n[1] * h * .5, c[2]), (n[0] * .1, .06 * n[1], 1), n, 13 - i, w * .42, 3)
        for r in range(4):
            c = lerp(p, q, (r + .3) / 4); l = (17, 21, 25, 25)[i] - (r * 2 if i == 3 else 0); x = .3 * (r % 2)
            pane(b, (x, c[1] + h * .42, c[2]), (0, 1, .95), (1, 0, 0), l, 11.5); pane(b, (x - .3, c[1] - h * .4, c[2]), (0, -.5, 1), (1, 0, 0), l * (.3 + .22 * i), 9)
    for k in range(5): t = (k - 2) / 2; pane('tail4', (.2 * k, 24 + t * 3, 150), (0, t * .8, 1), (1, 0, 0), 32 - abs(t) * 7, 11)

    # Head: a broad shovel with a very wide smile.
    flank('neck', (0, 29, -30), (0, 29, -50), 42, 29, 'hide', 2); flank('head', (0, 30, -46), (0, 29, -76), 48, 20, 'hide', 1); bar('head', (0, 28.5, -74), (0, 27.4, -90), 41, 14, 'hide', 1); bar('head', (0, 28, -88), (0, 27, -96), 31, 11, 'hide', .6)
    bar('head', (0, 22.6, -50), (0, 22, -93), 37, 3.4, 'molten')                                                             # the roof of her mouth
    bar('lowerjaw', (0, 18.4, -48), (0, 17.6, -89), 44, 7, 'cream', 1); bar('lowerjaw', (0, 18, -86), (0, 18, -94.5), 33, 6.4, 'cream', .5); bar('lowerjaw', (0, 14.4, -50), (0, 14.6, -84), 33, 5, 'cream', 0); bar('lowerjaw', (0, 21.7, -52), (0, 21.2, -89), 36, 1.6, 'molten')
    flank('throat', (0, 17, -34), (0, 17, -56), 34, 13, 'cream', 1)
    for z, y, w, l, side in ((-50, 41, 15, 17, (-1, 0, 1)), (-60, 40.4, 14, 16, (-1.5, -.5, .5, 1.5)), (-71, 38.4, 13.5, 16, (-1, 0, 1)), (-80, 36, 12, 13, (-1.4, -.5, .5, 1.4)), (-88, 34, 11, 11, (-.9, 0, .9))):
        for k in side: scute('head', (k * w * .93, y - abs(k) ** 2 * 2.6, z), (k * .1, .1, 1), (k * .3, 1, -.14), l, w, 3.2)
    bar('head', (0, 28.4, -94), (0, 27.6, -99), 21, 8, 'hide', .4)
    for row, (y, z, w) in enumerate(((25.6, -98.6, 12), (29.6, -97, 13))):                                                        # an armoured nose
        for k in (-1, 0, 1) if row == 0 else (-.55, .55): scute('head', (k * w * .92, y, z + abs(k) * 3.4), (k * .1, 1, .34), (k * .55, .3, -1), 8.5, w, 3)
    for m in (1, -1):
        for k, (x, y, z, w, l) in enumerate(((24.6, 31, -52, 12, 16), (24, 30, -64, 11, 15), (21.4, 29, -76, 10, 14))): scute('head', (m * x, y, z), (m * .06, 0, 1), (m, .25, -.1), l, w, 3)
        box('head', [m * 18 - 5, 36.6, -73], [10, 7, 12], 'basalt', [0, m * 14, m * -10]); box('head', [m * 20.4 - 3.4, 37.4, -74.6], [7, 5, 9], 'gaze', [0, m * 26, 0], faces=('north', 'east', 'west', 'up')); scute('head', (m * 18.4, 45, -76), (m * -.1, .16, 1), (m * .25, 1, 0), 17, 12, 3)
        box('head', [m * 6 - 2, 35, -96.6], [4, 2.4, 3], 'pad', [0, 0, m * 14])                                                   # nostrils that smoke
        bar('head', (m * 19.4, 23.6, -90), (m * 24.2, 25.4, -58), 2.4, 2.4, 'seam'); bar('head', (m * 24.2, 25.4, -58), (m * 24.6, 31, -50), 2.4, 2.4, 'seam')                 # the smile
        for k in range(7): z = -91 + k * 5.4; x = 17.6 + min(k, 3) * 1.4 + max(0, k - 3) * .4; bar('head', (m * x, 24, z), (m * x, 19.4 - (k % 3 == 0) * 1.6, z - .5), 2.6, 2.6, 'nail', 0); bar('lowerjaw', (m * (x + .4), 20, z + 2.6), (m * (x + .2), 24, z + 2.2), 2.2, 2.2, 'nail', 0)
        for k in range(3): bar('head', (m * (3 + k * 5), 23.4, -95 + k * .6), (m * (3 + k * 5), 19.6 - (k == 1) * 1.4, -95.6 + k * .6), 2.6, 2.4, 'nail', 0)
        gem('head', (m * 13, 42, -57), (m * .5, 1, .8), 10, 4); gem('head', (m * 18, 40, -52), (m * .9, .9, .7), 7, 3.2)
    # Three gills a side, like an axolotl's, fanned by whatever is burning inside her.
    for i, (y, z, d, l) in enumerate(((39, -47, (.75, .85, .5), 40), (34, -45, (1, .32, .55), 44), (28, -44, (1, -.12, .7), 34))):
        for s, m in (('left', 1), ('right', -1)):
            b = f'{s}gill{i + 1}'; q = norm((d[0] * m, d[1], d[2])); a = (m * 19, y, z); bar(b, a, add(a, q, l * .5), 5.6, 5.6, 'hide', 1); bar(b, add(a, q, l * .4), add(a, q, l * .85), 3.4, 3.4, 'seam', 0)
            for n in ((0, .4, -1), (0, 1, .4)): pane(b, add(a, q, 4), q, n, l, 15 - i, mat='frond')
            for k in range(3): e = add(a, q, 8 + k * 9); pane(b, e, (q[0], q[1] + .9, q[2]), (0, .3, -1), l * .42 - k * 2, 8, mat='frond'); pane(b, e, (q[0], q[1] - .9, q[2] + .2), (0, .3, -1), l * .36 - k * 2, 8, mat='frond')

    # Legs that sprawl, with wide hands.
    for name, a, c, e, w in (('arm', (17, 27, -26), (38, 19, -29), (44, 5, -32), 17), ('leg', (14, 26, 28), (36, 20, 25), (42, 5, 29), 19)):
        hand = {'arm': 'hand', 'leg': 'foot'}[name]
        limb('{s}' + name, a, c, w, w - 1, 'hide'); limb('{s}' + name + 'fore', c, e, w - 3.5, w - 4, 'hide', 2.5)
        for s, m in (('left', 1), ('right', -1)):
            M = lambda v: (v[0] * m, v[1], v[2])
            for t in (.2, .55, .9): p = lerp(a, c, t); scute(f'{s}{name}', M((p[0], p[1] + w * .5, p[2])), (m * -1, .25, .1), (m * .3, 1, 0), 13, 15, 3.4); scute(f'{s}{name}', M((p[0], p[1] + w * .22, p[2] - w * .5)), (m * -1, .2, 0), (0, .5, -1), 11, 10, 3); scute(f'{s}{name}', M((p[0], p[1] + w * .22, p[2] + w * .5)), (m * -1, .2, 0), (0, .5, 1), 11, 10, 3)
            for t in (.15, .6): p = lerp(c, e, t); scute(f'{s}{name}fore', M((p[0] + w * .42, p[1], p[2])), (m * .12, 1, .16), (m, .1, -.1), 12, 13, 3.4)
            gem(f'{s}{name}', M((c[0] - 4, c[1] + 10, c[2] + 2)), (m * .5, 1, .5), 8, 3.4)
            b = f'{s}{hand}'; box(b, [m * e[0] - 8.5, 1.6, e[2] - 9], [17, 7, 17], 'hide'); box(b, [m * e[0] - 7, .3, e[2] - 8], [14, 1.4, 15], 'pad'); scute(b, (m * e[0], 9, e[2] - 7), (0, .1, 1), (0, 1, 0), 15, 14, 3)
            for k, t in enumerate((-.75, -.22, .28, .85)):
                d = norm((t * m + .2 * m, 0, -1)); o = add((m * e[0], 4, e[2]), d, 7); f = add((m * e[0], 3, e[2]), d, 17); bar(b, o, f, 5.6, 5.4, 'hide', .6); bar(b, add(o, (0, 2.6, 0), 1), add(f, (0, 2.2, 0), 1), 4.6, 2, 'basalt', 0); bar(b, f, add((m * e[0], .8, e[2]), d, 24), 3, 3.2, 'nail', .4)
    return 'moltilda', moltilda_moves()

def moltilda_moves():
    R, P, Z = 'rotation', 'position', 'scale'; A = {}; DEEP = -42
    hold = lambda t, a, b, c, d: ease(t, a, b) * (1 - ease(t, c, d))
    def wave(w, tail, body=0): return {**{(f'tail{i}', R): (lambda i: lambda t: [0, tail * (.5 + .22 * i) * S(w * t - i * .75), 0])(i) for i in (1, 2, 3, 4)}, ('chest', R): lambda t: [0, body * S(w * t + 1.2), 0], ('hips', R): lambda t: [0, -body * S(w * t), 0], ('neck', R): lambda t: [0, -body * .6 * S(w * t + 1.2), 0]}
    def gills(w, amp=7): return {**{(f'{{s}}gill{i}', R): (lambda i: lambda t: [amp * .5 * S(w * t - i), amp * S(w * t - i * .8), amp * .8 * S(w * t - i * .6)])(i) for i in (1, 2, 3)}, ('hoardkiln', Z): lambda t: [1 + .02 * S(w * t * 2), 1 + .06 * S(w * t * 2), 1 + .02 * S(w * t * 2)]}
    def breath(w): return {('throat', Z): lambda t: [1 + .05 * S(w * t * 2), 1 + .14 * S(w * t * 2), 1], ('body', P): lambda t: [0, .5 * S(w * t), 0]}
    w = math.tau / 4
    A['idle'] = clip(4, True, {**wave(w, 6), **gills(w), **breath(w), ('head', R): lambda t: [2 * S(w * t), 5 * S(w * t - .6), 2 * S(w * t)], ('lowerjaw', R): lambda t: [4 + 3 * S(w * t), 0, 0]})
    def crawl(length, stride, body):
        w = math.tau / length; c = {**wave(w, body * 1.3, body), **gills(2 * w, 5), ('body', P): lambda t: [0, 1.2 * S(2 * w * t), 0], ('body', R): lambda t: [0, 0, 2.5 * S(w * t)], ('lowerjaw', R): lambda t: [6, 0, 0]}
        for n, m, o in (('leftarm', 1, 0), ('rightarm', -1, math.pi), ('leftleg', 1, math.pi), ('rightleg', -1, 0)):
            up = (lambda o: lambda t: max(0, -math.cos(w * t + o)))(o); fore, hand = n + 'fore', n.replace('arm', 'hand').replace('leg', 'foot') if 'arm' in n else n.replace('leg', 'foot')
            c[n, R] = (lambda m, o, up: lambda t: [0, m * stride * S(w * t + o), -m * 16 * up(t)])(m, o, up); c[fore, R] = (lambda m, up: lambda t: [0, 0, m * 10 * up(t)])(m, up); c[hand, R] = (lambda m, o, up: lambda t: [-16 * up(t), -m * stride * .8 * S(w * t + o), m * 6 * up(t)])(m, o, up)
        return clip(length, True, c)
    A['walk'] = crawl(1.5, 24, 9); A['dash'] = crawl(.7, 34, 13)
    def act(length, extra): return clip(length, False, {**wave(math.tau / 2, 5), **gills(math.tau), **extra})
    A['chomp'] = act(1, {('neck', R): lambda t: [22 * -pulse(t, 0, .32, .5) + 14 * pulse(t, .3, .5, .95), 0, 0], ('head', R): lambda t: [-16 * pulse(t, 0, .34, .5) + 6 * pulse(t, .34, .52, .9), 0, 0], ('lowerjaw', R): lambda t: [48 * pulse(t, .05, .36, .52), 0, 0], ('body', P): lambda t: [0, 5 * pulse(t, 0, .32, .55), 4 * pulse(t, 0, .3, .45) - 14 * pulse(t, .3, .5, 1)]})     # .5
    A['sweep'] = act(1.4, {('body', R): lambda t: [0, 34 * pulse(t, 0, .45, .7) - 46 * pulse(t, .45, .8, 1.4), 0], **{(f'tail{i}', R): (lambda i: lambda t: [3 * pulse(t, 0, .5, 1), 20 * pulse(t, 0, .45, .7) - 27 * pulse(t, .5 + i * .03, .82, 1.4), 0])(i) for i in (1, 2, 3, 4)}, ('neck', R): lambda t: [0, -18 * pulse(t, 0, .45, .7) + 26 * pulse(t, .45, .8, 1.4), 0]})    # .7
    A['spit'] = act(1.5, {('neck', R): lambda t: [-26 * hold(t, 0, .45, .55, .7) + 12 * pulse(t, .55, .7, 1.3), 0, 0], ('head', R): lambda t: [-14 * hold(t, 0, .45, .55, .7), 0, 0], ('lowerjaw', R): lambda t: [40 * hold(t, .45, .62, .9, 1.2), 0, 0], ('throat', Z): lambda t: [1 + .5 * hold(t, 0, .45, .55, .7), 1 + .9 * hold(t, 0, .45, .55, .7), 1.1], ('body', R): lambda t: [-8 * hold(t, 0, .45, .55, .8), 0, 0]})    # .65
    paddle = {('{s}arm', R): lambda t: [0, -50 * ease(t, 0, .5), 10], ('{s}leg', R): lambda t: [0, -55 * ease(t, 0, .5), 10], ('{s}hand', R): lambda t: [30 * ease(t, 0, .5), 0, 0], ('{s}foot', R): lambda t: [30 * ease(t, 0, .5), 0, 0]}
    A['sink'] = act(.9, {**paddle, ('root', P): lambda t: [0, 9 * pulse(t, 0, .25, .5) + DEEP * ease(t, .25, .9), 0], ('body', R): lambda t: [-10 * pulse(t, 0, .2, .45) + 14 * pulse(t, .25, .55, .9), 0, 0]})
    w = math.tau / 1.2
    A['swim'] = clip(1.2, True, {**wave(w, 15, 9), **gills(w), **{k: (lambda f: lambda t: f(1.))(f) for k, f in paddle.items()}, ('root', P): lambda t: [0, DEEP + 2 * S(w * t), 0]})
    # Gone, then straight up through the floor, then a belly flop. Out at .9, down at 1.7.
    A['breach'] = act(2.3, {('root', P): lambda t: [0, -78 + 24 * ease(t, .7, .9) + 118 * ease(t, .9, 1.2) - 64 * ease(t, 1.3, 1.7), 0], ('body', R): lambda t: [-46 * hold(t, .7, .95, 1.2, 1.65) + 5 * pulse(t, 1.6, 1.75, 2.2), 0, 0], ('neck', R): lambda t: [-12 * hold(t, .8, 1, 1.2, 1.6), 0, 0], ('lowerjaw', R): lambda t: [44 * hold(t, .8, 1, 1.4, 1.8), 0, 0], ('{s}arm', R): lambda t: [0, -30 * hold(t, .5, .95, 1.3, 1.7), 34 * hold(t, .5, 1, 1.35, 1.7)], ('{s}leg', R): lambda t: [0, -46 * hold(t, .5, .95, 1.3, 1.7), 20 * hold(t, .5, 1, 1.35, 1.7)], ('{s}hand', R): lambda t: [-24 * hold(t, .5, 1, 1.4, 1.7), 0, 0], **{(f'tail{i}', R): lambda t: [11 * hold(t, .8, 1.1, 1.3, 1.7) - 5 * pulse(t, 1.6, 1.8, 2.2), 0, 0] for i in (1, 2, 3, 4)}})
    # The Floor Is Lava: she settles in like a pot on a stove and starts to rattle. It pours at 4.
    e = lambda t: hold(t, 0, .8, 7.6, 8.2)
    A['boil'] = act(8.2, {('body', P): lambda t: [.5 * S(t * 33) * e(t) * ease(t, 1, 4), -7 * e(t), 0], ('body', Z): lambda t: [1 + .07 * e(t) * ease(t, 0, 4), 1 + .1 * e(t) * ease(t, 0, 4), 1], ('neck', R): lambda t: [-24 * hold(t, 3.4, 4, 7.4, 8), 0, 0], ('head', R): lambda t: [-12 * hold(t, 3.4, 4, 7.4, 8), 0, 0], ('lowerjaw', R): lambda t: [38 * hold(t, 3.6, 4, 7.4, 8), 0, 0], ('throat', Z): lambda t: [1 + .4 * e(t), 1 + .5 * e(t), 1], ('hoardkiln', Z): lambda t: [1 + .12 * e(t), 1 + .3 * e(t) + .1 * abs(S(t * 9)), 1 + .12 * e(t)], ('{s}arm', R): lambda t: [0, 12 * e(t), -8 * e(t)], ('{s}leg', R): lambda t: [0, -12 * e(t), -8 * e(t)]})
    # Set solid: caught halfway through objecting to it. Nothing moves after .5.
    s_ = lambda t: ease(t, 0, .5)
    A['set'] = clip(2, False, {('neck', R): lambda t: [-20 * s_(t), 16 * s_(t), 0], ('head', R): lambda t: [-8 * s_(t), 8 * s_(t), 10 * s_(t)], ('lowerjaw', R): lambda t: [32 * s_(t), 0, 0], ('leftarm', R): lambda t: [0, 26 * s_(t), -30 * s_(t)], ('leftarmfore', R): lambda t: [0, 0, -26 * s_(t)], ('lefthand', R): lambda t: [-40 * s_(t), 0, 0], **{(f'tail{i}', R): lambda t: [-3 * s_(t), 11 * s_(t), 0] for i in (1, 2, 3, 4)}, ('hoardkiln', Z): lambda t: [1, 1 - .18 * s_(t), 1], **{(f'{{s}}gill{i}', R): lambda t: [0, -26 * s_(t), -20 * s_(t)] for i in (1, 2, 3)}})
    A['molt'] = act(1.9, {('body', P): lambda t: [1.2 * S(t * 38) * hold(t, 0, .3, .8, 1), -6 * hold(t, 0, .4, .8, .95) + 6 * pulse(t, .85, 1, 1.5), 0], ('body', Z): lambda t: [1 - .08 * hold(t, 0, .5, .85, .95) + .1 * pulse(t, .88, 1, 1.5)] * 3, ('neck', R): lambda t: [14 * hold(t, 0, .5, .8, .95) - 26 * hold(t, .85, 1, 1.4, 1.8), 0, 0], ('lowerjaw', R): lambda t: [44 * hold(t, .85, 1, 1.4, 1.8), 0, 0], **{(f'{{s}}gill{i}', R): lambda t: [0, 26 * hold(t, .85, 1, 1.4, 1.8), 20 * hold(t, .85, 1, 1.4, 1.8)] for i in (1, 2, 3)}})     # .95
    A['arrive'] = act(3, {('root', P): lambda t: [0, -78 + 36 * ease(t, .1, .9) + 42 * ease(t, 1.2, 1.9), 0], ('body', R): lambda t: [-14 * hold(t, 1, 1.4, 1.7, 2.1), 0, 0], ('neck', R): lambda t: [-22 * hold(t, 1.8, 2.1, 2.5, 2.9), 0, 0], ('lowerjaw', R): lambda t: [46 * hold(t, 1.8, 2.1, 2.5, 2.9), 0, 0], ('{s}arm', R): lambda t: [0, 0, -30 * hold(t, .9, 1.3, 1.5, 1.9)]})
    # Going: she sinks into the floor for good, one hand up to the last.
    A['death'] = act(6.5, {('root', P): lambda t: [0, -70 * ease(t, 1.2, 4.6) - 50 * ease(t, 5.4, 6.4), 0], ('body', R): lambda t: [-9 * ease(t, .5, 2) , 0, 7 * ease(t, 1, 3)], ('neck', R): lambda t: [-24 * hold(t, .1, .7, 1.6, 3), 0, 0], ('lowerjaw', R): lambda t: [36 * hold(t, .1, .6, 1.6, 2.6), 0, 0], ('leftarm', R): lambda t: [0, -20 * ease(t, 2, 3.4), -72 * ease(t, 2, 3.4)], ('leftarmfore', R): lambda t: [0, 0, -100 * ease(t, 2.2, 3.6)], ('leftarmfore', P): lambda t: [0, 34 * ease(t, 2.6, 4.6), 0], ('lefthand', R): lambda t: [0, 14 * S(t * 7) * ease(t, 3.4, 4), 10 * S(t * 7) * ease(t, 3.4, 4)], ('hoardkiln', Z): lambda t: [1, 1 - .5 * ease(t, 1, 3), 1]})
    return A

BEASTS = (encore, moltilda)

# ---------------------------------------------------------------- items, loot, names
def icon(name):
    im = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(im)
    if name == 'stage_plume':                                 # one feather, still alight at the tip
        for k in range(12):
            x, y = 3 + k * .8, 13 - k; w = (1, 2, 2, 3, 3, 3, 3, 3, 2, 2, 1, 1)[k]
            for q in range(-w, w + 1): r = FLAME if k > 6 or k > 4 and abs(q) == w else CRIMSON; d.point((round(x + q * .8), round(y + q * .6)), fill=tone(r, 3 + (k - 5) * .3 - (q > 0) * 1.1 + (abs(q) == w) * .5))
            d.point((round(x), round(y)), fill=tone(IVORY, 4 + k * .15))
        d.line([(1, 15), (3, 13)], fill=IVORY[5]); d.point([(14, 1), (15, 3), (12, 0)], fill=FLAME[5])
    elif name == 'last_word':                                 # an egg of coals with its eyes on you
        d.ellipse([2, 1, 13, 15], fill=SOOT[2], outline=SOOT[0]); d.arc([3, 2, 12, 14], 170, 280, fill=SOOT[5]); d.line([(5, 4), (7, 7), (6, 9), (9, 11), (8, 14)], fill=FLAME[4]); d.line([(7, 7), (10, 5), (11, 7)], fill=FLAME[3]); d.line([(9, 11), (12, 10)], fill=FLAME[3]); d.point([(7, 7), (9, 11), (6, 9)], fill=FLAME[6]); d.line([(3, 11), (5, 12)], fill=FLAME[2])
        d.line([(4, 14), (11, 14)], fill=ASH[3]); d.line([(2, 15), (13, 15)], fill=ASH[4]); d.point([(6, 0), (9, 0)], fill=FLAME[4])
    elif name == 'hot_take':                                  # a lump of slag, still soft in the middle
        d.polygon([(2, 9), (4, 4), (8, 2), (12, 4), (14, 8), (13, 12), (9, 14), (4, 13)], fill=BASALT[2], outline=BASALT[0]); d.line([(4, 5), (8, 3), (11, 4)], fill=BASALT[5]); d.point([(5, 6), (10, 5), (3, 9)], fill=BASALT[4])
        d.polygon([(6, 7), (9, 6), (11, 8), (10, 11), (7, 11), (5, 9)], fill=MAGMA[4]); d.polygon([(7, 8), (9, 7), (10, 9), (8, 10)], fill=MAGMA[6]); d.point([(8, 8), (9, 9)], fill=MAGMA[8]); d.line([(10, 11), (12, 12)], fill=MAGMA[4]); d.line([(5, 9), (3, 11)], fill=MAGMA[3]); d.line([(9, 6), (10, 3)], fill=MAGMA[3]); d.point([(5, 0), (6, 1), (10, 0)], fill=MAGMA[5])
    elif name == 'floor_plan':                                # a tile of floor with the plan running through it
        d.polygon([(8, 1), (15, 6), (8, 11), (0, 6)], fill=BASALT[3], outline=BASALT[5]); d.polygon([(0, 6), (8, 11), (8, 15), (0, 10)], fill=BASALT[1]); d.polygon([(15, 6), (8, 11), (8, 15), (15, 10)], fill=BASALT[2])
        d.polygon([(8, 3), (12, 6), (8, 9), (3, 6)], fill=MAGMA[4]); d.polygon([(8, 4), (10, 6), (8, 8), (5, 6)], fill=MAGMA[6]); d.line([(7, 6), (9, 6)], fill=MAGMA[8])
        d.line([(8, 9), (8, 14)], fill=MAGMA[4]); d.line([(8, 9), (8, 12)], fill=MAGMA[6]); d.line([(3, 8), (3, 10)], fill=MAGMA[3]); d.line([(12, 8), (12, 11)], fill=MAGMA[4]); d.point([(1, 6), (14, 6)], fill=PERIDOT[4]); d.point([(2, 5), (13, 5)], fill=PERIDOT[5])
    return im
ITEMS = ('stage_plume', 'last_word', 'hot_take', 'floor_plan')
NAMES = {'entity.eternia.encore': 'Encore, the Curtain Call', 'item.eternia.stage_plume': 'Stage Plume', 'item.eternia.last_word': 'The Last Word',
         'entity.eternia.moltilda': 'Moltilda, the Slow Burn', 'item.eternia.hot_take': 'Hot Take', 'item.eternia.floor_plan': 'Floor Plan'}
def molten():
    """A hundred and twenty-eight pixels of lava for eight blocks of ground, seamless: rafts of dark crust, big and small, on a slow river."""
    n = 128; im = Image.new('RGBA', (n, n)); turn = lambda v, waves: v * waves * math.tau / n
    seeds = [((a + .1 + .8 * cell(a, b, 5)) * n / 9, (b + .1 + .8 * cell(b, a, 8)) * n / 9, cell(a, b, 11)) for a in range(9) for b in range(9)]
    for j in range(n):
        for i in range(n):
            x = i + 3 * S(turn(j, 3) + 1) + 1.6 * S(turn(i, 8) + turn(j, 2)); y = j + 3 * S(turn(i, 2)) + 1.6 * S(turn(j, 7) + turn(i, 3) + 2)
            near = sorted((math.hypot((x - a + n / 2) % n - n / 2, (y - b + n / 2) % n - n / 2), k) for a, b, k in seeds)[:2]; gap = near[1][0] - near[0][0]; raft = near[0][1]
            flow = S(turn(i, 3) + 2 * S(turn(j, 2))) + S(turn(j, 4) + 1.5 * S(turn(i, 3))); wide = 2.2 + 7 * max(0, .75 - raft)                     # some rafts cover almost their whole cell, some have melted
            v = 6 - gap * .32 + .8 * flow; c = tone(MAGMA, max(3, v))
            if gap > wide and raft < .8: k = gap - wide; c = tone(MAGMA, 2.8 - k * .8) if k < 2.2 else tone(BASALT, .8 + 1.6 * cell(i // 3, j // 2, 3) + (1 if k < 3.4 else 0))
            im.putpixel((i, j), c)
    im.save(ASSETS / 'textures/fx/molten.png')
def goods():
    molten()
    data = ASSETS.parents[1] / 'data/eternia'
    for name in ITEMS:
        icon(name).save(ASSETS / f'textures/item/mythical/{name}.png'); write(ASSETS / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'eternia:item/{name}'}})
        write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'eternia:item/mythical/{name}'}})
    def pool(item, low, high): return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, **({} if low == high == 1 else {'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]})}]}
    write(data / 'loot_table/entities/encore.json', {'type': 'minecraft:entity', 'pools': [pool('eternia:last_word', 1, 1), pool('eternia:stage_plume', 12, 20), pool('minecraft:gold_block', 8, 16), pool('minecraft:blaze_rod', 16, 32)]})
    write(data / 'loot_table/entities/moltilda.json', {'type': 'minecraft:entity', 'pools': [pool('eternia:floor_plan', 1, 1), pool('eternia:hot_take', 12, 20), pool('minecraft:magma_block', 16, 32), pool('minecraft:obsidian', 12, 24), pool('minecraft:diamond', 8, 16)]})
    lang = ASSETS / 'lang/en_us.json'; words = json.loads(lang.read_text()); words.update(NAMES); lang.write_text(json.dumps(words, indent=2, ensure_ascii=False) + '\n')

def recoloured(img, ramp_): swap = dict(zip(FLAME, ramp_)); out = img.copy(); out.putdata([swap.get(c, c) for c in img.getdata()]); return out
def stoked(atlas, heat, out, name):
    """Heat shows: the colder she is, the fewer seams glow and the duller. Returns the skin she has with the fire out."""
    shade = {c: i for i, c in enumerate(MAGMA)}; cold = atlas.copy(); a, h, k = atlas.load(), heat.load(), cold.load()
    sheets_ = [Image.new('RGBA', atlas.size) for _ in range(4)]; px = [g_.load() for g_ in sheets_]
    for y in range(atlas.height):
        for x in range(atlas.width):
            v = h[x, y]
            if not v: continue
            i = shade.get(a[x, y])
            if i is not None and v < 255: k[x, y] = MAGMA[max(0, i // 2 - 1)] if i > 1 else a[x, y]
            for level, (least, turn) in enumerate(((255, 0), (110, -2), (60, -1), (1, 0))):
                if v >= least: px[level][x, y] = MAGMA[max(1, min(8, i + turn))] if i is not None and v < 255 else a[x, y]
    stone = {c: BASALT[min(5, 1 + i // 2)] for i, c in enumerate(MAGMA)}; still = atlas.copy(); q = still.load()     # set solid: grey all through
    for y in range(atlas.height):
        for x in range(atlas.width): q[x, y] = stone.get(a[x, y], a[x, y])
    still.save(out / f'{name}_set.png')
    for level, sheet in enumerate(sheets_): sheet.save(out / f'{name}_glow_{level}.png')
    return cold
def main():
    g.paint = paint; goods(); out = ASSETS / 'textures/entity/mythical'; geos = ASSETS / 'geo/mythical'; moves = ASSETS / 'animations/mythical'
    for make in BEASTS:
        g.bones.clear(); g.by.clear(); g.boxes.clear(); name, clips = make(); atlas, heat, used = g.sheets()
        tall = next(s for s in (64, 128, 256, 512, 1024) if s >= used + 1); atlas, heat = atlas.crop((0, 0, TEX, tall)), heat.crop((0, 0, TEX, tall)); 
        if name == 'moltilda': atlas = stoked(atlas, heat, out, name)
        else:
            for level in range(4): glow = Image.new('RGBA', atlas.size); glow.paste(recoloured(atlas, LEARNED[level]), mask=heat.point(lambda v: 255 if v else 0)); glow.save(out / f'{name}_glow_{level}.png')
        atlas.save(out / f'{name}.png'); (geos / f'{name}.geo.json').write_text(json.dumps({'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.eternia.{name}', 'texture_width': TEX, 'texture_height': tall}, 'bones': g.bones}]}, separators=(',', ':')) + '\n')
        (moves / f'{name}.animation.json').write_text(json.dumps({'format_version': '1.8.0', 'animations': clips}, separators=(',', ':')) + '\n')
        print(f'{name}: {len(g.bones)} bones, {len(g.boxes)} boxes, {len(clips)} moves, texture {TEX}x{tall} used to row {used}')

if __name__ == '__main__': main()
