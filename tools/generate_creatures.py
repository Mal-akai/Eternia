#!/usr/bin/env python3
"""Eternia creature roster -> runtime data and assets (21 Dec 2026).

Roster: Aristotle's first 26 original creatures (issue #16), tuned provisionally by Claude (numbers are delegated
balance, see issue #1). Every creature gets, from this one script:
  eternia/registry/creatures.json            runtime definitions (stats, behaviour, attacks, habitat)
  assets/eternia/geo/<id>.geo.json            its own model, built from one of five rigs with per-species features
  assets/eternia/animations/<id>.animation.json   idle / walk / attack for that rig
  assets/eternia/textures/entity/creature/<id>.png  original procedural texture (Excalibur-like muted ramps)
  spawn egg item (definition, model, 16x16 texture), loot table, natural-spawn biome modifier, lang, Codex note,
  and a typical-Tao soul prior.
Edit this script, not the outputs. Run: python3 tools/generate_creatures.py
"""
import json, math, random
from pathlib import Path
import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
ASSETS = ROOT / "assets/eternia"
DATA = ROOT / "data/eternia"

# ---------------------------------------------------------------------------------------------------------------
# Roster. look: base, accent, belly, eye colours; pattern; features used by the rig builders.
# ---------------------------------------------------------------------------------------------------------------
R = []
def c(id, name, rig, w, h, behaviour, realm, biomes, tier, attacks, loot, note, look, mode="land", weight=None,
      group=(1, 2), spawns=True, art=True):
    R.append(dict(id=id, name=name, rig=rig, w=w, h=h, behaviour=behaviour, realm=realm, biomes=biomes, tier=tier,
                  attacks=attacks, loot=loot, note=note, look=look, mode=mode, weight=weight, group=group,
                  spawns=spawns, art=art))

c("brambleback", "Brambleback", "quadruped", 1.0, 0.9, "neutral", "overworld",
  "#minecraft:is_forest", 1, ["melee", "push"], ["minecraft:porkchop", "minecraft:leather"],
  "A stocky, thorn-backed forager. Its bristles catch seeds, and it leaves trampled brush behind; give it a route to flee.",
  dict(base="#6b4a32", accent="#8a7a4a", belly="#a07a5a", eye="#1a1010", pattern="bristle", tusks=True, ridge=5,
       snout=True, legs=0.32), group=(1, 3))
c("reedstrider", "Reedstrider", "quadruped", 0.9, 1.5, "passive", "overworld",
  ["minecraft:river", "minecraft:swamp", "minecraft:mangrove_swamp"], 1, [], ["minecraft:feather", "minecraft:rabbit"],
  "Long-legged reed browsers wade in shallow water and flee uphill when disturbed. They indicate nearby water.",
  dict(base="#8a8a5e", accent="#5e6a4a", belly="#c8c09a", eye="#101010", pattern="stripes", legs=0.62, neck=True,
       ears=True), group=(1, 3))
c("mossgrazer", "Mossgrazer", "quadruped", 1.4, 1.3, "passive", "overworld",
  ["minecraft:plains", "minecraft:meadow", "minecraft:forest", "minecraft:birch_forest", "minecraft:flower_forest"],
  1, [], ["minecraft:beef", "minecraft:leather"],
  "A broad-backed herd animal with mottled moss-colored hide. Herds browse grass and tend to move in open areas.",
  dict(base="#5a6a3c", accent="#3e4c2a", belly="#9a8a62", eye="#120e0a", pattern="mottle", horns="curl", legs=0.38,
       tail=True), group=(2, 4))
c("stonehare", "Stonehare", "quadruped", 0.6, 0.5, "passive", "overworld",
  ["minecraft:windswept_hills", "minecraft:windswept_gravelly_hills", "minecraft:stony_shore", "minecraft:stony_peaks"],
  1, ["flee_dash"], ["minecraft:rabbit", "minecraft:rabbit_hide"],
  "A small shale-colored animal that hugs rocks and darts into cover. It is more easily found near exposed stone.",
  dict(base="#6e6c66", accent="#4c4a46", belly="#a8a49a", eye="#0e0e0e", pattern="speckle", ears="long", legs=0.3),
  group=(1, 3))
c("amberwing", "Amberwing", "flyer", 0.5, 0.5, "passive", "overworld",
  ["minecraft:flower_forest", "minecraft:meadow", "minecraft:sunflower_plains", "minecraft:cherry_grove"], 1, [],
  ["minecraft:honeycomb"],
  "Tiny luminous insects cluster over flowers during daylight. Observe from a distance; they are not predators.",
  dict(base="#c8902e", accent="#5a3a1a", belly="#f0c860", eye="#1a0e06", pattern="bands", wing="#f4e0a0",
       glow="#ffd870", insect=True), mode="fly", group=(2, 4))
c("siltfin", "Siltfin", "serpent", 0.65, 0.5, "passive", "overworld",
  ["minecraft:river", "minecraft:swamp", "minecraft:lukewarm_ocean"], 1, [], ["minecraft:cod"],
  "A ribbon-shaped fish with muddy scales. It favors quiet water and flees when approached.",
  dict(base="#7a6a48", accent="#4a4030", belly="#c0b08a", eye="#0a0a0a", pattern="scales", fins=True), mode="swim",
  group=(2, 4))
c("thornrunner", "Thornrunner", "quadruped", 0.8, 0.9, "pack", "overworld",
  ["minecraft:savanna", "minecraft:savanna_plateau", "minecraft:sparse_jungle", "minecraft:windswept_savanna"], 2,
  ["melee", "pounce", "slow"], ["minecraft:rabbit_hide", "minecraft:bone"],
  "A lean pack predator with a rust-colored ridge. A lone hunter is manageable; listen for several before engaging.",
  dict(base="#7a5a3c", accent="#a8482a", belly="#b09070", eye="#e8c040", pattern="stripes", ridge=6, ears=True,
       legs=0.45, tail=True, snout=True), group=(2, 3))
c("mirejaw", "Mirejaw", "serpent", 1.6, 0.8, "ambusher", "overworld", ["minecraft:swamp", "minecraft:mangrove_swamp"],
  2, ["melee", "poison", "push"], ["minecraft:leather", "minecraft:slime_ball"],
  "A low, mottled marsh ambusher. It stays near the waterline and strikes prey that steps too close.",
  dict(base="#3e4a2e", accent="#22281a", belly="#8a8a5a", eye="#d8c040", pattern="mottle", legs4=True, jaw=True),
  group=(1, 1))
c("glasswing", "Glasswing", "flyer", 0.8, 0.6, "hostile", "overworld",
  ["minecraft:windswept_hills", "minecraft:windswept_gravelly_hills", "minecraft:badlands", "minecraft:eroded_badlands"],
  2, ["melee", "hit:wind", "swoop"], ["minecraft:feather", "minecraft:amethyst_shard"],
  "Thin, translucent wings flicker in low light. It dives at exposed prey, so break its line of sight beneath a ledge.",
  dict(base="#5a6a7a", accent="#2e3a48", belly="#9aaabc", eye="#c0e8ff", pattern="plain", wing="#c8e0f0",
       glow="#d8f0ff", beak=True), mode="fly", group=(1, 2))
c("flintmaw", "Flintmaw", "quadruped", 1.1, 1.0, "neutral", "overworld",
  ["minecraft:badlands", "minecraft:wooded_badlands", "minecraft:windswept_savanna", "minecraft:savanna_plateau"], 2,
  ["melee", "hit:earth", "push"], ["minecraft:flint", "minecraft:bone"],
  "A heavy-jawed scavenger that cracks stone-like shells. Let it feed undisturbed; its bite is strongest head-on.",
  dict(base="#6a5e52", accent="#3a3430", belly="#9a8a78", eye="#e09030", pattern="plates", jawbig=True, legs=0.34,
       tail=True), group=(1, 2))
c("cinder_slug", "Cinder Slug", "blob", 0.8, 0.6, "neutral", "nether", ["minecraft:basalt_deltas", "minecraft:nether_wastes"],
  2, ["hit:fire", "burn"], ["minecraft:magma_cream", "minecraft:coal"],
  "A slow heat-fed creature with a crusted shell. It keeps close to warmth and defends itself only when approached.",
  dict(base="#4a2a22", accent="#2a1a16", belly="#e8682a", eye="#ffd060", pattern="cracks", glow="#ff7a2a",
       shell=True), group=(1, 2))
c("ashcrawler", "Ashcrawler", "quadruped", 1.0, 0.7, "pack", "nether", ["minecraft:nether_wastes", "minecraft:soul_sand_valley"],
  2, ["melee", "hit:fire", "pounce"], ["minecraft:bone", "minecraft:coal"],
  "Soot-black hunters track movement over hot stone. They are dangerous in groups and rarely travel far from bare ground.",
  dict(base="#2a2624", accent="#161414", belly="#4a3a32", eye="#ff6a20", pattern="cracks", glow="#ff6a20", ridge=4,
       legs=0.3, tail=True, snout=True), group=(2, 3))
c("frosthorn", "Frosthorn", "quadruped", 1.4, 1.5, "neutral", "overworld",
  ["minecraft:snowy_slopes", "minecraft:frozen_peaks", "minecraft:jagged_peaks", "minecraft:grove", "minecraft:snowy_plains"],
  3, ["melee", "charge", "hit:ice", "push"], ["minecraft:leather", "minecraft:beef"],
  "A shaggy mountain grazer with pale crystalline horns. Retreat sideways when it lowers its head.",
  dict(base="#b8b2a6", accent="#7a746a", belly="#e0dcd2", eye="#101418", pattern="shag", horns="crystal",
       hornc="#bfe8f4", legs=0.4, tail=True), group=(1, 3))
c("rootlurker", "Rootlurker", "biped", 1.1, 1.9, "ambusher", "overworld",
  ["minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga", "minecraft:dark_forest", "minecraft:lush_caves"],
  3, ["melee", "area:earth", "slow"], ["minecraft:stick", "minecraft:moss_block", "minecraft:bone_meal"],
  "Wood-colored hide and rootlike limbs hide it against old growth. Keep to clear ground when it rises.",
  dict(base="#5a4430", accent="#3a2c1e", belly="#6e7a3a", eye="#c8e040", pattern="bark", glow="#b8e040",
       hunch=True, longarms=True, moss=True), group=(1, 1))
