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

## Author clarification — 19 December 2026: realms, primordial history and the anatomy of souls

This section records Noxys's direct answers. It supersedes incompatible provisional interpretations above; it does not settle previously unspecified numerical mechanics.

### Physical world and timeline

- The Overworld and Underworld are treated like Minecraft's Overworld and Nether: vertically conceived layers separated by bedrock. The Nether is the Underworld, not automatically the later historical Hell kingdom. Spiritkind inhabit the below-surface environment. The exact travel mechanics and final rules for access remain open.
- Noxys suggested the End as the Ascended Realm ("I guess the end would be the acsended realm"). Use this as the current working mapping for design; its origin, inhabitants, access restrictions, relationship to Ascension and final cosmological details are not yet specified. Do not equate the Ascension soul mechanic with automatically entering this realm.
- A fresh Eternia world is primordial. Players are meant to build civilization themselves. Each server grows its own history and timeline through player actions. Do not spawn already-established Avalon, El Dorado, future kingdoms or other later-era story settlements by default. Historical names/events are references for player-created civilization, not mandatory worldgen.
- Worldgen should support settlement opportunities and a living ecology without prescribing a finished civilization. Specific terrain, structures, resource frequencies and portal behavior are design/playtest choices, not fixed canon.

### The three parts of a soul

Everything has a soul, not merely humanoids or living organisms; Noxys explicitly includes a mountain and a tree. A soul is composed of three parts:

| Part | Meaning |
| --- | --- |
| Ego | Personality and memories. |
| Spirituality | Will, desires and alignments. |
| Body | Abilities, Words and powers; how the soul elects to take shape, whether as a living being, tree, mountain or other form. |

The Body in this taxonomy is an aspect of the soul, not simply the physical flesh or Minecraft entity. This is a universal metaphysical structure, not an assertion that every rock possesses a human-like mind, an awakened Word or a usable ability. The distinction between soul-bearing existence and an independently aware/sensitive soul is not yet defined. The extent and boundaries of a terrain soul also remain to be specified; do not equate every block with a separate harvestable individual by default.

Tao capacity varies greatly between individual beings and objects, and Noxys describes the distribution as nearly random. Size can be a rough indication of capacity, but is not a universal formula; current health, mass, species or age alone must not define capacity. Some trees, mountains and creatures can have infinite Tao capacity. Infinite capacity is not a declaration of infinitely available current Tao, infinite health, or an unlimited harvest reward; those relationships and the behavior of such exceptional souls still require author clarification. The existing maximum-Tao/health statement principally governs bodily living souls; how to generalize it to terrain or infinite-capacity entities is open.

**Author clarification:** Infinite capacity most often arises through nepotism/patronage or a grant from another being. Exceptionally rare spontaneous cases may occur because of the individual's Word or because the entity is a phenomenon. It is not a normal race, rank, or ordinary anomaly entitlement. Granting sources and specific Words must be explicitly authored; do not equate unbounded capacity with an infinite usable reserve. Numerical rarity and balance are delegated to the balancing team.

### Death, consumption and energy transfer

An ordinary kill yields only a portion of the victim's Tao. Different methods can increase the efficiency of extraction. Dragons have a Soul Devouring method that consumes both body and soul to maximize energy gains. Most creatures cannot innately touch or eat souls; do not grant every creature a soul-devouring ability merely because ordinary kills give automatic Tao in gameplay. Soul Devouring is not established as a blanket 100% conversion or automatic grant of the victim's Words/memories/abilities.

The precise capture percentages and other numerical tuning are delegated to the balancing team (Noxys, 19 December 2026); choose configurable, tested provisional values rather than requesting the creator set them. Available-energy definitions, sensitivity/participation, distinction between consuming physical and spiritual energy, and spawner/breeding/construct provenance still require design. Unused energy's destination and the soul's fate are clarified below. Existing anti-farm numbers are provisional and health-based kill rewards are a temporary bridge. Any future implementation must prevent double harvesting and count actual transferred energy, not capacity itself.

**Implementation guidance (proposed, not canon):** design a compact server-authoritative soul record with separate identity/aspects, capacity and available energy; distinguish finite and exceptional unbounded capacity without an overflow-prone numerical sentinel; treat physical size/species as optional weak priors for procedural generation, not deterministic soul-power rules. Represent nonliving souls at suitable authored feature/region granularity rather than one ticking record per block. Use separate extraction policies for ordinary kill reward and explicitly granted Soul Devouring. Test duplicate events, energy conservation, persistence, and non-infinite output from infinite-capacity sources. No formula or final spawn distribution approved here.

### Gaia's artificial sun and the reincarnation cycle — further author clarification (19 December 2026)

