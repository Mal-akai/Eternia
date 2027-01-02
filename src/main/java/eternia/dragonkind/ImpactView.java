package eternia.dragonkind;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import eternia.dragonkind.WingRig.P;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/** Draws the bursts and auras the server announces with {@link Impact}, as glowing shapes in the world. */
@EventBusSubscriber(modid = "eternia", value = Dist.CLIENT)
final class ImpactView {
    private ImpactView() {}
    private static boolean reported;

    @SubscribeEvent static void draw(SubmitCustomGeometryEvent event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || Impact.pulses.isEmpty()) return;
        if (Impact.world.get() != mc.level) { Impact.pulses.clear(); return; }
        long now = mc.level.getGameTime();
        Impact.pulses.removeIf(p -> now - p.start() >= AuraFX.LIFE || now < p.start());
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        float part = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (var pulse : Impact.pulses) {
            var i = pulse.impact();
            double t = now - pulse.start() + part;
            Vec3 at = new Vec3(i.x(), i.y(), i.z()).subtract(camera);
            boolean far = at.lengthSqr() > 48 * 48, inside = mc.options.getCameraType().isFirstPerson() && at.horizontalDistanceSqr() < 4 && Math.abs(at.y) < 4;
            event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.lightning(), (pose, out) -> {
                Crest.Sink sink = (a, b, c, d, color, alpha) -> quad(pose, out, at, a, b, c, d, eternia.vfx.Glow.vivid(color), Math.clamp(alpha, 0, 255));
                switch (i.phase()) {
                    case Impact.FIELD -> AuraFX.field(i.kind(), i.radius(), t, inside, sink);
                    case Impact.TOUCH -> { if (!inside) AuraFX.touch(i.kind(), i.radius(), t, sink); }
                    case 0 -> Crest.draw(i.kind(), i.radius(), t, far, sink);
                    default -> { for (var a : Ascension.values()) if (a.art == i.kind()) AscensionFX.draw(a, i.phase(), t, far, sink); }
                }
            });
            if (eternia.dev.Smoke.ACTIVE && !reported) {
                reported = true;
                eternia.dev.Smoke.LOG.info("Eternia smoke: drew a wing power ({})", i.kind());
            }
        }
    }

    /** Both sides: this render type hides back faces. */
    private static void quad(PoseStack.Pose pose, VertexConsumer out, Vec3 at, P a, P b, P c, P d, int color, int alpha) {
        P[] all = {a, b, c, d};
        for (int i = 0; i < 8; i++) {
            P p = all[i < 4 ? i : 7 - i];
            out.addVertex(pose, (float) (at.x + p.x()), (float) (at.y + p.y()), (float) (at.z + p.z())).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, alpha);
        }
    }
}
