package eternia.boss.mixin;

import eternia.boss.Spoils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Forged weapons are Minecraft's own items, so the trick of a trophy on one has nowhere else to hook in after a blow. */
@Mixin(ItemStack.class)
abstract class TrophyStrikeMixin {
    @Inject(method = "hurtEnemy", at = @At("RETURN"))
    private void eternia$trophy(LivingEntity foe, LivingEntity by, CallbackInfoReturnable<Boolean> ci) { Spoils.struck((ItemStack) (Object) this, foe, by); }
}
