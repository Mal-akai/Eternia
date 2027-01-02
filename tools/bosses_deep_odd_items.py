"""Item pictures for the bosses in tools/bosses_deep_odd.py. All original."""
from icon_kit import Icon, ramp
import math
from bosses_deep_items import GOLD, BONE, WOOD, STEEL, PAPER, WHITE
IRON = ramp('0c0e14 1a1e28 2c3240 444c5c 626c7e 8a94a4'); BRASS = ramp('3c1c08 70380e a8641c d89834 f4c862 fff0a8'); FIRE = ramp('8c2000 d04408 f88820 ffc850 fff0a8'); DARK = ramp('040406 0c0a10 181420 2c2638')
HELM = ramp('5c3804 98600c d09418 f4c438 ffe880'); SCALE = ramp('2c120c 542418 843c24 b45c34 d8844c f4b478'); SMOKE = ramp('1c1c24 343440 54545f 7c7c88 a8a8b4'); OAK = ramp('240c08 4c1c10 7c3018 a84c28 cc7440 eca46c'); STONE = ramp('0c1014 1c2028 30363f 4a525c 6a747e 8e98a0'); FUR = ramp('100820 241440 402468 64409c 8c64c8')
RED = ramp('4c060c 8c1018 c8242c ec5048 ff9080'); BLUE = ramp('08164c 103490 2460d0 5094f4 98c8ff'); COPPER = ramp('34140c 6c2c18 a84c28 d87c48 f8b488')
WAX = ramp('8c6c48 b89868 dcc090 f4e2b8 fff6dc ffffff'); PLUM = ramp('1c0824 381040 5c1c64 8c3090 bc5cbc e89ce0'); QUILL = ramp('581020 941c30 d03c48 f47868 ffc0a0'); INK = ramp('08040c 180c20 2c1838 483054')
SUIT = ramp('06080c 10141c 1c2430 2c3848 445468 687c94'); SHELL = ramp('1c1028 38204c 583478 8050a4 a87ccc d4b0ec'); CYAN = ramp('0c54d8 2c9cff 90e0ff f4ffff'); ORANGE = ramp('d04c00 ff8c18 ffc870 fff8e0'); CASE = ramp('200c08 40180c 642c14 8c4420 b86834')
S, C = math.sin, math.cos

# ---- Minor Inconvenience
def lights_off():                                                # a torch that has just gone out
    i = Icon().path([(2, 15), (8.6, 7.6)], 2.4, WOOD, t=.3); i.poly([(6.6, 6.4), (9, 4), (11.6, 6.6), (9.2, 9)], DARK, t=.6); i.dots(FIRE[1], (9, 6)).dots(FIRE[2], (8, 7)); i.path([(10, 5), (12.4, 4.4), (11.4, 2.4), (13.6, 1)], lambda f: 2.4 - 1.2 * f, SMOKE, t=.5).path([(9, 4), (8, 2.4), (9.2, .8)], lambda f: 1.6 - .8 * f, SMOKE, t=.1)
    return i.dots(SMOKE[4], (15, 3), (6, 2)).dots(HELM[3], (2, 4), (4, 4)).dots(HELM[4], (2, 3), (4, 3)).dots(WOOD[5], (4, 12), (6, 10))
def employee_badge():
    i = Icon().poly([(5.4, .6), (10.6, .6), (9.6, 5), (6.4, 5)], BLUE, t=.2); i.poly([(8, 3.4), (10, 5.6), (13.2, 5.8), (12.6, 9), (14.4, 11.6), (11.4, 13), (8, 15.6), (4.6, 13), (1.6, 11.6), (3.4, 9), (2.8, 5.8), (6, 5.6)], HELM, t=.2); i.oval(4.6, 6.2, 11.4, 12.8, SCALE, t=.3, rim=False); i.path([(5.6, 7.4), (10.4, 6.8)], 1.5, HELM, rim=False, t=.9)
    return i.dots(HELM[4], (6, 9), (9, 9)).dots(DARK[0], (7, 9), (10, 9)).dots(WHITE, (7, 11), (9, 11), (4, 7)).dots(SCALE[1], (8, 11))
