#!/usr/bin/env python3
"""Mythical beasts: one-of-a-kind creatures with absurd amounts of energy. All art here is original.

Writes, for every beast in BEASTS, a model, a texture, four glow textures (how full of energy it is, 0 to 3) and its
animations. Also the beasts' items, recipe, loot and names. Run from anywhere: python3 tools/generate_mythical_beasts.py  (needs Pillow)

One model pixel is one texture pixel is 1/16 block, so a beast has the same pixel size as the blocks it stands on.
Directions: +y up, the beast faces -z, +x is its left. Bone names are the contract with eternia.mythical: anything named
"hoard..." is crystal (its weak spot), the rest follow eternia.combat.Anatomy.
"""
import json, math
from pathlib import Path
from PIL import Image, ImageDraw

ASSETS = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/eternia'
TEX = 1024
FACES = ('north', 'east', 'south', 'west', 'up', 'down')

# ---------------------------------------------------------------- colours, dark to light
def ramp(line): return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for h in line.split()]
HIDE = ramp('0e0a14 1b1523 2a2033 3a2c43 4e3b55 685070 8a6d8a')         # soot black, leaning plum
SLAB = ramp('150f1a 281c2b 3f2d3b 5a4049 78575a 9c756a c49c7e')         # stone plates, warmer where the light lands
GOLD = ramp('3a1c10 6e3a12 a8641a d8962a f4c447 fde58a fffbe2')
ROSE = ramp('24121c 47222e 6e3a42 97585a bd7f76 dfac98 f9dcc6')
VIOLET = ramp('220a3e 45178a 6d2bc4 9450ec b983ff dbb8ff fbf1ff')
SKIN = ramp('1d0f1e 351a30 55293f 7a3d4c 9f5654 c47a62 e3a878')         # wing skin: plum at the arm, amber at the rim
BONE = ramp('5a3f22 8f6a30 c49a45 ecca74 fff2bd')
COAT = ramp('0a0c14 141a29 212a3f 313e58 485770 687990 97a6b6')          # storm cloud, nearly black
STONE = ramp('15171d 272b35 3d434f 575f6b 788089 a0a6ab d2d5d3')
HORN = ramp('2b2320 4a3d35 6e5d4f 968270 bca990 dccdb4 f5ecd8')
SPARK = ramp('0b1c4a 143a8f 1f5fd6 3f8cff 78b8ff b9deff f4fbff')
# Lightning changes colour with its heat (docs/EFFECT_RULES.md): purple, blue, yellow, white. One set per glow level.
HEATED = [ramp('1d0f4a 3a1f8f 5c38d6 8a5cff ac8bff d3c0ff f8f4ff'), SPARK, ramp('4a2c08 8f5a10 d6951a ffd92e ffe873 fff3b5 fffdf0'), ramp('2b3a5a 5f769c a3b8d6 dbe6f7 eef3ff f8faff ffffff')]

