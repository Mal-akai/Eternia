package eternia.folk;

import eternia.dev.Mock;
import eternia.economy.Money;
import eternia.hunt.Bounties;
import eternia.progress.Crafts;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Launch test: the oath, all eight first tasks, a day's work, ranks, leaving, the honour, and what is kept. CI requires "great houses OK". */
public final class CivicTest {
    private CivicTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static String say(ServerPlayer p, Citizen c, String... ids) { Talk.open(p, c); for (String id : ids) Talk.pick(p, c.getId(), id); return Talk.said(p); }
    private static void give(ServerPlayer p, Lines.Favour f) {
        for (var i : BuiltInRegistries.ITEM) if (f.wants(new ItemStack(i))) { for (int n = f.count(); n > 0; n -= i.getDefaultMaxStackSize()) p.getInventory().add(new ItemStack(i, Math.min(n, i.getDefaultMaxStackSize()))); return; }
        throw new IllegalStateException(f.id() + " asks for " + f.item() + ", which nothing is");
    }
    private static void newDay(ServerPlayer p) { var all = p.getData(Civic.DATA); var t = all.getCompoundOrEmpty(Civic.CITY); t.remove("today"); t.remove("left"); all.put(Civic.CITY, t); p.setData(Civic.DATA, all); }
    private static void poor(ServerPlayer p) { p.getInventory().clearContent(); }

    public static String test(ServerLevel l) {
        ServerPlayer p = null; var made = new HashSet<Citizen>();
        var at = l.getRespawnData().pos().atY(300);
        try {
            check(Houses.ALL.keySet().equals(Cast.HOUSES.keySet()), "houses.json knows " + Houses.ALL.keySet());
            var ids = new HashSet<String>(); int tasks = 0;
            for (var h : Houses.ALL.values()) {
                check(h.count().size() > 0 && h.step() > 0 && h.perk().length == 3 && h.work().size() >= 2 * Houses.A_DAY, h.id() + " is not finished");
                for (int r = 0; r < 3; r++) check(!h.gives(r).isEmpty(), h.id() + " gives nothing");
                for (String kind : new String[] {"crest", "banner"}) check(BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "house_" + h.id() + "_" + kind)), "no " + kind + " of " + h.id());
                var all = new java.util.ArrayList<>(h.work()); all.add(h.trial());
                for (var w : all) {
                    tasks++;
                    check(ids.add(w.id()) && Houses.task(w.id()) == w && w.coins() > 0 && !w.ask().isEmpty(), "task " + w.id());
                    if (w.carries()) { check(Cast.PEOPLE.containsKey(w.to()) && !w.reply().isEmpty(), w.id() + " goes to " + w.to()); check(!Cast.PEOPLE.get(w.to()).role().equals("househead") || !Cast.PEOPLE.get(w.to()).house().equals(h.id()), w.id() + " goes back to its own house"); }
                    else { boolean any = false; for (var i : BuiltInRegistries.ITEM) if (w.wants(new ItemStack(i))) { any = true; break; } check(any && !w.thanks().isEmpty(), w.id() + " asks for " + w.item()); }
                }
                for (long day = 0; day < 40; day++) { var a = h.today(5, day); var b = h.today(5, day + 1); check(new HashSet<>(a).size() == 3 && a.stream().noneMatch(b::contains), h.id() + " repeats its work on day " + day); }
            }

            l.setBlock(at.below(), Blocks.STONE.defaultBlockState(), 2);
            for (int x = 1; x < 5; x++) l.setBlock(at.offset(x, -1, 0), Blocks.STONE.defaultBlockState(), 2);
            p = Mock.join(l, "civic", at.getX() + .5, 300, at.getZ() + .5);
            var stage = at.east(2);
            var people = new java.util.HashMap<String, Citizen>();
            for (var c : Cast.PEOPLE.values()) if (c.city().equals("veyr")) { var z = PeopleTest.stand(l, c.slot(), c.role(), stage, 90); z.setNoAi(true); people.put(c.id(), z); made.add(z); }
            var oswin = people.get("oswin"); var nessa = people.get("nessa"); var maelis = people.get("maelis");

