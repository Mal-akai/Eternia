package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * A whirlwind of good family. What no other beast does: when he lets himself go, the whole field is in the storm but for his
 * eye, and the eye wanders. Whoever walks along in it to the end has seen him at his calmest.
 */
public final class Gustav extends Boss {
    private static final Move SWAT = new Move("swat", 26), HURL = new Move("hurl", 46), WALTZ = new Move("waltz", 50), EYE = new Move("eye", 150);
    private static final List<Move> MOVES = List.of(SWAT, HURL, WALTZ, EYE);
    /** Ticks: when the storm starts and stops, from gust to gust, between two storms. Blocks: how wide the eye is, how far the storm reaches. */
    static final int BLOWS = 44, CALM = 140, GUST = 12, NEXT = 320; static final double WIDE = 2.8, FAR = 24;

    private int clock; private boolean hurt, seen; private double way; private Vec3 heading = Vec3.ZERO, eye = Vec3.ZERO; private final Set<UUID> hitBy = new HashSet<>();

    public Gustav(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.6; }
    @Override protected double pace() { return .22; }
    Vec3 calmSpot() { return eye; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 16) return EYE;
        if (dist > near() + 1.5 || up > 2.5) return dist < 16 ? random.nextInt(5) < 3 ? HURL : dist < 11 ? WALTZ : null : null;
        return switch (random.nextInt(5)) { case 0 -> HURL; case 1, 2 -> WALTZ; default -> SWAT; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (k % 8 == 1) playSound(SoundEvents.BREEZE_IDLE_GROUND, 1.5f, .6f);
        if (m == WALTZ) { waltz(w, k, t); return; }
        halt();
        if (m == SWAT) { if (t != null && k < 11) face(t.position(), 10); if (k == 5) mark(w, ahead(2.6), 2.8, 8); if (k == 13) { playSound(SoundEvents.BREEZE_SHOOT, 2, .8f); sweep(w, 5, 60, 1.3, .9); dust(w, ahead(2.6), 20, 1.4); } }
        else if (m == HURL) {
            if (t != null) face(t.position(), 9);
            // A chair, a wheel and a barrel, each where somebody stands right now.
            for (int i = 0; i < 3; i++) if (k == 8 + i * 10) { playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.5f, .7f + i * .1f); int j = i; for (LivingEntity e : foes(w, 20)) { Vec3 q = e.position(); lob(w, new Vec3(q.x, floor(w, q), q.z), 2.4, 17, .8, ParticleTypes.CLOUD, at -> w.playSound(null, net.minecraft.core.BlockPos.containing(at), j == 1 ? SoundEvents.SHIELD_BREAK.value() : SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, getSoundSource(), .8f, 1.2f)); } }
        } else storm(w, k);
    }
    /** Two turns across the floor, the second wherever his partner went. */
    private void waltz(ServerLevel w, int k, LivingEntity t) {
        int u = k <= 26 ? k : k - 18;
        if (u == 1 || k == 27) hitBy.clear();
        if (u < 10 && t != null) { face(t.position(), 20); heading = look(); }
        if (k == 8 || k == 27) { heading = look(); line(w, position(), heading, 9, k == 8 ? 5 : 4); }
        if (u < 12 || u > 21 || cliff(w, position().add(heading.scale(2)))) { halt(); return; }
        if (u == 12) playSound(SoundEvents.BREEZE_JUMP, 2, .7f);
        rush(heading, .9); ram(w, hitBy, 1.15, .9); w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + .4, getZ(), 6, .8, .2, .8, .05);
    }
    private void storm(ServerLevel w, int k) {
        if (k == 1) { hurt = seen = false; way = random.nextDouble() * Math.PI * 2; eye = position(); playSound(SoundEvents.BREEZE_INHALE, 4, .5f); }
        // The eye starts at his feet and then goes for a walk round him.
        if (k > BLOWS - 10 && k < CALM) { way += .024 + .01 * Math.sin(k * .1); double r = Math.min(5, (k - BLOWS + 10) * .11); Vec3 q = position().add(Math.cos(way) * r, 0, Math.sin(way) * r); eye = new Vec3(q.x, floor(w, q), q.z); }
        if (k < CALM && k % 4 == 1) SpellFx.spawn(w, eye.add(0, .12, 0), SpellFx.RING, 0xa8f0ff, (float) WIDE, 6, null, 0, Vfx.Theme.WIND);
        if (k < CALM && k % 2 == 0) for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5 + k * .08; w.sendParticles(ParticleTypes.END_ROD, eye.x + Math.cos(a) * WIDE, eye.y + .2, eye.z + Math.sin(a) * WIDE, 1, 0, .05, 0, 0); }
        if (k == BLOWS) { playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 4, .5f); shake(w, 2, 0xd0d8dc); }
        if (k < BLOWS || k >= CALM) { if (k == CALM && seen && !hurt) { clock = tickCount + NEXT; stun(110); } return; }
        for (int i = 0; i < 16; i++) { double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 12; w.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(a) * r, getY() + random.nextDouble() * 3, getZ() + Math.sin(a) * r, 0, -Math.sin(a), 0, Math.cos(a), .7); }
        if (k % 14 == 0) playSound(SoundEvents.ELYTRA_FLYING, .8f, 1.4f);
        for (LivingEntity e : foes(w, FAR)) {
            seen = true; Vec3 d = e.position().subtract(eye); if (d.horizontalDistance() < WIDE + .4) continue;
            // The wind turns with him, and everybody outside the eye with it: across, never away from the eye.
            if (k % 2 == 0) { Vec3 c = e.position().subtract(position()).multiply(1, 0, 1).normalize(); shove(e, new Vec3(-c.z * .05, 0, c.x * .05)); }
            if ((k - BLOWS) % GUST == GUST - 1 && harm(w, e, .55, Element.WIND)) hurt = true;
        }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == EYE) clock = tickCount + NEXT; }
    @Override protected void always(ServerLevel w) {
        if (now() != EYE || ticksIn() >= CALM) { gauge(null, 0, null); return; } int k = ticksIn();
        if (k < BLOWS) gauge("A storm! Run into his eye!", 1 - k / (double) BLOWS, BossEvent.BossBarColor.YELLOW); else gauge("Stay in the eye!", 1 - (k - BLOWS) / (double) (CALM - BLOWS), BossEvent.BossBarColor.BLUE);
    }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 120; }
    @Override protected void restart(ServerLevel w) { clock = 0; }
    @Override protected void arriving(ServerLevel w, int k) { if (k == 1) playSound(SoundEvents.BREEZE_INHALE, 3, .5f); w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + k * .1, getZ(), 6, .6 + k * .03, .2, .6 + k * .03, .08); }
}
