package eternia.boss;

import eternia.model.Pose;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * Coo d'État, the pigeon who took the crown. What no other beast does: it has a court that takes its blows, one pigeon for
 * each, and it can be bribed. Bread or seeds on the ground bring king and court down to eat, and nobody guards him then.
 */
public final class PigeonKing extends Boss {
    private static final Move PECK = new Move("peck", 30), GUST = new Move("gust", 56), COO = new Move("coo", 32), TAKEOFF = new Move("takeoff", 24), SOAR = new Move("soar", 110), DIVE = new Move("dive", 40), FEAST = new Move("feast", 100);
    private static final List<Move> MOVES = List.of(PECK, GUST, COO, TAKEOFF, SOAR, DIVE, FEAST);
    /** Pigeons at court, ticks until a lost one is replaced, and ticks he stays full after a meal. */
    static final int COURT = 8, RECRUIT = 70, FULL = 500;

    private int recruit, hungry, flown; private ItemEntity meal; private Vec3 aim = Vec3.ZERO; private final Set<UUID> hitBy = new HashSet<>();

    public PigeonKing(EntityType<? extends Boss> type, Level level) { super(type, level); state(COURT); }
    @Override protected List<Move> moves() { return MOVES; }
    int court() { return state(); }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned()) return amount;
        if (now() == FEAST) return amount * 1.5f;
        if (state() <= 0 || amount < 1) return amount;
        if (source.getEntity() instanceof LivingEntity by) setLastHurtByMob(by);
        state(state() - 1); recruit = tickCount + RECRUIT; playSound(SoundEvents.PARROT_HURT, 1.6f, 1.2f);
        w.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.FEATHER))), getX(), getY() + 2.4, getZ(), 12, .8, .5, .8, .1);
        return 0;
    }
    static boolean crumbs(ItemStack s) { return s.is(Items.BREAD) || s.is(Tags.Items.SEEDS) || s.is(Items.COOKIE) || s.is(Items.WHEAT); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (meal != null) return null;
        if (tickCount > flown && (dist > 8 || up > 3 || random.nextInt(4) == 0)) return TAKEOFF;
        if (dist > near() + 5) return null;
        if (dist > near() + 1) return random.nextInt(3) == 0 ? GUST : random.nextInt(3) == 0 ? COO : null;
        return switch (random.nextInt(5)) { case 0 -> GUST; case 1 -> COO; default -> PECK; };
    }
    @Override protected void fight(ServerLevel w, LivingEntity t) {
        if (meal != null) {
            if (!meal.isAlive()) { meal = null; return; }
            if (meal.position().subtract(position()).horizontalDistance() > getBbWidth() * .5 + 1) { step(w, meal.position(), .34); return; }
            meal.getItem().shrink(1); if (meal.getItem().isEmpty()) meal.discard(); meal = null; begin(FEAST); return;
        }
        super.fight(w, t);
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        boolean up = m == SOAR || m == DIVE; if (!up) halt();
        if (m == PECK) { if (t != null && k != 10 && k != 20) face(t.position(), 9); if (k == 10 || k == 20) { playSound(SoundEvents.PARROT_IMITATE_VINDICATOR, 1.2f, .7f); sweep(w, 4.2, 45, .8, .3); } }
        else if (m == GUST) {
            if (t != null && k < 14) face(t.position(), 9);
            if (k >= 16 && k < 48) {
                if (k % 8 == 0) playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.6f, .8f);
                Vec3 look = look(); for (int i = 0; i < 5; i++) { Vec3 q = ahead(1.5 + random.nextDouble() * 9).add(scatter(2)); w.sendParticles(ParticleTypes.CLOUD, q.x, getY() + .6 + random.nextDouble() * 1.6, q.z, 0, look.x, .05, look.z, .5); }
                for (LivingEntity e : foes(w, 12)) { Vec3 to = e.position().subtract(position()).multiply(1, 0, 1); double d = to.length(); if (d > 12 || to.normalize().dot(look) < .6) continue; shove(e, look.scale(.17)); if (k % 12 == 0) harm(w, e, .25, eternia.power.Element.WIND); }
            }
        } else if (m == COO) { if (k == 2) playSound(SoundEvents.PARROT_AMBIENT, 2.5f, .4f); if (k == 18) { ring(position(), .38, 13, .8, ParticleTypes.NOTE); later(9, () -> ring(position(), .38, 13, .8, ParticleTypes.NOTE)); playSound(SoundEvents.PARROT_AMBIENT, 3, .3f); } }
        else if (m == TAKEOFF) { if (k > 10) { setDeltaMovement(0, .55, 0); if (k % 4 == 0) playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.6f, 1); } }
        else if (m == SOAR) soar(w, k, t);
        else if (m == DIVE) dive(w, k);
        else if (m == FEAST) { if (k % 8 == 0) { playSound(SoundEvents.GENERIC_EAT.value(), 1.6f, .8f); Vec3 q = ahead(1.6); w.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(new ItemStack(Items.BREAD))), q.x, q.y + .3, q.z, 8, .3, .1, .3, .05); } }
    }
    /** Rings over their heads and lets go of what pigeons let go of. */
    private void soar(ServerLevel w, int k, LivingEntity t) {
        if (t == null) { begin(NONE); return; }
        double a = k * .07; Vec3 to = t.position().add(Math.cos(a) * 6, 8, Math.sin(a) * 6), by = to.subtract(position()); face(t.position(), 12);
        setDeltaMovement(by.length() > .5 ? by.normalize().scale(Math.min(.5, by.length() * .2)) : Vec3.ZERO);
        if (k % 10 == 0) playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.4f, 1.2f);
        if (k > 12 && k % 13 == 0) for (LivingEntity e : foes(w, 24)) { Vec3 at = e.position().add(scatter(1.2)); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.9, 20, .7, ParticleTypes.ITEM_SNOWBALL, q -> playSound(SoundEvents.SLIME_BLOCK_PLACE, 1.5f, .8f)); }
    }
    private void dive(ServerLevel w, int k) {
        if (k == 1) hitBy.clear();
        if (k < 12) { setDeltaMovement(getDeltaMovement().scale(.6)); return; }
        Vec3 by = aim.subtract(position()); face(aim, 20);
        if (by.length() < 1.2 || onGround() || k > 36) { dust(w, position(), 40, 1.4); strike(w, position(), 2.6, 1.2, .7); playSound(SoundEvents.GENERIC_EXPLODE.value(), .5f, 1.3f); begin(NONE); wait = 30; return; }
        setDeltaMovement(by.normalize().scale(Math.min(1.1, by.length()))); ram(w, hitBy, 1.2, .8);
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == TAKEOFF) { flown = tickCount + 420; begin(SOAR); }
        else if (m == SOAR && getTarget() != null) { Vec3 at = getTarget().position(); aim = new Vec3(at.x, floor(w, at), at.z); mark(w, aim, 2.6, 20); playSound(SoundEvents.PARROT_IMITATE_PHANTOM, 2.5f, .6f); begin(DIVE); }
        else if (m == FEAST) hungry = tickCount + FULL;
    }
    @Override protected void always(ServerLevel w) {
        setNoGravity(now() == SOAR || now() == DIVE || now() == TAKEOFF);
        if (state() < COURT && tickCount >= recruit) { state(state() + 1); recruit = tickCount + (getTarget() == null ? 10 : RECRUIT); }
        boolean full = tickCount < hungry;
        if (tickCount % 10 == 0 && !full && meal == null && getTarget() != null && !stunned()) {
            double near = 14 * 14; for (ItemEntity e : w.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(14, 14, 14), e -> e.onGround() && crumbs(e.getItem()))) if (e.distanceToSqr(this) < near) { near = e.distanceToSqr(this); meal = e; }
            if (meal != null) { playSound(SoundEvents.PARROT_AMBIENT, 3, .7f); if (now() == SOAR) begin(NONE); }
        }
        if (getTarget() == null) gauge(null, 0, null);
        else if (now() == FEAST) gauge("They are eating! Nobody guards him", 1, BossEvent.BossBarColor.GREEN);
        else gauge("Royal guard: " + state() + (full ? ". He is full" : ". Pigeons love bread and seeds"), state() / (double) COURT, BossEvent.BossBarColor.WHITE);
    }
    @Override protected void restart(ServerLevel w) { state(COURT); meal = null; hungry = flown = 0; }
    @Override protected void arriving(ServerLevel w, int k) { if (k % 3 == 0) w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + .4, getZ(), 6, 1.6, .2, 1.6, .05); if (k % 8 == 1) playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.6f, 1); }
    @Override protected boolean catchUp(ServerLevel w, LivingEntity t) { begin(TAKEOFF); return true; }
    @Override protected void tickDeath() { setNoGravity(false); super.tickDeath(); }
    @Override public void bend(Pose pose, float partial) {
        int f = pose.bone("flock"); if (f >= 0) pose.setRotY(f, pose.rotY(f) + (tickCount + partial) * .07f);
        for (int i = 0; i < COURT; i++) { int b = pose.bone("pg" + i); if (b >= 0 && i >= state()) pose.setScale(b, 0, 0, 0); }
    }
}
