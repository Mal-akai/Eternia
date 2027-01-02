# The births of Dragonkind

GOD/Noxys, 2 Jan 2027: "we need to flesh out humankind and dragonkind because theres way more content for demonkind", "ill let you make up the dragonkind", "make extra races cause ill probably remove some". **The list, every number and every name here is Claude's, not confirmed.** Code: `eternia.race.DragonKind`, `eternia.race.Births`, looks in `eternia.race.client.DragonBirthParts`.

Picking **Dragonkind** in the White Room spins the race wheel, and it lands on one of nine births:

| Birth | Chance | Good | Bad | Own skill |
| --- | --- | --- | --- | --- |
| **Half-dragon** | 47% | Wings, breath, scales; as before | | **Dragon Breath** |
| **Drake** | 10% | Toughest hide, +1 heart | No wings | **Drake Charge**: run foes down, 9 damage |
| **Wyvern** | 10% | **Flies from the first day** | No breath, 1 heart fewer than a human | **Venom Tail**: poisons all around |
| **Sea serpent** | 10% | **Breathes water**, swims and hits harder in it | Slow on land, no wings | **Undertow**: drags foes in, or under |
| **Kobold** | 10% | Small, quick, digs 30% faster, +8% damage for each friend near (up to 3) | 2 hearts fewer, weaker in sunlight without a hat, no wings | **Snare**: up to 3 hidden traps |
| **Faerie dragon** | 10% | Tiny, winged | 3 hearts fewer, weak hits | **Vanish**: unseen for 8 seconds |
| **Hydra** | 1% | **Survives a killing blow** once every 10 minutes | Fire hurts half as much again, no wings | **Three Heads**: three bites for the 3 nearest foes |
| **Lung** | 1% | **Flies without wings** from the first day | Thin hide | **Storm Call**: lightning on 3 foes |
| **Basilisk** | 1% | Strong hide | No wings | **Stone Gaze**: 4 seconds of stone. **A raised shield throws it back** |

- **The skill in the last column comes with the birth.** The others are unlocked in Codex > Racial.
- **The three 1% births are announced** to the whole server.
- **Every birth can still become a true dragon** with Dragonification, and has the twelve elements and their colours.
- **Humans who eat dragon hearts** always become plain half-dragons.
- **Children** can inherit the birth of a Dragonkind parent.

## Ranks by hoarding

**Sneak and use** gems, gold ingots or netherite **in the air** (not at a block) to swallow them, one at a time. What you swallowed is your hoard: lapis, amethyst and quartz are worth 1, gold 3, emeralds and other gems 4, diamonds 12, netherite scrap 30, a netherite ingot 130.

| Rank | Hoard |
| --- | --- |
| **Wyrmling** | 0 |
| **Youngling** | 60 |
| **Adept** | 240 |
| **Prime** | 800 |
| **Alpha** | 2,400 |

**Each rank gives** 1 heart, stronger hits, 1 armor and 10% hotter breath. Half-dragons who were human can do it too. Rank names come from [the lore](lore/DRAGONS.md); the idea and numbers are Claude's. Code: `eternia.race.Rise`.

## Small things only one birth can do

Every birth has one **knack**: no number in a fight, just something that makes you glad you are one. It works from the first minute, costs little or nothing, and stands in **Codex > Racial** and in the White Room. And in the cities somebody has **a small present for your kind, once a day** (ask them "Anything for my kind?"). Ideas and numbers are Claude's, not confirmed. Code: `eternia.race.Knack`.

| Birth | Small thing only it can do | Who has a present, once a day |
| --- | --- | --- |
| **Half-dragon** | **Living furnace:** sneak and touch a furnace with a bare hand. It burns for 8 items and costs 15 Mana | Smith, 4 raw iron |
| **Drake** | **Hot feet:** magma and campfires don't hurt you | Smith, 8 coal |
| **Wyvern** | **Bottled venom:** sneak and use an empty bottle for a splash potion of poison. Costs 30 Stamina | Healer, 3 spider eye |
| **Sea serpent** | **Old blood of the sea:** drowned and guardians leave you alone until you hurt them | Sailor or fishmonger, 5 cod |
| **Kobold** | **Nose for ore:** sneak for 2 seconds to smell the best ore within 8 blocks | Smith, 6 gold nugget |
| **Faerie dragon** | **Rides on friends:** sneak and touch a player with a bare hand to sit on their head | Baker, 5 cookie |
| **Hydra** | **Many mouths:** you eat three times as fast | Innkeeper, 3 cooked mutton |
| **Lung** | **Rain caller:** sneak for 2 seconds and look straight up. Rain comes or goes, once a day | Gardener, 3 lily pad |
| **Basilisk** | **Nobody out-stares you:** endermen don't mind your eyes | Guard, 1 carved pumpkin |

## Taking a race out

**`/races`** lists them, **`/races off wyvern`** takes one off the wheel, **`/races on wyvern`** brings it back. The others' chances fill the gap. Whoever already is one stays one. Operators only. The half-dragon is the common birth and can't be switched off.

To remove one for good, delete its line in `DragonKind`, its parts in `DragonBirthParts` and its skill in `race_skills.json`.

## How strong each birth is

Claude compares the births in test fights: everybody in iron gear, counting health, protection, blows and the birth's own skill, with a human as 100%. **Aim: every common birth between 75% and 125%.** The 1% births may be a bit stronger.

| Birth | Against a human |
| --- | --- |
| Hydra (1%) | 144% |
| Basilisk (1%) | 130% |
| Half-dragon | 123% |
| Drake | 121% |
| Sea serpent | 121% |
| Lung (1%) | 120% |
| Wyvern | 104% |
| Kobold | 91% |
| Faerie dragon | 78% |

Flying, vanishing and healing tricks are not counted.

## For developers

- The journal's `race` stays `dragon` for all of them, so everything made for half-dragons keeps working. The birth is the key `dragonBirth`, and the roll waiting in the White Room is `dragonOffer`.
- The looks borrow pixels from the half-dragon sheet, so there is no new texture.
- Launch test: "dragonkind OK, 9 births". Short run: `DEMON_ONLY=1 ./gradlew runServer -Psmoke`.
- Pictures: open a calm world with `-Pworld=NAME` and `-Deternia.dragonlook=true -Deternia.dragonbirths=true`.
