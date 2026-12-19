#!/usr/bin/env python3
"""Generates Eternia's placeholder ("graybox") dragon: model, texture and the full animation set.

Original, procedurally generated stand-in art so the Dragonkind code can run, be tested and be balanced
before final dragon art exists. Replace the three output files with real art later; bone and animation
names are the contract the code relies on.

Outputs (under src/main/resources/assets/eternia/):
  geo/graybox_dragon.geo.json
  animations/graybox_dragon.animation.json
  textures/entity/graybox_dragon.png
Usage: python3 tools/graybox_dragon.py  (needs Pillow)
"""
import json, math, os, random
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia"
TEX = 256

# ---------------------------------------------------------------- skeleton
# name, parent, pivot [x, y, z] in pixels (Bedrock axes: +Y up, model faces -Z), cubes [(origin, size)]
BONES = [
    ("root", None, [0, 0, 0], []),
    ("body", "root", [0, 22, 0], [([-9, 15, -14], [18, 15, 30])]),
    ("chest", "body", [0, 23, -12], [([-8, 14, -22], [16, 14, 10])]),
    ("neck1", "chest", [0, 26, -21], [([-4, 22, -29], [8, 8, 8])]),
    ("neck2", "neck1", [0, 27, -28], [([-3.5, 23, -36], [7, 7, 8])]),
    ("neck3", "neck2", [0, 28, -35], [([-3, 24, -43], [6, 6, 8])]),
    ("neck4", "neck3", [0, 29, -42], [([-3, 25, -49], [6, 6, 7])]),
    ("head", "neck4", [0, 30, -48], [([-5, 27, -57], [10, 8, 10]), ([-3.5, 27, -66], [7, 4, 9])]),
    ("lowerjaw", "head", [0, 28, -56], [([-3.2, 25, -65], [6.4, 2, 9])]),
    ("lefthorn", "head", [3, 34, -50], [([2, 34, -49], [2, 2, 9])]),
    ("righthorn", "head", [-3, 34, -50], [([-4, 34, -49], [2, 2, 9])]),
    ("tail1", "body", [0, 23, 15], [([-6, 17, 15], [12, 10, 12])]),
    ("tail2", "tail1", [0, 22, 26], [([-4.5, 18, 26], [9, 8, 12])]),
    ("tail3", "tail2", [0, 21, 37], [([-3, 18.5, 37], [6, 6, 12])]),
    ("tail4", "tail3", [0, 20, 48], [([-2, 19, 48], [4, 4, 12]), ([-0.5, 23, 50], [1, 4, 8])]),
    ("leftfrontleg", "chest", [7, 18, -16], [([5, 8, -19], [5, 11, 6])]),
    ("leftfrontfoot", "leftfrontleg", [7.5, 8, -16], [([5, 0, -21], [5, 8, 7])]),
    ("rightfrontleg", "chest", [-7, 18, -16], [([-10, 8, -19], [5, 11, 6])]),
    ("rightfrontfoot", "rightfrontleg", [-7.5, 8, -16], [([-10, 0, -21], [5, 8, 7])]),
    ("leftbackleg", "body", [7, 19, 9], [([5, 8, 5], [6, 12, 8])]),
    ("leftbackfoot", "leftbackleg", [8, 8, 9], [([5, 0, 3], [6, 8, 8])]),
    ("rightbackleg", "body", [-7, 19, 9], [([-11, 8, 5], [6, 12, 8])]),
    ("rightbackfoot", "rightbackleg", [-8, 8, 9], [([-11, 0, 3], [6, 8, 8])]),
    ("leftwing", "body", [8, 29, -8], [([8, 28, -10], [24, 3, 4]), ([8, 29.5, -6], [24, 0, 18])]),
    ("leftwingtip", "leftwing", [32, 29.5, -8], [([32, 28.5, -9], [22, 2, 3]), ([32, 29.5, -6], [22, 0, 14])]),
    ("rightwing", "body", [-8, 29, -8], [([-32, 28, -10], [24, 3, 4]), ([-32, 29.5, -6], [24, 0, 18])]),
    ("rightwingtip", "rightwing", [-32, 29.5, -8], [([-54, 28.5, -9], [22, 2, 3]), ([-54, 29.5, -6], [22, 0, 14])]),
    ("eyes", "head", [0, 32, -56], [([-4.6, 31, -56.6], [9.2, 1.5, 0.5])]),
]

