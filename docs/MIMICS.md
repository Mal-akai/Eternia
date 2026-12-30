# Mimics

Author: Claude. Asked for by GOD/Noxys (25 Dec 2026), who sent three pictures as ideas: a pot, a jukebox and a chest.
The designs here are new and share only the idea. **Every name, number and chance below is a first draft.**

## The three

| Mimic | Pretends to be | Health | Bite | Its trick |
| --- | --- | --- | --- | --- |
| **Lockjaw** | a chest | 44 | 6 | Snaps open and throws intruders away, swallows up to 16 of a stackable item from your pack (never gear, never what you hold), and sends a shell pulse towards distant foes |
| **Crackpot** | a decorated pot | 26 | 4 and poison | Leaps at you. Once, under 40% health, it runs off to hide again. Fire doesn't hurt it |
| **Earworm** | a jukebox | 38 | 5 | Plays a tune that hurts, makes you dizzy and pulls you closer |

Whatever a mimic swallowed, or found in the chest or pot it was posing as, drops when it dies.

## How they hide

A hidden mimic is the real Minecraft block with an invisible mark, so it looks right in every resource pack, and at Christmas.
Right-click, hit, shoot or blow it up and it opens. If you get away, it looks for a good spot, next to real containers if it can, and becomes a block again. It heals half a heart every 10 seconds while hidden.

- **In loot:** one unopened single loot chest or pot in 20 is a mimic, in the Overworld, Nether and End. The world seed decides which. The bonus chest is always honest.
- **In the wild:** about every 20 minutes of play, one settles 20 to 40 blocks from a player and out of sight. If nobody finds it, it leaves after two days.
- **Creeping:** when nobody is looking, it moves a little closer, but never within six blocks.
- Peaceful turns all of this off. With `mobGriefing` off they don't creep, and they hide as a still creature instead of a block.

## How to spot one

- A chest lid lifts by itself, a pot wobbles, a jukebox plays with nobody near it.
- **Sneak and stare** at a chest, pot or jukebox for a second and a half to roll a d20 for Perception. 15 or more tells you the truth. A lower roll only says what it looks like. One roll a day for each box.

## Trying them out

`/mimic hide <lockjaw|crackpot|earworm>` puts one three blocks ahead, `/mimic wild <kind>` hides one nearby, and `/mimic find` lists the ones around you. There are spawn eggs too. In creative, hitting one just breaks it, so right-click instead.

## For developers

- `eternia.mimic`: `Kind` (numbers), `Mimic` (the creature), `Disguise` (hiding, loot, creeping, Perception), `MimicTest` (server launch test).
- Models, animations, skins, loot tables, spawn eggs and bestiary text come from `python3 tools/generate_mimics.py`. Edit that, not its output.
- Bones named `chest_*`, `pot_side`, `pot_base`, `juke_side` and `juke_top` borrow the game's own textures through `Animated.boneTexture`, so the creature matches the block it came from.
- To add one: a `Kind`, its box in `Kind.of/state/facing`, its trick in `Mimic.trick`, and its model in the generator.
