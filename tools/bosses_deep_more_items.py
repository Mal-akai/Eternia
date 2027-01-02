"""Item pictures for the bosses in tools/bosses_deep_more.py. All original."""
from icon_kit import Icon, ramp, star
import math
from bosses_deep_items import GOLD, BONE, WOOD, STEEL, GEM, PAPER, GREEN, CAT, PURPLE, END, WHITE, BLACK, EMBER, LAVA
RED = ramp('340a10 661a20 9c3430 c85c44 e89468 ffd0a0'); BLUE = ramp('06222a 0e464c 1e706c 44a492 84d0b4 ccf2d8'); HORN = ramp('20140f 46301f 7c583a b08858 dcb884 fae4bc'); IRON = ramp('121218 2a2a34 4a4a56 74747e a4a4aa dcdcdc')
SOUL = ramp('043840 0a6c7c 1cb0b8 5ce8e0 b4fff4 f4ffff'); LACE = ramp('38464c 64787e 94aaae c0d0d0 e4eee8 fdfffa'); ROSE = ramp('1c0812 441428 782440 ac4464 dc7c90 ffc0c4'); SAND = ramp('1a100d 3a281e 5f473a 84685a aa8c78 d2b8a0')
PINK = ramp('2a0c40 541c74 8c34a0 c05cc4 e894dc ffd8f4'); CLOTH = ramp('50606a 84949c b4c2c2 dce6e0 f4faf0 ffffff'); BERRY = ramp('702400 b85008 f09020 ffc850 ffe890 fffbd8'); STEM = ramp('0c2016 1a4028 306840 50945a 84c070 c4e8a0')
SLIME = ramp('143c14 2c7820 58b838 98ec50 d0ff90 f8ffe0'); SHELL = ramp('1a1028 36244e 5c4486 8868b4 b49cdc e8d8fc'); DARK = ramp('06080a 0c1014 141a20')

def spare_head():                                               # a blue head on a strap
    i = Icon().path([(2, 6), (3, 1.6), (8, .8), (13, 1.6), (14, 6)], 1.3, WOOD); i.poly([(3.4, 4.6), (12.6, 4.6), (13.4, 9), (12, 14), (8, 15.2), (4, 14), (2.6, 9)], BLUE, grain=.9); i.path([(3.6, 5.4), (1.4, 3.4), (1.6, 1.2)], lambda f: 2 - f, HORN)
    i.poly([(3.6, 6.4), (12.4, 6.4), (12, 8), (4, 8)], BLUE, t=1, rim=False); i.dots(DARK[0], (4, 8), (5, 8), (6, 8), (9, 8), (10, 8), (11, 8)).dots(SOUL[4], (5, 8), (10, 8)); i.oval(5.8, 8.6, 10.2, 12, BLUE, t=1).oval(6.6, 10, 9.4, 13, GOLD, t=.4).oval(7.3, 10.6, 8.7, 12.2, DARK, rim=False)
    return i.path([(5, 14), (4.4, 10.4)], lambda f: 1.9 - f * .8, BONE, t=.6).path([(11, 14), (11.6, 10.4)], lambda f: 1.9 - f * .8, BONE, t=.6)
def last_word():                                                # a speech bubble in stone, torn in two
    i = Icon().poly([(1, 3), (8.6, 1.4), (7.4, 5), (9, 7.6), (7.2, 11.6), (5.4, 11.8), (3, 15), (3.2, 11.4), (1, 10.6)], RED, grain=.6, t=.3); i.poly([(9.8, 1.4), (15, 3), (15, 10.6), (13, 11.4), (13, 15), (10.4, 11.8), (8.6, 11.6), (10.4, 7.6), (8.8, 5)], BLUE, grain=.6, t=.3)
    return i.dots(GOLD[4], (3, 5), (3, 6), (3, 7), (3, 9), (4, 5), (5, 5)).dots(GOLD[4], (12, 5), (12, 6), (12, 7), (12, 9), (13, 5), (11, 5))
def stubborn_hide():
    i = Icon().poly([(2, 2.4), (5, 1.4), (8.2, 3), (8.2, 13.2), (5, 14.8), (3, 13.4), (1.4, 14), (2.6, 9)], RED, grain=1); i.poly([(8, 3), (11, 1.4), (14, 2.4), (13.4, 9), (14.6, 14), (13, 13.4), (11, 14.8), (8, 13.2)], BLUE, grain=1)
    for y in (4, 6, 8, 10, 12): i.dots(GOLD[4], (7, y), (8, y)).dots(GOLD[2], (6, y))
    return i.dots(RED[5], (4, 4), (5, 6), (3, 8)).dots(BLUE[5], (11, 4), (12, 7), (10, 9))
