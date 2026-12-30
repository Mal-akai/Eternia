package eternia.science;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The blocks of {@link Works}: each one works once a second and can be asked how it is doing. */
final class Machines {
    private Machines() {}
    static final BooleanProperty TURN = BooleanProperty.create("turn");

    static final class Shaft extends Block {
        static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
        private static final java.util.Map<Direction.Axis, net.minecraft.world.phys.shapes.VoxelShape> ROD = java.util.Map.of(
            Direction.Axis.X, box(0, 6, 6, 16, 10, 10), Direction.Axis.Y, box(6, 0, 6, 10, 16, 10), Direction.Axis.Z, box(6, 6, 0, 10, 10, 16));
        Shaft(Properties p) { super(p); }
        @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos at, net.minecraft.world.phys.shapes.CollisionContext c) { return ROD.get(s.getValue(AXIS)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(AXIS, c.getClickedFace().getAxis()); }
    }

    abstract static class Working extends Block {
        Working(Properties p) { super(p); }
        @Override protected void onPlace(BlockState s, Level l, BlockPos at, BlockState old, boolean moved) { if (!old.is(this)) l.scheduleTick(at, this, 20); }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
            l.scheduleTick(at, this, 20);
            if (!(this instanceof Stars.Dormancy) && Stars.Dormancy.sleeps(l, net.minecraft.world.phys.Vec3.atCenterOf(at))) { Works.of(l).saw(at, 0); return; }
            work(s, l, at);
            if (Works.of(l).watts(at) > 1) Research.plant(l, at, s);
        }
        /** A sneaking player uses it with an empty hand. Returns what to say, or null when that does nothing special. */
        String sneak(net.minecraft.server.level.ServerPlayer p, BlockState s, BlockPos at) { return null; }
        abstract void work(BlockState s, ServerLevel l, BlockPos at);
        abstract String report(BlockState s, ServerLevel l, BlockPos at);
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) { if (!l.getBlockState(at).is(this)) Works.of(l).forget(at); }
    }

    /** Turns on a level axle, and gives its power to a shaft at either end. */
    static final class Wheel extends Working {
        static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private final boolean water;
        Wheel(Properties p, boolean water) { super(p); this.water = water; registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X).setValue(TURN, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS, TURN); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var d = c.getClickedFace();
            return defaultBlockState().setValue(AXIS, d.getAxis().isHorizontal() ? d.getAxis() : c.getHorizontalDirection().getAxis());
        }
        double power(BlockState s, ServerLevel l, BlockPos at) { return water ? Works.waterWheel(l, at, s.getValue(AXIS)) : Works.windWheel(l, at, s.getValue(AXIS)); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) {
            double w = power(s, l, at);
            if (w <= 0) return;
            Works.of(l).send(l, at, s.getValue(AXIS), w);
            l.setBlock(at, s.cycle(TURN), 2);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            String no = Works.blocked(l, at, s.getValue(AXIS), water);
            double w = power(s, l, at);
            if (no == null && w <= 0) no = water ? "{-No falling water.} Let a stream **fall beside it**." : "{-No wind here.}";
            if (no != null) return no;
            return "Making **" + watts(w) + "**" + (water ? "" : " in a wind of **" + Math.round(Works.wind(l, at)) + " metres per second**") + ". Machines use **" + watts(Works.of(l).watts(at)) + "**.";
        }
    }

    static final class Boiler extends Working {
        Boiler(Properties p) { super(p); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { Works.of(l).steam(l, at); }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var b = Works.of(l).boiler(at);
            double bar = Works.pressure(b);
            String head = b.water <= 0 ? b.temp > 300 ? "{-Dry and red hot! Do not add water. Let it cool.}" : "{-No water.} Use a **bucket** or put water beside it."
                : b.shut && bar > Works.VALVE ? "{-" + one(bar) + " bar. It bursts at 25!}" : "**" + one(bar) + " bar**";
            return head + " • **" + Math.round(b.temp) + " °C** • water " + Math.round(b.water) + " of 50 • " + (b.burn > 0 ? "{+burning}" : "{-no fire}: put **coal in a barrel underneath**")
                + " • giving **" + watts(Works.of(l).watts(at)) + "**" + (b.shut ? " • {-valve shut}" : "");
        }
    }

    static final class Pump extends Working {
        static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
        Pump(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        /** Pushes into the block it was placed against; sneaking turns it round. */
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var d = c.getClickedFace();
            return defaultBlockState().setValue(FACING, c.isSecondaryUseActive() ? d : d.getOpposite());
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { Works.of(l).pump(l, at, s.getValue(FACING)); }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var to = at.relative(s.getValue(FACING));
            if (Metals.capacity(l.getBlockState(to)) <= 0) return "{-Nothing to fill.} Its **red end** must touch **iron**.";
            double w = Works.of(l).watts(at);
            if (w > 0) return "{+Pumping} with **" + watts(w) + "**. " + Science.charge(l, to);
            return Works.of(l).stored(at) < 1 ? "{-No power.} Join it to a wheel or boiler with **Drive Shafts**, or to a generator with **Copper Cable**." : "{-Not moving.} The iron is full, or there is no Mana to take.";
        }
    }

    static final class Lathe extends Working {
        Lathe(Properties p) { super(p); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { Works.of(l).lathe(l, at); }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            if (!(l.getBlockEntity(at.above()) instanceof Container in)) return "Put a **dropper on top** with iron and copper ingots.";
            if (!(l.getBlockEntity(at.below()) instanceof Container out)) return "Put a **barrel underneath** for the parts.";
            if (!Works.stock(in)) return "It needs **2 iron ingots** and **1 copper ingot** on top.";
            if (Works.space(out, Science.PARTS.get(), 3) < 0) return "{-The barrel is full.}";
            double w = Works.of(l).watts(at);
            return w > 0 ? "{+Cutting} with **" + watts(w) + "** of 1.0 kW." : "{-No power.} Join it to a wheel or boiler with **Drive Shafts**, or to a generator with **Copper Cable**.";
        }
    }

    /** Lifts people up the chain that hangs from it. */
    static final class Hoist extends Working {
        Hoist(Properties p) { super(p); }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
            boolean near = l.hasNearbyAlivePlayer(at.getX() + .5, at.getY() - Transport.CHAIN / 2d, at.getZ() + .5, Transport.CHAIN);
            l.scheduleTick(at, this, near ? 1 : 20);
            if (near) work(s, l, at);
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { Transport.hoist(l, at); }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            int n = Transport.chain(l, at);
            if (n == 0) return "{-No chain.} Hang **iron chains** under it, up to **" + Transport.CHAIN + "**.";
            double w = Works.of(l).stored(at) / 2;
            return w < 1 ? "{-No power.} Join it to a wheel or boiler with **Drive Shafts**, or to a generator with **Copper Cable**." : "{+Ready.} **" + n + " blocks** of chain, up to **" + one(Transport.speed(w * 2, 1)) + " metres a second**. Stand at the chain to rise, **sneak to go down**.";
        }
    }

    /** Fires a ball when redstone reaches it. Powder and balls come out of a barrel underneath. */
    static final class Cannon extends Working {
        static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
        static final net.minecraft.world.level.block.state.properties.IntegerProperty AIM = net.minecraft.world.level.block.state.properties.IntegerProperty.create("aim", 0, 3);
        static final BooleanProperty LIT = BlockStateProperties.POWERED;
        Cannon(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(AIM, 0).setValue(LIT, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, AIM, LIT); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection()); }
        @Override protected void onPlace(BlockState s, Level l, BlockPos at, BlockState old, boolean moved) {}
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {}
        @Override void work(BlockState s, ServerLevel l, BlockPos at) {}
        @Override protected void neighborChanged(BlockState s, Level level, BlockPos at, Block by, net.minecraft.world.level.redstone.Orientation o, boolean moved) {
            if (!(level instanceof ServerLevel l)) return;
            int power = l.getBestNeighborSignal(at);
            if (power > 0 == s.getValue(LIT)) return;
            l.setBlock(at, s.setValue(LIT, power > 0), 2);
            if (power > 0) fire(l, at, s, (power + 4) / 5);
        }
        /** Energy goes with the powder, so speed goes with its square root: 40 metres a second for one. */
        static double speed(int powder) { return 40 * Math.sqrt(powder); }
        static double range(int powder, int aim) { double v = speed(powder); return v * v * Math.sin(Math.toRadians(aim * 30)) / 9.81; }
        static Shots.Shot fire(ServerLevel l, BlockPos at, BlockState s, int powder) {
            if (!(l.getBlockEntity(at.below()) instanceof Container box) || box.countItem(Items.GUNPOWDER) < 1 || box.countItem(Science.BALL.get()) < 1) {
                l.playSound(null, at, net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, net.minecraft.sounds.SoundSource.BLOCKS, 1, 1);
                return null;
            }
            int n = Math.min(powder, box.countItem(Items.GUNPOWDER));
            Works.take(box, Items.GUNPOWDER, n);
            Works.take(box, Science.BALL.get(), 1);
            box.setChanged();
            var d = s.getValue(FACING);
            double up = Math.toRadians(s.getValue(AIM) * 15);
            var way = new net.minecraft.world.phys.Vec3(d.getStepX() * Math.cos(up), Math.sin(up), d.getStepZ() * Math.cos(up));
            var from = net.minecraft.world.phys.Vec3.atCenterOf(at).add(way.scale(1.3));
            var shot = new Shots.Shot(null, from, way.scale(speed(n) / 20), 15 * n, .0006, 2.5, Shots.soak(l, at, 4));
            Shots.fire(l, shot);
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, from.x, from.y, from.z, 25, .2, .2, .2, .05);
            l.playSound(null, at, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(), net.minecraft.sounds.SoundSource.BLOCKS, 3, .8f);
            return shot;
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            int aim = s.getValue(AIM);
            String load = l.getBlockEntity(at.below()) instanceof Container c ? c.countItem(Items.GUNPOWDER) + " gunpowder, " + c.countItem(Science.BALL.get()) + " balls" : "{-needs a barrel underneath with gunpowder and Cannonballs}";
            return "Aimed **" + aim * 15 + "° up**" + (aim > 0 ? ", up to **" + Math.round(range(1, aim)) + ", " + Math.round(range(2, aim)) + " or " + Math.round(range(3, aim)) + " blocks** with 1, 2 or 3 powder" : ", straight ahead") + " • " + load + " • **redstone** fires it";
        }
    }

    static String one(double n) { return String.format(Locale.ROOT, "%.1f", n); }
    static String watts(double w) { return w >= 1000 ? one(w / 1000) + " kW" : Math.round(w) + " W"; }

    /** A player used one of these. Returns what to tell them. */
    static String use(ServerPlayer p, Working block, BlockState s, BlockPos at) {
        var l = p.level();
        if (block instanceof Cannon) {
            s = s.cycle(Cannon.AIM);
            l.setBlock(at, s, 2);
        }
        if (block instanceof Grid.Electromagnet) {
            s = s.cycle(Grid.Electromagnet.LEVEL);
            l.setBlock(at, s, 2);
        }
        if (block instanceof Boiler) {
            var works = Works.of(l);
            var b = works.boiler(at);
            var held = p.getMainHandItem();
            if (held.is(Items.WATER_BUCKET)) {
                if (b.water >= Works.DRUM) return "It is **full** of water.";
                if (!p.isCreative()) p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
                return works.fill(l, at, b, Works.DRUM) ? "{+Filled with water.}" : "{-Water hit red-hot iron!}";
            }
            if (p.isShiftKeyDown()) {
                b.shut = !b.shut;
                works.setDirty();
                return b.shut ? "{-Safety valve shut.} No steam is wasted, but **it bursts at 25 bar**." : "{+Safety valve set.} It lets off steam at **10 bar**.";
            }
        }
        return block.report(s, l, at);
    }
}
