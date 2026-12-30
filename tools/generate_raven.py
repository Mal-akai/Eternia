#!/usr/bin/env python3
"""The Guild raven: model, moves, skin, whistle and names for eternia.hunt.Raven.

All art is original. Boxes are painted with the painter of generate_mimics.py, through generate_fun.py.
Edit this script, not its outputs. Run from anywhere: python3 tools/generate_raven.py
"""
import json
from creature_materials import material_detail
import generate_fun as gf
from generate_mimics import A, R, Model, clip, keys, layout, ramp, wave, write

R.update({
    "raven": ramp("07070f", "10111e", "1b1d33", "2a2f50", "404a78", "7484b8"),
    "beak": ramp("0d0c10", "1a181e", "2a262c", "403a40", "5c545a", "8c8488"),
    "sash": ramp("231044", "3f1f72", "6536a0", "8f56c4", "b684de", "e4c4f6"),
    "paper": ramp("5a4630", "8a7048", "bfa470", "dcc798", "efe0b8", "fff6dc"),
    "leather": ramp("22140f", "3a2216", "563520", "7a4e2a", "a06c3c", "c89458"),
})
TINY = [.01, .01, .01]

def raven():
    m = Model(21)
    m.bone("root", None, (0, 0, 0))
    m.bone("body", "root", (0, 3, 0))
    m.cube("body", (-2, 2, -3), (4, 4, 7), "raven", "feathers")
    m.cube("body", (-1, 1, -2), (2, 1, 4), "raven")
    m.cube("body", (-2, 3, -4), (4, 3, 1), "sash", "collar")
    m.bone("tail", "body", (0, 5, 4))
    m.cube("tail", (-1, 4, 4), (2, 1, 6), "raven", "tail"); m.cube("tail", (-2, 4, 4), (4, 1, 4), "raven", "tail", .01)
    m.bone("head", "body", (0, 6, -3))
    m.cube("head", (-2, 5, -6), (4, 4, 4), "raven", "face")
    m.cube("head", (-1, 9, -4), (2, 1, 3), "raven")
    m.cube("head", (-1, 6, -8), (2, 1, 2), "beak"); m.cube("head", (0 - .5, 5.5, -9), (1, 1, 3), "beak")
    for n, s in (("l", -1), ("r", 1)):
        # Folded against the side while it sits, open while it flies: only one pair shows at a time.
        m.bone(f"fold_{n}", "body", (s * 2, 6, -2))
        m.cube(f"fold_{n}", (2 if s > 0 else -3, 3, -3), (1, 3, 8), "raven", "feathers")
        m.cube(f"fold_{n}", (1 if s > 0 else -2, 4, 4), (1, 1, 3), "raven", "tail")
        m.bone(f"wing_{n}", "body", (s * 2, 6, -1))
        m.cube(f"wing_{n}", (2 if s > 0 else -8, 5.5, -3), (6, 1, 6), "raven", "wing")
        m.bone(f"tip_{n}", f"wing_{n}", (s * 8, 6, -1))
        m.cube(f"tip_{n}", (8 if s > 0 else -14, 5.6, -2), (6, 1, 5), "raven", "wingtip")
        m.bone(f"leg_{n}", "root", (s, 2, 0))
        m.cube(f"leg_{n}", (s - .5, 0, 0), (1, 2, 1), "beak"); m.cube(f"leg_{n}", (s - .5, 0, -2), (1, 1, 2), "beak")
    m.bone("scroll", "root", (0, 0, 0))
    m.cube("scroll", (-4, -2, -1), (8, 2, 2), "paper"); m.cube("scroll", (-1, -2, -1), (2, 2, 2), "sash", "", .15)
    m.bone("parcel", "root", (0, 0, 0))
    m.cube("parcel", (-3, -5, -3), (6, 5, 6), "leather", "gift"); m.cube("parcel", (-1, 0, -1), (2, 1, 2), "sash")
    return m

