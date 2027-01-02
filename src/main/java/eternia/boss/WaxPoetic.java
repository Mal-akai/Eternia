package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A candle who writes poems and reads them out. What no other beast does: you have to step into what he leaves on the floor. A coat of
 * his wax makes you slow, and it is the only thing that stops his big verse; if everybody wears one he burns out. PROVISIONAL BALANCE.
 */
public final class WaxPoetic extends Boss {
    static final Move STAB = new Move("stab", 26), DRIP = new Move("drip", 38), VERSE = new Move("verse", 68), SPARKS = new Move("sparks", 34), TWIRL = new Move("twirl", 30);
    private static final List<Move> MOVES = List.of(STAB, DRIP, VERSE, SPARKS, TWIRL);
    /** How long a coat and a puddle last, and when in {@link #VERSE} the fire comes. */
    static final int COAT = 400, LIES = 320, FIRE = 42;
    private int next; private final Map<UUID, Integer> coats = new HashMap<>();

    public WaxPoetic(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.7; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .24; }
    @Override protected int rest() { return share() < .5 ? 9 : 14; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 130; }
    @Override protected void restart(ServerLevel w) { coats.clear(); }
    boolean coated(LivingEntity e) { return coats.getOrDefault(e.getUUID(), 0) > tickCount; }
    void pour(ServerLevel w, Vec3 from, double least, double more) {
        if (props(w).size() >= 7) return; for (int i = 0; i < 8; i++) { double g = random.nextDouble() * Math.PI * 2, r = least + random.nextDouble() * more; Vec3 at = from.add(Math.cos(g) * r, 0, Math.sin(g) * r); double y = Place.search(w, at, 2, 3); if (Double.isNaN(y)) continue; prop(w, DeepBosses.WAX_PUDDLE, new Vec3(at.x, y, at.z)); return; }
    }
    @Override protected boolean touched(ServerLevel w, Prop prop, LivingEntity by) { return true; }
    @Override protected void always(ServerLevel w) {
        for (Prop q : props(w)) { if (q.tickCount > LIES) { q.discard(); continue; } for (LivingEntity e : foes(w, 30)) if (e.onGround() && Math.abs(e.getY() - q.getY()) < .8 && e.position().subtract(q.position()).horizontalDistance() < 1.2 && !coated(e)) {
            coats.put(e.getUUID(), tickCount + COAT); w.playSound(null, e.blockPosition(), SoundEvents.HONEY_BLOCK_PLACE, getSoundSource(), 2, .7f); if (e instanceof ServerPlayer p) DeepGear.tell(p, "**You wear a coat of wax.** It stops his next fire"); q.discard(); break; } }
        for (LivingEntity e : foes(w, 30)) if (coated(e)) { if (tickCount % 10 == 0) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 15, 0, false, false)); if (tickCount % 5 == 0) w.sendParticles(ParticleTypes.FALLING_HONEY, e.getX(), e.getY() + 1, e.getZ(), 3, .25, .5, .25, 0); }
        gauge(getTarget() == null || stunned() ? null : now() == VERSE && ticksIn() < FIRE ? "He takes a deep breath. Step into the wax!" : "Wax on the floor keeps his fire off you", now() == VERSE ? Math.max(0, 1 - ticksIn() / (double) FIRE) : Math.max(0, Math.min(1, 1 - (next - tickCount) / 300.)), now() == VERSE ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (tickCount > next && dist < 18) { next = tickCount + (share() < .5 ? 260 : 340); return VERSE; }
        if (up > 4 || dist > 8) return dist < 20 ? roll < 60 ? SPARKS : DRIP : null; if (dist > 4.2) return roll < 35 ? SPARKS : roll < 60 ? DRIP : null;
        return roll < 45 ? STAB : roll < 72 ? TWIRL : roll < 86 ? DRIP : SPARKS;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == STAB) { if (k < 8 && t != null) face(t.position(), 18); if (k == 3) line(w, position(), look(), 4.6, 8); if (k == 11) { for (LivingEntity e : along(w, position(), look(), 4.8, 1.3)) hit(w, e, 1.5, .5); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 1.3f); } }
        else if (m == TWIRL) { if (k == 2) mark(w, position(), 3.8, 9); if (k == 12 || k == 18) { strike(w, position(), 3.8, .95, .7); w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.4, getZ(), 40, 1.6, .2, 1.6, .05); playSound(SoundEvents.FIRECHARGE_USE, 1.5f, 1.2f); } }
        else if (m == DRIP) { if (k == 10 || k == 18 || k == 26) { pour(w, position(), 2.5, 5); playSound(SoundEvents.HONEY_BLOCK_SLIDE, 2, .6f); } if (k % 7 == 4 && k > 8 && k < 30 && t != null) { Vec3 at = t.position().add(scatter(2)); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.5, 14, .75, ParticleTypes.FALLING_HONEY, null); } }
        else if (m == SPARKS) { if (t != null) face(t.position(), 10); if ((k == 9 || k == 15 || k == 21) && t != null) { lob(w, new Vec3(t.getX(), floor(w, t.position()), t.getZ()), 1.9, 14, 1, ParticleTypes.FLAME, null); playSound(SoundEvents.BLAZE_SHOOT, 1.5f, 1); } }
        else if (m == VERSE) {
            if (t != null && k < FIRE) face(t.position(), 5); if (k == 2) { List<LivingEntity> all = foes(w, 24); for (LivingEntity e : all) if (!coated(e)) pour(w, e.position(), 2.2, 2); playSound(SoundEvents.BOOK_PAGE_TURN, 3, .6f); for (LivingEntity e : all) if (e instanceof ServerPlayer p && !coated(p)) DeepGear.tell(p, "**Step into the wax!**"); }
            if (k > 6 && k < FIRE && k % 4 == 0) { w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 5, getZ(), 6 + k / 3, .3 + k * .01, .3, .3 + k * .01, .02); playSound(SoundEvents.FIRE_AMBIENT, 2, .6f + k * .02f); }
            if (k == FIRE) {
                boolean all = true, any = false; playSound(SoundEvents.BLAZE_SHOOT, 3, .5f); playSound(SoundEvents.DRAGON_FIREBALL_EXPLODE, 2, .9f); SpellFx.spawn(w, position().add(0, .3, 0), SpellFx.RING, 0xffa030, 16, 14, null, 0, Vfx.Theme.FIRE); w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 220, 5, .5, 5, .25); shake(w, 2, 0xffb050);
                for (LivingEntity e : foes(w, 22)) { if (e.distanceTo(this) > 22) continue; any = true; if (coated(e)) { coats.remove(e.getUUID()); e.removeEffect(MobEffects.SLOWNESS); w.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1, e.getZ(), 16, .3, .5, .3, .05); w.playSound(null, e.blockPosition(), SoundEvents.FIRE_EXTINGUISH, getSoundSource(), 1.5f, 1); } else { all = false; if (harm(w, e, 2.3, Element.FIRE)) e.igniteForSeconds(2); } }
                if (any && all) later(6, () -> { playSound(SoundEvents.CANDLE_EXTINGUISH, 3, .6f); w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 4.6, getZ(), 40, .3, .4, .3, .03); stun(130); });
            }
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.EVOKER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.HONEY_BLOCK_BREAK; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.EVOKER_DEATH; }
    @Override public float getVoicePitch() { return 1.2f; }
}
