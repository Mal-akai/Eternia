"""Item pictures for the bosses in tools/bosses_deep_last.py. All original."""
from icon_kit import Icon, ramp, star
import math
from bosses_deep_items import GOLD, BONE, WOOD, STEEL, PAPER, WHITE
IRON = ramp('0c0e14 1a1e28 2c3240 444c5c 626c7e 8a94a4'); BRASS = ramp('3c1c08 70380e a8641c d89834 f4c862 fff0a8'); RED = ramp('2c080c 581018 8c1c24 bc3434 e06450 f8a890'); GHOST = ramp('2c3c6c 4c68a8 78a0dc a8ccf4 d8f0ff ffffff'); EYE = ramp('0c3c50 1c6c8c 38c0d8 90f4ff f0ffff'); COAL = ramp('060608 121218 20202a 34343f 50505e'); FIRE = ramp('8c2000 d04408 f88820 ffc850 fff0a8')
PIG = ramp('6c2034 a84058 dc7488 f8acb4 ffdce0'); RICH = ramp('4c2408 885010 c8861c f0b838 ffe070 fffac8'); DARK = ramp('080404 180a08 2c1410'); CLOTH = ramp('1c0c34 38185c 5c2c8c 8848bc b87ce0'); MEAT = ramp('581410 8c2c20 bc5038 dc8458 f4bc8c')
STAR = ramp('2c5ca8 5c9cf0 a0d4ff e0f6ff ffffff'); SKIN = ramp('0c1024 1a2244 2c3a6c 445898 6c84c4 a4bce8'); ROCK = ramp('0c0a14 1c1828 322c44 4c4464 6c6488 9890b8'); RUNE = ramp('28084c 5018a8 9040f0 c890ff f4e0ff'); VOID = ramp('020206 080814 10122a 24284c')
S, C = math.sin, math.cos

# ---- Lost Train of Thought
def one_track_mind():                                           # a head of steam: a thought with an engine in it
    i = Icon().poly([(1, 7), (2, 3.4), (5, 2), (8, .8), (12, 1.6), (15, 4.4), (15.2, 8.4), (12.6, 11), (8, 11.6), (3.4, 10.6)], GHOST, t=.1, grain=.6); i.oval(4, 11.4, 7, 14, GHOST, t=.3).oval(1.8, 13.6, 4, 15.6, GHOST, t=.5)
    i.poly([(3.6, 5.8), (7, 5.8), (7, 4), (12.6, 4), (12.6, 8.4), (3, 8.4)], RED, t=.2, rim=False); i.path([(4.4, 6), (4.4, 3.4)], 1.3, IRON, rim=False, t=.4); i.oval(4, 7.2, 6.8, 10, IRON, t=.4, rim=False).oval(7, 7.2, 9.8, 10, IRON, t=.4, rim=False).oval(10, 7.2, 12.8, 10, IRON, t=.4, rim=False); return i.dots(BRASS[4], (5, 8), (8, 8), (11, 8), (4, 3)).dots(EYE[3], (9, 5), (11, 5), (10, 5)).dots(WHITE, (4, 13))
def lost_ticket():
    i = Icon().poly([(1, 6), (12.6, 1.4), (13.4, 3.4), (14.8, 3.8), (15.4, 6.6), (14.4, 7.4), (15, 9.4), (3.4, 14.2), (2.6, 12.2), (1.2, 11.8), (.6, 9), (1.8, 8)], PAPER, t=.3, grain=.5); i.path([(4.2, 7.2), (10.4, 4.8)], .9, RED, rim=False, cut=.3).path([(5, 9.4), (11.4, 6.8)], .8, COAL, rim=False, cut=.3).path([(5.8, 11.2), (9, 9.9)], .8, COAL, rim=False, cut=.3)
    i.oval(10, 7.6, 13, 10.4, DARK, rim=False); return i.dots(RED[3], (12, 4), (3, 9)).dots(WHITE, (2, 7), (13, 3))
def ghost_coal():
    i = Icon().poly([(2, 9), (4.4, 5.6), (9.4, 4.6), (13.6, 7.4), (14.4, 11.8), (11, 15), (5, 15), (1.8, 12.6)], COAL, t=.5, grain=1); i.path([(5, 7), (8, 9.4), (7, 13)], 1, EYE, rim=False, t=.4, cut=.35).path([(8, 9.4), (12, 9)], 1, EYE, rim=False, t=.4, cut=.35)
    i.path([(6, 5), (4.8, 2.8), (6.6, .8)], lambda f: 2.2 - 1.4 * f, EYE, t=.5).path([(10, 5), (11.8, 3), (10.6, 1)], lambda f: 2 - 1.2 * f, EYE, t=.4); return i.dots(EYE[4], (8, 9), (6, 3)).dots(COAL[4], (4, 8), (12, 12), (9, 6))
