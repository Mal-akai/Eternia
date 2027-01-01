# The stories

A main story in chapters, and **side stories** in other cities that stand on their own. Nobody needs a side story for the main one, and none of them mentions its villain.

## The main story

One story for every player, in chapters. Each player goes at their own pace, and friends on the same step help each other. Chapter 1 is built. The plan for the rest is Claude's and not confirmed by GOD: see *What comes next*.

### Chapter 1: A Cold Morning

It starts by itself, about a minute after a new character arrives in **Veyr**. About 20 to 30 minutes.

| Step | What to do |
|---|---|
| Roses | Talk to **Willa Hollybrook**. The ground under Veyr went cold for a moment. |
| Buds | Smash **5 Rime Buds** in her garden. |
| The rose | Willa gives you the **Ember Rose**. |
| Sera | The healer has seen frost and burns at once. **Your choice:** tell everyone, or keep it quiet. |
| Trail | Step on **5 cold spots** between the infirmary and the library. |
| Cerin | The archivist knows of one door that nobody opened. |
| Below | Down the library stairs to **the Quiet Door**. |
| Knock | Press **sneak 3 times**. It knocks back, and it talks. |
| Crawlers | Beat **6 Coal Crawlers**. |
| The King | Tell **King Ilyan**. **Your choice:** open it, keep it shut, or "it's lonely". |

**Reward:** 1 gold 5 silver (150 copper), 4 Guild points and an Uncommon satchel. The first player to finish goes into the Chronicle. Choices are saved for later chapters, and Willa, Sera, Cerin, Ilyan and Hesper speak of what you did.

**Ember Rose:** in a hand it keeps extreme cold away. Right-click shows how far Veyr is.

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

Everything that is said is in `eternia/registry/story.json`. A new chapter is a new entry there, with these kinds of step:

| Kind | Needs |
|---|---|
| `talk` | `to` (an id from `cast.json`), `option`, `pages`, then `done` and `reply`, or `ask` and `choices` |
| `fight` | `at`, `foe` (a creature id), `count` |
| `trail` | `from`, `via`, `to` (places a guard knows), `count`, `trace` (`grain`, or nothing for frost) |
| `go` | `at` |
| `knock` | `at`, `count` |

Places in Veyr are `door`, `garden` and every place a guard knows. In the other cities also every place of their plan, such as `reserve`. Any step can have a `scene` (timed lines, a `voice`, sounds), `gives` (an item) and a `note` for the Story page. **Never change an id or the order of steps:** they are saved with players. A chapter plays in one `city`.

**A new side story** is a file like `story_ordel.json` with one chapter, and its name in `Plot.SIDES`. **To take one out,** remove the name and the file; only its keepsake item stays.

Code: `eternia.story` (`Plot` reads the file, `Story` runs it) and `folk/StoryTalk`. The Quiet Door is in `Capital.archive`. Art: `tools/generate_story.py`.

Tests: `STORY_ONLY=1 ./gradlew runServer -Psmoke` plays every story with two players. `./gradlew runServer -PveyrLayoutCheck` checks every place of the story in a real Veyr (with `pause-when-empty-seconds=0`). `/ordel check` and its sisters do it for the other cities.

## What comes next (not confirmed)

2. **Five Lamps:** the five other cities, in any order.
3. **The Quiet Door** opens.
4. **Ash Night:** Veyr has to hold together.
5. **What Remains:** put it out, let it go, or give it a name.

From chapter 3 on, everything happens in or under Veyr, so nobody has to travel late in the game.
