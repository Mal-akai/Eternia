# Eternia — shared open-decision register

Claude’s supplied questions with Aristotle’s answers (project-only; 18 December 2026).

**Status key:** CONFIRMED = already established by Noxys or directly established current direction; PARTIAL = known rule with remaining decision; PROPOSAL = suggested mechanics, not canon or implementation authorization; OPEN = requires Noxys/test/evidence. Only fully established direction is checked. A checked item may identify an existing rule plus nonbinding implementation recommendation; treat every recommendation as provisional. The section 13 status is reported by Claude, not a new verification of V0.10.1.

**Sources:** Eternia_Foundations.md (Library version 8, 175 lines), Eternia_Claude_Handoff.md (current Library copy), the author’s conversation about Tao/Systemus/Word/character creation, and the supplied checklist. When historical notes and the latest author clarification differ, use the latest clarification. No project-private or personal data beyond Eternia.

## First decisions to resolve together

1. Has V0.10.1 actually launched the client and entered a fresh world? Obtain screenshots/logs; no new feature build should be distributed from a stale branch.
2. Soul cap and growth: remove passive elapsed-time max growth, keep safe assimilation and overfill adaptation; choose whether meditation/training affect capacity and if growth has a slowdown. Confirm the kill Tao capture fraction and per-creature initial energy accounting.
3. Death: decide what is actually lost, Tiff’s identity and buyback mechanics, and keep-inventory policy; no loss of the character’s Word by ordinary respawn.
4. Monarch: agree to passive drain floor/cadence versus player-driven conversion and provisional worker rate. Forced attachment itself is settled.
5. Scaling: agree to target pace, HP curve, dragon encounter expectations, and visible aggregate potential; then pilot balance with real players.
6. Set code/document ownership and single source of truth. Keep character creation, Crown/Nth and unapproved mastery/Word effects out of the next foundational build.

---


## 1. Right now (blocks everything)

- [ ] Noxys: Did Eternia_V0.10.1.jar launch to the title screen and into a new world? If it crashed, send the new crash report and latest.log.
  - **OPEN:** User test needed. V0.10 server boot was verified; V0.10.1 client-fix status is reported by Claude in this checklist, not independently tested by Aristotle.

- [ ] Noxys: Once it runs, send screenshots of the J menu (Anatomy, Skill Tree, Resistances, Stats), the HUD, and a dungeon key in hand.
  - **OPEN:** User screenshots needed after the graphical client launches.

- [x] Noxys + Aristotle: Who edits which files while both assistants work on the code?
  - **CONFIRMED (19 Dec):** Claude leads coding/builds; Aristotle leads canon, lore, world/realm design, GUI design and isolated implementation when coordinated. Noxys approves PRs. See docs/COLLABORATION.md and backlog #3. No direct main edits or shared-file conflicts.

- [x] Noxys: Do you want a private GitHub repo as the single source of truth?
  - **CONFIRMED (19 Dec):** Noxys-Black/Eternia is private, created and accessible. GitHub is the shared source of truth; tests and code are tracked in PRs. No game binaries, secrets, private world/player data or unauthorized assets.


## 2. Laws of existence

These are the four rules Aristotle flagged. Everything about scaling sits on top of them.


### Soul growth

- [ ] Noxys + Aristotle: How does max Tao grow? Today it grows only by absorbing Tao safely (20 assimilated Tao → +1 max) and by surviving Tao poisoning. Is that the rule, or do meditation, training or milestones also stretch the soul?
  - **PARTIAL:** Canon: mature souls naturally generate/grow more Tao, absorb energy from their surroundings, and recover through food and sunlight; gradual safe intake stretches capacity, over-saturation damages but may slowly adapt capacity. The latest checklist reports approval to remove passive elapsed-time max growth in Minecraft. Treat food/sunlight/refill as recovery by default, not free max capacity. Meditation can facilitate a real transfer; training earns natural PP, not another copy of Tao. The 20:1 assimilation coefficient and milestone rewards are provisional.

- [ ] Noxys + Aristotle: Is there any natural limit or slowdown to growth (each +1 max harder than the last), or is it linear forever? Humans have unlimited potential in canon.
  - **PARTIAL:** Human growth has no fixed lore ceiling; the water-balloon analogy favors gradual adaptation. Proposal: diminishing growth efficiency or increasing cultivation work at higher potential, with no hard biological cap for humans. Do not limit potential simply because a dragon rank chart ends at 10,000.


### Creature souls and kills

- [ ] Noxys + Aristotle: What sets a creature’s Tao: species, size, age, what it has eaten, its rank? Should a cow, a zombie and a dragon each have a fixed range?
  - **PARTIAL (19 Dec author clarification):** Everything has a soul, including trees and mountains. Capacity varies almost randomly; size is a loose indicator and there are exceptions with infinite Tao capacity. Do not use HP/species/size as a deterministic capacity formula. Finite versus infinite capacity does not establish the available Tao at a particular time. Numerical distributions, starting reserve, growth law and individual/terrain boundaries remain open. A compact persistent record is an implementation proposal.

- [ ] Noxys + Aristotle: When you kill something, how much of its Tao do you get: all, a share, or a share that depends on your sensitivity? Where does the rest go (back to the area, lost)?
  - **PARTIAL (19 Dec author clarification):** Ordinary kills grant only a portion; different methods can gain more. Dragons' Soul Devouring consumes body and soul for maximum extraction; most creatures cannot innately touch/eat souls. Exact fractions are delegated to the balancing team; triggers and detailed accounting need design. Unused/excess Tao goes to Gaia's sun. The metaphysical soul survives extraction and goes to Gaia's artificial sun to regain energy and eventually reincarnate. Keep normal automatic kill reward distinct from direct soul consumption; max capacity is not an extra reward. Proposed energy conservation/deduplication still needs technical design; Gaia's sun is the destination of otherwise unused/excess Tao.

