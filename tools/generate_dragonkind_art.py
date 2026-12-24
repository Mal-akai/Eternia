#!/usr/bin/env python3
"""Draws every Dragonkind texture except the dragons themselves (generate_dragon_models.py) and the weapons.

Run from the repository root: python tools/generate_dragonkind_art.py (needs Pillow).
Grids, palettes and the style rules live in dragonkind_style.py.
"""
import json
from pathlib import Path
from PIL import Image
import dragonkind_style as style

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/eternia_dragonkind"
NS = "eternia_dragonkind"
GEARED = ("inferno", "glacial", "tempest", "earth", "light", "withered")
STAGES = ("hatchling", "juvenile", "adult", "ancient", "primordial")
SHIELD_DEPTH = {**dict.fromkeys("12345", 1.0), **dict.fromkeys("abcdef", .6), **dict.fromkeys("pqrst", 1.3), **dict.fromkeys("GH", 1.7)}


def save(im, path):
    out = ROOT / "textures" / f"{path}.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    im.save(out, optimize=True)


def dump(obj, path):
    (ROOT / f"{path}.json").write_text(json.dumps(obj, separators=(",", ":")) + "\n")


def icon(name, grid, element):
    save(style.paint(grid, element), f"item/icons/{name}")


def shield_model():
    """The inventory shield with real thickness: raised bone rim, scales, iron boss and gem, and a grip behind."""
    grid, k = style.ICONS["shield"], 1.5
    out = []
    for y, row in enumerate(grid):
        x = 0
        while x < 16:
            d = SHIELD_DEPTH.get(row[x])
            if d is None:
                x += 1
                continue
            end = x
            while end < 15 and SHIELD_DEPTH.get(row[end + 1]) == d:
                end += 1
            front = [x, y, end + 1, y + 1]
            faces = {"north": [end + 1, y, x, y + 1], "south": front, "up": front, "down": front,
                     "west": [x, y, x + 1, y + 1], "east": [end, y, end + 1, y + 1]}
            out.append({"from": [8 + (x - 8) * k, (15 - y) * k, 7.5 - d], "to": [8 + (end - 7) * k, (16 - y) * k, 8.5],
                        "faces": {f: {"uv": uv, "texture": "#shield"} for f, uv in faces.items()}})
            x = end + 1
    out.append({"from": [6.5, 9, 8.5], "to": [9.5, 16, 10], "faces": {f: {"uv": [2, 1, 3, 3], "texture": "#shield"} for f in ("south", "east", "west", "up", "down")}})
    return out


def main():
    for e in style.ELEMENTS:
        for part in ("scale", "claw", "eye", "heart", "blood", "wings"):
            icon(f"{e}_{part}", style.ICONS[part], e)
        for stage in STAGES:
            icon(f"{e}_{stage}_egg", style.egg(stage), e)
            for sex in ("male", "female"):
                icon(f"{e}_{sex}_{stage}_egg", style.egg(stage, sex), e)
        icon(f"{e}_nest_egg", style.egg("nest"), e)
        save(style.wing_rig(e), f"entity/dragon_gear/{e}_rig")
        save(style.wing_folded(e), f"entity/equipment/wings/dragon_gear/{e}")
        dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/icons/{e}_wings"}}, f"models/item/dragon_gear/{e}_wings_held")
    # The unaligned relic wings: Inferno flesh on iron-dark bone.
    icon("dragon_wings", ["".join(dict(zip("12345", "ppqrs")).get(c, c) for c in r) for r in style.ICONS["wings"]], "inferno")
    dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/icons/dragon_wings"}}, "models/item/dragon_gear/dragon_wings_held")
    for e in GEARED:
        for weight in ("", "light", "heavy"):
            prefix = f"{weight}_" if weight else ""
            for slot in ("helmet", "chestplate", "leggings", "boots"):
                icon(f"{e}_{prefix}{slot}", style.ICONS[prefix + slot], e)
            sheet = f"dragon_armor/{e}" + (f"_{weight}" if weight else "")
            save(style.worn(e, weight), f"entity/equipment/humanoid/{sheet}")
            save(style.worn_leggings(e, weight), f"entity/equipment/humanoid_leggings/{sheet}")
        for trinket in ("talisman", "lens", "brooch", "shield", "shield_blocking"):
            icon(f"{e}_{trinket}", style.ICONS[trinket], e)
        for pose in ("held", "raised"):
            parent = "form_shield" + ("_raised" if pose == "raised" else "")
            tex = f"{NS}:item/icons/{e}_shield"
            dump({"parent": f"{NS}:item/dragon_gear/{parent}", "textures": {"shield": tex, "particle": tex}}, f"models/item/dragon_gear/{e}_shield_{pose}")
    form = ROOT / "models/item/dragon_gear/form_shield.json"
    model = json.loads(form.read_text())
    model["elements"] = shield_model()
    for hand in ("firstperson_righthand", "firstperson_lefthand"):
        model["display"][hand]["scale"] = [.5] * 3  # leaves more of the view clear
    form.write_text(json.dumps(model, separators=(",", ":")) + "\n")
    print(len(list((ROOT / "textures/item/icons").glob("*.png"))), "icons in place")


if __name__ == "__main__":
    main()
