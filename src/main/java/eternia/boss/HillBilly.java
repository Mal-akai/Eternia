package eternia.boss;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Hill Giant. What no other boss does: he stands on one leg, and that is the one to hit. Tests where you stand and when. */
public final class HillBilly extends Boss {
    private static final Move LEFT = new Move("stomp_l", 44), RIGHT = new Move("stomp_r", 44), CLUB = new Move("club", 40), SWEEP = new Move("sweep", 38), TOSS = new Move("toss", 44), HOLLER = new Move("holler", 48);
    private static final List<Move> MOVES = List.of(LEFT, RIGHT, CLUB, SWEEP, TOSS, HOLLER);
    /** What gets through his boots; blows on the standing leg that topple him; what the fall costs him; how long he stays shaky. */
    static final float BOOTS = .7f, FALL = .05f; static final int TIPS = 2, SHAKY = 400;
    private int shaky, side;

    public HillBilly(EntityType<? extends HillBilly> type, Level level) { super(type, level); soft = 1.7; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .24; }
    @Override protected double near() { return 3; }
    @Override protected float turn() { return 7; }
    @Override public float maxUpStep() { return 2; }
    private boolean lifted() { return (now() == LEFT || now() == RIGHT) && ticksIn() > 7 && ticksIn() < 29; }
    /** His own right, as he stands. */
    private Vec3 right() { Vec3 l = look(); return new Vec3(-l.z, 0, l.x); }
    /** Where the foot stands that is on the floor while the other is up. */
    Vec3 standing() { return position().add(right().scale(now() == LEFT ? .8 : -.8)); }

    @Override protected void always(ServerLevel w) {
        if (shaky > 0 && --shaky == 0) state(0);
        gauge(getTarget() == null || stunned() ? null : lifted() ? "Hit the leg he stands on!" : state() > 0 ? "He wobbles" : null, (double) state() / TIPS, lifted() ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW);
        if (lifted() && tickCount % 2 == 0) { Vec3 f = standing(); w.sendParticles(ParticleTypes.WAX_ON, f.x, f.y + .6, f.z, 4, .5, .4, .5, .5); }
    }
    /** Whether this one is at the leg that carries him. */
    boolean atLeg(LivingEntity e) { double s = e.position().subtract(position()).dot(right()); return now() == LEFT ? s > .2 : s < -.2; }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() == null || stunned()) return amount;
        if (lifted() && source.getEntity() instanceof LivingEntity by && by.distanceTo(this) < 7 && atLeg(by)) {
            state(state() + 1); shaky = SHAKY; playSound(SoundEvents.PLAYER_ATTACK_CRIT, 2, .6f);
            if (state() >= TIPS) { state(0); shaky = 0; topple(w); }
            return amount;
        }
        return amount * BOOTS;
    }
    private void topple(ServerLevel w) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, .4f); playSound(SoundEvents.RAVAGER_STUNNED, 3, .5f); shake(w, 2, 0xc0a070); dust(w, position(), 200, 3.5); stun(130); hurtServer(w, w.damageSources().magic(), getMaxHealth() * FALL); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (dist < 6) { if (roll < 44) return (side++ & 1) == 0 ? LEFT : RIGHT; return roll < 68 ? CLUB : roll < 90 ? SWEEP : HOLLER; }
        return dist < 30 ? roll < 40 ? TOSS : roll < 55 ? HOLLER : null : null;
    }
    private void rock(ServerLevel w, LivingEntity e, double off, int lead) { lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(e.getKnownMovement().multiply(8, 0, 8)).add(scatter(off)), 2.5, lead, 1.2, new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.ROOTED_DIRT.defaultBlockState()), q -> dust(w, q, 40, 1.4)); }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt(); if (t != null && k < 12 && m != LEFT && m != RIGHT) face(t.position(), 9);
        if (m == LEFT || m == RIGHT) {
            Vec3 foot = ahead(1.6).add(right().scale(m == LEFT ? -1 : 1)); if (k == 2) playSound(SoundEvents.RAVAGER_AMBIENT, 3, .5f); if (k == 8) mark(w, foot, 3.2, 21);
            if (k == 29) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, .5f); shake(w, 2, 0xc0a070); dust(w, foot, 160, 2.6); for (LivingEntity e : foes(w, 8)) if (e.position().subtract(foot).horizontalDistance() < 3.2) if (crush(w, e, 1.5, .4)) shove(e, new Vec3(0, .5, 0)); ring(foot, .55, 16, 1, ParticleTypes.CLOUD); }
        }
        else if (m == CLUB) { if (k == 6) line(w, position(), look(), 9, 15); if (k == 21) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, .6f); shake(w, 2, 0xc0a070); for (int i = 2; i < 10; i += 2) dust(w, ahead(i), 30, 1); for (LivingEntity e : along(w, position(), look(), 9, 1.7)) crush(w, e, 1.5, .9); } }
        else if (m == SWEEP) { if (k == 4) mark(w, ahead(2), 6, 13); if (k == 18) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); for (int i = -3; i < 4; i++) { Vec3 v = look().yRot(i * .4f); w.sendParticles(ParticleTypes.SWEEP_ATTACK, getX() + v.x * 5, getY() + 1, getZ() + v.z * 5, 1, 0, 0, 0, 0); } sweep(w, 7, 100, 1.3, 1.3); } }
        else if (m == TOSS) { if (k == 10) { playSound(SoundEvents.ROOTED_DIRT_BREAK, 3, .4f); dust(w, ahead(2), 60, 1.2); } if (k == 23) { playSound(SoundEvents.WITCH_THROW, 3, .4f); for (LivingEntity e : foes(w, 34)) for (int i = 0; i < (share() < .5f ? 4 : 2); i++) rock(w, e, i == 0 ? 0 : 3.5, 20 + 4 * i); } }
        else if (m == HOLLER) { if (k == 21) { playSound(SoundEvents.GOAT_SCREAMING_LONG_JUMP, 4, .5f); playSound(SoundEvents.RAID_HORN.value(), 20, .7f); shake(w, 1, 0xc0a070); for (int i = 0; i < 7; i++) later(6 + i * 7, () -> { for (LivingEntity e : foes(w, 34)) rock(w, e, 2.5, 22); }); } }
    }
    @Override protected void restart(ServerLevel w) { state(0); shaky = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.VILLAGER_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.VILLAGER_DEATH; }
    @Override public float getVoicePitch() { return .4f; }
}
