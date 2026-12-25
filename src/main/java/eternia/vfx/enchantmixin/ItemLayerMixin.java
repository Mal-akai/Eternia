package eternia.vfx.enchantmixin;

import com.mojang.blaze3d.vertex.PoseStack;
import eternia.vfx.EnchantHeld;
import java.util.function.Supplier;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** An item layer's shape, and where its display settings put it in the hand. */
@Mixin(ItemStackRenderState.LayerRenderState.class)
public abstract class ItemLayerMixin implements EnchantHeld.Layer {
    @Shadow private ItemQuads quads;
    @Shadow private Supplier<Vector3fc[]> extents;
    @Shadow private void applyTransform(PoseStack.Pose pose) {}
    @Override public ItemQuads eternia$quads() { return quads; }
    @Override public Vector3fc[] eternia$extents() { return extents.get(); }
    @Override public void eternia$place(PoseStack.Pose pose) { applyTransform(pose); }
}
