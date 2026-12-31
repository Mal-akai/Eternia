package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.*;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Natural disasters for the Living World (GOD/Noxys, 23 Dec: "natural disasters like heatwave and droughts or a year of
 * just winter... earthquakes and other things"). Original Eternia systems; other disaster mods were only a reference
 * for which events players enjoy, never for code or art.
 *
 * Climate events (a whole season or longer): heatwave, drought, long winter, the rare year without summer, cold snap
 * and deluge. They shift temperature and weather, so the seasonal snow, ice and water rules respond by themselves.
 * Drought also shrinks ponds and rivers (only their shallow natural edges, and they come back afterward), and heat
 * and drought can start wildfires in open grassland.
 *
 * Ground events: the overworld sits on seeded tectonic plates. Near plate boundaries earthquakes happen, from 1 to 10.
 * From 3 up they reshape the land ({@link Upheaval}): plates that pull apart tear a rift open, plates that collide push
 * up mountains, and some of those become volcanoes ({@link Volcanoes}).
 *
 * Nothing built is touched unless an operator turns that on (/disaster builds true). All rates are provisional (delegated to Claude).
 */
public final class Disasters {
    private Disasters() {}
    static final Random RNG = new Random();

    // ---- climate events ----------------------------------------------------------------------------------------
    public enum Climate {
        NONE("", 0f), HEATWAVE("Heatwave", .6f), DROUGHT("Drought", .3f), LONG_WINTER("Long Winter", 0f),
        YEAR_WITHOUT_SUMMER("Year Without Summer", 0f), COLD_SNAP("Cold Snap", -.5f), DELUGE("Deluge", 0f);
        final String title; final float heat;
        Climate(String title, float heat) { this.title = title; this.heat = heat; }
    }

    /** The climate event that holds now, NONE most of the time. */
    public static Climate climate(ServerLevel l) {
        var st = Seasons.state(l);
        if (st.climate.isEmpty() || Seasons.elapsed(l) > st.climateEnd) return Climate.NONE;
        try { return Climate.valueOf(st.climate); } catch (IllegalArgumentException e) { return Climate.NONE; }
    }

    /** The season offset to use while a climate event holds (long winters keep winter's cold). */
    static float seasonOffset(ServerLevel l, float normal) {
        return switch (climate(l)) {
            case LONG_WINTER -> Seasons.OFFSET[3];
            case YEAR_WITHOUT_SUMMER -> Math.min(normal, Seasons.OFFSET[3] * .8f);
            default -> normal + climate(l).heat;
        };
    }

    /** At each new season, perhaps begin a climate event (provisional chances). */
    static void roll(ServerLevel l, Seasons.Season s) {
        var st = Seasons.state(l);
        if (!st.disasters || climate(l) == Climate.YEAR_WITHOUT_SUMMER || climate(l) == Climate.LONG_WINTER) return;
        double r = RNG.nextDouble();
        Climate c = Climate.NONE;
        switch (s) {
            case SUMMER -> c = r < .15 ? Climate.HEATWAVE : r < .27 ? Climate.DROUGHT : Climate.NONE;
            case AUTUMN -> c = r < .1 ? Climate.DROUGHT : r < .2 ? Climate.DELUGE : r < .28 ? Climate.COLD_SNAP : Climate.NONE;
            case WINTER -> c = r < .03 ? Climate.YEAR_WITHOUT_SUMMER : r < .18 ? Climate.LONG_WINTER : Climate.NONE;
            case SPRING -> c = r < .12 ? Climate.DELUGE : r < .2 ? Climate.COLD_SNAP : Climate.NONE;
        }
        if (c != Climate.NONE) begin(l, c);
    }

    static void begin(ServerLevel l, Climate c) {
        var st = Seasons.state(l);
        long now = Seasons.elapsed(l), day = Seasons.REAL_DAY;
        long length = switch (c) {
            case COLD_SNAP -> 2 * day;                          // a couple of days
            case LONG_WINTER -> 2L * Seasons.DAYS * day;         // winter, then a spring that never comes
            case YEAR_WITHOUT_SUMMER -> 4L * Seasons.DAYS * day; // a full year
            default -> Seasons.DAYS * day;                       // one season
        };
        st.climate = c == Climate.NONE ? "" : c.name(); st.climateEnd = now + length; st.setDirty();
        if (c != Climate.NONE) for (ServerPlayer p : l.players())
            p.sendSystemMessage(Component.literal(warning(c)).withColor(0xe0a050));
    }

    static String warning(Climate c) {
        return switch (c) {
            case HEATWAVE -> "A heatwave settles over the land. Water dries, crops wilt, and fire spreads easily.";
            case DROUGHT -> "Drought. The rain has stopped; ponds and rivers are shrinking.";
            case LONG_WINTER -> "The Long Winter: this cold will not break with the season. Spring will not come.";
            case YEAR_WITHOUT_SUMMER -> "A year without summer. Winter grips every season.";
            case COLD_SNAP -> "A sudden cold snap. Expect frost and snow out of season.";
            case DELUGE -> "A deluge: endless rain. Rivers and lakes will rise.";
            default -> "";
        };
    }

    /** Weather follows the climate event, and drought and heat start wildfires. Called from the seasons tick. */
    static void climateTick(ServerLevel l) {
        Climate c = climate(l);
        var st = Seasons.state(l);
        if (c == Climate.NONE && !st.climate.isEmpty() && Seasons.elapsed(l) > st.climateEnd) {
            for (ServerPlayer p : l.players()) p.sendSystemMessage(Component.literal("The " + Climate.valueOf(st.climate).title.toLowerCase() + " has ended.").withColor(0x9ad0a0));
            st.climate = ""; st.setDirty();
        }
        if (l.getGameTime() % 200 != 0) return;
        switch (c) {
            case HEATWAVE, DROUGHT -> { if (l.isRaining()) weather(l, "clear 600"); }
            case DELUGE -> { if (!l.isRaining()) weather(l, RNG.nextInt(3) == 0 ? "thunder 600" : "rain 600"); }
            case LONG_WINTER, YEAR_WITHOUT_SUMMER, COLD_SNAP -> { if (!l.isRaining() && RNG.nextInt(3) == 0) weather(l, "rain 300"); }
            default -> {}
        }
        if (c == Climate.HEATWAVE) for (ServerPlayer p : l.players())
            if (l.getMaxLocalRawBrightness(p.blockPosition()) >= 14 && l.canSeeSky(p.blockPosition()) && !p.isInWater()) p.causeFoodExhaustion(.6f);
    }

    /** Sets the weather the same way the /weather command does (seconds). */
    public static void weather(ServerLevel l, String args) {
        var server = l.getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "weather " + args);
    }

    /** Per sampled column (from Seasons): drought dries shallow natural water, and dry heat sparks grass fires. */
    static boolean column(ServerLevel l, Seasons.State st, BlockPos top, BlockPos ground, boolean open) {
        Climate c = climate(l);
        if (c == Climate.NONE && Influences.wet(l, top) < -.3f) c = Climate.DROUGHT;   // a local dry influence acts like drought
        BlockState under = l.getBlockState(ground);
        if (c == Climate.DROUGHT || c == Climate.HEATWAVE) {
            if (open && under.is(Blocks.WATER) && under.getFluidState().isSource() && l.getBlockState(top).isAir()
                && st.dried.size() < 4096 && RNG.nextInt(c == Climate.DROUGHT ? 2 : 6) == 0) {
                int water = 0;
                for (Direction d : Direction.Plane.HORIZONTAL) { if(!Loaded.at(l, ground.relative(d)))return false; if (l.getBlockState(ground.relative(d)).is(Blocks.WATER)) water++; }
                boolean shallow = !l.getBlockState(ground.below()).is(Blocks.WATER);
                if (water <= 2 && shallow && Seasons.natural(l, ground)) {
                    l.setBlockAndUpdate(ground, Blocks.AIR.defaultBlockState()); st.dried.add(ground.asLong()); st.setDirty(); return true;
                }
            }
            if (open && l.getBlockState(top).isAir() && (under.is(Blocks.GRASS_BLOCK) || under.is(BlockTags.LEAVES))
                && RNG.nextInt(c == Climate.DROUGHT ? 3000 : 6000) == 0 && Seasons.natural(l, ground)) {
                l.setBlockAndUpdate(top, Blocks.FIRE.defaultBlockState()); return true;
            }
        } else if (!st.dried.isEmpty() && RNG.nextInt(3) == 0) {
            // The water comes back after the dry spell.
            for(int n=0,limit=Math.min(4,st.dried.size());n<limit;n++){
                var it=st.dried.iterator();long id=it.next();it.remove();BlockPos p=BlockPos.of(id);
                if(!Loaded.at(l, p)||Influences.wet(l,p)<-.3f){st.dried.add(id);continue;}
                if(l.getBlockState(p).isAir()&&Seasons.natural(l,p))l.setBlockAndUpdate(p,Blocks.WATER.defaultBlockState());
                st.setDirty();
            }
        }
        return false;
    }

    // ---- tectonic plates ---------------------------------------------------------------------------------------
    static final int PLATE = 768;
    public enum Boundary { NONE, COLLIDING, SPREADING, SLIDING }
    public record Plate(int id, double edge, Boundary boundary) {}

    static long hash(long a, long b, long seed) {
        long h = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
        return h;
    }

    /** Which plate a place is on, how far it is from the nearest boundary, and what kind of boundary that is. */
    public static Plate plate(ServerLevel l, int x, int z) {
        long seed = l.getSeed();
        int cx = Math.floorDiv(x, PLATE), cz = Math.floorDiv(z, PLATE);
        double d1 = 1e18, d2 = 1e18; long id1 = 0, id2 = 0;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            long h = hash(cx + i, cz + j, seed);
            double sx = (cx + i + .15 + .7 * ((h & 0xffff) / 65535.0)) * PLATE, sz = (cz + j + .15 + .7 * (((h >>> 16) & 0xffff) / 65535.0)) * PLATE;
            double d = Math.hypot(x - sx, z - sz);
            long id = (cx + i) * 73856093L ^ (cz + j) * 19349663L;
            if (d < d1) { d2 = d1; id2 = id1; d1 = d; id1 = id; } else if (d < d2) { d2 = d; id2 = id; }
        }
        double edge = (d2 - d1) / 2;
        long pair = hash(Math.min(id1, id2), Math.max(id1, id2), seed);
        Boundary kind = switch ((int) Math.floorMod(pair, 3)) { case 0 -> Boundary.COLLIDING; case 1 -> Boundary.SPREADING; default -> Boundary.SLIDING; };
        return new Plate((int) id1, edge, edge < 40 ? kind : Boundary.NONE);
    }

    // ---- earthquakes -------------------------------------------------------------------------------------------
    /** What the ground does: nothing but shake, tear open, or smash together into mountains (with or without a volcano). */
    public enum Fault { NONE, SPLIT, SMASH, VOLCANO }
    static final class QuakeEvent { BlockPos center; int magnitude, ticks, foreshock; double angle; Fault fault; boolean started, called; Upheaval.Job job; }
    static final List<QuakeEvent> QUAKES = new ArrayList<>();
    static final int STRONGEST = 10;
    /** From this magnitude the land itself changes. */
    static final int RESHAPES = 3;
    /** How far away a quake is felt. */
    static double felt(int magnitude) { return magnitude * 360; }

    /** One bowl blown out of the land, hot at the bottom. Builds are left standing, as with every disaster. */
    /** Whether nothing that somebody built is within r blocks, or builds may be wrecked. */
    public static boolean wild(ServerLevel l, BlockPos at, int r) { return Upheaval.wild(l, at, r); }
    private static final net.minecraft.server.level.TicketType HOLD = new net.minecraft.server.level.TicketType(100L, net.minecraft.server.level.TicketType.FLAG_LOADING | net.minecraft.server.level.TicketType.FLAG_SIMULATION | net.minecraft.server.level.TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
    /** Keeps the land round this spot loaded and running for five more seconds. */
    public static void hold(ServerLevel l, BlockPos at, int chunks) { l.getChunkSource().addTicketWithRadius(HOLD, net.minecraft.world.level.ChunkPos.containing(at), chunks); }
    /** Shakes one player's view, for things that are no quake. */
    public static void shake(ServerPlayer p, float strength, int ticks) { net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new Quake(strength, ticks)); }
    public static void crater(ServerLevel l, BlockPos at, double radius, double deep) { Upheaval.start(l, at, new Upheaval.Bowl(at.getX(), at.getZ(), radius, deep, RNG.nextLong()), false, null); }

    /** A quake that does what the plates here do. */
    public static void quake(ServerLevel l, BlockPos center, int magnitude) { quake(l, center, magnitude, null, false); }

    static QuakeEvent quake(ServerLevel l, BlockPos center, int magnitude, Fault fault, boolean called) {
        QuakeEvent q = new QuakeEvent();
        q.center = center.immutable(); q.magnitude = Math.max(1, Math.min(STRONGEST, magnitude)); q.called = called;
        q.ticks = 100 + q.magnitude * 60; q.foreshock = fault == Fault.NONE || q.magnitude < 3 ? 0 : q.magnitude < 6 ? 100 : 200;
        Boundary b = plate(l, center.getX(), center.getZ()).boundary();
        if (fault == null) {
            fault = b == Boundary.COLLIDING || b == Boundary.NONE && RNG.nextBoolean() ? Fault.SMASH : Fault.SPLIT;
            if (fault == Fault.SMASH && q.magnitude >= 5 && RNG.nextInt(3) == 0) fault = Fault.VOLCANO;
        }
        q.fault = q.magnitude < RESHAPES ? Fault.NONE : fault;
        // The land breaks along the edge between the plates.
        double ex = plate(l, center.getX() + 8, center.getZ()).edge() - plate(l, center.getX() - 8, center.getZ()).edge(), ez = plate(l, center.getX(), center.getZ() + 8).edge() - plate(l, center.getX(), center.getZ() - 8).edge();
        q.angle = b == Boundary.NONE || Math.hypot(ex, ez) < .5 ? RNG.nextDouble() * Math.PI : Math.atan2(ez, ex) + Math.PI / 2;
        QUAKES.add(q);
        if (q.foreshock > 0) for (ServerPlayer p : near(l, center, felt(q.magnitude)))
            p.sendSystemMessage(Component.literal(q.magnitude < 6 ? "The ground hums. Animals go quiet. Get to open ground." : "The ground groans from deep below. Something enormous is moving. RUN.").withColor(q.magnitude < 6 ? 0xd0b080 : 0xff7040));
        return q;
    }

    /** The foreshock is over: the land starts to move. */
    private static void upheave(ServerLevel l, QuakeEvent q) {
        q.started = true;
        if (!q.called && q.magnitude >= 4) eternia.settle.Settle.quaked(l, q.center, q.magnitude);
        for (Volcanoes.Site s : List.copyOf(Volcanoes.sites(l)))   // a strong quake can wake a sleeping volcano
            if (q.magnitude >= 5 && !s.active && q.fault != Fault.NONE && s.at.distSqr(q.center) < 500 * 500 && RNG.nextInt(4) == 0) Volcanoes.wake(l, s.at, s.size, 1200 + RNG.nextInt(2400), q.called);
        switch (q.fault) {
            case SPLIT -> q.job = Upheaval.start(l, q.center, new Upheaval.Rift(q.center, q.magnitude, q.angle, RNG), q.magnitude >= 6, null);
            case SMASH, VOLCANO -> {
                boolean cone = q.fault == Fault.VOLCANO;
                q.job = Upheaval.start(l, q.center, new Upheaval.Range(q.center, q.magnitude, q.angle, cone, RNG), false,
                    cone ? () -> Volcanoes.wake(l, summit(l, q.center, 24), q.magnitude, 900 + RNG.nextInt(1500), q.called) : null);
            }
            default -> {}
        }
    }

    /** The highest ground close to a place. */
    static BlockPos summit(ServerLevel l, BlockPos c, int r) {
        BlockPos best = null;
        for (int i = -r; i <= r; i += 2) for (int k = -r; k <= r; k += 2) {
            if (!Loaded.at(l, c.offset(i, 0, k))) continue;
            int y = Upheaval.ground(l, c.getX() + i, c.getZ() + k);
            if (y != Integer.MIN_VALUE && (best == null || y > best.getY())) best = new BlockPos(c.getX() + i, y, c.getZ() + k);
        }
        return best;
    }

    static List<ServerPlayer> near(ServerLevel l, BlockPos c, double r) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : l.players()) if (p.blockPosition().distSqr(c) < r * r) out.add(p);
        return out;
    }

    static void quakeTick(ServerLevel l) {
        for (Iterator<QuakeEvent> it = QUAKES.iterator(); it.hasNext(); ) {
            QuakeEvent q = it.next();
            double radius = felt(q.magnitude);
            if (q.foreshock > 0) {
                q.foreshock--;
                if (q.foreshock % 20 == 0) for (ServerPlayer p : near(l, q.center, radius)) PacketDistributor.sendToPlayer(p, new Quake(.15f, 25));
                continue;
            }
            if (!q.started) upheave(l, q);
            // It lasts as long as the land is still moving.
            if (q.job != null && q.ticks < 40 && Upheaval.JOBS.contains(q.job)) q.ticks = 40;
            if (q.ticks-- <= 0) { for (ServerPlayer p : near(l, q.center, radius)) PacketDistributor.sendToPlayer(p, new Quake(0, 0)); it.remove(); continue; }
            for (ServerPlayer p : near(l, q.center, radius)) {
                double fall = 1 - Math.sqrt(p.blockPosition().distSqr(q.center)) / radius;
                if (q.ticks % 10 == 0) PacketDistributor.sendToPlayer(p, new Quake((float) Math.min(3, q.magnitude * .35 * fall + .1), 20));
                if (q.ticks % 15 == 0 && fall > .5 && q.magnitude >= 5) l.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, .7f, .3f + RNG.nextFloat() * .15f);
                if (q.ticks % 25 == 0) l.playSound(null, p.blockPosition(), SoundEvents.AMBIENT_BASALT_DELTAS_MOOD.value(), SoundSource.AMBIENT, 1.5f, .5f);
                if (q.ticks % 4 == 0) l.sendParticles(ParticleTypes.ASH, p.getX(), p.getY() + 1, p.getZ(), 6, 3, 1, 3, .01);
                if (q.magnitude >= 3 && fall > .5 && q.ticks % 40 == 0 && p.onGround()) p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false));
                // Landslides: loose ground and cliff edges near the player give way.
                if (fall > .5 && !(q.called && q.fault==Fault.NONE)) for (int k = 0; k < Math.min(8, q.magnitude - 1); k++) { int r = 12 + q.magnitude * 5; slide(l, p.blockPosition().offset(RNG.nextInt(2 * r + 1) - r, 0, RNG.nextInt(2 * r + 1) - r)); }
            }
        }
    }

    static void slide(ServerLevel l, BlockPos near) {
        if (!Loaded.at(l, near)) return;
        BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, near).below();
        BlockState b = l.getBlockState(top);
        boolean loose = b.is(Blocks.GRAVEL) || b.is(Blocks.SAND) || b.is(Blocks.RED_SAND) || b.is(Blocks.DIRT) || b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.COARSE_DIRT);
        if (!loose) return;
        // Only a block on an edge: open air beside it and below that, so it really falls.
        Direction open = null;
        for (Direction d : Direction.Plane.HORIZONTAL)
            if (Loaded.at(l, top.relative(d)) && l.getBlockState(top.relative(d)).isAir() && l.getBlockState(top.relative(d).below()).isAir()) open = d;
        if (open == null || !Seasons.natural(l, top)) return;
        BlockPos to = top.relative(open);
        l.setBlockAndUpdate(top, Blocks.AIR.defaultBlockState());
        FallingBlockEntity.fall(l, to, b.is(Blocks.GRASS_BLOCK) ? Blocks.DIRT.defaultBlockState() : b);
    }

    // ---- volcanoes ---------------------------------------------------------------------------------------------
    /** The highest mountain peak near a place that sits on a colliding plate boundary, if any. */
    static BlockPos peak(ServerLevel l, BlockPos near, boolean anyMountain) {
        BlockPos best = null;
        for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) {
            BlockPos c = near.offset(i * 32, 0, j * 32);
            if (!Loaded.at(l, c)) continue;
            BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c);
            if (top.getY() < 110 || !l.getBiome(top).is(BiomeTags.IS_MOUNTAIN)) continue;
            if (!anyMountain && plate(l, top.getX(), top.getZ()).boundary() != Boundary.COLLIDING) continue;
            if (best == null || top.getY() > best.getY()) best = top;
        }
        return best;
    }

    static String compass(BlockPos from, BlockPos to) {
        double a = Math.toDegrees(Math.atan2(to.getZ() - from.getZ(), to.getX() - from.getX()));
        String[] n = {"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"};
        return n[(int) Math.floorMod(Math.round(a / 45), 8)];
    }

    static boolean terrain(BlockState s) {
        return !s.hasBlockEntity() && s.getFluidState().isEmpty() && !s.is(Seasons.BUILT)
            && (s.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || s.is(net.minecraft.tags.BlockTags.SUBSTRATE_OVERWORLD)
                || s.is(net.minecraft.tags.BlockTags.SAND) || s.is(net.minecraft.tags.BlockTags.TERRACOTTA) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE)
                || s.is(Blocks.CLAY) || s.is(Blocks.BASALT) || s.is(Blocks.BLACKSTONE) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.SNOW)
                || s.is(Blocks.CALCITE) || s.is(Blocks.TUFF) || s.is(Blocks.PACKED_ICE));
    }

    // ---- scheduler ---------------------------------------------------------------------------------------------
    public static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(Quake.TYPE, Quake.CODEC, (q, c) -> QuakeClient.receive(q)));
        Volcanoes.register(bus);
        NeoForge.EVENT_BUS.addListener(Disasters::tick);
        NeoForge.EVENT_BUS.addListener(Disasters::commands);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> { QUAKES.clear(); Upheaval.clear(); Volcanoes.clear(); });
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) QuakeClient.install();
    }

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        climateTick(l);
        quakeTick(l);
        Upheaval.tick(l);
        Volcanoes.tick(l);
        if (!Seasons.state(l).disasters || l.getGameTime() % 600 != 0) return;
        // Every 30 s, each player near a fault may feel a quake; colliding boundaries may wake a volcano.
        for (ServerPlayer p : l.players()) {
            Plate pl = plate(l, p.getBlockX(), p.getBlockZ());
            int chance = pl.boundary() == Boundary.NONE ? 6000 : pl.boundary() == Boundary.SPREADING ? 700 : 400;
            if (QUAKES.isEmpty() && RNG.nextInt(chance) == 0) {
                double m = RNG.nextDouble();
                int strength = m < .4 ? 1 : m < .65 ? 2 : m < .8 ? 3 : m < .88 ? 4 : m < .93 ? 5 : m < .96 ? 6 : m < .98 ? 7 : m < .99 ? 8 : m < .996 ? 9 : 10;
                // The great ones start some way off, so there is time to run.
                double a = RNG.nextDouble() * Math.PI * 2, r = strength < 5 ? RNG.nextInt(43) : 60 + strength * 10;
                quake(l, p.blockPosition().offset((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r)), strength);
            }
            if (pl.boundary() == Boundary.COLLIDING && RNG.nextInt(4000) == 0) { BlockPos top = peak(l, p.blockPosition(), false); if (top != null && Volcanoes.nearest(l, top, Volcanoes.APART) == null) Volcanoes.wake(l, top.below(), 4 + RNG.nextInt(6), 1200 + RNG.nextInt(2400), false); }
        }
    }

    public static Component status(ServerLevel l, BlockPos pos) {
        Plate p = plate(l, pos.getX(), pos.getZ());
        Climate c = climate(l);
        String plateLine = p.boundary() == Boundary.NONE ? "Stable ground (" + (int) p.edge() + " blocks from a fault)"
            : switch (p.boundary()) { case COLLIDING -> "Colliding plates: quakes and volcanoes"; case SPREADING -> "Spreading plates: quakes and fissures"; default -> "Sliding plates: frequent quakes"; };
        return Component.literal((c == Climate.NONE ? "" : c.title + " • ") + plateLine
            + (QUAKES.isEmpty() ? "" : " • quake active") + Volcanoes.describe(l, pos)).withColor(0xe0c080);
    }

    private static int called(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c, Fault fault) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var p = c.getSource().getPlayerOrException();
        if (p.level().dimension() != Level.OVERWORLD) { c.getSource().sendFailure(Component.literal("Disasters only happen in the Overworld.")); return 0; }
        quake(p.level(), p.blockPosition(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "magnitude"), fault, true); return 1;
    }

    static void commands(RegisterCommandsEvent e) {
        var op = (java.util.function.Predicate<net.minecraft.commands.CommandSourceStack>) src -> src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        e.getDispatcher().register(literal("disaster")
            .executes(c -> { var p = c.getSource().getPlayerOrException(); c.getSource().sendSuccess(() -> status(p.level(), p.blockPosition()), false); return 1; })
            .then(literal("quake").requires(op).then(argument("magnitude", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, STRONGEST)).executes(c -> called(c, null))
                .then(literal("shake").executes(c -> called(c, Fault.NONE))).then(literal("split").executes(c -> called(c, Fault.SPLIT)))
                .then(literal("smash").executes(c -> called(c, Fault.SMASH))).then(literal("volcano").executes(c -> called(c, Fault.VOLCANO)))))
            .then(literal("builds").requires(op).then(argument("break", com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(c -> {
                var st = Seasons.state(c.getSource().getLevel().getServer().overworld());
                st.wreckBuilds = com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "break"); st.setDirty();
                c.getSource().sendSuccess(() -> Component.literal(st.wreckBuilds ? "Quakes and volcanoes now destroy builds too." : "Builds are safe from quakes and volcanoes."), true); return 1; })))
            .then(literal("powers").requires(op).then(argument("allowed", com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(c -> {
                var st = Seasons.state(c.getSource().getLevel().getServer().overworld());
                st.powers = com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "allowed"); st.setDirty();
                c.getSource().sendSuccess(() -> Component.literal(st.powers ? "Abilities can cause disasters and turn the seasons." : "Abilities can no longer cause disasters or turn the seasons."), true); return 1; })))
            .then(literal("volcano").requires(op).executes(c -> {
                var p = c.getSource().getPlayerOrException();
                ServerLevel l = p.level().getServer().overworld();
                Volcanoes.Site old = Volcanoes.nearest(l, p.blockPosition(), 400);
                BlockPos top = old != null ? old.at : peak(l, p.blockPosition(), true);
                boolean ok = p.level() == l && top != null && Volcanoes.wake(l, old != null ? top : top.below(), 8, 20, true) != null;
                c.getSource().sendSuccess(() -> Component.literal(ok ? "A nearby mountain begins to wake. It erupts in about 30 seconds." : "No mountain close enough. Stand within 130 blocks of one, or make one: /disaster quake 8 volcano"), false); return 1; }))
            .then(literal("climate").requires(op).then(argument("event", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> { for (Climate k : Climate.values()) b.suggest(k.name().toLowerCase()); return b.buildFuture(); })
                .executes(c -> { begin(c.getSource().getLevel().getServer().overworld(), Climate.valueOf(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "event").toUpperCase())); return 1; })))
            .then(literal("influence").requires(op).then(argument("kind", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> { for (String k : new String[]{"cold", "heat", "wet", "dry", "clear"}) b.suggest(k); return b.buildFuture(); })
                .then(argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(4, 256))
                .then(argument("minutes", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 100000)).executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    ServerLevel l = p.level().getServer().overworld();
                    String kind = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "kind");
                    String key = "admin:" + p.getBlockX() / 16 + ":" + p.getBlockZ() / 16;
                    if (kind.equals("clear")) { Influences.list(l).clear(); Seasons.state(l).setDirty(); c.getSource().sendSuccess(() -> Component.literal("All influences cleared."), true); return 1; }
                    float h = kind.equals("cold") ? -1.2f : kind.equals("heat") ? .9f : 0, w = kind.equals("wet") ? .8f : kind.equals("dry") ? -.8f : 0;
                    Influences.sustain(l, key, "a " + kind + " working", p.blockPosition(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "radius"), h, w,
                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "minutes") * 60_000L);
                    c.getSource().sendSuccess(() -> Component.literal("Influence placed: " + kind), true); return 1; })))))
            .then(literal("stop").requires(op).executes(c -> {
                ServerLevel l = c.getSource().getLevel().getServer().overworld();
                QUAKES.clear(); Upheaval.clear(); Volcanoes.stop(l); begin(l, Climate.NONE);
                for (ServerPlayer p : l.players()) PacketDistributor.sendToPlayer(p, new Quake(0, 0));
                c.getSource().sendSuccess(() -> Component.literal("Disasters stopped."), true); return 1; }))
            .then(literal("natural").requires(op).then(argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(c -> {
                var st = Seasons.state(c.getSource().getLevel().getServer().overworld());
                st.disasters = com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "on"); st.setDirty();
                c.getSource().sendSuccess(() -> Component.literal("Natural disasters " + (st.disasters ? "on" : "off")), true); return 1; }))));
    }

    /** For local pictures (eternia.dev.DisasterShots): starts one, and says how much work the land took so far. */
    public static void film(ServerLevel l, BlockPos at, int magnitude, String kind) {
        if (kind.equals("wake")) { Volcanoes.Site s = Volcanoes.nearest(l, at, 300); if (s != null) s.next = 0; return; }
        QuakeEvent q = quake(l, at, magnitude, Fault.valueOf(kind.toUpperCase(Locale.ROOT)), true); q.foreshock = 20;
    }
    public static String work() { return Upheaval.report + ", " + Volcanoes.ERUPTIONS.size() + " eruptions"; }

    /** Smoke test: plates are stable and seeded, climate events change temperature, a quake runs and ends. */
    public static String test(ServerPlayer p) {
        ServerLevel l = p.level().getServer().overworld();
        StringBuilder b = new StringBuilder("disasters:");
        Plate a = plate(l, 1000, 1000), a2 = plate(l, 1000, 1000);
        int boundaries = 0;
        for (int x = -4000; x < 4000; x += 97) if (plate(l, x, 731).boundary() != Boundary.NONE) boundaries++;
        b.append(" plates stable ").append(a.equals(a2)).append(", ").append(boundaries).append("/83 samples on boundaries;");
        var st = Seasons.state(l);
        String saved = st.climate; long savedEnd = st.climateEnd;
        float normal = Seasons.temperature(l, p.blockPosition());
        begin(l, Climate.HEATWAVE); float hot = Seasons.temperature(l, p.blockPosition());
        begin(l, Climate.LONG_WINTER); float frozen = Seasons.temperature(l, p.blockPosition());
        st.climate = saved; st.climateEnd = savedEnd;
        b.append(String.format(" temp normal %.2f heatwave %.2f long winter %.2f;", normal, hot, frozen));
        quake(l, p.blockPosition(), 2);
        int ran = 0;
        while (!QUAKES.isEmpty() && ran < 1000) { quakeTick(l); ran++; }
        b.append(" magnitude 2 quake ran ").append(ran).append(" ticks and ended ").append(QUAKES.isEmpty());
        // A frost influence here makes this spot colder, and removing it restores the temperature exactly.
        float before = Seasons.temperature(l, p.blockPosition());
        Influences.sustain(l, "test:frost", "a test frost", p.blockPosition(), 32, -1.2f, .3f, 60_000);
        float during = Seasons.temperature(l, p.blockPosition()), wet = Influences.wet(l, p.blockPosition());
        float far = Influences.heat(l, p.blockPosition().offset(200, 0, 0));
        Influences.remove(l, "test:frost");
        float after = Seasons.temperature(l, p.blockPosition());
        b.append(String.format("; influence %.2f -> %.2f (wet %.2f, 200 blocks away %.2f) -> %.2f", before, during, wet, far, after));
        // Quakes and volcanic bombs only touch natural ground, and that has to include grass.
        b.append("; natural ground ").append(terrain(Blocks.GRASS_BLOCK.defaultBlockState()) && terrain(Blocks.SAND.defaultBlockState()) && terrain(Blocks.STONE.defaultBlockState())
            && !terrain(Blocks.OAK_PLANKS.defaultBlockState()) && !terrain(Blocks.CHEST.defaultBlockState()) && !terrain(Blocks.WATER.defaultBlockState()) ? "OK" : "WRONG");
        return b.toString();
    }
}
