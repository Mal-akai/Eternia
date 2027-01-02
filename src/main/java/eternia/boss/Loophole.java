package eternia.boss;

import eternia.power.Element;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A lawyer from the void with a hole where his stomach should be. What no other beast does: he leaves two holes in the world that are
 * one. Whatever goes into the blue one comes out of the orange one behind him, his own beam too, and you. PROVISIONAL BALANCE.
 */
public final class Loophole extends Boss {
    static final Move CLAUSE = new Move("clause", 26), CASEFILE = new Move("casefile", 30), BEAM = new Move("beam", 60), PAPERWORK = new Move("paperwork", 40), WAYOUT = new Move("wayout", 30);
    private static final List<Move> MOVES = List.of(CLAUSE, CASEFILE, BEAM, PAPERWORK, WAYOUT);
    /** When the beam comes and goes, how far it reaches, what gets through his objections, and for how long a step through a hole helps. */
    static final int FROM = 22, UNTIL = 46, AHEAD = 90; static final double REACH = 22, OBJECTS = .7;
    private int next, through; private double aim; private Prop in, out; private final Map<UUID, Integer> stepped = new HashMap<>(), ahead = new HashMap<>();

    public Loophole(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.8; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .26; }
    @Override protected int rest() { return share() < .5 ? 8 : 13; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 90; }
    @Override protected void restart(ServerLevel w) { stepped.clear(); ahead.clear(); in = out = null; }
    @Override protected boolean touched(ServerLevel w, Prop prop, LivingEntity by) { return true; }
    Prop in() { return in; } Prop out() { return out; }
    boolean ahead(LivingEntity e) { return ahead.getOrDefault(e.getUUID(), 0) > tickCount; }
    /** The blue hole beside the line to his target, the orange one behind him. */
    void holes(ServerLevel w, LivingEntity t) {
        for (Prop p : props(w)) p.discard(); in = out = null; Vec3 d = t.position().subtract(position()).multiply(1, 0, 1); d = d.lengthSqr() < .01 ? look() : d.normalize(); int side = random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < 6 && in == null; i++) { Vec3 at = position().add(d.yRot(side * (i % 2 == 0 ? 1 : -1) * (.75f - i * .08f)).scale(5.5 - i * .4)); double y = Place.search(w, at, 2, 3); if (!Double.isNaN(y)) in = prop(w, DeepBosses.WAY_IN, new Vec3(at.x, y, at.z)); }
        for (int i = 0; i < 6 && out == null; i++) { Vec3 at = position().add(d.yRot((i % 2 == 0 ? 1 : -1) * i * .35f).scale(-4 + i * .3)); double y = Place.search(w, at, 2, 3); if (!Double.isNaN(y)) out = prop(w, DeepBosses.WAY_OUT, new Vec3(at.x, y, at.z)); }
        for (Prop p : new Prop[]{in, out}) if (p != null) { Vec3 v = position().subtract(p.position()); p.glide(p.position(), (float) Math.toDegrees(Math.atan2(v.z, v.x)) - 90); w.playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_FRAME_FILL, getSoundSource(), 2, .7f); }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { if (stunned()) return amount; return source.getEntity() instanceof LivingEntity by && ahead(by) ? amount * 1.3f : (float) (amount * OBJECTS); }
    @Override protected void always(ServerLevel w) {
        if (in != null && (in.isRemoved() || out == null || out.isRemoved())) in = null;
        if (in != null) for (LivingEntity e : foes(w, 30)) for (Prop from : new Prop[]{in, out}) if (tickCount - stepped.getOrDefault(e.getUUID(), -99) > 25 && Math.abs(e.getY() - from.getY()) < 1.6 && e.position().subtract(from.position()).horizontalDistance() < .9) {
            Prop to = from == in ? out : in; Vec3 d = position().subtract(to.position()).multiply(1, 0, 1); d = d.lengthSqr() < .01 ? look() : d.normalize(); Vec3 at = to.position().add(d.scale(1.1)); stepped.put(e.getUUID(), tickCount); ahead.put(e.getUUID(), tickCount + AHEAD); float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
            e.teleportTo(at.x, to.getY() + .1, at.z); e.setYRot(yaw); if (e instanceof ServerPlayer p) { p.connection.teleport(at.x, to.getY() + .1, at.z, yaw, p.getXRot()); DeepGear.tell(p, "**Round the back!** Your hits do more for 4 seconds"); } w.playSound(null, to.blockPosition(), SoundEvents.PLAYER_TELEPORT, getSoundSource(), 1.5f, 1.3f); break;
        }
        gauge(getTarget() == null || stunned() ? null : now() == BEAM ? "Get the blue hole between you and his beam!" : in != null ? "Blue goes in, orange comes out behind him" : "He objects to most of your hits", now() == BEAM ? Math.max(0, 1 - ticksIn() / (double) UNTIL) : 1, now() == BEAM ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (tickCount > next && dist < 18) { next = tickCount + (share() < .5 ? 210 : 280); return BEAM; }
        if (up > 4 || dist > 9) return dist < 20 ? roll < 60 ? PAPERWORK : WAYOUT : null; if (dist > 4.6) return roll < 40 ? PAPERWORK : roll < 55 ? WAYOUT : null;
        return roll < 42 ? CLAUSE : roll < 74 ? CASEFILE : roll < 88 ? WAYOUT : PAPERWORK;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == CLAUSE) { if (k < 8 && t != null) face(t.position(), 16); if (k == 2) mark(w, position().add(look().scale(2.6)), 2.6, 9); if (k == 11) { sweep(w, 5, 70, 1.4, .7); playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .7f); } }
        else if (m == CASEFILE) { if (k < 9 && t != null) face(t.position(), 13); if (k == 4) mark(w, position().add(look().scale(3)), 2.3, 11); if (k == 15) { Vec3 at = position().add(look().scale(3)); for (LivingEntity e : foes(w, 8)) if (e.position().distanceTo(at) < 2.6) crush(w, e, 1.7, .9); dust(w, at, 60, 1); playSound(SoundEvents.MACE_SMASH_GROUND, 2, .6f); } }
        else if (m == PAPERWORK) { if (t != null) face(t.position(), 8); if (k >= 10 && k <= 28 && k % 3 == 1 && t != null) { Vec3 at = k % 2 == 0 ? t.position().add(t.getKnownMovement().multiply(7, 0, 7)) : t.position().add(scatter(5)); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.5, 15, .9, ParticleTypes.WHITE_ASH, null); playSound(SoundEvents.BOOK_PAGE_TURN, 2, .8f); } }
        else if (m == WAYOUT) {
            if (k == 4) playSound(SoundEvents.ENDERMAN_TELEPORT, 2, .6f); if (k == 11 && t != null) { Vec3 back = Vec3.directionFromRotation(0, t.getYRot()).scale(-3.2); double y = Place.search(w, t.position().add(back), 2, 3); if (!Double.isNaN(y)) snapTo(t.getX() + back.x, y, t.getZ() + back.z, getYRot(), 0); mark(w, position(), 3, 9); face(t.position(), 180); }
            if (k == 21) { strike(w, position(), 3, 1.2, .8); w.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.5, getZ(), 80, 1.2, 1, 1.2, .2); playSound(SoundEvents.ENDERMAN_TELEPORT, 2, .9f); }
        } else if (m == BEAM) {
            if (k == 1 && t != null) { holes(w, t); through = 0; playSound(SoundEvents.BEACON_POWER_SELECT, 3, .6f); for (LivingEntity e : foes(w, 24)) if (e instanceof ServerPlayer p) DeepGear.tell(p, "**Get behind the blue hole!**"); }
            if (k < FROM - 4 && t != null) face(t.position(), 12); else if (t != null) face(t.position(), 2.6f);
            if (k == FROM - 4) line(w, position(), look(), REACH, 4);
            if (k >= FROM && k <= UNTIL) {
                Vec3 d = look(), eye = position().add(0, 2.3, 0); double far = REACH; boolean into = false;
                if (in != null) { Vec3 v = in.position().subtract(position()).multiply(1, 0, 1); double along = v.dot(d); if (along > 0 && along < REACH && v.subtract(d.scale(along)).length() < 1.35) { far = along; into = true; } }
                for (double s = 1; s < far; s += .8) { Vec3 q = eye.add(d.scale(s)).add(0, -Math.min(1.1, s * .2), 0); w.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, .05, .05, .05, 0); } if (k % 4 == 0) playSound(SoundEvents.GUARDIAN_ATTACK, 2, 1.4f);
                if (k % 10 == 4) { double end = far; for (LivingEntity e : along(w, position(), d, far, .9)) if (e.position().subtract(position()).horizontalDistance() < end) harm(w, e, 1.2, Element.SPACE); }
                if (into) { Vec3 o = out.position().add(0, 1.3, 0), back = position().add(0, 1.6, 0).subtract(o); for (int s = 0; s < 6; s++) { Vec3 q = o.add(back.scale(s / 6.)); w.sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 1, .05, .05, .05, 0); } if (++through == 6) later(1, () -> { playSound(SoundEvents.ENDERMAN_SCREAM, 3, .7f); w.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 2, getZ(), 6, .8, .8, .8, 0); for (Prop p : props(w)) p.discard(); in = out = null; stun(130); }); }
            }
        }
    }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENDERMAN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENDERMAN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDERMAN_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
