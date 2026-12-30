package eternia.unique;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Local Forecast: weather is moved, never made. The sky here can only be traded for the sky somewhere else, and a
 * storm spent on a disaster is gone from both. It takes no sides, and stops at any roof.
 */
final class Forecast {
    private Forecast() {}
    static final String ID = "power_local_forecast";
    enum Weather { CLEAR("clear skies"), RAIN("rain"), STORM("a thunderstorm"); final String text; Weather(String t) { text = t; } }

    /** What the sky is doing over the horizon, until when. Without one, it follows from the time. */
    private record Far(Weather weather, long until) {}
    private static final Map<ServerLevel, Far> FAR = new HashMap<>();
    static final long SPELL = 12000;
    static Weather here(ServerLevel l) { var w = l.getWeatherData(); return !w.isRaining() ? Weather.CLEAR : w.isThundering() ? Weather.STORM : Weather.RAIN; }
    static Weather elsewhere(ServerLevel l) {
        var f = FAR.get(l);
        if (f != null && f.until > Uniques.now(l)) return f.weather;
        long h = (l.getGameTime() / SPELL + 1) * 0x9E3779B97F4A7C15L ^ l.getSeed();
        h ^= h >>> 29;
        return switch ((int) Math.floorMod(h, 20)) { case 0, 1, 2, 3, 4, 5, 6, 7 -> Weather.CLEAR; case 8, 9, 10, 11, 12, 13, 14 -> Weather.RAIN; default -> Weather.STORM; };
    }
    static void set(ServerLevel l, Weather w, int ticks) {
        l.getServer().setWeatherParameters(w == Weather.CLEAR ? ticks : 0, w == Weather.CLEAR ? 0 : ticks, w != Weather.CLEAR, w == Weather.STORM);
    }
    static void far(ServerLevel l, Weather w, long ticks) { FAR.put(l, new Far(w, Uniques.now(l) + ticks)); }

