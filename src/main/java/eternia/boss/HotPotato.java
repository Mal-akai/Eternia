package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A potato that spent too long in the fire. What no other beast does: it plays a game with you, and the ball is a bomb. Who
 * has it when the fuse is out gets it all. A blow hands it back; so does his. PROVISIONAL BALANCE.
 */
public final class HotPotato extends Boss {
    static final Move TOSS = new Move("toss", 30), SLAP = new Move("slap", 22), DOUBLE = new Move("double", 30), CURL = new Move("curl", 16), ROLL = new Move("roll", 40), ROOTS = new Move("roots", 38);
    private static final List<Move> MOVES = List.of(TOSS, SLAP, DOUBLE, CURL, ROLL, ROOTS);
    /** Ticks on the fuse, what whoever gets it has at least, and the share of his full health that it costs him. */
    static final int FUSE = 200, FAIR = 50; static final double COSTS = .07; static final double CRUST = .7;
    /** State: 0 he holds it, 1 he does not. {@code holder} is a player who has it; {@code fuse} is 0 while nothing burns. */
    private UUID holder; private int fuse, grows; private Vec3 heading = Vec3.ZERO; private final Set<UUID> hitBy = new HashSet<>();

    public HotPotato(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.6; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("has_" + Math.min(1, state()), ticks); }
    @Override protected double pace() { return .23; }
    @Override protected int rest() { return holder != null ? 8 : 16; }
    @Override protected void restart(ServerLevel w) { holder = null; fuse = 0; state(0); }
    LivingEntity holder(ServerLevel w) { return holder != null && w.getEntity(holder) instanceof LivingEntity e && e.isAlive() ? e : null; }
    int fuse() { return fuse; }

    /** Somebody has it now. */
    void give(ServerLevel w, LivingEntity to) {
        holder = to.getUUID(); state(1); fuse = Math.max(FAIR, fuse == 0 ? FUSE : fuse); w.playSound(null, to.blockPosition(), SoundEvents.TNT_PRIMED, getSoundSource(), 3, 1.2f);
        if (to instanceof ServerPlayer p) DeepGear.tell(p, "You have the hot potato! Hit him to give it back!");
    }
    private void back(ServerLevel w) { holder = null; state(0); fuse = Math.max(FAIR, fuse); playSound(SoundEvents.TNT_PRIMED, 3, .7f); playSound(SoundEvents.SLIME_ATTACK, 2, .6f); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (holder != null && source.getEntity() != null && source.getEntity().getUUID().equals(holder) && damageCooldownTime <= 10) { back(w); return amount; }
        return stunned() || state() == 0 && fuse > 0 ? amount : (float) (amount * CRUST);
    }
    /** His blow lands on somebody while he has it: now they have it. */
    private boolean slaps(ServerLevel w, LivingEntity e, double times, double push) { boolean hit = hit(w, e, times, push); if (hit && state() == 0 && fuse > 0) give(w, e); return hit; }

