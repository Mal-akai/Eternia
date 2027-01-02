# Playtest menu (temporary)

Try any part of Eternia without typing commands, then put yourself back. Made for playtests, meant to be taken out before a real release.

## Use it

- An operator turns it on once per world: **`/playtest on`**.
- Then press **U**, or type **`/playtest`**.
- **Your character is saved by itself** before your first test. **Reset > Put me back** returns your items, race, powers, health and place.
- Buttons that delete or change a lot ask for a **second click**.
- Every page has a **search box**.

| Page | What is on it |
| --- | --- |
| Reset | Put me back, save me now, heal, reset powers, new character, empty inventory, remove creatures and drops, calm the world, close dungeons |
| Me | Max everything, soul seal, points, game mode, trained flight |
| Races | Become any race with its racial skills, or a dragon |
| Abilities | Any ability as your own at level 100 |
| Items | Every Eternia item, and skill scrolls |
| Creatures | Every creature, dragons, beasts, a practice dummy that shows your damage |
| World | Seasons, weather, disasters, sites, dungeons, fallen stars |

**Resets cannot repair land.** Craters, mountains and built sites stay. Use a test world.

## The locks

1. **Off by default.** Every world starts with the menu off. An operator types **`/playtest on`** once per world, and `/playtest off` when testing is over.
2. **Operators only.** In singleplayer that means a world with **cheats on**. Everyone else cannot see the command, and the key does nothing for them.
3. **Checked on every press, by the server.** Someone who loses operator rights is locked out at once, even with the menu open.
4. **Only commands that are on the menu run.** A changed client cannot send its own.
5. **Every press is written to the server log**, with the player's name (`EterniaPlaytest`).

**`/playtest undo <player>`** puts someone back to how they were before testing. It works while the menu is off, and for players who are no longer operators.

## Add a button

Items, creatures, abilities and scrolls **list themselves**. For anything else, call this once from your own module's setup:

```java
TestMenu.add("World", "Neutrino bomb", "Lands 40 blocks ahead.", "mytech bomb", TestMenu.CONFIRM | TestMenu.CLOSE);
```

- Pages: `Reset`, `Me`, `Races`, `Abilities`, `Items`, `Creatures`, `World`.
- The command has no slash. It runs as the player and at the player, with operator rights. Put several commands on separate lines (`\n`).
- `CONFIRM` asks for a second click. `CLOSE` closes the menu so the player sees what happens.
- A command called from inside another command is queued, not run at once. Call the Java method instead if the next step depends on it.

## Check it

- The launch test checks every button's command, that only operators get in and only while it is on, the resets and the saved character.
- `PLAYTEST_ONLY=1 ./gradlew runServer -Psmoke` presses **every button** and lists the ones that refuse. The world it leaves is a mess (deep winter, floods, open dungeons), so do not run the client tests on it.

## Turn it off or remove it

- **Off:** set `Playtest.ENABLED` to `false`. The key, the command and the messages are gone. Also drop the "playtest" checks from `.github/smoke.sh` and the tests in `Smoke.java` and `SmokeClient.java`.
- **Out:** first move `PlaytestRace.look` (the admin tools use it in `eternia/admin/Snapshot.java`), then delete `eternia/playtest/` and `eternia/race/PlaytestRace.java`, then the lines that no longer compile (`Eternia.java`, `Smoke.java`, `SmokeClient.java`), the "playtest" lines in `smoke.sh` and `key.eternia.playtest` in `en_us.json`.
