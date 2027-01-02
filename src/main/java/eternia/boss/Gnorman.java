package eternia.boss;

import eternia.power.Element;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/** The Lawn Ornament. What no other boss does: he fishes for you, and his line is a tug of war. Run the other way and he is pulled off his feet. Tests running away on purpose. */
public final class Gnorman extends Boss {
    private static final Move CAST = new Move("cast", 38), TUG = new Move("tug", 110), BUTT = new Move("butt", 30), STAMP = new Move("stamp", 34), CALL = new Move("call", 44);
    private static final List<Move> MOVES = List.of(CAST, TUG, BUTT, STAMP, CALL);
    /** What gets through fired clay; what a fall costs him; ticks of pulling that fell him, and how many more for each gnome on the line; how many gnomes he calls. */
    static final float CLAY = .55f, BROKEN = .05f; static final int PULL = 36, EACH = 10, GNOMES = 3;
    private static final double REACH = 18, SNAP = 26;
    private LivingEntity caught; private Vec3 last = Vec3.ZERO; private int pulled, since = 200, dry;

    public Gnorman(EntityType<? extends Gnorman> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return share() < .5f ? .44 : .38; }
    @Override protected int rest() { return 16; }
    LivingEntity caught() { return caught; }
    int pulled() { return pulled; }
    int needed(ServerLevel w) { return PULL + EACH * props(w).size(); }

