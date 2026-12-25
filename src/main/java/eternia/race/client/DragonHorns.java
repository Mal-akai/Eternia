package eternia.race.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * A pair of horns that sweep back from the brow and turn up at the tips, drawn in the space of the head part. They are
 * long enough to stand clear of a helmet. Pixels are on the 96x96 half-dragon sheet (tools/generate_half_dragon.py).
 */
final class DragonHorns {
    private DragonHorns() {}

    static LayerDefinition createLayer() {
        var mesh = new MeshDefinition();
        horn(mesh.getRoot(), "left", 1);
        horn(mesh.getRoot(), "right", -1);
        return LayerDefinition.create(mesh, HalfDragonModel.TEX_W, HalfDragonModel.TEX_H);
    }

    private static void horn(PartDefinition head, String name, int s) {
        var base = head.addOrReplaceChild(name, cube(s, 0, 2, 4, .1f), PartPose.offsetAndRotation(s * 2.9f, -7, -1.6f, -.95f, 0, s * .42f));
        var middle = base.addOrReplaceChild("middle", cube(s, 10, 2, 4, -.25f), PartPose.offsetAndRotation(0, -3.4f, 0, -.3f, 0, s * .08f));
        middle.addOrReplaceChild("tip", cube(s, 20, 1, 5, .18f), PartPose.offsetAndRotation(0, -3.2f, 0, .5f, 0, -s * .25f));
    }

    /** One piece of horn, standing on its joint. */
    private static CubeListBuilder cube(int s, int u, int wide, int tall, float grow) {
        var b = CubeListBuilder.create().texOffs(u, 76);
        return (s > 0 ? b : b.mirror()).addBox(-wide / 2f, -tall, -wide / 2f, wide, tall, wide, new CubeDeformation(grow));
    }
}
