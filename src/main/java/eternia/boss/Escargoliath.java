package eternia.boss;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Slow Doom. What no other boss does: nothing stops him, he even bites while he walks, and his eyes are out of reach. Tests your jumps and your space. */
public final class Escargoliath extends Boss {
    private static final Move BITE = new Move("bite", 26), SPIT = new Move("spit", 36), FLOP = new Move("flop", 36), HIDE = new Move("hide", 18), SPIN = new Move("spin", 100), PEEK = new Move("peek", 20);
    private static final List<Move> MOVES = List.of(BITE, SPIT, FLOP, HIDE, SPIN, PEEK);
    private record Slime(Vec3 at, int until) { }
    /** What gets through to him, unless it hits an eye; what an eye costs him; how long one stays shut; the share of his health that sends him into his shell. */
    static final float SKIN = .7f, EYE = .03f, SCARE = .2f; static final int SHUT = 300;
    private final List<Slime> trail = new ArrayList<>(); private final Set<UUID> met = new HashSet<>();
    private Vec3 heading = Vec3.ZERO; private int shut; private float sore;

    public Escargoliath(EntityType<? extends Escargoliath> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .13; }
    @Override protected double stroll() { return .04; }
    @Override protected double near() { return 1; }
    @Override protected float turn() { return 5; }
    private boolean inside() { return now() == HIDE || now() == SPIN || now() == PEEK && ticksIn() < 10; }

    @Override protected void always(ServerLevel w) {
        if (shut > 0 && --shut == 0) state(0);
        gauge(getTarget() == null ? null : inside() ? "In his shell: keep away!" : stunned() ? "He sees nothing!" : "Jump and hit his eyes: " + state() + " of 2", stunned() ? 1 : state() / 2f, inside() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.GREEN);
        trail.removeIf(s -> s.until <= tickCount);
        if (getTarget() != null && now() != ARRIVE && !stunned() && onGround() && tickCount % 10 == 0 && trail.stream().noneMatch(s -> s.at.distanceTo(position()) < 1.2)) trail.add(new Slime(position(), tickCount + 200));
        if (tickCount % 5 == 0) for (Slime s : trail) { w.sendParticles(ParticleTypes.ITEM_SLIME, s.at.x, s.at.y + .1, s.at.z, 3, .8, .02, .8, 0); for (LivingEntity e : foes(w, 40)) if (e.position().subtract(s.at).horizontalDistance() < 1.7 && Math.abs(e.getY() - s.at.y) < .6) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 12, 1, false, false)); }
    }
    /** Somebody hit one of his eyes. */
    void poke(ServerLevel w) {
        if (stunned() || inside() || state() >= 2) return;
        state(state() + 1); shut = SHUT; playSound(SoundEvents.SLIME_ATTACK, 2.4f, .5f); w.sendParticles(ParticleTypes.CRIT, getX() + look().x * 2, getY() + 2.9, getZ() + look().z * 2, 20, .4, .3, .4, .3); hurtServer(w, w.damageSources().magic(), getMaxHealth() * EYE);
        if (state() >= 2) { state(0); shut = 0; sore = 0; stun(110); }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() == null || stunned()) return amount;
        if (inside()) { playSound(SoundEvents.SHIELD_BLOCK.value(), 1.4f, .6f); return 0; }
        boolean eye = source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile a ? a.getY() > getY() + 2.3 : source.isDirect() && source.getEntity() instanceof ServerPlayer p && !p.onGround() && p.getDeltaMovement().y < .1 && !p.isInWater() && p.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look()) > .1;
        if (eye) { poke(w); return amount; }
        sore += amount * SKIN / getMaxHealth(); return amount * SKIN;
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (sore > SCARE) { sore = 0; return HIDE; }
        if (dist < 4.2) return roll < 65 ? BITE : FLOP;
        return roll < 45 || up > 3 ? SPIT : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        boolean creeps = m == BITE || m == SPIT; if (!creeps && m != SPIN) halt();
        if (creeps && t != null) { if (t.position().subtract(position()).horizontalDistance() > 2.4) step(w, t.position(), pace()); else { halt(); face(t.position(), turn()); } }
        if (m == BITE) { if (k == 4) mark(w, ahead(2.8), 1.6, 9); if (k == 13) { playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .5f); for (LivingEntity e : along(w, position(), look(), 4.2, 1.1)) hit(w, e, 1.35, .5); } }
        else if (m == SPIT) { if (k >= 13 && k <= 27 && k % 7 == 6) { playSound(SoundEvents.LLAMA_SPIT, 3, .4f); for (LivingEntity e : foes(w, 26)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(k == 13 ? Vec3.ZERO : scatter(2)), 2, 18, .8, ParticleTypes.ITEM_SLIME, q -> trail.add(new Slime(q, tickCount + 160))); } }
        else if (m == FLOP) { if (k == 4) mark(w, position(), 4.2, 14); if (k == 18) { playSound(SoundEvents.SLIME_BLOCK_FALL, 3, .4f); playSound(SoundEvents.MACE_SMASH_GROUND, 1.4f, .6f); shake(w, 1, 0xb0e0a0); dust(w, position(), 70, 2.4); strike(w, position(), 4.2, 1.1, .8); ring(position(), .4, 9, .7, ParticleTypes.ITEM_SLIME); } }
        else if (m == HIDE) { if (k == 4) playSound(SoundEvents.ARMOR_EQUIP_TURTLE.value(), 3, .5f); if (k == 16 && t != null) { heading = t.position().subtract(position()).multiply(1, 0, 1).normalize(); line(w, position(), heading, 14, 10); } }
        else if (m == SPIN) {
            if (k < 8) { halt(); return; }
            if (k == 8 || horizontalCollision || t != null && k % 24 == 8) { if (t != null) heading = t.position().subtract(position()).multiply(1, 0, 1).normalize(); met.clear(); playSound(SoundEvents.ARMOR_EQUIP_TURTLE.value(), 2, .8f); }
            if (k < 92) { rush(heading, .4); if (k % 3 == 0) { dust(w, position(), 8, 1); playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), .5f, .5f); } ram(w, met, 1.1, 1); } else halt();
        }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == HIDE) begin(SPIN); else if (m == SPIN) begin(PEEK); }
    @Override protected void restart(ServerLevel w) { trail.clear(); state(0); shut = 0; sore = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.SLIME_DEATH; }
    @Override public float getVoicePitch() { return .4f; }
}
