# Living World playtest

In the Overworld, an operator can enter `/nature` to open Nature Control. The five tabs use the actual world engines. No extra mods or keybindings.

- Climate: jump to one of the four seasons, change rain or thunder, start or end a climate disaster, or place a local influence 16–128 blocks wide in radius for ten real minutes. Removing your test influence leaves dragon and skill influences intact. The seven-real-day season calendar remains unchanged.
- Disasters: set a magnitude from 1 to 10, make a shake, fissure, mountain or volcano, wake a nearby volcano, summon a tornado or dust devil. Choose at least magnitude 3 for terrain alterations. Confirm destructive events by clicking twice. Disable random disasters or stop active ones. Stop does not undo changes. Use disposable worlds for large disasters. Build protection uses block types and vicinity, and is not a comprehensive land-claim system.
- Ecology: plant any of the original six mature flora samples on open natural soil, spawn a set, run 48 nearby column samples, or simulate several growth ticks on up to 32 plants. Samples ignore the climate at placement, then grow or wilt under normal rules. The test menu is restricted to operators at both command and packet entry.

## Native plants

All native plants have original 16-pixel sprites with seedling, juvenile and mature stages. Search the Eternia Flora creative tab. Right-click a mature plant with an empty hand and complete the existing foraging interaction to gather two plant items; if you abandon a partial harvest no uncommitted items are awarded. Breaking a mature plant returns one; seedling blocks are placeable and regrow without requiring a new world. Harvested plant items can be made into two corresponding dyes. These are early botanical resources. With a glass bottle, honeycomb and two herbs, craft Sunpetal Remedy (Regeneration I for 6 seconds), Frostbell Tonic (Fire Resistance for 20 seconds) or Rainreed Draught (Water Breathing for 30 seconds). Advanced alchemy remains future work.

| Plant | Favored conditions |
|---|---|
| Sunpetal | Mild or warm, moderately moist soil |
| Frostbell | Cool or freezing, moderate moisture |
| Rainreed | Moist or saturated soil beside water or on mud |
| Emberbloom | Hot dry land, including sandy soil |
| Moonwort | Cool mild ground |
| Silverfern | Moist temperate ground |

Natural seedlings appear sparsely in sampled open columns, with a three-plant local patch limit. Random ticks advance growth or cause wilt. Moisture is persisted in 32×32-block cells, with a maximum 8,192 recent cells; rain, dry weather and local influences change moisture gradually. The Codex World page shows the current local moisture. Catch-up is bounded and unloaded regions are never deliberately loaded by the sampler. Local water restoration rotates past unloaded sites and respects active local wet/dry influences. Seasonal column work is capped at 24 samples per tick across players. Prolonged hot drought can erode exposed natural grass into coarse dirt, recorded in an 8,192-cell ledger; when moisture returns the system restores its own eroded soil.

## Verification and tuning

Tests check plant recipes, maturity registration, placement, climate suitability, soil ledger serialization and the structure guard. Screenshots are from the smoke client preview. Test natural rates over real play, repeated seasonal changes, multiple players, and terrain protection near settlements. Climate habitat thresholds and growth rates are provisional. Existing forests, water, wildlife spawning, tectonics and volcanoes use the previous systems. Local grazer migration is an initial implementation. Native full-chunk terrain imports, irrigation, mature tree aging/decomposition, full ecosystem succession and advanced alchemy are separate future work.


## Genesis / Worldcrafter
The earlier Genesis 0.4.1 Biome Expansion source was recovered and used as a design reference. In this port, /genesis and /genesisui also open Nature Control. The editor is native to the unified mod; no legacy JAR or donor dimensions are needed.

1. Stand at the intended center, open Genesis, set radius 16–64 and magnitude 1–10. Preview locks the center on the surface and shows particles plus coordinates. Changing radius requires a fresh preview.
2. Meadow, desert, marsh, tundra and forest change the exposed natural surface; forest plants saplings. Raise/lower sculpt with a radial falloff; Level moves each surface column toward the preview center's elevation, capped by strength.
3. Biomes separately paints real surface biome cells (plains, forest, desert, swamp, snowy plains) across a 20-block band. These change biome tint and climate without regenerating underground terrain.
4. Refresh shows progress. Pause, resume, cancel and undo are server-controlled. The last job's snapshot is retained in memory; discard it explicitly before another edit. Undo checks for subsequent edits and loaded blocks; it skips conflicts and is lost on server restart. Back up worlds before editing. The brush never deliberately loads new chunks, touches block entities, or replaces recognized built blocks, and skips occupied surface cells. Protection is heuristic and cannot distinguish every player-placed natural block.
5. Ecology includes admin herd, wolf and shooting-star events. The meteor uses the existing Stardust and mana hazard flow. Natural grazers tagged at spawn periodically seek more comfortable nearby habitat; pets, leashed and named animals are excluded.

The port deliberately does not copy the old whole-chunk donor import, resource chunk generation or structure placement. The first priority is safe editing of existing settlements and landscapes.

## Round 4 herbalism

Six existing plants remain, with ten new ones and thirteen preparations. The old IDs and jotted down age values remain unchanged. New flora uses the same sparse column sampler, soil guards and three-plant cap; there is no on-load spawning or catch-up harvest. All require a mature plant for harvest, and every prepared dose spends its ingredients.

| Plant | Habitat | Prepared use |
|---|---|---|
| Bloodberry | Moist temperate | Jam: Regeneration I, 8 s |
| Mistcap | Wet cool ground | Stew: Night Vision, 90 s |
| Swiftmint | Mild to warm, not saturated | Tea: Speed I, 45 s |
| Ironroot | Cool or mild relatively dry soil | Broth: Haste I, 45 s |
| Cloudthistle | Cold highland climate | Tea: Slow Falling, 30 s |
| Dawnlotus | Warm and beside water/on mud | Draught: Absorption I, 45 s |
| Bitterleaf | Moderately damp mild ground | Salve: remove Poison and Nausea |
| Siltbulb | Wet riverbank soil | Roast: 10% max Stamina, at most 30 |
| Azurebloom | Cool moist climate (rarer) | Essence: Monarch's 8% Mana, at most 40 |
| Soulclover | Mild wet climate (rarer) | Elixir: free soul's 0.5% max Tao restored, no growth |
| Emberbloom | Hot dry ground | Infusion: Fire Resistance, 45 s |
| Moonwort | Cool mild ground | Tea: Invisibility, 20 s |
| Silverfern | Moist temperate ground | Salve: remove Wither and Blindness |

Foods can be eaten even when full. Bottled preparations return the glass bottle. Resource restoratives affect existing pools, never increase a maximum or grant a permanent point. Every new forage entry resets to age 0 before paying out the two spots, and abandoned harvests pay nothing. Launch tests use all preparations and aim at every native plant; they serialize the harvested block state and check that a repeated completion gives no further items. This is a saved-state regression, not a substitute for a real world-restart playtest.
