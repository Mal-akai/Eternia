#!/usr/bin/env python3
"""The mythical beast of sculk and bone: Pindrop, the Big Quiet. All art here is original.

Writes its model, textures, glows, animations, items, loot and names. Run from anywhere:
python3 -W ignore tools/generate_mythical_bone.py  (needs Pillow). The building tools are the ones in generate_mythical_beasts.py
and generate_mythical_fire.py: one model pixel is 1/16 block, +y is up, a beast faces -z, +x is its left. Bones named
"hoard..." are its weak spot.
"""
import json, math
from PIL import Image, ImageDraw
import generate_mythical_beasts as g
import generate_mythical_fire as f
from generate_mythical_beasts import ASSETS, TEX, S, bar, bone, box, clip, ease, flank, limb, pairs, patch, pulse, ramp, smooth, tone, write
from generate_mythical_fire import add, aim, cell, lerp, norm

SCULK = ramp('04090f 08151e 0c2331 123648 1a5066 24708a 3d9bad')
SOUL = ramp('082833 0b4a59 0f7a86 1bb0ae 48e0cc a2f8e2 effff8')
BONE = ramp('3f352f 645545 8c7a60 b5a37f d6c8a2 eee4c6 fffbea')
VEIL = ramp('150d28 24173f 38265e 533b84 7558a8 9f84c6 cdbbe4')       # the violet inside its ears

# ---------------------------------------------------------------- shapes
def pane(b, p, d, n, length, width, mat, a0=0., a1=1.):
    box(b, [p[0] - width / 2, p[1] - .4, p[2] - length], [width, .8, length], mat, aim(d, n), p, faces=('up', 'down'), a0=a0, a1=a1)
def slab(b, p, d, n, length, width, thick=3.6, mat='bone'):
    """A plate of bone with rounded corners over a darker one, growing from p along d, its face toward n."""
    r = aim(d, n); k = lambda w, l0, l1, t, y: box(b, [p[0] - w / 2, p[1] - t / 2 + y, p[2] - l1], [w, t, l1 - l0], mat, r, p)
    k(width, length * .12, length * .86, thick, 0); k(width * .72, 0, length, thick - .4, .1); k(width * .46, length * .2, length * .8, thick, .9)
def shag(b, p, n, length, width, d=(0, -1, .12)): pane(b, p, d, n, length, width, 'shag')
def curve(b, pts, w0, w1, mat='bone'):
    """A tapering run of bars through points, with a knob at each joint."""
    for i in range(len(pts) - 1):
        w = w0 + (w1 - w0) * i / (len(pts) - 1); bar(b, pts[i], pts[i + 1], w, w, mat, w * .22)
def pipe(b, p, d, length, w):
    """A hollow bone the wind sings through."""
    d = norm(d); q = add(p, d, length); bar(b, p, q, w, w * .72, 'bone'); bar(b, p, q, w * .72, w, 'bone'); bar(b, add(p, d, length - 2.6), add(p, d, length + .3), w * 1.24, w * 1.24, 'bone')
    bar(b, add(p, d, length - .4), add(p, d, length + .6), w * .78, w * .78, 'hollow')

