package eternia.folk;

import eternia.dev.Mock;
import eternia.progress.Crafts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Launch test: standing, asking for votes, the debate, two ballots, ruling, giving the crown back, and what the city says meanwhile. CI requires "elections OK". */
public final class CrownTest {
    private CrownTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static String say(ServerPlayer p, Citizen c, String... ids) { Talk.open(p, c); for (String id : ids) Talk.pick(p, c.getId(), id); return Talk.said(p); }
    private static int share(net.minecraft.server.MinecraftServer s, String id) { var c = Crown.count(s, false); return Math.round(100f * c.votes().getOrDefault(id, 0) / Math.max(1, c.all())); }

    public static String test(ServerLevel l) {
        ServerPlayer p = null; var made = new HashSet<Citizen>(); var s = l.getServer();
        var at = l.getRespawnData().pos().atY(300);
        try {
            check(Crown.CAUSES.keySet().equals(Cast.HOUSES.keySet()), "causes " + Crown.CAUSES.keySet());
            var asks = new ArrayList<>(Crown.DEBATE); asks.addAll(Crown.PETITIONS);
            for (var q : asks) for (var a : q.answers()) check(Crown.CAUSES.containsKey(a.plus()) && Crown.CAUSES.containsKey(a.minus()) && !a.plus().equals(a.minus()) && !a.label().isEmpty(), q.ask() + " " + a);
            for (var q : Crown.PETITIONS) for (var a : q.answers()) check(!a.said().isEmpty(), q.ask() + " comes to nothing");
            for (var c : Crown.CAUSES.values()) check(c.worry().size() >= 3 && !c.answer().isEmpty() && c.answer().length() < 44, c.id() + " is not finished");
            Crown.reset(s);
            check(Crown.rules("ilyan") && Crown.named(s).equals("King Ilyan") && Cast.PEOPLE.get("ilyan").title().equals("King of Veyr") && Crown.termLeft(s) == 0, "the story starts with " + Crown.named(s));

            for (int x = 0; x < 5; x++) l.setBlock(at.offset(x, -1, 0), Blocks.STONE.defaultBlockState(), 2);
            p = Mock.join(l, "crown", at.getX() + .5, 300, at.getZ() + .5); String me = p.getStringUUID();
            var people = new HashMap<String, Citizen>();
            for (String id : List.of("ilyan", "rhen", "vera", "oswin", "nessa", "jessa")) { var c = Cast.PEOPLE.get(id); var z = PeopleTest.stand(l, c.slot(), c.role(), at.east(2), 90); z.setNoAi(true); people.put(id, z); made.add(z); }
            var vera = people.get("vera"); var oswin = people.get("oswin");

            // Only citizens who have done something for the city, and two different promises.
            say(p, vera, "crown:vera", "crown:stand"); check(!Crown.voting(s), "a stranger called an election");
            Civic.serve(p, 100); say(p, vera, "crown:vera", "crown:stand", "crown:stand:hearth"); check(!Crown.voting(s) && Crown.refusal(p).contains("300"), "100 Merit was enough");
            check(Crown.craft(p, "FORGE") == 1 && Crown.craft(p, "INK") == 10 && Crown.craft(p, "HARVEST") == 0, "Ilyan's promises are not kept");
            Civic.serve(p, 200);
            say(p, vera, "crown:vera", "crown:stand", "crown:stand:hearth", "crown:file:hearth:hearth"); check(!Crown.voting(s), "promised the same thing twice");
            say(p, vera, "crown:vera", "crown:stand", "crown:stand:hearth", "crown:file:hearth:horizon");
            check(Crown.voting(s) && Crown.candidates(s).size() == 3 && Crown.candidate(p) != null && !Crown.stand(p, "arch", "mercy"), "standing did not work: " + Talk.said(p));

            // The whole city votes, once each. Someone who does nothing for it does not win.
            check(!Crown.votes(new Persona("ordel_damar", "D", "cheerful", "resident", "", false)) && Citizen.town.voters().stream().noneMatch(v -> v[0].startsWith("ordel_")), "Ordel votes for the ruler of Veyr");
            int voters = 0; var worries = new HashMap<String, Integer>();
            for (var v : Citizen.town.voters()) if (!v[1].equals("child") && !v[1].equals("envoy")) { voters++; worries.merge(Crown.worry(v[0], v[1]), 1, Integer::sum); }
            var first = Crown.count(s, false); check(first.all() == voters && voters > 120 && worries.size() == 8 && worries.values().stream().allMatch(n -> n >= 8), voters + " voters, " + first.all() + " votes, worries " + worries);
            int lazy = share(s, me);

            // Asking: a right answer helps more than a wrong one, once for everybody. Guests and rivals are not asked.
            say(p, people.get("jessa"), "crown:ask"); check(!Crown.heard(p, "jessa"), "asked a guest for a vote");
            say(p, people.get("rhen"), "crown:ask"); check(!Crown.heard(p, "rhen"), "asked Rhen to vote for someone else");
            say(p, people.get("nessa"), "crown:ask"); check(!Crown.heard(p, "nessa"), "asking alone was enough");
            say(p, people.get("nessa"), "crown:ask", "crown:say:hearth"); check(Crown.candidate(p).getCompoundOrEmpty("asked").getIntOr("nessa", 0) == 6, "Nessa gave " + Crown.candidate(p).getCompoundOrEmpty("asked"));
            say(p, people.get("nessa"), "crown:ask"); check(!Talk.said(p).contains("What do you say"), "Nessa was asked twice");
            for (int i = 0; i < 3; i++) say(p, vera, "crown:vera", "crown:debate:" + i, "crown:debate:" + i + ":0");
            check(Crown.candidate(p).getIntOr("debated", 0) == 3 && !Crown.candidate(p).getCompoundOrEmpty("debate").isEmpty(), "the debate stopped at " + Crown.candidate(p).getIntOr("debated", 0) + ": " + Talk.said(p));
            int talked = share(s, me), i = 0; var shares = new ArrayList<Integer>();
            for (var v : Citizen.town.voters()) { if (v[1].equals("child") || v[1].equals("envoy")) continue; String w = Crown.worry(v[0], v[1]); if (++i % 3 == 0) Crown.asked(p, v[0], w.equals("hearth") || w.equals("horizon") ? 6 : 4); if (i % 60 == 0) shares.add(share(s, me)); }
            int busy = share(s, me);
            check(lazy < 45 && talked >= lazy && busy > talked + 5, "nothing " + lazy + "%, debate " + talked + "%, a third of the city " + busy + "%");

            // One vote each, which can be changed; none for a name that is not on the list.
            check(!Crown.vote(p, "oswin") && Crown.vote(p, "ilyan") && Crown.vote(p, me) && Crown.count(s, true).players() == 1 && Crown.count(s, true).all() == voters + 1, "the ballot box is broken");
            check(!Crown.next(p).isEmpty() || !eternia.city.Capital.modern(l), "nothing to do in an election");

            // A second ballot between the first two when nobody has more than half: here with a third strong name.
            var t = Crown.of(s); var third = new CompoundTag(); third.putString("id", "test"); third.putString("name", "Test"); third.putString("causes", "bastion,anvil"); third.putBoolean("npc", true);
            var who = t.getListOrEmpty("who"); who.add(third); t.put("who", who);
            for (int strong = 9; strong > 0; strong--) {   // as strong as leaves nobody with half
                var asked = new CompoundTag(); for (var v : Citizen.town.voters()) asked.putInt(v[0], strong); Crown.candidate(s, "test").put("asked", asked);
                var c = Crown.count(s, true); if (c.votes().values().stream().allMatch(n -> n * 2 <= c.all())) break;
            }
            var split = Crown.count(s, true); boolean half = split.votes().values().stream().anyMatch(n -> n * 2 > split.all());
            Crown.close(s); check(half ? !Crown.voting(s) : Crown.runoff(s) && Crown.candidates(s).size() == 2 && Crown.count(s, true).players() == 0, "after the first ballot: " + split + ", " + t.getStringOr("stage", ""));
            check(!half, "no second ballot was tried: " + split);
            check(Crown.refusal(p) != null, "standing in a second ballot");
            for (int round = 0; round < 5 && Crown.voting(s); round++) {   // everybody is for the player now
                if (Crown.candidate(p) == null) { var mine = Crown.candidates(s).getFirst(); mine.putString("id", me); mine.putString("name", Talk.you(p)); mine.putString("causes", "hearth,horizon"); }
                for (var v : Citizen.town.voters()) Crown.asked(p, v[0], 20);
                Crown.close(s);
            }
            check(!Crown.voting(s) && Crown.rules(p) && Crown.promises(s).equals(List.of("hearth", "horizon")) && Civic.title(p).equals("Ruler of Veyr"), "won, but " + Crown.named(s) + " rules");

            // The city follows: Ilyan is no king any more, and the promises change.
            var ilyan = Cast.PEOPLE.get("ilyan");
            check(ilyan.name().equals("Ilyan") && ilyan.title().equals("Once King of Veyr") && ilyan.own("hello").stream().noneMatch(x -> x.contains("palace")) && ilyan.ask().size() == 3, "Ilyan still says " + ilyan.own("hello"));
            Folks.dress(people.get("ilyan"), 1, "ilyan", "monarch", "", "", 0); check(people.get("ilyan").who().role().equals("elder") && !people.get("ilyan").getName().getString().contains("King Ilyan"), "Ilyan is still dressed as " + people.get("ilyan").who());
            check(Folks.edition("ilyan") != Folks.EDITION && Folks.edition("nessa") == Folks.EDITION, "nobody told the city");
            for (var c : Cast.PEOPLE.values()) for (String key : new String[] {"hello", "chat", "about", "tip"}) for (String line : c.own(key)) check(!line.contains("King Ilyan"), c.name() + " still says: " + line);
            check(Crown.craft(p, "HARVEST") == 10 && Crown.craft(p, "CLIMATE") == 15 && Crown.craft(p, "INK") == 0 && Crafts.part(p, Crafts.Kind.HARVEST) >= .1, "the new promises are not kept");
            String name = Talk.you(p); check(Crown.news(s).stream().anyMatch(x -> x.contains(name)), "no news");

            // Ruling: one petition a day, remembered; a feast now and then; a title of their own.
            int merit = Civic.merit(p); say(p, oswin, "crown:rule", "crown:petition", "crown:decide:0");
            check(Civic.merit(p) == merit + Crown.PETITION_MERIT && Crown.petitioned(s) && Crown.of(s).getCompoundOrEmpty("approval").size() == 2, "the petition: " + Talk.said(p));
            check(Crown.decide(p, 1) == null, "two petitions a day");
            say(p, oswin, "crown:rule", "crown:style", "crown:style:Queen"); check(Civic.title(p).equals("Queen of Veyr"), "called " + Civic.title(p));
            check(Crown.feast(p) && !Crown.feast(p) && Crown.feastLeft(s) > 0, "feasts all day");
            check(Crown.termLeft(s) > 0 && Crown.refusal(p) != null && Crown.span(Crown.termLeft(s)).equals(Crown.alone(s) ? "4 hours" : "7 days"), "the term lasts " + Crown.span(Crown.termLeft(s)));

            // Kept through coming back; given back freely; and gone with the character.
            Talk.close(p); p = Mock.again(p); check(Crown.rules(p) && Civic.title(p).equals("Queen of Veyr"), "the crown was lost on the way");
            say(p, oswin, "crown:rule", "crown:resign", "crown:resigned"); check(!Crown.rules(p) && Crown.voting(s) && Crown.ruler(s).isEmpty() && Crown.craft(p, "HARVEST") == 0, "still rules after giving it back");
            for (int n = 0; n < 6 && Crown.voting(s); n++) Crown.close(s);
            check(Crown.RIVALS.containsKey(Crown.ruler(s)), "nobody won between Ilyan and Rhen: " + Crown.named(s)); String after = Crown.named(s);
            if (Crown.rules("rhen")) check(Cast.PEOPLE.get("rhen").name().equals("Queen Rhen"), "Rhen is no queen"); else check(Cast.PEOPLE.get("ilyan").name().equals("King Ilyan"), "Ilyan did not come back");
            Crown.wear(p); Civic.forget(p); check(!Crown.rules(p) && Crown.voting(s) && Crown.candidate(p) == null, "a new life still rules");

            // The last two on the list can both start a new life in a second ballot: the city begins again instead of counting nobody.
            Crown.of(s).put("who", new net.minecraft.nbt.ListTag()); Crown.of(s).putString("stage", "runoff"); Crown.close(s);
            check(Crown.voting(s) && !Crown.runoff(s) && Crown.candidates(s).size() == Crown.RIVALS.size(), "an empty second ballot");
            return "elections OK (" + voters + " voters; a player with 300 Merit starts at " + lazy + "%, after a debate " + talked + "%, after asking a third of the city " + shares + " " + busy + "%; then " + after + ")";
        } catch (Exception e) {
            eternia.dev.Smoke.LOG.error("elections", e);
            return "elections FAILED: " + e.getMessage();
        } finally {
            for (int x = 0; x < 5; x++) l.setBlock(at.offset(x, -1, 0), Blocks.AIR.defaultBlockState(), 2);
            made.forEach(Citizen::discard);
            if (p != null) { Talk.forget(p); Civic.forget(p); Mock.leave(p); }
            Crown.reset(s);
        }
    }
}
