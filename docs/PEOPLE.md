# The people of Eternia

Requested by GOD/Noxys, 31 Dec 2026: "we also need to flesh out the npcs way way more".

Code: `eternia/folk` (who people are, talking, their day) and `eternia/city/Citizens.java` (who lives where in Veyr).
Everything they say, sell and ask for: `src/main/resources/eternia/registry/folk.json`.

## Who they are

- **172 citizens in Veyr**, in human bodies: a family in every home, a noble house in every manor, a court in the palace, someone behind every counter and stall, guards on every post and four on patrol.
- Everyone has a **name, a temper** (8 of them), a job, a home, a family and a look of their own: 8 skins, 7 kinds of hair, 10 hair colours, 3 beards, 17 outfits in 12 colours. Some are **elves or halflings**.
- The same place in the same world always gives the same person. Someone who goes missing is replaced by the same person.
- Every **villager** in the world has a name and a temper too. **Sneak and right-click** to talk; right-click still trades.
- The palace throne is **empty** and kept by a Seneschal. No king or queen is named: that is for the owner to decide.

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
| Guards, Captain | Show the way with a trail of light |
| Seneschal | The Crown's thanks: coins and a satchel once for every Guild rank from D |
| Storyteller | Stories, legends included |
| Banker | The bank |
| Everyone | News: season, disasters, other players' ranks, and tips |

## For developers

- **A new job:** add it to `roles` in `folk.json`, give it clothes in `Folks.dress` and a place in `Citizens.plan`.
- A trade is a line: `"16 minecraft:wheat > 1 silver x4"` means pay, get, times a day.
- **Looks** are grey layers in `textures/entity/citizen`, coloured and stacked in the game by `Wardrobe`. They are made by `tools/generate_citizens.py`.
- Test: `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` (30 seconds). Pictures of a day: a world with Veyr, then `runClient -Pworld=NAME` with `-Deternia.peopleshots=true`.
- Operators: `/people admin crowd` (one of every job), `clear`, `friends`. They are also in the playtest menu under World.
- Worlds with the first Veyr: the people there get names, bodies and the talk page, but stand at their place until `/capital rebuild confirm`.
