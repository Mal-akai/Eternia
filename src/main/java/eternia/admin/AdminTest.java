package eternia.admin;

import eternia.dev.Mock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Launch test: what a griefer does can be seen and undone, and the panel's buttons are real and only for operators. */
public final class AdminTest {
    private AdminTest() {}
    private static final List<String> BAD = new ArrayList<>();
    private static void check(boolean ok, String what) { if (!ok) BAD.add(what); }
    private static String press(ServerPlayer p, String command) { return Panel.press(p, "players", command).getString(); }

    private static void parses(ServerPlayer p, String page) {
        var commands = Staff.server(p).getCommands().getDispatcher(); var source = p.createCommandSourceStack().withPermission(LevelBasedPermissionSet.OWNER);
        for (var r : Panel.page(p, page, Component.empty(), true).rows()) {
            if ((r.flags() & PanelNet.HEAD) != 0) continue;
            String line = (r.flags() & PanelNet.TYPE) != 0 ? r.command() + " something" : r.command();
            var parsed = commands.parse(line, source);
            check(!parsed.getReader().canRead() && parsed.getExceptions().isEmpty() && parsed.getContext().getLastChild().getCommand() != null, page + " has a button that is no command: " + line);
        }
    }

    public static String test(ServerLevel l) {
        BAD.clear();
        var s = l.getServer(); var spawn = l.getRespawnData().pos(); var o = new BlockPos(spawn.getX(), 200, spawn.getZ());
        for (var at : BlockPos.betweenClosed(o.offset(-12, -2, -12), o.offset(12, 8, 12))) l.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
        for (var at : BlockPos.betweenClosed(o.offset(-12, -1, -12), o.offset(12, -1, 12))) l.setBlock(at, Blocks.STONE.defaultBlockState(), 2);
        check(!Trail.watching(), "somebody is still acting");
        var op = Mock.join(l, "admin", o.getX() + .5, o.getY(), o.getZ() + .5); var bob = Mock.join(l, "griefer", o.getX() + 3.5, o.getY(), o.getZ() + .5);
        var chest = o.offset(5, 0, 0); var slab = o.offset(6, 0, 3); var wall = o.offset(7, 0, 0);
        try {
            // Nobody but an operator gets anything.
            s.getPlayerList().deop(bob.nameAndId()); s.getPlayerList().deop(op.nameAndId());
            press(bob, "admin heal mock_griefer"); press(bob, "say hello");
            check(s.getCommands().getDispatcher().parse("admin", bob.createCommandSourceStack()).getContext().getNodes().isEmpty(), "a player can see /admin");
            s.getPlayerList().op(op.nameAndId());

            // A chest with diamonds, a torch on a wall, half a slab.
            l.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3); ((ChestBlockEntity) l.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 30)); ((ChestBlockEntity) l.getBlockEntity(chest)).setItem(1, new ItemStack(Items.BREAD, 5));
            l.setBlock(wall, Blocks.OAK_PLANKS.defaultBlockState(), 3); l.setBlock(wall.above(), Blocks.TORCH.defaultBlockState(), 3);
            l.setBlock(slab, Blocks.OAK_SLAB.defaultBlockState(), 3);
            int clean = Trail.size();
            l.setBlock(o.offset(0, 3, 0), Blocks.DIRT.defaultBlockState(), 3); l.setBlock(o.offset(0, 3, 0), Blocks.AIR.defaultBlockState(), 3);
            check(Trail.size() == clean, "changes nobody made were kept");

