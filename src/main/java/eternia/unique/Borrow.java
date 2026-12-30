package eternia.unique;

import eternia.power.Vfx.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Don't Mind If I Do: what you have, they are missing. Nothing is made and nothing is kept: every loan goes back when
 * its time is up, and what the dead lent is gone with them.
 */
final class Borrow {
    private Borrow() {}
    static final String ID = "path_absorb_mythic";
    static final int MOST = 3;
    private static final double MOST_ATTACK = 12, MOST_ARMOUR = 14, MOST_SPEED = 0.5;
    private static final Identifier MINE = Identifier.fromNamespaceAndPath("eternia", "borrowed");

    private static final class Loan { final LivingEntity from; double attack, armour, speed; long until; Loan(LivingEntity from) { this.from = from; } }
    private static final Map<UUID, List<Loan>> LOANS = new HashMap<>();
    /** Until when the next blow is caught; then the blow in hand, and until when it can be given back. */
    private static final Map<UUID, Long> CATCHING = new HashMap<>();
    private record Blow(float amount, long until) {}
    private static final Map<UUID, Blow> CAUGHT = new HashMap<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.PSYCHIC, Borrow::strength));
        out.put(ID + "_2", new Uniques.Skill(Theme.PSYCHIC, Borrow::armour));
        out.put(ID + "_3", new Uniques.Skill(Theme.PSYCHIC, (p, power) -> { CATCHING.put(p.getUUID(), Uniques.now(p.level()) + Uniques.ticks(6, power)); return true; }));
        out.put(ID + "_4", new Uniques.Skill(Theme.PSYCHIC, (p, power) -> bite(p)));
        out.put(ID + "_5", new Uniques.Skill(Theme.PSYCHIC, Borrow::everything));
    }

    private static double share(LivingEntity t) { return Uniques.boss(t) ? 0.5 : 1; }
    private static double value(LivingEntity t, Holder<Attribute> what) { return t.getAttribute(what) == null ? 0 : t.getAttributeValue(what); }
    /** The loan from this creature, a new one if there is a hand free, or null. */
    private static Loan loan(ServerPlayer p, LivingEntity t, int most) {
        var all = LOANS.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        for (var x : all) if (x.from == t) return x;
        if (all.size() >= most) return null;
        var x = new Loan(t); all.add(x); return x;
    }

    private static boolean strength(ServerPlayer p, double power) {
        var t = Laws.foe(p, 16);
        if (t == null) return Uniques.refuse(p, "Look at someone who has something you want");
        if (value(t, Attributes.ATTACK_DAMAGE) < 1) return Uniques.refuse(p, Laws.name(t) + " has no strength worth taking");
        var x = loan(p, t, MOST);
        if (x == null) return Uniques.refuse(p, "Your hands are full. Something has to go back first");
        if (x.attack == 0) x.attack = value(t, Attributes.ATTACK_DAMAGE) * 0.5 * share(t);
        x.until = Uniques.now(p.level()) + Uniques.ticks(20, power);
        weigh(p, x); Laws.angers(p, t); Laws.puff(t, ParticleTypes.ENCHANT, 20);
        Uniques.say(p, Laws.name(t) + " hits half as hard. You have the rest");
        return true;
    }
    private static boolean armour(ServerPlayer p, double power) {
        var t = Laws.foe(p, 16);
        if (t == null) return Uniques.refuse(p, "Look at someone who has something you want");
        var good = Uniques.boss(t) ? List.<MobEffectInstance>of() : t.getActiveEffects().stream().filter(i -> i.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL).map(MobEffectInstance::new).toList();
        if (value(t, Attributes.ARMOR) < 1 && good.isEmpty()) return Uniques.refuse(p, Laws.name(t) + " has no armour and no blessings to take");
        var x = loan(p, t, MOST);
        if (x == null) return Uniques.refuse(p, "Your hands are full. Something has to go back first");
        int ticks = Uniques.ticks(20, power);
        if (x.armour == 0) x.armour = value(t, Attributes.ARMOR) * share(t);
        x.until = Uniques.now(p.level()) + ticks;
        for (var i : good) { t.removeEffect(i.getEffect()); p.addEffect(new MobEffectInstance(i.getEffect(), i.isInfiniteDuration() ? ticks : Math.min(i.getDuration(), 1200), i.getAmplifier())); }
        weigh(p, x); Laws.angers(p, t); Laws.puff(t, ParticleTypes.ENCHANT, 20);
        return true;
    }
    /** Life moves; it is not healing, so it is never more than was taken. */
    private static boolean bite(ServerPlayer p) {
        var t = Laws.foe(p, 8);
        if (t == null) return Uniques.refuse(p, "Nobody close enough to share with you");
        float took = Laws.hurt(p, t, (float) (12 * share(t)));
        if (p.isAlive()) p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + took));   // their thorns may have killed the thief, and the dead must stay at 0 to get up again
        Laws.puff(t, ParticleTypes.HEART, 5);
        return true;
    }
    private static boolean everything(ServerPlayer p, double power) {
        var foes = Laws.foes(p, 10).stream().sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(6).toList();
        if (foes.isEmpty()) return Uniques.refuse(p, "Nobody here has anything");
        giveBack(p);
        long until = Uniques.now(p.level()) + Uniques.ticks(15, power);
        for (var t : foes) {
            Laws.hurt(p, t, 6);
            if (!t.isAlive()) continue;
            var x = loan(p, t, 6);
            x.attack = value(t, Attributes.ATTACK_DAMAGE) * 0.3 * share(t); x.armour = value(t, Attributes.ARMOR) * 0.3 * share(t); x.speed = 0.3 * share(t); x.until = until;
            weigh(p, x); Laws.puff(t, ParticleTypes.ENCHANT, 12);
        }
        return true;
    }

    private static void set(LivingEntity e, Holder<Attribute> what, Identifier id, double by, Operation how) {
        var a = e.getAttribute(what);
        if (a == null) return;
        // The loan is what the strength is really worth, so the percentages of whoever carries it must not raise it again.
        double all = 1;
        if (how == Operation.ADD_VALUE) for (var m : a.getModifiers()) if (m.operation() == Operation.ADD_MULTIPLIED_BASE) all += m.amount();
        if (all > 0) by /= all;
        if (Math.abs(by) < 1e-4) a.removeModifier(id); else a.addOrUpdateTransientModifier(new AttributeModifier(id, by, how));
    }
    private static Identifier owed(ServerPlayer p) { return Identifier.fromNamespaceAndPath("eternia", "lent_" + p.getUUID()); }
    /** Takes a loan off its owner and adds everything borrowed up for the borrower. */
    private static void weigh(ServerPlayer p, Loan x) {
        if (x != null) {
            set(x.from, Attributes.ATTACK_DAMAGE, owed(p), -x.attack, Operation.ADD_VALUE);
            set(x.from, Attributes.ARMOR, owed(p), -x.armour, Operation.ADD_VALUE);
            set(x.from, Attributes.MOVEMENT_SPEED, owed(p), -x.speed, Operation.ADD_MULTIPLIED_TOTAL);
        }
        double attack = 0, armour = 0, speed = 0;
        for (var l : LOANS.getOrDefault(p.getUUID(), List.of())) { attack += l.attack; armour += l.armour; speed += l.speed * 0.4; }
        set(p, Attributes.ATTACK_DAMAGE, MINE, Math.min(MOST_ATTACK, attack), Operation.ADD_VALUE);
        set(p, Attributes.ARMOR, MINE, Math.min(MOST_ARMOUR, armour), Operation.ADD_VALUE);
        set(p, Attributes.MOVEMENT_SPEED, MINE, Math.min(MOST_SPEED, speed), Operation.ADD_MULTIPLIED_BASE);
    }
    private static void giveBack(ServerPlayer p) {
        var all = LOANS.remove(p.getUUID());
        if (all == null) return;
        for (var x : all) { x.attack = x.armour = x.speed = 0; weigh(p, x); }
    }
    static int loans(ServerPlayer p) { return LOANS.getOrDefault(p.getUUID(), List.of()).size(); }

    static void tick(ServerPlayer p) {
        var all = LOANS.get(p.getUUID());
        if (all == null) return;
        long now = Uniques.now(p.level());
        for (var x : List.copyOf(all)) if (now >= x.until || Laws.gone(x.from, p)) { all.remove(x); x.attack = x.armour = x.speed = 0; weigh(p, x); }
        if (all.isEmpty()) LOANS.remove(p.getUUID());
    }

    static void incoming(LivingIncomingDamageEvent e) {
        if (e.getAmount() <= 0 || e.getEntity().damageCooldownTime > 10) return;
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().getEntity() != p && CATCHING.containsKey(p.getUUID()) && e.getSource().getEntity() != null) {
            long now = Uniques.now(p.level());
            if (CATCHING.remove(p.getUUID()) > now) {
                CAUGHT.put(p.getUUID(), new Blow(Math.min(24, e.getAmount()), now + 200));
                e.setCanceled(true);
                Laws.puff(p, ParticleTypes.CRIT, 12);
                Uniques.say(p, "Finders keepers. Your next hit gives it away");
                return;
            }
        }
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() != p) {
            var b = CAUGHT.remove(p.getUUID());
            if (b != null && b.until > Uniques.now(p.level())) e.setAmount(e.getAmount() + b.amount);
        }
    }
    static void leave(ServerPlayer p) { giveBack(p); CATCHING.remove(p.getUUID()); CAUGHT.remove(p.getUUID()); }
    static void forgetAll() { LOANS.clear(); CATCHING.clear(); CAUGHT.clear(); }
}
