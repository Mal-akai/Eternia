package eternia.science;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only: draws the airship from one item model, four times its size. */
final class ScienceClient {
    private ScienceClient() {}
    static void install(IEventBus bus) { bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerEntityRenderer(Science.AIRSHIP.get(), Ship::new)); }

    private static final class State extends ThrownItemRenderState { float yaw, shake; }
    private static final class Ship extends EntityRenderer<Airship, State> {
        private final ItemModelResolver models;
        private ItemStack body;
        Ship(EntityRendererProvider.Context c) { super(c); models = c.getItemModelResolver(); shadowRadius = 2; }
        @Override public State createRenderState() { return new State(); }
        @Override protected AABB getBoundingBoxForCulling(Airship s, float part) { return s.getBoundingBox().inflate(3).expandTowards(0, 6, 0); }
        @Override public void extractRenderState(Airship s, State out, float part) {
            super.extractRenderState(s, out, part);
            if (body == null) { body = new ItemStack(Science.AIRSHIP_ITEM.get()); body.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eternia", "airship_body")); }
            models.updateForNonLiving(out.item, body, ItemDisplayContext.NONE, s);
            out.yaw = s.getYRot(part);
            out.shake = Math.max(0, s.getHurtTime() - part) * s.getHurtDir() * .3f;
        }
        @Override public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
            pose.pushPose();
            pose.rotateDegrees(Axis.YP, 180 - s.yaw);
            pose.rotateDegrees(Axis.XP, s.shake);
            pose.scale(4, 4, 4);
            pose.translate(0, .5, 0);   // an item model is drawn round its middle
            s.item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
            pose.popPose();
            super.submit(s, pose, out, camera);
        }
    }
}
