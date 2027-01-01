package eternia.science;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Electricity: the Arcana Generator, the cable that carries its power, and the machines that only run on it. */
final class Grid {
    private Grid() {}
    /** Volts, the resistance of a metre of 2.5 mm² copper there and back (ohms), and the share of the work a dynamo gives on. */
    static final double VOLTS = 240, OHMS = 2 * 1.72e-8 / 2.5e-6, DYNAMO = .9;
    static final double FULL = 16000, REFINE = 4000;

    /** The share that arrives over this many metres of cable. Current squared times resistance is lost as heat. */
    static double arrives(double watts, double metres) { return Math.max(.05, 1 - watts * OHMS * metres / (VOLTS * VOLTS)); }

    private record Stop(BlockPos at, double metres) {}
    /** Every electric machine on this line, and the share of the power that gets there. Solid copper is so thick that it loses next to nothing. */
    static Map<BlockPos, Double> reach(ServerLevel l, BlockPos source, double watts) {
        var out = new LinkedHashMap<BlockPos, Double>();
        var queue = new ArrayDeque<Stop>();
        var been = new HashSet<Long>();
        been.add(source.asLong());
        queue.add(new Stop(source, 0));
        while (!queue.isEmpty() && been.size() < 1024) {
            var s = queue.poll();
            for (var d : Direction.values()) {
                var q = s.at.relative(d);
                if (!eternia.world.Loaded.at(l, q) || been.contains(q.asLong())) continue;
                var state = l.getBlockState(q);
                if (Metals.conducts(state) > 0) {
                    been.add(q.asLong());
                    if (state.is(Science.CABLE.get())) queue.addLast(new Stop(q, s.metres + 1)); else queue.addFirst(new Stop(q, s.metres));
                } else if (wired(state) > 0) { been.add(q.asLong()); out.put(q, arrives(watts, s.metres)); }
            }
        }
        return out;
    }
    /** Watts a machine takes from a cable. The old machines have a small motor for it. */
    static double wired(BlockState s) {
        if (s.is(Science.PUMP.get()) || s.is(Science.HOIST.get()) || s.is(Science.LATHE.get())) return Works.turned(s);
        return s.is(Science.BATTERY.get()) ? Packs.CHARGE : s.is(Science.NTH_FORGE.get()) || s.is(Science.CORE.get()) ? 20e3 : s.is(Science.NULLIFIER.get()) ? Garden.Nullifier.WATTS : s.is(Science.DECAYER.get()) ? Garden.Decayer.WATTS : s.is(Science.NTH_READER.get()) ? 4000 : s.is(Science.EMITTER.get()) ? Stars.Emitter.MOST : s.is(Science.SECOND.get()) ? Second.WATTS : s.is(Science.FUSION.get()) ? Ring.Fusion.HEATER : s.is(Science.SMASHER.get()) ? Ring.Smasher.WATTS : s.is(Science.PAD.get()) ? Pads.WATTS : s.is(Science.SATURATOR.get()) ? Fields.Saturator.WATTS : s.is(Science.PACIFIER.get()) || s.is(Science.FOUNDRY.get()) ? 8000 : s.is(Science.READER.get()) || s.is(Science.LAB.get()) ? 4000 : s.is(Science.COMPUTER.get()) ? Computer.WATTS : s.is(Science.REFINERY.get()) ? REFINE : s.is(Science.COIL.get()) ? s.getValue(Coil.POWERED) ? FULL : 0
            : s.is(Science.ELECTROMAGNET.get()) ? Electromagnet.watts(Electromagnet.level(s)) + 4000 : s.is(Science.WEATHER.get()) ? eternia.land.Lands.WEATHER : s.is(Science.SHAPER.get()) ? eternia.land.Lands.SHAPER : s.is(Science.RIG.get()) ? Automation.Rig.MOST : s.is(Science.BLOWER.get()) ? Automation.Blower.EACH * Automation.Blower.MANY : s.getBlock() instanceof Automation.Maker m ? m.most() : 0;   // the rest is for the Mana it lifts
    }
    /** What a cable grows an arm to. */
    static boolean joins(BlockState s) {
        return Metals.conducts(s) > 0 || Metals.capacity(s) > 0 || Works.turned(s) > 0 || wired(s) > 0 || s.is(Science.REACTOR.get()) || s.is(Science.FUSION.get()) || s.is(Science.ENGINE.get()) || s.is(Science.TAP.get()) || s.is(Science.BATTERY.get()) || s.is(Science.COMPUTER.get()) || s.is(Science.REFINERY.get()) || s.is(Science.COIL.get()) || s.is(Science.ELECTROMAGNET.get());
    }

