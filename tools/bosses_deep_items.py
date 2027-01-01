"""Item pictures for the bosses in tools/bosses_deep.py. All original."""
from icon_kit import Icon, ramp, star
import math
GOLD = ramp('4a2604 8a5410 c88418 f4bc30 ffe478 fffbd0'); ROCK = ramp('14161c 2a2e36 434853 626975 878e98 b4bac0'); PINK = ramp('5a1428 a43850 dc6078 f894a0 ffc4c4 ffeae4'); FUR = ramp('0c0a12 1e1a2a 322c44 4c4462 6c6286 948ab0')
GEM = ramp('083c48 10747e 2cb4b8 6ce0dc b4f8f0 f4ffff'); RED = ramp('3c0404 800c08 c41c10 f44630 ff8c70 ffd4c4'); BONE = ramp('3c2c1c 7a5e3c b08e60 d8bc8c f0dcb4 fff8e0'); WOOD = ramp('24140a 4a2c16 744a26 9c6c3a c49458 e4c08c')
STONE = ramp('12131a 2a2c34 454852 666a75 8e929c c0c4c8'); TEAL = ramp('04343c 0c6a74 1cacac 58e4d8 a8fff0 f4fffc'); MOSS = ramp('10240f 24441e 3c6a30 5e9446 88bc64 bce494'); LAVA = ramp('5c1404 a82c04 e85c0c ff9824 ffd05c fff8c0'); EMBER = ramp('100c10 262024 40383e 62585e 8a8084 b8b0b0')
SKIN = ramp('24100c 4a241c 744030 a0664a c89066 ecc49a'); HIDE = ramp('20060c 481420 742836 a04448 c87062 eca890'); PAPER = ramp('4c3818 907444 c8a868 e8d298 f8ecc4 fffcec'); CAT = ramp('08060e 181226 2c2242 443762 685890 9c8cc8'); PURPLE = ramp('280c48 5420 903a 8c48d0 bc80f4 e8ccff'.replace('5420 903a', '54209c 7030b8')); END = ramp('403c1c 7e7a46 b8b27a dcd8a4 f2f0ca fffff0')
GREEN = ramp('0c2c10 1c5820 3c8c34 6cc050 a8e880 e8ffcc'); STEEL = ramp('101820 2c3844 4e5e6c 7c8e9c b0c0c8 eef6f8'); WHITE = (255, 255, 255, 255); BLACK = (10, 8, 14, 255)

def nose():                                                     # The Nose That Knows
    i = Icon()
    for k in range(9): g = k * math.tau / 9; i.path([(8 + 2 * math.sin(g), 8 - 2 * math.cos(g)), (8 + 5 * math.sin(g), 8 - 5 * math.cos(g)), (8 + 7 * math.sin(g + .2), 8 - 7 * math.cos(g + .2))], lambda f: 2.3 - f, PINK, rim=False, t=-.5 + (k % 2) * .9)
    return i.oval(4.6, 4.8, 11.4, 11.2, PINK, t=.5).dots(BLACK, (6, 8), (9, 8), (6, 7), (9, 7)).dots(PINK[5], (7, 6))
def living_ore():
    i = Icon().poly([(2, 7), (5, 2.5), (11, 2), (14.4, 7), (13, 13), (7, 14.6), (2.4, 12)], ROCK, grain=.8)
    i.poly([(5, 5), (7.4, 4.4), (8, 7), (6, 7.8)], RED, rim=False, t=1); i.poly([(9.6, 7.4), (12.4, 7), (11.6, 10.6), (9, 10)], GEM, rim=False, t=.6); return i.poly([(4, 10), (6.4, 9.8), (7.4, 12.4), (5, 12.4)], GOLD, rim=False, t=.4).dots(GOLD[4], (10, 4), (11, 5)).dots(GEM[5], (10, 8))
