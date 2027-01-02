# Monster parts, motes, adventurer gear and the bounty board

> **Every name on this page is PROVISIONAL.** Claude chose them so the system could be built; Aristotle can rename any of them.
> - **Parts and motes:** change `"name"` in `src/main/resources/eternia/registry/monster_parts.json` and run `python3 tools/generate_hunts.py`.
> - **Gear:** change the names in `tools/generate_hunts.py` (`SETS` and the `item(...)` lines below it) and run it.
> - Ids (`barkmaul_hide`) are saved in worlds, so keep those.

All numbers are first playtest values.

## Parts and motes

Parts drop only when a player makes the kill. Looting can add one more. Each part's tooltip says which creatures carry it.

| Name (provisional) | Rarity | Dropped by |
| --- | --- | --- |
| Barkmaul Hide | uncommon | Barkmaul (1–3) |
| Rakefox Pelt | common | Rakefox (1, 60%), Glacier Ram (1–2), Dust Jackal (1, 60%) |
| Sail Feather | uncommon | Scree Hunter (1–2), Bloomwing (1–2, 80%), Cliff Sail (1, 40%) |
| Gloam Thread | uncommon | Gloam Spinner (1–2), Loomback (1, 50%), Duskweaver (1–2) |
| Slateback Plate | rare | Slateback (2–4) |
| Ploughback Chitin | uncommon | Ploughback (1–2) |
| Living Stone | uncommon | Flint Sentinel (1, 60%), Gem Burrow (1–2), Basalt Warden (2–4), Fault Knuckle (1, 50%) |
| Warden Resin | rare | Sap Warden (1–2) |
| Sourglass Lens | rare | Sourglass (1–2) |
| Quillwing Quill | uncommon | Quillwing (2–4) |
| Cave Glaze | common | Salt Slink (1, 70%), Amber Drifter (1–2), Cave Lung (1–3) |
| Heartwood | common | Pocketroot (1, 50%), Orchard Stride (1–2), Canopy Titan (2–4), Bog Crown (1, 50%) |
| Pyre Antler Horn | epic | Pyre Antler (1–2) |
| Delta Maw Fang | epic | Delta Maw (1–3) |
| Lattice Shard | epic | Storm Lattice (2–4) |
| Dune Crown Tusk | epic | Dune Crown (2–4) |
| Sky Mantle Plume | epic | Sky Mantle (2–4) |
| Fire Mote | uncommon | Furnace Heart (1–3), Kiln Tassel (1, 50%), Coal Crawler (1, 50%), Embermantle (1–2), Cinder Slug (1, 40%) |
| Water Mote | uncommon | Tide Lantern (1–3), Mistkite (1, 50%), Current Serpent (1–2) |
| Earth Mote | uncommon | Fault Knuckle (1–3), Grit Tick (1, 50%), Basalt Warden (1–2) |
| Air Mote | uncommon | Wind Chime (1–3), Glasswing (1, 40%) |
| Ice Mote | uncommon | Rime Bud (1, 50%), Glacier Ram (1, 50%), Frosthorn (1–2) |
| Lightning Mote | rare | Thundercrest (2–3), Storm Lattice (2–4) |
| Light Mote | rare | Starling Mote (1, 50%), Radiant Stag (2–3), Dawn Colossus (3–5) |
| Darkness Mote | rare | Veilmote (1, 50%), Shadeshell (1, 35%), Hollow Ray (1–3), Eclipse Behemoth (3–5) |
| Bramble Burr | common | Brambleback (1, 60%) |
| Reed Down | common | Reedstrider (1, 60%) |
| Moss Fleece | common | Mossgrazer (1, 60%) |
| Pebble Paw | common | Stonehare (1, 60%) |
| Amber Flake | common | Amberwing (1, 60%) |
| Silt Scale | common | Siltfin (1, 60%) |
| Runner's Thorn | common | Thornrunner (1–2, 80%) |
| Mire Gland | uncommon | Mirejaw (1–2, 80%) |
| Flint Fang | common | Flintmaw (1–2, 80%) |
| Warm Ash | common | Ashcrawler (1–2, 80%) |
| Lurking Root | uncommon | Rootlurker (1–2) |
| Hollow Fang | uncommon | Riftadder (1–2) |
| Fen Glow | common | Fen Lantern (1, 60%) |
| Sleepy Spore | common | Sporebell (1, 60%) |
| Skipper Plume | common | Sunskipper (1, 60%) |
| Iron Burr | common | Ironburr (1, 60%) |
| Sun Scale | common | Sunspine (1, 60%) |
| Mud Clapper | uncommon | Mud Bell (1–2) |
| Ghoul Nail | uncommon | Ghoul (1–2, 80%) |
| Mimic Tongue | uncommon | Lockjaw (1), Crackpot (1), Earworm (1) |

