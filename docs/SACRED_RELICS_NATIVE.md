# Sacred Relics — native first batch (19 Dec 2026)

First tangible port of the original project, stacked on #20 / the native forging work (#17, #18). Retains the old `eternia_relics` namespace and public-domain legendary names from the original 44-item registry. All visual interpretations, geometric models, icons and crafting trees here are original, not third-party designs. The numerical tuning and these art interpretations are provisional, not final lore approval.

| Registered item | Initial functioning native use |
|---|---|
| Balmung | Heavy greatblade, extended reach; +25% ordinary incoming melee damage against native Dragonkind entities when that module is installed. |
| Durandal | Reinforced blade; armor-dependent ordinary damage bonus capped at 20%, still subject to armor and defense. |
| Excalibur | Long blade, moderate extra reach and sweeping. |
| Fragarach | Fast dueling blade. |
| Harpe | Hook blade, stronger native sweeping attribute. |
| Gáe Bolg | Long spear, extended melee reach. |
| Engraving Core | Native forging ingredient; no active enchantment effect. |
| Relic Guard | Native forging component. |

Every weapon is a real damageable Netherite-material native melee item with original 3D model and original 32px inventory icon. Physical effects are entirely server-authoritative ordinary attack modifiers; no Tao, Mana, Stamina, Spirit, free generation, independent magic pool or guaranteed bypass. Two material components are crafted from the existing Orichalcum, Adamantite, Relic Hilt and echo shard; other weapons use Adamantite/Hihiirokane. Crafting progression intentionally uses real native items instead of externally modded ingredients. All eight items have a separate creative tab and recipe-book unlock using the corrected inventory_changed schema.

## Playtest
- Start a fresh matching 26.3 disposable client. Find Eternia • Sacred Relics creative tab. Inspect all eight icons/tooltips, equip each weapon, check third/first person, ground and item frame.
- Craft both components, then each weapon from native metallurgy. Confirm unlocks, ingredients consumed, durability and damage.
- Compare direct melee attacks with/without armor and weapon. When integrated with #22, compare Balmung against a Dragonkind creature (not commands or indirect projectile); ordinary enemies receive no Dragonkind bonus. Test Durandal bonus bounded and not bypassing other defenses. Confirm no damage event recursion. Test shield/armor/resistance interactions after native power ledger reconciliation.
- Stats/reach/damage, rarity, unlock cost and designs are provisional balancing choices.

## Remaining port scope (not a claim of readiness)
- The preceding legacy source has 44 items and no completed native 26.3 soulbinding system. Only six weapons + two new native ingredients are added here; no exact third-party fictional names, artifacts, graphics or abilities recreated. Remaining historical roles: sacred defensive gear/shields, ranged relics, magical staves/tomes, conceptual cuts/contracts/curses/counters, healing, soul/spiritual wounds, item inheritance and crafting tiers. Map those to original Eternia authorities/abilities and real costs via #12; preserve only approved capabilities.
- Soul binding/evolution, mastery, relic-specific engravings, source-based permissions and safe unique item recovery must share the same server ledger as Item Studio / native equipment, not reuse legacy EP milestones, free upgrades or experimental escrow. Claude owns core resource and item transaction design; Aristotle authors original forms and canon-compatible content. Do not add old 1.21.1 jar or required external mod.
- Dragonkind port is a separate branch, so Balmung's dragon-target condition is dormant until integration. No direct class-link dependency. #20 and #22 must first be integrated into one tested candidate.
