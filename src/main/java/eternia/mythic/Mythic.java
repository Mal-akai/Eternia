package eternia.mythic;

import eternia.artisans.PlayerPoints;
import eternia.progress.Abilities;
import eternia.progress.Ability;
import eternia.progress.Progress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Mythic ability engine (docs/lore/ABILITIES.md). Mythic tier only: every other rarity keeps its own mechanics.
 * <ul>
 * <li><b>Charges:</b> four. A long rest (a night's sleep) refills them and clears strain; a short rest (a minute of
 * sitting still) eases strain by 1d4.</li>
 * <li><b>Strain:</b> each use adds to the 0-10 meter, then a d20 is rolled against it. Backlash rolls on the
 * Authority's 20-entry table ({@link Malfunctions}) and takes 3 strain off.</li>
 * <li><b>Overclocking:</b> each missing charge costs 1d6 health and 2 more strain, and always malfunctions.</li>
 * <li><b>Ranks:</b> uses raise the rank; advanced skills unlock with it.</li>
 * </ul>
 * D&D reactions become <b>readied</b> skills: pressing the key readies one for ten seconds, and it is only paid for when
 * its trigger happens. The meter belongs to the soul journal, so it survives death and logging out.
 * PROVISIONAL BALANCE: distances, durations, damage and rank thresholds are first playtest values.
 */
public final class Mythic {
    private Mythic() {}

    /** CAST acts now; READY waits for its trigger; FREE costs nothing and never strains. */
    public enum Kind { CAST, READY, FREE }

    @FunctionalInterface
    public interface Effect { boolean apply(ServerPlayer p, int rank); }

    /** One sub-skill. {@code effect} returns false when it has nothing to act on: nothing is then spent. */
    public record Skill(String id, String name, String description, Kind kind, int cost, int strain, int rank, int cooldown, Effect effect) {}

    /** One Mythic ability: its Authority, what its meter and charges are called, and its malfunctions 1 to 20. */
    public record Power(String id, String name, String authority, String meter, String charge, String overclock, int color,
                        String description, List<Skill> skills, List<Malfunctions.Result> malfunctions) {}

    /** The three New World Order powers are shelved until their redesign. */
    public static final boolean WORLD_ORDER_ENABLED = false;

    public static boolean retired(String id) {
        return !WORLD_ORDER_ENABLED && (id.equals(Timeline.ID) || id.startsWith(Timeline.ID + "_")
            || id.equals(Distance.ID) || id.startsWith(Distance.ID + "_")
            || id.equals(Nonsense.ID) || id.startsWith(Nonsense.ID + "_"));
    }

    public static final Map<String, Power> ALL = new LinkedHashMap<>();
    private static final Map<String, Skill> SKILLS = new HashMap<>();
    private static final Map<String, Power> OWNER = new HashMap<>();

    /** Called once while {@link Abilities} loads, so Mythic skills sit on keys like every other ability. */
    public static void install(Map<String, Ability> registry) {
        if (!WORLD_ORDER_ENABLED) return;
        for (Power w : List.of(Timeline.POWER, Distance.POWER, Nonsense.POWER)) {
            if (w.malfunctions().size() != 20) throw new IllegalStateException(w.name() + " needs 20 malfunctions");
            ALL.put(w.id(), w);
            for (Skill s : w.skills()) {
                SKILLS.put(s.id(), s);
                OWNER.put(s.id(), w);
                registry.put(s.id(), new Ability(s.id(), s.name(), s.description(), Ability.Fuel.MANA, 0, s.cooldown(), p -> s.effect().apply(p, rank(p))));
            }
        }
    }

    public static boolean is(String skill) { return SKILLS.containsKey(skill); }
    public static Skill skill(String id) { return SKILLS.get(id); }
    public static Power powerOf(String skill) { return OWNER.get(skill); }

    /** One line for the skill page, e.g. "2 Temporal Charges, +3 Temporal Instability". */
    public static String cost(String id) {
        Skill s = SKILLS.get(id); Power w = OWNER.get(id);
        if (s.kind() == Kind.FREE) return "Free: no charge, no strain";
        return s.cost() + " " + w.charge() + (s.cost() == 1 ? "" : "s") + ", +" + s.strain() + " " + w.meter()
            + (s.kind() == Kind.READY ? " (when it triggers)" : "");
    }

