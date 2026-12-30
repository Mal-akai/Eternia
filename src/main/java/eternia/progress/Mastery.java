package eternia.progress;

import eternia.artisans.PlayerPoints;
import eternia.power.Status;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Skill mastery (GOD/Noxys, 23 and 24 Dec 2026; the idea follows Tensura's skill proficiency, the code and numbers are
 * ours). Every skill cast from a key gains mastery with use, for every race, up to level 100. Humans gain it twice as
 * fast, and unlock the skills of their ability twice as fast too. Each level makes a skill a little stronger and quicker
 * to recharge, and the milestones 1, 10, 25, 50, 75 and 100 bring big buffs.
 *
 * <p>Abilities evolve at level 100; skills almost never do (GOD/Noxys, 24 Dec 2026). A rare skill that does is replaced at
 * level 100 by the next, stronger skill of its chain, which starts again from level 0. Those skills are data in
 * {@code eternia/registry/evolved_skills.json}: normal data skills with {@code from}, the skill they grow out of. No
 * scroll teaches them. The rules are in {@link MasteryRules}.
 */
public final class Mastery {
    private Mastery() {}

    /** Which skill a rare skill evolves into. */
    static final Map<String, String> EVOLVES = new LinkedHashMap<>();
    static { for (var j : Abilities.DATA_SKILLS.values()) if (j.has("from")) EVOLVES.put(j.get("from").getAsString(), j.get("id").getAsString()); }

    /** The skill this one becomes at level 100, or null. */
    static Ability next(String skill) { return Abilities.ALL.get(EVOLVES.getOrDefault(skill, "")); }
    /** The skill this one evolved from, or null. */
    static Ability previous(String skill) {
        var j = Abilities.DATA_SKILLS.get(skill);
        return j != null && j.has("from") ? Abilities.ALL.get(j.get("from").getAsString()) : null;
    }
    /** Removes skills that have evolved: the player has the next one instead. */
    static void dropOutgrown(ServerPlayer p, List<String> skills) {
        var learned = PlayerPoints.skills(p);
        skills.removeIf(k -> EVOLVES.containsKey(k) && learned.contains(EVOLVES.get(k)));
    }

    /** Replaces a fully mastered skill with the next of its chain, on its keys too. Waits until the player can pay for it. */
    private static void evolve(ServerPlayer p, Ability a) {
        var next = next(a.id());
        if (next == null || PlayerPoints.skills(p).contains(next.id())) return;
        if (next.fuel() == Ability.Fuel.MANA && !p.hasInfiniteMaterials() && PlayerPoints.manaMax(p) < next.cost()) {
            p.sendOverlayMessage(Component.literal(a.name() + " is ready to evolve, but " + next.name() + " needs " + next.cost() + " maximum Mana").withColor(0xffd08a6a));
            return;
        }
        PlayerPoints.learn(p, next.id());
        Progress.replaceOnKeys(p, a.id(), next.id());
        p.sendSystemMessage(Component.literal(a.name() + " has evolved into " + next.name() + "! " + next.description()).withColor(0xffce71));
    }

