"""Icons of what the sea and ice bosses drop, and of what is made from it. Used by bosses_sea.py. All art here is original."""
from PIL import Image, ImageDraw
from sculpt import ramp, rnd

T = {'skin': ramp('1a2018 2b3524 414f33 5d6f45 7d8f5a a0ad77 c5cc9c'), 'lip': ramp('3d3526 5f5238 86754e ac996a cfbd8d eadcb2'), 'gum': ramp('3a0f1e 66202f 983f4a c46a6c e39c94 f8cdbd'), 'wood': ramp('24160e 3e2717 5c3c24 7d5635 9f744a c09765'),
     'steel': ramp('1c2228 3a444c 64707a 94a0a8 c5cfd4 f2f6f7'), 'jelly': ramp('2a1458 5527a0 8450d4 b382f2 dcc0ff f8ecff'), 'rim': ramp('6a1f58 a83c8a d868ac f79cca ffd0e6 fff4f9'), 'volt': ramp('0c4a80 1890d0 3cc8ff 90ecff d4faff ffffff'), 'thread': ramp('3a2478 5a3aa8 8662d4 b294ec dcc8fc ffffff'),
     'shell': ramp('0c2f2c 145048 1f7564 349c7c 5cc294 a4e8bc e0fce4'), 'blue': ramp('0e1c52 183484 2454b4 3c80dc 74b8f6 c4e6ff'), 'hot': ramp('5a1408 922410 cc3e18 f0662c fca058 ffdca4'), 'glove': ramp('40060f 7c0e1e b41a2c dc3440 f87074 ffc0b8'), 'tape': ramp('6a6254 9a9280 c4bea8 e2decc f6f4ea ffffff'), 'gold': ramp('4a2e08 8e6014 c89024 f0c044 fee488 fffbe0'), 'fan': ramp('3a1478 6424ac 9440d0 c46ce8 eab0f8 fff0ff'),
     'fur': ramp('1c1a2c 343250 50527a 767ca0 a4afc8 d6e2ee'), 'snow': ramp('5a7098 86a0c4 b0c8e0 d4e6f2 eef8fc ffffff'), 'ice': ramp('164a7c 2a78b4 4ca4d8 80ccf0 bcecfc f4feff'), 'cloth': ramp('420c16 7a1824 b02c3a d8565a f4908a ffd0c4'), 'horn': ramp('2a2430 52484e 7e7272 aaa09e d8d0c6 f8f4ea'),
     'hide': ramp('0c1a2c 16304c 23496e 366a94 64a0c4 b0d8ea'), 'dark': ramp('08060c 14101a 241c2e 3a3048 54486a 746890'), 'amber': ramp('6a3406 a8600c e0921c ffc040 ffe488 fffbe0'), 'glass': ramp('5a7484 88a4b2 b4ccd6 d6e8ee f0fafc ffffff')}