## Field tools

Asked for on 2 Jan 2027: everyday hunting should pay off, not only bosses. 19 creatures and the three mimics dropped nothing of their own. Now **every creature of Eternia leaves something special**, and each new material makes one small thing (`Fieldcraft`). They are cheap and weaker than anything a boss leaves. They have no hold on bosses or mythical beasts. Against players they follow the same rules as every other item. Names and numbers are Claude's and *provisional*.

| Made | From | What it does | Lasts | Rest |
| --- | --- | --- | --- | --- |
| **Prickle Paste** x2 | 2 Bramble Burr, clay ball | For 30 seconds, whoever hits you by hand takes 2 damage. | once | 2 s |
| **Reed Snorkel** | 2 Reed Down, sugar cane | Under water: a full breath of air. | 40 times | 10 s |
| **Moss Bandage** x2 | Moss Fleece, paper | Heals 2 hearts over 10 seconds. | once | 10 s |
| **Skipping Stone** | 2 Pebble Paw, cobblestone, string | Hop forward over the ground. | 64 times | 10 s |
| **Amber Lozenge** x2 | Amber Flake, sugar, paper | Ends poison, and fills you up a little. | once | 3 s |
| **Mud Mask** x2 | Silt Scale, mud | For 1 minute, monsters notice you from half as far. | once | 2 s |
| **Thorn Caltrops** x4 | 2 Runner's Thorn, iron nugget | Foes within 4 blocks take 2 damage and are slow for 5 seconds. | once | 5 s |
| **Venom Vial** x2 | Mire Gland, glass bottle | Your next 3 hits poison for 5 seconds. | once | 5 s |
| **Miner's Molar** x2 | Flint Fang, coal | Dig faster for 90 seconds. | once | 2 s |
| **Ash Blanket** x2 | 2 Warm Ash, paper | Puts you out. Fire can't hurt you for 20 seconds. | once | 10 s |
| **Grab Root** x2 | Lurking Root, bone meal | Holds a foe you look at for 3 seconds, up to 12 blocks away. Not bosses. | once | 8 s |
| **Numbing Needle** x4 | Hollow Fang, stick, feather | A foe you look at hits weaker for 8 seconds, up to 12 blocks away. | once | 3 s |
| **Jar of Glow** x2 | Fen Glow, glass bottle | Foes within 16 blocks glow for 15 seconds, also behind walls. | once | 5 s |
| **Spore Puff** x2 | 2 Sleepy Spore, paper | Monsters within 6 blocks lose you for a moment. Not bosses. | once | 15 s |
| **Skipper Snack** x2 | Skipper Plume, bread | Run faster for 45 seconds. | once | 3 s |
| **Burr Magnet** | 4 Iron Burr, iron ingot, redstone | Everything that lies within 8 blocks comes to you. | 96 times | 5 s |
| **Pocket Sun** x2 | 2 Sun Scale, torch | Undead within 7 blocks burn for 4 seconds. | once | 10 s |
| **Supper Bell** | Mud Clapper, brick, gold nugget | Farm animals within 24 blocks walk to you. | 96 times | 10 s |
| **Grave Salt** x2 | Ghoul Nail, bone meal, sugar | For 20 seconds, undead leave you alone until you hit them. Not bosses. | once | 5 s |
| **Grabby Tongue** | Mimic Tongue, slime ball, stick | Pulls a foe you look at towards you, up to 12 blocks away. Not bosses. | 48 times | 6 s |

The recipes are shapeless. The tooltip of a material says who drops it and what it makes. To add one: a part with `"makes"` in `monster_parts.json`, a line in `FIELD` and a picture in `tools/field_icons.py`, a `make(...)` in `Fieldcraft`, then run `generate_hunts.py` and `generate_creatures.py`. The launch test ("hunts OK") uses every one of them. `SPOILS_ONLY=1 ./gradlew runServer -Psmoke` runs it in under a minute.

## Adventurer gear