def whistling_brass():
    i = Icon().poly([(5.4, 6), (10.6, 6), (10.6, 12), (5.4, 12)], BRASS, t=.3); i.poly([(5, 2), (8, .6), (11, 2), (11, 5), (5, 5)], BRASS, t=.6); i.path([(5, 5.6), (11, 5.6)], 1, DARK, rim=False); i.poly([(4, 11.6), (12, 11.6), (12.6, 14), (3.4, 14)], BRASS, t=.1); i.path([(8, 14), (8, 15.8)], 2.2, BRASS); i.path([(11, 9), (14, 9), (14.4, 7)], 1.2, BRASS, t=.3)
    return i.path([(2.6, 7), (1, 5), (2.4, 3)], 1, GHOST, rim=False, t=.4, cut=.35).path([(13, 4.6), (14.8, 2.8), (13.6, 1)], 1, GHOST, rim=False, t=.4, cut=.35).dots(WHITE, (6, 7), (6, 3), (6, 8)).dots(GHOST[4], (0, 2), (15, 0))
def derailer():                                                 # a piece of rail with a wheel on the end
    i = Icon().path([(1.6, 14.6), (7.4, 8.4)], 2.3, WOOD); i.hoop(5.4, .6, 15.4, 10.6, 2.3, RED, t=.3); [i.path([(10.4 + 3.4 * S(g), 5.6 + 3.4 * C(g)), (10.4 - 3.4 * S(g), 5.6 - 3.4 * C(g))], .9, BRASS, rim=False, t=.3, cut=.35) for g in (.3, 1.35, 2.4)]; i.oval(8.8, 4, 12, 7.2, BRASS, t=.6)
    i.path([(3.4, 12.8), (5, 11)], 2.8, IRON, t=.5); return i.dots(WHITE, (7, 2), (10, 5)).dots(BRASS[4], (1, 15), (2, 14)).dots(FIRE[3], (14, 11), (15, 9), (5, 1)).dots(FIRE[2], (13, 12), (4, 3))
def all_aboard():                                               # a conductor's bell and flag
    i = Icon().path([(12.6, 15), (12.6, 1)], 1.3, WOOD); i.poly([(12.4, 1), (9, 2), (5, 1), (1, 2.4), (1.4, 8.4), (5, 7.2), (9, 8.2), (12.4, 7.4)], RED, t=.3, grain=.5); i.poly([(6.4, 1.4), (8.4, 1.8), (8.4, 7.8), (6.4, 7.4)], PAPER, rim=False, t=.4); i.oval(11.4, .1, 14, 2.4, BRASS, t=.6)
    i.poly([(4, 9.6), (7, 9.6), (8, 13), (9, 14.4), (2, 14.4), (3, 13)], BRASS, t=.4); return i.path([(5.5, 14.6), (5.5, 15.8)], 1.6, BRASS).dots(WHITE, (4, 10), (2, 3)).dots(GHOST[3], (0, 11), (10, 11), (1, 9))

# ---- Piggy Bankrupt
def _coin(i, x, y, r, t=.3): i.oval(x - r, y - r, x + r, y + r, RICH, t=t); i.oval(x - r * .55, y - r * .55, x + r * .55, y + r * .55, RICH, t=t - .9, rim=False); return i.dots(WHITE, (int(x - r * .5), int(y - r * .6)))
def savings_account():                                          # a small pig with a slot
    i = Icon().oval(1.2, 4.2, 13, 13.4, RICH, t=.1); i.poly([(2.4, 11), (5.4, 12), (5, 15.4), (2.6, 15.4)], RICH, t=-.3).poly([(9, 12), (12, 11), (12, 15.4), (9.4, 15.4)], RICH, t=-.3); i.poly([(9.4, 4.6), (11, 2), (13, 5.4)], RICH, t=.4); i.oval(11, 7, 15.4, 11.6, PIG, t=.3); i.path([(4.8, 4.8), (8.6, 4.4)], 1.2, DARK, rim=False); i.path([(1.4, 8), (.4, 6), (1.8, 5)], .9, RICH)
    i = _coin(i, 7, 2, 1.9, .6); return i.dots(DARK[0], (12, 9), (14, 9), (10, 7)).dots(FIRE[2], (5, 8), (6, 9), (6, 10)).dots(WHITE, (3, 6), (4, 6))
