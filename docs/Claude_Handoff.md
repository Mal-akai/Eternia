# ETERNIA — CLAUDE DEVELOPMENT HANDOFF

**Prepared for Noxys's Eternia The Mod project · 18 December 2026**  
**Current development baseline: Eternia V0.10 · Minecraft Java 26.3 · NeoForge 26.3.0.119 · Java 25**

## 0. Instructions for Claude

You are a development partner on Eternia, working alongside Noxys (the creator and final authority on the lore, game design and balance) and ChatGPT (which has been building the systems with Noxys). You are not beginning a new game or a new interpretation of the world. Your job is to continue the existing implementation and faithfully express Noxys's original world in Minecraft.

**Read this handoff, the current Foundations, the Word Catalog, the V0.10 guide and the actual V0.10 source before changing anything.** Treat the current approved lore as constraints, not flavor text. If the code and the lore conflict, identify the conflict and propose a deliberate fix. Do not quietly change the lore to match convenient code. If a mechanic is unspecified, label the idea a proposal and ask Noxys when the choice could alter major systems. Temporary numbers and placeholders are not canon.

Use other games and mods as inspiration for *types* of gameplay, not as an instruction to clone their characters, exact skills, assets, interfaces, code or progression. Eternia is an original project with its own energy economy, identity, races and abilities. No required Tensura, Iron's Spells, ManasCore, Curios, GeckoLib or other third-party gameplay dependency is allowed in the new baseline. Optional integrations must degrade gracefully and cannot own foundational progression. Never import the old server's full rules or progression wholesale.

There are three intended handoff artifacts:
- This file: the high-level bootstrapping instructions, canon synopsis, technical map, roadmap and collaboration workflow. Give it to Claude first.
- **Eternia_Claude_Core.zip:** full current project source and resources, the V0.10 compiled JAR, the current canon/Word catalog, historical guides and the V0.9 fallback. Extract it into a clean directory. The actual working project is in `02-current-project/`.
- **Eternia_Claude_Legacy_References.zip:** separate, clearly labeled historical design documents, lore records, old module Java/text/config/data sources and datapack references. Use it when developing the relevant feature. These are reference materials, not dependencies or a second source root.

The handoff is a snapshot. It is not an assertion that every historic chat, every JAR, or all tabletop documents have been recovered. Where the recovered documents lack a rule or conflict, ask the creator. Do not infer certainty from a familiar name.

## 1. What is Eternia?

Eternia is Noxys's long-running original fantasy cosmology and roleplaying setting, which has evolved through tabletop campaigns, multiple incarnations/timelines, and a Minecraft multiplayer server. The current project is moving away from a large collection of mods and balance patches toward a genuinely standalone native RPG framework. The goal is not merely a modpack consolidation: it is to build the rules of Eternia's reality as systems, then build a living world and gameplay upon those systems.

Design pillars:

1. **Energy has a source, identity and cost.** Supernatural abilities should follow a consistent energy economy. Current reserve, capacity, permanent development, external charges and stored matter value are separate. No accidental free power, double-spending or exponential duplication.
2. **Characters are identities, not classes assigned at random.** A person's soul and Word determine natural powers and affinity. Races, abilities and evolutions arise for a reason. Two differently named abilities should not be identical simply because a conventional RPG wants a class list.
3. **Progression is meaningful and earned.** Humans can grow indefinitely in the lore, despite weaker starting potential. Race, body development, magical training, native Tao, mastery and conceptual understanding follow their own rules. Permanent choices matter. Avoid arbitrary universal respecs and pay-to-win grants.
4. **The world matters.** Dragons should behave as apex creatures with ecological niches, families and territory, not recolored hostile mobs. Civilization, exploration, professions, dungeons, relics, dangers and rewards should feel like part of the setting.
5. **Immersion and usability.** Vanilla/Bedrock-friendly pixel art, readable anatomy/HUD/menus, meaningful tooltips, interactions and animation. Avoid generic debug UI, excessive numeric clutter, unnecessary keybinds or features that exist only as operator commands.
6. **Multiplayer from the start.** Authoritative server state, latency-responsive client visuals, repeatable tests, no trusting client reward claims, no expensive unbounded world scans, preserve persistent identities, and avoid unstable addon dependencies.
7. **One installable Eternia JAR, modular internally.** Do not make another required library mod just to split code. Existing namespaces are retained for resource compatibility, while one loader entry point initializes internal subsystems.

## 2. Source hierarchy and canon labels

When sources disagree, use this order:
1. Noxys's latest explicit decision or correction.
2. Current `01-canon/Eternia_Foundations.md` (latest recovered revision, includes V0.10 platform decision and superseding Monarch rules).
3. Current Word catalog; only owner/meaning/status explicitly marked confirmed is confirmed. Candidate ordinary verbs and interpretation notes are not approved mechanics.
4. Current V0.10 Java and packaged JSON: truth about what the program *currently does*. Technical values and hacks are often interim.
5. Latest V0.10 guide / V0.9 mechanics guide (latter mainly for retained gameplay; ignore its original 1.21.1 platform section).
6. Earlier standalone guides, source projects, archived roleplaying materials, and legacy server files: design history. Use context without automatically adopting it.

Label work in these terms: **CONFIRMED CANON**, **IMPLEMENTED AND TESTED** (state exact test), **IMPLEMENTED BUT NEEDS PLAYTEST**, **PROVISIONAL BALANCE**, **HISTORICAL / SUPERSEDED**, **PROPOSAL / NEEDS AUTHOR APPROVAL**.

A previously compiled JAR is not a successful visual client playtest. A successful dedicated boot is not proof the UI or packet round trips work. An old design note is not permission to ship all its suggestions.

## 3. Current timeline and cosmology

### Origin and the universe
- The One is the origin of all Tao. Tao is diluted Nth Energy. Matter can be a manifestation of energy. The One's Word is CREATE; the divine name Adam must not be confused with human Adam, whose Word is OVERCOME.
- The One created souls from fragments of himself. Originally associated with CREATE, they developed distinct identities and Words. A soul shapes the physical body. Spiritual health is tied to maximum Tao, not the number of points available to spend right now.
- The original human Adam was accidentally oversaturated with Tao. Humanity received more Tao than intended. Cain the Conqueror's first Titanomachy followed. Monarch Magikas and Systemus act to restrict premature Tao development among humans.
- Abaddon travelled back to prevent the original event, producing the current primordial/Chaos era. This is not the same timeline as Mourning Light or all of the earlier campaign incarnations. Do not insert future civilizations, races, gods or weapons without checking when they exist.
- Dragons dominate the surface. Spiritkind occupy the intense environment below; Demonkind and dragons often live as families rather than ordinary human civilizations. Humans survive in scattered groups, organize, negotiate and build. Earlier lore describes Abel sinking Tartarus and Tytans to form a Hell kingdom; the current primordial world predates that arrangement. Exact Demonkind/Spiritkind origin is still open.
- The humans' struggle culminates in a settlement, treaties with dragons and Demonkind and a tower reaching toward the heavens. They want order, salvation, strength to defend themselves and a way to repair the world. The One answers by allowing his game again: **Systemus returns**.
- Systemus, Titanus and Solstice are artificial authorities, historically without Words. The current game must not invent Words for them.

### Current Minecraft roleplay context (historical server narrative, not baked-in mechanics)
- Noxys plays Noxys_Black; the Chaos-era character Mal’akai is King of Humanity. He earned acceptance through tasks and dealings, and married Abagayl, demon Queen of Monsters, as a political union to unify tribes against dragons. Ragnar, previously chained and weaponized by dragons, became an ally after Mal’akai offered freedom, food and home.
- El Dorado, the City of Gold, was largely destroyed in a dragon assault. Avalon, a northern snowbound survivor city, has fortified walls, church/hospital, tavern/restaurant, war room and a community that needs useful jobs, trainers, economy and services.
- The creator tests early play on a separate non-OP character to see what a normal player experiences; do not design around operator tools alone.
- Earlier roleplay used Tensura abilities and EP as convenient substitutes. Traits, skills and old progression are *not* the intended final implementation of Eternia. Preserve the story, not dependency on those systems.
- Historical tabletop character associations are in the Word Catalog and in the separate Mourning Light character registry. Those sources include multiple incarnations and timeline exceptions; use the current foundations for which rules apply now.

## 4. The energy economy — most important mechanical invariant

### 4.1 Tao, a soul and health
- **Maximum Tao** is the soul's capacity/potential; it determines spiritual health and thereby physical health. **Current Tao** is the usable reserve. Spending current Tao does not reduce capacity or spiritual health. Permanent loss of maximum Tao *can* affect health.
- Current Tao recovers through real sources: food, sunlight and deliberate energy absorption by sufficiently sensitive souls; kills transfer available energy. In the game kills should grant Tao automatically (gameplay convenience, not a requirement to meditate after each kill).
- Most animals acquire Tao by eating prey. Dragons and Demonkind are naturally advantaged. Humans can meditate, train, cultivate and use other methods.
- Ambient Tao should be a finite, shared regional resource. A sufficiently powerful absorber can make an area hostile to magic by draining its energy. Other anti-magic modes may interrupt or nullify circuits; do not conflate them. Exact anti-magic taxonomy remains open.
- Spending Tao to manifest fire does not immediately refill the regional field: the Tao became fire and its consequences, interacting with the environment. Any eventual recovery must go through an actual source.
- Safe growth gradually stretches the soul's capacity. Taking more than the soul can hold produces oversaturation / Tao poisoning. Excess current drains quickly; maximum capacity adapts slowly. A survivor may gain greater maximum Tao. Oversaturation is not merely normal poison or magic damage and must not be trainable into immunity through those generic resistances.
- Prototype caps (start 200, cap 10,000; store 100,000) are numerical safeguards, not lore caps. Human unlimited potential in lore means later design must not permanently cap humans below other species.
- Genuine spiritual wounds should eventually be distinct from over-saturation and from ordinary physical injury. The exact spiritual injury ledger and physical health formula are unresolved.

### 4.2 Energy forms and transformations

| Resource | What it represents | Who uses it | Accounting |
|---|---|---|---|
| Nth Energy | Highest energy/conceptual Word authority | Enlightened/authorized Word holders | Finite, spent; Tao condensation proposed/known historically, exact ratio not finalized. Not a normal spell currency. Not implemented. |
| Tao | All souls' fundamental power, diluted Nth | Native Tao users, all underlying souls | Current/maximum separate. Native ability use spends current. Growth changes maximum. |
| Magika Workers | Monarch-produced entities/units of refined development | Attached Monarch users | Creation permanently consumes maximum AND current Tao. Free and committed workers must be tracked independently. |
| Mana | Rechargeable usable refined power | Structured Magika spellcasting | Spending Mana is operational, not permanently losing workers. Ambient Magika supply is separate from personal Mana. |
| Physical Points (PP) | Permanent natural or fused physical development | Both routes | Gains through training/body tempering or fusion. Never interchangeable with spendable stamina. Distinguish permanent origins. |
| Stamina | Rechargeable martial energy | Martial techniques and training | Capacity derived from permanent physical development; techniques consume it. |
| Quantum Energy / Binary | Code of reality/material forms | Authorized Equivalent Exchange abilities | Matter-value store is separate from Tao. No conversion of common blocks into arbitrarily huge free Tao. Not implemented. |
| External stored power | Charged artifact, seal, gift, ability source | Eligible recipient | Paid at source, tracked independently, constrained uses; no automatic new native affinity or duplicated power. |

Tao is roughly ten times as potent as its refined counterpart on average in the author's setting, and conceptual Word power may be vastly greater. Do not take this as a universal 10x damage or arbitrary exchange rule. Exact conversions and balance must be authored.

### 4.3 Two cultivation routes
**Native Tao (no Monarch):** natural affinity and soul-compatible innate powers. No Magika circuits or structured Magika spells. Native users can use Tao to temper the body and develop physical attributes, and use externally supplied artifacts that are not native spells. Tao can be learned before Systemus returns or by exceptions that remain outside it. Titans have natural circulation/body tempering separate from Monarchs.

**Monarch cultivation:** Tao is converted/degraded into workers. A Monarch intentionally limits its host's higher Tao growth. Producing workers reduces BOTH maxima and current Tao (fully consumed, not a rechargeable expenditure). Free workers contribute to Mana capacity; workers can be permanently embedded into magical circuits or fused into the body. Workers committed into circuits/body stay until Monarch death/departure; no daily refunds or normal respecs. On a Monarch's genuine loss, its workers, Mana, circuits, worker-derived development and spells are lost; natural investment persists and burned maximum Tao is not returned.

Physical aptitude and Magika aptitude can differ. Real exercise creates permanent Physical Points; natural Tao tempering is separate from fusion. Structured magic uses Mana. Martial arts and fighting styles use Stamina and the specialized **Force** affinity; Force is versatile, particularly effective against structures. Techniques stack with weapon properties without double-applying damage multipliers.

Structured Magika spells **are not restricted to the caster's natural affinity**. Their own affinity is more efficient, and foreign structured spells require additional ambient Magikas and suitable circuits/formula. This is a critical correction to earlier V0.4/V0.6 restrictions. Native soul-derived power remains Word/affinity-compatible. Neither mixing spell affinities nor receiving a scroll changes innate affinity.

### 4.4 Systemus return and forced attachment
Worlds begin with Systemus dormant. It returns as a persistent global story event; currently an operator invokes it manually. When returned, ordinary souls are forcibly bound to Monarchs. There is no normal accept/refuse screen. Certain explicitly defined Words may prevent attachment or grant an ability to destroy the Monarch. Destroyed Monarchs do not automatically return. Those specific exceptions have not been authored yet; don't infer them from English names. Current admin policy test states STANDARD, BLOCKED and DESTROYABLE are placeholders, not actual Word assignments.

## 5. Words, affinities, powers and consciousness