| Gear (provisional name) | Made from | Where it sits |
| --- | --- | --- |
| Hunter's Hood, Vest, Leggings, Boots | hides, Mythril, leather, plus Gloam Thread (leggings) and Scree Hunter Feathers (boots) | just above iron; each piece adds 2% speed |
| Slateback Helm, Cuirass, Greaves, Sabatons | Slateback Plates, Ploughback Chitin, Star Metal | between diamond and netherite |
| Mythril Sword | 2 Mythril, Heartwood | 6.5 damage |
| Star Metal Sword | 2 Star Metal, 2 Quillwing Spines, Relic Hilt | 7.5 damage (the Adamantite Blade does 9) |
| Resin Draught | Warden Resin, glistering melon, bottle | Regeneration for 45s |
| Stoneward Tonic | Sourglass Lens, Living Stone, bottle | Resistance for 60s |
| 8 arrows | Quillwing Quill, stick, feather | |

## The metal chain

These metals also have hunting recipes. Star Metal is made from the Stardust of fallen stars and Mythril.

| Metal | Hunter's recipe | What the spoils replace |
| --- | --- | --- |
| Mythril ×2 | 2 iron, 2 motes, 1 common crystal dust | most of the crystal dust |
| Pure Mythril | 2 Mythril, gold, 2 Warden Resin or Cave Glaze | the uncommon crystal dust |
| Adamantite | 4 Pure Mythril, 4 Star Metal, 1 trophy | the netherite ingot |

A **trophy** is a Pyre Antler Horn, Delta Maw Fang, Lattice Shard, Dune Crown Tusk or Sky Mantle Plume. Nth Metal is available in loot and cannot be crafted.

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

- **4 daily quests** (Common, Uncommon, Rare, Epic), **1 tale** and **1 Wanted boss**. They belong to you, so every board shows the same ones.
- New daily quests come every Minecraft day (20 minutes). An accepted one stays until it is paid or you give it up.
- Only what you do **after accepting** counts. Kills from spawners and ore mined with Silk Touch don't.

- **Wanted:** a boss from 14 levels below you to 4 above, only one that turns up by itself in a world you have been to. It pays **twice** the coins and Guild points of its satchel. While the quest is open that boss comes to you **twice as often** and doesn't wait its day. Everybody who earns the win is paid.

### Guild ranks

| Rank | F | E | D | C | B | A | S |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Guild points | 0 | 4 | 12 | 30 | 60 | 110 | 180 |

A Common quest gives 1 point, Uncommon 2, Rare 4, Epic 8, Legendary 12. **Each new rank gives a satchel, 10% more coins per quest and a faster raven.** Some tales need a rank.

### Tales

Told one letter at a time, in this order.

| Tale | Rank | Letters |
| --- | --- | --- |
| The Missing Wagon | F | Go into a forest → Slay 4: Spider, Cave Spider → Deliver 6 Bread → Slay 5: Rakefox, Wolf, Zombie |
| The Toll Bridge | E | Mine 8 iron ore → Deliver 64 planks of any wood → Go to a river → Slay 1: Sap Warden |
| The Bell Under the Hill | C | Go below height -40 → Slay 15: Zombie, Skeleton, Husk, Stray, Bogged, Zombie Villager, Drowned, Ghoul → Deliver 12 Gold Ingot → Beat an Uncommon dungeon or a harder one |
| The Storm Feather | A | Go up into the mountains → Slay 4: Scree Hunter, Cliff Sail, Bloomwing, Wind Chime → Deliver 2 Lightning Mote → Slay 1: Thundercrest, Sky Mantle |

