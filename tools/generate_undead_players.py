#!/usr/bin/env python3
"""What a player looks like after turning: a ghoul keeps their own skin under dead flesh, a skeleton has only bones.

ghoul.png and ghoul_slim.png lie over the player's skin (half see-through where their clothes and face should show),
skeleton.png is a body of its own. Same colours as the ghoul creature, so the stages read as one body changing.
The layout matches src/main/java/eternia/race/client/UndeadClient.java: change both together.
Original art. Edit this script, not its outputs. Run from anywhere: python3 tools/generate_undead_players.py
"""
from pathlib import Path
from PIL import Image
from generate_ghoul import RAMP, EYE, EYE_DIM, LIGHT

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia/textures/entity/undead_player"
SKIN, BONE, ROBE, GUM = RAMP["skin"], RAMP["bone"], RAMP["robe"], RAMP["gum"]

def faces(u, v, x, y, z):
    return {"up": (u + z, v, x, z), "down": (u + z + x, v, x, z), "west": (u, v + z, z, y), "north": (u + z, v + z, x, y),
            "east": (u + z + x, v + z, z, y), "south": (u + 2 * z + x, v + z, x, y)}

def box(img, at, size, paint):
    """paint(face, x, y, w, h) gives (ramp, tone, alpha) or an RGBA colour, or None for nothing."""
    p = img.load()
    for f, (u, v, w, h) in faces(*at, *size).items():
        for y in range(h):
            for x in range(w):
                c = paint(f, x, y, w, h)
                if c is None: continue
                if len(c) == 3: r, t, a = c; c = (*r[max(0, min(5, round(t)))], a)
                p[u + x, v + y] = c

def shade(f, x, y, w, h):
    t = 2.8 + LIGHT[f]
    if f not in ("up", "down"): t += .5 - 1.1 * y / max(1, h - 1)
    return t + (.4 if x == 0 else -.5 if x == w - 1 else 0)

def claws(img, u, v):
    box(img, (u, v), (1, 3, 1), lambda f, x, y, w, h: (BONE, (3.6, 2.6, 1.2)[min(y, 2)] if f not in ("up", "down") else 3, 255))

def ghoul(slim):
    img = Image.new("RGBA", (64, 64)); arm = 3 if slim else 4
    def head(f, x, y, w, h):
        t = shade(f, x, y, w, h)
        if f == "north":
            sock = {(1, 3): 1, (2, 3): 0, (5, 3): 0, (6, 3): 1, (1, 4): 0, (6, 4): 0, (1, 5): 1, (2, 5): 1, (5, 5): 1, (6, 5): 1}
            if (x, y) in ((2, 4), (5, 4)): return (*EYE, 255)
            if (x, y) in sock: return (SKIN, sock[x, y], 255)
            if y == 7 and 1 <= x <= 6: return (BONE, 4, 255) if x % 2 else (GUM, 1, 255)   # the lips are gone
            if y == 6 and 2 <= x <= 5: return (GUM, 1, 230)
        # The hair is left as it was, and the dead skin ends in a ragged edge behind the cheeks.
        if f == "north" and y >= 2 + (x in (0, 3, 7)): return (SKIN, t, 190)
        if f in ("east", "west") and y >= 3 and (x if f == "west" else 7 - x) > 5 - y % 2: return (SKIN, t, 190)
        return None
    box(img, (0, 0), (8, 8, 8), head)
    def torso(f, x, y, w, h):
        t = shade(f, x, y, w, h)
        # Clothes torn open over the ribs, on one side in front and across the back.
        hole = f == "north" and 4 <= x <= 6 + (y in (5, 6)) and 3 <= y <= 8 or f == "south" and 1 <= x <= 5 and 2 <= y <= 5 + x % 2
        if hole: return (SKIN, t + (-1.2 if y % 2 else .5), 255)
        return (ROBE, t - 1, 95 if y < 9 else 125)
    box(img, (16, 16), (8, 12, 4), torso)
    def limb(torn):
        def paint(f, x, y, w, h):
            t = shade(f, x, y, w, h)
            if f == "up": return (ROBE, t - 1, 95)
            if f == "down": return (SKIN, t, 255)
            if y < torn + (0, 2, 1, 3)[(x + (f in ("west", "south"))) % 4]: return (ROBE, t - 1, 95)
            return (SKIN, t + (.6, 0, -.5, .2)[x % 4] - (.5 if y == h - 3 else 0), 255)
        return paint
    for at in ((40, 16), (32, 48)): box(img, at, (arm, 12, 4), limb(4))
    for at in ((0, 16), (16, 48)): box(img, at, (4, 12, 4), limb(7))
    claws(img, 32, 0)
    return img

