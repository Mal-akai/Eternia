"""Shared drawing kit for Dragonkind art, matched to docs/ART_STYLE.md. Everything here is drawn from scratch.

A sprite is a 16x16 grid of letters; each letter is one step on a small material ramp, dark to light:
  a-f scales (per element)  G H glow (per element)  1-5 bone  p-t iron  w-z leather  i-m brass  n o u glass
Symmetric sprites are given as their left half: the right half is mirrored one step darker, so light falls from
the top left without a hard outline.
"""
import math
from PIL import Image


def ramp(text):
    return [tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for c in text.split()]


CLEAR = (0, 0, 0, 0)
BONE = ramp("3a2c25 5c4838 86705a ae9878 d3c4a0")
IRON = ramp("1d1b1f 2d2a2e 433f43 5f595a 857c78")
LEATHER = ramp("261a14 3b291d 563d29 735437")
BRASS = ramp("33241a 5e4424 8c6a35 b8934c dcc07c")
GLASS = ramp("56625f 8c9b95 cbd6cc")
# Six muted scale steps, then the two glow colours kept for gems, eyes and runes.
ELEMENTS = {
    "inferno": ("251316 3e1c1d 5f2923 84392a a95535 cf8450", "e07a2c ffc45e"),
    "glacial": ("18232f 26394a 3a5a6e 557f92 80a9b4 b9d6d6", "62b8cc d2f4f2"),
    "tempest": ("14231f 203a35 33594e 4d7d6c 77a58e aecfb4", "5cc7a4 d4f7de"),
    "earth": ("211c14 352e1f 50472d 6e633d 91855a b8ab7c", "9aa648 dbe08a"),
    "light": ("33261c 533f2a 7c613c a68852 cdb27a ece0b4", "f0c860 fff6cf"),
    "withered": ("17121d 281d32 3f2d4b 5a4168 7d5f88 a98db0", "9a55c0 dcaaf0"),
    "water": ("131e33 1d3152 2b4c76 3f6d99 6596b4 9cc3cc", "3fa3d0 b4ecf0"),
    "acid": ("1b2212 2e3a1a 4a5a24 6d8230 97a848 c6cf7c", "a8d030 ecf79a"),
    "lightning": ("252330 3a374a 57525f 857743 b59c4a decd86", "f0cf3c fff4a8"),
    "psychic": ("26162a 422644 653b62 8c5682 b47fa4 d9b2c6", "d870c4 ffd0ee"),
    "thunder": ("191d29 2a3042 414b63 5f6d88 8996ab b9c4cd", "7fa8e0 dcecff"),
    "poison": ("121f1a 1f342a 32503d 4b7152 72936a a4b98a", "6cc05c ccf5a4"),
}
SEQUENCES = ("abcdef", "12345", "pqrst", "wxyz", "ijklm", "nou")


def palette(element):
    scale, glow = ELEMENTS[element]
    out = {".": CLEAR}
    for letters, colours in (("abcdef", ramp(scale)), ("GH", ramp(glow)), ("12345", BONE), ("pqrst", IRON),
                             ("wxyz", LEATHER), ("ijklm", BRASS), ("nou", GLASS)):
        out.update(zip(letters, colours))
    return out


def darker(c):
    for seq in SEQUENCES:
        if c in seq:
            return seq[max(0, seq.index(c) - 1)]
    return c


def half(text):
    return [row + "".join(darker(c) for c in reversed(row)) for row in text.split()]


def paint(grid, element):
    colours = palette(element)
    im = Image.new("RGBA", (16, 16))
    assert len(grid) == 16, len(grid)
    for y, row in enumerate(grid):
        assert len(row) == 16, (y, row)
        for x, c in enumerate(row):
            im.putpixel((x, y), colours[c])
    return im