def split_horn():
    i = Icon().path([(6.4, 14.4), (3, 11), (2, 6), (4.4, 2)], lambda f: 4.6 - 3.4 * f, HORN, t=.2); i.path([(9.6, 14.4), (13, 11), (14, 6), (11.6, 2)], lambda f: 4.6 - 3.4 * f, HORN, t=-.3); i.poly([(4, 11.6), (8, 15.4), (12, 11.6), (12, 14), (8, 15.8), (4, 14)], GOLD); return i.dots(HORN[1], (2, 7), (2, 9), (13, 7), (13, 9), (3, 11), (12, 11)).dots(RED[3], (7, 14)).dots(BLUE[3], (8, 14))
def yea_or_nay():                                               # a double axe with two opinions
    i = Icon().path([(2.4, 14.6), (11.4, 3.4)], 1.9, WOOD); i.poly([(8.6, 6.4), (4.6, 5.6), (3.6, 1.4), (7, .8), (10.6, 3.2)], RED, t=.7); i.poly([(9.6, 7.2), (11.4, 11.4), (15, 11.8), (15.4, 8), (12.6, 4.8)], BLUE, t=.5)
    i.path([(4, 5), (3.2, 2.4), (4, 1)], 1, HORN, rim=False, t=1.4, cut=.35).path([(11.4, 11.4), (14, 12), (15.4, 11)], 1, HORN, rim=False, t=1.4, cut=.35); i.oval(8, 3, 12.2, 7.2, GOLD, t=.4); return i.dots(DARK[1], (9, 4), (10, 5)).dots(GOLD[4], (2, 13))
def humble_pie():
    i = Icon().oval(1, 7, 15, 14.6, STEEL, t=-.3); i.oval(1.6, 4.4, 14.4, 12.6, HORN, grain=.8, t=.4); i.poly([(8, 8), (15, 6), (14.4, 11), (10.4, 13)], RED, t=-.5, grain=1); i.poly([(8, 8), (10.6, 12.6), (10.4, 14), (8, 9.6)], HORN, t=-.6, rim=False)
    for x, y in ((4, 6), (6, 5), (4, 9), (7, 10), (9, 5)): i.dots(HORN[1], (x, y))
    return i.path([(6, 3.6), (5, 2.4), (6, 1)], .8, LACE, rim=False, cut=.3).path([(9, 3.4), (10, 2), (9, .6)], .8, LACE, rim=False, cut=.3).dots(HORN[5], (3, 7), (8, 5))

def till_death():                                               # two rings on one chain
    i = Icon().hoop(.8, 1, 9.6, 9.8, 1.9, GOLD, t=.2); i.hoop(6.4, 6, 15.2, 14.8, 1.9, STEEL, t=.3); i.poly([(3.6, 0), (6.6, 0), (7.4, 2), (5.2, 4), (3, 2)], SOUL, t=.8); i.oval(12, 11, 15.6, 15, ROSE, t=.6); return i.dots(WHITE, (4, 1), (13, 12)).dots(SOUL[4], (8, 9), (9, 8), (7, 7))
def cold_bouquet():
    i = Icon().poly([(6, 9), (10, 9), (9, 15.4), (7, 15.4)], STEM).path([(5.4, 11.4), (10.6, 11.4)], 1.6, LACE)
    for x, y, t in ((1.2, 3.4, -.2), (9.6, 3.6, -.1), (3, .8, .3), (7.8, .6, .2), (5.2, 4, .7)): i.oval(x, y, x + 5.4, y + 5.2, ROSE, t=t, grain=1)
    return i.dots(SOUL[4], (3, 5), (12, 6), (5, 3), (10, 2), (7, 6)).dots(SOUL[2], (4, 6), (11, 5), (8, 6)).dots(LACE[4], (5, 13), (10, 13), (11, 14))
