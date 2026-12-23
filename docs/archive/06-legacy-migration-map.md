# Legacy placeholder → native Eternia system migration map

_Archived from GitHub issue #6 on 23 Dec 2026 (GitHub cleanup requested by GOD/Noxys). The discussion is preserved here as reference; open work from it is tracked in the master backlog (#1)._

# Migration crosswalk: legacy Tensura placeholders → native Eternia systems
**Author direction (Noxys, 19 Dec 2026):** Most Tensura components were placeholders for Eternia's existing ideas. Map the legacy function to its native replacement so we know what needs rebuilding. Do not simply delete functionality because its old implementation depended on Tensura. This is a private engineering inventory, not a new lore grant or permission to duplicate third-party code/assets/characters/exact abilities.

## How to use
- Track each legacy dependency, ability call site, external attribute, status, event, race, skill, progression rule, and reflective hook in original authorized legacy module source. Record module/path/symbol; mark destination and status; implement/tests against core Eternia. Keep compatible function where it belongs, not necessarily the external rule or number.
- Status below describes V0.10.1 core + merged #2 based on current Foundations, V0.10 guide, prior verified handoff, and inspected PRs. **PARTIAL** means native infrastructure exists but coverage/semantics/testing incomplete; **PROTOTYPE** is provisional; **MISSING** means full native system is not available; **DESIGN GATE** means exact mapping/semantics require author approval. Not an exhaustive symbol/call-site audit. No 1:1 conversion ratio or final ability list implied.
- One common native API/registry per concern; avoid inventing separate Dragonkind-only energy, effects, resistance, or ability engine. No necessary third-party gameplay dependency.

| Old placeholder/function | Native Eternia target | State and required work |
|---|---|---|
| EP/existence and power appraisal | Soul maximum & current Tao, health derived from capacity, distinct permanent physical/circuit/worker investments, optional derived appraisal | PARTIAL: Tao stores exist; no universal EP→Tao arithmetic or double-counting converted Tao; native creature souls/appraisal needed. |
| Magicule pool/capacity/recharge | Personal Mana, Magika Workers and circuits for Monarch users; ambient Magikas; innate powers use current Tao | PARTIAL: separate worker/Mana/ambient accounts. Replenishment must come from actual sources; never create workers by refilling Mana. |
| Aura pool, aura training | Permanent Physical Points and rechargeable Stamina; natural training/tempering + worker fusion | PARTIAL; preserve permanent development vs spendable reserve. Historical Aura terminology informs function, not an imported second resource. |
| Battlewills, weapon/sword arts | Force-affinity martial techniques and fighting styles; Stamina | PROTOTYPE: Stride/Impact. Shared targeting, animation timing, training/mastery, weapon stacking, stamina and cooldowns needed. |
| Spellcasting/elemental manipulation | Structured Magika spells/circuits/runes and ambient supplementation; native Tao expressions separate | PROTOTYPE: elemental spells and expressions; expand formula/circuits, projectiles, zones, learning, targeting/resistance. Spells need not match innate affinity; extra ambient cost. |
| Ordinary/Extra Skills and utility abilities | Earned, learned, bestowed, racial or native abilities, source-tracked | PROTOTYPE: descriptor registry but lack comprehensive execution/mastery/learning. Do not automatically map old rarity tiers to native grants. |
| Unique/Ultimate skill functions, progression/awakening | Word-derived powers, soul evolution/True Soul, higher-order authorized Nth/Word operations, where appropriate; some formerly Unique effects may be ordinary spells or learned abilities | MISSING/full DESIGN GATE: no blanket Unique=Word or Ultimate=Nth; classify by concept and actual mechanism, do not copy old skills or fixed evolution tables. |
| Intrinsic/racial skills | Body aspect of soul, inherited physiology & species innate traits | MISSING: species/profile registry, innate abilities, entitlement, era, life stages, aptitudes and lineage. No generic removal of genuine species traits. |
| Race evolution/mutation and old awakening requirements | Native lineage changes, earned evolution/ascension, soul/affinity changes with authored conditions | MISSING/DESIGN GATE: separate species mutation, ability mastery, True Soul, Enlightenment, Crown; no import of external evolution requirements. |
| Reincarnation starter skill/race presets | White Room, hidden Word first, curated compatible wishes for race, ability and background, Systemus return | PROTOTYPE identity/policy only; full GUI, eligibility, genuine reincarnation and retention rules missing. Do not reuse fixed Tensura preset odds. |
| Skill leveling/mastery, acquisition, evolution, granting & copying | Shared ability lifecycle, eligibility, ownership/provenance, learned versus granted vs native, mastery and transformation checks | MISSING/full; source distinguishes bestowed external power from Word ownership. No automatic permission to steal/copy Word or souls. |
| Analysis/appraisal/perception, informational skills | Tao sensitivity, source-authorized analysis/perception/appraisal | MISSING/full; revealed info depends on earned capability, no omniscient player scan or latent Word leakage. |
| EP transfer/plunder/kill rewards | Native harvest/assimilation, ordinary partial Tao capture, specialized Soul Devouring and authorized transfer | PARTIAL: #2 anti-farm, interim HP budget. Native creature identities/reserves, bounded sharing, energy conservation, reincarnation via Gaia's artificial sun; no automatic ability theft or permanent soul destruction. |
| Soul-energy/soul-point/unlocking currency used by legacy addon | Explicit soul states, energy reserves and eligibility; Nth is a distinct finite resource when approved | DESIGN GATE: do not rename arbitrary legacy soul currencies to Tao/Nth or invent exchange ratios. Identify the particular ability's function and its real native requirement. |
| Resistance, nullification, affinity matchup | Typed damage, learned resistance; source-granted nullification; reviewed elemental interaction matrix | PARTIAL: prototype resistance ranks and historical matrix, real per-source combat coverage and status immunity need work. |
| Ignore defenses, negation bypass, magic resistance piercing | Native damage type, genuine spiritual wound or explicitly authored penetration/priority effect | MISSING/DESIGN GATE: not universal undefendable damage. Preserve distinct identities, damage sources and counterplay. |
| Severance damage / difficult-to-heal damage | Potential spiritual injury and dedicated recovery, separate from ordinary HP and Tao depletion | MISSING/DESIGN GATE: verify actual legacy use; no automatic direct equivalence. Monarch severance is a separate core event, not a damage type. |
| Crit chance / dodge / dodge negation combat modifiers | Native accuracy/evasion/strike timing, critical/weak-point/technique mechanics if authored | PARTIAL: renderer/strike work #8; native combat stat design gate. Rebuild the function; vanilla defaults or disabled old bonuses are temporary, not discarded requirements. No arbitrary guarantee of hits or random stats without review. |
| Fear, paralysis, coercion, charm, blindness, status ailments | Native source-tracked status/control engine and resistances, duration, recovery, counterplay | MISSING/full. Define distinct behavioral outcomes and resistance; limited vanilla effects only temporary feedback, not final equivalence. |
| Regeneration, healing and protection | Native physical healing, Tao recovery, spiritual wound healing, barriers and authored powers | PARTIAL: separately model HP, spent energy, lost capacity, injury and temporary shields. No free generation or blanket immunity. |
| Anti-magic fields, magicule control/drain and replenishment | Ambient Tao/Magika depletion, personal reserves, circuit disruption/suppression and authored energy control | PARTIAL: ambient ledger exists; effects and energy-transfer rules still need engine work. Keep different modes separate. |
| Voice/skill-system interface, old skill wheel/hotkeys | Systemus as its own artificial authority, native J menu/HUD, ability controls, feedback & registry | PARTIAL: J GUI, dormant/returned flag and attachment policies exist; no assumption Systemus automatically grants all powers or copies Tensura's cosmology. |
| Legacy dungeon EP gates/reflective Tensura compatibility | Native soul/appraisal/encounter requirements, DungeonSession and recovery ledgers | PARTIAL: dungeons are present, optional EP bridge still historical/guarded; replace logic with native meaningful requirements, remove reflection after native tests pass. |
| Boss/dragon combat scaling and old external attributes | Shared native creature profile & soul, age/rank physiology, ability engine, AI and typed damage | MISSING/full: use #11 port plan; no importing external health/dmg hacks or hard universal Tao ceilings. |

