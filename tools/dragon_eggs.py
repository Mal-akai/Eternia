"""Dragon eggs of all twelve elements: the placed nest egg as a block, its icon, and the icons of the test eggs.

Shell colours are those of the dragons in generate_dragon_builds.py, so an egg looks like what hatches from it. The nest egg lies in a
nest of its own home: slag, ice, bones, coral and so on. Test eggs grow with the age they hatch into; male ones have a crest of horn on
top, female ones a pale band.
"""
import json
import math
from pathlib import Path
from PIL import Image
from generate_dragon_builds import ELEMENTS, FIRE, ramp

NS = "eternia_dragonkind"
ROOT = Path(__file__).resolve().parents[1] / f"src/main/resources/assets/{NS}"
NAMES = {"inferno": "fire", "glacial": "ice", "light": "light", "withered": "darkness", "tempest": "air", "earth": "earth", "lightning": "lightning",
         "water": "water", "thunder": "thunder", "acid": "acid", "psychic": "psychic", "poison": "poison"}
AGES = ("hatchling", "juvenile", "adult", "ancient", "primordial")
BONE = "5f4a3c 8d7354 b99d74 dcc698 f6ebcb".split()
WOOD = "2e1c18 56351f 86592f b5854a".split()
# Kind of nest, its colours from dark to light, and whether the marks on the shell shine at night.
NESTS = {
    "inferno": ("spike", "1b1420 3e3143 70606e a6959a", 11), "glacial": ("spike", "2f79b5 6fc0e4 bfeaf6 ffffff", 5),
    "light": ("twig", "9a5c1c d9942a ffd34f fffbe0", 7), "withered": ("spike", "5f4a3c 8d7354 b99d74 f6ebcb", 8),
    "tempest": ("puff", "6f9fa6 a8d4d4 dff2ea ffffff", 0), "earth": ("twig", "3a2417 5b4a24 6f8a34 abc05a", 0),
    "lightning": ("twig", "1e1450 43356f 8a68a8 e8c86a", 11), "water": ("puff", "8a3a5c d0607a f4988c ffd8b8", 4),
    "thunder": ("puff", "2b3450 4d5a70 93a3b8 dbe5f0", 7), "acid": ("puff", "4a5e10 7d9414 b4cc24 eef08a", 6),
    "psychic": ("spike", "5a1f6c a13a9c ff94cf fff0fb", 8), "poison": ("twig", "1c2c20 2f5f42 663093 b05fd6", 4),
}


def colours(element):
    three = ELEMENTS[NAMES[element]]
    if three is None:
        return {"hide": FIRE["ROCK"].split(), "glow": FIRE["EMBER"].split(), "belly": FIRE["BELLY"].split(), "wing": FIRE["WING"].split()}
    return {name: ramp(three[i], 7 if name == "hide" else 6) for i, name in enumerate(("hide", "glow", "belly", "wing"))}


def tone(colour, value):
    return tuple(bytes.fromhex(colour[max(0, min(len(colour) - 1, round(value)))])) + (255,)


def noise(x, y, seed=3):
    return ((int(x) * 73856093 ^ int(y) * 19349663 ^ seed * 83492791) >> 5) % 101 / 50 - 1


def near_line(x, y, points):
    """Distance to a chain of points."""
    best = 99
    for (ax, ay), (bx, by) in zip(points, points[1:]):
        t = max(0, min(1, ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2)))
        best = min(best, math.hypot(x - ax - t * (bx - ax), y - ay - t * (by - ay)))
    return best


CRACKS = ([(7, 0), (6, 4), (9, 7), (7, 11), (9, 16)], [(6, 4), (2, 6), (0, 9)], [(9, 7), (13, 6), (16, 8)], [(7, 11), (3, 13), (1, 16)])
BOLT = ([(9, 0), (5, 6), (10, 7), (6, 13), (8, 16)], [(10, 7), (14, 11)], [(5, 6), (1, 9)])


