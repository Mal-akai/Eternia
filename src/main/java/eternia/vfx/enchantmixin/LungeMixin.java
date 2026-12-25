package eternia.vfx.enchantmixin;

import eternia.vfx.EnchantVisuals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the visuals when a spear thrust sets off Lunge; there is no event for it. */
@Mixin(EnchantmentHelper.class)
public abstract class LungeMixin {
    @Inject(method = "doPostPiercingAttackEffects", at = @At("HEAD"))
    private static void eternia$lunge(ServerLevel level, LivingEntity user, CallbackInfo ci) { EnchantVisuals.lunged(level, user); }
}
