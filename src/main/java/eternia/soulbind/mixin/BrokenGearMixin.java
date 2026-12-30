package eternia.soulbind.mixin;

import eternia.soulbind.Bonds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gear that breaks while worn or held. There is no event that covers both and still knows the item. */
@Mixin(LivingEntity.class)
abstract class BrokenGearMixin {
    @Inject(method = "onEquippedItemBroken", at = @At("HEAD"))
    private void eternia$soulbound(ItemStack broken, EquipmentSlot slot, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer p) Bonds.broke(p, broken);
    }
}
