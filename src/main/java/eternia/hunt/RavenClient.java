package eternia.hunt;

import eternia.model.client.GeoRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client only: draws the raven exactly on its owner's shoulder, and out of the owner's own eyes. */
final class RavenClient extends GeoRenderer<Raven> {
    private RavenClient(EntityRendererProvider.Context c) { super(c, .2f); }

    static void install(IEventBus bus) { bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Ravens.RAVEN.get(), RavenClient::new)); }

    @Override public boolean shouldRender(Raven r, Frustum f, double x, double y, double z, float partial) {
        var p = r.owner();
        var mc = Minecraft.getInstance();
        if (p != null && r.mode() == Raven.PERCH && (p.isInvisible() || p.isSpectator() || p == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson())) return false;
        return super.shouldRender(r, f, x, y, z, partial);
    }

    @Override public void extractRenderState(Raven r, State s, float partial) {
        super.extractRenderState(r, s, partial);
        var p = r.owner();
        if (p == null || r.mode() != Raven.PERCH) return;
        // The owner may have moved after the bird did this tick, so ask where the shoulder is in this very frame.
        var at = Raven.perch(p, partial);
        s.x = at.x; s.y = at.y; s.z = at.z;
        s.bodyRot = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
    }
}
