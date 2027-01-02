# Statues of heroes

Author: Claude. The idea and every number, place and pose are Claude's choices; GOD has not confirmed them.

When a player does something great, a city puts up a statue of them. Code: `eternia.statue`. It hangs on the [Chronicle](LAND.md#the-chronicle).

## Which deeds count

`Chronicle.deed(...)` calls `Statues.deed(...)`, and `Statues.rank` says how great the deed is.

| Deed | Rank | Pose |
|---|---|---|
| A mythical beast defeated | 5 | Sword |
| First on this world to beat a boss | 5 from level 70, 3 from level 35, 2 below | Sword |
| A dragon defeated | 4 | Sword |
| A volcano put to sleep | 4 | Staff |
| A settlement grown to a City | 4 | Banner |
| First to understand a late technology | 3 | Book |
| Raiders beaten | 2 | Shield |
| A settlement founded | 1 | Banner |
| Land made or healed | 1 | Sapling |
| A bomb, a story finished | 0 | none |

Rank 3 and up gets a statue in a city of the world. Rank 1 and 2 only impress the hero's own people.

## In the six cities

- The nearest city that has no statue of this hero yet carves one. Each city has four places (`Statues.CITIES`).
- The statue stands under a sheet until the next morning, or for one day of play at most. Then it is unveiled and everybody near hears of it.
- Later deeds are added to the plate. A greater deed also changes the pose, and the sheet goes back on for a night.
- A full city makes room: first a hero who stands in other cities too, then the smallest deed, then the oldest.
- A missing statue comes back within a second. Only its hero could break one, and it is put up again.
- In Veyr the heroes take the place of the four nameless knights on the plaza.

| City | Stone |
|---|---|
| Veyr | marble and gold |
| Ordel | green bronze |
| Thessa | sandstone |
| Keldran | black iron |
| Harth | oak |
| Serevan | slate |
| A player's settlement | grey stone |

## In a player's settlement

The people of a Village or bigger hand the hero the statue as an item, to place anywhere. Whoever is away gets it at the next login. Only the hero, whoever placed it, or an operator in Creative can take it again.

## What players do with one

- **Right-click** reads the plate.
- **A flower** laid at its feet gives **Luck for 10 minutes**, once a day, and the hero is told. Nobody can do it for themselves.
- People in the city talk about the statues.

## Commands

- `/statues`: every statue and where it stands. For everybody.
- `/statues raise <player> <pose> <did>`: honour somebody, for example `/statues raise Ana banner won the summer race`.
- `/statues give <player> <pose> <did>`: the same, as an item for you to place.
- `/statues unveil`: no waiting for the morning.
- `/statues remove`: takes away the city statue within 10 blocks of you.
- `/statues off` and `/statues on`: off takes every statue out of the cities, puts back what stood there, and lets no new one come.

Everything but the list is for operators.

## How it is drawn

`StatueBlock` is three blocks high. `StatueRenderer` draws the plinth, the body and what the hero holds. `StoneSkin` takes the player's own skin and turns it into the city's stone, in as few shades as the stone has. Textures come from `tools/generate_statues.py`.

`tools/StatueSpots.java` finds free lawn beside a street in the drawn cities. Serevan's Cairn Garden has no statue on purpose.

## Taking it out

Type `/statues off` in every world and visit the cities once (blocks change when somebody is near). Then delete the package `eternia.statue`, its textures and models, and the lines that call it in `Eternia`, `Chronicle`, `Talk`, `Smoke` and `.github/smoke.sh`. No city plan was changed.
