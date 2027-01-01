package eternia.folk;

import eternia.creature.Creatures;
import eternia.dev.Mock;
import eternia.economy.Money;
import eternia.hunt.Bounties;
import eternia.story.Plot;
import eternia.story.Story;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

/** Launch test: the words of the stories are complete, and two players play each from its first line to its reward. CI requires "story OK". */
public final class StoryTest {
    private StoryTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static void words() {
        var ids = new HashSet<String>();
        for (var t : Plot.TALES) for (var c : t.chapters()) {
            check(ids.add(c.id()) && !c.title().isEmpty() && !c.about().isEmpty() && !c.deed().isEmpty() && !c.brief().isEmpty() && c.coins() > 0, "chapter " + c.id());
            eternia.rewards.Rewards.Tier.valueOf(c.satchel());
            for (var s : c.steps()) {
                check(ids.add(s.id()) && Plot.KINDS.contains(s.kind()) && !s.goal().isEmpty() && !s.note().isEmpty(), "step " + s.id() + " is not finished");
                check(s.gives().isEmpty() || BuiltInRegistries.ITEM.getValue(Identifier.parse(s.gives())) != Items.AIR, s.id() + " gives " + s.gives());
                if (s.kind().equals("talk")) check(Cast.PEOPLE.containsKey(s.to()) && Cast.PEOPLE.get(s.to()).city().equals(c.city()) && !s.option().isEmpty() && !s.pages().isEmpty() && (s.choices().isEmpty() ? !s.done().isEmpty() && !s.reply().isEmpty() : !s.ask().isEmpty()), "talk " + s.id());
                if (s.kind().equals("fight")) check(Creatures.BEASTS.containsKey(s.foe()), s.id() + " fights " + s.foe());
                if (java.util.List.of("fight", "trail", "knock").contains(s.kind())) check(s.count() > 0 && s.count() < 31, s.id() + " counts to " + s.count());
                if (java.util.List.of("fight", "go", "knock").contains(s.kind())) check(!s.at().isEmpty(), s.id() + " is nowhere");
                if (s.kind().equals("do")) check(eternia.guide.Quest.of(s.what()) != null, s.id() + " asks for " + s.what());
            }
        }
        for (var e : Plot.ECHOES.entrySet()) {
            check(Cast.PEOPLE.containsKey(e.getKey()), "nobody is called " + e.getKey());
            for (var x : e.getValue()) check(Plot.TALES.stream().flatMap(t -> t.chapters().stream()).flatMap(c -> c.steps().stream()).anyMatch(s -> s.id().equals(x.after()) && (x.pick().isEmpty() || s.choices().stream().anyMatch(c -> c.id().equals(x.pick())))), e.getKey() + " speaks of " + x.after() + " " + x.pick());
        }
    }

