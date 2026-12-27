# Demonkind

Designed by GOD/Noxys (27 Dec 2026). The powers are theirs; every number, the essence costs and the names of single skills are Claude's first playtest values.

Demons are made of energy. **Mana is their life**: at 0 they come apart. They rise by devouring Tao: 35% of the Tao a creature still held when they killed it becomes **essence** (a zombie is worth about 35).

## Tiers

| Tier | Essence | Mana | What it opens |
|---|---|---|---|
| I Cambion | 0 | x2 | Dematerialize, Mana Sense, low arts (Hellspark, Pickpocket the Soul) |
| II Servitor | 1,000 | x2.5 | Half energy theft and spirit damage; pure metal weapons (iron, gold, copper, iron golems) hurt 50% more |
| III Constable | 5,000 | x3 | Ghosts walk through walls, Magical Sight, mid arts (Dread Parade, Umbral Step) |
| IV Adjudicator | 20,000 | x3.5 | Exorcism, Possession, high arts (Grave Hands, Nightfall Decree) |
| V Baron or Baroness | 60,000 | x4 | Command, Between Worlds, Soul Deal, Judgement, Soul Sight |

Each tier above the first also adds one heart. Tier, essence and birth survive death.

- **Walls:** block tag `eternia:stops_spirits` holds what a ghost cannot pass: bedrock, barriers and the like, and any mod's silver and lead (`#c:ores/silver`, `#c:storage_blocks/lead`...). Eternia itself has no silver or lead yet. A ghost out of Mana inside a wall is put back where it entered.
- **Contests** follow the tabletop: the target rolls a **d20 + bonus** against **8 + 2 x the demon's tier**. A 20 always holds, a 1 never does, bosses always hold. The demon sees the roll.
- **Exorcism** lifts harmful effects of a level below the demon's tier, throws out a possessing demon that is not stronger, and burns the undead.
- **Possession** needs ghost form. Creatures roll; players are asked in chat and can end it with `/eterniasoul expel`. A worn creature takes the blows and strikes with its own strength.
- **Command** works on `eternia:lesser_demons` (blazes, ghasts, vexes, magma cubes) and on demon players of a lower tier. Only Adjudicators get a roll.
- **Spirit world** (`eternia:spirit_world`): the same land without the living. Free for Barons both ways; players sneaking beside them come along and are put back after 5 minutes.
- **Soul deal:** a gift until death (3 hearts, 2 damage or 15% speed). When the signer dies, the demon collects all their Tao and 500 essence.
- **Judgement** needs a target below half health. Heaven heals the demon's side; hell (sneaking) gives Mana and double essence. Judged creatures leave no body to rise.

## For testing

`/demonkind <players> <tier 1-5> [birth]` (operators) makes demons of any tier. The launch test is `eternia.race.DemonTest`; `DEMON_ONLY=1 ./gradlew runServer -Psmoke` runs it alone.