c("riftadder", "Riftadder", "serpent", 1.9, 1.0, "ambusher", "overworld",
  ["minecraft:dripstone_caves", "minecraft:lush_caves", "minecraft:deep_dark"], 3, ["melee", "lunge", "weakness", "push"],
  ["minecraft:copper_ingot", "minecraft:bone"],
  "A pale cave serpent senses movement along stone. Its striking range is longer than its resting posture suggests.",
  dict(base="#b8aea0", accent="#7a6e60", belly="#d8d0c2", eye="#e04040", pattern="bands", jaw=True, hood=True),
  group=(1, 1))
c("duskweaver", "Duskweaver", "quadruped", 1.5, 0.9, "hostile", "overworld", ["minecraft:dark_forest", "minecraft:dripstone_caves"],
  3, ["melee", "blindness", "area:darkness"], ["minecraft:string", "minecraft:spider_eye"],
  "A four-legged silk spinner with long forelimbs. A clear route out of its lair is more useful than rushing it.",
  dict(base="#2e2632", accent="#18141a", belly="#5a4a5e", eye="#b070ff", pattern="speckle", glow="#b070ff",
       legs=0.5, longfront=True, eyes=4, abdomen=True), group=(1, 1))
c("embermantle", "Embermantle", "biped", 1.0, 1.8, "hostile", "nether", ["minecraft:basalt_deltas", "minecraft:crimson_forest"],
  3, ["melee", "hit:fire", "area:fire", "push"], ["minecraft:blaze_powder", "minecraft:magma_cream"],
  "A walking shell of scorched plates. It flares before discharging heat; retreat when its seams begin to brighten.",
  dict(base="#3a2a26", accent="#1e1614", belly="#ff7a2a", eye="#ffd060", pattern="plates", glow="#ff8a30",
       shoulders=True), group=(1, 1))
c("veilmote", "Veilmote", "flyer", 0.5, 0.8, "neutral", "nether", ["minecraft:soul_sand_valley", "minecraft:warped_forest"],
  2, ["hit:darkness", "flee_dash"], ["minecraft:glowstone_dust"],
  "A drifting minor spirit, not a mortal person's reincarnated soul. Do not confuse its temporary form with an energy reserve.",
  dict(base="#5ec8c8", accent="#2a6a7a", belly="#b8f4f0", eye="#ffffff", pattern="wisp", glow="#7af0e8", wisp=True,
       wing="#9ef0e8"), mode="fly", group=(1, 3))
c("basalt_warden", "Basalt Warden", "biped", 1.5, 2.5, "guardian", "nether", ["minecraft:basalt_deltas"], 4,
  ["melee", "hit:earth", "area:earth", "push"], ["minecraft:obsidian", "minecraft:blackstone"],
  "A naturally shaped elemental guardian around dense stone. It is territorial, not a soldier of an ancient civilization.",
  dict(base="#3a3a3e", accent="#222226", belly="#5a5a62", eye="#ffb040", pattern="columns", glow="#ff9a30",
       shoulders=True, bulky=True), group=(1, 1), weight=2)
c("current_serpent", "Current Serpent", "serpent", 2.2, 0.9, "neutral", "overworld",
  ["minecraft:river", "minecraft:ocean", "minecraft:deep_ocean", "minecraft:lukewarm_ocean", "minecraft:warm_ocean"], 3,
  ["melee", "hit:water", "push", "lunge"], ["minecraft:cod", "minecraft:prismarine_shard"],
  "A powerful aquatic serpent, not true Dragonkind and not a dragon ancestor. Its wake warns of its passing.",
  dict(base="#2e6a7a", accent="#1a3e4a", belly="#8ac8c8", eye="#f0f0a0", pattern="scales", fins=True, crest=True,
       glow="#7ae0f0"), mode="swim", group=(1, 1), weight=3)
c("starling_mote", "Starling Mote", "flyer", 0.7, 0.7, "passive", "end",
  ["minecraft:end_highlands", "minecraft:end_midlands", "minecraft:small_end_islands"], 1, [], ["minecraft:glowstone_dust"],
  "A small drifting creature that follows points of light without hunting. Its presence does not imply an existing divine settlement.",
  dict(base="#d8d0f0", accent="#8a7ab8", belly="#fffaf0", eye="#3a2a6a", pattern="stars", glow="#fff4c0",
       wisp=True, wing="#e8e0ff"), mode="fly", group=(1, 3))
c("hollow_ray", "Hollow Ray", "flyer", 2.2, 0.7, "hostile", "end", ["minecraft:end_highlands", "minecraft:end_midlands"], 4,
  ["melee", "hit:wind", "swoop", "slow", "push"], ["minecraft:phantom_membrane", "minecraft:chorus_fruit"],
  "A wide, hollow-bodied aerial hunter crosses gaps between islands. Watch the edge of your footing when it swoops.",
  dict(base="#3a2e4a", accent="#1e1628", belly="#7a6a9a", eye="#e0a0ff", pattern="hollow", glow="#c080ff",
       ray=True, wing="#4a3a62"), mode="fly", group=(1, 1), weight=3)
c("radiant_stag", "Radiant Stag", "quadruped", 1.7, 2.1, "guardian", "end", ["minecraft:end_highlands"], 4,
  ["melee", "hit:light", "area:light", "push"], ["minecraft:glowstone_dust", "minecraft:leather"],
  "A pale, luminous territorial creature. It normally avoids violence and defends its resting ground rather than pursuing travelers.",
  dict(base="#e8e4d8", accent="#b8b0a0", belly="#fffcf0", eye="#ffd860", pattern="glowlines", glow="#fff0a0",
       horns="antler", hornc="#fff4c8", legs=0.5, neck=True, ears=True, tail=True), group=(1, 1), weight=2)
c("eclipse_behemoth", "Eclipse Behemoth", "quadruped", 3.2, 2.8, "guardian", "nether",
  ["minecraft:soul_sand_valley", "minecraft:basalt_deltas"], 5, ["melee", "hit:darkness", "area:darkness", "push"],
  ["minecraft:obsidian", "minecraft:magma_cream"],
  "A massive, dark-plated solitary beast. It is rare, with no guaranteed boss drop; fight it only with a prepared escape.",
  dict(base="#1e1a26", accent="#0e0c12", belly="#3a3048", eye="#d060ff", pattern="plates", glow="#9a40ff",
       horns="crown", hornc="#2e2638", ridge=7, legs=0.36, tail=True, bulky=True), group=(1, 1), weight=1)
c("thundercrest", "Thundercrest", "flyer", 2.2, 1.7, "neutral", "overworld",
  ["minecraft:jagged_peaks", "minecraft:stony_peaks", "minecraft:frozen_peaks"], 4,
  ["melee", "hit:lightning", "area:lightning", "push"], ["minecraft:feather", "minecraft:copper_ingot"],
  "A large crest-winged mountain beast. It warns with a visible buildup before discharging; it is not a dragon or lineage offshoot.",
  dict(base="#4a5a7a", accent="#e8c040", belly="#a8b8d0", eye="#fff060", pattern="feathers", glow="#fff080",
       wing="#3a4a6a", crest=True, beak=True), mode="fly", group=(1, 1), weight=2)
c("dawn_colossus", "Dawn Colossus", "biped", 3.0, 3.9, "guardian", "end", ["minecraft:end_highlands"], 5,
  ["melee", "hit:light", "area:light", "push"], ["minecraft:amethyst_shard", "minecraft:glowstone_dust"],
  "A luminous primeval guardian, not a god, not a named historical character. It is a rare encounter where the environment itself concentrates energy.",
  dict(base="#d8c8a8", accent="#a08a68", belly="#fff4d8", eye="#ffffff", pattern="glowlines", glow="#ffe8a0",
       shoulders=True, bulky=True, halo=True), group=(1, 1), weight=1)

# ---------------------------------------------------------------------------------------------------------------
# Monsters adapted from the D&D SRD 5.2.1 (GOD/Noxys, 23 Dec: "we use the monsterbook from dungeons and dragons 5.5e").
# The SRD 5.2.1 is licensed under the Creative Commons Attribution 4.0 International License,
# available at https://creativecommons.org/licenses/by/4.0/legalcode. Names come from the SRD; the models, textures,
# notes and mechanics are Eternia's own. Eternia canon picks the set: no fiends (Demonkind is canon), no celestials,
# no undead, no giants (Titan lineage is canon) and no sapient peoples. Only monsters, beasts, oozes, plants and
# elementals. Tier from CR: up to 1/2 -> 1, 1-2 -> 2, 3-5 -> 3, 6-10 -> 4, 11+ -> 5.
# ---------------------------------------------------------------------------------------------------------------
CAVES = ["minecraft:dripstone_caves", "minecraft:lush_caves", "minecraft:deep_dark"]
c("stirge", "Stirge", "flyer", 0.5, 0.5, "hostile", "overworld", ["minecraft:swamp", "minecraft:mangrove_swamp"] + CAVES[:2], 1,
  ["melee", "weakness", "flee_dash"], ["minecraft:string", "minecraft:spider_eye"],
  "A small bloodsucking flier that latches on, drinks and darts away. It comes in clouds at dusk near still water. [SRD 5.2.1]",
  dict(base="#6a3a3a", accent="#3a1e1e", belly="#a06060", eye="#ff4040", pattern="mottle", wing="#4a2a2a", beak=True),
  mode="fly", group=(2, 4))
c("gray_ooze", "Gray Ooze", "blob", 0.9, 0.5, "ambusher", "overworld", CAVES, 1, ["melee", "weakness", "slow"],
  ["minecraft:slime_ball", "minecraft:iron_nugget"],
  "A puddle of wet stone that eats metal. It lies flat until something steps close. Watch for oddly glossy floors. [SRD 5.2.1]",
  dict(base="#7a7a76", accent="#5a5a58", belly="#9a9a94", eye="#c8c8c0", pattern="mottle", glow="#b8b8b0"), group=(1, 1))
c("violet_fungus", "Violet Fungus", "blob", 0.7, 1.0, "ambusher", "overworld", ["minecraft:lush_caves", "minecraft:dripstone_caves"], 1,
  ["melee", "poison"], ["minecraft:brown_mushroom", "minecraft:bone_meal"],
  "A rooted cave fungus that lashes passers-by with rotting tendrils. It cannot chase you; it only waits. [SRD 5.2.1]",
  dict(base="#6a3a8a", accent="#3a1e52", belly="#9a6ab8", eye="#e0b0ff", pattern="speckle", glow="#c080ff"), group=(1, 3))
c("awakened_shrub", "Awakened Shrub", "biped", 0.6, 0.9, "neutral", "overworld", "#minecraft:is_forest", 1, ["melee"],
  ["minecraft:stick", "minecraft:oak_sapling"],
  "A bush that a strong Tao current woke into motion. It wanders and leaves you alone unless you cut at it. [SRD 5.2.1]",
  dict(base="#3e6a2e", accent="#2a4a1e", belly="#5a8a3e", eye="#d8f080", pattern="bark", moss=True, longarms=True), group=(1, 3))