# ---------------------------------------------------------------- armour icons
ICONS = {}
ICONS["chestplate"] = half("""
...5.... ..54.... .eed4b.. eeddcbaa fedcdcba edccfedc dcbbdeed cb.bcdde
3b.acfed .3.abdde ...acdcd ...abccd ...wxyzs ...bcbdr ....abcb ......ab""")
ICONS["helmet"] = half("""
5....... 45...... 34....ef .34.eefe .334eedd ..3eddcf ..eedcdf ..ed4454
..dc3335 ..dbaaa5 ..dbaaa4 ..cdbaa3 ..cddca. ..bcd5a. ...bc4.. ....a...""")
ICONS["leggings"] = half("""
..wxyzyt ..xwxxws ..eedcdb ..fedccb ..eddcba ..dedca. ..dfdcb. ..cedca.
..4543a. ..c43ba. ..cedba. ..cddba. ..bdcba. ..bccb.. ..abba.. ........""")
ICONS["boots"] = half("""
........ ........ ........ .fedcb.. .wyzxw.. .eddcb.. .fedcb.. .eedcb..
.eddcb.. feddcba. eededca. dedcdcb. 5d5ccba. 4b4bbaa. ........ ........""")
# Light: a scale mantle and patches over leather, no horns.
ICONS["light_chestplate"] = half("""
........ ........ ..eed... .feddcxw efedcbxw edcfedcx ccbdedcb x..bcddc
x..xbcdc ...yxbcb ...zyxbz ...yyxyz ...4333s ...yxxwx ...xyxwx ....w.wx""")
ICONS["light_helmet"] = half("""
........ ........ .......e .....fee ....fedd ...eeddc ...edcdf ...yzzz4
..xywwww ..xyw... ..xzw... ..yxw... ..xyx... ...xw... ....w... ........""")
ICONS["light_leggings"] = half("""
..xyzyyt ..wxxwws ..yyzyyx ..zyyxxw ..yzyxw. ..yyxxw. ..yyxw.. ..fedcb.
..edcba. ..yccxw. ..yyxw.. ..zyxw.. ..yyxw.. ..xxww.. ..wxw... ........""")
ICONS["light_boots"] = half("""
........ ........ ........ ........ ........ .4343... .yzyxw.. .xyxxw..
.yzyxw.. .fedcbw. fedcdcb. edcdcba. xyxxwww. wwwwwww. ........ ........""")
# Heavy: iron-rimmed plates, larger horns, closed visor.
ICONS["heavy_chestplate"] = half("""
5..5.... 45.54... .tssrq.. tfeedcqp sedcedcq sddcbrss rcbbrfee qrqqsfed
4q.rsedd 34.qrsss .3.qrfed ...qsedd ...qrsst ...wxysG ...rcbqr ....qrpq""")
ICONS["heavy_helmet"] = half("""
5....... 55...... 454...st .444.sfe ..34sfed ..sttedc ..sfedcs ..tss555
..srp444 ..rcpppt ..rdrpGs ..rcdrps ..qrcdrs ...qrc5r ....q43q ......q.""")
ICONS["heavy_leggings"] = half("""
..rstssG ..qrrqqr ..tssrqq ..sfedcq ..sedccq ..sddcq. ..rsrrq. ..tssrq.
..5543q. ..s43rq. ..sfdcq. ..sedcq. ..rdcbq. ..rccq.. ..qrrq.. ........""")
ICONS["heavy_boots"] = half("""
........ ........ 5....... 4tssrq.. .sfedq.. .sedcq.. .rsrrq.. .tfedq..
.seddcq. tssrrqq. sfeddcq. sedcdcbq 5s5rrqq. 4q4qqpp. ........ ........""")
ICONS["shield"] = half("""
5....... 454.4455 .4544333 .4eddcde .4fdcdfd .4edcedr .4dcfdrs .4cedcrG
.3dfdcrs .3edcfdr .3dcedcd ..3dcfdc ..3cdcec ...3cbdc ....33cb ......33""")
ICONS["shield_blocking"] = half("""
........ .5....55 .4544444 .4433333 .4eddcde .4fdcdfd .4edcedr .4dcfdrs
.4cedcrH .3dfdcrs .3edcfdr .3dcedcd ..3dcfdc ...3cbdc ....33cb ......33""")
# ---------------------------------------------------------------- dragon parts and trinkets
ICONS["scale"] = """
................ ................ ......cddc...... ....cdeffedc.... ...ceeffeeddb... ..cdefeceddcdb..
..deefedcddccb.. ..deeefedcdccb.. ..cdefeecddcba.. ..cddeefdcdcba.. ...cdefedccba... ...bcdeecdcba...
....bcdedcba.... .....bcddba..... ......bcba...... .......ba.......""".split()
ICONS["claw"] = """
................ ................ .........cdd.... .......cdeeddc.. ......4feeddcdb. .....544eedcddb.
....55443edcdcb. ...554433.dccba. ...54433...bba.. ..55443......... ..5443.......... ..5443..........
..543........... ..443........... ...43........... ....3...........""".split()
ICONS["eye"] = half("""
........ ........ ........ .....dee ...deedd ..eedcba .edcbaGG edcaGGHp
dcbaGHHp .dcbaGGp ..dcbaGG ...ccbaa ....bbcc ........ ........ ........""")
ICONS["heart"] = """
................ .....43..32..... .....43.a32..... ....d43bb32c.... ...dee4cd3dcb... ..deffdceeddcb..
..dffedcddcHcb.. ..dfedcGcdGcba.. ..deedcHGHcbba.. ..cdeddcHGdcba.. ...cdedcGdcba... ...bcdddccbba...
....bcddcbba.... .....bccbba..... ......bbba...... .......aa.......""".split()
ICONS["blood"] = """
................ .......zy....... ......zyyx...... ......unon...... ......u..n...... ......o..n......
.....uo..nn..... ....uo....nn.... ...uo......nn... ...uedcccdcbn... ...oGfedddcbn... ...oeHedccban...
...ofedddccbn... ....oddccban.... .....onnnnn..... ................""".split()
ICONS["talisman"] = """
....x......w.... ...y........x... ...x........w... ...y........x... ....x......w.... ....y......x....
.....x....w..... ......lkkj...... .....l5555j..... ....5kedcbj4.... ...54kfGdbj34... ...54kdHGcj33...
...4.kcdcbj.3... ...4..jcbj..2... .......44....... .......3........""".split()
ICONS["lens"] = """
................ .....mmll....... ...mmljjkkj..... ..mlfeeddckj.... ..mjeuHeddji.... .mkfuHeGpdcjj...
.mjeHeGppGdji... .ljeedGppdcji... .ljddcGpGcbji... ..kjdccGcbji.... ..kkjcccbji..... ...jjjjjjiyx....
.....iiii..zyx.. ............zyx. .............xw. ................""".split()
ICONS["brooch"] = """
................ .....5....4..... ....m5mmll4j.... ...ml.lkkj.kj... ..ml5efeedc3kj.. ..m.eeGHfdcc.j..
.mlkfGHHGedcbkj. .mkeeHHGGddcbji. .lkeeGGGdddcbji. .lkddeGdddcbaji. ..k.cdddccbb.i.. ..kj3cdccbb2ji..
...kj.jjji.ii... ....j3jiii2i.... .....3....2..... ................""".split()
ICONS["wings"] = half("""
.5...... 443..... 5e43.... 4fd43... 4edec3.. 4edded43 3dfddce4 3dedcdd3
3cd4ddcb 3cd.3dcb .c3..3cb .c....3b .2.....2 ........ ........ ........""")


