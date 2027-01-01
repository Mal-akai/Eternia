package eternia.boss;

import eternia.model.Pose;
import eternia.power.Element;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A ram who wears a thunderstorm. What no other beast does: what you knock off her is your shelter. Her wool lies about in
 * tufts, and when she charges the ground only those beside one are safe. She wants it back, so don't waste it.
 */
public final class Cumulonimbaa extends Boss {
    private static final Move BUTT = new Move("butt", 24), PAW = new Move("paw", 24), CHARGE = new Move("charge", 32), BLEAT = new Move("bleat", 64), HAIL = new Move("hail", 44), BOUNCE = new Move("bounce", 34), REGROW = new Move("regrow", 32);
    private static final List<Move> MOVES = List.of(BUTT, PAW, CHARGE, BLEAT, HAIL, BOUNCE, REGROW);
    /** Banks of wool, the share of her life that goes with each, ticks into the bleat when the ground strikes, ticks between two, its reach, and how near a tuft is near enough. */
    static final int WOOL = 5, STRIKES = 50, NEXT = 280; static final float BANK = .15f; static final double REACH = 15, BESIDE = 2;

    private float next = 1 - BANK; private int flood; private boolean shorted; private Vec3 heading = Vec3.ZERO, to = Vec3.ZERO; private final Set<UUID> hitBy = new HashSet<>();

