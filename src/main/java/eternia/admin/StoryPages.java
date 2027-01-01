package eternia.admin;

import eternia.admin.PanelNet.Row;
import eternia.economy.Money;
import eternia.folk.Look;
import eternia.folk.MadeFolk;
import eternia.maker.Made;
import eternia.maker.Pack;
import eternia.maker.Quests;
import eternia.maker.Things;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/**
 * The Stories tab: characters, quests, treasure hunts and special items, made with buttons and a box to write in. Every
 * button is "/admin make" and a few words, see {@link #run}. What was made is played by eternia.maker. Rules: docs/STORY_TOOLS.md.
 */
final class StoryPages {
    private StoryPages() {}
    static final List<String> PARTS = List.of("stories", "char", "look", "clothes", "quest", "giver", "hand", "step", "who", "foe", "item", "thing", "pack");
    /** How much fits: a name, a title, what a player reads, and one page of talk. */
    private static final int NAME = 30, TITLE = 40, GOAL = 160, TALK = 280, PAGES = 8, MOST = 999;
    private static final Object[][] SIZES = {{"Tiny", .5}, {"Small", .72}, {"Normal", 1.0}, {"Tall", 1.15}, {"Giant", 1.6}, {"Huge", 2.6}};

    record Page(String page, String title, String about, int figure) {}
    /** Where a click leads when it made something new or finished choosing. */
    private static final Map<UUID, String> NEXT = new HashMap<>();
    static String next(ServerPlayer p, String page) { String n = NEXT.remove(p.getUUID()); return n != null ? n : page; }
    static void clear() { NEXT.clear(); }

    // ---- small things ----

    private static MinecraftServer server(ServerPlayer p) { return p.level().getServer(); }
    private static String open(String page) { return "admin page " + page; }
    private static String make(String what) { return "admin make " + what; }
    private static void head(List<Row> rows, String name) { Panel.head(rows, name); }
    private static void row(List<Row> rows, String name, String end, String hint, String command, int flags) { Panel.row(rows, name, end, hint, command, flags); }
    private static void toggle(List<Row> rows, String name, boolean on, String hint, String command) { rows.add(new Row(name, on ? "ON" : "OFF", on ? PanelNet.GOOD : PanelNet.BAD, hint, make(command), 0)); }
    /** A text that can be written in the panel. */
    private static void write(List<Row> rows, String name, String now, String hint, String command, int most) { rows.add(new Row(now.isEmpty() ? name + "..." : name + ": " + now, "", PanelNet.PLAIN, hint, make(command), PanelNet.WRITE, now, most)); }
    private static String n(int n, String one, String many) { return n + " " + (n == 1 ? one : many); }
    private static String item(ItemStack s) { return s.isEmpty() ? "nothing" : (s.getCount() > 1 ? s.getCount() + " " : "") + s.getHoverName().getString(); }
    private static String who(Made made, String id) { var t = made.person(id); return t == null ? "" : t.getStringOr("name", "?"); }
    private static String place(CompoundTag t) { return (int) Math.floor(t.getDoubleOr("x", 0)) + ", " + (int) Math.floor(t.getDoubleOr("y", 0)) + ", " + (int) Math.floor(t.getDoubleOr("z", 0)); }
    private static String rest(String[] w, int from) { return from >= w.length ? "" : String.join(" ", java.util.Arrays.copyOfRange(w, from, w.length)); }
    private static int number(String s, int low, int high, int otherwise) { try { return (int) Math.clamp(Long.parseLong(s.strip()), low, high); } catch (NumberFormatException e) { return otherwise; } }
    private static String suit(int i) { String s = Look.SUITS[i].replaceAll("(?<=.)(guard|gown|coat|watch|wool|keeper)$", " $1"); return Character.toUpperCase(s.charAt(0)) + s.substring(1); }
    private static int size(CompoundTag t) { double s = t.getDoubleOr("size", 1); int best = 2; for (int i = 0; i < SIZES.length; i++) if (Math.abs((double) SIZES[i][1] - s) < .01) best = i; return best; }
    private static CompoundTag step(Made made, String quest, String id) { var q = made.quest(quest); if (q == null) return null; var all = Made.steps(q); int i = Made.find(all, number(id, 0, Integer.MAX_VALUE, -1)); return i < 0 ? null : all.get(i); }

    // ---- pages ----

