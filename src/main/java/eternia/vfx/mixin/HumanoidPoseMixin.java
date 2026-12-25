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
        SwordPose.apply(new SwordPose.Body(self.root(), self.head, self.body, self.rightArm, self.leftArm, self.rightLeg, self.leftLeg), state);
        var pose = CastPoseClient.of(((PoseHolder) state).eternia$entity());
        if (pose == null) return;
        float[] a = CastPoseClient.angles((int) pose[0], pose[1]);
        if (a == null) return;
        float keep = 1f - CastPoseClient.weight(pose[1]);    // fade the walking swing out while the pose holds
        self.rightArm.xRot = self.rightArm.xRot * keep + a[0]; self.rightArm.yRot += a[1]; self.rightArm.zRot += a[2];
        self.leftArm.xRot = self.leftArm.xRot * keep + a[3]; self.leftArm.yRot += a[4]; self.leftArm.zRot += a[5];
        self.body.yRot += a[6];
        CastPoseClient.applied = true;
    }
}
