package eternia.race.mixin;

import eternia.race.DemonLook;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The body a demon wears never catches its own crosshair. */
@Mixin(LivingEntity.class)
abstract class WornBodyMixin {
    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void eternia$worn(CallbackInfoReturnable<Boolean> cir) {
        var self = (LivingEntity) (Object) this;
        if (DemonLook.wornHere == self.getId() && self.level().isClientSide()) cir.setReturnValue(false);
    }
}
