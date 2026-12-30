package eternia.science;

import eternia.text.Emphasis;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LinearInterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What the airship and the motor vehicles share: seats, a hold with coal in it, and a server that steers from the keys the driver holds. Clients only follow. */
abstract class Craft extends VehicleEntity implements HasCustomInventoryScreen, ContainerEntity {
    private NonNullList<ItemStack> hold = NonNullList.withSize(27, ItemStack.EMPTY);
    private ResourceKey<LootTable> loot;
    private long lootSeed;
    /** Joules left from the coal already on the fire. */
    double fuel;

    Craft(EntityType<?> type, Level level) { super(type, level); blocksBuilding = true; }
    abstract int seats();

    /** Pieces of coal left, the one that is burning included. */
    double coal() { return Works.count(hold) + fuel / Works.COAL; }
    String gauge() {
        double n = coal();
        return n < .05 ? "{-no coal! Press E and put some in}" : "coal **" + Machines.one(n) + "**";
    }
    @Override protected InterpolationHandler createInterpolationHandler() { return LinearInterpolationHandler.create(this, 3); }

    final boolean stoke(double joules) {
        if (Stars.Dormancy.sleeps(level(), position())) return false;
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

    // ---- riding ----

    @Override protected boolean canAddPassenger(Entity e) { return getPassengers().size() < seats(); }
    @Override public LivingEntity getControllingPassenger() { return null; }
    @Override public InteractionResult interact(Player p, InteractionHand hand, Vec3 at) {
        var r = super.interact(p, hand, at);
        if (r != InteractionResult.PASS) return r;
        if (p.isSecondaryUseActive() || !canAddPassenger(p)) return interactWithContainerVehicle(p);
        return level().isClientSide() || p.startRiding(this) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith(Entity other) { return true; }
    @Override public boolean isPushable() { return false; }
    @Override public ItemStack getPickResult() { return new ItemStack(getDropItem()); }
    @Override protected void destroy(ServerLevel l, DamageSource s) { destroy(l, getDropItem()); chestVehicleDestroyed(s, l, this); }
    @Override public void remove(RemovalReason why) {
        if (!level().isClientSide() && why.shouldDestroy()) Containers.dropContents(level(), this, this);
        super.remove(why);
    }

    // ---- the hold ----

    @Override protected void addAdditionalSaveData(ValueOutput o) { addChestVehicleSaveData(o); o.putDouble("fuel", fuel); }
    @Override protected void readAdditionalSaveData(ValueInput i) { readChestVehicleSaveData(i); fuel = i.getDoubleOr("fuel", 0); }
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

    /** Sets a craft down where the player points, on land or water. */
    static final class Kit extends Item {
        private final Supplier<? extends EntityType<? extends Craft>> type;
        private final double height;
        private final List<String> lines;
        /** @param height clear blocks it needs above the ground */
        Kit(Properties p, Supplier<? extends EntityType<? extends Craft>> type, double height, String... lines) { super(p); this.type = type; this.height = height; this.lines = List.of(lines); }
        @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
            var hit = getPlayerPOVHitResult(level, p, ClipContext.Fluid.ANY);
            if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
            if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            var craft = type.get().create(l, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
            var at = hit.getLocation();
            craft.setPos(at.x, at.y + .01, at.z);
            craft.setYRot(p.getYRot());
            var box = craft.getBoundingBox();
            if (!l.noCollision(craft, box.setMaxY(Math.max(box.maxY, box.minY + height)))) {
                p.sendOverlayMessage(Emphasis.CHAT.of("{-No room.} It needs **" + (int) Math.ceil(craft.getBbWidth()) + " by " + (int) Math.ceil(craft.getBbWidth()) + " blocks, " + (int) Math.ceil(height) + " high**."));
                return InteractionResult.FAIL;
            }
            l.addFreshEntity(craft);
            p.getItemInHand(hand).consume(1, p);
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { for (String line : lines) out.accept(Emphasis.CHAT.of(line)); }
    }
}