    /** Two players go through the first chapter of a story. Returns the first of them, who left and came back on the way. */
    private static ServerPlayer play(ServerLevel l, Plot.Tale tale, Map<String, Citizen> made, BlockPos at, BlockPos middle, ServerPlayer p, ServerPlayer q) {
        long had = Money.balance(p); int guild = Bounties.esteem(p);

        var picks = Map.of("light", "build", "box_bottom", "tell");
        for (var s : tale.chapters().getFirst().steps()) {
            check(Story.step(p, tale) == s && (Story.place(p, tale) != null || s.kind().equals("do") && s.at().isEmpty()), "on " + Story.step(p, tale) + " instead of " + s.id());
            switch (s.kind()) {
                case "talk" -> {
                    for (var who : new ServerPlayer[] {p, q}) {
                        var c = made.get(s.to());
                        who.teleportTo(c.getX(), 300, c.getZ());
                        if (s.id().equals("flame")) { Talk.open(who, made.get("sera")); Talk.pick(who, made.get("sera").getId(), "plot:0"); check(Story.step(who, tale) == s, "Sera answered for Willa"); }
                        Talk.open(who, c);
                        for (int i = 0; i < s.pages().size(); i++) { Talk.pick(who, c.getId(), "plot:" + i); check(Talk.said(who).equals(s.pages().get(i)), s.id() + ": " + Talk.said(who)); }
                        check(Story.step(who, tale) == s && !Story.watching(who, tale), s.id() + " was over too soon");
                        if (s.choices().isEmpty()) Talk.pick(who, c.getId(), "plot:done");
                        else { Talk.pick(who, c.getId(), "plot:ask"); check(Talk.said(who).equals(s.ask()), "asked: " + Talk.said(who)); Talk.pick(who, c.getId(), "plot:pick:" + picks.get(s.id())); check(Story.pick(who, tale, s.id()).equals(picks.get(s.id())), "the answer was lost"); }
                        check(Story.step(who, tale) != s || Story.watching(who, tale), s.id() + " did not end");
                    }
                }
                case "fight" -> {
                    int beaten = 0;
                    for (int i = 0; i < 80 && Story.step(p, tale) == s && !Story.watching(p, tale); i++) {
                        Story.pass(p);
                        var foes = Story.foes(l, middle, s.id());
                        check(foes.size() <= 4, foes.size() + " foes at once");
                        if (foes.isEmpty()) continue;
                        var f = foes.getFirst(); f.setInvulnerableTime(0); f.hurtServer(l, l.damageSources().playerAttack(p), 1000);
                        check(!f.isAlive(), "the foe lives"); beaten++;
                    }
                    check(beaten == s.count(), s.id() + " took " + beaten + " instead of " + s.count());
                    // The friend beside them helped.
                    check(Story.step(q, tale) != s || Story.watching(q, tale), "the fight did not count for both");
                    p.tickCount = 0; q.tickCount = 0; Story.pass(p);
                    check(Story.foes(l, middle, s.id()).isEmpty(), "foes stayed after the fight");
                }
                case "trail" -> {
                    for (var who : new ServerPlayer[] {p, q}) for (int i = s.count() - 1; i >= 0; i--) {
                        check(Story.step(who, tale) == s && Story.count(who, tale) >= s.count() - 1 - i, "the trail ended early or forgot: " + Story.count(who, tale));
                        var spot = Story.stage.apply("spot" + i); who.teleportTo(spot.getX() + .5, 300, spot.getZ() + .5); Story.pass(who); Story.pass(who); Story.pass(who);
                    }
                    check(Story.step(q, tale) != s, "the cold spots were not enough");
                }
                case "do" -> { for (var who : new ServerPlayer[] {p, q}) { Story.pass(who); check(Story.step(who, tale) == s, s.id() + " was done by nobody"); eternia.guide.Guide.mark(who, s.what()); Story.pass(who); check(Story.step(who, tale) != s, s.id() + " was not seen"); } }
                case "go" -> { for (var who : new ServerPlayer[] {p, q}) { who.teleportTo(middle.getX() + 30.5, 300, middle.getZ() + .5); Story.pass(who); check(!Story.watching(who, tale), "arrived from far away"); who.teleportTo(middle.getX() + .5, 300, middle.getZ() + .5); Story.pass(who); check(Story.watching(who, tale), "did not arrive"); } }
                case "knock" -> {
                    for (var who : new ServerPlayer[] {p, q}) for (int i = 0; i < s.count(); i++) {
                        check(!Story.watching(who, tale) && Story.count(who, tale) == i, "knock " + i + " counted as " + Story.count(who, tale));
                        who.setShiftKeyDown(true); Story.pass(who); if (i == 0) Story.pass(who); who.setShiftKeyDown(false); Story.pass(who);
                    }
                }
                default -> throw new IllegalStateException(s.kind());
            }
            if (s == tale.chapters().getFirst().steps().getFirst()) { var back = Mock.again(p); p = back; check(Story.stepNumber(p, tale) == 1, "the story was forgotten after coming back"); }
            for (var who : new ServerPlayer[] {p, q}) for (int i = 0; i < 20 && Story.watching(who, tale); i++) Story.pass(who);
            check(!Story.watching(p, tale) && !Story.watching(q, tale), "the scene of " + s.id() + " never ends");
        }
        check(Story.chapterNumber(p, tale) == 1 && Story.chapterNumber(q, tale) == 1 && !Story.begun(p, tale), "the chapter did not end");
        check(Money.balance(p) >= had + tale.chapters().getFirst().coins() && Bounties.esteem(p) == guild + tale.chapters().getFirst().guild(), "paid " + (Money.balance(p) - had) + " and " + (Bounties.esteem(p) - guild));
        return p;
    }

