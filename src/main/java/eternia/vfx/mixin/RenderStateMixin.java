package eternia.vfx.mixin;

import eternia.vfx.PoseHolder;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public abstract class RenderStateMixin implements PoseHolder {
    @Unique private int eternia$entityId = -1;
    @Override public int eternia$entity() { return eternia$entityId; }
    @Override public void eternia$setEntity(int id) { eternia$entityId = id; }
}
