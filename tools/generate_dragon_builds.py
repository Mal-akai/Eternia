#!/usr/bin/env python3
"""Dragon builds and elements: the BUILD decides a dragon's size and shape. The ELEMENT decides its colours, its skin and
the features it evolved for the place it lives.

Four original bodies times twelve elements. Run from anywhere: python tools/generate_dragon_builds.py  (Pillow)
Every body keeps the 28 bones and parents of the shared dragon rig, so every dragon animation plays on it; joints sit
where each body needs them, and the spine has a resting bend so nothing runs in a straight line from head to tail.
Writes a model, a texture and a glow texture (the shining pixels only) for each build and element.
To change a body edit BUILDS; for a colour edit ELEMENTS; for how an element lives and looks edit HABITATS.
"""
import json, math, sys
from pathlib import Path
from PIL import Image
from creature_materials import material_detail

ASSETS = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/eternia'
RIG = json.loads((ASSETS / 'geo/graybox_dragon.geo.json').read_text())['minecraft:geometry'][0]['bones']
TEX, TALL = 512, 1024
FACES = ('north', 'east', 'south', 'west', 'up', 'down')

def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

# ---- Colours. Per element: hide, glow, belly and wing, each as dark / middle / light. ----
ELEMENTS = {
    'fire':      None,      # drawn by hand below
    'ice':       ('16233f 4f7196 d3e6ee', '1d5f9c 4fd0f2 f2ffff', '3f6a92 8fc0d8 eef9fb', '17305e 2f79b5 9fe3f5'),
    'light':     ('7d6a6c dccdb8 fffdf2', 'c07a1c ffd34f fffbe0', '7a4614 d9942a ffe07a', '9a5c1c f0c060 fffbea'),
    'darkness':  ('0d0a14 2f2740 7d6f94', '4a1280 b13df0 f5cfff', '1d1030 4b2a6b 9562b8', '12081f 47166e a63ad6'),
    'air':       ('28566e 74c0c4 f4fff6', '148f9c 5cf2dc f6fff6', '6f9fa6 c4e8da ffffff', '1d6c8a 4fc9c8 e2fff0'),
    'earth':     ('2c1f18 75583c c4a878', '3f6b1c 9ccc3a eeffa8', '4d3a22 947345 d8bd84', '3a2417 7a4d28 bd8f45'),
    'lightning': ('15132f 3d3a72 9a93c4', 'b8780c ffdc2e fffcd0', '43356f 8a68a8 e8c86a', '1e1450 5a35a8 f0c23c'),
    'water':     ('0b2338 1f6080 7fc4cc', '0c6ea8 2fd4e8 e6ffff', '2b6f86 6fbfc0 daf5e2', '0a2f5c 1379a8 4fe0d8'),
    'thunder':   ('1a2036 4a587c a9bbd8', '3563c9 8fc4ff ffffff', '4d5a70 93a3b8 e2eaf2', '1d2450 4660b0 a6d0fa'),
    'acid':      ('1c2a1c 48602c a9b45c', '6d8a0a d4f21e fdffc0', '5b5e16 a5ab2e eef08a', '2f3a0a 7d9414 d8ea3c'),
    'psychic':   ('2a1238 74407f d9a3cf', '9c1f8c ff6fd0 fff0fb', '6a2f6c b86aa8 f6cbe2', '3c1056 a13a9c ff94cf'),
    'poison':    ('12241c 2f5f42 8fb887', '3c8a18 86f03c f0ffc4', '3a2350 75489a c593dc', '241038 663093 b05fd6'),
}
FIRE = {
    # Shadows lean plum and highlights lean warm, so the molten colours stand out against the rock.
    'ROCK': '1b1420 2b2131 3e3143 554557 70606e 8b7a82 a6959a', 'WARM': '3a1620 55202a 7a3030 9c4636',
    'EMBER': '7a1512 c9301a f4661c ff9c2a ffd257 fff3b4', 'BELLY': '4a1220 741f22 a53622 d05c26 ea8a35 f8b655',
    'BONE': '5f4a3c 8d7354 b99d74 dcc698 f6ebcb', 'WING': '320d1c 521220 7a1a23 a62923 cf4322 ee6d24',
}
CLOUD = ['5d6b8c', '8e9dba', 'b9c6da', 'dde6f0', 'ffffff']
MOSS = ['26361a', '3b5420', '567329', '7c9738', 'abc05a']
def ramp(three, n):
    a, b, c = (rgb(h)[:3] for h in three.split()); out = []
    for i in range(n):
        t = i / (n - 1) * 2; p, q, f = (a, b, t) if t <= 1 else (b, c, t - 1)
        out.append('%02x%02x%02x' % tuple(round(u + (v - u) * f) for u, v in zip(p, q)))
    return out

HOME = None      # the habitat being drawn
def use(element):
    """Loads an element's colour ramps, dark to light, for the painting code."""
    g = globals(); three = ELEMENTS[element]; g['HOME'] = HABITATS[element]
    if three is None:
        for name, line in FIRE.items(): g[name] = line.split()
    else:
        hide, glow, belly, wing = three
        g.update(ROCK=ramp(hide, 7), EMBER=ramp(glow, 6), BELLY=ramp(belly, 6), WING=ramp(wing, 6), BONE=FIRE['BONE'].split())
        dark, lit = rgb(g['ROCK'][1]), rgb(g['EMBER'][1])          # hide lit by a crack beside it
        g['WARM'] = ['%02x%02x%02x' % tuple(round(u + (v - u) * f) for u, v in zip(dark[:3], lit[:3])) for f in (.2, .4, .62, .85)]
    g['GLOW'] = {rgb(c) for c in EMBER[1:]}