    @Override protected void always(ServerLevel w) {
        since++; dry++; if (now() != TUG) caught = null;
        int crew = props(w).size();
        if (getTarget() == null || stunned()) gauge(null, 0, null);
        else if (caught != null) gauge(crew > 0 ? "He has hooked somebody, and " + crew + " gnomes pull with him" : "He has hooked somebody. Run the other way!", (double) pulled / needed(w), BossEvent.BossBarColor.RED);
        else gauge(crew > 0 ? "Smash the gnomes before he casts" : "Solid clay: get on his hook and pull him over", 0, BossEvent.BossBarColor.YELLOW);
        int i = 0; for (Prop g : props(w)) queue(w, g, i++);
    }
    /** His gnomes stand in a row behind him, ready to pull. */
    private void queue(ServerLevel w, Prop g, int place) {
        Vec3 to = position().subtract(look().scale(2.4 + place * 1.3)), d = to.subtract(g.position()).multiply(1, 0, 1); float yaw = getYRot();
        if (d.length() < .15) return;
        Vec3 q = g.position().add(d.normalize().scale(Math.min(.45, d.length()))); g.glide(new Vec3(q.x, floor(w, q.add(0, .6, 0)), q.z), d.length() > 1 ? (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90 : yaw);
        if (tickCount % 8 == 0) w.playSound(null, g.blockPosition(), SoundEvents.DECORATED_POT_STEP, getSoundSource(), 1, 1.5f);
    }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (source.getEntity() == null || stunned()) return amount;
        playSound(SoundEvents.DECORATED_POT_HIT, 1.5f, .6f); return amount * CLAY;
    }
    void topple(ServerLevel w) {
        caught = null; LandBosses.bits(w, position().add(0, 2, 0), net.minecraft.world.level.block.Blocks.TERRACOTTA, 90, .8); playSound(SoundEvents.DECORATED_POT_SHATTER, 3, .4f); shake(w, 2, 0x8fd070);
        for (Prop g : props(w)) { LandBosses.bits(w, g.position(), net.minecraft.world.level.block.Blocks.TERRACOTTA, 20, .3); g.discard(); }
        hurtServer(w, w.damageSources().magic(), getMaxHealth() * BROKEN); stun(110);
    }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        int roll = random.nextInt(100); if (since > 260 && dist < 20 && props(w).isEmpty()) return CALL;
        if (dry > 220 && dist < 17) return CAST;
        if (dist < 4) return roll < 60 ? BUTT : STAMP;
        return dist < 17 && dry > 110 ? CAST : dist < 6 ? STAMP : null;
    }
    private void string(ServerLevel w, Vec3 to, int ticks) { Vec3 from = position().add(0, 1.9, 0).add(look().scale(.9)), d = to.subtract(from); eternia.vfx.SpellFx.spawn(w, from, eternia.vfx.SpellFx.CORD, 0xf0f0f0, .1f, ticks, d.normalize(), (float) d.length(), Vfx.Theme.PHYSICAL); }
    /** One tick of the tug of war. Whoever is hooked can walk, and every step away from him counts. */
    private void tug(ServerLevel w, int k) {
        LivingEntity e = caught; if (e == null || !e.isAlive() || e.level() != w || e.distanceTo(this) > SNAP) { caught = null; begin(BUTT); return; }
        Vec3 d = position().subtract(e.position()).multiply(1, 0, 1); double dist = d.length(); Vec3 in = dist < .01 ? look() : d.normalize(); face(e.position(), 20);
        double away = -e.position().subtract(last).multiply(1, 0, 1).dot(in); last = e.position();
        if (k % 2 == 0) string(w, e.position().add(0, e.getBbHeight() * .6, 0), 3);
        if (away > .05) {
            pulled++; if (dist > 4) { Vec3 q = position().add(in.scale(-Math.min(away, .3))); if (w.noCollision(this, getBoundingBox().move(q.subtract(position())).move(0, .6, 0))) setPos(q.x, floor(w, q.add(0, .6, 0)), q.z); }
            if (k % 5 == 0) { playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 2, .6f + pulled * .03f); dust(w, position(), 12, .6); }
            if (pulled >= needed(w)) { topple(w); return; }
        } else if (k % 16 == 0) { pulled = Math.max(0, pulled - 4); if (dist > 3) shove(e, in.scale(.5).add(0, .12, 0)); playSound(SoundEvents.LEAD_TIED, 2, .6f); }
        // He won: the one on the hook is hauled right in front of his hat.
        if (k == TUG.ticks() - 2) { shove(e, in.scale(Math.min(2.2, dist * .2)).add(0, .35, 0)); hit(w, e, 1.3, 0); caught = null; begin(BUTT); }
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        halt(); if (m == TUG) { tug(w, k); return; }
        if (t != null && k < 11) face(t.position(), 14);
        if (m == CAST) {
            if (k == 1) dry = 0; if (k == 2) playSound(SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), 2, .7f); if (k == 11) line(w, position(), look(), REACH, 8);
            if (k == 19) {
                playSound(SoundEvents.FISHING_BOBBER_THROW, 3, .5f); LivingEntity got = null; for (LivingEntity e : along(w, position(), look(), REACH, .9)) if (hit(w, e, 1, 0) && got == null) got = e;
                string(w, got != null ? got.position().add(0, 1, 0) : position().add(look().scale(REACH)).add(0, 1, 0), 8);
                if (got != null && got.isAlive()) { w.playSound(null, got.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, getSoundSource(), 2, .6f); begin(TUG); caught = got; last = got.position(); pulled = 0; }
            }
        }
        else if (m == BUTT) { if (k == 3) { mark(w, ahead(2.2), 2.1, 11); playSound(SoundEvents.WITCH_CELEBRATE, 1.6f, .7f); } if (k == 14) { playSound(SoundEvents.MACE_SMASH_GROUND, 2, .8f); dust(w, ahead(2.2), 40, 1); for (LivingEntity e : along(w, position(), look(), 4.4, 1.3)) crush(w, e, 2, .9); } }
        else if (m == STAMP) { if (k == 4) mark(w, position(), 3.6, 14); if (k == 19) { playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .8f); shake(w, 2, 0x8fd070); dust(w, position(), 80, 2); for (LivingEntity e : foes(w, 5)) if (e.position().subtract(position()).horizontalDistance() < 3.7 && e.getY() - getY() < 1) hit(w, e, 1.7, .8); ring(position(), .5, 12, 1, ParticleTypes.HAPPY_VILLAGER); } }
        else if (m == CALL) { since = 0; if (k == 10) playSound(SoundEvents.WITCH_CELEBRATE, 3, 1.3f); if (k == 20) for (int i = 0; i < GNOMES; i++) { double a = Math.PI * 2 * i / GNOMES + .6; Vec3 q = position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7); q = new Vec3(q.x, floor(w, q), q.z); if (prop(w, LandBosses.gardenGnome, q) != null) dust(w, q, 20, .4); } }
    }
    @Override protected void restart(ServerLevel w) { caught = null; pulled = 0; dry = 0; since = 200; }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource s) { return SoundEvents.DECORATED_POT_HIT; }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound() { return SoundEvents.WITCH_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
