package eternia.admin.mixin;

import eternia.world.Loaded;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A chest, hopper or furnace at the edge of the loaded land tells its neighbours that it changed. The game then stopped for everyone until the land next to it was made (see {@link Loaded}). */
@Mixin(Level.class)
abstract class NoWaitMixin {
    @Redirect(method = "updateNeighbourForOutputSignal", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;hasChunkAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean eternia$there(Level l, BlockPos at) { return Loaded.column(l, at); }
}