def scuffed_scale():
    i = Icon(); [i.poly([(x - 2.8, y - 2.4), (x, y - 3.4), (x + 2.8, y - 2.4), (x + 2.4, y + 1.4), (x, y + 3.6), (x - 2.4, y + 1.4)], SCALE, t=t, grain=.6) for x, y, t in ((5, 4, -.2), (11, 4, .2), (8, 8, .5), (3, 9, .1), (13, 9, -.3), (8, 12.6, .2))]
    return i.path([(6, 6), (9.4, 9.6)], .8, DARK, rim=False, cut=.3).path([(11, 2), (13, 5)], .8, DARK, rim=False, cut=.3).dots(WHITE, (4, 2), (7, 6), (10, 2)).dots(SCALE[5], (2, 8), (12, 8), (7, 11))
def borrowed_wick():
    i = Icon().path([(3, 14), (6, 12), (4.4, 9.4), (8, 8), (11, 9.4), (11.4, 6), (8.4, 5.2), (9.6, 2.4)], 1.9, BONE, t=.3); i.path([(9.4, 3), (9.8, 1)], 1.5, DARK); i.oval(9, .2, 11.4, 2.8, FIRE, t=.5); [i.path([(x, y), (x + .8, y + 1)], .8, WOOD, rim=False, cut=.3) for x, y in ((4, 12), (5, 9), (8, 7), (10.6, 7))]; i.poly([(.8, 12.4), (4, 11.6), (4.6, 14.6), (1.4, 15.4)], RED, t=.3); return i.dots(FIRE[4], (10, 1)).dots(FIRE[3], (12, 4), (7, 2)).dots(WHITE, (2, 13))
def small_claims():                                             # a miner's short sword, with a flag to stake with
    i = Icon().path([(1.4, 14.6), (5, 11)], 2.1, WOOD); i.poly([(4.8, 9), (11.4, 2), (15, 1), (14, 4.6), (7, 11.2)], IRON, t=.4, grain=.4); i.path([(6, 10), (13.6, 2.4)], .9, STEEL, rim=False, t=.9, cut=.35); i.path([(3, 8.6), (7.4, 13)], 2, HELM, t=.3); i.poly([(8.4, 10.4), (10.6, 8.4), (13.4, 11), (11, 11.4), (11.6, 13.4)], RED, t=.3)
    return i.dots(DARK[1], (9, 5), (11, 4)).dots(WHITE, (14, 1), (4, 9)).dots(HELM[4], (1, 15))
def lightbulb_moment():                                              # a bulb, two hundred years early
    i = Icon().oval(3, 1, 13, 10.6, HELM, t=.6); i.oval(4.6, 2.4, 11.4, 9, FIRE, t=.9, rim=False); i.poly([(6, 9.6), (10, 9.6), (10, 13), (9, 14.6), (7, 14.6), (6, 13)], IRON, t=.4); i.path([(6, 11), (10, 10.6)], .8, BRASS, rim=False, cut=.3).path([(6, 13), (10, 12.6)], .8, BRASS, rim=False, cut=.3); i.path([(6.6, 9), (6.4, 6), (8, 7.4), (9.6, 6), (9.4, 9)], .9, SCALE, rim=False, t=.1, cut=.35)
    return i.dots(WHITE, (5, 3), (6, 3), (5, 4)).dots(FIRE[3], (1, 1), (14, 1), (0, 6), (15, 6), (2, 11), (13, 11))

# ---- Knock Knock
def not_today():                                                # a small door and a very firm sign
    i = Icon().poly([(2, 15), (2, 4.6), (5, 1.4), (11, 1.4), (14, 4.6), (14, 15)], STONE, t=.3, grain=.7); i.poly([(4, 15), (4, 5.6), (6, 3.4), (10, 3.4), (12, 5.6), (12, 15)], OAK, t=.3); [i.path([(x, 4.6), (x, 14.6)], .7, OAK, rim=False, t=-.8, cut=.3) for x in (6.6, 9.4)]; i.poly([(5, 7), (11.4, 6), (11.8, 9.4), (5.4, 10.4)], PAPER, t=.4); i.path([(6.6, 8.6), (10.2, 7.8)], .9, RED, rim=False, cut=.3)
    return i.dots(BRASS[4], (10, 12)).dots(WHITE, (3, 5)).dots(OAK[5], (5, 5)).dots(STONE[5], (5, 2), (12, 3))
