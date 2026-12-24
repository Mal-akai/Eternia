"""Generates the Rewards content: textures, models, item definitions, lang and loot tables.

Run from the repo root: python3 tools/generate_rewards.py. All art here is original pixel art drawn by this script.
"""
import json, os
from PIL import Image, ImageDraw

A = 'src/main/resources/assets/eternia/'
D = 'src/main/resources/data/eternia/'
TIERS = ['common', 'uncommon', 'rare', 'epic', 'legendary', 'mythic']
TIER_COL = {'common': (210, 210, 210), 'uncommon': (90, 220, 90), 'rare': (80, 210, 255), 'epic': (205, 100, 255), 'legendary': (255, 196, 40), 'mythic': (255, 70, 70)}
FINISHES = ["gilded", "silver", "bronze", "crimson", "azure", "verdant", "violet", "obsidian", "frostbound", "sunforged"]
FIN_COL = {"gilded": ((255, 210, 60), (170, 120, 20)), "silver": ((225, 230, 240), (130, 135, 150)), "bronze": ((215, 140, 80), (120, 70, 35)),
           "crimson": ((235, 50, 70), (120, 15, 30)), "azure": ((70, 150, 255), (25, 60, 140)), "verdant": ((90, 220, 110), (25, 110, 50)),
           "violet": ((190, 110, 255), (90, 40, 150)), "obsidian": ((90, 70, 120), (25, 18, 40)), "frostbound": ((190, 245, 255), (80, 160, 200)),
           "sunforged": ((255, 240, 150), (240, 120, 30))}
FORMS = ["crown", "medal", "chalice", "heart", "sigil"]
os.makedirs(A + 'textures/item/rewards', exist_ok=True); os.makedirs(A + 'textures/block', exist_ok=True)
os.makedirs(A + 'models/item/rewards', exist_ok=True); os.makedirs(A + 'models/block', exist_ok=True)
os.makedirs(D + 'loot_table/satchels', exist_ok=True); os.makedirs(D + 'loot_table/fate', exist_ok=True)

def save(img, path): img.save(path)

def shade(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)

def satchel(col, starter=False):
    """Minecraft's bundle shape: a leather sack with a rolled rim and a tie, cloth and ribbon dyed by rarity."""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    cloth = shade(col, .8) if not starter else (139, 94, 60)
    dark, light = shade(cloth, .55), shade(cloth, 1.2)
    rim, rimd = (189, 132, 82), (120, 78, 44)
    d.polygon([(3, 7), (12, 7), (14, 10), (14, 13), (12, 15), (3, 15), (1, 13), (1, 10)], fill=cloth, outline=dark)   # body
    d.line([(3, 9), (3, 13)], fill=light); d.line([(4, 8), (6, 8)], fill=light)                                     # shine
    d.rectangle([4, 5, 11, 7], fill=rim, outline=rimd)                                                                # rolled rim
    d.line([(5, 4), (10, 4)], fill=rimd); d.point((7, 3), fill=rimd); d.point((8, 3), fill=rimd)                       # gathered top
    ribbon = col if not starter else (60, 140, 255)
    d.line([(4, 7), (11, 7)], fill=ribbon)                                                                            # ribbon band
    d.point((12, 8), fill=ribbon); d.point((13, 9), fill=ribbon); d.point((12, 9), fill=shade(ribbon, .7))             # ribbon tail
    d.rectangle([7, 10, 8, 11], fill=(250, 214, 92))                                                                  # clasp
    return im

for t in TIERS:
    save(satchel(TIER_COL[t]), A + f'textures/item/rewards/{t}_satchel.png')
save(satchel((240, 230, 200), True), A + 'textures/item/rewards/starter_satchel.png')

# Fate Cache: an ancient weathered stone, cracked and mossy, with faint gold veins glowing from inside.
import random
rng = random.Random(7)
im = Image.new('RGBA', (16, 16)); px = im.load()
for x in range(16):
    for y in range(16):
        v = 112 + rng.randint(-14, 14) + (8 if (x * 3 + y * 5) % 7 == 0 else 0)
        px[x, y] = (v, v - 2, v - 6, 255)
for x, y in [(1, 2), (2, 2), (2, 3), (3, 3), (12, 1), (13, 1), (13, 2), (10, 12), (11, 12), (11, 13), (4, 13), (5, 14)]:
    px[x, y] = (70, 68, 64, 255)                                                        # cracks
