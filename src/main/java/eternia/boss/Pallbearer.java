package eternia.boss;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An undertaker beetle. What no other beast does: it buries its own wounds. Every eighth of its life it loses goes into a
 * grave beside the fight, and it digs that grave up again to have the life back, unless somebody smashes the grave first.
 */
public final class Pallbearer extends Boss {
    private static final Move SWIPE = new Move("swipe", 26), SLAM = new Move("slam", 38), TOSS = new Move("toss", 34), BURY = new Move("bury", 24), RISE = new Move("rise", 26), MOURN = new Move("mourn", 52);
    private static final List<Move> MOVES = List.of(SWIPE, SLAM, TOSS, BURY, RISE, MOURN);
    /** The share of its life that fills a grave, what it gets back from one, ticks until it digs one up, and how many it keeps. */
    static final float GRAVE = .125f, BACK = .1f; static final int RIPE = 240, PLOTS = 3;

    private float next = 1 - GRAVE; private int tossed, dug, under; private UUID digging;
    private final Map<UUID, Integer> ripe = new HashMap<>();

    public Pallbearer(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double range() { return 5; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (due(w) != null) return MOURN;
        if (dist > 7 || up > 3) return tickCount > dug && random.nextBoolean() ? BURY : TOSS;
        if (dist > near() + 1.2) return tickCount > tossed ? TOSS : null;
        return random.nextInt(5) < 2 ? SLAM : random.nextInt(4) == 0 && tickCount > dug ? BURY : SWIPE;
    }
    private Prop due(ServerLevel w) { for (Prop g : props(w)) if (ripe.getOrDefault(g.getUUID(), Integer.MAX_VALUE) <= tickCount) return g; return null; }

    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SWIPE) { if (k < 11 && t != null) face(t.position(), 8); if (k == 14) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, .6f); sweep(w, 4.6, 65, 1, .5); } }
        else if (m == SLAM) {
            if (k < 10 && t != null) face(t.position(), 8);
            if (k == 8) mark(w, ahead(3), 3, 13);
            if (k == 21) { Vec3 at = ahead(3); strike(w, at, 3, 1.35, .7); dust(w, at, 50, 1.6); shake(w, 1, 0xffc890); playSound(SoundEvents.ANVIL_LAND, 1, .5f); }
        } else if (m == TOSS) {
            if (k < 18 && t != null) face(t.position(), 8);
            if (k == 19) {
                tossed = tickCount + 90; playSound(SoundEvents.WITCH_THROW, 2, .5f);
                for (LivingEntity e : foes(w, 24)) { Vec3 at = e.position(); lob(w, new Vec3(at.x, floor(w, at), at.z), 2.3, 22, 1.2, ParticleTypes.SOUL, q -> playSound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.2f, .7f)); }
            }
        } else if (m == BURY) { if (k == 15) under = tickCount + 22; if (k % 3 == 0) { dust(w, position(), 24, 1.4); playSound(SoundEvents.SHOVEL_FLATTEN.value(), 1.6f, .6f); } }
        else if (m == RISE) {
            if (k == 1) mark(w, position(), 3.2, 16);
            if (k < 16 && k % 2 == 0) dust(w, position(), 14, 1.8);
            if (k == 16) { strike(w, position(), 3.2, 1.3, .5); dust(w, position(), 70, 1.8); shake(w, 1, 0xffc890); playSound(SoundEvents.GENERIC_EXPLODE.value(), .7f, .7f); }
        } else if (m == MOURN) mourn(w, k);
    }
    /** It opens a grave and takes back what is in it. Smash the grave before it is done. */
    private void mourn(ServerLevel w, int k) {
        if (k == 1) { Prop g = due(w); digging = g == null ? null : g.getUUID(); playSound(SoundEvents.SOUL_ESCAPE.value(), 2, .6f); }
        if (digging == null || !(w.getEntity(digging) instanceof Prop g) || !g.isAlive()) return;
        face(g.position(), 10); Vec3 up = position().add(0, getBbHeight() * .8, 0), from = g.position().add(0, .6, 0);
        for (int i = 0; i < 3; i++) { Vec3 q = from.lerp(up, ((k * .06) + i / 3.) % 1); w.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, q.x, q.y, q.z, 1, .08, .08, .08, 0); }
        if (k == 42) { heal(getMaxHealth() * BACK); ripe.remove(digging); w.sendParticles(ParticleTypes.SOUL, up.x, up.y, up.z, 40, 1, 1, 1, .05); playSound(SoundEvents.TOTEM_USE, .8f, .6f); g.discard(); digging = null; }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return tickCount < under && !stunned() ? 0 : amount; }

    @Override protected void ended(ServerLevel w, Move m) {
        if (m != BURY) return;
        dug = tickCount + 160; LivingEntity t = getTarget();
        if (t != null) for (int i = 0; i < 12; i++) {
            Vec3 q = t.position().add(i == 0 ? Vec3.ZERO : scatter(2.5)); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - t.getY()) < 5 && w.noCollision(this, getBoundingBox().move(q.subtract(position())).deflate(.1, 0, .1).move(0, .05, 0))) { teleportTo(q.x, q.y, q.z); break; }
        }
        begin(RISE);
    }
    @Override protected void always(ServerLevel w) {
        if (getTarget() == null) { gauge(null, 0, null); return; }
        while (share() < next && next > 0) { next -= GRAVE; if (props(w).size() < PLOTS) grave(w); }
        int first = Integer.MAX_VALUE; for (Prop g : props(w)) first = Math.min(first, ripe.getOrDefault(g.getUUID(), Integer.MAX_VALUE));
        if (now() == MOURN && digging != null) gauge("It is digging up its health! Smash the grave!", 1, BossEvent.BossBarColor.RED);
        else if (first == Integer.MAX_VALUE) gauge(null, 0, null);
        else gauge("Smash the graves, or it takes the health back", (first - tickCount) / (double) RIPE, BossEvent.BossBarColor.GREEN);
    }
    private void grave(ServerLevel w) {
        Vec3 at = position();
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = 3.5 + random.nextDouble() * 4; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (Math.abs(q.y - getY()) < 3 && w.noCollision(new net.minecraft.world.phys.AABB(q, q).inflate(.7, 0, .7).expandTowards(0, 1.6, 0).move(0, .05, 0)) && w.clip(new net.minecraft.world.level.ClipContext(getEyePosition(), q.add(0, 1, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) { at = q; break; }
        }
        Prop g = prop(w, HighBosses.GRAVE, at); if (g == null) return;
        ripe.put(g.getUUID(), tickCount + RIPE); dust(w, at, 40, .8); w.sendParticles(ParticleTypes.SOUL, at.x, at.y + .8, at.z, 14, .4, .4, .4, .03); playSound(SoundEvents.GRAVEL_BREAK, 2, .5f);
    }
    @Override protected void smashed(ServerLevel w, Prop g, LivingEntity by) {
        ripe.remove(g.getUUID()); w.sendParticles(ParticleTypes.SOUL, g.getX(), g.getY() + .8, g.getZ(), 30, .5, .5, .5, .08);
        if (now() == MOURN && g.getUUID().equals(digging)) { digging = null; stun(90); }
    }
    @Override protected void restart(ServerLevel w) { next = 1 - GRAVE; ripe.clear(); digging = null; }
}
