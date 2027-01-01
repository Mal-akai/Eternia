package eternia.folk;

import eternia.maker.Made;
import eternia.maker.Quests;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;

/** The bodies of the characters in {@link Made}, and talking to them. What is written there counts: a body that is missing is made again, one too many goes. */
public final class MadeFolk {
    private MadeFolk() {}

    // ---- bodies ----

    /** Somebody new: a look and a name to start from. */
    public static int roll(RandomSource r) {
        boolean elf = r.nextInt(8) == 0, old = r.nextInt(6) == 0;
        return Look.roll(r, Look.SUITS[r.nextInt(Look.SUITS.length)], -1, elf, false, old).pack();
    }
    public static String name(RandomSource r) { return Persona.name(r, "human") + " " + Lines.pick(Lines.strings(Lines.at("names"), "family"), r); }

    private static Citizen body(MinecraftServer s, CompoundTag t) {
        var l = Made.level(s, t); if (l == null || !t.contains("body")) return null;
        try { return l.getEntity(UUID.fromString(t.getStringOr("body", ""))) instanceof Citizen c ? c : null; } catch (IllegalArgumentException e) { return null; }
    }
    /** Their body, when it is in loaded land, or null. */
    public static Citizen body(MinecraftServer s, String id) { var t = Made.of(s).person(id); return t == null ? null : body(s, t); }
    private static void dress(MinecraftServer s, Citizen c, String id, CompoundTag t) {
        c.play(id, t.getStringOr("name", "?"), t.getStringOr("title", ""), t.getIntOr("look", 0), t.getDoubleOr("size", 1), Made.read(s, t, "hand"), t.getIntOr("version", 0));
    }
    /** After a change in the panel. */
    public static void changed(MinecraftServer s, String id) {
        var t = Made.of(s).person(id); if (t == null) return;
        t.putInt("version", t.getIntOr("version", 0) + 1); Made.of(s).setDirty();
        if (body(s, t) instanceof Citizen c) dress(s, c, id, t);
    }
    /** Puts a character where their tag says, with a new body. The old one goes when it notices, wherever it is. */
    public static Citizen spawn(MinecraftServer s, String id) {
        var t = Made.of(s).person(id); var l = t == null ? null : Made.level(s, t); if (l == null) return null;
        var old = body(s, t); var c = People.CITIZEN.get().create(l, EntitySpawnReason.COMMAND); if (c == null) return null;
        float yaw = t.getFloatOr("yaw", 0); var at = Made.at(t);
        c.snapTo(at.x, at.y, at.z, yaw, 0); c.setYBodyRot(yaw); c.setYHeadRot(yaw); c.home = c.work = c.blockPosition();
        dress(s, c, id, t); t.putString("body", c.getStringUUID()); Made.of(s).setDirty();
        if (old != null) old.discard();
        l.addFreshEntity(c);
        return c;
    }
    /** Every few seconds: whoever is missing where the land is loaded stands there again. */
    public static void look(MinecraftServer s) {
        for (String id : Made.of(s).ids(Made.PEOPLE)) {
            var t = Made.of(s).person(id); var l = Made.level(s, t); if (l == null) continue;
            var at = Made.block(t);
            if (eternia.world.Loaded.column(l, at) && l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(at).pack()) && body(s, t) == null) spawn(s, id);
        }
    }
    /** Once a second: what this body calls out, or null if it is gone. */
    static String check(ServerLevel l, Citizen c) {
        var t = Made.of(l.getServer()).person(c.made());
        if (t == null || !t.getStringOr("body", "").equals(c.getStringUUID())) { c.discard(); return null; }
        if (c.edition != t.getIntOr("version", 0)) dress(l.getServer(), c, c.made(), t);
        var at = Made.at(t);
        if (c.position().distanceToSqr(at) > 1) c.snapTo(at.x, at.y, at.z, t.getFloatOr("yaw", 0), 0);
        return t.getStringOr("call", "");
    }

    // ---- talk ----

    private static TalkSync.Option o(String id, String label, String hint) { return new TalkSync.Option(id, label, hint); }
    private static List<TalkSync.Option> menu(ServerPlayer p, String id, CompoundTag t) {
        var out = new ArrayList<TalkSync.Option>(); var s = p.level().getServer();
        for (String q : Quests.at(p, id)) {
            var step = Quests.step(p, q);
            if (step.getStringOr("kind", "").equals("bring")) out.add(o("quest:say:" + q + ":0", "About " + Made.read(s, step, "want").getHoverName().getString(), Quests.carries(p, step) + " of " + step.getIntOr("count", 1)));
            else out.add(o("quest:say:" + q + ":0", Made.of(s).quest(q).getStringOr("title", "?"), "your quest"));
        }
        for (String q : Quests.offers(p, id)) out.add(o("quest:offer:" + q, Made.of(s).quest(q).getStringOr("title", "?"), "a new quest"));
        var topics = Made.tags(t, "topics");
        for (int i = 0; i < topics.size(); i++) out.add(o("topic:" + i, topics.get(i).getStringOr("ask", "?"), ""));
        out.add(o("bye", "Goodbye", ""));
        return out;
    }
    private static void show(ServerPlayer p, Citizen c, CompoundTag t, String text, List<TalkSync.Option> options) { Talk.made(p, c, t.getStringOr("title", ""), text, options); }
    private static void back(ServerPlayer p, Citizen c, CompoundTag t, String text) { show(p, c, t, text, menu(p, c.made(), t)); }
    private static String hello(CompoundTag t) { String h = t.getStringOr("hello", ""); return h.isEmpty() ? "Hello, {you}." : h; }

    static void open(ServerPlayer p, Citizen c) {
        var t = Made.of(p.level().getServer()).person(c.made());
        if (t != null) back(p, c, t, hello(t));
    }
    static void pick(ServerPlayer p, Citizen c, String id) {
        var s = p.level().getServer(); var made = Made.of(s); var t = made.person(c.made()); if (t == null) return;
        String[] w = id.split(":");
        if (id.equals("bye")) { Talk.shut(p, c); c.goodbye(p); return; }
        if (w[0].equals("topic")) { var all = Made.tags(t, "topics"); int i = Integer.parseInt(w[1]); back(p, c, t, i < all.size() ? all.get(i).getStringOr("say", "...") : hello(t)); return; }
        if (!w[0].equals("quest") || w.length < 3) { back(p, c, t, hello(t)); return; }
        String q = w[2]; var quest = made.quest(q);
        if (w[1].equals("offer") && Quests.offers(p, c.made()).contains(q)) {
            String about = quest.getStringOr("about", "");
            show(p, c, t, about.isEmpty() ? "Will you help me?" : about, List.of(o("quest:take:" + q, "I'll do it", ""), o("back", "Not now", ""))); return;
        }
        if (w[1].equals("take") && Quests.offers(p, c.made()).contains(q)) {
            Quests.start(p, q);
            var first = Quests.step(p, q);
            back(p, c, t, first == null ? hello(t) : first.getStringOr("who", "").equals(c.made()) && first.getStringOr("kind", "").equals("talk") ? "Good. **Ask me about it** when you are ready." : made.goal(s, first)); return;
        }
        // Everything else belongs to a step that waits here now.
        if (!Quests.at(p, c.made()).contains(q)) { back(p, c, t, hello(t)); return; }
        var step = Quests.step(p, q); boolean bring = step.getStringOr("kind", "").equals("bring");
        if (w[1].equals("done")) {
            if (bring && !Quests.take(p, step)) { back(p, c, t, "You don't have it yet."); return; }
            String thanks = step.getStringOr("after", "");
            Quests.finish(p, q, step.getIntOr("id", 0));
            back(p, c, t, thanks.isEmpty() ? "Thank you, {you}." : thanks); return;
        }
        var pages = Made.words(step, "say"); int page = w.length > 3 ? Integer.parseInt(w[3]) : 0;
        String text = page < pages.size() ? pages.get(page) : made.goal(s, step);
        if (page + 1 < pages.size()) { show(p, c, t, text, List.of(o("quest:say:" + q + ":" + (page + 1), "Go on", ""))); return; }
        String answer = step.getStringOr("answer", "");
        if (!bring) show(p, c, t, text, List.of(o("quest:done:" + q, answer.isEmpty() ? "All right" : answer, "")));
        else if (Quests.carries(p, step) >= step.getIntOr("count", 1)) show(p, c, t, text, List.of(o("quest:done:" + q, answer.isEmpty() ? "Here you are" : answer, "gives it away"), o("back", "Not yet", "")));
        else show(p, c, t, text, List.of(o("back", "I'll find it", "")));
    }

    // ---- for the launch test ----

    public static String talk(ServerPlayer p, String id) { Talk.open(p, body(p.level().getServer(), id)); return Talk.said(p); }
    public static String answer(ServerPlayer p, String id, String option) { Talk.pick(p, body(p.level().getServer(), id).getId(), option); return Talk.said(p); }
    public static void hush(ServerPlayer p) { Talk.close(p); }
}