for x in range(16):
    for y in range(4):
        if rng.random() < (0.75 - y * 0.2): px[x, y] = (68 + rng.randint(-8, 8), 112 + rng.randint(-10, 10), 52, 255)   # moss on top
for x, y in [(0, 9), (1, 10), (0, 11), (15, 6), (14, 7)]: px[x, y] = (72, 118, 56, 255)
vein = [(6, 6), (7, 7), (8, 7), (9, 8), (8, 9), (7, 10), (6, 10), (9, 6), (10, 5)]
for x, y in vein: px[x, y] = (236, 182, 70, 255)
for x, y in [(7, 8), (8, 8)]: px[x, y] = (255, 236, 150, 255)
save(im, A + 'textures/block/fate_cache.png')

def relic(form, light, dark):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    if form == 'crown':
        d.polygon([(2, 12), (2, 5), (5, 8), (8, 3), (11, 8), (14, 5), (14, 12)], fill=light, outline=dark)
        d.rectangle([2, 11, 14, 13], fill=dark)
        for x in (5, 8, 11): im.putpixel((x, 12), (255, 255, 255, 255))
    elif form == 'medal':
        d.polygon([(5, 1), (7, 1), (8, 6), (6, 6)], fill=(200, 40, 40)); d.polygon([(9, 1), (11, 1), (10, 6), (8, 6)], fill=(40, 70, 200))
        d.ellipse([3, 5, 13, 15], fill=light, outline=dark); d.ellipse([6, 8, 10, 12], outline=dark)
    elif form == 'chalice':
        d.polygon([(3, 2), (13, 2), (11, 8), (5, 8)], fill=light, outline=dark)
        d.rectangle([7, 8, 8, 12], fill=dark); d.rectangle([4, 13, 11, 14], fill=light, outline=dark)
        d.line([(4, 3), (12, 3)], fill=(255, 255, 255))
    elif form == 'heart':
        d.polygon([(8, 14), (2, 7), (2, 4), (4, 2), (6, 2), (8, 4), (10, 2), (12, 2), (14, 4), (14, 7)], fill=light, outline=dark)
        d.point((5, 4), fill=(255, 255, 255)); d.point((4, 5), fill=(255, 255, 255))
    else:  # sigil
        d.ellipse([1, 1, 14, 14], outline=dark); d.ellipse([2, 2, 13, 13], outline=light)
        d.polygon([(8, 3), (10, 8), (8, 13), (6, 8)], fill=light, outline=dark); d.line([(3, 8), (13, 8)], fill=dark)
    return im

lang_path = A + 'lang/en_us.json'
lang = json.load(open(lang_path))
for t in TIERS: lang[f'item.eternia.{t}_satchel'] = f'{t.capitalize()} Satchel'
lang['item.eternia.starter_satchel'] = 'Starter Satchel'
lang['block.eternia.fate_cache'] = 'Fate Cache'
nouns = {'crown': 'Crown', 'medal': 'Medal', 'chalice': 'Chalice', 'heart': 'Heart', 'sigil': 'Sigil'}
for f in FINISHES:
    for form in FORMS:
        rid = f'reward_{f}_{form}'
        save(relic(form, *FIN_COL[f]), A + f'textures/item/rewards/{rid}.png')
        lang[f'item.eternia.{rid}'] = f'{f.capitalize()} {nouns[form]}'
json.dump(dict(sorted(lang.items())), open(lang_path, 'w'), indent=2, ensure_ascii=False)

def item_model(name, tex):
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": tex}}, open(A + f'models/item/rewards/{name}.json', 'w'), indent=2)
    json.dump({"model": {"type": "minecraft:model", "model": f"eternia:item/rewards/{name}"}}, open(A + f'items/{name}.json', 'w'), indent=2)

for t in TIERS: item_model(f'{t}_satchel', f'eternia:item/rewards/{t}_satchel')
item_model('starter_satchel', 'eternia:item/rewards/starter_satchel')
for f in FINISHES:
    for form in FORMS: item_model(f'reward_{f}_{form}', f'eternia:item/rewards/reward_{f}_{form}')
json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": "eternia:block/fate_cache"}}, open(A + 'models/block/fate_cache.json', 'w'), indent=2)
json.dump({"variants": {"": {"model": "eternia:block/fate_cache"}}}, open(A + 'blockstates/fate_cache.json', 'w'), indent=2)
json.dump({"model": {"type": "minecraft:model", "model": "eternia:block/fate_cache"}}, open(A + 'items/fate_cache.json', 'w'), indent=2)

