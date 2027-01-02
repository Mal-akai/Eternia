package eternia.progress;

import eternia.text.Voice;
import com.mojang.serialization.Codec;
import eternia.artisans.PlayerPoints;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Skill tree and ability rules (server side). Points come from the core ledger ({@link PlayerPoints}); nodes add
 * attribute bonuses and unlock abilities; up to {@link #SLOTS} abilities sit on keys. Everything is checked here,
 * never trusted from the client.
 */
public final class Progress {
    static int LOG_PACKAGES;
    private Progress() {}
    public static final int SLOTS = 5, PRESETS = 3;

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /** The abilities a player has put on their keys. Saved with the player and kept on death. */
    public static final Supplier<AttachmentType<List<String>>> SLOTTED = ATTACHMENTS.register("ability_slots",
        () -> AttachmentType.<List<String>>builder(() -> new ArrayList<>(List.of("", "", ""))).serialize(Codec.STRING.listOf().fieldOf("slots")).copyOnDeath().build());

    /** Recharge end times (game ticks) per player and ability. Not saved: a restart clears cooldowns. */
    private static final Map<UUID, Map<String, long[]>> COOLDOWNS = new HashMap<>();

    public static void register(IEventBus bus) {
        Skills.register(bus);
        eternia.creation.WhiteRoom.BLOCKS.register(bus);
        Sanctum.register();
        Awakened.register();
        Mastery.register();
        LOG_PACKAGES = Packages.ALL.size();
        eternia.creation.Creation.register();
        eternia.mythic.Mythic.register();
        Builds.register();
        Might.register();
        Ascension.register(bus);
        Passive.register();
        Buffs.register(); Crafts.register();
        eternia.power.KeptHealth.register();
        eternia.unique.Uniques.register();
        ATTACHMENTS.register(bus);
        bus.addListener(Progress::network);
        NeoForge.EVENT_BUS.addListener(Progress::tick);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { apply(p); sync(p);
            eternia.creation.Creation.tick(p); } });   // a new soul goes to the White Room at once, before any arrival cutscene begins
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> COOLDOWNS.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(Progress::commands);
        eternia.word.Words.register();
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) ProgressClient.install(bus);
    }

    /** Operator-only test commands: /skilltree points <amount> gives points to yourself; /skilltree mastery sets a skill's mastery. */
    private static void commands(net.neoforged.neoforge.event.RegisterCommandsEvent e) {
        SpellPacts.register(e);
        // Operator-only test command: /eternia_ability <id> [level] makes this your ability, for trying one without rolling it; /eternia_ability evolve gives its next form.
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("eternia_ability")
            .requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
            // /eternia_ability evolve: the next form of your ability, at level 100 so all its skills are open.
            .then(net.minecraft.commands.Commands.literal("evolve").executes(c -> {
                var p = c.getSource().getPlayerOrException();
                PlayerPoints.journal(p).putInt("packageMastery", AbilityLevel.casts(AbilityLevel.MAX));
                if (!Packages.evolve(p)) { c.getSource().sendFailure(Component.literal("Your ability has no further form")); return 0; }
                PlayerPoints.journal(p).putInt("packageMastery", AbilityLevel.casts(AbilityLevel.MAX)); PlayerPoints.save(p); sync(p);
                return 1; }))
            .then(net.minecraft.commands.Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Packages.ALL.keySet(), b))
                .executes(c -> give(c, 1))
                .then(net.minecraft.commands.Commands.argument("level", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, AbilityLevel.MAX))
                    .executes(c -> give(c, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "level"))))));
        e.getDispatcher().register(net.minecraft.commands.Commands.literal("skilltree")
            .requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS))
            .then(net.minecraft.commands.Commands.literal("points")
                .then(net.minecraft.commands.Commands.argument("amount", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 100000))
                    .executes(c -> {
                        var p = c.getSource().getPlayerOrException();
                        int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "amount");
                        PlayerPoints.grant(p, n); sync(p);
                        c.getSource().sendSuccess(() -> Component.literal("Gave " + n + " points (" + PlayerPoints.free(p) + " to spend)"), false);
                        return 1;
                    })))
            // /skilltree mastery <skill> <0-100>: sets the mastery level of one of your skills.
            .then(net.minecraft.commands.Commands.literal("mastery")
                .then(net.minecraft.commands.Commands.argument("skill", com.mojang.brigadier.arguments.StringArgumentType.word())
                    .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(owned(c.getSource().getPlayerOrException()), b))
                    .then(net.minecraft.commands.Commands.argument("level", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, MasteryRules.CAP))
                        .executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            var a = Abilities.ALL.get(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "skill"));
                            if (a == null || !owned(p).contains(a.id())) { c.getSource().sendFailure(Component.literal("You do not have that skill")); return 0; }
                            Mastery.set(p, a, MasteryRules.points(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "level"))); sync(p);
                            c.getSource().sendSuccess(() -> Component.literal(a.name() + " is now level " + Mastery.level(p, a.id())), false);
                            return 1;
                        })))));
    }

    private static int give(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> c, int level) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var p = c.getSource().getPlayerOrException();
        var pack = Packages.ALL.get(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "id"));
        if (pack == null) { c.getSource().sendFailure(Component.literal("No such ability")); return 0; }
        var was = Packages.owned(p);
        eternia.unique.Uniques.leave(p);
        Packages.choose(p, pack);
        PlayerPoints.journal(p).putInt("packageMastery", AbilityLevel.casts(level)); PlayerPoints.save(p);
        for (String skill : Packages.skills(p)) autoSlot(p, skill);
        sync(p);
        c.getSource().sendSuccess(() -> Component.literal("Your ability is now " + pack.name() + ", level " + Packages.level(p) + (was == null || was == pack ? "" : " (it was " + was.id() + ")")), false);
        return 1;
    }

    private static void network(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("2");
        r.playToServer(eternia.race.RaceSync.Request.TYPE, eternia.race.RaceSync.Request.CODEC, (msg, ctx) -> { if (ctx.player() instanceof ServerPlayer p) msg.handle(p); });
        r.playToClient(eternia.race.RaceSync.TYPE, eternia.race.RaceSync.CODEC, (msg, ctx) -> eternia.codex.RacialPanel.receive(msg));
        r.playToClient(ProgressSync.TYPE, ProgressSync.CODEC, (msg, ctx) -> ProgressClient.receive(msg));
        r.playToClient(BuildSync.TYPE, BuildSync.CODEC, (msg, ctx) -> BuildClient.state = msg);
        r.playToClient(eternia.mythic.MythicSync.TYPE, eternia.mythic.MythicSync.CODEC, (msg, ctx) -> eternia.mythic.MythicClient.receive(msg));
        r.playToClient(eternia.vfx.CastPose.TYPE, eternia.vfx.CastPose.CODEC, (msg, ctx) -> eternia.vfx.CastPoseClient.receive(msg));
        r.playToClient(eternia.vfx.ImpactFrame.TYPE, eternia.vfx.ImpactFrame.CODEC, (msg, ctx) -> eternia.vfx.ImpactClient.receive(msg));
        r.playToServer(ProgressAction.TYPE, ProgressAction.CODEC, Progress::action);
        r.playToClient(eternia.creation.CreationOpen.TYPE, eternia.creation.CreationOpen.CODEC, (msg, ctx) -> eternia.creation.CreationClient.receive(msg));
        r.playToServer(eternia.creation.CreationChoice.TYPE, eternia.creation.CreationChoice.CODEC, eternia.creation.Creation::choice);
        r.playToServer(eternia.creation.ClientReady.TYPE, eternia.creation.ClientReady.CODEC, eternia.creation.Creation::ready);
    }

    private static void tick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) {
            var nodes = PlayerPoints.soulNodes(p);
            PlayerPoints.treePools(p, TreeData.stat(nodes, "max_mana"), TreeData.stat(nodes, "max_stamina"));
            int before = PlayerPoints.soulEarned(p);
            if (PlayerPoints.soulTick(p, TreeData.perk(nodes, "tao_max"), TreeData.perk(nodes, "tao_regen"))) {
                int gained = PlayerPoints.soulEarned(p) - before;
                if (gained > 0) Voice.SOUL.say("Your soul deepens", "{++" + gained + " soul points.} Spend them in the **Soul Tree**.").to(p);
                if (before == 0 && PlayerPoints.soulPeak(p) >= 100) {
                    Voice.SOUL.say("You can see Tao now", "{+Soul Sight} is yours. Put it on a key in the **Soul Tree**.").to(p);
                    autoSlot(p, "tao_sight");
                }
            }
            eternia.creation.Creation.tick(p);
            apply(p); eternia.word.Words.check(p); Sight.tick(p); sync(p);
        }
    }

    private static void action(ProgressAction a, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer p)) return;
        switch (a.kind()) {
            case ProgressAction.APPEARANCE -> eternia.race.RaceLook.choose(p, a.slot());
            case ProgressAction.BUY -> buy(p, a.id());
            case ProgressAction.CAST -> cast(p, a.slot());
            case ProgressAction.ASSIGN -> assign(p, a.id(), a.slot());
            case ProgressAction.WORD -> eternia.word.Words.speak(p);
            case ProgressAction.WORD_NEXT -> eternia.word.Words.next(p);
            case ProgressAction.PRESET -> choosePreset(p, a.slot());
            case ProgressAction.EVOLVE -> Packages.evolve(p);
            case ProgressAction.ASCEND -> Ascension.ascend(p);
            default -> {}
        }
        sync(p);
    }

    /** A refused purchase: a short dull knock so it never sounds like success (#24), and the reason. */
    static void refuse(ServerPlayer p, Component why) {
        p.sendOverlayMessage(why.copy().withColor(0xd08a6a));
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.5f, 0.6f);
    }

    /** Learns a node if its prerequisites are owned and the points are there. */
    static void buy(ServerPlayer p, String id) {
        var node = TreeData.NODES.get(id);
        if (node == null) return;
        var owned = PlayerPoints.soulNodes(p);
        if (owned.contains(id)) return;
        if (PlayerPoints.sealed(p)) { refuse(p, Component.literal("Your soul is sealed by Systemus. See Soul > Ascension")); return; }
        if (!TreeData.available(node, owned)) { refuse(p, Component.literal("Learn the connected perks first")); return; }
        if (PlayerPoints.soulPeak(p) < node.minTao()) { refuse(p, Component.literal("Your soul must hold " + node.minTao() + " Tao first")); return; }
        if (!PlayerPoints.buySoul(p, id, node.cost())) { refuse(p, Component.literal("Not enough soul points (" + node.cost() + " needed)")); return; }
        p.sendOverlayMessage(Component.literal("Learned " + node.name()).withColor(0xffeac27c));
        // A small chime and a mote of light: the star lit up (#49). Higher stars ring higher.
        var level = (net.minecraft.server.level.ServerLevel) p.level();
        level.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS,
            0.8f, 0.9f + Math.min(0.9f, PlayerPoints.soulNodes(p).size() * 0.01f));
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, p.getX(), p.getY() + 1.2, p.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
        if (node.ability() != null) autoSlot(p, node.ability());
        apply(p);
    }

    /** Skills that are recharging are ready this many ticks sooner, or later if it is below 0. */
    public static void hurry(ServerPlayer p, int ticks) {
        var mine = COOLDOWNS.get(p.getUUID()); long now = p.level().getGameTime();
        if (mine == null) return;
        mine.replaceAll((id, cd) -> cd[0] <= now ? cd : new long[]{cd[0] - ticks, Math.max(cd[1], cd[0] - ticks - now)});
        sync(p);
    }
    /** Every skill is ready again at once. */
    public static void recharged(ServerPlayer p) { COOLDOWNS.remove(p.getUUID()); sync(p); }

    /** Test hook for the launch test (same rules as a player click). */
    public static void smokeBuy(ServerPlayer p, String id) { buy(p, id); sync(p); }
    /** Test only: puts an ability on the first key and presses it, through the same rules as a real key press. */
    public static void smokePress(ServerPlayer p, String id) { var keys = List.copyOf(slots(p)); assign(p, id, 0); cast(p, 0); setSlots(p, new ArrayList<>(keys)); }

    /** Abilities unlocked by soul tree nodes. */
    static List<String> abilities(List<String> owned) {
        var out = new ArrayList<String>();
        for (String id : owned) { var n = TreeData.NODES.get(id); if (n != null && n.ability() != null) out.add(n.ability()); }
        return out;
    }

    /** Skills the player has outside the tree: Universal Skills from books, and Tao Sight once the soul reaches 100. */
    static List<String> skills(ServerPlayer p) {
        var out = new ArrayList<String>();
        for (String k : PlayerPoints.skills(p)) if (Abilities.ALL.containsKey(k) && !eternia.mythic.Mythic.is(k)) out.add(k);
        String gift = PlayerPoints.journal(p).getStringOr("gift", "");
        if (Abilities.ALL.containsKey(gift) && !eternia.mythic.Mythic.is(gift)) out.add(gift);
        for (String k : Packages.skills(p)) if (!out.contains(k)) out.add(k);
        out.addAll(eternia.mythic.Mythic.skills(p));
        if (!PlayerPoints.sealed(p) && PlayerPoints.soulPeak(p) >= 100) out.add("tao_sight");
        for (String k : eternia.dev.LegendaryProfiles.sessionMoves(p)) if (!out.contains(k)) out.add(k);
        Mastery.dropOutgrown(p, out);
        return out;
    }

    /** Every ability the player may put on a key and use. */
    public static List<String> owned(ServerPlayer p) {
        var out = new ArrayList<>(abilities(PlayerPoints.soulNodes(p)));
        for (String k : skills(p)) if (!out.contains(k)) out.add(k);
        return out;
    }

    // Loadouts (Noxys, 20 Dec 2026): 5 key slots, 3 presets to switch between. SLOTTED holds all presets one after
    // another (preset 0 first); the active preset number lives in the soul journal.
    public static int preset(ServerPlayer p) { return Math.floorMod(PlayerPoints.journal(p).getIntOr("loadout", 0), PRESETS); }

    /** The active preset's slots (always SLOTS long). */
    static List<String> slots(ServerPlayer p) {
        var all = new ArrayList<>(p.getData(SLOTTED));
        while (all.size() < SLOTS * PRESETS) all.add("");
        int from = preset(p) * SLOTS;
        return new ArrayList<>(all.subList(from, from + SLOTS));
    }

    static void setSlots(ServerPlayer p, List<String> slots) {
        var all = new ArrayList<>(p.getData(SLOTTED));
        while (all.size() < SLOTS * PRESETS) all.add("");
        int from = preset(p) * SLOTS;
        for (int i = 0; i < SLOTS; i++) all.set(from + i, i < slots.size() ? slots.get(i) : "");
        p.setData(SLOTTED, all);
    }

    /** Fills loadout 3 with a playtest profile's moves and switches to it. */
    public static void loadProfileBar(ServerPlayer p, List<String> ids) {
        PlayerPoints.journal(p).putInt("loadout", 2); PlayerPoints.save(p);
        setSlots(p, ids.subList(0, Math.min(SLOTS, ids.size())));
        sync(p);
    }

    /** Switches to another preset (or the next one with -1). */
    static void choosePreset(ServerPlayer p, int which) {
        int next = which < 0 ? preset(p) + 1 : which;
        PlayerPoints.journal(p).putInt("loadout", Math.floorMod(next, PRESETS)); PlayerPoints.save(p);
        p.sendOverlayMessage(Component.literal("Loadout " + (preset(p) + 1)).withColor(0xffeac27c));
    }

    /** Puts an ability on the first empty key of the active preset, if it is not already on a key. */
    public static void autoSlot(ServerPlayer p, String ability) {
        var slots = slots(p);
        int empty = slots.indexOf("");
        if (empty >= 0 && !slots.contains(ability)) { slots.set(empty, ability); setSlots(p, slots); }
    }

    /** An evolved skill takes over its old skill's keys in every loadout. */
    static void replaceOnKeys(ServerPlayer p, String old, String next) {
        var all = new ArrayList<>(p.getData(SLOTTED));
        all.replaceAll(k -> k.equals(old) ? next : k);
        p.setData(SLOTTED, all);
    }

    static void assign(ServerPlayer p, String ability, int slot) {
        if (slot < 0 || slot >= SLOTS) return;
        var slots = slots(p);
        if (ability.isEmpty()) { slots.set(slot, ""); setSlots(p, slots); return; } // clear the key
        if (!owned(p).contains(ability)) return;
        int was = slots.indexOf(ability);
        if (was >= 0) slots.set(was, slots.get(slot));
        slots.set(slot, ability);
        setSlots(p, slots);
    }

    /** What a skill costs this player now. */
    static int cost(ServerPlayer p, Ability a) { return MasteryRules.cost(a.cost(), Mastery.level(p, a.id()), Buffs.percent(p, Buffs.Kind.THRIFT)); }

    static void cast(ServerPlayer p, int slot) { eternia.admin.Trail.as(p, () -> cast(p, slot, null)); }

    static void cast(ServerPlayer p, int slot, ServerPlayer signer) {
        var slots = slots(p);
        if (slot < 0 || slot >= slots.size() || p.isSpectator() || !p.isAlive()) return;
        var ability = Abilities.ALL.get(slots.get(slot));
        if (ability == null || !owned(p).contains(ability.id())) return;
        if (signer != null && !ability.id().equals(SpellPacts.ID)) return;
        String refusal = eternia.magic.Magic.blocked(p, ability.id());
        if (refusal == null) refusal = eternia.race.Demon.blocked(p, ability.id());
        if (refusal == null) refusal = eternia.race.Legends.silenced(p, ability);
        if (refusal == null) refusal = eternia.unique.Uniques.muted(p);
        if (ability.fuel() == Ability.Fuel.MANA && eternia.science.Jammer.jams(p)) { p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of(eternia.science.Jammer.WHY)); return; }
        if (ability.fuel() != Ability.Fuel.STAMINA && eternia.science.Jammer.bursts(p)) { p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of(eternia.science.Jammer.why(p))); return; }
        if (refusal != null) { p.sendOverlayMessage(Component.literal(refusal)); return; }
        if (eternia.race.Physiology.stopped(p, ability.id())) return;
        if (eternia.unique.Uniques.again(p, ability.id())) return;   // letting go, or changing a choice
        long now = p.level().getGameTime();
        var mine = COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        long[] cd = mine.get(ability.id());
        if (cd != null && cd[0] > now) { p.sendOverlayMessage(Component.literal(ability.name() + " is recharging (" + ((cd[0] - now) / 20 + 1) + "s)")); return; }
        if (eternia.mythic.Mythic.is(ability.id())) {   // charges and strain instead of Stamina, Mana or Tao
            boolean went;
            Might.begin(p, ability);
            try { went = eternia.mythic.Mythic.cast(p, ability.id()); } finally { Might.end(); }
            if (went) {
                mine.put(ability.id(), new long[]{now + ability.cooldownTicks(), ability.cooldownTicks()});
                eternia.creation.Creation.practice(p, ability.id());
            }
            return;
        }
        int level = Mastery.level(p, ability.id()), cost = cost(p, ability);
        boolean overcharge = eternia.magic.Magic.overcharge(p, ability.id());
        if (overcharge) cost *= 2;
        // A piece of a boss in the other hand pays for a scroll spell and makes it stronger.
        var fuel = eternia.magic.Magic.of(ability.id()) != null && !ability.id().equals(SpellPacts.ID) ? eternia.boss.Spoils.fuel(p) : net.minecraft.world.item.ItemStack.EMPTY;
        int fire = fuel.isEmpty() ? 0 : eternia.boss.Spoils.fire(eternia.boss.Spoils.boss(fuel).level());
        if (fire > 0) cost = 0;
        if (!canPay(p, ability, cost)) {
            p.sendOverlayMessage(Component.literal(switch (ability.fuel()) {
                case STAMINA -> "Not enough Stamina";
                case MANA -> overcharge ? "Overcharge needs " + cost + " Mana. Release sneak for a normal cast." : "Not enough Mana";
                case TAO -> "Not enough Tao";
            }));
            return;
        }
        boolean pact = ability.id().equals(SpellPacts.ID);
        if (pact && signer == null) { SpellPacts.offer(p, slot, cost); return; }
        if (pact && !SpellPacts.valid(p, signer)) return;
        eternia.vfx.PowerVisuals.consume(p);
        var visual = eternia.vfx.PowerVisuals.hardcoded(p, ability.id());
        boolean aimedAt = eternia.power.Vfx.aimed(p, 24) != null;
        var data = Abilities.DATA_SKILLS.get(ability.id());
        eternia.vfx.CastPose.play(p, eternia.vfx.CastPose.pick(data != null && data.has("target") ? data.get("target").getAsString() : "",
            ability.fuel() == Ability.Fuel.STAMINA, aimedAt));
        eternia.word.SpecPowers.begin(p, ability.fuel() == Ability.Fuel.MANA);
        var build = Builds.begin(p, ability.id());
        Might.begin(p, ability, fire / 100.0);
        boolean hit, fight = Mastery.fighting(p);
        eternia.race.Legends.casting(p);
        try { hit = pact ? SpellPacts.seal(p, signer) : Mastery.cast(p, ability); } finally { eternia.race.Legends.casting(null); eternia.word.SpecPowers.end(); Builds.end(); Might.end(); }
        if (eternia.race.Demon.refused() && !hit) return;   // it said why itself
        if (!hit && eternia.unique.Uniques.is(ability.id()) && eternia.unique.Uniques.refused()) return;   // it said why itself
        // No creature in sight is not a reason to refuse (Noxys): the move still goes off where you look, to show it
        // off or hit a tree. Only a refusal with a creature in sight (some other rule) stops it.
        if (!hit && eternia.power.Vfx.aimed(p, 24) != null) { p.sendOverlayMessage(Component.literal(ability.name() + " can't be used right now")); return; }
        pay(p, ability, cost);
        if (fire > 0) {
            p.sendOverlayMessage(eternia.text.Emphasis.CHAT.of("**" + fuel.getHoverName().getString() + "** burned: {+no Mana, " + fire + "% stronger}"));
            p.level().sendParticles(new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(fuel)), p.getX(), p.getY() + 1.1, p.getZ(), 14, .3, .3, .3, .08);
            fuel.consume(1, p);
        }
        if (ability.fuel() == Ability.Fuel.MANA) eternia.science.Jammer.cast(p);
        eternia.mythical.Pindrop.overhear(p);
        int rest = MasteryRules.cooldown(ability.cooldownTicks(), level, Buffs.percent(p, Buffs.Kind.READY));
        if (ability.fuel() == Ability.Fuel.MANA) rest = (int) Math.round(rest * PlayerPoints.circuitCooldown(p));
        if (build != null) { if (build.slow()) rest *= 2; Builds.done(build); }
        rest = (int) (rest * eternia.unique.Uniques.recharge(p));
        mine.put(ability.id(), new long[]{now + rest, rest});
        if (visual != null) { eternia.vfx.PowerVisuals.play(p, visual); eternia.world.SkillWeather.cast(p, visual); }
        if (!ability.id().startsWith("legend_")) { castVfx(p, ability); if (!pact && !eternia.unique.Uniques.is(ability.id())) impact(p, ability); }   // playtest moves bring their own
        if (hit) {
            Mastery.used(p, ability, fight);
            Packages.used(p, ability.id());
            eternia.creation.Creation.practice(p, ability.id());
        }
    }

    /**
     * Impact frames (anime / fighting-game feel, Noxys 20 Dec): attacks flash the screen, cut to a black frame with
     * speed lines and shake the camera, harder the bigger the cost. Buffs on yourself do not.
     */
    static void impact(ServerPlayer p, Ability a) {
        var data = Abilities.DATA_SKILLS.get(a.id());
        String target = data != null && data.has("target") ? data.get("target").getAsString() : "";
        var aimed = eternia.power.Vfx.aimed(p, 24);
        boolean attack = aimed != null || target.equals("area") || target.equals("cone") || target.equals("aimed_area") || target.equals("line");
        if (!attack || target.equals("self") || target.equals("allies")) return;
        int strength = a.cost() >= 60 ? 3 : a.cost() >= 28 ? 2 : 1;
        var at = aimed != null ? aimed.position() : p.position();
        eternia.vfx.ImpactFrame.play(p, at, strength, a.fuel() == Ability.Fuel.STAMINA ? eternia.power.Vfx.Theme.PHYSICAL.shown() : eternia.power.Vfx.shade(eternia.power.Vfx.resolve(eternia.power.Vfx.theme(a.id() + " " + a.name(), ""), a.id().replace('_', ' ') + " " + a.name(), "", a.id(), p), eternia.power.Vfx.heat(a.id(), a.name())));
    }

    /** Big themed cast effects (#49; Noxys wants them flashy). A gift takes the look of its Word's element. */
    public static void playCastVisual(ServerPlayer p, Ability a) { castVfx(p,a); }
    static void castVfx(ServerPlayer p, Ability a) {
        if (eternia.vfx.PowerVisuals.consume(p)) return;
        String affinity = "";
        if (a.id().startsWith("gift_")) {
            String word = a.id().substring(5, a.id().lastIndexOf('_')).toUpperCase(java.util.Locale.ROOT);
            affinity = word + " " + eternia.artisans.PlayerWord.affinity(word);
        }
        var data = Abilities.DATA_SKILLS.get(a.id());
        var theme = eternia.unique.Uniques.is(a.id()) ? eternia.unique.Uniques.theme(a.id()) : a.fuel() == Ability.Fuel.STAMINA ? eternia.power.Vfx.Theme.PHYSICAL : data != null && data.has("theme") ? eternia.power.Vfx.Theme.valueOf(data.get("theme").getAsString().toUpperCase(java.util.Locale.ROOT)) : eternia.power.Vfx.theme(a.id() + " " + a.name(), affinity);
        if (theme != eternia.power.Vfx.Theme.PHYSICAL) theme = eternia.power.Vfx.resolve(theme, a.id().replace('_', ' ') + " " + a.name() + " " + affinity, "", a.id(), p);
        double power = a.fuel() == Ability.Fuel.TAO ? 1.5 + eternia.life.Souls.of(p).capacity() / 2000.0 : 1.3;
        boolean spell = a.id().startsWith("spell_") || a.id().equals("ember_dart") || a.id().equals("frost_guard");
        if (eternia.power.Vfx.aimed(p, 24) != null) {
            if (spell) eternia.power.Vfx.spellCast(p, theme, power); else eternia.power.Vfx.cast(p, theme, power);
        } else {
            if (spell) eternia.power.Vfx.spellSelf(p, theme, power); else eternia.power.Vfx.self(p, theme, power);
        }
    }

    /** One skill on this player's keys can't be used for a while. */
    public static void loseSkill(ServerPlayer p, int ticks) {
        var on = slots(p).stream().filter(x -> !x.isEmpty()).toList();
        if (on.isEmpty()) return;
        String id = on.get(p.getRandom().nextInt(on.size()));
        COOLDOWNS.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(id, new long[]{p.level().getGameTime() + ticks, ticks});
        sync(p);
    }

    static boolean canPay(ServerPlayer p, Ability a, int cost) {
        if (p.isCreative()) return true;
        return switch (a.fuel()) {
            case STAMINA -> PlayerPoints.stamina(p) >= cost;
            case MANA -> PlayerPoints.mana(p) >= cost;
            case TAO -> eternia.life.Souls.of(p).current() >= cost;
        };
    }

    static void pay(ServerPlayer p, Ability a, int cost) {
        if (p.isCreative()) return;
        switch (a.fuel()) {
            case STAMINA -> PlayerPoints.payStamina(p, cost);
            case MANA -> PlayerPoints.payMana(p, cost);
            case TAO -> eternia.life.Souls.of(p).drain(cost);
        }
    }

    /** Keeps each owned node's attribute bonuses on the player (and removes bonuses of nodes no longer owned). */
    public static void apply(ServerPlayer p) {
        var owned = PlayerPoints.soulNodes(p);
        for (var node : TreeData.NODES.values()) {
            for (int i = 0; i < node.modifiers().size(); i++) {
                var mod = node.modifiers().get(i);
                var attr = BuiltInRegistries.ATTRIBUTE.get(mod.attribute()).orElse(null);
                if (attr == null) continue;
                var inst = p.getAttribute(attr);
                if (inst == null) continue;
                var id = Identifier.fromNamespaceAndPath("eternia", "tree/" + node.id() + "/" + i);
                boolean has = owned.contains(node.id());
                var existing = inst.getModifier(id);
                if (has && existing == null) inst.addOrUpdateTransientModifier(new AttributeModifier(id, mod.amount(), mod.operation()));
                else if (!has && existing != null) inst.removeModifier(id);
            }
        }
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    public static void sync(ServerPlayer p) {
        long now = p.level().getGameTime();
        var slots = slots(p);
        var left = new ArrayList<Integer>(); var total = new ArrayList<Integer>();
        var mine = COOLDOWNS.getOrDefault(p.getUUID(), Map.of());
        for (String s : slots) {
            long[] cd = mine.get(s);
            left.add(cd == null ? 0 : (int) Math.max(0, cd[0] - now));
            total.add(cd == null ? 0 : (int) cd[1]);
        }
        int[] wordCd = eternia.word.Words.cooldown(p);
        PacketDistributor.sendToPlayer(p, new ProgressSync(PlayerPoints.soulFree(p), PlayerPoints.soulNodes(p), slots, left, total,
            PlayerPoints.stamina(p), PlayerPoints.mana(p), eternia.life.Souls.of(p).current(), PlayerPoints.monarch(p),
            eternia.word.Words.revealed(p), eternia.word.Words.stage(p), wordCd[0], wordCd[1], eternia.word.Words.selectedIndex(p), skills(p), PlayerPoints.sealed(p), PlayerPoints.soulPeak(p), PlayerPoints.systemus(p), preset(p),
            Packages.owned(p) == null ? "" : Packages.owned(p).id(), Packages.mastery(p),
            MasteryRules.all(PlayerPoints.journal(p)), Mastery.human(p), eternia.race.Demon.shown(p), Might.shown(p)));
    }

}
