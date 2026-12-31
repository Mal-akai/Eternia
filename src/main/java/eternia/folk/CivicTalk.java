package eternia.folk;

import eternia.text.Emphasis;
import eternia.economy.Money;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

/** What is said about the oath, the Great Houses and the honour. The rules are in {@link Civic}. Every answer's id starts with "civic:". */
final class CivicTalk {
    private CivicTalk() {}
    private static TalkSync.Option o(String id, String label, String hint) { return new TalkSync.Option("civic:" + id, label, hint); }
    private static final TalkSync.Option BACK = new TalkSync.Option("back", "Not now", "");

    /** What this person can be asked for, on their first page. */
    static void menu(ServerPlayer p, Persona who, List<TalkSync.Option> out) {
        var c = who.story(); if (c == null || !c.city().equals("veyr")) return;
        if (c.id().equals("oswin") && !Civic.citizen(p)) out.add(o("oath", "Make me a citizen", Civic.trusted(p) ? "say the oath" : Civic.merit(p) / Civic.FAVOUR + " of 3 favours"));
        if (c.id().equals("thalen") && Civic.citizen(p) && !Civic.noble(p)) out.add(o("honour", "Name me a Noble of Veyr", Math.min(Civic.merit(p), Civic.HONOUR) + " of " + Civic.HONOUR + " Merit"));
        if (!speaks(c)) return;
        var mine = Civic.house(p); String trial = Civic.of(p).getStringOr("trial", "");
        if (mine != null && mine.id().equals(c.house())) { int left = Civic.left(p, mine.id()); out.add(o("house", "Work for the house", left == 0 ? "done for today" : left + " left today")); }
        else out.add(o("house", trial.equals(c.house()) ? "About that first task..." : "I want to join", Cast.HOUSES.get(c.house()).name()));
    }
    /** The Head of a house and its steward. */
    private static boolean speaks(Cast c) { return c.role().equals("househead") || c.role().equals("deputy"); }

    static void pick(ServerPlayer p, AbstractVillager v, Persona who, String id) {
        var c = who.story(); if (c == null) return;
        String what = id.substring(6), more = "";
        int cut = what.indexOf(':'); if (cut > 0) { more = what.substring(cut + 1); what = what.substring(0, cut); }
        switch (what) {
            case "oath" -> {
                if (!Civic.trusted(p)) show(p, v, "A citizen is somebody the city can count on. So far it can't count very high. {-Do favours for three people in Veyr} (" + Civic.merit(p) / Civic.FAVOUR + " of 3), then ask me again. **Anyone who lives here** will have something for you to do.");
                else show(p, v, "Hand on the Charter. No, that's my lunch. THAT is the Charter. Say: **\"I will keep the law, help my neighbours, and answer for what I do.\"** It is the same oath for bakers, dragons and kings.", o("swear", "I swear it", "become a citizen"), BACK);
            }
            case "swear" -> { if (Civic.swear(p)) show(p, v, "Then it is written, {you}: {+citizen of Veyr}. You may join a **Great House**, or none. You pay a little less in the city. And one day **you will have a vote, the same as everyone's**. Mind the ink."); }
            case "honour" -> honour(p, v);
            case "house" -> { if (speaks(c)) house(p, v, c); }
            case "try" -> {
                if (!speaks(c) || !Civic.citizen(p) || Civic.house(p) != null || !Civic.free(p)) return;
                Civic.attempt(p, c.house());
                var task = Houses.ALL.get(c.house()).trial();
                p.sendSystemMessage(Emphasis.CHAT.of("**First task for " + Cast.HOUSES.get(c.house()).name() + ":** " + (task.carries() ? "talk to **" + Talk.whom(task.to()) + "**. Ask a guard for the way." : "bring **" + task.what() + "** back here.")));
                if (task.carries()) show(p, v, "Off you go, then. **" + Talk.whom(task.to()) + "**. The guards know the way."); else house(p, v, c);
            }
            case "hand" -> {
                var task = Houses.ALL.get(c.house()).trial();
                if (speaks(c) && Civic.house(p) == null && Civic.of(p).getStringOr("trial", "").equals(c.house()) && !task.carries() && Talk.take(p, task)) show(p, v, task.thanks() + " " + Civic.passed(p, c.house()));
            }
            case "work" -> work(p, v, c, more);
            case "give" -> {
                var w = mine(p, c, more);
                if (w != null && !w.carries() && Talk.take(p, w)) show(p, v, w.thanks() + " " + Civic.worked(p, w));
            }
            case "carry" -> {
                var w = mine(p, c, more);
                if (w == null || !w.carries()) return;
                Civic.letter(p, w.id());
                p.sendSystemMessage(Emphasis.CHAT.of("**For " + Cast.HOUSES.get(c.house()).name() + ":** talk to **" + Talk.whom(w.to()) + "**. Ask a guard for the way."));
                show(p, v, "Thank you, {you}. **" + Talk.whom(w.to()) + "**, remember.");
            }
            case "book" -> { Talk.shut(p, v); if (v instanceof Citizen z) z.goodbye(p); Civic.send(p, c.house(), true); }
            case "leave" -> {
                if (member(p, c)) show(p, v, "People come and people go. That's what the door is for. Your **" + Civic.service(Civic.of(p), c.house()) + " Service** stays in our book, and it {+counts again if you come back}. {-You can't join another house until tomorrow.} Are you sure?", o("gone", "Yes, I'm leaving", ""), new TalkSync.Option("back", "No, I'll stay", ""));
            }
            case "gone" -> { if (member(p, c)) { Civic.leave(p); show(p, v, "Then go well, {you}. Keep the banner. **You're still a citizen**, and the soup is still for everyone."); } }
            default -> { }
        }
    }
    private static boolean member(ServerPlayer p, Cast c) { var mine = Civic.house(p); return speaks(c) && mine != null && mine.id().equals(c.house()); }
    /** A piece of today's work of the player's own house that is still to do, or null. */
    private static Lines.Favour mine(ServerPlayer p, Cast c, String task) {
        return !member(p, c) || Civic.done(p, task) ? null : Civic.work(p, c.house()).stream().filter(w -> w.id().equals(task)).findFirst().orElse(null);
    }
    private static void show(ServerPlayer p, AbstractVillager v, String text, TalkSync.Option... options) {
        if (options.length == 0) Talk.show(p, v, text); else Talk.show(p, v, text, List.of(options), 0, 0);
    }

