# First playable Eternia test
Use a disposable fresh 26.3 world with only the newest candidate JAR and Java 25. Do not install multiple Eternia versions. Enable cheats for operator steps. This is not a production server release.

## New player
- Open creative inventory and search **Eternia** or navigate to its custom tab. Guidebook, coins, keys, ink, grimoire, scrolls, crystal tiers and tools should be visible.
- `/eternia guide` opens the step-by-step guide in the Codex. For the paper book, right-click the Eternia Guidebook (`/give @s eternia_artisans:handbook`). Turn pages by clicking the left/right half. The first eight pages cover progression. Existing twenty-two artisan pages follow.
- `/eternia status` shows the server-authoritative reserves. J opens character screen; click each tab, pick anatomy parts, check Stats. Check `/eternia character`, `/eternia allocation`, `/eternia resistances`, `/eternia stats` if clicking does not work.
- Natural physical points are trained in survival, not creative. The following operator-only test command grants 500 natural PP (ten ranks at the present prototype rank cost): `/eternia admin points @s 500`. Reopen J, select a body part, add ranks, Apply, exit and relog. Confirm the saved ranks and no refund.
- Test Monarch development ONLY in a disposable world: `/eternia systemus return` changes the whole world. Then `/eternia admin workers @s 500` grants 500 free workers if the Monarch attached; do not use for normal play.
- Inspect output with `/eternia admin inspect @s`. Test Tao with `/eternia admin tao @s 500 500`. These are playtest tools.
- `/give @s eternia_glory:god_coin 32`: right-click, wait until the coin reveals, compare chat and displayed face. Run `/glory flipstats` before and after. Fair results need not alternate, and an eight-head streak is possible.
- `/give @s eternia_dungeons:dungeon_key_common`: observe dormant art and awaken with right-click; verify theme art changes and second click consumes one key to open a portal.
- `/summon eternia:graybox_dragon` is **only a test renderer creature**, not a real Dragonkind NPC. `/summon eternia:rig_test` is a developer rig.

## Required review
At normal and high GUI scales: HUD legibility, no overlap with vanilla HUD, all page navigation, click input across every J tab, no lost packet state, creative search and tabs, allocation persistence and both coin faces. Record screenshots and exact build commit. If the screens still appear empty, capture `latest.log`, screenshot, GUI scale and exact JAR. Do not close #16 until a human can complete these steps.
