package eternia.admin.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import eternia.admin.Trail;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** What burns down is remembered as burnt, so it can be put back. */
@Mixin(FireBlock.class)
public abstract class TrailFireMixin {
    @WrapMethod(method = "tick")
    private void eternia$burn(BlockState s, ServerLevel l, BlockPos at, RandomSource r, Operation<Void> go) {
        var was = Trail.fire(at);
        try { go.call(s, l, at, r); } finally { Trail.end(was); }
    }
}
