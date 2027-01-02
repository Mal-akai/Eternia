package eternia.dev;

import eternia.power.Status;
import eternia.vfx.ImpactFrame;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Ketsu's Break Strike as an anime punch (GOD, 21 Dec): Ketsu closes the distance in a blink, the fist lands and the
 * world freezes for a beat (hit-stop: an impact frame, a white flash, shockwave rings and the ground cracking), then
 * the BREAK goes through: heavy damage, the target's guard shattered, and it is blasted away along an air cannon
 * that also hits whatever stands behind it. PROVISIONAL numbers.
 */
public final class KetsuPunch {
    private KetsuPunch() {}
    static final int FREEZE = 5;               // ticks of hit-stop before the break goes through
    static final float DAMAGE = 14f, CANNON = 7f;
    static final double CANNON_LENGTH = 14, CANNON_RADIUS = 2.2;

    record Pending(ServerPlayer p, LivingEntity target, Vec3 dir, Vec3 holdP, Vec3 holdT, long release, Vec3 at) {}
    static final List<Pending> PENDING = new ArrayList<>();
    static boolean registered;

    static void register() {
        if (registered) return;
        registered = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick());
    }

    /**
     * Starts the punch. With a creature in sight Ketsu blinks to it; with none he lunges where you look and punches
     * the air, and the air cannon still goes off (it cracks whatever block it reaches: a tree, a wall, the ground).
     */
    static boolean cast(ServerPlayer p, LivingEntity target) {
        register();
        if (!(p.level() instanceof ServerLevel level)) return false;
        if (target != null && !target.isAlive()) target = null;
        Vec3 start = p.position();
        Vec3 look = p.getLookAngle();
        Vec3 flat = target != null ? target.position().subtract(start).multiply(1, 0, 1) : look.multiply(1, 0, 1);
        Vec3 dir = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        // 1. The blink: Ketsu is suddenly in front of the target (or a few strides forward), leaving a streak of air.
        Vec3 land;
        if (target != null) land = target.position().subtract(dir.scale(target.getBbWidth() / 2 + 0.9));
        else {
            Vec3 eye = p.getEyePosition(), want = eye.add(dir.scale(6));
            var hit = level.clip(new net.minecraft.world.level.ClipContext(eye, want, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            double d = Math.max(0, hit.getLocation().distanceTo(eye) - 1.2);
            land = start.add(dir.scale(d));
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        if (start.distanceTo(land) > 0.6) {
            SpellFx.spawn(level, start.add(0, 1.0, 0), SpellFx.BEAM, 0xffffff, 0.35f, 8, land.subtract(start), (float) start.distanceTo(land), eternia.power.Vfx.Theme.PHYSICAL);
            level.sendParticles(ParticleTypes.CLOUD, start.x, start.y + 0.2, start.z, 12, 0.3, 0.05, 0.3, 0.05);
            p.teleportTo(level, land.x, target != null ? target.getY() : land.y, land.z, java.util.Set.of(), yaw, p.getXRot(), false);
        }
        // 2. Impact: freeze, flash, rings, cracked ground, the screen hit.
        Vec3 at = target != null ? target.getBoundingBox().getCenter() : p.getEyePosition().add(0, -0.4, 0).add(dir.scale(1.3));
        double floor = target != null ? target.getY() : p.getY();
        SpellFx.spawn(level, at, SpellFx.FLASH, 0xffffff, 2.6f, 9, null, 0, eternia.power.Vfx.Theme.PHYSICAL);
        SpellFx.spawn(level, at, SpellFx.SPHERE, 0xf4f0e8, 1.2f, 8, null, 0, eternia.power.Vfx.Theme.PHYSICAL);
        Vec3 ground = new Vec3(at.x, floor + 0.05, at.z);
        SpellFx.spawn(level, ground, SpellFx.RING, 0xffffff, 4f, 10, null, 0, eternia.power.Vfx.Theme.PHYSICAL);
        SpellFx.spawn(level, ground, SpellFx.RING, 0xd8d8d8, 7.5f, 14, null, 0, eternia.power.Vfx.Theme.PHYSICAL);
        crater(level, BlockPos.containing(at.x, floor - 0.5, at.z), 2.5, 40);
        level.playSound(null, BlockPos.containing(at), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 0.5f);
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.4f);
        ImpactFrame.play(p, at, 3, 0xffffff);
        PENDING.add(new Pending(p, target, dir, p.position(), target != null ? target.position() : at, level.getGameTime() + FREEZE, at));
        return true;
    }

    static void tick() {
        if (PENDING.isEmpty()) return;
        var it = PENDING.iterator();
        while (it.hasNext()) {
            var k = it.next();
            if (!(k.p().level() instanceof ServerLevel level) || k.p().isRemoved()) { it.remove(); continue; }
            long now = level.getGameTime();
            if (now < k.release()) {
                // Hit-stop: both hold still in the moment of impact; dust hangs in the air.
                hold(k.p(), k.holdP()); if (k.target() != null && k.target().isAlive()) hold(k.target(), k.holdT());
                continue;
            }
            it.remove();
            release(level, k);
        }
    }

    static void hold(LivingEntity e, Vec3 at) {
        e.setDeltaMovement(Vec3.ZERO);
        if (e.position().distanceToSqr(at) > 0.01) e.teleportTo(at.x, at.y, at.z);
        e.needsSync = true;
    }

    /** 3. The break goes through: damage, guard shattered, the target blasted away along an air cannon. */
    static void release(ServerLevel level, Pending k) {
        ServerPlayer p = k.p();
        LivingEntity t = k.target();
        Vec3 dir = k.dir();
        Vec3 from = t != null ? t.getBoundingBox().getCenter() : k.at();
        float damage = DAMAGE + (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (t != null && t.isAlive()) {
            t.hurtServer(level, p.damageSources().playerAttack(p), damage);
            t.addEffect(new MobEffectInstance(Status.CORRODED, 200, 2), p);   // BREAK: its guard is broken
            t.addEffect(new MobEffectInstance(Status.EXPOSED, 200, 1), p);
            t.setDeltaMovement(dir.x * 3.4, 0.55, dir.z * 3.4);
            t.needsSync = true;
        }
        Vec3 end = from.add(dir.scale(CANNON_LENGTH));
        // The air cannon behind the target.
        SpellFx.spawn(level, from, SpellFx.BEAM, 0xffffff, 1.3f, 12, dir, (float) CANNON_LENGTH, eternia.power.Vfx.Theme.PHYSICAL);
        SpellFx.spawn(level, from, SpellFx.BEAM, 0xd9e6ff, 0.6f, 16, dir, (float) CANNON_LENGTH, eternia.power.Vfx.Theme.PHYSICAL);
        SpellFx.spawn(level, from, SpellFx.FLASH, 0xffffff, 1.6f, 6, null, 0, eternia.power.Vfx.Theme.PHYSICAL);
        SpellFx.spawn(level, new Vec3(from.x, (t != null ? t.getY() : p.getY()) + 0.05, from.z), SpellFx.RING, 0xffffff, 10f, 18, null, 0, eternia.power.Vfx.Theme.PHYSICAL);
        for (int i = 1; i <= 14; i++) {
            Vec3 q = from.add(dir.scale(i));
            level.sendParticles(ParticleTypes.CLOUD, q.x, q.y, q.z, 4, 0.35, 0.35, 0.35, 0.08);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.EXPLOSION, q.x, q.y, q.z, 1, 0.1, 0.1, 0.1, 0);
        }
        var box = new AABB(from, end).inflate(CANNON_RADIUS);
        for (var e : level.getEntitiesOfClass(LivingEntity.class, box, x -> x != p && x != t && x.isAlive() && !(x instanceof ServerPlayer))) {
            Vec3 rel = e.getBoundingBox().getCenter().subtract(from);
            double along = rel.dot(dir);
            if (along < 0 || along > CANNON_LENGTH || rel.subtract(dir.scale(along)).length() > CANNON_RADIUS) continue;
            e.hurtServer(level, p.damageSources().playerAttack(p), CANNON);
            e.setDeltaMovement(dir.x * 2.2, 0.4, dir.z * 2.2);
            e.needsSync = true;
        }
        crater(level, t != null ? t.blockPosition().below() : p.blockPosition().below(), 3.5, 60);
        // Whatever block the cannon reaches cracks (bark of a tree, a wall): shards fly, nothing is destroyed.
        var wall = level.clip(new net.minecraft.world.level.ClipContext(from, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (wall.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            var bp = ((net.minecraft.world.phys.BlockHitResult) wall).getBlockPos();
            var opt = new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(bp));
            Vec3 w = wall.getLocation();
            level.sendParticles(opt, w.x, w.y, w.z, 60, 0.4, 0.4, 0.4, 0.3);
            level.sendParticles(ParticleTypes.EXPLOSION, w.x, w.y, w.z, 2, 0.2, 0.2, 0.2, 0);
            SpellFx.spawn(level, w, SpellFx.FLASH, 0xffffff, 1.4f, 7, null, 0, eternia.power.Vfx.Theme.PHYSICAL);
            level.playSound(null, bp, level.getBlockState(bp).getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.2f, 0.7f);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 0.8f);
        ImpactFrame.play(p, from, 2, 0xffffff);
    }

    /** Ground cracking: shards of the block underfoot thrown up in a ring. Nothing is destroyed. */
    static void crater(ServerLevel level, BlockPos under, double r, int count) {
        var state = level.getBlockState(under);
        if (state.isAir()) return;
        var opt = new BlockParticleOption(ParticleTypes.BLOCK, state);
        for (int i = 0; i < count; i++) {
            double a = level.getRandom().nextDouble() * Math.PI * 2, d = r * Math.sqrt(level.getRandom().nextDouble());
            level.sendParticles(opt, under.getX() + 0.5 + Math.cos(a) * d, under.getY() + 1.05, under.getZ() + 0.5 + Math.sin(a) * d,
                1, 0.05, 0.25, 0.05, 0.25);
        }
    }

    /** Launch-test: punch the air (no target) and run the frozen beat to its end. */
    public static String testAir(ServerPlayer p) {
        if (!cast(p, null)) return "Ketsu air punch: refused";
        var level = (ServerLevel) p.level();
        for (var k : List.copyOf(PENDING)) if (k.p() == p) { PENDING.remove(k); release(level, k); }
        return "Ketsu air punch: went off with no target";
    }

    /** Launch-test: punch a dummy and run the frozen beat to its end. */
    public static String test(ServerPlayer p, LivingEntity dummy) {
        if (!cast(p, dummy)) return "Ketsu punch: no target";
        int frozen = PENDING.size();
        var level = (ServerLevel) p.level();
        for (var k : List.copyOf(PENDING)) if (k.p() == p) { PENDING.remove(k); release(level, k); }
        return "Ketsu punch: started (" + frozen + " held), released; dummy health " + (int) dummy.getHealth();
    }
}