def mark(element, x, y, glow_only=False):
    """What is painted on the shell at a pixel: a colour ramp and a step on it, added to the light. None is bare shell."""
    if element in ("inferno", "withered"):
        d = min(near_line(x, y, line) for line in CRACKS)
        return ("glow", 3.6 - d * 2) if d < .75 else ("hide", -1.2) if d < 1.5 and y > 3 else None
    if element == "lightning":
        d = min(near_line(x, y, line) for line in BOLT)
        return ("glow", 4 - d * 1.6) if d < .85 else None
    if element == "glacial":
        facet = (x + y * .5) // 4 + (x - y * .6) // 5 * 3
        return ("glow", 2.2) if (x + y * .5) % 4 < .9 else ("hide", facet % 3 * .9)
    if element == "light":
        r, a = math.hypot(x - 7.5, y - 9), math.atan2(y - 9, x - 7.5)
        if r < 1.8 or r < 5 and r > 2.7 and math.cos(a * 8) > .25:
            return "glow", 1.3 - r * .2
        return ("hide", -1.1) if (y + int(x) // 2 % 2 * 2) % 4 == 0 and r > 5.5 else None
    if element == "tempest":
        d = abs(y - 8 - 2.6 * math.sin(x * .55 + .6))
        return ("glow", 2.4 - d * .5) if d < 1.1 or 4 < d < 4.9 else ("belly", 1) if 2 < d < 2.9 else None
    if element == "earth":
        if y < 5 + 1.6 * math.sin(x * 1.3):
            return "glow", -.4 + noise(x, y) * .8
        return ("hide", -1.5) if (x + math.sin(y * .7)) % 3 < 1 else ("glow", -.6) if noise(x // 2, y // 2, 8) > .75 else None
    if element == "water":
        for cx, cy, r in ((4, 6, 1.6), (10, 4, 1.2), (12, 9, 1.6), (7, 10, 1.2)):
            if math.hypot(x - cx, y - cy) < r:
                return "glow", 2
        return ("belly", 1.5 - (int(y + math.sin(x)) % 2)) if y > 11.5 + math.sin(x * .9) else None
    if element == "thunder":
        d = (y + 1.4 * math.sin(x * .8)) % 4.5
        return ("glow", 1.6) if d < 1 else ("wing", .4) if d < 2 else None
    if element == "acid":
        for cx, cy, r in ((5, 7, 2.3), (11, 9, 2.1), (7, 12.5, 1.7), (9, 4, 1.4)):
            d = math.hypot(x - cx, y - cy)
            if d < r:
                return "glow", 2.6 - (x - cx + y - cy) * .7
            if d < r + .8:
                return "hide", -1.5
        return None
    if element == "psychic":
        d, r = abs(y - 8.5) - 3.2 * math.sqrt(max(0, 1 - ((x - 7.5) / 5.6) ** 2)), math.hypot(x - 7.5, y - 8.5)
        if abs(x - 7.5) < 5.6 and d < 0:
            return ("wing", -2.5) if abs(x - 7.5) < .8 else ("glow", 3 - r * .6)
        return ("glow", .3) if abs(x - 7.5) < 6.6 and d < 1.1 else None
    if element == "poison":
        for cx, cy, r in ((5, 5, 1.9), (11, 6, 1.8), (7, 10, 2), (12, 11, 1.6), (3, 11, 1.4)):
            d = math.hypot(x - cx, y - cy)
            if d < r:
                return ("glow", 1.4) if d < r - .9 else ("belly", 0)
    return None


def shell(element, x, y, ramps):
    """Shell colour at a place on the 16x16 front of an egg: lit from the upper left, in shade below and to the right."""
    light = 3.3 - ((x - 7.5) / 7 * 1.5 + (y - 8) / 8 * 1.5) + noise(x // 2, y // 2) * .35
    if math.hypot(x - 5, y - 4.5) < 1.3:
        light += 1.2
    found = mark(element, x, y)
    if found is None:
        return tone(ramps["hide"], light)
    name, step = found
    return tone(ramps[name], (light if name == "hide" else (light - 3.3) * .6 + 1.5) + step)


def half_width(y, top, bottom, wide):
    """Half the width of an egg at height y; the widest place lies below the middle."""
    middle = top + (bottom - top) * .6
    t = (y + .5 - middle) / (middle - top if y + .5 < middle else bottom - middle)
    return wide * math.sqrt(max(0, 1 - t * t))


def egg(element, ramps, top=1, bottom=16, wide=6.4, im=None):
    im = im or Image.new("RGBA", (16, 16))
    for y in range(top, bottom):
        w = half_width(y, top, bottom, wide)
        for x in range(16):
            out = abs(x - 7.5)
            if out >= w + .15:
                continue
            u, v = 7.5 + (x - 7.5) * 6.8 / wide, (y - top) * 15 / (bottom - 1 - top)
            edge = out + 1 >= w + .15 or abs(x - 7.5) >= half_width(y + 1, top, bottom, wide) + .15
            im.putpixel((x, y), tone(ramps["hide"], 0 if x > 7 or y > 10 else 1) if edge and (x > 7 or y > 8) else shell(element, u, v, ramps))
    return im


def nest_icon(element):
    ramps, (kind, nest, _) = colours(element), NESTS[element]
    nest = nest.split()
    im = egg(element, ramps, 0, 16, 5.5)
    for x in range(16):
        out = abs(x - 7.5)
        rim = {"twig": 12 + (out < 4) - (x % 3 == 0), "puff": 13 - (x % 5 in (1, 2, 3)), "spike": 13 - (x % 4 == 1) * 2 - (x % 4 in (0, 2)) + (out < 3)}[kind]
        rim += int(out > 7)
        if im.getpixel((x, rim - 1))[3]:      # the egg is in shade where it sinks into the nest
            im.putpixel((x, rim - 1), tuple(int(v * .55) for v in im.getpixel((x, rim - 1))[:3]) + (255,))
        for y in range(max(0, rim), 16 - (out > 5) - (out > 6.5)):
            if kind == "twig":
                step = 2 + ((x + y * 2) % 5 == 0) - ((x - y * 2) % 4 == 0) * 1.5
            elif kind == "puff":
                step = 2.6 - (y - rim) * .7 + (x % 5 == 1) * .6
            else:
                step = 2.7 - (x % 4) * .7 + (y == rim) * .5
            im.putpixel((x, y), tone(nest, step - (y > 13) - (x > 11) * .7))
    if element == "inferno":
        for x, y in ((3, 14), (4, 15), (8, 14), (11, 15), (12, 14)):
            im.putpixel((x, y), tone(ramps["glow"], 2 + x % 2))
    return im


def test_icon(element, age, female):
    """The older the dragon inside, the bigger the egg; from adult on horns break through the shell."""
    ramps = colours(element)
    top, wide = (6, 5, 4, 3, 2)[age], (3.6, 4.2, 4.9, 5.5, 6.2)[age]
    im = egg(element, ramps, top, 16, wide)
    if female is not None:
        for x in range(16):
            y = 16 - max(3, (16 - top) // 3) + (abs(x - 7.5) < 3)
            if female and im.getpixel((x, y))[3]:
                im.putpixel((x, y), tone(ramps["belly"], 4.6 - x * .15))
        if not female:
            for x, y in ((7, top - 2), (7, top - 1), (8, top - 1), (7, top), (5, top + 1), (10, top + 1)):
                im.putpixel((x, y), tone(BONE, 4 - (x > 7) - (y >= top)))
    for side in (-1, 1):
        for i in range((0, 0, 1, 3, 4)[age]):
            y = top + 3 - i
            x = 7.5 + side * (int(half_width(top + 3, top, 16, wide)) + (0, 1, 1, 0)[i])
            im.putpixel((round(x - .01 * side), y), tone(BONE, 1.6 + i * .7 - (side > 0)))
    return im


# ---- The placed egg ----
def boxes(element):
    kind, _, shine = NESTS[element]
    out = []

    def box(a, b, faces, turn=None, sides=("north", "south", "east", "west", "up", "down"), glow=0):
        made = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b], "faces": {s: {"uv": faces(s, a, b), "texture": "#egg" if faces is flat else "#glow" if faces is shining else "#nest"} for s in sides}}
        if turn:
            made["rotation"] = {"origin": turn[0], "axis": turn[1], "angle": turn[2]}
        if glow:
            made["light_emission"] = glow
            made["shade"] = False
        out.append(made)

    def flat(side, a, b):
        x0, x1 = {"north": (16 - b[0], 16 - a[0]), "south": (a[0], b[0]), "east": (16 - b[2], 16 - a[2]), "west": (a[2], b[2])}.get(side, (0, 0))
        if side in ("up", "down"):      # tops show the shell just at their own height
            v = min(15, 16 - b[1])
            return [round(max(1.5, a[0]), 3), round(v, 3), round(min(14.5, b[0]), 3), round(v + 1, 3)]
        return [max(0, min(16, round(v, 3))) for v in (x0, 16 - b[1], x1, 16 - a[1])]

    def shining(side, a, b):
        return flat(side, a, b)

    def nest(side, a, b):
        w, h = {"up": (b[0] - a[0], b[2] - a[2]), "down": (b[0] - a[0], b[2] - a[2]), "east": (b[2] - a[2], b[1] - a[1]), "west": (b[2] - a[2], b[1] - a[1])}.get(side, (b[0] - a[0], b[1] - a[1]))
        u = len(out) * 3 % 5
        v = len(out) * 2 % 7
        return [u, v, round(min(16, u + max(1, w)), 3), round(min(16, v + max(1, h)), 3)]

    y = 0
    widths = [round(half_width(i, 0, 15, 5.6) * 2) / 2 for i in range(15)]
    while y < 15:
        end = y
        while end + 1 < 15 and widths[end + 1] == widths[y]:
            end += 1
        w = max(1, widths[y])
        for a, b in ((w, w * .6), (w * .84, w * .84), (w * .6, w)):
            low, high = [8 - a, 15 - end, 8 - b], [8 + a, 16 - y, 8 + b]
            around = tuple(s for s in ("north", "south", "east", "west"))
            box(low, high, flat, sides=around + ("up",) + (("down",) if y > 8 else ()))
            if shine:
                box([v - .02 for v in low], [v + .02 for v in high], shining, sides=around, glow=shine)
        y = end + 1
    if kind == "twig":
        for level, (r, thick) in enumerate(((6.6, 1.6), (7, 1.4), (6.4, 1.2))):
            for i in range(4):
                turn = ([8, level + 1, 8], "y", (22.5, -22.5, 45)[level])
                a, b = [8 - 4.6, level * 1.3, 8 - r - thick / 2], [8 + 4.6, level * 1.3 + thick, 8 - r + thick / 2]
                if i == 1: a, b = [a[0], a[1], 16 - b[2]], [b[0], b[1], 16 - a[2]]
                if i > 1:
                    a, b = [a[2], a[1], a[0]], [b[2], b[1], b[0]]
                    if i == 3: a, b = [16 - b[0], a[1], a[2]], [16 - a[0], b[1], b[2]]
                box(a, b, nest, turn)
    else:
        for i in range(12):
            angle = math.radians(i * 30 + 10)
            x, z = 8 + math.cos(angle) * 6.3, 8 + math.sin(angle) * 6.3
            size = (1.9, 1.4, 1.7)[i % 3]
            tall = {"puff": (2.6, 3.4, 2)[i % 3], "spike": (4.4, 2.8, 3.6)[i % 3]}[kind]
            if kind == "spike":
                size *= .62
                axis, lean = ("z", -22.5 if x > 8 else 22.5) if abs(x - 8) > abs(z - 8) else ("x", 22.5 if z > 8 else -22.5)
                box([x - size, 0, z - size], [x + size, tall * .65, z + size], nest, ([x, 0, z], axis, lean))
                box([x - size * .5, tall * .6, z - size * .5], [x + size * .5, tall + .8, z + size * .5], nest, ([x, 0, z], axis, lean))
            else:
                box([x - size, 0, z - size], [x + size, tall, z + size], nest, ([x, 0, z], "y", (0, 22.5, 45)[i % 3]))
    return out


def block(element):
    ramps, (kind, nest, shine) = colours(element), NESTS[element]
    name = f"{NS}:block/{element}_nest_egg"
    shells, glow, bed = (Image.new("RGBA", (16, 16)) for _ in range(3))
    for y in range(16):
        for x in range(16):
            c = shell(element, x, y, ramps)
            shells.putpixel((x, y), c)
            found = mark(element, x, y)
            if shine and found and found[0] == "glow":
                glow.putpixel((x, y), c)
            grain = {"twig": (x + y * 3) % 7 == 0, "puff": noise(x // 2, y // 2) > .3, "spike": x % 3 == 0}[kind]
            bed.putpixel((x, y), tone(nest.split(), 1.7 + grain - (y % 4 == 3 if kind == "twig" else noise(x, y // 2, 5) > .5) + noise(x, y, 9) * .3))
    folder = ROOT / "textures/block"
    folder.mkdir(exist_ok=True)
    textures = {"egg": name, "nest": name + "_bed", "particle": name}
    shells.save(folder / f"{element}_nest_egg.png")
    bed.save(folder / f"{element}_nest_egg_bed.png")
    if shine:
        glow.save(folder / f"{element}_nest_egg_glow.png")
        textures["glow"] = name + "_glow"
    model = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False, "textures": textures, "elements": boxes(element)}
    (ROOT / "models/block").mkdir(exist_ok=True)
    (ROOT / f"models/block/{element}_nest_egg.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")
    (ROOT / f"blockstates/{element}_nest_egg.json").write_text(json.dumps({"variants": {"": {"model": name}}}) + "\n")
    # Carried, dropped or framed, a nest egg shows the same model; the inventory keeps the flat icon.
    (ROOT / f"items/{element}_nest_egg.json").write_text(json.dumps({"model": {"type": "minecraft:select", "property": "minecraft:display_context",
        "cases": [{"when": "gui", "model": {"type": "minecraft:model", "model": f"{NS}:item/icons/{element}_nest_egg"}}], "fallback": {"type": "minecraft:model", "model": name}}}) + "\n")


def main():
    icons = ROOT / "textures/item/icons"
    for element in NAMES:
        block(element)
        nest_icon(element).save(icons / f"{element}_nest_egg.png")
        for age, word in enumerate(AGES):
            for prefix, female in (("", None), ("male_", False), ("female_", True)):
                test_icon(element, age, female).save(icons / f"{element}_{prefix}{word}_egg.png")


if __name__ == "__main__":
    main()
