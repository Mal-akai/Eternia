package eternia.progress;

import com.google.gson.JsonObject;
import eternia.artisans.PlayerPoints;
import eternia.power.Status;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
 * <p>Abilities evolve at level 100; skills almost never do (GOD/Noxys, 24 Dec 2026). The rare few that can are listed in
 * {@code eternia/registry/skill_evolutions.json}: a new {@code name}, a {@code desc} of what changes, and optional extra
 * steps {@code do} (with {@code target}, {@code radius}, {@code range}), in the format of
 * {@link eternia.word.SpecPowers}. The rules are in {@link MasteryRules}.
 */
public final class Mastery {
    private Mastery() {}

    /** What a rare skill becomes at level 100. {@code extra} is null when the change is built into the skill itself. */
    record Evolution(String name, String desc, eternia.word.WordPower.Cast extra) {}
    static final Map<String, Evolution> EVOLUTIONS = new LinkedHashMap<>();
    static {
        for (var entry : eternia.word.SpecPowers.readPublic("/eternia/registry/skill_evolutions.json").entrySet()) {
            JsonObject j = entry.getValue().getAsJsonObject();
            EVOLUTIONS.put(entry.getKey(), new Evolution(j.get("name").getAsString(), j.get("desc").getAsString(),
                j.has("do") ? eternia.word.SpecPowers.cast(j, false) : null));
        }
    }

    /** The player whose practised skill is taking effect right now, and how much stronger it is (server thread only). */
    private static ServerPlayer casting;
    private static float boost = 1;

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
    public static boolean human(ServerPlayer p) { return eternia.race.Physiology.race(p).equals("human"); }

    /** The skill's name at this level. */
    static String name(Ability a, int level) {
        var m = MasteryRules.mastered(level) ? EVOLUTIONS.get(a.id()) : null;
        return m == null ? a.name() : m.name();
    }
    static String name(ServerPlayer p, Ability a) { return name(a, level(p, a.id())); }

    /** What changes when this skill evolves at level 100; empty for the many that never do. */
    static String gift(Ability a) { var m = EVOLUTIONS.get(a.id()); return m == null ? "" : m.desc(); }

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
        var mastered = MasteryRules.mastered(level) ? EVOLUTIONS.get(a.id()) : null;
        if (mastered != null && mastered.extra() != null) mastered.extra().apply(p, false);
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
        if (before < MasteryRules.MAX) set(p, a, before + MasteryRules.gain(a.cooldownTicks(), human(p), fight));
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
            String gift = gift(a);
            p.sendSystemMessage(Component.literal(a.name() + (gift.isEmpty() ? " is mastered (level " + now + ")" : " has evolved into " + name(a, now)) + ": " + buff + ". " + gift).withColor(0xffce71));
            p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1.1f);
            ((ServerLevel) p.level()).sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.08);
        } else {
            p.sendSystemMessage(Component.literal(a.name() + " reaches level " + now + ": " + buff + ".").withColor(0x94dbca));
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4f, 1.5f);
        }
    }

    // ---- CI --------------------------------------------------------------------------------------------------

    /** Launch test: gains by race, saving, and mastered power on real creatures. Throws if a rule is broken. */
    public static String test(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        String race = j.getStringOr("race", "");
        var saved = j.getCompoundOrEmpty(MasteryRules.KEY).copy();
        var bad = new ArrayList<String>();
        for (var e : EVOLUTIONS.keySet()) if (!Abilities.ALL.containsKey(e)) bad.add("no skill " + e);
        var data = eternia.word.SpecPowers.readPublic("/eternia/registry/skill_evolutions.json");
        for (var e : data.entrySet()) bad.addAll(eternia.word.SpecPowers.problems(e.getValue().getAsJsonObject()));
        var pulse = Abilities.ALL.get("tao_pulse");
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
            int stored = MasteryRules.get(PlayerPoints.savedJournal(p), pulse.id());
            if (stored != MasteryRules.MAX) bad.add("saved " + stored);
            if (!bad.isEmpty()) throw new IllegalStateException("mastery: " + bad);
            return "mastery ok: per use other race " + other + ", human " + human + "; damage " + plain + ", level 50 " + half + ", level 100 " + full
                + "; barrier " + ticks + " ticks; saved " + stored + "; " + EVOLUTIONS.size() + " skills can evolve";
        } finally {
            j.putString("race", race); j.put(MasteryRules.KEY, saved); PlayerPoints.save(p);
        }
    }

    /** Damage a skill deals to a fresh, still husk beside the player. */
    private static float strike(ServerPlayer p, Ability a) {
        var server = p.level().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
            "execute at " + p.getScoreboardName() + " run summon minecraft:husk ~1 ~ ~1 {NoAI:1b,NoGravity:1b,Tags:[\"eternia_mastery_dummy\"]}");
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