            // No oath without help, no house without the oath.
            say(p, oswin, "civic:oath", "civic:swear"); check(!Civic.citizen(p), "a stranger took the oath");
            say(p, nessa, "civic:house", "civic:try"); check(Civic.of(p).getStringOr("trial", "").isEmpty(), "a stranger was let into Hearth");
            // Favours give Merit: three make a citizen, five count in a day, a villager's none.
            var friend = new Persona("test_civic", "Test Person", "cheerful", "resident", "Kin", false);
            check(Civic.helped(p, new Persona(java.util.UUID.randomUUID().toString(), "V", "cheerful", "resident", "", true)) == 0, "a villager's favour counted for Veyr");
            check(Civic.helped(p, new Persona("ordel_damar", "D", "cheerful", "resident", "", false)) == 0, "a favour in Ordel counted for Veyr");
            for (int i = 0; i < 3; i++) Civic.helped(p, friend);
            check(Civic.merit(p) == Civic.OATH && Civic.trusted(p), "three favours gave " + Civic.merit(p));
            say(p, oswin, "civic:oath", "civic:swear"); check(Civic.citizen(p), "the oath was refused: " + Talk.said(p));
            check(Bonds.price(p, "nobody", 100) == 95, "a citizen pays " + Bonds.price(p, "nobody", 100));
            check(Bonds.price(p, "ordel_nobody", 100) == 100, "Veyr's citizens pay less in Ordel");
            for (int i = 0; i < 4; i++) Civic.helped(p, friend);
            check(Civic.merit(p) == 5 * Civic.FAVOUR, "seven favours in a day gave " + Civic.merit(p));
            check(Register.citizens(l.getServer(), "veyr").get(p.getUUID()) instanceof Register.Entry e && e.house().isEmpty(), "the register does not know the new citizen");

            // Every house's first task, and leaving again: not into another house the same day.
            for (String id : Houses.ALL.keySet()) {
                newDay(p); poor(p);
                var head = people.get(Civic.head(id).id()); var task = Houses.ALL.get(id).trial();
                check(say(p, head, "civic:house").startsWith("**First task:**"), id + " said " + Talk.said(p));
                say(p, head, "civic:house", "civic:try");
                if (task.carries()) { check(Civic.house(p) == null, id + " let someone in for nothing"); Talk.open(p, people.get(task.to())); }
                else { say(p, head, "civic:house", "civic:hand"); check(Civic.house(p) == null, id + " was paid with nothing"); give(p, task); say(p, head, "civic:house", "civic:hand"); check(Talk.have(p, task) == 0, id + " did not take " + task.what()); }
                check(Civic.house(p) == Cast.HOUSES.get(id) && Civic.rank(p) == 0 && Civic.title(p).equals("Member of " + Cast.HOUSES.get(id).name()), id + " did not take the player: " + Talk.said(p));
                var kind = Houses.ALL.get(id).craft();
                check(Civic.craft(p, kind) == Houses.ALL.get(id).perk()[0] && (kind.isEmpty() ? Civic.coins(p, 100) == 105 : Civic.coins(p, 100) == 100), id + " gives " + Civic.craft(p, kind));
                if (id.equals("horizon")) break;
                var other = id.equals("hearth") ? maelis : nessa;
                say(p, other, "civic:house", "civic:try"); check(Civic.of(p).getStringOr("trial", "").isEmpty(), "a member started at a second house");
                say(p, head, "civic:house", "civic:leave", "civic:gone"); check(Civic.house(p) == null, "nobody can leave " + id);
                say(p, other, "civic:house", "civic:try"); check(Civic.of(p).getStringOr("trial", "").isEmpty(), "changed houses twice in a day");
            }

            // A day in Hearth: three pieces of work, once each, nothing for nothing.
            Civic.leave(p); Civic.join(p, "hearth"); newDay(p); poor(p);
            int merit = Civic.merit(p); long coins = Money.balance(p);
            for (var w : Civic.work(p, "hearth")) {
                if (w.carries()) { say(p, nessa, "civic:house", "civic:work:" + w.id(), "civic:carry:" + w.id()); check(Civic.letter(p) == w && !Civic.done(p, w.id()), w.id() + " was not taken on"); Talk.open(p, people.get(w.to())); check(Civic.letter(p) == null, w.id() + " was not delivered"); }
                else { say(p, nessa, "civic:house", "civic:work:" + w.id(), "civic:give:" + w.id()); check(!Civic.done(p, w.id()), w.id() + " was paid for nothing"); give(p, w); say(p, nessa, "civic:house", "civic:work:" + w.id(), "civic:give:" + w.id()); }
                check(Civic.done(p, w.id()), w.id() + " did not count: " + Talk.said(p));
                int now = Civic.merit(p); say(p, nessa, "civic:house", "civic:work:" + w.id(), "civic:give:" + w.id()); check(Civic.merit(p) == now, w.id() + " counted twice");
            }
            int pay = Civic.work(p, "hearth").stream().mapToInt(Lines.Favour::coins).sum() + Civic.BONUS[0];
            check(Civic.service(Civic.of(p), "hearth") == 15 && Civic.merit(p) == merit + 15 && Money.balance(p) == coins + pay, "a day's work gave " + Civic.service(Civic.of(p), "hearth") + " Service and " + (Money.balance(p) - coins) + " copper, not " + pay);

