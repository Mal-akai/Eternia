package eternia.science;

import eternia.artisans.Ambient;
import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/**
 * What a Neutrino Bomb leaves behind. The first molecules it tears apart shake the Mana round them, and that tears the
 * next: the break runs outward through the land's own Mana, five thousand blocks in fifty seconds, until it is too thin.
 * All the Mana it ran through is gone. Land without any is a hole that Mana runs into, out of iron and out of people, so
 * nothing can be cast there, and it only fills again from its edge.
 *
 * Nothing far away is loaded for it. A void is a circle and two times; land is changed when somebody has it loaded.
 */
public final class Voids extends SavedData {
    /** How far it goes, blocks a tick, how long it stays whole, and how many ticks each block of its edge takes to close. */
    static final double RANGE = 5000, SPEED = 5;
    /** As final as falling out of the world, but it says what happened. */
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> WAVE = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("eternia", "neutrino"));
    static final long WHOLE = 24000, CLOSES = 240;
    /** Ticks for a point of the land's Mana to come back, as {@link Ambient} counts it. */
    private static final int POINT = 200;
    private static final int WIDE = 2 * (int) Math.ceil(RANGE / 16) + 3;

    static final class Hole {
        final int x, z; final long born, seed;
        /** One bit for each chunk whose land has been seen to. */
        final byte[] seen;
        /** Whoever the front has met, so nobody is hit twice. */
        final Set<UUID> met = new HashSet<>();
        Hole(int x, int z, long born, long seed, byte[] seen) { this.x = x; this.z = z; this.born = born; this.seed = seed; this.seen = seen; }
        double far(double px, double pz) { return Math.hypot(px - x - .5, pz - z - .5); }
        /** When the front reached this far out, and when the edge comes back past it. */
        long reached(double d) { return born + (long) (d / SPEED); }
        long closed(double d) { return born + WHOLE + (long) ((RANGE - d) * CLOSES); }
        boolean over(double d, long now) { return d < RANGE && now >= reached(d) && now < closed(d); }
        double front(long now) { return Math.min(RANGE, (now - born) * SPEED); }
        private int bit(int cx, int cz) { return (cx - (x >> 4) + WIDE / 2) + (cz - (z >> 4) + WIDE / 2) * WIDE; }
        boolean done(int cx, int cz) { int b = bit(cx, cz); return (seen[b >> 3] >> (b & 7) & 1) != 0; }
        void finish(int cx, int cz) { int b = bit(cx, cz); seen[b >> 3] |= (byte) (1 << (b & 7)); }
        double middle(int cx, int cz) { return far(cx * 16 + 8, cz * 16 + 8); }
    }

    private static final SavedDataType<Voids> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "mana_voids"), Voids::new, CompoundTag.CODEC.xmap(Voids::new, Voids::write), null);
    final List<Hole> holes = new ArrayList<>();
    Voids() {}
    private Voids(CompoundTag t) {
        for (var e : t.getListOrEmpty("holes")) if (e instanceof CompoundTag c) {
            var seen = c.getByteArray("seen").orElse(new byte[0]);
            holes.add(new Hole(c.getIntOr("x", 0), c.getIntOr("z", 0), c.getLongOr("born", 0L), c.getLongOr("seed", 0L), seen.length == size() ? seen.clone() : new byte[size()]));
        }
    }
    private CompoundTag write() {
        var t = new CompoundTag(); var all = new ListTag();
        for (var h : holes) { var c = new CompoundTag(); c.putInt("x", h.x); c.putInt("z", h.z); c.putLong("born", h.born); c.putLong("seed", h.seed); c.putByteArray("seen", h.seen.clone()); all.add(c); }
        t.put("holes", all);
        return t;
    }
    private static int size() { return (WIDE * WIDE + 7) / 8; }
    static Voids of(ServerLevel l) { return l.getDataStorage().computeIfAbsent(TYPE); }
    private static long now(ServerLevel l) { return l.getServer().overworld().getGameTime(); }

    static Hole open(ServerLevel l, BlockPos at) {
        var h = new Hole(at.getX(), at.getZ(), now(l), l.getRandom().nextLong(), new byte[size()]);
        of(l).holes.add(h); of(l).setDirty();
        return h;
    }
    static int close(ServerLevel l) { var v = of(l); int n = v.holes.size(); v.holes.clear(); v.setDirty(); return n; }

    // ---- what it does to Mana ----

    /** The most Mana (or Tao) the land here can hold right now: nothing in a void, and slowly more once its edge has passed. */
    public static int most(Level level, double x, double z) {
        if (!(level instanceof ServerLevel l)) return Integer.MAX_VALUE;
        var all = of(l).holes;
        if (all.isEmpty()) return Integer.MAX_VALUE;
        long now = now(l), out = Integer.MAX_VALUE;
        for (var h : all) {
            double d = h.far(x, z);
            if (d >= RANGE || now < h.reached(d)) continue;
            out = Math.min(out, Math.max(0, now - h.closed(d)) / POINT);
        }
        return (int) out == 0 && eternia.city.Capital.zone(l, BlockPos.containing(x, l.getSeaLevel() + 1, z)) ? Integer.MAX_VALUE : (int) out;
    }
    /** Whether this place is inside a void. The capital's own wards keep it out. */
    public static boolean over(ServerLevel l, Vec3 at) {
        var all = of(l).holes;
        if (all.isEmpty()) return false;
        long now = now(l);
        for (var h : all) if (h.over(h.far(at.x, at.z), now)) return !eternia.city.Capital.zone(l, BlockPos.containing(at));
        return false;
    }
    public static boolean over(LivingEntity e) { return e.level() instanceof ServerLevel l && over(l, e.position()); }
    public static final String WHY = "{-This is a Mana void!} Nothing you shape holds together here. **Fists, Stamina and machines still work.**";

    /** How full of Mana the land was when the front of this one came by, from 0 to 1. */
    static double share(ServerLevel l, BlockPos at, Hole h) {
        double d = h.far(at.getX() + .5, at.getZ() + .5);
        long then = h.reached(d);
        for (var o : of(l).holes) if (o != h && o.born <= h.born && o.over(o.far(at.getX() + .5, at.getZ() + .5), then)) return 0;
        return Math.clamp(Ambient.landAt(l, at, then) / (double) Ambient.landCap(), 0, 1);
    }
    static float harm(double share, double d) { return share < .05 || d >= RANGE ? 0 : (float) (Neutrino.HARM * share * (1 - d / RANGE) * (1 - d / RANGE)); }

    private static final Map<ServerPlayer, Boolean> IN = new WeakHashMap<>();
    /** Once a second: Mana and Tao run out of whoever stands in one. */
    static void second(ServerPlayer p) {
        boolean in = !p.isSpectator() && over(p);
        if (in != IN.getOrDefault(p, false)) {
            IN.put(p, in);
            eternia.fun.Fun.cheer(p, in ? "MANA VOID" : "MANA AGAIN", in ? "{-No Mana. No Tao. No magic.} **Machines, guns and fists** still work." : "{+The land here has Mana.} Yours comes back.", in ? 0x8fa3b0 : 0x7fe9ff);
            if (in) p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 1, .5f);
        }
        if (!in) return;
        if (!p.isCreative()) PlayerPoints.drain(p, .1);
        p.level().sendParticles(p, ParticleTypes.WHITE_ASH, false, false, p.getX(), p.getY() + 5, p.getZ(), 90, 14, 5, 14, .01);
    }

    // ---- the front ----

    private static final double BUDGET = 5;
    static void step(ServerLevel l) {
        var v = of(l);
        if (v.holes.isEmpty()) return;
        long now = now(l);
        if (v.holes.removeIf(h -> now > h.closed(0) + (long) Ambient.landCap() * POINT)) v.setDirty();
        for (var h : v.holes) if (now <= h.reached(RANGE) + 1) front(l, h, now);
        long until = System.nanoTime() + (long) (BUDGET * 1e6);
        if (l.getServer().getAverageTickTimeNanos() < 35e6 || l.getGameTime() % 4 == 0) land(l, v, now, until);   // a busy server takes longer over it
    }
    /** One tick of the wave: whoever it passes is torn at, and whoever is near sees it come. */
    static void front(ServerLevel l, Hole h, long now) {
        double to = h.front(now), from = to - SPEED;
        // First everyone it passes, then the harm: the dead drop things into the very list this reads, and that can send it in circles.
        var passed = new ArrayList<LivingEntity>();
        for (var e : l.getEntities().getAll()) {
            if (!(e instanceof LivingEntity x) || !x.isAlive()) continue;
            double d = h.far(x.getX(), x.getZ());
            if (d <= to && d >= from - 6 && h.met.add(x.getUUID())) passed.add(x);   // 6 blocks of slack for whoever runs at it
        }
        for (var x : passed) if (x.isAlive()) meet(l, h, x, h.far(x.getX(), x.getZ()));
        var shown = new ArrayList<ServerPlayer>();
        for (var p : l.players()) {
            double d = h.far(p.getX(), p.getZ()), gap = d - to;
            if (d < 1 || d > RANGE + 100 || gap > 160 || gap < -60) continue;
            if (gap > 0 && gap <= 100 && gap > 100 - SPEED) {
                eternia.world.Disasters.shake(p, 1.6f, 50);
                p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.WEATHER, 3, .5f);
            }
            if (gap <= 160 && gap > 160 - SPEED && shown.stream().noneMatch(o -> o.distanceToSqr(p) < 48 * 48)) {   // one wall is enough for people who stand together
                shown.add(p);
                SpellFx.spawn(l, p.position(), SpellFx.FRONT, 0x9fd8ff, (float) gap, 64, new Vec3(p.getX() - h.x - .5, 0, p.getZ() - h.z - .5), (float) SPEED);
            }
            double turn = Math.atan2(p.getZ() - h.z - .5, p.getX() - h.x - .5), step = 5 / Math.max(to, 20);
            for (int i = -14; i <= 14; i++) {
                double a = turn + i * step, x = h.x + .5 + Math.cos(a) * to, z = h.z + .5 + Math.sin(a) * to;
                for (int y = -4; y <= 32; y += 12) l.sendParticles(p, ParticleTypes.WHITE_ASH, true, true, x, p.getY() + y + l.getRandom().nextDouble() * 9, z, 5, 2, 4, 2, .02);
            }
        }
    }
    static void meet(ServerLevel l, Hole h, LivingEntity x, double d) {
        if (x instanceof Player p && p.isSpectator()) return;
        var p = x instanceof ServerPlayer s ? s : null;
        if (eternia.city.Capital.zone(l, x.blockPosition())) { if (p != null) p.sendSystemMessage(Emphasis.CHAT.of("{+Veyr's wards held the wave back.}")); return; }
        if (p != null) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new eternia.vfx.ImpactFrame(3, 0xdff4ff));
            eternia.world.Disasters.shake(p, 3, 60);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.WEATHER, 4, .5f);
            if (!p.isCreative()) PlayerPoints.drain(p, 1);
        }
        if (p != null && p.isCreative()) return;
        float harm = harm(share(l, x.blockPosition(), h), d);
        if (harm < 1) { if (p != null) p.sendSystemMessage(Emphasis.CHAT.of("{+The wave went straight through you.} There was hardly any Mana here for it to break.")); return; }
        x.damageCooldownTime = 0;
        x.hurtServer(l, l.damageSources().source(WAVE), harm);   // armour and wards are made of molecules too
        l.sendParticles(ParticleTypes.WHITE_ASH, x.getX(), x.getY() + x.getBbHeight() / 2, x.getZ(), 60, x.getBbWidth() / 2, x.getBbHeight() / 2, x.getBbWidth() / 2, .02);
    }

    // ---- the land ----

    /** Sees to the land round every player, the nearest first, for as long as this tick has time. */
    static void land(ServerLevel l, Voids v, long now, long until) {
        int view = l.getServer().getPlayerList().getViewDistance() + 1;
        for (var h : v.holes) for (var p : l.players()) {
            int px = p.getBlockX() >> 4, pz = p.getBlockZ() >> 4;
            if (h.middle(px, pz) > RANGE + view * 24) continue;
            for (int r = 0; r <= view; r++) for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k += Math.abs(i) == r ? 1 : Math.max(1, 2 * r)) {
                int cx = px + i, cz = pz + k;
                double d = h.middle(cx, cz);
                if (d >= RANGE || now < h.reached(d) || h.done(cx, cz) || !scar(l, h, cx, cz, d)) continue;
                h.finish(cx, cz); v.setDirty();
                if (System.nanoTime() > until) return;
            }
        }
    }
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    /** Whether this was alive, or hung on something that was. */
    private static boolean living(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.BAMBOO) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.MUSHROOM_STEM)
            || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON) || s.is(Blocks.MOSS_CARPET) || s.is(Blocks.PALE_MOSS_CARPET) || s.is(Blocks.VINE)
            || s.getBlock() instanceof net.minecraft.world.level.block.VegetationBlock;
    }
    /** Kills what grows in one chunk, turns its soil to dust and, close in, carries the top of the land off. False while its neighbours are not loaded. */
    static boolean scar(ServerLevel l, Hole h, int cx, int cz, double d) {
        LevelChunk c = l.getChunkSource().getChunkNow(cx, cz);
        if (c == null) return false;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) if (l.getChunkSource().getChunkNow(cx + i, cz + k) == null) return false;
        if (share(l, new BlockPos(cx * 16 + 8, l.getSeaLevel(), cz * 16 + 8), h) < .05) return true;   // nothing to break here: a green island
        var free = new HashMap<Integer, Boolean>();
        var q = new BlockPos.MutableBlockPos();
        double strong = 1 - d / RANGE;
        int deep = d < 1200 ? 1 + (int) (5 * (1 - d / 1200)) : 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int wx = cx * 16 + x, wz = cz * 16 + z, top = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            int lx = wx, lz = wz, lt = top;
            if (!free.computeIfAbsent((x >> 2) * 4 + (z >> 2), n -> eternia.world.Disasters.wild(l, new BlockPos((lx >> 2 << 2) + 2, lt, (lz >> 2 << 2) + 2), 5))) continue;
            int y = top;
            for (int left = 48; left > 0 && y > l.getMinY(); left--, y--) {   // down through the trees to the ground
                var s = l.getBlockState(q.set(wx, y, wz));
                if (s.isAir()) continue;
                if (!living(s)) break;
                l.setBlock(q, (s.getFluidState().isEmpty() ? Blocks.AIR : Blocks.WATER).defaultBlockState(), FLAGS);
            }
            var ground = l.getBlockState(q.set(wx, y, wz));
            if (!ground.getFluidState().isEmpty() || ground.isAir()) continue;
            int hash = hash(h.seed, wx, wz), patch = hash(h.seed, wx >> 2, wz >> 2);
            int off = deep == 0 ? 0 : Math.max(0, deep - 1 + (patch & 1) + (hash & 1));
            if (off > 0 && !dry(l, wx, y, wz, off)) off = 0;   // never opens the bank of a lake
            for (; off > 0 && y > l.getMinY() + 8; off--, y--) {
                var s = l.getBlockState(q.set(wx, y, wz));
                if (s.getDestroySpeed(l, q) < 0 || s.hasBlockEntity() || !s.getFluidState().isEmpty()) break;
                l.setBlock(q, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            ground = l.getBlockState(q.set(wx, y, wz));
            boolean soil = ground.is(BlockTags.DIRT) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.PODZOL) || ground.is(Blocks.MYCELIUM) || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.MOSS_BLOCK);
            if (!soil && deep == 0 || !ground.isCollisionShapeFullBlock(l, q) || ground.hasBlockEntity() || ground.getDestroySpeed(l, q) < 0) continue;
            l.setBlock(q, dust(strong, hash, patch).defaultBlockState(), FLAGS);
        }
        return true;
    }
    private static boolean dry(ServerLevel l, int x, int y, int z, int down) {
        for (int i = 0; i <= down; i++) for (var s : net.minecraft.core.Direction.Plane.HORIZONTAL) if (!l.getFluidState(new BlockPos(x + s.getStepX(), y - i, z + s.getStepZ())).isEmpty()) return false;
        return true;
    }
    /** Only what nature lays down itself: anything that counts as built would shield the land round it. */
    private static Block dust(double strong, int hash, int patch) {
        int a = Math.floorMod(hash >> 4, 100), b = Math.floorMod(patch >> 4, 100);
        if (strong > .9 && a < 6) return Blocks.MAGMA_BLOCK;
        if (b < strong * 110 - 20) return a < 60 ? Blocks.TUFF : a < 85 ? Blocks.GRAVEL : Blocks.ANDESITE;
        return a < 70 ? Blocks.COARSE_DIRT : Blocks.DIRT;
    }
    private static int hash(long seed, int x, int z) { long n = seed ^ x * 341873128712L ^ z * 132897987541L; n = (n ^ n >>> 29) * 0xbf58476d1ce4e5b9L; n = (n ^ n >>> 32) * 0x94d049bb133111ebL; return (int) (n >>> 33); }
}