- A Word is the fundamental personal identity of a soul and its conceptual authority. Related Words may overlap, but their scope follows commonly understood concepts, not opportunistic semantic tricks. E.g. BURN means destroy by burning, not arbitrary transformation; IGNITE generates/starts fire, FIRE may control existing fire, SCORCH is heat damage, COMBUST is burning. Do not collapse them all into one fire class.
- Exact simultaneous identical Nth Words are normally excluded within one timeline. Alternate incarnations, multiverse anomalies and deliberate canon exceptions exist. A hidden potential Word can be assigned early; it need not be immediately known or fully awakened.
- A Word and affinity may evolve. A drastic soul redefinition can happen via Systemus ascension or Maramusa's FUSE. Do not implement unrestricted ability copying as Word acquisition.
- True Soul grants access to the Word and spiritual/intangible form in the older lore; ordinary assignment, True Soul, enlightenment, Crown and Nth authority are distinct. The exact boundaries between these and the dormant latent Word need author confirmation.
- Enlightenment comes from understanding the Word and its conceptual meanings, not simply gaining a large Tao amount. Crown is linked to Nth accumulation/authority, and visual appearance may reflect stored Nth. Historical 1000:1 vs 250:1 Tao/Nth conversion notes conflict; neither is approved for the current implementation. Grammar-based Nth costs (verbs, nouns, modifiers, prepositions, own Word) are history, not a ready-to-copy formula.
- Current registry is data-driven but **not a completed skill system**. The actual JSON contains 108 Words: 41 recovered historical named Words, 60 proposed verbs and 7 prototype identities. Only the 7 prototype Words may roll. Candidate and historical Words unrollable; explicit approvals needed. 22 ability descriptors include 14 elemental native/spell prototypes, two techniques and six disabled Nth authority placeholders.
- Prototype Words are KINDLE/Fire, BREATH/Water, SHELTER/Earth, MOTION/Air, REVELATION/Light, STILLNESS/Ice, MUSIC/Sound. This one-to-one test mapping is not final. A latent Word's affinity may still reveal it indirectly; final secrecy/uniqueness isn't present.
- Historical identities worth knowing: The One CREATE; human Adam OVERCOME; Eve NURTURE; original Cain DESTROY; Abel UNDERSTAND; Ketsu BREAK (Cain incarnation SHATTER; Fatebreaker FREEDOM); Sol/Helios IGNITE; Prometheus FIRE; Orpheus BURN; Mahō TRANSFER; Jinrui ACTUALIZE; Abaddon INVERSE; Julius Chronos CHRONATE; Maramusa Masamune FUSE; Noxys DEVOUR; Systera REMEMBER; Merlin REPLICATE; Arthur Pendragon ENLIGHTEN; Arthur Morgan POWER; Alfred Morgan CONFUSE; Terron LIMITLESS. Review exact owner/status and boundaries for all other Words in `Eternia_Word_Catalog.md`, not guesses.
- Do not infer power or grant from an English label, domain/category or historical owner. Each authored operation must define what it can affect, what it cannot, cost, source, type, target, resistance/priority, cooldown, mastery, prerequisites, and Monarch exception (if any).
- Desired future powers include a wide variety of original ability families inspired by RPG abilities (analysis, perception, enhancement, movement, combat spells/techniques, support, defense, energy manipulation, restoration, transformations, transfer/replication, conceptual effects). They must use shared ability infrastructure rather than writing bespoke systems for each skill. No automatic universal access to theft, copying, resource generation, revival, invulnerability or creation.

### 5.1 Elemental polarity and affinity — recovered historical rules, review before coding
Earlier tabletop scheme distinguishes Light and Darkness as prime sources. The Light-aligned sub-elements: Fire, Air, Earth, Lightning, Water. Dark-aligned: Ice, Thunder, Acid, Psychic, Poison. Restorative cycle Water → Earth → Air → Fire → Lightning → Water (buff/half cost). Hindering pairs Ice→Fire; Thunder→Air; Acid→Earth; Psychic→Lightning; Poison→Water (old damage multipliers 2x and 0.5x reverse). Immunity pairs Fire/Acid; Earth/Poison; Water/Ice; Lightning/Thunder; Air/Psychic. Light/Darkness hinder and restore one another but do not buff each other. The actual interactions, damage typing and modern balance need approval; these historic rules are not the V0.10 runtime matrix. Complex affinities (e.g. the historical Genesis affinity of Rejuvenation/Growth/Evolution from Light+Water+Earth+Psychic) need explicit definitions. Don't infer every compound affinity simply by adding letters to a registry.

### 5.2 Magical circuits and anatomy
Canonical total is 200 circuits: Cerebrum (brain) 50; Stomachus (torso/aura), Dextera (right arm/offense), Sinistra (left arm/support), Pedes Dextera (right leg/mobility), Pedes Sinistra (left leg/defense), each 30. Older 206/finger notes are superseded. The six named mastery concepts in tabletop: Ethereal Mind (Cerebrum), Mindfield Overflow (Dextera), Spellblade Surge (Sinistra), Kinetic Casting (Pedes Dextera), Aegis Core (Pedes Sinistra), Overaura Resonance (Stomachus). Final mastery triggers and Soul Sanctum/Mana Zone relation are open.
- Current J anatomy menu shows body regions. Bilateral circuits are distinct; physical ranks like movement/jump, melee/mining/impact, armor, knockback resistance and sensitivity are independently selectable. Do not force speed and jump to scale together.
- Current ranks are committed server-authoritatively, not refunded through minus button. Draft UI can undo uncommitted proposals. No committed stat respec unless later specific ability explicitly defines a lawful transformation.
- Learned resistance comes from repeated damaging exposure. Ordinary resistance progression stops at rank V (50% in current test). Nullification is different: may be granted by Systemus, racial evolution or authored power. No casually farming immunity. Spiritual damage and true conceptual effects need distinct handling.

## 6. Character creation and races — future layer, do not rush

The White Room is the creator's original scene: apparently infinite all-white space, a shallow-looking water floor one can reach through, ripple spreading when entering, distant silhouette of a man (The One). Eventual character creation begins here. The story of Systemus's return and The One's tutorial is important. A particular reference ability had a planet/water room; use original art/scene mechanics, not its code/assets.

Order matters: assign the latent Word first without revealing it immediately. Then offer curated choices compatible with Word, affinity, actual species physiology and world era. Noxys proposed three wishes: race, starting ability, background (starting items/opportunities). UI list rather than elaborate puzzle as first version. Counts, weights, rerolls and reveal timing are undecided. A Fire Word should not randomly get an innate Ice power or Ice-specialized race; neutral races may be compatible. Racial intrinsics are real biology — do not delete wings or lineage traits from a race to make the roll fit.

Known broad origin: Humans and Dragons are dominant starting species of primordial Earth; Humans hide/wander/form settlements; beastmen extremely rare. Elves can be magical mutations of human lineages; vampires a further blood mutation of elves. Dwarves/giants have earlier Cain/Tytan lineage connections; clarify original lineage versus later mutations before final taxonomy. Dragonkin/half dragons inherit traits. Bird beastmen may naturally fly; ordinary humans and dogs do not. Each race can have different aptitude, starting potential, physiology, native traits and evolution conditions. Final-stage races must not be normal newborn choices. Humans' adaptive/unlimited growth potential and easier True Soul pathway must remain meaningful.
Do not reuse ancient race table percentages or the old Eternia Reality Engine's fixed presets by default. Those managed legacy Tensura. They are evidence of player experience: players spotted fixed combinations and wanted more chaos/variety. Our new Word-first system should provide authored compatibility, variety, and authentic progression.

## 7. Current implementation: V0.10 (verified files)

The approved target is Minecraft Java 26.3, NeoForge 26.3.0.119, Java 25, ModDevGradle 2.0.150. **Do not backport accidentally** or assume Java 21/API names still work. V0.9 is the separate 1.21.1 fallback, not a dependency. Use matching versions on both client and server; clean new world. All 89 Java sources were recovered/rebuilt. The sole mod ID is `eternia`, one @Mod entry point. The old resource namespaces are intentionally retained: eternia, eternia_artisans, eternia_dungeons, eternia_glory and selected Minecraft resource overrides. The source includes the wrapper, resources, tests and smoke-test evidence.

### What is present
- Native Tao ledger, regional ambient Tao and Magika stores, absorption, food/sunlight and kill reward, poisoning, health scaling, permanent development and Monarch attachment/severance.
- Affinity and packaged Word/ability registry, concealed latent Word, independent test-stage flags, test admin commands; only seven rollable prototypes. Not the final Word authority or role selection systems.
- J-key anatomy/skill tree/resistance/stats, resource HUD, physical attributes, circuit investment, stamina/Mana, two basic Force techniques, resistance adaptation.
- Artisans: deposits, crystal mining and gem cutting minigames; varied gem tiers/qualities, equipment, grindstone, meditation, gem-key recipes, rune-writing and externally charged equipment/scrolls/grimoires with server-side validation.
- Native elemental effects and equivalent structured spell prototypes (shared effect logic with different fuel/qualification). Rune writing and grimoire casting are Monarch-gated; foreign spell use requires ambient supplementation. Rune seals provide paid external power independently.
- Dungeons and Labyrinth: key tier gating, portals, themed procedural/layout rooms, private sessions, mobs/encounters, loot/progression, recovery journal, dungeon HUD and persistence. Legacy reflective optional Tensura EP and Apotheosis inspection remain guarded — future native replacement/remove them.
- Glory: native ledgers, God Coin wagering/flips and challenges, preserved internal module. Test its behavior with fresh players.
- Menu: custom title-screen hook. V0.10 migrated the client rendering and input layers (SDL), coin frame model mapping and resource formats. These need actual graphical validation.

### Not present yet
Not a production modpack. No final race physiology/character creator, no real True Soul/intangibility, no Crown/Nth execution, no Quantum Energy account, no complete native mob souls, no full generic ability engine or skill trees for every Word, no comprehensive elemental combat rules and spiritual injury, no port of Dragonkind, Sacred Relics, Dap/cooperative animations, Genesis/worldcrafting or most of the earlier server/QoL mods. Admin policies and flags are tools, not player-facing canon.

### Prototype runtime examples (verify in code before retuning)
- Start 200 Tao. Safe max 10,000, stored max 100,000. Restore food four per nutrition, sunlight one per sec; kill rewards based on mob max health (capped at 300 in V0.5, check current handler). This is an approximation until individual native mob-soul state. Safely absorbed units give assimilation; overfill leaks 2+excess/50 per sec, max adaptation about +1 per five sec. Native temper/express require max Tao >=300; temper spends 10 current with cooldown. Do not construe these constants as permanent canon.
- `/eternia cultivate <Tao>` consumes both maximum and current, 10 workers per Tao in prototype. `/eternia fuse <workers>` creates PP from free workers. Mana max = free workers. Refinement of current Tao restores Mana, not workers. Worker investment shrinks free Mana cap.
- 50 PP per physical rank, 50 free workers per block of five circuits or skill rank; aptitude and cadence provisionally determine training/conversion. Stamina max base 40 + natural PP + fused PP, safety cap 100,000. Resting without starvation restores 3 per second. Impact 15 stamina, arms 10 sec, conditional melee or tool-tagged mining. See current code and V0.9 mechanics for exact numbers.
- Ambient cells are 4×4 chunks per dimension; Magikas and Tao are separate pools. Prototype field starts 160 and refills 1 every ten sec. Foreign Magika spell costs approximately additional 25% ambient pool. Must validate server-side; no ambient refund on every effect.
- The 18 traced glyph patterns include neutral equipment upgrades and elemental spell/brand patterns; paper seals are per-world one-use records, so copied seal items share underlying uses. Ink now consumes Mana in Monarch route. Earlier V0.4 Tao-ink rule is superseded. The client processes stroke coordinates; server validates ordered pattern, session, target, eligibility and costs. Human input cannot be proven just from a submitted pattern. Practice does not award power.

## 8. Source architecture / where to look

All paths relative to `02-current-project/`. Use the generated `Source_Map.md` and package/class names for exact files. The original project docs are included within the source directory.
- `build.gradle`, `settings.gradle`, `gradle/wrapper` — version and dependency setup; gradle run configs.
- `src/main/java/eternia/Eternia.java` — single loader entry, initializes Artisans, GloryMod, Dungeons, Pathways.
- `eternia/artisans/Pathways.java` — primary gameplay/run-loop commands/energy progression integration; inspect alongside Energy, Tao, Soul, Cultivation, Circuits, Body, Resistance, Martial, Technique and Ambient. Despite the package name, this currently contains the main RPG core, not just crafting.
- `eternia/artisans/WordRegistry.java` — validates stable Word IDs/keys, status, rollable pool, explicit native links, fuel/scope and enabled operations. JSON is under `src/main/resources/eternia/registry/words.json` and `abilities.json`. Earlier catalog path saying core/src is historical. New JSON entries rebuild the JAR. No live datapack reload here.
- `Formula.java`, `Runes.java`, `Glyph.java`, `RuneScreen.java`, `Workshop.java`, `Meditation.java`, `Lapidary.java`, `Picks.java`, `Artisans.java`, `Deposits.java`, `Rules.java`, `Signal.java`, `Client.java`: inspect both gameplay and client UI before changing storage/networking; rune and workshop sessions must validate input/server timing.
- `CharacterScreen.java`, `AdminCore.java`: draft UI, status and administrative testing. Read permission checks and persistence. Use safe, confirmed reset commands rather than assuming universal playerdata wipes.
- `com/eternia/dungeons/`: DungeonSession orchestrates gameplay, DungeonRuntime tick and lifecycle, DungeonKeyItem/Rules and portal, DungeonClearLedger/LeaseLedger/RecoveryJournal persistence; layout and room rules subpackages; DungeonTensuraBridge and DungeonApotheosisCompat optional reflection. Do not use third-party EP as native Tao once individual mob soul data exists.
- `com/eternia/glory/`: GloryMod, GloryLedger, ChallengeManager, CoinFlipManager, GloryInventory & Commands; consult WagerMath/TossMotion. Internal Glory state is distinct from Tao/reset.
- `eternia/menu/mixin/TitleMixin.java`, `eternia/port/NbtCompat.java`, `PortGui.java`: platform port helpers/rendering/mixin. Do not copy 1.21.1 signatures into 26.3.
- `src/main/resources/META-INF/neoforge.mods.toml`: one mod entry, exact minimum loader and game metadata. resources data includes damage types, recipes, worldgen, advancements, loot, dimension definitions. assets namespaces include item/block models, item definitions, localized text and existing textures. Preserve resource IDs unless making an explicit migration.
- `TaoTest.java`, `TaoTest-results.txt`, `Server-smoke-test.txt`: reproducible assertion suite and previous evidence. The suite checks 108/22 registry, concealed identity, affinity, authority isolation, forced attachment, policy, severance, reset/reroll, conversion, native/worker investment, separate reserves, seals, 200 circuit cap/resistance, overflow/ambient conservation, migration, 330 allocation cases, 49 affinity pairs, 889 page selections, 18 patterns and 1,800 jitter trials.

## 9. Build and QA contract

Expected commands from extracted project root (environment must have Java 25 and NeoForge dependencies):
```sh
./gradlew --version
./gradlew clean build taoTest
./gradlew runClient
./gradlew runServer
```
Windows equivalent: `gradlew.bat`. No claim these exact Gradle commands have been run successfully for V0.10; the previous environment could not complete normal Gradle dependency resolution. Its JAR was compiled directly against the official patched Minecraft distribution and exact loader libraries. Reestablish a reproducible Gradle build before publishing the next release if possible. If you rely on direct compiler commands, preserve inputs/versions and explain. Never fabricate a build.

