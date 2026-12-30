package eternia.science;

import eternia.text.Emphasis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The car, the motorbike and the motorboat. Their engines burn gas made from coal, as real cars did when petrol was
 * short, and a fifth of the heat reaches the wheels. Tyres can only push, brake and turn as hard as the ground grips them.
 */
final class Motor extends Craft {
    enum Kind {
        /** Kilograms empty, watts, air drag (drag coefficient times square metres), tightest turn in metres, seats. */
        CAR(900, 20000, .9, 5, 4), BIKE(180, 10000, .6, 3, 2), BOAT(300, 20000, 0, 5, 3);
        final double mass, power, drag, turn; final int seats;
        Kind(double mass, double power, double drag, double turn, int seats) { this.mass = mass; this.power = power; this.drag = drag; this.turn = turn; this.seats = seats; }
    }
    /** How hard tyres can push compared with the weight on them, and the share of the weight that rolling costs. */
    enum Ground {
        ROAD("road", .8, .015), GRAVEL("gravel", .6, .03), DIRT("soft ground", .5, .06), SAND("sand or snow", .35, .15), ICE("{-ice}", .1, .01), WATER("{-water}", .1, .3), AIR("air", 0, 0);
        final String word; final double grip, roll;
        Ground(String word, double grip, double roll) { this.word = word; this.grip = grip; this.roll = roll; }
    }
    static final double G = 9.81, AIR = 1.225, HEAT = .2, CREW = 80, HULL = 5, WAKE = 5.8;
    private static final EntityDataAccessor<Boolean> ON = SynchedEntityData.defineId(Motor.class, EntityDataSerializers.BOOLEAN);

    final Kind kind;
    /** Metres a second. */
    Vec3 speed = Vec3.ZERO;
    private double turn;

    Motor(EntityType<? extends Motor> type, Level level, Kind kind) { super(type, level); this.kind = kind; }
    @Override int seats() { return kind.seats; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(ON, false); }
    @Override public float maxUpStep() { return kind == Kind.BOAT ? 0 : 1; }

    static Ground ground(Level l, BlockPos at) {
        var s = l.getBlockState(at);
        if (s.isAir()) return Ground.AIR;
        if (s.getBlock().getFriction() > .9f) return Ground.ICE;
        if (s.is(BlockTags.SAND) || s.is(BlockTags.SNOW) || s.is(Blocks.SOUL_SAND) || s.is(Blocks.MUD)) return Ground.SAND;
        if (s.is(Blocks.GRAVEL) || s.is(Blocks.DIRT_PATH)) return Ground.GRAVEL;
        return s.is(BlockTags.MINEABLE_WITH_SHOVEL) || s.is(BlockTags.LEAVES) ? Ground.DIRT : Ground.ROAD;
    }
    /** The top of the water this is in, or minus infinity. */
    private double surface(Level l) {
        double top = Double.NEGATIVE_INFINITY;
        for (int y = (int) Math.floor(getY() - .3); y <= getY() + 2; y++) {
            var q = BlockPos.containing(getX(), y, getZ());
            var f = l.getFluidState(q);
            if (f.is(FluidTags.WATER)) top = y + f.getHeight(l, q);
        }
        return top;
    }

    @Override public void tick() {
        super.tick();
        if (getHurtTime() > 0) setHurtTime(getHurtTime() - 1);
        if (getDamage() > 0) setDamage(getDamage() - 1);
        if (level() instanceof ServerLevel l) {
            var pilot = getFirstPassenger() instanceof ServerPlayer p ? p : null;
            drive(l, pilot == null ? Input.EMPTY : pilot.getLastClientInput());
            if (pilot != null && tickCount % 10 == 0) pilot.sendOverlayMessage(Emphasis.CHAT.of(report()));
        } else if (entityData.get(ON) && tickCount % 3 == 0) {
            var back = Vec3.directionFromRotation(0, getYRot()).scale(-getBbWidth() * .8);
            level().addParticle(ParticleTypes.SMOKE, getX() + back.x, getY() + .4, getZ() + back.z, back.x * .03, .02, back.z * .03);
        }
    }

