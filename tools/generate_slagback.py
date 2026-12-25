#!/usr/bin/env python3
"""Slagback: a heavy, rock-plated fire dragon (sample body). Original geometry and pixels.

Run from anywhere: python tools/generate_slagback.py  (Pillow)
Keeps the 28 bones, parents and pivots of the shared dragon rig, so every dragon animation plays on it.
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

def model():
    # Barrel body under a shell of overlapping slabs.
    box('body', [-9, 12, -12], [18, 15, 27], 'rock')
    for z in (-11, -4, 3, 10): box('body', [-7.5, 10.4, z], [15, 4, 6.6], 'belly')
    for i, (z, w, y) in enumerate([(-13, 20, 29.5), (-5, 22, 28), (3, 21, 26), (11, 17, 24)]):
        box('body', [-w / 2, y - 1, z], [w, 6, 10], 'plate', [9, 0, 0], crack=('up',) if i in (1, 2) else ())
        pair('body', [w / 2 - 2.5, 16.5, z + .5], [3, 10, 8], 'plate', [0, 0, 10], crack=('east',) if i == 1 else ())
        pair('body', [w / 2 - 6, y + 4, z + 3.5], [3, 3.5, 4], 'stub', [24, 0, 0])
    box('body', [-7.5, 24, -10], [15, 5, 16], 'rock')
    # Chest: the widest part, with a breastplate and two-layer shoulder guards.
    box('chest', [-10.5, 13, -24], [21, 15, 14], 'rock')
    box('chest', [-7.5, 10, -26], [15, 13, 5], 'plate', [-8, 0, 0], crack=('north',))
    box('chest', [-9, 26, -23], [18, 6.5, 13], 'plate', [16, 0, 0])
    box('chest', [-6, 31, -19], [12, 3.5, 9], 'plate', [14, 0, 0])
    pair('chest', [2, 34, -16], [2.6, 3.5, 4], 'stub', [24, 0, 0])
    pair('chest', [9.5, 19.5, -24.5], [6, 11, 15], 'plate', [0, 0, 14], crack=('east',))
    pair('chest', [11.5, 28, -21], [3, 4, 5], 'stub', [18, 0, -20])
    # Thick, short-looking neck in armoured rings.
    for i, (z, w, y, h) in enumerate([(-31, 14, 19, 11), (-38, 13, 20.5, 10.5), (-44, 12, 22, 10), (-50, 11, 23.5, 9.5)], 1):
        b = f'neck{i}'
        box(b, [-w / 2, y, z], [w, h, 10], 'rock')
        box(b, [-w / 2 + 2, y - 1, z + 1], [w - 4, 2, 7], 'belly')
        box(b, [-w / 2 - 1, y + h - 3, z + 1], [w + 2, 4.5, 7.5], 'plate', [10, 0, 0])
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
    # Tail ending in a cracked boulder.
    for i, (z, w, y, h, l) in enumerate([(14, 15, 15.5, 11, 13), (26, 12, 16.5, 9, 12), (37, 9, 17.3, 7.5, 12), (48, 7, 17.8, 6, 9)], 1):
        b = f'tail{i}'
        box(b, [-w / 2, y, z], [w, h, l], 'rock')
        box(b, [-w / 2 + 2, y - .8, z + .5], [w - 4, 2, l - 2], 'belly')
        for zz in ((z + .5, z + 6.5) if i < 4 else (z + .5,)):
            box(b, [-w / 2 - 1, y + h - 2.5, zz], [w + 2, 4, 7], 'plate', [10, 0, 0])
    box('tail4', [-6.5, 15, 56], [13, 10, 11], 'plate', crack=('up', 'east', 'west', 'south'))
    box('tail4', [-4, 23, 58], [8, 4, 7], 'plate', [0, 12, 0])
    pair('tail4', [5, 17, 58], [4.5, 6, 7], 'plate', [0, -10, 0], crack=('east',))
    box('tail4', [-3.5, 17.5, 65.5], [7, 6, 3.5], 'plate')
    # Pillar legs with wide feet and molten claws.
    for limb, x, z, w, top, d in (('front', 10.5, -17, 8, 21, 9), ('back', 10, 9, 9, 22, 11)):
        leg, foot = '{side}' + limb + 'leg', '{side}' + limb + 'foot'
        pair(leg, [x - w / 2, 7.5, z - d / 2], [w, top - 7.5, d], 'rock')
        if limb == 'back': pair(leg, [x + 1.5, 11, z - 6.5], [5, 12, 13], 'plate', [0, 0, 7], crack=('east',))
        else: pair(leg, [x + 1, 10, z - 5], [4.5, 9, 10], 'plate', [0, 0, 4])
        pair(foot, [x - w / 2 + .4, 2, z - d / 2 + .6], [w - .8, 8, d - 1.2], 'rock')
        pair(foot, [x - w / 2 - .5, 5.5, z - d / 2 - 1.2], [w + 1, 6, 3.5], 'plate', [-8, 0, 0], crack=('north',))
        pair(foot, [x - w / 2 - 1, 0, z - d / 2 - 2], [w + 2, 4, d + 2], 'plate')
        for j in (-1, 0, 1):
            pair(foot, [x + j * (w / 2 - .4) - 1.1, .1, z - d / 2 - 4], [2.2, 2.4, 3], 'claw')
            pair(foot, [x + j * (w / 2 - .4) - .6, 0, z - d / 2 - 6], [1.2, 1.4, 2.5], 'horntip')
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
