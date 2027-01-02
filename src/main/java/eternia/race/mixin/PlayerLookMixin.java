package eternia.race.mixin;

import eternia.folk.client.SelfClient;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player who chose a look at the mirror wears it instead of their Minecraft skin, and so does their body after death. */
@Mixin({AbstractClientPlayer.class, ClientMannequin.class})
abstract class PlayerLookMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void eternia$look(CallbackInfoReturnable<PlayerSkin> cir) {
        var chosen = SelfClient.skin((LivingEntity) (Object) this, cir.getReturnValue());
        if (chosen != null) cir.setReturnValue(chosen);
    }
}
