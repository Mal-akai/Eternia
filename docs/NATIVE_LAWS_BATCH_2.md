# Native laws, batch two — 30 Dec 2026

GOD/Noxys requested the next ten from the 92 remixed Mythic and Transcendent paths. These are the first ten in the existing gift_paths registry order, ignoring the eight already native. The path IDs, Word, rarity, build and original names did not change. Every number is provisional.

| Path ID | Ability | Exception or shared law |
| --- | --- | --- |
| path_push_mythic | Unseen Rampart | Only the owner resists knockback and stores incoming force to release. |
| path_pull_mythic | Falling Star | Only the owner changes their centre of movement to a marked living foe. |
| path_lift_mythic | Sky Reaver | Only the owner changes vertical motion and ignores falling damage. |
| path_hasten_mythic | Fleet of Foot | Only the owner banks strides from movement to spend in bursts. |
| path_gather_mythic | Heart of the Swarm | Only the owner collects and consumes finite living links. |
| path_push_transcendent | Worldbreaker | Everyone in reach obeys outward force, projectile deflection or reciprocal recoil. |
| path_pull_transcendent | Singularity | Everybody in the field falls toward the chosen centre or the other combatant. |
| path_lift_transcendent | Sovereign Sky | Everybody in the field shares the imposed vertical-motion rule. |
| path_sever_transcendent | Final Separation | The boundary cuts attacks, projectile harm or new mob targeting in both directions; the recovery variant cuts healing inside. |
| path_hasten_transcendent | Beyond Motion | Everybody inside obeys attack cadence or the same attack/heal beat. |

Five individually registered native skills per path use the established `Laws.welcome` migration. Old path holders retain mastery and the path ID. Their old gift/key record is journalled by the existing migration, and keys are reconciled on next login. The 82 other top-tier remix paths stay as they were.

## Runtime bounds

- One personal state / one shared field per author. State expires, is cleared by the existing death/logout/dimension-change hooks, and is never persisted to the world.
- A field is fixed at the cast location, has a maximum radius of 14 and applies its rule to all relevant occupants (including the caster and allies). Overlapping fields may both apply; velocity control is capped by individual writes rather than unbounded accumulation. Field disagreement/stacking is provisional.
- No block edits, permanent creative flight, or changes to saved entity ownership. Bosses resist part of imposed motion. A player cannot use the new combat laws in safe zones, including Veyr, and they will not alter a safe-zone target.
- Force and stride meters are bounded; large movement samples are rejected. A link is consumed once; linked targets must remain alive, in range and in the same non-safe dimension.
- Visual cues are existing particle/ring effects, notification text, and text fallback for new skill icons. Original art for these 50 skills is not part of this task.

## Verification

Static validation: all 300 original path IDs and registry order unchanged, 10 changed paths each have five new native skills, 82 remixes left. Existing launch test now checks registration and at least one key mechanic per path, including shared rules applying to the owner and expiry. CI and multiplayer balancing/overlap tests are still required. All prices, thresholds and durations are provisional.
