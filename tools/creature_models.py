#!/usr/bin/env python3
"""Hand-sculpted creatures: shapes, paint and moves of their own, in place of the shared box rigs.

tools/generate_creatures.py calls draw() for every creature in SCULPTED, so ids, stats, drops and spawns stay in the roster.
Models only: python3 tools/creature_models.py [id ...]   (needs Pillow). All art here is original.
"""
import json, math, sys
from pathlib import Path
from sculpt import Sculpt, arc, lerp, ramp, rnd

ASSETS = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/eternia'
S, C = math.sin, math.cos
IVORY = ramp('4a3420 7a5a38 a98658 d0b181 ead6ab faf0d2')
CLAW = ramp('17120f 2b221c 43372d 63523f 8a7558 b39d78')
MOSS = ramp('18240f 26391a 385225 4f6e30 6c8d3f 8fae55 b7cc79')
NOSE = ramp('0d0a0b 1b1516 2c2324 453738 665354')

# ---------------------------------------------------------------- moves
def clip(length, loop, tracks, step=.1):
    """tracks: (bone, channel) -> fn(t) giving x, y, z. {s} drives both sides, the right one mirrored."""
    out = {}; n = max(1, round(length / step))
    for (name, channel), fn in tracks.items():
        for s, m in ((('l', 1), ('r', -1)) if '{s}' in name else (('', 1),)):
            keys = {}
            for i in range(n + 1):
                t = i * length / n; x, y, z = fn(0. if loop and i == n else t)
                if m < 0: x, y, z = (x, -y, -z) if channel == 'rotation' else (-x, y, z)
                keys[f'{round(t, 3):g}'] = [round(x, 2) + 0., round(y, 2) + 0., round(z, 2) + 0.]
            out.setdefault(name.format(s=s), {})[channel] = keys
    return {'loop': loop, 'animation_length': length, 'bones': out}
def hump(t, a, peak, b):
    """0 at a, 1 at peak, 0 at b, soft at both ends."""
    x = (t - a) / (peak - a) if t < peak else (b - t) / (b - peak); x = max(0, min(1, x)); return x * x * (3 - 2 * x)
R, P = 'rotation', 'position'

def beast_moves(stride=26, pace=.8, lift=34, breath=3., tail=(), sway=8, ears=0, head_low=0, extra=None, blow=1.):
    """Four legs with knees: the lower leg folds while the leg swings forward, the back rolls and the tail follows late."""
    w, u = math.tau / pace, math.tau / breath; walk, idle = {}, {}
    for leg, off in (('leg_fl', 0), ('leg_br', .08), ('leg_fr', .5), ('leg_bl', .58)):
        ph = off * math.tau
        walk[leg, R] = lambda t, ph=ph: (stride * S(w * t + ph), 0, 0)
        walk[leg + '_low', R] = lambda t, ph=ph: (lift * max(0, -C(w * t + ph)), 0, 0)
        walk[leg + '_paw', R] = lambda t, ph=ph: (-stride * .55 * S(w * t + ph) + 8 * max(0, -C(w * t + ph)), 0, 0)
    walk['body', P] = lambda t: (0, .55 * S(2 * w * t), 0); walk['body', R] = lambda t: (.9 * S(2 * w * t + 1), 0, 1.6 * S(w * t))
    walk['head', R] = lambda t: (head_low + 2.5 * S(2 * w * t + 2), 1.5 * S(w * t), 0)
    idle['body', P] = lambda t: (0, .22 * S(u * t), 0); idle['head', R] = lambda t: (head_low * .4 + 2.2 * S(u * t - .6), 4 * S(u * t * 1), 0)
    for i, b in enumerate(tail):
        walk[b, R] = lambda t, i=i: (2 * S(2 * w * t - i), sway * S(w * t - i * .8), 0); idle[b, R] = lambda t, i=i: (1.5 * S(u * t - i * .5), sway * .8 * S(u * t - i * .7), 0)
    if ears:
        walk['ear_{s}', R] = lambda t: (ears * .5 * S(2 * w * t), 0, 0); idle['ear_{s}', R] = lambda t: (0, 0, ears * hump(t, breath * .55, breath * .62, breath * .72))
    strike = {('head', R): lambda t: (-20 * blow * hump(t, 0, .18, .34) + 20 * blow * hump(t, .2, .36, .6), 0, 0), ('head', P): lambda t: (0, 0, -2.2 * hump(t, .15, .36, .6)),
              ('jaw', R): lambda t: (30 * hump(t, .05, .26, .42), 0, 0), ('body', R): lambda t: (-4 * hump(t, 0, .18, .36) + 5 * hump(t, .2, .38, .6), 0, 0), ('body', P): lambda t: (0, 0, -1.8 * hump(t, .15, .36, .6))}
    moves = {'idle': (breath, True, idle), 'walk': (pace, True, walk), 'attack': (.6, False, strike)}
    for k, v in (extra or {}).items(): moves[k][2].update(v)
    return {k: clip(l, loop, tr, .05 if k == 'attack' else pace / 10 if k == 'walk' else .15) for k, (l, loop, tr) in moves.items()}

def legs(a, front, back):
    """Bones for four legs with knee and paw: front, back = (hip, knee, ankle)."""
    for end, (hip, knee, ankle) in (('f', front), ('b', back)):
        n = 'leg_' + end + '{s}'; a.bone(n, 'body', hip); a.bone(n + '_low', n, knee); a.bone(n + '_paw', n + '_low', ankle)

