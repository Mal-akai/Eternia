package eternia.race.mixin;

import eternia.race.DragonForm;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wings and tail reach far past the body, so a dragon at the edge of the screen must not vanish. */
@Mixin(LivingEntityRenderer.class)
abstract class DragonCullingMixin {
    @Inject(method = "getBoundingBoxForCulling(Lnet/minecraft/world/entity/LivingEntity;F)Lnet/minecraft/world/phys/AABB;", at = @At("RETURN"), cancellable = true)
    private void eternia$dragon(LivingEntity who, float partial, CallbackInfoReturnable<AABB> cir) {
        if (who instanceof Player p && DragonForm.in(p)) cir.setReturnValue(cir.getReturnValue().inflate(4, 1.5, 4));
    }
}