def soul_lace():
    i = Icon().poly([(1, 3), (4, 1.6), (7, 3), (10, 1.6), (13, 3), (15, 2.4), (14, 8), (15, 13), (12.6, 12), (10, 14.6), (8, 12.6), (5.6, 14.8), (3.6, 12.4), (1, 13.4), (2, 8)], LACE, grain=.4, t=.2)
    for x, y in ((4, 5), (8, 5), (11, 5), (6, 8), (10, 8), (4, 10), (8, 11), (12, 10)): i.dots(SOUL[1], (x, y)).dots(SOUL[3], (x, y + 1) if y < 10 else (x, y))
    return i
def tarnished_vow():
    i = Icon().hoop(1.6, 3.6, 13.4, 15, 2.6, GOLD, t=-.6, grain=1.2); i.poly([(5, 0), (10, 0), (11.4, 2.6), (7.6, 6), (3.8, 2.6)], SOUL, t=-.2); return i.dots(BLUE[3], (2, 9), (3, 11), (12, 10), (10, 13), (5, 13)).dots(WHITE, (6, 1)).dots(DARK[1], (8, 3), (8, 2), (9, 4))
def heartbreaker():                                             # a blade out of half a heart
    i = Icon().path([(5, 11), (9, 7), (14.4, 1.4)], lambda f: 3.4 - 1.8 * f, LACE, t=.3); i.path([(6.4, 9.8), (13, 3)], .9, SOUL, rim=False, t=1, cut=.35); i.path([(1.6, 14.4), (4.4, 11.6)], 1.8, ROSE, t=-.4); i.poly([(1.4, 8), (4, 7.2), (5.6, 9), (8.4, 10.6), (8.6, 13.2), (7.4, 14.6), (6, 12), (3.4, 10.4)], ROSE, t=.6); return i.dots(SOUL[4], (5, 10), (5, 11)).dots(WHITE, (14, 1)).dots(GOLD[4], (1, 14))
def runaway_veil():
    i = Icon().poly([(3, 3), (8, 1), (13, 3), (14, 8), (15.4, 14), (12.4, 12.6), (10, 15), (7.4, 12.6), (4.6, 15), (3, 12), (.6, 13.4), (2, 8)], SOUL, grain=.4, t=-.6)
    for a, b in (((5, 4), (4, 12)), ((8, 3.4), (8, 12)), ((11, 4), (12, 12))): i.path([a, b], .8, SOUL, rim=False, t=1.3, cut=.35)
    for x, y in ((2.2, 1.6), (5, .6), (8, .6), (10.8, 1.6)): i.oval(x, y, x + 3, y + 3, ROSE, t=.5)
    return i.dots(LACE[5], (6, 8), (10, 7))

def second_aid():                                               # a satchel with a flower where others have a cross
    i = Icon().path([(5, 5), (6, 2), (10, 2), (11, 5)], 1.5, STEM); i.poly([(1.4, 5), (14.6, 5), (15, 13.6), (13.4, 15), (2.6, 15), (1, 13.6)], CLOTH, grain=.3); i.path([(1.6, 6.6), (14.4, 6.6)], 1.4, PINK, rim=False)
    for k in range(5): g = k * math.tau / 5; i.oval(8 + 2 * math.sin(g) - 1.5, 10.6 - 2 * math.cos(g) - 1.5, 8 + 2 * math.sin(g) + 1.5, 10.6 - 2 * math.cos(g) + 1.5, PINK, rim=False, t=.7)
    return i.oval(7, 9.6, 9, 11.6, BERRY, rim=False, t=.6).dots(GOLD[4], (4, 6), (11, 6)).dots(CLOTH[1], (2, 13), (13, 13))
def clean_bill():
    i = Icon().poly([(2, 1.6), (13, 1.6), (13.6, 15), (2.4, 15)], WOOD, grain=.6); i.poly([(3.4, 3.4), (11.8, 3.4), (12.2, 13.8), (3.8, 13.8)], CLOTH, t=.4); i.poly([(5, .6), (10, .6), (10.6, 3.4), (4.4, 3.4)], PINK)
    for y, b in ((5, 11), (7, 9), (9, 10)): i.dots(CLOTH[1], *[(x, y) for x in range(5, b)])
    return i.path([(6, 11.4), (8, 13.4), (13.4, 6.4)], 1.5, GREEN, t=.9)
def petal():
    i = Icon().poly([(8, .6), (12, 4), (13.4, 9), (11, 13), (8, 15.4), (5, 13), (2.6, 9), (4, 4)], PINK, grain=.5); i.path([(8, 14), (8, 8), (8, 3)], .9, PINK, rim=False, t=1.6, cut=.35).path([(8, 11), (5, 7)], .8, PINK, rim=False, t=1.2, cut=.35).path([(8, 11), (11, 7)], .8, PINK, rim=False, t=-1, cut=.35); return i.dots(PINK[5], (6, 4), (5, 6)).dots(BERRY[4], (8, 13), (7, 12), (9, 12))
