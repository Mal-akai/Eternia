package eternia.admin.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import eternia.admin.Trail;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;

/** An explosion belongs to whoever caused it, or to the creature that blew up. */
@Mixin(ServerExplosion.class)
public abstract class TrailBlastMixin {
    @WrapMethod(method = "explode")
    private int eternia$blast(Operation<Integer> go) {
        var was = Trail.blast((ServerExplosion) (Object) this);
        try { return go.call(); } finally { Trail.end(was); }
    }
}
