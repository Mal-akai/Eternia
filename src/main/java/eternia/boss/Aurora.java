package eternia.boss;

import eternia.power.Element;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import eternia.power.Vfx;

/**
 * Aurora, and her brother Boris: the northern lights, in two parts. What no other beast does: there are two of them and one
 * life. Only the one who shines can be hurt, and they pass the light on. They always come from both sides at once.
 */
final class Aurora extends Elder implements Minion.Chief {
    private static final Move BITE = new Move("bite", 19), POUNCE = new Move("pounce", 30), CURTAIN = new Move("curtain", 40), CROUCH = new Move("crouch", 26), DASH = new Move("dash", 24);
    private static final List<Move> MOVES = List.of(BITE, POUNCE, CURTAIN, CROUCH, DASH);
    /** Poses of the brother, in the order of {@link Minion}. */
    static final int IDLE = 0, WALK = 1, P_BITE = 2, P_POUNCE = 3, P_CURTAIN = 4, P_CROUCH = 5, P_DASH = 6, P_STUNNED = 7; static final int SHARE = 4;
    private Minion boris; private boolean his, through, struckOne; private int since, until, blows; private Vec3 centre, from, to, hisFrom, hisTo; private final Set<UUID> run = new HashSet<>();

    Aurora(EntityType<? extends Boss> type, Level level) { super(type, level); }
    @Override protected List<Move> moves() { return MOVES; }
    @Override protected double pace() { return .32; }
    @Override protected double near() { return 3.2; }
    @Override protected float turn() { return 14; }
    @Override protected String fury() { return "They stop taking turns"; }
    Minion boris() { return boris; } boolean his() { return his; }

