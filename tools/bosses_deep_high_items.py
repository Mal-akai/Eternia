"""Item pictures for the bosses in tools/bosses_deep_high.py. All original."""
from icon_kit import Icon, ramp, star
import math
from bosses_deep_items import GOLD, BONE, WOOD, STEEL, GEM, PAPER, WHITE, LAVA
FUR = ramp('120c12 2c1c20 50302e 7c4c42 a87458 d4a880'); WEB = ramp('1c0c1c 3a1a30 602c44 8a4656 b46c6c d89c90'); CLOTH = ramp('10304c 1c5078 347ca4 64acc8 a4d8e4 e0f8fc'); ICE = ramp('1c4c6c 347ca0 5cb0cc 98dcea d8f8fc ffffff'); GLASS = ramp('0c2c18 1c5430 348450 64b47c a8dcb0 e4fce0'); SLIP = ramp('4c1838 7c2c58 b04c7c d880a4 f8c0d4 ffe8f0')
IRON = ramp('121218 2a2a34 4a4a56 74747e a4a4aa dcdcdc'); BRICK = ramp('30100e 541e18 7c3226 a04c38 c27050 dc9c78'); HOT = ramp('8c2000 d04408 ff8820 ffc850 fff0a8 ffffe8'); PEEL = ramp('2a160c 4a2a18 70451f 96652e b98a48 dab26e'); CRUST = ramp('0e0d12 1e1d26 32303c 4c4a58 6e6c7a 9896a2')
ROBE = ramp('08070e 14121e 221f32 353149 504b68 7a7594'); RED = ramp('2c0610 540e1c 861c28 b83c38 dc7050 f0a888'); BRASS = ramp('2c1a08 543410 865a1e b48838 d8b868 f4e4a8'); SAND = ramp('a85c10 d08420 f0b840 ffe080 fff4c0 ffffe8'); FACE = ramp('6c5c3c a08c60 d4c090 f0e4bc fffbe8 ffffff'); INK = ramp('08060c 1c1428 382c48')
IVORY = ramp('5c5048 94857a c4b4a2 e8dcc8 fcf6e8 ffffff'); EBONY = ramp('06050c 110e1c 211a32 382c50 5c4a78 8c78a8'); GLOW = ramp('3c1068 6c28a8 a050e8 cc90ff ecd0ff ffffff'); VOID = ramp('040208 100820 24103c 441c6c 7838a8 b468e0')
S, C = math.sin, math.cos

# ---- Hangover
def hair_of_the_bat():                                          # a tuft in a little corked bottle
    i = Icon().poly([(5.4, 4.6), (10.6, 4.6), (13.6, 9), (13, 14), (10, 15.4), (6, 15.4), (3, 14), (2.4, 9)], GLASS, t=.5, grain=.3); i.poly([(4, 10), (6, 8), (7, 10), (8.4, 7.4), (9.6, 10), (12, 8.4), (12.4, 13), (10, 14.6), (6, 14.6), (3.8, 13)], FUR, grain=1, t=.2)
    i.poly([(6, 2.4), (10, 2.4), (10.4, 5), (5.6, 5)], GLASS, t=1).poly([(6.2, .4), (9.8, .4), (9.6, 3), (6.4, 3)], WOOD, t=.8); i.path([(5.6, 11), (1, 7.6), (.8, 11.6), (3, 12)], 1.6, WEB).path([(10.4, 11), (15, 7.6), (15.2, 11.6), (13, 12)], 1.6, WEB); return i.dots(ICE[4], (5, 7), (4, 9)).dots(LAVA[2], (6, 12), (9, 12))
def ice_bag():
    i = Icon().poly([(8, 5), (13, 6.4), (15.4, 11), (13.6, 14.8), (8, 15.6), (2.4, 14.8), (.6, 11), (3, 6.4)], CLOTH, grain=.5, t=.3); i.poly([(5.4, 3.4), (10.6, 3.4), (11.6, 6.6), (4.4, 6.6)], CLOTH, t=1); i.oval(5, .8, 11, 4.4, STEEL, t=.4)
    for x, y in ((3, 9), (7, 11), (11, 8.6), (10, 12)): i.poly([(x, y), (x + 2.4, y - .6), (x + 3, y + 1.8), (x + .6, y + 2.4)], ICE, t=.5, rim=False)
    return i.dots(ICE[5], (4, 8), (7, 2)).dots(ICE[3], (1, 15), (14, 15))
