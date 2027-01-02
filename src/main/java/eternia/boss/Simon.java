package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.List;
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
import java.util.HashMap;
import java.util.Map;

/**
 * An eye with opinions. What no other beast does: it plays Simon says. Do what Simon says and nothing happens; do what he did
 * not say, or don't do what he did, and he looks at you. Three orders in a row that everybody follows make him dizzy.
 * PROVISIONAL BALANCE.
 */
public final class Simon extends Islander {
    static final Move SAYS = new Move("says", 52), RAY = new Move("ray", 38), SLAM = new Move("slam", 32), SPARKS = new Move("sparks", 40), SPIN = new Move("spin", 40);
    private static final List<Move> MOVES = List.of(SAYS, RAY, SLAM, SPARKS, SPIN);
    enum Order {
        JUMP("JUMP", 0x48d050), CROUCH("SNEAK", 0x3888f0), FREEZE("DON'T MOVE", 0xf03838), RUN("RUN", 0xf0b020), HIT("HIT ME", 0xb840f0);
        final String word; final int color; Order(String word, int color) { this.word = word; this.color = color; }
    }
    /** The ticks between which an order counts, and how many in a row make him dizzy. */
    static final int FROM = 14, UNTIL = 44, ROW = 3;
    /** State: 0 nothing, else one more than the ordinal. */
    private Order order = Order.JUMP; private boolean meant = true; private int next, row; private Vec3 heading = Vec3.ZERO;
    private final Map<UUID, Integer> did = new HashMap<>(); private final Map<UUID, Vec3> was = new HashMap<>();

