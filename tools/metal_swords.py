"""The four metal swords, 64x64, in the look GOD chose on 2 Jan 2027 ("i want to use these swords as the basis for swords").

Every pixel sits at (t, d) on the sword's own axis: t runs along it (63 at the tip, -63 at the pommel), d across it (minus is the
lit side), so the outline is the same on both sides. A new sword needs only a blade function and its colours: see docs/ART_STYLE.md.
Original art. Run from the repository root with Pillow: python3 tools/metal_swords.py
"""
from PIL import Image
from pathlib import Path
import colorsys, json

A = Path("src/main/resources/assets/eternia")
FRAMES = 12
hexa = lambda s: tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))
ramp = lambda keys, s: dict(zip(keys, map(hexa, s.split())))
mix = lambda a, b, k: tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(3))

# ---- the shape ------------------------------------------------------------------------------------------------------
BLADE = ((63, 62, 0), (61, 50, 1), (49, 28, 2), (27, 2, 3), (1, -12, 4), (-13, -16, 3))   # from, to, half the width
NECK = ((-17, -19, "2456421"), (-20, -28, "25621"))
COLLAR = ((-50, -51, "36421"), (-52, -53, "3565421"), (-54, -56, "46521"))
GRIP = ("srqpp", "srrqp", "rqqpp")
WHEEL = (".565.", "51614", "66666", "41614", ".454.")


def row(table, t): return next((r for hi, lo, r in table if hi >= t >= lo), None)