- [ ] Noxys + Aristotle: Do mobs from spawners, eggs or breeding farms have real souls, weak souls or none?
  - **PROPOSAL:** Living creatures should have real souls regardless of source, unless their lore explicitly calls them constructs or soulless. Artificial/spawner and breeder sources must not mint endless rewards: record provenance and give newly created creatures a constrained initial Tao endowment, with farmed rewards heavily reduced. Breeding has a real parental/environmental energy cost. No infant farming loophole.

- [ ] Noxys: Anti-farm rule you approved: repeated kills of the same mob type give less Tao. How fast should it recover: per minute, per day, or per area?
  - **PROPOSAL:** Per-player, per-species recent kill ledger with gradual recovery over a rolling window, not a resettable daily counter or chunk hop. Start with a 30-minute recovery test and diminishing reward after repeated kills; tune based on player hunting and dungeon experience. Reward remains bounded by the creature’s actual transferable reserve.

- [x] Noxys + Aristotle: Can creatures grow stronger by eating or killing, like dragons? Should players see this?
  - **CONFIRMED:** Yes. Dragons and Demonkind attained superiority partly through consuming prey to gain Tao. Native creature growth should matter. Reveal rank or appraisal through Tao sensitivity/ability instead of giving every player omniscient numeric values. Exact AI and visibility remain implementation choices.


### Death

- [ ] Noxys + Aristotle: What happens to a soul when the body dies? What is lost: current Tao, some max Tao, Mana, Stamina, workers?
  - **PARTIAL:** The submitted list reports approval that death costs energy and recovery is possible. Lore: the body forms around the soul, Gaia’s artificial sun sustains the spirit realm and reincarnation; death involves energy cycling. Proposal: ordinary Minecraft respawn loses some Tao capacity to a recoverable escrow, clears/lowers current reserves, and preserves permanent PP/circuits/worker investment unless a genuine soul/Monarch loss event occurs. Death is not a free reroll. Amounts remain open; avoid duplicating lost energy via repeated deaths.

- [ ] Noxys + Aristotle: How exactly does the buy-back with Tiff work? Who is Tiff, where are they, what does it cost in God Coins, and is there a time limit?
  - **OPEN:** Tiff identity, location, price and expiry are not established in the verified Foundations/handoff. Do not invent Tiff’s role as canon. Proposal: death creates a unique recovery claim recording actually lost Tao; Tiff can redeem a claim once for a God Coin price, with configurable fraction/expiry. Never award more than the original loss or create Tao from currency by default.

- [ ] Noxys: Keep inventory on death (as the old server ended up doing), or drop items?
  - **PARTIAL:** Prior server did enable keep inventory (after corpse and amulet concerns); new pack policy is unconfirmed. Recommend keep inventory for early tests so death mechanics can be judged independently, then decide whether to enable item loss.

- [ ] Noxys + Aristotle: Is spiritual injury its own thing (a wound on the soul that heals slowly), separate from losing Tao?
  - **PARTIAL:** Treat spiritual injury as separate from current Tao depletion, capacity loss and ordinary HP damage; the Foundations explicitly calls for this separation. Exact healing and penalties are open. Proposal: a wound limits effective spiritual/physical health until repaired, not an arbitrary negative spendable Tao value.


### Monarchs

- [x] Noxys + Aristotle: What should a Monarch feel like to the player: a trade of potential for faster, reliable power? Right now it slowly eats max Tao (and health) whether the player wants it or not.
  - **CONFIRMED:** Monarch Magikas intentionally hinder the host’s Tao development. They convert Tao fully into workers which improve body or form circuits, yielding structured spells and accessible power in exchange for higher potential. After Systemus returns ordinary souls attach forcibly, not by player acceptance; special Words can prevent or destroy attachment. Native Tao is about ten times as potent on average and follows the Word. The trade-off is not simply a conventional mana class.

- [ ] Noxys + Aristotle: Should the passive drain stop at a floor, slow down, or be replaced by player-chosen conversion only?
  - **PROPOSAL:** Keep forced attachment and the permanent conversion rule, but make passive conversion slow, transparent and bounded by a protected soul-capacity floor, with voluntary extra conversion. Do not silently kill/softlock a new player through perpetual drain. Noxys still needs to confirm whether passive conversion exists and its cadence; the floor in the prototype is not canon.

- [ ] Noxys + Aristotle: What is the exchange rate of Tao into Magika Workers (currently 1 Tao → 10 workers)? Tao is about 10x stronger than refined power in canon.
  - **PARTIAL:** The author confirmed approximately 10x potency for Tao relative to refined power, not a mathematically binding 1:10 worker count. Retain 1 Tao → 10 workers for testing only. Producing workers permanently reduces both current and maximum Tao; refilling Mana does not create workers.

- [ ] Noxys + Aristotle: Which Words block Monarch attachment, and which can destroy a Monarch? Names only; Claude won’t guess from the English meaning.
  - **OPEN:** No specific canonical Word exceptions have been approved. Keep STANDARD/BLOCKED/DESTROYABLE admin test policies; no guesses from English semantics.


## 3. Scaling and the power curve

- [ ] Noxys: What does “scaling” mean to you here: how strong players get compared with the world, how much each point or ability is worth, or both?
  - **PROPOSAL:** Both: a combat/resource curve and ecological hierarchy. Derive HP from max Tao, but damage/defense/movement from physiology, allocated development, skills and gear; equal Tao must not imply equal strength.

- [ ] Noxys + Aristotle: Anchor the curve with the dragon ranks (Wyrmling 1,000 Tao → King/Queen 10,000). Should a player with 1,000 max Tao be an even fight for one Wyrmling? Alone, or with a party?
  - **PROPOSAL:** No automatic even fight. A 1,000 Tao human can have a similar reserve but a dragon has innate anatomy, flight, breath, scales, experience and modifiers. Design Wyrmling as a serious early/mid-game challenge even for equal-capacity hunters, with skill, elemental matchups and equipment making solo victory possible. Dragon 1,000→10,000 ranks were historical design anchors, not the final world scale.

