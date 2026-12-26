package eternia.mimic;

import eternia.model.client.GeoRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only: renderer registration. */
final class MimicsClient {
    private MimicsClient() {}
    static void install(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> Mimics.TYPES.values().forEach(t -> e.registerEntityRenderer(t.get(), ctx -> new GeoRenderer<>(ctx, .5f))));
    }
}
