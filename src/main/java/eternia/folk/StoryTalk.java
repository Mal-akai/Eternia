package eternia.folk;

import eternia.story.Plot;
import eternia.story.Story;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

/** What people say for the stories ({@link Story}), and its use of the guards' lights. Every answer's id starts with "plot:". */
public final class StoryTalk {
    private StoryTalk() {}
    private static TalkSync.Option o(String id, String label) { return new TalkSync.Option("plot:" + id, label, ""); }

    /** The story that waits at this person, or null. */
    private static Plot.Tale waits(ServerPlayer p, Persona who) { return who.story() == null ? null : Story.waits(p, who.story().id()); }
    /** The story comes first on the page of whoever it waits at. */
    static void menu(ServerPlayer p, Persona who, List<TalkSync.Option> out) { var tale = waits(p, who); if (tale != null) out.add(new TalkSync.Option("plot:0", Story.step(p, tale).option(), tale.side() ? "a side story" : "your story"));
        else if (Story.lostLight(p, who.story() == null ? "" : who.story().id())) out.add(o("light", "I lost my Homelight")); }

    static void pick(ServerPlayer p, AbstractVillager v, Persona who, String id) {
        String what = id.substring(5);
        if (what.equals("way")) { Story.way(p); Talk.show(p, v, "You have that look. Like somebody with a **story**. {+Follow the lights.}"); return; }
        if (what.equals("light")) { if (Story.lostLight(p, who.story().id())) { Story.newLight(p); Talk.show(p, v, "Lost it? Ha. Willa has more roses, Sera has more bottles, and Marten grumbles for free. **Here you go.**"); } return; }
        var tale = waits(p, who);
        if (tale == null) { Talk.show(p, v, "Hm? Never mind."); return; }
        var s = Story.step(p, tale); int last = s.pages().size() - 1;
        if (what.equals("done") && s.choices().isEmpty()) { Story.finish(p, tale, s.id(), ""); Talk.show(p, v, s.reply()); return; }
        if (what.startsWith("pick:")) {
            for (var c : s.choices()) if (c.id().equals(what.substring(5))) { Story.finish(p, tale, s.id(), c.id()); Talk.show(p, v, c.reply()); return; }
            return;
        }
        if (what.equals("ask")) { Talk.show(p, v, s.ask(), s.choices().stream().map(c -> o("pick:" + c.id(), c.label())).toList(), 0, 0); return; }
        int page = Math.clamp(Integer.parseInt(what), 0, last);
        Talk.show(p, v, s.pages().get(page), List.of(page < last ? o("" + (page + 1), "Go on") : s.choices().isEmpty() ? o("done", s.done()) : o("ask", "Go on")), 0, 0);
    }

    /** Lights the way along these points for a minute, for this player only. */
    public static void light(ServerPlayer p, List<BlockPos> through) { Talk.light(p, through); }
    public static String side(double x, double z) { return Talk.side(x, z); }
    /** Whether this is the person with this id of the cast. On a client only the name is known. */
    public static boolean is(Citizen c, String id) { var who = Cast.PEOPLE.get(id); return who != null && (c.getName().getString().equals(who.name() + ", " + who.title()) || c.getName().getString().equals(who.name())); }
}
