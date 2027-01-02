package eternia.admin.mixin;

import eternia.admin.LandUpdates;
import java.util.Iterator;
import java.util.Set;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.DistanceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game goes through a list of chunks whose distance to players changed. Chunks that are let go tell their creatures, and if
 * anything answering that waits for other land, the same work starts again inside itself and empties the list: the server crashes
 * with a NullPointerException in runAllUpdates. Going through a copy makes that harmless, because the inner round has then done
 * the rest and a chunk that is done twice changes nothing. {@link LandUpdates} writes once who asked.
 */
@Mixin(DistanceManager.class)
abstract class LandUpdateMixin {
    /** Whether the list is being gone through right now. Each world has its own. */
    @Unique private boolean eternia$busy;

    @Inject(method = "runAllUpdates", at = @At("HEAD"))
    private void eternia$again(ChunkMap map, CallbackInfoReturnable<Boolean> out) { if (eternia$busy) LandUpdates.nested(); }
    @Redirect(method = "runAllUpdates", at = @At(value = "INVOKE", target = "Ljava/util/Set;iterator()Ljava/util/Iterator;"), require = 2)
    private Iterator<ChunkHolder> eternia$copy(Set<ChunkHolder> chunks) {
        eternia$busy = true;
        return LandUpdates.copy(chunks);
    }
    @Inject(method = "runAllUpdates", at = @At("RETURN"))
    private void eternia$done(ChunkMap map, CallbackInfoReturnable<Boolean> out) { eternia$busy = false; }
}
