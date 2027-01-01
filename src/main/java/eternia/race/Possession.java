package eternia.race;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.text.Emphasis;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Possession, from the Adjudicator's ghost form. A creature that fails its saving throw becomes the demon's body: it
 * goes where the demon goes, takes the blows and strikes with its own strength. A player is asked first; a willing one
 * carries the demon and is stronger for it. A Sin can force its way in, for ten seconds, and feeds on the host.
 */
public final class Possession {
    private Possession() {}
    static final double REACH = 8;
    /** Ticks a forced possession of a player lasts, and what being thrown out of a dead body costs. */
    static final int FORCED = 200;
    static final float TORN = 4;
    private static final String MARK = "eternia_possessed";

    private static final class Host {
        final LivingEntity body; final boolean forced; final long until;
        Host(LivingEntity body, boolean forced, long until) { this.body = body; this.forced = forced; this.until = until; }
    }
    private static final Map<ServerPlayer, Host> HOSTS = new WeakHashMap<>();

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, (LivingIncomingDamageEvent e) -> {
            // Whoever is inside a body is out of reach; the body takes the blow.
            if (!(e.getEntity() instanceof ServerPlayer p) || !busy(p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
            e.setCanceled(true);
            var body = worn(p);   // both stand on one spot, so a blow can land on the wrong one
            if (body != null && e.getSource().getEntity() != body && e.getSource().getEntity() != p) body.hurtServer((ServerLevel) p.level(), e.getSource(), e.getAmount());
        });
        bus.addListener((LivingChangeTargetEvent e) -> { if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && busy(p)) e.setCanceled(true); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) leave(p, null); });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) leave(p, null); });
        // A world that stopped mid-possession gives the creature its own will back.
        bus.addListener((EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && e.getEntity() instanceof Mob m && m.getPersistentData().getBooleanOr(MARK, false)) free(m); });
    }

    /** Whether a demon is inside this body. */
    public static boolean within(LivingEntity body) { return rider(body) != null; }
    /** Inside anyone at all. */
    public static boolean busy(ServerPlayer p) { return HOSTS.containsKey(p); }
    /** The creature this demon wears as a body, or null. */
    static Mob worn(ServerPlayer p) { var h = HOSTS.get(p); return h != null && h.body instanceof Mob m ? m : null; }
    private static ServerPlayer rider(LivingEntity body) { for (var x : HOSTS.entrySet()) if (x.getValue().body == body) return x.getKey(); return null; }

    // ---- getting in --------------------------------------------------------------------------------------------

    static boolean cast(ServerPlayer p) {
        if (busy(p)) { leave(p, "You step out."); return true; }
        if (!Physiology.ghost(p)) return Demon.refuse(p, "{-Dematerialize first.} Only a ghost can slip into a body.");
        var t = eternia.progress.Abilities.aimed(p, REACH);
        if (t == null) return Demon.refuse(p, "**Look at a living being** within 8 blocks.");
        boolean sin = Demon.kind(p).sin();
        if (rider(t) != null) return Demon.refuse(p, "{-Someone is already in there.}");
        if (t instanceof ServerPlayer o) {
            if (sin && o != p && p.canHarmPlayer(o)) {
                if (!Demon.resists(p, o, false)) enter(p, o, true); else Voice.SOUL.say("Something cold tried to get in", "{+You kept it out.}").to(o);
                return true;
            }
            Consent.ask(p, o, "**Let me possess you.** {+You hit harder, run faster and take less damage}, and either of you can end it: I **sneak**, you use **/eterniasoul expel**.", by -> {
                if (Demon.is(by) && Physiology.ghost(by) && !busy(by) && by.distanceToSqr(o) <= 24 * 24) enter(by, o, false);
                else Voice.SOUL.say("Too late", "They are no longer able to.").to(o);
            });
            return true;
        }
        if (!(t instanceof Mob m) || Demon.boss(m) || t.typeHolder().is(DemonArts.UNPOSSESSABLE)) return Demon.refuse(p, "{-That will is far too strong to wear.}");
        boolean pet = m instanceof TamableAnimal a && a.isOwnedBy(p);
        if (m instanceof TamableAnimal a && a.isTame() && !pet) return Demon.refuse(p, "{-It already serves someone else.}");
        if (!pet && Demon.resists(p, m, false)) { m.setTarget(null); return true; }
        enter(p, m, false);
        return true;
    }

    static void enter(ServerPlayer p, LivingEntity body, boolean forced) {
        var l = (ServerLevel) p.level();
        HOSTS.put(p, new Host(body, forced, l.getGameTime() + FORCED));
        l.sendParticles(ParticleTypes.SOUL, body.getX(), body.getY() + 1, body.getZ(), 25, .3, .6, .3, .04);
        l.playSound(null, body.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2f, .6f);
        for (var m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), x -> x.getTarget() == p)) m.setTarget(null);
        if (body instanceof Mob m) {
            if (m.isPassenger()) m.stopRiding();
            m.ejectPassengers();
            m.setTarget(null);
            m.getPersistentData().putBoolean(MARK, true);
            m.setNoAi(true);
            m.noPhysics = true;
            m.setPersistenceRequired();
            p.teleportTo(m.getX(), m.getY(), m.getZ());
            Voice.SOUL.say("It fits like a coat", "You wear the **" + m.getName().getString() + "**. It {+takes the blows} and {+strikes for you}. Cast **Possession** again to leave.").to(p);
        } else if (body instanceof ServerPlayer host) {
            p.startRiding(host, true, false);
            carry(host);
            Voice.SOUL.say(forced ? "Your hands are not yours" : "You are not alone in here", forced ? "{-" + p.getScoreboardName() + " is inside you!} Your limbs do not obey for **10 seconds**." : "**" + p.getScoreboardName() + "** moves in. {+You feel stronger.}").to(host);
        }
        DemonLook.update(p);
    }
    /** The carrier's own client is never told about its passengers otherwise. */
    private static void carry(ServerPlayer host) { host.connection.send(new ClientboundSetPassengersPacket(host)); }

    // ---- being in there ----------------------------------------------------------------------------------------

    static void tick(ServerPlayer p) {
        var h = HOSTS.get(p);
        if (h == null) return;
        var body = h.body;
        if (body.isRemoved() && !body.isDeadOrDying()) { leave(p, "Your body is gone."); return; }   // it left the game; nobody died
        if (!body.isAlive()) {
            leave(p, "{-Your body died under you.}");
            p.hurtServer((ServerLevel) p.level(), p.damageSources().magic(), TORN);
            return;
        }
        if (!p.isAlive() || p.isSpectator() || body.level() != p.level() || !Demon.is(p) || !Physiology.ghost(p)) { leave(p, null); return; }
        if (body instanceof Mob m) { wear(p, m); return; }
        var host = (ServerPlayer) body;
        if (p.getVehicle() != host) { leave(p, "You step out."); return; }
        if (h.forced && p.level().getGameTime() >= h.until) { leave(p, "{-They throw you out.}"); return; }
        if (p.tickCount % 20 != 0) return;
        if (h.forced) {
            for (var x : List.of(MobEffects.SLOWNESS, MobEffects.WEAKNESS)) host.addEffect(new MobEffectInstance(x, 30, 2, false, false), p);
            PlayerPoints.restoreMana(p, Demon.steal(host, 6));
        } else for (var x : List.of(MobEffects.STRENGTH, MobEffects.SPEED, MobEffects.RESISTANCE)) host.addEffect(new MobEffectInstance(x, 50, 0, false, false), p);
    }

    private static void wear(ServerPlayer p, Mob m) {
        m.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
        m.setYHeadRot(p.getYHeadRot());
        m.setYBodyRot(p.getYRot());
        m.setDeltaMovement(Vec3.ZERO);
        m.fallDistance = 0;
        m.setTarget(null);
    }

    /** The demon swings: the body it wears strikes. */
    static void strike(ServerPlayer p, net.minecraft.world.entity.Entity target) {
        var m = worn(p);
        if (m == null || target == m || p.getAttackStrengthScale(.5f) < .9f) return;
        m.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        p.resetAttackStrengthTicker();
        if (m.getAttribute(Attributes.ATTACK_DAMAGE) != null) m.doHurtTarget((ServerLevel) p.level(), target);
        else target.hurtServer((ServerLevel) p.level(), p.damageSources().mobAttack(m), 2);
    }

    // ---- getting out -------------------------------------------------------------------------------------------

    private static void free(Mob m) { m.getPersistentData().remove(MARK); m.setNoAi(false); m.noPhysics = false; }

    static void leave(ServerPlayer p, String why) {
        var h = HOSTS.remove(p);
        if (h == null) return;
        if (h.body instanceof Mob m) free(m);
        else if (h.body instanceof ServerPlayer host) {
            if (p.getVehicle() == host) p.stopRiding();
            carry(host);
        }
        if (why != null) p.sendSystemMessage(Emphasis.CHAT.of(why), true);
        DemonLook.update(p);
    }

    /** Throws out whoever is inside this body, unless they are stronger. Null means nobody was. */
    static Boolean expel(ServerPlayer by, LivingEntity body) {
        var in = rider(body);
        if (in == null || in == by) return null;
        if (Demon.tier(in) > Demon.tier(by) && !Demon.kind(by).virtue()) return false;
        leave(in, "{-You are exorcised!}");
        in.hurtServer((ServerLevel) in.level(), by.damageSources().indirectMagic(by, by), TORN * 2);
        return true;
    }
    /** A willing host has had enough. */
    static int dismiss(ServerPlayer host) {
        var in = rider(host);
        if (in == null) { Voice.SOUL.say("Only you in there", "Nobody is inside you.").to(host); return 0; }
        if (HOSTS.get(in).forced) { Voice.SOUL.say("It laughs", "{-It will not leave!}").to(host); return 0; }
        leave(in, "They asked you to go.");
        return 1;
    }
}