**Previous evidence**: all 89 source files compiled, Java assertion suite passed, isolated production dedicated server boot with exactly Eternia, Minecraft and NeoForge; 1,875 advancements, world created, Overworld/Nether/End/Dungeon/Labyrinth loaded, Done (4.418s), chunk saves. Nonfatal Mojang service/network and Linux Netty logging warning encountered. No authenticated client join, client rendering or end-to-end gameplay verified. This handoff did not rerun the build; it packages the saved evidence.

**Highest priority playtest**:
1. Fresh 26.3 NeoForge 26.3.0.119 installation, Java 25. Only V0.10 JAR in mods. New world. Title screen, loading, login; J anatomy / stats / resistance / skill tree. Test multiple GUI scales and client keybinds.
2. Test Tao accounting: max/current, food, sunlight, native kills, absorption/overfill, health, logout/login. Confirm hidden Word and current affinity. Exercise independent attributes and draft commit; verify no overspend/reduction packet. Try ordinary player and operator.
3. Systemus dormant, `/eternia systemus return` as op. Existing/new players attach; blocked test policy doesn't; destroyable can shatter once; severance persists and correctly removes only worker-derived progress. Test save/reload and both types of admin reset on disposable player.
4. Runes, same/foreign affinity, ambient depletion, grimoire and scroll seals, duplicate seals, client input. Run a mining/cutting minigame and tiered gem key. Test high latency and low FPS; client prediction must never create extra rewards.
5. Dungeon portal enter/run/clear/exit/abort/restart, key tooltip and HUD, loot, session cleanup, multiple players. Glory coin flip/challenge ledger and model frames. Test without third-party mods.
6. Record exact conditions, crash logs, reproduction steps, expected vs actual behavior. Test dedicated + matching client; runtime testing is not replaceable by compilation.

### Existing test commands (not tutorial)
`/eternia status`, `/eternia absorb [force|off]`, `/eternia temper`, `/eternia express`, `/eternia cultivate <Tao>`, `/eternia fuse <workers>`, `/eternia stride`, `/eternia technique impact`, `/eternia systemus return` (operator), `/eternia systemus shatter` (explicit allowed rule), `/eternia systemus sever <player>` (op test). Use J menu.
Operator tools include `/eternia admin inspect <player>`, `/eternia admin tao <player> <maximum> <current>`, `/eternia admin reset <player> progression confirm`, `/eternia admin reset <player> character confirm`, `/eternia admin reroll <player> confirm`, `/eternia admin monarch <player> blocked|destroyable|standard confirm`, `/eternia admin words`, `/eternia admin wordinfo <WORD>`, `/eternia admin wordstage <player> latent|true_soul|enlightened`. Actual Brigadier code is authoritative; permissions/confirmation requirements must remain. Resets clear core progression only; not inventory, Glory, world, charged seals or every other mod.

## 10. Next design and development priorities — NOT permission to implement everything

### P0: Stabilize and audit the port
Perform fresh client/server smoke tests, fix launch/network/client failures, restore reproducible build, audit save schema and client prediction. Preserve 1.21.1 branch for history. Avoid adding dozens of features before the baseline is playable. Confirm resource IDs, no external class linkage, all gameplay actions and tests.

### P1: Fundamental native runtime and extensible ability engine
Separate the soul/energy ledgers cleanly, add a clear transaction/accounting model with one debit and a recorded origin. Establish native mob soul potential & energy transfer rules, separate true spiritual injury and health from reserve spending. Replace temporary health-based reward/historical external hooks deliberately. Audit permanent investment and identity stability, region caps, death, dimension and login behavior.

Make a common typed ability runtime: proposed fields for stable ID; kind/scope, operation, affinity; grant source & conditions; costs of Tao/Mana/Stamina/Nth/external; target/shape & range; cast/wind-up/interrupt/sustain/commit; cooldown; mastery/evolution; resist/mitigation & priority; valid target categories; duration; server-authoritative state sync; visible/predictable feedback. Include success/failure semantics and atomic resource consumption, source-tracking and safe grant/revoke, not just an English string or a command. Use original, author-approved operations and explicit allowlists. Treat data-driven configuration vs runnable effect handlers separately. Current registry is a useful start.

Author the Word catalog systematically (the 41 historical/60 candidate records are a backlog). For every Word: define exact ordinary/collective meaning, related vs excluded meanings, allowed operations, target bounds, affinity, cost/fuel, natural vs externally granted, progress prerequisites, counterplay, test cases and applicable Monarch rules. Obtain decisions in groups; don't generate hundreds of unauthorized skills as final canon. Introduce new executable ability families only when the policy and ledger are ready.

### P2: Magical formulas, body training, combat/defense
Build reusable spell formations with actual costs. Older magic branch notes propose Law of Allocation: increasing range/splits/overlaps divides a finite energy budget, never duplicates damage. Runes and spell circles should support learned signs, research, teachers, material/verbal/gesture components, cast interruption, persistent zones & projectiles with source semantics. Treat earlier fixed formula lists as prototypes. Give martial Force distinct styles and techniques, proper stamina/counterplay, useful weapons and physical training. Add resistance/damage categories, healing, anti-magic and source distinctions deliberately. Core gameplay should be usable without admin command spam.

### P3: Racial physiology, soul states and evolution
Authored race lineages/era availability/aptitude, native passives and diverse starting potential. True Soul, spiritual form, healing/injury, enlightenment, Nth and Crown conditions (confirm geometry/ratios first). Separate hidden Word and actual possession/ownership. Test that distinct identities stay persistent and that same-timeline uniqueness rules are enforced only where approved.

### P4: Character creator and Systemus narrative
After race/ability registries and lifecycle exist, implement immersive White Room, silent Word assignment, compatible curated choices of race/start ability/background and eventual reveal. NPC teachers and story-driven discovery, actual tower ritual and Systemus tutorial; no optional opt-out for ordinary souls after return.

### P5: Consolidate legacy high-value content on native rules
Dragonkind, Artisan expansion, Sacred Relics, social/Dap, Genesis/worldcrafting, native structures/quests/Avalon and ItemStudio. Use supplied legacy references as design/code research, port deliberately to 26.3. Do not compile legacy 1.21.1 source against 26.3 unchanged, install all legacy JARs together, or assume third-party integrations are now native. Review author-owned assets and licensing before bringing old graphical/audio assets over. Make each module pass the standalone tests and have explicit balancing against Tao, not Tensura EP.

## 11. How Claude and ChatGPT should work together

1. Noxys decides priorities and approves lore/balance changes. Use the same baseline and separate tasks to avoid two assistants editing the same file set. Prefer one shared version-controlled repo; commit V0.10 as a clean reference, then use branch per task. If no repo, exchange exact project ZIPs, changelog and version identifiers; never overwrite someone else's separate edits blindly.
2. At each task start state the base version/commit, chosen responsibility and relevant canon files. Check the current source rather than relying on remembered API or old guide. If an answer can be obtained from the handoff/code, use that rather than repeatedly requesting information.
3. Deliver small coherent vertical slices: design/acceptance criteria, implementation, tests, build artifacts, documented limitations. Keep registry/data changes explicit and track save format changes. Never hide a failed test or claim a capability from a stub.
4. Preserve server authority: validate sender, permissions, session expiry/proximity, target/reach, resource balances, cooldown and payload size; don't trust client timestamps/coordinates as rewards. Use prediction for responsive minigame/animation input and server adjudication, bounded latency handling. Avoid unsafe deserializers, arbitrary player NBT/command editor, per-tick global scans, and untrusted unrestricted scripts.
5. For actual releases use clean numeric file names such as `Eternia_V0.11.jar`, `Eternia_V0.11_Project.zip`, `Eternia_V0.11_Guide.md`. No TEST/audit suffix inside the published JAR name. New release number only when an actual artifact exists. Confirm backup/revert steps. Keep private or third-party reference assets out of public redistributions.
6. After each approved change update a concise handoff/changelog: confirmed author decisions, changed files, migration effects, tests run/results, uncaught bugs, open questions, next task. Update Foundations only for actual approved canon, not speculation. Maintain a single task ledger so Claude and ChatGPT share new decisions.

Suggested task message to Claude:
> First, read this handoff and the Foundations, Word Catalog, V0.10 guide, project README and test evidence. Inspect the V0.10 source. Confirm you understand the distinction between canon, prototypes, legacy server systems and open decisions. Give me a concise architecture summary and propose a safe task boundary. Do not rewrite the project, invent canonical powers, or claim tests you didn't run. Then, once I assign a module, implement that slice against the current standalone 26.3 baseline, with tests and a handoff for ChatGPT.

## 12. What still needs creator decisions

- Native creature/soul reserve, transfer on killing vs other consumption, Tao density and replenishment, energy transformation and spiritual injury.
- Exact current Nth Energy condensation, grammar/costs/limitations, True Soul/enlightenment/Crown milestones and unique Word ownership exceptions.
- Affinity taxonomy and complex combinations, resistance/anti-magic field semantics, movement/physical training progression, power scaling and damage categories.
- Which historical Words can be assigned to players, which candidate verbs approve and operation definitions; Word–affinity–ability–race compatibility and explicit Monarch exceptions. No automatic all-Word rolling.
- Aptitude rates / worker economy / Stamina and Mana scaling, precise attribute caps; whether overall EP-equivalent metric is even desirable.
- Race lineage availability by era, growth/evolutions and curated three wishes UI.
- ItemStudio creation privilege boundaries, stat caps, lore identity, and whether/when external creation permissions grant stronger item actions.
- Cross-version save/migration policy; whether to release/reset legacy world. V0.10 migration has only been smoke-tested on a fresh world.
- Which legacy submodules are next, which assets are approved to reuse, how to balance them against Eternia's native systems.
- User's future approvals override handoff proposals. Record decisions; do not silently resolve all these yourself.

**Read `Legacy_Context.md` for detailed old server feature context, and use the original historical documents selectively.** Start coding from the current project's source, not from the historical references.


---

# Primary source appendices

The following complete reference texts and historical context are embedded so a new Claude chat can read the entire primary design reference even without unpacking the ZIP. Original files also exist individually in Core/Legacy.


---

# Appendix A — Current Foundations of Existence (complete source reference)

# Eternia — Foundations of Existence

Canon reference • 18 December 2026 • Updated for V0.6 and subsequent design discussion

This reference captures the author's current explanations. Implementation ideas are explicitly separated from the established lore. Older prototypes and earlier lore interpretations should be reconciled with these rules during development.

## Origin

- All Tao ultimately comes from The One. Tao is the diluted form of Nth Energy.
- The One's Word is CREATE. He made souls from fragments of himself. Those fragments originally inherited CREATE and eventually developed distinct identities and Words.
- Energy is fundamental to existence. Matter is a possible manifestation of energy. Every supernatural phenomenon requires a source of power.

## Tao and life

- Maximum Tao determines spiritual health, which in turn determines physical health because the body forms around the soul.
- Current Tao is available energy. Spending it does not diminish maximum Tao or spiritual health.
- Natural activities such as eating and receiving sunlight allow a soul to recover its Tao. Souls sufficiently sensitive to Tao can also absorb energy from their surroundings.
- Absorption can deplete an area's energy, affecting magical activity and recharge rates. Anti-magic fields have multiple forms depending on what happens to energy in an area. The exact name and severity of an absorption-induced field still require confirmation.
- Safe soul growth resembles gradually expanding a water balloon. Gradual growth can reach very large capacities.
- Intake beyond maximum capacity causes Tao poisoning. Current Tao exceeds maximum Tao and drains back toward it. During over-saturation, maximum Tao also rises slowly as the soul adapts, at a much slower rate than the excess drains. Survivors can emerge with greater maximum Tao.
- Maximum Tao and current Tao are separate. An overfilled reserve does not itself increase spiritual health; only adaptation of maximum capacity does.
- Tao spent to manifest fire has become fire. The fire interacts with matter, producing ash and other consequences. Energy then circulates through the environment and organisms. Spent energy is not automatically refunded to the ambient Tao pool.
- Most animals acquire Tao by consuming prey. Dragons and Demonkind gained dominance through this advantage. Humans developed alternative methods such as meditation over their kills. In the mod, kills should grant Tao automatically, following the gameplay convenience of Tensura EP rather than requiring meditation after each kill.
- Players should be able to choose which physical attributes receive investment, including speed and jump strength separately. Later Systemus may differentiate Magikas and Physical Points; the underlying account remains Tao.

## Identity and affinity

- Each person is born with an affinity determined by their Word. A person's Word and affinity can evolve over time.
- Ascension through Systemus boils down a soul and allows a much more drastic redefinition. Maramusa's Fusion ability can also produce drastic change.
- A natural ability must be compatible with its owner's Word and soul. Incompatible power must be supplied externally. For example, a Music user could use an Ice-charged artifact without developing natural Ice affinity.
- Word, affinity, ability, and allocation are related properties. Do not use a permanently fixed pairing of a Word and a single spell as the final identity system.

## Quantum Energy and Equivalent Exchange

- Quantum Energy, called Binary by Systemus, is the code of reality used to determine material forms.
- Equivalent Exchange is a capability of certain abilities. It breaks matter down into a stored value and uses that value to reconstruct materials, in an EMC-like system.
- This exchange normally uses Quantum Energy. Stored value must remain distinct from a soul's Tao reserve, preventing ordinary matter absorption from yielding excessive amounts of usable Tao.
- Ordinary Tao conversion and Equivalent Exchange require the appropriate capabilities. Do not grant all players an unrestricted matter-to-energy exchange.

## Enlightenment and Words

- Enlightenment normally occurs when a person fully understands their Word and its conceptual meanings, enabling its use.
- This leads into the Crown system and other forms of Word authority such as conceptual usage.
- A large Tao reserve alone does not establish enlightenment. The exact mechanical relationship between enlightenment, Nth Energy, and Crown manifestation remains to be specified.

## Proposed implementation order

1. Energy types and accounting. Implement separate Tao and Quantum Energy values. Represent an energy transfer's origin, recipient, amount, and reason. Restrict conversion to abilities whose rules allow it.
2. Soul state. Separate maximum Tao, current Tao, spiritual injury, and identity. Link health to maximum Tao and spiritual injury through a configurable scaling rule once its behavior is agreed.
3. Recovery sources. Model food, sunlight, and deliberate environmental absorption. Track ambient Tao per region using a sparse, persistent ledger. Bound transfer by available energy and the receiving soul's capacity. Reduce activity in depleted areas.
4. Safe cultivation. Distinguish recovery of existing capacity from gradual expansion of capacity. Over-saturation is a poisoning state with rapid loss of excess current Tao and slow adaptation of maximum Tao.
5. Word and affinity. Derive affinity and compatible natural abilities from a soul's evolving Word. Track external sources independently. Implement ascension and Fusion as explicit transformations later.
6. Enlightenment, Nth Energy and Crown. Establish the conditions for understanding a Word and manifesting its conceptual authority. Implement high-level authority only after the energy and soul rules are stable.