            // Everyday deeds: real crops, only the house's own kind, and five steps a day.
            for (int i = 0; i < 100; i++) Civic.did(p, "stone");
            check(Civic.of(p).getCompoundOrEmpty("today").getIntOr("deeds", 0) == 0, "Hearth counted stone");
            var field = at.offset(0, 0, 1); l.setBlock(field.below(), Blocks.FARMLAND.defaultBlockState(), 2);
            for (int i = 0; i < 8; i++) { l.setBlock(field, Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7), 2); p.gameMode.destroyBlock(field); }
            check(Civic.service(Civic.of(p), "hearth") == 16, "eight ripe crops made " + Civic.service(Civic.of(p), "hearth") + " Service");
            for (int i = 0; i < 100; i++) Civic.did(p, "crop");
            check(Civic.service(Civic.of(p), "hearth") == 20, "deeds of a day went to " + Civic.service(Civic.of(p), "hearth"));
            // A favour for one of the house counts for the house as well.
            Civic.helped(p, nessa.who()); check(Civic.service(Civic.of(p), "hearth") == 23, "a favour for the Head gave no Service");

            // Ranks: gifts once, and better buffs that add to the ability's.
            var before = Crafts.part(p, Crafts.Kind.HARVEST);
            for (int i = 0; i < 9; i++) { newDay(p); for (var w : Civic.work(p, "hearth")) Civic.worked(p, w); }
            check(Civic.rank(p) == 2 && Civic.service(Civic.of(p), "hearth") == 158, "nine more days: rank " + Civic.rank(p) + ", " + Civic.service(Civic.of(p), "hearth"));
            check(Math.abs(Crafts.part(p, Crafts.Kind.HARVEST) - before - .2) < 1e-6, "a Steward harvests " + Crafts.part(p, Crafts.Kind.HARVEST) + ", a Member " + before);
            check(p.getInventory().countItem(eternia.building.Building.block("house_hearth_crest").asItem()) == 1, "the crest came " + p.getInventory().countItem(eternia.building.Building.block("house_hearth_crest").asItem()) + " times");
            Civic.leave(p); newDay(p); Civic.join(p, "hearth");
            check(Civic.rank(p) == 2 && p.getInventory().countItem(eternia.building.Building.block("house_hearth_crest").asItem()) == 1, "coming back gave rank " + Civic.rank(p));

            // The honour asks for Merit and for friends from outside the house.
            var thalen = people.get("thalen");
            while (Civic.merit(p) < Civic.HONOUR) { newDay(p); for (var w : Civic.work(p, "hearth")) Civic.worked(p, w); }
            Bonds.add(p, "nessa", 100); Bonds.add(p, "tansy", 100); Bonds.add(p, java.util.UUID.randomUUID().toString(), 100); Bonds.add(p, "dorin", 40); Bonds.add(p, "home1_0", 40); Bonds.add(p, "ordel_damar", 100);
            check(Civic.witnesses(p) == 2, Civic.witnesses(p) + " witnesses");
            say(p, thalen, "civic:honour"); check(!Civic.noble(p), "ennobled by their own house");
            Bonds.add(p, "marek", 40); say(p, thalen, "civic:honour");
            check(Civic.noble(p) && Civic.title(p).equals("Noble of Veyr") && Civic.house(p).id().equals("hearth"), "the honour was refused: " + Talk.said(p));

            // Kept by the world and by the player; gone with the character.
            Talk.close(p); p = Mock.again(p);
            check(Civic.noble(p) && Civic.rank(p) == 2 && Register.citizens(l.getServer(), "veyr").get(p.getUUID()) instanceof Register.Entry e && e.noble() && e.rank() == 2 && e.name().equals(Talk.you(p)), "forgotten after coming back");
            var none = new CompoundTag(); check(Civic.rank(none) == -1, "rank without a house");
            Civic.forget(p); check(!Civic.citizen(p) && Civic.house(p) == null && Bonds.points(p, "marek") == 0 && !Register.citizens(l.getServer(), "veyr").containsKey(p.getUUID()), "a new character is still a citizen");
            Bounties.esteem(p, 12); check(Civic.trusted(p), "the Guild's word counts for nothing");
            for (var next : List.of(Civic.next(p), Civic.title(p))) check(next != null, "nothing to do next");
            return "great houses OK (" + Houses.ALL.size() + " houses, " + tasks + " tasks)";
        } catch (Exception e) {
            eternia.dev.Smoke.LOG.error("great houses", e);
            return "great houses FAILED: " + e.getMessage();
        } finally {
            for (int x = 0; x < 5; x++) l.setBlock(at.offset(x, -1, 0), Blocks.AIR.defaultBlockState(), 2);
            l.setBlock(at.offset(0, 0, 1), Blocks.AIR.defaultBlockState(), 2); l.setBlock(at.offset(0, -1, 1), Blocks.AIR.defaultBlockState(), 2);
            made.forEach(Citizen::discard);
            if (p != null) { Talk.forget(p); Civic.forget(p); Mock.leave(p); }
        }
    }
}
