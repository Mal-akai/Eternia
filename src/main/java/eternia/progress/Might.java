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
    /** The strength a free soul adds to every plain strike. */
    public static final Identifier SOUL_STRENGTH = Identifier.fromNamespaceAndPath("eternia", "soul_strength");

    private record Cast(ServerPlayer caster, double rarity, double trained, double soul, boolean mana) {}
    private static Cast now;
    private static int exact;
    /** Launch tests that check a skill's own written numbers. */
    public static boolean plain;

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingHealEvent e) -> { if (now != null && exact == 0) e.setAmount((float) (e.getAmount() * now.soul)); });
    }

    static void begin(ServerPlayer p, Ability a) {
        now = plain ? null : new Cast(p, eternia.mythic.Mythic.is(a.id()) ? Scaling.rarity(PowerRarity.MYTHIC) : mine(p, a.id()) ? rarity(p) : 1,
            a.fuel() == Ability.Fuel.STAMINA ? 1 + Scaling.STRENGTH_SKILL * PlayerPoints.strengthRank(p) : 1, soul(p, a.fuel()), a.fuel() == Ability.Fuel.MANA);
    }
    /** A Word is the pinnacle: as strong as the highest rarity, with the whole soul behind it. */
    public static void word(ServerPlayer p) { now = plain ? null : new Cast(p, Scaling.rarity(PowerRarity.TRANSCENDENT), 1, soul(p), false); }
    public static void end() { now = null; }

    /** The soul's own multiplier: 1 while Systemus seals it. */
    public static double soul(ServerPlayer p) { return PlayerPoints.sealed(p) ? 1 : Scaling.soul(PlayerPoints.taoBase(p)); }
    /** Tao skills already grow with the soul by themselves, so they take the square root. */
    static double soul(ServerPlayer p, Ability.Fuel fuel) { return fuel == Ability.Fuel.TAO ? Math.sqrt(soul(p)) : soul(p); }
    static double rarity(ServerPlayer p) { return rarity(Packages.owned(p)); }
    /** An evolved ability keeps the rarity it was born with. */
    static double rarity(Packages.Pack pack) {
        var r = pack == null ? null : PowerRarity.ability(pack.id().split("@")[0]);
        return r == null ? 1 : Scaling.rarity(r.rarity());
    }
    private static boolean mine(ServerPlayer p, String cast) {
        var pack = Packages.owned(p);
        return pack != null && pack.skills().stream().anyMatch(s -> s.cast().equals(cast));
    }

    // ---- hits ----

    /** Whether this hit belongs to the skill being cast. Some skills deal magic damage that names nobody. */
    private static boolean casting(DamageSource s, LivingEntity target) {
        return now != null && target != now.caster && (s.getEntity() == null || s.getEntity() == now.caster);
    }
    /** What a hit is multiplied by, circuits and metals included. */
    public static double hit(DamageSource s, LivingEntity target, boolean magical) {
        if (exact > 0) return 1;
        boolean cast = casting(s, target);
        var by = cast ? now.caster : s.getEntity() instanceof ServerPlayer p ? p : null;
        if (by == null) return 1;
        double f = magical || cast && now.mana ? PlayerPoints.circuitPower(by) * eternia.forging.Metals.magic(by) : 1;
        return cast ? f * against(now.rarity, target) * now.trained * now.soul : f;
    }
    private static double against(double rarity, LivingEntity target) { return target instanceof Player ? Math.min(Scaling.DUEL, rarity) : rarity; }

    /** Damage that is already what it should be, such as an echo or a share of another hit. */
    public static void exact(Runnable hit) { exact++; try { hit.run(); } finally { exact--; } }
    /** How far this player's ability lifts a written limit. */
    public static double reach(ServerPlayer p) { return plain ? 1 : rarity(p) * soul(p); }
    /** For harm an ability does after its cast, such as a trap or a tide: the cast itself is no longer there to raise it. */
    public static float later(ServerPlayer by, LivingEntity target, float amount) {
        return now != null || exact > 0 || plain || by == null || by == target ? amount : (float) (amount * against(rarity(by), target) * soul(by));
    }

    /** What a shield made by the skill being cast is multiplied by. */
    public static double shield() { return now == null ? 1 : now.soul; }

    /**
     * What the weapon in hand adds to a skill. The soul multiplies the whole skill, so its own strength is left out here
     * and the weapon counts with the square root: a great sword helps, but does not make every other skill pointless.
     */
    public static double blade(ServerPlayer p) {
        var a = p.getAttribute(Attributes.ATTACK_DAMAGE);
        var soul = a.getModifier(SOUL_STRENGTH);
        // The soul's part of the flat strength, so that what multiplies the whole (a split body, a potion) stays right.
        double flat = a.getBaseValue(), part = soul == null ? 0 : soul.amount();
        for (var m : a.getModifiers()) if (m.operation() == net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE) flat += m.amount();
        return Math.max(0, flat <= part ? 0 : a.getValue() * (1 - part / flat)) / Math.sqrt(now == null ? 1 : now.soul);
    }

    /** For the skill page, in percent: Mana, Stamina and Tao skills, then the ability's rarity and the soul alone. */
    static java.util.List<Integer> shown(ServerPlayer p) {
        return java.util.List.of(percent(soul(p) * PlayerPoints.circuitPower(p) * eternia.forging.Metals.magic(p)),
            percent(soul(p) * (1 + Scaling.STRENGTH_SKILL * PlayerPoints.strengthRank(p))), percent(Math.sqrt(soul(p)) * PlayerPoints.circuitPower(p) * eternia.forging.Metals.magic(p)), percent(rarity(p)), percent(soul(p)));
    }
    /** 3, 2.5 or 45: short enough to read at a glance. */
    public static String times(double f) { return f >= 10 ? "" + Math.round(f) : new java.text.DecimalFormat("0.##", java.text.DecimalFormatSymbols.getInstance(java.util.Locale.ROOT)).format(f); }
    /** On the client: how hard a skill hits next to its written numbers, practice included. */
    static double shown(ProgressSync s, Ability a, boolean own, int level) {
        return s.might().get(a.fuel() == Ability.Fuel.STAMINA ? 1 : a.fuel() == Ability.Fuel.MANA ? 0 : 2) / 100.0 * (own ? s.might().get(3) / 100.0 : 1) * (1 + MasteryRules.power(level) / 100);
    }
    private static int percent(double f) { return (int) Math.round(f * 100); }
}
