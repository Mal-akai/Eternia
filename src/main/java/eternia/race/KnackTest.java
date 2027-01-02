package eternia.race;

import eternia.dev.Mock;
import eternia.progress.Awakened;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.neoforged.neoforge.event.EventHooks;

/** Part of {@link HumanKindTest}: the small things that only one birth can do. */
final class KnackTest {
    private KnackTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static void be(ServerPlayer p, String race) { check(PlaytestRace.become(p, race), "could not become " + race); p.getInventory().clearContent(); p.setHealth(p.getMaxHealth()); eternia.artisans.PlayerPoints.fill(p); }
    private static Mob beside(ServerPlayer p, EntityType<? extends Mob> type) {
        var m = type.create((ServerLevel) p.level(), EntitySpawnReason.COMMAND);
        Awakened.ordinary(m); m.setNoAi(true); m.snapTo(p.getX(), p.getY(), p.getZ() + 2, 0, 0); p.level().addFreshEntity(m);
        return m;
    }
    private static int holds(ServerPlayer p, Item what) { int n = 0; for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).is(what)) n += p.getInventory().getItem(i).getCount(); return n; }
    /** Whether this creature goes for them, and whether it does once they hurt it. */
    private static void peace(ServerPlayer p, String race, EntityType<? extends Mob> type) {
        be(p, race);
        var m = beside(p, type);
        m.setTarget(p); check(m.getTarget() == null, type + " hunts a " + race);
        m.setLastHurtByMob(p); m.setTarget(p); check(m.getTarget() == p, type + " lets a " + race + " hurt it");
        m.discard();
    }
    private static boolean hurts(ServerPlayer p, net.minecraft.world.damagesource.DamageSource s) { p.setHealth(p.getMaxHealth()); p.damageCooldownTime = 0; p.hurtServer((ServerLevel) p.level(), s, 2); return p.getHealth() < p.getMaxHealth(); }

    static void test(ServerPlayer p, ServerPlayer friend, BlockPos at) {
        var l = (ServerLevel) p.level();
        var spot = at.offset(3, 1, 3);
        for (String id : Knack.ALL.keySet()) check(Knack.ALL.get(id).startsWith("**"), "nothing bold about " + id);
        check(Knack.about("beast:0:catfolk").contains("Hiss") && Knack.about("dragon").contains("furnace") && Knack.about("dragon:0:drake").contains("magma") && Knack.about("elf").contains("Green") && Knack.about("demon:1:greed").isEmpty(), "a knack under the wrong name");

        peace(p, "catfolk", EntityTypes.CREEPER); peace(p, "serpent", EntityTypes.DROWNED); peace(p, "basilisk", EntityTypes.ENDERMAN); peace(p, "werewolf", EntityTypes.WOLF); peace(p, "bearfolk", EntityTypes.BEE);
        be(p, "drake"); check(!hurts(p, l.damageSources().hotFloor()), "magma burns a drake");
        be(p, "foxfolk"); check(hurts(p, l.damageSources().hotFloor()) && !hurts(p, l.damageSources().sweetBerryBush()), "a fox in the berries");

        be(p, "elf");
        l.setBlockAndUpdate(spot.below(), Blocks.FARMLAND.defaultBlockState()); l.setBlockAndUpdate(spot, Blocks.WHEAT.defaultBlockState());
        int mana = eternia.artisans.PlayerPoints.mana(p);
        check(Knack.touch(p, spot) && l.getBlockState(spot).getValue(CropBlock.AGE) > 0 && eternia.artisans.PlayerPoints.mana(p) == mana - 12, "green hands");
        l.setBlockAndUpdate(spot, Blocks.FURNACE.defaultBlockState());
        check(!Knack.touch(p, spot), "an elf in the fire");
        be(p, "dragon");
        check(Knack.touch(p, spot) && l.getBlockState(spot).getValue(FurnaceBlock.LIT) && l.getBlockEntity(spot).saveCustomOnly(l.registryAccess()).getIntOr("lit_time_remaining", 0) == 1600, "a cold furnace");
        l.setBlockAndUpdate(spot, Blocks.DIAMOND_ORE.defaultBlockState());
        be(p, "kobold"); check(Knack.sense(p, "kobold"), "no nose");
        l.setBlockAndUpdate(spot, Blocks.STONE.defaultBlockState());
        be(p, "berserker"); p.tickCount = 10; Knack.tick(p);
        check(EventHooks.doPlayerHarvestCheck(p, Blocks.STONE.defaultBlockState(), l, spot) && !EventHooks.doPlayerHarvestCheck(p, Blocks.DIAMOND_ORE.defaultBlockState(), l, spot) && p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_BREAK_SPEED) > 2, "soft fists");
        l.setBlockAndUpdate(spot, Blocks.AIR.defaultBlockState()); l.setBlockAndUpdate(spot.below(), Blocks.STONE.defaultBlockState());

        be(p, "merfolk"); var fish = beside(p, EntityTypes.SALMON);
        check(Knack.touch(p, fish, false) && fish.isRemoved() && holds(p, Items.SALMON) == 1, "the one that got away");
        be(p, "werewolf"); var wolf = (Wolf) beside(p, EntityTypes.WOLF);
        check(Knack.touch(p, wolf, true) && wolf.isOwnedBy(p), "a wolf of its own"); wolf.discard();
        be(p, "wyvern"); var bottle = new ItemStack(Items.GLASS_BOTTLE);
        check(Knack.bottle(p, bottle) && bottle.isEmpty() && holds(p, Items.SPLASH_POTION) == 1, "a dry tail");

        friend.setHealth(5); be(p, "aasimar"); float had = p.getHealth();
        check(Knack.touch(p, friend, true) && friend.getHealth() == 11 && p.getHealth() == had - 4, "hands that heal nobody: " + friend.getHealth());
        be(p, "faerie");
        check(Knack.touch(p, friend, true) && p.getVehicle() == friend, "no seat");
        friend.setShiftKeyDown(true); p.tickCount = 10; Knack.tick(p); friend.setShiftKeyDown(false);
        check(p.getVehicle() == null, "a friend cannot shake it off");

        be(p, "hydra"); var bread = new ItemStack(Items.BREAD);
        check(EventHooks.onItemUseStart(p, bread, net.minecraft.world.InteractionHand.MAIN_HAND, 32) == 10, "a slow eater");
        be(p, "halfling"); p.getFoodData().setFoodLevel(4);
        EventHooks.onItemUseFinish(p, bread, 0, bread); check(p.getFoodData().getFoodLevel() == 4 + bread.get(DataComponents.FOOD).nutrition(), "no second breakfast");
        be(p, "lung"); p.setXRot(-90); boolean wet = l.getWeatherData().isRaining();
        check(Knack.sense(p, "lung") && l.getWeatherData().isRaining() != wet, "the rain does not listen");
        Knack.sense(p, "lung"); check(l.getWeatherData().isRaining() != wet, "twice a day");
        l.getServer().setWeatherParameters(6000, 0, false, false); p.setXRot(0);
        be(p, "seer"); check(Knack.sense(p, "seer"), "a blind sky"); be(p, "dhampir"); check(Knack.sense(p, "dhampir"), "no smell");
        be(p, "minotaur"); p.tickCount = 20; Knack.tick(p); l.setBlockAndUpdate(p.blockPosition().above(3), Blocks.STONE.defaultBlockState());
        check(Knack.sense(p, "minotaur"), "a lost minotaur"); l.setBlockAndUpdate(p.blockPosition().above(3), Blocks.AIR.defaultBlockState());

        be(p, "catfolk"); check(Knack.seen(p).equals("catfolk"), "seen as " + Knack.seen(p));
        be(p, "werewolf"); Physiology.act(p, "beast/form"); check(Knack.seen(p).equals("beast_out"), "a beast seen as " + Knack.seen(p));
        be(p, "seer"); check(Knack.seen(p).equals("human") && Knack.told(p).equals("seer"), "a seer seen as " + Knack.seen(p));
        be(p, "drake"); check(Knack.seen(p).equals("drake"), "a drake seen as " + Knack.seen(p));
    }
}
