package eternia.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What happens when a blow meets a raised weapon, the same against players and monsters: a held sword stops shots only, a
 * sword raised just before a blow stops that too, and perfect timing is a parry that leaves the attacker reeling and open
 * to a riposte. Timing is judged by what the defender saw: their delay to the server is measured in ticks and taken off,
 * so a slow connection or a slow server moves the window and does not shrink it. Server side, except for the guard bar
 * the player's own client reads. Rules and reasons: docs/COMBAT_MECHANICS.md.
 */
public final class Guard {
    private Guard() {}

    public static final int FULL = 100;
    /** Guard lost to a blow: a base, plus this much for a blow worth the defender's whole health, up to {@link #WORST} of it. */
    static final float BASE = 15, PER_HEALTH = 30, WORST = 1.5f, SHOT = 8, HEAVY = 2;
    /** Guard regained per tick, how long after guarding that starts, and what a parry gives back. */
    static final float REGAIN = 1.5f, PARRY_GAIN = 20;
    static final int REST = 20;
    /** Ticks: how long before a blow a raise parries it or blocks it, the wait between parries, and the wait after a raise that caught nothing. */
    static final int WINDOW = 6, BLOCK = 15, RECOVER = 30, FEINT = 30;
    /** Ticks of delay that are made up for at most, so pretending to lag gains little, and how much of it may be mere jitter. */
    static final int MOST_LAG = 6, JITTER = 2;
    /** Ticks a parried or broken fighter reels, stays safe from reeling again, and a broken guard stays down. */
    static final int REEL = 25, STEADY = 40, DOWN = 50, HEAVY_REEL = 12;
    /** Ticks somebody who spent the whole bar by themselves needs to catch their breath, and how long a shield stays down after a heavy strike. */
    static final int TIRED = 40, SHIELD_DOWN = 60;
    static final float RIPOSTE = 1.5f;

    /** A fighter's guard. Times are the entity's own tick count. */
    private static final class State {
        float guard = FULL;
        int lastRaise = -100, parryAgain, restUntil, downUntil, reelUntil, steadyUntil, openUntil;
        /** Who may riposte while this fighter reels. */
        LivingEntity opener;
        /** Whether the present raise was in time to stop blows, how long the weapon takes to rise, and whether it has caught anything. */
        boolean timed, caught = true;
        int delay;
        Late late;
    }
    /** A blow that just got through, in case the raise that should have met it is still on its way. */
    private record Late(DamageSource src, float hurt, float cost, int at) {}
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();
    record Returned(Projectile shot, ServerPlayer by, Vec3 at, double speed) {}
    static final List<Returned> RETURNS = new ArrayList<>();

    /** The guard bar, sent only to its owner: 0 to 100, negative while broken. */
    private static Supplier<AttachmentType<Integer>> bar;
    /** Sent only to its owner: whether raising the sword now would be in time for a blow. */
    private static Supplier<AttachmentType<Boolean>> ready;