# ---------------------------------------------------------------- UV packing (box UV, shelf packer)
def pack(cubes):
    x = y = shelf = 0
    out = []
    for (_, size) in cubes:
        w = math.ceil(2 * (size[0] + size[2]))
        h = math.ceil(size[1] + size[2])
        if x + w > TEX:
            x, y, shelf = 0, y + shelf + 1, 0
        out.append((x, y, w, h))
        x += w + 1
        shelf = max(shelf, h)
    assert y + shelf <= TEX, "texture too small"
    return out

all_cubes = [c for b in BONES for c in b[3]]
regions = pack(all_cubes)

geo_bones, k = [], 0
for name, parent, pivot, cubes in BONES:
    bone = {"name": name, "pivot": pivot}
    if parent:
        bone["parent"] = parent
    if cubes:
        bone["cubes"] = []
        for origin, size in cubes:
            u, v, _, _ = regions[k]; k += 1
            bone["cubes"].append({"origin": origin, "size": size, "uv": [u, v]})
    geo_bones.append(bone)

geo = {"format_version": "1.12.0", "minecraft:geometry": [{
    "description": {"identifier": "geometry.eternia.graybox_dragon", "texture_width": TEX, "texture_height": TEX,
                    "visible_bounds_width": 8, "visible_bounds_height": 5, "visible_bounds_offset": [0, 1.5, 0]},
    "bones": geo_bones}]}

