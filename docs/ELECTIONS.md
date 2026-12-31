# Elections: ruling Veyr

A player can become ruler of Veyr, by vote. The lore behind it is the Charter in [VEYR.md](lore/VEYR.md); citizens and houses are in [HOUSES.md](HOUSES.md). Every number and name here is **provisional**.

## The rules in short

- **Everyone in the city has one vote:** about 158 grown people of Veyr, and every player who is a citizen. Nobody's vote counts more.
- **Being strong doesn't help.** The city looks at what you promise, what you did for it, and whether you listen.
- **The crown gives no strength in a fight.** It is gold on your head, no item and no armour.
- It works alone and on a full server.

## Becoming ruler

1. **Stand:** be a citizen with **300 Merit** (or a Noble) and talk to **Vera Fairweather** in the palace.
2. **Promise two of eight things.** If you win, every citizen gets what a Member of that house gets.
3. **Campaign:** talk to people in Veyr and ask for their vote. They tell you what worries them. Give the right answer. Once per election you can also **debate** with Vera: three questions, and every answer pleases some and annoys others.
4. **Win more than half.** If nobody does, the first two go into a **second ballot**, and everybody votes again.

**King Ilyan and Rhen Ashdown** stand in every election. Up to six players can join them.

**Voting:** `/crown`, or the last tab of the house book. You can change your vote until the end. The page shows what the city thinks today; players' votes stay secret until the count.

| Promise | House | Every citizen gets |
| --- | --- | --- |
| Strong walls | Bastion | More monster parts, 8% of the time |
| Open schools | Lantern | Enchanting leaves the ink unused 10% of the time |
| Care for all | Mercy | Plants near you grow 40% faster |
| Bread first | Hearth | One more from ripe crops 10% of the time |
| Fair trade | Measure | 5% more coins |
| Sound homes | Arch | One more from ore 6% of the time |
| Busy workshops | Anvil | Forge as if 1 smith rank higher |
| Safe roads | Horizon | 15% less tired by heat and cold |

It adds to your own house's perk. Ilyan rules at the start: Busy workshops and Open schools. Rhen promises Strong walls and Sound homes.

## How long it takes

| | One player citizen | Two or more |
| --- | --- | --- |
| Election | 3 Minecraft days (1 hour of play) | 24 real hours |
| Second ballot | 1 Minecraft day | 12 real hours |
| Reign before the next election | 12 Minecraft days (4 hours of play) | 7 real days |

- While Ilyan or Rhen rules, the next election starts when a player stands. The very first one can start at once.
- A player's reign ends with a new election. **It doesn't go on by itself:** stand again.
- Operators can set real hours: `/people admin crown hours <vote> <second ballot> <reign>`. 0 means the usual time.

## Ruling

Talk to **Oswin Vale**:

- **A petition** every Minecraft day: two answers, each pleases one group and annoys another. They remember it at the next election. Pays 100 copper and 5 Merit.
- **A feast** every 4 Minecraft days (48 real hours with more players): everyone online eats their fill, and every citizen gets a common satchel.
- **Your title:** King, Queen, or just your name.
- **Give the crown back** whenever you like. Then the city votes at once.

The first time you win you get an epic satchel.

## What happens to Ilyan and Rhen

- **If Ilyan loses**, he goes back to House Lantern, in other clothes and with other things to say. The throne is free.
- **If Rhen wins**, she is Queen Rhen, and still works at House Bastion.
- Both stand again next time. Nobody is anybody's enemy.
- **If you lose**, you keep everything and can stand again.

## How the city decides

Each person gives every candidate points, and votes for the highest. The page shows the same count.

| What | Points |
| --- | --- |
| Their own opinion, new for every election | 0 to 6 |
| You promised what worries them | 4 |
| Your Merit (300 is 2, 600 is the most) | up to 4; Ilyan and Rhen have 4 |
| You are of their house | 2 |
| Acquaintance, good friend, dear friend | 1, 3, 5 |
| You asked: wrong answer, right answer, right and promised | 1, 4, 6 |
| The debate, by what worries them | -0.5 to 1.5 for each answer |
| Your petitions, if you ruled last | -2 to 2 |

In the launch test a player who does nothing after standing gets about **26%**, about **34%** after the debate, and about **43%** after listening to a third of the city, with three names on the list.

Envoys are guests, and children are children: they don't vote.

## For developers

- **Data:** `eternia/registry/crown.json`: promises, worries, debate, petitions, and who always stands. A promise is a house id, so its effect is that house's Member perk in `houses.json`.
- **Rules:** `Crown`. **Talks:** `CrownTalk`. **Page:** `CrownSync`, `CrownScreen`. **The crown on the head:** `CrownLook`.
- **The cast follows the crown:** in `cast.json` a person can have `after_…` lines (Ilyan without the crown) and `crown_…` lines (someone else with it), for name, title, look and everything they say. Lines that speak of "the King" are left out while Ilyan doesn't rule.
- Saved per city id (`eternia:crown`), so another city can have a government of its own kind. Ordel's people have no vote here.
- **Operators:** `/people admin crown ready`, `stand`, `open`, `count`, `wear`, `reset`. They are also in the playtest menu under Me.
- **Test:** `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` says "elections OK" and prints the shares above.
