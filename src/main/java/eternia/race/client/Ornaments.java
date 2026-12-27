package eternia.race.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.Identifier;

final class Ornaments {
    static final Identifier SHEET = HalfDragonClient.id("textures/entity/ornaments.png");
    static LayerDefinition create() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var bows = root.addOrReplaceChild("style1",CubeListBuilder.create(),PartPose.ZERO);
        var band = root.addOrReplaceChild("style2",CubeListBuilder.create()
            .texOffs(0,16).addBox(-4.6f,-6.7f,-4.7f,9.2f,.8f,.6f)
            .texOffs(32,16).addBox(-.7f,-7,-5,1.4f,1.8f,.7f),PartPose.ZERO);
        for (int s : new int[]{-1,1}) {
            bows.addOrReplaceChild("bow"+s,CubeListBuilder.create()
                .texOffs(0,0).addBox(-.55f,-1,-2,1.1f,2,4)
                .texOffs(16,0).addBox(-.45f,.7f,-.6f,.9f,4,1.2f)
                .texOffs(0,16).addBox(-.8f,-.6f,-.6f,1.6f,1.2f,1.2f),
                PartPose.offsetAndRotation(s*4.7f,-4.8f,2,.24f,0,-s*.1f));
            band.addOrReplaceChild("temple"+s,CubeListBuilder.create().texOffs(0,16)
                .addBox(-.35f,0,0,.7f,.8f,8.6f),PartPose.offset(s*4.35f,-6.7f,-4.3f));
        }
        for (int bit : new int[]{4,8}) {
            var horns=root.addOrReplaceChild("style"+bit,CubeListBuilder.create(),PartPose.ZERO);
            for (int s : new int[]{-1,1}) {
                int u=bit==4?0:32;
                var base=horns.addOrReplaceChild("horn"+s,CubeListBuilder.create().texOffs(u,32)
                    .addBox(-1,-3,-1,2,3,2),PartPose.offsetAndRotation(s*3.4f,-7,-1,bit==4?-.2f:-.8f,0,s*.68f));
                base.addOrReplaceChild("tip",CubeListBuilder.create().texOffs(u+12,32)
                    .addBox(-.55f,-3,-.55f,1.1f,3,1.1f),PartPose.offsetAndRotation(0,-2.6f,0,.42f,0,-s*(bit==4?.95f:.55f)));
            }
        }
        return LayerDefinition.create(mesh,64,64);
    }
}
