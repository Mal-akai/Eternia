package eternia.boss;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Night Owlbear. What no other boss does: she opens her eyes, and whoever moves is prey. Tests whether you can stand still. */
public final class Hootenanny extends Boss {
    private static final Move CLAW = new Move("claw", 24), CRASH = new Move("crash", 30), STARE = new Move("stare", 90), MOULT = new Move("moult", 32), SWOOP = new Move("swoop", 30);
    private static final List<Move> MOVES = List.of(CLAW, CRASH, STARE, MOULT, SWOOP);
    /** When her eyes are open, how far she sees, and how far in a tick is moving. */
    static final int OPEN = 26, SHUT = 84; static final double SEES = 22, STIR = .06;
    private final Map<UUID, Vec3> seen = new HashMap<>();
    private Vec3 from = Vec3.ZERO, land = Vec3.ZERO; private LivingEntity prey; private int since;

    public Hootenanny(EntityType<? extends Hootenanny> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected Component title() { return now() != STARE ? super.title() : Component.literal(ticksIn() < OPEN ? "Her eyes are opening..." : "DON'T MOVE!"); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (++since >= 5 && dist < 18) { since = 0; return STARE; }
        if (up > 3) return MOULT;
        if (dist > 9) return random.nextBoolean() ? SWOOP : MOULT;
        if (dist < 4.6) return random.nextInt(100) < 55 ? CLAW : random.nextInt(3) > 0 ? CRASH : MOULT;
        return random.nextInt(8) == 0 ? MOULT : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != SWOOP) halt();
        if (m == CLAW) { if (k < 7 && t != null) face(t.position(), 14); if (k == 12) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8f, .5f); sweep(w, 4.4, 75, 1.1, .7); } }
        else if (m == CRASH) {
            if (k < 9 && t != null) face(t.position(), 12);
            if (k == 5) mark(w, ahead(2.2), 2.8, 10);
            if (k == 15) { playSound(SoundEvents.MACE_SMASH_GROUND, 1.6f, .6f); shake(w, 1, 0xffc022); dust(w, ahead(2.2), 60, 1.6); strike(w, ahead(2.2), 2.8, 1.3, .5); ring(position(), .5, 8, .6, ParticleTypes.POOF); }
        }
        else if (m == STARE) {
            if (k == 1) { seen.clear(); playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 2, .5f); for (LivingEntity e : foes(w, SEES)) if (e instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("She is about to look. Stand still!").withStyle(net.minecraft.ChatFormatting.GOLD)); }
            if (k == OPEN - 2) { playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 3, .5f); playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 3, .6f); shake(w, 1, 0xffc022); mark(w, position(), 6, SHUT - OPEN); }
            if (k >= OPEN && k < SHUT) for (LivingEntity e : foes(w, SEES)) if (e instanceof ServerPlayer) {
                Vec3 was = seen.put(e.getUUID(), e.position()); if (was == null || was.subtract(e.position()).horizontalDistance() < STIR) continue;
                pounce(e); return;
            }
            if (k == SHUT) { playSound(SoundEvents.FOX_SLEEP, 3, .6f); stun(90); }
        }
        else if (m == MOULT) { if (t != null) face(t.position(), 10); if (k >= 8 && k <= 26 && k % 6 == 2) { playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.6f, 1.3f); for (LivingEntity e : foes(w, 24)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(k == 8 ? Vec3.ZERO : scatter(2.2)), 1.6, 18, .75, ParticleTypes.CRIT, null); } }
        else if (m == SWOOP) {
            LivingEntity at = prey != null && prey.isAlive() ? prey : t; if (k < 8 && at != null) face(at.position(), 24);
            if (k == 6) { from = position(); land = landing(w, from, at == null ? from : at.position(), 22); mark(w, land, 2.8, 12); playSound(SoundEvents.PHANTOM_SWOOP, 3, .5f); }
            if (k > 9 && k <= 18) leap(from, land, (k - 9) / 9.0, 4);
            if (k == 18) { playSound(SoundEvents.MACE_SMASH_GROUND, 1.6f, .6f); dust(w, position(), 60, 1.6); strike(w, position(), 2.8, prey != null ? 1.6 : 1.2, .8); prey = null; }
            if (k > 18) halt();
        }
    }
    private void pounce(LivingEntity e) { prey = e; if (e instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("She saw you!").withStyle(net.minecraft.ChatFormatting.RED)); playSound(SoundEvents.PHANTOM_HURT, 3, .5f); begin(SWOOP); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() == STARE && ticksIn() >= OPEN && source.getEntity() instanceof LivingEntity e && fair(e)) pounce(e);
        return amount;
    }
    @Override protected void restart(ServerLevel w) { since = 0; prey = null; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.POLAR_BEAR_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.POLAR_BEAR_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
