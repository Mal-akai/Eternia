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
 * Skill mastery (GOD/Noxys, 23 Dec 2026; the idea follows Tensura's skill proficiency, the code and numbers are ours).
 * Every skill cast from a key gains mastery with use, for every race. Humans gain it twice as fast, and unlock the
 * skills of their ability package twice as fast too. Ranks make a skill cheaper and quicker to recharge; at full
 * mastery it <b>evolves</b>: damage, healing and effect durations grow by half, and some skills gain something new.
 *
 * <p>Evolutions are data in {@code eternia/registry/skill_evolutions.json}: skill id to {@code name}, {@code desc} and
 * optional extra steps {@code do} (with {@code target}, {@code radius}, {@code range}), in the format of
 * {@link eternia.word.SpecPowers}. A skill without an entry becomes "Greater &lt;name&gt;". The rules are in {@link MasteryRules}.
 */
public final class Mastery {
    private Mastery() {}

    /** What a skill becomes. {@code extra} is null when the evolution only strengthens the skill. */
    record Evolution(String name, String desc, eternia.word.WordPower.Cast extra) {}
    static final Map<String, Evolution> EVOLUTIONS = new LinkedHashMap<>();
    static {
        for (var entry : eternia.word.SpecPowers.readPublic("/eternia/registry/skill_evolutions.json").entrySet()) {
            JsonObject j = entry.getValue().getAsJsonObject();
            EVOLUTIONS.put(entry.getKey(), new Evolution(j.get("name").getAsString(), j.get("desc").getAsString(),
                j.has("do") ? eternia.word.SpecPowers.cast(j, false) : null));
        }
    }

    /** The player whose evolved skill is taking effect right now (server thread only). */
    private static ServerPlayer evolving;

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent e) -> {
            if (evolving == null || e.getEntity() == evolving) return;
            var by = e.getSource().getEntity();   // some skills deal plain magic damage that names no attacker
            if (by == null || by == evolving) e.setAmount(e.getAmount() * MasteryRules.EVOLVED_POWER);
        });
        NeoForge.EVENT_BUS.addListener((LivingHealEvent e) -> { if (evolving != null) e.setAmount(e.getAmount() * MasteryRules.EVOLVED_POWER); });
    }

    public static int of(ServerPlayer p, String skill) { return MasteryRules.get(PlayerPoints.journal(p), skill); }
    public static boolean evolved(ServerPlayer p, String skill) { return MasteryRules.evolved(of(p, skill)); }
    static boolean human(ServerPlayer p) { return eternia.race.Physiology.race(p).equals("human"); }

    /** The skill's name at this mastery. */
    static String name(Ability a, int mastery) {
        if (!MasteryRules.evolved(mastery)) return a.name();
        var e = EVOLUTIONS.get(a.id());
        return e == null ? "Greater " + a.name() : e.name();
    }
    static String name(ServerPlayer p, Ability a) { return name(a, of(p, a.id())); }

    /** What the evolved form adds, for the skills page. */
    static String evolution(Ability a) {
        var e = EVOLUTIONS.get(a.id());
        return (e == null ? "" : e.desc() + " ") + "Damage, healing and effect durations +50%.";
    }

    /** A real fight: a hostile creature in sight, or something hurt the player in the last ten seconds. */
    static boolean fighting(ServerPlayer p) {
        return eternia.power.Vfx.aimed(p, 24) instanceof Enemy
            || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 200;
    }

    /** Casts the skill, in its evolved form if the player has mastered it. */
    static boolean cast(ServerPlayer p, Ability a) {
        if (!evolved(p, a.id())) return a.cast().apply(p);
        var before = new HashMap<LivingEntity, Map<Holder<MobEffect>, MobEffectInstance>>();
        for (var e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32))) before.put(e, effects(e));
        before.put(p, effects(p));   // the search above skips spectators
        boolean hit;
        evolving = p;
        try { hit = a.cast().apply(p); } finally { evolving = null; }
        if (!hit) return false;
        before.forEach((e, old) -> { if (e.isAlive()) prolong(p, e, old); });
        var evolution = EVOLUTIONS.get(a.id());
        if (evolution != null && evolution.extra() != null) evolution.extra().apply(p, false);
        return true;
    }

    private static Map<Holder<MobEffect>, MobEffectInstance> effects(LivingEntity e) {
        var out = new HashMap<Holder<MobEffect>, MobEffectInstance>();
        for (var i : e.getActiveEffects()) out.put(i.getEffect(), new MobEffectInstance(i));
        return out;
    }

    /** Effects the cast just gave last half again as long (never the caster's own drawbacks, nor a countdown to death). */
    private static void prolong(ServerPlayer p, LivingEntity e, Map<Holder<MobEffect>, MobEffectInstance> old) {
        for (var i : new ArrayList<>(e.getActiveEffects())) {
            var was = old.get(i.getEffect());
            if (was != null && was.getAmplifier() == i.getAmplifier() && was.getDuration() == i.getDuration()) continue;
            if (i.isInfiniteDuration() || i.getEffect().value() == Status.DOOMED.get()) continue;
            if (e == p && i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) continue;
            e.addEffect(new MobEffectInstance(i.getEffect(), (int) (i.getDuration() * MasteryRules.EVOLVED_POWER), i.getAmplifier(), i.isAmbient(), i.isVisible()), p);
        }
    }

    /** Called after a successful cast. */
    static void used(ServerPlayer p, Ability a, boolean fight) {
        if (a.id().startsWith("legend_")) return;   // operator playtest moves are not the player's own
        int before = of(p, a.id());
        if (before < MasteryRules.MAX) set(p, a, before + MasteryRules.gain(a.cooldownTicks(), human(p), fight));
    }

    /** Sets a skill's mastery and tells the player about a new rank. */
    static void set(ServerPlayer p, Ability a, int mastery) {
        int before = of(p, a.id());
        MasteryRules.set(PlayerPoints.journal(p), a.id(), mastery);
        PlayerPoints.save(p);
        int now = of(p, a.id()), rank = MasteryRules.rank(now);
        if (rank <= MasteryRules.rank(before)) return;
        if (MasteryRules.evolved(now)) {
            p.sendSystemMessage(Component.literal(a.name() + " has evolved into " + name(a, now) + "! " + evolution(a)).withColor(0xffce71));
            p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8f, 1.1f);
            ((ServerLevel) p.level()).sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.08);
        } else {
            p.sendSystemMessage(Component.literal(a.name() + " mastery: " + MasteryRules.RANKS[rank] + ". It costs " + 5 * rank + "% less and recharges " + 5 * rank + "% faster.").withColor(0x94dbca));
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4f, 1.5f);
        }
    }

    // ---- CI --------------------------------------------------------------------------------------------------

    /** Launch test: gains by race, saving, and evolved power on real creatures. Throws if a rule is broken. */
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
            int other = of(p, pulse.id());
            set(p, pulse, 0);
            j.putString("race", "human"); used(p, pulse, false);
            int human = of(p, pulse.id());
            if (other <= 0 || human != other * MasteryRules.HUMAN) bad.add("human gain " + human + ", other " + other);
            float plain = strike(p, pulse);
            set(p, pulse, MasteryRules.MAX);
            float evolved = strike(p, pulse);
            if (plain <= 0 || Math.abs(evolved / plain - MasteryRules.EVOLVED_POWER) > 0.05) bad.add("damage " + plain + " evolved " + evolved);
            // Rooted Stance gives an 8 second barrier; evolved, 12 seconds.
            var stance = Abilities.ALL.get("iron_skin");
            set(p, stance, MasteryRules.MAX);
            p.removeEffect(Status.PHYSICAL_BARRIER);
            cast(p, stance);
            var barrier = p.getEffect(Status.PHYSICAL_BARRIER);
            int ticks = barrier == null ? 0 : barrier.getDuration();
            p.removeEffect(Status.PHYSICAL_BARRIER);
            if (ticks != 240) bad.add("evolved barrier " + ticks + " ticks");
            int stored = MasteryRules.get(PlayerPoints.savedJournal(p), pulse.id());
            if (stored != MasteryRules.MAX) bad.add("saved " + stored);
            if (!bad.isEmpty()) throw new IllegalStateException("mastery: " + bad);
            return "mastery ok: per use other race " + other + ", human " + human + "; damage " + plain + " evolved " + evolved
                + "; barrier " + ticks + " ticks; saved " + stored + "; " + EVOLUTIONS.size() + " named evolutions";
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
