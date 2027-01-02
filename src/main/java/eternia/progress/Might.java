package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.power.Scaling;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

/**
 * What makes a skill stronger than its written number, apart from practice ({@link Mastery}) and the ability's build
 * ({@link Builds}): the rarity of the ability it belongs to, the body or the circuits behind it, and the soul. The curves
 * are in {@link Scaling}. {@link eternia.power.Power} asks here about every hit. Server thread only.
 */
public final class Might {
    private Might() {}
    /** What a free soul and Melee strength add to every plain strike. */
    public static final Identifier SOUL_STRENGTH = Identifier.fromNamespaceAndPath("eternia", "soul_strength"), STRENGTH = Identifier.fromNamespaceAndPath("eternia", "tao_strength");

    /** Parts of the written number, added up: the ability's rarity, the body or circuits and the ability's own buff behind it, the soul. */
    private record Cast(ServerPlayer caster, double rarity, double trained, double soul, boolean mana) {}
    private static Cast now;
    private static int exact;
    /** Launch tests that check a skill's own written numbers. */
    public static boolean plain;

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingHealEvent e) -> { if (now != null && exact == 0) e.setAmount((float) (e.getAmount() * joined(now.soul))); });
    }

    static void begin(ServerPlayer p, Ability a) { begin(p, a, 0); }
    /** {@code burned} is what something burned with the cast adds to all of it: harm, healing and shields. */
    static void begin(ServerPlayer p, Ability a, double burned) {
        now = plain ? null : new Cast(p, eternia.mythic.Mythic.is(a.id()) ? Scaling.rarity(PowerRarity.MYTHIC) : mine(p, a.id()) ? rarity(p) : 0,
            (a.fuel() == Ability.Fuel.STAMINA ? strength(p) : 0) + Buffs.part(p, Buffs.Kind.SKILL), soul(p, a.fuel()) + burned, a.fuel() == Ability.Fuel.MANA);
    }
    /** A Word is the pinnacle: as strong as the highest rarity, with the whole soul behind it. */
    public static void word(ServerPlayer p) { now = plain ? null : new Cast(p, Scaling.rarity(PowerRarity.TRANSCENDENT), 0, soul(p), false); }
    public static void end() { now = null; }

    /** What the soul adds: nothing while Systemus seals it. */
    public static double soul(ServerPlayer p) { return PlayerPoints.sealed(p) || eternia.science.Jammer.nulls(p) ? 0 : Scaling.soul(PlayerPoints.taoBase(p)); }
    /** Tao skills already grow with the soul by themselves, so they get half. */
    static double soul(ServerPlayer p, Ability.Fuel fuel) { return fuel == Ability.Fuel.TAO ? soul(p) / 2 : soul(p); }
    static double strength(ServerPlayer p) { return eternia.science.Jammer.nulls(p) ? 0 : Scaling.STRENGTH * PlayerPoints.strengthRank(p); }
    /** What circuits and magical metals add to anything magical. */
    static double magika(ServerPlayer p) { return eternia.science.Jammer.nulls(p) ? 0 : PlayerPoints.circuitPower(p) - 1 + eternia.forging.Metals.magic(p) - 1; }
    static double rarity(ServerPlayer p) { return rarity(Packages.owned(p)); }
    /** An evolved ability keeps the rarity it was born with. */
    static double rarity(Packages.Pack pack) {
        var r = pack == null ? null : PowerRarity.ability(pack.id().split("@")[0]);
        return r == null ? 0 : Scaling.rarity(r.rarity());
    }
    /** {@link Mastery} multiplies by the player's practice on its own; this makes the two add up instead. */
    private static double joined(double bonus) { double practice = Mastery.boost(); return (practice + bonus) / practice; }
    private static boolean mine(ServerPlayer p, String cast) {
        var pack = Packages.owned(p);
        return pack != null && pack.skills().stream().anyMatch(s -> s.cast().equals(cast));
    }

    // ---- hits ----

    /** Whether this hit belongs to the skill being cast. Some skills deal magic damage that names nobody. */
    private static boolean casting(DamageSource s, LivingEntity target) {
        return now != null && target != now.caster && (s.getEntity() == null || s.getEntity() == now.caster);
    }
    /** What a hit is multiplied by: 1 and everything that is added to it, practice aside. */
    public static double hit(DamageSource s, LivingEntity target, boolean magical) {
        if (exact > 0) return 1;
        boolean cast = casting(s, target);
        var by = cast ? now.caster : s.getEntity() instanceof ServerPlayer p ? p : null;
        if (by == null) return 1;
        double magika = magical || cast && now.mana ? magika(by) : 0;
        return cast ? joined(now.rarity + now.trained + now.soul + magika) * duel(target) : 1 + magika;
    }
    private static double duel(LivingEntity target) { return target instanceof Player ? Scaling.DUEL : 1; }

    /** Damage that is already what it should be, such as an echo or a share of another hit. */
    public static void exact(Runnable hit) { exact++; try { hit.run(); } finally { exact--; } }
    /** How far this player's ability lifts a written limit. */
    public static double reach(ServerPlayer p) { return plain ? 1 : 1 + rarity(p) + soul(p); }
    /** For harm an ability does after its cast, such as a trap or a tide: the cast itself is no longer there to raise it. */
    public static float later(ServerPlayer by, LivingEntity target, float amount) {
        return now != null || exact > 0 || plain || by == null || by == target ? amount
            : (float) (amount * (1 + rarity(by) + Buffs.part(by, Buffs.Kind.SKILL) + soul(by) + magika(by)) / (1 + magika(by)) * duel(target));   // hit() adds the circuits
    }

    /** What a shield made by the skill being cast is multiplied by. */
    public static double shield() { return now == null ? 1 : joined(now.soul); }

    /**
     * What the weapon in hand adds to a skill, without the percentages of Melee strength and the soul: the skill gets
     * those itself, and they must not count twice. An ability's buff on strikes is for strikes only.
     */
    public static double blade(ServerPlayer p) {
        var a = p.getAttribute(Attributes.ATTACK_DAMAGE);
        double all = 1, ours = 0;
        for (var m : a.getModifiers()) if (m.operation() == net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE) all += m.amount();
        for (var id : new Identifier[]{STRENGTH, SOUL_STRENGTH, Buffs.id("strike")}) { var m = a.getModifier(id); if (m != null) ours += m.amount(); }
        return all <= 0 ? 0 : a.getValue() * (all - ours) / all;
    }

    /** For the skill page, in percent: what circuits, strength, the soul and the ability's rarity add. */
    static java.util.List<Integer> shown(ServerPlayer p) {
        return java.util.List.of(percent(magika(p)), percent(strength(p)), percent(soul(p)), percent(rarity(p)));
    }
    /** On the client: how much harder a skill hits than its written number, and what adds to it. */
    static String shown(ProgressSync s, Ability a, boolean own, int level) {
        int practice = Math.round(MasteryRules.power(level)), rarity = own ? s.might().get(3) : 0, soul = a.fuel() == Ability.Fuel.TAO ? s.might().get(2) / 2 : s.might().get(2),
            trained = switch (a.fuel()) { case MANA -> s.might().get(0); case STAMINA -> s.might().get(1); case TAO -> 0; };
        var pack = Packages.byId(s.pack());
        int buff = pack == null ? 0 : Buffs.of(pack, AbilityLevel.of(s.mastery())).getOrDefault(Buffs.Kind.SKILL, 0), all = practice + rarity + soul + trained + buff;
        if (all <= 0) return "";
        var parts = new java.util.ArrayList<String>();
        if (practice > 0) parts.add("practice " + practice + "%");
        if (rarity > 0) parts.add("rarity " + rarity + "%");
        if (trained > 0) parts.add((a.fuel() == Ability.Fuel.MANA ? "Magika " : "strength ") + trained + "%");
        if (buff > 0) parts.add("always-on buff " + buff + "%");
        if (soul > 0) parts.add("soul " + soul + "%");
        return "{+Your damage: +" + all + "%}\n" + String.join(", ", parts) + ".";
    }
    static int percent(double f) { return (int) Math.round(f * 100); }
}
