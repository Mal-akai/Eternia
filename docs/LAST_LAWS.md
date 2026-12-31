# The last Mythic and Transcendent abilities

Asked for by GOD/Noxys, 31 Dec 2026: "get to work and do as much as possible". These abilities were mixes of older skills and now have five skills of their own each, with icons. The rule for the tiers is the same as before: a **Mythic breaks one rule of the fight for its holder**, a **Transcendent makes a rule for everyone in its ring, its holder too**. **Names, numbers and limits are a first draft by Claude.**

| Ability | Tier | Word | In one line | The catch |
|---|---|---|---|---|
| **Fun Size** | Transcendent | SHRINK | **Nobody is big near you.** Shrink foes, friends and blows, then let everything **grow back at once**. | Bosses keep their size. The limit on blows holds for yours too. |
| **Event Horizon** | Transcendent | ABSORB | **Everything falls in.** Swallow shots, spells, healing and loose items, and let **nobody walk away**. | What is swallowed is spent at once; nothing is stored. The middle hurts you too. |
| **Rise and Shine** | Mythic | EMIT | **Dawn is your shield.** Blind whoever strikes you, keep the monsters of the night away, and bring noon with you. | The undead take twice the damage from its light. |
| **Supernova** | Transcendent | EMIT | **A star about to go out.** Too bright to look at, too hot to stand near. At the end you are almost out yourself. | The undead take twice the damage from its light. The last skill leaves you a quarter of your health. |
| **Rust in Peace** | Mythic | CORRODE | **Nothing they wear lasts.** Armour, shields and good effects all go. So does the dull rock around an ore. | It takes things apart and gives you nothing. |
| **Sea of Acid** | Transcendent | CORRODE | **Nothing keeps its shell here.** Armour counts for nobody, good effects burn, and the ground itself eats you. | Its rules hold for you as well, except that the acid eats you more slowly. |
| **Fault Line** | Mythic | SPLIT | **The crack goes on.** From the ground into your foes, and from one foe into the next. | It needs foes that stand together, or ground to stand on. |
| **Tag, You're It** | Mythic | MARK | **Nobody gets away from you.** Know where your mark is, land on it, and take a trophy home. | Most of it needs a mark, and it is one hunt at a time. |
| **Inevitable Hunt** | Transcendent | MARK | **It is only a matter of time.** Every debt is paid here in the end. Sometimes by you. | The potato, the tab and the last date can all land on you. |
| **Meteor Step** | Mythic | PROPEL | **Speed is your weapon.** The faster you go, the harder you hit. | Standing still you are nobody special. |
| **Unstoppable Force** | Transcendent | PROPEL | **Nobody can stop.** Not them, and not you either. | You slide, fly and run on like everyone else. |
| **Living Forge** | Mythic | TEMPER | **You are the anvil.** Fighting makes you harder, fire heals you, and your smithy goes where you go. | Water puts the forge out. |

## How they reach into the rest of the mod

| System | What does it |
|---|---|
| **Smithing and gear souls** | House Call mends what the group wears, and a growing gear soul counts it as a repair. Pocket Furnace smelts raw ore in the bag. |
| **Mining** | Boring Bits turns the dull stone round an ore to dust. Never near a building. |
| **Monster parts** | Trophy Hunter gives one more of every part. |
| **Spawning and the night** | Night Light keeps monsters from appearing within 40 blocks. Supernova makes the sun come up, with the limits of the great works (docs/CATACLYSMS.md). |
| **Undead players** | Sunscreen keeps the sun from burning skeletons and vampires. |
| **Stamina** | Bottomless Pit and Solar Panel turn spells and sunlight into Stamina. Nothing is hoarded. |
| **Riding** | Tailwind works on whatever you ride. |

## Rules of the code

- `eternia.unique.Rule`: something a skill keeps true for a while, for its holder or a ring. It ends with its time, and when its holder dies, leaves, changes dimension or ability. It never reaches into a safe place. What it lends to a body (`lend`, `part`) goes back by itself.
- `eternia.unique.LastLaws` lists the classes and holds what they share. Skills never strike animals and villagers that mind their own business (`Rule.foe`).
- What a rule costs its own holder (`price`) never kills them.
- Bosses keep their size, are not thrown or held, and may leave a ring that holds everyone else.
- Texts and prices: `gift_paths.json`. Icons: `tools/generate_last_law_icons.py`, then `tools/icon_plates.py`.
- Launch check: `LastLawTest` ("last laws OK"); `ABILITY_ONLY=1 ./gradlew runServer -Psmoke` runs the ability checks alone in under a minute. Pictures: `-Deternia.smoke.laws=path_emit_transcendent_5` on the client.

Try one: `/eternia_ability path_shrink_transcendent 100`.
