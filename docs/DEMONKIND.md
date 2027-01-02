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
- **Soul deal:** a gift until death (3 hearts, 2 damage or 15% speed). When the signer dies, the demon collects all their Tao and 500 essence, or finds the essence waiting at the next login.
- **Judgement** needs a target below half health. Heaven heals the demon's side; hell (sneaking) gives Mana and double essence. Judged creatures leave no body to rise.

## Marks

Every demon has marks on the skin. **How far they reach shows the tier, pattern and colour show the birth.** Armour covers them, invisibility hides them, and nobody can switch them off. (Claude's design, 30 Dec 2026.)

| Tier | Marks on |
|---|---|
| I | one forearm |
| II | both arms |
| III | also chest and back |
| IV | also legs and cheeks |
| V | also the brow, with a glow round every line |

At night a mark is never darker than light level 3 x tier, so a Baron's burn in the dark. Patterns: **cracks** (Cambion), **rings** (Virtues), **thorns** (Sins), **smoke** (Djinn), **vine** (Fae), **small print** (Devil), **stripes** (Diablo). `tools/generate_demon_marks.py` draws them; `eternia.race.client.DemonMarks` puts them on.

## Births

Spun once on the **race wheel** of the White Room, and it stays: free ability rerolls do not touch it. The paid race reroll spins again, which living demons can buy too (4 God Coins). A reroll keeps tier and essence. Demons from before this are plain Cambions.

51% plain Cambion, 12% each for Djinn, Fae, Devil and Diablo, **1% a legend**: an even chance among the 14 Virtues and Sins. A legend is announced to the server. Powers below work from tier I and grow with the tier.

**Every Virtue:** a halo in its colour, healing +25% (what they receive, and what their skills do to others), Exorcism from birth that ignores how strong a curse is and burns the undead twice as hard, and **Death Ward**: for 10 seconds nothing within 12 blocks can die, friend or foe.

| Virtue | Colour | Power |
|---|---|---|
| Humility | purple | *Bow Your Head:* a foe loses 30 to 70% of its health, damage and armor for 30 s, never below the caster's own |
| Charity | gold | *Take Mine:* lends 30% of the body to another until taken back or either dies; healing of others +50%, own bonus off |
| Chastity | pink | *Hands Off:* 20 s barrier on both; no curse, charm or stat change gets through |
| Kindness | green | *Be Nice:* calm foes, brave friends or dazed foes; immune to fear and charm |
| Temperance | orange | *That's Enough:* seals a creature's magic (players keep Stamina skills, creatures' magic does a quarter); a resisted seal still holds 4 s |
| Patience | red | *I Saw That Coming:* shows danger, time to nightfall, dodges some blows; always reads remaining life |
| Diligence | blue | *Get To Work:* haste, speed, strength and regeneration for whoever it is cast on |

**Every Sin:** a broken halo, a faint aura, forced Possession (players get a saving throw, 10 s), and creatures roll with disadvantage against its Judgement and Command.

| Sin | Colour | Power |
|---|---|---|
| Pride | purple | *Know Your Place:* stronger foes near are weakened and their magic sealed, bosses included if they fail; weaker ones freeze |
| Greed | gold | *Mine Now:* takes health, damage, armor, Mana and one blessing for 30 s |
| Lust | pink | *Love Me:* a creature fights for the Sin; a player is weakened |
| Envy | green | *Anything You Can Do:* copies size, health, damage, armor and gifts for 60 s |
| Gluttony | orange | *Eat Magic:* eats Mana, Tao and blessings, or curses on itself; a quarter of any magic that hits becomes Mana |
| Wrath | red | *Say That Again:* all monsters near attack; each blow taken is +6% damage, up to +60% |
| Sloth | blue | *Five More Minutes:* stops a foe and those near it; resisting still slows |

**Djinn** grant three wishes a day (life, riches, power, home); a 1 on the d20 grants it to the letter. **Fae** play one of eight random pranks. **Devils** make soul deals from birth and earn double. **Diablo** have two more hearts, one more damage, horns and a Beast Form.

## For testing

`/demonkind <players> <tier 1-5> [birth]` (operators) makes demons of any tier. The launch test is `eternia.race.DemonTest`; `DEMON_ONLY=1 ./gradlew runServer -Psmoke` runs it alone. `-Deternia.demonlook=true` on the client saves pictures of the halos, a worn ravager, the marks and the spirit world; add `-Deternia.demonmarks=true` for the marks alone.
