package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * An ape that plays the storm. What no other beast does: it tells you its attack in music first. It drums a short tune, and
 * then the same tune comes along the floor as rings. Whoever keeps time walks out unhurt, and the silence floors it.
 */
public final class Kettledrum extends Boss {
    private static final Move BEAT_L = new Move("beat_l", 6), BEAT_R = new Move("beat_r", 6), READY = new Move("ready", 20), SWAT = new Move("swat", 26), SLAM = new Move("slam", 34), LEAP = new Move("leap", 32), HURL = new Move("hurl", 30);
    private static final List<Move> MOVES = List.of(BEAT_L, BEAT_R, READY, SWAT, SLAM, LEAP, HURL);
    /** Ticks between two beats, short and long, and ticks from one tune to the next. */
    static final int SHORT = 10, LONG = 20, NEXT = 240;

    private int tune, sings, phase; private double most = 1; private Vec3 to = Vec3.ZERO; private final Map<UUID, Integer> since = new HashMap<>();

    public Kettledrum(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    boolean singing() { return sings > tickCount; }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return source.is(DamageTypes.LIGHTNING_BOLT) ? 0 : amount; }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > tune && dist < 12) { play(w); return null; }
        if (dist > 7 || up > 3) return random.nextBoolean() && up < 4 ? LEAP : HURL;
        if (dist > near() + 1.2) return random.nextInt(4) == 0 ? HURL : null;
        return random.nextInt(5) < 2 ? SLAM : SWAT;
    }
    /** First the tune, then a breath, then the tune again with rings. */
    private void play(ServerLevel w) {
        int n = 3 + (share() < .5f ? 1 : 0), at = 4; int[] gaps = new int[n]; for (int i = 0; i < n; i++) gaps[i] = random.nextBoolean() ? SHORT : LONG;
        for (int i = 0; i < n; i++) { int b = i; later(at, () -> beat(w, b, false)); at += gaps[i]; }
        int breath = at; later(breath, () -> { phase = 2; begin(READY); }); at += 24; most = at;
        for (int i = 0; i < n; i++) { int b = i; later(at, () -> beat(w, b, true)); at += gaps[i]; }
        int end = at + 26; later(end, () -> verdict(w)); sings = tickCount + end + 1; tune = tickCount + end + NEXT; phase = 1; most = end;
        since.clear(); for (LivingEntity e : foes(w, 16)) since.put(e.getUUID(), e.tickCount);
    }
    private void beat(ServerLevel w, int i, boolean real) {
        begin(i % 2 == 0 ? BEAT_L : BEAT_R); playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 4, i % 2 == 0 ? .6f : .8f); playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, .6f, 1.6f);
        Vec3 at = position().add(0, getBbHeight() * .5, 0).add(look().scale(1.2)); SpellFx.spawn(w, at, SpellFx.RING, 0x9fe8ff, real ? 3 : 1.6f, 8, null, 0, Vfx.Theme.SOUND);
        if (real) { ring(position(), .5, 14, .9, ParticleTypes.ELECTRIC_SPARK); shake(w, 0, 0); playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, .5f, 1.4f); }
    }
    private void verdict(ServerLevel w) {
        sings = 0; phase = 0; boolean near = false, clean = true;
        for (LivingEntity e : foes(w, 18)) { Integer from = since.get(e.getUUID()); if (from == null) continue; near = true; if (e.getLastHurtByMob() == this && e.getLastHurtByMobTimestamp() > from) clean = false; }
        if (near && clean) { stun(110); playSound(SoundEvents.NOTE_BLOCK_BANJO.value(), 3, .5f); }
    }
    @Override protected void fight(ServerLevel w, LivingEntity t) { if (singing()) { halt(); face(t.position(), 5); } else super.fight(w, t); }
    @Override protected int rest() { return singing() ? 1 : 12; }

    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != LEAP) halt();
        if (m == SWAT) { if (t != null && k < 9) face(t.position(), 9); if (k == 13) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, .6f); sweep(w, 4.8, 70, 1, .8); } }
        else if (m == SLAM) {
            if (t != null && k < 9) face(t.position(), 8);
            if (k == 7) mark(w, ahead(2.6), 3.2, 13);
            if (k == 20) { Vec3 at = ahead(2.6); strike(w, at, 3.2, 1.35, .6); dust(w, at, 50, 1.6); shake(w, 1, 0xbfefff); playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 4, .5f); playSound(SoundEvents.GENERIC_EXPLODE.value(), .6f, .8f); }
        } else if (m == LEAP) {
            if (k == 3 && t != null) { Vec3 at = t.position(); to = new Vec3(at.x, floor(w, at), at.z); mark(w, to, 3.4, 22); }
            if (k < 10) { halt(); face(to, 20); }
            if (k == 10) { Vec3 d = to.subtract(position()); setDeltaMovement(d.x / 14, .62 + Math.max(0, d.y) * .05, d.z / 14); playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.4f, .6f); }
            else if (k > 10 && k < 24) { Vec3 d = to.subtract(position()); int left = 25 - k; setDeltaMovement(d.x / left, getDeltaMovement().y, d.z / left); }
            if (k >= 24) halt();
            if (k == 25) { strike(w, position(), 3.4, 1.4, .7); dust(w, position(), 70, 1.8); shake(w, 1, 0xbfefff); ring(position(), .45, 9, .6, ParticleTypes.ELECTRIC_SPARK); playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 4, .5f); }
        } else if (m == HURL) {
            if (t != null && k < 15) face(t.position(), 9);
            if (k == 17) for (LivingEntity e : foes(w, 30)) { Vec3 at = new Vec3(e.getX(), floor(w, e.position()), e.getZ()); mark(w, at, 2.2, 18); playSound(SoundEvents.TRIDENT_THUNDER.value(), .7f, 1.5f);
                later(18, () -> { bolt(w, at); for (LivingEntity q : foes(w, 34)) if (q.getBoundingBox().distanceToSqr(at) < 2.2 * 2.2) harm(w, q, 1.1, Element.LIGHTNING); }); }
        }
    }
    /** Lightning to look at: it burns and hurts nothing by itself. */
    static void bolt(ServerLevel w, Vec3 at) { var b = EntityTypes.LIGHTNING_BOLT.create(w, EntitySpawnReason.EVENT); if (b == null) return; b.snapTo(at.x, at.y, at.z); b.setVisualOnly(true); w.addFreshEntity(b); }
    @Override protected void always(ServerLevel w) {
        if (stunned() || getTarget() == null) { sings = 0; phase = 0; }
        if (!singing()) gauge(null, 0, null);
        else gauge(phase == 1 ? "Listen to the beat" : "Now! Jump or dodge on the same beat", (sings - tickCount) / most, phase == 1 ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.YELLOW);
    }
    @Override protected void begun(ServerLevel w, LivingEntity by) { tune = tickCount + 100; }
    @Override protected void restart(ServerLevel w) { sings = phase = 0; }
    @Override protected void arriving(ServerLevel w, int k) { if (k == 4 || k == 14) bolt(w, position().add(k == 4 ? Vec3.ZERO : scatter(3))); if (k > 20 && k % 6 == 0) playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 4, .6f); super.arriving(w, k); }
}
