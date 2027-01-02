"""The 3D swords, and the swords players forge, in the shape of tools/metal_swords.py (GOD, 2 Jan 2027: "we still need to make its 3d model").

A sword is three parts, each its own model: blade, hilt (guard, collar and pommel) and grip. The inventory shows the 64x64 drawing,
the hand and the world show the 3D one. A forged sword picks each part by what the player used: most metals are grey art that the
game colours, and a solid blade of Mythril, Adamantite, Star Metal or Nth Metal, or a guard of the last two, has its own look.
Run from the repository root with Pillow: python3 tools/sword_models.py
"""
import metal_swords as M
from metal_swords import A, FRAMES, write
from PIL import Image
import shutil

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

# ---- the 3D sword: the pixels of the drawing, each with its own thickness ---------------------------------------------
def thick(t, d, part, tone):
    """How thick one pixel is, in model pixels: thin edges, a raised ridge, a stepped guard."""
    a, s = abs(d), t + 31
    if part == "blade": return .7 if d == 0 else .24 if a == tone else .46
    if part == "neck": return .7 if a <= 1 else .46
    if part == "grip": return .8 if a == 2 else 1.1 if (-35 - t) // 2 % 3 else 1.35
    if t <= -50: return 1.35 if t == -59 and a <= 1 else 1.05 if t <= -55 or a <= 1 else .8
    return 1.65 if d == s == 0 else 1.35 if a <= 4 else 1.05 if a <= 8 else .8 if a <= 15 else .55


def strong(c, look):
    """More contrast than the flat drawing: the light in the world washes colours out."""
    return tuple(max(0, min(255, round(128 + (v - 128) * 1.35 + (30 if look == "nth_metal" else 14)))) for v in c)


def solid(t, d, part, tone):
    """The colourable art again, with wider steps between light and dark, and streaks along the blade."""
    if part == "grip": return GREY(dict(p=48, q=92, r=190, s=255)[tone])
    if part != "blade": return GREY((20, 40, 78, 128, 188, 240, 255)[int(tone)])
    if d == 0 or t >= 62: return GREY(255)
    streak = (t * 2 + d * 7) % 23 < 5
    if d < 0: return GREY(255 if d == -tone else 232 if streak else 196)
    return GREY(44 if d == tone else 138 if streak else 104)


def shines(t, d, part, tone):
    """White on any metal: long glints on the ridge, and the gem."""
    return part == "blade" and d == 0 and (t >= 60 or t // 2 % 11 < 5) or part == "hilt" and d == 0 and t == -31


def shape(part):
    """The pixels of one part with their thickness, and every thickness there is, thinnest first."""
    own = [(p, thick(*p[2:])) for p in M.PIXELS if p[4] == part or part == "blade" and p[4] == "neck"]
    return own, sorted({z for _, z in own})


def solid_sheet(look, part, f, level, glints):
    """One layer: every pixel at least this thick. The layers lie inside each other like the steps of a pyramid."""
    im = Image.new("RGBA", (64, 64)); own, levels = shape(part)
    for p, z in own:
        if z < level: continue
        white = look == "grey" and z == level and shines(*p[2:])
        if white == glints: im.putpixel(p[:2], (GREY(255) if white else solid(*p[2:]) if look == "grey" else strong(LOOKS[look][0](f, *p), look)) + (255,))
    return im


def pose(z):
    """The places a sword is seen in 3D, for a layer this thick. The blade is turned a little, so you see its flat side in your own hand."""
    at = lambda rotation, translation, size: {"rotation": rotation, "translation": translation, "scale": [size, size, round(size * z, 4)]}
    return {"thirdperson_righthand": at([0, -90, 55], [0, 4, .5], .95), "thirdperson_lefthand": at([0, 90, -55], [0, 4, .5], .95),
            "firstperson_righthand": at([0, -68, 70], [.5, 3.9, -3.1], .7), "firstperson_lefthand": at([0, 112, -70], [.5, 3.9, -3.1], .7),
            "ground": at([0, 0, 0], [0, 2, 0], .6), "fixed": at([0, 180, 0], [0, 0, 0], 1), "head": at([0, 180, 0], [0, 13, 7], 1)}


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


PARTS = ("blade", "hilt", "grip")
glinting = lambda look, part, z: look == "grey" and any(z == y and shines(*p[2:]) for p, y in shape(part)[0])


def main():
    for kind in ("textures", "models"):
        folder = A / kind / "item/sword"; shutil.rmtree(folder, ignore_errors=True); folder.mkdir(parents=True)
    flat = lambda name: write(A / f"models/item/sword/{name}.json", {"parent": "eternia:item/slim_sword", "textures": {"layer0": f"eternia:item/sword/{name}"}})
    for part in PARTS:
        levels = shape(part)[1]
        for n, z in enumerate(levels):
            write(A / f"models/item/sword/{part}_{n}.json", {"parent": "minecraft:item/generated", "display": pose(z)})
            for look, (_, count) in LOOKS.items():
                for end, glints in (("", False), ("_glint", True)):
                    if glints and not glinting(look, part, z): continue
                    name = f"{look}_{part}_{n}{end}"
                    texture(name, [solid_sheet(look, part, f, z, glints) for f in range(count)])
                    write(A / f"models/item/sword/{name}.json", {"parent": f"eternia:item/sword/{part}_{n}", "textures": {"layer0": f"eternia:item/sword/{name}"}})
        for look, (_, count) in LOOKS.items():
            for end, glints in (("", False), ("_glint", True)):
                if glints and (look != "grey" or part == "grip"): continue
                if look == "grey" or part == "blade" or part == "hilt" and look in HILTS:
                    texture(f"flat_{look}_{part}{end}", [flat_sheet(look, part, f, glints) for f in range(count)]); flat(f"flat_{look}_{part}{end}")

    def layers(look, part, tint=False):
        out = []
        for n, z in enumerate(shape(part)[1]):
            out.append(model(f"{look}_{part}_{n}", tint))
            if glinting(look, part, z): out.append(model(f"{look}_{part}_{n}_glint"))
        return out

    for item, look in READY.items():
        write(A / f"items/{item}.json", by_view({"type": "minecraft:model", "model": f"eternia:item/{item}"}, both(*(m for p in PARTS for m in layers(look, p)))))

    def pick(index, special, part, pre):
        usual = both(model(f"{pre}grey_{part}", index), model(f"{pre}grey_{part}_glint")) if pre else both(*layers("grey", part, index))
        return {"type": "minecraft:select", "property": "minecraft:custom_model_data", "index": index,
                "cases": [{"when": s, "model": model(f"{pre}{s}_{part}") if pre else both(*layers(s, part))} for s in special], "fallback": usual}
    forged = lambda pre: both(pick(0, BLADES, "blade", pre), pick(1, HILTS, "hilt", pre), model(f"{pre}grey_grip", 2) if pre else both(*layers("grey", "grip", 2)))
    write(A / "items/forged_sword.json", by_view(forged("flat_"), forged("")))
    (A / "models/item/forged_sword.json").unlink(missing_ok=True)


if __name__ == "__main__": main()