def last_penny():
    i = Icon().oval(1.4, 1.4, 14.6, 14.6, MEAT, t=.1, grain=.8); i.hoop(1.4, 1.4, 14.6, 14.6, 1.6, MEAT, t=.8, rim=False); i.oval(4.6, 4.8, 11.4, 11, MEAT, t=.9, rim=False); i.oval(6.2, 7.2, 9.8, 10, MEAT, t=-.6, rim=False); i.poly([(4.6, 6), (5, 3.6), (7, 5)], MEAT, t=.9, rim=False).poly([(11.4, 6), (11, 3.6), (9, 5)], MEAT, t=.9, rim=False)
    return i.dots(DARK[0], (7, 8), (9, 8), (6, 6), (10, 6)).path([(12.4, 2.6), (10.8, 4.2)], .8, DARK, rim=False, cut=.3).dots(WHITE, (4, 3), (3, 4))
def cold_cash():                                                # a stack of coins with frost on it
    i = Icon()
    for k in range(5): y = 13 - k * 2.4; x = 8 + (k % 2) * .9 - .4; i.poly([(x - 5.6, y - 1), (x + 5.6, y - 1), (x + 5.6, y + 1.3), (x, y + 2.6), (x - 5.6, y + 1.3)], RICH, t=-.2, grain=.3); i.oval(x - 5.6, y - 2.9, x + 5.6, y + .8, RICH, t=.5 if k == 4 else .1, rim=k == 4)
    return i.oval(5.6, 1, 11.2, 2.8, RICH, t=-.7, rim=False).dots(GHOST[5], (3, 4), (4, 7), (12, 5), (3, 12), (13, 9)).dots(GHOST[3], (3, 5), (12, 6), (13, 10), (8, 2)).dots(WHITE, (5, 2))
def golden_crackling():
    i = Icon().poly([(1.4, 5), (5, 2.4), (8, 4), (12, 1.6), (15, 4.4), (14, 9), (14.8, 12), (10.6, 14.6), (7, 12.6), (3, 14.4), (.8, 11), (2.4, 8)], RICH, t=.1, grain=1); [i.path([(2.6 + k * 3.2, 4.6 - k % 2), (4.4 + k * 3.2, 12.4 - k % 2)], 1, MEAT, rim=False, t=.2, cut=.4) for k in range(4)]; return i.dots(WHITE, (5, 4), (12, 3), (9, 8)).dots(FIRE[3], (7, 6), (13, 7), (3, 10)).dots(PIG[2], (4, 13), (10, 13))
def jackpot():                                                  # a sword of coins, a lever for a guard
    i = Icon().path([(1.4, 14.6), (4.8, 11.2)], 2, WOOD); [i.oval(x - 1.9, y - 1.9, x + 1.9, y + 1.9, RICH, t=.2 + .12 * k) for k, (x, y) in enumerate(((6.4, 9.6), (8.2, 7.8), (10, 6), (11.8, 4.2), (13.4, 2.6)))]; i.path([(5.4, 11), (14.6, 1.6)], .9, FIRE, rim=False, t=.6, cut=.35); i.path([(2.4, 8.2), (7.8, 13.6)], 1.9, CLOTH, t=.4); i.oval(.8, 6, 3.8, 9, RED, t=.6)
    return i.dots(WHITE, (13, 1), (11, 3), (2, 6)).dots(RICH[4], (1, 15), (8, 14)).dots(FIRE[4], (15, 0))
def pork_futures():                                             # a pie with a chart on it
    i = Icon().poly([(.8, 9), (15.2, 9), (13, 14.6), (3, 14.6)], STEEL, t=.1); i.poly([(.6, 9), (2.4, 5.4), (6, 3.4), (10, 3.4), (13.6, 5.4), (15.4, 9), (12, 10.2), (8, 9.4), (4, 10.2)], RICH, t=.1, grain=.8); i.path([(3.6, 7.6), (6, 6), (8, 7.4), (11.8, 4.8)], 1, RED, rim=False, t=.3, cut=.35); i.path([(5.4, 2.6), (4.8, 1.4), (5.8, .2)], .8, GHOST, rim=False, cut=.3).path([(10, 2.6), (10.8, 1.4), (9.8, .2)], .8, GHOST, rim=False, cut=.3)
    return i.dots(RED[3], (12, 6), (11, 4)).dots(WHITE, (5, 4), (3, 12)).dots(PIG[2], (7, 9), (11, 9), (3, 9))

# ---- White Dwarf
def centre_of_attention():                                      # a bright ball and the ring that falls into it
    i = Icon().oval(4, 4, 12, 12, VOID, t=.2); i.oval(5.4, 5.4, 10.6, 10.6, STAR, t=.3); i.oval(6.6, 6.6, 9.4, 9.4, STAR, t=.9, rim=False)
    for k in range(3): g0 = k * math.tau / 3; i.path([(8 + r * S(g0 + a), 8 + r * C(g0 + a)) for r, a in ((7.4, 0), (7, .7), (6, 1.3), (4.6, 1.9))], lambda f: 1.9 - 1.2 * f, RUNE, t=.4, rim=False, cut=.4); i.dots(RUNE[4], (int(8 + 7.2 * S(g0)), int(8 + 7.2 * C(g0))))
    return i.dots(WHITE, (7, 7), (8, 7)).dots(ROCK[4], (2, 3), (13, 13), (14, 4), (1, 11))
