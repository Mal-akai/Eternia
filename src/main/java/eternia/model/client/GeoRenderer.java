package eternia.model.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import eternia.model.*;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws any {@link Animated} entity with Eternia's model engine (replaces GeckoLib's renderer).
 *
 * Each frame: the entity picks its animation, the animator builds the pose, the rig solves bone matrices,
 * and the baked mesh is submitted as custom geometry with the entity texture. One animator per entity,
 * kept only while the entity is loaded on this client.
 */
public class GeoRenderer<E extends Entity & Animated> extends EntityRenderer<E, GeoRenderer.State> {

    public static class State extends LivingEntityRenderState {
        Mesh mesh, shine;       // the whole model, and the quads that glow
        float[] bones;          // 12 floats per bone, copied this frame (rendering may run later)
        Identifier texture;
        Identifier glow;        // null unless the entity has a glow texture
        float modelScale = 1f;
        Map<Identifier, boolean[]> borrowed = Map.of();   // bones drawn with another texture, by texture
        boolean[] own;          // bones drawn with the entity's texture; null for all

        float veil;             // how thick the dust round it is
        Vec3 back = Vec3.ZERO;  // where the dust trails
        Vec3[] eyes;            // left, right, and which way it looks
        final net.minecraft.client.renderer.item.ItemStackRenderState held = new net.minecraft.client.renderer.item.ItemStackRenderState();
        final float[] mouth = new float[3];

        void pose(String ns, String name, GeoModel model, Rig rig) {
            int n = model.bones.size();
            bones = new float[n * 12];
            for (int b = 0; b < n; b++) rig.matrix(b, bones, b * 12);
            mesh = Assets.mesh(ns, name);
        }
    }