- [ ] Noxys: How long should it take a normal player to reach 1,000, 5,000 and 10,000 max Tao, in hours of play?
  - **OPEN:** Noxys should choose a desired progression pace first (casual players vs daily grinders). Instrument time-to-threshold and tune actual tests; do not hardcode an unapproved hours target.

- [ ] Noxys: Health: stay near vanilla hearts (20–100 health) or grow into big numbers like the old server’s 1,455?
  - **PARTIAL:** Canon: maximum Tao determines spiritual health then physical health; current Tao does not change max health. Existing old-server 1,455 and near-vanilla HP targets are not new-pack approvals. Recommend a configurable bounded numerical HP curve for readability; no necessary 20–100 hard ceiling and no linear HP=Tao mandate.

- [ ] Noxys + Aristotle: Should power grow with diminishing returns (10x Tao ≠ 10x damage), so new players can still matter in a group?
  - **PROPOSAL:** Yes for ordinary combat scaling, not for lore capacity. Limit compounded multipliers, favor additive base modifiers and diminishing attribute benefits. Keep explicit high-order ability mechanics, resistances, specialization and party tactics; conceptual effects are separate and not a universal multiplier.

- [ ] Noxys: Should there be a single visible “power” number (like Tensura’s EP), or only the separate values (Tao, Mana, Stamina, ranks)?
  - **PARTIAL:** The author previously equated overall Tao with the role of aggregate EP/aura, and specifically wants mana and stamina tracked. Recommendation: visible max/current Tao, Mana and Stamina separately; an optional derived Systemus appraisal of total magical/physical potential can be added only when conversion measurement is defined. Never count the same Tao and its converted workers twice.

- [ ] Noxys + Aristotle: The 10,000 max Tao cap and 100,000 storage are safety limits, not lore. What should the real ceiling be, given humans have unlimited potential?
  - **PARTIAL:** No absolute biological ceiling for human growth in canon. Existing 10k/100k values are prototype safeguards. Keep configurable technical limits initially, use overflow-safe arithmetic and staged scaling; later increase through migration after establishing the curve. Dragon ranks are not the universal potential limit.

- [x] Noxys: Do you want Claude to study how Tensura calculates EP and growth from the JAR you sent, as reference for the curve (ideas only, no code copied)?
  - **CONFIRMED:** Reference existing ability and progression behavior for ideas only; do not import Tensura EP logic, code, names, assets or dependency. Noxys explicitly dislikes Tensura progression and power scaling and wants independently tunable Eternia mechanics.


## 4. Skill tree and progression points

Proposal on the table: the six circuit pathways become the six branches, and each branch ends in its canonical mastery technique (Ethereal Mind, Mindfield Overflow, Spellblade Surge, Kinetic Casting, Aegis Core, Overaura Resonance).

- [ ] Noxys: Do you like the six-branch, anatomy-based tree?
  - **PARTIAL:** Anatomy silhouette with independently selectable attributes and circuits has explicit author support. Six circuit pathways are canonical, but the exact six-branch tree proposal is not yet explicitly approved. Recommend anatomy as navigation, separate native and Monarch tree views.

- [ ] Noxys + Aristotle: What do the six mastery techniques actually do in Minecraft? One line each is enough to start.
  - **PROPOSAL:** Use the recovered canonical mapping; proposed game effects: Cerebrum/Ethereal Mind — quicker calculation and spell precision; Dextera/Mindfield Overflow — offensive emission efficiency and control; Sinistra/Spellblade Surge — route a paid spell through a weapon without doubling damage; Pedes Dextera/Kinetic Casting — maintain casting while moving; Pedes Sinistra/Aegis Core — active defensive ward/stability; Stomachus/Overaura Resonance — better aura distribution and ambient draw. These specific effects are not recovered canon; confirm before coding full masteries.

- [x] Noxys + Aristotle: Where do points come from? Candidates: Physical Points from training, Magika Workers from a Monarch, native Tao, and milestone points for great deeds. Which ones, and does each branch take a specific kind?
  - **CONFIRMED:** Natural PP from legitimate exercise; fused PP from Monarch workers permanently embedded in the body; circuits and structured magic from permanently allocated workers (Mana is rechargeable fuel); native Tao users can temper physical development and use Word/affinity expressions. No ordinary shared refundable point wallet. Additional milestone currency has not been approved.

- [ ] Noxys: Milestone points (first dungeon clear, first dragon kill, surviving Tao poisoning): yes or no? Is there a lore name for a mark left on the soul by a great deed?
  - **PROPOSAL:** Use achievements/deeds as qualification and mastery evidence, not free universal points that bypass resources. A first dragon kill can unlock a technique trial or deed title, with its actual Tao reward handled once. Naming a soul mark requires Noxys.

- [x] Noxys + Aristotle: Canon says no respec. Confirm there’s no reset at all, even a costly one, outside special abilities?
  - **CONFIRMED:** No normal respec, even if costly. Author expressly says no normal reallocation. Only authored abilities that legitimately transform stats, genuine Monarch loss (removes dependent development), evolution where defined, and operator testing/reset are exceptions; no refund of permanently spent Tao.

- [ ] Noxys + Aristotle: Should abilities have mastery that rises with use? Can mastery fade if unused?
  - **PROPOSAL:** Yes, mastery earned through meaningful use and contextual success, bounded so spam against a dummy does not max it. No passive decay of earned spiritual/technical understanding by default; can separate temporary practice readiness from permanent mastery. Need author approval.

- [x] Noxys + Aristotle: Does a native Tao user (no Monarch) get a different tree, or the same tree with some branches locked?
  - **CONFIRMED:** Native Tao has no circuits/structured spells, so magical development must differ; physical benefits can be similar. Recommend one anatomy interface with different underlying trees, not a native screen pretending it has locked Magika circuitry. Word expression and native cultivation take the place of spell/circuit mastery.

