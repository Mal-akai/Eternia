package eternia.admin;

import eternia.dev.Mock;
import eternia.economy.Money;
import eternia.folk.MadeFolk;
import eternia.hunt.Bounties;
import eternia.maker.Made;
import eternia.maker.Pack;
import eternia.maker.Quests;
import eternia.maker.Things;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Launch test: an operator makes a character, a quest with every kind of step, a special item and a treasure hunt with the panel's own buttons, and two players do them. */
public final class StoryToolsTest {
    private StoryToolsTest() {}
    private static final List<String> BAD = new ArrayList<>();
    private static void check(boolean ok, String what) { if (!ok) BAD.add(what); }
    private static String page;
    /** Clicks a button and goes where it leads. */
    private static String make(ServerPlayer op, String what) {
        String said = StoryPages.run(op, what); page = StoryPages.next(op, page);
        check(!said.startsWith("!"), "\"" + what + "\" said " + said); return said;
    }
    private static int has(ServerPlayer p, net.minecraft.world.item.Item item) { return p.getInventory().countItem(item); }
    private static void stand(ServerPlayer p, double x, double y, double z) { p.teleportTo(p.level(), x, y, z, java.util.Set.of(), 0, 0, true); p.setOnGround(true); }
    /** Every button of a page does something, and every link leads to a page that is there. */
    private static void buttons(ServerPlayer op, String at) {
        var shown = Panel.page(op, at, Component.empty(), true); check(shown.page().equals(at), at + " leads to " + shown.page());
        for (var r : shown.rows()) {
            if (r.command().startsWith("admin page ")) { String to = r.command().substring(11); check(Panel.page(op, to, Component.empty(), true).page().equals(to), at + " has a button to nowhere: " + to); }
            else if ((r.flags() & PanelNet.HEAD) == 0) check(r.command().startsWith("admin make ") && r.command().length() < 200, at + " has a button that does nothing: " + r.command());
            check(r.text().length() <= r.most() || (r.flags() & PanelNet.WRITE) == 0, at + ": too much is written in " + r.name());
        }
    }

