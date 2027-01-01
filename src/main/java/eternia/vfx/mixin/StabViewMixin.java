package eternia.vfx.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import eternia.combat.Swordplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;

/** Turns a stabbed sword point-down in the player's own view. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class StabViewMixin {
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER), require = 0)
    private void eternia$pointDown(CallbackInfo ci, @Local(argsOnly = true) InteractionHand hand, @Local(argsOnly = true) PoseStack pose) {
        var p = Minecraft.getInstance().player;
        if (hand != InteractionHand.MAIN_HAND || p == null || Swordplay.stance(p) == Swordplay.Stance.NONE || Swordplay.stance(p) == Swordplay.Stance.DASH) return;
        float side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (Swordplay.stance(p) == Swordplay.Stance.WIND) {   // drawn back beside the head, ready to come down
            pose.translate(side * .12f, .28f, .1f);
            pose.rotateDegrees(Axis.XP, 38);
            pose.rotateDegrees(Axis.ZP, side * -14);
            return;
        }
        pose.translate(side * .45f, -.3f, -.8f);
        pose.rotateDegrees(Axis.XP, 180);
        pose.translate(side * -.56f, .52f, .72f);
    }
}