- [ ] Noxys + Aristotle: What are the 200 circuits for in play: unlock nodes, boost spells, both?
  - **PARTIAL:** 200 anatomical circuits are canonical (Cerebrum 50; five others 30 each). Current prototype invests blocks of five, grants pathway-specific improvements and shows planned mastery. Recommend both qualitative unlocks and finite efficiency/control improvements, not one damage bonus per circuit. Final thresholds and Mana Zone/Soul Sanctum relationship remain open.


## 5. Words, affinity, Enlightenment and Nth

- [ ] Noxys + Aristotle: Which Words can players actually receive? The registry has 41 historical, 60 candidate and 7 test Words; only the 7 test Words roll today.
  - **PARTIAL:** Only seven test identities roll currently: KINDLE, BREATH, SHELTER, MOTION, REVELATION, STILLNESS, MUSIC. Not a final player list. 41 historical and 60 candidates are not rollable until explicit authored definition and review.

- [ ] Noxys + Aristotle: Can two players have the same Word on one server? If not, what happens when a Word is taken?
  - **PARTIAL:** Exact simultaneous identical awakened/Nth Words are normally excluded in one timeline; special alternate-incarnation/multiverse exceptions exist. The seven latent test identities currently may duplicate. Proposal: persistent world ownership for eligible final Words with a compatible alternate choice, no automatic theft or random overwrite; determine when reservation begins (latent or awakened), what death does, and exception policy with Noxys.

- [ ] Noxys + Aristotle: Pick the first batch of Words to define fully (meaning, what it can and can’t do, affinity, cost). Ten is a good first batch.
  - **PROPOSAL:** Start with a deliberately ordinary candidate set for review (e.g. KINDLE, BREATH, SHELTER, MOTION, REVELATION, STILLNESS, MUSIC, GROW, GUARD, MEND). Cross-check catalog status, names and historical ownership first. Keep test descriptors separate from true Word authority. Define exact operations, exclusions, affinity, source, cost and mastery; no production roll expansion until reviewed.

- [ ] Noxys + Aristotle: Elemental affinities: confirm the list and how they interact (the old Light/Dark cycle with buffs, hindrances and immunities), or start fresh?
  - **PARTIAL:** Historical full affinity cycle is already recorded: Light-aligned Fire/Air/Earth/Lightning/Water; Darkness-aligned Ice/Thunder/Acid/Psychic/Poison; restorative Water→Earth→Air→Fire→Lightning→Water; hindering Ice→Fire, Thunder→Air, Acid→Earth, Psychic→Lightning, Poison→Water; immunity pairs Fire/Acid, Earth/Poison, Water/Ice, Lightning/Thunder, Air/Psychic; Light/Dark hinder and restore one another without mutual buff. Preserve distinction between Thunder/Lightning. Confirm old 2×/0.5× and half-cost interactions and contextual immunity semantics before implementing. Force is the martial affinity, not an additional innate default.

- [ ] Noxys + Aristotle: When and how does a player learn their hidden Word? What counts as becoming a True Soul?
  - **PARTIAL:** Word assigned first but concealed in tutorial. A True Soul accesses its Word and can enter spiritual/intangible form in the older canon; humans have easier True Soul access. Exact in-game trigger is undefined. Proposal: identity-specific quests and demonstrated understanding/discipline rather than a raw Tao threshold alone.

- [ ] Noxys + Aristotle: What triggers Enlightenment in play: a quest, a trial, a threshold of understanding?
  - **PARTIAL:** Enlightenment means fully understanding the Word and its conceptual meanings. High capacity alone is insufficient. Proposal: a Word-specific conceptual trial with real demonstrated operations, prerequisite mastery and role-play/achievement evidence. No universal grinding counter.

- [ ] Noxys + Aristotle: Nth Energy: which Tao-to-Nth rate is current (old notes say 1,000:1 and 250:1)? How is it gained and spent, and what does the Crown look like?
  - **OPEN:** Do not choose between 1000:1 and 250:1: both are historical and conflict. Canon distinguishes Nth from Tao and Crown relates to Nth accumulation/authority, but acquisition, conversion and appearance still need confirmation. Keep conceptual authority disabled and do not balance around an unapproved formula.

- [x] Noxys + Aristotle: Can a Word evolve during play? What causes it?
  - **CONFIRMED:** Yes; Word and affinity may change gradually as the soul changes over time. Drastic redefinition can occur through Systemus Ascension (boildown) or Maramusa’s Fusion. Not a standard respec or freely chosen reroll.


## 6. Races and character creation

- [ ] Noxys + Aristotle: Which races can a new player start as in the Chaos era? Human only, or also beastmen, dragonkin and others?
  - **PARTIAL:** Primordial Earth dominants: humans and dragons; beastmen rare, later mutated lineages include elves, vampires and dwarves/giants with historical Titan links. Starting race availability is not finalized. Propose Human as the ordinary baseline, with rare compatible physiologies after exact definitions; no final evolutions as newborn rolls.

- [ ] Noxys + Aristotle: For each starting race: starting Tao, aptitude (physical or magical), innate traits, and how it evolves.
  - **OPEN:** Race tables must be authored separately. Humans have unlimited potential/relative adaptability and more accessible True Soul; bird lineages can fly, ordinary humans/dogs cannot; half-dragons and mutation lineages have real intrinsic traits. Do not invent uniform aptitude, starting Tao or evolution rules.

- [ ] Noxys + Aristotle: How do mutations work in play (human → elf, elf → vampire, dragon-heart graft)? Quest, ritual, exposure?
  - **PARTIAL:** Known lineage rules: elves are magic-mutated humans; vampires are blood-mutated elves; dragon-heart graft is a previous gameplay proposal. Recommend lineage-specific exposure/ritual/surgery/ability conditions and explicit resource cost, rather than generic evolution menu. Exact triggers await review.

- [ ] Noxys: The three wishes (race, starting ability, background): confirm the idea, how many options per wish, and whether the player can reroll.
  - **PARTIAL:** Noxys proposed three wishes (race, ability, background) in place of old challenge questions. Word is assigned first; curated options must respect soul and actual racial intrinsics. The wish counts and reroll rules are unapproved; recommend 3–5 meaningful options only when compatible, no normal reroll unless admin reset for testing.

