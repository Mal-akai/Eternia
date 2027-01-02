package eternia.death;

import eternia.artisans.PlayerPoints;
import eternia.dev.Mock;
import eternia.soulbind.Soulbound;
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

    private static ServerPlayer die(ServerPlayer p) { return die(p, p.damageSources().genericKill()); }
    private static ServerPlayer die(ServerPlayer p, net.minecraft.world.damagesource.DamageSource by) {
        kill(p, by);
        p.connection.handleClientCommand(new net.minecraft.network.protocol.game.ServerboundClientCommandPacket(net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        var next = p.connection.player;
        next.connection.markClientLoaded(); next.hasChangedDimension(); next.setInvulnerableTime(0);
        return next;
    }
    private static void kill(ServerPlayer p, net.minecraft.world.damagesource.DamageSource by) {
        SoulRun.shield(p, 0);
        p.connection.markClientLoaded(); p.hasChangedDimension(); p.damageCooldownTime = 0; p.setInvulnerableTime(0);
        p.hurtServer((ServerLevel) p.level(), by, by.getEntity() == null ? Float.MAX_VALUE : 200);   // a bigger blow would break the chestplate
        check(!p.isAlive(), "would not die, health " + p.getHealth() + ", loaded " + p.connection.hasClientLoaded() + ", moving " + p.isChangingDimension() + " at " + p.position());
    }
    private static void go(ServerPlayer p, double z) { p.teleportTo((ServerLevel) AT_LEVEL, AT.getX() + .5, AT.getY() + 1, AT.getZ() + z, Set.of(), 0, 0, true); p.setOnGround(true); }
    private static ServerLevel AT_LEVEL;
    private static void step(ServerPlayer p, int ticks) { for (int i = 0; i < ticks; i++) { p.tickCount++; Fallen.tick(p); eternia.soulbind.Bonds.tick(p); } }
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
            if (!SoulRun.busy(p)) { check(SoulRun.shown == 0, "the gauge stays on the screen after the Reaper won"); return -1; }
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
            stage = "a dog for coins"; go(a, 4.5); int id0 = Fallen.id(body);
            check(!DeathNet.act(a, new DeathNet.Act(DeathNet.DOG, id0)) && !DeathNet.act(a, new DeathNet.Act(DeathNet.BRIBE, id0)) && !Dogs.out(a), "a dog that works for free");
            eternia.economy.Money.reward(a, Dogs.PRICE + 7);
            check(DeathNet.act(a, new DeathNet.Act(DeathNet.DOG, id0)) && eternia.economy.Money.balance(a) == 7 && Dogs.away(a, body) == Dogs.PAID / 20, "paid, and left with " + eternia.economy.Money.balance(a) + ", away " + Dogs.away(a, body));
            check(!SoulRun.start(a, body) && !Dogs.send(a, body, false), "a run or a second dog at the same time"); step(a, 100); check(Fallen.waiting(a), "back too early");
            a.getInventory().clearContent(); Dogs.hurry(a); step(a, 140); check(packed(a) && !Fallen.waiting(a) && !Dogs.out(a), "the dog brought " + told(a));
            stage = "a dog for bones, over a logout"; go(a, .5); a = die(a); go(a, 4.5); a.getInventory().setItem(9, new ItemStack(Items.BONE, Dogs.BONES + 1));
            check(Dogs.send(a, Fallen.list(a).get(0), true) && a.getInventory().countItem(Items.BONE) == 1, "bones left " + a.getInventory().countItem(Items.BONE)); a.getInventory().clearContent(); step(a, 20);
            a = Mock.again(a); go(a, 4.5); check(Dogs.out(a), "the dog forgot, " + told(a) + Fallen.data(a)); Dogs.hurry(a); step(a, 200); check(packed(a) && !Fallen.waiting(a), "after a logout the dog brought " + told(a));
            check(l.getEntitiesOfClass(net.minecraft.world.entity.animal.wolf.Wolf.class, new net.minecraft.world.phys.AABB(AT).inflate(24), w -> w.entityTags().contains(Fallen.MARK)).isEmpty(), "a dog stayed behind");
            stage = "the bell"; check(!Fallen.ring(a), "a bell for nothing"); go(a, .5); a = die(a); go(a, 4.5); check(Fallen.ring(a) && packed(a), "the bell brought " + told(a));

            stage = "a safe zone"; var zones = Zones.Drawn.of(l); zones.draw(l, a.position(), Zones.Zone.SAFE, 12); Fallen.calm(a); int whole = taoOf(a);
            float well = a.getHealth(); a.damageCooldownTime = 0; a.hurtServer(l, a.damageSources().playerAttack(b), 3); check(a.getHealth() == well, "players can fight in a safe zone");
            go(a, .5); a = die(a); go(a, 4.5); step(a, 10); check(packed(a) && !Fallen.waiting(a) && taoOf(a) == whole && Fallen.streak(a) == 0, "a death in a safe zone cost something: " + told(a));
            zones.wipe(l, a.position());
            stage = "a dead zone"; zones.draw(l, a.position(), Zones.Zone.DEAD, 12); go(a, .5); a = die(a); body = Fallen.list(a).get(0); go(a, 4.5); a.getInventory().setItem(9, new ItemStack(Items.BONE, 64));
            check(!SoulRun.start(a, body) && !Dogs.send(a, body, true) && !Fallen.ring(a) && a.getInventory().countItem(Items.BONE) == 64, "a shortcut out of a dead zone"); a.getInventory().clearContent();
            for (int i = 0; i <= Fallen.RAISE; i += 4) { b.tickCount += 4; Fallen.raise(b, a, body); } check(Fallen.waiting(a) && Fallen.standup(b) != null, "pulled out without asking");
            check(Fallen.standup(a) == null && packed(a) && a.position().distanceTo(Fallen.at(body)) < 1, "said yes: " + told(a));
            stage = "revived at once"; go(a, .5); kill(a, a.damageSources().genericKill()); body = Fallen.list(a).get(0); for (int i = 0; i <= Fallen.RAISE; i += 4) { b.tickCount += 4; Fallen.raise(b, a, body); }
            a = a.connection.player; a.connection.markClientLoaded(); a.hasChangedDimension(); a.setInvulnerableTime(0);
            check(a.isAlive() && packed(a) && !Fallen.waiting(a) && a.position().distanceTo(died) < 2 && SoulRun.shielded(a), "revived: " + told(a)); zones.wipe(l, a.position()); check(Zones.of(a) == Zones.Zone.WILD, "still " + Zones.of(a));

            stage = "a dungeon that is over"; go(a, .5); a = die(a); go(a, 4.5); body = Fallen.list(a).get(0); body.putInt("zone", Zones.Zone.DEAD.ordinal()); body.putString("run", java.util.UUID.randomUUID().toString()); var door = new net.minecraft.nbt.CompoundTag(); Fallen.place(door, l, died.add(300, 0, 0)); body.put("door", door); step(a, 21);
            check(Fallen.zone(body) == Zones.Zone.WILD && !body.contains("run") && Fallen.at(body).distanceTo(died) > 299 && Fallen.stuck(a, body) == null && Fallen.ring(a) && packed(a), "kept its body: " + told(a));

            stage = "a beast that is gone"; go(a, .5); a = die(a); go(a, 4.5); body = Fallen.list(a).get(0); body.putInt("zone", Zones.Zone.DEAD.ordinal()); body.putString("beast", "aurelith"); body.putString("beastId", java.util.UUID.randomUUID().toString()); step(a, 21);
            check(Fallen.zone(body) == Zones.Zone.WILD && Fallen.at(body).distanceTo(died) < 2 && Fallen.ring(a) && packed(a), "still holds the body: " + told(a));

            stage = "a room that will not last"; var room = l.getServer().getLevel(eternia.progress.Sanctum.DIMENSION); pack(a);
            a.teleportTo(room, .5, 100, .5, Set.of(), 0, 0, true); a = die(a); body = Fallen.list(a).get(0);
            check(body.getStringOr("dim", "").equals("minecraft:overworld") && Fallen.zone(body) == Zones.Zone.SAFE, "left in " + body.getStringOr("dim", "")); body.putInt("zone", 1);
            go(a, .5); step(a, 25);   // where somebody wakes up is random: next to the body, which lies at 4.5, they would take it
            check(Fallen.list(a).contains(body), "took its own body from " + a.position());
            stage = "a friend"; a.teleportTo(l, AT.getX() + 300, AT.getY(), AT.getZ(), Set.of(), 0, 0, true);
            l.waitForEntities(net.minecraft.world.level.ChunkPos.containing(AT), 1);
            // Bodies are only shown where things move, and the friend's chunk gets there a while after its entities are loaded: later on a slow computer.
            long since = System.nanoTime(); l.getServer().managedBlock(() -> l.isPositionEntityTicking(AT) || System.nanoTime() - since > 20_000_000_000L);
            check(l.isPositionEntityTicking(AT), "the friend's chunk never woke up, friend at " + b.position()); String seen = Fallen.figures(a, l, body, b) + " | "; step(a, 25); seen += Fallen.figures(a, l, body, b);
            check(!l.getEntitiesOfClass(net.minecraft.world.entity.decoration.Mannequin.class, new net.minecraft.world.phys.AABB(AT).inflate(8)).isEmpty(), "a friend beside it can't see the body while its owner is far away: " + seen + "; friend at " + b.position() + ", body at " + Fallen.at(body) + ", awake " + l.isPositionEntityTicking(BlockPos.containing(Fallen.at(body))) + ", shown " + Fallen.show(a, l, body));
            check(eternia.progress.Abilities.foes(b, 24).stream().noneMatch(Fallen::figure), "a body counts as a foe");
            go(a, 4.5); Fallen.found(b, a, body); check(packed(a) && !Fallen.waiting(a), "the friend kept it");

            stage = "looting"; go(a, .5); go(b, -1.5); var relic = new ItemStack(Items.GOLDEN_SWORD); a.getInventory().setItem(5, relic); check(eternia.soulbind.Bonds.bind(a, relic), "could not bind it");
            int before = taoOf(a); b.getInventory().clearContent(); a = die(a, a.damageSources().playerAttack(b)); body = Fallen.list(a).get(0); go(a, 4.5);
            check(Loot.held(a, body) == 60 && !SoulRun.start(a, body) && a.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "called away at once, held " + Loot.held(a, body));
            a.getInventory().setItem(9, new ItemStack(Items.BONE, 64)); check(!Dogs.send(a, body, true) && !Fallen.ring(a) && a.getInventory().countItem(Items.BONE) == 64, "fetched at once"); a.getInventory().clearContent();
            check(!Loot.open(a, a, body) && Loot.open(b, a, body), "the killer can't open it");
            var chest = b.containerMenu; int things = 0; for (int i = 0; i < 54; i++) { check(!Soulbound.is(chest.getSlot(i).getItem()), "a soulbound thing is on offer"); if (chest.getSlot(i).hasItem()) things++; }
            check(things == 4 && !chest.getSlot(50).mayPlace(relic), things + " things on offer");
            chest.quickMoveStack(b, 0); check(b.getInventory().countItem(Items.DIAMOND_SWORD) == 1 && Fallen.items(a, body).size() == 3, "the sword is in two places or none: " + Fallen.list(a));
            go(a, .5); step(a, 5);   // the owner walks up while the killer still looks
            check(b.containerMenu != chest && a.getInventory().countItem(Items.DIAMOND_SWORD) == 0 && a.getInventory().getItem(5).is(Items.GOLDEN_SWORD) && a.getInventory().countItem(Items.BREAD) == 33 && !Fallen.waiting(a) && taoOf(a) == before, "the rest: " + told(a));
            check(!chest.stillValid(b), "the screen still works after the owner took the body");
            stage = "looting it all"; b.getInventory().clearContent(); a.getInventory().clearContent(); pack(a); a = die(a, a.damageSources().playerAttack(b)); body = Fallen.list(a).get(0); go(a, 4.5);
            Loot.open(b, a, body); chest = b.containerMenu; for (int i = 0; i < 54; i++) chest.quickMoveStack(b, i); b.closeContainer();
            check(!Fallen.waiting(a) && a.getInventory().isEmpty() && taoOf(a) == before && b.getInventory().countItem(Items.BREAD) == 33 && b.getInventory().countItem(Items.SHIELD) == 1, "looting everything left " + told(a));
            stage = "only soulbound things left"; b.getInventory().clearContent(); go(a, .5); pack(a); a.getInventory().setItem(5, relic.copy()); a = die(a, a.damageSources().playerAttack(b)); body = Fallen.list(a).get(0); go(a, 4.5);
            Loot.open(b, a, body); chest = b.containerMenu; for (int i = 0; i < 54; i++) chest.quickMoveStack(b, i); b.closeContainer();
            check(!Fallen.waiting(a), "a soulbound thing stayed in the body"); go(a, .5); step(a, 5); check(a.getInventory().getItem(5).is(Items.GOLDEN_SWORD) && !Fallen.waiting(a), "the soulbound sword is gone");
            stage = "a soulbound thing in a bundle"; var bag = new ItemStack(Items.BUNDLE); bag.set(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS, net.minecraft.world.item.component.BundleContents.EMPTY.copyWithContents(java.util.stream.Stream.of(relic.copy())));   // a sword fills it
            a.getInventory().clearContent(); a.getInventory().setItem(3, bag); a = die(a); body = Fallen.list(a).get(0); go(a, 4.5); step(a, 5);
            check(a.getInventory().countItem(Items.GOLDEN_SWORD) == 1 && Fallen.items(a, body).size() == 1 && Fallen.items(a, body).get(0).get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS).size() == 0, "left packed in the body: " + Fallen.list(a));
            go(a, .5); step(a, 5);
            stage = "running away"; b.getInventory().clearContent(); a.getInventory().clearContent(); pack(a); a.getInventory().setItem(5, relic.copy()); a = die(a, a.damageSources().playerAttack(b)); go(a, 4.5); a = Mock.again(a);
            var dropped = l.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(AT).inflate(8));
            check(dropped.size() == 4 && !Fallen.waiting(a), "leaving the game saved the loot: " + dropped + Fallen.list(a)); dropped.forEach(Entity::discard);
            go(a, .5); step(a, 5); check(a.getInventory().countItem(Items.GOLDEN_SWORD) == 1 && a.getInventory().countItem(Items.BREAD) == 0, "after leaving: " + told(a)); go(b, -3.5); a.getInventory().clearContent(); pack(a);

            stage = "a run"; Fallen.calm(a); go(a, .5); a = die(a); body = Fallen.list(a).get(0); int id = Fallen.id(body);
            go(a, 4.5); Vec3 from = a.position();
            check(DeathNet.act(a, new DeathNet.Act(DeathNet.RUN, id)) && a.isSpectator(), "no ghost");
            double t = fly(a, SoulRun.GLIDE, true); check(t > 0, "caught at a walk with every light"); times += String.format("every light %.0fs", t);
            check(SoulRun.finish(a, true) && SoulRun.shown == 0 && !a.isSpectator() && a.position().distanceTo(died) < 1 && packed(a) && !Fallen.waiting(a), "did not stand up at the body but at " + a.position());
            float health = a.getHealth(); a.damageCooldownTime = 0; a.hurtServer(l, a.damageSources().generic(), 4); check(a.getHealth() == health && SoulRun.shielded(a), "not safe after standing up");

            stage = "a run home"; a = die(a); go(a, 4.5); SoulRun.start(a, Fallen.list(a).get(0));
            check(fly(a, SoulRun.DASH, false) < 0 && Fallen.waiting(a), "sprinting straight past the lights is enough");
            check(SoulRun.start(a, Fallen.list(a).get(0)), "no second try");
            t = fly(a, SoulRun.GLIDE, true); check(t > 0, "caught at a walk, second death");
            check(SoulRun.finish(a, false) && SoulRun.shown == 0 && a.gameMode.getGameModeForPlayer() == GameType.SURVIVAL && a.position().distanceTo(from) < .5 && packed(a), "home was " + a.position());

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
            return "bodies OK (walk, dogs, bell, friend, zones, looting, void, full bags, relog, keepInventory; " + times + ")";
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
