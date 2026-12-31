package eternia.unique;

import eternia.power.Vfx.Theme;
import eternia.progress.Builds;
import eternia.progress.Packages;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Abilities whose skills need rules of their own. Unique: Heavyweight ({@link Weight}), Lights Out ({@link Shade}),
 * Group Project ({@link Bodies}) and Terms and Conditions ({@link Contracts}). Names, prices and cooldowns are data
 * ({@code word_abilities.json}, skills marked {@code native}); what a skill does is here. GOD/Noxys rated the four
 * Unique (24 Dec 2026). Legendary, by the same word a day later: House Rules ({@link Home}), Not Today ({@link Mortal}),
 * Local Forecast ({@link Forecast}) and What Are the Odds ({@link Odds}): they change a whole place, for everyone in it.
 * Mythic and Transcendent: see {@link Laws}. None of them makes or stores the thing it uses. PROVISIONAL: every number.
 */
public final class Uniques {
    private Uniques() {}

    /** {@code power} is how strong the ability is here and now ({@link Builds}); false means it had nothing to act on. */
    @FunctionalInterface interface Effect { boolean apply(ServerPlayer p, double power); }
    /** {@code again}: what a press does before price and recharge count, such as letting go. True if it used the press up. */
    record Skill(Theme theme, Effect effect, Predicate<ServerPlayer> again) {
        Skill(Theme theme, Effect effect) { this(theme, effect, p -> false); }
    }
    private static final Map<String, Skill> SKILLS = new HashMap<>();
    static {
        Weight.skills(SKILLS); Shade.skills(SKILLS); Bodies.skills(SKILLS); Contracts.skills(SKILLS);
        Home.skills(SKILLS); Mortal.skills(SKILLS); Forecast.skills(SKILLS); Odds.skills(SKILLS);
        Laws.skills(SKILLS);
    }

    public static boolean is(String id) { return SKILLS.containsKey(id); }
    public static Theme theme(String id) { return SKILLS.get(id).theme; }
    public static boolean cast(String id, ServerPlayer p) { refused = false; return SKILLS.get(id).effect.apply(p, Builds.power()); }
    public static boolean again(ServerPlayer p, String id) { var s = SKILLS.get(id); return s != null && s.again.test(p); }

    private static boolean refused;
    /** This skill's own rule forbids it now: the player is told why, and pays nothing. */
    static boolean refuse(ServerPlayer p, String why) { refused = true; say(p, why); return false; }
    public static boolean refused() { boolean was = refused; refused = false; return was; }

    /** How much longer every skill takes to recharge. */
    public static double recharge(ServerPlayer p) { return Bodies.recharge(p); }

    static void say(ServerPlayer p, String text) { p.sendOverlayMessage(Component.literal(text).withColor(0xffce71)); }

    /** Whether this is the player's own ability, evolved or not. */
    static boolean holds(ServerPlayer p, String ability) { var pack = Packages.owned(p); return pack != null && pack.id().split("@")[0].equals(ability); }

