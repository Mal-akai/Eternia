package eternia.unique;

import eternia.death.Zones;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Something a skill keeps true for a while, for its holder or for everyone in a ring: the last 36 Mythic and
 * Transcendent abilities are written as these. A rule ends when its time is up, when its holder dies, leaves, changes
 * dimension or loses the ability, and it never reaches into a safe place. Casting the same skill again starts it anew.
 * What it lends to a body ({@link #lend}) goes back by itself.
 */
abstract class Rule {
    static final List<Rule> ALL = new ArrayList<>();

    final ServerPlayer by; final ServerLevel level; final String id; final double r; final long from, until;
    /** The middle. A rule that {@link #follows} moves with its holder. */
    Vec3 at; boolean follows;
    /** Set by a rule that ends itself early. */
    boolean done;
    private final long[] beats = new long[4];

    /** {@code id} is the skill's own id: one ability can keep up to five rules at once, but never one of them twice. */
    Rule(ServerPlayer by, String id, double r, int ticks) {
        this.by = by; this.id = id; this.r = r; level = by.level(); at = by.position(); from = now(); until = from + ticks;
        java.util.Arrays.fill(beats, from);
    }

    void tick() {}
    /** {@code over}: its time ran out, as against its holder leaving or casting it again. */
    void end(boolean over) {}
    void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {}
    /** The same blow once armour and resistances have had their say. */
    void soak(LivingDamageEvent.Pre e, LivingEntity who, LivingEntity from) {}
    void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) {}
    void heal(LivingHealEvent e) {}
    boolean refuses(MobEffectEvent.Applicable e) { return false; }
    void target(LivingChangeTargetEvent e) {}
    /** Why this player can't use skills now, or null. */
    String mutes(ServerPlayer p) { return null; }
    void dies(LivingDeathEvent e) {}
    void drops(LivingDropsEvent e) {}

    final long now() { return Uniques.now(level); }
    final long age() { return now() - from; }
    /** True once in every so many ticks, and once for each when the launch test skips time. */
    final boolean beat(int which, int every) { if (now() < beats[which] + every) return false; beats[which] += every; return true; }
    final boolean in(LivingEntity e) { return e.level() == level && e.isAlive() && e.position().distanceToSqr(at) <= r * r && !quiet(e); }
    final List<LivingEntity> everyone() { return Laws.around(level, at, r).stream().filter(e -> !quiet(e)).toList(); }
    final List<LivingEntity> foes() { return foes(by, at, r); }
    final List<LivingEntity> friends() { return everyone().stream().filter(e -> e instanceof ServerPlayer && !foe(by, e) || Laws.friend(by, e)).toList(); }

    static <T extends Rule> T start(T rule) {
        stop(x -> x.by == rule.by && x.id.equals(rule.id), false);
        ALL.add(rule); return rule;
    }
    static void stopSkill(ServerPlayer p, String id) { stop(x -> x.by == p && x.id.equals(id), false); }
    static boolean holds(ServerPlayer p, String id) { for (var x : ALL) if (x.by == p && x.id.equals(id)) return true; return false; }
    @SuppressWarnings("unchecked") static <T extends Rule> T of(ServerPlayer p, Class<T> kind) { for (var x : ALL) if (x.by == p && kind.isInstance(x)) return (T) x; return null; }
    private static void stop(java.util.function.Predicate<Rule> which, boolean over) {
        for (var x : List.copyOf(ALL)) if (which.test(x)) { ALL.remove(x); x.end(over); }
    }

    static boolean quiet(LivingEntity e) { return !(e.level() instanceof ServerLevel l) || Zones.at(l, e.position()) == Zones.Zone.SAFE; }
    /** Someone these skills may strike without being aimed at: never a friend, a player you are not fighting, a cow or a villager minding their own business. */
    static boolean foe(ServerPlayer p, LivingEntity e) {
        if (Laws.friend(p, e)) return false;
        if (e instanceof ServerPlayer o) return Laws.rivals(p, o);   // someone you travel with, unless you two are fighting
        if (e instanceof Enemy || !(e instanceof Mob m)) return true;
        return m.getTarget() != null || m.getLastHurtByMob() == p || !(m instanceof AgeableMob || m instanceof AmbientCreature || m instanceof WaterAnimal);
    }
    static List<LivingEntity> foes(ServerPlayer p, Vec3 at, double r) { return Laws.around(p.level(), at, r).stream().filter(e -> foe(p, e) && !quiet(e)).toList(); }

    // ---- what a rule lends to a body ----

    private record Lent(LivingEntity who, Holder<Attribute> what, Identifier id, long until) {}
    private static final Map<String, Lent> LENT = new HashMap<>();
    static void lend(LivingEntity e, Holder<Attribute> what, String name, double amount, AttributeModifier.Operation how, int ticks) {
        var a = e.getAttribute(what);
        if (a == null) return;
        var id = Identifier.fromNamespaceAndPath("eternia", "rule_" + name);
        a.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
        LENT.put(e.getUUID() + name + what.getRegisteredName(), new Lent(e, what, id, Uniques.now(e.level()) + ticks));
    }
    static void part(LivingEntity e, Holder<Attribute> what, String name, double part, int ticks) { lend(e, what, name, part, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, ticks); }
    static double lent(LivingEntity e, Holder<Attribute> what, String name) {
        var a = e.getAttribute(what); var m = a == null ? null : a.getModifier(Identifier.fromNamespaceAndPath("eternia", "rule_" + name));
        return m == null ? 0 : m.amount();
    }
    static void back(LivingEntity e, String name) { giveBack(x -> x.who == e && x.id.getPath().equals("rule_" + name)); }
    private static void giveBack(java.util.function.Predicate<Lent> which) {
        for (Iterator<Lent> i = LENT.values().iterator(); i.hasNext(); ) {
            var x = i.next();
            if (!which.test(x)) continue;
            i.remove();
            var a = x.who.getAttribute(x.what); if (a != null) a.removeModifier(x.id);
            if (x.who.getHealth() > x.who.getMaxHealth()) x.who.setHealth(x.who.getMaxHealth());
        }
    }

    // ---- called by Laws ----

    static void tickAll() {
        for (var x : List.copyOf(ALL)) {
            if (!ALL.contains(x)) continue;
            boolean over = x.now() >= x.until || x.done;
            if (over || !x.by.isAlive() || x.by.isRemoved() || x.by.level() != x.level || !Uniques.holds(x.by, x.id.substring(0, x.id.lastIndexOf('_')))) { ALL.remove(x); x.end(over); continue; }
            if (x.follows) x.at = x.by.position();
            x.tick();
        }
        if (!LENT.isEmpty()) giveBack(x -> x.who.isRemoved() || Uniques.now(x.who.level()) >= x.until);
    }
    private static LivingEntity from(net.minecraft.world.damagesource.DamageSource s, LivingEntity who) { return s.getEntity() instanceof LivingEntity b && b != who ? b : null; }
    static void incomingAll(LivingIncomingDamageEvent e) {
        if (ALL.isEmpty() || e.getAmount() <= 0 || quiet(e.getEntity())) return;
        for (var x : List.copyOf(ALL)) if (x.level == e.getEntity().level() && !e.isCanceled()) x.incoming(e, e.getEntity(), from(e.getSource(), e.getEntity()));
    }
    static void soakAll(LivingDamageEvent.Pre e) {
        if (ALL.isEmpty() || e.getNewDamage() <= 0 || quiet(e.getEntity())) return;
        for (var x : List.copyOf(ALL)) if (x.level == e.getEntity().level()) x.soak(e, e.getEntity(), from(e.getSource(), e.getEntity()));
    }
    static void dealtAll(LivingDamageEvent.Post e) {
        if (ALL.isEmpty() || e.getInflictedDamage() <= 0 || quiet(e.getEntity())) return;
        for (var x : List.copyOf(ALL)) if (x.level == e.getEntity().level()) x.dealt(e, e.getEntity(), from(e.getSource(), e.getEntity()));
    }
    static void healAll(LivingHealEvent e) { for (var x : List.copyOf(ALL)) if (x.level == e.getEntity().level() && !e.isCanceled()) x.heal(e); }
    static boolean refusesAll(MobEffectEvent.Applicable e) { for (var x : List.copyOf(ALL)) if (x.level == e.getEntity().level() && x.refuses(e)) return true; return false; }
    static void targetAll(LivingChangeTargetEvent e) { for (var x : List.copyOf(ALL)) if (x.level == e.getEntity().level() && !e.isCanceled()) x.target(e); }
    static String mutesAll(ServerPlayer p) { if (!ALL.isEmpty() && !quiet(p)) for (var x : ALL) if (x.level == p.level()) { String why = x.mutes(p); if (why != null) return why; } return null; }
    static void diesAll(LivingDeathEvent e) { for (var x : List.copyOf(ALL)) if (x.level == e.getEntity().level() && !e.isCanceled()) x.dies(e); }
    static void dropsAll(LivingDropsEvent e) { for (var x : List.copyOf(ALL)) if (x.level == e.getEntity().level() && !e.isCanceled()) x.drops(e); }
    static void leave(ServerPlayer p) { stop(x -> x.by == p, false); giveBack(x -> x.who == p); }
    static void forgetAll() { stop(x -> true, false); giveBack(x -> true); }
}