# ---- loot ------------------------------------------------------------------------------------------------------
def it(name, w=1, lo=1, hi=1, ench=None, named=None):
    e = {"type": "minecraft:item", "name": name, "weight": w}; fn = []
    if hi > 1 or lo > 1: fn.append({"function": "minecraft:set_count", "count": lo if lo == hi else {"type": "minecraft:uniform", "min": lo, "max": hi}})
    if ench: fn.append({"function": "minecraft:enchant_with_levels", "levels": {"type": "minecraft:uniform", "min": ench[0], "max": ench[1]}})
    if named: fn.append({"function": "minecraft:set_name", "name": {"text": named, "italic": False}, "target": "item_name"})
    if fn: e["functions"] = fn
    return e
def ref(t, w): return {"type": "minecraft:loot_table", "value": t, "weight": w}
def none(w): return {"type": "minecraft:empty", "weight": w}
def pool(rolls, entries):
    return {"rolls": rolls if not isinstance(rolls, tuple) else {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}, "entries": entries}
def table(pools): return {"type": "minecraft:chest", "pools": pools}
COIN, FATE = "eternia_glory:god_coin", "eternia:fate_cache"
def dust(t): return f"eternia_artisans:{t}_mana_crystal_dust"
def gear(mat, ench, w=1):
    pieces = ['helmet', 'chestplate', 'leggings', 'boots'] + ([] if mat == 'chainmail' else ['sword', 'axe', 'pickaxe'])
    out = [it(f"minecraft:{mat}_{p}", w, ench=ench) for p in pieces]
    if mat == 'iron': out += [it("minecraft:bow", w, ench=ench), it("minecraft:crossbow", w, ench=ench), it("minecraft:shield", w)]
    return out
basics = [it("minecraft:bread", 6, 2, 5), it("minecraft:arrow", 5, 6, 16), it("minecraft:iron_ingot", 5, 1, 4), it("minecraft:coal", 4, 3, 8),
          it("minecraft:torch", 4, 6, 16), it("minecraft:cooked_beef", 4, 2, 5), it(COIN, 5, 1, 3), it(dust("common"), 4, 1, 3)]
