package eternia.science;

import eternia.land.Lands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The great machines that need a great power plant: weather, new land, and the heat of a volcano. The work itself is in {@link Lands}. */
final class Landworks {
    private Landworks() {}
    /** A machine with a page of its own. */
    abstract static class Paged extends Machines.Working {
        Paged(Properties p) { super(p); }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) { return "Using **" + Machines.watts(Works.of(l).watts(at)) + "**."; }
        void spend(ServerLevel l, BlockPos at, double used) { var works = Works.of(l); works.charge(at, works.stored(at) - used); works.saw(at, used); }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) { if (!l.getBlockState(at).is(this)) Lands.gone(l, at); super.affectNeighborsAfterRemoval(s, l, at, moved); }
    }
    static final class Weather extends Paged {
        Weather(Properties p) { super(p); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) {
            double used = Lands.weather(l, at, Works.of(l).stored(at)); spend(l, at, used);
            if (used > Lands.WEATHER * .33) for (int i = 0; i < 6; i++) l.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + 1.6 + i * 2, at.getZ() + .5, 1, .1 + i * .15, .4, .1 + i * .15, .02);
        }
    }
    static final class Shaper extends Paged {
        Shaper(Properties p) { super(p); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) {
            double used = Lands.shaper(l, at, Works.of(l).stored(at)); spend(l, at, used);
            if (used > 0) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.getX() + .5, at.getY() + 1.2, at.getZ() + .5, 8, .4, .3, .4, .1);
        }
    }
    /** A power plant: water goes down a hole, steam comes up. It cools the volcano, so it sleeps on. */
    static final class Tap extends Machines.Working {
        Tap(Properties p) { super(p); }
        @Override public void setPlacedBy(Level level, BlockPos at, BlockState s, LivingEntity by, ItemStack stack) { if (level instanceof ServerLevel l && by instanceof ServerPlayer p) Lands.tapped(l, at, p.getUUID(), p.getGameProfile().name()); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) {
            var works = Works.of(l); works.saw(at, 0); double made = Lands.tap(l, at); if (made <= 0) return;
            var to = Grid.reach(l, at, made); var packs = Packs.packs(l, to); to.keySet().removeAll(packs.keySet());
            double used = works.share(l, at, to, made); used += works.share(l, at, packs, made - used); works.saw(at, used);
            l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.getX() + .5, at.getY() + 1.1, at.getZ() + .5, 2, .15, .1, .15, .03);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var v = eternia.world.Volcanoes.seen(l, at, 48); if (v == null) return "{-No volcano here.} Build it within **48 blocks** of a volcano's top.";
            if (v.erupting()) return "{-It is erupting!} Wait until it is quiet.";
            return (v.awake() ? "{-The volcano is awake.} It dozes off in a few minutes." : "{+The volcano sleeps}, and it stays asleep while this runs.") + " Giving **" + Machines.watts(Works.of(l).watts(at)) + "** of **" + Machines.watts(Lands.tap(l, at)) + "**.";
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) { if (!l.getBlockState(at).is(this)) Lands.gone(l, at); super.affectNeighborsAfterRemoval(s, l, at, moved); }
    }
}
