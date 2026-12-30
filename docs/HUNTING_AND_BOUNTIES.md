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
| Hunter's Hood, Vest, Leggings, Boots | hides, Mythril, leather, plus Phase Silk (leggings) and Griffon Feathers (boots) | just above iron; each piece adds 2% speed |
| Landshark Helm, Cuirass, Greaves, Sabatons | Bulette Plates, Ankheg Chitin, Star Metal | between diamond and netherite |
| Mythril Sword | 2 Mythril, Heartwood | 6.5 damage |
| Star Metal Sword | 2 Star Metal, 2 Manticore Spines, Relic Hilt | 7.5 damage (the Adamantite Blade does 9) |
| Troll's-Blood Draught | Troll Blood, glistering melon, bottle | Regeneration for 45s |
| Stoneward Tonic | Basilisk Eye, Living Stone, bottle | Resistance for 60s |
| 8 arrows | Manticore Spine, stick, feather | |

## The metal chain

These metals also have hunting recipes. Star Metal is made from the Stardust of fallen stars and Mythril.

| Metal | Hunter's recipe | What the spoils replace |
| --- | --- | --- |
| Mythril ×2 | 2 iron, 2 motes, 1 common crystal dust | most of the crystal dust |
| Pure Mythril | 2 Mythril, gold, 2 Troll Blood or Ooze Jelly | the uncommon crystal dust |
| Adamantite | 4 Pure Mythril, 4 Star Metal, 1 trophy | the netherite ingot |

A **trophy** is a Chimera Horn, Hydra Fang, Behir Scale, Purple Worm Tooth or Roc Plume. Nth Metal is available in loot and cannot be crafted.

## Guild quests and the raven

Requested by GOD/Noxys, 30 Dec 2026: "more quests", "a better quest system", "a raven pet from the guild or something that delivers quests sends the proof of completion and then comes back with the reward". Names, letters and numbers are Claude's drafts.

**Start:** craft a **Bounty Board** from 5 planks, paper and 2 sticks (or find one in a ruined watchtower), right-click it, accept a quest, do it, claim it. **Your first finished quest earns you a raven.**

### The raven

- It sits on your **shoulder**. **Right-click the Raven Whistle** to read and accept quests **anywhere**.
- **Finish a quest** and it **flies off with the proof by itself**. It is back in **60 seconds** with your satchel and coins (5 seconds faster per Guild rank).
- **Deliveries wait for you:** open the page and press **Send the raven**, so it never takes items you want to keep.
- **New day, new quests:** it caws and tells you.
- **Sneak + right-click** the whistle: it rests out of sight, but still works. **Rename the whistle** on an anvil to name it.
- **Lost the whistle?** Open any bounty board for a new one.
- Nothing can hurt it, and it is hidden from your own first-person view. Dying, logging out or changing worlds never loses a reward. It waits while you are a ghost.
- A board still pays **at once**.

### Quests

- **4 daily quests** (Common, Uncommon, Rare, Epic) and **1 tale**. They belong to you, so every board shows the same ones.
- New daily quests come every Minecraft day (20 minutes). An accepted one stays until it is paid or you give it up.
- Only what you do **after accepting** counts. Kills from spawners and ore mined with Silk Touch don't.

### Guild ranks

| Rank | F | E | D | C | B | A | S |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Guild points | 0 | 4 | 12 | 30 | 60 | 110 | 180 |

A Common quest gives 1 point, Uncommon 2, Rare 4, Epic 8, Legendary 12. **Each new rank gives a satchel, 10% more coins per quest and a faster raven.** Some tales need a rank.

### Tales

Told one letter at a time, in this order.

| Tale | Rank | Letters |
| --- | --- | --- |
| The Missing Wagon | F | Go into a forest → Slay 4: Spider, Cave Spider → Deliver 6 Bread → Slay 5: Worg, Wolf, Zombie |
| The Toll Bridge | E | Mine 8 iron ore → Deliver 64 planks of any wood → Go to a river → Slay 1: Troll |
| The Bell Under the Hill | C | Go below height -40 → Slay 15: Zombie, Skeleton, Husk, Stray, Bogged, Zombie Villager, Drowned, Ghoul → Deliver 12 Gold Ingot → Beat an Uncommon dungeon or a harder one |
| The Storm Feather | A | Go up into the mountains → Slay 4: Griffon, Harpy, Hippogriff, Air Elemental → Deliver 2 Lightning Mote → Slay 1: Thundercrest, Roc |

| The Lantern That Walked | A | Lanterns → ocean → drowned → Rare+ dungeon |
| The Baker's Stone | A | Bread → gargoyles or xorn → living stone → bulette |
| The Empty Throne | S | Deep mines → undead → gold → Epic+ dungeon |
| The Sky Is Falling | S | High altitude → flyers → lightning motes → roc |

The four new tales follow The Storm Feather. Each final letter pays a Legendary reward through the existing Guild system.

### Daily quests

