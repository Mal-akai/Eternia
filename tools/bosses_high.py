#!/usr/bin/env python3
"""Bosses of crypts, labyrinths, vaults, cities and storms: everything but their Java. Models are in bosses_high_models.py.

Run: python3 tools/bosses_high.py [id ...]   (needs Pillow). How to: docs/BOSSES.md.
"""
import math
from boss_kit import Group, Icon, blade, shaped, shapeless
from sculpt import ramp
import bosses_high_models as M
S, C, TAU = math.sin, math.cos, math.tau
G = Group('high')

GOLD = ramp('3e2408 6e4410 a46c1c d29a34 f0c860 fdeaa4'); IRON = ramp('16181d 2c3037 484e58 6d757f 98a1a9 c8d0d4'); WOOD = ramp('23150c 3e2716 5d3d23 7e5733 a07748 c29b68')
CHITIN = ramp('0d0b12 1b1722 2e2838 463e52 655b72 8d839a'); ORANGE = ramp('5a2208 8e3c0c c45f14 e98a2c fbb85a ffe09a'); SOUL = ramp('0f4a54 1c7c88 36b4bc 74e0de b8f8ee f2fffc'); WAX = ramp('6a6250 92886e b8ae90 d6ceb0 ece6cc fbf8e6')
SAND = ramp('5c4424 84663a ab8a54 cbab72 e2c894 f4e4bc'); LAPIS = ramp('0e1a4a 182c74 2746a4 4068cc 6c94e8 a8c6fa'); GLASS = ramp('3c5a68 5c8494 86b0bc b0d4da d6f0f0 fbffff'); SMOKE = ramp('3a3844 54525f 726f7d 92909b b4b2ba d8d7db')
BRASS = ramp('3a2a0c 64490f 92701c be9834 e0c05c f8e69a'); RED = ramp('44080c 74121a a8202a d43c40 ee6c66 fbaaa0'); PLUM = ramp('2c3040 444a60 626a84 858fa8 aab4c8 d4dce8'); TEAL = ramp('123c38 1c5c52 2c8270 48aa90 7cceb2 b8ead2')
PAPER = ramp('6e5c40 94805a b8a47a d8c89c ecdfbc faf4e0'); BREAD = ramp('4e2a0c 7c4816 aa6c26 ce9440 e8bc6c f8dfa2'); HIDE = ramp('0e1632 18244c 26386e 385496 5478bc 84a6de'); VOLT = ramp('1c6a9c 2c9cd0 58ccf0 9ceaff d4faff ffffff')
LEATHER = ramp('28160e 442718 653c24 885638 ac7650 cd9c74'); STORM = ramp('2c3240 454d5e 646e80 8a94a4 b0b8c4 dce2e8')

def spark(a, x, y, t=5, tones=VOLT): return a.dots([(x, y)], tones, t).dots([(x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)], tones, t - 2)
def bolt(a, pts, w=2.2, tones=VOLT): a.limb(pts, w + 1.6, tones, t=-2, edge=0); return a.limb(pts, [w, w * .6], tones, t=1.5, edge=0)

# ---------------------------------------------------------------- the Pallbearer
def grave_concern():
    a = Icon(); a.ball(16, 27, 12, 3.6, WOOD, grain=1.6); a.poly([(7, 27), (7, 11), (10, 6), (16, 4), (22, 6), (25, 11), (25, 27)], IRON, bulge=4, grain=1.1)
    a.poly([(10, 23), (10, 12), (12, 9), (16, 7.6), (20, 9), (22, 12), (22, 23)], IRON, bulge=1.5, t=-1.2, edge=0)
    a.limb([(16, 11), (16, 21)], 2.4, SOUL, t=1, edge=0); a.limb([(12.5, 14), (19.5, 14)], 2.4, SOUL, t=1, edge=0); a.limb([(8, 28), (4, 24), (5, 19)], [2.4, 1], TEAL); a.limb([(24, 28), (28, 25), (27, 21)], [2.4, 1], TEAL)
    return a.dots([(5, 18), (27, 20)], ORANGE, 4).dots([(20, 5), (9, 9)], IRON, 5)
def spade():
    a = Icon(); a.limb([(3, 29), (18, 14)], 3, WOOD, grain=lambda i, j: -1 if (i - j) % 7 == 0 else .3); a.limb([(1.6, 25.6), (6.4, 30.4)], 3, CHITIN)
    a.poly([(14, 13), (19, 18), (26, 15), (30.5, 2), (17, 6)], CHITIN, bulge=4, t=.3, contrast=4); a.poly([(26, 15), (30.5, 2), (17, 6), (19, 7), (28, 4.6), (24.6, 14)], ORANGE, bulge=1.4, t=1); a.limb([(17, 15), (25, 7)], 1.6, CHITIN, t=1.4, edge=0)
    a.limb([(13, 15), (17, 19)], 3.4, GOLD); return a.dots([(15, 17)], SOUL, 4)
def candle():
    a = Icon(); a.ball(16, 27, 10, 3.4, IRON); a.limb([(24, 26), (28.5, 24), (27, 20.5), (24, 22)], 1.8, IRON); a.poly([(11.5, 27), (11.5, 14), (20.5, 14), (20.5, 27)], WAX, bulge=4); a.limb([(13, 15), (12.6, 21)], 2.4, WAX, t=.8); a.limb([(19.6, 15), (20, 19)], 2, WAX, t=.3)
    a.ball(16, 14, 4.5, 1.8, WAX, t=.8); a.limb([(16, 14), (16, 11)], 1, CHITIN); a.poly([(16, 1), (20, 7), (19.4, 11), (16, 13), (12.6, 11), (12.4, 7)], SOUL, bulge=3, t=-.4, edge=0); a.ball(16, 9, 2, 3, SOUL, t=2, edge=0); return a
def chitin():
    a = Icon(); a.poly([(6, 22), (4, 12), (10, 4), (20, 3), (27, 9), (28, 20), (20, 28), (11, 28)], CHITIN, bulge=7, contrast=4.4); a.poly([(5, 15), (12, 12), (20, 13), (28, 10), (28, 15), (20, 18), (12, 17), (5.6, 20)], ORANGE, bulge=3, t=.3); a.limb([(16, 4), (17, 27)], 1.2, CHITIN, t=-1, edge=0)
    return a.dots([(10, 7), (11, 6), (12, 6), (9, 8)], CHITIN, 5)
def wick():
    a = Icon(); a.limb([(9, 29), (13, 25), (9, 21), (14, 17), (11, 13), (16, 10)], [3.4, 2.6], WAX, grain=lambda i, j: -1.4 if (i + j) % 4 == 0 else .2); a.poly([(17, 1), (23, 8), (21.6, 13), (17, 15.4), (12.6, 13), (12, 8)], SOUL, bulge=3.4, t=-.4, edge=0); a.ball(17, 10, 2.2, 3.2, SOUL, t=2, edge=0)
    return spark(a, 24, 4, 4, SOUL)
def nail():
    a = Icon()
    for x, y, d in ((10, 6, 4), (17, 4, 8)): a.limb([(x, y), (x + d, 28)], [3, 1], IRON, t=.3); a.ball(x, y, 4, 2.2, IRON, turn=-12, t=.8); a.dots([(x + 1, y + 10), (x + 2, y + 15)], ORANGE, 1)
    return a

G.boss('pallbearer', 'The Pallbearer', M.pallbearer, {
    'grave_concern': ('Grave Concern', grave_concern(), ''), 'undertakers_spade': ("Undertaker's Spade", spade(), 'swords'), 'wake_candle': ('Wake Candle', candle(), ''),
    'grave_chitin': ('Grave Chitin', chitin(), ''), 'soul_wick': ('Soul Wick', wick(), 'trophy'), 'coffin_nail': ('Coffin Nail', nail(), '')},
    [('grave_concern', 1, 1), ('undertakers_spade', 1, 1, .15), ('grave_chitin', 5, 8), ('soul_wick', 1, 2), ('coffin_nail', 8, 14), ('minecraft:bone', 6, 12), ('minecraft:gold_ingot', 5, 9), ('minecraft:diamond', 1, 3), ('minecraft:soul_lantern', 1, 3, .6)],
    [shaped('undertakers_spade', ['CCN', ' WN', 'S  '], C='grave_chitin', N='coffin_nail', W='soul_wick', S='minecraft:stick'),
     shapeless('wake_candle', 'soul_wick', 'minecraft:honeycomb', 'minecraft:string', count=4),
     shaped('minecraft:soul_lantern', ['NNN', 'NWN', 'NNN'], 8, N='coffin_nail', W='soul_wick')],
    {'pallbearer_grave': ('Fresh Grave', M.grave)}, {'grave_chitin': ['grave_chitin']})

# ---------------------------------------------------------------- Copycat
def hindsight():
    a = Icon(); a.limb([(12, 21), (5, 29)], 3.6, SAND, grain=lambda i, j: -1.2 if (i - j) % 4 == 0 else .2); a.ball(4.4, 29.4, 2.4, 2.4, LAPIS); a.ball(19, 13, 11, 11, GOLD, contrast=4); a.ball(19, 13, 8, 8, GLASS, bulge=3, t=-.6)
    a.limb([(14, 15), (21, 7)], 1.6, GLASS, t=1.6, edge=0); a.limb([(18, 18), (24, 11)], 1, GLASS, t=1.4, edge=0); a.poly([(9.4, 8), (8, 1), (14, 4)], GOLD, bulge=2); a.poly([(24, 4), (30, 1), (28.6, 8)], GOLD, bulge=2)
    return a.dots([(16, 12), (22, 12)], LAPIS, 1)
def entendre():
    a = blade(SAND, GOLD, LAPIS, LEATHER, 5, [(.3, 4), (.42, 2.4), (.62, 3.6), (.74, 2.2)]); a.limb([(13, 14), (24, 3)], 1.6, GLASS, t=1, edge=0); return a.dots([(9, 20), (10, 21)], GOLD, 5)
def smoke():
    a = Icon()
    for x, y, r in ((8, 20, 6), (24, 21, 6), (16, 24, 7), (11, 12, 5), (22, 11, 6)): a.ball(x, y, r, r * .9, SMOKE, t=.4)
    a.poly([(16, 5), (21, 12), (19, 22), (13, 23), (11, 13)], GLASS, bulge=2, t=.3); a.poly([(24, 13), (27, 17), (24, 22), (21, 18)], GLASS, bulge=1.6); a.limb([(14, 18), (18, 9)], 1.2, GLASS, t=1.8, edge=0); return spark(a, 8, 7, 5, GLASS)
def riddle():
    a = Icon(); a.poly([(5, 25), (3, 12), (11, 5), (24, 4), (29, 13), (27, 26), (15, 29)], SAND, bulge=5, grain=1.2, contrast=3.8); eye = lambda s, **k: a.limb([(9, 17), (13, 13), (19, 13), (23, 17), (19, 20), (13, 20), (9, 17)], s, LAPIS, **k)
    eye(2, edge=0); a.ball(16, 16.6, 2.6, 2.6, GOLD); a.limb([(13, 20), (11, 25)], 1.6, LAPIS, edge=0); return a.dots([(8, 8), (9, 8), (21, 6)], SAND, 5)
def shard():
    a = Icon(); a.poly([(13, 2), (22, 7), (27, 19), (17, 30), (8, 24), (6, 11)], GOLD, bulge=2); a.poly([(13.6, 5), (20, 8.6), (24, 18.6), (16.6, 26.6), (10.6, 22), (8.6, 12)], GLASS, bulge=2, t=-.3); a.limb([(12, 18), (18, 9)], 2, GLASS, t=1.6, edge=0); a.limb([(16, 22), (21, 15)], 1.2, GLASS, t=1.4, edge=0); return spark(a, 25, 6, 5, GLASS)
def whisker():
    a = Icon()
    for p in ([(6, 28), (10, 17), (20, 8), (29, 5)], [(8, 29), (15, 20), (24, 14), (30, 14)], [(5, 26), (6, 14), (12, 5), (19, 2)]): a.limb(p, [3, .9], SAND, t=.3)
    a.ball(7.4, 27, 4, 3.4, LAPIS, turn=-30); a.limb([(4, 24.6), (10, 29)], 1.4, GOLD); return a

G.boss('copycat', 'Copycat', M.copycat, {
    'hindsight': ('Hindsight', hindsight(), ''), 'double_entendre': ('Double Entendre', entendre(), 'swords'), 'smoke_and_mirrors': ('Smoke and Mirrors', smoke(), ''),
    'riddle_stone': ('Riddle Stone', riddle(), ''), 'mirror_shard': ('Late Mirror Shard', shard(), 'trophy'), 'stone_whisker': ('Stone Whisker', whisker(), '')},
    [('hindsight', 1, 1), ('double_entendre', 1, 1, .15), ('riddle_stone', 5, 8), ('mirror_shard', 1, 2), ('stone_whisker', 6, 10), ('minecraft:lapis_lazuli', 8, 16), ('minecraft:gold_ingot', 5, 9), ('minecraft:diamond', 1, 3), ('minecraft:name_tag', 1, 1, .4)],
    [shaped('double_entendre', [' RW', 'RMR', 'SR '], R='riddle_stone', W='stone_whisker', M='mirror_shard', S='minecraft:stick'),
     shapeless('smoke_and_mirrors', 'mirror_shard', 'minecraft:gunpowder', 'minecraft:gunpowder', 'stone_whisker', count=4),
     shaped('minecraft:spyglass', ['G', 'C', 'C'], G='mirror_shard', C='minecraft:copper_ingot')],
    repairs={'riddle_stone': ['riddle_stone']})

# ---------------------------------------------------------------- Deadbolt
def links(a, pts, tones, r=3):
    for i, (x, y, turn) in enumerate(pts):
        if i % 2: a.ball(x, y, r * 1.25, r * .5, tones, turn=turn, t=.6)
        else: a.ball(x, y, r * 1.35, r * .9, tones, turn=turn); a.ball(x, y, r * .7, r * .35, tones, turn=turn, t=-2.4, edge=0)
    return a
def lockdown():
    a = Icon(); a.limb([(10, 15), (10, 8), (13, 4), (19, 4), (22, 8), (22, 15)], 3.6, IRON, contrast=4); a.poly([(5, 14), (27, 14), (28, 26), (24, 30), (8, 30), (4, 26)], GOLD, bulge=5, contrast=4); a.ball(16, 20.4, 3, 3, BRASS, t=-1.6, edge=0); a.poly([(14.6, 21), (17.4, 21), (18.4, 27), (13.6, 27)], BRASS, bulge=1, t=-2, edge=0)
    links(a, [(3, 11, 50), (6, 15, 50), (29, 22, 60), (27, 26, 60)], IRON, 2.6); return a.dots([(8, 16), (24, 16), (8, 27), (24, 27)], GOLD, 5)
def cutter():
    a = Icon(); a.limb([(4, 30), (9, 20), (17, 15)], [3.6, 2.6], RED, t=.2); a.limb([(2, 28), (12, 23), (17, 15)], [3.6, 2.6], RED, t=-.3); a.limb([(4, 30), (6.6, 25)], 4, CHITIN); a.limb([(2, 28), (7, 25.6)], 4, CHITIN)
    a.poly([(14, 16), (15, 6), (22, 1), (24, 4), (20, 9), (20, 15)], IRON, bulge=2.6, contrast=4.4); a.poly([(16, 18), (26, 17), (31, 10), (28, 8), (23, 12), (17, 12)], IRON, bulge=2.6, contrast=4.4, t=-.3); a.ball(17.4, 14.8, 2.8, 2.8, BRASS, t=.6); return a.dots([(17, 14)], BRASS, 1)
def coil(a, x0, y0, x1, y1, n, w, tones, r):
    d = math.hypot(x1 - x0, y1 - y0); ux, uy = (x1 - x0) / d, (y1 - y0) / d
    for i in range(n): u = i / (n - 1); x, y = x0 + (x1 - x0) * u, y0 + (y1 - y0) * u; a.limb([(x + uy * r - ux * 1.2, y - ux * r - uy * 1.2), (x - uy * r + ux * 1.2, y + ux * r + uy * 1.2)], w, tones, t=.2)
    return a
def pocket():
    a = Icon(); a.poly([(6, 29), (5, 21), (27, 21), (26, 29)], BRASS, bulge=3); coil(a, 16, 20, 16, 9, 5, 2.4, IRON, 6); a.ball(16, 6.4, 8, 3, RED, t=.5); a.limb([(5, 21), (27, 21)], 2, BRASS, t=.8); return a.dots([(11, 25), (16, 26), (21, 25)], BRASS, 0)
def plate():
    a = Icon(); a.poly([(16, 2), (26, 7), (29, 17), (24, 27), (16, 30), (8, 27), (3, 17), (6, 7)], IRON, bulge=6, contrast=4); a.poly([(16, 6), (23, 10), (25, 17), (21, 24.6), (16, 26.4), (11, 24.6), (7, 17), (9, 10)], GOLD, bulge=3, t=-.2, contrast=3); a.limb([(16, 7), (16, 26)], 1.2, GOLD, t=-1.4, edge=0); return a.dots([(8, 9), (24, 9), (6, 18), (26, 18), (10, 26), (22, 26)], IRON, 5)
def tumbler():
    a = Icon()
    for k in range(8): g = k * TAU / 8 + .2; a.ball(16 + 11 * S(g), 16 + 11 * C(g), 3.2, 3.2, BRASS, t=-.2)
    a.ball(16, 16, 11, 11, BRASS, contrast=4, bulge=4); a.ball(16, 16, 6.6, 6.6, CHITIN, bulge=2, t=-.2); a.ball(16, 16, 3.4, 3.4, BRASS, t=.6); a.limb([(16, 16), (21, 9)], 1.8, RED, t=.8, edge=0); return a.dots([(16, 7), (25, 16), (16, 25), (7, 16)], BRASS, 5)
def vspring(): a = Icon(); coil(a, 7, 26, 25, 6, 8, 2.6, IRON, 6); a.ball(6.4, 27, 2.4, 2.4, BRASS); a.ball(25.6, 5, 2.4, 2.4, BRASS); return a

G.boss('deadbolt', 'Deadbolt', M.deadbolt, {
    'lockdown': ('Lockdown', lockdown(), ''), 'bolt_cutter': ('Bolt Cutter', cutter(), 'axes'), 'pocket_spring': ('Pocket Spring', pocket(), ''),
    'vault_plate': ('Vault Plate', plate(), ''), 'brass_tumbler': ('Brass Tumbler', tumbler(), 'trophy'), 'vault_spring': ('Vault Spring', vspring(), '')},
    [('lockdown', 1, 1), ('bolt_cutter', 1, 1, .15), ('vault_plate', 5, 8), ('brass_tumbler', 1, 2), ('vault_spring', 6, 10), ('minecraft:iron_ingot', 8, 14), ('minecraft:gold_ingot', 8, 14), ('minecraft:diamond', 2, 4), ('minecraft:emerald', 4, 8)],
    [shaped('bolt_cutter', ['P P', ' T ', 'V V'], P='vault_plate', T='brass_tumbler', V='vault_spring'),
     shaped('pocket_spring', ['I', 'V', 'B'], 4, I='minecraft:iron_ingot', V='vault_spring', B='minecraft:leather'),
     shaped('minecraft:piston', ['WWW', 'CVC', 'CRC'], 4, W='#minecraft:planks', C='minecraft:cobblestone', V='vault_spring', R='minecraft:redstone')],
    repairs={'vault_plate': ['vault_plate']})