c("axe_beak", "Axe Beak", "biped", 0.9, 1.9, "neutral", "overworld", ["minecraft:savanna", "minecraft:savanna_plateau", "minecraft:plains"], 1,
  ["melee", "charge"], ["minecraft:feather", "minecraft:chicken"],
  "A tall flightless bird with a beak like a hatchet. It sprints after anything that runs from it. [SRD 5.2.1]",
  dict(base="#8a6a3e", accent="#5a4228", belly="#c8a87a", eye="#101010", pattern="feathers", beak=True, neck=True), group=(1, 3))
c("rust_monster", "Rust Monster", "quadruped", 1.0, 0.9, "hostile", "overworld", CAVES[:2], 1, ["melee", "weakness"],
  ["minecraft:iron_nugget", "minecraft:copper_ingot"],
  "An armored cave insect that eats metal and smells iron through rock. Its feelers rot weapons; fight it with stone or fists. [SRD 5.2.1]",
  dict(base="#9a5a2e", accent="#6a3a1e", belly="#c8885a", eye="#101010", pattern="plates", legs=0.34, tail=True), group=(1, 2))
c("darkmantle", "Darkmantle", "flyer", 0.6, 0.5, "ambusher", "overworld", CAVES, 1, ["melee", "blindness", "area:darkness"],
  ["minecraft:ink_sac", "minecraft:string"],
  "A cave flier that hangs from the ceiling like a stalactite and drops on prey, smothering light around it. [SRD 5.2.1]",
  dict(base="#2a2e3a", accent="#14161e", belly="#4a4e5e", eye="#80a0ff", pattern="speckle", wing="#1e222e", ray=True), mode="fly", group=(1, 2))
for mid, mname, el, biomes, colors, loot in [
    ("steam_mephit", "Steam Mephit", "water", ["minecraft:warm_ocean", "minecraft:swamp", "minecraft:mangrove_swamp"], ("#d8e4ea", "#8aa8b8", "#ffffff"), ["minecraft:prismarine_crystals"]),
    ("dust_mephit", "Dust Mephit", "earth", ["minecraft:desert", "minecraft:badlands", "minecraft:eroded_badlands"], ("#a8906a", "#6a5a40", "#e0c8a0"), ["minecraft:sand", "minecraft:redstone"]),
    ("ice_mephit", "Ice Mephit", "ice", ["minecraft:snowy_slopes", "minecraft:frozen_peaks", "minecraft:ice_spikes"], ("#bfe8f4", "#7ab8d0", "#ffffff"), ["minecraft:snowball", "minecraft:blue_ice"]),
    ("magma_mephit", "Magma Mephit", "fire", ["minecraft:basalt_deltas", "minecraft:nether_wastes"], ("#5a2a1e", "#2a1410", "#ff8a30"), ["minecraft:magma_cream"]),
]:
    c(mid, mname, "flyer", 0.6, 0.8, "hostile", "nether" if el == "fire" else "overworld", biomes, 1,
      ["melee", "hit:" + el, "flee_dash"], loot,
      f"A small impish spirit of {el}. It is spiteful and fragile, and bursts into its element when it dies. [SRD 5.2.1]",
      dict(base=colors[0], accent=colors[1], belly=colors[2], eye="#fff0a0", pattern="wisp", glow=colors[2], wing=colors[1]),
      mode="fly", group=(1, 3))
c("magmin", "Magmin", "biped", 0.6, 1.0, "hostile", "nether", ["minecraft:basalt_deltas", "minecraft:crimson_forest"], 1,
  ["melee", "hit:fire", "burn"], ["minecraft:magma_cream", "minecraft:blaze_powder"],
  "A squat creature of molten stone that sets fire to whatever it touches. It is curious, not cruel. Keep it away from wood. [SRD 5.2.1]",
  dict(base="#3a2420", accent="#1e1210", belly="#ff7a2a", eye="#ffe060", pattern="cracks", glow="#ff9a30", hunch=True), group=(1, 2))
c("cockatrice", "Cockatrice", "flyer", 0.6, 0.7, "hostile", "overworld", ["minecraft:plains", "minecraft:meadow", "minecraft:savanna"], 1,
  ["melee", "slow"], ["minecraft:feather", "minecraft:egg"],
  "A lizard-tailed rooster. Its peck stiffens flesh toward stone; walk it off before the next one lands. [SRD 5.2.1]",
  dict(base="#c8a85a", accent="#7a6a2e", belly="#e8d8a0", eye="#ff3030", pattern="feathers", beak=True, crest=True, wing="#8a7a3e"),
  mode="fly", group=(1, 2))
c("worg", "Worg", "quadruped", 1.3, 1.4, "hostile", "overworld", ["minecraft:taiga", "minecraft:old_growth_spruce_taiga", "minecraft:snowy_taiga"], 1,
  ["melee", "charge"], ["minecraft:leather", "minecraft:bone"],
  "A huge, cunning wolf that hunts in packs and remembers faces. A lone traveler at night is its favorite prey. [SRD 5.2.1]",
  dict(base="#3a3430", accent="#1e1a18", belly="#6a5e54", eye="#ffcc40", pattern="shag", snout=True, ears=True, tail=True, legs=0.42),
  group=(2, 4))
c("ankheg", "Ankheg", "quadruped", 1.6, 1.0, "ambusher", "overworld", ["minecraft:plains", "minecraft:sunflower_plains", "minecraft:savanna"], 2,
  ["melee", "lunge", "poison"], ["minecraft:leather", "minecraft:bone"],
  "A burrowing insect as long as a cart. It bursts up through farmland and spits acid. Fresh mounds of soil mean it is close. [SRD 5.2.1]",
  dict(base="#6a5a2e", accent="#3a321a", belly="#9a8a5a", eye="#101010", pattern="plates", legs=0.3, longfront=True, eyes=2), group=(1, 1))
c("gelatinous_cube", "Gelatinous Cube", "blob", 1.6, 1.6, "ambusher", "overworld", CAVES[:2], 2, ["melee", "slow", "poison"],
  ["minecraft:slime_ball", "minecraft:gold_nugget", "minecraft:bone"],
  "A clear cube that sweeps cave passages clean and swallows what it finds. Bones and coins hang inside it. Look for a wall that wobbles. [SRD 5.2.1]",
  dict(base="#7ad8b8", accent="#4a9a80", belly="#b8f4e0", eye="#e8fff8", pattern="plain", glow="#9af0d0", shell=True), group=(1, 1))
c("ochre_jelly", "Ochre Jelly", "blob", 1.2, 0.6, "hostile", "overworld", CAVES, 2, ["melee", "poison", "slow"],
  ["minecraft:slime_ball", "minecraft:honeycomb"],
  "A yellow jelly that slides under doors and digests flesh. Hard blows split it into smaller jellies, so fire works better than blades. [SRD 5.2.1]",
  dict(base="#c8a030", accent="#8a6a1e", belly="#e8c860", eye="#fff0a0", pattern="mottle", glow="#ffd860"), group=(1, 1))
c("ettercap", "Ettercap", "biped", 0.8, 1.7, "hostile", "overworld", ["minecraft:dark_forest", "minecraft:old_growth_birch_forest"], 2,
  ["melee", "poison", "slow"], ["minecraft:string", "minecraft:spider_eye", "minecraft:cobweb"],
  "A hunched spider-keeper that lays web traps between trees and herds giant spiders. Burn the webs before you walk through. [SRD 5.2.1]",
  dict(base="#4a3e2e", accent="#2a221a", belly="#7a6a4e", eye="#ff5050", pattern="speckle", hunch=True, longarms=True, eyes=4), group=(1, 1))
c("death_dog", "Death Dog", "quadruped", 1.1, 1.0, "hostile", "overworld", ["minecraft:desert", "minecraft:badlands"], 2,
  ["melee", "weakness", "charge"], ["minecraft:bone", "minecraft:leather"],
  "A two-headed desert hound whose bite carries a wasting sickness. It hunts in pairs. [SRD 5.2.1]",
  dict(base="#5a4232", accent="#2e221a", belly="#8a6a52", eye="#ff3020", pattern="mottle", snout=True, ears=True, tail=True, legs=0.4),
  group=(1, 2))
c("harpy", "Harpy", "flyer", 0.8, 1.6, "hostile", "overworld", ["minecraft:stony_shore", "minecraft:windswept_hills", "minecraft:stony_peaks"], 2,
  ["melee", "slow", "swoop"], ["minecraft:feather"],
  "A winged cliff hunter whose song pulls you toward the edge. Cover your ears and keep your back to the rock. [SRD 5.2.1]",
  dict(base="#7a6a5a", accent="#4a3e32", belly="#c8b8a0", eye="#ffd040", pattern="feathers", wing="#5a4a3a", crest=True),
  mode="fly", group=(1, 3))
c("hippogriff", "Hippogriff", "flyer", 1.4, 1.6, "neutral", "overworld", ["minecraft:meadow", "minecraft:windswept_hills", "minecraft:cherry_grove"], 2,
  ["melee", "swoop"], ["minecraft:feather", "minecraft:leather"],
  "Half eagle, half horse. Hippogriffs nest on high meadows and only fight to protect their young. [SRD 5.2.1]",
  dict(base="#a88a5a", accent="#6a5232", belly="#e0d0b0", eye="#101010", pattern="feathers", wing="#8a6a42", beak=True),
  mode="fly", group=(1, 2))
c("griffon", "Griffon", "flyer", 1.6, 1.7, "hostile", "overworld", ["minecraft:jagged_peaks", "minecraft:stony_peaks", "minecraft:windswept_gravelly_hills"], 2,
  ["melee", "swoop", "push"], ["minecraft:feather", "minecraft:leather"],
  "An eagle-headed lion that hunts horses and lone riders from mountain eyries. Its dive comes from above and behind. [SRD 5.2.1]",
  dict(base="#b89a5a", accent="#7a5e2e", belly="#e8d8b0", eye="#ffb020", pattern="feathers", wing="#9a7a42", beak=True, tail=True),
  mode="fly", group=(1, 2))
