package eternia.vfx;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import traben.entity_model_features.EMFAnimationApi;

/**
 * Only loaded when Entity Model Features is installed (the mod that runs Fresh Animations). It animates the player after
 * the normal pose and overwrites it, so the sword and casting poses are laid on again once it is done.
 */
public final class FreshPose extends EMFAnimationApi.EMFAnimationHook {
    private FreshPose() {}

    public static void install() throws Exception { EMFAnimationApi.registerAnimationHook(new FreshPose()); }

    @Override public void onAnimationEnd(AnimationContext c, boolean cancelled) {
        var emf = c.activeState();
        if (emf == null || emf.isFirstPersonHand() || !(emf.vanillaState() instanceof HumanoidRenderState state)) return;
        var root = c.animatingModelRoot();
        var p = root.getAllVanillaPartsByNameEMF();
        ModelPart head = p.get("head"), body = p.get("body"), ra = p.get("right_arm"), la = p.get("left_arm"), rl = p.get("right_leg"), ll = p.get("left_leg");
        if (head == null || body == null || ra == null || la == null || rl == null || ll == null) return;
        var parts = new SwordPose.Body(root, head, body, ra, la, rl, ll);
        SwordPose.apply(parts, state);
        CastPoseClient.apply(parts, state);
    }
}
