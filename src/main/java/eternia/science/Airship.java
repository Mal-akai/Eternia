package eternia.science;

import eternia.text.Emphasis;
import java.util.Locale;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/**
 * A hot-air airship. The pilot holds jump to burn coal from the hold, and the hotter the air in the envelope the more it
 * lifts. The server flies it, from the keys the pilot holds; every client only follows.
 */
public final class Airship extends VehicleEntity implements HasCustomInventoryScreen, ContainerEntity {
    /** Cubic metres of air, density of cold air (kg/m³), its temperature (kelvin), and the ship's own weight in kilograms. */
    static final double VOLUME = 2200, DENSE = 1.2, COLD = 288, SHIP = 250, CREW = 80, HOTTEST = 100;
    /** Watts of the burner, watts lost for each degree above the air outside, joules to warm all the air by one degree. */
    static final double BURNER = 3e6, LOSS = 4000, WARM = VOLUME * DENSE * 1005, THRUST = 2500, ENGINE = 16000 / .07;
    static final int SEATS = 4;
    private static final EntityDataAccessor<Float> HEAT = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FIRE = SynchedEntityData.defineId(Airship.class, EntityDataSerializers.BOOLEAN);

    private NonNullList<ItemStack> hold = NonNullList.withSize(27, ItemStack.EMPTY);
    private ResourceKey<LootTable> loot;
    private long lootSeed;
    /** Joules left from the coal already on the fire. */
    double fuel;
    private Vec3 speed = Vec3.ZERO;   // metres a second
    private float turn;

    public Airship(EntityType<? extends Airship> type, Level level) { super(type, level); blocksBuilding = true; }