    static Page page(ServerPlayer p, String part, String rest, List<Row> rows) {
        var s = server(p); var made = Made.of(s); var w = rest.split("/"); String id = w[0]; String here = part + (rest.isEmpty() ? "" : "/" + rest);
        switch (part) {
            case "char", "look", "clothes" -> { var t = made.person(id); if (t != null) return new Page(here, t.getStringOr("name", "?"), part.equals("char") ? character(made, s, id, t, rows) : part.equals("look") ? look(id, t, rows) : clothes(id, t, rows), MadeFolk.body(s, id) instanceof eternia.folk.Citizen c ? c.getId() : -1); }
            case "quest" -> { var q = made.quest(id); if (q != null) return new Page(here, q.getStringOr("title", "?"), quest(p, made, id, q, rows), -1); }
            case "giver" -> { var q = made.quest(id); if (q != null) { row(rows, "Nobody", "", "Players only get it from you: an invitation, or one by one.", make("quest " + id + " giver none"), 0); people(made, rows, "quest " + id + " giver "); return new Page(here, "Who gives it?", "A gold **!** stands over them for every player who can begin.", -1); } }
            case "hand" -> { var q = made.quest(id); if (q != null) return new Page(here, q.getStringOr("title", "?"), players(p, made, id, q, rows), -1); }
            case "step" -> { var t = w.length > 1 ? step(made, id, w[1]) : null; if (t != null) return new Page(here, "Step " + (Made.find(Made.steps(made.quest(id)), t.getIntOr("id", 0)) + 1) + ": " + kind(t.getStringOr("kind", "")), step(made, s, id, t, rows), -1); }
            case "who" -> { if (w.length > 1 && step(made, id, w[1]) != null) { row(rows, "Back", "", "", open("step/" + rest), 0); people(made, rows, "step " + id + " " + w[1] + " who "); return new Page(here, "Who is it?", "Characters are made on the **Stories** page.", -1); } }
            case "foe" -> { if (w.length > 1 && step(made, id, w[1]) != null) { foes(rows, "step " + id + " " + w[1] + " foe "); return new Page(here, "Which creature?", "Eternia's own come first. Scroll for more.", -1); } }
            case "item" -> { if (w.length > 1) { items(p, made, rest, rows); return new Page(here, "Which item?", "**Hold** anything in your hand, or take a special item.", -1); } }
            case "thing" -> { var t = made.thing(id); if (t != null) return new Page(here, t.getStringOr("name", "?"), thing(s, id, t, rows), -1); }
            case "pack" -> { return new Page(here, "Ready-made hunts and items", pack(made, rows), -1); }
            default -> { }
        }
        rows.clear();
        return new Page("stories", "Stories and treasure hunts", stories(made, s, rows), -1);
    }

    private static String stories(Made made, MinecraftServer s, List<Row> rows) {
        head(rows, "Make something new");
        row(rows, "A character, where I stand", "", "They look where you look. You write their name and what they say.", make("char new"), 0);
        row(rows, "A quest", "", "Talk, bring, fight, go and find, in any order, with a reward.", make("quest new"), 0);
        row(rows, "A treasure hunt, hidden where I stand", "", "Only a riddle leads here. **The first one to find it wins.**", make("quest hunt"), 0);
        row(rows, "A special item, from what I hold", "", "Give it a name, a story and powers of its own.", make("thing new"), 0);
        row(rows, "Something ready-made...", Pack.HUNTS.size() + " hunts, " + Pack.THINGS.size() + " items", "Use them as they are, or change every word.", open("pack"), 0);
        var people = made.ids(Made.PEOPLE); var quests = made.ids(Made.QUESTS); var things = made.ids(Made.THINGS);
        if (!quests.isEmpty()) head(rows, "Quests");
        for (String q : quests) {
            var t = made.quest(q); String missing = made.missing(t); boolean on = t.getBooleanOr("open", false);
            rows.add(new Row(t.getStringOr("title", "?"), missing != null ? "NOT READY" : Quests.over(t) ? "OVER" : on ? "OPEN" : "CLOSED", missing != null || !on ? PanelNet.BAD : Quests.over(t) ? PanelNet.PLAIN : PanelNet.GOOD, missing != null ? missing : "Finished by " + n(t.getCompoundOrEmpty("done").size(), "player", "players") + ".", open("quest/" + q), 0));
        }
        if (!people.isEmpty()) head(rows, "Characters");
        for (String c : people) { var t = made.person(c); row(rows, t.getStringOr("name", "?"), place(t), t.getStringOr("title", "").isEmpty() ? "Click to change them." : t.getStringOr("title", ""), open("char/" + c), 0); }
        if (!things.isEmpty()) head(rows, "Special items");
        for (String i : things) row(rows, made.thing(i).getStringOr("name", "?"), "", "Click to change it or hand it out.", open("thing/" + i), 0);
        return "Everything here is **yours to write**, and nobody sees a quest before you open it.";
    }

    private static String pack(Made made, List<Row> rows) {
        row(rows, "Back to all stories", "", "", open("stories"), 0);
        head(rows, "Put it where I stand");
        for (var h : Pack.HUNTS) if (!h.veyr()) row(rows, h.title(), "", h.hint(), make("pack hunt " + h.id()), 0);
        head(rows, "Put it in the city of Veyr");
        for (var h : Pack.HUNTS) if (h.veyr()) row(rows, h.title(), Pack.find(made, Made.QUESTS, h.id()).isEmpty() ? "" : "is there", h.hint(), make("pack hunt " + h.id()), 0);
        head(rows, "Special items");
        for (var t : Pack.THINGS.entrySet()) row(rows, t.getValue().getStringOr("name", "?"), Pack.find(made, Made.THINGS, t.getKey()).isEmpty() ? "" : "you have it", t.getValue().getStringOr("lore", ""), make("pack thing " + t.getKey()), 0);
        return "One click adds it, **closed**. {+Nothing starts before you open it or invite players.}";
    }