def burnt_out_crown():
    i = Icon().poly([(1, 12), (.8, 5), (4, 8.6), (5.4, 2.4), (8, 7.6), (10.6, 1), (12, 8.4), (15.2, 4.6), (15, 12)], ROCK, t=.4, grain=.9); i.poly([(1, 11), (15, 11), (14.6, 14.8), (1.4, 14.8)], GOLD, t=-.3); [i.path([(x, y), (x + .2, y + 3)], .9, STAR, rim=False, t=.1, cut=.35) for x, y in ((5.4, 3.6), (10.6, 2.6), (1.6, 7), (14.2, 6.6))]; i.poly([(8, 10.8), (9.8, 12.8), (8, 14.8), (6.2, 12.8)], RUNE, t=.4); return i.dots(FIRE[2], (4, 10), (12, 10)).dots(STAR[4], (10, 1), (5, 2)).dots(GOLD[4], (3, 12), (12, 13))
def beard_of_light():
    i = Icon().poly([(1, 1), (5, 2.6), (8, 1.6), (11, 2.6), (15, 1), (14.4, 6), (12.4, 10), (10.4, 11.4), (8, 15.8), (5.6, 11.4), (3.6, 10), (1.6, 6)], STAR, t=.1, grain=.9); [i.path([(x, 3), (8 + (x - 8) * .4, 12)], .8, STAR, rim=False, t=t, cut=.35) for x, t in ((3.4, -.8), (5.8, .9), (8, -.6), (10.2, .9), (12.6, -.8))]; i.path([(6.4, 11), (9.6, 11)], 1.5, GOLD, t=.4); return i.dots(WHITE, (4, 4), (9, 6), (11, 4), (7, 13))
def dense_matter():                                             # it bends the plate it lies on
    i = Icon().poly([(.6, 9), (4, 9.4), (6, 12.4), (8, 13.4), (10, 12.4), (12, 9.4), (15.4, 9), (15.4, 11), (13, 11.6), (11, 14.6), (8, 15.8), (5, 14.6), (3, 11.6), (.6, 11)], STEEL, t=.1); i.poly([(8, 3.4), (11.4, 5), (12, 8.6), (9.8, 11.8), (6.2, 11.8), (4, 8.6), (4.6, 5)], ROCK, t=.3, grain=.8); i.poly([(8, 4.8), (10, 6), (9, 8.4), (6.8, 8)], STAR, t=.4, rim=False); return i.dots(WHITE, (7, 6), (2, 9)).dots(RUNE[3], (8, 1), (3, 4), (13, 4), (5, 10), (11, 9)).dots(RUNE[2], (8, 2), (4, 5), (12, 5))
def heavy_metal():
    i = Icon().path([(1.6, 14.8), (9.8, 6.4)], 2, ROCK, t=.5); i.poly([(5.2, 4.4), (9.4, .4), (15.6, 6.6), (11.4, 10.8)], VOID, t=.5, grain=.4); i.poly([(5.2, 4.4), (6.8, 2.8), (13.2, 9.2), (11.4, 10.8)], GOLD, t=.1).poly([(8.2, 1.6), (9.4, .4), (15.6, 6.6), (14.4, 7.8)], GOLD, t=.5); i.poly([(9.4, 3.6), (12.4, 6.6), (11.2, 7.8), (8.2, 4.8)], STAR, t=.4, rim=False); i.path([(3.4, 13), (5, 11.4)], 2.6, GOLD, t=.3)
    return i.dots(WHITE, (10, 5), (9, 1)).dots(RUNE[3], (6, 9), (8, 9), (14, 2), (4, 6)).dots(GOLD[4], (1, 15))
def pocket_moon():
    i = Icon().oval(1, 1, 15, 15, ramp('2c2c3c 585868 8c8c98 c0c0c8 e8e8ec ffffff'), t=0, grain=.9); [i.oval(x, y, x + r, y + r, ramp('2c2c3c 585868 8c8c98 c0c0c8 e8e8ec ffffff'), t=-.9, rim=False) for x, y, r in ((4, 4, 3.4), (9, 8, 4), (4.4, 10, 2.6), (10, 3.4, 2))]; i.path([(1, 7), (4, 8.4), (8, 9), (12, 8.4), (15, 7)], 1.5, CLOTH, t=.5); i.poly([(6.6, 7.4), (9.4, 7.4), (9.4, 10.6), (6.6, 10.6)], GOLD, t=.5)
    return i.dots(DARK[0], (8, 9)).dots(WHITE, (4, 2), (3, 3)).dots(STAR[3], (0, 1), (15, 14), (14, 0))
