# Eternia V0.10 — Minecraft 26.3 standalone foundation

## Installation

- Minecraft Java Edition **26.3** (stable).
- NeoForge **26.3.0.119**.
- **Java 25**, not Java 21.
- Only Eternia_V0.10.jar in mods/ for the initial test; do not install any V0.9 or older Eternia JARs alongside it.
- Install exactly the same version on client and dedicated server. Start a completely new world. Existing 1.21.1 worlds and third-party addon JARs have not been migrated or audited for cross-version use.

## Scope

This is a platform migration, not a new gameplay release. V0.9's Tao, Monarch, native expression, Magika/mana, physical/stamina, permanent allocation, affinity/Word registry, resistance, runes, artisans, dungeons, Glory and core admin systems remain in the package. The 108 Word records and 22 ability descriptors are unchanged. No Tensura, Iron's Spells, Curios, GeckoLib or other gameplay mod is required. Inherited optional reflective addon detection is still guarded. The planned dragonkind, sacred relics, Dap and original RPG ability engine integrations are not yet included.

## Port details

- All recovered Java modules (including the previously binary-only inherited dungeons, Glory, menu module) rebuilt as source against patched Minecraft 26.3, exact NeoForge 26.3.0.119, Java 25.
- Migrated identifier, NBT, SavedData, registry, networking, permissions, entity, client GUI/input and rendering APIs.
- Migrated block and item registration, custom model data, item definitions, rune/crystal recipes, advancement icon components, loot/worldgen and dungeon dimension resource formats. The coin frame animation now uses Minecraft's cooldown model property (visual timing may differ). Mining cursor uses SDL.
- Java assertion suite passed without other gameplay mods; all 89 source files compile. Source includes the Gradle wrapper and pins ModDevGradle 2.0.150/Java 25. The delivered JAR was built directly from Java sources against the official patched Minecraft JAR and exact NeoForge libraries; the full Gradle workflow was not verified in this environment.

## First player smoke test

1. Open a fresh world. Press J, inspect Anatomy, Skill Tree, Resistances and Stats. Verify the custom Tao/Stamina display and that the Word is concealed.
2. Run /eternia status; gain Tao normally, then test allocation and save/reload. In creative, use the existing /eternia admin inspect and /eternia admin tao commands. Test a character reset/reroll on a disposable player.
3. Confirm Systemus starts dormant; use /eternia systemus return as operator and verify automatic Monarch attachment; check conversion, stamina, spell and rune behavior.
4. Test gem mining, cutting, a gem-tier key recipe, dungeon entry/return, and Glory coin flipping.
5. Check the custom title screen, HUD, models and cursor at several GUI scales; client visuals and join-time networking need actual client testing. Report any crash log and steps.

For the detailed existing mechanics and commands, consult the V0.9 guide included within the project as V0.9_Mechanics.md. The administrative progression tools remain test utilities, not a complete character creator. The Word-first tutorial, racial physiology and conceptual power systems are still future layers.

## Verified dedicated-server startup

An isolated production NeoForge 26.3.0.119 dedicated server, running Java 25 with only Eternia V0.10 in mods/, discovered exactly Eternia, Minecraft and NeoForge. After migrating dimension, feature and recipe formats, it loaded 1,875 advancements, created a fresh normal world, initialized all five dimensions (Overworld, Nether, End, Dungeon, Labyrinth), completed startup ("Done (4.418s)!") and saved chunks. No gameplay-mod dependency was needed. The sandbox could not reach Mojang's services and emitted a non-fatal native Netty/logging warning on Linux; these did not prevent startup. No graphical client, authenticated multiplayer join, player-interaction playthrough, packet roundtrip, or rendering verification was performed. This is a standalone-server smoke-tested development build, not a production-ready server pack.
