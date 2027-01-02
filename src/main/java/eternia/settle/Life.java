package eternia.settle;

import eternia.text.Voice;
import eternia.folk.Citizen;
import eternia.world.Loaded;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * What a settlement does by itself: gather, eat, grow, grumble, fall apart. It lives while its founder or a friend is
 * playing, wherever they are, and stands still when nobody is. So nobody comes back to a ruin they never saw coming.
 */
final class Life {
    private Life() {}

    static void tick(ServerLevel l) {
        long now = l.getGameTime();
        for (var s : List.copyOf(Settlements.of(l).all)) {
            boolean second = (now + s.id * 7L) % 20 == 0;
            if (second) keep(l, s);
            if (s.ruined) { if (second) ruin(l, s); continue; }
            boolean awake = players(l, s).stream().findAny().isPresent();
            if (Perils.now(s) == null) Crew.tick(l, s, awake ? 1 : 0);
            if (second) { if (awake) { second(l, s); Perils.second(l, s); Guards.second(l, s); } Settlers.tend(l, s); Trophies.show(l, s); Settlements.of(l).setDirty(); }
            if (now % 30 == 0) watch(l, s);
        }
    }
    /** Puts the banner and the store back where a bomb or a spell took them away: without a banner nobody could claim a ruin. */
    static void keep(ServerLevel l, Settlement s) {
        if (near(l, s) && !l.getBlockState(s.banner).is(Settle.BANNER.get())) l.setBlock(s.banner, Settle.BANNER.get().defaultBlockState(), Block.UPDATE_ALL);
        for (var x : s.sites) if (x.done && x.plan.equals("store") && Loaded.column(l, x.at)) for (var c : s.plan(x).cells()) if (c.state().is(Settle.STORE.get())) { var at = x.world(c.at()); if (Loaded.at(l, at) && !l.getBlockState(at).is(Settle.STORE.get())) l.setBlock(at, x.state(c.state()), Block.UPDATE_ALL); }
    }
    /** The founder and friends who are in the game now. */
    static List<ServerPlayer> players(ServerLevel l, Settlement s) { return l.getServer().getPlayerList().getPlayers().stream().filter(p -> s.friend(p.getUUID())).toList(); }
    static boolean near(ServerLevel l, Settlement s) { return Loaded.column(l, s.banner); }
    static void tell(ServerLevel l, Settlement s, String line) { for (var p : players(l, s)) Voice.CITY.line(line).from(s.name).to(p); }
    private static void both(ServerLevel l, Settlement s, String line) { s.tell(line); tell(l, s, line); }

    // ---- a second ----

    /** What one second brings of each thing, before anybody eats. */
    static double[] brings(Settlement s) {
        var out = new double[Stuff.values().length];
        double tools = s.sites.stream().anyMatch(x -> x.works() && x.plan.equals("smithy")) ? Rules.TOOLS : 1, spirit = .6 + s.mood / 100 * .6;
        for (var p : s.people) {
            if (p.child()) continue;
            var what = Rules.BRINGS.get(p.role); var x = s.site(p.job);
            if (what != null && x != null && x.works()) out[what.ordinal()] += Rules.RATE.get(p.role);
            else if (p.role.equals("resident")) { out[Stuff.WOOD.ordinal()] += Rules.HAND_WOOD; out[Stuff.STONE.ordinal()] += Rules.HAND_STONE; out[Stuff.FOOD.ordinal()] += Rules.HAND_FOOD; }
        }
        for (var k : Stuff.values()) out[k.ordinal()] *= tools * spirit / 60 * (s.focus == null ? 1 : s.focus == k ? Rules.FOCUS : k == Stuff.FOOD ? 1 : Rules.REST);
        out[Stuff.FOOD.ordinal()] *= s.harvest;
        return out;
    }
    static double eats(Settlement s) { double n = 0; for (var p : s.people) n += p.child() ? .5 : 1; return n * Rules.EATS / 60; }

