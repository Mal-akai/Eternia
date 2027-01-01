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

/** Launch test: the words of the main story are complete, and two players play chapter 1 from its first line to its reward. CI requires "story OK". */
public final class StoryTest {
    private StoryTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static void words() {
        var ids = new HashSet<String>();
        for (var c : Plot.CHAPTERS) {
            check(ids.add(c.id()) && !c.title().isEmpty() && !c.about().isEmpty() && c.coins() > 0, "chapter " + c.id());
            eternia.rewards.Rewards.Tier.valueOf(c.satchel());
            for (var s : c.steps()) {
                check(ids.add(s.id()) && Plot.KINDS.contains(s.kind()) && !s.goal().isEmpty() && !s.note().isEmpty(), "step " + s.id() + " is not finished");
                check(s.gives().isEmpty() || BuiltInRegistries.ITEM.getValue(Identifier.parse(s.gives())) != Items.AIR, s.id() + " gives " + s.gives());
                if (s.kind().equals("talk")) check(Cast.PEOPLE.containsKey(s.to()) && Cast.PEOPLE.get(s.to()).city().equals("veyr") && !s.option().isEmpty() && !s.pages().isEmpty() && (s.choices().isEmpty() ? !s.done().isEmpty() && !s.reply().isEmpty() : !s.ask().isEmpty()), "talk " + s.id());
                if (s.kind().equals("fight")) check(Creatures.BEASTS.containsKey(s.foe()), s.id() + " fights " + s.foe());
                if (java.util.List.of("fight", "trail", "knock").contains(s.kind())) check(s.count() > 0 && s.count() < 31, s.id() + " counts to " + s.count());
                if (java.util.List.of("fight", "go", "knock").contains(s.kind())) check(!s.at().isEmpty(), s.id() + " is nowhere");
            }
        }
        for (var e : Plot.ECHOES.entrySet()) {
            check(Cast.PEOPLE.containsKey(e.getKey()), "nobody is called " + e.getKey());
            for (var x : e.getValue()) check(Plot.CHAPTERS.stream().flatMap(c -> c.steps().stream()).anyMatch(s -> s.id().equals(x.after()) && (x.pick().isEmpty() || s.choices().stream().anyMatch(c -> c.id().equals(x.pick())))), e.getKey() + " speaks of " + x.after() + " " + x.pick());
        }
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
            for (var s : Plot.CHAPTERS.getFirst().steps()) if (s.kind().equals("talk")) made.computeIfAbsent(s.to(), id -> PeopleTest.stand(l, Cast.PEOPLE.get(id).slot(), Cast.PEOPLE.get(id).role(), at.east(1 + made.size()), 90));
            check(Story.step(p) == null && Story.target(p).isEmpty(), "a story before it began");
            Talk.open(p, made.get("willa")); Talk.pick(p, made.get("willa").getId(), "plot:0");
            check(Story.stepNumber(p) == 0 && !Story.begun(p), "a page that was not there began the story");
            Story.way(p); Story.way(q);
            check(Story.begun(p) && Story.target(p).equals("willa"), "the story did not begin");
            long had = Money.balance(p); int guild = Bounties.esteem(p);

            var picks = Map.of("sera", "quiet", "king", "lonely");
            for (var s : Plot.CHAPTERS.getFirst().steps()) {
                check(Story.step(p) == s && Story.place(p) != null, "on " + Story.step(p) + " instead of " + s.id());
                switch (s.kind()) {
                    case "talk" -> {
                        for (var who : new ServerPlayer[] {p, q}) {
                            var c = made.get(s.to());
                            if (s.id().equals("warm_rose")) { Talk.open(who, made.get("sera")); Talk.pick(who, made.get("sera").getId(), "plot:0"); check(Story.step(who) == s, "Sera answered for Willa"); }
                            Talk.open(who, c);
                            for (int i = 0; i < s.pages().size(); i++) { Talk.pick(who, c.getId(), "plot:" + i); check(Talk.said(who).equals(s.pages().get(i)), s.id() + ": " + Talk.said(who)); }
                            check(Story.step(who) == s && !Story.watching(who), s.id() + " was over too soon");
                            if (s.choices().isEmpty()) Talk.pick(who, c.getId(), "plot:done");
                            else { Talk.pick(who, c.getId(), "plot:ask"); check(Talk.said(who).equals(s.ask()), "asked: " + Talk.said(who)); Talk.pick(who, c.getId(), "plot:pick:" + picks.get(s.id())); check(Story.pick(who, s.id()).equals(picks.get(s.id())), "the answer was lost"); }
                            check(Story.step(who) != s || Story.watching(who), s.id() + " did not end");
                        }
                    }
                    case "fight" -> {
                        int beaten = 0;
                        for (int i = 0; i < 80 && Story.step(p) == s && !Story.watching(p); i++) {
                            Story.pass(p);
                            var foes = Story.foes(l, middle, s.id());
                            check(foes.size() <= 4, foes.size() + " foes at once");
                            if (foes.isEmpty()) continue;
                            var f = foes.getFirst(); f.setInvulnerableTime(0); f.hurtServer(l, l.damageSources().playerAttack(p), 1000);
                            check(!f.isAlive(), "the foe lives"); beaten++;
                        }
                        check(beaten == s.count(), s.id() + " took " + beaten + " instead of " + s.count());
                        // The friend beside them helped.
                        check(Story.step(q) != s || Story.watching(q), "the fight did not count for both");
                        p.tickCount = 0; q.tickCount = 0; Story.pass(p);
                        check(Story.foes(l, middle, s.id()).isEmpty(), "foes stayed after the fight");
                    }
                    case "trail" -> {
                        for (var who : new ServerPlayer[] {p, q}) for (int i = s.count() - 1; i >= 0; i--) {
                            check(Story.step(who) == s && Story.count(who) >= s.count() - 1 - i, "the trail ended early or forgot: " + Story.count(who));
                            var spot = Story.stage.apply("spot" + i); who.teleportTo(spot.getX() + .5, 300, spot.getZ() + .5); Story.pass(who); Story.pass(who); Story.pass(who);
                        }
                        check(Story.step(q) != s, "the cold spots were not enough");
                    }
                    case "go" -> { for (var who : new ServerPlayer[] {p, q}) { who.teleportTo(middle.getX() + 30.5, 300, middle.getZ() + .5); Story.pass(who); check(!Story.watching(who), "arrived from far away"); who.teleportTo(middle.getX() + .5, 300, middle.getZ() + .5); Story.pass(who); check(Story.watching(who), "did not arrive"); } }
                    case "knock" -> {
                        for (var who : new ServerPlayer[] {p, q}) for (int i = 0; i < s.count(); i++) {
                            check(!Story.watching(who) && Story.count(who) == i, "knock " + i + " counted as " + Story.count(who));
                            who.setShiftKeyDown(true); Story.pass(who); if (i == 0) Story.pass(who); who.setShiftKeyDown(false); Story.pass(who);
                        }
                    }
                    default -> throw new IllegalStateException(s.kind());
                }
                if (s.id().equals("roses")) { var back = Mock.again(p); p = back; check(Story.stepNumber(p) == 1, "the story was forgotten after coming back"); }
                for (var who : new ServerPlayer[] {p, q}) for (int i = 0; i < 20 && Story.watching(who); i++) Story.pass(who);
                check(!Story.watching(p) && !Story.watching(q), "the scene of " + s.id() + " never ends");
            }
            check(Story.chapterNumber(p) == 1 && Story.chapterNumber(q) == 1 && !Story.begun(p), "the chapter did not end");
            check(Money.balance(p) >= had + Plot.CHAPTERS.getFirst().coins() && Bounties.esteem(p) == guild + Plot.CHAPTERS.getFirst().guild(), "paid " + (Money.balance(p) - had) + " and " + (Bounties.esteem(p) - guild));
            check(p.getInventory().contains(new net.minecraft.world.item.ItemStack(Story.ROSE.get())), "no rose");
            check(Story.echo(p, "sera").contains("cat") && Story.echo(p, "ilyan").contains("drains") && Story.echo(p, "marek") == null, "nobody remembers");
            Story.forget(p);
            check(Story.chapterNumber(p) == 0 && Story.echo(p, "sera") == null, "a new character remembers the old story");
            return "story OK (" + Plot.CHAPTERS.size() + " chapter, " + Plot.CHAPTERS.stream().mapToInt(c -> c.steps().size()).sum() + " steps, played by two)";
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
