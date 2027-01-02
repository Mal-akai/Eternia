package eternia.boss;

import eternia.power.Element;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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

/**
 * The bat of a chapel that fell down, blind, in the bell he was born under. What no other beast does: he hunts by ear. Three
 * bells hang round him, and when he dives for the loudest of his foes, only one of those is louder.
 */
public final class DingBat extends Boss {
    private static final Move SWOOP = new Move("swoop", 26), TOLL = new Move("toll", 38), SCREECH = new Move("screech", 38), HUNT = new Move("listen", 140);
    private static final List<Move> MOVES = List.of(SWOOP, TOLL, SCREECH, HUNT);
    static final int BELLS = 3, NEXT = 300;
    /** In a hunt: the tick of the first aim, ticks between two, and from an aim to the landing. */
    static final int FIRST = 20, EVERY = 28, FALL = 20;

    private int clock; private Vec3 heading = Vec3.ZERO, from = Vec3.ZERO, land = Vec3.ZERO, rung; private boolean bait;
    private final Set<UUID> hitBy = new HashSet<>(); private final Map<UUID, Vec3> stood = new HashMap<>(); private final Map<UUID, Double> noise = new HashMap<>();

    public DingBat(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.4; }
    @Override protected double pace() { return .22; }

    private void hang(ServerLevel w, Vec3 at) { Prop p = prop(w, HighBosses.CHAPEL, at); if (p != null) { p.damageCooldownTime = 20; Vec3 d = position().subtract(at); float y = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90; p.setYRot(y); p.setYBodyRot(y); p.setYHeadRot(y); } }
    @Override protected void begun(ServerLevel w, LivingEntity by) {
        clock = tickCount + 110; double turn = random.nextDouble() * Math.PI;
        for (int i = 0; i < BELLS; i++) for (int j = 0; j < 14; j++) {
            double a = turn + i * Math.PI * 2 / BELLS + (random.nextDouble() - .5) * j * .1, r = 9 - j * .35; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (j < 13 && (Math.abs(q.y - getY()) > 3 || !w.getFluidState(net.minecraft.core.BlockPos.containing(q)).isEmpty() || !w.noCollision(new net.minecraft.world.phys.AABB(q, q).inflate(.6, 0, .6).expandTowards(0, 2, 0).move(0, .05, 0)))) continue;
            hang(w, q); dust(w, q, 14, .6); break;
        }
    }
    /** A bell can't be broken, only rung. */
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        Vec3 at = p.position(); hang(w, at); w.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, getSoundSource(), 4, 1); w.sendParticles(ParticleTypes.NOTE, at.x, at.y + 2.2, at.z, 8, .5, .3, .5, 1);
        if (now() == HUNT) { rung = at; w.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, getSoundSource(), 3, 1); }
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < 18) return HUNT;
        if (dist > near() + 1.5 || up > 2.5) return dist < 12 && random.nextInt(3) > 0 ? random.nextInt(3) == 0 ? SCREECH : SWOOP : null;
        return switch (random.nextInt(4)) { case 0 -> SCREECH; case 1 -> SWOOP; default -> TOLL; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m == HUNT) { hunt(w, k); return; }
        if (m == SWOOP) { swoop(w, k, t); return; }
        halt();
        if (m == TOLL) {
            if (t != null && k < 10) face(t.position(), 9); if (k == 4) mark(w, position(), 3.4, 12);
            if (k == 16 || k == 28) { playSound(SoundEvents.BELL_BLOCK, 3, k == 16 ? .6f : .75f); shake(w, 1, 0xffd070); if (k == 16) strike(w, position(), 3.4, 1.05, .8); ring(position(), k == 16 ? .42 : .6, 12, .85, ParticleTypes.END_ROD); }
        } else {
            if (t != null && k < 9) { face(t.position(), 10); heading = look(); }
            for (int i = 0; i < 3; i++) {
                int at = 16 + i * 6; Vec3 d = heading.yRot((float) Math.toRadians((i - 1) * 24)); if (k == at - 10) line(w, position().add(0, 1, 0), d, 13, 10);
                if (k == at) { playSound(SoundEvents.PHANTOM_DEATH, 2, 1.5f + i * .15f); for (int n = 2; n < 13; n++) { Vec3 q = position().add(d.scale(n)); w.sendParticles(ParticleTypes.NOTE, q.x, q.y + 1.2, q.z, 2, .3, .3, .3, 1); } for (LivingEntity e : along(w, position(), d, 13, 1)) harm(w, e, .95, Element.SOUND); }
            }
        }
    }
    private void swoop(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) hitBy.clear();
        if (k < 9 && t != null) { face(t.position(), 12); heading = look(); }
        if (k == 9) line(w, position(), heading, 8, 5);
        if (k < 12 || k > 19 || cliff(w, position().add(heading.scale(2)))) { halt(); return; }
        if (k == 12) playSound(SoundEvents.PHANTOM_SWOOP, 2, .7f); rush(heading, .95); ram(w, hitBy, 1.25, .7);
    }
    /** Who made the most noise lately: whoever moved the most, and a sneaking foe hardly any. */
    private LivingEntity loudest(ServerLevel w) { LivingEntity best = null; double most = -1; for (LivingEntity e : foes(w, 30)) { double n = noise.getOrDefault(e.getUUID(), 0.); if (n > most) { most = n; best = e; } } return best; }
    private void hunt(ServerLevel w, int k) {
        if (k == 1) { bait = false; stood.clear(); noise.clear(); playSound(SoundEvents.BAT_AMBIENT, 3, .5f); }
        for (LivingEntity e : foes(w, 30)) { Vec3 was = stood.put(e.getUUID(), e.position()); noise.merge(e.getUUID(), was == null ? 0 : was.distanceTo(e.position()) * (e.isShiftKeyDown() ? .3 : 1), (a, b) -> a * .85 + b); }
        int round = (k - FIRST) / EVERY, u = (k - FIRST) % EVERY; if (k < FIRST || round > 3) { halt(); return; }
        if (u == 0) {
            LivingEntity e = loudest(w); bait = rung != null; from = position(); Vec3 to = bait ? rung : e == null ? from : e.position(); rung = null;
            land = bait ? to : landing(w, from, to, 22); mark(w, land, bait ? 3.4 : 2.9, FALL); playSound(SoundEvents.BAT_TAKEOFF, 2, .6f);
        }
        if (u < 11) { halt(); face(land, 16); return; }
        if (u <= FALL) {
            leap(from, land, (u - 10) / (double) (FALL - 10), 4); if (u == 11) playSound(SoundEvents.PHANTOM_SWOOP, 2, .6f);
            if (u == FALL) {
                int n = strike(w, land, bait ? 3.4 : 2.9, bait ? 1.3 : 1.1, .7); dust(w, land, 40, 1.4); shake(w, 1, 0xffd070); playSound(SoundEvents.GENERIC_EXPLODE.value(), .7f, 1);
                if (bait) { playSound(SoundEvents.ANVIL_LAND, 2, .5f); playSound(SoundEvents.BELL_BLOCK, 4, .5f); if (n == 0) { clock = tickCount + NEXT; stun(110); } }
            }
            return;
        }
        halt();
    }
    @Override protected void ended(ServerLevel w, Move m) { rung = null; if (m == HUNT) clock = tickCount + NEXT; }
    @Override protected void always(ServerLevel w) {
        if (now() != HUNT) gauge(null, 0, null);
        else if (rung != null || bait) gauge("Get away from that bell!", 1, BossEvent.BossBarColor.RED);
        else gauge("He hears you! Ring a bell!", 1 - ticksIn() / 140., BossEvent.BossBarColor.YELLOW);
    }
    @Override protected void restart(ServerLevel w) { clock = 0; rung = null; }
    @Override protected void arriving(ServerLevel w, int k) { if (k % 12 == 1) playSound(SoundEvents.BELL_BLOCK, 3, .5f); if (k % 5 == 0) playSound(SoundEvents.PHANTOM_FLAP, 2, .7f); }
}
