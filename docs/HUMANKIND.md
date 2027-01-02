# The births of Humankind

GOD/Noxys, 2 Jan 2027: "humankind needs to be human in its appearence no tails no scales no wings", "maybe a natural born vampire or maybe your a polymorph", and "every race should have a passive and active ability with humans getting an additional random skill cause of the wish". **Except for elves and halflings, the list, every number and every name here is Claude's, not confirmed.** Code: `eternia.race.HumanKind`.

Picking **Humankind** spins the race wheel. All nine look like people, whatever is inside:

| Birth | Chance | Always | Bad | Skill from birth |
| --- | --- | --- | --- | --- |
| **Human** | 40% | Skills grow twice as fast, like for all of Humankind | | **Human Spirit**: shake off bad effects and heal |
| **Elf** | 12% | 4x mana, refills fast | Half the stamina, 2 hearts fewer | **Moonlance**: a lance through everyone in its way |
| **Halfling** | 12% | 2x stamina, 3 more hearts, fast | Almost no mana, small | **Tumble**: roll, and nothing can hurt you |
| **Dhampir** | 6% | **Born half vampire:** kills heal 2 hearts, sees in the dark, walks in the sun | Light magic hurts half as much again | **Crimson Edge**: pay with blood, cut everyone ahead |
| **Seer** | 6% | Dodges 8% of blows, hunters glow, 1.5x mana | 2 hearts fewer | **Omen**: most blows miss for 6 seconds |
| **Aasimar** | 6% | Heals and hits harder by day, 1.5x mana | Weaker hits at night | **Healing Light**: heals friends, burns the undead |
| **Berserker** | 6% | **Survives a killing blow** every 5 minutes, strong | Half the mana | **Blood Rage** |
| **Polymorph** | 6% | Wounds close by themselves, monsters notice them late | 1 heart fewer | **Borrowed Face** |
| **Nullborn** | 6% | **Magic hurts half as much**, 1 more heart | Almost no mana | **Dead Silence**: ends magic nearby |

- **Borrowed Face:** look at a player or someone of a city and you have **their face and name** for 5 minutes, until you hurt a player. Look at a monster and **its kind leaves you alone** for a minute. The list of players (Tab) keeps the real name.
- **Turned bodies have a skill too:** vampire **Blood Mist**, ghoul **Grave Lunge**, skeleton **Bone Volley**, lizardfolk **Dragon Claw**. It goes when the body does.
- **All of them can turn** into a ghoul or lizardfolk, as humans do. Only elves become vampires.
- **`/races off seer`** takes one off the wheel, **`/races on seer`** brings it back. The human's chance fills the gap.

## Humanity's Wish

Everybody of Humankind gets **one extra skill that nobody chose**, out of 26 (`wish_...` in `race_skills.json`), from Rare to Legendary. It used to follow from the account, so the same player always got the same one: "Spicy" (fire resistance after something hot) was one of those. **Every new character now rolls its own**, and it is learned and on a key at once. It survives a race reroll.

## For developers

- The journal's `race` is the birth itself (`dhampir`). The roll waiting in the White Room is `humanOffer`; `leaning` (1 to 100) still decides which training comes easier.
- `HumanKind.own(player)` names the one skill that comes with any body of any race, and `HumanKind.hand` gives it.
- Launch test: "humankind OK": it also fails when any race has no passive text or no skill. Short run: `DEMON_ONLY=1 ./gradlew runServer -Psmoke`.
