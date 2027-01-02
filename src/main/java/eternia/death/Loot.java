package eternia.death;

import eternia.soulbind.Soulbound;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Whoever kills a player may loot the body, except for {@link Soulbound} things (GOD/Noxys, 30 Dec 2026). For a minute
 * the body can't be called away, so that there is something to loot; its owner may still walk up and take it.
 *
 * <p>The things stay in their owner's record until the moment they are taken. The screen writes every change straight
 * back to it, and is closed before anybody else touches the body, so nothing can be had twice.
 */
final class Loot {
    private Loot() {}
    /** Ticks after the kill in which the body stays put, and how far the looter may stand from it. */
    static final int WINDOW = 1200;
    static final double REACH = 6, NEAR = 48;

    /** Whether the body of a player who dies here may be looted. The one place to ask, for zones with rules of their own. */
    static boolean allowed(ServerLevel l, net.minecraft.world.phys.Vec3 at) { return Zones.at(l, at) != Zones.Zone.SAFE; }

    // ---- who may ---------------------------------------------------------------------------------------------------

    /** Writes the killer on a fresh body, if a player did it. */
    static void claim(ServerPlayer p, CompoundTag b, DamageSource by) {
        var k = by.getEntity() instanceof ServerPlayer x && x != p ? x : p.getKillCredit() instanceof ServerPlayer x && x != p ? x : null;
        if (k == null || k instanceof FakePlayer || eternia.combat.Clash.grazed(p) || !allowed((ServerLevel) p.level(), p.position()) || goods(p, b).isEmpty()) return;
        b.putString("killer", k.getStringUUID()); b.putString("killerName", k.getScoreboardName());
        b.putLong("until", now(p) + WINDOW);
        if (!eternia.combat.Clash.fleeing(p)) Fallen.tell(k, "**" + p.getScoreboardName() + "'s body is yours to loot.** {+Right-click it.} For **60 seconds** they can't call it home. Soulbound things stay with them.");
    }
    private static long now(ServerPlayer p) { return p.level().getServer().overworld().getGameTime(); }
    /** Seconds until the owner can call the body home, 0 when they can. */
    static int held(ServerPlayer p, CompoundTag b) { return (int) Math.max(0, (b.getLongOr("until", 0) - now(p) + 19) / 20); }
    static String told(ServerPlayer p, CompoundTag b) { return "**" + b.getStringOr("killerName", "?") + "** can loot your body for **" + held(p, b) + " more seconds**. {+Walk there}, or wait."; }
    /** Once a second: lets the owner know when the wait is over. */
    static void second(ServerPlayer p, CompoundTag b) {
        if (!b.contains("until") || held(p, b) > 0) return;
        b.remove("until");
        if (p.isAlive()) Fallen.tell(p, Fallen.KEY, "{+You can get your body back now.} Press ", ".");
    }

    // ---- what there is ---------------------------------------------------------------------------------------------