# ---------------------------------------------------------------- paint
def paint(w, h, mat, face, info, seed):
    img, heat = Image.new('RGBA', (w, h)), Image.new('L', (w, h)); lift = {'up': .9, 'down': -1.3}.get(face, 0); side = lift == 0
    for j in range(h):
        for i in range(w):
            down = j / max(1, h - 1) if side else .35; chip = patch(i, j, seed); roll = smooth(i * .5, j * .5, seed); hot = 0; edge = min(i, w - 1 - i, j, h - 1 - j)
            run = {'north': 1, 'south': 0, 'east': 1 - i / max(1, w - 1), 'west': i / max(1, w - 1)}.get(face, 1 - j / max(1, h - 1))
            if mat == 'sculk':
                v = 2.5 - 1.3 * down + lift + .7 * roll + .5 * chip; c = tone(SCULK, v); spot = cell(i // 2, j // 2, seed + 4)
                if roll > .55 and chip > .1: c = tone(VEIL, v * .8)
                if spot > .955: c = tone(SOUL, 3.4 + (cell(i, j, seed) > .5)); hot = 120 if spot > .975 else 70                    # soul freckles
                elif max(cell((i + a) // 2, (j + b) // 2, seed + 4) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) > .955: c = tone(SCULK, v + 1.6)
            elif mat in ('bone', 'mask'):
                calm = mat == 'mask'; v = (4.7 if calm else 4.1) - 1.6 * down + lift + (.25 if calm else .55) * chip + .5 * roll + (.9 if j == 0 and side else -1.1 if j == h - 1 and side else 0) + (.4 if i == 0 else -.5 if i == w - 1 else 0); c = tone(BONE, v)
                if not calm:
                    if cell(i, j, seed + 2) > .965: c = tone(BONE, v - 2.4)                                                      # pores
                    if min(w, h) > 5 and abs(i - w * (.3 + .4 * cell(seed, 1, 2)) - 2.2 * S(j * .55 + seed)) < .55 and (j + seed) % 11 < 7: c = tone(BONE, v - 1.9)   # a hairline crack
                    if roll < -.62 and down > .4: c = tone(SCULK, 2.6 + chip)                                                    # sculk creeping over it
            elif mat == 'shag':                                                                                                  # a sheet of hanging strands
                a = 1 - (j + .5) / h if face == 'up' else (j + .5) / h; strand = i // 2; long_ = .55 + .45 * cell(strand, 3, seed)
                if a > long_ or a > .4 and cell(i, 7, seed) < .12: continue
                v = 1.4 + 2.4 * a + (.8 if i % 2 == 0 else -.3) + .4 * chip - (.7 if face == 'down' else 0); c = tone(SCULK, v)
                if cell(strand, 5, seed) > .8: c = tone(VEIL, v * .9)
                if a > long_ - .12 and cell(strand, 9, seed) > .62: c = tone(SOUL, 3 + 2 * cell(i, j, seed)); hot = 90
            elif mat == 'veil':                                                                                                  # the skin of an ear
                a = 1 - (j + .5) / h if face == 'up' else (j + .5) / h; a = info['a0'] + (info['a1'] - info['a0']) * a; e = abs(i + .5 - w / 2) / (w / 2)
                if a > .9 - .16 * cell(i // 2, 1, seed) + .06 * (e < .3): continue
                vein = abs((i + 2 * S(j * .3 + seed)) % 6 - 3) < .55; v = 1 + 3.6 * a + .5 * roll; c = tone(VEIL, v) if a < .74 + .1 * chip else tone(SCULK, v)
                if vein: c = tone(SOUL, .8 + 3.6 * a); hot = 60 if a > .3 else 30
                if cell(i // 2, j // 2, seed + 4) > .95: c = tone(SOUL, 4 + chip); hot = 120
            elif mat == 'drum':
                x, y = (i + .5) / w - .5, (j + .5) / h - .5; r = math.hypot(x, y) * 2; ring = math.cos(r * 13); c = tone(SOUL, 5.4 - 3 * r + 1.3 * ring + .3 * chip); hot = 200 if ring > -.2 else 110
                if face != 'north': c = tone(SOUL, 2 + chip); hot = 110
            elif mat == 'throat': c = tone(SOUL, 3.6 + 1.2 * roll + chip * .5); hot = 160
            elif mat == 'seam': c = tone(SOUL, 4 + .8 * chip); hot = 150
            elif mat == 'hollow': c = tone(SOUL, 1 + 1.4 * (edge >= 1) + 2 * (edge >= 2)) ; hot = 90 if edge >= 1 else 0
            elif mat == 'talon': c = tone(BONE, 4.4 - 4 * run * run - down + lift + (.6 if i == w // 3 else 0))
            img.putpixel((i, j), c)
            if hot: heat.putpixel((i, j), hot)
    return img, heat

# ---------------------------------------------------------------- Pindrop, the Big Quiet
TAIL = [(0, 44, 40), (0, 38, 54), (0, 30, 67), (0, 24, 80)]
def pindrop():
    bone('root', None, (0, 0, 0)); bone('body', 'root', (0, 46, 26)); bone('chest', 'body', (0, 58, 8)); bone('hips', 'body', (0, 42, 28))
    bone('neck', 'chest', (0, 78, -22)); bone('head', 'neck', (0, 84, -34)); bone('lowerjaw', 'head', (0, 74, -36)); bone('beard', 'lowerjaw', (0, 66, -46)); bone('hoarddrum', 'chest', (0, 58, -26)); bone('pipes', 'chest', (0, 86, 4))
    pairs('{s}ear', 'head', (12, 94, -36)); pairs('{s}arm', 'chest', (33, 80, -12)); pairs('{s}armfore', '{s}arm', (50, 46, -8)); pairs('{s}hand', '{s}armfore', (47, 14, -26))
    pairs('{s}leg', 'hips', (17, 40, 30)); pairs('{s}legfore', '{s}leg', (25, 24, 18)); pairs('{s}foot', '{s}legfore', (24, 6, 28))
    for i in range(3): bone(f'tail{i + 1}', f'tail{i}' if i else 'hips', TAIL[i])
    fwd = (0, .2, -1)

    # A mountain of a back over narrow hips, in a coat of hanging sculk.
    flank('chest', (0, 70, 12), (0, 72, -18), 66, 44, 'sculk'); flank('chest', (0, 82, 8), (0, 84, -14), 48, 26, 'sculk'); flank('body', (0, 56, 30), (0, 62, 6), 44, 36, 'sculk'); flank('hips', (0, 44, 44), (0, 46, 22), 38, 30, 'sculk')
    box('chest', [-19, 45, -23], [38, 32, 12], 'sculk')
    for row, (z, y, r, l) in enumerate(((36, 58, 20, 24), (26, 64, 23, 26), (15, 74, 31, 30), (5, 80, 34, 34), (-6, 82, 34, 32))):
        part = 'hips' if row == 0 else 'body' if row == 1 else 'chest'
        for k in range(9):
            t = (k - 4 + (row % 2) * .5) * 24
            if abs(t) > 104: continue
            u = math.radians(t); n = (math.sin(u), math.cos(u) * .8, .3); shag(part, (math.sin(u) * r, y - 18 + math.cos(u) * (r * .62), z), n, l, 13, (math.sin(u) * .35, -.75 + .3 * math.cos(u), .62))
    # Vertebrae down the middle, and the pipes: hollow bones the wind sings through, when it is let.
    for k, (y, z) in enumerate(((97, -14), (97.5, -5), (95, 4), (90, 13), (82, 21), (73, 28), (65, 35), (58, 41))):
        part = 'chest' if k < 5 else 'body' if k < 7 else 'hips'; slab(part, (0, y, z), (0, -.1 - k * .08, 1), (0, 1, .1 + k * .1), 11, 12, 6); bar(part, (0, y + 2, z + 4), (0, y + 9 - k * .4, z + 9), 3.4, 4, 'bone')
        for m in (1, -1): bar(part, (m * 4, y, z + 5), (m * 13, y - 3, z + 8), 3.4, 3, 'bone')
    for k, (x, z, l, w, t) in enumerate(((9, -6, 34, 7.4, .1), (17, -1, 45, 8.6, .22), (25, 4, 37, 7.8, .38), (13, 9, 28, 6.8, .2), (22, 14, 23, 6.2, .42), (32, 6, 23, 6, .62))):
        for m in (1, -1): pipe('pipes', (m * x, 84 - x * .24 - max(0, z) * .5, z), (m * t, 1, .3 + z * .015), l - (k % 2) * (3 if m < 0 else 0), w)
    # The cage: ribs that come round and nearly meet, and behind them the drum it hears with.
    for k, (y, x, z, l) in enumerate(((82, 24, -20, 9), (74.5, 27, -20, 6.4), (66.5, 27, -19, 5.4), (58.5, 25, -18, 6.4), (51, 21, -16, 9))):
        for m in (1, -1): curve('chest', [(m * (x + 1), y + 3, z + 8), (m * (x + 1), y + 1, z - 4), (m * (x * .76), y - 1.4, z - 14), (m * l, y - 3, z - 19)], 6.4, 4.2)
    for y, w in ((80, 7), (72, 6)): box('chest', [-w / 2, y - 4, -41.6], [w, 7, 4], 'bone')
    box('hoarddrum', [-14, 45, -31], [28, 28, 8], 'drum'); box('hoarddrum', [-10.5, 41.6, -30], [21, 34.8, 7], 'drum'); box('hoarddrum', [-17.4, 48.5, -30], [34.8, 21, 7], 'drum')

    # Head: a blank mask of bone. No eyes, because it never needed any. Under it, a mouth it prefers to keep shut.
    flank('neck', (0, 80, -14), (0, 83, -36), 30, 28, 'sculk', 2); flank('head', (0, 85, -30), (0, 85, -47), 30, 30, 'sculk', 1)
    for y, w, h, z in ((78, 26, 21, -51), (74, 19, 30, -50.6), (82, 29, 13, -50.4), (80, 18, 18, -52.6)): box('head', [-w / 2, y, z], [w, h, 6], 'mask')
    for m in (1, -1):
        slab('head', (m * 5.4, 101, -52.6), (m * .75, .05, .42), (m * .1, .75, -.7), 17, 7, 3.4); slab('head', (m * 14, 97, -50), (m * .12, -.9, .25), (m * .92, .1, -.4), 21, 9, 3.4); slab('head', (m * 9, 77.6, -52), (m * .55, .3, .6), (m * .55, -.35, -.76), 14, 7, 3)
        slab('head', (m * 7, 100, -45), (m * .12, .2, 1), (m * .3, 1, 0), 17, 11, 3.4)
    for (x, y), (p, q) in zip(((0, 98), (-1.8, 93), (1, 88), (-.4, 84)), ((-1.8, 93), (1, 88), (-.4, 84), (0, 80.6))): bar('head', (x, y, -52.9), (p, q, -52.9), 1.1, 1.1, 'seam')
    bar('head', (-1.8, 93, -52.9), (-6, 90.4, -52.9), .9, .9, 'seam'); bar('head', (1, 88, -52.9), (5.4, 86.6, -52.9), .9, .9, 'seam')
    box('head', [-9, 73.6, -48.5], [18, 3, 12], 'throat')
    for k in range(5): x = (k - 2) * 4.2; bar('head', (x, 75.4, -49.8 + abs(k - 2) * .5), (x, 71.4 + (k == 2) * .8, -50.4 + abs(k - 2) * .5), 3, 2.6, 'talon', 0, taper=1); bar('lowerjaw', (x * .94, 69.4, -49 + abs(k - 2) * .5), (x * .94, 73.2, -49.4 + abs(k - 2) * .5), 2.6, 2.4, 'talon', 0, taper=1)
    box('lowerjaw', [-11, 64.6, -49.6], [22, 5.6, 15], 'bone'); box('lowerjaw', [-8, 63.4, -51.2], [16, 5.4, 6], 'bone'); box('lowerjaw', [-8.6, 69.8, -47.6], [17.2, 1.4, 11], 'throat')
    for m in (1, -1): bar('lowerjaw', (m * 11.6, 68, -46), (m * 13.4, 78, -33), 3.6, 6, 'bone')
    for k in range(7): x = (k - 3) * 3.6; pane('beard', (x, 65.4, -48 + abs(k - 3) * 1.2), (x * .02, -1, -.04), (x * .03, 0, -1), 27 - abs(k - 3) * 4.4, 6.4, 'shag')
    for k in range(5): x = (k - 2) * 4.4; pane('beard', (x, 65, -41), (x * .02, -1, .12), (0, 0, -1), 20 - abs(k - 2) * 3, 7, 'shag')
    # Ears like sails: five long finger bones a side with skin between them.
    for s, m in (('left', 1), ('right', -1)):
        b = f'{s}ear'; o = (m * 12, 93, -36); box(b, [m * 13 - 5, 88, -41], [10, 11, 10], 'sculk', [0, 0, m * -24])
        ways = [norm((m * math.cos(math.radians(a)), math.sin(math.radians(a)), .16 + .1 * i)) for i, a in enumerate((84, 60, 36, 12, -12))]; long_ = (41, 53, 55, 45, 30); front = (m * -.16, 0, -1)
        for d, l in zip(ways, long_): mid = add(add(o, d, l * .55), (m * 1.2, 1.4, 0), 1); curve(b, [add(o, d, 3), mid, add(o, d, l)], 4.4, 2.6)
        for i in range(4):
            for t in (.28, .72):                              # two overlapping sheets fill each gap
                d = norm(lerp(ways[i], ways[i + 1], t)); l = long_[i] + (long_[i + 1] - long_[i]) * t
                for part in range(2): pane(b, add(add(o, d, 5 + part * (l - 7) / 2), (0, 0, .4 + .3 * i + .15 * (t > .5)), 1), d, front, (l - 7) / 2 + .4, (l * .11 if part == 0 else l * .235) + 5, 'veil', part / 2, (part + 1) / 2)
        bar(b, add(o, ways[2], 6), add(o, ways[2], 20), 5.6, 3, 'sculk'); pane(b, add(o, ways[1], 6), norm((m * .5, 1, -.5)), (m * -.3, 0, -1), 22, 9, 'shag'); pane(b, add(o, ways[3], 5), norm((m * 1, .2, -.5)), (m * -.3, 0, -1), 19, 9, 'shag')

    # Arms down to the ground, each in a sleeve of old bones.
    limb('{s}arm', (34, 80, -12), (50, 46, -8), 25, 25, 'sculk', 3); limb('{s}armfore', (50, 47, -9), (47, 14, -26), 24, 25, 'sculk', 3)
    for s, m in (('left', 1), ('right', -1)):
        a, h = f'{s}arm', f'{s}hand'; fa = f'{s}armfore'; M = lambda x, y, z: (m * x, y, z)
        for k, (x, y, z, l, w, tilt) in enumerate(((27, 95, -18, 30, 27, .1), (34, 90, -17, 27, 24, .45), (41, 82, -15, 25, 21, .9))): slab(a, M(x, y, z - 2), (m * (.9 - tilt * .55), -.25 - tilt, .12), (m * (.35 + tilt * .5), 1 - tilt * .5, -.12), l, w, 4.6)     # pauldron, three plates deep
        for t in (-1, 1): bar(a, M(42, 95, -12 + t * 7), M(50, 104, -12 + t * 9), 4.4, 4.4, 'bone'); bar(a, M(50, 104, -12 + t * 9), M(52, 113, -12 + t * 9), 3, 3, 'talon', 0, taper=1)
        for t, w in ((.3, 15), (.62, 15), (.92, 14)):
            c = lerp((34, 80, -12), (50, 46, -8), t)
            for u in (-70, -10, 50, 120): r = math.radians(u); n = (m * math.cos(r), .1, math.sin(r)); shag(a, (m * c[0] + n[0] * 12.5, c[1] + 5, c[2] + n[2] * 12.5), n, 21, w, (n[0] * .25, -1, n[2] * .25))
        P, Q = (50, 48, -9), (47, 14, -26)
        for i, (t, w, l) in enumerate(((.0, 22, 17), (.33, 23, 16), (.66, 22, 15))):           # gauntlet: outside, front and back
            c = lerp(P, Q, t); d = norm((m * -.08, -1, -.5)); slab(fa, (m * c[0] + m * 13.5, c[1], c[2]), d, (m, .1, -.2), l, w, 4.4); slab(fa, (m * c[0], c[1] - 1, c[2] - 13), d, (0, .45, -1), l, w - 2, 4.4); slab(fa, (m * c[0] + m * 2, c[1] + 2, c[2] + 13), d, (0, -.4, 1), l - 1, w - 3, 4)
        slab(fa, M(50, 55, 3), (m * .06, -.7, .75), (0, .8, .7), 15, 14, 5); bar(fa, M(50, 50, 8), M(50.5, 53, 13), 5, 5, 'bone'); bar(fa, M(50.5, 53, 13), M(51, 58, 18), 3.2, 3.2, 'talon', 0, taper=1)   # elbow spur
        for u in (-140, -60, 20, 100): r = math.radians(u); shag(fa, (m * 48 + m * math.cos(r) * 11, 30, -18 + math.sin(r) * 11), (m * math.cos(r), .1, math.sin(r)), 19, 13)
        box(h, [m * 46 - 12, 5, -40], [24, 13, 20], 'sculk'); slab(h, M(46, 18.6, -23), (0, -.18, -1), (0, 1, -.2), 19, 23, 4.4)
        for k in range(4):                                     # knuckles on the ground, fingers curled under
            x = 36.6 + k * 6.6; z = -41 - (1.4 if k in (1, 2) else 0); box(h, [m * x - 3.2, 5.4, z - 4], [6.4, 11, 9], 'bone'); box(h, [m * x - 2.6, 0, z - 4.6], [5.2, 7, 7], 'bone'); bar(h, M(x, 2.6, z), M(x, 1.6, z + 12), 4, 3.6, 'talon', 0, taper=1); box(h, [m * x - 2, 12.6, z - 5.4], [4, 3, 2], 'seam')
        bar(h, M(35, 11, -30), M(31, 5, -40), 6, 6, 'bone', .6); bar(h, M(31, 5, -40), M(32, 1.6, -47), 4, 4, 'talon', 0, taper=1)
    # Short legs, mostly for sitting on.
    limb('{s}leg', (17, 42, 32), (25, 24, 18), 20, 21, 'sculk'); limb('{s}legfore', (25, 25, 19), (24, 7, 28), 15, 15, 'sculk', 2)
    for s, m in (('left', 1), ('right', -1)):
        M = lambda x, y, z: (m * x, y, z); slab(f'{s}leg', M(23, 38, 11), (m * .2, -1, .1), (m * .35, .2, -1), 17, 17, 4); slab(f'{s}legfore', M(25, 25, 9.6), (0, -1, .5), (m * .1, 0, -1), 17, 13, 4); slab(f'{s}leg', M(32, 42, 28), (m * .1, -1, -.4), (m, .2, 0), 21, 17, 4)
        for u in (0, 60, 120, 180): r = math.radians(u); shag(f'{s}leg', (m * 20 + m * math.cos(r) * 10.5, 38, 28 + math.sin(r) * 10), (m * math.cos(r), .1, math.sin(r)), 20, 13)
        b = f'{s}foot'; box(b, [m * 24 - 9, 0, 14], [18, 8, 20], 'sculk'); slab(b, M(24, 9, 28), (0, -.12, -1), (0, 1, 0), 16, 16, 3.4)
        for k in range(3): x = 18.4 + k * 5.6; box(b, [m * x - 2.5, 0, 8.4], [5, 6, 8], 'bone'); bar(b, M(x, 3, 9), M(x, .8, 2.6), 3, 3, 'talon', 0, taper=1)
    for i in range(3):
        p, q = TAIL[i], TAIL[i + 1]; w = (15, 11.5, 8.5)[i]; bar(f'tail{i + 1}', p, q, w * .7, w * .7, 'sculk', 1)
        for k in range(2): c = lerp(p, q, k / 2); slab(f'tail{i + 1}', (c[0], c[1] + w * .34, c[2]), (0, -.5, 1), (0, 1, .5), 8.6, w, 4.4); bar(f'tail{i + 1}', (0, c[1] + w * .4, c[2] + 3), (0, c[1] + w * .8 + 2, c[2] + 8), 3, 3, 'bone')
    for k in range(5): shag('tail3', ((k - 2) * 2.4, 25, 78), (0, 1, .5), 20 - abs(k - 2) * 3, 6, ((k - 2) * .16, -.45, 1))
    return 'pindrop', pindrop_moves()

def rib_cage():
    """What it sends up out of the ground: ribs in a ring that close over the middle."""
    bone('root', None, (0, 0, 0)); n = 9
    for i in range(n):
        t = i / n * math.tau; x, z = math.sin(t), math.cos(t); b = f'rib{i}'; bone(b, 'root', (x * 36, 0, z * 36)); tall = 46 + 9 * (i % 3)
        curve(b, [(x * 36, -10, z * 36), (x * 42, tall * .32, z * 42), (x * 39, tall * .66, z * 39), (x * 27, tall * .9, z * 27)], 7.6, 5.2); bar(b, (x * 27, tall * .9, z * 27), (x * 12, tall, z * 12), 4.6, 4.6, 'talon', 0, taper=1)
        for k in range(2): u = t + (k - .5) * .5; bar('root', (math.sin(u) * 37, -4, math.cos(u) * 37), (math.sin(u) * 41, 5 + 4 * k, math.cos(u) * 41), 5, 6, 'sculk', 1)
        shag(b, (x * 41, 15, z * 41), (x, .1, z), 15, 7)
    M = {('root', 'position'): lambda t: [0, -64 * (1 - ease(t, 0, .16)) - 64 * ease(t, 1.6, 1.95), 0]}
    for i in range(n):
        t0 = i / n * math.tau; M[f'rib{i}', 'rotation'] = (lambda t0: lambda t: [34 * math.cos(t0) * (1 - ease(t, .06, .22)), 0, -34 * math.sin(t0) * (1 - ease(t, .06, .22))])(t0)
    return 'rib_cage', {'snap': clip(2, False, M)}

def pindrop_moves():
    R, P, Z = 'rotation', 'position', 'scale'; A = {}
    hold = lambda t, a, b, c, d: ease(t, a, b) * (1 - ease(t, c, d))
    def ears(w, amp=6, back=0): return {('{s}ear', R): lambda t: [amp * .5 * S(w * t * 2 + 1), back + amp * S(w * t), amp * .6 * S(w * t + 2)]}
    def sway(w, amp=5): return {**{(f'tail{i}', R): (lambda i: lambda t: [2 * S(w * t - i), amp * i * .7 * S(w * t - i * .7), 0])(i) for i in (1, 2, 3)}, ('beard', R): lambda t: [amp * S(w * t + 1), 0, amp * .6 * S(w * t)], ('hoarddrum', Z): lambda t: [1, 1, 1 + .1 * S(w * t * 2)]}
    w = math.tau / 5
    A['idle'] = clip(5, True, {**ears(w, 9), **sway(w), ('chest', Z): lambda t: [1 + .012 * S(w * t), 1 + .02 * S(w * t), 1 + .015 * S(w * t)], ('head', R): lambda t: [2 * S(w * t), 14 * S(w * t - .6), 7 * S(w * t - .3)]})
    def knuckle(length, stride, bob, lean):
        """Both fists, then both feet: a walk like a great ape's, one side a little ahead."""
        w = math.tau / length; c = {**ears(w, 4), **sway(w, 6), ('body', P): lambda t: [0, bob * S(2 * w * t), 0], ('body', R): lambda t: [lean + bob * S(w * t), 0, 1.6 * S(w * t)], ('head', R): lambda t: [-lean - bob * S(w * t), 3 * S(w * t), 0]}
        for n, o in (('leftarm', 0), ('rightarm', math.pi), ('leftleg', math.pi * .9), ('rightleg', math.pi * 1.9)):
            up = (lambda o: lambda t: max(0, -math.cos(w * t + o)))(o); arm = 'arm' in n; fore, hand = n + 'fore', n.replace('arm', 'hand').replace('leg', 'foot')
            c[n, R] = (lambda o, k: lambda t: [k * S(w * t + o), 0, 0])(o, stride * (1 if arm else .8)); c[fore, R] = (lambda up, k: lambda t: [k * up(t), 0, 0])(up, stride * (1.1 if arm else -1.2)); c[hand, R] = (lambda o, up, k, q: lambda t: [-k * .7 * S(w * t + o) - q * up(t), 0, 0])(o, up, stride, stride * (.7 if arm else -.8))
        return clip(length, True, c)
    A['walk'] = knuckle(1.8, 20, 1.6, 2); A['dash'] = knuckle(.85, 34, 4, 7)
    def act(length, extra): return clip(length, False, {**ears(math.tau / 2, 4), **sway(math.tau / 2, 4), **extra})
    # One fist, up and down. An arm or a leg hangs, so a turn below zero swings it forward.
    A['knuckle'] = act(1.3, {('leftarm', R): lambda t: [-(105 * hold(t, 0, .45, .55, .7) + 12 * pulse(t, .6, .72, 1.2)), 0, -14 * hold(t, 0, .45, .55, .7)], ('leftarmfore', R): lambda t: [-(40 * hold(t, 0, .45, .52, .66)), 0, 0], ('body', R): lambda t: [-14 * hold(t, 0, .45, .55, .7) + 13 * pulse(t, .55, .7, 1.2), -13 * hold(t, 0, .45, .55, .7), 0], ('head', R): lambda t: [8 * hold(t, 0, .45, .55, .7) - 8 * pulse(t, .55, .7, 1.2), 0, 0]})     # .7
    A['clap'] = act(1.6, {('{s}arm', R): lambda t: [-(62 * hold(t, 0, .4, 1, 1.4)), 52 * hold(t, .6, .75, .95, 1.3) - 26 * hold(t, 0, .45, .6, .75), -34 * hold(t, 0, .45, .6, .75)], ('{s}armfore', R): lambda t: [-(26 * hold(t, 0, .4, 1, 1.4)), 0, 0], ('body', R): lambda t: [-16 * hold(t, 0, .4, 1, 1.5), 0, 0], ('body', P): lambda t: [0, 0, -5 * pulse(t, .6, .75, 1.3)], ('{s}ear', R): lambda t: [0, 40 * hold(t, .5, .72, 1.1, 1.5), 0]})     # .75
    A['pounce'] = act(2.2, {('body', P): lambda t: [0, -12 * hold(t, 0, .4, .5, .65) - 9 * pulse(t, 1.4, 1.52, 2), 0], ('body', R): lambda t: [8 * hold(t, 0, .4, .5, .6) - 26 * hold(t, .5, .7, 1.1, 1.4) + 10 * pulse(t, 1.35, 1.5, 2), 0, 0], ('{s}arm', R): lambda t: [-(-20 * hold(t, 0, .4, .5, .6) + 128 * hold(t, .55, .85, 1.2, 1.42)), 0, -10 * hold(t, .55, .85, 1.2, 1.42)], ('{s}armfore', R): lambda t: [-(24 * hold(t, .55, .85, 1.2, 1.42)), 0, 0], ('{s}leg', R): lambda t: [-(30 * hold(t, .5, .75, 1.1, 1.4)), 0, 0], ('{s}ear', R): lambda t: [0, 34 * hold(t, .5, .7, 1.2, 1.5), 0]})     # off at .55, down at 1.45
    # Fists into the floor and the bones come up somewhere else.
    A['cage'] = act(1.8, {('{s}arm', R): lambda t: [-(74 * hold(t, 0, .45, .5, .65) - 5 * hold(t, .6, .7, 1.4, 1.7)), 0, 0], ('{s}armfore', R): lambda t: [-(30 * hold(t, 0, .45, .5, .65)), 0, 0], ('body', R): lambda t: [-22 * hold(t, 0, .45, .5, .65) + 11 * hold(t, .6, .7, 1.4, 1.7), 0, 0], ('body', P): lambda t: [.5 * S(t * 40) * hold(t, .65, .75, 1.2, 1.5), -4 * hold(t, .6, .7, 1.4, 1.7), 0], ('head', R): lambda t: [14 * hold(t, .6, .75, 1.4, 1.7), 0, 0]})     # .7
    A['ping'] = act(1.6, {('head', R): lambda t: [-6 * hold(t, 0, .4, 1.1, 1.5), 0, 24 * hold(t, 0, .4, 1.1, 1.5)], ('{s}ear', R): lambda t: [0, -24 * hold(t, 0, .4, 1.1, 1.5), -10 * hold(t, 0, .4, 1.1, 1.5)], ('lowerjaw', R): lambda t: [14 * pulse(t, .35, .5, .8), 0, 0]})     # .5
    # The Hush: it sits back, one finger to where its lips would be, ears wide.
    e = lambda t: hold(t, 0, 1.1, 7.3, 8)
    A['hush'] = act(8, {('body', R): lambda t: [-20 * e(t), 0, 0], ('body', P): lambda t: [0, -8 * e(t), 4 * e(t)], ('{s}leg', R): lambda t: [-(38 * e(t)), 0, 0], ('{s}legfore', R): lambda t: [-(-18 * e(t)), 0, 0], ('rightarm', R): lambda t: [-66 * e(t), -48 * e(t), 0], ('rightarmfore', R): lambda t: [-52 * e(t), -20 * e(t), 0], ('righthand', R): lambda t: [-(26 * e(t)), 0, 0], ('leftarm', R): lambda t: [-(16 * e(t)), 0, 0],
        ('head', R): lambda t: [14 * e(t), 0, 9 * e(t) * S(t * .8)], ('{s}ear', R): lambda t: [0, -30 * e(t) + 2 * S(t * 17) * e(t), -14 * e(t)], ('{s}ear', Z): lambda t: [1 + .16 * e(t)] * 3, ('beard', R): lambda t: [0, 0, 0], ('hoarddrum', Z): lambda t: [1 + .1 * abs(S(t * 3.4)) * e(t)] * 3})
    A['shriek'] = act(1.2, {('head', R): lambda t: [-10 * hold(t, 0, .2, .7, 1.1), 0, 0], ('lowerjaw', R): lambda t: [46 * hold(t, 0, .2, .7, 1.1), 0, 0], ('body', R): lambda t: [10 * hold(t, 0, .2, .7, 1.1), 0, 0]})
    # Deafened: both hands over its ears, rocking.
    d = lambda t: hold(t, 0, .5, 7.3, 8)
    A['deaf'] = act(8, {('body', P): lambda t: [0, -16 * d(t), 0], ('body', R): lambda t: [-6 * d(t) + 4 * d(t) * S(t * 3), 0, 5 * d(t) * S(t * 1.7)], ('{s}leg', R): lambda t: [-(52 * d(t)), 0, 0], ('{s}legfore', R): lambda t: [-(-40 * d(t)), 0, 0], ('{s}arm', R): lambda t: [-(120 * d(t)), -14 * d(t), -12 * d(t)], ('{s}armfore', R): lambda t: [-(66 * d(t)), 34 * d(t), 0], ('head', R): lambda t: [26 * d(t), 0, 8 * S(t * 3.4) * d(t)], ('{s}ear', R): lambda t: [0, 56 * d(t), 34 * d(t)], ('{s}ear', Z): lambda t: [1 - .25 * d(t)] * 3, ('lowerjaw', R): lambda t: [26 * d(t), 0, 0]})
    A['dark'] = act(2, {('body', R): lambda t: [-26 * hold(t, .1, .7, 1.3, 1.8), 0, 0], ('body', P): lambda t: [0, 5 * hold(t, .1, .7, 1.3, 1.8), 0], ('{s}arm', R): lambda t: [-(54 * hold(t, .1, .7, 1.3, 1.8)), 0, -44 * hold(t, .1, .7, 1.3, 1.8)], ('head', R): lambda t: [-20 * hold(t, .1, .7, 1.3, 1.8), 0, 0], ('lowerjaw', R): lambda t: [44 * hold(t, .4, .75, 1.3, 1.7), 0, 0], ('pipes', Z): lambda t: [1, 1 + .22 * hold(t, .4, .8, 1.3, 1.8), 1], ('{s}ear', R): lambda t: [0, -26 * hold(t, .1, .7, 1.3, 1.8), 0]})     # .75
    A['arrive'] = act(3.2, {('root', P): lambda t: [0, -124 * (1 - ease(t, .2, 1.9)), 0], ('{s}arm', R): lambda t: [-(80 * (1 - ease(t, 1.3, 2))), 0, 0], ('{s}armfore', R): lambda t: [-(30 * (1 - ease(t, 1.3, 2))), 0, 0], ('head', R): lambda t: [20 * (1 - ease(t, 1.6, 2.4)), 30 * pulse(t, 2, 2.4, 2.8) - 30 * pulse(t, 2.4, 2.8, 3.2), 0], ('{s}ear', R): lambda t: [0, 60 * (1 - ease(t, 1.9, 2.4)), 0]})
    q = lambda t: ease(t, 1, 3.4)
    A['death'] = act(6.5, {('body', P): lambda t: [0, -30 * q(t), 0], ('body', R): lambda t: [-12 * pulse(t, 0, .6, 1.4) + 20 * q(t), 0, 10 * q(t)], ('{s}leg', R): lambda t: [-(44 * q(t)), 0, 0], ('{s}legfore', R): lambda t: [-(-60 * q(t)), 0, 0], ('{s}arm', R): lambda t: [-(40 * q(t)), 0, -26 * q(t)], ('{s}armfore', R): lambda t: [-(26 * q(t)), 0, 0], ('head', R): lambda t: [-16 * pulse(t, 0, .6, 1.4) + 22 * q(t), 0, 16 * q(t)], ('{s}ear', R): lambda t: [0, 50 * q(t), 40 * q(t)], ('hoarddrum', Z): lambda t: [max(.05, 1 + .3 * abs(S(t * 3)) * (1 - ease(t, 3, 4.4)) - .95 * ease(t, 4, 5.4))] * 3, ('root', P): lambda t: [0, -70 * ease(t, 4.6, 6.4), 0]})
    return A

# ---------------------------------------------------------------- items, loot, names
def icon(name):
    im = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(im)
    if name == 'inside_voice':                                # a small bone whistle that makes no sound
        d.polygon([(1, 6), (9, 6), (13, 4), (15, 7), (14, 11), (10, 13), (7, 10), (1, 9)], fill=BONE[4], outline=BONE[1]); d.line([(2, 7), (9, 7), (13, 5)], fill=BONE[6]); d.ellipse([9, 7, 12, 10], fill=SOUL[1], outline=BONE[2]); d.point([(10, 8), (11, 9)], fill=SOUL[4]); d.rectangle([4, 6, 5, 7], fill=SCULK[1]); d.line([(8, 12), (11, 13)], fill=SCULK[3]); d.point([(3, 9), (7, 9)], fill=SCULK[4]); d.point([(13, 1), (14, 2), (11, 2)], fill=SOUL[4])
    elif name == 'quiet_please':                              # the drum in a hoop of bone, with a pin through it
        d.ellipse([1, 1, 14, 14], fill=BONE[3], outline=BONE[1]); d.arc([1, 1, 14, 14], 180, 290, fill=BONE[6]); d.ellipse([3, 3, 12, 12], fill=SOUL[2], outline=SCULK[1]); d.ellipse([5, 5, 10, 10], fill=SOUL[3], outline=SOUL[4]); d.rectangle([7, 7, 8, 8], fill=SOUL[6]); d.line([(8, 8), (13, 0)], fill=BONE[5]); d.point([(13, 0), (14, 0)], fill=VEIL[5]); d.point([(1, 11), (2, 13), (12, 13)], fill=SCULK[4])
    return im
ITEMS = ('inside_voice', 'quiet_please')
NAMES = {'entity.eternia.pindrop': 'Pindrop, the Big Quiet', 'entity.eternia.rib_cage': 'Rib Cage', 'item.eternia.inside_voice': 'Inside Voice', 'item.eternia.quiet_please': 'Quiet, Please'}
def goods():
    data = ASSETS.parents[1] / 'data/eternia'
    for name in ITEMS:
        icon(name).save(ASSETS / f'textures/item/mythical/{name}.png'); write(ASSETS / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'eternia:item/{name}'}})
        write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'eternia:item/mythical/{name}'}})
    def pool(item, low, high): return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, **({} if low == high == 1 else {'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]})}]}
    write(data / 'loot_table/entities/pindrop.json', {'type': 'minecraft:entity', 'pools': [pool('eternia:quiet_please', 1, 1), pool('eternia:inside_voice', 12, 20), pool('minecraft:bone_block', 24, 48), pool('minecraft:echo_shard', 6, 12), pool('minecraft:sculk', 16, 32)]})
    lang = ASSETS / 'lang/en_us.json'; words = json.loads(lang.read_text()); words.update(NAMES); lang.write_text(json.dumps(words, indent=2, ensure_ascii=False) + '\n')

def main():
    g.paint = paint; goods()
    for make in (pindrop, rib_cage):
        g.bones.clear(); g.by.clear(); g.boxes.clear(); draw(*make())
def draw(name, clips):
    out = ASSETS / 'textures/entity/mythical'; atlas, heat, used = g.sheets()
    tall = next(s for s in (64, 128, 256, 512, 1024) if s >= used + 1); atlas, heat = atlas.crop((0, 0, TEX, tall)), heat.crop((0, 0, TEX, tall)); shade = {c: i for i, c in enumerate(SOUL)}; a, h = atlas.load(), heat.load(); cold = atlas.copy(); k = cold.load()
    glows = [Image.new('RGBA', atlas.size) for _ in range(4)]; px = [x.load() for x in glows]
    for y in range(tall):                                     # the more racket it has heard, the more of it lights up
        for x in range(TEX):
            v, i = h[x, y], shade.get(a[x, y])
            if not v or i is None: continue
            k[x, y] = SOUL[max(0, i // 2)]
            for level, (least, turn) in enumerate(((140, -2), (100, -1), (60, 0), (1, 1))):
                if v >= least: px[level][x, y] = SOUL[max(0, min(6, i + turn))]
    for level, sheet in enumerate(glows if name == 'pindrop' else ()): sheet.save(out / f'{name}_glow_{level}.png')
    cold.save(out / f'{name}.png')
    (ASSETS / f'geo/mythical/{name}.geo.json').write_text(json.dumps({'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.eternia.{name}', 'texture_width': TEX, 'texture_height': tall}, 'bones': g.bones}]}, separators=(',', ':')) + '\n')
    (ASSETS / f'animations/mythical/{name}.animation.json').write_text(json.dumps({'format_version': '1.8.0', 'animations': clips}, separators=(',', ':')) + '\n')
    print(f'{name}: {len(g.bones)} bones, {len(g.boxes)} boxes, {len(clips)} moves, texture {TEX}x{tall} used to row {used}')

if __name__ == '__main__': main()
