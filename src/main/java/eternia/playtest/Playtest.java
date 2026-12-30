package eternia.playtest;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import eternia.artisans.PlayerPoints;
import eternia.creation.Creation;
import eternia.mythic.Mythic;
import eternia.progress.Progress;
import eternia.progress.Skills;
import eternia.race.PlaytestRace;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * TEMPORARY (GOD/Noxys, 29 Dec 2026: "make a temporary system that lets people test things easier", "with resets for that
 * menu"). A clickable menu for playtesters. To take it out before a real release, see docs/PLAYTEST_MENU.md, or set
 * {@link #ENABLED} to false, which removes the key, the command and the messages.
 *
 * <p>Locks (GOD: "can't be used unless op'd"): it is off in every world until an operator types /playtest on, and only
 * operators can see or use the command, the menu and its buttons. Every press is checked again and written to the log.
 */
public final class Playtest {
    private Playtest() {}
    public static final boolean ENABLED = true;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("EterniaPlaytest");
    static final String DUMMY = "eternia_playtest_dummy";
    static final Component OFF = Component.literal("The playtest menu is off in this world. Turn it on with /playtest on");
    static final Component NOT_YOU = Component.literal("Only operators can use the playtest menu.");

    public static void register(IEventBus bus) {
        if (!ENABLED) return;
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToServer(TestMessages.Press.TYPE, TestMessages.Press.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) press(p, m.command()); });
            r.playToClient(TestMessages.Show.TYPE, TestMessages.Show.CODEC, (m, c) -> TestClient.receive(m));
        });
        NeoForge.EVENT_BUS.addListener(Playtest::commands);
        NeoForge.EVENT_BUS.addListener(Playtest::struck);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) TestClient.install(bus);
    }

    private static boolean operator(CommandSourceStack s) { return s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER); }
    static boolean operator(ServerPlayer p) { return operator(p.createCommandSourceStack()); }
    static boolean on(ServerPlayer p) { return Backup.of(p.level().getServer()).on(); }

    static void open(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new TestMessages.Show(TestMenu.pages(), Component.empty()));
    }

    /** A button. Only commands that are on the menu run, with an operator's rights, as and at this player. Returns what it said. */
    static Component press(ServerPlayer p, String command) {
        var e = TestMenu.find(command);
        if (e == null || !p.isAlive()) return Component.empty();
        if (!operator(p) || !on(p)) {
            LOG.warn("{} tried a playtest button without {}: {}", p.getScoreboardName(), operator(p) ? "the menu being on" : "being an operator", command);
            var no = operator(p) ? OFF : NOT_YOU;
            p.sendSystemMessage(no);
            return no;
        }
        LOG.info("{} pressed {}", p.getScoreboardName(), command.replace('\n', ';'));
        var said = new ArrayList<Component>();
        boolean undo = command.equals("playtest restore") || command.equals("playtest save");
        if (Creation.pending(p) && !undo && !command.startsWith("playtest race") && !command.equals("playtest skip"))
            said.add(Component.literal("Finish your character first, or use Me > Skip character creation.").withColor(0xffff7a6b));
        else {
            var backup = Backup.of(p.level().getServer());
            if (!undo && !backup.has(p)) backup.save(p);
            var ears = new CommandSource() {
                @Override public void sendSystemMessage(Component message) { said.add(message); }
                @Override public boolean acceptsSuccess() { return true; }
                @Override public boolean acceptsFailure() { return true; }
                @Override public boolean shouldInformAdmins() { return false; }
            };
            for (String line : command.split("\n"))
                p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSource(ears).withPermission(LevelBasedPermissionSet.GAMEMASTER), line);
        }
        said.forEach(p::sendSystemMessage);
        Component last = said.isEmpty() ? Component.literal("Done.") : said.getLast();
        PacketDistributor.sendToPlayer(p, new TestMessages.Show(List.of(), last));
        return last;
    }

    // ---- the commands behind the buttons -----------------------------------------------------------------------

    @FunctionalInterface private interface Work { String on(ServerPlayer p) throws com.mojang.brigadier.exceptions.CommandSyntaxException; }
    /** Text that starts with "!" means it did not work. */
    private static int run(CommandSourceStack s, Work work) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var p = s.getPlayerOrException();
        if (!on(p)) { s.sendFailure(OFF); return 0; }
        String text = work.on(p);
        if (text.startsWith("!")) { s.sendFailure(Component.literal(text.substring(1))); return 0; }
        s.sendSuccess(() -> Emphasis.CHAT.of(text), false);
        return 1;
    }

    private static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("playtest").requires(Playtest::operator).executes(c -> {
            var p = c.getSource().getPlayerOrException();
            if (!on(p)) { c.getSource().sendFailure(OFF); return 0; }
            open(p);
            return 1;
        });
        tool(root, "save", p -> { Backup.of(p.level().getServer()).save(p); return "Saved. **Put me back** returns you to this moment."; });
        tool(root, "restore", p -> Backup.of(p.level().getServer()).restore(p) ? "You are **back to how you were** before testing." : "!Nothing to go back to. You have not tested anything since the last time.");
        tool(root, "heal", p -> { heal(p); return "Healed and refilled."; });
        tool(root, "powers", p -> { powers(p); return "Your powers start over. You kept your **race, ability and items**."; });
        tool(root, "fresh", p -> { fresh(p); return PlayerPoints.systemus(p) ? "A new soul. The **White Room** opens in a moment." : "A new soul. Systemus is dormant here, so there is no White Room."; });
        tool(root, "skip", p -> !Creation.pending(p) ? "!Your character is already made." : skip(p) ? "You are a human Adventurer." : "!Could not finish the character.");
        tool(root, "level1", p -> { PlayerPoints.journal(p).putInt("packageMastery", 0); PlayerPoints.save(p); Progress.sync(p); return "Your ability is level **1** again."; });
        tool(root, "flight", p -> PlaytestRace.trainFlight(p) ? "Flight fully trained. Open your wings with **Dragon Wings**." : "!Only half-dragons train flight.");
        tool(root, "dragon", p -> PlaytestRace.dragon(p) ? "Roar." : "!There is no room for a dragon here.");
        tool(root, "creatures", p -> "Removed **" + creatures(p) + "** creatures.");
        tool(root, "dummy", Playtest::dummy);
        tool(root, "star", p -> eternia.forging.Forging.star(p) ? "A star is falling." : "!No open natural ground within 48 blocks, or a star is already falling.");
        root.then(Commands.literal("race").then(Commands.argument("race", StringArgumentType.word())
            .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(PlaytestRace.ALL, b))
            .executes(c -> run(c.getSource(), p -> {
                String race = StringArgumentType.getString(c, "race");
                if (Creation.pending(p) && !skip(p)) return "!Could not finish the character.";
                return PlaytestRace.become(p, race) ? "You are now: **" + race + "**." : "!Unknown race.";
            }))));
        root.then(Commands.literal("scroll").then(Commands.argument("skill", StringArgumentType.word())
            .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Skills.universal(), b))
            .executes(c -> run(c.getSource(), p -> {
                String id = StringArgumentType.getString(c, "skill");
                if (!Skills.universal().contains(id)) return "!There is no such scroll.";
                p.getInventory().placeItemBackInInventory(Skills.book(id), net.minecraft.util.Prediction.SERVER_ONLY);
                return "Here is your scroll.";
            }))));
        root.then(Commands.literal("site").then(Commands.argument("site", StringArgumentType.word())
            .executes(c -> run(c.getSource(), p -> site(p, StringArgumentType.getString(c, "site"))))));
        for (boolean on : new boolean[] {true, false})
            root.then(Commands.literal(on ? "on" : "off").executes(c -> {
                Backup.of(c.getSource().getServer()).on(on);
                c.getSource().sendSuccess(() -> on ? Emphasis.CHAT.of("The playtest menu is **on** in this world, for operators only. Open it with ").append(Component.keybind(TestClientKeys.OPEN).withStyle(net.minecraft.ChatFormatting.BOLD)).append(" or /playtest.")
                    : Emphasis.CHAT.of("The playtest menu is **off** in this world."), true);
                return 1;
            }));
        // For a tester who lost their rights, or who is still changed after the menu went off. Works while it is off.
        root.then(Commands.literal("undo").then(Commands.argument("players", EntityArgument.players()).executes(c -> {
            int done = 0;
            for (var p : EntityArgument.getPlayers(c, "players")) if (Backup.of(c.getSource().getServer()).restore(p)) done++;
            int n = done;
            if (n == 0) c.getSource().sendFailure(Component.literal("None of them has anything to go back to."));
            else c.getSource().sendSuccess(() -> Component.literal(n + (n == 1 ? " player is" : " players are") + " back to how they were before testing."), true);
            return n;
        })));
        e.getDispatcher().register(root);
    }
    private static void tool(LiteralArgumentBuilder<CommandSourceStack> root, String name, Work work) {
        root.then(Commands.literal(name).executes(c -> run(c.getSource(), work)));
    }

    /** Lets go of everything an ability holds in the world: shadows, contracts, bodies, flags. */
    static void letGo(ServerPlayer p) {
        eternia.unique.Uniques.leave(p);
        if (Mythic.held(p) != null) Mythic.grant(p, null);
    }

    static void heal(ServerPlayer p) {
        p.removeAllEffects();
        eternia.world.Exposure.set(p, 0);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20); p.getFoodData().setSaturation(20);
        p.clearFire(); p.setTicksFrozen(0); p.setAirSupply(p.getMaxAirSupply());
        PlayerPoints.fill(p);
        PlayerPoints.restoreTao(p, 1);
        Mythic.rested(p);
        Progress.recharged(p);
    }

    private static boolean skip(ServerPlayer p) { return Creation.complete(p, 0, Creation.BACKGROUNDS.getFirst().id()); }

    private static void fresh(ServerPlayer p) {
        letGo(p);
        PlaytestRace.strip(p);
        PlayerPoints.startOver(p, true);
        p.setData(Progress.SLOTTED, new ArrayList<>(List.of("", "", "")));
        PlaytestRace.look(p);
        heal(p);
        Progress.sync(p);
    }

    /** What makes the character who they are, as opposed to what they have earned. */
    private static final List<String> IDENTITY = List.of("created", "gift", "package", "background", "firstLesson", "lessonMask", "mythic", "loadout", "wishSkill");

    private static void powers(ServerPlayer p) {
        String race = eternia.race.Physiology.race(p);
        var mythic = Mythic.held(p);
        var old = PlayerPoints.journal(p).copy();
        letGo(p);
        if (eternia.race.Physiology.ghost(p) || race.equals("demon")) PlaytestRace.strip(p);
        PlayerPoints.startOver(p, false);
        var j = PlayerPoints.journal(p);
        for (var keys : List.of(IDENTITY, PlaytestRace.KEPT)) for (String k : keys) if (old.contains(k)) j.put(k, old.get(k).copy());
        p.setData(Progress.SLOTTED, new ArrayList<>(List.of("", "", "")));
        PlayerPoints.save(p);
        if (mythic != null) Mythic.grant(p, mythic);
        String gift = j.getStringOr("gift", "");
        if (!gift.isEmpty()) Progress.autoSlot(p, gift);
        PlaytestRace.look(p);
        heal(p);
        Progress.sync(p);
    }

    static int creatures(ServerPlayer p) {
        var found = new ArrayList<Mob>();
        for (var e : p.level().getAllEntities()) {
            if (!(e instanceof Mob m) || m.distanceToSqr(p) > 160 * 160 || m instanceof TamableAnimal t && t.isTame()) continue;
            if (m.entityTags().contains(DUMMY) || BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace().startsWith("eternia")) found.add(m);
        }
        found.forEach(Mob::discard);
        if (found.stream().anyMatch(m -> m instanceof eternia.mythical.MythicalBeast)) {
            var server = p.level().getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "mythical wake");
        }
        return found.size();
    }

    private static String dummy(ServerPlayer p) {
        var ahead = net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot()).scale(4).add(p.position());
        var m = net.minecraft.world.entity.EntityTypes.HUSK.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (m == null) return "!Could not make it.";
        m.snapTo(ahead.x, ahead.y, ahead.z, p.getYRot() + 180, 0);
        m.setBaby(false);
        m.setNoAi(true); m.setSilent(true); m.setPersistenceRequired(); m.addTag(DUMMY);
        m.setCustomName(Component.literal("Practice dummy")); m.setCustomNameVisible(true);
        m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);
        m.setHealth(m.getMaxHealth());
        p.level().addFreshEntity(m);
        return "Hit it. **Remove creatures** takes it away.";
    }
    private static void struck(LivingDamageEvent.Post e) {
        if (!e.getEntity().entityTags().contains(DUMMY)) return;
        if (e.getSource().getEntity() instanceof ServerPlayer p) p.sendOverlayMessage(Emphasis.CHAT.of(String.format(java.util.Locale.ROOT, "**%.1f** damage", e.getHealthDamage())));
        e.getEntity().setHealth(e.getEntity().getMaxHealth());
    }

    private static String site(ServerPlayer p, String site) {
        var world = p.level().getServer().overworld();
        var id = Identifier.tryBuild("eternia", site);
        var there = id == null ? null : world.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(ResourceKey.create(Registries.STRUCTURE, id)).orElse(null);
        if (there == null) return "!There is no such place.";
        var from = p.level() == world ? p.blockPosition() : world.getRespawnData().pos();
        var at = world.findNearestMapStructure(HolderSet.direct(there), from, 60, false);
        if (at == null) return "!None close enough. Fly somewhere else and try again.";
        world.getChunk(at);
        int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ());
        p.stopRiding();
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
        p.teleportTo(world, at.getX() + .5, y + 1, at.getZ() + .5, Set.of(), p.getYRot(), p.getXRot(), false);
        return "You are at a **" + site + "**, X " + at.getX() + ", Z " + at.getZ() + ". It may be under your feet.";
    }
}