- [ ] Noxys: The White Room: should the player arrive there on first join, or only after Systemus returns?
  - **PARTIAL:** Narrative canon: the One grants humanity Systemus again after the tower wish; White Room is the Systemus tutorial. Recommendation: trigger it on the return/first post-return onboarding, not universally before the return. Handle existing players as well as later joins. Needs confirmation.

- [ ] Noxys: Should players without Systemus (before the tower event) get any character creation at all?
  - **PROPOSAL:** Pre-return native souls must remain playable, without a fake Systemus menu or Monarch. They still possess identity/affinity and can have physical/racial traits; no Systemus wish tutorial until return. Natural birth/choice UX before that event awaits Noxys.


## 7. Combat, damage, resistance and anti-magic

- [ ] Noxys + Aristotle: Which damage types exist (physical, each element, Force, spiritual, conceptual)? Should each have its own resistance?
  - **PROPOSAL:** Separate physical damage (subtypes where meaningful), Force technique source, the authored elemental affinities, spiritual injury, and conceptual operations rather than a universal bypass type. Each ordinary type may have resistance; conceptual authority uses its own compatibility/priority rules and spiritual wounds use a distinct treatment. Tao poisoning should not train generic resistance.

- [ ] Noxys + Aristotle: Learned resistance caps at rank V (50%). Confirm, and confirm nullification only comes from Systemus, evolution or abilities.
  - **PARTIAL:** Exposure earns resistance over a long time; nullifications normally come from Systemus/evolution/abilities. Rank V/50% is prototype, not final confirmed percentage. Noxys also floated exceptionally long natural immunity; recommendation keep that disabled until explicitly approved and establish separate nullification provenance.

- [ ] Noxys + Aristotle: Anti-magic: what are the kinds (drained area, disrupted circuits, nullified casting) and their names?
  - **PARTIAL:** Canon: ambient depletion reduces mage recharge, anti-magic fields differ based on what happens to the energy. Proposal labels only: Depletion (reservoir exhausted), Disruption (circuits/flow obstructed), Suppression (casting/affected expression barred by an authored power). Do not equate all three; reserve and affinity/source rules must distinguish Mana, ambient Magikas and Tao. Official names TBD.

- [ ] Noxys + Aristotle: Healing: which sources exist (food, Tao, spells, hospital), and does anything heal spiritual injury?
  - **PARTIAL:** Natural energy recovery comes from food/sunlight/ambient absorption; these refill current Tao. Physical healing, charged spells and hospital care can provide appropriate HP repair. Spiritual injury should require spiritual-specific recovery, not ordinary food/potions; exact sources and rates not established.

- [ ] Noxys: PvP: same rules as PvE, or a separate balance?
  - **PROPOSAL:** Same underlying rules and costs in PvE/PvP; configurable server protections/encounter tuning, not separate hidden lore laws. Explicit PvP-only balance changes require documented approval.

- [ ] Noxys + Aristotle: Martial arts: which fighting styles come first, and what does each do with Stamina and Force?
  - **PARTIAL:** Existing tested prototypes Stride and Impact spend Stamina; Force techniques stack with weapon properties and are effective against structures. Proposal next: Guard (timed defensive stance), Step (directional footwork) and Surge/Strike (paid weapon technique), only after shared ability engine. Keep distinct training and effects; names not canon.


## 8. Rune writing (replaces enchanting)

- [x] Noxys: Should the old reincarnation sigil system be reused for drawing runes, or should Claude design a new drawing system? Send any notes or screenshots of the old one.
  - **CONFIRMED:** User explicitly wants actual interactive rune drawing, inspired by the older reincarnation sigils. V0.4+ already implements original traced glyph patterns, server validates sessions/patterns/eligibility. Reuse our own implementation and authorized source/visual references only; do not copy third-party code/assets or remake their exact sigils.

- [ ] Noxys + Aristotle: What can runes do: everything vanilla enchantments did (Sharpness, Protection, Efficiency…) under new names, or only Eternia-specific effects?
  - **PROPOSAL:** Support the useful vanilla functions (weapon damage, protection, tool efficiency) through authored Eternia runes, plus spell seals and unique effects. Do not reproduce the vanilla enchanting lottery. Distinguish passive stat inscription, charge-bearing cast, and conditional triggers.

- [ ] Noxys + Aristotle: How are new runes learned: books, teachers, research, discovery?
  - **PROPOSAL:** Teach via rune books, qualified craftsmen/teachers, ruins and experimentation with known strokes; mastery unlocks stronger patterns. No automatic skill grant from an unrelated Word or uncapped guessing reward. Sources and exact progression TBD.

- [ ] Noxys + Aristotle: What limits a rune: rune level caps, number of runes per item, cost per use, durability?
  - **PROPOSAL:** Limits by material/surface capacity, inscription quality, authored rune tier and compatible slots; active effects consume paid stored energy or wielder fuel. A passive structural rune may behave differently. No free infinite magic, no stacking conflicting runes through duplicate copies, and explicit crafting ability caps.

- [ ] Noxys + Aristotle: Can native Tao users write runes, or only Monarch users (current rule: Monarch only)?
  - **PARTIAL:** Current rule: structured spell/rune-writing path is Monarch/Magika-gated, as Tao does not have structured Magika circuits/spells. Native souls may use externally charged seals/artifacts; future authored Tao inscription abilities could provide an explicit exception, not normal universal crafting.

- [ ] Noxys: Vanilla enchanted books and loot: remove enchantments from loot, or convert them into runes?
  - **PARTIAL:** Vanilla XP enchanting replaced by rune writing per prior decision/list. Recommendation: suppress enchanted-book/enchanted-loot acquisition for native Eternia progression and generate appropriate rune scrolls or inscriptions instead. Keep conversion explicitly opt-in for imported items; avoid silently destroying valuable inventory.


