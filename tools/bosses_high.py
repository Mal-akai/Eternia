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

if __name__ == '__main__': G.main()