## Next decisions

- What determines native Tao in each creature and species, beyond its physical size or health?
- How should soul injury affect spiritual and physical health independently of current energy?
- What determines regional Tao density, sensitivity and natural replenishment? Which canonical anti-magic field name fits each phenomenon?
- How should the final attribute scale and Systemus conversion work? The V0.5 budgets and numbers are initial playtest choices.

## Prototype implications

V0.4 is a useful demonstration of tracing, allocation and externally supplied spells, but its fixed Word/affinity pairs, unrestricted timed recovery, passive growth and fixed capacity are provisional. V0.5 implements unified recovery sources, automatic kill absorption, a regional Tao reservoir, poisoning and optional physical attribute investment. World ecology, native mob souls, true spiritual injury, Quantum Energy and full Systemus remain future work. Development should proceed from these foundations before expanding spell catalogues.

## Anatomy, circuits and adaptation — V0.6

The recovered canonical circuit total is 200. Cerebrum (brain/mental) carries 50; Stomachus (torso/aura), Dextera (right arm/offensive), Sinistra (left arm/support), Pedes Dextera (right leg/mobility) and Pedes Sinistra (left leg/defensive) carry 30 each. Older notes mention six circuits per finger, 206 total in an earlier draft, and eventual Mana Zone or Soul Sanctum. Use 200 as the established layout; clarify the relationship between Mana Zone and Soul Sanctum when implementing mastery.

Each full pathway has a canonical tabletop technique: Cerebrum — Ethereal Mind; Dextera — Mindfield Overflow; Sinistra — Spellblade Surge; Pedes Dextera — Kinetic Casting; Pedes Sinistra — Aegis Core; Stomachus — Overaura Resonance. Full path mastery, Magik access gates, and the ultimate complete-circuit state still require a Minecraft-specific vocabulary and triggers. V0.6 activates circuits in blocks of five, applies small pathway-specific improvements to existing native spell effects and ambient intake, and displays mastery as planned. Neither affinities nor external power provenance are changed by allocation.

Allocate physical attributes individually, rather than making every player faster and higher-jumping with a single investment. The clickable anatomical interface supplies movement and jump choices in each leg, melee/mining/impact in each arm, armor and knockback resistance in the torso, and Tao sensitivity in the head. Bilateral physical attributes remain shared global values; circuits remain anatomically distinct. Health follows maximum Tao. The body, circuit paths and skill tree all pull from one temporary capacity-based point budget. Magikas and Physical Points are not yet separate stores.

Adaptation to repeated damaging exposure can grant earned resistances over long periods. Ordinary resistance progression stops at rank V (50% in the prototype); nullification is distinct from learned resistance and is normally granted by Systemus, evolutions or abilities. No ordinary exposure grants nullification in V0.6. Any exceptionally long natural path to immunity requires a deliberate future canon decision. Grant provenance and status-level immunity are to be refined as real evolutions and abilities are added. Tao over-saturation is not trainable as magic or poison resistance. See the V0.6 guide for the deliberately provisional thresholds and implementation boundaries.

## Monarch Magikas, physical development and techniques — design discussion

Author clarification (18 December 2026): Tao feeds Monarch Magikas, which produce Magika Workers. Workers may form magical circuits or embed and fuse into the body, reinforcing it in a manner comparable to physical training. Magika aptitude and workout aptitude can differ between people. Physical Points can be earned through workouts and other physical development, while Magikas can be cultivated through their own acquisition methods. Earlier canon also establishes natural Tao circulation and body tempering without dependence on Monarch Magikas/Systemus, notably among Titans.

Fighting styles and techniques take the place of Battlewills. They use Aura as their point system and are granted Force affinity. Force is versatile and particularly effective against structures. Techniques applied to weapons stack with the weapon's own characteristics. This specialized technique affinity is distinct from a person's natural Word affinity unless the author later specifies otherwise.

Earlier canon distinguishes Magikas (worker population, potency) from soul power and circuits (worker-built pathways). Workers can also transform into matter or energy to manifest abilities. The V0.6 shared capacity-derived allocation budget is temporary and should not be treated as the final Magika/Physical Point acquisition mechanism.

Proposed accounting (not yet confirmed): distinguish current and maximum Tao, worker population, circuit development, permanent physical development, and a current/max Aura balance if Aura is spendable. Debit Tao exactly once when workers are created; distinguish free workers from workers embedded in a circuit/body or spent manifesting effects. Physical training should reward genuine training activity and require appropriate recovery; it must not award a second copy of the same Tao or allow allocation refunds to regenerate energy. Technique damage should combine with weapon properties while being paid for by the wielder; avoid repeatedly stacking multiplicative bonuses.

Open decisions before implementing a new ledger: (1) whether Physical Points and Magika Points are permanent development or spendable balances, specifically whether Aura is a recoverable reserve derived from physical development; (2) whether Magika Workers permanently reside in circuits/body or can be recovered and reassigned; (3) whether the combined physical and magical investments form the displayed overall Tao/EP-equivalent potential within Systemus, and whether a particular conversion affects maximum Tao, current Tao, or only its refined output. Do not mistake the proposed accounting for finalized lore.

## Confirmed: two routes of cultivation, stamina and the return of Systemus

Author clarification (18 December 2026; supersedes the tentative Monarch accounting and the blanket spell/Word restriction in earlier notes):

- People can avoid Monarch Magikas or access Tao early. Native Tao uses natural Tao affinity and Word-derived ability directly. Tao itself does not have Magika circuits or structured spells. Native Tao development can obtain the same kinds of physical improvements as Physical Points, but magical development is fundamentally different.
- Structured Magika-based spells are not restricted to a person's affinity. A person's own affinity is more efficient; circuits and spell structure can supplement a different affinity using ambient Magikas alongside the caster's own Mana. Native Word powers remain subject to soul/Word alignment unless externally supplied. Externally powered items/abilities are not native acquisition.
- Permanent maximum Physical Points determine maximum recharge-able Stamina. Martial arts/techniques spend Stamina, in the same general manner that Magika-based spells spend Mana. Both values need HUD tracking. Aura/Force fighting styles should stack with the weapon's own effects.
- Workers bound into circuits or fused into the body are permanent until the Monarch dies or leaves. No normal respec or committed-point refund. Exceptional stat-changing abilities may be designed later. Natural physical conditioning is a distinct route.
- Monarch creation of Magikas consumes Tao fully: production reduces maximum as well as current Tao. Monarchs intentionally hinder Tao development among humans. Tao is roughly ten times more powerful on average than its refined counterpart; Word power can be vastly more powerful. Preserve energy provenance and do not treat worker creation as a recoverable Mana expenditure.

### Narrative timeline

The One accidentally oversaturated Adam and allowed him to roam free. Humanity received more Tao than intended, leading to Cain the Conqueror's first Titanomachy. Monarch Magikas and Systemus restrict premature Tao development. Abaddon travelled back to prevent the original event, creating the present primordial Chaos era. Humanity is comparatively weak, struggling to survive among dragons and Demonkind. Humans have nevertheless established a city, made agreements with dragons and Demonkind, and erected a tower to call upon The One. Their intended wish is for order, salvation, a new age, strength to defend themselves, and the means to repair the world they inhabit. The One will grant access to his game again: Systemus returns, including its opening tutorial.

### V0.7 implementation and unresolved balance

V0.7 implements a persistent dormant/returned world flag, optional player Monarch enrollment, starter briefing, native expression/tempering, distinct current/max Tao, free workers, permanent natural-versus-Monarch body development, circuits, Mana, Stamina and a preliminary Force technique. Systemus is an administrator-triggered story event, not an automatic login grant. The tiered aptitude rates, 10 worker units per permanently consumed Tao, minimum native expression threshold, 50-point rank costs, passive consumption safety floor, current-Tao Mana-refinement rate and ambient supplementation cost are prototype balance choices. The 200-circuit anatomical structure is retained. A full conceptual Word system, species-based aptitude, lore-accurate tutorial quests, eventual Systemus starting options and exact overall Aura/EP-equivalent score remain to be designed.

## V0.8 correction — forced attachment and scope discipline

Author clarification: after Systemus returns, ordinary souls cannot choose to remain outside it. Systemus imposes Monarch attachment. Certain Words prevent assignment; certain others grant a power to destroy the Monarch. A destroyed Monarch does not automatically reappear. Preserve native Tao routes for those exceptional souls and for the pre-return era. No ordinary accept/refuse step or general-purpose respec. Specific Word exceptions will be authored in the actual Word/ability registry, not randomly awarded or inferred from their English names.

V0.8 removes the optional accept command and the placeholder onboarding screen. It enforces the persistent world return flag on existing and newly encountered player souls and provides administrator-controlled STANDARD, BLOCKED, DESTROYABLE test policies, core progression reset, provisional identity reroll, soul inspection and direct Tao test setting. Keep the existing Tao/Mana/Stamina/body/circuit/resistance accounting. Core reset does not wipe other systems, inventory, already-paid external seals or world state. The current seven prototype Words and technical progression caps are not a final character registry. No race system, wish choices, character creation scene or ItemStudio editor was developed in this build.

## Deferred character creation canon and roadmap

Read this section when the core systems are ready, not as authorization to implement them now.

### White Room and The One

Recovered author description from September 2025: a person enters an all-white space, stands on an apparently infinitely deep water surface yet can reach through it; entry generates a ripple that travels outward everywhere. Opposite is a silhouette of a man. The new Minecraft tutorial should begin in this White Room with shallow-looking water flooring. The Aquilar ability's planet/water room was suggested as a visual and technical reference; implement Eternia's own original scene and geometry, with reference to third-party implementation only where genuinely licensed or authorized. Do not depend on the original Tensura addon or copy its assets/code wholesale.

### Identity first, then curated choices

The player receives a Word first, but the tutorial does not immediately reveal it. Starting abilities must relate to the assigned soul and Word. Options in the later tutorial are filtered by Word and affinity, plus racial physiology and the actual era's available species. A Fire Word should not receive incompatible native Ice powers or Ice-specialized race choices. An affinity-neutral race can remain eligible when its complete set of innate traits is compatible. Do not strip genuine racial intrinsics to fit an ineligible race. Magika *spells* using ambient supplementation are a separate rule and may express other affinities; this does not grant innate abilities or natural Tao affinity. Previously earned native abilities evolve within their lineage; transferable/granted external powers remain source-tracked.

The user proposed replacing the tabletop's three questions/challenge with three curated wishes: race, starting ability, and background (starting items or opportunities). A list-based Minecraft choice is preferable to an elaborate challenge for the first implementation. The exact number of choices, random weights, starting kits, reveal sequence and reroll semantics remain pending. These are future interface decisions, not a reason to change the soul model today.

### Races and soul development

- Humans are adaptable, have unlimited potential in canon, and find becoming a True Soul easier. This is distinct from the temporary technical cap in the prototype. They should not be permanently outclassed by higher-starting races.
- Innate racial abilities come from physiology, inherited body/soul patterns and lineages. Bird-based beastmen can fly; a human or ordinary dog cannot naturally fly. Dragonkin and half-dragons have appropriate inherited traits. Mutated humans/lineages include elves and dwarves; a vampire is a further mutation of an elf. Earlier Cain/Tytan lore connects dwarves and giants to mutant Tytan lineages; distinguish original lineage from later mutation routes before formalizing taxonomy.
- Races may have different starting total potential/EP-equivalent, aptitude, innate powers, evolution conditions and growth characteristics. Preserve ancestry rather than offering maxed/final evolutions as newborn choices. Previous Great Sage/Eternia Reality Engine restrictions excluded final-stage races, matched skill themes to races and preserved racial intrinsics separately; those constraints are useful reference, not a requirement to reuse Tensura presets or roll probabilities.
- True Soul grants access to one's Word and permits a spiritual form / intangibility. Prior lore from October 2026 states that only true souls get Words (a loose rule); Systemus/Titanus/Solstice have no Word because they are artificial authorities. Exact duplicate Words were excluded in that setting; conceptually related Words were allowed. Distinguish a hidden assigned/potential Word at creation from fully awakened conceptual Word authority, and confirm with the author how strict this distinction should be before coding. Crown/Word Enlightenment, True Soul and spiritual form require their own fundamental mechanics.
- Earlier tabletop race roller: Human 1–40, Beastman 41–70, Primordial 71–95, Other/DM 96–100; older Minecraft pools and unique-skill odds served different erased-era gameplay. Do not transplant any of these numbers as current canon automatically.
- Primordial/Chaos history: humans organize civilizations, dragons dominate the surface, and Spiritkind occupy beneath the surface. The past eras and alternate timelines must not silently inject unavailable races or factions. Determine species availability by actual origin/mutation, timeline and world event.

### ItemStudio as a shared creation capability

Recovered historic ItemStudio design (1.0–1.2 series): names, lore, enchantments, item components/NBT, standard and Curios modifiers, custom visuals/models, ownership and soulbinding, physical workshop copies instead of stored templates, and editable triggers On Hit, On Use, When Hurt and While Equipped. Effect configuration included ID, duration, amplifier, chance, cooldown, target, searchable effect picker. Older Tensura/Nightmare special weapon attribute edits had compatibility limitations. Prior admin hardening called for OP level 2 + Creative access, server-side packet validation, logging, preventing Survival slot exploits and separating the God Coin/Glory system. Old implementation claims are references, not current compatibility verification.

Future consolidation: one server-authoritative item creation/edit transaction model, with permission/capability policy, energy/source provenance, recipe and ability-defined limits. The administrator's privileged creation skill can exceed ordinary progression limits where Minecraft's underlying attribute/serialization constraints permit; lesser crafting abilities reuse only their permitted fields and caps, e.g. rune level caps, restricted modifier ranges, specific items or materials. No unrestricted player command trigger or arbitrary NBT editor. No duplicated editors per tier. No editor is implemented in V0.8; define item/weapon stat and capability systems first. The exact lore name and permission tiers await the author's decision.

### Foundation development order after V0.8

1. Stabilize soul identity and distinctions between potential, current energy, spiritual health/injury, Monarch attachment, natural body development, worker accounting and mana/stamina usage.
2. Make affinity and ability registries data-driven: source/provenance, native compatibility, externally supplied powers, lifecycle, conditions, operation costs, resistance interaction and safe server-authoritative grant/revoke.
3. Define physiology and racial/inherited traits, lineage mutations, growth and native/True Soul/Awakening lifecycle. Avoid installing character choices before these rules exist.
4. Add spell/runic and martial ability families and common item capabilities, then carefully bounded crafting/creation privileges and operator item editor.
5. Build White Room, latent Word assignment and curated three-wish tutorial only after the preceding systems supply real choices. Preserve admin test tools separately from player-facing lore progression.

