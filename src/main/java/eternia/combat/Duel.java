package eternia.combat;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Friendly fights: /duel NAME, the other clicks Accept, a three-second count, and whoever would have died loses instead.
 * Nobody else can hit a duellist, and both get back the health they came with. Server side only.
 */
public final class Duel {
    private Duel() {}

    /** Ticks a challenge stands and a fight may last, and how far (blocks) from the start a fighter may go. */
    static final int OFFER = 600, COUNT = 60, LIMIT = 20 * 300;
    static final double ARENA = 48;
    private static final String WINS = "eternia_duel_wins";

    private record Offer(UUID from, UUID to, int until) {}
    private static final List<Offer> OFFERS = new ArrayList<>();

    static final class Fight {
        final ServerPlayer a, b; final float healthA, healthB; final ResourceKey<Level> world; final Vec3 middle; int age;
        Fight(ServerPlayer a, ServerPlayer b) {
            this.a = a; this.b = b; healthA = a.getHealth(); healthB = b.getHealth(); world = a.level().dimension(); middle = a.position().lerp(b.position(), .5);
        }
        ServerPlayer other(Player p) { return p == a ? b : a; }
        boolean started() { return age >= COUNT; }
    }
    static final Map<UUID, Fight> FIGHTS = new HashMap<>();
    /** Ticks in which two who just fought cannot hurt each other: whoever is still swinging must not really kill the loser. */
    static final int TRUCE = 200;
    static final Map<java.util.Set<UUID>, Integer> TRUCES = new HashMap<>();
    private static boolean truce(net.minecraft.world.entity.Entity a, net.minecraft.world.entity.Entity b) {
        if (TRUCES.isEmpty() || a == b || !(a instanceof ServerPlayer p) || !(b instanceof ServerPlayer)) return false;
        return TRUCES.getOrDefault(java.util.Set.of(a.getUUID(), b.getUUID()), 0) > p.level().getServer().getTickCount();
    }

    /** The server tick at which the first of these two last wounded the second. One stray blast between friends is not a fight; wounds both ways are. */
    static final Map<List<UUID>, Integer> WOUNDS = new HashMap<>();
    private static final int GRUDGE = 200;
    /** True for two players who are fighting each other: in a duel, or both wounded by the other in the last 10 seconds. Healing and shields "for everyone near" leave a rival out. */
    public static boolean rivals(net.minecraft.world.entity.Entity a, net.minecraft.world.entity.Entity b) {
        if (a == b || !(a instanceof ServerPlayer p) || !(b instanceof ServerPlayer o)) return false;
        var f = FIGHTS.get(p.getUUID());
        if (f != null && f == FIGHTS.get(o.getUUID())) return true;
        int now = p.level().getServer().getTickCount();
        return fresh(p, o, now) && fresh(o, p, now);
    }
    /** Every open quarrel is over: the server closes, or a check begins the next scene. */
    public static void forgive() { WOUNDS.clear(); }
    private static boolean fresh(Player by, Player at, int now) { Integer t = WOUNDS.get(List.of(by.getUUID(), at.getUUID())); return t != null && now >= t && now - t < GRUDGE; }
    private static void wounded(LivingDamageEvent.Post e) {
        if (e.getHealthDamage() <= 0 || !(e.getEntity() instanceof ServerPlayer hit) || !(e.getSource().getEntity() instanceof ServerPlayer by) || by == hit) return;
        int now = by.level().getServer().getTickCount();
        WOUNDS.values().removeIf(t -> now - t >= GRUDGE || t > now);
        WOUNDS.put(List.of(by.getUUID(), hit.getUUID()), now);
    }