    static void second(ServerLevel l, Settlement s) {
        double speed = near(l, s) ? 1 : Rules.AWAY;
        var sky = eternia.world.Influences.felt(l, s.banner); s.harvest = Perils.harvest(s, sky); s.sky = Perils.called(sky); if (s.proud > 0) s.proud--;
        var in = brings(s); double eaten = eats(s);
        for (var k : Stuff.values()) { double net = in[k.ordinal()] - (k == Stuff.FOOD ? eaten : 0); s.rate[k.ordinal()] = net * 60; s.add(k, net * speed); }
        double want = wants(s);
        s.mood += Math.clamp(want - s.mood, -speed / 12, speed / 6);
        s.clock++;
        if (s.clock % Rules.ARRIVE == 0 && s.mood >= Rules.COME && s.people.size() < s.stage().people() && s.people.size() < s.beds() && s.has(Stuff.FOOD) >= 10 + s.people.size()) arrive(l, s);
        if (s.clock % Rules.LEAVE == 0 && s.mood < Rules.GO && !s.people.isEmpty()) leave(l, s);
        if (!s.ruined) { warn(l, s); idle(l, s); ready(l, s); }
    }
    /** Says it once when the list for the next stage is done. */
    static void ready(ServerLevel l, Settlement s) {
        if (s.ready > s.stage || s.stage + 1 >= Rules.STAGES.size() || !needs(s).stream().allMatch(Need::met)) return;
        s.ready = s.stage + 1; var next = Rules.STAGES.get(s.ready); String bring = next.count() > 0 ? " Bring **" + next.count() + " " + new ItemStack(Rules.item(next.bring())).getHoverName().getString() + "**." : "";
        both(l, s, "{+You can become a " + next.title() + " now!} **Right-click the banner**, then click **Become a " + next.title() + "**." + bring);
    }
    /** Says it when the builders stand about with nothing to build with: whoever is out in the woods can't see the page. */
    static void idle(ServerLevel l, Settlement s) {
        s.idle = s.lacks == null ? Math.max(0, s.idle - 3) : s.idle + 1;   // now and then one more log comes in and goes up at once
        if (s.lacks == null || s.idle < 30 || s.lacks == s.asked && s.clock - s.askedAt < 900) return;
        s.asked = s.lacks; s.askedAt = s.clock;
        both(l, s, "{-Your builders ran out of " + s.lacks.id() + ".} " + switch (s.lacks) {
            case WOOD -> "Put **logs** in the **City Store**: one log is **4 wood**."; case STONE -> "Put **cobblestone** in the **City Store**."; case FOOD -> "Put **food** in the **City Store**.";
            case METAL -> (s.rate[Stuff.METAL.ordinal()] > 0 ? "" : "{-Nobody here can find any.} ") + "Put **iron or copper ingots** in the **City Store**."; });
    }

    /** The mood people are heading for, and why: a sum the page can show. */
    record Reason(String text, int mood) {}
    static List<Reason> reasons(Settlement s) {
        var out = new ArrayList<Reason>();
        out.add(new Reason("A place of their own", 55));
        int good = 0, all = 0;
        for (var p : s.people) { var h = s.site(p.home); all++; if (h == null) good -= 1; else if (!h.plan.equals("tent")) good++; }
        if (all > 0 && good > 0) out.add(new Reason("Real houses", Math.round(15f * good / all)));
        if (all > 0 && good < 0 && s.count("tent") > 0) out.add(new Reason("People without a bed", Math.round(25f * good / all)));
        for (var k : Rules.KINDS.values()) if (k.mood() > 0) { int n = (int) Math.min(2, s.sites.stream().filter(x -> x.works() && x.plan.equals(k.id())).count()); if (n > 0) out.add(new Reason(k.title(), k.mood() * (n + 1) / 2)); }
        if (s.has(Stuff.FOOD) < 1) out.add(new Reason("Nothing to eat", -45));
        if (Trophies.mood(s) > 0) out.add(new Reason("Trophies of beaten bosses", Trophies.mood(s)));
        if (s.proud > 0) out.add(new Reason("Proud of coming through", 8));
        if (s.harvest < 1) out.add(new Reason("The " + s.sky + " ruins the harvest", -5));
        double gone = s.damage();
        if (gone > .01) out.add(new Reason("Broken buildings", -(int) Math.ceil(gone * 90)));
        if (gone > .01 && s.lacks != null) out.add(new Reason("Nothing to mend them with", -12));
        return out;
    }
    static double wants(Settlement s) { int n = 0; for (var r : reasons(s)) n += r.mood; return Math.clamp(n, 0, 100); }

    // ---- people come and go ----

    static Settlement.Person arrive(ServerLevel l, Settlement s) {
        var p = new Settlement.Person(); p.n = s.nextPerson++; if (s.stage > 0 && p.n % 5 == 4) p.role = "child";
        s.people.add(p); Settlers.assign(l, s);
        if (s.clock > 0) both(l, s, "{+" + Settlers.name(l, s, p) + " moved in.} **" + s.people.size() + (s.people.size() == 1 ? " person** lives" : " people** live") + " here now.");
        return p;
    }
    static void leave(ServerLevel l, Settlement s) {
        // Whoever has no bed goes first, then the newest.
        var p = s.people.stream().filter(x -> s.site(x.home) == null).reduce((a, b) -> b).orElse(s.people.getLast());
        String why = s.has(Stuff.FOOD) < 1 ? "There was {-nothing to eat}." : s.damage() > .1 ? "Too much is {-broken}, and nobody mends it." : s.site(p.home) == null ? "There was {-no bed} for them." : "They were {-not happy} here.";
        String name = Settlers.name(l, s, p);
        s.people.remove(p); Settlers.gone(l, p); Settlers.assign(l, s);
        both(l, s, "{-" + name + " left.} " + why);
        if (s.people.isEmpty()) fall(l, s);
    }
    static void fall(ServerLevel l, Settlement s) {
        both(l, s, "{-The last one is gone. " + s.name + " is a ruin now.} Anyone can {+claim it} at the banner.");
        for (var p : s.people) Settlers.gone(l, p);
        s.write(l, "{-The last one left. The city fell to ruin.}"); s.peril = null;
        s.people.clear(); s.ruined = true; s.owner = null; s.friends.clear(); s.trouble = 0;
        if (Perils.now(s) instanceof Perils.Now n) Perils.finish(l, s, n);
    }