# ---------------------------------------------------------------- Barkmaul: a walking rampart of bark with digging paws
def barkmaul():
    a = Sculpt({'fur': ('fur', ramp('20120d 38211a 543224 724830 935f3e b47b52 d29c6e')), 'pale': ('fur', ramp('4a3222 684a31 896544 a9835b c7a277 dfc199')),
                'bark': ('bark', ramp('15100c 281e16 3d2f22 564432 725c44 93795a b69b77')), 'wood': ('ring', ramp('5a3c22 80582f a87a45 cc9e62 e5c48b')), 'moss': ('leaf', MOSS), 'shelf': ('plate', ramp('6b2f16 994a1e c56c2c e39448 f5c07a fde4b2')),
                'horn': ('horn', IVORY), 'claw': ('horn', CLAW), 'nose': ('plate', NOSE), 'eye': ('eye', ramp('1a0d05 7a3c0c d47c1a ffb53d ffe08a'))})
    a.bone('root'); a.bone('body', 'root', (0, 15, 0)); a.bone('head', 'body', (0, 17, -13)); a.bone('jaw', 'head', (0, 13, -17)); a.bone('ear_{s}', 'head', (4.6, 21, -16)); a.bone('tail', 'body', (0, 16, 16))
    legs(a, ((6.5, 16, -7), (8, 8.5, -7.5), (8.3, 3, -8)), ((5.5, 13, 11), (6.3, 7, 10), (6.3, 2.5, 13)))
    # Body: a high hump over the shoulders, falling to a low rump.
    a.body('body', [(0, 13.5, 16, 11, 9), (0, 14.5, 9, 16, 13.5), (0, 15.6, 1, 17.5, 15.5), (0, 18, -8, 18, 17), (0, 17, -14, 13, 13)], 'fur')
    a.bar('body', (0, 8.6, 10), (0, 9, -10), 11, 3, 'pale', t=-.5)
    for y, z0, z1, l, fl in ((12, -11, 13, 6, 8), (16, -4, 15, 6, 16)): a.fringe('body', 8.2, y, z0, z1, l, 'fur', fl, t=-.2)
    # Three plates down each shoulder, the upper lapping over the lower, each ending in a hook.
    for i, (x, y, l, w, tilt) in enumerate(((10, 15.5, 7, 10, 12), (8.6, 20, 7.5, 12, 34), (5.4, 23.6, 7.5, 13, 60))):
        a.box('body', [x, y - l + 2, -13 + i * .6], [2.6, l, w], 'bark', [0, 0, -tilt], [x, y + 2, -7], both=True, t=.2 * i)
        a.box('body', [x + 1.6, y - l + 3.2, -11.6 + i * .6], [2, l - 2.6, w - 3], 'bark', [0, 0, -tilt], [x, y + 2, -7], both=True, t=.7 + .2 * i)
    for x, y, z, k in ((11.6, 12.6, -9, .8), (13, 17.4, -8, 1.05), (11, 23, -6.5, 1.1)): a.horn('body', arc((x, y, z), (1, .25, .1), (-.15, 1, .55), 5, lambda i: 2.3 * k * (1 - i * .1)), 3 * k, .9, 'bark', both=True)
    # Slabs along the spine with moss in the cracks and shelf fungus on the flank.
    for i, (y, z, w, l, up) in enumerate(((25, -14, 9, 8, -14), (26.2, -9, 11, 8.5, 2), (24.4, -2.5, 11, 8.5, 14), (22.4, 4, 10, 8, 14), (20, 10, 8, 7.5, 24))):
        a.box('body', [-w / 2, y, z], [w, 2.4, l], 'bark', [up, 0, 0], t=.35); a.box('body', [-w / 2 + 2, y + 1.6, z + .8], [w - 4, 2, l - 2.4], 'bark', [up, 0, 0], t=1)
    for x, y, z, w, h, l in ((-6, 27.2, -6.5, 7, 3, 7), (.4, 25.8, 1.4, 5.6, 3, 6), (-4, 23, 8.4, 5.6, 2.8, 6), (2.6, 27.4, -11.6, 4.4, 2.6, 4.4)): a.leaves('body', [x, y, z], [w, h, l], 'moss', t=.5)
    for x, y, z in ((8.4, 17, 3), (8.6, 14.8, 5.6), (8.2, 18.6, 6.8)): a.box('body', [x - 1, y, z], [4, 1.2, 4.2], 'shelf', [0, 20, -8]); a.box('body', [x - 1, y - .8, z + .7], [3, .8, 2.8], 'shelf', [0, 20, -8], t=-2)
    # Head: low and broad, a bark brow over deep eyes, short muzzle, tusks out of the jaw.
    a.body('head', [(0, 17, -11, 13, 12), (0, 16.6, -17, 12, 11), (0, 15.6, -21, 9.5, 8.5)], 'fur')
    a.body('head', [(0, 14.6, -19, 7.6, 6), (0, 13.8, -26.5, 6.4, 4.8)], 'pale')
    a.box('head', [-2.4, 14.2, -28.2], [4.8, 3, 2.4], 'nose'); a.box('head', [.7, 14.8, -28.5], [1.2, 1, .5], 'nose', both=True, t=-2)
    a.box('head', [-6, 19.2, -24], [12, 2.4, 7.6], 'bark', [14, 0, 0], t=.5); a.box('head', [-3.4, 21, -20.6], [6.8, 2.2, 7], 'bark', [10, 0, 0], t=1)
    a.horn('head', arc((4.8, 20.6, -21), (1, .2, -.3), (.5, .9, .4), 3, 1.3), 1.8, .8, 'bark', both=True, t=.4)
    a.box('head', [3.5, 17.1, -23.7], [2.1, 1.8, 2.2], 'eye', [0, -16, 0], both=True, slit=0); a.box('head', [3, 16.5, -23.2], [3.1, 3, 2.2], 'nose', [0, -16, 0], both=True, t=-1)
    a.fringe('head', 5.6, 15, -20, -11, 6, 'fur', 12)
    a.box('ear_{s}', [3.8, 20.6, -15.4], [4.4, 4.4, 1.8], 'fur', [0, 0, 24], (4.6, 21, -15)); a.box('ear_{s}', [4.8, 21.2, -15.8], [2.4, 2.6, .8], 'pale', [0, 0, 24], (4.6, 21, -15), t=-1)
    a.body('jaw', [(0, 11.4, -16, 8, 3.6), (0, 11, -24.6, 5.6, 2.8)], 'pale', t=-.6); a.box('jaw', [-2, 12, -25], [4, .8, 7], 'nose', t=.4)
    a.horn('jaw', arc((3.1, 12, -23), (.9, .2, -.6), (-.05, 1, -.15), 5, lambda i: 2.1 - i * .15), 2.2, .7, 'horn', both=True)
    a.horn('jaw', arc((3.4, 12.2, -19.5), (.8, .5, -.2), (.1, 1, 0), 3, 1.3), 1.5, .6, 'horn', both=True)
    a.lock('jaw', (0, 10, -22), 5, 5, 'pale', [-14, 0, 0], t=-.3)
    # Forelegs: tree-trunk arms that widen into spades.
    a.leg('leg_f{s}', (6.8, 17, -7), (8.2, 8, -7.5), 8, 9, 'fur'); a.leg('leg_f{s}_low', (8, 9, -7.5), (8.4, 2.6, -8), 8.4, 8.6, 'fur', t=-.2)
    a.box('leg_f{s}_low', [11, 3, -12], [2.2, 7, 8], 'bark', [0, 0, -5], t=.5); a.box('leg_f{s}_low', [5, 4, -13.2], [7, 5.6, 2], 'bark', [-7, 0, 0], t=.8)
    a.box('leg_f{s}_paw', [3.4, 0, -14.4], [10, 4, 11], 'fur', t=-.5); a.box('leg_f{s}_paw', [4.2, 2.6, -13.4], [8.4, 2.4, 8], 'bark', [8, 0, 0], t=.4)
    for i in range(4): a.horn('leg_f{s}_paw', arc((4.5 + i * 2.6, 2.6, -13.6), (-.1 + i * .08, .25, -1), (0, -.8, -.7), 4, 1.75), 2, .7, 'claw')
    a.horn('leg_f{s}_paw', arc((3.8, 2.4, -9), (-.8, .1, -.8), (0, -.6, -1), 3, 1.4), 1.6, .7, 'claw')
    # Hind legs.
    a.leg('leg_b{s}', (5.4, 14.5, 11), (6.4, 7, 9.6), 8.4, 10, 'fur'); a.leg('leg_b{s}_low', (6.3, 7.6, 10), (6.3, 2, 13), 6, 6, 'fur', t=-.3)
    a.box('leg_b{s}_paw', [2.9, 0, 7.4], [7, 3.2, 8.6], 'fur', t=-.5)
    for i in range(3): a.horn('leg_b{s}_paw', arc((4.3 + i * 2.1, 1.8, 8), (0, .1, -1), (0, -.6, -.8), 3, 1.2), 1.5, .7, 'claw')
    a.body('tail', [(0, 16, 15, 6, 6), (0, 14.4, 20, 4.4, 4.4)], 'fur'); a.lock('tail', (0, 15.4, 20.6), 5, 6, 'fur', [20, 0, 0])
    return a, beast_moves(stride=22, pace=1., lift=30, breath=3.6, tail=['tail'], sway=9, ears=14, blow=1.1, extra={
        'attack': {('leg_f{s}', R): lambda t: (-42 * hump(t, .02, .24, .44), 0, 6 * hump(t, .02, .24, .44)), ('leg_f{s}_low', R): lambda t: (24 * hump(t, 0, .14, .3), 0, 0)}})

