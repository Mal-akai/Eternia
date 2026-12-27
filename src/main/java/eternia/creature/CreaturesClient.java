package eternia.creature;

import eternia.model.client.GeoRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only: renderer registration. Loaded only when running as a client. */
final class CreaturesClient {
    private CreaturesClient() {}
    static void install(IEventBus bus) { bus.addListener(CreaturesClient::renderers); }
    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Creatures.RIG_TEST.get(), ctx -> new GeoRenderer<>(ctx, 0.6f));
        event.registerEntityRenderer(eternia.vfx.SpellFx.TYPE.get(), eternia.vfx.SpellFxRenderer::new);
        event.registerEntityRenderer(eternia.world.Volcanoes.DEBRIS.get(), ctx -> new net.minecraft.client.renderer.entity.DisplayRenderer.BlockDisplayRenderer(ctx) {});
        event.registerEntityRenderer(Creatures.GRAYBOX_DRAGON.get(), ctx -> new GeoRenderer<>(ctx, 1.4f));
        for (var e : Creatures.BEASTS.entrySet()) {
            float shadow = Math.min(2.5f, Roster.ALL.get(e.getKey()).width() * 0.5f);
            event.registerEntityRenderer(e.getValue().get(), ctx -> new GeoRenderer<>(ctx, shadow));
        }
    }
}