# ---------------------------------------------------------------- Coo d'Etat
def feather(a, x0, y0, x1, y1, w, tones, t=0.):
    d = math.hypot(x1 - x0, y1 - y0); ux, uy = (x1 - x0) / d, (y1 - y0) / d; p = lambda u, s: (x0 + (x1 - x0) * u - uy * s, y0 + (y1 - y0) * u + ux * s)
    a.poly([p(.22, 0), p(.34, w * .7), p(.6, w), p(.86, w * .7), p(1, 0), p(.88, -w * .6), p(.6, -w * .85), p(.36, -w * .6)], tones, bulge=w * .8, t=t, grain=lambda i, j: -1 if (i * 2 + j * 3) % 7 == 0 else .2); a.limb([(x0, y0), p(.94, 0)], [1.6, .9], PAPER, t=.4, edge=0); return a
def pigeon(a, x, y, s, tones=PLUM):
    a.ball(x, y, 5 * s, 3.6 * s, tones, turn=-14); a.ball(x + 4.4 * s, y - 3.6 * s, 2.3 * s, 2.3 * s, TEAL, t=.2); a.limb([(x + 6.4 * s, y - 3.4 * s), (x + 8.6 * s, y - 2.8 * s)], [1.8 * s, .8], ORANGE, t=.6); a.poly([(x - 2 * s, y - 1 * s), (x + 1 * s, y - 2 * s), (x - 3 * s, y - 9 * s), (x - 7 * s, y - 7 * s)], tones, bulge=2 * s, t=.9)
    a.poly([(x - 4 * s, y - 1 * s), (x - 4 * s, y + 2 * s), (x - 9 * s, y + 3 * s), (x - 8.6 * s, y)], tones, bulge=1.5, t=-.4); return a.dots([(round(x + 4.6 * s), round(y - 4.4 * s))], ORANGE, 5)
def court():
    a = Icon(); a.poly([(4, 30), (3, 17), (8, 21), (12, 14), (16, 20), (20, 14), (24, 21), (29, 17), (28, 30)], GOLD, bulge=4, contrast=4); a.limb([(4.6, 28), (27.4, 28)], 3, GOLD, t=.8); a.ball(16, 25, 2, 2, RED, t=.5); a.ball(9.6, 25, 1.4, 1.4, LAPIS, t=.6); a.ball(22.4, 25, 1.4, 1.4, LAPIS, t=.6)
    pigeon(a, 15, 11, 1.1); return a
def coup():
    a = blade(PLUM, GLASS, GOLD, RED, 4, [(.2, 2.4), (.5, 3), (.8, 2.4)]); feather(a, 8, 22, 1, 11, 2.6, PLUM, .4); feather(a, 10, 24, 21, 30, 2.6, PLUM, .2); a.ball(8, 24, 2.4, 2.4, RED, t=.6); return a
def crumbs():
    a = Icon(); a.poly([(3, 22), (5, 13), (14, 9), (26, 12), (29, 21), (24, 27), (9, 28)], BREAD, bulge=6, grain=.8, contrast=3.8); [a.limb([(x, 13), (x - 2.4, 19)], 1.8, BREAD, t=1.6, edge=0) for x in (11, 17, 23)]
    a.poly([(20, 8), (31, 15), (30, 29), (19, 27), (22, 20), (17, 16)], PAPER, bulge=2, t=-.1); a.dots([(4, 29), (7, 30), (2, 26), (12, 30), (16, 29), (9, 6), (13, 5)], BREAD, 4); return a
def rfeather(): a = Icon(); feather(a, 4, 29, 27, 3, 6, PLUM); a.limb([(11, 19), (17, 23)], 2, CHITIN, t=-.4, edge=0); a.limb([(15, 13), (22, 18)], 2, CHITIN, t=-.4, edge=0); a.limb([(4, 29), (9, 23)], 2.6, GOLD); return a
def gilt():
    a = Icon(); a.poly([(3, 24), (6, 9), (11, 16), (15, 5), (19, 14), (27, 8), (24, 20), (29, 25), (17, 28), (14, 24), (8, 28)], GOLD, bulge=4, contrast=4.4); a.ball(15, 20, 2.6, 2.6, RED, t=.7); return spark(a, 26, 4, 5, GOLD)
def post():
    a = Icon(); a.poly([(3, 9), (27, 6), (29, 23), (5, 26)], PAPER, bulge=2, t=.2); a.limb([(3.6, 10), (16.6, 18), (26.8, 7)], 1.4, PAPER, t=-1.6, edge=0); a.limb([(5.6, 25), (13, 16)], 1, PAPER, t=-1, edge=0); a.limb([(28, 22), (20, 15)], 1, PAPER, t=-1, edge=0); a.ball(16.6, 18, 4, 4, RED, t=.3); a.dots([(16, 17), (17, 18), (15, 18), (16, 19)], RED, 5); feather(a, 30, 31, 22, 21, 2, PLUM, .6); return a

G.boss('coo_detat', "Coo d'État", M.coo_detat, {
    'court_of_coos': ('Court of Coos', court(), ''), 'coup_de_grace': ('Coup de Grâce', coup(), 'swords'), 'breadcrumbs': ('Breadcrumbs', crumbs(), ''),
    'royal_feather': ('Royal Feather', rfeather(), ''), 'crown_gilt': ('Crown Gilt', gilt(), 'trophy'), 'pigeon_post': ('Pigeon Post', post(), '')},
    [('court_of_coos', 1, 1), ('coup_de_grace', 1, 1, .15), ('royal_feather', 6, 10), ('crown_gilt', 1, 2), ('pigeon_post', 3, 6), ('minecraft:feather', 8, 16), ('minecraft:gold_ingot', 8, 14), ('minecraft:diamond', 1, 3), ('minecraft:emerald', 3, 6)],
    [shaped('coup_de_grace', [' FI', 'FG ', 'SF '], F='royal_feather', I='minecraft:iron_ingot', G='crown_gilt', S='minecraft:stick'),
     shapeless('breadcrumbs', 'minecraft:bread', 'pigeon_post', count=4),
     shaped('minecraft:arrow', ['K', 'S', 'F'], 12, K='minecraft:flint', S='minecraft:stick', F='royal_feather'),
     shapeless('minecraft:paper', 'pigeon_post', count=3)],
    repairs={'crown_gilt': ['royal_feather', 'crown_gilt']})

# ---------------------------------------------------------------- Kettledrum
def metronome():
    a = Icon(); a.poly([(5, 30), (10, 5), (22, 5), (27, 30)], HIDE, bulge=5, contrast=4); a.poly([(9, 26), (12.4, 8), (19.6, 8), (23, 26)], BRASS, bulge=2, t=-.4); a.limb([(16, 25), (23, 4)], 1.8, IRON, t=1, edge=0); a.ball(21, 10.4, 2.8, 2.8, BRASS, t=.8)
    a.poly([(16, 25.6), (11, 20.6), (11.6, 17.6), (14, 17), (16, 19), (18, 17), (20.4, 17.6), (21, 20.6)], RED, bulge=3, t=.6); bolt(a, [(4, 11), (7, 14), (4, 17)], 1); bolt(a, [(28, 13), (25.6, 16), (28.6, 19)], 1); a.limb([(5, 29), (27, 29)], 2.4, BRASS); return a
def stick():
    a = Icon(); a.limb([(3, 29), (21, 11)], [2.8, 3.6], WOOD, grain=lambda i, j: -.8 if (i - j) % 6 == 0 else .2); a.limb([(3, 29), (9, 23)], 4, HIDE, grain=lambda i, j: -1.4 if (i + j) % 3 == 0 else .5); a.ball(23.6, 8.4, 6.8, 6.8, STORM, t=.2, contrast=4); a.limb([(17, 11), (21, 15)], 2.6, BRASS)
    return bolt(a, [(19, 6), (23, 9), (22, 11), (28, 13)], 1.6)
def bottled():
    a = Icon(); a.ball(16, 20, 10.4, 10, GLASS, t=-.8, contrast=3); a.poly([(12.6, 12), (12.6, 5), (19.4, 5), (19.4, 12)], GLASS, bulge=3, t=-.2); a.poly([(12, 6), (12, 1.6), (20, 1.6), (20, 6)], WOOD, bulge=2); a.ball(12, 18, 4.4, 3.4, STORM); a.ball(19, 17, 5, 3.8, STORM, t=.4); a.ball(15, 16, 4, 3.4, STORM, t=.8)
    bolt(a, [(15, 19), (18, 22), (14.6, 23), (17, 28)], 1.6); return a.dots([(8, 17), (8, 18), (9, 15)], GLASS, 5)
def hide():
    a = Icon(); a.poly([(4, 8), (9, 9), (11, 3), (16, 7), (22, 3), (23, 9), (29, 9), (26, 17), (29, 26), (22, 25), (17, 30), (11, 25), (4, 27), (7, 17)], HIDE, bulge=4, grain=1.4, contrast=3.6); a.poly([(11, 11), (21, 11), (20, 21), (16, 24), (12, 21)], STORM, bulge=3, grain=1); a.dots([(7, 12), (25, 13), (9, 22), (23, 22)], VOLT, 3); return a
def core():
    a = Icon(); a.ball(16, 16, 9, 9, VOLT, t=-.6, contrast=4, edge=0)
    for x, y, rx, ry in ((9, 20, 7, 4), (23, 12, 6.4, 3.8), (17, 25, 7, 3.6), (14, 7, 6, 3)): a.ball(x, y, rx, ry, STORM)
    bolt(a, [(16, 10), (13, 15), (18, 16), (15, 22)], 2); spark(a, 27, 22); return spark(a, 5, 9)
def cord():
    a = Icon()
    for k in range(4): a.ball(16, 9 + k * 4.6, 11 - abs(k - 1.5), 4, BRASS if k % 2 else LEATHER, grain=lambda i, j: -1.2 if (i + j) % 4 == 0 else .3); a.ball(16, 8 + k * 4.6, 7 - abs(k - 1.5), 1.6, LEATHER, t=-2, edge=0)
    a.limb([(24, 23), (29, 27), (26, 31)], 2.6, LEATHER, grain=lambda i, j: -1.2 if (i + j) % 4 == 0 else .3); return a.dots([(8, 11), (22, 16), (11, 24)], VOLT, 4)

G.boss('kettledrum', 'Kettledrum', M.kettledrum, {
    'heart_metronome': ('Heart Metronome', metronome(), ''), 'thunderstick': ('Thunderstick', stick(), 'swords'), 'bottled_thunder': ('Bottled Thunder', bottled(), ''),
    'storm_hide': ('Storm Hide', hide(), ''), 'thunder_core': ('Thunder Core', core(), 'trophy'), 'drum_cord': ('Drum Cord', cord(), '')},
    [('heart_metronome', 1, 1), ('thunderstick', 1, 1, .15), ('storm_hide', 5, 8), ('thunder_core', 1, 2), ('drum_cord', 5, 9), ('minecraft:copper_ingot', 12, 20), ('minecraft:gold_ingot', 5, 9), ('minecraft:diamond', 1, 3), ('minecraft:lightning_rod', 1, 2)],
    [shaped('thunderstick', [' HT', ' BH', 'B  '], H='storm_hide', T='thunder_core', B='minecraft:stick'),
     shapeless('bottled_thunder', 'thunder_core', *['minecraft:glass_bottle'] * 4, 'minecraft:gunpowder', count=4),
     shapeless('minecraft:lead', 'drum_cord', 'drum_cord', 'minecraft:slime_ball', count=2)],
    repairs={'storm_hide': ['storm_hide']})

# ---------------------------------------------------------------- Weathercock
COPPER = ramp('3a160c 66280f 964118 c2622c e08a50 f9c89c'); PATINA = ramp('0c2e2c 18504a 2a7a6c 48a08a 78c4a8 c0ecd6'); WOOL = ramp('545c70 7a8498 a2abbc c6cdd8 e6eaf0 ffffff'); DUSK = ramp('100c20 1e1838 322a58 4a407a 6a5f9c a49cc8'); RUST = ramp('34100c 5c2010 8c3a18 bc6024 e08c40 f8c07c'); LAMP = ramp('8c440a c87414 f0a428 fcd060 ffeca4 fffce4')
def change():
    a = Icon(); a.limb([(16, 31), (16, 9)], 2, IRON); a.limb([(3, 19), (29, 19)], 1.8, IRON); a.poly([(1, 12), (9, 7), (9, 10.6), (23, 10.6), (27, 7), (31, 8), (28, 12), (31, 16), (27, 17), (23, 13.6), (9, 13.6), (9, 17)], GOLD, bulge=2, contrast=4); a.ball(16, 12, 4, 4, COPPER, t=.4); a.ball(16, 4.4, 2.6, 3, GOLD)
    a.ball(3, 19, 2, 2, PATINA); a.ball(29, 19, 2, 2, PATINA); a.limb([(5, 27), (11, 25), (14, 28), (10, 29)], 1.4, GLASS, edge=0); a.limb([(19, 25), (26, 23), (28, 27)], 1.4, GLASS, edge=0); return a
def pecking():
    a = Icon(); a.limb([(3, 30), (11, 20)], 3, LEATHER, grain=lambda i, j: -1.2 if (i + j) % 3 == 0 else .3); a.ball(3.4, 29.4, 2.2, 2.2, GOLD); a.poly([(10, 23), (8, 18), (13, 11), (22, 6), (31, 1), (27, 11), (20, 18), (14, 24)], GOLD, bulge=4, contrast=4.4); a.poly([(14, 23), (20, 18), (27, 11), (31, 1), (25, 15), (17, 24)], ORANGE, bulge=1.4, t=-.6)
    a.poly([(9, 24), (5, 16), (7, 9), (10, 12), (12, 6), (15, 10), (16, 15)], RED, bulge=2, contrast=4); a.ball(14, 17, 2.4, 2.4, IRON, t=.4); return a.dots([(14, 17)], CHITIN, 0).dots([(13, 16)], IRON, 5)
def sunny():
    a = Icon(); a.ball(16, 20, 13, 7.4, IRON, t=-.6); a.poly([(5, 19), (9, 13), (16, 14.6), (22, 11), (27, 16), (26, 22), (18, 24), (10, 24)], WAX, bulge=3, t=.8); a.ball(16, 17.6, 5, 4.4, ORANGE, t=.5, contrast=4); a.limb([(13.6, 15.6), (15, 15)], 1.4, WAX, t=1, edge=0); a.limb([(6, 24), (1, 29)], 3, WOOD)
    for x in (11, 17, 23): a.limb([(x, 10), (x + 1.4, 6.6), (x - .4, 3)], 1.2, GLASS, edge=0)
    return a
def plume(): a = Icon(); feather(a, 4, 29, 27, 3, 6.4, COPPER); a.limb([(9, 17), (14, 22)], 2, PATINA, edge=0); a.limb([(14, 11), (21, 17)], 2, PATINA, edge=0); a.limb([(4, 29), (9, 23)], 2.6, GOLD); return a.dots([(20, 7), (24, 10)], COPPER, 5)
def rose():
    a = Icon(); a.ball(16, 16, 13, 13, COPPER, contrast=4); a.ball(16, 16, 10.4, 10.4, PATINA, bulge=3, t=-.6)
    for k in range(8): g = k * TAU / 8; l = 12 if k % 2 == 0 else 7; w = 2.6; a.poly([(16 + l * S(g), 16 - l * C(g)), (16 + w * C(g), 16 + w * S(g)), (16 - w * C(g), 16 - w * S(g))], GOLD if k % 2 == 0 else IRON, bulge=1.4, t=.6 if k != 0 else 1.4)
    a.ball(16, 16, 2.4, 2.4, RED, t=.6); return a
def verdigris():
    a = Icon(); a.poly([(4, 20), (8, 12), (17, 10), (20, 15), (15, 24), (8, 26)], PATINA, bulge=3, grain=1.4); a.poly([(16, 11), (22, 5), (29, 9), (27, 16), (20, 17)], PATINA, bulge=3, grain=1.4, t=.5); a.poly([(17, 24), (24, 20), (28, 25), (22, 29)], PATINA, bulge=2, grain=1.4, t=-.2); return a.dots([(9, 22), (10, 22), (23, 13), (25, 14), (22, 26), (14, 20)], COPPER, 3)

G.boss('weathercock', 'Weathercock', M.weathercock, {
    'wind_of_change': ('Wind of Change', change(), ''), 'pecking_order': ('Pecking Order', pecking(), 'swords'), 'sunny_side_up': ('Sunny Side Up', sunny(), ''),
    'copper_plume': ('Copper Plume', plume(), ''), 'wind_rose': ('Wind Rose', rose(), 'trophy'), 'verdigris_flake': ('Verdigris Flake', verdigris(), '')},
    [('wind_of_change', 1, 1), ('pecking_order', 1, 1, .15), ('copper_plume', 5, 8), ('wind_rose', 1, 2), ('verdigris_flake', 6, 10), ('minecraft:copper_ingot', 14, 24), ('minecraft:gold_ingot', 4, 8), ('minecraft:diamond', 1, 3), ('minecraft:egg', 3, 8)],
    [shaped('pecking_order', [' CC', 'CW ', 'S  '], C='copper_plume', W='wind_rose', S='minecraft:stick'),
     shapeless('sunny_side_up', 'minecraft:egg', 'minecraft:egg', 'minecraft:gunpowder', 'copper_plume', count=4),
     shaped('minecraft:lightning_rod', ['P', 'C', 'C'], 3, P='copper_plume', C='minecraft:copper_ingot'),
     shapeless('minecraft:cyan_dye', 'verdigris_flake', count=2)],
    repairs={'copper_plume': ['copper_plume']})

# ---------------------------------------------------------------- Curfew
def story():
    a = Icon(); a.poly([(2, 9), (14, 12), (16, 14), (18, 12), (30, 9), (30, 25), (17, 29), (15, 29), (2, 25)], DUSK, bulge=2); a.poly([(4, 7), (11, 7), (15.6, 11), (15.6, 26), (11, 23), (4, 23)], PAPER, bulge=2, t=.3); a.poly([(28, 7), (21, 7), (16.4, 11), (16.4, 26), (21, 23), (28, 23)], PAPER, bulge=2, t=.3)
    a.poly([(10, 9), (7, 12), (7, 16), (10, 19), (13, 18.6), (10.4, 16), (10.4, 12)], LAMP, bulge=1, edge=0); [a.limb([(19, y), (25.6, y - 1)], 1, DUSK, edge=0) for y in (12, 15, 18)]; a.limb([(16, 24), (19, 31)], 2, RED, edge=0); spark(a, 24, 3, 5, LAMP); return a.dots([(8, 3), (13, 5)], LAMP, 4)
def shift():
    a = blade(DUSK, RUST, LAMP, LEATHER, 5, [(.25, 3), (.5, 4.4), (.72, 2.8)]); a.poly([(9, 21), (2, 13), (8, 12), (13, 17)], RUST, bulge=2); a.poly([(11, 23), (19, 30), (20, 24), (15, 19)], RUST, bulge=2); a.ball(11, 21, 2.6, 2.6, LAMP, t=.5, edge=0); a.limb([(16, 16), (25, 7)], 1, LAMP, t=.5, edge=0); return a