# ---------------------------------------------------------------- Rakefox: long legs, tall ears, a brush full of barbs
def rakefox():
    a = Sculpt({'fur': ('fur', ramp('3a160d 5c2514 82381c a85029 c96d38 e18f53 f3b67d')), 'dark': ('fur', ramp('0f0a0c 1c1315 2c1e20 41302f 5a4543 776060')),
                'cream': ('fur', ramp('8a6a4c ad8b67 cbaa84 e3c9a4 f3e2c6 fdf5e6')), 'barb': ('horn', ramp('1b1012 3a1f1a 6e3a24 b06a3a e2a868 fbe0ae')), 'skin': ('plate', ramp('4c211d 74352c 9c5344 bf7764 d99c88')),
                'nose': ('plate', NOSE), 'claw': ('horn', CLAW), 'tooth': ('horn', IVORY), 'eye': ('eye', ramp('140a04 8a4b08 e89a1c ffd050 fff0a8'))})
    a.bone('root'); a.bone('body', 'root', (0, 12, 0)); a.bone('neck', 'body', (0, 14.5, -7)); a.bone('head', 'neck', (0, 18.4, -10.6)); a.bone('jaw', 'head', (0, 16.6, -14)); a.bone('ear_{s}', 'head', (2.4, 21, -11.4))
    a.bone('tail', 'body', (0, 13.4, 9)); a.bone('tail2', 'tail', (0, 14, 14)); a.bone('tail3', 'tail2', (0, 16.4, 20))
    legs(a, ((2.8, 13, -5.6), (3, 7, -5), (3, 2, -5.6)), ((2.8, 12.6, 6.4), (3.2, 7.6, 5), (3.2, 2.2, 8.4)))
    a.body('body', [(0, 12.8, 9.5, 5.6, 6), (0, 13, 5, 7, 7.4), (0, 12.8, -1, 6.6, 7.4), (0, 13, -6.4, 7.8, 9), (0, 13.6, -8.6, 6.6, 7.6)], 'fur')
    a.bar('body', (0, 9.6, 5), (0, 8.9, -6), 4.4, 1.8, 'cream', t=-.6); a.fringe('body', 3.1, 11.4, -7, 7, 3.6, 'fur', 10, t=-.4)
    # A dark stripe of guard hairs, standing higher toward the shoulders.
    for i in range(8): z = -8 + i * 2.2; a.horn('body', arc((0, 16.4 - .04 * i * i * .4, z), (0, .7, .7), (0, .25, 1), 2, 2.1 - i * .12), 1.7, .7, 'dark')
    a.horn('body', arc((1.7, 16.2, -7), (.4, .6, .8), (.2, .1, 1), 3, 1.6), 1.4, .6, 'dark', both=True)
    # Neck and a layered cream ruff.
    a.body('neck', [(0, 14, -6.6, 6.4, 7.4), (0, 18, -10.4, 5.4, 5.8)], 'fur')
    for y, z, w, l, up in ((17.4, -13, 5, 5, -20), (15.6, -12, 6.6, 6, -26), (13.6, -10.8, 6.4, 5.6, -34)): a.lock('neck', (0, y, z), w, l, 'cream', [up, 0, 0])
    a.lock('neck', (3, 17.4, -10.6), 5, 5.6, 'cream', [-14, -50, -12], both=True, t=-.5); a.body('neck', [(0, 13, -9.4, 5, 5), (0, 16.4, -11.6, 4.2, 4)], 'cream', t=-.4)
    # Head: wedge skull, thin muzzle, cheek tufts, masked eyes.
    a.body('head', [(0, 19, -9.4, 6.4, 5.6), (0, 18.8, -13, 6.8, 5.8), (0, 18, -15, 4.8, 4.4)], 'fur')
    a.body('head', [(0, 17.6, -14.4, 3.4, 3), (0, 16.9, -20, 2.2, 2)], 'fur', t=.2); a.bar('head', (0, 16.5, -14), (0, 16.2, -19.8), 3, 1.5, 'cream')
    a.box('head', [-1.2, 16.9, -22.4], [2.4, 1.8, 1.8], 'nose'); a.box('head', [2.2, 18.7, -15.4], [1.5, 1.5, 1], 'eye', [0, -28, 0], both=True); a.box('head', [1.8, 18.3, -15], [2.2, 2.4, 1], 'dark', [0, -28, 0], both=True)
    a.bar('head', (2.6, 18.3, -14.6), (1.2, 17.4, -18.4), .9, 1.2, 'dark', both=True)
    for y, l, out in ((18.6, 5, 34), (17.4, 4.6, 18)): a.lock('head', (2.9, y, -12), 3.6, l, 'cream', [0, -38, -out], both=True)
    a.box('jaw', [-1.3, 15.3, -19], [2.6, 1.1, 5.4], 'cream', t=-.7); a.horn('head', [(.9, 16.2, -19), (.9, 14.9, -19.1)], .6, .5, 'tooth', both=True)
    # Ears nearly as long as the head: outer shell, skin inside, dark tip.
    e = [0, -8, 15]; q = (2.4, 21, -11.4)
    for x, y, w, l, m, z, t in ((.5, 20.4, 4, 3.6, 'fur', -11.8, 0), (.8, 23.6, 3.4, 3, 'fur', -11.8, .3), (1.2, 26.2, 2.4, 2.4, 'dark', -11.8, .4), (1.7, 28.2, 1.3, 1.8, 'dark', -11.8, .2)): a.box('ear_{s}', [x, y, z], [w, l, 1.4], m, e, q, t=t)
    a.box('ear_{s}', [1.4, 21, -12.3], [2.2, 4.4, .6], 'skin', e, q); a.lock('ear_{s}', (1.4, 24, -12.5), 2, 3.6, 'cream', e)
    # Legs with dark socks.
    a.leg('leg_f{s}', (2.7, 14, -5.8), (3, 6.8, -5), 3.4, 4.8, 'fur'); a.leg('leg_f{s}_low', (3, 7.4, -5), (3, 1.4, -5.6), 2.3, 2.5, 'dark'); a.lock('leg_f{s}_low', (3, 7.6, -3.6), 2.6, 3, 'fur', [16, 0, 0])
    a.box('leg_f{s}_paw', [1.5, 0, -8], [3, 1.9, 4], 'dark', t=-.3)
    a.leg('leg_b{s}', (2.7, 14, 6.8), (3.2, 7.4, 4.8), 4, 6.2, 'fur'); a.leg('leg_b{s}_low', (3.2, 7.8, 5), (3.2, 5.4, 8.6), 2.6, 3, 'fur', t=-.4); a.leg('leg_b{s}_low', (3.2, 6, 8.6), (3.2, 1.2, 8.2), 2.1, 2.3, 'dark')
    a.box('leg_b{s}_paw', [1.7, 0, 5.6], [3, 1.8, 4], 'dark', t=-.3)
    for leg, x, z in (('leg_f{s}_paw', 1.9, -7.8), ('leg_b{s}_paw', 2.1, 5.8)):
        for i in range(3): a.horn(leg, arc((x + i * 1.05, .9, z), (0, .1, -1), (0, -.7, -.7), 2, .9), .8, .5, 'claw')
    # The brush: a fat plume with a cream tip, and barbs fanned out of it like the tines of a rake.
    a.body('tail', [(0, 13.4, 8.6, 3, 3), (0, 14, 14.4, 5, 5)], 'fur'); a.body('tail2', [(0, 14, 13.6, 5.6, 5.6), (0, 16.2, 20.4, 7.6, 7.4)], 'fur')
    a.body('tail3', [(0, 16.4, 19.6, 7, 6.8), (0, 19, 25, 5.4, 5.2)], 'cream', t=-.3); a.body('tail3', [(0, 19, 25, 3.6, 3.4), (0, 20.6, 28.4, 2, 2)], 'cream', t=.6)
    for bone, z, y, r, n, l in (('tail', 13, 14, 2.2, 5, 1.6), ('tail2', 16, 14.8, 2.8, 7, 2.1), ('tail2', 19.4, 16, 3.3, 7, 2.4), ('tail3', 22.6, 17.6, 2.8, 7, 2)):
        for i in range(n):
            g = math.radians(-105 + 210 * i / (n - 1)); x, up = S(g), C(g); a.horn(bone, arc((x * r, y + up * r, z), (x, up, .8), (x * .5, up * .5 + .15, 1), 3, l), 1.1, .4, 'barb')
    return a, beast_moves(stride=32, pace=.7, lift=46, breath=3., tail=['tail', 'tail2', 'tail3'], sway=11, ears=20, extra={
        'walk': {('neck', R): lambda t: (6 + 3 * S(math.tau * t / .35), 0, 0)}, 'idle': {('neck', R): lambda t: (1.5 * S(math.tau * t / 3), 3 * S(math.tau * t / 3), 0)},
        'attack': {('neck', R): lambda t: (-14 * hump(t, 0, .18, .32) + 24 * hump(t, .2, .36, .6), 0, 0), ('tail', R): lambda t: (34 * hump(t, 0, .25, .6), 0, 0), ('ear_{s}', R): lambda t: (26 * hump(t, 0, .3, .6), 0, 0)}})

