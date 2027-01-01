package com.eternia.dungeons;

import eternia.text.Voice;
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

   CompoundTag read(ItemStack stack) {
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
         attrs.putInt("roll_version", 2);
         // Some found keys open no portal: they lead to a sealed vault somewhere in the world.
         if (this.rarity.ordinal() >= 1 && this.rarity != DungeonRarity.LEGENDARY && new java.util.Random(seed ^ 0x5EA1EDL).nextInt(4) == 0) attrs.putBoolean("sealed", true);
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

   void write(ItemStack stack, CompoundTag attrs) {
      CustomData previous = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      CompoundTag all = previous == null ? new CompoundTag() : previous.copyTag();
      all.put("eternia_dungeon_key", attrs);
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
   }

   /** Re-rolls the key's dungeon at the same rarity (shaping with an uncut crystal). */
   void reshape(ItemStack stack, ServerPlayer player) {
      CustomData previous = (CustomData)stack.get(DataComponents.CUSTOM_DATA);
      CompoundTag all = previous == null ? new CompoundTag() : previous.copyTag();
      all.remove("eternia_dungeon_key");
      stack.set(DataComponents.CUSTOM_DATA, CustomData.of(all));
      CompoundTag rolled = this.roll(stack, player.getRandom(), player.level().getServer());
      if (rolled != null)
         player.sendSystemMessage(Component.literal("KEY RESHAPED • " + rolled.getStringOr("theme_title", "") + (rolled.getBooleanOr("sealed", false) ? " • SEALED VAULT" : "")).withStyle(this.rarity.color), true);
   }

   public boolean isSealed(ItemStack stack) { CompoundTag d = this.read(stack); return d != null && d.getBooleanOr("sealed", false); }

   public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) { return this.read(stack) == null ? 40 : 0; }

   public net.minecraft.world.item.ItemUseAnimation getUseAnimation(ItemStack stack) {
      return this.read(stack) == null ? net.minecraft.world.item.ItemUseAnimation.SPYGLASS : net.minecraft.world.item.ItemUseAnimation.NONE;
   }

   /** Identifying a key takes a moment of study (holding use for 2 seconds), as with D&D's Identify. */
   public ItemStack finishUsingItem(ItemStack stack, Level level, net.minecraft.world.entity.LivingEntity entity) {
      if (!level.isClientSide() && entity instanceof ServerPlayer player && this.read(stack) == null) {
         this.activate(player, stack);
         CompoundTag d = this.read(stack);
         if (d != null) player.getCooldowns().addCooldown(stack, 12);
         if (d != null && d.getBooleanOr("sealed", false))
            Voice.SOUL.say("The key tugs at your hand", "It opens no portal. It wants to go to a **sealed vault**, somewhere in this world. **Use it again** to feel the way.").icon(stack).to(player);
      }
      return stack;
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
            Component.literal("KEY AWAKENED • " + rolled.getStringOr("theme_title","") + (rolled.getBooleanOr("sealed",false) ? " • Use again to locate the vault" : " • Use again to open a portal")).withStyle(this.rarity.color), true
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

         DungeonKeyShaping.handOff(rolled, this.rarity.ordinal());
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
      CompoundTag data = this.read(stack);
      if (data == null) {
         // Both sides must enter active use. Only the server rolls on completion.
         player.startUsingItem(hand);
         return InteractionResult.CONSUME;
      }
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (player instanceof ServerPlayer serverPlayer) {
         if (player.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND && DungeonKeyShaping.shape(serverPlayer, data, this, stack)) {
            if (this.read(stack) != null && player.getItemInHand(InteractionHand.OFF_HAND).getCount() >= 0) {
               CompoundTag now = this.read(stack);
               if (now != null && now.getLongOr("seed", 0L) == data.getLongOr("seed", 0L)) this.write(stack, data);
            }
            return InteractionResult.SUCCESS;
         }
         if (data.getBooleanOr("sealed", false)) { DungeonVaults.point(serverPlayer, stack, data); this.write(stack, data); return InteractionResult.SUCCESS; }
         InteractionResult result = this.activate(serverPlayer, stack);
         return result;
      } else {
         return InteractionResult.FAIL;
      }
   }

   public InteractionResult useOn(UseOnContext ctx) {
      if (ctx.getPlayer() != null && this.read(ctx.getItemInHand()) == null) return this.use(ctx.getLevel(), ctx.getPlayer(), ctx.getHand());
      if (ctx.getLevel().isClientSide()) {
         return ctx.getLevel().getBlockState(ctx.getClickedPos()).is(net.minecraft.world.level.block.Blocks.LODESTONE) ? InteractionResult.SUCCESS : InteractionResult.PASS;
      } else {
         if (!(ctx.getPlayer() instanceof ServerPlayer player)) return InteractionResult.FAIL;
         CompoundTag data = this.read(ctx.getItemInHand());
         if (data != null && data.getBooleanOr("sealed", false)) {
            if (ctx.getLevel().getBlockState(ctx.getClickedPos()).is(net.minecraft.world.level.block.Blocks.LODESTONE))
               return DungeonVaults.open(player, ctx.getItemInHand(), ctx.getClickedPos()) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            DungeonVaults.point(player, ctx.getItemInHand(), data); this.write(ctx.getItemInHand(), data);
            return InteractionResult.SUCCESS;
         }
         return InteractionResult.PASS;
      }
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
      lines.accept(
         Component.literal(this.rarity.displayName + " " + this.rarity.worldName() + " KEY")
            .withStyle(new ChatFormatting[]{this.rarity.color, ChatFormatting.BOLD})
      );
      CompoundTag data = this.read(stack);
      if (data == null) {
         lines.accept(Component.literal("UNIDENTIFIED • Its dungeon is unknown").withStyle(ChatFormatting.GRAY));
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
            lines.accept(Component.literal("Modifier: " + DungeonKeyShaping.modifierOf(data, this.rarity.ordinal()).title + (data.getStringOr("chosen_modifier", "").isEmpty() ? "" : " (chosen)")).withStyle(ChatFormatting.GOLD));
            lines.accept(Component.literal("Dungeon seed: " + data.getLongOr("seed",0L)).withStyle(ChatFormatting.DARK_GRAY));
            lines.accept(
               Component.literal(this.rarity == DungeonRarity.LEGENDARY ? "MAX DIFFICULTY • NO MERCY" : "Sanctuary and guardian encounters")
                  .withStyle(this.rarity.color)
            );
         } else {
            lines.accept(Component.literal("Hold SHIFT to inspect theme, size, modifier and foes").withStyle(ChatFormatting.GRAY));
         }
      }

      if (data != null) {
         var omens = DungeonKeyShaping.omens(data);
         if (!omens.isEmpty()) lines.accept(Component.literal("Omens: " + String.join(", ", omens.stream().map(o -> o.title).toList()) + " (+" + 25 * omens.size() + "% chests)").withStyle(ChatFormatting.DARK_RED));
         if (data.getBooleanOr("sealed", false)) lines.accept(Component.literal("SEALED VAULT KEY • right-click to sense the vault, use on its lodestone lock").withStyle(ChatFormatting.LIGHT_PURPLE));
      }
      lines.accept(
         Component.literal(data == null ? "UNIDENTIFIED • Hold right-click to study it" : data.getBooleanOr("sealed", false) ? "Opens a vault in the world • Consumes the key"
            : "Right-click to open portal • Sneak-use with a reagent in your off hand to shape it")
            .withStyle(ChatFormatting.DARK_GRAY)
      );
      super.appendHoverText(stack, context, display, lines, flag);
   }
}
