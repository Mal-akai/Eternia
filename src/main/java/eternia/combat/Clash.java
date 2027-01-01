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
import net.minecraft.world.entity.player.Player;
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
 * A fight between players (GOD/Noxys, 1 Jan 2027: "i want players to battle and not just feel like button mashing i want
 * there to be skill needed"). Everything a fighter does, a swing, a skill, a dodge, a guarded blow, is paid from the one
 * bar under the crosshair ({@link Guard}), so whoever hammers the buttons stands there with nothing left. It also keeps
 * count of how the fight went, tells the loser what beat them, and lets nobody slip away by leaving the game.
 * Nothing here runs for players who are not fighting another player. Rules: docs/COMBAT_MECHANICS.md.
 */
public final class Clash {
    private Clash() {}

    /** Ticks since the last exchange after which a fight is over. */
    static final int LASTS = 200;
    /** What a swing takes from the bar: a full one, and what a rushed one costs on top. A skill, and a swing at nothing. */
    static final float SWING = 5, RUSHED = 10, SKILL = 16, WHIFF = 6;
    /** Somebody with nothing left hits this much softer. */
    static final float TIRED = .5f;
    /** Within this many ticks one player can take this part of another's full health; of anything more, only {@link #REST} counts. */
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
        final Deque<float[]> burst = new ArrayDeque<>();
        /** Everybody they trade blows with, and until when. */
        final Map<UUID, Integer> foes = new LinkedHashMap<>();
        /** Until when nobody can hold them again. */
        int free;
        int met() { return blocked + parried + dodged; }
    }
    private static final Map<ServerPlayer, Fight> FIGHTS = new WeakHashMap<>();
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
        bus.addListener(EventPriority.HIGH, (LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer && e.getSource().getDirectEntity() instanceof ServerPlayer by && by != e.getEntity() && Guard.down(by)) e.setAmount(e.getAmount() * TIRED);
        });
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
    /** Whether this player has traded blows with another in the last ten seconds. Known to the server. */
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
        if (FIGHTS.isEmpty()) return;
        int now = e.getServer().getTickCount();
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
    /** A practice fight with one of the townsfolk: everything costs as in a real one, but nobody is the foe. False once a real one has begun. */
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
    /** For launch tests that measure one blow after the other: breath back, and no fight remembered. */
    public static void fresh(ServerPlayer p) { Guard.forget(p); }

    // ---- everything costs ------------------------------------------------------------------------------------------

    private static void swing(AttackEntityEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || Moves.striking() == p) return;
        boolean player = e.getTarget() instanceof ServerPlayer o && o != p && p.canHarmPlayer(o) && !o.isCreative() && eternia.death.Zones.fair(p, o);   // a friend in the way, where nobody can be hurt, costs nothing
        var f = fight(p);
        if (!player && f == null) return;
        float full = p.getAttackStrengthScale(.5f);
        if (f != null) { f.swings++; if (full < .8f) f.rushed++; }
        Guard.spend(p, swingCost(full));
    }
    /** A swing that waited for the weapon costs little; one on top of the last costs three times as much. */
    static float swingCost(float full) { return full >= .9f ? SWING : SWING + RUSHED * (1 - full); }
    /** A swing at thin air, which only the player's own game knows of. */
    static void missed(ServerPlayer p) { var f = fight(p); if (f == null) return; f.swings++; Guard.spend(p, WHIFF); }

    /** Why a skill can't be used now, or null. */
    public static String tired(ServerPlayer p) { return Guard.down(p) && fighting(p) ? "Out of breath! Wait a moment" : null; }
    /** A skill was used. */
    public static void cast(ServerPlayer p) { if (fighting(p)) Guard.spend(p, SKILL); }

    /** Nobody falls to one burst: the other has to live long enough to answer it. Bombs are meant to be deadly. */
    private static void soften(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getSource().getEntity() instanceof ServerPlayer by) || by == p
            || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || bomb(e.getSource(), by) || e.getNewDamage() <= 0) return;
        meet(p, by);
        var f = fight(p);
        if (f == null) return;
        int now = now(p);
        f.burst.removeIf(x -> now - x[0] >= BURST);
        float had = 0; for (var x : f.burst) had += x[1];
        float got = softened(e.getNewDamage(), had, p.getMaxHealth());
        f.burst.add(new float[]{now, got});
        if (got < e.getNewDamage()) e.setNewDamage(got);
    }
    /** Something that was set down and blew up, as opposed to a skill that ends in a bang. */
    private static boolean bomb(DamageSource s, ServerPlayer by) { return s.is(DamageTypeTags.IS_EXPLOSION) && s.getDirectEntity() != null && s.getDirectEntity() != by; }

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
        if (!still && !slow) return;
        if (e.getEffectSource() instanceof ServerPlayer by && !p.isCreative()) meet(p, by);
        var f = fight(p);
        if (f == null) return;
        int now = now(p);
        if (still && f.free > now) {
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            if (e.getEffectSource() instanceof ServerPlayer by) Guard.say(by, "**Too soon!** They can't be held again yet", 0xffe07060);
            return;
        }
        if (still) f.free = now + Math.min(HOLD, x.getDuration()) + FREE;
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

    private static String kind(DamageSource s, ServerPlayer by) {
        if (s.is(DamageTypeTags.IS_EXPLOSION)) return "blasts";
        if (s.getDirectEntity() instanceof Projectile) return "shots";
        if (s.getDirectEntity() != by || !s.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)) return "skills";
        return Moves.striking() == by ? "heavy strikes" : Guard.riposte(s) ? "ripostes" : "quick blows";
    }
    private static void coming(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getSource().getEntity() instanceof ServerPlayer by) || by == p || e.getNewDamage() <= 0) return;
        meet(p, by);
        var f = fight(p);
        if (f != null) { f.coming = kind(e.getSource(), by); f.amount = Math.min(e.getNewDamage(), p.getHealth()); }
    }
    private static void hurt(LivingDamageEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getSource().getEntity() instanceof ServerPlayer by) || by == p || e.getHealthDamage() <= 0 || !p.isAlive()) return;
        meet(p, by);
        var f = fight(p); var g = fight(by);
        if (f == null || g == null) return;
        f.coming = "";
        f.took.merge(kind(e.getSource(), by), e.getHealthDamage(), Float::sum); f.struck++;
        g.dealt += e.getHealthDamage(); g.landed++;
    }
    private static void moved(ServerPlayer p, String move) {
        var f = fight(p);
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
        var f = fight(p);
        if (f != null && src.getEntity() instanceof LivingEntity m && !(m instanceof Player) && (float) f.took.values().stream().mapToDouble(x -> x).sum() < p.getMaxHealth() * GRAZE) {
            GRAZED.add(p);
            if (p.connection != null) PacketDistributor.sendToPlayer(p, new Recap(List.of()));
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
        if (p.connection != null) PacketDistributor.sendToPlayer(p, new Recap(f == null || killer == null ? List.of() : lesson(f, killer.getScoreboardName(), killer)));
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
    private static String health(Player p) { return hearts(p.getHealth()); }
    private static String hearts(float health) { double h = Math.ceil(health) / 2; return h == Math.floor(h) ? "" + (int) h : "" + h; }

    /** Who did it, with what, how the defence went, and the one thing that would have helped most. */
    static List<Component> lesson(Fight f, String foe, ServerPlayer by) {
        var out = new ArrayList<Component>();
        int more = by == null ? 0 : (int) f.foes.entrySet().stream().filter(x -> !x.getKey().equals(by.getUUID()) && x.getValue() > now(by)).count();
        out.add(Voice.SYSTEMUS.ink("**" + foe + (more > 0 ? " and " + more + (more > 1 ? " others" : " other") : "") + "** won" + (by == null ? "." : " with **" + health(by) + (by.getHealth() > 1 && by.getHealth() <= 2 ? " heart" : " hearts") + "** left.")));
        if (!f.took.isEmpty()) {
            var parts = new ArrayList<String>();
            f.took.entrySet().stream().sorted((a, b) -> Float.compare(b.getValue(), a.getValue())).limit(3).forEach(x -> parts.add(x.getKey() + " **" + hearts(x.getValue()) + "**"));
            out.add(Voice.SYSTEMUS.ink("Hearts lost to " + String.join(", ", parts) + "."));
        }
        int came = f.struck + f.met();
        if (came > 0) out.add(Voice.SYSTEMUS.ink("You stopped **" + f.met() + " of " + came + "** hits: " + f.blocked + " blocked, " + f.parried + " parried, " + f.dodged + " dodged."));
        out.add(Voice.SYSTEMUS.ink("{+Next time:} " + advice(f)));
        return List.copyOf(out);
    }
    static String advice(Fight f) {
        if (f.foes.size() > 1 && f.tired == 0) return "**fight one at a time.** Step back until they stand **behind each other**, and **dodge** with <" + Moves.KEY + "> when two swing at once.";
        if (f.tired > 0 || f.swings >= 6 && f.rushed * 2 > f.swings) return "don't rush. **Wait for your weapon to recharge** between swings, or you run out of breath.";
        if (f.heavies > 0 || f.took.getOrDefault("heavy strikes", 0f) > total(f) * .4f) return "a **heavy strike** breaks a guard. **Hit them quickly** while they wind up, or **dodge** with <" + Moves.KEY + ">.";
        if (f.broken > 0) return "don't only block. **Strike back** before your bar runs out.";
        if (f.stopped > 1) return "a quick hit stops your **heavy strike**. Save it for somebody who **guards** or **stumbles**.";
        if (f.met() == 0 && f.struck > 1) return "press <key.use> with a sword **just before** the hit, or **dodge** with <" + Moves.KEY + ">.";
        if (f.took.getOrDefault("skills", 0f) + f.took.getOrDefault("shots", 0f) > total(f) * .6f) return "**dodge** skills and shots with <" + Moves.KEY + ">. Right on time, nothing can touch you.";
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