    /** One thing in the body: from the slot it was worn in, or -1 for the loose ones. */
    private record Good(int slot, ItemStack item) {}
    private static List<Good> goods(ServerPlayer p, CompoundTag b) {
        var out = new ArrayList<Good>();
        var slots = b.getCompoundOrEmpty("slots");
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) add(out, i, Fallen.read(p, slots.get("" + i)));
        for (Tag t : b.getListOrEmpty("more")) add(out, -1, Fallen.read(p, t));
        return out;
    }
    private static void add(List<Good> out, int slot, ItemStack s) { if (!s.isEmpty() && !Soulbound.is(s)) out.add(new Good(slot, s)); }

    // ---- looting ---------------------------------------------------------------------------------------------------

    private static final Map<String, Bag> OPEN = new HashMap<>();
    private static String key(ServerPlayer p, int id) { return p.getStringUUID() + "/" + id; }

    /** True when this player is the killer, whatever came of it. */
    static boolean open(ServerPlayer by, ServerPlayer p, CompoundTag b) {
        if (by == p || !b.getStringOr("killer", "").equals(by.getStringUUID())) return false;
        String name = p.getScoreboardName();
        if (SoulRun.busy(p)) { Fallen.tell(by, "**" + name + "** is racing for it right now!"); return true; }
        if (goods(p, b).isEmpty()) { Fallen.tell(by, "**Only soulbound things are left.** They stay with **" + name + "**."); return true; }
        if (close(p, b)) return true;
        var bag = new Bag(by, p, b);
        by.openMenu(new SimpleMenuProvider((n, inv, x) -> new Menu(n, inv, bag), Component.literal(name + "'s body")));
        if (by.containerMenu instanceof Menu m && m.bag == bag) OPEN.put(key(p, Fallen.id(b)), bag);
        return true;
    }
    /** Shuts the looter's screen: somebody else is about to touch the body. True when nothing was left in it, so that it is gone now. */
    static boolean close(ServerPlayer p, CompoundTag b) {
        var bag = OPEN.remove(key(p, Fallen.id(b)));
        if (bag == null) return false;
        bag.shut = true;
        if (bag.by.containerMenu instanceof Menu m && m.bag == bag) bag.by.closeContainer();
        return Fallen.find(p, bag.id) == null;
    }

    /** The owner leaves the game while the killer stands there: what could be looted is dropped, so that leaving saves nothing. */
    static void left(ServerPlayer p) {
        var server = p.level().getServer();
        for (var b : Fallen.list(p)) {
            if (close(p, b)) continue;
            if (held(p, b) == 0 || !server.isRunning()) continue;
            var by = server.getPlayerList().getPlayer(UUID.fromString(b.getStringOr("killer", "")));
            var l = Fallen.level(p, b); var at = Fallen.at(b);
            if (by == null || !by.isAlive() || l == null || by.level() != l || by.position().distanceTo(at) > NEAR) continue;
            for (var g : goods(p, b)) { var e = new ItemEntity(l, at.x, at.y + .4, at.z, g.item); e.setDefaultPickUpDelay(); l.addFreshEntity(e); }
            write(p, b, List.of(), List.of());
            Fallen.tell(by, "**" + p.getScoreboardName() + " left the game.** {+Their things lie on the ground.}");
            empty(p, b);
        }
    }

    /** Puts what is left of the goods back into the record. Soulbound things, and any that can't be read, stay as they are. */
    private static void write(ServerPlayer p, CompoundTag b, List<Integer> from, List<ItemStack> left) {
        var slots = b.getCompoundOrEmpty("slots"); var more = new ListTag();
        for (String k : List.copyOf(slots.keySet())) if (loot(p, slots.get(k))) slots.remove(k);
        for (Tag t : b.getListOrEmpty("more")) if (!loot(p, t)) more.add(t.copy());
        for (int i = 0; i < from.size(); i++) {
            if (left.get(i).isEmpty()) continue;
            if (from.get(i) >= 0) slots.put("" + from.get(i), Fallen.write(p, left.get(i))); else more.add(Fallen.write(p, left.get(i)));
        }
        b.put("slots", slots); b.put("more", more);
    }
    private static boolean loot(ServerPlayer p, Tag t) { var s = Fallen.read(p, t); return !s.isEmpty() && !Soulbound.is(s); }

    /** A body with nothing left in it is no use to anybody: the Tao goes home and the owner need not fetch it. */
    private static boolean empty(ServerPlayer p, CompoundTag b) {
        if (!b.getCompoundOrEmpty("slots").isEmpty() || !b.getListOrEmpty("more").isEmpty()) return false;
        Fallen.drop(p, b);
        return true;
    }

    /** The goods while the killer looks at them. The owner may respawn meanwhile, so they are looked up again each time. */
    private static final class Bag extends SimpleContainer {
        final ServerPlayer by; final UUID owner; final String name; final int id, had; final List<Integer> from = new ArrayList<>();
        boolean shut, ready;
        Bag(ServerPlayer by, ServerPlayer p, CompoundTag b) {
            super(54);
            this.by = by; owner = p.getUUID(); name = p.getScoreboardName(); id = Fallen.id(b);
            var goods = goods(p, b);
            for (int i = 0; i < Math.min(54, goods.size()); i++) { from.add(goods.get(i).slot); setItem(i, goods.get(i).item); }
            had = from.size();
            ready = goods.size() <= 54;   // never so in play; a body that large is only looked at
        }
        ServerPlayer owner() { return by.level().getServer().getPlayerList().getPlayer(owner); }
        CompoundTag body() { var p = owner(); return p == null ? null : Fallen.find(p, id); }
        @Override public void setChanged() {
            super.setChanged();
            if (!ready || shut) return;
            var b = body();
            if (b == null) return;
            var left = new ArrayList<ItemStack>();
            for (int i = 0; i < had; i++) left.add(getItem(i));
            write(owner(), b, from, left);
        }
        @Override public boolean stillValid(Player p) {
            var b = shut || !ready ? null : body();
            return b != null && by.isAlive() && by.level() == Fallen.level(owner(), b) && by.position().distanceTo(Fallen.at(b)) < REACH;
        }
        int count() { int n = 0; for (int i = 0; i < had; i++) if (!getItem(i).isEmpty()) n++; return n; }
    }

    /** Looks like a chest to the client. Things only come out of it. */
    private static final class Menu extends AbstractContainerMenu {
        final Bag bag;
        Menu(int n, Inventory inv, Bag bag) {
            super(MenuType.GENERIC_9x6, n);
            this.bag = bag;
            for (int i = 0; i < 54; i++) addSlot(new Slot(bag, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                @Override public boolean mayPlace(ItemStack s) { return false; }
                @Override public boolean mayPickup(Player p) { return bag.stillValid(p); }
            });
            addStandardInventorySlots(inv, 8, 140);
        }
        @Override public boolean stillValid(Player p) { return bag.stillValid(p); }
        @Override public ItemStack quickMoveStack(Player p, int i) {
            var slot = slots.get(i);
            if (i >= 54 || !slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
            var s = slot.getItem(); var was = s.copy();
            if (!moveItemStackTo(s, 54, slots.size(), true)) return ItemStack.EMPTY;
            if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
            return was;
        }
        @Override public void removed(Player x) {
            super.removed(x);
            var p = bag.owner(); var b = bag.body();
            if (p != null) OPEN.remove(key(p, bag.id), bag);
            int took = bag.had - bag.count();
            if (b == null || p == null || took == 0 && !goods(p, b).isEmpty()) return;
            if (took > 0) Fallen.tell(p, "**" + bag.by.getScoreboardName() + "** took {-" + took + (took == 1 ? " thing" : " things") + "} from your body. " + (b.getCompoundOrEmpty("slots").isEmpty() && b.getListOrEmpty("more").isEmpty() ? "Nothing is left in it." : "**The rest still waits for you.**"));
            if (!empty(p, b) && goods(p, b).isEmpty()) b.putLong("until", 0);   // nothing left to wait for
        }
    }
}