    /** One tick, from the driver's keys. */
    void drive(ServerLevel l, Input in) {
        int crew = getPassengers().size();
        double mass = kind.mass + crew * CREW, dt = .05;
        double top = surface(l), depth = top - getY();
        boolean boat = kind == Kind.BOAT, wet = depth > (boat ? 0 : .5);
        var under = wet ? Ground.WATER : onGround() ? ground(l, getOnPos()) : Ground.AIR;
        var ahead = Vec3.directionFromRotation(0, getYRot());
        double f = speed.x * ahead.x + speed.z * ahead.z;
        var side = new Vec3(speed.x - ahead.x * f, 0, speed.z - ahead.z * f);
        double grip = boat ? 3 : under.grip * G;   // the most the tyres can change the speed in a second

        // Engine and brakes. Power is force times speed, so the push fades as the speed grows.
        boolean touch = boat ? wet : under != Ground.AIR && !wet;
        int way = touch && crew > 0 ? in.forward() == in.backward() ? 0 : in.forward() ? 1 : -1 : 0;
        boolean brake = touch && (in.jump() || way * f < -.5);
        double push = 0;
        if (way != 0 && !brake && (way > 0 || f > -5)) {
            double watts = kind.power * (way > 0 ? 1 : .3), force = Math.min((boat ? .5 : 1) * watts / Math.max(Math.abs(f), 2), grip * mass);
            if (stoke(watts / HEAT * dt)) push = way * force;
        }
        boolean on = push != 0;
        if (on != entityData.get(ON)) entityData.set(ON, on);
        double slow = boat ? wet ? WAKE * f * f : .5 * G * mass : .5 * AIR * kind.drag * f * f + under.roll * G * mass;
        if (brake) slow += grip * mass * .9;
        double next = f + push / mass * dt;
        double lose = Math.min(Math.abs(next), slow / mass * dt);
        next -= Math.signum(next) * lose;

        // Steering turns the body. The tyres then have to drag the old direction round with it, and can only do so much: that is a skid.
        int wheel = in.left() == in.right() || crew == 0 ? 0 : in.right() ? 1 : -1;
        double most = touch ? Math.min(Math.abs(next) / kind.turn, boat ? 1.2 : 1.3 * grip / Math.max(1, Math.abs(next))) : 0;
        turn += (wheel * Math.min(most, 1.8) * (next < 0 ? -1 : 1) - turn) * (touch ? .3 : 0);
        setYRot(getYRot() + (float) Math.toDegrees(turn * dt));
        double slip = side.length(), keep = slip < 1e-4 ? 0 : Math.max(0, slip - (touch ? grip : 0) * dt) / slip;

        double up = speed.y;
        if (boat && wet) {   // it floats where the water it pushes away weighs as much as it does
            double draught = mass / (1000 * HULL);
            up = (up + G * (Math.min(depth, .6) / draught - 1) * dt) * .75;
            up = Math.clamp(up, -3, 3);
        } else if (wet) { up = Math.min(up + 2 * dt, .6); next *= .9; }
        else up -= G * dt * (onGround() ? 1 : 1.6);   // Minecraft's own gravity is stronger than ours, so a car that kept to 9.81 would seem to hang
        speed = new Vec3(ahead.x * next + side.x * keep, up, ahead.z * next + side.z * keep);

        hit(l, mass);
        double fast = Math.hypot(speed.x, speed.z);
        var before = position();
        boolean ground = onGround();
        setDeltaMovement(speed.scale(dt));
        move(MoverType.SELF, getDeltaMovement());
        var went = position().subtract(before).scale(20);
        double now = Math.hypot(went.x, went.z), rise = getY() - before.y;
        if (horizontalCollision) {
            crash(l, fast - now);
            speed = new Vec3(went.x, speed.y, went.z);
        }
        if (ground && rise > .1 && !wet) {   // climbing a step takes its energy out of the speed
            double left = Math.sqrt(Math.max(1, now * now - 2 * G * rise)) / Math.max(1, now);
            speed = new Vec3(speed.x * Math.min(1, left), 0, speed.z * Math.min(1, left));
        }
        if (verticalCollision) speed = new Vec3(speed.x, onGround() ? -.5 : 0, speed.z);
        if (getFluidHeight(FluidTags.WATER) > 0 || onGround() || wet) resetFallDistance();
        for (var e : getPassengers()) e.resetFallDistance();
        int beat = Math.max(2, 7 - (int) (Math.abs(next) / 5));
        if (on && tickCount % beat == 0) l.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.NEUTRAL, .35f, (float) Math.min(2, .7 + Math.abs(next) / 25));
    }
    /** Hitting a wall: harm goes with the square of the speed that is lost. */
    private void crash(ServerLevel l, double lost) {
        if (lost < 10) return;
        for (var e : getPassengers()) e.hurtServer(l, l.damageSources().flyIntoWall(), (float) (lost * lost / 100));
        l.playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, .6f, .7f);
    }
    /** Anyone in the way is hit with the energy of the speed, and the car loses the momentum they gain. */
    private void hit(ServerLevel l, double mass) {
        double v = Math.hypot(speed.x, speed.z);
        if (v < 5) return;
        var pilot = getFirstPassenger();
        for (var e : l.getEntitiesOfClass(LivingEntity.class, getBoundingBox().expandTowards(speed.x / 20, 0, speed.z / 20).inflate(.1, 0, .1), e -> e.isAlive() && !e.isSpectator() && !isPassengerOfSameVehicle(e) && !e.isPassenger())) {
            if (pilot instanceof Player p && e instanceof Player o && !p.canHarmPlayer(o)) continue;
            if (!e.hurtServer(l, Shots.named(l.damageSources().thrown(this, pilot), "death.attack.eternia.run_over"), (float) (e instanceof net.minecraft.world.entity.player.Player ? eternia.power.Scaling.shot(v * v / 40, e.getMaxHealth()) : v * v / 40))) continue;
            e.push(speed.x / 20, .25, speed.z / 20);
            e.syncVelocity = true;
            speed = speed.multiply(mass / (mass + CREW), 1, mass / (mass + CREW));
        }
    }

    String report() {
        double v = Math.hypot(speed.x, speed.z);
        var under = onGround() ? ground(level(), getOnPos()) : Ground.AIR;
        return "**" + Math.round(v * 3.6) + " km/h**" + (kind == Kind.BOAT || under == Ground.AIR ? "" : " • " + under.word) + " • " + gauge();
    }

    /** The driver looks where the vehicle turns, and can still look around. */
    @Override protected void positionRider(Entity e, Entity.MoveFunction move) {
        super.positionRider(e, move);
        if (!level().isClientSide() || !e.isLocalInstanceAuthoritative()) return;
        float by = net.minecraft.util.Mth.wrapDegrees(getYRot() - yRotO);
        e.setYRot(e.getYRot() + by);
        e.setYHeadRot(e.getYHeadRot() + by);
    }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) {
        int i = Math.max(0, getPassengers().indexOf(e));
        var seat = switch (kind) {
            case CAR -> new Vec3(i % 2 == 0 ? .42 : -.42, .3, i < 2 ? .15 : -.75);
            case BIKE -> new Vec3(0, .55, i == 0 ? .05 : -.55);
            case BOAT -> new Vec3(i == 0 ? 0 : i == 1 ? .4 : -.4, .05, i == 0 ? -.6 : .4);
        };
        return seat.yRot(-getYRot() * (float) (Math.PI / 180));
    }
    @Override protected Item getDropItem() { return (kind == Kind.CAR ? Science.CAR_ITEM : kind == Kind.BIKE ? Science.BIKE_ITEM : Science.BOAT_ITEM).get(); }
}
