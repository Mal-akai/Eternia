# Eternia visual design studio and rarity ladder — GOD/Noxys
## Canon rules (confirmed)
Only spells may use inscribed magic circles. Abilities and non-spell skills may use shaped energy, impact, motion and plain shockwaves; non-magical skills use white/gray. Effects must express what the power actually does. No random shapes selected solely because something is flashy. Random variation may be used **inside** an appropriate shape (e.g. lightning branches) without changing its footprint.

## Geometry comes from mechanics
Use the campaign's D&D range, area, origin, duration, trajectory and description when available. Rules reference: D&D Beyond 2024 Basic Rules, Rules Glossary, Area of Effect (https://www.dndbeyond.com/sources/dnd/br-2024/rules-glossary). D&D geometries are cone, line, sphere, cube, cylinder and emanation. Translate feet to roughly 0.3048 blocks/foot when a campaign distance is the only source. In an already implemented Minecraft power, the actual registered Minecraft target/range/radius are authoritative; do not overwrite balance to match tabletop numbers. The existing cone in SpecPowers is a horizontal 120-degree sector, so render that sector rather than pretend it is the narrower D&D cone. A targeted spell reaches the actual accepted target; a targeted-area power has its center at that target, not the caster. Movement effects snapshot start before the move; no fake hit geometry.

Examples:
- Fire Bolt (current registered single target, default 16 block range): moving ember with a tapered tail, not a full-length ground pillar.
- Ice Lance: narrow faceted ice lance traveling toward target.
- Lightning Bolt (24 block single target): discrete branching arc; no cloud or explosion.
- Wind Cutter (6 block cone): visible directed fan covering that angle.
- Frost Nova (5 block area): expanding field of ice crystals.
- Meteor (30 block aimed range, 5 block area): descending ember/stone and the correct-radius impact; this is a visual sequence over the existing instantaneous damage, not a mechanical charge delay.
- Healing and group buff: recipient-centered rising motes, not attack beams. Common physical strike: white shear or meaningful directional shockwave.
- Chain Lightning: links up to eight actual affected targets; original ability still has the existing area-target mechanic.
- Mahō's Quantum Rain and Aethernexus remain bespoke in EventHorizon/SpellFxRenderer. Existing authored White Room and other non-generic historical scenes are preserved.

The visual registry covers 467 data entries from universal skills, Word kits, historical profiles and current package-only skills. Data candidates shadowed by Java-native kits are not active; direct native skills and authored scenes keep their existing custom effects. The renderer has bounded, distinct geometry for projectile, jagged arc, stream, slash, cone, wave, fracture, frost, fire, cloud, gravity vortex, ward, healing, bind, scan, motion, dispel, meteor, aura, concealment, shattering, marking, resonance and storm. It snapshots targets before damage/movement; grouped effects cap individual preview meshes at eight recipients. No extra damage, healing, knockback, mana costs or cooldown changes. Existing gameplay-side particles remain where hardcoded by gameplay; native non-data effects not yet explicitly authored are not claimed complete. Renderer visibility/readability requires Minecraft playtesting.

## Visual studio (operator-only, no damage)
`/eternia_profile vfx spell_fire_bolt`
`/eternia_profile vfx spell_ice_lance`
`/eternia_profile vfx spell_lightning_bolt`
`/eternia_profile vfx spell_wind_cutter`
`/eternia_profile vfx spell_frost_nova`
`/eternia_profile vfx spell_meteor`
`/eternia_profile vfx universal_palm_strike`
Aimed previews accept a visible dummy/creature or block; preview produces visuals only, no attacks or progression. Full profile powers with NATIVE/AUTHORED design are tested using the existing profile casts. For group preview, target only dummy/preview positions; real casts use resolved recipients. Rate-limited.

## Rarity (creator-confirmed)
Common → Uncommon → Rare → Epic → Legendary → Ultimate → Divine → Transcendent.
**Common = Universal Skills**: any eligible person could theoretically learn them if taught, regardless of their individual Word or ability package, subject to ordinary skill prerequisites. This is a classification rule, not a power or damage ceiling.
A rarity is not the same as skill mastery, an ability's soul/systemus expression, affinity, Tao capacity or the Word itself. Ability packages and contained skills have separate rarity metadata. The Word is the pinnacle, not just another loot rarity.
The new PowerRarity registry is data-only. Existing universal skills are Common by category. Other assignments are explicitly marked draft; historical profile tiers are testing labels, not confirmed lore. Additional/unclassified IDs remain Unrated, not automatically Common. No rarity-based loot probabilities, damage or character-creation restrictions are implemented without approval. Divine and Transcendent may be used when their canon criteria are known.
`/eternia_profile rarity spell_fire_bolt` and `/eternia_profile skills maho` show labels. Mastery unlock chat includes the skill's rarity. A GUI treatment can use the provided Pack/Skill/Ability.rarity() accessor.
