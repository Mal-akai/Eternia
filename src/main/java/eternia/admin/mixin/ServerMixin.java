package eternia.admin.mixin;

import eternia.city.Builders;
import eternia.city.Capital;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * What a dedicated server must do differently for Eternia.
 * <ul><li>An empty server sleeps after a minute. While the cities of a new world are being built it stays awake, so they are done before anybody comes.</li>
 * <li>The game kicks whoever hangs in the air for four seconds ("Flying is not enabled on this server"), unless the owner finds the
 * line allow-flight in server.properties. Wings, wall slides, spirits and many abilities hang in the air, so nobody is kicked for it here.</li>
 * <li>As soon as the server has an operator, others can't touch anything within 16 blocks of the spawn point. Veyr can lie there,
 * and it guards its own walls, so its doors, chests and beds stay usable.</li></ul>
 */
@Mixin(DedicatedServer.class)
abstract class ServerMixin {
    @Inject(method = "pauseWhenEmptySeconds", at = @At("HEAD"), cancellable = true)
    private void eternia$awake(CallbackInfoReturnable<Integer> out) { if (Builders.busy((MinecraftServer) (Object) this)) out.setReturnValue(0); }
    @Inject(method = "allowFlight", at = @At("HEAD"), cancellable = true)
    private void eternia$fly(CallbackInfoReturnable<Boolean> out) { out.setReturnValue(true); }
    @Inject(method = "isUnderSpawnProtection", at = @At("HEAD"), cancellable = true)
    private void eternia$doors(ServerLevel level, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> out) { if (Capital.zone(level, pos)) out.setReturnValue(false); }
}
