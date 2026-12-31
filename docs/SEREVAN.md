# The lit window in the pass — Serevan
The sixth and last city, after [Aristotle's lore](lore/SEREVAN.md): refugees found an empty fortress in a mountain pass and never left. Six people vote, the Marshal does not, and no player can rule it. The gate is held for those behind it, and it is never locked.

Code: `eternia/city/serevan` on top of `eternia/city/town`, which every city shares ([ORDEL.md](ORDEL.md), "For developers"). Blocks: 74 pieces made by `tools/serevan_props.py` and `tools/generate_architecture.py`. People: `registry/cast_serevan.json` and `registry/folk_serevan.json`.

## Where it stands
- On a cold slope in high country, 640 to 4,000 blocks from Veyr, on land nobody has been to. It is looked for once the cities before it stand or have no place. `/serevan` says where it is.
- The search lays the drawing over the hills in all four directions and takes the direction and the height that fit best. The two peaks are part of the drawing, so they are always there.
- A world with no fitting slope goes without, and `/serevan` says so.

## Layout
x and z count from Refuge Court, before turning; north is up the pass. The city steps down to the south in terraces of four blocks. The roads name their own heights in `SerevanPlan.ROADS`, the hillside is cut to them, and buildings look for a spot beside their road, so two edits of the plan can move a house. `SerevanPlan.main` checks that every door is still reached.

| Part | Where | What is there |
| --- | --- | --- |
| **The wall** | the north | Twelve blocks high from peak to peak, laid in three ages: old and mossy in the west, mended in the east. The gatehouse is the city's emblem: two dark points and a lit window. Steps left and right of the gate lead up to the walk |
| **Watch Terrace** | behind the wall | Pass Watch, map room, council offices, Relief Service, Works Service, training yard, welcome house |
| **Refuge Court** | the middle | The open hearth, the hall with six equal seats, the Court of Passage with its three, market stalls |
| **Old Barracks** | west | Clinic, the Open Refuge with free beds, school, Refuge Voice |
| **Lantern Quarter** | south-east | Kitchen, bakery, quilter, bank, Guild, books, the Second Bell |
| **Stone Fold** | east | Glass house, goat pens, cold frames, greengrocer |
| **Pass Stores** | south-west | Two depots and a counter where anyone may ask to see any sack |
| **Lower Roads** | the south | Wagons, cart repairs, smithy, the Left-On Lantern inn |
| **Cairn Garden** | a ledge in the west | Stones with names, lamps, benches, no statue |
| **High Walk** | the eastern shoulder | The path to the beacon and the view; it ends on top of the wall |

32 homes stand along the roads. A hut with beds stands outside the gate.

## Getting there
The **wagoners** in **Veyr** and in **Ordel** drive up. The first ride is free, then 1 silver. **Every ride out of Serevan is free.** As in the lore there is no direct road to Keldran, Harth or Thessa.

## People
PEOPLECOUNT people, 25 of them named, with 28 favours, city news and stories of their own. They live by the rules in [PEOPLE.md](PEOPLE.md). Tallis Thornbury, Serevan's observer, lives in Veyr and is not here twice. Veyr's Merit and citizenship do not count here.

The council, the Winter Safeguard and the Court of Passage are talk and rooms for now, not a system.

## For operators and developers
- `/serevan visit`, `/serevan check` (compares the drawing with the world and counts the people; load the city first). Also in the playtest menu under World.
- `SerevanPlan` draws the pass and the city, `Masonry` has the walls, houses, halls and trees, `Serevan` weighs the hills and hands out homes and work. What it shares with Harth, houses that look for a street, is `eternia/city/town/Lanes`.
- Test: `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` prints `serevan OK`. Smoke worlds build it only with `-Deternia.ordel=true` (all cities).