    /** Whether the player's ability has evolved into a form with this passive. */
    static boolean has(ServerPlayer p, eternia.progress.Passive passive) { var pack = Packages.owned(p); return pack != null && pack.passive() == passive; }
    /** Too big to be bought, thrown out or killed by a borrowed death. */
    static boolean boss(LivingEntity e) { return e.typeHolder().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES) || e.getMaxHealth() > 100 && !(e instanceof ServerPlayer); }
    /** Heat and cold don't tire someone who moves the weather, or who is under Wandering Haven's roof. */
    public static boolean weatherproof(ServerPlayer p) { return holds(p, Forecast.ID) || Havens.roofed(p); }

    /** Why somebody's ability keeps this player from using skills now, or null. */
    public static String muted(ServerPlayer p) { return Rule.mutesAll(p); }
    /** The sun can't burn this one now (Dawn Shield's Sunscreen). */
    public static boolean shaded(LivingEntity e) { return Glows.shaded(e); }

    /** Lets the launch test move time forward. */
    static long skipped;
    static long now(Level l) { return l.getGameTime() + skipped; }
    static int ticks(double seconds, double power) { return (int) Math.round(seconds * 20 * Math.max(0.5, Math.min(2, power))); }

    static void effect(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(effect, ticks, amp, false, false, effect.value().getDescriptionId().startsWith("effect.minecraft")));   // Eternia effects have no icons yet
    }
    static void forget(Mob m) {
        m.setTarget(null); m.setLastHurtByMob(null);
        m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET); m.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
    }
    static void hunt(Mob m, LivingEntity target) { m.setTarget(target); if (m.getTarget() == target) m.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target); }

    static ServerPlayer online(ServerLevel l, UUID id) { return l.getServer().getPlayerList().getPlayer(id); }

    public static void register() {
        Laws.register();
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { Shade.tick(e.getServer()); Bodies.tick(); Contracts.tick(); Workers.tick(); Home.tick(); Mortal.tick(); Forecast.tick(); Odds.tick(); });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) { Weight.tick(p); Shade.tick(p); Bodies.tick(p); Home.tick(p); Mortal.tick(p); Forecast.tick(p); Odds.tick(p); } });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (LivingIncomingDamageEvent e) -> {
            if (!(e.getEntity().level() instanceof ServerLevel)) return;
            Workers.incoming(e);
            if (!e.isCanceled()) Contracts.court(e);
            if (!e.isCanceled()) Home.incoming(e);
            if (!e.isCanceled()) Forecast.incoming(e);
            if (!e.isCanceled()) Odds.incoming(e);   // a blow that misses never reaches anyone
            if (!e.isCanceled()) Bodies.incoming(e);
            if (!e.isCanceled()) Weight.incoming(e);
            if (!e.isCanceled()) Shade.incoming(e);
            if (!e.isCanceled()) Contracts.incoming(e);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, (LivingHealEvent e) -> { if (e.getEntity().level() instanceof ServerLevel) { Home.heal(e); if (!e.isCanceled()) Mortal.heal(e); if (!e.isCanceled()) Contracts.heal(e); } });
        NeoForge.EVENT_BUS.addListener((LivingDamageEvent.Post e) -> { if (e.getEntity().level() instanceof ServerLevel) Contracts.evidence(e); });
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingDeathEvent e) -> { if (e.getEntity().level() instanceof ServerLevel) { if (!Doubles.dies(e)) Bodies.dies(e); if (!e.isCanceled()) Mortal.dies(e); } });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getEntity().level() instanceof ServerLevel) Mortal.fell(e); });
        NeoForge.EVENT_BUS.addListener((LivingDropsEvent e) -> { Workers.drops(e); if (!e.isCanceled()) Odds.drops(e); });
        NeoForge.EVENT_BUS.addListener((LivingExperienceDropEvent e) -> Workers.drops(e));
        NeoForge.EVENT_BUS.addListener(Home::dig);
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock e) -> Home.touch(e));
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock e) -> Home.touch(e));
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            var t = e.getNewAboutToBeSetTarget();
            if (t != null && t.level() instanceof ServerLevel && (Shade.unseen(e.getEntity(), t) || Contracts.keepsPeace(e.getEntity(), t) || Workers.sameSide(e.getEntity(), t))) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(Shade::visibility);
        NeoForge.EVENT_BUS.addListener(Shade::use);
        NeoForge.EVENT_BUS.addListener(Shade::hit);
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> { if (!e.getLevel().isClientSide()) { Doubles.joins(e); Contracts.joins(e); Workers.joins(e); Odds.joins(e); Home.joins(e); } });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) leave(p); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !e.isEndConquered()) { Bodies.forgetLost(p); Mortal.forget(p); } });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) leave(p); });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> List.copyOf(e.getServer().getPlayerList().getPlayers()).forEach(Uniques::leave));
    }

    /** Ends everything this player holds, hides, splits or has agreed to. */
    public static void leave(ServerPlayer p) { Weight.letGo(p); Shade.leave(p); Bodies.merge(p); Contracts.leave(p); Workers.leave(p); Home.leave(p); Mortal.leave(p); Forecast.leave(p); Odds.leave(p); Laws.leave(p); }
}