    private static String character(Made made, MinecraftServer s, String id, CompoundTag t, List<Row> rows) {
        row(rows, "Back to all stories", "", "", open("stories"), 0);
        write(rows, "Name", t.getStringOr("name", ""), "What stands over their head.", "char " + id + " name", NAME);
        write(rows, "Title", t.getStringOr("title", ""), "Behind the name, such as **Keeper of the Well**. May stay empty.", "char " + id + " title", NAME);
        row(rows, "How they look", "", "Clothes, hair, size, and what they hold.", open("look/" + id), 0);
        head(rows, "What they say");
        write(rows, "Hello", t.getStringOr("hello", ""), "The first words when a player clicks them. {+{you}} is the player's name.", "char " + id + " hello", TALK);
        write(rows, "Calls out", t.getStringOr("call", ""), "In a bubble, to whoever walks by. May stay empty.", "char " + id + " call", 70);
        var topics = Made.tags(t, "topics");
        for (int i = 0; i < topics.size(); i++) {
            write(rows, "Question", topics.get(i).getStringOr("ask", ""), "What a player can ask. {-Empty: the question is gone.}", "char " + id + " ask " + i, TITLE);
            write(rows, "   Answer", topics.get(i).getStringOr("say", ""), "What they answer. Two stars make words **bold**, like ** this **.", "char " + id + " say " + i, TALK);
        }
        if (topics.size() < PAGES) write(rows, "Add a question", "", "Something a player can ask them about.", "char " + id + " ask " + topics.size(), TITLE);
        var gives = made.ids(Made.QUESTS).stream().filter(q -> made.quest(q).getStringOr("giver", "").equals(id)).toList();
        head(rows, "Their quests");
        for (String q : gives) row(rows, made.quest(q).getStringOr("title", "?"), "", "Click to change it.", open("quest/" + q), 0);
        row(rows, "A new quest from them", "", "", make("quest new " + id), 0);
        head(rows, "Where");
        row(rows, "Go to them", place(t), "**Players > Go back** returns you.", make("char " + id + " goto"), PanelNet.CLOSE);
        row(rows, "Stand here now", "", "Where you stand, looking where you look.", make("char " + id + " here"), 0);
        row(rows, "Send them away for good", "", "{-Quests that need them stop working.}", make("char " + id + " remove"), PanelNet.CONFIRM);
        return "**Nobody can hurt them**, and they stay where you put them.";
    }
    private static String look(String id, CompoundTag t, List<Row> rows) {
        var l = Look.of(t.getIntOr("look", 0)); String c = "char " + id + " ";
        row(rows, "Done", "", "", open("char/" + id), 0);
        row(rows, "Surprise me", "", "Somebody else entirely.", make(c + "roll"), 0);
        row(rows, "Clothes", suit(l.suit()), "", open("clothes/" + id), 0);
        row(rows, "Colour of the clothes", l.dye() + 1 + " of " + Look.DYES.length, "Click for the next one.", make(c + "part dye"), 0);
        row(rows, "Hair", Look.HAIR[l.hair()], "Click for the next one.", make(c + "part hair"), 0);
        row(rows, "Colour of the hair", l.colour() + 1 + " of " + Look.COLOURS.length, "Click for the next one.", make(c + "part colour"), 0);
        row(rows, "Beard", l.beard() == 0 ? "none" : Look.BEARDS[l.beard()], "Click for the next one.", make(c + "part beard"), 0);
        row(rows, "Skin", l.skin() + 1 + " of " + Look.SKINS.length, "Click for the next one.", make(c + "part skin"), 0);
        row(rows, "Eyes", l.eyes() + 1 + " of " + Look.EYES.length, "Click for the next one.", make(c + "part eyes"), 0);
        row(rows, "Pointed ears", l.ears() ? "yes" : "no", "", make(c + "part ears"), 0);
        row(rows, "Size", (String) SIZES[size(t)][0], "From **tiny** to **huge**. Click for the next one.", make(c + "size"), 0);
        row(rows, "In their hand", "", "What you hold, or a special item.", open("item/char/" + id + "/hand"), 0);
        return "Click until you like them.";
    }
    private static String clothes(String id, CompoundTag t, List<Row> rows) {
        int now = Look.of(t.getIntOr("look", 0)).suit();
        row(rows, "Done", "", "", open("look/" + id), 0);
        for (int i = 0; i < Look.SUITS.length; i++) rows.add(new Row(suit(i), i == now ? "ON" : "", PanelNet.GOOD, "", make("char " + id + " suit " + i), 0));
        return "You see them change at once.";
    }