def patch(i, j, seed):
    """-1..1 in ragged clusters of a few pixels: tone changes that read as chipped stone, not as noise."""
    def cell(a, b, k): return ((a * 73856093 ^ b * 19349663 ^ (seed + k) * 83492791) >> 5) % 101 / 50 - 1
    j2 = j + (i // 2) % 2
    return .65 * cell((i + j // 2) // 4, j2 // 3, 1) + .35 * cell(i // 2, j // 2, 2)

def tone(ramp, v): return rgb(ramp[max(0, min(len(ramp) - 1, round(v)))])

# ---- Building blocks ----
bones, by, cubes = [], {}, []

def box(bone, o, s, mat, rot=None, piv=None, crack=(), faces=FACES):
    c = {'origin': list(o), 'size': list(s)}
    if rot: c.update(rotation=list(rot), pivot=list(piv or [o[i] + s[i] / 2 for i in range(3)]))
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

def bar(bone, p, q, w, h, mat, both=True, extra=.6):
    """A box running from point p to point q; its far end is the tip."""
    d = [q[i] - p[i] for i in range(3)]; l = math.dist(p, q)
    rot = [math.degrees(math.asin(-d[1] / l)), math.degrees(math.atan2(-d[0], -d[2])), 0]
    (pair if both else box)(bone, [p[0] - w / 2, p[1] - h / 2, p[2] - l], [w, h, l + extra], mat, rot, p)

def curve(bone, points, sizes, mats, both=True):
    for i, (p, q) in enumerate(zip(points, points[1:])): bar(bone, p, q, *sizes[i], mats[min(i, len(mats) - 1)], both)

def thorn(bone, p, q, w, both=True):
    """A spike in two steps: a stout root and a thin hot point."""
    m = [p[i] + (q[i] - p[i]) * .55 for i in range(3)]
    bar(bone, p, m, w, w, 'horn', both); bar(bone, m, q, w * .55, w * .55, 'horntip', both)

def round_part(b, z, l, w, lo, hi, mat='rock'):
    """A rounded length of body: a narrow tall box through a wide low one, so no corner is square."""
    h = hi - lo
    box(b, [-w * .34, lo, z], [w * .68, h, l], mat)
    box(b, [-w / 2, lo + h * .2, z + .2], [w, h * .56, l - .4], mat)

def roof(b, z, l, w, y, slope, thick, crack=()):
    """Two plates leaning away from the spine."""
    if thick: pair(b, [-.6, y - thick + .2, z], [w / 2 + 1.6, thick, l], 'plate', [7, 0, slope], [0, y, z + l / 2], crack)

def build_ridge(b, z, y, size, style):
    """What stands along the spine: blunt scutes, blades, tall spikes or a low sail."""
    if style == 'scute': box(b, [-1.2, y - 1.5, z], [2.4, 5.2 * size, 3.6], 'stub', [30, 0, 0])
    elif style == 'blade':
        box(b, [-.7, y - 1.5, z], [1.4, 6 * size, 3.4], 'blade', [42, 0, 0]); box(b, [-.4, y + 2.6 * size, z + 3.2 * size], [.8, 3.4 * size, 2], 'horn', [58, 0, 0])
    elif style == 'spike':
        box(b, [-1.5, y - 1.5, z], [3, 5.5 * size, 4], 'horn', [28, 0, 0]); box(b, [-.8, y + 2.6 * size, z + 1.8 * size], [1.4, 4.2 * size, 1.8], 'horn', [40, 0, 0])
    elif style == 'sail': box(b, [-.4, y - 1, z - 1], [.8, 4.4 * size, 5.4], 'fin', [16, 0, 0])

def fan(bone, p, tips, thick, wide, mat='fin', both=True, flat=False):
    """Rays spreading from one point and overlapping into a web: fins, frills, flukes and feather tufts."""
    for i, q in enumerate(tips):
        t = thick + i * .08                               # a hair of difference keeps crossing rays from flickering
        bar(bone, p, q, *((wide, t) if flat else (t, wide)), mat, both)

def grow(b, i, z, y, size, style):
    """What an element grows along the spine in place of the build's own scutes, blades or spikes."""
    if style == 'fin': box(b, [-.35, y - 1.5, z - 1.6], [.7, 7.4 * size, 7], 'fin', [20, 0, 0])
    elif style == 'ribbon': box(b, [-.3, y - 1, z - 1.4], [.6, 4 * size, 7], 'fin', [30, 0, 0])
    elif style == 'shard':
        for x, h, lean, turn in ((0, 7.4, 26, 0), (1.7, 5, 14, -24), (-1.7, 4.4, 34, 24)):
            box(b, [x - .9, y - 1.6, z + .4], [1.8, h * size * (1 if i % 2 else .8), 1.8], 'gem', [lean, 0, turn], [x, y - 1, z + 1.3])
    elif style == 'plume':
        for x, turn in ((0, 0), (1.3, -18), (-1.3, 18)):
            box(b, [x - .9, y - 1, z], [1.8, (6.8 if x == 0 else 5) * size, .8], 'quill', [52, 0, turn], [x, y - 1, z])
    elif style == 'moss':
        k = i % 3
        box(b, [-2, y - 1.4, z], [4, 2.8 * size, 4.4], 'stub', [10, 12 * (k - 1), 0]); box(b, [-2.3, y - 1.4 + 2.5 * size, z - .3], [4.6, 1.2, 5], 'moss', [10, 12 * (k - 1), 0])
        if k == 0: box(b, [.3, y + 2 * size, z + 1.5], [.9, 3.4 * size, .9], 'twig', [8, 0, -14]); box(b, [-.6, y + 5 * size, z + .6], [2.8, 1.8, 2.8], 'leaf', [8, 0, -14])
        if k == 1: box(b, [-1.2, y + 2 * size, z + 1.4], [.9, 2 * size, .9], 'tooth'); box(b, [-2, y + 3.8 * size, z + .6], [2.5, 1.1, 2.5], 'cap')
    elif style == 'rod': box(b, [-.7, y - 1.4, z], [1.4, 5 * size, 1.6], 'horn', [34, 0, 0]); box(b, [-.4, y + 2.6 * size, z + 2.2 * size], [.8, 5.2 * size, .8], 'spark', [18, 0, 0])
    elif style == 'sac':
        for x, zz, w in ((-1.6, 0, 3.4), (1.7, 1.8, 2.6), (.2, 3.6, 2)): w *= .75 + .3 * size; box(b, [x - w / 2, y - 1.2, z + zz - w / 2], [w, w, w], 'sac', [10, 20, 0])
    elif style == 'thorn': pair(b, [.9, y - 1.8, z], [1.1, 4.6 * size, 1.5], 'horn', [44, 0, -24]); pair(b, [2.4 * size, y + .8 * size, z + 2.4 * size], [.7, 3 * size, .8], 'spark', [62, 0, -20])
    elif style == 'vertebra': box(b, [-1.4, y - 1.6, z - .4], [2.8, 2.6, 4], 'bone'); box(b, [-.6, y - .4, z + .8], [1.2, 6 * size, 1.7], 'bone', [34, 0, 0])
    elif style == 'puff': box(b, [-2.6, y - 1.8, z - 1], [5.2, 3.8 * size, 5.4], 'cloud', [0, 14 * (i % 3 - 1), 0]); pair(b, [1.2, y - 2.6, z], [3.4, 3 * size, 4], 'cloud', [0, 20, -16])

def limb(b, x, top, end, w, d, mat, extra=1, crack=(), out=0, tilt=0):
    """A leg segment from one joint to the next; joints are (y, z)."""
    l = math.hypot(top[0] - end[0], top[1] - end[1]) + extra
    pair(b, [x - w / 2 + out, top[0] - l + extra / 2, top[1] - d / 2], [w, l, d], mat,
         [math.degrees(math.atan2(end[1] - top[1], top[0] - end[0])), 0, tilt], [x, top[0], top[1]], crack)

ROW = [0]
def ridge(b, z, y, size, style):
    """The spine: the element's own growth, or the build's if the element has none."""
    ROW[0] += 1
    if HOME['spine'] is None: build_ridge(b, z, y, size, style)
    else: grow(b, ROW[0], z, y, size * {'scute': .9, 'sail': .72, 'blade': .95, 'spike': 1.2}[style], HOME['spine'])

# ---- Heads, all drawn around the shared skull joint at (0, 30, -48) ----
def tank_head():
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

def blitzer_head():
    """A narrow dart: long thin snout, cheek fins, and horns laid straight back."""
    box('head', [-3.6, 27.4, -57], [7.2, 6.4, 10], 'rock')
    box('head', [-2.8, 27.6, -63], [5.6, 4, 7], 'plate', [4, 0, 0])
    box('head', [-2, 27.4, -68], [4, 2.8, 6], 'plate', [3, 0, 0])
    pair('head', [1.2, 32.4, -59], [2.8, 1.6, 9], 'plate', [9, 6, 10])
    pair('eyes', [2.6, 30.4, -57.6], [1.4, 1.5, 3.6], 'eye', [8, 0, 0])
    pair('head', [3.4, 27.6, -52], [.8, 5, 7], 'fin', [0, 28, -14]); pair('head', [3.2, 25.6, -50], [.8, 3.4, 6], 'fin', [-14, 24, 10])
    for z in (-67, -64, -61): pair('head', [1.4, 26.4, z], [.8, 1.5, .8], 'tooth')
    box('lowerjaw', [-2.6, 25.2, -61], [5.2, 2.2, 8], 'plate'); box('lowerjaw', [-1.7, 25.4, -66.8], [3.4, 1.6, 7], 'plate')
    box('lowerjaw', [-1.6, 27, -65], [3.2, .4, 10], 'throat')
    for s, x in (('{side}horn', 2.6),):
        curve(s, [(x, 33, -50), (x + 1.4, 35.4, -43), (x + 2, 36.4, -36), (x + 1.4, 36.6, -31)], [(2, 2), (1.5, 1.5), (1, 1)], ['horn', 'horn', 'horntip'])

def reaver_head():
    """A hunter's skull: hooked snout, sabre fangs, and horns that hook up and forward like scythes."""
    box('head', [-4.6, 27, -57.5], [9.2, 7.6, 10.5], 'rock')
    box('head', [-3.6, 27.6, -64.5], [7.2, 4.8, 8], 'plate', [5, 0, 0])
    box('head', [-2.7, 26.6, -68.4], [5.4, 4.4, 5], 'plate', [-10, 0, 0]); box('head', [-1.4, 25, -69], [2.8, 3, 2], 'horn', [-16, 0, 0])
    pair('head', [1.6, 33.2, -60.5], [3.6, 2, 12], 'plate', [12, 8, 14])
    box('head', [-1.4, 33, -62], [2.8, 2.4, 12], 'plate', [8, 0, 0], crack=())
    pair('eyes', [3.5, 30.6, -58.2], [1.5, 1.9, 3.6], 'eye', [10, 0, 0])
    pair('head', [4.2, 26, -53], [2, 5.4, 6], 'plate', [0, 16, 0], crack=('east',))
    pair('head', [2.6, 22.2, -66.4], [1.3, 5.4, 1.5], 'tusk', [12, 0, 0])
    for z in (-63.5, -61, -58.5): pair('head', [3, 25.8, z], [.9, 2, .9], 'tooth')
    box('lowerjaw', [-3.6, 23.8, -61], [7.2, 3, 8.6], 'plate'); box('lowerjaw', [-2.6, 23.8, -67], [5.2, 2.6, 7], 'plate', [-4, 0, 0])
    box('lowerjaw', [-2.4, 26.4, -65], [4.8, .5, 11], 'throat'); box('lowerjaw', [-.8, 20.8, -65.5], [1.6, 3.6, 2], 'horn', [-24, 0, 0])
    pair('lowerjaw', [4, 24, -55.5], [1.2, 2.2, 6], 'horn', [-10, 26, 0])
    curve('{side}horn', [(3.6, 34, -50), (6.4, 37.6, -45), (8.4, 42.4, -44.6), (8.6, 46.4, -48.4), (7.4, 47.6, -53.4)],
          [(3, 3), (2.6, 2.6), (2, 2), (1.3, 1.3)], ['horn', 'horn', 'horn', 'horntip'])
    curve('{side}horn', [(4.4, 31.4, -49), (7, 31.6, -44), (8, 32.8, -39.6)], [(1.8, 1.8), (1.1, 1.1)], ['horn', 'horntip'])

def powerhouse_head():
    """A king's head: broad skull, a crown of horns, and a beard of spikes."""
    box('head', [-6.2, 26.4, -58.5], [12.4, 9, 11.5], 'rock')
    box('head', [-4.8, 27, -65.5], [9.6, 6, 8], 'plate', [4, 0, 0]); box('head', [-3.8, 26.8, -70], [7.6, 5, 6], 'plate')
    box('head', [-1.8, 32, -69], [3.6, 2.6, 12], 'plate', [12, 0, 0])
    pair('head', [1.8, 34.4, -61], [5.4, 2.6, 13], 'plate', [10, 8, 14], crack=('up',))
    pair('eyes', [4.9, 30.8, -59], [1.7, 2.2, 4], 'eye', [8, 0, 0])
    pair('head', [5.4, 25, -54.5], [2.6, 7.4, 7], 'plate', [0, 14, 0], crack=('east',))
    pair('head', [2.7, 24.2, -69], [1.3, 3.4, 1.4], 'tusk')
    for z in (-66, -63, -60): pair('head', [3.7, 25, z], [1.1, 2.4, 1.1], 'tooth')
    box('lowerjaw', [-5, 22.4, -62], [10, 4, 9.5], 'plate'); box('lowerjaw', [-3.8, 22.4, -69], [7.6, 3.4, 8.5], 'plate', [-4, 0, 0])
    box('lowerjaw', [-3.4, 26, -67.5], [6.8, .6, 13], 'throat'); pair('lowerjaw', [3.4, 25, -67.6], [1.3, 3, 1.3], 'tusk')
    pair('lowerjaw', [1.6, 18.6, -66], [1.7, 4.6, 2], 'horn', [-26, 0, 0]); pair('lowerjaw', [3.4, 18.8, -60], [1.7, 4.4, 2], 'horn', [-32, 0, 0])
    curve('{side}horn', [(4, 35.5, -51), (8.4, 39.6, -46), (11.6, 45.4, -42.5), (12, 51.4, -42), (10.6, 56, -44.4)],
          [(4.2, 4.2), (3.6, 3.6), (2.7, 2.7), (1.7, 1.7)], ['horn', 'horn', 'horn', 'horntip'])
    curve('{side}horn', [(5.6, 32.6, -50), (11, 34, -44.6), (14, 37.6, -40), (14.6, 41, -38)], [(3, 3), (2.3, 2.3), (1.4, 1.4)], ['horn', 'horn', 'horntip'])
    curve('{side}horn', [(5.8, 28, -50), (10, 27, -45.4), (12.4, 27.6, -41)], [(2.4, 2.4), (1.4, 1.4)], ['horn', 'horntip'])
    for i, z in enumerate((-55, -51)): box('head', [-1.2, 36, z], [2.4, 5.5 + i, 2.6], 'horn', [26, 0, 0])

# ---- Tail ends, drawn from the end of the last tail bone at (0, 20, 56) ----
def club():
    box('tail4', [-4.5, 14.5, 56], [9, 12, 10], 'plate', crack=('up',)); box('tail4', [-6.5, 16.5, 57], [13, 8, 8], 'plate', crack=('east', 'west'))
    box('tail4', [-4, 16.8, 64.5], [8, 7.4, 3.5], 'plate', crack=('south',))
    pair('tail4', [5.5, 19, 58.5], [4, 2.6, 2.6], 'horn', [0, -24, -10]); pair('tail4', [2.4, 25, 60], [2.4, 4, 2.4], 'horn', [20, 0, 20])
    pair('tail4', [2.6, 19, 66.5], [2.2, 2.2, 3.6], 'horn', [0, 24, 0])

def arrow():
    curve('tail4', [(0, 20, 54), (0, 20.4, 62), (0, 21.4, 68)], [(1.8, 1.8), (1.1, 1.1)], ['horn', 'horntip'], False)
    pair('tail4', [.4, 19.8, 56], [6, .8, 7], 'fin', [0, -34, 0], [.4, 20, 57]); box('tail4', [-.4, 20.4, 55], [.8, 5.6, 7], 'fin', [30, 0, 0])

def scythe():
    curve('tail4', [(0, 20, 54), (0, 21.6, 60), (0, 25.6, 65), (0, 31.4, 67), (0, 36.4, 65)], [(2.6, 5), (1.8, 7), (1.2, 6), (.8, 3.2)], ['blade', 'blade', 'blade', 'horntip'], False)
    curve('tail4', [(1, 20, 56), (5, 20.6, 60), (6.6, 22, 65)], [(2, 2), (1.2, 1.2)], ['horn', 'horntip'])

def mace():
    round_part('tail4', 54, 8, 9, 15, 25, 'plate'); box('tail4', [-3, 17, 61.5], [6, 6, 3], 'plate')
    for a in ((2.5, 24, 57, 5, 30, 61), (4, 20, 57, 10.4, 21, 62), (2.5, 16.4, 57, 5, 11.4, 61)): thorn('tail4', a[:3], a[3:], 2.6)
    thorn('tail4', (0, 20, 63), (0, 21, 72), 3.2, False)

def wings(crk):
    # Wings: a thick arm, three finger bones, and one flat membrane per joint.
    wing, tip = '{side}wing', '{side}wingtip'
    def rail(b, x1, z1, x2, z2, w, h, mat, y):
        ln = math.hypot(x2 - x1, z2 - z1)
        pair(b, [x1 - w / 2, y, z1], [w, h, round(ln, 2)], mat, [0, math.degrees(math.atan2(x2 - x1, z2 - z1)), 0], [x1, y, z1])
    rail(wing, 7, -7, 20, -15, 5, 4.5, 'plate', 27.4)
    rail(wing, 19, -14.5, 33, -8, 4.4, 4, 'plate', 27.6)
    pair(wing, [17, 26.8, -18], [6, 5.6, 6], 'plate', [0, 30, 0], crack=crk)
    pair(wing, [19.2, 28.4, -20.5], [2.2, 2.2, 4], 'horn', [0, 15, 0])
    pair(wing, [19.2, 28.8, -23], [1.4, 1.4, 3], 'horntip', [0, 22, 0])
    rail(tip, 32, -8.5, 45, -11, 3.4, 3, 'plate', 28)
    rail(tip, 44, -11, 55, -5, 2.4, 2.2, 'horn', 28.4)
    if HOME['wing'] == 'feather':                         # a second, shorter row of feathers over the first
        for i in range(9):
            x = 9 + i * 2.6; pair(wing, [x, 30.2 + i % 2 * .15, -12 + abs(i - 4) * .5], [2.9, .5, 15 - i * .3], 'quill', [-4, 0, 0])
        for i in range(7):
            x = 33 + i * 2.8; pair(tip, [x, 30 + i % 2 * .15, -9], [3, .5, 12 - i * .9], 'quill', [-4, 0, 0])
    for b, x1, z1, x2, z2, w in () if HOME['wing'] == 'feather' else ((wing, 20, -14, 15, 17, 1.8), (wing, 31, -9, 28, 21, 1.8), (tip, 43, -10, 43, 15, 1.6)):
        rail(b, x1, z1, x2, z2, w, 1.2, 'rib', 28.9)
    pair(wing, [7, 29.5, -14], [25, 0, 38], 'web_in', faces=('up', 'down'))
    pair(tip, [32, 29.5, -11], [24, 0, 34], 'web_out', faces=('up', 'down'))


# ---- The builds. Lengths are in model pixels; `size` is how large the finished dragon stands. ----
# torso and chest: (z, length, width, bottom, top). neck and tail: (length, width, height, bend in degrees).
# A minus bend raises the front of the neck, or sinks the tail; plus does the opposite. Leg joints are (y, z).
BUILDS = {
    'tank': dict(       # defence: fat, low and plated
        chest=(-24, 13, 24, 9, 32), torso=((-13, 8, 26.5, 7.5, 32), (-5.5, 8, 27.5, 6.6, 31.5), (2, 7, 25, 8, 30), (8.5, 8, 22, 10, 28)),
        neck_at=(23.5, -21), neck=((5.5, 18.5, 14.5, -24), (5.5, 17, 13.5, -12), (5, 15.5, 12.5, 8), (5, 14, 12, 14)), head=(tank_head, 1.02, 14),
        tail_at=(19.5, 14), tail=((10, 18, 14, -20), (9, 14, 11, 0), (9, 10.5, 8.5, 22), (8, 8, 6.5, 24)), end=(club, 1.1),
        front=((21, -17.5), (11, -12), (3.6, -16.5)), back=((20, 9), (11, 4.5), (6.8, 12.5), (2.6, 9)), leg_x=12, leg_w=(8.6, 9.8), foot=1.2,
        skull=(6, 36.4, 22.8, -66.5, 1), wing=.86, plates=3.2, ridge='scute', guards=1.15, cracks=True),
    'blitzer': dict(    # speed: thin, lean and all tail
        chest=(-22, 11, 11.5, 15.5, 29), torso=((-12, 8, 10.5, 17, 28.6), (-5, 8, 9.2, 18.6, 28), (2, 7, 7.8, 20, 27.2), (8, 7, 8.8, 19.2, 26.8)),
        neck_at=(24, -20), neck=((8.5, 7.6, 8.4, -38), (8.5, 6.2, 6.8, -14), (8, 5.4, 6, 16), (8, 5, 5.6, 22)), head=(blitzer_head, .95, 16),
        tail_at=(23, 13), tail=((14, 7, 6.8, -16), (15, 5.2, 5.2, -2), (15, 3.8, 3.8, 14), (14, 2.6, 2.6, 12)), end=(arrow, 1),
        front=((24, -16.5), (14, -10.5), (3.4, -17)), back=((24.5, 8.5), (15, 2.5), (9, 13), (2.4, 8)), leg_x=5.6, leg_w=(3.6, 4.6), foot=.72,
        skull=(3.4, 33.6, 25.3, -67, .72), wing=1, plates=0, ridge='sail', guards=0, cracks=False),
    'reaver': dict(     # attack: normal size, fit, and bladed everywhere
        chest=(-24, 13, 17, 12, 31.5), torso=((-13, 8, 15.5, 13.4, 31), (-5.5, 8, 13.6, 15.4, 30), (2, 7, 11.4, 17.4, 28.6), (8.5, 8, 13.2, 16, 28)),
        neck_at=(24.5, -21.5), neck=((7.5, 11.5, 11.6, -36), (7, 10, 10, -14), (7, 8.8, 9, 14), (6.5, 8, 8.6, 20)), head=(reaver_head, 1.02, 18),
        tail_at=(22, 14), tail=((12, 10.4, 10.4, -22), (12, 7.8, 8.2, 0), (12, 5.6, 6.2, 20), (11, 4, 4.6, 18)), end=(scythe, 1),
        front=((24, -17.5), (12.5, -11), (3.4, -17)), back=((23.5, 9.5), (13, 3.8), (8, 13.8), (2.6, 9)), leg_x=8.2, leg_w=(5.6, 7), foot=.95,
        skull=(4.4, 35.2, 23.8, -67.5, .92), wing=1.06, plates=1.8, ridge='blade', guards=.85, cracks=True),
    'powerhouse': dict( # all-round: the alpha, huge and muscular under a crown of horns
        chest=(-25, 14, 26, 11, 37), torso=((-13, 8, 23.5, 12.4, 35.5), (-5.5, 8, 21, 14, 34), (2, 7, 18, 16, 32), (8.5, 8, 20, 14.6, 31)),
        neck_at=(27.5, -22.5), neck=((8, 18, 17.5, -40), (7.5, 15.6, 15.4, -16), (7.5, 13.8, 13.8, 14), (7, 12.6, 12.6, 24)), head=(powerhouse_head, 1.06, 18),
        tail_at=(24, 14), tail=((14, 16.6, 15.6, -24), (14, 12.6, 12, 0), (13, 9.4, 9.2, 20), (12, 6.8, 6.8, 20)), end=(mace, 1.05),
        front=((27, -18.5), (14.5, -12), (3.8, -18)), back=((25.5, 9.5), (14.5, 3.6), (8.8, 14.6), (2.8, 9.5)), leg_x=12, leg_w=(8.8, 10.4), foot=1.25,
        skull=(6, 37, 22.5, -69, 1.25), wing=1.24, plates=2.6, ridge='spike', guards=1.2, cracks=True),
}
MOVES = {}      # bone -> (from, to, scale): parts drawn at a fixed spot, then carried to where this build needs them

def carry(names, start, end, scale):
    for n in names:
        MOVES[n] = (start, end, scale)
        by[n]['pivot'] = [round((by[n]['pivot'][i] - start[i]) * scale + end[i], 3) for i in range(3)]

def model(b, element):
    use(element); b = dict(b, plates=b['plates'] * HOME['plates']); ROW[0] = 0
    bones.clear(); by.clear(); cubes.clear(); MOVES.clear()
    bones.extend({k: (list(v) if k == 'pivot' else v) for k, v in q.items() if k in ('name', 'parent', 'pivot')} for q in RIG)
    by.update({q['name']: q for q in bones})
    hot = lambda *f: f if b['cracks'] else ()
    known = {'skull': b['skull'], 'chest': b['chest'], 'torso': b['torso'], 'build': b}
    # Torso, with a belly of scutes and plates down both sides of the spine.
    for i, (z, l, w, lo, hi) in enumerate(b['torso']):
        round_part('body', z, l, w, lo, hi)
        box('body', [-w * .3, lo - .7, z + .5], [w * .6, 3, l - .6], 'belly')
        nxt = b['torso'][min(i + 1, 3)]
        for k, (zz, ww, y) in enumerate(((z - .5, w, hi), (z + 3.6, (w + nxt[2]) / 2, (hi + nxt[4]) / 2))):
            if b['plates'] and k and i == 3: continue
            roof('body', zz, 8 if b['plates'] > 2 else 6, ww * .84, y + b['plates'] * .75, 27 + i, b['plates'], hot('up') if i in (1, 3) and not k else ())
            ridge('body', zz + 2, y + b['plates'] * .75, 1 - i * .08, b['ridge'])
        if b['plates'] and i < 3:       # ribs, shrinking toward the waist
            h = (hi - lo) * .46
            pair('body', [w / 2 - 1.5, lo + (hi - lo) * .7 - h, z + 1.5], [2.3, h, 5], 'plate', [-14, 0, -9], crack=hot('east') if i == 1 else ())
    # Chest: a keel in front and layered guards over the shoulders.
    z, l, w, lo, hi = b['chest']; g = b['guards']
    by['chest'].update(pivot=[0, (lo + hi) / 2, -12], rotation=[5, 0, 0])
    round_part('chest', z, l, w, lo, hi)
    box('chest', [-w * .25, lo, z - 2.2], [w * .5, (hi - lo) * .6, 4.5], 'plate' if g else 'belly', [-16, 0, 0], crack=hot('north'))
    pair('chest', [w * .17, lo + 2, z - 1.4], [w * .25, (hi - lo) * .5, 3.6], 'plate', [-12, -24, 0])
    roof('chest', z + 2, 9, w * .85, hi + b['plates'] * .75, 26, b['plates']); ridge('chest', z + 4.5, hi + b['plates'] * .75, 1, b['ridge'])
    if g:
        x, y = w / 2 - 1.6, hi - 9.6 * g
        pair('chest', [x, y, z], [4 * g, 9.5 * g, 12], 'plate', [-12, 0, -16], crack=hot('east')); pair('chest', [x + 2, y - 4, z + 2], [3.2 * g, 7 * g, 9], 'plate', [-16, 0, -8])
        if HOME['spine'] not in (None, 'vertebra', 'rod'): pass
        elif b['ridge'] == 'scute': pair('chest', [x + 2, hi - 2, z + 4], [2.4, 4, 3.6], 'stub', [26, 0, 24])
        else: curve('chest', [(x + 2, hi - 2, z + 6), (x + 5 * g, hi + 3 * g, z + 9), (x + 6 * g, hi + 5.4 * g, z + 13)], [(2.8 * g, 2.8 * g), (1.6 * g, 1.6 * g)], ['horn', 'horntip'])
    # Neck: round rings that narrow toward the head.
    y, z = b['neck_at']
    for i, (l, w, h, bend) in enumerate(b['neck'], 1):
        n = f'neck{i}'; by[n].update(pivot=[0, y, z], rotation=[bend, 0, 0]); z -= l; lo, hi = y - h / 2, y + h / 2
        round_part(n, z - 1, l + 4, w, lo, hi)
        box(n, [-w * .28, lo - .7, z], [w * .56, 2.6, l + 1.4], 'belly')
        known[n] = (y, z, l, w, h)
        roof(n, z, l + .6, w * .84, hi + b['plates'] * .5, 30, b['plates'] * .8); ridge(n, z + l * .3, hi + b['plates'] * .5, .85 - i * .06, b['ridge'])
    draw, scale, bend = b['head']; draw()
    if HOME['horns']:                                     # this element grew its own headgear
        gone = [c for n in ('lefthorn', 'righthorn') for c in by[n].pop('cubes', [])]
        cubes[:] = [q for q in cubes if not any(q[0] is c for c in gone)]
        HOME['horns'](*b['skull'])
    carry(('head', 'eyes', 'lowerjaw', 'lefthorn', 'righthorn'), (0, 30, -48), (0, y, z), scale); by['head']['rotation'] = [bend, 0, 0]
    # Tail, tapering all the way to whatever this build swings.
    y, z = b['tail_at']
    for i, (l, w, h, bend) in enumerate(b['tail'], 1):
        n = f'tail{i}'; by[n].update(pivot=[0, y, z], rotation=[bend, 0, 0]); lo, hi = y - h / 2, y + h / 2
        known[n] = (y, z, l, w, h)
        round_part(n, z - 1.5, l + 3, w, lo, hi)
        box(n, [-w * .28, lo - .5, z], [w * .56, 2, l - 1], 'belly')
        for k in range(2):
            zz = z + k * l / 2 - .5
            roof(n, zz, l / 2 + 1, w * .84, hi + b['plates'] * .45, 31, b['plates'] * .75); ridge(n, zz + 1.5, hi + b['plates'] * .45, .85 - i * .1, b['ridge'])
        z += l
    before = len(cubes); draw, scale = b['end']; (HOME['tail'] or draw)()
    for c, *_ in cubes[before:]:                          # the tail end shares its bone with the last tail ring
        for key in ('origin', 'pivot'):
            if key in c: c[key] = [(v - o) * scale + e for v, o, e in zip(c[key], (0, 20, 56), (0, y, z))]
        c['paint'] = c['size']; c['size'] = [v * scale for v in c['size']]
    # Legs bend at every joint: elbow back and wrist forward in front; knee forward and hock back behind.
    fl, ff, bl, bf = ('{side}' + n for n in ('frontleg', 'frontfoot', 'backleg', 'backfoot'))
    x = b['leg_x']; w, w2 = b['leg_w']; armour = b['plates'] > 0
    (s, e, p), (hip, knee, hock, toe) = b['front'], b['back']
    for bone, at in ((fl, s), (ff, e), (bl, hip), (bf, hock)):
        for side, sign in (('left', 1), ('right', -1)): by[bone.replace('{side}', side)]['pivot'] = [sign * x, at[0], at[1]]
    limb(fl, x, s, e, w, w * 1.35, 'rock', 2); limb(ff, x, e, p, w * .8, w * .92, 'rock', 2)
    limb(bl, x, hip, knee, w2, w2 * 1.45, 'rock', 3); limb(bl, x, knee, hock, w2 * .72, w2 * .8, 'rock', 2.5); limb(bf, x, hock, toe, w2 * .58, w2 * .62, 'rock', 2.5)
    if armour:
        limb(fl, x, (s[0] - 1, s[1]), (e[0] + 1.5, e[1] - 1.3), w * .56, w * 1.15, 'plate', 0, out=w * .34, tilt=3)
        limb(ff, x, (e[0] - .6, e[1] - w * .28), (p[0] + 1, p[1] - w * .22), w * .94, w * .46, 'plate', 0, crack=hot('north'))
        limb(bl, x, hip, (knee[0] + 2, knee[1] + 1), w2 * .54, w2 * 1.2, 'plate', 2, hot('east'), out=w2 * .36, tilt=4)
        pair(bl, [x - w2 * .38, knee[0] - 2.4, knee[1] - w2 * .58], [w2 * .76, 5, 3.4], 'plate', [-18, 0, 0])
    spur = 2.6 if b['ridge'] == 'scute' else 6.5 if b['ridge'] in ('blade', 'spike') else 4
    for bone, at in ((fl, e), (bf, hock)): thorn(bone, (x, at[0] + .4, at[1] + 1.5), (x, at[0] + spur * .55, at[1] + 1.5 + spur), w * .36)
    f = b['foot']
    for foot, z in ((ff, p[1] - .8), (bf, toe[1] - .6)):
        pair(foot, [x - 3.4 * f, .6, z - 2 * f], [6.8 * f, 3.4 * f, 6.5 * f], 'rock')
        for j in (-1, 0, 1):                              # splayed toes, each with a knuckle and a hooked claw
            tx, turn, at = x + j * 2.7 * f, [0, -j * 16, 0], z - (4.6 if j else 5.6) * f; reach = 1.7 if b['ridge'] == 'blade' else 1
            pair(foot, [tx - 1.4 * f, 0, at], [2.8 * f, 2.8 * f, 5.4 * f], 'plate', turn, [tx, 0, z])
            pair(foot, [tx - .9 * f, .3, at - 2.2 * f], [1.8 * f, 1.9 * f, 2.8 * f], 'claw', turn, [tx, 0, z])
            pair(foot, [tx - .5 * f, 0, at - (2.2 + 1.6 * reach) * f], [f, 1.2 * f, 2.2 * reach * f], 'horntip', turn, [tx, 0, z])
        pair(foot, [x - .8 * f, .4, z + 4 * f], [1.6 * f, 1.8 * f, 2.6 * f], 'horn')
        if HOME['feet'] == 'web':
            pair(foot, [x - 3.6 * f, .5, z - 5.6 * f], [7.2 * f, .7, 5.4 * f], 'web')
        elif HOME['feet']:                                # a cuff of fur or feathers, broad enough for snow
            pair(foot, [x - 3.9 * f, 1.6, z - 1.6 * f], [7.8 * f, 4.4 * f, 6.4 * f], HOME['feet'], [8, 0, 0])
            pair(foot, [x - 2.7 * f, 5 * f, z - .6 * f], [5.4 * f, 3.4 * f, 5 * f], HOME['feet'], [-6, 0, 0])
    if not armour: pair(bl, [x + w2 * .2, knee[0] + 2, hip[1] - w2 * .9], [w2 * .4, hip[0] - knee[0] - 1, w2 * 1.3], 'plate', [16, 0, 4], crack=('east',))
    HOME['extra'](known)
    # Wings hang from the top of the shoulders.
    wings(hot('up')); z, l, w, lo, hi = b['torso'][0]
    for side, sign in (('left', 1), ('right', -1)):
        carry((side + 'wing', side + 'wingtip'), (sign * 8, 29, -8), (sign * (w / 2 - 2.4), hi - 2.4, -8.5), b['wing'])

# ---- What each element evolved. Head features use the skull's half width, crown, jaw line, snout tip and a size k. ----
def ring(bone, centre, r, n, thick, mat):
    """A free-standing hoop facing forward."""
    pts = [(centre[0] + math.cos(2 * math.pi * i / n) * r, centre[1] + math.sin(2 * math.pi * i / n) * r, centre[2]) for i in range(n)]
    for p, q in zip(pts, pts[1:] + pts[:1]): bar(bone, p, q, thick, thick, mat, False, .3)

def collar(at, names, mat, depth=2, drop=3.4):
    """A thick ruff round the neck."""
    for n in names:
        y, z, l, w, h = at[n]
        for zz, k in ((z, 1), (z - l / 2, .93)):
            pair(n, [w / 2 - depth * .5, y - h * .46, zz - l * .25], [depth, h * .9 * k, l * .66], mat, [0, -10, -9]); box(n, [-w * .34, y - h / 2 - drop * k, zz - l * .25], [w * .68, drop + 1.6, l * .6], mat, [-12, 0, 0])
            pair(n, [.2, y + h / 2 - 1.4, zz - l * .25], [w * .42, depth + .4, l * .6], mat, [8, 0, 22])

def no_extra(at): pass

# Fire sleeps on ground it has melted; the slag cools on its back.

# Water: open sea. A fluke, sails and webbed feet to swim, barbels and a lure for the dark below.
def fin_horns(hx, top, jaw, tip, k):
    fan('{side}horn', (hx - 1, top - 2.4, -50), [(hx + 3 * k, top + 6.5 * k, -43), (hx + 4.6 * k, top + 3 * k, -39.4), (hx + 5 * k, top - 1.6 * k, -38.4)], .6, 3 * k)
def fluke():
    round_part('tail4', 54, 5, 3.4, 17.6, 22.4)
    fan('tail4', (0, 20, 57), [(5, 20.6, 68), (9, 21, 67), (12.6, 21.4, 63.6)], .8, 4.2, flat=True); box('tail4', [-.4, 20.6, 55], [.8, 6.4, 7], 'fin', [34, 0, 0])
def water_extra(at):
    hx, top, jaw, tip, k = at['skull']
    fan('head', (hx - .6, 28.6, -50), [(hx + 5 * k, 33 * 1, -45), (hx + 6.4 * k, 28.6, -43.6), (hx + 5 * k, 24.4, -45)], .55, 3.2 * k)
    curve('lowerjaw', [(hx * .5, jaw + .6, tip + 3), (hx * .7, jaw - 4 * k, tip + 4), (hx * .9, jaw - 7 * k, tip + 8)], [(.8, .8), (.6, .6)], ['horn', 'fin'])
    curve('head', [(0, top - .6, -56), (0, top + 6 * k, -58), (0, top + 7.6 * k, -64), (0, top + 5.4 * k, -67)], [(.8, .8), (.6, .6), (.5, .5)], ['horn'], False)
    box('head', [-1.1 * k, top + 3.6 * k, -68], [2.2 * k, 2.2 * k, 2.2 * k], 'halo')
    y, z, l, w, h = at['neck1']                           # gills
    for i in range(3): pair('neck1', [w / 2 - .5, y - h * .3, z - 1.8 - i * 1.9], [.9, h * .5, 1], 'fin', [-18, 0, 0])
    for n in ('front', 'back'):
        p = by['left' + n + 'foot']['pivot']; w = at['build']['leg_w'][0] * .4
        fan('{side}' + n + 'foot', (p[0], p[1], p[2] + w), [(p[0] + 1.6, p[1] + 2 * k, p[2] + w + 6.4 * k), (p[0] + 1.6, p[1] - 2 * k, p[2] + w + 5.6 * k)], .5, 2.8 * k)

# Ice: glaciers. Fur against the cold, wide snow feet, and ice that never melts off its back.
def ice_extra(at):
    hx, top, jaw, tip, k = at['skull']; b = at['build']
    collar(at, ('neck1', 'neck2'), 'fur', 2.4 * k + .6, 3 + 1.4 * k)
    z, l, w, lo, hi = at['chest']
    pair('chest', [w / 2 - .8, lo + (hi - lo) * .2, z + 1], [2, (hi - lo) * .6, l - 2], 'fur', [0, 0, -8]); box('chest', [-w * .32, lo - 2.4 * k, z - .8], [w * .64, 5, l - 2], 'fur')
    for i, zz in enumerate((tip + 2.4, tip + 5.4, tip + 8.4)): pair('lowerjaw', [hx * .28 + i * .5, jaw - (2.6 + i % 2 * 1.4) * k, zz], [.9, 3.4 * k + i % 2 * k, .9], 'gem')
    for x, h, turn in ((0, 5, 0), (hx * .45, 4, -22)): (box if x == 0 else pair)('head', [x - .9 * k, top - 1.6, -53], [1.8 * k, h * k, 1.8 * k], 'gem', [18, 0, turn])
    y, z, l, w, h = at['tail4']
    for i in range(3): pair('tail4', [w * .2, y + h * .2, z + 1 + i * 2.6], [1.4 * k, 4.4 * k, 1.4 * k], 'gem', [40, 0, -34 - i * 8])

# Light: the peaks above the clouds. Feathers, gilded plates and a ring of sunlight.
def light_extra(at):
    hx, top, jaw, tip, k = at['skull']
    ring('head', (0, top + 3.4 * k, -44.6), 7.4 * k, 12, .9 * k, 'halo')
    for a in range(5): t = math.radians(90 + (a - 2) * 32); thornlike = [(math.cos(t) * r * k, top + 3.4 * k + math.sin(t) * r * k, -44.6) for r in (8.4, 11.6 if a == 2 else 10.4)]; bar('head', *thornlike, .8 * k, .8 * k, 'halo', False)
    collar(at, ('neck1',), 'quillfur', 1.8, 2.4)
    fan('head', (hx - .8, 29.6, -50), [(hx + 3 * k, 33, -43.6), (hx + 3.8 * k, 30, -42.6), (hx + 3.2 * k, 27.4, -43.6)], .6, 2 * k, 'quill')
def plume_tail():
    round_part('tail4', 54, 4, 3, 18, 22)
    fan('tail4', (0, 20.4, 56), [(3, 21, 72), (6.6, 21, 70), (9.6, 21, 66)], .7, 3, 'quill', flat=True); bar('tail4', (0, 21, 56), (0, 21.6, 74), 3, .8, 'quill', False)

# Darkness: crypts and the deep dark. It hardly eats, so its bones have grown outside its hide.
def dark_extra(at):
    hx, top, jaw, tip, k = at['skull']
    for i, (z, l, w, lo, hi) in enumerate(at['torso'][:3]):
        for zz in (z + .6, z + 4.4):
            h = hi - lo; pair('body', [w / 2 - .9, lo + h * .42, zz], [1.5, h * .4, 1.5], 'bone', [-8, 0, -10]); pair('body', [w / 2 - 2.6, lo + h * .06, zz + .4], [1.4, h * .42, 1.4], 'bone', [-8, 0, 24])
    pair('head', [hx - 1.4, 29.4, -56.8], [1.8, 1, 4.6], 'bone', [10, 0, 0]); pair('lowerjaw', [hx * .6, jaw - 2 * k, -58], [1.2, 3 * k, 1.4], 'bone', [-24, 0, 0])

# Air: the jet stream. It never lands for long; long streamers read the wind.
def air_horns(hx, top, jaw, tip, k):
    curve('{side}horn', [(hx * .5, top - 1, -52), (hx * .8, top + 3 * k, -46), (hx + 1.4 * k, top + 4 * k, -38), (hx + 2.4 * k, top + 2.4 * k, -30)], [(1.8 * k, 1.8 * k), (1.2, 2.2 * k), (.8, 2.8 * k)], ['horn', 'fin', 'fin'])
def air_extra(at):
    hx, top, jaw, tip, k = at['skull']
    for y, out in ((28.6, 4), (27.6, 2)): curve('head', [(hx * .55, y, tip + 2), (hx + out * k, y + 2, tip + 10), (hx + (out + 2.4) * k, y - 1, tip + 21), (hx + (out + 1) * k, y + 1.6, tip + 33)], [(.7, .7), (.5, .9), (.4, 1.2)], ['horn', 'fin', 'fin'])
    fan('head', (hx - .8, 30, -50), [(hx + 3 * k, 34, -42), (hx + 4 * k, 30.6, -40)], .5, 2.4 * k, 'quill')
    for n in ('front', 'back'):
        p = by['left' + n + 'foot']['pivot']; fan('{side}' + n + 'foot', (p[0], p[1], p[2] + 1.6), [(p[0] + 2.4, p[1] + 5 * k, p[2] + 8 * k), (p[0] + 3, p[1] + 1.8 * k, p[2] + 9 * k)], .5, 2.4 * k, 'quill')
def streamers():
    curve('tail4', [(0, 20, 54), (0, 21, 62), (0, 19.4, 72), (0, 21.6, 82)], [(1.6, 2), (.8, 3.4), (.5, 2.6)], ['horn', 'fin', 'fin'], False)
    curve('tail4', [(.6, 20, 56), (4.6, 21.6, 63), (6.4, 19.8, 72), (9, 21.4, 79)], [(.8, 2.4), (.6, 2.8), (.5, 2)], ['fin'])

# Earth: old forest and hillsides. It naps for years, so things take root on it.
def antlers(hx, top, jaw, tip, k):
    a = [(hx * .5, top - 1, -51), (hx + 2 * k, top + 4 * k, -47.5), (hx + 6 * k, top + 8 * k, -45), (hx + 7 * k, top + 13.4 * k, -46)]
    curve('{side}horn', a, [(2.6 * k, 2.6 * k), (2 * k, 2 * k), (1.3 * k, 1.3 * k)], ['twig'])
    curve('{side}horn', [a[1], (hx + 2.6 * k, top + 9 * k, -50.6)], [(1.4 * k, 1.4 * k)], ['twig']); curve('{side}horn', [a[2], (hx + 10.4 * k, top + 9.6 * k, -47.4)], [(1.3 * k, 1.3 * k)], ['twig'])
    for x, y, z, w in ((hx + 7 * k, top + 13.6 * k, -46, 3.4), (hx + 2.6 * k, top + 9 * k, -50.6, 2.8), (hx + 10.4 * k, top + 9.4 * k, -47.4, 2.8)): w *= k; pair('{side}horn', [x - w / 2, y - w * .35, z - w / 2], [w, w * .7, w], 'leaf', [8, 24, 10])
def earth_extra(at):
    hx, top, jaw, tip, k = at['skull']
    for i, zz in enumerate((-64, -61, -58)): pair('lowerjaw', [hx * .2 + i % 2, jaw - (3.4 - i * .6) * k, zz], [1.8 * k, 4 * k, 1], 'moss', [-6, 0, 0])
    z, l, w, lo, hi = at['chest']; pair('chest', [w / 2 - 3.4, hi - 3.6, z + 1], [5, 2.6, 9], 'moss', [0, 0, 20])
    for i, (z, l, w, lo, hi) in enumerate(at['torso']): pair('body', [w / 2 - 1.4, lo + (hi - lo) * .52, z + 1 + i % 2 * 2], [1.6, (3, 6, 4, 5)[i], 3], 'moss', [0, 0, -4])
    y, z, l, w, h = at['tail4']; pair('tail4', [w * .2, y + h * .4, z + 3], [3 * k, 2.2 * k, 3 * k], 'leaf', [10, 20, -16])

# Lightning: storm-struck plains. Rods along the spine catch the strikes it feeds on.
def bolt_horns(hx, top, jaw, tip, k):
    curve('{side}horn', [(hx * .5, top - 1, -51), (hx + 2.6 * k, top + 3.4 * k, -47), (hx + .8 * k, top + 6 * k, -43.4), (hx + 4.4 * k, top + 11 * k, -41), (hx + 3 * k, top + 13.4 * k, -38)], [(2.4 * k, 2.4 * k), (2 * k, 2 * k), (1.5 * k, 1.5 * k), (1 * k, 1 * k)], ['horn', 'horn', 'spark', 'spark'])
def fork():
    curve('tail4', [(0, 20, 54), (0, 21, 58)], [(3, 3)], ['horn'], False)
    curve('tail4', [(.6, 21, 57), (4.4, 23, 60.4), (2.4, 25.4, 63), (6, 29, 67.4)], [(2, 2), (1.6, 1.6), (1, 1)], ['horn', 'spark', 'spark']); curve('tail4', [(0, 20.6, 58), (0, 19, 62), (0, 22, 65), (0, 21, 71)], [(1.8, 1.8), (1.4, 1.4), (.9, .9)], ['horn', 'spark', 'spark'], False)
def lightning_extra(at):
    hx, top, jaw, tip, k = at['skull']; curve('head', [(hx - .6, 29, -50), (hx + 3 * k, 30, -46), (hx + 2.4 * k, 31.6, -42)], [(1.6 * k, 1.6 * k), (.9, .9)], ['horn', 'spark'])

# Thunder: inside the storm. A cloud mane, ram horns, and a drum-ringed tail it beats to make the sound.
def ram_horns(hx, top, jaw, tip, k):
    cy, cz, r = top - 2.6 * k, -47.6, 4.6 * k
    pts = [(hx - .6 + i * .85 * k, cy + math.sin(math.radians(100 - i * 62)) * (r - i * .32 * k), cz - math.cos(math.radians(100 - i * 62)) * (r - i * .32 * k)) for i in range(7)]
    curve('{side}horn', pts, [(w * k, w * k) for w in (3.4, 3.2, 2.9, 2.5, 2, 1.4)], ['horn'] * 5 + ['horntip'])
def rattle():
    for i, w in enumerate((6.4, 4, 8.4, 4.4, 9.6, 4.6, 7)): round_part('tail4', 53.6 + i * 2, 2.2, w, 20 - w / 2, 20 + w / 2, 'plate' if i % 2 == 0 else 'halo')
def thunder_extra(at):
    collar(at, ('neck1', 'neck2', 'neck3'), 'cloud', 2.2 + at['skull'][4] * 1.2, 2 + 1.6 * at['skull'][4])

# Acid: caustic swamp. Slime keeps its own burn off its hide, and it drips wherever it walks.
def acid_horns(hx, top, jaw, tip, k):
    curve('{side}horn', [(hx * .6, top - 1.2, -51), (hx + 1.6 * k, top + 2.6 * k, -46), (hx + 2.4 * k, top + 2 * k, -41)], [(3 * k, 3 * k), (2.2 * k, 2.2 * k)], ['horn'])
    pair('{side}horn', [hx + 1.6 * k, top - 1.4 * k, -42.4], [.9 * k, 3.4 * k, .9 * k], 'sac')
def sac_tail():
    round_part('tail4', 54, 4, 4, 18, 22); round_part('tail4', 57, 9, 9, 15.6, 24.4, 'sac'); box('tail4', [-1, 18.6, 65], [2, 2.4, 5], 'horntip', [0, 0, 0])
    pair('tail4', [1.2, 12.6, 60], [1, 4, 1], 'sac')
def acid_extra(at):
    hx, top, jaw, tip, k = at['skull']
    for i, zz in enumerate((tip + 1.6, tip + 5, tip + 9)): pair('lowerjaw', [hx * (.45 + i * .12), jaw - (4.2, 2, 3.2)[i] * k, zz], [.8 * k, (5, 3, 4)[i] * k, .8 * k], 'sac')
    y, z, l, w, h = at['neck3']; box('neck3', [-w * .36, y - h / 2 - 3.4 * k, z - l], [w * .72, 5 * k, l + 1], 'sac'); y, z, l, w, h = at['neck4']; box('neck4', [-w * .3, y - h / 2 - 2 * k, z - l * .6], [w * .6, 3.6 * k, l * .7], 'sac')
    for i, (z, l, w, lo, hi) in enumerate(at['torso'][1:]): pair('body', [w * .2 + i, lo - 3.4 * k, z + 2 + i], [.9 * k, 4 * k, .9 * k], 'sac')

# Psychic: dreaming crystal caverns. A third eye, and shards that hang in the air around its mind.
def crystal_horns(hx, top, jaw, tip, k):
    for a, b, w in (((hx * .5, top - 1.4, -51), (hx + 2.6 * k, top + 9 * k, -43), 2.6), ((hx * .75, top - 2, -50), (hx + 5 * k, top + 4 * k, -42.6), 2)): bar('{side}horn', a, b, w * k, w * k, 'gem')
def floating_tail():
    bar('tail4', (0, 20, 54), (0, 20.6, 59), 3, 3, 'horn', False)
    for i, w in enumerate((4.4, 3.2, 2)): box('tail4', [-w / 2, 21 + i - w / 2, 61.4 + i * 5.6], [w, w, w * 1.3], 'gem', [32, 0, 45])
def psychic_extra(at):
    hx, top, jaw, tip, k = at['skull']
    box('head', [-1.3 * k, top - 2.4, -61.4], [2.6 * k, 2.6 * k, 1.6], 'eye', [-30, 0, 0]); pair('head', [1.6 * k, top - 1.6, -60], [1 * k, 2.8 * k, 1], 'gem', [-10, 0, -24])
    for a, r, y, w in ((-60, 12, 3, 2), (0, 13, -3, 1.6), (62, 12, 5, 2.4)): t = math.radians(a); pair('head', [math.cos(t) * r * k, 32 + y * k, -52 + math.sin(t) * r * k], [w * k, w * 1.7 * k, w * k], 'gem', [18, 30, 14])
    z, l, w, lo, hi = at['chest']; pair('chest', [w / 2 + 3 * k, hi + 4 * k, z + 3], [2 * k, 4 * k, 2 * k], 'gem', [14, 20, -16])

# Poison: steaming jungle. A cobra's hood, a dart frog's warning colours and a scorpion's sting.
def viper_horns(hx, top, jaw, tip, k):
    curve('{side}horn', [(hx * .6, top - 1.2, -53), (hx * .9, top + 2.6 * k, -49), (hx + .6 * k, top + 3.4 * k, -43.6)], [(1.8 * k, 1.8 * k), (1.1 * k, 1.1 * k)], ['horn', 'horntip'])
def sting():
    pts = [(0, 20, 54), (0, 24, 60), (0, 30, 62.6), (0, 35.4, 60), (0, 38, 54.6)]
    curve('tail4', pts, [(4.4, 4.4), (4.8, 4.8), (4.2, 4.2), (5.4, 5.4)], ['plate'], False); curve('tail4', [(0, 38, 55), (0, 37, 50), (0, 33, 47)], [(2.4, 2.4), (1.2, 1.2)], ['horn', 'spark'], False)
def poison_extra(at):
    hx, top, jaw, tip, k = at['skull']
    for n, reach in (('neck4', 1), ('neck3', 1.2), ('neck2', .8)):
        y, z, l, w, h = at[n]; r = (w / 2 + 6.4 * k * reach)
        pair(n, [w / 2 - 1, y - h * .42, z - l - .6], [r - w / 2 + 1, h * .86, 1.2], 'hood' if n == 'neck3' else 'hoodskin', [0, -16, 0], [w / 2 - 1, y, z - l]); pair(n, [w / 2 - 1, y - h * .36, z - l * .5], [(r - w / 2) * .9, h * .72, 1.1], 'hoodskin', [0, -16, 0], [w / 2 - 1, y, z - l * .5])
    pair('head', [hx * .42, 21.8, tip + 1.6], [1.1 * k, 5.4, 1.2 * k], 'tusk', [10, 0, 0])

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
    img = Image.new('RGBA', (w, h)); style = HOME['wing']
    for j in range(h):
        for i in range(w):
            x = x0 + (i + .5 if rootward else w - i - .5); z = z0 + j + .5
            left = trail(x) - z; arm = z - lead(x)
            if style == 'feather':                         # separate flight feathers instead of skin
                n, across = divmod(x, 3.1); left = trail((n + .5) * 3.1) + 3 - z - abs(across - 1.55) * 1.3
                if left < 0 or arm < 0: continue
                v = 4.7 - 2.2 * min(1, left / 26) - (1.7 if across < .8 else 0) + (.7 if 1.3 < across < 2.2 else 0) - (1.2 if arm < 3 else 0)
                img.putpixel((i, j), rgb(EMBER[3]) if left < 1.6 else tone(WING, v)); continue
            if style == 'tatter': left -= 2.5 + 2.6 * patch(int(x), 0, 3) + 1.5 * patch(int(x * 2), 1, 6)
            if left < 0 or arm < 0: continue
            hole = patch(int(x * .7), int(z * .7), 9)
            if style == 'tatter' and arm > 4 and hole > .72: continue
            # Dark in the folds by the arm and fingers, bright where the skin stretches, brightest at the edge.
            near = min(abs(x - (x1 + (x2 - x1) * (z - z1) / (z2 - z1))) for (x1, z1), (x2, z2) in FINGERS)
            v = .4 + min(1, arm / 24) * 2.6 + min(near, 5) * .3 - (.9 if near < 1.6 else 0) + .55 * patch(int(x * 1.4), int(z) // 3, 5)
            if left < 5: v += (5 - left) * .45
            # Tiny veins between the wing fingers, with shaded roots, never on cutout pixels.
            if arm > 4 and left > 3:
                vein = abs((z + x*.55 + math.sin(x*.55)*1.3) % 7 - 3.5)
                v += -.55 if vein<.55 else .35 if vein<1.35 else 0
            c = rgb(EMBER[3]) if left < 1 else rgb(EMBER[2]) if left < 2 + patch(int(x), 0, 8) * .8 else None
            if style == 'manta':                           # pale spots on a dark back, like a ray
                if left < 2: c = tone(WING, 5)
                elif arm > 4 and (int(x) % 7 - 3) ** 2 + ((int(z) + int(x) // 7 * 4) % 8 - 4) ** 2 < 3: c = rgb(EMBER[3 if (int(x) // 7) % 2 else 4])
            elif style == 'tatter' and c: c = tone(WING, 2.4)
            elif style == 'frost':                         # ice creeping in from the edge
                if left < 7 + 4 * patch(int(x * 1.3), int(z) // 2, 4) and (int(x + z) % 5 == 0 or int(x - z) % 6 == 0): c = rgb(EMBER[4])
            elif style == 'leaf':
                if near < 6 and int(z + near) % 5 == 0: v -= 1.3
                if left < 2: c = rgb(MOSS[3 if left < 1 else 2])
            elif style == 'bolt':
                if abs((x * 1.7 + z) % 17 - 6 - 3 * ((int(z) // 4) % 2)) < .9 and arm > 2: c = rgb(EMBER[4])
            elif style == 'eye':                           # a great false eye on each wing
                d = math.hypot(x - 23.5, (z - 4) * 1.15)
                if d < 8: c = rgb(EMBER[1]) if d > 6.6 else tone(WING, 1) if d > 4.6 else rgb(EMBER[3]) if d > 2.4 else tone(WING, 0) if d > 1 else rgb(EMBER[5])
            elif style == 'spots':
                if hole > .6 and arm > 3: c = rgb(EMBER[2])
            img.putpixel((i, j), c or tone(WING, v))
    return img

def crack(w, h, seed, hot):
    """One jagged split across the face, white-hot in the middle."""
    along = w >= h; n, m = (w, h) if along else (h, w)
    kinks = ((0, 2, -1, 1), (1, -1, 2, -1), (-1, 1, -2, 1), (2, 0, 1, -2))[seed % 4]; amp = max(1, m // 5)
    def bend(a):                 # straight runs between four kinks
        t = a / (n - 1) * 3; k = min(2, int(t)); return round((kinks[k] + (kinks[k + 1] - kinks[k]) * (t - k)) * amp * .6)
    put = (lambda a, b, v: hot(a, b, v)) if along else (lambda a, b, v: hot(b, a, v)); mid = m // 2
    for a in range(n):
        f = 1 - abs(a - (n - 1) / 2) / (n / 2); v = 1.6 + 3.4 * f
        put(a, mid + bend(a), v)
        if f > .3: put(a, mid + bend(a) + 1, v - 1.6)
        if f > .75: put(a, mid + bend(a) - 1, v - 2.4)
    at = n // 3
    for k in range(1, max(3, m // 2)): put(at + k, mid + bend(at) - k, 3.4 - k * .5)
    at = 2 * n // 3
    for k in range(1, max(2, m // 3)): put(at - k, mid + bend(at) + 1 + k, 2.8 - k * .6)

def bolt(w, h, seed, hot):
    """Sharp forked lightning running down the face."""
    x = w * (.35 + .08 * (seed % 4)); step = 1
    for j in range(h):
        if j % 4 == 3: step = -step; [hot(round(x) + step * q, j, 4) for q in range(3)]; x += step * 2
        hot(round(x), j, 4.6); x += step * .5
        if j == h // 2: [hot(round(x) - step * q, j + q, 3.2 - q * .3) for q in range(1, 5)]

def spots(w, h, seed, hot):
    """A row of living lights, large to small."""
    for k in range(max(2, w // 4)):
        x = 1 + k * 4 + seed % 2; y = round(h * .45 + math.sin(k * 1.3 + seed) * h * .2)
        hot(x, y, 4.6)
        if k % 2 == 0: [hot(x + a, y + b, 3) for a, b in ((1, 0), (0, 1), (-1, 0), (0, -1))]

def swirl(w, h, seed, hot):
    r = min(w, h) / 2 - .5
    for k in range(60):
        t = k / 60; a = t * 11 + seed; hot(round(w / 2 - .5 + math.cos(a) * r * (1 - t)), round(h / 2 - .5 + math.sin(a) * r * (1 - t)), 2 + 2.6 * t)

def rings(w, h, seed, hot):
    for j in range(h):
        for i in range(w):
            d = math.hypot(i - w / 2 + .5, j - h / 2 + .5)
            if d < 1: hot(i, j, 5)
            elif 2.2 < d < 3.1: hot(i, j, 3.4)
            elif 4.6 < d < 5.4: hot(i, j, 2.2)

def sun(w, h, seed, hot):
    """A gold sunburst, inlaid."""
    for j in range(h):
        for i in range(w):
            x, y = i - w / 2 + .5, j - h / 2 + .5; d = math.hypot(x, y)
            if d < 1.6: hot(i, j, 5 - d)
            elif d < min(w, h) / 2 and min(abs(x), abs(y), abs(abs(x) - abs(y))) < .5 and d > 2.4: hot(i, j, 3.4)

def frost(w, h, seed, hot):
    """Ice crystals branching from one point."""
    cx, cy = w // 2, h // 2
    for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1), (1, -1), (-1, 1)):
        for k in range(max(w, h) // 2 - (1 if a and b else 0)):
            hot(cx + a * k, cy + b * k, 4.4 - k * .35)
            if k == 3: hot(cx + a * k + b, cy + b * k + a, 3); hot(cx + a * k - b, cy + b * k - a, 3)

def sacs(w, h, seed, hot):
    """Blisters of glowing slime."""
    for k in range(2 + w * h // 60):
        x, y, r = 1 + (seed * 5 + k * 7) % max(1, w - 2), 1 + (seed * 3 + k * 5) % max(1, h - 2), 1 + k % 2
        for b in range(-r, r + 1):
            for a in range(-r, r + 1):
                if abs(a) + abs(b) <= r: hot(x + a, y + b, 4.8 if (a, b) == (0, -1) else 3.3 - .5 * abs(b))

def mark(img, w, h, seed):
    """Puts the element's glowing mark on a plate and warms the hide around it."""
    if HOME['mark'] is None or w < 5 or h < 5: return
    heat = {}
    def hot(x, y, v):
        if 0 <= x < w and 0 <= y < h: heat[x, y] = max(v, heat.get((x, y), 0))
    HOME['mark'](w, h, seed, hot)
    for j in range(h):
        for i in range(w):
            if (i, j) in heat: img.putpixel((i, j), tone(EMBER, heat[i, j])); continue
            d = min(abs(i - x) + abs(j - y) for x, y in heat)
            if d <= HOME['halo']: img.putpixel((i, j), tone(WARM, (2.6 if d == 1 else 1.2) + patch(i, j, seed)))

def hide(style, i, j, w, h, down, facing, chip, seed):
    """Tone of one hide pixel for each kind of skin: which ramp, and how light."""
    v = 3.75 - 2.5 * down + facing + (.65 if j==0 else -.65 if j==h-1 and h>2 else 0)
    if style == 'wet':           # dark back, pale underside, soft ripples: hard to see from above or below
        return ROCK, v + .4 + .35 * chip + (.7 if (j + round(math.sin(i * .7 + seed) * 1.2)) % 6 == 0 else 0)
    if style == 'silk': return ROCK, v + .5 + .45 * chip + .65*material_detail('silk', i,j,w,h,seed)
    if style == 'fur':
        return ROCK, v + .5 + .55 * patch(i, j // 5, seed) + 1.15*material_detail('fur',i,j,w,h,seed)
    if style == 'feather':
        return ROCK, v + .65 + .35 * chip + 1.1*material_detail('feathers',i,j,w,h,seed)
    if style == 'gilt': return BELLY, v + .2 + .6 * chip + (1.3 if j == 0 or i == 0 else -1.2 if j == h - 1 or i == w - 1 else 0)
    if style == 'bone': return BONE, 3 - 1.7 * down + facing * .8 + .8 * chip + (.8 if j == 0 else -1.2 if j == h - 1 else 0) - (1.6 if chip > .75 else 0)
    if style == 'gaunt':         # thin hide stretched over ribs
        return ROCK, v - 1.1 + .4 * chip + (-1 if (i + j // 4) % 5 == 4 else .5 if (i + j // 4) % 5 == 0 else 0)
    if style == 'bark':
        return ROCK, v - .2 + .5 * chip + 1.1*material_detail('bark',i,j,w,h,seed)
    if style == 'mossrock':
        if facing > 0 and chip > -.45 or facing == 0 and j < 2 + 2.4 * patch(i, 0, seed): return MOSS, 2.4 + 1.5 * chip + (.8 if j == 0 else 0)
        return ROCK, v + 1.1 * chip + (-1.3 if j == h - 1 or i == w - 1 else 0)
    if style == 'scale':
        return ROCK, v + .35 * chip + 1.2*material_detail('scales', i,j,w,h,seed)
    if style == 'dart':          # snake scales with a poison frog's warning blotches
        if patch(i, j, seed + 3) > .5: return WING, 3.6 - 1.4 * down + (-.9 if (i + j) % 4 == 0 else 0)
        return hide('scale', i, j, w, h, down, facing, chip, seed)
    if style == 'facet': return ROCK, v + (-1.1, .2, 1.5)[int(i + j * .6 + seed) // 3 % 3] + (.9 if j == 0 or i == 0 else 0)
    if style == 'cloud': return CLOUD, 3.4 - 2.4 * down + facing * .5 + 1.2 * chip
    if style == 'pitted':        # eaten into by its own slime
        q = patch(i, j, seed + 7); return ROCK, v + .3 + .6 * chip + (-2 if q < -.55 else .9 if q > .6 else 0)
    if style == 'slate':         # sleek plates with a clean lit edge
        return ROCK, v - .3 + .5 * chip + (1.6 if j == 0 else .7 if i == 0 else -1.2 if j == h - 1 or i == w - 1 else 0)
    if style == 'slagbody':      # the body under the plates: scales in shadow
        row = j // 3; seam = j % 3 == 2 or (i + row * 2) % 5 == 4
        return ROCK, 2.9 - 1.5 * down + facing * .7 + .5 * chip + 1.2*material_detail('scales',i,j,w,h,seed)
    raise ValueError(style)

def paint(w, h, mat, face, crk, seed):
    img = Image.new('RGBA', (w, h))
    facing = {'up': .9, 'down': -1.3}.get(face, 0)
    for j in range(h):
        for i in range(w):
            down = j / max(1, h - 1) if facing == 0 else .4      # sides fall into shade toward the ground
            chip = patch(i, j, seed)
            if mat == 'eye': c = rgb(EMBER[5 if j == 0 else 4 if j == 1 else 3])
            elif mat == 'throat': c = tone(EMBER, 1.6 + chip)
            elif mat in ('claw', 'horntip', 'spark'):            # brightest at the point
                t = {'up': 1 - j / max(1, h - 1), 'down': 1 - j / max(1, h - 1), 'east': i / max(1, w - 1),
                     'west': 1 - i / max(1, w - 1), 'north': 1, 'south': 0}[face]
                if mat == 'spark': c = tone(EMBER, 4.8 - 2.6 * down + (0 if facing == 0 else 1))
                elif HOME['hot']: c = tone(EMBER, (.3 if mat == 'claw' else 2.2) + 2 * t + (.4 if face == 'up' else 0))
                elif HOME['horn'] == 'bone' or mat == 'claw': c = tone(BONE, .8 + 2.6 * t + (.6 if face == 'up' else 0))
                else: c = tone(ROCK, 3.4 + 2.4 * t)
            elif mat in ('tusk', 'tooth'): c = tone(BONE, 3.6 - 2.4 * down + (.5 if i == 0 else 0) + facing)
            elif mat == 'belly':                                 # overlapping scutes, each lit at its front lip
                k = j % 4; c = tone(BELLY, (4.4, 3.2, 2.2, .8)[k] + .9 * chip + (facing + 1 if face == 'down' else -.6))
            elif mat == 'fin':                                   # thin skin: dark at the root, hot along the top
                c = rgb(EMBER[2]) if j == 0 else tone(WING, 4.4 - 3.6 * down + .8 * chip + facing * .4)
            elif mat == 'gem':                                   # clear facets, glowing at heart
                c = tone(EMBER, (4.4 if i < w * .35 else 2.9 if i < w * .7 else 1.7) - 1.5 * down + facing * .4 + (.8 if (i + j) % 7 == 0 else 0))
            elif mat == 'halo': c = rgb(EMBER[4 if (i + j) % 5 else 5])
            elif mat == 'sac': c = tone(EMBER, 3.6 - 2.2 * down + .6 * chip + (1.4 if j == 1 and i == 1 else 0) + facing * .5)
            elif mat == 'cap': c = tone(EMBER, 2.6 + chip) if chip > .4 else rgb('b5532f') if facing >= 0 else rgb('e2cfa4')
            elif mat in ('moss', 'leaf'): c = tone(MOSS, 2.6 - 1.4 * down + facing * .8 + 1.5 * chip + (-1 if mat == 'leaf' and i == j else 0))
            elif mat == 'twig': c = tone(ROCK, 2.8 - down + chip)
            elif mat == 'quill': c = tone(WING, 4.9 - 2.4 * down + (facing - .5) * .5 - (1 if i == 0 else 0) + (.7 if i == w // 2 else 0))
            elif mat == 'quillfur': c = tone(*hide('feather', i, j, w, h, down, facing, chip, seed))
            elif mat == 'hoodskin': c = tone(WING, 4.2 - 2.4 * down + .7 * chip - (1 if (i + j) % 4 == 0 else 0))
            elif mat == 'hood':                                  # a pale eye on dark skin, to look bigger than it is
                d = math.hypot((i - w * .5) * 1.1, j - h * .42); c = rgb(EMBER[4]) if d < 1.1 else rgb(EMBER[2]) if 2 < d < 3.1 else tone(WING, 4.4 - 2.6 * down + .5 * chip)
            elif mat in ('fur', 'cloud', 'bone', 'web'):
                c = tone(WING, 3 + chip) if mat == 'web' else tone(*(lambda q: (q[0], q[1] + (1 if mat == 'fur' else 0)))(hide(mat, i, j, w, h, down, facing, chip, seed)))
            elif mat == 'rock': c = tone(*hide(HOME['body'], i, j, w, h, down, facing, chip, seed))
            elif mat == 'plate' and HOME['plate'] != 'slag': c = tone(*hide(HOME['plate'], i, j, w, h, down, facing, chip, seed))
            elif mat in ('horn', 'stub', 'blade') and HOME['horn'] == 'bone': c = tone(*hide('bone', i, j, w, h, down, facing, chip, seed))
            else:                                                # plates, horns and stubs
                v = {'plate': 3.4, 'stub': 4.2, 'horn': 3.1, 'blade': 3.6, 'rib': 2.6}[mat] - 1.7 * down + facing + 1.05 * chip
                if j == 0: v += 1.5 if chip > -.5 else .5        # worn, lit lip
                elif j == 1 and chip > .2: v += .6
                if j == h - 1 and h > 2: v -= 1.4                # shadow under the edge
                if i == 0 and w > 3: v += .5
                if i == w - 1 and w > 3: v -= .8
                c = tone(ROCK, v)
            img.putpixel((i, j), c)
    if crk: mark(img, w, h, seed)
    return img

# ---- Where each element lives, and what that did to it. ----
# body, plate: skin of the body and of its plates. plates: how thick those are. mark: the glowing sign on them, halo: how far
# it lights the hide. spine, horns, tail: the element's own in place of the build's (None keeps the build's). hot: glowing claws.
def habitat(home, body, plate, mark, extra=no_extra, plates=1, halo=2, spine=None, horns=None, tail=None, wing='skin', feet=None, horn='stone', hot=False):
    return dict(home=home, body=body, plate=plate, mark=mark, extra=extra, plates=plates, halo=halo, spine=spine, horns=horns, tail=tail, wing=wing, feet=feet, horn=horn, hot=hot)
HABITATS = {
    'fire': habitat('ground it melted', 'slagbody', 'slag', crack, hot=True),
    'ice': habitat('glaciers', 'fur', 'facet', frost, ice_extra, .9, 1, 'shard', wing='frost', feet='fur'),
    'light': habitat('peaks above the clouds', 'feather', 'gilt', sun, light_extra, .7, 0, 'plume', tail=plume_tail, wing='feather', feet='quillfur'),
    'darkness': habitat('crypts and the deep dark', 'gaunt', 'bone', crack, dark_extra, .8, 1, 'vertebra', wing='tatter', horn='bone'),
    'air': habitat('the jet stream', 'silk', 'wet', swirl, air_extra, .45, 1, 'ribbon', air_horns, streamers, 'feather'),
    'earth': habitat('old forest', 'bark', 'mossrock', None, earth_extra, 1.1, 0, 'moss', antlers, wing='leaf'),
    'lightning': habitat('storm-struck plains', 'scale', 'slate', bolt, lightning_extra, .8, 1, 'rod', bolt_horns, fork, 'bolt', hot=True),
    'water': habitat('open sea', 'wet', 'wet', spots, water_extra, .45, 1, 'fin', fin_horns, fluke, 'manta', 'web'),
    'thunder': habitat('storm clouds', 'silk', 'slate', rings, thunder_extra, .85, 1, 'puff', ram_horns, rattle),
    'acid': habitat('caustic swamp', 'pitted', 'pitted', sacs, acid_extra, .7, 1, 'sac', acid_horns, sac_tail, 'spots', 'web'),
    'psychic': habitat('dreaming crystal caves', 'silk', 'facet', swirl, psychic_extra, .8, 1, 'shard', crystal_horns, floating_tail, 'eye'),
    'poison': habitat('jungle', 'dart', 'scale', spots, poison_extra, .7, 1, 'thorn', viper_horns, sting, 'spots'),
}

def layout():
    """Gives every visible face its own spot on the sheet. Sizes are the drawn ones, before a part is scaled."""
    x = y = 1; shelf = 0; seen = {}; jobs = []
    for c, mat, crk, faces in cubes:
        sx, sy, sz = c.pop('paint', c['size']); c['uv'] = {}
        # Mirrored boxes follow each other; the right one reuses the seed so both sides match.
        key = (sx, sy, sz, mat, round(abs(c['origin'][0] + c['size'][0] / 2), 2), round(c['origin'][1], 2), round(c['origin'][2], 2)); seed = seen.setdefault(key, len(seen) % 11)
        right = c['origin'][0] + c['size'][0] / 2 < -.01
        for face, (fw, fh) in zip(FACES, ((sx, sy), (sz, sy), (sx, sy), (sz, sy), (sx, sz), (sx, sz))):
            if face not in faces or fw <= 0 or fh <= 0: continue
            w, h = max(1, math.ceil(fw - .05)), max(1, math.ceil(fh - .05))
            if x + w + 1 > TEX: x, y, shelf = 1, y + shelf + 1, 0
            if y + h + 1 > TALL: raise ValueError('atlas is full')
            c['uv'][face] = {'uv': [x, y], 'uv_size': [w, h]}
            jobs.append((x, y, w, h, mat, face, face in crk, seed, right, abs(c['origin'][0]) - (sx if right else 0), c['origin'][2]))
            x += w + 1; shelf = max(shelf, h)
    return jobs, y + shelf

def sheet(jobs):
    atlas = Image.new('RGBA', (TEX, TALL))
    for x, y, w, h, mat, face, crk, seed, right, x0, z0 in jobs:
        if mat.startswith('web_'):
            skin = web(w, h, x0, z0, not right)
            if face == 'down': skin = skin.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        else:
            skin = paint(w, h, mat, SWAP.get(face, face) if right else face, crk, seed)
            if right: skin = skin.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        atlas.paste(skin, (x, y))
    raw = atlas.tobytes(); shine = {bytes(c) for c in GLOW}
    lit = Image.frombytes('L', atlas.size, bytes(255 if raw[i:i + 4] in shine else 0 for i in range(0, len(raw), 4)))
    glow = Image.new('RGBA', (TEX, TALL)); glow.paste(atlas, mask=lit)
    return atlas, glow

def finish():
    """Carries the head and wings to their places and rounds the numbers."""
    for name, (start, end, scale) in MOVES.items():
        for c in by[name].get('cubes', ()):
            for key in ('origin', 'pivot'):
                if key in c: c[key] = [(v - o) * scale + e for v, o, e in zip(c[key], start, end)]
            c['size'] = [v * scale for v in c['size']]
    for b in bones:
        for c in b.get('cubes', ()):
            for key in ('origin', 'size', 'pivot', 'rotation'):
                if key in c: c[key] = [round(v, 2) for v in c[key]]

def main():
    only = sys.argv[1:]                                   # e.g. "water ice" redraws just those elements
    out = ASSETS / 'textures/entity/dragon_build'; geos = ASSETS / 'geo/dragon_build'
    out.mkdir(parents=True, exist_ok=True); geos.mkdir(parents=True, exist_ok=True)
    for element in only or ELEMENTS:
        report = []
        for name, b in BUILDS.items():
            model(b, element); jobs, used = layout(); atlas, glow = sheet(jobs); finish(); full = f'{name}_{element}'
            atlas.save(out / f'{full}.png'); glow.save(out / f'{full}_glow.png')
            geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
                'identifier': f'geometry.eternia.{full}', 'texture_width': TEX, 'texture_height': TALL,
                'visible_bounds_width': 9, 'visible_bounds_height': 5, 'visible_bounds_offset': [0, 1.5, 0]}, 'bones': bones}]}
            (geos / f'{full}.geo.json').write_text(json.dumps(geo, separators=(',', ':')) + '\n')
            report.append(f'{name} {len(cubes)} boxes, row {used}')
        print(element + ':', '; '.join(report))

if __name__ == '__main__': main()