    /** Tells the founder when it gets better or worse, once for each step. */
    private static void warn(ServerLevel l, Settlement s) {
        int now = trouble(s);
        if (now == s.trouble) return;
        boolean worse = now > s.trouble;
        if (!worse && s.clock % 20 != 0) return;
        s.trouble = now;
        if (worse) {
            String hint = s.has(Stuff.FOOD) < 1 ? " There is **no food**: build a farm, or order some at the **Trade Post**." : s.lacks != null ? " Your builders need **" + s.lacks.id() + "**: put some in the City Store, or order it at the **Trade Post**." : "";
            both(l, s, switch (now) { case 1 -> "{-Something is broken.} Your builders are on it." + hint; case 2 -> "{-People are unhappy.}" + hint; default -> "{-People are about to leave!} If the last one goes, the city falls to ruin." + hint; });
        } else both(l, s, now == 0 ? "{+All is well again.}" : "{+It is getting better.}");
    }
    static int trouble(Settlement s) { return s.mood < Rules.GO + 5 ? 3 : s.mood < Rules.GRUMBLE ? 2 : s.damage() > .04 ? 1 : 0; }

    // ---- growing ----

    static void finished(ServerLevel l, Settlement s, Settlement.Site x) {
        Settlers.assign(l, s);
        both(l, s, "{+The " + s.title(x.plan) + " is finished!}");
        var at = x.at.above();
        l.playSound(null, at, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1, 1);
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + .5, at.getY() + 2, at.getZ() + .5, 30, 3, 2, 3, 0);
    }
    /** What is still needed for the next stage: the words, whether it is there, and how far it is. */
    record Need(String text, boolean met, String have) {}
    static List<Need> needs(Settlement s) {
        var out = new ArrayList<Need>(); if (s.stage + 1 >= Rules.STAGES.size()) return out;
        var next = Rules.STAGES.get(s.stage + 1);
        out.add(new Need("**" + next.crew() + " people**", s.people.size() >= next.crew(), s.people.size() + "/" + next.crew()));
        next.needs().forEach((k, n) -> { int have = Math.min(n, s.count(k)); out.add(new Need("**" + Rules.KINDS.get(k).title() + "**" + (n > 1 ? " x" + n : ""), have >= n, have + "/" + n)); });
        return out;
    }
    /** Grows to the next stage. Null when it worked, else why not. */
    static String grow(ServerPlayer p, Settlement s) {
        if (s.ruined || s.stage + 1 >= Rules.STAGES.size()) return "It can't grow any more.";
        var next = Rules.STAGES.get(s.stage + 1);
        if (needs(s).stream().anyMatch(n -> !n.met())) return "Not everything on the list is there yet.";
        if (next.count() > 0 && !p.isCreative()) {
            var item = Rules.item(next.bring());
            if (p.getInventory().countItem(item) < next.count()) return "Bring **" + next.count() + " " + new ItemStack(item).getHoverName().getString() + "**.";
            int left = next.count();
            for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) { var x = p.getInventory().getItem(i); if (x.is(item)) { int n = Math.min(left, x.getCount()); x.shrink(n); left -= n; } }
        }
        s.stage++; if (s.stage == 1) s.quiet = Perils.FIRST; s.write(p.level(), "It became a **" + next.title() + "**, with " + s.people.size() + " people."); if (s.stage == Rules.STAGES.size() - 1) eternia.land.Chronicle.deed(p, "grown", "**" + s.name + "**, founded by **" + s.ownerName + "**, became a **" + next.title() + "**.", "built " + s.name);
        both(p.level(), s, "{+It is a " + next.title().toUpperCase(java.util.Locale.ROOT) + " now!}");
        for (var q : players(p.level(), s)) eternia.fun.Fun.cheer(q, s.name.toUpperCase(java.util.Locale.ROOT) + " IS A " + next.title().toUpperCase(java.util.Locale.ROOT) + "!", "Room for {+" + next.people() + " people}, more land and **new buildings**.", 0xffd75e);
        Settlers.assign(p.level(), s);
        return null;
    }

    // ---- watchtowers ----

    private static void watch(ServerLevel l, Settlement s) {
        for (var x : s.sites) {
            if (!x.plan.equals("tower") || !x.works() || !Loaded.column(l, x.at) || s.people.stream().noneMatch(p -> p.job == x.id)) continue;
            var top = net.minecraft.world.phys.Vec3.atCenterOf(x.world(new BlockPos(0, 11, -4)));
            LivingEntity foe = null;
            for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(x.at).inflate(32, 20, 32), e -> e instanceof Enemy && e.isAlive() && !e.isInvisible() && !(e.getMaxHealth() > 100))) if (foe == null || e.distanceToSqr(top) < foe.distanceToSqr(top)) foe = e;
            if (foe == null || l.clip(new net.minecraft.world.level.ClipContext(top, foe.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, foe)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
            var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(l, top.x, top.y, top.z, new ItemStack(Items.ARROW), null);
            var way = foe.getEyePosition().subtract(top).add(foe.getDeltaMovement().scale(6)); double far = way.horizontalDistance();
            arrow.shoot(way.x, way.y + far * .05, way.z, 2.6f, 1.5f); arrow.setBaseDamage(3);
            l.addFreshEntity(arrow);
            l.playSound(null, top.x, top.y, top.z, SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL, 1, 1);
        }
    }

    // ---- ruins ----

    /** The most of a building that weather takes by itself. */
    static final double ROT = .3;
    static void ruin(ServerLevel l, Settlement s) {
        if (s.sites.isEmpty() || !near(l, s)) return;
        var r = l.getRandom(); var x = s.sites.get(r.nextInt(s.sites.size()));
        if (!Crew.loaded(l, s, x)) return;
        var cells = s.plan(x).cells();
        for (int i = 0; i < 6; i++) {
            var c = cells.get(r.nextInt(cells.size())); var at = x.world(c.at()); var n = l.getBlockState(at);
            if (Crew.counts(c.state()) && c.at().getY() > 1 && n.is(c.state().getBlock()) && x.damage < ROT && r.nextInt(3) == 0) { l.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS); }
            else if (n.isAir() && c.at().getY() > 0 && s.weeds.size() < 200) {
                boolean floor = l.getBlockState(at.below()).isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP);
                var weed = floor ? r.nextInt(3) == 0 ? Blocks.COBWEB.defaultBlockState() : Blocks.MOSS_CARPET.defaultBlockState() : l.getBlockState(at.above()).isAir() ? null : r.nextInt(2) == 0 ? Blocks.COBWEB.defaultBlockState() : null;
                if (weed != null && l.setBlock(at, weed, Block.UPDATE_ALL)) s.weeds.add(at);
            }
        }
        if (x.done) Crew.look(l, s, x);
        // Something always moves into an empty house.
        if (r.nextInt(8) != 0 || l.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) { Settlements.of(l).setDirty(); return; }
        var who = l.getNearestPlayer(x.at.getX(), x.at.getY(), x.at.getZ(), 48, false);
        if (who == null || who.blockPosition().closerThan(x.at, 9) || l.getEntitiesOfClass(LivingEntity.class, new AABB(s.banner).inflate(50), e -> e instanceof Enemy).size() >= 6) return;
        var at = Citizen.clear(l, x.world(s.plan(x).work()));
        if (at == null) return;
        var foe = (r.nextBoolean() ? EntityTypes.SKELETON : EntityTypes.ZOMBIE).create(l, EntitySpawnReason.EVENT);
        if (foe == null) return;
        foe.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, r.nextFloat() * 360, 0);
        foe.finalizeSpawn(l, l.getCurrentDifficultyAt(at), EntitySpawnReason.EVENT, null);
        l.addFreshEntity(foe);
    }
    /** Somebody takes over a ruin: three people come at once, and the weeds go. */
    static void claim(ServerLevel l, Settlement s, UUID who, String name) {
        s.owner = who; s.ownerName = name; s.ruined = false; s.mood = 60; s.trouble = 0; s.clock = 1; s.friends.clear();
        for (var k : new Stuff[] {Stuff.WOOD, Stuff.STONE, Stuff.FOOD}) s.stuff[k.ordinal()] = Math.max(s.has(k), 80);
        for (var at : s.weeds) if (Loaded.at(l, at) && (l.getBlockState(at).is(Blocks.COBWEB) || l.getBlockState(at).is(Blocks.MOSS_CARPET))) l.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
        s.weeds.clear(); s.quiet = Perils.FIRST; s.write(l, "**" + name + "** claimed the ruin. {+Life came back.}");
        for (int i = 0; i < 4; i++) { var p = new Settlement.Person(); p.n = s.nextPerson++; s.people.add(p); }
        Settlers.assign(l, s);
        both(l, s, "{+" + name + " brings it back to life.} Four people came along.");
    }
}
