# Eternia content workshop — authoring batch 1

**Status:** working design, not production canon. Aristotle leads content compilation; Noxys approves canon; Claude implements reviewed entries. Related: #3, #4, #5, `Eternia_Foundations.md`, `Eternia_Word_Catalog.md`, `docs/Decision_Register.md`, `docs/COLLABORATION.md`. Draft proposals here do not activate runtime records; move approved decisions to Foundations/Decision Register before enabling. No third-party skills, art or code copied.

## 1. Content architecture: one universe, several sources of power

| Layer | What it describes | Fuel / principle |
|---|---|---|
| Soul / race / identity | Ego, Spirituality, Body, physiology, natural aptitude, latent Word & affinity | Capacity, identity and eligibility are separate; not all are spendable |
| Word | Conceptual meaning, ownership and limits; may evolve | Native affinity/expression and later true Word authority are distinct |
| Native ability | Soul-compatible innate manifestation | Tao; explicit eligibility; cannot learn arbitrary unrelated native powers |
| Racial / inherited ability | Physiological or lineage-specific trait | Appropriate source; passive anatomy isn't necessarily a castable attack |
| Learned skill / mastery | Acquisition, practiced technique or proficiency; exact terminology/tier taxonomy needs Noxys's definition | Depends on ability type; no universal skill currency assumed |
| Martial art / technique | Force-based combat style, body training and weapon technique | Stamina; stacks with weapon characteristics; does not grant native Force affinity |
| Magika spell | Structured circuit-based magical technique | Mana; foreign-affinity spell uses ambient Magikas as appropriate; not restricted to the natural Word |
| External effect | Relic, charged rune, item, granted ability | Track actual source, owner, conditions and paid energy; no permanent native acquisition by merely equipping/casting |
| Awakened conceptual authority | Approved True Soul/Nth/Crown mechanics | Nth for eventual conceptual execution; exact conversion/mastery mechanics open; disabled until approved |

Word-first content authoring is a useful dependency order, not proof all spells or martial arts belong to one specific Word. Use shared effect handlers for implementation, separate grants, fuel, targeting and progression for each authored ability. No generic RPG class list, invented rare/unique/ultimate ladder, or silent change to canon.

## 2. Verified current runtime inventory (main, 19 Dec 2026)

Read actual registry JSON; 108 Words: 23 confirmed-owner/meaning records, 18 historical records, 60 candidate verbs and 7 legacy test records. Only 7 test identities roll. Confirmed *assignment* is not full confirmed operations/availability. 22 descriptors: 16 enabled prototype descriptors, 6 disabled conceptual placeholders. Executability does not mean complete integration, unrestricted grant, or actual client playtest.

| ID | Display title | Source | Affinity | Fuel | State |
|---|---|---|---|---|---|
| `native_ember` | Ember | NATIVE_AFFINITY | Fire | TAO | Prototype executable |
| `spell_ember` | Ember | MAGIKA_SPELL | Fire | MANA | Prototype executable |
| `native_tide` | Deep Breath | NATIVE_AFFINITY | Water | TAO | Prototype executable |
| `spell_tide` | Deep Breath | MAGIKA_SPELL | Water | MANA | Prototype executable |
| `native_stone` | Stone Skin | NATIVE_AFFINITY | Earth | TAO | Prototype executable |
| `spell_stone` | Stone Skin | MAGIKA_SPELL | Earth | MANA | Prototype executable |
| `native_gale` | Tailwind | NATIVE_AFFINITY | Air | TAO | Prototype executable |
| `spell_gale` | Tailwind | MAGIKA_SPELL | Air | MANA | Prototype executable |
| `native_lamp` | Far Sight | NATIVE_AFFINITY | Light | TAO | Prototype executable |
| `spell_lamp` | Far Sight | MAGIKA_SPELL | Light | MANA | Prototype executable |
| `native_frost` | Rime | NATIVE_AFFINITY | Ice | TAO | Prototype executable |
| `spell_frost` | Rime | MAGIKA_SPELL | Ice | MANA | Prototype executable |
| `native_chord` | Resonance | NATIVE_AFFINITY | Sound | TAO | Prototype executable |
| `spell_chord` | Resonance | MAGIKA_SPELL | Sound | MANA | Prototype executable |
| `technique_stride` | Stride | TECHNIQUE | Force | STAMINA | Prototype executable |
| `technique_impact` | Impact | TECHNIQUE | Force | STAMINA | Prototype executable |
| `authority_create` | Create authority | WORD_AUTHORITY | Unknown | NTH | Disabled placeholder |
| `authority_break` | Break authority | WORD_AUTHORITY | Unknown | NTH | Disabled placeholder |
| `authority_burn` | Burn authority | WORD_AUTHORITY | Unknown | NTH | Disabled placeholder |
| `authority_devour` | Devour authority | WORD_AUTHORITY | Unknown | NTH | Disabled placeholder |
| `authority_fuse` | Fuse authority | WORD_AUTHORITY | Unknown | NTH | Disabled placeholder |
| `authority_replicate` | Replicate authority | WORD_AUTHORITY | Unknown | NTH | Disabled placeholder |