            // Bob takes 12 diamonds and puts 2 back, breaks the chest, the wall under the torch, doubles the slab, and blows a hole.
            var box = (ChestBlockEntity) l.getBlockEntity(chest);
            bob.containerMenu = ChestMenu.threeRows(77, bob.getInventory(), box); bob.getInventory().clearContent();
            bob.containerMenu.clicked(0, 0, ContainerInput.PICKUP, bob); bob.containerMenu.clicked(54, 0, ContainerInput.PICKUP, bob);   // all 30 into his bag
            bob.containerMenu.clicked(54, 1, ContainerInput.PICKUP, bob); bob.containerMenu.clicked(0, 0, ContainerInput.PICKUP, bob);    // half of them back
            bob.closeContainer();
            var took = Trail.at(Level.OVERWORLD, chest, 8);
            check(took.size() == 1 && took.getFirst().count == 15 && took.getFirst().item.is(Items.DIAMOND), "15 diamonds taken were counted as " + took.stream().map(c -> c.count + " " + c.item).toList());
            bob.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            bob.gameMode.destroyBlock(chest); bob.gameMode.destroyBlock(wall);
            check(l.getBlockState(chest).isAir() && l.getBlockState(wall.above()).isAir(), "Bob could not break things");
            Trail.as(bob, () -> l.setBlock(slab, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), 3));
            var tnt = new net.minecraft.world.entity.item.PrimedTnt(l, o.getX() - 6, o.getY(), o.getZ() - 6, bob); l.addFreshEntity(tnt); tnt.setFuse(1); l.tickNonPassenger(tnt); l.tickNonPassenger(tnt);
            check(l.getBlockState(o.offset(-6, -1, -6)).isAir(), "the TNT left no hole");
            var creeper = EntityTypes.CREEPER.create(l, EntitySpawnReason.COMMAND); creeper.snapTo(o.getX() + .5, o.getY(), o.getZ() + 9.5); l.explode(creeper, o.getX() + .5, o.getY(), o.getZ() + 9.5, 3, Level.ExplosionInteraction.TNT);
            check(l.getBlockState(o.offset(0, -1, 9)).isAir(), "the Creeper left no hole");

            // It is all still known after a restart.
            var who = Trail.who(bob.getUUID(), bob.getScoreboardName()); int did = Trail.find(who, null, o, -1, 0, false).size(), all = Trail.size();
            check(did > 8, "only " + did + " changes of Bob were kept");
            Trail.reopen(s);
            who = Trail.who(bob.getUUID(), bob.getScoreboardName());
            check(Trail.size() == all && Trail.find(who, null, o, -1, 0, false).size() == did, "after a restart " + Trail.size() + " of " + all + " changes are left");

            // Someone else builds in the hole: that stays. Then everything of Bob's is undone, taken back, and undone again.
            var mine = o.offset(-6, -1, -6); l.setBlock(mine, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
            for (int round = 0; round < 2; round++) {
                String said = press(op, "admin undo " + who.id() + " 60 near"); check(said.startsWith("Undoing"), "undo said: " + said); Undo.finish(s);
                box = l.getBlockEntity(chest) instanceof ChestBlockEntity b ? b : null;
                check(box != null && box.countItem(Items.DIAMOND) == 30 && box.countItem(Items.BREAD) == 5, "round " + round + ": the chest holds " + (box == null ? "nothing, it is gone" : box.countItem(Items.DIAMOND) + " diamonds, " + box.countItem(Items.BREAD) + " bread"));
                check(l.getBlockState(wall).is(Blocks.OAK_PLANKS) && l.getBlockState(wall.above()).is(Blocks.TORCH), "round " + round + ": the wall and its torch are not back");
                check(l.getBlockState(slab).is(Blocks.OAK_SLAB) && l.getBlockState(slab).getValue(SlabBlock.TYPE) == SlabType.BOTTOM, "round " + round + ": the slab is " + l.getBlockState(slab));
                check(l.getBlockState(o.offset(-7, -1, -6)).is(Blocks.STONE) && l.getBlockState(mine).is(Blocks.GOLD_BLOCK), "round " + round + ": the hole is not filled around the gold");
                check(l.getBlockState(o.offset(0, -1, 9)).isAir(), "the Creeper's hole was filled with Bob's");
                if (round == 0) { press(op, "admin redo"); Undo.finish(s); check(l.getBlockState(chest).isAir() && l.getBlockState(wall).isAir() && l.getBlockState(o.offset(-7, -1, -6)).isAir(), "the undo could not be taken back"); }
            }
            Undo.undo(Trail.find(Trail.who(null, "Creeper"), Level.OVERWORLD, o, 20, 0, false), x -> {}); Undo.finish(s);
            check(l.getBlockState(o.offset(0, -1, 9)).is(Blocks.STONE), "the Creeper's hole was not filled");

            // Frozen and muted.
            press(op, "admin freeze mock_griefer"); check(Staff.frozen(bob), "Bob is not frozen");
            float health = bob.getHealth(); bob.hurtServer(l, l.damageSources().generic(), 3); check(bob.getHealth() == health, "a frozen player was hurt");
            s.getCommands().performPrefixedCommand(bob.createCommandSourceStack(), "event leave"); press(op, "admin freeze mock_griefer"); check(!Staff.frozen(bob), "Bob is still frozen");
            press(op, "admin mute mock_griefer 5"); check(Staff.of(s).muted(bob.getStringUUID()), "Bob is not muted"); press(op, "admin mute mock_griefer 0"); check(!Staff.of(s).muted(bob.getStringUUID()), "Bob is still muted");

            // What he carried comes back, and that can be taken back too.
            bob.getInventory().clearContent(); bob.getInventory().setItem(3, new ItemStack(Items.EMERALD, 7)); Keep.add(bob, Keep.Why.DEATH);
            bob.getInventory().clearContent(); bob.getInventory().setItem(0, new ItemStack(Items.DIRT));
            var copy = Keep.of(bob).getLast(); check(copy.items() == 7, "the copy counts " + copy.items() + " items");
            press(op, "admin giveback mock_griefer " + copy.time() + " items"); check(bob.getInventory().getItem(3).getCount() == 7 && bob.getInventory().getItem(0).isEmpty(), "Bob did not get his emeralds back");
            check(Keep.of(bob).getLast().why() == Keep.Why.STAFF && Keep.of(bob).getLast().all().getCompoundOrEmpty("items").contains("0"), "what Bob had was not kept");
            press(op, "admin giveback mock_griefer " + copy.time() + " all"); check(bob.getInventory().getItem(3).getCount() == 7, "giving back everything lost the emeralds");

            // A report, a visit and the way back.
            Staff.of(s).report(bob, "test report"); int id = Staff.of(s).data.getIntOr("nextReport", 1) - 1; check(Staff.of(s).reports().size() == 1, "the report did not arrive");
            for (String page : List.of("players", "reports", "undo", "events", "settings", "server", "player/" + bob.getStringUUID(), "player/" + op.getStringUUID(), "copies/" + bob.getStringUUID(), "who/" + who.id())) parses(op, page);
            press(op, "admin report done " + id); check(Staff.of(s).reports().isEmpty(), "the report is still there");
            bob.teleportTo(l, o.getX() + 8.5, o.getY(), o.getZ() + 4.5, java.util.Set.of(), 0, 0, true); var from = op.position();
            press(op, "admin watch mock_griefer"); check(op.isSpectator() && op.distanceTo(bob) < 8, "the admin is not watching"); press(op, "admin back"); check(!op.isSpectator() && op.position().closerThan(from, 1), "the admin did not come back");

            // Switches.
            for (var x : Settings.values()) if (x.here(s) && x != Settings.WHITELIST) { boolean was = x.on(s); press(op, "admin set " + x.id() + " " + !was); boolean flipped = x.on(s) != was; press(op, "admin set " + x.id() + " " + was); check(flipped && x.on(s) == was, "the switch does nothing: " + x.title); }

            // Monster waves: Bob comes along, the waves come one after another, and he is home again.
            var home = bob.position(); op.teleportTo(l, o.getX() + .5, o.getY(), o.getZ() + .5, java.util.Set.of(), 0, 0, true); press(op, "gamemode creative"); var old = l.getDifficulty(); s.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            String said = press(op, "admin event waves"); check(Party.title() != null, "no event: " + said);
            bob.setLastHurtByMob(null); String no = Party.join(bob); check(no == null, "Bob may not come: " + no);
            Party.hurry(s, Party.WAIT); check(Party.waveNow() == 1, "no first wave");
            for (int w = 1; w <= Party.WAVES; w++) { check(Party.waveNow() == w, "wave " + Party.waveNow() + " instead of " + w); List.copyOf(Party.foes()).forEach(net.minecraft.world.entity.Entity::discard); Party.hurry(s, 1); }
            Party.hurry(s, Party.GOODBYE + 2); check(Party.title() == null && bob.position().closerThan(home, 1.5), "Bob was not sent home"); s.setDifficulty(old, true);

            check(Party.points() == 1, "points counted twice without an event"); press(op, "admin event points 5"); check(Party.points() == 2, "points do not count twice"); press(op, "admin event points 0"); check(Party.points() == 1, "points still count twice");
            // Every ability and arrow of the tests before ran through here as well.
            check(!Trail.watching(), "somebody is still acting after the test");
        } catch (Exception e) { BAD.add(e.toString()); org.slf4j.LoggerFactory.getLogger("EterniaAdmin").error("admin test", e); }
        finally {
            Party.end(s); s.getPlayerList().deop(op.nameAndId()); Mock.leave(op); Mock.leave(bob);
            for (var at : BlockPos.betweenClosed(o.offset(-12, -2, -12), o.offset(12, 8, 12))) if (!l.getBlockState(at).isAir()) l.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS);
            for (var e : l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(o).inflate(24), x -> !(x instanceof ServerPlayer))) e.discard();
        }
        return "admin tools " + (BAD.isEmpty() ? "OK" : "FAILED: " + String.join("; ", BAD));
    }
}