    private static void house(ServerPlayer p, AbstractVillager v, Cast c) {
        var h = Cast.HOUSES.get(c.house()); var rules = Houses.ALL.get(c.house()); var mine = Civic.house(p);
        var book = o("book", "Show me the house book", "");
        if (member(p, c)) {
            var out = new ArrayList<TalkSync.Option>();
            for (var w : Civic.work(p, c.house())) if (!Civic.done(p, w.id())) out.add(o("work:" + w.id(), Civic.errand(w), w.carries() ? Money.format(Civic.coins(p, w.coins())) : "you have " + Talk.have(p, w)));
            boolean all = out.isEmpty();
            out.add(book); out.add(o("leave", "I want to leave the house", "")); out.add(new TalkSync.Option("back", "Something else", ""));
            int rank = Civic.rank(p), service = Civic.service(Civic.of(p), c.house());
            String far = rank + 1 < Civic.NEEDS.length ? "**" + (Civic.NEEDS[rank + 1] - service) + " more Service** makes you a **" + Civic.RANKS[rank + 1] + "**." : "You're a **Steward**. There is no higher rank by work alone.";
            Talk.show(p, v, (all ? "That's {+everything for today}. Sit down for once." : "Pick what suits you. Every piece of work is {+5 Service}.") + " " + far, out, 0, 0);
            return;
        }
        if (mine != null) { show(p, v, "You wear the badge of **" + mine.name() + "**. {+Good people.} You can only be in one house. If you want to change, **tell them first**.", book, BACK); return; }
        if (!Civic.citizen(p)) { show(p, v, "Anyone may join, whatever their gift or family. {-But only a citizen can sign the book.} **Oswin Vale** in the palace makes citizens. Then come straight back.", book, BACK); return; }
        if (!Civic.free(p)) { show(p, v, "You left a house today. {-Sleep on it}, and come back tomorrow.", book, BACK); return; }
        var task = rules.trial();
        if (Civic.of(p).getStringOr("trial", "").equals(c.house())) {
            if (task.carries()) show(p, v, "Have you talked to **" + Talk.whom(task.to()) + "** yet? **A guard** shows you the way.", o("try", "Say that again?", ""), BACK);
            else if (Talk.have(p, task) >= task.count()) show(p, v, "Is that **" + task.what() + "**?", o("hand", "Here you are", "join " + h.name()), BACK);
            else show(p, v, "Still waiting for **" + task.what() + "**. You have " + Talk.have(p, task) + ".", book, BACK);
            return;
        }
        show(p, v, "**First task:** " + task.ask() + " Members get this: " + rules.gives(0) + ".", o("try", "I'll do it", "joins " + h.name()), book, BACK);
    }
    private static void work(ServerPlayer p, AbstractVillager v, Cast c, String task) {
        var w = mine(p, c, task);
        if (w == null) return;
        var back = o("house", "Something else", "");
        String pay = Money.format(Civic.coins(p, w.coins()));
        if (w.carries()) show(p, v, w.ask(), o("carry:" + w.id(), "I'll go", pay), back);
        else if (Talk.have(p, w) >= w.count()) show(p, v, w.ask(), o("give:" + w.id(), "Here you are", pay), back);
        else show(p, v, w.ask() + " You have " + Talk.have(p, w) + ".", back);
    }

    private static void honour(ServerPlayer p, AbstractVillager v) {
        if (!Civic.citizen(p) || Civic.noble(p)) return;
        int merit = Civic.merit(p), friends = Civic.witnesses(p);
        if (Civic.ennoble(p)) { show(p, v, "I have read all of it. Twice. {you}, the court finds that Veyr is better for having you. Rise, {+Noble of Veyr}. {-Your children won't inherit this.} They can earn their own."); return; }
        show(p, v, "Slowly. Nobody is born noble here, so I need reasons. " + (merit >= Civic.HONOUR ? "{+Your Merit is enough.}" : "**Merit: " + merit + " of " + Civic.HONOUR + ".** Favours and house work give it.")
            + " " + (friends >= Civic.WITNESSES ? "{+Enough people speak for you.}" : "**Witnesses: " + friends + " of " + Civic.WITNESSES + ".** They must be your good friends" + (Civic.house(p) == null ? "." : ", and not from your own house.")));
    }
}
