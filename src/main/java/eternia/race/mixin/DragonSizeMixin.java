package eternia.race.mixin;

import eternia.race.DragonForm;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player in dragon form is as big as the dragon, however they stand ({@link DragonForm}). */
@Mixin(LivingEntity.class)
abstract class DragonSizeMixin {
    @Inject(method = "getDimensions", at = @At("HEAD"), cancellable = true)
    private void eternia$dragon(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if ((Object) this instanceof Player p && DragonForm.in(p)) cir.setReturnValue(DragonForm.size(p));
    }
}