    /** What a posed model fills when it stands turned by so many degrees: left, right, bottom and top, in blocks from its feet. */
    public static float[] outline(State state, float turned) {
        float[] out = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE}, d = state.mesh.data, m = state.bones;
        float c = (float) Math.cos(Math.toRadians(turned)) * state.modelScale, s = (float) Math.sin(Math.toRadians(turned)) * state.modelScale;
        for (int b = 0; b < state.mesh.start.length - 1; b++) for (int p = state.mesh.start[b] * Mesh.QUAD, o = b * 12; p < state.mesh.start[b + 1] * Mesh.QUAD; p += Mesh.QUAD) for (int v = p; v < p + 20; v += 5) {
            float x = m[o] * d[v] + m[o + 1] * d[v + 1] + m[o + 2] * d[v + 2] + m[o + 3], y = m[o + 4] * d[v] + m[o + 5] * d[v + 1] + m[o + 6] * d[v + 2] + m[o + 7], z = m[o + 8] * d[v] + m[o + 9] * d[v + 1] + m[o + 10] * d[v + 2] + m[o + 11];
            float side = x * c + z * s, up = y * state.modelScale;
            out[0] = Math.min(out[0], side); out[1] = Math.max(out[1], side); out[2] = Math.min(out[2], up); out[3] = Math.max(out[3], up);
        }
        return out;
    }

    private static final class Instance {
        final GeoModel model;
        final Animator animator; final Animator.Layer body, head; final Pose pose; final Rig rig;
        Instance(GeoModel model, Map<String, GeoAnimation> anims) {
            this.model = model;
            animator = new Animator(model, anims); body = animator.layer("body", 5); head = animator.layer("head", 5); pose = new Pose(model); rig = new Rig(model);
        }
    }

    private final Map<E, Instance> instances = new WeakHashMap<>();
    /** For each model with borrowed textures: which bones use which. The null key holds the bones left over. */
    private final Map<String, Map<Identifier, boolean[]>> skins = new java.util.HashMap<>();
    private int smokeFrames;
    private final net.minecraft.client.renderer.item.ItemModelResolver items;

    public GeoRenderer(EntityRendererProvider.Context context, float shadowRadius) {
        super(context);
        this.shadowRadius = shadowRadius;
        items = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(E entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        String ns = entity.modelNamespace(), name = entity.modelName();
        GeoModel model = Assets.model(ns, name);
        Instance in = instances.get(entity);
        // A creature can change its model while you watch, and bones of the old one would pull the new one out of shape.
        if (in == null || in.model != model) instances.put(entity, in = new Instance(model, Assets.animations(ns, entity.animationName())));
        float ticks = entity.tickCount + partialTicks;
        entity.animate(in.body, ticks);
        entity.animateHead(in.head, ticks);
        in.animator.pose(in.pose, ticks);
        entity.bend(in.pose, partialTicks);
        in.rig.solve(in.pose);
        entity.posed(model, in.rig, partialTicks);
        state.pose(ns, name, model, in.rig);
        state.texture = Identifier.fromNamespaceAndPath(ns, entity.texturePath());
        state.glow = entity.glowPath() == null ? null : Identifier.fromNamespaceAndPath(ns, entity.glowPath());
        state.shine = state.glow == null ? null : shine(ns + ":" + name, state.mesh, state.glow);
        var skin = skins.computeIfAbsent(name, k -> skins(entity, model));
        state.own = skin.isEmpty() ? null : skin.get(null);
        state.borrowed = skin;
        state.modelScale = entity.modelScale();
        state.veil = entity.veil(partialTicks);
        if (state.veil > 0) veil(entity, state, model, in.rig);
        int jaw = entity.held().isEmpty() ? -1 : model.indexOf("jaw");
        if (jaw < 0) state.held.clear();
        else {
            items.updateForNonLiving(state.held, entity.held(), net.minecraft.world.item.ItemDisplayContext.GROUND, entity);
            float[] at = model.bones.get(jaw).pivot(); in.rig.locate(jaw, at[0], at[1] - 1, at[2] - 5.5f, state.mouth);
        }
        if (entity instanceof LivingEntity l) {
            state.bodyRot = Mth.rotLerp(partialTicks, l.yBodyRotO, l.yBodyRot);
            state.deathTime = l.deathTime > 0 && !entity.ownDeath() ? l.deathTime + partialTicks : 0;
            state.hasRedOverlay = l.hurtTime > 0 || l.deathTime > 0 && !entity.ownDeath();
        } else state.bodyRot = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
        state.bodyRot = entity.facing(state.bodyRot, partialTicks);
    }

    /** Wings, necks and tails reach far past the hit box, so a big creature must not vanish when only those are on screen. */
    @Override
    protected AABB getBoundingBoxForCulling(E entity, float partialTicks) {
        float far = REACH.computeIfAbsent(entity.modelNamespace() + ":" + entity.modelName(), k -> Assets.mesh(entity.modelNamespace(), entity.modelName()).reach()) * entity.modelScale();
        var box = super.getBoundingBoxForCulling(entity, partialTicks);
        return box.minmax(AABB.ofSize(box.getBottomCenter(), far * 2, far * 2, far * 2));
    }
    private static final Map<String, Float> REACH = new java.util.concurrent.ConcurrentHashMap<>();

    /** The few quads with shining pixels. The glow is drawn sorted by distance, which is slow for a whole dragon. */
    static Mesh shine(String model, Mesh mesh, Identifier glow) {
        return SHINE.computeIfAbsent(model + " " + glow, k -> {
            try (var in = net.minecraft.client.Minecraft.getInstance().getResourceManager().open(glow); var art = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                int w = art.getWidth(), h = art.getHeight();
                return mesh.only(uv -> {
                    float u0 = Math.min(uv[0], uv[4]) * w, u1 = Math.max(uv[0], uv[4]) * w, v0 = Math.min(uv[1], uv[5]) * h, v1 = Math.max(uv[1], uv[5]) * h;
                    for (int y = Math.max(0, (int) v0); y < Math.min(h, Math.ceil(v1)); y++) for (int x = Math.max(0, (int) u0); x < Math.min(w, Math.ceil(u1)); x++)
                        if (art.getPixel(x, y) >>> 24 != 0) return true;
                    return false;
                });
            } catch (java.io.IOException missing) { return mesh; }
        });
    }
    private static final Map<String, Mesh> SHINE = new java.util.concurrent.ConcurrentHashMap<>();
    /** A resource pack may light other pixels. */
    public static void forget() { SHINE.clear(); }

    /** Empty when the whole model wears the entity's own texture, as nearly all do. */
    private static Map<Identifier, boolean[]> skins(Animated entity, GeoModel model) {
        var out = new java.util.HashMap<Identifier, boolean[]>();
        int n = model.bones.size();
        for (int b = 0; b < n; b++) {
            String t = entity.boneTexture(model.bones.get(b).name());
            out.computeIfAbsent(t == null ? null : Identifier.parse(t), k -> new boolean[n])[b] = true;
        }
        return out.size() == 1 && out.containsKey(null) ? Map.of() : out;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.mesh == null) return;
        if (eternia.dev.Smoke.ACTIVE && ++smokeFrames == 60)
            eternia.dev.Smoke.LOG.info("Eternia smoke: drew {} for 60 frames ({} quads)", state.texture, state.mesh.quads());
        draw(state, poseStack, collector);
        if (state.veil > 0) eternia.vfx.DustVeil.draw(collector, poseStack, state.ageInTicks, state.veil, state.boundingBoxWidth, state.boundingBoxHeight, state.lightCoords,
            state.back, camera.pos.subtract(state.x, state.y, state.z), state.eyes);
        super.submit(state, poseStack, collector, camera);
    }

    /** Everything the dust needs, turned the way the creature stands but measured from its feet in the world's directions. */
    private void veil(E entity, State state, GeoModel model, Rig rig) {
        state.back = new Vec3(entity.xo - entity.getX(), 0, entity.zo - entity.getZ()).scale(5);
        int head = model.indexOf("head"); float[] eye = entity.eye(); state.eyes = null;
        if (head < 0 || eye == null) return;
        float yaw = (float) Math.toRadians(180f - (entity instanceof LivingEntity l ? l.yBodyRot : entity.getYRot())); float[] at = new float[3];
        Vec3[] out = new Vec3[3];
        for (int i = 0; i < 3; i++) {
            rig.locate(head, i == 0 ? eye[0] : i == 1 ? -eye[0] : 0, eye[1], eye[2] - (i == 2 ? 16 : 0), at);
            out[i] = new Vec3(at[0], at[1], at[2]).scale(state.modelScale).yRot(yaw);
        }
        out[2] = out[2].subtract(out[0].add(out[1]).scale(.5)).normalize(); state.eyes = out;
    }

    /** Only the model, without a name tag: also for creatures that are drawn in place of something else ({@link GeoPuppet}). */
    static void draw(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        poseStack.pushPose();
        poseStack.rotate(Axis.YP, (float) Math.toRadians(180f - state.bodyRot));
        if (state.deathTime > 0) {
            float fall = Math.min(1f, (float) Math.sqrt((state.deathTime - 1f) / 20f * 1.6f));
            poseStack.rotate(Axis.ZP, (float) Math.toRadians(fall * 90f));
        }
        poseStack.scale(state.modelScale, state.modelScale, state.modelScale);
        final Mesh mesh = state.mesh, shine = state.shine;
        final float[] m = state.bones;
        final boolean[] own = state.own;
        final int light = state.lightCoords;
        final boolean hidden = state.veil > .7f;
        final int overlay = OverlayTexture.pack(0f, state.hasRedOverlay);
        if (!hidden) collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(state.texture), (pose, buffer) -> draw(mesh, m, own, pose, buffer, light, overlay));
        state.borrowed.forEach((texture, bones) -> {
            if (texture != null && !hidden) collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, buffer) -> draw(mesh, m, bones, pose, buffer, light, overlay));
        });
        if (!state.held.isEmpty() && !hidden) {
            poseStack.pushPose();
            poseStack.translate(state.mouth[0], state.mouth[1] - .15f, state.mouth[2]);
            poseStack.scale(1.3f, 1.3f, 1.3f);
            state.held.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
        if (state.glow != null && !hidden)
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucentEmissive(state.glow), (pose, buffer) -> draw(shine, m, own, pose, buffer, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
        poseStack.popPose();
    }

    /** One bone of a model as it was sculpted, for things people wear. */
    public static void bone(Mesh mesh, int bone, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        float[] d = mesh.data;
        for (int p = mesh.start[bone] * Mesh.QUAD; p < mesh.start[bone + 1] * Mesh.QUAD; p += Mesh.QUAD) for (int v = p; v < p + 20; v += 5)
            buffer.addVertex(pose, d[v], d[v + 1], d[v + 2]).setColor(-1).setUv(d[v + 3], d[v + 4]).setOverlay(overlay).setLight(light).setNormal(pose, d[p + 20], d[p + 21], d[p + 22]);
    }

    private static void draw(Mesh mesh, float[] m, boolean[] only, PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        float[] d = mesh.data;
        int bones = mesh.start.length - 1;
        for (int b = 0; b < bones; b++) {
            if (only != null && !only[b]) continue;
            int o = b * 12;
            float m00 = m[o], m01 = m[o + 1], m02 = m[o + 2], m03 = m[o + 3];
            float m10 = m[o + 4], m11 = m[o + 5], m12 = m[o + 6], m13 = m[o + 7];
            float m20 = m[o + 8], m21 = m[o + 9], m22 = m[o + 10], m23 = m[o + 11];
            for (int q = mesh.start[b]; q < mesh.start[b + 1]; q++) {
                int p = q * Mesh.QUAD;
                float nx = d[p + 20], ny = d[p + 21], nz = d[p + 22];
                float tx = m00 * nx + m01 * ny + m02 * nz, ty = m10 * nx + m11 * ny + m12 * nz, tz = m20 * nx + m21 * ny + m22 * nz;
                float len = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
                if (len > 1e-6f) { tx /= len; ty /= len; tz /= len; }
                for (int k = 0; k < 4; k++) {
                    int v = p + k * 5;
                    float x = d[v], y = d[v + 1], z = d[v + 2];
                    buffer.addVertex(pose, m00 * x + m01 * y + m02 * z + m03, m10 * x + m11 * y + m12 * z + m13, m20 * x + m21 * y + m22 * z + m23)
                        .setColor(-1).setUv(d[v + 3], d[v + 4]).setOverlay(overlay).setLight(light).setNormal(pose, tx, ty, tz);
                }
            }
        }
    }
}
