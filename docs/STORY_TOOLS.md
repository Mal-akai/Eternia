# Your own characters, quests and treasure hunts

Author: Claude. GOD asked for tools to run stories in the game, "for treasure hunts and special items later". How each part works was Claude's pick.

**Press I (or type `/admin`) and open Stories.** Operators only. No files, no commands, no restart. Nobody sees a quest before you switch it on.

## A treasure hunt in one minute

1. Go to the spot where it should be hidden.
2. **Stories > A treasure hunt, hidden where I stand.**
3. Write the riddle under **What it is about**, and choose the treasure under **Add an item**.
4. **Invite everyone now.** Every player gets a button. **The first one to find it wins**, and the others are told who it was.

Players read the riddle, hear **warmer** and **colder** within 40 blocks, and **hold sneak** on the spot to dig it up. The land is not changed, so it works in a city too. Add more steps for a longer hunt: the last clue can lie anywhere. Whoever is on two hunts hears warmer and colder for the nearest one.

## Ready-made hunts and items

**Stories > Something ready-made.** One click adds a hunt with its characters, words, steps and prize. It is **closed** until you switch it on or invite players, and you can change every word of it.

| Hunt | Where | What it is | Prize |
| --- | --- | --- | --- |
| **Captain Crumb's Treasure** | where you stand | 2 digs and a fight | Captain Crumb's Cutlass |
| **Catch the Golden Goose** | where you stand | a race, the first one wins | Feather of a Very Fast Goose |
| **Four Lost Gnomes** | where you stand | hide and seek, no fights | Gnome Hat |
| **The Last Stand** | where you stand | 4 fights, for a group | Door of the Last Stand |
| **Veyr in Five Riddles** | Veyr | shows new players the city | Boots That Know the Way |
| **The Stolen Spoon** | Veyr | 3 searches, then bring it back | Soup Pot Helmet |
| **The Great Veyr Race** | Veyr | the first three win | Winner's Ribbon |
| **The Crown Nobody Found** | Veyr | one hard riddle, one winner | Crown of the Lucky Fool |

- **Where you stand** needs dry, open land outside a city. The places lie within about 40 blocks, and the riddles say how many steps and which way.
- Deleting a quest also takes away the characters that came with it.
- There are **14 special items** on the same page, the prizes included.

## Characters

| What | How |
| --- | --- |
| Make one | They stand where you stand and look where you look |
| Look | 31 kinds of clothes, hair, beard, skin, ears, 6 sizes from tiny to huge, and anything in their hand |
| Talk | The first words, something to call out, and up to 8 questions with answers |
| Rules | Nobody can hurt or push them. Someone who goes missing stands there again |

`{you}` becomes the player's name. `**two stars**` make words bold.

## Quests

Up to 30 steps, in any order:

| Step | What the player does |
| --- | --- |
| **Talk** | Talks to a character: up to 8 pages, and an answer you write |
| **Bring** | Brings them any item you held, or a special item |
| **Fight** | Beats creatures at a place, where they come when somebody is near, or anywhere in the world. They are never awakened ones. Whoever falls at that place still has their part when the others win |
| **Go** | Reaches a place |
| **Find** | Searches for a hidden spot |

- Each step can **give an item** and have words of its own. **Lights show the way** unless you switch them off.
- **Reward:** coins, Guild points and up to 9 items.
- **How often:** once, once a day, or always. **Who wins:** everyone, or only the first 1, 3 or 10. When two people finish at the same moment, one wins: in a fight, whoever struck the last blow. With 3 or 10 winners, everybody hears which place they took.
- **Beginning it:** from a character (a gold **!** stands over them), by inviting everyone, or for one player.
- **Try it myself** works while it is closed. **One player** helps somebody past a step.
- You can change a quest while players are doing it.

Players: **/quest** shows the way again, and the **Story** page in the Codex lists what they are doing. They can give up there.

## Special items

Hold anything and click **A special item, from what I hold**. Give it a name, a story, a colour, a shine, and powers for whoever holds or wears it: health, damage, speed, jump, digging, armour, luck. Quests can give it, ask for it or have it as the reward. A quest that asks for the lost crown does not take just any golden helmet.

## For developers

- `eternia.maker`: `Made` (everything that was made, saved data `eternia:made`), `Quests` (plays them, attachment `eternia:made_quests`), `Things` (special items). `folk/MadeFolk`: bodies and talk. `admin/StoryPages`: the pages; every button is `/admin make ...`.
- A quest points to characters and special items by number, so later changes count everywhere. Steps have a number that stays when others are moved.
- Who finished a quest is kept with the quest, not with the player: being reborn does not pay twice.
- The ready-made hunts are data: `eternia/registry/pack.json`, read by `maker/Pack`. `./gradlew runServer -PveyrLayoutCheck` checks that their places in a real Veyr are free.
- New kind of step: `Made.KINDS`, `lacks` and `goal`, `Quests.tick`, and its rows in `StoryPages.step`.
- A panel button with the flag `WRITE` opens a box to write in; the command ends with what was written.
- Test: `ADMIN_ONLY=1 ./gradlew runServer -Psmoke`, on a new `run/world`.
- The built-in stories are another system: [STORY.md](STORY.md).
