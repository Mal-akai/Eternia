#!/usr/bin/env python3
"""Hunting content: monster parts, elemental motes, adventurer gear and the bounty board.

Reads eternia/registry/monster_parts.json (names, art, rarity, affinity) and writes textures, models, item
definitions, names, recipes, recipe unlocks, item tags and the board's block files. Drops are written by
tools/generate_creatures.py from the same registry file. All art is original pixel art drawn by this script.
Run from anywhere: python3 tools/generate_hunts.py
"""
import json, random
from pathlib import Path
from PIL import Image, ImageDraw
import field_icons

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
A, D = ROOT / "assets/eternia", ROOT / "data/eternia"
PARTS = json.loads((ROOT / "eternia/registry/monster_parts.json").read_text())["parts"]
lang = {"itemGroup.eternia.hunting": "Eternia • Hunting", "block.eternia.bounty_board": "Bounty Board"}

def write(path, obj, indent=2):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=indent, ensure_ascii=False) + "\n")

def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))
def shade(c, k): return tuple(max(0, min(255, int(v * k))) for v in c[:3])
def canvas(): im = Image.new("RGBA", (16, 16)); return im, ImageDraw.Draw(im)

# ---- part icons: one drawing per kind of part, in that part's two colours ------------------------------------------
def art(kind, light, dark, seed):
    im, d = canvas(); rng = random.Random(seed); hi, edge = shade(light, 1.3), shade(dark, .6)
    if kind == "hide":
        d.polygon([(2, 2), (5, 4), (10, 4), (13, 2), (14, 5), (12, 7), (12, 10), (14, 13), (11, 14), (8, 12), (4, 14), (1, 13), (3, 10), (3, 7), (1, 5)], fill=light, outline=edge)
        for _ in range(16):
            x, y = rng.randint(4, 11), rng.randint(5, 11); d.line([(x, y), (x, y + 1)], fill=rng.choice([dark, hi]))
    elif kind == "feather":
        d.polygon([(13, 1), (14, 4), (11, 9), (6, 12), (4, 11), (5, 7), (9, 3)], fill=light, outline=dark)
        d.line([(12, 3), (2, 14)], fill=edge); d.line([(8, 5), (9, 7)], fill=dark); d.line([(6, 8), (8, 9)], fill=dark); d.point([(11, 3), (10, 4)], fill=hi)
    elif kind == "silk":
        d.ellipse([3, 3, 12, 12], fill=light, outline=dark)
        for k in range(4): d.arc([3 + k, 3, 12, 12 - k], 200, 380, fill=dark if k % 2 else hi)
        d.line([(11, 11), (14, 14)], fill=light); d.point([(5, 5), (6, 4)], fill=(255, 255, 255))
    elif kind == "plate":
        d.polygon([(4, 1), (11, 1), (14, 6), (12, 12), (8, 15), (3, 12), (1, 6)], fill=light, outline=edge)
        d.line([(4, 5), (11, 5)], fill=dark); d.line([(3, 9), (12, 9)], fill=dark); d.line([(4, 2), (10, 2)], fill=hi); d.line([(3, 6), (3, 8)], fill=hi)
        for _ in range(4): d.point((rng.randint(5, 10), rng.randint(3, 12)), fill=dark)
    elif kind == "stone":
        d.polygon([(4, 3), (10, 2), (14, 7), (12, 13), (5, 14), (1, 9)], fill=light, outline=edge)
        d.line([(5, 4), (7, 8), (5, 12)], fill=dark); d.line([(7, 8), (11, 9)], fill=dark); d.point([(7, 8), (6, 6), (9, 9)], fill=(140, 255, 170)); d.line([(8, 3), (10, 4)], fill=hi)
    elif kind == "vial":
        d.rectangle([6, 1, 9, 2], fill=(146, 103, 62)); d.rectangle([6, 3, 9, 5], fill=(205, 226, 232), outline=(120, 145, 158))
        d.polygon([(5, 6), (10, 6), (13, 10), (12, 14), (3, 14), (2, 10)], fill=light, outline=(120, 145, 158))
        d.rectangle([4, 11, 11, 13], fill=dark); d.point([(5, 8), (4, 9)], fill=(255, 255, 255)); d.point([(8, 9), (9, 11)], fill=hi)
    elif kind == "eye":
        d.ellipse([1, 2, 14, 14], fill=(232, 226, 205), outline=edge); d.ellipse([4, 4, 11, 12], fill=light, outline=dark)
        d.line([(8, 5), (8, 11)], fill=(18, 14, 10)); d.line([(7, 6), (7, 10)], fill=(18, 14, 10)); d.point((5, 5), fill=(255, 255, 255))
    elif kind == "spine":
        d.polygon([(14, 1), (6, 12), (3, 10)], fill=light, outline=dark); d.line([(12, 3), (5, 10)], fill=hi); d.line([(4, 11), (2, 14)], fill=edge); d.line([(3, 11), (5, 13)], fill=edge)
    elif kind == "jelly":
        d.rounded_rectangle([2, 5, 13, 14], 3, fill=(*light, 215), outline=(*dark, 255)); d.line([(4, 7), (7, 7)], fill=hi); d.ellipse([8, 9, 10, 11], fill=(*dark, 255)); d.point([(5, 11), (11, 7)], fill=hi)
    elif kind == "wood":
        d.polygon([(3, 4), (6, 1), (14, 9), (11, 13)], fill=light, outline=edge); d.polygon([(3, 4), (11, 13), (9, 14), (1, 6)], fill=dark, outline=edge)
        d.line([(6, 3), (12, 9)], fill=hi); d.line([(5, 4), (11, 11)], fill=dark); d.point([(3, 7), (6, 10)], fill=(255, 190, 90))
    elif kind == "horn":
        d.polygon([(2, 14), (2, 9), (5, 4), (11, 1), (14, 2), (10, 5), (8, 10), (6, 14)], fill=light, outline=edge)
        for y in (12, 10, 8): d.line([(3, y), (7, y - 1)], fill=dark)
        d.line([(6, 5), (10, 2)], fill=hi)
    elif kind == "fang":
        d.polygon([(3, 1), (11, 1), (11, 6), (7, 15), (5, 9)], fill=light, outline=edge); d.rectangle([3, 1, 11, 3], fill=dark, outline=edge); d.line([(6, 5), (7, 11)], fill=(255, 255, 255))
    elif kind == "mote":
        px = im.load()
        for x in range(16):
            for y in range(16):
                r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** .5
                if r < 3: px[x, y] = (*shade(light, 1.25), 255)
                elif r < 5: px[x, y] = (*light, 255)
                elif r < 6.2: px[x, y] = (*dark, 255)
        d.rectangle([7, 7, 8, 8], fill=(255, 255, 255)); d.point([(2, 2), (13, 3), (3, 13), (13, 12)], fill=light); d.point([(7, 0), (8, 15), (0, 8), (15, 7)], fill=dark)
    else: raise ValueError(kind)
    return im