### Candidate Word index (review queue, not roll pool)

Grouped from the current 60 candidate records, not invented production entries.

| Family | Words |
|---|---|
| adaptation | ADAPT |
| cold | FREEZE, COOL |
| concealment | HIDE |
| connection | CONNECT |
| consumption | ABSORB |
| craft | FORGE, REPAIR |
| debuff | WEAKEN |
| defense | PROTECT, FORTIFY, GUARD, WARD |
| destruction | CORRODE |
| development | TEMPER, GROW |
| distribution | SPREAD, GATHER |
| emission | EMIT |
| endurance | ENDURE |
| energy | CONDENSE, DISPERSE |
| enhancement | IMBUE |
| force | PUSH, PULL, LIFT |
| formation | SHAPE, MOLD, WEAVE, CARVE |
| freedom | RELEASE |
| heat | THAW, HEAT |
| information | MARK, TRACK |
| language | TRANSLATE |
| memory | FORGET |
| motion | SLOW, HASTEN, GUIDE |
| opposition | DISRUPT |
| perception | REVEAL, TRACE, SENSE, LISTEN |
| reflection | REFLECT |
| replication | COPY |
| restoration | HEAL, MEND, PURIFY, RESTORE |
| restraint | BIND, SEAL |
| scale | SHRINK |
| separation | SEVER, SPLIT |
| sound | ECHO, RESONATE, SILENCE |
| stability | STABILIZE |

Historical names/owners in the existing catalog remain reserved until Noxys approves era/ownership rules. Do not duplicate assigned Words or retroactively reassign named characters. Seven test identities remain technical fixtures.

## 3. Authoring form for each content entry

Submit a natural-language idea first. Aristotle normalizes it into the following record; Noxys reviews; Claude only implements when approved.

- Stable proposed internal ID + player-facing name; record version and status (CANON FACT, HISTORICAL, PROPOSAL, APPROVED SPEC, IMPLEMENTED, PLAYTESTED). These statuses are distinct.
- Origin and provenance: Word/native/race/learned Magika/martial/external/authority; lore source and author approval; timeline restrictions and actual availability; ownership and acquisition conditions.
- Conceptual definition and boundaries: what changes, what cannot change, how neighboring Words differ; native affinity only if explicitly approved; no assumed Monarch exception.
- Active/passive/trigger style, target types, cast/range/shape, channel/windup/cooldown, effect sequence, interrupt or failure rules, valid context, block/PvP protection.
- Real resource source and payment: current Tao, Mana + ambient if applicable, Stamina, pre-paid external charge, future Nth. Distinguish maximum capacity, permanent development, free workers, recharge and spend. Preserve conserved transfers and provenance.
- Progression/mastery/evolution requirements; expected purpose and counterplay. Exact numerical fields proposed and playtested separately, not invented canon.
- UI/feedback, original art/sound/animation request, server-authoritative target/effect checks, player and multiplayer acceptance tests; test failure, insufficient reserves, unavailable targets and repeated actions.
- Explicit unresolved questions; no executable descriptor or production roll entry until gate cleared.

## 4. First author review batch — ten Word worksheets

**All proposed gameplay operations and example ability titles below are drafts**, including for named historical Words. Owner and recorded confirmed meaning come from the existing Word catalog. No new Words roll or native affinity is granted by this document. Each worksheet proposes a bounded native Tao expression or design direction, distinct from eventual Nth conceptual authority. Avoid inferring native effects from a name alone.

