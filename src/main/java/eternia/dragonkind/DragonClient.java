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
    /** A resource pack may light other pixels. */
    @SubscribeEvent public static void reload(net.neoforged.neoforge.client.event.AddClientReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath("eternia", "model_glow"), (net.minecraft.server.packs.resources.ResourceManagerReloadListener) manager -> eternia.model.client.GeoRenderer.forget());
    }
    // The breath is drawn by BreathView.
}