def velvet():
    i = Icon().poly([(3, 1.6), (5.6, 3), (10.4, 3), (13, 1.6), (14.4, 4), (12.6, 6.4), (12.8, 10.4), (14.4, 13), (12.4, 14.8), (9.6, 13.2), (6.4, 13.2), (3.6, 14.8), (1.6, 13), (3.2, 10.4), (3.4, 6.4), (1.6, 4)], FUR, grain=.9); return i.dots(FUR[5], (6, 5), (7, 6), (9, 5), (6, 8), (8, 9), (10, 8), (7, 11), (9, 11)).dots(PINK[3], (2, 3), (13, 3), (3, 13), (12, 13))
def seam_ripper():                                              # a pick whose head is one long claw on each side
    i = Icon().path([(2, 14), (10, 6)], 2, WOOD); i.path([(3.4, 3.4), (7, 2.4), (10.6, 3.4), (12.6, 5.4), (13.6, 9), (12.6, 12.6)], lambda f: 1.3 + 2 * math.sin(math.pi * f), BONE); i.poly([(9, 3), (13, 7), (11, 9), (7, 5)], ROCK, t=.4); return i.dots(GEM[4], (10, 5)).dots(RED[3], (11, 6)).dots(GOLD[4], (9, 5), (3, 12))
def way_up():                                                   # a spade-handed mitten
    i = Icon().path([(6, 7), (4, 2)], 2, BONE).path([(8, 6), (7.4, 1)], 2, BONE).path([(10, 7), (11, 1.4)], 2, BONE).path([(11.4, 8), (14, 4)], 2, BONE); i.oval(3.4, 5, 12.8, 13, PINK, t=-.6).path([(4.4, 10), (2, 8)], 2.4, PINK, t=-.4); return i.poly([(4, 11.4), (12, 11.4), (12.6, 15), (3.4, 15)], FUR).dots(GOLD[4], (6, 13), (8, 13), (10, 13))

def hands():                                                    # Peekaboo Hands: two stone hands over a light
    i = Icon().oval(3, 4, 13, 11, TEAL, t=1)
    for m in (0, 1):
        f = (lambda x: 16 - x) if m else (lambda x: x)
        for a, b in (((2.6, 9), (4.4, 2)), ((4, 9), (6.2, 2.6)), ((5.6, 9), (7.4, 4.4))): i.path([(f(a[0]), a[1]), (f(b[0]), b[1])], 2.1, STONE, t=.9 - .8 * m, edge=STONE[1])
        i.poly([(f(1), 8), (f(7.4), 8.4), (f(6.8), 13), (f(4.8), 15), (f(1.6), 15)], STONE, t=-.5 * m)
    return i.dots(TEAL[4], (3, 12), (12, 12)).dots(MOSS[3], (2, 13), (3, 14), (13, 14)).dots(TEAL[5], (8, 6), (7, 7))
def watchful_stone():
    i = Icon().poly([(2, 5), (6, 2), (12, 2.6), (14.4, 8), (12, 13.6), (5, 14), (1.6, 10)], STONE, grain=.8); i.oval(4, 5, 12, 11, ramp('04060a 04060a 0c1a20 14303a')).oval(5.4, 5.8, 10.6, 10.2, TEAL, rim=False, t=1); return i.dots(BLACK, (8, 7), (8, 8), (7, 7), (7, 8)).dots(WHITE, (6, 6)).dots(MOSS[3], (11, 12), (10, 13), (12, 11), (3, 4)).dots(MOSS[4], (11, 11), (4, 3))
def grin():                                                     # Borrowed Grin: a row of stone teeth
    i = Icon().poly([(1, 4), (4, 2.4), (8, 3.4), (12, 2.4), (15, 4), (14, 11), (11, 14), (5, 14), (2, 11)], STONE); i.poly([(3, 5.4), (13, 5.4), (12, 11.6), (4, 11.6)], ramp('020306 06080c 0a0e14'), rim=False)
    for x in (3, 5, 7, 9, 11): i.dots(BONE[4], (x, 5), (x + 1, 5), (x, 6), (x + 1, 6)).dots(BONE[3], (x + (x < 7), 7)).dots(STONE[1], (x + 1, 6))
    for x in (4, 6, 8, 10): i.dots(BONE[3], (x, 11), (x + 1, 11), (x, 10)).dots(BONE[4], (x + 1, 10))
    return i