c("gargoyle", "Gargoyle", "flyer", 0.9, 1.6, "ambusher", "overworld", ["minecraft:stony_peaks", "minecraft:windswept_hills", "minecraft:dripstone_caves"], 2,
  ["melee", "hit:earth"], ["minecraft:cobblestone", "minecraft:flint"],
  "A stone-skinned flier that sits as still as a carving for days before it moves. If an outcrop seems to watch you, it is. [SRD 5.2.1]",
  dict(base="#6a6a6e", accent="#3e3e42", belly="#8a8a8e", eye="#ff6030", pattern="cracks", wing="#4a4a4e", horns="crown", hornc="#3a3a3e"),
  mode="fly", group=(1, 2))
c("awakened_tree", "Awakened Tree", "biped", 1.6, 3.2, "guardian", "overworld", ["minecraft:old_growth_birch_forest", "minecraft:old_growth_pine_taiga"], 2,
  ["melee", "push", "area:earth"], ["minecraft:oak_log", "minecraft:stick"],
  "An old tree that a Tao current woke into motion. It is slow and patient, and furious with anyone holding an axe. [SRD 5.2.1]",
  dict(base="#5a4228", accent="#3a2a18", belly="#4e6a2e", eye="#c8e060", pattern="bark", moss=True, longarms=True, bulky=True), group=(1, 1), weight=2)
c("owlbear", "Owlbear", "quadruped", 1.6, 1.8, "hostile", "overworld", ["minecraft:forest", "minecraft:dark_forest", "minecraft:old_growth_spruce_taiga"], 3,
  ["melee", "charge", "push"], ["minecraft:feather", "minecraft:leather", "minecraft:beef"],
  "Bear strength with an owl's head and hunting sense. It is never not hungry. Climbing does not save you. [SRD 5.2.1]",
  dict(base="#6a5232", accent="#3e2e1a", belly="#a88a5e", eye="#ffb020", pattern="feathers", beak=True, bulky=True, legs=0.38, ears=True),
  group=(1, 1))
c("basilisk", "Basilisk", "quadruped", 1.6, 0.9, "hostile", "overworld", CAVES[:2] + ["minecraft:badlands"], 3,
  ["melee", "slow", "weakness"], ["minecraft:leather", "minecraft:stone"],
  "A low, eight-legged lizard whose gaze stiffens flesh. Its lair is full of statues that were once visitors. Don't hold its eyes. [SRD 5.2.1]",
  dict(base="#4a5a3a", accent="#2a3a1e", belly="#8a9a6a", eye="#ffe040", pattern="scales", legs=0.26, tail=True, ridge=6, snout=True),
  group=(1, 1))
c("manticore", "Manticore", "flyer", 1.7, 1.7, "hostile", "overworld", ["minecraft:badlands", "minecraft:wooded_badlands", "minecraft:windswept_savanna"], 3,
  ["melee", "hit:earth", "swoop", "push"], ["minecraft:leather", "minecraft:arrow"],
  "A winged lion with a tail full of spikes it fires like arrows. Stay close or stay behind cover. [SRD 5.2.1]",
  dict(base="#a85a32", accent="#6a321a", belly="#d89a6a", eye="#ff3020", pattern="shag", wing="#7a3e22", tail=True, horns="crown", hornc="#3a2a1e"),
  mode="fly", group=(1, 1), weight=2)
c("winter_wolf", "Winter Wolf", "quadruped", 1.6, 1.6, "hostile", "overworld", ["minecraft:snowy_plains", "minecraft:snowy_taiga", "minecraft:ice_spikes", "minecraft:frozen_peaks"], 3,
  ["melee", "hit:ice", "area:ice"], ["minecraft:leather", "minecraft:snowball"],
  "A great white wolf whose breath freezes. It hunts the edges of blizzards. Stay out of the cone of its exhale. [SRD 5.2.1]",
  dict(base="#e8eef2", accent="#a8b8c4", belly="#ffffff", eye="#60c8ff", pattern="shag", glow="#a8e8ff", snout=True, ears=True, tail=True, legs=0.44),
  group=(1, 2))
c("bulette", "Bulette", "quadruped", 2.0, 1.6, "hostile", "overworld", ["minecraft:plains", "minecraft:windswept_hills", "minecraft:savanna"], 3,
  ["melee", "charge", "area:earth", "push"], ["minecraft:leather", "minecraft:iron_nugget"],
  "The landshark: an armored burrower that leaps up out of the ground under its prey. The earth trembles before it breaks the surface. [SRD 5.2.1]",
  dict(base="#5a6a7a", accent="#3a4452", belly="#a8a890", eye="#101010", pattern="plates", ridge=6, bulky=True, legs=0.3, snout=True),
  group=(1, 1), weight=2)
c("phase_spider", "Phase Spider", "quadruped", 1.6, 1.1, "ambusher", "overworld", ["minecraft:deep_dark", "minecraft:dark_forest"], 3,
  ["melee", "poison", "flee_dash"], ["minecraft:string", "minecraft:spider_eye", "minecraft:ender_pearl"],
  "A spider that steps half out of the world, bites and steps back in. Its webs seem to hang in nothing. [SRD 5.2.1]",
  dict(base="#3a4a6a", accent="#1e2840", belly="#6a7ab0", eye="#a0e0ff", pattern="speckle", glow="#80c0ff", legs=0.5, abdomen=True, eyes=4),
  group=(1, 1))
c("shambling_mound", "Shambling Mound", "blob", 1.6, 1.6, "ambusher", "overworld", ["minecraft:swamp", "minecraft:mangrove_swamp"], 3,
  ["melee", "slow", "area:earth"], ["minecraft:vine", "minecraft:moss_block", "minecraft:bone_meal"],
  "A heap of rotting plants that walks. It engulfs its prey, and lightning makes it stronger, not weaker. [SRD 5.2.1]",
  dict(base="#3e4a2a", accent="#26301a", belly="#5a6a3a", eye="#c8f060", pattern="bark", moss=True, glow="#a8e040"), group=(1, 1))
c("fire_elemental", "Fire Elemental", "biped", 1.2, 2.2, "hostile", "nether", ["minecraft:basalt_deltas", "minecraft:nether_wastes"], 3,
  ["melee", "hit:fire", "area:fire", "burn"], ["minecraft:blaze_powder", "minecraft:magma_cream"],
  "A living blaze that a strong fire current gave a body. It leaves burning ground behind it. Water is the only safe road. [SRD 5.2.1]",
  dict(base="#ff6a1a", accent="#c83a10", belly="#ffd060", eye="#ffffff", pattern="wisp", glow="#ffb040", wisp=True), group=(1, 1), weight=2)
c("water_elemental", "Water Elemental", "blob", 1.6, 1.8, "neutral", "overworld", ["minecraft:ocean", "minecraft:deep_ocean", "minecraft:river"], 3,
  ["melee", "hit:water", "push", "slow"], ["minecraft:prismarine_crystals", "minecraft:kelp"],
  "A wave with a will. It drowns what it engulfs and freezes solid in hard cold. [SRD 5.2.1]",
  dict(base="#2a6ad8", accent="#1a4290", belly="#8ad0ff", eye="#e0f8ff", pattern="wisp", glow="#7ac8ff", shell=True), mode="swim", group=(1, 1), weight=2)
c("earth_elemental", "Earth Elemental", "biped", 1.6, 2.4, "guardian", "overworld", ["minecraft:stony_peaks", "minecraft:dripstone_caves"], 3,
  ["melee", "hit:earth", "area:earth", "push"], ["minecraft:cobblestone", "minecraft:iron_nugget", "minecraft:raw_copper"],
  "Living stone that moves through rock as easily as through air. It rises out of the walls of deep caves. [SRD 5.2.1]",
  dict(base="#7a6a52", accent="#4a3e2e", belly="#a8906a", eye="#ffcc60", pattern="columns", glow="#e0a040", bulky=True, shoulders=True),
  group=(1, 1), weight=2)
c("air_elemental", "Air Elemental", "flyer", 1.2, 2.0, "hostile", "overworld", ["minecraft:windswept_hills", "minecraft:jagged_peaks", "minecraft:stony_peaks"], 3,
  ["melee", "hit:wind", "area:wind", "push"], ["minecraft:feather", "minecraft:breeze_rod"],
  "A whirlwind that thinks. It throws travelers off ridges and is gone before the dust settles. [SRD 5.2.1]",
  dict(base="#dfe8ee", accent="#a8b8c4", belly="#ffffff", eye="#c8f0ff", pattern="wisp", glow="#e8f8ff", wisp=True, wing="#c8d8e0"),
  mode="fly", group=(1, 1), weight=2)
c("xorn", "Xorn", "blob", 1.2, 1.2, "neutral", "overworld", ["minecraft:deep_dark", "minecraft:dripstone_caves"], 3,
  ["melee", "hit:earth"], ["minecraft:raw_iron", "minecraft:raw_gold", "minecraft:emerald"],
  "A three-armed stone eater that swims through rock and smells gems. Carry ore and it will follow you, bargaining in grinding sounds. [SRD 5.2.1]",
  dict(base="#7a5e4a", accent="#4a3828", belly="#a88a6a", eye="#ffe060", pattern="cracks", glow="#d0a050"), group=(1, 1), weight=2)
c("otyugh", "Otyugh", "blob", 1.6, 1.4, "hostile", "overworld", ["minecraft:swamp", "minecraft:mangrove_swamp"], 3,
  ["melee", "poison", "push"], ["minecraft:rotten_flesh", "minecraft:bone_meal"],
  "A filth-eating mound with lashing tentacles and a mouth full of disease. It lairs in fetid water, and the stench warns you first. [SRD 5.2.1]",
  dict(base="#5a5a3a", accent="#3a3a22", belly="#8a8a5a", eye="#e0ff60", pattern="mottle"), group=(1, 1), weight=2)
c("troll", "Troll", "biped", 1.3, 2.7, "hostile", "overworld", ["minecraft:swamp", "minecraft:dark_forest", "minecraft:taiga"], 3,
  ["melee", "push"], ["minecraft:leather", "minecraft:rotten_flesh", "minecraft:bone"],
  "A gaunt, long-armed brute whose wounds close while you watch. Only fire stops the healing. [SRD 5.2.1]",
  dict(base="#4a6a3e", accent="#2a3e22", belly="#7a8a5a", eye="#ffcc20", pattern="mottle", hunch=True, longarms=True), group=(1, 1), weight=2)
c("chimera", "Chimera", "flyer", 2.0, 1.9, "hostile", "overworld", ["minecraft:badlands", "minecraft:wooded_badlands", "minecraft:jagged_peaks"], 4,
  ["melee", "hit:fire", "area:fire", "swoop", "push"], ["minecraft:leather", "minecraft:blaze_powder", "minecraft:feather"],
  "Lion, goat and wyrm-like beast in one winged body. It breathes fire as it dives. It is not Dragonkind. [SRD 5.2.1]",
  dict(base="#a8743e", accent="#6a4222", belly="#d8a870", eye="#ff4020", pattern="scales", wing="#7a3e22", horns="crown", hornc="#3a2a1e", tail=True),
  mode="fly", group=(1, 1), weight=1)
