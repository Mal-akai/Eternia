package com.eternia.glory;


import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.ItemLike;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredRegister.Items;
import org.slf4j.Logger;

public final class GloryMod {
   public static final String ID = "eternia_glory";
   public static final Logger LOGGER = org.slf4j.LoggerFactory.getLogger("EterniaGlory");
   public static final Items ITEMS = DeferredRegister.createItems("eternia_glory");
   public static final DeferredItem<GodCoinItem> GOD_COIN = ITEMS.registerItem("god_coin",GodCoinItem::new,()->new Properties().stacksTo(99).rarity(Rarity.UNCOMMON).fireResistant()
   );
   public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia_glory");
   public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GLORY_TAB = TABS.register(
      "glory",
      () -> CreativeModeTab.builder()
         .title(Component.translatable("itemGroup.eternia_glory"))
         .icon(() -> new ItemStack((ItemLike)GOD_COIN.get()))
         .displayItems((parameters, output) -> {
             for (var coin : eternia.economy.Money.Coin.values()) output.accept(eternia.economy.Money.item(coin));
             output.accept((ItemLike)GOD_COIN.get());
         })
         .build()
   );

   public GloryMod(IEventBus modBus) {
      ITEMS.register(modBus);
      TABS.register(modBus);
      com.eternia.glory.shop.GloryShop.register(modBus);
      NeoForge.EVENT_BUS.addListener(GloryCommands::register);
      NeoForge.EVENT_BUS.addListener(GloryLedger::onLogin);
      NeoForge.EVENT_BUS.addListener(GloryLedger::onLogout);
      NeoForge.EVENT_BUS.addListener(CoinFlipManager::tick);
      NeoForge.EVENT_BUS.addListener(CoinFlipManager::onEntityJoin);
      NeoForge.EVENT_BUS.addListener(CoinFlipManager::onStopping);
      NeoForge.EVENT_BUS.addListener(ChallengeManager::onTick);
      NeoForge.EVENT_BUS.addListener(ChallengeManager::onLogout);
      NeoForge.EVENT_BUS.addListener(ChallengeManager::onStopping);
      if (FMLEnvironment.getDist() == Dist.CLIENT) {
         GodCoinClient.register(modBus);
      }

      LOGGER.info("The Glory System initialized: coin=eternia_glory:god_coin; no Item Studio dependency.");
   }
}
