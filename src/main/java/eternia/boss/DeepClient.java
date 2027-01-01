package eternia.boss;

import eternia.model.client.GeoRenderer;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client only: the cat's echo and the ores that shine through rock. */
final class DeepClient {
    private DeepClient() {}
    static void install(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> { e.registerEntityRenderer(DeepBosses.ECHO.get(), ctx -> new GeoRenderer<DejaVu.Echo>(ctx, 0)); e.registerEntityRenderer(DeepBosses.GLIMPSE.get(), ctx -> new DisplayRenderer.BlockDisplayRenderer(ctx) { }); });
    }
}
