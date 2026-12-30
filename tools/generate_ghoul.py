#!/usr/bin/env python3
"""The Ghoul: model, texture, animations and spawn egg picture. Stats, name and loot are in generate_creatures.py.

A corpse that fed until it stopped rotting. It keeps a zombie's height, stance and proportions, so zombie, ghoul and
skeleton read as one body changing (GOD/Noxys, 26 Dec 2026): thinner than the first, not yet bare like the last. New are the
claws, the jaw and the ears; a scrap of the robe it wore in life is still tied round its hips. Original art, drawn to sit beside Excalibur: small ramps, muted colours, no noise.
Edit this script, not its outputs. Run from anywhere: python3 tools/generate_ghoul.py
"""
import json, math
from pathlib import Path
from PIL import Image
from creature_materials import material_detail
from generate_mimics import Model, keys, wave, ramp

A = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia"
SIZE = 64
RAMP = {  # dark to light: cool shadows, warm lights
    "skin": ramp("2f2935", "48414d", "645c66", "80777d", "9c9292", "b9afa8"),
    "robe": ramp("1f1614", "33241d", "4a3427", "624834", "7b5e44", "957757"),
    "bone": ramp("4a3c3a", "766255", "a08b72", "c2ae8d", "ddd0ae", "f1e8cd"),
    "gum": ramp("1c0a12", "34101b", "521a26", "742a30", "924040", "b05f55"),
    "hair": ramp("17131a", "221c25", "302832", "40363f", "51464c", "655859"),
}
EYE, EYE_DIM = (240, 200, 96), (150, 98, 46)
LIGHT = {"up": .8, "north": .15, "west": 0, "east": -.35, "south": -.6, "down": -1.5}

def ghoul():
    m = Model(1)
    m.bone("root", None, (0, 0, 0))
    for n, s in (("l", -1), ("r", 1)):
        x = s * 2
        m.bone(f"leg_{n}", "root", (x, 12, 0))
        m.cube(f"leg_{n}", (x - 1.5, 6, -1.5), (3, 6, 3), "skin", "muscle")
        m.bone(f"shin_{n}", f"leg_{n}", (x, 6, 0))
        m.cube(f"shin_{n}", (x - 1, 1, -1), (2, 5, 2), "skin", "limb")
        m.bone(f"foot_{n}", f"shin_{n}", (x, 1, 0))
        m.cube(f"foot_{n}", (x - 1.5, 0, -2.5), (3, 1, 4), "skin", "toes")
    # Shoulders where a zombie has them, but the belly has sunk in under the ribs.
    m.bone("body", "root", (0, 12, 0), (4, 0, 0))
    m.cube("body", (-3.5, 11, -2), (7, 3, 4), "robe", "belt")
    m.cube("body", (-3, 13, -1.2), (6, 4, 3), "skin", "belly")
    m.cube("body", (-4, 17, -2), (8, 7, 4), "skin", "ribs")
    for y in (14, 18, 21): m.cube("body", (-.5, y, 1.4), (1, 2, 1), "bone", "spine")
    # What is left of the robe hangs loose, front and back.
    m.bone("rag_front", "body", (0, 12, -2), (-4, 0, 0)); m.cube("rag_front", (-2, 6, -2.3), (4, 6, 1), "robe", "rag")
    m.bone("rag_back", "body", (0, 12, 2), (0, 0, 0)); m.cube("rag_back", (-3, 6, 1.4), (6, 6, 1), "robe", "rag")
    # Arms as long as a skeleton's, then claws on top of that. They hang a little forward, half way to a zombie's reach.
    for n, s in (("l", -1), ("r", 1)):
        x = s * 5.5
        m.bone(f"arm_{n}", "body", (x, 22.5, 0), (-16, 0, s * 4))
        m.cube(f"arm_{n}", (x - 1, 17, -1), (2, 6, 2), "skin", "limb")
        m.cube(f"arm_{n}", (x - 1.5, 21, -1.5), (3, 3, 3), "skin", "muscle")
        m.bone(f"fore_{n}", f"arm_{n}", (x, 17.5, 0), (-20, 0, 0))
        m.cube(f"fore_{n}", (x - 1.5, 12, -1.5), (3, 6, 3), "skin", "muscle")
        m.bone(f"hand_{n}", f"fore_{n}", (x, 12, 0), (14, 0, 0))
        m.cube(f"hand_{n}", (x - 1.5, 10.5, -1.5), (3, 2, 3), "skin", "toes")
        for z in (-1.5, -.5, .5): m.cube(f"hand_{n}", (x - .5 - s * .7, 7.6 + .5 * (z > 0), z + (z * .3)), (1, 3, 1), "bone", "claw")
    # A person's head, with a jaw that has come loose.
    m.bone("neck", "body", (0, 24, 0), (0, 0, 0))
    m.bone("head", "neck", (0, 24, 0), (-4, 0, 0))
    m.cube("head", (-4, 26, -4), (8, 6, 7), "skin", "face")
    m.cube("head", (-4.2, 24, .4), (8, 8, 4), "hair", "hair")   # lank and thin, only at the back of the skull
    m.cube("head", (-3.5, 25.2, -3.9), (7, 1, 1), "bone", "teeth_down")
    for n, s in (("l", -1), ("r", 1)):
        m.bone(f"ear_{n}", "head", (s * 4, 29, 0), (0, s * -34, s * -18))
        m.cube(f"ear_{n}", (3.8 if s > 0 else -7.8, 28, -.5), (4, 2, 1), "skin", "ear")
    m.bone("jaw", "head", (0, 26, 1), (12, 0, 0))
    m.cube("jaw", (-3.5, 23.6, -3.8), (7, 1, 5), "skin", "jaw")
    m.cube("jaw", (-3, 24.5, -3.6), (6, 1, 4), "gum", "mouth")
    return m