def brass_knocker():
    i = Icon().oval(3, .8, 13, 10, BRASS, t=.2); i.oval(5, 2.8, 11, 8.4, BRASS, t=.8, rim=False); i.path([(4.6, 3.6), (7, 4.8)], 1, DARK, rim=False, cut=.3).path([(11.4, 3.6), (9, 4.8)], 1, DARK, rim=False, cut=.3); i.hoop(3.6, 6.6, 12.4, 15.4, 1.8, BRASS, t=.5); i.oval(6.6, 6, 9.4, 8.6, BRASS, t=.9); return i.dots(FIRE[2], (6, 5), (9, 5)).dots(WHITE, (5, 2), (4, 11), (7, 6)).dots(DARK[1], (7, 9), (8, 9))
def stubborn_oak():
    i = Icon().poly([(1, 11), (9.6, 1.4), (14.8, 4.4), (6.4, 14.8)], OAK, t=.2, grain=.8); [i.path([(2.6 + k * 1.7, 11.8 + k * .8), (10.6 + k * 1.5, 2.6 + k * .9)], .8, OAK, rim=False, t=-.9, cut=.35) for k in range(3)]; i.oval(6.4, 6, 9.6, 9.4, OAK, t=-.6, rim=False); i.oval(7.2, 6.8, 8.8, 8.6, DARK, rim=False); i.poly([(1, 11), (6.4, 14.8), (6, 15.8), (.6, 12.4)], BONE, t=0); return i.dots(WHITE, (9, 2), (4, 8)).dots(OAK[5], (12, 4), (10, 9))
def creaky_hinge():
    i = Icon().poly([(6.4, 3.4), (1, 2.4), (.8, 6), (6.4, 7)], IRON, t=.3).poly([(9.6, 9), (15, 10), (15.2, 13.6), (9.6, 12.6)], IRON, t=.1).poly([(9.6, 3.4), (14.6, 1.4), (15, 5), (9.6, 7)], IRON, t=.5); i.poly([(6.4, 1), (9.6, 1), (9.6, 15), (6.4, 15)], BRASS, t=.2); [i.path([(6.4, y), (9.6, y)], .8, DARK, rim=False, cut=.35) for y in (4.6, 8, 11.4)]; i.path([(4.4, 10), (2.4, 11), (4, 12.6), (2, 14)], .9, SCALE, rim=False, t=.4, cut=.35)
    return i.dots(BRASS[4], (3, 4), (12, 3), (12, 11)).dots(WHITE, (7, 2), (7, 6))
def door_prize():                                                # an axe made of a door, hinge and all
    i = Icon().path([(1.8, 14.8), (11, 4.6)], 2.1, WOOD, t=.2); i.poly([(5.8, 4.6), (10, .6), (15.4, 1), (15, 5.4), (15.2, 9), (11.4, 9.6)], OAK, t=.3, grain=.6); i.path([(7.6, 4.4), (13, 8.8)], 1.2, IRON, rim=False, t=.3, cut=.35).path([(10.4, 2), (14.6, 5)], 1.2, IRON, rim=False, t=.3, cut=.35); i.poly([(14, .8), (15.9, .6), (15.8, 9.4), (14, 9)], STEEL, t=.5); i.path([(3.4, 13), (5, 11.4)], 2.7, IRON, t=.4)
    return i.dots(BRASS[4], (11, 5), (12, 5), (1, 15)).dots(WHITE, (15, 2), (15, 6)).dots(RED[3], (4, 6), (5, 7), (4, 8)).dots(RED[2], (3, 7), (5, 9))
def back_door():                                                 # a door standing ajar, and a light behind it
    i = Icon().poly([(3, 15), (3, 1), (13, 1), (13, 15)], STONE, t=.2); i.poly([(4.8, 15), (4.8, 2.8), (11.2, 2.8), (11.2, 15)], FIRE, t=.8, rim=False); i.poly([(4.8, 15), (4.8, 2.8), (9, 4.4), (9, 15.8)], OAK, t=.4); i.path([(6.8, 4.4), (6.8, 14.6)], .7, OAK, rim=False, t=-.9, cut=.3); i.poly([(9, 15), (11.2, 15), (15.4, 15.9), (9, 15.9)], FIRE, t=.5, rim=False); return i.dots(BRASS[4], (8, 10)).dots(WHITE, (10, 5), (10, 8), (3, 2)).dots(FUR[3], (10, 11), (10, 10)).dots(FUR[4], (11, 12))