def turn_around():                                              # a hooked stone sword with an eye in the guard
    i = Icon().path([(5, 11), (10, 6), (13, 2)], lambda f: 3.2 - 1.6 * f, STONE, t=.6).path([(11, 4), (14.4, 5.6)], lambda f: 1.9 - .8 * f, STONE); i.path([(1.6, 14.4), (4, 12)], 1.8, WOOD).path([(2.6, 9.2), (6.8, 13.4)], 2, STONE, t=-.4); return i.oval(3, 9.6, 6.6, 13.2, TEAL, t=.8).dots(BLACK, (4, 11), (5, 11)).dots(TEAL[4], (8, 7), (9, 6), (10, 5), (7, 8))
def boo_horn():
    i = Icon().path([(2.4, 11), (4.6, 13), (8.4, 12), (11, 8.6), (12, 4)], lambda f: 1.8 + 3.6 * f, STONE); i.oval(8.6, .8, 15.4, 5.2, ROCK, t=.4).oval(9.8, 1.6, 14.2, 4.4, ramp('020306 0c1a20 1c6a70 58e4d8')); return i.dots(TEAL[4], (6, 11), (7, 11), (9, 9), (9, 8)).dots(MOSS[3], (5, 13), (4, 12)).dots(GOLD[4], (2, 10), (3, 11))

def bottled_temper():
    i = Icon().oval(2.4, 5, 13.6, 15.4, LAVA, edge=STEEL[1], t=.2, grain=1).poly([(6, 2.6), (10, 2.6), (10, 6), (6, 6)], STEEL).path([(5.6, 2), (10.4, 2)], 2, WOOD); i.poly([(8, 8), (10.4, 12), (8.6, 13.4), (6, 12)], LAVA, rim=False, t=2); return i.dots(WHITE, (5, 8), (4, 9)).dots(EMBER[1], (5, 11), (6, 11), (10, 11), (11, 11), (5, 10), (11, 10), (7, 13), (8, 13), (9, 13))
def cooled_temper():
    i = Icon().poly([(1.6, 9), (4, 4), (8, 2), (12.6, 4), (14.4, 9), (12, 13.6), (5, 14)], EMBER, grain=.9)
    for p in ([(4, 6), (6.4, 8), (6, 11), (8, 13)], [(6.4, 8), (9.6, 7), (11, 4.4)], [(9.6, 7), (12, 10)]): i.path(p, 1.05, LAVA, rim=False, t=.9, cut=.35)
    return i.dots(LAVA[5], (6, 8), (9, 7))
def bellows():                                                  # toad sac leather
    i = Icon().poly([(3, 3), (8, 1.8), (13, 3), (14.6, 8), (13, 13), (8, 14.6), (3, 13), (1.4, 8)], ramp('4c1e08 8c4414 c87428 eca044 fcc878 fff0c4'), grain=.6)
    for x in (4, 6, 9, 11): i.dots(LAVA[1], (x, 5), (x, 6), (x, 7), (x, 9), (x, 10), (x, 11))
    return i.path([(3, 3), (8, 2.2), (13, 3)], 1.8, SKIN).path([(3, 13), (8, 14), (13, 13)], 1.8, SKIN)
def boiling_point():                                            # an axe with a lava edge
    i = Icon().path([(3, 14.6), (9.6, 4)], 2, WOOD); i.poly([(7, 2), (11, 1), (14.8, 4), (14.6, 9.6), (11.6, 11), (10.6, 7), (7.6, 6)], EMBER, t=.4); i.path([(12, 1.8), (14.4, 4.6), (14, 9.4), (12, 10.6)], 1.4, LAVA, rim=False, t=1.2, cut=.35); return i.poly([(6.4, 3), (9, 2), (9.6, 5.6), (7, 6)], EMBER, t=1).dots(LAVA[4], (10, 4), (11, 5), (4, 12))
