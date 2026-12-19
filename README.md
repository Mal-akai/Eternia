# Eternia V0.10 — standalone 26.3 port and V0.9 mechanics

Minecraft 26.3 · NeoForge 26.3.0.119 · Java 25. Install the same JAR on client and server. A fresh test world is recommended because V0.6's shared, refundable prototype allocation has been replaced. No Tensura dependency.

## What's new in V0.9

- Stable numeric and string Word identifiers loaded from packaged JSON, rather than a seven-member Java enum. 108 records: the recovered 41 historical named Words, 60 proposed ordinary verbs, seven legacy test identities. The latter alone are in the prototype random pool.
- 22 ability descriptors: seven elemental native expressions, seven structured Magika spells, two physical techniques and six disabled Nth authority records. Native eligibility is an explicit link, not a spelling or semantic-tag guess. Structured spells use their separate Mana and ambient-Magika logic.
- Word identity is now hidden from normal player status/anatomy/skill screens while latent; the affinity remains visible. The client receives an affinity code, not the actual hidden Word ID. In this seven-Word test pool a player can still infer identity from the one-to-one affinity mapping, so this is not final character-generation secrecy.
- Independent LATENT, TRUE_SOUL, ENLIGHTENED stage flags; permission-level-2 testing only. No actual True Soul/spirit morph, Word enlightenment, Crown, Nth-energy use or conceptual power was implemented. Existing native elemental expressions are not conceptual authority.
- The registry includes a future Monarch-policy field. Every current record defaults to STANDARD; special Words remain unassigned until the author defines the exceptions. V0.8 admin overrides still work and take precedence.
- Unknown saved keys are retained without silently rerolling a soul. Invalid/unknown ability links and invalid duplicate keys cause validation errors rather than silently granting mismatched powers.

### New admin commands (permission level 2)

| Command | Result |
|---|---|
| /eternia admin words | Catalog counts |
| /eternia admin wordinfo <WORD> | Owner, status, definition/review boundary, affinity, linked abilities |
| /eternia admin wordstage <player> latent | Hide Word again for testing |
| /eternia admin wordstage <player> true_soul | Test reveal/access stage; reopen J menu |
| /eternia admin wordstage <player> enlightened | Test higher flag, no conceptual power granted |

See Eternia_Word_Catalog.md for the human-readable authoring backlog. Registry data lives in the project under src/main/resources/eternia/registry/. Editing these packaged files requires a rebuild and matching client/server mod. Exact ownership uniqueness, new Word/affinity selection, actual Word authority, new effects, data-driven costs, and live datapack reload are not yet implemented. The seven legacy prototype identities may still duplicate. No character creation, races or ItemStudio has been added.

## The return of Systemus

Worlds start with Systemus dormant. This is persistent across restarts. On return, Monarchs attach automatically to ordinary souls, including existing online players and subsequent logins. No acceptance button or tutorial runs in this build; the eventual Word-first character creator is explicitly postponed.

- /eternia systemus return — activate Systemus globally and announce The One's answer.
- /eternia systemus shatter — destroy your Monarch only when the soul's authoritative rule is DESTROYABLE. Ordinary players cannot choose this rule.
- /eternia systemus sever <player> — operator-only test for loss of a Monarch. Destruction persists, prevents automatic reattachment, and is not a respec.

The full tower event, prayer, cinematic, Word reveal, character awakening, race selection, and actual White Room tutorial are not implemented. The V0.7 voluntary acceptance command and temporary briefing were removed. Use the return command at the appropriate point of the server story. It is not invoked automatically by a tower.

### Administrator core utilities (OP level 2)

All player targets are currently online players. Console operators may use these commands. The literal `confirm` is required for resets, rerolls, and Monarch policy changes.

