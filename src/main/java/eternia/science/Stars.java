package eternia.science;

import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import eternia.power.Vfx;

/** The Xenari Age. No Mana is in any of it: solid light, the power of a sun, energy put to sleep, and a hole in space. */
public final class Stars {
    private Stars() {}
    /** The Xenari's world. It has no Mana, and pulls half as hard as ours. */
    public static final ResourceKey<Level> XENAR = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("eternia", "xenar"));
    private static final Identifier LIGHT = Identifier.fromNamespaceAndPath("eternia", "xenar_gravity");

    /** Once a second for each player: how heavy they are where they stand. */
    static void weigh(ServerPlayer p) {
        var a = p.getAttribute(Attributes.GRAVITY);
        boolean there = p.level().dimension().equals(XENAR);
        if (a.hasModifier(LIGHT) == there) return;
        if (there) a.addTransientModifier(new AttributeModifier(LIGHT, -.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)); else a.removeModifier(LIGHT);
    }

    // ---- hard light ----

    /**
     * Light has no substance, but two beams strong enough push on each other, and a lattice of them holds a person up.
     * It has to be made anew all the time, so it is gone a moment after the power is.
     */
    static final class Emitter extends Machines.Working {
        static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
        static final BooleanProperty WALL = BooleanProperty.create("wall");
        static final int LONG = 24, HIGH = 4;
        static final double EACH = 50, MOST = 6000;
        Emitter(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(WALL, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, WALL); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection()); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(s, l, at, Works.of(l)); }
        /** One second of light. Returns how many blocks of it stand. */
        static int run(BlockState s, ServerLevel l, BlockPos at, Works works) {
            works.saw(at, 0);
            if (l.hasNeighborSignal(at)) return 0;
            var go = s.getValue(FACING);
            var side = go.getClockWise();
            boolean wall = s.getValue(WALL);
            int can = (int) (works.stored(at) / EACH), n = 0;
            for (int lane = 0; lane < (wall ? HIGH : 3); lane++) {
                var from = wall ? at.above(lane) : at.relative(side, lane - 1);
                for (int i = 1; i <= LONG && n < can; i++) {
                    var q = from.relative(go, i);
                    if (!eternia.world.Loaded.at(l, q)) break;
                    var there = l.getBlockState(q);
                    boolean lit = there.is(Science.HARD_LIGHT.get());
                    if (!lit && !there.isAir()) break;
                    if (!lit && !l.getEntitiesOfClass(LivingEntity.class, new AABB(q)).isEmpty()) continue;   // never inside anyone
                    HardLight.keep(l, q);
                    if (!lit) { l.setBlock(q, Science.HARD_LIGHT.get().defaultBlockState(), 3); l.scheduleTick(q, Science.HARD_LIGHT.get(), 20); }
                    n++;
                }
            }
            works.charge(at, Math.max(0, works.stored(at) - n * EACH));
            works.saw(at, n * EACH);
            return n;
        }
        @Override String sneak(ServerPlayer p, BlockState s, BlockPos at) {
            boolean wall = !s.getValue(WALL);
            p.level().setBlock(at, s.setValue(WALL, wall), 3);
            return wall ? "It throws a **wall** now, **4 high**." : "It throws a **bridge** now, **3 wide**.";
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            double w = Works.of(l).watts(at);
            String what = s.getValue(WALL) ? "wall" : "bridge";
            return (w > 1 ? "{+A " + what + " of " + Math.round(w / EACH) + " blocks.} " : l.hasNeighborSignal(at) ? "Off, for it gets **redstone**. " : "{-No power, or no room.} It needs up to 4.8 kW. ")
                + "**Sneak and use** it for a " + (s.getValue(WALL) ? "bridge" : "wall") + ", **redstone** turns it off.";
        }
    }
    static final class HardLight extends HalfTransparentBlock {
        HardLight(Properties p) { super(p); }
        private static final Map<ServerLevel, Map<BlockPos, Long>> KEPT = new WeakHashMap<>();
        static void keep(ServerLevel l, BlockPos at) { KEPT.computeIfAbsent(l, k -> new HashMap<>()).put(at.immutable(), l.getGameTime() + 45); }
        @Override protected void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
            var all = KEPT.computeIfAbsent(l, k -> new HashMap<>());
            var until = all.get(at);
            if (until == null) keep(l, at);   // the world has just been loaded: its emitter gets a moment to find it
            else if (until < l.getGameTime()) { all.remove(at); l.removeBlock(at, false); return; }
            l.scheduleTick(at, this, 20);
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) { var all = KEPT.get(l); if (all != null && !l.getBlockState(at).is(this)) all.remove(at); }
        @Override protected float getShadeBrightness(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos at) { return 1; }
    }
    /** A blade of the same light. The battery makes it cut, not the arm. */
    static final class Blade extends Item {
        static final double CUT = 1500;
        Blade(Properties p) { super(p); }
        static void hurt(LivingIncomingDamageEvent e) {
            if (!e.getSource().is(DamageTypes.PLAYER_ATTACK) || !(e.getSource().getEntity() instanceof ServerPlayer p) || !(p.getMainHandItem().getItem() instanceof Blade)) return;
            if (Packs.draw(p.level(), p, CUT)) {
                p.level().sendParticles(ParticleTypes.END_ROD, e.getEntity().getX(), e.getEntity().getY() + e.getEntity().getBbHeight() * .6, e.getEntity().getZ(), 8, .2, .3, .2, .08);
                return;
            }
            e.setAmount(1);
            p.sendOverlayMessage(Emphasis.CHAT.of("{-The Light Blade has no power.} Carry a charged **Mana Battery**."));
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            for (String line : List.of("A blade of solid light. **It never wears out.**", "Each hit takes **1.5 kJ** from the **Mana Battery** you carry, about 100 for each.", "{-Without power it does 1 damage.}")) out.accept(Emphasis.CHAT.of(line));
        }
    }

    // ---- the star engine ----

    /**
     * Mirrors in orbit round the sun send its light down as one beam. Each has 60 square metres in sunlight of 1,361 watts
     * a square metre, and 60% of it arrives. Up there it is always day and never cloudy.
     */
    static final class Engine extends Machines.Working {
        static final double MIRROR = 60 * 1361 * .612;   // 50 kilowatts
        static final int MOST = 40;
        Engine(Properties p) { super(p); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, Works.of(l)); }
        /** Nothing solid above it, all the way up. */
        private static boolean open(ServerLevel l, BlockPos at) { return l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) <= at.getY() + 1; }
        static int mirrors(Works works, BlockPos at) { return (int) works.pack(at); }
        static double run(ServerLevel l, BlockPos at, Works works) {
            works.saw(at, 0);
            int n = mirrors(works, at);
            if (n == 0 || !open(l, at)) return 0;
            double made = n * MIRROR;
            var to = Grid.reach(l, at, made);
            var packs = Packs.packs(l, to);
            to.keySet().removeAll(packs.keySet());
            double used = works.share(l, at, to, made);
            used += works.share(l, at, packs, made - used);
            works.saw(at, used);
            if (l.getGameTime() % 40 < 20) SpellFx.spawn(l, Vec3.atCenterOf(at).add(0, .5, 0), SpellFx.PILLAR, 0xfff2b0, .5f + n * .02f, 45, new Vec3(0, 1, 0), 40, Vfx.Theme.LIGHT);
            return made;
        }
        /** Sends one mirror up. Returns what to say. */
        static String launch(ServerLevel l, BlockPos at, Works works) {
            int n = mirrors(works, at);
            if (n >= MOST) return "{-All 40 mirrors are up.}";
            if (!open(l, at)) return "{-Something is above it.} It needs **open sky**.";
            works.pack(at, n + 1);
            l.sendParticles(ParticleTypes.CLOUD, at.getX() + .5, at.getY() + 1.2, at.getZ() + .5, 30, .3, .2, .3, .1);
            for (int i = 0; i < 40; i++) l.sendParticles(ParticleTypes.FIREWORK, at.getX() + .5, at.getY() + 2 + i, at.getZ() + .5, 1, .05, .3, .05, .01);
            l.playSound(null, at, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.BLOCKS, 3, .6f);
            return "{+Mirror " + (n + 1) + " of 40 is on its way to the sun.} The engine gives **" + Machines.watts((n + 1) * MIRROR) + "**.";
        }
        @Override protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel l, BlockPos at, boolean moved) {
            if (!l.getBlockState(at).is(this)) for (int left = mirrors(Works.of(l), at); left > 0; left -= 16) popResource(l, at, new ItemStack(Science.MIRROR.get(), Math.min(16, left)));   // called home
            super.affectNeighborsAfterRemoval(s, l, at, moved);
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            int n = mirrors(Works.of(l), at);
            if (n == 0) return "{-No mirrors yet.} Use a **Sun Mirror** on it to launch one. Each gives **50 kW**, day and night, up to **40**.";
            return !open(l, at) ? "{-Something is above it.} It needs **open sky**." : "{+" + n + " of 40 mirrors.} Giving **" + Machines.watts(Works.of(l).watts(at)) + "** of **" + Machines.watts(n * MIRROR) + "**.";
        }
    }
    static final class Mirror extends Item {
        Mirror(Properties p) { super(p); }
        @Override public InteractionResult useOn(UseOnContext c) {
            if (!c.getLevel().getBlockState(c.getClickedPos()).is(Science.ENGINE.get())) return InteractionResult.PASS;
            if (!(c.getLevel() instanceof ServerLevel l) || !(c.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            String said = Engine.launch(l, c.getClickedPos(), Works.of(l));
            p.sendOverlayMessage(Emphasis.CHAT.of(said));
            if (said.startsWith("{+")) c.getItemInHand().consume(1, p);
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(Emphasis.CHAT.of("Use it on a **Star Engine** under open sky. {+50 kW} for good, day and night.")); }
    }

    // ---- energy put to sleep ----

    /**
     * Energy can't be destroyed, but it can be locked away. Whatever runs on it stops: machines, batteries, bombs that
     * count down and everything the Xenari have. It runs on Mana itself, or it would switch itself off.
     */
    static final class Dormancy extends Machines.Working {
        static final double RANGE = 12, MANA = .2;
        /** 0 stops everything, 1 lets half through, 2 stops it and lets what is stored leak away. */
        static final IntegerProperty MODE = IntegerProperty.create("mode", 0, 2);
        private static final String[] SAYS = {"**Nullifying**: machines and energy weapons **stop**.", "**Pacifying**: machines and energy weapons work at **half**.", "**Decaying**: machines stop, and {-batteries lose 1% a second for good}."};
        Dormancy(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(MODE, 0)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(MODE); }
        private record Field(int mode, long until) {}
        static final Map<Level, Map<BlockPos, Field>> UP = new WeakHashMap<>();
        /** The strongest field over this spot, or -1. Stopping wins over halving. */
        static int mode(Level l, Vec3 at) {
            var all = UP.get(l);
            if (all == null || all.isEmpty()) return -1;
            all.values().removeIf(f -> f.until < l.getGameTime());
            int out = -1;
            for (var e : all.entrySet()) if (Vec3.atCenterOf(e.getKey()).distanceToSqr(at) <= RANGE * RANGE && (out < 0 || out == 1)) out = e.getValue().mode;
            return out;
        }
        static int mode(LivingEntity e) { return mode(e.level(), e.position().add(0, e.getBbHeight() / 2, 0)); }
        /** Whether nothing that needs energy can work here right now. In a halving field that is every other second. */
        static boolean sleeps(Level l, Vec3 at) { int m = mode(l, at); return m == 0 || m == 2 || m == 1 && l.getGameTime() / 20 % 2 == 0; }
        static boolean sleeps(LivingEntity e) { return sleeps(e.level(), e.position().add(0, e.getBbHeight() / 2, 0)); }
        @Override void work(BlockState s, ServerLevel l, BlockPos at) { run(l, at, s.getValue(MODE), Works.of(l), ManaField.of(l)); }
        static boolean run(ServerLevel l, BlockPos at, int mode, Works works, ManaField field) {
            works.saw(at, 0);
            if (Computer.iron(at, field) < MANA) return false;
            double left = MANA;
            for (var d : Direction.values()) if (left > 1e-6) left -= field.spend(l, at.relative(d), left);
            works.saw(at, 1);
            UP.computeIfAbsent(l, k -> new HashMap<>()).put(at.immutable(), new Field(mode, l.getGameTime() + 30));
            var c = Vec3.atCenterOf(at);
            for (int i = 0; i < 28; i++) {
                double a = Math.PI * 2 * i / 28;
                l.sendParticles(ParticleTypes.SMOKE, c.x + Math.cos(a) * RANGE, c.y + .4, c.z + Math.sin(a) * RANGE, 1, .1, .5, .1, 0);
            }
            if (mode == 2) {
                works.leak(l, q -> Vec3.atCenterOf(q).distanceToSqr(c) <= RANGE * RANGE);
                for (var p : l.players()) if (!p.isCreative() && p.position().distanceToSqr(c) <= RANGE * RANGE) for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                    var s = p.getInventory().getItem(i);
                    if (s.getItem() instanceof Packs.Pack && Packs.joules(s) > 0) Packs.joules(s, Packs.joules(s) - Packs.FULL / 100);
                }
            }
            return true;
        }
        @Override String sneak(ServerPlayer p, BlockState s, BlockPos at) {
            s = s.cycle(MODE);
            p.level().setBlock(at, s, 3);
            return SAYS[s.getValue(MODE)];
        }
        @Override String report(BlockState s, ServerLevel l, BlockPos at) {
            return SAYS[s.getValue(MODE)] + (Works.of(l).watts(at) > 0 ? " {+On}, within **12 blocks**. **Magic works in it.**" : " {-No Mana.} Put **charged iron** beside it. A full Iron Block lasts **90 seconds**.") + " **Sneak and use** it for the next kind.";
        }
    }

    // ---- the last weapon ----

    /**
     * Enough energy in one point bends space shut round it. A hole this small shines itself away in seconds (Hawking), so
     * it closes by itself. Until then everything falls in, and light too.
     */
    static final class Singularity extends Atom.Bomb {
        Singularity(Properties p) { super(p); }
        @Override String warning() { return "**Singularity Bomb.** {-Nothing within 32 blocks gets away on foot.}"; }
        @Override void go(ServerLevel l, BlockPos at) {
            HOLES.computeIfAbsent(l, k -> new ArrayList<>()).add(new Hole(at.immutable()));
            SpellFx.spawn(l, Vec3.atCenterOf(at), SpellFx.SPHERE, 0x050308, 2.4f, LASTS, null, 0, Vfx.Theme.GRAVITY);
            l.playSound(null, at, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.BLOCKS, 16, .5f);
        }
    }
    static final double PULLS = 32, EATS = 2.5, SIZE = 14, SHUT = 12, SNAP = 300;
    static final int LASTS = 160;
    static final class Hole { final BlockPos at; int age; Hole(BlockPos at) { this.at = at; } }
    static final Map<ServerLevel, List<Hole>> HOLES = new WeakHashMap<>();
    static void step(ServerLevel l) {
        var all = HOLES.get(l);
        if (all == null || all.isEmpty()) return;
        for (var h : List.copyOf(all)) if (!pull(l, h)) all.remove(h);
    }
    /** How hard it pulls, in blocks a tick each tick: the nearer the harder, and nothing at the edge. */
    static double force(double d) { return d >= PULLS ? 0 : Math.min(.28, .9 / Math.max(3, d)) * (1 - Math.pow(d / PULLS, 4)); }
    /** One tick. Returns whether it is still open. */
    static boolean pull(ServerLevel l, Hole h) {
        var c = Vec3.atCenterOf(h.at);
        h.age++;
        for (var e : l.getEntities((net.minecraft.world.entity.Entity) null, new AABB(h.at).inflate(PULLS), x -> x.isAlive() && !(x instanceof SpellFx) && !(x instanceof net.minecraft.world.entity.Display)
            && !(x instanceof net.minecraft.world.entity.decoration.Mannequin) && !(x instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            var way = c.subtract(e.position().add(0, e.getBbHeight() / 2, 0));
            double d = way.length(), f = force(d);
            if (f > 0 && d > .1) {
                e.setDeltaMovement(e.getDeltaMovement().scale(.92).add(way.scale(f / d)));
                e.syncVelocity = true;
                e.resetFallDistance();
            }
            if (d < EATS && h.age % 5 == 0) {
                if (e instanceof LivingEntity x) { x.damageCooldownTime = 0; x.hurtServer(l, l.damageSources().fellOutOfWorld(), 40); }
                else if (e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.projectile.Projectile) e.discard();
            }
        }
        for (int i = 0; i < 6; i++) {
            var from = c.add(new Vec3(l.getRandom().nextGaussian(), l.getRandom().nextGaussian(), l.getRandom().nextGaussian()).normalize().scale(4 + l.getRandom().nextDouble() * 10));
            var to = c.subtract(from).scale(.12);
            l.sendParticles(ParticleTypes.PORTAL, from.x, from.y, from.z, 0, to.x, to.y, to.z, 1);
        }
        if (h.age == 40) Neutrino.FADING.computeIfAbsent(l, k -> new ArrayList<>()).add(new Neutrino.Fade(h.at, l.getRandom().nextLong(), SIZE));
        if (h.age < LASTS) return true;
        SpellFx.spawn(l, c, SpellFx.RING, 0xe9d8ff, (float) SHUT * 2, 20, new Vec3(0, 1, 0), 0, Vfx.Theme.GRAVITY);
        l.playSound(null, h.at, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 12, .4f);
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(h.at).inflate(SHUT), x -> x.isAlive() && !(x instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            double d = e.position().distanceTo(c);
            if (d < SHUT) { e.damageCooldownTime = 0; e.hurtServer(l, l.damageSources().fellOutOfWorld(), (float) (SNAP * (1 - d / SHUT))); }
        }
        return false;
    }
}