## V0.9 Word registry and conceptual boundaries

Recovered user-authored October 2026 Word registry contains 41 exact names and historical assignments across different incarnations/timelines. Examples: CREATE — The One (divine Adam, distinct from human Adam — OVERCOME); BREAK — Origin Ketsu/usual Ketsus; SHATTER — Cain Ketsu; FREEDOM — Fatebreaker Ketsu; BURN — Orpheus; IGNITE — Sol/Helios; FIRE — Prometheus; TRANSFER — Mahō; ACTUALIZE — Jinrui; INVERSE — Abaddon; CHRONATE — Julius Chronos; DEVOUR — Noxys; REMEMBER — Systera; FUSE — Maramusa Masamune; REPLICATE — Merlin; POWER — Arthur Morgan; CONFUSE — Alfred Morgan; LIMITLESS — Terron. The complete recovered list (including distinctions between direct confirmations and historical-list assignments), 60 candidate verbs and all V0.9 ability descriptors are in Eternia_Word_Catalog.md. Proposed meanings in that catalog are not canon until reviewed.

Nth Words follow collective conceptual understanding: BURN is destruction through burning, not arbitrary transformation or creation. Related Words can overlap yet differ in their allowed operations. Every soul originally derived from CREATE but independent souls form distinctive Words based on mind, body, and spirituality. Exact simultaneous duplicate Nth Words are normally excluded in the same timeline; unusual incarnation/multiverse exceptions are deliberate lore events. The current seven legacy test identities may still duplicate and are not the real ownership or character-generation system.

The runtime now supports stable Word records and explicit ability compatibility metadata, separated from structured spell affinity, Force techniques and disabled conceptual authority records. 108 records are packaged, but only seven prototype records roll. A hidden Word, True Soul and Enlightened stage are independently represented for test purposes; latent Word is concealed from normal player screens. These are not actual spiritual-form or Crown powers. No specific canonical Monarch exceptions are assigned yet: define them explicitly, not by semantic guess. Future grants must track the source of each power.