# ---- Magnetic Personality
def _shoe(i, x, y, r, w, t=.3):
    i.path([(x - r, y - r * 1.1), (x - r, y), (x - r * .7, y + r * .75), (x, y + r)], w, RED, t=t); i.path([(x + r, y - r * 1.1), (x + r, y), (x + r * .7, y + r * .75), (x, y + r)], w, BLUE, t=t); return i.poly([(x - r - w / 2, y - r * 1.5), (x - r + w / 2, y - r * 1.5), (x - r + w / 2, y - r * .8), (x - r - w / 2, y - r * .8)], STEEL, t=.5).poly([(x + r - w / 2, y - r * 1.5), (x + r + w / 2, y - r * 1.5), (x + r + w / 2, y - r * .8), (x + r - w / 2, y - r * .8)], STEEL, t=.5)
def animal_magnetism():
    i = _shoe(Icon(), 8, 9, 4.8, 3.2); i.path([(4.6, 1), (6.4, .4)], .8, CYAN, rim=False, cut=.3).path([(9.6, .4), (11.4, 1)], .8, CYAN, rim=False, cut=.3).path([(6.4, 4.6), (8, 3.4), (9.6, 4.6)], .9, CYAN, rim=False, t=.4, cut=.35).path([(6.4, 8), (8, 6.8), (9.6, 8)], .9, CYAN, rim=False, t=.4, cut=.35); return i.dots(WHITE, (2, 6), (3, 2), (12, 2), (8, 3)).dots(RED[4], (2, 8)).dots(BLUE[4], (13, 8))
def moral_compass():
    i = Icon().oval(1, 1.6, 15, 15.4, BRASS, t=.1); i.oval(2.8, 3.4, 13.2, 13.6, PAPER, t=.5, rim=False); i.path([(8, .4), (8, 2)], 2.4, BRASS, t=.6); i.poly([(11.4, 4.8), (9.2, 9.6), (7, 7.4)], RED, t=.3, rim=False).poly([(4.6, 12.2), (9.2, 9.6), (7, 7.4)], BLUE, t=.2, rim=False); return i.dots(DARK[1], (8, 8)).dots(WHITE, (3, 4), (4, 3)).dots(INK[2], (8, 4), (3, 8), (12, 8), (8, 12))
def heart_of_lodestone():
    i = Icon().poly([(8, 15.4), (1.6, 9), (1, 5), (3.4, 2), (6.4, 2), (8, 4.2), (9.6, 2), (12.6, 2), (15, 5), (14.4, 9)], IRON, t=.3, grain=.9); i.poly([(8, 12.4), (4, 8.4), (4, 5.6), (6, 5), (8, 7.4)], RED, t=.4, rim=False).poly([(8, 12.4), (12, 8.4), (12, 5.6), (10, 5), (8, 7.4)], BLUE, t=.4, rim=False); return i.dots(WHITE, (3, 4), (5, 6), (11, 6)).dots(CYAN[2], (0, 1), (15, 1), (15, 13), (1, 13))
def polar_scrap():
    i = Icon().poly([(.8, 6), (5, 1.6), (8, 4.6), (6.4, 8.4), (2.4, 9.8)], RED, t=.2, grain=.8); i.poly([(8.4, 9), (11.6, 6.4), (15.2, 9.4), (13.4, 14.4), (8.8, 13.6)], BLUE, t=.2, grain=.8); i.poly([(.8, 6), (2.4, 9.8), (3.4, 9.4), (2, 5)], STEEL, t=.4, rim=False).poly([(8.8, 13.6), (13.4, 14.4), (13.8, 13), (9, 12.4)], STEEL, t=.4, rim=False); i.path([(8, 6), (9.4, 7.6)], .9, CYAN, rim=False, t=.6, cut=.35); return i.dots(WHITE, (5, 3), (11, 8)).dots(CYAN[3], (9, 5), (7, 10), (10, 4), (6, 11)).dots(IRON[4], (3, 13), (13, 3))
