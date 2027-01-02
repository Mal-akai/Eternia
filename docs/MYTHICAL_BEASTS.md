# Mythical beasts

A mythical beast is one of a kind: a unique creature with an absurd amount of magical energy. It is **a very rare natural spawn**. There was a summoning ritual until 29 Dec 2026, when GOD/Noxys dropped it: "i dont like the ritual summoning we did i want mythical beats to be a very rare natural spawn". Only one of each can live in a world at a time.

Mythical Beasts are tier 7 of 8 in the hierarchy of beasts: `docs/lore/BEASTS.md`.

Everything marked *provisional* below is Claude's first draft and waits for the owner's word.

## Where they come from

| Beast | Home | When | Chance |
| --- | --- | --- | --- |
| Aurelith | Mountains and badlands | Any time | 1 in 300 for each minute a player spends there, about five hours of play |
| Ohmen | Plains, savannas, windswept hills | Only in a thunderstorm | 1 in 20 for each minute of storm |
| Cindervow | Forests, birch forests, dark forests, taigas | Any time | 1 in 300 for each minute a player spends there |
| Nacreveil | Snowy plains, ice spikes, snowy taiga, frozen peaks | Any time | 1 in 300 for each minute a player spends there |
| Encore | Savannas, sunflower plains, meadows, cherry groves, sparse jungles | Only at sunrise | 1 in 25 for each minute of sunrise |
| Moltilda | Deserts and badlands | Any time | 1 in 300 for each minute a player spends there |
| Pindrop | Swamps, mangrove swamps and pale gardens | Night | 1 in 120 for each minute a player spends there |

- It arrives 56 to 100 blocks from a player, on open, fairly level, dry ground with nothing built on it. (Pindrop squeezes in between trees and puddles.) Everyone within 200 blocks is told which way.
- Only one of each lives at a time. A defeated one rests for seven Minecraft days.
- **It is calm.** It wanders about, without a boss bar, until someone comes within 20 blocks or hurts it. Then it hunts them for up to 72 blocks, and calms down a minute after it loses them.
- It leaves after five minutes with nobody within 72 blocks. If its land is unloaded for three Minecraft days, another may come and the old one is gone.
- None come in the first five days of a world, in Peaceful, or outside the Overworld.
- Homes are the biome tags `eternia:mythical/aurelith`  and `eternia:mythical/ohmen`, plus `eternia:mythical/cindervow`, `eternia:mythical/nacreveil`, `eternia:mythical/encore`, `eternia:mythical/moltilda` and `eternia:mythical/pindrop`; everything else is at the top of `Arrival`.

*Provisional:* every number and both homes.

## How strong they are

**40,000 health and 60 attack, the same for every Mythical Beast** (it was 250,000 and 400). That is one step above a Titan dragon (15,000 and 40) and leaves room for the tiers above: a Divine Creature needs ten players.

Measured by the launch test in iron armour, with hits on the body that never miss:

| Player | Alone, at best | Plain blow | Energy blow | Overdraft / last Blackout landing |
| --- | --- | --- | --- | --- |
| Free soul, 5,000 Tao (70 health) | 50 min | 22 | 25 | 99 / 75 |
| **Free soul, 10,000 Tao (100 health)** | 33 min | 13 | 20 | 77 / 58 |

- **Meant for about six full souls: 5 to 6 minutes at best**, longer in a real fight. Breaking one open (triple damage, 5% of its life) makes it shorter.
- The two big blasts come with a warning. Smaller souls die to them in the open.
- Neutrino Bombs and Singularity Bombs do their written damage to a beast now. Before, a black hole killed one outright.

*Provisional:* all of it.

## Aurelith, the Living Hoard

Other dragons sleep on a hoard. Aurelith became its own. Gold and amethyst grow out of its back because it holds far more energy than any body should, and the surplus turns solid. By the lore no person may both make and store the same energy. Aurelith does both, which is what makes it mythical, and why it bursts if it is left to save for too long.

The fight works like a bank account. The gold boss bar is its life and the purple one its **Savings**, from 0 to 100%.

| Move | What it does |
| --- | --- |
| Bite, claw, tail, slam | Close blows. The slam also throws people back. |
| Gold breath | A beam of molten gold you can outrun. It leaves a Deposit where it lingers. |
| Deposit | Crystals burst up under its enemies. Each one earns it energy until it is broken (three blows). |
| Withdrawal | Calls every Deposit home, through anyone standing between. Each gives 8 energy and a little life. |
| Margin Call | Purple gravity drags everyone in, then it slams. |
| Overdraft | At 100% Savings: five seconds of warning, then a blast 26 blocks wide each way. Behind something solid you take a fifth of it. |

