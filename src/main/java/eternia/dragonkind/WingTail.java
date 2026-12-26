package eternia.dragonkind;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The tail of a worn Dragonkind wing set: a heavier, crested relative of the half-dragon's own tail, fixed to the
 * wings' spine by a bone plate. Drawn in the space of the player's body part. The texture layout is shared with
 * tools/generate_wing_suits.py: change both together.
 */
final class WingTail extends Model<AvatarRenderState> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(Identifier.fromNamespaceAndPath(Dragonkind.ID, "wing_tail"), "main");

    /**
     * Everything the pose depends on. Amounts run 0 to 1 and time is in ticks. {@code flat} stretches the tail out
     * behind (gliding, swimming), {@code beat} follows the wings, {@code brake} drops it like a rudder, {@code wrap}
     * curls it around the wearer, and {@code sway} bends it sideways (negative left).
     */
    record Pose(float time, float walkPos, float walkSpeed, float lean, float sway, float flat, float beat, float phase,
                float brake, float wrap, boolean seated, String set) {}

    private static final int[][] BOX = {{6, 5, 6}, {5, 5, 6}, {5, 4, 6}, {4, 4, 5}, {3, 3, 5}, {3, 3, 5}, {2, 2, 5}, {1, 1, 4}};
    private static final int[][] UV = {{0, 0}, {24, 0}, {46, 0}, {68, 0}, {0, 11}, {16, 11}, {32, 11}, {46, 11}};
    private static final int[] CREST = {3, 3, 3, 3, 2, 2, 1};
    /** Standing: down from the hips, then back and up, so the tip stays clear of the ground. */
    private static final float[] REST = {-52, 6, 9, 12, 13, 12, 10, 8};

    /** Wings wrapped: the tail levels out at the knees and curls around the closed wings. */
    private static final float[] AROUND = {-46, 20, 20, 6, 0, 0, 0, 0}, CURL = {78, 14, 20, 24, 25, 25, 25, 22};

    private static final String[] TIPS = {"blade", "rattle", "sac", "gems", "sting"};

    private final ModelPart[] parts = new ModelPart[BOX.length];

    WingTail(ModelPart root) {
        super(root, RenderTypes::entityCutout);
        ModelPart at = root;
        for (int i = 0; i < parts.length; i++) { at = at.getChild("tail" + i); parts[i] = at; }
    }

    static LayerDefinition createLayer() {
        var mesh = new MeshDefinition();
        var at = mesh.getRoot();
        at.addOrReplaceChild("plate", CubeListBuilder.create().texOffs(0, 20).addBox(-3.5f, -3, -1, 7, 6, 2), PartPose.offset(0, 9.4f, 2.7f));
        for (int i = 0; i < BOX.length; i++) {
            int w = BOX[i][0], h = BOX[i][1], d = BOX[i][2];
            var cubes = CubeListBuilder.create().texOffs(UV[i][0], UV[i][1]).addBox(-w / 2f, -h / 2f, -.5f, w, h, d);
            if (i < CREST.length) cubes.texOffs(i * 13, 29).addBox(0, -h / 2f - CREST[i], -.5f, 0, CREST[i], 6);
            at = at.addOrReplaceChild("tail" + i, cubes, i == 0 ? PartPose.offset(0, 9.8f, 2) : PartPose.offset(0, 0, BOX[i - 1][2] - 1.2f));
        }
        tips(at);
        return LayerDefinition.create(mesh, 96, 64);
    }

    /** What each dragon carries at the end of its tail. Only one is shown; all but the blade share a corner of the sheet. */
    private static void tips(net.minecraft.client.model.geom.builders.PartDefinition end) {
        end.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(0, 40).addBox(-5.5f, 0, 1, 11, 0, 12), PartPose.ZERO);
        // Thunder: the drum rings it beats together.
        var rattle = CubeListBuilder.create().texOffs(36, 56).addBox(-1, -1, 2, 2, 2, 6);
        rattle.texOffs(36, 40).addBox(-3, -3, 2.4f, 6, 6, 2).texOffs(52, 40).addBox(-2.5f, -2.5f, 5, 5, 5, 2).texOffs(66, 40).addBox(-2, -2, 7.4f, 4, 4, 2);
        end.addOrReplaceChild("rattle", rattle, PartPose.ZERO);
        // Acid: a swollen sac of slime with a spine behind it.
        end.addOrReplaceChild("sac", CubeListBuilder.create().texOffs(36, 40).addBox(-2.5f, -2.5f, 2.5f, 5, 5, 6)
            .texOffs(58, 40).addBox(-1, -1, 8.5f, 2, 2, 3).texOffs(68, 40).addBox(-.5f, 2.5f, 5, 1, 3, 1), PartPose.ZERO);
        // Psychic: shards that float after the tail.
        var gems = end.addOrReplaceChild("gems", CubeListBuilder.create(), PartPose.ZERO);
        gems.addOrReplaceChild("large", CubeListBuilder.create().texOffs(36, 40).addBox(-1.5f, -1.5f, 0, 3, 3, 4), PartPose.offsetAndRotation(0, 0, 4.6f, 0, 0, .785f));
        gems.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(50, 40).addBox(-1, -1, 0, 2, 2, 3), PartPose.offsetAndRotation(0, -.6f, 9.6f, 0, 0, .785f));
        gems.addOrReplaceChild("small", CubeListBuilder.create().texOffs(60, 40).addBox(-.5f, -.5f, 0, 1, 1, 2), PartPose.offsetAndRotation(0, -1.4f, 13.4f, 0, 0, .785f));
        // Poison: a scorpion's sting curling back over the tail.
        var sting = end.addOrReplaceChild("sting", CubeListBuilder.create().texOffs(36, 40).addBox(-1.5f, -1.5f, 0, 3, 3, 4), PartPose.offsetAndRotation(0, 0, 2.6f, .7f, 0, 0));
        var bulb = sting.addOrReplaceChild("bulb", CubeListBuilder.create().texOffs(50, 40).addBox(-2, -2, 0, 4, 4, 4), PartPose.offsetAndRotation(0, 0, 3.4f, .9f, 0, 0));
        bulb.addOrReplaceChild("needle", CubeListBuilder.create().texOffs(66, 40).addBox(-.5f, -.5f, 0, 1, 1, 5), PartPose.offsetAndRotation(0, 0, 3.6f, .8f, 0, 0));
    }

    /** Reads the pose from the wings' own frame, so the tail and the wings always agree. */
    static Pose pose(AvatarRenderState state, WingRig.Frame wings, float bank) {
        boolean lying = state.hasPose(net.minecraft.world.entity.Pose.SLEEPING);
        float flat = lying ? 1 : (float) Math.clamp(Math.max(wings.glide() + wings.row(), Math.max(wings.wet(), wings.f() * .4)), 0, 1);
        return new Pose(state.ageInTicks, state.walkAnimationPos, Math.min(1, state.walkAnimationSpeed), Mth.clamp(state.capeLean / 110, 0, 1),
            Mth.clamp(state.capeLean2 / 10 + bank / 25, -2, 2), flat, (float) (wings.f() * (1 - wings.glide())), (float) wings.phase(),
            (float) Math.max(wings.flare(), wings.brake()), (float) wings.guard(), state.isPassenger, wings.affinity());
    }

    @Override public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        // Drawing happens later and this model is shared, so the pose has to come from the wearer's own state.
        var pose = WingLayer.tail(state);
        if (pose != null) apply(pose);
    }

    private static String tip(String set) {
        return switch (set) { case "thunder" -> "rattle"; case "acid" -> "sac"; case "psychic" -> "gems"; case "poison" -> "sting"; default -> "blade"; };
    }

    private void apply(Pose p) {
        for (String name : TIPS) parts[parts.length - 1].getChild(name).visible = name.equals(tip(p.set));
        float wrap = p.wrap * (1 - p.flat);
        for (int i = 0; i < parts.length; i++) {
            float bend = p.seated ? (i == 0 ? -8 : 3) : Mth.lerp(wrap, REST[i], AROUND[i]) * (1 - p.flat) + (i == 0 ? -81 : -1.5f) * p.flat;   // close along the legs, out of the camera's way
            // Running lifts the root and straightens the rest.
            bend += p.lean * (i == 0 ? 24 : -3) * (1 - p.flat);
            // Reared up to stop in the air: the tail swings forward underneath as a rudder.
            bend -= p.brake * (i == 0 ? 14 : 7);
            bend += Mth.sin(p.time * .06f - i * .45f) * 1.6f + Mth.sin(p.phase - i * .5f) * 4f * p.beat;
            float idle = Mth.sin(p.time * .055f - i * .5f) * (2 + i * .7f);
            float stride = Mth.sin(p.walkPos * .6662f - i * .45f) * p.walkSpeed * 6;
            parts[i].xRot = bend * Mth.DEG_TO_RAD;
            parts[i].yRot = (idle + stride + p.sway * (2 + i * .8f) + wrap * CURL[i]) * Mth.DEG_TO_RAD;
        }
    }
}
