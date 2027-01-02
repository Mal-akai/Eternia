package eternia.folk.client;

import eternia.folk.Citizen;
import eternia.folk.Look;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

/** A player's body with room for a hat, a skirt, a cloak, a ponytail and long ears. Where each part is painted: tools/generate_citizens.py. */
final class CitizenModel extends HumanoidModel<CitizenModel.State> {
    static final class State extends HumanoidRenderState {
        String marks = "";
        /** The player's story waits at them. */
        boolean story;
        Look look = Look.of(0);
        long packed; int act, id;
        /** How far a hand is up, from 0 to 1: a small movement with something they say, and a wave. Both begin and end at rest. */
        float gesture, wave;
        boolean child;
        /** Shaking their head; undead, and after somebody; turning back into a person. */
        boolean no, undead, angry, shaking;
        java.util.List<net.minecraft.util.FormattedCharSequence> bubble = java.util.List.of();
    }
    private final ModelPart brim, top, skirt, cloak, tail, plume, leftEar, rightEar;

    CitizenModel(ModelPart root) {
        super(root);
        brim = head.getChild("brim"); top = head.getChild("top"); tail = head.getChild("tail"); plume = head.getChild("plume"); leftEar = head.getChild("left_ear"); rightEar = head.getChild("right_ear");
        skirt = body.getChild("skirt"); cloak = body.getChild("cloak");
    }