    static void register() {
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(Duel::wounded);
        bus.addListener((RegisterCommandsEvent e) -> e.getDispatcher().register(Commands.literal("duel")
            .then(Commands.literal("accept").then(Commands.argument("player", EntityArgument.player()).executes(c -> accept(c.getSource(), EntityArgument.getPlayer(c, "player")))))
            .then(Commands.literal("giveup").executes(c -> {
                var p = c.getSource().getPlayerOrException(); var f = FIGHTS.get(p.getUUID());
                if (f == null) return no(c.getSource(), "You are not in a duel.");
                finish(f, f.other(p), " gave up"); return 1;
            }))
            .then(Commands.argument("player", EntityArgument.player()).executes(c -> offer(c.getSource(), EntityArgument.getPlayer(c, "player"))))));
        bus.addListener(EventPriority.HIGHEST, Duel::incoming);
        bus.addListener(EventPriority.HIGHEST, Duel::death);
        bus.addListener(Duel::tick);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { var f = FIGHTS.get(e.getEntity().getUUID()); if (f != null) finish(f, f.other(e.getEntity()), " left"); });
    }

    public static boolean fighting(Player p) { return FIGHTS.containsKey(p.getUUID()); }

    private static int no(CommandSourceStack s, String why) { s.sendFailure(Component.literal(why)); return 0; }

    static int offer(CommandSourceStack s, ServerPlayer to) throws CommandSyntaxException {
        var p = s.getPlayerOrException();
        String why = unfit(p, to);
        if (why != null) return no(s, why);
        int now = s.getServer().getTickCount();
        // Two players who challenge each other have both said yes.
        if (OFFERS.stream().anyMatch(o -> o.from.equals(to.getUUID()) && o.to.equals(p.getUUID()) && o.until > now)) return accept(s, to);
        OFFERS.removeIf(o -> o.from.equals(p.getUUID()));
        OFFERS.add(new Offer(p.getUUID(), to.getUUID(), now + OFFER));
        String name = p.getScoreboardName();
        to.sendSystemMessage(Component.empty().append(bold(name)).append(" wants a ").append(bold("friendly duel")).append(". Nobody dies or loses items.  ")
            .append(Component.literal("[ACCEPT]").withStyle(x -> x.withBold(true).withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent.RunCommand("/duel accept " + name)))));
        to.level().playSound(null, to.blockPosition(), SoundEvents.TRIDENT_HIT_GROUND, net.minecraft.sounds.SoundSource.PLAYERS, .5f, 1.4f);
        p.sendSystemMessage(Component.empty().append("Challenge sent to ").append(bold(to.getScoreboardName())).append(". They have 30 seconds."));
        return 1;
    }

    static int accept(CommandSourceStack s, ServerPlayer from) throws CommandSyntaxException {
        var p = s.getPlayerOrException();
        int now = s.getServer().getTickCount();
        if (OFFERS.stream().noneMatch(o -> o.from.equals(from.getUUID()) && o.to.equals(p.getUUID()) && o.until > now)) return no(s, "That challenge is no longer open.");
        String why = unfit(p, from);
        if (why != null) return no(s, why);
        begin(from, p);
        return 1;
    }

    private static String unfit(ServerPlayer p, ServerPlayer o) {
        if (p == o) return "You cannot duel yourself.";
        if (fighting(p) || fighting(o)) return "One of you is already in a duel.";
        if (p.level() != o.level() || p.distanceTo(o) > 24) return "Stand within 24 blocks of each other first.";
        if (!p.canHarmPlayer(o) || !o.canHarmPlayer(p)) return "You two cannot hurt each other here (same team, or player fights are off).";
        for (var x : List.of(p, o)) if (!x.isAlive() || x.isCreative() || x.isSpectator()) return "Both of you must be in Survival.";
        return null;
    }

    static void begin(ServerPlayer a, ServerPlayer b) {
        OFFERS.removeIf(o -> o.from.equals(a.getUUID()) || o.to.equals(a.getUUID()) || o.from.equals(b.getUUID()) || o.to.equals(b.getUUID()));
        TRUCES.remove(java.util.Set.of(a.getUUID(), b.getUUID()));
        var f = new Fight(a, b);
        FIGHTS.put(a.getUUID(), f); FIGHTS.put(b.getUUID(), f);
        for (var p : List.of(a, b)) p.sendSystemMessage(Component.empty().append(bold("Duel!")).append(" First to run out of health loses. Stay within " + (int) ARENA + " blocks. ").append(bold("/duel giveup")).append(" ends it."));
    }

    private static void tick(ServerTickEvent.Post e) {
        if (FIGHTS.isEmpty()) return;
        for (var f : new java.util.HashSet<>(FIGHTS.values())) {
            int left = COUNT - f.age++;
            if (left >= 0 && left % 20 == 0) for (var p : List.of(f.a, f.b)) {
                p.sendOverlayMessage(Component.literal(left == 0 ? "FIGHT!" : left / 20 + "...").withStyle(s -> s.withBold(true)).withColor(0xffeac27c));
                Guard.sound(p, left == 0 ? SoundEvents.TRIDENT_HIT_GROUND : SoundEvents.UI_BUTTON_CLICK.value(), .7f, left == 0 ? 1.4f : 1);
            }
            for (var p : List.of(f.a, f.b)) {
                if (!FIGHTS.containsKey(p.getUUID())) break;
                if (!p.isAlive()) finish(f, f.other(p), " fell");
                else if (p.level().dimension() != f.world || p.position().distanceTo(f.middle) > ARENA) finish(f, f.other(p), " ran away");
            }
            if (f.age > LIMIT && FIGHTS.containsKey(f.a.getUUID())) finish(f, null, "");
        }
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        var by = e.getSource().getEntity();
        var f = FIGHTS.get(e.getEntity().getUUID());
        if (f == null || by == e.getEntity()) {
            // A duellist cannot hurt other players either.
            if (f == null && e.getEntity() instanceof Player && by instanceof Player a && (fighting(a) || truce(a, e.getEntity()))) e.setCanceled(true);
            return;
        }
        if (by instanceof Player a && FIGHTS.get(a.getUUID()) != f || by != null && !f.started()) e.setCanceled(true);
    }

    private static void death(LivingDeathEvent e) {
        var f = FIGHTS.get(e.getEntity().getUUID());
        if (f == null || !(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;    // the void and /kill still kill; tick() ends the duel
        e.setCanceled(true);
        p.setHealth(1);
        finish(f, f.other(p), " lost");
    }

    /** Ends a fight; without a winner it is a draw. */
    private static void finish(Fight f, ServerPlayer winner, String how) {
        FIGHTS.remove(f.a.getUUID()); FIGHTS.remove(f.b.getUUID());
        restore(f.a, f.healthA); restore(f.b, f.healthB);
        int now = f.a.level().getServer().getTickCount();
        TRUCES.values().removeIf(until -> until <= now); TRUCES.put(java.util.Set.of(f.a.getUUID(), f.b.getUUID()), now + TRUCE);
        MutableComponent news;
        if (winner == null) news = Component.empty().append("The duel between ").append(bold(f.a.getScoreboardName())).append(" and ").append(bold(f.b.getScoreboardName())).append(" is a ").append(bold("draw")).append(".");
        else {
            var saved = winner.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
            int wins = saved.getIntOr(WINS, 0) + 1;
            saved.putInt(WINS, wins); winner.getPersistentData().put(Player.PERSISTED_NBT_TAG, saved);
            news = Component.empty().append(bold(winner.getScoreboardName())).append(" wins the duel! " + f.other(winner).getScoreboardName() + how + ". ").append(bold(wins + (wins == 1 ? " win" : " wins"))).append(" so far.");
            Guard.sound(winner, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .6f, 1);
        }
        for (var p : f.a.level().getServer().getPlayerList().getPlayers()) if (p == f.a || p == f.b || p.level() == f.a.level() && p.distanceTo(f.a) < 64) p.sendSystemMessage(news);
        for (var p : List.of(f.a, f.b)) p.sendSystemMessage(Component.empty().append(bold("Truce:")).append(" you two can't hurt each other for ").append(bold(TRUCE / 20 + " seconds")).append("."));
    }

    private static void restore(ServerPlayer p, float health) {
        if (!p.isAlive()) return;
        p.setHealth(Math.max(p.getHealth(), health));
        p.clearFire();
        for (var x : List.copyOf(p.getActiveEffects())) if (x.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) p.removeEffect(x.getEffect());
        Guard.forget(p);
    }

    private static Component bold(String s) { return Component.literal(s).withStyle(x -> x.withBold(true)); }
}