| Command | Result |
|---|---|
| /eternia admin inspect <player> | Read core Word, test stage, affinity, aptitude, Systemus and Monarch status, Tao, Mana, Stamina, workers, PP, circuits. |
| /eternia admin tao <player> <maximum> <current> | Set current and maximum Tao separately for controlled testing; permits intentional over-saturation. |
| /eternia admin reset <player> progression confirm | Clear core cultivation, learned resistance/nullification, spell counters, cooldowns and progression; retain Word, aptitude and Monarch exception/destruction status. |
| /eternia admin reset <player> character confirm | Reset core identity and progression; force a different provisional Word and aptitude; clear test exception; apply forced attachment if active. |
| /eternia admin reroll <player> confirm | Alias of the core character reset. Future race/ability/background selection is not present yet. |
| /eternia admin monarch <player> blocked confirm | Simulate a Word that prevents attachment; removes any attached Monarch and its bound development. |
| /eternia admin monarch <player> destroyable confirm | Simulate a Word/ability that permits shattering. Player may then use /eternia systemus shatter. |
| /eternia admin monarch <player> standard confirm | Restore the default rule and clear destruction status; force attachment if Systemus is active. |

Exception rules are admin-only placeholders for the future Word/ability registry, not randomly assigned traits or player-created character choices. Both kinds of reset initialize Tao to the prototype 200, clear the core journal, invalidate unfinished core crafting/meditation/rune sessions, and refresh the physical modifiers and synced reserves. Previously made charged items/seals, vanilla inventory, XP-independent external progression (including Glory), achievements, worlds and temporary status effects are not deleted. Do not use a progression reset as a universal modpack/playerdata wipe.

## Energy accounting

All values are managed on the server. Tao capacity, spendable Tao, natural physical development, fused physical development, free worker population, invested circuit/skill ranks, Mana, and Stamina are distinct. Physical skills and body ranks use permanent PP earned through activity or Monarch fusion. Mana and Stamina are rechargeable, not progression currencies.

### Native Tao

- Starts without a Monarch, with no Mana or circuits. J opens the character menu. Physical ranks and native expression mastery can develop without Systemus.
- /eternia absorb, meditation gems, kills, food and sunlight continue to support Tao's existing cycle.
- /eternia temper: requires 300 maximum Tao, spends 10 current Tao, adds natural body development, 30s cooldown. This provides an independent native Tao body-development route.
- /eternia express: after 300 maximum Tao, manifest the innate affinity directly from Tao; uses the existing elemental prototype effect as an expression, not a spellbook. It costs roughly one-tenth as much numeric Tao as the equivalent spell costs Mana. Native Word authority/enlightenment is not implemented yet.
- Native casters cannot write runes or cast grimoires; existing externally sealed scrolls or equipped runes can still supply outside power.
- Maximum Tao still determines soul-derived health. Below the former 200 Tao baseline, this bonus is negative, so Monarch conversion also reduces spiritual/physical health as previously defined.

### Monarch route

- /eternia cultivate <Tao>: consume that amount of both maximum and current Tao, producing 10 free workers per Tao. Must leave at least one maximum Tao and have the required current balance. Mana is not created automatically in the same transaction.
- /eternia fuse <workers>: permanently transform free workers into fused Physical Points, one per worker. Free workers cease contributing to personal Mana capacity when bound or fused.
- Monarchs also metabolize one Tao periodically while maximum Tao exceeds a provisional safety floor of 50.
- Existing free workers refine 1 current Tao into up to 10 Mana every 3–8 seconds when personal Mana is below its capacity. Only current Tao is used for this operational recharge. A new worker is not created by mana recharge.
- Mana maximum equals free worker population. A player who binds all their workers must cultivate more to have castable Mana.
- Circuit development: 50 workers permanently establish each five-circuit block (200 circuits remain the anatomical maximum). Magical skill ranks also cost 50 workers. These are provisional playtest costs, not canon conversion ratios.
- Magical affinity is an efficiency preference, not a spell prohibition: ordinary spells may use any of the seven existing formula affinities. Casts outside the native affinity require personal Mana plus ambient Magikas equal to approximately 25% of the spell cost. The ambient pool is separate from Tao, starts at 160 per 4×4 chunk area when Systemus returns, and regenerates one per ten seconds. Depleted ambient Magikas prevent off-affinity spells. Innate-affinity casting can still use personal Mana.
- Magic ink now costs Mana. Rune inscription and seals are Monarch-gated. Elemental brands and scrolls can use foreign affinity through ambient supplementation. A charged scroll holds its creator's paid energy; recipients do not get free native affinity or re-usable fuel. Pre-V0.7 sealed items still validate under their existing rules.

## Aptitude and workouts

Persistent UUID-derived aptitude is assigned once in this prototype. Future race/Word/character creation will replace that provisional selection.

