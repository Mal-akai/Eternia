# Dust jackals

Requested by GOD/Noxys, 30 Dec 2026: *"really annoying and tough ... very sneaky and steal items and laugh when they steal things or kill you i want people to hate those things"*, with flashy abilities and a warning howl. Code: `eternia.creature.DustJackal`. Launch test: `JackalTest` (`JACKAL_ONLY=1 ./gradlew runServer -Psmoke`).

They live in deserts and badlands in packs of two or three, and guard crypts and the Ossuary dungeon.

| What it does | Rules |
| --- | --- |
| **Warning howl** | The first jackal to notice a player stops and howls for 3 seconds, heard 64 blocks away. The pack gathers, and nobody attacks until it ends. Once per player every 90 seconds. |
| **Dust cloak** | While stalking, it is a rolling cloud of dust with two glowing eyes (`DustVeil`). Looking straight at it within 9 blocks, or hitting it, uncovers it. |
| **Pounce** | It goes round the player and pounces from behind, or straight in when it has been watched for 6 seconds. |
| **Theft** | A pounce that lands, or a bite in the back, takes one item from the bag: up to 16 of a stack. Gear, enchanted and rare things tempt it most, blocks least. A pack robs a player once every 10 seconds at most. |
| **Mirage** | The thief splits into three. The two false ones hold the same item, vanish at one blow or after 10 seconds, and drop nothing. **Only the real one drips gold sparks.** |
| **Laugh** | At the theft, every few seconds while it runs, and over the body when the player dies: then every jackal within 24 blocks joins in. |
| **Mirage step** | Half of the blows aimed at it hit only sand, and it stands behind the attacker. Once every 5 seconds, and never while it howls or laughs. |
| **Taking turns** | The whole pack bites one player at most once a second. |
| **Sand whirlwind** | A small whirlwind rises three blocks from the player and rolls at them: 3 damage, thrown up, blind for 2.5 seconds. It needs a second to form. |

**What saves your things:** a shield or a raised guard stops the bite and the theft. What you hold, wear or have [soulbound](SOULBINDING.md) is never taken, nor a shulker box or bundle with something in it. Nothing is stolen in a safe zone.

**A stolen item is never lost.** Whoever kills the thief gets it (it does not despawn on the ground). A thief does not despawn and is saved with the world. If it disappears without dying (peaceful difficulty, a collapsed dungeon), the item returns to its owner, or falls to the ground if they are not there.

| | Before | Now |
| --- | --- | --- |
| Health | 19 | 40 |
| Damage | 4 | 5 (pounce 6.75) |
| Armor | 2 | 4 |
| Pack | 1 or 2 | 2 or 3 |

*Provisional:* every number here. The howl is made by `tools/generate_jackal_howl.py`; the laugh is Minecraft's own witch laugh, much higher. The howl and laugh moves are in `tools/creatures_wilds.py`.
