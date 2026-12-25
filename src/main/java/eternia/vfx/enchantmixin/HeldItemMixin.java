package eternia.vfx.enchantmixin;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.vfx.EnchantHeld;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Enchantment effects on items held by players and creatures. */
@Mixin(ItemInHandLayer.class)
public abstract class HeldItemMixin {
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void eternia$enchanted(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm,
                                   PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        if (!state.isInvisible) EnchantHeld.draw(stack, item, pose, out, state.distanceToCameraSq);
    }
}
