package eternia.mythic;

import static eternia.mythic.Mythic.*;

import eternia.power.Vfx;
import eternia.progress.Abilities;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Zero's Déjà Vu, Authority of Time. */
final class Timeline {
    private Timeline() {}
    static final String ID = "mythic_deja_vu";

    static final Power POWER = new Power(ID, "Déjà Vu", "Time", "Temporal Instability", "Temporal Charge", "Borrowing Tomorrow", 0xf0c674,
        "You have been here before. Bend your own timeline, and hope it doesn't notice.", List.of(
        new Skill("mythic_deja_vu_deja_vu", "Déjà Vu", "Ready for 10 seconds: the next attack on you has disadvantage. It rolls to hit twice and must hit both times. Always on: you notice when a creature starts hunting you.",
            Kind.READY, 1, 1, 1, 20, (p, r) -> true),
        new Skill("mythic_deja_vu_do_that_again", "Do That Again", "Force a creature to repeat its last attack on the exact spot it last struck, even if nobody is there. If it hasn't attacked, it wastes its turn. Wisdom save.",
            Kind.CAST, 2, 2, 1, 60, Timeline::again),
        new Skill("mythic_deja_vu_give_me_a_second", "Give Me a Second", "Speed up your own time for 6 seconds: you run, strike and mine much faster, and enemies next to you lose track of you.",
            Kind.CAST, 1, 1, 1, 40, Timeline::second),
        new Skill("mythic_deja_vu_undo", "Undo", "Reverse something from the last 6 seconds: wounds (yours, or those of the ally you look at), an unenchanted tool that just broke, or an item you just dropped. It cannot reverse death.",
            Kind.CAST, 2, 3, 3, 40, Timeline::undo)), Malfunctions.TIME);

    private record Lost(long at, ItemStack broken, ItemEntity dropped) {}
    private static final Map<UUID, Lost> LOST = new HashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener((ItemTossEvent e) -> {
            if (e.getPlayer() instanceof ServerPlayer p && held(p) == POWER) LOST.put(p.getUUID(), new Lost(now(p), ItemStack.EMPTY, e.getEntity()));
        });
        NeoForge.EVENT_BUS.addListener((PlayerDestroyItemEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && held(p) == POWER && e.getOriginal().isDamageableItem() && !e.getOriginal().isEnchanted())
                LOST.put(p.getUUID(), new Lost(now(p), e.getOriginal().copyWithCount(1), null));
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> LOST.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(Timeline::hunted);
    }

