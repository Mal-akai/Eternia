package eternia.boss;

import eternia.power.Element;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** The Stone Stare. What no other boss does: looking at him hurts. Look away, or raise your guard and give it back. Tests where you look. */
public final class Basil extends Boss {
    private static final Move BITE = new Move("bite", 26), TAIL = new Move("tail", 30), STARE = new Move("stare", 88), SPIT = new Move("spit", 36), STOMP = new Move("stomp", 34);
    private static final List<Move> MOVES = List.of(BITE, TAIL, STARE, SPIT, STOMP);
    private record Pool(Vec3 at, int until) { }
    /** What gets through his scales; how long you may look; how long a raised guard takes to send it back; what his own stare costs him. */
    static final float SCALES = .7f, OWN = .05f; static final int LOOK = 14, BACK = 22;
    private final Map<UUID, Integer> looked = new HashMap<>(); private final List<Pool> pools = new ArrayList<>(); private int mirror, since = 200;

    public Basil(EntityType<? extends Basil> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .25; }
    @Override protected int rest() { return 12; }
    private Vec3 eyes() { return position().add(look().scale(2.6)).add(0, 2.6, 0); }
    private boolean staring() { return now() == STARE && ticksIn() > 22 && ticksIn() < 80; }
    private static boolean guards(LivingEntity e) { return e.isBlocking() || e.isUsingItem() && e.getUseItem().is(net.minecraft.tags.ItemTags.SWORDS); }