def night_fluff():
    i = Icon().poly(star(8, 8.6, 4.6, 7.6, 11, .2), FUR, grain=1.2); i.oval(3.4, 4, 12.4, 13, FUR, t=.7, grain=1.2, rim=False); i.dots(FUR[5], (6, 5), (9, 6), (5, 8), (11, 9), (7, 11)).dots(SLIP[3], (8, 8), (9, 9)); return i.path([(11, 4), (13, 1.4)], .9, FUR, t=1).path([(4, 4), (2.4, 1.6)], .9, FUR, t=1)
def sore_tooth():
    i = Icon().path([(6, 2.6), (10.6, 4.4), (12, 9), (10, 15)], lambda f: 5.4 - 4.2 * f, BONE, t=.3); i.poly([(2.6, 3), (5, .6), (9.4, 1), (11.4, 4), (8, 6), (4, 6)], SLIP, t=.2, grain=.5); i.path([(9.4, 7), (11.4, 8.4), (9.8, 10)], .8, INK, rim=False, cut=.3); return i.dots(RED[3], (3, 8), (4, 10), (13, 3)).dots(WHITE, (8, 7))
def last_call():                                                # a broken bottle with a handle, drawn like a sword
    i = Icon().path([(1.4, 14.6), (5, 11)], 2.2, WOOD).path([(3, 9.4), (6.6, 13)], 1.7, GOLD, t=.3); i.poly([(4.4, 10), (6, 11.6), (8, 10.4), (5.6, 8)], GLASS, t=-.4); i.poly([(5.4, 8), (8, 10.6), (12.4, 8.4), (11.4, 6.6), (15.4, 4.4), (13, 3.6), (14.4, .8), (10.6, 3), (9.6, 1.6), (7.6, 4.6)], GLASS, grain=.4, t=.5)
    i.poly([(7.4, 6.6), (9.6, 8.6), (11, 7.4), (8.8, 5.2)], PAPER, rim=False, t=.3); return i.dots(WHITE, (13, 1), (14, 4), (8, 4), (9, 3)).dots(RED[3], (9, 7), (10, 7)).dots(GLASS[5], (11, 4), (12, 5))
def one_for_the_road():
    i = Icon().poly([(6, 5), (10, 5), (12.4, 8), (12.4, 14.4), (10.6, 15.6), (5.4, 15.6), (3.6, 14.4), (3.6, 8)], GLASS, t=.1); i.poly([(6.4, 1.6), (9.6, 1.6), (9.8, 5.6), (6.2, 5.6)], GLASS, t=.6).poly([(6, .2), (10, .2), (10, 2.2), (6, 2.2)], WOOD, t=.7); i.poly([(3.8, 8.6), (12.2, 8.6), (12.2, 13), (3.8, 13)], PAPER, t=.3, grain=.3)
    return i.dots(INK[0], (6, 10), (9, 10), (6, 12), (7, 12), (8, 12), (9, 12)).dots(GLASS[5], (7, 3), (5, 7), (5, 14)).dots(SLIP[3], (11, 11), (4, 11))

# ---- Smelvin
def strike_while_hot():                                         # a branding iron with a hammer on it
    i = Icon().path([(1.4, 14.6), (8.6, 7.4)], 1.9, WOOD); i.path([(6.6, 9.4), (9.4, 6.6)], 2, IRON); i.poly([(6.4, 4), (11, .6), (15.4, 5), (12, 9.6)], HOT, t=.3, grain=.5); i.poly([(6.4, 4), (7.8, 3), (13, 8.2), (12, 9.6)], IRON, t=.4); i.dots(HOT[5], (11, 2), (12, 3), (13, 4), (11, 3)).dots(HOT[2], (14, 1), (15, 2), (9, 1), (15, 8)); return i.dots(GOLD[4], (2, 13), (3, 12))
