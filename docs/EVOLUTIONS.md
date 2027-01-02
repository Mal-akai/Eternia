# Evolutions: creatures that change form

Chosen by GOD/Noxys (26 Dec 2026). Undead are "more of a species rather than an illness or magic", and the system is meant as "a good framework for having racial evolutions or degrading". Code: `eternia.evolution`. What becomes what is data: `eternia/registry/evolutions.json`. **All numbers are provisional.**

## The undead

| From | To | When |
|---|---|---|
| Villager, pillager, vindicator, evoker, illusioner | Zombie villager | 30 seconds after death, if the body is left unburied |
| Zombie, zombie villager, husk, drowned | **Ghoul** | 3 meals since it last had new flesh |
| Zombie, zombie villager, ghoul | Skeleton | 3 Minecraft days without a meal |
| Husk | Parched | same |
| Drowned | Bogged | same |
| Skeleton, stray, parched, bogged | Zombie, zombie, husk, drowned; a zombie villager if it used to be a person | 5 seconds after any Regeneration (splash, lingering or tipped arrow) |

- **Burying:** put a solid block where the body fell. Souls drift up from the spot until then. Fire, lava, explosions and the void leave no body.
- **Limits:** a body stays dead if 12 undead are already within 32 blocks, on Peaceful, or if monster spawning is off. At most 32 bodies wait per dimension. Waiting bodies are not saved when the server stops.
- **The same person all the way:** soul, age, growth, gear, job, trades and reputation carry over. A cured illager becomes a villager without a job.
- **Who doesn't rot:** creatures named by a player, babies, creatures from spawners, and zombie villagers being cured.
- **Meals:** whatever it kills. Undead holding one of the 16 places also hunt animals when hungry; ordinary zombies leave animals alone, to spare farms.

## The ghoul

Never spawned: every ghoul was a zombie that fed, so it keeps a zombie's height and stance: zombie, ghoul and skeleton should read as one body changing (GOD/Noxys). The name is traditional folklore; this is Eternia’s undead progression, with its own model and texture (`tools/generate_ghoul.py`).

- **Grave chill:** claws weaken living foes (Weakness II) for four seconds, with eight seconds of immunity to the next chill. Other undead are immune.
- **It hunts:** players and villagers on sight, animals about once a day, and it pounces.
- **Sunlight** doesn't burn it.
- **It still has to eat.** After 3 days without a meal it rots to a skeleton like any zombie.
- **It remembers who it was,** so its bones can still be brought back and cured.

## The 16 places

A monster deserves a place if it is seasoned (1.5 times its birth Tao), has killed a player, or died as a person and rose. While all 16 places in a dimension are taken:

- a holder hunts another holder within 96 blocks when it is hungry, about once a day;
- anyone else who deserves a place hunts the nearest holder;
- the winner takes 35% of the loser's Tao and the place. Nobody loses a place to time.

Creepers don't join in, and nobody challenges something with more than twice its health. Only loaded areas count. Each looks at the 16 holders once every ten seconds, never at the area around it.

## Players

"Dying to a zombie? Like the infection spread" (GOD/Noxys). Code: `eternia.race.Undeath`. Player races are forms in the same file, written `race:human`.

| From | To | When |
|---|---|---|
| Any birth of humankind | **Ghoul** | Killed by a zombie of any kind, a ghoul, or a ghoul player. A villager's odds: never on Easy, half the time on Normal, always on Hard |
| Ghoul | Skeleton | 3 Minecraft days of play (an hour) without meat or a kill; it is warned a day before |
| Skeleton | Ghoul | 5 seconds after any Regeneration |
| Ghoul | What they were born as | A minute after eating a golden apple with Weakness |
| Ghoul | What they were born as | It has taken 1,000 Tao from its kills (or as much as it can hold, if that is more) and sleeps through a night. Each kill counts for its full worth, 35% of the creature's Tao and less for killing one kind over and over, even while The One's seal holds the soul to 10 Tao |

- **Both:** the undead leave them alone until struck, bosses excepted. No drowning, poison or hunger sickness. Light hurts half as much again, and powers against the undead work on them.
- **Ghoul:** bare claws deal 3 more damage and apply grave chill like the creature's. Only meat and fish feed it, and a kill gives 3 food.
- **Skeleton:** never hungry and heals slowly, arrows deal a quarter more, 2 hearts fewer, burns in sunlight without a helmet.
- **What stays:** abilities, skills, points and the Wish. Humankind's double mastery is lost until they are human again.
- **Only humankind turns.** Half-dragons and half-demons can't be infected.
- **Look:** a ghoul keeps the player's own skin under dead flesh; a skeleton is bones (`tools/generate_undead_players.py`).
- **Testing:** `/evolve <players> ghoul`, `skeleton`, `human`, `elf` (or another birth of [Humankind](HUMANKIND.md)), `lizardfolk`, `dragon` or `vampire`.

