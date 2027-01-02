package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** Her Radiance. What no other boss does: when she shines, only a hedge between you and her helps. Tests your cover. */
public final class Helia extends Boss {
    private static final Move SLAP = new Move("slap", 24), SEEDS = new Move("seeds", 36), BLOOM = new Move("bloom", 36), NOON = new Move("noon", 100);
    private static final List<Move> MOVES = List.of(SLAP, SEEDS, BLOOM, NOON);
    /** Ticks between two shows, and how far she shines. */
    static final int ENCORE = 340; static final double SHINE = 32;
    private int since = 260; private boolean seen;

    public Helia(EntityType<? extends Helia> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .17; }
    @Override protected int rest() { return 12; }
    @Override protected double near() { return 3; }
    private Vec3 face() { return position().add(0, 3.9, 0); }

    @Override protected void always(ServerLevel w) {
        since++;
        if (now() == BLOOM || now() == NOON && ticksIn() < 47) gauge("Hide behind a hedge!", now() == BLOOM ? 0 : ticksIn() / 47.0 > 1 ? 1 : ticksIn() / 47f, BossEvent.BossBarColor.YELLOW); else if (now() == NOON) gauge("Stay hidden!", 1, BossEvent.BossBarColor.RED); else gauge(null, 0, null);
        if (tickCount % 10 == 0) w.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 3.9, getZ(), 1, 1.2, 1, 1.2, .01);
    }
    /** Whether something stands between her face and this one: a hedge, or any block. */
    boolean hidden(ServerLevel w, LivingEntity e) {
        Vec3 a = face(), b = e.position().add(0, e.getBbHeight() * .55, 0);
        for (Prop p : props(w)) if (p.getBoundingBox().inflate(.15).clip(a, b).isPresent()) return true;
        return w.clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType() != net.minecraft.world.phys.HitResult.Type.MISS;
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (since > ENCORE && dist < 20) return BLOOM;
        if (dist < 4) return roll < 62 ? SLAP : SEEDS;
        return dist < 18 && roll < 55 || up > 3 ? SEEDS : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SLAP) { if (k < 8 && t != null) face(t.position(), 12); if (k == 4) playSound(SoundEvents.ARMOR_EQUIP_ELYTRA.value(), 2, 1.3f); if (k == 12) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 1.2f); w.sendParticles(ParticleTypes.SWEEP_ATTACK, ahead(2).x, getY() + 1.6, ahead(2).z, 3, .6, .2, .6, 0); sweep(w, 4.2, 70, 1.25, 1); } }
        else if (m == SEEDS) {
            if (k < 10 && t != null) face(t.position(), 12);
            if (k >= 11 && k <= 26 && k % 5 == 1 && t != null) { playSound(SoundEvents.LLAMA_SPIT, 2, .8f); for (LivingEntity e : foes(w, 24)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(k == 11 ? Vec3.ZERO : scatter(2.2)), 1.6, 15, .8, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), q -> playSound(SoundEvents.CROP_BREAK, 2, .6f)); }
        }
        else if (m == BLOOM) { if (k == 10) { since = 0; playSound(SoundEvents.GRASS_BREAK, 3, .5f); grow(w, t); } if (k > 10 && k % 6 == 0) for (Prop p : props(w)) dust(w, p.position(), 10, .8); }
        else if (m == NOON) {
            if (t != null && k < 90) face(t.position(), 4);
            if (k == 1) { seen = false; playSound(SoundEvents.BEACON_POWER_SELECT, 3, .6f); }
            if (k < 47) { if (k % 2 == 0) for (int i = 0; i < 6; i++) { Vec3 v = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(4), at = face().add(v); w.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 0, -v.x, -v.y, -v.z, .09); } return; }
            if (k == 47) { shake(w, 2, 0xffe27a); playSound(SoundEvents.FIRECHARGE_USE, 3, .6f); eternia.vfx.SpellFx.spawn(w, face(), eternia.vfx.SpellFx.FLASH, 0xffd044, 6, 14, null, 0, Vfx.Theme.LIGHT); }
            if (k <= 84) { for (int i = 0; i < 10; i++) { Vec3 v = new Vec3(random.nextGaussian(), -.25 - random.nextDouble() * .3, random.nextGaussian()).normalize(); w.sendParticles(ParticleTypes.FLAME, face().x, face().y, face().z, 0, v.x, v.y, v.z, .8); }
                if (k % 9 == 2) for (LivingEntity e : foes(w, SHINE)) { boolean safe = hidden(w, e); Vec3 to = e.position().add(0, 1, 0).subtract(face()); if (!safe) { seen = true; eternia.vfx.SpellFx.spawn(w, face(), eternia.vfx.SpellFx.BEAM, spec().color, .35f, 7, to, (float) to.length(), Vfx.Theme.FIRE); if (harm(w, e, .65, Element.FIRE)) e.igniteForSeconds(2); } }
                if (k % 9 == 0) playSound(SoundEvents.BLAZE_BURN, 3, .6f); }
            if (k == 88) { for (Prop p : props(w)) { w.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 20, .7, .7, .7, .02); p.discard(); } if (!seen) { playSound(SoundEvents.VILLAGER_NO, 3, 1.5f); stun(100); } }
        }
    }
    /** Three hedges for everyone she fights, a few steps away from them and never at her own feet. */
    void grow(ServerLevel w, LivingEntity t) {
        for (LivingEntity e : foes(w, 24)) for (int i = 0, n = 0; i < 30 && n < 3; i++) {
            Vec3 away = e.position().subtract(position()).multiply(1, 0, 1); double base = Math.atan2(away.z, away.x) + (random.nextDouble() - .5) * 2.4, r = 6 + random.nextDouble() * 4; Vec3 q = position().add(Math.cos(base) * r, 0, Math.sin(base) * r); q = new Vec3(q.x, floor(w, q), q.z); Vec3 at = q;
            if (Math.abs(q.y - getY()) > 2.5 || props(w).stream().anyMatch(p -> p.position().distanceTo(at) < 2.6)) continue;
            Prop p = prop(w, LandBosses.sunHedge, q); if (p != null) { float yaw = (float) Math.toDegrees(base) + 90; p.glide(q, yaw); } n++;
        }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == BLOOM && getTarget() != null) begin(NOON); }
    @Override protected void restart(ServerLevel w) { since = 260; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.AZALEA_LEAVES_HIT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.BEACON_DEACTIVATE; }
    @Override public float getVoicePitch() { return 1.2f; }
}