    public Simon(EntityType<? extends Boss> type, Level level) { super(type, level); soft = 1.8; }
    @Override protected List<Move> moves() { return MOVES; }
    @Override public void animateHead(eternia.model.Animator.Layer head, float ticks) { head.play("eye_" + Math.min(5, state()), ticks); }
    @Override protected double pace() { return .2; }
    @Override protected int rest() { return share() < .5 ? 9 : 14; }
    @Override protected void begun(ServerLevel w, LivingEntity by) { next = tickCount + 60; }
    @Override protected void restart(ServerLevel w) { state(0); row = 0; }
    void say(Order o, boolean simon) { order = o; meant = simon; begin(SAYS); }
    int row() { return row; }

    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { if (now() == SAYS && ticksIn() >= FROM && source.getEntity() != null) did(source.getEntity().getUUID(), Order.HIT); return amount; }
    private void did(UUID who, Order o) { did.merge(who, 1 << o.ordinal(), (a, b) -> a | b); }
    private String words() { return (meant ? "Simon says: " : "") + order.word + "!"; }
    @Override protected void always(ServerLevel w) {
        comeBack(w); if (now() != SAYS && state() != 0) state(0);
        gauge(getTarget() == null || stunned() ? null : now() == SAYS ? words() : "Only do what SIMON SAYS (" + row + " of " + ROW + ")", now() == SAYS ? 1 - Math.min(1, ticksIn() / (double) UNTIL) : row / (double) ROW, now() == SAYS ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.PURPLE);
    }
    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100);
        if (tickCount > next && dist < 16) { Order o; do o = Order.values()[random.nextInt(5)]; while (o == order); order = o; meant = o == Order.RUN || o == Order.FREEZE || random.nextInt(100) < 68; next = tickCount + (share() < .5 ? 90 : 130); return SAYS; }
        if (up > 4 || dist > 12) return dist < 26 ? RAY : null;
        if (dist > 5.5) return roll < 40 ? RAY : roll < 75 ? SPARKS : null;
        return roll < 40 ? SLAM : roll < 70 ? SPIN : RAY;
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt();
        if (m == SAYS) {
            if (t != null) face(t.position(), 20);
            if (k == 1) { did.clear(); was.clear(); state(order.ordinal() + 1); playSound(SoundEvents.VILLAGER_NO, 3, .5f); playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, .6f + order.ordinal() * .2f); SpellFx.spawn(w, position().add(0, 5, 0), SpellFx.FLASH, order.color, 2.4f, 16, null, 0, eternia.power.Vfx.Theme.LIGHT); for (LivingEntity e : foes(w, 24)) if (e instanceof ServerPlayer p) DeepGear.tell(p, (meant ? "Simon says: " : "") + "**" + order.word + "!**"); }
            if (k >= FROM && k < UNTIL) for (LivingEntity e : foes(w, 24)) {
                Vec3 before = was.putIfAbsent(e.getUUID(), e.position());
                if (!e.onGround() && e.getY() > floor(w, e.position()) + .3) did(e.getUUID(), Order.JUMP); if (e.isCrouching()) did(e.getUUID(), Order.CROUCH);
                // The first ticks of these two are for stopping or getting going.
                if (k == FROM + 10) was.put(e.getUUID(), e.position()); else if (before != null && k > FROM + 10 && e.position().distanceTo(before) > .25) did(e.getUUID(), Order.FREEZE); if (before != null && e.position().subtract(before).horizontalDistance() > 2) did(e.getUUID(), Order.RUN);
            }
            if (k == UNTIL) judge(w);
        } else if (m == RAY) {
            if (k < 14 && t != null) { face(t.position(), 14); heading = look(); }
            if (k == 5) line(w, position(), look(), 20, 13);
            if (k == 14) line(w, position(), heading, 20, 5);
            if (k >= 19 && k <= 29) { beam(w, position().add(0, 2.6, 0), position().add(heading.scale(20)).add(0, .8, 0), 0xffd040); if (k == 19) playSound(SoundEvents.GUARDIAN_ATTACK, 3, .6f); for (LivingEntity e : along(w, position(), heading, 20, .9)) if (e.damageCooldownTime <= 10) harm(w, e, 1.2, Element.LIGHT); }
        } else if (m == SLAM) {
            if (k == 2) mark(w, position(), 4.6, 15);
            if (k == 17) { strike(w, position(), 4.6, 1.6, .9); ring(position(), .42, 12, .9, ParticleTypes.WITCH); dust(w, position(), 160, 2.5); playSound(SoundEvents.GENERIC_EXPLODE.value(), 2, .6f); shake(w, 2, 0xf0d0ff); }
        } else if (m == SPARKS) {
            if (t != null) face(t.position(), 12);
            if (k >= 6 && k <= 26 && k % 5 == 1 && t != null) { Vec3 at = new Vec3(t.getX(), floor(w, t.position()), t.getZ()); int c = Order.values()[(k / 5 - 1) % 5].color; mark(w, at, 1.8, 11); later(11, () -> { strike(w, at, 1.8, 1, .4); SpellFx.spawn(w, at, SpellFx.PILLAR, c, 1, 9, null, 4, eternia.power.Vfx.Theme.SOUND); playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, .6f); }); }
        } else if (m == SPIN) {
            if (k == 3) mark(w, position(), 5.4, 12);
            if (k >= 12 && k <= 32 && k % 10 == 2) { playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3, .5f); for (LivingEntity e : foes(w, 8)) if (e.position().subtract(position()).horizontalDistance() < 5.4 && Math.abs(e.getY() - getY()) < 4) hit(w, e, .8, 1.2); }
        }
    }
    /** Did everybody do as Simon said? */
    private void judge(ServerLevel w) {
        int near = 0, bad = 0;
        for (LivingEntity e : foes(w, 24)) {
            near++; boolean x = (did.getOrDefault(e.getUUID(), 0) >> order.ordinal() & 1) == 1, good = order == Order.FREEZE ? !x : x == meant;
            if (good) { w.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + 1, e.getZ(), 10, .4, .6, .4, 0); continue; }
            bad++; e.damageCooldownTime = 0; beam(w, position().add(0, 5, 0), e.position().add(0, 1, 0), order.color); harm(w, e, 2.2, Element.LIGHT); shove(e, new Vec3(0, .5, 0)); playSound(SoundEvents.GUARDIAN_ATTACK, 3, 1.2f); if (e instanceof ServerPlayer p) DeepGear.tell(p, meant ? "Simon said: **" + order.word + "**" : "**Simon didn't say so!**");
        }
        if (bad > 0) { row = 0; playSound(SoundEvents.WITCH_CELEBRATE, 3, .6f); } else if (near > 0) { playSound(SoundEvents.PLAYER_LEVELUP, 2, .8f); if (++row >= ROW) { row = 0; next = tickCount + 260; later(2, () -> { stun(120); playSound(SoundEvents.TOTEM_USE, 2, .7f); }); } else next = Math.min(next, tickCount + 60); }
    }
    private static void beam(ServerLevel w, Vec3 from, Vec3 to, int rgb) { var dust = new net.minecraft.core.particles.DustParticleOptions(rgb, 2); Vec3 d = to.subtract(from); int n = (int) (d.length() * 2.4); for (int i = 0; i <= n; i++) { Vec3 q = from.add(d.scale(i / (double) n)); w.sendParticles(dust, q.x, q.y, q.z, 1, .06, .06, .06, 0); } }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.VILLAGER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SLIME_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.VILLAGER_DEATH; }
    @Override public float getVoicePitch() { return .45f; }
}