def item(name, im, title, parent="generated"):
    p = A / f"textures/item/hunting/{name}.png"; p.parent.mkdir(parents=True, exist_ok=True); im.save(p)
    write(A / f"models/item/{name}.json", {"parent": f"minecraft:item/{parent}", "textures": {"layer0": f"eternia:item/hunting/{name}"}})
    write(A / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"eternia:item/{name}"}})
    lang[f"item.eternia.{name}"] = title

for i, p in enumerate(PARTS): item(p["id"], getattr(field_icons, p["id"])().image() if p["art"] == "field" else art(p["art"], rgb(p["colors"][0]), rgb(p["colors"][1]), i), p["name"])

# ---- field tools: one small thing from each material of an ordinary creature (eternia.hunt.Fieldcraft says what they do) --
# name: title, material, how many the recipe takes and gives, and what goes with it
FIELD = {
    "prickle_paste": ("Prickle Paste", "bramble_burr", 2, 2, ["clay_ball"]), "reed_snorkel": ("Reed Snorkel", "reed_down", 2, 1, ["sugar_cane", "sugar_cane"]),
    "moss_bandage": ("Moss Bandage", "moss_fleece", 1, 2, ["paper"]), "skipping_stone": ("Skipping Stone", "pebble_paw", 2, 1, ["cobblestone", "string"]),
    "amber_lozenge": ("Amber Lozenge", "amber_flake", 1, 2, ["sugar", "paper"]), "mud_mask": ("Mud Mask", "silt_scale", 1, 2, ["mud"]),
    "thorn_caltrops": ("Thorn Caltrops", "runner_thorn", 2, 4, ["iron_nugget"]), "venom_vial": ("Venom Vial", "mire_gland", 1, 2, ["glass_bottle", "glass_bottle"]),
    "miners_molar": ("Miner's Molar", "flint_fang", 1, 2, ["coal"]), "ash_blanket": ("Ash Blanket", "warm_ash", 2, 2, ["paper"]),
    "grab_root": ("Grab Root", "lurking_root", 1, 2, ["bone_meal"]), "numbing_needle": ("Numbing Needle", "hollow_fang", 1, 4, ["stick", "feather"]),
    "jar_of_glow": ("Jar of Glow", "fen_glow", 1, 2, ["glass_bottle", "glass_bottle"]), "spore_puff": ("Spore Puff", "sleepy_spore", 2, 2, ["paper"]),
    "skipper_snack": ("Skipper Snack", "skipper_plume", 1, 2, ["bread"]), "burr_magnet": ("Burr Magnet", "iron_burr", 4, 1, ["iron_ingot", "redstone"]),
    "pocket_sun": ("Pocket Sun", "sun_scale", 2, 2, ["torch"]), "supper_bell": ("Supper Bell", "mud_clapper", 1, 1, ["brick", "brick", "gold_nugget"]),
    "grave_salt": ("Grave Salt", "ghoul_nail", 1, 2, ["bone_meal", "sugar"]), "grabby_tongue": ("Grabby Tongue", "mimic_tongue", 1, 1, ["slime_ball", "stick"]),
}
assert {p["id"]: p["makes"] for p in PARTS if "makes" in p} == {part: name for name, (_, part, *_) in FIELD.items()}, "monster_parts.json says something else"
for name, (title, *_) in FIELD.items(): item(name, getattr(field_icons, name)().image(), title, "handheld" if name == "grabby_tongue" else "generated")