    static String kind(String kind) { return switch (kind) { case "talk" -> "talk"; case "bring" -> "bring something"; case "fight" -> "fight"; case "go" -> "go to a place"; default -> "find something hidden"; }; }
    private static String quest(ServerPlayer p, Made made, String id, CompoundTag q, List<Row> rows) {
        var s = server(p); String c = "quest " + id + " ", missing = made.missing(q); boolean on = q.getBooleanOr("open", false);
        row(rows, "Back to all stories", "", "", open("stories"), 0);
        toggle(rows, "Players can do it", on, missing != null ? "{-" + missing + "}" : "Nobody can begin while it is off. Whoever is doing it goes on.", c + "open");
        write(rows, "Title", q.getStringOr("title", ""), "", c + "title", TITLE);
        write(rows, "What it is about", q.getStringOr("about", ""), "What the character says, or the invitation. For a treasure hunt: **the riddle**.", c + "about", TALK);
        row(rows, "Who gives it", who(made, q.getStringOr("giver", "")).isEmpty() ? "nobody" : who(made, q.getStringOr("giver", "")), "Players talk to them to begin.", open("giver/" + id), 0);
        head(rows, "Steps, one after another");
        var steps = Made.steps(q);
        for (int i = 0; i < steps.size(); i++) { String lacks = made.lacks(steps.get(i)); rows.add(new Row(i + 1 + ". " + made.goal(s, steps.get(i)).replaceAll("\\*\\*|\\{[+-]|}", ""), lacks == null ? "" : "needs " + lacks, PanelNet.BAD, "Click to change it.", open("step/" + id + "/" + steps.get(i).getIntOr("id", 0)), 0)); }
        row(rows, "Add: talk to a character", "", "", make("step new " + id + " talk"), 0);
        row(rows, "Add: bring something to a character", "", "", make("step new " + id + " bring"), 0);
        row(rows, "Add: a fight, here where I stand", "", "The creatures come when a player gets here.", make("step new " + id + " fight"), 0);
        row(rows, "Add: go to where I stand", "", "", make("step new " + id + " go"), 0);
        row(rows, "Add: something hidden where I stand", "", "Players look for the spot and hold sneak.", make("step new " + id + " search"), 0);
        head(rows, "Reward");
        write(rows, "Coins", q.getIntOr("coins", 0) == 0 ? "" : "" + q.getIntOr("coins", 0), "In copper: **10** is 1 silver, **100** is 1 gold." + (q.getIntOr("coins", 0) > 0 ? " Now " + Money.format(q.getIntOr("coins", 0)) + "." : ""), c + "coins", 7);
        write(rows, "Guild points", q.getIntOr("guild", 0) == 0 ? "" : "" + q.getIntOr("guild", 0), "An easy Guild quest gives 1, a very hard one 12.", c + "guild", 3);
        var reward = Made.tags(q, "reward");
        for (int i = 0; i < reward.size(); i++) row(rows, item(Made.read(s, reward.get(i))), "", "Click to take it out.", make(c + "drop " + i), PanelNet.CONFIRM);
        if (reward.size() < 9) row(rows, "Add an item", "", "What you hold, or a special item.", open("item/quest/" + id + "/reward"), 0);
        head(rows, "Rules");
        row(rows, "How often", switch (q.getIntOr("again", 0)) { case Made.DAILY -> "once a day"; case Made.ALWAYS -> "always again"; default -> "once per player"; }, "Click for the next one.", make(c + "again"), 0);
        int most = q.getIntOr("winners", 0);
        row(rows, "Who wins", most == 0 ? "everyone" : most == 1 ? "only the first" : "the first " + most, "When they have won, it is **over** for the others. Click for the next one.", make(c + "winners"), 0);
        head(rows, "Players");
        row(rows, "Try it myself", "", "Starts it over for you, even while it is closed. Doesn't count as a win while closed.", make(c + "try"), PanelNet.CLOSE);
        if (missing == null) row(rows, "Invite everyone now", "", "Opens it and sends all players a button to begin.", make(c + "invite"), PanelNet.CONFIRM);
        row(rows, "One player", "", "Start it for somebody, or help them past a step.", open("hand/" + id), 0);
        row(rows, "A new round", n(q.getCompoundOrEmpty("done").size(), "has", "have") + " finished", "Forgets who finished and who won. Everybody can do it again.", make(c + "round"), PanelNet.CONFIRM);
        row(rows, "Delete this quest", "", q.contains("cast") ? "{-Gone for good,} with the characters that came with it." : "{-Gone for good.}", make(c + "remove"), PanelNet.CONFIRM);
        int busy = 0; for (var o : Staff.online(s)) if (Quests.running(o).contains(id)) busy++;
        return (missing != null ? "{-Not ready:} " + missing : on ? "{+Open.}" : "Ready. **Switch it on** when you like it.") + "  •  **" + busy + "** doing it now.";
    }
    private static String players(ServerPlayer p, Made made, String id, CompoundTag q, List<Row> rows) {
        row(rows, "Back to the quest", "", "", open("quest/" + id), 0);
        for (var o : Staff.online(server(p))) {
            var step = Quests.step(o, id); String name = o.getScoreboardName();
            if (step == null) row(rows, "Start it for " + name, q.getCompoundOrEmpty("done").contains(o.getStringUUID()) ? "finished before" : "", "They begin at step 1, wherever they are.", make("quest " + id + " start " + name), 0);
            else row(rows, name + ": finish this step for them", "step " + (Made.find(Made.steps(q), step.getIntOr("id", 0)) + 1), made.goal(server(p), step), make("quest " + id + " skip " + name), PanelNet.CONFIRM);
        }
        return "Click a player.";
    }
    private static void people(Made made, List<Row> rows, String command) { for (String c : made.ids(Made.PEOPLE)) row(rows, made.person(c).getStringOr("name", "?"), place(made.person(c)), made.person(c).getStringOr("title", ""), make(command + c), 0); }
    private static void foes(List<Row> rows, String command) {
        String last = "";
        for (EntityType<?> t : Made.foes()) {
            String from = Made.key(t).startsWith("minecraft:") ? "Minecraft" : "Eternia";
            if (!from.equals(last)) { head(rows, from); last = from; }
            row(rows, Made.named(t), "", "", make(command + Made.key(t)), 0);
        }
    }