c("hydra", "Hydra", "serpent", 2.8, 1.6, "hostile", "overworld", ["minecraft:swamp", "minecraft:mangrove_swamp"], 4,
  ["melee", "lunge", "hit:water", "push"], ["minecraft:leather", "minecraft:prismarine_shard", "minecraft:bone"],
  "A many-necked swamp serpent. Cut one head and it grows more, so burn the stumps. It is not Dragonkind. [SRD 5.2.1]",
  dict(base="#3e6a4a", accent="#22402a", belly="#8ab89a", eye="#ffe040", pattern="scales", jaw=True, hood=True, crest=True),
  mode="swim", group=(1, 1), weight=1)
c("treant", "Treant", "biped", 2.4, 4.6, "guardian", "overworld", ["minecraft:old_growth_spruce_taiga", "minecraft:old_growth_pine_taiga", "minecraft:dark_forest"], 4,
  ["melee", "push", "area:earth"], ["minecraft:spruce_log", "minecraft:moss_block", "minecraft:bone_meal"],
  "An ancient tree-shepherd that guards old growth. It hurls stones at loggers and can wake the trees around it. [SRD 5.2.1]",
  dict(base="#4a3a26", accent="#2e2416", belly="#3e5a26", eye="#e0f080", pattern="bark", moss=True, longarms=True, bulky=True, shoulders=True),
  group=(1, 1), weight=1)
c("behir", "Behir", "serpent", 3.4, 1.4, "hostile", "overworld", ["minecraft:jagged_peaks", "minecraft:stony_peaks", "minecraft:dripstone_caves"], 5,
  ["melee", "lunge", "hit:lightning", "area:lightning", "push"], ["minecraft:copper_ingot", "minecraft:leather", "minecraft:lightning_rod"],
  "A blue, many-legged serpent that crawls cliffs and swallows its prey whole. Its lightning breath forks along stone. It is not Dragonkind. [SRD 5.2.1]",
  dict(base="#2e4a8a", accent="#1a2a52", belly="#8aa8e0", eye="#fff060", pattern="bands", glow="#9ac8ff", jaw=True, crest=True),
  group=(1, 1), weight=1)
c("purple_worm", "Purple Worm", "serpent", 4.0, 2.0, "hostile", "overworld", ["minecraft:desert", "minecraft:badlands", "minecraft:deep_dark"], 5,
  ["melee", "lunge", "poison", "area:earth", "push"], ["minecraft:leather", "minecraft:raw_gold", "minecraft:diamond"],
  "A worm as wide as a house that bores through bedrock and swallows whole caravans. Its tail stinger kills what its mouth misses. [SRD 5.2.1]",
  dict(base="#6a2e7a", accent="#3e1a4a", belly="#a86ab8", eye="#ffd0ff", pattern="bands", jaw=True), group=(1, 1), weight=1)
c("roc", "Roc", "flyer", 3.6, 2.6, "hostile", "overworld", ["minecraft:jagged_peaks", "minecraft:frozen_peaks", "minecraft:stony_peaks"], 5,
  ["melee", "swoop", "push", "hit:wind"], ["minecraft:feather", "minecraft:beef"],
  "A bird big enough to carry off a whale. A roc's shadow crossing the peaks means it is time to find a cave. [SRD 5.2.1]",
  dict(base="#7a5a3a", accent="#4a3420", belly="#c8a87a", eye="#ffb020", pattern="feathers", wing="#5a3e26", beak=True),
  mode="fly", group=(1, 1), weight=1)

# The dead (GOD/Noxys, 26 Dec 2026: undead are a species of their own). It is never spawned: a zombie that feeds becomes one,
# see docs/EVOLUTIONS.md. tools/generate_ghoul.py draws it. Keep it last, so the others keep their seeds.
c("ghoul", "Ghoul", "biped", 0.6, 1.95, "hostile", "overworld", [], 2, ["melee", "pounce", "paralyze", "eats_people"],
  ["minecraft:rotten_flesh", "minecraft:bone"],
  "A corpse that has eaten often enough to stop rotting. It is quick and patient, and its claws lock your muscles. Sunlight no longer burns it. [SRD 5.2.1]",
  dict(base="#8b8590", accent="#4e4654", belly="#a8a0a4", eye="#f0c860"), spawns=False, art=False)

# Provisional balance by tier (delegated; see issue #1).
HEALTH = {1: 8, 2: 18, 3: 34, 4: 70, 5: 180}
DAMAGE = {1: 2, 2: 4, 3: 6, 4: 9, 5: 14}
ARMOR = {1: 0, 2: 2, 3: 4, 4: 8, 5: 14}
TAO = {1: 25, 2: 70, 3: 160, 4: 420, 5: 1200}
WEIGHT = {1: 10, 2: 6, 3: 4, 4: 2, 5: 1}

# ---------------------------------------------------------------------------------------------------------------
# Geometry builders (1 unit = 1 pixel = 1/16 block; creature faces -Z; feet at y = 0)
# ---------------------------------------------------------------------------------------------------------------
class Geo:
    def __init__(self):
        self.bones = []; self.cubes = []  # cubes: (bone, origin, size, role)
    def bone(self, name, parent, pivot, rotation=None):
        b = {"name": name, "pivot": [round(v, 2) for v in pivot], "cubes": []}
        if parent: b["parent"] = parent
        if rotation: b["rotation"] = rotation
        self.bones.append(b); return name
    def cube(self, bone, origin, size, role="body", rotation=None, pivot=None):
        size = [max(1, int(round(s))) for s in size]
        origin = [round(o, 2) for o in origin]
        self.cubes.append(dict(bone=bone, origin=origin, size=size, role=role, rotation=rotation, pivot=pivot))

def box(cx, y0, cz, sx, sy, sz):
    """Origin of a cube centred on cx/cz with its bottom at y0."""
    return [cx - sx / 2, y0, cz - sz / 2]

def quadruped(g, cr):
    L = cr["look"]; W, H = cr["w"] * 16, cr["h"] * 16
    legf = L.get("legs", 0.38)
    leg_h = max(2, H * legf)
    body_h = max(3, H * (0.42 if not L.get("bulky") else 0.5))
    body_w = max(3, W * 0.62)
    body_l = max(5, W * (1.25 if not L.get("bulky") else 1.1))
    if L.get("neck"): body_l *= 0.95
    leg_t = max(1.5, min(body_w * 0.36, W * 0.2 * (1.3 if L.get("bulky") else 1)))
    g.bone("root", None, [0, 0, 0])
    g.bone("body", "root", [0, leg_h + body_h / 2, 0])
    g.cube("body", box(0, leg_h, 0, body_w, body_h, body_l), [body_w, body_h, body_l], "body")
    if L.get("abdomen"):
        g.cube("body", box(0, leg_h + body_h * 0.15, body_l / 2 + body_l * 0.35, body_w * 1.15, body_h * 1.1, body_l * 0.7),
               [body_w * 1.15, body_h * 1.1, body_l * 0.7], "body")
    # Ridge spikes along the spine.
    for i in range(L.get("ridge", 0)):
        z = -body_l / 2 + (i + 0.5) * body_l / L["ridge"]
        s = max(1, body_h * 0.28)
        g.cube("body", box(0, leg_h + body_h, z, 1, s, max(1, s * 0.8)), [1, s, max(1, s * 0.8)], "ridge")
    # Head: on a neck for tall grazers, low and forward otherwise.
    head_s = max(3, min(body_w * 0.95, H * 0.38))
    head_l = head_s * (1.25 if L.get("snout") or L.get("jawbig") else 1.0)
    if L.get("neck"):
        ny = leg_h + body_h * 0.8
        g.bone("neck", "body", [0, ny, -body_l / 2 + 1], [-25, 0, 0])
        nl = max(3, H * 0.32)
        g.cube("neck", box(0, ny - 1, -body_l / 2 - 1, head_s * 0.5, nl, head_s * 0.5), [head_s * 0.5, nl, head_s * 0.5], "body")
        hy = ny + nl - 1; hz = -body_l / 2 - 1
        g.bone("head", "neck", [0, hy, hz], [25, 0, 0])
    else:
        hy = leg_h + body_h * 0.55; hz = -body_l / 2
        g.bone("head", "body", [0, hy, hz])
    g.cube("head", [-head_s / 2, hy - head_s * 0.4, hz - head_l], [head_s, head_s, head_l], "head")
    if L.get("snout"):
        sn = max(2, head_s * 0.5)
        g.cube("head", [-sn / 2, hy - head_s * 0.4, hz - head_l - sn * 0.6], [sn, sn * 0.8, sn * 0.6 + 1], "snout")
    if L.get("jawbig"):
        g.cube("head", [-head_s * 0.45, hy - head_s * 0.65, hz - head_l * 1.05], [head_s * 0.9, head_s * 0.35, head_l * 0.95], "accent")
    if L.get("tusks"):
        for sx in (-1, 1):
            g.cube("head", [sx * head_s * 0.32 - 0.5, hy - head_s * 0.45, hz - head_l - 1.5], [1, 2, 2], "horn")
    if L.get("ears"):
        el = 3 if L.get("ears") != "long" else max(3, head_s * 0.9)
        for sx in (-1, 1):
            g.cube("head", [sx * head_s * 0.3 - 0.5, hy + head_s * 0.6, hz - head_l * 0.4], [1, el, 2], "accent")
    hk = L.get("horns")
    if hk:
        hs = max(2, head_s * (0.8 if hk in ("antler", "crown") else 0.6))
        for sx in (-1, 1):
            x = sx * head_s * 0.35
            if hk == "curl":
                g.cube("head", [x - 1, hy + head_s * 0.45, hz - head_l * 0.5], [2, 2, 3], "horn")
                g.cube("head", [x + sx * 1 - 1, hy + head_s * 0.25, hz - head_l * 0.2], [2, 3, 2], "horn")
            elif hk == "crystal":
                g.cube("head", [x - 1, hy + head_s * 0.5, hz - head_l * 0.6], [2, hs, 2], "horn")
                g.cube("head", [x + sx * 1.5 - 0.5, hy + head_s * 0.5 + hs * 0.6, hz - head_l * 0.6], [1, hs * 0.6, 1], "horn")
            elif hk == "antler":
                g.cube("head", [x - 0.5, hy + head_s * 0.5, hz - head_l * 0.5], [1, hs, 1], "horn")
                g.cube("head", [x + sx * 1 - 0.5, hy + head_s * 0.5 + hs * 0.5, hz - head_l * 0.5 - 2], [1, 1, 4], "horn")
                g.cube("head", [x + sx * 2 - 0.5, hy + head_s * 0.5 + hs, hz - head_l * 0.5], [1, hs * 0.6, 1], "horn")
                g.cube("head", [x + sx * 0.5 - 0.5, hy + head_s * 0.5 + hs, hz - head_l * 0.5 + 1], [1, hs * 0.5, 1], "horn")
            elif hk == "crown":
                g.cube("head", [x - 1, hy + head_s * 0.45, hz - head_l * 0.4], [2, hs, 3], "horn")
                g.cube("head", [x + sx * 2 - 1, hy + head_s * 0.3, hz - head_l * 0.1], [2, hs * 0.7, 2], "horn")
    # Legs.
    fz = -body_l / 2 + leg_t * 0.8; bz = body_l / 2 - leg_t * 0.8
    lx = body_w / 2 - leg_t / 2
    for name, x, z in (("leg_fl", -lx, fz), ("leg_fr", lx, fz), ("leg_bl", -lx, bz), ("leg_br", lx, bz)):
        h = leg_h * (1.25 if L.get("longfront") and name.startswith("leg_f") else 1)
        g.bone(name, "body", [x, leg_h, z])
        g.cube(name, [x - leg_t / 2, leg_h - h, z - leg_t / 2], [leg_t, h, leg_t], "leg")
    if L.get("eyes") == 4: pass
    if L.get("tail"):
        tl = max(3, body_l * 0.4)
        g.bone("tail", "body", [0, leg_h + body_h * 0.8, body_l / 2], [-30 if not L.get("bulky") else -10, 0, 0])
        t = max(1, body_h * 0.22)
        g.cube("tail", [-t / 2, leg_h + body_h * 0.8 - t / 2, body_l / 2], [t, t, tl], "accent")