| Slot | Quest | Task |
| --- | --- | --- |
| Common | Slay the restless dead | Slay 6: Zombie, Husk, Drowned, Zombie Villager |
| Common | Break old bones | Slay 5: Skeleton, Stray, Bogged |
| Common | Cut down spiders | Slay 5: Spider, Cave Spider |
| Common | Put out short fuses | Slay 3: Creeper |
| Common | Thin the worg packs | Slay 2: Worg |
| Common | End mephit mischief | Slay 2: Steam Mephit, Dust Mephit, Ice Mephit, Magma Mephit |
| Common | Fill the smith's iron order | Deliver 8 Iron Ingot |
| Common | Feed the camp kitchen | Deliver 12 Bread |
| Common | Bad soup | Slay 1: Witch |
| Common | Mop up the slimes | Slay 4: Slime |
| Common | Trim the hedges | Slay 3: Awakened Shrub, Violet Fungus |
| Common | Swat the stirges | Slay 3: Stirge |
| Common | Mean chickens | Slay 2: Cockatrice |
| Common | Save the armour | Slay 2: Rust Monster, Gray Ooze |
| Common | Warm blankets | Deliver 8 wool of any colour |
| Common | Keep the fires lit | Deliver 16 Coal |
| Common | Fill the quivers | Deliver 24 Arrow |
| Common | New boots | Deliver 6 Leather |
| Common | Mend the bridge | Deliver 24 logs of any wood |
| Common | Fish for Friday | Catch 5 things with a fishing rod |
| Common | Dig for coal | Mine 12 coal ore |
| Common | Dig for copper | Mine 12 copper ore |
| Common | Fill the barn | Feed 2 animals so they have a baby, 3 times |
| Common | Look at the sea | Go to an ocean |
| Common | Go down deep | Go below height 0 |
| Uncommon | Drive off raiders | Slay 4: Pillager, Vindicator |
| Uncommon | Send the tall strangers home | Slay 3: Enderman |
| Uncommon | Stop the burrowers | Slay 1: Ankheg |
| Uncommon | Clear the skies | Slay 1: Harpy, Griffon |
| Uncommon | Bring motes for study | Deliver 3 motes of any kind |
| Uncommon | Stock pelts for winter | Deliver 3 Worg Pelt |
| Uncommon | Collect ooze samples | Deliver 3 Ooze Jelly |
| Uncommon | Web masters | Slay 2: Ettercap |
| Uncommon | Two heads, one bone | Slay 2: Death Dog |
| Uncommon | That statue moved | Slay 2: Gargoyle |
| Uncommon | Wobbly walls | Slay 2: Gelatinous Cube, Ochre Jelly |
| Uncommon | Too hot to handle | Slay 4: Blaze |
| Uncommon | Sleepless nights | Slay 3: Phantom |
| Uncommon | Gild the guild | Deliver 8 Gold Ingot |
| Uncommon | The mage's marbles | Deliver 4 Ender Pearl |
| Uncommon | Sweet tooth | Deliver 4 Honey Bottle |
| Uncommon | The big catch | Catch 12 things with a fishing rod |
| Uncommon | Strike iron | Mine 20 iron ore |
| Uncommon | Strike gold | Mine 8 gold ore |
| Uncommon | Shake hands | Trade 6 times with villagers |
| Uncommon | Dungeon diver | Beat any dungeon |
| Uncommon | Hot sand | Go to a desert |
| Uncommon | Cold toes | Go somewhere snowy |
| Uncommon | Jungle drums | Go to a jungle |
| Rare | Hunt an owlbear | Slay 1: Owlbear |
| Rare | Hunt the land shark | Slay 1: Bulette |
| Rare | End a troll's toll | Slay 1: Troll |
| Rare | Close a basilisk's eyes | Slay 1: Basilisk |
| Rare | Ground a manticore | Slay 1: Manticore |
| Rare | Fill the tanner's hide order | Deliver 3 Owlbear Hide |
| Rare | Answer the healer's request | Deliver 2 Troll Blood |
| Rare | Now you see it | Slay 1: Phase Spider |
| Rare | Winter's teeth | Slay 2: Winter Wolf |
| Rare | The swamp stood up | Slay 1: Shambling Mound, Otyugh |
| Rare | Out of its element | Slay 2: Fire Elemental, Water Elemental, Earth Elemental, Air Elemental |
| Rare | Black bones | Slay 4: Wither Skeleton |
| Rare | A ring for the captain | Deliver 4 Diamond |
| Rare | Invisible cloak | Deliver 2 Phase Silk |
| Rare | Deep blue shine | Mine 4 diamond ore |
| Rare | Harder doors | Beat an Uncommon dungeon or a harder one |
| Rare | Through the fire | Go to the Nether |
| Rare | Top of the world | Climb above height 180 |
| Epic | Bring down a many-headed terror | Slay 1: Hydra, Chimera |
| Epic | Face the storm crest | Slay 1: Thundercrest |
| Epic | Finish the armourer's commission | Deliver 6 Bulette Plate |
| Epic | Fill the trophy hall | Deliver 2 trophies |
| Epic | Slay a living legend | Slay 1: Behir, Purple Worm, Roc (pays Legendary) |
| Epic | The oldest tree | Slay 1: Treant |
| Epic | The walking hill | Slay 1: Basalt Warden, Eclipse Behemoth |
| Epic | A crown for a king | Deliver 1 Netherite Ingot |
| Epic | Master of doors | Beat a Rare dungeon or a harder one |
| Epic | The last sky | Go to the End |

### Changing them

Quests live in `src/main/resources/eternia/registry/bounties.json` and need no code. Kinds: `hunt` (`targets`), `deliver` (`item`), `mine` (`item` is a block tag), `clear` (`item` is the lowest dungeon rarity), `fish`, `trade`, `breed`, and `explore` (`item` is a biome tag, `dim:id`, `above:y` or `below:y`). Add new tales **at the end**: saves count finished letters.

Code: `Bounties` (quests, ranks), `Ravens` (the raven's day), `Raven` (the bird you see). Art: `tools/generate_raven.py`. Playtest menu: page **Me**, search "raven". Pictures: `-Psmoke` client with `-Deternia.ravenshots=true`.
