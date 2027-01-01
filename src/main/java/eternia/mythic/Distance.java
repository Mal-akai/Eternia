package eternia.mythic;

import eternia.text.Voice;
import static eternia.mythic.Mythic.*;

import eternia.progress.Abilities;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Aion's Personal Space, Authority of Space. The sense of distance (its passive) is drawn by {@link MythicClient}. */
final class Distance {
    private Distance() {}
    static final String ID = "mythic_personal_space";

    static final Power POWER = new Power(ID, "Personal Space", "Space", "Spatial Displacement", "Spatial Charge", "Insufficient Space", 0x9fb4ff,
        "Distance is a social construct. The universe is still working out where you belong.", List.of(
        new Skill("mythic_personal_space_personal_space", "Personal Space", "Ready for 10 seconds: when an enemy comes within reach, the space between you expands and throws it back. Strength save. Always on: you know the exact distance to what you look at, and sense hollow walls.",
            Kind.READY, 1, 1, 1, 20, (p, r) -> true),
        new Skill("mythic_personal_space_physics_is_optional", "Physics Is Optional", "Remove the distance to a spot you can see and be there. Crosses gaps, never walls.",
            Kind.CAST, 1, 1, 1, 20, Distance::blink),
        new Skill("mythic_personal_space_get_over_here", "Get Over Here", "Compress the distance to a creature and drag it to you (Strength save; allies come willingly), or bring a dropped item to your hands.",
            Kind.CAST, 2, 2, 1, 60, Distance::pull),
        new Skill("mythic_personal_space_my_own_little_world", "My Own Little World", "Open your pocket dimension: a small storage that is yours alone, and grows with your rank. It cannot hold other containers.",
            Kind.FREE, 0, 0, 1, 10, Pocket::open),
        new Skill("mythic_personal_space_quick_getaway", "Quick Getaway", "Run! A burst of speed that leaves a perfect smoke double behind for your enemies to stare at. A few uses per long rest.",
            Kind.FREE, 0, 0, 1, 100, Distance::getaway),
        new Skill("mythic_personal_space_wrong_neighbourhood", "Wrong Neighbourhood", "Ready for 10 seconds: the next arrow or thrown weapon that would hit you or an ally beside you passes through a spatial opening. It is weakened, and if nothing is left it comes out at another enemy.",
            Kind.READY, 2, 3, 3, 20, (p, r) -> true)), Malfunctions.SPACE);

    // ---- moving about ------------------------------------------------------------------------------------------

    static boolean fits(ServerPlayer p, Vec3 at) {
        var l = p.level();
        var feet = BlockPos.containing(at);
        return eternia.world.Loaded.column(l, feet) && l.getWorldBorder().isWithinBounds(feet) && at.y > l.getMinY() && l.noCollision(p, p.getBoundingBox().move(at.subtract(p.position())))
            && !l.getFluidState(feet).is(net.minecraft.tags.FluidTags.LAVA);
    }