def pack(cubes):
    x = y = row = 0
    for c in sorted(cubes, key=lambda c: -(c["size"][1] + c["size"][2])):
        sx, sy, sz = c["size"]; w, h = 2 * (sx + sz), sy + sz
        if x + w > SIZE: x, y, row = 0, y + row, 0
        assert y + h <= SIZE, "skin atlas is full"
        c["at"] = (x, y); x += w; row = max(row, h)

def faces(c):
    (u, v), (x, y, z) = c["at"], c["size"]
    return {"north": (u + z, v + z, x, y), "east": (u, v + z, z, y), "south": (u + 2 * z + x, v + z, x, y),
            "west": (u + z + x, v + z, z, y), "up": (u + z, v, x, z), "down": (u + z + x, v, x, z)}

def tone(d, face, x, y, w, h):
    side = face not in ("up", "down"); t = 2.7 + LIGHT[face]
    if side and h > 2: t += .6 - 1.3 * y / (h - 1)
    if w > 3 and x == 0: t += .4
    if w > 3 and x == w - 1: t -= .6
    if d == "ribs":
        if side: t += (-1.1 if y in (2, 4, 6) and not (face == "north" and x in (3, 4)) else .5) + (.6 if y == 0 else 0)
        elif face == "up": t += .4
    elif d == "belly": t -= .9 + (.4 if side and x in (0, w - 1) else 0)
    elif d == "muscle": t += (.6, .1, -.6)[x % 3]
    elif d == "limb": t += .4 if x == 0 else -.2
    elif d == "toes": t += .4 if x % 2 == 0 else -.7
    elif d == "belt": t += 1.4 if side and y == 0 else (-.8 if y == 1 else 0)
    elif d == "rag": t += (.5, -.5, .2, -.8, .4, -.3)[x % 6]
    elif d == "spine": t += .5 if y == 0 else -.6
    elif d == "claw": t += 1.0 - (.0 if not side else 2.4 * (1 - y / max(1, h - 1)))
    elif d == "ear": t += .5 if y == 0 else -.8
    elif d == "face":
        if side and y == 0: t += .5
        if side and y >= 4: t -= .5   # hollow cheeks
    elif d == "jaw": t -= .5
    elif d == "hair": t += (.6, -.3, .1)[x % 3]
    if min(w,h)>=2:
        if d in ("rag","belt","hair"): t += .7*material_detail("cloth",x,y,w,h,7)
        elif d in ("muscle","limb","ribs","belly","face"): t += .55*material_detail("silk",x,y,w,h,11) - (.55 if side and y==h-1 else 0)
        elif d in ("spine","claw","teeth_down"): t += .65*material_detail("horn",x,y,w,h,4)
    return t

def paint(m):
    img = Image.new("RGBA", (SIZE, SIZE)); p = img.load()
    for c in m.cubes:
        r, d = RAMP[c["mat"]], c["detail"]
        for face, (u, v, w, h) in faces(c).items():
            for y in range(h):
                for x in range(w):
                    px = (u + x, v + y); side = face not in ("up", "down")
                    p[px] = (*r[max(0, min(5, round(tone(d, face, x, y, w, h))))], 255)
                    # Torn hems, thin hair and gappy teeth are cut out.
                    if d == "rag" and (not side or y >= h - (1, 3, 2, 1, 3, 2)[x % 6]) and not (face == "up"): p[px] = (0, 0, 0, 0)
                    if d == "hair" and (face == "down" or side and y >= h - (0, 2, 1, 3, 1)[x % 5]): p[px] = (0, 0, 0, 0)
                    # The ear narrows to its tip, which points away from the skull.
                    if d == "ear" and y == h - 1 and w == 4 and x in ((0, 1) if (face == "north") == (c["bone"] == "ear_l") else (2, 3)): p[px] = (0, 0, 0, 0)
                    if d == "teeth_down" and side and x % 2: p[px] = (*RAMP["gum"][1], 255)
            if d == "face" and face == "north":
                # Sunken sockets with a small light in each, and no nose.
                k = RAMP["skin"]
                for x, y, col in ((1, 2, k[1]), (2, 2, k[0]), (5, 2, k[0]), (6, 2, k[1]), (1, 3, k[0]), (6, 3, k[0]), (2, 3, EYE), (5, 3, EYE),
                                  (1, 4, k[1]), (2, 4, EYE_DIM), (5, 4, EYE_DIM), (6, 4, k[1]), (3, 4, k[0]), (4, 4, k[0]), (3, 5, k[1]), (4, 5, k[1])): p[u + x, v + y] = (*col, 255)
    return img