def syrup():
    a = Icon(); a.poly([(9, 30), (7, 24), (8, 13), (12, 10), (20, 10), (24, 13), (25, 24), (23, 30)], GLASS, bulge=4, t=-.5); a.poly([(10, 28.6), (9, 23), (10, 17), (22, 17), (23, 23), (22, 28.6)], LAMP, bulge=4, t=-.2, contrast=4, edge=0); a.poly([(11, 10), (11, 7), (21, 7), (21, 10)], IRON, bulge=1); a.limb([(12, 7), (12, 3), (20, 3), (20, 7)], 1.6, IRON); a.limb([(10.6, 15), (10, 21)], 1.4, GLASS, t=2, edge=0); return spark(a, 17, 22, 5, LAMP)
def scale_():
    a = Icon()
    for x, y, t in ((16, 7, -.2), (9, 15, 0), (23, 15, 0), (16, 21, .4)): a.poly([(x - 6, y - 4), (x, y - 6), (x + 6, y - 4), (x + 6.4, y + 2), (x, y + 9), (x - 6.4, y + 2)], DUSK, bulge=3, t=t, contrast=3.6); a.poly([(x - 5, y + 2.6), (x, y + 5), (x + 5, y + 2.6), (x, y + 8.4)], RUST, bulge=1, edge=0)
    return a.dots([(16, 20), (16, 21), (9, 14), (23, 14)], LAMP, 4)
def heart():
    a = Icon(); a.poly([(16, 29), (4, 17), (4, 9), (9, 5), (16, 10), (23, 5), (28, 9), (28, 17)], IRON, bulge=4, contrast=4); a.poly([(16, 25), (7, 16), (7, 10), (10, 8), (16, 13.6), (22, 8), (25, 10), (25, 16)], LAMP, bulge=4, t=0, contrast=4, edge=0); a.limb([(16, 11), (16, 27)], 1.6, IRON, t=.6); a.limb([(5, 15), (27, 15)], 1.6, IRON, t=.6); a.limb([(13, 7), (13, 3), (19, 3), (19, 7)], 1.6, IRON); return a
def velvet():
    a = Icon(); a.poly([(3, 12), (10, 6), (23, 5), (29, 11), (27, 22), (20, 28), (8, 27), (4, 20)], DUSK, bulge=5, grain=1.2, t=.3)
    for p in ([(5, 15), (13, 18), (26, 12)], [(7, 23), (15, 24), (26, 18)], [(10, 8), (16, 11), (25, 8)]): a.limb(p, 1.8, DUSK, t=-1.4, edge=0)
    a.limb([(4, 20), (9, 26), (20, 27.4), (27, 22)], 1.8, RUST); return a

G.boss('curfew', 'Curfew', M.curfew, {
    'bedtime_story': ('Bedtime Story', story(), ''), 'night_shift': ('Night Shift', shift(), 'swords'), 'glow_syrup': ('Glow Syrup', syrup(), ''),
    'dusk_scale': ('Dusk Scale', scale_(), ''), 'lamp_heart': ('Lamp Heart', heart(), 'trophy'), 'evening_velvet': ('Evening Velvet', velvet(), '')},
    [('bedtime_story', 1, 1), ('night_shift', 1, 1, .15), ('dusk_scale', 5, 8), ('lamp_heart', 1, 2), ('evening_velvet', 4, 8), ('minecraft:lantern', 2, 4), ('minecraft:glowstone_dust', 8, 16), ('minecraft:gold_ingot', 4, 8), ('minecraft:diamond', 1, 3)],
    [shaped('night_shift', [' DD', 'VLD', 'SV '], D='dusk_scale', L='lamp_heart', V='evening_velvet', S='minecraft:stick'),
     shapeless('glow_syrup', 'lamp_heart', *['minecraft:honey_bottle'] * 2, 'minecraft:glowstone_dust', count=4),
     shaped('minecraft:glowstone', ['G', 'L', 'G'], 8, G='minecraft:glowstone_dust', L='lamp_heart'),
     shaped('minecraft:purple_bed', ['VVV', 'WWW'], V='evening_velvet', W='#minecraft:planks')],
    {'curfew_lantern': ('Street Lantern', M.lantern(True)), 'curfew_lantern_dark': ('Dark Lantern', M.lantern(False))}, {'dusk_scale': ['dusk_scale']})

# ---------------------------------------------------------------- Cumulonimbaa
def puff(a, *p, t=0.):
    for x, y, r in p: a.ball(x, y, r, r * .86, WOOL, t=t + (12 - y) * .05)
    return a
def nine():
    a = Icon(); puff(a, (8, 12, 6), (23, 11, 6.4), (15, 8, 7), (16, 14, 8)); [bolt(a, p, 1.2) for p in ([(9, 19), (7, 23), (10, 24), (8, 29)], [(23, 18), (25, 22), (22, 23), (24, 28)])]
    a.ball(16, 11, 4.4, 4.4, GOLD, t=.2, edge=0); a.ball(16, 11, 2, 2, WOOL, t=.6, edge=0); a.limb([(20, 12), (18, 19), (14, 22)], 2.4, GOLD, t=.2, edge=0); return a
def lamb():
    a = Icon(); a.limb([(3, 30), (18, 13)], 3, WOOD, grain=lambda i, j: -1 if (i - j) % 6 == 0 else .2); a.limb([(2, 28), (6, 31)], 3, IRON); puff(a, (13, 9, 5), (19, 4.6, 5), (19, 14, 5.4)); a.poly([(17, 6), (25, 5), (30, 11), (28, 15), (20, 15)], CHITIN, bulge=3, t=.6)
    a.limb([(22, 7), (17, 5), (15, 10), (19, 13), (22, 11)], 3, BRASS, grain=lambda i, j: -1.2 if (i + j) % 3 == 0 else .3, contrast=4); return a.dots([(25, 9)], LAMP, 4).dots([(28, 13)], IRON, 3)
def lining():
    a = Icon(); puff(a, (8, 17, 6.6), (24, 16, 6.8), (15, 10, 8), (16, 20, 8)); a.limb([(3, 21), (9, 25), (16, 26.6), (24, 24.6), (30, 19)], 2.4, GLASS, t=1.2); a.limb([(27, 9), (22, 5), (14, 2)], 1.4, LAMP, t=.6, edge=0); spark(a, 27, 5, 5, LAMP); return spark(a, 6, 28, 5, GLASS)
def swool(): a = Icon(); puff(a, (10, 20, 7), (22, 20, 7), (16, 12, 8), (8, 12, 4.6), (24, 11, 4.6), (16, 24, 6)); a.limb([(11, 14), (14, 12), (17, 15), (14, 18)], 1.4, WOOL, t=-1.8, edge=0); a.limb([(20, 20), (23, 18), (24, 22)], 1.4, WOOL, t=-1.8, edge=0); return bolt(a, [(20, 5), (23, 9), (20, 10), (24, 15)], 1)
def sheart():
    a = Icon(); a.poly([(16, 29), (4, 17), (4, 9), (9, 5), (16, 10), (23, 5), (28, 9), (28, 17)], VOLT, bulge=5, t=-.8, contrast=4); puff(a, (8, 23, 4.4), (24, 23, 4.4), (16, 28, 4)); bolt(a, [(17, 8), (12, 15), (18, 16), (13, 24)], 2); return spark(a, 28, 4)
def lanolin():
    a = Icon(); a.poly([(16, 2), (23, 13), (25, 20), (22, 27), (16, 30), (10, 27), (7, 20), (9, 13)], WAX, bulge=6, contrast=4, t=.2); a.ball(13, 19, 2.6, 4.6, WAX, t=1.6, edge=0); a.limb([(20, 25), (22, 20)], 1.4, LAMP, t=0, edge=0); return spark(a, 26, 7, 5, WAX)

G.boss('cumulonimbaa', 'Cumulonimbaa', M.cumulonimbaa, {
    'cloud_nine': ('Cloud Nine', nine(), ''), 'battering_lamb': ('Battering Lamb', lamb(), 'swords'), 'silver_lining': ('Silver Lining', lining(), ''),
    'storm_wool': ('Storm Wool', swool(), ''), 'static_heart': ('Static Heart', sheart(), 'trophy'), 'sky_lanolin': ('Sky Lanolin', lanolin(), '')},
    [('cloud_nine', 1, 1), ('battering_lamb', 1, 1, .15), ('storm_wool', 6, 10), ('static_heart', 1, 2), ('sky_lanolin', 4, 8), ('minecraft:white_wool', 8, 16), ('minecraft:mutton', 4, 8), ('minecraft:gold_ingot', 4, 8), ('minecraft:diamond', 1, 3)],
    [shaped('battering_lamb', ['WWW', 'WHW', ' S '], W='storm_wool', H='static_heart', S='minecraft:stick'),
     shapeless('silver_lining', 'static_heart', 'sky_lanolin', 'sky_lanolin', 'minecraft:iron_ingot', count=4),
     shapeless('minecraft:white_wool', 'storm_wool', count=6),
     shapeless('minecraft:candle', 'sky_lanolin', 'minecraft:string', count=3)],
    {'cumulonimbaa_tuft': ('Tuft of Storm', M.tuft)}, {'storm_wool': ['storm_wool']})

# ---------------------------------------------------------------- the Raccoonteur
FUR = ramp('1e1e24 34343c 505058 74747e 9c9ca4 d0d0d6'); FELT = ramp('14180f 24301c 384a2c 50663e 6e8456 9cb080'); SACKC = ramp('54442c 7a6642 a28a5c c4ae7e e0cea4 f8f0da'); EMER = ramp('0a4c2a 14743e 28a85c 58d88c a4f4c4 eafff2'); HOUR = ramp('2a100c 541f16 84381f ac5832 cc8a5c f0c8a0'); PINK = ramp('5c2c40 8c4a60 b87088 dc9cac f6ccd4 fff0f2')
def cup(a, x, y, s, tones, t=0.):
    a.poly([(x - 5 * s, y + 6 * s), (x - 3.4 * s, y - 6 * s), (x + 3.4 * s, y - 6 * s), (x + 5 * s, y + 6 * s)], tones, bulge=3.4 * s, t=t, contrast=4); a.limb([(x - 4.4 * s, y + 3 * s), (x + 4.4 * s, y + 3 * s)], 1.4, GOLD, edge=0); a.ball(x, y - 6 * s, 3.4 * s, 1.4 * s, tones, t=t + .8); return a
def shells(): a = Icon(); cup(a, 9, 11, .95, RED, -.2); cup(a, 23, 11, .95, RED, -.2); a.ball(16, 27.4, 3, 3, EMER, t=.6); cup(a, 16, 18, 1.05, RED, .3); a.limb([(3, 24), (8, 28), (13, 28)], 1.4, GOLD, edge=0); a.limb([(29, 24), (24, 28), (19, 28)], 1.4, GOLD, edge=0); return spark(a, 27, 4, 5, GOLD)
def discount():
    a = Icon(); a.limb([(3, 30), (10, 22)], 3.4, LEATHER, grain=lambda i, j: -1.2 if (i + j) % 3 == 0 else .3); a.ball(3.4, 29.4, 2.6, 2.6, EMER, t=.4); a.limb([(5.6, 18.6), (14, 26.6)], 3, GOLD); a.poly([(9, 20), (19, 6), (30, 1), (27, 12), (13, 24)], IRON, bulge=3, contrast=4.6)
    a.limb([(12, 21), (27, 4)], 1.2, IRON, t=-1.6, edge=0); a.poly([(8, 27), (15, 28), (17, 31), (12, 31)], PAPER, bulge=1); return a.dots([(13, 29), (14, 30)], RED, 3)
def getaway():
    a = Icon(); a.ball(15, 20, 11, 10, SACKC, contrast=4); a.poly([(11, 11), (9, 4), (14, 6), (17, 2), (20, 6), (24, 5), (20, 12)], SACKC, bulge=2.4, t=.3); a.limb([(10.4, 11), (20.6, 11.4)], 2.4, RED); a.poly([(10, 18), (20, 17), (20, 24), (11, 25)], FUR, bulge=1.4, t=-.6); a.limb([(12, 20), (18, 19.4)], 1, FUR, t=1.4, edge=0)
    [a.limb([(x, y), (x + l, y)], 1.2, GLASS, edge=0) for x, y, l in ((24, 18, 6), (25, 22, 5), (23, 26, 7))]; return a.dots([(8, 15), (7, 17), (8, 16)], SACKC, 5)
def bfur():
    a = Icon(); pts = [(5, 28), (7, 20), (13, 13), (21, 9), (27, 4)]
    for k in range(8): u = k / 7; q = u * 4; j = min(3, int(q)); x = pts[j][0] + (pts[j + 1][0] - pts[j][0]) * (q - j); y = pts[j][1] + (pts[j + 1][1] - pts[j][1]) * (q - j); r = (3, 4.6, 5.6, 6.2, 6.2, 5.4, 4.2, 2.8)[k]; a.ball(x, y, r, r, CHITIN if k % 2 else FUR, grain=1.4, t=.3)
    return a
def dice():
    a = Icon()
    for x, y, t, n in ((11, 20, 0, 6), (22, 11, .2, 6)):
        a.poly([(x - 7, y - 3), (x + 2, y - 7), (x + 7, y + 1), (x - 1, y + 7)], PAPER, bulge=2, t=t + .6, contrast=3); a.poly([(x - 7, y - 3), (x - 1, y + 7), (x - 2, y + 10), (x - 8, y + 1)], PAPER, bulge=1, t=-.8); a.poly([(x + 7, y + 1), (x + 7, y + 5), (x - 2, y + 10), (x - 1, y + 7)], PAPER, bulge=1, t=-1.2)
        a.dots([(x - 4, y - 2), (x - 1, y - 3), (x + 2, y - 5), (x - 2, y + 3), (x + 1, y + 2), (x + 4, y)], RED, 1)
    return spark(a, 28, 25, 5, GOLD)
def goods():
    a = Icon(); a.ball(11, 21, 7.4, 7.4, GOLD, contrast=4); a.ball(11, 21, 5, 5, PAPER, t=.2, bulge=1); a.limb([(11, 21), (11, 17.6)], 1, CHITIN, edge=0); a.limb([(11, 21), (13.6, 22)], 1, CHITIN, edge=0); a.ball(11, 12.6, 2, 2, GOLD); a.limb([(11, 11), (15, 5), (22, 4), (28, 8)], 1.4, GOLD, grain=lambda i, j: -1.4 if (i + j) % 3 == 0 else .4)
    a.poly([(20, 13), (28, 12), (30, 18), (25, 27), (19, 19)], EMER, bulge=3, contrast=4); return a.dots([(22, 15), (23, 14)], EMER, 5)

G.boss('raccoonteur', 'The Raccoonteur', M.raccoonteur, {
    'shell_game': ('Shell Game', shells(), ''), 'five_finger_discount': ('Five Finger Discount', discount(), 'swords'), 'getaway_bag': ('Getaway Bag', getaway(), ''),
    'bandit_fur': ('Bandit Fur', bfur(), ''), 'loaded_dice': ('Loaded Dice', dice(), 'trophy'), 'hot_goods': ('Hot Goods', goods(), '')},
    [('shell_game', 1, 1), ('five_finger_discount', 1, 1, .15), ('bandit_fur', 5, 8), ('loaded_dice', 1, 2), ('hot_goods', 4, 8), ('minecraft:emerald', 6, 12), ('minecraft:gold_ingot', 6, 12), ('minecraft:diamond', 1, 3), ('minecraft:ender_pearl', 1, 3)],
    [shaped('five_finger_discount', ['  I', 'FD ', 'SF '], I='minecraft:iron_ingot', F='bandit_fur', D='loaded_dice', S='minecraft:stick'),
     shapeless('getaway_bag', 'loaded_dice', 'bandit_fur', 'minecraft:sugar', 'minecraft:leather', count=4),
     shapeless('minecraft:emerald', 'hot_goods', 'hot_goods'),
     shaped('minecraft:bundle', ['S', 'F', 'F'], S='minecraft:string', F='bandit_fur')],
    {'raccoonteur_barrel': ('Somebody\'s Barrel', M.barrel)}, {'bandit_fur': ['bandit_fur']})

# ---------------------------------------------------------------- Moomentum
def trail():
    a = Icon(); boot = ramp('24140c 42261a 6a402a 92603c b8875a dcb488')
    a.poly([(11, 3), (22, 2), (22, 14), (29, 18), (30, 23), (11, 23)], boot, bulge=4, contrast=4, grain=.6); a.poly([(10, 22), (31, 22), (30, 26), (10, 26)], CHITIN, bulge=1.6, t=.4); a.poly([(10, 2), (23, 1), (23, 6), (10, 7)], PAPER, bulge=2, t=.4); a.ball(16, 14, 3.6, 3.6, GOLD); a.ball(16, 14, 2, 2, PAPER, t=.6, edge=0)
    for x, y, k in ((6, 24, 1.), (4, 17, .7), (5, 10, .5)): a.poly([(10, y + 4 * k), (4 - x * .2, y + 3.4 * k), (x - 5 * k, y + 1), (x - 1, y - 1.6 * k), (x - 3 * k, y - 5 * k), (10, y - 2.4 * k)], LAMP, bulge=1.6, t=.2, contrast=4)
    return a
def helping():
    a = Icon(); a.limb([(3, 30), (20, 13)], 3, WOOD, grain=lambda i, j: -1 if (i - j) % 6 == 0 else .2); a.poly([(13, 10), (21, 1), (31, 11), (22, 20)], HOUR, bulge=4, contrast=4, grain=1); a.poly([(15, 12), (18, 15), (16, 20), (12, 16)], GOLD, bulge=2); a.ball(22, 10.6, 4, 4, PAPER, t=.4); a.limb([(22, 10.6), (22, 7.6)], 1, CHITIN, edge=0); a.limb([(22, 10.6), (24.4, 12)], 1, CHITIN, edge=0)
    [a.limb([(x, y), (x + l, y)], 1.3, PAPER, t=.4, edge=0) for x, y, l in ((3, 8, 8), (1, 13, 9), (4, 18, 6))]; return a
def milk():
    a = Icon(); a.poly([(8, 30), (7, 15), (12, 10), (12, 4), (20, 4), (20, 10), (25, 15), (24, 30)], GLASS, bulge=4, t=-.4); a.poly([(9, 28.6), (8.6, 17), (12, 13), (20, 13), (23.4, 17), (23, 28.6)], WAX, bulge=4, t=1.2); a.poly([(11, 5), (11, 1.4), (21, 1.4), (21, 5)], GOLD, bulge=1.6); a.ball(16, 22, 4.4, 4.4, HOUR, t=.8, edge=0); a.limb([(16, 22), (16, 19)], 1, PAPER, t=1, edge=0); a.limb([(16, 22), (18.6, 23)], 1, PAPER, t=1, edge=0); return a.dots([(10, 16), (10, 17), (10, 18)], GLASS, 5)
def yhide():
    a = Icon(); a.poly([(4, 7), (10, 9), (12, 3), (20, 3), (22, 9), (28, 7), (27, 15), (30, 24), (23, 23), (21, 29), (11, 29), (9, 23), (2, 24), (5, 15)], HOUR, bulge=4, grain=1.3, contrast=3.6); a.ball(12, 12, 3.4, 3, PAPER, t=.5, edge=0); a.ball(20, 20, 4, 3.4, PAPER, t=.5, edge=0); a.ball(21, 10, 2, 2.4, PAPER, t=.4, edge=0); return a
