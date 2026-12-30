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
    private static boolean used, wait;
    /** A gun that has just been loaded must be let go before it fires. Otherwise whoever holds the button to load it shoots at once. */
    private static void trigger() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        var p = mc.player;
        boolean using = p != null && p.isUsingItem(), gun = p != null && Guns.loads(p.getMainHandItem().isEmpty() ? p.getOffhandItem() : p.getMainHandItem());
        if (!mc.options.keyUse.isDown()) wait = false;
        else if (gun && used && !using) wait = true;
        used = using;
    }
    static void install(IEventBus bus) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Pre e) -> trigger());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered e) -> { if (wait && e.isUseItem()) { e.setCanceled(true); e.setSwingHand(false); } });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
        e.registerEntityRenderer(Science.AIRSHIP.get(), c -> new Ship<>(c, "airship_body", 4, 2));
        e.registerEntityRenderer(Science.WORKER.get(), Golem::new);
        e.registerEntityRenderer(Science.STARSHIP.get(), c -> new Ship<>(c, "starship_body", 5, 2));
        e.registerEntityRenderer(Science.XENARI.get(), Visitor::new);
        e.registerEntityRenderer(Science.CAR.get(), c -> new Ship<>(c, "car_body", 2.2f, 1.2f));
        e.registerEntityRenderer(Science.BIKE.get(), c -> new Ship<>(c, "motorbike_body", 1.6f, .5f));
        e.registerEntityRenderer(Science.BOAT.get(), c -> new Ship<>(c, "motorboat_body", 2.4f, 1));
    }); }

    /** The golem, put together from a body, two arms and two legs that swing as it walks. */
    private static final class Golem extends EntityRenderer<Worker, Golem.Pose> {
        static final class Pose extends net.minecraft.client.renderer.entity.state.EntityRenderState {
            final net.minecraft.client.renderer.item.ItemStackRenderState[] parts = {new net.minecraft.client.renderer.item.ItemStackRenderState(), new net.minecraft.client.renderer.item.ItemStackRenderState(), new net.minecraft.client.renderer.item.ItemStackRenderState()};
            float yaw, walk, pace, arm, fall, shake; boolean awake;
        }
        private final ItemModelResolver models;
        private final ItemStack[] parts = new ItemStack[3];
        Golem(EntityRendererProvider.Context c) { super(c); models = c.getItemModelResolver(); shadowRadius = .5f; }
        @Override public Pose createRenderState() { return new Pose(); }
        @Override public void extractRenderState(Worker g, Pose out, float part) {
            super.extractRenderState(g, out, part);
            for (int i = 0; i < 3; i++) {
                if (parts[i] == null) { parts[i] = new ItemStack(Science.WORKER_ITEM.get()); parts[i].set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eternia", "rune_golem_" + new String[]{"body", "arm", "leg"}[i])); }
                models.updateForNonLiving(out.parts[i], parts[i], ItemDisplayContext.NONE, g);
            }
            out.yaw = net.minecraft.util.Mth.rotLerp(part, g.yBodyRotO, g.yBodyRot);
            out.walk = g.walkAnimation.position(part);
            out.pace = Math.min(1, g.walkAnimation.speed(part));
            out.arm = Math.max(0, g.arm - part) / 10;
            out.fall = g.deathTime > 0 ? Math.min(1, (g.deathTime + part) / 20) : 0;
            out.shake = g.hurtTime > 0 ? (float) Math.sin(g.hurtTime * 2) * 4 : 0;
            out.awake = g.awake();
        }
        private static void part(net.minecraft.client.renderer.item.ItemStackRenderState item, Pose s, PoseStack pose, SubmitNodeCollector out, float x, float y, float turn) {
            pose.pushPose();
            pose.translate(x / 16, y / 16, 0);
            pose.rotateDegrees(Axis.XP, turn);
            item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
            pose.popPose();
        }
        @Override public void submit(Pose s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
            pose.pushPose();
            pose.rotateDegrees(Axis.YP, 180 - s.yaw);
            pose.rotateDegrees(Axis.ZP, s.fall * 90 + s.shake);
            float step = (float) Math.sin(s.walk * .7f) * 35 * s.pace, down = s.awake ? 0 : -1.2f;   // with no power it slumps
            part(s.parts[0], s, pose, out, 0, 16 + down, s.awake ? 0 : -14);
            for (int side = -1; side < 2; side += 2) {
                part(s.parts[1], s, pose, out, side * 8.4f, 20 + down, step * side + s.arm * s.arm * 110 + (s.awake ? 0 : 12));
                part(s.parts[2], s, pose, out, side * 3.2f, 8, -step * side);
            }
            pose.popPose();
            super.submit(s, pose, out, camera);
        }
    }

    /** A Xenari: a slender body whose head follows what it looks at, long arms and long legs. */
    private static final class Visitor extends EntityRenderer<Xenari, Visitor.Pose> {
        private static final String[] NAMES = {"body", "head", "arm", "leg"};
        static final class Pose extends net.minecraft.client.renderer.entity.state.EntityRenderState {
            final net.minecraft.client.renderer.item.ItemStackRenderState[] parts = {new net.minecraft.client.renderer.item.ItemStackRenderState(), new net.minecraft.client.renderer.item.ItemStackRenderState(), new net.minecraft.client.renderer.item.ItemStackRenderState(), new net.minecraft.client.renderer.item.ItemStackRenderState()};
            float yaw, look, nod, walk, pace, fall, breath;
        }
        private final ItemModelResolver models;
        private final ItemStack[] parts = new ItemStack[4];
        Visitor(EntityRendererProvider.Context c) { super(c); models = c.getItemModelResolver(); shadowRadius = .35f; }
        @Override public Pose createRenderState() { return new Pose(); }
        @Override public void extractRenderState(Xenari g, Pose out, float part) {
            super.extractRenderState(g, out, part);
            for (int i = 0; i < 4; i++) {
                if (parts[i] == null) { parts[i] = new ItemStack(Science.PART.get()); parts[i].set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eternia", "xenari_" + NAMES[i])); }
                models.updateForNonLiving(out.parts[i], parts[i], ItemDisplayContext.NONE, g);
            }
            out.yaw = net.minecraft.util.Mth.rotLerp(part, g.yBodyRotO, g.yBodyRot);
            out.look = Math.clamp(net.minecraft.util.Mth.wrapDegrees(net.minecraft.util.Mth.rotLerp(part, g.yHeadRotO, g.yHeadRot) - out.yaw), -75, 75);
            out.nod = g.getXRot(part);
            out.walk = g.walkAnimation.position(part);
            out.pace = Math.min(1, g.walkAnimation.speed(part));
            out.fall = g.deathTime > 0 ? Math.min(1, (g.deathTime + part) / 20) : 0;
            out.breath = (float) Math.sin((g.tickCount + part) * .07f);
        }
        private static void part(net.minecraft.client.renderer.item.ItemStackRenderState item, Pose s, PoseStack pose, SubmitNodeCollector out, float x, float y, float turn, float side, float tilt) {
            pose.pushPose();
            pose.translate(x / 16, y / 16, 0);
            pose.rotateDegrees(Axis.YP, turn);
            pose.rotateDegrees(Axis.XP, side);
            pose.rotateDegrees(Axis.ZP, tilt);
            item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, s.outlineColor);
            pose.popPose();
        }
        @Override public void submit(Pose s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
            pose.pushPose();
            pose.rotateDegrees(Axis.YP, 180 - s.yaw);
            pose.rotateDegrees(Axis.ZP, s.fall * 90);
            float step = (float) Math.sin(s.walk * .6f) * 30 * s.pace, lift = s.breath * .15f;
            part(s.parts[0], s, pose, out, 0, 21 + lift, 0, 0, 0);
            part(s.parts[1], s, pose, out, 0, 28.5f + lift, -s.look, -s.nod, 0);
            for (int side = -1; side < 2; side += 2) {
                part(s.parts[2], s, pose, out, side * 4.2f, 26 + lift, 0, step * side, side * (4 + s.breath));
                part(s.parts[3], s, pose, out, side * 1.8f, 16, 0, -step * side, 0);
            }
            pose.popPose();
            super.submit(s, pose, out, camera);
        }
    }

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
