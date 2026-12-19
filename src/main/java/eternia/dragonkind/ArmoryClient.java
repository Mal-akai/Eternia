package eternia.dragonkind;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Client only. Humanoid skeleton preserves vanilla player pose and equipment slots. */
@EventBusSubscriber(modid=Dragonkind.ID, bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class ArmoryClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (String s : Profiles.LEGACY) {
                var shield=BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,s+"_shield"));
                ItemProperties.register(shield, ResourceLocation.withDefaultNamespace("blocking"),
                    (stack,level,entity,seed) -> entity!=null && entity.isUsingItem() && entity.getUseItem()==stack ? 1f:0f);
            }
        });
    }
}
