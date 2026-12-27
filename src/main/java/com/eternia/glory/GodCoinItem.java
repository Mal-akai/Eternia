package com.eternia.glory;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class GodCoinItem extends Item {
   public GodCoinItem(Properties properties) {
      super(properties);
   }

   public Component getName(ItemStack stack) {
      return Component.literal("✦ ")
         .withStyle(ChatFormatting.GOLD)
         .append(Component.translatable("item.eternia_glory.god_coin").withStyle(ChatFormatting.YELLOW));
   }

   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
         if (player.isSecondaryUseActive()) eternia.creation.Creation.shop(serverPlayer);
         else CoinFlipManager.start(serverPlayer, hand);
      }

      return InteractionResult.SUCCESS;
   }
}