# ---------------------------------------------------------------- Canopy Titan: a grove that walks on its roots
def canopy_titan():
    a = Sculpt({'bark': ('bark', ramp('1a140f 2c2218 423424 5c4a33 786346 96805d b8a27c')), 'pale': ('bark', ramp('4a3b26 6b5737 8d764d ae9668 cdb888 e6d7ae')), 'ring': ('ring', ramp('5c4122 86622f b08a49 d3b06c ead29a')),
                'leaf': ('leaf', ramp('11240f 1d3917 2c5320 3f6e2b 588a37 78a84a a3c86b')), 'gold': ('leaf', ramp('2c3a10 485a16 6b7c1f 93a02f bcc24a dfdf79')), 'moss': ('leaf', MOSS), 'soil': ('plate', ramp('17100c 2a1d14 3e2c1e 573f2b 735740')),
                'sap': ('glow', ramp('7a3a06 b8640d e8941d ffc046 ffe28c fff6cf')), 'eye': ('eye', ramp('241503 a8660c f0ac2c ffd96a fff6c4')), 'dark': ('plate', NOSE)})
    a.bone('root'); a.bone('body', 'root', (0, 34, 0)); a.bone('neck', 'body', (0, 38, -18)); a.bone('head', 'neck', (0, 40, -32)); a.bone('jaw', 'head', (0, 35, -35)); a.bone('canopy', 'body', (0, 46, 2)); a.bone('tail', 'body', (0, 34, 19))
    legs(a, ((11, 33, -12), (13.5, 18, -14), (14, 6, -13)), ((11, 32, 13), (13, 18, 12), (13.5, 6, 14)))
    # Trunk of a body, ribbed with roots that wind around it.
    a.body('body', [(0, 33, 20, 17, 16), (0, 34, 12, 25, 22), (0, 34.5, 0, 26, 23), (0, 36.5, -12, 27, 24), (0, 37, -20, 17, 17)], 'bark')
    for i in range(6):
        z = -15 + i * 6.2; lean = 5 * S(i * 1.9)
        a.horn('body', [(3, 47.6 - abs(i - 2) * .5, z), (10.5, 44.5, z + lean * .4), (14.2, 36.5, z + lean), (12.6, 28, z + lean * 1.4), (6.4, 22.6, z + lean), (0, 21.6, z)], 4.2, 3, 'bark', both=True, t=-.9 + .5 * (i % 2))
    a.bar('body', (0, 23, 14), (0, 24.4, -14), 13, 4, 'pale', t=-1)
    for z, l in ((-13, 9), (-4, 12), (5, 8), (13, 11)):
        for x in (4, -6): a.horn('body', arc((x, 23, z), (x * .05, -1, .2), (-x * .06, -1, -.4), 4, l / 4), 1.8, .6, 'pale', t=-.8)
    # Sap glowing in a split on each flank.
    for z, y, h in ((-8, 31, 8), (4, 33, 7)): a.box('body', [13, y, z], [.9, h, 2.2], 'sap', [12, 0, 0], both=True); a.box('body', [12.8, y - .8, z - 1], [.6, h + 1.6, 4.2], 'dark', [12, 0, 0], both=True, t=-1)
    # Soil bed, moss, and the grove itself: three trunks whose limbs lock together under the crown.
    a.box('body', [-11, 45, -14], [22, 3.6, 29], 'soil'); a.leaves('body', [-12.5, 46.6, -15.5], [25, 3.4, 13], 'moss', t=.4); a.leaves('body', [-11.5, 46.2, -3], [23, 3.6, 19], 'moss', [4, 0, 0], t=.1)
    a.fringe('body', 12, 48, -15, 14, 9, 'moss', 10, t=.3); a.fringe('body', 10, 48.6, -13, 15, 5, 'moss', 26, t=.9)
    trunks = (((0, 46, -7), (-3, 56, -9), (1, 66, -8), 6), ((-6, 46, 5), (-9, 55, 7), (-6, 64, 5), 4.6), ((6, 46, 7), (10, 54, 7), (8, 63, 6), 4.6))
    for p, q, r, w in trunks: a.body('canopy', [(*p, w, w), (*q, w * .85, w * .85), (*r, w * .6, w * .6)], 'bark', t=.3)
    for p, q in (((-3, 56, -9), (-12, 63, -12)), ((-3, 57, -9), (9, 64, -13)), ((-9, 55, 7), (-16, 62, 3)), ((-8, 57, 7), (2, 64, 12)), ((10, 54, 7), (17, 61, 2)), ((9, 57, 7), (3, 65, -1)), ((10, 55, 7), (12, 62, 15))): m = lerp(p, q, .5); m[1] -= 1.5; a.horn('canopy', [p, m, q], 2.8, 1.8, 'bark', t=.4)
    for x, y, z, w, h, l, m, t in ((-14, 62, -20, 24, 9, 20, 'leaf', -.8), (-20, 60, -7, 20, 9, 20, 'leaf', -.6), (2, 60, -8, 19, 9, 19, 'leaf', -.5), (-9, 61, 4, 21, 9, 18, 'leaf', -.9),
                                 (-10, 68, -15, 19, 8, 17, 'leaf', .2), (-14, 67.5, -3, 16, 8, 15, 'leaf', 0), (1, 67, -4, 16, 8, 15, 'leaf', .3), (-6, 73.5, -9, 14, 7, 14, 'leaf', .8), (5, 65.5, -18, 9, 6, 9, 'gold', .3), (-19, 66.5, 1, 8, 6, 8, 'gold', 0), (3, 73, 1, 8, 5, 8, 'gold', .4)):
        a.leaves('canopy', [x, y, z], [w, h, l], m, [3 * S(x), 9 * S(x + z), 3 * C(z)], t)
    for i, (x, z, l) in enumerate(((-13, -17, 14), (8, -18, 11), (-18, 0, 13), (19, 1, 15), (16, -6, 9), (-12, 18, 12), (6, 19, 14), (-17, 10, 9))):
        a.lock('canopy', (x, 62.5, z), 3.4, l, 'leaf', [0, 50 * S(i * 2.3), 0], t=.2); a.lock('canopy', (x, 62.5, z), 3.4, l * .8, 'leaf', [0, 90 + 50 * S(i * 2.3), 0], t=-.3)
        if i % 2: a.box('canopy', [x - 1.3, 60.5 - l, z - 1.3], [2.6, 3, 2.6], 'sap'); a.box('canopy', [x - 1.7, 63 - l, z - 1.7], [3.4, 1, 3.4], 'pale', t=-1)
    # Neck and head: a mossy stump of a face with a long root beard and broken antlers of wood.
    a.body('neck', [(0, 38, -16, 15, 15), (0, 40.5, -34, 12, 12)], 'bark')
    for x, y in ((6, 44), (7, 36), (3.6, 32.6)): a.horn('neck', [(x, y, -16), (x * 1.12, y + 1, -22), (x * .85, y + 1.6, -29)], 3.2, 2.2, 'bark', both=True, t=.4)
    a.leaves('neck', [-5.5, 45, -29], [11, 2.6, 13], 'moss', [10, 0, 0], .3); a.fringe('neck', 5.8, 46, -28, -17, 6, 'moss', 14, t=.3)
    n0 = len(a.boxes)
    a.body('head', [(0, 41, -27, 13, 13), (0, 40.5, -34, 13.6, 13), (0, 39, -39, 9.6, 9.6)], 'bark', t=.5)
    a.box('head', [-7.2, 43.2, -43], [14.4, 3.2, 10], 'bark', [12, 0, 0], t=.8); a.box('head', [-2.3, 36.6, -44.6], [4.6, 8.6, 6], 'bark', [-10, 0, 0], t=.9); a.box('head', [3, 37, -41.6], [4, 3.6, 4], 'bark', [0, -20, -8], both=True, t=.5)
    a.box('head', [3, 40.4, -42.2], [3.4, 2.6, 2.2], 'eye', [0, -14, -8], both=True, slit=0); a.box('head', [2.4, 39.6, -41.7], [4.6, 4.2, 2.2], 'dark', [0, -14, -8], both=True, t=-1)
    a.leaves('head', [-6, 46.6, -38], [12, 2.6, 11], 'moss', [6, 0, 0], .6)
    for pts, w in ((arc((5, 46.6, -33), (.9, .5, .1), (.4, 1, .3), 5, 2.7), 3.4), (arc((8.8, 50, -32.5), (1, .1, -.6), (.5, .7, -.4), 3, 2.2), 2.2), (arc((9.8, 54, -31.6), (-.4, .7, .6), (.1, 1, .5), 3, 2), 2)): a.horn('head', pts, w, 1.2, 'bark', both=True, t=.4)
    a.box('head', [9.2, 57.6, -31.6], [2.6, .8, 2.6], 'ring', [10, 0, -14], both=True); a.leaves('head', [10, 51, -39], [5, 4, 5], 'leaf', t=.5); a.leaves('head', [-15.5, 53.4, -33], [6, 4.4, 6], 'gold', t=.3)
    a.body('jaw', [(0, 34, -29, 10.4, 5), (0, 33.6, -39, 7.6, 4)], 'bark', t=-.3)
    for i, (x, z, l) in enumerate(((0, -39.6, 13), (2.4, -38.6, 11), (4, -36, 9), (1.4, -36, 14), (3.4, -32.6, 7))): a.horn('jaw', arc((x, 32.4, z), (x * .06, -1, -.1), (x * -.03, -1, .35), 5, l / 5), 1.9, .6, 'pale', both=x > 0, t=-.4)
    a.lock('jaw', (0, 33, -40.6), 7, 9, 'moss', [-6, 0, 0], t=.2)
    for c, *_ in a.boxes[n0:]:                                   # the whole face reaches out past the forelegs
        c['origin'][2] -= 5
        if 'pivot' in c: c['pivot'][2] -= 5
    # Pillar legs: a core with roots wound down it, splaying into toes.
    for n, x0, z0, x1, z1, x2, z2, k in (('leg_f{s}', 11, -12, 13.5, -14, 14, -13, 1), ('leg_b{s}', 11, 13, 13, 12, 13.5, 14, .96)):
        a.leg(n, (x0, 35, z0), (x1, 17, z1), 11 * k, 12 * k, 'bark'); a.leg(n + '_low', (x1, 19, z1), (x2, 4, z2), 9 * k, 9.6 * k, 'bark', t=-.2)
        for i in range(4):
            g = i * 1.57 + .5; ring = lambda y, r, turn: (x1 + (x2 - x1) * (18 - y) / 14 + r * C(g + turn), y, z1 + (z2 - z1) * (18 - y) / 14 + r * S(g + turn))
            a.horn(n, [ring(33, 5, 0), ring(27, 5.8, .5), ring(20, 5.4, 1)], 3, 2.6, 'bark', t=.6); a.horn(n + '_low', [ring(20, 5, 1), ring(13, 4.6, 1.5), ring(6, 5.2, 2)], 2.6, 3, 'bark', t=.5)
        a.box(n + '_paw', [x2 - 7, 0, z2 - 7.4], [14, 5.6, 14.6], 'bark', t=-.4)
        for i in range(5): g = math.radians(-90 + (i - 2) * 38); a.horn(n + '_paw', arc((x2 + 5 * C(g), 4.8, z2 + 5 * S(g)), (C(g), .3, S(g)), (C(g), -.9, S(g)), 4, 2.4), 4, 1.8, 'bark', t=.7)
        a.box(n, [x1 + 2, 25, z1 - 6], [5.4, 9, 12], 'bark', [0, 0, -10], t=1); a.leaves(n, [x1 - 4, 32.5, z1 - 6], [11, 2.6, 12], 'moss', [0, 0, 14], .5)
    for i in range(3): a.horn('tail', arc((-3 + 3 * i, 34 + (i % 2) * 2, 19), (-.3 + .3 * i, -.2, 1), (.2 - .2 * i, -1, .3), 6, 3), 4 - abs(i - 1), 1, 'bark', t=.2 * i)
    u = math.tau / 5; w = math.tau / 1.8
    return a, beast_moves(stride=15, pace=1.8, lift=20, breath=5., tail=['tail'], sway=7, blow=.8, extra={
        'idle': {('canopy', R): lambda t: (.9 * S(u * t), 0, 1.3 * S(u * t + 1)), ('neck', R): lambda t: (2 * S(u * t), 4 * S(u * t + .5), 0)}, 'walk': {('canopy', R): lambda t: (1.2 * S(2 * w * t - 1), 0, 2.2 * S(w * t - .8)), ('neck', R): lambda t: (2 * S(2 * w * t), 0, 1.5 * S(w * t))},
        'attack': {('neck', R): lambda t: (-22 * hump(t, 0, .2, .36) + 20 * hump(t, .2, .38, .6), 0, 0), ('canopy', R): lambda t: (5 * hump(t, .1, .3, .44) - 6 * hump(t, .3, .44, .6), 0, 0), ('leg_f{s}', R): lambda t: (-16 * hump(t, 0, .2, .4), 0, 0)}})

