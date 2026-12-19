# Native creature souls (branch claude/native-souls)

Author: Claude. Replaces the health-based kill budget with a soul for every creature, following the #5 canon. All numbers are **provisional balance**.

- **Every creature has its own soul** (`eternia.life.CreatureSoul`, saved on the entity): a persistent soul identity, kept apart from its energy (capacity and current Tao). The Ego/Spirituality/Body aspects will attach to that identity later.
- **Capacity is nearly random per individual.** A species gives only a loose prior (`eternia/registry/creature_souls.json`, falling back to max health × 5); individuals spread widely around it (log-normal, potential 0.1–5×), and about 0.3% are born anomalies 3–8× stronger. Unbounded capacity exists as a flag that only authored content can grant; it is never rolled.
- **Origin matters.** Natural, bred and egg-born creatures start full; spawner- and command-made creatures start with 20% of capacity, which removes the spawner-farm incentive.
- **One shared extraction policy** (`eternia.life.Extraction`): an ordinary kill takes 35% of the soul's current Tao; Soul Devouring (for dragons) takes 85%. The anti-farm ledger applies to both. Every creature, ability and weapon will use this instead of its own rule.
- **Unclaimed Tao leaves with the soul** to Gaia's artificial sun, recorded on a world ledger (`eternia:gaia_sun`). Nothing is created or destroyed; what the sun does with it stays open until the reincarnation rules are written. The soul's reserve is emptied on extraction, so no soul can be harvested twice.
- The removed ambient deposit (`Ambient.deposit`) is gone; dead creatures no longer refill the area around them.
- Tests: `TaoTest` checks reproducible rolls, the spread and anomaly rate, origins, conservation of every split, the save format and the species table.

Crosswalk #12 rows touched: *EP/existence and power appraisal* (per-creature capacity/current now exists; appraisal still missing) and *Intrinsic/racial skills* (species prior only; the profile registry is still missing).

# Eternia V0.10.1 — client startup hotfix

Base: Eternia V0.10 (JAR sha256 1035b64a…e81). Author of this change: Claude. Scope: one networking bug; no gameplay, balance, lore or save-format changes.

## Bug

The graphical client crashed during mod loading on NeoForge 26.3.0.119:

`IllegalStateException: Some clientbound payloads are missing client-side handlers: [eternia_artisans:work]`

Cause: the main packet (`Signal`, id `eternia_artisans:work`) was registered with the 3-argument `PayloadRegistrar.playBidirectional(type, codec, handler)`. In 1.21.1 that one handler served both sides. In NeoForge 26.3 the 3-argument form registers **only the server handler**; the client handler must be given as a 4th argument or through `RegisterClientPayloadHandlersEvent`. The dedicated server boot in V0.10 could not catch this because the check runs only on the client. Verified against NeoForge's own source on the `26.3.x` branch (`PayloadRegistrar`, `ClientNetworkRegistry.setup`).

## Fix

- `src/main/java/eternia/artisans/Artisans.java`: `network()` now calls `playBidirectional(TYPE, CODEC, Artisans::serverReceive, Artisans::clientReceive)`. The old lambda is split into the two methods with the same dispatch by `mode()` as before. Client-only classes are referenced only from `clientReceive`.
- `build.gradle`, `META-INF/neoforge.mods.toml`: version 0.10 → 0.10.1.
- Dungeon HUD payload (`DungeonNetworking`) already used the 4-argument `playToClient(type, codec, handler)`, so it was unaffected.

## How the JAR was produced (read this before the next build)

The Minecraft 26.3 / NeoForge Maven servers were not reachable from Claude's environment, so the source above was **not compiled**. To give Noxys a testable build, `Eternia_V0.10.1.jar` is the V0.10 JAR with exactly two entries replaced:

1. `eternia/artisans/Artisans.class`: bytecode patch of `network()` only: inserted `dup` and switched the call to the 4-argument `playBidirectional` (the same handler, which already checks `c.player() instanceof ServerPlayer`, is passed for both sides). Max stack 4 → 5, one line-number entry shifted. Checked by disassembly.
2. `META-INF/neoforge.mods.toml`: version string only.