def moves():
    def hide(*bones): return {b: {"scale": TINY} for b in bones}
    still = hide("wing_l", "wing_r", "scroll", "parcel")
    flat = {"leg_l": {"rotation": [40, 0, 0]}, "leg_r": {"rotation": [40, 0, 0]}}
    def fly(load, beat, amp):
        return clip(beat, True, body={"position": wave(1, 1, beat, .25)}, head=dict(rotation=wave(0, 4, beat)), tail=dict(rotation=wave(0, 8, beat)),
            wing_l=dict(rotation=wave(2, amp, beat, 0, 6)), wing_r=dict(rotation=wave(2, -amp, beat, 0, -6)),
            tip_l=dict(rotation=wave(2, amp * .7, beat, .82)), tip_r=dict(rotation=wave(2, -amp * .7, beat, .82)),
            **({load: dict(rotation=wave(0, 9, beat, .3))} if load else {}), **flat, **hide("fold_l", "fold_r", *({"scroll", "parcel"} - {load})))
    return {"format_version": "1.8.0", "animations": {
        # Looks left, looks right, tilts its head at you, shakes its feathers.
        "perch": clip(8, True, body={"rotation": keys((0, (-24, 0, 0)), (6.4, (-24, 0, 0)), (6.5, (-24, 0, 7)), (6.6, (-24, 0, -7)), (6.7, (-24, 0, 5)), (6.8, (-24, 0, 0)), (8, (-24, 0, 0)))},
            head={"rotation": keys((0, (20, 0, 0)), (1.2, (20, 0, 0)), (1.35, (20, 42, 0)), (2.4, (20, 42, 0)), (2.55, (16, -36, 0)), (3.8, (16, -36, 0)), (3.95, (20, 0, 24)), (5, (20, 0, 24)), (5.15, (20, 0, 0)), (8, (20, 0, 0)))},
            tail=dict(rotation=wave(0, 4, 2)), **still),
        "fly_scroll": fly("scroll", .4, 42),
        "fly_parcel": fly("parcel", .5, 38),
        "fly_free": fly(None, .5, 34)}}

def touch_up(m, skin, glow):
    s, g = skin.load(), glow.load()
    def shine(p, c): s[p] = g[p] = (*c, 255)
    for c in m.cubes:
        d = c["detail"]
        for face, (u, v, w, h) in layout(c).items():
            for y in range(h):
                for x in range(w):
                    p = (u + x, v + y)
                    if d == "feathers" and face in ("east", "west", "up"):
                        tone = 3.0 + material_detail("feathers",x,y,w,h,4) + (.7 if y==0 else -.5 if y==h-1 else 0)
                        s[p] = (*R["raven"][max(0,min(5,round(tone)))],255)
                    elif d in ("wing", "wingtip") and face in ("up", "down"):
                        tone = 3.5 - 1.4*y/max(1,h-1) + material_detail("feathers",x,y,w,h,5)
                        s[p] = (*R["raven"][max(0,min(5,round(tone)))],255)
                        if d == "wingtip" and y == h - 1 and x % 2: s[p] = (0, 0, 0, 0)   # fingers
                    elif d == "tail" and face in ("up", "down") and y == h - 1 and x % 2: s[p] = (*R["raven"][4], 255)
        if d == "face":
            for face, x in (("east", 1), ("west", 2)):
                u, v, w, h = layout(c)[face]; shine((u + x, v + 1), (214, 168, 255)); s[u + x, v + 2] = (*R["raven"][0], 255)
            u, v, w, h = layout(c)["north"]; shine((u, v + 1), (214, 168, 255)); shine((u + 3, v + 1), (214, 168, 255))
        elif d == "collar":
            u, v, w, h = layout(c)["north"]; shine((u + 1, v + 1), (255, 221, 99)); shine((u + 2, v + 1), (234, 179, 50))
        elif d == "wingtip":   # the magic in the outer feathers
            u, v, w, h = layout(c)["up"]
            for x in range(0, w, 2): shine((u + x, v + h - 1), (143, 86, 196))

WHISTLE = ["............", "........bb..", ".......b..b.", "..ggggggbb..", ".gGGGGGGg...", "gG.dd.GGgggg", "gGddddGGGGGg", "gGddddGgggg.", ".gG..GGg....", "..ggggg.....", "...vv.......", "..v..v......"]

def main():
    plain = gf.touch_up
    gf.touch_up = lambda m, s, g: (plain(m, s, g), touch_up(m, s, g))
    gf.entity("raven", raven(), moves(), "raven")
    im = gf.sprite([r + "...." for r in WHISTLE], dict(g="gold", b="string", d="dark", v="violet"), mirror=False)
    p = A / "textures/item/hunting/raven_whistle.png"; im.save(p)
    write(A / "models/item/raven_whistle.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "eternia:item/hunting/raven_whistle"}})
    write(A / "items/raven_whistle.json", {"model": {"type": "minecraft:model", "model": "eternia:item/raven_whistle"}})
    p = A / "lang/en_us.json"; j = json.loads(p.read_text()); j |= {"entity.eternia.raven": "Guild Raven", "item.eternia.raven_whistle": "Raven Whistle"}
    p.write_text(json.dumps(j, indent=2, ensure_ascii=False) + "\n")

if __name__ == "__main__": main()

