# Creature lives: growth and instincts

Chosen by GOD/Noxys (26 Dec 2026): every creature's soul is tracked and grows by itself "from hunting or living", and creatures should "feel more like real creatures rather then mindless mobs". Code: `eternia.life.LifeStory` (rules), `Growth`, `Instincts`. **All numbers are provisional.**

## Growth

| Source | Rule |
|---|---|
| Living | +25% of birth Tao × √days lived: 1.25× after 1 Minecraft day, 2× after 16, 3× after 64. Counts while the area is unloaded. |
| Eating | A creature that kills another takes 35% of its Tao and grows by that much. Dragons take 85%. |
| Killing a player | It grows by 15% of the player's maximum Tao. The player loses nothing extra. |
| Cap | Animals 3× birth Tao, monsters 5×, dragons none. |
| The young | Hold 30% until grown. |
| Commoners (villagers) | Never grow. The few born strong grow like monsters. |
| Spawner and command creatures | Never grow from living, only from eating. |
| Golems | Never eat. |

- **Body:** for every +100% Tao, +50% health, +25% damage and +8% size (at most +20%). Dragons, mythical beasts, mimics and anything with 300 or more base health keep their own bodies.
- **Pets** grow too.
- **Lost Tao** comes back at half its capacity per day.
- **Staying in the world:** monsters at 1.5× or more, or that have killed a player, don't despawn. At most 16 per dimension; Peaceful still clears them. Awakened monsters stay anyway and don't use up a place. Who gets a place: see `docs/EVOLUTIONS.md`.
- **Soul Sight** also tells you if a creature is young, old, a practised hunter, or has killed a player.

## Instincts

- **Hunger:** predators hunt about once a day, only prey no tougher than about one and a half times themselves, never pets, leashed or named animals. Full predators ignore prey.
- **Herds:** hurt one and those of its kind within 10 blocks scatter. Prey runs when it is hunted.
- **Memory:** an animal you hurt avoids you for two days, unless you sneak, hold its food or feed it.
- **Fear of death:** a monster with a mind, under 30% health and losing, runs once for 6 seconds and calls its kind. Undead, slimes, constructs and creepers never do.
- **Seasoned undead** walk out of the sun.

### Piglins and hoglins

Asked for by GOD/Noxys (26 Dec 2026). Code: `Tribes`. Minecraft runs these two on a "brain" of memories, so their instincts work by changing what they remember.

- **Hunger:** piglins hunt hoglins about once a day instead of every 30 seconds to 2 minutes. A kill feeds every piglin within 12 blocks, but only the killer takes the Tao. Pork picked up off the ground fills them too.
- **Herds:** hurt a young hoglin and every grown one within 16 blocks attacks you.
- **Fear of death:** both run once for 6 seconds under 30% health when losing.
- **Memory:** one that ran from a player remembers them for two days. Alone, it backs away. With two or more grown ones of its kind in sight, it attacks, and for piglins gold armour stops helping. Gold makes a piglin forget it, and feeding a hoglin crimson fungus does the same (a hoglin still attacks players on sight, as always).
- Piglin brutes are unchanged: they fear nothing. Zombified piglins and zoglins are undead.

### Villagers, the common people

Asked for by GOD/Noxys (26 Dec 2026): "the lowest class human bottom of the barrel for stats the commoners and peasants", while "occasionaly like an human some should be born exceptionally strong but the majority should be base human stats". Code: `Folk`.

| Born | How many | Tao | Health | Damage |
|---|---|---|---|---|
| **Commoner** | nearly all | 90 to 110 (a new player has 200) | 20 | 1, and they don't fight |
| **Gifted** | 1 in 40 | 300 to 600 | 30 | 4 |
| **Born hero** | 1 in 400 | 1,000 to 2,000 | 60 | 8 |

Health and damage also move a little with their Constitution and Strength. Race, scores, Mana and looks: [PEOPLE.md](PEOPLE.md).

- **Living doesn't make a commoner stronger.** The gifted and heroes grow from age and kills, up to 5 times. What someone is born as survives death, undeath and the cure.
- **You can't see it from outside.** Soul Sight reads "a commoner", "born gifted" or "born to be a hero".
- **Names:** a villager without a job is called Commoner, a nitwit Peasant. The rest keep their trade's name.
- **Word gets around:** hurt one and everyone within 16 blocks runs and hears who did it. Minecraft's own gossip spreads it further.
- **A bad name** (reputation -50 or worse): commoners run from you within 8 blocks unless you sneak. At -100, about one murder in front of a witness, nobody who knows will trade.
- **Making amends:** sneak and give emeralds. One makes up for a blow, five for a murder. Killing a monster that was after them earns thanks.
- **The gifted fight** monsters near the village, and you if you hurt one of theirs. Below 30% health they run too.
- **Older worlds:** villagers already met keep the soul they had, so a few more of those may count as gifted.

Who is a predator, prey, mindless or never eats is set by the entity type tags `eternia:predators`, `prey`, `mindless` and `never_eats`, so it can be changed without code.

## Cost

Everything is saved on the creature itself. Numbers are worked out when it loads, when it eats, and once a minute. On the development machine one update took about 0.0024 ms, and 300 mixed creatures took 3.4 to 3.9 ms per tick with the system and 3.7 to 3.9 ms without it: no measurable difference.

## Not done

- Creatures run by Minecraft's "brain" system (goats, wardens) grow but have no new instincts.
- Hunts that would have happened in an unloaded area are not simulated; only the time lived counts.
- Demonkind have no cap in the lore, but no such creature exists in the mod yet.
