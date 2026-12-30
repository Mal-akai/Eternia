#!/usr/bin/env python3
"""The Reaper, the soul light and their names, for eternia.death. All art is original.

Boxes are painted with the painter of generate_mimics.py. Edit this script, not its outputs.
Run from anywhere: python3 tools/generate_death.py
"""
import json, math
from PIL import Image
from generate_mimics import A, SKIN, R, Model, clip, keys, layout, pack, paint, ramp, wave, write

R.update({
    "cloak": ramp("07060f", "110e20", "1d1936", "2c2750", "40396e", "5b5292"),
    "lining": ramp("120a26", "24123f", "3d1d60", "5a2c84", "7c44aa", "a26bd0"),
    "blade": ramp("26304a", "455573", "6f86a4", "9fb6cc", "cfe0ea", "ffffff"),
})
EYE, EYE_RIM = (150, 255, 236), (44, 190, 190)

def reaper():
    m = Model(21)
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, 22, 0))
    m.cube("body", (-5, 14, -3), (10, 13, 6), "cloak", "fold")
    m.cube("body", (-7, 24, -3.5), (14, 4, 7), "cloak", "fold")          # shoulders
    m.cube("body", (-4, 17, -4), (8, 1, 1), "brass", "band")             # a belt buckle of old brass
    m.bone("skirt", "body", (0, 15, 0))
    m.cube("skirt", (-6, 7, -4), (12, 8, 8), "cloak", "fold")
    m.bone("rags", "skirt", (0, 7, 0))
    m.cube("rags", (-5, 0, -3), (10, 7, 6), "cloak", "rag")
    m.bone("head", "body", (0, 27, 0))
    m.cube("head", (-4, 27, -4), (8, 8, 7), "bone", "skull")
    m.cube("head", (-5, 34, -5), (10, 3, 10), "cloak", "fold")           # hood: top, sides, back and a drooping tip
    m.cube("head", (-5, 27, -5), (1, 7, 10), "cloak", "fold"); m.cube("head", (4, 27, -5), (1, 7, 10), "cloak", "fold")
    m.cube("head", (-4, 27, 3), (8, 7, 2), "lining", "fold")
    m.bone("tip", "head", (0, 35, 5), (-35, 0, 0))
    m.cube("tip", (-2, 33, 4), (4, 4, 5), "cloak", "fold")
    m.bone("jaw", "head", (0, 29, 0)); m.cube("jaw", (-3, 25.4, -4.3), (6, 2, 5), "bone", "teeth")
    for n, s in (("arm_l", -1), ("arm_r", 1)):
        m.bone(n, "body", (s * 7, 26, 0), (28, 0, -s * 6))
        m.cube(n, (s * 7 - 2.5, 17, -2.5), (5, 10, 5), "cloak", "fold")
        m.cube(n, (s * 7 - 3, 14, -3), (6, 3, 6), "lining", "fold")      # wide sleeve
        m.cube(n, (s * 7 - 1.5, 11, -1.5), (3, 4, 3), "bone", "claw")
    m.bone("scythe", "arm_r", (7, 12, 0), (-62, 0, 0))
    m.cube("scythe", (6.5, -6, -.5), (1, 36, 1), "bark")
    m.cube("scythe", (6, 27, -1), (2, 3, 2), "brass", "band")
    for i, (z, y, h) in enumerate(((-5, 27, 4), (-9, 26, 4), (-13, 24, 3), (-16, 22, 2))):
        m.cube("scythe", (6.5, y, z), (1, h, 4), "blade", "edge")
    return m

