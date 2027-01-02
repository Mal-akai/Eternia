package eternia.boss;

import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * A king who sang, and has been on tour for three thousand years. What no other beast does: he ties himself to his audience
 * with his own bandages, and whoever runs once all the way round him winds him up in them.
 */
public final class WrapStar extends Boss {
    private static final Move MIC = new Move("mic", 28), DROP = new Move("drop", 40), BEETLES = new Move("beetles", 40), ENCORE = new Move("encore", 160);
    private static final List<Move> MOVES = List.of(MIC, DROP, BEETLES, ENCORE);
    /** Ticks: when the bandages fly and when he pulls, between two encores. Blocks: how long a bandage is. */
    static final int THROW = 22, PULL = 150, NEXT = 340; static final double LONG = 13;

    private int clock; private final Map<UUID, double[]> tied = new HashMap<>(); private double best;

    public WrapStar(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.4; }
    @Override protected double pace() { return .21; }
    double turned() { return best; }
    int ticksInTest() { return ticksIn(); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > clock && dist < LONG - 2) return ENCORE;
        if (dist > near() + 1.5 || up > 2.5) return dist < 14 && random.nextInt(3) > 0 ? BEETLES : null;
        return switch (random.nextInt(5)) { case 0 -> BEETLES; case 1, 2 -> DROP; default -> MIC; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == MIC) {
            if (t != null && k < 12) face(t.position(), 10); if (k == 4) mark(w, position(), 5, 11);
            if (k == 15) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .6f); sweep(w, 5.5, 110, 1.35, .7); }
        } else if (m == DROP) {
            if (t != null && k < 14) face(t.position(), 8); if (k == 8) mark(w, ahead(2), 3.2, 13);
            if (k == 21) { Vec3 q = ahead(2); playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.6f, 1.3f); shake(w, 2, 0xffd870); strike(w, q, 3.2, 1.4, .8); dust(w, q, 30, 1.6); ring(q, .46, 13, .9, ParticleTypes.NOTE); }
        } else if (m == BEETLES) {
            if (t != null && k < 12) face(t.position(), 10);
            // Three rows of them, and each runs on to where it was sent.
            for (int i = 0; i < 3; i++) { Vec3 d = look().yRot((float) Math.toRadians((i - 1) * 22)); if (k == 12) line(w, position(), d, 14, 10); if (k >= 22 && k < 36) { Vec3 q = position().add(d.scale(k - 21)); q = new Vec3(q.x, floor(w, q), q.z); dust(w, q, 10, .5); w.sendParticles(ParticleTypes.CRIT, q.x, q.y + .2, q.z, 6, .4, .1, .4, .1); if (i == 0) playSound(SoundEvents.SILVERFISH_STEP, 2, .8f); strike(w, q, 1.2, .9, .3); } }
        } else encore(w, k, t);
    }
    private void encore(ServerLevel w, int k, LivingEntity t) {
        if (k == 1) { tied.clear(); best = 0; playSound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 4, .6f); }
        if (k < THROW) { if (t != null) face(t.position(), 8); if (k == 6) for (LivingEntity e : foes(w, LONG)) { Vec3 d = e.position().subtract(position()).multiply(1, 0, 1); line(w, position().add(0, 1, 0), d.normalize(), d.length(), THROW - 6); } return; }
        if (k == THROW) { playSound(SoundEvents.WOOL_BREAK, 3, .6f); for (LivingEntity e : foes(w, LONG)) tied.put(e.getUUID(), new double[]{angle(e), 0}); }
        if (k > PULL) return;
        if (k % 20 == 0) playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 2, .7f + (k / 20 % 4) * .15f);
        for (LivingEntity e : foes(w, LONG + 12)) {
            double[] v = tied.get(e.getUUID()); if (v == null) continue;
            double now = angle(e), step = Math.IEEEremainder(now - v[0], Math.PI * 2); v[0] = now; v[1] += step; best = Math.max(best, Math.abs(v[1]) / (Math.PI * 2));
            Vec3 from = position().add(0, 2.2, 0), to = e.position().add(0, e.getBbHeight() * .5, 0), d = to.subtract(from);
            if (k % 3 == 0) SpellFx.spawn(w, from, SpellFx.CORD, 0xf0e0b8, .14f, 4, d.normalize(), (float) d.length(), Vfx.Theme.PHYSICAL);
            // The cloth gives a little and then it doesn't.
            if (d.horizontalDistance() > LONG - 3) shove(e, d.multiply(1, 0, 1).normalize().scale(-.18));
        }
        if (k % 2 == 0) for (int i = 0; i < 3; i++) { double y = .8 + best * 3.2 * (i + 1) / 3, a = k * .5 + i * 2; w.sendParticles(ParticleTypes.WHITE_ASH, getX() + Math.cos(a) * 1.4, getY() + y, getZ() + Math.sin(a) * 1.4, 3, .1, .1, .1, 0); }
        // Below half his health there are beetles on the dance floor.
        if (share() < .5f && k % 36 == 0) for (LivingEntity e : foes(w, LONG)) { Vec3 q = e.position(); lob(w, new Vec3(q.x, floor(w, q), q.z), 2, 20, .7, ParticleTypes.CRIT, at -> dust(w, at, 16, 1)); }
        gauge("Run round him: " + Math.min(100, (int) (best * 100)) + "%", Math.min(1, best), BossEvent.BossBarColor.YELLOW);
        if (best >= 1) { playSound(SoundEvents.WOOL_PLACE, 4, .6f); playSound(SoundEvents.PLAYER_LEVELUP, 2, .6f); w.sendParticles(ParticleTypes.POOF, getX(), getY() + 2, getZ(), 40, 1, 1.4, 1, .05); tied.clear(); stun(112); return; }
        if (k == PULL) { playSound(SoundEvents.CHAIN_PLACE, 3, .6f); playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.5f, 1.4f); for (LivingEntity e : foes(w, LONG + 12)) if (tied.containsKey(e.getUUID())) { shove(e, position().subtract(e.position()).multiply(1, 0, 1).normalize().scale(1.1).add(0, .35, 0)); hit(w, e, 1.7, 0); } tied.clear(); }
    }
    private double angle(LivingEntity e) { return Math.atan2(e.getZ() - getZ(), e.getX() - getX()); }
    @Override protected void ended(ServerLevel w, Move m) { if (m == ENCORE) { clock = tickCount + NEXT; tied.clear(); } }
    @Override protected void begun(ServerLevel w, LivingEntity by) { clock = tickCount + 120; }
    @Override protected void restart(ServerLevel w) { clock = 0; tied.clear(); best = 0; }
}