def hilt(t, d):
    """Tone of the hilt at one pixel: 0 (dark) to 6 (light) is metal, p (dark) to s (light) is the grip."""
    a, s = abs(d), t + 31
    if t <= -52:
        x, y = (t + d + 63) // 2, (d + 63 - t) // 2
        if x < 5 and y > 58: return WHEEL[y - 59][x].strip(".") or None
    if -50 >= t >= -56:
        r = row(COLLAR, t); h = len(r) // 2
        return r[d + h] if a <= h else None
    if -35 >= t >= -49 and a <= 2: return GRIP[(-35 - t) // 2 % 3][d + 2]
    if a <= 20:
        if (a, abs(s)) in ((1, 1), (2, 0), (0, 2)): return "2"
        if a == 0 == s: return "6"
        low, high = (-4, 4) if a <= 2 else (-3, 4) if a <= 4 else (-2, 3) if a <= 8 else (-2, 2) if a <= 15 else (-1, 1)
        if low <= s <= high:
            if a <= 4: return "1" if s >= 4 else "3" if s == 3 else "5" if d > 1 or s > 1 else "6" if s > -3 else "4"
            return "1" if s >= 3 else "2" if s == 2 else ("5" if a > 15 else "4") if s == 1 else "6" if s in (0, -1) else "4"


def pixels():
    """x, y, t, d, part (blade, neck, grip, hilt) and its tone, or half the blade's width there."""
    for y in range(64):
        for x in range(64):
            t, d = x - y, x + y - 63; tone = hilt(t, d) if t < -25 else None
            if tone: yield x, y, t, d, "grip" if tone in "pqrs" else "hilt", tone
            elif t >= -16:
                if abs(d) <= row(BLADE, t): yield x, y, t, d, "blade", row(BLADE, t)
            elif t >= -28:
                r = row(NECK, t); h = len(r) // 2
                if abs(d) <= h: yield x, y, t, d, "neck", r[d + h]


PIXELS = list(pixels())
SILVER = ramp("0123456", "17181e 23252d 3b3e4a 676b7b 9a9fb0 cdd0dc f6f7fb")
IRON = ramp("0123456", "101116 1a1b22 282a33 3a3c48 51535f 6d707e 8f93a2")
BLACK_GRIP, GREEN_GRIP, IRON_GRIP, BARK_GRIP = (ramp("pqrs", s) for s in ("17181e 23252d 30333e 4a4e5c", "17181e 23252d 284240 3e5f5a", "101116 1a1b22 30333e 4a4e5c", "0d0b0e 0d0b0e 3e2821 563a2c"))


def still(blade, metal, grip):
    im = Image.new("RGBA", (64, 64))
    for x, y, t, d, part, tone in PIXELS:
        im.putpixel((x, y), (blade(t, d, tone) if part == "blade" else grip[tone] if part == "grip" else metal[tone]) + (255,))
    return im


# ---- Mythril and Adamantite -----------------------------------------------------------------------------------------
ICE = ramp("0123456", "12142a 2a2e58 4d548e 7f8ac6 a9c0ee cdeefa f4ffff")
ICE_ROWS = {0: "6", 1: "562", 2: "45621", 3: "4456321", 4: "344563210"}


def mythril(t, d, h): return ICE[ICE_ROWS[h][d + h]]


def adamantite(t, d, h):
    lit, soft, shade, core, deep, vein, spark = map(hexa, "eef6f2 b9cfc9 7f9791 16302f 0e2122 2f8f84 6fd8c4".split())
    if h <= 1: return lit if d <= 0 else shade
    if d == -h: return lit
    if d == 1 - h: return soft
    if d == h: return shade
    if d == 0: return spark if t // 2 % 7 == 0 else vein
    return core if d == h - 1 or d < 0 and t // 2 % 5 else deep


# ---- Star Metal: iron with a rainbow shine rolling over it ------------------------------------------------------------
def star_metal(f):
    im = Image.new("RGBA", (64, 64))
    for x, y, t, d, part, tone in PIXELS:
        hue = ((t + 63) / 106 + d * .018 - f / FRAMES) % 1
        shine = lambda s, v: tuple(round(q * 255) for q in colorsys.hsv_to_rgb(hue, s, v))
        if part == "blade":
            h = tone
            if t >= 62: c = (255, 255, 255)
            elif d == 0: c = mix((250, 251, 253), shine(.3, 1), .3)
            elif d < 0: c = mix((214, 218, 226) if h == 1 else (226, 229, 236) if d > -h else (190, 195, 206), shine(.5, 1), .42)
            elif d == h: c = mix((96, 100, 116), shine(.7, .72), .42)
            else: c = mix((150, 155, 170) if d > 1 else (182, 187, 199), shine(.6, .9), .42)
            if (t * 5 + d * 3) % 61 == 0 and abs(d) < h: c = (255, 255, 255)      # a few glints that stay where they are
        elif part == "grip": c = IRON_GRIP[tone]
        else:
            c, s = IRON[tone], t + 31
            if part == "hilt" and d == s == 0: c = mix((255, 255, 255), shine(.6, 1), .6)
            elif part == "hilt" and abs(d) + abs(s) <= 2: c = mix(IRON["1"], shine(.8, .8), .45)
            elif x < 5 and y > 58 and tone == "6": c = mix(IRON["6"], shine(.55, 1), .6)
        im.putpixel((x, y), c + (255,))
    return im


# ---- Nth Metal: black metal like tree bark, with gold light running through it ----------------------------------------
BARK = [hexa(s) for s in "0d0b0e 1a1618 2b2526 403735 645750".split()]
LIGHT = [hexa(s) for s in "5e3512 9a5f1a cf9028 f4c652 fff0b0".split()]
RIDGES = ("34211032", "24310213", "13421021", "31243012", "20132431")     # height of the bark, 0 is a crack


def nth_metal(f):
    im = Image.new("RGBA", (64, 64)); head = -70 + f * 172 / FRAMES       # where the light is; past the tip the sword rests dark
    for x, y, t, d, part, tone in PIXELS:
        glow = max(0, 1 - abs(t - head) / 21); tail = max(0, 1 - (head - t) / 66) * .42 if head > t else 0
        if part == "grip":       # the light shines through the dark side of the grip
            im.putpixel((x, y), (mix(BARK[0], LIGHT[0], (glow + tail * .6) * .85) if tone in "pq" else BARK_GRIP[tone]) + (255,)); continue
        if part == "blade":
            h = tone; k = int(RIDGES[(d * 2 + (t + d * 3) // 9) % 5][(t + d * 3) // 3 % 8])
            if h and d == -h: k = 4 if t // 2 % 5 else 2
            elif h and d == h: k = 1 if t // 2 % 4 else 0
            crack = k <= 1 and abs(d) < h - 1; g = min(1, glow * 1.1 + tail + (.45 if crack else 0))
            if crack and g > .5: k += 1
        else:
            s = t + 31; k = (0, 0, 1, 2, 2, 3, 4)[int(tone)]; g = (glow + tail * .6) * .85
            if part == "hilt" and d == s == 0: k, g = 4, 1
            elif part == "hilt" and abs(d) + abs(s) <= 2: g = max(g, .55)
            elif (x + 2 * y) % 7 == 0 and k > 1: k -= 1
        im.putpixel((x, y), mix(BARK[k], LIGHT[k], g) + (255,))
    return im


# ---- files ----------------------------------------------------------------------------------------------------------
def write(path, data): path.write_text(json.dumps(data, indent=2) + "\n")


def save(name, folder, frames):
    shape = {(x, y) for x in range(64) for y in range(64) if frames[0].getpixel((x, y))[3]}
    assert all((63 - y, 63 - x) in shape for x, y in shape), name + " is crooked"
    strip = Image.new("RGBA", (64, 64 * len(frames)))
    for i, im in enumerate(frames): strip.paste(im, (0, 64 * i))
    png = A / f"textures/item/{folder}/{name}.png"; strip.save(png, optimize=True)
    if len(frames) > 1: write(png.with_suffix(".png.mcmeta"), {"animation": {"frametime": 3, "interpolate": True}})
    write(A / f"models/item/{name}.json", {"parent": "eternia:item/slim_sword", "textures": {"layer0": f"eternia:item/{folder}/{name}"}})
    write(A / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"eternia:item/{name}"}})


def slim_parent():
    """minecraft:item/handheld with a thinner side: at full thickness a slim blade looks like a bar in the hand."""
    thin = lambda rotation, translation, size: {"rotation": rotation, "translation": translation, "scale": [size, size, round(size * .3, 3)]}
    write(A / "models/item/slim_sword.json", {"parent": "minecraft:item/handheld", "display": {
        "thirdperson_righthand": thin([0, -90, 55], [0, 4, .5], .85), "thirdperson_lefthand": thin([0, 90, -55], [0, 4, .5], .85),
        "firstperson_righthand": thin([0, -90, 25], [1.13, 3.2, 1.13], .68), "firstperson_lefthand": thin([0, 90, -25], [1.13, 3.2, 1.13], .68)}})


if __name__ == "__main__":
    slim_parent()
    save("magisteel_sword", "hunting", [still(mythril, SILVER, BLACK_GRIP)])
    save("adamantite_blade", "forging", [still(adamantite, SILVER, GREEN_GRIP)])
    save("orichalcum_sword", "hunting", [star_metal(f) for f in range(FRAMES)])
    save("hihiirokane_blade", "forging", [nth_metal(f) for f in range(FRAMES)])
