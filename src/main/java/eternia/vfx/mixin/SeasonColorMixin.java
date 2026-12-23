package eternia.vfx.mixin;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Seasonal leaf and grass colours: amber autumns, dull winters, fresh springs, scorched droughts. */
@Mixin(BiomeColors.class)
public abstract class SeasonColorMixin {
    @Inject(method = "getAverageFoliageColor", at = @At("RETURN"), cancellable = true, require = 0)
    private static void eternia$foliage(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(eternia.world.SeasonClock.foliage(cir.getReturnValue()));
    }
    @Inject(method = "getAverageGrassColor", at = @At("RETURN"), cancellable = true, require = 0)
    private static void eternia$grass(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(eternia.world.SeasonClock.grass(cir.getReturnValue()));
    }
}
