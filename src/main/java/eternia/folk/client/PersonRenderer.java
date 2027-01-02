package eternia.folk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.race.client.KinParts;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

/** Anybody with a human body: skin, hair and clothes from {@link Wardrobe}, and horns or ears for those who have them. */
abstract class PersonRenderer<T extends Mob> extends HumanoidMobRenderer<T, CitizenModel.State, CitizenModel> {
    PersonRenderer(EntityRendererProvider.Context c) {
        super(c, new CitizenModel(c.bakeLayer(CitizenRenderer.LAYER)), .45f);
        addLayer(new RenderLayer<>(this) {   // eyes, hair and marks that shine in the dark
            @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, CitizenModel.State s, float yRot, float xRot) {
                var glow = s.isInvisible ? null : Wardrobe.glow(s.packed);
                if (glow != null) out.order(1).submitModel(getParentModel(), s, pose, RenderTypes.eyes(glow), light, OverlayTexture.NO_OVERLAY, s.outlineColor);
            }
        });
        var parts = new KinParts(c.getModelSet());
        addLayer(new RenderLayer<>(this) {   // horns and ears, for dragons, demons and beasts
            @Override public void submit(PoseStack pose, SubmitNodeCollector out, int light, CitizenModel.State s, float yRot, float xRot) { parts.submit(s.marks, getParentModel(), pose, out, light, s); }
        });
    }
    @Override public CitizenModel.State createRenderState() { return new CitizenModel.State(); }
    @Override public Identifier getTextureLocation(CitizenModel.State s) { return Wardrobe.skin(s.packed); }
}