    private static String step(Made made, MinecraftServer s, String quest, CompoundTag t, List<Row> rows) {
        int id = t.getIntOr("id", 0); String c = "step " + quest + " " + id + " ", kind = t.getStringOr("kind", ""), lacks = made.lacks(t); boolean meet = kind.equals("talk") || kind.equals("bring");
        row(rows, "Back to the quest", "", "", open("quest/" + quest), 0);
        if (meet) row(rows, kind.equals("talk") ? "Talk to" : "Bring it to", who(made, t.getStringOr("who", "")).isEmpty() ? "choose somebody" : who(made, t.getStringOr("who", "")), "", open("who/" + quest + "/" + id), 0);
        if (kind.equals("bring")) row(rows, "What to bring", item(Made.read(s, t, "want")), "What you hold, or a special item.", open("item/step/" + quest + "/" + id + "/want"), 0);
        if (kind.equals("fight")) row(rows, "Creature", Made.foe(t.getStringOr("foe", "")) instanceof EntityType<?> f ? Made.named(f) : "choose one", "", open("foe/" + quest + "/" + id), 0);
        if (kind.equals("bring") || kind.equals("fight")) write(rows, "How many", "" + t.getIntOr("count", 1), "", c + "count", 3);
        write(rows, kind.equals("search") ? "The riddle" : "What the player reads", t.getStringOr("goal", ""), "Empty: " + made.goal(s, t), c + "goal", GOAL);
        if (meet) {
            var pages = Made.words(t, "say");
            head(rows, "What they say");
            for (int i = 0; i < pages.size(); i++) write(rows, "Page " + (i + 1), pages.get(i), "{+{you}} is the player's name. {-Empty: the page is gone.}", c + "say " + i, TALK);
            if (pages.size() < PAGES) write(rows, "Add a page", "", "The player clicks **Go on** between pages.", c + "say " + pages.size(), TALK);
            write(rows, "The player's answer", t.getStringOr("answer", ""), "On the button that finishes this step. Empty: " + (kind.equals("talk") ? "All right" : "Here you are"), c + "answer", TITLE);
            write(rows, "Their last words", t.getStringOr("after", ""), "After that answer. Empty: Thank you.", c + "after", TALK);
        } else {
            write(rows, "When it is done", t.getStringOr("after", ""), "What the player reads then. May stay empty.", c + "after", GOAL);
            head(rows, "Where");
            row(rows, "Move it to where I stand", Made.placed(t) ? place(t) : kind.equals("fight") ? "anywhere" : "no place", "", make(c + "here"), 0);
            if (Made.placed(t)) row(rows, "Go there", "", "**Players > Go back** returns you.", make(c + "goto"), PanelNet.CLOSE);
            if (kind.equals("fight") && Made.placed(t)) row(rows, "Count them anywhere instead", "", "No creatures are sent. Any they beat in the world count.", make(c + "anywhere"), 0);
        }
        if (Made.placed(t) || meet) toggle(rows, "Lights show the way", Quests.shown(t), "Off: the player has only your words.", c + "light");
        if (kind.equals("search")) toggle(rows, "Say warmer and colder", t.getBooleanOr("warm", true), "Within 40 blocks of the spot.", c + "warm");
        head(rows, "More");
        row(rows, "Gives the player", item(Made.read(s, t, "give")), "Right after this step: a key, a map, a clue.", open("item/step/" + quest + "/" + id + "/give"), 0);
        int at = Made.find(Made.steps(made.quest(quest)), id);
        if (at > 0) row(rows, "Move it up", "", "", make(c + "up"), 0);
        if (at + 1 < Made.steps(made.quest(quest)).size()) row(rows, "Move it down", "", "", make(c + "down"), 0);
        row(rows, "Take this step out", "", "", make(c + "remove"), PanelNet.CONFIRM);
        return lacks != null ? "{-It still needs " + lacks + ".}" : kind.equals("search") ? "The player finds the spot and **holds sneak** to dig it up. The land is not changed." : kind.equals("fight") && Made.placed(t) ? "The creatures come when a player is near. **Friends nearby** fight together." : "{+Ready.}";
    }

    private static void items(ServerPlayer p, Made made, String target, List<Row> rows) {
        var w = target.split("/"); String c = "item " + String.join(" ", w) + " "; var held = p.getMainHandItem();
        row(rows, "Back", "", "", open(back(w)), 0);
        if (!held.isEmpty()) row(rows, "What I hold: " + item(held), "", "", make(c + "held"), 0);
        if (!w[w.length - 1].equals("reward") && !w[w.length - 1].equals("want")) row(rows, "Nothing", "", "", make(c + "none"), 0);
        if (!made.ids(Made.THINGS).isEmpty()) head(rows, "Special items");
        for (String i : made.ids(Made.THINGS)) row(rows, made.thing(i).getStringOr("name", "?"), "", "Players get it as it is then, with all you change until that day.", make(c + i), 0);
    }
    private static String back(String[] w) { return w[0].equals("char") ? "look/" + w[1] : w[0].equals("quest") ? "quest/" + w[1] : "step/" + w[1] + "/" + w[2]; }

    private static String thing(MinecraftServer s, String id, CompoundTag t, List<Row> rows) {
        String c = "thing " + id + " "; var rarity = net.minecraft.world.item.Rarity.values()[Math.clamp(t.getIntOr("color", 2), 0, 3)];
        row(rows, "Back to all stories", "", "", open("stories"), 0);
        write(rows, "Name", t.getStringOr("name", ""), "", c + "name", TITLE);
        write(rows, "Story", t.getStringOr("lore", ""), "Small words under the name.", c + "lore", GOAL);
        row(rows, "Colour of the name", switch (rarity) { case COMMON -> "white"; case UNCOMMON -> "yellow"; case RARE -> "aqua"; default -> "pink"; }, "Click for the next one.", make(c + "color"), 0);
        toggle(rows, "It shines", t.getBooleanOr("shine", true), "Like something enchanted.", c + "shine");
        toggle(rows, "It never breaks", t.getBooleanOr("tough", false), "For tools, weapons and armour.", c + "tough");
        head(rows, "Powers, while it is held or worn");
        var powers = t.getCompoundOrEmpty("powers");
        for (var x : Things.Power.values()) { int n = powers.getIntOr(x.id(), 0); rows.add(new Row(x.title, n == 0 ? "no" : x.said(n), n == 0 ? PanelNet.PLAIN : PanelNet.GOOD, "Each click adds **" + x.said(x.step) + "**. After **" + x.said(x.most) + "** it starts again at nothing.", make(c + "power " + x.id()), 0)); }
        head(rows, "Hand it out");
        row(rows, "Give me one", "", "", make(c + "give me"), 0);
        row(rows, "Give everyone here one", n(Staff.online(s).size(), "player", "players"), "", make(c + "give all"), PanelNet.CONFIRM);
        row(rows, "Delete it", "", "Those that players have stay as they are. {-Quests can't give it any more.}", make(c + "remove"), PanelNet.CONFIRM);
        return "Quests can **give** it, **ask** for it, or have it as the **reward**. {-Changes only count for new ones.}";
    }