| Word / registry status | Meaning and canon boundary | Proposed lower-level expression/skill idea | Explicit exclusion / author gate |
|---|---|---|---|
| IGNITE — confirmed Sol/Helios | Generate fire; distinguish controlling existing fire | **Kindling Spark** — produce a small, paid flame at valid point; later controlled ignition | Not arbitrary flame manipulation; approve access to starter vs historical restricted identity; no free matter/energy |
| FIRE — confirmed Prometheus | Control existing fire; maintains Sun in historical lore | **Flame Guidance** — redirect an existing eligible flame or fire effect within range | No fire generation; source and whether mundane flames qualify to confirm |
| BURN — confirmed Orpheus | Destruction through burning; no unrelated transformation/creation | **Cinder Mark** — accelerate burning on an already eligible combustible target | No soul erasure, immunity bypass, instant destruction or arbitrary transformation |
| COMBUST — historical Solaris Prometheus | Recorded assignment, ordinary meaning of undergoing combustion; exact scope open | **Combustion Pulse** — accelerate ignition/combustion of an eligible already-heated material after payment | No assumed control of all fire, explosions or free fuel; ask Noxys how distinct from IGNITE/BURN |
| SCORCH — historical Solaron | Working interpretation: mark/damage by heat | **Scorch Trace** — focused superficial heat injury or heat mark with limited duration | No arbitrary destruction or fire-generation authority; approve difference from BURN |
| HEAT — candidate | Increase temperature of a defined target | **Warmth** — modest warmth in cold environment or gradual material heating | Never free energy; no assumed ignition or Fire affinity; choose domain and heat accounting |
| MEND — candidate | Repair an existing break or tear; no missing matter from nothing | **Mending Touch** — restore limited durability of a valid item using supplied material and Tao | Not life resurrection, full restoration, creation or generic healing; define materials |
| GUARD — candidate | Maintain protection against a defined threat | **Guardian Stance** — narrow directional protection with activation/ongoing cost | No invincibility, omnidirectional nullification or forced generic shield; decide affinity |
| SENSE — candidate | Detect a defined class of phenomenon | **Tao Perception** — detect strong nearby Tao gradients/eligible sources without extracting them | No universal omniscience, Word reveal, exact identity disclosure or locating any hidden entity; define sensitivity |
| PUSH — candidate | Apply force away from a specified origin | **Repulsion** — short directed shove against eligible target; cost responds to resistance | No telekinesis in all directions, automatic Force native affinity, dimension travel or bypass of protection |

Open review questions: whether ordinary native attributes/abilities follow this conceptual boundary at low mastery or only after Word awakening; which Words are eligible at birth in the current timeline; what exact name/category/affinity the user wants for each. Historical Words are reference cases, not default player choices.

## 5. Parallel content tracks — original proposals for the reusable engine

These are deliberately scoped starter proposals, not approved spells/skills. No cooldowns or damage values fixed. Existing prototype names/IDs in §2 must remain valid; these are possible additions, not replacements.

### Suggested Magika spell families

Structured spells use Mana/circuits; off-affinity supplements draw real ambient Magikas. Affinity names below are the seven existing runtime affinities, not a final cosmology. Native Word abilities must not simply inherit this entire list.

| Affinity | First proposed spell | Additional proposed spell | Boundary / counterplay |
|---|---|---|---|
| Fire | Ember Dart — brief ranged heat attack | Hearth Veil — limited heat barrier | Avoid unrestricted block grief; fire resistance and fuel apply |
| Water | Flowbind — short movement hindrance | Current Step — brief directional water-assisted movement | Avoid unconditional underwater flight/teleport |
| Earth | Stone Brace — short physical reinforcement | Shard Rise — bounded terrain-like projectile effect | No mass block creation or unlimited permanent stone |
| Air | Slipstream — directional movement burst | Crosswind — push away a narrow incoming threat | No creative flight or universal projectile immunity |
| Light | Lantern Thread — temporary paid illumination | Radiant Screen — obscuration reduction/visibility aid | No automatic healing/holy damage or latent Word revelation |
| Ice | Rime Pin — short localized chill | Frost Guard — brief ice protective shell | No unbounded freezing of entities/blocks or time stop |
| Sound | Echo Pulse — short localized sonic shock | Resonant Marker — detectable temporary sound marker | No arbitrary mind control or free detection of hidden identities |

Each needs a targeting, damage/status, protection and accessibility spec. Reuse original V0.10 effect primitives where technically suitable; no third-party ability assets or exact copied gameplay.

### Suggested martial art families

All are *learned* Force techniques that spend Stamina; exact style taxonomy, unlocks, balance, weapon compatibility and hit priority require review. They should complement weapons and natural physical conditioning, not duplicate spellcasting.

