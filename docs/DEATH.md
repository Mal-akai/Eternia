# Death and getting your body back

Asked for by GOD/Noxys on 29 December 2026: "a way for players to be able to get their bodies back in a fun but balanced way rather than having to travel 5000 blocks away and dying 6 times on the way". Code: `eternia.death`. Art and names: `tools/generate_death.py`. All names and numbers are Claude's drafts.

## When you die

- **Your body stays where you fell, with everything you carried.** Each thing goes back to its own slot later.
- **It is safe.** It never despawns or burns, and nobody can loot it, not even the player who killed you.
- If you fell into lava or the void, it lies at the **last solid ground** you stood on. If you died in a dungeon, it lies **outside**, where you last stood.
- The body also holds **20% of the Tao you had**.
- Dying with nothing on you costs nothing and leaves no body. Worlds with `keepInventory` on have no bodies at all.

## Four ways to get it back

| Way | Cost | How |
| --- | --- | --- |
| **Soul Run** | Free | Race the Reaper to your body as a ghost (below) |
| **God Coin** | 1 God Coin, bank first | The body comes to you at once |
| **Walk** | Free | Touch it. Close by, it glows and blue flames rise over it for you |
| **A friend** | Free | They right-click your body and it goes home to you. They can see it wherever you are |

The screen opens by itself after you respawn. **O** (or `/body`) opens it again at any time.

## The Soul Run

1. You become a ghost **140 blocks from your body**, however far away that is, in any world.
2. After 3, 2, 1 you fly. **Forward goes where you look.** Hold sprint to go faster. Nothing in the world can stop you.
3. **10 soul lights** curl round the way there. Each one knocks the Reaper back 8 blocks. **Each one you miss lets it leap 15 closer**, so flying straight gets you caught.
4. At the body you choose: **stand up here** (nothing can hurt you for 10 seconds, until you attack) or **take it home**.
5. All 10 lights: you wake at **full health** and the Reaper forgets your earlier deaths.

**Caught:** you are back where you were, and a third of the Tao in the body goes to Gaia's sun. After the **third** time the body comes home by itself, without that Tao. So gear is never lost.

**Dying often:** each death within 20 minutes of the last makes the Reaper 1.5 blocks a second faster, up to 4 steps.

| | Blocks a second |
| --- | --- |
| Ghost | 12, sprinting 20 |
| Reaper | 9, plus 1.5 for each quick death, plus 0.12 for each second of the run |

You can't set off in the middle of a fight or a duel, or inside a dungeon. Leaving the game in the middle puts you back where you started and does not count as a try.

## For whoever works on it

- Bodies are saved **in the owner's player data** (`eternia_fallen`), so items and inventory are always written together. The figure in the world is only a picture. It shows while the owner is online.
- A ghost is a player in Spectator mode. Where they came from is saved under `ghost` until the run ends, and put right at the next login.
- `DEATH_ONLY=1 ./gradlew runServer -Psmoke` runs only this test (30 s). The launch test wants "bodies OK".
- Pictures: client with `-Deternia.deathshots=true -Deternia.smoke.step=9999` on the smoke world.
- Playtest menu, page Me: **Leave my body far away** and **Calm the Reaper**. The first is also `/body admin far`.

## Open questions

- The older idea that Tiff sells back what death took: the 1 God Coin fee stands in for it, without a character.
- Pickpocketing and looting between players are not in. Killing a player gives you none of their things.
