package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Cutting Garden. What no other boss does: it gets worse when you hurt it. A cut head grows back as two, unless the stump is burnt. Tests planning ahead. */
public final class Hydrangea extends Boss {
    private static final Move SNAP = new Move("snap", 42), SPRAY = new Move("spray", 44), STOMP = new Move("stomp", 36), TAIL = new Move("tail", 34), SPROUT = new Move("sprout", 30);
    private static final List<Move> MOVES = List.of(SNAP, SPRAY, STOMP, TAIL, SPROUT);
    /** How many heads it starts with and can have; the part of its health that cuts one; ticks to burn the stump; what a burnt stump costs. */
    static final int START = 3, MOST = 7, WINDOW = 110; static final float NECK = .045f, SEARED = .025f;
    private float hurt; private int stump = -1, left;

    public Hydrangea(EntityType<? extends Hydrangea> type, Level level) { super(type, level); state(0b111); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .22; }
    @Override protected float turn() { return 7; }
    @Override public float maxUpStep() { return 2; }
    private static boolean has(int s, int head) { return (s & 1 << head) != 0; }
    /** Bits 0 to 6 are its heads, bits 7 to 13 the stumps. */
    int heads() { return Integer.bitCount(state() & 127); }
    boolean open() { return stump >= 0; }

