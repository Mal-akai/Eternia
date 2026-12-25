package eternia.vfx.enchantmixin;

import eternia.vfx.EnchantHeld;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** Lets held enchantment effects read an item's layers. */
@Mixin(ItemStackRenderState.class)
public abstract class ItemLayersMixin implements EnchantHeld.Layers {
    @Shadow private ItemStackRenderState.LayerRenderState[] layers;
    @Override public ItemStackRenderState.LayerRenderState[] eternia$layers() { return layers; }
}
