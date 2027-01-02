"""The 3D swords, and the swords players forge, in the shape of tools/metal_swords.py (GOD, 2 Jan 2027: "we still need to make its 3d model").

A sword is three parts, each its own model: blade, hilt (guard, collar and pommel) and grip. The inventory shows the 64x64 drawing,
the hand and the world show the 3D one. A forged sword picks each part by what the player used: most metals are grey art that the
game colours, and a solid blade of Mythril, Adamantite, Star Metal or Nth Metal, or a guard of the last two, has its own look.
Run from the repository root with Pillow: python3 tools/sword_models.py
"""
import metal_swords as M
from metal_swords import A, FRAMES, write
from PIL import Image
import math, shutil

U = .26                                   # one step of t or d in model pixels: the whole sword is 33 tall
X, Y, Z = 8, 4 + 42 * U, 8                # where t = 0 and d = 0 sit; the middle of the grip is in the hand
GREY = lambda v: (v, v, v)


def grey(t, d, part, tone):
    """The colourable art: white takes the metal's full colour."""
    if part == "blade":
        h = tone
        return GREY(255 if d == 0 or t >= 62 else 70 if d == 4 else (232 if h == 1 else 214 if d == -h else 236) if d < 0
            else 96 if d == h and h > 1 else 128 if d == h else 158 if d == 1 else 126)
    if part == "grip": return GREY(dict(p=62, q=100, r=165, s=235)[tone])
    return GREY((34, 52, 84, 128, 176, 226, 255)[int(tone)])


def glint(t, d, part, tone):
    """Places that stay white whatever the metal is."""
    if part == "blade": return t >= 62 or d == 0 and t // 2 % 9 < 3 and t > -10
    s = t + 31
    return part == "hilt" and tone == "6" and (d == s == 0 or -3 <= d <= -2 and s in (-1, 0) or d == 0 and t in (-59, -58))


def plain(blade, metal, grip):
    return lambda f, x, y, t, d, part, tone: blade(t, d, tone) if part == "blade" else grip[tone] if part == "grip" else metal[tone]


# name: colour of one pixel in one frame, number of frames
LOOKS = {"grey": (lambda f, x, y, t, d, part, tone: grey(t, d, part, tone), 1),
         "mythril": (plain(M.mythril, M.SILVER, M.BLACK_GRIP), 1), "adamantite": (plain(M.adamantite, M.SILVER, M.GREEN_GRIP), 1),
         "star_metal": (M.star_metal, FRAMES), "nth_metal": (M.nth_metal, FRAMES)}
READY = {"magisteel_sword": "mythril", "adamantite_blade": "adamantite", "orichalcum_sword": "star_metal", "hihiirokane_blade": "nth_metal"}
BLADES, HILTS = ("mythril", "adamantite", "star_metal", "nth_metal"), ("star_metal", "nth_metal")

# ---- the sword laid straight: column d, row t ------------------------------------------------------------------------
W, H = 64, 128
col, line = lambda d: d + 21, lambda t: 64 - t           # one empty row and column round the outside
WHEEL = (48, 106)                                        # the pommel, as it is in the drawing


def part_at(t, d):
    if t >= -16:
        h = math.ceil(width(t) - .5)
        return ("blade", h) if abs(d) <= h else None
    if t >= -26:
        r = M.row(M.NECK, t); h = len(r) // 2
        return ("neck", r[d + h]) if abs(d) <= h else None
    tone = M.hilt(t, d) if t > -57 else None
    return ("grip" if tone in "pqrs" else "hilt", tone) if tone else None


