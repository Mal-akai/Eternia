package eternia.combat;

import eternia.text.Voice;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.entity.PartEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * One way to fight, whoever the foe is (GOD/Noxys, 1 Jan 2027: "i want players to battle and not just feel like button
 * mashing i want there to be skill needed", and "We want a combat system that is universal"). Rushed swings cost Stamina,
 * no burst takes everything, nobody is held helpless, and whoever falls hears what beat them: against players, monsters
 * and bosses alike. Only what needs another person is for fights between players: leaving the game gives up the fight,
 * the winner hears of it, and messages wait. Rules: docs/COMBAT_MECHANICS.md.
 */
public final class Clash {
    private Clash() {}

    /** Ticks since the last exchange after which a fight is over. */
    static final int LASTS = 200;
    /** What the most rushed swing takes, in hundredths of the Stamina. One that waited for the weapon is free. */
    static final float RUSHED = 5;
    /** Within this many ticks one foe can take this part of a player's full health; of anything more, only {@link #REST} counts. */
    static final int BURST = 40;
    static final float MOST = .5f, REST = .25f;
    /** How near the other fighter has to be for leaving the game to count as running away. */
    static final double NEAR = 64;
    /** The longest a player can be held in place in a fight, how long nobody can do it again, and the strongest slowness (0 is the first level). */
    static final int HOLD = 30, FREE = 100, SLOWEST = 2;
    private static final String FLED = "eternia_fled";

    /** How one player's present fight is going. */
    static final class Fight {
        int since, until; UUID foe; String foeName = "";
        final Map<String, Float> took = new LinkedHashMap<>();
        int struck, blocked, parried, dodged, broken, heavies, tired, stopped, swings, rushed, landed; float dealt;
        /** The blow that is landing right now: whoever dies of it is dead before it is counted. */
        String coming = ""; float amount;
        /** When, how much, and from whom (the entity's number). */
        final Deque<float[]> burst = new ArrayDeque<>();
        /** Everybody they trade blows with, and until when. */
        final Map<UUID, Integer> foes = new LinkedHashMap<>();
        int met() { return blocked + parried + dodged; }
    }
    /** Fights with players, and fights with everything else. */
    private static final Map<ServerPlayer, Fight> FIGHTS = new WeakHashMap<>(), HUNTS = new WeakHashMap<>();
    /** Until when nobody can hold this player again. */
    private static final Map<ServerPlayer, Integer> FREE_UNTIL = new WeakHashMap<>();
    /** Sent only to its owner: in a fight with another player. */
    private static Supplier<AttachmentType<Boolean>> fighting, practising;

    /** What a player who died is told about it, line by line. Empty: nobody beat them. */
    public record Recap(List<Component> lines) implements CustomPacketPayload {
        public static final Type<Recap> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "fight_recap"));
        static final StreamCodec<RegistryFriendlyByteBuf, Recap> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list(6)), Recap::lines, Recap::new);
        @Override public Type<Recap> type() { return TYPE; }
    }

    static void register(DeferredRegister<AttachmentType<?>> attachments) {
        practising = attachments.register("practice_fight", () -> AttachmentType.builder(() -> false).sync((holder, to) -> holder == to, ByteBufCodecs.BOOL).build());
        fighting = attachments.register("player_fight", () -> AttachmentType.builder(() -> false).sync((holder, to) -> holder == to, ByteBufCodecs.BOOL).build());
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, Clash::swing);
        bus.addListener(EventPriority.LOWEST, Clash::soften);
        bus.addListener(EventPriority.LOWEST, Clash::coming);
        bus.addListener(Clash::hurt);
        bus.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) died(p, e.getSource()); });
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) left(p); });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) returned(p); });
        bus.addListener(EventPriority.LOW, Clash::held);
        bus.addListener(Clash::tick);
        Guard.listen(Clash::moved);
    }
    static void payloads(RegisterPayloadHandlersEvent e) { e.registrar("1").playToClient(Recap.TYPE, Recap.CODEC, (m, c) -> MovesClient.recap = m.lines()); }

    private static int now(ServerPlayer p) { return p.level().getServer().getTickCount(); }
    private static Fight fight(ServerPlayer p) { var f = FIGHTS.get(p); return f == null || f.until <= now(p) ? null : f; }
    private static Fight hunt(ServerPlayer p) { var f = HUNTS.get(p); return f == null || f.until <= now(p) ? null : f; }
    /** This player and something that is no player are at it. */
    private static Fight meet(ServerPlayer p, LivingEntity foe) {
        var f = hunt(p);
        if (f == null) { HUNTS.put(p, f = new Fight()); f.since = now(p); }
        f.until = now(p) + LASTS; f.foes.put(foe.getUUID(), f.until); f.foe = foe.getUUID();
        return f;
    }
    /** Whether this player has traded blows with another player in the last ten seconds. Known to the server. */
    public static boolean fighting(ServerPlayer p) { return fight(p) != null; }
    /** The same, for the player's own client. */
    public static boolean known(Player p) { return p.getExistingData(fighting).orElse(false); }

    /** These two are at it. */
    static void meet(ServerPlayer a, ServerPlayer b) { if (a != b && !(a instanceof FakePlayer) && !(b instanceof FakePlayer)) { note(a, b); note(b, a); } }
    private static void note(ServerPlayer p, ServerPlayer foe) {
        var f = fight(p);
        if (f == null) { FIGHTS.put(p, f = new Fight()); f.since = now(p); p.setData(fighting, true); }
        f.until = now(p) + LASTS; f.foes.put(foe.getUUID(), f.until); f.foe = foe.getUUID(); f.foeName = foe.getScoreboardName();
    }
    private static void tick(ServerTickEvent.Post e) {
        int now = e.getServer().getTickCount();
        if (now % 20 == 0) HUNTS.entrySet().removeIf(x -> x.getValue().until <= now || x.getKey().isRemoved());
        if (FIGHTS.isEmpty()) return;
        FIGHTS.entrySet().removeIf(x -> {
            if (x.getValue().until > now && !x.getKey().isRemoved()) return false;
            if (!x.getKey().isRemoved()) x.getKey().setData(fighting, false);
            return true;
        });
    }
    /** How many others this player trades blows with right now. */
    static int foes(ServerPlayer p, Fight f) { int now = now(p); return (int) f.foes.values().stream().filter(x -> x > now).count(); }
    /** One of the foes fell. The fight goes on while there are others. */
    static void done(ServerPlayer p, ServerPlayer fallen) {
        var f = fight(p);
        if (f == null) return;
        f.foes.remove(fallen.getUUID());
        var server = p.level().getServer(); int now = now(p);
        ServerPlayer next = null; int until = now;
        for (var x : f.foes.entrySet()) if (x.getValue() > until && server.getPlayerList().getPlayer(x.getKey()) instanceof ServerPlayer o && o.isAlive()) { next = o; until = x.getValue(); }
        if (next == null) over(p); else { f.foe = next.getUUID(); f.foeName = next.getScoreboardName(); f.until = until; }
    }
    /** Over and done with, for both. */
    static void over(ServerPlayer p) { if (FIGHTS.remove(p) != null) p.setData(fighting, false); }
    /** A practice fight with one of the townsfolk: everything is as in a real one, but nobody is the foe. False once a real one has begun. */
    static boolean practice(ServerPlayer p, String name) {
        var f = fight(p);
        if (f != null && f.foe != net.minecraft.util.Util.NIL_UUID) return false;
        if (f == null) { FIGHTS.put(p, f = new Fight()); f.since = now(p); f.foe = net.minecraft.util.Util.NIL_UUID; f.foeName = name; p.setData(fighting, true); p.setData(practising, true); }
        f.until = now(p) + LASTS;
        return true;
    }
    static void practised(ServerPlayer p) { var f = fight(p); if (f != null && f.foe == net.minecraft.util.Util.NIL_UUID) over(p); p.setData(practising, false); }
    /** Known to the player's own client: this fight is only practice. */
    public static boolean practising(Player p) { return p.getExistingData(practising).orElse(false); }
    /** For launch tests that measure one blow after the other: Stamina back, and no fight remembered. */
    public static void fresh(ServerPlayer p) { Guard.forget(p); }
    static void forget(ServerPlayer p) { over(p); HUNTS.remove(p); FREE_UNTIL.remove(p); }

    // ---- the same for every foe ------------------------------------------------------------------------------------

    private static void swing(AttackEntityEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || Moves.striking() == p) return;
        if (!(e.getTarget() instanceof LivingEntity || e.getTarget() instanceof PartEntity<?>) || e.getTarget() instanceof ArmorStand) return;
        if (e.getTarget() instanceof ServerPlayer o && (o == p || !p.canHarmPlayer(o) || o.isCreative() || !eternia.death.Zones.fair(p, o))) return;   // a friend in the way, where nobody can be hurt, costs nothing
        float full = p.getAttackStrengthScale(.5f);
        var f = e.getTarget() instanceof ServerPlayer || practising(p) ? fight(p) : hunt(p);
        if (f != null) { f.swings++; if (full < .8f) f.rushed++; }
        Guard.spend(p, swingCost(full));
    }
    /** A swing that waited for the weapon is free; the sooner it follows the last, the more it costs. */
    static float swingCost(float full) { return full >= .9f ? 0 : RUSHED * (1 - full); }

    /** Nobody falls to one burst: the other has to live long enough to answer it. Bombs are meant to be deadly. */
    private static void soften(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getSource().getEntity() instanceof LivingEntity by) || by == p
            || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || bomb(e.getSource(), by) || e.getNewDamage() <= 0) return;
        Fight f;
        if (by instanceof ServerPlayer o) { meet(p, o); f = fight(p); } else f = meet(p, by);
        if (f == null) return;
        int now = now(p);
        f.burst.removeIf(x -> now - x[0] >= BURST);
        float had = 0; for (var x : f.burst) if (x[2] == by.getId() || by instanceof ServerPlayer) had += x[1];   // each monster by itself: a crowd is still a crowd
        float got = softened(e.getNewDamage(), had, p.getMaxHealth());
        f.burst.add(new float[]{now, got, by.getId()});
        if (got < e.getNewDamage()) e.setNewDamage(got);
    }
    /** Something that was set down and blew up, as opposed to a skill that ends in a bang. */
    private static boolean bomb(DamageSource s, LivingEntity by) { return by instanceof Player && s.is(DamageTypeTags.IS_EXPLOSION) && s.getDirectEntity() != null && s.getDirectEntity() != by; }

    /**
     * Skills that hold somebody in place are strong, but never a whole fight long: a dodge in time slips them, a hold
     * lasts {@link #HOLD} ticks at most, a dodge breaks it, and after it nobody can hold them for a while.
     */
    private static void held(MobEffectEvent.Applicable e) {
        if (shortening || !(e.getEntity() instanceof ServerPlayer p) || e.getEffectSource() == p || e.getResult() == MobEffectEvent.Applicable.Result.DO_NOT_APPLY) return;
        var x = e.getEffectInstance();
        if (x.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) return;
        if (e.getEffectSource() instanceof LivingEntity by && Moves.stepping(p) && !(by instanceof ServerPlayer o && !eternia.death.Zones.fair(p, o))) {
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            Moves.slipped(p, by);
            return;
        }
        boolean still = x.getEffect().equals(eternia.power.Status.PARALYSIS), slow = x.getEffect().equals(MobEffects.SLOWNESS) && x.getAmplifier() > SLOWEST && !Guard.reeling(p);
        if (!still && !slow || !(e.getEffectSource() instanceof LivingEntity)) return;
        if (e.getEffectSource() instanceof ServerPlayer by && !p.isCreative()) meet(p, by);
        int now = now(p);
        if (still && FREE_UNTIL.getOrDefault(p, 0) > now) {
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            if (e.getEffectSource() instanceof ServerPlayer by) Guard.say(by, "**Too soon!** They can't be held again yet", 0xffe07060);
            return;
        }
        if (still) FREE_UNTIL.put(p, now + Math.min(HOLD, x.getDuration()) + FREE);
        if (still && x.getDuration() <= HOLD) return;
        e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        shortening = true;
        try { p.addEffect(new MobEffectInstance(x.getEffect(), still ? HOLD : x.getDuration(), still ? x.getAmplifier() : SLOWEST, x.isAmbient(), x.isVisible(), x.showIcon()), e.getEffectSource()); } finally { shortening = false; }
        if (still) Guard.say(p, "**Held!** A dodge breaks it", 0xffffce71);
    }
    private static boolean shortening;
    static float softened(float damage, float had, float health) {
        float room = Math.max(0, health * MOST - had);
        return damage <= room ? damage : room + (damage - room) * REST;
    }

    // ---- keeping count ---------------------------------------------------------------------------------------------

    private static String kind(DamageSource s, LivingEntity by) {
        if (s.is(DamageTypeTags.IS_EXPLOSION)) return "blasts";
        if (s.getDirectEntity() instanceof Projectile) return "shots";
        if (!(by instanceof Player)) return s.getDirectEntity() == by && (s.is(DamageTypes.MOB_ATTACK) || s.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) ? "blows" : "skills";
        if (s.getDirectEntity() != by || !s.is(DamageTypes.PLAYER_ATTACK)) return "skills";
        return Moves.striking() == by ? "heavy strikes" : Guard.riposte(s) ? "ripostes" : "quick blows";
    }
    private static void coming(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getSource().getEntity() instanceof LivingEntity by) || by == p || e.getNewDamage() <= 0) return;
        Fight f;
        if (by instanceof ServerPlayer o) { meet(p, o); f = fight(p); } else f = meet(p, by);
        if (f != null) { f.coming = kind(e.getSource(), by); f.amount = Math.min(e.getNewDamage(), p.getHealth()); }
    }
    private static void hurt(LivingDamageEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getSource().getEntity() instanceof LivingEntity foe) || foe == p || e.getHealthDamage() <= 0 || !p.isAlive()) return;
        if (!(foe instanceof ServerPlayer by)) {
            var h = meet(p, foe); h.coming = "";
            h.took.merge(kind(e.getSource(), foe), e.getHealthDamage(), Float::sum); h.struck++;
            return;
        }
        meet(p, by);
        var f = fight(p); var g = fight(by);
        if (f == null || g == null) return;
        f.coming = "";
        f.took.merge(kind(e.getSource(), by), e.getHealthDamage(), Float::sum); f.struck++;
        g.dealt += e.getHealthDamage(); g.landed++;
    }
    private static void moved(ServerPlayer p, String move) { count(fight(p), move); count(hunt(p), move); }
    private static void count(Fight f, String move) {
        if (f == null) return;
        switch (move) {
            case "guard" -> f.blocked++; case "parry" -> f.parried++; case "dodge" -> f.dodged++; case "tired" -> f.tired++;
            case "broken" -> f.broken++; case "smashed" -> { f.broken++; f.heavies++; } case "stopped" -> f.stopped++;
            default -> {}
        }
    }

    // ---- how it ended ----------------------------------------------------------------------------------------------

    /** Killed by a monster while a friend's blade had only grazed them: nobody won that, and nobody may loot them. */
    private static final java.util.Set<ServerPlayer> GRAZED = java.util.Collections.newSetFromMap(new WeakHashMap<>());
    static final float GRAZE = .4f;
    public static boolean grazed(ServerPlayer p) { return GRAZED.contains(p); }
    private static void died(ServerPlayer p, DamageSource src) {
        var f = fight(p); var h = hunt(p);
        HUNTS.remove(p);
        if (h != null && !h.coming.isEmpty()) { h.took.merge(h.coming, h.amount, Float::sum); h.struck++; }
        if (h != null) { int now = now(p); h.foes.entrySet().removeIf(x -> x.getValue() <= now || !(((net.minecraft.server.level.ServerLevel) p.level()).getEntity(x.getKey()) instanceof LivingEntity o && o.isAlive())); }
        var beast = (src.getEntity() != null ? src.getEntity() : p.getKillCredit()) instanceof LivingEntity m && !(m instanceof Player) ? m : null;
        var told = h == null || beast == null ? List.<Component>of() : lesson(h, beast.getDisplayName().getString(), beast);
        if (f != null && src.getEntity() instanceof LivingEntity m && !(m instanceof Player) && (float) f.took.values().stream().mapToDouble(x -> x).sum() < p.getMaxHealth() * GRAZE) {
            GRAZED.add(p);
            if (p.connection != null) PacketDistributor.sendToPlayer(p, new Recap(told));
            for (var id : List.copyOf(f.foes.keySet())) if (p.level().getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer o) done(o, p);
            over(p);
            return;
        }
        var by = f == null ? null : p.level().getServer().getPlayerList().getPlayer(f.foe);
        if (f != null && !f.coming.isEmpty()) {
            f.took.merge(f.coming, f.amount, Float::sum); f.struck++; f.coming = "";
            var g = by == null ? null : fight(by); if (g != null) { g.landed++; g.dealt += f.amount; }
        }
        var killer = p.getKillCredit() instanceof ServerPlayer k && k != p ? k : by;
        if (p.connection != null) PacketDistributor.sendToPlayer(p, new Recap(f == null || killer == null ? told : lesson(f, killer.getScoreboardName(), killer)));
        if (killer != null && f != null) { won(killer, p.getScoreboardName()); SLAIN.add(p.getUUID()); done(killer, p); }
        over(p);
    }
    private static final java.util.Set<UUID> SLAIN = new java.util.HashSet<>();
    /** Asked once, when somebody wakes up: whether another player was the one who killed them. */
    public static boolean slain(ServerPlayer p) { return SLAIN.remove(p.getUUID()); }

    /** A duel is over; nobody died, so both hear it as a message. */
    static void duelled(ServerPlayer a, ServerPlayer b, ServerPlayer winner) {
        for (var p : List.of(a, b)) {
            var f = fight(p);
            if (f != null && winner != null) {
                if (p == winner) won(p, (p == a ? b : a).getScoreboardName());
                else { var out = Component.empty(); var lines = lesson(f, winner.getScoreboardName(), winner); for (int i = 1; i < lines.size(); i++) out.append(i == 1 ? "" : " ").append(lines.get(i)); Voice.SYSTEMUS.say("How " + winner.getScoreboardName() + " won", out).to(p); }
            }
        }
        over(a); over(b);
    }
    private static void won(ServerPlayer p, String loser) {
        var f = fight(p);
        if (f == null) return;
        Voice.SYSTEMUS.say("You beat " + loser, "You landed **" + f.landed + (f.landed == 1 ? " hit" : " hits") + "**, and blocked, parried or dodged **" + f.met() + "**. "
            + (p.getHealth() <= p.getMaxHealth() * .25f ? "{-Only " : "{+") + health(p) + " hearts left.}").to(p);
    }
    private static String health(LivingEntity p) { return hearts(p.getHealth()); }
    private static String hearts(float health) { double h = Math.ceil(health) / 2; return h == Math.floor(h) ? "" + (int) h : "" + h; }

    /** Who did it, with what, how the defence went, and the one thing that would have helped most. */
    static List<Component> lesson(Fight f, String foe, LivingEntity by) {
        var out = new ArrayList<Component>();
        int now = by == null ? 0 : by.level().getServer().getTickCount();
        int more = by == null ? 0 : (int) f.foes.entrySet().stream().filter(x -> !x.getKey().equals(by.getUUID()) && x.getValue() > now).count();
        out.add(Voice.SYSTEMUS.ink("**" + foe + (more > 0 ? " and " + more + (more > 1 ? " others" : " other") : "") + "** won" + (by == null ? "." : " with **" + health(by) + (by.getHealth() > 1 && by.getHealth() <= 2 ? " heart" : " hearts") + "** left.")));
        if (!f.took.isEmpty()) {
            var parts = new ArrayList<String>();
            f.took.entrySet().stream().sorted((a, b) -> Float.compare(b.getValue(), a.getValue())).limit(3).forEach(x -> parts.add(x.getKey() + " **" + hearts(x.getValue()) + "**"));
            out.add(Voice.SYSTEMUS.ink("Hearts lost to " + String.join(", ", parts) + "."));
        }
        int came = f.struck + f.met();
        if (came > 0) out.add(Voice.SYSTEMUS.ink("You stopped **" + f.met() + " of " + came + "** hits: " + f.blocked + " blocked, " + f.parried + " parried, " + f.dodged + " dodged."));
        out.add(Voice.SYSTEMUS.ink("{+Next time:} " + advice(f, by == null || by instanceof Player)));
        return List.copyOf(out);
    }
    static String advice(Fight f, boolean player) {
        if (f.foes.size() > 1 && f.tired == 0) return "**fight one at a time.** Step back until they stand **behind each other**, and **dodge** with <" + Moves.KEY + "> when two swing at once.";
        if (f.tired > 0 || f.swings >= 6 && f.rushed * 2 > f.swings) return "don't rush. **Wait for your weapon to recharge** between swings, or you run out of **Stamina**.";
        if (f.heavies > 0 || f.took.getOrDefault("heavy strikes", 0f) > total(f) * .4f) return "a **heavy strike** breaks a guard. **Hit them quickly** while they wind up, or **dodge** with <" + Moves.KEY + ">.";
        if (f.broken > 0) return "don't only block. **Strike back** before your **Stamina** runs out.";
        if (f.stopped > 1) return "a hit stops your **heavy strike**. Save it for when they " + (player ? "**guard** or **stumble**." : "**have just missed you** or **stumble**.");
        if (f.met() == 0 && f.struck > 1) return "press <key.use> with a sword **just before** the hit, or **dodge** with <" + Moves.KEY + ">.";
        if (f.took.getOrDefault("skills", 0f) + f.took.getOrDefault("shots", 0f) > total(f) * .6f) return "**dodge** skills and shots with <" + Moves.KEY + ">. Right on time, nothing can touch you.";
        if (!player) return "**dodge** or **parry**, then strike {+at once}: that hit is **half as strong again**. Low on hearts? **Step back and eat.**";
        return "fool them. **Wind up** a heavy strike, then **guard** or **dodge** instead, and hit when they fall for it.";
    }
    private static float total(Fight f) { float all = 0; for (float x : f.took.values()) all += x; return all; }

    // ---- running away ----------------------------------------------------------------------------------------------

    /**
     * Closing the game in the middle of a fight is giving up: they fall, and the other one wins. When the server ends the
     * connection (a kick, a stop, no answer for too long) or the line breaks, Minecraft notes a reason; when the player's
     * game closed it, there is none. A game that crashes looks the same as one that was closed.
     */
    private static void left(ServerPlayer p) {
        var f = fight(p);
        if (f != null && p.connection != null && closed(p.connection.getConnection().getDisconnectionDetails()) && risky(p, f)) flee(p, f);
        over(p);
    }
    static boolean closed(net.minecraft.network.DisconnectionDetails why) {
        return why == null || why.reason().getContents() instanceof TranslatableContents t && t.getKey().equals("disconnect.endOfStream");
    }
    static boolean risky(ServerPlayer p, Fight f) {
        return p.level().getServer().isRunning() && p.isAlive() && !p.isCreative() && !p.isSpectator() && !Duel.fighting(p) && close(p, f) != null;
    }
    /** The one of their foes who could still have struck them: the last to trade blows with them, if possible. */
    private static ServerPlayer close(ServerPlayer p, Fight f) {
        var all = new ArrayList<UUID>(); all.add(f.foe); f.foes.forEach((id, until) -> { if (until > now(p)) all.add(id); });
        for (var id : all) if (p.level().getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer by && by.isAlive() && by.level() == p.level() && by.distanceTo(p) <= NEAR) return by;
        return null;
    }
    private static ServerPlayer fleeing;
    /** Whether this player dies because they leave a fight right now: their things drop, there will be no body. */
    public static boolean fleeing(ServerPlayer p) { return fleeing == p; }
    static void flee(ServerPlayer p, Fight f) {
        var by = close(p, f);
        if (by == null) return;
        p.setHealth(0);
        fleeing = p;
        try { p.die(p.damageSources().playerAttack(by)); } finally { fleeing = null; }
        saved(p).putString(FLED, by.getScoreboardName());
    }
    static Fight now(ServerPlayer p, ServerPlayer foe) { meet(p, foe); return fight(p); }
    private static net.minecraft.nbt.CompoundTag saved(ServerPlayer p) {
        var all = p.getPersistentData(); var kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        all.put(Player.PERSISTED_NBT_TAG, kept);
        return kept;
    }
    private static void returned(ServerPlayer p) {
        String who = saved(p).getStringOr(FLED, "");
        if (who.isEmpty()) return;
        saved(p).remove(FLED);
        Voice.DANGER.say("You left in the middle of a fight", "That counts as **giving up**, so **" + who + "** won. Wait **10 seconds** after the last hit before you leave.").to(p);
        if (!p.isAlive()) eternia.death.Fallen.gaveUp(p);
    }
}