def biped(g, cr):
    L = cr["look"]; W, H = cr["w"] * 16, cr["h"] * 16
    leg_h = H * 0.38; torso_h = H * 0.36; head_s = max(4, H * 0.2 * (0.8 if L.get("bulky") else 1))
    torso_w = W * (0.75 if L.get("bulky") else 0.62); torso_d = max(3, W * 0.42)
    leg_t = max(2, torso_w * 0.36); arm_t = max(2, torso_w * (0.3 if not L.get("bulky") else 0.34))
    g.bone("root", None, [0, 0, 0])
    g.bone("body", "root", [0, leg_h, 0], [12, 0, 0] if L.get("hunch") else None)
    g.cube("body", box(0, leg_h, 0, torso_w, torso_h, torso_d), [torso_w, torso_h, torso_d], "body")
    if L.get("shoulders"):
        for sx in (-1, 1):
            x0 = sx * torso_w / 2 - (arm_t * 1.4 if sx < 0 else 0)
            g.cube("body", [x0, leg_h + torso_h * 0.78, -torso_d * 0.6], [arm_t * 1.4, torso_h * 0.3, torso_d * 1.2], "accent")
    if L.get("moss"):
        g.cube("body", box(0, leg_h + torso_h, 0, torso_w * 0.9, 2, torso_d * 0.9), [torso_w * 0.9, 2, torso_d * 0.9], "moss")
    hy = leg_h + torso_h
    g.bone("head", "body", [0, hy, 0])
    g.cube("head", box(0, hy, -0.5, head_s, head_s, head_s), [head_s, head_s, head_s], "head")
    if L.get("halo"):
        hr = head_s * 0.9
        g.cube("head", box(0, hy + head_s + 2, 0, hr * 2, 1, 1), [hr * 2, 1, 1], "glow")
    arm_l = H * (0.46 if L.get("longarms") else 0.36)
    for name, sx in (("arm_l", -1), ("arm_r", 1)):
        x = sx * (torso_w / 2 + arm_t / 2)
        g.bone(name, "body", [x, hy - 1, 0])
        g.cube(name, [x - arm_t / 2, hy - 1 - arm_l, -arm_t / 2], [arm_t, arm_l, arm_t], "limb")
    for name, sx in (("leg_l", -1), ("leg_r", 1)):
        x = sx * (torso_w / 2 - leg_t / 2)
        g.bone(name, "root", [x, leg_h, 0])
        g.cube(name, [x - leg_t / 2, 0, -leg_t / 2], [leg_t, leg_h, leg_t], "leg")

def serpent(g, cr):
    L = cr["look"]; W, H = cr["w"] * 16, cr["h"] * 16
    n = 5; seg_l = W * 1.6 / n
    thick = max(2, H * 0.55); width = max(2, H * 0.6)
    y0 = 0 if cr["mode"] != "swim" else H * 0.15
    g.bone("root", None, [0, 0, 0])
    prev = "root"; z = -W * 0.8
    g.bone("head", "root", [0, y0 + thick / 2, z])
    hs = width * 1.15
    g.cube("head", [-hs / 2, y0, z - seg_l * 0.9], [hs, thick * 1.05, seg_l * 0.95], "head")
    if L.get("jaw"):
        g.cube("head", [-hs * 0.45, y0 - 0.5, z - seg_l * 1.0], [hs * 0.9, max(1, thick * 0.3), seg_l * 0.7], "accent")
    if L.get("hood"):
        g.cube("head", [-hs, y0 + thick * 0.2, z - 1], [hs * 2, thick * 0.9, 1], "accent")
    if L.get("crest"):
        g.cube("head", [-0.5, y0 + thick, z - seg_l * 0.6], [1, max(2, thick * 0.6), seg_l * 0.9], "glow")
    prev = "root"
    for i in range(n):
        f = 1 - i * 0.13
        name = f"seg{i}"
        g.bone(name, prev, [0, y0 + thick / 2, z])
        sw, st = width * f, thick * f
        g.cube(name, [-sw / 2, y0 + (thick - st) / 2, z], [sw, st, seg_l + 0.5], "body")
        if L.get("fins") and i in (0, 2):
            g.cube(name, [-0.5, y0 + (thick + st) / 2, z + 1], [1, max(1, st * 0.6), seg_l * 0.7], "glow" if L.get("glow") else "accent")
        if L.get("legs4") and i in (0, 3):
            for sx in (-1, 1):
                g.cube(name, [sx * (sw / 2 + 1) - 1, y0 - 0.5, z + 1], [2, max(1, st * 0.6), 2], "leg")
        prev = name; z += seg_l
    g.bone("tail", prev, [0, y0 + thick / 2, z])
    g.cube("tail", [-width * 0.18, y0 + thick * 0.35, z], [max(1, width * 0.36), max(1, thick * 0.3), seg_l * 1.1], "accent")

def flyer(g, cr):
    L = cr["look"]; W, H = cr["w"] * 16, cr["h"] * 16
    g.bone("root", None, [0, 0, 0])
    if L.get("ray"):
        bw, bh, bl = W * 0.42, max(2, H * 0.35), W * 0.7
    elif L.get("wisp"):
        bw, bh, bl = W * 0.5, H * 0.5, W * 0.5
    else:
        bw, bh, bl = max(2, W * 0.32), max(2, H * 0.4), max(3, W * 0.55)
    by = H * 0.3
    g.bone("body", "root", [0, by + bh / 2, 0])
    g.cube("body", box(0, by, 0, bw, bh, bl), [bw, bh, bl], "body")
    if L.get("insect"):
        g.cube("body", box(0, by - bh * 0.1, bl * 0.75, bw * 0.85, bh * 0.9, bl * 0.8), [bw * 0.85, bh * 0.9, bl * 0.8], "accent")
    if L.get("wisp"):
        g.cube("body", box(0, by - bh * 0.6, bl * 0.2, bw * 0.5, bh * 0.6, bw * 0.5), [bw * 0.5, bh * 0.6, bw * 0.5], "glow")
    hs = max(2, bw * (0.75 if not L.get("ray") else 0.5))
    g.bone("head", "body", [0, by + bh / 2, -bl / 2])
    if not L.get("wisp"):
        g.cube("head", [-hs / 2, by + bh * 0.2, -bl / 2 - hs], [hs, hs, hs], "head")
        if L.get("beak"):
            g.cube("head", [-hs * 0.2, by + bh * 0.25, -bl / 2 - hs - hs * 0.5], [max(1, hs * 0.4), max(1, hs * 0.3), max(1, hs * 0.5)], "horn")
        if L.get("crest"):
            g.cube("head", [-0.5, by + bh * 0.2 + hs, -bl / 2 - hs * 0.8], [1, max(2, hs * 0.6), hs * 1.4], "glow")
    else:
        g.cube("head", [-bw * 0.3, by + bh * 0.25, -bl / 2 - 0.5], [bw * 0.6, bh * 0.5, 1], "head")
    span = W * (0.55 if not L.get("ray") else 0.48)
    wl = bl * (0.8 if not L.get("ray") else 0.9)
    for name, sx in (("wing_l", -1), ("wing_r", 1)):
        x = sx * bw / 2
        g.bone(name, "body", [x, by + bh * 0.8, 0])
        g.cube(name, [x if sx > 0 else x - span, by + bh * 0.8 - 0.5, -wl / 2], [span, 1, wl], "wing")
    if not L.get("wisp") and not L.get("insect"):
        g.bone("tail", "body", [0, by + bh / 2, bl / 2])
        tl = max(2, bl * (0.5 if not L.get("ray") else 1.0))
        g.cube("tail", [-max(1, bw * 0.15), by + bh * 0.35, bl / 2], [max(1, bw * 0.3), 1, tl], "accent")

def blob(g, cr):
    L = cr["look"]; W, H = cr["w"] * 16, cr["h"] * 16
    g.bone("root", None, [0, 0, 0])
    g.bone("body", "root", [0, 0, 0])
    g.cube("body", box(0, 0, 0, W * 0.6, H * 0.45, W * 1.1), [W * 0.6, H * 0.45, W * 1.1], "belly")
    if L.get("shell"):
        g.cube("body", box(0, H * 0.4, W * 0.08, W * 0.55, H * 0.45, W * 0.6), [W * 0.55, H * 0.45, W * 0.6], "body")
    g.bone("head", "body", [0, H * 0.3, -W * 0.5])
    g.cube("head", box(0, H * 0.15, -W * 0.6, W * 0.42, H * 0.32, W * 0.3), [W * 0.42, H * 0.32, W * 0.3], "head")
    for sx in (-1, 1):
        g.cube("head", [sx * W * 0.12 - 0.5, H * 0.45, -W * 0.65], [1, max(2, H * 0.3), 1], "glow")