def second():
    a = Icon(); a.limb([(16, 7), (16, 2)], 3, GOLD); a.ball(16, 2.6, 3, 1.8, GOLD, t=.6); a.ball(16, 18, 12, 12, GOLD, contrast=4); a.ball(16, 18, 9, 9, PAPER, bulge=2, t=.4); a.poly([(16, 18), (16, 10), (22, 13)], VOLT, bulge=1, t=.2, edge=0); a.limb([(16, 18), (16, 10.4)], 1.4, RED, edge=0); a.ball(16, 18, 1.6, 1.6, CHITIN)
    return a.dots([(8, 18), (24, 18), (16, 26), (10, 12), (10, 24), (22, 24)], CHITIN, 1)
def curd():
    a = Icon()
    for x, y, r, t in ((10, 21, 6.6, 0), (21, 22, 6.8, .1), (16, 12, 7, .4)): a.ball(x, y, r, r * .86, WAX, t=t + .5, grain=.8)
    a.ball(16, 12, 3.4, 3, HOUR, t=1, edge=0); a.limb([(16, 12), (16, 10)], 1, PAPER, t=1, edge=0); a.limb([(8, 22), (11, 20)], 1.4, HOUR, t=1.4, edge=0); a.limb([(20, 24), (24, 22)], 1.4, HOUR, t=1.4, edge=0); return spark(a, 27, 7, 4, VOLT)

G.boss('moomentum', 'Moomentum', M.moomentum, {
    'trailblazer': ('Trailblazer', trail(), ''), 'rush_hour': ('Rush Hour', helping(), 'axes'), 'instant_milk': ('Instant Milk', milk(), ''),
    'hurried_hide': ('Hurried Hide', yhide(), ''), 'spare_second': ('Spare Second', second(), 'trophy'), 'curdled_time': ('Curdled Time', curd(), '')},
    [('trailblazer', 1, 1), ('rush_hour', 1, 1, .15), ('hurried_hide', 5, 8), ('spare_second', 1, 2), ('curdled_time', 4, 8), ('minecraft:leather', 6, 12), ('minecraft:beef', 4, 8), ('minecraft:gold_ingot', 5, 9), ('minecraft:diamond', 1, 3), ('minecraft:clock', 1, 1, .5)],
    [shaped('rush_hour', ['HHH', 'HTH', ' S '], H='hurried_hide', T='spare_second', S='minecraft:stick'),
     shapeless('instant_milk', 'spare_second', 'curdled_time', 'minecraft:milk_bucket', count=4),
     shapeless('minecraft:clock', 'spare_second', 'minecraft:gold_ingot', count=2),
     shapeless('minecraft:leather', 'hurried_hide', count=3),
     shapeless('minecraft:bone_meal', 'curdled_time', count=4)],
    repairs={'hurried_hide': ['hurried_hide']})

# ---------------------------------------------------------------- Bill
def envelope(a, x0, y0, x1, y1, t=0.):
    a.poly([(x0, y0 + 1), (x1, y0 - 1), (x1 + 1, y1 - 1), (x0 + 1, y1 + 1)], PAPER, bulge=2, t=t); m = (x0 + x1) / 2; a.limb([(x0 + .6, y0 + 2), (m, (y0 + y1) / 2 + 1), (x1 - .2, y0)], 1.3, PAPER, t=t - 1.8, edge=0); return a
def sender():
    a = Icon(); envelope(a, 3, 10, 26, 27, .2); a.poly([(16, 8), (23, 1.4), (23, 5), (29, 6), (31, 13), (30, 18), (27, 11), (23, 10.4), (23, 14)], RED, bulge=2, contrast=4); a.ball(14.6, 20, 3.4, 3.4, RED, t=.4); return a.dots([(14, 19), (15, 20), (14, 21)], RED, 5)
def opener():
    a = Icon(); a.limb([(3, 30), (9, 23)], 3, RED, t=.2); a.ball(3.4, 29.4, 2.4, 2.4, GOLD); a.limb([(6, 20), (12, 26)], 2.8, GOLD); a.poly([(8, 21), (20, 8), (31, 1), (24, 12), (11, 24)], GOLD, bulge=2.6, contrast=4.6, t=.3); a.limb([(11, 22), (28, 4)], 1, GOLD, t=-1.6, edge=0); envelope(a, 17, 18, 30, 27); a.limb([(17, 19), (30, 16)], 1.2, CHITIN, t=-.4, edge=0); return a
def notice():
    a = Icon(); a.poly([(5, 3), (24, 2), (26, 27), (7, 29)], PAPER, bulge=1.6, t=.3); [a.limb([(9, y), (21 - (y % 3) * 2, y - .6)], 1.2, CHITIN, t=.6, edge=0) for y in (12, 15, 18)]; a.poly([(8, 5), (22, 4.4), (22.4, 9), (8.4, 9.6)], RED, bulge=1, t=.2); a.limb([(20, 24), (25, 20), (29, 21)], 1.4, CHITIN); a.ball(19, 25, 4, 4, RED, t=.4); return spark(a, 29, 20, 5, LAMP)