def seal_of_approval():
    i = Icon().poly([(4, 9), (7, 10), (5.4, 15.6), (3.8, 13.8), (1.6, 14.4)], RED, t=-.2).poly([(12, 9), (9, 10), (10.6, 15.6), (12.2, 13.8), (14.4, 14.4)], RED, t=-.2); i.poly(star(8, 6.6, 5.6, 6.9, 12), GOLD, t=.2); i.oval(3.4, 2, 12.6, 11.2, GOLD, t=.8); i.poly([(5, 4.4), (11, 4.4), (11, 6), (9, 6.6), (9, 8), (10.6, 9), (5.4, 9), (7, 8), (7, 6.6), (5, 6)], IRON, t=-.2, rim=False); return i.dots(WHITE, (5, 3), (4, 4)).dots(HOT[2], (8, 5), (7, 5))
def undying_ember():
    i = Icon().poly([(3, 9), (5, 6), (9, 5.4), (13, 8), (14, 12), (11, 15), (5, 15), (2, 12.6)], CRUST, grain=.8); i.path([(4, 9), (7, 11), (6, 14)], 1.3, HOT, rim=False, t=.4).path([(7, 11), (11, 9.4), (12.6, 12)], 1.3, HOT, rim=False, t=.4); i.path([(8, 6), (6.6, 3.4), (8.4, .8)], lambda f: 2.4 - 1.8 * f, HOT, t=.6).path([(10.6, 6.4), (11.4, 4), (10.8, 2.6)], lambda f: 1.7 - f, HOT, t=.4); return i.dots(HOT[5], (7, 11), (8, 4), (8, 11))
def star_slag():
    i = Icon().poly(star(8, 8.2, 4, 7.6, 7, .3), IRON, grain=1, t=.1); i.oval(4, 4.4, 12, 12, CRUST, grain=1, rim=False, t=.4); i.path([(5, 6), (8, 8.4), (11, 6.6)], 1.1, GEM, rim=False, t=.4).path([(8, 8.4), (7.6, 12)], 1.1, GEM, rim=False, t=.2); return i.dots(WHITE, (8, 1), (8, 8), (13, 5)).dots(HOT[3], (4, 9), (11, 11), (10, 4))
def anvil_dropper():                                            # a maul whose head is an anvil
    i = Icon().path([(1.6, 14.8), (10, 6.4)], 2, WOOD); i.poly([(5, 4.6), (9.2, .4), (15.6, 6.8), (11.4, 11), (10.4, 9.4), (10.6, 7.6), (8.4, 5.4), (6.6, 5.6)], IRON, t=.3, grain=.5); i.path([(9.2, 1), (15, 6.8)], 1.3, IRON, t=1.5, rim=False); i.path([(3.4, 13), (4.8, 11.6)], 2.6, GOLD); return i.dots(HOT[3], (11, 5), (10, 4), (12, 6)).dots(WHITE, (10, 1), (15, 6)).dots(GOLD[4], (2, 14))
def pocket_forge():
    i = Icon().poly([(2, 5.4), (14, 5.4), (15, 14.6), (1, 14.6)], BRICK, grain=.6, t=.1); i.poly([(4.4, 14), (4.4, 9.6), (6, 7.6), (10, 7.6), (11.6, 9.6), (11.6, 14)], INK, rim=False); i.poly([(5, 14), (5.4, 10.6), (7, 11.6), (8, 8.6), (9.4, 11.4), (10.8, 10), (11, 14)], HOT, t=.5, rim=False); i.poly([(10.4, 1), (13.4, 1), (13.4, 6), (10.4, 6)], BRICK, t=.4); i.path([(1.4, 5.6), (14.6, 5.6)], 1.4, IRON, t=.5); i.path([(4, 5), (4, 2.4), (8, 2.4), (8, 5)], 1, IRON); return i.dots(HOT[5], (8, 12), (7, 13)).dots(CRUST[4], (12, 0), (11, 0)).dots(GOLD[4], (2, 14), (13, 14))

