#!/usr/bin/env python3
"""Dragon builds: the BUILD decides a dragon's size and shape, the ELEMENT decides its colours.

Four original bodies times twelve elements. Run from anywhere: python tools/generate_dragon_builds.py  (Pillow)
Every body keeps the 28 bones and parents of the shared dragon rig, so every dragon animation plays on it; joints sit
where each body needs them, and the spine has a resting bend so nothing runs in a straight line from head to tail.
Writes one model per build, plus a texture and a glow texture (the shining pixels only) per build and element.
To change a body edit BUILDS; to change a colour edit ELEMENTS.
"""
import json, math
from pathlib import Path
from PIL import Image

ASSETS = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/eternia'
RIG = json.loads((ASSETS / 'geo/graybox_dragon.geo.json').read_text())['minecraft:geometry'][0]['bones']
ANIMATIONS = (ASSETS / 'animations/graybox_dragon.animation.json').read_bytes()
TEX = 512
FACES = ('north', 'east', 'south', 'west', 'up', 'down')

def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

# ---- Colours. Per element: hide, glow, belly and wing, each as dark / middle / light. ----
ELEMENTS = {
    'fire':      None,      # drawn by hand below
    'ice':       ('16233f 4f7196 d3e6ee', '1d5f9c 4fd0f2 f2ffff', '3f6a92 8fc0d8 eef9fb', '17305e 2f79b5 9fe3f5'),
    'light':     ('5a3d24 c49a5a fbeecb', 'c07a1c ffd34f fffbe0', '8f5f2c e6bd72 fff3cf', '8a5520 e9ab43 fff0b8'),
    'darkness':  ('0d0a14 2f2740 7d6f94', '4a1280 b13df0 f5cfff', '1d1030 4b2a6b 9562b8', '12081f 47166e a63ad6'),
    'air':       ('24413f 6f9c90 e2f2df', '1f8f86 6ff0cf f4fff2', '5b8a78 a9d3b6 f0fbe4', '1f5a58 56b7a4 cdf7dc'),
    'earth':     ('2c1f18 75583c c4a878', '3f6b1c 9ccc3a eeffa8', '4d3a22 947345 d8bd84', '3a2417 7a4d28 bd8f45'),
    'lightning': ('15132f 3d3a72 9a93c4', 'b8780c ffdc2e fffcd0', '43356f 8a68a8 e8c86a', '1e1450 5a35a8 f0c23c'),
    'water':     ('0b2338 1f6080 7fc4cc', '0c6ea8 2fd4e8 e6ffff', '2b6f86 6fbfc0 daf5e2', '0a2f5c 1379a8 4fe0d8'),
    'thunder':   ('1c2430 56677c b9c8d6', '3563c9 8fc4ff ffffff', '4d5a70 93a3b8 e2eaf2', '1d2b4a 45669c 9cc6ee'),
    'acid':      ('1f260f 5d6b22 bcc060', '6d8a0a d4f21e fdffc0', '5b5e16 a5ab2e eef08a', '2f3a0a 7d9414 d8ea3c'),
    'psychic':   ('2a1238 74407f d9a3cf', '9c1f8c ff6fd0 fff0fb', '6a2f6c b86aa8 f6cbe2', '3c1056 a13a9c ff94cf'),
    'poison':    ('12241c 2f5f42 8fb887', '3c8a18 86f03c f0ffc4', '3a2350 75489a c593dc', '241038 663093 b05fd6'),
}
FIRE = {
    # Shadows lean plum and highlights lean warm, so the molten colours stand out against the rock.
    'ROCK': '1b1420 2b2131 3e3143 554557 70606e 8b7a82 a6959a', 'WARM': '3a1620 55202a 7a3030 9c4636',
    'EMBER': '7a1512 c9301a f4661c ff9c2a ffd257 fff3b4', 'BELLY': '4a1220 741f22 a53622 d05c26 ea8a35 f8b655',
    'BONE': '5f4a3c 8d7354 b99d74 dcc698 f6ebcb', 'WING': '320d1c 521220 7a1a23 a62923 cf4322 ee6d24',
}
def ramp(three, n):
    a, b, c = (rgb(h)[:3] for h in three.split()); out = []
    for i in range(n):
        t = i / (n - 1) * 2; p, q, f = (a, b, t) if t <= 1 else (b, c, t - 1)
        out.append('%02x%02x%02x' % tuple(round(u + (v - u) * f) for u, v in zip(p, q)))
    return out