    static LayerDefinition layer() {
        var mesh = PlayerModel.createMesh(CubeDeformation.NONE, false);
        var head = mesh.getRoot().getChild("head"); var body = mesh.getRoot().getChild("body");
        head.addOrReplaceChild("brim", CubeListBuilder.create().texOffs(64, 0).addBox(-7, -7, -7, 14, 1, 14), PartPose.ZERO);
        head.addOrReplaceChild("top", CubeListBuilder.create().texOffs(64, 15).addBox(-4.5f, -11.6f, -4.5f, 9, 5, 9, new CubeDeformation(.15f)), PartPose.ZERO);
        head.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(104, 15).addBox(-1.5f, 0, -1, 3, 8, 2), PartPose.offset(0, -6, 5));
        head.addOrReplaceChild("plume", CubeListBuilder.create().texOffs(104, 15).addBox(-1.5f, 0, -1, 3, 8, 2), PartPose.offsetAndRotation(0, -9.5f, 1, 1.15f, 0, 0));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(104, 32).addBox(0, -1, 0, 1, 2, 5), PartPose.offsetAndRotation(4, -4, -1, .35f, .45f, 0));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(104, 32).mirror().addBox(-1, -1, 0, 1, 2, 5), PartPose.offsetAndRotation(-4, -4, -1, .35f, -.45f, 0));
        body.addOrReplaceChild("skirt", CubeListBuilder.create().texOffs(64, 43).addBox(-4.5f, 0, -3, 9, 11, 6), PartPose.offset(0, 11, 0));
        body.addOrReplaceChild("cloak", CubeListBuilder.create().texOffs(96, 43).addBox(-5, 0, 0, 10, 16, 1), PartPose.offset(0, 0, 2.3f));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static boolean skirted(String suit) { return switch (suit) { case "gown", "healer", "scholar", "ballgown", "regal", "king", "robe" -> true; default -> false; }; }

    /** Sparring: each move can be told apart at a glance, long before it lands. */
    private void spar(State s, float t) {
        boolean swinging = s.swingAnimation > 0;
        if (s.act == eternia.combat.Spar.REEL) {   // thrown open
            head.xRot += .35f; head.zRot = Mth.sin(t * .5f) * .12f; body.xRot = .12f;
            rightArm.xRot = .5f; rightArm.zRot = 1.15f; leftArm.xRot = .3f; leftArm.zRot = -1.2f;
            return;
        }
        // A fighter's stand: one foot ahead, the free hand in front.
        rightLeg.xRot += .22f; leftLeg.xRot -= .22f; rightLeg.zRot = .06f; leftLeg.zRot = -.06f;
        leftArm.xRot = -.75f; leftArm.yRot = .35f; leftArm.zRot = -.1f;
        if (swinging) return;
        float breath = Mth.sin(t * .12f) * .04f;
        switch (s.act) {
            case eternia.combat.Spar.QUICK -> { rightArm.xRot = -1.75f; rightArm.yRot = .55f; rightArm.zRot = .35f; }   // out to the side, at shoulder height
            case eternia.combat.Spar.HEAVY -> { rightArm.xRot = -2.95f; rightArm.yRot = -.2f; rightArm.zRot = .1f; leftArm.xRot = -2.75f; leftArm.yRot = .35f; leftArm.zRot = .25f; body.xRot = -.08f; }   // both hands over the head
            case eternia.combat.Spar.GUARD -> { rightArm.xRot = -1.25f; rightArm.yRot = -.75f; rightArm.zRot = .5f; leftArm.xRot = -1.3f; leftArm.yRot = .6f; }   // across the chest
            default -> { rightArm.xRot = -.85f + breath; rightArm.yRot = -.15f; rightArm.zRot = .08f; }
        }
    }

    @Override public void setupAnim(State s) {
        super.setupAnim(s);
        String suit = Look.SUITS[s.look.suit()];
        boolean gown = skirted(suit), sit = s.act == Citizen.SIT;
        brim.visible = top.visible = (suit.equals("merchant") || suit.equals("farmer")) && (s.packed & Wardrobe.ASLEEP) == 0;
        cloak.visible = switch (suit) { case "royalguard", "doublet", "hunter", "regal", "king" -> !sit; default -> false; };
        plume.visible = suit.equals("royalguard");
        tail.visible = !plume.visible && Look.HAIR[s.look.hair()].equals("tied");
        leftEar.visible = rightEar.visible = s.look.ears();
        skirt.visible = gown;
        // Children have big heads for their size.
        if (s.child) head.xScale = head.yScale = head.zScale = 1.25f;
        float walk = Math.min(1, s.walkAnimationSpeed);
        cloak.xRot = .08f + walk * .55f + Mth.sin(s.ageInTicks * .06f + s.id) * .02f;
        tail.xRot = Math.max(0, .12f + walk * .5f - head.xRot);
        if (gown) {
            // A step under a long skirt is a short one, and the cloth goes with it.
            rightLeg.xRot *= .45f; leftLeg.xRot *= .45f;
            skirt.xRot = Mth.sin(s.walkAnimationPos * .66f) * walk * .12f;
            skirt.zRot = Mth.cos(s.walkAnimationPos * .66f) * walk * .05f;
        }
        float t = s.ageInTicks + s.id * 7;
        if (s.no) { head.zRot = .2f * Mth.sin(.45f * s.ageInTicks); head.xRot = .3f; }
        if (s.undead) {   // arms out in front, as the undead do
            float hit = Mth.sin(s.swingAnimation * Mth.PI), drop = Mth.sin((1 - (1 - s.swingAnimation) * (1 - s.swingAnimation)) * Mth.PI);
            rightArm.xRot = leftArm.xRot = -Mth.PI / (s.angry ? 1.5f : 2.25f) + hit * 1.2f - drop * .4f + Mth.sin(s.ageInTicks * .067f) * .05f;
            rightArm.yRot = -(.1f - hit * .6f); leftArm.yRot = .1f - hit * .6f; rightArm.zRot = leftArm.zRot = 0;
        }
        if (sit) {
            rightLeg.xRot = leftLeg.xRot = -1.42f; rightLeg.yRot = .12f; leftLeg.yRot = -.12f; rightLeg.zRot = leftLeg.zRot = 0;
            rightArm.xRot = leftArm.xRot = -.62f; rightArm.zRot = -.05f; leftArm.zRot = .05f;
            if (gown) { skirt.xRot = -1.35f; skirt.zRot = 0; }
        } else if (s.act == Citizen.CHAT) {
            // They stand and talk. With some of their lines the free hand comes up once, no higher than the belt, and they nod.
            leftArm.xRot -= s.gesture * .5f; leftArm.zRot -= s.gesture * .07f;
            head.xRot += s.gesture * .09f;
        } else if (s.act == Citizen.WAVE) {
            // A hand beside the head, for people they know.
            leftArm.xRot = Mth.lerp(s.wave, leftArm.xRot, -.3f); leftArm.zRot = Mth.lerp(s.wave, leftArm.zRot, -2.2f + Mth.sin(t * .4f) * .14f);
        } else if (s.act >= eternia.combat.Spar.READY) spar(s, t);
    }
}
