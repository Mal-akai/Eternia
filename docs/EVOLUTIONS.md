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

Never spawned: every ghoul was a zombie that fed, so it keeps a zombie's height and stance: zombie, ghoul and skeleton should read as one body changing (GOD/Noxys). Based on the ghoul of the D&D SRD 5.2.1; model and texture are original (`tools/generate_ghoul.py`).

- **Claws paralyse** for 1.5 seconds. The victim is then safe from every ghoul's paralysis for 10 seconds, so a pack can't hold anyone in turns. Other undead are immune.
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

## Decided, not built

- **Races:** a human can degrade into a skeleton or a ghoul, and a ghoul can evolve into a human. Other races have evolutions too; Tensura's system is the reference. Forms in the file are plain ids, so a player race can be one, but nothing changes players yet.

## Open

- Whether a very old skeleton becomes something like a wraith.
