# Playtest menu (temporary)

Try any part of Eternia without typing commands, then put yourself back. Made for playtests, meant to be taken out before a real release.

## Use it

- Press **U**, or type **`/playtest`**.
- **Your character is saved by itself** before your first test. **Reset > Put me back** returns your items, race, powers, health and place.
- Buttons that delete or change a lot ask for a **second click**.
- Every page has a **search box**.

| Page | What is on it |
| --- | --- |
| Reset | Put me back, save me now, heal, reset powers, new character, empty inventory, remove creatures and drops, calm the world, close dungeons |
| Me | Max everything, soul seal, points, game mode, trained flight |
| Races | Become any race with its racial skills |
| Abilities | Any ability as your own at level 100 |
| Items | Every Eternia item, and skill scrolls |
| Creatures | Every creature, dragons, beasts, a practice dummy that shows your damage |
| World | Seasons, weather, disasters, sites, dungeons, fallen stars |

**Resets cannot repair land.** Craters, mountains and built sites stay. Use a test world.

## Who can use it

- **Singleplayer:** the owner of the world, cheats or not.
- **Servers:** operators, and players an operator names with **`/playtest allow <player>`** (`/playtest deny <player>` takes it back).
- Everyone else is refused by the server. It only runs commands that are on the menu.

A named tester can press every button, disasters included. They get no other operator commands.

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

- The launch test checks every button's command, refusal of strangers, the resets and the saved character.
- `PLAYTEST_ONLY=1 ./gradlew runServer -Psmoke` presses **every button** and lists the ones that refuse. The world it leaves is a mess (deep winter, floods, open dungeons), so do not run the client tests on it.

## Turn it off or remove it

- **Off:** set `Playtest.ENABLED` to `false`. The key, the command and the messages are gone. Also drop the "playtest" checks from `.github/smoke.sh` and the tests in `Smoke.java` and `SmokeClient.java`.
- **Out:** delete `eternia/playtest/` and `eternia/race/PlaytestRace.java`, then the lines that no longer compile (`Eternia.java`, `Smoke.java`, `SmokeClient.java`), the "playtest" lines in `smoke.sh` and `key.eternia.playtest` in `en_us.json`.
