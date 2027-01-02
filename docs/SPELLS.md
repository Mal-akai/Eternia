# The four traditions

Structured spells live in `src/main/resources/eternia/registry/spells.json`. Skill scrolls teach them, and the Skills page groups them by tradition. Select a learned spell and click a key slot. Scrolls use the ingredients below in any order. Awakened creatures can also drop them.

The server checks eligibility at learning and again before a cast. A failed check leaves the scroll, Mana and cooldown untouched. Losing access preserves the learned spell and its mastery. Mastery reduces spending, never the capacity requirement. Creative mode waives payment only. This replaces the provisional 25% racial discount. Native abilities, racial skills, Words and existing skill evolutions retain their own rules.

| Tradition | Access | Design |
|---|---|---|
| Magik | Any caster meeting the individual minimum | Practical utility, survival and modest combat |
| High Magik | At least 200 maximum Mana, sometimes more | Elven nature craft and advanced human formulas share one gate. Elves benefit from their existing Mana multiplier. |
| Demonic Magic | Demon race or Demonic Mana | Hexes and blessings target others. Contracts require both parties to agree. |
| Draconic Magic | Dragon, lizardfolk or Draconic Mana | Area destruction and self-reinforcement |

## Mana sources

The existing half-dragon and half-demon race IDs are `dragon` and `demon`. Active dragon-heart conversion grants access from the initial Mana surge, even before scales appear. Dormant conversion in undead bodies does not count. As additional sources, operators or story scripts can independently grant either or both traits using `/tag @s add eternia_draconic_mana` and `/tag @s add eternia_demonic_mana`. Use `remove` in place of `add` to revoke a grant. Clear external tags when a story reset should revoke them. These traits permit spending the existing Mana pool. They do not create extra Mana or bypass capacity.

## Draconic overcharge

Hold Sneak while casting a Draconic spell to pay twice its mastery-adjusted cost. The enhanced cast multiplies base damage and durations by 1.5 and area reach by 1.4. Push strength scales by the square root of 1.5. Reinforcement drawbacks last longer too. If Mana is short the cast is refused. Release Sneak to cast normally.

## Boss materials as fuel

Hold a material from a boss in the **other hand** and cast a scroll spell: it burns one, the spell costs **no Mana** and is 20 to 80% stronger by the level of the boss. Pacts can't burn anything. The capacity requirement and the cooldown stay.

## Mutual Aid

The caster aims at another living player within eight blocks and uses the bound key. The recipient sees the terms and a numbered offer in chat. Use `/eterniapact accept 1` or `/eterniapact decline 1`, substituting the displayed number. The caster can withdraw with `/eterniapact cancel`.

The offer lasts 300 server ticks. At acceptance, both players must still be present, the caster must still aim at the recipient, and the spell must remain assigned, owned, eligible, affordable and ready. Only a successful agreement starts the cooldown and pays the caster's cost. Both receive Resistance II and Regeneration I for 200 ticks, subject to vanilla effect stacking. The duration is fixed by the agreement. The recipient needs no Mana. Decline, expiry and cancellation are free.

## Spellbook

All balance numbers are playtest values. Maximum Mana is capacity. Cost and recharge are base values before mastery and circuits. Each recipe also needs one paper.

### Magik

