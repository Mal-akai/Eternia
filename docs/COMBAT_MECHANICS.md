# Combat mechanics

How fighting works for players, apart from abilities and items with their own pages. All numbers are provisional.

## Fights between players

Asked for by GOD (1 Jan 2027): "i want players to battle and not just feel like button mashing i want there to be skill needed". Code: `eternia.combat.Clash` (the fight) and `Moves` (dodge and heavy strike).

**The idea in one line: quick beats heavy, heavy beats guard, guard beats quick. A dodge in time beats all three, and a fake beats a dodge.**

| Move | How | Good against | Loses to |
| --- | --- | --- | --- |
| **Quick hit** | Click once the weapon has recharged | A wind-up: it stops it | A block or parry |
| **Heavy strike** | Hold attack on a target, let go when the bar is gold | A guard: breaks a sword's, knocks a shield down for 3 seconds. 40% more damage | A quick hit, a parry (reels half as long again), a dodge |
| **Guard, parry** | Right-click with a sword just before the hit | Quick hits | A heavy strike, a plunge |
| **Dodge** | **Left Alt**, the way you walk, or backwards | Everything, for 0.35 seconds | A fake: it can't be used again for 0.7 seconds |
| **Fake** | Start a heavy strike, then guard, dodge or let go early | Whoever dodges or parries too early | A quick hit |

### One bar pays for everything

The guard bar under the crosshair is the fighter's **breath**. Against another player every move is paid from it:

| | Cost of 100 |
| --- | --- |
| A full swing / a rushed one / one at thin air | 5 / up to 15 / 6 |
| A skill, a relic's power, a spell scroll, a dragon sword's power | 16 |
| A heavy strike / one that misses / a fake | 14 / 20 / 6 |
| A dodge (also outside fights) | 28, of which 20 come back if something would have hit |
| Guarded blows | as below, under "Guards break" |

- It comes back at 30 a second once you do nothing for half a second. **Patient swings never empty it; hammering empties it in 6 to 12 clicks.**
- At 0 you are **out of breath** for 2 seconds: no guard, dodge, heavy strike or skills, and your blows on players do half.
- **Monsters cost nothing.** Swings and skills are only paid while you fight a player: from the first blow until 10 seconds after the last.

### Dodge

- Nothing with an attacker behind it touches you for 7 ticks: blows, shots, skills and blasts. Fire, falls and damage marked as undodgeable do.
- If something would have hit, the one who struck is open to **one blow half as strong again**, as after a parry, but does not reel.
- It needs ground under your feet. It works the same against monsters.
- Lag is made up for as with the guard: at most 6 ticks, and the window moves, it does not grow.

### Heavy strike

- Winding up takes 12 ticks after the first 4 of holding, longer for slow weapons (30 at most). Everybody sees and hears it: the pose, a glint at the blade, a chime when it is ready. You walk 35% slower. Held for 2 seconds after that, it is lowered.
- Against a player the button waits up to 4 ticks: let go and it is a quick hit, keep it down and it is a heavy strike. Against monsters the quick hit lands at once and the heavy one follows.
- Only a **full** quick hit stops a wind-up, a rushed one does not.
- Every weapon but spears can do it. It is never a critical hit. Outside fights the button still digs when it was pressed on a block.

### Nobody falls to one burst

Within 2 seconds one player can take **half of another's full health**. Whatever goes beyond that counts a quarter. Bombs that somebody placed are left out, they are meant to be deadly. Explosions made by skills are not.

### Nobody stands helpless

- **Paralysis** from a player holds for 1.5 seconds at most, and not again for 5 seconds after. A dodge breaks it, as long as there is breath for one.
- **Slowness** from a player goes no further than level 3, so there is always a way out.
- A dodge in time slips curses and other harmful effects as well as blows.

### More than two

Everybody you trade blows with is in your fight. When one of them falls or leaves, the fight goes on with the others. One bar has to last for all of them, so several who take turns are dangerous, and the death screen says so.

**In a safe zone** nobody can be hurt, so a blow at a friend there costs no breath and starts no fight.

**A monster's kill stays a monster's kill.** If other players took less than 40% of the hearts of somebody a monster killed, nobody won, and nobody may loot them: friends who fight side by side graze each other.

### Nothing in the way

During a fight with a player, letters, news and other messages wait until it is over. Only danger and questions (somebody offers a deal) still show. What to do next in a story waits too.

### Practising alone: a sparring partner

**Trainers and watch captains** (one in every city, Garran and Garrick in Veyr) have the answer **"Fight me!"**: a practice fight, **first to 5 touches**. Code: `eternia.combat.Spar`.

