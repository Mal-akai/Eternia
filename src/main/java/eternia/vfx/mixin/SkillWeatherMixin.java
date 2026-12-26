package eternia.vfx.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Falling rain turns to snow over an ice skill's area and stops over a fire skill's area. */
@Mixin(ClientLevel.class)
public abstract class SkillWeatherMixin {
    @Inject(method = "getPrecipitationAt", at = @At("RETURN"), cancellable = true, require = 0)
    private void eternia$skillWeather(BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
        var was = cir.getReturnValue();
        var now = eternia.world.SkillWeatherClient.falling(pos.getX(), pos.getY(), pos.getZ(), was);
        if (now != was) cir.setReturnValue(now);
    }
}
