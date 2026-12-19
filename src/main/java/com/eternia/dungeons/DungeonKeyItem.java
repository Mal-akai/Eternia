package com.eternia.dungeons;

import com.eternia.dungeons.client.DungeonKeyTooltipClient;
import java.io.IOException;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;

public final class DungeonKeyItem extends Item {
   private static final String KEY_DATA = "eternia_dungeon_key";
   private final DungeonRarity rarity;

   public DungeonKeyItem(DungeonRarity rarity, Properties properties) {
      super(properties);
      this.rarity = rarity;
   }

   private CompoundTag read(ItemStack stack) {
      CustomData data = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      if (data == null) {
         return null;
      } else {
         CompoundTag all = data.copyTag();
         return eternia.port.NbtCompat.contains(all,"eternia_dungeon_key",10) ? all.getCompoundOrEmpty("eternia_dungeon_key") : null;
      }
   }

   private CompoundTag roll(ItemStack stack, RandomSource rng, MinecraftServer server) {
      CompoundTag existing = this.read(stack);
      if (existing != null && eternia.port.NbtCompat.contains(existing,"seed",4) && eternia.port.NbtCompat.contains(existing,"size",3)) {
         this.syncModel(stack, existing);
         return existing;
      } else {
         CustomData previous = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
         CompoundTag all = previous == null ? new CompoundTag() : previous.copyTag();
         CompoundTag attrs = new CompoundTag();
         long seed = rng.nextLong();
         int size = this.rarity == DungeonRarity.LEGENDARY
            ? 4
            : (
               this.rarity == DungeonRarity.EPIC
                  ? 4
                  : (
                     this.rarity == DungeonRarity.RARE
                        ? (rng.nextBoolean() ? 3 : 4)
                        : (this.rarity == DungeonRarity.UNCOMMON ? 3 : (rng.nextBoolean() ? 2 : 3))
                  )
            );
         attrs.putLong("seed", seed);
         attrs.putInt("size", size);

         DungeonContent.Theme picked;
         try {
            picked = DungeonContent.choose(server, seed, this.rarity);
         } catch (IOException var13) {
            return null;
         }

         attrs.putString("theme", picked.visual().name());
         attrs.putString("theme_id", picked.id());
         attrs.putString("theme_title", picked.title());
         attrs.putString("encounter_kind", picked.encounterKind().name());
         attrs.putString("mobs", picked.enemies());
         attrs.putString("modifier", DungeonModifier.roll(seed, this.rarity.ordinal()).title);
         attrs.putInt("roll_version", 1);
         all.put("eternia_dungeon_key", attrs);
         stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
         this.syncModel(stack, attrs);
         return attrs;
      }
   }

