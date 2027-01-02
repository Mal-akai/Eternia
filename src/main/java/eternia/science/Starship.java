package eternia.science;

import eternia.text.Voice;
import eternia.text.Emphasis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Starship. It throws fused hydrogen out behind it and goes the other way. Fusion throws it a thousand times as hard
 * as fire does, so it needs a cell of fuel and not a tower of it.
 */
public final class Starship extends Craft {
    static final int SEATS = 6;
    /** Metres a second flat out, up and down, seconds one cell of Heavy Hydrogen lasts, and the height where the sky ends. */
    static final double FAST = 45, CLIMB = 22, CELL = 600, SKY = 420, ARRIVES = 330;
    private static final EntityDataAccessor<Boolean> FIRE = SynchedEntityData.defineId(Starship.class, EntityDataSerializers.BOOLEAN);
    private Vec3 speed = Vec3.ZERO;
    private float turn;
    public Starship(EntityType<? extends Starship> type, Level level) { super(type, level); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(FIRE, false); }

    /** Seconds of flight left, the cell that is burning included. */
    double left() { double n = fuel; for (var s : getItemStacks()) if (s.is(Science.DEUTERIUM.get())) n += s.getCount() * CELL; return n; }
    private boolean burn() {
        if (fuel <= 0) for (var s : getItemStacks()) if (s.is(Science.DEUTERIUM.get())) { s.shrink(1); fuel = CELL; break; }
        if (fuel <= 0) return false;
        fuel -= .05;
        return true;
    }

    @Override public void tick() {
        super.tick();
        if (getHurtTime() > 0) setHurtTime(getHurtTime() - 1);
        if (getDamage() > 0) setDamage(getDamage() - 1);
        if (level() instanceof ServerLevel l) {
            var pilot = getFirstPassenger() instanceof ServerPlayer p ? p : null;
            fly(l, pilot == null ? Input.EMPTY : pilot.getLastClientInput());
            if (pilot != null && tickCount % 10 == 0) pilot.sendOverlayMessage(Emphasis.CHAT.of(report(l)));
            if (getY() > SKY) cross(l);
        } else if (entityData.get(FIRE)) {
            var back = Vec3.directionFromRotation(0, getYRot()).scale(-2.6);
            for (int side = -1; side < 2; side += 2) level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + back.x + back.z * .3 * side, getY() + .6, getZ() + back.z - back.x * .3 * side, back.x * .06, -.05, back.z * .06);
        }
    }

    /** One tick. With power it hangs in the air by itself; without, it glides down. */
    void fly(ServerLevel l, Input in) {
        boolean want = in.forward() || in.backward() || in.jump() || !onGround() && !getPassengers().isEmpty();
        boolean on = want && !Stars.Dormancy.sleeps(l, position()) && burn();
        if (on != entityData.get(FIRE)) entityData.set(FIRE, on);
        if (on && tickCount % 12 == 0) l.playSound(null, blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.NEUTRAL, 1.5f, .5f);
        if (in.left() != in.right()) turn = Math.clamp(turn + (in.right() ? .4f : -.4f), -3.5f, 3.5f); else turn *= .85f;
        if (!onGround()) setYRot(getYRot() + turn);
        var to = on ? Vec3.directionFromRotation(0, getYRot()).scale(in.forward() ? FAST : in.backward() ? -FAST * .3 : 0).add(0, in.jump() ? CLIMB : in.sprint() ? -CLIMB : 0, 0) : new Vec3(speed.x * .98, -6, speed.z * .98);
        speed = speed.lerp(to, .06);
        if (isInWater()) speed = new Vec3(speed.x * .95, Math.max(speed.y, .5), speed.z * .95);
        var before = position();
        setDeltaMovement(speed.scale(.05));
        move(MoverType.SELF, getDeltaMovement());
        var went = position().subtract(before).scale(20);
        if (horizontalCollision) speed = new Vec3(went.x, speed.y, went.z);
        if (verticalCollision) speed = new Vec3(speed.x * (onGround() && !on ? .6 : 1), 0, speed.z * (onGround() && !on ? .6 : 1));
        for (var e : getPassengers()) e.resetFallDistance();
        resetFallDistance();
    }
    /** Above the sky: on to the other world, or home, with everybody aboard. Returns the ship there, or null. */
    Entity cross(ServerLevel l) {
        boolean home = l.dimension().equals(Level.OVERWORLD);
        var to = home || l.dimension().equals(Stars.XENAR) ? l.getServer().getLevel(home ? Stars.XENAR : Level.OVERWORLD) : null;
        if (to == null) { setPos(getX(), SKY, getZ()); speed = new Vec3(speed.x, Math.min(0, speed.y), speed.z); return null; }
        for (var e : getIndirectPassengers()) if (e instanceof ServerPlayer p) Voice.WORLD.say(home ? "Xenar, world of the Xenari" : "Home", home ? "{-There is no Mana here}, and you weigh **half**. **Climb above the sky** again to go home." : "").to(p);
        speed = new Vec3(0, -CLIMB / 2, 0);
        return teleport(new TeleportTransition(to, new Vec3(getX(), ARRIVES, getZ()), Vec3.ZERO, getYRot(), getXRot(), TeleportTransition.PLACE_PORTAL_TICKET));
    }
    String report(ServerLevel l) {
        double left = left();
        String fuel = left <= 0 ? "{-no fuel! Press E and put Heavy Hydrogen in}" : "fuel **" + Math.max(1, Math.round(left / 60)) + " min**";
        boolean goes = l.dimension().equals(Level.OVERWORLD) || l.dimension().equals(Stars.XENAR);
        return "**Jump** up, **Sprint** down • height **" + Math.round(getY()) + (goes ? " of " + Math.round(SKY) + "** to leave the world • " : "** • ") + fuel;
    }

    @Override int seats() { return SEATS; }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) {
        int i = Math.max(0, getPassengers().indexOf(e));
        return new Vec3(i % 2 == 0 ? .5 : -.5, .7, 1.2 - i / 2 * 1.1).yRot(-getYRot() * (float) (Math.PI / 180));
    }
    @Override protected Item getDropItem() { return Science.STARSHIP_ITEM.get(); }
}