    @Override protected void always(ServerLevel w) {
        LivingEntity has = holder(w); if (holder != null && has == null) { holder = null; fuse = 0; grows = tickCount + 100; }
        if (state() == 1 && holder == null && fuse == 0 && tickCount > grows && !stunned()) { state(0); playSound(SoundEvents.LAVA_POP, 3, .6f); }
        if (fuse > 0 && getTarget() != null) {
            fuse--; Vec3 at = has != null ? has.position().add(0, has.getBbHeight() + .7, 0) : position().add(look().scale(1)).add(0, 1.4, 0); w.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 3, .18, .18, .18, .01); w.sendParticles(ParticleTypes.SMOKE, at.x, at.y + .2, at.z, 2, .1, .1, .1, .01);
            int beat = fuse > 100 ? 20 : fuse > 40 ? 10 : 4; if (fuse % beat == 0) w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.NOTE_BLOCK_HAT.value(), getSoundSource(), 3, fuse > 40 ? 1 : 1.6f);
            if (fuse == 0) bang(w, has, at);
        }
        boolean on = getTarget() != null && !stunned() && fuse > 0;
        gauge(!on ? null : has != null ? (has instanceof ServerPlayer p ? p.getGameProfile().name() : "Somebody") + " has the hot potato! Hit him with it!" : "He has the hot potato. Don't let him hit you!", fuse / (double) FUSE, has != null ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.GREEN);
    }
    private void bang(ServerLevel w, LivingEntity has, Vec3 at) {
        w.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 2, .6, .4, .6, 0); w.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 60, 1.6, .6, 1.6, 0); SpellFx.spawn(w, at, SpellFx.FLASH, 0xffa030, 5, 14, null, 0, Vfx.Theme.FIRE); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 4, .6f); shake(w, 3, 0xffb060);
        holder = null; state(1); grows = tickCount + 130;
        if (has == null) { later(1, () -> { setHealth((float) Math.max(1, getHealth() - getMaxHealth() * COSTS)); stun(110); }); return; }
        for (LivingEntity e : foes(w, 48)) if (e == has || e.distanceTo(has) < 4) { if (e == has) e.damageCooldownTime = 0; if (crush(w, e, e == has ? 3 : 1.5, 1)) e.igniteForSeconds(4); }
    }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); boolean throwing = state() == 0 && fuse == 0;
        if (throwing && dist < 18 && roll < 75) return TOSS;
        if (up > 3) return ROOTS;
        if (dist > 5) return roll < 55 && dist < 18 ? CURL : dist < 14 ? ROOTS : null;
        return roll < 45 ? SLAP : roll < 75 ? DOUBLE : roll < 88 ? ROOTS : CURL;
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == CURL) { hitBy.clear(); heading = look(); begin(ROLL); } }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != ROLL) halt();
        if (m == TOSS) {
            if (t != null && k < 18) face(t.position(), 14);
            if (k == 19 && t != null && state() == 0) {
                state(1); fuse = 0; grows = tickCount + 120; playSound(SoundEvents.SNOWBALL_THROW, 3, .4f); Vec3 from = position().add(0, 3, 0), at = new Vec3(t.getX(), floor(w, t.position()), t.getZ()).add(t.getKnownMovement().multiply(8, 0, 8)); Vec3 to = new Vec3(at.x, floor(w, at), at.z); mark(w, to, 2.4, 18);
                for (int i = 0; i < 18; i++) { double u = i / 18.; later(i + 1, () -> { Vec3 q = from.lerp(to, u).add(0, Math.sin(u * Math.PI) * 3, 0); w.sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 10, .2, .2, .2, .01); w.sendParticles(ParticleTypes.LAVA, q.x, q.y, q.z, 1, 0, 0, 0, 0); }); }
                later(19, () -> { LivingEntity got = null; for (LivingEntity e : foes(w, 30)) if (e.getBoundingBox().distanceToSqr(to) < 2.4 * 2.4 && (got == null || e.distanceToSqr(to) < got.distanceToSqr(to))) got = e; if (got != null && harm(w, got, .5, Element.FIRE)) { give(w, got); return; } w.sendParticles(ParticleTypes.EXPLOSION, to.x, to.y + .5, to.z, 3, .5, .2, .5, 0); ring(to, .4, 6, .7, ParticleTypes.FLAME); w.playSound(null, net.minecraft.core.BlockPos.containing(to), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 1.5f, 1.2f); });
            }
        } else if (m == SLAP) {
            if (k < 7 && t != null) face(t.position(), 16);
            if (k == 2) mark(w, ahead(1.9), 3.2, 9);
            if (k == 11) { playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2, .5f); Vec3 look = look(); for (LivingEntity e : foes(w, 5)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); if (to.length() - e.getBbWidth() * .5 < 4.8 && Math.abs(e.getY() - getY()) < 4 && (to.length() < .8 || to.normalize().dot(look) > .1)) slaps(w, e, 1.1, 1); } }
        } else if (m == DOUBLE) {
            if (k < 10 && t != null) face(t.position(), 12);
            if (k == 10) { heading = ahead(2.6); mark(w, heading, 2.8, 8); }
            if (k == 18) { for (LivingEntity e : foes(w, 7)) if (e.getBoundingBox().distanceToSqr(heading) < 2.8 * 2.8) slaps(w, e, 1.5, .7); ring(heading, .44, 9, .8, ParticleTypes.FLAME); dust(w, heading, 110, 1.5); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .8f); shake(w, 2, 0xffc080); }
        } else if (m == CURL) { if (t != null) face(t.position(), 14); if (k == 12) line(w, position(), look(), 14, 6); }
        else if (m == ROLL) {
            if (cliff(w, position().add(heading.scale(2)))) { halt(); begin(NONE); return; }
            if (t != null && k < 26) { face(t.position(), 3); heading = look(); }
            rush(heading, .72); for (LivingEntity e : foes(w, 3)) if (getBoundingBox().inflate(.5, .2, .5).intersects(e.getBoundingBox()) && hitBy.add(e.getUUID())) slaps(w, e, 1.3, 1);
            if (k % 3 == 0) { dust(w, position(), 16, 1); playSound(SoundEvents.BASALT_STEP, 2, .5f); }
            if (horizontalCollision && k > 4) { playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, .9f); shake(w, 1, 0xffc080); begin(NONE); }
        } else if (m == ROOTS) {
            if (t != null) face(t.position(), 8);
            if (t != null && k >= 10 && k <= 28 && k % 6 == 4) { Vec3 at = new Vec3(t.getX(), floor(w, t.position()), t.getZ()); mark(w, at, 1.9, 12); playSound(SoundEvents.ROOTED_DIRT_BREAK, 2, .5f); later(12, () -> { strike(w, at, 1.9, .95, .5); SpellFx.spawn(w, at, SpellFx.PILLAR, 0xff8020, 1, 9, null, 3, Vfx.Theme.FIRE); w.sendParticles(ParticleTypes.LAVA, at.x, at.y + .3, at.z, 10, .4, .2, .4, 0); dust(w, at, 40, .8); }); }
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.MAGMA_CUBE_SQUISH; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.MAGMA_CUBE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.MAGMA_CUBE_DEATH; }
    @Override public float getVoicePitch() { return .5f; }
}
