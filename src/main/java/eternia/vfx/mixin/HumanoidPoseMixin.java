package eternia.vfx.mixin;

import eternia.vfx.PoseHolder;

import eternia.vfx.CastPoseClient;
import eternia.vfx.SwordPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Layers the sword poses and the cast pose over the normal walking pose of any humanoid model (players). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"), require = 0)
    private void eternia$castPose(HumanoidRenderState state, CallbackInfo ci) {
        var self = (HumanoidModel<?>) (Object) this;
        var parts = new SwordPose.Body(self.root(), self.head, self.body, self.rightArm, self.leftArm, self.rightLeg, self.leftLeg);
        SwordPose.apply(parts, state);
        CastPoseClient.apply(parts, state);
    }
}