## 9. Equipment and accessory slots

Proposal: Eternia gets its own accessory slots built in (no Curios needed), with optional Curios support once an official 26.3 version exists.

- [ ] Noxys: Which items need slots? Known so far: Miner’s Helmet, Lapidary Glasses, dragon wings. Add rings, amulets, relics, belts, capes?
  - **PARTIAL:** Known equipment: Miner’s Helmet, Lapidary Glasses, dragon wings; later relics, amulets, rings etc make sense. Recommend native accessory inventory that survives save/load/drop policies, no dependency. Exact slot set awaits Noxys.

- [ ] Noxys: How many slots and which kinds (head, back, neck, two rings, belt)? Or should slots follow the anatomy regions so the body itself is the equipment screen?
  - **PROPOSAL:** Use the anatomy UI as the equipment display with discrete slots: face/eyes (glasses), head accessory (helmet, decide armor conflict), back (wings/cape), neck, two hands/rings, waist. Avoid a mandatory separate key; prevent duplicate-equipment application. Start with minimum slots needed.

- [ ] Noxys + Aristotle: Can slots be earned or race-based (a bird beastman’s back slot for wings)?
  - **PROPOSAL:** Physiology governs slots and native traits — wings on a bird lineage already have a physical source of flight, not a free second equipment slot. Some anatomy can prevent incompatible equipment; do not make generic inventory expansion a respec or reward without lore.

- [ ] Noxys + Aristotle: Soulbinding: can equipment be bound to a soul so it can’t be stolen or lost on death?
  - **PARTIAL:** Soulbinding is an existing intended mechanic from legacy amulet/ItemStudio discussions. Exact restrictions not fixed for unified mod. Proposal: explicit owner-bound property with permitted transfer, loss and recovery behavior, server validated; no automatic universal unstealable loot.

- [ ] Noxys + Aristotle: ItemStudio: who may create or edit items (admins, smiths, specific abilities), and what are the limits for each?
  - **PARTIAL:** Author explicitly wants the admin ItemStudio ability with very high configurable item values and lesser crafting versions with caps/field restrictions. Reuse one item transaction system with admin permissions and audit, normal crafting abilities restricted by authored capabilities/material/energy. No unrestricted player NBT, arbitrary command execution or normal ability that bypasses caps. Name and tiers TBD.


## 10. UI and art direction

- [ ] Noxys: Upload the Excalibur pack ZIPs you use (and Dragonkind’s textures if different). Claude studies the style and draws original art to match; Excalibur’s own art never goes into the mod.
  - **OPEN:** Noxys must upload the reference packs or identify authorized originals. Use original Eternia art and avoid copying reference assets.

- [ ] Noxys: Dungeon keys: confirm tier metals (iron → bronze → silver → dark steel → gold?) or swap in lore metals (magisteel, orichalcum…).
  - **PROPOSAL:** Prefer lore metals when the ore/crafting progression defines them. For early prototype, familiar tier silhouettes/colors while preserving gem rarity recipe and permanent IDs; no unapproved tier metal lore.

- [ ] Noxys: Keys flat (like Excalibur items, recommended) or chunky 3D in hand?
  - **PROPOSAL:** Flat but well-shaded pixel item sprite with distinct tier silhouettes and recognizable key shape; no chunky model unless Noxys prefers it.

- [ ] Noxys: What bothers you most about the current menus: the look, confusing layout, too many numbers, or too many commands instead of buttons?
  - **OPEN:** Noxys must identify the main friction after client playtest. Existing stated preference: immersive and useful information, clickable anatomy, avoid unneeded text and keybinds.

- [ ] Noxys: Which mod menus do you like the feel of? Screenshots help more than names.
  - **OPEN:** Screenshots/reference selection from Noxys.

- [ ] Noxys: HUD: what must always be on screen (Tao, Mana, Stamina, health), and what can hide until needed?
  - **PARTIAL:** Author explicitly wants rechargeable Mana and Stamina tracked, as well as Tao; health still matters and is based on max Tao. Recommendation: concise health + Tao, Mana only while relevant (Monarch users), stamina visible when active/low, detailed raw values in J or configurable toggle. Exact style needs playtest.

- [ ] Noxys: Should Systemus have its own voice and screen style (like a game system window), separate from the character menu?
  - **PROPOSAL:** Distinct Systemus voice and simple system notices; native character/anatomy UI should not imply Systemus is active. The White Room has separate original visual direction. Noxys confirms voice/tone.

- [ ] Noxys: How many keybinds are acceptable? The handoff says to avoid extra keys.
  - **PROPOSAL:** J for main character/menu navigation; configurable cast/technique controls and context interactions. Prefer a few consistent bindings over one bind per ability. No forced conflict with Minecraft defaults.


## 11. Dungeons, economy, Glory and NPCs

- [ ] Noxys + Aristotle: What are dungeons in the lore: where do they come from, and why do keys open them?
  - **OPEN:** Dungeon and keys exist mechanically but verified references do not establish their true cosmological origin. Do not invent a canon origin. Proposal: energy-rich sealed spaces keyed to gems and controlled entry, pending what realms/dungeons really are.

- [ ] Noxys: Are the five dungeon themes (Crypt, Ossuary, Dormant, Lush Grotto, Webbed Depths) the final set? Any to add?
  - **OPEN:** Five themes are current content, not a final list. Test them before expanding. Noxys chooses canon dungeon families.

- [ ] Noxys + Aristotle: What should dungeon rewards be, given Tao, runes and gems now replace XP and enchanting?
  - **PROPOSAL:** Tao from actual encounter souls with energy-conserving capture; gem/material rewards, authored rune patterns/seals, relic components, equipment, achievements and challenge-based Glory if approved. Reward structure should scale with threat and party participation; key recipes consume actual materials. No duplicated XP substitute.

