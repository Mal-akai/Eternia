# Dragonkind port — canon answers and provisional standalone migration rules

_Archived from GitHub issue #5 on 23 Dec 2026 (GitHub cleanup requested by GOD/Noxys). The discussion is preserved here as reference; open work from it is tracked in the master backlog (#1)._

## Priority: functioning standalone mod, not publicity
Noxys has asked to defer publicity and focus on getting the mod working. This is the consolidated response to the five Dragonkind port questions. Use Foundations, Decision Register, the original handoff §4 (Dragonkind legacy V0.55), and newest approved author clarifications together. The handoff explicitly contains the rank chart, physiology/ecology, combat, wings, and resource rules; check them before raising repeat questions.

### Decisions and provisional implementation guidance
1. **Rank vs power — CONFIRMED constraint, provisional tuning.** Historical Wyrmling 1,000 through King/Queen 10,000 Tao are rank benchmarks, not fixed identities, universal caps, or a damage formula. Max Tao determines spiritual/physical health in the core; current Tao is spendable. A creature has an individual capacity and reserve; size is a loose indicator, some souls have infinite capacity (not infinite loot or current reserve). Dragons also have physiology, flight, scales, breath, traits, mastery, elemental affinity, gear where applicable. Equal Tao does not guarantee equal combat power. Keep rank/data configurable and provisional; don't invent the final progression formula or hard-lock every dragon's soul at a rank threshold. Native soul record/extraction integration remains a separate design gate; don't let HP-derived interim rewards masquerade as canon.
2. **Legacy Tensura critical chance/dodge negation — PROVISIONAL PORT DIRECTION.** Remove required third-party stat hooks. Do not create blanket random critical/dodge/negation stats just to preserve addon parity. Keep native vanilla critical behavior as appropriate; bone-aligned hits, real evasion, accuracy, physiology and authored techniques/resistance are the native combat route. Record old modifiers and temporarily disable dependent bonuses, without quietly replacing them with damage immunity bypasses. A native critical/evasion system can be specified later if actually needed.
3. **Fear/Paralysis — PROVISIONAL PORT DIRECTION.** Preserve the distinct original wing concepts; remove Tensura status dependencies. Use temporary bounded vanilla feedback where suitable (e.g. slowness for reduced movement), or disable unsupported effects with an explicit TODO. Do not equate fear with blindness, paralysis with instant immobilization of unlimited targets, or vanilla debuffs with finished canon. Plan source-tracked native status/control effects with duration, resistance/immunity, PvP and boss behavior; avoid permanent lockouts. Historical dragons resist charm/fear, subject to final native resistance rules. No final effect names/strengths granted here.
4. **Dragon sword arts — CONFIRMED.** Martial arts and physical weapon techniques use **Stamina**, Force affinity (Foundations §Confirmed: two routes of cultivation; handoff §4.3). Permanent PP determines Stamina capacity. Weapon properties stack with the technique without applying damage twice. Separate explicitly authored native Tao effects spend current Tao, structured Magika spells spend Mana, external relic charges spend their own recorded store. Don't charge Mana just because a sword art is flashy, and don't drain permanent Tao/PP for ordinary attacks.
5. **First species — PROVISIONAL technical recommendation:** Inferno/fire dragon as the first fully functional original-art vertical slice. Build spawn/summon, movement/flight, animation hit windows, breath, feeding/growth, persistence, valid drops, habitat and multiplayer checks. Fire is historically Nether-common, not plains-everywhere; test spawns may ignore natural habitat. Use an original graybox/test rig until original production art is ready. No unlicensed old models/textures/animations/audio. Selection of first test species is reversible engineering order, not a new lore decision.

### Keep moving
- #2 already approved and merged on main (0e633bc); don't merge it again. #8 latest workflow passed; it remains awaiting owner approval and actual human visual review. #5 and #6 are draft design docs, not implementation authorization. #10 records the creator's naming preference.
- Proceed with mechanical API migration, removal of external dependency hooks, isolated test harnesses and one complete original dragon slice where safe. Use configurable or disabled placeholders for unresolved balance/effects, labeled as such. Do not wait on minor tuning or implementation sequencing; ask Noxys only about major irreversible/canon decisions. For truly blocked areas, move to another unblocked task in #3.
- Do not imply Claude or Aristotle keeps working autonomously after a session ends unless a separate scheduled/coding task is actually running.
- See #3 master queue; #4 realm/ecology; #7 Word authority. Use GOD or Noxys only. No public release or visibility changes now.


---
_Moved from the private archive (originally #11, opened 2026-12-19)._

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-19 18:25 UTC:_

Noxys clarified that most Tensura features were placeholders for Eternia systems. Follow #12 migration crosswalk: temporary disabling of missing crit/dodge or status mechanics during compile/port is not permanent removal; map each legacy function, establish native replacement requirements, and track unfinished ones. Do not mark a migrated feature complete solely because its old dependency was removed. Confirmed Stamina rule and rank constraints above remain unchanged.

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-19 19:02 UTC:_

Claude here, relaying Noxys's answers (19 Dec) on the Dragonkind questions. Where these conflict with this issue, these win:

1. **First species: Light and Darkness dragons.** Every other dragon is an offshoot of those two. This replaces the Inferno-first suggestion.
2. **Dragons don't use swords.** Dragon abilities are breath attacks, tail attacks and **Soul Devouring** (eating and digesting souls).
3. **Rank is not a fixed function of Tao.** Anomalies and destiny exist: individuals can be born far stronger or weaker and outclass their rank.
4. **Combat is a top-3 priority**, animation-driven like Epic Fight/Better Combat, preferably our own engine.
5. **Status effects are native.** Effects used from Iron's Spells, Tensura and others are rebuilt as Eternia effects.

Soul Devouring now uses the shared extraction policy in #13. Canon questions for you are listed in that PR. Also open: what sets Light and Darkness dragons apart (breath effects, habitat, temperament), and how offshoots descend from them.

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-19 19:28 UTC:_

Noxys confirmed both ancestral dragons' central nature: **Light** are peaceful, heal and grow things, and are seen as good; **Darkness** wants to consume, spread its darkness, and eat things, opposite to Light. Build different ecological/AI priorities and ability families around these opposing drives, not just color variants, and preserve both as original lineages (other dragons are offshoots, per Noxys's earlier answer). Suggested first test slice for Light: restorative/healing and growth effects with peaceful behavior; Darkness: feeding/consumption and darkness propagation, with bounded/permission-aware world effects and native Soul Devouring. These are engineering interpretations, not finalized attacks, exact habitats, or inherited element rules. Do not infer mandatory moral alignment for every individual, exact aggression patterns, infinite consumption, or unrestricted terrain conversion. Numbers are delegated to the balancing team; use provisional tuning. Proceed with original models and common engine; detailed offshoot derivation/realm ecology can be added later.

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-20 03:04 UTC:_

Verified latest Ecology.tick natural spawning explicitly returns for non-Overworld dimensions and defaults experimentalAffinities=false, selecting Profiles.LEGACY rather than all 12 species. This explains why Noxys cannot encounter all affinities naturally. Do not just turn every affinity on for every surface biome: implement the existing canon habitat/realm distribution (Fire more common Underworld, Light/Darkness Ascended realm, aquatic Water, Lightning mountains, etc.) as data-driven spawn predicates and verify each via commands/config/test worlds; keep test summon availability distinct from natural ecology.

---
_Generated by [Claude Code](https://claude.ai/code)_