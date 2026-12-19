# Dragonkind → Eternia 26.3 port: status and plan

Branch `claude/dragonkind-port` (work in progress, does not compile yet). Backlog: #3, P1 Dragonkind track.

## Where it stands
- Dragonkind V0.55's 69 classes copied into `eternia.dragonkind` (namespace `eternia_dragonkind` kept for resource IDs). **No art copied**: its models, animations and skins derive from Saint's Dragons, and its gear sprites from Excalibur/Gator/ArmorsN/BetterVanilla (see the provenance audit in the changelog).
- First compile against 26.3: 613 distinct errors.
- `tools/port_1_21_to_26.py` applied (renames confirmed against the real 26.3 API): `ResourceLocation`→`Identifier`, renamed mob effects, `serverLevel()`, `hurtMarked`→`needsSync`, `isInWaterOrBubble`, `getTags`→`entityTags`, build height, `isClientSide()`/`getRandom()`, overlay/system messages, game rules, `EntitySpawnReason`, Optional-returning NBT getters, UUID NBT, `InteractionResult`. 27 files, 292 lines.

## Remaining work, in order
1. **Entry point**: drop `@Mod`; construct from `eternia.Eternia`; remove the Tensura spiritual-hurt hook.
2. **GeckoLib → Eternia model engine**: `InfernoDragon` implements `eternia.model.Animated`; `poseClip()`/`tempo()` drive the body layer (with `Layer.speed`); add a head layer and a pose hook to `Animated`/`GeoRenderer` for `DragonClient`'s procedural head-look, banking and sleep tweaks; glow-mask layer as an optional second pass. Uses the placeholder dragon until original art exists.
3. **Tensura → native** (needs Noxys's decisions below): EP/existence → dragon soul Tao by `TaoRank` band; Tensura damage-source flags (resistance/barrier/dodge bypass, element) removed; Tensura resist-skill nullification checks → Eternia `Resistance` nullification; Tensura attributes (magicule, aura, spiritual health, crit chance, dodge negation) removed; Tensura effects (fear, paralysis…) in wing abilities → vanilla or new Eternia effects.
4. **Items**: `ArmorItem`/`ArmorMaterial`/`SwordItem`/`Tiers`/`ElytraItem` no longer exist in 26.3 (data components). Rebuild dragon gear on components, the way the core's equipment items do.
5. **Client screens and layers** (`AtlasScreen`, `WingLayer`, `WingEffects`, `ArmoryClient`, `ArmoryTooltip`): 26.3 rendering and GUI APIs (`GuiGraphicsExtractor`, submit/extract renderers).
6. **Curios → native accessory slots** (`WingSlot`), shared with the mining gear task.
7. Strike timing: register bite/claw/tail strikes with `eternia.model.Strike` so hits follow the animation.
8. Tests: dragon spawn, growth, save/load, and a smoke-test hook that summons one dragon in the launch test.

## Decisions needed from Noxys (and Aristotle)
1. **Dragon power**: should a dragon's soul Tao come straight from its rank band (Wyrmling 1,000 … King 10,000)? This replaces Tensura EP in its threat calculation.
2. **Lost Tensura stats**: crit chance and "dodge negation" have no Eternia equivalent yet. Drop them, or add native versions?
3. **Wing ability effects**: what should replace Tensura's Fear and Paralysis: vanilla slowness/weakness for now, or new Eternia status effects?
4. **Dragon sword arts** cost Tensura magicules. In Eternia: Stamina (a Force technique), Mana (structured Magika), or current Tao (native expression)?
5. **First species**: Aristotle's backlog says to bring one species fully end to end first. Which one?
