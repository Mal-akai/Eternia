#!/usr/bin/env python3
"""Validate data-driven geometry and rarity without a running Minecraft client."""
import json
from pathlib import Path
from collections import Counter
ROOT=Path(__file__).resolve().parents[1]
REG=ROOT/"src/main/resources/eternia/registry"
load=lambda n: json.loads((REG/n).read_text())
recipes=load("power_visuals.json")["recipes"]
rarities=load("power_rarities.json")
assert rarities["ladder"]==["COMMON","UNCOMMON","RARE","EPIC","LEGENDARY","ULTIMATE","DIVINE","TRANSCENDENT"]
expected={}
def add(k,s,physical=False):
    if k not in expected:expected[k]=(s,physical)
for file in ["universal_skills.json","universal_skills_claude.json"]:
    for s in load(file)["skills"]:
        add(s["id"],s,s["fuel"].upper()=="STAMINA")
        assert rarities["skills"][s["id"]]["rarity"]=="COMMON",s["id"]
for file in ["word_kits.json","word_kits_claude.json"]:
    for w,kit in load(file).items():
        for i,s in enumerate(kit["abilities"]):add(f"word:{w}:{i}",s,kit["fuel"].upper()=="STAMINA")
for profile in load("legendary_profiles.json")["profiles"].values():
    for pack in profile["packages"]:
        for s in pack["skills"]:add(s["id"],s,s.get("visualClass")=="PHYSICAL")
for pack in load("ability_packages.json")["packages"]:
    if pack["id"] not in rarities["abilities"]:continue # future expanded catalog, no implied rarity
    for s in pack["systemus"]["skills"]:
        if s.get("do") and not s.get("castId"):add(s["id"],s,pack["systemus"]["fuel"].upper()=="STAMINA")
for k,(s,physical) in expected.items():
    r=recipes[k]
    assert r["shape"]==s.get("target","self"), k
    assert r["rangeBlocks"]==s.get("range",16), k
    assert r["radiusBlocks"]==s.get("radius",5), k
    assert r["visualClass"] in ("SPELL","ABILITY","PHYSICAL"),k
    assert (r["visualClass"]=="SPELL")==bool(k.startswith("spell_") or s.get("visualClass")=="SPELL"),k
    if physical and r["visualClass"]!="SPELL": assert r["visualClass"]=="PHYSICAL",k
    assert r["motif"] in {"WARD","RUSH","STRIKE","WAVE","AURA","SCAN","SCAN_FAN","SENSE","MARK","BLESS_GROUP","SLASH_FAN","FRACTURE","MEND","EMBER","LANCE","ARC","JET","STONE","FAN","FLAME","FROST","MEND_GROUP","BIND","BLINK","DISPEL","VORTEX","CHAIN","METEOR","CLOUD","DRAIN","SHATTER","DART","RAY","RESONATE","IMBUE","FIELD","FADE","STORM","DISPEL_GROUP","AUTHORED","NATIVE","TRANSFER","WARD_GROUP","FADE_GROUP","SLICE"},k
for group in ("abilities","skills"):
    for k,v in rarities[group].items():
        assert v["rarity"] in rarities["ladder"],k
        assert v["status"].startswith(("CONFIRMED","PROVISIONAL")),k
print(f"{len(recipes)} recipes, {len(expected)} catalog entries checked; {len(rarities['abilities'])} package rarity records; {len(rarities['skills'])} skill rarity records.")
print("Visual motifs:", dict(Counter(r["motif"] for r in recipes.values())))