def track(length, *kv): return keys(*[(round(t * length, 3), v) for t, v in kv])
def moves():
    idle, walk, hit = {}, {}, {}
    L = 3.2
    idle["body"] = {"rotation": wave(0, 1.6, L), "position": wave(1, .15, L)}
    idle["neck"] = {"rotation": wave(0, -2, L, .1)}
    # It sniffs: two quick turns of the head, then stillness.
    idle["head"] = {"rotation": track(L, (0, (0, 0, 0)), (.3, (0, 0, 0)), (.36, (4, 16, 5)), (.5, (4, 16, 5)), (.55, (-3, -14, -6)), (.72, (-3, -14, -6)), (.8, (0, 0, 0)), (1, (0, 0, 0)))}
    idle["jaw"] = {"rotation": wave(0, 5, L, .2)}
    for n, s in (("l", 0), ("r", .4)):
        idle[f"arm_{n}"] = {"rotation": wave(0, 3, L, s)}
        idle[f"hand_{n}"] = {"rotation": wave(0, 9, L, s + .2)}
        idle[f"ear_{n}"] = {"rotation": track(L, (0, (0, 0, 0)), (.62, (0, 0, 0)), (.66, (0, 0, 14)), (.7, (0, 0, 0)), (1, (0, 0, 0)))}
    L = .9
    walk["body"] = {"rotation": wave(0, 2, L, .1, 4), "position": wave(1, .5, L, .25)}
    walk["head"] = {"rotation": wave(0, 2, L, .4, -3)}
    walk["rag_front"] = {"rotation": wave(0, 9, L, .3, -6)}; walk["rag_back"] = {"rotation": wave(0, 9, L, .1, 8)}
    for n, k in (("l", 0), ("r", .5)):
        walk[f"leg_{n}"] = {"rotation": wave(0, 30, L, k)}
        walk[f"shin_{n}"] = {"rotation": wave(0, 20, L, k + .3, 8)}
        walk[f"foot_{n}"] = {"rotation": wave(0, 14, L, k + .55)}
        walk[f"arm_{n}"] = {"rotation": wave(0, 20, L, k + .5, -10)}
        walk[f"fore_{n}"] = {"rotation": wave(0, 12, L, k + .6, -8)}
    L = .6
    hit["body"] = {"rotation": track(L, (0, (0, 0, 0)), (.25, (-14, 16, 0)), (.5, (16, -20, 0)), (1, (0, 0, 0)))}
    hit["head"] = {"rotation": track(L, (0, (0, 0, 0)), (.25, (-12, -10, 0)), (.5, (-8, 14, 0)), (1, (0, 0, 0)))}
    hit["jaw"] = {"rotation": track(L, (0, (0, 0, 0)), (.25, (30, 0, 0)), (.55, (4, 0, 0)), (1, (0, 0, 0)))}
    hit["arm_r"] = {"rotation": track(L, (0, (0, 0, 0)), (.25, (-120, 0, 24)), (.5, (-30, 0, -26)), (1, (0, 0, 0)))}
    hit["fore_r"] = {"rotation": track(L, (0, (0, 0, 0)), (.25, (-34, 0, 0)), (.5, (6, 0, 0)), (1, (0, 0, 0)))}
    hit["arm_l"] = {"rotation": track(L, (0, (0, 0, 0)), (.3, (18, 0, -14)), (.6, (-44, 0, 10)), (1, (0, 0, 0)))}
    return {"format_version": "1.8.0", "animations": {
        "idle": {"loop": True, "animation_length": 3.2, "bones": idle}, "walk": {"loop": True, "animation_length": .9, "bones": walk},
        "attack": {"loop": False, "animation_length": .6, "bones": hit}}}

def egg():
    if __package__:
        from .creature_eggs import egg_texture
    else:
        from creature_eggs import egg_texture
    return egg_texture(dict(id="ghoul", rig="biped",
                            look=dict(base="#8b8590", accent="#4e4654", eye="#f0c860")))

def main():
    m = ghoul(); pack(m.cubes)
    for b in m.bones:
        mine = [{"origin": [round(v, 2) for v in c["origin"]], "size": list(c["size"]), "uv": list(c["at"])} for c in m.cubes if c["bone"] == b["name"]]
        if mine: b["cubes"] = mine
    def write(path, obj): (A / path).write_text(json.dumps(obj, indent=1) + "\n")
    write("geo/ghoul.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{"description": {"identifier": "geometry.eternia.ghoul",
        "texture_width": SIZE, "texture_height": SIZE}, "bones": m.bones}]})
    write("animations/ghoul.animation.json", moves())
    paint(m).save(A / "textures/entity/creature/ghoul.png"); egg().save(A / "textures/item/creature/ghoul_spawn_egg.png")
    print("ghoul written")

if __name__ == "__main__": main()

