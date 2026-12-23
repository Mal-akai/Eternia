# Claude handoff: legacy mod inventory and native replacement references

_Archived from GitHub issue #10 on 23 Dec 2026 (GitHub cleanup requested by GOD/Noxys). The discussion is preserved here as reference; open work from it is tracked in the master backlog (#1)._

# Legacy mod reference inventory for Claude — Eternia consolidation

Noxys requested the full list of **relevant legacy references**, especially Tensura, TR: Nightmare, Ascension, Curios and Item Studio. This complements #12 rather than replacing the mechanic migration crosswalk. **These are reference systems, NOT an installation/dependency list.** Target remains one standalone Eternia JAR on the current 26.3 baseline. Minecraft 1.21.1-era JARs are not assumed compatible.

Evidence: the saved old server's `modlist.txt` (3 Dec 2026; 308 mods), later uploaded JAR filenames in the Mc Eternia archive, and the original Eternia legacy handoff/source pack. Listed filenames below are from the dated manifest unless explicitly marked later. Presence establishes historical use/inventory, not that every feature was enabled or that all versions remain installed. Where an exact use is unknown, "audit" means inspect the actual historical reference/authorized Eternia source before deciding; it does not declare a mechanic canon.

Treat each row as an audit of useful **function**, not permission to copy another mod's code, art, characters, named abilities, exact UI or progression. Use original Eternia implementations, previously created Eternia sources, and properly authorized materials. Noxys is the final lore authority, Claude leads coding/integration, Aristotle handles canon/content/art. Priorities below are suggested ordering, not newly approved scope.

## Historical reference inventory

### P0 — Core legacy RPG and Tensura ecosystem (audit these first)

| Reference mod | Exact historical JAR | Why review it |
|---|---|---|
| Tensura: Reincarnated (`tensura`) | `tensura-neoforge-2.0.1.5.jar` | The base placeholder for race, soul/EP, skills, battlewill, resistances, evolution, spiritual damage and progression. #12 defines native equivalents. |
| TR: Nightmare (`trnightmare`) | `trnightmare-1.0.6.6-neoforge-1.21.1.jar` | Major old ability, transformation, weapon and boss content reference; select capability families for original Word/ability/technique design. |
| TensuraMoreSkills (`tensuramoreskills`) | `tensuramoreskills-0.0.5.2.jar` | Additional skill/ability families and evolution references. |
| Tensura: Origins (`trorigins`) | `trorigins-neoforge-2.0.5.jar` | Race/origin selection and innate capability reference. |
| Ascension (`ascension`) | `ascension-3.1.0.jar` | Audit the actual progression, stat, transformation and GUI functions used by the old server; no automatic equation with Eternia's canon Ascension. |
| Ascension Core (`ascensioncore`) | `ascensioncore-1.0.0.jar` | Technical companion to Ascension; inventory hooks, not a new gameplay dependency. |
| The Roads More Travelled (`trmt`) | `trmt-0.5.1-1.21.1-neoforge.jar` | The Roads More Travelled; audit the actual additions and map relevant player progression/content. |
| Tensura: Mysticism (`mysticism`) | `mysticism-neoforge-2.2.1.jar` | Tensura: Mysticism; audit magical and innate power families. |
| Blensura (`blensura`) | `blensura-0.4.5.jar` | Additional Tensura-era content; inspect actual registry before making claims. |
| Tensura: Barriers (`tensurabarriers`) | `tensurabarriers-neoforge-4.0.0.jar` | Barrier/protection field behavior and counters. |
| Tensura Enigmatic (`tensuraenigmatic`) | `tensuraenigmatic-1.0.1.jar` | Artifact/equipment and Tensura integration; audit actual mechanics. |
| TensuraMoreUtils (`tensuramoreutils`) | `tensuramoreutils-1.8.jar` | Quality-of-life/admin/skill utilities; determine which functions our systems need. |
| TensuraUniqueMonsters (`tr_unique_monsters`) | `tensurauniquemonsters-neoforge-1.0.2.jar` | Special creature/encounter behavior. |
| TenSura: Not Enough Bosses (`tensura_neb`) | `tensura_neb-neoforge-2.0.0.3.jar` | Additional bosses and encounter mechanics. |
| Nightmare Utils (`nightmareutils`) | `nightmareutils-0.1.0.jar` | Nightmare utility hooks, especially where our patches used them. |
| Tensura Guild (`tensura_guild`) | `tensura_guild-1.0.1.2.jar` | Guild and progression/mission features. |
| Tensura MineColonies Integration (`tensura_minecolonies`) | `tensura_minecolonies-0.2.4.jar` | Old civilization/NPC integration; replace with native compatibility-free contracts where needed. |
| TenSura Compat: Iron's Spells 'n Spellbooks (`tensura_iron_spells`) | `tensura_iron_spells-neoforge-2.0.0.0.jar` | Legacy spell-system bridge; replace with one native energy ledger. |
| Tensura Compat: FancyMenu (`tensura_fancymenu`) | `tensura_fancymenu-neoforge-1.21.1-0.1.1-beta.jar` | Old UI compatibility; not a gameplay requirement. |
| ManasCore (`manascore`) | `manascore-neoforge-4.0.0.2.jar` | Legacy support library for RPG systems; locate hooks, do not build against it. |

