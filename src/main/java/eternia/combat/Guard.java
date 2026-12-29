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
import net.minecraft.network.codec.ByteBufCodecs;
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
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What happens when a blow meets a raised weapon, the same against players and monsters: a sword's guard wears down and
 * breaks, a well-timed guard is a parry that leaves the attacker reeling and open to a riposte, and a parried shot flies
 * back. Server side, except for the guard bar the player's own client reads. Rules and reasons: docs/COMBAT_MECHANICS.md.
 */
public final class Guard {
    private Guard() {}

    public static final int FULL = 100;
    /** Guard lost to a blow: a base, plus this much for a blow worth the defender's whole health, up to {@link #WORST} of it. */
    static final float BASE = 15, PER_HEALTH = 30, WORST = 1.5f, SHOT = 8, HEAVY = 2;
    /** Guard regained per tick, how long after guarding that starts, and what a parry gives back. */
    static final float REGAIN = 1.5f, PARRY_GAIN = 20;
    static final int REST = 20;
    /** Ticks: the parry window, the wait between parries, and how soon a new raise may parry again. */
    static final int WINDOW = 6, RECOVER = 30, FEINT = 15;
    /** Ticks a parried or broken fighter reels, stays safe from reeling again, and a broken guard stays down. */
    static final int REEL = 25, STEADY = 40, DOWN = 50;
    static final float RIPOSTE = 1.5f;

    /** A fighter's guard. Times are the entity's own tick count. */
    private static final class State {
        float guard = FULL;
        int lastRaise = -100, parryUntil = -100, parryAgain, restUntil, downUntil, reelUntil, steadyUntil, openUntil;
        /** Who may riposte while this fighter reels. */
        LivingEntity opener;
    }
    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();
    record Returned(Projectile shot, ServerPlayer by, Vec3 at, double speed) {}
    static final List<Returned> RETURNS = new ArrayList<>();

    /** The guard bar, sent only to its owner: 0 to 100, negative while broken. */
    private static Supplier<AttachmentType<Integer>> bar;

    private static final List<BiConsumer<ServerPlayer, String>> LISTENERS = new ArrayList<>();
    /** Tells others when a player pulls off a move: guard, parry, riposte, arrow_return, guard_break, plunge, ground or wall. */
    public static void listen(BiConsumer<ServerPlayer, String> l) { LISTENERS.add(l); }
    static void did(ServerPlayer p, String move) { for (var l : LISTENERS) l.accept(p, move); }

    private static State state(LivingEntity e) { return STATES.computeIfAbsent(e, x -> new State()); }

    static void register(DeferredRegister<AttachmentType<?>> attachments) {
        bar = attachments.register("sword_guard", () -> AttachmentType.builder(() -> FULL).sync((holder, to) -> holder == to, ByteBufCodecs.VAR_INT).build());
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(Guard::raise);
        bus.addListener(Guard::blocked);
        bus.addListener(EventPriority.HIGH, Guard::struck);
        bus.addListener((AttackEntityEvent e) -> { if (reeling(e.getEntity())) e.setCanceled(true); });
        bus.addListener(Guard::end);
    }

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
        // Hammering the button is not timing: a raise soon after the last one cannot parry.
        boolean timed = p.tickCount - s.lastRaise >= FEINT && p.tickCount >= s.parryAgain;
        s.lastRaise = p.tickCount;
        // The window opens once the guard is really up: an ordinary shield takes five ticks to rise.
        s.parryUntil = timed ? p.tickCount + guard.blockDelayTicks() + WINDOW - 1 : -100;
    }

    private static void blocked(LivingShieldBlockEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getBlocked() || e.getBlockedDamage() <= 0) return;
        var s = state(p);
        var src = e.getDamageSource();
        boolean parry = s.parryUntil >= p.tickCount;
        s.parryUntil = -100;
        if (parry) { parry(p, s, src); return; }
        did(p, "guard");
        if (!sword(p)) return;    // shields hold for as long as vanilla lets them
        boolean heavy = heavy(src);
        s.guard -= cost(e.getBlockedDamage() / p.getMaxHealth(), strength(src), heavy, src.is(DamageTypeTags.IS_PROJECTILE));
        s.restUntil = p.tickCount + REST;
        if (heavy) burst(p, ParticleTypes.CRIT, 8);
        if (s.guard <= 0) shatter(p, src.getEntity() instanceof ServerPlayer by ? by : null);
        show(p, s);
    }

    static float cost(float share, float strength, boolean heavy, boolean shot) {
        return shot ? SHOT : (BASE + PER_HEALTH * Math.min(share, WORST)) * strength * (heavy ? HEAVY : 1);
    }

    /** Quick weak clicks barely move a guard; monsters always hit in earnest. */
    private static float strength(DamageSource src) {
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
        e.setAmount(e.getAmount() * RIPOSTE);
        sound(e.getEntity(), SoundEvents.PLAYER_ATTACK_CRIT, 1, .7f);
        burst(e.getEntity(), ParticleTypes.ENCHANTED_HIT, 18);
        if (a instanceof ServerPlayer p) { say(p, "**Riposte!**", 0xffeac27c); did(p, "riposte"); }
    }

    // ---- upkeep --------------------------------------------------------------------------------------------------

    private static void end(ServerTickEvent.Post e) {
        for (var r : RETURNS) giveBack(r);
        RETURNS.clear();
        STATES.entrySet().removeIf(x -> x.getKey().isRemoved());
        for (var x : STATES.entrySet()) {
            var s = x.getValue(); var who = x.getKey();
            if (s.reelUntil > who.tickCount && who.tickCount % 5 == 0 && who.level() instanceof ServerLevel l)
                l.sendParticles(ParticleTypes.CRIT, who.getX(), who.getY() + who.getBbHeight() + .25, who.getZ(), 3, .25, .05, .25, 0);
            if (!(who instanceof ServerPlayer p)) continue;
            if (s.downUntil > p.tickCount) { show(p, s); continue; }
            if (s.downUntil > 0) { s.downUntil = 0; s.guard = FULL / 2f; }
            if (sword(p)) s.restUntil = Math.max(s.restUntil, p.tickCount + REST / 2);
            if (s.guard < FULL && s.restUntil <= p.tickCount) s.guard = Math.min(FULL, s.guard + REGAIN);
            show(p, s);
        }
    }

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

    private static void say(ServerPlayer p, String text, int color) {
        var out = Component.empty();
        var parts = text.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) { boolean bold = i % 2 == 1; out.append(Component.literal(parts[i]).withStyle(s -> s.withBold(bold))); }
        p.sendOverlayMessage(out.withColor(color));
    }

    /** For tests: a fresh guard. */
    static void forget(LivingEntity e) { STATES.remove(e); if (e instanceof ServerPlayer p) p.setData(bar, FULL); }
}
