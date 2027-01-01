package eternia.race;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.progress.Abilities;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** What demons do with their authority over souls: exorcise, judge, command. The plain arts are data in race_skills.json. */
final class DemonArts {
    private DemonArts() {}
    /** Creatures a Baron commands, and creatures nobody can wear. */
    static final TagKey<EntityType<?>> LESSER = TagKey.create(Registries.ENTITY_TYPE, Physiology.id("lesser_demons")),
        UNPOSSESSABLE = TagKey.create(Registries.ENTITY_TYPE, Physiology.id("cannot_be_possessed"));
    static final double REACH = 16, COURT = 24;
    static final int OATH = 1200, KNEEL = 60;
    static final float HOLY = 12, SPARED = 10, SENTENCED = 14;

    /** Lesser demons under oath: to whom, and until when. */
    private record Oath(ServerPlayer to, long until) {}
    private static final Map<Mob, Oath> SWORN = new WeakHashMap<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            if (e.getEntity() instanceof Mob m && e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && spares(m, p)) e.setCanceled(true);
        });
    }
    /** Lesser demons never start a fight with a Baron, and keep their oath whatever happens. */
    static boolean spares(Mob m, ServerPlayer p) {
        var o = SWORN.get(m);
        return o != null && o.to == p && o.until > p.level().getGameTime() || m.typeHolder().is(LESSER) && Demon.tier(p) >= Demon.BARON && m.getLastHurtByMob() != p;
    }

    /** Puts any creature under oath, as a Lust's charm does. */
    static void swear(Mob m, ServerPlayer to, int ticks) { SWORN.put(m, new Oath(to, to.level().getGameTime() + ticks)); m.setTarget(null); }

    // ---- entry: "act" in race_skills.json -----------------------------------------------------------------------

    static boolean act(ServerPlayer p, String what) {
        if (!Demon.is(p)) return false;
        return switch (what) {
            case "ghost" -> Physiology.ghostForm(p);
            case "steal" -> snatch(p);
            case "exorcism" -> exorcise(p);
            case "possess" -> Possession.cast(p);
            case "command" -> command(p);
            case "judge" -> judge(p);
            case "deal" -> SoulDeal.cast(p);
            case "threshold" -> SpiritWorld.cross(p);
            case "sight" -> eternia.progress.Senses.mana(p);
            case "souls" -> eternia.progress.Senses.tao(p);
            default -> {
                Boolean done = Legends.act(p, what);
                if (done == null) done = Tricks.act(p, what);
                yield done != null && done;
            }
        };
    }

    static void show(LivingEntity at, SimpleParticleType what, int n, SoundEvent sound, float pitch) {
        var l = (ServerLevel) at.level();
        l.sendParticles(what, at.getX(), at.getY() + at.getBbHeight() / 2, at.getZ(), n, .4, .6, .4, .05);
        l.playSound(null, at.blockPosition(), sound, SoundSource.PLAYERS, .9f, pitch);
    }
    static boolean hurt(ServerPlayer p, LivingEntity t, float amount, Element element) {
        var s = p.damageSources().indirectMagic(p, p);
        Hit.of(s).element(element);
        return t.hurtServer((ServerLevel) p.level(), s, amount);
    }

    private static boolean snatch(ServerPlayer p) {
        var t = Abilities.target(p, REACH);
        if (t == null) return Demon.refuse(p, "**Look at a foe** within 16 blocks.");
        hurt(p, t, 4, Element.DARKNESS);
        int got = Demon.steal(t, 20);
        PlayerPoints.restoreMana(p, got);
        show(t, ParticleTypes.WITCH, 14, SoundEvents.EVOKER_CAST_SPELL, 1.3f);
        p.sendSystemMessage(Emphasis.CHAT.of("Stole **" + got + " Mana**."), true);
        return true;
    }

    // ---- exorcism ----------------------------------------------------------------------------------------------

    /** Frees whoever you look at, or yourself, from every curse weaker than you. Unclean spirits burn. */
    private static boolean exorcise(ServerPlayer p) {
        var aimed = Abilities.aimed(p, REACH);
        LivingEntity t = aimed == null || p.isShiftKeyDown() ? p : aimed;
        boolean virtue = Demon.kind(p).virtue();
        int might = virtue ? Integer.MAX_VALUE : Demon.tier(p) - 1, freed = 0, left = 0;
        for (var x : new ArrayList<>(t.getActiveEffects())) {
            if (x.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) continue;
            if (x.getAmplifier() < might && t.removeEffect(x.getEffect())) freed++; else left++;
        }
        freed += Shifts.cleanse(t, Legends.FORCED);
        Boolean thrown = Possession.expel(p, t);
        boolean unclean = !(t instanceof ServerPlayer) && Undeath.is(t);
        if (unclean) hurt(p, t, virtue ? HOLY * 2 : HOLY, Element.LIGHT);
        if (freed + left == 0 && thrown == null && !unclean) return Demon.refuse(p, (t == p ? "You are" : t.getName().getString() + " is") + " already clean.");
        if (virtue && !unclean) t.heal(6);
        show(t, ParticleTypes.END_ROD, 30, SoundEvents.BEACON_ACTIVATE, 1.7f);
        Voice.SOUL.say(unclean ? "The unclean spirit burns" : "A weight comes off", "Lifted **" + freed + "** curse" + (freed == 1 ? "" : "s") + (left > 0 ? ", {-" + left + " too strong for you}" : "")
            + (thrown == null ? "" : thrown ? ", and {+cast a demon out}" : ", but {-the demon inside is stronger}") + ".").to(p);
        return true;
    }

    // ---- judgement ---------------------------------------------------------------------------------------------

    /** Half dead souls can be sent on. Standing: heaven, which heals your side. Sneaking: hell, which feeds you. */
    private static boolean judge(ServerPlayer p) {
        var t = Abilities.target(p, REACH);
        if (t == null) return Demon.refuse(p, "**Look at a foe** within 16 blocks.");
        if (Demon.boss(t)) return Demon.refuse(p, "{-That soul is above your court.}");
        if (t.getHealth() > t.getMaxHealth() / 2) return Demon.refuse(p, "Weaken it first: it must be **below half health**.");
        boolean hell = p.isShiftKeyDown();
        if (Demon.resists(p, t, Demon.kind(p).sin())) { hurt(p, t, SPARED, hell ? Element.FIRE : Element.LIGHT); return true; }
        show(t, hell ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD, 60, hell ? SoundEvents.WITHER_SHOOT : SoundEvents.BEACON_POWER_SELECT, hell ? .5f : 1.6f);
        if (t instanceof ServerPlayer) hurt(p, t, SENTENCED, hell ? Element.FIRE : Element.LIGHT);
        else {
            t.getPersistentData().putBoolean(JUDGED, true);   // nothing is left behind to rise again
            int soul = eternia.life.Souls.of(t).current();
            t.damageCooldownTime = 0;
            hurt(p, t, t.getMaxHealth() * 10, hell ? Element.FIRE : Element.LIGHT);
            if (t.isAlive()) { p.sendSystemMessage(Emphasis.CHAT.of("{-Something holds this soul here.}"), true); return true; }
            if (hell) Demon.devoured(p, soul);
        }
        if (hell) PlayerPoints.restoreMana(p, 40);
        else for (var o : allies(p, 8)) { o.heal(8); o.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1), p); }
        Voice.SOUL.say(hell ? "Down they go" : "Up they go", "**" + t.getName().getString() + "** goes to **" + (hell ? "hell**. {+You take +40 Mana and double essence}" : "heaven**. {+Your side is healed}") + ".").from("Judgement").to(p);
        return true;
    }
    static final String JUDGED = "eternia_judged";

    static List<LivingEntity> allies(ServerPlayer p, double r) {
        var out = new ArrayList<LivingEntity>();
        out.add(p);
        for (var o : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), x -> x != p && x.isAlive()))
            if (o instanceof ServerPlayer q && !q.isSpectator() && (p.isAlliedTo(q) || !p.canHarmPlayer(q)) || o instanceof net.minecraft.world.entity.TamableAnimal a && a.isOwnedBy(p)) out.add(o);
        return out;
    }

    // ---- command -----------------------------------------------------------------------------------------------

    /** Lesser demons swear themselves to the Baron and hunt what the Baron looks at. Demon players of lower tier kneel. */
    private static boolean command(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        var prey = Abilities.target(p, COURT);
        int sworn = 0;
        for (var m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(COURT), x -> x.isAlive() && x.typeHolder().is(LESSER))) {
            SWORN.put(m, new Oath(p, l.getGameTime() + OATH));
            m.setTarget(prey != null && prey != m && !SWORN.containsKey(prey) ? prey : null);
            show(m, ParticleTypes.SOUL_FIRE_FLAME, 8, SoundEvents.BLAZE_AMBIENT, .7f);
            sworn++;
        }
        int knelt = 0;
        for (var o : l.players()) {
            if (o == p || !Demon.is(o) || Demon.tier(o) >= Demon.tier(p) || o.distanceToSqr(p) > COURT * COURT || !p.canHarmPlayer(o)) continue;
            // Only an Adjudicator has the will to stand.
            if (Demon.tier(o) >= Demon.ADJUDICATOR && Demon.resists(p, o, Demon.kind(p).sin())) { Voice.SOUL.say("You do not kneel", "{+You refuse the command of " + p.getScoreboardName() + ".}").to(o); continue; }
            o.addEffect(new MobEffectInstance(eternia.power.Status.PARALYSIS, KNEEL, 0), p);
            o.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, OATH / 4, 1), p);
            Voice.SOUL.say("Your knees bend", "{-You kneel before " + p.getScoreboardName() + ".}").to(o);
            knelt++;
        }
        if (sworn + knelt == 0) return Demon.refuse(p, "No lesser demon can hear you. **Blazes, ghasts, vexes and magma cubes** answer.");
        Voice.SOUL.say("They know their lord", "**" + sworn + "** lesser demon" + (sworn == 1 ? " serves" : "s serve") + " you for **60 seconds**" + (knelt > 0 ? ", and **" + knelt + "** knelt" : "") + ".").to(p);
        return true;
    }

    /** Sworn demons defend their Baron. */
    static void second(ServerPlayer p) {
        if (SWORN.isEmpty()) return;
        long now = p.level().getGameTime();
        SWORN.entrySet().removeIf(x -> !x.getKey().isAlive() || x.getValue().until <= now && x.getValue().to == p);
        LivingEntity foe = p.getLastHurtByMob() != null && p.getLastHurtByMob().isAlive() ? p.getLastHurtByMob() : p.getLastHurtMob();
        if (foe == null || !foe.isAlive() || foe == p) return;
        for (var x : SWORN.entrySet()) if (x.getValue().to == p && x.getKey().getTarget() == null && x.getKey() != foe && x.getKey().level() == foe.level()) x.getKey().setTarget(foe);
    }
}