- The rules are those of a fight between players, breath included. **Nobody loses a heart**, armour does not wear, and leaving costs nothing.
- Each of their moves can be told apart before it lands: sword **out to the side** is a quick hit, **both hands over the head** a heavy strike, **across the chest** a guard, **arms thrown open** means hit them now.
- A swing that has not recharged, or one on a raised guard, is no touch.

| | Quick hit announced | Heavy strike announced | Sees things coming |
| --- | --- | --- | --- |
| **Go easy on me** | 15 ticks | 32 ticks | never |
| **A fair fight** | 11 | 25 | 40%, strikes back off a guard |
| **Don't hold back** | 8 | 20 | 70%, follows up, fakes heavy strikes |

- The **first win** of each gives a Common, Uncommon or Rare satchel, once per player. Whoever loses hears the one thing that would have helped most.
- **Others can talk to them meanwhile,** so nobody has to wait with their story. Only the next fight waits its turn.
- It ends without a winner after 4 minutes, 16 blocks away from where it began, or when a real player joins in. It needs a difficulty above Peaceful.

### How it ends

- **The death screen says what beat you:** who, with how much health left, what took most hearts, how many hits you stopped, and **the one thing that would have helped most**. A duel tells the loser the same in a message.
- **Leaving the game within 10 seconds of the last blow loses the fight,** if the other one is alive and within 64 blocks: you die there, and they can loot you. The pause screen warns you. A lost connection, a kick and a server stop do not count; a game that crashes can't be told from one that was closed.
- **Whoever was killed by a player can't be hurt for 10 seconds** after waking up, until they attack.

`FIGHT_ONLY=1 ./gradlew runServer -Psmoke` tries every rule in half a minute. CI wants "player fights OK".

## Swordplay

Asked for by GOD (25 Dec 2026). Works with every item in the `minecraft:swords` tag, so swords from other mods count too. Code: `eternia.combat.Swordplay`.

| Move | How | What it does |
| --- | --- | --- |
| **Turn arrows aside** | Hold right-click | Arrows, tridents and thrown or spat projectiles from the front do nothing. |
| **Stab the ground** | Hold **C** | Slows you hard while you are knocked back, on the ground or thrown up to 1.3 blocks above it. |
| **Block a blow** | Raise the sword within 0.75 seconds before the hit | The blow does nothing. Holding the sword up does not stop blows. |
| **Parry** | Raise it within the last 0.3 seconds | The attacker reels. Your next blow on them is half as strong again. A parried shot flies back. |
| **Plunge** | Hold **C** while falling 3 or more blocks onto a foe | A heavy blow that goes through a guard. |
| **Slide down a wall** | Hold **C** while falling beside a wall | The blade drags in the wall and slows the fall to about 3.5 blocks a second. |

The stab key can be changed under Controls > Eternia.

### Turning arrows aside

- The guard covers 60 degrees to each side of where you look. A shield covers 90.
- It costs the sword 1 durability per block, and you walk slowly while it is up, as with a shield.
- Held up, it stops arrows and tridents for as long as you like. Melee attacks have to be met in time, see below. It does not stop magic, fireballs, explosions or piercing arrows. Those are still a shield's job.
- An off-hand item that has a use keeps right-click: a shield is raised, a torch is placed, food is eaten.
- Swords with a power on right-click keep it. Dragon greatswords guard with **sneak + right-click**. Sacred Relics that are swords guard with right-click, and their power stays on sneak + right-click.
- The list of guarded damage types is the damage type tag `eternia:sword_deflects`.

### Timing

Asked for by GOD (29 Dec 2026): "holding guard shouldnt block a sword attack", with lag accounted for. The same rules hold against monsters. Shields keep vanilla's rules: held up, they stop blows.

- A raise in the last 6 ticks (0.3 seconds) before a blow **parries**, one in the last 15 ticks (0.75 seconds) **blocks**. Older raises stop shots only.
- A raise that caught nothing has to be waited out: a new one within 30 ticks of it does not count. After a block or parry the next raise counts at once.
- The strip under the guard bar runs out with the time: gold parries, white blocks, grey means shots only or not ready yet.
- **Player lag.** Once a second the server asks the client of a player holding a sword for an answer and counts the ticks until it comes. That delay is taken off: the windows are judged by what the defender saw. A raise that arrives after the blow, but within the delay, undoes it: the health comes back and it counts as the block or parry it was. The window moves, it does not get wider.
- At most 6 ticks (300 ms there and back) are made up for. Somebody who fakes a delay gains at most those 0.3 seconds. With a worse connection than that, blocks have to come earlier.
- A blow that has already killed cannot be undone, and neither can its knockback.
- **Server lag.** Everything is counted in server ticks, the delay too, so a slow server slows the windows down along with the fight.

