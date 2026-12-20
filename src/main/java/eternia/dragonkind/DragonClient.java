package eternia.dragonkind;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
public final class DragonClient {
    // Egg tint colours used the removed item color handlers; in 26.3 they become item model tint sources (to add with egg models).
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Dragonkind.INFERNO.get(), ctx -> new eternia.model.client.GeoRenderer<>(ctx, 2.0f));
    }
    // Breath beam visual: to be redrawn with the 26.3 render pipeline (old version used GeckoLib bone tracking).
}