# ---- Hot Potato
def _spud(i, x, y, k, t=0.): i.poly([(x + 1 * k, y + 3 * k), (x + 4 * k, y + .4 * k), (x + 8 * k, y + 1 * k), (x + 10 * k, y + 5 * k), (x + 9 * k, y + 9 * k), (x + 5 * k, y + 10 * k), (x + 1 * k, y + 8 * k), (x, y + 5.6 * k)], PEEL, grain=.8, t=t); return i
def pass_it_on():
    i = _spud(Icon(), 2, 4.4, 1.08); i.path([(4, 8), (7, 10), (6, 13)], 1.2, LAVA, rim=False, t=.4).path([(7, 10), (11, 8.6)], 1.2, LAVA, rim=False, t=.5); i.path([(8.6, 5.4), (9.6, 2.6), (12.6, 2.6)], 1.2, PAPER); i.oval(11.4, .4, 15.4, 4.4, HOT, t=.7); i.dots(HOT[5], (13, 2)).dots(HOT[2], (15, 0), (11, 0), (15, 5)).dots(INK[0], (5, 7), (9, 7), (6, 7), (10, 7)).dots(WHITE, (5, 6), (10, 6)); return i
def last_fuse():
    i = Icon().path([(3, 14.4), (2.4, 10), (6.4, 8.6), (9, 11.4), (12.4, 9), (10.6, 5), (12.6, 2)], 1.9, PAPER, t=.1); i.path([(12, 3), (13, 1)], 2, CRUST); i.oval(1, 12.4, 6, 15.8, IRON, t=.3); i.dots(CRUST[4], (14, 0), (15, 1)).dots(HOT[2], (13, 1)); return i.dots(PAPER[1], (4, 9), (8, 10), (12, 7), (2, 12))
def fireproof_peel():
    i = Icon().path([(3, 2), (11, 2.6), (13, 7), (7, 8.4), (4, 11), (8, 14), (13.4, 13)], lambda f: 4 - 1.6 * f, PEEL, grain=.8, t=.2); i.path([(3, 3.4), (10, 4), (11.6, 7)], 1, HOT, rim=False, t=-.2, cut=.35); i.path([(5, 10.6), (8, 12.8), (12, 12.6)], .9, HOT, rim=False, cut=.35); return i.dots(CRUST[2], (6, 2), (12, 5), (5, 9), (10, 14)).dots(PEEL[5], (4, 1), (9, 2))
def magma_starch():
    i = Icon().poly([(8, 1), (11, 7), (15, 14), (8, 15.6), (1, 14), (5, 7)], FACE, grain=.6, t=.1); i.poly([(8, 4), (10, 9), (12.4, 13.4), (8, 14.4), (4, 13.4), (6, 8.6)], HOT, t=.1, rim=False); i.dots(HOT[5], (8, 8), (7, 11), (9, 12), (5, 13)).dots(WHITE, (8, 2), (3, 13), (13, 13)); return i.dots(HOT[2], (8, 0), (12, 5), (3, 6))
def masher():                                                   # the kitchen kind, and it has been in the fire
    i = Icon().path([(1.4, 14.6), (6.4, 9.6)], 2.3, WOOD); i.path([(6, 10), (5.6, 6), (9.6, 2)], 1.5, IRON, t=.3).path([(6, 10), (10, 10.4), (14, 6.4)], 1.5, IRON); i.path([(8, .8), (15.2, 8)], 2.2, IRON, t=.5); i.path([(8.6, 2.6), (13.4, 7.4)], 1.4, HOT, rim=False, t=.3)
    return i.dots(HOT[4], (10, 3), (12, 5)).dots(PEEL[4], (13, 3), (11, 1), (14, 5)).dots(GOLD[4], (2, 13)).dots(WHITE, (9, 1), (14, 7))
