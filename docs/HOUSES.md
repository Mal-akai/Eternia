# Citizens of Veyr and the Great Houses

What a player can be in Veyr. The lore behind it is in [VEYR.md](lore/VEYR.md); the people are in [PEOPLE.md](PEOPLE.md).
Every number and name here is **provisional**.

## The rules in short

- **Nobody has to join.** Every service in the city works for visitors too, and a citizen may stay **independent**.
- **Everyone may join**, whatever their race, Virtue, Sin or ability. Nothing is inherited.
- **No perk helps in a fight.** Duels stay fair.
- **Four things are kept apart:** citizen, house and rank, the honour of Noble, and Guild rank. Losing or changing one leaves the others alone.

## The way up

| Step | How | What you get |
| --- | --- | --- |
| **Citizen** | **3 favours** in the city, or Guild rank **D**. Then swear the oath with **Oswin Vale** in the palace | Services cost **5% less** |
| **Member** | Talk to a house's **Head** in their hall and do one **first task** | The house's perk, its banner, daily work |
| **Fellow** | **50 Service** | Better perk, an uncommon satchel, the house crest |
| **Steward** | **150 Service** | Best perk, a rare satchel |
| **Noble of Veyr** | **300 Merit** and **3 good friends** in the city from outside your own house. Ask **Thalen Oakhart** | Everyone on the server hears it. An epic satchel, a banner, "Noble" behind your name |

## Merit and Service

- **Merit** is what you did for the **city**. It is never lost.
- **Service** is what you did for **one house**. If you leave, that house remembers it.

| What | Merit | Service | A day |
| --- | --- | --- | --- |
| A favour for anyone in the city | 3 | 3, if they are of your house | first 5 |
| A piece of house work | 5 | 5 | 3 |
| Everyday deeds (below) | 1 | 1 | 5 |

- **House work** is asked for by the Head: bring something or carry a message, for about 25 to 90 copper. All three done pays **10, 30 or 60 copper** more, by rank. The whole house gets the same three, and never the same ones two days running.
- **Leaving:** say so to the Head. The next house takes you from the **next Minecraft day** on.

## The houses

| House | What it gives (Member / Fellow / Steward) | What counts by itself |
| --- | --- | --- |
| **Hearth** | One more from ripe crops and wild plants 10 / 20 / 30% of the time | Harvest, breed animals |
| **Arch** | One more from ore 6 / 12 / 18% of the time | Dig stone |
| **Measure** | 5 / 10 / 15% more coins from bounties, favours and house work | Trade |
| **Lantern** | Enchanting leaves the ink unused 10 / 20 / 30% of the time | Enchant, finish research |
| **Mercy** | Plants near you grow 40 / 80 / 120% faster | Pick ripe wild plants |
| **Bastion** | One more monster part 8 / 16 / 24% of the time | Kill monsters (not from spawners) |
| **Anvil** | Forge as if 1 / 2 / 3 smith ranks higher | Mine ore, forge |
| **Horizon** | 15 / 30 / 45% less tired by heat and cold | See new lands |

Perks add to what skills give, through the same `Crafts`.

## Where players see it

- **`/veyr`**, a right-click on a house's **crest**, or the card on the Codex page **World, Today** opens the house book: your rank, today's work, all eight houses and the players in them.
- The people of Veyr greet members of their own house and Nobles differently. The player list shows rank and house.

## For developers

- **Data:** `eternia/registry/houses.json`. Task ids are saved, so **never change one**. Add tasks freely.
- **Rules:** `Civic`. **Talks:** `CivicTalk`. **Page:** `HouseSync` and `HouseScreen`. A new everyday deed is one line: `Civic.did(player, "id")` plus its worth in `houses.json`.
- **Offices and other cities:** everything is saved per city id (`veyr`). `Register` is the public list of citizens, also of players who are **offline**, with house, rank, Merit and since when. **Veyr is an NPC city (GOD's decision, 31 Dec 2026):** no player can rule it or be Head of a house. Steward and Noble are the top. Players who want to rule do that in a city of their own.
- The state is kept through death. **Reincarnating** ends citizenship, house and friendships; the new life starts as a visitor.
- **Operators:** `/people admin civic citizen`, `join <house>`, `service <n>`, `noble`, `day` (a new day of work), `forget`. They are also in the playtest menu under Me.
- **Test:** `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` says "great houses OK".
