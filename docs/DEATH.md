# Death and getting your body back

Asked for by GOD/Noxys on 29 December 2026: "a way for players to be able to get their bodies back in a fun but balanced way rather than having to travel 5000 blocks away and dying 6 times on the way". Code: `eternia.death`. Art and names: `tools/generate_death.py`. All names and numbers are Claude's drafts.

Looting, the three zones and the Guild's dogs were asked for by GOD/Noxys on 30 December 2026: "killing a player should let you loot their body except for soulbound stuff obviously", "maybe the guild dogs can fetch your stuff for you for a price or you can bribe them with bones or meat". The feeling to aim for: **relaxed at home, tense in the world, scary in the deep places.**

## The three zones

A big warning shows whenever you cross into another one.

| Zone | Where | What dying means |
| --- | --- | --- |
| **Safe** | The capital, the White Room, a Sanctum | **You lose nothing.** Players can't hurt each other |
| **Wild** | Everywhere else, and dungeons below Epic | Your body stays. Soul Run, dog, bell, friend or walk |
| **Dead** | Dungeons of Epic and up, 60 blocks round a dragon's den (its entrance too), 64 round a living Mythical Beast, the Xenari world | **No Soul Run, no dog, no bell.** Walk back, or a friend revives you |

- **Reviving:** a friend holds right-click on your body for **3 seconds**. If you are still on the death screen you stand up right there with all your things. If you respawned already, you get a message with a link that brings you back to your body (`/body standup`).
- The zone is the one you **died** in, and it stays with the body.
- When a dungeon run ends or falls, the bodies in it are thrown out in front of the door, so nothing is lost for good. Whoever is caught in the collapse finds their body out there at once. From then on they count as wild.
- **When a Mythical Beast dies or leaves,** the bodies near it count as wild. Whoever still waits on the death screen can be revived until they get up.
- Operators can draw their own: `/zone set safe|wild|dead <radius>`, `/zone clear`. `/zone` tells anyone where they are. **A world without the capital has no safe zone until somebody draws one.**
- Rentfree does not make a dead zone, because it is the boss for beginners.

## When you die

- **Your body stays where you fell, with everything you carried.** Each thing goes back to its own slot later.
- **It is safe from the world.** It never despawns or burns. **Only a player who killed you can loot it** (below).
- If you fell into lava or the void, it lies at the **last solid ground** you stood on. In a dungeon below Epic it lies **outside**, where you last stood before going in.
- The body also holds **20% of the Tao you had**.
- Dying with nothing on you costs nothing and leaves no body. Worlds with `keepInventory` on have no bodies at all.

## When a player kills you

- **The killer can loot your body:** right-click opens it like a chest. They take what they like, they can't put things in.
- For **60 seconds** you can't call the body home (no Soul Run, dog, bell or friend). You can still walk up and take it. After that the killer can loot whatever has not gone home yet.
- **Soulbound things are never in there.** Neither is your Tao.
- Leaving the game within those 60 seconds, with the killer within 48 blocks, drops what they could have looted.
- In a safe zone nobody can loot.
- **Leaving in the middle of the fight** counts as dying there, so the killer can loot what was dropped. Only closing the game counts, not a lost connection.
- **You can't be hurt for 10 seconds after you wake up**, until you attack, so nobody can wait at your bed.
- The death screen tells you what beat you and what would have helped ([COMBAT_MECHANICS.md](COMBAT_MECHANICS.md#how-it-ends)).

**What is soulbound:** up to 3 things you bound yourself in a ritual ([SOULBINDING.md](SOULBINDING.md)), the Raven Whistle and the Starter Satchel (item tag `eternia:soulbound`). **They never lie in the body at all,** not even packed in a bundle or a shulker box: you still have them when you wake up. Sacred Relics have to be bound like anything else.

## Ways to get it back

| Way | Cost | How |
| --- | --- | --- |
| **Soul Run** | Free | Race the Reaper to your body as a ghost (below) |
| **Guild dog, paid** | 5 silver, bank first | It brings everything in **30 seconds** |
| **Guild dog, bribed** | 8 bones or 4 pieces of meat | It brings everything in **90 seconds** |
| **Boomerang Bell** | Used up | Ring it and the newest body comes at once. Craft it from 4 gold ingots, an ender pearl, a bone and a stick |
| **Walk** | Free | Touch it. Close by, it glows and blue flames rise over it for you |
| **A friend** | Free | They right-click your body and it goes home to you. They can see it wherever you are |

One dog at a time. It keeps its errand when you log out. If the body is gone before it gets there, it turns round.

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
- Playtest menu, page Me: **Leave my body far away** and **Calm the Reaper**, and buttons for zones and the dog. Some are commands too: `/body admin far`, `/body admin dog` (the dog comes at once).

## Open questions

- The older idea that Tiff sells back what death took: the Guild's dogs stand in for it.
- Pickpocketing is not in.
- Drawn zones have no picture on a map yet.