JAR sha256: 737601907d08baae7f9872643f335037fe18e36ea52236a1de7b23f37b7e3af7

The next real build from source supersedes this patched JAR; the source change produces equivalent behaviour.

## Status

- IMPLEMENTED BUT NEEDS PLAYTEST. Not compiled from source; not launched. Expected result: the client passes the network-registration stage. Later client-only crashes (screens, key bindings, rendering) are possible because V0.10 was never client-tested.
- Unchanged: TaoTest suite not rerun (no logic touched).

## Approved decisions recorded this session (Noxys, 18 Dec 2026). Not implemented yet.

- Remove passive time-based soul growth ("Your soul matures", +1 max Tao per 15 min).
- Kill rewards need anti-farm: repeated kills of the same mob type give diminishing Tao.
- Vanilla enchanting stays replaced by rune writing (intended).
- Optimisation is a priority throughout; player data should move out of the single world save (design to be proposed).
- Death should cost energy, with some way to recover it (for example buying it back from Tiff with God Coins). Exact design pending.

---

# Work in progress after V0.10.1: Dragonkind port, step 1 (Claude)

Noxys's priority (18 Dec 2026): get the missing content into Eternia, starting with Dragonkind. Not a release; no JAR.

## Scope of the Dragonkind port (from V0.55 source, 1.21.1)

- 96 Java classes (~8,500 lines), 240 Bedrock geometry files (12 species × male/female/rare × growth stages), 12 animation files (47 animations each), 421 item models, recipes, tags.
- Required Tensura, GeckoLib and Architectury; Curios optional. Eternia's standalone rule forbids all of these, so:
  - GeckoLib → **Eternia's own model engine** (this step).
  - Tensura hooks (7 files: Arsenal, WingAbilities, Dragonkind, DragonArts, DragonSword, Ecology, InfernoDragon) → native Tao/rank rules.
  - Curios → native accessory slots (planned).
- **Textures are not in the legacy source archive.** They are needed from the Dragonkind V0.55 JAR, with an ownership check before reuse.

## Step 1: native model engine (`src/main/java/eternia/model/`)

- `GeoModel`: Bedrock geometry 1.12.0 loader (box and per-face UV, pivots, rotations, inflate, mirror); bones ordered parent-first; rejects duplicate bones, missing parents and cycles.
- `GeoAnimation`: keyframe animations (rotation/position/scale, linear interpolation, loop or hold-last-frame).
- `Pose`: flat per-bone arrays, no per-frame allocation. Uses GeckoLib 4's sign convention (radians, Bedrock X/Y negated) so Dragonkind's procedural head-look/bank/sleep code ports with the same numbers. **Sign convention not yet verified in game.**
- `Animator`: ordered layers (body, head), later layer overrides its bones, blended transitions like GeckoLib's transition ticks.
- No Minecraft classes, so it is testable offline. The renderer that draws the pose (26.3 render API) is the next step and needs compile access.

## Test run (Java 21, Gson 2.13.1, outside Minecraft)

`src/test/java/eternia/model/ModelEngineTest.java` on the V0.55 assets: 240 models, 24,100 bones, 34,864 cubes loaded; 564 animations played, 67,680 frames sampled, all values finite; switching animation never pops (pose identical at the switch); loop wraps and non-loop holds. All animated bones exist in their base models.

**Finding:** ~1,780 box-UV cubes in the source models (flat wing-membrane cubes, e.g. `withered_female_4` `leftarm`, uv [-14, 549]) start at negative texture coordinates. Authored that way; check against the real textures before fixing.

## Blocked

The workspace can't reach maven.neoforged.net / Mojang / Gradle, so nothing touching Minecraft classes can be compiled here. Noxys is asked to allow those hosts (or build locally).

---

# Asset provenance audit: Dragonkind (Claude, 18 Dec 2026)