    @Override protected void always(ServerLevel w) {
        since++; gauge(now() != STARE ? null : mirror > 0 ? "He sees himself!" : "Don't look at him!", (double) mirror / BACK, mirror > 0 ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.RED);
        pools.removeIf(p -> p.until <= tickCount);
        if (tickCount % 5 == 0) for (Pool p : pools) { w.sendParticles(ParticleTypes.ITEM_SLIME, p.at.x, p.at.y + .15, p.at.z, 8, 1, .03, 1, .01); if (tickCount % 10 == 0) for (LivingEntity e : foes(w, 40)) if (e.position().subtract(p.at).horizontalDistance() < 1.9 && Math.abs(e.getY() - p.at.y) < 1) harm(w, e, .3, Element.EARTH); }
    }
    /** Whether this one is in his sight, and so has to look somewhere else. */
    boolean seen(LivingEntity e) { Vec3 to = e.getEyePosition().subtract(eyes()); return to.length() < 26 && to.multiply(1, 0, 1).normalize().dot(look()) > .35 && hasLineOfSight(e); }
    /** Whether this one is looking back. */
    boolean looks(LivingEntity e) { return e.getViewVector(1).dot(eyes().subtract(e.getEyePosition()).normalize()) > .45; }
    private void stare(ServerLevel w) {
        boolean sent = false;
        for (LivingEntity e : foes(w, 26)) {
            int had = looked.getOrDefault(e.getUUID(), 0); boolean met = seen(e) && looks(e);
            if (met && guards(e)) { sent = true; Vec3 from = e.getEyePosition(), to = eyes().subtract(from); if (tickCount % 6 == 0) eternia.vfx.SpellFx.spawn(w, from, eternia.vfx.SpellFx.BEAM, 0xa8ffb0, .25f, 7, to, (float) to.length(), Vfx.Theme.LIGHT); had = Math.max(0, had - 1); }
            else if (met) { if (++had % 4 == 0) { w.sendParticles(ParticleTypes.ASH, e.getX(), e.getY() + 1, e.getZ(), 20, .4, .7, .4, 0); w.playSound(null, e.blockPosition(), SoundEvents.DEEPSLATE_STEP, getSoundSource(), 2, .6f); } }
            else had = Math.max(0, had - 1);
            if (had >= LOOK) { had = 0; if (harm(w, e, 1.5, Element.EARTH)) { e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 28, 3, false, true)); e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, true)); w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()), e.getX(), e.getY() + 1, e.getZ(), 50, .4, .8, .4, .1); w.playSound(null, e.blockPosition(), SoundEvents.STONE_PLACE, getSoundSource(), 3, .5f); } }
            looked.put(e.getUUID(), had);
        }
        if (!sent) { mirror = Math.max(0, mirror - 1); return; }
        if (++mirror >= BACK) reflected(w);
    }
    /** He has met his own eyes. */
    void reflected(ServerLevel w) { mirror = 0; looked.clear(); playSound(SoundEvents.STONE_BREAK, 3, .5f); w.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()), getX(), getY() + 1.5, getZ(), 120, 1.6, 1, 1.6, .1); hurtServer(w, w.damageSources().magic(), getMaxHealth() * OWN); stun(120); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (since > (share() < .5f ? 180 : 280) && dist < 18) return STARE;
        if (dist < 4.6) return roll < 50 ? BITE : roll < 78 ? TAIL : STOMP;
        return dist < 24 && (roll < 45 || up > 3) ? SPIT : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt(); if (t != null && (m == STARE || k < 9)) face(t.position(), m == STARE ? 2.2f : 10);
        if (m == STARE) { since = 0; if (k == 1) { mirror = 0; looked.clear(); playSound(SoundEvents.RAVAGER_ROAR, 2, .5f); } if (k == 20) { playSound(SoundEvents.BEACON_ACTIVATE, 3, .5f); eternia.vfx.SpellFx.spawn(w, eyes(), eternia.vfx.SpellFx.FLASH, 0xffb82a, 4, 12, null, 0, Vfx.Theme.LIGHT); } if (staring()) { if (k % 3 == 0) for (int i = 0; i < 8; i++) { Vec3 v = Vec3.directionFromRotation((random.nextFloat() - .5f) * 30, getYRot() + (random.nextFloat() - .5f) * 120); w.sendParticles(ParticleTypes.END_ROD, eyes().x, eyes().y, eyes().z, 0, v.x, v.y, v.z, .6); } stare(w); } }
        else if (m == BITE) { if (k == 4) mark(w, ahead(3.2), 1.9, 9); if (k == 13) { playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .5f); for (LivingEntity e : along(w, position(), look(), 5, 1.4)) if (hit(w, e, 1.5, .6)) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 60, 1)); } }
        else if (m == TAIL) { if (k == 4) mark(w, position(), 5, 10); if (k == 15) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .5f); dust(w, position(), 60, 3); for (LivingEntity e : foes(w, 6)) if (e.position().subtract(position()).horizontalDistance() < 5.4 && hit(w, e, 1.2, .9)) shove(e, new Vec3(0, .3, 0)); } }
        else if (m == SPIT) { if (k >= 14 && k <= 26 && k % 6 == 2) { playSound(SoundEvents.LLAMA_SPIT, 3, .4f); for (LivingEntity e : foes(w, 26)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()).add(k == 14 ? Vec3.ZERO : scatter(2.5)), 1.9, 16, .9, ParticleTypes.ITEM_SLIME, q -> pools.add(new Pool(q, tickCount + 160))); } }
        else if (m == STOMP) { if (k == 4) mark(w, ahead(1.5), 3.4, 12); if (k == 16) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .6f); shake(w, 2, 0xa0b0a0); dust(w, ahead(1.5), 90, 2.4); for (LivingEntity e : foes(w, 6)) if (e.position().subtract(ahead(1.5)).horizontalDistance() < 3.6 && e.onGround()) crush(w, e, 1.4, .7); ring(position(), .5, 13, .9, ParticleTypes.CLOUD); if (share() < .5f) later(10, () -> ring(position(), .5, 13, .9, ParticleTypes.CLOUD)); } }
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return stunned() || source.getEntity() == null ? amount : amount * SCALES; }
    @Override protected void restart(ServerLevel w) { pools.clear(); looked.clear(); mirror = 0; since = 200; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override public float getVoicePitch() { return .8f; }
}
