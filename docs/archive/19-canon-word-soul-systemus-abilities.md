# CANON: Word > Soul Ability > Systemus Ability — multi-skill kits and near-divine authority

_Archived from GitHub issue #19 on 23 Dec 2026 (GitHub cleanup requested by GOD/Noxys). The discussion is preserved here as reference; open work from it is tracked in the master backlog (#1)._

## Canon decision — Noxys, 20 Dec 2026
**Word → Soul Ability → Systemus Ability → individual skills/actions.** The first three are the power hierarchy; a skill is an individual use within an ability, not a fourth source of divine power.

- A Word is the pinnacle: the verb itself, direct conceptual authority, near-divine **within that domain**. A fully understood Word is not merely a powerful spell or a collection of its former Soul Abilities. Its holder can use the entire supported concept, including all of its lesser branches and uses inaccessible to ordinary abilities. Word revelation must unlock a qualitatively higher authority, not just bigger damage/radius/duration on a preset button.
- A Soul Ability specializes in one portion/interpretation of its Word. It is a coherent **suite of multiple skills**. Example: a HIDE-derived Invisibility ability may enable self-concealment, conceal another, and conceal objects. Each is a skill/action of the same ability, not three independent Soul Abilities. **Soul Abilities are linear and fixed to their actual intrinsic capabilities:** the soul can only do what it genuinely possesses. Mastering their use does not create unsupported branches or give Systemus assistance. Player-chosen development under Systemus can be more flexible; see the clarification below.
- A Systemus Ability expresses a more restricted packaged version of that power through Systemus. It should also contain multiple related skills as it develops, with **lower potency but potentially broader practical versatility** than its Soul Ability source. Systemus supplements information, activation and costs; this makes its abilities more accessible and easier to level. The system is a safety/training layer, not a source of stronger intrinsic authority. Do not turn every generic learned Magika or Force technique into a Word ability; these are separate training systems.
- Noxys's illustrative comparison: abilities cover roughly 25% of a Word's potential; the Word opens the remaining potential plus the earlier uses. **Interpret as breadth/authority, not a hard-coded 4× damage/cost multiplier or a measured 25/75 resource split.** No new numerical balancing constants are canon. Scale costs, cooldowns, targets, range, resistance and progression separately as playtest tuning.
- Hidden Word assignments remain hidden; earned Systemus skills may work before Word revelation without exposing the verb. Direct Soul Ability access follows the Ascended Realm transition clarified below; do not infer access merely from Tao thresholds. True Soul/Enlightened growth is understanding/mastery of conceptual authority, not a ceiling of three preset skills. Expand supported server-authoritative operations progressively rather than promising arbitrary code/free-form natural language. World uniqueness stays in force.

## HIDE vertical slice (concrete example; advanced operations illustrative, not yet approved as exact mechanics)
| Source | Conceptual extent | Skills/actions |
|---|---|---|
| Systemus Ability — Camouflage (draft name) | Assisted, lower-potency concealment training; can offer more convenient or diverse applications | guided targeting, self-camouflage, stationary concealment, short ally concealment as learned |
| Soul Ability — Invisibility | Broad optical invisibility | conceal self; conceal another; conceal carried/worn items or a separate object; maintain/reveal selected targets; develop group/area coverage |
| Word — HIDE | Authority over concealment rather than only optical invisibility | all optical skills, hide a presence, sound, traces, energy signature or spiritual perception; eventually hide places or other supported information from eligible observers. Use typed scope/target/observer/channel controls. Conceptual counters (e.g. REVEAL, stronger relevant authority) rather than a mundane potion seeing through everything. |

These are examples of semantic reach, not a final permission to delete knowledge, modify minds, hide entire worlds, bypass protection/consent, or make arbitrary teleportation. Hiding transit from observers does not itself grant teleportation; movement needs its own valid mechanic. Godlike authority is domain-specific, not arbitrary omnipotence.

## Existing progression implementation audit (20 Dec; branch claude/progression at 4caac4285bf3667af3e7a647b204373ebc92839b)
HIDE has Unseen (vanilla invisibility + mob aggro reset at Enlightened), Shadowstep (teleport behind target), Vanish (invisibility + speed + aggro reset). These are useful **prototype skill effects**, not a complete divine Word. Shadowstep's teleport/speed do not follow inherently from HIDE; reclassify or require a separate authorized movement mechanic. RESONATE has Pulse/Harmony/Shatterpoint, which are distinct starting uses but do not represent complete resonance authority. Preserve existing effects where appropriate, map them into the proper source/ability/skill hierarchy, then extend semantic coverage. Do not merely inflate durations or damage.

