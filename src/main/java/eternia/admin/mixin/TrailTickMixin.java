package eternia.admin.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import eternia.admin.Trail;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TraceableEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Arrows, lit TNT and everything else a player sent on its way still counts as that player's doing. */
@Mixin(ServerLevel.class)
public abstract class TrailTickMixin {
    @WrapMethod(method = "tickNonPassenger")
    private void eternia$owner(Entity e, Operation<Void> go) {
        if (!(e instanceof TraceableEntity t) || !(t.getOwner() instanceof ServerPlayer p)) { go.call(e); return; }
        var was = Trail.begin(p);
        try { go.call(e); } finally { Trail.end(was); }
    }
}