### Guards break

Asked for by GOD (29 Dec 2026): flesh the parry out for fights between players. The same rules hold against monsters. Code: `eternia.combat.Guard`.

- A sword's guard is a bar of 100 under the crosshair, shown while it is in use. It does not depend on Stamina, armour or ranks, so a new player and a veteran guard equally long.
- A blow costs 15, plus 30 for each full health bar of damage it would have done, up to 45 more. An iron sword needs about 5 blows against 20 health; the strongest forged weapon needs 2. Weak, hurried clicks cost a seventh as much. A shot costs 8.
- **Axes, and any blow struck while falling, cost double.** They are the answer to somebody who only guards.
- At 0 the guard breaks: the fighter reels, cannot raise the sword for 2.5 seconds, and starts again at 50.
- It comes back at 30 a second, one second after the last blocked blow, and not while the sword is up.
- Shields have no bar. They keep vanilla's rules, including being knocked down by axes.

### Parry and riposte

- A parry costs no guard, gives 20 back, and grants Haste II for two seconds. It works with shields too.
- There are 30 ticks between parries. A well-timed raise sooner than that still blocks.
- The attacker **reels** for 1.25 seconds: slowed, and unable to strike or guard. They cannot be made to reel again for 2 seconds after that.
- The one who parried has that long for one **riposte**, half as strong again. It needs a half-charged swing or better.
- Bosses and monsters with 150 health or more do not reel, but a riposte still works on them.
- A parried arrow, snowball or other shot flies straight back at whoever fired it, and counts as yours. Thrown tridents just stop.

### Plunge

- Damage is the weapon's own, plus 8% for each block fallen, up to 12 blocks.
- Against a raised sword it breaks the guard instead of doing damage.
- It takes half of the fall away, and works once every 3 seconds.

### Friendly duels

- `/duel NAME`, within 24 blocks. The other player clicks **ACCEPT** within 30 seconds, then there is a 3-second count. Code: `eternia.combat.Duel`.
- Whoever would have died loses instead and stays alive with their items. Both get back at least the health they came with, and lose harmful effects.
- Heals and shields "for everyone near" leave out your opponent. Outside a duel the same goes for two players who both wounded each other within the last 10 seconds (`Duel.rivals`).
- Other players cannot hurt a duellist, and a duellist cannot hurt them. Every ability and item is allowed.
- Leaving the 48-block circle, logging off or `/duel giveup` loses. After 5 minutes it is a draw. Wins are counted. **For 10 seconds afterwards the two can't hurt each other**, so a last swing never really kills.
- It needs player fights to be allowed on the server. `/kill` and the void still kill.

### For other code

`Guard.listen((player, move) -> ...)` reports guard, parry, riposte, arrow_return, guard_break, plunge, ground, wall, dodge, heavy, interrupt, and for the one it happens to: broken, smashed, stopped, tired. `Swordplay.stance` also has PLUNGE, REEL, WIND and DASH, which everyone sees as poses. `Clash.fighting(player)` tells whether somebody fights another player.

### Stabbing the ground

- A blow that throws you 6.2 blocks moves you 1.3 with the blade in (measured in game).
- You can barely walk or jump while the blade is in.

### Sliding down a wall

- Any solid block within 0.35 blocks of you works, on any side.
- A long fall takes a moment to slow down. Fall damage counts only the speed you still have, so stabbing just before the ground does not save you, but a slide to the bottom does no damage.

### Both stabs

- The sword loses 1 durability for every half second it is dragged.
- They do nothing in water, while climbing, riding, gliding or flying, or while the sword is raised against arrows.

### Poses

- `eternia.vfx.SwordPose` holds one pose per move: where the hilt is and which way the blade points. The arms are aimed at the hilt, so hands and sword stay together whatever the animation underneath does. Change a pose by changing those numbers.
- `eternia.vfx.FreshPose` lays the same poses over Fresh Animations. It loads only when Entity Model Features is installed, and nothing from the pack is in this mod.
- `eternia.vfx.TwoHanded` holds the rest pose and swing of scythes, greatswords and spears, for the items in the tags `eternia:two_handed/scythes`, `/greatswords` and `/spears`. Add a weapon there only if its held model has the vanilla sword's grip and blade line, as those from `tools/dragon_weapons.py` do; the older Dragonkind models do not.
- The free hand leaves the blade alone while guarding if it holds an item.
- To see every pose from several sides, run the client on the smoke world with `-Deternia.swordshots=true`; `-Deternia.swordshots.sword=<item id>` picks the sword.
