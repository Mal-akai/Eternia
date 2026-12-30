package eternia.soulbind;

import eternia.dev.Mock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.AABB;

/** Launch test: an item gets its soul, the ritual binds it, and nobody else can have it. CI requires "soulbinding OK". */
public final class SoulbindTest {
    private SoulbindTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    /** Ticks of the real game: what listens to a player's tick listens here too. */
    private static void step(ServerPlayer p, int ticks) { for (int i = 0; i < ticks; i++) { p.tickCount++; ItemSoul.tick(p); Bonds.tick(p); if (Rite.busy(p)) Rite.tick(p); } }
    private static ItemStack hold(ServerPlayer p) { return p.getMainHandItem(); }
    private static void wear(ServerPlayer p, int uses) { for (int i = 0; i < uses; i++) { hold(p).setDamageValue(hold(p).getDamageValue() + 1); step(p, ItemSoul.PACE); } }
    /** Plays the ritual: sneaks this many ticks after the lights touch. */
    private static void dance(ServerPlayer p, double off) {
        for (int i = 0; i < 1300 && Rite.busy(p); i++) {
            double left = Rite.until(p);
            p.setShiftKeyDown(off <= 0 ? left <= -off + 1 : left > Rite.PERIOD[0] / 4.0 && left < Rite.PERIOD[0] / 2.0);
            step(p, 1);
        }
        p.setShiftKeyDown(false);
    }

    public static String test(ServerLevel l) {
        ServerPlayer a = null, b = null; String stage = "joining";
        var at = l.getRespawnData().pos().atY(240);
        var floor = BlockPos.betweenClosed(at.offset(-6, 0, -6), at.offset(6, 0, 6));
        for (var x : floor) l.setBlockAndUpdate(x, Blocks.STONE.defaultBlockState());
        try {
            a = Mock.join(l, "bound", at.getX() + .5, at.getY() + 1, at.getZ() + .5);
            b = Mock.join(l, "thief", at.getX() + 4.5, at.getY() + 1, at.getZ() - 4.5);
            var inv = a.getInventory(); inv.clearContent(); b.getInventory().clearContent(); inv.setSelectedSlot(0);

            stage = "use"; inv.setItem(0, new ItemStack(Items.IRON_SWORD)); step(a, 1);
            for (int i = 0; i < 100; i++) { hold(a).setDamageValue(hold(a).getDamageValue() + 1); step(a, 1); }
            check(ItemSoul.data(hold(a)).getIntOr("uses", 0) == 1, "swinging fast counts " + ItemSoul.data(hold(a)));
            step(a, ItemSoul.PACE); wear(a, ItemSoul.USES);
            check(!ItemSoul.awake(hold(a)) && ItemSoul.percent(hold(a)) == 70, "use alone gives " + ItemSoul.percent(hold(a)) + "%");
            check(!Rite.start(a, at) && !Soulbound.is(hold(a)), "bound while asleep");
            stage = "repairs"; int q = ItemSoul.quarter(hold(a));
            for (int i = 1; i <= ItemSoul.REPAIRS; i++) {
                check(!ItemSoul.awake(hold(a)), "awake after " + (i - 1) + " repairs");
                var fixed = hold(a).copy(); fixed.setDamageValue(fixed.getDamageValue() - q);   // an anvil hands back another stack
                inv.setItem(0, ItemStack.EMPTY); step(a, 20); inv.setItem(0, fixed); step(a, 40);
            }
            check(ItemSoul.awake(hold(a)) && !ItemSoul.data(hold(a)).getStringOr("name", "").isEmpty(), "still asleep: " + ItemSoul.data(hold(a)));
            check(!Soulbound.is(hold(a)), "bound without the ritual");
            var bread = new ItemStack(Items.BREAD); check(!ItemSoul.can(bread), "bread with a soul");
            var relic = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("eternia_relics:mjolnir")));
            check(ItemSoul.can(relic) && ItemSoul.awake(relic) && !Soulbound.is(relic), "a relic has no old soul, or is bound by itself");

