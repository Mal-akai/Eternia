package eternia.vfx.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** During a barrel roll the view is tilted, so the mouse has to be tilted with it. */
@Mixin(Entity.class)
public abstract class RolledMouseMixin {
    @WrapMethod(method = "turn(DD)V", require = 0)
    private void eternia$rolled(double x, double y, Operation<Void> turn) {
        double[] m = eternia.dragonkind.RollView.mouse(this, x, y);
        if (m == null) turn.call(x, y); else turn.call(m[0], m[1]);
    }
}