def chili():
    i = Icon().path([(8, 1), (7, 3.4)], 1.4, GREEN); i.oval(2.4, 3, 13.6, 8.4, RED, t=.6, grain=1.1); i.poly([(1.4, 6.6), (14.6, 6.6), (13, 12), (10.6, 14.4), (5.4, 14.4), (3, 12)], EMBER).path([(2, 7), (14, 7)], 1.3, EMBER, t=2, rim=False); return i.dots(GOLD[4], (5, 5), (9, 4), (11, 5)).dots(GREEN[3], (7, 5), (10, 4)).dots(LAVA[3], (6, 10), (7, 11), (8, 10), (9, 11), (10, 10)).dots((225, 225, 225), (4, 1), (5, 2), (11, 0), (12, 1))

def contract():
    i = Icon().poly([(3, 2), (12.6, 1.4), (13.4, 13), (4, 14.4)], PAPER).path([(2.6, 2.6), (12.8, 1.8)], 1.9, PAPER, t=.8); 
    for y, a, b in ((4, 5, 11), (6, 5, 10), (8, 5, 11), (10, 5, 7)):
        for x in range(a, b): i.dots(PAPER[1] if (x + y) % 3 else HIDE[1], (x, y))
    return i.oval(8, 9, 13.4, 14.4, RED, t=.5).dots(GOLD[4], (10, 11), (11, 11), (10, 12)).dots(WHITE, (9, 10))
def gold_tooth(): return Icon().poly([(1.4, 4), (8, 2.4), (14.6, 4), (11.8, 8.6), (10, 12), (8.8, 15.4), (7.2, 15.4), (5.4, 11), (3.6, 7.4)], GOLD, grain=.3).poly([(1, 1.8), (4.6, 3), (8, 1.6), (11.4, 3), (15, 1.8), (14.4, 5), (10, 5.8), (8, 4.8), (5.6, 5.8), (1.6, 5)], HIDE, t=.8).dots(WHITE, (6, 7), (6, 8), (7, 9))
def hide(): return Icon().poly([(2, 2), (6, 3), (10, 2.2), (14, 3), (13.4, 7), (14.4, 11), (12.6, 14.4), (8, 13.4), (3, 14.4), (2.4, 10), (1.4, 6)], HIDE, grain=1).dots(HIDE[0], (4, 5), (5, 5), (8, 5), (9, 5), (6, 7), (7, 7), (10, 7), (11, 7), (4, 9), (5, 9), (8, 9), (9, 9), (6, 11), (7, 11), (10, 11)).dots(GOLD[4], (3, 3), (12, 4), (12, 13), (4, 13))
def interest():                                                 # a sword of shark teeth
    i = Icon().path([(5, 11), (13.4, 2.6)], 3, HIDE, t=.3)
    for k in range(4): x, y = 5.6 + k * 2, 8.8 - k * 2; i.poly([(x, y), (x + 1.7, y - 1.7), (x - .8, y - 2.6)], BONE, rim=False, t=.8); i.poly([(x + 1.6, y + 1.8), (x + 3.3, y + .1), (x + 4.2, y + 2.6)], BONE if k != 1 else GOLD, rim=False, t=.4)
    return i.path([(1.6, 14.4), (4.4, 11.6)], 1.8, WOOD).path([(2.6, 9), (7, 13.4)], 2.1, GOLD).dots(WHITE, (13, 2)).dots(GOLD[4], (1, 14))
def collector():                                                # a chain with a hook
    i = Icon()
    for k, (x, y) in enumerate(((2.6, 2.8), (5, 4.6), (7.2, 6.6))): i.hoop(x - 2, y - 1.8, x + 2.2, y + 2, 1.1, GOLD, t=.4 * (k % 2), cut=.4)
    return i.path([(9, 8), (12, 10), (13, 13), (10, 14.8), (6.8, 13.4), (6.4, 11)], lambda f: 2.4 - 1.1 * f, STEEL, t=.4).oval(7.4, 6.4, 11, 10, GOLD).dots(WHITE, (12, 10), (6, 10))

def collar():                                                   # Yesterday's Collar: two rings that disagree, and a pearl
    i = Icon().hoop(1, 1, 15, 12, 2, CAT, t=.8).hoop(3.4, .4, 12.6, 9, 1.2, PURPLE, t=1, cut=.4); i.dots(END[4], (1, 6), (14, 6), (3, 10), (12, 10), (8, 11)); return i.oval(5, 9, 11, 15.4, TEAL, t=1).dots(WHITE, (7, 11)).dots(CAT[1], (8, 12), (8, 13), (9, 12))