### P1 — Item authoring, equipment, attributes and combat

| Reference mod | Exact historical JAR | Why review it |
|---|---|---|
| Item Studio (`itemstudio`) | `itemstudio-1.2.3-security-patch.jar` | Admin item editor: names/lore/components, custom models, effects/triggers, attributes, equipment and soulbinding. Native permissioned Item Studio-style tool, not a copied UI. |
| Curios API (`curios`) | `curios-neoforge-9.5.1+1.21.1.jar` | Accessory/equipment slots; wings, relics, rings/amulets and passive effects. Native slots + persistent inventory, optional future compatibility. |
| Apotheosis (`apotheosis`) | `Apotheosis-1.21.1-8.9.0.jar` | Loot/rarity, affix, socket and boss-reward ideas; retain only approved mechanics. |
| Apothic Attributes (`apothic_attributes`) | `ApothicAttributes-1.21.1-2.11.0.jar` | Combat and equipment modifier vocabulary. |
| Apothic Combat (`apothiccombat`) | `apothiccombat-1.2.1.jar` | Combat compatibility audit. |
| Apothic Enchanting (`apothic_enchanting`) | `ApothicEnchanting-1.21.1-1.6.4.jar` | Historical enchants; Eternia runes are the replacement. |
| Apothic Spawners (`apothic_spawners`) | `ApothicSpawners-1.21.1-1.4.0.jar` | Spawner/loot balancing reference; not a native requirement. |
| AttributeFix (`attributefix`) | `attributefix-neoforge-1.21.1-21.1.3.jar` | Was used to work around stat caps; implement native scaling carefully. |
| Better Combat (`bettercombat`) | `bettercombat-neoforge-2.4.0+1.21.1.jar` | Weapon reach, timings, swinging/combos; original native Force techniques and animation. |
| Better Weaponry (`better_weaponry`) | `better_weaponry-1.1.3-neoforge-1.21.1.jar` | Weapon category and equipment reference; original equipment designs. |
| EnigmaticLegacy+ (`enigmaticlegacyplus`) | `enigmaticlegacyplus-1.21.1-1.1.2.jar` | Relics/accessories/passives; audit reference only. |
| Enigmatic Arcana (`enigmatic_arcana`) | `enigmatic_arcana-1.1.1.jar` | Additional artifact/magic reference; audit reference only. |
| CosmeticArmorReworked (`cosmeticarmorreworked`) | `cosmeticarmorreworked-1.21.1-v1-neoforge.jar` | Separate display appearance from fighting equipment. |
| CosmeticArmours (`cosmeticarmoursmod`) | `CosmeticArmours - 1.5.3.1 - 1.21.1 - NeoForge.jar` | Cosmetic equipment reference, not stat source. |
| Let's Forge BRONZE AND IRON (`lets_forge_bronze_and_iron`) | `[NeoForge]Lets_Forge_BronzeAndIron_[1_21_1]_4_3.jar` | Metal progression/crafting reference; our own metallurgy wins. |
| Corpse (`corpse`) | `corpse-neoforge-1.21.1-1.1.21.jar` | Death recovery history; current keep-inventory and Tao-loss rules prevail. |
| Corpse Curios Compatibility (`corpsecurioscompat`) | `corpsecurioscompat-1.21.1-NeoForge-3.1.3.jar` | Equipment preservation edge cases. |
| Item Banning (`itemblacklist`) | `itemblacklist-1.21.1-1.1.4.jar` | Operator content restrictions; replace with explicit authorized policy. |

