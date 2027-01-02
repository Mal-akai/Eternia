package eternia.settle;

import eternia.folk.Citizen;
import eternia.world.Loaded;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/** The builders: one block after another from the City Store, first what is new, then what is broken. */
final class Crew {
    private Crew() {}
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    static boolean loaded(ServerLevel l, Settlement s, Settlement.Site x) { var p = s.plan(x); return Loaded.area(l, x.world(p.low()).offset(-1, 0, -1), x.world(p.high()).offset(1, 0, 1)) && Loaded.area(l, x.world(new BlockPos(p.low().getX(), 0, p.high().getZ())), x.world(new BlockPos(p.high().getX(), 0, p.low().getZ()))); }

    /** The building they are busy with: the first unfinished one, then the first broken one. */
    static Settlement.Site busy(Settlement s) {
        for (var x : s.sites) if (!x.done) return x;
        for (var x : s.sites) if (!x.broken.isEmpty()) return x;
        return null;
    }

    /** One tick of work. {@code speed} is 0 while the founder is not playing. */
    static void tick(ServerLevel l, Settlement s, double speed) {
        if (l.getGameTime() % 40 == 0) scan(l, s);
        var x = busy(s);
        if (x == null) { s.labour = 0; s.lacks = null; return; }
        boolean here = loaded(l, s, x);
        long hands = Math.max(1, s.people.stream().filter(p -> p.role.equals("builder")).count());
        if (!s.people.isEmpty()) s.labour = Math.min(Rules.WAITING, s.labour + speed * hands / Rules.STROKE * (here ? 1 : Rules.AWAY));
        if (!here) return;
        // What waited for somebody to come back goes up quickly, but still so that they see it happen.
        for (int n = s.labour > 40 ? 6 : 2; n > 0 && s.labour >= 1; n--) { if (!step(l, s, x)) { s.labour = Math.min(s.labour, 40); return; } s.labour--; if (x.done && x.broken.isEmpty()) return; }
    }

    /** Puts up one block. False when nothing could be done now. */
    static boolean step(ServerLevel l, Settlement s, Settlement.Site x) {
        var cells = s.plan(x).cells();
        if (x.done) {
            var i = x.broken.peek(); if (i == null) return false;
            var c = cells.get(i);
            if (!missing(l, x, c)) { x.broken.poll(); return true; }
            if (!place(l, s, x, c)) return false;
            x.broken.poll(); return true;
        }
        for (int looked = 0; x.cursor < cells.size() && looked < 400; looked++) {
            var c = cells.get(x.cursor); var at = x.world(c.at()); var now = l.getBlockState(at);
            boolean right = c.state().isAir() ? now.isAir() || !Ground.natural(now) : now.is(c.state().getBlock()) || Stuff.second(c.state()) && !now.is(c.state().getBlock());
            if (right) { x.cursor++; continue; }
            if (!place(l, s, x, c)) return false;
            x.cursor++; return true;
        }
        if (x.cursor < cells.size()) return true;
        x.done = true; x.broken.clear(); x.damage = 0;
        settle(l, s, x);
        Paths.tread(l, s, x);
        Life.finished(l, s, x);
        return true;
    }