**How to beat it:** break the Deposits so it cannot save, and hit the crystals on its back. About 15 to 40 blows on them, fewer the harder you hit (more with more players) leave it **Bankrupt**: its Savings are emptied, it loses 5% of its life, lies helpless for nine seconds and takes triple damage. Blows on the crystals count double during the Overdraft warning.

It takes to the air each time it loses a quarter of its life, when it is stuck, or when its enemy is far above or below. It never breaks blocks.

*Provisional:* every move's numbers.

## Ohmen, the Short Circuit

A bull struck by so much lightning that it kept some. What no other beast can do: it turns **running into electricity**. Every block it charges adds to its **Current** (the second boss bar), and its lightning shifts with the heat of it, by the rule in `docs/EFFECT_RULES.md`: purple, blue, yellow, then white.

Like Aurelith it has 40,000 health and 60 attack damage, because beasts of one tier are even.

| Move | What it does |
| --- | --- |
| Gore, kick | Close blows. The kick is for whoever stands behind it. |
| Stomp | A shock runs through the floor, 11 blocks out. Jump over it. |
| Charge | It paws the ground and a line shows where it will run. It makes Current with every block, and leaves live wire that shocks for four seconds. |
| Tail whip | Lightning from its tail that jumps between foes within 7 blocks of each other, harder each time. Spread out. |
| Forecast | Circles under its foes, then a bolt in each. |
| Blackout | At 100% Current it stops being a bull. It crosses the field as a bolt six times, one circle after the other, and cannot be hurt. The last landing is 11 blocks wide and does triple damage. Then it is winded for three seconds with no Current. |

**How to beat it:** stand so that it charges past a **lightning rod** (within 4.5 blocks), or have one where it lands in a Blackout. All its Current runs into the ground and it is **Grounded**: it loses 5% of its life, lies helpless for eight seconds, takes triple damage and drops Loose Wire. It needs at least 25% Current for a rod to work. A used rod rests for a minute, and the next one works 15 seconds after it gets up. Running it into a wall winds it for three seconds. Blows on its glass count 1.6 times and leak Current.

Each time it loses a quarter of its life it charges up to four times in a row. When its enemy is far away, high up or out of reach it goes there as lightning. It never breaks blocks.

*Provisional:* every number, its name, and all three items.

### Its items

- **Loose Wire:** Speed III and Haste II for 30 seconds.
- **Main Breaker:** its heart, one for each defeat. Become lightning and cross up to 24 blocks where you look, striking everything on the way for 25 (more as your soul grows, 65% less on players), every 30 seconds. Never used up.

It also drops 16 to 32 copper blocks and 12 to 24 redstone blocks.

## Aurelith's items

- **Down Payment:** called Aurelith while there was a ritual. It can no longer be made. Using an old one gives back its gold, amethyst and nether star.
- **Spare Change:** drops when it goes Bankrupt and when it dies. Gives back a quarter of your Tao.
- **Trust Fund:** its heart, one for each defeat. Refills all of your Tao every ten minutes and is never used up.

It also drops 12 to 24 gold blocks and 8 to 16 amethyst blocks.

## Cindervow, the Forest's Witness

A charcoal-black stag with copper-orange runes and real, twisting vines. Its antlers resemble ancient branches rather than ordinary horns. The second bar is **Memory**: Cindervow remembers the recent footsteps of grounded enemies and draws power from those old places. Standing still or flying does not feed it; there is no persistent root entity, placed block, ritual, or summoning item.

| Move | What it does |
| --- | --- |
| Gore | A forward antler sweep. |
| Stamp | An orange pulse through the ground; jumping avoids it. |
| Rootwake | The four most recent footprints glow, then roots erupt there. |
| The Forest Remembers | At full Memory, its bounded list of up to 16 footprints glows for over three seconds before a powerful eruption. Move away from **old** tracks. A creature can only be struck once, even if circles overlap. |
| Crown shattered | Repeated blows on the runic antlers drain Memory and eventually shatter the crown. It loses 5% of its life and takes triple damage for eight seconds. |

Like every other beast of its tier: 40,000 health, 60 attack, seven-day rest, one per world. The crown grants Ember Roots, and the defeat drops one **Cinderheart** (heal half maximum health, clear Slowness every minute, reusable), plus Ember Roots (Resistance II for 20 seconds), rooted dirt and orange dye.

*Provisional:* name, moves, counterplay, loot and numerical balance. No ritual exists.

## Nacreveil, the Prism Weaver