def twice_baked():
    i = Icon().poly([(1, 9), (4, 6.4), (12, 6.4), (15, 9), (13.6, 13.6), (8, 15.4), (2.4, 13.6)], PEEL, grain=.8); i.poly([(2.4, 8.6), (5, 5), (8, 6), (11, 4.6), (13.8, 8.6), (8, 11)], GOLD, t=.9, grain=.5); i.oval(6, 3, 10.4, 6.6, FACE, t=.6); i.dots(ramp('3c8c30')[0], (4, 7), (11, 7), (8, 9), (6, 8), (10, 9)).dots(HOT[2], (5, 12), (9, 13), (12, 11)); return i.path([(5, 3), (4.4, 1.6), (5.4, .2)], .8, WHITE and FACE, rim=False, cut=.3).path([(11.6, 3), (12.4, 1.6), (11.6, .2)], .8, FACE, rim=False, cut=.3)

# ---- Deadline
def _glass(i, x, y, k, top=.5):
    i.poly([(x + .6 * k, y + 1.4 * k), (x + 7.4 * k, y + 1.4 * k), (x + 6.8 * k, y + 4 * k), (x + 4.6 * k, y + 6.4 * k), (x + 6.8 * k, y + 8.8 * k), (x + 7.4 * k, y + 11.4 * k), (x + .6 * k, y + 11.4 * k), (x + 1.2 * k, y + 8.8 * k), (x + 3.4 * k, y + 6.4 * k), (x + 1.2 * k, y + 4 * k)], ICE, t=.1)
    i.poly([(x + 1.8 * k, y + 3 * k), (x + 6.2 * k, y + 3 * k), (x + 4 * k, y + 6 * k)], SAND, rim=False, t=.3).poly([(x + 1.4 * k, y + 11 * k), (x + 4 * k, y + 8 * k), (x + 6.6 * k, y + 11 * k)], SAND, rim=False, t=.5); i.path([(x, y + .9 * k), (x + 8 * k, y + .9 * k)], 1.9 * k, BRASS, t=.4).path([(x, y + 12 * k), (x + 8 * k, y + 12 * k)], 1.9 * k, BRASS, t=.3); return i
def five_more_minutes():
    i = _glass(Icon(), 2.8, 1, 1.05); i.path([(2, 2), (1, 7.8), (2, 13.6)], 1.3, BRASS).path([(12.4, 2), (13.4, 7.8), (12.4, 13.6)], 1.3, BRASS); i.oval(10, 8.6, 15.8, 14.4, INK, t=2); return i.path([(12.9, 9.8), (12.9, 13.2)], .9, SAND, rim=False, t=1, cut=.3).path([(11.2, 11.5), (14.6, 11.5)], .9, SAND, rim=False, t=1, cut=.3).dots(WHITE, (5, 3), (5, 10))
def stopped_watch():
    i = Icon().hoop(5.6, .2, 10.4, 4.6, 1.2, BRASS, t=.5); i.oval(1.4, 2.8, 14.6, 15.8, BRASS, t=.2); i.oval(3, 4.4, 13, 14.2, FACE, t=.4, rim=False); i.path([(8, 9.4), (8, 5.6)], 1.1, INK, rim=False, cut=.35).path([(8, 9.4), (10.8, 10.8)], 1.1, INK, rim=False, cut=.35); i.dots(RED[3], (8, 5), (12, 9), (8, 13), (4, 9)).path([(4, 12.6), (6.4, 10.4), (5.6, 8.6), (7, 6)], .7, INK, rim=False, cut=.3); return i.dots(WHITE, (4, 5), (3, 6))
def grave_silk():
    i = Icon().poly([(1, 4), (5, 1.4), (11, 2.6), (15, 1.4), (14.4, 7), (15.2, 12.4), (12, 11.6), (11, 15), (8, 12.6), (5.4, 15.4), (4, 12), (1, 13)], ROBE, grain=.7, t=.4); i.path([(2, 5), (6, 6.4), (9, 5), (13.6, 6.4)], 1.1, ROBE, rim=False, t=1.4, cut=.35).path([(3, 9), (7, 10.4), (11, 9), (14, 10.4)], 1.1, ROBE, rim=False, t=1.2, cut=.35); i.path([(5, 15), (6.4, 9)], 1.4, RED, rim=False); return i.dots(SAND[3], (4, 3), (12, 4), (9, 8), (3, 11))
