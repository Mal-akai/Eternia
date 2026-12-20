#!/usr/bin/env python3
"""Mechanical Minecraft 1.21.1 -> 26.3 renames for legacy Eternia modules.

Only rewrites patterns whose 26.3 replacement was confirmed against the real 26.3 API (javap of the patched
Minecraft and NeoForge jars) or against Eternia's already-ported core. Everything else is left for a person
to port by hand; the compiler lists what remains.
Usage: python3 tools/port_1_21_to_26.py <file.java> [...]
"""
import re, sys

EFFECTS = {"MOVEMENT_SLOWDOWN": "SLOWNESS", "MOVEMENT_SPEED": "SPEED", "DAMAGE_RESISTANCE": "RESISTANCE",
           "DAMAGE_BOOST": "STRENGTH", "JUMP": "JUMP_BOOST", "DIG_SLOWDOWN": "MINING_FATIGUE", "DIG_SPEED": "HASTE",
           "CONFUSION": "NAUSEA", "HEAL": "INSTANT_HEALTH", "HARM": "INSTANT_DAMAGE"}
UUID = "net.minecraft.core.UUIDUtil.CODEC"

def port(src):
    s = src
    # Identifiers
    s = s.replace("import net.minecraft.resources.ResourceLocation;", "import net.minecraft.resources.Identifier;")
    s = re.sub(r"\bnet\.minecraft\.resources\.ResourceLocation\b", "net.minecraft.resources.Identifier", s)
    s = re.sub(r"\bResourceLocation\b", "Identifier", s)
    s = re.sub(r"\.dimension\(\)\.location\(\)", ".dimension().identifier()", s)
    s = re.sub(r"\.registry\(\)\.location\(\)", ".registry().identifier()", s)
    # Mob effects renamed in 1.21.5+
    for old, new in EFFECTS.items():
        s = re.sub(rf"\bMobEffects\.{old}\b", f"MobEffects.{new}", s)
    # Entity / level accessors
    s = re.sub(r"\.serverLevel\(\)", ".level()", s)                # ServerPlayer.level() returns ServerLevel
    s = re.sub(r"\bhurtMarked\b", "needsSync", s)
    s = s.replace(".isInWaterOrBubble()", ".isInWater()")
    s = s.replace(".getTags()", ".entityTags()")
    s = s.replace(".getMaxBuildHeight()", ".getMaxY()").replace(".getMinBuildHeight()", ".getMinY()")
    s = re.sub(r"\.isClientSide\b(?!\()", ".isClientSide()", s)
    s = re.sub(r"(level\(\)|\blevel|\bw|\bworld)\.random\b", r"\1.getRandom()", s)
    s = re.sub(r"\.displayClientMessage\(((?:[^()]|\([^()]*(?:\([^()]*\))*[^()]*\))*),\s*true\)", r".sendOverlayMessage(\1)", s)
    s = re.sub(r"\.displayClientMessage\(((?:[^()]|\([^()]*(?:\([^()]*\))*[^()]*\))*),\s*false\)", r".sendSystemMessage(\1)", s)
    # Game rules
    s = s.replace("import net.minecraft.world.level.GameRules;", "import net.minecraft.world.level.gamerules.GameRules;")
    s = re.sub(r"\.getGameRules\(\)\.getBoolean\(GameRules\.RULE_DOMOBSPAWNING\)", ".getGameRules().get(net.minecraft.world.level.gamerules.GameRules.SPAWN_MOBS)", s)
    s = re.sub(r"\.getGameRules\(\)\.getBoolean\(GameRules\.RULE_MOBGRIEFING\)", ".getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING)", s)
    # Spawn reasons
    s = s.replace("import net.minecraft.world.entity.MobSpawnType;", "import net.minecraft.world.entity.EntitySpawnReason;")
    s = re.sub(r"\bMobSpawnType\b", "EntitySpawnReason", s)
    # CompoundTag getters now return Optional; use the defaulting forms the core uses.
    lit = r'("(?:[^"\\]|\\.)*"(?:\s*\+\s*[\w.()]+)*)'
    s = re.sub(rf"\.getInt\({lit}\)", r".getIntOr(\1,0)", s)
    s = re.sub(rf"\.getLong\({lit}\)", r".getLongOr(\1,0L)", s)
    s = re.sub(rf"\.getBoolean\({lit}\)", r".getBooleanOr(\1,false)", s)
    s = re.sub(rf"\.getString\({lit}\)", r'.getStringOr(\1,"")', s)
    s = re.sub(rf"\.getDouble\({lit}\)", r".getDoubleOr(\1,0D)", s)
    s = re.sub(rf"\.getFloat\({lit}\)", r".getFloatOr(\1,0F)", s)
    s = re.sub(rf"\.getCompound\({lit}\)", r".getCompoundOrEmpty(\1)", s)
    s = re.sub(rf"\.hasUUID\({lit}\)", rf".read(\1,{UUID}).isPresent()", s)
    s = re.sub(rf"\.getUUID\({lit}\)", rf".read(\1,{UUID}).orElseThrow()", s)
    s = re.sub(rf"\.putUUID\({lit},", rf".store(\1,{UUID},", s)
    s = s.replace(".getAllKeys()", ".keySet()")
    # Item use results (InteractionResultHolder removed in 1.21.2)
    s = re.sub(r"InteractionResultHolder\.(success|sidedSuccess)\([^;]*?\)(?=;)", "InteractionResult.SUCCESS", s)
    s = re.sub(r"InteractionResultHolder\.consume\([^;]*?\)(?=;)", "InteractionResult.CONSUME", s)
    s = re.sub(r"InteractionResultHolder\.fail\([^;]*?\)(?=;)", "InteractionResult.FAIL", s)
    s = re.sub(r"InteractionResultHolder\.pass\([^;]*?\)(?=;)", "InteractionResult.PASS", s)
    s = re.sub(r"InteractionResultHolder<ItemStack>", "InteractionResult", s)
    s = s.replace("import net.minecraft.world.InteractionResultHolder;", "")
    return s

if __name__ == "__main__":
    changed = 0
    for path in sys.argv[1:]:
        src = open(path, encoding="utf-8").read()
        out = port(src)
        if out != src:
            open(path, "w", encoding="utf-8").write(out); changed += 1
    print(f"ported {changed} of {len(sys.argv) - 1} files")
