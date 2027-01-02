# Changing the land, and a world that remembers

GOD chose this on 31 December 2026: a city of your own, science and magic that change the land and protect it, and a world that remembers you. This is the last of the three parts. The first two are in [SETTLEMENTS.md](SETTLEMENTS.md). All numbers are Claude's choices.

## What can be done

| Work | What happens | Gift and Mana for a rite |
|---|---|---|
| Meadow, Forest, Marsh, Snowfield | Ground, plants, trees and biome change. Wild trees stay. | 32 seeds, 16 saplings, 32 clay balls, 32 snowballs; 500 to 600 Mana |
| Desert | The same, and wild trees go. | 32 sand, 600 Mana |
| Hill | The ground rises, most in the middle (4 blocks and a third of the radius). | 64 dirt, 900 Mana |
| Lake | The ground sinks and fills up to the lowest bank. | 48 clay balls, 900 Mana |
| Level ground | Flat land as high as the block stands, with a slope at the edge. | 64 cobblestone, 900 Mana |
| Heal | Ash, basalt, craters and bare rock turn green (not in mountains and badlands). Fallout and Mana voids that began here are gone. | 32 bone meal, 700 Mana |
| Warmth, Cold, Moisture, Dry air | Local climate. Drought, heatwave, hard winter and endless rain pass by, for farms of settlements too. | 400 Mana, lasts an hour |
| Lull a volcano | It sleeps for 40 days. | 8 magma cream, 1,200 Mana |

- **Machines** (`science/Landworks`): Land Shaper 48 or 96 blocks wide, Weather Machine 128 blocks around. See [SCIENCE.md](SCIENCE.md).
- **Rite Stone** (`land/RiteStone`): 40 blocks wide, weather 80 blocks around. Asks for 3 known spells and the gift, then for Mana. Anyone can give some. While the land holds more than half of its Mana, the stone drinks 2 a second by itself. The work goes as far as the Mana does.
- **Never touched:** anything built (within 3 blocks), water that is there, dungeons, the cities, and settlements of others.
- A job is saved and goes on after a restart. Land that is not loaded waits.

## The Chronicle

`Chronicle.deed(...)` writes a great deed, tells everyone online and keeps the last 200. Written now: a settlement founded or grown to a City, raiders beaten, land made or healed, a volcano put to sleep, a bomb, a dragon, mythical beast or Rentfree defeated, and who was the first to understand each technology of the last four ages. People tell about them (`Chronicle.gossip`), and passers-by recognise who did them (`Chronicle.greet`). Named lands greet whoever walks in; their maker can draw another name on the page. Read it with `/chronicle`. Cities put up statues for the greatest deeds: [STATUES.md](STATUES.md).

## For developers

- `world/Shaping.column` does one column. Order, slope and the uneven edge are worked out from the place, so nothing but a counter is saved.
- `Influences.felt` is the climate as a place feels it. Use it in place of `Disasters.climate` for anything a machine should be able to help with.
- `/land shape <what> <radius>` and `/land finish` for operators. Launch test: `LAND_ONLY=1 ./gradlew runServer -Psmoke`.
- Models and textures: `python3 tools/generate_landworks.py`.