            stage = "the circle"; a.setYRot(0); var fire = at.above().south(3);
            l.setBlockAndUpdate(fire, Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            check(!Rite.start(a, fire), "no candles needed");
            check(Rite.build(a).equals(fire) && Rite.candles(l, fire) == 4, "the circle has " + Rite.candles(l, fire) + " candles");
            check(Rite.start(a, fire) && !Rite.start(b, fire), "the ritual does not start, or for two at once");
            stage = "missing"; dance(a, 1); check(!Rite.busy(a) && !Soulbound.is(hold(a)) && hold(a).is(Items.IRON_SWORD), "bound by missing");
            stage = "idling"; Rite.start(a, fire); step(a, 1300); check(!Rite.busy(a) && !Soulbound.is(hold(a)), "bound by waiting");
            stage = "being hit"; Rite.start(a, fire); step(a, 60); a.damageCooldownTime = 0; a.setInvulnerableTime(0); a.hurtServer(l, a.damageSources().generic(), 1); check(!Rite.busy(a), "a blow does not break it off");
            stage = "putting it away"; Rite.start(a, fire); step(a, 60); inv.setSelectedSlot(1); step(a, 1); check(!Rite.busy(a), "goes on with an empty hand"); inv.setSelectedSlot(0);
            stage = "the ritual"; check(Rite.start(a, fire), "no second try"); dance(a, 0);
            check(Soulbound.is(hold(a)) && Bonds.used(a) == 1, "not bound: " + ItemSoul.data(hold(a)));
            check(l.getEntitiesOfClass(net.minecraft.world.entity.Display.class, new AABB(fire).inflate(6)).isEmpty(), "lights stayed behind");
            check(!Rite.start(a, fire), "bound twice");
            String name = ItemSoul.name(hold(a));

            stage = "a thief"; b.getInventory().setItem(4, hold(a)); inv.setItem(0, ItemStack.EMPTY); step(b, 20);
            check(b.getInventory().isEmpty(), "the thief keeps it"); step(a, 5);
            check(inv.countItem(Items.IRON_SWORD) == 1 && Soulbound.is(inv.getItem(0)), "it did not come home");
            stage = "a thief with a packed bag"; var bag = new ItemStack(Items.BUNDLE); var mine = inv.getItem(0); inv.setItem(0, ItemStack.EMPTY);
            bag.set(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, net.minecraft.world.item.component.BundleContents.EMPTY.copyWithContents(java.util.stream.Stream.of(mine)));
            var box = new ItemStack(Items.SHULKER_BOX); box.set(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.fromItems(java.util.List.of(new ItemStack(Items.APPLE), bag, new ItemStack(Items.STICK))));
            b.getInventory().setItem(4, box); step(b, 20); step(a, 5);
            var others = b.getInventory().getItem(4).get(net.minecraft.core.component.DataComponents.CONTAINER).itemCopies().toList();
            check(inv.countItem(Items.IRON_SWORD) == 1 && Soulbound.is(inv.getItem(0)), "it stays packed away");
            check(others.size() == 3 && others.get(0).is(Items.APPLE) && others.get(2).is(Items.STICK) && others.get(1).get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS).size() == 0, "the thief's own things: " + others);
            b.getInventory().clearContent();
            stage = "a thief while the owner is away"; var taken = inv.getItem(0); inv.setItem(0, ItemStack.EMPTY); b.getInventory().setItem(4, taken);
            l.getServer().getPlayerList().remove(a); step(b, 20); check(b.getInventory().isEmpty(), "the thief keeps it");
            a = Mock.again(a); inv = a.getInventory(); inv.setSelectedSlot(0); step(a, 5); check(inv.countItem(Items.IRON_SWORD) == 1, "it is lost while its owner is away");
            for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(Items.IRON_SWORD)) taken = inv.getItem(i);
            inv.clearContent(); inv.setItem(0, taken);   // a newcomer gets a satchel, too

            stage = "on the ground"; var drop = new ItemEntity(l, at.getX() + .5, at.getY() + 1, at.getZ() + .5, inv.getItem(0)); inv.setItem(0, ItemStack.EMPTY); l.addFreshEntity(drop); drop.setPickUpDelay(0);
            drop.hurtServer(l, l.damageSources().lava(), 100); check(!drop.isRemoved(), "burned");
            drop.playerTouch(b); check(b.getInventory().isEmpty(), "picked up by a stranger");
            drop.playerTouch(a); check(inv.countItem(Items.IRON_SWORD) == 1, "its owner can't pick it up");
            stage = "the void"; drop = new ItemEntity(l, at.getX() + .5, l.getMinY() - 70, at.getZ() + .5, inv.getItem(0)); inv.setItem(0, ItemStack.EMPTY); l.addFreshEntity(drop); drop.discard(); step(a, 5);
            check(inv.countItem(Items.IRON_SWORD) == 1, "lost in the void");

            stage = "full bags"; var sword = inv.getItem(0).copy(); for (int i = 0; i < 36; i++) inv.setItem(i, new ItemStack(Items.DIRT, 64));
            Bonds.keep(a, sword, 0); step(a, 10); check(inv.countItem(Items.IRON_SWORD) == 0 && inv.countItem(Items.DIRT) == 36 * 64, "it pushed something out");
            inv.clearContent(); step(a, 5); check(inv.getItem(0).is(Items.IRON_SWORD), "not back in its slot");

            stage = "breaking"; hold(a).setDamageValue(hold(a).getMaxDamage() - 1); hold(a).hurtAndBreak(5, a, EquipmentSlot.MAINHAND);
            step(a, 20); check(inv.isEmpty(), "it did not break"); long time = l.getServer().overworld().getGameTime();
            var rest = a.getPersistentData().getCompoundOrEmpty(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getListOrEmpty("eternia_soulbound");
            check(rest.size() == 1 && rest.getCompoundOrEmpty(0).getLongOr("at", 0) == time + Bonds.REST, "it does not rest: " + rest);
            rest.getCompoundOrEmpty(0).putLong("at", time); step(a, 5);
            check(inv.countItem(Items.IRON_SWORD) == 1 && name.equals(ItemSoul.name(inv.getItem(0))), "it did not come back");
            inv.setSelectedSlot(0); int worn = inv.getItem(0).getDamageValue(); step(a, 1200); check(inv.getItem(0).getDamageValue() < worn, "it does not mend");

            stage = "slots"; for (int i = 1; i < Bonds.slots(a); i++) { var s = new ItemStack(Items.SHIELD); inv.setItem(i, s); check(Bonds.bind(a, s), "slot " + i + " is closed"); }
            var extra = new ItemStack(Items.BOW); check(!Bonds.bind(a, extra) && !Soulbound.is(extra), "more things than slots");
            UUID id = Bonds.id(inv.getItem(1)); check(!Bonds.release(b, id) && !Bonds.ask(b, id), "a stranger can let go of it");
            var far = inv.getItem(1); inv.setItem(1, ItemStack.EMPTY);
            check(Bonds.release(a, id) && Bonds.used(a) == Bonds.slots(a) - 1 && !Soulbound.is(far) && Bonds.bind(a, extra), "the slot is not free again");
            b.getInventory().setItem(0, far); step(b, 20); check(b.getInventory().countItem(Items.SHIELD) == 1 && !ItemSoul.data(far).contains("bond"), "a thing that was let go still flies home");
            return "soulbinding OK (use, repairs, ritual, thieves, void, full bags, breaking, slots)";
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("soulbinding test", e);
            return "soulbinding FAILED: " + stage + ": " + e.getMessage();
        } finally {
            for (var p : java.util.Arrays.asList(a, b)) if (p != null) Mock.leave(p);
            for (var x : BlockPos.betweenClosed(at.offset(-6, 0, -6), at.offset(6, 1, 6))) l.setBlockAndUpdate(x, Blocks.AIR.defaultBlockState());
        }
    }
}
