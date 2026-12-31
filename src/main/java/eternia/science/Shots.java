package eternia.science;

import eternia.artisans.Ambient;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Bullets and cannonballs in flight. They fall at 9.81 m/s² and lose speed to the air, and hit with what energy is left. */
final class Shots {
    private Shots() {}
    /** 9.81 m/s² in blocks per tick per tick. */
    static final double FALL = 9.81 / 400;

    static final class Shot {
        final Entity by; final double muzzle, damage, drag, splash;
        Vec3 at, v; int mana, age;
        /** Bodies it can still go through, those it already hit, its trail, and what is left lying where it lands. */
        int through; final java.util.Set<LivingEntity> struck = new java.util.HashSet<>(); ParticleOptions spark = ParticleTypes.CRIT; net.minecraft.world.item.Item drop;
        /** @param drag share of its speed lost per block flown; @param mana what an iron shot carries, already taken from the land */
        Shot(Entity by, Vec3 at, Vec3 v, double damage, double drag, double splash, int mana) {
            this.by = by; this.at = at; this.v = v; this.muzzle = v.length(); this.damage = damage; this.drag = drag; this.splash = splash; this.mana = mana;
        }
        /** Damage goes with energy, so with the square of the speed. The Mana comes on top. */
        double hit() { double s = v.length() / muzzle; return damage * s * s + mana / Wards.MANA; }
    }
    private static final Map<ServerLevel, List<Shot>> FLYING = new WeakHashMap<>();

    static void fire(ServerLevel l, Shot s) { FLYING.computeIfAbsent(l, k -> new ArrayList<>()).add(s); }
    static void tick(ServerLevel l) {
        var all = FLYING.get(l);
        if (all == null || all.isEmpty()) return;
        for (Iterator<Shot> i = new ArrayList<>(all).iterator(); i.hasNext(); ) { var s = i.next(); if (!fly(l, s)) all.remove(s); }
    }

    /** Mana an iron shot soaks up as it is fired: only where the land is rich. */
    static int soak(ServerLevel l, BlockPos at, int most) { return Ambient.land(l, at) >= Ambient.landCap() / 2 ? Ambient.takeLand(l, at, most) : 0; }

    /** One tick of flight. False when it is over. */
    static boolean fly(ServerLevel l, Shot s) {
        var to = s.at.add(s.v);
        if (++s.age > 200 || !eternia.world.Loaded.at(l, BlockPos.containing(to)) || to.y < l.getMinY()) { rest(l, s); return false; }
        var wall = l.clip(new ClipContext(s.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        LivingEntity hit = null;
        double near = Double.MAX_VALUE;
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(s.at, to).inflate(1), e -> e != s.by && !s.struck.contains(e) && e.isAlive() && !e.isSpectator())) {
            var box = e.getBoundingBox().inflate(.1 + s.splash / 10);
            var p = box.contains(s.at) ? java.util.Optional.of(s.at) : box.clip(s.at, to);
            if (p.isPresent() && p.get().distanceToSqr(s.at) < near) { near = p.get().distanceToSqr(s.at); hit = e; to = p.get(); }
        }
        double far = to.distanceTo(s.at);
        for (double d = 1; d < far; d += s.splash > 0 ? .5 : 2) { var q = s.at.lerp(to, d / far); l.sendParticles(s.splash > 0 ? (ParticleOptions) ParticleTypes.LARGE_SMOKE : s.spark, q.x, q.y, q.z, 1, 0, 0, 0, 0); }
        if (hit != null) hurt(l, s, hit, s.hit());
        if (hit != null && s.through > 0) {   // a third of its energy stays behind, and all of its Mana
            s.through--;
            s.struck.add(hit);
            s.at = to;
            rest(l, s);
            s.v = s.v.scale(Math.sqrt(.7));
            return true;
        }
        if (hit != null || wall.getType() != HitResult.Type.MISS) {
            if (s.splash > 0) {
                var c = to;
                for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(s.splash), e -> e.isAlive() && !e.isSpectator()))
                    if (e != hit && e.position().add(0, e.getBbHeight() / 2, 0).distanceTo(c) <= s.splash) hurt(l, s, e, s.hit() / 2);
                l.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                l.playSound(null, BlockPos.containing(c), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 2, .5f);
            } else l.sendParticles(ParticleTypes.SMOKE, to.x, to.y, to.z, 3, .05, .05, .05, .01);
            s.at = to;
            rest(l, s);
            if (hit == null && s.drop != null) land(l, s, wall.getDirection().getUnitVec3());
            return false;
        }
        s.at = to;
        s.v = s.v.scale(Math.exp(-s.drag * far)).add(0, -FALL, 0);
        return true;
    }
    /** The same blow with words of its own for whoever dies of it. */
    static net.minecraft.world.damagesource.DamageSource named(net.minecraft.world.damagesource.DamageSource s, String key) {
        return new net.minecraft.world.damagesource.DamageSource(s.typeHolder(), s.getDirectEntity(), s.getEntity()) {
            @Override public net.minecraft.network.chat.Component getLocalizedDeathMessage(LivingEntity victim) {
                var by = getEntity() == null ? getDirectEntity() : getEntity();
                return by == null ? super.getLocalizedDeathMessage(victim) : net.minecraft.network.chat.Component.translatable(key, victim.getDisplayName(), by.getDisplayName());
            }
        };
    }
    private static void hurt(ServerLevel l, Shot s, LivingEntity e, double damage) {
        if (s.by instanceof Player p && e instanceof Player other && !p.canHarmPlayer(other)) return;
        e.hurtServer(l, s.by == null ? l.damageSources().generic() : named(l.damageSources().thrown(s.by, s.by), "death.attack.arrow"), (float) (e instanceof Player ? eternia.power.Scaling.shot(damage, e.getMaxHealth()) : damage));
    }
    private static void rest(ServerLevel l, Shot s) { if (s.mana > 0) Ambient.giveLand(l, BlockPos.containing(s.at), s.mana); s.mana = 0; }

    /** Iron does not vanish. A shot that hits a wall can be dug out and used again. */
    private static void land(ServerLevel l, Shot s, Vec3 off) {
        var q = s.at.add(off.scale(.2));
        var e = new net.minecraft.world.entity.item.ItemEntity(l, q.x, q.y, q.z, new net.minecraft.world.item.ItemStack(s.drop), 0, .1, 0);
        if (s.by != null) e.getPersistentData().putString("eterniaSlug", s.by.getStringUUID());
        l.addFreshEntity(e);
    }
    static void found(net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Post e) {
        if (e.getPlayer() instanceof net.minecraft.server.level.ServerPlayer p && !eternia.dev.Mock.is(p) && e.getItemEntity().getPersistentData().getStringOr("eterniaSlug", "").equals(p.getStringUUID())) Research.quest(p, "w4");
    }

    /** A gunshot can be heard: monsters nearby with nothing better to do come and look. */
    static void bang(ServerLevel l, Vec3 at, Entity by, double reach) {
        if (!(by instanceof Player p) || p.isCreative()) return;
        for (var m : l.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new AABB(at, at).inflate(reach))) if (m.getTarget() == null) m.getNavigation().moveTo(at.x, at.y, at.z, 1);
    }
}