def pfeather(): a = Icon(); feather(a, 4, 29, 27, 3, 6.4, ramp('5c6674 848e9c acb6c2 d0d8e0 eceff4 ffffff')); a.limb([(4, 29), (9, 23)], 2.6, ORANGE); a.poly([(17, 9), (22, 5), (26, 9), (21, 14)], PLUM, bulge=1, t=-1, edge=0); return a.limb([(9, 18), (15, 22)], 1.8, RED, edge=0)
def stamp():
    a = Icon(); a.poly([(5, 4), (27, 4), (27, 28), (5, 28)], GOLD, bulge=3, contrast=4)
    for k in range(5): a.dots([(5, 6 + k * 5), (27, 6 + k * 5), (7 + k * 4 + k // 2, 4), (7 + k * 4 + k // 2, 28)], GOLD, 0)
    a.poly([(9, 8), (23, 8), (23, 24), (9, 24)], RED, bulge=1.4, t=-.2); a.ball(15, 13, 3, 3, PAPER, t=.5); a.limb([(17, 13), (22, 15)], 1.8, ORANGE, t=.6, edge=0); a.poly([(11, 23), (12, 17), (17, 15.6), (19, 23)], PAPER, bulge=2, t=.3); return spark(a, 26, 5, 5, GOLD)
def tape():
    a = Icon(); a.ball(14, 15, 12, 11, RED, contrast=4); a.ball(14, 15, 5, 4.6, CHITIN, t=-.6, bulge=1); a.ball(14, 15, 8.6, 7.8, RED, t=-.2, bulge=1, edge=0); a.ball(14, 15, 5, 4.6, PAPER, t=-1.2, bulge=1); a.poly([(20, 23), (25, 20), (31, 28), (29, 28), (28, 31), (26, 29), (24, 31)], RED, bulge=1.4, t=.5); return a.dots([(8, 8), (9, 7), (10, 6)], RED, 5)

G.boss('bill', 'Bill', M.bill, {
    'return_to_sender': ('Return to Sender', sender(), ''), 'letter_opener': ('Letter Opener', opener(), 'swords'), 'final_notice': ('Final Notice', notice(), ''),
    'postage_feather': ('Postage Feather', pfeather(), ''), 'golden_stamp': ('Golden Stamp', stamp(), 'trophy'), 'red_tape': ('Red Tape', tape(), '')},
    [('return_to_sender', 1, 1), ('letter_opener', 1, 1, .15), ('postage_feather', 6, 10), ('golden_stamp', 1, 2), ('red_tape', 4, 8), ('minecraft:paper', 8, 16), ('minecraft:cod', 3, 8), ('minecraft:gold_ingot', 5, 9), ('minecraft:diamond', 1, 3), ('minecraft:emerald', 3, 6)],
    [shaped('letter_opener', [' FI', 'TGF', 'ST '], F='postage_feather', I='minecraft:gold_ingot', T='red_tape', G='golden_stamp', S='minecraft:stick'),
     shapeless('final_notice', 'golden_stamp', 'red_tape', 'minecraft:paper', 'minecraft:gunpowder', count=4),
     shapeless('minecraft:name_tag', 'golden_stamp', 'red_tape')],
    {'bill_parcel': ('Parcel', M.parcel)}, {'postage_feather': ['postage_feather']})

# ---------------------------------------------------------------- Knightmare
MARB = ramp('6e6250 968a72 beb294 ddd3b8 f1ead6 ffffff'); EBON = ramp('08070c 161322 2a2438 443c56 665d78 958ca6'); BAIZE = ramp('0e2a1c 164430 226046 34805e 52a27c 84c6a2')
def board(a, x, y, s, n=4, t=0.):
    for i in range(n):
        for j in range(n): a.poly([(x + i * s, y + j * s), (x + i * s + s, y + j * s), (x + i * s + s, y + j * s + s), (x + i * s, y + j * s + s)], EBON if (i + j) % 2 else MARB, bulge=1, t=t, edge=0)
    return a
def piece(a, x, y, s, tones, t=0.):
    a.poly([(x - 5 * s, y + 8 * s), (x - 4.6 * s, y + 5 * s), (x - 2 * s, y + 3.4 * s), (x - 1.8 * s, y - 2 * s), (x + 1.8 * s, y - 2 * s), (x + 2 * s, y + 3.4 * s), (x + 4.6 * s, y + 5 * s), (x + 5 * s, y + 8 * s)], tones, bulge=3 * s, t=t); a.ball(x, y - 1.6 * s, 3.4 * s, 1.1 * s, tones, t=t + .4); a.ball(x, y - 4.6 * s, 3.2 * s, 3.2 * s, tones, t=t + .3); return a
def steed(a, x=0, y=0):
    P = lambda *q: [(x + i, y + j) for i, j in q]
    a.poly(P((9, 24), (9, 16), (11, 9), (15, 5), (16, 1), (19, 4), (24, 8), (29, 14), (28, 18), (24, 18), (20, 15.6), (21, 20), (23, 24)), MARB, bulge=4, contrast=4); a.poly(P((9, 24), (9, 16), (11, 9), (15, 5), (16, 1), (16.6, 6), (14, 11), (13, 17), (14, 24)), EBON, bulge=3, contrast=4, t=.2); a.ball(x + 21, y + 9.6, 1.5, 1.3, LAMP, t=.6, edge=0); return a
def gambit():
    a = Icon(); steed(a); a.limb([(7, 25), (25, 25)], 2.6, GOLD); a.poly([(5, 27), (27, 27), (28, 31), (4, 31)], EBON, bulge=2, t=.3); return spark(a, 5, 8, 5, LAMP)
def revenge():
    a = blade(MARB, EBON, GOLD, BAIZE, 6.4, ((.3, 4.4), (.5, 3.2), (.72, 4.2), (.3, -4.4), (.5, -3.2), (.72, -4.2))); return piece(a, 7, 25, .55, EBON, .4)
def opening():
    a = Icon(); a.ball(16, 27, 11, 3.6, BAIZE, t=-.3); piece(a, 16, 18, 1.25, MARB, .2); a.limb([(10.4, 26.6), (21.6, 26.6)], 1.8, GOLD); [a.limb([(x, y), (x, y - 6)], [2, .8], LAMP, t=.4) for x, y in ((5, 20), (27, 20), (3, 12), (29, 12))]; return a
def cmarble():
    a = Icon(); a.poly([(3, 13), (16, 7), (29, 12), (29, 22), (17, 29), (3, 24)], MARB, bulge=3, t=-.8)
    for k, (p, q, r, u) in enumerate((((3, 13), (9.5, 10), (16.5, 12.6), (10, 15.8)), ((9.5, 10), (16, 7), (22.5, 9.5), (16.5, 12.6)), ((10, 15.8), (16.5, 12.6), (23, 15), (17, 18.6)), ((16.5, 12.6), (22.5, 9.5), (29, 12), (23, 15)))): a.poly([p, q, r, u], MARB if k in (1, 2) else EBON, bulge=1.4, t=.9, edge=0)
    a.poly([(3, 13), (10, 15.8), (10, 27), (3, 24)], MARB, bulge=1.6, t=-.2); a.poly([(10, 15.8), (17, 18.6), (17, 29), (10, 27)], EBON, bulge=1.6, t=.2); a.poly([(17, 18.6), (23, 15), (23, 25.6), (17, 29)], MARB, bulge=1.6, t=-1); return a.poly([(23, 15), (29, 12), (29, 22), (23, 25.6)], EBON, bulge=1.6, t=-.3)
def mking():
    a = Icon(); a.poly([(7, 31), (8, 27), (12, 25), (12.6, 15), (9, 11), (23, 11), (19.4, 15), (20, 25), (24, 27), (25, 31)], GOLD, bulge=4, contrast=4.4); a.ball(16, 11, 7, 2, GOLD, t=.5); a.ball(16, 20, 2, 3.4, LAMP, t=.6, edge=0); a.limb([(16, 10), (16, 1.6)], 2.4, GOLD, t=.4); a.limb([(12.6, 4.8), (19.4, 4.8)], 2.4, GOLD, t=.4); return spark(a, 26, 5, 5, LAMP)
def cpawn():
    a = Icon(); a.limb([(4, 24), (28, 15)], 1, EBON, edge=0); a.poly([(3, 16), (7, 13), (11, 27), (7, 29)], EBON, bulge=2.4, t=.2); a.limb([(8, 21), (20, 16)], [7, 5], EBON, t=.2); a.limb([(19, 11), (22, 20)], 2.4, EBON, t=.8); a.ball(25, 14, 5, 5, EBON, t=.3); a.limb([(15, 14.6), (17, 20.6)], 1, MARB, edge=0); return a.dots([(23, 11), (24, 11), (23, 12)], EBON, 5)

G.boss('knightmare', 'Knightmare', M.knightmare, {
    'knights_gambit': ("Knight's Gambit", gambit(), ''), 'pawns_revenge': ("Pawn's Revenge", revenge(), 'swords'), 'opening_move': ('Opening Move', opening(), ''),
    'castle_marble': ('Castle Marble', cmarble(), ''), 'missing_king': ('The Missing King', mking(), 'trophy'), 'captured_pawn': ('Captured Pawn', cpawn(), '')},
    [('knights_gambit', 1, 1), ('pawns_revenge', 1, 1, .15), ('castle_marble', 10, 16), ('missing_king', 1, 2), ('captured_pawn', 4, 8), ('minecraft:quartz', 8, 16), ('minecraft:gold_ingot', 8, 14), ('minecraft:diamond', 3, 6), ('minecraft:emerald', 4, 9)],
    [shaped('pawns_revenge', [' MM', 'PKM', 'SP '], M='castle_marble', K='missing_king', P='captured_pawn', S='minecraft:stick'),
     shapeless('opening_move', 'missing_king', 'captured_pawn', 'captured_pawn', 'minecraft:sugar', count=4),
     shapeless('minecraft:quartz', 'castle_marble', count=4)],
    repairs={'castle_marble': ['castle_marble']})

# ---------------------------------------------------------------- Ding Bat
BRONZ = ramp('2c1408 522a10 84481a b87030 dc9c4c f4cc84 fff0c4'); VERDI = ramp('0c2a28 18443e 2a6a5c 48967e 78c0a2 b0e2c6'); PLUM = ramp('1c0a14 341424 54243a 7a3a54 a25a72 cc8898'); EAR = ramp('48181e 742c34 a44c50 cc7674 eaa49c fccec4')
def belly(a, x, y, s, t=0.):
    """A church bell, its crown at the top."""
    a.ball(x, y + 9.6 * s, 2.3 * s, 2.2 * s, BRONZ, t=t - .6); a.poly([(x - 8 * s, y + 8 * s), (x - 5.6 * s, y + 4.6 * s), (x - 4.6 * s, y - 3 * s), (x - 2.6 * s, y - 6.4 * s), (x + 2.6 * s, y - 6.4 * s), (x + 4.6 * s, y - 3 * s), (x + 5.6 * s, y + 4.6 * s), (x + 8 * s, y + 8 * s)], BRONZ, bulge=5 * s, contrast=4.4, t=t); a.limb([(x - 5.4 * s, y + 4 * s), (x + 5.4 * s, y + 4 * s)], 1.2 * s, GOLD, t=.4); a.limb([(x - 4.6 * s, y - 2.6 * s), (x + 4.6 * s, y - 2.6 * s)], 1.1 * s, GOLD, t=.4); return a
def wing(a, pts, t=0.): return a.poly(pts, PLUM, bulge=2, t=t)
def dinner():
    a = Icon(); a.limb([(16, 9), (16, 1.6)], 3, WOOD); a.ball(16, 2, 2.2, 1.8, WOOD, t=.4); belly(a, 16, 18, 1.15); [a.limb([(x, y), (x + d, y + e)], 1.3, LAMP, t=.3) for x, y, d, e in ((4, 10, -2, -3), (28, 10, 2, -3), (2.6, 18, -2, 0), (29.4, 18, 2, 0))]; return a
def batbell():
    a = Icon(); a.limb([(3, 29), (19, 13)], 2.8, WOOD); a.limb([(3, 29), (7, 25)], 3.4, PLUM, t=.2); wing(a, [(18, 14), (9, 13), (6, 6), (11, 8), (13, 3), (17, 7), (20, 10)]); wing(a, [(19, 14), (20, 23), (27, 27), (25, 21), (30, 19), (26, 15), (22, 12)], -.3); b = Icon(); belly(b, 16, 16, 1)
    a.ball(22, 10, 6.4, 6.4, BRONZ, t=-.1); a.poly([(15.6, 9), (22, 3), (29, 1), (31, 3), (29, 10), (23, 16.4)], BRONZ, bulge=5, contrast=4.4); a.limb([(20, 5.4), (26.6, 12)], 1.5, GOLD, t=.4); a.limb([(17, 8), (24, 15)], 1.3, GOLD, t=.3); return a.ball(30, 2, 1.6, 1.6, BRONZ, t=.6)
def hushp():
    a = Icon(); a.poly([(5, 20), (27, 20), (24, 30), (8, 30)], MARB, bulge=3, t=-.2); [a.poly([(6 + 5 * k, 20.4), (8.5 + 5 * k, 20.4), (9.6 + 3.9 * k, 29.6), (8 + 3.9 * k, 29.6)], ramp('5a0c14 8c1a20 bc3430 e0604c f4a084'), bulge=1, edge=0) for k in range(4)]; CRUST = ramp('5a2c0c 8c4c14 c07c24 e4ac48 f8d888 fff4c8')
    for x, y, r in ((10, 17, 5), (21.6, 16.6, 5.2), (16, 11.4, 5.4)): a.ball(x, y, r, r * .9, CRUST); a.dots([(int(x) - 2, int(y) - 1), (int(x) + 1, int(y) + 1), (int(x) + 2, int(y) - 2)], CRUST, 1)
    a.limb([(16, 2), (16, 5)], 1.2, LAMP); return spark(a, 27, 6, 4, LAMP)
def bbronze():
    a = Icon(); a.poly([(3, 20), (8, 8), (17, 4), (27, 9), (29, 17), (23, 20), (19, 27), (9, 28)], BRONZ, bulge=5, contrast=4.6); a.poly([(9, 9), (16, 5), (19, 8), (12, 12)], VERDI, bulge=1, t=.3, edge=0); a.poly([(21, 11), (26, 11), (27, 16), (23, 17)], VERDI, bulge=1, edge=0); a.limb([(5, 19), (13, 16), (20, 19)], 1.4, GOLD, t=.4); return a.limb([(8, 24), (14, 21)], 1, BRONZ, t=-1.4, edge=0)
def clapper():
    a = Icon(); a.ball(16, 4, 3.6, 3.4, BRONZ, t=.3); a.ball(16, 4, 1.4, 1.4, BRONZ, t=-1.5, edge=0); a.limb([(16, 7), (16, 19)], [3, 4], BRONZ); a.ball(16, 23, 7.4, 7, BRONZ, t=.1); a.limb([(12, 18), (15, 22), (13, 25), (16, 29)], 1, EBON, edge=0); a.limb([(10, 20), (21.6, 20)], 1.3, GOLD, t=.3); return spark(a, 26, 10, 5, LAMP)
def bfluff():
    a = Icon(); [a.ball(16 + 7 * math.sin(k * .9), 17.6 - 6.4 * math.cos(k * .9), 5.4, 5, PLUM, t=.35 * math.cos(k * .9)) for k in range(7)]; a.ball(16, 17, 7, 6.4, PLUM, t=.5); [a.limb([(x, y), (x + dx, y + dy)], [2.4, .8], PLUM, t=.5) for x, y, dx, dy in ((8, 11, -3, -4), (17, 7, 1, -5), (25, 12, 4, -3), (26, 21, 4, 2), (6, 21, -4, 2), (18, 27, 2, 3))]; [a.limb([(11 + 5 * k, 14 + k % 2), (10 + 6 * k, 18)], [2, 1], PLUM, t=1.1, edge=0) for k in range(3)]; return a

G.boss('dingbat', 'Ding Bat', M.dingbat, {
    'dinner_bell': ('Dinner Bell', dinner(), ''), 'bat_out_of_bell': ('Bat Out of Bell', batbell(), 'swords'), 'hush_puppy': ('Hush Puppy', hushp(), ''),
    'bell_bronze': ('Bell Bronze', bbronze(), ''), 'cracked_clapper': ('Cracked Clapper', clapper(), 'trophy'), 'belfry_fluff': ('Belfry Fluff', bfluff(), '')},
    [('dinner_bell', 1, 1), ('bat_out_of_bell', 1, 1, .15), ('bell_bronze', 10, 16), ('cracked_clapper', 1, 2), ('belfry_fluff', 5, 9), ('minecraft:bell', 1, 2), ('minecraft:gold_ingot', 10, 18), ('minecraft:diamond', 3, 7), ('minecraft:emerald', 4, 9)],
    [shaped('bat_out_of_bell', [' BB', ' CB', 'S  '], B='bell_bronze', C='cracked_clapper', S='minecraft:stick'),
     shapeless('hush_puppy', 'cracked_clapper', 'minecraft:wheat', 'minecraft:wheat', 'belfry_fluff', count=4),
     shaped('minecraft:bell', ['BBB', 'BCB', 'B B'], B='bell_bronze', C='cracked_clapper')],
    {'dingbat_bell': ('Chapel Bell', M.bellpost)}, {'bell_bronze': ['bell_bronze']})

# ---------------------------------------------------------------- Gustav
GUST = ramp('5c6068 828890 a8aeb4 ccd2d4 e8ecec ffffff'); DUST = ramp('3a3430 5a5248 7e7464 a49a86 c8c0ac e6e0d2'); BREEZE = ramp('1a5a78 2a90b4 58c8e8 b0ecfc ffffff'); FELT = ramp('08080c 121218 1e1e28 2e2e3c 444456 66667c'); SILK = ramp('3c0c14 641420 94242c c44440 ec8068')
def swirl(a, x, y, r0, r1, turns, w0, w1, tones, flat=1., start=0., t=0.):
    n = int(20 * turns); q = [(x + (r0 + (r1 - r0) * k / n) * math.cos(start + k * 6.283 / 20), y + flat * (r0 + (r1 - r0) * k / n) * math.sin(start + k * 6.283 / 20)) for k in range(n + 1)]; a.limb(q, [w0 + (w1 - w0) * k / n for k in range(n + 1)], tones, t=t); return a
def hat(a, x, y, s):
    a.ball(x, y + 5 * s, 10 * s, 3 * s, FELT); a.poly([(x - 6.4 * s, y + 4.4 * s), (x - 6 * s, y - 3 * s), (x - 3 * s, y - 6 * s), (x + 3 * s, y - 6 * s), (x + 6 * s, y - 3 * s), (x + 6.4 * s, y + 4.4 * s)], FELT, bulge=4 * s, contrast=4.6, t=.2); a.limb([(x - 6 * s, y + 2.4 * s), (x + 6 * s, y + 2.4 * s)], 2.4 * s, SILK, t=.3); return a
def stormeye():
    a = Icon(); swirl(a, 16, 16, 14, 6, 1.6, 2, 5, GUST, .9); swirl(a, 16, 16, 13, 7, .8, 1, 3, DUST, .9, 2.4, -.2); a.ball(16, 16, 6.4, 6, MARB, t=.8); a.ball(16, 16, 4, 4, BREEZE, t=.2, edge=0); a.ball(16, 16, 1.8, 1.9, EBON, t=-.6, edge=0); return a.dots([(17, 14), (18, 14)], MARB, 5)
def chair():
    a = Icon(); a.limb([(3, 29), (12, 20)], 2.6, WOOD); a.limb([(7.6, 31), (15, 23)], 2.4, WOOD, t=-.3); a.poly([(9, 18), (15, 13), (22, 19), (15, 25)], SILK, bulge=2, contrast=4); a.limb([(9, 19), (15, 25.4), (22.4, 19)], 1.8, WOOD, t=-.1)
    a.limb([(14, 13), (25, 2)], 2.6, WOOD, t=.3); a.limb([(22, 20), (31, 9)], 2.6, WOOD); [a.limb([(17 + 3.4 * k, 10.6 - 3.4 * k), (24 + 2.9 * k, 17 - 3.5 * k)], 2, WOOD, t=.1 + .2 * k) for k in range(3)]; a.ball(25.4, 2, 1.8, 1.8, GOLD, t=.4); return a.ball(30.8, 9, 1.8, 1.8, GOLD, t=.2)
def secondwind():
    a = Icon(); a.poly([(9, 30), (6, 24), (8, 16), (12, 12), (12, 7), (20, 7), (20, 12), (24, 16), (26, 24), (23, 30)], BREEZE, bulge=5, t=-.1); swirl(a, 16, 22, 1, 7, 1.7, 1.6, 2.4, GUST, .8, 1, .6); a.poly([(11, 3), (21, 3), (20.4, 8), (11.6, 8)], WOOD, bulge=2); a.limb([(20, 2), (26, 1), (28, 4), (25, 5)], [2, 1], GUST, t=.5); return a
def bgust():
    a = Icon(); a.poly([(12, 30), (4, 26), (3, 17), (10, 11), (10, 6), (22, 6), (22, 11), (29, 17), (28, 26), (20, 30)], GUST, bulge=6, t=-.5); [a.limb([(16 - r, y), (16, y + 2), (16 + r, y)], [1.4, 2.6], tone_, t=.5, edge=0) for r, y, tone_ in ((8, 14.6, MARB), (7, 18, DUST), (5.4, 21.4, MARB), (3, 24.6, DUST))]; a.poly([(10, 2), (22, 2), (21, 7), (11, 7)], WOOD, bulge=2, t=.2); return a.limb([(9, 9), (23, 9)], 1.5, GOLD, t=.4)
def sbhat():
    a = Icon(); hat(a, 16, 15, 1.35); a.poly([(25, 15), (31, 17), (29, 20), (25, 18.6)], DUST, bulge=1, t=.4); a.dots([(10, 11), (11, 12), (12, 11), (11, 10)], DUST, 3); return a
def ribbon():
    a = Icon(); a.limb([(3, 24), (8, 15), (14, 19), (19, 25), (25, 17), (22, 9), (29, 3)], [3, 5, 5, 5, 5, 4, 2], GUST); a.limb([(4, 27), (9, 19), (14, 23), (20, 28)], [1, 2], DUST, t=.2); swirl(a, 8, 7, 1, 4.4, 1.2, 1, 1.8, BREEZE, t=.5); return a

G.boss('gustav', 'Gustav', M.gustav, {
    'eye_of_the_storm': ('Eye of the Storm', stormeye(), ''), 'the_chairman': ('The Chairman', chair(), 'swords'), 'second_wind': ('Second Wind', secondwind(), ''),
    'bottled_gust': ('Bottled Gust', bgust(), ''), 'second_best_hat': ('Second-Best Hat', sbhat(), 'trophy'), 'wind_ribbon': ('Wind Ribbon', ribbon(), '')},
    [('eye_of_the_storm', 1, 1), ('the_chairman', 1, 1, .15), ('bottled_gust', 10, 16), ('second_best_hat', 1, 2), ('wind_ribbon', 5, 9), ('minecraft:wind_charge', 8, 16), ('minecraft:breeze_rod', 2, 4), ('minecraft:diamond', 4, 8), ('minecraft:emerald', 5, 10)],
    [shaped('the_chairman', ['GPG', 'GHG', 'S S'], G='bottled_gust', H='second_best_hat', P='minecraft:red_wool', S='minecraft:stick'),
     shapeless('second_wind', 'second_best_hat', 'wind_ribbon', 'wind_ribbon', 'minecraft:glass_bottle', count=4),
     shapeless('minecraft:wind_charge', 'bottled_gust', count=6)],
    repairs={'bottled_gust': ['bottled_gust']})

# ---------------------------------------------------------------- Wrap Star
LINEN = ramp('5c4a30 86704c ae966c d0ba90 eadab6 fcf4de'); LAPIS = ramp('08143a 102462 1c3c94 3062c4 5c92e4 a4c8fc'); TURQ = ramp('0a5c60 129a98 3cdcc8 a0fce8 f0fffa'); RUBY = ramp('4c0810 8c141c cc3030 f47058 ffc4b0')
def mike(a, x, y, s, t=0.):
    a.ball(x, y, 5.4 * s, 5.4 * s, GOLD, t=t); [a.limb([(x - 4.6 * s, y + d * s), (x + 4.6 * s, y + d * s)], .9, EBON, edge=0) for d in (-2, .4)]; return a
def song():
    a = Icon(); a.limb([(5, 29), (14, 19)], [4, 5], LAPIS); a.limb([(12, 18), (17, 23)], 3, GOLD, t=.3); mike(a, 20, 12, 1.25, .1); a.limb([(4, 27), (1, 20), (7, 14), (4, 7), (10, 3)], [3, 2.2], LINEN, t=.2); a.limb([(27, 22), (31, 27)], 2.2, LINEN); a.limb([(28, 21), (28, 29)], 1.2, TURQ, edge=0); return spark(a, 28, 5, 4, LAMP)
def micdrop():
    a = Icon(); a.limb([(3, 29), (17, 15)], 3.4, LAPIS); [a.limb([(5 + 4 * k, 23.4 - 4 * k), (8.6 + 4 * k, 27 - 4 * k)], 1.6, GOLD, t=.3) for k in range(3)]; a.limb([(14, 13), (19, 18)], 3, GOLD, t=.4); mike(a, 23, 9, 1.35); a.limb([(2, 30), (6, 31), (10, 28), (13, 31)], [2, 1.4], LINEN); return a
def gwrap():
    a = Icon(); a.poly([(5, 12), (27, 12), (26, 30), (6, 30)], LINEN, bulge=3, contrast=4.2); [a.limb([(5, y), (27, y + d)], 1.1, LINEN, t=-1, edge=0) for y, d in ((17, 2), (23, -2), (27, 1))]; a.limb([(16, 12), (16, 30)], 3.4, GOLD, t=.2); a.poly([(3, 9), (29, 9), (29, 14), (3, 14)], LINEN, bulge=2, t=.4); a.limb([(16, 9), (16, 14)], 3.4, GOLD, t=.5)
    for m in (-1, 1): a.limb([(16, 9), (16 + m * 6, 2.6), (16 + m * 9, 6), (16, 9)], 2.2, GOLD, t=.3)
    return a.ball(16, 9, 2.4, 2.2, RUBY, t=.3)
def rlinen():
    a = Icon(); a.ball(17, 15, 11, 10.4, LINEN, t=-.1); [a.limb([(7 + k, 9 + 4 * k), (16, 7.6 + 4.4 * k), (27 - k, 10 + 4 * k)], 1.1, LINEN, t=-1.1, edge=0) for k in range(4)]; a.ball(17, 14, 3.4, 3, LINEN, t=-1.6, edge=0); a.ball(17, 14, 1.6, 1.4, TURQ, edge=0); return a.limb([(8, 20), (4, 24), (8, 27), (4, 31)], [5, 3], LINEN, t=.3)
def record():
    a = Icon(); a.ball(16, 16, 14, 14, GOLD, t=.1); [a.limb([(16 + r * math.cos(k * .3), 16 + r * math.sin(k * .3)) for k in range(22)], .7, GOLD, t=-1.1, edge=0) for r in (11.4, 9)]; a.ball(16, 16, 5.6, 5.6, LAPIS, t=.1); a.ball(16, 16, 1.5, 1.5, EBON, t=-1, edge=0); a.limb([(6, 8), (10, 5)], 1.4, GOLD, t=1.4, edge=0); return spark(a, 25, 7, 4, LAMP)
def tdust():
    a = Icon(); a.poly([(2, 28), (9, 20), (14, 14), (19, 17), (25, 22), (30, 28), (16, 31)], ramp('6a4c24 94703c bc985a dcbc80 f4e0b0'), bulge=6, contrast=4.4, grain=1.3); [spark(a, x, y, r, LAMP) for x, y, r in ((8, 10, 4), (22, 7, 5), (27, 16, 3))]; return a.limb([(18, 24), (24, 26)], 1.5, TURQ, t=.3)
G.boss('wrapstar', 'Wrap Star', M.wrapstar, {
    'one_more_song': ('One More Song', song(), ''), 'mic_drop': ('Mic Drop', micdrop(), 'swords'), 'gift_wrap': ('Gift Wrap', gwrap(), ''),
    'royal_linen': ('Royal Linen', rlinen(), ''), 'golden_record': ('Golden Record', record(), 'trophy'), 'tour_dust': ('Tour Dust', tdust(), '')},
    [('one_more_song', 1, 1), ('mic_drop', 1, 1, .15), ('royal_linen', 10, 16), ('golden_record', 1, 2), ('tour_dust', 5, 9), ('minecraft:gold_ingot', 14, 24), ('minecraft:lapis_lazuli', 10, 20), ('minecraft:diamond', 5, 9), ('minecraft:emerald', 5, 10)],
    [shaped('mic_drop', [' RG', ' LR', 'B  '], R='royal_linen', G='golden_record', L='minecraft:lapis_block', B='minecraft:blaze_rod'),
     shapeless('gift_wrap', 'golden_record', 'royal_linen', 'tour_dust', 'tour_dust', count=4),
     shaped('minecraft:jukebox', ['PPP', 'PGP', 'PPP'], P='#minecraft:planks', G='golden_record')],
    repairs={'royal_linen': ['royal_linen']})

# ---------------------------------------------------------------- Vincent van Gecko
RED, BLU, YEL = (M.PAINT[k] for k in ('red', 'blue', 'yellow')); SKIN = ramp('1c3420 2e5430 487c44 6ca45c 98c880 cce8b0'); STRAW = ramp('6a4410 9c6c1c cc9c34 ecc860 fcec9c'); CANV = ramp('a8a08c ccc4b0 e8e2d0 f8f4e8 ffffff')
def mstroke():
    a = Icon(); a.limb([(3, 25), (11, 18), (20, 20), (30, 12)], [5, 7], RED); a.limb([(3, 30), (12, 23.6), (21, 25), (30, 18)], [3, 5], YEL, t=.1); a.limb([(4, 19), (12, 12.6), (20, 14), (29, 6)], [3, 5], BLU, t=.1); a.limb([(9, 10), (2, 2)], 2.6, WOOD, t=.3); a.limb([(12, 13), (9, 10)], 4, GOLD); return a.limb([(17, 18), (12, 13)], [3, 5], CANV, t=.1)
def bdeath():
    a = Icon(); a.limb([(2, 30), (18, 14)], 2.8, WOOD, t=.2); a.limb([(16, 12), (20, 16)], 5, GOLD); a.poly([(17, 11), (22, 4), (30, 1), (29, 9), (22, 16)], CANV, bulge=4); a.poly([(21, 6), (24, 3), (30, 1), (29, 7), (25, 11)], RED, bulge=3, t=.1); a.limb([(27, 9), (28, 14)], [2.4, 1.4], RED); a.ball(28, 17, 1.4, 1.7, RED); a.limb([(6, 22), (10, 26)], 1.8, BLU, t=.3); return a.limb([(9, 19), (13, 23)], 1.8, YEL, t=.2)
def thinner():
    a = Icon(); a.poly([(8, 12), (24, 12), (26, 29), (6, 29)], ramp('3c4048 606872 8c949e b8c0c8 e4e8ec'), bulge=5, contrast=4.4); a.poly([(12, 5), (20, 5), (21, 12), (11, 12)], ramp('3c4048 606872 8c949e b8c0c8 e4e8ec'), bulge=2, t=.2); a.limb([(12, 4), (20, 4)], 3, RED); a.poly([(7.4, 16), (24.6, 16), (25.4, 25), (6.6, 25)], CANV, bulge=1); [a.limb([(x, 18), (x, 23)], 3, c, edge=0) for x, c in ((11, RED), (16, BLU), (21, YEL))]; return a.limb([(23, 12), (28, 8), (27, 3)], 1.2, EBON, t=.6)
def gskin():
    a = Icon(); a.poly([(4, 8), (11, 5), (16, 8), (22, 4), (28, 9), (26, 17), (29, 25), (21, 27), (15, 30), (9, 26), (3, 24), (6, 16)], SKIN, bulge=4, contrast=4.4, grain=.8); [a.ball(x, y, r, r * .9, c, t=.1, edge=0) for x, y, r, c in ((11, 12, 2.6, RED), (20, 12, 2.2, YEL), (15, 20, 2.8, BLU), (22, 21, 2, RED), (9, 21, 1.8, YEL))]; return a
def unsold():
    a = Icon(); a.poly([(3, 3), (29, 3), (29, 29), (3, 29)], GOLD, bulge=2, contrast=4); a.poly([(6, 6), (26, 6), (26, 26), (6, 26)], BLU, bulge=1, t=-.4); a.poly([(6, 20), (26, 19), (26, 26), (6, 26)], STRAW, bulge=1, t=-.3, edge=0)
    a.poly([(13, 17), (19, 17), (20, 24), (12, 24)], LAPIS, bulge=2, t=.3)
    for x, y in ((11, 12), (20, 11), (16, 15)): [a.limb([(x, y), (x + 3.4 * math.cos(g * 1.05), y + 3.4 * math.sin(g * 1.05))], 1.7, YEL, edge=0) for g in range(6)]; a.ball(x, y, 1.7, 1.7, WOOD, t=-.2, edge=0)
    return a
def wpaint():
    a = Icon(); a.poly([(3, 19), (7, 11), (15, 13), (21, 8), (29, 14), (27, 22), (30, 27), (19, 29), (8, 30)], BLU, bulge=5, contrast=4.2); a.ball(13, 20, 5.4, 4.4, RED, t=.1, edge=0); a.ball(22, 17, 4, 3.4, YEL, t=.1, edge=0); a.ball(9, 5, 2.2, 2.4, RED); a.ball(25, 4, 1.7, 1.8, YEL); return a.ball(16, 7, 1.4, 1.5, BLU)
G.boss('vangecko', 'Vincent van Gecko', M.gecko, {
    'masterstroke': ('Masterstroke', mstroke(), ''), 'brush_with_death': ('Brush with Death', bdeath(), 'swords'), 'paint_thinner': ('Paint Thinner', thinner(), ''),
    'gecko_skin': ('Gecko Skin', gskin(), ''), 'unsold_painting': ('Unsold Painting', unsold(), 'trophy'), 'wet_paint': ('Wet Paint', wpaint(), '')},
    [('masterstroke', 1, 1), ('brush_with_death', 1, 1, .15), ('gecko_skin', 10, 16), ('unsold_painting', 1, 2), ('wet_paint', 5, 9), ('minecraft:painting', 2, 5), ('minecraft:gold_ingot', 8, 16), ('minecraft:diamond', 5, 9), ('minecraft:emerald', 8, 16)],
    [shaped('brush_with_death', [' WG', ' UW', 'S  '], W='wet_paint', G='gecko_skin', U='unsold_painting', S='minecraft:blaze_rod'),
     shapeless('paint_thinner', 'unsold_painting', 'wet_paint', 'wet_paint', 'minecraft:glass_bottle', count=4),
     shapeless('minecraft:painting', 'wet_paint', 'minecraft:stick', 'minecraft:paper', count=4)],
    {f'vangecko_{c}': (f'{c.title()} Paint', M.paintpot(c)) for c in M.PAINT}, {'gecko_skin': ['gecko_skin']})

# ---------------------------------------------------------------- Ursa Minor Inconvenience
NIGHT = ramp('0a0c24 121638 1e2454 303a78 4a58a0 7486c8'); STAR = ramp('c88c20 f0c040 ffe888 fffbd8 ffffff'); CAP = ramp('3c1c50 5e2c74 8844a0 b468c4 dc9ce0 f8d4f8'); SNOW = ramp('8c8cb0 b4b4d0 dcdcec f8f8ff ffffff')
def star(a, x, y, r, t=0.): return a.poly([(x + (r if k % 2 == 0 else r * .46) * math.sin(k * math.pi / 5), y - (r if k % 2 == 0 else r * .46) * math.cos(k * math.pi / 5)) for k in range(10)], STAR, bulge=r * .5, contrast=3.6, t=t)
def wishes():
    a = Icon(); [a.limb([(x - d, y - d), (x, y)], [1, w], c, t=.2) for x, y, d, w, c in ((18, 18, 16, 6, NIGHT), (19, 17, 11, 3, CAP), (17, 19, 12, 3, LAPIS))]; star(a, 20, 20, 11.4, .1); [spark(a, x, y, r, LAMP) for x, y, r in ((27, 6, 4), (6, 26, 4))]; return a
def necess():
    a = Icon(); a.limb([(3, 29), (15, 17)], 3, WOOD); a.limb([(4, 25), (7, 28)], 2, CAP); a.ball(19, 13, 7.4, 7, NIGHT, t=.3); [a.limb([(19 + x, 9 + y), (23 + x * 1.2, 4 + y), (30 + x * .2, 4 + y * 1.7)], [4, 1], SNOW, t=.2) for x, y in ((-5, -2), (-1, 2), (2, 7))]; [a.ball(x, y, 1, 1, STAR, edge=0) for x, y in ((16, 13), (20, 16), (18, 10))]; return a
def cookie():
    a = Icon(); D = ramp('6a3c10 9c6424 cc9040 ecbc68 fce4a4'); a.poly([(16 + (14 if k % 2 == 0 else 8) * math.sin(k * math.pi / 5), 17 - (14 if k % 2 == 0 else 8) * math.cos(k * math.pi / 5)) for k in range(10)], D, bulge=6, contrast=4.2); a.poly([(16 + (9.6 if k % 2 == 0 else 6) * math.sin(k * math.pi / 5), 16.6 - (9.6 if k % 2 == 0 else 6) * math.cos(k * math.pi / 5)) for k in range(10)], SNOW, bulge=3, t=.1, edge=0); [a.ball(x, y, 1, 1, c, edge=0) for x, y, c in ((16, 11, RED), (12, 17, BLU), (20, 16, YEL), (16, 21, CAP))]; return a
def npelt():
    a = Icon(); a.poly([(5, 5), (12, 8), (20, 8), (27, 5), (26, 12), (30, 17), (25, 20), (27, 29), (20, 26), (16, 30), (12, 26), (5, 29), (7, 20), (2, 17), (6, 12)], NIGHT, bulge=4, contrast=4.4, grain=1); pts = ((10, 12), (15, 14), (20, 12), (22, 18), (16, 21), (11, 19)); [a.limb([p, q], .9, LAPIS, t=1.4, edge=0) for p, q in zip(pts, pts[1:])]; [a.ball(x, y, 1.4, 1.4, STAR, t=.2, edge=0) for x, y in pts]; return a
def ncap():
    a = Icon(); a.poly([(5, 24), (8, 13), (15, 5), (23, 4), (29, 10), (28, 18), (24, 12), (22, 15), (24, 24)], CAP, bulge=5, contrast=4.4); [a.limb([(7.4 + 2.6 * k, 19 - 5 * k), (23 - .6 * k, 19 - 4.4 * k)], 2.2, SNOW, edge=0, t=-.1) for k in range(2)]; a.limb([(4, 26), (25, 26)], 5.4, SNOW); return star(a, 27.4, 21, 4.8, .2)
def sstars():
    a = Icon(); star(a, 11, 20, 8.4); star(a, 22, 11, 6.6, .2); star(a, 24, 24, 4.6); spark(a, 9, 6, 4, LAMP); return a
G.boss('ursa', 'Ursa Minor Inconvenience', M.ursa, {
    'when_you_wish': ('When You Wish', wishes(), ''), 'bear_necessities': ('Bear Necessities', necess(), 'swords'), 'star_cookie': ('Star Cookie', cookie(), ''),
    'night_pelt': ('Night Pelt', npelt(), ''), 'lost_nightcap': ('Lost Nightcap', ncap(), 'trophy'), 'sprinkled_stars': ('Sprinkled Stars', sstars(), '')},
    [('when_you_wish', 1, 1), ('bear_necessities', 1, 1, .15), ('night_pelt', 10, 16), ('lost_nightcap', 1, 2), ('sprinkled_stars', 5, 9), ('minecraft:end_rod', 6, 12), ('minecraft:amethyst_shard', 8, 16), ('minecraft:diamond', 6, 10), ('minecraft:netherite_scrap', 1, 2), ('minecraft:emerald', 6, 12)],
    [shaped('bear_necessities', ['SNS', ' CN', 'B  '], S='sprinkled_stars', N='night_pelt', C='lost_nightcap', B='minecraft:blaze_rod'),
     shapeless('star_cookie', 'lost_nightcap', 'sprinkled_stars', 'minecraft:cookie', 'minecraft:cookie', 'minecraft:cookie', 'minecraft:cookie', count=4),
     shapeless('minecraft:end_rod', 'sprinkled_stars', 'minecraft:glowstone_dust', count=4)],
    repairs={'night_pelt': ['night_pelt']})

# ---------------------------------------------------------------- Paige Turner
COVER = ramp('300810 541018 7c1c22 a43430 c45848 e49478'); PAGE = ramp('8c7448 b89c68 d8c08c ecdcb0 f8efd0 fffbec'); INK = ramp('1c1418 302430 4c3c48 6c5a62'); RIB = ramp('1c1440 30246c 4c3c9c 7460c4 a898e4 dcd0fc'); QUILL = ramp('2c3450 4c5c84 7c90b8 b0c0dc e0e8f8')
def lines(a, x, y, w, n, gap=3): return [a.limb([(x, y + gap * k), (x + w - (k % 2) * 2 - (k == n - 1) * 3, y + gap * k)], .9, INK, edge=0) for k in range(n)]
def twist_i():
    a = Icon(); a.poly([(2, 25), (2, 9), (15, 12), (16, 29)], COVER, bulge=2); a.poly([(30, 25), (30, 9), (17, 12), (16, 29)], COVER, bulge=2, t=.3); a.poly([(3.6, 23), (3.6, 7), (15.6, 10), (15.6, 26.6)], PAGE, bulge=3, t=-.1); a.poly([(28.4, 23), (28.4, 7), (16.4, 10), (16.4, 26.6)], PAGE, bulge=3, t=.1); lines(a, 6, 13, 8, 3)
    a.limb([(20, 21), (26, 17), (21, 11), (13, 7), (19, 2), (26, 4)], [3.4, 2.6], RIB, t=.3); a.poly([(24, .6), (30.6, 4.6), (23.4, 8.4)], RIB, bulge=1.5, t=.5); return a
def pcut():
    a = Icon(); a.limb([(3, 29), (10, 22)], 3.4, COVER); a.limb([(6.4, 17.6), (14.4, 25.6)], 3, GOLD); a.poly([(9, 20), (20, 3), (31, 1), (28.6, 12), (12, 23)], PAGE, bulge=2, contrast=4, t=.1); a.poly([(31, 1), (25, 2.2), (28.9, 8)], PAGE, bulge=1, t=-1.2, edge=0); [a.limb([(13 + 3.2 * k, 16 - 3.8 * k), (17 + 3 * k, 18.6 - 3.4 * k)], .9, INK, edge=0) for k in range(4)]; a.ball(3.6, 28.6, 2, 2, GOLD); return a.dots([(27, 13), (27, 15)], RED, 3)
def spoiler():
    a = Icon(); a.ball(16, 16, 14, 14, COVER, contrast=4); a.ball(16, 16, 11, 11, PAGE, bulge=3, edge=0); a.limb([(16, 8), (16, 17.6)], 3.6, RED, t=.2); a.ball(16, 22.6, 2.2, 2.2, RED, t=.3); [spark(a, x, y, 4, LAMP) for x, y in ((27, 5), (5, 27))]; return a
def wbind():
    a = Icon(); a.poly([(5, 27), (7, 5), (24, 3), (28, 8), (26, 28), (10, 30)], COVER, bulge=5, contrast=4.4, grain=lambda i, j: -.9 if (i + (j // 4 % 2) * 3) % 6 == 0 or j % 4 == 0 else .2); [a.poly([(x, y), (x + 5 * m, y), (x, y + 5 * n)], GOLD, bulge=1.4, t=.2) for x, y, m, n in ((7.4, 5.4, 1, 1), (26.4, 27.4, -1, -1))]; a.poly([(16, 10), (22, 16.6), (15.6, 23), (10, 16.4)], GOLD, bulge=1.5); return a.poly([(16, 13), (19.4, 16.6), (15.6, 20), (12.6, 16.4)], COVER, bulge=1, t=.4, edge=0)
def cliff_i():
    a = Icon(); a.poly([(5, 3), (26, 4), (27, 16), (23, 19), (21, 16), (17, 21), (14, 17), (11, 23), (8, 18), (5, 21)], PAGE, bulge=2, contrast=4); lines(a, 8, 7, 16, 3); [a.limb([(12 + 3.6 * k, 15), (12.4 + 3.6 * k, 15)], 1.8, INK, edge=0) for k in range(3)]; a.limb([(20, 17), (20, 29)], 1.6, RIB); a.ball(20, 29, 2.8, 2, GOLD); return a.limb([(17, 24), (23, 24)], 1.8, RIB, t=.3)
def dogear():
    a = Icon(); a.poly([(5, 29), (6, 4), (19, 4), (27, 12), (26, 29)], PAGE, bulge=3, contrast=4); lines(a, 9, 14, 14, 5); a.poly([(19, 4), (27, 12), (18, 13.4)], PAGE, bulge=1.5, t=-1.4); a.poly([(9, 8), (15, 8), (15, 11), (9, 11)], COVER, bulge=1, edge=0); return a
G.boss('paige', 'Paige Turner', M.paige, {
    'plot_twist': ('Plot Twist', twist_i(), ''), 'paper_cut': ('Paper Cut', pcut(), 'swords'), 'spoiler_alert': ('Spoiler Alert', spoiler(), ''),
    'wyrm_binding': ('Wyrm Binding', wbind(), ''), 'cliffhanger': ('Cliffhanger', cliff_i(), 'trophy'), 'dog_ear': ('Dog Ear', dogear(), '')},
    [('plot_twist', 1, 1), ('paper_cut', 1, 1, .15), ('wyrm_binding', 10, 16), ('cliffhanger', 1, 2), ('dog_ear', 6, 10), ('minecraft:book', 8, 16), ('minecraft:experience_bottle', 10, 20), ('minecraft:diamond', 6, 11), ('minecraft:netherite_scrap', 1, 2), ('minecraft:lapis_lazuli', 12, 24)],
    [shaped('paper_cut', [' DD', 'WCD', 'SW '], D='dog_ear', W='wyrm_binding', C='cliffhanger', S='minecraft:blaze_rod'),
     shapeless('spoiler_alert', 'cliffhanger', 'dog_ear', 'dog_ear', 'minecraft:ink_sac', count=4),
     shapeless('minecraft:bookshelf', 'dog_ear', 'dog_ear', 'minecraft:oak_planks', 'minecraft:oak_planks', count=2)],
    {'paige_page': ('Page', M.page)}, {'wyrm_binding': ['wyrm_binding']})

# ---------------------------------------------------------------- Mary O'Nette
LIMB = ramp('6c4428 94643c bc8c5c dcb484 f0d4ac fcecd0'); PINK = ramp('5c2040 8c3860 bc5c84 e08cac f8c4d4'); GOWN = ramp('1c1430 30204c 4c346c 6c5090 947cb4 c4b0d8'); THREAD = ramp('a890a0 d4c0cc f4e8f0 ffffff'); LACE = ramp('9c98a4 c4c0c8 e4e0e4 f8f4f4 ffffff')
def mword():
    a = Icon(); [a.limb([(x, 1), (x, 12)], 1, THREAD, edge=0) for x in (9, 23)]; a.poly([(3, 9), (29, 9), (29, 23), (17, 23), (12, 30), (12, 23), (3, 23)], LACE, bulge=3, t=-.1); a.poly([(5, 11), (27, 11), (27, 21), (5, 21)], PINK, bulge=1.6, t=-.2, edge=0)
    a.ball(11, 15, 3.4, 3.2, LACE, t=.4, edge=0); a.ball(16.4, 15, 3.4, 3.2, LACE, t=.4, edge=0); a.poly([(7.8, 15.6), (19.6, 15.6), (13.7, 21)], LACE, bulge=1, t=.3, edge=0); a.limb([(23.4, 13), (23.4, 16.4)], 2, LACE, t=.4, edge=0); a.ball(23.4, 19.4, 1.2, 1.2, LACE, t=.4, edge=0); return a
def sthe():
    a = Icon(); a.limb([(3, 29), (22, 10)], 3, LIMB); a.limb([(13, 4), (28, 19)], 3.4, LIMB, t=.2); [a.poly([(x, y), (x + 5.4, y - 3.4), (x + 2.4, y + 3)], IRON, bulge=1, t=.6) for x, y in ((14, 4), (27, 18))]; a.ball(21, 11, 3.2, 3.2, BRASS, t=.2); [a.limb([p, q], .9, THREAD, t=.3, edge=0) for p, q in (((14, 5), (8, 22)), ((26, 18), (10, 24)), ((14, 5), (26, 18)))]; a.limb([(5, 25), (8.4, 28.4)], 2.4, PINK); return a
def pstr():
    a = Icon(); a.limb([(4, 7), (28, 5)], 3.4, LIMB, t=.1); a.limb([(13, 2), (19, 10)], 3, LIMB, t=.3); a.ball(16, 6, 2.2, 2.2, BRASS, t=.4); [a.limb([(x, 7), (x2, y)], 1, THREAD, edge=0) for x, x2, y in ((5, 8, 24), (16, 16, 27), (27, 24, 23))]; [a.ball(x, y, 2.4, 2.4, PINK, t=.2) for x, y in ((8, 25), (16, 28), (24, 24))]; return a
def plimb():
    a = Icon(); a.limb([(6, 27), (14, 17)], [5.4, 4.4], LIMB, t=.1); a.ball(15.6, 15.4, 3.6, 3.6, BRASS, t=.1); a.limb([(17.6, 13.6), (24, 8)], [4.4, 5], LIMB, t=.3); [a.limb([(24.6, 8), (x, y)], 1.9, LIMB, t=.5) for x, y in ((25, 2), (29, 4), (30, 8))]; a.limb([(24, 9.6), (21, 5)], 1.8, LIMB, t=.3); a.ball(5.4, 27.6, 3, 3, BRASS); return a
def psmile():
    a = Icon(); a.poly([(4, 10), (8, 5), (24, 5), (28, 10), (27, 21), (20, 28), (12, 28), (5, 21)], LACE, bulge=6, contrast=4, t=-.1); [a.ball(x, 12, 2.6, 2.8, LAPIS, t=.3) for x in (10.6, 21.4)]; [a.ball(x, 18, 2.6, 1.8, PINK, t=.5, edge=0) for x in (7.8, 24.2)]; a.poly([(9.6, 19), (16, 21), (22.4, 19), (19, 25), (13, 25)], RED, bulge=2, t=.1); a.limb([(12, 20.8), (16, 22), (20, 20.8)], 1.3, LACE, t=.5, edge=0); return a
def lthread():
    a = Icon(); a.ball(14, 5.6, 8, 3, LIMB); a.poly([(8, 7), (20, 7), (19, 24), (9, 24)], PINK, bulge=4, grain=lambda i, j: -1 if j % 3 == 0 else .3); a.ball(14, 25.6, 8, 3, LIMB, t=.1); a.limb([(19, 18), (24, 20), (22, 25), (27, 27), (29, 22), (26, 18)], 1.5, PINK, t=.4); return a
G.boss('mary', "Mary O'Nette", M.mary, {
    'the_magic_word': ('The Magic Word', mword(), ''), 'string_theory': ('String Theory', sthe(), 'swords'), 'pulling_strings': ('Pulling Strings', pstr(), ''),
    'polished_limb': ('Polished Limb', plimb(), ''), 'painted_smile': ('Painted Smile', psmile(), 'trophy'), 'loose_thread': ('Loose Thread', lthread(), '')},
    [('the_magic_word', 1, 1), ('string_theory', 1, 1, .15), ('polished_limb', 11, 17), ('painted_smile', 1, 2), ('loose_thread', 6, 10), ('minecraft:emerald', 16, 28), ('minecraft:gold_ingot', 10, 20), ('minecraft:diamond', 7, 12), ('minecraft:netherite_scrap', 1, 2), ('minecraft:string', 16, 32)],
    [shaped('string_theory', ['PTP', ' ST', 'B  '], P='polished_limb', T='loose_thread', S='painted_smile', B='minecraft:blaze_rod'),
     shapeless('pulling_strings', 'painted_smile', 'loose_thread', 'loose_thread', 'minecraft:stick', count=4),
     shaped('minecraft:fishing_rod', ['  S', ' ST', 'S T'], S='minecraft:stick', T='loose_thread')],
    repairs={'polished_limb': ['polished_limb']})

# ---------------------------------------------------------------- Hare Apparent
MOONL = ramp('7c84ac a8b0d0 ccd4ea ecf0fc ffffff'); CRAT = ramp('6c74a0 8890b8 a4acd0 bcc4e0'); HFUR = ramp('4c5478 747ca4 a0a8cc c8d0e8 e8ecfa ffffff'); MALLET = ramp('4c2c18 744828 a06c40 c89860 e8c48c'); RICE = ramp('b8b0a8 dcd4cc f4f0e8 ffffff'); CROWN = ramp('7c5808 b08414 dcb030 f8d860 fff4a8'); EARP = ramp('7c4868 ac6c90 d898b4 f4c4d4')
def omoon():
    a = Icon(); a.ball(17, 20, 10.6, 10.6, MOONL, contrast=4.2); [a.ball(x, y, r, r, CRAT, edge=0) for x, y, r in ((13, 17, 2.6), (20, 23, 3), (22, 15, 1.7), (13, 25, 1.6))]; a.limb([(2, 21), (5, 9), (14, 4), (24, 5)], [1, 3], LAPIS, t=.4); a.poly([(22, .6), (30.4, 7), (21, 10.4)], LAPIS, bulge=1.6, t=.6); return spark(a, 28, 27, 4, LAMP)
def mmash():
    a = Icon(); a.limb([(3, 29), (20, 12)], 3.4, MALLET, t=-.3); a.limb([(13, 5), (27, 19)], 10.4, MALLET, contrast=4, t=.2); [a.limb([(x + 4, y - 4), (x - 4, y + 4)], 2.2, GOLD) for x, y in ((15.6, 7.6), (24.4, 16.4))]; a.ball(27.6, 19.6, 4, 4, RICE, turn=45); a.limb([(28, 22), (27.6, 28)], [2.6, 1.6], RICE); a.limb([(5, 25), (8, 28)], 2.2, RED); return a
def mcake():
    a = Icon(); a.ball(16, 18, 13.4, 11, BREAD, contrast=4.4); [a.ball(16 + 11.6 * math.sin(k * TAU / 10), 18 - 9.4 * math.cos(k * TAU / 10), 2.6, 2.4, BREAD, t=.3, edge=0) for k in range(10)]; a.ball(16, 17, 8, 6.6, MOONL, bulge=3, t=-.1, edge=0); a.ball(16, 19, 3.4, 2.8, CRAT, t=-.2, edge=0); [a.limb([(x, 17), (x2, 12)], 1.6, CRAT, t=-.2, edge=0) for x, x2 in ((15, 13.6), (17, 18.4))]; return a
def mfur():
    a = Icon(); a.poly([(4, 8), (11, 4), (16, 8), (21, 4), (28, 8), (26, 16), (29, 25), (21, 27), (16, 30), (11, 27), (3, 25), (6, 16)], HFUR, bulge=6, contrast=4.4, grain=1.1); a.poly([(11, 12), (21, 12), (19, 23), (13, 23)], RICE, bulge=3, grain=.8, edge=0); return spark(a, 25, 6, 3, LAMP)
def pcrown():
    a = Icon(); a.poly([(3, 25), (4, 8), (10, 15), (16, 4), (22, 15), (28, 8), (29, 25)], CROWN, bulge=3, contrast=4.2); a.limb([(4, 25), (28, 25)], 3.6, CROWN, t=-.6); [a.poly([(x, y - 2.4), (x + 2.2, y), (x, y + 2.4), (x - 2.2, y)], c, bulge=1, t=.3, edge=0) for x, y, c in ((16, 16, RED), (8, 19, LAPIS), (24, 19, LAPIS))]; a.limb([(23, 9.6), (24, 15)], 1, CROWN, t=-1.6, edge=0); return a
def mrice():
    a = Icon(); a.poly([(3, 17), (29, 17), (25, 27), (19, 29), (13, 29), (7, 27)], LAPIS, bulge=5, contrast=4.2); a.ball(16, 15, 12.6, 6.6, RICE, grain=1); a.ball(16, 11, 8, 5, RICE, t=.3, grain=1); a.limb([(4, 17.6), (28, 17.6)], 1.8, GOLD); return spark(a, 25, 6, 4, MOONL)
G.boss('hare', 'Hare Apparent', M.hare, {
    'over_the_moon': ('Over the Moon', omoon(), ''), 'mochi_masher': ('Mochi Masher', mmash(), 'swords'), 'moon_cake': ('Moon Cake', mcake(), ''),
    'moon_fur': ('Moon Fur', mfur(), ''), 'paper_crown': ('Paper Crown', pcrown(), 'trophy'), 'moon_rice': ('Moon Rice', mrice(), '')},
    [('over_the_moon', 1, 1), ('mochi_masher', 1, 1, .15), ('moon_fur', 11, 17), ('paper_crown', 1, 2), ('moon_rice', 6, 10), ('minecraft:golden_carrot', 12, 24), ('minecraft:quartz', 16, 32), ('minecraft:diamond', 8, 14), ('minecraft:netherite_scrap', 2, 3), ('minecraft:rabbit_foot', 2, 4)],
    [shaped('mochi_masher', ['RRR', 'FCF', ' B '], R='moon_rice', F='moon_fur', C='paper_crown', B='minecraft:blaze_rod'),
     shapeless('moon_cake', 'paper_crown', 'moon_rice', 'moon_rice', 'minecraft:honey_bottle', count=4),
     shapeless('minecraft:golden_carrot', 'moon_rice', 'minecraft:carrot', count=4)],
    {'hare_moon': ('Small Moon', M.moon)}, {'moon_fur': ['moon_fur']})

# ---------------------------------------------------------------- Wax Lyrical
CANDLE = ramp('7c6440 a88c5c cdb27e e6d2a2 f6eac4 fffae4'); BURN = ramp('a42c08 e0600c fc9c24 ffcc50 fff0a0 ffffe4'); VELVET = ramp('2c0812 50101e 7c1c30 ac344c d86478'); SOOT = ramp('0c0808 1c1410 302420 4c3c34')
def blaze(a, x, y, s=1., t=0): a.poly([(x, y - 7 * s), (x + 3.4 * s, y - 1.4 * s), (x + 2.6 * s, y + 2.4 * s), (x, y + 3.6 * s), (x - 2.6 * s, y + 2.4 * s), (x - 3.4 * s, y - .6 * s)], BURN, bulge=2.4, t=t - .4, edge=.6); a.ball(x, y + .8 * s, 1.5 * s, 2.2 * s, BURN, t=t + 1.4, edge=0); return a
def enlight():
    a = Icon(); a.limb([(16, 30), (16, 20)], 3.4, BRASS); a.ball(16, 30, 6, 1.9, BRASS, t=.2); [a.limb([(16, 22), (16 + m * 9, 21), (16 + m * 10, 15)], 2.2, BRASS, t=.1) for m in (-1, 1)]; a.limb([(16, 20), (16, 12)], 4.4, CANDLE); [a.limb([(16 + m * 10, 16), (16 + m * 10, 12)], 3.6, CANDLE, t=.1) for m in (-1, 1)]; [blaze(a, 16 + m * 10, 8.6, .72) for m in (-1, 1)]; return blaze(a, 16, 7.8, 1)
def snuff_i():
    a = Icon(); a.limb([(3, 29), (20, 12)], 2.8, BRASS, t=-.2); a.limb([(3, 29), (2, 25), (5, 23)], 1.6, BRASS); a.limb([(8, 24), (11, 21)], 4, VELVET); a.poly([(13, 11), (21, 19), (28, 11), (31, 2), (30, 1), (21, 4)], BRASS, bulge=5, contrast=4.6, t=.1); a.limb([(12.6, 10.6), (21.4, 19.4)], 3.4, BRASS, t=.6); a.limb([(17, 11), (26, 5)], 1.2, BRASS, t=1.4, edge=0); [a.ball(x, y, r, r, SMOKE, t=.2) for x, y, r in ((12, 7, 2), (9, 4, 1.5))]; return a
def idea_i():
    a = Icon(); a.ball(16, 27.6, 8, 2.8, BRASS); a.poly([(11, 27), (11, 17), (21, 17), (21, 27)], CANDLE, bulge=4); [a.limb([(x, 17), (x, y)], 2.2, CANDLE, t=.4) for x, y in ((12, 22), (19.6, 20))]; blaze(a, 16, 10.6, 1.25, .2); [a.limb([(16 + 9 * S(g), 9 - 9 * C(g)), (16 + 12 * S(g), 9 - 12 * C(g))], 1.5, LAMP, edge=0) for g in (-1.5, -.9, .9, 1.5)]; return a
def tallow_i():
    a = Icon(); a.poly([(4, 24), (5, 12), (12, 7), (21, 8), (28, 13), (28, 24), (21, 28), (10, 28)], CANDLE, bulge=7, contrast=4.4); [a.limb([(x, 9 + abs(x - 16) * .2), (x + .4, y)], 3, CANDLE, t=.5) for x, y in ((8, 20), (14, 24), (20, 18), (25, 23))]; a.limb([(16, 9), (17, 4), (20, 3)], 1.5, SOOT); return a
def eternal():
    a = Icon(); a.poly([(8, 29), (10, 22), (22, 22), (24, 29)], BRASS, bulge=3); a.limb([(9, 22.6), (23, 22.6)], 2.6, BRASS, t=.5); blaze(a, 16, 13.6, 1.9, 0); [spark(a, x, y, 4, LAMP) for x, y in ((6, 9), (27, 14))]; return a
def match_i():
    a = Icon(); a.limb([(4, 28), (18, 14)], 2.8, WOOD, t=.5); a.limb([(18, 14), (23, 8), (26, 9)], [2.6, 1.8], SOOT, t=.2); a.ball(25.6, 8, 2.8, 2.8, SOOT, t=.5); [a.ball(x, y, r, r, SMOKE) for x, y, r in ((22, 3.6, 1.5), (26, 2, 1.1))]; a.limb([(11, 29), (26, 20)], 2.6, WOOD, t=.1); a.ball(27, 19.6, 2.4, 2.4, SOOT, t=.7); return a.dots([(25, 7), (27, 9)], BURN, 2)
G.boss('wax', 'Wax Lyrical', M.wax, {
    'enlightenment': ('Enlightenment', enlight(), ''), 'snuff_said': ('Snuff Said', snuff_i(), 'swords'), 'bright_idea': ('Bright Idea', idea_i(), ''),
    'crypt_tallow': ('Crypt Tallow', tallow_i(), ''), 'eternal_flame': ('Eternal Flame', eternal(), 'trophy'), 'spent_match': ('Spent Match', match_i(), '')},
    [('enlightenment', 1, 1), ('snuff_said', 1, 1, .15), ('crypt_tallow', 12, 18), ('eternal_flame', 1, 2), ('spent_match', 7, 11), ('minecraft:honeycomb', 16, 32), ('minecraft:blaze_powder', 8, 16), ('minecraft:diamond', 8, 15), ('minecraft:netherite_scrap', 2, 3), ('minecraft:candle', 8, 16)],
    [shaped('snuff_said', [' TT', ' FT', 'B  '], T='crypt_tallow', F='eternal_flame', B='minecraft:blaze_rod'),
     shapeless('bright_idea', 'eternal_flame', 'spent_match', 'spent_match', 'minecraft:glass_bottle', count=4),
     shaped('minecraft:campfire', [' M ', 'MCM', 'LLL'], M='spent_match', C='minecraft:coal', L='minecraft:oak_log')],
    {'wax_candle': ('Crypt Candle', lambda: M.candle(False)), 'wax_candle_lit': ('Lit Crypt Candle', lambda: M.candle(True))}, {'crypt_tallow': ['crypt_tallow']})

# ---------------------------------------------------------------- the Statue of Limitations
MARBLE = ramp('4c4c58 74747e 9c9ca4 c0c0c6 dedee2 f4f4f6 ffffff'); WAXRED = ramp('3c0410 6c0c1c a01c2c d03c40 f07868')
def adjourned():
    a = Icon(); a.limb([(16, 3), (16, 27)], 2.8, GOLD); a.ball(16, 28.6, 8, 2.4, GOLD, t=.1); a.ball(16, 4, 2.6, 2.6, GOLD, t=.5); a.limb([(4, 11), (16, 7), (28, 6)], 2.2, GOLD, t=.3)
    for x, y in ((4, 11), (28, 6)): [a.limb([(x, y), (x + m * 4, y + 9)], .9, GOLD, edge=0) for m in (-1, 1)]; a.ball(x if 5 < x < 27 else (5.4 if x < 9 else 26.6), y + 10, 5.2, 2.2, GOLD, t=.2)
    a.ball(5.4, 18.4, 2.8, 2.2, LAMP, t=.4); [a.ball(x, y, 1.8, 1.8, IRON) for x, y in ((25, 13.4), (28, 13.6))]; return a
def closed():
    a = Icon(); a.limb([(3, 29), (19, 13)], 3.2, WOOD, t=.2); a.limb([(5, 27), (7.6, 24.4)], 4.2, GOLD); a.limb([(12, 7), (25, 20)], 8.4, MARBLE, contrast=4.4); [a.limb([(x + 3.4, y - 3.4), (x - 3.4, y + 3.4)], 2.4, GOLD, t=.2) for x, y in ((11.6, 6.6), (18.5, 13.5), (25.4, 20.4))]; return a
def bail_i():
    a = Icon(); a.poly([(6, 27), (5, 18), (11, 11), (21, 11), (27, 18), (26, 27), (19, 30), (12, 30)], HIDE if False else LEATHER, bulge=7, contrast=4.2); a.poly([(11, 11), (9, 4), (13, 6), (16, 3), (19, 6), (23, 4), (21, 11)], LEATHER, bulge=2, t=.4); a.limb([(10.6, 11), (21.4, 11)], 2.4, GOLD); a.ball(16, 20, 5, 5, GOLD, t=.1); a.limb([(16, 16.6), (16, 23.4)], 1.5, LEATHER, t=-1, edge=0); [a.ball(x, 29, 2.6, 1.7, GOLD, t=.3) for x in (4, 28)]; return a
def vmarble():
    a = Icon(); a.poly([(3, 20), (8, 8), (19, 4), (28, 10), (29, 22), (20, 28), (9, 28)], MARBLE, bulge=6, contrast=4.6); a.poly([(8, 8), (19, 4), (28, 10), (17, 14)], MARBLE, bulge=1, t=1); [a.limb(q, 1, PLUM, t=-.3, edge=0) for q in ([(17, 14), (15, 20), (17, 27)], [(15, 20), (8, 23)], [(22, 12), (25, 19)])]; return a
def ggavel():
    a = Icon(); a.limb([(5, 28), (18, 15)], 3, GOLD, t=-.2); a.limb([(13, 7), (25, 19)], 7.4, GOLD, contrast=4.4, t=.1); [a.limb([(x + 3.4, y - 3.4), (x - 3.4, y + 3.4)], 2.2, GOLD, t=.9) for x, y in ((13, 7), (25, 19))]; a.limb([(15.6, 6), (26, 16.4)], 1, GOLD, t=1.6, edge=0); return spark(a, 28, 6, 4, LAMP)
def fprint():
    a = Icon(); a.poly([(6, 3), (25, 3), (26, 26), (22, 29), (18, 26), (14, 29), (10, 26), (6, 28)], PAGE, bulge=3, contrast=4); [a.limb([(9, y), (23 - (k % 3) * 2, y)], 1.2, INK, t=.4, edge=0) for k, y in enumerate(range(7, 20, 3))]; a.ball(20.6, 22, 3.4, 3.4, WAXRED, t=.1); a.ball(20.6, 22, 1.6, 1.6, WAXRED, t=.7, edge=0); return a
G.boss('statue', 'Statue of Limitations', M.statue, {
    'court_adjourned': ('Court Adjourned', adjourned(), ''), 'case_closed': ('Case Closed', closed(), 'swords'), 'bail_money': ('Bail Money', bail_i(), ''),
    'verdict_marble': ('Verdict Marble', vmarble(), ''), 'golden_gavel': ('Golden Gavel', ggavel(), 'trophy'), 'fine_print': ('Fine Print', fprint(), '')},
    [('court_adjourned', 1, 1), ('case_closed', 1, 1, .15), ('verdict_marble', 12, 18), ('golden_gavel', 1, 2), ('fine_print', 7, 11), ('minecraft:gold_block', 2, 4), ('minecraft:emerald', 20, 36), ('minecraft:diamond', 9, 16), ('minecraft:netherite_scrap', 2, 4), ('minecraft:quartz_block', 8, 16)],
    [shaped('case_closed', ['MMM', 'MGM', ' B '], M='verdict_marble', G='golden_gavel', B='minecraft:blaze_rod'),
     shapeless('bail_money', 'golden_gavel', 'fine_print', 'fine_print', 'minecraft:gold_ingot', count=4),
     shapeless('minecraft:writable_book', 'fine_print', 'minecraft:book', 'minecraft:feather')],
    {'statue_seal': ('Golden Seal', M.seal)}, {'verdict_marble': ['verdict_marble']})

# ---------------------------------------------------------------- the Hot Air Buffoon
MRED = ramp('3c0814 6c1020 a42030 d04440 ec7c60 fcb894'); MTEAL = ramp('06282c 0c4448 146c6c 2c9c94 60c8b8 a8ecd8'); MCREAM = ramp('8c7048 b89c6c dcc494 f4e4bc fff8e0'); SACK = ramp('6c5430 94784c bc9c68 dcc090 f4e0b8'); STEEL = ramp('101418 1c242c 303c48 4c5c6c 70849a a4b8c8')
def gore(a, x, y, rx, ry, cs, t=0):
    """A striped balloon."""
    n = len(cs)
    for k, c in enumerate(cs): u, v = -1 + 2 * k / n, -1 + 2 * (k + 1) / n; a.poly([(x + rx * u * f, y + ry * h) for h, f in ((-1, .3), (-.7, .8), (-.1, 1), (.5, .76), (1, .34))] + [(x + rx * v * f, y + ry * h) for h, f in ((1, .34), (.5, .76), (-.1, 1), (-.7, .8), (-1, .3))], c, bulge=2, t=t + .5 - .9 * abs((u + v) / 2), edge=.5)
    return a
def hotair():
    a = Icon(); gore(a, 16, 11, 12, 10, (MRED, MCREAM, MTEAL, MCREAM, MRED)); [a.limb([(16 + m * 4, 20), (16 + m * 3, 25)], .9, WOOD, edge=0) for m in (-1, 1)]; a.poly([(11.6, 24.6), (20.4, 24.6), (19.6, 30.6), (12.4, 30.6)], WOOD, bulge=2, grain=lambda i, j: -1 if (i + j) % 3 == 0 else .4, t=.3); blaze(a, 16, 23, .55); a.limb([(11.4, 24.6), (20.6, 24.6)], 1.7, GOLD); return a
def anch():
    a = Icon(); a.limb([(4, 28), (24, 8)], 3.4, STEEL, t=.2); a.limb([(5, 26), (9, 22)], 4.4, MRED); a.limb([(13, 4), (21, 5), (27, 11), (28, 19)], [3.4, 4.6, 3.4], STEEL, t=.3); [a.poly(q, STEEL, bulge=1.4, t=1) for q in ([(16, 1), (16, 8), (9, 4)], [(31, 16), (24, 16), (28, 23)])]; a.limb([(10, 17), (15, 22)], 2.6, GOLD); a.ball(3.6, 28.4, 2.6, 2.6, STEEL, t=.5); return a
def partyb():
    a = Icon()
    for x, y, c in ((9, 11, MTEAL), (23, 10, MCREAM), (16, 8, MRED)): a.limb([(x, y + 6), (16 + (x - 16) * .3, 24), (15, 30)], .9, THREAD, edge=0); a.ball(x, y, 6.2, 7.2, c, contrast=4.4); a.poly([(x - 1.6, y + 8.6), (x + 1.6, y + 8.6), (x, y + 6)], c, bulge=.6, t=-.3); a.ball(x - 2, y - 3, 1.2, 1.7, LACE, t=.5, edge=0)
    a.limb([(12, 26), (19, 24)], 2, GOLD); return a
def motley():
    a = Icon(); cs = (MRED, MTEAL, MCREAM); [a.poly([(4 + 6 * i + 3, 3 + 6 * j), (4 + 6 * i + 6.4, 6.4 + 6 * j), (4 + 6 * i + 3, 10 + 6 * j), (4 + 6 * i - .4, 6.4 + 6 * j)], cs[(i + j) % 3], bulge=1.6, t=.3 - .1 * j, edge=.4) for j in range(4) for i in range(4)]; [a.poly([(1 + 6 * i + 3, 6 + 6 * j), (1 + 6 * i + 6.4, 9.4 + 6 * j), (1 + 6 * i + 3, 13 + 6 * j), (1 + 6 * i - .4, 9.4 + 6 * j)], cs[(i * 2 + j + 1) % 3], bulge=1.6, t=.1 - .1 * j, edge=.4) for j in range(3) for i in range(5)]; [a.ball(x, 28.6, 1.7, 1.7, GOLD, t=.3) for x in (7, 16, 25)]; return a
def jbell():
    a = Icon(); a.limb([(16, 7), (11, 3), (5, 4)], [4, 2], MRED); a.limb([(16, 7), (21, 3), (27, 4)], [4, 2], MTEAL); a.ball(16, 19, 11, 11, GOLD, contrast=4.6); a.limb([(5.6, 19), (26.4, 19)], 2, GOLD, t=-1.1, edge=0); a.limb([(16, 21), (16, 28)], 1.9, GOLD, t=-3, edge=0); a.ball(16, 22, 2, 2, GOLD, t=-3, edge=0); a.ball(11.6, 13.6, 2.2, 1.6, GOLD, t=1.7, edge=0); return a
def ballast():
    a = Icon(); a.poly([(6, 28), (4, 19), (9, 11), (21, 10), (27, 18), (26, 28), (16, 30)], SACK, bulge=7, contrast=4.2, grain=lambda i, j: -.6 if (i + j) % 3 == 0 else .3); a.poly([(10, 11), (8, 4), (15, 6), (22, 3), (21, 11)], SACK, bulge=2, t=.5); a.limb([(9.4, 11), (21.4, 10.4)], 2.2, MRED); a.limb([(12, 17), (13.4, 19)], 1.5, SOOT, edge=0); a.limb([(20, 17), (18.6, 19)], 1.5, SOOT, edge=0); a.limb([(11, 23), (16, 25), (21, 23)], 1.4, SOOT, edge=0); [a.dots([(x, y)], SACK, 5) for x, y in ((28, 30), (30, 29), (3, 30))]; return a
G.boss('buffoon', 'Hot Air Buffoon', M.buffoon, {
    'full_of_hot_air': ('Full of Hot Air', hotair(), ''), 'anchors_away': ('Anchors Away', anch(), 'swords'), 'party_balloon': ('Party Balloon', partyb(), ''),
    'motley_silk': ('Motley Silk', motley(), ''), 'jesters_bell': ("Jester's Bell", jbell(), 'trophy'), 'loose_ballast': ('Loose Ballast', ballast(), '')},
    [('full_of_hot_air', 1, 1), ('anchors_away', 1, 1, .15), ('motley_silk', 13, 19), ('jesters_bell', 1, 2), ('loose_ballast', 7, 11), ('minecraft:firework_rocket', 16, 32), ('minecraft:iron_block', 3, 6), ('minecraft:diamond', 10, 17), ('minecraft:netherite_scrap', 2, 4), ('minecraft:blaze_rod', 4, 8)],
    [shaped('anchors_away', ['ISI', 'SJS', ' B '], I='minecraft:iron_block', S='motley_silk', J='jesters_bell', B='minecraft:blaze_rod'),
     shapeless('party_balloon', 'jesters_bell', 'loose_ballast', 'loose_ballast', 'minecraft:string', count=4),
     shapeless('minecraft:sandstone', 'loose_ballast', 'minecraft:sand', count=8)],
    {'buffoon_anchor': ('Dragging Anchor', M.anchor)}, {'motley_silk': ['motley_silk']})

# ---------------------------------------------------------------- the Pyramid Schemer
SSTONE = ramp('6c4c28 946c3c b88c54 d4ac70 ecca90 f8e4b4'); PIN = ramp('0c1024 161c3c 242c58 384478 54649c 8090c0'); CASH = ramp('4c0810 7c141c b02830 dc4c48 f48870')
def steps(a, x, y, n, w, h, tones, t=0.):
    """A stepped pyramid seen from the front; x, y is the middle of its foot."""
    for k in range(n): q = w * (1 - k / (n + .4)); a.poly([(x - q / 2, y - h * k), (x + q / 2, y - h * k), (x + q / 2 - .6, y - h * (k + 1)), (x - q / 2 + .6, y - h * (k + 1))], tones, bulge=2, t=t + .2 * k, edge=.8)
    return a
def income_i():
    a = Icon(); steps(a, 16, 30, 4, 28, 4.6, SSTONE); a.poly([(11.6, 11.6), (20.4, 11.6), (16, 3)], GOLD, bulge=3, t=.3); [(a.ball(x, y, 3, 3, GOLD, t=.2), a.limb([(x, y - 1), (x, y + 1)], 1.1, GOLD, t=-1.6, edge=0)) for x, y in ((5, 15), (27, 14), (7, 6), (26, 5))]; return spark(a, 16, 5, 4, LAMP)
def takeover_i():
    a = Icon(); a.limb([(3, 29), (13, 19)], 3, PIN); a.limb([(6, 26), (9, 23)], 3.8, GOLD); a.limb([(9, 15), (17, 23)], 3.4, GOLD, t=.3); a.poly([(12, 16), (16, 20), (27, 11), (30.6, 1.6), (21, 5)], SSTONE, bulge=4, contrast=4.4, t=.2); [a.limb([(14 + 3.4 * k, 14.4 - 3 * k), (17.6 + 3.2 * k, 18 - 3.4 * k)], 1, SSTONE, t=-1, edge=0) for k in range(1, 4)]; a.poly([(24, 4), (28, 8), (31, 1)], GOLD, bulge=2, t=.5); a.ball(3, 29.4, 2.2, 2.2, CASH, t=.4); return a
def shake_i():
    a = Icon(); a.poly([(1, 9), (7, 7), (11, 19), (5, 22)], PIN, bulge=3); a.poly([(31, 9), (25, 7), (21, 19), (27, 22)], CASH, bulge=3); [a.limb(q, 2.6, LACE, t=.1) for q in ([(8, 7), (11.4, 18)], [(24, 7), (20.6, 18)])]; a.poly([(10, 10), (17, 8), (23, 12), (22, 20), (16, 24), (10, 19)], GOLD, bulge=5, contrast=4.6, t=.1); [a.limb([(13 + 2.6 * k, 20.6 + .5 * (k % 2)), (14.6 + 2.6 * k, 24.4)], 2.4, GOLD, t=.5 - .3 * (k % 2)) for k in range(3)]; a.limb([(12, 12), (18, 13), (20, 16)], 2.4, GOLD, t=.8); [a.limb(q, 1.3, LAMP, edge=0) for q in ([(16, 1), (16, 4)], [(10, 2), (11.4, 5)], [(22, 2), (20.6, 5)])]; return a
def lie_i():
    a = Icon(); a.poly([(3, 13), (18, 9), (29, 13), (29, 24), (14, 29), (3, 24)], SSTONE, bulge=5, contrast=4.6); a.limb([(3.6, 13.6), (14, 18), (29, 13.4)], 1, SSTONE, t=1.2, edge=0); a.limb([(14, 18), (14, 28)], 1, SSTONE, t=-1, edge=0); a.limb([(21, 15), (19, 20), (23, 22), (21, 26)], 1.3, SSTONE, t=-2.4, edge=0); a.limb([(4, 20), (14, 24), (28, 19)], 2.4, CASH, t=.1); return a
def capstone_i():
    a = steps(Icon(), 16, 27, 5, 27, 4, GOLD, -.3); a.poly([(16, 11.6), (18.6, 15), (16, 18.4), (13.4, 15)], LAMP, bulge=1, t=.2, edge=0); a.limb([(5, 28.6), (27, 28.6)], 1.8, GOLD, t=-.8); return spark(spark(a, 16, 5, 5, LAMP), 26, 11, 4, LAMP)
def brochure_i():
    a = Icon(); a.poly([(3, 6), (12, 3), (12, 27), (3, 30)], LACE, bulge=1, t=-.4); a.poly([(12, 3), (21, 6), (21, 30), (12, 27)], LACE, bulge=1, t=.2); a.poly([(21, 6), (29, 3), (29, 27), (21, 30)], LACE, bulge=1, t=-.3); steps(a, 16.4, 21, 3, 7.4, 2.8, GOLD); a.limb([(13.4, 23.6), (19.6, 25.4)], 1.4, CASH, edge=0); [a.limb([(5, 11.4 + 3.4 * k), (10.4, 9.6 + 3.4 * k)], 1.1, PIN, edge=0) for k in range(4)]; a.limb([(23, 20), (25, 16), (26, 17), (28, 10)], 1.5, TEAL, t=.4, edge=0); a.limb([(13.4, 6.4), (19.6, 8.4)], 2, PIN, edge=0); return a
G.boss('schemer', 'Pyramid Schemer', M.schemer, {
    'passive_income': ('Passive Income', income_i(), ''), 'hostile_takeover': ('Hostile Takeover', takeover_i(), 'swords'), 'golden_handshake': ('Golden Handshake', shake_i(), ''),
    'load_bearing_lie': ('Load-Bearing Lie', lie_i(), ''), 'golden_capstone': ('Golden Capstone', capstone_i(), 'trophy'), 'glossy_brochure': ('Glossy Brochure', brochure_i(), '')},
    [('passive_income', 1, 1), ('hostile_takeover', 1, 1, .15), ('load_bearing_lie', 13, 20), ('golden_capstone', 1, 2), ('glossy_brochure', 7, 12), ('minecraft:gold_block', 4, 8), ('minecraft:emerald', 24, 48), ('minecraft:diamond', 11, 18), ('minecraft:netherite_scrap', 3, 5), ('minecraft:golden_apple', 2, 4)],
    [shaped('hostile_takeover', [' LL', 'GCL', 'BG '], L='load_bearing_lie', G='minecraft:gold_block', C='golden_capstone', B='minecraft:blaze_rod'),
     shapeless('golden_handshake', 'golden_capstone', 'glossy_brochure', 'glossy_brochure', 'minecraft:gold_ingot', count=4),
     shapeless('minecraft:map', 'glossy_brochure', 'minecraft:compass')],
    {f'schemer_recruit_{n}': ('Recruit', (lambda n: lambda: M.recruit(n))(n)) for n in (1, 2, 3, 4)}, {'load_bearing_lie': ['load_bearing_lie']})

# ---------------------------------------------------------------- Rain Supreme
REGAL = ramp('140c3c 20145c 30207c 46349c 6450bc 8c7cd8'); ERMINE = ramp('8c9ab4 b4c0d4 d8e0ec f0f4fa ffffff'); CLOUDY = ramp('141828 222840 343e5c 4c5a7c 6c7ca0 94a4c4'); WET = ramp('1c4c8c 2c74b8 4ca0dc 84c8f4 c0e8fc f4fcff'); AMETH = ramp('3c1470 6c2cac 9c50dc c888f8 ecd0ff')
def cloudy(a, x, y, s, tones, t=0.): [a.ball(x + dx * s, y + dy * s, rx * s, ry * s, tones, t=t + q) for dx, dy, rx, ry, q in ((-5, 1, 4, 3, -.3), (5, 1.2, 4, 2.9, -.2), (-1.6, -1.6, 4.2, 3.9, .3), (2.6, -.6, 3.8, 3.4, .1), (0, 2, 5.6, 2.6, -.4))]; return a
def check_i():
    a = Icon(); a.poly([(2, 15), (28, 10), (31, 24), (5, 30)], LACE, bulge=2, t=-.1); a.poly([(4, 16.6), (27, 12), (27.5, 14.4), (4.5, 19)], REGAL, bulge=.8, edge=0); [a.limb([(6.4, 23 + 2.8 * k), (15 - 2 * k, 21.2 + 2.9 * k)], 1.1, CLOUDY, t=.4, edge=0) for k in range(2)]; a.ball(25, 21, 3.4, 3.4, GOLD); a.ball(25, 21, 1.7, 1.7, AMETH, t=.4, edge=0); cloudy(a, 15, 6, 1.15, CLOUDY, .3); return bolt(a, [(16, 9), (12.6, 15), (17, 15.4), (14, 23)], 1.8)
def blue_i():
    a = Icon(); a.limb([(3, 29), (11, 21)], 3, REGAL); a.ball(3, 29, 2.4, 2.4, AMETH, t=.4); a.limb([(7, 17), (15, 25)], 3.2, GOLD, t=.3); a.ball(11, 21, 2.3, 2.3, AMETH, t=.5); a.poly([(11, 17.6), (14.6, 21.2), (20, 16), (18.6, 14.4), (26, 9.6), (24.2, 8), (31, .8), (20, 6), (21.4, 8), (14.4, 11.6), (16, 13.4)], VOLT, bulge=3, t=-.1, contrast=4); a.limb([(14, 18), (18, 14.2), (17, 12.8), (23.4, 8.6), (22.6, 7.4), (28, 3.4)], 1.1, VOLT, t=2, edge=0); return spark(a, 27, 14, 4)
def flush_i():
    a = Icon(); [a.poly(q, LACE, bulge=1, t=k * .2) for k, q in enumerate(([(3, 8), (11, 3), (17, 17), (9, 21)], [(9, 4), (18, 2), (20, 17), (11, 19)], [(17, 2), (26, 5), (22, 20), (14, 17)]))]; a.ball(21, 8, 2, 2, REGAL, edge=0); a.poly([(19, 9), (23, 9.6), (20.6, 13)], REGAL, bulge=.6, edge=0); a.limb([(12.4, 6), (13, 8)], 1.8, CASH, edge=0); a.poly([(1, 30), (1, 22), (6, 17), (11, 20), (15, 16), (20, 19), (26, 13), (31, 18), (28, 20), (31, 30)], WET, bulge=5, contrast=4.4); [a.limb(q, 1.6, WET, t=2, edge=0) for q in ([(3, 21), (7, 18.4), (11, 21)], [(13, 19), (16, 17.6), (20, 21)], [(22, 18), (27, 14.6), (29.6, 17.6)])]; [a.ball(x, y, 1, 1, WET, t=1, edge=0) for x, y in ((29, 10), (25, 9), (4, 14))]; return a
def ermine_i():
    a = Icon(); a.poly([(3, 9), (9, 4), (16, 7), (23, 4), (29, 9), (27, 17), (30, 25), (22, 28), (16, 26), (10, 29), (2, 25), (5, 17)], ERMINE, bulge=6, grain=1.2, contrast=4); [a.poly([(x, y - 2.4), (x + 1.4, y + 1.8), (x, y + .9), (x - 1.4, y + 1.8)], CLOUDY, bulge=.5, t=-.6, edge=0) for x, y in ((9, 11), (17, 13), (24, 11), (12, 20), (21, 21))]; [a.limb([(x, 27), (x - 1, 31)], 1.3, WET, t=.6, edge=0) for x in (8, 15, 24)]; return a
def crown_i():
    a = Icon(); [bolt(a, [(x, 21), (x + d * .4 + 2, 15), (x + d * .4 - 1.6, 13.6), (x + d, y)], 2.2, c) for x, d, y, c in ((7, -4, 5, VOLT), (12, -1.6, 8, GOLD), (20, 1.6, 8, GOLD), (25, 4, 5, VOLT), (16, 0, 2, VOLT))]; a.poly([(4, 19), (28, 19), (27, 28), (5, 28)], GOLD, bulge=3, contrast=4.6); a.limb([(4, 20), (28, 20)], 2, GOLD, t=.9); a.limb([(5, 27.6), (27, 27.6)], 2, GOLD, t=.4); [a.ball(x, 24, r, r, AMETH, t=.4) for x, r in ((16, 2.6), (9, 1.7), (23, 1.7))]; return a
def raindrop_i():
    a = Icon(); a.poly([(16, 1), (21, 10), (25.6, 18), (24, 26), (16, 30), (8, 26), (6.4, 18), (11, 10)], WET, bulge=8, contrast=4.8, t=-.2); a.limb([(10.6, 19), (11.6, 23), (14, 26)], 1.8, WET, t=2, edge=0); [a.poly([(12 + 3 * k, 13.4), (13.6 + 3 * k, 9.6), (15 + 3 * k, 13.4)], GOLD, bulge=.5, t=.3) for k in range(3)]; a.limb([(11.8, 14.2), (21, 14.2)], 1.9, GOLD, t=.2); return a
G.boss('supreme', 'Rain Supreme', M.supreme, {
    'reign_check': ('Reign Check', check_i(), ''), 'bolt_from_the_blue': ('Bolt from the Blue', blue_i(), 'swords'), 'royal_flush': ('Royal Flush', flush_i(), ''),
    'storm_ermine': ('Storm Ermine', ermine_i(), ''), 'crown_of_thunder': ('Crown of Thunder', crown_i(), 'trophy'), 'royal_raindrop': ('Royal Raindrop', raindrop_i(), '')},
    [('reign_check', 1, 1), ('bolt_from_the_blue', 1, 1, .15), ('storm_ermine', 14, 22), ('crown_of_thunder', 1, 2), ('royal_raindrop', 8, 13), ('minecraft:netherite_ingot', 1, 2), ('minecraft:diamond_block', 2, 4), ('minecraft:emerald_block', 3, 6), ('minecraft:enchanted_golden_apple', 1, 1), ('minecraft:trident', 1, 1), ('minecraft:lightning_rod', 2, 4)],
    [shaped('bolt_from_the_blue', [' EC', 'NEE', 'BN '], E='storm_ermine', C='crown_of_thunder', N='minecraft:netherite_scrap', B='minecraft:blaze_rod'),
     shapeless('royal_flush', 'crown_of_thunder', 'royal_raindrop', 'royal_raindrop', 'minecraft:paper', count=4),
     shapeless('minecraft:blue_ice', 'royal_raindrop', 'minecraft:packed_ice', 'minecraft:packed_ice', 'minecraft:packed_ice', count=3)],
    {'supreme_rod': ('Storm Rod', lambda: M.rod(False)), 'supreme_rod_lit': ('Charged Storm Rod', lambda: M.rod(True))}, {'storm_ermine': ['storm_ermine']})

import armour_high; armour_high.add(G)

if __name__ == '__main__': G.main()