# ---------------------------------------------------------------- Delta Maw: a river mouth with a double sail
def delta_maw():
    a = Sculpt({'skin': ('scale', ramp('0d1814 16291f 223d2d 32553c 486f4b 658b5d 8cab79')), 'belly': ('plate', ramp('5b5538 7a7350 9c946c bdb58b d9d2ac efeacd')), 'plate': ('plate', ramp('0f1c1c 1a302e 294944 3b665c 568677 7aa893 a9ccb4')),
                'fin': ('web', ramp('16302f 1f4c49 2b6e68 3f9488 67b9a3 a3dabd')), 'edge': ('horn', ramp('3a3a24 5e5d38 878450 b0ab6e d3cd93 efe9bd')), 'gum': ('plate', ramp('2c0d16 4c1824 742a36 9c444b bd6a69 d99a92')),
                'tooth': ('horn', IVORY), 'eye': ('eye', ramp('120f03 8a7410 e2c22c fbe66a fffbc4')), 'glow': ('glow', ramp('0c4a44 148074 2cbfa6 6ee8c8 b8ffe2')), 'claw': ('horn', CLAW), 'weed': ('leaf', MOSS)})
    zs = [-30, -18, -5, 8, 20, 32]; ys = [11, 11.5, 10.6, 9, 7.4, 6.6]; ws = [16, 21, 20, 15.5, 11, 7]; hs = [13, 16.5, 15, 12, 9, 6.6]
    a.bone('root'); a.bone('seg0', 'root', (0, 10, -30))
    for i in range(1, 5): a.bone(f'seg{i}', f'seg{i - 1}', (0, ys[i], zs[i]))
    a.bone('tail', 'seg4', (0, 6.6, 32)); a.bone('tail2', 'tail', (0, 6.6, 42)); a.bone('head', 'root', (0, 11, -29)); a.bone('jaw', 'head', (0, 8.4, -31))
    a.bone('leg_f{s}', 'seg1', (9, 8, -13)); a.bone('leg_f{s}_low', 'leg_f{s}', (14, 5, -14)); a.bone('leg_b{s}', 'seg3', (6, 6.6, 12)); a.bone('leg_b{s}_low', 'leg_b{s}', (10, 4, 13))
    for i in range(5):
        b = f'seg{i}'; p, q = (0, ys[i], zs[i]), (0, ys[i + 1], zs[i + 1]); a.body(b, [(*p, ws[i], hs[i]), (*q, ws[i + 1], hs[i + 1])], 'skin')
        w, h = (ws[i] + ws[i + 1]) / 2, (hs[i] + hs[i + 1]) / 2; y = (ys[i] + ys[i + 1]) / 2; l = (zs[i + 1] - zs[i])
        for k in range(3): z = zs[i] + l * k / 3; a.box(b, [-w * .36, y - h / 2 - .7, z], [w * .72, 2.2, l / 3 + 1], 'belly', [5, 0, 0], t=-.3)
        for k in range(2):                                         # shell shingles, lapping backwards
            z = zs[i] + l * k / 2; f = 1 - .1 * k
            a.box(b, [-w * .3 * f, y + h / 2 - 1.2, z], [w * .6 * f, 2, l / 2 + 2.4], 'plate', [7, 0, 0], t=.5)
            a.box(b, [w * .28 * f, y + h / 2 - 1.5, z], [w * .34, 2, l / 2 + 2], 'plate', [6, 0, 38], [w * .28 * f, y + h / 2 + .4, z], both=True, t=.2)
        for k in range(3): z = zs[i] + 1 + l * k / 3; g = 1.6 - .5 * (k % 2); a.box(b, [w / 2 - .6, y - g / 2 + .4 * (k % 2), z], [1, g, g], 'glow', both=True)
        # Twin sails: they rise from both shoulders and lean apart, tallest behind the head.
        top = (13, 15, 11.5, 8, 5)[i]; nxt = (15, 11.5, 8, 5, 3)[i]; x = w * .22
        for k in range(3):
            z = zs[i] + l * k / 3; th = top + (nxt - top) * k / 3; a.box(b, [x - .2, y + h / 2 - 1, z], [.4, th * .86, l / 3 + .4], 'fin', [0, 0, 20], [x, y + h / 2 - 1, z], both=True, rays=1)
            r0 = (x, y + h / 2 - 1, z); lean = S(math.radians(20)); a.horn(b, arc(r0, (lean, .95, -.05), (lean, .9, .35), 4, (th + 2) / 4), 1.1, .6, 'edge', both=True)
    # Paddling limbs, webbed between the toes.
    for n, x0, y0, z0, x1, y1, z1, k in (('leg_f{s}', 8.5, 9, -13, 15, 4.6, -13.6, 1), ('leg_b{s}', 5.4, 7.4, 12, 11, 3.8, 13, .8)):
        a.bar(n, (x0, y0, z0), (x1, y1, z1), 7 * k, 6 * k, 'skin', 1); a.bar(n, (x0, y0, z0), (x1, y1, z1), 5 * k, 7 * k, 'skin', .6); a.bar(n, (x0 + 1, y0 + 2.6 * k, z0), (x1 - .6, y1 + 3.2 * k, z1), 5 * k, 1.8, 'plate', .5, t=.4)
        a.box(n + '_low', [x1 - 3 * k, 0, z1 - 3.4 * k], [6.4 * k, 5 * k, 6.6 * k], 'skin', t=-.2)
        for i in range(4):
            g = math.radians(-112 + i * 36); d = (C(g), 0, S(g)); tip = (x1 + 10 * k * d[0], .9, z1 + 10 * k * d[2]); a.horn(n + '_low', [(x1 + 2 * d[0], 2.4 * k, z1 + 2 * d[2]), (x1 + 6 * k * d[0], 2, z1 + 6 * k * d[2]), tip], 2 * k, 1.4 * k, 'skin')
            a.horn(n + '_low', arc(tip, (d[0], .1, d[2]), (d[0], -.8, d[2]), 2, 1.2), 1.1, .5, 'claw')
        a.box(n + '_low', [x1 - 1, .9, z1 - 7.4 * k], [7 * k, .4, 7.6 * k], 'fin', [0, -24, 0], (x1, 1, z1), rays=2, t=-.4)
    # Head: flat, wider than the neck, a split crest and whiskers; the lower jaw hangs like a dredge.
    a.body('head', [(0, 12, -27, 15, 12.5), (0, 12.4, -34, 19, 11), (0, 11.8, -41, 18, 8)], 'skin'); a.body('head', [(0, 11.6, -40, 17, 7), (0, 10.6, -52, 13.6, 5.2)], 'skin')
    a.box('head', [-7, 7.8, -51.6], [14, 1.4, 21], 'gum')
    for i, (w, z, y, l) in enumerate(((13, -33, 17.4, 8), (11, -39, 16.2, 8), (9, -45, 14.6, 8), (7, -51, 13.2, 7.6))): a.box('head', [-w / 2, y, z - 1], [w, 1.8, l], 'plate', [9, 0, 0], t=.5)
    a.box('head', [5.4, 13.8, -41.4], [5.4, 4.4, 7], 'plate', [0, -8, -8], both=True, t=.2); a.box('head', [9.4, 14.3, -42], [2.1, 2.7, 3.9], 'eye', [0, -8, -8], both=True); a.box('head', [6.2, 17.6, -42], [5.6, 1.6, 8], 'plate', [8, -8, 8], both=True, t=1)
    a.box('head', [2.2, 13.2, -53.4], [2, 1.8, 2.4], 'plate', both=True, t=.4); a.box('head', [2.6, 13.6, -53.8], [1.1, .9, .6], 'gum', both=True, t=-2)
    a.horn('head', arc((5.8, 17.4, -34), (.6, .7, .7), (.3, .1, 1), 5, 2.6), 2.8, .8, 'edge', both=True); a.horn('head', arc((8.6, 14.8, -32), (.9, .4, .6), (.4, 0, 1), 4, 2.2), 2.2, .7, 'edge', both=True)
    for i in range(7):
        z = -51.4 + i * 3; x = 6.6 + i * .32; l = (3.6, 2.2, 3, 2, 2.8, 1.8, 2.2)[i]; a.horn('head', [(x, 8.6, z), (x + .3, 8.6 - l * .6, z), (x + .1, 8.6 - l, z + .3)], 1.4, .6, 'tooth', both=True, t=.8)
    for x in (1.6, 4.4): a.horn('head', [(x, 8.4, -52), (x, 6.6, -52.4), (x, 5.2, -52)], 1.3, .6, 'tooth', both=True, t=.8)
    a.horn('head', arc((6.4, 10.6, -51.6), (.8, .1, -.7), (.7, -.9, .4), 7, 2), 1.1, .5, 'skin', both=True, t=.8)
    a.body('jaw', [(0, 6.4, -30, 16, 6), (0, 5.4, -40, 18.4, 5.4), (0, 5, -52.6, 14.4, 4)], 'skin', t=-.2); a.box('jaw', [-6.8, 7, -52.6], [13.6, 1.9, 20], 'gum', t=-.4); a.bar('jaw', (0, 8.8, -32), (0, 8.6, -48), 6, 1.6, 'gum', t=1)
    a.body('jaw', [(0, 4, -30, 12, 5), (0, 3, -40, 13, 4), (0, 3.6, -49, 9, 3)], 'belly', t=-.3)
    for i in range(7):
        z = -51 + i * 2.9; x = 6.8 + i * .28; l = (2.4, 4, 2.2, 3, 2, 2.6, 1.8)[i]; a.horn('jaw', [(x, 7, z), (x + .4, 7 + l * .6, z), (x + .2, 7 + l, z + .3)], 1.4, .6, 'tooth', both=True, t=.8)
    for i, (x, z, l) in enumerate(((3, -50, 5), (6.4, -44, 6), (7.6, -37, 5))): a.lock('jaw', (x, 3.4, z), 3, l * .7, 'weed', [0, 30 * i, 0], both=True, t=.3)
    # Tail: two joints and a fan of rays, split down the middle like a delta.
    a.body('tail', [(0, 6.6, 31, 7, 6.6), (0, 6.6, 43, 4.6, 5)], 'skin'); a.body('tail2', [(0, 6.6, 42, 4.4, 4.8), (0, 7.4, 50, 2.6, 3)], 'skin'); a.box('tail', [-1.8, 9, 32], [3.6, 1.6, 9], 'plate', [4, 0, 0], t=.5)
    for i in range(6):
        g = math.radians((-62, -38, -14, 14, 38, 62)[i]); l = (13, 17, 14, 14, 17, 13)[i]; d = (0, S(g), C(g)); p = (0, 7, 45); a.horn('tail2', arc(p, d, (0, S(g * 1.12), C(g * 1.12)), 4, l / 4 + .4), 1.6, .6, 'edge')
        if i != 2: g2 = math.radians((-50, -26, 0, 26, 50)[i if i < 2 else i - 1]); a.box('tail2', [-.2, 4.2, 47], [.4, 5.6, l * .8 - 2], 'fin', [-math.degrees(g2), 0, 0], p, rays=1)
    pace, breath = 1.4, 3.4; w, u = math.tau / pace, math.tau / breath; walk, idle = {}, {}
    chain = ['seg1', 'seg2', 'seg3', 'seg4', 'tail', 'tail2']
    for i, b in enumerate(chain): walk[b, R] = lambda t, i=i: (0, (6 + 2.2 * i) * S(w * t - i * .85), 0); idle[b, R] = lambda t, i=i: (.6 * S(u * t - i), (1.6 + 1.3 * i) * S(u * t - i * .7), 0)
    walk['seg0', R] = lambda t: (0, -5 * S(w * t + .6), 0); walk['head', R] = lambda t: (2 * S(2 * w * t), 4 * S(w * t + .9), 0); idle['head', R] = lambda t: (-1.5 + 1.8 * S(u * t), 3 * S(u * t + 1), 0); idle['jaw', R] = lambda t: (5 + 3 * S(u * t), 0, 0); walk['jaw', R] = lambda t: (4 + 2 * S(w * t), 0, 0)
    for n, ph in (('leg_fl', 0), ('leg_br', .4), ('leg_fr', math.pi), ('leg_bl', math.pi + .4)):
        m = 1 if n.endswith('l') else -1; walk[n, R] = lambda t, ph=ph, m=m: (0, 26 * S(w * t + ph), m * 14 * max(0, -C(w * t + ph)))
    strike = {('head', R): lambda t: (-16 * hump(t, 0, .22, .4) + 9 * hump(t, .26, .42, .7), 0, 0), ('jaw', R): lambda t: (38 * hump(t, .02, .26, .42), 0, 0), ('head', P): lambda t: (0, 1.5 * hump(t, .05, .25, .5), -5 * hump(t, .16, .38, .7)),
              ('tail', R): lambda t: (0, 24 * hump(t, 0, .2, .4) - 24 * hump(t, .3, .48, .7), 0), ('seg1', R): lambda t: (-3 * hump(t, .1, .3, .6), 0, 0)}
    return a, {'idle': clip(breath, True, idle, .17), 'walk': clip(pace, True, walk, .14), 'attack': clip(.7, False, strike, .05)}

