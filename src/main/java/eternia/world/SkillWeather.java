package eternia.world;

import eternia.power.Vfx;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.commands.Commands.literal;

/**
 * Weather left behind by ice and fire area skills. It is one more source for {@link Influences}, small and short:
 * ice lays a thin snow cover and freezes still water, fire melts snow and ice. The snow and ice a skill made are
 * remembered and taken away again when it ends.
 *
 * <p>GOD/Noxys, 26 Dec: "if visually are too much players will resent the weather. Or if its too laggy they will ask me
 * to clear it." So the limits below are the point of this class. The ground changes tell the story, the client adds only
 * a handful of flakes or embers ({@link SkillWeatherClient}), and nothing here ever starts rain, fog, sound or a screen
 * effect. Blocks change in one small batch a second, so the client rebuilds terrain once a second at most, and a
 * struggling server skips its turn. All numbers are provisional.
 */
public final class SkillWeather {
    private SkillWeather() {}

    /** ICE and FIRE lie on the ground after an area skill. The others come from skills shot into the sky ({@link SkyScience}). */
    public enum Kind { ICE, FIRE, SNOW, RAIN, VIRGA, CLEAR, HEAT }

    /** Reach past the skill's own radius, and the smallest and largest area. A small skill leaves nothing. */
    static final int SPILL = 4, SMALLEST = 8, LARGEST = 16, LEAST_POWER = 4;
    /** Game ticks between batches, and columns looked at in a batch: for one area, and for the whole server. */
    static final int PULSE = 20, PER_ZONE = 16, PER_SERVER = 64;
    /** Blocks one area may have changed at a time, areas alive or fading at a time, and how far away players see them. */
    static final int MOST_BLOCKS = 900, MOST_ZONES = 48, SIGHT = 64;
    /** A server tick slower than this (milliseconds, averaged) means the weather waits. */
    static final double BUSY = 45;

    static final class Zone {
        final String key; final Kind kind; final ServerLevel level; final BlockPos at; final int radius; final long from; long until;
        /** Tops of the columns this area changed (snow at the position, or ice right below it). */
        final LongArrayList made = new LongArrayList();
        Zone(String key, Kind kind, ServerLevel level, BlockPos at, int radius, long from, long until) {
            this.key = key; this.kind = kind; this.level = level; this.at = at; this.radius = radius; this.from = from; this.until = until;
        }
        boolean over(long now) { return now >= until; }
    }

