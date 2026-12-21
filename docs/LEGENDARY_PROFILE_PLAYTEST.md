# Legendary character playtest profiles

Authoritative historical Words are preserved from the recovered Eternia Word registry. The first-pass ability families and named expressions are **prototype mechanics, not a retcon or confirmed original move list**. In particular CREATE is canonically absolute/retroactive; the finite casts here are merely sandbox demonstrations of its power. Noxys can consume current energy, not erase Ego/spiritual identity. Ketsu incarnations are separate, Mahō's transfer of a Monarch is distinct from severing it, and Prometheus controls existing flames rather than generating fire.

## Operator-only test session

Run in a private test world as a player with the same server gamemaster permission required by Eternia's existing admin commands.

- `/eternia_profile list` — list historical avatars.
- **`/theone`** (or `/eternia_profile enter the_one`) — open The One's temporary master test session. Select `noxys`, `maho`, `origin_ketsu`, `jinrui`, `raphael` etc. to test a specific profile instead.
- `/eternia_profile skills` — list the current character's ability families, names and cast IDs.
- `/eternia_profile skills maho` — examine another profile **while The One is active**.
- `/eternia_profile cast <skill>` — use tab completion. Master access includes every currently registered normal ability, legendary skill and implemented Word expression (`word_<verb>_<zero-based-index>`). Casts skip *ordinary* resource costs and cooldowns, but the transfer operations still transfer actual sourced energy or vitality.
- `/eternia_profile cast legend_the_one_white_room_echo` — use the real White Room glyph and cosmic silhouette renderer, as a visual echo rather than a new dimension.
- `/eternia_profile create minecraft:diamond` — create one of any registered item, including mod items. Does not run arbitrary commands.
- `/eternia_profile keys` — generate one key of each of the five existing dungeon rarities. Not a physical universal key or a universal lock-bypass.
- `/eternia_profile prepare_resources confirm` — **optional persistent change**: unseal and set the player's real Tao to 5000/10000 so Mahō and Noxys transfer prototypes can be tested.
- `/eternia_profile break_connection confirm` — Origin Ketsu or The One only; explicitly use existing Monarch sever logic **on yourself**. This really removes the Monarch and its investments. Test on a disposable character.
- `/theone off` (or `/eternia_profile exit`) — exit test access. Logout/server stop also clear the session. Profile selection never replaces the saved Word, grants OP, or changes package ownership; effects of actual casts, generated items and confirmed resource/sever commands stay in the world.

No normal player can get these privileges through name, item possession, skill books, creative tab or character creation. Other game masters have the same authorized test commands. The profile skill selection is command-based for this first pass; a dedicated GUI and key-slot integration are the next engine task.

## Integration / launch-test checklist

1. Run `python tools/validate_legendary_profiles.py`.
2. Compile and launch with the current SpellFx renderer. Enter The One, cast the White Room Echo, test item creation and dungeon keys.
3. Select each historical avatar, use tab-completion and aim at a disposable creature. For native Tao transfers, use the explicit optional reserve setup in the test world. Test health conservation, current-Tao conservation, non-player-only native targeting, and actual existing fire control. No ability should delete the metaphysical soul.
4. Exit, reconnect, and verify a non-gamemaster cannot even invoke the command. Check that the normal saved Word and package have not been changed by selecting a profile.
5. Later: add server-authorized profile GUI/loadouts, a true universal dungeon-key item (if desired), Monarch transfer, conceptual Nth mechanics and the exact authored move lists. Keep historical Words out of the primordial roll pool.

The geometry uses the current original SpellFx renderer; colors, layer selection, timing, ranges and balance are provisional. No claim is made that these prototypes reproduce all original lore.
