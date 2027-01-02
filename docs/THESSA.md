# The city of the Open Harbour — Thessa
The third city, after [Aristotle's lore](lore/THESSA.md): a harbour republic of merchants, sailors and people who keep good records. The Open Harbour Council decides; no fleet and no house owns the quay.

Code: `eternia/city/thessa` on top of `eternia/city/town`, which every city shares ([ORDEL.md](ORDEL.md), "For developers"). Blocks: 57 pieces made by `tools/thessa_props.py` and `tools/generate_architecture.py`. People: `registry/cast_thessa.json` and `registry/folk_thessa.json`.

## Where it stands
- On a coast with open water in front of it, 640 to 4,000 blocks from Veyr, on land nobody has been to. It is looked for once Ordel stands or has no place. `/thessa` says where it is.
- **The city turns to face the sea.** All four directions are compared with the land and the cheapest one is built, so little is cut or filled. In plan coordinates the sea is always south (+Z); `Town.State` turns them into the world's.
- A world with no fitting coast goes without, and `/thessa` says so.

## Layout
x and z count from the compass in the plaza, before turning. The city climbs away from the water in terraces, so every house sees the ships.

| Part | Where | What is there |
| --- | --- | --- |
| **Salt Quay** | the waterfront | Five warehouses, harbour master, weigh house, market under striped sailcloth, piers with ships, cranes |
| **The Exchange** | above the plaza | Trading floor, public slate, clock tower; upstairs the council's ring of equal seats |
| **Glass Lane** | second terrace | Glassworks, pottery, lamps, bank, smithy, books. The courts between are empty so that fire can't jump |
| **Foreign Row** | east along the road | Inn, tavern, Guild, brokers |
| **Long Reach** | west | Shipyard with two slips, sail loft, rope walk, fishers' cottages |
| **Breakwater Rise** | the headland, east | The light, the High Store, the watch, the house of the wards, Kora's garden of winds |
| **Wind Gardens** | the top | Clinic, school, cisterns, drying frames and beds of greens |

40 homes stand in rows along the terraces.

## Getting there
The **harbour master** at Ordel's quay sails to Thessa. The first crossing is free, then 1 silver; the way back is always free. If a world has no Ordel, the wagoner in Veyr drives to Thessa instead.

## People
163 people, 23 of them named, with 24 favours, city news and stories of their own. They live by the rules in [PEOPLE.md](PEOPLE.md). Veyr's Merit, citizenship and elections do not count here.

## For operators and developers
- `/thessa visit`, `/thessa check` (compares the drawing with the world and counts the people; load the city first). Also in the playtest menu under World.
- `ThessaPlan` draws the city, `Port` has the houses, ships and halls, `Thessa` weighs the coast and hands out homes and work.
- Test: `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` prints `thessa OK`. Smoke worlds build it only with `-Deternia.ordel=true` (all cities).