- Upon ordinary physical death, souls travel to Gaia's artificial sun, where they are reused in the reincarnation cycle. They recover energy until their time to reincarnate.
- Dragon Soul Devouring consumes a victim's energy, **not the victim's metaphysical existence**. Even after devouring, the metaphysical aspects of the soul go to Gaia's artificial sun and recuperate until reincarnation. The ability is an efficient energy-extraction method, not permanent soul destruction, identity erasure, or automatic acquisition of another soul's memories, Word or powers.
- The artificial sun is a **battery for all unused/excess Tao**. Gaia uses its stored energy to sustain her own powers, maintain the realms, and make Magikas. Spirits guard the sun in the **Spirit Realm**, the magical side of Earth. This does not settle that realm's precise Minecraft dimension mapping or its relationship to the Underworld.
- Humans naturally generate Tao. Under the established Systemus/Monarch restriction on ordinary humans' access to Tao, Monarchs feed on naturally generated Tao; whatever they do not need is sent to the sun. More generally, otherwise unused/excess Tao returns to the sun. Preserve the earlier pre-Systemus conditions and explicit exceptional Word policies rather than imposing blanket restriction from world creation.
- Reincarnation timing, memory/aspect retention, how the sun supplies energy to reincarnating souls, the exact conditions for identifying unused/excess energy, routing and budgeting, and any automatic ambient release remain undefined. Do not turn lore into an unapproved perpetual drain on active Tao reserves or create energy by counting stored Tao twice. Ordinary Minecraft respawn is not necessarily genuine reincarnation.
- Implementation proposal: separate the soul's persistent metaphysical identity from a temporary or changing Tao reserve and physical embodiment. Soul extraction debits available energy once and cannot by itself delete the identity. Distinguish ordinary in-game respawn/recovery from genuine reincarnation. Gaia's artificial sun belongs in the cosmology/world-design plan; specific rendering, access, and accounting details are design work; the Spirit Realm location is confirmed in lore. Maintain a debited battery/escrow balance distinct from persistent soul identities, not a magical unlimited source. Numerical balancing is delegated; the lore role is an invariant, not a request to simulate all of Gaia immediately.

### Original dragon lineages — further author clarification (19 December 2026)

Light and Darkness are the two original dragon lineages, with other dragons described as offshoots (author direction relayed by Claude in #11). Noxys directly established their contrasting natures:

- **Light dragons** are peaceful, heal and grow things, and are seen as good.
- **Darkness dragons** seek to consume, eat things, and spread their darkness; their drive contrasts with Light.

These are distinct ecological and ability design pillars, not merely cosmetic variants. Specific attacks, habitats, individual exceptions, ancestry/element mutation mechanisms, and how Light and Darkness interact with descendants are not yet specified. Proposed implementation should emphasize restoration/growth and peaceful behavior for Light, feeding/consumption and bounded darkness propagation for Darkness, using common native Tao, status, animation and ecology systems. Do not interpret the general temperament as a universal moral label, unlimited damage or consumption, or permission to corrupt player terrain without safeguards. Prototype original art and behavior first, then playtest; exact numbers are delegated.

### Player death, True Soul and Monarch interactions — further author clarification (19 December 2026)

**Death and respawn:** Players lose energy on death but keep their inventory. Noxys wants to explore a separate pickpocketing mechanic to allow player looting/theft, rather than requiring dropped inventories on death. The lore reason why some things respawn and others do not still has to be established. Ordinary player respawn must therefore remain mechanically distinguishable from true reincarnation; do not automatically erase the player's identity, memories, Word or prior progression. Specific energy types lost and recovery arrangements must be designed and balanced; the stated rule does not settle whether maximum Tao, current Tao or particular reserves are affected.

**True Soul and usage of the Word:** A person usually becomes a True Soul by shedding the trappings of Systemus and realizing that they are simply a soul. They then unlock the use of their Word, spending time mastering it by understanding its meaning and discovering how far it reaches. The Word is not merely an affinity or label. Latent identity, compatible existing abilities, access to the Word itself, mastery, Enlightenment, Crown and Nth must be distinguished; the exact resource costs and exceptional paths are not yet defined. The author describes the usual route, not an exclusive mandatory ritual for every conceivable being.

**Onboarding:** In a world without Systemus, players should begin naturally. Eternia will add Systemus, and the associated Systemus-based character creation belongs to that active story/system path. Preserve the established dormant/returned state and Word-first compatibility; exact UI and choice timing need design.

**Spiritual damage and combat:** Noxys intends to use the functions served by Tensura's spiritual damage and related systems as a reference for native Eternia combat. Rebuild the intended mechanics in Eternia using original implementation (see migration map #12), not third-party code, skill names/assets or dependency. Spiritual injury/recovery, physical damage, energy depletion, resistances and Monarch severance remain distinct design concepts; exact native mechanics and counterplay require a spec, numerical tuning is delegated.

**Monarch compatibility and removal:** Any appropriate ability that can genuinely prevent a Monarch's use, function or existence can potentially affect it. Intentional removal has many mechanisms; accidental nonattachment is a result of incompatibility or whatever prevents the Monarch from attaching to a particular soul. Examples from canon: Ketsu's soul breaks its connection; Cain shattered the connection (one of many possible methods); Mahō transferred his Monarch away; Jinrui oversaturated and exploded his. These illustrate flexible capability interactions, not a complete or automatic exception list based only on English Word names. Preventing attachment, inhibiting function, severing an existing connection, transferring, overloading and destroying are not necessarily the same state/event. Design shared capability operations with explicit conditions, ownership, cause, state transition and energy accounting, preserving canon rules for true loss of Monarch-derived development. Do not invent exact eligibility, transfer recipients or costs. See #14 for implementation recommendations.