Older tabletop Nth rules used grammatical costs (verbs, nouns, modifiers, prepositions, and the owner's own Word), Tao condensation (conflicting 1000:1 and 250:1 rules from different historical versions), and unrecoverable Nth spending. The later October 2026 description treats Nth as a finite stockpile, impossible to convert back to Tao, with Crown appearance indicating stored Nth and awakening based on Nth accumulation. Confirm exact present rules before implementing; V0.9 deliberately does not add the Nth energy system or conceptual execution. Word evolution, Crown, race, uniqueness ownership records and the character creator are future layers.

## Standalone engine contract (18 December 2026)

Author direction: build the new Eternia pack around one self-contained mod, with no Tensura runtime dependency or reliance on its progression. Use the appealing *types* of abilities as creative inspiration, implement original Eternia mechanics with independently adjustable behavior, and enforce resource, Word, affinity and source constraints. The mod must remain installable with only Minecraft and its chosen loader. Optional integrations are not allowed to own core progression, require another mod to initialize, or block normal gameplay when absent. Test new versions with only Eternia installed before adding content/QoL mods to the pack.

V0.9 standalone audit: inspected the built JAR metadata (one mod entry, required dependencies only Minecraft 1.21.1 and NeoForge [21.1.268,21.2), Java 21 target). Audited packaged class dependencies and JSON resource namespaces: no direct Tensura, ManasCore, Iron's Spells, Apotheosis, Curios, or GeckoLib linkage or required external recipe/item resources. The inherited dungeon module still has optional reflective Tensura EP and Apotheosis world-tier inspection hooks, guarded by ModList checks; these are not mandatory. Absent Tensura, dungeon creatures use the core's prototype health-based Tao kill reward (not imported EP), until we implement individual native mob-soul ledgers. Remove or replace old progression hooks as those systems become native; never assume an external mod is present.

V0.9 tests rerun with no gameplay-mod JARs on the test classpath: all existing Java assertions passed (Word/affinity registry, energy, Monarch policy, independent allocation, circuit/resistance limits, ambient reservoirs, rune/minigame rules). Static verification is not a complete Minecraft launch: local compile libraries are NeoForge 21.1.209 and mapped 1.21.1; the distribution target remains 21.1.268, and a matching full NeoForge runtime was not available for an in-game or dedicated-server smoke test. Validate a fresh 21.1.268 profile with only Eternia_V0.9.jar and a new world; open J character menu, check /eternia status, obtain Tao from killing a mob, save/reload, test native expression and optional Systemus return (operator), test a dungeon and run on a dedicated server with matching client JARs. Do not claim launch-tested until those tests actually pass.

Scope: standalone does not mean the consolidated mod already contains every legacy Eternia module or all desired abilities. V0.9 includes the native Tao/Monarch/physical/resistance/rune systems, artisans/crystal mechanics, inherited dungeons, Glory, and prototype Word registry. Dragonkind, Sacred Relics, social/Dap mechanics, full race/character creation, comprehensive ability catalog and conceptual Nth authorities still require integration or original implementation. Plan the reusable native ability engine next, with individual permission, resource, mastery, targeting, range/cooldown and configurable balance definitions; no imported Tensura EP/evolution dependencies.

## V0.10 platform decision — approved 18 December 2026

The new Eternia standalone mod and future new-world modpack target Minecraft Java 26.3, NeoForge 26.3.0.119, Java 25. Preserve V0.9 as the 1.21.1 fallback; do not mix JARs across versions or assume old worlds and addons migrate. Staying on NeoForge preserves the existing event, registry and networking architecture while moving to a newer Minecraft runtime. The project is one JAR and does not depend on Tensura or any third-party gameplay mod. Keep the long-term reality engine systems separate internally, rather than copying another mod's scaling or skill assets.

V0.10 is a platform port, not a gameplay expansion. Rebuilt 89 Java sources against exact 26.3 patched game and loader API (including recovered sources for the formerly binary-only Glory, dungeons and menu modules); migrated registries, NBT and SavedData, networking, input/extract-render APIs, item components/models, custom recipes, advancement components, worldgen and dimension definitions. The 108 Word records and 22 ability descriptors are retained; Java regression assertions pass. Updated coin cooldown frame mapping and SDL cursor handling are compile-verified, not visually verified. No race creation, Crown/conceptual system, new ability engine or legacy Dragonkind/Sacred Relics/Dap consolidation added in this release.

Verified production dedicated-server boot with exactly Eternia, Minecraft and NeoForge in a fresh sandbox world: all five dimensions loaded, 1,875 advancements, startup Done (4.418s), chunk saves. This is not a full client/multiplayer gameplay test. Mojang service resolution and native Netty logging emitted nonfatal sandbox warnings. The standard Gradle wrapper is included but full Gradle build resolution was unavailable locally; the delivered artifact was compiled directly against the official patched Minecraft distribution and exact NeoForge libraries. Next: fresh isolated graphical-client playtest of J GUI, Tao, Monarch, affinity, runes, crafting and dungeon/Glory flow before further expansions. No old 1.21.1 world conversion attempted.


---

# Appendix B — Current Word and ability catalog (complete source reference)

# Eternia — Word & ability catalog (V0.9)

**Design working reference, not a completed ability encyclopedia.** This catalog is generated from the actual packaged registry. 108 Word records, 22 ability descriptors. Only the seven explicitly marked prototypes are assigned to test characters. Historical/named Words and candidate verbs are not in the normal roll pool. No new conceptual abilities, racial choices or character creation are implemented.

## Foundation

- A soul fragment originates from The One; its independent identity develops a distinctive Word. The power must follow collectively understood meaning, not any clever reinterpretation a player invents. E.g. BURN concerns destruction through burning, not arbitrary transformation.
- Normally no simultaneous identical Nth Word holders in the same timeline; conceptually related Words are legitimate. Previous multiverse/incarnation cases and the old seven-Word prototype are not the final ownership model. Uniqueness across real characters is still pending; don't claim it is enforced by the test pool.
- Hidden assigned Word is distinct from natural affinity, awakened Word access, and Enlightenment. True Soul/spirit form, Crown and Nth Energy are not implemented by the three test flags. They are future systems, not free powers at character creation.
- A Word's intended affinity and ability list need explicit approval. Matching English names, a semantic group or an owner name is not sufficient to infer a power, Monarch exception or gameplay effect.
- Structured Magika spells can operate outside a native affinity using ambient Magikas. Fighting techniques use Stamina and Force. Gifted or charged external items retain their existing source ledger. Native affinity effects spend Tao; eventual Nth conceptual authority uses Nth Energy.

## Recovered historical registry (41 exact Words)

The owner column reproduces the user's recovered October 15/29 2026 lists, with direct individual confirmations noted in the status field. Some assignments apply to specific incarnations or timelines. The definition column is deliberately conservative: recorded canon where established, otherwise a review-bound ordinary-language interpretation, not an approved ability. The One's divine name Adam is distinct from human Adam (OVERCOME). Exact gameplay scope, limits, costs and affinities must be authored. All 41 are unrollable in V0.9.

| Word | Historical owner | Record status | Meaning / review boundary |
| --- | --- | --- | --- |
| CREATE | The One (divine name Adam); distinct from human Adam | confirmed | Creation; I create ___. The One’s complete authority is not an ordinary player skill. |
| ERASE | Darkness | historical | Removal or deletion; distinguish destruction from deletion of existence. |
| REVISE | Retconatron | confirmed | Revision is the confirmed Word; exact gameplay scope is not established. |
| OVERCOME | Adam (human) | confirmed | Surmount an obstacle; not blanket immunity or guaranteed victory. |
| NURTURE | Eve | confirmed | Support growth or development. |
| SIMULATE | Enos | historical | Represent or model an existing phenomenon; not automatic creation. |
| FLOURISH | Elizabeth | historical | Thrive or develop successfully. |
| SPACE | Apotheosis | historical | Spatial relations and volume. |
| MOMENT | Chronos | historical | A bounded instant or interval. |
| DISCERN | Lilith | historical | Recognize distinctions or observe truth. |
| DESTROY | Original Cain | confirmed | Ruin or end the integrity of a target. |
| UNDERSTAND | Abel | historical | Comprehend meaning or mechanism. |
| HOLD | Atlas | historical | Retain or restrain. |
| ANCHOR | Mathias | historical | Fix something relative to a reference. |
| PERSEVERE | Perseus | historical | Continue despite adversity. |
| DEFY | Theseus | confirmed | Resist an imposed command or limitation. |
| BREAK | Origin Ketsu / usual Ketsu incarnations | confirmed | BREAK is confirmed. Precise conceptual operations, limits and costs require approval. |
| SHATTER | Cain Ketsu | historical | Break into fragments; do not assume Monarch destruction. |
| FREEDOM | Fatebreaker Ketsu | confirmed | Absence of restraint or confinement. |
| IGNITE | Sol / Helios | confirmed | Confirmed to generate fire; distinguish generating fire from manipulating existing fire. |
| FIRE | Prometheus | confirmed | Prometheus controls existing fire and maintains the Sun; distinguish this from Sol/Helios generating fire through IGNITE. |
| COMBUST | Solaris Prometheus | historical | Undergo burning; distinguish ignition from sustained burning. |
| SCORCH | Solaron | historical | Damage or mark by heat. |
| BURN | Orpheus | confirmed | Destruction through burning, as collectively understood; not transformation or creation. |
| ENLIGHTEN | Arthur Pendragon | confirmed | Provide understanding or illumination; conceptual and visual readings differ. |
| ILLUMINATE | Raphael Pendragon | historical | Make something visible or clear. |
| OBSCURE | Uriel Pendragon | confirmed | Hide or render unclear. |
| POWER | Arthur Morgan | confirmed | Confirmed Word assignment; exact interpretation requires definition. |
| CONFUSE | Alfred Morgan | confirmed | Confirmed Word assignment; implementation scope requires definition. |
| REPLICATE | Merlin | confirmed | Confirmed Word assignment; scope, cost and limits require definition. |
| TRANSFER | Mahō | confirmed | Move a defined property or resource between holders. |
| ACTUALIZE | Jinrui | historical | Make a possibility actual; scope unconfirmed. |
| REVERSE | Baba Yaga | historical | Change direction or order; do not equate with time travel. |
| INVERSE | Abaddon | confirmed | Reverse relation or operation; distinguish from REVERSE. |
| CHRONATE | Julius Chronos | confirmed | Julius’s self-made Word; definition and operations require original author clarification. |
| FUSE | Maramusa Masamune | confirmed | Fusion is confirmed; preserves the distinct implications of fusion rather than unrestricted copying. |
| DEVOUR | Noxys | confirmed | Confirmed Word assignment; mechanical consumption limits remain to be authored. |
| CONSUME | Noxym | historical | Use up or ingest a resource; distinguish DEVOUR. |
| REMEMBER | Systera | confirmed | Confirmed Word assignment; what can be remembered and acted on requires definition. |
| LIMITLESS | Terron | confirmed | Confirmed Word assignment; do not infer infinite gameplay stats from the word alone. |
| OPEN | Unnamed former player | historical | Make an entrance, passage or access available. |


## Candidate ordinary verbs (60)

These are proposals to make the authoring task manageable, grouped by semantic domain. They do not grant a native affinity, Word, or ability until the author approves them. Similar words should overlap where their meanings genuinely overlap, while preserving specific implications and restrictions.

| Candidate | Domain | Working meaning |
| --- | --- | --- |
| ADAPT | adaptation | Change in response to a specific environment or exposure. |
| COOL | cold | Reduce heat; account for displaced energy. |
| FREEZE | cold | Freeze a substance or cool within an authored domain; no automatic time stop. |
| HIDE | concealment | Reduce visibility or detection. |
| CONNECT | connection | Establish a defined connection. |
| ABSORB | consumption | Take in available energy or matter within capacity. |
| FORGE | craft | Shape or make equipment from paid inputs. |
| REPAIR | craft | Restore a damaged item within its material constraints. |
| WEAKEN | debuff | Reduce a specified strength or resistance. |
| FORTIFY | defense | Strengthen existing structure or defense. |
| GUARD | defense | Maintain protection against a defined threat. |
| PROTECT | defense | Shield or preserve a target from harm. |
| WARD | defense | Establish a bounded protective effect. |
| CORRODE | destruction | Gradually degrade susceptible matter. |
| GROW | development | Develop an existing organism or structure. |
| TEMPER | development | Improve resilience by controlled treatment. |
| GATHER | distribution | Concentrate available entities or material. |
| SPREAD | distribution | Extend an existing influence or material over an area. |
| EMIT | emission | Release energy or material from a supplied source. |
| ENDURE | endurance | Withstand a continuing condition. |
| CONDENSE | energy | Concentrate existing material or energy. |
| DISPERSE | energy | Spread or dissipate an existing concentration. |
| IMBUE | enhancement | Place sourced energy into an eligible object. |
| LIFT | force | Move a target upward against a load. |
| PULL | force | Apply force toward an origin. |
| PUSH | force | Apply force away from an origin. |
| CARVE | formation | Remove material to produce a shape. |
| MOLD | formation | Shape susceptible material. |
| SHAPE | formation | Alter the form of existing matter or energy. |
| WEAVE | formation | Join strands or patterns into a structure. |
| RELEASE | freedom | End a restraint or stored state; not unrestricted creation. |
| HEAT | heat | Increase thermal energy from a supplied source. |
| THAW | heat | Reverse ordinary freezing. |
| MARK | information | Attach a detectable sign or identifier. |
| TRACK | information | Follow a marked or detectable target. |
| TRANSLATE | language | Convert between understood representations. |
| FORGET | memory | Remove or suppress defined memory; use explicit constraints. |
| GUIDE | motion | Direct a trajectory or behavior without automatic domination. |
| HASTEN | motion | Increase the rate of a defined activity. |
| SLOW | motion | Reduce movement or rate; not remove time. |
| DISRUPT | opposition | Interfere with an existing process. |
| LISTEN | perception | Attend to sound or communicated signals. |
| REVEAL | perception | Expose information already present. |
| SENSE | perception | Detect a defined class of phenomena. |
| TRACE | perception | Follow a detectable trail or pattern. |
| REFLECT | reflection | Redirect a specified incoming influence. |
| COPY | replication | Reproduce a specified pattern; do not duplicate unique soul authority. |
| HEAL | restoration | Repair damage to a living target; distinguish restoration from resurrection. |
| MEND | restoration | Repair an existing break or tear, not create missing matter without a source. |
| PURIFY | restoration | Remove defined impurities or contaminants. |
| RESTORE | restoration | Return an eligible target to an established condition. |
| BIND | restraint | Constrain or join within defined conditions. |
| SEAL | restraint | Close or confine a target or opening. |
| SHRINK | scale | Reduce size within a defined domain. |
| SEVER | separation | Separate an existing connection; what qualifies is limited. |
| SPLIT | separation | Divide an eligible target; not divide indivisible authority. |
| ECHO | sound | Repeat a received sound or pattern. |
| RESONATE | sound | Reinforce vibration at a matching frequency. |
| SILENCE | sound | Suppress sound in an authored scope. |
| STABILIZE | stability | Reduce instability in an existing system. |


## Existing test Words (7)

These names are provisional legacy identities used to exercise the core without a real Word selection system. They are not commitments to the final canon.

| ID | Word | Native affinity | Explicit primary ability |
| --- | --- | --- | --- |
| 0 | KINDLE | Fire | native_ember |
| 1 | BREATH | Water | native_tide |
| 2 | SHELTER | Earth | native_stone |
| 3 | MOTION | Air | native_gale |
| 4 | REVELATION | Light | native_lamp |
| 5 | STILLNESS | Ice | native_frost |
| 6 | MUSIC | Sound | native_chord |


## Ability descriptors (22)

Native and Magika expressions may share an underlying effect implementation, but they have separate policies and fuel. Enabled means the existing prototype handler can execute subject to all its existing conditions, not that the ability is granted to everyone. The six Nth authority descriptors are disabled placeholders with no executable handler. Word-stage flags do not activate them.

| Ability ID | Scope | Affinity | Fuel | Minimum test stage | Enabled |
| --- | --- | --- | --- | --- | --- |
| native_ember | NATIVE_AFFINITY | Fire | TAO | LATENT | Yes |
| spell_ember | MAGIKA_SPELL | Fire | MANA | LATENT | Yes |
| native_tide | NATIVE_AFFINITY | Water | TAO | LATENT | Yes |
| spell_tide | MAGIKA_SPELL | Water | MANA | LATENT | Yes |
| native_stone | NATIVE_AFFINITY | Earth | TAO | LATENT | Yes |
| spell_stone | MAGIKA_SPELL | Earth | MANA | LATENT | Yes |
| native_gale | NATIVE_AFFINITY | Air | TAO | LATENT | Yes |
| spell_gale | MAGIKA_SPELL | Air | MANA | LATENT | Yes |
| native_lamp | NATIVE_AFFINITY | Light | TAO | LATENT | Yes |
| spell_lamp | MAGIKA_SPELL | Light | MANA | LATENT | Yes |
| native_frost | NATIVE_AFFINITY | Ice | TAO | LATENT | Yes |
| spell_frost | MAGIKA_SPELL | Ice | MANA | LATENT | Yes |
| native_chord | NATIVE_AFFINITY | Sound | TAO | LATENT | Yes |
| spell_chord | MAGIKA_SPELL | Sound | MANA | LATENT | Yes |
| technique_stride | TECHNIQUE | Force | STAMINA | LATENT | Yes |
| technique_impact | TECHNIQUE | Force | STAMINA | LATENT | Yes |
| authority_create | WORD_AUTHORITY | Unknown | NTH | ENLIGHTENED | No |
| authority_break | WORD_AUTHORITY | Unknown | NTH | ENLIGHTENED | No |
| authority_burn | WORD_AUTHORITY | Unknown | NTH | ENLIGHTENED | No |
| authority_devour | WORD_AUTHORITY | Unknown | NTH | ENLIGHTENED | No |
| authority_fuse | WORD_AUTHORITY | Unknown | NTH | ENLIGHTENED | No |
| authority_replicate | WORD_AUTHORITY | Unknown | NTH | ENLIGHTENED | No |


## How to author future entries

Define the conceptual meaning in plain language first, including common meanings and excluded interpretations. Then approve each specific operation (what changes, what can be targeted, what is explicitly prohibited), natural affinity or affinities, eligible ability descriptors, costs and source/provenance, progression conditions, resistance/priority interactions, and any exception to normal Monarch attachment. An affinity alone must never grant an arbitrary unrelated Word power.

Example of related but different Words (not a final gameplay balance): IGNITE starts fire, FIRE refers to the phenomenon (Prometheus controls existing fire), BURN destroys by burning, SCORCH damages or marks by heat, and COMBUST concerns burning. One underlying flame handler can support several authored abilities, but their authority and allowed operations differ.

Prior tabletop Nth system: Word grammar included verbs, nouns, modifiers and prepositions; older rates were 1000 Tao per Nth at one point and 250 Tao per Nth in later notes, with costs depending on grammatical form, application, and mastery. The October 2026 discussion described Nth as finite, irreversibly spent and replenished through Tao condensation, Crown appearance reflecting stored Nth, and Crown awakening dependent on Nth accumulation. Exact current Minecraft conversion and Crown thresholds remain unresolved; V0.9 intentionally does not implement Nth mechanics or assign costs by grammar.

## Registry implementation

Packaged JSON files: `core/src/main/resources/eternia/registry/words.json` and `abilities.json` in the project. Add entries with stable integer IDs and unique uppercase keys, explicit native ability links and approved status. The Java registry validates duplicate IDs/keys, unapproved roll pool entries, compatible affinity links, fuel/scope consistency and executable effect references. New catalog entries using an existing effect can be added without rewriting Java, then rebuild the JAR on both sides. This is bundled-data loading, not live server datapack reload. New effect types, actual grant/ownership rules and authority operations still require implementation. Numeric costs and cooldowns of active prototype effects remain in their existing Java handlers.

The admin commands `/eternia admin words`, `/eternia admin wordinfo <WORD>`, and `/eternia admin wordstage <player> latent|true_soul|enlightened` allow testing without character creation. `/eternia admin inspect <player>` discloses identity to administrators. Ordinary character screens hide a latent Word; native affinity is still displayed. Test stage is not proof of actual True Soul or Enlightenment.


---

# Appendix C — Current V0.10 guide (complete source reference)

# Eternia V0.10 — Minecraft 26.3 standalone foundation

## Installation

- Minecraft Java Edition **26.3** (stable).
- NeoForge **26.3.0.119**.
- **Java 25**, not Java 21.
- Only Eternia_V0.10.jar in mods/ for the initial test; do not install any V0.9 or older Eternia JARs alongside it.
- Install exactly the same version on client and dedicated server. Start a completely new world. Existing 1.21.1 worlds and third-party addon JARs have not been migrated or audited for cross-version use.

## Scope

This is a platform migration, not a new gameplay release. V0.9's Tao, Monarch, native expression, Magika/mana, physical/stamina, permanent allocation, affinity/Word registry, resistance, runes, artisans, dungeons, Glory and core admin systems remain in the package. The 108 Word records and 22 ability descriptors are unchanged. No Tensura, Iron's Spells, Curios, GeckoLib or other gameplay mod is required. Inherited optional reflective addon detection is still guarded. The planned dragonkind, sacred relics, Dap and original RPG ability engine integrations are not yet included.

## Port details

- All recovered Java modules (including the previously binary-only inherited dungeons, Glory, menu module) rebuilt as source against patched Minecraft 26.3, exact NeoForge 26.3.0.119, Java 25.
- Migrated identifier, NBT, SavedData, registry, networking, permissions, entity, client GUI/input and rendering APIs.
- Migrated block and item registration, custom model data, item definitions, rune/crystal recipes, advancement icon components, loot/worldgen and dungeon dimension resource formats. The coin frame animation now uses Minecraft's cooldown model property (visual timing may differ). Mining cursor uses SDL.
- Java assertion suite passed without other gameplay mods; all 89 source files compile. Source includes the Gradle wrapper and pins ModDevGradle 2.0.150/Java 25. The delivered JAR was built directly from Java sources against the official patched Minecraft JAR and exact NeoForge libraries; the full Gradle workflow was not verified in this environment.

## First player smoke test

1. Open a fresh world. Press J, inspect Anatomy, Skill Tree, Resistances and Stats. Verify the custom Tao/Stamina display and that the Word is concealed.
2. Run /eternia status; gain Tao normally, then test allocation and save/reload. In creative, use the existing /eternia admin inspect and /eternia admin tao commands. Test a character reset/reroll on a disposable player.
3. Confirm Systemus starts dormant; use /eternia systemus return as operator and verify automatic Monarch attachment; check conversion, stamina, spell and rune behavior.
4. Test gem mining, cutting, a gem-tier key recipe, dungeon entry/return, and Glory coin flipping.
5. Check the custom title screen, HUD, models and cursor at several GUI scales; client visuals and join-time networking need actual client testing. Report any crash log and steps.

For the detailed existing mechanics and commands, consult the V0.9 guide included within the project as V0.9_Mechanics.md. The administrative progression tools remain test utilities, not a complete character creator. The Word-first tutorial, racial physiology and conceptual power systems are still future layers.

## Verified dedicated-server startup

An isolated production NeoForge 26.3.0.119 dedicated server, running Java 25 with only Eternia V0.10 in mods/, discovered exactly Eternia, Minecraft and NeoForge. After migrating dimension, feature and recipe formats, it loaded 1,875 advancements, created a fresh normal world, initialized all five dimensions (Overworld, Nether, End, Dungeon, Labyrinth), completed startup ("Done (4.418s)!") and saved chunks. No gameplay-mod dependency was needed. The sandbox could not reach Mojang's services and emitted a non-fatal native Netty/logging warning on Linux; these did not prevent startup. No graphical client, authenticated multiplayer join, player-interaction playthrough, packet roundtrip, or rendering verification was performed. This is a standalone-server smoke-tested development build, not a production-ready server pack.


---

# Appendix D — Retained V0.9 mechanics (historical platform; updated by V0.10)

# Eternia V0.9 — Word & ability registry

Minecraft 1.21.1 · NeoForge 21.1.268 · Java 21. Install the same JAR on client and server. A fresh test world is recommended because V0.6's shared, refundable prototype allocation has been replaced. No Tensura dependency.

## What's new in V0.9

- Stable numeric and string Word identifiers loaded from packaged JSON, rather than a seven-member Java enum. 108 records: the recovered 41 historical named Words, 60 proposed ordinary verbs, seven legacy test identities. The latter alone are in the prototype random pool.
- 22 ability descriptors: seven elemental native expressions, seven structured Magika spells, two physical techniques and six disabled Nth authority records. Native eligibility is an explicit link, not a spelling or semantic-tag guess. Structured spells use their separate Mana and ambient-Magika logic.
- Word identity is now hidden from normal player status/anatomy/skill screens while latent; the affinity remains visible. The client receives an affinity code, not the actual hidden Word ID. In this seven-Word test pool a player can still infer identity from the one-to-one affinity mapping, so this is not final character-generation secrecy.
- Independent LATENT, TRUE_SOUL, ENLIGHTENED stage flags; permission-level-2 testing only. No actual True Soul/spirit morph, Word enlightenment, Crown, Nth-energy use or conceptual power was implemented. Existing native elemental expressions are not conceptual authority.
- The registry includes a future Monarch-policy field. Every current record defaults to STANDARD; special Words remain unassigned until the author defines the exceptions. V0.8 admin overrides still work and take precedence.
- Unknown saved keys are retained without silently rerolling a soul. Invalid/unknown ability links and invalid duplicate keys cause validation errors rather than silently granting mismatched powers.

### New admin commands (permission level 2)

| Command | Result |
|---|---|
| /eternia admin words | Catalog counts |
| /eternia admin wordinfo <WORD> | Owner, status, definition/review boundary, affinity, linked abilities |
| /eternia admin wordstage <player> latent | Hide Word again for testing |
| /eternia admin wordstage <player> true_soul | Test reveal/access stage; reopen J menu |
| /eternia admin wordstage <player> enlightened | Test higher flag, no conceptual power granted |

See Eternia_Word_Catalog.md for the human-readable authoring backlog. Registry data lives in the project under src/main/resources/eternia/registry/. Editing these packaged files requires a rebuild and matching client/server mod. Exact ownership uniqueness, new Word/affinity selection, actual Word authority, new effects, data-driven costs, and live datapack reload are not yet implemented. The seven legacy prototype identities may still duplicate. No character creation, races or ItemStudio has been added.

## The return of Systemus

Worlds start with Systemus dormant. This is persistent across restarts. On return, Monarchs attach automatically to ordinary souls, including existing online players and subsequent logins. No acceptance button or tutorial runs in this build; the eventual Word-first character creator is explicitly postponed.

- /eternia systemus return — activate Systemus globally and announce The One's answer.
- /eternia systemus shatter — destroy your Monarch only when the soul's authoritative rule is DESTROYABLE. Ordinary players cannot choose this rule.
- /eternia systemus sever <player> — operator-only test for loss of a Monarch. Destruction persists, prevents automatic reattachment, and is not a respec.

The full tower event, prayer, cinematic, Word reveal, character awakening, race selection, and actual White Room tutorial are not implemented. The V0.7 voluntary acceptance command and temporary briefing were removed. Use the return command at the appropriate point of the server story. It is not invoked automatically by a tower.

### Administrator core utilities (OP level 2)

All player targets are currently online players. Console operators may use these commands. The literal `confirm` is required for resets, rerolls, and Monarch policy changes.

| Command | Result |
|---|---|
| /eternia admin inspect <player> | Read core Word, test stage, affinity, aptitude, Systemus and Monarch status, Tao, Mana, Stamina, workers, PP, circuits. |
| /eternia admin tao <player> <maximum> <current> | Set current and maximum Tao separately for controlled testing; permits intentional over-saturation. |
| /eternia admin reset <player> progression confirm | Clear core cultivation, learned resistance/nullification, spell counters, cooldowns and progression; retain Word, aptitude and Monarch exception/destruction status. |
| /eternia admin reset <player> character confirm | Reset core identity and progression; force a different provisional Word and aptitude; clear test exception; apply forced attachment if active. |
| /eternia admin reroll <player> confirm | Alias of the core character reset. Future race/ability/background selection is not present yet. |
| /eternia admin monarch <player> blocked confirm | Simulate a Word that prevents attachment; removes any attached Monarch and its bound development. |
| /eternia admin monarch <player> destroyable confirm | Simulate a Word/ability that permits shattering. Player may then use /eternia systemus shatter. |
| /eternia admin monarch <player> standard confirm | Restore the default rule and clear destruction status; force attachment if Systemus is active. |

Exception rules are admin-only placeholders for the future Word/ability registry, not randomly assigned traits or player-created character choices. Both kinds of reset initialize Tao to the prototype 200, clear the core journal, invalidate unfinished core crafting/meditation/rune sessions, and refresh the physical modifiers and synced reserves. Previously made charged items/seals, vanilla inventory, XP-independent external progression (including Glory), achievements, worlds and temporary status effects are not deleted. Do not use a progression reset as a universal modpack/playerdata wipe.

## Energy accounting

All values are managed on the server. Tao capacity, spendable Tao, natural physical development, fused physical development, free worker population, invested circuit/skill ranks, Mana, and Stamina are distinct. Physical skills and body ranks use permanent PP earned through activity or Monarch fusion. Mana and Stamina are rechargeable, not progression currencies.

### Native Tao

- Starts without a Monarch, with no Mana or circuits. J opens the character menu. Physical ranks and native expression mastery can develop without Systemus.
- /eternia absorb, meditation gems, kills, food and sunlight continue to support Tao's existing cycle.
- /eternia temper: requires 300 maximum Tao, spends 10 current Tao, adds natural body development, 30s cooldown. This provides an independent native Tao body-development route.
- /eternia express: after 300 maximum Tao, manifest the innate affinity directly from Tao; uses the existing elemental prototype effect as an expression, not a spellbook. It costs roughly one-tenth as much numeric Tao as the equivalent spell costs Mana. Native Word authority/enlightenment is not implemented yet.
- Native casters cannot write runes or cast grimoires; existing externally sealed scrolls or equipped runes can still supply outside power.
- Maximum Tao still determines soul-derived health. Below the former 200 Tao baseline, this bonus is negative, so Monarch conversion also reduces spiritual/physical health as previously defined.

### Monarch route

- /eternia cultivate <Tao>: consume that amount of both maximum and current Tao, producing 10 free workers per Tao. Must leave at least one maximum Tao and have the required current balance. Mana is not created automatically in the same transaction.
- /eternia fuse <workers>: permanently transform free workers into fused Physical Points, one per worker. Free workers cease contributing to personal Mana capacity when bound or fused.
- Monarchs also metabolize one Tao periodically while maximum Tao exceeds a provisional safety floor of 50.
- Existing free workers refine 1 current Tao into up to 10 Mana every 3–8 seconds when personal Mana is below its capacity. Only current Tao is used for this operational recharge. A new worker is not created by mana recharge.
- Mana maximum equals free worker population. A player who binds all their workers must cultivate more to have castable Mana.
- Circuit development: 50 workers permanently establish each five-circuit block (200 circuits remain the anatomical maximum). Magical skill ranks also cost 50 workers. These are provisional playtest costs, not canon conversion ratios.
- Magical affinity is an efficiency preference, not a spell prohibition: ordinary spells may use any of the seven existing formula affinities. Casts outside the native affinity require personal Mana plus ambient Magikas equal to approximately 25% of the spell cost. The ambient pool is separate from Tao, starts at 160 per 4×4 chunk area when Systemus returns, and regenerates one per ten seconds. Depleted ambient Magikas prevent off-affinity spells. Innate-affinity casting can still use personal Mana.
- Magic ink now costs Mana. Rune inscription and seals are Monarch-gated. Elemental brands and scrolls can use foreign affinity through ambient supplementation. A charged scroll holds its creator's paid energy; recipients do not get free native affinity or re-usable fuel. Pre-V0.7 sealed items still validate under their existing rules.

## Aptitude and workouts

Persistent UUID-derived aptitude is assigned once in this prototype. Future race/Word/character creation will replace that provisional selection.

| Aptitude | PP per qualifying interval | Manual conversion / 15s | Passive Monarch conversion | Personal Mana refinement |
|---|---:|---:|---:|---:|
| Physical | 3 | 5 Tao | 1 Tao/60s | up to 10 Mana/8s |
| Balanced | 2 | 10 Tao | 1 Tao/30s | up to 10 Mana/5s |
| Magika | 1 | 20 Tao | 1 Tao/15s | up to 10 Mana/3s |

Genuine sprint movement (grounded, not mounted), melee damage, or breaking blocks of sufficient hardness can credit training at most once per five seconds. They consume stamina. Training points are not taken from the current Tao reserve unless you choose native body tempering. Ordinary melee and mining remain possible without stamina but no points are earned for exhausted attacks/actions. A separate exercise minigame, strength-specific training, movement prediction tuning and anti-farm audit remain future work.

Stamina maximum = base 40 + natural PP + fused PP (prototype safety cap 100,000). It recovers three per second when resting for two seconds and not starving. Both routes show Tao, Mana and Stamina on the replaced XP bar. Native Mana is zero because Native Tao does not require a Mana pool.

## Permanent progression

J opens Anatomy, Skill tree, Resistances and Stats. 50 PP purchase one physical rank or Stride rank, native expression mastery likewise costs natural development. 50 free workers purchase each five-circuit block or magical skill rank. Independent natural and fused ledgers retain the source of each committed rank. Apply commits all eligible draft increases atomically. Minus buttons and Clear draft can undo uncommitted choices only: no committed rank refund, no reallocation, and no forged network packet can decrease the saved ranks through this GUI.

When the Monarch leaves, all its worker population, Mana, circuits, fused PP, fused-derived stats and magical skill ranks are lost. Natural PP, natural ranks and native expression mastery are retained. Burned maximum Tao is not refunded. Existing resistance progression remains intact. V0.6 migration keeps old physical ranks and Stride as legacy natural development, clears old hypothetical circuit/spell ranks because they never had a worker cost; no fake worker population is granted. Use a new world for a clean balance test.

## First Force technique

- Commit Body rank I in the skill tree.
- /eternia stride: speed technique, now spends stamina rather than Tao.
- /eternia technique impact: arms Impact for ten seconds, provided at least 15 stamina is available. Next eligible direct melee attack receives +2 + 2×Body rank damage before standard armor/resistance; weapon damage, enchantments and externally charged brands continue to stack normally. If used to mine a pickaxe/axe-tagged structural block, it temporarily boosts mining speed by 40% and spends the 15 stamina when a qualifying break succeeds. It does not bypass block protection or break a whole structure.
- Force bonus is currently integrated into the ordinary melee damage pipeline; separate Force damage types, many more styles, animation, combo chains and dedicated training UI are future work.

## Playtest checklist

1. Fresh world starts with no Monarch. Verify native cannot inscribe or cast a grimoire; can still use a valid charged scroll.
2. Use native training to earn PP, allocate movement, commit, verify that rank decreases and overspending packets are rejected. Check stamina drains and recovers. Check physical aptitude in /eternia status.
3. Before return, use admin monarch blocked confirm on a test player; use destroyable confirm on a second test player. Invoke return as an operator or server console. Ordinary and destroyable souls attach automatically; blocked remains native. Check new logins and relogs. A standard player cannot shatter; a destroyable one can. Destroyed souls remain native after relog. No character creation or tutorial screen should open.
4. Check /eternia status before and after converting (within your aptitude's limit). Example: Tao 200/200 → 190/190, 100 workers, if balanced aptitude and no passive tick intervenes. Mana starts empty, then replenishes using current Tao only.
5. Fuse workers, allocate body ranks or independently purchase circuits. Check free workers shrink, mana cap shrinks; no duplicate charges. Test own/foreign affinity, ambient depletion, externally sealed scroll.
6. Test Impact with weapon and on a suitable structural block, then ordinary attacks. Test severance after natural and fused rank investment. Lost workers/fusion must not be restored on relog. Run progression reset and reroll; ensure confirmation and permissions are enforced, Word preserved only for progression reset, and seals/inventory unaffected.
7. Repeat rune-writing, crystal meditation, resistances, dungeons, artisans and Glory smoke tests.

Compile target is unchanged: locally available 1.21.1 mapped classes and NeoForge 21.1.209; project/runtime metadata targets 21.1.268. Automated Java assertion tests cover Word and ability registry validation, concealed identity, disabled authority, incompatible affinity rejection, stable unknown identity, mandatory attachment, exceptions and shattering, reset/reroll invariants, ledger conversion, rank permanence, native gate, individual reserve spending, severance, external seals, existing Tao/resistance and rune-pattern cases. ZIP/JSON checked. No full Minecraft client or dedicated server launch was available.


---

# Appendix E — Legacy system context (historical, not current runtime)

# Eternia — Legacy development context and migration inventory

Snapshot 18 December 2026. Read the current Claude handoff and Foundations first. This archive is **historical**, not a collection of runtime dependencies. All old code was built for different environments and must not be blindly imported, installed, or assumed licensed for redistribution. The primary V0.10 source tree is in the separate Core archive. The purpose here is to preserve the gameplay requests, playtest feedback and useful old implementation references for future native ports.

## 1. The old Minecraft server and why we are moving away from it

The earlier Everwilds/Mourning Light and Eternia Chaos servers were NeoForge 1.21.1 on Apex Hosting. They used Tensura and addons (TR Nightmare and others), Ice & Fire CE, Apotheosis, Iron's Spells, CNPC, Curios, Sable, resource packs and other integrations. Many custom patches and datapacks were required because their systems were not designed for Eternia's rules. Earlier health was unified at 1455 while natural regeneration was disabled. Chunky pregeneration, Sodium/Iris were used to improve performance. Older builds sometimes had 3+ minute join times and logout/watchdog failures, and resource-pack glitches. That is a reason to design one coherent native engine and a small test environment. New Eternia must not require this old loadout.

The Chaos storyline followed Abaddon's time device/reset to a primordial world: no established modern gods/cities/traders, setting-specific monsters and factions. QoL teleports and fancy menus were removed for immersion, then simple presentation returned. The old server disabled or limited boss-killing bypasses, skill/EP theft, regeneration, charm/AI takeover, creation/time, many Apotheosis affixes, and capped some damage mitigation. These were live-service tuning measures for *other mods*, not absolute Eternia lore. Current native damage must account for resistance, nullification, true spiritual injury and damage provenance rather than inheriting all these bans. Use thoughtful counterplay and configuration. Old players complained about very few effective boss damage paths, especially severance, and few healing methods for it. Avoid creating otherwise invulnerable enemies or a single mandatory build. Test both PvP and PvE.

Legacy death handling: abandoned corpse/corpse key hassle and overly repetitive retrieval. Considered compass pointer, 120s corpse teleport and soulbond equipment. Then players used protected amulets; keepInventory was enabled in December 2026 because actual gear loss was negligible anyway. EP loss remained a death deterrent. Future native proposal: hospital wake-up with gear, paid retrieval/escort, or a meaningful accessible recovery system. This is unresolved; the new Tao/Word lifecycle must define death and recovery before copying old EP loss behavior. Don't introduce punitive tedium just to increase difficulty.

Useful preexisting convenience/data concepts: ore clumps, vein mining, tree cutting, conversion recipes, renewable cooldowns for normally one-time vaults, modest bounty/job economy, wandering traders and natural life, sensible temporary changes for immersion. Most aren't current V0.10 features. The standalone engine should be playable first; optional ordinary modpack QoL can coexist but not own character progression.

## 2. Old Eternia Reality Engine / Great Sage reincarnation

Old ERE evolved from Great Sage and Conflict. It handled Tensura races/skills and starting rolls — no longer the design architecture for the native mod. Historical desired flow: remove sigil/cutscene, random race (including humans), random skills, beginner's luck, weaker rerolls, on-screen result rather than chat, Wake Up title, operator reset. Earlier presets chose two resistances, one Extra Skill, one first Unique, rare first-Unique upgrade to Ultimate (1/1000), one-in-100 second Unique, no two Ultimates. Later players recognized fixed presets; creator favored greater variation and options that match the creature/theme instead of mismatched ability kits. Humans needed adaptability, analysis, endurance and extra bonuses, not permanent inferiority. No final evolutions as newborn choices. Current version in inventory: ERE V2.2; code not recovered here.

This illustrates actual player preferences, not the final three-wish tutorial. In native V0.10, no final character creator exists. It has separate Word identity, latent flags, forced Monarch policy and admin reset only. The White Room, actual Word awakening, evolution and curated options must come later. Do not import old odds, existing Tensura class IDs, powers, or old admin secrets. Do not keep roleplay skeletons tied to addon progression.

## 3. Artisans (legacy V0.9) — valuable native port foundations

The older Artisans was a crafting-profession mod introducing crystal deposits and mining/cutting/grinding minigames, gem tiers and quality, energy, workshop tools, progression and gem-based dungeon keys. Its native successor is central to Eternia's new core, so **current** sources under eternia/artisans take precedence.
- User wants active crafting rather than just feeding materials into generic recipes. Good mining and cutting should reward skill. Precision geometry/color and useful feedback matter; previously requested a crystal mining/gemcutting handbook illustration.
- Grinding minigame requires time-critical inputs; latency makes it unplayable if input waits on the server. Client visuals/input must respond immediately while server validates session/time evidence and calculates authoritative result. Prevent replay/double claim.
- Pickaxe tier should gate ore node activation: stone must not mine epic, netherite or higher should be needed for Mythic. A stronger pick on weaker node helps chip faster/achieve bonuses. Exact tier table and bonus rates are balance decisions; inspect actual current Picks/Rules/Artisans implementation and old V0.9 source. Avoid treating gold as automatically stronger than diamond without explicit table.
- User likes immersive tier names and resource visuals. Gem rarity/quality and useful crafting combinations should stay understandable. Keys require exact cut gem tier, not uncut crystal or any higher tier automatically.
- Older rune design: uninterrupted stroke, gold start, blue end, resampling + server ordered path validation, practice without reward, 18 marks, matching carrier. Books store knowledge, scrolls store charged external cast, weapon brands pay per use. Updated Monarch/Mana and affinity constraints in current core supersede old Tao-ink-only prototypes.
- The current core systematically handles permanent Tao growth and artifact fuel; don't add another independent XP/resource account for the same crystal energy. Preserve source/debit semantics.

## 4. Dragonkind — legacy V0.55

The creator has invested heavily in this private standalone 1.21.1 module. It is NOT included in native Eternia V0.10. The separate code/docs are included as reference; inspect the actual V0.55 source docs (MASTER, GUIDE, TRACKER, HISTORY, PLAYTEST and version-specific notes) before porting because many V0.44 requests were subsequently patched. Earlier standalone handoff and playtest records are included as historical evidence.

### Vision
Eternia dragons are apex creatures considerably stronger than ordinary Ice & Fire hunts; even youngest Eternia dragon should feel like a major predator. In new standalone progression, balance against Tao/health/rank and native resistance, not Tensura negation bypass hacks. They should be intelligent ecology and spectacular animations, with style resembling polished vanilla/Bedrock mobs, **not** a simplistic toy/Roblox look. They need distinct anatomy, living behaviors, sound and presence.

Rank design from historical tabletop request (not necessarily exact runtime values):
| Rank | Tao threshold | Size/scaling image | Level | Signature concepts |
|---|---:|---|---:|---|
| Wyrmling | 1,000 | dog | 2 | Flicker Step |
| Youngling | 1,500 | horse | 4 | Rapid Strafe, Elemental Charge |
| Adept | 2,500 | large | 6 | Tao Lash, Quickened Aura |
| Prime | 3,500 | village | 8 | Resonating Roar, Elemental Shift |
| Alpha | 4,500 | town | 10 | Leadership Roar, Tao Spikes |
| Elder | 5,500 | city | 12 | Wisdom Barrier, Gravity Field |
| Noble | 6,500 | regional | 14 | Regal Dominance, Sovereign Smite |
| Warlord | 7,500 | continental | 16 | Combat Frenzy, Crushing Presence |
| Titan | 9,000 | planetary | 18 | Planetary Quake, Infinite Scale |
| King / Queen | 10,000 | universal | 20 | Sovereign Command, Cosmic Dominion |

Realm/planetary/universal here is lore, not permission to destroy game worlds or unchecked terrain. Historical traits include 2× flight versus walk, own-element resistance, cone/stream breath, charm/fear immunity, clash priority vs lower Tao, Deep Sight 2× detection, scales +10 AC and +100 HP per rank, legendary actions Prime+, reactive tail swipe. These were tabletop design notes; adapt with testable native curves and avoid blindly importing tabletop AC or gigantic hitboxes.

### Element/ecology
Initial six: Fire, Ice, Tempest (air/lightning), Earth, Dark/Wither, Light/Holy. Later twelve elements/wings were pursued (Fire, Water, Earth, Air/Tempest, Lightning, Light, Ice, Thunder, Acid, Psychic, Poison, Darkness/Wither); exact actual names, profiles, enabled species and relationships in V0.55 source. See historical Tao cycles in the core handoff and original source rules; no generic counter assumptions.

- Water is sleek/serpentine, moves/swims/dives in water; Earth is bulky/grounded, burrowing/rocky; air aerodynamic, high-flier; lightning prefers tall mountains; light sharp/radiant, dark decayed/horror. Fire more common Nether, water aquatic Overworld, Light/Dark only End in original request. Biome/dimension constraints matter; do not spawn every species randomly in plains. Distinguish natural spawn from command/egg test spawns.
- Natural young dragons grow by time and feeding/hunting. Pack/family logic; weaker avoid stronger outside family, engage rivals. Fire versus water hostility request: confirm current profile interaction rules. Families form dens, steal/gather minerals/valuable blocks and build visibly over time, protect nests, court/mate, lay 1–6 eggs (more eggs leaves parents weaker in concept). Youngsters leave to hunt, adults find mates/territory; avoid clustered dens and uncontrolled spawn density.
- Player-placeable eggs, hatch by punching/breaking where intended, spawn eggs for male/female/stages. Distinct size progression, male broader shoulders/wings, female slender. Check state persistence, egg duplication, load/deload and stage growth. Earlier requested one-stage increase when killing higher-rank dragon, never equal/lower; verify actual V0.55 behavior.
- Intelligent attacks: target vulnerable support/healers/DPS appropriately; react to resistance/regen, do not mindlessly hit tanks or get trapped by pillar/perch exploits. Bites, tail sweeps, grabbing/dropping prey, aerial strafing, broad/appropriate breath, ground impact. Terrain damage consistent with elements and griefing/config/protection; fire burns flammables, not stone, wither through organics, lightning conduction logic. Avoid excessive block updates and griefing player-protected claims.
- Flee at <=50% HP, take flight immediately, maintain >=120 blocks until safe and heal by feeding. Last-stand <=20% design. Older flight pauses (~4 seconds), random direction and stall were reported; head looking upward, low altitude, awkward flight and thin beam reported. Flee speed/animation should be independent. See V0.55 actual implementation, then playtest before assuming resolved.
- Sound design: natural roars and breath, eerie stalking and frightful presence, land thump and camera shake. Visual presentation should follow the actual action; avoid oversaturated particles everywhere or huge volume that sliders cannot control. Accessibility/particle/sound controls are useful.

### Models, animation and wings
- Cleaner Bedrock-style pixel art/detail (smaller pixels), recessed/glowing expressive eyes, neck/head/mouth articulation, multi-joint wings and tail, legs that follow terrain. Original reports: idle stutter, head pointing up, wing alignment errors, jumping-jack flight, mouth stuck open, lower half drooping, death animation too fast, inconsistent egg registration and beam too narrow. Need natural walk/run/fly/land/idle/death/flee transitions and distinct ages/sexes.
- Avoid directly reproducing third-party dragon models/art/audio. Previous author used or referenced private assets; this handoff includes existing legacy text source and data descriptors only. Audit provenance and recreate original models/textures as needed. No old assets are permission for public distribution.
- Dragon drops should primarily provide dragonsteel and appropriate parts, wing creation and eventual relic progression. The old set changed over time; confirm recipe inputs/no duplicate drops on death.
- Wings goal: hybrid high-speed controllable Elytra flight and slow creative-like hover. Flaps add speed, dive and bank; allow sharp turns, barrel rolls, flips and inverted maneuvering based on player skill, not a toggle that breaks normal controls. Fold/tuck unused, animate hovered, flare sonic boom ring at maximum and appropriate trails.
- Requested air trails: trigger when actually traveling fast without flapping, e.g. dives/turns, avoid flicker every flap. Barrel roll mechanic not working in earlier playtests; rework with stable camera, pitch/roll/bank and client/server movement. Creative flight hover further slow down. Add spread-wing air brake as transition, requested 50% lower fall/wall collision damage while braking (earlier V0.44 prototype 40% — confirm latest design); no universal invulnerability.
- Structural appearance: actual rib/spine/bone supports connecting torso to membrane; replace isolated balls/wing plates. Curios compatibility desired historically; standalone must work without Curios. Chestplate fallback should have real ribcage/spine visuals and stats worth slot trade-off. Native accessory slot may later solve this with no required dependency.
- Elemental wing abilities as passive/contextual rather than many new keybinds: Air/Tempest fall/wall collision mitigation, Water underwater swimming/air, Fire offensive meteor/crash landing, Earth wing-wrap defense/crater, Ice defensive forms, Light friendly healing/support only (no healing hostiles), Darkness/Wither and other forms distinct. All elements can wrap visually, not all have large damage reduction. See V0.44 handoff and V0.55 source for tested/pending status. Water underside invisibility earlier persisted despite no-cull renderer; check geometry/UV/normals instead of blanket culling patch.
- Keep wing and dragon elemental rules consistent; don't implement a new damage matrix in wings independent of soul/affinity system. V0.55 has likely partial/temporary mechanics. Author wants polished animations/details continuously, not only numerical buffs.

## 5. Sacred Relics, metallurgy and ItemStudio

Old Sacred Relics V3.0 and Noble Phantasms had weapon-specific mechanics, high-value crafting recipes, complex upgrade paths and old mod compat. Dragon materials (dragonsteel, claws, blood, eyes, hearts), metallurgy (original adamantite concept: pure magisteel + orichalcum + netherite; hihiirokane development via special technique/schematic), multi-step components, soulbinding and recipe provenance create meaningful end-game crafting. The creator sought rare/complex unique trees, not cheap generic recipes or powerful unbreakable drops everywhere. In early V0.1 combined artifact six additional gem + dragon part crafting routes fed historical Balmung and Durandal recipes. That early all-in-one binary consolidation failed the later standalone requirement and is superseded. Old guides/source include reference and balance tables. Do not directly clone exact fictional weapons or powers from other games/anime; design original lore-compatible equivalents where needed. Final V0.10 has no relic module.

ItemStudio future system: originally item editing of name, lore, enchants, components/NBT, custom visuals/models, modifiers, Curios, ownership/soulbinding; triggers On Hit, On Use, When Hurt, While Equipped with ID, duration, amplifier, chance, cooldown, target and searchable effect picker. Original operator tool access OP level 2 + Creative and logging, server-side packet validation, no survival inventory exploit. Not part of V0.10.
New architecture should share a server-authoritative item creation transaction for smiths/crafters, authorized players/classes/abilities and genuinely privileged administrator tools. Less powerful creation powers have field/level/material restrictions. No general player NBT/command injection. Admin abilities may exceed ordinary gameplay caps only inside Minecraft runtime limits, and with explicit privilege. Preserve ownership, energy costs, source, crafting progression and audit trail. The exact lore naming, user permissions and allowed tiers are open.

## 6. Dap Your Brothers

A popular multiplayer social animation mod, latest recovered V2.2 (folder snapshot has older V2.1 JAR). Players loved coordinated "dap" memes and wanted larger chances for group sequences, especially triples and quadruples with many players. Goal: original expressive synchronized gestures, timing, funny social situations, visual polish, reliable participant selection and consent. V2.2 source/audit present as a reference. Fully test 2/3/4 players, invites/declines, movement/death/disconnect, synchronization and relevant cooldowns. Preserve friendly multiplayer interaction. Ensure resource/audio assets are licensed or original and avoid reusing existing copyrighted audio in new content. V0.10 does not contain Dap.

## 7. Old Glory / Dungeons / Menu and other modules

Glory, Dungeons and Menu are **already represented in the 26.3 current source**. Their old JARs should never be installed in the new standalone environment; current source supersedes. Glory is distinct from resource and character skill ledgers. Dungeon loot/reward and encounters need coherence with native mob souls; no EP bridge controlling core logic. The earlier 1.21.1 item recipes/data pack IDs and dungeon guide can help with progression design.

Other old legacy modules in the project folder: Genesis/worldcrafter (terrain/biome manipulation), Spells (Gaia concept etc), ApexPredators (wildlife tweaks), Primal (primordial world theme), Deep Storage (moved overlapping HUD under original skill display), CNPCPlus Eternia (NPC tools/compat), NightmareUtils, Sable, Highrealm, Twilight coexist, Bossbox, Phantasm Relics. These are historical references, not confirmed native 26.3 modules. The source archive contains available filtered source for Genesis, Spells, ApexPredators, Primal, and Deep Storage; the others may need original source or creator clarification. Do not infer features solely from a file name. Sound Fix was a prior sound-level attempt for Orpheus's loud blast; the binary audio is deliberately not included. Curios and other helper mods are not required in the new build.

## 8. Avalon / civ / early game progression

User created an alternate account to play without OP/help; discovered the residents felt useless. Make NPCs useful, provide meaningful early-game services and choices: trainers/hunter challenges, gathering contracts, bounties, crafting/material trade, hospital healing and recovery, tavern, caravan/rescue/escort and defensive quests. Maintain immersion (cast of characters, roleplay deals, learning about dragons without a wiki dump).
- Older Garran veteran huntsman teaches player dragon lore and creates clones for arena training. NPC placement offset and old boss config issues were part of 1.21.1 tests.
- Bountiful legacy bounties support Avalon economy; old copper/iron/gold coins and supply/material rewards. Modern Glory and eventual other economy should not silently conflict. These datapacks expect Bountiful/Lightman's/Tensura/Ice & Fire and aren't native.
- Legacy Sera hospital dragon-heart graft made only base Humans eligible for a costly surgery via coins + heart (Lizardman/Tensura result). This was a prototype for mutation/physiology and paid service, not a canonical current racial evolution. Proposed humans exposed to magic spring becoming elves, elf blood rite to vampire, dragon heart graft possibility require actual native racial lineage and author confirmation.
- Second Vow proposal for qualifying one-Unique characters: distinct personal quests as Warden/Scholar/Steward for a defensive, analytical or support power; no token trading, duplicate farming, PvP farm or free Ultimate. It was not implemented and its Unique terminology is legacy. Preserve concept of earned personally meaningful trials in native ability grant system, not a literal extra Tensura Unique.
- Prior server loot preference 1% Legendary, 0.1% Mythic unbreakable on selected boss/NPC loot, 9 slots; old balance only. No universal final drop percentages.
- Create guns buffs and no magicule regeneration were old server requests; native combat and economy should be designed first. User dislikes reliance on a handful of broken superpowers and expects lower-level players to have a viable start.

## 9. Historical file use and gaps

Read old V0.1–V0.9 guides in Core/04-history in chronological order only when understanding the design evolution. The current Foundations explicitly corrects earlier models. Older optional Monarch acceptance, timed passive regen, refundable allocation, split mana/aura as Tao, one fixed spell per Word, old in-JAR dependency combinations are examples of superseded experiments.
The legacy source directory is **text-oriented extracts**, not full buildable projects, with source code, documentation, JSON, models/animation *descriptors*, configuration and scripts preserved. It excludes runtime JARs, wrapper binaries, textures and audio and some mesh/binary assets. Asset descriptors are for research and may refer to removed or third-party art. Do not reintroduce copied assets; provenance must be verified before using any old visual/audio asset. See Extracted_sources.json for included/omitted member counts and exact original archive SHA-256. Runtime dependencies and missing assets are not bundled.
The original Library files still exist. The Original_File_Index.md lists relevant known module artifacts and what was selected. Not every older archived source/JAR or every interaction has been inspected, and earlier character registry entries are historical, potentially contradictory, not automatic canon. Request the original archive for a specific migration where needed. The included Tensura skill evolution encyclopedia is solely a historical technical reference/example of old role progression, not an instruction to duplicate an existing game or use its abilities unchanged.

