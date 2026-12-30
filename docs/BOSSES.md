# Bosses

The lowest tier of [the Mythical Beast Tier List](lore/BEASTS.md): *beasts infused with significant amounts of magikas*. A boss is what a player can hunt long before dragons. It is not one of a kind like a [Mythical Beast](MYTHICAL_BEASTS.md), and there is no ritual: it lives somewhere and it comes by itself.

## Rentfree, the House Hunter

A giant hermit crab that wears buildings. **What no other beast does: it changes its body in the middle of a fight.** It arrives with a home on its back and two empty ones beside it, always one cottage, one bell and one teapot.

- **Housed:** every blow lands on the house and none goes through it, however strong.
- **Homeless:** the house breaks, the crab is stunned for 3 seconds, takes 50% more damage and runs for the nearest empty home.
- **Smash the empty homes first** and it has to fight soft.

| | Value |
| --- | --- |
| Health | 200, and 80 for each home it wears |
| An empty home | 32 |
| Attack | 6 |
| Every player who hits it after the first, up to 4 | 60% more health and walls, also when they join late. It stays as hurt as it was |

| Move | What it does |
| --- | --- |
| Pinch | One big claw, close in front of it. |
| Slam | A circle in front of it, then both claws. |
| Sand | Three circles where you stand. Reaches players who are far away or high up. |
| Scuttle | A line, then it runs sideways along it. If it hits something solid its house loses 16. |
| **Cottage** | Shuts the door and throws embers from the chimney, each into a circle. |
| **Bell** | Tolls three times. Each ring runs along the floor: jump over it. |
| **Teapot** | Tips over and pours boiling tea in a line that turns slowly. Walk round it. |

While it uses a house's own attack it stands still, so that is a good time to hit it.

**Where:** beaches, on the surface, from the second day of a world. Once a minute, each player has a 1 in 4 chance that one digs itself out on a beach 20 to 52 blocks away. After that the same player waits a day for the next one. A message gives the direction. It is calm until someone hits it or one of its homes, and it goes home (and heals) 10 seconds after everyone has left. Unbeaten, it leaves after three days. It never breaks blocks.

**Loot:** the **Mobile Home** (hide in a house for 3 seconds: 80% less damage, hardly any walking, every 45 seconds, never used up), 10 to 16 iron, 6 to 10 gold, 2 to 4 diamonds, 1 or 2 nautilus shells. A group gets **one Mobile Home per player who fought**, up to 4 (Claude's choice); the rest does not grow.

*Provisional:* its name, every number, the homes, the place and the loot.

## Commands (operators)

- `/boss summon rentfree`
- `/boss evict` breaks its house, `/boss home <cottage|bell|teapot|none>`, `/boss move <name>`

## Files

`eternia.boss`: `Rentfree` (the fight), `Vacancy` (an empty home, also the Mobile Home), `Bosses` (registration, where it comes, the item), `BossTest` (launch check "bosses OK"). Art: `tools/generate_bosses.py` writes the model, texture, animations, item, loot and names. All original.
