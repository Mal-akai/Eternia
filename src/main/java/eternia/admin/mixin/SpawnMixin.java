package eternia.admin.mixin;

import eternia.admin.Breather;
import java.util.List;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** On some ticks of a struggling dedicated server no wild creatures are looked for at all: even the looking takes a sixth of its time. */
@Mixin(NaturalSpawner.class)
abstract class SpawnMixin {
    @Inject(method = "getFilteredSpawningCategories", at = @At("HEAD"), cancellable = true)
    private static void eternia$breathe(CallbackInfoReturnable<List<MobCategory>> out) { if (Breather.rests()) out.setReturnValue(List.of()); }
}