def pole_position():
    i = Icon().path([(1.6, 14.8), (12.4, 4)], 2, IRON, t=.5); i.path([(6.4, 2.6), (11, 1.6), (14.2, 4.8), (13.4, 9.6)], 3.4, RED, t=.3); i.path([(11.4, 2.4), (14.2, 4.8), (13.4, 9.6)], 3.4, BLUE, t=.3); i.poly([(4, 1.4), (6.6, .8), (7, 4.4), (4.4, 4.8)], STEEL, t=.5).poly([(11.4, 9), (15, 9.4), (14.6, 12), (11, 11.6)], STEEL, t=.5); [i.path([(2.6 + k * 1.6, 12.4 - k * 1.6), (4 + k * 1.6, 13.8 - k * 1.6)], 1, COPPER, rim=False, t=.4, cut=.35) for k in range(3)]
    return i.dots(WHITE, (5, 2), (12, 10), (11, 1)).dots(CYAN[2], (8, 7), (9, 8), (2, 4)).dots(ORANGE[2], (3, 3), (7, 9))
def iron_rations():                                              # a tin with a fork stuck to it
    i = Icon().poly([(2, 4), (14, 4), (14, 13.4), (2, 13.4)], STEEL, t=.1); i.oval(2, 1.6, 14, 6.4, STEEL, t=.5); i.oval(3.6, 2.6, 12.4, 5.6, COPPER, t=.2, rim=False, grain=1); i.oval(2, 11.4, 14, 15.4, STEEL, t=-.3); i.poly([(2, 7.4), (8, 8.4), (8, 12.4), (2, 11.4)], RED, t=.3, rim=False).poly([(14, 7.4), (8, 8.4), (8, 12.4), (14, 11.4)], BLUE, t=.3, rim=False); i.path([(12.4, 14.4), (13.6, 6.4)], 1, IRON, t=.7); return i.dots(IRON[5], (12, 5), (14, 5), (15, 4)).dots(WHITE, (4, 3), (4, 9), (3, 7)).dots(COPPER[4], (6, 4), (9, 4))

# ---- Wax Poetic
def wax_on_wax_off():                                            # a seal, freshly pressed
    i = Icon().poly([(8, .8), (11, 1.6), (14, 3.4), (14.8, 7), (14.6, 11), (12.4, 13.6), (9, 15.4), (5, 14.6), (2.2, 12.6), (1, 9), (1.8, 4.6), (4.6, 2)], PLUM, t=.1, grain=.6); i.hoop(3.4, 3.4, 12.6, 12.8, 1.1, PLUM, t=.9, rim=False); i.path([(8, 11), (8, 7)], 1.9, WAX, rim=False, t=.5); i.poly([(8, 3.8), (9.6, 6.4), (8, 7.6), (6.4, 6.4)], FIRE, t=.6, rim=False); i.path([(12.6, 13), (13.4, 15.6)], 1.9, PLUM, t=.5); return i.dots(WHITE, (4, 3), (3, 5)).dots(FIRE[4], (8, 5)).dots(PLUM[5], (5, 12), (12, 5))
def rejected_poem():
    i = Icon().poly([(3, 1.4), (13, 1), (13.6, 12.6), (11.4, 15), (4, 14.6), (2.4, 12)], PAPER, t=.3, grain=.5); [i.path([(4.6, 3.6 + k * 1.9), (11 - k % 2 * 2, 3.4 + k * 1.9)], .8, INK, rim=False, cut=.3) for k in range(4)]; i.path([(4.6, 12.8), (12, 6.6)], 1.3, RED, rim=False, t=.3, cut=.35).path([(5, 6.4), (11.6, 13)], 1.3, RED, rim=False, t=.3, cut=.35); return i.dots(FIRE[2], (13, 14), (2, 13)).dots(FIRE[3], (14, 13), (1, 14)).dots(DARK[2], (12, 14), (3, 13)).dots(WHITE, (4, 2))
