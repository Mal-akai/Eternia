package eternia.unique;

import static eternia.unique.UniqueTest.be;
import static eternia.unique.UniqueTest.cast;
import static eternia.unique.UniqueTest.check;
import static eternia.unique.UniqueTest.hit;
import static eternia.unique.UniqueTest.later;
import static eternia.unique.UniqueTest.mob;
import static eternia.unique.UniqueTest.refused;

import eternia.artisans.PlayerPoints;
import eternia.power.Status;
import eternia.progress.Packages;
import eternia.progress.PowerRarity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Launch test: the evolved Uniques and the Legendary abilities, on the stage {@link UniqueTest} builds. */
final class LegendTest {
    private LegendTest() {}
    private static ServerPlayer p;
    private static ServerLevel l;

    static void run() {
        p = UniqueTest.p; l = UniqueTest.l;
        company(); court(); home(); mortal(); forecast(); odds(); lordships();
    }
    private static void evolve(String id) { be(id, 1000); PlayerPoints.journal(p).putInt("abilityForm", 1); }
    private static net.minecraft.world.entity.monster.zombie.Husk husk(double side, double ahead) { return mob(EntityTypes.HUSK, side, ahead); }

    private static void lordships() {
        evolve(Home.ID);
        check("Ceasefire refuses creature damage in the home", () -> {
            settle(); var h = husk(0, 2);
            return cast(Home.ID, "form1_1") && hit(h, p, 4) == 0 && hit(p, h, 4) == 0;
        });
        check("Threshold permits harm within the home", () -> {
            settle(); var h = husk(0, 2);
            return cast(Home.ID, "form1_2") && hit(h, p, 4) > 0;
        });
        undoor();
        evolve(Mortal.ID);
        check("Death's Extension casts while a death is owed", () -> {
            cast(Mortal.ID, 1); hit(husk(3, 3), p, 500);
            return Mortal.owes(p) && cast(Mortal.ID, "form1_1");
        });
        check("Last Rites prevents healing below forty percent", () -> {
            boolean ok = cast(Mortal.ID, "form1_2"); p.setHealth(2); p.heal(5);
            return ok && p.getHealth() == 2;
        });
        evolve(Forecast.ID);
        Forecast.outside = (w, q) -> true;
        check("Tailwind grants slow falling and speed", () -> {
            Forecast.set(l, Forecast.Weather.RAIN, 6000);
            var h = husk(0, 3);
            return cast(Forecast.ID, "form1_1") && h.hasEffect(MobEffects.SPEED) && h.hasEffect(MobEffects.SLOW_FALLING);
        });
        check("Borrowed Downpour grants fire resistance", () -> {
            Forecast.set(l, Forecast.Weather.RAIN, 6000);
            var h = husk(0, 3);
            return cast(Forecast.ID, "form1_2") && h.hasEffect(MobEffects.FIRE_RESISTANCE);
        });
        evolve(Odds.ID);
        check("Bad Beat makes both combatants miss", () -> {
            var h = husk(0, 3);
            return cast(Odds.ID, "form1_1") && hit(h, p, 4) == 0 && hit(p, h, 4) == 0;
        });
        check("House Always Wins gives each creature one miss and then a hit", () -> {
            var h = husk(0, 3);
            return cast(Odds.ID, "form1_2") && hit(h, p, 4) == 0 && hit(h, p, 4) > 0;
        });
    }