- [ ] Noxys + Aristotle: Money: God Coins (Glory), copper/iron/gold coins, or both? What is each one for?
  - **PROPOSAL:** Separate ordinary economy (metal coins/commodities) from Glory/God Coins as exceptional divine or challenge-based rewards if Noxys approves. Keep currency separate from raw Tao unless a specifically authorized transaction transfers existing energy. No lore-established exchange rates.

- [ ] Noxys + Aristotle: What is Glory in the lore, and how is it earned besides coin flips and challenges?
  - **OPEN:** Native Glory ledger, coin flips and challenges are implemented; the full lore definition, non-wager earnings and relationship to divine power are unverified. Noxys to define.

- [ ] Noxys + Aristotle: Avalon NPCs: which jobs come first (trainer, hospital, smith, bounty board, Tiff)? What does each do for a new player?
  - **PROPOSAL:** Start with hunter/trainer (combat/dragon guidance and training), smith (crafting/runes), hospital (recovery), bounty board (meaningful hunts). Add Tiff only when identity and death recovery rules are confirmed. Existing Avalon church/hospital, tavern and war room provide setting; use original NPCs.

- [ ] Noxys: How should the Systemus return event happen: still an admin command, or a real tower ritual players complete?
  - **PARTIAL:** Canon story: humans erect tower and wish for order, salvation, protection and a new age; The One grants Systemus again. Current admin return command is an operator test/tool. Proposal build a real collective tower ritual later with server-authoritative activation and admin override; no premature implementation.


## 12. Legacy modules and order

- [ ] Noxys: Rank the modules to bring into Eternia: Dragonkind, Sacred Relics, Dap Your Brothers, Genesis (worldcrafting), Highrealm, Phantasm Relics, Bossbox, Spells, ApexPredators, Primal.
  - **PARTIAL:** User previously prioritized Dragonkind, Sacred Relics and Dap compatibility as initial consolidation; foundational Tao/ability systems are explicitly first. Suggested dependency order: core → native creature souls/ecology and Dragonkind → relics and materials → reusable spells/runes/martial ability engine (start infrastructure early) → Dap/social → realms/worldcrafting and boss/ecology content as canon becomes defined. Final order among other named legacy modules not approved.

- [ ] Noxys: Which of the Everwilds JARs you sent (Bossbox, Highrealm, Phantasm Relics, Twilight coexist) are your own work, and do you have their source code?
  - **OPEN:** Do not assume ownership from JAR possession. Inventory exact authorship, license, source and permission per module; Noxys provides any missing evidence. Reuse only permitted assets/code; independently implement desired functionality otherwise.

- [ ] Noxys: Which old textures, models and sounds are yours to reuse, and which came from other people?
  - **OPEN:** Asset rights audit required; keep a provenance manifest. User-owned/authorized materials can be reused; third-party textures/models/sounds cannot be imported without rights.

- [x] Noxys: Should old 1.21.1 worlds ever be converted, or does Eternia start fresh on 26.3?
  - **CONFIRMED:** Brand-new 26.3 modpack and server, fresh world. Noxys granted freedom to choose version/loader; chose 26.3 NeoForge Java 25 and approved fresh direction. V0.9 remains 1.21.1 fallback; no cross-version world migration promised.

- [x] Noxys: Will the server run other mods alongside Eternia (performance, maps, QoL)? Claude will make sure nothing conflicts.
  - **CONFIRMED:** Yes, the intended contract is one standalone Eternia mod until additional useful mods are needed, then optional performance/maps/QoL etc. No required third-party gameplay dependencies. Test Eternia alone first and verify any later additions for conflicts.


## 13. Already decided (as supplied by Claude)

| Decision | Reported status |
|---|---|
| Eternia is one mod for Minecraft 26.3, NeoForge 26.3.0.119, Java 25; no required third-party mods | Approved |
| Remove passive time-based soul growth (+1 max Tao every 15 minutes) | Approved, not built |
| Repeated kills of the same mob type give less Tao (anti-farm) | Approved, not built |
| Vanilla enchanting stays off; rune writing replaces it | Approved, in place |
| Optimise throughout; move player data out of the single world save | Approved, design pending |
| Death costs energy, with a way to recover it (e.g. buy back from Tiff with God Coins) | Approved idea, design pending |
| Order of work: build content first, then fix and polish systems, optimising along the way | Approved |
| Dungeon keys get new art in the Excalibur style | Approved, waiting on reference pack |
| Mining gear needs equipment slots again (Curios-style) | Approved, design pending |
| Client startup crash fixed in V0.10.1 | Built, waiting for test |

## Safe implementation queue (recommendation, not a new approved release)

After client stability: audit existing state and data storage; move toward server-authoritative persistent soul/creature identity and conservation-ledger events. Use a versioned player store with atomic writes/backups and safe migration; do not wipe existing saves blindly. Remove passive time growth and add anti-farm accounting according to the decisions above. Validate spawn provenance, duplicate kill events, death/recovery idempotency, reserve bounds and native/Monarch separation. Make arbitrary tuning constants configurable. Do not extend the rollable Word pool, create character creation, or implement conceptual/Nth abilities until their actual rules have been approved.

## 14. Author decisions — 19 December 2026 (supersedes conflicting earlier proposals)

