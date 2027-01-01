package eternia.admin.mixin;

import eternia.admin.Trail;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every block that changes while somebody is the cause goes into the {@link Trail}. Costs one null check otherwise. */
@Mixin(Level.class)
public abstract class TrailLevelMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"))
    private void eternia$remember(BlockPos pos, BlockState to, int flags, int limit, CallbackInfoReturnable<Boolean> cir) {
        if (Trail.watching() && (Object) this instanceof ServerLevel l) Trail.block(l, pos, to);
    }
}
