package eternia.race.client;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;

/**
 * A half-dragon's wings and tail: original Eternia model, one texture pixel per model pixel like Minecraft's own mobs.
 * It is drawn in the space of the player's body part, so it leans and crouches with them.
 * <p>
 * Each wing is an arm, a forearm and three fingers with flat membranes between them. Folding turns the bones and
 * shortens the membranes, so the closed wing hangs down the back like a cloak. The texture layout is shared with
 * tools/generate_half_dragon.py: change both together.
 */
public final class HalfDragonModel extends Model<AvatarRenderState> {
    public static final int TEX_W = 96, TEX_H = 96;

    /** Everything the pose depends on. Amounts run 0 to 1; time is in ticks. */
    public record Pose(float open, float flap, float time, float walkPos, float walkSpeed, float lean, float sway, float flat, boolean seated) {
        public static final Pose REST = new Pose(0, 0, 0, 0, 0, 0, 0, 0, false);
    }

    static final int TAIL = 6;
    private static final int[][] TAIL_BOX = {{4, 4, 5}, {4, 4, 5}, {3, 3, 5}, {3, 3, 5}, {2, 2, 5}, {1, 1, 4}};
    private static final int[][] TAIL_UV = {{0, 57}, {18, 57}, {36, 57}, {52, 57}, {68, 57}, {82, 57}};

    private final ModelPart wings;
    private final Wing left, right;
    private final ModelPart[] tail = new ModelPart[TAIL];

    private record Wing(int side, ModelPart root, ModelPart arm, ModelPart forearm, ModelPart claw, ModelPart armSkin, ModelPart forearmSkin,
                        ModelPart[] fingers, ModelPart[] skins) {}

    public HalfDragonModel(ModelPart root) {
        super(root, RenderTypes::entityCutoutCull);
        wings = root.getChild("wings");
        left = wing(wings, "left", 1);
        right = wing(wings, "right", -1);
        ModelPart at = root;
        for (int i = 0; i < TAIL; i++) { at = at.getChild("tail" + i); tail[i] = at; }
    }

    private static Wing wing(ModelPart wings, String name, int side) {
        var root = wings.getChild(name);
        var arm = root.getChild("arm");
        var forearm = arm.getChild("forearm");
        var fingers = new ModelPart[3];
        var skins = new ModelPart[2];
        for (int i = 0; i < 3; i++) fingers[i] = forearm.getChild("finger" + i);
        for (int i = 0; i < 2; i++) skins[i] = fingers[i].getChild("skin");
        return new Wing(side, root, arm, forearm, forearm.getChild("claw"), arm.getChild("skin"), forearm.getChild("skin"), fingers, skins);
    }

    // ---- shape --------------------------------------------------------------------------------------------------

