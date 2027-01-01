package eternia.boss;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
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
import net.minecraft.world.phys.Vec3;

/**
 * Thermidor, a lobster who turned the tables. What no other beast does: he cooks in the middle of a fight, and dinner makes
 * him stronger. But a pot does not care who eats from it, so whoever knocks it over gets his supper.
 */
final class Thermidor extends Boss {
    private static final Move SNIP = new Move("snip", 22), LADLE = new Move("ladle", 28), FLING = new Move("fling", 30), BREW = new Move("brew", 34), EAT = new Move("eat", 32), SCUTTLE = new Move("scuttle", 14);
    private static final List<Move> MOVES = List.of(SNIP, LADLE, FLING, BREW, EAT, SCUTTLE);
    /** How long it cooks, what each dinner adds to his blows, how many he can eat, and what one gives back. */
    static final int COOKS = 150, MOST = 3; static final double ZEST = .15; static final float FILLS = .05f;
    private int since, done; private Prop pot;

    Thermidor(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .2; }
    @Override protected double near() { return 3.6; }
    private double zest() { return 1 + ZEST * state(); }
    private boolean cooking() { return pot != null && !pot.isRemoved(); }
    private static final net.minecraft.core.particles.ParticleOptions SOUP = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.ACACIA_PLANKS.defaultBlockState());

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (cooking() && tickCount > done) return EAT;
        if (!cooking() && since % 4 == 2) return BREW;
        if (dist < 5) return since % 5 == 0 ? SCUTTLE : since % 2 == 0 ? LADLE : SNIP;
        return dist < 20 ? FLING : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != SCUTTLE) halt();
        if (m == SNIP) { if (k < 8 && t != null) face(t.position(), 12); if (k == 4) playSound(SoundEvents.SHEARS_SNIP, 2, .6f); if (k == 11) { sweep(w, 4.6, 60, 1.15 * zest(), .5); playSound(SoundEvents.SHEARS_SNIP, 3, .4f); } }
        else if (m == LADLE) {
            if (k < 11 && t != null) face(t.position(), 9); if (k == 5) mark(w, ahead(3), 2.6, 10);
            if (k == 15) { strike(w, ahead(3), 2.6, 1.4 * zest(), .5); scald(w, ahead(3), 2.6); playSound(SoundEvents.ANVIL_LAND, 1, 1.3f); }
        } else if (m == FLING) {
            if (k < 13 && t != null) face(t.position(), 14);
            if (k == 14 && t != null) { playSound(SoundEvents.BUCKET_EMPTY_LAVA, 2, .9f); for (int i = 0; i < 3; i++) { Vec3 q = t.position().add(i == 0 ? Vec3.ZERO : scatter(3.4)); Vec3 at = new Vec3(q.x, floor(w, q), q.z); lob(w, at, 2, 16 + i * 3, 1.05 * zest(), SOUP, x -> scald(w, x, 2)); } }
        } else if (m == SCUTTLE) {
            if (t != null) face(t.position(), 20); Vec3 b = look().scale(-1); if (cliff(w, position().add(b.scale(2.4)))) { halt(); return; }
            rush(b, .55); if (k == 1) playSound(SoundEvents.PLAYER_SPLASH, 1, .8f); dust(w, position(), 6, .8);
        } else if (m == BREW) {
            if (k == 12) {
                Vec3 at = null; for (int i = 0; i < 12 && at == null; i++) { double a = random.nextDouble() * Math.PI * 2, r = 3.4 + random.nextDouble() * 2; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z); if (Math.abs(q.y - getY()) < 2.5 && !cliff(w, q) && w.noCollision(SeaBosses.STEWPOT.type().get().getSpawnAABB(q.x, q.y + .05, q.z))) at = q; }
                pot = prop(w, SeaBosses.STEWPOT, at == null ? ahead(3) : at); done = tickCount + COOKS; playSound(SoundEvents.LAVA_EXTINGUISH, 1, .7f); playSound(SoundEvents.VILLAGER_WORK_BUTCHER, 2, .7f);
            }
            if (k > 14 && k % 4 == 0 && cooking()) w.sendParticles(SOUP, pot.getX(), pot.getY() + 1.6, pot.getZ(), 8, .3, .2, .3, 0);
        } else if (m == EAT) {
            if (k == 2) playSound(SoundEvents.VILLAGER_YES, 2, .6f); if (!cooking()) return;
            if (k > 4 && k < 20 && k % 2 == 0) { Vec3 a = pot.position().add(0, 1.5, 0), b = position().add(0, 2.6, 0); for (int i = 1; i < 6; i++) { Vec3 q = a.lerp(b, i / 6.0); w.sendParticles(SOUP, q.x, q.y + Math.sin(i * .6), q.z, 2, .1, .1, .1, 0); } playSound(SoundEvents.GENERIC_DRINK.value(), 2, .6f); }
            if (k == 20) { pot.discard(); pot = null; state(Math.min(MOST, state() + 1)); heal(getMaxHealth() * FILLS); playSound(SoundEvents.PLAYER_BURP, 3, .5f); w.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 4, getZ(), 6, .6, .3, .6, 0); }
        }
    }
    private void scald(ServerLevel w, Vec3 at, double r) { w.sendParticles(SOUP, at.x, at.y + .3, at.z, 60, r * .4, .2, r * .4, .1); w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + .5, at.z, 4, r * .3, .1, r * .3, .01); w.playSound(null, BlockPos.containing(at), SoundEvents.LAVA_EXTINGUISH, getSoundSource(), 1, 1.2f); for (LivingEntity e : foes(w, 24)) if (e.getBoundingBox().distanceToSqr(at) < r * r) e.igniteForSeconds(2); }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        pot = null; w.sendParticles(SOUP, p.getX(), p.getY() + .8, p.getZ(), 120, .9, .5, .9, .2); w.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, getSoundSource(), 1.2f, 1.5f); state(0); playSound(SoundEvents.VILLAGER_NO, 3, .5f); later(1, () -> stun(75));
        if (by == null) return; by.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 240, 0)); by.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
        if (by instanceof ServerPlayer s) { s.getFoodData().eat(6, .8f); SeaGear.say(s, "You ate **his dinner**. Delicious."); }
    }
    @Override protected void always(ServerLevel w) {
        if (stunned()) { gauge(null, 0, BossEvent.BossBarColor.YELLOW); return; }
        if (cooking()) { if (tickCount % 6 == 0) w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pot.getX(), pot.getY() + 1.7, pot.getZ(), 1, .2, .1, .2, .02); gauge("Dinner! Knock the pot over and it is yours", 1 - Mth.clamp((done - tickCount) / (double) COOKS, 0, 1), BossEvent.BossBarColor.RED); }
        else gauge(state() == 0 ? null : "Well fed: his blows do " + Math.round(100 * ZEST * state()) + "% more", state() / (double) MOST, BossEvent.BossBarColor.YELLOW);
    }
    @Override protected void restart(ServerLevel w) { state(0); pot = null; }
    @Override public boolean fireImmune() { return true; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.SPIDER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
