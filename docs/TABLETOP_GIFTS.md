# Eternia | From the table to First Breath

Playtest branch. Keep a separate world for this build. A gift retains its identity across scenes. The body matters when the last charge goes. The life you remember matters when the first one goes. Any lineage can choose any background.

## Play the three stories

| Character | Memory | Try this at the table and in the game |
| --- | --- | --- |
| Zero | Relic Collector | In a ruin, reveal dropped relics with your first cast. Use Déjà Vu just before the guardian strikes. After 25 successful casts, Undo can recover the last hit within three seconds. It cannot restore a dead character or inventory. |
| Aion | Courier | Start with Escape. Use Quick Getaway to break pursuit. When the game master resolves the labyrinth soul trial, they grant Personal Space with `/campaign trial <player>`. Keep Quick Getaway, blink across clear space, repel nearby threats or crouch and pull a loose item. |
| Na’Var | Entertainer | Challenge a hit, conjure a springboard, or crouch to raise a repelling field. Test your own spring by stepping onto it. Damage or a close empty-hand slap snaps you out of a crisis. The creation vanishes on death. The consequences remain. |

During character creation an operator can use `/campaign trio` in the walkable White Room before sealing to see the three current gifts together. This bypasses Word filtering for testing and leaves the actual Word alone. A reroll resumes normal offers. In regular creation the provisional links are ECHO for Déjà Vu, PULL for Escape and SHAPE for BULLSHIT. These are gameplay filters pending canon review. Personal Space is an evolution in regular creation. A GM confirms the trial manually. No dungeon clear is inferred.

## Rules to playtest

- Use the Skills panel to bind the other starting moves. The starting gift on the first key counts toward First Breath. For the trio, the charge cost replaces ordinary fuel. Older packages still pay their fuel plus one charge at tiers 0–1, two at 2–3 or three at 4. Universal scrolls and innate actions remain independent.
- Use `/campaign` for charges and risk. Use `/campaign rest` on the ground. Stay still for 15 seconds to reduce risk by 1d4. At 60 seconds refill all four charges and clear risk. Movement, combat and successful skill casts interrupt rest.
- Roll after spending. On a d20, backlash occurs at or below 1, 3, 5, 8, 12 or 20 for risk 0–2, 3–4, 5–6, 7–8, 9 or 10. Subtract three risk after backlash. Most gifts cannot reach high risk in a single four-charge pool. These bands are reserved for additional stress and overuse. Ordinary package backlash is grouped by Word.
- Zero can arm `/campaign overclock` for five seconds. A successful underfunded move costs 1d6 health per missing charge, adds two extra instability and guarantees a malfunction. The prototype refuses potentially lethal costs. Aging and childhood use temporary penalties.
- `/campaign improvise` and `/campaign sleight` announce raw rolls to nearby players for the GM. Pairing Entertainer with Na’Var’s gift models his personal advantage and automatic failure. This leaves unrelated entertainers and unrelated illusionists alone. No vanilla inventory interactions are disabled.
- Reaction windows last three seconds. The reroll uses a 50% miss chance. The loop is a failed DC 13 mob save followed by a movement lock. Plot Armour absorbs 1d10 + 3 + mastery tier. For the spring, the prototype models belief with a 25% roll followed by a DC 15 save. Crisis lasts up to six seconds. Ordinary backlash alone cannot cause one.

## Scope and verification

The 196 previous packages retain their 589 authored skills. The shared economy, backlash and origin interactions change their play. Individual skill rewrites still need review against table canon. The trial, reaction windows, charges on legacy moves, ability-to-Word links, origin bonuses, dice modifiers, timing and distances are proposed conversions. No new racial history has been established.

Remaining work includes actual repeated actions, the full malfunction tables, dimensional sensing and pocket volume, broader tangible conjurations, freeform adjudication and visual transformations. The repelling field is a force effect. It does not place blocks. No automatic character or session import is included.

Run `python tools/validate_ability_packages.py` and `python tools/first_breath/check.py`. Compile TableRules.java and tools/TableRulesTest.java into the same output directory and run TableRulesTest with assertions enabled. Then run the Java 25 NeoForge build and check a client and dedicated server. Verify invalid casts preserve resources, a relog preserves charges, an ally can stop a crisis without damage, walls block blink, and the trial cannot grant Personal Space to another gift.
