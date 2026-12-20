# A walkable White Room, a Skills loadout page, and Aristotle's anatomy page (branch claude/progression)

Author: Claude (Aristotle: anatomy redesign, #47). PROVISIONAL.

- **The White Room is a place you walk in** (new dimension `eternia:white_room`): white sky and fog, a shallow water floor over white stone. Every step sends a ripple across the water; landing from a jump sends a bigger one. A man made of shadow (black stone) stands opposite; walking up to him opens the three wishes (Esc to walk away, come back to continue). When creation is done you return to where you arrived. Nothing can be built or broken there; you cannot be hurt.
- **Fixed: the wishes opened twice.** The server re-sent the White Room every 10 seconds as a safety net; one arrived just after confirming. It now opens once per approach (and after a reroll), and the client ignores a stray open after confirming.
- **Skills page** (Codex, after Character): every skill you have, grouped by source (Systemus gift, Universal Skills, Soul, Word), its details, and your loadout. Select a skill, click a key slot to put it there, right-click a slot to clear it.
- **Anatomy page redesign (Aristotle, #47):** original muscle and vein art; click muscle for Physical Points, click the cyan Magika veins for circuits.

# Character creation in the White Room; Systemus on by default (branch claude/progression, #34)

Author: Claude, from GOD/Noxys's choices (20 Dec 2026). PROVISIONAL kits and numbers.

- **Systemus is on by default in new worlds.** `/eternia systemus dormant` turns it off for primordial tests (`return` turns it back on).
- **The White Room:** a new soul (Systemus active) is held still and safe in an original white-water scene with a shadowed figure until it makes three wishes:
  - **What you are:** Human (the only race for the first alpha).
  - **A gift of power:** one of the three abilities of your hidden Word, as a weaker Systemus gift paid with Stamina. The Word is not named. **Two rerolls** (three rolls in all); each reroll gives a different hidden Word, still unique in the world.
  - **Who you were:** Warrior, Explorer, Crafter or Scholar: starting gear, one trained rank in a matching body stat, and a skill book where it fits.
- Choices are decided and saved once on the server (no second creation, no client-forged choices). Logging out before finishing reopens the room; death does not.
- Launch test: reroll, creation, refused second creation, and screenshots of all five White Room steps.

# Tao techniques, Tao elements, a hidden Character page before Systemus (branch claude/progression)

Author: Claude, from GOD/Noxys's Tao, Nth, Magika and element rules (saved in `docs/lore/Tao_Nth_Magika_Elements.md`). PROVISIONAL balance.

- **Character page hidden until Systemus returns** (no Physical Points or Magikas exist before then). J opens the Soul page instead.
- **Soul Tree grows to 40 nodes** with a **Techniques** branch: Tao Enhancement and Tao Armor (500 Tao), Tao Imbuement and Tao Emission (750), Tao Pressure and Tao Suppression (1,200), Soul Sanctum (10,000), following Noxys's Tao Count Rewards. Each technique grows with the soul's maximum Tao. Nodes can now need a minimum maximum Tao (`minTao`). More Vessel, Spirit (Tao Spring, Boundless Soul, Circulation Mastery, Ocean Soul) and Flow (Blade Dance, Ghost Step, Perfect Flow) perks. Open the Nth now needs 1,000 Tao and the deeper perks.
- **Tao elemental cycles in combat:** every elemental hit is judged against the target's Tao affinity (a player's Word affinity, a dragon's species): x2 if it hinders, x0.5 if hindered, nothing if immune. Uses Aristotle's `TaoAffinity` rules.
- Soul Sight reaches further as the soul grows; Tao Suppression hides your soul from it.
- Launch test now allocates a Physical Point on the right arm through the real Character UI and checks the server saves it.

# One Soul Tree, the Systemus seal, Universal Skills and separate limbs (branch claude/progression, #45)

Author: Claude, from GOD/Noxys's design (20 Dec 2026). All numbers are **provisional balance**.

- **Systemus seal:** once Systemus has returned (`/eternia systemus return`), a player's soul is sealed at **10 Tao** and cannot grow. Non-destructive: the old maximum is kept (`preSealTao`). Stand-in for the unseal (ascension is not designed yet): `/eternia admin unseal <player>` (and `seal` to restore it).
- **The Soul Tree replaces the Arts tree** (K, Codex "Soul Tree"): one perk tree, 23 nodes in Vessel (health, armor), Spirit (max Tao, Tao recovery, Tao Pulse, Second Wind), Flow (damage, attack speed, speed, critical hits, dodge) and the crown, **Open the Nth**. Paid with **soul points**, earned once per maximum-Tao milestone after the seal lifts (2 per 100 up to 1,000, then 2 per 250), recorded by peak so they are never re-earned. Physical Points spent in the old Arts tree are refunded once.
- **Soul Sight** (Tao) is granted at 100 maximum Tao; **Magic Sense** (Mana) is a Universal Skill. Both light up creatures and charged items (using the #44 item essence tags) and read the aura you look at as a comparison with your own.
- **Your Word:** revealed (you are told it) at 100 maximum Tao after the seal lifts; its abilities only answer once **Open the Nth** is learned. Stage 2 (Attuned) still needs 1,500 Tao.
- **Universal Skills from skill books** (new creative tab "Eternia • Skills"): Magic Sense and every Force technique. Learned skills go on R/G/V from the Skills row of the Soul Tree. Magika spells are no longer learnable from a tree; their code stays for the circuit system.
- **Every limb trains different stats:** right arm melee strength and attack speed, left arm guard (armor), right leg movement speed and evasion, left leg jump and safe landing, torso stability and mining, head Tao sensitivity. The Character page's inner skill tree tab is retired.
- **Dodge and critical hits work** (#28): dodge minus the attacker's accuracy, crits for player attackers; all default to 0.

# Words grow into kits, 41 verbs, and 13 more Arts abilities (branch claude/progression)

Author: Claude, for Noxys. All costs, cooldowns and strengths are **provisional balance**.

- **Each Word now gives three abilities** instead of one power: its first two at True Soul and a capstone at Enlightened. Enlightenment also strengthens the first two. The Word key (Z) uses the selected ability; **Next Word ability (B)** switches between them. Each ability has its own Tao cost and recharge. The Codex Soul page lists all three with lock state, cost and recharge.
- **41 rollable verbs (was 19).** 22 of Aristotle's candidate verbs are promoted to the roll pool: WEAKEN, GUIDE, RELEASE, SEAL, SENSE, ECHO, HEAT, COOL, SHAPE, SHRINK, ABSORB, EMIT, DISPERSE, CORRODE, SPLIT, MARK, DISRUPT, SILENCE, WARD, TEMPER, FORTIFY, RESTORE. Their affinities are provisional and awaiting Aristotle's canon check.
- **New shared status effects:** Exposed (takes more damage), Shrunk, Corroded (armour loss), Last Stand (cannot drop below 1 health), Foresight (dodges hits), Absorbing (damage turned into Stamina), Echoing (harder blows), Steadfast (no knockback), Doomed (delayed damage), Sanctuary (keeps hostile creatures out).
- **13 Arts abilities from Aristotle's #26 batch**, each with a node: Driving Blow, Shoulder Drive, Sweeping Step, Falling Form, Measured Feint (Force, deeper in the Force branch), and Flowbind, Shard Rise, Wind Shear, Rime Pin, Arc Needle, Bitter Dart, Shadow Press, Dawn Mend (Magika). The two dragon-only abilities wait for the creature caster. Magika nodes still share the one point ledger for now.
- Launch test casts every Word ability in both forms and every Arts ability.
- Word stages renamed Hidden / Awakened / Attuned (canon #43: True Soul and Enlightenment are late-game milestones, not 350 or 1,500 Tao). These Word kits are the provisional pre-ascension (Systemus) layer of #42.
- Merged Aristotle's #41: 9 more learned Arts (Backstep, Edge Alignment, Low Sweep, Current Step, Stone Brace, Soft Landing, Antidote Veil, Quench, Lumen Mark), original pixel icons for the HUD and tree, cast effects, and a scrolling tree (45 nodes).

# Skill tree, abilities, and the J key fix (branch claude/progression)

Author: Claude. All costs, cooldowns and strengths are **provisional balance**.

- **Skill tree (K):** 23 nodes in four branches (Body, Force, Magika, Soul), read from `eternia/registry/skill_tree.json`, so content can be added without code. Nodes give attribute bonuses or unlock abilities, and cost the same points as Anatomy ranks (one shared ledger, `PlayerPoints`). Nodes bought with fused (Monarch) points are lost on severing, like fused ranks.
- **Shared ability engine** (`eternia.progress.Ability`/`Abilities`): fuel (Stamina for Force, Mana for Magika, Tao for native), cost, cooldown, effect. First seven: Passing Step, Fault Strike, Rooted Stance, Ember Dart, Frost Guard, Tao Pulse, Second Wind. Three slots on R, G and V, with an ability bar beside the hotbar.
- Earning is visible: "+points" when training pays out.
- **Fixed: J did nothing.** Minecraft 26.3 reads input through SDL and renumbered keys (J is now 13, not 74). The character key was bound to Home. All Eternia keys now use `InputConstants`; the Dragonkind atlas arrow keys too. Players who ran the broken build may need to reset the Character key in Controls.
- **Launch test drives the menus:** it presses J, clicks every character tab, presses K, buys a node, and screenshots each step (through Minecraft's own input handlers). It also buys nodes through the server rules and checks prerequisites and costs.

# Prototype Word verb correction (aristotle/word-verbs)
- Converted BREATH→BREATHE, MOTION→PROPEL, REVELATION→UNCOVER, STILLNESS→STILL, MUSIC→RESONATE (Noxys-approved RESONATE), leaving confirmed named/historical Word records unchanged. All seven rollable IDs, native links, affinities and fuel rules preserved. Old keys remain read aliases for journals and runes; server player journals canonicalize without reroll. Disabled RESONATE candidate 1021 is folded into canonical ID 6 and reserved as a numeric read alias; no duplicate roll. Added tests for old names, hidden/revealed identity, old numeric alias and native affinity. No new abilities/authority granted.

# Dragonkind inside Eternia, and the shared power layer (branch claude/dragonkind-port)

Author: Claude. Dragonkind now runs inside the one Eternia JAR on Minecraft 26.3. All new numbers are **provisional balance**.

- **Dragonkind is a module of Eternia**, not a separate mod: dragons, eggs, nests, territories, wings, greatswords, the 8 weapon forms, light and heavy armour, shields, talismans, lenses, brooches, dragon parts, the field guide and the `/dragonkind` and `/dragonbook` commands. Its creative tab is "Eternia • Dragonkind".
- **No third-party art**: every dragon uses the original placeholder dragon model; items and worn armour borrow vanilla looks until original art exists; nest eggs look like the vanilla dragon egg.
- **Shared power layer** (`eternia.power`) replaces Tensura for everything, not just dragons: Mana / Stamina / Spirit pools and attributes, accuracy, dodge and critical stats, elemental damage tags, per-element resistances, spirit damage, and native status effects (paralysis, fear, black burn, fatal poison, mana poison, mana regeneration, magic and physical barriers, strengthen).
- **Model engine**: a second animation layer (head/attacks over the body), used by the dragons.
- **Set aside, listed in `docs/ports/Dragonkind_Port.md`**: wing drawing on players and wing trails, the breath beam visual, egg colours, shield blocking pose, the back slot (wings go in the chest slot), the four flight mixins, axe stripping and sickle tilling.
- Launch test now also spawns a Dragonkind dragon with live AI.

Crosswalk #12 rows touched: EP/existence appraisal, magicule pool, resist skills, status effects (native replacements as listed in the port notes).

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
