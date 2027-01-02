package eternia.race.client;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * What tells the births of Dragonkind apart ({@link eternia.race.DragonKind}), beside having wings or not. "head_drake"
 * is drawn in the space of the head in place of the usual horns, "body_hydra" in the space of the body. Every box borrows
 * pixels from the 96x96 half-dragon sheet, so each birth comes in all twelve elements without art of its own.
 */
final class DragonBirthParts {
    private DragonBirthParts() {}
    private static final float QUARTER = (float) Math.PI / 2;

    static LayerDefinition create() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        for (int s : new int[] {1, -1}) {
            // Drake: ram's horns that curl around the cheeks, and plates on the shoulders.
            var ram = horn(part(root, "head_drake"), s, 0, 2, 4, .5f, s * 3.6f, -6.5f, -.5f, -.2f, s * 1.15f);
            var curl = horn(ram, s, 10, 2, 4, .2f, 0, -3.8f, 0, -1.35f, 0);
            horn(curl, s, 20, 1, 5, .3f, 0, -3.6f, 0, -1.3f, s * .2f);
            part(root, "body_drake").addOrReplaceChild("plate" + s, box(s, 0, 57).addBox(-2.5f, -1.5f, -2.5f, 4, 4, 5, new CubeDeformation(.45f, -.9f, .2f)), PartPose.offsetAndRotation(s * 6.3f, -.4f, 0, 0, 0, s * .35f));
            // Wyvern: one short pair of horns laid straight back.
            horn(part(root, "head_wyvern"), s, 20, 1, 5, .3f, s * 2.6f, -7.4f, -1, -1.25f, s * .15f);
            // Sea serpent: fins for ears.
            part(root, "head_serpent").addOrReplaceChild("fin" + s, box(s, 0, 27).addBox(s > 0 ? 0 : -7, -5, 0, 7, 9, 0), PartPose.offsetAndRotation(s * 4.1f, -4, -.5f, 0, s * -.85f, 0));
            // Lung: antlers with one branch, and whiskers.
            var beam = horn(part(root, "head_lung"), s, 10, 2, 4, -.4f, s * 2.4f, -7.6f, .5f, -.35f, s * .35f);
            horn(beam, s, 20, 1, 5, 0, 0, -3.4f, 0, .25f, s * .2f);
            horn(beam, s, 20, 1, 5, -.15f, 0, -2.6f, 0, 1, s * .3f);
            horn(part(root, "head_lung"), s, 20, 1, 5, -.25f, s * 2, -1.8f, -4.2f, .7f, s * 2.2f);
            // Hydra: two smaller heads on necks that rise behind the shoulders.
            var low = part(root, "body_hydra").addOrReplaceChild("neck" + s, box(s, 0, 57).addBox(-2, -2, -.5f, 4, 4, 5, new CubeDeformation(-.2f)), PartPose.offsetAndRotation(s * 3.5f, 3, 1.4f, .8f, s * .6f, 0));
            var middle = low.addOrReplaceChild("middle", box(s, 36, 57).addBox(-1.5f, -1.5f, -.5f, 3, 3, 5), PartPose.offsetAndRotation(0, 0, 4, .5f, s * .1f, 0));
            var high = middle.addOrReplaceChild("high", box(s, 52, 57).addBox(-1.5f, -1.5f, -.5f, 3, 3, 5, new CubeDeformation(-.1f)), PartPose.offsetAndRotation(0, 0, 4, .25f, 0, 0));
            // The skull is built looking forward and turned back by as much as the neck was turned up.
            var skull = high.addOrReplaceChild("skull", box(s, 0, 57).addBox(-2, -2.6f, -3.5f, 4, 4, 5, new CubeDeformation(-.1f)), PartPose.offsetAndRotation(0, 0, 4.5f, -1.45f, s * -.35f, 0));
            skull.addOrReplaceChild("snout", box(s, 68, 57).addBox(-1, -1, -5, 2, 2, 5, new CubeDeformation(.35f, 0, -.6f)), PartPose.offset(0, .2f, -2.4f));
            for (int t : new int[] {1, -1}) horn(skull, t, 20, 1, 5, -.25f, t * 1.3f, -2, .8f, -.9f, t * .25f);
            // Faerie dragon: feelers.
            horn(part(root, "head_faerie"), s, 20, 1, 5, -.2f, s * 1.6f, -7.8f, -3, .45f, s * .35f);
        }
        // A fin down a sea serpent's back.
        part(root, "body_serpent").addOrReplaceChild("sail", CubeListBuilder.create().texOffs(20, 8).addBox(0, 0, 0, 11, 6, 0), PartPose.offsetAndRotation(0, .5f, 2.1f, QUARTER, 0, QUARTER));
        // Basilisk: a crown of seven spikes.
        for (int i = -3; i <= 3; i++) horn(part(root, "head_basilisk"), i < 0 ? -1 : 1, i % 2 == 0 ? 10 : 20, i % 2 == 0 ? 2 : 1, i % 2 == 0 ? 4 : 5, i % 2 == 0 ? -.3f : 0, i * 1.25f, -7.2f + Math.abs(i) * .25f, -1.5f, -.55f, i * .28f);
        return LayerDefinition.create(mesh, HalfDragonModel.TEX_W, HalfDragonModel.TEX_H);
    }

    private static PartDefinition part(PartDefinition root, String name) { return root.getChildren().stream().anyMatch(e -> e.getKey().equals(name)) ? root.getChild(name) : root.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.ZERO); }
    private static CubeListBuilder box(int s, int u, int v) { var b = CubeListBuilder.create().texOffs(u, v); return s > 0 ? b : b.mirror(); }
    private static int count;
    /** One piece of horn standing on its joint, like those of {@link DragonHorns}. */
    private static PartDefinition horn(PartDefinition on, int s, int u, int wide, int tall, float grow, float x, float y, float z, float xRot, float zRot) {
        return on.addOrReplaceChild("horn" + count++, box(s, u, 76).addBox(-wide / 2f, -tall, -wide / 2f, wide, tall, wide, new CubeDeformation(grow)), PartPose.offsetAndRotation(x, y, z, xRot, 0, zRot));
    }
}