def use(element):
    """Loads an element's colour ramps, dark to light, for the painting code."""
    g = globals(); three = ELEMENTS[element]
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

def ridge(b, z, y, size, style):
    """What stands along the spine: blunt scutes, blades, tall spikes or a low sail."""
    if style == 'scute': box(b, [-1.2, y - 1.5, z], [2.4, 5.2 * size, 3.6], 'stub', [30, 0, 0])
    elif style == 'blade':
        box(b, [-.7, y - 1.5, z], [1.4, 6 * size, 3.4], 'blade', [42, 0, 0]); box(b, [-.4, y + 2.6 * size, z + 3.2 * size], [.8, 3.4 * size, 2], 'horn', [58, 0, 0])
    elif style == 'spike':
        box(b, [-1.5, y - 1.5, z], [3, 5.5 * size, 4], 'horn', [28, 0, 0]); box(b, [-.8, y + 2.6 * size, z + 1.8 * size], [1.4, 4.2 * size, 1.8], 'horn', [40, 0, 0])
    elif style == 'sail': box(b, [-.4, y - 1, z - 1], [.8, 4.4 * size, 5.4], 'fin', [16, 0, 0])

def limb(b, x, top, end, w, d, mat, extra=1, crack=(), out=0, tilt=0):
    """A leg segment from one joint to the next; joints are (y, z)."""
    l = math.hypot(top[0] - end[0], top[1] - end[1]) + extra
    pair(b, [x - w / 2 + out, top[0] - l + extra / 2, top[1] - d / 2], [w, l, d], mat,
         [math.degrees(math.atan2(end[1] - top[1], top[0] - end[0])), 0, tilt], [x, top[0], top[1]], crack)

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
    for b, x1, z1, x2, z2, w in ((wing, 20, -14, 15, 17, 1.8), (wing, 31, -9, 28, 21, 1.8), (tip, 43, -10, 43, 15, 1.6)):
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
        wing=.86, plates=3.2, ridge='scute', guards=1.15, cracks=True),
    'blitzer': dict(    # speed: thin, lean and all tail
        chest=(-22, 11, 11.5, 15.5, 29), torso=((-12, 8, 10.5, 17, 28.6), (-5, 8, 9.2, 18.6, 28), (2, 7, 7.8, 20, 27.2), (8, 7, 8.8, 19.2, 26.8)),
        neck_at=(24, -20), neck=((8.5, 7.6, 8.4, -38), (8.5, 6.2, 6.8, -14), (8, 5.4, 6, 16), (8, 5, 5.6, 22)), head=(blitzer_head, .95, 16),
        tail_at=(23, 13), tail=((14, 7, 6.8, -16), (15, 5.2, 5.2, -2), (15, 3.8, 3.8, 14), (14, 2.6, 2.6, 12)), end=(arrow, 1),
        front=((24, -16.5), (14, -10.5), (3.4, -17)), back=((24.5, 8.5), (15, 2.5), (9, 13), (2.4, 8)), leg_x=5.6, leg_w=(3.6, 4.6), foot=.72,
        wing=1, plates=0, ridge='sail', guards=0, cracks=False),
    'reaver': dict(     # attack: normal size, fit, and bladed everywhere
        chest=(-24, 13, 17, 12, 31.5), torso=((-13, 8, 15.5, 13.4, 31), (-5.5, 8, 13.6, 15.4, 30), (2, 7, 11.4, 17.4, 28.6), (8.5, 8, 13.2, 16, 28)),
        neck_at=(24.5, -21.5), neck=((7.5, 11.5, 11.6, -36), (7, 10, 10, -14), (7, 8.8, 9, 14), (6.5, 8, 8.6, 20)), head=(reaver_head, 1.02, 18),
        tail_at=(22, 14), tail=((12, 10.4, 10.4, -22), (12, 7.8, 8.2, 0), (12, 5.6, 6.2, 20), (11, 4, 4.6, 18)), end=(scythe, 1),
        front=((24, -17.5), (12.5, -11), (3.4, -17)), back=((23.5, 9.5), (13, 3.8), (8, 13.8), (2.6, 9)), leg_x=8.2, leg_w=(5.6, 7), foot=.95,
        wing=1.06, plates=1.8, ridge='blade', guards=.85, cracks=True),
    'powerhouse': dict( # all-round: the alpha, huge and muscular under a crown of horns
        chest=(-25, 14, 26, 11, 37), torso=((-13, 8, 23.5, 12.4, 35.5), (-5.5, 8, 21, 14, 34), (2, 7, 18, 16, 32), (8.5, 8, 20, 14.6, 31)),
        neck_at=(27.5, -22.5), neck=((8, 18, 17.5, -40), (7.5, 15.6, 15.4, -16), (7.5, 13.8, 13.8, 14), (7, 12.6, 12.6, 24)), head=(powerhouse_head, 1.06, 18),
        tail_at=(24, 14), tail=((14, 16.6, 15.6, -24), (14, 12.6, 12, 0), (13, 9.4, 9.2, 20), (12, 6.8, 6.8, 20)), end=(mace, 1.05),
        front=((27, -18.5), (14.5, -12), (3.8, -18)), back=((25.5, 9.5), (14.5, 3.6), (8.8, 14.6), (2.8, 9.5)), leg_x=12, leg_w=(8.8, 10.4), foot=1.25,
        wing=1.24, plates=2.6, ridge='spike', guards=1.2, cracks=True),
}
MOVES = {}      # bone -> (from, to, scale): parts drawn at a fixed spot, then carried to where this build needs them

