package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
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
import eternia.power.Vfx;

/**
 * A cow with no patience and an hourglass to prove it. What no other beast does: your own steps are her weapon. Every spot
 * somebody stood on goes off two seconds later, so whoever dawdles or turns back is caught, and whoever keeps going is not.
 */
public final class Moomentum extends Boss {
    private static final Move GORE = new Move("gore", 24), STOMP = new Move("stomp", 34), MILK = new Move("milk", 30), PAW = new Move("paw", 22), CHARGE = new Move("charge", 30), HURRY = new Move("hurry", 120);
    private static final List<Move> MOVES = List.of(GORE, STOMP, MILK, PAW, CHARGE, HURRY);
    /** Ticks from a step to its blast, from one step to the next, when she stops counting steps, ticks between two, and how wide a blast is. */
    static final int BEHIND = 40, STEP = 8, LAST = 72, NEXT = 280; static final double WIDE = 1.7;

    private int bell; private boolean hurt, seen; private Vec3 heading = Vec3.ZERO; private final Set<UUID> hitBy = new HashSet<>(); private final Map<UUID, Integer> spared = new HashMap<>();

    public Moomentum(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > bell && dist < 16) return HURRY;
        if (dist > 6 || up > 3) return up < 2 && random.nextBoolean() ? PAW : MILK;
        if (dist > near() + 1.2) return random.nextInt(4) == 0 ? MILK : null;
        return switch (random.nextInt(6)) { case 0 -> MILK; case 1, 2 -> STOMP; default -> GORE; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != CHARGE) halt();
        if (m == GORE) { if (t != null && k < 9) face(t.position(), 9); if (k == 12) { playSound(SoundEvents.GOAT_RAM_IMPACT, 2, .6f); sweep(w, 4.6, 50, 1.15, .7); } }
        else if (m == STOMP) { if (t != null && k < 10) face(t.position(), 8); if (k == 8) mark(w, ahead(2.2), 3.2, 12); if (k == 20) { Vec3 at = ahead(2.2); strike(w, at, 3.2, 1.3, .6); dust(w, at, 50, 1.6); shake(w, 1, 0xffd8a8); playSound(SoundEvents.GENERIC_EXPLODE.value(), .6f, .8f); ring(at, .4, 9, .7, ParticleTypes.FLAME); } }
        else if (m == MILK) { if (t != null && k < 13) face(t.position(), 9); if (k == 15) { playSound(SoundEvents.LLAMA_SPIT, 2, .6f); for (LivingEntity e : foes(w, 26)) for (int i = 0; i < 3; i++) { Vec3 at = e.position().add(i == 0 ? Vec3.ZERO : scatter(4)); lob(w, new Vec3(at.x, floor(w, at), at.z), 2, 20 + i * 4, .8, ParticleTypes.SNOWFLAKE, null); } } }
        else if (m == PAW) { if (t != null && k < 16) { face(t.position(), 10); } if (k % 9 == 1) { dust(w, ahead(1.6), 14, .4); playSound(SoundEvents.GOAT_STEP, 2, .6f); } if (k == 16) { heading = look(); line(w, position(), heading, 13, 8); } }
        else if (m == CHARGE) { if (k == 1) hitBy.clear(); if (k > 22 || cliff(w, position().add(heading.scale(2.4))) || k > 4 && horizontalCollision && getDeltaMovement().horizontalDistance() < .1) { halt(); return; } rush(heading, .6); ram(w, hitBy, 1.25, 1); if (k % 3 == 0) dust(w, position(), 10, .8); }
        else hurry(w, k);
    }
    private void hurry(ServerLevel w, int k) {
        if (k == 1) { hurt = seen = false; spared.clear(); playSound(SoundEvents.BELL_BLOCK, 3, .6f); playSound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(3).value(), 2, .6f); }
        if (k % 20 == 0 && k < LAST + BEHIND) playSound(SoundEvents.BELL_BLOCK, 2, .8f);
        if (k >= 4 && k <= LAST && k % STEP == 4) for (LivingEntity e : foes(w, 20)) {
            seen = true; Vec3 at = new Vec3(e.getX(), floor(w, e.position()), e.getZ()); SpellFx.spawn(w, at.add(0, .1, 0), SpellFx.ZONE, spec().color, (float) WIDE, BEHIND, null, 0, Vfx.Theme.PHYSICAL);
            later(BEHIND, () -> {
                w.sendParticles(ParticleTypes.FLAME, at.x, at.y + .3, at.z, 26, .5, .3, .5, .07); w.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + .5, at.z, 1, 0, 0, 0, 0); dust(w, at, 14, .8); w.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), .8f, 1.5f);
                for (LivingEntity q : foes(w, 34)) if (q.position().subtract(at).horizontalDistance() < WIDE + q.getBbWidth() * .3 && Math.abs(q.getY() - at.y) < 2.5 && spared.getOrDefault(q.getUUID(), 0) <= tickCount) { spared.put(q.getUUID(), tickCount + 14); if (harm(w, q, .9, Element.FIRE)) hurt = true; }
            });
        }
        if (k == LAST + BEHIND + 2 && seen && !hurt) { bell = tickCount + NEXT; playSound(SoundEvents.GLASS_BREAK, 2, .7f); stun(100); }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == PAW) begin(CHARGE); else if (m == HURRY) bell = tickCount + NEXT; }
    @Override protected void always(ServerLevel w) { if (now() == HURRY) gauge("Hurry up! The ground blows up behind you", 1 - ticksIn() / (double) (LAST + BEHIND), BossEvent.BossBarColor.YELLOW); else gauge(null, 0, null); }
    @Override protected void begun(ServerLevel w, LivingEntity by) { bell = tickCount + 120; }
    @Override protected void restart(ServerLevel w) { bell = 0; }
    @Override protected void arriving(ServerLevel w, int k) { w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + .4, getZ(), 10, 1.2, .2, 1.2, .05); if (k % 10 == 1) playSound(SoundEvents.BELL_BLOCK, 2, .5f + k * .02f); }
}