| The Lantern That Walked | A | Lanterns → ocean → drowned → Rare+ dungeon |
| The Baker's Stone | A | Bread → flint sentinels or gem burrows → living stone → slateback |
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
| Common | Thin the rakefox packs | Slay 2: Rakefox |
| Common | Quiet the mana whorls | Slay 2: Mistkite, Grit Tick, Rime Bud, Kiln Tassel |
| Common | Fill the smith's iron order | Deliver 8 Iron Ingot |
| Common | Feed the camp kitchen | Deliver 12 Bread |
| Common | Bad soup | Slay 1: Witch |
| Common | Mop up the slimes | Slay 4: Slime |
| Common | Trim the hedges | Slay 3: Pocketroot, Sporebell |
| Common | Swat the stirges | Slay 3: Fen Lantern |
| Common | Mean chickens | Slay 2: Sunspine |
| Common | Save the armour | Slay 2: Ironburr, Salt Slink |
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
| Common | Itchy mattresses | Deliver 3 Bramble Burr |
| Common | Cough season | Deliver 3 Amber Flake |
| Uncommon | Drive off raiders | Slay 4: Pillager, Vindicator |
| Uncommon | Send the tall strangers home | Slay 3: Enderman |
| Uncommon | Stop the burrowers | Slay 1: Ploughback |
| Uncommon | Clear the skies | Slay 1: Cliff Sail, Scree Hunter |
| Uncommon | Bring motes for study | Deliver 3 motes of any kind |
| Uncommon | Stock pelts for winter | Deliver 3 Rakefox Pelt |
| Uncommon | Collect ooze samples | Deliver 3 Cave Glaze |
| Uncommon | Web masters | Slay 2: Loomback |
| Uncommon | Two heads, one bone | Slay 2: Dust Jackal |
| Uncommon | That statue moved | Slay 2: Flint Sentinel |
| Uncommon | Wobbly walls | Slay 2: Cave Lung, Amber Drifter |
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
| Uncommon | The hedge walked off | Deliver 2 Lurking Root |
| Uncommon | Cold feet | Deliver 4 Warm Ash |
| Rare | Hunt a barkmaul | Slay 1: Barkmaul |
| Rare | Hunt the slateback | Slay 1: Slateback |
| Rare | Clear the sap warden | Slay 1: Sap Warden |
| Rare | Close a sourglass's eyes | Slay 1: Sourglass |
| Rare | Ground a quillwing | Slay 1: Quillwing |
| Rare | Fill the tanner's hide order | Deliver 3 Barkmaul Hide |
| Rare | Answer the healer's request | Deliver 2 Warden Resin |
| Rare | Now you see it | Slay 1: Gloam Spinner |
| Rare | Winter's teeth | Slay 2: Glacier Ram |
| Rare | The swamp stood up | Slay 1: Bog Crown, Mud Bell |
| Rare | Out of its element | Slay 2: Furnace Heart, Tide Lantern, Fault Knuckle, Wind Chime |
| Rare | Black bones | Slay 4: Wither Skeleton |
| Rare | A ring for the captain | Deliver 4 Diamond |
| Rare | Invisible cloak | Deliver 2 Gloam Thread |
| Rare | Deep blue shine | Mine 4 diamond ore |
| Rare | Harder doors | Beat an Uncommon dungeon or a harder one |
| Rare | Through the fire | Go to the Nether |
| Rare | Top of the world | Climb above height 180 |
| Rare | Lick and stamp | Deliver 2 Mimic Tongue |
| Rare | Evidence, please | Deliver 4 materials from bosses |
| Epic | Bring down a many-headed terror | Slay 1: Delta Maw, Pyre Antler |
| Epic | Face the storm crest | Slay 1: Thundercrest |
| Epic | Finish the armourer's commission | Deliver 6 Slateback Plate |
| Epic | Fill the trophy hall | Deliver 2 trophies |
| Epic | Slay a living legend | Slay 1: Storm Lattice, Dune Crown, Sky Mantle (pays Legendary) |
| Epic | A loan for the museum | Deliver 1 trophy of a boss (pays Legendary) |
| Epic | The oldest tree | Slay 1: Canopy Titan |
| Epic | The walking hill | Slay 1: Basalt Warden, Eclipse Behemoth |
| Epic | A crown for a king | Deliver 1 Netherite Ingot |
| Epic | Master of doors | Beat a Rare dungeon or a harder one |
| Epic | The last sky | Go to the End |

### Changing them

Quests live in `src/main/resources/eternia/registry/bounties.json` and need no code. Kinds: `hunt` (`targets`), `deliver` (`item`; `boss:material` and `boss:trophy` are those of any boss), `mine` (`item` is a block tag), `clear` (`item` is the lowest dungeon rarity), `fish`, `trade`, `breed`, and `explore` (`item` is a biome tag, `dim:id`, `above:y` or `below:y`). Add new tales **at the end**: saves count finished letters.

Code: `Bounties` (quests, ranks), `Ravens` (the raven's day), `Raven` (the bird you see). Art: `tools/generate_raven.py`. Playtest menu: page **Me**, search "raven". Pictures: `-Psmoke` client with `-Deternia.ravenshots=true`.
