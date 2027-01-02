# The people of Eternia

Requested by GOD/Noxys, 31 Dec 2026: "we also need to flesh out the npcs way way more".

Code: `eternia/folk` (who people are, talking, their day) and `eternia/city/Citizens.java` (who lives where in Veyr).
Everything they say, sell and ask for: `src/main/resources/eternia/registry/folk.json`. The named people and the Great Houses: `src/main/resources/eternia/registry/cast.json`.

## Who they are

- **186 citizens in Veyr**, in human bodies: a family in every home, a Great House in every manor, King Ilyan and his court in the palace, someone behind every counter and stall, guards on every post and four on patrol.
- Everyone has a **name, a temper** (8 of them), a job, a home, a family and a look of their own: 8 skins, 7 kinds of hair, 10 hair colours, 3 beards, 20 outfits in 12 colours. Some are **elves or halflings**.
- The same place in the same world always gives the same person. Someone who goes missing is replaced by the same person.
- **Several players can talk to the same person at once.** Each has their own page and friendship. A shop serves one customer at a time; a second one is asked to wait.
- Every **villager** in the world has a name and a temper too. **Sneak and right-click** to talk; right-click still trades.

## The named people

From Aristotle's [Veyr lore](lore/VEYR.md), set **72 years after Avalon fell**: nobody in the city saw it burn.

- **King Ilyan** sits on the throne and talks to anyone who walks up. He is elected, and the crown is never inherited.
- **Eight Great Houses** have the eight manors. They are working halls that people join, **not families**. Members wear the badge.

| West of the palace | East of the palace |
| --- | --- |
| Bastion: **Rhen Ashdown** (beside the palace) | Measure: **Cosima Copperpot** (beside the palace) |
| Lantern: **Maelis Inkwell** (outer north) | Arch: **Dorin Stonebridge** (outer north) |
| Hearth: **Nessa Millstone** (inner south) | Anvil: **Brina Emberly** (inner south) |
| Mercy: **Elowen Hollybrook** (outer south) | Horizon: **Quill Ravensworth** (outer south) |

- 41 people have a name, a look, lines and favours of their own: the King, eight Heads, stewards, the court, five envoys, old King Marek, and everyone behind an important counter. Sera, Garran and Oswin are who they were, with the same services.
- **There is exactly one of each**, also after a restart. A city that already stands gets its new people by itself, and friendships with people who stay are kept.
- They answer questions ("May I ask you something?") and their favours follow the opening story: beams, wards, grain, stall fees. Nothing is decided by them yet. Players can **become citizens and join a house**: [HOUSES.md](HOUSES.md). **No player can rule Veyr or lead a house**: it is an NPC city, by GOD's decision.
- A guard shows the way to every house, and to the person your message is for.

## Their day

| Time | What they do |
| --- | --- |
| Morning | Work: fields, harbour, gardens, sweeping |
| Noon | The market |
| Afternoon | Work again |
| Evening | The inn, the theatre, a garden or the plaza. The inn when it rains |
| Night | Home, in bed if there is one |

Children play in the parks. Shopkeepers, guards, the healer and everyone else players need are **always at their place**.
People walk along the streets while a player is within 64 blocks. Where nobody sees them they are put where they would be, which costs nothing.
They talk to each other, and call out to players: race, wounds, weapons, weather and Guild rank are noticed.

## How they move

Calm, on purpose (GOD, 2 Jan 2027: "they wave there arms around when they talk for now reason"). Arms hang at rest. With each answer on the talk page, and about half of what they say on the street, one free hand comes up to the belt once, with a nod. Only friends get a wave. Only smiths, farmers, gardeners, sweepers and butchers swing their tool, and only standing at their work. Every movement begins and ends at rest: see `once` in `CitizenRenderer`.

## Friendship

Kept per player and person, through death.

| | Points |
| --- | --- |
| A chat, once a day | 2 |
| A present, once a day | 3, or 8 if they like it |
| A favour, once a day | 6 |