| Family | Technique | Gameplay intent | Boundary |
|---|---|---|---|
| Footwork | **Passing Step** | Short evasive reposition while grounded | No teleport or free invulnerability |
| Footwork | **Rooted Stance** | Resist a bounded incoming stagger while holding stance | No permanent knockback nullification |
| Striking | **Driving Blow** | Timed Force hit with a weapon or barehand; paid on valid execution | No double-counting base weapon damage; distinct from existing Impact |
| Striking | **Returning Palm** | Deflect a permitted close-range blow via timing | Not blanket reflection of spells or high-order authority |
| Weapons | **Edge Alignment** | Weapon-followthrough technique directing impact | Weapon rules still apply; no conjured blade or extra free attack |
| Structure | **Fault Strike** | Concentrated Force on a valid structural target | Protection respected, limited break effects, no mass grief |
| Defense | **Breath Recovery** | Training/rest stance supporting ordinary stamina recovery | No free permanent PP, Tao capacity or combat resource loop |
| Teamwork | **Interpose** | Move into a nearby ally's defensive position in a valid context | No forced ally movement, involuntary stacking or teleport |

Canon circuit mastery names to retain for later worksheets: Cerebrum/Ethereal Mind; Dextera/Mindfield Overflow; Sinistra/Spellblade Surge; Pedes Dextera/Kinetic Casting; Pedes Sinistra/Aegis Core; Stomachus/Overaura Resonance. Their final mechanics are pending Noxys's definitions, not generic class passives.

### Race and creature content

Next authoring track: physiology, inherited traits, ancestry, era-specific availability, use of Tao, senses, growth, evolution/mutation gates, food/habitat, relationship to civilization. Native soul capacity is highly individual; spec ranges are balance proposals, not deterministic HP formulas. Dragon Soul Devouring consumes energy, not metaphysical identity (see pending canon PR #5); souls go to Gaia's artificial sun to recover and reincarnate. No copying powers or automatic soul deletion is implied. Do not insert prebuilt future civilizations.

## 6. Community contributor workshop (proposal)

**Goal:** let willing Eternia players help author, test and create original assets without requiring repository or admin access.

- Lore researchers: collect *Eternia-authored* existing lore and cite where it came from; distinguish memory/interpretation. Noxys is the final canon authority.
- Content designers: submit a Word/ability/race/spell/technique/relic/NPC/creature idea using the short form below; label proposed. We normalize and review in batches, not directly merge or implement every idea.
- Artists: create original pixel art, concept sketches, sound, model/animation rigs and structure blueprints. Contributors identify original authorship, dependencies and permission to use/modify/publish; no recolored third-party pack assets, copyrighted character designs or unverified downloads.
- Builders: create original nature/den/primitive structure concepts or small schematic prototypes in a separate test/creative world. Record footprint, blocks, era fit, performance, provenance. Main server remains player-built and primordial until its history develops.
- Playtesters: install published test JAR on matching isolated profile; report exact version, steps, expected/actual result, screenshots/log excerpt, multiplayer/solo and frequency. No sharing credentials, private player data, logs with tokens, or OP access by default.
- Technical volunteers: small reviewed issues/PRs only if Noxys separately authorizes repo access. Use least necessary permission, separate named branches, no main pushes, no secrets or game/world binaries. Claude reviews code and tests; Noxys approves merges. Initially Discord submissions/issue drafts are enough.
- Community submissions should be treated as proposals; recognize contributors if Noxys and contributor agree. Avoid granting lore, moderator, repository or release authority automatically.

Copy-ready submissions (short enough for a Discord forum):
1. Category: Word / ability / martial art / Magika spell / race / creature / world/structure / art / bug.
2. Name and one-line idea.
3. What it does in Minecraft.
4. Why it fits Eternia (cite lore if known; say unknown otherwise).
5. What powers it / how learned / what it cannot do.
6. Optional sketch, original art, test details; say if using references and identify them.

For art: "I made this, or I have permission to submit it; specify intended licensing/permission for Eternia to use, modify and publish it. This is not automatic acceptance." For bugs, skip invented lore and instead give reproduction steps.

## 7. Delivery and review queue

1. Aristotle compiles existing lore and past Eternia content into worksheets (not blindly import another mod's skills).
2. Noxys answers the few domain decisions that block a batch. Other teammates can brainstorm alternatives.
3. Aristotle updates this design registry and approved canon/decision record; Claude reviews feasibility and implementation dependencies.
4. Claude implements only approved entries on a separate branch with tests. Review grant/source/fuel, target semantics, UI and counterplay; prototypes stay labeled.
5. Community playtests with feedback; Noxys approves balancing/release. Track each status independently and never mark an idea as shipped merely because it is in this document.

Current work: first 10 Word worksheets, 14 Magika spell proposals, 8 martial technique proposals, existing 22 descriptors indexed, community intake template. Next: author small, coherent actual rules and approve a first implementable slice instead of trying to approve all 108 Words together.

No game code, assets, production registry or server permissions changed by this batch. No test JAR issued.