def sheet(look, part, f, glints):
    im = Image.new("RGBA", (W, H)); colour = LOOKS[look][0]
    want = ("blade", "neck") if part == "blade" else (part,)

    def put(at, x, y, t, d, p, tone):
        c = colour(f, x, y, t, d, p, tone)
        if glints: c = (255, 255, 255) if glint(t, d, p, tone) else None
        if c: im.putpixel(at, c + (255,))
    for t in range(63, -57, -1):
        for d in range(-20, 21):
            got = part_at(t, d)
            if got and got[0] in want: put((col(d), line(t)), (t + d + 63) // 2, (d + 63 - t) // 2, t, d, *got)
    if part == "hilt":
        for y in range(59, 64):
            for x in range(5):
                put((WHEEL[0] + x, WHEEL[1] + y - 59), x, y, x - y, x + y - 63, "hilt", M.WHEEL[y - 59][x].replace(".", "2"))
    return im


# ---- boxes ----------------------------------------------------------------------------------------------------------
def uv(x0, y0, x1, y1): return [round(x0 * 16 / W, 4), round(y0 * 16 / H, 4), round(x1 * 16 / W, 4), round(y1 * 16 / H, 4)]


def box(d0, d1, t0, t1, z, spin=None, face=None):
    """Columns d0..d1 and rows t0..t1, both included, z steps thick to each side. The lit side is on the left from the front and the back."""
    at = lambda v, o: round(o + v * U, 4)
    xs, ys = (col(d0), col(d1) + 1), (line(t1), line(t0) + 1)
    front = face or uv(xs[0], ys[0], xs[1], ys[1]); side = lambda d: face or uv(col(d), ys[0], col(d) + 1, ys[1])
    end = lambda t: face or uv(xs[0], line(t), xs[1], line(t) + 1)
    e = {"from": [at(d0 - .5, X), at(t0 - .5, Y), at(-z, Z)], "to": [at(d1 + .5, X), at(t1 + .5, Y), at(z, Z)]}
    if spin: e["rotation"] = {"origin": [X, at((t0 + t1) / 2, Y), Z], "axis": spin, "angle": 45}
    e["faces"] = {k: {"texture": "#art", "uv": u, "tintindex": 0} for k, u in
                  dict(south=front, north=front, west=side(d0), east=side(d1), up=end(t1), down=end(t0)).items()}
    return e


TAPER = ((63.5, .5), (61, 1.5), (49, 2.5), (27, 3.5), (1, 4.5), (-12, 4.5), (-16, 3.5))      # the blade's half width, smoother than in the drawing


def width(t):
    """Half the blade's width at row t, in half steps."""
    for (t1, w1), (t0, w0) in zip(TAPER, TAPER[1:]):
        if t >= t0: return max(.5, round((w0 + (w1 - w0) * (t - t0) / (t1 - t0)) * 2) / 2)
    return TAPER[-1][1]


def blade():
    """A ridge along the middle with slanted sides down to a thin edge. Little steps inside close the places where it gets slimmer."""
    out, t1 = [], 63
    while t1 >= -16:
        t0, w = t1, width(t1)
        while t0 > -16 and width(t0 - 1) == w: t0 -= 1
        ridge, edge = .5 + .3 * w, .3
        for side in (-1, 1):
            for front in (-1, 1):
                out.append(slope(side, front, t0, t1, w, ridge, edge))
        x = .5
        while x <= w:
            out.append(box(.5 - x, x - .5, t0, t1, max(.3, .96 * (ridge + (edge - ridge) * x / w)))); x += 1
        if w % 1 == 0: out.append(box(.5 - w, w - .5, t0, t1, edge))
        t1 = t0 - 1
    for lo, hi, h in ((-19, -17, 3), (-26, -20, 2)):
        out += [box(-h, h, lo, hi, 1.1), box(1 - h, h - 1, lo, hi, 1.7)]
    return out


def slope(side, front, t0, t1, w, ridge, edge):
    """One slanted side of the blade: a flat plate hinged on the ridge."""
    at = lambda v, o: round(o + v * U, 4); long = math.hypot(w, ridge - edge); z = at(front * ridge, Z)
    span = sorted((0, side * long))
    lit = side * front < 0                                               # the left half, seen from the front or from the back
    left, right = (21.5 - w, 21.5) if lit else (21.5, 21.5 + w)
    name = "south" if front > 0 else "north"
    return {"from": [at(span[0], X), at(t0 - .5, Y), z], "to": [at(span[1], X), at(t1 + .5, Y), z],
            "rotation": {"origin": [X, at(0, Y), z], "axis": "y", "angle": round(side * front * math.degrees(math.atan2(ridge - edge, w)), 3)},
            "faces": {name: {"texture": "#art", "uv": uv(left, line(t1), right, line(t0) + 1), "tintindex": 0}}}


def hilt():
    out = []
    for a0, a1, low, high, z in ((16, 20, -1, 1, 1.1), (9, 15, -2, 2, 1.5), (5, 8, -2, 3, 2), (3, 4, -3, 4, 2.6)):
        out += [box(-a1, -a0, low - 31, high - 31, z), box(a0, a1, low - 31, high - 31, z)]
    out.append(box(-2, 2, -35, -27, 3.2))
    dark, gem = uv(col(2), line(-31), col(2) + 1, line(-31) + 1), uv(col(0), line(-31), col(0) + 1, line(-31) + 1)
    out += [box(-1.5, 1.5, -32.5, -29.5, 3.6, "z", dark), box(-.6, .6, -31.6, -30.4, 4.2, "z", gem)]
    for t0, t1, h in ((-51, -50, 2), (-53, -52, 3), (-56, -54, 2)): out += [box(-h, h, t0, t1, h - .6), box(1 - h, h - 1, t0, t1, h + .4)]
    p = 2 ** .5; x, y = WHEEL                          # one pixel of the drawing is this many steps long
    for w, h in ((5, 3), (3, 5)):
        a, b = w * p / 2 - .5, h * p / 2 - .5
        out.append(box(-a, a, -59 - b, -59 + b, 1.5, "z", uv(x + (5 - w) / 2, y + (5 - h) / 2, x + (5 + w) / 2, y + (5 + h) / 2)))
    out.append(box(-.4, .4, -59.4, -58.6, 2.2, "z", uv(x + 2, y + 2, x + 3, y + 3)))
    return out


def grip():
    """Wrapped: a round core with three rings standing out."""
    out = [box(-2, 2, -49, -36, 1.4), box(-1, 1, -49, -36, 2.3)]
    for t in (-38, -42, -46):
        band = uv(col(-2), line(t), col(2) + 1, line(t) + 1)
        out += [box(-2.3, 2.3, t, t, 1.6, None, band), box(-1.3, 1.3, t, t, 2.7, None, band)]
    return out


hold = lambda rotation, translation, size: {"rotation": rotation, "translation": translation, "scale": [size] * 3}
# without a left-hand line the game mirrors the right hand
DISPLAY = {"thirdperson_righthand": hold([0, 90, 0], [0, .9, .75], .78), "firstperson_righthand": hold([0, 125, -20], [.6, 2, .5], .52),
           "ground": hold([0, 0, -45], [-2, 0, 0], .45), "fixed": hold([0, 180, 45], [3.3, -3.3, 0], .6)}


# ---- files ----------------------------------------------------------------------------------------------------------
def model(name, tint=False):
    m = {"type": "minecraft:model", "model": f"eternia:item/sword/{name}"}
    if tint is not False:
        m["tints"] = [{"type": "minecraft:custom_model_data", "index": tint, "default": (0x95cffe, 0xd2c9c0, 0x673f36)[tint]}]
    return m


both = lambda *models: {"type": "minecraft:composite", "models": list(models)}
by_view = lambda flat, solid: {"model": {"type": "minecraft:select", "property": "minecraft:display_context",
    "cases": [{"when": ["gui", "on_shelf"], "model": flat}], "fallback": solid}}


def texture(name, frames):
    w, h = frames[0].size; strip = Image.new("RGBA", (w, h * len(frames)))
    for i, im in enumerate(frames): strip.paste(im, (0, h * i))
    png = A / f"textures/item/sword/{name}.png"; strip.save(png, optimize=True)
    if len(frames) > 1:
        write(png.with_suffix(".png.mcmeta"), {"animation": {"frametime": 3, "interpolate": True, "width": w, "height": h}})


def flat_sheet(look, part, f, glints):
    """The same part of the 64x64 drawing."""
    im = Image.new("RGBA", (64, 64)); colour = LOOKS[look][0]
    for x, y, t, d, p, tone in M.PIXELS:
        if (part == "blade") != (p in ("blade", "neck")) or part != "blade" and p != part: continue
        shiny = look == "grey" and glint(t, d, p, tone)
        if shiny == glints: im.putpixel((x, y), (GREY(255) if glints else colour(f, x, y, t, d, p, tone)) + (255,))
    return im


def main():
    for kind in ("textures", "models"):
        folder = A / kind / "item/sword"; shutil.rmtree(folder, ignore_errors=True); folder.mkdir(parents=True)
    for part, shape in (("blade", blade()), ("hilt", hilt()), ("grip", grip())):
        write(A / f"models/item/sword/{part}.json", {"gui_light": "front", "textures": {"particle": "#art"}, "elements": shape, "display": DISPLAY})
        for look, (_, count) in LOOKS.items():
            if look != "grey": kinds = [("", False)]
            else: kinds = [("", False)] + [("_glint", True)] * (part != "grip")
            for end, glints in kinds:
                name = f"{look}_{part}{end}"
                if not glints:           # in 3D the light itself makes the glints
                    texture(name, [sheet(look, part, f, False) for f in range(count)])
                    write(A / f"models/item/sword/{name}.json", {"parent": f"eternia:item/sword/{part}", "textures": {"art": f"eternia:item/sword/{name}"}})
                if look == "grey" or part == "blade" or part == "hilt" and look in HILTS:
                    texture("flat_" + name, [flat_sheet(look, part, f, glints) for f in range(count)])
                    write(A / f"models/item/sword/flat_{name}.json", {"parent": "eternia:item/slim_sword", "textures": {"layer0": f"eternia:item/sword/flat_{name}"}})

    for item, look in READY.items():
        flat = {"type": "minecraft:model", "model": f"eternia:item/{item}"}
        write(A / f"items/{item}.json", by_view(flat, both(*(model(f"{look}_{p}") for p in ("blade", "hilt", "grip")))))

    def pick(index, special, part, pre):
        usual = model(f"{pre}grey_{part}", index)
        if pre: usual = both(usual, model(f"{pre}grey_{part}_glint"))
        return {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": index,
                "cases": [{"when": s, "model": model(f"{pre}{s}_{part}")} for s in special], "fallback": usual}
    forged = lambda pre: both(pick(0, BLADES, "blade", pre), pick(1, HILTS, "hilt", pre), model(f"{pre}grey_grip", 2))
    write(A / "items/forged_sword.json", by_view(forged("flat_"), forged("")))
    (A / "models/item/forged_sword.json").unlink(missing_ok=True)


if __name__ == "__main__": main()