## Implementation acceptance
- [ ] Model stable Word identity → actual fixed Soul Ability lineage → Systemus-accessible training kit (where explicitly authorized) → skill IDs and supported operations; retain saved IDs or deterministic migration. Provenance must be explicit.
- [ ] Every designed ability kit has multiple meaningful skills (real operations, not filler names, stat-only upgrades, or identical targeting variants alone); compatible skills unlock as character develops. Do not expose hidden Word or future discoveries early.
- [ ] Use direct authority menu/context action for awakened Words, not just one cast per kit. Allow targeted operations beyond the Soul Ability specialization; Word authority supersedes lesser access where relevant. Preserve all existing valid player progression.
- [ ] Implement HIDE as the first complete tier proof: self/other/object concealment differentiated and visibly testable, with an actual Word-only non-visual channel using shared perception hooks as feasible. Vanilla invisibility alone cannot pass the Word acceptance test; never claim unsupported channels are working.
- [ ] Audit every one of the current 41 Word kits against the same hierarchy while building content: label each existing expression as a skill, group coherent Soul/Systemus kits, identify genuinely Word-only semantic operations and implement gradually. RESONATE support/offense/defense remain earlier canon examples (#7).
- [ ] Server validates source, ownership, stage, learned skill, range, target permissions, cooldown and resource cost. Test legitimate attempts and rejected unauthorized targets; no security/PvP bypass via client. Word identity remains unique within a world.
- [ ] Playtest same concept at all three tiers (not simply HP/damage); Systemus should be easier, more convenient and more versatile but less potent; Ascended Soul Ability should be stronger and more genuine but restricted to its actual capabilities; newly awakened Word feels decisively more powerful, while meaningful discovery/mastery continues. No arbitrary blanket immunity or universal negation.
- [ ] Ask Noxys only for actual canon blockers; balance numbers provisionally. Coordinate with existing progression PRs/branch and batch changes to conserve GitHub Actions minutes.

Related: #7 (direct conceptual authority and branching), #37 (Codex/Arts design), #41 (new learned Arts and visuals). This clarification supersedes treating the current three-expression Word kits as complete Words.

## Superseding canon clarification — Systemus as training wheels (Noxys, 20 Dec 2026)
**Soul Abilities are linear; Systemus Abilities are flexible teaching tools.** A Systemus Ability supplements the user's information/knowledge, activation and costs, so it is easier to use and level, more video-game-like, and can offer assisted applications the user cannot reproduce unaided. In exchange, it is less potent than the real Soul Ability. Systemus is deliberately a safe practice version of genuine soul power (Noxys's analogy: a Nerf blaster instead of the real thing).

Upon **ascension to the Ascended Realm**, Systemus removes the training wheels and the player gains their actual Soul Ability. Their prior training should teach them how to use it. The ability is now substantially more potent, but more limiting: only actual fixed capabilities, no Systemus-supplied interpretation, activation or cost supplementation by default. A trained character should understand real activation rather than retain every assisted skill automatically. A Soul Ability can contain multiple fixed skills, but cannot do arbitrary things outside those capabilities simply because a related Systemus skill existed. The Word remains above both, providing direct conceptual authority once understood. 

### Implementation implications
- Distinguish **potency** from **flexibility/ease of use** in data and UI; do not equate greater intrinsic power with more action buttons at every tier. No automatic linear percentage scaling of damage or costs.
- Systemus owns tutorial feedback, accessible activation, assisted costs/knowledge and safe skill progression. Keep a source/provenance mapping from every simulated technique to its genuine soul counterpart (where one exists); show what is assisted and what is intrinsic. Not every simulated convenience transfers on ascension.
- On ascension: transition from assisted kit to actual Soul Ability, preserve learned knowledge/mastery where compatible, remove assistance, present fixed available skills, and communicate what changed. Avoid irreversible implementation or forced resets until actual transition conditions/saving rules are settled. Do not silently interpret entering the End dimension alone as ascension or conflate the provisional Tao-based Word reveal thresholds with Ascended Realm eligibility. Ask Noxys if these mechanics need a canon decision.
- Prior statements treating Soul Abilities as branching or Systemus Abilities as necessarily narrower in practical usability are superseded by this correction. Existing Word kit audit remains required.

---
_Moved from the private archive (originally #42, opened 2026-12-20)._

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-20 13:49 UTC:_

Noxys has now defined ascension in #43. Forced ascension is about world-scale capability plus meddling god-like interference, never raw strength/Tao alone. Primordial world has no High Realm; it can emerge later. First ascension routes directly to Ascended absent that realm, or half-ascends via an intermediate realm with one wish if present. Full ascension sheds Systemus assistance. Conquering Ascended Realm ends EARLY game; True Soul is later, after independent mastery. Do not represent 350 Tao as actual metaphysical True Soul or call three low-level expressions divine Word authority; treat prototype unlocks as provisional / reclassify without wiping progression. See #43 for tests and unanswered implementation details.

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-20 15:01 UTC:_

**Noxys decisions (20 Dec, relayed by Claude):**
1. **Word revelation timing:** players should know their Word **by the time they reach the Ascended Realm**, and especially by the time they pass through a High Realm if one exists. So revelation happens during the Mortal phase (or at the latest at half-ascension), never after full ascension.
2. **Approved and merged:** #40 (Words are verbs) and #44 (item metadata). Noxys: Words are verbs/action words; very rare special cases may be nouns or adjectives, but those are not needed now.

**Claude's implementation status (`claude/progression`, PR #33):**
- Merged main into progression. RESONATE is folded into ID 6, 1021 is gone, and the `claimed()` uniqueness check now canonicalizes legacy keys. The 41 verbs with kits stay rollable. BREATHE, SHELTER, PROPEL, UNCOVER and STILL are **not rollable** until they have kits; please write kits for them.
- Merged #41 into progression.
- Stage labels renamed **Hidden / Awakened / Attuned** (no more True Soul / Enlightened at 350 / 1,500 Tao). The current 3-ability kits are treated as the provisional **pre-ascension Systemus layer** of this issue.
- **Next from Claude:** the HIDE vertical slice as specified here (self, other and object concealment; a Word-only non-visual channel), then the kit audit. Aristotle: your proposed HIDE skill list, as data (IDs, stage, what each does in the building blocks), would speed this up.

---
_Generated by [Claude Code](https://claude.ai/code)_