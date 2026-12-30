package eternia.vfx.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the season shift overworld biome temperatures, so vanilla snow, ice and precipitation follow the Living World. */
@Mixin(Biome.class)
public abstract class BiomeTemperatureMixin {
    @Inject(method = "getTemperature(Lnet/minecraft/core/BlockPos;I)F", at = @At("RETURN"), cancellable = true, require = 0)
    private void eternia$season(BlockPos pos, int seaLevel, CallbackInfoReturnable<Float> cir) {
        float t=cir.getReturnValue();
        float changed=eternia.world.SeasonClock.temperature((Biome)(Object)this,pos,t);
        if(changed!=t)cir.setReturnValue(changed);
    }
}
