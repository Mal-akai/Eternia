package eternia.mythical;

import eternia.model.client.GeoRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client only: which renderer draws each beast. */
final class MythicalClient {
    private MythicalClient() {}
    static void install(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Mythical.AURELITH.get(), ctx -> new GeoRenderer<>(ctx, 3.5f));
            e.registerEntityRenderer(Mythical.OHMEN.get(), ctx -> new GeoRenderer<>(ctx, 3f));
            e.registerEntityRenderer(Mythical.CINDERVOW.get(), ctx -> new GeoRenderer<>(ctx, 3f));
            e.registerEntityRenderer(Mythical.NACREVEIL.get(), ctx -> new GeoRenderer<>(ctx, 3.5f));
            e.registerEntityRenderer(Mythical.ENCORE.get(), ctx -> new GeoRenderer<>(ctx, 3f));
            e.registerEntityRenderer(Mythical.MOLTILDA.get(), ctx -> new GeoRenderer<>(ctx, 3f));
            e.registerEntityRenderer(Mythical.PINDROP.get(), ctx -> new GeoRenderer<>(ctx, 3.5f));
            e.registerEntityRenderer(Mythical.RIB_CAGE.get(), ctx -> new GeoRenderer<>(ctx, 0f));
            e.registerEntityRenderer(Mythical.DEPOSIT.get(), ctx -> new GeoRenderer<>(ctx, .8f));
        });
    }
}
