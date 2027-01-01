# The main story

One story for every player, in chapters. Each player goes at their own pace, and friends on the same step help each other. Chapter 1 is built. The plan for the rest is Claude's and not confirmed by GOD: see *What comes next*.

## Chapter 1: A Cold Morning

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

## How players find their way

- A gold **!** stands over the person to talk to, seen through walls up to 64 blocks away.
- Their story answer is **gold** and comes first.
- **/story**, the green button in chat and **Show me the way** in the Codex (Guide, Story) light the way. Guards do it too.
- The **Story** page keeps what happened so far.

## Rules

- Story creatures may enter Veyr and hurt players there. Nothing else may. At most 4 at a time near one fight, and they vanish when nobody on that step is within 40 blocks. They are never saved.
- A beaten creature counts for **every** player on that step within 24 blocks.
- On Peaceful, the fights finish by themselves.
- Logging out keeps everything. A scene goes on where it stopped.
- A reincarnated character starts the story over.
- The story needs the walled Veyr. Worlds without it say so.

## For admins

- `/story admin next [player]` finishes the step they are on and gives what it gives.
- `/story admin reset [player]` starts the story over.
- Both are buttons under World in the playtest menu (key U).

## Adding to it

Everything that is said is in `eternia/registry/story.json`. A new chapter is a new entry there, with these kinds of step:

| Kind | Needs |
|---|---|
| `talk` | `to` (an id from `cast.json`), `option`, `pages`, then `done` and `reply`, or `ask` and `choices` |
| `fight` | `at`, `foe` (a creature id), `count` |
| `trail` | `from`, `via`, `to` (places a guard knows), `count` |
| `go` | `at` |
| `knock` | `at`, `count` |

Places for `at` are `door`, `garden` and every place a guard knows. Any step can have a `scene` (timed lines, a `voice`, sounds), `gives` (an item) and a `note` for the Story page. **Never change an id or the order of steps:** they are saved with players. People outside Veyr can't be talked to for the story yet; chapter 2 needs that.

Code: `eternia.story` (`Plot` reads the file, `Story` runs it) and `folk/StoryTalk`. The Quiet Door is in `Capital.archive`. Art: `tools/generate_story.py`.

Tests: `STORY_ONLY=1 ./gradlew runServer -Psmoke` plays the chapter with two players. `./gradlew runServer -PveyrLayoutCheck` checks every place of the story in a real Veyr (with `pause-when-empty-seconds=0`).

## What comes next (not confirmed)

2. **Five Lamps:** the five other cities, in any order.
3. **The Quiet Door** opens.
4. **Ash Night:** Veyr has to hold together.
5. **What Remains:** put it out, let it go, or give it a name.

From chapter 3 on, everything happens in or under Veyr, so nobody has to travel late in the game.