def patch(i, j, seed):
    """-1..1 in ragged clusters of a few pixels, so tone changes read as chipped stone and not as noise."""
    def cell(a, b, k): return ((a * 73856093 ^ b * 19349663 ^ (seed + k) * 83492791) >> 5) % 101 / 50 - 1
    return .65 * cell((i + j // 2) // 4, (j + (i // 2) % 2) // 3, 1) + .35 * cell(i // 2, j // 2, 2)
def smooth(x, y, seed):
    """-1..1, slowly rolling."""
    return (math.sin(x * .9 + seed) + math.sin(y * 1.3 + seed * 2.1 + math.sin(x * .7) * 1.5) + math.sin((x + y) * .6 + seed * .7)) / 3
def tone(r, v): return r[max(0, min(len(r) - 1, round(v)))]

# ---------------------------------------------------------------- building
bones, by, boxes = [], {}, []
def bone(name, parent, pivot):
    b = {'name': name, 'pivot': list(pivot)}
    if parent: b['parent'] = parent
    bones.append(b); by[name] = b
def pairs(name, parent, pivot):
    """The same joint on both sides. {s} becomes left or right."""
    for s, m in (('left', 1), ('right', -1)): bone(name.format(s=s), parent.format(s=s), [pivot[0] * m, *pivot[1:]])
def box(b, o, s, mat, rot=(0, 0, 0), piv=None, faces=FACES, **info):
    c = {'origin': [round(v, 2) for v in o], 'size': [round(v, 2) for v in s]}
    if any(rot): c.update(rotation=[round(v, 2) for v in rot], pivot=[round(v, 2) for v in piv or [o[i] + s[i] / 2 for i in range(3)]])
    by[b].setdefault('cubes', []).append(c); boxes.append((c, mat, faces, info))
def bar(b, p, q, w, h, mat, extra=0, **info):
    """A box running from point p to point q."""
    d = [q[i] - p[i] for i in range(3)]; l = math.dist(p, q)
    box(b, [p[0] - w / 2, p[1] - h / 2, p[2] - l - extra], [w, h, l + 2 * extra], mat, [math.degrees(math.asin(-d[1] / l)), math.degrees(math.atan2(-d[0], -d[2])), 0], p, **info)
def flank(b, p, q, w, h, mat='hide', extra=3):
    """A rounded length of body: three crossing boxes, so no corner is square."""
    bar(b, p, q, w * .62, h, mat, extra); bar(b, p, q, w, h * .58, mat, extra - .4); bar(b, p, q, w * .84, h * .82, mat, extra - .2)
def crystal(b, p, d, length, w, kind, roll=0):
    """A six-sided shard growing from p along d: two crossed prisms, a shoulder and a point."""
    l = math.hypot(*d); dx, dy, dz = (v / l for v in d)
    aim = [-math.degrees(math.asin(max(-1, min(1, dz)))), math.degrees(math.atan2(-dy, dx))]
    for k, (width, start, end, turn) in enumerate(((w, 0, .8, 0), (w * .86, 0, .87, 45), (w * .56, .8, 1, 20))):
        box(b, [p[0] + start * length, p[1] - width / 2, p[2] - width / 2], [(end - start) * length, width, width], kind,
            [roll + turn, *aim], p, faces=('north', 'east', 'south', 'up', 'down'), start=start, end=end)
def cluster(b, p, d, size, kinds, spread=.5, seed=0):
    """One tall shard with smaller ones leaning away from it. kinds: tallest first."""
    n = len(kinds); side = [d[1], -d[0], .0001]; l = math.hypot(*side); side = [v / l for v in side]
    up = [d[1] * side[2] - d[2] * side[1], d[2] * side[0] - d[0] * side[2], d[0] * side[1] - d[1] * side[0]]
    for i, kind in enumerate(kinds):
        a = seed + i * 2.4; f = 0 if i == 0 else spread * (1 + .25 * (i % 2)); reach = size * (.17 if i else 0)
        out = [math.cos(a) * side[k] + math.sin(a) * up[k] for k in range(3)]
        length = size * (1 if i == 0 else .72 - .07 * i + .1 * math.sin(seed + i * 5))
        crystal(b, [p[k] + out[k] * reach - d[k] * size * .1 for k in range(3)], [d[k] + out[k] * f for k in range(3)], length, max(2, size * (.3 if i == 0 else .24)), kind, seed * 40 + i * 31)
def both(fn, b, p, d, *a, **k):
    """Calls crystal or cluster on both sides."""
    fn(b.format(s='left'), p, d, *a, **k); fn(b.format(s='right'), [-p[0], *p[1:]], [-d[0], *d[1:]], *a, **k)
def limb(b, p, q, w, d, mat='hide', extra=2):
    for s, m in (('left', 1), ('right', -1)):
        a, c = [p[0] * m, *p[1:]], [q[0] * m, *q[1:]]
        bar(b.format(s=s), a, c, w, d, mat, extra); bar(b.format(s=s), a, c, w * .78, d * 1.2, mat, extra - .5)
def slab(b, o, s, rot=(0, 0, 0), **k):
    for m in (1, -1): box(b.format(s='left' if m > 0 else 'right'), [o[0] if m > 0 else -o[0] - s[0], *o[1:]], s, 'slab', [rot[0], rot[1] * m, rot[2] * m], **k)

# ---------------------------------------------------------------- Aurelith, the Living Hoard
WING = dict(arm=(24, 82, -30), elbow=(82, 82, -30), wrist=(146, 82, -30))
NECK = [(0, 68, -56), (0, 83, -72), (0, 94, -90), (0, 97, -108), (0, 92, -124)]
TAIL = [(0, 52, 56), (0, 44, 80), (0, 34, 106), (0, 25, 134), (0, 20, 162), (0, 20, 190), (0, 26, 216)]

def aurelith():
    bone('root', None, (0, 0, 0)); bone('body', 'root', (0, 56, 0)); bone('chest', 'body', (0, 60, -22)); bone('hips', 'body', (0, 54, 26))
    for i in range(4): bone(f'neck{i + 1}', f'neck{i}' if i else 'chest', NECK[i])
    bone('head', 'neck4', NECK[4]); bone('lowerjaw', 'head', (0, 86, -134))
    for i in range(6): bone(f'tail{i + 1}', f'tail{i}' if i else 'hips', TAIL[i])
    pairs('{s}frontleg', 'chest', (24, 60, -44)); pairs('{s}frontfore', '{s}frontleg', (33, 34, -34)); pairs('{s}frontfoot', '{s}frontfore', (35, 9, -48))
    pairs('{s}backleg', 'hips', (18, 52, 40)); pairs('{s}backfore', '{s}backleg', (25, 30, 26)); pairs('{s}backfoot', '{s}backfore', (26, 11, 48))
    pairs('{s}wing', 'chest', WING['arm']); pairs('{s}wingfore', '{s}wing', WING['elbow']); pairs('{s}wingtip', '{s}wingfore', WING['wrist'])
    # Crystal bones: hit one of these and you are breaking into its hoard.
    bone('hoardheart', 'chest', (0, 82, -14)); bone('hoardchest', 'chest', (0, 80, -40)); bone('hoardbody', 'body', (0, 74, 10)); bone('hoardhips', 'hips', (0, 68, 44))
    bone('hoardneck', 'neck2', (0, 98, -86)); bone('hoardcrown', 'head', (0, 104, -134))
    for i in (2, 4, 6): bone(f'hoardtail{i}', f'tail{i}', TAIL[i - 1])
    pairs('hoard{s}arm', '{s}frontleg', (36, 52, -40)); pairs('hoard{s}fore', '{s}frontfore', (38, 26, -40)); pairs('hoard{s}thigh', '{s}backleg', (28, 46, 34)); pairs('hoard{s}wrist', '{s}wingtip', WING['wrist'])

    # Trunk: a deep, hunched chest tapering to lean hips, plated along the back.
    flank('chest', (0, 60, -16), (0, 64, -58), 54, 50); flank('body', (0, 56, 28), (0, 59, -20), 46, 42); flank('hips', (0, 52, 58), (0, 55, 24), 40, 36)
    box('chest', [-15, 34, -56], [30, 10, 42], 'belly', [-4, 0, 0]); box('body', [-13, 33, -18], [26, 8, 46], 'belly', [3, 0, 0]); box('hips', [-10, 33, 24], [20, 7, 32], 'belly', [-3, 0, 0])
    box('chest', [-11, 44, -68], [22, 26, 12], 'belly', [22, 0, 0])
    for i, (b, z, y, w) in enumerate((('chest', -56, 84, 20), ('chest', -42, 85, 24), ('body', -4, 77, 23), ('body', 11, 76, 21), ('hips', 26, 72, 19), ('hips', 41, 69, 16))):
        slab(b, [-1, y - 5, z], [w, 6, 17], [6, 0, -24 - i % 2 * 4], vein=i % 2 == 0)
        slab(b, [w * .66, y - 17, z + 2], [6, 15, 15], [4, -4, -10], vein=i % 2 == 1)
    slab('chest', [24, 48, -54], [6, 24, 22], [0, 8, -8], vein=True); slab('hips', [17, 44, 28], [6, 18, 24], [0, 5, -8], vein=True)
    # Neck: four links in an S, thick at the shoulder, with plates down the nape and throat scutes.
    for i in range(4):
        p, q = NECK[i], NECK[i + 1]; w = (32, 28, 25, 23)[i]; h = (32, 28, 25, 23)[i]
        flank(f'neck{i + 1}', p, q, w, h)
        mid = [(p[k] + q[k]) / 2 for k in range(3)]; pitch = math.degrees(math.asin((q[1] - p[1]) / math.dist(p, q)))
        box(f'neck{i + 1}', [-w * .3, mid[1] - h * .5 - 2, mid[2] - 9], [w * .6, 5, 19], 'belly', [-pitch, 0, 0], mid)
        slab(f'neck{i + 1}', [-1, mid[1] + h * .36, mid[2] - 9], [w * .5, 5, 16], [-pitch * .8, 0, -26], vein=i % 2 == 0)
    # Head: a long wedge of a skull with a heavy brow and a crown of its own gold.
    box('head', [-12, 82, -146], [24, 20, 24], 'hide'); box('head', [-14, 85, -143], [28, 13, 18], 'hide')
    box('head', [-9.5, 84, -166], [19, 11, 22], 'slab', [3, 0, 0], vein=True); box('head', [-7, 90, -164], [14, 8, 22], 'slab', [9, 0, 0]); box('head', [-8, 83, -171], [16, 9, 8], 'slab')
    box('head', [-3, 96, -158], [6, 4, 18], 'slab', [12, 0, 0])
    slab('head', [3, 95.5, -152], [11, 6, 17], [10, 6, 16], vein=True); slab('head', [10, 84, -140], [6, 12, 16], [0, 10, 0], vein=True)
    for m in (1, -1): box('head', [9.6 if m > 0 else -13.1, 91.5, -149.5], [3.5, 3.6, 6], 'eye'); box('head', [4 if m > 0 else -7, 91, -172], [3, 2, 3], 'nostril')
    box('head', [-7, 82, -168], [14, 1.6, 30], 'throat')
    for i, (z, l) in enumerate(((-169, 7), (-164.5, 5), (-160, 6), (-155.5, 4), (-151, 4.5))):
        for m in (1, -1): box('head', [(6.4 if i < 1 else 7.8) * m - 1.2, 84.5 - l, z], [2.4, l, 2.6], 'tooth', [0, 0, 6 * m])
    box('lowerjaw', [-9, 75, -149], [18, 8, 19], 'hide'); box('lowerjaw', [-7.5, 75.5, -167], [15, 5.5, 22], 'slab', [-3, 0, 0], vein=True)
    box('lowerjaw', [-5.6, 79.6, -165], [11.2, 1.8, 30], 'throat', [-2, 0, 0]); box('lowerjaw', [-3, 80.6, -161], [6, 1.6, 22], 'tongue', [-3, 0, 0])
    for i, (z, l) in enumerate(((-166, 6.5), (-161.5, 4), (-157, 5), (-152.5, 3.5))):
        for m in (1, -1): box('lowerjaw', [(5.4 if i < 1 else 6.4) * m - 1.1, 80, z], [2.2, l, 2.4], 'tooth', [0, 0, -7 * m])
    for m in (1, -1): crystal('lowerjaw', (6 * m, 77, -152), (.5 * m, -.8, .6), 11, 3.4, 'gold')
    crystal('lowerjaw', (0, 76, -164), (0, -.9, .1), 9, 3.6, 'gold')
    # Tail: long and low, ending in a mace of crystal.
    for i in range(6):
        w = (30, 25, 20, 16, 13, 10)[i]; h = (28, 23, 18, 15, 12, 10)[i]; p, q = TAIL[i], TAIL[i + 1]
        flank(f'tail{i + 1}', p, q, w, h, extra=2); m = [(p[k] + q[k]) / 2 for k in range(3)]; pitch = math.degrees(math.asin((q[1] - p[1]) / math.dist(p, q)))
        if i < 5: slab(f'tail{i + 1}', [-1, m[1] + h * .34, m[2] - 9], [w * .5, 4, 17], [pitch * .9, 0, -28], vein=i % 2 == 0)
        box(f'tail{i + 1}', [-w * .28, m[1] - h * .5 - 1.5, m[2] - 11], [w * .56, 4, 22], 'belly', [pitch, 0, 0], m)
    # Legs: forelegs like pillars, hind legs built to spring.
    limb('{s}frontleg', (25, 62, -46), (33, 34, -34), 21, 24); limb('{s}frontfore', (33, 36, -34), (35, 8, -48), 17, 18)
    limb('{s}backleg', (18, 54, 42), (25, 28, 27), 18, 25); limb('{s}backfore', (25, 31, 26), (26, 11, 48), 14, 15); limb('{s}backfoot', (26, 13, 48), (26, 5, 38), 13, 12, extra=3)
    slab('{s}frontleg', [35, 38, -56], [6, 27, 24], [8, 0, -6], vein=True); slab('{s}frontfore', [30, 13, -56], [13, 20, 6], [-24, 0, 0]); slab('{s}backleg', [27, 32, 20], [5, 22, 22], [-20, 0, -8], vein=True)
    for s, m in (('left', 1), ('right', -1)):
        for part, x, z, w in ((f'{s}frontfoot', 35, -50, 21), (f'{s}backfoot', 26, 40, 17)):
            box(part, [x * m - w / 2, 0, z - 13], [w, 9, 22], 'hide'); box(part, [x * m - w * .4, 7, z - 9], [w * .8, 5, 15], 'slab', [10, 0, 0])
            for k in (-1, 0, 1):
                tx = x * m + k * w * .34; box(part, [tx - 2.8, 0, z - 20], [5.6, 6.5, 9], 'hide', [0, -k * 12, 0]); bar(part, (tx + k * 1.4, 4.4, z - 19), (tx + k * 3.4, .9, z - 29), 3, 3.6, 'claw')
    # Wings: skin stretched over three bones, veins of gold running out from the crystal at each wrist.
    for s, m in (('left', 1), ('right', -1)):
        a, e, w = ((x * m, y, z) for x, y, z in WING.values())
        bar(f'{s}wing', a, e, 13, 14, 'hide', 3); bar(f'{s}wing', a, e, 10, 17, 'hide', 1); bar(f'{s}wingfore', e, w, 10, 10, 'hide', 2); bar(f'{s}wingfore', (e[0], 87, -32), (w[0], 86, -32), 9, 5, 'slab', vein=True)
        bar(f'{s}wing', (a[0] + 6 * m, 89.6, -31), (e[0] - 3 * m, 89.6, -31), 12, 6, 'slab', vein=True)
        for part, x, size in ((f'{s}wing', 24, (58, 74)), (f'{s}wingfore', 82, (64, 78)), (f'{s}wingtip', 146, (96, 92))):
            zero = -30 if part[-1] != 'p' else -52
            box(part, [x if m > 0 else -x - size[0], 81.8, zero], [size[0], .4, size[1]], 'web', faces=('up', 'down'), part=part.replace(s, ''), side=m)
        for tip, w0 in (((236, 82, -44), 6), ((222, 82, 6), 5), ((178, 82, 32), 5)):
            half = [(w[i] + (tip[i] * (m if i == 0 else 1)) ) / 2 for i in range(3)]
            bar(f'{s}wingtip', w, half, w0, w0, 'hide', 1); bar(f'{s}wingtip', half, (tip[0] * m, *tip[1:]), w0 * .62, w0 * .62, 'hide')
        crystal(f'{s}wingtip', (w[0], 83, -33), (.35 * m, .3, -1), 20, 6, 'gold', 15)
    # The hoard. Violet marks where the energy is densest: so much of it that it has a pull of its own.
    for a in range(9):                                        # a burst crust around the heart, like a split geode
        t = a / 9 * math.tau; x, z = math.sin(t) * 17, -12 + math.cos(t) * 18
        box('chest', [x - 6.5, 77 + (a % 3), z - 4], [13, 14 + a % 2 * 3, 7], 'slab', [math.cos(t) * 26, 0, -math.sin(t) * 26], vein=a % 2 == 0)
    cluster('hoardheart', (0, 82, -12), (0, .97, .24), 62, ['violet'] * 5, .42, 1.1)
    for x, z, d, l, k in ((13, -24, (.8, 1, -.35), 30, 'rose'), (14, -4, (.95, 1, .3), 28, 'rose'), (0, 6, (0, 1, .85), 31, 'rose'), (0, -30, (0, 1, -.7), 26, 'rose')):
        for m in ((1, -1) if x else (1,)): cluster('hoardheart', (x * m, 82, z), (d[0] * m, *d[1:]), l, [k, 'gold', 'rose'], .5, x + z)
    both(cluster, 'hoardchest', (17, 78, -50), (.7, 1, -.25), 21, ['gold', 'gold', 'rose', 'gold'], .6, 2); cluster('hoardchest', (0, 86, -52), (0, 1, .25), 20, ['gold', 'gold', 'gold'], .6, .4)
    for z, l, k in ((14, 27, 'rose'), (28, 21, 'gold')): cluster('hoardbody' if z < 25 else 'hoardhips', (0, 74, z), (0, 1, .55), l, [k, 'gold', 'gold', 'gold'], .7, z)
    cluster('hoardhips', (0, 68, 46), (0, 1, .7), 18, ['gold', 'rose', 'gold'], .7, 3); both(cluster, 'hoardbody', (17, 68, 12), (1, .8, .2), 15, ['gold', 'gold', 'gold'], .7, 5)
    for i, (y, z, l) in enumerate(((101, -78, 15), (107, -92, 14))): cluster('hoardneck', (0, y, z), (0, 1, .75), l, ['gold', 'gold', 'gold'], .6, i * 2)
    # crown: swept-back horns of gold, a violet shard at the brow
    for x, y, z, d, l, w, k in ((8, 99, -132, (.42, .62, 1), 34, 6.5, 'gold'), (13, 94, -130, (.95, .3, 1), 24, 5, 'gold'), (12, 86, -128, (1, -.25, .9), 15, 4, 'rose'), (5, 101, -138, (.2, 1, .8), 17, 4.5, 'gold')):
        both(crystal, 'hoardcrown', (x, y, z), d, l, w, k, x * 7)
    crystal('hoardcrown', (0, 99, -145), (0, .9, .55), 15, 5, 'violet', 45)
    for i, l in ((2, 17), (4, 13)): p = TAIL[i - 1]; cluster(f'hoardtail{i}', (0, p[1] + 10 - i, p[2] + 14), (0, 1, .8), l, ['gold', 'rose', 'gold', 'gold'], .6, i)
    end = TAIL[6]; crystal('hoardtail6', (0, end[1] - 3, end[2] - 8), (0, .25, 1), 38, 9, 'violet', 45)
    for i in range(7):
        t = i / 7 * math.tau; crystal('hoardtail6', (math.sin(t) * 3, end[1] - 4 + math.cos(t) * 3, end[2] - 12 + i % 2 * 5), (math.sin(t), math.cos(t) + .1, .75), 21 - i % 3 * 3, 5.5, ('gold', 'gold', 'rose')[i % 3], i * 20)
    both(cluster, 'hoard{s}arm', (38, 52, -42), (1, .75, .1), 25, ['gold', 'gold', 'rose', 'gold', 'gold'], .6, 1.7); both(cluster, 'hoard{s}fore', (41, 24, -42), (1, .5, .25), 15, ['gold', 'gold', 'gold'], .6, .6)
    both(cluster, 'hoard{s}thigh', (30, 45, 34), (1, .7, .3), 18, ['gold', 'rose', 'gold', 'gold'], .6, 4); both(cluster, 'hoard{s}wrist', (147, 84, -31), (.25, 1, -.35), 15, ['gold', 'gold', 'gold'], .6, 2)
    return 'aurelith', aurelith_moves()

# ---------------------------------------------------------------- Ohmen, the Short Circuit
SPINE = [(0, 74, 54), (0, 82, 70), (0, 80, 90), (0, 69, 110), (0, 60, 130), (0, 62, 150), (0, 74, 167)]
HORNS = [(11, 80, -72), (25, 85, -69), (37, 84, -73), (45, 79, -83), (48, 78, -96), (46, 84, -108), (41, 94, -115)]

NAPE = (0, 70, -58)
def tuft(b, o, s, rot=(0, 0, 0), piv=None):
    """A mat of hair: only its sides are drawn, and their lower edges are ragged."""
    box(b, o, s, 'fur', rot, piv, faces=FACES[:4])
def ohmen():
    bone('root', None, (0, 0, 0)); bone('body', 'root', (0, 64, 4)); bone('chest', 'body', (0, 70, -10)); bone('hips', 'body', (0, 64, 28))
    bone('neck1', 'chest', (0, 74, -42)); bone('head', 'neck1', (0, 68, -60)); bone('lowerjaw', 'head', (0, 54, -74)); pairs('{s}horn', 'head', (12, 80, -72)); pairs('{s}earhorn', 'head', (13, 72, -64))
    for i in range(6): bone(f'tail{i + 1}', f'tail{i}' if i else 'hips', SPINE[i])
    pairs('{s}frontleg', 'chest', (20, 72, -28)); pairs('{s}frontfore', '{s}frontleg', (24, 40, -24)); pairs('{s}frontfoot', '{s}frontfore', (24, 11, -30))
    pairs('{s}backleg', 'hips', (17, 66, 40)); pairs('{s}backfore', '{s}backleg', (21, 40, 30)); pairs('{s}backfoot', '{s}backfore', (21, 11, 42))
    # Lightning glass: hit it and the charge leaks out.
    bone('hoardhump', 'chest', (0, 104, -18)); bone('hoardback', 'body', (0, 90, 8)); bone('hoardhips', 'hips', (0, 82, 36)); bone('hoardbolt', 'tail6', SPINE[6])

    # Trunk: all shoulder, falling away to narrow hips.
    flank('chest', (0, 74, 2), (0, 76, -44), 54, 60, 'coat'); flank('chest', (0, 92, -6), (0, 92, -34), 36, 32, extra=2, mat='coat'); flank('body', (0, 67, 30), (0, 71, -4), 44, 46, 'coat'); flank('hips', (0, 63, 54), (0, 66, 26), 40, 42, 'coat')
    for m in (1, -1):
        for z, y, w, h in ((-44, 72, 22, 34), (-24, 64, 22, 40), (-4, 60, 18, 38)): tuft('chest', [27 * m - 2, y - 14, z], [4, h, w], [0, 0, 7 * m])
        tuft('body', [21 * m - 1.5, 38, 6], [3, 26, 26], [0, 0, 5 * m]); tuft('hips', [18 * m - 1.5, 42, 28], [3, 22, 20], [0, 0, 5 * m])
        for z, l, a in ((-40, 26, 30), (-22, 30, 34), (-2, 24, 30)): tuft('chest', [14 * m - 2, 80, z], [4, l, 20], [0, 0, a * m])
    tuft('chest', [-20, 30, -48], [40, 34, 4], [10, 0, 0]); tuft('chest', [-15, 26, -40], [30, 30, 4], [4, 0, 0]); tuft('body', [-12, 34, 0], [24, 16, 4])
    plate('chest', [22, 62, -46], [8, 34, 24], [0, 6, -12], vein=True); plate('hips', [16, 56, 34], [7, 26, 22], [0, 4, -10], vein=True)
    # Neck and head: carried low, a stone brow made for walking through things.
    flank('neck1', (0, 74, -40), (0, 68, -60), 38, 42, 'coat')
    for m in (1, -1):
        for z, l in ((-62, 34), (-50, 40)): tuft('neck1', [18 * m - 2, 84 - l, z], [4, l, 15], [0, 0, 9 * m])
        tuft('neck1', [7 * m - 9, 84, -62], [18, 14, 26], [12, 0, 16 * m])
    tuft('neck1', [-16, 30, -62], [32, 32, 4], [12, 0, 0]); tuft('neck1', [-12, 24, -54], [24, 32, 4], [6, 0, 0])
    box('head', [-14, 58, -80], [28, 25, 22], 'coat'); box('head', [-12, 51, -92], [24, 22, 18], 'coat', [-14, 0, 0]); box('head', [-10, 47, -103], [20, 17, 16], 'plate', [-14, 0, 0])
    box('head', [-11, 47, -106], [22, 11, 7], 'plate', [-14, 0, 0]); box('head', [-17, 76, -84], [34, 11, 19], 'plate', [-6, 0, 0], vein=True); box('head', [-7, 62, -98], [14, 20, 12], 'plate', [-38, 0, 0], vein=True)
    for m in (1, -1):
        box('head', [12.4 * m - 2, 65, -85], [4, 5.5, 8], 'spark', [0, 0, 0]); box('head', [12.8 * m - 2.4, 69.5, -86], [4.8, 4, 11], 'plate', [14, 0, 0])
        box('head', [6 * m - 2, 49, -107.5], [4, 4, 3], 'spark')
        tuft('head', [13 * m - 1.5, 44, -84], [3, 20, 16], [0, 0, 6 * m]); side = 'left' if m > 0 else 'right'
        bar(f'{side}earhorn', (14 * m, 72, -63), (30 * m, 66, -58), 9, 4, 'coat'); tuft(f'{side}earhorn', [22 * m - 7, 54, -62], [14, 12, 3])
        pts = [(x * m, y, z) for x, y, z in HORNS]
        for i, w in enumerate((14, 12.5, 11, 9, 7, 4.5)):
            p, q = pts[i], pts[i + 1]; bar(f'{side}horn', p, q, w * .8, w * 1.1, 'horn' if i < 4 else 'spark', 1.5); bar(f'{side}horn', p, q, w * 1.1, w * .8, 'horn' if i < 4 else 'spark', 1.2)
        for i, (p, q) in enumerate((((8, 45, -108), (9, 38, -109)), ((9, 38, -109), (4, 33, -109)), ((4, 33, -109), (0, 32, -109)))):   # half of the ring through its nose
            bar('head', (p[0] * m * .8, *p[1:]), (q[0] * m * .8, *q[1:]), 2.6, 2.6, 'spark', .6)
    box('lowerjaw', [-9, 45, -96], [18, 7, 24], 'coat', [-8, 0, 0]); box('lowerjaw', [-7, 43, -100], [14, 6, 14], 'plate', [-8, 0, 0]); tuft('lowerjaw', [-7, 26, -92], [14, 20, 4]); tuft('lowerjaw', [-5, 24, -86], [10, 22, 4])
    # Tail: a whip that ends in a bolt.
    for i in range(6):
        w = (17, 14, 12, 10, 9, 8)[i]; flank(f'tail{i + 1}', SPINE[i], SPINE[i + 1], w, w, 'coat', 1.5)
        p, q = SPINE[i], SPINE[i + 1]; a = [q[k] + (p[k] - q[k]) * .16 for k in range(3)]; bar(f'tail{i + 1}', a, q, w + 2, w + 2, 'plate', 0, vein=False)
        if i < 3: tuft(f'tail{i + 1}', [-1.5, (p[1] + q[1]) / 2 + w * .3, p[2]], [3, 9, 18], [0, 0, 180])
    zig = [(0, 72, 164), (0, 102, 150), (0, 97, 176), (0, 130, 158), (0, 124, 184), (0, 166, 162)]
    for i, w in enumerate((9, 14, 13, 12, 9)):
        p, q = zig[i], zig[i + 1]; bar('hoardbolt', p, q, w * .5, w, 'spark', 2)
        if i == 4: bar('hoardbolt', [(p[k] + q[k]) / 2 for k in range(3)], (0, 178, 155), 3.4, 5.5, 'spark', 0)
    # Legs like gateposts, shins armoured, hair over the hooves.
    limb('{s}frontleg', (21, 76, -28), (24, 38, -24), 22, 27, 'coat'); limb('{s}frontfore', (24, 42, -24), (24, 10, -30), 16, 17, 'coat')
    limb('{s}backleg', (17, 68, 42), (21, 38, 30), 20, 27, 'coat'); limb('{s}backfore', (21, 42, 30), (21, 10, 42), 14, 15, 'coat')
    plate('{s}frontfore', [17, 15, -41], [15, 24, 6], [-10, 0, 0], vein=True); plate('{s}backfore', [15, 14, 28], [13, 22, 5], [20, 0, 0], vein=True); plate('{s}frontleg', [30, 42, -38], [6, 26, 22], [0, 0, -5])
    for s, m in (('left', 1), ('right', -1)):
        for part, x, z, w in ((f'{s}frontfoot', 24, -32, 21), (f'{s}backfoot', 21, 41, 18)):
            for k in (1, -1): box(part, [x * m + k * w * .26 - w * .23, 0, z - 13], [w * .46, 9, 21], 'hoof', [0, -k * 5, 0]); box(part, [x * m + k * w * .26 - w * .2, 0, z - 16], [w * .4, 6, 6], 'hoof', [0, -k * 8, 0])
            box(part, [x * m - w * .1, 1, z - 12], [w * .2, 5, 16], 'spark'); box(part, [x * m - w * .42, 8, z - 9], [w * .84, 6, 17], 'coat')
            tuft(part, [x * m - w * .5, 2, z - 11], [w, 13, 20]); tuft(part, [x * m - w * .6, 6, z - 12], [w * 1.2, 12, 23])
        tuft(f'{s}frontleg', [24 * m - 13, 32, -40], [26, 18, 30]); tuft(f'{s}backleg', [20 * m - 11, 32, 18], [22, 18, 26])
    # Lightning glass, grown where bolts have struck it.
    cluster('hoardhump', (0, 102, -20), (0, .95, .3), 46, ['glass'] * 5, .5, .7)
    for x, z, d, l in ((13, -34, (.7, 1, -.3), 27), (15, -10, (.8, 1, .35), 30), (0, 0, (0, 1, .8), 30), (0, -40, (0, 1, -.6), 22)):
        for m in ((1, -1) if x else (1,)): cluster('hoardhump', (x * m, 100 if x else 101, z), (d[0] * m, *d[1:]), l, ['glass'] * 3, .55, x + z)
    cluster('hoardback', (0, 90, 12), (0, 1, .5), 25, ['glass'] * 4, .6, 2); cluster('hoardback', (0, 87, 26), (0, 1, .6), 19, ['glass'] * 3, .6, 4); cluster('hoardhips', (0, 84, 40), (0, 1, .75), 15, ['glass'] * 3, .6, 1)
    both(cluster, 'hoardhump', (28, 78, -30), (1, .55, .1), 18, ['glass'] * 3, .6, 3)
    # A head this heavy is most of the threat: build it at a natural size, then enlarge it from the neck.
    big = {'head', 'lowerjaw', 'lefthorn', 'righthorn', 'leftearhorn', 'rightearhorn'}; base = NAPE; grow = 1.3
    def out(v): return [round(base[k] + (v[k] - base[k]) * grow + (0, -5, 0)[k], 2) for k in range(3)]
    for name in big:
        by[name]['pivot'] = out(by[name]['pivot'])
        for c in by[name]['cubes']:
            c['origin'] = out(c['origin']); c['size'] = [round(v * grow, 2) for v in c['size']]
            if 'pivot' in c: c['pivot'] = out(c['pivot'])
    return 'ohmen', ohmen_moves()
def plate(b, o, s, rot=(0, 0, 0), **k):
    for m in (1, -1): box(b.format(s='left' if m > 0 else 'right'), [o[0] if m > 0 else -o[0] - s[0], *o[1:]], s, 'plate', [rot[0], rot[1] * m, rot[2] * m], **k)

# ---------------------------------------------------------------- painting
def paint_web(w, h, info, seed):
    """Wing skin. Local x runs out along the wing, z runs back; both sides of the body share one drawing."""
    img = Image.new('RGBA', (w, h)); part = info['part']; heat = Image.new('L', (w, h))
    fingers = [((0, 22), (90, 8)), ((0, 22), (76, 58)), ((0, 22), (32, 84))]
    def near(x, z, a, b):
        dx, dz = b[0] - a[0], b[1] - a[1]; t = max(0, min(1, ((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz))); return math.hypot(x - a[0] - dx * t, z - a[1] - dz * t), t
    for j in range(h):
        for i in range(w):
            x, z = i + .5, j + .5
            if part == 'wingtip':
                ang = math.degrees(math.atan2(z - 22, x)); r = math.hypot(x, z - 22)
                stops = [(-9, 91), (25.3, 84), (69.6, 69), (92, 60)]              # finger directions and lengths
                if ang < -9.5 or ang > 93: continue
                k = 0 if ang < 25.3 else 1 if ang < 69.6 else 2; (a0, r0), (a1, r1) = stops[k], stops[k + 1]
                f = max(0, min(1, (ang - a0) / (a1 - a0))); edge = (r0 + (r1 - r0) * f) * (1 - (.19, .17, .05)[k] * math.sin(f * math.pi)); left = edge - r
                if left < 0: continue
                d, _ = min(near(x, z, *q) for q in fingers); source = r
            else:                                                                      # the inner panels hang from the arm
                edge = (h - 6 - 13 * math.sin(x / w * math.pi)) if part == 'wing' else (72 - 10 * math.sin(x / w * math.pi))
                if part == 'wingfore': edge = 68 + (x / w) * 14 - 13 * math.sin(x / w * math.pi)
                left = edge + 1 - z; d = z; source = math.hypot(w - x, z) if part == 'wingfore' else 200
                if left < 0: continue
            v = 1.3 + 3 * min(1, d / 24) + 1.1 * smooth(x * .16, z * .16, 2) + .5 * patch(i, j, 4) + max(0, 1.6 - left / 7)
            img.putpixel((i, j), tone(SKIN, v))
            if left < 1.2: img.putpixel((i, j), tone(GOLD, 3))
            # Veins of gold: strongest at the wrist, thinning outward.
            wave = abs(math.sin((math.atan2(z - (22 if part == 'wingtip' else 0), (x if part == 'wingtip' else w - x) + .01) * 7) + smooth(x * .13, z * .13, 6) * 2.4)) * max(3, source * .3)
            glow = 6.6 - source * .085 - wave * (.8 + source * .012)
            if source < 74 and glow > 1.2: img.putpixel((i, j), tone(GOLD, glow)); heat.putpixel((i, j), int(255 * max(.02, 1 - source / 80)))
    return img, heat

def paint(w, h, mat, face, info, seed):
    """Returns the face and its heat map: 0 never shines, otherwise 255 lights first and 1 only when the beast is full."""
    if mat == 'web': return paint_web(w, h, info, seed)
    img, heat = Image.new('RGBA', (w, h)), Image.new('L', (w, h)); facing = {'up': .9, 'down': -1.3}.get(face, 0)
    crack = None
    if info.get('vein') and min(w, h) > 5:                    # one kinked seam of gold with a branch
        along = w >= h; n, m = (w, h) if along else (h, w); crack = {}
        def y_at(a): return m * (.5 + .27 * math.sin(a / n * 5 + seed * 1.9) + .1 * math.sin(a / n * 17 + seed))
        for a in range(n):
            lit = 1 - abs(a / n - .5) * 1.5
            for e in range(m):
                q = abs(e + .5 - y_at(a)); q = min(q, abs(e + .5 - y_at(a) - (a - n * .45) * .8) + .4) if a > n * .45 else q
                if q < 2.4: crack[(a, e) if along else (e, a)] = (q, lit)
    for j in range(h):
        for i in range(w):
            down = j / max(1, h - 1) if facing == 0 else .4; chip = patch(i, j, seed); hot = 0
            if mat in ('gold', 'rose', 'violet', 'glass'):
                r = {'gold': GOLD, 'rose': ROSE, 'violet': VIOLET, 'glass': SPARK}[mat]
                t = {'north': 1 - (i + .5) / w, 'east': 1}.get(face, (i + .5) / w); t = info['start'] + (info['end'] - info['start']) * t
                rim = i in (0, w - 1) and face == 'east' or j in (0, h - 1)
                v = 1.5 + 3 * t + {'up': .8, 'north': .3, 'south': 0, 'down': -.6, 'east': 1.2}[face] + .8 * chip + (1.1 if rim else 0) + (.9 if (i + j * 2 + seed) % 9 < 2 else 0)
                if t < .3 and chip + (t - .12) * 7 < 0: c = tone(HORN if mat == 'glass' else HIDE, 1.6 + chip)          # still stained with the stone it broke through
                else: c = tone(r, v); hot = max(1, int(255 * (1 - t * .92))) if v > 2 or mat == 'violet' else 0
            elif mat in ('nacre','navy'):
                grain=abs((i*.3+1.3*smooth(i*.14,j*.11,seed))%1-.5)*2
                c=tone(NACRE if mat=='nacre' else NAVY,3.8+facing-1.5*down+.8*chip+.7*(grain-.5)+(1 if j==0 else -.6 if j==h-1 else 0))
            elif mat in ('staghide','bark','staghoof','root','leaf','runic','ember'):
                if mat == 'ember':
                    c = tone(EMBER, 4.4 + facing + .6*chip + (1 if j==0 else 0)); hot = 255
                elif mat in ('root','leaf'):
                    c = tone(ROOT, 3.4 + facing - 1.3*down + .7*chip + (1 if i==w//2 else 0))
                elif mat == 'staghoof':
                    c = tone(CINDER, 1.9 + facing - .9*down + .6*chip)
                elif mat == 'runic':
                    c = tone(CINDER, 2.3 + facing - 1.2*down + .7*chip + (1 if j==0 or i==0 else 0))
                    if min(w,h)>=7:
                        u,v = (i+.5)/w,(j+.5)/h
                        # Angular, deliberately fictional glyphs, with a core, split strokes, and an inset frame.
                        g=info.get('glyph',0)
                        diagonal = abs(abs(u-.5)-abs(v-.5)*.72)<.055
                        stem = abs(u-.5)<.05 and .18<v<.84
                        forks = abs(v-(.28+abs(u-.5)*(1 if g%2==0 else -.5)))<.055 and .18<u<.82
                        if .16<u<.84 and .16<v<.84 and ((diagonal and g!=2) or stem or forks or (g==2 and abs(v-.68)<.045)):
                            c=tone(EMBER,5.1 + .7*chip); hot=240
                        elif (.08<u<.13 or .87<u<.92) and .12<v<.88:
                            c=tone(EMBER,2.5); hot=70
                else:
                    grain = abs((i*.32 + 1.6*smooth(i*.15,j*.12,seed))%1-.5)*2
                    c=tone(CINDER,2.6 + facing - 1.4*down + (1.7 if mat=='bark' else .8)*(grain-.5)+.7*chip+(1 if j==0 and mat=='bark' else 0))
            elif mat in ('hide', 'coat'):
                g = smooth(i * .33, j * .42, seed); band = abs(g * 4 % 1 - .5) * 2           # grain curling like wood or cooled lava
                v = 3 - 1.7 * down + facing * .8 + 1.2 * (band - .5) + .5 * chip; c = tone(COAT if mat == 'coat' else HIDE, v)
            elif mat in ('slab', 'plate'):
                stone, seam = (SLAB, GOLD) if mat == 'slab' else (STONE, SPARK)
                v = 3.2 - 1.6 * down + facing + 1.0 * chip + (1.5 if j == 0 and chip > -.6 else .7 if i == 0 else -1.3 if j == h - 1 or i == w - 1 else 0)
                c = tone(stone, v)
                if crack and (i, j) in crack:
                    q, lit = crack[(i, j)]
                    if q < .75 or q < 1.3 and lit > .7: c = tone(seam, 2.4 + 3.4 * lit - q); hot = max(1, int(210 * lit))
                    else: c = tone(seam, .2 + lit * .9) if q < 1.7 else tone(stone, .4)
            elif mat == 'fur':                                   # locks of hair, each ending where it likes
                best = None
                for row in range(-1, h // 9 + 1):            # rows of overlapping locks, the lower ones underneath
                    x = i + row * 3 + seed; lock = x // 5; k = x % 5; r = (lock * 7919 + row * 104729 + seed * 31) >> 3
                    top = row * 9; end = top + 15 + r % 7 - abs(k - 2) * 2.5
                    if top <= j <= end and end < h + 1: best = (k, (j - top) / (end - top), r); break
                if best is None: continue
                k, t, r = best; v = 1.5 + 3.5 * t + (.5, .9, .3, -.3, -1.2)[k] + (r % 5 - 2) * .35 - 1.1 * down; c = tone(COAT, v)
            elif mat == 'horn':                                  # ringed, paler toward the tip
                t = {'north': 1, 'south': 0, 'east': i / max(1, w - 1), 'west': 1 - i / max(1, w - 1)}.get(face, 1 - j / max(1, h - 1)); ring = round(t * max(w, h)) % 5
                v = 2 + 1.6 * t + facing * .9 - down + .5 * chip + (-1.3 if ring == 0 else .5 if ring == 1 else 0); c = tone(HORN, v)
            elif mat == 'hoof': c = tone(STONE, 2.6 - 2 * down + facing + .6 * chip + (1.2 if j == 0 else 0))
            elif mat == 'spark':                                 # lightning itself: white inside, coloured at the rim
                edge = min(i, w - 1 - i, j, h - 1 - j) / max(1, (min(w, h) - 1) / 2); c = tone(SPARK, 3.2 + 3 * edge + .5 * chip); hot = 255
            elif mat == 'belly':
                k = (i if face in ('east', 'west') else j) % 6; c = tone(SLAB, (4.6, 3.8, 3.1, 2.4, 1.6, .4)[k] + .8 * chip + (0 if face == 'down' else .3) - down * .8)
                if k == 5 and chip > .35: c = tone(GOLD, 2.2); hot = 60
            elif mat == 'eye': c = tone(GOLD, 6 if abs(i - w / 2 + .5) > 1 or face not in ('east', 'west') else 0); hot = 255 if c != GOLD[0] else 0
            elif mat == 'nostril': c = tone(GOLD, 3.4); hot = 90
            elif mat == 'throat': c = tone(GOLD, 2.6 + 1.6 * chip); hot = 130
            elif mat == 'tongue': c = tone(ROSE, 3.2 + chip - down)
            elif mat in ('tooth', 'claw'):
                t = down if mat == 'tooth' else {'north': 1, 'south': 0, 'east': i / max(1, w - 1), 'west': 1 - i / max(1, w - 1)}.get(face, 1 - j / max(1, h - 1))
                c = tone(BONE, .8 + 3.2 * t + facing * .4); hot = 40 if t > .75 else 0
            img.putpixel((i, j), c)
            if hot: heat.putpixel((i, j), hot)
    return img, heat

def sheets():
    """Paints every face once; equal faces share a spot. Returns the texture and its heat map."""
    jobs, spots = {}, {}
    for n, (c, mat, faces, info) in enumerate(boxes):
        sx, sy, sz = c['size']; c['uv'] = {}
        for face, (fw, fh) in zip(FACES, ((sx, sy), (sz, sy), (sx, sy), (sz, sy), (sx, sz), (sx, sz))):
            if face not in faces: continue
            w, h = max(1, math.ceil(fw - .05)), max(1, math.ceil(fh - .05))
            seed = 0 if mat == 'web' else n % 3 if w * h > 40 else 0
            key = (mat, w, h, 'up' if mat == 'web' else face, seed, tuple(sorted((k, v) for k, v in info.items() if k != 'side')))
            jobs[key] = info; spots.setdefault(key, []).append((c, face, info.get('side', 1)))
    atlas, heat = Image.new('RGBA', (TEX, TEX)), Image.new('L', (TEX, TEX)); x = y = 1; shelf = 0
    for key in sorted(jobs, key=lambda k: (-k[2], -k[1], str(k))):
        mat, w, h, face, seed, _ = key
        if x + w + 1 > TEX: x, y, shelf = 1, y + shelf + 1, 0
        if y + h + 1 > TEX: raise ValueError('texture is full')
        img, lit = paint(w, h, mat, face, jobs[key], seed); atlas.paste(img, (x, y)); heat.paste(lit, (x, y))
        for c, f, side in spots[key]:
            u, v, du, dv = x, y, w, h
            if mat == 'web':                                  # one drawing, turned to fit either side and either face
                if side < 0: u, du = x + w, -w
                if f == 'down': v, dv = y + h, -h
            c['uv'][f] = {'uv': [u, v], 'uv_size': [du, dv]}
        x += w + 1; shelf = max(shelf, h)
    return atlas, heat, y + shelf

# ---------------------------------------------------------------- moves
S = math.sin
def ease(t, a, b):
    if t <= a: return 0.
    if t >= b: return 1.
    x = (t - a) / (b - a); return x * x * (3 - 2 * x)
def pulse(t, a, peak, b): return ease(t, a, peak) * (1 - ease(t, peak, b))
STEP = .1
def clip(length, loop, channels):
    """channels: (bone, channel) -> fn(t) giving x, y, z. Bone names holding {s} drive both sides, mirrored."""
    out = {}; n = max(1, round(length / STEP))
    for (name, channel), fn in channels.items():
        for s, m in ((('left', 1), ('right', -1)) if '{s}' in name else (('', 1),)):
            keys = {}
            for i in range(n + 1):
                t = i * length / n; x, y, z = fn(0. if loop and i == n else t)
                if m < 0: x, y, z = (x, -y, -z) if channel == 'rotation' else (-x, y, z) if channel == 'position' else (x, y, z)
                keys[f'{round(t, 3):g}'] = [round(x, 2), round(y, 2), round(z, 2)]
            if len({tuple(v) for v in keys.values()}) == 1: keys = {'0': next(iter(keys.values()))}
            out.setdefault(name.format(s=s), {})[channel] = keys
    return {'loop': bool(loop), 'animation_length': length, 'bones': out}

def aurelith_moves():
    R, P, Z = 'rotation', 'position', 'scale'; A = {}
    def furled(lift=lambda t: 0):
        """Wings raised and swept back over the hoard, tips hanging: a guard, not a rest."""
        return {('{s}wing', R): lambda t: [FURL[0][0], FURL[0][1], FURL[0][2] + lift(t)], ('{s}wingfore', R): lambda t: [FURL[1][0], FURL[1][1], FURL[1][2] - lift(t) * .4], ('{s}wingtip', R): lambda t: list(FURL[2])}
    def breathe(w): return {('hoardheart', Z): lambda t: [1 + .03 * S(w * t)] * 3, ('chest', Z): lambda t: [1 + .012 * S(w * t), 1 + .016 * S(w * t), 1]}
    def sway(w, a): return {(f'tail{i}', R): (lambda i: lambda t: [0, a * (.5 + i * .16) * S(w * t - i * .75), 0])(i) for i in range(1, 7)}
    w = math.tau / 5
    idle = {**furled(lambda t: 3 * S(w * t)), **breathe(w), **sway(w, 6), ('neck1', R): lambda t: [2.5 * S(w * t), 0, 0], ('neck3', R): lambda t: [-3 * S(w * t - .5), 4 * S(w * t), 0], ('head', R): lambda t: [2 * S(w * t - 1), 3 * S(w * t - .4), 0], ('lowerjaw', R): lambda t: [3 + 2 * S(w * t), 0, 0]}
    A['idle'] = clip(5, True, idle)
    def gait(length, stride, bob, lean=0):
        w = math.tau / length; swing = lambda t, o: S(w * t + o)
        ch = {**furled(lambda t: 3 * S(2 * w * t)), **sway(w, 7), ('hoardheart', Z): lambda t: [1, 1, 1], ('body', P): lambda t: [0, bob * S(2 * w * t), 0], ('body', R): lambda t: [lean, 0, 2 * S(w * t)], ('neck1', R): lambda t: [2 * S(2 * w * t) - lean, 0, 0], ('head', R): lambda t: [2 * S(2 * w * t - 1), 0, 0]}
        for leg, o in (('leftfront', 0), ('rightback', .7), ('rightfront', math.pi), ('leftback', math.pi + .7)):
            f = 1 if 'front' in leg else -1
            ch[(leg + 'leg', R)] = (lambda o: lambda t: [stride * swing(t, o), 0, 0])(o)
            ch[(leg + 'fore', R)] = (lambda o, f: lambda t: [f * stride * 1.1 * max(0, -math.cos(w * t + o)), 0, 0])(o, -f)
            ch[(leg + 'foot', R)] = (lambda o, f: lambda t: [-stride * .8 * swing(t, o) + f * stride * 1.1 * max(0, -math.cos(w * t + o)) * -1, 0, 0])(o, -f)
        return ch
    A['walk'] = clip(2.4, True, gait(2.4, 17, 1.2)); A['charge'] = clip(1.2, True, gait(1.2, 28, 3, 4))
    def beat(length, amp, body=0, legs=1.):
        w = math.tau / length
        return {('{s}wing', R): lambda t: [0, 0, 6 + amp * S(w * t)], ('{s}wingfore', R): lambda t: [0, 0, amp * .55 * S(w * t - .9)], ('{s}wingtip', R): lambda t: [0, 0, amp * .6 * S(w * t - 1.6)],
                ('body', P): lambda t: [0, -amp * .16 * S(w * t), 0], ('body', R): lambda t: [body, 0, 0], ('neck1', R): lambda t: [12 - body * .5 + 2 * S(w * t), 0, 0], ('neck2', R): lambda t: [8, 0, 0], ('neck4', R): lambda t: [-8 - body * .4, 0, 0],
                ('{s}frontleg', R): lambda t: [38 * legs, 0, 0], ('{s}frontfore', R): lambda t: [38 * legs, 0, 0], ('{s}frontfoot', R): lambda t: [25 * legs, 0, 0],
                ('{s}backleg', R): lambda t: [48 * legs, 0, 0], ('{s}backfore', R): lambda t: [-20 * legs, 0, 0], ('{s}backfoot', R): lambda t: [40 * legs, 0, 0],
                **{(f'tail{i}', R): (lambda i: lambda t: [3 * S(w * t - i * .6), 0, 0])(i) for i in range(1, 7)}}
    A['fly'] = clip(1.8, True, beat(1.8, 34)); A['hover'] = clip(1.6, True, beat(1.6, 40, -22))
    # Attacks. The second named beside each is when eternia.mythical.Aurelith lands the blow.
    def act(length, extra, base=None): return clip(length, False, {**(base or furled()), **extra})
    A['bite'] = act(1.4, {('neck1', R): lambda t: [-16 * pulse(t, 0, .4, .6) + 26 * pulse(t, .4, .7, 1.3), 0, 0], ('neck3', R): lambda t: [-14 * pulse(t, 0, .4, .65) + 16 * pulse(t, .4, .7, 1.3), 0, 0], ('body', P): lambda t: [0, 0, 6 * pulse(t, 0, .4, .6) - 16 * pulse(t, .4, .7, 1.4)],
                          ('head', R): lambda t: [-22 * pulse(t, .1, .5, .8), 0, 0], ('lowerjaw', R): lambda t: [44 * pulse(t, .1, .5, .74), 0, 0]})                                      # .7
    A['claw'] = act(1.4, {('chest', R): lambda t: [-9 * pulse(t, 0, .45, .7), -16 * pulse(t, 0, .45, .65) + 18 * pulse(t, .45, .75, 1.4), 0], ('leftfrontleg', R): lambda t: [-78 * pulse(t, 0, .45, .85), 0, 34 * pulse(t, 0, .4, .7) - 12 * pulse(t, .5, .75, 1.3)], ('leftfrontfore', R): lambda t: [-30 * pulse(t, 0, .4, .7), 0, 0], ('leftfrontfoot', R): lambda t: [36 * pulse(t, .3, .6, 1), 0, 0]})  # .7
    A['tail'] = act(1.8, {('body', R): lambda t: [0, 22 * pulse(t, 0, .5, .8) - 30 * pulse(t, .5, .95, 1.8), 0], **{(f'tail{i}', R): (lambda i: lambda t: [-4 * pulse(t, 0, .5, 1), 26 * pulse(t, 0, .5, .85) - 34 * pulse(t, .5 + i * .02, .92 + i * .02, 1.75), 0])(i) for i in range(1, 7)}})   # .9
    def curl(k): return {(f'tail{i}', R): lambda t: [k(t), 0, 0] for i in (1, 2, 3)}          # keeps the tail off the ground when the hips drop
    A['slam'] = act(2.2, {('body', R): lambda t: [-32 * pulse(t, 0, 1, 1.35) + 2 * pulse(t, 1.2, 1.4, 2), 0, 0], **curl(lambda t: 13 * pulse(t, 0, 1, 1.35)), ('body', P): lambda t: [0, 25 * pulse(t, 0, 1, 1.35) - 2 * pulse(t, 1.25, 1.4, 2), 12 * pulse(t, 0, 1, 1.35)], ('{s}frontleg', R): lambda t: [-46 * pulse(t, .1, .95, 1.35), 0, 0], ('{s}frontfore', R): lambda t: [30 * pulse(t, .1, .8, 1.3), 0, 0], ('{s}backleg', R): lambda t: [30 * pulse(t, 0, 1, 1.35), 0, 0], ('{s}backfoot', R): lambda t: [4 * pulse(t, 0, 1, 1.35), 0, 0],
                          ('{s}wing', R): lambda t: [FURL[0][0] * (1 - .8 * pulse(t, .2, 1, 1.7)), FURL[0][1] * (1 - .8 * pulse(t, .2, 1, 1.7)), FURL[0][2] + 22 * pulse(t, .2, 1, 1.7)], ('{s}wingfore', R): lambda t: [0, FURL[1][1] * (1 - .8 * pulse(t, .2, 1, 1.7)), 0], ('{s}wingtip', R): lambda t: [0, FURL[2][1] * (1 - .8 * pulse(t, .2, 1, 1.7)), 0]})  # 1.35
    A['breath'] = act(4, {('neck1', R): lambda t: [-14 * pulse(t, 0, .8, 1.2) + 14 * ease(t, .9, 1.3) * (1 - ease(t, 3.5, 4)), 0, 0], ('neck2', R): lambda t: [-10 * pulse(t, 0, .8, 1.2) + 14 * ease(t, .9, 1.3) * (1 - ease(t, 3.5, 4)), 0, 0], ('head', R): lambda t: [-18 * ease(t, .1, .9) * (1 - ease(t, 3.5, 4)), 0, 0], ('lowerjaw', R): lambda t: [(40 + 2 * S(t * 30)) * ease(t, .5, 1.1) * (1 - ease(t, 3.5, 3.9)), 0, 0], ('hoardheart', Z): lambda t: [1 + .1 * abs(S(t * 6)) * ease(t, .2, 1) * (1 - ease(t, 3.4, 4))] * 3})   # 1.1 to 3.5
    spread = lambda t, a, b, c, d: ease(t, a, b) * (1 - ease(t, c, d))
    def opened(k, up=26): return {('{s}wing', R): lambda t: [FURL[0][0] * (1 - k(t)), FURL[0][1] * (1 - k(t)), FURL[0][2] * (1 - k(t)) + up * k(t)], ('{s}wingfore', R): lambda t: [0, FURL[1][1] * (1 - k(t)), 12 * k(t)], ('{s}wingtip', R): lambda t: [0, FURL[2][1] * (1 - k(t)), 14 * k(t)]}
    A['cast'] = act(2, {**opened(lambda t: .7 * spread(t, .1, .7, 1.3, 2)), ('neck1', R): lambda t: [-20 * spread(t, .1, .7, 1.3, 2), 0, 0], ('head', R): lambda t: [16 * spread(t, .1, .7, 1.3, 2), 0, 0], ('lowerjaw', R): lambda t: [22 * spread(t, .5, .8, 1.2, 1.8), 0, 0], ('hoardheart', Z): lambda t: [1 + .2 * pulse(t, .4, .8, 1.6)] * 3})   # .8
    A['roar'] = act(3, {**opened(lambda t: spread(t, 0, .8, 2.2, 3)), ('neck1', R): lambda t: [-24 * spread(t, .1, .7, 2.2, 3), 0, 0], ('neck3', R): lambda t: [-12 * spread(t, .1, .7, 2.2, 3), 0, 0], ('head', R): lambda t: [16 * spread(t, .1, .7, 2.2, 3), 5 * S(t * 16) * spread(t, .6, .9, 2, 2.4), 0], ('lowerjaw', R): lambda t: [46 * spread(t, .5, .8, 2.1, 2.6), 0, 0], ('body', R): lambda t: [-9 * spread(t, .1, .8, 2.2, 3), 0, 0], ('{s}frontleg', R): lambda t: [9 * spread(t, .1, .8, 2.2, 3), 0, 0], ('{s}backleg', R): lambda t: [9 * spread(t, .1, .8, 2.2, 3), 0, 0]})
    # Overdraft: curls around a heart that is about to give way, shaking harder and harder. The game holds the last pose.
    q = lambda t: ease(t, 0, 1.2)
    A['overdraft'] = act(6, {**opened(lambda t: .8 * q(t), 42), ('body', P): lambda t: [.25 * t * S(t * 31) * q(t), -7 * q(t), 0], ('{s}frontleg', R): lambda t: [-22 * q(t), 0, 0], ('{s}frontfore', R): lambda t: [2 * q(t), 0, 0], ('{s}frontfoot', R): lambda t: [20 * q(t), 0, 0], ('{s}backleg', R): lambda t: [15 * q(t), 0, 0], ('{s}backfore', R): lambda t: [-28 * q(t), 0, 0], ('{s}backfoot', R): lambda t: [13 * q(t), 0, 0],
                             ('neck1', R): lambda t: [14 * q(t), 0, 0], ('neck2', R): lambda t: [12 * q(t), 0, 0], ('head', R): lambda t: [14 * q(t), .5 * t * S(t * 27), 0], ('lowerjaw', R): lambda t: [16 * q(t), 0, 0], ('hoardheart', Z): lambda t: [1 + .055 * t + .04 * abs(S(t * t * 1.6))] * 3})
    # Bankrupt: legs give out, head down, the heart gone small. Two seconds to fall; the game holds it until it recovers.
    d = lambda t: ease(t, .1, .9)
    A['bankrupt'] = act(2, {**curl(lambda t: 4 * d(t)), ('body', P): lambda t: [0, -27 * d(t) + 3 * pulse(t, .85, 1.05, 1.3), 0], ('body', R): lambda t: [0, 0, 5 * d(t)], ('{s}frontleg', R): lambda t: [-46 * d(t), 0, 10 * d(t)], ('{s}frontfore', R): lambda t: [-22 * d(t), 0, 0], ('{s}frontfoot', R): lambda t: [66 * d(t), 0, 0], ('{s}backleg', R): lambda t: [-28 * d(t), 0, 6 * d(t)], ('{s}backfore', R): lambda t: [-34 * d(t), 0, 0], ('{s}backfoot', R): lambda t: [62 * d(t), 0, 0],
                            ('neck1', R): lambda t: [30 * d(t), 0, 0], ('neck2', R): lambda t: [24 * d(t), 0, 0], ('neck4', R): lambda t: [-20 * d(t), 0, 0], ('head', R): lambda t: [-16 * d(t), 8 * d(t), 0], ('lowerjaw', R): lambda t: [20 * d(t), 0, 0], ('hoardheart', Z): lambda t: [1 - .3 * d(t)] * 3,
                            ('{s}wing', R): lambda t: [0, FURL[0][1] * (1 - .55 * d(t)), FURL[0][2] * (1 - 1.3 * d(t))], ('{s}wingfore', R): lambda t: [0, FURL[1][1] * (1 - .5 * d(t)), -8 * d(t)], ('{s}wingtip', R): lambda t: [0, FURL[2][1] * (1 - .6 * d(t)), -4 * d(t)]})
    A['emerge'] = act(3, {('root', P): lambda t: [0, -110 * (1 - ease(t, 0, 1.6)), 0], **{k: v for k, v in {**opened(lambda t: spread(t, 1.2, 1.9, 2.4, 3))}.items()}, ('neck1', R): lambda t: [-34 * spread(t, 0, .5, 2.2, 3), 0, 0], ('head', R): lambda t: [14 * spread(t, .8, 1.4, 2.3, 3), 0, 0], ('lowerjaw', R): lambda t: [44 * spread(t, 1.2, 1.6, 2.3, 2.8), 0, 0]})
    A['landing'] = act(1.2, {('body', P): lambda t: [0, -12 * pulse(t, 0, .15, 1.1), 0], ('{s}frontleg', R): lambda t: [-20 * pulse(t, 0, .15, 1.1), 0, 0], ('{s}frontfore', R): lambda t: [34 * pulse(t, 0, .15, 1.1), 0, 0], ('{s}frontfoot', R): lambda t: [-14 * pulse(t, 0, .15, 1.1), 0, 0], ('{s}backleg', R): lambda t: [20 * pulse(t, 0, .15, 1.1), 0, 0], ('{s}backfore', R): lambda t: [-36 * pulse(t, 0, .15, 1.1), 0, 0], ('{s}backfoot', R): lambda t: [16 * pulse(t, 0, .15, 1.1), 0, 0], **opened(lambda t: 1 - ease(t, .1, 1.1), 10)})
    A['death'] = act(5, {**curl(lambda t: 6 * ease(t, 1.6, 2.6)), ('body', P): lambda t: [0, -30 * ease(t, 1.6, 2.6), 0], ('body', R): lambda t: [-10 * pulse(t, 0, .8, 1.8), 0, 9 * ease(t, 1.6, 2.7)], ('{s}frontleg', R): lambda t: [-50 * ease(t, 1.5, 2.5), 0, 12 * ease(t, 1.5, 2.5)], ('{s}frontfoot', R): lambda t: [60 * ease(t, 1.5, 2.5), 0, 0], ('{s}backleg', R): lambda t: [-30 * ease(t, 1.5, 2.5), 0, 0], ('{s}backfore', R): lambda t: [-34 * ease(t, 1.5, 2.5), 0, 0], ('{s}backfoot', R): lambda t: [62 * ease(t, 1.5, 2.5), 0, 0],
                         ('neck1', R): lambda t: [-30 * pulse(t, 0, .8, 2) + 34 * ease(t, 1.8, 3), 0, 0], ('neck2', R): lambda t: [22 * ease(t, 1.9, 3.1), 0, 0], ('head', R): lambda t: [-12 * ease(t, 2, 3), 12 * ease(t, 2.2, 3.2), 0], ('lowerjaw', R): lambda t: [40 * pulse(t, 0, .7, 2.4) + 14 * ease(t, 2.4, 3.2), 0, 0], ('hoardheart', Z): lambda t: [max(.05, 1 + .5 * pulse(t, 0, 2.2, 3) - .95 * ease(t, 2.4, 4.2))] * 3, **opened(lambda t: .8 * pulse(t, .1, 1, 4), 10)})
    return A
FURL = ((-52, -56, 30), (0, -34, 6), (0, -100, -8))         # x, y, z turns of the left arm, forearm and hand

def ohmen_moves():
    R, P, Z = 'rotation', 'position', 'scale'; A = {}
    hold = lambda t, a, b, c, d: ease(t, a, b) * (1 - ease(t, c, d))
    def wag(w, a, up=0): return {(f'tail{i}', R): (lambda i: lambda t: [up + 2 * S(w * t - i * .6), a * (.5 + i * .2) * S(w * t - i * .7), 0])(i) for i in range(1, 7)}
    w = math.tau / 4
    A['idle'] = clip(4, True, {**wag(w, 7), ('chest', Z): lambda t: [1 + .014 * S(w * t), 1 + .02 * S(w * t), 1], ('neck1', R): lambda t: [3 * S(w * t), 0, 0], ('head', R): lambda t: [2 * S(w * t - 1), 5 * S(w * t - .4), 0], ('{s}earhorn', R): lambda t: [0, 0, 9 * S(2 * w * t)], ('lowerjaw', R): lambda t: [2 + 2 * S(2 * w * t), 0, 0]})
    def gait(length, stride, bob, phases, pitch=0, low=0):
        w = math.tau / length
        ch = {**wag(w, 6, 3 if low else 0), ('body', P): lambda t: [0, bob * S((1 if low else 2) * w * t), 0], ('body', R): lambda t: [pitch * S(w * t + 1), 0, (0 if low else 2) * S(w * t)], ('neck1', R): lambda t: [low - pitch * .8 * S(w * t + .8), 0, 0], ('head', R): lambda t: [low * .8 + 3 * S(2 * w * t), 0, 0]}
        for leg, o in phases.items():
            f = 1 if 'front' in leg else -1
            ch[(leg + 'leg', R)] = (lambda o: lambda t: [stride * S(w * t + o), 0, 0])(o)
            ch[(leg + 'fore', R)] = (lambda o, f: lambda t: [f * stride * 1.3 * max(0, -math.cos(w * t + o)), 0, 0])(o, f)
            ch[(leg + 'foot', R)] = (lambda o, f: lambda t: [-stride * .6 * S(w * t + o), 0, 0])(o, f)
        return ch
    A['walk'] = clip(1.6, True, gait(1.6, 20, 1.3, {'leftfront': 0, 'rightback': .7, 'rightfront': math.pi, 'leftback': math.pi + .7}))
    A['rush'] = clip(.6, True, gait(.6, 44, 5, {'leftfront': 0, 'rightfront': .5, 'leftback': math.pi, 'rightback': math.pi + .5}, 7, 8))
    def act(length, extra): return clip(length, False, {**wag(math.tau / 2, 5), **extra})
    A['gore'] = act(1.2, {('neck1', R): lambda t: [18 * pulse(t, 0, .4, .62) - 38 * pulse(t, .4, .65, 1.2), 0, 0], ('head', R): lambda t: [10 * pulse(t, 0, .4, .6) - 22 * pulse(t, .4, .68, 1.2), 14 * pulse(t, .3, .6, 1.1), 0], ('body', R): lambda t: [6 * pulse(t, 0, .4, .6) - 8 * pulse(t, .4, .65, 1.2), 0, 0], ('body', P): lambda t: [0, 0, 7 * pulse(t, 0, .35, .55) - 14 * pulse(t, .4, .62, 1.2)]})   # .6
    A['kick'] = act(1.4, {('body', R): lambda t: [20 * pulse(t, .1, .7, 1.4), 0, 0], ('body', P): lambda t: [0, 9 * pulse(t, .1, .7, 1.4), -6 * pulse(t, .1, .7, 1.4)], ('{s}frontleg', R): lambda t: [-20 * pulse(t, .1, .7, 1.4), 0, 0], ('{s}backleg', R): lambda t: [-34 * pulse(t, 0, .35, .6) + 74 * pulse(t, .45, .72, 1.3), 0, 0], ('{s}backfore', R): lambda t: [-46 * pulse(t, 0, .35, .65), 0, 0], ('{s}backfoot', R): lambda t: [34 * pulse(t, .5, .72, 1.2), 0, 0], ('neck1', R): lambda t: [-12 * pulse(t, .1, .7, 1.4), 0, 0]})   # .7
    A['stomp'] = act(1.8, {('body', R): lambda t: [-38 * pulse(t, 0, .8, 1.1) + 3 * pulse(t, 1, 1.15, 1.7), 0, 0], ('body', P): lambda t: [0, 20 * pulse(t, 0, .8, 1.1) - 3 * pulse(t, 1.05, 1.15, 1.6), 14 * pulse(t, 0, .8, 1.1)], ('{s}frontleg', R): lambda t: [-50 * pulse(t, .1, .8, 1.1), 0, 0], ('{s}frontfore', R): lambda t: [70 * pulse(t, .1, .7, 1.08), 0, 0], ('{s}backleg', R): lambda t: [36 * pulse(t, 0, .8, 1.1), 0, 0], ('neck1', R): lambda t: [-16 * pulse(t, .1, .8, 1.1) + 18 * pulse(t, 1, 1.15, 1.7), 0, 0], ('lowerjaw', R): lambda t: [24 * pulse(t, .2, .8, 1.3), 0, 0], **{(f'tail{i}', R): lambda t: [12 * pulse(t, 0, .8, 1.1), 0, 0] for i in range(1, 4)}})   # 1.1
    A['paw'] = act(1.2, {('body', R): lambda t: [7 * ease(t, 0, .3), 0, 0], ('body', P): lambda t: [0, -4 * ease(t, 0, .3), 5 * ease(t, .5, 1.1)], ('neck1', R): lambda t: [9 * ease(t, 0, .35), 0, 0], ('head', R): lambda t: [8 * ease(t, 0, .35), 3 * S(t * 30), 0], ('leftfrontleg', R): lambda t: [-26 * abs(S(t * math.tau / .8)) + 6, 0, 0], ('leftfrontfore', R): lambda t: [44 * abs(S(t * math.tau / .8 + .5)), 0, 0], ('rightfrontleg', R): lambda t: [-7 * ease(t, 0, .3), 0, 0], ('{s}backleg', R): lambda t: [-7 * ease(t, 0, .3), 0, 0]})
    A['skid'] = act(.8, {('body', R): lambda t: [-9 * pulse(t, 0, .2, .8), 0, 0], ('{s}frontleg', R): lambda t: [-34 * pulse(t, 0, .2, .8), 0, 0], ('{s}backleg', R): lambda t: [-26 * pulse(t, 0, .2, .8), 0, 0], ('neck1', R): lambda t: [-20 * pulse(t, 0, .25, .8), 0, 0]})
    A['whip'] = act(1.8, {('body', R): lambda t: [0, 26 * pulse(t, 0, .6, .95) - 34 * pulse(t, .6, 1, 1.8), 0], ('neck1', R): lambda t: [0, -20 * pulse(t, 0, .6, .95) + 26 * pulse(t, .6, 1, 1.8), 0], **{(f'tail{i}', R): (lambda i: lambda t: [20 * pulse(t, 0, .6, 1.1), 24 * pulse(t, 0, .6, .95) - 40 * pulse(t, .6 + i * .02, .98 + i * .02, 1.75), 0])(i) for i in range(1, 7)}})   # 1
    q = lambda t: hold(t, .1, .6, 1.5, 2)
    A['call'] = act(2, {('neck1', R): lambda t: [-34 * q(t), 0, 0], ('head', R): lambda t: [-14 * q(t), 5 * S(t * 18) * hold(t, .6, .8, 1.3, 1.5), 0], ('lowerjaw', R): lambda t: [34 * hold(t, .5, .7, 1.4, 1.8), 0, 0], ('body', R): lambda t: [-7 * q(t), 0, 0], ('{s}frontleg', R): lambda t: [7 * q(t), 0, 0], ('{s}backleg', R): lambda t: [7 * q(t), 0, 0], ('hoardhump', Z): lambda t: [1 + .16 * q(t)] * 3, **{(f'tail{i}', R): lambda t: [17 * q(t), 0, 0] for i in range(1, 7)}})
    A['overload'] = act(3, {('body', P): lambda t: [.5 * t * S(t * 33), -5 * ease(t, 0, .8), 0], ('neck1', R): lambda t: [11 * ease(t, 0, .8), 0, 0], ('head', R): lambda t: [8 * ease(t, 0, .8), t * 2 * S(t * 29), 0], ('{s}frontleg', R): lambda t: [-12 * ease(t, 0, .8), 0, -7 * ease(t, 0, .8)], ('{s}frontfore', R): lambda t: [16 * ease(t, 0, .8), 0, 0], ('{s}backleg', R): lambda t: [-10 * ease(t, 0, .8), 0, 0], ('hoardhump', Z): lambda t: [1 + .1 * t + .05 * abs(S(t * t * 4))] * 3, ('hoardbolt', Z): lambda t: [1 + .2 * t] * 3, **{(f'tail{i}', R): lambda t: [24 * ease(t, 0, 1), 0, 0] for i in range(1, 7)}})
    A['bolt'] = clip(1, True, {('root', Z): lambda t: [.01, .01, .01]})
    d = lambda t: ease(t, .1, .7)
    fall = {('body', P): lambda t: [0, -32 * d(t) + 3 * pulse(t, .65, .85, 1.1), 0], ('body', R): lambda t: [0, 0, 6 * d(t)], ('{s}frontleg', R): lambda t: [-64 * d(t), 0, 8 * d(t)], ('{s}frontfore', R): lambda t: [72 * d(t), 0, 0], ('{s}backleg', R): lambda t: [-52 * d(t), 0, 6 * d(t)], ('{s}backfore', R): lambda t: [34 * d(t), 0, 0], ('{s}backfoot', R): lambda t: [16 * d(t), 0, 0], ('neck1', R): lambda t: [-16 * d(t), 0, 0], ('head', R): lambda t: [4 * d(t), 12 * d(t), 9 * d(t)], ('lowerjaw', R): lambda t: [18 * d(t), 0, 0]}
    A['grounded'] = act(2, {**fall, ('hoardhump', Z): lambda t: [1 - .22 * d(t)] * 3, ('hoardbolt', Z): lambda t: [1 - .6 * d(t)] * 3, **{(f'tail{i}', R): lambda t: [(4 if i < 3 else 1) * d(t), 5 * d(t), 0] for i in range(1, 7)}})
    A['arrive'] = act(2, {('root', Z): lambda t: [max(.01, ease(t, 0, .25))] * 3, ('body', P): lambda t: [0, -14 * pulse(t, .1, .35, 1.1), 0], ('{s}frontleg', R): lambda t: [-26 * pulse(t, .1, .35, 1.1), 0, 0], ('{s}frontfore', R): lambda t: [44 * pulse(t, .1, .35, 1.1), 0, 0], ('{s}backleg', R): lambda t: [-22 * pulse(t, .1, .35, 1.1), 0, 0], ('neck1', R): lambda t: [10 * pulse(t, .1, .4, 1) - 34 * hold(t, .7, 1.1, 1.6, 2), 0, 0], ('lowerjaw', R): lambda t: [34 * hold(t, .9, 1.1, 1.5, 1.9), 0, 0]})
    A['death'] = act(5, {**{k: (lambda f: lambda t: f(max(0, t - 1.4)))(f) for k, f in fall.items()}, ('neck1', R): lambda t: [-36 * pulse(t, 0, .7, 1.8) - 14 * ease(t, 1.7, 2.6), 0, 0], ('hoardhump', Z): lambda t: [max(.05, 1 + .4 * pulse(t, 0, 2, 2.8) - .95 * ease(t, 2.4, 4))] * 3, ('hoardbolt', Z): lambda t: [max(.03, 1 - .97 * ease(t, 1.2, 2.4))] * 3})
    return A

# ---------------------------------------------------------------- a Deposit: gold it left in the ground, waiting to be withdrawn
def deposit():
    bone('root', None, (0, 0, 0)); bone('hoard', 'root', (0, 0, 0))
    cluster('hoard', (0, 0, 0), (.05, 1, .05), 34, ['gold', 'gold', 'rose', 'gold', 'gold', 'rose'], .75, .5); cluster('hoard', (4, 0, 5), (.5, 1, .6), 20, ['violet', 'gold'], .5, 2)
    for a in range(6): t = a / 6 * math.tau; box('root', [math.sin(t) * 9 - 5, -2, math.cos(t) * 9 - 4], [10, 5 + a % 2 * 2, 8], 'slab', [math.cos(t) * 20, 0, -math.sin(t) * 20], vein=a % 2 == 0)
    spin = {('hoard', 'scale'): lambda t: [1 + .04 * S(math.tau / 2 * t)] * 3}
    return 'gold_deposit', {'idle': clip(2, True, spin), 'grow': clip(.6, False, {('hoard', 'scale'): lambda t: [.3 + .7 * ease(t, 0, .4)] * 2 + [.3 + .7 * ease(t, 0, .4)], ('root', 'position'): lambda t: [0, -30 * (1 - ease(t, 0, .35)), 0]})}

# ---------------------------------------------------------------- Cindervow, the Forest's Witness
# Charcoal wood, pine-black hide, warm copper-orange runes; olive vines on raised geometry.
CINDER = ramp('080b0b 131a18 202a27 303f39 42504a 57635a 748173')
ROOT = ramp('14160c 262b14 3c4820 53622b 687b39 8b9a4b b0bd6b')
EMBER = ramp('341207 692510 b74712 ec681b ff9527 ffc558 fff1a3')

def cindervow():
    bone('root', None, (0,0,0)); bone('body','root',(0,76,0))
    bone('chest','body',(0,80,-28)); bone('hips','body',(0,73,32))
    bone('neck1','chest',(0,81,-35)); bone('neck2','neck1',(0,106,-46))
    bone('head','neck2',(0,119,-64)); bone('tail1','hips',(0,76,51))
    pairs('{s}ear','head',(12,123,-60))
    pairs('hoard{s}horn','head',(10,129,-57))
    for kind, parent, p, q, r in (
        ('front','chest',(16,75,-28),(15,40,-30),(15,12,-29)),
        ('back','hips',(15,72,36),(19,40,24),(17,14,39))):
        pairs('{s}'+kind+'leg',parent,p); pairs('{s}'+kind+'fore','{s}'+kind+'leg',q); pairs('{s}'+kind+'foot','{s}'+kind+'fore',r)
        limb('{s}'+kind+'leg',p,q,13 if kind=='front' else 17,17,'staghide',2)
        limb('{s}'+kind+'fore',q,r,8,10,'staghide',1)
        limb('{s}'+kind+'foot',r,(r[0],4,r[2]-3),7,9,'bark',1)
        for side,m in (('left',1),('right',-1)):
            x,y,z=r; b=side+kind+'foot'
            for toe in (-1,1): box(b,[m*x+toe*2.3-2,0,z-8],[4,5,11],'staghoof')
            box(b,[m*x-4.9,4,z-5],[9.8,5,8],'bark')
    # Chest is tall and deep. The rump tapers; no square horse silhouette.
    flank('chest',(0,79,-8),(0,82,-38),43,51,'staghide')
    flank('body',(0,75,25),(0,79,-12),43,37,'staghide')
    flank('hips',(0,74,48),(0,76,20),34,37,'staghide')
    flank('neck1',(0,81,-34),(0,107,-45),29,30,'staghide')
    flank('neck2',(0,105,-45),(0,121,-61),20,24,'staghide')
    # Dark bark collars, faceted and projecting. On each flank the amber glyphs are raised plates.
    for side,m in (('left',1),('right',-1)):
        def sx(x,w): return x if m>0 else -x-w
        for j,(b,y,z,w,h,length) in enumerate((('chest',70,-38,5,22,22),('body',64,-11,5,25,23),('hips',62,25,5,20,19))):
            x=20 if b!='hips' else 16
            box(b,[sx(x,w),y,z],[w,h,length],'bark',[0,0,6*m])
            box(b,[sx(x+4,2),y+3,z+3],[2,h-7,length-6],'runic',[0,0,6*m],glyph=j)
        # Neck fur/wood layered fringe, broken edging, angular jaw.
        for j in range(4):
            bar('neck1',(m*(12-j*.9),94+j*5,-39-j*2),(m*(14-j*.5),84+j*5,-42-j*3),5,7,'bark',1)
        box('head',[sx(10,5),115,-81],[5,12,17],'bark',[0,-m*9,0])
        box('head',[sx(12,3),120,-79],[3,4,7],'ember')
        box('head',[sx(14,2),120.3,-78.5],[2,2.2,2.5],'ember')
        box('head',[sx(5,2),110,-93],[2,2,4],'staghoof')
        ear=side+'ear'
        bar(ear,(m*12,123,-60),(m*25,129,-57),6,5,'staghide',1)
        bar(ear,(m*24,129,-57),(m*30,130,-52),4,3,'bark',.5)
        bar(ear,(m*15,125,-61),(m*24,129,-58),3,2,'root',.2)
        # Nine branching tines, rather than a bull's simple horns. Bark at base, copper rune rings and fiery tips.
        horn='hoard'+side+'horn'
        path=[(m*9,130,-58),(m*18,140,-53),(m*27,148,-43),(m*35,163,-32),(m*41,178,-26)]
        for j,(a,b) in enumerate(zip(path,path[1:])):
            bar(horn,a,b,7-j,7-j,'bark',.9)
            mid=tuple((a[k]+b[k])*.5 for k in range(3)); bar(horn,mid,tuple(mid[k]+(b[k]-a[k])*.10 for k in range(3)),8-j,8-j,'ember',.2)
        branches=[(path[1],(m*25,150,-65),(m*29,160,-72)),(path[2],(m*39,153,-50),(m*44,164,-51)),
                  (path[2],(m*23,161,-39),(m*23,174,-42)),(path[3],(m*48,169,-32),(m*52,178,-29)),
                  (path[3],(m*32,174,-18),(m*33,184,-15))]
        for a,b,c in branches:
            bar(horn,a,b,4,4,'bark',.6); bar(horn,b,c,3,3,'bark',.6)
            tip=tuple(c[k]+(c[k]-b[k])*.18 for k in range(3)); bar(horn,tuple((b[k]+c[k])*.5 for k in range(3)),tip,2.6,2.6,'ember',.2)
        # Vines cross the bark and wrap down the shoulder; separate geometry, not decals.
        for i,(b,pts) in enumerate((
            ('chest',[(m*13,104,-25),(m*21,96,-32),(m*25,87,-27),(m*22,74,-20),(m*24,63,-30)]),
            ('body',[(m*9,93,8),(m*21,85,0),(m*24,74,3),(m*21,66,12),(m*19,60,18)]),
            ('hips',[(m*10,91,33),(m*18,81,36),(m*21,74,45),(m*17,65,48)]))):
            for j,(a,c) in enumerate(zip(pts,pts[1:])):
                bar(b,a,c,3.3,3.3,'root',.7)
                # each leaf has a dark root and a lit stem running through a separate moss-green shape.
                p=tuple((a[k]+c[k])*.5 for k in range(3)); q=(p[0]+m*(5+j%2),p[1]-4,p[2]+(-1)**j*7)
                bar(b,p,q,5,1.8,'leaf',.4)
    # Skull, muzzle, forehead sigil; a short deer tail and tall flowing chest mane.
    flank('head',(0,121,-62),(0,116,-82),25,23,'staghide')
    flank('head',(0,116,-80),(0,113,-96),15,13,'staghide')
    box('head',[-6.5,109,-99],[13,9,5],'staghoof')
    box('head',[-7,122,-86],[14,7,13],'runic',[9,0,0],glyph=1)
    box('chest',[-10,61,-47],[20,34,5],'runic',[10,0,0],glyph=2)
    bar('tail1',(0,76,50),(0,80,62),12,10,'staghide',1)
    bar('tail1',(0,80,62),(0,75,69),7,7,'bark',1)
    R,P='rotation','position'
    A={}
    A['idle']=clip(4,True,{('chest','scale'):lambda t:[1+.012*S(math.tau*t/4),1+.014*S(math.tau*t/4),1],('head',R):lambda t:[3*S(t*math.tau/4),5*S(t*math.tau/4),0],('tail1',R):lambda t:[0,9*S(t*math.tau/4),0]})
    gait={('body',P):lambda t:[0,1.4*abs(S(t*math.tau/1.4)),0],('neck1',R):lambda t:[-3*S(t*math.tau/1.4),0,0]}
    for side in ('left','right'):
        for leg in ('front','back'):
            phase=0 if (side=='left')==(leg=='front') else math.pi
            gait[(side+leg+'leg',R)]=(lambda phase:lambda t:[30*S(t*math.tau/1.4+phase),0,0])(phase)
            gait[(side+leg+'fore',R)]=(lambda phase:lambda t:[-30*max(0,S(t*math.tau/1.4+phase)),0,0])(phase)
            gait[(side+leg+'foot',R)]=(lambda phase:lambda t:[10*S(t*math.tau/1.4+phase),0,0])(phase)
    A['walk']=clip(1.4,True,gait)
    A['gore']=clip(1.5,False,{('neck1',R):lambda t:[40*pulse(t,0,.43,.65)-36*pulse(t,.42,.8,1.5),0,0],('head',R):lambda t:[-18*pulse(t,.45,.8,1.5),0,0],('body',P):lambda t:[0,0,-12*pulse(t,.4,.8,1.5)]})
    A['stamp']=clip(1.9,False,{('body',R):lambda t:[-27*pulse(t,0,.82,1.12),0,0],('body',P):lambda t:[0,13*pulse(t,0,.8,1.12),0],('{s}frontleg',R):lambda t:[-41*pulse(t,0,.8,1.12),0,0],('{s}frontfore',R):lambda t:[52*pulse(t,0,.8,1.12),0,0],('head',R):lambda t:[19*pulse(t,.7,1.1,1.9),0,0]})
    for name,length in [('rootwake',2.5),('witness',5)]:
        A[name]=clip(length,False,{('neck1',R):lambda t,L=length:[-14*pulse(t,0,.6,L),0,0],('head',R):lambda t,L=length:[-10*pulse(t,0,.6,L),3*S(10*t)*pulse(t,.1,.7,L),0],('hoard{s}horn','scale'):lambda t,L=length:[1+.08*pulse(t,0,L*.72,L)]*3,('tail1',R):lambda t:[0,18*S(t*6),0]})
    def fall(t): return ease(t,0,1)
    down={('body',P):lambda t:[0,-32*fall(t),0],('body',R):lambda t:[0,0,7*fall(t)],('{s}frontleg',R):lambda t:[-40*fall(t),0,7*fall(t)],('{s}frontfore',R):lambda t:[68*fall(t),0,0],('{s}backleg',R):lambda t:[-38*fall(t),0,0],('{s}backfore',R):lambda t:[45*fall(t),0,0],('neck1',R):lambda t:[28*fall(t),0,0],('head',R):lambda t:[18*fall(t),0,4*fall(t)]}
    A['shattered']=clip(2,False,down)
    A['arrive']=clip(2.2,False,{('root','scale'):lambda t:[max(.02,ease(t,0,.65))]*3,('head',R):lambda t:[-18*pulse(t,.6,1.3,2.2),0,0]})
    A['death']=clip(5.5,False,{**down,('body',R):lambda t:[0,0,75*ease(t,1,4)],('body',P):lambda t:[0,-32*fall(t)-8*ease(t,1,4),0]})
    return 'cindervow',A

NACRE = ramp('526779 8196a9 a9becd cadce4 e1eced f3f8f6 fffffc')
NAVY = ramp('080f24 14233d 1f3456 304b6d 49688a 718ca5 a8bdd1')

def nacreveil():
    bone('root',None,(0,0,0)); bone('body','root',(0,52,3))
    bone('chest','body',(0,54,-25)); bone('hips','body',(0,50,30))
    bone('neck1','chest',(0,60,-36)); bone('head','neck1',(0,67,-58))
    bone('jaw','head',(0,60,-58)); bone('hoard','body',(0,76,8))
    flank('body',(0,52,30),(0,56,-22),66,44,'nacre')
    flank('hips',(0,48,51),(0,52,24),48,36,'nacre')
    flank('chest',(0,54,-12),(0,59,-40),54,40,'navy')
    flank('neck1',(0,59,-32),(0,67,-58),34,30,'nacre')
    flank('head',(0,68,-49),(0,68,-69),37,27,'nacre')
    flank('head',(0,67,-65),(0,63,-96),23,17,'nacre')
    flank('head',(0,64,-93),(0,61,-103),16,11,'navy')
    flank('jaw',(0,60,-62),(0,55,-95),21,9,'navy')
    flank('jaw',(0,55,-91),(0,58,-102),15,7,'nacre')
    for side,m in (('left',1),('right',-1)):
        def pos(p): return (m*p[0],p[1],p[2])
        def sx(x,w): return x if m>0 else -x-w
        # White, overlapping cheek shields reveal the dark mouth slit and bright ice-blue eyes.
        bar('head',pos((15,71,-52)),pos((12,68,-79)),7,10,'navy',1)
        box('head',[sx(14,3),67,-69],[3,5,10],'spark',[0,m*7,0])
        bar('head',pos((16,75,-50)),pos((12,72,-71)),7,5,'nacre',1)
        box('head',[sx(7,2),63,-98],[2,3,4],'navy')
        for z in (-72,-79,-86):
            bar('jaw',pos((7,59,z)),pos((7,62,z-1)),2.8,2.8,'nacre',.4)
        # Chitin overlapping the sides, with raised ridges at each seam.
        for i,z in enumerate((-29,-11,8,27,41)):
            b='chest' if i==0 else 'hips' if i>=3 else 'body'
            x=22 if i in (0,4) else 29
            bar(b,pos((x,66,z-8)),pos((x+3,43,z+3)),7,15,'navy',1)
            bar(b,pos((x+2,68,z-8)),pos((x+4,49,z+1)),7,12,'nacre',1)
        # Eight independent, three-jointed, bowed limbs. Ivory scutes over navy joints.
        for i,(z,kz,fz) in enumerate(((-32,-57,-72),(-12,-31,-39),(11,22,30),(33,55,72))):
            p=pos((24,54,z));q=pos((56+(-1 if i in (0,3) else 5),74,kz))
            r=pos((75,12,fz));t=pos((83,1,fz+(-4 if i<2 else 4)))
            leg=side+'leg'+str(i); shin=leg+'_shin'; foot=leg+'_foot'
            bone(leg,'body',p);bone(shin,leg,q);bone(foot,shin,r)
            flank(leg,p,q,14,13,'navy',1)
            pp=tuple(p[k]+(q[k]-p[k])*.12 for k in range(3)); qq=tuple(p[k]+(q[k]-p[k])*.87 for k in range(3))
            bar(leg,pp,qq,12,17,'nacre',1)
            flank(shin,q,r,10,12,'navy',1)
            joint=tuple(q[k]+(r[k]-q[k])*.33 for k in range(3))
            bar(shin,q,joint,11,14,'nacre',1)
            low=tuple(q[k]+(r[k]-q[k])*.72 for k in range(3))
            bar(shin,low,r,7,10,'nacre',.6)
            bar(foot,r,t,7,8,'navy',.6)
            bar(foot,t,pos((86,0,fz+(-7 if i<2 else 7))),4,5,'nacre',.4)
            box(leg,[q[0]-5,q[1]-4,q[2]-5],[10,8,10],'navy')
    # Mineral growths are individual angled hexagonal prisms, with multiple crystal shoulders.
    for seed,(p,d,size) in enumerate((((0,75,-16),(0,1,-.3),28),((0,77,14),(0,1,.1),40),((0,69,43),(0,1,.35),24),((19,68,7),(.65,1,0),26),((-19,68,7),(-.65,1,0),25))):
        cluster('hoard',p,d,size,['glass','glass','glass','glass'],.55,seed+3)
    R,P='rotation','position'; A={}
    A['idle']=clip(4,True,{('body','scale'):lambda t:[1+.012*S(t*math.tau/4),1+.018*S(t*math.tau/4),1],('head',R):lambda t:[2*S(t*math.tau/4),5*S(t*math.tau/4),0]})
    gait={('body',P):lambda t:[0,1.2*abs(S(t*math.tau/1.2)),0],('head',R):lambda t:[2*S(t*math.tau/1.2),0,0]}
    for side in ('left','right'):
        for i in range(4):
            name=side+'leg'+str(i); phase=0 if ((i%2==0)==(side=='left')) else math.pi; m=1 if side=='left' else -1
            gait[(name,R)]=(lambda p,m:lambda t:[0,18*S(t*math.tau/1.2+p),m*9*max(0,S(t*math.tau/1.2+p))])(phase,m)
            gait[(name+'_shin',R)]=(lambda p,m:lambda t:[0,0,-m*20*max(0,S(t*math.tau/1.2+p))])(phase,m)
    A['walk']=clip(1.2,True,gait)
    A['bite']=clip(1.6,False,{('neck1',R):lambda t:[-14*pulse(t,0,.45,.65)+18*pulse(t,.5,.8,1.6),0,0],('jaw',R):lambda t:[-36*pulse(t,.14,.65,.85),0,0],('body',P):lambda t:[0,0,-8*pulse(t,.42,.8,1.6)]})
    pinch={('body',P):lambda t:[0,8*pulse(t,0,.8,1.1),0]}
    for i in (0,1):
        pinch[('{s}leg'+str(i),R)]=lambda t:[0,-32*pulse(t,0,.9,1.3),24*pulse(t,0,.8,1.1)]
        pinch[('{s}leg'+str(i)+'_shin',R)]=lambda t:[0,50*pulse(t,.4,1.1,2),-22*pulse(t,0,.8,1.1)]
    A['pincer']=clip(2,False,pinch)
    for name,L in [('prism',2.9),('kaleidoscope',5.2)]:
        A[name]=clip(L,False,{('head',R):lambda t,L=L:[-18*pulse(t,0,L*.64,L),8*S(t*4)*pulse(t,.2,L*.6,L),0],('hoard','scale'):lambda t,L=L:[1+.07*pulse(t,0,L*.66,L)]*3,('body',P):lambda t,L=L:[0,3*pulse(t,0,L*.65,L),0]})
    crouch={('body',P):lambda t:[0,-20*ease(t,0,.8),0],('neck1',R):lambda t:[14*ease(t,0,.8),0,0],('head',R):lambda t:[18*ease(t,0,.8),0,0]}
    for i in range(4):
        crouch[('{s}leg'+str(i),R)]=lambda t:[0,0,15*ease(t,0,.8)]
        crouch[('{s}leg'+str(i)+'_shin',R)]=lambda t:[0,0,-24*ease(t,0,.8)]
    A['cracked']=clip(3,False,crouch)
    A['arrive']=clip(2.2,False,{('root','scale'):lambda t:[max(.02,ease(t,0,.75))]*3,('head',R):lambda t:[-10*pulse(t,.6,1.3,2.2),0,0]})
    A['death']=clip(6.5,False,{**crouch,('body',R):lambda t:[0,0,38*ease(t,1,5)],('body',P):lambda t:[0,-20*ease(t,0,.8)-10*ease(t,1,5),0]})
    return 'nacreveil',A

BEASTS = (aurelith, deposit, ohmen, cindervow, nacreveil)

# ---------------------------------------------------------------- items, recipe, loot, names
def shard_icon(d, p, q, w, r):
    """A little crystal from p to q: dark edge, lit left side, bright tip."""
    l = math.dist(p, q); ux, uy = (q[0] - p[0]) / l, (q[1] - p[1]) / l; nx, ny = -uy, ux; s = (p[0] + ux * l * .72, p[1] + uy * l * .72)
    d.polygon([(p[0] + nx * w, p[1] + ny * w), (s[0] + nx * w, s[1] + ny * w), q, (s[0] - nx * w, s[1] - ny * w), (p[0] - nx * w, p[1] - ny * w)], fill=r[3], outline=r[1])
    d.line([(p[0] + ux, p[1] + uy), (s[0], s[1])], fill=r[5]); d.point([(round(q[0] - ux * 2), round(q[1] - uy * 2))], fill=r[6])
def icon(name):
    im = Image.new('RGBA', (16, 16)); d = ImageDraw.Draw(im)
    if name == 'down_payment':                                # one enormous coin with a violet eye
        d.ellipse([1, 1, 14, 14], fill=GOLD[3], outline=GOLD[0]); d.arc([2, 2, 13, 13], 150, 300, fill=GOLD[6]); d.arc([2, 2, 13, 13], 330, 120, fill=GOLD[1]); d.ellipse([4, 4, 11, 11], fill=GOLD[2], outline=GOLD[4])
        d.polygon([(7, 4), (8, 4), (10, 7), (10, 8), (8, 11), (7, 11), (5, 8), (5, 7)], fill=VIOLET[3], outline=VIOLET[1]); d.line([(7, 6), (7, 8)], fill=VIOLET[6]); d.point((8, 6), fill=VIOLET[5])
    elif name == 'spare_change':
        shard_icon(d, (5, 13), (3, 5), 1.6, ROSE); shard_icon(d, (11, 13), (13, 6), 1.6, GOLD); shard_icon(d, (8, 14), (8, 1), 2.1, GOLD); d.line([(4, 14), (12, 14)], fill=SLAB[2]); d.line([(6, 15), (10, 15)], fill=SLAB[0])
    elif name == 'loose_wire':
        d.line([(2, 13), (5, 14), (7, 11), (5, 8), (8, 6), (11, 8)], fill=(122, 66, 44, 255), width=3); d.line([(2, 13), (5, 14), (7, 11), (5, 8), (8, 6), (11, 8)], fill=(226, 146, 104, 255))
        d.line([(11, 8), (12, 5), (14, 6), (14, 2)], fill=SPARK[3], width=2); d.line([(11, 8), (12, 5), (14, 6), (14, 2)], fill=SPARK[6]); d.point([(9, 3), (15, 9), (12, 11)], fill=SPARK[4])
    elif name == 'main_breaker':                              # a switch that is a heart: lightning glass in an iron cradle
        d.rounded_rectangle([1, 5, 14, 15], 2, fill=STONE[2], outline=STONE[0]); d.line([(3, 6), (12, 6)], fill=STONE[5]); d.rectangle([4, 9, 11, 13], fill=STONE[0]); d.line([(5, 11), (7, 10), (8, 12), (10, 11)], fill=SPARK[5]); d.point([(2, 7), (13, 7), (2, 13), (13, 13)], fill=STONE[6])
        shard_icon(d, (7.5, 8), (7.5, 0), 2.4, SPARK); shard_icon(d, (4, 7), (2, 2), 1.3, SPARK); shard_icon(d, (11, 7), (13, 2), 1.3, SPARK)
    elif name == 'ember_root':
        d.line([(2,13),(5,9),(6,5),(9,2)],fill=ROOT[1],width=4); d.line([(2,13),(5,9),(6,5),(9,2)],fill=ROOT[4],width=2)
        d.line([(5,9),(11,6),(14,2)],fill=EMBER[2],width=3); d.line([(5,9),(11,6),(14,2)],fill=EMBER[5])
        d.line([(6,9),(10,12),(13,12)],fill=ROOT[3],width=2); d.point([(4,6),(9,5),(12,3)],fill=EMBER[6])
    elif name == 'cinderheart':
        d.polygon([(7,1),(12,3),(14,8),(12,12),(8,15),(3,12),(1,7),(4,3)],fill=CINDER[2],outline=CINDER[0])
        d.polygon([(7,3),(10,5),(11,8),(8,12),(5,9),(5,5)],fill=EMBER[4],outline=EMBER[1])
        d.line([(7,4),(6,7),(8,9),(8,11)],fill=EMBER[6],width=2)
        d.line([(2,7),(4,6),(5,11),(9,13),(13,10)],fill=ROOT[4],width=2); d.point([(3,4),(11,5)],fill=ROOT[6])
    elif name == 'prism_shard':
        shard_icon(d,(5,14),(10,1),3,SPARK); d.line([(5,12),(9,4)],fill=NACRE[6]); d.point([(2,5),(13,11)],fill=SPARK[5])
    elif name == 'prismheart':
        d.polygon([(7,1),(12,3),(15,8),(12,13),(8,15),(3,12),(1,7),(4,2)],fill=NAVY[2],outline=NAVY[0])
        d.line([(2,7),(4,3),(7,2)],fill=NACRE[5],width=2); d.line([(9,13),(13,10),(13,6)],fill=NACRE[4],width=2)
        shard_icon(d,(5,12),(8,2),2.8,SPARK); shard_icon(d,(10,11),(13,5),1.5,SPARK)
    else:                                                     # the heart, still in its crust
        shard_icon(d, (5, 11), (1, 4), 1.6, GOLD); shard_icon(d, (10, 11), (14, 4), 1.6, GOLD); shard_icon(d, (7.5, 13), (7.5, 0), 2.6, VIOLET); shard_icon(d, (5, 13), (4, 6), 1.3, VIOLET); shard_icon(d, (10, 13), (11, 6), 1.3, VIOLET)
        d.polygon([(1, 11), (4, 10), (6, 12), (9, 12), (11, 10), (14, 11), (12, 15), (3, 15)], fill=SLAB[2], outline=SLAB[0]); d.line([(4, 12), (6, 14)], fill=GOLD[4]); d.line([(10, 13), (12, 12)], fill=GOLD[4]); d.point([(7, 13), (8, 13)], fill=SLAB[5])
    return im
NAMES = {'itemGroup.eternia.mythical': 'Eternia • Mythical Beasts', 'entity.eternia.aurelith': 'Aurelith, the Living Hoard', 'entity.eternia.gold_deposit': 'Deposit',
         'item.eternia.down_payment': 'Down Payment', 'item.eternia.spare_change': 'Spare Change', 'item.eternia.trust_fund': 'Trust Fund',
         'entity.eternia.ohmen': 'Ohmen, the Short Circuit', 'item.eternia.loose_wire': 'Loose Wire', 'item.eternia.main_breaker': 'Main Breaker', 'entity.eternia.cindervow': 'Cindervow, the Forest’s Witness', 'item.eternia.ember_root': 'Ember Root', 'item.eternia.cinderheart': 'Cinderheart', 'entity.eternia.nacreveil': 'Nacreveil, the Prism Weaver', 'item.eternia.prism_shard': 'Prism Shard', 'item.eternia.prismheart': 'Prismheart'}
def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, indent=2, ensure_ascii=False) + '\n')
def goods():
    data = ASSETS.parents[1] / 'data/eternia'; (ASSETS / 'textures/item/mythical').mkdir(parents=True, exist_ok=True)
    for name in ('down_payment', 'spare_change', 'trust_fund', 'loose_wire', 'main_breaker', 'ember_root', 'cinderheart', 'prism_shard', 'prismheart'):
        icon(name).save(ASSETS / f'textures/item/mythical/{name}.png')
        write(ASSETS / f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'eternia:item/{name}'}})
        write(ASSETS / f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'eternia:item/mythical/{name}'}})
    def pool(item, low, high): return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': item, **({} if low == high == 1 else {'modifier': [{'type': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': low, 'max': high}}]})}]}
    write(data / 'loot_table/entities/aurelith.json', {'type': 'minecraft:entity', 'pools': [pool('eternia:trust_fund', 1, 1), pool('eternia:spare_change', 12, 20), pool('minecraft:gold_block', 12, 24), pool('minecraft:amethyst_block', 8, 16)]})
    write(data / 'loot_table/entities/ohmen.json', {'type': 'minecraft:entity', 'pools': [pool('eternia:main_breaker', 1, 1), pool('eternia:loose_wire', 12, 20), pool('minecraft:copper_block', 16, 32), pool('minecraft:redstone_block', 12, 24)]})
    write(data / 'loot_table/entities/cindervow.json', {'type': 'minecraft:entity', 'pools': [pool('eternia:cinderheart',1,1), pool('eternia:ember_root',12,20), pool('minecraft:rooted_dirt',16,32), pool('minecraft:orange_dye',12,24)]})
    write(data / 'loot_table/entities/nacreveil.json', {'type': 'minecraft:entity', 'pools': [pool('eternia:prismheart',1,1), pool('eternia:prism_shard',12,20), pool('minecraft:amethyst_block',12,24), pool('minecraft:quartz_block',12,24)]})
    lang = ASSETS / 'lang/en_us.json'; words = json.loads(lang.read_text()); words.update(NAMES); lang.write_text(json.dumps(words, indent=2, ensure_ascii=False) + '\n')

