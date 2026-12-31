# Machines that work for you

Author: Claude. **A first draft: GOD has not chosen this yet.** Part 1 is built, everything after it is only a plan. The numbers of part 1 live in `science/Automation.java`.

**Why.** A Star Engine gives 2 MW and most machines use 20 kW at most. Late in the game there is power to spare and little worth spending it on, while ore, building stone and a city's store still take hours by hand. So power should turn into things, and more power into things faster.

## Rules for all of it

- **Power is the price.** Everything works slowly on a small plant and fast on a great one. Nothing is free and nothing needs a fuel of its own.
- **The land stays whole.** No pits, no stripped hills, nothing built is touched.
- **You set it up once.** No menus full of settings: where a block stands says what it does, and an empty hand asks it how it is doing.
- **A redstone signal stops any of them.**
- **They run only where somebody keeps the land loaded,** like everything else in Minecraft.
- **It must not replace adventure.** Star Metal, Nth Metal, Aetherium, Mythril and crystals never come out of a machine.

## Part 1: mine and carry (built)

### Drill Rig
Comes with **Mana Batteries**. Put a chest or barrel beside it and run power to it.

- It takes **every ore in 3 by 3 chunks** (48 by 48 blocks), from its own height down to the bedrock, the highest first.
- **1 MJ for each ore,** more for harder ones (Deepslate 1.5, Ancient Debris 10). At most 2 MW.

| Power | Ore blocks an hour |
| --- | --- |
| 16 kW (one Arcana Generator) | 58 |
| 500 kW (a sleeping volcano) | 1,800 |
| 2 MW (a full Star Engine) | 7,200 |

- **No holes:** the ore turns into the rock around it. Real drillers pack old holes with crushed rock as well.
- When the ore is gone it goes on **below the bedrock, for ever,** at 10 MJ a find: 720 finds an hour at 2 MW. Mostly iron, copper and coal, then redstone, gold, lapis and quartz, and now and then a diamond or raw uranium (1 in 50 each). Only in the Overworld.
- Ore within 3 blocks of something built stays. It does nothing near Veyr and the other cities, or in a settlement of someone who is not your friend.
- A full chest stops it, and it uses no power while it waits.
- The energy is close to real: breaking a cubic metre of hard rock with a drill takes around 200 MJ, so a hole one metre long and 8 cm wide takes 1 MJ.

### Blower and Air Tubes
Come with **Arcane Refining**. The Blower takes things out of every container that touches it and blows them through the tubes to every container at their ends: 32 items a second for 8 kW, up to 512 tubes. Paris sent its letters like this until 1984.

It sorts by itself. Each thing goes to the first of these that has room:

1. a container with an **item frame** that shows it (nothing else goes in there),
2. a container that already holds some of it,
3. a **City Store**, if the city has a use for it (raw iron and raw copper count as metal),
4. an empty chest or barrel,
5. any other chest or barrel.

A machine or furnace gets only what its frame says or what it already holds, so nothing clogs it.

## Part 2: make (plan)

- **Arc Furnace:** smelts whatever comes in, 100 kW to 1 MW.
- **Assembler:** learns one recipe from a pattern you lay in it, then makes it as long as things come in.
- **Freight Pads:** two Teleport Pads for goods, so a mine can feed a city far away. The price rises with distance.

## Part 3: from energy to matter (plan)

- **Matter Forge,** Age 8. A gram of anything is 90 TJ (E = mc²), so even here it is only for people with several Star Engines. It copies plain materials you show it, one at a time. Never the metals of the list above.
- **Great works** that need hours of all your power, and that everybody on the server sees.

## If GOD picks something else

Nothing else in the mod needs part 1. To take it out: remove `Automation.java`, its three blocks in `Science.java`, the line in `Grid.wired`, `Settle.store` and `Settle.deliver`, the test, and the builds that `tools/generate_automation.py` added.