RIGS = dict(quadruped=quadruped, biped=biped, serpent=serpent, flyer=flyer, blob=blob)

# ---------------------------------------------------------------------------------------------------------------
# Texture: shelf-pack box UVs, paint each face with a lit ramp, pattern and eyes.
# ---------------------------------------------------------------------------------------------------------------
def hexrgb(h):
    h = h.lstrip("#"); return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], dtype=float)

def pack(cubes):
    tw = 64
    while True:
        x = y = row = 0; ok = True
        for cb in cubes:
            sx, sy, sz = cb["size"]
            w, h = 2 * (sx + sz), sz + sy
            if w > tw: ok = False; break
            if x + w > tw: x = 0; y += row; row = 0
            cb["uv"] = [x, y]; x += w; row = max(row, h)
        th = y + row
        if ok and th <= tw: return tw, tw
        tw *= 2

def paint(cr, cubes, tw, th, seed):
    L = cr["look"]; rnd = np.random.default_rng(seed)
    img = np.zeros((th, tw, 4), dtype=float)
    base, acc, belly, eye = hexrgb(L["base"]), hexrgb(L["accent"]), hexrgb(L["belly"]), hexrgb(L["eye"])
    glow = hexrgb(L.get("glow", L["belly"])); wing = hexrgb(L.get("wing", L["accent"])); hornc = hexrgb(L.get("hornc", "#d8d0b8"))
    pat = L.get("pattern", "plain")
    for cb in cubes:
        sx, sy, sz = cb["size"]; u, v = cb["uv"]; role = cb["role"]
        col = {"body": base, "head": base, "leg": base * 0.85 + acc * 0.15, "limb": base * 0.9 + acc * 0.1,
               "accent": acc, "ridge": acc, "horn": hornc, "glow": glow, "wing": wing, "belly": belly,
               "snout": base * 0.7 + belly * 0.3, "moss": hexrgb("#5e7a34")}[role]
        faces = {  # name: (x, y, w, h, light)
            "up": (u + sz, v, sx, sz, 1.18), "down": (u + sz + sx, v, sx, sz, 0.6),
            "north": (u + sz, v + sz, sx, sy, 1.0), "east": (u, v + sz, sz, sy, 0.88),
            "south": (u + 2 * sz + sx, v + sz, sx, sy, 0.8), "west": (u + sz + sx, v + sz, sz, sy, 0.92)}
        for fname, (fx, fy, fw, fh, light) in faces.items():
            if fw <= 0 or fh <= 0: continue
            yy, xx = np.mgrid[0:fh, 0:fw]
            c = np.tile(col, (fh, fw, 1)).astype(float)
            # Vertical gradient: lighter at the top of side faces, belly colour along the bottom of body cubes.
            if fname in ("north", "south", "east", "west"):
                t = yy / max(1, fh - 1)
                c *= (1.08 - 0.22 * t)[..., None]
                if role in ("body", "head") and fh >= 4:
                    low = (t > 0.72)
                    c[low] = c[low] * 0.35 + belly * 0.65
            if fname == "down" and role in ("body", "head"): c = c * 0.3 + belly * 0.7
            # Patterns.
            n = rnd.random((fh, fw))
            if role in ("body", "head", "leg", "limb"):
                if pat == "mottle": c[n > 0.72] = c[n > 0.72] * 0.6 + acc * 0.4
                elif pat == "speckle": c[n > 0.86] = c[n > 0.86] * 0.5 + belly * 0.5
                elif pat == "stripes":
                    m = ((xx + yy // 2) % 5 == 0); c[m] = c[m] * 0.5 + acc * 0.5
                elif pat == "bands":
                    m = (yy % 4 == 0) if fname in ("up", "down") else ((xx % 4) == 0); c[m] = c[m] * 0.45 + acc * 0.55
                elif pat == "scales":
                    m = ((xx + (yy % 2)) % 2 == 0) & (n > 0.4); c[m] *= 0.86
                elif pat == "plates":
                    m = (xx % 4 == 0) | (yy % 4 == 0); c[m] = c[m] * 0.55 + acc * 0.45
                elif pat == "bark":
                    m = (xx % 3 == 0) & (n > 0.3); c[m] = c[m] * 0.6 + acc * 0.4
                elif pat == "shag":
                    m = n > 0.6; c[m] *= 1.1; c[n < 0.15] *= 0.8
                elif pat == "cracks":
                    m = (n > 0.9) | (((xx * 3 + yy * 5) % 11) == 0); c[m] = glow
                elif pat == "columns":
                    m = (xx % 3 == 0); c[m] = c[m] * 0.6 + acc * 0.4; c[(n > 0.97)] = glow
                elif pat == "glowlines":
                    m = ((xx + yy) % 7 == 0) & (n > 0.3); c[m] = c[m] * 0.4 + glow * 0.6
                elif pat == "stars": c[n > 0.92] = glow
                elif pat == "wisp": c = c * (0.85 + 0.3 * n[..., None])
                elif pat == "feathers":
                    m = (yy % 3 == 0); c[m] *= 0.8; c[(xx % 5 == 0) & (yy % 3 == 1)] = acc
                elif pat == "bristle":
                    m = (n > 0.7) & (yy % 2 == 0); c[m] = c[m] * 0.5 + acc * 0.5
                elif pat == "hollow":
                    m = (n > 0.94); c[m] = glow
            if role == "ridge" or role == "horn": c *= (1.1 - 0.3 * (yy / max(1, fh - 1)))[..., None]
            if role == "wing":
                m = (xx % 4 == 0) | (n > 0.9); c[m] = c[m] * 0.7 + acc * 0.3
            c = c * (0.94 + 0.12 * rnd.random((fh, fw, 1))) * light
            a = np.full((fh, fw, 1), 255.0)
            if role == "wing" and L.get("wisp"): a[:] = 210
            img[fy:fy + fh, fx:fx + fw, :3] = np.clip(c, 0, 255)
            img[fy:fy + fh, fx:fx + fw, 3:] = a
        # Eyes on the front of the head.
        if role == "head":
            fx, fy, fw, fh = u + sz, v + sz, sx, sy
            ey = fy + max(0, int(fh * 0.3)); count = L.get("eyes", 2)
            xs = [int(fw * 0.22), fw - 1 - int(fw * 0.22)] if fw >= 3 else [fw // 2]
            if count == 4 and fw >= 5: xs += [int(fw * 0.38), fw - 1 - int(fw * 0.38)]
            for i, ex in enumerate(xs):
                yy_ = ey + (1 if i >= 2 else 0)
                if 0 <= yy_ < th: img[yy_, fx + ex, :3] = eye; img[yy_, fx + ex, 3] = 255
                if fh >= 6 and yy_ + 1 < th and i < 2:
                    img[yy_ + 1, fx + ex, :3] = eye * 0.6
    return Image.fromarray(img.astype(np.uint8), "RGBA")

if __package__:
    from .creature_eggs import egg_texture
else:
    from creature_eggs import egg_texture

# ---------------------------------------------------------------------------------------------------------------
# Animations per rig (bones that a creature lacks are simply ignored by the engine).
# ---------------------------------------------------------------------------------------------------------------
def track(keys):  # {time: [x,y,z]}
    return {f"{t:.2f}".rstrip("0").rstrip(".") if t else "0.0": v for t, v in keys}

def swing(a, length, phase=0.0):
    pts = []
    for i in range(5):
        t = length * i / 4
        pts.append((t, [round(a * math.sin(2 * math.pi * (i / 4) + phase), 2), 0, 0]))
    return track(pts)

def yaw(a, length, phase=0.0):
    return track([(length * i / 4, [0, round(a * math.sin(2 * math.pi * i / 4 + phase), 2), 0]) for i in range(5)])

def animations(rig, cr):
    A = {}
    if rig == "quadruped":
        A["idle"] = dict(loop=True, animation_length=2.4, bones={
            "head": {"rotation": track([(0, [0, 0, 0]), (1.2, [4, 0, 0]), (2.4, [0, 0, 0])])},
            "tail": {"rotation": yaw(12, 2.4)}})
        A["walk"] = dict(loop=True, animation_length=0.8, bones={
            "leg_fl": {"rotation": swing(26, 0.8)}, "leg_br": {"rotation": swing(26, 0.8)},
            "leg_fr": {"rotation": swing(26, 0.8, math.pi)}, "leg_bl": {"rotation": swing(26, 0.8, math.pi)},
            "head": {"rotation": swing(3, 0.8, math.pi / 2)}, "tail": {"rotation": yaw(10, 0.8)}})
        A["attack"] = dict(loop=False, animation_length=0.6, bones={
            "head": {"rotation": track([(0, [0, 0, 0]), (0.2, [-22, 0, 0]), (0.35, [18, 0, 0]), (0.6, [0, 0, 0])]),
                     "position": track([(0, [0, 0, 0]), (0.35, [0, -1, -2]), (0.6, [0, 0, 0])])},
            "body": {"position": track([(0, [0, 0, 0]), (0.35, [0, 0, -1.5]), (0.6, [0, 0, 0])])}})
    elif rig == "biped":
        A["idle"] = dict(loop=True, animation_length=3.0, bones={
            "arm_l": {"rotation": track([(0, [0, 0, 0]), (1.5, [-4, 0, -3]), (3.0, [0, 0, 0])])},
            "arm_r": {"rotation": track([(0, [0, 0, 0]), (1.5, [-4, 0, 3]), (3.0, [0, 0, 0])])},
            "body": {"position": track([(0, [0, 0, 0]), (1.5, [0, -0.4, 0]), (3.0, [0, 0, 0])])}})
        A["walk"] = dict(loop=True, animation_length=1.0, bones={
            "leg_l": {"rotation": swing(28, 1.0)}, "leg_r": {"rotation": swing(28, 1.0, math.pi)},
            "arm_l": {"rotation": swing(22, 1.0, math.pi)}, "arm_r": {"rotation": swing(22, 1.0)}})
        A["attack"] = dict(loop=False, animation_length=0.8, bones={
            "arm_l": {"rotation": track([(0, [0, 0, 0]), (0.3, [-150, 0, -10]), (0.45, [-20, 0, 0]), (0.8, [0, 0, 0])])},
            "arm_r": {"rotation": track([(0, [0, 0, 0]), (0.3, [-150, 0, 10]), (0.45, [-20, 0, 0]), (0.8, [0, 0, 0])])},
            "body": {"rotation": track([(0, [0, 0, 0]), (0.3, [-8, 0, 0]), (0.45, [14, 0, 0]), (0.8, [0, 0, 0])])}})
    elif rig == "serpent":
        def wave(a, length):
            return {f"seg{i}": {"rotation": yaw(a * (0.5 + i * 0.25), length, i * 0.9)} for i in range(5)} | \
                   {"tail": {"rotation": yaw(a * 1.6, length, 5 * 0.9)}, "head": {"rotation": yaw(a * 0.4, length, -0.9)}}
        A["idle"] = dict(loop=True, animation_length=3.0, bones=wave(5, 3.0))
        A["walk"] = dict(loop=True, animation_length=1.0, bones=wave(14, 1.0))
        A["attack"] = dict(loop=False, animation_length=0.6, bones={
            "head": {"position": track([(0, [0, 0, 0]), (0.15, [0, 1, 2]), (0.3, [0, 0, -5]), (0.6, [0, 0, 0])]),
                     "rotation": track([(0, [0, 0, 0]), (0.15, [-20, 0, 0]), (0.3, [10, 0, 0]), (0.6, [0, 0, 0])])},
            "seg0": {"position": track([(0, [0, 0, 0]), (0.3, [0, 0, -3]), (0.6, [0, 0, 0])])}})
    elif rig == "flyer":
        flap = lambda a, length: {"wing_l": {"rotation": track([(0, [0, 0, -a]), (length / 2, [0, 0, a]), (length, [0, 0, -a])])},
                                  "wing_r": {"rotation": track([(0, [0, 0, a]), (length / 2, [0, 0, -a]), (length, [0, 0, a])])}}
        fast = 0.2 if cr["w"] < 1 else 0.7
        A["idle"] = dict(loop=True, animation_length=fast * 1.5, bones=flap(30, fast * 1.5) | {
            "body": {"position": track([(0, [0, 0, 0]), (fast * 0.75, [0, 0.6, 0]), (fast * 1.5, [0, 0, 0])])}})
        A["walk"] = dict(loop=True, animation_length=fast, bones=flap(38, fast) | {"tail": {"rotation": yaw(8, fast)}})
        A["attack"] = dict(loop=False, animation_length=0.6, bones=flap(15, 0.6) | {
            "body": {"rotation": track([(0, [0, 0, 0]), (0.25, [24, 0, 0]), (0.6, [0, 0, 0])])},
            "head": {"rotation": track([(0, [0, 0, 0]), (0.25, [-25, 0, 0]), (0.6, [0, 0, 0])])}})
    elif rig == "blob":
        A["idle"] = dict(loop=True, animation_length=2.0, bones={
            "body": {"scale": track([(0, [1, 1, 1]), (1.0, [1.04, 0.95, 1.02]), (2.0, [1, 1, 1])])}})
        A["walk"] = dict(loop=True, animation_length=0.9, bones={
            "body": {"scale": track([(0, [1, 1, 1]), (0.45, [0.94, 1.06, 1.1]), (0.9, [1, 1, 1])])},
            "head": {"rotation": swing(4, 0.9)}})
        A["attack"] = dict(loop=False, animation_length=0.7, bones={
            "body": {"scale": track([(0, [1, 1, 1]), (0.3, [1.2, 0.85, 1.2]), (0.45, [0.9, 1.15, 0.9]), (0.7, [1, 1, 1])])}})
    return {"format_version": "1.8.0", "animations": A}

# ---------------------------------------------------------------------------------------------------------------
def write(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=1) + "\n")

PARTS = json.loads((ROOT / "eternia/registry/monster_parts.json").read_text())["parts"]

def draw(cr, seed):
    """Model, texture, animations and egg picture from the shared rigs."""
    cid = cr["id"]; g = Geo(); RIGS[cr["rig"]](g, cr)
    tw, th = pack(g.cubes)
    tex = paint(cr, g.cubes, tw, th, seed)
    tex.save(ASSETS / f"textures/entity/creature/{cid}.png") if (ASSETS / "textures/entity/creature").exists() else \
        ((ASSETS / "textures/entity/creature").mkdir(parents=True), tex.save(ASSETS / f"textures/entity/creature/{cid}.png"))
    for b in g.bones:
        for cb in g.cubes:
            if cb["bone"] != b["name"]: continue
            cube = {"origin": cb["origin"], "size": cb["size"], "uv": cb["uv"]}
            b["cubes"].append(cube)
        if not b["cubes"]: del b["cubes"]
    write(ASSETS / f"geo/{cid}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": f"geometry.eternia.{cid}", "texture_width": tw, "texture_height": th},
        "bones": g.bones}]})
    write(ASSETS / f"animations/{cid}.animation.json", animations(cr["rig"], cr))
    # Spawn egg.
    egg = f"{cid}_spawn_egg"
    egg_texture(cr).save(ASSETS / f"textures/item/creature/{egg}.png") if (ASSETS / "textures/item/creature").exists() else \
        ((ASSETS / "textures/item/creature").mkdir(parents=True), egg_texture(cr).save(ASSETS / f"textures/item/creature/{egg}.png"))

