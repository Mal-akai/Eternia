# Monster parts, motes, adventurer gear and the bounty board

> **Every name on this page is PROVISIONAL.** Claude chose them so the system could be built; Aristotle can rename any of them.
> - **Parts and motes:** change `"name"` in `src/main/resources/eternia/registry/monster_parts.json` and run `python3 tools/generate_hunts.py`.
> - **Gear:** change the names in `tools/generate_hunts.py` (`SETS` and the `item(...)` lines below it) and run it.
> - Ids (`owlbear_hide`) are saved in worlds, so keep those.

All numbers are first playtest values.

## Parts and motes

Parts drop only when a player makes the kill. Looting can add one more. Each part's tooltip says which creatures carry it.

| Name (provisional) | Rarity | Dropped by |
| --- | --- | --- |
| Owlbear Hide | uncommon | Owlbear (1–3) |
| Worg Pelt | common | Worg (1, 60%), Winter Wolf (1–2), Death Dog (1, 60%) |
| Griffon Feather | uncommon | Griffon (1–2), Hippogriff (1–2, 80%), Harpy (1, 40%) |
| Phase Silk | uncommon | Phase Spider (1–2), Ettercap (1, 50%), Duskweaver (1–2) |
| Bulette Plate | rare | Bulette (2–4) |
| Ankheg Chitin | uncommon | Ankheg (1–2) |
| Living Stone | uncommon | Gargoyle (1, 60%), Xorn (1–2), Basalt Warden (2–4), Earth Elemental (1, 50%) |
| Troll Blood | rare | Troll (1–2) |
| Basilisk Eye | rare | Basilisk (1–2) |
| Manticore Spine | uncommon | Manticore (2–4) |
| Ooze Jelly | common | Gray Ooze (1, 70%), Ochre Jelly (1–2), Gelatinous Cube (1–3) |
| Heartwood | common | Awakened Shrub (1, 50%), Awakened Tree (1–2), Treant (2–4), Shambling Mound (1, 50%) |
| Chimera Horn | epic | Chimera (1–2) |
| Hydra Fang | epic | Hydra (1–3) |
| Behir Scale | epic | Behir (2–4) |
| Purple Worm Tooth | epic | Purple Worm (2–4) |
| Roc Plume | epic | Roc (2–4) |
| Fire Mote | uncommon | Fire Elemental (1–3), Magma Mephit (1, 50%), Magmin (1, 50%), Embermantle (1–2), Cinder Slug (1, 40%) |
| Water Mote | uncommon | Water Elemental (1–3), Steam Mephit (1, 50%), Current Serpent (1–2) |
| Earth Mote | uncommon | Earth Elemental (1–3), Dust Mephit (1, 50%), Basalt Warden (1–2) |
| Air Mote | uncommon | Air Elemental (1–3), Glasswing (1, 40%) |
| Ice Mote | uncommon | Ice Mephit (1, 50%), Winter Wolf (1, 50%), Frosthorn (1–2) |
| Lightning Mote | rare | Thundercrest (2–3), Behir (2–4) |
| Light Mote | rare | Starling Mote (1, 50%), Radiant Stag (2–3), Dawn Colossus (3–5) |
| Darkness Mote | rare | Veilmote (1, 50%), Darkmantle (1, 35%), Hollow Ray (1–3), Eclipse Behemoth (3–5) |

## Adventurer gear

| Gear (provisional name) | Made from | Where it sits |
| --- | --- | --- |
| Hunter's Hood, Vest, Leggings, Boots | hides, Magisteel, leather, plus Phase Silk (leggings) and Griffon Feathers (boots) | just above iron; each piece adds 2% speed |
| Landshark Helm, Cuirass, Greaves, Sabatons | Bulette Plates, Ankheg Chitin, Orichalcum | between diamond and netherite |
| Magisteel Sword | 2 Magisteel, Heartwood | 6.5 damage |
| Orichalcum Sword | 2 Orichalcum, 2 Manticore Spines, Relic Hilt | 7.5 damage (the Adamantite Blade does 9) |
| Troll's-Blood Draught | Troll Blood, glistering melon, bottle | Regeneration for 45s |
| Stoneward Tonic | Basilisk Eye, Living Stone, bottle | Resistance for 60s |
| 8 arrows | Manticore Spine, stick, feather | |