    /** Fire on it, fire in the blow, or a torch in the hand of whoever strikes. */
    static boolean burns(Boss it, DamageSource s) {
        if (it.isOnFire() || s.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) return true;
        if (!(s.getEntity() instanceof LivingEntity by)) return false;
        for (var i : new net.minecraft.world.item.ItemStack[]{by.getMainHandItem(), by.getOffhandItem()}) if (i.is(net.minecraft.world.item.Items.TORCH) || i.is(net.minecraft.world.item.Items.SOUL_TORCH) || i.is(net.minecraft.world.item.Items.FLINT_AND_STEEL) || i.is(net.minecraft.world.item.Items.CAMPFIRE) || i.is(net.minecraft.world.item.Items.LAVA_BUCKET)) return true;
        return false;
    }
    @Override protected void always(ServerLevel w) {
        gauge(getTarget() == null || stunned() ? null : open() ? "Burn the stump!" : "Heads: " + heads(), open() ? (double) left / WINDOW : 1 - hurt / (getMaxHealth() * NECK), open() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.GREEN);
        if (!open()) return;
        if (tickCount % 3 == 0) w.sendParticles(ParticleTypes.ITEM_SLIME, getX() + look().x, getY() + 3, getZ() + look().z, 5, .5, .3, .5, .02);
        if (isOnFire()) sear(w); else if (--left <= 0) regrow(w);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() == null || stunned()) return amount;
        if (open()) { if (burns(this, source)) later(1, () -> sear(w)); return amount * .6f; }
        hurt += amount; if (hurt >= getMaxHealth() * NECK && heads() > 0) later(1, () -> cut(w)); return amount;
    }
    void cut(ServerLevel w) {
        if (open() || stunned()) return; int s = state(); for (int i = MOST - 1; i >= 0; i--) if (has(s, i)) { stump = i; break; } if (stump < 0) return;
        hurt = 0; left = WINDOW; state(s & ~(1 << stump) | 1 << 7 + stump); playSound(SoundEvents.SLIME_BLOCK_BREAK, 3, .5f); playSound(SoundEvents.ENDER_DRAGON_HURT, 2, 1.3f); w.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 4, getZ(), 50, 1.2, .8, 1.2, .1);
    }
    /** That neck stays as it is. When the last one is burnt there is nothing left to bite with. */
    void sear(ServerLevel w) {
        if (!open()) return; stump = -1; clearFire(); playSound(SoundEvents.FIRE_EXTINGUISH, 3, .6f); w.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 3, getZ(), 50, .6, .5, .6, .03); w.sendParticles(ParticleTypes.FLAME, getX(), getY() + 3, getZ(), 40, .6, .5, .6, .05);
        hurtServer(w, w.damageSources().magic(), getMaxHealth() * SEARED); if (heads() == 0) stun(130);
    }
    /** Two for one. */
    void regrow(ServerLevel w) {
        int s = state() & ~(1 << 7 + stump) | 1 << stump, grown = 1; stump = -1; for (int i = 0; i < MOST && grown < 2; i++) if (!has(s, i)) { s = s & ~(1 << 7 + i) | 1 << i; grown++; } state(s);
        playSound(SoundEvents.BONE_MEAL_USE, 3, .5f); playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1.4f); w.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 4, getZ(), 60, 1.6, .8, 1.6, 0); if (now() == NONE) begin(SPROUT);
    }
    /** Down and up again with three fresh ones. */
    @Override protected void ended(ServerLevel w, Move m) { if (m == STUNNED && heads() == 0) { state(0b111); hurt = 0; begin(SPROUT); } }
    @Override public void bend(eternia.model.Pose pose, float partial) { int s = state(); for (int i = 0; i < MOST; i++) { int b = pose.bone("neck" + i); if (b >= 0 && !has(s, i)) pose.setScale(b, 0, 0, 0); b = pose.bone("stump" + i); if (b >= 0 && (has(s, i) || i >= START && !has(s, 7 + i))) pose.setScale(b, 0, 0, 0); } }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); double behind = t.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look());
        if (dist < 7 && behind < -.2) return TAIL;
        if (dist < 7) return roll < 56 ? SNAP : roll < 80 ? STOMP : SPRAY;
        return dist < 13 ? roll < 60 ? SPRAY : SNAP : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt(); if (t != null && (k < 10 || m == SNAP)) face(t.position(), m == SNAP ? 3 : 8); int n = heads();
        if (m == SNAP) { if (k >= 4 && (k - 4) % 3 == 0 && (k - 4) / 3 < n) for (LivingEntity e : foes(w, 11)) if (e == t || k == 4) { Vec3 at = new Vec3(e.getX(), floor(w, e.position()), e.getZ()); mark(w, at, 1.6, 9); later(9, () -> { playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .7f + random.nextFloat() * .4f); dust(w, at, 14, .5); if (at.distanceTo(position()) < 10) strike(w, at, 1.6, .85, .2); }); } }
        else if (m == SPRAY) { if (k == 4) playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 3, .5f); if (k < 19 || k > 36) return; if (k % 4 == 0) playSound(SoundEvents.AZALEA_LEAVES_BREAK, 2, .6f); for (int i = 0; i < 16; i++) { Vec3 v = look().yRot((random.nextFloat() - .5f) * 1.5f).add(0, -.12 + random.nextDouble() * .1, 0); w.sendParticles(random.nextInt(3) == 0 ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.SPORE_BLOSSOM_AIR, getX() + look().x * 2, getY() + 3.4, getZ() + look().z * 2, 0, v.x, v.y, v.z, .8); } if (k % 6 == 0) for (LivingEntity e : foes(w, 14)) { Vec3 d = e.position().subtract(position()).multiply(1, 0, 1); if (d.length() < 12 && d.normalize().dot(look()) > .74 && hasLineOfSight(e) && harm(w, e, .55, Element.EARTH)) e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1)); } }
        else if (m == STOMP) { if (k == 4) mark(w, ahead(2), 3.8, 15); if (k == 19) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .6f); shake(w, 2, 0x80d080); dust(w, ahead(2), 90, 2.4); for (LivingEntity e : foes(w, 7)) if (e.position().subtract(ahead(2)).horizontalDistance() < 3.9 && e.getY() - getY() < 1) crush(w, e, 1.7, .8); ring(position(), .5, 14, .9, ParticleTypes.CHERRY_LEAVES); } }
        else if (m == TAIL) { if (k == 4) mark(w, ahead(-3), 5, 13); if (k == 18) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .5f); dust(w, ahead(-3), 50, 2.4); for (LivingEntity e : foes(w, 9)) if (e.position().subtract(ahead(-3)).horizontalDistance() < 5.2 && hit(w, e, 1.3, 1.1)) shove(e, new Vec3(0, .35, 0)); } }
    }
    @Override protected void restart(ServerLevel w) { state(0b111); stump = -1; hurt = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.ENDER_DRAGON_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return 1.2f; }
}