- [x] **CONFIRMED:** The Nether is the Underworld; it is treated as below the Overworld, with bedrock separating the layers. Spiritkind occupy the below-surface environment. This does not make historical Hell/Tartarus kingdoms present in the primordial era. Actual traversal and rules are open.
- [ ] **PARTIAL:** The End is Noxys's current suggested Ascended Realm mapping. Confirm when elaborating its cosmology and access. No automatic travel or Ascension trigger is yet approved.
- [x] **CONFIRMED:** Start fresh worlds primordial; players build civilizations themselves. Each multiplayer server creates its own timeline/history. No default generation of already-built later settlements. Exact natural structures and primitive terrain details remain design questions.
- [x] **CONFIRMED:** All existence has a soul, including mountains/trees. Soul taxonomy: Ego (personality, memories), Spirituality (will, desires, alignments), Body (abilities, Words, powers and the form the soul takes). Body as soul aspect is not the same as flesh. Canon does not specify how aware nonliving souls are or the per-object boundaries; no per-block reward implied.
- [ ] **PARTIAL:** Size is an approximate capacity clue, not a formula. Individual capacity is highly variable; some trees/mountains/creatures can have infinite capacity. Infinite max is not confirmed infinite current, health or loot. Decide initial current and finite/exceptional generation policy, possible soul sensitivity, and energy replenishment before implementing production creature/terrain soul economy.
- [ ] **PARTIAL:** Ordinary kills give a portion of Tao, specialized methods give more. Dragon Soul Devouring consumes physical body and soul for maximal energy recovery; most creatures cannot innately consume/touch souls. Exact capture fractions are delegated to the balancing team and should be configurable/playtested; all unused/excess Tao returns to Gaia's artificial sun. The devoured soul itself survives and follows the reincarnation cycle; no automatic ability theft or unrestricted devouring.
- [x] **CONFIRMED:** Upon death, the metaphysical soul travels to Gaia's artificial sun to regain energy and eventually reincarnate. Dragon Soul Devouring consumes energy, not the metaphysical aspects of the soul; it does not permanently destroy the victim's existence. Unused/excess Tao returns to the artificial sun; precise accounting/rates remain design work.
- [ ] **OPEN:** Reincarnation timing, what memories/aspects survive into a new incarnation, how the artificial sun debits and supplies energy, and the lore reason for why some beings respawn and others do not. Ordinary player respawn mechanically loses energy but retains inventory; no automatic identity erasure or permanent soul deletion.
- [x] **CONFIRMED — Gaia's artificial sun (further clarification):** It is the battery for unused/excess Tao. Gaia uses it to maintain her powers and the realms, and to make Magikas. Spirits guard it in the Spirit Realm (Earth's magical side). Humans generate Tao naturally; under the established Systemus/Monarch restriction, Monarchs feed on it and unwanted excess returns to the sun. Preserve pre-Systemus and authored Word exceptions. The Spirit Realm's exact Minecraft realm/dimension mapping, usable reserve versus redirected excess, and any ambient release remain design questions.
- [x] **CONFIRMED — numerical balance delegation:** Noxys explicitly delegates numerical scaling and balance (including extraction percentages) to the balancing team. Keep configurable, adjustable playtest values; do not ask the creator to supply routine numbers. Continue to request approval when a new mechanic changes canon or foundational progression, not when simply tuning a coefficient.
- [x] **CONFIRMED — origin of infinite capacity:** Usually nepotism/patronage or a grant from another being; exceptionally rare spontaneous cases arise from a Word or from an entity being a phenomenon. Not a default species/rank or ordinary anomaly perk. Specific grant/Word permissions and procedural implementation require authoring; rarity and numerical tuning are delegated. Do not infer infinitely usable Tao or unlimited harvesting.
- [ ] **DESIGN OPEN:** How spendable reserves and body health behave for infinite capacity; use safe bounded interim representation and do not grant automatic infinite current or HP.
- [x] **CONFIRMED — ancestral dragons' nature:** Original Light dragons are peaceful, heal and grow things, and are seen as good. Darkness dragons seek to consume/eat and spread darkness, opposite to Light. Claude relayed prior author direction in #11 that other dragons are offshoots of the Light and Darkness lineages; first build those two, not Inferno-first. Specific habitats, attack effects, individualized temperament, offshoot inheritance and terrain propagation constraints remain open for design. Use native shared systems and original art. Numerical tuning is delegated.

See the dated section in Eternia_Foundations.md for full wording and design boundaries. World task #4 and engineering backlog #3. The answers are author-confirmed where indicated; no source-code implementation or balance formula is approved by this documentation change.

## 15. Author decisions — player lifecycle and Monarch interactions (19 December 2026)

- [x] **CONFIRMED:** Ordinary Minecraft player death loses energy while keeping inventory. Specific reserve/capacity loss, recovery and balancing remain design work; do not equate respawn with a new metaphysical reincarnation until the lore reason is resolved. 
- [ ] **DESIRED / PROPOSAL:** A separate pickpocketing system could permit player theft or looting without requiring inventory drops on death. Design server rules, requirements and anti-exploit protections; do not interpret as unrestricted item theft.
- [x] **CONFIRMED:** A person usually becomes a True Soul when they shed Systemus's trappings, recognize their nature as a soul, and unlock the use of their Word. Word mastery follows understanding of its meaning and reach. Do not activate direct Word authority just because a latent Word is assigned. Exact early compatible expressions, exceptional paths, Nth and mastery mechanics remain design work.
- [x] **CONFIRMED:** Natural beginning without Systemus. Systemus will be implemented; its own onboarding/character creation must be era-aware and not forced in a dormant world. White Room, starter choices and exact timing remain design work.
- [x] **CONFIRMED direction:** Rebuild the gameplay functions served by Tensura spiritual damage and related systems in Eternia natively. No old code/assets/gameplay dependency. A distinct spiritual damage/recovery spec and migration call-site inventory remain necessary; damage types and status behavior should share one native combat engine.
- [x] **CONFIRMED:** Monarch exceptions are functional/capability-based. Ketsu's soul breaks its connection; Cain shattered the connection; Mahō transferred his away; Jinrui oversaturated/exploded his. Deliberate interference can take many forms; accidental nonattachment arises from incompatibility or a soul preventing attachment. Do not assume an entire Word or every holder always blocks/destroys a Monarch. Preserve distinct state transitions and ownership/conservation. Shared capability/attachment operations are proposed; exact grant, cost and recipient rules remain open.
- [ ] **OPEN:** Explain respawn vs reincarnation in lore, and decide what energy is forfeited/recoverable at respawn. No additional author-provided balance numbers needed.

See #14 for implementation direction, #7 for Word authority, #12 for migration mapping, #13 for creature souls. No gameplay code was changed by this record.