    @Override protected Move pick(ServerLevel w, LivingEntity t, double dist, double up) {
        since++; if (since % 4 == 3 && dist < 14) return CROUCH; if (dist < 4) return since % 5 == 0 ? CURTAIN : BITE;
        return dist < 16 ? since % 2 == 0 ? POUNCE : CURTAIN : null;
    }
    private Vec3 mirror(LivingEntity t) { return t.position().scale(2).subtract(position()); }
    @Override protected void act(ServerLevel w, Move m, int k, LivingEntity t) {
        if (m != DASH && m != POUNCE) halt();
        if (m == BITE) { if (k < 7 && t != null) face(t.position(), 16); if (k == 9) { sweep(w, 3.8, 48, 1.15, .4); playSound(SoundEvents.FOX_BITE, 2, .6f); } if (k == 15 && boris != null) bite(w, boris); }
        else if (m == POUNCE) {
            if (k == 2 && t != null) { from = position(); to = landing(w, from, t.position(), 14); mark(w, to, 2.6, 16); if (boris != null) { hisFrom = boris.position(); Vec3 q = t.position().add(t.getDeltaMovement().multiply(8, 0, 8)).add(scatter(2.5)); hisTo = new Vec3(q.x, floor(w, q), q.z); mark(w, hisTo, 2.6, 22); } playSound(SoundEvents.FOX_SCREECH, 2, .7f); }
            if (to == null) { halt(); return; } if (k < 9) { face(to, 30); halt(); return; }
            if (k <= 18) leap(from, to, (k - 8) / 10.0, 2.4); else halt(); if (k == 18) land(w, to);
            if (boris != null && hisTo != null && k >= 15 && k <= 24) { double u = (k - 14) / 10.0; Vec3 q = hisFrom.lerp(hisTo, u).add(0, Math.sin(u * Math.PI) * 2.4, 0); boris.setDeltaMovement(Vec3.ZERO); boris.setPos(q.x, q.y, q.z); boris.look(hisTo.subtract(hisFrom)); if (k == 24) { land(w, hisTo); hisTo = null; } }
        } else if (m == CURTAIN) {
            if (k < 6 && t != null) face(t.position(), 20); int n = furious() ? 2 : 1;
            for (int s = 0; s < n; s++) if (k == 4 + s * 12 && t != null) {
                Vec3 c = t.position(); double a = random.nextDouble() * Math.PI; for (int side = 0; side < 2; side++) { Vec3 d = new Vec3(Math.cos(a + side * Math.PI / 2), 0, Math.sin(a + side * Math.PI / 2)), across = new Vec3(-d.z, 0, d.x); int rgb = side == 0 ? 0x48f0a0 : 0xc060ff; for (int i = -1; i <= 1; i++) { Vec3 p = c.add(across.scale(i * 4.4)).subtract(d.scale(9)); p = new Vec3(p.x, c.y, p.z); Vec3 at = p; SpellFx.spawn(w, at.add(0, .3, 0), SpellFx.PATH, rgb, .35f, 20, d, 18, Vfx.Theme.LIGHT); later(20, () -> veil(w, at, d)); } } playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 3, .6f);
            }
        } else if (m == CROUCH) {
            int lock = furious() ? 18 : 13; if (t != null && k < lock) { Vec3 off = position().subtract(t.position()).multiply(1, 0, 1); off = off.lengthSqr() < .1 ? look().scale(-1) : off.normalize(); Vec3 want = t.position().add(off.scale(8.5)).subtract(position()).multiply(1, 0, 1); if (want.length() > .8 && !cliff(w, position().add(want.normalize().scale(1.5)))) rush(want.normalize(), Math.min(.8, want.length())); else halt(); face(t.position(), 360); centre = t.position(); }
            if (k == 1) playSound(SoundEvents.FOX_AGGRO, 2, .6f); if (k == lock && centre != null) { Vec3 d = centre.subtract(position()).multiply(1, 0, 1); line(w, position(), d.normalize(), d.length() * 2, CROUCH.ticks() - lock); playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 3, 1.6f); }
        } else if (m == DASH) dash(w, k);
    }
    private void bite(ServerLevel w, Minion m) { Vec3 look = Vec3.directionFromRotation(0, m.getYRot()); for (LivingEntity e : foes(w, 24)) { Vec3 off = e.position().subtract(m.position()); if (off.length() < 3.8 && off.normalize().dot(look) > .5) hit(w, e, 1.05, .3); } m.playSound(SoundEvents.FOX_BITE, 2, .5f); }
    private void land(ServerLevel w, Vec3 at) { strike(w, at, 2.7, 1.35, .7); dust(w, at, 40, 1); playSound(SoundEvents.MACE_SMASH_AIR, 1.6f, .8f); if (furious()) ring(at, .5, 8, .7, ParticleTypes.END_ROD); }
    /** A curtain of light falls along a line. */
    private void veil(ServerLevel w, Vec3 at, Vec3 d) { for (int j = 0; j < 18; j += 1) { Vec3 q = at.add(d.scale(j)); w.sendParticles(ParticleTypes.END_ROD, q.x, q.y + 1.4, q.z, 3, .1, 1, .1, .01); } SpellFx.spawn(w, at.add(0, 1.2, 0), SpellFx.BEAM, 0xa0ffd0, .5f, 8, d, 18, Vfx.Theme.LIGHT); for (LivingEntity e : along(w, at, d, 18, .7)) harm(w, e, 1, Element.LIGHT); playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 2, .7f); }
    private void dash(ServerLevel w, int k) {
        if (k < 1) return;
        if (centre == null || boris == null) { begin(NONE); return; } if (k == 1) { run.clear(); struckOne = false; playSound(SoundEvents.FOX_SCREECH, 3, .9f); from = centre.subtract(position()).multiply(1, 0, 1).normalize(); hisFrom = centre.subtract(boris.position()).multiply(1, 0, 1).normalize(); }
        if (cliff(w, position().add(from.scale(2)))) { halt(); return; } rush(from, .85); boris.heading = hisFrom; boris.run(.85); w.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 4, .2, .4, .2, .01); w.sendParticles(ParticleTypes.WITCH, boris.getX(), boris.getY() + 1, boris.getZ(), 4, .2, .4, .2, .01);
        for (LivingEntity e : foes(w, 22)) if ((getBoundingBox().inflate(.5).intersects(e.getBoundingBox()) || boris.getBoundingBox().inflate(.5).intersects(e.getBoundingBox())) && run.add(e.getUUID())) { struckOne = true; hit(w, e, 1.7, 1); }
        if (!struckOne && position().distanceTo(boris.position()) < 1.9) { centre = null; playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 3, .6f); playSound(SoundEvents.ANVIL_LAND, 1.2f, 1.4f); Vec3 mid = position().lerp(boris.position(), .5); w.sendParticles(ParticleTypes.FIREWORK, mid.x, mid.y + 1.2, mid.z, 60, .3, .3, .3, .25); later(1, () -> stun(furious() ? 90 : 115)); }
    }
    @Override protected void ended(ServerLevel w, Move m) { if (m == CROUCH && centre != null) begin(DASH); else if (m == DASH) centre = null; }

    /** Boris does what his sister does, on the other side. */
    @Override public void command(ServerLevel w, Minion m) {
        LivingEntity t = getTarget(); Move now = now(); m.setNoGravity(now == POUNCE && hisTo != null && ticksIn() >= 15);
        if (stunned()) { m.pose(P_STUNNED); m.setDeltaMovement(0, m.getDeltaMovement().y, 0); return; } if (now == DASH) { m.pose(P_DASH); return; }
        Vec3 goal = t == null ? position().add(Vec3.directionFromRotation(0, getYRot() + 120).scale(3)) : mirror(t); double speed = now == CROUCH ? .85 : .36; Vec3 off = goal.subtract(m.position()).multiply(1, 0, 1); boolean walks = false;
        if (now == BITE && ticksIn() > 5) m.pose(P_BITE); else if (now == CURTAIN) m.pose(P_CURTAIN); else if (now == POUNCE) { m.pose(ticksIn() < 6 ? IDLE : P_POUNCE); return; }
        else { walks = off.length() > .9 && !cliff(w, m.position().add(off.normalize().scale(1.2))); m.pose(walks ? WALK : now == CROUCH ? P_CROUCH : IDLE); }
        if (off.length() > 26) { Vec3 q = position(); m.snapTo(q.x, q.y, q.z); }
        if (walks) { Vec3 v = off.normalize().scale(Math.min(speed, off.length())); m.setDeltaMovement(v.x, m.horizontalCollision && m.onGround() ? .5 : m.getDeltaMovement().y, v.z); } else m.setDeltaMovement(0, m.getDeltaMovement().y, 0);
        m.look(t != null && (!walks || now == CROUCH) ? t.position().subtract(m.position()) : off);
    }
    @Override public void struck(ServerLevel w, Minion m, LivingEntity by, float amount) {
        if (!his && !stunned()) { dull(w, m.position(), by); return; } through = true; damageCooldownTime = 0; try { hurtServer(w, by instanceof ServerPlayer p ? damageSources().playerAttack(p) : damageSources().mobAttack(by), amount); } finally { through = false; }
    }
    private void dull(ServerLevel w, Vec3 at, LivingEntity by) { w.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_HIT, getSoundSource(), 2, .6f); w.sendParticles(ParticleTypes.POOF, at.x, at.y + 1.2, at.z, 10, .4, .5, .4, .02); if (by instanceof ServerPlayer p) SeaGear.say(p, "Only the one who **shines** can be hurt."); }
    @Override protected float struck(ServerLevel w, DamageSource source, float amount) {
        if (stunned()) return amount; if (!through && his) { if (source.getEntity() instanceof LivingEntity by) dull(w, position(), by); return 0; } if (damageCooldownTime <= 10 && ++blows >= SHARE) until = Math.min(until, tickCount + 6); return amount;
    }
    @Override protected void always(ServerLevel w) {
        super.always(w); if (isDeadOrDying()) return; if (boris == null || boris.isRemoved()) { Vec3 q = position().add(Vec3.directionFromRotation(0, getYRot() + 90).scale(2.4)); boris = Minion.put(w, SeaBosses.BORIS.get(), this, new Vec3(q.x, floor(w, q), q.z), Integer.MAX_VALUE); }
        if (getTarget() != null && !stunned() && tickCount > until) { his = !his; blows = 0; until = tickCount + (furious() ? 110 : 170); LivingEntity on = his ? boris : this; if (on != null) { SpellFx.spawn(w, on.position().add(0, 1.4, 0), SpellFx.FLASH, his ? 0xc060ff : 0x48f0a0, 3, 12, null, 0, Vfx.Theme.LIGHT); on.playSound(SoundEvents.BEACON_POWER_SELECT, 2, 1.5f); } }
        boolean fighting = getTarget() != null; setGlowingTag(fighting && (!his || stunned())); if (boris != null) boris.setGlowingTag(fighting && (his || stunned()));
        if (fighting && tickCount % 3 == 0) { LivingEntity on = his ? boris : this; if (on != null) w.sendParticles(his ? ParticleTypes.WITCH : ParticleTypes.HAPPY_VILLAGER, on.getX(), on.getY() + 1.6, on.getZ(), 3, .6, .7, .6, 0); }
        gauge(stunned() || !fighting ? null : his ? "Boris shines: hit the purple one" : "Aurora shines: hit the green one", Mth.clamp((until - tickCount) / 170.0, 0, 1), his ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.GREEN);
    }
    @Override protected void restart(ServerLevel w) { super.restart(w); his = false; blows = 0; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.FOX_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.FOX_DEATH; }
    @Override public float getVoicePitch() { return .6f; }
}