## Implementation order / acceptance gates
1. Audit actual authorized legacy source, begin Dragonkind with a symbol-to-system table. Mark every discovered reference **replaced and tested**, **temporarily disabled (with follow-up)**, **unneeded (reason)**, or **blocked (specific design question)**. Do not call a compile-only port feature complete. Include the remaining code paths to preserve.
2. Reuse current Tao/Monarch/PP/circuits/Mana/Stamina/ambient/resistance ledgers; native persistent creature souls and shared damage/status semantics next. Distinguish capacity, reserves, development, borrowed/external power and injury. 
3. One native ability contract supporting race/Word/affinity/source/ownership, resource type and costs, eligibility, targets, effect/damage/status/animation, cooldown, mastery and grant/revoke rules. Then expand martial arts, Magika spells, native Tao abilities, and separately reviewed conceptual Word operations.
4. Demonstrate one original Fire/Inferno dragon vertical slice as proposed in #11. Test life, activity, energy, combat, status, persistence, save/load and dedicated multiplayer; only approved effects enabled. The first species is reversible sequencing, not new canon.
5. Extend mapping to every supported legacy module and player-facing onboarding/GUI. Any effect temporarily disabled must have a traceable backlog entry before calling its module complete. Use existing V0.10 guide, Foundations, Decision Register, #7 and #11. 
6. Each PR should report crosswalk rows touched, old dependency references removed/replaced, missing capabilities, regression tests and real-player validation. Keep original or properly authorized art/code only. No publicity work until requested.

**Reconciliation:** #11's provisional suggestion to disable external crit/dodge or status bonuses during the port is only a temporary migration measure. Per Noxys, record the gameplay functions as native replacement requirements; do not silently drop them. Which native formulas and mechanics express those functions remains open. Confirmed rule: physical martial arts use Stamina, not Mana.

---
_Moved from the private archive (originally #12, opened 2026-12-19)._

---
_Generated by [Claude Code](https://claude.ai/code)_

---

**Comment (2026-12-21):**

_Originally posted 2026-12-19 20:56 UTC:_

Noxys requested the relevant historical mod list. The categorized inventory (116 manifest entries, exact legacy JAR names, later archive references and original Eternia source pointers) is now in #21. Use that beside this migration crosswalk; it is a function-reference inventory, not a dependency list or permission to copy other mods. Claude, please confirm sources received and track missing native capabilities against both issues.

---
_Generated by [Claude Code](https://claude.ai/code)_