def reaper_moves():
    drift = dict(skirt=dict(rotation=wave(0, 6, 1.6, .1, 6)), rags=dict(rotation=wave(0, 12, 1.6, .25, 12)), tip=dict(rotation=wave(0, 8, 1.6, .3)))
    return {"format_version": "1.8.0", "animations": {
        "chase": clip(1.6, True, body={"position": wave(1, 1.4, 1.6), "rotation": wave(0, 3, 1.6, 0, 16)}, head=dict(rotation=wave(0, 3, 1.6, .2, -14)), jaw=dict(rotation=wave(0, 6, .8, 0, 8)),
                      arm_r=dict(rotation=keys((0, (-20, 0, 0)), (.5, (-120, 0, 8)), (.75, (-30, 0, -10)), (1.6, (-20, 0, 0)))), arm_l=dict(rotation=wave(0, 8, 1.6, 0, 40)), **drift),
        "wait": clip(1.6, True, body={"position": wave(1, 1, 1.6)}, head=dict(rotation=wave(2, 8, 1.6)), arm_l=dict(rotation=wave(0, 6, 1.6, 0, 4)), **drift)}}

def touch_up(m, skin, glow):
    s, g = skin.load(), glow.load()
    def shine(px, col): s[px] = g[px] = (*col, 255)
    for c in m.cubes:
        f, d = layout(c), c["detail"]
        for k, (u, v, w, h) in f.items():
            side = k not in ("up", "down")
            if d == "fold" and side:
                for x in range(w):
                    if (x * 7 + len(k)) % 5 == 0:
                        for y in range(1, h): s[u + x, v + y] = (*R[c["mat"]][0 if y % 7 else 1], 255)
            if d == "rag":
                for x in range(w):
                    cut = (3, 0, 5, 1, 4, 2, 0, 4, 1, 3)[(x + 3 * len(k)) % 10]
                    for y in range(h):
                        if not side or y >= h - cut: s[u + x, v + y] = (0, 0, 0, 0)
            if d == "edge" and k in ("east", "west"):
                for x in range(w): s[u + x, v + h - 1] = (*R["blade"][5], 255); g[u + x, v + h - 1] = (*R["blade"][4], 255)
        u, v, w, h = f["north"]
        if d == "skull":
            for y in range(h):
                for x in (0, w - 1): s[u + x, v + y] = (*R["bone"][1], 255)
            for ox in (1, 5):
                for x in range(2):
                    for y in range(3): s[u + ox + x, v + 2 + y] = (14, 8, 24, 255)
                shine((u + ox, v + 3), EYE_RIM); shine((u + ox + 1, v + 3), EYE_RIM)
                shine((u + (2 if ox == 1 else 5), v + 3), EYE)
            for x in (3, 4): s[u + x, v + 5] = (30, 18, 34, 255)
            for x in range(1, 7): s[u + x, v + 7] = (*R["bone"][0 if x % 2 else 4], 255)
        elif d == "teeth":
            for x in range(w): s[u + x, v] = (*R["bone"][4 if x % 2 else 0], 255)

def entity(name, m, anims):
    pack(m.cubes)
    for b in m.bones:
        mine = [{"origin": [round(v, 2) for v in c["origin"]], "size": list(c["size"]), "uv": {f: {"uv": [r[0], r[1]], "uv_size": [r[2], r[3]]} for f, r in layout(c).items()}} for c in m.cubes if c["bone"] == b["name"]]
        if mine: b["cubes"] = mine
    write(A / f"geo/{name}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": f"geometry.eternia.{name}", "texture_width": SKIN, "texture_height": SKIN}, "bones": m.bones}]})
    write(A / f"animations/{name}.animation.json", anims)
    skin, glow = paint(m); touch_up(m, skin, glow)
    folder = A / "textures/entity/death"; folder.mkdir(parents=True, exist_ok=True)
    skin.save(folder / f"{name}.png"); glow.save(folder / f"{name}_glow.png")

