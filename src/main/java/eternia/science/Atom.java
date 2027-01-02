package eternia.science;

import eternia.text.Voice;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.HashMap;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * Splitting atoms: the reactor, the bomb and the fallout of both. Decay runs 60 times as fast as in our world, so an hour
 * of fallout passes in a minute. Formulas and numbers: docs/SCIENCE.md.
 */
final class Atom extends SavedData {
    private static final SavedDataType<Atom> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "atom"),
        Atom::new, CompoundTag.CODEC.xmap(Atom::new, Atom::write), null);
    static Atom of(ServerLevel l) { return l.getDataStorage().computeIfAbsent(TYPE); }

    /** A reactor core: °C, watts from splitting, watts from what is left behind and still decays, and seconds of full power left in its rod. */
    static final class Core { double temp = 15, power, decay, fuel; }
    /** Ground that shines: how far it reaches, sieverts a minute in the middle after one minute, and when it fell. */
    record Zone(BlockPos at, double radius, double strength, long born) {}
    private final Map<Long, Core> cores = new HashMap<>();
    private final List<Zone> zones = new ArrayList<>();

    Atom() {}
    private Atom(CompoundTag t) {
        for (String k : t.keySet()) {
            var c = t.getCompoundOrEmpty(k);
            if (c.contains("strength")) {
                zones.add(new Zone(BlockPos.of(c.getLongOr("at", 0)), c.getDoubleOr("radius", 0), c.getDoubleOr("strength", 0), c.getLongOr("born", 0)));
                continue;
            }
            var r = new Core();
            r.temp = c.getDoubleOr("temp", 15); r.power = c.getDoubleOr("power", 0); r.decay = c.getDoubleOr("decay", 0); r.fuel = c.getDoubleOr("fuel", 0);
            cores.put(Long.parseLong(k), r);
        }
    }
    private CompoundTag write() {
        var t = new CompoundTag();
        cores.forEach((k, r) -> {
            var c = new CompoundTag();
            c.putDouble("temp", r.temp); c.putDouble("power", r.power); c.putDouble("decay", r.decay); c.putDouble("fuel", r.fuel);
            t.put(Long.toString(k), c);
        });
        int i = 0;
        for (var z : zones) {
            var c = new CompoundTag();
            c.putLong("at", z.at.asLong()); c.putDouble("radius", z.radius); c.putDouble("strength", z.strength); c.putLong("born", z.born);
            t.put("zone" + i++, c);
        }
        return t;
    }
    Core core(BlockPos at) { return cores.computeIfAbsent(at.asLong(), k -> new Core()); }

    void forget(BlockPos at) { if (cores.remove(at.asLong()) != null) setDirty(); }
    // ---- fallout ----

    /** The Way-Wigner rule: seven times the wait, a tenth of the danger. */
    static double fades(double minutes) { return Math.pow(Math.max(.25, minutes), -1.2); }
    void fallout(BlockPos at, double radius, double strength, long now) { zones.add(new Zone(at.immutable(), radius, strength, now)); setDirty(); }

    /** For operators and tests: the land is clean again. Returns how many places were not. */
    int clear() { int n = zones.size(); zones.clear(); setDirty(); return n; }

    int clean(java.util.function.Predicate<Zone> which) { int n = zones.size(); if (zones.removeIf(which)) setDirty(); return n - zones.size(); }

    /** Sieverts a minute at this spot, before anything shields it. */
    double open(ServerLevel l, Vec3 at) {
        double sum = 0;
        for (var z : zones) {
            double d = Vec3.atCenterOf(z.at).distanceTo(at) / z.radius;
            if (d < 1) sum += z.strength * (1 - d * d) * fades((l.getGameTime() - z.born) / 1200d);
        }
        return sum;
    }
    /** The share that gets through: a metre of earth or stone stops all but a thousandth, so what counts is how open a place is. */
    static double through(ServerLevel l, BlockPos at) {
        double sum = 0;
        for (var d : Direction.values()) {
            if (d == Direction.DOWN) continue;
            boolean wall = false;
            for (int i = 1; i <= 8 && !wall; i++) wall = l.getBlockState(at.relative(d, i)).isCollisionShapeFullBlock(l, at.relative(d, i));
            sum += wall ? .01 : 1;
        }
        return sum / 5;
    }
    /** Sieverts a minute that someone standing here takes in. */
    double rate(ServerLevel l, Vec3 at) {
        double sum = open(l, at);
        if (sum > 0) sum *= through(l, BlockPos.containing(at.x, at.y + 1, at.z));
        for (var e : cores.entrySet()) {
            var r = e.getValue();
            var q = BlockPos.of(e.getKey());
            double d = Vec3.atCenterOf(q).distanceToSqr(at.add(0, 1, 0));
            if (r.power + r.decay < 1000 || d > 144 || !eternia.world.Loaded.at(l, q)) continue;
            sum += (r.power + r.decay) / HEAT * leaks(l, q) * 6 / Math.max(1, d / 4);
        }
        return sum < .0005 ? 0 : sum;
    }

    static final String DOSE = "eterniaDose";
    static double dose(LivingEntity e) { return e.getPersistentData().getDoubleOr(DOSE, 0); }
    static void dose(LivingEntity e, double sieverts) { if (sieverts <= .001) e.getPersistentData().remove(DOSE); else e.getPersistentData().putDouble(DOSE, sieverts); }
    /** What a body mends in a minute. */
    static final double MENDS = .25;

    /** Once a second for each player. Death ends it: a new body has no dose. */
    static void second(ServerPlayer p) {
        var l = p.level();
        if (p.isCreative() || p.isSpectator()) return;
        double rate = of(l).rate(l, p.position()) + carried(p), had = dose(p);
        if (rate <= 0 && had <= 0) return;
        if (Suit.full(p)) rate /= 2;   // the plates keep the dust off the skin and out of the lungs, but gamma rays pass
        double now = Math.max(0, had + (rate - MENDS) / 60);
        dose(p, now);
        if (rate > .3 && p.tickCount % 60 < 20) p.sendOverlayMessage(Emphasis.CHAT.of("{-Radiation!} **" + sieverts(rate) + " a minute**, you have taken **" + sieverts(now) + "**. {+Get away, or behind solid walls.}"));
        for (double step : new double[]{1, 2, 4, 6}) if (had < step && now >= step) Voice.SCIENCE.line(warning(step)).from("Dosimeter").to(p);
        sicken(p, now);
    }
    private static String warning(double step) {
        return step == 1 ? "{-Radiation sickness.} You have taken **1 sievert**. Your body mends **0.25 a minute** once you are out of it."
            : step == 2 ? "{-2 sieverts.} You grow **weak**." : step == 4 ? "{-4 sieverts.} Without help this kills half of all people. **It hurts you now.**" : "{-6 sieverts.} **Get to a Gene Lab, or you will die.**";
    }
    static void sicken(LivingEntity e, double dose) {
        if (dose < 1) return;
        e.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 0, true, false));
        if (dose >= 2) e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false));
        if (dose >= 4) {
            e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, true, false));
            if (e.level() instanceof ServerLevel l && l.getGameTime() % (dose >= 6 ? 40 : 100) < 20) e.hurtServer(l, l.damageSources().wither(), dose >= 6 ? 3 : 1);
        }
    }
    /** Spent rods in a bag are the most dangerous thing in it. */
    static double carried(ServerPlayer p) { return Math.min(6, .3 * p.getInventory().countItem(Science.SPENT_ROD.get())); }
    static String sieverts(double n) { return n >= .1 ? String.format(java.util.Locale.ROOT, "%.1f Sv", n) : n * 1000 >= .5 ? Math.round(n * 1000) + " mSv" : "nothing"; }

    /** Once a second: old zones go, and animals and monsters in hot ground near players fall sick as well. */
    static void step(ServerLevel l) {
        blasts(l);
        Neutrino.step(l);
        Voids.step(l);
        Stars.step(l);
        if (l.getGameTime() % 200 != 0) return;
        var a = of(l);
        if (a.zones.isEmpty()) return;
        if (a.zones.removeIf(z -> z.strength * fades((l.getGameTime() - z.born) / 1200d) < .002)) a.setDirty();
        var done = new java.util.HashSet<LivingEntity>();
        for (var p : l.players()) if (a.open(l, p.position()) > .05)
            for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(40), x -> !(x instanceof net.minecraft.world.entity.player.Player) && !eternia.race.Undeath.is(x) && !(x instanceof Worker))) {
                if (!done.add(e)) continue;
                double n = Math.max(0, dose(e) + (a.rate(l, e.position()) - MENDS) / 6);
                dose(e, n);
                if (n >= 4) e.hurtServer(l, l.damageSources().wither(), 4);
            }
    }

    // ---- the reactor ----

    /** Watts of heat at full power, for each block of graphite; how much of it becomes electricity; what still decays afterwards. */
    static final double HEAT = 400e3, EACH = 50e3, SHARE = .33, AFTER = .06;
    /** Watts one block of water carries off at 300 °C, joules to warm the core by a degree, and where the fuel melts. */
    static final double COOLS = 40e3, WARMS = 25e3, MELTS = 1200;
    /** Seconds one rod lasts at full power. */
    static final double ROD = 14400;

    private record Shell(int graphite, int water, int open) {}
    private static Shell shell(ServerLevel l, BlockPos at) {
        int g = 0, w = 0, o = 0;
        for (var q : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
            if (q.equals(at)) continue;
            var s = l.getBlockState(q);
            if (s.is(Science.GRAPHITE.get())) g++; else if (s.getFluidState().isSourceOfType(Fluids.WATER)) w++; else if (!s.isCollisionShapeFullBlock(l, q)) o++;
        }
        return new Shell(Math.min(8, g), Math.min(16, w), o);
    }
    private static double leaks(ServerLevel l, BlockPos at) { return shell(l, at).open / 26d; }

    /** One second of a core. Rods in (0) to rods out (1). Returns what the steam turns into electricity, at most, in watts. */
    static double burn(Core r, int graphite, int water, double rods) {
        // Hot uranium swallows more of its own neutrons, so the fire holds itself back a little (the Doppler effect).
        double wants = r.fuel <= 0 ? 0 : EACH * graphite * rods * Math.clamp(1 - (r.temp - 300) / 1500, 0, 1);
        r.power = wants < r.power ? wants : r.power + (wants - r.power) * .1;   // rods drop in a moment and are drawn slowly
        r.fuel = Math.max(0, r.fuel - r.power / HEAT);
        r.decay += (AFTER * r.power - r.decay) / 600;
        double carried = COOLS * water * Math.clamp((r.temp - 100) / 200, 0, 1.5);
        r.temp = Math.max(15, r.temp + (r.power + r.decay - carried - 10 * (r.temp - 15)) / WARMS);
        return carried * SHARE;
    }

    static final class Reactor extends Machines.Working {
        Reactor(Properties p) { super(p); }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) {
            super.affectNeighborsAfterRemoval(s, l, at, moved);
            if (l.getBlockState(at).is(this)) return;
            var a = of(l);
            var r = a.cores.remove(at.asLong());
            a.setDirty();
            // Broken open while it is hot: what was inside is outside now.
            if (r != null && r.power + r.decay > 5000) a.fallout(at, 12, 4 * Math.min(1, (r.power + 10 * r.decay) / HEAT), l.getGameTime());
        }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, of(l), Works.of(l)); }
        static void run(ServerLevel l, BlockPos at, Atom a, Works works) {
            var r = a.core(at);
            var round = shell(l, at);
            double rods = l.getBestNeighborSignal(at) / 15d;
            if (r.fuel <= 0 && l.getBlockEntity(at.above()) instanceof Container in && l.getBlockEntity(at.below()) instanceof Container out && in.countItem(Science.ROD_ITEM.get()) > 0 && Works.space(out, Science.SPENT_ROD.get(), 1) >= 0) {
                Works.take(in, Science.ROD_ITEM.get(), 1);
                in.setChanged();
                r.fuel = ROD;
            }
            double had = r.fuel, made = burn(r, round.graphite, round.water, rods);
            if (had > 0 && r.fuel <= 0 && l.getBlockEntity(at.below()) instanceof Container out) Works.put(out, Science.SPENT_ROD.get(), 1);
            a.setDirty();
            double used = 0;
            if (made > 100) {
                var to = Grid.reach(l, at, made);
                var packs = Packs.packs(l, to);
                to.keySet().removeAll(packs.keySet());
                used = works.share(l, at, to, made);
                used += works.share(l, at, packs, made - used);
            }
            works.saw(at, used);
            if (r.temp >= MELTS) { melt(l, at, a, r); return; }
            if (r.power > 5000) l.sendParticles(ParticleTypes.GLOW, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 3, .6, .6, .6, 0);   // Cherenkov blue
            if (r.temp > 700) {
                if (l.getGameTime() % 40 < 20) l.playSound(null, at, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 3, .6f);
                for (var p : l.players()) if (p.distanceToSqr(Vec3.atCenterOf(at)) < 48 * 48) p.sendOverlayMessage(Emphasis.CHAT.of("{-REACTOR " + Math.round(r.temp) + " °C.} It melts at **1,200**. {+Cut the redstone signal, add water.}"));
            }
        }
        /** The fuel melts through and meets what water there is. All iron near it is past 770 °C and lets go of its Mana. */
        static void melt(ServerLevel l, BlockPos at, Atom a, Core r) {
            a.cores.remove(at.asLong());
            Works.of(l).forget(at);
            l.setBlock(at, Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            a.fallout(at, 48, 12, l.getGameTime());
            ManaField.of(l).scorch(l, at, 10);
            l.explode(null, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 7, Level.ExplosionInteraction.NONE);
            l.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 120, 1.5, 3, 1.5, .08);
            for (var p : l.players()) if (p.distanceToSqr(Vec3.atCenterOf(at)) < 128 * 128) Voice.DANGER.say("MELTDOWN!", "The land within **48 blocks** of X " + at.getX() + ", Z " + at.getZ() + " is {-radioactive}. **Get away, and stay away for a while.**").to(p);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            var r = of(l).core(at);
            var c = shell(l, at);
            int rods = l.getBestNeighborSignal(at);
            if (r.fuel <= 0 && r.power < 1) {
                if (!(l.getBlockEntity(at.above()) instanceof Container)) return "Put a **dropper on top** with **Fuel Rods**.";
                if (!(l.getBlockEntity(at.below()) instanceof Container)) return "Put a **barrel underneath** for the spent rods.";
                return "{-No fuel.} Put **Fuel Rods** in the dropper on top.";
            }
            return (r.temp > 700 ? "{-" : "**") + Math.round(r.temp) + " °C" + (r.temp > 700 ? "}" : "**") + " • heat **" + Machines.watts(r.power + r.decay) + "** • giving **" + Machines.watts(Works.of(l).watts(at)) + "** • rods **" + Math.round(rods / .15) + "% out**"
                + (rods == 0 ? " (**redstone** draws them)" : "") + " • touching **" + c.graphite + " of 8 graphite**, **" + c.water + " water**" + (c.water * COOLS < c.graphite * EACH ? " {-too little water}" : "")
                + (c.open > 6 ? " • {-it shines through " + c.open + " gaps}" : "") + " • fuel **" + Math.round(100 * r.fuel / ROD) + "%**";
        }
    }

    // ---- the bomb ----

    /** Blocks the crater reaches, how far the wave still hurts, and how far people are thrown. */
    static final double CRATER = 24, WAVE = 144;
    /** A shock front, on its way out at the speed of sound: 17 blocks a tick. */
    static final class Blast { final Vec3 at; double r; Blast(Vec3 at) { this.at = at; } }
    static final Map<ServerLevel, List<Blast>> BLASTS = new java.util.WeakHashMap<>();

    static class Bomb extends Block {
        /** Seconds left; 0 while it is safe. */
        static final IntegerProperty FUSE = IntegerProperty.create("fuse", 0, 30);
        Bomb(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FUSE, 0)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FUSE); }
        @Override protected void neighborChanged(BlockState s, Level level, BlockPos at, Block by, net.minecraft.world.level.redstone.Orientation o, boolean moved) {
            if (level instanceof ServerLevel l && s.getValue(FUSE) == 0 && l.hasNeighborSignal(at)) arm(l, at, s);
        }
        static void arm(ServerLevel l, BlockPos at, BlockState s) {
            l.setBlock(at, s.setValue(FUSE, 30), 3);
            l.scheduleTick(at, s.getBlock(), 20);
            eternia.world.Disasters.hold(l, at, 2);
            tell(l, at, "{-" + s.getBlock().getName().getString() + " counting down} at **X " + at.getX() + ", Y " + at.getY() + ", Z " + at.getZ() + "**! **30 seconds.** {+Use it with an empty hand to stop it.}");
            var bomb = (Bomb) s.getBlock();
            for (var p : l.players()) if (p.distanceToSqr(Vec3.atCenterOf(at)) < bomb.hears() * bomb.hears() && bomb.advice(p, at) instanceof String line) Voice.DANGER.line(line).to(p);
        }
        private static void tell(ServerLevel l, BlockPos at, String text) { for (var p : l.players()) if (p.distanceToSqr(Vec3.atCenterOf(at)) < Math.pow(heard(l, at), 2)) Voice.DANGER.line(text).to(p); }
        /** How far its warnings go: as far as its harm. */
        double hears() { return 256; }
        /** One more line for each who hears it start, or null. */
        String advice(ServerPlayer p, BlockPos at) { return null; }
        private static double heard(ServerLevel l, BlockPos at) { return l.getBlockState(at).getBlock() instanceof Bomb b ? b.hears() : 256; }
        /** Who armed each bomb by hand. */
        private static final Map<BlockPos, java.util.UUID> ARMED = new HashMap<>();
        String warning() { return "**Atom Bomb.** {-Nothing within 100 blocks is safe.}"; }
        void go(ServerLevel l, BlockPos at) {
            blow(l, at);
            for (var p : l.players()) if (p.getUUID().equals(ARMED.get(at)) && !eternia.dev.Mock.is(p)) Research.quest(p, "w6");
            eternia.world.Disasters.crater(l, at, CRATER, 11);
            eternia.world.Volcanoes.mushroom(l, Vec3.atCenterOf(at));
        }
        /** The world knows who did this. */
        private static void remember(ServerLevel l, BlockPos at, String bomb) {
            var by = ARMED.remove(at); var p = by == null ? null : l.getServer().getPlayerList().getPlayer(by);
            if (p != null) eternia.land.Chronicle.deed(p, "bomb", "**" + p.getGameProfile().name() + "** set off {-a " + bomb + "} at " + at.getX() + ", " + at.getZ() + ".", "set off a " + bomb);
        }
        /** Whatever carried the signal goes first. Left alone it would count as a build, and builds keep the land round them whole. */
        static void unwire(ServerLevel l, BlockPos at) {
            var queue = new java.util.ArrayDeque<BlockPos>(List.of(at));
            var been = new java.util.HashSet<BlockPos>(queue);
            while (!queue.isEmpty() && been.size() < 512) {
                var from = queue.poll();
                for (var q : BlockPos.betweenClosed(from.offset(-1, -1, -1), from.offset(1, 1, 1))) {
                    if (!q.closerThan(at, CRATER) || !eternia.world.Loaded.at(l, q) || !signals(l.getBlockState(q)) || !been.add(q.immutable())) continue;
                    queue.add(q.immutable());
                }
            }
            been.remove(at);
            for (var q : been) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2 | Block.UPDATE_SUPPRESS_DROPS);
        }
        private static boolean signals(BlockState s) {
            var b = s.getBlock();
            return b instanceof net.minecraft.world.level.block.RedstoneWireBlock || b instanceof net.minecraft.world.level.block.PoweredBlock || b instanceof net.minecraft.world.level.block.RedstoneTorchBlock || b instanceof net.minecraft.world.level.block.DiodeBlock
                || b instanceof net.minecraft.world.level.block.LeverBlock || b instanceof net.minecraft.world.level.block.ButtonBlock || b instanceof net.minecraft.world.level.block.BasePressurePlateBlock || b instanceof net.minecraft.world.level.block.ObserverBlock;
        }
        /** An empty hand arms it, and anyone's hand stops it again. */
        static String use(ServerPlayer p, BlockPos at, BlockState s) {
            var l = p.level();
            if (s.getValue(FUSE) > 0) {
                l.setBlock(at, s.setValue(FUSE, 0), 3);
                tell(l, at, "{+" + p.getName().getString() + " stopped the bomb.}");
                return "{+Stopped.} It is safe again.";
            }
            if (!p.isShiftKeyDown()) return ((Bomb) s.getBlock()).warning() + " **Sneak and use** it, or give it **redstone**, to start **30 seconds**.";
            arm(l, at, s);
            ARMED.put(at.immutable(), p.getUUID());
            return "{-30 seconds.} Run, and get something solid between you and it.";
        }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
            int left = s.getValue(FUSE);
            if (left == 0) return;
            eternia.world.Disasters.hold(l, at, 2);   // the clock goes on when everybody has run
            if (Stars.Dormancy.sleeps(l, Vec3.atCenterOf(at))) { l.scheduleTick(at, this, 20); return; }   // the clock stands still
            if (left == 1) { l.setBlock(at, Blocks.AIR.defaultBlockState(), 3); unwire(l, at); go(l, at); remember(l, at, ((Bomb) s.getBlock()).getName().getString()); return; }
            l.setBlock(at, s.setValue(FUSE, left - 1), 2);
            l.scheduleTick(at, this, 20);
            l.playSound(null, at, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 6, left <= 10 ? 2 : 1);
            if (left <= 11) for (var p : l.players()) if (p.distanceToSqr(Vec3.atCenterOf(at)) < Math.pow(Math.max(200, hears() > 256 ? hears() : 0), 2)) p.sendOverlayMessage(Emphasis.CHAT.of("{-" + (left - 1) + "}"));
        }
    }
    /** Heat goes with the square of the distance, and only where there is a clear line to it. */
    static float flash(double d) { return (float) Math.min(200, 60 * 900 / Math.max(1, d * d)); }
    /** The push of the air falls off faster than its area grows, for the front loses its edge on the way. */
    static float push(double d) { return d > WAVE ? 0 : (float) Math.min(200, 40 * Math.pow(30 / Math.max(1, d), 2.2)); }

    /** The flash, the wave and the fallout. The crater comes with the bomb itself. */
    static void blow(ServerLevel l, BlockPos at) {
        var c = Vec3.atCenterOf(at);
        l.playSound(null, at, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 20, .4f);
        eternia.vfx.SpellFx.spawn(l, c, eternia.vfx.SpellFx.SPHERE, 0xfff6d8, 34, 16, null, 0, Vfx.Theme.LIGHT);
        for (var p : l.players()) if (p.distanceToSqr(c) < 400 * 400) {
            l.sendParticles(p, ParticleTypes.EXPLOSION_EMITTER, true, true, c.x, c.y + 6, c.z, 30, 10, 6, 10, 0);
        }
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(WAVE), x -> x.isAlive() && !(x instanceof net.minecraft.world.entity.player.Player p && (p.isCreative() || p.isSpectator())))) {
            var eye = e.getEyePosition();
            float heat = flash(eye.distanceTo(c));
            if (heat < .5 || l.clip(new ClipContext(eye, c.add(0, 1.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() != HitResult.Type.MISS) continue;
            e.igniteForSeconds(Math.min(12, heat));
            e.hurtServer(l, l.damageSources().inFire(), heat);
        }
        ManaField.of(l).scorch(l, at, 40);
        of(l).fallout(at, 96, 20, l.getGameTime());
        BLASTS.computeIfAbsent(l, k -> new ArrayList<>()).add(new Blast(c));
    }
    /** The wave goes on by a tick. Unlike the flash it bends round corners, but a wall takes half. */
    static void blasts(ServerLevel l) {
        var all = BLASTS.get(l);
        if (all == null || all.isEmpty()) return;
        for (var b : List.copyOf(all)) {
            double from = b.r, to = b.r += 17;
            for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(b.at, b.at).inflate(to), x -> x.isAlive() && !x.isSpectator())) {
                double d = e.position().distanceTo(b.at);
                if (d < from || d >= to) continue;
                float hit = push(d);
                boolean cover = l.clip(new ClipContext(e.getEyePosition(), b.at.add(0, 1.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() != HitResult.Type.MISS;
                if (cover) hit /= 2;
                if (hit < .5) continue;
                e.damageCooldownTime = 0;
                e.hurtServer(l, l.damageSources().explosion(null, null), hit);
                var way = e.position().subtract(b.at).normalize();
                e.push(way.x * Math.min(3, hit / 15), .35 + Math.min(1, hit / 40), way.z * Math.min(3, hit / 15));
                e.syncVelocity = true;
            }
            if (to >= WAVE) all.remove(b);
        }
    }

    /** What a Geiger Counter says. */
    static String counter(ServerPlayer p) {
        double rate = of(p.level()).rate(p.level(), p.position()) + carried(p), dose = dose(p);
        return (rate <= 0 ? "{+Clean.}" : (rate > .3 ? "{-" : "**") + sieverts(rate) + " a minute" + (rate > .3 ? "}" : "**")) + (rate > MENDS ? " • **1 Sv** makes you sick, **4** can kill" : rate > 0 ? " • your body mends this" : "")
            + (dose > 0 ? " • you have taken **" + sieverts(dose) + "**" : "");
    }
}
