# Mythical beasts

A mythical beast is one of a kind: a unique creature with an absurd amount of magical energy. It hardly ever appears, or has to be called by a ritual (GOD/Noxys, 26 Dec 2026). Only one of each can live in a world at a time.

Mythical Beasts are tier 7 of 8 in the hierarchy of beasts: `docs/lore/BEASTS.md`.

Everything marked *provisional* below is Claude's first draft and waits for the owner's word.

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

**How to beat it:** break the Deposits so it cannot save, and hit the crystals on its back. About 20 blows on them (more with more players) leave it **Bankrupt**: its Savings are emptied, it loses 5% of its life, lies helpless for nine seconds and takes triple damage. Blows on the crystals count double during the Overdraft warning.

It takes to the air each time it loses a quarter of its life, when it is stuck, or when its enemy is far above or below. It never breaks blocks. If nobody is near for five minutes it leaves.

*Provisional:* 250,000 health, 400 attack damage, every move's numbers, seven Minecraft days of rest after a defeat, and that it only comes by ritual.

## Calling it

1. Put a **lodestone** under open sky.
2. Put a **block of gold** three blocks out on each of the four sides.
3. Put a **block of amethyst** two blocks out on each of the four diagonals.
4. Use a **Down Payment** on the lodestone.

The rite takes nine seconds and uses up the gold and amethyst. The lodestone stays. Breaking the ring in that time gives the Down Payment back.

## Items

- **Down Payment:** calls Aurelith. Four gold blocks in the corners, four amethyst blocks on the sides and a nether star in the middle.
- **Spare Change:** drops when it goes Bankrupt and when it dies. Gives back a quarter of your Tao.
- **Trust Fund:** its heart, one for each defeat. Refills all of your Tao every ten minutes and is never used up.

It also drops 12 to 24 gold blocks and 8 to 16 amethyst blocks.

## Commands (operators)

- `/mythical summon aurelith`
- `/mythical energy <0-100>`, `/mythical bankrupt`, `/mythical move <name>`
- `/mythical wake` ends its rest, so the rite works again at once.

## Adding another beast

- Extend `eternia.mythical.MythicalBeast`, which has the energy, moves, boss bars, body parts and the world's ledger (one at a time, rest after defeat). `Aurelith` is the example.
- Register it in `Mythical` and its renderer in `MythicalClient`.
- Draw it in `tools/generate_mythical_beasts.py`, which writes the model, texture, glow levels, animations, item icons, recipe and loot. All art must be original.
- Add its check to `MythicalTest`, which the server launch test runs.