def egg(stage, sex=""):
    """Eggs grow with the clutch: small hatchlings up to horned ancients and rune-lit primordials."""
    size = {"hatchling": .72, "juvenile": .82, "adult": .92, "nest": .8, "ancient": 1, "primordial": 1}[stage]
    rx, top, bottom = 5.7 * size, 7.6 * size, 6.2 * size
    cy = 14.6 - bottom - (1 if stage == "nest" else 0)
    rows = []
    for y in range(16):
        row = ""
        for x in range(16):
            u, v = x - 7.5, y - cy
            reach = top if v < 0 else bottom
            t = abs(v) / reach
            width = rx * (math.sqrt(max(0, 1 - t * t)) if v >= 0 else math.sqrt(max(0, 1 - t ** 1.75)))
            if t >= 1 or abs(u) > width + .05:
                row += "."
                continue
            light = 3.5 - (u * .27 + v * .23) / size
            r, q = y // 2, (x + (y // 2 % 2) * 2) % 4
            light += .8 if y % 2 and q == 1 else .3 if y % 2 and q == 2 else -.9 if not y % 2 and q == 0 else 0
            c = "abcdef"[max(0, min(5, round(light)))]
            if sex == "female" and abs(y - round(cy + 1)) <= 0 and q != 0:
                c = "5" if u < 0 else "4"
            row += c
        rows.append(row)
    grid = [list(r) for r in rows]

    def dot(marks):
        for x, y, c in marks:
            grid[y][x] = c
    first = next(i for i, r in enumerate(rows) if r.strip("."))
    if sex == "male":  # paired horn buds near the crown
        dot([(5, first + 2, "5"), (5, first + 3, "4"), (10, first + 2, "4"), (10, first + 3, "3")])
    if stage == "adult":
        dot([(7, first, "f"), (8, first, "e"), (6, 12, "f"), (9, 11, "e")])
    if stage in ("ancient", "primordial"):  # a crown of bone
        dot([(4, first + 1, "5"), (4, first + 2, "4"), (5, first + 3, "4"), (11, first + 1, "4"), (11, first + 2, "3"), (10, first + 3, "3")])
    if stage == "primordial":  # glowing cracks
        dot([(7, 5, "H"), (7, 6, "G"), (8, 7, "H"), (8, 8, "G"), (7, 9, "H"), (6, 10, "G"), (9, 9, "G"), (10, 10, "H"), (6, 11, "G"), (5, 8, "G")])
    if stage == "nest":
        for y, r in ((12, "..y..........x.."), (13, ".yzxy.xwyx.wyxw."), (14, ".xyzyxzyxyxzyxw."), (15, "...wxwxxwxwxw...")):
            for x, c in enumerate(r):
                if c != ".":
                    grid[y][x] = c
    return ["".join(r) for r in grid]


