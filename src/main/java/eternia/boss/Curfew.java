package eternia.boss;

import eternia.power.Element;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A moth who eats lamplight. What no other beast does: she fights over light. Four lanterns stand round her, she puts them
 * out, and a tap lights them again. All dark is the end of the evening, and a burning one is what a moth can't fly past.
 */
public final class Curfew extends Boss {
    private static final Move LUNGE = new Move("lunge", 26), DUST = new Move("dust", 36), STARE = new Move("stare", 50), SNUFF = new Move("snuff", 38), BLACKOUT = new Move("blackout", 60);
    private static final List<Move> MOVES = List.of(LUNGE, DUST, STARE, SNUFF, BLACKOUT);
    static final int LAMPS = 4, HUNGRY = 100, NIGHTFALL = 46;

    private int supper, gaze; private Vec3 heading = Vec3.ZERO; private final java.util.Set<UUID> hitBy = new java.util.HashSet<>(); private final Map<UUID, Integer> looked = new HashMap<>();

    public Curfew(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected int rest() { return 14; }
    private static boolean lit(Prop p) { return p.getType() == HighBosses.LIT.type().get(); }
    List<Prop> burning(ServerLevel w) { return props(w).stream().filter(Curfew::lit).toList(); }

    private void lamp(ServerLevel w, Vec3 at, boolean on) { Prop p = prop(w, on ? HighBosses.LIT : HighBosses.DARK, at); if (p != null) { p.damageCooldownTime = 20; if (on) w.sendParticles(ParticleTypes.FLAME, at.x, at.y + 1.1, at.z, 14, .25, .25, .25, .03); else w.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1.3, at.z, 12, .2, .2, .2, .02); } }
    private void turn(ServerLevel w, Prop p, boolean on) { Vec3 at = p.position(); p.discard(); lamp(w, at, on); w.playSound(null, blockPosition(), on ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.CANDLE_EXTINGUISH, getSoundSource(), 2, on ? 1 : .7f); }
    @Override protected void begun(ServerLevel w, LivingEntity by) {
        supper = tickCount + HUNGRY; gaze = tickCount + 200;
        double turn = random.nextDouble() * Math.PI; for (int i = 0; i < LAMPS; i++) for (int j = 0; j < 12; j++) {
            double a = turn + i * Math.PI / 2 + (random.nextDouble() - .5) * j * .1, r = 7.5 - j * .3; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (j < 11 && (Math.abs(q.y - getY()) > 3 || !w.getFluidState(net.minecraft.core.BlockPos.containing(q)).isEmpty() || !w.noCollision(new net.minecraft.world.phys.AABB(q, q).inflate(.45, 0, .45).expandTowards(0, 1.7, 0).move(0, .05, 0)))) continue;
            lamp(w, q, true); break;
        }
    }
    /** One tap turns a lantern on, or off. */
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        boolean on = !lit(p); lamp(w, p.position(), on); w.playSound(null, p.blockPosition(), on ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.CANDLE_EXTINGUISH, getSoundSource(), 2, 1);
        if (on && now() == BLACKOUT && ticksIn() < NIGHTFALL) { burn(w); stun(100); }
    }
    private void burn(ServerLevel w) { w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.4, getZ(), 60, 1, 1, 1, .06); playSound(SoundEvents.FIRECHARGE_USE, 2, .8f); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > supper) return null;
        if (tickCount > gaze && dist < 14) return STARE;
        if (dist > near() + 1.5) return dist < 11 && random.nextInt(3) > 0 ? LUNGE : null;
        return random.nextInt(5) < 2 ? DUST : LUNGE;
    }
    @Override protected void fight(ServerLevel w, LivingEntity t) {
        if (tickCount > supper && wait <= 1) {
            var all = burning(w); if (all.isEmpty()) { if (props(w).isEmpty()) { supper = Integer.MAX_VALUE; return; } begin(BLACKOUT); return; }
            Prop to = all.getFirst(); for (Prop p : all) if (p.distanceToSqr(this) < to.distanceToSqr(this)) to = p;
            if (to.position().subtract(position()).horizontalDistance() < 2.6 || tickCount > supper + 160) { hitBy.clear(); begin(SNUFF); return; }
            step(w, to.position(), .3); return;
        }
        super.fight(w, t);
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != LUNGE) halt();
        if (m == LUNGE) lunge(w, k, t);
        else if (m == DUST) {
            if (t != null && k < 10) face(t.position(), 8);
            if (k == 4) mark(w, ahead(2.8), 3.6, 9);
            if (k >= 12 && k < 27) { for (int i = 0; i < 6; i++) { Vec3 q = ahead(1 + random.nextDouble() * 4.4).add(scatter(1.8)); w.sendParticles(i % 2 == 0 ? ParticleTypes.WAX_ON : ParticleTypes.WITCH, q.x, q.y + random.nextDouble() * 2, q.z, 1, 0, 0, 0, 0); } if (k % 4 == 0) playSound(SoundEvents.PHANTOM_FLAP, 2, 1.4f); }
            if (k == 13 || k == 20) for (LivingEntity e : foes(w, 8)) if (e.getBoundingBox().distanceToSqr(ahead(2.8)) < 3.6 * 3.6) harm(w, e, .75, Element.DARKNESS);
        } else if (m == STARE) stare(w, k, t);
        else if (m == SNUFF) {
            var all = burning(w); Prop p = all.stream().min(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(this))).orElse(null); if (p == null) return; face(p.position(), 12);
            if (k < 24) { Vec3 up = position().add(0, 2.7, 0), from = p.position().add(0, 1.1, 0); for (int i = 0; i < 3; i++) { Vec3 q = from.lerp(up, (k * .05 + i / 3.) % 1); w.sendParticles(ParticleTypes.SMALL_FLAME, q.x, q.y, q.z, 1, .05, .05, .05, 0); } }
            if (k == 24) { turn(w, p, false); heal(getMaxHealth() * .02f); }
        } else {
            if (k < NIGHTFALL) { double r = 9 * (1 - k / (double) NIGHTFALL) + 1; for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6 + k * .1; w.sendParticles(ParticleTypes.SQUID_INK, getX() + Math.cos(a) * r, getY() + 1 + i % 3, getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0); } if (k % 10 == 0) playSound(SoundEvents.WARDEN_HEARTBEAT, 3, .8f); }
            if (k == NIGHTFALL) {
                for (LivingEntity e : foes(w, 20)) { harm(w, e, 1.7, Element.DARKNESS); e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false)); }
                w.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 2, getZ(), 160, 6, 1.5, 6, .1); shake(w, 2, 0x30203c); playSound(SoundEvents.WARDEN_SONIC_BOOM, 2, .6f);
                int n = 0; for (Prop p : props(w)) if (n++ < 2) turn(w, p, true);
            }
        }
    }
    private void lunge(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) hitBy.clear();
        if (k < 9 && t != null) { face(t.position(), 12); heading = look(); }
        if (k == 9) { heading = look(); line(w, position(), heading, 8, 5); }
        if (k < 13 || k > 20 || cliff(w, position().add(heading.scale(2)))) { halt(); return; }
        if (k == 13) playSound(SoundEvents.PHANTOM_SWOOP, 2, .8f);
        rush(heading, .95); ram(w, hitBy, 1.35, .7);
        for (Prop p : burning(w)) if (p.getBoundingBox().inflate(.9, 1, .9).intersects(getBoundingBox())) { turn(w, p, false); burn(w); halt(); stun(100); return; }
    }
    /** The lights on her wings: whoever looks at them too long can't look away. */
    private void stare(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { looked.clear(); playSound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 2, .6f); }
        if (t != null && k < 24) face(t.position(), 6);
        if (k < 24 || k > 42) return; Vec3 eye = position().add(0, 3, 0);
        if (k % 4 == 0) { playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, .5f); w.sendParticles(ParticleTypes.END_ROD, eye.x, eye.y + 1, eye.z, 8, 2.4, .8, 2.4, .01); }
        for (LivingEntity e : foes(w, 20)) if (e.getLookAngle().dot(eye.subtract(e.getEyePosition()).normalize()) > .55 && e.hasLineOfSight(this) && looked.merge(e.getUUID(), 1, Integer::sum) == 8) {
            harm(w, e, 1.3, Element.NONE); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2, false, false)); e.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80, 0, false, false));
        }
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == STARE) gaze = tickCount + 320;
        else if (m == SNUFF) supper = tickCount + (burning(w).isEmpty() ? 10 : HUNGRY);
        else if (m == BLACKOUT) supper = tickCount + HUNGRY;
    }
    @Override protected void always(ServerLevel w) {
        if (getTarget() == null) { gauge(null, 0, null); return; }
        if (stunned()) { supper = Math.max(supper, tickCount + HUNGRY); }
        int n = burning(w).size();
        if (now() == STARE) gauge("Look away from her wings!", 1 - ticksIn() / 50., BossEvent.BossBarColor.RED);
        else if (now() == BLACKOUT && ticksIn() < NIGHTFALL) gauge("All dark! Light a lantern, quick!", 1 - ticksIn() / (double) NIGHTFALL, BossEvent.BossBarColor.RED);
        else gauge("Lanterns burning: " + n + (n < LAMPS ? ". Tap a dark one" : ""), n / (double) LAMPS, BossEvent.BossBarColor.YELLOW);
    }
    @Override protected void restart(ServerLevel w) { supper = gaze = 0; }
    @Override protected void arriving(ServerLevel w, int k) { if (k % 6 == 1) playSound(SoundEvents.PHANTOM_FLAP, 2, .8f); w.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 2, getZ(), 4, 1.5, 1.5, 1.5, 0); }
}
