package eternia.combat;

import eternia.dev.Mock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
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

/** Launch test: two players nobody is behind fight by every rule in {@link Guard}, {@link Swordplay} and {@link Duel}. */
public final class GuardTest {
    private GuardTest() {}

    private static List<String> bad;
    private static final List<String> SEEN = new ArrayList<>();
    private static ServerPlayer a, b;

    private static boolean full() { return Guard.left(b) == 100; }
    private static void check(String what, boolean ok, Object got) { if (!ok) bad.add(what + " (" + got + ")"); }

    private static void ready(Item weapon) {
        for (var p : List.of(a, b)) {
            p.stopUsingItem(); Guard.forget(p); p.removeAllEffects(); p.setHealth(p.getMaxHealth()); p.fallDistance = 0; p.setOnGround(true);
            p.damageCooldownTime = 0; p.setInvulnerableTime(0);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(p == a ? weapon : Items.IRON_SWORD));
        }
        rest(a);
        face(a, b, 1.6); a.setOnGround(true); a.fallDistance = 0;
    }

    private static void face(ServerPlayer p, ServerPlayer o, double gap) {
        p.setPos(o.position().add(0, 0, -gap)); p.setYRot(0); p.setYHeadRot(0); o.setYRot(180); o.setYHeadRot(180);
    }

    /** Waits for a full-strength swing, without falling out of the world or freezing in a cold season meanwhile. */
    private static void rest(ServerPlayer p) {
        var at = p.position();
        for (int i = 0; i < 30; i++) { eternia.world.Exposure.set(p, 0); p.doTick(); p.setDeltaMovement(Vec3.ZERO); }
        p.setPos(at); p.setOnGround(true); p.fallDistance = 0;
    }

    /** Raises b's sword and lets this many ticks pass. */
    private static void raise(int age) {
        b.tickCount += 100;
        b.gameMode.useItem(b, b.level(), b.getMainHandItem(), InteractionHand.MAIN_HAND);
        b.tickCount += age;
    }

    /** Lowers the sword and meets the next blow too late for a parry. */
    private static void again() { b.stopUsingItem(); raise(8); }

    private static float blow() {
        b.damageCooldownTime = 0; b.setInvulnerableTime(0);
        rest(a);
        float had = b.getHealth(); a.attack(b); return had - b.getHealth();
    }

    public static String test(ServerLevel l) {
        bad = new ArrayList<>(); SEEN.clear();
        Guard.listen((p, move) -> { if (p == a || p == b) SEEN.add(move); });
        var at = new BlockPos(8, l.getMaxY() - 40, 8);
        a = Mock.join(l, "red", at.getX() + .5, at.getY(), at.getZ() - 1.5); b = Mock.join(l, "blue", at.getX() + .5, at.getY(), at.getZ() + .5);
        try {
            for (var p : List.of(a, b)) { p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40); p.tickCount += 200; }   // the clock is turned back further down
            // A sword held up stops shots, not blows.
            ready(Items.IRON_SWORD); raise(20);
            check("a held sword lets a blow through", blow() > 0 && full(), b.getHealth());
            b.setHealth(b.getMaxHealth()); b.damageCooldownTime = 0; b.setInvulnerableTime(0);
            var held = EntityTypes.ARROW.create(l, EntitySpawnReason.COMMAND);
            held.setOwner(a); held.setPos(b.position().add(0, 1.3, -1));
            b.hurtServer(l, b.damageSources().arrow(held, a), 6); held.discard();
            check("a held sword stops an arrow", b.getHealth() == b.getMaxHealth() && Guard.RETURNS.isEmpty(), b.getHealth());
            // A raise that was on its way when the blow landed undoes it, and no later one does.
            for (int late : new int[]{3, 5}) {
                ready(Items.IRON_SWORD); Guard.lag(b, 4); b.tickCount += 100;
                boolean hurt = blow() > 0; b.tickCount += late;
                b.gameMode.useItem(b, l, b.getMainHandItem(), InteractionHand.MAIN_HAND);
                boolean undone = b.getHealth() == b.getMaxHealth();
                check("a raise " + late + " ticks after the blow with 4 of delay", hurt && undone == (late <= 4) && Guard.reeling(a) == undone, b.getHealth());
            }
            // Delay moves the parry window and does not widen it.
            for (int early : new int[]{1, 3}) {
                ready(Items.IRON_SWORD); Guard.lag(b, 6); raise(early);
                float got = blow();
                check("with 6 of delay, a raise " + early + " ticks early", got == 0 && Guard.reeling(a) == (early == 1), got);
            }
            Guard.lag(b, 0);
            // A guard wears down and breaks; axes do it twice as fast.
            ready(Items.IRON_SWORD); raise(8);
            check("the guard rises", b.isBlocking(), b.getUseItem());
            float through = blow(); int first = (int) Guard.left(b);
            check("a guarded blow does nothing and costs guard", through == 0 && first < 100 && first > 80, through + ", bar " + first);
            int blows = 1; while (!Guard.broken(b) && blows < 40) { again(); blow(); blows++; }
            check("the guard breaks", Guard.broken(b) && !b.isUsingItem() && Guard.reeling(b) && blows >= 8 && blows <= 25, blows + " blows");
            b.gameMode.useItem(b, l, b.getMainHandItem(), InteractionHand.MAIN_HAND);
            check("a broken guard stays down", !b.isUsingItem(), b.getUseItem());
            check("the broken one is hit", blow() > 0, b.getHealth());
            ready(Items.IRON_AXE); raise(8);
            int axes = 0; while (!Guard.broken(b) && axes < 40) { again(); blow(); axes++; }
            check("axes break it sooner", axes < blows, axes + " against " + blows);
            // Parry: nothing gets through, the attacker reels and is open to one stronger blow.
            ready(Items.IRON_SWORD); raise(2);
            float parried = blow();
            check("a parry stops the blow for free", parried == 0 && full() && Guard.reeling(a), parried + ", bar " + (int) Guard.left(b) + ", reeling " + Guard.reeling(a));
            check("the reeling one cannot strike", blow() == 0 && full(), (int) Guard.left(b));
            b.stopUsingItem(); rest(b);
            a.tickCount -= 30;    // the wait for b's swing must not end a's reeling
            float plain = 0, riposte = 0;
            for (int i = 0; i < 2; i++) {
                a.damageCooldownTime = 0; a.setInvulnerableTime(0); a.setHealth(a.getMaxHealth());
                b.attack(a); float got = a.getMaxHealth() - a.getHealth();
                if (i == 0) riposte = got; else plain = got;
                rest(b);
            }
            check("one riposte, half as strong again", riposte > plain * 1.3 && plain > 0, riposte + " against " + plain);
            // Hammering right-click is not a parry.
            ready(Items.IRON_SWORD); raise(3); b.stopUsingItem(); b.tickCount += 3;
            b.gameMode.useItem(b, l, b.getMainHandItem(), InteractionHand.MAIN_HAND); b.tickCount += 2;
            check("hammering the button stops nothing", blow() > 0 && !Guard.reeling(a), b.getHealth());
            // A parried arrow turns round and belongs to the one who turned it.
            ready(Items.IRON_SWORD); raise(2);
            var arrow = EntityTypes.ARROW.create(l, EntitySpawnReason.COMMAND);
            arrow.setOwner(a); arrow.setPos(b.position().add(0, 1.3, -1)); arrow.setDeltaMovement(new Vec3(0, 0, 2));
            l.addFreshEntity(arrow);
            b.hurtServer(l, b.damageSources().arrow(arrow, a), 6);
            for (var r : Guard.RETURNS) Guard.giveBack(r); Guard.RETURNS.clear();
            check("a parried arrow flies back", arrow.getOwner() == b && arrow.getDeltaMovement().z < -1.5, arrow.getOwner() + " " + arrow.getDeltaMovement());
            arrow.discard();
            // Plunge: more damage from higher up, and straight through a guard.
            float[] plunge = new float[2];
            for (int i = 0; i < 2; i++) {
                ready(Items.IRON_SWORD); b.stopUsingItem(); a.tickCount += 100;
                a.setPos(b.position().add(0, 2, 0)); a.setOnGround(false); a.fallDistance = i == 0 ? 3 : 12;
                boolean hit = Swordplay.plunge(a, -.6); plunge[i] = b.getMaxHealth() - b.getHealth();
                check("a plunge lands", hit && plunge[i] > 0 && a.fallDistance <= 6, plunge[i]);
            }
            check("a longer plunge hits harder", plunge[1] > plunge[0], plunge[0] + ", " + plunge[1]);
            ready(Items.IRON_SWORD); raise(20); a.tickCount += 100; a.setPos(b.position().add(0, 2, 0)); a.setOnGround(false); a.fallDistance = 6;
            Swordplay.plunge(a, -.6);
            check("a plunge breaks a guard", Guard.broken(b) && b.getHealth() == b.getMaxHealth(), (int) Guard.left(b) + " " + b.getHealth());
            for (var move : List.of("guard", "parry", "riposte", "arrow_return", "guard_break", "plunge")) check("reports " + move, SEEN.contains(move), SEEN);
            // A duel: safe during the count, nobody dies, the winner is counted, both are healed.
            ready(Items.IRON_SWORD); b.setHealth(30);
            Duel.begin(a, b);
            check("no blows during the count", blow() == 0, b.getHealth());
            check("two in a duel help each other", Duel.rivals(a, b) && Duel.rivals(b, a), Duel.FIGHTS);
            var fight = Duel.FIGHTS.get(a.getUUID()); fight.age = Duel.COUNT;
            check("blows count after it", blow() > 0, b.getHealth());
            b.damageCooldownTime = 0; b.hurtServer(l, b.damageSources().playerAttack(a), 5000);
            check("nobody dies in a duel", b.isAlive() && b.getHealth() == 30 && !Duel.fighting(a) && !Duel.fighting(b), b.getHealth());
            check("the winner's next swing hurts", blow() == 0, b.getHealth()); Duel.TRUCES.clear(); check("the truce never ends", blow() > 0, b.getHealth());
            // One stray blast between friends is no fight; wounds both ways are.
            Duel.WOUNDS.clear(); boolean before = Duel.rivals(a, b); float struck = blow(); boolean one = Duel.rivals(a, b);
            a.damageCooldownTime = 0; a.hurtServer(l, a.damageSources().playerAttack(b), 4);
            check("who counts as a rival", struck > 0 && !before && !one && Duel.rivals(a, b), before + " " + one + " " + Duel.WOUNDS);
            Duel.WOUNDS.clear();
            check("the win is kept", a.getPersistentData().getCompoundOrEmpty("PlayerPersisted").getIntOr("eternia_duel_wins", 0) == 1, a.getPersistentData());
        } catch (Exception x) { bad.add(x.toString()); eternia.dev.Smoke.LOG.error("guards and duels", x); }
        Mock.leave(a); Mock.leave(b);
        return "guards and duels " + (bad.isEmpty() ? "OK" : "FAILED " + bad);
    }
}