# ---- adventurer gear ------------------------------------------------------------------------------------------------
def sword(blade, guard, grip):
    im, d = canvas(); e = shade(blade, .5)
    for k in range(9):
        x, y = 13 - k, 1 + k
        d.line([(x, y), (x + 1, y)], fill=blade); d.point((x, y), fill=shade(blade, 1.3)); d.point((x + 1, y + 1), fill=e)
    d.point((14, 1), fill=e); d.line([(3, 7), (8, 12)], fill=guard); d.line([(3, 8), (7, 12)], fill=shade(guard, .6))
    d.line([(4, 11), (2, 13)], fill=grip); d.line([(3, 11), (1, 13)], fill=shade(grip, .6)); d.rectangle([1, 13, 2, 14], fill=guard)
    return im

def armour_icon(slot, base, trim):
    im, d = canvas(); e, h = shade(base, .5), shade(base, 1.25)
    if slot == "helmet":
        d.polygon([(3, 3), (12, 3), (13, 5), (13, 12), (10, 12), (10, 8), (5, 8), (5, 12), (2, 12), (2, 5)], fill=base, outline=e); d.line([(4, 4), (11, 4)], fill=h); d.line([(3, 7), (12, 7)], fill=trim)
    elif slot == "chestplate":
        d.polygon([(1, 2), (5, 1), (6, 3), (9, 3), (10, 1), (14, 2), (14, 7), (12, 7), (12, 14), (3, 14), (3, 7), (1, 7)], fill=base, outline=e); d.line([(4, 11), (11, 11)], fill=trim); d.line([(7, 5), (7, 10)], fill=trim); d.line([(4, 4), (4, 9)], fill=h)
    elif slot == "leggings":
        d.polygon([(3, 1), (12, 1), (13, 14), (9, 14), (8, 6), (7, 6), (6, 14), (2, 14)], fill=base, outline=e); d.line([(4, 2), (11, 2)], fill=trim); d.line([(4, 5), (4, 12)], fill=h)
    else:
        d.polygon([(2, 3), (6, 3), (6, 13), (1, 13), (1, 10), (2, 9)], fill=base, outline=e); d.polygon([(9, 3), (13, 3), (13, 9), (14, 10), (14, 13), (9, 13)], fill=base, outline=e)
        d.line([(2, 5), (6, 5)], fill=trim); d.line([(9, 5), (13, 5)], fill=trim)
    return im

