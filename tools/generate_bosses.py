#!/usr/bin/env python3
"""Bosses: beasts infused with a lot of magikas. All art here is original.

Writes the model, texture, glow and animations of every boss, its loose parts, items, loot and names.
Run from anywhere: python3 tools/generate_bosses.py  (needs Pillow). The building tools (bone, box, bar, clip...) are
the ones in generate_mythical_beasts.py: one model pixel is one texture pixel is 1/16 block, +y is up, a boss faces -z.
"""
import json, math
from PIL import Image, ImageDraw
from creature_materials import material_detail
import generate_mythical_beasts as g
from generate_mythical_beasts import ASSETS, TEX, S, bar, bone, box, clip, ease, pairs, patch, pulse, ramp, smooth, tone, write

CRUST = ramp('3a0f1c 6b1c26 a3322c d0512f ec7a3d f9a95c ffd792')        # boiled coral
CREAM = ramp('6e4a3c 9c7055 c79a74 e3bf97 f4dcb8 fff0d6 fffaf0')
SOFT = ramp('6b2f45 94485c bd6a78 dc8f94 f0b3ad fbd3c8 ffeae0')          # the bit it does not want you to see
PLASTER = ramp('8d7a63 b19c80 cfbc9d e4d5b6 f1e6cb faf3e0 fffdf5')
TIMBER = ramp('23150f 3a2419 553625 704a32 8c6143 a87b58 c49a76')
SLATE = ramp('12242e 1c3a47 2a5463 3c7281 5794a0 80b6bd b4d8d9')
STONE = ramp('2d2f33 45484d 60646a 7c8187 9a9fa4 b8bdc0 d9dddd')
BRONZE = ramp('2c1a12 53301a 804d22 ae7430 d49d48 efc673 fff0b8')
PATINA = ramp('173330 235049 34736a 4c978a 70b8a8 9dd4c6 d0efe6')
CHINA = ramp('8794ad acb8cc ccd5e2 e2e8f0 f1f4f8 fbfcfd ffffff')
COBALT = ramp('101f4e 182f74 21439c 325fc4 5583dd 86aaee c0d6fa')
GILT = ramp('5a3510 8f5c18 c48a28 e8b844 fbdc78 fff0b0 fffbe4')
MAGIC = ramp('0c3b4a 0f6d78 19a5a6 34dccb 7ff5e0 c4fff0 f6fffc')         # magikas, leaking out
LAMP = ramp('8a4a10 c2761c eca032 ffc654 ffe08a fff1bf fffbe8')

