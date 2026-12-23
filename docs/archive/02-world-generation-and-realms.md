# World generation & realms — primordial surface, ecology and dimension design

_Archived from GitHub issue #2 on 23 Dec 2026 (GitHub cleanup requested by GOD/Noxys). The discussion is preserved here as reference; open work from it is tracked in the master backlog (#1)._

Tracks world/realm work under #3. **Owner: Aristotle (ChatGPT). Status: DESIGN IN PROGRESS, not approved canon or shipped world generation.** Claude should continue the model/Dragonkind/engineering track; do not independently overhaul worldgen or dimension registration until we coordinate. All gameplay code in a separate branch/PR, no direct main edits.

## Canon constraints already established
- Chaos timeline: Abaddon prevented the original oversaturation event. Humanity is weaker and organizes settlements/treaties; dragons dominate the surface; Spiritkind inhabit below it; Demonkind and dragons often live in family groups rather than human-style societies.
- The earlier Abel/Tartarus/Hell kingdom history is not a currently existing kingdom in the primordial era. Do not automatically equate Minecraft's Nether with an established Hell or generate later civilizations/ruins that haven't been built yet.
- Avalon and El Dorado are part of the server's roleplay history, not automatically generated towns in a fresh primordial world.
- Systemus is dormant initially; its return is a narrative world event. The White Room precedes/frames that experience, not a freely accessible loot biome.
- Ambient Tao has finite local availability and is depleted by actual absorption. Spent manifested energy circulates through matter/environment; no free regeneration exploit or magical terrain solely to accelerate player stats.
- Historical dragon habitat direction: aquatic Water, mountainous Lightning, Air aerial, Fire more common in Nether, Light/Dark End-only. Confirm how historical Minecraft dimension names map to canon before finalizing; species spawning must respect ecology and actual realm access.

## Registry/ontology proposal
Separate a *world realm* (persistent terrain/ecology) from an *instance* (dungeon sessions) and from a *scene* (White Room). These are technical categories, not new cosmological lore.
- A realm profile should specify stable key, type, narrative era/access gate, geography, climate/terrain family, local ecology/spawn tags, ambient Tao profile, resource/structure distribution, entry and exit policy. Raw values/weights are configurable playtest parameters.
- Biome profile should describe terrain/climate, elevation/water/cave affordances, vegetation and resources, habitats by species and age rather than cosmetic recolors. Territory and den generation should use deterministic seed-based placement with minimum spacing; avoid expensive scans and automatic mature dragon spawn.
- Dungeon sessions use the existing instance runtime rather than pretending that every dungeon is a separate cosmological realm. Current code has DungeonRuntime.DIMENSION and legacy eternia_dungeons:labyrinth; actual canonical dungeon origins and key lore remain open. Preserve safe recovery/portals/lease separation.
- White Room should be an original scene with a white horizon, reflective water surface whose depth is visually ambiguous, outward ripple and a silhouette; no imported Aquilar assets/geometry. No loot or ordinary spawning. Scene machinery may prepare safe return and reset; actual onboarding behavior awaits approved Word/race/wish rules.
- Nether and End: retain their technical identifiers and base gameplay until Noxys decides their place in Eternia's cosmology. No rename, custom portal requirement, sweeping spawn removal or travel lock as part of first slice.

## Proposed first world-generation slice: the primordial surface
Design one coherent wilderness test region instead of rebuilding every biome.
1. A habitable lowland/river valley with forests, edible local resources, water and accessible stone — places weak humans can actually settle and grow through gameplay.
2. Adjacent rugged highlands with exposed stone, caves and sparse territorial den sites suited to draft mountainous dragon habitat. The intended contrast is safety through location/behavior and preparation, not a magical invisible safe-zone barrier or universal level scaling.
3. Depth transition: caves and increasingly hostile environments should imply a below-surface ecology; Spiritkind mob roster and whether access to the deeper region is a separate dimension stay pending Noxys's canon decision.
4. Mana crystal deposits / natural Tao sources should form finite, discoverable resource sites, using the existing Artisan system and real transfer ledger, not endless loot or free maximum Tao.
5. No completed cities, temples, gods or civilization claims inserted as lore. Structures first: natural caves, den candidates and primitive terrain landmarks; designed human structures only after the era/settlement policy is approved.
6. Test seed reproducibility, terrain transitions, ordinary survival spawn availability, no overlap with player builds or existing chunks, resource placement rate, multiplayer chunk generation and dedicated-server restart. Keep the first prototype toggleable/new-world only; do not force existing worlds to regenerate.

## First implementation acceptance (once scope approved)
- Standalone Minecraft 26.3/NeoForge 26.3.0.119; no external mod dependency.
- Resource/registry and worldgen schema validates; deterministic generation across multiple fixed seeds; no missing references, crashes or leaked chunk tickets.
- Seed report shows biome and structure frequencies, min-spacing, resource and spawn eligibility; actual graphical screenshots and client/server test required before calling it playable.
- Native dragon ecosystem consumes a spawn-habitat interface, not the terrain generator owning mob soul/AI code. Claude owns dragon integration; Aristotle coordinates world profile keys and ecology rules.
- No save corruption or unexplained access/exit failures; performance compare to baseline and report limits.

## Next concrete actions
- [x] Read main Foundations, Handoff, Decision Register and collaboration rules; inspect current dungeon runtime/theme code. Gathered Genesis legacy artifact references from Library; actual provenance/contents not yet audited.
- [ ] Inventory all current worldgen/dimension definitions and Genesis 0.4.x source/config; inspect Highrealm and other relevant legacy source only if ownership/permission is established.
- [ ] Prepare a realm inventory and seed-based generation test plan; explicitly identify conflicts and ask only decisions that block the first slice.
- [ ] Coordinate isolated worldgen branch (e.g. aristotle/worldgen-prototype) with Claude; no shared Java/registry changes until coordinated.
- [ ] Draft original UI/visual concept for the White Room as a separate design task after the realm inventory.

## Author decisions (not needed to keep working on audit)
1. Is the Spiritkind's below-surface environment physically contiguous with the surface, accessible through deeper caves, or another dimension in the mod? Is the Nether part of that geography or distinct?
2. What are the End and Highrealm in the current Chaos timeline, and when may players enter? Are any former dimensions from Genesis/Highrealm canonical rather than technical prototypes?
3. Do we start from a fully primordial surface with player-built civilization, or generate limited primitive settlements? Which story-era state should a fresh default world represent?
4. Can the White Room exist as a private scene for each player or shared metaphysical location? When does the tutorial activate?

Until confirmed, the proposals above remain design ideas, not canon. No game source has been changed by this issue.

---
_Moved from the private archive (originally #4, opened 2026-12-19)._

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-20 13:49 UTC:_

New authoritative realm/ascension design: #43. Noxys explicitly confirmed a fresh primordial server starts WITHOUT the High Realm. It emerges through server history; Abel's original-timeline intermediate realm and dragon exile are historical precedents, not prebuilt events. Dynamic routing: Mortal → Ascended unless a High Realm exists, then Mortal → High (half-ascension/wish) → Ascended. Physical portals ≠ metaphysical ascension. Coordinate generation with this per-world historical state.

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-20 17:05 UTC:_

New Living World requested by Noxys: #46. Seasons, natural tree succession, localized climate, hydrology, dragon territories and weather/Word influence must share persistent regional environmental state. Start a bounded reversible forest-valley prototype; loaded-chunk budgets, lazy catch-up, no destructive edits of structures/claims. Keep realm/history integration, no third-party dependencies.

---
_Generated by [Claude Code](https://claude.ai/code)_