# ---------------------------------------------------------------- texture
rng = random.Random(7)
img = Image.new("RGBA", (TEX, TEX), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
BASE = (92, 96, 104); BELLY = (150, 146, 132); MEMBRANE = (70, 74, 84); EYE = (235, 200, 80)
k = 0
for name, _, _, cubes in BONES:
    for origin, size in cubes:
        u, v, w, h = regions[k]; k += 1
        z = math.ceil(size[2]); x = math.ceil(size[0]); y = math.ceil(size[1])
        colour = EYE if name == "eyes" else MEMBRANE if size[1] == 0 else BASE
        for px in range(u, u + w):
            for py in range(v, v + h):
                n = rng.randint(-10, 10)
                scale = 8 if ((px // 2 + py // 2) % 3 == 0) else 0
                c = tuple(max(0, min(255, ch + n - scale)) for ch in colour) + (255,)
                img.putpixel((px, py), c)
        if colour is BASE and y > 0:   # lighter underside region ("down" face)
            d.rectangle([u + z + x, v, u + z + 2 * x - 1, v + z - 1], fill=BELLY + (255,))
        if colour is not EYE:          # darker outline so boxes read at a distance
            d.rectangle([u, v, u + w - 1, v + h - 1], outline=tuple(int(c * .7) for c in colour) + (255,))
os.makedirs(ROOT / "textures/entity", exist_ok=True)
img.save(ROOT / "textures/entity/graybox_dragon.png")

# ---------------------------------------------------------------- animations
STEP = 0.05

def track(length, fn, loop):
    """Samples fn(t) -> [x, y, z] into a keyframe map. Loops end on their first frame."""
    n = max(1, round(length / STEP))
    keys = {}
    for i in range(n + 1):
        t = round(i * STEP, 4)
        v = fn(t if not (loop and i == n) else 0.0)
        keys[f"{t:g}"] = [round(c, 3) for c in v]
    return keys

def clip(length, loop, channels):
    bones = {}
    for (bone, channel), fn in channels.items():
        bones.setdefault(bone, {})[channel] = track(length, fn, loop)
    return {"loop": True if loop else "hold_on_last_frame", "animation_length": length, "bones": bones}

S = math.sin
def ease(t, a, b):
    """0 before a, 1 after b, smooth in between."""
    if t <= a: return 0.0
    if t >= b: return 1.0
    x = (t - a) / (b - a); return x * x * (3 - 2 * x)
def pulse(t, a, peak, b):
    """Rises from 0 at a to 1 at peak, back to 0 at b."""
    return ease(t, a, peak) * (1 - ease(t, peak, b))

# Folded wings lie back along the body (checked with the offline preview: Y swings back, Z droops).
FOLDED = {("leftwing", "rotation"): lambda t: [0, -80, 15], ("rightwing", "rotation"): lambda t: [0, 80, -15],
          ("leftwingtip", "rotation"): lambda t: [0, 0, 0], ("rightwingtip", "rotation"): lambda t: [0, 0, 0]}

def gait(length, stride, bob, neck=4.0):
    w = 2 * math.pi / length
    return {
        ("leftfrontleg", "rotation"): lambda t: [stride * S(w * t), 0, 0],
        ("rightbackleg", "rotation"): lambda t: [stride * S(w * t), 0, 0],
        ("rightfrontleg", "rotation"): lambda t: [-stride * S(w * t), 0, 0],
        ("leftbackleg", "rotation"): lambda t: [-stride * S(w * t), 0, 0],
        ("leftfrontfoot", "rotation"): lambda t: [max(0, -stride * .8 * S(w * t)), 0, 0],
        ("rightfrontfoot", "rotation"): lambda t: [max(0, stride * .8 * S(w * t)), 0, 0],
        ("body", "position"): lambda t: [0, bob * abs(S(w * t)), 0],
        ("neck1", "rotation"): lambda t: [neck * S(2 * w * t), 0, 0],
        ("tail1", "rotation"): lambda t: [0, 8 * S(w * t), 0],
        ("tail3", "rotation"): lambda t: [0, 10 * S(w * t - 1), 0],
        **FOLDED,
    }

def flap(length, amp, glide=False):
    w = 2 * math.pi / length
    a = (lambda t: 10 * S(w * t)) if glide else (lambda t: amp * S(w * t))
    return {
        ("leftwing", "rotation"): lambda t: [0, 0, a(t)],
        ("rightwing", "rotation"): lambda t: [0, 0, -a(t)],
        ("leftwingtip", "rotation"): lambda t: [0, 0, .6 * a(t - .1)],
        ("rightwingtip", "rotation"): lambda t: [0, 0, -.6 * a(t - .1)],
        ("body", "position"): lambda t: [0, -2 * S(w * t), 0],
        ("leftfrontleg", "rotation"): lambda t: [40, 0, 0], ("rightfrontleg", "rotation"): lambda t: [40, 0, 0],
        ("leftbackleg", "rotation"): lambda t: [55, 0, 0], ("rightbackleg", "rotation"): lambda t: [55, 0, 0],
        ("tail1", "rotation"): lambda t: [4 * S(w * t), 0, 0],
        ("tail3", "rotation"): lambda t: [6 * S(w * t - 1), 0, 0],
    }

def strike(length, hit, neck=(-25, 30), jaw=35, lunge=4, extra=None):
    """Wind-up, lunge peaking at `hit` seconds, recover. Hit frames are where the jaw is furthest out."""
    ch = dict(FOLDED)
    ch[("neck1", "rotation")] = lambda t: [neck[0] * pulse(t, 0, hit * .55, hit) + neck[1] * pulse(t, hit * .55, hit, length), 0, 0]
    ch[("neck3", "rotation")] = lambda t: [neck[1] * .5 * pulse(t, hit * .55, hit, length), 0, 0]
    ch[("neck1", "position")] = lambda t: [0, 0, -lunge * pulse(t, hit * .55, hit, length)]
    ch[("lowerjaw", "rotation")] = lambda t: [jaw * pulse(t, hit * .3, hit * .8, hit * 1.05), 0, 0]
    if extra: ch.update(extra)
    return clip(length, False, ch)

def head_hold(length, jaw, head=0, neck=0, loop=False):
    ch = dict(FOLDED)
    ch[("lowerjaw", "rotation")] = lambda t: [jaw * ease(t, 0, .25) * (1 - ease(t, length - .25, length)) if not loop else jaw, 0, 0]
    ch[("head", "rotation")] = lambda t: [head * ease(t, 0, .3) * (1 - ease(t, length - .3, length)), 0, 0]
    ch[("neck1", "rotation")] = lambda t: [neck * ease(t, 0, .3) * (1 - ease(t, length - .3, length)), 0, 0]
    return clip(length, loop, ch)

A = {}
# Locomotion loops
A["idle"] = clip(4.0, True, {**FOLDED, ("body", "position"): lambda t: [0, .4 * S(math.pi * t / 2), 0],
                              ("neck1", "rotation"): lambda t: [2 * S(math.pi * t / 2), 0, 0],
                              ("tail2", "rotation"): lambda t: [0, 6 * S(math.pi * t / 2), 0]})
A["walk"] = clip(1.6, True, gait(1.6, 22, .6))
A["stalk"] = clip(2.2, True, {**gait(2.2, 14, .3, 2), ("neck1", "position"): lambda t: [0, -2, 0], ("body", "position"): lambda t: [0, -2, 0]})
A["run"] = clip(0.9, True, gait(0.9, 34, 1.4, 6))
A["alert"] = clip(2.0, True, {**FOLDED, ("neck1", "rotation"): lambda t: [-12, 0, 0], ("head", "rotation"): lambda t: [0, 15 * S(math.pi * t), 0]})
A["look"] = clip(3.0, True, {**FOLDED, ("head", "rotation"): lambda t: [0, 30 * S(2 * math.pi * t / 3), 0]})
A["fly"] = clip(1.2, True, flap(1.2, 45))
A["hover"] = clip(0.9, True, {**flap(0.9, 55), ("body", "rotation"): lambda t: [-25, 0, 0]})
A["sprint"] = clip(0.8, True, {**flap(0.8, 30), ("body", "rotation"): lambda t: [8, 0, 0]})
A["glide"] = clip(3.0, True, flap(3.0, 0, glide=True))
A["bank"] = clip(1.4, True, {**flap(1.4, 35), ("body", "rotation"): lambda t: [0, 0, 18]})
# Transitions and states
A["takeoff"] = clip(1.2, False, {**flap(0.6, 60), ("body", "rotation"): lambda t: [-30 * ease(t, 0, .5), 0, 0]})
A["brake"] = clip(1.0, False, {**flap(0.5, 50), ("body", "rotation"): lambda t: [-35 * pulse(t, 0, .4, 1.0), 0, 0]})
A["death"] = clip(2.0, False, {**FOLDED, ("body", "rotation"): lambda t: [0, 0, 90 * ease(t, .2, 1.4)],
                                ("neck1", "rotation"): lambda t: [30 * ease(t, .5, 1.6), 0, 0],
                                ("lowerjaw", "rotation"): lambda t: [25 * ease(t, .4, 1.0), 0, 0]})
A["fallen"] = clip(1.0, False, {**FOLDED, ("body", "rotation"): lambda t: [0, 0, 90], ("neck1", "rotation"): lambda t: [30, 0, 0]})
A["feed"] = clip(2.4, False, {**FOLDED, ("neck1", "rotation"): lambda t: [45 * pulse(t, 0, .5, 2.4), 0, 0],
                               ("lowerjaw", "rotation"): lambda t: [20 * abs(S(6 * t)) * pulse(t, .4, .8, 2.2), 0, 0]})
A["rage"] = clip(2.0, False, {**flap(0.5, 40), ("neck1", "rotation"): lambda t: [-35 * pulse(t, 0, .4, 1.8), 0, 0],
                               ("lowerjaw", "rotation"): lambda t: [45 * pulse(t, .2, .5, 1.8), 0, 0]})
A["brace"] = clip(1.0, False, {**FOLDED, ("body", "position"): lambda t: [0, -3 * ease(t, 0, .3), 0],
                                ("neck1", "rotation"): lambda t: [15 * ease(t, 0, .3), 0, 0]})
A["coil"] = clip(1.0, False, {**FOLDED, ("body", "position"): lambda t: [0, -4 * ease(t, 0, .4), 2 * ease(t, 0, .4)],
                               ("tail1", "rotation"): lambda t: [0, 30 * ease(t, 0, .5), 0]})
# Attacks: hit frame noted in the name of each call (seconds)
A["bite"] = strike(1.0, .30)
A["snatch"] = strike(1.1, .35, lunge=6)
A["maul"] = strike(1.4, .45, neck=(-30, 40), jaw=45)
A["clamp"] = strike(1.6, .40, jaw=40, extra={("head", "rotation"): lambda t: [0, 0, 20 * S(12 * t) * ease(t, .4, .6)]})
A["breath"] = head_hold(2.5, 40, head=-10, neck=-5)
A["cast"] = head_hold(1.5, 30, head=-20)
A["tail"] = clip(1.2, False, {**FOLDED, ("tail1", "rotation"): lambda t: [0, 70 * pulse(t, 0, .45, 1.2), 0],
                               ("tail3", "rotation"): lambda t: [0, 40 * pulse(t, .1, .5, 1.2), 0],
                               ("body", "rotation"): lambda t: [0, -20 * pulse(t, 0, .45, 1.2), 0]})
A["sweep"] = clip(2.7, False, {**FOLDED, ("neck1", "rotation"): lambda t: [0, 50 * S(math.pi * ease(t, .3, 2.2)), 0],
                                ("lowerjaw", "rotation"): lambda t: [40 * pulse(t, .2, .6, 2.4), 0, 0]})
A["rake"] = clip(1.1, False, {**FOLDED, ("rightfrontleg", "rotation"): lambda t: [-70 * pulse(t, 0, .25, .45) + 30 * pulse(t, .25, .45, 1.1), 0, 0],
                               ("chest", "rotation"): lambda t: [-10 * pulse(t, 0, .25, 1.1), 0, 0]})
A["swipe"] = clip(1.1, False, {**FOLDED, ("leftfrontleg", "rotation"): lambda t: [-60 * pulse(t, 0, .3, 1.1), 0, -40 * pulse(t, .2, .45, 1.1)]})
A["swipe_air"] = clip(1.1, False, {**flap(0.55, 40), ("leftfrontleg", "rotation"): lambda t: [-60 * pulse(t, 0, .3, 1.1), 0, -40 * pulse(t, .2, .45, 1.1)]})
A["spin"] = clip(1.4, False, {**FOLDED, ("root", "rotation"): lambda t: [0, 360 * ease(t, .1, 1.1), 0]})
A["spin_air"] = clip(1.4, False, {**flap(0.7, 40), ("root", "rotation"): lambda t: [0, 360 * ease(t, .1, 1.1), 0]})
A["pounce"] = clip(1.2, False, {**flap(0.6, 50), ("body", "rotation"): lambda t: [25 * pulse(t, 0, .5, 1.2), 0, 0],
                                 ("leftfrontleg", "rotation"): lambda t: [-50 * pulse(t, .2, .5, 1.2), 0, 0],
                                 ("rightfrontleg", "rotation"): lambda t: [-50 * pulse(t, .2, .5, 1.2), 0, 0]})
A["plunge"] = clip(1.4, False, {**flap(0.7, 20), ("body", "rotation"): lambda t: [60 * pulse(t, 0, .6, 1.4), 0, 0]})
A["dive"] = clip(1.4, False, {**FOLDED, ("body", "rotation"): lambda t: [55 * pulse(t, 0, .5, 1.4), 0, 0],
                               ("leftwing", "rotation"): lambda t: [0, 0, -20], ("rightwing", "rotation"): lambda t: [0, 0, 20]})
A["carry"] = clip(1.2, True, {**flap(1.2, 45), ("leftbackleg", "rotation"): lambda t: [20, 0, 0], ("rightbackleg", "rotation"): lambda t: [20, 0, 0]})
A["lift"] = clip(1.2, False, {**flap(0.6, 55), ("leftfrontleg", "rotation"): lambda t: [-30 * ease(t, 0, .5), 0, 0],
                               ("rightfrontleg", "rotation"): lambda t: [-30 * ease(t, 0, .5), 0, 0]})
A["wrench"] = clip(1.4, False, {**FOLDED, ("neck1", "rotation"): lambda t: [0, 40 * S(4 * t) * pulse(t, 0, .5, 1.4), 0],
                                 ("lowerjaw", "rotation"): lambda t: [10, 0, 0]})
A["wrench_air"] = clip(1.4, False, {**flap(0.7, 40), ("neck1", "rotation"): lambda t: [0, 40 * S(4 * t) * pulse(t, 0, .5, 1.4), 0]})
# Idle habits
A["scent"] = clip(2.5, False, {**FOLDED, ("neck1", "rotation"): lambda t: [25 * pulse(t, 0, .8, 2.4), 0, 0],
                                ("head", "rotation"): lambda t: [0, 10 * S(5 * t) * pulse(t, .6, 1.2, 2.2), 0]})
A["yawn"] = head_hold(2.2, 50, head=-25, neck=-10)
A["listen"] = clip(2.5, False, {**FOLDED, ("head", "rotation"): lambda t: [0, 0, 18 * pulse(t, 0, .6, 2.4)]})
A["shake"] = clip(1.4, False, {**FOLDED, ("body", "rotation"): lambda t: [0, 0, 8 * S(20 * t) * pulse(t, 0, .3, 1.3)],
                                ("neck1", "rotation"): lambda t: [0, 15 * S(20 * t) * pulse(t, 0, .3, 1.3), 0]})
A["watch"] = clip(3.0, False, {**FOLDED, ("neck1", "rotation"): lambda t: [-15 * pulse(t, 0, .6, 2.8), 0, 0],
                                ("head", "rotation"): lambda t: [0, 25 * S(math.pi * t / 1.5) * pulse(t, .4, 1, 2.8), 0]})
A["doze"] = clip(3.0, False, {**FOLDED, ("body", "position"): lambda t: [0, -5 * ease(t, 0, 1.5), 0],
                               ("neck1", "rotation"): lambda t: [35 * ease(t, .3, 2), 0, 0]})
A["gnash"] = clip(1.6, False, {**FOLDED, ("lowerjaw", "rotation"): lambda t: [25 * abs(S(10 * t)) * pulse(t, 0, .3, 1.5), 0, 0]})

anim = {"format_version": "1.8.0", "animations": {f"animation.dragon.{k}": v for k, v in A.items()}}

os.makedirs(ROOT / "geo", exist_ok=True); os.makedirs(ROOT / "animations", exist_ok=True)
(ROOT / "geo/graybox_dragon.geo.json").write_text(json.dumps(geo, indent=1))
(ROOT / "animations/graybox_dragon.animation.json").write_text(json.dumps(anim, separators=(",", ":")))
print(f"graybox dragon: {len(BONES)} bones, {len(all_cubes)} cubes, {len(A)} animations")