    /** Something going on in the sky. */
    private enum Kind { EYE, SNOW, FRONT }
    private static final class Going {
        final Kind kind; final ServerPlayer by; final ServerLevel level; final long until; final double power; final Vec3 from, way;
        final Set<UUID> hit = new HashSet<>(); double gone;
        Going(Kind kind, ServerPlayer by, long until, double power, Vec3 way) { this.kind = kind; this.by = by; this.level = by.level(); this.until = until; this.power = power; this.from = by.position(); this.way = way; }
    }
    private static final List<Going> GOING = new ArrayList<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.WIND, (p, power) -> change(p)));
        out.put(ID + "_2", new Uniques.Skill(Theme.LIGHTNING, (p, power) -> direct(p)));
        out.put(ID + "_3", new Uniques.Skill(Theme.WIND, (p, power) -> start(p, Kind.EYE, 10, power)));
        out.put(ID + "_4", new Uniques.Skill(Theme.ICE, (p, power) -> start(p, Kind.SNOW, 12, power)));
        out.put(ID + "_5", new Uniques.Skill(Theme.LIGHTNING, Forecast::actOfGod));
        out.put(ID + "_form1_1", new Uniques.Skill(Theme.WIND, (p,power) -> weatherBlessing(p,true)));
        out.put(ID + "_form1_2", new Uniques.Skill(Theme.WATER, (p,power) -> weatherBlessing(p,false)));
    }

    /** Whether the open sky is above a block; the launch test decides for itself, since light settles a few ticks late. */
    static java.util.function.BiPredicate<Level, BlockPos> outside = Level::canSeeSky;
    static boolean open(Level l, BlockPos q) { return outside.test(l, q); }
    static boolean open(LivingEntity e) { return open(e.level(), BlockPos.containing(e.getEyePosition())); }
    /** Refuses where the sky can't be reached, or has nothing in it. */
    private static boolean sky(ServerPlayer p, boolean storm) {
        if (p.level().dimension() != Level.OVERWORLD) return Uniques.refuse(p, "This place has no weather");
        if (!open(p)) return Uniques.refuse(p, "There is a roof between you and the sky");
        var now = here(p.level());
        if (storm && now != Weather.STORM) return Uniques.refuse(p, "This needs a thunderstorm overhead" + (elsewhere(p.level()) == Weather.STORM ? ". There is one elsewhere" : ""));
        if (now == Weather.CLEAR) return Uniques.refuse(p, "The sky above you is empty");
        return true;
    }

    private static boolean weatherBlessing(ServerPlayer p, boolean wind) {
        if (!sky(p,false)) return false;
        double radius=wind?14:18;
        int ticks=wind?200:240;
        for (var e:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius), e->e.isAlive()&&!e.isSpectator()&&open(e))) {
            if (e.distanceToSqr(p)>radius*radius) continue;
            if(wind) { Uniques.effect(e,MobEffects.SPEED,ticks,1); Uniques.effect(e,MobEffects.SLOW_FALLING,ticks,0); }
            else { e.clearFire(); Uniques.effect(e,MobEffects.FIRE_RESISTANCE,ticks,0); }
        }
        Uniques.say(p,wind?"Tailwind: everyone under this sky rides it.":"Borrowed Downpour: everyone under this sky is drenched.");
        return true;
    }
    private static boolean change(ServerPlayer p) {
        var l = p.level();
        if (l.dimension() != Level.OVERWORLD) return Uniques.refuse(p, "This place has no weather");
        if (!open(p)) return Uniques.refuse(p, "There is a roof between you and the sky");
        var here = here(l); var there = elsewhere(l);
        if (here == there) return Uniques.refuse(p, "It is the same everywhere today: " + here.text);
        set(l, there, 6000); far(l, here, SPELL);
        for (var o : l.players()) Uniques.say(o, "The sky trades " + here.text + " for " + there.text);
        return true;
    }

    private static boolean direct(ServerPlayer p) {
        if (!sky(p, false)) return false;
        var l = p.level();
        Vec3 eye = p.getEyePosition();
        var hit = l.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(40)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        var seen = eternia.progress.Abilities.aimed(p, 40);
        Vec3 at = seen != null ? seen.position() : hit.getLocation();
        if (seen == null && hit.getType() != HitResult.Type.BLOCK) return Uniques.refuse(p, "Look at a place within forty blocks");
        if (!open(l, BlockPos.containing(at).above())) return Uniques.refuse(p, "That place has a roof");
        boolean storm = here(l) == Weather.STORM, snow = l.precipitationAt(BlockPos.containing(at)) == Biome.Precipitation.SNOW;
        if (storm) bolt(l, at);
        else l.sendParticles(snow ? ParticleTypes.ITEM_SNOWBALL : ParticleTypes.FALLING_WATER, at.x, at.y + 4, at.z, 150, 1.5, 2, 1.5, 0.2);
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(3), e -> e != p && e.isAlive() && !e.isSpectator() && open(e))) {
            blow(p, e, storm ? 14 : snow ? 9 : 6, storm ? Element.LIGHTNING : snow ? Element.ICE : Element.WATER);
            if (!storm) Uniques.effect(e, MobEffects.SLOWNESS, 80, 2);
            if (!storm && !snow) e.clearFire();
        }
        return true;
    }
    private static void blow(ServerPlayer by, LivingEntity e, double amount, Element el) {
        var s = by.level().damageSources().indirectMagic(by, by);
        Hit.of(s).element(el);
        e.damageCooldownTime = 0;
        e.hurtServer(by.level(), s, eternia.progress.Might.later(by, e, (float) amount));
    }
    /** The flash and the sound; what it hurts is decided by the skill, and it never burns a building. */
    private static void bolt(ServerLevel l, Vec3 at) {
        var b = EntityTypes.LIGHTNING_BOLT.create(l, EntitySpawnReason.COMMAND);
        b.setVisualOnly(true); b.snapTo(at);
        l.addFreshEntity(b);
    }

    private static boolean start(ServerPlayer p, Kind kind, double seconds, double power) {
        if (!sky(p, false)) return false;
        GOING.removeIf(g -> g.by == p && g.kind == kind);
        GOING.add(new Going(kind, p, Uniques.now(p.level()) + Uniques.ticks(seconds, power), power, Vec3.ZERO));
        if (kind == Kind.SNOW) freeze(p);
        return true;
    }
    /** Water under the open sky freezes over. This ice melts by itself. */
    private static void freeze(ServerPlayer p) {
        var l = p.level(); var c = p.blockPosition(); int r = 12;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (x * x + z * z > r * r) continue;
            var q = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, c.offset(x, 0, z)).below();
            if (Math.abs(q.getY() - c.getY()) > 12 || !l.getBlockState(q).is(Blocks.WATER) || !l.getFluidState(q).isSource() || !l.getEntitiesOfClass(LivingEntity.class, new AABB(q)).isEmpty()) continue;
            l.setBlockAndUpdate(q, Blocks.FROSTED_ICE.defaultBlockState());
            l.scheduleTick(q, Blocks.FROSTED_ICE, 200 + l.getRandom().nextInt(120));
        }
    }
    private static boolean actOfGod(ServerPlayer p, double power) {
        if (!sky(p, true)) return false;
        var l = p.level();
        GOING.add(new Going(Kind.FRONT, p, Uniques.now(l) + 200, power, Vec3.directionFromRotation(0, p.getYRot())));
        set(l, Weather.CLEAR, 12000); far(l, Weather.CLEAR, 2 * SPELL);   // the whole storm goes into this, and leaves nothing
        for (var o : l.players()) if (o.distanceToSqr(p) < 100 * 100) Uniques.say(o, "The whole storm comes down at once");
        return true;
    }

    static void tick() {
        for (var g : List.copyOf(GOING)) {
            boolean over = !g.by.isAlive() || g.by.isRemoved() || g.by.level() != g.level || Uniques.now(g.level) >= g.until;
            if (over) { GOING.remove(g); continue; }
            switch (g.kind) {
                case EYE -> { if (g.by.tickCount % 5 == 0) eye(g); }
                case SNOW -> { if (g.by.tickCount % 10 == 0) snow(g); }
                case FRONT -> { if (g.by.tickCount % 4 == 0) front(g); }
            }
        }
    }
    static void eye(ServerPlayer p) { for (var g : List.copyOf(GOING)) if (g.by == p && g.kind == Kind.EYE) eye(g); }
    /** Calm within five blocks; past that, everyone under the sky is thrown outward. */
    private static void eye(Going g) {
        var p = g.by; var l = g.level;
        for (int i = 0; i < 20; i++) { double a = (i + g.by.tickCount * 0.1) * Math.PI / 10; l.sendParticles(ParticleTypes.CLOUD, p.getX() + Math.cos(a) * 6, p.getY() + 0.5 + i % 4, p.getZ() + Math.sin(a) * 6, 0, -Math.sin(a), 0.1, Math.cos(a), 0.6); }
        for (var e : l.getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(14), e -> e != p && (e instanceof LivingEntity || e instanceof Projectile))) {
            var d = e.position().subtract(p.position()).multiply(1, 0, 1);
            if (d.length() < 5 || d.length() > 14 || e.isSpectator() || !open(l, e.blockPosition())) continue;
            d = d.normalize().scale(0.7 * Math.min(1.5, g.power));
            e.setDeltaMovement(e.getDeltaMovement().multiply(0.4, 1, 0.4).add(d.x, e.onGround() ? 0.25 : 0, d.z));
            if (e instanceof LivingEntity who) Weight.moved(who); else e.needsSync = true;
        }
    }
    static void snow(ServerPlayer p) { for (var g : List.copyOf(GOING)) if (g.by == p && g.kind == Kind.SNOW) snow(g); }
    private static void snow(Going g) {
        var l = g.level;
        l.sendParticles(ParticleTypes.SNOWFLAKE, g.from.x, g.from.y + 4, g.from.z, 80, 8, 3, 8, 0.05);
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(g.from, g.from).inflate(16), e -> e != g.by && e.isAlive() && open(e))) {
            Uniques.effect(e, MobEffects.SLOWNESS, 30, 2);
            e.setTicksFrozen(Math.min(200, e.getTicksFrozen() + 40));
        }
    }
    static void front(ServerPlayer p) { for (var g : List.copyOf(GOING)) if (g.by == p && g.kind == Kind.FRONT) front(g); }
    /** A wall of lightning and wind that crosses fifty blocks, the way you were facing. */
    private static void front(Going g) {
        var l = g.level;
        g.gone += 1.5;
        Vec3 at = g.from.add(g.way.scale(g.gone)), across = new Vec3(-g.way.z, 0, g.way.x);
        if (g.gone > 50) { GOING.remove(g); return; }
        var r = l.getRandom();
        Vec3 q = at.add(across.scale((r.nextDouble() - 0.5) * 18));
        bolt(l, new Vec3(q.x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(q.x), (int) Math.floor(q.z)), q.z));
        for (int i = -9; i <= 9; i += 3) l.sendParticles(ParticleTypes.CLOUD, at.x + across.x * i, at.y + 2, at.z + across.z * i, 6, 1, 2, 1, 0.2);
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(11), e -> e != g.by && e.isAlive() && !e.isSpectator() && open(e) && !g.hit.contains(e.getUUID()))) {
            var d = e.position().subtract(at);
            if (Math.abs(d.dot(g.way)) > 2 || Math.abs(d.dot(across)) > 9) continue;
            g.hit.add(e.getUUID());
            bolt(l, e.position());
            blow(g.by, e, 18 * g.power, Element.LIGHTNING);
            e.setDeltaMovement(g.way.x * 1.3, 0.8, g.way.z * 1.3); Weight.moved(e);
        }
    }

    /** Lightning and frost from the sky never hurt someone who moves it. */
    static void incoming(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().getEntity() == null && (e.getSource().is(DamageTypeTags.IS_LIGHTNING) || e.getSource().is(DamageTypes.FREEZE)) && Uniques.holds(p, ID)) e.setCanceled(true);
    }
    static void tick(ServerPlayer p) {
        if (p.tickCount % 20 != 0 || !p.isShiftKeyDown() || !Uniques.holds(p, ID) || p.level().dimension() != Level.OVERWORLD) return;
        Uniques.say(p, "Here: " + here(p.level()).text + ". Elsewhere: " + elsewhere(p.level()).text);
    }
    static void leave(ServerPlayer p) { GOING.removeIf(g -> g.by == p); }
    /** Launch test only. */
    static void forgetAll() { GOING.clear(); FAR.clear(); }
}
