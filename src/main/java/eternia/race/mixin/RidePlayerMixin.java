package eternia.race.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import eternia.race.Knack;
import eternia.race.Possession;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Vanilla never lets anything ride a player. A demon who moves into one may ({@link Possession}), and a faerie dragon who sits on one ({@link Knack}). */
@Mixin(Entity.class)
abstract class RidePlayerMixin {
    @ModifyExpressionValue(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
    private boolean eternia$possess(boolean allowed, Entity vehicle) {
        return allowed || (Object) this instanceof ServerPlayer p && vehicle instanceof ServerPlayer && (Possession.busy(p) || Knack.perched(p));
    }
}