    static void go(ServerPlayer p, Vec3 to) {
        var l = (ServerLevel) p.level();
        Vec3 from = p.position();
        l.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1, from.z, 30, .3, .6, .3, .05);
        p.teleportTo(to.x, to.y, to.z);
        p.resetFallDistance();
        l.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1, to.z, 30, .3, .6, .3, .05);
        l.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, net.minecraft.sounds.SoundSource.PLAYERS, .8f, 1.3f);
    }

    /** Random Displacement: d8 for a compass direction, then the nearest open spot with ground under it. False if walled in. */
    static boolean scatter(ServerPlayer p, double blocks) {
        int first = d(8);
        for (int turn = 0; turn < 8; turn++) {
            double angle = (first + turn) * Math.PI / 4;
            for (double far = blocks; far >= 1; far -= 1) for (int up : new int[]{0, 1, -1, 2, -2, 3, -3, 5, -5}) {
                Vec3 at = Vec3.atBottomCenterOf(BlockPos.containing(p.position().add(Math.sin(angle) * far, up, -Math.cos(angle) * far)));
                if (fits(p, at) && !p.level().noCollision(p, p.getBoundingBox().move(at.subtract(p.position())).move(0, -1, 0))) { go(p, at); return true; }
            }
        }
        return false;
    }

    private static boolean blink(ServerPlayer p, int rank) {
        double range = 6 + 2 * rank;
        if (state(p).getBooleanOr("debt", false)) {
            if (!scatter(p, range)) return false;
            state(p).remove("debt");
            say(p, "Spatial Debt collected: that isn't where you were aiming.");
            return true;
        }
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        var hit = p.level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double open = hit.getLocation().distanceTo(eye);
        for (double t = open; t >= 1; t -= .25) {
            Vec3 at = eye.add(look.scale(t));
            for (double drop : new double[]{0, p.getEyeHeight() / 2, p.getEyeHeight()}) {
                Vec3 feet = at.subtract(0, drop, 0);
                if (feet.distanceTo(p.position()) >= 1 && fits(p, feet)) { go(p, feet); return true; }
            }
        }
        return false;
    }

    // ---- moving others -----------------------------------------------------------------------------------------

    private static boolean pull(ServerPlayer p, int rank) {
        double range = 9 + rank;
        var t = Abilities.aimed(p, range);
        if (t != null && t.getBbWidth() <= 2 && !(t instanceof net.minecraft.world.entity.decoration.ArmorStand)) {
            boolean willing = p.isAlliedTo(t) || t instanceof TamableAnimal pet && pet.isOwnedBy(p);
            if (!willing && t instanceof ServerPlayer other && !p.canHarmPlayer(other)) return false;
            if (!willing && saves(p, t, "Strength")) return true;
            Vec3 way = p.position().subtract(t.position());
            double far = Math.max(0, Math.min(6 + rank, way.length() - 1.5));
            Vec3 v = way.normalize().scale(far * .22);
            t.setDeltaMovement(v.x, v.y + .25, v.z);
            if (t instanceof ServerPlayer other) Abilities.launch(other); else t.needsSync = true;
            warp(p, t.getBoundingBox().getCenter());
            return true;
        }
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        var item = p.level().getEntitiesOfClass(ItemEntity.class, new AABB(eye, eye.add(look.scale(range))).inflate(1.5), i -> {
            Vec3 to = i.position().add(0, .2, 0).subtract(eye);
            double along = to.dot(look);
            return i.isAlive() && along > 0 && along <= range && to.subtract(look.scale(along)).length() < 1 && p.hasLineOfSight(i);
        }).stream().min(Comparator.comparingDouble(i -> i.distanceToSqr(p))).orElse(null);
        if (item == null) return false;
        warp(p, item.position());
        var stack = item.getItem().copy();
        p.getInventory().add(stack);
        if (stack.isEmpty()) item.discard();
        else { item.setItem(stack); item.teleportTo(p.getX(), p.getY(), p.getZ()); }
        return true;
    }

    private static void warp(ServerPlayer p, Vec3 at) {
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.PORTAL, at.x, at.y, at.z, 40, .3, .5, .3, .6);
        sound(p, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), .7f, 1.5f);
    }

    static boolean threatens(ServerPlayer p, LivingEntity e) { return e instanceof Player || e instanceof Enemy || e instanceof Mob m && m.getTarget() == p; }

    static void tick(ServerPlayer p) {
        if (!ready(p, "mythic_personal_space_personal_space") || p.tickCount % 2 != 0) return;
        var close = Abilities.foes(p, 2.6).stream().filter(e -> threatens(p, e)).toList();
        if (close.isEmpty()) return;
        react(p, "mythic_personal_space_personal_space");
        for (var e : close) if (!saves(p, e, "Strength")) Abilities.push(e, p.position(), 1.3 + .15 * rank(p), .35);
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.GUST, p.getX(), p.getY() + 1, p.getZ(), 3, .8, .3, .8, 0);
        sound(p, SoundEvents.WIND_CHARGE_BURST.value(), 1f, .7f);
    }

    /** Uses of Quick Getaway per night: three, plus one per three ability ranks. */
    static int getaways(int rank) { return 3 + Math.max(0, rank - 1) / 3; }

    private static boolean getaway(ServerPlayer p, int rank) {
        int used = state(p).getIntOr("getaways", 0);
        if (used >= getaways(rank)) { Voice.SOUL.say("Too tired to run away again", "**No Quick Getaways left.** A {+long rest} brings them back.").to(p); return false; }
        state(p).putInt("getaways", used + 1);
        save(p);
        var l = (ServerLevel) p.level();
        Vec3 at = p.position();
        for (int i = 0; i < 12; i++) later(p, 1 + i * 5, q -> {
            // Head, body, arms and legs, in smoke.
            l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 1.7, at.z, 4, .12, .12, .12, 0);
            l.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1.1, at.z, 10, .22, .3, .12, 0);
            l.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .4, at.z, 6, .12, .3, .08, 0);
        });
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 3));
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() > 1e-4) { look = look.normalize().scale(1.4); p.setDeltaMovement(look.x, .25, look.z); Abilities.launch(p); }
        Timeline.disengage(p, 60);
        sound(p, SoundEvents.FIRE_EXTINGUISH, .7f, 1.5f);
        return true;
    }

    /** Wrong Neighbourhood. True if the projectile was swallowed whole. */
    static boolean redirect(LivingIncomingDamageEvent e, LivingEntity victim, LivingEntity shooter, Projectile shot) {
        ServerPlayer p = null;
        for (var q : ((ServerLevel) victim.level()).players())
            if (ready(q, "mythic_personal_space_wrong_neighbourhood") && (q == victim || q.distanceTo(victim) <= 5 && (q.isAlliedTo(victim) || victim instanceof TamableAnimal pet && pet.isOwnedBy(q)))) { p = q; break; }
        if (p == null || shooter == p) return false;
        react(p, "mythic_personal_space_wrong_neighbourhood");
        float whole = e.getAmount(), left = Math.max(0, whole - d(10) - 3 - 2 * rank(p));
        sound(p, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.5f, .7f);
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.REVERSE_PORTAL, shot.getX(), shot.getY(), shot.getZ(), 40, .3, .3, .3, .1);
        if (left > 0) { e.setAmount(left); say(p, "The opening swallows most of it."); return false; }
        e.setCanceled(true);
        shot.discard();
        var me = p;
        var target = Abilities.foes(p, 9 + rank(p)).stream().filter(x -> x != victim && (x == shooter || threatens(me, x)))
            .min(Comparator.comparingDouble(x -> x.distanceToSqr(me))).orElse(null);
        if (target == null) { say(p, "Wrong neighbourhood. The shot never comes out."); return true; }
        int roll = d(20);
        boolean hit = roll == 20 || roll != 1 && roll + 5 + rank(p) >= 10 + target.getArmorValue() / 2;
        say(p, "Wrong neighbourhood: it comes out at " + name(target) + " (" + roll + (hit ? ", hit!)" : ", miss)"));
        if (hit) later(p, 2, q -> target.hurtServer((ServerLevel) target.level(), q.damageSources().thrown(q, q), whole));
        return true;
    }
}
