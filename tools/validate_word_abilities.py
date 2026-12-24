#!/usr/bin/env python3
"""Static checks for word_abilities.json. Run from the repository root."""
from collections import Counter
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/eternia/registry"
def load(name):
    return json.loads((ROOT / name).read_text(encoding="utf-8"))

data = load("word_abilities.json")
packages = {p["id"]: p["sourceWord"] for p in load("ability_packages.json")["packages"]}
ratings = load("power_rarities.json")["abilities"]
rollable = {w["key"] for w in load("words.json") if w.get("rollable")}
builds = {"GENERATOR", "MANIPULATOR", "BATTERY", "SUPPORT", "BODY", "MIND", "SENSE", "CURSE"}
waiting = set(data["awaitingSheets"])
issues = []
def require(ok, message):
    if not ok:
        issues.append(message)

ids, names, words, used = set(), set(), set(), Counter()
for a in data["abilities"]:
    require(a["id"] not in ids and a["id"] not in packages, f"{a['id']}: id already used")
    require(a["name"] not in names, f"{a['id']}: name already used")
    ids.add(a["id"]); names.add(a["name"]); words.add(a["sourceWord"])
    require(a["build"] in builds, f"{a['id']}: unknown build {a['build']}")
    require(bool(a["description"].strip()), f"{a['id']}: no description")
    require(a["id"] in ratings, f"{a['id']}: no rarity")
    require(a["sourceWord"] not in waiting, f"{a['id']}: {a['sourceWord']} still waits for its sheet")
    mine = a.get("packages") or [p for p, w in packages.items() if w == a["sourceWord"]]
    require(bool(mine), f"{a['id']}: no skills")
    for p in mine:
        require(packages.get(p) == a["sourceWord"], f"{a['id']}: {p} is not a package of {a['sourceWord']}")
        used[p] += 1
require(words | waiting == rollable, f"Words without an ability: {sorted(rollable - words - waiting)}")
for p, w in packages.items():
    require(used[p] == (0 if w in waiting else 1), f"{p}: held by {used[p]} abilities")
if issues:
    raise SystemExit("\n".join(issues))
print(f"{len(ids)} abilities over {len(words)} Words; {dict(Counter(a['build'] for a in data['abilities']))}")