# The Bestiary's sections. A creature missing here stops the generator, so nobody can forget it.
SPECIES = {name: kind for kind, names in {
    "beast": "brambleback reedstrider mossgrazer stonehare siltfin flintmaw frosthorn radiant_stag eclipse_behemoth thornrunner "
             "ashcrawler worg death_dog winter_wolf",
    "flier": "axe_beak glasswing stirge cockatrice harpy hippogriff griffon manticore hollow_ray thundercrest chimera roc",
    "serpent": "mirejaw riftadder current_serpent basilisk hydra behir purple_worm",
    "insect": "amberwing duskweaver rust_monster ankheg ettercap phase_spider",
    "elemental": "cinder_slug embermantle veilmote starling_mote basalt_warden dawn_colossus steam_mephit dust_mephit ice_mephit "
                 "magma_mephit magmin fire_elemental water_elemental earth_elemental air_elemental gargoyle xorn",
    "plant": "rootlurker violet_fungus awakened_shrub awakened_tree shambling_mound treant",
    "ooze": "gray_ooze gelatinous_cube ochre_jelly",
    "monstrosity": "owlbear bulette darkmantle otyugh troll",
    "undead": "ghoul",
}.items() for name in names.split()}

def main():
    runtime = []; notes = []; lang = {}
    souls_path = ROOT / "eternia/registry/creature_souls.json"
    souls = json.loads(souls_path.read_text())
    for i, cr in enumerate(R):
        cid = cr["id"]
        if cr["art"]: draw(cr, 1000 + i)
        egg = f"{cid}_spawn_egg"
        write(ASSETS / f"items/{egg}.json", {"model": {"type": "minecraft:model", "model": f"eternia:item/{egg}"}})
        write(ASSETS / f"models/item/{egg}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"eternia:item/creature/{egg}"}})
        # Loot.
        # 26.3 loot format: "modifier" and "condition" (the older "functions"/"conditions" keys are silently ignored).
        looting = {"type": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                   "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}
        def pool(item, lo, hi, *more): return {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item, "modifier": [
            {"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}, *more]}]}
        pools = [pool(item, 0 if j else 1, 1 + cr["tier"] // 2 + (0 if j else 1)) for j, item in enumerate(cr["loot"])]
        # Monster parts and motes (eternia/registry/monster_parts.json): only for a player's kill, and Looting helps.
        for part in PARTS:
            for d in part["drops"]:
                if d["creature"] != cid: continue
                by_player = {"type": "minecraft:killed_by_player"}
                pools.append({"condition": by_player if d["chance"] >= 1 else {"type": "minecraft:all_of", "terms": [
                    by_player, {"type": "minecraft:random_chance", "chance": d["chance"]}]}, **pool(f"eternia:{part['id']}", d["min"], d["max"], looting)})
        write(DATA / f"loot_table/entities/{cid}.json", {"type": "minecraft:entity", "pools": pools})
        # Natural spawns.
        weight = cr["weight"] or WEIGHT[cr["tier"]]
        biomes = cr["biomes"]
        if cr["spawns"]: write(DATA / f"neoforge/biome_modifier/creature_{cid}.json", {"type": "neoforge:add_spawns", "biomes": biomes,
            "spawners": {"type": f"eternia:{cid}", "count": {"type": "minecraft:uniform", "min_inclusive": cr["group"][0],
                                                               "max_inclusive": cr["group"][1]}, "weight": weight}})
        t = cr["tier"]; size = max(0.6, min(3.0, (cr["w"] * cr["h"]) ** 0.5))
        runtime.append(dict(id=cid, name=cr["name"], rig=cr["rig"], mode=cr["mode"], width=cr["w"], height=cr["h"],
                            behaviour=cr["behaviour"], realm=cr["realm"], tier=t, attacks=cr["attacks"],
                            health=round(HEALTH[t] * (0.7 + 0.3 * size)), damage=DAMAGE[t], armor=ARMOR[t],
                            speed=round({"land": 0.27, "fly": 0.3, "swim": 0.9}[cr["mode"]] * (1.12 if cr["behaviour"] in ("pack", "passive") else 1), 3),
                            flying_speed=0.42 if cr["mode"] == "fly" else 0, follow=12 if cr["behaviour"] == "ambusher" else 20 + 4 * t,
                            category=("WATER_CREATURE" if cr["mode"] == "swim" else
                                      "MONSTER" if cr["behaviour"] in ("hostile", "pack", "ambusher") else "CREATURE"),
                            glow=cr["look"].get("glow"), species=SPECIES[cid], biomes=[] if not cr["spawns"] else [cr["biomes"]] if isinstance(cr["biomes"], str) else cr["biomes"]))
        notes.append(f"{cr['name']}|{cr['note']}\\n\\nDanger: {'*' * t}{'.' * (5 - t)}  ({cr['behaviour']}, {cr['realm']})")
        lang[f"entity.eternia.{cid}"] = cr["name"]; lang[f"item.eternia.{egg}"] = f"{cr['name']} Spawn Egg"
        souls["typical_tao"][f"eternia:{cid}"] = TAO[t]
    write(ROOT / "eternia/registry/creatures.json", {"_note": "Generated by tools/generate_creatures.py from Aristotle's roster (#16). "
          "Numbers are provisional balance.", "creatures": runtime})
    souls_path.write_text(json.dumps(souls, indent=2) + "\n")
    (ROOT / "creature_notes.txt").write_text("\n".join(notes) + "\n")
    lp = ASSETS / "lang/en_us.json"; lj = json.loads(lp.read_text()); lj.update(lang)
    lp.write_text(json.dumps(lj, indent=2, ensure_ascii=False) + "\n")
    print(f"{len(R)} creatures written")

if __name__ == "__main__":
    main()