# ---------------------------------------------------------------- painting
def paint(w, h, mat, face, info, seed):
    img, heat = Image.new('RGBA', (w, h)), Image.new('L', (w, h)); lift = {'up': .9, 'down': -1.4}.get(face, 0); side = lift == 0
    for j in range(h):
        for i in range(w):
            down = j / max(1, h - 1) if side else .4; chip = patch(i, j, seed); rim = 1.1 if j == 0 else -1 if j == h - 1 else .4 if i == 0 else -.4 if i == w - 1 else 0; hot = 0
            if mat == 'crust':
                v = 3.8 - 2.0 * down + lift + .45 * chip + .85*material_detail('chitin',i,j,w,h,seed) + rim * .7 + .5 * smooth(i * .5, j * .5, seed); c = tone(CRUST, v)
                if (i * 7 + j * 13 + seed * 5) % 23 == 0 and min(w, h) > 5: c = tone(CREAM, 3.6 - down)              # pale speckles
            elif mat == 'pincer':                             # coral at the wrist, cream at the biting edge
                t = {'north': 1, 'south': 0, 'east': 1 - i / max(1, w - 1), 'west': i / max(1, w - 1)}.get(face, j / max(1, h - 1)) if info.get('tip') else 0
                c = tone(CREAM, 3.4 + lift * .8 - down + .4 * chip) if t > .55 + .1 * chip else tone(CRUST, 3.6 - 1.4 * down + lift + .6 * chip + rim * .7)
            elif mat == 'cream': c = tone(CREAM, 4 - 1.5 * down + lift + .5 * chip + (-1.2 if j % 5 == 4 and side else 0))
            elif mat == 'soft': c = tone(SOFT, 4 - 1.6 * down + lift + .4 * chip + (-1.3 if (i if side and face in ('east', 'west') else j) % 6 == 5 else .3))
            elif mat == 'eye':
                x, y = abs(i - w / 2 + .5) / w, abs(j - h / 2 + .5) / h; c = (18, 16, 28, 255) if side and face != 'south' and x < .34 and y < .4 else tone(CREAM, 5 - down + lift)
                if side and face != 'south' and i in (w // 2, w // 2 + 1) and j == h // 2 - 1: c = (255, 255, 255, 255); hot = 255
            elif mat == 'lid': c = tone(CRUST, 2.6 + lift + .4 * chip - down)
            elif mat == 'plaster':
                v = 4.4 - 1.3 * down + lift + .5 * chip + .4 * smooth(i * .3, j * .3, 3); c = tone(PLASTER, v)
                if chip < -.8 and j > h * .55: c = tone(STONE, 3.5)                                                   # patches where the stone shows
            elif mat == 'timber':
                along = i if h >= w else j; v = 3 + lift - down * .6 + (-1 if along % 3 == 2 else .3) + .5 * chip + rim * .5; c = tone(TIMBER, v)
            elif mat == 'shingle':
                row = j // 4; col = (i + row % 2 * 3) // 6; v = 3.2 + ((col * 31 + row * 17 + seed) % 7 - 3) * .22 + (1.1 if j % 4 == 0 else -1.5 if j % 4 == 3 else 0) + (-1.1 if (i + row % 2 * 3) % 6 == 0 else 0) + lift * .3
                c = tone(SLATE, v)
                if (col * 13 + row * 29) % 17 == 0: c = tone(PATINA, 2.8 + chip)                                       # moss
            elif mat == 'stone':
                row = j // 5; off = i + row % 2 * 4; v = 3.3 + lift - down + ((off // 8 * 37 + row * 11) % 5 - 2) * .35 + .4 * chip; v += -1.8 if side and (j % 5 == 4 or off % 8 == 7) else 1 if side and j % 5 == 0 else 0; c = tone(STONE, v)
            elif mat == 'window':
                bars = i in (0, w - 1) or j in (0, h - 1) or i == w // 2 or j == h // 2
                if not side or bars: c = tone(TIMBER, 2.2 + lift)
                else: c = tone(LAMP, 5.6 - 5 * math.hypot(i / w - .5, j / h - .5) + .4 * chip); hot = 255
            elif mat == 'door':
                c = tone(PATINA, 2.9 + (-1.2 if i % 3 == 2 else 0) + .4 * chip + rim * .6)
                if (i, j) == (w - 3, h // 2): c = tone(GILT, 5)
            elif mat == 'brick': c = tone(CRUST, 2.4 + lift - .5 * down + (-1.3 if j % 3 == 2 or (i + j // 3 % 2 * 2) % 5 == 4 else .4 * chip))
            elif mat == 'soot': c = tone(TIMBER, .2 + .6 * chip)
            elif mat == 'leaf': c = tone(PATINA, 2.6 + 1.6 * chip + lift) if (i + j * 2) % 5 else tone(SOFT, 5)
            elif mat == 'bronze':
                v = 3.4 - 1.4 * down + lift + .35 * chip + .70*material_detail('metal',i,j,w,h,seed) + 1.6 * max(0, 1 - abs(i / max(1, w - 1) - .3) * 5) + rim * .6; run = smooth(i * .35, j * .12, 5) + chip * .3
                c = tone(PATINA, 2.4 + chip) if run > .62 and down > .15 else tone(BRONZE, v)
            elif mat == 'rune':                               # a band of letters nobody taught it
                k = (i + 1) % 5; letter = ('101010101', '111101100', '010111010', '110010011', '100111001')[(i // 5 * 2 + seed) % 5]; cell = k < 3 and 1 <= j <= 3 and letter[(j - 1) * 3 + k] == '1'
                if side and cell: c = tone(MAGIC, 4.4 + chip); hot = 255
                else: c = tone(BRONZE, 1.6 + lift + .4 * chip)
            elif mat == 'china':
                v = 4.5 - 2.2 * down + lift + .2 * chip + 1.4 * max(0, 1 - abs(i / max(1, w - 1) - .28) * 6); c = tone(CHINA, v)
                if info.get('art') and side:                  # painted waves, with a sun above
                    wave = h * .62 + 1.8 * S(i * .7) + .8 * S(i * 1.9 + 1); q = j - wave
                    if -.5 <= q < 1 or 2.5 <= q < 3.4 or q > 5 and (i + j) % 3 == 0: c = tone(COBALT, 3 - down)
                    d = math.hypot(i - w * .5, j - h * .28)
                    if d < 2.1 or 3 < d < 4.6 and round(math.degrees(math.atan2(j - h * .28, i - w * .5)) / 45) * 45 == round(math.degrees(math.atan2(j - h * .28, i - w * .5)) / 15) * 15: c = tone(COBALT, 3.4)
            elif mat == 'cobalt': c = tone(COBALT, 3 + lift - down + .3 * chip + rim)
            elif mat == 'gilt': c = tone(GILT, 3.6 + lift - down + .4 * chip + rim)
            elif mat == 'magic': c = tone(MAGIC, 3.2 + 1.4 * chip + lift + rim); hot = 255
            else: raise ValueError(mat)
            img.putpixel((i, j), c)
            if hot: heat.putpixel((i, j), hot)
    return img, heat
g.paint = paint

# ---------------------------------------------------------------- the three shells, sitting on y = at
def octagon(b, y0, y1, w, mat, at=(0, 0), **info):
    """A length of round wall: four crossed boxes. Each stands a hair taller than the next, so their tops do not flicker."""
    for k in range(4): d = w * .414; e = k * .06; box(b, [at[0] - w / 2, y0 - e, at[1] - d / 2], [w, y1 - y0 + 2 * e, d], mat, [0, 45 * k, 0], [at[0], 0, at[1]], faces=('east', 'west', 'up', 'down'), **info)
def barnacles(b, *spots):
    for i, (x, y, z, s) in enumerate(spots):
        box(b, [x - s / 2, y - s / 2, z - s / 2], [s, s, s], 'cream', [20 * i, 35 * i, 15]); box(b, [x - s / 4, y - s / 4, z - s / 2 - .8], [s / 2, s / 2, s + 1.6], 'magic', [20 * i, 35 * i, 15], [x, y, z])
def cottage(b, y, z):
    box(b, [-20, y, z - 17], [40, 6, 34], 'stone'); box(b, [-18, y + 6, z - 15], [36, 21, 30], 'plaster')
    for x in (-19, 15.5):
        for q in (z - 16, z + 12.5): box(b, [x, y + 5.8, q], [3.5, 21.4, 3.5], 'timber')
    for q in (z - 15.6, z + 13.4): box(b, [-18, y + 24.4, q], [36, 3, 2.2], 'timber'); box(b, [-18, y + 14.4, q + .2], [36, 2, 1.8], 'timber')
    for x in (-18.6, 16.6): box(b, [x, y + 24.4, z - 14], [2, 3, 28], 'timber'); box(b, [x + .2, y + 14.4, z - 14], [1.6, 2, 28], 'timber')
    for x in (-13, 4): box(b, [x, y + 12, z - 16.3], [9, 10, 2], 'window'); box(b, [x - 1, y + 9.6, z - 18.6], [11, 3, 3.6], 'timber'); box(b, [x - .5, y + 11.4, z - 18.2], [10, 2.4, 2.8], 'leaf')
    for x in (-19.2, 17.2): box(b, [x, y + 12, z - 5], [2, 10, 10], 'window')
    box(b, [-6, y + 6, z + 14.4], [12, 17, 1.6], 'door'); box(b, [-7.5, y + 22.6, z + 13.6], [15, 2.4, 3.4], 'timber'); box(b, [-8, y + 3.4, z + 15], [16, 3, 6], 'stone')
    for k in range(6): box(b, [-17 + k * 3, y + 27 + k * 3, z - 14.6], [34 - k * 6, 3, 29.2], 'plaster')        # the gable
    box(b, [-4, y + 30, z - 15.4], [8, 7, 1.6], 'window')
    for m in (1, -1): box(b, [-2 if m > 0 else -28, y + 45.5, z - 19], [30, 3.4, 38], 'shingle', [0, 0, 45 * m], [0, y + 47, z])
    box(b, [-2.6, y + 45.4, z - 19.6], [5.2, 4, 39.2], 'timber')
    box(b, [8, y + 34, z + 3], [9, 22, 9], 'brick'); box(b, [6.8, y + 55, z + 1.8], [11.4, 3, 11.4], 'stone'); box(b, [9.5, y + 57.4, z + 4.5], [6, 1, 6], 'soot')
    bar(b, (0, y + 48, z - 14), (0, y + 59, z - 14), 1.4, 1.4, 'timber'); box(b, [-.6, y + 57, z - 19], [1.2, 3.6, 8], 'gilt'); box(b, [-.5, y + 56, z - 11.6], [1, 5.6, 2.6], 'gilt')      # a weathervane shaped like a fish
    barnacles(b, (-20.5, y + 9, z + 4, 5), (-20, y + 4, z - 8, 4), (20.5, y + 5, z + 8, 5), (12, y + 5, z - 17.5, 4))
def bell(b, y, z):
    for y0, y1, w in ((0, 4, 45), (4, 10, 40), (10, 17, 36.5), (22, 29, 32), (29, 34, 28), (34, 38, 21)): octagon(b, y + y0, y + y1, w, 'bronze', (0, z))
    octagon(b, y + 17, y + 22, 36, 'rune', (0, z)); octagon(b, y + 9.4, y + 10.6, 38.6, 'gilt', (0, z)); octagon(b, y + 28.4, y + 29.6, 31, 'gilt', (0, z))
    octagon(b, y + 38, y + 41, 12, 'bronze', (0, z))
    for m in (1, -1): bar(b, (6 * m, y + 40, z), (6 * m, y + 48, z), 4, 4, 'bronze', 1)
    bar(b, (-7, y + 49, z), (7, y + 49, z), 4, 4, 'bronze', 1); box(b, [-1.6, y + 46, z - 1.6], [3.2, 14, 3.2], 'timber', [0, 0, 24], [0, y + 49, z])
    barnacles(b, (17, y + 6, z - 13, 5), (-19, y + 8, z - 6, 6), (-14, y + 14, z - 13, 4), (4, y + 3, z + 21, 5))
def teapot(b, y, z):
    octagon(b, y, y + 3, 25, 'cobalt', (0, z))
    for y0, y1, w, art in ((3, 7, 32, 0), (7, 12, 39, 0), (12, 28, 43, 1), (28, 33, 38, 0), (33, 36, 30, 0)): octagon(b, y + y0, y + y1, w, 'china', (0, z), **({'art': 1} if art else {}))
    octagon(b, y + 35.6, y + 37.4, 27, 'gilt', (0, z)); octagon(b, y + 37, y + 41, 23, 'china', (0, z)); octagon(b, y + 41, y + 44, 15, 'china', (0, z)); octagon(b, y + 44, y + 46, 6, 'gilt', (0, z)); octagon(b, y + 46, y + 51, 9, 'cobalt', (0, z))
    for p, q, w in (((0, y + 14, z - 17), (0, y + 20, z - 28), 11), ((0, y + 20, z - 28), (0, y + 31, z - 33), 8.5), ((0, y + 31, z - 33), (0, y + 36, z - 38), 7)): bar(b, p, q, w, w, 'china', 1.5)
    bar(b, (0, y + 35.4, z - 37.4), (0, y + 37, z - 39), 8.6, 8.6, 'gilt', .6)
    for p, q in (((0, y + 31, z + 18), (0, y + 33, z + 29)), ((0, y + 33, z + 29), (0, y + 22, z + 34)), ((0, y + 22, z + 34), (0, y + 12, z + 27)), ((0, y + 12, z + 27), (0, y + 9, z + 18))): bar(b, p, q, 5, 6, 'cobalt', 1.6)
    barnacles(b, (19, y + 10, z - 8, 5), (-18, y + 8, z - 10, 5), (-20, y + 26, z + 5, 4))
SHELLS = {'cottage': cottage, 'bell': bell, 'teapot': teapot}
NONE = [.001] * 3
def showing(worn, tail=False):
    """A still pose that leaves only one shell to be seen. Without one, the soft tail shows."""
    out = {(k, 'scale'): (lambda v: lambda t: v)([1] * 3 if k == worn else NONE) for k in SHELLS}
    if tail: out[('tail1', 'scale')] = lambda t: NONE if worn else [1] * 3
    return clip(1, True, out)

# ---------------------------------------------------------------- Rentfree, the House Hunter
LEGS = {'front': (-6, -13), 'mid': (3, 2), 'back': (11, 17)}                 # z at the hip and at the foot
def rentfree():
    bone('root', None, (0, 0, 0)); bone('body', 'root', (0, 18, 2)); bone('shell', 'body', (0, 24, 8))
    for k in SHELLS: bone(k, 'shell', (0, 24, 8))
    bone('tail1', 'body', (0, 20, 14)); bone('tail2', 'tail1', (0, 24, 27)); bone('tail3', 'tail2', (0, 32, 33))
    pairs('{s}eye', 'body', (7, 25, -15)); pairs('{s}feeler', 'body', (4, 23, -19)); bone('mouth', 'body', (0, 15, -19))
    for leg, (z, _) in LEGS.items(): pairs('{s}' + leg + 'leg', 'body', (15, 18, z)); pairs('{s}' + leg + 'shin', '{s}' + leg + 'leg', (31, 27, z * 1.4))
    pairs('{s}arm', 'body', (14, 17, -13)); pairs('{s}claw', '{s}arm', (25, 19, -25)); pairs('{s}thumb', '{s}claw', (25, 22, -36))
    # A broad carapace, wider in front, with a pale underside.
    box('body', [-18, 13, -17], [36, 11, 22], 'crust'); box('body', [-15, 12, -20], [30, 11, 28], 'crust'); box('body', [-14, 21, -15], [28, 5, 22], 'crust'); box('body', [-12, 10, 2], [24, 12, 14], 'crust')
    box('body', [-13, 9, -17], [26, 5, 28], 'cream')
    for m in (1, -1):
        for x, z, a in ((17, -14, 20), (18.4, -8, 5), (18, -2, -8)): box('body', [x * m - 2, 17, z - 2.5], [4, 4, 5], 'cream', [0, 0, 45])
        box('body', [9 * m - 3, 25, -13], [6, 2.4, 6], 'crust', [0, 20 * m, 0])
    for s, m in (('left', 1), ('right', -1)):
        bar(f'{s}eye', (7 * m, 24, -15), (8.5 * m, 37, -18), 3.4, 3.4, 'crust', .6); box(f'{s}eye', [8.5 * m - 4, 36, -22], [8, 8, 8], 'eye'); box(f'{s}eye', [8.5 * m - 4.5, 43, -22.6], [9, 2.4, 9], 'lid', [6, 0, -7 * m])
        bar(f'{s}feeler', (4 * m, 22, -19), (9 * m, 32, -33), 1.6, 1.6, 'crust', .4); bar(f'{s}feeler', (9 * m, 32, -33), (15 * m, 35, -46), 1.1, 1.1, 'cream', .3)
        for k in (0, 1): bar('mouth', ((2 + 3 * k) * m, 17, -19), ((1.6 + 3.4 * k) * m, 9, -23), 3, 3, 'cream' if k else 'crust', .5)
        for leg, (z, f) in LEGS.items():
            hip, knee, foot = (14 * m, 17, z), (31 * m, 27, z * 1.4), (41 * m, .5, f * 1.5)
            bar(f'{s}{leg}leg', hip, knee, 7, 8, 'crust', 1.5); mid = tuple(knee[k] + (foot[k] - knee[k]) * .5 for k in range(3))
            bar(f'{s}{leg}shin', knee, mid, 6, 7, 'crust', 1); bar(f'{s}{leg}shin', mid, foot, 4, 4.4, 'cream', .4)
        # One claw is for shaking hands. The other one is not.
        big = 1.45 if s == 'right' else 1; bar(f'{s}arm', (14 * m, 17, -12), (25 * m, 19, -25), 8 + big, 8 + big, 'crust', 2)
        w, l = 13 * big, 17 * big; x, y, z = 25 * m, 19, -25
        box(f'{s}claw', [x - w / 2, y - w * .52, z - l], [w, w * 1.04, l + 2], 'crust'); box(f'{s}claw', [x - w * .62, y - w * .38, z - l + 2], [w * 1.24, w * .76, l - 4], 'crust'); box(f'{s}claw', [x - w * .38, y - w * .62, z - l + 2], [w * .76, w * 1.24, l - 4], 'crust')
        box(f'{s}claw', [x - w * .36, y - w * .5, z - l - 13 * big], [w * .72, w * .4, 14 * big], 'pincer', tip=1)
        for k in range(3): box(f'{s}claw', [x - 1.3, y - w * .13, z - l - (3 + 3.6 * k) * big], [2.6, 2.4, 2.4], 'cream', [45, 0, 0])
        by = g.by[f'{s}thumb']; by['pivot'] = [x, y + w * .3, z - l + 1]
        box(f'{s}thumb', [x - w * .33, y + w * .08, z - l - 11.5 * big], [w * .66, w * .42, 13 * big], 'pincer', [-9, 0, 0], by['pivot'], tip=1); box(f'{s}thumb', [x - w * .22, y + w * .36, z - l - 7 * big], [w * .44, w * .22, 8 * big], 'crust', [-9, 0, 0], by['pivot'])
        for q in range(2 if big > 1 else 1): box(f'{s}claw', [x + (w * .5 * m) - 2, y + 1 - 6 * q, z - 7 - 6 * q], [4, 4, 4], 'magic', [30, 45, 20])
    # The soft part it hides in houses.
    for part, p, q, w in (('tail1', (0, 19, 13), (0, 24, 27), 20), ('tail2', (0, 24, 27), (0, 33, 34), 16), ('tail3', (0, 33, 34), (0, 40, 29), 11)): bar(part, p, q, w, w * .8, 'soft', 1.6); bar(part, p, q, w * .74, w * .98, 'soft', 1.2)
    box('tail3', [-4, 38, 24], [8, 4, 6], 'soft', [-30, 0, 0])
    for k, build in SHELLS.items(): build(k, 24, 9)
    return 'rentfree', rentfree_moves()

def rentfree_moves():
    R, P, Z = 'rotation', 'position', 'scale'; A = {}; hold = lambda t, a, b, c, d: ease(t, a, b) * (1 - ease(t, c, d))
    sides = (('left', 1), ('right', -1))
    A['wear_none'] = showing(None, True)
    for k in SHELLS: A['wear_' + k] = showing(k, True)
    def alive(w, k=1): return {('{s}eye', R): lambda t: [4 * S(w * t), 0, 5 * S(w * t + 1)], ('{s}feeler', R): lambda t: [9 * S(w * t * 2 + .6), 0, 4 * S(w * t)], ('mouth', R): lambda t: [7 * abs(S(w * t * 2)), 0, 0]}
    def lean(v): return {('shell', R): lambda t: [-6, 0, 0]} if v is None else {('shell', R): v}
    w = math.tau / 3
    A['idle'] = clip(3, True, {**alive(w), **lean(lambda t: [-6 + 1.2 * S(w * t), 0, 0]), ('body', P): lambda t: [0, .7 * S(w * t), 0], ('leftclaw', R): lambda t: [5 * S(w * t), 0, 0], ('rightclaw', R): lambda t: [4 * S(w * t + 1), 0, 0], ('{s}thumb', R): lambda t: [-10 * max(0, S(2 * w * t)), 0, 0]})
    def gait(length, reach, lift, sideways):
        w = math.tau / length; ch = {**alive(w), **lean(lambda t: [-6, 0, 3 * S(w * t)]), ('body', P): lambda t: [0, 1.2 * abs(S(w * t)), 0], ('body', R): lambda t: [0, 0, 2 * S(w * t)]}
        for s, m in sides:
            for n, leg in enumerate(LEGS):
                o = (n % 2) * math.pi + (0 if m > 0 else math.pi)
                ch[(f'{s}{leg}leg', R)] = (lambda o, m: lambda t: [0, 0 if sideways else -m * reach * S(w * t + o), m * (lift * max(0, math.cos(w * t + o)) + (reach * .5 * S(w * t + o) * m if sideways else 0))])(o, m)
                ch[(f'{s}{leg}shin', R)] = (lambda o, m: lambda t: [0, 0, m * lift * .7 * max(0, math.cos(w * t + o))])(o, m)
        return ch
    A['walk'] = clip(.8, True, gait(.8, 20, 16, False)); A['scuttle'] = clip(.4, True, {**gait(.4, 34, 24, True), ('{s}arm', R): lambda t: [0, 0, 16], ('{s}thumb', R): lambda t: [-34, 0, 0]})
    def act(length, extra): return clip(length, False, {**alive(math.tau / 2), **lean(lambda t: [-6, 0, 0]), **extra})
    A['pinch'] = act(1.2, {('rightarm', R): lambda t: [-10 * pulse(t, 0, .4, .6), 34 * pulse(t, 0, .4, .6) - 22 * pulse(t, .45, .65, 1.2), 0], ('rightclaw', P): lambda t: [0, 0, -9 * pulse(t, .45, .62, 1.1)], ('rightthumb', R): lambda t: [-46 * pulse(t, .1, .5, .64), 0, 0], ('body', R): lambda t: [0, 14 * pulse(t, 0, .4, .6) - 14 * pulse(t, .45, .65, 1.2), 0], ('leftarm', R): lambda t: [0, -14 * pulse(t, 0, .4, 1.1), 0]})   # .6
    A['slam'] = act(1.6, {('body', R): lambda t: [16 * pulse(t, 0, .75, .95) - 7 * pulse(t, .85, 1, 1.5), 0, 0], ('body', P): lambda t: [0, 5 * pulse(t, 0, .75, .95) - 3 * pulse(t, .85, 1, 1.5), 4 * pulse(t, 0, .75, .95)], ('{s}arm', R): lambda t: [76 * pulse(t, 0, .72, .95) - 16 * pulse(t, .85, .95, 1.5), 0, 0], ('{s}thumb', R): lambda t: [-34 * pulse(t, .1, .6, .95), 0, 0], ('{s}eye', R): lambda t: [-14 * pulse(t, 0, .7, 1), 0, 0]})   # .9
    A['point'] = act(.9, {('body', R): lambda t: [0, 0, 5 * ease(t, 0, .3)], ('body', P): lambda t: [0, -4 * ease(t, 0, .3), 0], ('{s}arm', R): lambda t: [0, 0, 16 * ease(t, 0, .4)], ('{s}thumb', R): lambda t: [-34 * abs(S(t * 9)), 0, 0]})
    # Tucked in: legs, claws and eyes all go under the house, which stands on the ground and does its own thing.
    q = lambda t: ease(t, 0, .35)
    tuck = {('body', P): lambda t: [0, -22 * q(t), 0], ('{s}eye', Z): lambda t: [1 - .97 * q(t)] * 3, ('{s}feeler', Z): lambda t: [1 - .97 * q(t)] * 3, ('{s}arm', Z): lambda t: [1 - .55 * q(t)] * 3, ('{s}arm', R): lambda t: [0, -62 * q(t), 0], ('{s}claw', R): lambda t: [0, -50 * q(t), 0], ('shell', R): lambda t: [-6 * (1 - q(t)), 0, 0], ('shell', P): lambda t: [0, -2 * q(t), -5 * q(t)],
            **{('{s}' + leg + 'leg', Z): lambda t: [1 - .75 * q(t)] * 3 for leg in LEGS}}
    A['tuck_cottage'] = act(4.5, {**tuck, ('cottage', Z): lambda t: [1 - .05 * abs(S(t * 7)) * hold(t, .8, 1, 3.8, 4.2), 1 + .09 * abs(S(t * 7)) * hold(t, .8, 1, 3.8, 4.2), 1 - .05 * abs(S(t * 7)) * hold(t, .8, 1, 3.8, 4.2)]})
    A['tuck_bell'] = act(4.5, {**tuck, ('bell', R): lambda t: [0, 0, 15 * S((t - .8) * math.tau / 1.0) * hold(t, .6, .9, 3.6, 4.2)]})
    A['tuck_teapot'] = act(4.5, {**tuck, ('teapot', R): lambda t: [-17 * hold(t, .9, 1.3, 3.5, 4), 0, 1.5 * S(t * 34) * hold(t, .5, .8, 3.6, 4)]})
    d = lambda t: hold(t, .1, .4, 2.6, 3)
    A['evicted'] = act(3, {('body', P): lambda t: [0, 9 * pulse(t, 0, .2, .5) - 9 * d(t), 0], ('body', R): lambda t: [0, 3 * S(t * 22) * d(t), 0], ('{s}arm', R): lambda t: [34 * d(t), -30 * d(t), 0], ('{s}eye', R): lambda t: [0, 0, -20 * S(t * 9) * d(t)], ('tail1', R): lambda t: [0, 12 * S(t * 14) * d(t), 0], **{('{s}' + leg + 'leg', R): lambda t: [0, 0, 18 * d(t)] for leg in LEGS}})
    A['movein'] = act(1.5, {**{k: (lambda f: lambda t: f(1.2 * hold(t, 0, .3, 1, 1.5)))(f) for k, f in tuck.items() if k[0] != 'shell'}, ('body', R): lambda t: [0, 360 * ease(t, .1, 1), 0], ('body', P): lambda t: [0, -20 * hold(t, 0, .3, .9, 1.4), 0]})
    A['arrive'] = act(2, {('root', P): lambda t: [0, -70 * (1 - ease(t, 0, 1.1)), 0], ('root', R): lambda t: [0, 0, 5 * S(t * 20) * (1 - ease(t, .8, 1.2))], ('{s}arm', R): lambda t: [54 * hold(t, 1.1, 1.4, 1.6, 2), 0, 0], ('{s}thumb', R): lambda t: [-40 * abs(S(t * 12)) * hold(t, 1.1, 1.3, 1.7, 2), 0, 0]})
    e = lambda t: ease(t, .5, 1.2)
    A['death'] = act(3, {('body', P): lambda t: [0, 14 * pulse(t, 0, .35, .8) + 6 * e(t), 0], ('body', R): lambda t: [0, 0, 180 * ease(t, .1, .8)], ('{s}arm', R): lambda t: [30 * e(t), -40 * e(t), 0], **{('{s}' + leg + 'leg', R): lambda t: [0, 0, 34 * e(t) + 7 * S(t * 16) * hold(t, .8, 1, 1.8, 2.4)] for leg in LEGS}, **{('{s}' + leg + 'shin', R): lambda t: [0, 0, -70 * e(t)] for leg in LEGS}, ('root', Z): lambda t: [max(.02, 1 - ease(t, 2.6, 3))] * 3})
    return A

def vacancy():
    """An empty house: what the crab moves into next, and what the Mobile Home item puts round a player."""
    bone('root', None, (0, 0, 0))
    for k in SHELLS: bone(k, 'root', (0, 0, 0)); SHELLS[k](k, 0, 0)
    out = {k: showing(k) for k in SHELLS}
    return 'vacancy', out

# ---------------------------------------------------------------- items, loot, names
def icon():
    """Mobile Home: a cottage on crab legs."""
    im = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(im)
    d.rectangle([4, 7, 11, 11], fill=PLASTER[4], outline=TIMBER[1]); d.polygon([(7, 1), (8, 1), (14, 7), (1, 7)], fill=SLATE[3], outline=SLATE[0]); d.line([(7, 2), (3, 6)], fill=SLATE[5]); d.rectangle([11, 1, 12, 4], fill=CRUST[2]); d.point((11, 1), fill=CRUST[4])
    d.rectangle([6, 8, 7, 9], fill=LAMP[4]); d.rectangle([9, 8, 10, 11], fill=PATINA[2]); d.line([(4, 12), (11, 12)], fill=STONE[2])
    d.line([(4, 13), (2, 12), (0, 15)], fill=CRUST[3]); d.line([(11, 13), (13, 12), (15, 15)], fill=CRUST[3]); d.line([(6, 13), (4, 15)], fill=CRUST[4]); d.line([(9, 13), (11, 15)], fill=CRUST[4]); d.point([(7, 13), (8, 13)], fill=CRUST[2])
    return im
NAMES = {'entity.eternia.rentfree': 'Rentfree, the House Hunter', 'entity.eternia.vacancy': 'Empty Home', 'item.eternia.mobile_home': 'Mobile Home'}
def goods():
    data = ASSETS.parents[1] / 'data'; (ASSETS / 'textures/item/boss').mkdir(parents=True, exist_ok=True); icon().save(ASSETS / 'textures/item/boss/mobile_home.png')
    write(ASSETS / 'items/mobile_home.json', {'model': {'type': 'minecraft:model', 'model': 'eternia:item/mobile_home'}}); write(ASSETS / 'models/item/mobile_home.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'eternia:item/boss/mobile_home'}})
    def pool(item, low, high): return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, **({} if low == high == 1 else {'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]})}]}
    write(data / 'eternia/loot_table/entities/rentfree.json', {'type': 'minecraft:entity', 'pools': [pool('eternia:mobile_home', 1, 1), pool('minecraft:iron_ingot', 10, 16), pool('minecraft:gold_ingot', 6, 10), pool('minecraft:diamond', 2, 4), pool('minecraft:nautilus_shell', 1, 2)]})
    lang = ASSETS / 'lang/en_us.json'; words = json.loads(lang.read_text()); words.update(NAMES); lang.write_text(json.dumps(words, indent=2, ensure_ascii=False) + '\n')

def main():
    goods(); out = ASSETS / 'textures/entity/boss'; geos = ASSETS / 'geo/boss'; moves = ASSETS / 'animations/boss'
    for d in (out, geos, moves): d.mkdir(parents=True, exist_ok=True)
    for make in (rentfree, vacancy):
        g.bones.clear(); g.by.clear(); g.boxes.clear(); name, clips = make(); atlas, heat, used = g.sheets()
        tall = next(s for s in (64, 128, 256, 512, 1024) if s >= used + 1); atlas, heat = atlas.crop((0, 0, TEX, tall)), heat.crop((0, 0, TEX, tall)); atlas.save(out / f'{name}.png')
        glow = Image.new('RGBA', atlas.size); glow.paste(atlas, mask=heat); glow.save(out / f'{name}_glow.png')
        (geos / f'{name}.geo.json').write_text(json.dumps({'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.eternia.{name}', 'texture_width': TEX, 'texture_height': tall}, 'bones': g.bones}]}, separators=(',', ':')) + '\n')
        (moves / f'{name}.animation.json').write_text(json.dumps({'format_version': '1.8.0', 'animations': clips}, separators=(',', ':')) + '\n')
        print(f'{name}: {len(g.bones)} bones, {len(g.boxes)} boxes, {len(clips)} moves, texture {TEX}x{tall} used to row {used}')

if __name__ == '__main__': main()

