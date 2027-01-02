# Instant fun

Fun that needs **no knowledge and no trigger**. Asked for by GOD/Noxys on 29 December 2026: "surface level content for the kiddos", "shiney keys to dangle in their face", "players love gambling and gachas". Code: `eternia.fun`. All names and numbers are Claude's drafts.

## What comes to the player

| What | What happens |
| --- | --- |
| **Balloon present** | Floats down in front of you in a small warm glow, with sparkles and paper scraps drifting round it. **Touch it, click it or hit it** and it bursts into prizes. |
| **Goldie, the golden pig** | Runs from you, never far. **Every hit spills treasure.** The 8th hit is the jackpot. A hit is a hit, whatever the weapon. Leaves after 100 seconds. |

- The first present comes after **1 minute** in the overworld. It holds a Gobbler, 3 or 4 tokens, Party Poppers and food.
- After that a visitor comes every **10 to 18 minutes** you spend in the overworld, present and pig in turn. Each player has their own clock.
- Visitors wait until you stand under open sky, and until nobody else's visitor is within 48 blocks.

## What stands in the world

**Boing shrooms:** four giant mushrooms that throw you from one to the next, with a **chest on the highest** and a **Gobbler at the foot**. About 1 in 110 new chunks is picked, and the patch grows if the spot is open and fairly flat. Only new land gets them. A cap always throws you about 8 blocks up; **sneak to stop**. The landing after a bounce never hurts. The blocks can be picked up and built with.

**Petal caches** and **wish cairns:** two small new-chunk landmarks, each about 1 in 220 chunks (only when the entire 5×5 footprint is clear natural ground). One is surrounded by violet-blue petals and azaleas, the other by stone and lanterns. Each chest holds tokens, supplies and satchels. No entity spawns; the generation check refuses a footprint with any existing feature, so reopening or reloading it cannot refresh its loot.

## The Gobbler

A prize machine. **One Lucky Token, one prize, never nothing.** Tokens are only found by playing, and cannot be bought with God Coins or anything else.

| Common | Uncommon | Rare | Epic | Legendary |
|---|---|---|---|---|
| 55% | 27% | 13.5% | 4% | 0.5% |

- **The first pull is Rare or better.**
- **An Epic or better comes within 20 pulls** of the last one. The screen counts down.
- The odds are on the screen, and the items that run past are rolled with the same odds, so the reel never fakes a near miss.
- The server picks the prize before the reel moves. Closing the screen or leaving the game does not lose it.

**Tokens:** Goldie (2 or 3), presents (1 or 2), a shroom chest (2 or 3), your first win, and 5 monsters in a row (once every 5 minutes).

**Minikins:** 17 little figures, split into two independent series. The original 12 still pay a **Mythic Satchel**, once. Five new woodland figures (Wishing Sprout, Postmaster Raven, Little Ember Stag, Pocket Ohmen and Pocket Hoard) pay an **Epic Satchel** on first completion. Existing completed original sets never pay their reward again. Any 3 craft into 2 tokens. New prizes include firework rockets, glow ink, leads, name tags, experience bottles, shulker shells and nether stars. Tier odds and pity are unchanged.

## Kill streaks

Beat the next monster within **8 seconds** and the screen shouts: DOUBLE, TRIPLE, RAMPAGE, UNSTOPPABLE, MONSTER MASHER, ETERNAL. From three on you also get Speed and a heart. Monsters from spawners do not count.

## The coach

Shows **one key and one short line at the moment it helps**: block, parry, plunge, dig in, slide down a wall, use your power, eat, open a satchel, read a scroll, break a Fate Cache, open a dungeon and more.

- It draws the player's own key, or a mouse with the right button lit.
- A tip is gone for good once the player **does it**, or after **3 showings**. At most one tip every 15 seconds.
- **Blocking follows the sword rules:** a shield, or a sword against arrows, says **HOLD**. A sword against a hit says **JUST BEFORE**, and once that worked, **LAST MOMENT** for the parry.
- `/fun tips off` and `/fun tips on`.

**To teach something new,** add a line to `Coach.TIPS` and call `Coach.did(player, "id")` where the game sees the player do it. Sword moves report themselves through `Guard.listen`.

## For testing

The playtest menu's World page has buttons for all of it. Operators can also type `/fun call present`, `/fun call first_present`, `/fun call goldie`, `/fun call shrooms`, `/fun call petals`, `/fun call cairn`. `-Deternia.funshots=true` plays through all of it on the smoke world for screenshots.

Models, sprites, loot tables, recipes and names come from `tools/generate_fun.py`.
