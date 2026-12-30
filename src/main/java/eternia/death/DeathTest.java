package eternia.death;

import com.eternia.glory.GloryMod;
import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/** Launch test: players die, and get everything back every way there is. CI requires "bodies OK". */
public final class DeathTest {
    private DeathTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static BlockPos AT = BlockPos.ZERO;

    private static ServerPlayer die(ServerPlayer p) {
        p.connection.markClientLoaded(); p.hasChangedDimension(); p.damageCooldownTime = 0; p.setInvulnerableTime(0);
        p.hurtServer((ServerLevel) p.level(), p.damageSources().genericKill(), Float.MAX_VALUE);
        check(!p.isAlive(), "would not die, health " + p.getHealth() + ", loaded " + p.connection.hasClientLoaded() + ", moving " + p.isChangingDimension() + " at " + p.position());
        p.connection.handleClientCommand(new net.minecraft.network.protocol.game.ServerboundClientCommandPacket(net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        var next = p.connection.player;
        next.connection.markClientLoaded(); next.hasChangedDimension(); next.setInvulnerableTime(0);
        return next;
    }
    private static void go(ServerPlayer p, double z) { p.teleportTo((ServerLevel) AT_LEVEL, AT.getX() + .5, AT.getY() + 1, AT.getZ() + z, Set.of(), 0, 0, true); p.setOnGround(true); }
    private static ServerLevel AT_LEVEL;
    private static void step(ServerPlayer p, int ticks) { for (int i = 0; i < ticks; i++) { p.tickCount++; Fallen.tick(p); } }
    private static void pack(ServerPlayer p) {
        var inv = p.getInventory(); inv.clearContent();
        var sword = new ItemStack(Items.DIAMOND_SWORD); sword.setDamageValue(77);
        inv.setItem(3, sword); inv.setItem(20, new ItemStack(Items.BREAD, 33)); inv.setItem(38, new ItemStack(Items.IRON_CHESTPLATE)); inv.setItem(40, new ItemStack(Items.SHIELD));
    }
    private static boolean packed(ServerPlayer p) {
        var inv = p.getInventory();
        return inv.getItem(3).is(Items.DIAMOND_SWORD) && inv.getItem(3).getDamageValue() == 77 && inv.getItem(20).is(Items.BREAD) && inv.getItem(20).getCount() == 33 && inv.getItem(38).is(Items.IRON_CHESTPLATE) && inv.getItem(40).is(Items.SHIELD)
            && inv.countItem(Items.BREAD) == 33 && inv.countItem(Items.DIAMOND_SWORD) == 1;
    }
    private static String told(ServerPlayer p) {
        var out = new StringBuilder();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (!p.getInventory().getItem(i).isEmpty()) out.append(i).append(": ").append(p.getInventory().getItem(i)).append(", ");
        return out + "" + taoOf(p) + " Tao, at " + p.position() + (p.isSpectator() ? " as a ghost" : "") + ", bodies " + Fallen.list(p);
    }
    private static int taoOf(ServerPlayer p) { return PlayerPoints.journal(p).getIntOr("taoLeft", 0); }

    /** Flies a ghost at this many blocks a second. Returns the seconds it took, or -1 when the Reaper won. */
    private static double fly(ServerPlayer p, double speed, boolean lights) {
        for (int i = 0; i < SoulRun.READY + SoulRun.LIMIT + 5; i++) {
            p.tickCount++;
            SoulRun.tick(p);
            if (SoulRun.choosing(p)) return (i - SoulRun.READY) / 20.0;
            if (!SoulRun.busy(p)) return -1;
            if (i < SoulRun.READY) continue;
            Vec3 off = SoulRun.next(p, lights).subtract(p.getEyePosition());
            Vec3 at = p.position().add(off.normalize().scale(Math.min(off.length(), speed / 20)));
            p.setPos(at.x, at.y, at.z);
        }
        return -1;
    }

    public static String test(ServerLevel l) {
        ServerPlayer a = null, b = null;
        AT_LEVEL = l; AT = l.getRespawnData().pos().atY(240);
        var floor = BlockPos.betweenClosed(AT.offset(-5, 0, -5), AT.offset(5, 0, 5));
        for (var at : floor) l.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
        String stage = "joining", times = "";
        try {
            a = Mock.join(l, "fallen", AT.getX() + .5, AT.getY() + 1, AT.getZ() + .5);
            b = Mock.join(l, "friend", AT.getX() + .5, AT.getY() + 1, AT.getZ() - 3.5);

            stage = "the city"; a.getPersistentData().putBoolean("eternia_capital_arrived", true);
            check(eternia.city.Capital.arrived(a), "an old mark is not read"); a.getInventory().clearContent(); a = die(a);
            check(eternia.city.Capital.arrived(a), "dying forgets the city, which would take everyone from their bed to it");
            stage = "dying"; go(a, .5); pack(a);
            PlayerPoints.journal(a).putInt("taoLeft", 10);
            Vec3 died = a.position();
            a = die(a);
            check(l.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(AT).inflate(8)).isEmpty(), "things lie on the ground");
            check(a.getInventory().isEmpty() && Fallen.list(a).size() == 1, "no body");
            CompoundTag body = Fallen.list(a).get(0);
            check(Fallen.at(body).distanceTo(died) < .1, "the body lies at " + Fallen.at(body) + ", not " + died);
            check(Fallen.tao(body) == 2 && taoOf(a) == 8, "Tao " + Fallen.tao(body) + " and " + taoOf(a));

            stage = "walking"; go(a, 4.5); step(a, 25);
            check(Fallen.waiting(a), "taken from afar");
            var figure = Fallen.show(a, l, body);
            check(figure == null || figure.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE), "the figure is not dressed");
            go(a, .5); step(a, 5);
            check(packed(a) && !Fallen.waiting(a) && taoOf(a) == 10 && (figure == null || figure.isRemoved()), "walking back gave " + told(a));

            stage = "full bags"; a = die(a); go(a, 4.5);
            for (int i = 0; i < 36; i++) a.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
            go(a, .5); step(a, 5);
            check(Fallen.waiting(a) && a.getInventory().getItem(38).is(Items.IRON_CHESTPLATE) && Fallen.items(a, Fallen.list(a).get(0)).size() == 2, "full bags kept " + Fallen.list(a));
            a.getInventory().setItem(3, ItemStack.EMPTY); a.getInventory().setItem(20, ItemStack.EMPTY); step(a, 5);
            check(packed(a) && !Fallen.waiting(a), "the rest did not come");

            stage = "nothing to lose"; a.getInventory().clearContent(); a = die(a); check(!Fallen.waiting(a) && taoOf(a) == 10, "a body with nothing in it");

            stage = "the void"; go(a, .5); a.tickCount = 19; step(a, 1); pack(a);
            a.teleportTo(l, AT.getX() + .5, l.getMinY() - 40, AT.getZ() + .5, Set.of(), 0, 0, true);
            a = die(a); body = Fallen.list(a).get(0);
            check(Fallen.at(body).distanceTo(died) < 2, "lost in the void at " + Fallen.at(body));
            stage = "paying"; go(a, 4.5);
            check(!DeathNet.act(a, new DeathNet.Act(DeathNet.PAY, Fallen.id(body))) && Fallen.waiting(a), "came home for free");
            a.getInventory().setItem(9, new ItemStack(GloryMod.GOD_COIN.get(), 2));
            check(DeathNet.act(a, new DeathNet.Act(DeathNet.PAY, Fallen.id(body))) && packed(a) && a.getInventory().countItem(GloryMod.GOD_COIN.get()) == 1 && !Fallen.waiting(a), "the coin bought nothing");

            stage = "a room that will not last"; var room = l.getServer().getLevel(eternia.progress.Sanctum.DIMENSION); pack(a);
            a.teleportTo(room, .5, 100, .5, Set.of(), 0, 0, true); a = die(a); body = Fallen.list(a).get(0);
            check(body.getStringOr("dim", "").equals("minecraft:overworld"), "left in " + body.getStringOr("dim", ""));
            stage = "a friend"; a.teleportTo(l, AT.getX() + 300, AT.getY(), AT.getZ(), Set.of(), 0, 0, true); step(a, 25);
            check(!l.getEntitiesOfClass(net.minecraft.world.entity.decoration.Mannequin.class, new net.minecraft.world.phys.AABB(AT).inflate(8)).isEmpty(), "a friend beside it can't see the body while its owner is far away");
            go(a, 4.5); Fallen.found(b, a, body); check(packed(a) && !Fallen.waiting(a), "the friend kept it");

            stage = "a run"; Fallen.calm(a); go(a, .5); a = die(a); body = Fallen.list(a).get(0); int id = Fallen.id(body);
            go(a, 4.5); Vec3 from = a.position();
            check(DeathNet.act(a, new DeathNet.Act(DeathNet.RUN, id)) && a.isSpectator(), "no ghost");
            double t = fly(a, SoulRun.GLIDE, true); check(t > 0, "caught at a walk with every light"); times += String.format("every light %.0fs", t);
            check(SoulRun.finish(a, true) && !a.isSpectator() && a.position().distanceTo(died) < 1 && packed(a) && !Fallen.waiting(a), "did not stand up at the body but at " + a.position());
            float health = a.getHealth(); a.damageCooldownTime = 0; a.hurtServer(l, a.damageSources().generic(), 4); check(a.getHealth() == health && SoulRun.shielded(a), "not safe after standing up");

            stage = "a run home"; a = die(a); go(a, 4.5); SoulRun.start(a, Fallen.list(a).get(0));
            check(fly(a, SoulRun.DASH, false) < 0 && Fallen.waiting(a), "sprinting straight past the lights is enough");
            check(SoulRun.start(a, Fallen.list(a).get(0)), "no second try");
            t = fly(a, SoulRun.GLIDE, true); check(t > 0, "caught at a walk, second death");
            check(SoulRun.finish(a, false) && a.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && a.position().distanceTo(from) < .5 && packed(a), "home was " + a.position());

            stage = "the worst Reaper"; for (int i = 0; i < 5; i++) { a = die(a); go(a, 4.5); step(a, 5); }
            go(a, .5);
            check(Fallen.streak(a) == Fallen.WORST && packed(a), "the Reaper is at " + Fallen.streak(a));
            a = die(a); go(a, 4.5); SoulRun.start(a, Fallen.list(a).get(0));
            t = fly(a, SoulRun.DASH, true); check(t > 0, "the fastest Reaper can't be beaten"); times += String.format(", fastest Reaper %.0fs", t);
            SoulRun.finish(a, false); check(packed(a), "a run from the fastest Reaper");

            stage = "leaving in the middle"; a = die(a); go(a, 4.5); from = a.position(); SoulRun.start(a, Fallen.list(a).get(0));
            for (int i = 0; i < 80; i++) { a.tickCount++; SoulRun.tick(a); }
            a = Mock.again(a); GameType mode = a.gameMode.getGameModeForPlayer();
            check(mode == GameType.SURVIVAL && !SoulRun.busy(a) && Fallen.waiting(a) && a.getAbilities().getFlyingSpeed() == .05f, "came back as " + mode);
            go(a, 4.5);

            stage = "being caught"; body = Fallen.list(a).get(0); int held = Fallen.tao(body), tao = taoOf(a);
            for (int i = 1; i <= Fallen.TRIES; i++) {
                check(Fallen.waiting(a) && SoulRun.start(a, Fallen.list(a).get(0)), "run " + i + " did not start");
                check(fly(a, 0, false) < 0 && !a.isSpectator() && a.position().distanceTo(from) < .5, "the Reaper is lazy");
            }
            check(packed(a) && !Fallen.waiting(a) && taoOf(a) == tao, "after three failures: " + told(a) + ", Tao " + tao + "+" + held + " is " + taoOf(a));

            stage = "a world that keeps things"; l.getGameRules().set(GameRules.KEEP_INVENTORY, true, l.getServer());
            a = die(a); check(!Fallen.waiting(a) && packed(a), "keepInventory lost something");
            return "bodies OK (walk, coin, friend, void, full bags, relog, keepInventory; " + times + ")";
        } catch (RuntimeException e) {
            com.mojang.logging.LogUtils.getLogger().error("bodies test", e);
            return "bodies FAILED: " + stage + ": " + e.getMessage();
        } finally {
            l.getGameRules().set(GameRules.KEEP_INVENTORY, false, l.getServer());
            for (var p : java.util.Arrays.asList(a, b)) if (p != null) Mock.leave(p);
            for (var at : floor) l.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        }
    }
}
