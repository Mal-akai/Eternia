# Start your Eternia server

Author: Claude. For people who never ran a server. Tested on 1 Jan 2027 with the official NeoForge installer and 30 test players.

## What you need

- **A computer that stays on** while people play, with **8 GB of memory or more** and a fast processor. Playing on the same computer needs **16 GB**.
- **Java 25**, free: [adoptium.net](https://adoptium.net/temurin/releases/?version=25).
- **NeoForge 26.3.0.119**, free: [the installer](https://maven.neoforged.net/releases/net/neoforged/neoforge/26.3.0.119/neoforge-26.3.0.119-installer.jar).
- **The Eternia jar**: [newest version](https://github.com/Mal-akai/Eternia/releases/latest).

**Every player needs the same NeoForge and the exact same Eternia jar** as the server.

## Install it

1. Install **Java 25**.
2. Make a new, empty folder, for example `EterniaServer`. Keep it out of OneDrive.
3. Double-click the **NeoForge installer**. Choose **Install server**, pick your folder, press the button. Does it open as a zip file? Right-click it, **Open with**, **Java**.
4. Double-click **run.bat** (Mac or Linux: `run.sh`). It stops by itself after a moment. That is normal.
5. Open **eula.txt** and change `eula=false` to `eula=true`. That means you accept Minecraft's rules.
6. Put the **Eternia jar** into the folder `mods`.
7. Open **user_jvm_args.txt** and add the line `-Xmx6G` at the bottom: **6 GB of memory**.
8. Do the **settings** below, then start **run.bat** again.
9. **Wait for the cities.** The window says `ETERNIA: all six cities are finished. Players can join now.` after about 2 to 5 minutes. Only a new world needs this.
10. Type `op YourName` in that window. Now you are the admin: **press I in the game**.

## Settings

Open **server.properties** while the server is **off**.

| Line | Set it to | Why |
| --- | --- | --- |
| `white-list` | `false` for everyone, `true` for invited players only | It starts as **true**: only you and invited players get in |
| `view-distance` | `8` | Less land to keep ready |
| `simulation-distance` | `5` | Animals and plants far away rest, which saves work |
| `max-players` | `30` | More than that was never tested |
| `difficulty` | `normal` | It starts on easy |
| `motd` | Your server's name | Players see it in their list |

Leave `online-mode` on `true`: it stops people from joining under your name. `allow-flight` does not matter, Eternia never kicks anyone for flying. Invite someone with `whitelist add TheirName`.

## Let players in

| Way | Cost | What you do |
| --- | --- | --- |
| **You, on the same computer** | Free | Multiplayer, add a server, address `localhost` |
| **Friends in your house** | Free | The same, with your computer's address, such as `192.168.1.20` |
| **Friends elsewhere, with a tunnel** | Free | A program such as [playit.gg](https://playit.gg) gives you an address to share |
| **Friends elsewhere, with your router** | Free | Forward **port 25565 (TCP)** to your computer, then share your home's internet address |
| **A rented server** | Monthly | The best choice for strangers and for playing day and night |

**With the router way, everyone you invite learns your home's internet address.** For people you don't know, use the tunnel or rent.

**Renting?** Ask before you pay: does it have **NeoForge 26.3.0.119**, can you **upload your own mod jar**, and do you get **at least 6 GB**.

## Every day

- **Stop:** type `stop` and wait until the window closes. Don't just close it: the last minutes can be lost.
- **Back up:** stop the server, then copy the folder `world` somewhere else. **Once a week and before every update.**
- **Update:** stop, back up, **delete the old Eternia jar** from `mods`, put in the new one, start. Every player must change theirs too.
- **Run things:** press **I** in the game: [ADMIN.md](ADMIN.md).

## When something goes wrong

| What you see | What to do |
| --- | --- |
| `You are not white-listed on this server!` | `whitelist add TheirName`, or `whitelist off` to let everyone in |
| A player can't join because of **mods or versions** | They need the same NeoForge and the **same Eternia jar** |
| The window closes at once | Check that **Java 25** is installed and `eula.txt` says `true` |
| `Address already in use` | The server is already running. Close the other window first |
| It feels slow | Press **I**, open **Server**: is it lagging, and **where**. Then set `simulation-distance` to `4` |
| It crashed | Start it again, and send the newest file in `crash-reports` with your report |

## For developers

- `city/Builders`: cities never wait for land, take a share of the tick that depends on how busy the server is, and keep an empty server awake until they stand.
- `admin/Breather`: from an average tick of 38 ms on, natural spawning skips some ticks, from 46 ms on all. Dedicated servers only.
- `admin/mixin/ServerMixin`: no kicks for flying; spawn protection does not apply inside the cities, which guard themselves.
- Code that looks at blocks around players uses `eternia.world.Loaded`, never `Level.isLoaded`, which freezes the server until the land is made.
- `admin/mixin/LandUpdateMixin`: code that waits for land (`getChunk`, `getBlockState`) while creatures are being unloaded used to crash the server in `DistanceManager.runAllUpdates`. It no longer does, and the log says once who asked ("who asked"). Still never load land in `EntityLeaveLevelEvent`, `onRemovedFromLevel` or `stopSeenByPlayer`.
- Measured with 30 test players, 400 blocks apart in new land, 4 cores of 2.1 GHz shared with the players: plain Minecraft 73 to 77 ms per tick, Eternia 39 to 45 ms.
