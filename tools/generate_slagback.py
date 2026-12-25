#!/usr/bin/env python3
"""Slagback: a heavy, rock-plated fire dragon (sample body). Original geometry and pixels.

Run from anywhere: python tools/generate_slagback.py  (Pillow)
Keeps the 28 bones and parents of the shared dragon rig, so every dragon animation plays on it. The spine bones are
given a resting bend and the lower legs turn at the elbow and hock, so nothing on the body runs in a straight line.
Writes the model, its animations, the texture, and a glow texture holding only the molten pixels.
"""
import json, math
from pathlib import Path
from PIL import Image

ASSETS = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/eternia'
RIG = json.loads((ASSETS / 'geo/graybox_dragon.geo.json').read_text())['minecraft:geometry'][0]['bones']
NAME, TEX = 'slagback_dragon', 512
FACES = ('north', 'east', 'south', 'west', 'up', 'down')

# Dark to light. Shadows lean plum and highlights lean warm, so the molten colours stand out against the rock.
ROCK = ['1b1420', '2b2131', '3e3143', '554557', '70606e', '8b7a82', 'a6959a']
WARM = ['3a1620', '55202a', '7a3030', '9c4636']                    # rock lit by a crack beside it
EMBER = ['7a1512', 'c9301a', 'f4661c', 'ff9c2a', 'ffd257', 'fff3b4']
BELLY = ['4a1220', '741f22', 'a53622', 'd05c26', 'ea8a35', 'f8b655']
BONE = ['5f4a3c', '8d7354', 'b99d74', 'dcc698', 'f6ebcb']
WING = ['320d1c', '521220', '7a1a23', 'a62923', 'cf4322', 'ee6d24']
def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
GLOW = {rgb(c) for c in EMBER[1:]}