    public static String test(ServerLevel l) {
        BAD.clear(); page = "stories";
        var s = l.getServer(); var made = Made.of(s); var spawn = l.getRespawnData().pos(); var o = new BlockPos(spawn.getX(), 230, spawn.getZ());
        for (var at : BlockPos.betweenClosed(o.offset(-24, -1, -12), o.offset(24, -1, 12))) l.setBlock(at, Blocks.STONE.defaultBlockState(), 2);
        var op = Mock.join(l, "maker", o.getX() + .5, o.getY(), o.getZ() + .5); var bob = Mock.join(l, "seeker", o.getX() + 3.5, o.getY(), o.getZ() + .5); var amy = Mock.join(l, "rival", o.getX() + 4.5, o.getY(), o.getZ() + .5);
        var old = l.getDifficulty(); var before = new ArrayList<String>(); for (String k : List.of(Made.PEOPLE, Made.QUESTS, Made.THINGS)) before.addAll(made.ids(k));
        try {
            s.setDifficulty(Difficulty.NORMAL, true); for (var p : List.of(op, bob, amy)) { p.getInventory().clearContent(); eternia.artisans.PlayerPoints.journal(p); }
            s.getPlayerList().deop(bob.nameAndId()); s.getCommands().performPrefixedCommand(bob.createCommandSourceStack(), "admin make char new"); check(made.ids(Made.PEOPLE).size() + made.ids(Made.QUESTS).size() + made.ids(Made.THINGS).size() == before.size(), "a player can make characters");

            // A character: words, looks, and a body that comes back.
            make(op, "char new"); String who = page.substring(5); buttons(op, page);
            make(op, "char " + who + " name Old Maren"); make(op, "char " + who + " title Keeper of the Well"); make(op, "char " + who + " hello Mind the step, {you}.");
            make(op, "char " + who + " ask 0 What is down there?"); make(op, "char " + who + " say 0 Water. **Mostly.**"); make(op, "char " + who + " suit 4"); make(op, "char " + who + " size");
            for (String x : List.of("hair", "colour", "beard", "skin", "eyes", "dye", "ears")) make(op, "char " + who + " part " + x);
            eternia.folk.Citizen body = MadeFolk.body(s, who); check(body != null && body.getName().getString().equals("Old Maren, Keeper of the Well") && eternia.folk.Look.of(body.look()).suit() == 4 && body.getScale() > 1.1, "Old Maren looks wrong");
            for (String x : List.of("look/", "clothes/")) buttons(op, x + who);
            check(MadeFolk.talk(bob, who).equals("Mind the step, mock_seeker."), "she said " + MadeFolk.talk(bob, who)); check(MadeFolk.answer(bob, who, "topic:0").equals("Water. **Mostly.**"), "the question has no answer");
            l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(body.blockPosition()), 1); body.discard(); MadeFolk.look(s); var again = MadeFolk.body(s, who); check(again != null && again != body, "she did not come back");

            // A special item, and the same one again after a change.
            op.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_HELMET)); make(op, "thing new"); String crown = page.substring(6); buttons(op, page);
            make(op, "thing " + crown + " name Crown of the Deep"); make(op, "thing " + crown + " lore It still drips, seventy years after they pulled it out of the water."); make(op, "thing " + crown + " tough"); make(op, "thing " + crown + " power health"); make(op, "thing " + crown + " power health"); make(op, "thing " + crown + " power luck");
            var one = Things.make(s, crown, 1); check(one.getHoverName().getString().equals("Crown of the Deep") && one.has(DataComponents.UNBREAKABLE) && one.get(DataComponents.LORE).lines().size() == 2, "the crown is " + one);
            double health = bob.getAttributeValue(Attributes.MAX_HEALTH), armor = one.get(DataComponents.ATTRIBUTE_MODIFIERS).compute(Attributes.ARMOR, 0, net.minecraft.world.entity.EquipmentSlot.HEAD); check(armor == 2, "the crown lost its armour: " + armor);
            bob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, one.copy()); bob.doTick(); check(bob.getAttributeValue(Attributes.MAX_HEALTH) > health, "the crown gives no health"); bob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY); bob.doTick();
            check(Made.fits(one, Things.make(s, crown, 1)) && !Made.fits(one, new ItemStack(Items.GOLDEN_HELMET)) && !Made.fits(new ItemStack(Items.GOLDEN_HELMET), one), "the crown is mistaken for a helmet");

            // A quest with one of each kind.
            make(op, "quest new " + who); String quest = page.substring(6); buttons(op, page); String c = "quest " + quest + " ";
            check(StoryPages.run(op, c + "open").startsWith("!"), "an empty quest could be opened");
            make(op, c + "title The dry well"); make(op, c + "about The well is dry. Will you look?"); make(op, c + "coins 120"); make(op, c + "guild 2"); make(op, "item quest " + quest + " reward " + crown);
            var ids = new ArrayList<String>();
            for (String kind : Made.KINDS) { stand(op, o.getX() + (kind.equals("go") ? 20.5 : kind.equals("search") ? -19.5 : .5), o.getY(), o.getZ() + .5); make(op, "step new " + quest + " " + kind); check(page.startsWith("step/" + quest), kind + " led to " + page); ids.add(page.substring(page.lastIndexOf('/') + 1)); buttons(op, page); }
            check(made.missing(made.quest(quest)) != null && StoryPages.run(op, c + "open").startsWith("!"), "a quest that lacks things could be opened");
            String talk = "step " + quest + " " + ids.get(0) + " ", bring = "step " + quest + " " + ids.get(1) + " ", fight = "step " + quest + " " + ids.get(2) + " ", look = "step " + quest + " " + ids.get(4) + " ";
            make(op, talk + "say 0 It was full yesterday."); make(op, talk + "say 1 Today it is **dry**."); make(op, talk + "answer I'll look"); make(op, talk + "after Be careful.");
            op.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3)); make(op, "item step " + quest + " " + ids.get(1) + " want held"); make(op, bring + "goal Bring her lunch.");
            make(op, fight + "foe minecraft:zombie"); make(op, fight + "count 2"); make(op, look + "goal Where the wall has no shadow."); op.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.TRIPWIRE_HOOK)); make(op, "item step " + quest + " " + ids.get(4) + " give held");
            for (String x : List.of("quest/" + quest, "giver/" + quest, "hand/" + quest, "who/" + quest + "/" + ids.get(0), "foe/" + quest + "/" + ids.get(2), "item/quest/" + quest + "/reward", "item/step/" + quest + "/" + ids.get(1) + "/want", "item/char/" + who + "/hand", "stories")) buttons(op, x);
            make(op, fight + "down"); make(op, fight + "up"); stand(op, o.getX() + .5, o.getY(), o.getZ() + 9.5);
            check(Quests.offers(bob, who).isEmpty(), "a closed quest is offered"); make(op, c + "open"); check(Quests.offers(bob, who).equals(List.of(quest)), "an open quest is not offered");

            Quests.tick(bob); bob.tickCount = 0; Quests.tick(bob); check(Quests.marked(bob, who), "no ! over her");
            stand(bob, o.getX() + 2.5, o.getY(), o.getZ() + .5); MadeFolk.talk(bob, who); MadeFolk.answer(bob, who, "quest:offer:" + quest); MadeFolk.answer(bob, who, "quest:take:" + quest); check(Quests.running(bob).equals(List.of(quest)), "Bob is not on the quest");
            check(MadeFolk.answer(bob, who, "quest:say:" + quest + ":0").equals("It was full yesterday.") && MadeFolk.answer(bob, who, "quest:say:" + quest + ":1").equals("Today it is **dry**."), "she tells it wrong"); check(MadeFolk.answer(bob, who, "quest:done:" + quest).equals("Be careful."), "no last words");
            check(step(bob, quest).equals("bring"), "after the talk: " + step(bob, quest));
            bob.getInventory().add(new ItemStack(Items.BREAD, 2)); MadeFolk.talk(bob, who); MadeFolk.answer(bob, who, "quest:say:" + quest + ":0"); MadeFolk.answer(bob, who, "quest:done:" + quest); check(step(bob, quest).equals("bring") && has(bob, Items.BREAD) == 2, "two loaves were enough");
            bob.getInventory().add(new ItemStack(Items.BREAD, 2)); MadeFolk.talk(bob, who); MadeFolk.answer(bob, who, "quest:say:" + quest + ":0"); MadeFolk.answer(bob, who, "quest:done:" + quest); check(step(bob, quest).equals("fight") && has(bob, Items.BREAD) == 1, "three loaves were not taken");

            // Leaves in the middle, and comes back to the same step. The creatures come, and only they count.
            bob = Mock.again(bob); check(step(bob, quest).equals("fight"), "Bob forgot his quest");
            var place = Made.steps(made.quest(quest)).get(2);
            for (int i = 0; i < 2; i++) { Quests.fights(s); var foes = Quests.foes(l, place); check(!foes.isEmpty(), "no creature came"); if (!foes.isEmpty()) foes.getFirst().kill(l); }
            check(step(bob, quest).equals("go"), "after the fight: " + step(bob, quest)); Quests.tick(bob); check(step(bob, quest).equals("go"), "was there without going");
            stand(bob, o.getX() + 19.5, o.getY(), o.getZ() + .5); Quests.tick(bob); check(step(bob, quest).equals("search"), "after going: " + step(bob, quest));
            stand(bob, o.getX() - 19.5, o.getY(), o.getZ() + .5); for (int i = 0; i < 5; i++) Quests.tick(bob); check(step(bob, quest).equals("search"), "found it without searching");
            long had = Money.balance(bob); int guild = Bounties.esteem(bob); bob.setShiftKeyDown(true); for (int i = 0; i < 3; i++) Quests.tick(bob); bob.setShiftKeyDown(false);
            check(Quests.running(bob).isEmpty() && has(bob, Items.TRIPWIRE_HOOK) == 1, "did not find it"); check(Money.balance(bob) - had == 120 && Bounties.esteem(bob) - guild == 2, "paid " + (Money.balance(bob) - had)); check(bob.getInventory().hasAnyMatching(x -> Things.id(x).equals(crown)), "no crown");
            check(Quests.offers(bob, who).isEmpty(), "once is not once"); make(op, c + "round"); check(Quests.offers(bob, who).size() == 1, "a new round changed nothing");

            // A step is taken out while somebody is on it.
            Quests.start(amy, quest); make(op, talk + "remove"); Quests.tick(amy); check(step(amy, quest).equals("bring"), "Amy is on " + step(amy, quest)); make(op, c + "skip mock_rival"); check(step(amy, quest).equals("fight"), "the staff could not help Amy"); Quests.drop(amy, quest);

            // A treasure hunt: both look, the first one wins.
            stand(op, o.getX() + 10.5, o.getY(), o.getZ() + 6.5); make(op, "quest hunt"); String hunt = page.substring(6); buttons(op, page);
            s.getCommands().performPrefixedCommand(bob.createCommandSourceStack(), "quest join " + hunt); check(Quests.running(bob).isEmpty(), "joined a closed hunt"); make(op, "quest " + hunt + " invite");
            for (var p : List.of(bob, amy)) { s.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "quest join " + hunt); check(Quests.running(p).equals(List.of(hunt)), "can't join the hunt"); Quests.way(p, hunt); }
            stand(amy, o.getX() + 10.5, o.getY(), o.getZ() + 6.5); amy.setShiftKeyDown(true); for (int i = 0; i < 3; i++) Quests.tick(amy); amy.setShiftKeyDown(false);
            Quests.tick(bob); check(Quests.running(amy).isEmpty() && Quests.running(bob).isEmpty() && Quests.over(made.quest(hunt)), "two winners"); check(Quests.barred(bob, hunt) != null, "the hunt goes on");

            // Two hunts at once: both can be dug up, one after the other.
            var hunts = new ArrayList<String>();
            for (int i = 0; i < 2; i++) { stand(op, o.getX() + 10.5 - i * 8, o.getY(), o.getZ() + 6.5); make(op, "quest hunt"); hunts.add(page.substring(6)); make(op, "quest " + hunts.get(i) + " open"); Quests.start(bob, hunts.get(i)); }
            check(Quests.running(bob).containsAll(hunts), "can't be on two hunts"); bob.setShiftKeyDown(true);
            for (int i = 0; i < 2; i++) { stand(bob, o.getX() + 10.5 - i * 8, o.getY(), o.getZ() + 6.5); for (int n = 0; n < 3; n++) Quests.tick(bob); check(!Quests.running(bob).contains(hunts.get(i)), "could not dig up hunt " + (i + 1) + " of two"); }
            bob.setShiftKeyDown(false);

            // Two fight side by side and only the first may win: it is the one who struck the last blow.
            stand(op, o.getX() + .5, o.getY(), o.getZ() + 9.5); make(op, "quest new " + who); String race = page.substring(6); make(op, "quest " + race + " title The last rat"); make(op, "quest " + race + " winners");
            make(op, "step new " + race + " fight"); String rat = "step " + race + " " + page.substring(page.lastIndexOf('/') + 1) + " "; make(op, rat + "foe minecraft:zombie"); make(op, rat + "count 1"); make(op, "quest " + race + " open");
            for (var p : List.of(bob, amy)) { stand(p, o.getX() + 2.5, o.getY(), o.getZ() + 9.5); Quests.start(p, race); }
            Quests.fights(s); var rats = Quests.foes(l, Made.steps(made.quest(race)).getFirst()); check(!rats.isEmpty(), "no rat came");
            if (!rats.isEmpty()) rats.getFirst().hurtServer(l, l.damageSources().playerAttack(amy), 9999);
            var won = made.quest(race).getCompoundOrEmpty("done").keySet(); check(won.equals(java.util.Set.of(amy.getStringUUID())), "a shared fight has the wrong winner: " + won); check(Quests.running(bob).isEmpty() && Quests.running(amy).isEmpty(), "the race goes on");

            // Whoever falls in a fight has a part in it while the others go on, and gets the prize with their hands free.
            stand(op, o.getX() + .5, o.getY(), o.getZ() + 9.5); make(op, "quest new " + who); String wall = page.substring(6); make(op, "quest " + wall + " title The wall"); make(op, "quest " + wall + " coins 7");
            make(op, "step new " + wall + " fight"); String foe = "step " + wall + " " + page.substring(page.lastIndexOf('/') + 1) + " "; make(op, foe + "foe minecraft:zombie"); make(op, foe + "count 1"); make(op, "quest " + wall + " open");
            for (var p : List.of(bob, amy)) { stand(p, o.getX() + 2.5, o.getY(), o.getZ() + 9.5); Quests.start(p, wall); }
            Quests.fights(s); var wave = Quests.foes(l, Made.steps(made.quest(wall)).getFirst()); check(!wave.isEmpty(), "nothing came to the wall");
            if (!wave.isEmpty()) {
                check(eternia.progress.Awakened.rank(wave.getFirst()) < 0, "a quest sent a " + wave.getFirst().getName().getString());
                bob.setInvulnerableTime(0); bob.damageCooldownTime = 0; bob.hurtServer(l, l.damageSources().genericKill(), 9999); check(!bob.isAlive(), "Bob did not fall"); bob.setPos(o.getX() + 200, o.getY(), o.getZ());
                wave.getFirst().hurtServer(l, l.damageSources().playerAttack(amy), 9999); check(Quests.running(amy).isEmpty() && Quests.running(bob).contains(wall), "the wall fell wrong");
                bob.setHealth(bob.getMaxHealth()); Quests.tick(bob); check(Quests.running(bob).isEmpty() && made.quest(wall).getCompoundOrEmpty("done").keySet().contains(bob.getStringUUID()), "Bob fell for nothing");
            }

            pack(op, amy, o);

            // Gone is gone.
            make(op, "char " + who + " remove"); check(MadeFolk.body(s, who) == null && made.missing(made.quest(quest)) != null, "she is still there"); MadeFolk.look(s);
            Quests.start(amy, quest); check(Quests.views(amy).stream().anyMatch(v -> v.goal().contains("being changed")), "Amy is sent to nobody"); Quests.drop(amy, quest);
            check(StoryPages.run(op, "char 99999 name x").startsWith("!") && StoryPages.run(op, "nonsense").startsWith("!") && StoryPages.run(op, "step " + quest).startsWith("!"), "nonsense was accepted");
        } catch (Exception e) { BAD.add(e.toString()); org.slf4j.LoggerFactory.getLogger("EterniaAdmin").error("story tools test", e); }
        finally {
            for (String k : List.of(Made.PEOPLE, Made.QUESTS, Made.THINGS)) for (String id : made.ids(k)) if (!before.contains(id)) { if (k.equals(Made.PEOPLE) && MadeFolk.body(s, id) instanceof eternia.folk.Citizen c) c.discard(); made.remove(k, id); }
            s.setDifficulty(old, true); for (var p : List.of(op, bob, amy)) { MadeFolk.hush(p); Mock.leave(p); }
            for (var at : BlockPos.betweenClosed(o.offset(-24, -1, -12), o.offset(24, -1, 12))) l.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(o).inflate(40, 20, 30), x -> !(x instanceof ServerPlayer))) e.discard();
        }
        return "story tools " + (BAD.isEmpty() ? "OK" : "FAILED: " + String.join("; ", BAD));
    }
    /** The starter pack: everything in it can be added, fits the boxes, starts closed, can be played to the end, and goes away again. */
    private static void pack(ServerPlayer op, ServerPlayer amy, BlockPos o) {
        var l = op.level(); var s = l.getServer(); var made = Made.of(s); BAD.addAll(Pack.wrong());
        var far = List.copyOf(BlockPos.betweenClosedStream(o.offset(-52, -1, -52), o.offset(52, -1, 52)).map(BlockPos::immutable).filter(q -> l.getBlockState(q).isAir()).toList());
        for (var q : far) l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
        try {
            stand(op, o.getX() + .5, o.getY(), o.getZ() + .5); buttons(op, "pack");
            for (String t : Pack.THINGS.keySet()) { make(op, "pack thing " + t); String id = page.substring(6); buttons(op, page); check(Things.make(s, id, 1).getHoverName().getString().equals(Pack.THINGS.get(t).getStringOr("name", "")), t + " has no name"); make(op, "pack thing " + t); check(page.equals("thing/" + id), t + " is there twice"); }
            for (var h : Pack.HUNTS) {
                int people = made.ids(Made.PEOPLE).size(), things = made.ids(Made.THINGS).size();
                if (h.veyr()) { check(StoryPages.run(op, "pack hunt " + h.id()).startsWith("!") && made.ids(Made.PEOPLE).size() == people, h.id() + " without a Veyr"); continue; }
                make(op, "pack hunt " + h.id()); String id = page.substring(6); var q = made.quest(id); buttons(op, page); check(things == made.ids(Made.THINGS).size(), h.id() + " made its items again");
                check(made.missing(q) == null, h.id() + ": " + made.missing(q)); check(!q.getBooleanOr("open", false) && Quests.barred(amy, id) != null && Quests.running(amy).isEmpty(), h.id() + " started by itself");
                for (String c : Made.words(q, "cast")) { buttons(op, "char/" + c); check(MadeFolk.body(s, c) != null, h.id() + ": nobody came"); }
                for (var t : Made.steps(q)) { buttons(op, "step/" + id + "/" + t.getIntOr("id", 0)); check(!t.toString().contains("{way}") && !t.toString().contains("{next}"), h.id() + " does not say the way"); }
                make(op, "quest " + id + " open"); Quests.start(amy, id); for (var t : Made.steps(q)) Quests.finish(amy, id, t.getIntOr("id", 0));
                String prize = Made.tags(q, "reward").getFirst().getStringOr("thing", "?"); check(Quests.running(amy).isEmpty() && amy.getInventory().hasAnyMatching(x -> Things.id(x).equals(prize)), h.id() + " has no prize");
                make(op, "quest " + id + " remove"); check(made.ids(Made.PEOPLE).size() == people, h.id() + " left somebody behind");
            }
        } finally { for (var q : far) l.setBlock(q, Blocks.AIR.defaultBlockState(), 2); }
    }
    private static String step(ServerPlayer p, String quest) { var t = Quests.step(p, quest); return t == null ? "nothing" : t.getStringOr("kind", ""); }
}