# ---------------------------------------------------------------- worn armour (64x32 humanoid sheets)
def scales(im, x0, y0, w, h, colours, top, bottom, off=0):
    """Staggered 4x2 plates, lit on their lower lip, darkening from step `top` to step `bottom`."""
    for y in range(h):
        for x in range(w):
            q, lip = (x + off + (y // 2 % 2) * 2) % 4, y % 2
            step = top + (bottom - top) * y / max(1, h - 1)
            step += .75 if lip and q == 1 else .3 if lip and q == 2 else -.75 if not lip and q == 0 else 0
            im.putpixel((x0 + x, y0 + y), colours["abcdef"[max(0, min(5, round(step)))]])


def hide(im, x0, y0, w, h, colours, dark=0):
    for y in range(h):
        for x in range(w):
            c = "z" if y == 0 else "x" if (x * 3 + y * 5) % 7 == 0 else "y" if y < h * .6 else "x"
            for _ in range(dark):
                c = darker(c)
            im.putpixel((x0 + x, y0 + y), colours[c])


def put(im, x0, y0, rows, colours, mirror=False):
    for y, row in enumerate(rows):
        if mirror:
            row += "".join(darker(c) for c in row[::-1])
        for x, c in enumerate(row):
            if c != "_":  # underscore keeps what is underneath
                im.putpixel((x0 + x, y0 + y), colours[c])


LIMB = (0, 4, 8, 12)  # outer, front, inner, back faces of a limb
LIMB_LIGHT = (2.9, 3.3, 1.9, 2)


def worn(element, weight=""):
    p = palette(element)
    im = Image.new("RGBA", (64, 32))
    if weight == "light":
        return worn_light(im, p)
    heavy = weight == "heavy"
    # Helmet
    scales(im, 8, 0, 8, 8, p, 3.6, 2.6)
    scales(im, 0, 8, 8, 8, p, 3, 1.6, 1)
    scales(im, 16, 8, 8, 8, p, 2.4, 1.2)
    scales(im, 24, 8, 8, 8, p, 2.4, 1)
    for y in range(8):
        im.putpixel((11, y), p["t" if heavy else "e"])
        im.putpixel((12, y), p["r" if heavy else "c"])
    if heavy:
        put(im, 8, 8, "tfed sttt 4455 p..5 sppt rdsG rdcs q5rq".split(), p, True)
        for x in (0, 16, 24):
            put(im, x, 8, ["ssssrrrr", "________", "________", "rrrrqqqq"], p)
            put(im, x, 14, ["________", "qrrrrrqq"], p)
    else:
        put(im, 8, 8, "eedf ceed 4455 baa5 a..4 d..3 cd.. 5c..".split(), p, True)
        put(im, 0, 13, ["__bccdc_", ".._abcb.", "....ab.."], p)
        put(im, 16, 13, ["_cdccb__", ".bcba_..", "..ba...."], p)
        put(im, 24, 14, ["bcccccba", ".ab..ba."], p)
    # Swept horns on the hat layer
    horn = ["55......", "4455....", ".34455..", "...3445.", "....344.", ".....33."]
    if heavy:
        horn = ["555.....", "44555...", "3444555.", ".334445s", "...334ts", ".....srr"]
    put(im, 32, 8, horn, p)
    put(im, 48, 8, ["".join(darker(c) for c in r[::-1]) for r in horn], p)
    # Torso
    scales(im, 20, 20, 8, 12, p, 3.4, 1.8)
    scales(im, 32, 20, 8, 12, p, 2.8, 1.2)
    scales(im, 16, 20, 4, 12, p, 2, 1)
    scales(im, 28, 20, 4, 12, p, 1.6, .8)
    if heavy:
        put(im, 20, 20, "rs.. fers edcs ddcr ssrG rsst _fed _edc rrss xyzt rcdr qrqs".split(), p, True)
        put(im, 32, 20, "srrs edc5 ssr4 _dc5 _cb4 rrq5 _dc4 _cb5 rrq4 wxyy rqqr".split(), p, True)
        for x in (16, 28):
            put(im, x, 20, "ssrr ____ s__r ____ rrqq ____ ____ ____ rrqq xyyx rqqr".split(), p)
    else:
        put(im, 20, 20, "cb.. edcb feed __df ___e ____ c___ bc__ xyzs wxyr cbcd _abc".split(), p, True)
        put(im, 32, 20, "db.. edc4 __c4 __b3 __c4 __b3 __c4 __b3 wxyy wwxx".split(), p, True)
        for x in (16, 28):
            put(im, x, 20, ".... .... b__b ____ ____ ____ ____ ____ xyyx wxxw".split(), p)
    scales(im, 20, 16, 8, 4, p, 3.4, 3)
    put(im, 20, 16, ["___.", "__..", "__..", "__.."], p, True)
    # Arms: layered pauldron, bare elbow (plated when heavy), bracer
    scales(im, 44, 16, 4, 4, p, 4, 3.4)
    for i, x in enumerate(LIMB):
        lit = i < 2
        s = LIMB_LIGHT[i]
        if heavy:
            scales(im, 40 + x, 20, 4, 12, p, s + .4, s - 1)
            band = "tssr" if lit else "srrq"
            put(im, 40 + x, 20, [band, "____", "5445" if lit else "4334", band, "____", "____", band, "qrrq", "____", "____", band, "qqqq"], p)
        else:
            scales(im, 40 + x, 20, 4, 6, p, s + .4, s - 1)
            put(im, 40 + x, 22, ["4554" if lit else "3443", "_33_" if i % 2 == 0 else "b__b", "____", ".cb." if i % 2 else "c..b", "...."], p)
            put(im, 40 + x, 27, ["xyyx", "deed" if lit else "bccb", "cddc" if lit else "abba", "wxxw"], p)
    # Boots
    scales(im, 8, 16, 4, 4, p, 2, 1)
    for i, x in enumerate(LIMB):
        s, top = LIMB_LIGHT[i], 24 if heavy else 26
        scales(im, x, top, 4, 32 - top, p, s + .3, s - 1)
        put(im, x, top, ["tssr" if heavy else "xyzx"], p)
        if heavy:
            put(im, x, 28, ["srrq"], p)
        if i == 1:
            put(im, x, 30, ["edde", "5c5c"], p)
    return im


def worn_light(im, p):
    """Leather with scale patches: open-faced cap, mantle and vest, bare arms with wraps, low boots."""
    scales(im, 8, 0, 8, 8, p, 3.8, 3)
    for x, n in ((0, 0), (8, 0), (16, 1), (24, 1)):
        scales(im, x, 8, 8, 2, p, 3 - n * .6, 2.4 - n * .6)
        hide(im, x, 10, 8, 5, p, n)
    put(im, 8, 8, "_fed zzz4 yww5 w... x... y... x... ....".split(), p, True)
    put(im, 0, 13, ["________", "wxyyxw..", "........"], p)
    put(im, 16, 13, ["________", "..wxxyxw", "........"], p)
    put(im, 24, 14, ["wxxxxxxw"], p)
    for x, w, n in ((16, 4, 1), (20, 8, 0), (28, 4, 1), (32, 8, 1)):
        hide(im, x, 20, w, 11, p, n)
    put(im, 20, 20, "ed.. fedx edfe _ded __cd ___c w___ _w__ 4433 xyxs ____ wx.w".split(), p, True)
    put(im, 32, 20, "ddcb edcd dcde _dcd __cb ___c ____ ____ 3332 xyxx ____".split(), p, True)
    for x in (16, 28):
        put(im, x, 20, ".... .... .... .... w__w ____ ____ ____ 3332 xyyx ____ ....".split(), p)
    scales(im, 44, 16, 4, 4, p, 3.8, 3.2)
    for i, x in enumerate(LIMB):
        s = LIMB_LIGHT[i]
        scales(im, 40 + x, 20, 4, 4, p, s + .4, s - .6)
        put(im, 40 + x, 23, ["c__b" if i % 2 else ".cb."], p)
        hide(im, 40 + x, 27, 4, 4, p, 0 if i < 2 else 1)
        put(im, 40 + x, 28, ["4343" if i < 2 else "3232"], p)
    hide(im, 8, 16, 4, 4, p, 1)
    for i, x in enumerate(LIMB):
        hide(im, x, 27, 4, 5, p, 0 if i < 2 else 1)
        put(im, x, 27, ["4343" if i < 2 else "3232"], p)
        if i == 1:
            put(im, x, 29, ["fedc", "edcb"], p)
    return im


def worn_leggings(element, weight=""):
    p = palette(element)
    im = Image.new("RGBA", (64, 32))
    for i, x in enumerate(LIMB):
        s = LIMB_LIGHT[i]
        if weight == "light":
            hide(im, x, 20, 4, 9, p, 0 if i < 2 else 1)
            if i < 2:
                put(im, x, 24, ["fedc", "edcb", "_cb_"], p)
            continue
        scales(im, x, 20, 4, 9, p, s + .3, s - 1)
        if weight == "heavy":
            band = "tssr" if i < 2 else "srrq"
            put(im, x, 20, [band, "____", "____", band], p)
            if i == 1:
                put(im, x, 24, ["5555", "4444", "srrq"], p)
        elif i == 1:
            put(im, x, 25, ["4554", "3443", "_33_"], p)
    for x, w in ((16, 4), (20, 8), (28, 4), (32, 8)):
        put(im, x, 27, ["".join("xyyx"[k % 4] for k in range(w)), "".join("wxxw"[k % 4] for k in range(w))], p)
        if weight == "light":
            hide(im, x, 29, w, 3, p)
        else:
            scales(im, x, 29, w, 3, p, 3, 2)
    put(im, 20, 27, ["___s", "___r"] if weight != "heavy" else ["___t", "___G"], p, True)
    return im


# ---------------------------------------------------------------- wings
def lerp(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def wing_rig(element):
    """64x64 sheet for WingRig: four 16-wide membrane panels (y 0-21), inner web (y 22-31), bone strips from y 32.

    WingRig cuts each panel into pieces (y 0-9 twice, y 10-21 in two halves), so detail has to survive the cuts:
    veins run lengthwise at the same place in every 8-pixel half and nothing crosses a panel.
    """
    p = palette(element)
    im = Image.new("RGBA", (64, 64))
    vein = (0, 0, 1, 0, 0, -1, 0, 0)
    for y in range(32):
        for x in range(64 if y < 22 else 26):
            step = 2.6 - .5 * ((y if y < 22 else y - 22) / 21) + .7 * vein[x % 8]
            if (x * 5 + y * 3) % 23 == 0:
                step -= .6
            im.putpixel((x, y), p["abcdef"[max(0, min(5, round(step)))]])
    for x0, y0, w, h in ((0, 32, 4, 22), (5, 32, 5, 10), (11, 32, 4, 17), (16, 32, 4, 4), (21, 32, 6, 6), (28, 32, 3, 5)):
        for y in range(h):
            for x in range(w):
                c = "5" if x == 0 else "2" if x == w - 1 else "4" if x == 1 else "3"
                if y % 6 == 5:
                    c = darker(c)
                im.putpixel((x0 + x, y0 + y), p[c])
    im.putpixel((0, 0), p["H"])  # WingRig samples this pixel for sparks
    return im


def wing_folded(element):
    """Vanilla glider sheet at 64x32: one 10x20x2 wing."""
    p = palette(element)
    im = Image.new("RGBA", (64, 32))
    rows = """443.......
4e3443....
5ed4d34443
4fed4ddcc3
4edd4dedc3
4eddc4ddc3
4dedc4dcb3
3dddc4dcb3
3dedcb4cb2
3cddcb4cb2
3cdd.b4cb2
2cdc..3cb2
2ccc..3cb.
.2cb...3b.
.2c....3b.
.2c....2..
..2....2..
..2.......
..2.......
..........""".split()
    put(im, 24, 2, rows, p)
    put(im, 36, 2, ["".join(darker(c) for c in r[::-1]) for r in rows], p)
    for y in range(12):
        for x in (22, 23, 34, 35):
            im.putpixel((x, 2 + y), p["4" if x % 2 == 0 else "3"])
    for x in range(10):
        im.putpixel((24 + x, 0), p["5"]); im.putpixel((24 + x, 1), p["4"])
        im.putpixel((34 + x, 0), p["2"]); im.putpixel((34 + x, 1), p["2"])
    return im