Levels at **10, 30 and 70** points. Friends pay **10% less**, dear friends **20% less**, and each of these two levels gives a satchel once.
Presents: nothing rare or unstackable is ever taken, and dirt or cobblestone is handed back.
**Favours** pay coins. The first three a day also give 1 Guild point each.

## What they are good for

| Who | What |
| --- | --- |
| Innkeeper | A meal (10 copper): full and healing. A bed (30 copper, once a day): Health, Mana, Stamina and Mythic charges |
| Healer (Sera) | Full health, no more bad effects. Free below Guild rank D, then 15 copper |
| Smith | Mends what you hold, up to 60 copper |
| Trainer (Garran), Court Mage | One free lesson a day: Physical or Magika experience |
| Trainer, Watch Captain | **Fight me!** A practice fight to 5 touches, nobody gets hurt ([rules](COMBAT_MECHANICS.md#practising-alone-a-sparring-partner)) |
| Guards, Captain | Show the way with a trail of light, to places, Great Houses and whoever your message is for |
| Seneschal | The oath of a citizen. The Crown's thanks: coins and a satchel once for every Guild rank from D |
| Storyteller | Stories, legends included |
| Banker | The bank |
| Heads of the houses | First task, daily house work |
| Everyone | News: season, disasters, other players' ranks, and tips |

Citizens pay **5% less** for services.

## What they think of your race

Claude's idea, 2 Jan 2027, not confirmed.

- **Strangers react to what you are:** a wing, a tail or a very pale face gets its own hello, and remarks as you walk past. All 32 races have their own lines.
- **A present for your kind, once a day:** somebody in the city has something small for you, such as carrots for rabbitfolk or beef for a lycan. Ask **"Anything for my kind?"**. Who it is: the tables in [HUMANKIND.md](HUMANKIND.md), [BEASTKIND.md](BEASTKIND.md) and [DRAGONKIND.md](DRAGONKIND.md).
- **With a borrowed face** people greet the one you look like, and sell to you for 10% less if that is somebody from a city. Meeting the one whose face you wear goes about as well as you think.
- **Humans make friends faster:** 1 more point each time.
- The lines are data: `kinds` in `registry/folk.json`.

## For developers

- **A new job:** add it to `roles` in `folk.json`, give it clothes in `Folks.dress` and a place in `Citizens.plan`.
- **A named person:** add them to `people` in `cast.json` with an id that never changes, and give them a place in `Citizens.plan` (`named(id, spot)`). A favour can name them by id in `roles` or `to`. `monarch` says who wears the crown; person, office and house are separate on purpose.
- Which house has which manor: `CityPlan.court(x, z)`. **When rooms change**, people find the nearest free spot by themselves; move them in `SPOTS` or `plan` if it is the wrong side of the room. The King looks for a `royal_throne` near his place and stands if there is none.
- When the list of people changes, raise `Folks.EDITION`, so that cities which already stand change with it. `/people admin roll` says who is missing or there twice (load the city first).
- A trade is a line: `"16 minecraft:wheat > 1 silver x4"` means pay, get, times a day.
- **Looks** are grey layers in `textures/entity/citizen`, coloured and stacked in the game by `Wardrobe`. They are made by `tools/generate_citizens.py`.
- Test: `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` (30 seconds). Pictures of a day: a world with Veyr, then `runClient -Pworld=NAME` with `-Deternia.peopleshots=true`.
- Operators: `/people admin crowd` (one of every job), `cast` (everyone with a name), `clear`, `friends`, `roll`. They are also in the playtest menu under World.
- **Ordel** and **Thessa** have their own people: `cast_<city>.json`, `folk_<city>.json` and the `people` method of the city's class. See [ORDEL.md](ORDEL.md) and [THESSA.md](THESSA.md). [Harth](HARTH.md) and [Serevan](SEREVAN.md) work the same way. Citizenship, Merit and the citizens' prices are Veyr's alone.
- Worlds with the first Veyr: the people there get names, bodies and the talk page, but stand at their place until `/capital rebuild confirm`.