RELIC_WEAPONS = ["mjolnir", "gungnir", "kusanagi", "ruyi_jingu_bang", "tyrfing", "carnwennan", "houyi_bow", "aegis", "rod_of_asclepius", "xiuhcoatl", "zomorrodnegar", "sharur"]
tables = {
    'common': [pool((2, 3), basics), pool(1, gear('iron', (1, 8)) + gear('chainmail', (1, 8)) + [none(22)]), pool(1, [it(FATE, 1), none(6)])],
    'uncommon': [pool((3, 4), basics + [it("minecraft:gold_ingot", 4, 1, 3), it("minecraft:emerald", 4, 1, 3), it(dust("uncommon"), 4, 1, 3), it("eternia:magisteel_ingot", 3, 1, 2)]),
                 pool(1, gear('iron', (5, 15))), pool(1, [it("eternia_dungeons:dungeon_key_common", 1), none(4)]), pool(1, [it(FATE, 1), none(4)])],
    'rare': [pool((3, 5), [it("minecraft:diamond", 4, 1, 2), it(dust("rare"), 5, 1, 3), it("eternia:magisteel_ingot", 4, 1, 3), it(COIN, 5, 4, 10),
                         it("minecraft:golden_apple", 3), it("minecraft:experience_bottle", 4, 3, 8), it("minecraft:emerald", 4, 2, 6)]),
             pool(1, gear('diamond', (12, 22)) + gear('iron', (20, 30))), pool(1, [it("eternia_dungeons:dungeon_key_uncommon", 1), none(3)]),
             pool(1, [ref("eternia:chests/skill_manual_basic", 1), none(3)]), pool(1, [it(FATE, 1, 1, 2), none(2)])],
    'epic': [pool((3, 5), [it("minecraft:diamond", 5, 2, 5), it(dust("epic"), 5, 1, 3), it("eternia:orichalcum_ingot", 4, 1, 2), it(COIN, 4, 8, 16),
                         it("minecraft:enchanted_golden_apple", 1), it("minecraft:totem_of_undying", 2), it("minecraft:experience_bottle", 4, 6, 12)]),
             pool((1, 2), gear('diamond', (25, 30))), pool(1, [it("eternia:adamantite_blade", 1), none(6)]),
             pool(1, [it("eternia_dungeons:dungeon_key_rare", 1), none(3)]), pool(1, [ref("eternia:chests/skill_manual_advanced", 1), none(2)]),
             pool(1, [it(FATE, 1, 2, 2)])],
    'legendary': [pool((3, 5), [it("minecraft:netherite_ingot", 2), it(dust("legendary"), 5, 1, 3), it("eternia:adamantite_ingot", 4, 1, 2), it(COIN, 4, 16, 32),
                              it("minecraft:enchanted_golden_apple", 2), it("minecraft:totem_of_undying", 3), it("minecraft:elytra", 1)]),
                  pool(2, gear('diamond', (30, 30))),
                  pool(1, [it(f"eternia_relics:{w}", 1) for w in RELIC_WEAPONS] + [it("eternia:hihiirokane_blade", 4), none(28)]),
                  pool(1, [it("eternia_dungeons:dungeon_key_epic", 1), none(2)]), pool(1, [ref("eternia:chests/skill_manual_advanced", 1)])],
    'mythic': [pool(1, [it(f"eternia_relics:{w}", 1) for w in RELIC_WEAPONS]), pool(2, gear('netherite', (30, 30))),
               pool((3, 5), [it(dust("mythic"), 5, 1, 3), it("eternia:hihiirokane_ingot", 4, 1, 3), it("minecraft:enchanted_golden_apple", 3, 1, 2), it(COIN, 4, 32, 64), it("minecraft:netherite_ingot", 3)]),
               pool(1, [it("eternia_dungeons:dungeon_key_epic", 1)]),
               pool(1, [{"type": "minecraft:item", "name": "eternia_dungeons:legendary_key_fragment", "weight": 1}, none(4)])],
    'starter': [pool(1, [it("minecraft:iron_sword", 1, ench=(5, 10), named="Adventurer's Blade")]), pool(1, [it("minecraft:shield", 1)]),
                pool(1, [it("minecraft:iron_helmet", 1)]), pool(1, [it("minecraft:iron_chestplate", 1)]), pool(1, [it("minecraft:bow", 1)]),
                pool(1, [it("minecraft:arrow", 1, 24, 24)]), pool(1, [it("minecraft:bread", 1, 16, 16)]), pool(1, [it("minecraft:torch", 1, 32, 32)]),
                pool(1, [it(FATE, 1, 2, 2)]), pool(1, [it("eternia:common_satchel", 1, 2, 2)]), pool(1, [it("eternia:uncommon_satchel", 1)]),
                pool(1, [it("eternia_dungeons:dungeon_key_common", 1)]), pool(1, [it(COIN, 1, 5, 5)])],
}
for name, pools in tables.items():
    path = 'satchels/' + name
    json.dump(table(pools), open(D + f'loot_table/{path}.json', 'w'), indent=2)
for old in ('burst', 'gear'):
    if os.path.exists(D + f'loot_table/fate/{old}.json'): os.remove(D + f'loot_table/fate/{old}.json')
armor = [it(f"minecraft:diamond_{p}", 1, ench=(30, 30)) for p in ['helmet', 'chestplate', 'leggings', 'boots']]
json.dump(table([pool(1, [a]) for a in armor] + [pool(1, [it("minecraft:diamond_sword", 1, ench=(30, 30)), it("minecraft:netherite_sword", 1, ench=(30, 30)), it("minecraft:bow", 1, ench=(30, 30))])]), open(D + 'loot_table/fate/god_gear.json', 'w'), indent=2)
json.dump(table([pool((4, 6), [it("minecraft:diamond", 4, 1, 3), it("minecraft:emerald", 5, 2, 6), it("minecraft:gold_ingot", 5, 2, 6), it(COIN, 5, 2, 8),
                                it("minecraft:golden_apple", 2), it(dust("rare"), 3, 1, 2), it("eternia:rare_satchel", 1), it("minecraft:experience_bottle", 3, 2, 5)])]), open(D + 'loot_table/fate/geyser.json', 'w'), indent=2)
json.dump(table([pool(1, [it(f"eternia_relics:{w}", 1) for w in RELIC_WEAPONS])]), open(D + 'loot_table/fate/relic.json', 'w'), indent=2)
print('ok')
