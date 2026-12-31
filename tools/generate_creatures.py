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
import creature_models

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
# Original Tao-shaped species. Distinct forms, habits and habitats of Eternia.
c('fen_lantern', 'Fen Lantern', 'flyer', 0.65, 0.55, 'hostile', 'overworld', ['minecraft:swamp', 'minecraft:mangrove_swamp', 'minecraft:dripstone_caves', 'minecraft:lush_caves'], 1, ['melee', 'blindness'], ['minecraft:string', 'minecraft:spider_eye'], 'Its two luminous wing fans lead prey away from the safe trail; the dim body follows behind the lights.', {'base': '#74512c', 'accent': '#d69a42', 'belly': '#4b3527', 'eye': '#ffe8a2', 'pattern': 'bands', 'designed': True, 'insect': True, 'crest': True, 'fanwings': True}, mode='fly', group=(2, 4))
c('salt_slink', 'Salt Slink', 'serpent', 0.95, 0.5, 'ambusher', 'overworld', ['minecraft:dripstone_caves', 'minecraft:lush_caves', 'minecraft:deep_dark'], 1, ['melee', 'slow'], ['minecraft:slime_ball', 'minecraft:iron_nugget'], 'A rootless crystal creature that scrapes mineral salts from wet cave walls. Its mucus hardens into a brittle glaze.', {'base': '#969b87', 'accent': '#5a716c', 'belly': '#d0d1b2', 'eye': '#f1cf7c', 'pattern': 'scales', 'designed': True, 'crest': True, 'plates': True}, mode='land', group=(1, 1))
c('sporebell', 'Sporebell', 'biped', 0.75, 1.15, 'hostile', 'overworld', ['minecraft:lush_caves', 'minecraft:dripstone_caves'], 1, ['melee', 'poison'], ['minecraft:brown_mushroom', 'minecraft:bone_meal'], 'A mobile toadstool with a broad bell cap. It shakes clouds of irritating spores from the underside when threatened.', {'base': '#685a42', 'accent': '#9b6039', 'belly': '#c2ba87', 'eye': '#eed284', 'pattern': 'speckle', 'designed': True, 'cap': True, 'stalk': True}, mode='land', group=(1, 3))
c('pocketroot', 'Pocketroot', 'quadruped', 0.65, 0.75, 'neutral', 'overworld', '#minecraft:is_forest', 1, ['melee', 'flee_dash'], ['minecraft:stick', 'minecraft:oak_sapling'], 'A seed-bearing root creature that walks to the next patch of sunlight on four knobbly roots.', {'base': '#61734a', 'accent': '#bfa06b', 'belly': '#88704c', 'eye': '#f1db9b', 'pattern': 'bark', 'designed': True, 'canopy': True, 'tail': True, 'legs': 0.26}, mode='land', group=(1, 3))
c('sunskipper', 'Sunskipper', 'quadruped', 0.9, 1.55, 'neutral', 'overworld', ['minecraft:savanna', 'minecraft:savanna_plateau', 'minecraft:plains'], 1, ['charge', 'push'], ['minecraft:feather', 'minecraft:chicken'], 'A wiry, high-legged grazing animal that leaps above the grass to watch for predators. Its bounding kick can knock a hunter back.', {'base': '#be8b51', 'accent': '#6c493c', 'belly': '#ebd29a', 'eye': '#f6bc54', 'pattern': 'bands', 'designed': True, 'neck': True, 'ears': 'long', 'legs': 0.58, 'tail': True}, mode='land', group=(1, 3))
c('ironburr', 'Ironburr', 'quadruped', 1, 0.75, 'hostile', 'overworld', ['minecraft:dripstone_caves', 'minecraft:lush_caves'], 1, ['charge', 'push'], ['minecraft:iron_nugget', 'minecraft:copper_ingot'], 'A burrowing arthropod with overlapping mineral plates. It rams anything that disturbs its ore nesting pocket.', {'base': '#534c43', 'accent': '#9d7e58', 'belly': '#c2ab7c', 'eye': '#e9ad40', 'pattern': 'plates', 'designed': True, 'carapace': True, 'ridge': 5, 'tusks': True, 'legs': 0.25}, mode='land', group=(1, 2))
c('shadeshell', 'Shadeshell', 'blob', 0.8, 0.7, 'ambusher', 'overworld', ['minecraft:dripstone_caves', 'minecraft:lush_caves', 'minecraft:deep_dark'], 1, ['melee', 'blindness'], ['minecraft:ink_sac', 'minecraft:string'], 'A cave-dwelling shell beast blocks the faint glow of its body beneath its sliding lid before it strikes.', {'base': '#322b46', 'accent': '#645077', 'belly': '#7f7487', 'eye': '#b0a3e1', 'pattern': 'hollow', 'designed': True, 'shell': True, 'carapace': True}, mode='land', group=(1, 2))
c('mistkite', 'Mistkite', 'flyer', 0.8, 0.65, 'hostile', 'overworld', ['minecraft:warm_ocean', 'minecraft:swamp', 'minecraft:mangrove_swamp'], 1, ['hit:water', 'push'], ['minecraft:prismarine_crystals'], 'Sheets of warm mana collect along river air currents into translucent kite-shaped life. It vents bursts of pressurised vapour.', {'base': '#9bbfc1', 'accent': '#6b8498', 'belly': '#dce6d9', 'eye': '#e4fbf0', 'pattern': 'wisp', 'designed': True, 'ray': True, 'fanwings': True, 'glow': '#e4fbf0'}, mode='fly', group=(1, 3))
c('grit_tick', 'Grit Tick', 'quadruped', 0.55, 0.55, 'hostile', 'overworld', ['minecraft:desert', 'minecraft:badlands', 'minecraft:eroded_badlands'], 1, ['melee', 'weakness'], ['minecraft:sand', 'minecraft:redstone'], 'An animated knot of grit walks on six stumpy mineral protrusions and sheds abrasive dust when struck.', {'base': '#a38b59', 'accent': '#735e41', 'belly': '#d1b889', 'eye': '#f8ca72', 'pattern': 'plates', 'designed': True, 'carapace': True, 'legs': 0.38}, mode='land', group=(1, 3))
c('rime_bud', 'Rime Bud', 'blob', 0.65, 0.75, 'hostile', 'overworld', ['minecraft:snowy_slopes', 'minecraft:frozen_peaks', 'minecraft:ice_spikes'], 1, ['hit:ice', 'slow'], ['minecraft:snowball', 'minecraft:blue_ice'], 'Living frost extrudes translucent branches from a compact seed of cold mana.', {'base': '#537b9a', 'accent': '#90ceda', 'belly': '#d6eaf1', 'eye': '#9cf8f5', 'pattern': 'cracks', 'designed': True, 'shell': True, 'crystal': True, 'glow': '#9cf8f5'}, mode='land', group=(1, 3))
c('kiln_tassel', 'Kiln Tassel', 'flyer', 0.7, 0.75, 'hostile', 'nether', ['minecraft:basalt_deltas', 'minecraft:nether_wastes'], 1, ['hit:fire', 'burn'], ['minecraft:magma_cream'], 'A drift of molten threads twists into a flying furnace blossom. Its fringe burns anything brushed against it.', {'base': '#572d28', 'accent': '#c95d25', 'belly': '#8a3424', 'eye': '#ffc65c', 'pattern': 'cracks', 'designed': True, 'fanwings': True, 'crest': True, 'glow': '#ffc65c'}, mode='fly', group=(1, 3))
c('coal_crawler', 'Coal Crawler', 'quadruped', 0.7, 0.65, 'hostile', 'nether', ['minecraft:basalt_deltas', 'minecraft:crimson_forest'], 1, ['melee', 'burn'], ['minecraft:magma_cream', 'minecraft:blaze_powder'], 'An ember-bearing rock creeps through ash beds searching for cooler stone to anchor its growing shell.', {'base': '#403b39', 'accent': '#985c43', 'belly': '#8a5740', 'eye': '#ff994c', 'pattern': 'cracks', 'designed': True, 'carapace': True, 'glow': '#ff994c', 'legs': 0.22}, mode='land', group=(1, 2))
c('sunspine', 'Sunspine', 'serpent', 0.8, 0.65, 'hostile', 'overworld', ['minecraft:plains', 'minecraft:meadow', 'minecraft:savanna'], 1, ['hit:light', 'push'], ['minecraft:feather', 'minecraft:egg'], 'A desert crawler stores daylight in tall dorsal fins and releases a startling flash when cornered.', {'base': '#a1703e', 'accent': '#c8a65a', 'belly': '#e3c99b', 'eye': '#ffff9c', 'pattern': 'scales', 'designed': True, 'crest': True, 'fins': True, 'glow': '#ffff9c'}, mode='land', group=(1, 2))
c('rakefox', 'Rakefox', 'quadruped', 1.25, 1.1, 'pack', 'overworld', ['minecraft:taiga', 'minecraft:old_growth_spruce_taiga', 'minecraft:snowy_taiga'], 1, ['melee', 'pounce'], ['minecraft:leather', 'minecraft:bone'], 'A social forest fox with a brush of barbed guard hairs and wide ears. Its pack drives livestock apart before pouncing.', {'base': '#9b5f42', 'accent': '#614136', 'belly': '#d8b685', 'eye': '#f9cb73', 'pattern': 'shag', 'designed': True, 'snout': True, 'ears': 'long', 'tail': True, 'legs': 0.42}, mode='land', group=(2, 4))
c('ploughback', 'Ploughback', 'quadruped', 1.55, 1.05, 'hostile', 'overworld', ['minecraft:plains', 'minecraft:sunflower_plains', 'minecraft:savanna'], 2, ['charge', 'push', 'slow'], ['minecraft:leather', 'minecraft:bone'], 'A stout earth-boring beetle with a broad shovel-shaped forehead. Its surface charge throws loose soil over the path.', {'base': '#926a46', 'accent': '#d3ac70', 'belly': '#55432e', 'eye': '#e2a657', 'pattern': 'plates', 'designed': True, 'carapace': True, 'tusks': True, 'shovel': True, 'legs': 0.25}, mode='land', group=(1, 1))
c('cave_lung', 'Cave Lung', 'blob', 1.35, 1.35, 'ambusher', 'overworld', ['minecraft:dripstone_caves', 'minecraft:lush_caves'], 2, ['push', 'weakness'], ['minecraft:slime_ball', 'minecraft:gold_nugget', 'minecraft:bone'], 'A soft subterranean filter-feeder compresses its layered mantle and expels stale cave air in powerful gusts.', {'base': '#405f69', 'accent': '#779991', 'belly': '#a3c8bf', 'eye': '#e6d98c', 'pattern': 'bands', 'designed': True, 'shell': True, 'vents': True}, mode='land', group=(1, 1))
c('amber_drifter', 'Amber Drifter', 'blob', 1.1, 0.65, 'hostile', 'overworld', ['minecraft:dripstone_caves', 'minecraft:lush_caves', 'minecraft:deep_dark'], 2, ['melee', 'slow'], ['minecraft:slime_ball', 'minecraft:honeycomb'], 'This resin-secreting crawler leaves a sticky amber trail as it hunts small cave organisms.', {'base': '#b38342', 'accent': '#e5b967', 'belly': '#5f492a', 'eye': '#fce5a7', 'pattern': 'mottle', 'designed': True, 'shell': True, 'vents': True}, mode='land', group=(1, 1))
c('loomback', 'Loomback', 'quadruped', 1.3, 1.0, 'hostile', 'overworld', ['minecraft:dark_forest', 'minecraft:old_growth_birch_forest'], 2, ['melee', 'slow', 'push'], ['minecraft:string', 'minecraft:spider_eye', 'minecraft:cobweb'], 'A six-legged forest spinner uses broad forelimbs to sweep woven grass and silk into protective nests.', {'base': '#5e4b3b', 'accent': '#c3a584', 'belly': '#8b7361', 'eye': '#ddbed7', 'pattern': 'bands', 'designed': True, 'abdomen': True, 'carapace': True, 'eyes': 4, 'legs': 0.32}, mode='land', group=(1, 1))
c('dust_jackal', 'Dust Jackal', 'quadruped', 1.2, 1.1, 'pack', 'overworld', ['minecraft:desert', 'minecraft:badlands'], 2, ['pounce', 'weakness'], ['minecraft:bone', 'minecraft:leather'], 'A sand-coloured scavenger with an enormous brush tail. It darts through dust clouds and tires intruders by running them in circles.', {'base': '#a78b68', 'accent': '#604c46', 'belly': '#d4bf9c', 'eye': '#ead495', 'pattern': 'stripes', 'designed': True, 'snout': True, 'ears': 'long', 'tail': True, 'legs': 0.45}, mode='land', group=(2, 3))
c('cliff_sail', 'Cliff Sail', 'flyer', 1.25, 0.85, 'hostile', 'overworld', ['minecraft:stony_shore', 'minecraft:windswept_hills', 'minecraft:stony_peaks'], 2, ['swoop', 'push'], ['minecraft:feather'], 'A flat-bodied cliff scavenger with long, split wing tips that rides rising air along ravines.', {'base': '#556875', 'accent': '#a5b2a5', 'belly': '#d5cbbc', 'eye': '#f4cf86', 'pattern': 'feathers', 'designed': True, 'ray': True, 'fanwings': True}, mode='fly', group=(1, 3))
c('bloomwing', 'Bloomwing', 'flyer', 1.5, 1.35, 'neutral', 'overworld', ['minecraft:meadow', 'minecraft:windswept_hills', 'minecraft:cherry_grove'], 2, ['swoop', 'melee'], ['minecraft:feather', 'minecraft:leather'], 'A broad-winged seed-eater with petal-like tail feathers. It cultivates flowering patches on ledges by dropping seeds.', {'base': '#b59359', 'accent': '#bf805a', 'belly': '#d9bda2', 'eye': '#84c5a1', 'pattern': 'feathers', 'designed': True, 'beak': True, 'crest': True, 'fanwings': True}, mode='fly', group=(1, 2))
c('scree_hunter', 'Scree Hunter', 'flyer', 1.8, 1.45, 'hostile', 'overworld', ['minecraft:jagged_peaks', 'minecraft:stony_peaks', 'minecraft:windswept_gravelly_hills'], 2, ['swoop', 'hit:wind'], ['minecraft:feather', 'minecraft:leather'], 'A mountain raptor with a serrated bill and long wings notched for high-speed turns.', {'base': '#575348', 'accent': '#9a806c', 'belly': '#d8d1bc', 'eye': '#ffd063', 'pattern': 'feathers', 'designed': True, 'beak': True, 'fanwings': True, 'shovel': True}, mode='fly', group=(1, 2))
c('flint_sentinel', 'Flint Sentinel', 'biped', 1.1, 1.9, 'guardian', 'overworld', ['minecraft:stony_peaks', 'minecraft:windswept_hills', 'minecraft:dripstone_caves'], 2, ['hit:earth', 'push'], ['minecraft:cobblestone', 'minecraft:flint'], 'Layers of broken flint gather around a suspended bright core at old stone ruins. It drives intruders away with a shower of chips.', {'base': '#55545c', 'accent': '#948b78', 'belly': '#a6a7a2', 'eye': '#e5b65e', 'pattern': 'plates', 'designed': True, 'shoulders': True, 'crystal': True, 'vents': True}, mode='land', group=(1, 2))
c('orchard_stride', 'Orchard Stride', 'quadruped', 1.6, 2.2, 'guardian', 'overworld', ['minecraft:old_growth_birch_forest', 'minecraft:old_growth_pine_taiga'], 2, ['push', 'charge'], ['minecraft:oak_log', 'minecraft:stick'], 'A tree-root animal with a canopy of fruiting branches crosses old orchards at twilight, spreading seedlings as it travels.', {'base': '#5c4332', 'accent': '#8f9058', 'belly': '#c09d66', 'eye': '#f5dc7f', 'pattern': 'bark', 'designed': True, 'canopy': True, 'neck': True, 'legs': 0.55}, mode='land', group=(1, 1))
c('barkmaul', 'Barkmaul', 'quadruped', 1.85, 1.75, 'hostile', 'overworld', ['minecraft:forest', 'minecraft:dark_forest', 'minecraft:old_growth_spruce_taiga'], 3, ['charge', 'push', 'melee'], ['minecraft:feather', 'minecraft:leather', 'minecraft:beef'], 'A massive forest forager has hooked bark-covered shoulder armour and enormous digging forepaws. It charges to defend its feeding ground.', {'base': '#68483b', 'accent': '#b27e4d', 'belly': '#d0ab80', 'eye': '#e5ac5e', 'pattern': 'shag', 'designed': True, 'bulky': True, 'tusks': True, 'ridge': 4, 'carapace': True, 'legs': 0.32}, mode='land', group=(1, 1))
c('sourglass', 'Sourglass', 'quadruped', 1.35, 0.85, 'hostile', 'overworld', ['minecraft:dripstone_caves', 'minecraft:lush_caves', 'minecraft:badlands'], 3, ['poison', 'hit:earth'], ['minecraft:leather', 'minecraft:stone'], 'Its mineral lenses focus light into a corrosive glint, and its throat sac spits bitter sap at nearby threats.', {'base': '#6c7251', 'accent': '#909b69', 'belly': '#c6d596', 'eye': '#e5d55c', 'pattern': 'scales', 'designed': True, 'snout': True, 'crystal': True, 'ridge': 4, 'legs': 0.2}, mode='land', group=(1, 1))
c('quillwing', 'Quillwing', 'flyer', 1.75, 1.4, 'hostile', 'overworld', ['minecraft:badlands', 'minecraft:wooded_badlands', 'minecraft:windswept_savanna'], 3, ['hit:wind', 'poison', 'swoop'], ['minecraft:leather', 'minecraft:arrow'], 'A hooked-wing avian scavenger flings brittle feather quills during rapid wingbeats.', {'base': '#8b665f', 'accent': '#c39376', 'belly': '#d9c6aa', 'eye': '#ebd1a5', 'pattern': 'feathers', 'designed': True, 'crest': True, 'fanwings': True, 'spines': True}, mode='fly', group=(1, 1))
c('glacier_ram', 'Glacier Ram', 'quadruped', 1.7, 1.55, 'hostile', 'overworld', ['minecraft:snowy_plains', 'minecraft:snowy_taiga', 'minecraft:ice_spikes', 'minecraft:frozen_peaks'], 3, ['charge', 'hit:ice', 'push'], ['minecraft:leather', 'minecraft:snowball'], 'A mountain ram that grows heavy crystalline horns by feeding on frozen mana. It rams with an icy shock.', {'base': '#a8bdcc', 'accent': '#627b91', 'belly': '#e2e7e6', 'eye': '#bcecff', 'pattern': 'shag', 'designed': True, 'horns': 'crystal', 'bulky': True, 'legs': 0.45}, mode='land', group=(1, 2))
c('slateback', 'Slateback', 'quadruped', 2.1, 1.7, 'hostile', 'overworld', ['minecraft:plains', 'minecraft:windswept_hills', 'minecraft:savanna'], 3, ['charge', 'push', 'hit:earth'], ['minecraft:leather', 'minecraft:iron_nugget'], 'A plated terrestrial tortoise pulls heavy slabs of mineral shell over itself as it grows. Its broad forelimbs batter anything in its path.', {'base': '#536d72', 'accent': '#9bb1aa', 'belly': '#394e53', 'eye': '#e6b86a', 'pattern': 'plates', 'designed': True, 'carapace': True, 'shovel': True, 'bulky': True, 'ridge': 6, 'legs': 0.24}, mode='land', group=(1, 1))
c('gloam_spinner', 'Gloam Spinner', 'quadruped', 1.4, 1.15, 'ambusher', 'overworld', ['minecraft:deep_dark', 'minecraft:dark_forest'], 3, ['hit:darkness', 'slow', 'blindness'], ['minecraft:string', 'minecraft:spider_eye', 'minecraft:ender_pearl'], 'A dark cave spinner catches traces of dissipated mana in silvery threads. Its abdomen emits a pulse that briefly obscures vision.', {'base': '#342c49', 'accent': '#745c90', 'belly': '#a99fc9', 'eye': '#dfa5ee', 'pattern': 'hollow', 'designed': True, 'abdomen': True, 'eyes': 4, 'carapace': True, 'legs': 0.45}, mode='land', group=(1, 1))
c('bog_crown', 'Bog Crown', 'quadruped', 1.6, 1.55, 'ambusher', 'overworld', ['minecraft:swamp', 'minecraft:mangrove_swamp'], 3, ['slow', 'push', 'melee'], ['minecraft:vine', 'minecraft:moss_block', 'minecraft:bone_meal'], 'A colony of marsh roots carries a crown of floating reeds. Its rootbed clamps onto mud and sweeps away things stepping near it.', {'base': '#535c36', 'accent': '#8b864a', 'belly': '#806248', 'eye': '#f0c467', 'pattern': 'bark', 'designed': True, 'canopy': True, 'carapace': True, 'legs': 0.24}, mode='land', group=(1, 1))
c('furnace_heart', 'Furnace Heart', 'blob', 1.25, 1.65, 'hostile', 'nether', ['minecraft:basalt_deltas', 'minecraft:nether_wastes'], 3, ['area:fire', 'burn'], ['minecraft:blaze_powder', 'minecraft:magma_cream'], 'A pulsing kiln-core suspended between nested ceramic fragments leaks heat when its outer mantle opens.', {'base': '#603528', 'accent': '#b85a29', 'belly': '#4c2527', 'eye': '#ffd064', 'pattern': 'cracks', 'designed': True, 'shell': True, 'vents': True, 'crystal': True, 'glow': '#ffd064'}, mode='land', group=(1, 1))
c('tide_lantern', 'Tide Lantern', 'serpent', 1.6, 1.0, 'neutral', 'overworld', ['minecraft:ocean', 'minecraft:deep_ocean', 'minecraft:river'], 3, ['hit:water', 'push'], ['minecraft:prismarine_crystals', 'minecraft:kelp'], 'An animated ribbon of sea-mana swims around a chain of glowing beads. Its fins send nearby currents rolling.', {'base': '#477f9d', 'accent': '#79b6bc', 'belly': '#c3dfcf', 'eye': '#8ef6e5', 'pattern': 'glowlines', 'designed': True, 'fins': True, 'crest': True, 'glow': '#8ef6e5'}, mode='swim', group=(1, 1))
c('fault_knuckle', 'Fault Knuckle', 'quadruped', 1.65, 1.9, 'guardian', 'overworld', ['minecraft:stony_peaks', 'minecraft:dripstone_caves'], 3, ['charge', 'area:earth'], ['minecraft:cobblestone', 'minecraft:iron_nugget', 'minecraft:raw_copper'], 'Four stone pillars migrate together around a knotted fault core. When threatened they stamp in unison, shaking the ground.', {'base': '#675c51', 'accent': '#918a76', 'belly': '#bba68b', 'eye': '#ead38c', 'pattern': 'plates', 'designed': True, 'carapace': True, 'crystal': True, 'bulky': True, 'legs': 0.45}, mode='land', group=(1, 1))
c('wind_chime', 'Wind Chime', 'flyer', 1.4, 1.6, 'hostile', 'overworld', ['minecraft:windswept_hills', 'minecraft:jagged_peaks', 'minecraft:stony_peaks'], 3, ['area:wind', 'push'], ['minecraft:feather', 'minecraft:breeze_rod'], 'Rings of light condensed from mountain air orbit a floating resonance seed, striking like chimes in a gale.', {'base': '#7a9fa7', 'accent': '#b7d9ce', 'belly': '#89aeb1', 'eye': '#e9f4ce', 'pattern': 'bands', 'designed': True, 'wisp': True, 'fanwings': True, 'crest': True, 'glow': '#e9f4ce'}, mode='fly', group=(1, 1))
c('gem_burrow', 'Gem Burrow', 'blob', 1.3, 1.1, 'neutral', 'overworld', ['minecraft:deep_dark', 'minecraft:dripstone_caves'], 3, ['hit:earth', 'charge'], ['minecraft:raw_iron', 'minecraft:raw_gold', 'minecraft:emerald'], 'A crystalline shell slowly accretes minerals from its cave nest. It crawls on a soft mantle beneath several bright quartz clusters.', {'base': '#4e5863', 'accent': '#7ca998', 'belly': '#a6b38a', 'eye': '#7cf7c0', 'pattern': 'cracks', 'designed': True, 'shell': True, 'crystal': True, 'vents': True, 'glow': '#7cf7c0'}, mode='land', group=(1, 1))
c('mud_bell', 'Mud Bell', 'quadruped', 1.5, 1.35, 'hostile', 'overworld', ['minecraft:swamp', 'minecraft:mangrove_swamp'], 3, ['poison', 'area:darkness'], ['minecraft:rotten_flesh', 'minecraft:bone_meal'], 'A swamp animal carries a swollen fermentation chamber. It vents acrid clouds to keep predators away from its food.', {'base': '#535447', 'accent': '#858149', 'belly': '#9b8b61', 'eye': '#cce361', 'pattern': 'mottle', 'designed': True, 'carapace': True, 'vents': True, 'bulky': True, 'legs': 0.25}, mode='land', group=(1, 1))
c('sap_warden', 'Sap Warden', 'biped', 1.45, 2.65, 'hostile', 'overworld', ['minecraft:swamp', 'minecraft:dark_forest', 'minecraft:taiga'], 3, ['melee', 'push', 'hit:earth'], ['minecraft:leather', 'minecraft:rotten_flesh', 'minecraft:bone'], 'A towering bark figure with bright resin channels and broad wooden fists. Its sap seals cracks in its wooden armour.', {'base': '#785941', 'accent': '#8d9e5a', 'belly': '#d7b177', 'eye': '#e5d9a3', 'pattern': 'bark', 'designed': True, 'shoulders': True, 'canopy': True, 'stalk': True, 'longarms': True}, mode='land', group=(1, 1))
c('pyre_antler', 'Pyre Antler', 'quadruped', 2.3, 2.2, 'hostile', 'overworld', ['minecraft:badlands', 'minecraft:wooded_badlands', 'minecraft:jagged_peaks'], 4, ['area:fire', 'charge', 'burn'], ['minecraft:leather', 'minecraft:blaze_powder', 'minecraft:feather'], 'An ancient furnace-hoofed grazer gathers incandescent ash on its enormous branching crown. It scorches a circle of ground when it stamps.', {'base': '#723f35', 'accent': '#a7613b', 'belly': '#e0b67b', 'eye': '#ffca6a', 'pattern': 'cracks', 'designed': True, 'horns': 'antler', 'bulky': True, 'carapace': True, 'glow': '#ffca6a', 'legs': 0.4}, mode='land', group=(1, 1))
c('delta_maw', 'Delta Maw', 'serpent', 2.7, 1.5, 'hostile', 'overworld', ['minecraft:swamp', 'minecraft:mangrove_swamp'], 4, ['area:wind', 'poison', 'push'], ['minecraft:leather', 'minecraft:prismarine_shard', 'minecraft:bone'], 'A great single-headed marsh swimmer has a bifurcated fin ridge that channels currents. A broad jaw and fanned tail sweep its stretch of river.', {'base': '#435b43', 'accent': '#75965c', 'belly': '#bcb799', 'eye': '#f4d876', 'pattern': 'scales', 'designed': True, 'jaw': True, 'fins': True, 'spines': True, 'plates': True}, mode='land', group=(1, 1))
c('canopy_titan', 'Canopy Titan', 'quadruped', 2.7, 4.1, 'guardian', 'overworld', ['minecraft:old_growth_spruce_taiga', 'minecraft:old_growth_pine_taiga', 'minecraft:dark_forest'], 4, ['charge', 'area:earth', 'push'], ['minecraft:spruce_log', 'minecraft:moss_block', 'minecraft:bone_meal'], 'This old-growth root colossus walks on massive pillars beneath an interlocked canopy of limbs. Forests grow in the soil lodged along its back.', {'base': '#514330', 'accent': '#728a4b', 'belly': '#d0b276', 'eye': '#e9d787', 'pattern': 'bark', 'designed': True, 'canopy': True, 'carapace': True, 'neck': True, 'legs': 0.52}, mode='land', group=(1, 1))
c('storm_lattice', 'Storm Lattice', 'biped', 2.8, 3.15, 'hostile', 'overworld', ['minecraft:jagged_peaks', 'minecraft:stony_peaks', 'minecraft:dripstone_caves'], 5, ['area:lightning', 'push', 'hit:lightning'], ['minecraft:copper_ingot', 'minecraft:leather', 'minecraft:lightning_rod'], 'A rare storm-born colossus is held together by a lattice of glowing mineral rods; static arcs leap across the gaps in its body.', {'base': '#334f70', 'accent': '#7ba7bc', 'belly': '#9fc9da', 'eye': '#b6faff', 'pattern': 'cracks', 'designed': True, 'crystal': True, 'shoulders': True, 'vents': True, 'glow': '#b6faff', 'longarms': True}, mode='land', group=(1, 1))
c('dune_crown', 'Dune Crown', 'quadruped', 3.6, 2.6, 'hostile', 'overworld', ['minecraft:desert', 'minecraft:badlands', 'minecraft:deep_dark'], 5, ['charge', 'poison', 'area:earth'], ['minecraft:leather', 'minecraft:raw_gold', 'minecraft:diamond'], 'A colossal desert beetle with a crown of mineral horns sweeps dunes into ridges in search of buried water.', {'base': '#8c6a55', 'accent': '#bfa375', 'belly': '#57483c', 'eye': '#f0ca8a', 'pattern': 'plates', 'designed': True, 'carapace': True, 'shovel': True, 'tusks': True, 'bulky': True, 'legs': 0.26}, mode='land', group=(1, 1))
c('sky_mantle', 'Sky Mantle', 'flyer', 3.8, 2.4, 'hostile', 'overworld', ['minecraft:jagged_peaks', 'minecraft:frozen_peaks', 'minecraft:stony_peaks'], 5, ['area:wind', 'swoop', 'push'], ['minecraft:feather', 'minecraft:beef'], 'An enormous airborne filter-feeder harvests mana from high clouds with sail-like wings. A passing wingbeat generates a destructive crosswind.', {'base': '#64698a', 'accent': '#9b91a4', 'belly': '#d4c1a6', 'eye': '#f0d7a4', 'pattern': 'feathers', 'designed': True, 'ray': True, 'fanwings': True, 'spines': True, 'crest': True}, mode='fly', group=(1, 1))

