package eternia.boss;

import eternia.power.Element;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

/** The Chimera. What no other boss does: three heads, each with a breath of its own. Hit the one that breathes in. Tests whom you hit, and from which side. */
public final class Crowd extends Boss {
    private static final Move FIRE = new Move("fire", 52), FROST = new Move("frost", 52), VENOM = new Move("venom", 52), CLAW = new Move("claw", 22), POUNCE = new Move("pounce", 32), TAIL = new Move("tail", 32), ARGUE = new Move("argue", 40);
    private static final List<Move> MOVES = List.of(FIRE, FROST, VENOM, CLAW, POUNCE, TAIL, ARGUE);
    private record Pool(Vec3 at, int until) { }
    private static final String[] NAMES = {"lion", "goat", "dragon"}; private static final Element[] OF = {Element.FIRE, Element.ICE, Element.EARTH};
    /** Blows that make a head choke; what that costs all three; what gets through otherwise. */
    static final int COUGH = 2; static final float CHOKE = .03f, HIDE = .7f;
    private final List<Pool> pools = new ArrayList<>(); private final Set<UUID> met = new HashSet<>(); private int blows, last = -1, chain; private Vec3 from = Vec3.ZERO, to = Vec3.ZERO;

    public Crowd(EntityType<? extends Crowd> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .29; }
    @Override protected int rest() { return 22; }
    private static int head(Move m) { return m == FIRE ? 0 : m == FROST ? 1 : m == VENOM ? 2 : -1; }
    /** Which head is breathing in: 0 the lion, 1 the goat, 2 the dragon, or -1. */
    int inhaling() { return ticksIn() > 2 && ticksIn() < 29 ? head(now()) : -1; }
    /** The head this one stands at: the lion looks ahead, the goat to his left, the dragon to his right. */
    int at(LivingEntity e) { Vec3 d = e.position().subtract(position()).multiply(1, 0, 1).normalize(), l = look(); double ahead = d.dot(l), right = d.dot(new Vec3(-l.z, 0, l.x)); return ahead < -.35 ? -1 : Math.abs(right) < .42 ? 0 : right > 0 ? 2 : 1; }
    private boolean choked(int head) { return (state() & 1 << head) != 0; }

