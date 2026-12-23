package com.eternia.dungeons;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

/**
 * A third of a Legendary Labyrinth Key (approved by Noxys, 23 Dec 2026). The three parts are found in different
 * places: the hearts of labyrinths, crypt vaults, and the bodies of the greatest legendary creatures. Holding all
 * three, use one on an enchanting table (the altar) to join them into a Legendary key.
 */
public final class DungeonKeyFragmentItem extends Item {
    static final String[] NUMERALS = {"", "I", "II", "III"};

    public DungeonKeyFragmentItem(Properties p) { super(p); }

    public static int part(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : Math.clamp(d.copyTag().getIntOr("eternia_fragment", 0), 0, 3);
    }

    public static ItemStack of(int part) {
        ItemStack s = new ItemStack(DungeonItems.FRAGMENT.get());
        CompoundTag t = new CompoundTag(); t.putInt("eternia_fragment", part);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }

    @Override public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level, Entity holder, net.minecraft.world.entity.EquipmentSlot slot) {
        if (part(stack) == 0) {
            CompoundTag t = new CompoundTag(); t.putInt("eternia_fragment", 1 + level.getRandom().nextInt(3));
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        }
        super.inventoryTick(stack, level, holder, slot);
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        if (!ctx.getLevel().getBlockState(ctx.getClickedPos()).is(Blocks.ENCHANTING_TABLE)) return InteractionResult.PASS;
        if (ctx.getLevel().isClientSide()) return InteractionResult.SUCCESS;
        if (!(ctx.getPlayer() instanceof ServerPlayer p)) return InteractionResult.FAIL;
        var inv = p.getInventory();
        int[] slot = {-1, -1, -1, -1};
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(this) && part(s) > 0 && slot[part(s)] < 0) slot[part(s)] = i;
        }
        if (slot[1] < 0 || slot[2] < 0 || slot[3] < 0) {
            StringBuilder missing = new StringBuilder();
            for (int k = 1; k <= 3; k++) if (slot[k] < 0) missing.append(missing.isEmpty() ? "" : ", ").append(NUMERALS[k]);
            p.sendSystemMessage(Component.literal("The altar waits for the missing fragment" + (missing.indexOf(",") > 0 ? "s " : " ") + missing + ".").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.FAIL;
        }
        for (int k = 1; k <= 3; k++) inv.getItem(slot[k]).shrink(1);
        ItemStack key = new ItemStack(DungeonItems.LEGENDARY.get());
        if (!inv.add(key)) p.spawnAtLocation((net.minecraft.server.level.ServerLevel) p.level(), key);
        ctx.getLevel().playSound(null, ctx.getClickedPos(), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, .6f, 1.3f);
        p.sendSystemMessage(Component.literal("The three fragments fuse into a Legendary Labyrinth Key.").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        return InteractionResult.SUCCESS;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        int part = part(stack);
        lines.accept(Component.literal(part == 0 ? "Fragment of a Legendary key" : "Fragment " + NUMERALS[part] + " of III").withStyle(ChatFormatting.GOLD));
        lines.accept(Component.literal("Hold all three, then use one on an enchanting table to join them").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