    // ---- what the buttons do ----

    /** Does what the words after "/admin make" say. Text that starts with "!" means it did not work. */
    static String run(ServerPlayer p, String line) {
        var w = line.split(" ", -1); var made = Made.of(server(p));
        String said = w.length < 2 ? null : switch (w[0]) {
            case "char" -> w[1].equals("new") ? newCharacter(p, made) : character(p, made, w);
            case "quest" -> w[1].equals("new") || w[1].equals("hunt") ? newQuest(p, made, w) : quest(p, made, w);
            case "step" -> w[1].equals("new") ? newStep(p, made, w) : step(p, made, w);
            case "item" -> item(p, made, w);
            case "thing" -> w[1].equals("new") ? newThing(p, made) : thing(p, made, w);
            case "pack" -> w.length == 3 ? pack(p, w) : null;
            default -> null;
        };
        made.setDirty();
        return said != null ? said : "!There is nothing like that: " + line + ". Use the buttons under Stories.";
    }
    private static String pack(ServerPlayer p, String[] w) {
        if (w[1].equals("thing") && Pack.THINGS.containsKey(w[2])) { go(p, "thing/" + Pack.thing(server(p), w[2])); return "It is yours to change or to hand out."; }
        var hunt = Pack.HUNTS.stream().filter(h -> w[1].equals("hunt") && h.id().equals(w[2])).findFirst(); if (hunt.isEmpty()) return null;
        String there = hunt.get().veyr() ? Pack.find(Made.of(server(p)), Made.QUESTS, w[2]) : "";
        String id = there.isEmpty() ? Pack.add(p, hunt.get()) : there; if (id.startsWith("!")) return id;
        go(p, "quest/" + id);
        return !there.isEmpty() ? "This one is in Veyr already." : hunt.get().giver().isEmpty() ? "It is there, and **closed**. Start it with **Invite everyone now**." : "It is there, and **closed**. Switch it on when you like it.";
    }
    private static void go(ServerPlayer p, String page) { NEXT.put(p.getUUID(), page); }
    private static String travel(ServerPlayer p, CompoundTag to) { var staff = Staff.of(server(p)); boolean was = staff.away(p); staff.leave(p); if (Snapshot.go(p, to)) return "**/admin back** returns you."; if (!was) staff.person(p.getStringUUID()).remove("back"); return "!That place is gone."; }
    private static void put(CompoundTag t, String key, String text, int most) { String s = Made.tidy(text, most); if (s.isEmpty()) t.remove(key); else t.putString(key, s); }

    private static String newCharacter(ServerPlayer p, Made made) {
        var t = new CompoundTag(); Made.place(t, p); t.putInt("look", MadeFolk.roll(p.getRandom())); t.putString("name", MadeFolk.name(p.getRandom()));
        String id = made.add(Made.PEOPLE, t); MadeFolk.spawn(server(p), id); go(p, "char/" + id);
        return "Meet **" + t.getStringOr("name", "") + "**. Now give them a name of your own, and words.";
    }
    private static String character(ServerPlayer p, Made made, String[] w) {
        var s = server(p); String id = w[1]; var t = made.person(id); if (t == null || w.length < 3) return null;
        String text = rest(w, 3);
        switch (w[2]) {
            case "name" -> { if (text.isBlank()) return "!They need a name."; put(t, "name", text, NAME); }
            case "title" -> put(t, "title", text, NAME);
            case "hello" -> put(t, "hello", text, TALK);
            case "call" -> put(t, "call", text, 70);
            case "ask", "say" -> {
                if (w.length < 4) return null;
                var topics = Made.list(t, "topics"); int i = number(w[3], 0, PAGES - 1, -1); String say = Made.tidy(rest(w, 4), w[2].equals("ask") ? TITLE : TALK); if (i < 0 || i > topics.size()) return null;
                if (i == topics.size()) { if (w[2].equals("say") || say.isEmpty()) return "!Write a question first."; topics.add(new CompoundTag()); }
                if (w[2].equals("ask") && say.isEmpty()) { topics.remove(i); return "That question is gone."; }
                ((CompoundTag) topics.get(i)).putString(w[2], say); return "Saved.";
            }
            case "roll" -> t.putInt("look", MadeFolk.roll(p.getRandom()));
            case "suit" -> t.putInt("look", with(Look.of(t.getIntOr("look", 0)), "suit", number(text, 0, Look.SUITS.length - 1, 0)));
            case "part" -> t.putInt("look", with(Look.of(t.getIntOr("look", 0)), text, -1));
            case "size" -> t.putDouble("size", (double) SIZES[(size(t) + 1) % SIZES.length][1]);
            case "here" -> { Made.place(t, p); MadeFolk.spawn(s, id); return "**" + t.getStringOr("name", "?") + "** stands here now."; }
            case "goto" -> { return travel(p, t); }
            case "remove" -> { var body = MadeFolk.body(s, id); made.remove(Made.PEOPLE, id); if (body != null) body.discard(); go(p, "stories"); return "**" + t.getStringOr("name", "?") + "** is gone."; }
            default -> { return null; }
        }
        MadeFolk.changed(s, id); return "Saved.";
    }
    /** The same look with the next of one part, or {@code to} if that is not below zero. */
    private static int with(Look l, String part, int to) {
        int skin = l.skin(), hair = l.hair(), colour = l.colour(), eyes = l.eyes(), beard = l.beard(), suit = l.suit(), dye = l.dye(); boolean ears = l.ears();
        switch (part) {
            case "skin" -> skin = (skin + 1) % Look.SKINS.length; case "hair" -> hair = (hair + 1) % Look.HAIR.length; case "colour" -> colour = (colour + 1) % Look.COLOURS.length;
            case "eyes" -> eyes = (eyes + 1) % Look.EYES.length; case "beard" -> beard = (beard + 1) % Look.BEARDS.length; case "dye" -> dye = (dye + 1) % Look.DYES.length; case "ears" -> ears = !ears;
            case "suit" -> suit = Math.max(0, to); default -> { }
        }
        return new Look(skin, hair, colour, eyes, beard, suit, dye, ears, l.badge()).pack();
    }

