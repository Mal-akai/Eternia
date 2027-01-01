package eternia.admin.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The same for somebody who arrives where the land is still being made: the question whether they stand in water must not stop the game until it is. */
@Mixin(EntityFluidInteraction.class)
abstract class NoWaitFluidMixin {
    @Redirect(method = "hasFluidAndLoaded", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;"))
    private static ChunkAccess eternia$there(Level l, int x, int z, ChunkStatus status, boolean make) {
        return l instanceof ServerLevel s ? s.getChunkSource().getChunkNow(x, z) : l.getChunk(x, z, status, make);
    }
}