| Aptitude | PP per qualifying interval | Manual conversion / 15s | Passive Monarch conversion | Personal Mana refinement |
|---|---:|---:|---:|---:|
| Physical | 3 | 5 Tao | 1 Tao/60s | up to 10 Mana/8s |
| Balanced | 2 | 10 Tao | 1 Tao/30s | up to 10 Mana/5s |
| Magika | 1 | 20 Tao | 1 Tao/15s | up to 10 Mana/3s |

Genuine sprint movement (grounded, not mounted), melee damage, or breaking blocks of sufficient hardness can credit training at most once per five seconds. They consume stamina. Training points are not taken from the current Tao reserve unless you choose native body tempering. Ordinary melee and mining remain possible without stamina but no points are earned for exhausted attacks/actions. A separate exercise minigame, strength-specific training, movement prediction tuning and anti-farm audit remain future work.

Stamina maximum = base 40 + natural PP + fused PP (prototype safety cap 100,000). It recovers three per second when resting for two seconds and not starving. Both routes show Tao, Mana and Stamina on the replaced XP bar. Native Mana is zero because Native Tao does not require a Mana pool.

## Permanent progression

J opens Anatomy, Skill tree, Resistances and Stats. 50 PP purchase one physical rank or Stride rank, native expression mastery likewise costs natural development. 50 free workers purchase each five-circuit block or magical skill rank. Independent natural and fused ledgers retain the source of each committed rank. Apply commits all eligible draft increases atomically. Minus buttons and Clear draft can undo uncommitted choices only: no committed rank refund, no reallocation, and no forged network packet can decrease the saved ranks through this GUI.

When the Monarch leaves, all its worker population, Mana, circuits, fused PP, fused-derived stats and magical skill ranks are lost. Natural PP, natural ranks and native expression mastery are retained. Burned maximum Tao is not refunded. Existing resistance progression remains intact. V0.6 migration keeps old physical ranks and Stride as legacy natural development, clears old hypothetical circuit/spell ranks because they never had a worker cost; no fake worker population is granted. Use a new world for a clean balance test.

## First Force technique

- Commit Body rank I in the skill tree.
- /eternia stride: speed technique, now spends stamina rather than Tao.
- /eternia technique impact: arms Impact for ten seconds, provided at least 15 stamina is available. Next eligible direct melee attack receives +2 + 2×Body rank damage before standard armor/resistance; weapon damage, enchantments and externally charged brands continue to stack normally. If used to mine a pickaxe/axe-tagged structural block, it temporarily boosts mining speed by 40% and spends the 15 stamina when a qualifying break succeeds. It does not bypass block protection or break a whole structure.
- Force bonus is currently integrated into the ordinary melee damage pipeline; separate Force damage types, many more styles, animation, combo chains and dedicated training UI are future work.

## Playtest checklist

1. Fresh world starts with no Monarch. Verify native cannot inscribe or cast a grimoire; can still use a valid charged scroll.
2. Use native training to earn PP, allocate movement, commit, verify that rank decreases and overspending packets are rejected. Check stamina drains and recovers. Check physical aptitude in /eternia status.
3. Before return, use admin monarch blocked confirm on a test player; use destroyable confirm on a second test player. Invoke return as an operator or server console. Ordinary and destroyable souls attach automatically; blocked remains native. Check new logins and relogs. A standard player cannot shatter; a destroyable one can. Destroyed souls remain native after relog. No character creation or tutorial screen should open.
4. Check /eternia status before and after converting (within your aptitude's limit). Example: Tao 200/200 → 190/190, 100 workers, if balanced aptitude and no passive tick intervenes. Mana starts empty, then replenishes using current Tao only.
5. Fuse workers, allocate body ranks or independently purchase circuits. Check free workers shrink, mana cap shrinks; no duplicate charges. Test own/foreign affinity, ambient depletion, externally sealed scroll.
6. Test Impact with weapon and on a suitable structural block, then ordinary attacks. Test severance after natural and fused rank investment. Lost workers/fusion must not be restored on relog. Run progression reset and reroll; ensure confirmation and permissions are enforced, Word preserved only for progression reset, and seals/inventory unaffected.
7. Repeat rune-writing, crystal meditation, resistances, dungeons, artisans and Glory smoke tests.

See the V0.10 guide for the new build and validation notes.