def carry(names, start, end, scale):
    for n in names:
        MOVES[n] = (start, end, scale)
        by[n]['pivot'] = [round((by[n]['pivot'][i] - start[i]) * scale + end[i], 3) for i in range(3)]

def model(b):
    bones.clear(); by.clear(); cubes.clear(); MOVES.clear()
    bones.extend({k: (list(v) if k == 'pivot' else v) for k, v in q.items() if k in ('name', 'parent', 'pivot')} for q in RIG)
    by.update({q['name']: q for q in bones})
    hot = lambda *f: f if b['cracks'] else ()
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
        if b['ridge'] == 'scute': pair('chest', [x + 2, hi - 2, z + 4], [2.4, 4, 3.6], 'stub', [26, 0, 24])
        else: curve('chest', [(x + 2, hi - 2, z + 6), (x + 5 * g, hi + 3 * g, z + 9), (x + 6 * g, hi + 5.4 * g, z + 13)], [(2.8 * g, 2.8 * g), (1.6 * g, 1.6 * g)], ['horn', 'horntip'])
    # Neck: round rings that narrow toward the head.
    y, z = b['neck_at']
    for i, (l, w, h, bend) in enumerate(b['neck'], 1):
        n = f'neck{i}'; by[n].update(pivot=[0, y, z], rotation=[bend, 0, 0]); z -= l; lo, hi = y - h / 2, y + h / 2
        round_part(n, z - 1, l + 4, w, lo, hi)
        box(n, [-w * .28, lo - .7, z], [w * .56, 2.6, l + 1.4], 'belly')
        roof(n, z, l + .6, w * .84, hi + b['plates'] * .5, 30, b['plates'] * .8); ridge(n, z + l * .3, hi + b['plates'] * .5, .85 - i * .06, b['ridge'])
    draw, scale, bend = b['head']; draw()
    carry(('head', 'eyes', 'lowerjaw', 'lefthorn', 'righthorn'), (0, 30, -48), (0, y, z), scale); by['head']['rotation'] = [bend, 0, 0]
    # Tail, tapering all the way to whatever this build swings.
    y, z = b['tail_at']
    for i, (l, w, h, bend) in enumerate(b['tail'], 1):
        n = f'tail{i}'; by[n].update(pivot=[0, y, z], rotation=[bend, 0, 0]); lo, hi = y - h / 2, y + h / 2
        round_part(n, z - 1.5, l + 3, w, lo, hi)
        box(n, [-w * .28, lo - .5, z], [w * .56, 2, l - 1], 'belly')
        for k in range(2):
            zz = z + k * l / 2 - .5
            roof(n, zz, l / 2 + 1, w * .84, hi + b['plates'] * .45, 31, b['plates'] * .75); ridge(n, zz + 1.5, hi + b['plates'] * .45, .85 - i * .1, b['ridge'])
        z += l
    before = len(cubes); draw, scale = b['end']; draw()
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
    # Wings hang from the top of the shoulders.
    wings(hot('up')); z, l, w, lo, hi = b['torso'][0]
    for side, sign in (('left', 1), ('right', -1)):
        carry((side + 'wing', side + 'wingtip'), (sign * 8, 29, -8), (sign * (w / 2 - 2.4), hi - 2.4, -8.5), b['wing'])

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
            elif mat == 'fin':                                   # thin skin: dark at the root, hot along the top
                c = rgb(EMBER[2]) if j == 0 else tone(WING, 4.4 - 3.6 * down + .8 * chip + facing * .4)
            elif mat == 'rock':                                  # the body under the plates: scales in shadow
                row = j // 3; seam = j % 3 == 2 or (i + row * 2) % 5 == 4
                c = tone(ROCK, 2.7 - 1.5 * down + facing * .7 + .7 * chip - (1.1 if seam else 0) + (.6 if j % 3 == 0 and not seam else 0))
            else:                                                # plates, horns and stubs
                v = {'plate': 3.4, 'stub': 4.2, 'horn': 3.1, 'blade': 3.6, 'rib': 2.6}[mat] - 1.7 * down + facing + 1.05 * chip
                if j == 0: v += 1.5 if chip > -.5 else .5        # worn, lit lip
                elif j == 1 and chip > .2: v += .6
                if j == h - 1 and h > 2: v -= 1.4                # shadow under the edge
                if i == 0 and w > 3: v += .5
                if i == w - 1 and w > 3: v -= .8
                c = tone(ROCK, v)
            img.putpixel((i, j), c)
    if crk: crack(img, w, h, seed)
    return img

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
            if y + h + 1 > TEX: raise ValueError('atlas is full')
            c['uv'][face] = {'uv': [x, y], 'uv_size': [w, h]}
            jobs.append((x, y, w, h, mat, face, face in crk, seed, right, abs(c['origin'][0]) - (sx if right else 0), c['origin'][2]))
            x += w + 1; shelf = max(shelf, h)
    return jobs, y + shelf

