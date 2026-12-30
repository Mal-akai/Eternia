# How far a character can grow

Asked for by GOD/Noxys, 29 and 30 Dec 2026: every stat needs a way to grow, the soul has to carry a player once the points are gone, growth works in **percentages, not multipliers**, and it is planned around **fights between players first**. Bosses and dragons are fitted to the players afterwards. **Every number here is provisional.** The curves are in `eternia.power.Scaling`; `eternia.progress.Might` applies them.

## Damage

Every bonus is a part of the written number, and **they are added up, never multiplied with each other**. A Transcendent skill (+25%) at level 100 (+60%) deals +85%.

| What | How much |
|---|---|
| **Practice** (skill level) | up to +60% |
| **Rarity** of the ability, on its own skills | Rare 0, Epic +5%, Unique +10%, Legendary +15%, Mythic +20%, **Transcendent +25%** |
| **Melee strength**, on strikes and Stamina skills | +5% a rank, +50% at most |
| **Power circuit**, on Mana skills and magic | +8% a rank, +48% at most |
| **The soul**, once Systemus' seal is gone | +1% for every 50 maximum Tao, **+200% at 10,000**, on strikes, skills, healing and shields. Half for Tao skills, which already grow with Tao |

- **Players take 65% less from skills** than monsters do. Plain weapon blows are not lowered.
- Not part of the sum, because they depend on the fight: what a build is strong or weak against, and elements.
- A weapon adds its damage to a weapon skill without strength and soul, so they do not count twice.
- Shatterpoint, Sever and Melting Point go through armour, as their texts always said. Data skills' shields hold for 30 seconds or until broken.

## Every other stat

| Stat | From points (while sealed) | From the soul alone (once free, all points gone) |
|---|---|---|
| Health | +2.5% for every body rank, +200% at most | +100% at once, **+400% at 10,000 Tao** |
| The 8 body stats | 10 ranks each | rises with Tao, every rank full at 10,000 |
| The 6 circuits | 6 ranks each | the same |
| Mana and Stamina | the points themselves | + 60 + Tao / 10, in place of the 60 Systemus lends |

Trained ranks and the soul do not add up: the higher one counts. Ten seconds after a fight a free soul mends 2% of its extra health each second. Health above 30 hearts is drawn as one row and a number.

## A fight between equals

Measured by the launch test (`MightTest`, "damage and duels"): both in iron armour with iron swords and Worldsong, a Transcendent ability. The time is the shortest possible: one skill and one blow every second, and **nothing misses, is blocked or healed**.

| Both players are | Health | Strongest skill | Shortest fight |
|---|---|---|---|
| New | 20 | 7 | 4 s |
| All points spent | 60 | 13 | 13 s |
| Free soul, 1,000 Tao | 46 | 12 | 6 s |
| Free soul, 5,000 Tao | 70 | 17 | 7 s |
| Free soul, 10,000 Tao | 100 | 24 | 10 s |

The test fails if one skill takes more than 45% of an equal's health, or if a new player dies to one skill of somebody with every point.

## Monsters

- **Key dungeons:** a setting left over from another mod made monsters hit 3 times and guardians 4 times as hard as written, so a Common monster dealt 15 and its guardian 32 to a player with 20 health. Both are 1 now. An untouched `balance.json` in an old world is updated; an edited one is left alone.

| Key | Monster damage | Monster health | Guardian damage | Guardian health |
|---|---|---|---|---|
| Common | 5 (was 15) | 24 (30) | 8 (32) | 80 |
| Uncommon | 7 (36) | 40 (80) | 11 (52) | 160 |
| Rare | 10 (72) | 70 (200) | 15 (92) | 300 (350) |
| Epic | 14 (144) | 110 (440) | 20 (152) | 550 (800) |
| Legendary | 20 (285) | 180 (1,200) | 30 (1,400) | 2,500 (24,000) |

- **Awakened monsters** (about 8 of 100 hostile spawns): Awakened +50% health and +25% damage (was +150% and +50%), Ascendant +150% and +50% (+400%, +100%), Sovereign +400% and +100% (+1,000%, +200%).
- Ordinary Minecraft monsters keep their own numbers.

## Not decided

- **Dragons are not fitted to this yet**, on GOD's word: they can be raised or lowered later. In the test a lone player with 1,000 Tao needs 79 minutes for a Wyrmling (10,000 health), and a Titan (250,000) is out of reach for one player.
- **The reset itself is not built.** Only an operator can lift the seal (`/eternia admin unseal`).
