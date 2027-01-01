package eternia.admin;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Another player's bag as a chest: what is taken out or put in is taken from or given to them at once. */
final class Bag implements Container {
    private final ServerPlayer of;
    /** The last slots of the chest belong to nobody. What is put there goes back to whoever put it. */
    private final NonNullList<ItemStack> spare;
    Bag(ServerPlayer of) { this.of = of; spare = NonNullList.withSize(54 - of.getInventory().getContainerSize(), ItemStack.EMPTY); }
    private int own() { return of.getInventory().getContainerSize(); }

    @Override public int getContainerSize() { return 54; }
    @Override public boolean isEmpty() { return of.getInventory().isEmpty(); }
    @Override public ItemStack getItem(int i) { return i < own() ? of.getInventory().getItem(i) : spare.get(i - own()); }
    @Override public ItemStack removeItem(int i, int n) { return i < own() ? of.getInventory().removeItem(i, n) : ContainerHelper.removeItem(spare, i - own(), n); }
    @Override public ItemStack removeItemNoUpdate(int i) { return i < own() ? of.getInventory().removeItemNoUpdate(i) : ContainerHelper.takeItem(spare, i - own()); }
    @Override public void setItem(int i, ItemStack s) { if (i < own()) of.getInventory().setItem(i, s); else spare.set(i - own(), s); }
    @Override public void setChanged() { of.getInventory().setChanged(); }
    @Override public boolean stillValid(Player p) { return !of.isRemoved() && !of.hasDisconnected() && of.isAlive(); }
    @Override public void clearContent() {}
    @Override public void stopOpen(net.minecraft.world.entity.ContainerUser user) {
        if (user.getLivingEntity() instanceof ServerPlayer p) for (int i = 0; i < spare.size(); i++) { var s = spare.set(i, ItemStack.EMPTY); if (!s.isEmpty()) eternia.rewards.Rewards.give(p, s); }
    }
}