def worn(base, trim, fur, seed):
    """The two worn layers (64x32 vanilla armour layout): body, arms, head, boots; and leggings."""
    rng = random.Random(seed)
    def region(im, x0, y0, x1, y1):
        for x in range(x0, x1):
            for y in range(y0, y1):
                k = .86 + rng.random() * .24
                if fur and (x * 5 + y * 3) % 7 == 0: k *= .72
                if not fur and (y - y0) % 4 == 3: k *= .62
                if not fur and (y - y0) % 4 == 0: k *= 1.2
                im.putpixel((x, y), (*shade(base, k), 255))
    def band(im, x0, x1, y):
        for x in range(x0, x1): im.putpixel((x, y), (*shade(trim, .85 + rng.random() * .3), 255))
    one, two = Image.new("RGBA", (64, 32)), Image.new("RGBA", (64, 32))
    region(one, 8, 0, 16, 8); region(one, 0, 8, 32, 14); band(one, 0, 32, 10)                  # helmet: crown and sides
    for x in range(9, 15):
        for y in range(11, 14): one.putpixel((x, y), (0, 0, 0, 0))                              # open face
    region(one, 20, 16, 28, 20); region(one, 16, 20, 40, 32); band(one, 16, 40, 29); band(one, 16, 40, 21)
    region(one, 44, 16, 48, 20); region(one, 40, 20, 56, 27); band(one, 40, 56, 26)            # shoulders and arms
    region(one, 8, 16, 12, 20); region(one, 0, 27, 16, 32); band(one, 0, 16, 27)                # boots
    region(two, 16, 27, 40, 32); band(two, 16, 40, 27); region(two, 4, 16, 8, 20); region(two, 0, 20, 16, 30); band(two, 0, 16, 25)
    return one, two

SETS = {"hunter": ("Hunter's", {"helmet": "Hood", "chestplate": "Vest", "leggings": "Leggings", "boots": "Boots"}, (133, 96, 58), (150, 190, 214), True),
        "slateback": ("Slateback", {"helmet": "Helm", "chestplate": "Cuirass", "leggings": "Greaves", "boots": "Sabatons"}, (83, 111, 116), (196, 180, 107), False)}
for n, (sid, (title, slots, base, trim, fur)) in enumerate(SETS.items()):
    for slot, noun in slots.items(): item(f"{sid}_{slot}", armour_icon(slot, base, trim), f"{title} {noun}")
    for layer, im in zip(("humanoid", "humanoid_leggings"), worn(base, trim, fur, 40 + n)):
        p = A / f"textures/entity/equipment/{layer}/{sid}.png"; p.parent.mkdir(parents=True, exist_ok=True); im.save(p)
    write(A / f"equipment/{sid}.json", {"layers": {k: [{"texture": f"eternia:{sid}"}] for k in ("humanoid", "humanoid_leggings")}})