    public static String test(ServerLevel l) {
        ServerPlayer p = null, q = null;
        var made = new HashMap<String, Citizen>();
        var at = l.getRespawnData().pos().atY(300); var middle = at.east(4);
        try {
            words();
            PeopleTest.floor(l, at, true);
            Story.stage = what -> what.startsWith("spot") ? at.east((what.charAt(4) - '0') * 2).offset(0, 0, (what.charAt(4) - '0') % 2 * 6 - 3) : middle;
            p = Mock.join(l, "story", at.getX() + .5, 300, at.getZ() + .5);
            q = Mock.join(l, "story_two", at.getX() + 1.5, 300, at.getZ() + .5);
            for (var t : Plot.TALES) for (var s : t.chapters().getFirst().steps()) if (s.kind().equals("talk")) made.computeIfAbsent(s.to(), id -> PeopleTest.stand(l, Cast.PEOPLE.get(id).slot(), Cast.PEOPLE.get(id).role(), at.east(1 + made.size() % 10).offset(0, 0, made.size() / 10), 90));
            var tale = Plot.MAIN;
            check(Story.step(p, tale) == null && !Story.targets(p).contains("garran"), "a story before it began");
            Talk.open(p, made.get("garran")); Talk.pick(p, made.get("garran").getId(), "plot:0");
            check(Story.stepNumber(p, tale) == 0 && !Story.begun(p, tale), "a page that was not there began the story");
            Story.way(p); Story.way(q);
            check(Story.begun(p, tale) && Story.targets(p).contains("garran"), "the story did not begin");
            int steps = 0;
            for (var t : Plot.TALES) {
                var back = play(l, t, made, at, middle, p, q); p = back; steps += t.chapters().getFirst().steps().size();
                if (t != Plot.TALES.getLast()) check(Story.chapterNumber(p, Plot.TALES.getLast()) == 0 && Story.stepNumber(p, Plot.TALES.getLast()) == 0, "one story moved the other");
            }
            // The lantern stays with its owner, and Garran makes another only for somebody who has none.
            var light = new net.minecraft.world.item.ItemStack(Story.LIGHT.get());
            check(p.getInventory().contains(light) && eternia.soulbind.Soulbound.is(light), "no lantern");
            var garran = made.get("garran"); p.teleportTo(garran.getX(), 300, garran.getZ());
            for (int i = 0; i < 2; i++) {
                Talk.open(p, garran); Talk.pick(p, garran.getId(), "plot:light");
                check(p.getInventory().countItem(Story.LIGHT.get()) == 1, "has " + p.getInventory().countItem(Story.LIGHT.get()) + " lanterns");
                if (i == 0) p.getInventory().clearOrCountMatchingItems(s -> s.is(Story.LIGHT.get()), false, 1, p.inventoryMenu.getCraftSlots());
            }
            // Whoever is hurt while the lantern is held up stays where they are.
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, light); p.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
            light.getItem().onUseTick(l, p, light, 60); check(p.isUsingItem(), "the lantern went out by itself");
            p.hurtTime = 5; light.getItem().onUseTick(l, p, light, 56); p.hurtTime = 0;
            check(!p.isUsingItem() && eternia.story.Homelight.refusal(p) != null, "a bitten player went home");
            // A bite a day, and the loaf is still there.
            var loaf = new net.minecraft.world.item.ItemStack(Story.LOAF.get()); var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
            p.getFoodData().setFoodLevel(5); p.setItemInHand(hand, loaf);
            check(loaf.use(l, p, hand).consumesAction(), "the loaf cannot be eaten"); p.stopUsingItem();
            var rest = loaf.finishUsingItem(l, p); p.setItemInHand(hand, rest);
            check(rest.getCount() == 1 && p.getFoodData().getFoodLevel() == 15 && !rest.use(l, p, hand).consumesAction(), "the loaf left " + rest + " and food " + p.getFoodData().getFoodLevel());
            check(Story.echo(p, "sera").contains("cherries") && Story.echo(p, "garran").contains("roof") && Story.echo(p, "marek") == null && Story.echo(p, "rysa").contains("April"), "nobody remembers");
            Story.forget(p);
            check(Story.chapterNumber(p, tale) == 0 && Story.echo(p, "sera") == null, "a new character remembers the old story");
            return "story OK (" + Plot.TALES.size() + " stories, " + steps + " steps, played by two)";
        } catch (Exception e) {
            eternia.dev.Smoke.LOG.error("story", e);
            return "story FAILED: " + e.getMessage();
        } finally {
            Story.stage = null;
            PeopleTest.floor(l, at, false);   // later tests need the open sky
            made.values().forEach(Citizen::discard);
            for (var x : l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(at).inflate(30), e -> !(e instanceof ServerPlayer))) x.discard();
            if (p != null) { Talk.forget(p); Mock.leave(p); }
            if (q != null) { Talk.forget(q); Mock.leave(q); }
        }
    }
}