def vintage_wax():
    i = Icon().poly([(3, 7), (5, 3.6), (11, 3.6), (13, 7), (13.4, 13), (11, 15.2), (5, 15.2), (2.6, 13)], WAX, t=.1, grain=.4); i.oval(4.4, 2.6, 11.6, 6.4, WAX, t=.7); i.path([(4.4, 6.4), (4.2, 11)], 1.8, WAX, t=.8).path([(9.6, 6.6), (9.8, 12.4)], 1.9, WAX, t=.7).path([(12, 6), (12.4, 9.4)], 1.5, WAX, t=.6); i.poly([(5.4, 8.6), (9, 8.4), (9, 11.4), (5.6, 11.6)], PLUM, t=.3); i.path([(8, 4), (8.4, 1)], 1, DARK, rim=False); return i.dots(FIRE[2], (8, 1)).dots(FIRE[3], (8, 0)).dots(BRASS[4], (7, 9), (6, 10)).dots(WHITE, (6, 3), (4, 8))
def velvet_wick():
    i = Icon(); i.path([(2, 13), (4, 10), (8, 11.4), (11, 8.6), (8.6, 6), (11.4, 3.4)], 3.2, PLUM, t=.3); i.path([(2, 13), (4, 10), (8, 11.4), (11, 8.6), (8.6, 6), (11.4, 3.4)], .9, BRASS, rim=False, t=.4, cut=.35); i.oval(10.2, .6, 14.4, 5, FIRE, t=.5); i.path([(2, 13.4), (1, 15.4)], 1, BRASS, t=.4).path([(2.8, 13.6), (3, 15.8)], 1, BRASS, t=.4); return i.dots(WHITE, (12, 2), (4, 9)).dots(FIRE[4], (12, 3)).dots(PLUM[5], (7, 10), (8, 5))
def purple_prose():                                              # a quill with an edge
    i = Icon().poly([(5, 9.4), (9, 2.6), (14.6, .8), (15, 2), (12.8, 7.4), (6.8, 11.2)], PLUM, t=.3, grain=.5); i.path([(4.6, 11.4), (14.2, 1.6)], .9, FIRE, rim=False, t=.5, cut=.35); [i.path([(8.4 + k * 1.8, 7.4 - k * 1.8), (11.2 + k * .9, 7.6 - k * 1.9)], .7, PLUM, rim=False, t=-.9, cut=.3) for k in range(3)]; i.path([(1.4, 14.8), (5.6, 10.6)], 1.9, BRASS, t=.3); i.path([(3.2, 8.8), (7.4, 12.8)], 1.9, WAX, t=.5)
    return i.dots(INK[1], (1, 15), (0, 15)).dots(WHITE, (13, 2), (4, 9)).dots(PLUM[5], (8, 5), (10, 3)).dots(FIRE[3], (15, 0), (11, 9), (13, 9))
def midnight_oil():
    i = Icon().poly([(5.6, 4), (10.4, 4), (10.4, 6), (13.6, 9), (13.6, 13.4), (11.4, 15.4), (4.6, 15.4), (2.4, 13.4), (2.4, 9), (5.6, 6)], INK, t=.6); i.poly([(3.6, 10), (12.4, 9.4), (12.4, 13), (11, 14.4), (5, 14.4), (3.6, 13)], BLUE, t=-.3, rim=False); i.poly([(5, 2), (11, 2), (11, 4.4), (5, 4.4)], BRASS, t=.3); i.oval(6.6, -.6, 9.4, 2.6, FIRE, t=.5); i.oval(8.6, 10, 11.4, 12.8, BRASS, t=.6, rim=False); i.oval(7.8, 9.4, 10.2, 12, BLUE, t=-.3, rim=False); return i.dots(WHITE, (4, 9), (4, 10), (5, 13)).dots(FIRE[4], (8, 1)).dots(CYAN[2], (6, 11), (11, 14))

# ---- Loophole
def technicality():                                              # a gavel, and the hole it opened
    i = Icon().oval(.8, 9.8, 11.4, 15.6, CYAN, t=.1); i.oval(2.4, 10.9, 9.8, 14.4, DARK, t=-.3, rim=False); i.path([(6, 9.4), (14.4, 14)], 1.7, CASE, t=.4) if 0 else i.path([(15, 12), (9.6, 6)], 1.8, CASE, t=.5); i.poly([(4, 6.4), (9.4, 1), (12.4, 4), (7, 9.4)], CASE, t=.3); i.path([(5, 5), (8.4, 8.4)], 1, BRASS, rim=False, t=.4, cut=.35).path([(8, 2), (11.4, 5.4)], 1, BRASS, rim=False, t=.4, cut=.35); return i.dots(ORANGE[2], (5, 12), (7, 13)).dots(CYAN[3], (2, 11), (8, 10), (4, 13)).dots(WHITE, (9, 2), (5, 6))