    private static String newQuest(ServerPlayer p, Made made, String[] w) {
        var q = new CompoundTag(); boolean hunt = w[1].equals("hunt"); q.putString("title", hunt ? "Treasure hunt" : "New quest");
        if (hunt) { q.putInt("winners", 1); var t = step(made, p, "search"); Made.list(q, "steps").add(t); }
        if (!hunt && w.length > 2 && made.person(w[2]) != null) q.putString("giver", w[2]);
        go(p, "quest/" + made.add(Made.QUESTS, q));
        return hunt ? "Hidden **here**. Write a riddle, choose the treasure, then **invite everyone**." : "Write a title, then add steps.";
    }
    private static String quest(ServerPlayer p, Made made, String[] w) {
        var s = server(p); String id = w[1]; var q = made.quest(id); if (q == null || w.length < 3) return null;
        String text = rest(w, 3), missing = made.missing(q);
        switch (w[2]) {
            case "title" -> { if (text.isBlank()) return "!It needs a title."; put(q, "title", text, TITLE); return "Saved."; }
            case "about" -> { put(q, "about", text, TALK); return "Saved."; }
            case "giver" -> { if (made.person(text) != null) q.putString("giver", text); else q.remove("giver"); go(p, "quest/" + id); return "Saved."; }
            case "open" -> {
                boolean on = !q.getBooleanOr("open", false); if (on && missing != null) return "!" + missing;
                q.putBoolean("open", on); if (!on) q.remove("invited");
                return !on ? "Closed. Nobody new can begin." : "{+Open.}" + (q.getStringOr("giver", "").isEmpty() ? " Nobody gives it yet: **invite everyone**, or choose a character." : " Players find it at **" + who(made, q.getStringOr("giver", "")) + "**.");
            }
            case "coins" -> { int n = text.isBlank() ? 0 : number(text, 0, 1_000_000, -1); if (n < 0) return "!Only a number, such as 250."; q.putInt("coins", n); return n == 0 ? "No coins." : "**" + Money.format(n) + "**."; }
            case "guild" -> { int n = text.isBlank() ? 0 : number(text, 0, 100, -1); if (n < 0) return "!Only a number, such as 4."; q.putInt("guild", n); return "Saved."; }
            case "drop" -> { var all = Made.list(q, "reward"); int i = number(text, 0, 99, -1); if (i < 0 || i >= all.size()) return null; all.remove(i); return "Taken out."; }
            case "again" -> { q.putInt("again", (q.getIntOr("again", 0) + 1) % 3); return "Saved."; }
            case "winners" -> { int n = q.getIntOr("winners", 0); q.putInt("winners", n == 0 ? 1 : n == 1 ? 3 : n == 3 ? 10 : 0); return "Saved."; }
            case "try" -> { if (missing != null) return "!" + missing; Quests.drop(p, id); Quests.start(p, id); return "Have fun! **/quest** shows the way again."; }
            case "invite" -> { if (missing != null) return "!" + missing; if (Quests.over(q)) return "!It is over. Start **a new round** first."; q.putBoolean("open", true); q.putBoolean("invited", true); Quests.invite(s, id); return "**Everyone is invited.**"; }
            case "start", "skip" -> {
                var o = s.getPlayerList().getPlayerByName(text); if (o == null) return "!" + text + " is not here now."; if (missing != null) return "!" + missing;
                var at = Quests.step(o, id); if (w[2].equals("start") && at == null) Quests.start(o, id); else if (at != null) Quests.finish(o, id, at.getIntOr("id", 0));
                return "Done for **" + text + "**.";
            }
            case "round" -> { q.remove("done"); q.remove("won"); return "Everybody can do it again."; }
            case "remove" -> { made.remove(Made.QUESTS, id); Pack.away(s, q); go(p, "stories"); return "**" + q.getStringOr("title", "?") + "** is gone."; }
            default -> { return null; }
        }
    }