    /** Passive: a flash of the immediate future when a creature turns on you. */
    private static void hunted(LivingChangeTargetEvent e) {
        if (!(e.getNewAboutToBeSetTarget() instanceof ServerPlayer p) || !(e.getEntity() instanceof Mob m) || m.getTarget() == p || held(p) != POWER || flagged(p, "foresight")) return;
        flag(p, "foresight", 200);
        m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
        say(p, "You've seen this before: " + name(m) + " is coming for you.");
        p.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, .7f, .6f);
    }

    /** The readied reaction: disadvantage on an attack. True if it missed. */
    static boolean foresee(LivingIncomingDamageEvent e, ServerPlayer p, LivingEntity attacker) {
        if (!ready(p, "mythic_deja_vu_deja_vu")) return false;
        int a = d(20), b = d(20);
        boolean hit = Combat.hits(Math.min(a, b), e.getAmount(), p);
        react(p, "mythic_deja_vu_deja_vu");
        say(p, "Déjà Vu: " + name(attacker) + " rolls " + a + " and " + b + (hit ? ". It still hits!" : ". It misses!"));
        ticktock(p, p.position().add(0, 1, 0), hit ? .6f : 1.8f);
        if (!hit) e.setCanceled(true);
        return !hit;
    }

    static void ticktock(ServerPlayer p, Vec3 at, float pitch) {
        sound(p, SoundEvents.NOTE_BLOCK_HAT.value(), 1f, pitch);
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 18, .5, .7, .5, .05);
    }

    private static boolean again(ServerPlayer p, int rank) {
        var t = Abilities.target(p, 9 + rank);
        if (t == null) return false;
        ticktock(p, t.getBoundingBox().getCenter(), .8f);
        if (saves(p, t, "Wisdom")) return true;
        var blow = Combat.lastBlow(t);
        Combat.stun(t, 50);
        t.addEffect(new MobEffectInstance(eternia.power.Status.PARALYSIS, 50, 0, false, false), p);
        if (blow == null) { say(p, name(t) + " has nothing to repeat and wastes its turn."); return true; }
        say(p, name(t) + " does that again...");
        t.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, blow.spot().add(0, 1, 0));
        var target = new java.lang.ref.WeakReference<>(t);
        later(p, 15, q -> {
            var again = target.get();
            if (again != null && again.isAlive() && again.level() == q.level()) repeat(q, again, blow);
        });
        return true;
    }

    /** The blow lands where it landed before, on whoever is standing there now. */
    static int repeat(ServerPlayer p, LivingEntity t, Combat.Blow blow) {
        var l = (ServerLevel) t.level();
        t.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        l.sendParticles(ParticleTypes.SWEEP_ATTACK, blow.spot().x, blow.spot().y + 1, blow.spot().z, 1, 0, 0, 0, 0);
        l.playSound(null, blow.spot().x, blow.spot().y, blow.spot().z, SoundEvents.PLAYER_ATTACK_SWEEP, net.minecraft.sounds.SoundSource.PLAYERS, 1f, .7f);
        int struck = 0;
        // The caster made it swing, so the blow counts as the caster's: a stunned creature's own blows never land.
        for (var e : l.getEntitiesOfClass(LivingEntity.class, new AABB(blow.spot(), blow.spot()).inflate(1.2, 2, 1.2), x -> x != t && x.isAlive() && !x.isSpectator())) {
            if (e instanceof Player other && other != p && !p.canHarmPlayer(other)) continue;
            if (e.hurtServer(l, e == p ? l.damageSources().generic() : l.damageSources().playerAttack(p), blow.damage())) struck++;
        }
        return struck;
    }

    private static boolean second(ServerPlayer p, int rank) {
        int ticks = 120;
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks, 2 + rank / 3));
        p.addEffect(new MobEffectInstance(MobEffects.HASTE, ticks, 2 + rank / 3));
        p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, ticks, 1));
        disengage(p, 40);
        ticktock(p, p.position().add(0, 1, 0), 2f);
        return true;
    }

    /** Creatures hunting the player lose track of them for a moment. */
    static void disengage(ServerPlayer p, int ticks) {
        flag(p, "unseen", ticks);
        for (var m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), x -> x.getTarget() == p)) m.setTarget(null);
    }

    private static boolean undo(ServerPlayer p, int rank) {
        LivingEntity who = p;
        if (Abilities.aimed(p, 5 + rank) instanceof LivingEntity ally && (p.isAlliedTo(ally) || ally instanceof TamableAnimal t && t.isOwnedBy(p) || ally instanceof Player) && Combat.recentWounds(ally) > 0) who = ally;
        float wounds = Combat.recentWounds(who);
        if (wounds > 0 && who.isAlive() && who.getHealth() < who.getMaxHealth()) {
            float back = Math.min(wounds, d(8) + 3 + 2 * rank);
            who.setHealth(Math.min(who.getMaxHealth(), who.getHealth() + back));
            Combat.forgetWounds(who);
            say(p, String.format(java.util.Locale.ROOT, "Undone: %.0f damage never happened%s.", back, who == p ? "" : " to " + name(who)));
            ticktock(p, who.position().add(0, 1, 0), 1.4f);
            return true;
        }
        var lost = LOST.get(p.getUUID());
        if (lost == null || now(p) - lost.at > 120) return false;
        ItemStack back;
        if (lost.dropped != null) {
            if (!lost.dropped.isAlive() || lost.dropped.level() != p.level()) return false;
            back = lost.dropped.getItem().copy();
            lost.dropped.discard();
        } else {
            back = lost.broken.copy();
            back.setDamageValue(back.getMaxDamage() - 1);
        }
        LOST.remove(p.getUUID());
        say(p, "Undone: your " + back.getHoverName().getString() + " is back.");
        if (!p.getInventory().add(back)) p.spawnAtLocation((ServerLevel) p.level(), back);
        ticktock(p, p.position().add(0, 1, 0), 1.4f);
        return true;
    }
}
