#!/usr/bin/env python3
"""Static content checks. Run from repository root; Minecraft launch tests remain separate."""
from collections import Counter
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/eternia/registry"
WORDS = json.loads((ROOT / "words.json").read_text(encoding="utf-8"))
PACKS = json.loads((ROOT / "ability_packages.json").read_text(encoding="utf-8"))["packages"]
WORD_KEYS = {w["key"] for w in WORDS}
ROLLABLE = {w["key"] for w in WORDS if w.get("rollable")}
TARGETS = {"self", "aimed", "area", "cone", "allies", "aimed_area"}
THEMES = {"FIRE", "ICE", "LIGHTNING", "WATER", "EARTH", "WIND", "LIGHT", "DARK", "SOUND", "TAO", "PHYSICAL", "NATURE"}
ELEMENTS = {"NONE","FIRE","WATER","ICE","WIND","EARTH","LIGHTNING","LIGHT","DARKNESS","SOUND","SPACE"}
OPS = {"damage", "effect", "self", "push", "fire", "heal", "selfheal", "dash", "blink", "stamina", "cleanse", "shield", "forget", "gather", "lift", "freeze"}
issues = []
def require(ok, message):
    if not ok:
        issues.append(message)
pack_ids = set()
skill_ids = set()
direct_count = 0
word_counts = Counter()
for p in PACKS:
    pid = p["id"]
    require(pid not in pack_ids, f"Duplicate package {pid}")
    pack_ids.add(pid)
    word = p["sourceWord"]
    require(word in WORD_KEYS, f"{pid}: undeclared Word {word}")
    word_counts[word] += 1
    sys = p["systemus"]
    require(sys["fuel"] in {"MANA", "STAMINA"}, f"{pid}: invalid fuel")
    skills = sys["skills"]
    require(len(skills) >= 3, f"{pid}: less than three skills")
    require([s["unlock"]["tier"] for s in skills] == list(range(len(skills))), f"{pid}: non-sequential tiers")
    require(sum(bool(s["unlock"]["initial"]) for s in skills) == 1 and skills[0]["unlock"]["initial"], f"{pid}: initial skill count")
    for s in skills:
        sid = s["id"]
        require(sid not in skill_ids, f"Duplicate skill {sid}")
        skill_ids.add(sid)
        if "castId" in s:
            require(s["castId"].startswith("gift_"), f"{sid}: bad foundation reference")
            continue
        direct_count += 1
        require(s["target"] in TARGETS, f"{sid}: invalid target")
        require(s["theme"] in THEMES, f"{sid}: invalid theme")
        require(s["cost"] > 0 and s["cd"] > 0, f"{sid}: nonpositive cost or cooldown")
        require(bool(s["do"]), f"{sid}: no actual steps")
        for op in s["do"]:
            require(op[0] in OPS, f"{sid}: unsupported operation {op[0]}")
            if op[0] in ("effect", "self"):
                require(str(op[1]).startswith("minecraft:") and float(op[2]) > 0, f"{sid}: invalid effect")
            if op[0] == "damage" and len(op) > 2:
                require(op[2] in ELEMENTS, f"{sid}: invalid element {op[2]}")
            if op[0] == "stamina":
                require(sys["fuel"] != "STAMINA", f"{sid}: self-fueling Stamina skill")
for word in sorted(ROLLABLE):
    require(word_counts[word] >= 3, f"{word}: only {word_counts[word]} compatible choices")
if issues:
    raise SystemExit("\n".join(issues))
print(f"{len(PACKS)} packages, {len(skill_ids)} unique child skills, {direct_count} direct definitions; {len(ROLLABLE)} rollable Words with >=3 choices.")
