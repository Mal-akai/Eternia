package eternia.science;

import eternia.text.Voice;
import eternia.artisans.Ambient;
import eternia.artisans.PlayerPoints;
import java.util.ArrayList;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/**
 * What a Neutrino Bomb leaves behind. The first molecules it tears apart shake the Mana round them, and that tears the
 * next: the break runs outward through the land's own Mana until it is too thin, 128 blocks out. All the Mana it ran
 * through is gone. Land without any is a hole that Mana runs into, out of iron and out of people, so nothing can be cast
 * there, and it only fills again from its edge. The land itself only comes apart in the middle ({@link Neutrino}).
 */
public final class Voids extends SavedData {
    /** How far it goes, blocks a tick, how long it stays whole, and how many ticks each block of its edge takes to close. */
    static final double RANGE = 128, SPEED = 1.6;
    /** As final as falling out of the world, but it says what happened. */
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> WAVE = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("eternia", "neutrino"));
    /** From how far it can be seen, heard and felt. */
    static final double SEEN = 400;
    static final long WHOLE = 24000, CLOSES = 1125;
    /** Ticks for a point of the land's Mana to come back, as {@link Ambient} counts it. */
    private static final int POINT = 200;

    static final class Hole {
        final int x, z; final long born;
        /** Whoever the front has met, so nobody is hit twice. */
        final Set<UUID> met = new HashSet<>();
        Hole(int x, int z, long born) { this.x = x; this.z = z; this.born = born; }
        double far(double px, double pz) { return Math.hypot(px - x - .5, pz - z - .5); }
        /** When the front reached this far out, and when the edge comes back past it. */
        long reached(double d) { return born + (long) (d / SPEED); }
        long closed(double d) { return born + WHOLE + (long) ((RANGE - d) * CLOSES); }
        boolean over(double d, long now) { return d < RANGE && now >= reached(d) && now < closed(d); }
        double front(long now) { return Math.min(RANGE, (now - born) * SPEED); }
    }

    private static final SavedDataType<Voids> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "mana_voids"), Voids::new, CompoundTag.CODEC.xmap(Voids::new, Voids::write), null);
    final List<Hole> holes = new ArrayList<>();
    Voids() {}
    private Voids(CompoundTag t) {
        for (var e : t.getListOrEmpty("holes")) if (e instanceof CompoundTag c) {
            holes.add(new Hole(c.getIntOr("x", 0), c.getIntOr("z", 0), c.getLongOr("born", 0L)));
        }
    }
    private CompoundTag write() {
        var t = new CompoundTag(); var all = new ListTag();
        for (var h : holes) { var c = new CompoundTag(); c.putInt("x", h.x); c.putInt("z", h.z); c.putLong("born", h.born); all.add(c); }
        t.put("holes", all);
        return t;
    }
    static Voids of(ServerLevel l) { return l.getDataStorage().computeIfAbsent(TYPE); }
    private static long now(ServerLevel l) { return l.getServer().overworld().getGameTime(); }

    /** It runs out from here, this many ticks from now. */
    static Hole open(ServerLevel l, BlockPos at, int wait) {
        var h = new Hole(at.getX(), at.getZ(), now(l) + wait);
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
    static float harm(double share, double d) { return share < .05 || d >= RANGE ? 0 : (float) (Neutrino.HARM * share * (1 - d * d / (RANGE * RANGE))); }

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

    static void step(ServerLevel l) {
        var v = of(l);
        if (v.holes.isEmpty()) return;
        long now = now(l);
        if (v.holes.removeIf(h -> now > h.closed(0) + (long) Ambient.landCap() * POINT)) v.setDirty();
        for (var h : v.holes) {
            if (now == h.born) burst(l, h);
            if (now >= h.born && now <= h.reached(RANGE) + 1) front(l, h, now);
        }
    }
    /** The moment it goes off, for everyone who can see it. */
    private static void burst(ServerLevel l, Hole h) {
        for (var p : l.players()) {
            double d = h.far(p.getX(), p.getZ());
            if (d > SEEN) continue;
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new eternia.vfx.ImpactFrame(3, 0xdff4ff));
            eternia.world.Disasters.shake(p, d < RANGE ? 3 : 1.6f, 90);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.WEATHER, 4, .5f);
            p.level().playSound(null, p.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 4, .5f);
        }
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
        for (var p : l.players()) {
            double d = h.far(p.getX(), p.getZ()), gap = d - to;
            if (d < 1 || d > RANGE + 40 || gap > 100 || gap < -20) continue;
            if (gap > 0 && gap <= 40 && gap > 40 - SPEED) p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.WEATHER, 3, .5f);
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
        if (eternia.city.Capital.zone(l, x.blockPosition())) { if (p != null) Voice.CITY.say("The wards hold!", "{+The wave broke against the city.} You are safe in here.").to(p); return; }
        if (p != null) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new eternia.vfx.ImpactFrame(3, 0xdff4ff));
            eternia.world.Disasters.shake(p, 3, 60);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.WEATHER, 4, .5f);
            if (!p.isCreative()) PlayerPoints.drain(p, 1);
        }
        if (p != null && p.isCreative()) return;
        float harm = harm(share(l, x.blockPosition(), h), d);
        if (harm < 1) { if (p != null) Voice.SOUL.say("It went straight through you", "{+There was hardly any Mana here} for the wave to break.").to(p); return; }
        x.damageCooldownTime = 0;
        x.hurtServer(l, l.damageSources().source(WAVE), harm);   // armour and wards are made of molecules too
        l.sendParticles(ParticleTypes.WHITE_ASH, x.getX(), x.getY() + x.getBbHeight() / 2, x.getZ(), 60, x.getBbWidth() / 2, x.getBbHeight() / 2, x.getBbWidth() / 2, .02);
    }
}
