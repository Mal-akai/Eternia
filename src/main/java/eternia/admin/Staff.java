package eternia.admin;

import eternia.text.Emphasis;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** What the server remembers for its operators: everyone who ever joined, who is muted or frozen, the way back, and reports. */
final class Staff extends SavedData {
    private static final SavedDataType<Staff> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "admin"),
        Staff::new, CompoundTag.CODEC.xmap(Staff::new, b -> b.data), null);
    final CompoundTag data;
    private Staff() { this(new CompoundTag()); }
    private Staff(CompoundTag data) { this.data = data.copy(); }
    static Staff of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(TYPE); }

    static boolean operator(ServerPlayer p) { return p.createCommandSourceStack().permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER); }
    static MinecraftServer server(ServerPlayer p) { return p.level().getServer(); }
    static List<ServerPlayer> online(MinecraftServer s) { return List.copyOf(s.getPlayerList().getPlayers()); }

    // ---- people ----

    private CompoundTag part(String name) { if (!data.contains(name)) data.put(name, new CompoundTag()); return data.getCompoundOrEmpty(name); }
    Set<String> people() { return part("people").keySet(); }
    /** What is known of a player, by uuid. Live: change it, then call setDirty. */
    CompoundTag person(String uuid) { var all = part("people"); if (!all.contains(uuid)) all.put(uuid, new CompoundTag()); return all.getCompoundOrEmpty(uuid); }
    String find(String name) { for (String id : people()) if (person(id).getStringOr("name", "").equalsIgnoreCase(name)) return id; return null; }
    private void seen(ServerPlayer p) {
        var t = person(p.getStringUUID());
        t.putString("name", p.getScoreboardName()); t.putLong("seen", System.currentTimeMillis()); place(t, p); setDirty();
    }
    private static void place(CompoundTag t, ServerPlayer p) {
        t.putString("dim", p.level().dimension().identifier().toString());
        t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ()); t.putFloat("yaw", p.getYRot()); t.putFloat("pitch", p.getXRot());
    }

    boolean muted(String uuid) { return people().contains(uuid) && person(uuid).getLongOr("muted", 0) > System.currentTimeMillis(); }
    boolean frozen(String uuid) { return people().contains(uuid) && person(uuid).getBooleanOr("frozen", false); }
    static boolean frozen(ServerPlayer p) { return of(server(p)).frozen(p.getStringUUID()); }
    void mute(String uuid, long until) { person(uuid).putLong("muted", until); setDirty(); }
    void freeze(String uuid, boolean on) { person(uuid).putBoolean("frozen", on); setDirty(); }

    /** The place to go back to after a visit, a watch or an event. The first one counts until it is used. */
    void leave(ServerPlayer p) {
        var t = person(p.getStringUUID()); if (t.contains("back")) return;
        var b = new CompoundTag(); place(b, p); b.putString("mode", p.gameMode.getGameModeForPlayer().getName()); t.put("back", b); setDirty();
    }
    boolean away(ServerPlayer p) { return person(p.getStringUUID()).contains("back"); }
    boolean back(ServerPlayer p) {
        var t = person(p.getStringUUID()); if (!t.contains("back")) return false;
        var b = t.getCompoundOrEmpty("back").copy(); t.remove("back"); setDirty();
        // Only watching changes the game mode.
        if (p.isSpectator()) p.setGameMode(net.minecraft.world.level.GameType.byName(b.getStringOr("mode", "survival")));
        return Snapshot.go(p, b);
    }

    // ---- reports ----

    ListTag reports() { if (!data.contains("reports")) data.put("reports", new ListTag()); return data.getListOrEmpty("reports"); }
    CompoundTag report(int id) { for (Tag t : reports()) if (t instanceof CompoundTag c && c.getIntOr("id", 0) == id) return c; return null; }
    int report(ServerPlayer by, String text) {
        var t = new CompoundTag(); int id = data.getIntOr("nextReport", 1); data.putInt("nextReport", id + 1);
        t.putInt("id", id); t.putString("by", by.getScoreboardName()); t.putString("text", text); t.putLong("time", System.currentTimeMillis()); place(t, by);
        reports().add(t); setDirty();
        for (var p : online(server(by))) if (operator(p)) {
            p.sendSystemMessage(Emphasis.CHAT.of("{-Report} from **" + by.getScoreboardName() + "**: ").append(Component.literal(text + "  ")).append(click("[OPEN]", "/admin page reports")));
            p.playSound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BELL.value(), .7f, 1.2f);
        }
        return id;
    }
    boolean solve(int id) { boolean gone = reports().removeIf(t -> t instanceof CompoundTag c && c.getIntOr("id", 0) == id); setDirty(); return gone; }

    static Component click(String label, String command) { return Component.literal(label).withStyle(s -> s.withBold(true).withColor(0x6fe08a).withClickEvent(new ClickEvent.RunCommand(command))); }
    static void tell(ServerPlayer p, String text) { p.sendSystemMessage(Emphasis.CHAT.of(text)); }

    // ---- keeping to it ----

    private static final Map<ServerPlayer, net.minecraft.world.phys.Vec3> HELD = new WeakHashMap<>();
    private static final List<String> TALK = List.of("msg", "tell", "w", "me", "say", "teammsg", "tm"), ALLOWED = List.of("msg", "tell", "w", "report");

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) joined(p); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) of(server(p)).seen(p); });
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) tick(p); });
        bus.addListener(EventPriority.HIGHEST, (ServerChatEvent e) -> { if (silent(e.getPlayer())) e.setCanceled(true); });
        bus.addListener(EventPriority.HIGHEST, (CommandEvent e) -> {
            if (!(e.getParseResults().getContext().getSource().getEntity() instanceof ServerPlayer p) || e.getParseResults().getContext().getNodes().isEmpty()) return;
            String root = e.getParseResults().getContext().getNodes().getFirst().getNode().getName();
            if (TALK.contains(root) && silent(p)) e.setCanceled(true);
            else if (frozen(p) && !operator(p) && !ALLOWED.contains(root)) { tell(p, "{-You are frozen.} Talk to the staff first."); e.setCanceled(true); }
        });
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.LeftClickBlock e) -> { if (e.getEntity() instanceof ServerPlayer p && frozen(p)) e.setCanceled(true); });
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.RightClickBlock e) -> { if (e.getEntity() instanceof ServerPlayer p && frozen(p)) e.setCanceled(true); });
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.RightClickItem e) -> { if (e.getEntity() instanceof ServerPlayer p && frozen(p)) e.setCanceled(true); });
        bus.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.EntityInteract e) -> { if (e.getEntity() instanceof ServerPlayer p && frozen(p)) e.setCanceled(true); });
        bus.addListener(EventPriority.HIGHEST, (AttackEntityEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && frozen(p)) e.setCanceled(true); });
        bus.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && frozen(p) || e.getSource().getEntity() instanceof ServerPlayer by && frozen(by)) e.setCanceled(true);
        });
    }
    private static boolean silent(ServerPlayer p) {
        var s = of(server(p)); if (!s.muted(p.getStringUUID())) return false;
        long left = (s.person(p.getStringUUID()).getLongOr("muted", 0) - System.currentTimeMillis()) / 60_000 + 1;
        tell(p, "{-You are muted} for **" + left + (left == 1 ? " more minute**." : " more minutes**.")); return true;
    }
    private static void joined(ServerPlayer p) {
        var s = of(server(p)); s.seen(p);
        if (!operator(p) || eternia.dev.Mock.is(p)) return;
        int open = s.reports().size();
        if (open > 0) p.sendSystemMessage(Emphasis.CHAT.of("**" + open + (open == 1 ? " report** is" : " reports** are") + " waiting for you. ").append(click("[OPEN]", "/admin page reports")));
        var me = s.person(p.getStringUUID());
        if (!me.getBooleanOr("knows", false) && server(p).isDedicatedServer()) {
            me.putBoolean("knows", true); s.setDirty();
            p.sendSystemMessage(Emphasis.CHAT.of("You run this server. Press ").append(Component.keybind(PanelNet.KEY).withStyle(x -> x.withBold(true).withColor(0xffce71))).append(Emphasis.CHAT.of(" or type **/admin** for everything you need.")));
        }
    }
    private static void tick(ServerPlayer p) {
        if (!frozen(p)) { HELD.remove(p); return; }
        var at = HELD.computeIfAbsent(p, k -> k.position());
        if (p.isPassenger()) p.stopRiding();
        if (p.position().distanceToSqr(at) > .04) { p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot()); }
        p.fallDistance = 0;
        if (p.tickCount % 40 == 0) p.sendOverlayMessage(Emphasis.CHAT.of("{-You are frozen.} The staff wants to talk to you."));
    }
    /** After a staff member moved a frozen player, they are held at the new place. */
    static void moved(ServerPlayer p) { HELD.remove(p); }
}