    private static void company() {
        String id = Bodies.ID;
        evolve(id);
        check("Group Project becomes a company", () -> Packages.owned(p).name().equals("Me, Incorporated") && Packages.skills(p).contains(id + "_form1_2"));
        check("five bodies share one health, and slow you half as much", () -> {
            float max = p.getMaxHealth(); boolean ok = cast(id, "form1_1") && Bodies.others(p).size() == 4 && Math.abs(p.getMaxHealth() - max / 5) < 0.05 && Bodies.recharge(p) == 2;
            Bodies.merge(p); return ok && Math.abs(p.getHealth() - max) < 0.1; });
        check("a healthy foe isn't for sale, a beaten one works for you, for wages", () -> {
            var h = husk(0, 3); boolean no = refused(id, "form1_2"); h.setHealth(4); boolean yes = cast(id, "form1_2");
            h.setTarget(p); boolean loyal = h.getTarget() == null && hit(h, p, 5) == 0; p.setHealth(p.getMaxHealth()); Bodies.payday(p);
            boolean paid = p.getHealth() == p.getMaxHealth() - 1; later(2000); Workers.tick(); h.setTarget(p);
            return no && yes && loyal && paid && h.isAlive() && h.getTarget() == p; });
        check("no wages, no work", () -> { var h = husk(0, 3); h.setHealth(4); cast(id, "form1_2"); p.setHealth(2); Bodies.payday(p); return !Workers.is(h) && p.getHealth() == 2; });
    }

    private static void court() {
        String id = Contracts.ID;
        evolve(id);
        check("Terms and Conditions goes to court", () -> Packages.owned(p).name().equals("See You in Court") && Packages.skills(p).contains(id + "_form1_1"));
        check("no blow lands in court, and trying is contempt, for you too", () -> {
            var h = husk(0, 3); cast(id, "form1_1"); boolean safe = hit(h, p, 5) == 0 && h.hasEffect(MobEffects.WEAKNESS) && hit(p, h, 5) == 0 && p.hasEffect(MobEffects.WEAKNESS);
            later(400); Contracts.tick(); return safe && hit(h, p, 5) > 0; });
        check("a verdict gives back what the foe did, once", () -> {
            var h = husk(0, 3); float hurt = hit(h, p, 6), was = h.getHealth(); cast(id, "form1_2"); float paid = was - h.getHealth(); p.setHealth(p.getMaxHealth()); cast(id, "form1_2");
            return hurt > 0 && paid > 0 && paid <= hurt + 0.1 && was - h.getHealth() == paid && p.getHealth() < p.getMaxHealth(); });
        check("a lawyer halves the price of breaking your own deal", () -> { var h = husk(0, 3); hit(h, p, 1); cast(id, 1); later(1); p.setHealth(p.getMaxHealth()); hit(p, h, 1); later(320); return p.getMaxHealth() - p.getHealth() <= 4 && cast(id, 1); });
    }