def skeleton():
    img = Image.new("RGBA", (64, 64))
    def skull(f, x, y, w, h):
        t = shade(f, x, y, w, h) + .9
        if f == "north":
            dark = {(1, 3): 1, (2, 3): 0, (5, 3): 0, (6, 3): 1, (1, 4): 0, (6, 4): 0, (1, 5): 1, (2, 5): 1, (5, 5): 1, (6, 5): 1, (3, 5): 1, (4, 5): 1}
            if (x, y) in ((2, 4), (5, 4)): return (*EYE_DIM, 255)
            if (x, y) in dark: return (ROBE, 0, 255)
            if y == 7: return (BONE, 4.4 if x % 2 else 1, 255)
            if y == 6: t -= .8 if x in (0, 7) else 0
        elif f in ("east", "west") and y == 7 and 1 < x < 6: t -= 1.4
        elif f == "up" and (x, y) in ((5, 2), (5, 3), (4, 4)): t -= 2   # an old crack
        return (BONE, t, 255)
    box(img, (0, 0), (8, 8, 8), skull)
    def ribs(f, x, y, w, h):
        if f == "up": return (BONE, 3.6, 255) if y in (1, 2) else None
        if f == "down" or y > 8: return None
        if f == "north" and x in (3, 4) and y < 6: return (BONE, 4 - y * .25, 255)   # breastbone
        if y % 2 or f == "north" and y > 5 and x in (3, 4): return None
        return (BONE, 4.2 - y * .2 + LIGHT[f] - (.8 if x in (0, w - 1) and f in ("north", "south") else 0), 255)
    box(img, (16, 16), (8, 12, 4), ribs)
    box(img, (0, 32), (2, 11, 2), lambda f, x, y, w, h: (BONE, 3 + LIGHT[f] * .5 - (1.3 if y % 2 else 0), 255))   # spine
    box(img, (8, 32), (6, 2, 3), lambda f, x, y, w, h: (BONE, 3.4 + LIGHT[f] - y * .8, 255))                       # hips
    # What is left of their clothes: a belt cloth, the same one the ghoul wears.
    box(img, (26, 32), (7, 5, 4), lambda f, x, y, w, h: None if f in ("up", "down") or y >= h - (2, 0, 1, 3, 1)[x % 5] else (ROBE, shade(f, x, y, w, h) + (.9 if y == 0 else 0), 255))
    def bone(f, x, y, w, h):
        t = shade(f, x, y, w, h) + .7
        if f not in ("up", "down"): t += .7 if y in (0, 1, 5, 6) else -.4
        return (BONE, t, 255)
    for at in ((40, 16), (0, 16)): box(img, at, (2, 12, 2), bone)
    claws(img, 32, 0)
    return img

PALE = [(108, 104, 128), (140, 137, 158), (172, 170, 186), (198, 196, 207), (217, 215, 222), (233, 231, 234)]
BLOOD, BLOOD_DARK = (214, 40, 44), (104, 14, 28)

def vampire(slim):
    """The player's own face and hands with the warmth gone, red eyes and two fangs."""
    img = Image.new("RGBA", (64, 64)); arm = 3 if slim else 4
    def head(f, x, y, w, h):
        t = shade(f, x, y, w, h) + .6
        if f == "north":
            if y == 4 and x in (1, 6): return (*PALE[5], 255)
            if y == 4 and x in (2, 5): return (*BLOOD, 255)
            if y == 5 and x in (1, 2, 5, 6): return (*PALE[0], 120)       # tired eyes
            if y == 6 and 2 <= x <= 5: return (*BLOOD_DARK, 150) if x in (3, 4) else (*PALE[5], 255)   # fangs over the lip
            if y == 7 and x in (2, 5): return (*PALE[4], 235)
            if y >= 2 + (x in (0, 3, 7)): return (PALE, t, 125)
        if f in ("east", "west") and y >= 3 and (x if f == "west" else 7 - x) > 5 - y % 2: return (PALE, t, 125)
        return None
    box(img, (0, 0), (8, 8, 8), head)
    def hand(f, x, y, w, h):
        if f == "up": return None
        # The blood drains out of the arm toward the nails.
        if f != "down" and y == 11 and x % 2: return (*PALE[0], 220)
        a = 150 if f == "down" else max(0, min(150, (y - 2) * 25))
        return (PALE, shade(f, x, y, w, h) + .8, a) if a else None
    for at in ((40, 16), (32, 48)): box(img, at, (arm, 12, 4), hand)
    return img

def main():
    OUT.mkdir(parents=True, exist_ok=True)
    ghoul(False).save(OUT / "ghoul.png"); ghoul(True).save(OUT / "ghoul_slim.png"); skeleton().save(OUT / "skeleton.png")
    vampire(False).save(OUT / "vampire.png"); vampire(True).save(OUT / "vampire_slim.png")
    Image.new("RGBA", (64, 64)).save(OUT / "nothing.png")
    print("undead players written")

if __name__ == "__main__": main()