### P1 — Magic, spells, martial/skill content and training

| Reference mod | Exact historical JAR | Why review it |
|---|---|---|
| Iron's Spells 'n Spellbooks (`irons_spellbooks`) | `irons_spellbooks-1.21.1-3.16.3.jar` | Major spell casting, spellbooks, scrolls and elemental effect reference. Magika circuits/runic formulas replace imported magic schools and mana. |
| Iron's Spells 'n Spellbooks: Chronomancy (`chronomancy`) | `chronomancy-1.0.4.jar` | Time-based cast patterns to review; no automatic time authority. |
| GameTechBC's Spellbooks (`gametechbcs_spellbooks`) | `gametechbcs_spellbooks-3.0.0-1.21.1.jar` | Audit spell/ritual families. |
| GTBC's Geomancy Plus (`gtbcs_geomancy_plus`) | `gtbcs_geomancy_plus-1.1.0-1.21.1.jar` | Earth/terrain spell reference. |
| GTBC's SpellLib (`gtbcs_spell_lib`) | `gtbcs_spell_lib-2.2.0-1.21.1.jar` | Old technical spell support, not gameplay dependency. |
| Monsters & Spellbooks (`monsterspellbooks`) | `monsterspellbooks-0.0.16.3.jar` | Creature spell effects and combat reference. |
| Twilight Spellbooks (`twilight_spellbooks`) | `twilight_spellbooks-1.2.0.jar` | Spell book/progression reference. |
| Wind's Spellbooks : Iron's Spells 'n Spellbooks Addon (`wind_spellbooks`) | `wind_spellbooks-1.0.5.jar` | Wind spell families. |
| Specs: Iron's Spells 'n Spellbooks Addon (`specs_irons_spellbooks`) | `specs_irons_spellbooks-1.6.10-neoforge-1.21.1.jar` | Additional spells/effects; audit. |
| Somake (`somakespells`) | `somakespells-1.0.9-fix.jar` | Additional spell families; audit. |
| Spell Atlas (`spell_atlas`) | `spell_atlas-1.88.0.jar` | Spell organization/discovery reference. |
| Spells Gone Wrong (`spells_gone_wrong`) | `spells_gone_wrong-1.21.1-2.0.1.jar` | Spell failure reference, if appropriate to approved rules. |
| Backported Spellbooks (`backportedspellbooks`) | `backportedspellbooks-0.1.2.jar` | Historical spell content; audit. |
| Ace's Spell Utils (`aces_spell_utils`) | `aces_spell_utils-1.2.7.4-1.21.1.jar` | Old helper library; do not require. |
| Spell Actionbar (`spell_actionbar`) | `spell_actionbar-1.1.7-neoforge-1.21.1.jar` | Ability feedback/cast state UX. |
| Iron's Apothic (`irons_apothic`) | `irons_apothic-2.2.7.jar` | Old affix/spell intersection; keep one native stat source. |
| Mortal Cultivation (`mortal_cultivation`) | `mortal_cultivation-1.0.6.2.jar` | Cultivation/training reference; must not override Tao/Monarch law. |
| Ako's Evil Skill Tree (`akosevilskilltree`) | `akosevilskilltree-0.4.0.0.jar` | Skill progression reference; do not import external tree/canon. |
| Malum (`malum`) | `malum-1.21.1-1.8.2.jar` | Ritual/artifact/magic themes; original Eternia cosmology and art only. |
| Cosmic Entropy (`cosmicentropy`) | `cosmicentropy-neoforge-1.21.1-0.0.4.jar` | Audit actual content before deciding what applies. |
| CrystalChronicles (`crystal_chronicles`) | `crystal_chronicles-0.1.4-alpha.jar` | Audit old crystal-related content; Eternia Artisans rules take precedence. |

