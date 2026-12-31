# The people of Eternia

Requested by GOD/Noxys, 31 Dec 2026: "we also need to flesh out the npcs way way more".

Code: `eternia/folk` (who people are, talking, their day) and `eternia/city/Citizens.java` (who lives where in Veyr).
Everything they say, sell and ask for: `src/main/resources/eternia/registry/folk.json`.

## Who they are

- Citizens in Veyr include families in homes, eight independent civic house halls (not hereditary families), a named court in the palace, someone behind every counter and stall, guards on every post and four on patrol.
- Everyone has a **name, a temper** (8 of them), a job, a home, a family and a look of their own: 8 skins, 7 kinds of hair, 10 hair colours, 3 beards, 17 outfits in 12 colours. Some are **elves or halflings**.
- The same place in the same world always gives the same person. Someone who goes missing is replaced by the same person.
- Every **villager** in the world has a name and a temper too. **Sneak and right-click** to talk; right-click still trades.
- **King Ilyan** is the elected monarch at 72 AF (72 years after Avalon fell). Oswin Vale remains Seneschal and handles the existing Guild audience service. The eight House Heads are civic officials, not inherited nobility. Rhen Ashdown is the one Head of Bastion, and is the same person who opposed Ilyan in the election. No election, membership or power-granting mechanics are added.
- Principal profiles use the stable slot key, with authored names, outfits, house affiliation and dialogue in `folk.json`. The old house slots and friendship keys are retained; old hereditary children in the manors become adult clerks. Ordinary home families remain unchanged.
- Manor corners are fixed in `CityPlan.HOUSE_COURTS`: Lantern (-112,-112), Bastion (-80,-112), Measure (48,-112), Arch (80,-112), Hearth (-112,-80), Mercy (-80,-80), Anvil (48,-80), Horizon (80,-80). The geometry is two rows of four, with Bastion and Measure closest to the palace. Sera and Garran remain at the infirmary and training yard rather than being duplicated in their houses.
- Oswin (62), Garrick (48), Sera (46), and Cerin (37) know Avalon through elders and records, not their own eyewitness accounts. Existing service role IDs remain intact. NPC reconciliation updates existing entities, not buildings.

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
