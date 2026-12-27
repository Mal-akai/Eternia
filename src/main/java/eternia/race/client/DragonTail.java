package eternia.race.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A dragon tail for player-shaped bodies: six tapering segments with spines and a blade, drawn in the space of the
 * body part. Its pixels are part of the 96x96 half-dragon sheet (tools/generate_half_dragon.py).
 */
public final class DragonTail {
    private static final int TAIL = 6;
    private static final int[][] TAIL_BOX = {{4, 4, 5}, {4, 4, 5}, {3, 3, 5}, {3, 3, 5}, {2, 2, 5}, {1, 1, 4}};
    private static final int[][] TAIL_UV = {{0, 57}, {18, 57}, {36, 57}, {52, 57}, {68, 57}, {82, 57}};

    private final ModelPart[] tail = new ModelPart[TAIL];

    /** Finds the parts that {@link #shape} added. */
    public DragonTail(ModelPart root) {
        ModelPart at = root;
        for (int i = 0; i < TAIL; i++) { at = at.getChild("tail" + i); tail[i] = at; }
    }

    public void visible(boolean on) { tail[0].visible = on; }

    /** Adds the tail to a model whose texture is the half-dragon sheet. */
    public static void shape(PartDefinition root) {
        PartDefinition at = root;
        for (int i = 0; i < TAIL; i++) {
            int[] b = TAIL_BOX[i], uv = TAIL_UV[i];
            var cubes = CubeListBuilder.create().texOffs(uv[0], uv[1]).addBox(-b[0] / 2f, -b[1] / 2f, -.5f, b[0], b[1], b[2]);
            if (i < TAIL - 1) cubes.texOffs(i * 12, 66).addBox(0, -b[1] / 2f - 2, -.5f, 0, 2, 5);   // spines along the top
            else cubes.texOffs(60, 66).addBox(-3.5f, 0, .5f, 7, 0, 8);                               // the blade at the tip
            at = at.addOrReplaceChild("tail" + i, cubes, i == 0 ? PartPose.offset(0, 10.5f, 1.2f) : PartPose.offset(0, 0, TAIL_BOX[i - 1][2] - 1f));
        }
    }

    private static float deg(float d) { return d * Mth.DEG_TO_RAD; }

    public void pose(HalfDragonModel.Pose p) {
        // Rest: down from the hips, sweeping back and up toward the tip. Flat: stretched out behind (swimming, gliding).
        float[] rest = {-58, 6, 13, 17, 17, 14};
        float stiff = 1 - p.flat();
        for (int i = 0; i < TAIL; i++) {
            float bend = p.seated() ? (i == 0 ? -12 : 3) : rest[i] * stiff + (i == 0 ? -78 * p.flat() : 0);
            float lift = i == 0 ? p.lean() * 26 * stiff : -p.lean() * 4 * stiff;
            float nod = Mth.sin(p.time() * .06f - i * .5f) * 2f + Mth.sin(p.time() * .42f - i * .6f) * 4f * p.flap();
            tail[i].xRot = deg(bend + lift + nod);
            float idle = Mth.sin(p.time() * .055f - i * .55f) * (2.5f + i), stride = Mth.sin(p.walkPos() * .6662f - i * .5f) * p.walkSpeed() * 8;
            tail[i].yRot = deg(idle + stride + p.sway() * (3 + i) + p.sweep() * (i == 0 ? 105 : 9));
        }
    }
}