   private void syncModel(ItemStack stack, CompoundTag attributes) {
      int variant = 1;

      try {
         variant = DungeonTheme.valueOf(attributes.getStringOr("theme","")).ordinal() + 1;
      } catch (IllegalArgumentException var5) {
      }

      CustomModelData current = (CustomModelData)stack.get(DataComponents.CUSTOM_MODEL_DATA);
      if (current == null || java.util.Objects.requireNonNullElse(current.getFloat(0),0f).intValue() != variant) {
         stack.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(java.util.List.of((float)variant),java.util.List.of(),java.util.List.of(),java.util.List.of()));
      }
   }

   public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level, Entity holder, net.minecraft.world.entity.EquipmentSlot slot) {
      if (!level.isClientSide() && holder instanceof ServerPlayer player) {
         CompoundTag data = this.read(stack);
         if (data != null) {
            this.syncModel(stack, data);
         }
      }

      super.inventoryTick(stack, level, holder, slot);
   }

   private InteractionResult activate(ServerPlayer player, ItemStack stack) {
      CompoundTag existing = this.read(stack);
      boolean blank = existing == null || !eternia.port.NbtCompat.contains(existing,"seed",4) || !eternia.port.NbtCompat.contains(existing,"size",3);
      CompoundTag rolled = this.roll(stack, player.getRandom(), player.level().getServer());
      if (rolled == null) {
         player.sendSystemMessage(
            Component.literal("Dungeon content is unavailable. Ask an admin to check theme JSON files.").withStyle(ChatFormatting.RED), true
         );
         return InteractionResult.FAIL;
      } else if (blank) {
         player.sendSystemMessage(
            Component.literal("KEY AWAKENED • " + rolled.getStringOr("theme_title","") + " • Right-click again to open a portal").withStyle(this.rarity.color), true
         );
         return InteractionResult.SUCCESS;
      } else {
         long seed = rolled.getLongOr("seed",0L);
         int size = rolled.getIntOr("size",0);
         String themeId = eternia.port.NbtCompat.contains(rolled,"theme_id",8) ? rolled.getStringOr("theme_id","") : rolled.getStringOr("theme","");

         try {
            DungeonContent.Theme resolved = DungeonContent.resolve(player.level().getServer(), themeId);
            if (resolved == null
               || !resolved.availableFor(this.rarity)
               || eternia.port.NbtCompat.contains(rolled,"encounter_kind",8) && !rolled.getStringOr("encounter_kind","").equals(resolved.encounterKind().name())) {
               player.sendSystemMessage(
                  Component.literal("Key theme changed or was removed. Ask an admin to restore its content JSON.").withStyle(ChatFormatting.RED), true
               );
               return InteractionResult.FAIL;
            }
         } catch (IOException var11) {
            return InteractionResult.FAIL;
         }

         String started = DungeonRuntime.openKey(player, size, seed, this.rarity, themeId);
         if (!"Queued generation".equals(started)) {
            player.sendSystemMessage(Component.literal(started).withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
         } else {
            stack.shrink(1);
            player.sendSystemMessage(
               Component.literal(this.rarity.worldName() + " key activated • " + rolled.getStringOr("theme","") + " • " + size + "×" + size)
                  .withStyle(this.rarity.color),
               true
            );
            return InteractionResult.SUCCESS;
         }
      }
   }

   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (player instanceof ServerPlayer serverPlayer) {
         InteractionResult result = this.activate(serverPlayer, stack);
         return result;
      } else {
         return InteractionResult.FAIL;
      }
   }

   public InteractionResult useOn(UseOnContext ctx) {
      if (ctx.getLevel().isClientSide()) {
         return InteractionResult.SUCCESS;
      } else {
         return ctx.getPlayer() instanceof ServerPlayer player ? this.activate(player, ctx.getItemInHand()) : InteractionResult.FAIL;
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
      lines.accept(
         Component.literal(this.rarity.displayName + " " + this.rarity.worldName() + " KEY")
            .withStyle(new ChatFormatting[]{this.rarity.color, ChatFormatting.BOLD})
      );
      CompoundTag data = this.read(stack);
      if (data == null) {
         lines.accept(Component.literal("UNAWAKENED • Contents unknown").withStyle(ChatFormatting.GRAY));
      } else {
         lines.accept(Component.literal("Bound to this key • Random seed locked").withStyle(ChatFormatting.DARK_GRAY));
         if (FMLEnvironment.getDist().isClient() && DungeonKeyTooltipClient.shiftHeld()) {
            lines.accept(
               Component.literal("Theme: " + (eternia.port.NbtCompat.contains(data,"theme_title",8) ? data.getStringOr("theme_title","") : data.getStringOr("theme","").replace('_', ' ')))
                  .withStyle(ChatFormatting.AQUA)
            );
            lines.accept(
               Component.literal("Encounter: " + (eternia.port.NbtCompat.contains(data,"encounter_kind",8) ? data.getStringOr("encounter_kind","").replace('_', ' ') : "Dungeon"))
                  .withStyle(ChatFormatting.GOLD)
            );
            lines.accept(
               Component.literal("Size: " + data.getIntOr("size",0) + " × " + data.getIntOr("size",0) + " • Floors: " + this.rarity.floors())
                  .withStyle(ChatFormatting.WHITE)
            );
            lines.accept(Component.literal("Enemies: " + data.getStringOr("mobs","")).withStyle(ChatFormatting.GRAY));
            lines.accept(Component.literal("Modifier: " + DungeonModifier.roll(data.getLongOr("seed",0L), this.rarity.ordinal()).title).withStyle(ChatFormatting.GOLD));
            lines.accept(Component.literal("Dungeon seed: " + data.getLongOr("seed",0L)).withStyle(ChatFormatting.DARK_GRAY));
            lines.accept(
               Component.literal(this.rarity == DungeonRarity.LEGENDARY ? "MAX DIFFICULTY • NO MERCY" : "Sanctuary and guardian encounters")
                  .withStyle(this.rarity.color)
            );
         } else {
            lines.accept(Component.literal("Hold SHIFT to inspect theme, size, modifier and foes").withStyle(ChatFormatting.GRAY));
         }
      }

      lines.accept(
         Component.literal(data == null ? "Right-click to awaken (does not consume)" : "Right-click to open portal • Consumes the key")
            .withStyle(ChatFormatting.DARK_GRAY)
      );
      super.appendHoverText(stack, context, display, lines, flag);
   }
}