    @Override protected void always(ServerLevel w) {
        int in = inhaling(), n = Integer.bitCount(state());
        gauge(getTarget() == null || stunned() ? null : in >= 0 ? "Hit the " + NAMES[in] + "!" : n > 0 ? "Choking: " + n + " of 3" : null, in >= 0 ? (double) blows / COUGH : n / 3., in < 0 ? BossEvent.BossBarColor.YELLOW : in == 0 ? BossEvent.BossBarColor.RED : in == 1 ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.GREEN);
        pools.removeIf(p -> p.until <= tickCount);
        if (tickCount % 5 == 0) for (Pool p : pools) { w.sendParticles(ParticleTypes.ITEM_SLIME, p.at.x, p.at.y + .15, p.at.z, 8, 1, .03, 1, .01); if (tickCount % 10 == 0) for (LivingEntity e : foes(w, 40)) if (e.position().subtract(p.at).horizontalDistance() < 1.9 && Math.abs(e.getY() - p.at.y) < 1) harm(w, e, .3, Element.EARTH); }
    }
    private Vec3 mouth(int head) { Vec3 l = look(), r = new Vec3(-l.z, 0, l.x); return position().add(l.scale(2.2)).add(r.scale(head == 0 ? 0 : head == 1 ? -1.2 : 1.2)).add(0, head == 0 ? 2.3 : 3.5, 0); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() == null || stunned()) return amount;
        int in = inhaling(); if (in < 0 || !(source.getEntity() instanceof LivingEntity by) || at(by) != in) return amount * HIDE;
        playSound(SoundEvents.PLAYER_ATTACK_CRIT, 2, .8f); if (++blows >= COUGH) later(1, () -> choke(w, in)); return amount;
    }
    /** That head swallows its own breath. All three, and the whole of it goes down. */
    void choke(ServerLevel w, int head) {
        blows = 0; chain = 0; state(state() | 1 << head); Vec3 m = mouth(head); w.sendParticles(ParticleTypes.LARGE_SMOKE, m.x, m.y, m.z, 50, .4, .4, .4, .05); playSound(SoundEvents.FOX_SCREECH, 3, .5f); playSound(SoundEvents.FIRE_EXTINGUISH, 3, .6f); hurtServer(w, w.damageSources().magic(), getMaxHealth() * CHOKE);
        if (state() == 7) { state(0); stun(140); } else begin(ARGUE);
    }
    private Move breath(int not) { var left = new ArrayList<Move>(); for (Move m : List.of(FIRE, FROST, VENOM)) if (!choked(head(m)) && head(m) != not) left.add(m); return left.isEmpty() ? not < 0 ? FIRE : breath(-1) : left.get(random.nextInt(left.size())); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); double behind = t.position().subtract(position()).multiply(1, 0, 1).normalize().dot(look());
        if (dist < 5 && behind < -.2) return TAIL;
        if (dist < 4.6) return roll < 36 ? CLAW : roll < 60 ? TAIL : breath(last);
        return dist < 14 ? roll < 60 ? breath(last) : POUNCE : dist < 20 && roll < 50 ? POUNCE : null;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != POUNCE) halt(); int head = head(m);
        if (head >= 0) {
            if (k == 1) { blows = 0; last = head; playSound(head == 0 ? SoundEvents.RAVAGER_ROAR : head == 1 ? SoundEvents.GOAT_SCREAMING_PREPARE_RAM : SoundEvents.ENDER_DRAGON_GROWL, 2, head == 1 ? .7f : .9f); }
            if (t != null) face(t.position(), k < 26 ? 4 : 1.6f);
            if (k < 28) { if (k % 2 == 0) { Vec3 q = mouth(head); for (int i = 0; i < 5; i++) { Vec3 v = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(2); w.sendParticles(head == 0 ? ParticleTypes.FLAME : head == 1 ? ParticleTypes.SNOWFLAKE : ParticleTypes.ITEM_SLIME, q.x + v.x, q.y + v.y, q.z + v.z, 0, -v.x, -v.y, -v.z, .1); } } return; }
            if (k > 46) return;
            Vec3 q = mouth(head); if (k % 4 == 0) playSound(head == 0 ? SoundEvents.BLAZE_SHOOT : head == 1 ? SoundEvents.PLAYER_HURT_FREEZE : SoundEvents.LLAMA_SPIT, 2, .6f);
            for (int i = 0; i < 16; i++) { Vec3 v = look().yRot((random.nextFloat() - .5f) * 1.1f).add(0, -.22 + random.nextDouble() * .12, 0); w.sendParticles(head == 0 ? ParticleTypes.FLAME : head == 1 ? ParticleTypes.SNOWFLAKE : ParticleTypes.ITEM_SLIME, q.x, q.y, q.z, 0, v.x, v.y, v.z, .7 + random.nextDouble() * .4); }
            if (k % 5 == 0) for (LivingEntity e : foes(w, 15)) { Vec3 d = e.position().subtract(position()).multiply(1, 0, 1); if (d.length() < 13 && d.normalize().dot(look()) > .84 && hasLineOfSight(e) && harm(w, e, .36, OF[head])) { if (head == 0) e.igniteForSeconds(4); else if (head == 1) e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 60, 2)); else e.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 80, 1)); } }
            if (head == 2 && (k == 34 || k == 44) && t != null) pools.add(new Pool(new Vec3(t.getX(), floor(w, t.position()), t.getZ()), tickCount + 160));
            if (head == 1 && k == 40) for (LivingEntity e : foes(w, 20)) lob(w, new Vec3(e.getX(), floor(w, e.position()), e.getZ()), 2, 16, .9, ParticleTypes.SNOWFLAKE, x -> w.playSound(null, net.minecraft.core.BlockPos.containing(x), SoundEvents.GLASS_BREAK, getSoundSource(), 2, .8f));
        }
        else if (m == CLAW) { if (k < 6 && t != null) face(t.position(), 14); if (k == 2) mark(w, ahead(2.6), 2.1, 9); if (k == 11) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, .7f); sweep(w, 5, 60, .95, .6); } }
        else if (m == POUNCE) {
            if (k < 12) { halt(); if (t != null) face(t.position(), 14); if (k == 11) { from = position(); to = landing(w, from, t == null ? ahead(6) : t.position(), 18); mark(w, to, 3.4, 11); playSound(SoundEvents.ENDER_DRAGON_FLAP, 2, .8f); } }
            else if (k <= 22) { leap(from, to, (k - 11) / 11., 3.4); if (k == 22) { shake(w, 2, 0xe08040); playSound(SoundEvents.MACE_SMASH_GROUND, 2, .7f); dust(w, position(), 70, 2); for (LivingEntity e : foes(w, 5)) if (e.distanceTo(this) < 3.6) crush(w, e, 1.5, .8); ring(position(), .5, 9, .8, ParticleTypes.CLOUD); } } else halt();
        }
        else if (m == TAIL) { if (k == 4) mark(w, ahead(-2), 4.6, 12); if (k == 17) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .5f); dust(w, ahead(-2), 40, 2); for (LivingEntity e : foes(w, 8)) if (e.position().subtract(ahead(-2)).horizontalDistance() < 4.8 && hit(w, e, 1.3, 1)) shove(e, new Vec3(0, .35, 0)); } }
        else if (m == ARGUE) { if (k % 9 == 2) playSound(k % 18 == 2 ? SoundEvents.GOAT_SCREAMING_AMBIENT : SoundEvents.ENDER_DRAGON_GROWL, 1.4f, 1.3f); }
    }
    /** Below half, one breath calls up the next. */
    @Override protected void ended(ServerLevel w, Move m) { if (head(m) >= 0 && share() < .5f && ++chain % 2 == 1 && getTarget() != null) begin(breath(last)); }
    @Override protected void restart(ServerLevel w) { state(0); pools.clear(); blows = 0; chain = 0; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.RAVAGER_HURT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return .8f; }
}