| Spell | Branch | Max Mana | Cost | Seconds | Add to paper | Effect |
|---|---|---:|---:|---:|---|---|
| Lesser Colonoscopy | General | 20 | 20 | 10 | spyglass, slime ball | A surprise checkup. 4 damage and your target hops away yelping. You see its hearts and armour, and may find something it swallowed. Roll a 1 on the d20 and you lose your appetite. |
| Greater Colonoscopy | General | 100 | 60 | 40 | spyglass, slime block, goat horn | The whole waiting room gets one. 8 damage to everything within 5 blocks of where you aim, thrown high and walking funny for 6 seconds. Flushes out every good effect they had. |
| Rime Splinter | General | 12 | 8 | 4 | snowball, quartz | A shard of frozen Mana strikes within 14 blocks for 3 ice damage and briefly weakens the target. |
| Wayfarer's Pulse | General | 20 | 16 | 45 | feather, sugar | A pulse through your legs grants Speed II for 12 seconds and Jump Boost I for 8. |
| Campfire Spark | General | 24 | 20 | 10 | blaze powder, charcoal | Launch a 10-block spark that deals 5 fire damage and sets the target alight for 4 seconds. |
| Hammer Echo | General | 32 | 24 | 14 | copper ingot, note block | Strike a narrow 9-block line for 5 sound damage and knock the targets aside. |
| Aion's Tactical Withdrawal | General | 32 | 24 | 24 | ink sac, glow ink sac, sugar | Blind nearby foes within 4 blocks for 2 seconds. Gain Speed III for 5 seconds. You glow for 8 seconds. Everyone gets to watch you leave. |
| Lesser Public Humiliation | General | 16 | 12 | 12 | glow ink sac, rabbit foot | Pop one target within 14 blocks into the air. It glows for 8 seconds and floats down slowly for 5. Plenty of time for applause. |
| Glimmer Sight | Fieldcraft | 16 | 12 | 45 | golden carrot, coal | See clearly in the dark for 45 seconds, with a faint glow for the first 5 seconds. |
| River Gills | Fieldcraft | 20 | 16 | 45 | pufferfish, kelp | Shape water Mana into temporary gills: breathe for 45 seconds and swim with Dolphin's Grace for 8 seconds. |

### High Magik

| Spell | Branch | Max Mana | Cost | Seconds | Add to paper | Effect |
|---|---|---:|---:|---:|---|---|
| Root Tide | Elven | 200 | 65 | 18 | vine, moss block, emerald | A surge of roots sweeps a 4-block area around your aim, shoving foes and slowing them for 5 seconds. |
| Sapbound Renewal | Elven | 240 | 95 | 35 | ghast tear, flowering azalea | Restore 10 health to a target within 10 blocks and wrap it in Resistance I for 8 seconds. |
| Prism Shear | Human | 260 | 110 | 28 | amethyst shard, blaze rod, diamond | Focus three light circuits into a 16-block line for 18 light damage, blinding its targets for 3 seconds. |
| Veiled Footfall | Human | 200 | 80 | 35 | fermented spider eye, phantom membrane, amethyst shard | Fold shadows around yourself: gain invisibility and Speed I for 8 seconds. Equipment remains visible. |

### Demonic Magic

| Spell | Branch | Max Mana | Cost | Seconds | Add to paper | Effect |
|---|---|---:|---:|---:|---|---|
| Floor Tax | Hex | 28 | 20 | 16 | oak stairs, clay ball | The floor has requested payment. Slowness IV for 4 seconds and glowing for 8 seconds on one target within 12 blocks. |
| Favour of Cinders | Blessing | 32 | 24 | 20 | honey bottle, gold nugget | Bless a target within 12 blocks with Fire Resistance and Strength I for 10 seconds. |
| Debt of Ashes | Hex | 32 | 24 | 20 | fermented spider eye, bone | Hex a target within 12 blocks with Mining Fatigue II and Weakness I for 8 seconds. |
| Mutual Aid | Contract | 60 | 48 | 45 | writable book, golden apple, string | Offer a player within 8 blocks Resistance II and Regeneration I for both of you for 10 seconds. Keep aiming. They have 15 seconds to accept. Only you pay. |

### Draconic Magic

| Spell | Branch | Max Mana | Cost | Seconds | Add to paper | Effect |
|---|---|---:|---:|---:|---|---|
| Recreational Sneezing | Destruction | 40 | 28 | 18 | feather, gunpowder, dried kelp | Blast targets away in a 7-block cone. The recoil launches you backwards. Mind the cliff. |
| Glacier Stamp | Destruction | 80 | 64 | 18 | blue ice, dragon breath | Release frozen Mana in a 6-block ring for 12 ice damage, freezing foes for 3 seconds and throwing them back. |
| Mountain Hide | Reinforcement | 60 | 52 | 28 | obsidian, iron block, leather | Harden your scales for 10 seconds. Resistance III at the cost of Slowness IV. |
| Scaleweave | Reinforcement | 48 | 36 | 22 | stone, diamond | Knit your scales into a transient shield: gain Resistance I and Absorption I for 12 seconds. |
| Indoor Voice | Destruction | 60 | 44 | 14 | goat horn, note block | Roar for 8 sound damage and throw nearby foes away within 6 blocks. You were asked to whisper. |
| Overclocked Scales | Reinforcement | 72 | 56 | 24 | magma cream, rabbit foot, blaze powder | Flood your muscles with Mana for Strength II and Speed II for 8 seconds. |

