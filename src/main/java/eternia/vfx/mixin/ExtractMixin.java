package eternia.vfx.mixin;

import eternia.vfx.PoseHolder;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers which entity each living render state belongs to. */
@Mixin(LivingEntityRenderer.class)
public abstract class ExtractMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL"), require = 0)
    private void eternia$remember(LivingEntity entity, LivingEntityRenderState state, float partial, CallbackInfo ci) {
        ((PoseHolder) state).eternia$setEntity(entity.getId());
        eternia.vfx.SwordPose.extract(entity, state);
    }
}
