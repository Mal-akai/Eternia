# The city of the Two Banks — Ordel
The second city, after [Aristotle's lore](lore/ORDEL.md): a farming and trading commonwealth on a river, known for its clinic. Nobody rules it. A First Steward keeps the accounts honest and the Commons decide.

Code: `eternia/city/ordel` on top of `eternia/city/town`, which every city shares. Blocks: 46 pieces made by `tools/ordel_props.py` and `tools/generate_architecture.py`. People: `registry/cast_ordel.json` and `registry/folk_ordel.json`.

## Which worlds get it
- **New worlds:** always looked for, once Veyr is finished.
- **Worlds that already exist:** yes, also those without Veyr, but **only on land nobody has ever been to**. A site is refused if a single chunk of it is saved or loaded. Nothing a player built, dug or saw is changed.
- **Worlds with no fitting free land** within about 4,000 blocks do not get it. `/ordel` says so.
- The site is chosen from the land the world would make, 640 to 4,000 blocks from Veyr (or from the start of the world). Flat land beside water costs least. That is about 1.5 seconds of work, spread over ticks. Building takes 8 ms a tick and carries on after a restart.

## Layout
North is -Z. x and z count from the middle of the bridge (`/ordel` gives it). 224x224 blocks, the river runs north to south and on into the land until it meets water.

| Part | Where | What is there |
| --- | --- | --- |
| **The Broad Crossing** | 0, 0 | The bridge between the banks |
| **Commons side** | west | Market with seven stalls, Commons Hall with registry and treasury, bank, bookshop, Guild, Repair Row (smith, potter, mason) |
| **Clinic side** | east | Inn, bakery, wagon house, clinic, dispensary, college with its herb court |
| **High Steps** | north-east, 6 higher | Reserve, school, public kitchen, watch tower: dry when the river is not |
| **Millbank** | north-west | Water mill, wheelwright, granary |
| **Reed Quay** | south-west | Fish stalls, weigh house, warehouses, boathouse |
| **Sedgeward** | south-east | Seed house, the stage, fields |

49 homes stand in between. There are no walls: Ordel trusts its river and its watch.

## Getting there
The **wagoner** at Veyr's stables by the south gate drives to Ordel, and one at Ordel's wagon house drives back. The first ride to Ordel is free, then 1 silver. The ride back is always free, so nobody is stranded. From Ordel's quay the **harbour master** sails on to [Thessa](THESSA.md). `/ordel` tells everyone where it stands.

## People
177 people, 22 of them named, with 25 favours of their own, city news and four stories. They live by the same rules as the people of Veyr ([PEOPLE.md](PEOPLE.md)): `Ordel.people` hands out homes and work, and `Townsfolk` keeps the roster.
- `cast_ordel.json` is laid beside `cast.json`; each person has a `city`. Ids never change.
- `folk_ordel.json` lays Ordel's trades and lines over the shared roles in `folk.json`.

## For developers
- `Canvas` is a drawing in memory and knows nothing of Minecraft. `OrdelPlan` draws the city with it, using the walls, roofs, doors and rooms in `Builder`.
- **A next city** is one class that extends `Town` (site, homes and work, texts), one that extends `Plan` (the drawing), `cast_<id>.json` and `folk_<id>.json`, one line in `Lines.CITIES`, one in `Eternia.java` before `Town.register()`, and its routes in `Town.trips` (a list: one driver can go to several cities). A city by the sea or a river gets its height from the sea; one in the hills sets `Search.floor` in `cost`, as Keldran does. The search, building, `/<id>` commands, checks and people come with it. Cities are built one after another. Nothing of Veyr's institutions is assumed.
- Operators: `/ordel visit`, `/ordel check` (compares the drawing with what stands there and says who is missing; load the city first). Also in the playtest menu under World.
- Test: `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` prints `ordel OK`: everyone finds a way from home to work, every block exists, and no visited chunk is ever chosen. Smoke worlds build Ordel only with `-Deternia.ordel=true`.
