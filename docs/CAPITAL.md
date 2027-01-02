# The city above Avalon — Veyr
Provisional city name: **Veyr**. The Tower to Heaven and Beacon survived Ragnar's destruction of Avalon. Magika-saturated magma beneath the ruins supplies geothermal warmth and humidity.

## Layout (since 0.24)
North is -Z. The tower stands at 0,0; everyone arrives beside it, looking north at the palace. `CityPlan` decides what stands on each 16x16 plot, `Quarters` draws everything larger or stranger than one house, `Capital` draws the houses and runs the city.

| Quarter | Where (x, z) | What is there |
| --- | --- | --- |
| **City walls** | outer face at -128 and 127 | 10 blocks high with a walkway, 34 towers with ladders, gates west (-128, 0), south (0, 128) and east (128, 0) |
| **Royal quarter** | -48…47, -112…-49 | Palace with throne hall, banquet hall, council room, royal chambers, gallery; formal garden and fountain in front |
| **The Eight Courts** | both sides of the palace, z below -48 | The eight Great Houses (`CityPlan.court`), each in its own hedged 32x32 garden |
| **Centre** | -48…47, -48…47 | Guild, bank, forge, library, inn, bakery, infirmary, two merchants, twelve different shops, 32 open stalls on eight market plots |
| **Homes** | x below -48, z above -48 | 35 homes in streets that face each other, two village greens with wells |
| **Harbour** | x from 80 | One basin on each side of a causeway, piers, two ships; warehouses and the aquarium on the way there |
| **South** | z from 48 | Farms, gardens, windmill, theatre, training yard, hot spring, stables at the gate |

Two terraces climb north (+3, +6), one climbs west (+3), the harbour lies at -3. Stairs replace the jumps wherever a street changes height. Outside the walls the land is shaped for 16 blocks, one block per step, so every gate can be walked through.

King Ilyan sits on the throne. Who lives here: docs/PEOPLE.md.

## Generation and persistence
- New ordinary Overworld saves (zero elapsed game ticks at server start) get the city once. Existing worlds without a capital are marked disabled, not modified. CI smoke worlds opt out.
- Uses center terrain height with a minimum of 65, cuts columns and fills the ground solid, a chunk's columns at a time within 8 ms per tick: about 45 seconds. Progress is saved and resumes after a restart.
- World spawn is changed only on completion. Tutorial graduates wait in the White Room until then. First-time players are sent to the city once; the mark is kept through death.
- /capital reports progress and locations; OP /capital visit goes to the plaza.
- **Worlds with the first Veyr (0.12 to 0.23, 192 blocks wide) keep it**, with its own bounds and heights (`CityPlan.First`). OP `/capital rebuild` explains, `/capital rebuild confirm` replaces it. It overwrites everything within 144 blocks of the tower, also outside the old walls. Players inside cannot be hurt while it runs and are put on the plaza afterwards. The old residents are removed. `Capital.modern(level)` tells the two apart.
- A resident of the walled city carries the tag eternia_capital_v2 (added when it joins the world). One without it is from the first Veyr and is not loaded.

## Content
The guild provides the bounty board. The bank opens the Eternia Currency UI. The market sells and buys ordinary goods in silver; Gribble sells mystery potions for ten silver. Both restock once per Minecraft day. The public forge has the modular workstations. Crops can be harvested and replanted. No building holds free storage or loot.
The guild mews (-24,-24) has a covered roost, two resting dogs and a keeper; the resident raven is visual only. The dogs are protected residents.

No guaranteed invulnerability: the city blocks ordinary PvP/attacker damage, new hostile mob joins, most building placement/breaking and explosion block damage, and tectonic terrain edits. Fall, lava, status damage, Gribble's RP-death effect and direct custom mutations can still be dangerous. Operators in creative can edit.

## Rooms and streets (since 0.27)
- `RoomPlans` holds every room as a text floor plan, one word for each column of blocks; its class comment lists the words. `Rooms` turns words into blocks. To change a room, change its plan. `java src/main/java/eternia/city/RoomPlans.java` checks sizes, words and that people can walk, in a few seconds.
- `RoomPlans` also gives each Great House its colours, floor, garden and roof mark. `Quarters.manor` builds all eight from it.
- `house_<id>_crest` hangs beside the door of each hall at eye height: outside at (14, 17) and (17, 17) from the plot's north-west corner, inside at (14, 15) and (17, 15), and once at the gate. A right-click on it opens the house book (docs/HOUSES.md).
- A plan must leave the places in `Citizens` (its `SPOTS`, for the halls) free, because people stand there.
- Four signposts stand at the corners of the plaza (`Quarters.POSTS`).

## Geothermal climate
Local heat decays over 260 blocks. Within 140 blocks, temperature is floored at 0.8 (Eternia/vanilla temperature units), including winter. The living-world moisture target rises; capital crops skip the normal seasonal growth restriction. Coordinates are synced to the vanilla temperature hook via a capital-enabled flag on the existing season packet. The local warm climate is a mechanic, not merely a visual shader.
The harbour is an artificial enclosed basin, not an ocean on every seed. The tank gallery contains a glass enclosure with coral, kelp and tropical fish. Beneath the core library, a two-block-wide staircase descends into the old Avalon archive and connects to a geothermal grotto with a fenced boardwalk, contained water, a sealed lava vent, crystal masonry and hanging cave vines. These are public decorative areas, not new dungeons or loot sources. Their vertical footprint is included in city protection.
Deep natural magma caverns, buried Avalon dungeons, a natural tropical biome and forest transition, terrain-adaptive outskirts, dynamic jobs, additional guild progression, custom NPC models, player housing and the full 500×500 target are subsequent work. Existing played worlds are never retroactively overwritten; use a new test save for the expanded layout.

## Verification
- java src/main/java/eternia/city/CityPlan.java: all 36,864 columns cover the plan once, service placement, arrival, radial heat decay, terrace grades, shoreline area, pier and archive access.
- `./gradlew runServer -PveyrLayoutCheck` on a new world: builds the whole city, then checks that everyone is there once, the crests hang and the places of people are free, and stops. Run it again on the same world to check a restart. It writes `run/veyr-layout-roster.txt`; delete that with the world.
- Minecraft smoke startup: checks save-data roundtrip and real block placement for a tower column, guild board and forge, aquarium water, pier deck, archive staircase and grotto boardwalk, plus the ordinary currency merchant stock in scratch chunks. The full city generation, client visuals, restarts and many-seed terrain adaptability require a dedicated world playtest.

**The other cities:** a wagoner at the stables by the south gate drives to [Ordel](ORDEL.md), [Keldran](KELDRAN.md) and [Serevan](SEREVAN.md); from Ordel a ship goes on to [Thessa](THESSA.md) and a wagon to [Harth](HARTH.md).

**The people:** who lives where follows from this plan, see [PEOPLE.md](PEOPLE.md) and `city/Citizens.java`.
