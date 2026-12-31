package eternia.folk;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eternia.economy.Money;
import eternia.playtest.TestMenu;
import eternia.rewards.Rewards;
import eternia.text.Emphasis;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Who rules Veyr, and the elections (docs/ELECTIONS.md, lore: docs/lore/VEYR.md, "The Charter of the Free Crown").
 * Every grown person of the city has one vote and so has every citizen who plays; nobody's counts more. The city's people
 * vote for whoever promises what they worry about, has done something for the city, and has talked to them. Ruling makes
 * nobody stronger in a fight: a ruler's two promises help every citizen alike. PROVISIONAL: every number.
 */
public final class Crown {
    private Crown() {}
    /** How long things take: in Minecraft days for someone who is the only citizen, in real hours as soon as there are more. */
    static final int CAMPAIGN_DAYS = 3, RUNOFF_DAYS = 1, TERM_DAYS = 12, FEAST_DAYS = 4;
    static final int CAMPAIGN_HOURS = 24, RUNOFF_HOURS = 12, TERM_HOURS = 168, FEAST_HOURS = 48;
    /** The Merit that lets a citizen stand, and what a ruler gets for a petition. */
    static final int STAND = Civic.HONOUR, PETITION_MERIT = 5, PETITION_COINS = 100;
    static final int MOST_CANDIDATES = 8;
    static final List<String> STYLES = List.of("King", "Queen", "Ruler");
    /** Guests of the city, and those too young: they have no vote. */
    private static final Set<String> NO_VOTE = Set.of("envoy", "child");

