package eternia.mythic;

import eternia.progress.Progress;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentType;

/** "My Own Little World": Aion's pocket dimension. Saved with the player and kept on death. It cannot hold other containers. */
final class Pocket {
    private Pocket() {}

    static final Supplier<AttachmentType<List<ItemStack>>> ITEMS = Progress.ATTACHMENTS.register("mythic_pocket",
        () -> AttachmentType.<List<ItemStack>>builder(() -> new ArrayList<>()).serialize(ItemStack.OPTIONAL_CODEC.listOf().fieldOf("items")).copyOnDeath().build());
    /** Loads this class while attachments can still be registered. */
    static void register() {}

    /** One row at Rank I, two from Rank III, three at Rank V. */
    static int rows(int rank) { return rank >= 5 ? 3 : rank >= 3 ? 2 : 1; }

    static boolean allowed(ItemStack s) { return !s.has(DataComponents.CONTAINER) && !s.has(DataComponents.BUNDLE_CONTENTS); }

    private static final class Space extends SimpleContainer {
        final ServerPlayer owner;
        boolean loading = true;
        Space(ServerPlayer owner, int size) {
            super(size);
            this.owner = owner;
            var saved = owner.getData(ITEMS);
            for (int i = 0; i < saved.size() && i < size; i++) setItem(i, saved.get(i).copy());
            loading = false;
        }
        @Override public void setChanged() {
            super.setChanged();
            if (loading) return;
            var out = new ArrayList<ItemStack>();
            for (int i = 0; i < getContainerSize(); i++) out.add(getItem(i).copy());
            owner.setData(ITEMS, out);
        }
        @Override public void stopOpen(ContainerUser user) {
            super.stopOpen(user);
            for (int i = 0; i < getContainerSize(); i++) if (!allowed(getItem(i))) {
                give(owner, removeItemNoUpdate(i));
                Mythic.say(owner, "Your pocket dimension refuses to hold another container.");
            }
            setChanged();
        }
    }

    private static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.spawnAtLocation((ServerLevel) p.level(), s); }

    static boolean open(ServerPlayer p, int rank) {
        int rows = Math.max(rows(rank), (p.getData(ITEMS).size() + 8) / 9);
        var space = new Space(p, rows * 9);
        if (Mythic.state(p).getBooleanOr("wrong_pocket", false)) for (int i = 0; i < space.getContainerSize(); i++) if (space.getItem(i).isEmpty()) {
            Mythic.state(p).remove("wrong_pocket"); Mythic.save(p);
            space.setItem(i, Malfunctions.named(net.minecraft.world.item.Items.LEATHER_LEGGINGS, "A Stranger's Underwear", "You have no recollection of putting this here."));
            break;
        }
        MenuType<ChestMenu> type = rows == 1 ? MenuType.GENERIC_9x1 : rows == 2 ? MenuType.GENERIC_9x2 : MenuType.GENERIC_9x3;
        p.openMenu(new SimpleMenuProvider((id, inventory, who) -> new ChestMenu(type, id, inventory, space, rows), Component.literal("My Own Little World")));
        Mythic.sound(p, SoundEvents.BUNDLE_INSERT, .8f, .7f);
        return true;
    }

    /** Retired power recovery: only move items that fit; the rest remain in the saved attachment. */
    static int recover(ServerPlayer p) {
        var remaining = new ArrayList<ItemStack>();
        for (var old : p.getData(ITEMS)) {
            if (old.isEmpty()) continue;
            var stack = old.copy();
            p.getInventory().add(stack);
            if (!stack.isEmpty()) remaining.add(stack);
        }
        p.setData(ITEMS, remaining);
        return remaining.size();
    }

    /** Excess Baggage: everything inside is thrown out around the player, undamaged. */
    static int expel(ServerPlayer p) {
        if (p.containerMenu instanceof ChestMenu m && m.getContainer() instanceof Space) p.closeContainer();
        int n = 0;
        for (var s : p.getData(ITEMS)) if (!s.isEmpty()) { p.drop(s.copy(), true, net.minecraft.util.Prediction.SERVER_ONLY); n++; }
        p.setData(ITEMS, new ArrayList<>());
        return n;
    }
}
