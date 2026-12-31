package eternia.folk;

import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

/** What is said about elections and ruling. The rules are in {@link Crown}. Every answer's id starts with "crown:". */
final class CrownTalk {
    private CrownTalk() {}
    private static TalkSync.Option o(String id, String label, String hint) { return new TalkSync.Option("crown:" + id, label, hint); }
    private static TalkSync.Option back(String label) { return new TalkSync.Option("back", label, ""); }
    private static void show(ServerPlayer p, AbstractVillager v, String text, List<TalkSync.Option> options) { Talk.show(p, v, text, options, 0, 0); }
    private static boolean is(Persona who, String id) { return who.story() != null && who.story().id().equals(id); }

    static void menu(ServerPlayer p, Persona who, List<TalkSync.Option> out) {
        var s = p.level().getServer();
        if (is(who, "vera")) out.add(o("vera", "The election", Crown.voting(s) ? "ends in " + Crown.span(Crown.stageLeft(s)) : "who rules Veyr"));
        if (is(who, "oswin") && Crown.rules(p)) out.add(o("rule", "My duties", Crown.petitioned(s) ? "petition done today" : "a petition waits"));
        if (Crown.candidate(p) != null && Crown.votes(who) && !Crown.RIVALS.containsKey(who.key()) && !Crown.heard(p, who.key())) out.add(0, o("ask", "Will you vote for me?", "hear them out"));
    }

    static void pick(ServerPlayer p, AbstractVillager v, Persona who, String id) {
        var w = id.substring(6).split(":"); var s = p.level().getServer();
        switch (w[0]) {
            case "ask" -> ask(p, v, who);
            case "say" -> said(p, v, who, w[1]);
            case "vera" -> { if (is(who, "vera")) vera(p, v); }
            case "page" -> { Talk.shut(p, v); if (v instanceof Citizen z) z.goodbye(p); CrownSync.send(p, true); }
            case "stand" -> { if (is(who, "vera")) stand(p, v, w.length > 1 ? w[1] : ""); }
            case "file" -> { if (is(who, "vera") && Crown.stand(p, w[1], w[2])) show(p, v, "On the list you go, {you}. **Now go and talk to people.** Ask what worries them, and listen. {+There's a debate too}, whenever you're ready.", List.of(o("debate:0", "I'm ready to debate", "three questions"), back("Later"))); }
            case "debate" -> { if (is(who, "vera")) debate(p, v, Integer.parseInt(w[1]), w.length > 2 ? Integer.parseInt(w[2]) : -1); }
            case "rule" -> { if (is(who, "oswin") && Crown.rules(p)) duties(p, v, "At your service. {-The chair is not yours}, you understand. You're looking after it."); }
            case "petition" -> {
                if (!is(who, "oswin") || !Crown.rules(p) || Crown.petitioned(s)) return;
                var q = Crown.petition(s); var out = new ArrayList<TalkSync.Option>();
                for (int i = 0; i < q.answers().size(); i++) out.add(o("decide:" + i, q.answers().get(i).label(), "+ " + Crown.CAUSES.get(q.answers().get(i).plus()).name()));
                out.add(back("Let me think"));
                show(p, v, q.ask(), out);
            }
            case "decide" -> { if (is(who, "oswin")) { String came = Crown.decide(p, Integer.parseInt(w[1])); if (came != null) duties(p, v, came); } }
            case "feast" -> { if (is(who, "oswin") && Crown.rules(p)) duties(p, v, Crown.feast(p) ? "A feast. I shall hide the good plates. {+Everyone is eating.}" : "The kitchens are still washing up. {-Again in " + Crown.span(Crown.feastLeft(s)) + ".}"); }
            case "style" -> {
                if (!is(who, "oswin") || !Crown.rules(p)) return;
                if (w.length > 1) { Crown.style(p, w[1]); duties(p, v, "**" + Crown.named(s) + ".** I'll have the door repainted."); return; }
                var out = new ArrayList<TalkSync.Option>(); for (String x : Crown.STYLES) out.add(o("style:" + x, x.equals("Ruler") ? "Just " + Talk.you(p) : x + " " + Talk.you(p), x + " of Veyr")); out.add(back("It's fine as it is"));
                show(p, v, "The Charter doesn't mind. What shall we call you?", out);
            }
            case "resign" -> { if (is(who, "oswin") && Crown.rules(p)) show(p, v, "You may. Marek did, and he looks ten years younger. {-The city will vote at once}, and your two promises end. Are you sure?", List.of(o("resigned", "Yes. Here is the crown", ""), back("No, I'll stay"))); }
            case "resigned" -> { if (is(who, "oswin") && Crown.rules(p)) { Crown.vacate(s, "**" + Talk.you(p) + "** has given back the crown of Veyr."); Talk.show(p, v, "Thank you, {you}. {+Well ruled.} Mind the step on the way down."); } }
            default -> { }
        }
    }

    private static void vera(ServerPlayer p, AbstractVillager v) {
        var s = p.level().getServer(); var out = new ArrayList<TalkSync.Option>(); var me = Crown.candidate(p);
        if (Crown.voting(s)) out.add(o("page", "Show me the list", Crown.voted(p).isEmpty() ? "and vote" : "you have voted")); else out.add(o("page", "Who rules now?", Crown.named(s)));
        if (me == null) out.add(o("stand", "I want to stand", Crown.STAND + " Merit"));
        else if (me.getIntOr("debated", 0) < 3) out.add(o("debate:" + me.getIntOr("debated", 0), "I'm ready to debate", "three questions"));
        out.add(back("Something else"));
        show(p, v, Crown.voting(s) ? (Crown.runoff(s) ? "**Second ballot!** Two names, one chair." : "Everyone in the city votes, love. **One each.**") + " It ends in **" + Crown.span(Crown.stageLeft(s)) + "**."
            : Crown.ruler(s).isEmpty() ? "Nobody's on the chair. It's just a chair." : "**" + Crown.named(s) + "** has the crown. Nobody is born to it. " + (Crown.termLeft(s) > 0 ? "The next election can start in **" + Crown.span(Crown.termLeft(s)) + "**." : "{+Anyone with enough Merit can call an election.}"), out);
    }