    private static boolean place(ServerLevel l, Settlement s, Settlement.Site x, Plans.Cell c) {
        var at = x.world(c.at()); var want = x.state(c.state()); var now = l.getBlockState(at);
        if (want.isAir()) {
            if (now.is(BlockTags.LOGS)) s.add(Stuff.WOOD, 2); else if (now.is(BlockTags.BASE_STONE_OVERWORLD)) s.add(Stuff.STONE, 1);
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, now), at.getX() + .5, at.getY() + .5, at.getZ() + .5, 6, .3, .3, .3, 0);
            l.setBlock(at, want, Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            stroke(l, s, at); return true;
        }
        if (!Ground.natural(now) && !now.is(Blocks.FIRE) && !(now.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock)) return true;   // somebody built here: leave it
        var stuff = Stuff.of(want); int cost = x.done || s.designs.containsKey(x.plan) ? Stuff.cost(want) : 1;
        if (stuff != null && !Stuff.second(want) && s.has(stuff) < cost) { s.lacks = stuff; return false; }
        if (!want.getCollisionShape(l, at).isEmpty() && !l.getEntitiesOfClass(Player.class, new AABB(at)).isEmpty()) return false;
        if (stuff != null && !Stuff.second(want)) s.add(stuff, -cost);
        s.lacks = null;
        put(l, at, want);
        // A door and a bed go up whole.
        if (want.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) put(l, at.above(), want.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        if (want.hasProperty(BlockStateProperties.BED_PART)) put(l, at.relative(want.getValue(BlockStateProperties.HORIZONTAL_FACING)), want.setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        if (c.at().getY() == 0) footing(l, s, at);
        l.playSound(null, at, want.getSoundType(l, at, null).getPlaceSound(), SoundSource.BLOCKS, .7f, .9f + l.getRandom().nextFloat() * .2f);
        stroke(l, s, at);
        return true;
    }
    private static void put(ServerLevel l, BlockPos at, BlockState want) {
        l.setBlock(at, joins(want) ? Block.updateFromNeighbourShapes(want, l, at) : want, QUIET);
        for (var d : Direction.values()) { var q = at.relative(d); var n = l.getBlockState(q); if (joins(n)) { var m = Block.updateFromNeighbourShapes(n, l, q); if (m != n) l.setBlock(q, m, QUIET); } }
    }
    private static boolean joins(BlockState s) { return s.getBlock() instanceof FenceBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof IronBarsBlock || s.getBlock() instanceof StairBlock; }
    /** Stone under a floor that would hang in the air. It costs nothing. */
    private static void footing(ServerLevel l, Settlement s, BlockPos at) {
        var stones = Draft.Palette.of(s.land).stones();
        for (int i = 1; i <= Ground.SLOPE + 1; i++) {
            var q = at.below(i); var n = l.getBlockState(q);
            if (!n.isAir() && !n.canBeReplaced() && !n.is(BlockTags.LEAVES)) return;
            l.setBlock(q, Draft.b(stones[Draft.grain(q.getX(), q.getY(), q.getZ()) % stones.length]), QUIET);
        }
    }
    /** Lets light, water and shapes catch up once a building stands. */
    private static void settle(ServerLevel l, Settlement s, Settlement.Site x) {
        for (var c : s.plan(x).cells()) { var at = x.world(c.at()); var n = l.getBlockState(at); if (joins(n)) l.setBlock(at, Block.updateFromNeighbourShapes(n, l, at), QUIET); else if (!n.getFluidState().isEmpty()) l.scheduleTick(at, n.getFluidState().getType(), 5); }
    }
    /** The builder who stands closest is seen doing it. */
    private static void stroke(ServerLevel l, Settlement s, BlockPos at) {
        if (++s.stroke % 2 != 0) return;
        for (var p : s.people) if (p.role.equals("builder") && l.getEntity(p.body) instanceof Citizen c && c.blockPosition().closerThan(at, 14)) { c.strike(at); if (c.getRandom().nextInt(40) == 0) c.tell("There we go."); return; }
    }

    // ---- damage ----

    /** Only what costs something is ever mended: grass, water and crops look after themselves. */
    static boolean counts(BlockState s) { return !s.isAir() && Stuff.of(s) != null && !Stuff.second(s); }
    static boolean missing(ServerLevel l, Settlement.Site x, Plans.Cell c) {
        if (!counts(c.state()) || x.left.contains(c.at().asLong())) return false;
        var n = l.getBlockState(x.world(c.at()));
        return !n.is(c.state().getBlock()) && (n.isAir() || n.canBeReplaced() || n.is(Blocks.FIRE) || n.is(Blocks.COBWEB) || n.is(Blocks.VINE));
    }
    private static void scan(ServerLevel l, Settlement s) {
        if (s.sites.isEmpty()) return;
        var x = s.sites.get(Math.floorMod(s.scan++, s.sites.size()));
        if (x.done && loaded(l, s, x)) look(l, s, x);
    }
    static void look(ServerLevel l, Settlement s, Settlement.Site x) {
        var cells = s.plan(x).cells(); int all = 0; var gone = new java.util.ArrayDeque<Integer>();
        for (int i = 0; i < cells.size(); i++) { if (!counts(cells.get(i).state())) continue; all++; if (missing(l, x, cells.get(i))) gone.add(i); }
        x.broken = gone; x.damage = all == 0 ? 0 : gone.size() / (double) all;
    }
    /** A friend took this out themselves: it stays out. */
    static void taken(Settlement s, BlockPos at) {
        for (var x : s.sites) { if (!x.done || !x.at.closerThan(at, 40)) continue; for (var c : s.plan(x).cells()) if (counts(c.state()) && x.world(c.at()).equals(at)) { x.left.add(c.at().asLong()); return; } }
    }
    /** Whether the store would pay to put this block back. */
    static boolean mends(Settlement s, BlockPos at, BlockState now) {
        for (var x : s.sites) if (x.at.closerThan(at, 40)) for (var c : s.plan(x).cells()) if (counts(c.state()) && now.is(c.state().getBlock()) && x.world(c.at()).equals(at)) return !x.left.contains(c.at().asLong());
        return false;
    }
    /** Where a builder stands for this building: round its edge, a new spot now and then. */
    static BlockPos side(Settlement s, Settlement.Site x, int n) {
        var p = s.plan(x); int w = p.wide() + 2, d = p.deep() + 2, i = Math.floorMod(n * 7, 2 * (w + d));
        int lx = p.low().getX() - 1, lz = p.low().getZ() - 1;
        var c = i < w ? new BlockPos(lx + i, 1, lz) : i < w + d ? new BlockPos(lx + w, 1, lz + i - w) : i < 2 * w + d ? new BlockPos(lx + i - w - d, 1, lz + d) : new BlockPos(lx, 1, lz + i - 2 * w - d);
        return x.world(c);
    }
    /** Takes a building off the list. What stands keeps standing. */
    static void drop(Settlement s, Settlement.Site x) { s.sites.remove(x); for (var p : s.people) { if (p.home == x.id) p.home = -1; if (p.job == x.id) p.job = -1; } }
    static List<Settlement.Site> open(Settlement s) { return s.sites.stream().filter(x -> !x.done).toList(); }
}
