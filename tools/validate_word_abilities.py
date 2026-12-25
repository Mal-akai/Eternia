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
builds = {"GENERATOR", "MANIPULATOR", "EMITTER", "CONTROLLER", "BATTERY", "SUPPORT", "BODY", "MIND", "SENSE", "CURSE", "DIVISION", "BINDING"}
native = (Path(__file__).resolve().parents[1] / "src/main/java/eternia/unique").glob("*.java")
native = "".join(p.read_text(encoding="utf-8") for p in native)
waiting = set(data["awaitingSheets"])
issues = []
def require(ok, message):
    if not ok:
        issues.append(message)

ids, names, words, used = set(), set(), set(), Counter()
skill_ids = {s["id"] for p in load("ability_packages.json")["packages"] for s in p["systemus"]["skills"]}
for a in data["abilities"]:
    require(a["id"] not in ids and a["id"] not in packages, f"{a['id']}: id already used")
    require(a["name"] not in names, f"{a['id']}: name already used")
    ids.add(a["id"]); names.add(a["name"]); words.add(a["sourceWord"])
    require(a["build"] in builds, f"{a['id']}: unknown build {a['build']}")
    require(bool(a["description"].strip()), f"{a['id']}: no description")
    require(a["id"] in ratings, f"{a['id']}: no rarity")
    require(a["sourceWord"] not in waiting, f"{a['id']}: {a['sourceWord']} still waits for its sheet")
    rules = a["rules"]
    require(not (rules.get("energy") and rules.get("accepts")), f"{a['id']}: makes and stores energy")
    require(bool(rules.get("accepts")) == (a["build"] == "BATTERY"), f"{a['id']}: only a battery stores")
    require(not rules.get("energy") or a["build"] in ("GENERATOR", "EMITTER"), f"{a['id']}: only a generator or emitter makes energy for others")
    rarity = ratings.get(a["id"], {}).get("rarity")
    allowed = {"EMITTER": {"RARE", "EPIC"}, "CONTROLLER": {"RARE", "EPIC"}, "BATTERY": {"EPIC", "UNIQUE"}, "DIVISION": {"UNIQUE"}, "BINDING": {"UNIQUE"},
               "GENERATOR": {"UNIQUE", "LEGENDARY", "MYTHIC", "TRANSCENDENT"}, "MANIPULATOR": {"UNIQUE", "LEGENDARY", "MYTHIC", "TRANSCENDENT"}}
    require(rarity in allowed.get(a["build"], {rarity}), f"{a['id']}: a {a['build']} can't be {rarity}")
    require(any(rules.get(k) for k in ("weak", "against", "toll", "accepts", "own")), f"{a['id']}: no weakness")
    steps = {"EMITTER": ["GENERATOR", "EMBODIMENT"], "CONTROLLER": ["MANIPULATOR", "LORDSHIP"], "GENERATOR": ["EMBODIMENT"], "MANIPULATOR": ["LORDSHIP"], "BATTERY": ["VESSEL"],
             "DIVISION": ["COMPANY"], "BINDING": ["COURT"]}
    evolves = a.get("evolves", [])
    require(bool(a.get("skill")) == (a["build"] not in steps) and not (a.get("skill") and evolves), f"{a['id']}: skills never evolve, abilities do")
    require([e["build"] for e in evolves] == steps.get(a["build"], []), f"{a['id']}: evolves the wrong way")
    for e in evolves:
        require(bool(e.get("passive")) == (e["build"] in ("EMBODIMENT", "LORDSHIP", "VESSEL", "COMPANY", "COURT")), f"{a['id']}: {e['name']} passive")
        for s in e["skills"]:
            require(s["id"] not in skill_ids and s["cost"] > 0 and s["cd"] > 0 and bool(s.get("do")) != bool(s.get("native")) and all(op[0] != "stamina" for op in s.get("do", [])), f"{s['id']}: broken skill")
            require(not s.get("native") or f'ID + "{s["id"][len(a["id"]):]}"' in native, f"{s['id']}: no code for it")
            skill_ids.add(s["id"])
    if "skills" in a:
        require(len(a["skills"]) >= 3, f"{a['id']}: less than three skills")
        for s in a["skills"]:
            require(s["id"] not in skill_ids and s["cost"] > 0 and s["cd"] > 0 and bool(s.get("do")) != bool(s.get("native")), f"{s['id']}: broken skill")
            require(not s.get("native") or f'ID = "{a["id"]}"' in native and f'ID + "{s["id"][len(a["id"]):]}"' in native, f"{s['id']}: no code for it")
            skill_ids.add(s["id"])
            # A battery's skills spend energy and a generator's make it, but neither may refill Mana or Stamina.
            require(all(op[0] != "stamina" for op in s.get("do", [])), f"{s['id']}: refuels its user")
        continue
    mine = a.get("packages") or [p for p, w in packages.items() if w == a["sourceWord"]]
    require(bool(mine), f"{a['id']}: no skills")
    for p in mine:
        require(packages.get(p) == a["sourceWord"], f"{a['id']}: {p} is not a package of {a['sourceWord']}")
        used[p] += 1
require(words | waiting == rollable, f"Words without an ability: {sorted(rollable - words - waiting)}")
replaced = {a["sourceWord"] for a in data["abilities"] if a.get("replaces")}
for p, w in packages.items():
    require(used[p] == (0 if w in waiting | replaced else 1), f"{p}: held by {used[p]} abilities")
lone = {a["sourceWord"] for a in data["abilities"] if a.get("skill") and not a.get("skills")}
source = {s["id"]: p["sourceWord"] for p in load("ability_packages.json")["packages"] for s in p["systemus"]["skills"] if p["sourceWord"] in lone}
source.update({s["id"]: a["sourceWord"] for a in data["abilities"] if a.get("skill") for s in a.get("skills", [])})
taught = set()
for a in data["abilities"]:
    learns = a.get("learns", [])
    require(not (learns and a.get("skill")) and len(set(learns)) == len(learns), f"{a['id']}: learns")
    for s in learns:
        require(s in source, f"{a['id']}: {s} is not a teachable skill")
        taught.add(source.get(s))
for a in data["abilities"]:
    require(not a.get("skill") or a["sourceWord"] in taught, f"{a['id']}: no ability teaches any of it")
if issues:
    raise SystemExit("\n".join(issues))
print(f"{len(ids)} entries ({sum(bool(a.get('skill')) for a in data['abilities'])} are skills) over {len(words)} Words; {dict(Counter(a['build'] for a in data['abilities']))}")
