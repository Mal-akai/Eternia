package eternia.science;

import eternia.artisans.Ambient;
import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Mana held in iron blocks, one ledger per dimension. Each charged block has a level: how full it is, minus the pull of the
 * magnets on it. The open land sits at zero. Mana always runs downhill, so a south pole draws it in, a north pole drives it
 * out, and a copper line evens out the blocks at its ends. All of it comes from the land's own Mana and goes back there.
 */
final class ManaField extends SavedData {
    private static final SavedDataType<ManaField> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "mana_field"),
        ManaField::new, CompoundTag.CODEC.xmap(ManaField::new, ManaField::write), null);
    /** Ticks for iron to lose half its charge, how much a north pole or an open copper line speeds that up, and the time to fill. */
    static final double HALF_LIFE = 12000, FILL = 200;
    static final int NORTH = 15, AERIAL = 7, REACH = 3, LINE = 48, STEP = 20;

    static final class Cell { double mana; long time; Cell(double mana, long time) { this.mana = mana; this.time = time; } }
    private final Map<Long, Cell> cells = new HashMap<>();
    /** Parts of a point of Mana on their way to or from the land, which counts in whole points. */
    private final Map<String, Double> change = new HashMap<>();

    ManaField() {}
    private ManaField(CompoundTag t) {
        for (String k : t.keySet()) {
            var c = t.getCompoundOrEmpty(k);
            cells.put(Long.parseLong(k), new Cell(c.getDoubleOr("mana", 0), c.getLongOr("time", 0L)));
        }
    }
    private CompoundTag write() {
        var t = new CompoundTag();
        cells.forEach((k, c) -> { var e = new CompoundTag(); e.putDouble("mana", c.mana); e.putLong("time", c.time); t.put(Long.toString(k), e); });
        return t;
    }
    static ManaField of(ServerLevel l) { return l.getDataStorage().computeIfAbsent(TYPE); }

    static double held(ServerLevel l, BlockPos at) { var c = of(l).cells.get(at.asLong()); return c == null ? 0 : c.mana; }

    /** Pull of the magnets in line with this block: +1 against a south pole, -1 against a north pole, fading with the cube of distance. */
    static double pull(ServerLevel l, BlockPos at) {
        double best = l.getBlockState(at).is(Science.STAR.get()) ? .6 : 0;   // Star Metal is its own south pole
        for (var d : Direction.values())
            for (int r = 1; r <= Grid.Electromagnet.REACH; r++) {
                var q = at.relative(d, r);
                if (!eternia.world.Loaded.at(l, q)) break;
                var s = l.getBlockState(q);
                if (s.getBlock() instanceof BarMagnet) {
                    var north = s.getValue(BarMagnet.FACING);
                    if (r <= REACH && north.getAxis() == d.getAxis() && !Metals.hot(l, q)) best += (north == d ? 1 : -1) / (double) (r * r * r);
                    break;
                }
                if (s.getBlock() instanceof Grid.Electromagnet) {
                    var north = s.getValue(Grid.Electromagnet.FACING);
                    if (north.getAxis() == d.getAxis() && !Metals.hot(l, q)) best += (north == d ? 1 : -1) * Grid.Electromagnet.now(l, q, s) / (r * r * r);
                    break;
                }
                if (Metals.capacity(s) > 0) break;   // iron in between draws the field into itself
            }
        return Math.clamp(best, -1, 1);
    }

    double fromLand(ServerLevel l, BlockPos at, double n) {
        String k = Ambient.place(l, at);
        double purse = change.getOrDefault(k, 0d);
        if (purse < n) purse += Ambient.takeLand(l, at, (int) Math.ceil(n - purse));
        double got = Math.min(purse, n);
        change.put(k, purse - got);
        return got;
    }
    void toLand(ServerLevel l, BlockPos at, double n) {
        String k = Ambient.place(l, at);
        double purse = change.getOrDefault(k, 0d) + n;
        int whole = (int) purse;
        if (whole > 0) Ambient.giveLand(l, at, whole);
        change.put(k, purse - whole);
    }

    /** A magnet found iron at its south pole: start keeping track of it. */
    void notice(BlockPos at, long now) { if (cells.putIfAbsent(at.asLong(), new Cell(0, now)) == null) setDirty(); }

    /** The iron a south pole at this place faces, or null. */
    static BlockPos iron(ServerLevel l, BlockPos magnet, Direction south, int reach) {
        for (int r = 1; r <= reach; r++) {
            var q = magnet.relative(south, r);
            if (!eternia.world.Loaded.at(l, q)) return null;
            var s = l.getBlockState(q);
            if (Metals.capacity(s) > 0) return q;
            if (s.getBlock() instanceof BarMagnet) return null;
        }
        return null;
    }

    /** Milliseconds a tick may spend on charged iron. A huge works simply fills and evens out more slowly. */
    private static final double BUDGET = 3;
    private final ArrayDeque<Long> round = new ArrayDeque<>();
    private long begun; private int share;
    /** Every charged block has its turn once a second, a twentieth of them each tick. */
    void turn(ServerLevel l, long now) {
        if (round.isEmpty()) {
            if (cells.isEmpty() || now - begun < STEP && now >= begun) return;
            round.addAll(cells.keySet());
            begun = now;
            share = (round.size() + STEP - 1) / STEP;
        }
        long until = System.nanoTime() + (long) (BUDGET * 1e6);
        for (int i = 0; i < share && !round.isEmpty(); i++) {
            step(l, now, round.poll());
            if (System.nanoTime() > until) return;
        }
    }
    /** The whole field at once, for the launch test. */
    void step(ServerLevel l, long now) { for (long key : new ArrayList<>(cells.keySet())) step(l, now, key); }

    private void step(ServerLevel l, long now, long key) {
        var at = BlockPos.of(key);
        var c = cells.get(key);
        if (c == null || !eternia.world.Loaded.at(l, at)) return;
        double cap = Metals.capacity(l.getBlockState(at));
        if (cap <= 0) { toLand(l, at, c.mana); cells.remove(key); setDirty(); return; }   // mined or replaced
        if (Voids.over(l, Vec3.atCenterOf(at))) { cells.remove(key); setDirty(); return; }   // a void draws it all out at once
        if (Metals.hot(l, at)) { burst(l, at, c.mana); cells.remove(key); setDirty(); return; }
        double pull = pull(l, at), dt = Math.max(0, now - c.time);
        boolean lines = conduct(l, at, c, cap, pull, now);
        double rest = Math.max(0, pull) * cap;
        if (c.mana < rest) {
            double n = (rest - c.mana) * (1 - Math.exp(-dt / FILL));
            c.mana += fromLand(l, at, Grid.Electromagnet.lift(l, at, n, 0, (c.mana + n) / cap));
        }
        else {
            double half = HALF_LIFE / (1 + NORTH * Math.max(0, -pull) + (lines ? AERIAL : 0));
            double lost = (c.mana - rest) * (1 - Math.pow(2, -dt / half));
            c.mana -= lost;
            toLand(l, at, lost);
        }
        c.time = now;
        setDirty();
        if (c.mana < .05 && pull <= 0) { toLand(l, at, c.mana); cells.remove(key); return; }
        double fill = c.mana / cap;
        if (pull > 0 && fill > .95) Research.nearby(l, at, "s2");
        if (fill > .98 && cap >= 18) Research.nearby(l, at, "f3");
        glow(l, at, fill);
    }

    /** Sparks on the outside of the block, more of them the fuller it is. */
    private void glow(ServerLevel l, BlockPos at, double fill) {
        var r = l.getRandom();
        for (int i = (int) (fill * 8 * Math.min(1, 100d / cells.size()) + r.nextDouble()); i > 0; i--) {   // fewer from each when there are many
            var d = Direction.getRandom(r);
            double[] v = {r.nextDouble() - .5, r.nextDouble() - .5, r.nextDouble() - .5};
            v[d.getAxis().ordinal()] = .56 * d.getAxisDirection().getStep();
            l.sendParticles(ParticleTypes.GLOW, at.getX() + .5 + v[0], at.getY() + .5 + v[1], at.getZ() + .5 + v[2], 1, 0, 0, 0, 0);
        }
    }

    private record Stop(BlockPos at, double ohms) {}
    /** Shares Mana along copper and gold. True if a line touches this block but leads to no other iron, so it only leaks. */
    private boolean conduct(ServerLevel l, BlockPos from, Cell a, double cap, double pull, long now) {
        var queue = new ArrayDeque<Stop>();
        var seen = new HashSet<Long>();
        var ends = new HashMap<BlockPos, Double>();
        seen.add(from.asLong());
        queue.add(new Stop(from, 0));
        boolean line = false;
        while (!queue.isEmpty() && seen.size() < LINE * 7) {
            var s = queue.poll();
            for (var d : Direction.values()) {
                var q = s.at.relative(d);
                if (!eternia.world.Loaded.at(l, q) || seen.contains(q.asLong())) continue;
                var state = l.getBlockState(q);
                double good = Metals.conducts(state);
                if (good > 0 && s.ohms < LINE) { line = true; seen.add(q.asLong()); queue.add(new Stop(q, s.ohms + 1 / good)); }
                else if (s.ohms > 0 && Metals.capacity(state) > 0) ends.putIfAbsent(q, s.ohms);
            }
        }
        for (var e : ends.entrySet()) {
            var at = e.getKey();
            if (Metals.hot(l, at)) continue;
            double room = Metals.capacity(l.getBlockState(at));
            var b = cells.get(at.asLong());
            double drop = (a.mana / cap - pull) - ((b == null ? 0 : b.mana) / room - pull(l, at));
            if (drop <= .01) continue;
            double flow = Math.min(a.mana, drop * Math.min(cap, room) * .25 / (1 + e.getValue() / 8));
            if (b == null) { if (flow < .02) continue; cells.put(at.asLong(), b = new Cell(0, now)); }
            double lost = flow * Math.min(.5, e.getValue() * .004);   // resistance: a longer line loses more on the way
            flow = Math.min(flow, room - b.mana + lost);
            if (flow <= lost) continue;
            double lifted = Grid.Electromagnet.lift(l, at, flow, (a.mana - flow) / cap, (b.mana + flow) / room);
            lost *= lifted / flow;
            flow = lifted;
            if (flow <= 0) continue;
            a.mana -= flow;
            b.mana += flow - lost;
            toLand(l, from, lost);
        }
        return line && ends.isEmpty();
    }

    /** Past 770 °C iron is no longer magnetic, and everything it held comes out at once. */
    private void burst(ServerLevel l, BlockPos at, double mana) {
        toLand(l, at, mana);
        if (mana < 2) return;
        var c = Vec3.atCenterOf(at);
        l.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 12 + (int) (mana * 2), .4, .4, .4, .18);
        l.playSound(null, at, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 1f, 1.7f);
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(5))) {
            double dose = mana / Math.max(1, e.position().add(0, e.getBbHeight() / 2, 0).distanceToSqr(c) / 2);
            if (e instanceof ServerPlayer p) {
                if (p.isCreative() || p.isSpectator()) continue;
                int spare = Math.max(0, PlayerPoints.manaMax(p) - PlayerPoints.mana(p));
                PlayerPoints.restoreMana(p, (int) dose);
                dose -= spare;
                if (dose > 0) p.sendOverlayMessage(Emphasis.CHAT.of("{-Hot iron let go of its Mana!}"));
            }
            if (dose >= 1) e.hurtServer(l, l.damageSources().magic(), (float) Math.min(10, dose * .4));
        }
    }

    /** Great heat goes over the land: every piece of iron within reach drops its Mana. Returns how much came out. */
    double scorch(ServerLevel l, BlockPos at, double reach) {
        double sum = 0;
        for (long k : List.copyOf(cells.keySet())) {
            var q = BlockPos.of(k);
            if (!q.closerThan(at, reach)) continue;
            double had = cells.remove(k).mana;
            sum += had;
            burst(l, q, had);
        }
        setDirty();
        return sum;
    }

    /** Drinking from charged iron with an empty hand. Returns how much was taken. */
    int drink(ServerPlayer p, BlockPos at) {
        var c = cells.get(at.asLong());
        int n = c == null ? 0 : (int) Math.min(Math.min(10, c.mana), PlayerPoints.manaMax(p) - PlayerPoints.mana(p));
        if (n <= 0) return 0;
        c.mana -= n;
        setDirty();
        PlayerPoints.restoreMana(p, n);
        return n;
    }

    /** What the last call to pump used, in joules. */
    static double lastWork;
    /**
     * Shaft work moves Mana from the iron behind a pump, or from the land if there is none, into the iron in front, even
     * uphill. The fuller the iron ahead compared with where the Mana comes from, the more work each point takes.
     */
    double pump(ServerLevel l, BlockPos from, BlockPos to, double joules) {
        lastWork = 0;
        double cap = Metals.capacity(l.getBlockState(to)), behind = Metals.capacity(l.getBlockState(from));
        if (cap <= 0 || Metals.hot(l, to)) return 0;
        long now = l.getGameTime();
        var a = cells.get(from.asLong());
        var b = cells.get(to.asLong());
        double level = behind > 0 ? a == null ? 0 : a.mana / behind : 0, ahead = b == null ? 0 : b.mana / cap;
        double each = Works.lift(level, ahead);
        double n = Math.min(joules / each, cap * (1 - ahead));
        if (behind > 0) n = Math.min(n, a == null ? 0 : a.mana);
        else n = n < .001 ? 0 : fromLand(l, from, n);
        if (n < .001) return 0;
        if (behind > 0) a.mana -= n;
        if (b == null) cells.put(to.asLong(), b = new Cell(0, now));
        b.mana += n;
        setDirty();
        lastWork = n * each;
        return n;
    }

    /**
     * Mana runs downhill through a coil, from the iron behind into the iron ahead or out into the land, and does work on
     * the way. A magnet that holds it in place counts against it. Returns the joules it gave.
     */
    double fall(ServerLevel l, BlockPos from, BlockPos to, double joules) {
        double behind = Metals.capacity(l.getBlockState(from)), cap = Metals.capacity(l.getBlockState(to));
        var a = cells.get(from.asLong());
        if (behind <= 0 || a == null || a.mana <= 0 || Metals.hot(l, from)) return 0;
        var b = cells.get(to.asLong());
        double drop = a.mana / behind - pull(l, from) - (cap <= 0 ? 0 : (b == null ? 0 : b.mana) / cap - pull(l, to));
        drop = Math.min(drop, a.mana / behind);   // magnets never add work of their own
        if (drop <= .02) return 0;
        double n = Math.min(joules / (4000 * drop), Math.min(a.mana, behind * drop * .25));
        if (cap > 0) n = Math.min(n, Metals.hot(l, to) ? 0 : cap - (b == null ? 0 : b.mana));
        if (n < .001) return 0;
        double each = 4000 * Math.max(0, drop - n / 2 / behind - (cap > 0 ? n / 2 / cap : 0));   // the levels draw together while it runs
        a.mana -= n;
        if (cap > 0) { if (b == null) cells.put(to.asLong(), b = new Cell(0, l.getGameTime())); b.mana += n; } else toLand(l, to, n);
        setDirty();
        return n * each;
    }
    /** Uses some of what a block holds. It goes back to the land. */
    double spend(ServerLevel l, BlockPos at, double n) {
        double got = draw(at, n);
        toLand(l, at, got);
        return got;
    }
    /** Takes Mana out of a block, for something that will hold it. */
    double draw(BlockPos at, double n) {
        var c = cells.get(at.asLong());
        if (c == null) return 0;
        n = Math.min(n, c.mana);
        c.mana -= n;
        setDirty();
        return n;
    }

    /** Iron draws a spell's Mana into itself. Returns how much it took before it was full. */
    double soak(ServerLevel l, BlockPos at, double mana) {
        if (Metals.hot(l, at)) return 0;
        double cap = Metals.capacity(l.getBlockState(at));
        var c = cells.get(at.asLong());
        double take = Math.min(mana, cap - (c == null ? 0 : c.mana));
        if (take <= 0) return 0;
        if (c == null) cells.put(at.asLong(), c = new Cell(0, l.getGameTime()));
        c.mana += take;
        setDirty();
        return take;
    }

    /** The biggest charge within 24 blocks: where a gauge's needle points. */
    BlockPos strongest(BlockPos from) {
        BlockPos best = null;
        double top = .5;
        for (var e : cells.entrySet()) {
            var at = BlockPos.of(e.getKey());
            double d = at.distSqr(from);
            if (d > 24 * 24 || d < 1) continue;
            double seen = e.getValue().mana / Math.max(4, d) * 16;
            if (seen > top) { top = seen; best = at; }
        }
        return best;
    }

    List<Long> cells() { return new ArrayList<>(cells.keySet()); }
    /** For the launch test: a detached ledger is filled by hand. */
    void set(BlockPos at, double mana, long now) { cells.put(at.asLong(), new Cell(mana, now)); }
    double get(BlockPos at) { var c = cells.get(at.asLong()); return c == null ? 0 : c.mana; }
    double purse(ServerLevel l, BlockPos at) { return change.getOrDefault(Ambient.place(l, at), 0d); }
}
