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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Bill, a pelican who delivers. What no other beast does: he plays tennis. His parcels follow whoever they are for, and a
 * well timed blow sends them back. Three refused parcels in a row are more than a postman can take.
 */
public final class PostBill extends Boss {
    private static final Move JAB = new Move("jab", 24), SCOOP = new Move("scoop", 34), MAIL = new Move("mail", 92), STAMP = new Move("stamp", 34), FLAP = new Move("flap", 44);
    private static final List<Move> MOVES = List.of(JAB, SCOOP, MAIL, STAMP, FLAP);
    /** Parcels in a round, ticks between two rounds, ticks a parcel flies at most, how fast, and what one does to him. */
    static final int ROUND = 3, NEXT = 260, FLIES = 90; static final double SPEED = .34; static final float REFUSED = 9;

    private static final class Mail { Prop p; UUID to; int age; boolean back; Vec3 at; }
    private final Map<UUID, Mail> mail = new HashMap<>(); private int round, returned; private Vec3 to = Vec3.ZERO;

    public PostBill(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    int returned() { return returned; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > round && mail.isEmpty() && dist < 18) return MAIL;
        if (dist > 6 || up > 3) return up < 4 && random.nextInt(3) > 0 ? STAMP : null;
        if (dist > near() + 1.2) return random.nextInt(3) == 0 ? STAMP : null;
        return switch (random.nextInt(6)) { case 0 -> STAMP; case 1 -> FLAP; case 2, 3 -> SCOOP; default -> JAB; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != STAMP) halt();
        if (m == JAB) { if (t != null && k < 8) face(t.position(), 9); if (k == 11) { playSound(SoundEvents.PARROT_IMITATE_VINDICATOR, 1.4f, .6f); sweep(w, 5, 32, 1.2, .4); } }
        else if (m == SCOOP) { if (t != null && k < 12) face(t.position(), 8); if (k == 17) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .5f); sweep(w, 4.8, 55, 1.15, 1.3); } }
        else if (m == FLAP) {
            if (t != null && k < 10) face(t.position(), 9);
            if (k >= 10 && k < 34) { if (k % 7 == 0) playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.6f, .9f); Vec3 look = look(); for (int i = 0; i < 5; i++) { Vec3 q = ahead(1.5 + random.nextDouble() * 8).add(scatter(2)); w.sendParticles(i == 0 ? ParticleTypes.SPLASH : ParticleTypes.CLOUD, q.x, getY() + .6 + random.nextDouble() * 1.6, q.z, 0, look.x, .05, look.z, .5); } if (k % 8 == 2) for (LivingEntity e : foes(w, 9)) { Vec3 by = e.position().subtract(position()).multiply(1, 0, 1); if (by.length() < 9 && by.normalize().dot(look) > .6) { shove(e, look.scale(.55)); harm(w, e, .45, Element.WIND); } } }
        } else if (m == STAMP) {
            if (k == 2 && t != null) { Vec3 at = t.position(); to = new Vec3(at.x, floor(w, at), at.z); mark(w, to, 3, 23); }
            if (k < 10) { halt(); face(to, 20); }
            if (k == 10) { Vec3 d = to.subtract(position()); double l = Math.max(.01, d.horizontalDistance()), s = Math.min(l, 16) / l / 14; setDeltaMovement(d.x * s, .62 + Math.max(0, d.y) * .05, d.z * s); playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.4f, .8f); }
            if (k >= 24) halt();
            if (k == 25) { strike(w, position(), 3, 1.3, .6); dust(w, position(), 50, 1.5); shake(w, 1, 0xffd0b0); playSound(SoundEvents.ANVIL_LAND, .7f, .7f); }
        } else {
            if (t != null) face(t.position(), 6);
            if (k == 1) returned = 0;
            if (k == 14 || k == 38 || k == 62) post(w, t);
        }
    }
    private void post(ServerLevel w, LivingEntity t) {
        if (t == null) return; var all = foes(w, 26); LivingEntity who = all.isEmpty() ? t : all.get(random.nextInt(all.size())); Vec3 at = ahead(2.2).add(0, 1.4, 0);
        Prop p = prop(w, HighBosses.PARCEL, at); if (p == null) return; p.setNoGravity(true); p.noPhysics = true; Mail x = new Mail(); x.p = p; x.to = who.getUUID(); x.at = at; mail.put(p.getUUID(), x); playSound(SoundEvents.LLAMA_SPIT, 2, .7f);
    }
    /** Flies every parcel a step further. */
    private void fly(ServerLevel w) {
        for (Mail x : List.copyOf(mail.values())) {
            LivingEntity who = x.back ? this : w.getEntity(x.to) instanceof LivingEntity e && fair(e) ? e : null;
            if (who == null || ++x.age > FLIES) { burst(w, x, false); continue; }
            Vec3 goal = who.position().add(0, x.back ? 1.8 : .5, 0), d = goal.subtract(x.at); double step = x.back ? .9 : SPEED;
            if (d.length() < (x.back ? 1.6 : .9 + who.getBbWidth() * .5)) { burst(w, x, true); continue; }
            x.at = x.at.add(d.normalize().scale(Math.min(step, d.length()))); x.p.setPos(x.at.x, x.at.y, x.at.z); x.p.needsSync = true; w.sendParticles(ParticleTypes.SMOKE, x.at.x, x.at.y + 1, x.at.z, 1, .05, .05, .05, 0);
        }
    }
    private void burst(ServerLevel w, Mail x, boolean there) {
        mail.remove(x.p.getUUID()); x.p.discard(); w.sendParticles(ParticleTypes.EXPLOSION, x.at.x, x.at.y + .5, x.at.z, 2, .3, .3, .3, 0); w.sendParticles(ParticleTypes.POOF, x.at.x, x.at.y + .5, x.at.z, 16, .4, .4, .4, .1); w.playSound(null, net.minecraft.core.BlockPos.containing(x.at), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 1, 1.3f);
        if (!x.back) { for (LivingEntity e : foes(w, 34)) if (e.getBoundingBox().distanceToSqr(x.at) < 2 * 2) harm(w, e, 1.1, Element.FIRE); return; }
        if (!there || isDeadOrDying()) return; LivingEntity by = w.getEntity(x.to) instanceof LivingEntity e ? e : null;
        damageCooldownTime = 0; hurtServer(w, by == null ? damageSources().magic() : damageSources().indirectMagic(by, by), (float) (REFUSED * crowd())); damageCooldownTime = 0;
        if (++returned >= ROUND) { round = tickCount + NEXT; returned = 0; for (Mail m : List.copyOf(mail.values())) { mail.remove(m.p.getUUID()); m.p.discard(); } stun(100); }
    }
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) {
        Mail x = mail.remove(p.getUUID()); if (x == null || x.back) return;
        Prop again = prop(w, HighBosses.PARCEL, x.at); if (again == null) return; again.setNoGravity(true); again.noPhysics = true; again.damageCooldownTime = 1000; x.p = again; x.back = true; x.age = 0; x.to = by.getUUID(); mail.put(again.getUUID(), x);
        w.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, getSoundSource(), 1.6f, 1.2f); w.sendParticles(ParticleTypes.CRIT, x.at.x, x.at.y + .5, x.at.z, 20, .3, .3, .3, .3);
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == MAIL) round = tickCount + NEXT; }
    private void drop() { for (Mail x : mail.values()) x.p.discard(); mail.clear(); }
    @Override protected void always(ServerLevel w) {
        if (getTarget() == null) { drop(); gauge(null, 0, null); return; }
        fly(w); if (now() == MAIL || !mail.isEmpty()) gauge("Hit the parcels back! Returned: " + returned + " of " + ROUND, returned / (double) ROUND, BossEvent.BossBarColor.YELLOW); else gauge(null, 0, null);
    }
    @Override protected void begun(ServerLevel w, LivingEntity by) { round = tickCount + 100; }
    @Override protected void restart(ServerLevel w) { drop(); round = returned = 0; }
    @Override protected void arriving(ServerLevel w, int k) { if (k < 26 && k % 6 == 1) playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.6f, .9f); if (k == 25) { dust(w, position(), 50, 1.4); playSound(SoundEvents.BELL_BLOCK, 2, 1.6f); } }
}
