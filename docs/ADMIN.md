# Running a server

**No server yet?** [SERVER_SETUP.md](SERVER_SETUP.md) takes you there step by step.

Author: Claude. GOD asked for "frameworks for me to be a server admin better". Which tools came first was Claude's pick.

**Press I, or type `/admin`.** Operators only. Everything is a button: rest the mouse on one and the line below says what it does. Anything that can hurt asks for a second click.

| Page | What you can do |
|---|---|
| **Players** | Go to someone, **watch them unseen**, look in their bag, bring them, heal them, free them when stuck. **Give back lost things.** Freeze, mute, kick, ban. |
| **Reports** | What players sent with **`/report my house is gone`**. Click one to stand where it was written. |
| **Undo** | Who changed something near you, and **one click to put it all back**, stolen items too. |
| **Events** | Call everyone together, **monster waves**, a boss, a mythical beast, double points, presents. |
| **Stories** | **Your own characters, quests, treasure hunts and special items**: [STORY_TOOLS.md](STORY_TOOLS.md). |
| **Settings** | PvP, monsters, TNT, disasters, invited players only, difficulty, safe zones. No files, no restart. |
| **Server** | Is it lagging, and **where**. Clean up items on the ground. |

## When someone wrecks a house

1. Go there and open **Undo**. Click the name, then how far back.
2. Blocks come back as they were, chests with what was in them. What **others** built there since is left alone.
3. Wrong person? **Take back the last undo.**

- Who lit the fire or the TNT is blamed for all of what burned or blew up.
- Not sure who it was? Switch on **Click a block to see who changed it** and click one.
- The thief **keeps** what they took; the chest gets its own back. Take the stolen things out of their bag on the Players page.
- The server remembers **7 days**, or the last 400,000 changes.

**Not remembered:** what disasters and wild creatures do by themselves, chests on donkeys and in minecarts, and land an ability changes some time after it was cast.

## When someone lost their things

Copies of every player make themselves: when they join, **just before they die**, every 15 minutes, and before you change anything about them. Choose **Items and experience**, or **Everything** if their powers broke too. If their body still lies somewhere, they can end up with things twice.

## Events

Everyone gets a **[COME ALONG]** button and is **brought back** at the end. Nobody is pulled out of a dungeon, a duel or a fight. Fights start after one minute. Players can also type `/event join` and `/event leave`.

## For developers

- Code: `eternia/admin/`. Files: `<world>/eternia_admin/` (`trail.dat`, `players/`), and the saved data `eternia:admin`.
- `Trail` records blocks through mixins at `Level.setBlock`. Code that changes blocks for a player outside that player's own tick or click should wrap it in `Trail.as(player, ...)`, or nobody is blamed.
- A new button is one `row(...)` in `Panel.java`; its command is checked on the server against the player's own rights, like a typed one.
- A new switch is one line in `Settings.java`.
- `ADMIN_ONLY=1 ./gradlew runServer -Psmoke` runs only this test (30 seconds). It is part of the normal launch test too.
- The playtest menu (key U) is for testing and will go one day. This one stays.
