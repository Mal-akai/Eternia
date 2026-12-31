# The city of the Common Anvil — Keldran
The fourth city, after [Aristotle's lore](lore/KELDRAN.md): a forge city in a bowl of the hills that sells tools to everyone and can't feed itself. It has no king. Twelve benches decide, six for the crafts and six for the streets, and the First Hand keeps order.

Code: `eternia/city/keldran` on top of `eternia/city/town`, which every city shares ([ORDEL.md](ORDEL.md), "For developers"). Blocks: 72 pieces made by `tools/keldran_props.py` and `tools/generate_architecture.py`. People: `registry/cast_keldran.json` and `registry/folk_keldran.json`.

## Where it stands
- In mild hills, 640 to 4,000 blocks from Veyr, on land nobody has been to. It is looked for once Ordel and Thessa stand or have no place. `/keldran` says where it is.
- **It takes its height from the land, not from the sea.** For all four directions the height that fits the hillside best is worked out, at least 8 blocks above the sea; the cheapest of the four is built. Its stream comes out of one hill and goes into another, so it needs no river.
- A world with no fitting hills goes without, and `/keldran` says so.

## Layout
x and z count from the Common Anvil, before turning. The city is a bowl that opens to the south. Three terraces rise round it, six blocks each, with a ridge and snow behind them.

| Part | Where | What is there |
| --- | --- | --- |
| **Common Anvil Square** | the floor | The anvil, six stalls, Guild, bank, Kitchen of Moss, shops, contract benches under two roofs |
| **Assembly Forge** | north, up the big stairs | The great hearth, twelve benches of one height, petitions, accounts and witnesses |
| **Hearth Terraces** | west | Most homes, clinic, school, relief table, laundry, the memorial |
| **Working Lanes** | east | Smithy, rivets, leather, sharpener, carpenter, foundry, charcoal, copper, Bramble's mending shop |
| **High Sheds and mine** | the top | Mine mouth behind bars, the bell and the rescue watch, ore sheds, tool store, the lookout |
| **Redbank** | south, along the stream | Mill, water house, troughs, settling ponds, granary |
| **East Track and Shale Garden** | the way in | Wagon yard, depot, wheelwright, drivers' inn; beds of greens and the glass seed house |

48 homes stand in rows along the streets.

## Getting there
The **wagoner** at Veyr's stables, by the south gate, drives to Ordel and to Keldran. The first ride to each is free, then 1 silver; the way back is always free. The road to Harth is only talked about until Harth stands.

## People
198 people, 19 of them named, with 29 favours, city news and stories of their own. They live by the rules in [PEOPLE.md](PEOPLE.md). Tavren Underhill, Keldran's envoy, lives in Veyr and carries messages between the two. Players can't rule Keldran, and Veyr's Merit does not count here.

What is only talk and rooms, not a system: the assembly and its votes, the Deep Contract, the mine behind the bars. No Star Metal, Mythril or Nth Metal lies in the hill, and nothing in the sheds can be taken.

## For operators and developers
- `/keldran visit`, `/keldran check` (compares the drawing with the world and counts the people; load the city first). Also in the playtest menu under World.
- `KeldranPlan` draws the land and the city, `Hearth` has the walls, roofs, halls and homes, `Keldran` weighs the hills and hands out homes and work.
- Test: `PEOPLE_ONLY=1 ./gradlew runServer -Psmoke` prints `keldran OK`. Smoke worlds build it only with `-Deternia.ordel=true` (all cities).
