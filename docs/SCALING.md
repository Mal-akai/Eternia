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

- **Players take 65% less from skills** than monsters do. Plain weapon blows are not lowered, except that Eternia metal-weapon hits have a final 45%-of-maximum-health cap against players. This leaves their full power against monsters.
- Not part of the sum, because they depend on the fight: what a build is strong or weak against, and elements.
- A weapon adds its damage to a weapon skill without strength and soul, so they do not count twice.
- Shatterpoint, Sever and Melting Point go through armour, as their texts always said. Data skills' shields hold for 30 seconds or until broken.

## Every other stat

| Stat | From points (while sealed) | From the soul alone (once free, all points gone) |
|---|---|---|
| Health | +2.5% for every body rank, +200% at most | +100% at once, **+400% at 10,000 Tao** |
| The 8 body stats | 10 ranks each | rises with Tao, every rank full at 10,000 |
| The 6 circuits | 6 ranks each | the same |
| Mana and Stamina | the points themselves | + 60 + Tao / 2, in place of the 60 Systemus lends |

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

**Always-on buffs** ([ABILITY_BUFFS.md](ABILITY_BUFFS.md)) may not decide a duel between equals. The same test tries every set: the best defence makes the shortest fight last **1.38 times** as long, the best attack ends it in **0.85** of the time. It fails above 1.4 or below 0.7. Fire and cold buffs count only against that element and are not in this measure.

**No burst decides it:** within 2 seconds one player takes at most half of another's full health, and what goes beyond that counts a quarter. The times above are for blow after blow with no defence; breath, dodges and guards make a real fight longer ([COMBAT_MECHANICS.md](COMBAT_MECHANICS.md#fights-between-players)).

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

## Dragons

Fitted on 30 Dec 2026 so that **each age comes within reach at the next stage of growth**. Measured by the same launch test: iron armour, a sword that adds 7, hits on the **torso only** and nothing misses. **A hit on the head does about 3.6 times as much**, and a real fight has pauses, so read the minutes as a rough guide.

| Age | Health | Attack | Meant for | Alone, at best | Also possible |
|---|---|---|---|---|---|
| Wyrmling | 800 (was 10,000) | 11 (150) | **all points spent** | 1.5 min | 4 new players, under a minute |
| Youngling | 1,800 (25,000) | 16 (250) | **a free soul, 1,000 Tao** | 5 min | all points, 4 min |
| Prime | 3,500 (50,000) | 22 (500) | **5,000 Tao** | 6 min | 3 with 1,000 Tao, 4 min |
| Elder | 6,000 (100,000) | 32 (750) | **10,000 Tao** | 8 min | 4 with 5,000 Tao, 3 min |
| Titan | 15,000 (250,000) | 40 (1,000) | **a group of full souls** | 22 min | 4 with 10,000 Tao, 6 min |

- Dragons take 20, 25, 30, 35 and 40% less damage by age (was 50 to 85%), and armour is 6 to 16 (was 20 to 44, which stopped 80% of every sword blow). One hit still takes 12% of their health at most. **Fire and explosions now count for both rules** too; before, a bomb went past them.
- Build, feeding and birth order change these numbers as before: a Tank is tougher, a Reaver hits harder, Light Dragons hit softer.
- **A whole breath of the hardest hitting dragon** (Fire, Reaver) takes 7 of 60, 37 of 46, 42 of 70, 47 of 100 and 73 of 100 health from the player its age is meant for if they step into nothing else and never dodge. A last stand hits 50% harder (was 85%).
- A dragon file in `config/eternia_dragonkind/dragons` that nobody changed gets the new numbers. One with its own numbers keeps them.
- **Mythical Beasts** come after the Titan: 40,000 health, 60 attack, for about six full souls. See [MYTHICAL_BEASTS.md](MYTHICAL_BEASTS.md).

## Bosses

Every boss has a level from 1 to 100, fitted to the same growth: 5 is a player without points, 55 one with every rank, 100 a free soul with 10,000 Tao. See [the ladder](BOSSES.md#the-ladder).

## Dragon weapons, armour and wings

They came from a game with thousands of health. **A dragon sword did 106 damage, enough to kill every player in one blow**, and its cast did up to 480 for 5,000 Mana.

- **Weapons:** 6 to 15 damage at their old speeds, about a third stronger than netherite. **Cast:** 15 to 32, grows with the soul like a skill, players take 65% less. **400 Mana**, 280 with the full set.
- **Armour:** light 18, normal 21, heavy 24 points in all (was 47, 64, 84). The heavy chest piece adds 8 health (60), the brooches 10 and 8 (100 and 80).
- **Wings:** their powers did over 32,000 damage and still hit creatures only. Now 10 + one and a half times the wearer's own blow. **Light wings** mend 1 + 2% of health every 2 seconds (was 40 + 35%).

## Dragon form

Half-dragons can turn into a dragon for 30 seconds every 3 minutes: **+30% health and +20% melee damage**. Skills do not get stronger, apart from Dragon Breath (12 in place of 10). A bigger target, no way through doors and 10 weak seconds afterwards are the price. Details: [DRAGONS.md](lore/DRAGONS.md#dragonification).

## Science weapons

Guns do not grow with their user, so a player without powers is about as strong with them as somebody at 1,000 Tao, and grown players outgrow them. Against dragons they fit as they are.

- **One bullet, cannonball or car takes at most 45% of a player's full health.** A rifle (20) or coilgun (24) could kill a new player in one shot.
- Bombs stay deadly on purpose: they are slow, loud, and anyone can stop them.

## Not decided

- Whether dragon fights should be shorter or longer.
