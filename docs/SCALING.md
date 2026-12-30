# How far a character can grow

Asked for by GOD/Noxys, 29 Dec 2026: abilities "need to be able to kill dragons some day", every stat needs a way to grow, and once the Physical and Magika Points are gone the soul must let players "scale super high as well". **Every number here is provisional.** The curves are in `eternia.power.Scaling`; `eternia.progress.Might` applies them.

## What makes a skill hit harder

Everything below multiplies together.

| What | How much |
|---|---|
| **Practice** (skill level) | up to +60% (as before) |
| **Rarity** of the ability, on its own skills | Rare x1, Epic x1.25, Unique x1.5, Legendary x2, Mythic x2.5, **Transcendent x3**. At most x1.25 against players |
| **Magika Power** circuit, on Mana skills | +10% a rank |
| **Melee strength**, on Stamina skills | +6% a rank |
| **The soul**, once Systemus' seal is gone | 1 + (maximum Tao / 750)². x2.8 at 1,000, x22.8 at 3,500, x45 at 5,000, **x179 at 10,000** |

- The soul also multiplies healing and shields. Tao skills take the square root of it, because they already grow with Tao.
- A weapon adds to a skill without the soul's strength, divided by the square root of the soul's multiplier, so a sword does not count twice.
- Shatterpoint, Sever and Melting Point now go through armour, as their texts always said. Data skills' shields now hold for 30 seconds or until broken; before, Minecraft threw them away.

## Every other stat

| Stat | From points (while sealed) | From the soul alone (once free, all points gone) |
|---|---|---|
| Health | +1 for every body rank | +66 at 1,000 Tao, +1,346 at 5,000, **+5,196 at 10,000** |
| Plain strikes | +1 a rank | +20 at 1,000, +500 at 5,000, **+2,000 at 10,000** |
| The 8 body stats | 10 ranks each | rises with Tao, **every rank full at 10,000** |
| The 6 circuits | 6 ranks each | the same |
| Mana and Stamina | the points themselves | + 60 + Tao / 4, in place of the 60 Systemus lends |

Trained ranks and the soul do not add up: the higher one counts. Pools refill by at least 1% (Mana, each second) and 1/40 (Stamina). Ten seconds after a fight a free soul mends 2% of its extra health each second.

The Soul Tree's Mana and Stamina perks now fill what skills are paid with. They did nothing for it before.

## Against dragons

Measured by the launch test (`MightTest`, "dragon slaying"): one player with **no points at all**, the Tao the dragon's own rank needs, no armour, Worldsong at level 100, hitting only the dragon's body. **The head takes about 3.6 times as much.**

| Dragon | Tao | Shatterpoint | Skills alone | Skills and a netherite sword |
|---|---|---|---|---|
| Wyrmling, 10,000 health | 1,000 | 91 | 22 min | 14 min |
| Youngling, 25,000 | 1,500 | 135 | 37 min | 26 min |
| Prime, 50,000 | 3,500 | 511 | 19 min | 12 min |
| Elder, 100,000 | 5,500 | 901 | 22 min | 12 min |
| Titan, 250,000 | 9,000 | 2,071 | 15 min | 10 min |

This is damage only: the dragon stands still in the test.

## Not decided

- **The reset itself is not built.** Only an operator can lift the seal (`/eternia admin unseal`), so nobody in survival gets the soul's part yet.
- Two unsealed players of equal Tao can kill each other with one practised capstone skill, as sealed players already could.
