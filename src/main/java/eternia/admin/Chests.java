package eternia.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Counts what each player takes out of chests and puts into them, and hands it to the {@link Trail} when they close it. */
public final class Chests {
    private Chests() {}
    private static final class Moved { BlockPos at; ItemStack what; int taken; }
    private static final Map<ServerPlayer, List<Moved>> OPEN = new WeakHashMap<>();

    /** Where this slot's chest stands, or null if it is no block (your own bag, a donkey). */
    private static BlockPos at(Slot s) {
        var c = s.container;
        if (c instanceof CompoundContainer two) c = s.getContainerSlot() < two.container1.getContainerSize() ? two.container1 : two.container2;
        return c instanceof BlockEntity b ? b.getBlockPos() : null;
    }
    /** What lies in the chest now, one entry per slot; null if this menu is not a chest. */
    public static ItemStack[] look(AbstractContainerMenu m) {
        ItemStack[] out = null;
        for (int i = 0; i < m.slots.size(); i++) if (at(m.slots.get(i)) != null) { if (out == null) out = new ItemStack[m.slots.size()]; out[i] = m.slots.get(i).getItem().copy(); }
        return out;
    }
    public static void compare(ServerPlayer p, AbstractContainerMenu m, ItemStack[] before) {
        for (int i = 0; i < before.length && i < m.slots.size(); i++) {
            if (before[i] == null) continue;
            var now = m.slots.get(i).getItem();
            if (ItemStack.matches(before[i], now)) continue;
            var at = at(m.slots.get(i));
            if (at == null) continue;
            count(p, at, before[i], before[i].getCount()); count(p, at, now, -now.getCount());
        }
    }
    private static void count(ServerPlayer p, BlockPos at, ItemStack what, int taken) {
        if (what.isEmpty()) return;
        var all = OPEN.computeIfAbsent(p, k -> new ArrayList<>());
        for (var x : all) if (x.at.equals(at) && ItemStack.isSameItemSameComponents(x.what, what)) { x.taken += taken; return; }
        var x = new Moved(); x.at = at; x.what = what.copyWithCount(1); x.taken = taken; all.add(x);
    }
    static void closed(ServerPlayer p) {
        var all = OPEN.remove(p);
        if (all != null) for (var x : all) Trail.items(p, x.at, x.what, x.taken);
    }
}
