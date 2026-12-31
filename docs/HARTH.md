# The crossroads in the forest — Harth
The fifth city, after [Aristotle's lore](lore/HARTH.md): seven small wards that agreed on a road, a scale and a bed for whoever comes through. Nobody rules it, and no player can. The Convener keeps the list of speakers for a year.

Code: `eternia/city/harth` on top of `eternia/city/town`, which every city shares (houses that look for a street: `Lanes`) ([ORDEL.md](ORDEL.md), "For developers"). Blocks: 58 pieces made by `tools/harth_props.py` and `tools/generate_architecture.py`. People: `registry/cast_harth.json` and `registry/folk_harth.json`.

## Where it stands
- In gentle, wooded hills away from the sea, 640 to 4,000 blocks from Veyr, on land nobody has been to. It is looked for once the cities before it stand or have no place. `/harth` says where it is.
- **It stands as high as the land there.** The search takes the middle height of the hills, then compares all four directions with the hills of the drawing and builds the closest one.
- A world with no fitting forest goes without, and `/harth` says so.

## Layout
x and z count from the middle of the Exchange, before turning. There is no grid: three roads wind in and lanes join them. Buildings look for a level spot beside their lane, so two edits of the plan can move a house. `HarthPlan.main` checks that every door is still reached.

| Part | Where | What is there |
| --- | --- | --- |
| **Three Ways** | the middle | The round Exchange, open on all sides, with fourteen equal seats and the distance stone; market stalls, registry, Free Hands Bureau, bank |
| **Alder Yards** | west, over the brook | Three depots, wagons, carriers' ring, scales, cartwright, saddler |
| **Mossgate** | north-west and north | Sawmill, timber store, charcoal yard, the nursery with its labelled seedlings |
| **Flint Lane** | north-east | Joiner, smithy, tailor, school, lampmaker |
| **Bound Stones** | east | The three arbiters' hall, road store, the Waykeepers' watch |
| **Lantern Row** | south-east road | Inn, tavern, Guild, the Wayhouse for people without a coin, courier |
| **Brookside** | south, by the water | Clinic, wash house, bakery, homes with gardens |
| **Orchard End** | the south | Orchard, hives, preserves, greengrocer, fields |

34 homes stand along the roads and lanes. The palisade is low and has no gates to shut.

## Getting there
Wagons go from **Ordel** and **Keldran**, and the **broker** in Thessa's Foreign Row finds a cart. The first ride is free, then 1 silver. **Every ride out of Harth is free**: a road is free when it leads both ways. As in the lore, there is no direct road from Veyr.

## People
148 people, 23 of them named, with 27 favours, city news and stories of their own. They live by the rules in [PEOPLE.md](PEOPLE.md). Jessa Whitlock, Harth's courier, lives in Veyr and is not here twice. Veyr's Merit and citizenship do not count here.

The Road Council, the Road Compact and the arbiters are talk and rooms for now, not a system.

## For operators and developers
- `/harth visit`, `/harth check` (compares the drawing with the world and counts the people; load the city first). Also in the playtest menu under World.
- `HarthPlan` draws the city, `Timber` has the houses, barns and trees, `Harth` weighs the hills and hands out homes and work.
- Test: `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` prints `harth OK`. Smoke worlds build it only with `-Deternia.ordel=true` (all cities).