def hour_sand():
    i = Icon().poly([(5, 3), (11, 3), (14.4, 9), (13.4, 14.4), (8, 15.6), (2.6, 14.4), (1.6, 9)], ROBE, grain=.6, t=.6); i.poly([(4.4, 2.6), (11.6, 2.6), (10.6, 5.6), (5.4, 5.6)], SAND, t=.4); i.path([(4.6, 5.6), (11.4, 5.6)], 1.4, GOLD); i.path([(11, 3), (13.6, 4), (14.4, 8)], 1.4, SAND, rim=False, t=.3); i.dots(SAND[4], (6, 2), (9, 1), (14, 10), (13, 12), (15, 13)); return i.path([(6.4, 9), (9.6, 9), (6.4, 13), (9.6, 13)], 1, SAND, rim=False, cut=.3)
def overtime():                                                 # a scythe with a clock at the joint
    i = Icon().path([(2, 15), (11.4, 4)], 1.8, WOOD); i.path([(12, 3.4), (7.6, 1.4), (3.4, 2.4), (.8, 6.4)], lambda f: 4.2 - 3.4 * f, STEEL, t=.5); i.path([(11, 4), (7.4, 3), (3.8, 3.8), (1.2, 6.6)], .9, STEEL, rim=False, t=2, cut=.35); i.oval(9, .8, 14.8, 6.6, BRASS, t=.3).oval(10.2, 2, 13.6, 5.4, FACE, rim=False, t=.4); return i.dots(INK[0], (12, 2), (12, 3), (13, 3)).dots(RED[3], (4, 13), (5, 12)).dots(GOLD[4], (2, 14), (14, 7))
def snooze_button():
    i = Icon().oval(.8, .8, 6.6, 6.4, BRASS, t=.5).oval(9.4, .8, 15.2, 6.4, BRASS, t=.5); i.oval(1.6, 2.8, 14.4, 15, RED, t=.1); i.oval(3.4, 4.6, 12.6, 13.2, FACE, t=.4, rim=False); i.poly([(5.6, 1.2), (10.4, 1.2), (11, 3.8), (5, 3.8)], HOT, t=.3); i.path([(4, 14), (2.6, 15.8)], 1.5, IRON).path([(12, 14), (13.4, 15.8)], 1.5, IRON); return i.path([(6, 7), (9.8, 7), (6.2, 11), (10, 11)], 1, INK, rim=False, cut=.35).dots(WHITE, (2, 2), (11, 2), (5, 5))

# ---- Checkmate
def castling():                                                 # a white and a black tower, and arrows between them
    i = Icon()
    for x, c, y in ((.6, IVORY, 3), (8.8, EBONY, 5)): i.poly([(x + .6, y), (x + 1.8, y), (x + 1.8, y + 1), (x + 2.8, y + 1), (x + 2.8, y), (x + 3.9, y), (x + 3.9, y + 1), (x + 4.9, y + 1), (x + 4.9, y), (x + 6, y), (x + 5.6, y + 3), (x + 5, y + 3.6), (x + 5.4, y + 7.4), (x + 6.6, y + 9.6), (x, y + 9.6), (x + 1.2, y + 7.4), (x + 1.6, y + 3.6), (x + 1, y + 3)], c, t=.3)
    i.path([(5, 1.6), (9, .8), (12, 3)], 1.2, GLOW, t=.5).path([(11, 15.2), (7, 15.2), (4, 13.6)], 1.2, GLOW, t=.4); return i.dots(GLOW[4], (12, 4), (13, 3), (4, 12), (3, 13)).dots(WHITE, (2, 4))
