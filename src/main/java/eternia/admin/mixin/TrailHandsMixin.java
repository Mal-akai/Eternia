package eternia.admin.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import eternia.admin.Trail;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** What a player breaks, places and uses is theirs. */
@Mixin(ServerPlayerGameMode.class)
public abstract class TrailHandsMixin {
    @Shadow @Final protected ServerPlayer player;

    @WrapMethod(method = "destroyBlock")
    private boolean eternia$break(BlockPos pos, Operation<Boolean> go) {
        var was = Trail.begin(player);
        try { return go.call(pos); } finally { Trail.end(was); }
    }
    @WrapMethod(method = "useItem")
    private InteractionResult eternia$use(ServerPlayer p, Level l, ItemStack s, InteractionHand h, Operation<InteractionResult> go) {
        var was = Trail.begin(p);
        try { return go.call(p, l, s, h); } finally { Trail.end(was); }
    }
    @WrapMethod(method = "useItemOn")
    private InteractionResult eternia$useOn(ServerPlayer p, Level l, ItemStack s, InteractionHand h, BlockHitResult hit, Operation<InteractionResult> go) {
        var was = Trail.begin(p);
        try { return go.call(p, l, s, h, hit); } finally { Trail.end(was); }
    }
}
