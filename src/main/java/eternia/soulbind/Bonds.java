package eternia.soulbind;

import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ContainerComponent;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Who is bound to what, saved with the world so that a bond can be let go while the item is far away: an item whose bond is
 * not in here any more is free. Also what a bond does: the item stays through death, comes home from strangers and from the
 * void, and rests instead of breaking.
 */
public final class Bonds extends SavedData {
    /** Things one soul can hold, as in D&D, and one more once it has outgrown Systemus. */
    public static final int SLOTS = 3;
    /** Ticks a broken item rests. */
    static final int REST = 6000;

    private static final SavedDataType<Bonds> TYPE = new SavedDataType<>(Soulbound.id("soul_bonds"), Bonds::new, CompoundTag.CODEC.xmap(Bonds::new, Bonds::save), null);
    private record Bond(UUID owner, String what) {}
    private final Map<UUID, Bond> bonds = new ConcurrentHashMap<>();
    /** Items on their way to a player, by owner: {@code item}, {@code why}. */
    private final CompoundTag mail;
    private Bonds() { mail = new CompoundTag(); }
    private Bonds(CompoundTag t) {
        mail = t.getCompoundOrEmpty("mail").copy();
        for (Tag x : t.getListOrEmpty("bonds")) if (x instanceof CompoundTag b) bonds.put(UUID.fromString(b.getStringOr("id", "")), new Bond(UUID.fromString(b.getStringOr("owner", "")), b.getStringOr("what", "?")));
    }
    private CompoundTag save() {
        var t = new CompoundTag(); var all = new ListTag();
        bonds.forEach((id, b) -> { var x = new CompoundTag(); x.putString("id", id.toString()); x.putString("owner", b.owner.toString()); x.putString("what", b.what); all.add(x); });
        t.put("bonds", all); t.put("mail", mail.copy());
        return t;
    }
    static Bonds of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(TYPE); }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) tick(p); });
        bus.addListener((ItemEntityPickupEvent.Pre e) -> {
            var id = id(e.getItemEntity().getItem());
            if (id == null || !(e.getPlayer() instanceof ServerPlayer p) || p.getUUID().equals(owner(p.level().getServer(), id))) return;
            e.setCanPickup(TriState.FALSE);
            if (p.tickCount % 20 == 0) p.sendOverlayMessage(Emphasis.CHAT.of("**Soulbound to " + ItemSoul.data(e.getItemEntity().getItem()).getStringOr("owner", "?") + ".** It won't come with you."));
        });
        bus.addListener((EntityJoinLevelEvent e) -> { if (e.getEntity() instanceof ItemEntity i && !e.getLevel().isClientSide() && id(i.getItem()) != null) i.setPermanentlyInvulnerable(true); });
        bus.addListener((ItemExpireEvent e) -> { var i = e.getEntity(); if (home(i.level().getServer(), i.getItem(), "lay on the ground for too long")) i.setItem(ItemStack.EMPTY); });
        bus.addListener((EntityLeaveLevelEvent e) -> {
            if (e.getEntity() instanceof ItemEntity i && !e.getLevel().isClientSide() && i.getRemovalReason() != null && i.getRemovalReason().shouldDestroy() && i.getY() < e.getLevel().getMinY() - 32) home(i.level().getServer(), i.getItem(), "climbed out of the void");
        });
    }

    // ---- the bond --------------------------------------------------------------------------------------------------

    /** The bond of this item, or null: it has none, or its owner let go of it. */
    static UUID id(ItemStack s) {
        if (!ItemSoul.has(s)) return null;
        String text = ItemSoul.data(s).getStringOr("bond", "");
        if (text.isEmpty()) return null;
        var id = UUID.fromString(text);
        var server = ServerLifecycleHooks.getCurrentServer();   // null on a client: the item's own word has to do there
        return server == null || of(server).bonds.containsKey(id) ? id : null;
    }
    private static UUID owner(MinecraftServer server, UUID id) { var b = of(server).bonds.get(id); return b == null ? null : b.owner; }

    static int slots(ServerPlayer p) { return SLOTS + (PlayerPoints.ascended(p) ? 1 : 0); }
    private static List<Map.Entry<UUID, Bond>> mine(ServerPlayer p) { return of(p.level().getServer()).bonds.entrySet().stream().filter(e -> e.getValue().owner.equals(p.getUUID())).sorted(java.util.Comparator.comparing(e -> e.getValue().what)).toList(); }
    static int used(ServerPlayer p) { return mine(p).size(); }
    /** Why this can't be bound to them, or null. */
    static String refusal(ServerPlayer p, ItemStack s) {
        if (id(s) != null) return "**" + ItemSoul.name(s) + "** is bound already.";
        return used(p) >= slots(p) ? "**Your soul is full:** " + used(p) + " of " + slots(p) + " things. Type **/soulbound** to let one go." : null;
    }

    public static boolean bind(ServerPlayer p, ItemStack s) {
        String no = refusal(p, s);
        if (no != null) { tell(p, no); return false; }
        var id = UUID.randomUUID();
        String item = s.getHoverName().getString(), soul = ItemSoul.name(s);
        ItemSoul.edit(s, d -> { d.putString("bond", id.toString()); d.putString("owner", p.getScoreboardName()); });
        var all = of(p.level().getServer());
        all.bonds.put(id, new Bond(p.getUUID(), item.equals(soul) ? item : item + " (" + soul + ")")); all.setDirty();
        eternia.guide.Guide.mark(p, "soul");
        eternia.fun.Fun.cheer(p, "SOULBOUND!", "**" + soul + "** is yours for good. {+" + used(p) + " of " + slots(p) + "} soul slots used.", 0x7ff0e0);
        ItemSoul.say(p, s, ItemSoul.Mood.BOUND);
        return true;
    }

    // ---- the list --------------------------------------------------------------------------------------------------

    static void show(ServerPlayer p) {
        var mine = mine(p);
        tell(p, "**Your soul holds " + mine.size() + " of " + slots(p) + " things.**" + (mine.isEmpty() ? " Use an item a lot and {+repair it 3 times} to give it a soul. Then right-click a **soul campfire** with **4 lit candles** around it." : ""));
        for (var e : mine) p.sendSystemMessage(Emphasis.CHAT.of("**" + e.getValue().what + "** ").append(button("[LET GO]", "/soulbound release " + e.getKey())));
    }
    static boolean ask(ServerPlayer p, UUID id) {
        if (!p.getUUID().equals(owner(p.level().getServer(), id))) return false;
        p.sendSystemMessage(Emphasis.CHAT.of("Let go of **" + of(p.level().getServer()).bonds.get(id).what + "**? {-Others can loot it then.} ").append(button("[YES, LET GO]", "/soulbound release " + id + " yes")));
        return true;
    }
    private static Component button(String text, String command) { return Component.literal(text).withStyle(x -> x.withColor(0xff7a6b).withBold(true).withClickEvent(new ClickEvent.RunCommand(command))); }
    static boolean release(ServerPlayer p, UUID id) {
        var all = of(p.level().getServer());
        if (!p.getUUID().equals(owner(p.level().getServer(), id))) return false;
        tell(p, "You let go of **" + all.bonds.remove(id).what + "**. Its soul stays awake. {+" + used(p) + " of " + slots(p) + "} soul slots used.");
        all.setDirty();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) forget(p.getInventory().getItem(i));
        return true;
    }
    /** Takes a bond that is no more off the item, so that its text is true again. */
    private static void forget(ItemStack s) { if (ItemSoul.has(s) && ItemSoul.data(s).contains("bond") && id(s) == null) ItemSoul.edit(s, d -> { d.remove("bond"); d.remove("owner"); }); }

    // ---- coming home -----------------------------------------------------------------------------------------------

    /** Sends a bound item to its owner, who may not be playing. False when it is not bound. The caller removes the one it has. */
    private static boolean send(MinecraftServer server, ItemStack s, String why) {
        var id = id(s);
        if (id == null) return false;
        var all = of(server); String to = owner(server, id).toString();
        var t = new CompoundTag(); t.put("item", write(server, s)); t.putString("why", why);
        var list = all.mail.getListOrEmpty(to); list.add(t); all.mail.put(to, list);
        all.setDirty();
        return true;
    }
    /** Sends it, and whatever bound things are in it. True when it was bound itself. */
    private static boolean home(MinecraftServer server, ItemStack s, String why) {
        for (var x : unpack(s, x -> id(x) != null)) send(server, x, why);
        return send(server, s, why);
    }
    /** Takes these things out of a bundle or a shulker box, and out of whatever is packed inside it. */
    public static List<ItemStack> unpack(ItemStack bag, Predicate<ItemStack> which) {
        var out = new ArrayList<ItemStack>();
        unpack(bag, DataComponents.BUNDLE_CONTENTS, which, out); unpack(bag, DataComponents.CONTAINER, which, out);
        return out;
    }
    private static <T extends ContainerComponent<T>> void unpack(ItemStack bag, DataComponentType<T> type, Predicate<ItemStack> which, List<ItemStack> out) {
        T all = bag.get(type);
        if (all == null) return;
        int had = out.size();
        var left = all.itemCopies().map(x -> { if (!x.isEmpty() && which.test(x)) { out.add(x); return ItemStack.EMPTY; } out.addAll(unpack(x, which)); return x; }).toList();
        // A box keeps its things in their places, a bundle has no places.
        if (out.size() > had) bag.set(type, all.copyWithContents(type == DataComponents.BUNDLE_CONTENTS ? left.stream().filter(x -> !x.isEmpty()) : left.stream()));
    }
    private static Tag write(MinecraftServer server, ItemStack s) { return ItemStack.CODEC.encodeStart(server.registryAccess().createSerializationContext(NbtOps.INSTANCE), s).getOrThrow(); }
    private static ItemStack read(MinecraftServer server, Tag t) { return t == null ? ItemStack.EMPTY : ItemStack.CODEC.parse(server.registryAccess().createSerializationContext(NbtOps.INSTANCE), t).result().orElse(ItemStack.EMPTY); }

    /** What waits to be handed over, in the player's own data: items and inventory are always saved together. */
    private static ListTag waiting(ServerPlayer p) {
        CompoundTag all = p.getPersistentData(), kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        all.put(Player.PERSISTED_NBT_TAG, kept);
        var l = kept.getListOrEmpty("eternia_soulbound"); kept.put("eternia_soulbound", l);
        return l;
    }
    private static long now(ServerPlayer p) { return p.level().getServer().overworld().getGameTime(); }

    /** The player died: this stays with them, and goes back to its slot when they wake up. */
    public static void keep(ServerPlayer p, ItemStack s, int slot) {
        var t = new CompoundTag(); t.put("item", write(p.level().getServer(), s)); t.putInt("slot", slot); t.putString("why", "");
        waiting(p).add(t);
    }
    /** Something they wore or held broke. A bound item only needs a rest. */
    public static void broke(ServerPlayer p, ItemStack broken) {
        if (id(broken) == null) return;
        var s = broken.copyWithCount(1); s.setDamageValue(s.getMaxDamage() * 3 / 4);
        var t = new CompoundTag(); t.put("item", write(p.level().getServer(), s)); t.putLong("at", now(p) + REST); t.putString("why", "had a good rest");
        waiting(p).add(t);
        tell(p, "**" + ItemSoul.name(s) + " broke,** but its soul holds on. {+It comes back in " + REST / 1200 + " minutes.}");
    }

    private static final Map<ServerPlayer, Integer> TOLD = new WeakHashMap<>();
    public static void tick(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || eternia.creation.Creation.pending(p)) return;
        if (p.tickCount % 5 == 0) deliver(p);
        if (p.tickCount % 20 != 0) return;
        var server = p.level().getServer(); var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var s = inv.getItem(i);
            if (!p.isCreative()) for (var x : unpack(s, x -> id(x) != null && !owner(server, id(x)).equals(p.getUUID()))) flee(p, x);
            if (!ItemSoul.has(s)) continue;
            var id = id(s);
            if (id == null) { forget(s); continue; }
            if (owner(server, id).equals(p.getUUID())) { if (p.tickCount % 1200 == 0 && s.isDamaged()) s.setDamageValue(s.getDamageValue() - Math.max(1, s.getMaxDamage() / 100)); continue; }
            if (p.isCreative()) continue;   // an operator has a look at it
            inv.setItem(i, ItemStack.EMPTY);
            flee(p, s);
        }
    }
    /** Somebody else's thing leaves this player's bags. */
    private static void flee(ServerPlayer p, ItemStack s) {
        String name = ItemSoul.name(s), whose = ItemSoul.data(s).getStringOr("owner", "?");
        send(p.level().getServer(), s, "got away from **" + p.getScoreboardName() + "**");
        tell(p, "**" + name + "** slips out of your hands and flies home to **" + whose + "**.");
        p.level().sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1.2, p.getZ(), 16, .3, .4, .3, .05);
    }
    private static void deliver(ServerPlayer p) {
        var all = of(p.level().getServer()); var mine = waiting(p);
        if (all.mail.get(p.getStringUUID()) instanceof ListTag l) { all.mail.remove(p.getStringUUID()); all.setDirty(); for (Tag t : l) mine.add(t.copy()); }
        if (mine.isEmpty()) return;
        var inv = p.getInventory();
        for (int k = 0; k < mine.size(); k++) {
            var t = mine.getCompoundOrEmpty(k);
            if (t.getLongOr("at", 0) > now(p)) continue;
            var s = read(p.level().getServer(), t.get("item"));
            if (s.isEmpty()) continue;   // its mod is missing: it waits
            int slot = t.getIntOr("slot", -1);
            if (slot < 0 || slot >= inv.getContainerSize() || !inv.getItem(slot).isEmpty()) slot = inv.getFreeSlot();
            if (slot < 0) {
                if (p.tickCount - TOLD.getOrDefault(p, -10000) > 1200) { TOLD.put(p, p.tickCount); tell(p, "**" + ItemSoul.name(s) + "** wants to come home. {-Your bags are full.} Make room for it."); }
                continue;
            }
            inv.setItem(slot, s.copy()); mine.remove(k--);
            String why = t.getStringOr("why", "");
            if (why.isEmpty()) continue;
            tell(p, "**" + ItemSoul.name(s) + "** " + why + " and is {+back with you}.");
            ItemSoul.say(p, s, ItemSoul.Mood.HOME);
            p.level().playSound(null, p.blockPosition(), SoundEvents.TRIDENT_RETURN, net.minecraft.sounds.SoundSource.PLAYERS, 1, .8f);
        }
    }
    static void tell(ServerPlayer p, String text) { p.sendSystemMessage(Emphasis.CHAT.of(text)); }
}