def soul_light(tones=((24, 74, 120), (40, 140, 190), (92, 214, 232), (180, 250, 246), (255, 255, 255))):
    """A small flame with a face-less, friendly spark in it, 16x16."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            cx, cy = x - 7.5, y - 9.5
            r = math.hypot(cx, cy) if cy > 0 else math.hypot(cx * (1 + -cy * .16), cy * .62)
            r += .35 * math.sin(y * 1.7 + x)
            if r < 5.6: im.putpixel((x, y), (*tones[4 if r < 1.6 else 3 if r < 2.9 else 2 if r < 4 else 1 if r < 4.9 else 0], 255))
    for x, y in ((2, 4), (13, 6), (12, 2)): im.putpixel((x, y), (*tones[3], 255))
    return im

def bell():
    """A small golden bell in a bent wooden boomerang, 16x16."""
    im = Image.new("RGBA", (16, 16)); px = im.putpixel
    wood, gold = [(58, 34, 20), (112, 68, 36), (160, 104, 56), (204, 150, 88)], [(92, 54, 14), (176, 112, 26), (232, 176, 52), (255, 226, 124), (255, 250, 214)]
    for i in range(7):                                                    # two arms, meeting at the top
        for s in (-1, 1):
            x, y = 7.5 + s * (i + .5), 1 + i * .75
            for k in range(3): px((int(x), int(y) + k), (*wood[(3, 2, 1)[k]], 255))
            px((int(x), int(y) + 3), (*wood[0], 255))
    for s in (0, 15): px((s if s else 0, 6), (*wood[0], 255))
    rows = {5: 1, 6: 2, 7: 3, 8: 3, 9: 3, 10: 4, 11: 4, 12: 5}
    for y, w in rows.items():
        for x in range(8 - w, 8 + w):
            t = (x - (8 - w)) / (2 * w - 1)
            px((x, y), (*gold[0 if x in (8 - w, 7 + w) or y == 12 and t > .8 else 4 if .2 < t < .32 and y < 10 else 3 if t < .42 else 2 if t < .7 else 1], 255))
    for x in range(3, 13): px((x, 13), (*gold[1 if x % 3 else 0], 255))
    for x, y in ((7, 14), (8, 14), (7, 15), (8, 15)): px((x, y), (*gold[1 if x == 8 else 2], 255))
    return im

def main():
    entity("reaper", reaper(), reaper_moves())
    p = A / "textures/item/death"; p.mkdir(parents=True, exist_ok=True); soul_light().save(p / "soul_light.png"); bell().save(p / "boomerang_bell.png")
    write(A / "items/soul_light.json", {"model": {"type": "minecraft:model", "model": "eternia:item/soul_light"}})
    write(A / "models/item/soul_light.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "eternia:item/death/soul_light"}})
    soul_light(((112, 58, 14), (190, 112, 24), (240, 180, 54), (255, 230, 138), (255, 255, 240))).save(p / "soul_light_gold.png")   # the player's own, in the soulbinding ritual
    write(A / "items/soul_light_gold.json", {"model": {"type": "minecraft:model", "model": "eternia:item/soul_light_gold"}})
    write(A / "models/item/soul_light_gold.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "eternia:item/death/soul_light_gold"}})
    write(A / "items/boomerang_bell.json", {"model": {"type": "minecraft:model", "model": "eternia:item/boomerang_bell"}})
    write(A / "models/item/boomerang_bell.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "eternia:item/death/boomerang_bell"}})
    write(A.parents[1] / "data/eternia/recipe/boomerang_bell.json", {"type": "minecraft:crafting_shaped", "pattern": ["GPG", "GBG", " S "], "key": {"G": "minecraft:gold_ingot", "P": "minecraft:ender_pearl", "B": "minecraft:bone", "S": "minecraft:stick"}, "result": {"id": "eternia:boomerang_bell", "count": 1}})
    p = A / "lang/en_us.json"; j = json.loads(p.read_text())
    j.update({"entity.eternia.reaper": "The Reaper", "key.eternia.body": "Get My Body Back", "item.eternia.boomerang_bell": "Boomerang Bell"})
    p.write_text(json.dumps(j, indent=2, ensure_ascii=False) + "\n")

if __name__ == "__main__": main()