def exhibit_a():
    i = Icon().poly([(2, 2), (10.4, .8), (14, 4), (14.4, 13.4), (3, 15)], PAPER, t=.3); i.poly([(10.4, .8), (14, 4), (10.8, 4.4)], PAPER, t=-.6); [i.dots(INK[1 + (x + y) % 2], (x, y)) for y in range(5, 13, 2) for x in range(4, 13) if (x * 3 + y) % 7]; i.hoop(7, 7, 14, 14, 1.4, BRASS, t=.5); i.path([(13, 13), (15.4, 15.4)], 1.8, CASE, t=.4); i.oval(8.4, 8.4, 12.6, 12.6, CYAN, t=.9, rim=False); return i.dots(INK[0], (10, 10), (11, 10), (9, 11)).dots(WHITE, (9, 9), (3, 3))
def loose_ends():
    i = Icon().oval(1, 4, 11, 14, RED, t=.1); i.hoop(2.6, 5.6, 9.4, 12.4, 1, RED, t=.8, rim=False); i.oval(4, 7, 8, 11, DARK, t=-.2); i.path([(8, 4.8), (12, 3), (14.6, 5), (12.6, 8), (14.8, 10.4), (13, 13.4)], 2.1, RED, t=.4); return i.dots(WHITE, (3, 5), (12, 2), (13, 9)).dots(RED[4], (2, 7), (14, 5), (14, 11))
def bent_glass():
    i = Icon().poly([(3, 1), (12, 2.6), (15, 8), (11.4, 14.8), (4.4, 13), (6.6, 8)], CYAN, t=.1, grain=.3); i.poly([(5, 2.6), (11, 3.8), (13, 8), (10.4, 12.8), (6.6, 11.8), (8.6, 8)], SHELL, t=.2, rim=False); i.path([(6.4, 3.6), (10, 8), (8, 11.4)], 1, ORANGE, rim=False, t=.5, cut=.35).path([(10.4, 4.4), (12, 8)], .9, CYAN, rim=False, t=.9, cut=.35); return i.dots(WHITE, (4, 2), (5, 2), (13, 7), (11, 5)).dots(ORANGE[2], (1, 5), (2, 11)).dots(CYAN[2], (14, 1), (1, 3))
def cross_examination():
    i = Icon().path([(1.4, 14.6), (4.8, 11.2)], 2.1, CASE); i.poly([(4.8, 9.4), (11.6, 1.8), (15.2, .8), (14.2, 4.4), (6.6, 11.2)], SUIT, t=.5, grain=.4); i.poly([(7.4, 8.6), (12.6, 2.8), (13.6, 3.4), (8.2, 9.4)], CYAN, t=.4, rim=False); i.poly([(11, 4.6), (12.8, 2.6), (13.6, 3.4), (11.8, 5.4)], ORANGE, t=.4, rim=False); i.path([(2.2, 8), (8, 13.8)], 2, BRASS, t=.4); i.oval(3.4, 8.8, 7.2, 12.6, BRASS, t=.6); i.oval(4.4, 9.8, 6.2, 11.6, CYAN, t=.6, rim=False); return i.dots(WHITE, (14, 1), (11, 3), (2, 8)).dots(BRASS[4], (1, 15))
def escape_clause():                                             # a briefcase with somebody's way out in it
    i = Icon().path([(5.4, 5), (5.8, 2.4), (10.2, 2.4), (10.6, 5)], 1.5, BRASS, t=.4); i.poly([(.8, 5), (15.2, 5), (14.8, 14.4), (1.2, 14.4)], CASE, t=.2, grain=.5); i.oval(4, 5.6, 12, 13.6, ORANGE, t=.2); i.oval(5.4, 7, 10.6, 12.2, DARK, t=-.2, rim=False); i.poly([(.8, 5), (3, 5), (.9, 7.4)], BRASS, t=.5).poly([(15.2, 5), (13, 5), (15.1, 7.4)], BRASS, t=.5); return i.dots(CYAN[2], (7, 9), (9, 10), (8, 8)).dots(CYAN[3], (8, 11)).dots(WHITE, (2, 6), (5, 7), (6, 2))
