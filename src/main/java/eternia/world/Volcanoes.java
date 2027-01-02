package eternia.world;

import eternia.text.Voice;
import com.mojang.math.Transformation;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * Volcanoes that stay in the world. Each one sleeps for days, wakes for a day or a few, erupts several times while it is
 * awake, and goes back to sleep (all in in-game days, saved with the world). A mountain on colliding plates can become
 * one, and so can a mountain that an earthquake has just pushed up.
 *
 * An eruption blows the summit open, fills it with lava, throws boulders over hundreds of blocks, raises a column of ash
 * with lightning in it and sends rivers of lava down the slopes. The rivers harden afterwards; the lake in the crater
 * stays molten until the volcano sleeps. Nothing built is hit, burned or buried unless /disaster builds is true.
 */
public final class Volcanoes {
    private Volcanoes() {}
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "eternia");
    /** Ash clouds and boulders: a block display that is seen from much farther away than Minecraft's own, and never saved. */
    public static final DeferredHolder<EntityType<?>, EntityType<Debris>> DEBRIS = ENTITIES.register("volcanic_debris", () ->
        EntityType.Builder.<Debris>of(Debris::new, MobCategory.MISC).noLootTable().noSave().noSummon().sized(0, 0).clientTrackingRange(32).updateInterval(1)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("eternia", "volcanic_debris"))));
    public static final class Debris extends Display.BlockDisplay {
        Debris(EntityType<?> type, Level level) { super(type, level); }
        /** On the player's side this always counts as above the world. The game skips entities in a part of the world it
         *  has not drawn yet, such as the inside of a crater seen from the valley, where every ash cloud starts. */
        @Override public BlockPos blockPosition() { return level().isClientSide() ? super.blockPosition().atY(level().getMaxY() + 1) : super.blockPosition(); }
    }
    static void register(IEventBus bus) { ENTITIES.register(bus); }
    static final int DAY = 24000, RUMBLE = 600;
    /** How far apart two volcanoes are at least. */
    static final int APART = 220;
    static final int BOMBS = 28, PUFF_LIFE = 260;
    private static final Random RNG = Disasters.RNG;

    /** One volcano, saved with the world. Times are game time in ticks. */
    static final class Site {
        BlockPos at; int size; boolean active, open, called; long until, next;
        /** Lava on the slopes and in the crater, so that it can harden later, even after a restart. */
        final LongArrayList rivers = new LongArrayList(), lake = new LongArrayList();
        static Site load(CompoundTag t) {
            Site s = new Site();
            s.at = BlockPos.of(t.getLongOr("at", 0)); s.size = t.getIntOr("size", 5); s.active = t.getBooleanOr("active", false); s.open = t.getBooleanOr("open", false); s.called = t.getBooleanOr("called", false);
            s.until = t.getLongOr("until", 0); s.next = t.getLongOr("next", 0);
            s.rivers.addElements(0, t.getLongArray("rivers").orElse(new long[0])); s.lake.addElements(0, t.getLongArray("lake").orElse(new long[0]));
            return s;
        }
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putLong("at", at.asLong()); t.putInt("size", size); t.putBoolean("active", active); t.putBoolean("open", open); t.putBoolean("called", called);
            t.putLong("until", until); t.putLong("next", next);
            t.putLongArray("rivers", rivers.toLongArray()); t.putLongArray("lake", lake.toLongArray());
            return t;
        }
    }
    static void load(ListTag list, List<Site> into) { for (var t : list) if (t instanceof CompoundTag c) into.add(Site.load(c)); }
    static ListTag save(List<Site> all) { ListTag l = new ListTag(); for (Site s : all) l.add(s.save()); return l; }
    /** Whether there is a volcano, awake or asleep, within so many blocks. */
    public static boolean near(ServerLevel l, net.minecraft.core.BlockPos p, double within) { return nearest(l, p, within) != null; }
    static List<Site> sites(ServerLevel l) { return Seasons.state(l).volcanoes; }

    static Site nearest(ServerLevel l, BlockPos p, double within) {
        Site best = null; double d = within * within;
        for (Site s : sites(l)) { double dx = s.at.getX() - p.getX(), dz = s.at.getZ() - p.getZ(), q = dx * dx + dz * dz; if (q < d) { d = q; best = s; } }
        return best;
    }

    /** Makes a mountain a volcano, or wakes the one already there. It erupts after so many ticks. */
    static Site wake(ServerLevel l, BlockPos summit, int size, int in, boolean called) {
        if (summit == null) return null;
        Site s = nearest(l, summit, APART);
        if (s == null) {
            if (!Upheaval.wild(l, summit, Upheaval.SAFE)) return null;
            s = new Site(); s.at = summit.immutable(); s.size = Math.max(1, Math.min(10, size)); sites(l).add(s);
        }
        long now = l.getGameTime();
        s.active = true; s.called |= called; s.until = now + DAY + RNG.nextInt(2 * DAY); s.next = now + in;
        Seasons.state(l).setDirty();
        tell(l, s.at, 700, "A mountain smokes. The volcano is awake.", 0xff8a40);
        return s;
    }

    private static void tell(ServerLevel l, BlockPos at, double r, String what, int color) {
        for (ServerPlayer p : Disasters.near(l, at, r)) Voice.WORLD.line(what.replaceFirst("[Tt]he volcano", "The volcano to the **" + Disasters.compass(p.blockPosition(), at) + "**")).to(p);
    }

    private static void sleep(ServerLevel l, Site s) {
        s.active = false; s.called = false; s.until = l.getGameTime() + (10L + RNG.nextInt(31)) * DAY;
        tell(l, s.at, 700, "A mountain falls silent. The volcano sleeps.", 0xb0a898);
        Seasons.state(l).setDirty();
    }

    /** What a player's machine or rite can know of a volcano: where its summit is, how big it is, and what it does. */
    public record Seen(BlockPos at, int size, boolean awake, boolean erupting) {}
    public static Seen seen(ServerLevel l, BlockPos p, double within) {
        Site s = nearest(l, p, within);
        return s == null ? null : new Seen(s.at, s.size, s.active, ERUPTIONS.stream().anyMatch(e -> e.site == s));
    }
    /** Heat is being let out: a sleeping volcano sleeps on, a waking one does not erupt again and dozes off within 5 minutes. An eruption has to run its course. */
    public static void vented(ServerLevel l, BlockPos p, double within) {
        Site s = nearest(l, p, within); if (s == null) return; long now = l.getGameTime();
        if (!s.active) s.until = Math.max(s.until, now + DAY); else { s.next = Math.max(s.next, now + 1200); s.until = Math.min(s.until, now + 6000); }
        Seasons.state(l).setDirty();
    }
    /** It falls asleep at once, for at least this many days. */
    public static void lull(ServerLevel l, BlockPos p, double within, int days) {
        Site s = nearest(l, p, within); if (s == null) return; if (s.active) sleep(l, s); s.until = Math.max(s.until, l.getGameTime() + (long) days * DAY); Seasons.state(l).setDirty();
    }

    static String describe(ServerLevel l, BlockPos p) {
        Site s = nearest(l, p, 2000);
        if (s == null) return "";
        int d = (int) Math.sqrt(s.at.atY(0).distSqr(p.atY(0)));
        return " • volcano " + d + " blocks " + Disasters.compass(p, s.at) + ", " + (ERUPTIONS.stream().anyMatch(e -> e.site == s) ? "erupting" : s.active ? "active" : "dormant");
    }

    // ---- the life of a volcano ---------------------------------------------------------------------------------
    static final List<Eruption> ERUPTIONS = new ArrayList<>();

    static void tick(ServerLevel l) {
        for (Eruption e : List.copyOf(ERUPTIONS)) if (e.level == l && !e.tick()) { ERUPTIONS.remove(e); e.close(); }
        fly(l);
        long now = l.getGameTime();
        if (now % 10 != 0) return;
        boolean on = Seasons.state(l).disasters;
        for (Site s : sites(l)) {
            boolean busy = false;
            for (Eruption e : ERUPTIONS) busy |= e.site == s;
            if (!busy) { harden(l, s.rivers, 40); if (!s.active) harden(l, s.lake, 25); }
            if (busy || !on && !s.called) continue;
            if (now >= s.until) {
                if (s.active) sleep(l, s); else wake(l, s.at, s.size, 1200 + RNG.nextInt(4800), false);
                continue;
            }
            if (!s.active) continue;
            if (here(l, s.at)) {
                puffs(l, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, s.at.getX() + .5, s.at.getY() + 2, s.at.getZ() + .5, 2, 1 + s.size * .3, .5, .01);
                if (RNG.nextInt(300) == 0) Disasters.quake(l, s.at, 2, Disasters.Fault.NONE, false);
            }
            if (now < s.next) continue;
            if (!here(l, s.at) || Disasters.near(l, s.at, 500).isEmpty()) { s.next = now + 600; continue; }   // nobody there to see it
            erupt(l, s);
        }
    }

    static Eruption erupt(ServerLevel l, Site s) {
        Eruption e = new Eruption(l, s); ERUPTIONS.add(e);
        s.next = l.getGameTime() + e.lasts + 6000 + RNG.nextInt(9000); Seasons.state(l).setDirty();
        return e;
    }
    private static boolean here(ServerLevel l, BlockPos p) { return l.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) != null; }

    /** Turns some of this lava into rock; what is not loaded waits. */
    static void harden(ServerLevel l, LongArrayList lava, int most) {
        for (int i = 0; i < most && !lava.isEmpty(); i++) {
            int k = RNG.nextInt(lava.size()); BlockPos p = BlockPos.of(lava.getLong(k));
            if (!here(l, p)) continue;
            lava.set(k, lava.getLong(lava.size() - 1)); lava.removeLong(lava.size() - 1);
            if (l.getFluidState(p).is(net.minecraft.tags.FluidTags.LAVA)) {
                int r = RNG.nextInt(10);
                l.setBlockAndUpdate(p, (r < 5 ? Blocks.BASALT : r < 8 ? Blocks.BLACKSTONE : r < 9 ? Blocks.MAGMA_BLOCK : Blocks.OBSIDIAN).defaultBlockState());
            }
        }
        if (!lava.isEmpty()) Seasons.state(l).setDirty();
    }

    private static void puffs(ServerLevel l, ParticleOptions p, double x, double y, double z, int n, double wide, double high, double speed) {
        l.sendParticles(p, true, true, x, y, z, n, wide, high, wide, speed);
    }

    // ---- an eruption -------------------------------------------------------------------------------------------
    static final class Eruption {
        final ServerLevel level; final Site site; final int lasts; int age, blast; boolean lake;
        final List<River> rivers = new ArrayList<>(); final LongOpenHashSet cleared = new LongOpenHashSet(), molten = new LongOpenHashSet();
        Eruption(ServerLevel level, Site site) { this.level = level; this.site = site; lasts = RUMBLE + 1500 + site.size * 150; }

        double crater() { return 5 + site.size * 1.2; }

        boolean tick() {
            age++;
            BlockPos at = site.at; double x = at.getX() + .5, y = at.getY() + 1, z = at.getZ() + .5; int size = site.size;
            if (!here(level, at)) return age < lasts;
            if (age < RUMBLE) {
                if (age % 4 == 0) puffs(level, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y, z, 2, 2, 1, .03);
                if (age % 200 == 1) Disasters.quake(level, at, 2 + age / 200, Disasters.Fault.NONE, false);
                return true;
            }
            if (age == RUMBLE) {
                tell(level, at, 1500, "A mountain blows itself open! The volcano erupts. **Keep away from it, and get under a roof.**", 0xff5020);
                for (long p : site.rivers) molten.add(p);
                double r = crater();
                Runnable fill = () -> { fill(); for (int i = 0, n = 3 + size / 2; i < n; i++) rivers.add(new River(this, Math.PI * 2 * (i + RNG.nextDouble() * .7) / n)); };
                if (site.open) fill.run();
                else { site.open = true; Upheaval.start(level, at, new Upheaval.Bowl(at.getX(), at.getZ(), r, 5 + size * .9, RNG.nextLong()), false, fill); }
                boom(1);
            }
            if (age >= lasts) { for (ServerPlayer p : Disasters.near(level, at, 250)) eternia.science.Research.erupted(p); return false; }
            if (age - blast > 260 + RNG.nextInt(200)) boom(.7);
            boolean slow = level.getServer().getAverageTickTimeNanos() > SkillWeather.BUSY * 1e6;
            if (age % 2 == 0) puffs(level, ParticleTypes.LAVA, x, y, z, 5, crater() * .4, 1, .2);
            if (age % 3 == 0) puffs(level, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y + 3, z, 2, crater() * .4, 2, .06);
            if (age % (slow ? 9 : 3) == 0) cloud(level, new Vec3(x, y, z), size, 0);
            if (age % (slow ? 8 : 3) == 1) fire(level, new Vec3(x, y, z), size);
            if (age % (slow ? 12 : Math.max(3, 9 - size / 2)) == 0) bomb(level, site);
            if (RNG.nextInt(90) == 0) bolt(x, y + 12 + RNG.nextInt(30), z);
            if (age % 10 == 0) for (ServerPlayer p : Disasters.near(level, at, 120 + size * 25)) {
                level.sendParticles(p, ParticleTypes.ASH, false, false, p.getX(), p.getY() + 4, p.getZ(), 25, 9, 4, 9, .01);
                PacketDistributor.sendToPlayer(p, new Quake((float) (.12 + .5 * Math.max(0, 1 - Math.sqrt(p.blockPosition().distSqr(at)) / 200)), 20));
            }
            if (age % 3 == 0 && lake) for (River r : rivers) r.flow();
            return true;
        }

        /** A burst: everybody for a kilometre around hears and feels it. */
        void boom(double strength) {
            blast = age;
            Vec3 c = Vec3.atCenterOf(site.at);
            puffs(level, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 3, c.z, (int) (2 + site.size * strength), crater() * .5, 4, 0);
            for (int i = 0, n = (int) (12 * strength) + site.size; i < n; i++) { cloud(level, c, site.size, 1); if (i % 4 == 0) bomb(level, site); if (i % 2 == 0) fire(level, c, site.size); }
            for (ServerPlayer p : Disasters.near(level, site.at, 400 + site.size * 100)) {
                double d = Math.sqrt(p.blockPosition().distSqr(site.at)), near = 1 - d / (400 + site.size * 100);
                // Played close to the listener, from the right side, because Minecraft fades every sound out after a few chunks.
                Vec3 from = p.position().add(c.subtract(p.position()).normalize().scale(Math.min(d, 8)));
                p.connection.send(new ClientboundSoundPacket(SoundEvents.GENERIC_EXPLODE, SoundSource.AMBIENT, from.x, from.y, from.z, (float) (.5 + 3 * near), .45f, level.getRandom().nextLong()));
                p.connection.send(new ClientboundSoundPacket(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.LIGHTNING_BOLT_THUNDER), SoundSource.AMBIENT, from.x, from.y, from.z, (float) (.4 + 2 * near), .5f, level.getRandom().nextLong()));
                PacketDistributor.sendToPlayer(p, new Quake((float) (3 * near * strength), 50));
            }
        }

        /** Lightning made by the ash itself: it only looks and sounds, it never strikes or burns. */
        private void bolt(double x, double y, double z) {
            var b = net.minecraft.world.entity.EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
            if (b == null) return;
            b.setVisualOnly(true); b.setPos(x + RNG.nextGaussian() * 8, y, z + RNG.nextGaussian() * 8); level.addFreshEntity(b);
        }

        /** Fills the crater as high as its rim holds it. */
        void fill() {
            int r = (int) Math.ceil(crater());
            BlockPos low = null;
            for (int i = -r / 2; i <= r / 2; i++) for (int k = -r / 2; k <= r / 2; k++) {
                int x = site.at.getX() + i, z = site.at.getZ() + k, y = Upheaval.ground(level, x, z);
                if (y != Integer.MIN_VALUE && (low == null || y < low.getY())) low = new BlockPos(x, y, z);
            }
            lake = true;
            if (low == null) return;
            site.at = low; Seasons.state(level).setDirty();
            for (int up = 1; up <= 2 + site.size / 2; up++) {
                int y = low.getY() + up;
                var seen = new LongOpenHashSet(); var next = new ArrayDeque<BlockPos>(); next.add(low.atY(y)); seen.add(low.atY(y).asLong());
                var pool = new ArrayList<BlockPos>(); boolean holds = true;
                while (holds && !next.isEmpty()) {
                    BlockPos q = next.poll();
                    if (q.distSqr(low.atY(y)) > (r + 3) * (r + 3) || !here(level, q)) { holds = false; break; }
                    pool.add(q);
                    for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) { BlockPos n = q.relative(d); if (seen.add(n.asLong()) && Upheaval.ground(level, n.getX(), n.getZ()) < y) next.add(n); }
                }
                if (!holds) break;
                for (BlockPos q : pool) if (level.getBlockState(q).isAir()) { level.setBlock(q, Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE); site.lake.add(q.asLong()); }
            }
            if (site.lake.isEmpty()) vent(low);
        }

        /** On a lopsided summit the crater is open on one side and holds nothing. Then a round vent is sunk into its floor,
         *  below the lowest ground around it, so that every volcano has its lake. */
        private void vent(BlockPos c) {
            int r = Math.max(2, (int) (crater() * .35)), brim = Integer.MAX_VALUE;
            if (!Upheaval.wild(level, c, r + 3)) return;
            for (int i = -r - 1; i <= r + 1; i++) for (int k = -r - 1; k <= r + 1; k++) {
                if (i * i + k * k > (r + 1.5) * (r + 1.5)) continue;
                int y = here(level, c.offset(i, 0, k)) ? Upheaval.ground(level, c.getX() + i, c.getZ() + k) : Integer.MIN_VALUE;
                if (y == Integer.MIN_VALUE) return;
                brim = Math.min(brim, y);
            }
            int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;
            for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k++) {
                if (i * i + k * k > r * r) continue;
                int x = c.getX() + i, z = c.getZ() + k;
                for (int y = Upheaval.ground(level, x, z); y > brim; y--) level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), flags);
                for (int y = brim; y > brim - 2; y--) { BlockPos q = new BlockPos(x, y, z); level.setBlock(q, Blocks.LAVA.defaultBlockState(), flags); site.lake.add(q.asLong()); }
                level.setBlock(new BlockPos(x, brim - 2, z), Blocks.MAGMA_BLOCK.defaultBlockState(), flags);
            }
            // The wall is solid down to the bottom, even where a cave runs past.
            for (int i = -r - 1; i <= r + 1; i++) for (int k = -r - 1; k <= r + 1; k++) if (i * i + k * k > r * r && i * i + k * k <= (r + 1.5) * (r + 1.5))
                for (int y = brim; y > brim - 2; y--) { BlockPos q = new BlockPos(c.getX() + i, y, c.getZ() + k); if (!Disasters.terrain(level.getBlockState(q))) level.setBlock(q, Blocks.BASALT.defaultBlockState(), flags); }
        }

        void close() { Seasons.state(level).setDirty(); if (age >= lasts) tell(level, site.at, 1500, "The mountain is done, for now. The volcano grows quiet, and its lava cools.", 0xd0a080); }
    }

    /** A river of lava looking for its way down the mountain, three blocks wide, in a bed of its own. */
    private static final class River {
        final Eruption e; int x, z, steps; double dx, dz; boolean over;
        River(Eruption e, double a) {
            this.e = e; dx = Math.cos(a); dz = Math.sin(a);
            // It spills over the rim: the highest ground between the lake and the slope.
            int top = Integer.MIN_VALUE; double rim = e.crater();
            for (int r = 3; r < e.crater() * 1.6; r++) {
                int px = e.site.at.getX() + (int) Math.round(dx * r), pz = e.site.at.getZ() + (int) Math.round(dz * r);
                int y = here(e.level, new BlockPos(px, 0, pz)) ? Upheaval.ground(e.level, px, pz) : Integer.MIN_VALUE;
                if (y > top) { top = y; rim = r; }
            }
            x = e.site.at.getX() + (int) Math.round(dx * (rim + 1.5)); z = e.site.at.getZ() + (int) Math.round(dz * (rim + 1.5));
        }
        void flow() {
            if (over) return;
            if (++steps > 60 + e.site.size * 22 || !here(e.level, new BlockPos(x, 0, z))) { over = true; return; }
            int y = Upheaval.ground(e.level, x, z);
            if (y == Integer.MIN_VALUE) { over = true; return; }
            BlockPos at = new BlockPos(x, y, z);
            if (steps % 5 == 1 && !Upheaval.wild(e.level, at, 24)) { over = true; return; }
            if (e.level.getFluidState(at.above()).is(net.minecraft.tags.FluidTags.WATER)) {   // it meets water: steam, and a new bank of rock
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-2, 1, -2), at.offset(2, 2, 2))) if (e.level.getBlockState(q).is(Blocks.WATER)) e.level.setBlockAndUpdate(q, (RNG.nextInt(3) == 0 ? Blocks.OBSIDIAN : Blocks.BASALT).defaultBlockState());
                puffs(e.level, ParticleTypes.CLOUD, x, y + 3, z, 30, 2, 1, .05);
                e.level.playSound(null, at, SoundEvents.LAVA_EXTINGUISH, SoundSource.AMBIENT, 2, .6f);
                over = true; return;
            }
            burn(at);
            int sx = Math.abs(dx) > Math.abs(dz) ? 0 : 1, sz = 1 - sx;
            for (int k = -1; k <= 1; k++) pour(x + sx * k, z + sz * k, y);
            // Down the steepest way, but not back; on the flat it keeps its direction for a while.
            double best = -1e9; int bx = 0, bz = 0;
            for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
                if (i == 0 && k == 0 || e.molten.contains(BlockPos.asLong(x + i, 0, z + k)) || !here(e.level, new BlockPos(x + i, 0, z + k))) continue;
                double len = Math.hypot(i, k), score = (y - Upheaval.ground(e.level, x + i, z + k)) / len + (i * dx + k * dz) / len * .8 + RNG.nextDouble() * .3;
                if (score > best) { best = score; bx = i; bz = k; }
            }
            if (best < -1.2) { over = true; return; }
            dx = dx * .7 + bx * .3; dz = dz * .7 + bz * .3; double n = Math.max(.01, Math.hypot(dx, dz)); dx /= n; dz /= n;
            x += bx; z += bz;
        }
        /** The bed is one block deep, so that the lava lies in the slope and does not run off in every direction. */
        private void pour(int px, int pz, int y) {
            if (!e.molten.add(BlockPos.asLong(px, 0, pz)) || !here(e.level, new BlockPos(px, 0, pz))) return;
            int g = Upheaval.ground(e.level, px, pz);
            if (g == Integer.MIN_VALUE || Math.abs(g - y) > 3) return;
            BlockPos q = new BlockPos(px, g, pz);
            e.level.setBlock(q, Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE);
            e.site.rivers.add(q.asLong());
        }
        /** Scorches the banks and takes the plants, so that no forest fire starts from the lava and wanders off. */
        private void burn(BlockPos at) {
            for (int i = -5; i <= 5; i++) for (int k = -5; k <= 5; k++) {
                int px = at.getX() + i, pz = at.getZ() + k;
                if (i * i + k * k > 28 || !here(e.level, new BlockPos(px, 0, pz)) || !e.cleared.add(BlockPos.asLong(px, 0, pz))) continue;
                int g = Upheaval.ground(e.level, px, pz), top = Math.min(g + 40, e.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, px, pz) - 1);
                if (g == Integer.MIN_VALUE) continue;
                for (int y = top; y > g; y--) { BlockPos q = new BlockPos(px, y, pz); BlockState s = e.level.getBlockState(q); if (!s.isAir() && s.getFluidState().isEmpty() && !Upheaval.made(s)) e.level.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS); }
                if (i * i + k * k <= 12 && RNG.nextInt(4) > 0) e.level.setBlock(new BlockPos(px, g, pz), (RNG.nextInt(3) == 0 ? Blocks.BASALT : RNG.nextInt(5) == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    // ---- boulders and ash --------------------------------------------------------------------------------------
    /** Block displays that move by themselves on the player's side: cheap to send, and big enough to see from far away. */
    private static final class Flying { int rise; ServerLevel level; Display.BlockDisplay e; Vec3 from, to; double high; int age, time, radius; Vector3f drift; float grown; boolean puff; }
    private static final List<Flying> FLYING = new ArrayList<>();

    private static Display.BlockDisplay display(ServerLevel l, Vec3 at, BlockState s, float scale, int glow) {
        var e = DEBRIS.get().create(l, EntitySpawnReason.EVENT);
        if (e == null) return null;
        e.setBlockState(s); e.setViewRange(8); e.setPosRotInterpolationDuration(2);
        e.setBrightnessOverride(new net.minecraft.util.Brightness(glow, 15));
        e.setTransformation(shape(new Vector3f(), scale, turn()));
        e.setPos(at); l.addFreshEntity(e);
        return e;
    }
    /** A block that shines through rock. Never saved; whoever asks for it takes it away again. */
    public static Display glint(ServerLevel l, BlockPos at, BlockState s, int rgb) {
        var e = DEBRIS.get().create(l, EntitySpawnReason.EVENT);
        if (e == null) return null;
        e.setBlockState(s); e.setViewRange(2); e.setBrightnessOverride(net.minecraft.util.Brightness.FULL_BRIGHT); e.setGlowColorOverride(rgb); e.setGlowingTag(true);
        e.setTransformation(new Transformation(new Vector3f(.01f), new Quaternionf(), new Vector3f(.98f), new Quaternionf()));
        e.setPos(at.getX(), at.getY(), at.getZ()); l.addFreshEntity(e);
        return e;
    }
    private static Quaternionf turn() { return new Quaternionf().rotationXYZ(RNG.nextFloat() * 6, RNG.nextFloat() * 6, RNG.nextFloat() * 6); }
    /** A cube of this size, turned about its own middle. */
    private static Transformation shape(Vector3f at, float scale, Quaternionf q) {
        return new Transformation(new Vector3f(-.5f, -.5f, -.5f).mul(scale).rotate(q).add(at), q, new Vector3f(scale), new Quaternionf());
    }

    private static final Block[] ASH = {Blocks.CONCRETE_POWDER.gray(), Blocks.CONCRETE_POWDER.black(), Blocks.WOOL.gray(), Blocks.TUFF, Blocks.CONCRETE_POWDER.gray(), Blocks.WOOL.lightGray()};
    /** One billow of the ash column: it rises, swells and drifts downwind. */
    static void cloud(ServerLevel l, Vec3 at, int size, double burst) {
        Flying f = new Flying(); f.level = l; f.puff = true; f.time = PUFF_LIFE;
        double a = RNG.nextDouble() * Math.PI * 2, out = (burst > 0 ? 14 + size * 2 : 5 + size) * (.4 + RNG.nextDouble() * .6);
        Vec3 wind = Wind.direction(l.getGameTime()).scale(18 + size * 3);
        f.drift = new Vector3f((float) (Math.cos(a) * out + wind.x), (float) ((burst > 0 ? .55 : 1) * (45 + size * 7) * (.85 + RNG.nextDouble() * .3)), (float) (Math.sin(a) * out + wind.z));
        f.grown = (float) ((4.5 + size * .8) * (.6 + RNG.nextDouble() * .8));
        f.e = display(l, at.add(RNG.nextGaussian() * 3, 0, RNG.nextGaussian() * 3), ASH[RNG.nextInt(ASH.length)].defaultBlockState(), 2 + size * .3f, 0);
        if (f.e != null) FLYING.add(f);
    }

    /** The cloud of an atom bomb: a ball of fire that rises on a stem of dust and rolls out into a cap. */
    public static void mushroom(ServerLevel l, Vec3 at) {
        for (ServerPlayer p : Disasters.near(l, BlockPos.containing(at), 400)) PacketDistributor.sendToPlayer(p, new Quake((float) (3 * Math.max(0, 1 - p.position().distanceTo(at) / 500)), 60));
        for (int i = 0; i < 34; i++) {   // the stem
            double up = i / 33.0, a = RNG.nextDouble() * Math.PI * 2, out = 2 + 3 * Math.abs(up - .4);
            puff(l, at, new Vector3f((float) (Math.cos(a) * out), (float) (4 + up * 48), (float) (Math.sin(a) * out)), 4, 8.5f, ASH[RNG.nextInt(ASH.length)], 6, 420);
        }
        for (int ring = 0; ring < 3; ring++) for (int i = 0, n = 10 + ring * 7; i < n; i++) {   // the cap, highest in the middle
            double a = Math.PI * 2 * (i + RNG.nextDouble() * .6) / n, out = 5 + ring * 8.5;
            puff(l, at, new Vector3f((float) (Math.cos(a) * out), (float) (62 - ring * ring * 2.6 + RNG.nextDouble() * 4), (float) (Math.sin(a) * out)), 5, 14 - ring * 2, ASH[RNG.nextInt(ASH.length)], 9, 420);
        }
        for (int i = 0; i < 26; i++) {   // skirts of dust that run along the ground
            double a = Math.PI * 2 * i / 26;
            puff(l, at, new Vector3f((float) (Math.cos(a) * 34), 3 + RNG.nextFloat() * 3, (float) (Math.sin(a) * 34)), 3, 6.5f, ASH[RNG.nextInt(ASH.length)], 5, 420);
        }
        for (int i = 0; i < 22; i++) {   // the fire inside
            double a = RNG.nextDouble() * Math.PI * 2, out = RNG.nextDouble() * 13;
            puff(l, at, new Vector3f((float) (Math.cos(a) * out), 14 + RNG.nextFloat() * 32, (float) (Math.sin(a) * out)), 9, 2, RNG.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : Blocks.SHROOMLIGHT, 15, 70);
        }
    }
    private static void puff(ServerLevel l, Vec3 at, Vector3f drift, float from, float grown, Block look, int light, int time) {
        Flying f = new Flying(); f.level = l; f.puff = true; f.time = time; f.rise = time > 100 ? 110 : 0; f.drift = drift; f.grown = grown;
        f.e = display(l, at.add(RNG.nextGaussian() * 2, 0, RNG.nextGaussian() * 2), look.defaultBlockState(), from, light);
        if (f.e != null) FLYING.add(f);
    }

    /** The fountain of fire under the ash: it shoots up, shrinks and is gone in three seconds. */
    static void fire(ServerLevel l, Vec3 at, int size) {
        Flying f = new Flying(); f.level = l; f.puff = true; f.time = 60;
        double a = RNG.nextDouble() * Math.PI * 2, out = RNG.nextDouble() * (3 + size * .7);
        f.drift = new Vector3f((float) (Math.cos(a) * out), (float) ((8 + size * 2.2) * (.5 + RNG.nextDouble() * .7)), (float) (Math.sin(a) * out)); f.grown = .6f;
        f.e = display(l, at.add(RNG.nextGaussian() * 2, 0, RNG.nextGaussian() * 2), (RNG.nextInt(3) == 0 ? Blocks.SHROOMLIGHT : Blocks.MAGMA_BLOCK).defaultBlockState(), 1.5f + size * .22f, 15);
        if (f.e != null) FLYING.add(f);
    }

    /** A boulder: where it will land is known when it is thrown, so it is never aimed at anything built. */
    static void bomb(ServerLevel l, Site s) {
        int flying = 0;
        for (Flying f : FLYING) if (!f.puff) flying++;
        if (flying >= BOMBS) return;
        double a = RNG.nextDouble() * Math.PI * 2, r = 14 + s.size + Math.pow(RNG.nextDouble(), 1.6) * (60 + s.size * 24);
        BlockPos column = s.at.offset((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r));
        if (!here(l, column)) return;
        int y = Upheaval.ground(l, column.getX(), column.getZ());
        int radius = 1 + RNG.nextInt(2 + s.size / 3);
        if (y == Integer.MIN_VALUE || !Upheaval.wild(l, column.atY(y), radius + Upheaval.SAFE)) return;
        Flying f = new Flying(); f.level = l; f.radius = radius; f.from = Vec3.atCenterOf(s.at).add(0, 3, 0); f.to = Vec3.atCenterOf(column.atY(y));
        f.high = 25 + r * .35 + RNG.nextInt(20); f.time = 45 + (int) (r * .3);
        f.e = display(l, f.from, (RNG.nextInt(3) == 0 ? Blocks.BLACKSTONE : Blocks.MAGMA_BLOCK).defaultBlockState(), .8f + radius * .8f, 15);
        if (f.e != null) FLYING.add(f);
    }

    static void fly(ServerLevel l) {
        for (Flying f : List.copyOf(FLYING)) {
            if (f.level != l) continue;
            f.age++;
            if (f.e.isRemoved()) { FLYING.remove(f); continue; }
            if (f.puff) {
                if (f.age == 6) move(f, f.drift, f.grown, f.rise > 0 ? f.rise : f.time > 100 ? f.time - 56 : f.time - 8);   // once every player has seen it small
                else if (f.time > 100 && f.age == f.time - 45) move(f, new Vector3f(f.drift).mul(1.2f), .1f, 45);
                else if (f.age > f.time) { f.e.discard(); FLYING.remove(f); }
                continue;
            }
            double t = f.age / (double) f.time;
            Vec3 p = f.from.lerp(f.to, t).add(0, Math.sin(Math.PI * t) * f.high, 0);
            f.e.setPos(p);
            if (f.age % 3 == 0) puffs(l, f.age % 2 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, p.x, p.y, p.z, 2, .3, .3, .01);
            if (t >= 1) { f.e.discard(); FLYING.remove(f); impact(l, BlockPos.containing(f.to), f.radius); }
        }
    }
    private static void move(Flying f, Vector3f to, float scale, int over) {
        f.e.setTransformationInterpolationDelay(0); f.e.setTransformationInterpolationDuration(over); f.e.setTransformation(shape(to, scale, turn()));
    }

    /** A boulder hits: a crater with a glowing floor, and everything close by is thrown back and burned. */
    static void impact(ServerLevel l, BlockPos at, int radius) {
        if (!here(l, at)) return;
        Vec3 c = Vec3.atCenterOf(at);
        l.sendParticles(radius > 2 ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION, true, true, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
        l.sendParticles(ParticleTypes.LAVA, c.x, c.y + 1, c.z, 6, .5, .5, .5, 0);
        l.playSound(null, at, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 2f + radius, .6f);
        double hurt = radius + 3;
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at).inflate(hurt))) {
            double near = 1 - Math.sqrt(e.distanceToSqr(c)) / (hurt + 2);
            if (near <= 0) continue;
            e.hurtServer(l, l.damageSources().explosion(null, null), (float) (4 + (6 + radius * 3) * near)); e.igniteForSeconds(4);
            Vec3 away = e.position().subtract(c).normalize().scale(near * (.6 + radius * .25)); e.push(away.x, .3 + near * .4, away.z); e.needsSync = true;
        }
        if (!Upheaval.wild(l, at, radius + Upheaval.SAFE)) return;   // somebody has built here since it was thrown
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-radius - 1, -radius - 1, -radius - 1), at.offset(radius + 1, radius + 4, radius + 1))) {
            double d = Math.sqrt(q.distSqr(at)), edge = radius + (RNG.nextDouble() - .5) * .8;
            BlockState s = l.getBlockState(q);
            if (s.isAir() || s.is(Blocks.BEDROCK) || !s.getFluidState().isEmpty() || !Seasons.state(l).wreckBuilds && Upheaval.made(s)) continue;
            if (d <= edge) l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
            else if (d <= edge + 1 && q.getY() <= at.getY() && Disasters.terrain(s)) l.setBlock(q, (RNG.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : RNG.nextBoolean() ? Blocks.BLACKSTONE : Blocks.BASALT).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** Everything ends now: rivers harden, boulders and ash vanish, awake volcanoes go to sleep. */
    static void stop(ServerLevel l) {
        clear(l);
        for (Site s : sites(l)) if (s.active) sleep(l, s);
    }
    static void clear(ServerLevel l) {
        ERUPTIONS.removeIf(e -> e.level == l);
        FLYING.removeIf(f -> { if (f.level == l) f.e.discard(); return f.level == l; });
    }
    /** The server closed: nothing of this world may leak into the next one opened. */
    static void clear() { ERUPTIONS.clear(); FLYING.clear(); }
}
