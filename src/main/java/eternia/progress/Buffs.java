package eternia.progress;

import eternia.artisans.PlayerPoints;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The buffs every ability gives just by being yours (GOD/Noxys, 30 Dec 2026: "abilities should give some passive buffs
 * aswell"). The Word behind the ability chooses them ({@code ability_buffs.json}): one from level 1, a second from level
 * 25, and at level 100 an ability that can't evolve also gains its Word's {@link Passive}, which the others get by
 * evolving. Rarity and level each bring a buff half of the way from its least to its most. They are percentages, added to
 * whatever else raises the same stat. The text never names the Word. PROVISIONAL: every number and which Word has which.
 */
public final class Buffs {
    private Buffs() {}

    /** A buff: its least (a new Rare ability) and most (a Transcendent one at level 100), in percent. */
    public enum Kind {
        HEALTH(10, 40, "+%d%% health"), TOUGH(4, 12, "You take %d%% less damage"),
        STRIKE(6, 25, "Your strikes hit %d%% harder"), SWING(5, 20, "You attack %d%% faster"), CRIT(3, 12, "+%d%% critical chance"),
        ARROW(8, 30, "Your arrows and thrown weapons hit %d%% harder"), THORNS(5, 20, "Whoever strikes you takes %d%% of it back"),
        SKILL(4, 15, "Your skills hit %d%% harder"), READY(4, 15, "Your skills recharge %d%% faster"), THRIFT(5, 20, "Your skills cost %d%% less"),
        SPEED(5, 15, "You move %d%% faster"), JUMP(10, 30, "You jump %d%% harder"), DODGE(2, 8, "+%d%% dodge chance"), KNOCK(15, 60, "Blows push you back %d%% less"),
        STEALTH(15, 50, "Creatures notice you from %d%% less far away"),
        HEAL(15, 50, "All healing on you is %d%% stronger"),
        FIRE(20, 60, "Fire hurts you %d%% less"), COLD(20, 60, "Cold and ice hurt you %d%% less"), MAGIC(6, 20, "Magic and elements hurt you %d%% less"),
        VENOM(20, 60, "Poison and withering hurt you %d%% less"), FALL(25, 80, "Falling hurts you %d%% less"),
        SWIM(20, 80, "You move %d%% more freely in water"), BREATH(50, 300, "Your breath lasts %d%% longer underwater"),
        MINE(10, 40, "You mine %d%% faster"), AIM(5, 20, "+%d%% accuracy, so blows are dodged less");

        final int least, most; private final String text;
        Kind(int least, int most, String text) { this.least = least; this.most = most; this.text = text; }
        /** At this rarity and level, in whole percent, so what the game says is exactly what it does. */
        int at(PowerRarity rarity, int level) {
            return Buffs.at(least, most, rarity, level);
        }
        String text(int percent) { return text.formatted(percent); }
    }
    static int at(int least, int most, PowerRarity rarity, int level) {
            double rank = (rarity.ordinal() - PowerRarity.RARE.ordinal()) / (double) (PowerRarity.TRANSCENDENT.ordinal() - PowerRarity.RARE.ordinal());
            double part = Math.clamp(rank, 0, 1) / 2 + (Math.clamp(level, 1, AbilityLevel.MAX) - 1) / (2.0 * (AbilityLevel.MAX - 1));
            return (int) Math.round(least + (most - least) * part);
    }

    /** The level the second buff opens at. */
    public static final int SECOND = 25;
    record Set(Kind first, Kind second, Passive full, Crafts.Kind craft) {}
    static final Map<String, Set> WORDS = new HashMap<>();
    static {
        var words = eternia.word.SpecPowers.readPublic("/eternia/registry/ability_buffs.json").getAsJsonObject("words");
        for (String w : words.keySet()) {
            var o = words.getAsJsonObject(w);
            WORDS.put(w, new Set(Kind.valueOf(o.get("first").getAsString()), Kind.valueOf(o.get("second").getAsString()), Passive.valueOf(o.get("full").getAsString()), Crafts.Kind.valueOf(o.get("craft").getAsString())));
        }
    }

    /** Launch tests about other things: a randomly rolled ability must not change their numbers. */
    public static boolean quiet;

    static Set set(Packages.Pack pack) { return pack == null ? null : WORDS.get(pack.word()); }
    private static PowerRarity rarity(Packages.Pack pack) {
        var r = PowerRarity.ability(pack.id().split("@")[0]);
        return r == null ? PowerRarity.RARE : r.rarity();
    }
    /** An evolved ability starts again at level 1 but keeps its buffs whole. */
    private static int level(Packages.Pack pack, int level) { return pack.form() > 0 ? AbilityLevel.MAX : level; }

    /** What this ability gives at this level, in percent. The client works it out the same way. */
    static Map<Kind, Integer> of(Packages.Pack pack, int level) {
        var out = new EnumMap<Kind, Integer>(Kind.class);
        var set = set(pack);
        if (set == null) return out;
        int at = level(pack, level);
        out.put(set.first, set.first.at(rarity(pack), at));
        if (at >= SECOND) out.put(set.second, set.second.at(rarity(pack), at));
        return out;
    }
    /** The passive of an evolved ability, or of one that can't evolve and has reached level 100. */
    static Passive passive(Packages.Pack pack, int level) {
        if (pack == null || pack.passive() != null) return pack == null ? null : pack.passive();
        var set = set(pack);
        return set != null && level >= AbilityLevel.MAX && Packages.next(pack) == null ? set.full : null;
    }

    static boolean off(ServerPlayer p) { return quiet || Might.plain || eternia.science.Jammer.nulls(p); }
    static Map<Kind, Integer> of(ServerPlayer p) { return off(p) ? Map.of() : of(Packages.owned(p), Packages.level(p)); }
    /** One buff as a part of 1. */
    static double part(ServerPlayer p, Kind kind) { return of(p).getOrDefault(kind, 0) / 100.0; }
    static int percent(ServerPlayer p, Kind kind) { return of(p).getOrDefault(kind, 0); }

    // ---- words ----

    /** What works right now, one line each. */
    static List<String> now(Packages.Pack pack, int level) {
        var out = new ArrayList<String>();
        of(pack, level).forEach((kind, percent) -> out.add("{+" + kind.text(percent) + ".}"));
        String craft = craft(pack, level);
        if (!craft.isEmpty()) out.add("{+" + craft + ".}");
        var passive = passive(pack, level);
        if (passive != null) out.add("{+" + passive.text + "}");
        return out;
    }
    /** What a higher level will bring, one line each. */
    static List<String> later(Packages.Pack pack, int level) {
        var out = new ArrayList<String>();
        var set = set(pack);
        if (set == null) return out;
        int at = level(pack, level);
        if (at < SECOND) out.add("**Level " + SECOND + ":** " + set.second.text(set.second.at(rarity(pack), SECOND)) + ".");
        if (at < AbilityLevel.MAX) {
            var full = of(pack, AbilityLevel.MAX);
            out.add("**Level 100:** " + String.join(". ", full.entrySet().stream().map(e -> e.getKey().text(e.getValue())).toList()) + ". " + craft(pack, AbilityLevel.MAX) + "."
                + (Packages.next(pack) == null ? " " + set.full.text : ""));
        }
        return out;
    }
    /** What it gives beyond the fight, in words. */
    private static String craft(Packages.Pack pack, int level) { var set = set(pack); return set == null ? "" : set.craft.text(craftAt(pack, level)); }
    static int craftAt(Packages.Pack pack, int level) { var c = set(pack).craft; return at(c.least, c.most, rarity(pack), level(pack, level)); }
    /** For the cards a player chooses from. */
    static String preview(Packages.Pack pack) {
        return set(pack) == null ? "" : "**ALWAYS ON, no key needed**\n" + String.join("\n", now(pack, 1)) + "\n" + String.join("\n", later(pack, 1));
    }

    private static final String TOLD = "buffsTold";
    /** Tells a player once what the ability they now have always gives them. */
    private static void tell(ServerPlayer p) {
        var pack = Packages.owned(p);
        if (quiet || set(pack) == null || eternia.creation.Creation.pending(p)) return;
        var j = PlayerPoints.journal(p);
        if (j.getStringOr(TOLD, "").equals(pack.id())) return;
        j.putString(TOLD, pack.id()); PlayerPoints.save(p);
        say(p, pack.name() + " always gives you:");
    }
    static void say(ServerPlayer p, String head) {
        p.sendSystemMessage(eternia.text.Emphasis.CHAT.of("SYSTEMUS • " + head + "\n" + String.join("\n", now(Packages.owned(p), Packages.level(p)))));
    }

    // ---- effects ----

    /** Buffs on attributes. Safe to call at any time; {@link PlayerPoints#body} does, so that health is whole at login. */
    public static void apply(ServerPlayer p) {
        var b = of(p);
        // Of the body's own health: hearts from a race or from gear are not multiplied. A null field
        // takes the other buffs away, but not health: stepping in and out must not cost hearts.
        mod(p, Attributes.MAX_HEALTH, "health", p.getAttributeBaseValue(Attributes.MAX_HEALTH) * share(quiet || Might.plain ? Map.of() : of(Packages.owned(p), Packages.level(p)), Kind.HEALTH), Operation.ADD_VALUE);
        mod(p, Attributes.ATTACK_DAMAGE, "strike", share(b, Kind.STRIKE), Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.ATTACK_SPEED, "swing", share(b, Kind.SWING), Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.MOVEMENT_SPEED, "speed", share(b, Kind.SPEED), Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.JUMP_STRENGTH, "jump", share(b, Kind.JUMP), Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.KNOCKBACK_RESISTANCE, "knock", share(b, Kind.KNOCK), Operation.ADD_VALUE);
        mod(p, Attributes.BLOCK_BREAK_SPEED, "mine", share(b, Kind.MINE), Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.WATER_MOVEMENT_EFFICIENCY, "swim", share(b, Kind.SWIM), Operation.ADD_VALUE);
        mod(p, Attributes.OXYGEN_BONUS, "breath", share(b, Kind.BREATH), Operation.ADD_VALUE);
        mod(p, eternia.power.Stats.CRIT_CHANCE, "crit", b.getOrDefault(Kind.CRIT, 0), Operation.ADD_VALUE);
        mod(p, eternia.power.Stats.ACCURACY, "aim", b.getOrDefault(Kind.AIM, 0), Operation.ADD_VALUE);
        mod(p, eternia.power.Stats.DODGE, "dodge", b.getOrDefault(Kind.DODGE, 0), Operation.ADD_VALUE);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
    private static double share(Map<Kind, Integer> b, Kind kind) { return b.getOrDefault(kind, 0) / 100.0; }
    static Identifier id(String name) { return Identifier.fromNamespaceAndPath("eternia", "ability_buff/" + name); }
    private static void mod(ServerPlayer p, Holder<Attribute> attribute, String name, double amount, Operation op) {
        var at = p.getAttribute(attribute);
        if (at == null) return;
        var has = at.getModifier(id(name));
        if (amount == 0) { if (has != null) at.removeModifier(id(name)); }
        else if (has == null || has.amount() != amount) at.addOrUpdateTransientModifier(new AttributeModifier(id(name), amount, op));
    }

    /** How much less this hurts, as a part of 1. Two buffs against the same blow are added up. */
    private static double less(ServerPlayer p, DamageSource s) {
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return 0;
        var b = of(p);
        if (b.isEmpty()) return 0;
        double less = share(b, Kind.TOUGH);
        if (s.is(DamageTypeTags.IS_FALL)) less += share(b, Kind.FALL);
        boolean venom = s.is(DamageTypes.WITHER) || s.is(DamageTypes.MAGIC) && s.getEntity() == null;
        if (venom) less += share(b, Kind.VENOM);
        var energy = Builds.energy(s);
        if (energy == Builds.Energy.FIRE) less += share(b, Kind.FIRE);
        if (energy == Builds.Energy.ICE) less += share(b, Kind.COLD);
        if (energy != null && energy != Builds.Energy.FORCE) less += share(b, Kind.MAGIC);
        return Math.min(less, .9);
    }

    private static boolean returning;
    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) { apply(p); tell(p); } });
        bus.addListener((LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) { double less = less(p, e.getSource()); if (less > 0) e.setAmount((float) (e.getAmount() * (1 - less))); }
        });
        bus.addListener((LivingHealEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { double more = part(p, Kind.HEAL); if (more > 0) e.setAmount((float) (e.getAmount() * (1 + more))); } });
        bus.addListener((LivingEvent.LivingVisibilityEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { double less = part(p, Kind.STEALTH); if (less > 0) e.modifyVisibility(1 - less); } });
        bus.addListener((LivingDamageEvent.Post e) -> {
            // Only for blows by hand, and never for what another player's buff gave back.
            if (returning || !(e.getEntity() instanceof ServerPlayer p) || !(e.getSource().getDirectEntity() instanceof LivingEntity by) || by == p || e.getSource().getEntity() != by
                || Builds.energy(e.getSource()) != Builds.Energy.FORCE) return;
            double back = e.getHealthDamage() * part(p, Kind.THORNS);
            if (back <= 0) return;
            returning = true;
            try { Might.exact(() -> by.hurtServer(p.level(), p.damageSources().thorns(p), (float) back)); } finally { returning = false; }
        });
    }
}
