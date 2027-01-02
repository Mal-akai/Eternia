# The births of Dragonkind

GOD/Noxys, 2 Jan 2027: "we need to flesh out humankind and dragonkind because theres way more content for demonkind", "ill let you make up the dragonkind", "make extra races cause ill probably remove some". **The list, every number and every name here is Claude's, not confirmed.** Code: `eternia.race.DragonKind`, `eternia.race.Births`, looks in `eternia.race.client.DragonBirthParts`.

Picking **Dragonkind** in the White Room spins the race wheel, and it lands on one of nine births:

| Birth | Chance | Good | Bad | Own skill |
| --- | --- | --- | --- | --- |
| **Half-dragon** | 47% | Wings, breath, scales; as before | | **Dragon Breath** |
| **Drake** | 10% | Toughest hide, +5 hearts | No wings | **Drake Charge**: run foes down, 9 damage |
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

## Taking a race out

**`/races`** lists them, **`/races off wyvern`** takes one off the wheel, **`/races on wyvern`** brings it back. The others' chances fill the gap. Whoever already is one stays one. Operators only. The half-dragon is the common birth and can't be switched off.

To remove one for good, delete its line in `DragonKind`, its parts in `DragonBirthParts` and its skill in `race_skills.json`.

## For developers

- The journal's `race` stays `dragon` for all of them, so everything made for half-dragons keeps working. The birth is the key `dragonBirth`, and the roll waiting in the White Room is `dragonOffer`.
- The looks borrow pixels from the half-dragon sheet, so there is no new texture.
- Launch test: "dragonkind OK, 9 births". Short run: `DEMON_ONLY=1 ./gradlew runServer -Psmoke`.
- Pictures: open a calm world with `-Pworld=NAME` and `-Deternia.dragonlook=true -Deternia.dragonbirths=true`.
