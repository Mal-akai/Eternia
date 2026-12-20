#!/usr/bin/env python3
"""Generates src/main/resources/eternia/registry/soul_tree.json: the Soul Tree (Noxys, 20 Dec 2026).

Many tiny buffs in long lines rather than a few big ones. Each line is a column of the grid (Noxys preferred the grid
to a star chart); deeper rows need more maximum Tao. x = column, y = row. All values are
PROVISIONAL balance. Run: python3 tools/generate_soul_tree.py
"""
import json, math, os

A, MB = "add_value", "add_multiplied_base"
ROMAN = ["", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"]


def roman(n):
    out, vals = "", [(40, "XL"), (10, "X"), (9, "IX"), (5, "V"), (4, "IV"), (1, "I")]
    for v, s in vals:
        while n >= v:
            out += s; n -= v
    return out


def gate(k):
    """Maximum Tao a star at depth k (0-based) needs."""
    return 0 if k < 10 else 300 if k < 20 else 1000 if k < 30 else 3000


nodes = []
START, STEP = 44, 15


def line(key, name, branch, col, count, desc, mods=None, perk=None, amount=None, ids=None, cost=lambda k: 1 if k < 20 else 2):
    """A column `col` of `count` small buffs, one per row."""
    prev = None
    for k in range(count):
        x, y = col, k
        nid = ids[k] if ids and k < len(ids) else f"{key}_{k + 1}"
        o = {"id": nid, "name": f"{name} {roman(k + 1)}", "description": desc, "branch": branch,
             "cost": cost(k), "x": x, "y": y, "requires": [prev] if prev else []}
        if mods:
            o["modifiers"] = [{"attribute": a, "amount": v, "operation": op} for a, v, op in mods]
        if perk:
            o["perk"] = perk; o["amount"] = amount(k) if callable(amount) else amount
        if gate(k):
            o["minTao"] = gate(k)
        nodes.append(o); prev = nid
    return prev


def star(nid, name, desc, branch, cost, col, row, requires, ability=None, perk=None, amount=None, minTao=0):
    o = {"id": nid, "name": name, "description": desc, "branch": branch, "cost": cost, "x": col, "y": row, "requires": requires}
    if ability: o["ability"] = ability
    if perk: o["perk"] = perk; o["amount"] = amount
    if minTao: o["minTao"] = minTao
    nodes.append(o)


# Vessel: the body the soul makes (lower left).
line("vessel_health", "Sturdy Vessel", "vessel", 0, 40, "+2 max health.", [("minecraft:max_health", 2, A)],
     ids=["sturdy_vessel", "hale_vessel"])
line("vessel_armor", "Thick Hide", "vessel", 1, 20, "+1 armor.", [("minecraft:armor", 1, A)])
line("vessel_toughness", "Iron Vessel", "vessel", 2, 12, "+0.5 armor toughness.", [("minecraft:armor_toughness", 0.5, A)])
line("vessel_stability", "Rooted Vessel", "vessel", 3, 10, "+3% knockback resistance.", [("minecraft:knockback_resistance", 0.03, A)])
# Spirit: Tao itself (up).
line("spirit_tao", "Wider Soul", "spirit", 5, 30, "More maximum Tao.", perk="tao_max",
     amount=lambda k: 10 if k < 10 else 25 if k < 20 else 60)
line("spirit_regen", "Tao Current", "spirit", 6, 20, "Recover 3 more Tao a minute.", perk="tao_regen", amount=3,
     ids=["deep_breath"])
line("spirit_deep", "Deep Current", "spirit", 7, 15, "Recover 6 more Tao a minute.", perk="tao_regen", amount=6,
     cost=lambda k: 2)
# Flow: how the soul moves the body in a fight (right).
line("flow_damage", "Keen Edge", "flow", 10, 40, "+0.5 melee damage.", [("minecraft:attack_damage", 0.5, A)], ids=["keen_edge"])
line("flow_speed", "Light Step", "flow", 11, 15, "+1% movement speed.", [("minecraft:movement_speed", 0.01, MB)], ids=["light_step", "fleet"])
line("flow_haste", "Quick Hands", "flow", 12, 15, "+0.04 attack speed.", [("minecraft:attack_speed", 0.04, A)])
line("flow_crit", "Keen Eye", "flow", 13, 20, "+1% critical hit chance.", [("eternia:crit_chance", 1, A)])
line("flow_dodge", "Slip", "flow", 14, 20, "+1% chance to dodge a hit.", [("eternia:dodge", 1, A)])
line("flow_critdmg", "Killing Edge", "flow", 15, 10, "Critical hits strike 5% harder.", [("eternia:crit_damage", 0.05, A)], cost=lambda k: 2)

# Wider body lines (Claude content batch, 20 Dec): many tiny buffs, PROVISIONAL.
line("vessel_vigor", "Deep Vigor", "vessel", 20, 40, "+2 max health.", [("minecraft:max_health", 2, A)], cost=lambda k: 1 if k < 10 else 2 if k < 30 else 3)
line("vessel_stamina", "Second Lung", "vessel", 21, 30, "+5 max Stamina.", [("eternia:max_stamina", 5, A)])
line("vessel_mana", "Mana Vessel", "spirit", 22, 30, "+5 max Mana.", [("eternia:max_mana", 5, A)])
line("vessel_breath", "Diver's Lungs", "vessel", 23, 10, "+1 oxygen.", [("minecraft:oxygen_bonus", 1, A)])
line("vessel_fall", "Cat's Landing", "vessel", 24, 10, "+1 safe fall distance.", [("minecraft:safe_fall_distance", 1, A)])
line("vessel_fireproof", "Ember Skin", "vessel", 25, 10, "Burn 5% shorter.", [("minecraft:burning_time", -0.05, MB)])
line("flow_jump", "Spring Legs", "flow", 26, 10, "+3% jump strength.", [("minecraft:jump_strength", 0.03, MB)])
line("flow_reach", "Long Arm", "flow", 27, 10, "+0.1 attack reach.", [("minecraft:entity_interaction_range", 0.1, A)])
line("flow_knock", "Heavy Hand", "flow", 28, 10, "+0.1 knockback on hit.", [("minecraft:attack_knockback", 0.1, A)])
line("flow_sweep", "Wide Arc", "flow", 29, 10, "+5% sweep damage.", [("minecraft:sweeping_damage_ratio", 0.05, A)])
line("flow_accuracy", "True Aim", "flow", 30, 20, "+1% accuracy.", [("eternia:accuracy", 1, A)])
line("craft_mining", "Miner's Soul", "vessel", 31, 20, "+4% mining speed.", [("minecraft:block_break_speed", 0.04, MB)])
line("craft_reach", "Long Reach", "vessel", 32, 10, "+0.1 block reach.", [("minecraft:block_interaction_range", 0.1, A)])
line("craft_swim", "Swimmer", "vessel", 33, 10, "+5% water movement.", [("minecraft:water_movement_efficiency", 0.05, A)])
line("craft_luck", "Fortune's Thread", "spirit", 34, 10, "+0.2 luck.", [("minecraft:luck", 0.2, A)])
line("spirit_tao2", "Vast Soul", "spirit", 35, 30, "More maximum Tao.", perk="tao_max", amount=lambda k: 40 if k < 10 else 100, cost=lambda k: 2 if k < 15 else 3)
line("spirit_regen2", "Tao Torrent", "spirit", 36, 20, "Recover 10 more Tao a minute.", perk="tao_regen", amount=10, cost=lambda k: 2)

# Tao moves and techniques (lower right), with Noxys's Tao Count Reward gates.
star("tao_pulse", "Tao Pulse", "Unlocks Tao Pulse: a wave of Tao that hurts and repels everything near you.", "spirit", 2, 8, 1, ["deep_breath"], ability="tao_pulse")
star("second_wind", "Second Wind", "Unlocks Second Wind: Tao refills your Stamina.", "spirit", 2, 8, 3, ["tao_pulse"], ability="second_wind")
tech = [("tao_enhancement", "Tao Enhancement", "pool Tao into your body for speed.", 500, 17, 0, []),
        ("tao_armor", "Tao Armor", "Tao hardens over your body.", 500, 18, 0, []),
        ("tao_imbuement", "Tao Imbuement", "Tao in your weapon.", 750, 17, 2, ["tao_enhancement"]),
        ("tao_emission", "Tao Emission", "project Tao as a ranged force.", 750, 18, 2, ["tao_armor"]),
        ("tao_pressure", "Tao Pressure", "a crushing field of Tao.", 1200, 17, 4, ["tao_imbuement"]),
        ("tao_suppression", "Tao Suppression", "conceal your Tao.", 1200, 18, 4, ["tao_emission"]),
        ("soul_sanctum", "Soul Sanctum", "your Soul Sanctum (more steps to come).", 10000, 18, 6, ["tao_pressure", "tao_suppression"])]
for nid, name, what, tao, ang, r, req in tech:
    star(nid, name, f"Unlocks {name}: {what}", "techniques", 8 if nid == "soul_sanctum" else 3, ang, r, req, ability=nid, minTao=tao)

# The crown: the end of the soul tree opens the Word and the Nth.
star("open_nth", "Open the Nth", "The end of the soul tree. Your Word answers you: its powers open, and the Nth beyond.", "crown", 5, 8, 21,
     ["vessel_health_20", "spirit_tao_15", "flow_damage_20", "tao_emission"], perk="open_nth", amount=1, minTao=1000)

ids = {n["id"] for n in nodes}
for n in nodes:
    for r in n["requires"]:
        assert r in ids, (n["id"], r)
assert len(ids) == len(nodes)

tree = {
    "_note": "SOUL TREE (Noxys, 20 Dec 2026), generated by tools/generate_soul_tree.py: edit the script, not this file. "
             "Many tiny buffs in rays of stars around the soul; deeper stars need more maximum Tao ('minTao'). Costs are SOUL POINTS "
             "from maximum-Tao milestones after the Systemus seal lifts. 'perk' is handled in code (tao_max, tao_regen, open_nth); "
             "'ability' names an ability in eternia.progress.Abilities. x = column, y = row. PROVISIONAL balance.",
    "branches": [{"id": "vessel", "name": "Vessel", "color": "#e07a5f"}, {"id": "spirit", "name": "Spirit", "color": "#4cbcb0"},
                 {"id": "flow", "name": "Flow", "color": "#ddae59"}, {"id": "techniques", "name": "Techniques", "color": "#9fd0ff"},
                 {"id": "crown", "name": "Crown", "color": "#eac27c"}],
    "nodes": nodes,
}
out = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "eternia", "registry", "soul_tree.json")
with open(out, "w") as f:
    json.dump(tree, f, indent=1)
print(len(nodes), "stars,", sum(n["cost"] for n in nodes), "soul points to learn them all")
