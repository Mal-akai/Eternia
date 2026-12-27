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
    // This pose is scoped to one hand by the vanilla push/pop. Scale around
    // the staff grip immediately before submission, after any combat rotations.
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void eternia$growStaff(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm,
                                   PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        if (arm != state.mainArm || !stack.has(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA)) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level == null) return;
        float u = eternia.relics.SacredRelics.staffGrowth(stack, mc.level.getGameTime(),
            mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (u <= 0) return;
        // 26 model pixels at 1.5x base scale. Only length reaches 50 blocks.
        float width = 1 + 1.6f * u;
        pose.scale(width, 1 + (800f / 39 - 1) * u, width);
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void eternia$enchanted(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack, HumanoidArm arm,
                                   PoseStack pose, SubmitNodeCollector out, int light, CallbackInfo ci) {
        if (!state.isInvisible) EnchantHeld.draw(stack, item, pose, out, state.distanceToCameraSq);
    }
}