    record Cause(String id, String name, String answer, List<String> worry) {}
    record Answer(String label, String said, String plus, String minus) {}
    record Question(String ask, List<Answer> answers) {}
    static final Map<String, Cause> CAUSES = new LinkedHashMap<>();
    static final Map<String, List<String>> RIVALS = new LinkedHashMap<>();
    static final List<Question> DEBATE, PETITIONS;
    static {
        try (var in = Crown.class.getResourceAsStream("/eternia/registry/crown.json")) {
            var all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : all.getAsJsonObject("causes").entrySet()) { var o = e.getValue().getAsJsonObject(); CAUSES.put(e.getKey(), new Cause(e.getKey(), Lines.text(o, "name"), Lines.text(o, "answer"), Lines.strings(o, "worry"))); }
            var rivals = all.getAsJsonObject("rivals"); for (String id : rivals.keySet()) RIVALS.put(id, Lines.strings(rivals, id));
            DEBATE = questions(all, "debate"); PETITIONS = questions(all, "petitions");
        } catch (Exception e) { throw new IllegalStateException("crown.json", e); }
    }
    /** Answers are [label, what came of it (petitions only), who likes it, who does not]. */
    private static List<Question> questions(JsonObject all, String key) {
        return all.getAsJsonArray(key).asList().stream().map(JsonElement::getAsJsonObject).map(q -> new Question(Lines.text(q, "ask"), q.getAsJsonArray("answers").asList().stream().map(a -> {
            var w = a.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList(); int n = w.size();
            return new Answer(w.get(0), n > 3 ? w.get(1) : "", w.get(n - 2), w.get(n - 1));
        }).toList())).toList();
    }

    // ---- what is kept ----

    /**
     * Per city id: "ruler" (an id of cast.json or a player's UUID, "" for nobody), "name", "style", "causes", "since" and "sinceMs",
     * "changes" (counts every new ruler), "approval" per cause, "petition" (day), "feast" and "feastMs", "past" (names); and of an
     * election "stage" ("", "vote", "runoff"), "stageAt", "stageMs", "count", "round", "votes" (player to candidate) and "who", the candidates.
     */
    static final class Data extends SavedData {
        static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "crown"), () -> new Data(new CompoundTag()), CompoundTag.CODEC.xmap(Data::new, d -> d.all), null);
        final CompoundTag all;
        Data(CompoundTag t) { all = t.copy(); }
        CompoundTag veyr() {
            if (!all.contains(Civic.CITY)) {
                var t = new CompoundTag(); t.putString("ruler", Cast.MONARCH); t.putString("name", "Ilyan"); t.putString("style", "King"); put(t, "causes", RIVALS.get(Cast.MONARCH)); t.putInt("fresh", 1);
                all.put(Civic.CITY, t);
            }
            return all.getCompoundOrEmpty(Civic.CITY);
        }
    }
    private static Data data(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Data.TYPE); }
    /** What is known, for looking only. Null without a server. */
    private static CompoundTag now() { var s = ServerLifecycleHooks.getCurrentServer(); return s == null || s.overworld() == null ? null : data(s).veyr(); }
    static CompoundTag of(MinecraftServer s) { return data(s).veyr(); }
    private static void dirty(MinecraftServer s) { data(s).setDirty(); }
    private static void put(CompoundTag t, String key, List<String> all) { t.putString(key, String.join(",", all)); }
    private static List<String> list(CompoundTag t, String key) { String s = t.getStringOr(key, ""); return s.isEmpty() ? List.of() : List.of(s.split(",")); }
    private static CompoundTag sub(CompoundTag t, String key) { if (!t.contains(key)) t.put(key, new CompoundTag()); return t.getCompoundOrEmpty(key); }

    static String ruler(MinecraftServer s) { return of(s).getStringOr("ruler", ""); }
    public static boolean rules(ServerPlayer p) { return ruler(p.level().getServer()).equals(p.getStringUUID()); }
    /** Whether this person of the cast wears the crown. Without a world it is whoever the story starts with. */
    public static boolean rules(String id) { var t = now(); return id.equals(t == null ? Cast.MONARCH : t.getStringOr("ruler", "")); }
    public static int changes() { var t = now(); return t == null ? 0 : t.getIntOr("changes", 0); }
    /** "King of Veyr", or whatever a player ruler wants to be called. */
    static String title(MinecraftServer s) { return of(s).getStringOr("style", "Ruler") + " of Veyr"; }
    static String named(MinecraftServer s) { var t = of(s); String style = t.getStringOr("style", "Ruler"), name = t.getStringOr("name", "?"); return t.getStringOr("ruler", "").isEmpty() ? "nobody" : style.equals("Ruler") ? name : style + " " + name; }
    static List<String> promises(MinecraftServer s) { return list(of(s), "causes"); }
    /** What the ruler's promises add for this citizen to a kind of {@link eternia.progress.Crafts}: the same as a Member of that house gets. */
    static int craft(ServerPlayer p, String kind) {
        var s = p.level().getServer(); if (s == null) return 0;
        for (String id : promises(s)) { var h = Houses.ALL.get(id); if (h != null && h.craft().equals(kind)) return Civic.citizen(p) ? h.perk()[0] : 0; }
        return 0;
    }

    // ---- the cast and the crown ----

    /** Which of their lines someone of the cast uses now: "" as written, "after_" for Ilyan without the crown, "crown_" for another with it. */
    static String part(String id) { boolean on = rules(id); return id.equals(Cast.MONARCH) ? on ? "" : "after_" : on ? "crown_" : ""; }
    private static final Pattern DATED = Pattern.compile("\\b[Tt]he King\\b|King Ilyan|new King");
    /** False for a line about King Ilyan while somebody else rules. */
    static boolean current(String line) { return !DATED.matcher(line).find() || rules(Cast.MONARCH); }
    static List<String> current(List<String> all) {
        if (rules(Cast.MONARCH)) return all;
        var left = all.stream().filter(Crown::current).toList();
        return left.isEmpty() ? all : left;
    }
    /** For a line that has to be said anyway, such as a favour: he is only Ilyan then. */
    static String plain(String text) { return text.contains("King Ilyan") && !rules(Cast.MONARCH) ? text.replace("King Ilyan", "Ilyan") : text; }

    // ---- time ----

    /** Whether the player who is here is the only citizen: then time is counted in days played, so that nobody waits for real days. */
    static boolean alone(MinecraftServer s) { return Register.citizens(s, Civic.CITY).size() < 2; }
    /** How much of this span is left, in ticks or milliseconds; none or less when it is over. */
    private static long left(MinecraftServer s, long at, long ms, int days, int hours, String set) {
        int own = of(s).getIntOr(set, 0);   // an operator's own hours
        if (own == 0 && alone(s)) return (days * 24000L - (s.overworld().getGameTime() - at)) * 50;
        return (own > 0 ? own : hours) * 3600000L - (System.currentTimeMillis() - ms);
    }
    static boolean voting(MinecraftServer s) { return !of(s).getStringOr("stage", "").isEmpty(); }
    static boolean runoff(MinecraftServer s) { return of(s).getStringOr("stage", "").equals("runoff"); }
    static long stageLeft(MinecraftServer s) {
        var t = of(s); boolean second = runoff(s);
        return left(s, t.getLongOr("stageAt", 0), t.getLongOr("stageMs", 0), second ? RUNOFF_DAYS : CAMPAIGN_DAYS, second ? RUNOFF_HOURS : CAMPAIGN_HOURS, second ? "runoffHours" : "voteHours");
    }
    /** Until the next election may start. The first one may start at once. */
    static long termLeft(MinecraftServer s) { var t = of(s); return t.getIntOr("fresh", 0) == 1 ? 0 : left(s, t.getLongOr("since", 0), t.getLongOr("sinceMs", 0), TERM_DAYS, TERM_HOURS, "termHours"); }
    static String span(long ms) {
        long min = Math.max(1, (ms + 59999) / 60000);
        return min < 90 ? min + (min == 1 ? " minute" : " minutes") : min < 48 * 60 ? (min + 30) / 60 + " hours" : (min + 720) / 1440 + " days";
    }

    // ---- candidates ----

    static List<CompoundTag> candidates(MinecraftServer s) { return of(s).getListOrEmpty("who").compoundStream().toList(); }
    static CompoundTag candidate(MinecraftServer s, String id) { return candidates(s).stream().filter(c -> c.getStringOr("id", "").equals(id)).findFirst().orElse(null); }
    static CompoundTag candidate(ServerPlayer p) { return voting(p.level().getServer()) ? candidate(p.level().getServer(), p.getStringUUID()) : null; }
    static boolean worthy(ServerPlayer p) { return Civic.citizen(p) && (Civic.noble(p) || Civic.merit(p) >= STAND); }

    /** Calls the election. Ilyan and Rhen always stand. */
    static void open(MinecraftServer s) {
        var t = of(s); if (voting(s)) return;
        t.putInt("count", t.getIntOr("count", 0) + 1); t.putInt("round", 1); t.put("votes", new CompoundTag());
        var who = new ListTag();
        for (var r : RIVALS.entrySet()) {
            var c = new CompoundTag(); var story = Cast.PEOPLE.get(r.getKey());
            c.putString("id", r.getKey()); c.putString("name", r.getKey().equals(Cast.MONARCH) ? "Ilyan" : story.spoken()); c.putBoolean("npc", true); put(c, "causes", r.getValue());
            c.putString("house", story.house()); who.add(c);
        }
        t.put("who", who); stage(s, "vote");
        tell(s, "{+Veyr is holding an election!} Everyone in the city has **one vote**, and so has every citizen. Type **/crown** to see who stands. Voting ends in **" + span(stageLeft(s)) + "**.");
    }
    private static void stage(MinecraftServer s, String stage) {
        var t = of(s); t.putString("stage", stage); t.putLong("stageAt", s.overworld().getGameTime()); t.putLong("stageMs", System.currentTimeMillis()); dirty(s);
    }
    private static void tell(MinecraftServer s, String line) { s.getPlayerList().broadcastSystemMessage(Emphasis.CHAT.of(line), false); }

    /** Why this player cannot stand now, or null. */
    static String refusal(ServerPlayer p) {
        var s = p.level().getServer();
        if (!Civic.citizen(p)) return "Only a **citizen** can stand. {-Swear the oath with Oswin first.}";
        if (!worthy(p)) return "People will ask what you have done for them. You need **" + STAND + " Merit**, and you have **" + Civic.merit(p) + "**. {-Favours and house work give it.}";
        if (candidate(p) != null) return "You're on the list already, love. **Go and talk to people!**";
        if (runoff(s)) return "It's down to two names now. {-Next time, come sooner.}";
        if (!voting(s) && termLeft(s) > 0) return "We voted not long ago. {-The next election can start in " + span(termLeft(s)) + ".}";
        if (candidates(s).size() >= MOST_CANDIDATES && voting(s)) return "The list is full. {-I've never seen that before.}";
        return null;
    }
    static boolean stand(ServerPlayer p, String a, String b) {
        var s = p.level().getServer();
        if (refusal(p) != null || a.equals(b) || !CAUSES.containsKey(a) || !CAUSES.containsKey(b)) return false;
        open(s);
        var t = of(s); var c = new CompoundTag();
        c.putString("id", p.getStringUUID()); c.putString("name", Talk.you(p)); put(c, "causes", List.of(a, b));
        if (rules(p)) c.put("approval", sub(t, "approval").copy());
        record(p, c);
        var who = t.getListOrEmpty("who"); who.add(c); t.put("who", who); dirty(s);
        eternia.fun.Fun.cheer(p, "YOU'RE STANDING!", "**Talk to people in Veyr** and ask for their vote.", 0xffd35a);
        tell(s, "**" + Talk.you(p) + "** stands for election in Veyr: {+" + CAUSES.get(a).name() + "} and {+" + CAUSES.get(b).name() + "}.");
        return true;
    }
    /** Writes down what the city knows of a candidate, so that it still counts when they are offline. */
    private static void record(ServerPlayer p, CompoundTag c) {
        c.putInt("merit", Civic.merit(p)); c.putString("name", Talk.you(p)); c.putString("house", Civic.house(p) == null ? "" : Civic.house(p).id());
        var friends = new CompoundTag(); var all = Bonds.all(p).getCompoundOrEmpty("who");
        for (String k : all.keySet()) { int l = Bonds.level(p, k); if (l > 0) friends.putInt(k, l); }
        c.put("friends", friends);
    }

    // ---- how the city votes ----

    /** What someone in the city worries about most: their house's cause, their trade's, or one of their own. */
    static String worry(String slot, String role) {
        String house = Cast.houseOf(slot);
        if (!house.isEmpty()) return house;
        return switch (role) {
            case "farmer", "baker", "innkeeper", "greengrocer", "butcher" -> "hearth";
            case "healer", "apothecary", "florist" -> "mercy";
            case "smith", "armourer", "potter", "lampmaker" -> "anvil";
            case "merchant", "banker", "tailor", "jeweller", "fishmonger" -> "measure";
            case "archivist", "courtmage", "bookseller", "storyteller" -> "lantern";
            case "guard", "royalguard", "captain", "trainer" -> "bastion";
            case "sailor", "harbourmaster", "mapmaker" -> "horizon";
            default -> List.copyOf(CAUSES.keySet()).get(Math.floorMod(slot.hashCode() * 31 >> 3, CAUSES.size()));
        };
    }
    static boolean votes(Persona who) { return !who.village() && who.city().equals("veyr") && !NO_VOTE.contains(who.role()); }

    /** How much this person likes a candidate. The highest gets their vote. */
    static double likes(MinecraftServer s, String slot, String role, CompoundTag c) {
        var t = of(s); String id = c.getStringOr("id", ""), worry = worry(slot, role);
        if (slot.equals(id)) return 1000;   // they do vote for themselves
        double n = RandomSource.create(slot.hashCode() * 341873128712L ^ id.hashCode() * 132897987541L ^ t.getIntOr("count", 0) * 7919L + t.getIntOr("round", 1)).nextDouble() * 6;
        if (list(c, "causes").contains(worry)) n += 4;
        String house = c.getStringOr("house", ""); if (!house.isEmpty() && house.equals(Cast.houseOf(slot))) n += 2;
        n += c.getBooleanOr("npc", false) ? 4 : Math.min(4, c.getIntOr("merit", 0) / 150.);
        n += switch (c.getCompoundOrEmpty("friends").getIntOr(slot, 0)) { case 0 -> 0; case 1 -> 1; case 2 -> 3; default -> 5; };
        n += c.getCompoundOrEmpty("asked").getIntOr(slot, 0) + c.getCompoundOrEmpty("debate").getIntOr(worry, 0) * .5 + Math.clamp(c.getCompoundOrEmpty("approval").getIntOr(worry, 0), -4, 4) * .5;
        return n;
    }
    /** What a count says: votes per candidate, and of those how many are the players'. {@code open} are people who can't decide yet. */
    record Count(Map<String, Integer> votes, int players, int open) { int all() { return votes.values().stream().mapToInt(Integer::intValue).sum(); } }
    static Count count(MinecraftServer s, boolean players) {
        var out = new LinkedHashMap<String, Integer>(); var who = candidates(s); int open = 0, own = 0;
        for (var c : who) out.put(c.getStringOr("id", ""), 0);
        if (Citizen.town != null) for (var v : Citizen.town.voters()) {
            if (NO_VOTE.contains(v[1])) continue;
            String best = ""; double most = -1e9, next = -1e9;
            for (var c : who) { double n = likes(s, v[0], v[1], c); if (n > most) { next = most; most = n; best = c.getStringOr("id", ""); } else next = Math.max(next, n); }
            if (most - next < .75) open++;
            if (!best.isEmpty()) out.merge(best, 1, Integer::sum);
        }
        if (players) { var votes = of(s).getCompoundOrEmpty("votes"); for (String k : votes.keySet()) if (out.containsKey(votes.getStringOr(k, ""))) { out.merge(votes.getStringOr(k, ""), 1, Integer::sum); own++; } }
        return new Count(out, own, open);
    }
    static boolean vote(ServerPlayer p, String id) {
        var s = p.level().getServer();
        if (!voting(s) || !Civic.citizen(p) || candidate(s, id) == null) return false;
        sub(of(s), "votes").putString(p.getStringUUID(), id); dirty(s);
        return true;
    }
    static String voted(ServerPlayer p) { return of(p.level().getServer()).getCompoundOrEmpty("votes").getStringOr(p.getStringUUID(), ""); }
    /** Somebody in the city heard this candidate out. */
    static void asked(ServerPlayer p, String slot, int worth) { var c = candidate(p); if (c == null) return; sub(c, "asked").putInt(slot, worth); dirty(p.level().getServer()); }
    static void touched(ServerPlayer p) { dirty(p.level().getServer()); }
    static boolean heard(ServerPlayer p, String slot) { var c = candidate(p); return c != null && c.getCompoundOrEmpty("asked").contains(slot); }

    // ---- the count ----

    /** The time is up: counts, and crowns someone or sends the first two into a second ballot. */
    static void close(MinecraftServer s) {
        var t = of(s); if (!voting(s)) return;
        for (var p : s.getPlayerList().getPlayers()) { var c = candidate(p); if (c != null) record(p, c); }
        var count = count(s, true); int all = Math.max(1, count.all());
        var order = new ArrayList<>(candidates(s)); order.sort((a, b) -> count.votes.get(b.getStringOr("id", "")) - count.votes.get(a.getStringOr("id", "")));
        var told = new StringBuilder();
        for (var c : order) { int n = count.votes.get(c.getStringOr("id", "")); told.append(told.isEmpty() ? "" : ", ").append("**").append(c.getStringOr("name", "?")).append("** ").append(n).append(" (").append(Math.round(100f * n / all)).append("%)"); }
        if (order.isEmpty()) { t.remove("stage"); open(s); return; }   // both names of a second ballot started a new life: everybody votes afresh
        var first = order.getFirst(); int most = count.votes.get(first.getStringOr("id", ""));
        if (most * 2 <= all && order.size() > 1) {
            tell(s, "The votes of Veyr are counted: " + told + ". {-Nobody has more than half.}");
            var two = new ListTag(); two.add(order.get(0).copy()); two.add(order.get(1).copy()); t.put("who", two); t.put("votes", new CompoundTag());
            if (order.size() == 2) t.putInt("round", t.getIntOr("round", 1) + 1); stage(s, "runoff");   // a tie is settled by voting again, never by a coin
            tell(s, "**Second ballot:** " + two.getCompoundOrEmpty(0).getStringOr("name", "?") + " or " + two.getCompoundOrEmpty(1).getStringOr("name", "?") + ". {+Vote again} with **/crown**. It ends in **" + span(stageLeft(s)) + "**.");
            return;
        }
        for (var c : order) if (c != first) { var p = player(s, c.getStringOr("id", "")); if (p != null) p.sendSystemMessage(Emphasis.CHAT.of("You lost the election, but **" + count.votes.get(c.getStringOr("id", "")) + "** people wanted you. {+You keep everything}, and you can stand again next time.")); }
        crown(s, first.copy(), Math.round(100f * most / all));
        tell(s, "The votes of Veyr are counted: " + told + ".");
        tell(s, "The bells are ringing! {+" + named(s) + "} rules Veyr now. Every **citizen** gets: " + gives(s) + ".");
    }
    static String gives(MinecraftServer s) { return String.join(". ", promises(s).stream().map(id -> Houses.ALL.get(id).gives(0)).toList()); }
    private static ServerPlayer player(MinecraftServer s, String id) { try { return s.getPlayerList().getPlayer(UUID.fromString(id)); } catch (IllegalArgumentException e) { return null; } }

    private static void crown(MinecraftServer s, CompoundTag c, int share) {
        var t = of(s); String id = c.getStringOr("id", ""), was = t.getStringOr("ruler", "");
        boolean again = was.equals(id);
        t.putString("ruler", id); t.putString("name", id.equals("rhen") ? "Rhen" : c.getStringOr("name", "?")); if (!again) t.putString("style", id.equals("rhen") ? "Queen" : id.equals(Cast.MONARCH) ? "King" : "Ruler");
        t.putString("causes", c.getStringOr("causes", "")); begin(s, t);
        var past = t.getListOrEmpty("past"); past.add(0, net.minecraft.nbt.StringTag.valueOf(t.getStringOr("name", "?") + ", " + share + "%")); while (past.size() > 8) past.remove(past.size() - 1); t.put("past", past);
        dirty(s); changed(s, was); greet(player(s, id));
    }
    private static void begin(MinecraftServer s, CompoundTag t) {
        for (String k : new String[] {"fresh", "stage", "who", "votes", "approval", "petition"}) t.remove(k);
        t.putLong("since", s.overworld().getGameTime()); t.putLong("sinceMs", System.currentTimeMillis()); t.putInt("changes", t.getIntOr("changes", 0) + 1);
    }
    private static void changed(MinecraftServer s, String was) {
        for (String id : new String[] {was, ruler(s)}) if (player(s, id) instanceof ServerPlayer p) p.refreshTabListName();
        PacketDistributor.sendToAllPlayers(new CrownSync.Head(ruler(s)));
    }
    /** The ruler hears of it when they are here: a feast for the eyes, and once in a life a satchel. */
    private static void greet(ServerPlayer p) {
        if (p == null || !rules(p)) return;
        var t = of(p.level().getServer()); if (t.getIntOr("greeted", 0) == t.getIntOr("changes", 0)) return;
        t.putInt("greeted", t.getIntOr("changes", 0)); dirty(p.level().getServer());
        eternia.fun.Fun.cheer(p, "YOU RULE VEYR!", "**Oswin Vale** has the crown, and a petition for you every day.", 0xffd35a);
        eternia.fun.Fun.confetti(p.level(), p.position().add(0, 2, 0), 60);
        var mine = Civic.of(p);
        if (!mine.getBooleanOr("crowned", false)) { Civic.mark(p, "crowned"); Rewards.give(p, Rewards.satchel(Rewards.Tier.EPIC)); }
        p.sendSystemMessage(Emphasis.CHAT.of("{+The city chose you!} Talk to **Oswin Vale** in the palace: decide a **petition** every day, call a **feast**, and tell him what to call you. {-The crown gives no strength in a fight.}"));
    }

    /** Nobody rules: the seal goes to Oswin, and the city votes. */
    static void vacate(MinecraftServer s, String why) {
        var t = of(s); String was = t.getStringOr("ruler", ""); t.putString("ruler", ""); t.putString("name", ""); t.putString("style", "Ruler"); t.putString("causes", "");
        boolean running = voting(s); t.putInt("changes", t.getIntOr("changes", 0) + 1); t.remove("approval"); dirty(s); changed(s, was);
        tell(s, why + " **Oswin Vale** keeps the seal until the vote.");
        if (!running) open(s);
    }
    /** A character is gone for good: off the list, out of the ballot box, and off the throne. */
    static void gone(ServerPlayer p) {
        var s = p.level().getServer(); var t = of(s); String id = p.getStringUUID();
        if (voting(s)) {
            t.getCompoundOrEmpty("votes").remove(id);
            var left = new ListTag(); for (var c : candidates(s)) if (!c.getStringOr("id", "").equals(id)) left.add(c); t.put("who", left); dirty(s);
        }
        if (rules(p)) vacate(s, "**" + Talk.you(p) + "** has left the throne of Veyr for a new life.");
    }

    // ---- ruling ----

    static long day(MinecraftServer s) { return s.overworld().getGameTime() / 24000 + 1; }
    static boolean petitioned(MinecraftServer s) { return of(s).getLongOr("petition", 0) == day(s); }
    static Question petition(MinecraftServer s) { return PETITIONS.get((int) Math.floorMod(day(s) * 5 + of(s).getIntOr("changes", 0) * 3L, (long) PETITIONS.size())); }
    /** The ruler has decided: some like it, some don't, and all of them remember it at the next election. */
    static String decide(ServerPlayer p, int answer) {
        var s = p.level().getServer(); var q = petition(s);
        if (!rules(p) || petitioned(s) || answer < 0 || answer >= q.answers().size()) return null;
        var a = q.answers().get(answer); var t = of(s); var liked = sub(t, "approval");
        liked.putInt(a.plus(), Math.min(4, liked.getIntOr(a.plus(), 0) + 2)); liked.putInt(a.minus(), Math.max(-4, liked.getIntOr(a.minus(), 0) - 1));
        t.putLong("petition", day(s)); dirty(s);
        Money.reward(p, PETITION_COINS); Civic.serve(p, PETITION_MERIT);
        return a.said() + " {+" + CAUSES.get(a.plus()).name() + ": pleased.} {-" + CAUSES.get(a.minus()).name() + ": not so much.} {+You got " + Money.format(PETITION_COINS) + " and " + PETITION_MERIT + " Merit.}";
    }
    static long feastLeft(MinecraftServer s) { var t = of(s); return t.contains("feastMs") ? left(s, t.getLongOr("feast", 0), t.getLongOr("feastMs", 0), FEAST_DAYS, FEAST_HOURS, "") : 0; }
    static boolean feast(ServerPlayer p) {
        var s = p.level().getServer(); if (!rules(p) || feastLeft(s) > 0) return false;
        var t = of(s); t.putLong("feast", s.overworld().getGameTime()); t.putLong("feastMs", System.currentTimeMillis()); dirty(s);
        tell(s, "**" + named(s) + "** calls a feast in Veyr! {+Everyone eats their fill}, and every **citizen** gets a **satchel**.");
        for (var q : s.getPlayerList().getPlayers()) {
            q.getFoodData().eat(20, 1); eternia.fun.Fun.confetti(q.level(), q.position().add(0, 2, 0), 40);
            if (Civic.citizen(q)) Rewards.give(q, Rewards.satchel(Rewards.Tier.COMMON));
        }
        return true;
    }
    static void style(ServerPlayer p, String style) { if (!rules(p) || !STYLES.contains(style)) return; of(p.level().getServer()).putString("style", style); dirty(p.level().getServer()); p.refreshTabListName(); }

    // ---- what people say about it ----

    static List<String> news(MinecraftServer s) {
        var out = new ArrayList<String>();
        if (voting(s)) {
            var c = count(s, false); var best = c.votes().entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
            out.add("**We're voting!** My sister and my brother-in-law aren't speaking. It's lovely and quiet.");
            if (best != null) out.add("They say **" + candidate(s, best.getKey()).getStringOr("name", "?") + "** is ahead. {-They said that last time, too.}");
            out.add("**Citizens can vote.** Vera has the box, in the palace. One each, dragons too.");
        } else if (ruler(s).isEmpty()) out.add("**Nobody rules Veyr** just now. Honestly? The bread still came.");
        else if (!rules(Cast.MONARCH)) {
            out.add("**" + named(s) + "** rules Veyr now. I voted. I won't say for whom.");
            out.add("Have you seen Ilyan since the vote? He's back at **House Lantern**. He looks so rested.");
            out.add("**" + named(s) + "** promised us " + String.join(" and ", promises(s).stream().map(id -> CAUSES.get(id).name().toLowerCase(java.util.Locale.ROOT)).toList()) + ". We'll see. {+So far, so good.}");
        }
        return out;
    }
    /** For the player's own page: what the crown asks of them now, or "". */
    static String next(ServerPlayer p) {
        var s = p.level().getServer();
        if (!eternia.city.Capital.modern(s.overworld()) || !Civic.citizen(p)) return "";
        if (rules(p) && !voting(s) && !petitioned(s)) return "**A petition waits for you.** Talk to **Oswin Vale** in the palace. ";
        if (!voting(s)) return "";
        if (candidate(p) != null) return "**You're standing for election!** Ask people in Veyr for their vote. ";
        return voted(p).isEmpty() ? "**Veyr is voting!** Type **/crown** and choose. " : "";
    }

    // ---- wiring ----

    static void register() {
        var game = NeoForge.EVENT_BUS;
        game.addListener((ServerTickEvent.Post e) -> { if (e.getServer().getTickCount() % 100 == 0) tick(e.getServer()); });
        game.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || p.connection == null) return;
            var s = p.level().getServer(); PacketDistributor.sendToPlayer(p, new CrownSync.Head(ruler(s)));
            greet(p);
            if (voting(s) && Civic.citizen(p) && voted(p).isEmpty()) p.sendSystemMessage(Emphasis.CHAT.of("**Veyr is voting!** Type **/crown** to choose. It ends in **" + span(stageLeft(s)) + "**."));
        });
        game.addListener(Crown::commands);
        TestMenu.add("Me", "Ready to stand for election", "Citizen with 300 Merit. Then talk to Vera, or use the next button.", "people admin crown ready");
        TestMenu.add("Me", "Stand for election", "You promise Bread first and Safe roads.", "people admin crown stand");
        TestMenu.add("Me", "Count the votes now", "Ends this ballot. Nobody over half means a second one.", "people admin crown count");
        TestMenu.add("Me", "Rule Veyr", "Without any election.", "people admin crown wear");
        TestMenu.add("Me", "King Ilyan again", "As at the start of the story.", "people admin crown reset", TestMenu.CONFIRM);
    }
    private static void tick(MinecraftServer s) {
        if (!eternia.city.Capital.modern(s.overworld())) return;
        if (voting(s)) {
            for (var p : s.getPlayerList().getPlayers()) { var c = candidate(p); if (c != null) { record(p, c); dirty(s); } }
            if (stageLeft(s) <= 0) close(s);
        } else if (!RIVALS.containsKey(ruler(s)) && termLeft(s) <= 0) {   // no player's reign goes on by itself
            open(s);
            var p = player(s, ruler(s)); if (p != null) p.sendSystemMessage(Emphasis.CHAT.of("**Your term is over.** To go on ruling, talk to **Vera Fairweather** in the palace and stand again."));
        }
    }
    static void reset(MinecraftServer s) { String was = ruler(s); int n = changes(); data(s).all.remove(Civic.CITY); of(s).putInt("changes", n + 1); dirty(s); changed(s, was); }
    /** For operators and tests: the crown without a vote. */
    static void wear(ServerPlayer p) { var c = new CompoundTag(); c.putString("id", p.getStringUUID()); c.putString("name", Talk.you(p)); c.putString("causes", "hearth,horizon"); crown(p.level().getServer(), c, 100); }

    private static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("crown").executes(c -> { CrownSync.send(c.getSource().getPlayerOrException(), true); return 1; }));
        var hours = com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 24 * 365);
        e.getDispatcher().register(Commands.literal("people").then(Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.literal("crown")
            .then(Commands.literal("ready").executes(c -> { Civic.serve(c.getSource().getPlayerOrException(), STAND); return 1; }))
            .then(Commands.literal("stand").executes(c -> { var p = c.getSource().getPlayerOrException(); if (!worthy(p)) Civic.serve(p, STAND); if (!voting(p.level().getServer())) of(p.level().getServer()).putInt("fresh", 1); String no = refusal(p); if (no != null) { p.sendSystemMessage(Emphasis.CHAT.of(no)); return 0; } stand(p, "hearth", "horizon"); return 1; }))
            .then(Commands.literal("open").executes(c -> { open(c.getSource().getServer()); return 1; }))
            .then(Commands.literal("count").executes(c -> { if (!voting(c.getSource().getServer())) { c.getSource().sendFailure(Component.literal("There is no election.")); return 0; } close(c.getSource().getServer()); return 1; }))
            .then(Commands.literal("wear").executes(c -> { var p = c.getSource().getPlayerOrException(); Civic.serve(p, 0); wear(p); return 1; }))
            .then(Commands.literal("reset").executes(c -> { reset(c.getSource().getServer()); return 1; }))
            .then(Commands.literal("hours").then(Commands.argument("vote", hours).then(Commands.argument("runoff", hours).then(Commands.argument("term", hours).executes(c -> {
                var t = of(c.getSource().getServer()); for (String k : new String[] {"vote", "runoff", "term"}) t.putInt(k + "Hours", com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, k));
                dirty(c.getSource().getServer()); c.getSource().sendSuccess(() -> Component.literal("Real hours for the vote, the second ballot and the term. 0 means the usual time."), true); return 1;
            }))))))));
    }
}