    private static void stand(ServerPlayer p, AbstractVillager v, String first) {
        String no = Crown.refusal(p);
        if (no != null) { show(p, v, no, List.of(o("vera", "I see", ""), back("Something else"))); return; }
        var out = new ArrayList<TalkSync.Option>();
        for (var c : Crown.CAUSES.values()) if (!c.id().equals(first)) out.add(o(first.isEmpty() ? "stand:" + c.id() : "file:" + first + ":" + c.id(), c.name(), Cast.HOUSES.get(c.id()).name()));
        out.add(back("Not now"));
        show(p, v, first.isEmpty() ? "Good! **Promise two things.** If you win, {+every citizen gets what a Member of that house gets}. What's the first?" : "**" + Crown.CAUSES.get(first).name() + ".** " + Houses.ALL.get(first).gives(0) + ". And the second?", out);
    }

    // ---- the campaign ----

    private static Random dice(ServerPlayer p, String of) { return new Random(Crown.of(p.level().getServer()).getIntOr("count", 0) * 7919L + of.hashCode() * 31L); }

    private static void ask(ServerPlayer p, AbstractVillager v, Persona who) {
        if (Crown.candidate(p) == null || !Crown.votes(who) || Crown.heard(p, who.key())) return;
        var r = dice(p, who.key()); String worry = Crown.worry(who.key(), who.role()); var c = Crown.CAUSES.get(worry);
        var others = new ArrayList<>(Crown.CAUSES.keySet()); others.remove(worry); Collections.shuffle(others, r);
        var three = new ArrayList<>(List.of(worry, others.get(0), others.get(1))); Collections.shuffle(three, r);
        var out = new ArrayList<TalkSync.Option>(); for (String x : three) out.add(o("say:" + x, Crown.CAUSES.get(x).answer(), ""));
        out.add(back("Let me think about that"));
        show(p, v, "Maybe. Listen. " + c.worry().get(r.nextInt(c.worry().size())) + " What do you say to that?", out);
    }
    private static void said(ServerPlayer p, AbstractVillager v, Persona who, String answer) {
        var me = Crown.candidate(p); if (me == null || !Crown.votes(who) || Crown.heard(p, who.key())) return;
        boolean right = answer.equals(Crown.worry(who.key(), who.role())), promised = right && List.of(me.getStringOr("causes", "").split(",")).contains(answer);
        Crown.asked(p, who.key(), promised ? 6 : right ? 4 : 1);
        int n = me.getCompoundOrEmpty("asked").size();
        Talk.show(p, v, (promised ? "And it's on your list! {+You have my vote, {you}.}".replace("{you}", Talk.you(p)) : right ? "{+You listened.} That's more than most. I'll think of you at the box." : "Hm. {-That isn't what I said}, but it was nice of you to ask.") + " **" + n + (n == 1 ? " person has" : " people have") + "** heard you out.");
    }

    private static void debate(ServerPlayer p, AbstractVillager v, int at, int answer) {
        var me = Crown.candidate(p); if (me == null || at != me.getIntOr("debated", 0) || at > 2) return;
        var order = new ArrayList<>(Crown.DEBATE); Collections.shuffle(order.subList(0, order.size() - 1), dice(p, "debate"));
        var asked = List.of(order.get(0), order.get(1), order.getLast());
        String before = at == 0 ? "**Order! Order!** The hall is full. First question. " : "";
        if (answer >= 0) {
            if (answer >= asked.get(at).answers().size()) return;
            var a = asked.get(at).answers().get(answer); var d = me.getCompoundOrEmpty("debate").copy();
            d.putInt(a.plus(), d.getIntOr(a.plus(), 0) + 3); d.putInt(a.minus(), d.getIntOr(a.minus(), 0) - 1); me.put("debate", d); me.putInt("debated", at + 1); Crown.touched(p);
            before = "{+Cheers} from the friends of **" + Crown.CAUSES.get(a.plus()).name() + "**. {-Muttering} from **" + Crown.CAUSES.get(a.minus()).name() + "**. ";
            if (++at > 2) { Talk.show(p, v, before + "That's time! Shake hands. {+Well argued, everyone.}"); return; }
        }
        var out = new ArrayList<TalkSync.Option>(); var q = asked.get(at);
        for (int i = 0; i < q.answers().size(); i++) out.add(o("debate:" + at + ":" + i, q.answers().get(i).label(), ""));
        show(p, v, before + q.ask(), out);
    }

    // ---- the ruler ----

    private static void duties(ServerPlayer p, AbstractVillager v, String text) {
        var s = p.level().getServer(); var out = new ArrayList<TalkSync.Option>();
        if (!Crown.petitioned(s)) out.add(o("petition", "Let me hear the petition", "coins and Merit"));
        out.add(o("feast", "Call a feast", Crown.feastLeft(s) > 0 ? "in " + Crown.span(Crown.feastLeft(s)) : "food and satchels for all"));
        out.add(o("style", "About my title...", Crown.title(s))); out.add(o("page", "Show me the book of the Crown", "")); out.add(o("resign", "I want to give back the crown", "")); out.add(back("That is all"));
        show(p, v, text, out);
    }
}