def fallen_crown():
    i = Icon().poly([(1.4, 7), (4, 9.4), (4.6, 3), (7.6, 7.4), (10, 1.2), (11.4, 7), (15, 4), (14, 12.6), (3.6, 14.6)], GOLD, t=.3); i.path([(3, 13.2), (14, 11.2)], 2.2, EBONY, t=.5); i.dots(GLOW[4], (4, 2), (10, 1), (15, 3), (1, 6), (8, 12), (9, 12)).dots(GLOW[2], (5, 13), (12, 11)); return i.dots(WHITE, (5, 5), (10, 3)).path([(6, 10), (7.4, 8.6), (7, 10.6)], .7, INK, rim=False, cut=.3)
def chequered_ivory():
    i = Icon().poly([(2, 5), (9, 1), (15, 4.4), (14, 11), (7.4, 15.4), (1.4, 11.4)], IVORY, t=.2)
    for p in ([(2, 5), (4.4, 3.6), (6.4, 5), (4, 6.4)], [(6.8, 2.3), (9, 1), (11, 2.2), (8.8, 3.7)], [(8.4, 6.3), (10.8, 4.8), (12.8, 6), (10.6, 7.4)], [(1.7, 8), (4.3, 9.6), (4.2, 13), (1.4, 11.4)], [(4.3, 6.5), (7.4, 8.4), (7.4, 11.6), (4.3, 9.6)], [(7.4, 11.6), (10.6, 9.6), (10.4, 13.2), (7.4, 15.2)], [(10.8, 7.4), (14.6, 5), (14.3, 7.6), (10.6, 9.6)]): i.poly(p, EBONY, rim=False, t=.3)
    return i.dots(WHITE, (9, 4), (5, 11), (12, 10)).dots(GLOW[3], (10, 6), (3, 10))
def royal_void():
    i = Icon().poly([(8, .6), (15, 8), (8, 15.4), (1, 8)], VOID, t=.5); i.poly([(8, 3.6), (12, 8), (8, 12.4), (4, 8)], INK, rim=False, t=-1); i.path([(8, 3), (12.6, 8), (8, 13), (3.4, 8), (8, 3)], .9, GLOW, rim=False, t=.4, cut=.35); return i.dots(WHITE, (8, 7), (8, 2)).dots(GLOW[3], (7, 8), (9, 9), (1, 3), (14, 2), (14, 13), (2, 13))
def queens_gambit():                                            # half white, half black, crowned
    i = Icon().path([(1.6, 14.4), (5, 11)], 2, GOLD, t=-.2); i.poly([(5.6, 8.6), (13.6, .6), (15.4, .6), (6.6, 9.6)], IVORY, t=.5); i.poly([(6.4, 9.4), (15.4, .6), (15.4, 2.4), (7.4, 10.4)], EBONY, t=.8); i.path([(2.8, 7), (9, 13.2)], 2, GOLD, t=.3); i.poly([(1.6, 5.4), (4.4, 5.8), (4.6, 8.4)], GOLD, t=.6).poly([(7.6, 11.4), (10.2, 11.6), (10.6, 14.4)], GOLD, t=.2); i.oval(4.4, 8.6, 7.4, 11.6, GLOW, t=.4); return i.dots(WHITE, (14, 1), (6, 9)).dots(GLOW[4], (11, 4), (9, 6), (13, 2)).dots(GOLD[4], (1, 14))
def promotion():
    i = Icon().oval(5, 5.4, 11, 11, EBONY, t=.8); i.poly([(8, 5), (11.4, 8), (8, 11.4)], IVORY, rim=False, t=.2); i.poly([(6.4, 10), (9.6, 10), (11, 14), (5, 14)], EBONY, t=.6).poly([(8, 10.4), (9.4, 10.4), (10.8, 13.8), (8, 13.8)], IVORY, rim=False, t=.1); i.path([(3.4, 14.6), (12.6, 14.6)], 2, GOLD, t=.3); i.poly([(3.6, 1.2), (5.8, 3.2), (8, .2), (10.2, 3.2), (12.4, 1.2), (11.4, 5.8), (4.6, 5.8)], GOLD, t=.6); return i.dots(GLOW[4], (8, 4), (3, 0), (12, 0), (2, 8), (14, 7), (13, 11), (1, 12)).dots(WHITE, (6, 7))
