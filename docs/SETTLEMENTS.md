# Settlements: a city of your own

A player plants a **City Banner**, settlers come, gather and build. The player decides what and where; the people do the work. No player rules Veyr or another drawn city: ruling happens here, and it is kept light.

Package `eternia.settle`. Numbers: `Rules` and `eternia/registry/settlements.json`. Words: `folk_settle.json`. Art, models and recipes: `python3 tools/generate_settlements.py`.

## Founding
- Overworld, open and flat ground, 160 blocks from the cities and 220 from the next settlement. One settlement for each player; friends can be added with `/settlement friend`.
- It begins with 4 people, 220 wood, 120 stone, 60 food, 10 metal and a plan for a City Store and two tents. That camp stands after about 5 minutes.
- The banner and the store can't be broken. Giving up is a button on the page.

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
- **Damage:** builders look at every loaded building and mend it with materials from the store. What the founder or a friend takes off stays off.
- **Ruin:** when the last one leaves. Buildings stay. Anyone can claim it for 1 gold, and four people come back.
- **Time** counts only while the founder or a friend plays, at half speed while nobody is near.

## The Builder's Wand
Right-click for the page, pick a building, point at the ground up to 40 blocks away and right-click: its front looks at you, and an outline shows green or red whether it fits. Sneak and right-click empties the wand. With a block in the other hand, two corners fill a wall or floor; the store pays. It can also copy something the player built, up to 16 blocks each way, as a plan of their own.

## For developers
- `Draft` is the drawing board (walls, roofs, windows, six palettes), `Plans` the 16 drawings. 0,0,0 is the ground at the middle of the front; the front is +z. A new building is one drawing and one entry in `settlements.json`.
- `Settlers` answers for places that begin with `settle_` and hands every other question to the next `Citizen.Town`.
- Test: `SETTLE_ONLY=1 ./gradlew runServer -Psmoke` prints `settlements OK`. It builds all drawings and runs one settlement from its banner to a ruin and back.
- Operators: `/settlement admin found | fill | finish | grow | hurt | ruin | roll | plan <building> | show <land>`. `show` puts all 16 buildings side by side.