    public static LayerDefinition createLayer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var wings = root.addOrReplaceChild("wings", CubeListBuilder.create(), PartPose.ZERO);
        shapeWing(wings, "left", 1);
        shapeWing(wings, "right", -1);
        PartDefinition at = root;
        for (int i = 0; i < TAIL; i++) {
            int[] b = TAIL_BOX[i], uv = TAIL_UV[i];
            var cubes = CubeListBuilder.create().texOffs(uv[0], uv[1]).addBox(-b[0] / 2f, -b[1] / 2f, -.5f, b[0], b[1], b[2]);
            if (i < TAIL - 1) cubes.texOffs(i * 12, 66).addBox(0, -b[1] / 2f - 2, -.5f, 0, 2, 5);   // spines along the top
            else cubes.texOffs(60, 66).addBox(-3.5f, 0, .5f, 7, 0, 8);                               // the blade at the tip
            at = at.addOrReplaceChild("tail" + i, cubes, i == 0 ? PartPose.offset(0, 10.5f, 1.2f) : PartPose.offset(0, 0, TAIL_BOX[i - 1][2] - 1f));
        }
        return LayerDefinition.create(mesh, TEX_W, TEX_H);
    }

    /** The left wing reaches toward +x; the right one is its mirror image and uses the same pixels. */
    private static void shapeWing(PartDefinition wings, String name, int s) {
        var root = wings.addOrReplaceChild(name, box(s, 60, 0, -1.5f, -1.5f, -1, 3, 4, 2), PartPose.offset(s * 2, 2.5f, 2.4f));
        var arm = root.addOrReplaceChild("arm", box(s, 0, 0, 0, -1, -1, 9, 2, 2), PartPose.offset(0, 0, .3f));
        arm.addOrReplaceChild("skin", box(s, 0, 8, 0, 0, 0, 9, 13, 0), PartPose.offset(0, 0, .15f));
        var forearm = arm.addOrReplaceChild("forearm", box(s, 24, 0, -.5f, -1, -1, 12, 2, 2), PartPose.offset(s * 8.5f, 0, .02f));
        forearm.addOrReplaceChild("skin", box(s, 20, 8, 0, 0, 0, 12, 16, 0), PartPose.offset(0, 0, -.1f));
        forearm.addOrReplaceChild("claw", box(s, 72, 0, -.5f, -3.5f, -.5f, 1, 3, 1), PartPose.offsetAndRotation(s * 11, 0, 0, 0, 0, s * .45f));
        int[] length = {19, 18, 15};
        for (int i = 0; i < 3; i++) {
            var finger = forearm.addOrReplaceChild("finger" + i, box(s, 0, 42 + i * 3, 0, -.5f, -.5f, length[i], 1, 1), PartPose.offset(s * 11, 0, .05f * (i + 1)));
            if (i < 2) finger.addOrReplaceChild("skin", box(s, i * 40, 27, 0, 0, 0, length[i], 13, 0), PartPose.offset(0, 0, .05f + .06f * i));
        }
    }

    private static CubeListBuilder box(int side, int u, int v, float x, float y, float z, int w, int h, int d) {
        var b = CubeListBuilder.create().texOffs(u, v);
        return side > 0 ? b.addBox(x, y, z, w, h, d) : b.mirror().addBox(-x - w, y, z, w, h, d);
    }

    // ---- pose ---------------------------------------------------------------------------------------------------

    @Override public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        var look = state.getRenderData(HalfDragonClient.LOOK);
        if (look == null) return;
        wings.visible = look.wings();
        pose(look.pose());
    }

    private static float deg(float d) { return d * Mth.DEG_TO_RAD; }

    /** Applies a pose on top of the rest position. */
    public void pose(Pose p) {
        pose(left, p);
        pose(right, p);
        tail(p);
    }

    private static void pose(Wing w, Pose p) {
        float o = p.open * p.open * (3 - 2 * p.open), s = w.side;
        // Beat: the stroke starts at the shoulder and reaches the fingers later, so the wing tip trails.
        float phase = p.time * .42f;
        float beat = Mth.sin(phase) * p.flap, late = Mth.sin(phase - .9f) * p.flap, last = Mth.sin(phase - 1.6f) * p.flap;
        float breath = Mth.sin(p.time * .07f) * (1 - p.flap);
        // Root: how far the whole wing swings back from the plane of the shoulders.
        w.root.yRot = -s * deg(Mth.lerp(o, 22 + breath * 1.5f + p.lean * 6, 18 + beat * 30 + breath * 3));
        w.root.xRot = deg(Mth.lerp(o, 9 + p.lean * 16 + p.walkSpeed * 5, 4));
        // Bones, as angles in the plane of the wing: 0 points straight out to the side, positive turns down.
        w.arm.zRot = s * deg(Mth.lerp(o, -62 + breath, -34 + beat * 16 + breath * 2));
        w.forearm.zRot = s * deg(Mth.lerp(o, 138 - breath, 22 + late * 12));
        float[] shut = {14, 28, 44}, spread = {6, 48, 90};
        for (int i = 0; i < 3; i++) {
            w.fingers[i].zRot = s * deg(Mth.lerp(o, shut[i], spread[i] + last * (10 - i * 3)));
            w.fingers[i].yRot = -s * deg(Mth.lerp(o, 12 - i * 3, late * 10 + 4));
        }
        w.claw.zRot = s * Mth.lerp(o, 1.35f, .45f);
        w.armSkin.yScale = Mth.lerp(o, .1f, 1);
        w.forearmSkin.yScale = Mth.lerp(o, .46f, 1);
        for (var skin : w.skins) skin.yScale = Mth.lerp(o, .8f, 1);
    }

    private void tail(Pose p) {
        // Rest: down from the hips, sweeping back and up toward the tip. Flat: stretched out behind (swimming, gliding).
        float[] rest = {-58, 6, 13, 17, 17, 14};
        float stiff = 1 - p.flat;
        for (int i = 0; i < TAIL; i++) {
            float bend = p.seated ? (i == 0 ? -12 : 3) : rest[i] * stiff + (i == 0 ? -78 * p.flat : 0);
            float lift = i == 0 ? p.lean * 26 * stiff : -p.lean * 4 * stiff;
            float nod = Mth.sin(p.time * .06f - i * .5f) * 2f + Mth.sin(p.time * .42f - i * .6f) * 4f * p.flap;
            tail[i].xRot = deg(bend + lift + nod);
            float idle = Mth.sin(p.time * .055f - i * .55f) * (2.5f + i), stride = Mth.sin(p.walkPos * .6662f - i * .5f) * p.walkSpeed * 8;
            tail[i].yRot = deg(idle + stride + p.sway * (3 + i));
        }
    }
}
