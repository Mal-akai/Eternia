package eternia.science;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;

/** Machines that work while you do something else: a rig that brings up ore, and air tubes that carry and sort things. The plan is in docs/AUTOMATION.md. */
final class Automation {
    private Automation() {}

    // ---- the Drill Rig ----

    /**
     * Drills narrow holes to every ore round it, from the top down, and packs them with crushed stone again. So the land
     * stays as it is and only the ore is gone. When there is none left it goes on under the bedrock, which never ends.
     */
    static final class Rig extends Machines.Working {
        /** The most watts it takes, joules for an ore of ordinary hardness, and how many times as much one costs from the deep. */
        static final double MOST = 2e6, EACH = 1e6, DEEP = 10;
        /** Chunks round its own, and the milliseconds it may look for ore in one second. */
        static final int WIDE = 1, LOOK = 2;
        private static final int AREA = (2 * WIDE + 1) * (2 * WIDE + 1);
        private static final String KEPT = "kept";
        Rig(Properties p) { super(p); }

        /** What comes up from below the bedrock, how many at once, and how often. */
        private record Vein(java.util.function.Supplier<Item> item, int n, int weight) {}
        private static final List<Vein> VEINS = List.of(new Vein(() -> Items.RAW_IRON, 1, 30), new Vein(() -> Items.RAW_COPPER, 3, 22), new Vein(() -> Items.COAL, 2, 16), new Vein(() -> Items.REDSTONE, 4, 10),
            new Vein(() -> Items.RAW_GOLD, 1, 8), new Vein(() -> Items.LAPIS_LAZULI, 4, 6), new Vein(() -> Items.QUARTZ, 2, 4), new Vein(() -> Items.DIAMOND, 1, 2), new Vein(() -> Science.URANIUM.get(), 1, 2));
        static ItemStack vein(RandomSource r) {
            int n = r.nextInt(VEINS.stream().mapToInt(Vein::weight).sum());
            for (var v : VEINS) if ((n -= v.weight) < 0) return new ItemStack(v.item.get(), v.n);
            return ItemStack.EMPTY;
        }

        /** How far it has looked (a section of a chunk, and a block in it), and how much it has brought up. */
        record Way(long cursor, int mined) {
            static Way of(Works works, BlockPos at) {
                var g = works.program(at);
                if (g == null || g.spell().equals(KEPT)) return new Way(0, 0);
                var s = g.spell().split(",");
                return new Way(Long.parseLong(s[0]), Integer.parseInt(s[1]));
            }
            void keep(Works works, BlockPos at) { var g = works.program(at); works.program(at, new Works.Program(cursor + "," + mined, g == null ? "" : g.owner())); }
        }
        static boolean ore(BlockState s) { return s.is(net.neoforged.neoforge.common.Tags.Blocks.ORES) && !s.hasBlockEntity(); }
        private static int layers(ServerLevel l, BlockPos at) { return SectionPos.blockToSectionCoord(at.getY() - 1) - l.getMinSectionY() + 1; }
        private static boolean finished(ServerLevel l, BlockPos at, Way w) { return w.cursor >> 12 >= (long) layers(l, at) * AREA; }
        private static boolean endless(ServerLevel l) { return l.dimension() == Level.OVERWORLD; }

