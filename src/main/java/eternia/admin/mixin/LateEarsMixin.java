package eternia.admin.mixin;

import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.DynamicGameEventListener;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wardens and allays stop listening when their land is let go. The game looks that land up in a way that can wait for it, in the
 * one moment where waiting crashes the server (see {@link LandUpdateMixin}). Land that is not there has nobody listening in it.
 */
@Mixin(DynamicGameEventListener.class)
abstract class LateEarsMixin {
    @Shadow @Nullable private SectionPos lastSection;
    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void eternia$gone(ServerLevel level, CallbackInfo out) {
        if (lastSection != null && level.getChunkSource().getChunkNow(lastSection.x(), lastSection.z()) == null) out.cancel();
    }
}
