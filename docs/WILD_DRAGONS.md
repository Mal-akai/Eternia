# Wild dragons and lairs

Chosen by GOD/Noxys (25 Dec 2026): every element in its own home, and dens that fight back the D&D way. The homes follow the approved looks in `docs/art/DRAGON_MODELS.md`; Fire in the Nether and Light and Darkness in the End come from the original request. **Every number here is a first draft.**

## Where they live
Each home is a biome tag, so it can be changed without code: `data/eternia_dragonkind/tags/worldgen/biome/dragon_home/<species>.json`.

| Element | Home |
| --- | --- |
| Fire | Badlands, desert, the whole Nether |
| Ice | Snowy plains, slopes and peaks |
| Light | High peaks, meadows, cherry groves, End highlands |
| Darkness | Above the deep dark, pale garden, End midlands and barrens |
| Air | Windswept hills, jagged peaks |
| Earth | Old-growth, flower and dark forests |
| Lightning | Plains and savanna, only in rain |
| Water | Open sea |
| Thunder | Windswept hills, stony shores, taiga, sea, only in rain |
| Acid | Swamps, above sulfur caves |
| Psychic | Above lush and dripstone caves, mushroom fields |
| Poison | Jungles |

Cave dragons arrive on the surface above their caves and dig in from there. Water dragons raise a small prismarine reef to nest on. It only fills open water.

## How often
Settings are in `config/eternia_dragonkind/ecology.json`.

| Setting | Draft | Meaning |
| --- | --- | --- |
| `wildMinutes` | 45 | Average wait for one dragon while someone is playing. If nobody is near a home, none comes. |
| `wildSpacing` | 400 | Blocks kept clear around every other dragon's den or arrival place |
| `safeRadius` | 500 | No wild dragons this close to world spawn |
| `loadedLimit` | 12 | Most dragons awake at once per dimension |

| Distance from world spawn | Youngling | Prime | Elder | Titan |
| --- | --- | --- | --- | --- |
| 500 to 1,500 | 100% | | | |
| 1,500 to 4,000 | 60% | 35% | 5% | |
| Beyond 4,000 | 45% | 35% | 17% | 3% |

One block in the Nether counts as eight. One in four Prime or older arrivals brings a mate. Players within 192 blocks hear a roar and learn its direction. A dragon lands at least 48 blocks from any player.

## Lair actions
When a Prime or older dragon fights inside its finished den, the den acts every 6 seconds, never the same way twice in a row. The hint above the hotbar says how to dodge, two seconds before the blow. A blow takes at most about a third of your full health before armour, resistances and the dragon's rage. Lair actions never change blocks. Turn them off with `lairActions`. In its lair a dragon also rebuilds its Tao Ward faster. Apex creatures counterpulse after taking three player hits, with a four-second recovery.

| Element | Action | How to dodge |
| --- | --- | --- |
| Fire | Slag Burst | Leave the marked floor |
| | Smoke Break | Get out of the smoke |
| Ice | Icicle Drop | Leave the marked floor |
| | Cold Snap | Keep moving |
| Light | Rise and Shine | Look away from the dragon |
| | Take Five (it heals 3%) | Hit it to stop it |
| Darkness | Grave Grab | Get away from the hands |
| | Last One Out | Stand by a light |
| Air | Going Up | Leave the marked floor |
| | Crosswind | Crouch |
| Earth | Cave-In | Leave the marked floor |
| | Root Canal | Get off the roots |
| Lightning | Ground Fault | Jump |
| | Strike Zone | Leave the marked floor |
| Water | Riptide | Crouch |
| | High Tide | Get out of the water |
| Thunder | Aftershock | Jump |
| | Boom Box | Get 12 blocks from the dragon |
| Acid | Acid Rain | Get out from under it |
| | Sour Ground | Leave the marked floor |
| Psychic | Wrong Way | Leave the marked floor |
| | Bad Dream | Look away from the dragon |
| Poison | Snake Pit | Get out of the pit |
| | Spore Loser | Leave the marked floor |

## Trying it (operators)
- `/dragonkind wild [species]` brings one now. Home and spacing still count; the wait and the safe zone don't. If none comes, it says what lives where you stand.
- `/dragonkind lair <dragon>` makes the den act now. The dragon must be Prime or older, at a finished den.

## Code
`Wilds` (arrivals), `Lair` (actions) and `LairTest` in `eternia.dragonkind`.