def bandage_vine():
    i = Icon().oval(1.4, 3.6, 12.4, 14.6, CLOTH, t=.1).hoop(3, 5.2, 10.8, 13, .9, CLOTH, rim=False, t=-1.6, cut=.35).hoop(5, 7.2, 8.8, 11, .9, CLOTH, rim=False, t=-1.6, cut=.35); i.path([(10.6, 5), (14, 6.4), (14.4, 11), (13, 14.4)], 2.2, CLOTH, t=.4); i.path([(3, 5), (1.6, 2.6), (4.6, 1), (8, 2.6), (11, 1.4)], 1.1, STEM, t=.6); return i.dots(GREEN[4], (4, 2), (9, 1), (2, 4)).dots(PINK[3], (12, 2), (4, 12)).dots(CLOTH[1], (3, 8), (4, 6), (9, 12), (10, 10), (13, 9), (13, 11))
def bedside():                                                  # a syringe of a sword
    i = Icon().path([(9, 7), (15, 1)], lambda f: 1.9 - 1.2 * f, STEEL, t=.9); i.path([(4.6, 11.4), (10, 6)], 4.2, ramp('28505c 447c88 70a8b0 a4d2d2 d8f4ee ffffff'), t=.1); i.path([(5.6, 10.4), (9, 7)], 2.1, PINK, rim=False, t=.9); i.path([(1.8, 14.2), (4, 12)], 1.5, CLOTH); i.path([(.8, 12.8), (3.2, 15.2)], 1.8, PINK).path([(2.8, 9.4), (6.6, 13.2)], 1.8, PINK, t=.4); return i.dots(WHITE, (6, 8), (7, 7), (14, 1)).dots(DARK[1], (7, 11), (9, 9))
def placebo():
    i = Icon().poly([(4, 5), (12, 5), (13.4, 7), (13.4, 14), (12, 15.4), (4, 15.4), (2.6, 14), (2.6, 7)], BERRY, t=-.2); i.poly([(3.6, 1), (12.4, 1), (12.4, 4.8), (3.6, 4.8)], CLOTH); i.poly([(2.8, 7.6), (13.2, 7.6), (13.2, 12.8), (2.8, 12.8)], CLOTH, rim=False, t=.4); return i.oval(5, 8.2, 8.4, 12, PINK, t=.5).oval(8, 8.2, 11.4, 12, CLOTH, t=1).dots(CLOTH[1], (5, 2), (7, 2), (9, 2), (11, 2), (5, 3), (7, 3), (9, 3), (11, 3)).dots(WHITE, (4, 6), (6, 9))

def snail_mail():                                               # a letter in a shell
    i = Icon().poly([(.8, 6), (11.4, 4.6), (12.6, 13.2), (2, 14.8)], PAPER, t=.4); i.path([(1, 6.2), (7, 10.4), (11.4, 4.8)], 1, PAPER, rim=False, t=-1.6, cut=.35); i.oval(7, 1, 15.6, 9.6, SHELL, t=.3); i.path([(11.4, 5.2), (12.8, 4.6), (12.6, 6.8), (10.4, 7), (9.4, 4.6), (11, 2.8), (13.6, 3)], 1, END, rim=False, t=.3, cut=.35); i.oval(5, 10, 9, 14, SLIME, t=.4); return i.dots(WHITE, (6, 11), (9, 2)).dots(SLIME[3], (10, 13), (11, 14))
def house_key():
    i = Icon().hoop(1, .8, 9.4, 9.2, 2.3, GOLD, t=.3); i.path([(7.6, 7.6), (14, 14)], 2.1, GOLD); i.path([(11.4, 11.4), (13.4, 9.4)], 1.7, GOLD, t=.4).path([(13.4, 13.4), (15.2, 11.6)], 1.7, GOLD, t=.4); i.oval(3.2, 3, 7.2, 7, SHELL, t=.6); return i.dots(END[4], (5, 4), (4, 5), (5, 5)).dots(SLIME[3], (2, 9), (2, 10), (9, 12), (9, 13)).dots(SLIME[4], (2, 11))
