#!/usr/bin/env python3
import json
from pathlib import Path
from collections import Counter
ROOT=Path(__file__).resolve().parents[1]
REG=ROOT/"src/main/resources/eternia/registry"
def load(name):return json.loads((REG/name).read_text())
base=load("power_authority.json")
words,ops,deps=base["words"],base["operations"],base["dependencies"]
packs=load("power_authority_packages.json")["packages"]
skills={}
for path in sorted(REG.glob("power_authority_skills_*.json")):
    x=json.loads(path.read_text())["skills"]
    assert not set(skills)&set(x),path
    skills.update(x)
actual_words={w["key"] for w in load("words.json")}
assert set(words)==actual_words,(set(words)-actual_words,actual_words-set(words))
for key,w in words.items():
    assert w["operation"] in ops and w["dependency"] in deps,key
    assert w["generation"] in {"AUTHORIZED_CORE","NOT_ESTABLISHED","NOT_IMPLIED"},key
assert words["IGNITE"]["operation"]=="GENERATION" and words["IGNITE"]["dependency"]=="SELF_FUELED"
assert words["FIRE"]["operation"]=="CONTROL" and words["FIRE"]["dependency"]=="DOMAIN_REQUIRED"
assert words["FIRE"]["generation"]=="NOT_IMPLIED"
assert words["CREATE"]["dependency"]=="ORIGIN_AUTHORITY"
for key,p in packs.items():
    assert p["word"] in words and p["operation"] in ops and p["dependency"] in deps,key
    if "specializes" in p: assert p["specializes"] in packs and packs[p["specializes"]]["word"]==p["word"],key
    assert all(s in skills for s in p["skills"]),key
for key,s in skills.items():
    assert s["operation"] in ops and s["dependency"] in deps,key
    assert all(x in ops for x in s["applications"]),key
    if "word" in s:assert s["word"] in words,key
    if "package" in s:assert s["package"] in packs,key
    if s.get("word")=="FIRE":assert s["operation"]!="GENERATION" and s["dependency"]=="DOMAIN_REQUIRED",key
for p in load("ability_packages.json")["packages"]:
    assert p["id"] in packs,p["id"]
    assert packs[p["id"]]["word"]==p["sourceWord"],p["id"]
    for s in p["systemus"]["skills"]:assert s["id"] in skills,s["id"]
for key in ["legend_maho_recharge","legend_maho_refraction","legend_maho_overclock","legend_maho_quantum_rain"]:
    assert skills[key]["dependency"]=="STORED_REQUIRED",key
assert skills["legend_maho_energy_absorption"]["dependency"]=="INPUT_REQUIRED"
for name in ["universal_skills.json","universal_skills_claude.json"]:
    for s in load(name)["skills"]:
        assert skills[s["id"]]["operation"]=="TRAINED_TECHNIQUE" and "word" not in skills[s["id"]],s["id"]
for graph in base["designGraphs"]:
    assert graph["root"] in packs and graph["word"] in words
    for b in graph["branches"]:
        assert b.get("ability",b.get("skill")) in (packs if "ability" in b else skills),b
print(f"{len(words)} Word rules; {len(packs)} package records; {len(skills)} skill/alias/expression records.")
print("Package status:",dict(Counter(p["status"] for p in packs.values())))
print("Operations:",dict(Counter(w["operation"] for w in words.values())))
print("Source review checks:",sum(s["review"].startswith("REVIEW_") for s in skills.values()))
