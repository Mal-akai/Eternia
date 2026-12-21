# Mahō — Event Horizon and VFX canon (GOD/Noxys, 20 Dec 2026)

**Confirmed by the creator:** only spells create inscribed magic circles. Abilities themselves do not. Non-magical skills are white/gray. A circle-shaped shockwave or plain luminous ring is not a magic sigil. The spell Quantum Rain is a skill inside the Main Ability Event Horizon, not a second separate ability. Persistent aura never carries a sigil. Use deliberate timing, distinct silhouettes and restrained layered geometry. Never copy third-party campaign reference frames into the resource pack.

## Event Horizon
Energy Absorption | Conversion Engine | Infinite Resonance. Ascendant, scales with Aethernexus.
Mahō draws elemental, radiant and necrotic energy in rather than simply resisting it. Energy can be stored and converted. Source D&D: reaction + Arcana save (DC 18 + spell level): full absorb on success, half on failure, one charge per spell level, INT modifier + proficiency cap, duration 1 minute. Conversion includes Recharge, Refraction and Overclock. Quantum Rain costs at least six charges, one round charge-up, 60 ft radius, 2d10 per charge distributed across fire/cold/lightning/radiant/necrotic. DEX save for half. At least three additional charges cause a second detonation on the next turn and terrain/magical construct erasure. All stored charges consumed.

## Minecraft prototype — NOT final balance
- Charge cap 12, each expires after 60 seconds. Energy Absorption arms a reactive eight-second window. One charge represents up to 6 incoming tagged damage after native defenses. Empty capacity captures nothing; enough capacity absorbs all, insufficient capacity absorbs only the represented portion. No untagged, non-elemental or self-created hits. The capacity rule substitutes for a D&D save; no fake spell-slot/INT conversion.
- Recharge spends up to three charges, restoring up to 12 missing Magika each without overfilling. Refraction spends two for +6 damage on the next matching-element strike (10-second window); a later implementation can add a separate elemental follow-up to any strike. Overclock spends one for 50% resistance to latest stored type for six seconds.
- Quantum Rain snapshots and spends all current charges (6 minimum, 9+ overcharge); aim at a visible target or block, with a short fallback point if aiming at empty sky. Charge lasts five seconds. Five elemental waves (fire, ice, lightning, light, darkness) 12 ticks apart, nominal combined 6 damage/charge before native defenses; stay outside the radius to avoid, outer 20% radius takes half. Radius 18 blocks. Overcharge: delayed second spatial burst, damage proportional to extra charges. Non-player target cap 96 per wave, no PvP in this historical test. Terrain/construct destruction deferred pending protected-world permissions and explicit testing; no blocks destroyed.
- Aura toggle is a cosmetic preview, not a new lore skill. Aethernexus scaling is pending proper progression.
- The caster does NOT receive permanent skills by entering the historical profile. All charge, guard, aura and queued strike state disappears on exit, logout, death or dimension change; spell FX naturally expire.
- References: distinct luminous multicolored stars rise into the night; an overhead spell sigil releases a canopy of curved rainbow energy streams in phased cascades; lingering motes pulse and fade. Aura is animated cyan/violet wisps around the body. Original dynamic geometry, no embedded campaign art.

## Test in an operator world
`/eternia_profile enter maho` or `/theone`
`/eternia_profile skills maho`
`/eternia_profile cast legend_maho_energy_absorption` then receive an externally tagged elemental hit.
`/eternia_profile charge_test 6` (OPERATOR TEST ONLY: fills a synthetic expiring ledger)
`/eternia_profile cast legend_maho_quantum_rain` aimed at hostile mobs
Repeat with `charge_test 9` to verify the delayed second blast.
`/eternia_profile cast legend_maho_aethernexus_aura` toggles the aura.
Other cast IDs use `legend_maho_recharge`, `legend_maho_refraction`, `legend_maho_overclock`.

Expected: no circles on absorption/conversion/physical skills; one overhead spell formation at impact; charge-up and five timed damaging waves; no terrain damage. Check charge expiration, insufficient charges, partial absorption when almost full, no PvP, no self-absorb, exit and dimension cancellation. Compare VFX at normal Minecraft viewing distance and test low-end clients. 