def void_slime():
    i = Icon().poly([(3, 4), (8, 2), (13, 4), (14.6, 9), (13, 13), (11.6, 12.4), (10.8, 15.4), (9, 13.4), (6, 13.6), (4.8, 15), (3.8, 12.8), (1.4, 11), (1.6, 7)], SLIME, grain=.5); i.poly([(4, 6), (7, 4.6), (9, 6), (12, 5), (12, 9), (10.4, 11), (7, 10.4), (4.4, 11)], CAT, t=-.2, rim=False, grain=1); return i.dots(WHITE, (3, 5), (4, 4), (9, 8)).dots(PURPLE[4], (6, 9), (10, 6), (7, 6), (11, 9))
def half_eaten():                                               # a blade with bite marks
    i = Icon().poly([(3, 10), (9.4, 3.6), (10.4, 5.6), (12.2, 5), (12, 7.2), (6.4, 13.4)], STEEL, t=.5); i.path([(4.4, 11.6), (10.6, 5.4)], .8, STEEL, rim=False, t=1.8, cut=.35); i.path([(1.2, 15), (3.4, 12.8)], 1.6, WOOD).path([(1.8, 10), (6.4, 14.6)], 1.9, GOLD); i.poly([(9, 4), (11, 2.6), (13.6, 3.8), (13, 7.4), (11.6, 9), (11.6, 6.6)], SLIME, t=.4); return i.dots(WHITE, (11, 3)).dots(SLIME[3], (12, 10), (12, 12))
def sticky():                                                   # a sword that drips
    i = Icon().path([(5, 11), (14.2, 1.8)], lambda f: 3.5 - 1.5 * f, STEEL, t=.5); i.path([(7, 8.4), (11, 5), (14, 3)], lambda f: 1.9 - f, SLIME, t=.8, rim=False); i.path([(9, 8), (9.4, 11)], 1.4, SLIME, t=.3).path([(12, 5), (12.4, 8.6)], 1.1, SLIME, t=.5); i.path([(1.6, 14.4), (4.4, 11.6)], 1.9, SHELL).path([(2.4, 8.8), (7.2, 13.6)], 2.1, END); return i.dots(WHITE, (13, 2), (9, 9)).dots(PURPLE[4], (4, 11), (5, 11)).dots(SLIME[3], (9, 13))
def lost_found():                                               # a shell box full of odds and ends
    i = Icon().path([(5, 8), (3, 1.6)], 1.5, WOOD).path([(1.6, 2.8), (4.8, 1.4)], 2, STEEL); i.path([(8, 8), (9, 1)], 1.9, STEEL, t=.6).path([(7, 4.6), (10.8, 5)], 1.3, GOLD); i.hoop(10, 2.6, 15, 7.6, 1.4, GOLD); i.poly([(1, 7), (15, 7), (13.6, 15), (2.4, 15)], SHELL, grain=.5); i.poly([(.8, 6.4), (15.2, 6.4), (15, 9), (1, 9)], END, t=.2); return i.oval(6, 9.4, 10, 13.4, PURPLE, t=.7).dots(WHITE, (7, 10)).dots(SLIME[3], (3, 9), (3, 10), (3, 11), (12, 9), (12, 10))
ICONS = {'spare_head': spare_head, 'final_say': last_word, 'stubborn_hide': stubborn_hide, 'split_horn': split_horn, 'yea_or_nay': yea_or_nay, 'humble_pie': humble_pie, 'till_death': till_death, 'cold_bouquet': cold_bouquet, 'soul_lace': soul_lace, 'tarnished_vow': tarnished_vow, 'heartbreaker': heartbreaker, 'runaway_veil': runaway_veil,
         'second_aid_kit': second_aid, 'clean_bill': clean_bill, 'nightshade_petal': petal, 'bandage_vine': bandage_vine, 'bedside_manner': bedside, 'placebo': placebo, 'snail_mail': snail_mail, 'house_key': house_key, 'void_slime': void_slime, 'half_eaten_blade': half_eaten, 'sticky_fingers': sticky, 'lost_and_found': lost_found}
if __name__ == '__main__':
    import sys
    from PIL import Image
    s = Image.new('RGB', (6 * 136, 4 * 136), (120, 120, 124))
    for k, (n, f) in enumerate(ICONS.items()): im = Image.fromarray(f().img).resize((128, 128), 0); s.paste(im, (k % 6 * 136 + 4, k // 6 * 136 + 4), im)
    s.save(sys.argv[1])