## The metal chain

The original recipes still work. Each metal now has a second recipe that takes hunting spoils:

| Metal | Hunter's recipe | What the spoils replace |
| --- | --- | --- |
| Magisteel ×2 | 2 iron, 2 motes, 1 common crystal dust | most of the crystal dust |
| Pure Magisteel | 2 Magisteel, gold, 2 Troll Blood or Ooze Jelly | the uncommon crystal dust |
| Orichalcum | 2 copper, gold, Living Stone, any mote | the rare crystal dust |
| Adamantite | 4 Pure Magisteel, 4 Orichalcum, 1 trophy | the netherite ingot |

A **trophy** is a Chimera Horn, Hydra Fang, Behir Scale, Purple Worm Tooth or Roc Plume. Nth Metal is available in loot and cannot be crafted.

## Bounty board

Craft it from 5 planks, paper and 2 sticks, or find one in a ruined watchtower. Right-click to read it.

- You get four goals: Common, Uncommon, Rare and Epic. Each pays one satchel of that tier.
- Goals belong to the player, so every board shows you the same four.
- New goals come every Minecraft day (20 minutes). A goal you accepted stays until you claim it or give it up.
- Only your own kills after accepting count, and spawner mobs don't.
- Progress is kept when you die.

| Slot | Goal | Task |
| --- | --- | --- |
| Common | Slay the restless dead | Slay 6: Zombie, Husk, Drowned, Zombie Villager |
| Common | Break old bones | Slay 5: Skeleton, Stray, Bogged |
| Common | Cut down spiders | Slay 5: Spider, Cave Spider |
| Common | Put out short fuses | Slay 3: Creeper |
| Common | Thin the worg packs | Slay 2: Worg |
| Common | End mephit mischief | Slay 2: Steam Mephit, Dust Mephit, Ice Mephit, Magma Mephit |
| Common | Fill the smith's iron order | Deliver 8 Iron Ingot |
| Common | Feed the camp kitchen | Deliver 12 Bread |
| Uncommon | Drive off raiders | Slay 4: Pillager, Vindicator |
| Uncommon | Send the tall strangers home | Slay 3: Enderman |
| Uncommon | Stop the burrowers | Slay 1: Ankheg |
| Uncommon | Clear the skies | Slay 1: Harpy, Griffon |
| Uncommon | Bring motes for study | Deliver 3 motes of any kind |
| Uncommon | Stock pelts for winter | Deliver 3 Worg Pelt |
| Uncommon | Collect ooze samples | Deliver 3 Ooze Jelly |
| Rare | Hunt an owlbear | Slay 1: Owlbear |
| Rare | Hunt the land shark | Slay 1: Bulette |
| Rare | End a troll's toll | Slay 1: Troll |
| Rare | Close a basilisk's eyes | Slay 1: Basilisk |
| Rare | Ground a manticore | Slay 1: Manticore |
| Rare | Fill the tanner's hide order | Deliver 3 Owlbear Hide |
| Rare | Answer the healer's request | Deliver 2 Troll Blood |
| Epic | Bring down a many-headed terror | Slay 1: Hydra, Chimera |
| Epic | Face the storm crest | Slay 1: Thundercrest |
| Epic | Finish the armourer's commission | Deliver 6 Bulette Plate |
| Epic | Fill the trophy hall | Deliver 2 trophies |
| Epic | Slay a living legend | Slay 1: Behir, Purple Worm, Roc (pays Legendary) |

Goals live in `src/main/resources/eternia/registry/bounties.json` and need no code to change.
