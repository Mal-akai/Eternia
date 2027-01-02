package eternia.boss;

import eternia.model.client.GeoRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client only: what draws the bosses and their homes. */
final class BossClient {
    private BossClient() {}
    static void install(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(Bosses.RENTFREE.get(), ctx -> new GeoRenderer<>(ctx, 1.8f));
            Henchman.TYPES.values().forEach(t -> e.registerEntityRenderer(t.get(), ctx -> new GeoRenderer<>(ctx, .5f)));
            BossSpec.each(b -> e.registerEntityRenderer(b.type.get(), ctx -> new GeoRenderer<>(ctx, b.shadow)));
            BossSpec.PROPS.values().forEach(p -> e.registerEntityRenderer(p.type().get(), ctx -> new GeoRenderer<>(ctx, .6f)));
            // Whoever is inside a Mobile Home still has to see out.
            e.registerEntityRenderer(Bosses.VACANCY.get(), ctx -> new GeoRenderer<Vacancy>(ctx, 1.4f) {
                @Override public boolean shouldRender(Vacancy v, Frustum f, double x, double y, double z, float partial) {
                    var mc = Minecraft.getInstance();
                    return !(v.worn() && mc.options.getCameraType().isFirstPerson() && v.wearer() == mc.getCameraEntity()) && super.shouldRender(v, f, x, y, z, partial);
                }
            });
        });
    }
}
