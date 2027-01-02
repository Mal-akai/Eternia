# Messages

Nothing in Eternia talks to a player through the chat. Somebody or something speaks: a letter from the Guild, a herald, a
voice in your own head. Each has a **voice** (`eternia.text.Voice`) with its own frame, crest, sound and manner.

## The voices

| Voice | Who or what | Manner | For |
| --- | --- | --- | --- |
| SYSTEMUS | the system that runs the world | short, exact, a little proud | levels, skills, gifts, rules. Shown as a **banner** |
| GUILD | a letter with a wax seal | "Clean work. Enclosed: ..." | quests, ranks, ravens, dogs |
| STORY | a page of a book about the player | past or present tense, quiet | chapters, what to do next |
| FOLK | somebody with a face | spoken words, as that person talks | people, pets, other players |
| CITY | a herald, or a town | proud, announces news | houses, honours, settlements |
| SOUL | the player's own body and soul | a feeling, not a report | blood, possession, souls, skills |
| DANGER | a warning | few words: what, and what to do | thieves, earthquakes, bombs |
| COIN | a merchant's ledger | plain, with the item shown | satchels, rewards, prizes |
| SCIENCE | an instrument | a reading | research, machines, radiation |
| STAFF | the people who run the server | friendly, direct | events, mutes, reports |
| WORLD | the world itself, no frame | a line over the sky | volcanoes, seasons, great deeds |

## Writing one

```java
Voice.COIN.say("New Minikin!", "You have **4 of 17**.").icon(stack).from("Your collection").to(player);
Voice.FOLK.line("**I offer you a soul deal.** {-When you die, I take all your Tao.}").by(other).button("ACCEPT", "/...").to(player);
Voice.WORLD.say("A mountain smokes", "The volcano to the **south** is awake.").toAll(server);
```

- **The title says it all** for somebody who reads nothing else. At most 60 characters. `line(text)` takes a short first
  sentence as the title.
- The text says what it means for the player, and what to do. Two or three short sentences, never more than 420 characters.
- Mark what matters: `**key fact**`, `{+good}`, `{-bad}`. A plus sign you want to see is written twice: `{++2 points}`.
  Marks can't be put inside each other. `<key.eternia.character>` shows the reader's own key.
- Write what happened, not what the program did: "Your heart beats", not "Race changed to human".
- `a` or `an` before a name is corrected by itself. Plurals are not.
- The first two buttons can be pressed with **X** and **Shift + X** (Answer A Message in the controls), or clicked while
  the chat is open.

- A STORY message without a title, under its own sender, says **what to do now**. It goes ahead of everything that waits, and
  takes the place of the one before.

## Who goes first

Cards wait in a line, and an urgent one goes ahead: DANGER first, then what to do now in a story, then STAFF and every card with
a button, then the rest. One of these also takes the place of ordinary news that had its first seconds. A card that was hardly
read comes back later. An invitation to a hunt goes away when the hunt is over.

On a small screen the cards make room for big words in the middle, and stay above the key tips.

## What stays where it was

- Replies to a command (`sendSuccess`) stay in the chat: whoever types there reads there.
- Quick words over the hotbar (no Mana, not ready yet) stay there.
- The chat keeps a copy of each message, seen only while the chat is open.

## Systemus

Systemus matters more than the rest, so it has a banner at the top of the screen in the middle, one at a time. The banner
stands below boss bars and the dungeon's bar, and waits while a fight with a player, big words or a world event is on.
Just say it with `Voice.SYSTEMUS`. Keep it for what is important: a banner for every small thing is soon ignored.

## Old messages

**M** ("Read Old Messages" in the controls) opens a page with the last 300 messages of this world, newest first, and a
list of senders to pick from. They are kept after the game closes: in the world's own folder, or for a server in
`eternia/messages` in the game's folder, on the player's computer. `MessageLog` keeps them, `MessageScreen` shows them.

## Size

- Two messages at most stand on the screen. Danger, and what to do now in a story, may be the third.
- Their size follows the height of the screen, not the interface scale. **Options > Eternia Visuals > Message Size** makes
  them Medium or Large.
- Keep the ornaments of a frame within the outer 10 pixels: the text starts at the 11th.

## Art and tests

- Frames, crests and buttons are drawn by `python3 tools/message_art.py`. Change them there, not in the textures.
- The launch test (`eternia.dev.MessageTest`) listens to every message the other tests cause. It fails on an empty one, on
  one that is too long and on marks that show. `-Deternia.messages=true` writes them all to the log as `SAID`.