A white and midnight-blue creature with a long snout, eight articulated spider legs, and a crown of refracting crystals. Its unique power is to record the **direction of an attack after it actually takes damage**. Distinct directions engrave facets; eight facets fill its Refraction bar. Repeated attacks from one direction do not add another facet.

| Move | What it does |
| --- | --- |
| Bite | A forward jaw sweep. |
| Pincer | A ground pulse; jump clear. |
| Prism | The most recent facet splits into two fixed light lanes. The warning lasts 1.6 seconds. Move between the beams or behind solid cover. |
| Kaleidoscope | Full Refraction splits eight facets into sixteen lanes; a 3.4-second warning, one hit maximum per creature even where lanes overlap. Empties Refraction and leaves it winded. |
| Prism fractured | Eighteen crystal hits (double during Kaleidoscope) fracture its prism, cancel the warning, cost 5% of its life, and expose it to additional damage for eight seconds. It must recover before fracturing again. |

No terrain is broken or placed. Directions and warnings are transient and safely clear when saved and reloaded; fracture cooldown persists. There is only one Nacreveil per world, no ritual, and it shares the 40,000 health, 60 attack and seven-day rest of its peers.

**Prism Shard:** Night Vision and Invisibility for 15 seconds; consumed on use. **Prismheart:** Resistance II and Absorption II for 10 seconds, once a minute, reusable. One heart per victory, 12–20 shards, 12–24 amethyst blocks and 12–24 quartz blocks.

*Provisional:* name, loot, move tuning and habitat.

## Encore, the Curtain Call

A phoenix that takes death for a costume change: crimson velvet, soot and ivory, a pleated collar, a cloak for wings and stage lanterns on its tail. What no other beast can do: **it dies and comes back, and never dies the same way twice.** Its life is a play in four acts.

Each time it loses a quarter of its life it falls and leaves an **egg of coals** for ten seconds.

- **Put the coals out** (8 blows and 4 more for each fighter; rain and water count double) and it wakes **Snuffed**: it loses 5% of its life, lies helpless for eight seconds, takes triple damage and has learned nothing.
- **Fail** and it is **reborn**: 5% of its life back, and used to whatever hurt it most, which does 40% less from then on. Its fire shows what: steel blue for blades and fists, green for arrows and other shots, violet for magic. So bring more than one way to fight.

The second bar is its **Ovation**. It fills by itself and faster with every foe it hits.

| Move | What it does |
| --- | --- |
| Peck | A quick jab in front. |
| Fan | Opens its wings and throws a wave of fire 12 blocks out in front. |
| Quills | Rows of burning feathers land on marked spots and go off row by row. The way out is between the rows. |
| Dive | Rises and swoops through you, leaving a lane of fire. |
| Showstopper | At 100% Ovation. After five seconds the whole stage burns, 30 blocks each way, for triple damage, **except in the spotlights**. Then it takes a bow and is wide open for three and a half seconds. |

It never breaks or lights blocks. It has 40,000 health and 60 attack, like its peers.

**Stage Plume:** Regeneration II for 10 seconds, Fire Resistance and Slow Falling for 45; used up. **The Last Word:** its heart, one for each defeat. For ten seconds death does not take you: you rise again at half health in a burst of fire. Once every ten minutes, never used up. It also drops 12 to 20 plumes, 8 to 16 gold blocks and 16 to 32 blaze rods.

*Provisional:* its name, every number, both items and its home.

## Moltilda, the Slow Burn

A lava salamander: basalt plates over living rock, a pale belly, a sail and tail fin of volcanic glass, axolotl gills of fire, and a crater on her shoulders ringed with peridots. What no other beast can do: **she swims through solid ground**, hills and walls included, with only her sail and eyes showing. No block is ever changed.

The second bar is her **Heat**. It rises by itself, with every foe she burns, and with fire thrown at her. Fire does her 75% less harm.

| Move | What it does |
| --- | --- |
| Chomp, sweep | Close blows. The sweep throws everyone around her back. |
| Spit | Lumps of lava on marked spots, one for each foe. They leave pools that burn. Flyers are hit in the air. |
| Swim and breach | She sinks, swims after someone leaving a molten trail, and bursts out of a marked circle five blocks wide. She turns slowly, so step aside late. While she is under, blows do 60% less. |
| Molt | Each time she loses a quarter of her life her crust flies off onto marked spots, then she breaches up to three times in a row. |
| The Floor Is Lava | At 100% Heat. After four seconds the ground within 24 blocks burns for three. **Stand on top of a block**, jump, fly or ride something. Cooling her below 50% before it pours stops it. |