    /** The offer in the White Room: every skill in the order it unlocks, then what a Mythic ability costs its holder. */
    public static String preview(Power w) {
        var out = new ArrayList<String>();
        out.add("**" + w.authority() + " itself.** " + w.description());
        for (Skill s : w.skills().stream().sorted(java.util.Comparator.comparingInt(Skill::rank)).toList())
            out.add((s.rank() == 1 ? "At birth" : "Rank " + Strain.roman(s.rank()) + ", after " + Strain.usesFor(s.rank()) + " uses") + "  /  " + s.name() + "\n" + cost(s.id()) + "\n" + s.description());
        out.add("The price  /  " + w.meter() + "\nFour charges, refilled by a night's sleep. Every use strains you, and strain causes malfunctions.");
        return String.join("\n\n", out);
    }

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        Pocket.register(); // keep existing saved pocket inventories readable
        if (!WORLD_ORDER_ENABLED) {
            bus.addListener(Mythic::recoveryCommands);
            bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
                if (e.getEntity() instanceof ServerPlayer p) retireSaved(p);
            });
            return;
        }
        bus.addListener(Mythic::tick);
        bus.addListener((ServerTickEvent.Post e) -> runLater(e.getServer()));
        bus.addListener(Mythic::commands);
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) sync(p, true); });
        bus.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) sync(p, true); });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) TRAIL.remove(p.getUUID()); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> forget(e.getEntity().getUUID()));
        bus.addListener((ServerStoppingEvent e) -> { Nonsense.clearAll(e.getServer()); LATER.clear(); });
        Combat.register();
        Timeline.register();
        Nonsense.register();
        Malfunctions.register();
    }

    /** Park old authority progress, remove its active bindings and offer a replacement only for a lost birth gift. */
    static void retireSaved(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        String old = j.getStringOr("mythic", ""), gift = j.getStringOr("gift", "");
        if (retired(old)) {
            j.putString("retiredWorldOrder", old);
            j.remove("mythic");
        }
        if (retired(gift)) {
            j.putString("retiredWorldOrderGift", gift);
            j.putBoolean("worldOrderReplacement", true);
            j.remove("gift");
            p.sendSystemMessage(Component.literal("Your Time, Space or Reality ability has been retired for redesign. Open /gifts for a free replacement."));
        }
        var keys = new ArrayList<>(p.getData(Progress.SLOTTED));
        if (keys.stream().anyMatch(Mythic::retired)) {
            keys.replaceAll(k -> retired(k) ? "" : k);
            p.setData(Progress.SLOTTED, keys);
        }
        if (retired(old) || retired(gift)) PlayerPoints.save(p);
        if (p.getData(Pocket.ITEMS).stream().anyMatch(s -> !s.isEmpty()))
            p.sendSystemMessage(Component.literal("Your stored pocket items are safe. Use /eternia_mythic recover to move them into your inventory."));
    }

    private static void recoveryCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("eternia_mythic")
            .then(Commands.literal("recover").executes(c -> {
                var p = c.getSource().getPlayerOrException();
                if (p.isCreative() || p.isSpectator()) {
                    c.getSource().sendFailure(Component.literal("Use recovery in survival or adventure mode."));
                    return 0;
                }
                int left = Pocket.recover(p);
                c.getSource().sendSuccess(() -> Component.literal(left == 0 ? "All pocket items recovered." :
                    "Some items remain stored. Make inventory space and run recovery again."), false);
                return 1;
            })));
    }

    private static void forget(UUID id) {
        FLAGS.remove(id); READY.remove(id); TRAIL.remove(id); SENT.remove(id); STILL.remove(id);
    }

    // ---- dice, timers and flags --------------------------------------------------------------------------------

    private static final IntUnaryOperator RANDOM = sides -> 1 + java.util.concurrent.ThreadLocalRandom.current().nextInt(sides);
    /** Every roll goes through here, so the launch test can fix the dice. */
    static IntUnaryOperator dice = RANDOM;
    static void randomDice() { dice = RANDOM; }
    static int d(int sides) { return dice.applyAsInt(sides); }

    private record Later(long at, UUID player, Consumer<ServerPlayer> task) {}
    private static final List<Later> LATER = new ArrayList<>();
    static long now(ServerPlayer p) { return p.level().getServer().overworld().getGameTime(); }
    /** Runs {@code task} after some ticks, unless the player has left by then. */
    static void later(ServerPlayer p, int ticks, Consumer<ServerPlayer> task) { LATER.add(new Later(now(p) + ticks, p.getUUID(), task)); }

    private static void runLater(net.minecraft.server.MinecraftServer server) {
        if (LATER.isEmpty()) return;
        long now = server.overworld().getGameTime();
        var due = new ArrayList<Later>();
        LATER.removeIf(t -> t.at <= now && due.add(t));
        for (Later t : due) { var p = server.getPlayerList().getPlayer(t.player); if (p != null && p.isAlive()) t.task.accept(p); }
    }

    /** Launch test only: drops everything still waiting. */
    static void forgetLater() { LATER.clear(); }
    /** Launch test only: runs everything still waiting. */
    static void flush(ServerPlayer p) {
        for (int round = 0; round < 8 && !LATER.isEmpty(); round++) {
            var due = new ArrayList<>(LATER); LATER.clear();
            for (Later t : due) if (t.player.equals(p.getUUID())) t.task.accept(p);
        }
        LATER.clear();
    }

    private static final Map<UUID, Map<String, Long>> FLAGS = new HashMap<>();
    static void flag(ServerPlayer p, String name, int ticks) { FLAGS.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(name, now(p) + ticks); }
    static void unflag(ServerPlayer p, String name) { var m = FLAGS.get(p.getUUID()); if (m != null) m.remove(name); }
    static boolean flagged(ServerPlayer p, String name) {
        var m = FLAGS.get(p.getUUID());
        return m != null && m.getOrDefault(name, 0L) > now(p);
    }
    static void clearFlags(ServerPlayer p) { FLAGS.remove(p.getUUID()); READY.remove(p.getUUID()); }

    // ---- the meter ---------------------------------------------------------------------------------------------

    /** The Mythic ability this player holds, or null. */
    public static Power held(ServerPlayer p) { return ALL.get(PlayerPoints.journal(p).getStringOr("mythic", "")); }

    /** Saved state of the held ability. Each ability keeps its own, so changing abilities loses nothing. */
    static CompoundTag state(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        String id = j.getStringOr("mythic", "");
        if (id.isEmpty()) return new CompoundTag();
        if (!j.contains("mythicState")) j.put("mythicState", new CompoundTag());
        var all = j.getCompoundOrEmpty("mythicState");
        if (!all.contains(id)) { var s = new CompoundTag(); s.putInt("charges", Strain.CHARGES); all.put(id, s); }
        return all.getCompoundOrEmpty(id);
    }
    static void save(ServerPlayer p) { PlayerPoints.save(p); sync(p, false); }

    public static int charges(ServerPlayer p) { return state(p).getIntOr("charges", Strain.CHARGES); }
    public static int strain(ServerPlayer p) { return state(p).getIntOr("strain", 0); }
    public static int rank(ServerPlayer p) { return held(p) == null ? 1 : Strain.rank(state(p).getIntOr("uses", 0)); }
    static void charges(ServerPlayer p, int n) { state(p).putInt("charges", Math.clamp(n, 0, Strain.CHARGES)); save(p); }
    static void strain(ServerPlayer p, int n) { state(p).putInt("strain", Math.clamp(n, 0, Strain.MAX)); save(p); }

    /** Skills of the held ability that this player's rank has unlocked. */
    public static List<String> skills(ServerPlayer p) {
        var w = held(p);
        if (w == null) return List.of();
        int r = rank(p);
        return w.skills().stream().filter(s -> s.rank() <= r).map(Skill::id).toList();
    }

    /**
     * Gives a Mythic ability: the one a soul was born with, or a second one beside its birth ability (only an outside source
     * may do that). Null takes it away.
     */
    public static void grant(ServerPlayer p, Power w) {
        if (w != null && !ALL.containsKey(w.id())) return;
        clearFlags(p);
        Malfunctions.land(p);
        PlayerPoints.journal(p).putString("mythic", w == null ? "" : w.id());
        save(p);
        if (w != null) {
            p.sendSystemMessage(Component.literal("SYSTEMUS • You have been granted " + w.name() + ", a Mythic ability of " + w.authority() + ".").withColor(0xffce71));
            for (String s : skills(p)) Progress.autoSlot(p, s);
        }
        Progress.sync(p);
        sync(p, true);
    }

    // ---- using a skill -----------------------------------------------------------------------------------------

    /** A key press. Returns true if the skill went off or was readied (its cooldown then starts). */
    public static boolean cast(ServerPlayer p, String id) {
        Skill s = SKILLS.get(id);
        if (s == null || held(p) != OWNER.get(id)) return false;
        String no = Malfunctions.silenced(p);
        if (no != null) { say(p, no); return false; }
        if (s.kind() == Kind.READY) {
            if (flagged(p, "no_reactions")) { say(p, "Your reactions haven't caught up yet."); return false; }
            READY.put(p.getUUID(), new Ready(id, now(p) + READY_TICKS));
            boolean over = charges(p) < s.cost();
            say(p, s.name() + " is ready." + (over ? " Not enough charges: it will overclock!" : ""));
            sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, .6f, over ? .5f : 1.6f);
            sync(p, false);
            return true;
        }
        if (!s.effect().apply(p, rank(p))) { say(p, s.name() + " finds nothing to work on."); return false; }
        eternia.vfx.CastPose.play(p, eternia.power.Vfx.aimed(p, 16) != null ? eternia.vfx.CastPose.THRUST : eternia.vfx.CastPose.RAISE);
        if (s.kind() == Kind.CAST) spend(p, s, false);
        return true;
    }

    static final int READY_TICKS = 200;
    record Ready(String id, long until) {}
    private static final Map<UUID, Ready> READY = new HashMap<>();
    static boolean ready(ServerPlayer p, String id) {
        var r = READY.get(p.getUUID());
        return r != null && r.id.equals(id) && r.until > now(p) && held(p) == OWNER.get(id) && !flagged(p, "no_reactions");
    }
    /** A readied skill's trigger happened: pay for it. The backlash waits a tick, so it never lands in the middle of a hit. */
    static void react(ServerPlayer p, String id) {
        READY.remove(p.getUUID());
        spend(p, SKILLS.get(id), true);
    }

    private static void spend(ServerPlayer p, Skill s, boolean reaction) {
        var st = state(p);
        int before = rank(p);
        var use = Strain.use(charges(p), strain(p), s.cost(), s.strain(), st.getBooleanOr("doubled", false));
        st.remove("doubled");
        st.putInt("charges", use.charges());
        st.putInt("strain", use.strain());
        st.putInt("uses", st.getIntOr("uses", 0) + 1);
        save(p);
        if (rank(p) > before) rankUp(p, before);
        if (reaction) later(p, 1, q -> settle(q, use)); else settle(p, use);
    }

    /** Overclocking damage, then the backlash roll. */
    private static void settle(ServerPlayer p, Strain.Use use) {
        var w = held(p);
        if (w == null) return;
        if (use.overclocked()) {
            int cost = 0;
            for (int i = 0; i < use.missing(); i++) cost += d(6);
            p.sendSystemMessage(Component.literal("OVERCLOCK • " + w.overclock() + ": " + cost + " health.").withColor(0xff6677));
            bleed(p, cost);
            if (!p.isAlive()) return;
        }
        int roll = d(20);
        var st = state(p);
        if (st.getBooleanOr("jetlag", false)) { st.remove("jetlag"); roll = Math.min(roll, d(20)); }
        if (Strain.backlash(use, roll)) {
            strain(p, Strain.relieve(strain(p), Strain.RELIEF));
            int fated = st.getIntOr("fated", 0);
            st.remove("fated");
            Malfunctions.strike(p, w, fated > 0 ? fated : d(20));
        }
        save(p);
    }

    /** Health that armour, barriers and resistances cannot save. Creative players are spared. */
    static void bleed(ServerPlayer p, int amount) {
        if (p.isCreative() || p.isSpectator()) return;
        if (p.getHealth() <= amount) { p.hurtServer((ServerLevel) p.level(), p.damageSources().genericKill(), Float.MAX_VALUE); return; }
        p.setHealth(p.getHealth() - amount);
        sound(p, SoundEvents.PLAYER_HURT, 1f, .8f);
    }

    private static void rankUp(ServerPlayer p, int before) {
        var w = held(p); int now = rank(p);
        p.sendSystemMessage(Component.literal("SYSTEMUS • " + w.name() + " reaches Rank " + Strain.roman(now) + ".").withColor(0xffce71));
        for (Skill s : w.skills()) if (s.rank() > before && s.rank() <= now) {
            p.sendSystemMessage(Component.literal("You learned " + s.name() + ".").withColor(0xffce71));
            Progress.autoSlot(p, s.id());
        }
        Progress.sync(p);
    }

    // ---- rest --------------------------------------------------------------------------------------------------

    /** Full charges and no strain, for the playtest menu. */
    public static void rested(ServerPlayer p) { if (held(p) != null) { strain(p, 0); charges(p, Strain.CHARGES); } }
    static void longRest(ServerPlayer p) {
        if (held(p) == null) return;
        var st = state(p);
        st.putInt("charges", Strain.CHARGES); st.putInt("strain", 0); st.putInt("getaways", 0);
        save(p);
        p.sendSystemMessage(Component.literal("Long rest • " + held(p).name() + " is fully charged and its strain is gone.").withColor(0xff9fe3a8));
    }

    static void shortRest(ServerPlayer p) {
        int was = strain(p);
        if (held(p) == null || was == 0) return;
        strain(p, Strain.relieve(was, d(4)));
        p.sendSystemMessage(Component.literal("Short rest • " + held(p).meter() + " eases from " + was + " to " + strain(p) + ".").withColor(0xff9fe3a8));
    }

    static final int SHORT_REST = 1200;
    private record Still(Vec3 at, float health, long since) {}
    private static final Map<UUID, Still> STILL = new HashMap<>();
    /** Where the player stood over the last six seconds, oldest first. */
    private static final Map<UUID, ArrayDeque<Vec3>> TRAIL = new HashMap<>();
    static Vec3 sixSecondsAgo(ServerPlayer p) { var t = TRAIL.get(p.getUUID()); return t == null ? null : t.peekFirst(); }

    private static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || held(p) == null) return;
        // Long rest: slept until morning. Leaving the bed early while it is still dark does not count.
        var d = p.getPersistentData();
        if (p.isSleepingLongEnough()) d.putInt("eternia_mythic_slept", 100);
        else if (!p.isSleeping() && d.getIntOr("eternia_mythic_slept", 0) > 0) {
            int left = d.getIntOr("eternia_mythic_slept", 0) - 1;
            if (p.level().isBrightOutside()) { left = 0; longRest(p); }
            d.putInt("eternia_mythic_slept", left);
        }
        if (p.tickCount % 10 == 0) {
            var trail = TRAIL.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
            trail.addLast(p.position());
            if (trail.size() > 12) trail.removeFirst();
        }
        if (p.tickCount % 20 == 0) {
            var was = STILL.get(p.getUUID());
            long now = now(p);
            if (was == null || was.at.distanceToSqr(p.position()) > .04 || p.getHealth() < was.health) STILL.put(p.getUUID(), new Still(p.position(), p.getHealth(), now));
            else if (now - was.since >= SHORT_REST) { shortRest(p); STILL.put(p.getUUID(), new Still(p.position(), p.getHealth(), now)); }
            var r = READY.get(p.getUUID());
            if (r != null && r.until <= now) READY.remove(p.getUUID());
            Malfunctions.overdue(p);
            sync(p, false);
        }
        switch (held(p).id()) {
            case Timeline.ID -> { }
            case Distance.ID -> Distance.tick(p);
            default -> Nonsense.tick(p);
        }
        Malfunctions.tick(p);
    }

    // ---- shared helpers ----------------------------------------------------------------------------------------

    static void say(ServerPlayer p, String text) { var w = held(p); p.sendOverlayMessage(Component.literal(text).withColor(w == null ? 0xffffff : w.color())); }
    static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float volume, float pitch) {
        p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, volume, pitch);
    }
    static String name(LivingEntity e) { return e.getName().getString(); }

    /** D&D save DC: 8 + proficiency + ability modifier, both growing with rank. */
    static int dc(int rank) { return 12 + rank; }

    /** The target rolls a d20 save. Tougher creatures save better. True if it resists. */
    static boolean saves(ServerPlayer caster, LivingEntity target, String kind) {
        int dc = dc(rank(caster)), bonus = target instanceof ServerPlayer ? 3 : Math.clamp((int) (target.getMaxHealth() / 20), 0, 8);
        int roll = d(20);
        boolean saved = roll + bonus >= dc;
        say(caster, name(target) + "'s " + kind + " save: " + roll + " + " + bonus + " vs " + dc + (saved ? ". It resists!" : ". It fails!"));
        return saved;
    }

    // ---- client sync -------------------------------------------------------------------------------------------

    private static final Map<UUID, MythicSync> SENT = new HashMap<>();
    static void sync(ServerPlayer p, boolean always) {
        var w = held(p);
        MythicSync m = MythicSync.NONE;
        if (w != null) {
            var r = READY.get(p.getUUID());
            boolean on = r != null && r.until > now(p);
            m = new MythicSync(w.id(), charges(p), strain(p), state(p).getIntOr("uses", 0), on ? r.id : "", on ? (int) (r.until - now(p)) : 0);
        }
        if (m.equals(SENT.put(p.getUUID(), m)) && !always) return;
        PacketDistributor.sendToPlayer(p, m);
    }

    // ---- operator commands -------------------------------------------------------------------------------------

    @FunctionalInterface private interface Run { void on(ServerPlayer p, int n); }
    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> number(String name, int min, int max, Run run) {
        return Commands.literal(name).then(Commands.argument("n", com.mojang.brigadier.arguments.IntegerArgumentType.integer(min, max)).executes(c -> {
            var p = c.getSource().getPlayerOrException();
            if (held(p) == null) { c.getSource().sendFailure(Component.literal("You hold no Mythic ability. Use /eternia_mythic grant first.")); return 0; }
            run.on(p, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "n"));
            return report(c.getSource(), p);
        }));
    }
    private static int report(CommandSourceStack to, ServerPlayer p) {
        var w = held(p);
        to.sendSuccess(() -> Component.literal(p.getName().getString() + ": " + (w == null ? "no Mythic ability." : w.name() + ", Rank " + Strain.roman(rank(p)) + ", " + charges(p) + "/" + Strain.CHARGES
            + " " + w.charge() + "s, " + w.meter() + " " + strain(p) + "/10 (" + Strain.backlashPercent(strain(p)) + "% backlash)")), false);
        return 1;
    }

    private static void commands(RegisterCommandsEvent e) {
        var grant = Commands.literal("grant");
        for (Power w : ALL.values()) grant.then(Commands.literal(w.id().substring("mythic_".length()))
            .executes(c -> { var p = c.getSource().getPlayerOrException(); grant(p, w); return report(c.getSource(), p); })
            .then(Commands.argument("player", EntityArgument.player()).executes(c -> { var p = EntityArgument.getPlayer(c, "player"); grant(p, w); return report(c.getSource(), p); })));
        e.getDispatcher().register(Commands.literal("eternia_mythic").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(grant)
            .then(Commands.literal("revoke").executes(c -> { var p = c.getSource().getPlayerOrException(); grant(p, null); return report(c.getSource(), p); })
                .then(Commands.argument("player", EntityArgument.player()).executes(c -> { var p = EntityArgument.getPlayer(c, "player"); grant(p, null); return report(c.getSource(), p); })))
            .then(Commands.literal("status").executes(c -> report(c.getSource(), c.getSource().getPlayerOrException())))
            .then(number("charges", 0, Strain.CHARGES, Mythic::charges))
            .then(number("strain", 0, Strain.MAX, Mythic::strain))
            .then(number("rank", 1, 5, (p, n) -> { int was = rank(p); state(p).putInt("uses", Strain.usesFor(n)); save(p); if (n > was) rankUp(p, was); else Progress.sync(p); }))
            .then(number("malfunction", 1, 20, (p, n) -> Malfunctions.strike(p, held(p), n))));
    }

}