    private static CompoundTag step(Made made, ServerPlayer p, String kind) {
        var t = new CompoundTag(); t.putInt("id", made.number()); t.putString("kind", kind); if (!kind.equals("talk") && !kind.equals("bring")) Made.place(t, p); if (kind.equals("fight")) t.putInt("count", 5); return t;
    }
    private static String newStep(ServerPlayer p, Made made, String[] w) {
        if (w.length < 4 || made.quest(w[2]) == null || !Made.KINDS.contains(w[3])) return null;
        var q = made.quest(w[2]); var all = Made.list(q, "steps"); if (all.size() >= 30) return "!30 steps are the most.";
        var t = step(made, p, w[3]);
        // Most quests stay with whoever gave them.
        if (w[3].equals("talk") || w[3].equals("bring")) { String who = q.getStringOr("giver", ""); if (made.person(who) != null) t.putString("who", who); }
        all.add(t); go(p, "step/" + w[2] + "/" + t.getIntOr("id", 0)); return "Step " + all.size() + " is there.";
    }
    private static String step(ServerPlayer p, Made made, String[] w) {
        if (w.length < 4) return null;
        var t = step(made, w[1], w[2]); if (t == null) return null;
        var all = Made.list(made.quest(w[1]), "steps"); int at = all.indexOf(t); String text = rest(w, 4);
        switch (w[3]) {
            case "goal" -> put(t, "goal", text, GOAL);
            case "answer" -> put(t, "answer", text, TITLE);
            case "after" -> put(t, "after", text, TALK);
            case "say" -> {
                if (w.length < 5) return null;
                var pages = Made.list(t, "say"); int i = number(w[4], 0, PAGES - 1, -1); String say = Made.tidy(rest(w, 5), TALK); if (i < 0 || i > pages.size()) return null;
                if (say.isEmpty()) { if (i < pages.size()) pages.remove(i); } else if (i == pages.size()) pages.add(StringTag.valueOf(say)); else pages.set(i, StringTag.valueOf(say));
            }
            case "who" -> { if (made.person(text) == null) return null; t.putString("who", text); go(p, "step/" + w[1] + "/" + w[2]); }
            case "foe" -> { if (Made.foe(text) == null) return null; t.putString("foe", text); go(p, "step/" + w[1] + "/" + w[2]); }
            case "count" -> { int n = number(text, 1, MOST, -1); if (n < 1) return "!Only a number, such as 5."; t.putInt("count", n); }
            case "here" -> { Made.place(t, p); return "It is **here** now."; }
            case "goto" -> { return Made.placed(t) ? travel(p, t) : "!It has no place."; }
            case "anywhere" -> { for (String k : List.of("dim", "x", "y", "z", "yaw")) t.remove(k); }
            case "light" -> t.putBoolean("light", !Quests.shown(t));
            case "warm" -> t.putBoolean("warm", !t.getBooleanOr("warm", true));
            case "up", "down" -> { int to = at + (w[3].equals("up") ? -1 : 1); if (to < 0 || to >= all.size()) return "!It can't go further."; var moved = all.remove(at); all.add(to, moved); }
            case "remove" -> { all.remove(at); go(p, "quest/" + w[1]); return "Taken out."; }
            default -> { return null; }
        }
        return "Saved.";
    }

    /** Puts what is held, nothing, or a special item somewhere: "item step 3 7 give held". */
    private static String item(ServerPlayer p, Made made, String[] w) {
        if (w.length < 5) return null;
        var s = server(p); String what = w[w.length - 1]; boolean toStep = w[1].equals("step"); if (toStep && w.length < 6) return null;
        CompoundTag in = toStep ? step(made, w[2], w[3]) : w[1].equals("char") ? made.person(w[2]) : made.quest(w[2]); String key = w[w.length - 2]; if (in == null || !List.of("hand", "give", "want", "reward").contains(key)) return null;
        CompoundTag t = null; var held = p.getMainHandItem();
        if (what.equals("held")) { if (held.isEmpty()) return "!Your hand is empty."; if (Things.id(held).isEmpty() || made.thing(Things.id(held)) == null) t = Made.write(s, held.copy()); else { t = new CompoundTag(); t.putString("thing", Things.id(held)); t.putInt("count", held.getCount()); } }
        else if (made.thing(what) != null) { t = new CompoundTag(); t.putString("thing", what); t.putInt("count", 1); }
        else if (!what.equals("none")) return null;
        if (key.equals("reward")) { if (t != null) Made.list(in, "reward").add(t); } else if (t == null) in.remove(key); else in.put(key, t);
        // How many they bring is a number of its own; so many as were held is a good guess.
        if (key.equals("want") && t != null) in.putInt("count", what.equals("held") ? held.getCount() : 1);
        if (key.equals("hand")) MadeFolk.changed(s, w[2]);
        go(p, back(java.util.Arrays.copyOfRange(w, 1, w.length - 1))); return "Saved.";
    }

    private static String newThing(ServerPlayer p, Made made) {
        if (p.getMainHandItem().isEmpty()) return "!**Hold something** first: any sword, hat, stone or flower.";
        String id = Things.keep(server(p), p.getMainHandItem()); go(p, "thing/" + id); return "Give it a name and a story. What you hold stays as it is.";
    }
    private static String thing(ServerPlayer p, Made made, String[] w) {
        var s = server(p); String id = w[1]; var t = made.thing(id); if (t == null || w.length < 3) return null; String text = rest(w, 3);
        switch (w[2]) {
            case "name" -> { if (text.isBlank()) return "!It needs a name."; put(t, "name", text, TITLE); }
            case "lore" -> put(t, "lore", text, GOAL);
            case "color" -> t.putInt("color", (t.getIntOr("color", 2) + 1) % 4);
            case "shine" -> t.putBoolean("shine", !t.getBooleanOr("shine", true));
            case "tough" -> t.putBoolean("tough", !t.getBooleanOr("tough", false));
            case "power" -> {
                var x = Things.power(text); if (x == null) return null;
                var powers = t.getCompoundOrEmpty("powers").copy(); int n = powers.getIntOr(x.id(), 0) + x.step; if (n > x.most) powers.remove(x.id()); else powers.putInt(x.id(), n); t.put("powers", powers);
            }
            case "give" -> {
                var to = text.equals("all") ? Staff.online(s) : List.of(p);
                for (var o : to) { var one = Things.make(s, id, 1); eternia.text.Voice.COIN.say("You got " + one.getHoverName().getString(), "").icon(one).from("A gift").to(o); eternia.rewards.Rewards.give(o, one); }
                return "Given to **" + n(to.size(), "player", "players") + "**.";
            }
            case "remove" -> { made.remove(Made.THINGS, id); go(p, "stories"); return "**" + t.getStringOr("name", "?") + "** is gone."; }
            default -> { return null; }
        }
        return "Saved.";
    }
}
