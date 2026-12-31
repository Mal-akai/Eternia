# Abilities that shape the world

Asked for by GOD/Noxys, 30 Dec 2026: "it would be cool if some of the transcendant abilities could cause disasters making a volcano or earthquake or shake the screen", and abilities should be "changing weather seasons summon disasters or weapons". **Names, numbers and limits are a first draft by Claude.**

Six Transcendent abilities that used to be remixes now have five skills of their own. The fifth opens at level 100 and also starts a **great work**.

| Ability | Great work at level 100 | Also |
|---|---|---|
| **Meltdown** (Heat) | **Raises a volcano**, or wakes the nearest one | Ten minutes of summer around you |
| **Thousand Fragments** (Split) | **Magnitude 6 earthquake** that tears a rift | Shakes every screen nearby |
| **Polar Night** (Cool) | **Winter for the whole world** | Ten minutes of winter around you |
| **Great Scattering** (Disperse) | **Thunderstorm, tornado and 14 bolts** | Changes the weather, sends a tornado |
| **Starforged Body** (Temper) | **Meteors, one of them a real falling star** | Calls a sword (20 to 40 damage) and lends 5 smith ranks for one piece |
| **Tree of Life** (Nourish) | **Spring for the whole world** | Grows crops and wild plants |

## Limits

- **Builds stay safe**, by the same rules as natural disasters. Volcanoes and rifts in wild land are permanent.
- One great work per player every **20 minutes**; a storm has only the skill's own recharge. The world's season turns **once an hour** at most, whoever asks.
- One earthquake at a time. No volcano or quake near the capital or a drawn safe zone. No skill of these six works inside a safe place.
- When the land can't be moved, **the skill's damage still lands** and the player is told why nothing else happened.
- The called sword is gone after 60 seconds, when dropped, or in anyone else's hands.
- An operator can switch volcanoes, quakes, seasons and called stars off: `/disaster powers false`.

Code: `eternia.unique.Cataclysms` (skills), `eternia.world.Cataclysm` (what they may do to the world), `eternia.unique.Conjured` (the sword). Launch check: `CataclysmTest` ("abilities and the world OK"); `ABILITY_ONLY=1 ./gradlew runServer -Psmoke` runs it alone in under a minute. Icons: `tools/generate_cataclysm_icons.py`, then `tools/icon_plates.py`.

Try one: `/eternia_ability path_heat_transcendent 100`.