    private static final List<Zone> ZONES = new ArrayList<>();
    /** What each player was last told, so nothing is sent while nothing changes. */
    private static final Map<UUID, Integer> TOLD = new HashMap<>();
    private static int turn;

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) ->
            e.registrar("1").playToClient(Sync.TYPE, Sync.CODEC, (m, c) -> SkillWeatherClient.receive(m)));
        NeoForge.EVENT_BUS.addListener(SkillWeather::tick);
        NeoForge.EVENT_BUS.addListener(SkillWeather::commands);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> { ZONES.clear(); TOLD.clear(); Twister.clear(); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> TOLD.remove(e.getEntity().getUUID()));
    }

    /** A skill drawn from data went off: an ice or fire area leaves weather, everything else is ignored. */
    public static void cast(ServerPlayer p, eternia.vfx.PowerVisuals.Frame f) {
        if (f.motif().startsWith("SCAN")) return;   // sensing heat warms nothing
        if (SkyScience.shot(p, f)) return;
        Vec3 at = switch (f.shape()) {
            case "area" -> f.origin();
            case "aimed_area" -> f.focus();
            case "cone" -> f.origin().add(f.look().multiply(1, 0, 1).normalize().scale(f.radius() / 2));
            default -> null;
        };
        if (at != null) leave(p, Vfx.Theme.values()[f.style()], at, f.radius());
    }

    /** Leaves weather around a spot. A new cast by the same player renews or moves their area instead of adding one. */
    public static void leave(ServerPlayer p, Vfx.Theme theme, Vec3 where, double power) {
        if (p.mayBuild() && p.level() instanceof ServerLevel l) leave(l, p.getUUID(), theme, where, power);
    }

    private static void leave(ServerLevel l, UUID who, Vfx.Theme theme, Vec3 where, double power) {
        Kind kind = theme == Vfx.Theme.ICE ? Kind.ICE : theme == Vfx.Theme.FIRE ? Kind.FIRE : null;
        if (kind == null || power < LEAST_POWER || l.dimension() != Level.OVERWORLD) return;
        if (!Seasons.state(l).skillWeather) return;
        BlockPos at = BlockPos.containing(where.x, where.y + .1, where.z);
        if (!Loaded.at(l, at) || !l.canSeeSky(at.above())) return;   // no weather in a cave or a house
        int radius = Math.clamp((int) Math.round(power) + SPILL, SMALLEST, LARGEST);
        long now = System.currentTimeMillis(), until = now + (45 + 5L * radius) * 1000;
        String key = "skill:" + who + ":" + kind.name().toLowerCase();
        // Ice against fire: the newer skill wins the ground, and the older one starts to recover.
        for (Zone z : ZONES) if ((z.kind == Kind.ICE || z.kind == Kind.FIRE) && z.kind != kind && !z.over(now) && z.at.closerThan(at, Math.max(z.radius, radius))) { z.until = now; Influences.remove(l, z.key); }
        at = open(l, key, kind, at, radius, 0, until - now);
        Influences.sustain(l, key, kind == Kind.ICE ? "the chill of a skill" : "the heat of a skill", at, radius,
            kind == Kind.ICE ? -1f - .03f * radius : .9f, 0, until - now);
    }

    /** Starts an area, or renews this source's own if it is the same kind in about the same place. Returns its centre. */
    static BlockPos open(ServerLevel l, String key, Kind kind, BlockPos at, int radius, long delay, long lasts) {
        long now = System.currentTimeMillis();
        Zone same = null;
        for (Zone z : ZONES) if (z.key.equals(key) && !z.over(now)) { same = z; break; }
        if (same != null && same.kind == kind && same.radius == radius && same.at.closerThan(at, radius / 2.0)) { same.until = now + lasts; at = same.at; }
        else {
            if (same != null) same.until = now;    // the old place starts to recover
            if (ZONES.size() >= MOST_ZONES) ZONES.removeFirst();   // its snow then melts at the season's own pace
            ZONES.add(new Zone(key, kind, l, at, radius, now + delay, now + delay + lasts));
        }
        tell(l);
        return at;
    }

    /** Whether an area of this kind is working over a place. */
    static boolean over(BlockPos p, Kind kind) {
        long now = System.currentTimeMillis();
        for (Zone z : ZONES) if (z.kind == kind && !z.over(now) && z.from <= now && z.at.atY(0).closerThan(p.atY(0), z.radius)) return true;
        return false;
    }

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        Twister.tick(l);
        if (l.getGameTime() % PULSE != 0) return;
        if (ZONES.isEmpty() && TOLD.isEmpty()) return;
        if (l.getServer().getAverageTickTimeNanos() < BUSY * 1e6) pulse(l, System.currentTimeMillis());
        tell(l);
    }

    /** One batch: every area gets a turn until the server's share for this second is used up. */
    static void pulse(ServerLevel l, long now) {
        int left = PER_SERVER, n = ZONES.size();
        for (Zone z : ZONES) if (z.over(now)) { Influences.expire(l); break; }   // before asking whether the land is still cold
        for (int i = 0; i < n && left > 0; i++) {
            Zone z = ZONES.get((turn + i) % n);
            if (z.from > now || !z.over(now) && (z.kind == Kind.VIRGA || z.kind == Kind.CLEAR || z.kind == Kind.HEAT)) continue;   // nothing for the ground to do
            if (z.kind == Kind.RAIN && !z.over(now)) douse(z);
            int share = Math.min(PER_ZONE, left);
            left -= share;
            if (z.over(now)) recover(z, share, now); else for (int k = 0; k < share; k++) change(z, now);
        }
        turn = n == 0 ? 0 : (turn + 1) % n;
        ZONES.removeIf(z -> z.over(now) && z.made.isEmpty());
    }

    /** One column inside a live area. It spreads out from the middle over the first ten seconds. */
    private static void change(Zone z, long now) {
        double grown = Math.min(1, .3 + .7 * (now - z.from) / 10_000.0), r = z.radius * grown * Math.sqrt(Seasons.RNG.nextDouble()), a = Seasons.RNG.nextDouble() * Math.PI * 2;
        BlockPos near = z.at.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
        ServerLevel l = z.level;
        if (!Loaded.at(l, near)) return;
        BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, near), ground = top.below();
        if (Math.abs(top.getY() - z.at.getY()) > z.radius || !l.canSeeSky(top)) return;
        BlockState at = l.getBlockState(top), under = l.getBlockState(ground);
        boolean cold = Seasons.temperature(l, top) < Seasons.FREEZE;
        if (z.kind == Kind.RAIN) {   // waters fields and puts out fires, like any rain
            if (at.is(net.minecraft.tags.BlockTags.FIRE)) set(l, top, Blocks.AIR.defaultBlockState());
            else if (under.is(Blocks.FARMLAND)) set(l, ground, under.setValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE, 7));
        } else if (z.kind == Kind.ICE || z.kind == Kind.SNOW) {
            if (!cold || !at.isAir() || z.made.size() >= MOST_BLOCKS) return;
            if (under.is(Blocks.WATER) && under.getFluidState().isSource()) {
                if (!Seasons.natural(l, ground)) return;
                set(l, ground, Blocks.ICE.defaultBlockState());
                Seasons.state(l).ice.add(ground.asLong()); Seasons.state(l).setDirty();
            } else {
                if (under.is(Blocks.ICE) || !Blocks.SNOW.defaultBlockState().canSurvive(l, top) || !Seasons.natural(l, ground)) return;
                set(l, top, Blocks.SNOW.defaultBlockState());
            }
            z.made.add(top.asLong());
        } else if (!cold) {
            if (at.is(Blocks.SNOW)) { if (Seasons.natural(l, ground)) set(l, top, Blocks.AIR.defaultBlockState()); }
            else if (under.is(Blocks.ICE) && Seasons.state(l).ice.contains(ground.asLong()) && Seasons.natural(l, ground)) thaw(l, ground);
        }
    }

    /** Burning creatures under open sky are put out. */
    private static void douse(Zone z) {
        for (var e : z.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(z.at).inflate(z.radius, 8, z.radius), net.minecraft.world.entity.Entity::isOnFire))
            if (z.level.canSeeSky(e.blockPosition())) e.clearFire();
    }

    /** Takes back what an ended area made, outermost first. Where it is cold anyway, winter keeps it. */
    private static void recover(Zone z, int share, long now) {
        for (int k = 0; k < share && !z.made.isEmpty(); k++) {
            long column = z.made.removeLong(z.made.size() - 1);
            BlockPos top = BlockPos.of(column);
            if (!Loaded.at(z.level, top)) continue;   // melts at the season's own pace when someone comes back
            if (Seasons.temperature(z.level, top) < Seasons.FREEZE) {
                // Another ice area may be what keeps it cold: then that one takes it back later.
                for (Zone o : ZONES) if (o != z && o.kind == Kind.ICE && !o.over(now) && o.made.size() < MOST_BLOCKS && o.at.atY(0).closerThan(top.atY(0), o.radius + 1)) { o.made.add(column); break; }
                continue;
            }
            if (z.level.getBlockState(top).is(Blocks.SNOW)) set(z.level, top, Blocks.AIR.defaultBlockState());
            else if (Seasons.state(z.level).ice.contains(top.below().asLong())) thaw(z.level, top.below());
        }
    }

    private static void thaw(ServerLevel l, BlockPos ice) {
        Seasons.state(l).ice.remove(ice.asLong()); Seasons.state(l).setDirty();
        if (l.getBlockState(ice).is(Blocks.ICE)) l.setBlockAndUpdate(ice, Blocks.WATER.defaultBlockState());
    }

    private static void set(ServerLevel l, BlockPos p, BlockState s) { l.setBlock(p, s, Block.UPDATE_CLIENTS); }

    /** Ends all skill weather now and puts the land back at once. */
    static int clear(ServerLevel l) {
        int n = 0; long now = System.currentTimeMillis();
        for (Zone z : ZONES) { if (!z.over(now)) n++; Influences.remove(z.level, z.key); }
        for (Zone z : ZONES) recover(z, Integer.MAX_VALUE, Long.MAX_VALUE);
        ZONES.clear();
        Twister.clear(); SkyScience.clear(l);
        tell(l);
        return n;
    }

    /** Sends each player the areas near them, only when that has changed. */
    private static void tell(ServerLevel overworld) {
        long now = System.currentTimeMillis();
        for (ServerPlayer p : overworld.getServer().getPlayerList().getPlayers()) {
            var near = new ArrayList<Spot>(); int sum = 0;
            if (p.level() == overworld) for (Zone z : ZONES) {
                double reach = z.radius + SIGHT;
                if (z.over(now) || z.from > now || z.kind == Kind.HEAT || p.distanceToSqr(Vec3.atCenterOf(z.at)) > reach * reach || near.size() >= 16) continue;
                near.add(new Spot(z.at, z.radius, z.kind.ordinal(), (int) (z.until - now)));
                sum = sum * 31 + z.at.hashCode() * 7 + z.kind.ordinal() + Long.hashCode(z.until);
            }
            Integer was = near.isEmpty() ? TOLD.remove(p.getUUID()) : TOLD.put(p.getUUID(), sum);
            if (near.isEmpty() ? was != null : was == null || was != sum) PacketDistributor.sendToPlayer(p, new Sync(near));
        }
    }

    record Spot(BlockPos at, int radius, int kind, int msLeft) {}
    /** Server to client: the skill weather near you. */
    record Sync(List<Spot> spots) implements CustomPacketPayload {
        static final Type<Sync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "skill_weather"));
        @Override public Type<Sync> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of((b, s) -> {
            b.writeVarInt(s.spots.size());
            for (Spot x : s.spots) { b.writeBlockPos(x.at); b.writeVarInt(x.radius); b.writeVarInt(x.kind); b.writeVarInt(x.msLeft); }
        }, b -> {
            var l = new ArrayList<Spot>();
            for (int n = Math.min(16, b.readVarInt()); n > 0; n--) l.add(new Spot(b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readVarInt()));
            return new Sync(l);
        });
    }

    static void commands(RegisterCommandsEvent e) {
        var root = literal("skillweather").requires(s -> s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));
        root.executes(c -> {
            boolean on = Seasons.state(c.getSource().getServer().overworld()).skillWeather;
            c.getSource().sendSuccess(() -> Component.literal("Skill weather is " + (on ? "on" : "off") + ", " + ZONES.size() + " areas right now."), false); return 1; });
        root.then(literal("clear").executes(c -> {
            int n = clear(c.getSource().getServer().overworld());
            c.getSource().sendSuccess(() -> Component.literal("Cleared the weather of " + n + (n == 1 ? " skill." : " skills.")), true); return 1; }));
        for (boolean on : new boolean[]{true, false}) root.then(literal(on ? "on" : "off").executes(c -> {
            ServerLevel l = c.getSource().getServer().overworld();
            Seasons.state(l).skillWeather = on; Seasons.state(l).setDirty();
            if (!on) clear(l);
            c.getSource().sendSuccess(() -> Component.literal("Skill weather is now " + (on ? "on." : "off, and the land is back to normal.")), true); return 1; }));
        e.getDispatcher().register(root);
    }

    /**
     * Launch test, on a stage of grass in the open sky with a pond, snow laid by hand and a built corner: ice covers
     * and freezes, builds and distant ground stay clean, fire clears, everything is put back, and the work is timed.
     */
    public static String test(ServerPlayer p) {
        ServerLevel l = p.level().getServer().overworld();
        var st = Seasons.state(l);
        long days = st.offsetDays; String climate = st.climate; boolean was = st.skillWeather;
        clear(l);
        st.skillWeather = true; st.climate = "";
        BlockPos c = new BlockPos(p.getBlockX(), 250, p.getBlockZ());
        var wrong = new ArrayList<String>();
        var old = new HashMap<BlockPos, BlockState>();
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-20, -2, -20), c.offset(20, 1, 20))) old.put(q.immutable(), l.getBlockState(q));
        try {
            for (BlockPos q : old.keySet()) l.setBlock(q, (q.getY() < c.getY() - 1 ? Blocks.DIRT : q.getY() < c.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
            for (BlockPos q : BlockPos.betweenClosed(c.offset(2, -1, 2), c.offset(4, -1, 4))) l.setBlock(q, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
            BlockPos built = c.offset(-5, 0, -5);
            l.setBlock(built, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            // Summer, so snow here can only come from the skill.
            st.offsetDays = Math.floorMod(Seasons.Season.SUMMER.ordinal() * Seasons.DAYS - Seasons.realDays(l), 4L * Seasons.DAYS);
            if (Seasons.temperature(l, c) < Seasons.FREEZE) wrong.add("this place is cold even in summer");
            Vec3 mid = Vec3.atBottomCenterOf(c);
            leave(l, p.getUUID(), Vfx.Theme.ICE, mid, 3);
            if (!ZONES.isEmpty()) wrong.add("a small skill left weather");
            leave(l, p.getUUID(), Vfx.Theme.LIGHT, mid, 9);
            if (!ZONES.isEmpty()) wrong.add("light left weather");
            for (int i = 0; i < 5; i++) leave(l, p.getUUID(), Vfx.Theme.ICE, mid.add(i % 2, 0, 0), 9);
            if (ZONES.size() != 1) wrong.add("casting again added areas: " + ZONES.size());
            if (Exposure.at(l, c) == Exposure.Kind.COLD) wrong.add("the skill's cold is dangerous");
            long start = System.nanoTime(), now = System.currentTimeMillis() + 11_000; int pulses = 90;
            for (int i = 0; i < pulses; i++) pulse(l, now);
            double each = (System.nanoTime() - start) / 1e6 / pulses;
            int snow = count(l, c, 13, Blocks.SNOW), ice = count(l, c, 13, Blocks.ICE), outside = count(l, c, 20, Blocks.SNOW) - snow;
            if (snow < 60) wrong.add("only " + snow + " snow"); if (ice < 1) wrong.add("the pond did not freeze"); if (outside > 0) wrong.add(outside + " snow outside");
            for (BlockPos q : BlockPos.betweenClosed(built.offset(-2, 0, -2), built.offset(2, 0, 2))) if (l.getBlockState(q).is(Blocks.SNOW)) { wrong.add("snow beside a build"); break; }
            // Fire over the same ground ends the ice and melts it.
            leave(l, p.getUUID(), Vfx.Theme.FIRE, mid, 9);
            for (int i = 0; i < pulses; i++) for (Zone z : ZONES) if (z.kind == Kind.FIRE) for (int k = 0; k < PER_ZONE; k++) change(z, now);
            int after = count(l, c, 13, Blocks.SNOW);
            if (after >= snow / 2) wrong.add("fire left " + after + " of " + snow + " snow");
            if (count(l, c, 20, Blocks.FIRE) > 0) wrong.add("fire skill set the ground alight");
            clear(l);
            // The sky: every answer, then water over cooled ground snows, and a shower puts out a fire and waters a field.
            wrong.addAll(SkyScience.test());
            wrong.addAll(Twister.test(p, c));
            BlockPos fire = c.offset(-8, 0, 0), field = c.offset(0, -1, -8);
            l.setBlock(fire, Blocks.FIRE.defaultBlockState(), Block.UPDATE_CLIENTS); l.setBlock(field, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_CLIENTS);
            SkyScience.answer(l, p.getUUID(), Vfx.Theme.WATER, mid);
            if (ZONES.size() != 1 || ZONES.getFirst().kind != Kind.RAIN) wrong.add("water in mild air did not drizzle");
            // Rain picks its columns at random, and 90 turns miss a given one about once in a hundred runs.
            long later = System.currentTimeMillis() + 11_000;
            for (int i = 0; i < pulses * 4; i++) pulse(l, later);
            if (l.getBlockState(fire).is(Blocks.FIRE)) wrong.add("rain left a fire burning");
            if (l.getBlockState(field).is(Blocks.FARMLAND) && l.getBlockState(field).getValue(net.minecraft.world.level.block.FarmlandBlock.MOISTURE) < 7) wrong.add("rain left a field dry");
            if (count(l, c, 20, Blocks.SNOW) > 0) wrong.add("warm rain left snow");
            SkyScience.answer(l, p.getUUID(), Vfx.Theme.FIRE, mid);
            if (ZONES.stream().noneMatch(z -> z.kind == Kind.RAIN && z.from > now - 11_000 && z.radius == 14)) wrong.add("water then fire made no shower");
            clear(l);
            leave(l, p.getUUID(), Vfx.Theme.ICE, mid, 9);
            SkyScience.answer(l, p.getUUID(), Vfx.Theme.WATER, mid);
            if (ZONES.stream().noneMatch(z -> z.kind == Kind.SNOW)) wrong.add("water in cold air did not snow");
            clear(l);
            for (BlockPos q : new BlockPos[]{fire, field}) l.setBlock(q, (q == fire ? Blocks.AIR : Blocks.GRASS_BLOCK).defaultBlockState(), Block.UPDATE_CLIENTS);
            // Ice again, then it runs out by itself: everything goes back.
            leave(l, p.getUUID(), Vfx.Theme.ICE, mid, 9);
            for (int i = 0; i < 40; i++) pulse(l, now);
            Influences.remove(l, ZONES.getFirst().key);
            int most = count(l, c, 20, Blocks.SNOW), turns = 0;
            for (long end = ZONES.getFirst().until + 1; !ZONES.isEmpty() && turns < 200; turns++) pulse(l, end);
            int left = count(l, c, 20, Blocks.SNOW) + count(l, c, 20, Blocks.ICE), water = count(l, c, 20, Blocks.WATER);
            if (most < 30 || left > 0 || water != 9 || !ZONES.isEmpty()) wrong.add("land not put back: " + left + " of " + most + " left, water " + water + " of 9");
            st.skillWeather = false; leave(l, p.getUUID(), Vfx.Theme.ICE, mid, 9);
            if (!ZONES.isEmpty()) wrong.add("the off switch does nothing");
            String numbers = String.format("%d snow and %d ice, %d snow after fire, put back in %d s, %.3f ms of server time a second, a tornado %.1f ms", snow, ice, after, turns * PULSE / 20, each, Twister.cost);
            return "skill weather " + (wrong.isEmpty() ? "OK: " : "FAILED: " + wrong + "; ") + numbers;
        } finally {
            clear(l);
            for (var b : old.entrySet()) l.setBlock(b.getKey(), b.getValue(), Block.UPDATE_CLIENTS);
            st.offsetDays = days; st.climate = climate; st.skillWeather = was;
        }
    }

    private static int count(ServerLevel l, BlockPos c, int r, Block b) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -1, -r), c.offset(r, 0, r)))
            if (l.getBlockState(q).is(b) && (r == 20 || q.distSqr(c.atY(q.getY())) <= r * r)) n++;
        return n;
    }
}
