package com.eternia.dungeons;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Sealed vaults (approved by Noxys, 23 Dec 2026). Some identified keys open no portal. Instead they pull toward the
 * nearest sealed vault in the overworld: an underground treasury behind a door of unbreakable stone with a lodestone
 * lock in front of it. Using the key on the lock opens the door and consumes the key. The vault itself is the
 * {@code eternia:vault} site.
 */
public final class DungeonVaults {
    private DungeonVaults() {}

    public static final TagKey<Structure> VAULTS = TagKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath("eternia", "vaults"));

    /** Finds (once) and reports the direction to the key's vault. */
    static void point(ServerPlayer p, ItemStack stack, CompoundTag key) {
        ServerLevel l = p.level().getServer().overworld();
        if (p.level() != l) { p.sendSystemMessage(Component.literal("The key's pull is silent here. Its vault lies in the overworld.").withStyle(ChatFormatting.GRAY), true); return; }
        if (!key.contains("vault_x")) {
            BlockPos found = l.findNearestMapStructure(VAULTS, p.blockPosition(), 100, false);
            if (found == null) { p.sendSystemMessage(Component.literal("No sealed vault answers the key within reach.").withStyle(ChatFormatting.GRAY), true); return; }
            key.putInt("vault_x", found.getX()); key.putInt("vault_z", found.getZ());
        }
        p.sendSystemMessage(Component.literal(direction(p.blockPosition(), key.getIntOr("vault_x", 0), key.getIntOr("vault_z", 0))).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    static String direction(BlockPos from, int x, int z) {
        int dx = x - from.getX(), dz = z - from.getZ();
        int dist = (int) Math.sqrt((double) dx * dx + (double) dz * dz);
        if (dist < 24) return "The key trembles. The vault's lock is close, below the shrine.";
        String[] names = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
        double a = Math.toDegrees(Math.atan2(-dx, dz));
        int i = Math.floorMod((int) Math.round(a / 45.0), 8);
        return "The key pulls toward a sealed vault " + (dist / 10 * 10) + " blocks " + names[i] + ".";
    }

    /** Opens the vault whose lock is at {@code lock}. */
    static boolean open(ServerPlayer p, ItemStack key, BlockPos lock) {
        ServerLevel l = (ServerLevel) p.level();
        if (!l.structureManager().getStructureWithPieceAt(lock, VAULTS).isValid()) {
            p.sendSystemMessage(Component.literal("This lodestone is no vault lock.").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        int opened = openAt(l, lock);
        if (opened == 0) { p.sendSystemMessage(Component.literal("This vault already stands open.").withStyle(ChatFormatting.GRAY), true); return false; }
        if (!p.isCreative()) key.shrink(1);
        p.sendSystemMessage(Component.literal("The seal breaks. The vault is open.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    /** Breaks the seal in front of a lock: the 3×3 door of reinforced deepslate. Returns how many blocks it opened. */
    public static int openAt(ServerLevel l, BlockPos lock) {
        int opened = 0;
        for (BlockPos q : BlockPos.betweenClosed(lock.offset(-1, 0, 1), lock.offset(1, 2, 1)))
            if (l.getBlockState(q).is(Blocks.REINFORCED_DEEPSLATE)) { l.destroyBlock(q, false); opened++; }
        if (opened == 0) return 0;
        l.setBlock(lock, Blocks.CHISELED_STONE_BRICKS.defaultBlockState(), 3);
        l.playSound(null, lock, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.5f, .7f);
        l.playSound(null, lock, SoundEvents.WARDEN_EMERGE, SoundSource.BLOCKS, .6f, 1.4f);
        return opened;
    }
}
