package eternia.combat;

import eternia.dev.Mock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Launch test: two players nobody is behind try every rule of {@link Clash} and {@link Moves}. CI wants "player fights OK". */
public final class ClashTest {
    private ClashTest() {}

    private static List<String> bad;
    private static ServerPlayer a, b;
    private static void check(String what, boolean ok, Object got) { if (!ok) bad.add(what + " (" + got + ")"); }

    private static void ready(Item weapon, Item other) {
        for (var p : List.of(a, b)) {
            p.stopUsingItem(); Guard.forget(p); Guard.lag(p, 0); p.removeAllEffects(); p.setHealth(p.getMaxHealth()); p.fallDistance = 0;
            p.getCooldowns().removeCooldown(p.getCooldowns().getCooldownGroup(new ItemStack(Items.SHIELD)));
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(p == a ? weapon : other)); p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            p.tickCount += 200;
        }
        rest(a); rest(b);
        a.setPos(b.position().add(0, 0, -1.6)); a.setYRot(0); a.setYHeadRot(0); b.setYRot(180); b.setYHeadRot(180);
        for (var p : List.of(a, b)) { p.setOnGround(true); p.setInvulnerableTime(0); p.damageCooldownTime = 0; }
    }
    /** Waits for a full-strength swing in place, and for nothing else. */
    private static void rest(ServerPlayer p) {
        var at = p.position(); int t = p.tickCount;
        for (int i = 0; i < 40; i++) { eternia.world.Exposure.set(p, 0); p.doTick(); p.setDeltaMovement(Vec3.ZERO); }
        p.tickCount = t; p.setPos(at); p.setOnGround(true); p.fallDistance = 0;
    }
    private static float hit(ServerPlayer by, ServerPlayer at) {
        at.damageCooldownTime = 0; at.setInvulnerableTime(0);
        float had = at.getHealth(); by.attack(at); return had - at.getHealth();
    }
    private static float heavy(int ticks) {
        b.damageCooldownTime = 0; b.setInvulnerableTime(0);
        Moves.wind(a); a.tickCount += ticks;
        float had = b.getHealth(); Moves.strike(a, b); return had - b.getHealth();
    }
    private static void raise(int age) { b.tickCount += 100; b.gameMode.useItem(b, b.level(), b.getMainHandItem(), InteractionHand.MAIN_HAND); b.tickCount += age; }

    public static String test(ServerLevel l) {
        bad = new ArrayList<>();
        String cost = "";
        var at = new BlockPos(8, l.getMaxY() - 40, 24);
        a = Mock.join(l, "quick", at.getX() + .5, at.getY(), at.getZ() - 1.5); b = Mock.join(l, "heavy", at.getX() + .5, at.getY(), at.getZ() + .5);
        try {
            for (var p : List.of(a, b)) { p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40); for (var s : List.of(eternia.power.Stats.DODGE, eternia.power.Stats.CRIT_CHANCE)) p.getAttribute(s).setBaseValue(0); }
            // A fight begins with a blow and ends by itself. Monsters cost nothing.
            ready(Items.IRON_SWORD, Items.IRON_SWORD);
            check("peace", !Clash.fighting(a) && !Clash.fighting(b), "");
            float light = hit(a, b);
            check("a blow is a fight for both", light > 0 && Clash.fighting(a) && Clash.fighting(b) && Clash.known(a), light);
            check("a full swing is free", Guard.left(a) > 96, Guard.left(a));   // it trains the body, so the whole grows a little
            // Hammering the button empties the bar; then blows are soft and skills wait.
            ready(Items.IRON_SWORD, Items.IRON_SWORD); hit(a, b);
            int clicks = 1; while (Guard.left(a) > 0 && clicks < 80) { hit(a, b); clicks++; }
            check("hammering runs out of Stamina", clicks >= 15 && clicks <= 40, clicks + " clicks");
            check("no dodge then", !Moves.dash(a), ""); check("no wind-up then", !Moves.wind(a), "");
            // Resting brings it back, a twentieth a second.
            eternia.artisans.PlayerPoints.journal(a).putLong("lastExertion", -1000); a.tickCount = a.tickCount / 20 * 20 + 20; a.getFoodData().setFoodLevel(20); a.setSprinting(false);
            a.doTick();
            check("rest brings it back", Guard.left(a) >= 4 && Guard.left(a) <= 8, Guard.left(a));
            // A new player and a veteran can do equally much.
            ready(Items.IRON_SWORD, Items.IRON_SWORD); eternia.artisans.PlayerPoints.grant(b, 5000); Guard.forget(b); Moves.dash(a); Moves.dash(b);
            check("the same share for everybody", Math.abs(Guard.left(a) - Guard.left(b)) < 1 && eternia.artisans.PlayerPoints.staminaMax(b) > 5 * eternia.artisans.PlayerPoints.staminaMax(a), Guard.left(a) + " " + Guard.left(b));
            // Heavy: harder than a quick blow, and only when it was wound up long enough.
            ready(Items.IRON_SWORD, Items.IRON_SWORD);
            float big = heavy(Moves.need(a));
            check("a heavy strike hits harder", big > light * 1.25f && big < light * 1.6f, big + " against " + light);
            ready(Items.IRON_SWORD, Items.IRON_SWORD);
            check("half a wind-up is nothing", heavy(5) == 0 && !Moves.winding(a) && a.getAttribute(Attributes.MOVEMENT_SPEED).getModifiers().stream().noneMatch(m -> m.id().getPath().equals("winding_up")), b.getHealth());
            check("heavier weapons take longer", slow() > Moves.WIND, slow());
            // Heavy beats guard...
            ready(Items.IRON_SWORD, Items.IRON_SWORD); raise(8);
            float through = heavy(Moves.need(a));
            check("a heavy strike breaks a guard", through == 0 && Guard.broken(b) && Guard.reeling(b) && near(b, 100 - Guard.SMASHED), through + ", left " + Guard.left(b));
            ready(Items.IRON_SWORD, Items.SHIELD); raise(0); var still = b.position(); for (int i = 0; i < 8; i++) { eternia.world.Exposure.set(b, 0); b.doTick(); b.setDeltaMovement(Vec3.ZERO); } b.setPos(still); b.tickCount += 30;
            check("a shield blocks a quick blow", hit(a, b) == 0 && b.isBlocking(), b.getHealth());
            rest(a); heavy(Moves.need(a));
            check("a heavy strike knocks a shield down", !b.isUsingItem() && b.getCooldowns().isOnCooldown(b.getMainHandItem()), b.getUseItem());
            // ...a parry beats heavy, for longer...
            ready(Items.IRON_SWORD, Items.IRON_SWORD); raise(2);
            float parried = heavy(Moves.need(a)); a.tickCount += Guard.REEL + 4;
            check("a parry stops a heavy strike, and they reel for longer", parried == 0 && Guard.reeling(a), parried);
            // ...and quick beats heavy, if it is not rushed.
            for (boolean rushed : new boolean[]{true, false}) {
                ready(Items.IRON_SWORD, Items.IRON_SWORD);
                if (rushed) b.resetAttackStrengthTicker();
                Moves.wind(a); a.tickCount += 5; hit(b, a);
                check((rushed ? "a rushed" : "a full") + " quick blow against a wind-up", Moves.winding(a) == rushed, "");
            }
            // Dodge: nothing lands for a moment, once it pays back and opens them to a harder blow.
            ready(Items.IRON_SWORD, Items.IRON_SWORD);
            check("the dodge", Moves.dash(b) && near(b, 100 - Moves.DASH), Guard.left(b)); b.tickCount += 3;
            float missed = hit(a, b);
            check("nothing hits a dodger", missed == 0 && near(b, 100 - Moves.DASH + Moves.GAIN), missed + ", left " + Guard.left(b));
            float riposte = hit(b, a); check("the blow after it is harder", riposte > light * 1.3f, riposte + " against " + light);
            check("no second dodge at once", !Moves.dash(b), ""); b.tickCount += Moves.SAFE; rest(a);
            check("it does not last", hit(a, b) > 0, b.getHealth());
            // In water too: half the bosses of the sea are beaten by it.
            ready(Items.IRON_SWORD, Items.IRON_SWORD); var pool = b.blockPosition(); var dry = l.getBlockState(pool);
            l.setBlockAndUpdate(pool, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState()); b.baseTick(); b.setOnGround(false);
            check("a dodge in water", b.isInWater() && Moves.dash(b) && hit(a, b) == 0, b.isInWater() + ", left " + Guard.left(b)); b.tickCount += Moves.SAFE;
            l.setBlockAndUpdate(pool, dry); b.baseTick();
            ready(Items.IRON_SWORD, Items.IRON_SWORD); Moves.dash(b); b.tickCount += 2;
            check("a heavy strike misses a dodger", heavy(Moves.need(a)) == 0, b.getHealth());
            b.hurtServer(l, b.damageSources().onFire(), 2); check("fire does not", b.getHealth() < b.getMaxHealth(), b.getHealth());
            // A dodge that was on its way when the blow landed undoes it, and no later one does.
            for (int late : new int[]{3, 5}) {
                ready(Items.IRON_SWORD, Items.IRON_SWORD); Guard.lag(b, 4);
                boolean hurt = hit(a, b) > 0; b.tickCount += late; Moves.dash(b);
                check("a dodge " + late + " ticks after the blow with 4 of delay", hurt && (b.getHealth() == b.getMaxHealth()) == (late <= 4), b.getHealth());
            }
            // Against a monster the same rules hold.
            ready(Items.IRON_SWORD, Items.IRON_SWORD);
            var husk = EntityTypes.HUSK.create(l, EntitySpawnReason.COMMAND); husk.setPos(b.position().add(0, 0, 1));
            Moves.dash(b); b.tickCount += 2; b.hurtServer(l, b.damageSources().mobAttack(husk), 6);
            check("a monster misses a dodger", b.getHealth() == b.getMaxHealth() && !Clash.fighting(b), b.getHealth());
            ready(Items.IRON_SWORD, Items.IRON_SWORD);
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); husk.setHealth(1000); a.setPos(a.position().add(-12, 0, 0)); husk.setPos(a.position().add(0, 0, 1.6)); int n = 0;
            while (Guard.left(a) > 0 && n < 80) { husk.damageCooldownTime = 0; a.attack(husk); n++; }
            check("hammering a monster costs the same", Math.abs(n - clicks) <= 1, n + " against " + clicks);
            check("no dodge then either", !Moves.dash(a) && !Moves.wind(a) && !Clash.fighting(a), Guard.left(a) + " " + Clash.fighting(a));
            ready(Items.IRON_SWORD, Items.IRON_SWORD); b.setInvulnerableTime(0);
            b.hurtServer(l, b.damageSources().mobAttack(husk), 35); check("no monster takes everything at once", b.getHealth() > 10 && b.getHealth() < 22, b.getHealth());
            ready(Items.IRON_SWORD, Items.IRON_SWORD); b.addEffect(new net.minecraft.world.effect.MobEffectInstance(eternia.power.Status.PARALYSIS, 100), husk);
            check("a monster's hold is cut short", b.hasEffect(eternia.power.Status.PARALYSIS) && b.getEffect(eternia.power.Status.PARALYSIS).getDuration() == Clash.HOLD, b.getEffect(eternia.power.Status.PARALYSIS));
            // No burst takes more than half and a little.
            ready(Items.IRON_SWORD, Items.IRON_SWORD);
            for (int i = 0; i < 5; i++) { b.damageCooldownTime = 0; b.hurtServer(l, b.damageSources().indirectMagic(a, a), 10); }
            check("a burst is softened", b.getHealth() > 10 && b.getHealth() < 20, b.getHealth());
            check("the sum", Clash.softened(10, 0, 40) == 10 && Clash.softened(10, 15, 40) == 6.25f && Clash.softened(8, 20, 40) == 2, Clash.softened(10, 15, 40));
            // Holds are short, don't follow one another, and a dodge slips them or breaks them.
            var held = eternia.power.Status.PARALYSIS;
            ready(Items.IRON_SWORD, Items.IRON_SWORD); hit(a, b);
            b.addEffect(new net.minecraft.world.effect.MobEffectInstance(held, 100), a);
            check("a hold is cut short", b.hasEffect(held) && b.getEffect(held).getDuration() == Clash.HOLD, b.getEffect(held));
            check("a dodge breaks it", Moves.dash(b) && !b.hasEffect(held), b.getEffect(held)); b.tickCount += Moves.SAFE;
            b.addEffect(new net.minecraft.world.effect.MobEffectInstance(held, 20), a); check("no second hold at once", !b.hasEffect(held), b.getEffect(held));
            b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 100, 5), a);
            check("nobody is slowed to a stop", b.getEffect(net.minecraft.world.effect.MobEffects.SLOWNESS).getAmplifier() == Clash.SLOWEST, b.getEffect(net.minecraft.world.effect.MobEffects.SLOWNESS));
            ready(Items.IRON_SWORD, Items.IRON_SWORD); Moves.dash(b); b.tickCount += 2; b.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 100), a);
            check("a dodge slips a curse", !b.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS) && near(b, 100 - Moves.DASH + Moves.GAIN), Guard.left(b));
            // Three in a fight: it goes on with the one who is left.
            ready(Items.IRON_SWORD, Items.IRON_SWORD);
            var c = Mock.join(l, "third", at.getX() + 3.5, at.getY(), at.getZ() + .5);
            Clash.meet(a, c); hit(a, b); check("two foes", Clash.foes(a, Clash.now(a, b)) == 2, Clash.foes(a, Clash.now(a, b)));
            Clash.done(a, b); check("one fell, one is left", Clash.fighting(a), ""); Clash.done(a, c); check("both fell", !Clash.fighting(a), "");
            // A friend's blade grazed them, a monster killed them: nobody won that.
            Clash.meet(a, c); c.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 3)); var beast = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(l, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            c.setInvulnerableTime(0); c.damageCooldownTime = 0; c.hurtServer(l, c.damageSources().mobAttack(beast), 1000);
            check("a graze is no victory", !c.isAlive() && Clash.grazed(c) && !Clash.fighting(a), c.getHealth());
            Mock.leave(c);
            sparring(l, at);
            // What the loser is told fits what they did.
            var f = new Clash.Fight(); f.foe = a.getUUID(); f.struck = 5; f.took.put("quick blows", 20f);
            check("advice for somebody who never guards", Clash.advice(f, true).contains("just before") && Clash.advice(f, false).contains("just before"), Clash.advice(f, true));
            f.tired = 1; check("advice for somebody who hammers", Clash.advice(f, true).contains("rush"), Clash.advice(f, true));
            var all = new ArrayList<>(Clash.lesson(f, "Ann", a)); all.addAll(Clash.lesson(f, "Husk", husk));
            for (var line : all) check("a line of the lesson", line.getString().length() > 10 && !line.getString().contains("*") && !line.getString().contains("{"), line.getString());
            // Ten fights at once, to see what it costs the server.
            ready(Items.IRON_SWORD, Items.IRON_SWORD); hit(a, b);
            long start = System.nanoTime(); for (int i = 0; i < 2000; i++) { Moves.wind(a); Moves.letGo(a, false); Clash.fighting(b); Guard.spend(a, .0001f); } cost = String.format(java.util.Locale.ROOT, "%.1f us a player", (System.nanoTime() - start) / 2e6);
            // Leaving: a closed game is a lost fight, a lost connection is not.
            ready(Items.IRON_SWORD, Items.IRON_SWORD); hit(a, b); b.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 3));
            b = quit(b, "disconnect.timeout");
            check("a lost connection costs nothing", b.isAlive() && b.getInventory().countItem(Items.DIAMOND) == 3, b.getHealth());
            ready(Items.IRON_SWORD, Items.IRON_SWORD); hit(a, b); b.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 3));
            b = quit(b, "disconnect.endOfStream");
            check("leaving a fight loses it", !b.isAlive() && b.getInventory().countItem(Items.DIAMOND) == 0, b.getHealth() + " " + b.getInventory().countItem(Items.DIAMOND));
            check("the fight is over for who stays", a.isAlive(), "");
        } catch (Exception x) { bad.add(x.toString()); eternia.dev.Smoke.LOG.error("player fights", x); }
        for (var x : l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(30))) x.discard();
        Mock.leave(a); Mock.leave(b);
        return "player fights " + (bad.isEmpty() ? "OK, " + cost : "FAILED " + bad);
    }
    /** A whole practice fight: what stops whom, that nobody is hurt, and the prize once. */
    private static void sparring(ServerLevel l, BlockPos at) {
        ready(Items.IRON_SWORD, Items.IRON_SWORD); a.getInventory().clearContent(); a.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        var c = eternia.folk.PeopleTest.stand(l, "trainer", at, 0); var had = c.getMainHandItem().getItem();
        try {
            c.setPos(b.position()); c.setOnGround(true); b.setPos(b.position().add(6, 0, 0));
            check("nothing in the way of a bout", Spar.refuse(a, c) == null, Spar.refuse(a, c));
            Spar.start(a, c, Spar.Level.EASY);
            var x = Spar.bout(c); x.age = Spar.START + 1;
            check("the player fights", Clash.fighting(a) && Clash.practising(a) && Spar.refuse(b, c) != null, "");
            x.state = Spar.QUICK; Spar.land(c, x);
            check("a touch hurts nobody", x.theirs == 1 && a.getHealth() == a.getMaxHealth(), x.theirs + " " + a.getHealth());
            a.tickCount += 20; Moves.wind(a); a.tickCount += 3; Spar.land(c, x); check("they stop a wind-up", x.theirs == 2 && !Moves.winding(a), x.theirs); 
            a.tickCount += 100; a.gameMode.useItem(a, l, a.getMainHandItem(), InteractionHand.MAIN_HAND); a.tickCount += 2; Spar.land(c, x);
            check("a parry opens them", x.theirs == 2 && x.state == Spar.REEL, x.theirs + " " + x.state); a.stopUsingItem();
            rest(a); a.attack(c); check("a riposte counts", x.yours == 1, x.yours); x.safe = 0;
            x.state = Spar.GUARD; rest(a); a.attack(c); check("a guard holds", x.yours == 1 && x.clanged == 1, x.yours);
            a.attack(c); check("a rushed blow is nothing", x.yours == 1 && x.rushed == 1, x.yours + " " + x.rushed);
            Guard.forget(a); Clash.practice(a, ""); rest(a); Moves.wind(a); a.tickCount += 30; Moves.strike(a, c); check("a heavy strike opens a guard", x.yours == 2 && x.state == Spar.REEL, x.yours + " " + x.state); x.safe = 0;
            a.tickCount += 100; c.tickCount += 100; x.state = Spar.HEAVY; Moves.dash(a); a.tickCount += 2; Spar.land(c, x); check("a dodge slips a heavy strike", x.theirs == 2 && x.state == Spar.REEL, x.theirs + " " + x.state);
            a.tickCount += 100; c.tickCount += 100; x.state = Spar.HEAVY; a.gameMode.useItem(a, l, a.getMainHandItem(), InteractionHand.MAIN_HAND); a.tickCount += 12; Spar.land(c, x); check("their heavy strike breaks a guard", Guard.down(a) && x.theirs == 2, Guard.left(a) + " " + x.theirs);
            while (x.yours < Spar.TOUCHES) { Guard.forget(a); Clash.practice(a, ""); rest(a); x.safe = 0; x.state = Spar.QUICK; a.attack(c); }
            check("won", !Spar.on(c) && Spar.beaten(a, Spar.Level.EASY) && !Spar.beaten(a, Spar.Level.HARD) && a.getInventory().countItem(eternia.rewards.Rewards.satchel(eternia.rewards.Rewards.Tier.COMMON).getItem()) == 1, a.getInventory().countItem(eternia.rewards.Rewards.satchel(eternia.rewards.Rewards.Tier.COMMON).getItem()));
            check("all as it was", !Clash.fighting(a) && !Clash.practising(a) && c.getMainHandItem().is(had) && a.getHealth() == a.getMaxHealth(), c.getMainHandItem());
            // Left to themselves they come, strike and win against somebody who only stands there.
            for (var level : Spar.Level.values()) {
                Guard.forget(a); Spar.start(a, c, level); x = Spar.bout(c); int n = 0;
                while (Spar.on(c) && ++n < 3000) { a.tickCount++; c.tickCount++; Spar.tick(c); Spar.settle(c); c.setPos(a.position().add(0, 0, 1.8)); c.setOnGround(true); }
                check(level + " wins against a post", x.theirs == Spar.TOUCHES && n < 2400 && a.getHealth() == a.getMaxHealth(), x.theirs + " after " + n);
            }
        } finally { c.discard(); }
    }
    private static void forgetBurst() { var f = Clash.now(b, a); f.burst.clear(); }
    private static boolean near(ServerPlayer p, float left) { return Math.abs(Guard.left(p) - left) < 1.1f; }
    private static int slow() { ready(Items.IRON_AXE, Items.IRON_SWORD); return Moves.need(a); }
    private static ServerPlayer quit(ServerPlayer p, String why) {
        p.connection.getConnection().disconnect(new DisconnectionDetails(Component.translatable(why)));
        return Mock.again(p);
    }
}