    public Cumulonimbaa(EntityType<? extends Boss> type, Level level) { super(type, level); state(WOOL); }
    @Override protected List<Move> moves() { return MOVES; }
    int wool() { return state(); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) { return source.is(DamageTypes.LIGHTNING_BOLT) ? 0 : stunned() ? amount : amount * (1 - .08f * state()); }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        if (tickCount > flood && dist < 12) return BLEAT;
        if (dist > 6 || up > 3) return switch (random.nextInt(4)) { case 0 -> HAIL; case 1 -> up < 4 ? BOUNCE : HAIL; default -> up < 2 ? PAW : HAIL; };
        if (dist > near() + 1.2) return random.nextInt(4) == 0 ? BOUNCE : null;
        return switch (random.nextInt(6)) { case 0 -> BOUNCE; case 1 -> HAIL; case 2 -> PAW; default -> BUTT; };
    }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != CHARGE && m != BOUNCE) halt();
        if (m == BUTT) { if (t != null && k < 9) face(t.position(), 9); if (k == 12) { playSound(SoundEvents.GOAT_RAM_IMPACT, 2, .7f); sweep(w, 4.4, 50, 1.1, .9); } }
        else if (m == PAW) { if (t != null && k < 18) { face(t.position(), 10); heading = look(); } if (k % 9 == 1) { dust(w, ahead(1.6), 14, .4); playSound(SoundEvents.GOAT_STEP, 2, .6f); } if (k == 18) { heading = look(); line(w, position(), heading, 14, 8); } }
        else if (m == CHARGE) { if (k == 1) { hitBy.clear(); playSound(SoundEvents.GOAT_PREPARE_RAM, 2, .7f); } if (k > 24 || cliff(w, position().add(heading.scale(2.4))) || k > 4 && horizontalCollision && onGround() && getDeltaMovement().horizontalDistance() < .1) { halt(); return; } rush(heading, .62); ram(w, hitBy, 1.3, 1.1); if (k % 3 == 0) { dust(w, position(), 10, .8); w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.6, getZ(), 4, .8, .6, .8, .02); } }
        else if (m == HAIL) { if (k >= 10 && k <= 34 && k % 6 == 4) for (LivingEntity e : foes(w, 24)) for (int i = 0; i < 2; i++) { Vec3 at = e.position().add(i == 0 ? scatter(.6) : scatter(4)); lob(w, new Vec3(at.x, floor(w, at), at.z), 1.8, 22, .7, ParticleTypes.SNOWFLAKE, q -> playSound(SoundEvents.GLASS_BREAK, .8f, 1.5f)); } }
        else if (m == BOUNCE) {
            if (k == 2 && t != null) { Vec3 at = t.position(); to = new Vec3(at.x, floor(w, at), at.z); mark(w, to, 3.2, 23); }
            if (k < 10) { halt(); face(to, 20); }
            if (k == 10) { Vec3 d = to.subtract(position()); setDeltaMovement(d.x / 14, .62 + Math.max(0, d.y) * .05, d.z / 14); playSound(SoundEvents.SLIME_BLOCK_HIT, 2, .7f); }
            else if (k > 10 && k < 24) { Vec3 d = to.subtract(position()); int left = 25 - k; setDeltaMovement(d.x / left, getDeltaMovement().y, d.z / left); }
            if (k >= 24) halt();
            if (k == 25) { strike(w, position(), 3.2, 1.3, .7); dust(w, position(), 40, 1.6); w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + .4, getZ(), 30, 1.8, .2, 1.8, .06); playSound(SoundEvents.WOOL_FALL, 3, .6f); }
        } else if (m == BLEAT) bleat(w, k);
        else if (m == REGROW && k == 18) { Prop p = props(w).stream().findFirst().orElse(null); if (p != null) { p.discard(); w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 2, getZ(), 40, 1, 1, 1, .05); heal(getMaxHealth() * .05f); state(Math.min(WOOL, state() + 1)); playSound(SoundEvents.GENERIC_EAT.value(), 2, .7f); } }
    }
    private void bleat(ServerLevel w, int k) {
        if (k == 1) { shorted = false; if (props(w).isEmpty()) tuft(w); playSound(SoundEvents.GOAT_SCREAMING_AMBIENT, 3, .6f); mark(w, position(), REACH, STRIKES); }
        if (k < STRIKES) {
            for (int i = 0; i < 4 + k / 4; i++) { double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * REACH; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, floor(w, q) + .1, q.z, 1, 0, .1, 0, 0); }
            if (k % 5 == 0) for (Prop p : props(w)) for (int i = 0; i < 10; i++) { double a = i * Math.PI / 5; w.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + Math.cos(a) * BESIDE, p.getY() + .2, p.getZ() + Math.sin(a) * BESIDE, 1, 0, 0, 0, 0); }
            if (k % 8 == 0) playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, .5f, 1 + k * .015f); return;
        }
        if (k != STRIKES) return; var tufts = props(w); boolean near = false, all = true; var used = new HashSet<Prop>();
        for (LivingEntity e : foes(w, REACH)) {
            if (e.position().subtract(position()).horizontalDistance() > REACH) continue; near = true; Prop by = null;
            for (Prop p : tufts) if (p.position().subtract(e.position()).horizontalDistance() < BESIDE + e.getBbWidth() * .5 && Math.abs(p.getY() - e.getY()) < 3) by = p;
            if (by != null) { used.add(by); continue; } all = false; harm(w, e, 1.6, Element.LIGHTNING); w.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + 1, e.getZ(), 30, .4, .8, .4, .2);
        }
        for (Prop p : used) { w.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .5, p.getZ(), 24, .5, .4, .5, .05); p.discard(); }
        shake(w, 1, 0xbfefff); playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1, 1.3f);
        if (near && all) { Kettledrum.bolt(w, position()); flood = tickCount + NEXT; stun(100); } else shorted = near;
    }
    @Override protected void ended(ServerLevel w, Move m) {
        if (m == PAW) begin(CHARGE);
        else if (m == BLEAT) { flood = tickCount + NEXT; if (shorted && !props(w).isEmpty() && state() < WOOL) begin(REGROW); }
    }
    private void tuft(ServerLevel w) {
        Vec3 at = position();
        for (int i = 0; i < 24; i++) { double a = random.nextDouble() * Math.PI * 2, r = 4 + random.nextDouble() * 4; Vec3 q = position().add(Math.cos(a) * r, 0, Math.sin(a) * r); q = new Vec3(q.x, floor(w, q), q.z); if (Math.abs(q.y - getY()) < 3 && w.getFluidState(net.minecraft.core.BlockPos.containing(q)).isEmpty() && w.noCollision(new net.minecraft.world.phys.AABB(q, q).inflate(.6, 0, .6).expandTowards(0, 1.1, 0).move(0, .05, 0))) { at = q; break; } }
        if (prop(w, HighBosses.TUFT, at) != null) { w.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .5, at.z, 16, .5, .3, .5, .03); playSound(SoundEvents.SHEEP_SHEAR, 2, .8f); }
    }
    @Override protected void always(ServerLevel w) {
        if (getTarget() == null) { gauge(null, 0, null); return; }
        while (share() < next && next > .2f) { next -= BANK; if (state() > 0) { state(state() - 1); tuft(w); } }
        if (now() == BLEAT && ticksIn() < STRIKES) gauge("The ground is charging! Stand beside a tuft of wool!", 1 - ticksIn() / (double) STRIKES, BossEvent.BossBarColor.RED);
        else gauge(state() == 0 ? "She is bald! Nothing softens your blows" : "Wool: blows do " + state() * 8 + "% less", state() / (double) WOOL, BossEvent.BossBarColor.WHITE);
    }
    @Override protected void begun(ServerLevel w, LivingEntity by) { flood = tickCount + 160; }
    @Override protected void restart(ServerLevel w) { next = 1 - BANK; state(WOOL); flood = 0; }
    @Override protected void arriving(ServerLevel w, int k) { w.sendParticles(ParticleTypes.CLOUD, getX(), getY() + Math.max(0, 3 - k * .1), getZ(), 6, 1.4, .3, 1.4, .02); if (k == 24) playSound(SoundEvents.GOAT_SCREAMING_AMBIENT, 2, .7f); }
    @Override public void bend(Pose pose, float partial) { for (int i = state(); i < WOOL; i++) { int b = pose.bone("wool" + (WOOL - 1 - i)); if (b >= 0) pose.setScale(b, 0, 0, 0); } }
}