        /** The next ore from here on, or null: either there is none, or it has looked long enough for now. {@code to[0]} is how far it got. */
        static BlockPos seek(ServerLevel l, BlockPos at, long[] to) {
            long until = System.nanoTime() + LOOK * 1_000_000L, end = (long) layers(l, at) * AREA;
            int cx = at.getX() >> 4, cz = at.getZ() >> 4, top = SectionPos.blockToSectionCoord(at.getY() - 1);
            Predicate<BlockState> ore = Rig::ore;
            while (to[0] >> 12 < end) {
                int part = (int) (to[0] >> 12), sy = top - part / AREA, x = cx - WIDE + part % AREA % (2 * WIDE + 1), z = cz - WIDE + part % AREA / (2 * WIDE + 1);
                var chunk = l.getChunkSource().getChunkNow(x, z);
                if (chunk == null) return null;
                var section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                if (!section.hasOnlyAir() && section.maybeHas(ore)) for (int i = (int) (to[0] & 4095); i < 4096; i++) {
                    int dx = i & 15, dz = i >> 4 & 15, dy = 15 - (i >> 8), y = (sy << 4) + dy;
                    if (y >= at.getY() || !ore(section.getBlockState(dx, dy, dz))) continue;
                    to[0] = (long) part << 12 | i;
                    return new BlockPos((x << 4) + dx, y, (z << 4) + dz);
                }
                to[0] = (long) (part + 1) << 12;
                if (System.nanoTime() > until) return null;
            }
            return null;
        }
        /** The rock an ore leaves behind. */
        static BlockState rock(BlockState ore, BlockPos q) {
            String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(ore.getBlock()).getPath();
            return (n.startsWith("nether") || n.equals("ancient_debris") ? Blocks.NETHERRACK : n.contains("deepslate") || q.getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState();
        }

        @Override public void setPlacedBy(Level level, BlockPos at, BlockState s, LivingEntity by, ItemStack stack) {
            if (!(level instanceof ServerLevel l) || !(by instanceof ServerPlayer p)) return;
            String no = eternia.settle.Settle.keeps(p, at, 24);
            Works.of(l).program(at, new Works.Program(no == null ? "0,0" : KEPT, p.getStringUUID()));
            if (no != null) p.sendSystemMessage(eternia.text.Emphasis.CHAT.of(no));
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
        /** Why it does nothing, or null. */
        static String stopped(ServerLevel l, BlockPos at, Works works) {
            if (l.hasNeighborSignal(at)) return "**Off:** a redstone signal stops it.";
            var g = works.program(at);
            if (g != null && g.spell().equals(KEPT)) return "{-This is someone else's city.} Only its own people may drill here.";
            if (eternia.city.town.Town.near(l, at, 32)) return "{-Too close to a city.} Its wards hold the land as it is.";
            if (outs(l, at).isEmpty()) return "{-Nowhere to put the ore.} Put a **chest or barrel beside it**.";
            return null;
        }
        /** The containers at its sides. */
        private static List<Direction> outs(ServerLevel l, BlockPos at) { return Direction.Plane.HORIZONTAL.stream().filter(d -> holds(l, at.relative(d))).toList(); }

        /** One second. Returns how many things came up. */
        static int run(ServerLevel l, BlockPos at, Works works) {
            works.saw(at, 0);
            if (stopped(l, at, works) != null) return 0;
            var way = Way.of(works, at);
            double have = works.stored(at), held = works.cut(at);
            if (have < 1) return 0;
            int got = 0;
            boolean done = finished(l, at, way), full = false;
            long cursor = way.cursor;
            double all = held + Math.min(have, MOST), left = all, wants = 0;
            for (int i = 0; i < 8; i++) {
                List<ItemStack> things;
                BlockPos q = null;
                BlockState was = null;
                if (done) {
                    if (!endless(l) || left < (wants = EACH * DEEP)) break;
                    things = List.of(vein(l.getRandom()));
                } else {
                    long[] to = {cursor};
                    q = seek(l, at, to);
                    cursor = to[0];
                    if (q == null) { done = cursor >> 12 >= (long) layers(l, at) * AREA; if (done) continue; wants = EACH; break; }
                    was = l.getBlockState(q);
                    if (!eternia.world.Disasters.wild(l, q, 3)) { cursor++; continue; }   // part of something built
                    if (left < (wants = EACH * Math.max(1, was.getDestroySpeed(l, q) / 3))) break;
                    things = Block.getDrops(was, l, q, null, null, new ItemStack(Items.NETHERITE_PICKAXE));
                }
                if (!fits(l, at, things)) { full = true; break; }
                for (var t : things) put(l, at, t);
                left -= wants; wants = 0; got++;
                if (q != null) { l.setBlock(q, rock(was, q), 2); cursor++; }
            }
            // It takes what it needs for the next one and no more, so a full chest or a dry well costs nothing.
            double keep = full ? Math.min(left, held) : Math.min(left, wants), used = Math.max(0, all - left + keep - held);
            works.charge(at, have - Math.min(have, used));
            works.cut(at, keep);
            works.saw(at, used);
            if (cursor != way.cursor || got > 0) new Way(cursor, way.mined + got).keep(works, at);
            if (used > 1) {
                l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), at.getX() + .5, at.getY() + .15, at.getZ() + .5, 14, .4, .05, .4, .1);
                l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.getX() + .5, at.getY() + 1.9, at.getZ() + .5, 1, .1, .1, .1, .01);
                l.playSound(null, at, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .35f, .5f);
            }
            return got;
        }
        /** Whether all of it finds room beside the rig, tried on copies. */
        private static boolean fits(ServerLevel l, BlockPos at, List<ItemStack> things) {
            for (var t : things) {
                int left = t.getCount();
                for (var d : outs(l, at)) left -= room(l, at.relative(d), d.getOpposite(), t);
                if (left > 0) return false;
            }
            return true;
        }
        private static void put(ServerLevel l, BlockPos at, ItemStack t) {
            var left = t.copy();
            for (var d : outs(l, at)) { if (left.isEmpty()) return; left = give(l, at.relative(d), d.getOpposite(), left); }
            if (!left.isEmpty()) Block.popResource(l, at.above(), left);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var works = Works.of(l);
            String no = stopped(l, at, works);
            if (no != null) return no;
            var way = Way.of(works, at);
            boolean done = finished(l, at, way);
            double w = works.watts(at);
            String where = !done ? "Drilling at **Y " + Math.max(l.getMinY(), at.getY() - (int) ((way.cursor >> 12) / AREA * 16)) + "**" : endless(l) ? "The ore here is gone. {+Drilling below the bedrock}, which never runs out but takes **10 times the power**" : "{-No ore left here.} Move it **48 blocks**";
            if (done && !endless(l)) return where + ". It brought up **" + way.mined + "**.";
            return where + " • " + (w > 1 ? "using **" + Machines.watts(w) + "** of 2.0 MW" : works.stored(at) > 1 ? "{-waiting: the chest is full}" : "{-no power: run Copper Cable to it}") + " • brought up **" + way.mined + "**";
        }
    }

    // ---- things in containers ----

    /** Whether things can be put here. */
    static boolean holds(LevelReader l, BlockPos q) { return l.getBlockEntity(q) instanceof Container || eternia.settle.Settle.store(l.getBlockState(q)); }
    /** How many of this would fit, coming in through this face. A City Store takes only what the city has a use for. */
    static int room(ServerLevel l, BlockPos q, Direction face, ItemStack x) {
        if (eternia.settle.Settle.store(l.getBlockState(q))) return eternia.settle.Settle.deliver(l, q, x.copy(), false);
        var c = HopperBlockEntity.getContainerAt(l, q);
        if (c == null) return 0;
        int n = 0;
        for (int i : slots(c, face)) {
            var has = c.getItem(i);
            if (!c.canPlaceItem(i, x) || c instanceof WorldlyContainer w && !w.canPlaceItemThroughFace(i, x, face)) continue;
            if (has.isEmpty()) n += c.getMaxStackSize(x); else if (ItemStack.isSameItemSameComponents(has, x)) n += Math.max(0, c.getMaxStackSize(x) - has.getCount());
            if (n >= x.getCount()) return x.getCount();
        }
        return n;
    }
    private static int[] slots(Container c, Direction face) { return c instanceof WorldlyContainer w ? w.getSlotsForFace(face) : java.util.stream.IntStream.range(0, c.getContainerSize()).toArray(); }
    /** Puts it in and returns what did not fit. */
    static ItemStack give(ServerLevel l, BlockPos q, Direction face, ItemStack x) {
        if (eternia.settle.Settle.store(l.getBlockState(q))) { x.shrink(eternia.settle.Settle.deliver(l, q, x, true)); return x; }
        var c = HopperBlockEntity.getContainerAt(l, q);
        return c == null ? x : HopperBlockEntity.addItem(null, c, x, face);
    }

    // ---- Air Tubes ----

    /** Glass pipe. A thing in it rides on the difference in air pressure, as letters did under Paris for a hundred years. */
    static final class Tube extends PipeBlock {
        Tube(Properties p) {
            super(6, p);
            var s = defaultBlockState();
            for (var side : PROPERTY_BY_DIRECTION.values()) s = s.setValue(side, false);
            registerDefaultState(s);
        }
        static boolean meets(LevelReader l, BlockPos q) { var s = l.getBlockState(q); return s.getBlock() instanceof Tube || s.getBlock() instanceof Blower || holds(l, q); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(NORTH, EAST, SOUTH, WEST, UP, DOWN); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
            var s = defaultBlockState();
            for (var d : Direction.values()) s = s.setValue(PROPERTY_BY_DIRECTION.get(d), meets(c.getLevel(), c.getClickedPos().relative(d)));
            return s;
        }
        @Override protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos at, Direction d, BlockPos q, BlockState by, RandomSource r) { return s.setValue(PROPERTY_BY_DIRECTION.get(d), meets(l, q)); }
        @Override protected boolean propagatesSkylightDown(BlockState s) { return true; }
    }

    /** A fan that takes things out of the containers that touch it and blows them through the tubes that touch it. */
    static final class Blower extends Machines.Working {
        /** Joules for each thing, and how many go in one second. */
        static final double EACH = 250;
        static final int MANY = 32, TUBES = 512;
        Blower(Properties p) { super(p); }

        /** An end of the tubes: a container, and the face a tube comes in at. */
        record End(BlockPos at, Direction face, Item label) {}
        /** Every end that can be reached, the nearest first. What the blower takes from is no end. */
        static List<End> ends(ServerLevel l, BlockPos at) {
            var from = new HashSet<BlockPos>();
            for (var d : Direction.values()) if (holds(l, at.relative(d))) { from.add(at.relative(d)); var o = half(l, at.relative(d)); if (o != null) from.add(o); }
            var queue = new ArrayDeque<BlockPos>();
            Set<BlockPos> been = new HashSet<>();
            Map<BlockPos, End> out = new LinkedHashMap<>();
            been.add(at);
            queue.add(at);
            while (!queue.isEmpty() && been.size() < TUBES) {
                var q = queue.poll();
                for (var d : Direction.values()) {
                    var n = q.relative(d);
                    if (been.contains(n) || !eternia.world.Loaded.at(l, n)) continue;
                    if (l.getBlockState(n).getBlock() instanceof Tube) { been.add(n); queue.add(n); }
                    else if (!q.equals(at) && !from.contains(n) && !out.containsKey(n) && holds(l, n)) out.put(n, new End(n, d.getOpposite(), label(l, n)));
                }
            }
            return new ArrayList<>(out.values());
        }
        private static BlockPos half(ServerLevel l, BlockPos q) {
            var s = l.getBlockState(q);
            return s.getBlock() instanceof ChestBlock && s.getValue(ChestBlock.TYPE) != net.minecraft.world.level.block.state.properties.ChestType.SINGLE ? q.relative(ChestBlock.getConnectedDirection(s)) : null;
        }
        /** What an item frame on it shows, or null. */
        private static Item label(ServerLevel l, BlockPos q) {
            for (var f : l.getEntitiesOfClass(ItemFrame.class, new AABB(q).inflate(.2), x -> !x.getItem().isEmpty())) if (f.blockPosition().relative(f.getDirection().getOpposite()).equals(q)) return f.getItem().getItem();
            return null;
        }
        /** How much this thing belongs there; 0 for not at all. A label goes first, then more of the same, then the city, then an empty chest. */
        static int fit(ServerLevel l, End e, ItemStack x) {
            if (e.label != null) return e.label == x.getItem() ? 5 : 0;
            if (eternia.settle.Settle.store(l.getBlockState(e.at))) return 3;
            var c = HopperBlockEntity.getContainerAt(l, e.at);
            if (c == null) return 0;
            if (c.hasAnyMatching(i -> i.is(x.getItem()))) return 4;
            return c.getContainerSize() < 27 ? 0 : c.isEmpty() ? 2 : 1;   // a machine takes only what it has or what its label says
        }

        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
        /** One second. Returns how many things went. */
        static int run(ServerLevel l, BlockPos at, Works works) {
            works.saw(at, 0);
            int most = (int) Math.min(MANY, works.stored(at) / EACH), went = 0;
            if (most < 1 || l.hasNeighborSignal(at)) return 0;
            List<End> ends = null;
            for (var d : Direction.values()) {
                var c = HopperBlockEntity.getContainerAt(l, at.relative(d));
                if (c == null || c.isEmpty()) continue;
                if (ends == null && (ends = ends(l, at)).isEmpty()) return 0;
                for (int i : slots(c, d.getOpposite())) {
                    var x = c.getItem(i);
                    if (x.isEmpty() || c instanceof WorldlyContainer w && !w.canTakeItemThroughFace(i, x, Direction.DOWN)) continue;
                    for (int rank = 5; rank > 0 && went < most && !x.isEmpty(); rank--) for (var e : ends) {
                        if (went >= most || x.isEmpty()) break;
                        if (fit(l, e, x) != rank) continue;
                        int n = Math.min(room(l, e.at, e.face, x), Math.min(x.getCount(), most - went));
                        if (n <= 0) continue;
                        var some = x.copyWithCount(n);
                        int back = give(l, e.at, e.face, some).getCount();
                        x.shrink(n - back);
                        went += n - back;
                        l.sendParticles(ParticleTypes.POOF, e.at.getX() + .5 + e.face.getStepX() * .6, e.at.getY() + .5 + e.face.getStepY() * .6, e.at.getZ() + .5 + e.face.getStepZ() * .6, 2, .1, .1, .1, .01);
                    }
                    if (x.isEmpty()) c.setItem(i, ItemStack.EMPTY);
                    if (went >= most) break;
                }
                c.setChanged();
                if (went >= most) break;
            }
            if (went > 0) {
                works.charge(at, works.stored(at) - went * EACH);
                works.saw(at, went * EACH);
                l.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + 1.05, at.getZ() + .5, 2, .15, .02, .15, .02);
                l.playSound(null, at, SoundEvents.BREEZE_INHALE, SoundSource.BLOCKS, .15f, 1.6f);
            }
            return went;
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            if (l.hasNeighborSignal(at)) return "**Off:** a redstone signal stops it.";
            if (Direction.stream().noneMatch(d -> l.getBlockEntity(at.relative(d)) instanceof Container)) return "{-Nothing to take from.} Put it against a **chest or barrel**.";
            int n = ends(l, at).size();
            if (n == 0) return "{-Nowhere to send things.} Run **Air Tubes** from it to another **chest, machine or City Store**.";
            double w = Works.of(l).watts(at);
            return (w > 0 ? "{+Moving **" + Math.round(w / EACH) + " items** a second}" : Works.of(l).stored(at) < EACH ? "{-No power.} Run **Copper Cable** to it" : "{+Ready.} Nothing to move, or no room")
                + " • **" + n + (n == 1 ? " place" : " places") + "** to send to • an **item frame** on a chest says what goes in it";
        }
    }
}
