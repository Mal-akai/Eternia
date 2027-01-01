package eternia.boss;

import eternia.power.Element;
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

/** The Lawn Ornament. What no other boss does: while anybody looks at him he is a clay statue. Look away, and he comes. Tests nerve, and when to turn round. */
public final class Gnorman extends Boss {
    private static final Move CAST = new Move("cast", 38), BUTT = new Move("butt", 30), STAMP = new Move("stamp", 34), CALL = new Move("call", 44);
    private static final List<Move> MOVES = List.of(CAST, BUTT, STAMP, CALL);
    /** What gets through fired clay; cracks that break him, and what that costs; ticks of staring until he loses patience; how many gnomes he calls. */
    static final float CLAY = .15f, BROKEN = .05f; static final int CRACKS = 3, PATIENCE = 90, GNOMES = 4;
    private int cracks, stared, since = 200; private boolean cracked;

    public Gnorman(EntityType<? extends Gnorman> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return share() < .5f ? .44 : .38; }
    @Override protected int rest() { return 16; }
    /** Hard as a pot, because somebody is looking. */
    boolean clay() { return state() == 1; }
    int cracks() { return cracks; }

    /** Whether this one has the boss, or one of his gnomes, in view. */
    static boolean eyes(LivingEntity e, net.minecraft.world.entity.Entity of) { Vec3 to = of.position().add(0, of.getBbHeight() * .5, 0).subtract(e.getEyePosition()); return to.length() < 32 && e.getViewVector(1).dot(to.normalize()) > .55 && e.hasLineOfSight(of); }
    private boolean looked(ServerLevel w) { for (LivingEntity e : foes(w, 32)) if (eyes(e, this)) return true; return false; }

    @Override protected void always(ServerLevel w) {
        since++; boolean was = clay(), now = getTarget() != null && now() == NONE && looked(w);
        if (was != now) { state(now ? 1 : 0); playSound(now ? SoundEvents.DECORATED_POT_PLACE : SoundEvents.GRINDSTONE_USE, 1.6f, now ? .5f : 1.6f); }
        gauge(getTarget() == null || stunned() ? null : now ? "Hard as clay while you look at him" : "Cracks: " + cracks + " of " + CRACKS, now ? 1 : (double) cracks / CRACKS, now ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
        for (Prop g : props(w)) march(w, g);
    }
    /** His gnomes play the same game: whoever they are after has to look at them. */
    private void march(ServerLevel w, Prop g) {
        LivingEntity near = null; double best = 30; for (LivingEntity e : foes(w, 30)) if (e.distanceTo(g) < best) { best = e.distanceTo(g); near = e; }
        if (near == null || eyes(near, g)) return;
        Vec3 d = near.position().subtract(g.position()).multiply(1, 0, 1); if (d.length() < 1.3) { if (harm(w, near, .7, Element.EARTH)) w.playSound(null, g.blockPosition(), SoundEvents.DECORATED_POT_SHATTER, getSoundSource(), 2, .8f); w.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + .6, g.getZ(), 12, .3, .4, .3, .02); g.discard(); return; }
        Vec3 q = g.position().add(d.normalize().scale(.24)); g.glide(new Vec3(q.x, floor(w, q.add(0, .6, 0)), q.z), (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90); if (tickCount % 8 == 0) w.playSound(null, g.blockPosition(), SoundEvents.DECORATED_POT_STEP, getSoundSource(), 1, 1.5f);
    }
    @Override protected void fight(ServerLevel w, LivingEntity t) {
        if (!clay()) { stared = 0; super.fight(w, t); return; }
        // Nobody can hold him for ever: in the end he casts his line, looked at or not.
        halt(); if (++stared > PATIENCE) { stared = 0; begin(since > 260 && props(w).isEmpty() ? CALL : CAST); }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() == null || stunned()) return amount;
        if (clay()) { playSound(SoundEvents.DECORATED_POT_HIT, 1.5f, .6f); return amount * CLAY; }
        // One crack for each of his moves that he is hit in.
        if (now() != NONE && !cracked) { cracked = true; playSound(SoundEvents.DECORATED_POT_SHATTER, 2, .7f); if (++cracks >= CRACKS) later(1, () -> shatter(w)); }
        return amount;
    }
    void shatter(ServerLevel w) { cracks = 0; LandBosses.bits(w, position().add(0, 2, 0), net.minecraft.world.level.block.Blocks.TERRACOTTA, 90, .8); playSound(SoundEvents.DECORATED_POT_SHATTER, 3, .4f); hurtServer(w, w.damageSources().magic(), getMaxHealth() * BROKEN); stun(130); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (since > 260 && dist < 20 && props(w).isEmpty()) return CALL;
        if (dist < 4) return roll < 60 ? BUTT : STAMP;
        return dist < 17 && roll < 35 ? CAST : dist < 6 ? STAMP : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt(); if (k == 1) cracked = false; if (t != null && k < 11) face(t.position(), 14);
        if (m == CAST) { if (k == 2) playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 2, .7f); if (k == 11) line(w, position(), look(), 18, 8); if (k == 19) { playSound(SoundEvents.FISHING_BOBBER_THROW, 3, .5f); Vec3 from = position().add(0, 1.4, 0); eternia.vfx.SpellFx.spawn(w, from, eternia.vfx.SpellFx.BEAM, 0xf0f0f0, .12f, 8, look(), 18); for (LivingEntity e : along(w, position(), look(), 18, .9)) if (hit(w, e, 1.1, 0)) { Vec3 d = position().subtract(e.position()); shove(e, d.multiply(1, 0, 1).normalize().scale(Math.min(2.2, d.length() * .17)).add(0, .35, 0)); w.playSound(null, e.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, getSoundSource(), 2, .6f); } } }
        else if (m == BUTT) { if (k == 3) { mark(w, ahead(2.2), 2.1, 11); playSound(SoundEvents.WITCH_CELEBRATE, 1.6f, .7f); } if (k == 14) { playSound(SoundEvents.MACE_SMASH_GROUND, 2, .8f); dust(w, ahead(2.2), 40, 1); for (LivingEntity e : along(w, position(), look(), 4.4, 1.3)) crush(w, e, 1.9, .9); } }
        else if (m == STAMP) { if (k == 4) mark(w, position(), 3.6, 14); if (k == 19) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .8f); shake(w, 2, 0x8fd070); dust(w, position(), 80, 2); for (LivingEntity e : foes(w, 5)) if (e.position().subtract(position()).horizontalDistance() < 3.7 && e.getY() - getY() < 1) hit(w, e, 1.6, .8); ring(position(), .5, 12, 1, ParticleTypes.HAPPY_VILLAGER); } }
        else if (m == CALL) { since = 0; if (k == 10) playSound(SoundEvents.WITCH_CELEBRATE, 3, 1.3f); if (k == 20) for (int i = 0; i < GNOMES; i++) { double a = Math.PI * 2 * i / GNOMES + .6; Vec3 q = position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7); q = new Vec3(q.x, floor(w, q), q.z); if (prop(w, LandBosses.gardenGnome, q) != null) dust(w, q, 20, .4); } }
    }
    @Override protected void restart(ServerLevel w) { state(0); cracks = 0; stared = 0; since = 200; }
    /** Clay doesn't breathe. */
    @Override public void animate(eternia.model.Animator.Layer body, float ticks) { if (clay() && deathTime == 0 && now() == NONE) { body.play("idle", ticks); body.speed(0, ticks); return; } super.animate(body, ticks); }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return clay() ? SoundEvents.DECORATED_POT_HIT : SoundEvents.WITCH_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.WITCH_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