def heated(atlas, level):
    swap = dict(zip(SPARK, HEATED[level])); out = atlas.copy(); out.putdata([swap.get(c, c) for c in atlas.get_flattened_data()] if hasattr(atlas, 'get_flattened_data') else [swap.get(c, c) for c in atlas.getdata()]); return out
def main():
    goods()
    out = ASSETS / 'textures/entity/mythical'; geos = ASSETS / 'geo/mythical'; moves = ASSETS / 'animations/mythical'
    for d in (out, geos, moves): d.mkdir(parents=True, exist_ok=True)
    for make in BEASTS:
        bones.clear(); by.clear(); boxes.clear(); name, clips = make(); atlas, heat, used = sheets()
        tall = next(s for s in (64, 128, 256, 512, 1024) if s >= used + 1)
        atlas, heat = atlas.crop((0, 0, TEX, tall)), heat.crop((0, 0, TEX, tall)); atlas.save(out / f'{name}.png')
        for level, floor in enumerate((228, 150, 80, 1)):     # emptier beasts shine only where the heat map is hottest
            glow = Image.new('RGBA', atlas.size); glow.paste(heated(atlas, level) if name == 'ohmen' else atlas, mask=heat.point(lambda v, f=floor: 255 if v >= f else 0)); glow.save(out / f'{name}_glow_{level}.png')
        geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.eternia.{name}', 'texture_width': TEX, 'texture_height': tall}, 'bones': bones}]}
        (geos / f'{name}.geo.json').write_text(json.dumps(geo, separators=(',', ':')) + '\n')
        (moves / f'{name}.animation.json').write_text(json.dumps({'format_version': '1.8.0', 'animations': clips}, separators=(',', ':')) + '\n')
        print(f'{name}: {len(bones)} bones, {len(boxes)} boxes, {len(clips)} moves, texture {TEX}x{tall} used to row {used}')

if __name__ == '__main__': main()