class Icon:
    """A 32x32 picture from parts, whose corners are given on a 16x16 grid. Every part is lit from the upper left and keeps a dark edge."""
    def __init__(self): self.im = Image.new('RGBA', (32, 32))
    def image(self): return self.im
    def part(self, tones, *shapes, t=0, rim=1, grain=0):
        m = Image.new('L', (32, 32)); d = ImageDraw.Draw(m); tones = T[tones]; top = len(tones) - 1
        for s in shapes:
            if s[0] == 'o': b = s[1]; d.ellipse((b[0] * 2, b[1] * 2, b[2] * 2 + 1, b[3] * 2 + 1), fill=255)
            elif s[0] == 'l': q = [(x * 2 + .5, y * 2 + .5) for x, y in s[1]]; w = 2 * (s[2] if len(s) > 2 else 1); d.line(q, fill=255, width=w, joint='curve'); [d.ellipse((x - w / 2 + .5, y - w / 2 + .5, x + w / 2 - .5, y + w / 2 - .5), fill=255) for x, y in q]
            elif s[0] == 'r': b = s[1]; d.rectangle((b[0] * 2, b[1] * 2, b[2] * 2 + 1, b[3] * 2 + 1), fill=255)
            else: d.polygon([(x * 2 + .5, y * 2 + .5) for x, y in s[1]], fill=255)
        on = lambda x, y: 0 <= x < 32 and 0 <= y < 32 and m.getpixel((x, y)) > 0
        for y in range(32):
            for x in range(32):
                if not on(x, y): continue
                a = next(k for k in range(1, 34) if not on(x - k, y - k)); b = next(k for k in range(1, 34) if not on(x + k, y + k)); v = 1 + (top - 1.2) * (b / (a + b)) + t + (rnd(x // 2, y // 2, grain) - .5) * (1.6 if grain else .5)
                if rim and not (on(x + 1, y) and on(x, y + 1)): v = min(v, .6 + .5 * (t > 0))
                elif rim and not (on(x - 1, y) and on(x, y - 1)): v = max(v - .3, top - 1.6 + t)
                self.im.putpixel((x, y), tones[max(0, min(top, round(v)))])
        return self
    def dots(self, tones, n, *at):
        for x, y in at:
            for i, j, k in ((0, 0, 0), (1, 0, 0), (0, 1, 0), (1, 1, 1)): self.im.putpixel((x * 2 + i, y * 2 + j), T[tones][max(0, n - k)])
        return self

def icons():
    o, l, r, p = (lambda *b: ('o', b)), (lambda *q, w=1: ('l', q, w)), (lambda *b: ('r', b)), (lambda *q: ('p', q)); out = {}
    def new(name): out[name] = Icon(); return out[name]
    # Gulpepper
    new('gulpepper_whisker').part('lip', l((2, 14), (4, 9), (8, 6), (12, 4), (14, 1), w=2), t=.6).part('lip', l((1, 12), (5, 13), (9, 11), (13, 12)), t=-.5, rim=0).dots('gum', 3, (2, 14), (3, 14), (1, 13))
    new('second_stomach').part('gum', o(2, 4, 13, 14), p((5, 2), (8, 1), (9, 6), (6, 6))).part('gum', o(4, 6, 8, 10), t=1.4, rim=0).dots('gum', 1, (9, 9), (10, 10), (8, 12), (11, 8)).part('rim', l((5, 1), (8, 1)), t=1)
    new('spit_take').part('skin', p((1, 5), (4, 2), (11, 2), (14, 5), (14, 11), (11, 14), (4, 14), (1, 11))).part('lip', o(3, 3, 12, 12)).part('dark', o(5, 5, 10, 10), t=-.6).part('gum', p((6, 9), (9, 9), (9, 11), (6, 11)), t=.6, rim=0).dots('tape', 4, (5, 6), (7, 5), (9, 5), (10, 7)).dots('amber', 4, (3, 3), (12, 3)).dots('dark', 0, (2, 3), (13, 3)).part('lip', l((1, 7), (0, 10)), l((14, 7), (15, 10)), rim=0)
    new('whisker_rod').part('wood', l((2, 14), (12, 3), w=2)).part('lip', l((9, 5), (13, 2)), t=1, rim=0).part('thread', l((13, 2), (14, 9)), t=1, rim=0).part('glove', r(13, 9, 14, 11)).dots('steel', 4, (14, 12), (13, 13)).part('steel', r(4, 9, 6, 11))
    new('hearty_gumbo').part('wood', p((1, 7), (14, 7), (12, 13), (4, 13))).part('amber', o(2, 5, 13, 9), t=-.4).part('skin', p((6, 6), (9, 2), (12, 3), (9, 7)), t=.6).dots('gum', 3, (4, 7), (5, 7)).dots('shell', 5, (10, 8), (7, 8))
    # Voltaire
    new('storm_jelly').part('jelly', p((3, 4), (11, 3), (14, 7), (13, 12), (8, 14), (2, 12), (1, 8))).part('volt', l((8, 5), (6, 8), (9, 9), (7, 12)), t=1, rim=0).dots('jelly', 5, (4, 6), (5, 5), (4, 7))
    new('stinging_thread').part('thread', l((3, 2), (6, 5), (4, 9), (8, 11), (12, 8), w=2), t=.4).part('volt', o(1, 1, 4, 4), o(11, 5, 14, 8), t=.6).part('thread', l((8, 12), (11, 14)), rim=0)
    new('live_wire').part('steel', l((2, 14), (5, 11), w=3)).part('gold', r(5, 9, 7, 11)).part('thread', l((6, 9), (9, 9), (11, 7), (9, 4), (12, 2), w=2), t=.6).part('volt', o(11, 0, 15, 4), t=.8).dots('volt', 4, (12, 7), (8, 6), (7, 3), (14, 6))
    new('jelly_pad').part('rim', o(1, 7, 14, 14)).part('jelly', o(2, 5, 13, 11), t=.6).part('volt', o(6, 6, 9, 8), t=.8, rim=0).dots('rim', 4, (4, 8), (11, 8)).part('thread', l((3, 3), (3, 1)), l((7, 3), (7, 0)), l((11, 3), (11, 1)), t=1, rim=0)
    new('bottled_bolt').part('glass', p((6, 3), (9, 3), (9, 6), (13, 10), (12, 14), (3, 14), (2, 10), (6, 6))).part('volt', p((8, 6), (5, 10), (7, 10), (6, 13), (10, 9), (8, 9), (9, 6)), t=.8, rim=0).part('wood', r(6, 1, 9, 2), t=1)
    # Southpaw
    new('rainbow_chitin').part('shell', p((3, 2), (12, 1), (14, 6), (9, 8), (1, 7))).part('blue', p((2, 7), (13, 6), (13, 10), (8, 12), (2, 11))).part('hot', p((4, 11), (12, 10), (10, 14), (5, 14))).dots('fan', 3, (5, 4), (9, 3)).dots('gold', 4, (4, 9), (10, 8))
    new('champions_tape').part('tape', o(2, 2, 12, 12)).part('dark', o(5, 5, 9, 9), t=-.4).part('tape', p((10, 9), (14, 12), (12, 14), (8, 11)), t=.4).dots('glove', 3, (4, 4), (10, 4), (4, 10))
    new('left_hook').part('tape', p((10, 10), (14, 12), (12, 15), (8, 13))).part('glove', p((2, 4), (6, 1), (11, 2), (13, 6), (12, 11), (8, 13), (3, 11), (1, 7))).part('glove', p((8, 9), (11, 7), (13, 9), (10, 12)), t=.7).part('gold', r(2, 4, 3, 5), r(1, 7, 2, 8), r(3, 10, 4, 11), t=.6).dots('volt', 4, (0, 2), (1, 1), (0, 11), (5, 0))
    new('chitin_knuckles').part('shell', p((2, 6), (5, 3), (12, 3), (14, 7), (12, 12), (4, 12))).part('dark', o(5, 6, 10, 10), t=-.6).part('gold', o(1, 2, 4, 5), o(5, 1, 8, 4), o(9, 1, 12, 4), t=.5).part('tape', r(5, 11, 11, 13))
    new('smelling_salts').part('glass', p((4, 5), (11, 5), (13, 8), (12, 14), (3, 14), (2, 8))).part('hot', r(4, 9, 11, 13), t=.6).part('gold', r(5, 2, 10, 4)).dots('volt', 4, (7, 0), (10, 0), (12, 2)).dots('tape', 5, (5, 7), (4, 8))
    # Brrtha
    new('frost_wool').part('fur', p((3, 3), (7, 1), (12, 3), (14, 8), (12, 13), (6, 14), (1, 11), (1, 6)), grain=3).part('snow', p((5, 3), (10, 3), (12, 7), (7, 8), (3, 7)), t=.2, rim=0, grain=5).dots('ice', 4, (4, 10), (10, 11), (11, 5), (7, 12))
    new('glacier_shard').part('ice', p((9, 0), (13, 5), (9, 14), (6, 12), (5, 6))).part('ice', p((4, 7), (6, 12), (4, 14), (1, 11)), t=-.4).part('ice', p((12, 7), (14, 10), (12, 14), (10, 12)), t=.5).dots('ice', 5, (8, 3), (8, 4), (7, 6))
    new('cold_shoulder').part('ice', p((1, 9), (4, 4), (10, 3), (14, 8), (14, 12), (9, 10), (2, 13))).part('ice', p((4, 5), (4, 0), (7, 4)), p((8, 4), (11, 0), (11, 5)), t=.6).part('fur', p((2, 12), (9, 10), (14, 12), (13, 15), (3, 15)), grain=7).part('cloth', l((3, 11), (9, 9), (14, 11)), t=.5, rim=0)
    new('brrthas_scarf').part('cloth', o(2, 2, 13, 9)).part('dark', o(5, 4, 10, 6), t=-.5).part('cloth', p((8, 7), (12, 7), (13, 13), (9, 14)), t=.5).part('snow', l((9, 11), (13, 10)), l((4, 8), (4, 3)), rim=0).dots('snow', 5, (9, 15), (11, 15), (13, 14))
    new('snow_globe').part('wood', p((3, 12), (12, 12), (14, 15), (1, 15))).part('glass', o(2, 1, 13, 12), t=-.3).part('snow', p((3, 9), (7, 8), (12, 9), (10, 12), (5, 12)), rim=0).part('shell', p((7, 3), (10, 9), (5, 9)), t=-.5, rim=0).dots('snow', 5, (5, 4), (10, 5), (4, 6), (8, 2), (11, 7))
    # Finn
    new('icebound_tooth').part('ice', p((3, 1), (12, 2), (12, 6), (6, 15), (5, 9)), t=.3).part('gum', p((3, 1), (12, 2), (12, 4), (3, 4)), t=-.2).dots('ice', 5, (6, 6), (6, 7), (7, 9))
    new('shark_hide').part('hide', p((2, 2), (5, 4), (10, 4), (13, 2), (14, 6), (12, 8), (13, 13), (8, 12), (3, 14), (1, 11), (3, 8), (1, 5)), grain=4).part('snow', p((5, 9), (10, 9), (9, 12), (5, 12)), rim=0).dots('hide', 5, (5, 6), (8, 5), (10, 7))
    new('thin_ice').part('ice', p((2, 13), (4, 6), (11, 1), (11, 7), (14, 13))).part('ice', p((6, 7), (10, 3), (10, 12), (5, 12)), t=1, rim=0).part('hide', r(1, 13, 14, 14)).dots('volt', 5, (3, 4), (13, 5), (2, 9))
    new('ice_breaker').part('wood', l((1, 14), (5, 10), w=2)).part('hide', p((3, 8), (8, 13), (7, 14), (2, 9))).part('ice', p((5, 9), (12, 1), (15, 0), (14, 4), (7, 11)), t=.4).part('ice', p((7, 5), (6, 3), (9, 4)), p((11, 9), (13, 9), (11, 6)), t=.8)
    new('ice_skates').part('hide', p((3, 1), (8, 1), (8, 7), (13, 9), (13, 11), (3, 11))).part('snow', r(3, 1, 8, 2), t=.3).part('steel', p((1, 13), (14, 13), (15, 11), (14, 14), (2, 14)), t=.5).part('steel', r(4, 11, 5, 13), r(10, 11, 11, 13)).dots('cloth', 3, (7, 4), (6, 6), (8, 8))
    # Trophies
    new('lucky_lure').part('steel', l((8, 0), (8, 3))).part('glove', o(5, 2, 10, 9)).part('tape', o(6, 6, 9, 10), t=.4, rim=0).part('steel', l((8, 10), (8, 13), (5, 14), (4, 12)), l((8, 12), (11, 14), (12, 12)), t=.6).part('fan', p((3, 5), (5, 4), (5, 8)), p((11, 4), (13, 5), (11, 8)), t=.5).dots('tape', 5, (6, 4)).dots('dark', 1, (9, 5))
    new('pocket_storm').part('fur', o(1, 3, 8, 9), o(5, 1, 12, 8), o(8, 4, 14, 9), t=.3).part('fur', r(2, 7, 13, 9), t=-.2).part('volt', p((8, 8), (11, 8), (9, 11), (11, 11), (6, 15), (8, 12), (6, 12)), t=1, rim=0).dots('volt', 2, (3, 11), (2, 13), (12, 11), (13, 13), (4, 14))
    new('champions_belt').part('glove', p((0, 6), (4, 5), (12, 5), (15, 6), (15, 11), (12, 11), (4, 11), (0, 11)), t=-.4).part('gold', o(4, 2, 11, 13), t=.3).part('blue', o(6, 5, 9, 10), t=.5).part('gold', o(0, 7, 2, 10), o(13, 7, 15, 10)).dots('gold', 5, (6, 3), (5, 5)).dots('hot', 3, (7, 3), (8, 12))
    new('frozen_horn').part('horn', p((1, 11), (4, 8), (9, 7), (12, 4), (13, 0), (15, 5), (13, 10), (8, 13), (4, 15)), t=-.2).part('ice', p((9, 7), (12, 4), (13, 0), (15, 5), (13, 9), (10, 10)), t=.5).part('snow', p((1, 11), (4, 8), (6, 14), (4, 15))).dots('ice', 5, (13, 3), (11, 7)).dots('horn', 1, (7, 9), (7, 11))
    new('finn_fin').part('hide', p((2, 14), (4, 8), (9, 2), (13, 1), (12, 6), (14, 14)), t=.2, grain=3).part('ice', p((9, 2), (13, 1), (12, 6), (9, 7), (7, 5)), t=.6).part('hide', p((1, 13), (15, 13), (14, 15), (2, 15)), t=-.6).dots('snow', 4, (10, 4), (6, 9), (8, 11)).dots('hide', 1, (10, 9), (11, 11))
    return out

if __name__ == '__main__':
    import sys
    a = icons(); s = Image.new('RGB', (10 * 104, (len(a) + 9) // 10 * 104), (60, 58, 64))
    for i, ic in enumerate(a.values()): b = ic.im.resize((96, 96), 0); s.paste(b, (i % 10 * 104 + 4, i // 10 * 104 + 4), b)
    s.save(sys.argv[1])
