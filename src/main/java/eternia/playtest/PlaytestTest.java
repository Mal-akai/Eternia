package eternia.playtest;

import eternia.artisans.PlayerPoints;
import eternia.creation.Creation;
import eternia.dev.Mock;
import eternia.progress.Progress;
import eternia.race.Physiology;
import eternia.race.PlaytestRace;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Launch test: every button's command is real, only testers may press, and the resets really reset. */
public final class PlaytestTest {
    private PlaytestTest() {}

    private static final List<String> BAD = new ArrayList<>();
    private static void rights(ServerPlayer p, boolean operator) {
        var list = p.level().getServer().getPlayerList();
        if (operator) list.op(p.nameAndId()); else list.deop(p.nameAndId());
    }
    private static void check(boolean ok, String what) { if (!ok) BAD.add(what); }
    private static void press(ServerPlayer p, String command) { check(TestMenu.find(command) != null, "no button for " + command);
        String said = Playtest.press(p, command).getString();
        check(!said.contains("unexpected error") && !said.startsWith("Finish your character"), command + " said: " + said);
    }

    /** Presses every button once and lists the ones that refuse. Slow and messy, so only for PLAYTEST_ONLY runs. */
    public static String sweep(ServerLevel l) {
        var at = l.getRespawnData().pos();
        var p = Mock.join(l, "sweeper", at.getX() + .5, l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) + 1, at.getZ() + .5);
        rights(p, true); Backup.of(l.getServer()).on(true);
        var refused = new ArrayList<String>();
        int pressed = 0;
        var spot = p.position();
        for (var page : TestMenu.pages()) for (var e : page.entries()) {
            pressed++;
            if (!p.isAlive()) { refused.add("died before " + e.command()); break; }
            p.teleportTo(l, spot.x, spot.y, spot.z, java.util.Set.of(), 0, 0, true);
            long before = System.nanoTime();
            Component said = Playtest.press(p, e.command());
            long ms = (System.nanoTime() - before) / 1000000;
            boolean red = said.getStyle().getColor() != null && said.getStyle().getColor().getValue() == 0xff5555;
            if (red || ms > 1500) refused.add(e.command().replace('\n', ';') + " (" + ms + " ms): " + said.getString());
            if (page.name().equals("Creatures")) Playtest.creatures(p);
            if (page.name().equals("Items")) p.getInventory().clearContent();
        }
        rights(p, false); Mock.leave(p);
        return "playtest sweep pressed " + pressed + ", refused: " + String.join("\n  ", refused);
    }

    public static String test(ServerLevel l) {
        BAD.clear();
        int buttons = 0;
        var at = l.getRespawnData().pos();
        var p = Mock.join(l, "tester", at.getX() + .5, 200, at.getZ() + .5);
        try {
            var commands = l.getServer().getCommands().getDispatcher();
            var gm = p.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
            var seen = new java.util.HashSet<String>();
            for (var page : TestMenu.pages()) for (var e : page.entries()) {
                buttons++;
                if (!seen.add(e.command())) BAD.add("twice: " + e.command());
                for (String line : e.command().split("\n")) {
                    var parsed = commands.parse(line, gm);
                    boolean whole = !parsed.getReader().canRead() && parsed.getExceptions().isEmpty();
                    var last = parsed.getContext().getLastChild();
                    if (!whole || last.getCommand() == null) BAD.add("not a command: " + line);
                }
            }

            // Two locks: the menu must be on in this world, and the player must be an operator. Everyone else cannot even see it.
            var backup = Backup.of(l.getServer());
            check(!backup.on(), "the menu was on in a new world");
            backup.on(true);
            Playtest.press(p, "gamemode creative");
            check(!p.isCreative() && !backup.has(p), "a player who is no operator used the menu");
            for (String c : List.of("playtest", "playtest on", "playtest heal", "playtest race elf", "playtest undo @s"))
                check(commands.parse(c, p.createCommandSourceStack()).getContext().getNodes().isEmpty(), "a player who is no operator can see /" + c);
            rights(p, true); backup.on(false);
            Playtest.press(p, "gamemode creative");
            p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "playtest race elf");
            check(!p.isCreative() && !backup.has(p) && !Physiology.race(p).equals("elf"), "the menu worked while it was off");
            p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "playtest on");
            check(backup.on(), "an operator could not turn it on");
            Playtest.press(p, "op @s");
            check(!backup.has(p), "a command that is not on the menu ran");

            // A character with something to lose.
            p.getInventory().setItem(3, new ItemStack(Items.DIAMOND, 7));
            p.getInventory().setItem(38, new ItemStack(Items.IRON_CHESTPLATE));
            p.experienceLevel = 12;
            PlayerPoints.grant(p, 33);
            PlayerPoints.learn(p, "dash");
            PlaytestRace.become(p, "elf");
            Progress.autoSlot(p, "dash");
            p.getFoodData().setFoodLevel(9);
            var journal = PlayerPoints.journal(p).copy();
            var keys = List.copyOf(p.getData(Progress.SLOTTED));
            double x = p.getX(), y = p.getY();

            for (String race : PlaytestRace.ALL) {
                String button = race.equals("demon") ? "playtest race demon\ndemonkind @s 5 wrath" : "playtest race " + race;
                press(p, button);
                check(Physiology.race(p).equals(race), "race " + race + " became " + Physiology.race(p));
            }
            check(Physiology.race(p).equals("demon") && eternia.race.Demon.tier(p) == 5, "demon tier");
            press(p, "playtest race dragon\nplaytest flight");
            check(PlayerPoints.skills(p).stream().noneMatch(s -> s.startsWith("demon_")), "demon skills stayed on a half-dragon");
            press(p, "eternia admin maxout");
            press(p, "gamemode creative");
            check(p.isCreative(), "creative button");
            press(p, "eternia_ability power_house_rules 100");
            check(PlayerPoints.journal(p).getStringOr("package", "").equals("power_house_rules"), "ability button");
            press(p, "clear @s");
            press(p, "give @s eternia_glory:god_coin 64");

            // Reset my powers: same person, nothing earned.
            press(p, "playtest powers");
            var j = PlayerPoints.journal(p);
            check(Physiology.race(p).equals("dragon") && j.getStringOr("package", "").equals("power_house_rules") && !Creation.pending(p), "power reset changed who they are: " + Physiology.race(p) + " " + j.getStringOr("package", "") + " " + Creation.pending(p));
            check(PlayerPoints.soulNodes(p).isEmpty() && PlayerPoints.skills(p).isEmpty() && j.getIntOr("body", 0) == 0 && j.getIntOr("packageMastery", 0) == 0 && PlayerPoints.taoBase(p) <= 100, "power reset kept powers: "
                + PlayerPoints.skills(p) + " body " + j.getIntOr("body", 0) + " tao " + PlayerPoints.taoBase(p));

            // Practice dummy and the clean-up.
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            press(p, "playtest dummy");
            var dummies = l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(8), m -> m.entityTags().contains(Playtest.DUMMY));
            check(dummies.size() == 1, "dummies " + dummies.size());
            for (var d : dummies) { d.hurtServer(l, l.damageSources().playerAttack(p), 5000); check(d.isAlive() && d.getHealth() == d.getMaxHealth(), "the dummy was hurt"); }
            press(p, "playtest creatures");
            check(dummies.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved), "the dummy stayed");

            // Heal.
            p.setHealth(1); p.getFoodData().setFoodLevel(2); eternia.world.Exposure.set(p, 3);
            press(p, "playtest heal");
            check(p.getHealth() == p.getMaxHealth() && p.getFoodData().getFoodLevel() == 20 && eternia.world.Exposure.level(p) == 0 && PlayerPoints.mana(p) == PlayerPoints.manaMax(p), "heal: " + p.getHealth() + "/" + p.getMaxHealth() + " food " + p.getFoodData().getFoodLevel() + " tired " + eternia.world.Exposure.level(p) + " mana " + PlayerPoints.mana(p) + "/" + PlayerPoints.manaMax(p));

            // New character.
            press(p, "playtest fresh");
            check(Creation.pending(p) && Physiology.race(p).isEmpty() && p.getData(Progress.SLOTTED).stream().allMatch(String::isEmpty), "new character: race '" + Physiology.race(p) + "'");
            press(p, "playtest skip");
            check(!Creation.pending(p) && Physiology.race(p).length() > 0, "skip character creation");

            // And back to the very start, through what the world saves.
            p.teleportTo(p.getX() + 40, 220, p.getZ());
            press(p, "playtest restore");
            var now = PlayerPoints.journal(p);
            var different = new java.util.TreeSet<String>(journal.keySet()); different.addAll(now.keySet());
            different.removeIf(k -> java.util.Objects.equals(journal.get(k), now.get(k)));
            check(different.isEmpty(), "put me back changed the journal: " + different);
            check(p.getInventory().getItem(3).is(Items.DIAMOND) && p.getInventory().getItem(3).getCount() == 7 && p.getInventory().getItem(38).is(Items.IRON_CHESTPLATE)
                && p.getInventory().countItem(com.eternia.glory.GloryMod.GOD_COIN.get()) == 0, "put me back: items");
            check(p.experienceLevel == 12 && p.getFoodData().getFoodLevel() == 9 && !p.isCreative() && keys.equals(p.getData(Progress.SLOTTED)), "put me back: xp, food, mode or keys " + p.getData(Progress.SLOTTED));
            check(Math.abs(p.getX() - x) < .01 && Math.abs(p.getY() - y) < .01, "put me back: place");
            check(Physiology.race(p).equals("elf") && !Backup.of(l.getServer()).has(p), "put me back: race or a save left behind");
            // Someone who loses their rights halfway: locked out at once, and an operator (here the server) can still undo their tests.
            press(p, "gamemode creative");
            rights(p, false); backup.on(false);
            Playtest.press(p, "gamemode spectator");
            check(p.isCreative(), "a player who lost their rights still used the menu");
            l.getServer().getCommands().performPrefixedCommand(l.getServer().createCommandSourceStack(), "playtest undo " + p.getScoreboardName());
            check(!p.isCreative() && !backup.has(p), "undo did not put them back");
        } catch (RuntimeException e) {
            eternia.dev.Smoke.LOG.error("playtest tools test failed", e);
            BAD.add(e.toString());
        } finally { Backup.of(l.getServer()).on(false); rights(p, false); Mock.leave(p); }
        return BAD.isEmpty() ? "playtest tools OK: " + buttons + " buttons" : "playtest tools FAILED: " + BAD;
    }
}