SCULPTED = {f.__name__: f for f in (barkmaul, rakefox, canopy_titan, delta_maw)}

def write(path, obj): path.parent.mkdir(parents=True, exist_ok=True); path.write_text(json.dumps(obj, separators=(',', ':')) + '\n')
def draw(cid):
    """Model, texture, what shines in the dark, and moves of one sculpted creature."""
    a, moves = SCULPTED[cid](); tex, shine = a.sheet(); names = set(a.by)
    for k, m in moves.items():                                   # moves are shared: drop the joints this body lacks
        m['bones'] = {b: v for b, v in m['bones'].items() if b in names}
    tex.save(ASSETS / f'textures/entity/creature/{cid}.png', optimize=True); glow = ASSETS / f'textures/entity/creature/{cid}_glow.png'
    if shine: shine.save(glow, optimize=True)
    else: glow.unlink(missing_ok=True)
    write(ASSETS / f'geo/{cid}.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': f'geometry.eternia.{cid}', 'texture_width': tex.width, 'texture_height': tex.height}, 'bones': a.bones}]})
    write(ASSETS / f'animations/{cid}.animation.json', {'format_version': '1.8.0', 'animations': moves})
    return len(a.boxes), tex.size

if __name__ == '__main__':
    for cid in sys.argv[1:] or SCULPTED: print(cid, *draw(cid))
