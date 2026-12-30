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

/** Client-only: draws each vehicle from one item model, made bigger. */
final class ScienceClient {
    private ScienceClient() {}
    static void install(IEventBus bus) { bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
        e.registerEntityRenderer(Science.AIRSHIP.get(), c -> new Ship<>(c, "airship_body", 4, 2));
        e.registerEntityRenderer(Science.CAR.get(), c -> new Ship<>(c, "car_body", 2.2f, 1.2f));
        e.registerEntityRenderer(Science.BIKE.get(), c -> new Ship<>(c, "motorbike_body", 1.6f, .5f));
        e.registerEntityRenderer(Science.BOAT.get(), c -> new Ship<>(c, "motorboat_body", 2.4f, 1));
    }); }

    private static final class State extends ThrownItemRenderState { float yaw, shake; }
    private static final class Ship<T extends Craft> extends EntityRenderer<T, State> {
        private final ItemModelResolver models;
        private final String name;
        private final float size;
        private ItemStack body;
        Ship(EntityRendererProvider.Context c, String name, float size, float shadow) { super(c); models = c.getItemModelResolver(); this.name = name; this.size = size; shadowRadius = shadow; }
        @Override public State createRenderState() { return new State(); }
        @Override protected AABB getBoundingBoxForCulling(T s, float part) { return s.getBoundingBox().inflate(3).expandTowards(0, 6, 0); }
        @Override public void extractRenderState(T s, State out, float part) {
            super.extractRenderState(s, out, part);
            if (body == null) { body = new ItemStack(Science.AIRSHIP_ITEM.get()); body.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eternia", name)); }
            models.updateForNonLiving(out.item, body, ItemDisplayContext.NONE, s);
            out.yaw = s.getYRot(part);
            out.shake = Math.max(0, s.getHurtTime() - part) * s.getHurtDir() * .3f;
        }
        @Override public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
            pose.pushPose();
            pose.rotateDegrees(Axis.YP, 180 - s.yaw);
            pose.rotateDegrees(Axis.XP, s.shake);
            pose.scale(size, size, size);
            pose.translate(0, .5, 0);   // an item model is drawn round its middle
            s.item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
            pose.popPose();
            super.submit(s, pose, out, camera);
        }
    }
}
