# Settlements: a city of your own

A player plants a **City Banner**, settlers come, gather and build. The player decides what and where; the people do the work. No player rules Veyr or another drawn city: ruling happens here, and it is kept light.

Package `eternia.settle`. Numbers: `Rules` and `eternia/registry/settlements.json`. Words: `folk_settle.json`. Art, models and recipes: `python3 tools/generate_settlements.py`.

## Founding
- Overworld, open and flat ground, 160 blocks from the cities and 220 from the next settlement. One settlement for each player; friends can be added with `/settlement friend`. The same command removes one, also while they are away.
- It begins with 4 people, 400 wood, 120 stone, 60 food, 20 metal and a plan for a City Store and two tents. That camp stands after about 5 minutes.
- The banner and the store can't be broken. Giving up is a button on the page. If a bomb or a spell takes them away anyway, they come back within a second (`Life.keep`).

## Stages
| Stage | People | Reach | Needs |
| --- | --- | --- | --- |
| Camp | 8 | 40 | the banner |
| Village | 16 | 56 | 6 people, cottage, lodge, quarry, farm |
| Town | 26 | 72 | 12 people, 3 cottages, well, mine, inn, watchtower, and the player brings 4 Mythril ingots |
| City | 36 | 96 | 22 people, hall, 3 town houses, smithy, garden, storehouse, 2 watchtowers, and the player brings 4 Star Metal ingots |

## How it runs
- **Gathering:** a minute of work brings 9 wood, 8 stone, 5 food or 2.5 metal for each worker of that trade; people without a trade pick up a little. What the player says matters most brings 60% more. Nothing is taken out of the world.
- **Building:** one block at a time from the store, 10 ticks a stroke for each builder. Natural ground, trees and plants are cleared; nothing a player built is ever replaced. A finished building gets a path to the banner.
- **Trade Post:** lots of 64 (16 for metal) for 30, 20, 60 and 60 copper; selling pays 5, 5, 10 and 20. Orders arrive at once.
- **Mood** 0 to 100 from food, beds, houses instead of tents, inn, well, garden, hall, towers, and damage. From 45 new people come when a bed is free. Under 25 they leave, one by one.
- **Damage:** builders look at every loaded building and mend it with materials from the store. What the founder or a friend takes off stays off. Someone who isn't a friend can break a block of a standing building but gets nothing for it (`Crew.mends`).
- **Trophy Hall** (from Village on): right-click in it, or on the banner or the store, with the **trophy of a boss**. It hangs there for good, one of each boss, the strongest in the middle. Mood +3 for the first and +1 for each more, 12 at most; **3% fewer raiders** for each, 45% at most; and your people pay you 20 copper + 2 for each level of the boss. 25 fit on show, every one counts. What you see are pictures: nothing can be taken or doubled, and a ruined hall shows nothing until it is mended (`Trophies`).
- **Ruin:** when the last one leaves. Buildings stay. Anyone can claim it for 1 gold, and four people come back.
- **Time** counts only while the founder or a friend plays, at half speed while nobody is near.
- **What a block costs:** 1 in the first building of a plan. The wand, copied plans and mending pay what it is really worth (`Stuff.cost`: logs 4, hay 18, wool 3, a bell 24, an anvil 31), or goods would multiply. A block added to `Stuff` that can be taken apart again needs its price there.

## Dangers
From **Village** on. Always announced **3 minutes** before, only while the founder or a friend is within 128 blocks, the first after 20 minutes and then every 35 to 65. People without a post go home. `Perils` holds the rules, `Guards` what the towers do.

| Danger | What it does | Science | Magic |
| --- | --- | --- | --- |
| Raiders | 5, 12 or 18 from one side for up to 5 minutes. They smash up to 35, 140 or 220 blocks and steal. A Village meets only Pillagers, who break things at half the speed; Vindicators come from a Town on. | **Arc Tower**: 7 damage every 2 seconds within 28 blocks, jumps to 3 more; uses metal | **Ward Stone**: 1.5 damage a second and slowness within 22 blocks, and no building within 26 is smashed; uses food |
| Earthquake (from Town) | brings down 12 to 15% of the blocks | **Steadying Engine** | **Stone Circle** |
| Storm | 4 to 8%, and lightning | the same two | the same two |
| Drought, heatwave, frost, endless rain | the world's own weather (`Disasters.Climate`): farms bring 40 to 70% | **Glasshouse** | **Hearth Shrine** |

- One answer leaves 15% of the damage of a quake or storm, two leave 3%. A building only protects while it stands (under half broken) and somebody works in it: an **engineer** or a **mage**.
- Science asks the player for a technology (Arc Weapons, Arcana Generator, Steam Boiler), magic for 3 or 5 known spells.
- A real earthquake of the world of magnitude 4 or more is felt in settlements near it. On Peaceful no raiders come.
- Beaten raiders are worth 20 copper for each stage to every friend who is there. Coming through anything gives mood +8 for 20 minutes.
- If every friend walks away or falls, the raiders leave after 40 seconds with a tenth of the store. Raiders whose land is asleep are never counted as beaten.
- Raiders of a Village are always ordinary creatures; from a Town on they can be Awakened, Ascendant or Sovereign.
- Measured from camp to Village with the older start (220 wood, 10 metal): about 20 minutes with 200 logs, 280 cobblestone and 10 iron brought, well over an hour by waiting alone. A camp finds no metal, so it starts with enough for its first four buildings and a few repairs.
- The City Store block is never broken, and settlers can't be hurt.
- **The city's book** keeps up to 60 great days: the founding, each stage, every danger, ruin and return. Settlers quote it, and so do people in Veyr and the other cities.

## The Builder's Wand
Right-click for the page, pick a building, point at the ground up to 40 blocks away and right-click: its front looks at you, and an outline shows green or red whether it fits. Sneak and right-click empties the wand. With a block in the other hand, two corners fill a wall or floor; the store pays. It can also copy something the player built, up to 16 blocks each way, as a plan of their own.

## For developers
- `Draft` is the drawing board (walls, roofs, windows, six palettes), `Plans` and `GuardPlans` the 23 drawings. 0,0,0 is the ground at the middle of the front; the front is +z. A new building is one drawing and one entry in `settlements.json`.
- `Settlers` answers for places that begin with `settle_` and hands every other question to the next `Citizen.Town`.
- Test: `SETTLE_ONLY=1 ./gradlew runServer -Psmoke` prints `settlements OK`. It builds all drawings and runs one settlement from its banner to a ruin and back.
- Operators: `/settlement admin found | fill | finish | grow | hurt | peril raid, quake or storm | ruin | roll | trophies | plan <building> | show <land>`. `show` puts all 23 buildings side by side.