    /** The player whose practised skill is taking effect right now, and how much stronger it is (server thread only). */
    private static ServerPlayer casting;
    private static float boost = 1;
    static float boost() { return boost; }

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (casting == null || e.getEntity() == casting) return;
            var by = e.getSource().getEntity();   // some skills deal plain magic damage that names no attacker
            if (by == null || by == casting) e.setAmount(e.getAmount() * boost);
        });
        NeoForge.EVENT_BUS.addListener((LivingHealEvent e) -> { if (casting != null) e.setAmount(e.getAmount() * boost); });
    }

    /** The skill's mastery level, 0 to 100. */
    public static int level(ServerPlayer p, String skill) { return MasteryRules.level(MasteryRules.get(PlayerPoints.journal(p), skill)); }
    public static boolean mastered(ServerPlayer p, String skill) { return MasteryRules.mastered(level(p, skill)); }
    public static boolean human(ServerPlayer p) { String r = eternia.race.Physiology.race(p); return eternia.race.Birth.humankind(r) || r.equals(eternia.race.DragonBlood.LIZARDFOLK); }

    /** A real fight: a hostile creature in sight, or something hurt the player in the last ten seconds. */
    static boolean fighting(ServerPlayer p) {
        return eternia.power.Vfx.aimed(p, 24) instanceof Enemy
            || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 200;
    }

    /** Casts the skill as strongly as the player has practised it. */
    static boolean cast(ServerPlayer p, Ability a) {
        int level = level(p, a.id());
        if (level == 0 || a.id().startsWith("legend_")) return a.cast().apply(p);
        float power = 1 + MasteryRules.power(level) / 100;
        var before = new HashMap<LivingEntity, Map<Holder<MobEffect>, MobEffectInstance>>();
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32))) before.put(e, effects(e));
        before.put(p, effects(p));   // the search above skips spectators
        boolean hit;
        casting = p; boost = power;
        try { hit = a.cast().apply(p); } finally { casting = null; boost = 1; }
        if (!hit) return false;
        before.forEach((e, old) -> { if (e.isAlive()) prolong(p, e, old, power); });
        return true;
    }

    private static Map<Holder<MobEffect>, MobEffectInstance> effects(LivingEntity e) {
        var out = new HashMap<Holder<MobEffect>, MobEffectInstance>();
        for (var i : e.getActiveEffects()) out.put(i.getEffect(), new MobEffectInstance(i));
        return out;
    }

    /** Effects the cast just gave last longer (never the caster's own drawbacks, nor a countdown to death). */
    private static void prolong(ServerPlayer p, LivingEntity e, Map<Holder<MobEffect>, MobEffectInstance> old, float power) {
        for (var i : new ArrayList<>(e.getActiveEffects())) {
            var was = old.get(i.getEffect());
            if (was != null && was.getAmplifier() == i.getAmplifier() && was.getDuration() == i.getDuration()) continue;
            if (i.isInfiniteDuration() || i.getEffect().value() == Status.DOOMED.get()) continue;
            if (e == p && i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) continue;
            e.addEffect(new MobEffectInstance(i.getEffect(), Math.round(i.getDuration() * power), i.getAmplifier(), i.isAmbient(), i.isVisible()), p);
        }
    }

    /** Called after a successful cast. */
    static void used(ServerPlayer p, Ability a, boolean fight) {
        if (a.id().startsWith("legend_")) return;   // operator playtest moves are not the player's own
        int before = MasteryRules.get(PlayerPoints.journal(p), a.id());
        if (before >= MasteryRules.MAX) evolve(p, a);
        else set(p, a, before + MasteryRules.gain(a.cooldownTicks(), human(p), fight));
    }

    /** Sets a skill's mastery points and tells the player about a new level. */
    static void set(ServerPlayer p, Ability a, int points) {
        int before = level(p, a.id());
        MasteryRules.set(PlayerPoints.journal(p), a.id(), points);
        PlayerPoints.save(p);
        int now = level(p, a.id());
        if (now <= before) return;
        if (!MasteryRules.milestone(before, now)) {
            p.sendOverlayMessage(Component.literal(a.name() + "  •  level " + now).withColor(0xff94dbca));
            return;
        }
        int reached = 0;
        for (int m : MasteryRules.MILESTONES) if (m <= now) reached = m;
        String buff = MasteryRules.buff(reached);
        if (MasteryRules.mastered(now)) {
            p.sendSystemMessage(Component.literal(a.name() + " is mastered (level " + now + "): " + buff + ".").withColor(0xffce71));
            p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1.1f);
            ((ServerLevel) p.level()).sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.08);
            evolve(p, a);
        } else {
            p.sendSystemMessage(Component.literal(a.name() + " reaches level " + now + ": " + buff + ".").withColor(0x94dbca));
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4f, 1.5f);
        }
    }

    // ---- CI --------------------------------------------------------------------------------------------------

    /** Launch test: gains by race, saving, and mastered power on real creatures. Throws if a rule is broken. */
    public static String test(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        String race = j.getStringOr("race", ""), skills = j.getStringOr("skills", "");
        var keys = List.copyOf(p.getData(Progress.SLOTTED));
        var saved = j.getCompoundOrEmpty(MasteryRules.KEY).copy();
        var bad = new ArrayList<String>();
        var pulse = Abilities.ALL.get("tao_pulse");
        boolean creative = p.getAbilities().instabuild;
        // The launch script buys a perk with a small critical chance; a chance critical would upset the checks that compare two blows.
        var crit = p.getAttribute(eternia.power.Stats.CRIT_CHANCE);
        var noCrit = new AttributeModifier(Identifier.fromNamespaceAndPath("eternia", "test_no_crit"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        crit.addTransientModifier(noCrit);
        try {
            j.put(MasteryRules.KEY, new CompoundTag());
            j.putString("race", "dragon"); used(p, pulse, false);
            int other = MasteryRules.get(j, pulse.id());
            set(p, pulse, 0);
            j.putString("race", "human"); used(p, pulse, false);
            int human = MasteryRules.get(j, pulse.id());
            if (other <= 0 || human != other * MasteryRules.HUMAN) bad.add("human gain " + human + ", other " + other);
            set(p, pulse, 0);
            float plain = strike(p, pulse);
            set(p, pulse, MasteryRules.points(50));
            float half = strike(p, pulse);
            set(p, pulse, MasteryRules.MAX);
            float full = strike(p, pulse);
            for (var hit : new float[][]{{50, half}, {100, full}})
                if (plain <= 0 || Math.abs(hit[1] / plain - 1 - MasteryRules.power((int) hit[0]) / 100) > 0.02) bad.add("damage " + plain + ", at level " + hit[0] + " " + hit[1]);
            // Rooted Stance gives an 8 second barrier; at level 100 it lasts 60% longer.
            var stance = Abilities.ALL.get("iron_skin");
            set(p, stance, MasteryRules.MAX);
            p.removeEffect(Status.PHYSICAL_BARRIER);
            cast(p, stance);
            var barrier = p.getEffect(Status.PHYSICAL_BARRIER);
            int ticks = barrier == null ? 0 : barrier.getDuration();
            p.removeEffect(Status.PHYSICAL_BARRIER);
            if (ticks != 256) bad.add("mastered barrier " + ticks + " ticks");
            String chain = chain(p, bad);
            int stored = MasteryRules.get(PlayerPoints.savedJournal(p), pulse.id());
            if (stored != MasteryRules.MAX) bad.add("saved " + stored);
            if (!bad.isEmpty()) throw new IllegalStateException("mastery: " + bad);
            return "mastery ok: per use other race " + other + ", human " + human + "; damage " + plain + ", level 50 " + half + ", level 100 " + full
                + "; barrier " + ticks + " ticks; saved " + stored + "; " + chain;
        } finally {
            crit.removeModifier(noCrit);
            j.putString("skills", skills); p.setData(Progress.SLOTTED, new ArrayList<>(keys)); p.getAbilities().instabuild = creative;
            j.putString("race", race); j.put(MasteryRules.KEY, saved); PlayerPoints.save(p);
        }
    }

    /** Masters each skill of every chain in turn: it must become the next, take over its key and hit harder than before. */
    private static String chain(ServerPlayer p, List<String> bad) {
        // High above the ground and facing straight ahead, so that no block stands between the player and the target.
        var place = p.position();
        float pitch = p.getXRot();
        p.setPos(place.x, p.level().getMaxY() - 16, place.z);
        p.setXRot(0);
        try {
            return playChain(p, bad);
        } finally {
            p.setPos(place.x, place.y, place.z);
            p.setXRot(pitch);
        }
    }

    private static String playChain(ServerPlayer p, List<String> bad) {
        var out = new ArrayList<String>();
        for (String first : EVOLVES.keySet()) {
            if (previous(first) != null) continue;
            var a = Abilities.ALL.get(first);
            PlayerPoints.learn(p, first);
            var slots = Progress.slots(p); slots.set(0, first); Progress.setSlots(p, slots);
            var steps = new ArrayList<String>();
            float last = 0;
            for (; a != null; a = next(a.id())) {
                if (!Progress.owned(p).contains(a.id()) || !Progress.slots(p).get(0).equals(a.id())) bad.add(a.id() + " missing or not on its key");
                var before = previous(a.id());
                if (before != null && Progress.owned(p).contains(before.id())) bad.add(before.id() + " still there");
                set(p, a, 1);
                float now = strike(p, a, "minecraft:iron_golem ^ ^ ^4");
                if (now <= last) bad.add(a.id() + " deals " + now + " after " + last);
                steps.add(a.name() + " " + now);
                p.getAbilities().instabuild = true;   // the test player has little Mana
                set(p, a, MasteryRules.MAX);
                last = strike(p, a, "minecraft:iron_golem ^ ^ ^4");
            }
            out.add(String.join(" > ", steps));
        }
        if (out.isEmpty()) bad.add("no evolving skill loaded");
        return "evolves " + out;
    }

    /** Damage a skill deals to a fresh, still creature. */
    private static float strike(ServerPlayer p, Ability a) { return strike(p, a, "minecraft:husk ~1 ~ ~1"); }
    private static float strike(ServerPlayer p, Ability a, String dummyAt) {
        var server = p.level().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
            "execute at " + p.getScoreboardName() + " run summon " + dummyAt + " {NoAI:1b,NoGravity:1b,Tags:[\"eternia_mastery_dummy\"]}");
        List<LivingEntity> dummies = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), e -> e.entityTags().contains("eternia_mastery_dummy"));
        if (dummies.isEmpty()) return 0;
        var dummy = dummies.get(0);
        float health = dummy.getHealth();
        cast(p, a);
        float dealt = health - dummy.getHealth();
        dummies.forEach(net.minecraft.world.entity.Entity::discard);
        return dealt;
    }
}