    /** There and back, to learn how many server ticks lie between something happening and the player's answer to it. */
    public record Echo(int tick) implements CustomPacketPayload {
        public static final Type<Echo> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "sword_echo"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Echo> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Echo::tick, Echo::new);
        @Override public Type<Echo> type() { return TYPE; }
    }
    private static final int ECHO_EVERY = 20;
    private static final class Link { int sent = -1; float ticks = -1; }
    private static final Map<ServerPlayer, Link> LINKS = new WeakHashMap<>();

    private static final List<BiConsumer<ServerPlayer, String>> LISTENERS = new ArrayList<>();
    /** Tells others when a player pulls off a move: guard, parry, riposte, arrow_return, guard_break, plunge, ground or wall. */
    public static void listen(BiConsumer<ServerPlayer, String> l) { LISTENERS.add(l); }
    static void did(ServerPlayer p, String move) { for (var l : LISTENERS) l.accept(p, move); }

    /** Server side: nothing left, by a broken guard or by rushing. */
    static boolean down(ServerPlayer p) { var s = STATES.get(p); return s != null && s.downUntil > p.tickCount; }
    /** Server side: what is left of the bar. */
    static float poise(ServerPlayer p) { var s = STATES.get(p); return s == null ? FULL : s.downUntil > p.tickCount ? 0 : s.guard; }
    static void gain(ServerPlayer p, float n) { var s = state(p); if (s.downUntil > p.tickCount) return; s.guard = Math.min(FULL, s.guard + n); show(p, s); }
    /** A move is paid for. Whoever spends the last of it is out of breath: no guard, no dodge, no skills, and soft blows. */
    static void spend(ServerPlayer p, float n) {
        if (n <= 0 || p.isCreative() || down(p)) return;
        var s = state(p);
        s.guard -= n;
        s.restUntil = Math.max(s.restUntil, p.tickCount + REST / 2);
        if (s.guard <= 0) {
            s.guard = 0; s.downUntil = p.tickCount + TIRED;
            if (sword(p)) p.stopUsingItem();
            sound(p, SoundEvents.PLAYER_BREATH, 1, .8f);
            say(p, "**Out of breath!** Don't rush", 0xffe07060);
            did(p, "tired");
        }
        show(p, s);
    }
    /** That blow was dodged after all. */
    static void undone(ServerPlayer p) { var s = STATES.get(p); if (s != null) s.late = null; }
    /** Opens a fighter who struck at nothing to one riposte, without making them reel. */
    static boolean expose(LivingEntity foe, LivingEntity by) { var s = state(foe); s.opener = by; s.openUntil = foe.tickCount + REEL; return true; }
    /** Whether this hit is the riposte after a parry or a dodge. */
    private static DamageSource riposte;
    static boolean riposte(DamageSource s) { return riposte == s; }

    private static State state(LivingEntity e) { return STATES.computeIfAbsent(e, x -> new State()); }

    static void register(DeferredRegister<AttachmentType<?>> attachments) {
        bar = attachments.register("sword_guard", () -> AttachmentType.builder(() -> FULL).sync((holder, to) -> holder == to, ByteBufCodecs.VAR_INT).build());
        ready = attachments.register("sword_ready", () -> AttachmentType.builder(() -> true).sync((holder, to) -> holder == to, ByteBufCodecs.BOOL).build());
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(Guard::raise);
        bus.addListener(Guard::blocked);
        bus.addListener(EventPriority.HIGH, Guard::struck);
        bus.addListener(Guard::hurt);
        bus.addListener((AttackEntityEvent e) -> { if (reeling(e.getEntity())) e.setCanceled(true); });
        bus.addListener(Guard::end);
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { STATES.remove(p); LINKS.remove(p); } });
    }

    static void payloads(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playBidirectional(Echo.TYPE, Echo.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) heard(p, m.tick()); }, (m, c) -> c.reply(m));
    }

    private static void heard(ServerPlayer p, int tick) {
        var link = LINKS.get(p);
        if (link == null || link.sent < 0 || link.sent != tick) return;
        link.sent = -1;
        int took = Mth.clamp(p.level().getServer().getTickCount() - tick, 0, 2 * MOST_LAG);
        link.ticks = link.ticks < 0 ? took : Mth.lerp(.3f, link.ticks, took);
    }

    /** Ticks from a thing happening on the server to this player's answer to it arriving, as far as it is made up for. */
    static int lag(ServerPlayer p) { var l = LINKS.get(p); return l == null || l.ticks < 0 ? 0 : Math.min(MOST_LAG, Math.round(l.ticks)); }
    /** For tests. */
    static void lag(ServerPlayer p, int ticks) { var l = new Link(); l.ticks = ticks; LINKS.put(p, l); }

    /** Known to the player's own client: whether raising the sword now would be in time for a blow. */
    public static boolean ready(Player p) { return p.getExistingData(ready).orElse(true); }
    public static int bar(Player p) { return p.getExistingData(bar).orElse(FULL); }
    /** Known on both sides: whether the player's guard is broken, so the sword cannot be raised. */
    public static boolean broken(Player p) { return bar(p) < 0; }
    /** Server side: whether this fighter was parried or guard-broken a moment ago and can neither hit nor guard. */
    public static boolean reeling(LivingEntity e) { var s = STATES.get(e); return s != null && s.reelUntil > e.tickCount; }

    private static boolean sword(Player p) { return p.isUsingItem() && p.getUseItem().is(ItemTags.SWORDS); }

    // ---- raising and blocking ------------------------------------------------------------------------------------

    private static void raise(LivingEntityUseItemEvent.Start e) {
        var guard = e.getItem().get(DataComponents.BLOCKS_ATTACKS);
        if (!(e.getEntity() instanceof ServerPlayer p) || guard == null) return;
        var s = state(p);
        // Hammering the button is not timing: a raise that caught nothing must be waited out before the next one counts.
        s.timed = rested(p, s);
        s.lastRaise = p.tickCount; s.caught = false; s.delay = guard.blockDelayTicks();
        var late = s.late; s.late = null;
        // To this player, a blow that landed within their delay had not landed yet when they raised the sword.
        if (late == null || !s.timed || !e.getItem().is(ItemTags.SWORDS) || p.tickCount - late.at > lag(p) || !p.isAlive()) return;
        s.caught = true;
        Moves.undone(p);
        if (late.src.getEntity() instanceof ServerPlayer by) Clash.meet(p, by);
        p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + late.hurt));
        if (p.tickCount >= s.parryAgain) { parry(p, s, late.src); return; }
        did(p, "guard");
        sound(p, SoundEvents.TRIDENT_HIT_GROUND, 1, 1);
        wear(p, s, late.src, late.cost);
    }

    private static boolean rested(ServerPlayer p, State s) { return s.caught || p.tickCount - s.lastRaise >= FEINT; }

    /** How many ticks before the blow, as the defender saw it, the weapon was up. */
    private static int lead(ServerPlayer p, State s) { return p.tickCount - s.lastRaise - s.delay + Math.max(0, lag(p) - JITTER); }

    private static void blocked(LivingShieldBlockEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getBlocked() || e.getBlockedDamage() <= 0) return;
        var s = state(p);
        var src = e.getDamageSource();
        int lead = lead(p, s);
        boolean shot = src.is(DamageTypeTags.IS_PROJECTILE);
        // Holding a sword up stops shots. A blow has to be met.
        if (sword(p) && !shot && (!s.timed || lead >= BLOCK)) { e.setBlocked(false); return; }
        boolean parry = s.timed && !s.caught && lead < WINDOW && p.tickCount >= s.parryAgain;
        s.caught = true;
        if (src.getEntity() instanceof ServerPlayer by) Clash.meet(p, by);
        if (parry) { parry(p, s, src); return; }
        if (Moves.heavy(src) || Spar.heavy(src)) { smashed(p, Moves.striking()); return; }
        did(p, "guard");
        if (sword(p)) wear(p, s, src, cost(p, src, e.getBlockedDamage()));    // shields hold for as long as vanilla lets them
    }

    /** A heavy strike goes through any guard: a sword's breaks, a shield is knocked down. Only a parry or a dodge stops it. */
    private static void smashed(ServerPlayer p, ServerPlayer by) {
        if (sword(p)) { shatter(p, by); did(p, "smashed"); return; }
        var shield = p.getUseItem();
        p.getCooldowns().addCooldown(shield, SHIELD_DOWN);
        p.stopUsingItem();
        sound(p, SoundEvents.SHIELD_BREAK.value(), 1, .8f);
        say(p, "**Shield knocked down!** Get away", 0xffe07060); did(p, "smashed");
        if (by != null) { say(by, "**Shield down!** Strike", 0xffeac27c); did(by, "guard_break"); }
    }

    private static float cost(ServerPlayer p, DamageSource src, float damage) {
        return cost(damage / p.getMaxHealth(), strength(src), heavy(src), src.is(DamageTypeTags.IS_PROJECTILE));
    }

    private static void wear(ServerPlayer p, State s, DamageSource src, float cost) {
        s.guard -= cost;
        s.restUntil = p.tickCount + REST;
        if (heavy(src)) burst(p, ParticleTypes.CRIT, 8);
        if (s.guard <= 0) { shatter(p, src.getEntity() instanceof ServerPlayer by ? by : null); did(p, "broken"); }
        show(p, s);
    }

    /** Remembers a blow a sword could have met, for a raise that is still on its way. */
    private static void hurt(LivingDamageEvent.Post e) {
        var src = e.getSource();
        if (!(e.getEntity() instanceof ServerPlayer p) || lag(p) == 0 || !src.is(Swordplay.DEFLECTS) || src.is(DamageTypeTags.IS_PROJECTILE)
            || !p.getMainHandItem().is(ItemTags.SWORDS) || broken(p) || reeling(p) || !(src.getDirectEntity() instanceof LivingEntity by)) return;
        Vec3 to = by.position().subtract(p.position()).multiply(1, 0, 1).normalize(), look = p.calculateViewVector(0, p.getYHeadRot());
        if (to.dot(look) < Math.cos(Math.toRadians(Swordplay.GUARD_ANGLE))) return;
        state(p).late = new Late(src, e.getHealthDamage(), cost(p, src, e.getHealthDamage()), p.tickCount);
    }

    static float cost(float share, float strength, boolean heavy, boolean shot) {
        return shot ? SHOT : (BASE + PER_HEALTH * Math.min(share, WORST)) * strength * (heavy ? HEAVY : 1);
    }

    /** Quick weak clicks barely move a guard; monsters always hit in earnest. */
    static float strength(DamageSource src) {
        return src.getDirectEntity() instanceof Player a ? Mth.clamp(a.getAttackStrengthScale(.5f), .15f, 1) : 1;
    }

    /** Axes and blows struck while falling are the answer to a fighter who only guards. */
    private static boolean heavy(DamageSource src) {
        return src.getDirectEntity() instanceof LivingEntity a && (a.getMainHandItem().is(ItemTags.AXES) || a instanceof Player && a.fallDistance > 0 && !a.onGround());
    }

    // ---- parry ---------------------------------------------------------------------------------------------------

    private static void parry(ServerPlayer p, State s, DamageSource src) {
        s.parryAgain = p.tickCount + RECOVER;
        s.guard = Math.min(FULL, s.guard + PARRY_GAIN);
        p.addEffect(new MobEffectInstance(MobEffects.HASTE, 40, 1));
        sound(p, SoundEvents.TRIDENT_HIT_GROUND, .9f, 1.65f); sound(p, SoundEvents.ANVIL_LAND, .35f, 1.9f);
        burst(p, ParticleTypes.CRIT, 14);
        show(p, s);
        did(p, "parry");
        Moves.shake(p); if (src.getDirectEntity() instanceof ServerPlayer by) Moves.shake(by);
        if (src.getDirectEntity() instanceof Projectile shot && !(shot instanceof ThrownTrident)) {
            // The shot is still inside its own hit code: turn it once this tick is over.
            RETURNS.add(new Returned(shot, p, src.getEntity() instanceof LivingEntity by ? by.getEyePosition() : null, Math.max(1.6, shot.getDeltaMovement().length())));
            say(p, "**Parry!** Straight back at them", 0xffeac27c);
        } else if (src.getDirectEntity() instanceof LivingEntity foe && open(foe, p)) say(p, "**Parry!** Hit them now", 0xffeac27c);
        else say(p, "**Parry!**", 0xffeac27c);
    }

    /** Leaves a fighter open to one riposte, and reeling unless it is too big to be knocked off its stride. */
    private static boolean open(LivingEntity foe, LivingEntity by) {
        var s = state(foe);
        if (s.steadyUntil > foe.tickCount) return false;
        s.opener = by;
        reel(foe, s, !(foe instanceof Player) && (foe.typeHolder().is(Tags.EntityTypes.BOSSES) || foe.getMaxHealth() >= 150));
        if (foe == Moves.striking()) { s.openUntil += HEAVY_REEL; if (s.reelUntil > 0) s.reelUntil += HEAVY_REEL; }   // the harder they swing
        return true;
    }

    private static void reel(LivingEntity e, State s, boolean giant) {
        s.steadyUntil = e.tickCount + REEL + STEADY;
        s.openUntil = e.tickCount + REEL;
        if (giant) { return; }
        s.reelUntil = e.tickCount + REEL;
        e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, REEL, 3, false, false));
        if (e.isUsingItem()) e.stopUsingItem();
        if (e instanceof ServerPlayer p) say(p, "**You reel!** Get away", 0xffe07060);
    }

    private static void shatter(ServerPlayer p, ServerPlayer by) {
        var s = state(p);
        s.guard = 0; s.downUntil = p.tickCount + DOWN;
        p.stopUsingItem();
        s.opener = null;
        if (s.steadyUntil <= p.tickCount) reel(p, s, false);
        sound(p, SoundEvents.SHIELD_BREAK.value(), 1, .8f);
        burst(p, ParticleTypes.CRIT, 20);
        say(p, "**Guard broken!** Get away", 0xffe07060);
        show(p, s);
        if (by != null) { say(by, "**Guard broken!** Strike", 0xffeac27c); did(by, "guard_break"); }
    }

    /** A plunge from above goes straight through a guard. Returns whether there was one. */
    static boolean smash(LivingEntity e, ServerPlayer by) {
        if (!(e instanceof ServerPlayer p) || !sword(p) || !p.isBlocking()) return false;
        shatter(p, by);
        return true;
    }

    private static void struck(LivingIncomingDamageEvent e) {
        var src = e.getSource();
        if (!(src.getDirectEntity() instanceof LivingEntity a) || a != src.getEntity()) return;
        if (!(a instanceof Player) && reeling(a)) { e.setCanceled(true); return; }
        var s = STATES.get(e.getEntity());
        if (s == null || s.opener != a || s.openUntil <= e.getEntity().tickCount || strength(src) < .5f) return;
        s.opener = null;
        riposte = src;
        e.setAmount(e.getAmount() * RIPOSTE);
        sound(e.getEntity(), SoundEvents.PLAYER_ATTACK_CRIT, 1, .7f);
        burst(e.getEntity(), ParticleTypes.ENCHANTED_HIT, 18);
        if (a instanceof ServerPlayer p) { say(p, "**Riposte!**", 0xffeac27c); did(p, "riposte"); }
    }

    // ---- upkeep --------------------------------------------------------------------------------------------------

    private static void end(ServerTickEvent.Post e) {
        for (var r : RETURNS) giveBack(r);
        RETURNS.clear(); riposte = null;
        STATES.entrySet().removeIf(x -> x.getKey().isRemoved());
        int now = e.getServer().getTickCount();
        if (now % ECHO_EVERY == 0) for (var p : e.getServer().getPlayerList().getPlayers()) if (p.getMainHandItem().is(ItemTags.SWORDS) || Clash.fighting(p)) {
            var link = LINKS.computeIfAbsent(p, x -> new Link());
            // One question at a time; one that was lost is asked again after five seconds.
            if (link.sent >= 0 && now - link.sent < 5 * ECHO_EVERY) continue;
            link.sent = now;
            PacketDistributor.sendToPlayer(p, new Echo(now));
        }
        for (var x : STATES.entrySet()) {
            var s = x.getValue(); var who = x.getKey();
            if (s.reelUntil > who.tickCount && who.tickCount % 5 == 0 && who.level() instanceof ServerLevel l)
                l.sendParticles(ParticleTypes.CRIT, who.getX(), who.getY() + who.getBbHeight() + .25, who.getZ(), 3, .25, .05, .25, 0);
            if (!(who instanceof ServerPlayer p)) continue;
            boolean can = rested(p, s) && s.downUntil <= p.tickCount;
            if (ready(p) != can) p.setData(ready, can);
            refill(p, s);
        }
    }
    private static void refill(ServerPlayer p, State s) {
        if (s.downUntil > p.tickCount) { show(p, s); return; }
        if (s.downUntil > 0) { s.downUntil = 0; s.guard = FULL / 2f; }
        if (sword(p)) s.restUntil = Math.max(s.restUntil, p.tickCount + REST / 2);
        if (s.guard < FULL && s.restUntil <= p.tickCount) s.guard = Math.min(FULL, s.guard + REGAIN);
        show(p, s);
    }
    /** For tests: lets this many ticks pass for the bar. */
    static void pass(ServerPlayer p, int ticks) { for (int i = 0; i < ticks; i++) { p.tickCount++; refill(p, state(p)); } }

    /** Sent in steps of five, so a refilling bar is not a packet a tick. */
    private static void show(ServerPlayer p, State s) {
        int now = s.downUntil > p.tickCount ? -1 : Mth.ceil(s.guard / 5) * 5;
        if (bar(p) != now) p.setData(bar, now);
    }

    static void giveBack(Returned r) {
        var shot = r.shot; var p = r.by;
        if (!shot.isAlive() || !p.isAlive() || shot.level() != p.level()) return;
        Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(.6));
        Vec3 to = r.at == null ? from.add(p.getLookAngle().scale(8)) : r.at.add(0, -.4, 0);
        double ticks = to.distanceTo(from) / r.speed;
        shot.setPos(from);
        shot.setOwner(p);
        shot.setDeltaMovement(to.subtract(from).normalize().scale(r.speed).add(0, .025 * ticks, 0));    // half of an arrow's fall
        shot.needsSync = true;
        did(p, "arrow_return");
    }

    static void sound(Entity e, SoundEvent s, float volume, float pitch) { e.level().playSound(null, e.blockPosition(), s, SoundSource.PLAYERS, volume, pitch); }

    private static void burst(LivingEntity e, ParticleOptions what, int n) {
        Vec3 at = e.getEyePosition().add(e.getLookAngle().scale(.7)).add(0, -.3, 0);
        if (e.level() instanceof ServerLevel l) l.sendParticles(what, at.x, at.y, at.z, n, .2, .2, .2, .25);
    }

    static void say(ServerPlayer p, String text, int color) {
        var out = Component.empty();
        var parts = text.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) { boolean bold = i % 2 == 1; out.append(Component.literal(parts[i]).withStyle(s -> s.withBold(bold))); }
        p.sendOverlayMessage(out.withColor(color));
    }

    /** For tests: a fresh guard. */
    static void forget(LivingEntity e) { STATES.remove(e); if (e instanceof ServerPlayer p) { Moves.forget(p); Clash.over(p); p.setData(bar, FULL); p.setData(ready, true); } }
}
