package eternia.vfx.mixin;

import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client only: under a hole a fire skill burned in the clouds, this player's own sky brightens and the rain thins out. */
@Mixin(Level.class)
public abstract class SkyClearMixin {
    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true, require = 0)
    private void eternia$clearSky(float partial, CallbackInfoReturnable<Float> cir) {
        if (cir.getReturnValueF() <= 0 || !((Level) (Object) this).isClientSide()) return;
        float open = eternia.world.SkillWeatherClient.openSky();
        if (open > 0) cir.setReturnValue(cir.getReturnValueF() * (1 - open));
    }
}