item("magisteel_sword", sword((132, 176, 214), (92, 104, 128), (122, 78, 42)), "Mythril Sword", "handheld")
item("orichalcum_sword", sword((236, 160, 74), (150, 84, 40), (74, 50, 66)), "Star Metal Sword", "handheld")
item("resin_draught", art("vial", (214, 74, 84), (138, 26, 44), 90), "Resin Draught")
item("stoneward_tonic", art("vial", (176, 186, 160), (92, 106, 84), 91), "Stoneward Tonic")

# ---- bounty board block ---------------------------------------------------------------------------------------------
def planks(seed):
    im = Image.new("RGBA", (16, 16)); rng = random.Random(seed)
    for y in range(16):
        for x in range(16):
            c = shade((124, 86, 50), .88 + rng.random() * .2 - (.3 if y % 5 == 4 else 0)); im.putpixel((x, y), (*c, 255))
    return im
board = planks(3); d = ImageDraw.Draw(board)
d.rectangle([0, 0, 15, 15], outline=(74, 48, 28))
for x, y, w, h, ink in [(2, 2, 4, 5, (150, 40, 40)), (8, 2, 5, 4, (60, 60, 80)), (3, 9, 4, 4, (60, 60, 80)), (9, 8, 4, 6, (40, 90, 60))]:
    d.rectangle([x, y, x + w - 1, y + h - 1], fill=(226, 210, 168)); d.line([(x + 1, y + 2), (x + w - 2, y + 2)], fill=ink); d.point((x + w // 2, y), fill=(200, 60, 50))
    if h > 4: d.line([(x + 1, y + 4), (x + w - 2, y + 4)], fill=(120, 104, 80))
(A / "textures/block").mkdir(exist_ok=True); board.save(A / "textures/block/bounty_board.png"); planks(5).save(A / "textures/block/bounty_board_wood.png")
def cube(a, b, front="#wood"): return {"from": a, "to": b, "faces": {f: {"texture": front if f == "north" else "#wood"} for f in ("north", "south", "east", "west", "up", "down")}}
write(A / "models/block/bounty_board.json", {"parent": "minecraft:block/block", "textures": {"front": "eternia:block/bounty_board", "wood": "eternia:block/bounty_board_wood", "particle": "eternia:block/bounty_board_wood"},
      "elements": [cube([0, 3, 6], [16, 15, 8], "#front"), cube([1, 0, 8], [3, 16, 10]), cube([13, 0, 8], [15, 16, 10]), cube([0, 15, 5], [16, 16, 10])]})
write(A / "blockstates/bounty_board.json", {"variants": {f"facing={f}": {"model": "eternia:block/bounty_board", **({"y": y} if y else {})} for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
write(A / "items/bounty_board.json", {"model": {"type": "minecraft:model", "model": "eternia:block/bounty_board"}})
write(D / "loot_table/blocks/bounty_board.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "condition": {"type": "minecraft:survives_explosion"}, "entries": [{"type": "minecraft:item", "name": "eternia:bounty_board"}]}]})

# ---- tags -----------------------------------------------------------------------------------------------------------
def e(*names): return [f"eternia:{n}" for n in names]
by_art = lambda kind: e(*(p["id"] for p in PARTS if p["art"] == kind))
def tag(path, values): write(ROOT / f"data/{path}.json", {"replace": False, "values": values})
def extend(path, values):
    f = ROOT / f"data/{path}.json"; old = json.loads(f.read_text()) if f.exists() else {"replace": False, "values": []}
    have = [v if isinstance(v, str) else v["id"] for v in old["values"]]
    old["values"] += [v for v in values if v not in have]
    write(f, old, 1 if f.exists() and '\n "' in f.read_text() else 2)   # keep each file's own indent
tag("eternia/tags/item/motes", by_art("mote"))
tag("eternia/tags/item/hides", by_art("hide"))
tag("eternia/tags/item/quenching", e("warden_resin", "cave_glaze"))
extend("eternia/tags/item/apex_parts", e("pyre_antler_horn", "delta_maw_fang", "lattice_shard", "dune_crown_tusk", "sky_mantle_plume"))
tag("eternia/tags/item/repairs/hunter", ["#eternia:hides"]); tag("eternia/tags/item/repairs/slateback", e("slateback_plate"))
tag("eternia/tags/item/repairs/magisteel", e("magisteel_ingot")); tag("eternia/tags/item/repairs/orichalcum", e("orichalcum_ingot"))
for slot, t in (("helmet", "head_armor"), ("chestplate", "chest_armor"), ("leggings", "leg_armor"), ("boots", "foot_armor")): extend(f"minecraft/tags/item/{t}", e(*(f"{s}_{slot}" for s in SETS)))
extend("minecraft/tags/item/swords", e("magisteel_sword", "orichalcum_sword"))
extend("minecraft/tags/block/mineable/axe", e("bounty_board"))
ARMOUR = [f"{s}_{slot}" for s in SETS for slot in ("helmet", "chestplate", "leggings", "boots")]; SWORDS = ["magisteel_sword", "orichalcum_sword"]; DRINKS = ["resin_draught", "stoneward_tonic"]
extend("eternia/tags/item/essence/kind/material", e(*(p["id"] for p in PARTS)))
AFFINITY = {p["id"]: p["affinity"] for p in PARTS}
extend("eternia/tags/item/essence/kind/consumable", e(*FIELD)); extend("eternia/tags/item/essence/rarity/common", e(*FIELD))
for name, (_, part, *_) in FIELD.items(): extend(f"eternia/tags/item/essence/affinity/{AFFINITY[part]}", e(name))
for p in PARTS:
    extend(f"eternia/tags/item/essence/affinity/{p['affinity']}", e(p["id"])); extend(f"eternia/tags/item/essence/rarity/{p['rarity']}", e(p["id"]))
extend("eternia/tags/item/essence/kind/equipment", e(*ARMOUR, *SWORDS)); extend("eternia/tags/item/essence/kind/armor", e(*ARMOUR)); extend("eternia/tags/item/essence/kind/weapon", e(*SWORDS)); extend("eternia/tags/item/essence/kind/consumable", e(*DRINKS))
extend("eternia/tags/item/essence/affinity/neutral", e(*ARMOUR, *SWORDS, *DRINKS))
for r, names in (("uncommon", [a for a in ARMOUR if a.startswith("hunter")] + ["magisteel_sword"] + DRINKS), ("rare", [a for a in ARMOUR if a.startswith("slateback")] + ["orichalcum_sword"])): extend(f"eternia/tags/item/essence/rarity/{r}", e(*names))

# ---- recipes --------------------------------------------------------------------------------------------------------
def unlock(name, on):
    write(D / f"advancement/recipes/hunting/{name}.json", {"parent": "minecraft:recipes/root", "criteria": {"has_material": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": on}]}}},
          "requirements": [["has_material"]], "rewards": {"recipes": [f"eternia:hunting/{name}"]}})
def shaped(name, on, result, pattern, count=1, **key):
    write(D / f"recipe/hunting/{name}.json", {"type": "minecraft:crafting_shaped", "pattern": pattern, "key": key, "result": {"id": result, "count": count}}); unlock(name, on)
def shapeless(name, on, result, *ingredients, count=1):
    write(D / f"recipe/hunting/{name}.json", {"type": "minecraft:crafting_shapeless", "ingredients": list(ingredients), "result": {"id": result, "count": count}}); unlock(name, on)
MAGI, PURE, ORI, ADA = e("magisteel_ingot", "pure_magisteel_ingot", "orichalcum_ingot", "adamantite_ingot")
OWL, HIDE, SILK, FEATHER, PLATE, CHITIN, LEATHER = "eternia:barkmaul_hide", "#eternia:hides", "eternia:gloam_thread", "eternia:sail_feather", "eternia:slateback_plate", "eternia:ploughback_chitin", "minecraft:leather"
shaped("hunter_helmet", HIDE, "eternia:hunter_helmet", ["HMH", "L L"], H=HIDE, M=MAGI, L=LEATHER)
shaped("hunter_chestplate", OWL, "eternia:hunter_chestplate", ["H H", "OMO", "LHL"], H=HIDE, O=OWL, M=MAGI, L=LEATHER)
shaped("hunter_leggings", SILK, "eternia:hunter_leggings", ["HMH", "S S", "L L"], H=HIDE, M=MAGI, S=SILK, L=LEATHER)
shaped("hunter_boots", FEATHER, "eternia:hunter_boots", ["FMF", "H H"], H=HIDE, M=MAGI, F=FEATHER)
shaped("slateback_helmet", PLATE, "eternia:slateback_helmet", ["COC", "P P"], C=CHITIN, O=ORI, P=PLATE)
shaped("slateback_chestplate", PLATE, "eternia:slateback_chestplate", ["P P", "POP", "COC"], C=CHITIN, O=ORI, P=PLATE)
shaped("slateback_leggings", PLATE, "eternia:slateback_leggings", ["POP", "C C", "P P"], C=CHITIN, O=ORI, P=PLATE)
shaped("slateback_boots", PLATE, "eternia:slateback_boots", ["C C", "POP"], C=CHITIN, O=ORI, P=PLATE)
shaped("magisteel_sword", MAGI, "eternia:magisteel_sword", ["M", "M", "W"], M=MAGI, W="eternia:heartwood")
shaped("orichalcum_sword", ORI, "eternia:orichalcum_sword", [" O ", "SOS", " H "], O=ORI, S="eternia:quillwing_quill", H="eternia:relic_hilt")
shaped("quillwing_arrows", "eternia:quillwing_quill", "minecraft:arrow", ["S", "T", "F"], count=8, S="eternia:quillwing_quill", T="minecraft:stick", F="minecraft:feather")
shapeless("resin_draught", "eternia:warden_resin", "eternia:resin_draught", "eternia:warden_resin", "minecraft:glistering_melon_slice", "minecraft:glass_bottle")
shapeless("stoneward_tonic", "eternia:sourglass_lens", "eternia:stoneward_tonic", "eternia:sourglass_lens", "eternia:living_stone", "minecraft:glass_bottle")
# The hunter's way up the metal chain: each metal has a second recipe that takes parts instead of its dearest input.
shaped("magisteel_from_motes", "#eternia:motes", MAGI, [" I ", "EDE", " I "], count=2, I="minecraft:iron_ingot", E="#eternia:motes", D="eternia_artisans:common_mana_crystal_dust")
shaped("pure_magisteel_quenched", "#eternia:quenching", PURE, [" Q ", "MGM", " Q "], Q="#eternia:quenching", M=MAGI, G="minecraft:gold_ingot")
shaped("adamantite_from_trophies", "#eternia:apex_parts", ADA, ["POP", "OAO", "POP"], P=PURE, O=ORI, A="#eternia:apex_parts")
for name, (_, part, n, count, more) in FIELD.items(): shapeless(name, f"eternia:{part}", f"eternia:{name}", *[f"eternia:{part}"] * n, *(f"minecraft:{m}" for m in more), count=count)
shaped("bounty_board", "#minecraft:planks", "eternia:bounty_board", ["PPP", "PAP", "S S"], P="#minecraft:planks", A="minecraft:paper", S="minecraft:stick")

lp = A / "lang/en_us.json"; lj = json.loads(lp.read_text()); lj.update(lang)
lp.write_text(json.dumps(lj, indent=2, ensure_ascii=False) + "\n")
print(f"{len(PARTS)} parts, {len(ARMOUR) + len(SWORDS) + len(DRINKS)} pieces of gear")