# The dead (GOD/Noxys, 26 Dec 2026: undead are a species of their own). It is never spawned: a zombie that feeds becomes one,
# see docs/EVOLUTIONS.md. tools/generate_ghoul.py draws it. Keep it last, so the others keep their seeds.
c("ghoul", "Ghoul", "biped", 0.6, 1.95, "hostile", "overworld", [], 2, ["melee", "pounce", "eats_people"],
  ["minecraft:rotten_flesh", "minecraft:bone"],
  "An undead body that has recovered enough Tao through feeding to stop decaying. Its claw saps the strength of living foes without stopping their movement. It no longer burns in sunlight.",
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
            if L.get("designed") and fw >= 3 and fh >= 3:
                edge = (xx == 0) | (yy == 0)
                shade = (xx == fw-1) | (yy == fh-1)
                c[edge] = c[edge]*.77 + hornc*.23
                c[shade] *= .64
                if role in ("accent", "ridge", "horn") and fh > 4:
                    c[1] *= 1.24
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

def detail_geometry(g, cr):
    """New species have layered silhouettes, with the extra pieces attached to the original animated rig."""
    L = cr["look"]
    if not L.get("designed"): return
    body = next((c for c in g.cubes if c["bone"] == "body"), None)
    head = next((c for c in g.cubes if c["bone"] == "head"), None)
    core = body or next(c for c in g.cubes if c["bone"] == "seg0")
    x,y,z = core["origin"]; w,h,d = core["size"]; bone = core["bone"]
    def add(cx, yy, cz, ww, hh, dd, role, b=bone):
        g.cube(b, box(cx, yy, cz, ww, hh, dd), [ww,hh,dd], role)
    if L.get("carapace") or L.get("plates"):
        for i in range(3):
            cz = z + (i+.5)*d/3
            add(x+w/2,y+h*.7,cz,w*1.14,max(2,h*.35),d*.29,"accent")
            add(x+w/2,y+h,cz,w*.75,max(1,h*.16),d*.25,"ridge")
            for side in (-1,1):
                add(x+w/2+side*w*.48,y+h*.38,cz,max(1,w*.17),h*.42,d*.3,"horn")
    if L.get("vents"):
        for side in (-1,1):
            for i in range(2):
                add(x+w/2+side*w*.5,y+h*.22,z+d*(.35+.35*i),max(1,w*.13),max(2,h*.45),max(1,d*.17),"glow")
    if L.get("crystal"):
        for i in range(3):
            cx=x+w*(.2+.3*i); cz=z+d*(.4+.12*(i%2))
            height=max(2,h*(.32+.16*(i%2)))
            add(cx,y+h,cz,max(1,w*.19),height,max(1,d*.18),"glow")
            add(cx,y+h+height,cz,max(1,w*.09),max(1,h*.17),max(1,d*.09),"horn")
    if L.get("canopy"):
        for i in range(3):
            cz=z+d*(.16+i*.34)
            add(x+w/2,y+h,cz,max(2,w*.23),max(2,h*.33),max(2,d*.24),"accent")
            add(x+w/2,y+h+h*.29,cz,w*(1.4-.12*(i%2)),max(2,h*.32),max(2,d*.48),"moss")
            add(x+w/2-w*.2,y+h+h*.52,cz,w*.7,max(1,h*.2),d*.35,"moss")
    if L.get("cap") and head:
        hx,hy,hz=head["origin"]; hw,hh,hd=head["size"]
        add(hx+hw/2,hy+hh*.65,hz+hd/2,hw*2,max(2,hh*.32),hd*2,"accent","head")
        add(hx+hw/2,hy+hh*.96,hz+hd/2,hw*1.35,max(1,hh*.26),hd*1.35,"horn","head")
    if L.get("stalk"):
        add(x+w/2,y+h*.2,z+d/2,w*.68,h*.65,d*.7,"belly")
    if L.get("shovel") and head:
        hx,hy,hz=head["origin"]; hw,hh,hd=head["size"]
        add(hx+hw/2,hy+hh*.1,hz-hd*.2,hw*1.18,max(1,hh*.35),max(2,hd*.6),"horn","head")
        add(hx+hw/2,hy+hh*.45,hz-hd*.04,hw*.65,max(1,hh*.35),max(1,hd*.4),"accent","head")
    if L.get("fanwings"):
        for wing in [c.copy() for c in g.cubes if c["bone"] in ("wing_l","wing_r")]:
            wx,wy,wz=wing["origin"]; ww,wh,wd=wing["size"]; side=-1 if wing["bone"]=="wing_l" else 1
            for i in range(3):
                cx=(wx if side<0 else wx+ww)+side*ww*(.1+.06*i)
                add(cx,wy-.2,wz+wd*(.18+i*.32),max(1,ww*(.37-.06*i)),1,max(2,wd*.35),"wing",wing["bone"])
            add(wx+ww/2,wy+1,wz+wd*.22,ww*.84,1,max(1,wd*.13),"accent",wing["bone"])
    if L.get("spines"):
        for i in range(5):
            add(x+w/2,y+h,z+(i+.5)*d/5,max(1,w*.13),max(2,h*.36),max(1,d*.13),"horn")

def draw(cr, seed):
    """Model, texture, animations and egg picture: hand-sculpted (tools/creature_models.py) or from the shared rigs."""
    cid = cr["id"]
    if cid in creature_models.SCULPTED: creature_models.draw(cid)
    else: rigged(cr, seed)
    # Spawn egg.
    egg = f"{cid}_spawn_egg"
    egg_texture(cr).save(ASSETS / f"textures/item/creature/{egg}.png") if (ASSETS / "textures/item/creature").exists() else \
        ((ASSETS / "textures/item/creature").mkdir(parents=True), egg_texture(cr).save(ASSETS / f"textures/item/creature/{egg}.png"))

def rigged(cr, seed):
    cid = cr["id"]; g = Geo(); RIGS[cr["rig"]](g, cr)
    detail_geometry(g, cr)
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

# The Bestiary's sections. A creature missing here stops the generator, so nobody can forget it.
# Creatures with a class of their own (docs/DUST_JACKALS.md): numbers and Bestiary text that don't come from the tier.
TOUGHER = {'dust_jackal': dict(health=40, damage=5, armor=4, speed=0.33)}
HAND_WRITTEN = {'dust_jackal': "Dust Jackal|**The thief everybody hates.** A pack {-steals out of your bag}, laughs at you and runs.\\n**The howl is your warning.** Then they hide in the dust: look for a **low dust cloud with glowing eyes**.\\n**How to beat them:** {+look straight at one} and it can't hide. {+Block the pounce} and it steals nothing. Hit it while it **howls or laughs**: it can't dodge then.\\n**Robbed?** Three jackals run. The real thief **drips gold sparks**. {+Kill it and you get your item back.} It can't take what you **hold**, **wear** or have **soulbound**.\\n\\nDanger: ***..  (pack, overworld)"}
SPECIES = {'brambleback': 'beast', 'reedstrider': 'beast', 'mossgrazer': 'beast', 'stonehare': 'beast', 'siltfin': 'beast', 'flintmaw': 'beast', 'frosthorn': 'beast', 'radiant_stag': 'beast', 'eclipse_behemoth': 'beast', 'thornrunner': 'beast', 'ashcrawler': 'beast', 'glasswing': 'flier', 'hollow_ray': 'flier', 'thundercrest': 'flier', 'mirejaw': 'serpent', 'riftadder': 'serpent', 'current_serpent': 'serpent', 'amberwing': 'insect', 'duskweaver': 'insect', 'cinder_slug': 'elemental', 'embermantle': 'elemental', 'veilmote': 'elemental', 'starling_mote': 'elemental', 'basalt_warden': 'elemental', 'dawn_colossus': 'elemental', 'rootlurker': 'plant', 'ghoul': 'undead', 'fen_lantern': 'insect', 'salt_slink': 'serpent', 'sporebell': 'plant', 'pocketroot': 'plant', 'sunskipper': 'beast', 'ironburr': 'insect', 'shadeshell': 'monstrosity', 'mistkite': 'elemental', 'grit_tick': 'elemental', 'rime_bud': 'elemental', 'kiln_tassel': 'elemental', 'coal_crawler': 'elemental', 'sunspine': 'serpent', 'rakefox': 'beast', 'ploughback': 'insect', 'cave_lung': 'monstrosity', 'amber_drifter': 'monstrosity', 'loomback': 'insect', 'dust_jackal': 'beast', 'cliff_sail': 'flier', 'bloomwing': 'flier', 'scree_hunter': 'flier', 'flint_sentinel': 'elemental', 'orchard_stride': 'plant', 'barkmaul': 'beast', 'sourglass': 'serpent', 'quillwing': 'flier', 'glacier_ram': 'beast', 'slateback': 'monstrosity', 'gloam_spinner': 'insect', 'bog_crown': 'plant', 'furnace_heart': 'elemental', 'tide_lantern': 'elemental', 'fault_knuckle': 'elemental', 'wind_chime': 'elemental', 'gem_burrow': 'elemental', 'mud_bell': 'monstrosity', 'sap_warden': 'plant', 'pyre_antler': 'monstrosity', 'delta_maw': 'serpent', 'canopy_titan': 'plant', 'storm_lattice': 'elemental', 'dune_crown': 'monstrosity', 'sky_mantle': 'flier'}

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
        runtime[-1].update(TOUGHER.get(cid, {}))
        notes.append(HAND_WRITTEN.get(cid) or f"{cr['name']}|{cr['note']}\\n\\nDanger: {'*' * t}{'.' * (5 - t)}  ({cr['behaviour']}, {cr['realm']})")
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