def patch(i, j, seed):
    """-1..1 in ragged clusters of a few pixels: tone changes that read as chipped stone, not as noise."""
    def cell(a, b, k): return ((a * 73856093 ^ b * 19349663 ^ (seed + k) * 83492791) >> 5) % 101 / 50 - 1
    j2 = j + (i // 2) % 2
    return .65 * cell((i + j // 2) // 4, j2 // 3, 1) + .35 * cell(i // 2, j // 2, 2)

def tone(ramp, v): return rgb(ramp[max(0, min(len(ramp) - 1, round(v)))])

bones = [{k: b[k] for k in ('name', 'parent', 'pivot') if k in b} for b in RIG]
by = {b['name']: b for b in bones}
cubes = []

def box(bone, o, s, mat, rot=None, piv=None, crack=(), faces=FACES):
    c = {'origin': [round(v, 3) for v in o], 'size': s}
    if rot: c.update(rotation=rot, pivot=piv or [o[i] + s[i] / 2 for i in range(3)])
    by[bone].setdefault('cubes', []).append(c)
    cubes.append((c, mat, set(crack), faces))

SWAP = {'east': 'west', 'west': 'east'}
def pair(bone, o, s, mat, rot=None, piv=None, crack=(), faces=FACES):
    """The same box on both sides. {side} in the bone name becomes left or right; +x is the left."""
    piv = piv or [o[i] + s[i] / 2 for i in range(3)]
    box(bone.replace('{side}', 'left'), o, s, mat, rot, piv, crack, faces)
    box(bone.replace('{side}', 'right'), [-o[0] - s[0], o[1], o[2]], s, mat,
        [rot[0], -rot[1], -rot[2]] if rot else None, [-piv[0], piv[1], piv[2]],
        [SWAP.get(f, f) for f in crack], [SWAP.get(f, f) for f in faces])

# Resting bend of the spine, in degrees: + dips the front of a bone (or lifts its rear), - does the opposite.
# The neck rises into an S and the head looks down it; the tail sinks from the hips, then lifts its club.
BEND = {'chest': 5, 'neck1': -38, 'neck2': -16, 'neck3': 14, 'neck4': 24, 'head': 21,
        'tail1': -24, 'tail2': 4, 'tail3': 24, 'tail4': 24}
JOINTS = {'frontfoot': (12.5, -11.5), 'backfoot': (8, 14)}     # y, z of the elbow and the hock

def round_part(b, z, l, w, lo, hi, mat='rock'):
    """A rounded length of body: a narrow tall box through a wide low one, so no corner is square."""
    h = hi - lo
    box(b, [-w * .34, lo, z], [round(w * .68, 1), h, l], mat)
    box(b, [-w / 2, lo + h * .2, z + .2], [w, round(h * .56, 1), l - .4], mat)

def roof(b, z, l, w, y, slope, crack=()):
    """Two plates leaning away from the spine, with a scute standing on the ridge between them."""
    pair(b, [-.6, y - 2.6, z], [round(w / 2 + 1.6, 1), 2.8, l], 'plate', [7, 0, slope], [0, y, z + l / 2], crack)

def ridge(b, z, y, h, w=2.4):
    box(b, [-w / 2, y - 1.5, z], [w, h, 3.6], 'stub', [30, 0, 0])

def limb(b, x, top, end, w, d, mat, extra=1, crack=(), out=0, tilt=0):
    """A leg segment from one joint to the next; joints are (y, z)."""
    l = math.hypot(top[0] - end[0], top[1] - end[1]) + extra
    pair(b, [x - w / 2 + out, top[0] - l + extra / 2, top[1] - d / 2], [w, round(l, 1), d], mat,
         [math.degrees(math.atan2(end[1] - top[1], top[0] - end[0])), 0, tilt], [x, top[0], top[1]], crack)

def model():
    for name, x in BEND.items(): by[name]['rotation'] = [x, 0, 0]
    for name, (y, z) in JOINTS.items():
        for side in ('left', 'right'): by[side + name]['pivot'][1:] = [y, z]
    # Torso: deep at the ribs, tucked in at the waist, full again at the hips.
    for z, l, w, lo, hi in ((-13, 8, 21, 10.5, 31.5), (-5.5, 8, 19.5, 12, 31), (2, 7, 16, 14.5, 29), (8.5, 8, 16.5, 14, 27.5)):
        round_part('body', z, l, w, lo, hi)
        box('body', [-w * .3, lo - .7, z + .5], [round(w * .6, 1), 3, l - .6], 'belly')
    for i, (z, w, y, sl) in enumerate(((-14, 18, 33.6, 27), (-7.5, 18, 33.2, 28), (-1, 16, 31.6, 30), (5, 14, 29.8, 31), (11, 13, 27.8, 30))):
        roof('body', z, 8.5, w, y, sl, ('up',) if i in (1, 3) else ())
        ridge('body', z + 3, y, (5.5, 5.5, 5, 4.5, 4)[i])
    # Ribs show as slanted plates that shrink toward the waist.
    for i, (z, h) in enumerate(((-10.5, 10), (-4.5, 9), (1, 7))):
        pair('body', [9 - i * .9, 24.5 - h, z], [2.4, h, 5], 'plate', [-14, 0, -9], crack=('east',) if i == 1 else ())
    # Chest: a keel in front, then two overlapping guards on each shoulder.
    round_part('chest', -24, 13, 20, 11, 31)
    box('chest', [-5, 11, -26.5], [10, 12, 5], 'plate', [-16, 0, 0], crack=('north',))
    pair('chest', [3.5, 13, -25.5], [5, 10, 4], 'plate', [-12, -24, 0])
    roof('chest', -22, 10, 17, 33, 26); ridge('chest', -19.5, 33, 5)
    pair('chest', [8.5, 21.5, -24], [4, 9.5, 12], 'plate', [-12, 0, -16], crack=('east',))
    pair('chest', [10.5, 17.5, -22], [3.2, 7, 9], 'plate', [-16, 0, -8])
    pair('chest', [10.5, 29.5, -20], [2.4, 4, 3.6], 'stub', [26, 0, 24])
    # Neck: round rings that narrow toward the head.
    for i, (z, w, lo, hi) in enumerate(((-31.5, 15, 17.5, 31), (-38, 12.5, 20, 32), (-45, 11, 22.5, 33), (-51, 10, 24, 33.5)), 1):
        b = f'neck{i}'
        round_part(b, z, 11.5, w, lo, hi)
        box(b, [-w * .28, lo - .8, z + .5], [round(w * .56, 1), 2.6, 9], 'belly')
        roof(b, z + .5, 7.5, w - 2, hi + 1.6, 30); ridge(b, z + 3, hi + 1.6, 4.5 - i * .4, 2)
    # Head: a blunt ram. One heavy brow slab shades the eyes, and the lower jaw carries tusks.
    box('head', [-6, 27, -58], [12, 8, 11], 'rock')
    box('head', [-4.5, 27.4, -64], [9, 5.4, 7], 'plate')
    box('head', [-3.5, 27.2, -67.5], [7, 4.2, 5], 'plate')
    box('head', [-7, 34, -60], [14, 3.5, 7], 'plate', [12, 0, 0])
    box('head', [-6, 34.6, -55], [12, 4, 8.5], 'plate', [6, 0, 0], crack=('up',))
    box('head', [-2, 31.5, -66], [4, 3, 8], 'plate', [20, 0, 0])
    box('head', [-1, 32, -66.6], [2, 3, 2.5], 'stub', [-20, 0, 0])
    pair('head', [5, 25.5, -53.5], [3, 7, 6], 'plate', [0, 14, 0], crack=('east',))
    pair('eyes', [4.7, 30.7, -58.4], [1.6, 2.4, 3.6], 'eye')
    pair('head', [2.7, 25.6, -67], [1, 2, 1], 'tooth')
    pair('head', [3.6, 25.8, -63], [1, 2, 1], 'tooth')
    box('lowerjaw', [-5, 23, -60], [10, 4, 8], 'plate')
    box('lowerjaw', [-4.2, 22.6, -66.5], [8.4, 3.6, 8], 'plate', [-6, 0, 0])
    box('lowerjaw', [-3.5, 26, -65], [7, .7, 11], 'throat')
    pair('lowerjaw', [3.7, 25, -66], [1.8, 3, 1.8], 'tusk', [0, 0, -14])
    pair('lowerjaw', [4.6, 27.4, -65.8], [1.2, 2.6, 1.2], 'tusk', [0, 0, 6])
    pair('lowerjaw', [4.2, 26, -60.5], [1.3, 2.4, 1.3], 'tusk')
    # Horns go out, then forward: made for ramming, not show.
    pair('{side}horn', [5, 34.5, -52.5], [6, 4.2, 5], 'horn', [0, 0, -12])
    pair('{side}horn', [9.5, 34.6, -57], [3.8, 3.8, 8], 'horn', [0, 0, 0])
    pair('{side}horn', [9.6, 35.4, -61.5], [2.8, 2.8, 5.5], 'horn', [-14, 12, 0])
    pair('{side}horn', [9.3, 36.6, -65], [1.6, 1.6, 4.5], 'horntip', [-22, 18, 0])
    # Tail: tapers all the way, then ends in a cracked, thorned boulder.
    for i, (z, w, lo, hi, l) in enumerate(((13, 14.5, 15, 27, 14), (25, 11, 16.5, 26, 13), (36, 8, 17.5, 24.5, 13), (47, 6, 18, 23, 10)), 1):
        b = f'tail{i}'
        round_part(b, z, l, w, lo, hi)
        box(b, [-w * .28, lo - .6, z + .5], [round(w * .56, 1), 2, l - 2], 'belly')
        for zz in ((z + .5, z + 6.5) if i < 4 else (z + .5,)):
            roof(b, zz, 7, w - 1.5, hi + 1.4, 31); ridge(b, zz + 2.5, hi + 1.4, 4.4 - i * .5, 2)
    box('tail4', [-4.5, 14.5, 56], [9, 12, 10], 'plate', crack=('up',))
    box('tail4', [-6.5, 16.5, 57], [13, 8, 8], 'plate', crack=('east', 'west'))
    box('tail4', [-4, 16.8, 64.5], [8, 7.4, 3.5], 'plate', crack=('south',))
    pair('tail4', [5.5, 19, 58.5], [4, 2.6, 2.6], 'horn', [0, -24, -10]); pair('tail4', [2.4, 25, 60], [2.4, 4, 2.4], 'horn', [20, 0, 20])
    pair('tail4', [2.6, 19, 66.5], [2.2, 2.2, 3.6], 'horn', [0, 24, 0])
    # Legs bend at every joint: elbow back and wrist forward in front; knee forward and hock back behind.
    fl, ff, bl, bf = ('{side}' + n for n in ('frontleg', 'frontfoot', 'backleg', 'backfoot'))
    limb(fl, 10, (24, -17.5), (12.5, -11.5), 7, 9.5, 'rock', 2)
    limb(fl, 10, (23, -17.5), (14, -12.8), 4, 8, 'plate', 0, out=2.4, tilt=3)
    pair(fl, [8.5, 11.5, -9.5], [3, 3, 4.5], 'stub', [-24, 0, 0])
    limb(ff, 10, (13, -11.8), (3.4, -17), 5.6, 6.4, 'rock', 2)
    limb(ff, 10, (12, -13.6), (4.5, -18.4), 6.6, 3.2, 'plate', 0, crack=('north',))
    limb(bl, 9.5, (22.5, 9.5), (12.5, 4.5), 8, 12, 'rock', 3)
    limb(bl, 9.5, (22, 9.5), (14.5, 5.6), 4.4, 10, 'plate', 2, crack=('east',), out=3, tilt=4)
    limb(bl, 9.5, (13, 5), (7.8, 13.6), 6, 6.6, 'rock', 2.5)
    pair(bl, [6.4, 10.5, -.4], [6.2, 5, 3.4], 'plate', [-18, 0, 0])
    limb(bf, 9.5, (8.6, 13.8), (2.6, 9.5), 4.8, 5, 'rock', 2.5)
    pair(bf, [8, 8, 14.5], [3, 3, 3.5], 'stub', [-20, 0, 0])
    for foot, x, z in ((ff, 10, -18), (bf, 9.5, 8.5)):
        pair(foot, [x - 3.4, .6, z - 2], [6.8, 3.4, 6.5], 'rock')
        for j in (-1, 0, 1):                # splayed toes, each with a knuckle and a hooked claw
            tx, turn = x + j * 2.7, -j * 16
            fwd = z - (4.6 if j else 5.6)
            pair(foot, [tx - 1.4, 0, fwd], [2.8, 2.8, 5.4], 'plate', [0, turn, 0], [tx, 0, z])
            pair(foot, [tx - .9, .3, fwd - 2.2], [1.8, 1.9, 2.8], 'claw', [0, turn, 0], [tx, 0, z])
            pair(foot, [tx - .5, 0, fwd - 3.8], [1, 1.2, 2.2], 'horntip', [0, turn, 0], [tx, 0, z])
        pair(foot, [x - .8, .4, z + 4], [1.6, 1.8, 2.6], 'horn')
    # Wings: a thick arm, three finger bones, and one flat membrane per joint.
    def rail(b, x1, z1, x2, z2, w, h, mat, y):
        ln = math.hypot(x2 - x1, z2 - z1)
        pair(b, [x1 - w / 2, y, z1], [w, h, round(ln, 2)], mat, [0, math.degrees(math.atan2(x2 - x1, z2 - z1)), 0], [x1, y, z1])
    wing, tip = '{side}wing', '{side}wingtip'
    rail(wing, 7, -7, 20, -15, 5, 4.5, 'plate', 27.4)
    rail(wing, 19, -14.5, 33, -8, 4.4, 4, 'plate', 27.6)
    pair(wing, [17, 26.8, -18], [6, 5.6, 6], 'plate', [0, 30, 0], crack=('up',))
    pair(wing, [19.2, 28.4, -20.5], [2.2, 2.2, 4], 'horn', [0, 15, 0])
    pair(wing, [19.2, 28.8, -23], [1.4, 1.4, 3], 'horntip', [0, 22, 0])
    rail(tip, 32, -8.5, 45, -11, 3.4, 3, 'plate', 28)
    rail(tip, 44, -11, 55, -5, 2.4, 2.2, 'horn', 28.4)
    for b, x1, z1, x2, z2, w in ((wing, 20, -14, 15, 17, 1.8), (wing, 31, -9, 28, 21, 1.8), (tip, 43, -10, 43, 15, 1.6)):
        rail(b, x1, z1, x2, z2, w, 1.2, 'rib', 28.9)
    pair(wing, [7, 29.5, -14], [25, 0, 38], 'web_in', faces=('up', 'down'))
    pair(tip, [32, 29.5, -11], [24, 0, 34], 'web_out', faces=('up', 'down'))

def trail(x):
    """Back edge of the membrane (z) at a distance x from the spine: scallops hung between the fingers."""
    ends = [(7, 13), (15, 18), (28, 22), (43, 16), (55, -4)]
    for (x1, z1), (x2, z2) in zip(ends, ends[1:]):
        if x1 <= x <= x2:
            t = (x - x1) / (x2 - x1)
            return z1 + (z2 - z1) * t - 5.5 * math.sin(math.pi * t)
    return -99

def lead(x): return -7 - (x - 7) * .55 if x < 20 else -14.5 + (x - 20) * .5 if x < 33 else -8.5 - (x - 33) * .18 if x < 45 else -11 + (x - 45) * .6

FINGERS = (((20, -14), (15, 17)), ((31, -9), (28, 21)), ((43, -10), (43, 15)))

def web(w, h, x0, z0, rootward):
    img = Image.new('RGBA', (w, h))
    for j in range(h):
        for i in range(w):
            x = x0 + (i + .5 if rootward else w - i - .5); z = z0 + j + .5
            left = trail(x) - z; arm = z - lead(x)
            if left < 0 or arm < 0: continue
            # Dark in the folds by the arm and fingers, bright where the skin stretches, burning at the edge.
            near = min(abs(x - (x1 + (x2 - x1) * (z - z1) / (z2 - z1))) for (x1, z1), (x2, z2) in FINGERS)
            v = .4 + min(1, arm / 24) * 2.6 + min(near, 5) * .3 - (.9 if near < 1.6 else 0) + .55 * patch(int(x * 1.4), int(z) // 3, 5)
            if left < 5: v += (5 - left) * .45
            c = rgb(EMBER[3]) if left < 1 else rgb(EMBER[2]) if left < 2 + patch(int(x), 0, 8) * .8 else tone(WING, v)
            img.putpixel((i, j), c)
    return img

def crack(img, w, h, seed):
    """One jagged split across the face, white-hot in the middle, warming the rock along both lips."""
    if w < 5 or h < 5: return
    along = w >= h; n, m = (w, h) if along else (h, w)
    kinks = ((0, 2, -1, 1), (1, -1, 2, -1), (-1, 1, -2, 1), (2, 0, 1, -2))[seed % 4]; amp = max(1, m // 5)
    def bend(a):                 # straight runs between four kinks
        t = a / (n - 1) * 3; k = min(2, int(t)); return round((kinks[k] + (kinks[k + 1] - kinks[k]) * (t - k)) * amp * .6)
    mid = m // 2; heat = {}
    def hot(a, b, v):
        q = (a, b) if along else (b, a)
        if 0 <= q[0] < w and 0 <= q[1] < h: heat[q] = max(v, heat.get(q, 0))
    for a in range(n):
        f = 1 - abs(a - (n - 1) / 2) / (n / 2); v = 1.6 + 3.4 * f
        hot(a, mid + bend(a), v)
        if f > .3: hot(a, mid + bend(a) + 1, v - 1.6)
        if f > .75: hot(a, mid + bend(a) - 1, v - 2.4)
    at = n // 3
    for k in range(1, max(3, m // 2)): hot(at + k, mid + bend(at) - k, 3.4 - k * .5)
    at = 2 * n // 3
    for k in range(1, max(2, m // 3)): hot(at - k, mid + bend(at) + 1 + k, 2.8 - k * .6)
    for j in range(h):
        for i in range(w):
            if (i, j) in heat: img.putpixel((i, j), tone(EMBER, heat[i, j])); continue
            d = min(abs(i - x) + abs(j - y) for x, y in heat)
            if d <= 2: img.putpixel((i, j), tone(WARM, (2.6 if d == 1 else 1.2) + patch(i, j, seed)))

def paint(w, h, mat, face, crk, seed):
    img = Image.new('RGBA', (w, h))
    facing = {'up': .9, 'down': -1.3}.get(face, 0)
    for j in range(h):
        for i in range(w):
            down = j / max(1, h - 1) if facing == 0 else .4      # sides fall into shade toward the ground
            chip = patch(i, j, seed)
            if mat == 'eye': c = rgb(EMBER[5 if j == 0 else 4 if j == 1 else 3])
            elif mat == 'throat': c = tone(EMBER, 1.6 + chip)
            elif mat in ('claw', 'horntip'):                     # cooling from the point back to the root
                t = {'up': 1 - j / max(1, h - 1), 'down': 1 - j / max(1, h - 1), 'east': i / max(1, w - 1),
                     'west': 1 - i / max(1, w - 1), 'north': 1, 'south': 0}[face]
                c = tone(EMBER, (.3 if mat == 'claw' else 2.2) + 2 * t + (.4 if face == 'up' else 0))
            elif mat in ('tusk', 'tooth'): c = tone(BONE, 3.6 - 2.4 * down + (.5 if i == 0 else 0) + facing)
            elif mat == 'belly':                                 # overlapping scutes, each lit at its front lip
                k = j % 4; c = tone(BELLY, (4.4, 3.2, 2.2, .8)[k] + .9 * chip + (facing + 1 if face == 'down' else -.6))
            elif mat == 'rock':                                  # the body under the plates: scales in shadow
                row = j // 3; seam = j % 3 == 2 or (i + row * 2) % 5 == 4
                c = tone(ROCK, 2.7 - 1.5 * down + facing * .7 + .7 * chip - (1.1 if seam else 0) + (.6 if j % 3 == 0 and not seam else 0))
            else:                                                # plates, horns and stubs
                v = {'plate': 3.4, 'stub': 4.2, 'horn': 3.1, 'rib': 2.6}[mat] - 1.7 * down + facing + 1.05 * chip
                if j == 0: v += 1.5 if chip > -.5 else .5        # worn, lit lip
                elif j == 1 and chip > .2: v += .6
                if j == h - 1 and h > 2: v -= 1.4                # shadow under the edge
                if i == 0 and w > 3: v += .5
                if i == w - 1 and w > 3: v -= .8
                c = tone(ROCK, v)
            img.putpixel((i, j), c)
    if crk: crack(img, w, h, seed)
    return img

def main():
    model()
    atlas = Image.new('RGBA', (TEX, TEX)); x = y = 1; shelf = 0
    seen = {}
    for n, (c, mat, crk, faces) in enumerate(cubes):
        sx, sy, sz = c['size']; c['uv'] = {}
        # Mirrored boxes follow each other; the right one reuses the seed so both sides match.
        key = (tuple(c['size']), mat, abs(c['origin'][0] + sx / 2), c['origin'][1], c['origin'][2]); seed = seen.setdefault(key, len(seen) % 11)
        right = c['origin'][0] + sx / 2 < -.01
        for face, (fw, fh) in zip(FACES, ((sx, sy), (sz, sy), (sx, sy), (sz, sy), (sx, sz), (sx, sz))):
            if face not in faces or fw <= 0 or fh <= 0: continue
            w, h = max(1, math.ceil(fw)), max(1, math.ceil(fh))
            if mat.startswith('web'):
                skin = web(w, h, abs(c['origin'][0]) - (sx if right else 0), c['origin'][2], not right)
                if face == 'down': skin = skin.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
            else:
                skin = paint(w, h, mat, SWAP.get(face, face) if right else face, face in crk, seed)
                if right: skin = skin.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
            if x + w + 1 > TEX: x, y, shelf = 1, y + shelf + 1, 0
            if y + h + 1 > TEX: raise ValueError('atlas is full')
            atlas.paste(skin, (x, y)); c['uv'][face] = {'uv': [x, y], 'uv_size': [w, h]}
            x += w + 1; shelf = max(shelf, h)
    glow = Image.new('RGBA', (TEX, TEX))
    for i in range(TEX):
        for j in range(TEX):
            if (p := atlas.getpixel((i, j))) in GLOW: glow.putpixel((i, j), p)
    geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
        'identifier': 'geometry.eternia.' + NAME, 'texture_width': TEX, 'texture_height': TEX,
        'visible_bounds_width': 9, 'visible_bounds_height': 5, 'visible_bounds_offset': [0, 1.5, 0]}, 'bones': bones}]}
    (ASSETS / f'geo/{NAME}.geo.json').write_text(json.dumps(geo, separators=(',', ':')) + '\n')
    (ASSETS / f'animations/{NAME}.animation.json').write_bytes((ASSETS / 'animations/graybox_dragon.animation.json').read_bytes())
    atlas.save(ASSETS / f'textures/entity/{NAME}.png'); glow.save(ASSETS / f'textures/entity/{NAME}_glow.png')
    print(len(cubes), 'boxes,', len(atlas.getcolors(9999)) - 1, 'colours, atlas used to row', y + shelf)

if __name__ == '__main__': main()
