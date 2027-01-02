package eternia.boss;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A painter nobody bought anything from. What no other beast does: he is one colour at a time, and only those who stepped into
 * the pot of that colour can hurt him properly.
 */
public final class VanGecko extends Boss {
    private static final Move STROKE = new Move("stroke", 26), SPLATTER = new Move("splatter", 40), LICK = new Move("lick", 32), REPAINT = new Move("repaint", 36);
    private static final List<Move> MOVES = List.of(STROKE, SPLATTER, LICK, REPAINT);
    static final String[] NAMES = {"red", "blue", "yellow"}; static final int[] TINT = {0xf04434, 0x3c8cf8, 0xffd230};
    /** Ticks a colour lasts, blows in his colour that stun him, and what is left of a blow in any other. */
    static final int LASTS = 300, BLOWS = 6; static final float WRONG = .35f; private static final double WIDE = 1.7;

    private int clock, right; private final Map<UUID, Integer> wet = new HashMap<>(); private Vec3 heading = Vec3.ZERO;

    public VanGecko(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double near() { return 3.3; }
    @Override protected double pace() { return .23; }
    int colour() { return state() % 3; }
    int right() { return right; }

    private void pots(ServerLevel w) {
        for (Prop p : props(w)) p.discard(); double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 14; j++) {
            double a = turn + i * Math.PI * 2 / 3 + (random.nextDouble() - .5) * j * .1, r = 7.5 - j * .35; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z);
            if (j < 13 && (Math.abs(q.y - getY()) > 3 || !w.noCollision(new net.minecraft.world.phys.AABB(q, q).inflate(.6, 0, .6).expandTowards(0, 1.5, 0).move(0, .05, 0)))) continue;
            prop(w, HighBosses.POTS[i], q); w.sendParticles(new DustParticleOptions(TINT[i], 2), q.x, q.y + .5, q.z, 30, 1, .4, 1, 0); break;
        }
    }
    /** A pot can't be broken: it only splashes whoever struck it. */
    @Override protected void smashed(ServerLevel w, Prop p, LivingEntity by) { for (int i = 0; i < 3; i++) if (p.getType() == HighBosses.POTS[i].type().get()) { prop(w, HighBosses.POTS[i], p.position()); dip(w, by, i); } }
    private void dip(ServerLevel w, LivingEntity e, int i) {
        Integer was = wet.put(e.getUUID(), i); if (was != null && was == i) return;
        w.playSound(null, e.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, getSoundSource(), 1.5f, 1.1f); w.sendParticles(new DustParticleOptions(TINT[i], 1.6f), e.getX(), e.getY() + .6, e.getZ(), 30, .4, .6, .4, 0);
        if (e instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal(i == colour() ? "You are " + NAMES[i] + ", like him. Hit him!" : "You are " + NAMES[i] + ". He is " + NAMES[colour()] + ".").withStyle(s -> s.withColor(TINT[i]).withBold(true)));
    }
    @Override protected void always(ServerLevel w) {
        if (tickCount % 3 != 0) return; var pots = props(w); if (pots.isEmpty()) return;
        for (LivingEntity e : foes(w, 24)) {
            for (Prop p : pots) if (Math.abs(p.getY() - e.getY()) < 1.5 && p.position().subtract(e.position()).horizontalDistance() < WIDE) for (int i = 0; i < 3; i++) if (p.getType() == HighBosses.POTS[i].type().get()) dip(w, e, i);
            Integer c = wet.get(e.getUUID()); if (c != null) w.sendParticles(new DustParticleOptions(TINT[c], 1), e.getX(), e.getY() + .5, e.getZ(), 2, .25, .4, .25, 0);
        }
        w.sendParticles(new DustParticleOptions(TINT[colour()], 1.6f), getX(), getY() + 2, getZ(), 3, .9, 1.2, .9, 0);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned() || !(source.getEntity() instanceof LivingEntity by)) return amount;
        Integer c = wet.get(by.getUUID());
        if (c == null || c != colour()) { if (by instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("He is " + NAMES[colour()] + ". Step into the " + NAMES[colour()] + " paint!").withStyle(s -> s.withColor(TINT[colour()]).withBold(true))); return amount * WRONG; }
        // A hammered button paints nothing.
        if (amount >= 1 && !(by instanceof ServerPlayer p && p.getAttackStrengthScale(.5f) < .8f && source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK))) right++;
        if (right >= BLOWS) { right = 0; later(1, () -> { playSound(SoundEvents.SLIME_BLOCK_BREAK, 3, .5f); w.sendParticles(new DustParticleOptions(TINT[colour()], 3), getX(), getY() + 2, getZ(), 60, 1.2, 1.4, 1.2, 0); clock = 0; stun(100); }); }
        return amount;
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        gauge("He is " + NAMES[colour()] + ": " + right + " of " + BLOWS, right / (double) BLOWS, new BossEvent.BossBarColor[]{BossEvent.BossBarColor.RED, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.YELLOW}[colour()]);
        if (tickCount > clock) return REPAINT;
        if (dist > near() + 1.5 || up > 2.5) return dist < 13 ? random.nextInt(2) == 0 ? LICK : SPLATTER : null;
        return switch (random.nextInt(5)) { case 0 -> SPLATTER; case 1 -> LICK; default -> STROKE; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == STROKE) { if (t != null && k < 11) face(t.position(), 10); if (k == 5) mark(w, ahead(2.4), 2.7, 8); if (k == 13) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .8f); sweep(w, 4.8, 75, 1.35, .6); for (int i = 0; i < 24; i++) { Vec3 q = position().add(look().yRot((float) Math.toRadians(i * 6 - 72)).scale(3.6)); w.sendParticles(new DustParticleOptions(TINT[colour()], 2), q.x, q.y + 1, q.z, 2, .2, .3, .2, 0); } } }
        else if (m == SPLATTER) {
            if (t != null) face(t.position(), 9);
            for (int i = 0; i < 3; i++) if (k == 10 + i * 9) { playSound(SoundEvents.SLIME_JUMP, 2, .8f + i * .15f); int c = (colour() + i) % 3; for (LivingEntity e : foes(w, 18)) { Vec3 q = e.position().add(e.getKnownMovement().multiply(6, 0, 6)); lob(w, new Vec3(q.x, floor(w, q), q.z), 2.3, 17, .95, ParticleTypes.ITEM_SLIME, at -> { w.sendParticles(new DustParticleOptions(TINT[c], 2.4f), at.x, at.y + .3, at.z, 40, 1.1, .2, 1.1, 0); w.playSound(null, net.minecraft.core.BlockPos.containing(at), SoundEvents.SLIME_BLOCK_FALL, getSoundSource(), 1.5f, 1); }); } }
        } else if (m == LICK) {
            if (t != null && k < 9) { face(t.position(), 14); heading = look(); } if (k == 9) line(w, position().add(0, 1.2, 0), heading, 11, 7);
            if (k == 16) { playSound(SoundEvents.FROG_TONGUE, 3, .7f); for (LivingEntity e : along(w, position(), heading, 11, 1)) if (hit(w, e, 1.25, 0)) shove(e, position().subtract(e.position()).multiply(1, 0, 1).normalize().scale(.9).add(0, .25, 0)); }
        } else if (k == 18) {
            state((colour() + 1 + random.nextInt(2)) % 3); right = 0; clock = tickCount + (share() < .5f ? LASTS * 2 / 3 : LASTS); playSound(SoundEvents.SLIME_SQUISH, 3, .7f);
            w.sendParticles(new DustParticleOptions(TINT[colour()], 3), getX(), getY() + 2, getZ(), 70, 1.3, 1.5, 1.3, 0); mark(w, position(), 4, 10); ring(position(), .44, 9, .8, ParticleTypes.ITEM_SLIME);
            if (props(w).size() < 3 || props(w).getFirst().distanceTo(this) > 18) pots(w);
        }
    }
    @Override protected void begun(ServerLevel w, LivingEntity by) { state(random.nextInt(3)); right = 0; clock = tickCount + LASTS; pots(w); }
    @Override protected void restart(ServerLevel w) { clock = 0; right = 0; wet.clear(); }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("wear_" + colour(), ticks); }
}
