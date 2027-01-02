# The stories

One short story that every new player starts with, and **side stories** in other cities that stand on their own. The big story about the boy of the prophecy is **GOD's own** and is told on the server: nothing here mentions it.

## The first story: A Light to Carry

GOD/Noxys, 1 Jan 2027: a very simple story that is an intro and guide to the world, with a special reward, after which players "feel safe and comfortable to go out on their own for good". The plot, the lines and the numbers are Claude's.

It starts by itself, about 20 seconds after a new character arrives in **Veyr**. About 10 minutes. Nobody leaves Veyr without a light, so you make a lantern: three people each give a part. **Each step teaches one thing.**

| Step | What to do | What it teaches |
|---|---|---|
| Hello | Talk to **Garran**, the trainer | the gold **!**, talking to people |
| A hat | Open the Starter Satchel, put on a helmet and chestplate | satchels, armour |
| The flame | Talk to **Willa**, the gardener | the lights that show the way |
| Buds | Smash **4 Rime Buds** in her garden | sword, power, dodge, stepping back to eat |
| | Back to Willa: a rose that burns | |
| The glass | Talk to **Sera**, the healer | dying is not the end; safe, wild and dead zones; free healing |
| The frame | Talk to **Marten**, the smith | iron, mending |
| The name | Talk to **Miren** in the Guild | quests, coins, Guild points |
| The board | Take a quest. It need not be finished | the Bounty Board |
| The light | Back to **Garran**. **Your choice:** see the world, build a home or fight something big | what to do first, for what you picked |

**Reward:** the **Homelight**, 1 gold 5 silver (150 copper), 4 Guild points and an Uncommon satchel. The first player to finish goes into the Chronicle. Everyone who helped has something to say about it later, and Garran remembers the choice.

**Homelight:** hold right-click for 5 seconds and it brings you to the plaza of Veyr, from the Overworld, the Nether or the End. Once a Minecraft day (20 minutes), counted for the player, not the lantern. Not in a dead zone, a dungeon or another Eternia world, and being hurt stops it. In a hand it also keeps extreme cold away. It is soulbound, so dying never costs it. Lost it all the same? Garran makes a new one for free.

## Side story: The Empty Box (Ordel)

Waits at **Rysa Fenn** in Ordel's grain store: whoever comes near sees the gold **!** over her. About 10 minutes, whenever a player likes.

| Step | What to do |
|---|---|
| The box | Fen Barrow's box has been sealed and empty for 30 years. Now it rattles. |
| Grain | Step on **5 heaps** of grain, from the store over the bridge to the mill. |
| Brin | The miller thought it was mice. |
| Ticks | Clear **5 Grit Ticks** out of the mill. |
| Jassa | The Seed House knows the grain: **Barrow's rye**, lost in the Long Winter. |
| The bottom | Rysa finds a second bottom and a note. **Your choice:** tell everybody, or keep his secret. |
| The loaf | Olla bakes one cup of it. |

**Reward:** 80 copper, 2 Guild points, a Common satchel and **Barrow's Loaf**: 5 drumsticks, one bite a Minecraft day, never used up.

The box comes from [Ordel's lore](lore/ORDEL.md) ("a sealed but empty grain box"). What was in it, the rye and the note are Claude's invention, not confirmed.

## How players find their way

- A gold **!** stands over the person to talk to, seen through walls up to 64 blocks away.
- Their story answer is **gold** and comes first.
- **/story**, the green button in chat and **Show me the way** in the Codex (Guide, Story) light the way. Guards do it too.
- The **Story** page keeps what happened so far, side stories too. Its button decides which story the lights follow; otherwise it is the one you last did something in.

## Rules

- Story creatures may enter Veyr and hurt players there. Nothing else may. At most 4 at a time near one fight, and they vanish when nobody on that step is within 40 blocks. They are never saved.
- A beaten creature counts for **every** player on that step within 24 blocks.
- On Peaceful, the fights finish by themselves.
- Logging out keeps everything. A scene goes on where it stopped.
- A reincarnated character starts the story over.
- The story needs the walled Veyr. Worlds without it say so.

## For admins

- `/story admin next [player]` finishes the step they are on in the story they last followed and gives what it gives.
- `/story admin reset [player]` starts every story over.
- `/story admin side <id> [player]` starts a side story over, such as `empty_box`.
- All are buttons under World in the playtest menu (key U).

## Adding to it

The first story is `eternia/registry/story.json`. These are the kinds of step:

| Kind | Needs |
|---|---|
| `talk` | `to` (an id from `cast.json`), `option`, `pages`, then `done` and `reply`, or `ask` and `choices` |
| `fight` | `at`, `foe` (a creature id), `count` |
| `trail` | `from`, `via`, `to` (places a guard knows), `count`, `trace` (`grain`, or nothing for frost) |
| `go` | `at` |
| `knock` | `at`, `count` |
| `do` | `what`: a step of the beginner guide, by its id in `guide/Quest.java`. Done when the guide says so. `at` if there is a place for it |

Places in Veyr are `door`, `garden` and every place a guard knows. In the other cities also every place of their plan, such as `reserve`. Any step can have a `scene` (timed lines, a `voice`, sounds), `gives` (an item) and a `note` for the Story page. **Never change an id or the order of steps:** they are saved with players. A chapter plays in one `city`.

**A new side story** is a file like `story_ordel.json` with one chapter, and its name in `Plot.SIDES`. **To take one out,** remove the name and the file; only its keepsake item stays.

Code: `eternia.story` (`Plot` reads the file, `Story` runs it) and `folk/StoryTalk`. The **Quiet Door** in the archive under the library (`Capital.archive`) is from an older story and has none now: the place `door` is free to use. Art: `tools/generate_story.py`.

Tests: `STORY_ONLY=1 ./gradlew runServer -Psmoke` plays every story with two players. `./gradlew runServer -PveyrLayoutCheck` checks every place of the story in a real Veyr (with `pause-when-empty-seconds=0`). `/ordel check` and its sisters do it for the other cities.