    /** Kilograms of lift: cold air pushed aside, less the hot air that takes its place. */
    static double lift(double celsius) { return VOLUME * DENSE * (1 - COLD / (celsius + 273)); }
    /** Degrees Celsius at which it neither rises nor sinks with this many aboard. */
    static double balance(int crew) { return COLD / (1 - (SHIP + crew * CREW) / (VOLUME * DENSE)) - 273; }
    double heat() { return entityData.get(HEAT); }
    void heat(double celsius) { entityData.set(HEAT, (float) celsius); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(HEAT, 15f); b.define(FIRE, false); }
    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this, 3); }

    private boolean stoke(double joules) {
        while (fuel < joules) {
            boolean found = false;
            for (int i = 0; i < hold.size() && !found; i++) {
                double n = Works.fuel(hold.get(i));
                if (n <= 0) continue;
                hold.get(i).shrink(1);
                fuel += Works.COAL * n;
                found = true;
            }
            if (!found) return false;
        }
        fuel -= joules;
        return true;
    }

    @Override public void tick() {
        super.tick();
        if (getHurtTime() > 0) setHurtTime(getHurtTime() - 1);
        if (getDamage() > 0) setDamage(getDamage() - 1);
        if (level() instanceof ServerLevel l) {
            var pilot = getFirstPassenger() instanceof ServerPlayer p ? p : null;
            fly(l, pilot == null ? Input.EMPTY : pilot.getLastClientInput(), eternia.world.Wind.strong(l) ? eternia.world.Wind.direction(l.getGameTime()).scale(4) : Vec3.ZERO);
            if (pilot != null && tickCount % 10 == 0) pilot.sendOverlayMessage(Emphasis.CHAT.of(report()));
        } else {
            if (entityData.get(FIRE)) level().addParticle(ParticleTypes.FLAME, getX(), getY() + 2.1, getZ(), 0, .08, 0);
        }
    }

    /** One tick. The wind is in metres a second. */
    void fly(ServerLevel l, Input in, Vec3 wind) {
        boolean burn = in.jump() && heat() < HOTTEST && stoke(BURNER / 20);
        if (burn != entityData.get(FIRE)) entityData.set(FIRE, burn);
        if (burn && tickCount % 10 == 0) l.playSound(null, blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, .4f, .6f);
        double t = heat(), watts = (burn ? BURNER : 0) - LOSS * (t - 15);
        t += watts / 20 / WARM;
        if (in.sprint()) t -= (t - 15) * .06 / 20;   // the vent lets out 6% of the hot air a second
        heat(Math.max(15, t));

        int crew = getPassengers().size();
        double mass = SHIP + crew * CREW, up = (lift(t) - mass) * 9.81, all = mass + VOLUME * DENSE;   // the air inside has to be moved along too
        var air = speed.subtract(wind);
        boolean ground = onGround();
        boolean drive = (in.forward() || in.backward()) && !ground && stoke(ENGINE / 20);
        if (in.left() != in.right()) turn = Math.clamp(turn + (in.right() ? .15f : -.15f), -1.5f, 1.5f); else turn *= .9f;
        if (!ground) setYRot(getYRot() + turn);
        var ahead = Vec3.directionFromRotation(0, getYRot()).scale(drive ? (in.forward() ? THRUST : -THRUST * .5) : 0);
        double flat = Math.hypot(air.x, air.z);
        double ax = (ahead.x - 60 * flat * air.x) / all, az = (ahead.z - 60 * flat * air.z) / all, ay = (up - 96 * Math.abs(air.y) * air.y) / all;
        speed = speed.add(ax / 20, ay / 20, az / 20);
        if (ground && up <= 0) speed = new Vec3(speed.x * .7, Math.max(-.5, speed.y), speed.z * .7);
        if (isInWater()) speed = new Vec3(speed.x * .95, Math.max(speed.y, .3), speed.z * .95);
        var before = position();
        setDeltaMovement(speed.scale(.05));
        move(MoverType.SELF, getDeltaMovement());
        var went = position().subtract(before).scale(20);
        if (horizontalCollision) speed = new Vec3(went.x, speed.y, went.z);
        if (verticalCollision) speed = new Vec3(speed.x, 0, speed.z);
        for (var e : getPassengers()) e.resetFallDistance();
        resetFallDistance();
    }

    String report() {
        double n = Works.count(hold) + fuel / Works.COAL, net = lift(heat()) - SHIP - getPassengers().size() * CREW;
        return "**" + Math.round(heat()) + " °C** " + (net > 15 ? "{+rising}" : net < -15 ? "{-sinking, needs " + Math.round(balance(getPassengers().size())) + " °C}" : "level") + " • height **" + Math.round(getY())
            + "** • " + (n < .05 ? "{-no coal! Press E and put some in}" : "coal **" + String.format(Locale.ROOT, "%.1f", n) + "**");
    }

    // ---- riding ----

    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < SEATS; }
    @Override public LivingEntity getControllingPassenger() { return null; }
    @Override protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) {
        int i = Math.max(0, getPassengers().indexOf(e));
        return new Vec3(i == 0 ? 0 : i == 3 ? 0 : i == 1 ? .7 : -.7, .35, i == 0 ? 1 : i == 3 ? -1 : 0).yRot(-getYRot() * (float) (Math.PI / 180));
    }
    @Override public InteractionResult interact(Player p, InteractionHand hand, Vec3 at) {
        var r = super.interact(p, hand, at);
        if (r != InteractionResult.PASS) return r;
        if (p.isSecondaryUseActive() || !canAddPassenger(p)) return interactWithContainerVehicle(p);
        return level().isClientSide() || p.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity other) { return true; }
    @Override public boolean isPushable() { return false; }
    @Override protected Item getDropItem() { return Science.AIRSHIP_ITEM.get(); }
    @Override public ItemStack getPickResult() { return new ItemStack(getDropItem()); }
    @Override protected void destroy(ServerLevel l, DamageSource s) { destroy(l, getDropItem()); chestVehicleDestroyed(s, l, this); }
    @Override public void remove(RemovalReason why) {
        if (!level().isClientSide() && why.shouldDestroy()) Containers.dropContents(level(), this, this);
        super.remove(why);
    }

    // ---- the hold ----

    @Override protected void addAdditionalSaveData(ValueOutput o) { addChestVehicleSaveData(o); o.putDouble("heat", heat()); o.putDouble("fuel", fuel); }
    @Override protected void readAdditionalSaveData(ValueInput i) { readChestVehicleSaveData(i); heat(i.getDoubleOr("heat", 15)); fuel = i.getDoubleOr("fuel", 0); }
    @Override public void openCustomInventoryScreen(Player p) { p.openMenu(this); }
    @Override public void clearContent() { clearChestVehicleContent(); }
    @Override public int getContainerSize() { return 27; }
    @Override public ItemStack getItem(int i) { return getChestVehicleItem(i); }
    @Override public ItemStack removeItem(int i, int n) { return removeChestVehicleItem(i, n); }
    @Override public ItemStack removeItemNoUpdate(int i) { return removeChestVehicleItemNoUpdate(i); }
    @Override public void setItem(int i, ItemStack s) { setChestVehicleItem(i, s); }
    @Override public SlotAccess getSlot(int i) { return getChestVehicleSlot(i); }
    @Override public void setChanged() {}
    @Override public boolean stillValid(Player p) { return isChestVehicleStillValid(p); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory bag, Player p) { return ChestMenu.threeRows(id, bag, this); }
    @Override public ResourceKey<LootTable> getContainerLootTable() { return loot; }
    @Override public void setContainerLootTable(ResourceKey<LootTable> t) { loot = t; }
    @Override public long getContainerLootTableSeed() { return lootSeed; }
    @Override public void setContainerLootTableSeed(long s) { lootSeed = s; }
    @Override public NonNullList<ItemStack> getItemStacks() { return hold; }
    @Override public void clearItemStacks() { hold = NonNullList.withSize(27, ItemStack.EMPTY); }

    /** Sets the ship down where the player points. */
    static final class Kit extends Item {
        Kit(Properties p) { super(p); }
        @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            var ship = new Airship(Science.AIRSHIP.get(), l);
            var at = c.getClickLocation();
            ship.setPos(at.x, at.y + .01, at.z);
            ship.setYRot(c.getRotation());
            if (!l.noCollision(ship, ship.getBoundingBox().expandTowards(0, 5, 0))) {
                if (c.getPlayer() != null) c.getPlayer().sendOverlayMessage(Emphasis.CHAT.of("{-No room.} An airship needs **3 by 3 blocks, 7 high**."));
                return InteractionResult.FAIL;
            }
            l.addFreshEntity(ship);
            c.getItemInHand().consume(1, c.getPlayer());
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag f) {
            out.accept(Emphasis.CHAT.of("Seats **4**. Put **coal in its hold** (sneak and right-click)."));
            out.accept(Emphasis.CHAT.of("**Jump** burns to rise, **Sprint** vents to sink, **W A S D** steers."));
        }
    }
}