## Born different: elves and halflings

"Humans born with absurd amounts of mana compared to physical points [...] they are an elf. [...] Halflings being the opposite" (GOD/Noxys). Code: `eternia.race.Birth`. Nobody picks them. **12 in 100 souls are halflings and 12 are elves** ("lets make it like 10-15"). The White Room shows it on the **race wheel** after the player confirms Humankind. Only the paid race reroll spins it again. Existing characters stay human.

| | Elf | Halfling |
|---|---|---|
| Mana | 4 times a human's, and 2% comes back every second | A twentieth of a human's |
| Stamina | Half | Double |
| Health | 2 hearts fewer | 3 hearts more |
| Melee damage | 0.5 less | 2 more |
| Training | Magika comes fast | Workouts give 5 points; the best human gets 3 |
| Body | Long ears in the player's own skin colour | 70% height, 10% faster |

Both are humankind: they keep the Wish and the double mastery. Mana and stamina follow the soul, so an elf who turns ghoul keeps an elf's mana, and is cured back into an elf.

## Turning into a dragon

"Eating a set amount of dragon hearts or eating a certain tier of heart the dragons magic starts to take over and convert your body which does give you dragon magic" (GOD/Noxys). Code: `eternia.race.DragonBlood`. Works on every birth of humankind.

A heart is worth 1, 3 or 8 by the age of its dragon (the third, fourth and fifth age; younger ones leave no heart). The tooltip says which. Hearts set how far the change can go, and the body follows at 8 hearts per hour of play, so the whole change takes three Minecraft days. Eating more is the only way further, and nothing undoes it.

| Hearts | Body | What it gives |
|---|---|---|
| 1 | Still human | The mana surge: mana grows all the way to 4 times and 1% comes back every second |
| 2.5 | First scales | Dragon Eye and Dragon Claw to unlock in Codex > Racial, 1 heart, 1 armor, 0.5 damage more than before |
| 5 | **Lizardfolk**: hide, snout, claws, tail | Dragon Breath, 2 hearts, 3 armor, 1.5 damage more than a human |
| 8 | **Half-dragon**, the same race as a born one | Everything a half-dragon has, wings included |

- **Element:** the kind of heart eaten most, over their Word's.
- **Undead:** the change stops while the body is dead and goes on after the cure. Lizardfolk can't be infected any more.
- **Lizardfolk** are still partly human: they keep the double mastery until the wings come.
- **Look:** the scales grow over the player's own skin (`tools/generate_half_dragon.py`).

## Elves who drink blood

"Elves should evolve into vampire after consuming a set amount of humankind blood" (GOD/Noxys). Code: `eternia.race.Vampire`. **20 drinks** turn an elf.

- **Drinking:** sneak and use an empty hand on a grown villager, wandering trader, illager or human player (tag `eternia:humankind`) who is asleep or below 30% health. It takes a second and a half of standing still ("it has to be deliberate"): moving, standing up or being hit breaks it off, and it can't start within 3 seconds of a blow. It takes 2 hearts, however strong the drinker is, gives food and 2 hearts, and that person has no more to give for 10 minutes. Villagers and golems take it as the attack it is. Players are only bitten where they can be hurt.
- **Vampire:** an elf's mana, a human's stamina, 2 hearts and 3 damage more than a human, 15% faster, sees in the dark. Each feed gives Regeneration II for 10 seconds. May also bite villagers and illagers who are awake.
- **The price:** burns in sunlight without a helmet, light hurts half as much again, only blood feeds it, and Humankind's double mastery is lost.
- **Alive, not undead:** zombies attack vampires, can't infect them, and potions work as usual. There is no way back yet.
- **Dragon hearts:** the blood ends whatever a heart had begun, and hearts do nothing to a vampire.
- **Look:** pale skin, red eyes and fangs over the player's own skin, and the elf's ears.

## Decided, not built

- **Other races** have evolutions too; Tensura's system is the reference.

## Open

- Whether a very old skeleton becomes something like a wraith.
