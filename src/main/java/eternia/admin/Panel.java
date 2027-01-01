package eternia.admin;

import eternia.text.Voice;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import eternia.admin.PanelNet.Row;
import eternia.admin.PanelNet.Show;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Running a server without knowing commands (GOD, 31 Dec 2026: "frameworks for me to be a server admin better"). Key I or
 * /admin opens a panel; every button is a command under /admin, so everything also works from the console or the chat.
 * Operators only, checked by the server on every click. Rules: docs/ADMIN.md.
 */
public final class Panel {
    private Panel() {}
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("EterniaAdmin");
    static final List<String> TABS = List.of("Players", "Reports", "Undo", "Events", "Stories", "Settings", "Server");
    /** How near "near you" is, for undoing. */
    static final int NEAR = 32;
    private static final Set<UUID> INSPECT = new HashSet<>();
    private static final Map<UUID, String> LAST = new HashMap<>();
    private static final Map<UUID, Long> REPORTED = new HashMap<>();

    public static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(Show.TYPE, Show.CODEC, (m, c) -> PanelClient.receive(m));
            r.playToServer(PanelNet.Press.TYPE, PanelNet.Press.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) press(p, m.page(), m.command()); });
        });
        var game = NeoForge.EVENT_BUS;
        game.addListener(Panel::commands);
        game.addListener(EventPriority.HIGH, (ServerStartedEvent e) -> { Trail.open(e.getServer()); Trail.on(!Staff.of(e.getServer()).data.getBooleanOr("noTrail", false)); Party.opened(e.getServer()); });
        game.addListener((ServerStoppingEvent e) -> Undo.finish(e.getServer()));
        game.addListener((ServerStoppedEvent e) -> { Trail.close(); Undo.clear(); Party.clear(); Keep.clear(); cleanIn = 0; INSPECT.clear(); LAST.clear(); REPORTED.clear(); StoryPages.clear(); });
        game.addListener((ServerTickEvent.Post e) -> {
            int t = e.getServer().getTickCount();
            Undo.tick(e.getServer());
            if (t % 20 == 3) { Party.second(e.getServer()); clean(e.getServer()); }
            if (t % 200 == 11) Trail.flush();
        });
        game.addListener((PlayerContainerEvent.Close e) -> { if (e.getEntity() instanceof ServerPlayer p) Chests.closed(p); });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Chests.closed(p); INSPECT.remove(e.getEntity().getUUID()); });
        game.addListener((EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && !e.getLevel().isClientSide() && Party.stray(e.getEntity())) e.setCanceled(true); });
        game.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.LeftClickBlock e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || !INSPECT.contains(p.getUUID())) return;
            if (e.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) history(p, e.getPos());
            e.setCanceled(true);
        });
        game.addListener(EventPriority.HIGHEST, (PlayerInteractEvent.RightClickBlock e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || !INSPECT.contains(p.getUUID())) return;
            if (e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) history(p, e.getFace() == null ? e.getPos() : e.getPos().relative(e.getFace()));
            e.setCanceled(true);
        });
        Staff.register(); Keep.register(); Party.register(); eternia.city.Builders.register();
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) PanelClient.install(bus);
    }

    // ---- clicks ----

    /** Runs a button's command with the player's own rights, and shows the page again with what it said. Returns that. */
    static Component press(ServerPlayer p, String page, String command) {
        if (!Staff.operator(p)) { LOG.warn("{} is no operator and sent an admin click: {}", p.getScoreboardName(), command); return Component.empty(); }
        if (command.startsWith("admin page ")) { show(p, command.substring(11), false, Component.empty()); return Component.empty(); }
        var said = new ArrayList<Component>();
        var ears = new CommandSource() {
            @Override public void sendSystemMessage(Component message) { said.add(message); }
            @Override public boolean acceptsSuccess() { return true; }
            @Override public boolean acceptsFailure() { return true; }
            @Override public boolean shouldInformAdmins() { return false; }
        };
        Staff.server(p).getCommands().performPrefixedCommand(p.createCommandSourceStack().withSource(ears), command);
        LOG.info("{}: /{}", p.getScoreboardName(), command);
        Component last = said.isEmpty() ? Component.literal("Done.") : said.getLast();
        said.stream().filter(m -> !m.getString().equals("Saved.")).forEach(p::sendSystemMessage);   // the panel says that one, and it would fill the chat
        show(p, StoryPages.next(p, page), false, last);
        return last;
    }
    static void show(ServerPlayer p, String page, boolean open, Component notice) {
        var s = page(p, page, notice, open);
        LAST.put(p.getUUID(), s.page());
        PacketDistributor.sendToPlayer(p, s);
    }

    // ---- pages ----

    static Show page(ServerPlayer p, String page, Component notice, boolean open) {
        var server = Staff.server(p); var staff = Staff.of(server); var rows = new ArrayList<Row>();
        var part = page.split("/", 2); String about, title; int tab = Math.max(0, TABS.stream().map(t -> t.toLowerCase(Locale.ROOT)).toList().indexOf(part[0]));
        String id = part.length > 1 ? part[1] : "";
        if (part[0].equals("player") && staff.people().contains(id)) { tab = 0; title = staff.person(id).getStringOr("name", "?"); about = person(p, server, staff, id, rows); }
        else if (part[0].equals("copies") && online(server, id) != null) { tab = 0; title = staff.person(id).getStringOr("name", "?") + ": give back"; about = copies(online(server, id), rows); }
        else if (part[0].equals("who") && Trail.who(number(id)) != null) { tab = 2; var w = Trail.who(number(id)); title = "Undo " + w.name(); about = who(p, w, rows); }
        else if (StoryPages.PARTS.contains(part[0])) { var made = StoryPages.page(p, part[0], id, rows); return new Show(open, made.page(), 4, List.of(0, staff.reports().size()), made.title(), made.about(), rows, notice, made.figure()); }
        else switch (tab) {
            case 1 -> { title = "Reports from players"; about = reports(staff, rows); page = "reports"; }
            case 2 -> { title = "Undo griefing"; about = undo(p, rows); page = "undo"; }
            case 3 -> { title = "Events"; about = events(server, rows); page = "events"; }
            case 5 -> { title = "Settings"; about = settings(server, rows); page = "settings"; }
            case 6 -> { title = "How the server is doing"; about = lag(server, rows); page = "server"; }
            default -> { title = "Players"; about = players(p, server, staff, rows); page = "players"; }
        }
        return new Show(open, page, tab, List.of(0, staff.reports().size()), title, about, rows, notice, -1);
    }
    private static int number(String s) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return -1; } }
    private static ServerPlayer online(MinecraftServer s, String uuid) { try { return s.getPlayerList().getPlayer(UUID.fromString(uuid)); } catch (IllegalArgumentException e) { return null; } }
    static void head(List<Row> out, String name) { out.add(new Row(name, "", 0, "", "", PanelNet.HEAD)); }
    static void row(List<Row> out, String name, String end, String hint, String command, int flags) { out.add(new Row(name, end, PanelNet.PLAIN, hint, command, flags)); }

    static String ago(long time) {
        long m = (System.currentTimeMillis() - time) / 60_000;
        return m < 1 ? "just now" : m < 60 ? m + " min ago" : m < 48 * 60 ? m / 60 + (m < 120 ? " hour ago" : " hours ago") : m / 1440 + " days ago";
    }
    private static String world(String dim) { String s = dim.substring(dim.indexOf(':') + 1).replace('_', ' '); return s.isEmpty() ? "?" : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
    private static String place(CompoundTag t) { return world(t.getStringOr("dim", "overworld")) + " " + (int) t.getDoubleOr("x", 0) + ", " + (int) t.getDoubleOr("y", 0) + ", " + (int) t.getDoubleOr("z", 0); }

    private static String players(ServerPlayer me, MinecraftServer server, Staff staff, List<Row> rows) {
        var here = Staff.online(server);
        if (staff.away(me)) row(rows, "Go back to where I was", "", "Before your last visit or watch.", "admin back", PanelNet.CLOSE);
        for (var p : here) {
            String id = p.getStringUUID();
            row(rows, p.getScoreboardName() + (staff.frozen(id) ? " (frozen)" : "") + (staff.muted(id) ? " (muted)" : ""), (int) Math.ceil(p.getHealth()) + " health  " + world(p.level().dimension().identifier().toString()), "Look them up, help them or stop them.", "admin page player/" + id, 0);
        }
        var gone = staff.people().stream().filter(id -> online(server, id) == null && !staff.person(id).getStringOr("name", "").isEmpty() && !staff.person(id).getStringOr("name", "").startsWith("mock_"))
            .sorted(Comparator.comparingLong((String id) -> -staff.person(id).getLongOr("seen", 0))).limit(100).toList();
        if (!gone.isEmpty()) head(rows, "Not here now");
        for (String id : gone) row(rows, staff.person(id).getStringOr("name", "?") + (banned(server, staff, id) ? " (banned)" : ""), ago(staff.person(id).getLongOr("seen", 0)), "You can still undo what they did, or ban them.", "admin page player/" + id, 0);
        return "**" + here.size() + (here.size() == 1 ? " player** is" : " players** are") + " here. Click one to look them up, fix or stop them.";
    }
    private static boolean banned(MinecraftServer s, Staff staff, String id) { return s.getPlayerList().getBans().isBanned(new NameAndId(UUID.fromString(id), staff.person(id).getStringOr("name", "?"))); }

    private static String person(ServerPlayer me, MinecraftServer server, Staff staff, String id, List<Row> rows) {
        var t = staff.person(id); String n = t.getStringOr("name", "?"); var p = online(server, id); String about;
        if (p != null) {
            var j = eternia.artisans.PlayerPoints.journal(p); String race = eternia.race.Physiology.race(p), gift = j.getStringOr("package", "");
            var mythic = eternia.mythic.Mythic.held(p);
            about = "**" + world(p.level().dimension().identifier().toString()) + "** " + p.getBlockX() + ", " + p.getBlockY() + ", " + p.getBlockZ() + "  •  **" + (int) Math.ceil(p.getHealth()) + "** of " + (int) p.getMaxHealth() + " health  •  " + mode(p.gameMode.getGameModeForPlayer())
                + "\nRace **" + (race.isEmpty() ? "none yet" : race.replace('_', ' ')) + "**  •  Ability **" + (mythic != null ? mythic.name() : gift.isEmpty() ? "none yet" : ability(gift)) + "**"
                + "\nPlayed **" + p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.PLAY_TIME)) / 72000 + " h**  •  Connection **" + p.connection.latency() + " ms**";
            if (p != me) {
                head(rows, "Look");
                row(rows, "Go to them", "", "**Players > Go back** returns you.", "admin goto " + n, PanelNet.CLOSE);
                row(rows, "Watch them unseen", "", "You become a ghost nobody sees. **Players > Go back** ends it.", "admin watch " + n, PanelNet.CLOSE);
                row(rows, "Look in their bag", "", "You can take things out and put things in. Armour is in the fifth row.", "admin bag " + n, PanelNet.CLOSE);
                row(rows, "Look in their Ender Chest", "", "You can take things out and put things in.", "admin ender " + n, PanelNet.CLOSE);
            }
            head(rows, "Help");
            row(rows, "Give back lost things", "", "What they had before they died, or up to an hour or so ago.", "admin page copies/" + id, 0);
            row(rows, "Heal", "", "Full health, food, Mana and Stamina. Bad effects go.", "admin heal " + n, 0);
            row(rows, "They are stuck: send to spawn", "", "Also gets them out of a dungeon.", "admin unstick " + n, PanelNet.CONFIRM);
            if (p != me) row(rows, "Bring them to me", "", "", "admin bring " + n, 0);
        } else about = "Not here now. Last seen **" + ago(t.getLongOr("seen", 0)) + "**\n**" + place(t) + "**";
        int did = Trail.find(Trail.who(UUID.fromString(id), n), null, BlockPos.ZERO, -1, 0, false).size();
        if (me.getStringUUID().equals(id) && did == 0) return about;
        head(rows, "Stop");
        row(rows, "Undo what they did", did + (did == 1 ? " change" : " changes"), "Blocks they broke or placed, and what they took from chests.", "admin page who/" + Trail.who(UUID.fromString(id), n).id(), 0);
        if (me.getStringUUID().equals(id)) return about;
        boolean frozen = staff.frozen(id), muted = staff.muted(id);
        rows.add(new Row(frozen ? "Let them move again" : "Freeze them", frozen ? "FROZEN" : "", PanelNet.BAD, "They can't move, build, fight or use commands until you let go. They can still talk.", "admin freeze " + n, 0));
        rows.add(new Row(muted ? "Let them talk again" : "Mute for an hour", muted ? "MUTED" : "", PanelNet.BAD, "No chat and no private messages. They can still send reports.", "admin mute " + n + (muted ? " 0" : " 60"), 0));
        if (p != null) row(rows, "Kick", "", "They can come straight back.", "kick " + n, PanelNet.CONFIRM);
        if (server.isDedicatedServer()) {
            if (banned(server, staff, id)) row(rows, "Lift the ban", "BANNED", "They can join again.", "pardon " + n, 0);
            else row(rows, "Ban", "", "They can't join until you lift it.", "ban " + n, PanelNet.CONFIRM);
        }
        return about;
    }
    private static String ability(String id) { var a = eternia.progress.Abilities.ALL.get(id); return a != null ? a.name() : id.replace('_', ' '); }
    private static String mode(GameType m) { return switch (m) { case SURVIVAL -> "Survival"; case CREATIVE -> "Creative"; case ADVENTURE -> "Adventure"; case SPECTATOR -> "Spectator"; }; }

    private static String copies(ServerPlayer p, List<Row> rows) {
        var all = new ArrayList<>(Keep.of(p)); java.util.Collections.reverse(all);
        for (var c : all) {
            head(rows, ago(c.time()) + ", " + c.why().said);
            String n = p.getScoreboardName();
            row(rows, "Items and experience", c.items() + " items", "{-Replaces what they carry now.} That is kept too, so you can go back.", "admin giveback " + n + " " + c.time() + " items", PanelNet.CONFIRM);
            row(rows, "Everything, powers too", "", "Race, ability, skills and points as well. {-Replaces all they have now.}", "admin giveback " + n + " " + c.time() + " all", PanelNet.CONFIRM);
        }
        return all.isEmpty() ? "Nothing was kept yet. A copy is made when they join, before they die and every " + Keep.MINUTES + " minutes."
            : "Copies make themselves. {-If their body still lies somewhere, they can have things twice.}";
    }

    private static String reports(Staff staff, List<Row> rows) {
        for (var x : staff.reports()) if (x instanceof CompoundTag t) {
            int id = t.getIntOr("id", 0);
            head(rows, t.getStringOr("by", "?") + ", " + ago(t.getLongOr("time", 0)));
            row(rows, t.getStringOr("text", ""), "", t.getStringOr("text", "") + "\n" + place(t) + ". **Click to go there.**", "admin report goto " + id, PanelNet.CLOSE);
            row(rows, "Solved", "", "Takes it off the list and thanks them.", "admin report done " + id, 0);
        }
        return rows.isEmpty() ? "{+Nothing is waiting.} Players send you a report with **/report** and what is wrong." : "Click a report to go to where it was written.";
    }

    private record Sum(Trail.Who who, int[] n) {}   // broke, placed, items taken; newest first
    private static String undo(ServerPlayer p, List<Row> rows) {
        boolean looking = INSPECT.contains(p.getUUID());
        rows.add(new Row("Click a block to see who changed it", looking ? "ON" : "OFF", looking ? PanelNet.GOOD : PanelNet.PLAIN, "**Left-click** a block or chest: its story. **Right-click**: what was in front of it.", "admin inspect", looking ? 0 : PanelNet.CLOSE));
        if (Undo.canRedo()) row(rows, "Take back the last undo", "", "Everything is as it was before you undid it.", "admin redo", PanelNet.CONFIRM);
        var sums = new LinkedHashMap<Integer, Sum>(); var times = new HashMap<Integer, Long>();
        for (var c : Trail.find(null, p.level().dimension(), p.blockPosition(), NEAR, 0, false)) {
            var s = sums.computeIfAbsent(c.who.id(), k -> new Sum(Trail.who(k), new int[3])); times.putIfAbsent(c.who.id(), c.time);
            if (c.items()) s.n[2] += c.count; else if (!c.from.isAir() && (c.to.isAir() || c.to.getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock)) s.n[0]++; else s.n[1]++;
        }
        if (!sums.isEmpty()) head(rows, "Who changed something near here");
        for (var s : sums.values()) {
            var say = new ArrayList<String>();
            if (s.n[0] > 0) say.add("broke " + s.n[0]); if (s.n[1] > 0) say.add("placed " + s.n[1]); if (s.n[2] > 0) say.add("took " + s.n[2] + " items");
            row(rows, s.who.name() + ": " + (say.isEmpty() ? "used chests" : String.join(", ", say)), ago(times.get(s.who.id())), "Click to choose how much to undo.", "admin page who/" + s.who.id(), 0);
        }
        return sums.isEmpty() ? "Nobody changed anything within **" + NEAR + " blocks** in the last " + Trail.DAYS + " days. Go to where it happened." : "Within **" + NEAR + " blocks** of you, last " + Trail.DAYS + " days. Click who did it.";
    }
    private static final int[] SPANS = {10, 60, 24 * 60, Trail.DAYS * 24 * 60};
    private static String span(int minutes) { return minutes < 60 ? "Last " + minutes + " minutes" : minutes == 60 ? "Last hour" : minutes == 1440 ? "Last day" : minutes % 1440 == 0 ? "Last " + minutes / 1440 + " days" : "Last " + minutes / 60 + " hours"; }
    private static String who(ServerPlayer p, Trail.Who w, List<Row> rows) {
        for (boolean near : new boolean[] {true, false}) {
            head(rows, near ? "Within " + NEAR + " blocks of you" : "Everywhere");
            int before = -1;
            for (int m : SPANS) {
                int n = find(p, w, near, m).size(); if (n == before || n == 0) { before = n; continue; } before = n;
                row(rows, span(m), n + (n == 1 ? " change" : " changes"), "Puts back what they broke and took, and removes what they placed.", "admin undo " + w.id() + " " + m + (near ? " near" : " everywhere"), PanelNet.CONFIRM);
            }
            if (before <= 0) row(rows, "Nothing", "", "", "", PanelNet.HEAD);
        }
        return "What others changed since is left alone. {+You can take it back.}";
    }
    private static List<Trail.Change> find(ServerPlayer p, Trail.Who w, boolean near, int minutes) {
        return Trail.find(w, near ? p.level().dimension() : null, p.blockPosition(), near ? NEAR : -1, System.currentTimeMillis() - TimeUnit.MINUTES.toMillis(minutes), false);
    }

    private static String events(MinecraftServer server, List<Row> rows) {
        String running = Party.title();
        if (running != null) row(rows, "End: " + running, Party.guests() + " came", "Everyone who came is sent back to where they were.", "admin event end", PanelNet.CONFIRM);
        else {
            head(rows, "Here, where you stand");
            row(rows, "Everybody come here", "", "For a meeting, a contest, a wedding. They go home when you end it.", "admin event gather", PanelNet.CLOSE);
            row(rows, "Monster waves", Party.WAVES + " waves", "More players, more monsters. {+A present for everyone} who holds out.", "admin event waves", PanelNet.CLOSE);
            row(rows, "Boss fight: Rentfree", "", "The house crab comes one minute after the invitation.", "admin event boss", PanelNet.CLOSE);
            for (String b : Beasts.NAMES) row(rows, "Mythical beast: " + b, "", "{-Very strong.} One minute after the invitation.", "admin event beast " + b.toLowerCase(Locale.ROOT), PanelNet.CLOSE | PanelNet.CONFIRM);
        }
        head(rows, "For everyone, wherever they are");
        int left = Party.doubleMinutes();
        if (left > 0) rows.add(new Row("Stop double points", left + " min left", PanelNet.GOOD, "All training counts twice until then.", "admin event points 0", 0));
        else row(rows, "Double points for an hour", "", "Physical and Magika Points from training count {+twice}.", "admin event points 60", 0);
        row(rows, "A present for everyone", "", "Floats down beside each player.", "admin event present", 0);
        row(rows, "A golden pig for everyone", "", "They have to catch it.", "admin event goldie", 0);
        row(rows, "A fallen star near everyone", "", "Overworld only.", "admin event star", 0);
        row(rows, "Say something to everyone", "", "Big on every screen, and in the chat.", "admin say", PanelNet.TYPE);
        return running != null ? "**" + running + "** is running." : "Everyone gets a button to come along, and goes back to where they were at the end.";
    }

    private static String settings(MinecraftServer server, List<Row> rows) {
        for (var x : Settings.values()) if (x.here(server)) {
            boolean on = x.on(server);
            rows.add(new Row(x.title, on ? "ON" : "OFF", on ? PanelNet.GOOD : PanelNet.BAD, x.hint, "admin set " + x.id() + " " + !on, x == Settings.TRAIL && on ? PanelNet.CONFIRM : 0));
        }
        if (server.isDedicatedServer()) row(rows, "Invite a player", "", "Type their name in the chat.", "whitelist add", PanelNet.TYPE);
        row(rows, "Difficulty", server.overworld().getDifficulty().getSerializedName(), "Click for the next one.", "admin difficulty", 0);
        head(rows, "This place");
        row(rows, "New players start here", "", "Where you stand now.", "admin spawnhere", PanelNet.CONFIRM);
        row(rows, "Make a safe zone here", "50 blocks", "Nobody can fight, and nobody loses anything by dying.", "zone set safe 50", 0);
        row(rows, "Remove the zones here", "", "Only the ones an operator made.", "zone clear", PanelNet.CONFIRM);
        return "Click to switch. It works at once and stays after a restart.";
    }

    private record Crowd(ServerLevel level, ChunkPos at, int n, String most) {}
    private static String lag(MinecraftServer server, List<Row> rows) {
        double ms = server.getAverageTickTimeNanos() / 1e6; long worst = 0; for (long t : server.getTickTimesNanos()) worst = Math.max(worst, t);
        var rt = Runtime.getRuntime(); long used = (rt.totalMemory() - rt.freeMemory()) >> 20, most = rt.maxMemory() >> 20;
        int entities = 0, items = 0; var crowds = new ArrayList<Crowd>();
        for (var l : server.getAllLevels()) {
            var by = new HashMap<Long, Map<String, Integer>>();
            for (Entity e : l.getAllEntities()) { entities++; if (e instanceof ItemEntity) items++; by.computeIfAbsent(ChunkPos.pack(e.blockPosition()), k -> new HashMap<>()).merge(e.getType().getDescription().getString(), 1, Integer::sum); }
            by.forEach((k, v) -> { int n = v.values().stream().mapToInt(i -> i).sum(); if (n >= 25) crowds.add(new Crowd(l, ChunkPos.unpack(k), n, v.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey())); });
        }
        row(rows, "Remove items on the ground", items + " lying around", "{-Only things lying around.} Bodies and chests are safe. Players are told 30 seconds before.", "admin clean", PanelNet.CONFIRM);
        row(rows, "Save the world now", "", "It also saves by itself.", "save-all", 0);
        crowds.sort(Comparator.comparingInt(c -> -c.n));
        if (!crowds.isEmpty()) head(rows, "Most crowded places");
        for (var c : crowds.subList(0, Math.min(12, crowds.size()))) {
            int x = c.at.getMiddleBlockX(), z = c.at.getMiddleBlockZ();
            row(rows, c.n + " things, most of them " + c.most, world(c.level.dimension().identifier().toString()) + " " + x + ", " + z, "Click to go there as a ghost. **Players > Go back** returns you.", "admin spot " + c.level.dimension().identifier() + " " + x + " " + z, PanelNet.CLOSE);
        }
        String how = ms < 35 ? "{+Runs well.}" : ms < 50 ? "**Nearly full.**" : "{-Too slow:} everything lags.";
        return how + " **" + String.format(Locale.ROOT, "%.0f", ms) + "** of 50 ms used per tick, worst " + worst / 1_000_000 + "." + (server.isDedicatedServer() && Breather.held(ms) > 0 ? " Fewer wild creatures appear until it runs well." : "") + "\nMemory **" + used + "** of " + most + " MB  •  **" + entities + "** creatures and things  •  " + Trail.size() + " changes remembered";
    }

    /** The story of one block, in the chat. */
    private static void history(ServerPlayer p, BlockPos at) {
        var all = Trail.at(p.level().dimension(), at, 8);
        Staff.tell(p, "**" + at.getX() + ", " + at.getY() + ", " + at.getZ() + "**" + (all.isEmpty() ? " Nobody changed this in the last " + Trail.DAYS + " days." : ""));
        for (var c : all) p.sendSystemMessage(Component.literal(" " + ago(c.time) + "  ").withColor(0x9fb4c0).append(Emphasis.CHAT.of("**" + c.who.name() + "** ").append(c.items()
            ? Component.literal((c.count > 0 ? "took " + c.count + " " : "put in " + -c.count + " ")).append(c.item.getHoverName())
            : c.to.isAir() ? Component.literal("broke ").append(c.from.getBlock().getName()) : Component.literal("placed ").append(c.to.getBlock().getName()))).append(c.undone ? " (undone)" : ""));
    }

    // ---- commands ----

    @FunctionalInterface private interface Work { String on(CommandSourceStack s, String uuid, ServerPlayer target) throws CommandSyntaxException; }
    private static final SuggestionProvider<CommandSourceStack> NAMES = (c, b) -> SharedSuggestionProvider.suggest(Staff.of(c.getSource().getServer()).people().stream().map(id -> Staff.of(c.getSource().getServer()).person(id).getStringOr("name", "")), b);

    /** Text that starts with "!" means it did not work. */
    private static int say(CommandSourceStack s, String text) {
        if (text.startsWith("!")) { s.sendFailure(Component.literal(text.substring(1))); return 0; }
        s.sendSuccess(() -> Emphasis.CHAT.of(text), false); return 1;
    }
    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> player(boolean offline, Work work) {
        return argument("player", StringArgumentType.word()).suggests(NAMES).executes(c -> on(c, offline, work));
    }
    private static int on(com.mojang.brigadier.context.CommandContext<CommandSourceStack> c, boolean offline, Work work) throws CommandSyntaxException {
        var s = c.getSource(); String name = StringArgumentType.getString(c, "player");
        var p = s.getServer().getPlayerList().getPlayerByName(name); String id = p != null ? p.getStringUUID() : Staff.of(s.getServer()).find(name);
        if (id == null) return say(s, "!Nobody called " + name + " was ever here.");
        if (p == null && !offline) return say(s, "!" + name + " is not here now.");
        return say(s, work.on(s, id, p));
    }
    private static String named(CommandSourceStack s, String id) { return "**" + Staff.of(s.getServer()).person(id).getStringOr("name", "?") + "**"; }

    private static void commands(RegisterCommandsEvent e) {
        var d = e.getDispatcher();
        LiteralArgumentBuilder<CommandSourceStack> root = literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> { var p = c.getSource().getPlayerOrException(); show(p, LAST.getOrDefault(p.getUUID(), "players"), true, Component.empty()); return 1; });
        root.then(literal("page").then(argument("page", StringArgumentType.greedyString()).executes(c -> { show(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "page"), true, Component.empty()); return 1; })));

        root.then(literal("goto").then(player(false, (s, id, t) -> { var me = s.getPlayerOrException(); Staff.of(s.getServer()).leave(me); me.stopRiding(); me.teleportTo(t.level(), t.getX(), t.getY(), t.getZ(), Set.of(), t.getYRot(), t.getXRot(), true); return "You are with " + named(s, id) + "."; })));
        root.then(literal("watch").then(player(false, (s, id, t) -> {
            var me = s.getPlayerOrException(); if (me == t) return "!You can't watch yourself.";
            Staff.of(s.getServer()).leave(me); me.stopRiding(); me.setGameMode(GameType.SPECTATOR);
            var behind = t.position().subtract(net.minecraft.world.phys.Vec3.directionFromRotation(0, t.getYRot()).scale(4));
            me.teleportTo(t.level(), behind.x, t.getY() + 2.5, behind.z, Set.of(), t.getYRot(), 20, true);
            return "Watching " + named(s, id) + ". **/admin back** ends it.";
        })));
        root.then(literal("back").executes(c -> say(c.getSource(), Staff.of(c.getSource().getServer()).back(c.getSource().getPlayerOrException()) ? "You are back." : "!There is nowhere to go back to.")));
        root.then(literal("bring").then(player(false, (s, id, t) -> { var me = s.getPlayerOrException(); t.stopRiding(); t.teleportTo(me.level(), me.getX(), me.getY(), me.getZ(), Set.of(), t.getYRot(), t.getXRot(), true); Staff.moved(t); Staff.tell(t, "**" + me.getScoreboardName() + "** brought you here."); return named(s, id) + " is here."; })));
        root.then(literal("unstick").then(player(false, (s, id, t) -> {
            if (Snapshot.dungeon(t.level().dimension().identifier())) com.eternia.dungeons.DungeonRuntime.rescue(t);
            var at = s.getServer().getRespawnData(); var l = s.getServer().getLevel(at.dimension()); if (l == null) l = s.getServer().overworld();
            l.getChunk(at.pos()); int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.pos().getX(), at.pos().getZ());
            t.stopRiding(); t.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); t.fallDistance = 0;
            t.teleportTo(l, at.pos().getX() + .5, Math.abs(y - at.pos().getY()) > 24 ? at.pos().getY() : y, at.pos().getZ() + .5, Set.of(), at.yaw(), 0, true); Staff.moved(t);
            return named(s, id) + " is at spawn.";
        })));
        root.then(literal("heal").then(player(false, (s, id, t) -> { if (!t.isAlive()) return "!They are dead."; Snapshot.heal(t); return named(s, id) + " is healed."; })));
        root.then(literal("bag").then(player(false, (s, id, t) -> {
            var me = s.getPlayerOrException(); if (me == t) return "!That is your own bag.";
            me.openMenu(new SimpleMenuProvider((n, inv, x) -> ChestMenu.sixRows(n, inv, new Bag(t)), Component.literal(t.getScoreboardName() + "'s bag"))); return "Their bag is open.";
        })));
        root.then(literal("ender").then(player(false, (s, id, t) -> { s.getPlayerOrException().openMenu(new SimpleMenuProvider((n, inv, x) -> ChestMenu.threeRows(n, inv, t.getEnderChestInventory()), Component.literal(t.getScoreboardName() + "'s Ender Chest"))); return "Their Ender Chest is open."; })));
        root.then(literal("freeze").then(player(true, (s, id, t) -> {
            var staff = Staff.of(s.getServer()); boolean on = !staff.frozen(id);
            if (on && t != null && Staff.operator(t)) return "!They are an operator.";
            staff.freeze(id, on); if (!on && t != null) Staff.tell(t, "{+You can move again.}"); return named(s, id) + (on ? " is {-frozen}." : " can {+move again}.");
        })));
        root.then(literal("mute").then(player(true, (s, id, t) -> mute(s, id, t, 60)).then(argument("minutes", IntegerArgumentType.integer(0, 525_600)).executes(c -> on(c, true, (s, id, t) -> mute(s, id, t, IntegerArgumentType.getInteger(c, "minutes")))))));
        var when = argument("time", LongArgumentType.longArg());
        for (boolean all : new boolean[] {false, true}) when.then(literal(all ? "all" : "items").executes(c -> on(c, false, (s, id, t) -> {
            var copy = Keep.at(t, LongArgumentType.getLong(c, "time"));
            if (copy == null) return "!That copy is gone."; if (!t.isAlive()) return "!They are dead. Wait until they are back.";
            Keep.give(t, copy, all); Staff.tell(t, "{+A staff member gave your things back.}");
            return named(s, id) + " has what they had **" + ago(copy.time()) + "**.";
        })));
        root.then(literal("giveback").then(argument("player", StringArgumentType.word()).suggests(NAMES).then(when)));

        root.then(literal("inspect").executes(c -> {
            var p = c.getSource().getPlayerOrException(); boolean on = INSPECT.add(p.getUUID()); if (!on) INSPECT.remove(p.getUUID());
            return say(c.getSource(), on ? "**Left-click** a block or chest to see who changed it, **right-click** for the space in front of it. **/admin inspect** stops." : "You can build again.");
        }));
        var span = argument("minutes", IntegerArgumentType.integer(1, Trail.DAYS * 1440));
        for (boolean near : new boolean[] {true, false}) span.then(literal(near ? "near" : "everywhere").executes(c -> {
            var s = c.getSource(); var p = s.getPlayerOrException(); var w = Trail.who(IntegerArgumentType.getInteger(c, "who"));
            if (w == null) return say(s, "!Nobody has that number."); if (Undo.busy()) return say(s, "!Still working on the last one.");
            var found = find(p, w, near, IntegerArgumentType.getInteger(c, "minutes")); if (found.isEmpty()) return say(s, "!Nothing to undo.");
            Undo.undo(found, done(s.getServer(), p)); return say(s, "Undoing **" + found.size() + "** " + (found.size() == 1 ? "change" : "changes") + " by **" + w.name() + "**...");
        }));
        root.then(literal("undo").then(argument("who", IntegerArgumentType.integer(0)).then(span)));
        root.then(literal("redo").executes(c -> { var p = c.getSource().getPlayerOrException(); return say(c.getSource(), Undo.busy() ? "!Still working on the last one." : Undo.redo(done(c.getSource().getServer(), p)) ? "Taking it back..." : "!There is nothing to take back."); }));

        root.then(literal("report").then(literal("done").then(argument("id", IntegerArgumentType.integer(1)).executes(c -> {
            var staff = Staff.of(c.getSource().getServer()); var t = staff.report(IntegerArgumentType.getInteger(c, "id")); if (t == null) return say(c.getSource(), "!That report is gone.");
            staff.solve(t.getIntOr("id", 0)); var by = c.getSource().getServer().getPlayerList().getPlayerByName(t.getStringOr("by", ""));
            if (by != null) Staff.tell(by, "{+Your report was dealt with.} Thank you!"); return say(c.getSource(), "Solved.");
        }))).then(literal("goto").then(argument("id", IntegerArgumentType.integer(1)).executes(c -> {
            var me = c.getSource().getPlayerOrException(); var staff = Staff.of(c.getSource().getServer()); var t = staff.report(IntegerArgumentType.getInteger(c, "id")); if (t == null) return say(c.getSource(), "!That report is gone.");
            boolean was = staff.away(me); staff.leave(me); if (!Snapshot.go(me, t)) { if (!was) staff.person(me.getStringUUID()).remove("back"); return say(c.getSource(), "!That place is gone."); }
            return say(c.getSource(), "**" + t.getStringOr("by", "?") + "** wrote: " + t.getStringOr("text", ""));
        }))));

        var event = literal("event");
        event.then(literal("gather").executes(c -> gathered(c.getSource(), Party.gather(c.getSource().getPlayerOrException(), "The gathering", "**" + c.getSource().getPlayerOrException().getScoreboardName() + "** is calling everyone together.", false, null)))
            .then(argument("title", StringArgumentType.greedyString()).executes(c -> gathered(c.getSource(), Party.gather(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "title"), "**" + c.getSource().getPlayerOrException().getScoreboardName() + "** is calling everyone together.", false, null)))));
        event.then(literal("waves").executes(c -> c.getSource().getServer().overworld().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL ? say(c.getSource(), "!There are no monsters on Peaceful. Change the difficulty under Settings.")
            : gathered(c.getSource(), Party.gather(c.getSource().getPlayerOrException(), "Monster waves", "Hold out for **" + Party.WAVES + " waves** and get {+a present}!", true, null))));
        event.then(literal("boss").executes(c -> gathered(c.getSource(), Party.boss(c.getSource().getPlayerOrException(), "Boss fight: Rentfree", "boss summon rentfree"))));
        var beast = literal("beast"); for (String b : Beasts.NAMES) { String k = b.toLowerCase(Locale.ROOT); beast.then(literal(k).executes(c -> gathered(c.getSource(), Party.boss(c.getSource().getPlayerOrException(), "Mythical beast: " + b, "mythical summon " + k)))); } event.then(beast);
        event.then(literal("end").executes(c -> say(c.getSource(), Party.end(c.getSource().getServer()) ? "It is over, and everyone is home." : "!No event is running.")));
        event.then(literal("points").then(argument("minutes", IntegerArgumentType.integer(0, 1440)).executes(c -> { int m = IntegerArgumentType.getInteger(c, "minutes"); Party.doublePoints(c.getSource().getServer(), m); return say(c.getSource(), m == 0 ? "Double points are over." : "**Double points** for **" + m + " minutes**."); })));
        each(event, "present", "presents", eternia.fun.Fun::present); each(event, "goldie", "golden pigs", eternia.fun.Fun::goldie); each(event, "star", "fallen stars", eternia.forging.Forging::star);
        root.then(event);
        root.then(literal("say").then(argument("text", StringArgumentType.greedyString()).executes(c -> { String text = StringArgumentType.getString(c, "text"); for (var p : Staff.online(c.getSource().getServer())) { eternia.fun.Fun.cheer(p, "FROM THE STAFF", text, 0xffda8b); Voice.STAFF.say("", text).to(p); } return 1; })));

        root.then(literal("set").then(argument("what", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(Settings.values()).map(Settings::id), b)).then(argument("on", BoolArgumentType.bool()).executes(c -> {
            String what = StringArgumentType.getString(c, "what"); boolean on = BoolArgumentType.getBool(c, "on");
            for (var x : Settings.values()) if (x.id().equals(what) && x.here(c.getSource().getServer())) {
                // Who may come in is for those who may also ban.
                if (x == Settings.WHITELIST && !c.getSource().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_ADMIN)) return say(c.getSource(), "!You need higher rights for that.");
                x.set(c.getSource().getServer(), on); return say(c.getSource(), "**" + x.title + "**: " + (on ? "{+on}" : "{-off}"));
            }
            return say(c.getSource(), "!There is no such setting.");
        }))));
        // Characters, quests and special items: every button of those pages, as words after "make".
        root.then(literal("make").then(argument("what", StringArgumentType.greedyString()).executes(c -> say(c.getSource(), StoryPages.run(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "what"))))));
        root.then(literal("difficulty").executes(c -> { var s = c.getSource().getServer(); var all = net.minecraft.world.Difficulty.values(); var next = all[(s.overworld().getDifficulty().ordinal() + 1) % all.length]; s.setDifficulty(next, true); return say(c.getSource(), "Difficulty: **" + next.getSerializedName() + "**"); }));
        root.then(literal("spawnhere").executes(c -> { var p = c.getSource().getPlayerOrException(); p.level().setRespawnData(net.minecraft.world.level.storage.LevelData.RespawnData.of(p.level().dimension(), p.blockPosition(), p.getYRot(), 0)); return say(c.getSource(), "New players start **here**."); }));
        root.then(literal("clean").executes(c -> { if (cleanIn > 0) return say(c.getSource(), "!Already counting down."); cleanIn = 30; for (var p : Staff.online(c.getSource().getServer())) Staff.tell(p, "{-Everything lying on the ground goes in 30 seconds.} Pick up what you need."); return say(c.getSource(), "In **30 seconds**."); }));
        root.then(literal("spot").then(argument("world", net.minecraft.commands.arguments.DimensionArgument.dimension()).then(argument("x", IntegerArgumentType.integer()).then(argument("z", IntegerArgumentType.integer()).executes(c -> {
            var me = c.getSource().getPlayerOrException(); var l = net.minecraft.commands.arguments.DimensionArgument.getDimension(c, "world"); int x = IntegerArgumentType.getInteger(c, "x"), z = IntegerArgumentType.getInteger(c, "z");
            var chunk = new ChunkPos(x >> 4, z >> 4); double y = 80; for (Entity x2 : l.getAllEntities()) if (x2 != me && x2.chunkPosition().equals(chunk)) { y = x2.getY() + 2; break; }
            Staff.of(c.getSource().getServer()).leave(me); me.stopRiding(); me.setGameMode(GameType.SPECTATOR); me.teleportTo(l, x + .5, y, z + .5, Set.of(), me.getYRot(), 30, true); return say(c.getSource(), "**/admin back** returns you.");
        })))));
        d.register(root);

        // For every player.
        d.register(literal("event").then(literal("join").executes(c -> { var p = c.getSource().getPlayerOrException(); String no = Party.join(p); if (no != null) Staff.tell(p, no); return no == null ? 1 : 0; }))
            .then(literal("leave").executes(c -> { var p = c.getSource().getPlayerOrException(); if (Party.leave(p)) return 1; Staff.tell(p, "{-You are not at an event.}"); return 0; })));
        d.register(literal("report").executes(c -> say(c.getSource(), "Write what is wrong: **/report** someone broke my house")).then(argument("text", StringArgumentType.greedyString()).executes(c -> {
            var p = c.getSource().getPlayerOrException(); String text = StringArgumentType.getString(c, "text").strip(); long now = System.currentTimeMillis();
            if (text.length() < 3) return say(c.getSource(), "!Write what is wrong, too."); if (now - REPORTED.getOrDefault(p.getUUID(), 0L) < 30_000) return say(c.getSource(), "!You just sent one. Wait half a minute.");
            REPORTED.put(p.getUUID(), now); Staff.of(c.getSource().getServer()).report(p, text.substring(0, Math.min(200, text.length())));
            return say(c.getSource(), "{+Sent to the staff}, with the place where you stand.");
        })));
    }
    static int cleanIn;
    private static void clean(MinecraftServer s) {
        if (cleanIn == 0 || --cleanIn > 0) { if (cleanIn == 5) for (var p : Staff.online(s)) Staff.tell(p, "{-5 seconds.}"); return; }
        int n = 0; for (var l : s.getAllLevels()) { var all = new ArrayList<Entity>(); for (Entity e : l.getAllEntities()) if (e instanceof ItemEntity) all.add(e); all.forEach(Entity::discard); n += all.size(); }
        for (var p : Staff.online(s)) Staff.tell(p, "**" + n + "** things on the ground are gone.");
    }
    private static String mute(CommandSourceStack s, String id, ServerPlayer t, int minutes) {
        Staff.of(s.getServer()).mute(id, minutes == 0 ? 0 : System.currentTimeMillis() + minutes * 60_000L);
        if (t != null) Staff.tell(t, minutes == 0 ? "{+You can talk again.}" : "{-You are muted} for **" + minutes + " minutes**.");
        return named(s, id) + (minutes == 0 ? " can {+talk again}." : " is {-muted} for **" + minutes + " minutes**.");
    }
    /** An undo may take a while: tells whoever started it, in the chat and on the panel if it is still open. */
    private static java.util.function.Consumer<String> done(MinecraftServer s, ServerPlayer by) {
        return text -> { LOG.info("{}: {}", by.getScoreboardName(), text.replaceAll("\\{[+-]|[*}]", "")); var p = s.getPlayerList().getPlayer(by.getUUID()); if (p == null) return; Staff.tell(p, text); if (Staff.operator(p)) show(p, LAST.getOrDefault(p.getUUID(), "undo"), false, Emphasis.CHAT.of(text)); };
    }
    private static int gathered(CommandSourceStack s, boolean ok) { return say(s, ok ? "**Everyone is invited.** End it under **Events**." : "!Another event is still running. End it first."); }
    private static void each(LiteralArgumentBuilder<CommandSourceStack> event, String name, String many, java.util.function.Predicate<ServerPlayer> work) {
        event.then(literal(name).executes(c -> { int n = 0; for (var p : Staff.online(c.getSource().getServer())) if (p.isAlive() && !p.isSpectator() && !eternia.creation.Creation.pending(p) && work.test(p)) n++; return say(c.getSource(), n == 0 ? "!Nobody is in a place where that works." : "**" + n + "** " + many + " on the way."); }));
    }
    /** The beasts that can be called, from eternia.mythical. */
    private static final class Beasts { static final List<String> NAMES = eternia.mythical.Mythical.names(); }
}