### Round 2 additions

All new recipes also require paper. Existing spell IDs and traditions are unchanged (including both Colonoscopy spells).

| Spell | Tradition | Mana cap / cost / recharge (s) | Ingredients | Effect |
|---|---|---:|---|---|
| Dreadful Manners | DEMONIC / Hex | 28 / 20 / 14 | fermented spider eye, glow ink sac, bowl | Expose a target within 14 blocks: Weakness II and Glowing for 8 seconds. Everyone can see their bad manners. |
| Infernal Itch | DEMONIC / Hex | 40 / 28 / 18 | magma cream, cactus, string | A target within 14 blocks burns for 3 seconds and slows for 5 seconds. Don't scratch. |
| Power Word Trip | DEMONIC / Hex | 36 / 25 / 17 | tripwire hook, rabbit foot, leather | Lift a target within 12 blocks and make it stumble with Slowness IV for 3 seconds. |
| Emotional Damage | DEMONIC / Hex | 48 / 35 / 24 | poppy, fermented spider eye, ink sac | Inflict Weakness III for 10 seconds and Nausea for 6 on a target within 16 blocks. |
| Curse of Squeaky Boots | DEMONIC / Hex | 35 / 24 / 20 | leather boots, note block, slime ball | Mark a creature within 16 blocks with Glowing for 15 seconds and slow its first 5 seconds. |
| Infernal Sanctuary | DEMONIC / Blessing | 56 / 42 / 32 | magma cream, gold ingot, obsidian | Bless a target within 12 blocks with Resistance II and Fire Resistance for 12 seconds. |
| Borrowed Breath | DEMONIC / Blessing | 34 / 26 / 30 | pufferfish, prismarine shard, string | Give another target Water Breathing for 45 seconds and Dolphin's Grace for 12. |
| A Favour from Below | DEMONIC / Blessing | 64 / 48 / 35 | ghast tear, golden carrot, honeycomb | Restore 6 health to a target within 12 blocks and grant Regeneration II for 8 seconds. No contract or debt. |
| Hex of Heavy Pockets | DEMONIC / Hex | 66 / 48 / 35 | iron ingot, iron nugget, fermented spider eye | Slow creatures within 4 blocks of your aim for 7 seconds and give Mining Fatigue II. Spares players. |
| Blessing of the Bold | DEMONIC / Blessing | 44 / 32 / 26 | blaze powder, gold nugget, sugar | Grant a target within 12 blocks Strength II and Speed II for 8 seconds. |
| Pocket Lighthouse | MAGIK | 24 / 16 / 30 | lantern, glow ink sac, glass | See in the dark for 35 seconds, but glow for 10 seconds. |
| Verdant Bulwark | HIGH_MAGIK / Elven | 220 / 75 / 32 | moss block, oak sapling, amethyst shard, emerald | Summon a 12-point shield and gain Resistance I for 8 seconds. |
| Wingbeat | DRACONIC / Destruction | 52 / 40 / 18 | phantom membrane, feather, copper ingot | Force creatures in a 7-block cone away with a mighty wingbeat. Slows them for 3 seconds. |

## Adding and testing spells

Give each spell a unique `spell_` ID, a tradition in `magic`, a branch for specialized spells, Mana costs, target, theme and steps supported by `SpecPowers`. Keep the scroll seal in `ScrollArt` and `tools/first_breath/scrolls.py` aligned with the recipe. Supply an advancement for the recipe. A contract needs explicit server consent handling in `SpellPacts` and `Progress` before registration. Never apply contract benefits as ordinary steps.

Run `python tools/check_spells.py` from the repository root. The launch check in `SpellTest` exercises all four Mana combinations at and below each threshold. In a fresh test world, try a human at 199 and 200 maximum Mana with Root Tide. Try revoking each external tag between learning and casting. For Mutual Aid, test a third player accepting, cancellation, expiry, switching slots, aiming away, a successful acceptance and replaying the number. Only the first valid acceptance should produce effects or payment.

The spellbook uses original Eternia Mana formulae and the four traditions. Historical releases carried licensed adaptations; those releases are credited in the README.