    private static BlockPos door() {
        var q = UniqueTest.feet.offset(0, 0, 3);
        var s = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
        l.setBlock(q, s, Block.UPDATE_CLIENTS); l.setBlock(q.above(), s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
        return q;
    }
    private static void undoor() { for (int y = 1; y >= 0; y--) l.setBlock(UniqueTest.feet.offset(0, y, 3), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS); }
    /** Claims the test door, then looks past where it was. The claim only notices a missing door when it ticks. */
    private static boolean settle() { door(); return cast(Home.ID, 1) && Home.atHome(p); }
    private static void rule(Home.Rule r) { p.setShiftKeyDown(true); while (Home.next(p) != r) Uniques.again(p, Home.ID + "_2"); p.setShiftKeyDown(false); cast(Home.ID, 2); }

    private static void home() {
        String id = Home.ID;
        be(id, 1000);
        check("all four are Legendary with five skills, evolve into a Mythic Lordship, and can be rolled", () -> List.of(Home.ID, Mortal.ID, Forecast.ID, Odds.ID).stream().allMatch(x -> {
            var pack = Packages.ALL.get(x);
            return pack.rarity().rarity() == PowerRarity.LEGENDARY && PowerRarity.ability(x + "@1").rarity() == PowerRarity.MYTHIC && pack.skills().size() == 5
                && pack.skills().stream().allMatch(s -> Uniques.is(s.cast())) && eternia.artisans.PlayerWord.rollable(pack.word()); }));
        check("a home needs a door", () -> { undoor(); return refused(id, 1) && refused(id, 2) && settle() && refused(id, 1); });
        check("a home is remembered, with its rule", () -> { settle(); rule(Home.Rule.FIRE); Home.leave(p); boolean gone = !Home.atHome(p); int t = p.tickCount; p.tickCount = 20; Home.tick(p); p.tickCount = t; return gone && Home.atHome(p) && Home.bans(p, Home.Rule.FIRE); });
        check("no fire binds everyone, and only that rule", () -> {
            settle(); rule(Home.Rule.FIRE); p.damageCooldownTime = 0; p.hurtServer(l, l.damageSources().lava(), 4); boolean safe = p.getHealth() == p.getMaxHealth(); p.setHealth(10); p.heal(2);
            return safe && p.getHealth() == 12; });
        check("no healing binds you too", () -> { settle(); rule(Home.Rule.HEALING); p.setHealth(10); p.heal(5); return p.getHealth() == 10; });
        check("no shooting stops arrows", () -> {
            settle(); rule(Home.Rule.SHOOTING); var a = new net.minecraft.world.entity.projectile.arrow.Arrow(l, p, new ItemStack(Items.ARROW), new ItemStack(Items.BOW)); boolean in = l.addFreshEntity(a); a.discard(); return !in; });
        check("no digging spares the front door", () -> {
            settle(); rule(Home.Rule.DIGGING); var q = UniqueTest.feet.below();
            var wall = new net.neoforged.neoforge.event.level.block.BreakBlockEvent(l, q, l.getBlockState(q), p); Home.dig(wall);
            var d = UniqueTest.feet.offset(0, 0, 3); var front = new net.neoforged.neoforge.event.level.block.BreakBlockEvent(l, d, l.getBlockState(d), p); Home.dig(front);
            return wall.isCanceled() && !front.isCanceled(); });
        check("no flying folds wings", () -> { settle(); rule(Home.Rule.FLYING); p.getAbilities().flying = true; Home.tick(); return !p.getAbilities().flying; });
        check("Shoes Off makes diamond count as iron, until it ends", () -> {
            settle(); var h = husk(3, 2); h.getAttribute(Attributes.ARMOR).setBaseValue(0); h.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE)); h.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
            h.tick(); double before = h.getAttributeValue(Attributes.ARMOR); cast(id, 3); later(1); Home.tick(); double plain = h.getAttributeValue(Attributes.ARMOR);
            later(1300); Home.tick(); return before == 8 && plain == 6 && h.getAttributeValue(Attributes.ARMOR) == 8; });
        check("Get Out puts a creature past the border, and keeps it there", () -> {
            settle(); undoor(); var h = husk(0, 2); boolean ok = cast(id, 4); door(); double far = Math.abs(h.getZ() - UniqueTest.home.z); h.teleportTo(UniqueTest.home.x, UniqueTest.home.y, UniqueTest.home.z + 2); Home.tick();
            return ok && far > 20 && Math.max(Math.abs(h.getZ() - UniqueTest.home.z), Math.abs(h.getX() - UniqueTest.home.x)) > 20; });
        check("Because I Said So shuts the border and adds a rule", () -> {
            settle(); rule(Home.Rule.FIRE); cast(id, 5); boolean two = java.util.Arrays.stream(Home.Rule.values()).filter(r -> Home.bans(p, r)).count() == 2;
            var h = husk(2, 1); Home.tick(); Home.tick(); h.teleportTo(UniqueTest.home.x + 40, UniqueTest.home.y, UniqueTest.home.z); Home.tick(); boolean back = Math.abs(h.getX() - UniqueTest.home.x) < 5;
            later(600); return two && back && java.util.Arrays.stream(Home.Rule.values()).filter(r -> Home.bans(p, r)).count() == 1; });
        check("without its door the home is gone, and you are stunned", () -> { settle(); undoor(); Home.tick(); return !Home.atHome(p) && p.hasEffect(Status.PARALYSIS) && PlayerPoints.journal(p).getStringOr("homeLevel", "").isEmpty(); });
        undoor();
    }

    private static void mortal() {
        String id = Mortal.ID;
        be(id, 1000);
        check("a death waits, costs a heart, and can be passed to someone almost dead", () -> {
            var h = husk(3, 3); float max = p.getMaxHealth(); cast(id, 1); hit(h, p, 500);
            boolean stands = p.isAlive() && p.getHealth() == 1 && Mortal.owes(p) && p.getMaxHealth() == max - 2; h.discard();
            var v = mob(EntityTypes.VINDICATOR, 0, 3); boolean healthy = refused(id, 2); v.setHealth(3); cast(id, 2);
            return stands && healthy && !v.isAlive() && !Mortal.owes(p); });
        check("only one death can wait", () -> { cast(id, 1); hit(husk(3, 3), p, 500); return refused(id, 1); });
        check("the undead are past it", () -> { cast(id, 1); hit(husk(3, 3), p, 500); var h = husk(0, 3); h.setHealth(1); return refused(id, 2); });
        check("a death you don't pass on is yours", () -> {
            cast(id, 1); hit(husk(3, 3), p, 500); p.setHealth(p.getMaxHealth()); p.addEffect(new net.minecraft.world.effect.MobEffectInstance(Status.LAST_STAND, 100)); later(400); Mortal.tick(p);
            return !Mortal.owes(p) && p.getHealth() <= 1; });
        check("the fallen get up, fight beside you, then rest", () -> {
            var v = mob(EntityTypes.VINDICATOR, 0, 3); hit(p, v, 500); if (!cast(id, 3)) return false; var risen = Workers.of(p, Workers.Kind.RISEN); risen.setTarget(p);
            boolean loyal = risen.getTarget() == null && hit(risen, p, 5) == 0; later(2600); Workers.tick(); return loyal && risen.isRemoved() && refused(id, 3); });
        check("last call: the dying can't be healed, the rest can", () -> { cast(id, 4); p.setHealth(2); p.heal(5); boolean no = p.getHealth() == 2; p.setHealth(10); p.heal(2); return no && p.getHealth() == 12; });
        check("everybody lives, for a moment", () -> {
            var v = mob(EntityTypes.VINDICATOR, 0, 3); cast(id, 5); hit(p, v, 500); boolean lives = v.isAlive() && v.getHealth() == 1; later(400); Mortal.tick(); return lives && !v.isAlive(); });
        check("you can tell who is close to death", () -> { var v = mob(EntityTypes.VINDICATOR, 0, 3); boolean none = Mortal.nearDeath(p) == 0; v.setHealth(2); return none && Mortal.nearDeath(p) == 1; });
    }

    private static void forecast() {
        String id = Forecast.ID;
        be(id, 1000);
        Forecast.outside = (w, q) -> false;
        check("a roof stops everything", () -> { Forecast.set(l, Forecast.Weather.STORM, 6000); return refused(id, 1) && refused(id, 2) && refused(id, 5); });
        Forecast.outside = (w, q) -> true;
        check("the sky is traded, not made", () -> {
            Forecast.set(l, Forecast.Weather.CLEAR, 6000); Forecast.far(l, Forecast.Weather.STORM, 6000); boolean empty = refused(id, 3); cast(id, 1);
            boolean swapped = Forecast.here(l) == Forecast.Weather.STORM && Forecast.elsewhere(l) == Forecast.Weather.CLEAR; Forecast.far(l, Forecast.Weather.STORM, 6000);
            return empty && swapped && refused(id, 1); });
        check("a storm strikes where you look", () -> { Forecast.set(l, Forecast.Weather.STORM, 6000); var v = mob(EntityTypes.VINDICATOR, 0, 4); float was = v.getHealth(); cast(id, 2); return v.getHealth() < was - 5 && p.getHealth() == p.getMaxHealth(); });
        check("calm near you, wind outside", () -> {
            Forecast.set(l, Forecast.Weather.RAIN, 6000); var near = husk(2, 2); var far = husk(0, 7); cast(id, 3); Forecast.eye(p); return near.getDeltaMovement().horizontalDistance() < 0.05 && far.getDeltaMovement().z > 0.3; });
        check("a snow day chills everyone but you", () -> { Forecast.set(l, Forecast.Weather.RAIN, 6000); var h = mob(EntityTypes.VINDICATOR, 3, 3); cast(id, 4); Forecast.snow(p); return h.hasEffect(MobEffects.SLOWNESS) && h.getTicksFrozen() > 0 && !p.hasEffect(MobEffects.SLOWNESS); });
        check("an act of God needs a storm and uses it up", () -> {
            Forecast.set(l, Forecast.Weather.RAIN, 6000); boolean no = refused(id, 5); Forecast.set(l, Forecast.Weather.STORM, 6000); var v = mob(EntityTypes.VINDICATOR, 0, 6); float was = v.getHealth(); cast(id, 5);
            for (int i = 0; i < 6; i++) Forecast.front(p);
            return no && v.getHealth() < was - 5 && Forecast.here(l) == Forecast.Weather.CLEAR && Forecast.elsewhere(l) == Forecast.Weather.CLEAR && refused(id, 1); });
        check("weather doesn't hurt you", () -> { p.hurtServer(l, l.damageSources().lightningBolt(), 5); p.hurtServer(l, l.damageSources().freeze(), 5); return p.getHealth() == p.getMaxHealth() && Uniques.weatherproof(p); });
    }

    private static void odds() {
        String id = Odds.ID;
        be(id, 1000);
        check("luck moves to you, then runs out", () -> {
            var h = husk(0, 3); h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); h.setHealth(200); float plain = hit(p, h, 4); cast(id, 1); float lucky = hit(p, h, 4);
            boolean misses = hit(h, p, 5) == 0 && hit(h, p, 5) == 0 && hit(h, p, 5) == 0 && hit(h, p, 5) > 0; later(260); Odds.chance = () -> 0.1;
            return lucky > plain * 1.3 && misses && Odds.unlucky(p) && hit(p, h, 4) == 0 && refused(id, 1); });
        check("a jinxed foe slips", () -> { var h = husk(0, 3); cast(id, 2); Odds.chance = () -> 0.1; Odds.mishap(h); return h.hasEffect(MobEffects.SLOWNESS) && p.hasEffect(MobEffects.LUCK) && refused(id, 2); });
        check("beginner's luck needs someone to give it to", () -> refused(id, 3));
        check("double or nothing", () -> {
            var h = husk(0, 3); h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200); h.setHealth(200); float plain = hit(p, h, 4); cast(id, 4); float twice = hit(p, h, 4); Odds.chance = () -> 0.2;
            return twice > plain * 1.8 && hit(p, h, 4) == 0 && hit(h, p, 5) == 0; });
        check("half are blessed and half suffer", () -> {
            boolean alone = refused(id, 5); var all = List.<LivingEntity>of(p, mob(EntityTypes.VINDICATOR, 0, 3), mob(EntityTypes.VINDICATOR, 2, 3), mob(EntityTypes.VINDICATOR, -2, 3), mob(EntityTypes.VINDICATOR, 4, 3)); cast(id, 5);
            return alone && all.stream().filter(e -> e.hasEffect(MobEffects.STRENGTH)).count() == 2 && all.stream().filter(e -> e.hasEffect(MobEffects.WEAKNESS)).count() == 2; });
        check("now and then a blow misses you", () -> { var h = husk(0, 3); boolean hits = hit(h, p, 3) > 0; Odds.chance = () -> 0.05; return hits && hit(h, p, 3) == 0; });
    }
}
