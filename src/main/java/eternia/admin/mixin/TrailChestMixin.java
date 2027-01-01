package eternia.admin.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import eternia.admin.Chests;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;

/** Who took what out of which chest, counted click by click, so two people at one chest are not mixed up. */
@Mixin(AbstractContainerMenu.class)
public abstract class TrailChestMixin {
    @WrapMethod(method = "clicked")
    private void eternia$counted(int slot, int button, ContainerInput input, Player player, Operation<Void> go) {
        var menu = (AbstractContainerMenu) (Object) this;
        var before = player instanceof ServerPlayer ? Chests.look(menu) : null;
        go.call(slot, button, input, player);
        if (before != null) Chests.compare((ServerPlayer) player, menu, before);
    }
}
