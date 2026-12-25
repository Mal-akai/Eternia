package eternia.mythic;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What Mythic skills need to know about fights: who hit whom, who was hurt lately, and D&D attack rolls. */
final class Combat {
    private Combat() {}

    /** A creature's last blow: when, the exact spot it landed on, and how hard. */
    record Blow(long at, Vec3 spot, float damage) {}
    private static final Map<LivingEntity, Blow> LAST = new WeakHashMap<>();
    private record Wound(long at, float health) {}
    private static final Map<LivingEntity, ArrayDeque<Wound>> WOUNDS = new WeakHashMap<>();
    /** Creatures that cannot strike until this game time. */
    private static final Map<LivingEntity, Long> STUNNED = new WeakHashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Combat::incoming);
        NeoForge.EVENT_BUS.addListener(Combat::hurt);
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && (Mythic.flagged(p, "unseen") || Malfunctions.gone(p))) e.setCanceled(true);
        });
    }

    static void stun(LivingEntity e, int ticks) { STUNNED.put(e, e.level().getGameTime() + ticks); }
    static boolean stunned(LivingEntity e) { return STUNNED.getOrDefault(e, 0L) > e.level().getGameTime(); }

    static Blow lastBlow(LivingEntity e) {
        var b = LAST.get(e);
        return b != null && e.level().getGameTime() - b.at <= 600 ? b : null;
    }

    /** Health this creature lost in the last six seconds. */
    static float recentWounds(LivingEntity e) {
        var w = WOUNDS.get(e);
        if (w == null) return 0;
        w.removeIf(x -> e.level().getGameTime() - x.at > 120);
        float sum = 0;
        for (var x : w) sum += x.health;
        return sum;
    }
    static void forgetWounds(LivingEntity e) { WOUNDS.remove(e); }

    /** The D&D attack roll Minecraft skips: d20 plus the attacker's bonus against Armour Class. */
    static boolean hits(int d20, float damage, ServerPlayer victim) {
        int bonus = 3 + Math.min(6, (int) (damage / 3)), ac = 10 + victim.getArmorValue() / 4 + Mythic.rank(victim);
        return d20 == 20 || d20 != 1 && d20 + bonus >= ac;
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        var victim = e.getEntity();
        if (victim.level().isClientSide()) return;
        var src = e.getSource();
        var attacker = src.getEntity() instanceof LivingEntity a && a != victim ? a : null;
        if (attacker != null && (stunned(attacker) || Nonsense.misses(attacker))) { e.setCanceled(true); return; }
        if (attacker instanceof ServerPlayer shooter && src.getDirectEntity() instanceof Projectile && Mythic.flagged(shooter, "perspective")) e.setAmount(e.getAmount() / 2);
        if (victim instanceof ServerPlayer p && Malfunctions.gone(p)) { e.setCanceled(true); return; }
        // Hits that Minecraft is about to ignore anyway (just hurt, or unavoidable) never use up a readied skill.
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || victim.damageCooldownTime > 10 || e.getAmount() <= 0) return;
        if (attacker != null && src.getDirectEntity() instanceof Projectile shot && src.is(DamageTypeTags.IS_PROJECTILE) && Distance.redirect(e, victim, attacker, shot)) return;
        if (!(victim instanceof ServerPlayer p)) return;
        if (attacker != null && (Timeline.foresee(e, p, attacker) || Nonsense.reject(e, p, attacker))) return;
        Nonsense.plotArmour(e, p);
    }

    private static void hurt(LivingDamageEvent.Post e) {
        var victim = e.getEntity();
        if (victim.level().isClientSide()) return;
        long now = victim.level().getGameTime();
        if (e.getSource().getEntity() instanceof LivingEntity a && a != victim) LAST.put(a, new Blow(now, victim.position(), e.getOriginalDamage()));
        if ((victim instanceof Player || victim instanceof TamableAnimal) && e.getHealthDamage() > 0) {
            var w = WOUNDS.computeIfAbsent(victim, k -> new ArrayDeque<>());
            w.addLast(new Wound(now, e.getHealthDamage()));
            if (w.size() > 40) w.removeFirst();
        }
        if (victim instanceof ServerPlayer p) Malfunctions.hurt(p, e.getSource());
    }
}
