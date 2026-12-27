# Combat mechanics

How fighting works for players, apart from abilities and items with their own pages. All numbers are provisional.

## Swordplay

Asked for by GOD (25 Dec 2026). Works with every item in the `minecraft:swords` tag, so swords from other mods count too. Code: `eternia.combat.Swordplay`.

| Move | How | What it does |
| --- | --- | --- |
| **Turn arrows aside** | Hold right-click | Arrows, tridents and thrown or spat projectiles from the front do nothing. |
| **Stab the ground** | Hold **C** | Slows you hard while you are knocked back, on the ground or thrown up to 1.3 blocks above it. |
| **Slide down a wall** | Hold **C** while falling beside a wall | The blade drags in the wall and slows the fall to about 3.5 blocks a second. |

The stab key can be changed under Controls > Eternia.

### Turning arrows aside

- The guard covers 60 degrees to each side of where you look. A shield covers 90.
- It costs the sword 1 durability per projectile, and you walk slowly while it is up, as with a shield.
- It stops frontal melee attacks as well as arrows and tridents. It does not stop magic, fireballs, explosions or piercing arrows. Those are still a shield's job.
- An off-hand item that has a use keeps right-click: a shield is raised, a torch is placed, food is eaten.
- Swords with a power on right-click keep it. Dragon greatswords guard with **sneak + right-click**. Sacred Relics that are swords guard with right-click, and their power stays on sneak + right-click.
- A successful block in the first six ticks after the guard is up grants Haste II for two seconds, with a 1.5-second cooldown. The list of guarded damage types is the damage type tag `eternia:sword_deflects`.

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
