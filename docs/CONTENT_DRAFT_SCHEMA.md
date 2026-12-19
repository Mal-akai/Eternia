# Offline content authoring contract — batch 2

Aristotle (ChatGPT), 19 December 2026. Noxys remains the canon authority; Claude reviews technical changes. Related #5, #6, #7, #11–#14. This work is **outside the mod runtime**: it changes no Java class, resource registry, build script, test launch, or game data. It is an original draft library for the eventual native ability engine, not 90 playable abilities.

## Contents

- `content/authoring/ability_drafts.json`: 90 original structured candidate definitions; all `PROPOSAL`, `enabled: false`, `rollable: false`.
  - 52 structured Magika spells, including the 14 earlier workshop proposals as structured records. 28 address seven prototype affinities, 24 address six historical affinities that must be reviewed before enabling.
  - 16 Stamina/Force martial techniques, including the earlier 8 workshop proposals.
  - 10 ancestral Light/Darkness dragon proposals, five per lineage; distinct peaceful/restorative versus consuming/spreading behavior. Shared Soul Devouring belongs to dragons, not exclusively Darkness.
  - 12 direct Word authority operation examples for existing Word keys; potential historical owner restrictions remain binding. The One is not an ordinary CREATE roll.
- `tools/validate_content_drafts.py`: read-only, dependency-free Python validator; checks draft safety, duplicate IDs/display names, schema and operation/source compatibility.
- `tools/test_validate_content_drafts.py`: regression tests for invalid fuel, gating, unauthorized operations, duplicate identifiers and accidental promotion.

The catalog does not overwrite `src/main/resources/eternia/registry/abilities.json` or `words.json`. Not all 90 are entirely new design ideas; this batch deliberately structures the previous workshop into reusable data and expands it.

## Validate from a repository checkout

```sh
python3 tools/validate_content_drafts.py
python3 -m unittest discover -s tools -p 'test_validate_content_drafts.py' -v
python3 tools/validate_content_drafts.py --report-json
```

In a full repository checkout, the validator automatically reads the two existing runtime registries for ID collisions and Word key membership without changing them. When working from an offline subset, use `--runtime-abilities PATH` and `--runtime-words PATH` to check supplied copies. A missing default file is reported as not available, not silently counted as passed. Every numeric tuning value is deliberately null; the balance team supplies and tests those values in a separate implementation spec.

## Entry fields

| Field | Meaning |
|---|---|
| id, name | Stable proposed identifier and display title; references must not collide with live abilities. |
| scope | MAGIKA_SPELL, TECHNIQUE, RACIAL_ACTIVE, WORD_AUTHORITY. |
| affinity, affinity_status | Existing prototype / historical review / Force technique / ancestral / unassigned. Scope does not grant innate affinity. |
| word, lineage | Explicit linked identity where needed; no implied roll or assignment. |
| gate | Learned Monarch spell, learned Force technique, authored lineage trait, or True Soul. Exact entitlement checks remain engine work. |
| fuel, ambient_rule | Proposed spendable energy source and off-affinity Magika rule. Word fuel is unresolved; creature physiological cost can remain unresolved. SOURCE_RESERVE is a real transfer source, not free yield. |
| operations, target | Shared operation family and target class—not runtime method names or automatically allowed capabilities. |
| intent, limits | What the ability is intended to do, what it must not do. |
| acceptance | Specific context/outcome test and required failed-action validation; these are test specifications, not executed gameplay tests. |
| tuning | Mandatory cost/cooldown/range/duration/power placeholders; null means not tuned, NOT free or unlimited. |
| status, enabled, rollable | Strict PROPOSAL/false/false. A future approved production record uses the real runtime contract. |
| lore_refs, notes | Canon links and proposal boundaries. This is not new canon. |

## Shared engine request
The 90 proposals exercise thirteen reusable primitives. Implement primitives once, not ninety bespoke actions. This table is a proposed interface checklist, not a mandate to change Claude's active classes or schema in place:

| Primitive | Required server-side data and invariant |
|---|---|
| DAMAGE | Typed source, target, actual hit timing, bounded amount, applicable resistance/priority; no repeated application per strike. |
| SHIELD | Owner/recipient, direction or hit types, budget, expiration; debit absorption once, no blanket immunity. |
| STATUS | Effect ID, source, recipient, duration, stack/refresh policy, immunity/resistance, removal/expiry; never indefinite repeated control by default. |
| DISPLACE | Direction, magnitude, context, collision, source, target authority; no movement through protected solids. |
| VISIBILITY | Bounded scope, allowed viewers, lifetime and original render feedback; never leak latent Word. |
| HEAL | Explicit injury or ailment type, eligible recipients, source/cost, bounded restoration; HP does not automatically repair spiritual wounds. |
| GROW | Existing valid organism, progression/budget, location permission; no repeated free material or harvest. |
| PERCEIVE | Authorized subject, observation class, range, lifetime; no hidden owner/Word/private info by default. |
| TRANSFORM | Valid input and output, source and cost, ownership, rollback/idempotence; no unaccounted matter duplication. |
| BLOCK_CHANGE | Permitted target/location, stage, cost, rollback/permission check; no claiming or griefing bypass. |
| RESOURCE_TRANSFER | Source/recipient ledger, amount accepted, conservation and finalized event ID; no duplication or soul deletion. |
| CREATE_ITEM | Explicit conceptual permission, item schema, energy/material source, inventory bounds and audit, never generic operator access. |
| MONARCH_CONNECTION | Authorized per-Word/ability action, host/Monarch identities, transition type, cause, ownership/energy conservation; no blanket exception from an English name. |

All primitives must operate through a shared source/eligibility/cost/target contract. A successful action must be applied on the authoritative server, consume its resource exactly once and record the relevant outcome; failed or replayed actions must not duplicate effects. Use the reconciled rules in #14 and #13. Implement active code on Claude's coordinated branch, not by importing this proposal file wholesale.

## Promotion workflow

1. Review proposal scope, Word owner/era, available affinity, lore constraints and permission requirements. Reject or edit any noncanonical detail.
2. Select a small vertical slice: one spell, one Force technique, a Light restorative ability and a Darkness extraction/breath ability; use shared primitives and native ledger. Keep direct Word operations disabled until True Soul and specific authority are implemented.
3. Define exact playable parameters, activation, target filters, multiplayer protections, fuel debit, effects and tests. Noxys delegates numerical balance; do not treat untested constants as settled lore.
4. Have Claude review the technical implementation and run automated builds and actual client/server gameplay tests. Only approved runtime data may become executable. Merely validating the draft is not a gameplay implementation or proof of balance.

## Validation evidence

Local Python 3.12, standard library only: 90 records passed, 0 active (52 spell / 16 Force / 10 dragon / 12 Word). Read-only check against main's 22 ability descriptors and 108 Word records passed; all 16 validator regression tests passed. No Gradle build or Minecraft gameplay test was run locally for this offline work. The repository CI and Claude's review are still required before merging.