def sheet(jobs):
    atlas = Image.new('RGBA', (TEX, TEX))
    for x, y, w, h, mat, face, crk, seed, right, x0, z0 in jobs:
        if mat.startswith('web'):
            skin = web(w, h, x0, z0, not right)
            if face == 'down': skin = skin.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
        else:
            skin = paint(w, h, mat, SWAP.get(face, face) if right else face, crk, seed)
            if right: skin = skin.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
        atlas.paste(skin, (x, y))
    raw = atlas.tobytes(); shine = {bytes(c) for c in GLOW}
    lit = Image.frombytes('L', atlas.size, bytes(255 if raw[i:i + 4] in shine else 0 for i in range(0, len(raw), 4)))
    glow = Image.new('RGBA', (TEX, TEX)); glow.paste(atlas, mask=lit)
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
                if key in c: c[key] = [round(v, 3) for v in c[key]]

def main():
    out = ASSETS / 'textures/entity/dragon_build'; out.mkdir(parents=True, exist_ok=True)
    for name, b in BUILDS.items():
        model(b); jobs, used = layout()
        for element in ELEMENTS:
            use(element); atlas, glow = sheet(jobs)
            for im, end in ((atlas, ''), (glow, '_glow')): im.save(out / f'{name}_{element}{end}.png')
        finish()
        geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
            'identifier': f'geometry.eternia.dragon_{name}', 'texture_width': TEX, 'texture_height': TEX,
            'visible_bounds_width': 9, 'visible_bounds_height': 5, 'visible_bounds_offset': [0, 1.5, 0]}, 'bones': bones}]}
        (ASSETS / f'geo/dragon_{name}.geo.json').write_text(json.dumps(geo, separators=(',', ':')) + '\n')
        (ASSETS / f'animations/dragon_{name}.animation.json').write_bytes(ANIMATIONS)
        print(f'{name}: {len(cubes)} boxes, sheet used to row {used}')

if __name__ == '__main__': main()