Noxys's decision: Eternia must be safe to publish. Use only art we own; redraw everything else from scratch. Lightly edited third-party art does not count as ours.

Source: Dragonkind V0.51 source ZIP (1,005 PNG, 24 OGG; geometry identical to V0.55). Evidence from HISTORY.md, V0.20_CHANGES.md and tools/*.py.

| Asset group | Origin | Status |
|---|---|---|
| Dragon models, 47-clip animation sets, dragon skins and glow masks (all 12 species, every age/sex/rare form) | Adapted from **Saint's Dragons 0.9.88** (tools/saints20.py: Inferno←Ignivorus, Glacial←Cindervane, Withered←Volitans, Tempest←Raevyx; Light/Earth adapt the same rigs; later species built on them) | **Replace with original art** |
| Gear and item sprites, armour layers, egg sprites, nest egg (tools/forge18.py, forge19.py) | Recoloured from **Excalibur**, **Gator's Fresh Tools**, **ArmorsN**, **BetterVanilla** packs | **Replace with original art** |
| Dragonkind Java code (AI, ecology, flight, breath, families) | Written for this project | Keep (port) |
| Sounds | Notes call several "original synthetic sounds"; not every file is accounted for | Check each file before shipping |
| Eternia core and other legacy modules | No notes of third-party packs found | Assumed original; spot-check during port |

Saint's Dragons is published with code under LGPL-3.0 and art/audio under a separate asset licence that has not been read here; treat it as not ours.

Consequence: Claude's model engine (`eternia.model`) stays. It is format-neutral and will play the new original dragons. The 240 Saint's-derived model files were only used to test it and must not ship.

---

# Combat framework step 2: animation-driven hits (Claude, 18 Dec 2026)

Noxys's priority: art can come later; combat animations must line up with hits.

- `eternia.model.Rig`: forward kinematics. Turns a pose into per-bone transforms (blocks, Minecraft axes, GeckoLib 4 transform order). Deterministic, no allocation per frame, runs on server and client.
- `eternia.model.Strike`: an attack = animation + hit spheres attached to bones (e.g. the lower jaw), live only during a tick window. The server plays the same animation on its own rig and tests the sphere where the bone really is; the client starts the animation from the same server tick. Each target is hit once per volume per strike. `Strike.suggestWindow` proposes the hit window from the frames where the bone moves outward fastest; a designer confirms it.
- Test `StrikeTest` (12 species): rest-pose pivots exact; server and client hit spheres bit-identical on every tick; each bite moves the jaw and gets a proposed window (e.g. inferno ticks 2–5, light ticks 7–10). `ModelEngineTest` still passes.
- Still to build (needs Minecraft compile): network message "strike started at tick T", latency catch-up on the client, applying damage against entity boxes, and dragon hitboxes that follow bones so players' hits land where the dragon visibly is.
- Note: the test models are the Saint's-derived ones (testing only, never shipped). The framework is art-independent.

---

# 2026-12-19 · Claude · Remove passive soul growth; anti-farm kill ledger

Approved by Noxys (18 Dec 2026): remove time-based growth; repeated kills of the same mob type give less Tao.

- `Energy.java`: removed "+1 max Tao every 15 minutes" ("Your soul matures"). Max Tao now grows only from safe assimilation and overfill adaptation. `Tao.GROWTH` removed.
- `Harvest.java` (new): per-player ledger of fatigue per creature type, stored in the player journal under `harvest`. Kill reward = transfer × multiplier.
  - First 4 kills of a type in a row: full value. After that: 1 / (1 + 0.35 × kills past 4), never below 5%.
  - One kill's fatigue drains in 90 seconds, so 20 kills recover in about 30 minutes (Aristotle's suggested test window). Different types don't affect each other.
  - Recovered types are pruned; at most 64 types kept per player.
  - **PROVISIONAL BALANCE**: all numbers are first playtest values.
- Save data: adds the `harvest` compound to player journals. Old saves load unchanged (empty ledger).
- Tests: `TaoTest` anti-farm assertions (full first kills, diminishing, floor, per-type, gradual recovery, bounded size). CI green.
- Not done here: native creature souls (the reward budget is still the interim health-based value).
# 2026-12-19 · Claude · Model renderer, placeholder dragon, automatic launch tests

**Model engine in game (GeckoLib replacement).**
- `eternia.model.Mesh`: bakes cubes into textured quads (Blockbench face layout, mirrored into Minecraft axes, counter-clockwise front faces). `MeshTest` checks winding, normals, UV range and face placement.
- `eternia.model.Assets`: loads packaged models/animations on both server and client.
- `eternia.model.client.GeoRenderer`: Minecraft 26.3 renderer (extract → submit custom geometry). One animator per loaded entity; bone matrices copied per frame.
- `Animator.Layer.speed`: playback speed with rebasing, so speed changes never jump or reverse (needed by Dragonkind's walk cycles).

**Development creatures** (summon only; no spawning, drops or combat):
- `eternia:rig_test`: debug model with direction-coloured faces (north red, east green, south blue, west yellow, up white, down grey).
- `eternia:graybox_dragon`: placeholder dragon from `tools/graybox_dragon.py`. 28 bones and all 46 animation names the Dragonkind code uses, with timed strike frames. Original procedural art, to be replaced by final dragon art; bone and animation names are the contract.

**Tools.** `PreviewTool` (test sources) draws any model through the engine offline: side/front/top, any animation over time.

**Automatic launch tests (CI).**
- `smoke (server)`: boots a dedicated server with Eternia, test hooks summon both creatures. Fails on crash or if startup doesn't finish.
- `smoke (client)`: opens that world in a real client on a virtual screen (software Vulkan); fails unless the renderer reports drawing both creatures. Screenshots every 20 s are pushed to the `ci-screens` branch.
- Test hooks (`eternia.dev.Smoke`) are inactive unless the game is launched with `-Psmoke`.

**Known issue found by the launch test:** opening an Eternia world in singleplayer shows Minecraft's "Worlds using Experimental Settings are not supported" prompt once per world, probably because of the custom Dungeon/Labyrinth dimensions. NeoForge remembers the answer per world. Dedicated servers are unaffected. Not fixed yet.

Status: IMPLEMENTED BUT NEEDS PLAYTEST for visuals (face orientation and sign conventions are checked offline and by the launch test, not yet by a person).

# 2026-12-19 · Aristotle · Player-facing playability pass (#16)

- `RuneScreen.java`: redesigned the energy HUD with clear Tao, Mana and Stamina rows, distinct symbols, native-Mana indication and over-saturation colour. Mana is the fuel, not the worker count. Meters are now top-left to preserve hotbar space.
- `Client.java`, `Pathways.java`, language: existing Artisan's Handbook becomes the Eternia Guidebook, with eight new starter pages, GUI-scale fit, and `/eternia guide` access. Original artisan pages remain.
- `Workshop.java`: one consolidated Eternia creative tab includes God Coin, keys, guidebook, grimoire, scrolls, crystals and the existing artisan tools. Original Glory and dungeon tabs remain available.
- `AdminCore.java`: explicit operator-only additive testing grants for natural PP and free Monarch workers; capped, no normal progression or refund changes. `CharacterScreen.java` explains empty rank budget.
- `CoinFlipManager.java` and coin model definitions: reveal the actual server-selected face on the temporary item display after the roll. Dropped/inventory coins and the RNG remain unchanged. Eight heads in a row can occur fairly; check `/glory flipstats`.
- Original crown-shaped key geometry shares one parent model across all 30 existing item models, preserving rarity/theme texture references, custom model data dispatch, key identity and behavior.
- Validation: source/resource consistency and supplied JAR model/texture reference checks; full Minecraft 26.3 Java 25 compile and in-client interaction pending GitHub CI and Claude review. Unresolved: user's reported mouse/tab failure must be reproduced in a real client; no claim that the input bug has been fixed. No production dragon or full relic port in this PR.
- Coordinate append-only changelog with open #15 before merge.

# 2026-12-19 · Aristotle · First native gameplay content slice (stacked on #17)

- Native metallurgy follows the existing historical Adamantite/Hihiirokane progression without Tensura ingredients. Five metals, one hilt and two actual melee weapons registered under `eternia`; all have original 32px item art, crafting recipes and recipe-book unlocks. Materials and weapons appear in Eternia and Eternia Forging tabs. Recipe costs and blade stats are provisional for playtest; not final lore or Sacred Relic powers.
- Standalone DapYourBrothers starter loop: mutual nearby survival-player crouch/right-click or `/dap <player>`, visible particles/sound, capped stamina reward, rare resonant outcome, persistent per-player cooldown, and `/dap profile`. No damage or Tao/PP creation. The legacy custom animations, complex moves, NPC and group support are not yet ported.
- Two guidebook pages explain these additions. No modified third-party source, binary or art. Textures generated from original deterministic pixel polygons (`tools/generate_forging_textures.py`).
- Validation: resource references and recipe graph checked against the supplied JAR; Minecraft compile/launch and human gameplay tests via Actions/Claude required. Tests: make all 8 craftables, hold/fight with both blades, confirm reciprocal Dap and cooldown/persistence, normal/reroll/decline/distance conditions.
Initial CI caught the 26.3 change to LivingEntity.swing; removed the incompatible call pending the native animation port. Candidate version bumped to V0.10.2 so the cumulative playtest JAR is distinguishable from the user's V0.10.1.

# 2026-12-19 · Aristotle · V0.10.3 recipe unlock launch fix

Actions run 50536640567 compiled V0.10.2 but both smoke jobs failed before world startup because Minecraft 26.3 changed the recipe_unlocked advancement trigger schema (missing `recipes` key). Removed the redundant recipe-unlocked criterion from all eight forging recipe-advancements, keeping the inventory_changed criterion and original recipe rewards. Crafting items/recipes, balance, art, Dap code and normal player progression unchanged. Bump candidate to 0.10.3 to distinguish from the failed 0.10.2. Full smoke rerun required before any release; Noxys notified not to use the old candidate on the live server.

# 2026-12-19 · Aristotle · Art track: held forging blade models (#19)

- Original Adamantite and Hihiirokane 3D held model geometry (42 and 44 cuboids) and 64px original texture atlases, under `assets/eternia/models/item/forging` and `textures/item/forging`.
- Item-model dispatch selects the existing sprite in GUI and 3D model otherwise; no icon PNG, item ID, recipes, stats, Java or gameplay modifications. Existing original icon/model references checked against V0.10.2. Preview: `docs/art/forged_blades_preview.png`. Reproducible source: `tools/generate_forged_blades.py`.
- Noxys requested clearer role split: Aristotle art and canon review, Claude gameplay, rendering/animation integration and testing; updated collaboration document. Art backlog #19. Production dragon art awaits a confirmed rig/UV/animation contract; no overwriting graybox/active branch.
- Validation: parsed all four new/changed model JSONs, texture dimensions and referenced sprites, model extents, face UVs and legal rotations. Offline visualization only; confirm first-/third-person hand orientation, scale, ground/item frames and GUI icons in actual 26.3 client before merging. No invented relic powers, imported third-party art or balance changes.

# Native Sacred Relics first content batch (branch aristotle/sacred-relics, 19 Dec 2026)

Author: Aristotle. Six public-domain mythological relic names retained from the legacy inventory, with original models/icons, physical attack-speed/reach/sweep profiles, capped Balmung Dragonkind and Durandal armored-target damage bonuses. Two craft components, eight native metallurgy recipes and tested-format recipe unlocks, separate Sacred Relics tab. No imported assets or Tensura, no soulbinding/unique engravings yet. All stats, material quantities and art are provisional. Offline validation: registry/recipe/model/texture references, acyclic recipe graph, JSON syntax. CI 26.3 compile + launch and human crafting/combat test pending. See docs/SACRED_RELICS_NATIVE.md.
