# The births of Humankind

GOD/Noxys, 2 Jan 2027: "humankind needs to be human in its appearence no tails no scales no wings", "maybe a natural born vampire or maybe your a polymorph", and "every race should have a passive and active ability with humans getting an additional random skill cause of the wish". **Except for elves and halflings, the list, every number and every name here is Claude's, not confirmed.** Code: `eternia.race.HumanKind`.

Picking **Humankind** spins the race wheel. All nine look like people, whatever is inside:

| Birth | Chance | Always | Bad | Skill from birth |
| --- | --- | --- | --- | --- |
| **Human** | 40% | Skills grow twice as fast, like for all of Humankind | | **Human Spirit**: shake off bad effects and heal |
| **Elf** | 12% | 4x mana, refills fast | Half the stamina, 2 hearts fewer | **Moonlance**: a lance through everyone in its way |
| **Halfling** | 12% | 2x stamina, 3 more hearts, fast | Almost no mana, small | **Tumble**: roll, and nothing can hurt you |
| **Dhampir** | 6% | **Born half vampire:** kills heal 2 hearts, sees in the dark, walks in the sun | Light magic hurts half as much again | **Crimson Edge**: pay with blood, cut everyone ahead |
| **Seer** | 6% | Dodges 8% of blows, hunters glow, 1.5x mana | 1 heart fewer | **Omen**: most blows miss for 6 seconds |
| **Aasimar** | 6% | Heals and hits harder by day, 1.5x mana | Weaker hits at night | **Healing Light**: heals friends, burns the undead |
| **Berserker** | 6% | **Survives a killing blow** every 5 minutes, strong | Half the mana | **Blood Rage** |
| **Polymorph** | 6% | Wounds close by themselves, monsters notice them late | 1 heart fewer | **Borrowed Face** |
| **Nullborn** | 6% | **Magic hurts half as much**, 1 more heart | Almost no mana | **Dead Silence**: ends magic nearby |

- **Borrowed Face:** look at a player or someone of a city and you have **their face and name** for 5 minutes, until you hurt a player. Look at a monster and **its kind leaves you alone** for a minute. The list of players (Tab) keeps the real name.
- **Turned bodies have a skill too:** vampire **Blood Mist**, ghoul **Grave Lunge**, skeleton **Bone Volley**, lizardfolk **Dragon Claw**. It goes when the body does.
- **All of them can turn** into a ghoul or lizardfolk, as humans do. Only elves become vampires.
- **`/races off seer`** takes one off the wheel, **`/races on seer`** brings it back. The human's chance fills the gap.

## Bitten: the lycan

Somebody of Humankind who is hit by an **angry wolf at night** (4% a bite) or by a **werewolf in its beast form** (5% a blow) can become a **lycan**. By day a lycan looks human, with 2 more hearts. **Every night the beast comes out**, wanted or not: stronger, faster, tougher, bigger, hungrier. Gold hurts twice as much. Skill: **Moon Howl**. **Cure:** a golden apple while you have Weakness; you are again what you were born as. Code: `eternia.race.Lycan`.

## Higher forms

Every birth has one higher form, reached by living the way its kind does. The race and the look stay the same. The bar is in **Codex > Racial**. Code: `eternia.race.Rise`.

| Body | Becomes | By | Gains |
| --- | --- | --- | --- |
| Human | **Hero** | Slaying 150 monsters | 2 hearts, stronger hits |
| Elf | **Dark elf** | Living 30 minutes in the dark deep below the ground | Sees in the dark, much stronger hits |
| Halfling | **Lucky one** | Slaying 60 monsters twice its size | Luck, dodges 5% of blows |
| Dhampir | **Nightblade** | Slaying 100 monsters at night | Kills heal 4 hearts, stronger hits |
| Seer | **Oracle** | Surviving 100 blows | Dodges 5% more, 1 heart |
| Aasimar | **Saint** | Laying 80 undead to rest | Healing Light heals 5 hearts, 2 hearts |
| Berserker | **Warlord** | Slaying 100 monsters below half health | Refuses death every 3 minutes, stronger hits |
| Polymorph | **Doppelganger** | Borrowing 15 faces or smells | A face lasts 15 minutes, 2 hearts |
| Nullborn | **Magebane** | Taking 300 magic damage | Magic hurts a quarter as much, 1 heart |
| Lycan | **Lord of the pack** | Slaying 100 monsters at night | 2 hearts, stronger hits |
| Vampire | **Vampire lord** | 40 more drinks | **The sun no longer burns**, 2 hearts |

## Humanity's Wish

Everybody of Humankind gets **one extra skill that nobody chose**, out of 26 (`wish_...` in `race_skills.json`), from Rare to Legendary. It used to follow from the account, so the same player always got the same one: "Spicy" (fire resistance after something hot) was one of those. **Every new character now rolls its own**, and it is learned and on a key at once. It survives a race reroll.

## Small things only one birth can do

Every birth has one **knack**: no number in a fight, just something that makes you glad you are one. It works from the first minute, costs little or nothing, and stands in **Codex > Racial** and in the White Room. And in the cities somebody has **a small present for your kind, once a day** (ask them "Anything for my kind?"). Ideas and numbers are Claude's, not confirmed. Code: `eternia.race.Knack`.

| Birth | Small thing only it can do | Who has a present, once a day |
| --- | --- | --- |
| **Human** | **Friends come easy:** people like you a little more after every chat, gift and favour | Baker, 3 bread |
| **Elf** | **Green hands:** sneak and touch a crop or sapling with a bare hand and it grows. Costs 12 Mana | Gardener, 2 oak sapling |
| **Halfling** | **Second breakfast:** every meal fills you twice | Innkeeper, 2 pumpkin pie |
| **Dhampir** | **Smells the dead:** sneak for 2 seconds and every undead within 32 blocks glows | Healer, 2 cooked beef |
| **Seer** | **Reads the sky:** sneak for 2 seconds under open sky to know when the weather turns | Storyteller, 2 amethyst shard |
| **Aasimar** | **Healing hands:** sneak and touch somebody with a bare hand. 2 of your hearts become 3 of theirs | Healer, 1 golden carrot |
| **Berserker** | **Bare fists break stone**, and the blocks drop | Trainer, 3 cooked porkchop |
| **Polymorph** | **A friend's face:** while you look like somebody from a city, people sell to you for 10% less | Tailor, 4 feather |
| **Nullborn** | **No magic, no echo:** sculk can't hear you | Guard, 8 arrow |
| **Lycan** | The same as the werewolf: wolves never hunt you, and a touch makes a wild one yours | Butcher, 4 beef |

**Turned bodies** have no knack, but the presents know them: vampire: butcher, 1 beetroot soup; ghoul: butcher, 6 rotten flesh; skeleton: butcher, 4 bone; lizardfolk: smith, 6 charcoal.

## For developers

- The journal's `race` is the birth itself (`dhampir`). The roll waiting in the White Room is `humanOffer`; `leaning` (1 to 100) still decides which training comes easier.
- `HumanKind.own(player)` names the one skill that comes with any body of any race, and `HumanKind.hand` gives it.
- Launch test: "humankind OK": it also fails when any race has no passive text or no skill. Short run: `DEMON_ONLY=1 ./gradlew runServer -Psmoke`.
