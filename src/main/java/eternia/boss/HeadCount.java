package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A hydra that wants to know how many of it there are. What no other beast does: you have to count. At a head count some of its
 * heads come up, one to five, and it wants exactly that many blows. Right, and a head falls asleep; wrong, and there is one
 * more to bite. The fewer are awake, the less it does; with none awake it is stunned. PROVISIONAL BALANCE.
 */
public final class HeadCount extends Boss {
    static final Move BITES = new Move("bites", 40), BREATH = new Move("breath", 48), STOMP = new Move("stomp", 34), TAIL = new Move("tail", 30), THRASH = new Move("thrash", 40), COUNT = new Move("count", 124);
    private static final List<Move> MOVES = List.of(BITES, BREATH, STOMP, TAIL, THRASH, COUNT);
    /** Heads awake at first and at most, and the ticks between which blows are counted. */
    static final int HEADS = 3, MOST = 5, FROM = 14, UNTIL = 116;
    private int heads = HEADS, up, blows, next; private Vec3 heading = Vec3.ZERO;

    public HeadCount(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.8; state(HEADS); }
    @Override protected List<Move> moves() { return MOVES; }
    /** State: how many heads show. */
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("heads_" + Math.min(MOST, state()), ticks); }
    @Override protected double pace() { return .2; }
    @Override protected int rest() { return 20 - 2 * heads; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 100; }
    @Override protected void restart(ServerLevel w) { heads = HEADS; shown(heads); }
    private void shown(int n) { if (state() == n) return; state(n); if (level() instanceof ServerLevel w) w.sendParticles(ParticleTypes.POOF, getX(), getY() + 4, getZ(), 30, 1.4, .8, 1.4, .05); }
    int heads() { return heads; }
    int up() { return up; }
    void count(int n) { up = n; begin(COUNT); }

    /** A swing, or anything that flies. What an item adds to a blow is not another one. */
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (now() != COUNT || ticksIn() < FROM || ticksIn() >= UNTIL || damageCooldownTime > 10 || source.getEntity() == null || !source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == source.getEntity()) return amount;
        blows++; playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 2, .6f + blows * .15f); return amount;
    }
    private void judge(ServerLevel w) {
        boolean right = blows == up; next = tickCount + 260;
        for (LivingEntity e : foes(w, 30)) if (e instanceof net.minecraft.server.level.ServerPlayer p) DeepGear.tell(p, right ? "**Correct!** One head falls asleep." : "**" + blows + "?** It was **" + up + "**!");
        if (right) {
            heads--; playSound(SoundEvents.PLAYER_LEVELUP, 2, .6f); if (heads > 0) shown(heads);
            else later(1, () -> { shown(MOST); stun(140); playSound(SoundEvents.TOTEM_USE, 2, .7f); });
        } else { heads = Math.min(MOST, heads + 1); shown(heads); playSound(SoundEvents.ENDER_DRAGON_GROWL, 2, 1.2f); later(1, () -> begin(THRASH)); }
    }
    @Override protected void always(ServerLevel w) {
        boolean counts = now() == COUNT; if (!counts && !stunned() && now() != STUNNED) { if (heads == 0) { heads = HEADS; next = tickCount + 260; } shown(heads); }
        gauge(getTarget() == null || stunned() ? null : counts ? "Hit it once for every head! Hits so far: " + blows : heads + (heads == 1 ? " head" : " heads") + " awake", counts ? 1 - Math.min(1, ticksIn() / (double) UNTIL) : heads / (double) MOST, counts ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.GREEN);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (tickCount > next && dist < 12) { int was = this.up; do this.up = 1 + random.nextInt(MOST); while (this.up == was); return COUNT; }
        if (up > 4 || dist > 9) return dist < 18 ? BREATH : null;
        if (dist > 5.5) return roll < 42 ? BREATH : BITES;
        return roll < 45 ? BITES : roll < 62 ? STOMP : roll < 80 ? TAIL : BREATH;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == BITES) {                                             // one bite for every head, each where you were a moment ago
            if (k < 30 && t != null) face(t.position(), 6);
            for (int i = 0; i < heads; i++) { int at = 2 + i * 4; if (k == at && t != null) { Vec3 to = t.position().subtract(position()).multiply(1, 0, 1); Vec3 q = position().add(to.normalize().scale(Math.min(6.5, Math.max(2.5, to.length())))); Vec3 f = new Vec3(q.x, floor(w, q), q.z); mark(w, f, 1.7, 11); later(11, () -> { strike(w, f, 1.8, 1.2, .25); w.sendParticles(ParticleTypes.CRIT, f.x, f.y + .6, f.z, 14, .5, .4, .5, .2); playSound(SoundEvents.EVOKER_FANGS_ATTACK, 2, .7f); }); } }
        } else if (m == BREATH) {
            if (k < 14 && t != null) { face(t.position(), 12); heading = look(); }
            if (k == 5) for (int i = 0; i < heads; i++) line(w, position(), look().yRot(fan(i)), 12, 14);
            if (k >= 19 && k <= 37) { if (k % 4 == 3) playSound(SoundEvents.BLAZE_SHOOT, 2, .5f); for (int i = 0; i < heads; i++) { Vec3 d = heading.yRot(fan(i)), from = position().add(d.scale(2)).add(0, 1.6, 0); for (int j = 0; j < 3; j++) w.sendParticles(ParticleTypes.FLAME, from.x, from.y, from.z, 0, d.x + (random.nextFloat() - .5) * .12, -.05, d.z + (random.nextFloat() - .5) * .12, .9); if (k % 9 == 2) for (LivingEntity e : along(w, position(), d, 12, .8)) if (e.damageCooldownTime <= 10 && harm(w, e, .95, Element.FIRE)) e.igniteForSeconds(3); } }
        } else if (m == STOMP) {
            if (k == 3) mark(w, position(), 5, 15);
            if (k == 18) { strike(w, position(), 5, 1.4, .9); ring(position(), .42, 12, .9, ParticleTypes.CLOUD); dust(w, position(), 160, 3); playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, .6f); shake(w, 2, 0xffe0a0); }
        } else if (m == TAIL) {
            if (k == 2) mark(w, position(), 6.5, 10);
            if (k == 13) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .4f); for (LivingEntity e : foes(w, 8)) if (e.position().subtract(position()).horizontalDistance() < 6.5 && e.getY() - getY() < 1.1) hit(w, e, 1.2, 1.6); }
        } else if (m == COUNT) {
            if (k == 1) { blows = 0; shown(up); playSound(SoundEvents.VILLAGER_TRADE, 3, .5f); playSound(SoundEvents.ENDER_DRAGON_GROWL, 1, 1.6f); for (LivingEntity e : foes(w, 30)) if (e instanceof net.minecraft.server.level.ServerPlayer p) DeepGear.tell(p, "**Head count!** Hit it **once for every head**, then stop."); }
            if (k == 44 || k == 80) ring(position(), .36, 11, .8, ParticleTypes.CLOUD);
            if (k > FROM && blows > up || k == UNTIL) { judge(w); if (now() == COUNT) begin(NONE); }
        } else if (m == THRASH && k % 10 == 5) {
            for (int i = 0; i < 3; i++) { Vec3 q = position().add(scatter(6)); lob(w, new Vec3(q.x, floor(w, q), q.z), 1.6, 14, .8, ParticleTypes.LAVA, null); } playSound(SoundEvents.ENDER_DRAGON_HURT, 1, 1.2f);
        }
    }
    private float fan(int i) { return (float) Math.toRadians(new int[]{0, 32, -32, 62, -62}[i]); }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENDER_DRAGON_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.POLAR_BEAR_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENDER_DRAGON_GROWL; }
    @Override public float getVoicePitch() { return .7f; }
}
