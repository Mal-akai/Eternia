package eternia.statue.client;

import eternia.statue.Hero;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** A player's body that holds still, and everything a hero can hold. Where each thing is painted: tools/generate_statues.py. */
final class StatueModel extends Model<StatueModel.Stance> {
    record Stance(Hero.Pose pose, int body) {}
    private static final String[] THINGS = {"skull", "staff", "orb", "banner", "book", "lantern", "sapling"};
    private final ModelPart head, body, rightArm, leftArm, rightLeg, leftLeg, sword, shield;

    StatueModel(ModelPart root) {
        super(root, RenderTypes::entityCutout);
        head = root.getChild("head"); body = root.getChild("body"); rightArm = root.getChild("right_arm"); leftArm = root.getChild("left_arm"); rightLeg = root.getChild("right_leg"); leftLeg = root.getChild("left_leg");
        sword = rightArm.getChild("sword"); shield = leftArm.getChild("shield");
    }
    static LayerDefinition layer(boolean slim) {
        var mesh = PlayerModel.createMesh(CubeDeformation.NONE, slim); var root = mesh.getRoot(); var right = root.getChild("right_arm"); var left = root.getChild("left_arm"); var head = root.getChild("head"); var body = root.getChild("body");
        right.addOrReplaceChild("sword", CubeListBuilder.create().texOffs(72, 4).addBox(-.5f, -2, -.5f, 1, 4, 1).texOffs(72, 0).addBox(-3, -3, -1, 6, 1, 2).texOffs(64, 0).addBox(-1, -17, -.5f, 2, 14, 1).texOffs(76, 4).addBox(-1, 2, -1, 2, 1, 2), PartPose.offset(-1, 9.5f, 0));
        left.addOrReplaceChild("shield", CubeListBuilder.create().texOffs(64, 48).addBox(-4, -5.5f, -3.2f, 8, 11, 1).texOffs(76, 4).addBox(-1, -1, -4, 2, 1, 2), PartPose.offset(1, 7, 0));
        var skull = root.addOrReplaceChild("skull", CubeListBuilder.create().texOffs(64, 20).addBox(-3, -5, -3, 6, 5, 7).texOffs(64, 34).addBox(-2, -3, -9, 4, 3, 6), PartPose.offsetAndRotation(3.4f, 24, -4.6f, 0, 1.25f, 0));
        for (int s : new int[] {-1, 1}) skull.addOrReplaceChild("horn" + s, CubeListBuilder.create().texOffs(90, 20).addBox(-.5f, -.5f, 0, 1, 1, 5), PartPose.offsetAndRotation(s * 2.5f, -4.5f, 2, .5f, s * .45f, 0));
        root.addOrReplaceChild("staff", CubeListBuilder.create().texOffs(124, 0).addBox(-.5f, -28, -.5f, 1, 28, 1), PartPose.offset(-6.2f, 24, -6.2f));
        root.addOrReplaceChild("orb", CubeListBuilder.create().texOffs(94, 0).addBox(-1.5f, -1.5f, -1.5f, 3, 3, 3), PartPose.offsetAndRotation(-6.2f, -6, -6.2f, .6f, .78f, 0));
        root.addOrReplaceChild("banner", CubeListBuilder.create().texOffs(84, 44).addBox(-5.7f, 0, -.5f, 8, 14, 1).texOffs(76, 4).addBox(-7.2f, -1.5f, -1, 2, 1, 2), PartPose.offset(0, -3, -6.2f));
        root.addOrReplaceChild("book", CubeListBuilder.create().texOffs(94, 8).addBox(-4, 0, -6, 8, 1, 6), PartPose.offsetAndRotation(0, 9.2f, -6.2f, .5f, 0, 0));
        root.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(104, 30).addBox(-2, 1, -2, 4, 5, 4).texOffs(72, 4).addBox(-.5f, -1, -.5f, 1, 2, 1), PartPose.offset(-6, -3.5f, -8));
        root.addOrReplaceChild("sapling", CubeListBuilder.create().texOffs(104, 40).addBox(-2.5f, -8, -2.5f, 5, 5, 5).texOffs(72, 4).addBox(-.5f, -3, -.5f, 1, 3, 1).texOffs(94, 0).addBox(-1.5f, 0, -1.5f, 3, 3, 3), PartPose.offset(0, 7.5f, -9.5f));
        for (int s : new int[] {-1, 1}) {
            // Ears are cut from the cheeks, as on the living.
            head.addOrReplaceChild("ear" + s, CubeListBuilder.create().texOffs(9, 12).addBox(-.5f, -1, 0, 1, 2, 5), PartPose.offsetAndRotation(s * 4.3f, -3.8f, -.6f, .35f, s * .45f, 0));
            head.addOrReplaceChild("horn" + s, CubeListBuilder.create().texOffs(90, 20).addBox(-.5f, -.5f, 0, 1, 1, 5, new CubeDeformation(.25f)), PartPose.offsetAndRotation(s * 2.8f, -7.6f, -2, .75f, s * .3f, 0));
            body.addOrReplaceChild("wing" + s, CubeListBuilder.create().texOffs(102, 50).mirror(s < 0).addBox(s < 0 ? -12 : 0, -4, 0, 12, 13, 1), PartPose.offsetAndRotation(s * 1.5f, 2, 2.2f, .12f, s * -.55f, s * -.22f));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override public void setupAnim(Stance s) {
        super.setupAnim(s); for (var t : THINGS) root.getChild(t).visible = false; shield.visible = false;
        for (int i : new int[] {-1, 1}) { head.getChild("ear" + i).visible = (s.body & Hero.EARS) != 0; head.getChild("horn" + i).visible = (s.body & Hero.HORNS) != 0; body.getChild("wing" + i).visible = (s.body & Hero.WINGS) != 0; }
        sword.visible = s.pose == Hero.Pose.SWORD || s.pose == Hero.Pose.SHIELD; rightLeg.zRot = .05f; leftLeg.zRot = -.05f; rightLeg.xRot = .07f; leftLeg.xRot = -.1f;
        switch (s.pose) {
            case SWORD -> { show("skull"); leftLeg.xRot = -.72f; leftLeg.y = 11; rightArm.xRot = -2.55f; rightArm.zRot = .22f; sword.xRot = 2.35f; leftArm.xRot = .15f; leftArm.zRot = -.42f; head.xRot = -.14f; head.yRot = -.18f; }
            case STAFF -> { show("staff", "orb"); rightArm.xRot = -.72f; rightArm.zRot = .08f; leftArm.xRot = -1.15f; leftArm.yRot = -.5f; leftArm.zRot = -.25f; head.xRot = .12f; head.yRot = -.25f; }
            case BANNER -> { show("staff", "banner"); rightArm.xRot = -.72f; rightArm.zRot = .08f; leftArm.xRot = .2f; leftArm.zRot = -.4f; head.xRot = -.16f; }
            case BOOK -> { show("book"); rightArm.xRot = leftArm.xRot = -.98f; rightArm.yRot = -.32f; leftArm.yRot = .32f; head.xRot = .36f; }
            case SHIELD -> { shield.visible = true; leftArm.xRot = -.95f; leftArm.yRot = .55f; shield.xRot = .95f; shield.z = -1; rightArm.xRot = -.35f; rightArm.zRot = .3f; sword.xRot = -1.9f; rightLeg.xRot = .25f; leftLeg.xRot = -.28f; head.yRot = .2f; }
            case LANTERN -> { show("lantern"); rightArm.xRot = -2.2f; leftArm.xRot = .12f; leftArm.zRot = -.16f; rightLeg.xRot = .22f; leftLeg.xRot = -.25f; head.xRot = -.22f; head.yRot = .12f; }
            case SAPLING -> { show("sapling"); rightArm.xRot = leftArm.xRot = -1.08f; rightArm.yRot = -.34f; leftArm.yRot = .34f; head.xRot = .22f; }
        }
    }
    private void show(String... things) { for (var t : things) root.getChild(t).visible = true; }
}