    static class Cable extends PipeBlock {
        /** Whether it reaches out to this neighbour. */
        boolean meets(BlockState by, Direction d) { return joins(by); }
        Cable(Properties p) {
            super(4, p);
            var s = defaultBlockState();
            for (var side : PROPERTY_BY_DIRECTION.values()) s = s.setValue(side, false);
            registerDefaultState(s);
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(NORTH, EAST, SOUTH, WEST, UP, DOWN); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var s = defaultBlockState();
            for (var d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), meets(c.getLevel().getBlockState(c.getClickedPos().relative(d)), d));
            return s;
        }
        @Override protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos at, Direction d, BlockPos q, BlockState by, RandomSource r) {
            return s.setValue(PROPERTY_BY_DIRECTION.get(d), meets(by, d));
        }
        @Override protected boolean propagatesSkylightDown(BlockState s) { return true; }
    }

    /**
     * Shafts turn it, or Mana runs through it, and both push current through its coil. Mana gives back what it took to
     * lift it, less the dynamo's tenth, so a pump and a generator together always lose.
     */
    static final class Generator extends Machines.Working {
        static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
        Generator(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        /** The white end touches the block it was placed against; sneaking turns it round. */
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var d = c.getClickedFace();
            return defaultBlockState().setValue(FACING, c.isSecondaryUseActive() ? d.getOpposite() : d);
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { generate(l, at, s.getValue(FACING), Works.of(l), ManaField.of(l)); }
        static void generate(ServerLevel l, BlockPos at, Direction front, Works works, ManaField field) {
            double turning = works.stored(at) * DYNAMO;
            var to = reach(l, at, Math.max(turning, 4000));
            var packs = Packs.packs(l, to);
            to.keySet().removeAll(packs.keySet());
            double wants = works.wants(l, to), used = 0;
            if (wants + works.wants(l, packs) > 1 && turning > .5) {
                used = works.share(l, at, to, Math.min(turning, FULL));
                used += works.share(l, at, packs, Math.min(turning, FULL) - used);   // batteries get what is left over
                works.charge(at, works.stored(at) - used / DYNAMO);
            }
            double left = Math.min(FULL, wants) - used;
            if (left > 1) {
                double made = field.fall(l, at.relative(front.getOpposite()), at.relative(front), left / DYNAMO) * DYNAMO;
                if (made > 0) {
                    used += works.share(l, at, to, made);
                    l.sendParticles(ParticleTypes.GLOW, at.getX() + .5, at.getY() + .9, at.getZ() + .5, 2, .2, .1, .2, 0);
                }
            }
            works.saw(at, used);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var works = Works.of(l);
            double w = works.watts(at);
            if (w > .5) return "{+Giving **" + Machines.watts(w) + "**} at **240 volts**.";
            if (reach(l, at, 1).isEmpty()) return "{-Nothing to power.} Run **Copper Cable** from it to a machine.";
            var from = at.relative(s.getValue(FACING).getOpposite());
            return works.stored(at) < 1 && ManaField.held(l, from) < 1 ? "{-Nothing turns it.} Join it to a wheel or boiler with **Drive Shafts**, or put **charged iron** at its **white end**."
                : "{+Ready.} The machines have **all they need**.";
        }
    }

    /**
     * A coil round an iron core. The field goes with the current, and the heat of the coil with its square, so a magnet
     * twice as strong costs four times the power. A redstone signal turns the current round, and with it the poles.
     */
    static final class Electromagnet extends Machines.Working {
        static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
        static final BooleanProperty POWERED = BlockStateProperties.POWERED;
        static final IntegerProperty LEVEL = IntegerProperty.create("strength", 0, 3);
        static final int REACH = 6;
        Electromagnet(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(POWERED, false).setValue(LEVEL, 0)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, POWERED, LEVEL); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var d = c.getClickedFace();
            return defaultBlockState().setValue(FACING, c.isSecondaryUseActive() ? d.getOpposite() : d).setValue(POWERED, c.getLevel().hasNeighborSignal(c.getClickedPos()));
        }
        /** 1, 2, 4 or 8 bar magnets. */
        static int level(BlockState s) { return 1 << s.getValue(LEVEL); }
        static double watts(double strength) { return 62.5 * strength * strength; }
        static double strength(double watts) { return Math.sqrt(watts / 62.5); }
        /** How strong it is right now, compared with a Bar Magnet; negative while its poles are swapped. */
        static double now(ServerLevel l, BlockPos at, BlockState s) { return strength(Works.of(l).watts(at)) * (s.getValue(POWERED) ? -1 : 1); }

        @Override protected void neighborChanged(BlockState s, Level l, BlockPos at, Block by, net.minecraft.world.level.redstone.Orientation o, boolean moved) {
            boolean on = l.hasNeighborSignal(at);
            if (!l.isClientSide() && on != s.getValue(POWERED)) l.setBlock(at, s.setValue(POWERED, on), 2);
        }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
            l.scheduleTick(at, this, 4);
            if ((l.getGameTime() + at.asLong()) % 20 < 4) work(s, l, at);
            double strong = strength(Works.of(l).watts(at));
            if (strong >= .5) for (var d : new Direction[]{s.getValue(FACING), s.getValue(FACING).getOpposite()}) drag(l, at, d, strong);
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) {
            var works = Works.of(l);
            double used = Math.min(works.stored(at), watts(level(s)));
            works.charge(at, works.stored(at) - used);
            works.saw(at, used);
            if (used < 1) return;
            for (var d : new Direction[]{s.getValue(FACING), s.getValue(FACING).getOpposite()}) {
                var iron = ManaField.iron(l, at, d, REACH);
                if (iron != null) ManaField.of(l).notice(iron, l.getGameTime());
            }
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 2, .35, .35, .35, 0);
        }
        /** The electromagnet whose pull is on this block, or null. */
        static BlockPos on(ServerLevel l, BlockPos at) {
            for (var d : Direction.values()) for (int r = 1; r <= REACH; r++) {
                var q = at.relative(d, r);
                if (!eternia.world.Loaded.at(l, q)) break;
                var s = l.getBlockState(q);
                if (s.getBlock() instanceof Electromagnet && s.getValue(FACING).getAxis() == d.getAxis() && s.getValue(FACING) == d != s.getValue(POWERED)) return q;
                if (s.getBlock() instanceof BarMagnet || s.getBlock() instanceof Electromagnet || Metals.capacity(s) > 0) break;
            }
            return null;
        }
        /** Lifting Mana into fuller iron is work, and the coil pays for it. Otherwise switching one on and off would make power out of nothing. Returns how much it can lift. */
        static double lift(ServerLevel l, BlockPos at, double n, double from, double to) {
            var coil = on(l, at);
            double each = 4000 * Math.max(0, to - from);
            if (coil == null || each <= 0) return n;
            var works = Works.of(l);
            n = Math.min(n, works.stored(coil) / each);
            works.charge(coil, works.stored(coil) - n * each);
            return n;
        }
        /** Either pole of a magnet pulls iron: things lying about, golems, and people in iron armour. */
        static void drag(ServerLevel l, BlockPos at, Direction d, double strong) {
            double far = 1 + strong;
            var face = Vec3.atCenterOf(at).add(d.getUnitVec3().scale(.7));
            var box = new AABB(at.relative(d)).inflate(1.5).expandTowards(d.getUnitVec3().scale(far - 1)).inflate(.5);
            for (var e : l.getEntities((net.minecraft.world.entity.Entity) null, box, x -> x instanceof ItemEntity i && ferrous(i.getItem()) || x instanceof LivingEntity m && armour(m) > 0)) {
                var way = face.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
                double r = way.length();
                if (r < .6 || r > far + 1) continue;
                double pull = e instanceof ItemEntity ? .22 : Math.min(.12, .015 * strong * armour((LivingEntity) e) / 4 / Math.max(1, r / 2));
                e.push(way.scale(pull / r));
                if (e instanceof Player) e.syncVelocity = true;
            }
        }
        /** Pieces of iron on a body: 8 for a golem, which is nothing else. */
        static int armour(LivingEntity e) {
            if (e instanceof IronGolem || e instanceof Worker) return 8;
            if (e instanceof Player p && (p.isCreative() || p.isSpectator())) return 0;
            int n = 0;
            for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) if (ferrous(e.getItemBySlot(slot))) n++;
            return n;
        }
        private static final Map<Item, Boolean> IRON = new HashMap<>();
        static boolean ferrous(ItemStack s) {
            return !s.isEmpty() && IRON.computeIfAbsent(s.getItem(), i -> {
                if (i instanceof BlockItem b && Metals.capacity(b.getBlock().defaultBlockState()) > 0) return true;
                String n = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(i).getPath();
                return n.startsWith("iron_") && !n.endsWith("_ore") || n.startsWith("chainmail_") || n.endsWith("bucket") || n.endsWith("minecart") || n.endsWith("rail") || n.startsWith("exo_")
                    || List.of("shears", "flint_and_steel", "compass", "raw_iron", "machine_parts", "drive_shaft", "bar_magnet", "cannonball", "rifle", "coilgun", "mana_battery", "power_drill", "rune_golem").contains(n);
            });
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            int n = level(s);
            double w = Works.of(l).watts(at);
            return "Set to **" + n + "× a Bar Magnet**, which takes **" + Machines.watts(watts(n)) + "** and more while it draws Mana • " + (w < 1 ? "{-no power: run Copper Cable to it}" : "{+on} with " + Machines.watts(w))
                + " • poles " + (s.getValue(POWERED) ? "**swapped** by redstone" : "as painted") + " • **use** it to change its strength";
        }
    }

    /** Metal sorting and electrolysis. A dropper on top, a barrel underneath, cable to a side. */
    static final class Refinery extends Machines.Working {
        /** This many of one thing make this many of another; less goes to waste with Mana to sort it. */
        record Recipe(Item in, int n, Item out, int makes, int sortedN, int sortedMakes, double joules) {}
        static List<Recipe> recipes() {
            return List.of(new Recipe(Items.RAW_IRON, 2, Items.IRON_INGOT, 3, 2, 4, 40e3), new Recipe(Items.RAW_COPPER, 2, Items.COPPER_INGOT, 3, 2, 4, 40e3),
                new Recipe(Items.RAW_GOLD, 2, Items.GOLD_INGOT, 3, 2, 4, 40e3),
                new Recipe(eternia.forging.Forging.MAGISTEEL.get(), 3, eternia.forging.Forging.PURE.get(), 1, 2, 1, 120e3),
                new Recipe(Items.COAL, 8, Science.GRAPHITE_ITEM.get(), 1, 8, 1, 200e3), new Recipe(Science.URANIUM.get(), 8, Science.ENRICHED.get(), 1, 6, 1, 2e6),
                new Recipe(Items.ICE, 8, Science.DEUTERIUM.get(), 1, 8, 1, 1e6));   // heavy water freezes at 3.8 degrees, so ice is where to look for it
        }
        Refinery(Properties p) { super(p); }
        static Recipe next(Container in) { for (var r : recipes()) if (in.countItem(r.in) >= Math.min(r.n, r.sortedN)) return r; return null; }
        static BlockPos charged(ServerLevel l, BlockPos at, ManaField f) {
            for (var d : Direction.Plane.HORIZONTAL) if (f.get(at.relative(d)) >= 1) return at.relative(d);
            return null;
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { refine(l, at, Works.of(l), ManaField.of(l)); }
        static void refine(ServerLevel l, BlockPos at, Works works, ManaField field) {
            double have = works.stored(at), done = works.cut(at);
            var in = l.getBlockEntity(at.above()) instanceof Container c ? c : null;
            var out = l.getBlockEntity(at.below()) instanceof Container c ? c : null;
            var r = in == null || out == null ? null : next(in);
            var iron = charged(l, at, field);
            boolean ready = r != null && in.countItem(r.in) >= (iron == null ? r.n : r.sortedN) && Works.space(out, r.out, r.sortedMakes) >= 0;
            double used = ready ? Math.min(have, REFINE) : 0;
            works.charge(at, have - used);
            works.saw(at, used);
            done += used;
            if (ready && done >= r.joules) {
                done -= r.joules;
                if (iron != null) field.spend(l, iron, 1);
                Works.take(in, r.in, iron == null ? r.n : r.sortedN);
                Works.put(out, r.out, iron == null ? r.makes : r.sortedMakes);
                in.setChanged();
                l.playSound(null, at, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, .7f, .8f);
            }
            if (used > 0) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.getX() + .5, at.getY() + .8, at.getZ() + .5, 4, .3, .1, .3, .02);
            works.cut(at, done);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            if (!(l.getBlockEntity(at.above()) instanceof Container in)) return "Put a **dropper on top** with raw iron, copper, gold, Mythril Ingots, **coal** for graphite, **raw uranium** to enrich it, or **ice** for Heavy Hydrogen.";
            if (!(l.getBlockEntity(at.below()) instanceof Container out)) return "Put a **barrel underneath**.";
            var r = next(in);
            boolean mana = charged(l, at, ManaField.of(l)) != null;
            if (r == null || in.countItem(r.in) < (mana ? r.sortedN : r.n)) return "It needs **2 raw iron, copper or gold**, **Mythril Ingots**, **8 coal**, **8 raw uranium** or **8 ice** on top.";
            if (Works.space(out, r.out, r.sortedMakes) < 0) return "{-The barrel is full.}";
            double w = Works.of(l).watts(at);
            return (w > 0 ? "{+Refining} with **" + Machines.watts(w) + "** of 4.0 kW" : "{-No power.} Run **Copper Cable** to it")
                + (mana ? " • {+Mana sorts the metal: less is wasted}" : " • put **charged iron beside it** to waste less");
        }
    }

    /** A Tesla coil. It has no idea who its friends are. */
    static final class Coil extends Machines.Working {
        static final BooleanProperty POWERED = BlockStateProperties.POWERED;
        Coil(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(POWERED, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(POWERED); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(POWERED, c.getLevel().hasNeighborSignal(c.getClickedPos())); }
        @Override protected void neighborChanged(BlockState s, Level l, BlockPos at, Block by, net.minecraft.world.level.redstone.Orientation o, boolean moved) {
            boolean on = l.hasNeighborSignal(at);
            if (!l.isClientSide() && on != s.getValue(POWERED)) l.setBlock(at, s.setValue(POWERED, on), 2);
        }
        /** Freau's rule, measured on many real coils: a spark is 1.7 inches long for every root watt. */
        static double spark(double watts) { return 1.7 * .0254 * Math.sqrt(watts); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) {
            var works = Works.of(l);
            double joules = Math.min(works.stored(at), FULL);
            works.saw(at, 0);
            if (!s.getValue(POWERED) || joules < 1000) return;
            var tip = Vec3.atCenterOf(at).add(0, 1.1, 0);
            if (!Arcs.discharge(l, tip, spark(joules), (float) (joules / 2000))) return;
            works.charge(at, works.stored(at) - joules);
            works.saw(at, joules);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            double w = Math.min(FULL, Works.of(l).stored(at));
            return (s.getValue(POWERED) ? w < 1000 ? "{-Not enough power.} Run **Copper Cable** to it." : "{+On.} It strikes the nearest thing within **" + Machines.one(spark(w)) + " blocks**, {-you too}."
                : "**Off.** Give it a **redstone signal** to switch it on.") + " More power, longer sparks: **5.5 blocks at 16 kW**. A **lightning rod** draws them away.";
        }
    }
}