**How to beat her:** cold. Ice and water skills, splash bottles, snowballs, rain and standing in water all lower her Heat; each fighter in a group counts a little less. At 0% she **sets solid**: she loses 5% of her life, is a statue for eight seconds and takes triple damage. For 25 seconds after that she is still steaming, cold does 70% less and she cannot set again. The crater on her back takes 60% more.

She has 40,000 health and 60 attack, like her peers.

**Hot Take:** Strength II for 20 seconds and Fire Resistance for 45; used up. **Floor Plan:** her heart, one for each defeat. For four seconds the floor within 8 blocks of where you stood is lava to your enemies, unless they stand on something. Once a minute, never used up. She also drops 12 to 20 Hot Takes, 16 to 32 magma blocks, 12 to 24 obsidian and 8 to 16 diamonds.

Her lava is `SpellFx.MOLTEN` (`LavaFx`): a drawn skin over the real blocks, which any other skill can use too.

*Provisional:* her name, every number, both items and her home.

## Pindrop, the Big Quiet

A giant of sculk in a coat of hanging strands, armoured in old bones: hollow pipes on its back, a cage of ribs over a glowing drum, a blank mask without eyes, and ears like sails. What no other beast can do: **it fights by ear**. It never knows where anyone is, only where it last heard them, and it strikes there.

- **Silent:** sneaking, standing still, walking on wool, and steps under an Inside Voice.
- **Loud:** steps, landing, blocks, blows (3), skills (4), jukeboxes (4), note blocks (8), explosions (12), bells and goat horns (14). A step is 1.
- A noise without a body, such as a snowball that lands or a bell, draws it there for five seconds.
- Calm, it only notices players it hears within 20 blocks.

The second bar is its **Racket**: everything it has had to listen to.

| Move | What it does |
| --- | --- |
| Knuckle, clap | A fist on the spot it heard. A clap that throws back everyone in front. |
| Rib cages | Marked circles on every noise and a few around it. Ribs close over them a second later: 80% of its attack, and slow for two seconds. No block is changed. |
| Shriek | A beam at every place it has heard lately, flyers included. It goes through walls. Do not stand where you made the noise. |
| Pounce | A leap of up to 32 blocks, over anything, into a marked circle. |
| Echo | After two and a half seconds of silence it clicks its teeth and knows where everyone in sight is. A wall in between hides you. |
| Outburst | At each quarter of its life: a blast, then three rounds of rib cages on everybody. |
| The Hush | At 100% Racket. For eight seconds there is no sound at all within 32 blocks. The first second and a half is free; after that, whatever makes a noise is shrieked at. |

**How to beat it:** be quiet in the Hush, or be much too loud. A din of 40 in one Hush **deafens** it: it loses 5% of its life, covers its ears for eight seconds and takes triple damage. The same bell or note block counts half as much each time, so one is not enough and three are. Each fighter in a group counts a little less. Its ears then ring for 25 seconds, without Racket. The drum behind its ribs takes 60% more.

It has 40,000 health and 60 attack, like its peers.

**Inside Voice:** for 30 seconds monsters do not notice you unless you hit them, and your steps make no sound; used up. **Quiet, Please:** its heart, one for each defeat. For eight seconds, any enemy within 10 blocks of where you stood who hurts someone is shrieked at, twice a second at most. Once a minute, never used up. It also drops 12 to 20 Inside Voices, 24 to 48 bone blocks, 6 to 12 echo shards and 16 to 32 sculk.

*Provisional:* its name, every number, both items and its home.

## Commands (operators)

- `/mythical summon aurelith` or `ohmen` or `cindervow` or `nacreveil` or `encore` or `moltilda` or `pindrop`
- `/mythical energy <0-100>`, `/mythical break` (Bankrupt, Grounded, Snuffed, Set or Deafened at once), `/mythical move <name>`: for every beast that is awake.
- `/mythical wake` ends their rest, so they can come again at once.

## Adding another beast

- Extend `eternia.mythical.MythicalBeast`, which has the energy, moves, boss bars, body parts and the world's ledger (one at a time, rest after defeat). `Aurelith` is the example.
- Give it a line in `Arrival` with its chance and its hour (any time, a storm, sunrise, or night), and a biome tag for its home.
- Register it in `Mythical` (and in `Mythical.all()`, which Ascension counts), add it to `Bestiary` (its id first, and the Codex draws its picture by itself) and `TestMenu`, and its renderer in `MythicalClient`.
- Draw it in `tools/generate_mythical_beasts.py`, `tools/generate_mythical_fire.py` for the beasts of fire, or `tools/generate_mythical_bone.py` for Pindrop, which write the model, texture, glow levels, animations, item icons, recipe and loot. All art must be original.
- Add its check to `MythicalTest`, which the server launch test runs.