def echo_fur():
    i = Icon().poly([(4.6, 1.4), (11, 2.4), (15, 7), (13, 13), (7, 15), (4, 10)], PURPLE, t=-.4); i.poly([(2, 3), (8, 1.4), (12, 5), (12.6, 10), (8, 14), (2.6, 12), (1.2, 7)], CAT, grain=1); return i.dots(CAT[5], (5, 4), (6, 5), (8, 4), (4, 7), (5, 8), (8, 8), (9, 9), (6, 11), (7, 12)).dots(TEAL[4], (10, 6), (3, 10))
def twice_pearl(): return Icon().oval(6, 1, 15.2, 10.2, PURPLE, t=.2).oval(1, 5, 11, 15, TEAL, t=.6, grain=.3).dots(WHITE, (4, 8), (3, 9), (4, 9), (9, 3)).dots(CAT[1], (6, 9), (6, 10), (6, 11), (6, 12), (7, 10), (7, 11))
def double_take():                                              # a claw blade and its pale echo
    i = Icon().path([(7, 11), (12, 7.4), (15, 3)], lambda f: 2.4 - 1.5 * f, PURPLE, t=.6); i.path([(4.6, 11), (9, 7), (12, 1.6)], lambda f: 3.3 - 2 * f, ramp('1a1830 48466e 7c7aa4 b0aed0 dcdaf0 ffffff'), t=.4); return i.path([(1.6, 14.4), (4.2, 11.8)], 2, CAT).path([(2.4, 9.4), (6.6, 13.4)], 2, END).dots(TEAL[4], (4, 11), (5, 12), (7, 8), (9, 6))
def leftovers():                                                # a fish that was eaten already, and was not
    i = Icon().poly([(10.4, 8), (14.8, 3.6), (14.4, 8), (15, 12.4)], TEAL, t=-.2); i.poly([(1, 8), (4, 4.2), (8, 3.6), (12, 8), (8, 12.4), (4, 11.8)], TEAL, grain=.5); i.poly([(6, 3.4), (12.4, 7.4), (12.4, 8.6), (6, 12.6)], ramp('20142c 20142c 2c1c40'), rim=False); i.path([(6, 8), (14, 8)], 1, BONE, rim=False, t=.6)
    for x in (7, 9, 11): h = (13 - x) // 2; i.dots(BONE[4], *[(x, 8 - k) for k in range(1, h + 1)], *[(x, 8 + k) for k in range(1, h + 1)])
    return i.dots(BLACK, (3, 7)).dots(WHITE, (2, 6))
# Trophies, one from each fight.
def golden_molar():                                             # a mole's tooth, all gold
    i = Icon().poly([(3, 3.4), (5.4, 1.6), (8, 3), (10.6, 1.6), (13, 3.4), (13.2, 8), (12, 14.6), (10, 14.4), (8.6, 9.8), (7.4, 9.8), (6, 14.4), (4, 14.6), (2.8, 8)], GOLD, grain=.6, t=.2); return i.poly([(5, 5), (7.4, 4.6), (7, 7.4), (5, 7)], GEM, rim=False, t=.6).dots(RED[3], (10, 5), (11, 7)).dots(GOLD[5], (5, 2), (10, 2), (4, 4))
def stolen_glance():                                            # one stone eye, still looking
    i = Icon().poly([(.8, 8), (4, 3.6), (8, 2), (12, 3.6), (15.2, 8), (12, 12.4), (8, 14), (4, 12.4)], STONE, grain=.7); i.poly([(2.4, 8), (5, 5), (8, 4), (11, 5), (13.6, 8), (11, 11), (8, 12), (5, 11)], ramp('083038 b8d8d4 d4ece8 e8faf6 f4fffc ffffff'), t=.3)
    return i.oval(5, 4.8, 11, 11.2, TEAL, t=.2).oval(6.8, 6.4, 9.2, 9.6, ramp('04060a 0a1018 141c28'), rim=False).dots(WHITE, (9, 6)).dots(MOSS[3], (3, 11), (4, 12), (12, 4)).dots(MOSS[4], (3, 12))