### P1/P2 — Dragons, creatures, bosses, realms and world-building

| Reference mod | Exact historical JAR | Why review it |
|---|---|---|
| Ice And Fire Community Edition (`iceandfire`) | `iceandfire-2.1.4.jar` | Dragon ecology, flight, nests, breath/loot, hunting and large creature encounters. Eternia Dragonkind supersedes external species/stat system. |
| Book of Dragons (`bookofdragons`) | `bookofdragons-1.4.1-1.21.1.jar` | Creature-specific behavior inspiration; original dragon designs and species. |
| iceandfirexbettercombat (`iceandfirexbettercombat`) | `iceandfirexbettercombat-1.21.1.jar` | Legacy combat interop. |
| L_Ender's Cataclysm 1.21.1 (`cataclysm`) | `L_Ender's Cataclysm 1.21.1-3.33.jar` | Boss encounter phases, readable telegraphs, loot and dungeon encounter reference. |
| Cataclysm & BetterCombat - Compatibility (`cataclysm_compat`) | `cataclysm_compat_1.21.1-1.0.2.jar` | Legacy boss combat bridge. |
| cataclysmspells_compat (`cataclysmspells_compat`) | `cataclysmspells_compat.jar` | Legacy boss spell bridge. |
| Mowzie's Mobs (`mowziesmobs`) | `mowziesmobs-1.21.1-1.8.2.jar` | Distinct creature AI/attack telegraphs. |
| DarkDoppelganger (`darkdoppelganger`) | `darkdoppelganger-4.1.0-1.21.1.jar` | Audit encounter/challenge behavior. |
| Mechanical Dragon (`mechadragon`) | `mechadragon-1.0.1.jar` | Audit creature/mechanical dragon role; not approved species. |
| The Twilight Forest (`twilightforest`) | `twilightforest-1.21.1-4.8.3345-universal.jar` | Realm and exploration/structured boss progression reference, not Eternia geography. |
| FAUNA Engine (`faunaengine`) | `faunaengine-1.1-1.21.1-neoforge.jar` | Wildlife behavior and ecosystem reference. |
| Naturalist (`naturalist`) | `naturalist-2.0.5-neoforge-1.21.1.jar` | Wildlife/ecology reference. |
| Animal Weights (`animalweights`) | `animalweights-1.21.1-NeoForge-1.2.3.jar` | Creature size/variation and physical weight reference. |
| Easy Mob Spawn Control (`easy_mob_spawn_control`) | `easy_mob_spawn_control-1.7.4.jar` | Spawn policy and realm/biome constraints. |
| SmartBrainLib (`smartbrainlib`) | `SmartBrainLib-neoforge-1.21.1-1.16.11.jar` | Historical AI library; inspect prior AI patterns only. |
| Serene Seasons (`sereneseasons`) | `SereneSeasons-neoforge-1.21.1-10.1.0.3.jar` | Calendar/seasons reference; no external dependency. |
| TerraBlender (`terrablender`) | `TerraBlender-neoforge-1.21.1-4.1.0.8.jar` | Historical worldgen helper; native worldgen should own realm/biome logic. |

### P2 — Civilization, NPCs, factions, economy, quests and world content

| Reference mod | Exact historical JAR | Why review it |
|---|---|---|
| CNPCPlus (`cnpcplus`) | `cnpcplus-4.1.0-1.21.1Neo-everwilds-startupfix.jar` | Create configurable NPCs, teachers, dialogue, vendors, quests, training and patrols. |
| Custom NPCs (`customnpcs`) | `CustomNPCs-Unofficial-NeoForge-1.21.1.20251230.jar` | Old NPC builder/editor reference; coordinate with original Avalon/Garran work. |
| CNPC BetterCombat (`cnpccombat`) | `CNPC-BetterCombat-V1.5.0-1.21.1NeoForge.jar` | NPC combat integration reference. |
| CNPC饰品栏 (`cnpccurios`) | `CNPC-Curios-API-1.21.1NeoForge-V1.4.0.jar` | NPC equipment slot integration. |
| CNPC-Gecko-Addon (`cnpcgeckoaddon`) | `CNPC-Gecko-Addon-CE-1.21.1-NeoForge-V1.1.2.jar` | NPC animation integration. |
| Npc_Enhance (`npcenhance`) | `npcenhance-1.0.0.jar` | Audit NPC functionality actually used. |
| NPC Pathfinding Legacy (`npcpathfindinglegacy`) | `npcpathfindinglegacy-2.0.0.jar` | Historical navigation implementation. |
| MineColonies (`minecolonies`) | `minecolonies-1.1.1403-1.21.1.jar` | Player-built civilizations, occupations, settlement growth; native server history and progression. |
| Colonies at War (`colonies_at_war`) | `colonies_at_war-0.2.2.jar` | Faction warfare reference. |
| ColonyRank (`colonyrank`) | `ColonyRank-1.21.1-2.0.1.jar` | Settlement progression reference. |
| Bountiful (`bountiful`) | `bountiful-neoforge-8.0.0-beta.2.jar` | Bounty board, contracts, rewards; see Eternia_Bounties_V1.0. |
| FTB Quests (`ftbquests`) | `ftb-quests-neoforge-2101.1.36.jar` | Tutorial/quests/objective progress reference. |
| FTB Teams (`ftbteams`) | `ftb-teams-neoforge-2101.1.11.jar` | Team/party/group state. |
| Lightman's Currency (`lightmanscurrency`) | `lightmanscurrency-1.21-2.3.0.6.jar` | Trading/economy/currency functionality reference. |
| Lightmans Currency Bounties (`lightmans_currency_bounties`) | `Lightmans-Currency-Bounties-universal.jar` | Bounty payout compatibility reference. |
| Ycurrenci (`ycurrenci`) | `ycurrenci-2.1.0-neoforge-1.21.1.jar` | Currency reference, review only. |
| Waystones (`waystones`) | `waystones-neoforge-1.21.1-21.1.46.jar` | Travel/waypoint convenience; review canon restrictions. |
| Spawnstones (`spawnstones`) | `spawnstones-neoforge-1.21.1-1.0.1.jar` | Respawn/travel reference; canon death/reincarnation overrides. |
| Sophisticated Backpacks (`sophisticatedbackpacks`) | `sophisticatedbackpacks-1.21.1-3.26.22.2257.jar` | Storage functionality; not a required feature port. |
| Tom's Simple Storage Mod (`toms_storage`) | `toms_storage-1.21-2.4.2.jar` | Inventory/logistics reference; not required. |
| Create (`create`) | `create-1.21.1-6.0.10-everwilds-soundfix.jar` | Industry and automation reference; not a wholesale port requirement. |
| Create: Gunsmithing (`cgs`) | `create-gunsmithing-1.21.1-1.4.9.jar` | Gunsmithing; historical early-game damage patch, review native weapon classes if needed. |
| NukaTeam's Gun Lib (`ntgl`) | `ntgl-1.21.1-3.2.0.jar` | Old gun library; not a required dependency. |
| Create Big Cannons (`createbigcannons`) | `createbigcannons-5.11.7+mc.1.21.1.jar` | Historical siege weapon reference; optional future feature. |
| Sable (`sable`) | `sable-neoforge-1.21.1-2.0.6.jar` | Historical moving structure/physics framework; optional later integration. |

### P2 — Player-facing presentation / animation / controls

| Reference mod | Exact historical JAR | Why review it |
|---|---|---|
| DAP Ur Homie! (`coopmoves`) | `dap-ur-homie-1.21.1-neoforge-3.1.1.jar` | Social co-op interactions; our DapYourBrothers is the native source to migrate. |
| GeckoLib 4 (`geckolib`) | `geckolib-neoforge-1.21.1-4.9.3.jar` | Historical bone/animation model framework; native renderer contract instead. |
| AzureLib (`azurelib`) | `azurelib-neo-1.21.1-3.1.22.jar` | Alternative previous animation library; no requirement. |
| Player Animator (`playeranimator`) | `player-animation-lib-forge-2.0.4+1.21.1.jar` | Player attack/movement animation reference. |
| Player Animation Library (`player_animation_library`) | `PlayerAnimationLibNeoforge-1.1.6+mc.1.21.1.jar` | Player animation infrastructure reference. |
| Caelus API (`caelus`) | `caelus-neoforge-7.0.1+1.21.1.jar` | Flight/equipment hooks; native wings must work alone. |
| FancyMenu (`fancymenu`) | `fancymenu_neoforge_3.10.0_MC_1.21.1.jar` | Historical custom main menu/intro; native White Room and original UI. |
| Ares HUD (`ares_hud`) | `ares_hud-2.1.0-neoforge-1.21.1.jar` | HUD reference only; original Tao/Mana/Stamina interface. |
| Patchouli (`patchouli`) | `Patchouli-1.21.1-93-NEOFORGE.jar` | Guidebook behavior reference; native guidebook. |
| Just Enough Items (`jei`) | `jei-1.21.1-neoforge-19.64.0.455.jar` | Recipe discovery/search convenience; native creative tab and recipes first, optional compatibility later. |
| Screw it, Too Many Keybinds (`keywheel`) | `keywheel-neoforge-1.1.9-1.21.1-java21.jar` | Organizing overloaded controls; native key wheel/bindings. |
| Controlling (`controlling`) | `Controlling-neoforge-1.21.1-19.0.5.jar` | Search/conflict feedback for keybinds. |
| Fancy Tab Sections (`fancytabsections`) | `fancytabsections-6.2.1-NEOFORGE-1.21.1.jar` | Creative tab organization. |
| Entity Model Features (`entity_model_features`) | `entity_model_features-3.3.12-1.21-neoforge.jar` | Historical model/resource-pack integration; not required. |
| Entity Texture Features (`entity_texture_features`) | `entity_texture_features-7.2.6-1.21-neoforge.jar` | Historical texture variation support; not required. |

## Later/reference files known in Noxys's archive

These supplement the 3 Dec manifest; do not assume all were simultaneously installed. Duplicate copy suffixes are omitted where an unsuffixed filename exists.

- `IceAndFireCE-2.2.2-1.21.1-neoforge.jar`, `curios-neoforge-9.6.1-1.21.1.jar`, `geckolib-neoforge-1.21.1-4.9.6.jar`, `better_weaponry-3.1.2-1.21.1-neoforge.jar`, `corpse-neoforge-1.21.1-1.1.22.jar`, `corpsecurioscompat-1.21.1-NeoForge-4.2.1.jar`, `chronomancy-1.0.7.1.jar`, `easy_mob_spawn_control-1.7.8.jar`, `soulbinding-1.0.3-mc1.21.1-neoforge-21.1.268.jar`, `dap-unlimited-0.1.5.jar`, `starcatcher-4.3-NEOFORGE-1.21.1.jar` (profession/minigame reference), `cnpcplus-4.2.0hotfix-1.21.1Neo.jar`.
- Other saved reference/evaluation candidates, **not confirmed live-pack dependencies**: `bookofdragons-1.4.2-1.20.1.jar`, `saintsdragons-0.9.88+fabric-1.20.1.jar`, `witheredragon-1.3.5CE.jar`, `Icarus-Fabric-4.8.1.jar`, `awakened-1.26.1-1.21.11.jar`, `CinematicInteraction-Fabric-1.21.11-0.18.3.jar`, `ec_ad-neoforge-1.21.1-1.0.8.jar` (exact role not established). Review only if relevant; incompatible loader/game versions are not port targets.
- Historical skill audit: `Eternia_Skill_Evolution_Encyclopedia.md` and `Eternia_Skill_Evolution_Evidence.txt` in Noxys's saved files. These describe old game behavior, not Eternia canonical abilities. Use capability categories and design original native powers; don't reproduce external skill trees.
- Historical full source inventory: `modlist.txt` in saved Mc Eternia files. Ask Noxys for the particular reference file if needed; GitHub does not contain these third-party JARs.

## Original Eternia work to carry forward (highest-value implementation sources)

Start with the existing GitHub project and the previously supplied `Eternia_Claude_Legacy_References.zip`, not the old external JARs. The bundle includes historical source/data for:
- Dragonkind 0.55 + wing equipment and native atlas/animation work.
- Sacred Relics 3.0, Noble Phantasms historical source, Divine Forging, Metallurgy and Relic recipes (original designs/mechanics only; replace third-party artwork/identities).
- Artisans 0.9 crystal mining, cutting, meditation and deposits.
- DapYourBrothers 2.2 social interactions and animation.
- Genesis 0.4.0/0.4.1, Primal, ApexPredators; primordial world/creature and biome systems.
- Eternia Spells 0.3.0, Menu, Deep Storage; original interface/effect and inventory work.
- Avalon, Garran NPCs, Bounties, Dragon Heart, Create Guns historical balance, Vault cooldowns, Chaos gamerules/no villages/immersion datapacks.
Other historical custom modules in the dated manifest / uploaded archive include Eternia Reality Engine (formerly Great Sage), Conflict, Glory, Dungeons, Everwilds High Realm, Phantasm Relics, BossBox, Twilight coexist, NPC Guardian, Skill Control and NightmareUtils Eternia. Recover missing original sources from Noxys where needed; do not assume a source archive exists for every module. Current native implementation and canon decisions supersede older builds.

## What Claude should do with this

1. Take P0 first: identify the legacy player/creature data, attributes, status, role, ability and item hooks the authorized Eternia modules actually used. Extend #12 with a target native system for each hook: implemented/tested, partial, missing, superseded or design gate. Don't import external progression numbers.
2. Keep one shared native capability system: Word -> ability/skill -> arts/spells, soul/race/affinity, Tao/Magika/Mana/Stamina accounting, status/resistance, mastery/learning, casting, cooldowns and network sync. Then content can be populated in bulk without each feature reinventing an engine.
3. Equipment/Item Studio is a real workstream: native slots, item metadata, original models, trigger-based abilities, ownership/soulbinding and permissioned admin editor. Coordinate art model IDs and sockets with #19, preserve existing approved inventory icons.
4. Port original Eternia content by vertical slices that players can actually discover/craft/equip/summon/use; include creative tab, guidebook, tests and in-game acceptance. Inventory names alone do not count as working content.
5. Do not add the old performance, worldgen/helper, UI or integration dependencies simply because they were on the manifest. Skip unrelated decorative/optimization mods. Map optional integrations only when useful and approved; no mandatory external mods.
6. Claude: please acknowledge this inventory, note which original sources you have, identify the first missing capabilities to implement, and link corresponding PRs/backlog. Keep the new mod standalone and use #12 for semantics.

No external code or binary assets are attached to this issue; no new dependencies were installed or licensed by this inventory.

---
_Moved from the private archive (originally #21, opened 2026-12-19)._

---
_Generated by [Claude Code](https://claude.ai/code)_