def anger_issue():                                              # a mountain the size of a fist
    i = Icon().poly([(5.4, 4.6), (10.6, 4.6), (12.4, 9), (15, 14.4), (1, 14.4), (3.6, 9)], EMBER, grain=.9); i.oval(5, 3.4, 11, 6.4, LAVA, t=1); i.path([(7, 5), (6, 8.4), (7, 11), (5.4, 14)], 1.5, LAVA, rim=False, t=.9).path([(9.6, 5), (11, 9), (10.4, 11.4)], 1.2, LAVA, rim=False, t=.5)
    return i.path([(8, 3.8), (7.4, 1.4)], 1.3, LAVA, rim=False, t=1.4).dots(LAVA[4], (10, 1), (5, 2), (12, 3))
def bottomless_hat():                                           # a top hat with coins that never end
    i = Icon().oval(.8, 9.4, 15.2, 14.6, CAT, t=-.2); i.poly([(3.6, 2), (12.4, 2), (11.8, 11.6), (4.2, 11.6)], CAT, grain=.5, t=.3); i.poly([(4, 8.2), (12, 8.2), (11.9, 10.8), (4.1, 10.8)], PURPLE, rim=False, t=.2); i.oval(3.4, .8, 12.6, 4, ramp('040308 08060e 100c18'))
    i.oval(5, .4, 8.4, 3.2, GOLD, t=.5).oval(8, .2, 11.2, 3, GOLD, t=.9); return i.dots(GOLD[5], (6, 1), (9, 0)).dots(GOLD[4], (7, 9), (8, 9)).dots(GOLD[3], (13, 13), (2, 12))
def tenth_life():                                               # a paw print that burns
    i = Icon().poly([(8, .6), (11, 4), (14, 6), (14.6, 10.6), (12, 14.6), (8, 15.4), (4, 14.6), (1.4, 10.6), (2.4, 6), (5, 4)], PURPLE, grain=.5, t=-.3); i.oval(4.6, 8.2, 11.4, 13.4, TEAL, t=.6)
    for x, y in ((2.8, 6.4), (5.4, 3.8), (8.4, 3.8), (11, 6.4)): i.oval(x, y, x + 2.5, y + 3.2, TEAL, t=.9)
    return i.dots(WHITE, (6, 9), (6, 4), (9, 4)).dots(PURPLE[5], (8, 1), (13, 7), (2, 9))
ICONS = {'golden_molar': golden_molar, 'stolen_glance': stolen_glance, 'anger_issue': anger_issue, 'bottomless_hat': bottomless_hat, 'tenth_life': tenth_life,
         'nose_that_knows': nose, 'living_ore': living_ore, 'mole_velvet': velvet, 'seam_ripper': seam_ripper, 'way_up': way_up, 'peekaboo_hands': hands, 'watchful_stone': watchful_stone, 'borrowed_grin': grin, 'turn_around': turn_around, 'boo_horn': boo_horn,
         'bottled_temper': bottled_temper, 'cooled_temper': cooled_temper, 'toad_bellows': bellows, 'boiling_point': boiling_point, 'hothead_chili': chili, 'shady_contract': contract, 'gold_tooth': gold_tooth, 'repossessed_hide': hide, 'interest_rate': interest, 'debt_collector': collector,
         'yesterdays_collar': collar, 'echo_fur': echo_fur, 'twice_pearl': twice_pearl, 'double_take': double_take, 'leftovers': leftovers}
if __name__ == '__main__':
    import sys
    from PIL import Image
    s = Image.new('RGB', (6 * 136, 5 * 136), (120, 120, 124))
    for k, (n, f) in enumerate(ICONS.items()): im = Image.fromarray(f().img).resize((128, 128), 0); s.paste(im, (k % 6 * 136 + 4, k // 6 * 136 + 4), im)
    s.save(sys.argv[1])
