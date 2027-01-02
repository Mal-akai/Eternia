package eternia.race;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.power.Status;
import eternia.progress.Ability;
import eternia.progress.Abilities;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The seven Virtues and seven Sins, one demon birth in a hundred (GOD/Noxys, 27 Dec 2026). Each has one power of its
 * own on top of what the family shares. A power worked against somebody's will is resisted with a saving throw, and a
 * Chastity barrier stops it outright.
 *
 * PROVISIONAL BALANCE: the powers are GOD/Noxys's, all numbers are first playtest values.
 */
public final class Legends {
    private Legends() {}
    static final double REACH = 16;
    static final int WARD = 200;
    static final double WARD_REACH = 12;
    static final float HEAL = 1.25f, LENT_HEAL = 1.5f;
    /** Sealed creatures' spells do this much. Gluttony eats this share of magic, and a point of it is this much Mana. */
    static final float SEALED = .25f, EATEN = .25f;
    static final int MANA_PER_DAMAGE = 4;
    static final int RAGE_MAX = 10, RAGE_TICKS = 200;
    static final float RAGE = .06f;
    /** Shifts that were forced on somebody. */
    static final List<String> FORCED = List.of("humility", "greed", "sloth");

    private static final Map<ServerPlayer, Long> WARDS = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> SEALS = new WeakHashMap<>(), BARRIERS = new WeakHashMap<>(), CALMED = new WeakHashMap<>();
    private static final Map<ServerPlayer, LivingEntity> LENT = new WeakHashMap<>();
    private record Rage(int stacks, long until) {}
    private static final Map<ServerPlayer, Rage> ANGER = new WeakHashMap<>();

    private static boolean on(Map<? extends LivingEntity, Long> m, LivingEntity e) { Long t = m.get(e); return t != null && t > e.level().getGameTime(); }
    static boolean sealed(LivingEntity e) { return on(SEALS, e); }
    static boolean barred(LivingEntity e) { return on(BARRIERS, e); }
    static DemonKind kind(LivingEntity e) { return e instanceof ServerPlayer p ? Demon.kind(p) : DemonKind.PLAIN; }

    /** Why a sealed player cannot cast this, or null. Bodies still move: Stamina techniques stay open. */
    public static String silenced(ServerPlayer p, Ability a) {
        return sealed(p) && a.fuel() != Ability.Fuel.STAMINA ? "Your magic is sealed for " + (SEALS.get(p) - p.level().getGameTime() + 19) / 20 + " seconds." : null;
    }

    // ---- events ------------------------------------------------------------------------------------------------

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post e) -> { if (e.getServer().getTickCount() % 10 == 0) settle(); });
        bus.addListener(EventPriority.HIGHEST, Legends::dying);
        bus.addListener(Legends::healed);
        bus.addListener(EventPriority.LOW, Legends::struck);
        bus.addListener((LivingChangeTargetEvent e) -> { if (e.getNewAboutToBeSetTarget() != null && on(CALMED, e.getEntity())) e.setCanceled(true); });
        bus.addListener((MobEffectEvent.Applicable e) -> {
            var what = e.getEffectInstance();
            if (what == null) return;
            boolean harm = what.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
            if (harm && barred(e.getEntity()) || what.is(Status.FEAR) && kind(e.getEntity()) == DemonKind.KINDNESS) e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        });
    }

    /** Death Ward: near it nothing passes on, friend or foe. The void and commands still take their due. */
    private static void dying(LivingDeathEvent e) {
        var who = e.getEntity();
        if (WARDS.isEmpty() || !(who.level() instanceof ServerLevel l) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        for (var p : WARDS.keySet()) if (on(WARDS, p) && p.isAlive() | p == who && p.level() == l && p.distanceToSqr(who) <= WARD_REACH * WARD_REACH) {
            e.setCanceled(true);
            who.setHealth(1);
            l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, who.getX(), who.getY() + 1, who.getZ(), 12, .3, .6, .3, .2);
            return;
        }
    }

    private static ServerPlayer casting;
    /** Marks whose power is at work, so that healing it does to others can grow. */
    public static void casting(ServerPlayer p) { casting = p; }
    private static void healed(LivingHealEvent e) {
        if (casting != null && casting != e.getEntity() && Demon.kind(casting).virtue()) e.setAmount(e.getAmount() * (LENT.containsKey(casting) ? LENT_HEAL : HEAL));
        // While a Charity lends, only what they give away is stronger.
        if (e.getEntity() instanceof ServerPlayer p && Demon.kind(p).virtue() && !LENT.containsKey(p)) e.setAmount(e.getAmount() * HEAL);
    }

    private static void struck(LivingIncomingDamageEvent e) {
        var by = e.getSource().getEntity() instanceof LivingEntity x ? x : null;
        boolean magic = Physiology.magical(e.getSource());
        if (by != null && sealed(by) && magic) e.setAmount(e.getAmount() * SEALED);
        if (by instanceof ServerPlayer p && Demon.kind(p) == DemonKind.WRATH) e.setAmount(e.getAmount() * (1 + RAGE * rage(p)));
        if (e.getAmount() <= 0 || !(e.getEntity() instanceof ServerPlayer p)) return;
        if (magic && Demon.kind(p) == DemonKind.GLUTTONY && by != p) {
            float eaten = e.getAmount() * EATEN;
            e.setAmount(e.getAmount() - eaten);
            PlayerPoints.restoreMana(p, Math.max(1, Math.round(eaten * MANA_PER_DAMAGE)));
        }
        if (by != null && by != p && Demon.kind(p) == DemonKind.WRATH) anger(p, 1);
    }

    static int rage(ServerPlayer p) { var r = ANGER.get(p); return r == null || r.until <= p.level().getGameTime() ? 0 : r.stacks; }
    private static void anger(ServerPlayer p, int more) {
        int now = Math.min(RAGE_MAX, rage(p) + more);
        ANGER.put(p, new Rage(now, p.level().getGameTime() + RAGE_TICKS));
        p.sendSystemMessage(Emphasis.CHAT.of("**Rage " + now + "/" + RAGE_MAX + "**  {++" + Math.round(now * RAGE * 100) + "% damage}"), true);
    }

    /** Twice a second for the living Virtue or Sin. */
    static void tick(ServerPlayer p, DemonKind k) {
        if (on(WARDS, p) && p.tickCount % 10 == 0) for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24;
            ((ServerLevel) p.level()).sendParticles(new DustParticleOptions(k.color, 1.4f), p.getX() + Math.cos(a) * WARD_REACH, p.getY() + .3, p.getZ() + Math.sin(a) * WARD_REACH, 1, 0, .1, 0, 0);
        }
        // Patience reads how much life is left in whoever they look at.
        if (k == DemonKind.PATIENCE && p.tickCount % 10 == 0) {
            var t = Abilities.aimed(p, 32);
            if (t != null) p.sendSystemMessage(Emphasis.CHAT.of(t.getName().getString() + "  **" + (int) Math.ceil(t.getHealth()) + " / " + (int) Math.ceil(t.getMaxHealth()) + " life**" + (t.getAbsorptionAmount() > 0 ? "  +" + (int) t.getAbsorptionAmount() : "")), true);
        }
    }

    // ---- casting -----------------------------------------------------------------------------------------------

    /** Null for anything that is not a Virtue's or Sin's own power. */
    static Boolean act(ServerPlayer p, String what) {
        return switch (what) {
            case "ward" -> ward(p);
            case "humility" -> humility(p);
            case "charity" -> charity(p);
            case "chastity" -> chastity(p);
            case "kindness" -> kindness(p);
            case "temperance" -> temperance(p);
            case "patience" -> patience(p);
            case "diligence" -> diligence(p);
            case "pride" -> pride(p);
            case "greed" -> greed(p);
            case "lust" -> lust(p);
            case "envy" -> envy(p);
            case "gluttony" -> gluttony(p);
            case "wrath" -> wrath(p);
            case "sloth" -> sloth(p);
            default -> null;
        };
    }

    private static void say(ServerPlayer p, String s) { Voice.SOUL.line(s).to(p); }
    private static void tell(LivingEntity e, String s) { if (e instanceof ServerPlayer q) say(q, s); }
    /** The kind's own colour, rising around somebody. */
    static void glow(ServerPlayer p, LivingEntity at, SoundEvent sound, float pitch) {
        var l = (ServerLevel) at.level();
        l.sendParticles(new DustParticleOptions(Demon.kind(p).color, 1.3f), at.getX(), at.getY() + at.getBbHeight() / 2, at.getZ(), 30, at.getBbWidth() / 2 + .2, at.getBbHeight() / 2, at.getBbWidth() / 2 + .2, 0);
        l.playSound(null, at.blockPosition(), sound, SoundSource.PLAYERS, .9f, pitch);
    }
    /** Whether a power against this creature's will takes hold. */
    static boolean takes(ServerPlayer p, LivingEntity t) {
        if (barred(t)) { say(p, "{-A barrier protects " + t.getName().getString() + "} from being changed."); return false; }
        return !Demon.resists(p, t, false);
    }
    private static LivingEntity foe(ServerPlayer p) {
        var t = Abilities.target(p, REACH);
        if (t == null) Demon.refuse(p, "**Look at a foe** within 16 blocks.");
        return t;
    }
    private static LivingEntity friend(ServerPlayer p) { var t = Abilities.aimed(p, REACH); return t == null || p.isShiftKeyDown() ? p : t; }
    private static double seconds(ServerPlayer p) { return 10 + 2 * Demon.tier(p); }

    // ---- virtues -----------------------------------------------------------------------------------------------

    private static boolean ward(ServerPlayer p) {
        if (WARDS.remove(p) instanceof Long t && t > p.level().getGameTime()) { say(p, "The ward falls."); return true; }
        WARDS.put(p, p.level().getGameTime() + WARD);
        glow(p, p, SoundEvents.TOTEM_USE, 1.3f);
        say(p, "**DEATH WARD:** for 10 seconds {+nothing within 12 blocks can die}, friend or foe.");
        return true;
    }

    private static boolean humility(ServerPlayer p) {
        var t = foe(p);
        if (t == null) return false;
        if (!takes(p, t)) return true;
        double share = .2 + .1 * Demon.tier(p);
        var loss = Shifts.share(t, share, stat -> t.getAttributeValue(stat) - p.getAttributeValue(stat));
        if (loss.values().stream().allMatch(v -> v <= 0)) return Demon.refuse(p, "{-It is already as humble as you.}");
        Shifts.put("humility", t, 600, Shifts.minus(loss));
        glow(p, t, SoundEvents.AMETHYST_BLOCK_CHIME, .6f);
        say(p, t.getName().getString() + " is **humbled for 30 seconds**: {+up to " + Math.round(share * 100) + "% less health, damage and armor}.");
        tell(t, "{-You are humbled.} Your stats are lowered for 30 seconds.");
        return true;
    }

    private static boolean charity(ServerPlayer p) {
        var had = LENT.get(p);
        if (had != null) { back(p); say(p, "You take your strength back."); return true; }
        var t = Abilities.aimed(p, REACH);
        if (t == null) return Demon.refuse(p, "**Look at who should have it.**");
        if (barred(t)) return Demon.refuse(p, "{-A barrier protects them from being changed.}");
        var gift = Shifts.share(p, .3, s -> 1000);
        gift.put(Attributes.MOVEMENT_SPEED, p.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) * .2);
        Shifts.put("charity", t, Integer.MAX_VALUE / 2, gift);
        Shifts.put("charity_cost", p, Integer.MAX_VALUE / 2, Shifts.minus(gift));
        LENT.put(p, t);
        glow(p, t, SoundEvents.PLAYER_LEVELUP, 1.4f);
        say(p, "You lend **30% of your health, damage and armor** to " + t.getName().getString() + ". {+Your healing of others is now +50%.} Cast again to take it back.");
        tell(t, "{+" + p.getScoreboardName() + " lends you their strength.}");
        return true;
    }
    static boolean lending(ServerPlayer p) { return LENT.containsKey(p); }
    private static void back(ServerPlayer p) {
        var t = LENT.remove(p);
        if (t != null) Shifts.end("charity", t);
        Shifts.end("charity_cost", p);
    }
    static void settle() { Shifts.tick(); loans(); }
    private static void loans() {
        for (var x : Map.copyOf(LENT).entrySet()) if (!x.getValue().isAlive() || x.getValue().isRemoved() || !x.getKey().isAlive() || x.getKey().isRemoved() || Demon.kind(x.getKey()) != DemonKind.CHARITY) {
            back(x.getKey());
            say(x.getKey(), "Your lent strength **comes back to you**.");
        }
    }

    private static boolean chastity(ServerPlayer p) {
        for (var t : new java.util.LinkedHashSet<>(List.of(p, friend(p)))) {
            BARRIERS.put(t, p.level().getGameTime() + 400);
            t.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, Demon.tier(p) >= Demon.CONSTABLE ? 2 : 1), p);
            Shifts.cleanse(t, FORCED);
            glow(p, t, SoundEvents.SHIELD_BLOCK.value(), 1.5f);
            tell(t, "**Barrier for 20 seconds:** {+extra hearts}, and {+nobody can curse, charm or change you}.");
        }
        return true;
    }

    private enum Mood {
        CALM("**Calm:** foes forget to fight"), BRAVE("**Brave:** your side hits harder and fears nothing"), DAZED("**Dazed:** foes lose their senses");
        final String text;
        Mood(String text) { this.text = text; }
    }
    private static final String MOOD = "demonMood";
    private static Mood mood(ServerPlayer p) { return Mood.values()[Math.floorMod(PlayerPoints.journal(p).getIntOr(MOOD, 0), Mood.values().length)]; }
    private static boolean kindness(ServerPlayer p) {
        if (p.isShiftKeyDown()) {
            PlayerPoints.journal(p).putInt(MOOD, mood(p).ordinal() + 1);
            PlayerPoints.save(p);
            return Demon.refuse(p, mood(p).text);
        }
        int ticks = (int) seconds(p) * 20, n = 0;
        var mood = mood(p);
        if (mood == Mood.BRAVE) for (var o : DemonArts.allies(p, 12)) {
            o.removeEffect(Status.FEAR);
            o.addEffect(new MobEffectInstance(MobEffects.STRENGTH, ticks, 0), p);
            o.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 0), p);
            glow(p, o, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2f); n++;
        }
        else for (var t : near(p, 12)) {
            if (kind(t) == DemonKind.KINDNESS || !takes(p, t)) continue;
            if (t instanceof Mob m) m.setTarget(null);
            if (mood == Mood.CALM) { CALMED.put(t, p.level().getGameTime() + ticks); if (t instanceof ServerPlayer) t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1), p); }
            else for (var x : List.of(MobEffects.BLINDNESS, MobEffects.NAUSEA, MobEffects.SLOWNESS)) t.addEffect(new MobEffectInstance(x, ticks / 2, 0), p);
            glow(p, t, SoundEvents.NOTE_BLOCK_CHIME.value(), .8f); n++;
        }
        if (n == 0 && near(p, 12).isEmpty()) return Demon.refuse(p, "Nobody is within 12 blocks. **Sneak** to change the feeling.");
        say(p, mood.text + " (**" + n + "** touched). Sneak and cast to change the feeling.");
        return true;
    }
    /** The nearest eight foes. */
    private static List<LivingEntity> near(ServerPlayer p, double r) {
        return Abilities.foes(p, r).stream().filter(e -> e instanceof Enemy || e instanceof ServerPlayer || e instanceof Mob m && (m.getTarget() == p || m == p.getLastHurtMob()))
            .sorted(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(8).toList();
    }

    private static void seal(LivingEntity t, int ticks) { SEALS.put(t, t.level().getGameTime() + ticks); }
    private static boolean temperance(ServerPlayer p) {
        var t = foe(p);
        if (t == null) return false;
        if (barred(t)) { takes(p, t); return true; }
        boolean weak = !Demon.resists(p, t, false);
        int ticks = weak ? (int) seconds(p) * 20 : 80;
        seal(t, ticks);
        if (weak) for (var x : List.copyOf(t.getActiveEffects())) if (x.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) t.removeEffect(x.getEffect());
        glow(p, t, SoundEvents.BEACON_DEACTIVATE, 1.2f);
        say(p, t.getName().getString() + "'s magic is " + (weak ? "{+sealed" : "{+suppressed") + " for " + ticks / 20 + " seconds}" + (weak ? ", and its blessings are gone." : "."));
        tell(t, "{-Your magic is sealed for " + ticks / 20 + " seconds.}");
        return true;
    }

    private static boolean patience(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        int ticks = (int) seconds(p) * 20;
        p.addEffect(new MobEffectInstance(Status.FORESIGHT, ticks, Demon.tier(p) >= Demon.ADJUDICATOR ? 1 : 0), p);
        var foes = l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(40), x -> x != p && x.isAlive() && x instanceof Enemy);
        for (var x : foes) x.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false), p);
        foes.sort(java.util.Comparator.comparingDouble(x -> x.distanceToSqr(p)));
        long day = l.getOverworldClockTime() % 24000, left = (day < 13000 ? 13000 - day : 24000 - day) / 20;
        glow(p, p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.1f);
        say(p, "**You see it coming.** {+You dodge some blows for " + ticks / 20 + " seconds.}\n**" + foes.size() + "** monsters within 40 blocks"
            + (foes.isEmpty() ? "" : ". Nearest: **" + foes.getFirst().getName().getString() + "**, " + (int) foes.getFirst().distanceTo(p) + " blocks") + "\n"
            + (day < 13000 ? "Night" : "Day") + " in **" + left / 60 + ":" + String.format("%02d", left % 60) + "**");
        return true;
    }

    private static boolean diligence(ServerPlayer p) {
        int amp = Demon.tier(p) >= Demon.CONSTABLE ? 1 : 0;
        var t = friend(p);
        if (barred(t) && t != p) return Demon.refuse(p, "{-A barrier protects them from being changed.}");
        for (Holder<MobEffect> x : List.of(MobEffects.HASTE, MobEffects.SPEED, MobEffects.STRENGTH)) t.addEffect(new MobEffectInstance(x, 900, amp), p);
        t.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, amp), p);
        glow(p, t, SoundEvents.ANVIL_USE, 1.6f);
        say(p, (t == p ? "You get" : t.getName().getString() + " gets") + " to work: {+haste, speed and strength for 45 seconds}.");
        return true;
    }

    // ---- sins --------------------------------------------------------------------------------------------------

    static boolean stronger(LivingEntity t, ServerPlayer p) {
        return t instanceof ServerPlayer o ? Demon.bonus(o) >= Demon.bonus(p) : t.getMaxHealth() > p.getMaxHealth()
            || t.getAttribute(Attributes.ATTACK_DAMAGE) != null && t.getAttributeValue(Attributes.ATTACK_DAMAGE) > p.getAttributeValue(Attributes.ATTACK_DAMAGE) * 2;
    }
    private static boolean pride(ServerPlayer p) {
        int ticks = (int) seconds(p) * 20, big = 0, small = 0;
        for (var t : near(p, 12)) {
            if (barred(t)) { takes(p, t); continue; }
            if (!stronger(t, p)) { t.addEffect(new MobEffectInstance(Status.PARALYSIS, 40, 0), p); small++; continue; }
            // Bosses are not above a Pride. They get a saving throw like everyone else.
            if (Demon.resists(p, t, false, false)) continue;
            seal(t, ticks);
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 1), p);
            t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1), p);
            glow(p, t, SoundEvents.WARDEN_HEARTBEAT, .7f);
            tell(t, "{-You are beneath them.} Your abilities are sealed for " + ticks / 20 + " seconds.");
            big++;
        }
        if (near(p, 12).isEmpty()) return Demon.refuse(p, "No one is here to look down on.");
        glow(p, p, SoundEvents.RAVAGER_ROAR, 1.3f);
        say(p, "**" + big + "** stronger " + (big == 1 ? "foe is" : "foes are") + " {+suppressed for " + ticks / 20 + " seconds}, **" + small + "** weaker froze on the spot.");
        return true;
    }

    private static boolean greed(ServerPlayer p) {
        var t = foe(p);
        if (t == null) return false;
        if (!takes(p, t)) return true;
        double share = .15 + .05 * Demon.tier(p);
        // Never more than the thief could carry: at most half of their own.
        var loot = Shifts.share(t, share, stat -> stat.equals(Attributes.ARMOR) ? 10 : p.getAttributeBaseValue(stat) * (stat.equals(Attributes.ATTACK_DAMAGE) ? 6 : .75));
        Shifts.put("greed", t, 600, Shifts.minus(loot));
        Shifts.put("greed_loot", p, 600, loot);
        int mana = Demon.steal(t, 20 + 10 * Demon.tier(p));
        PlayerPoints.restoreMana(p, mana);
        String blessing = "";
        for (var x : List.copyOf(t.getActiveEffects())) if (x.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) {
            t.removeEffect(x.getEffect());
            p.addEffect(new MobEffectInstance(x.getEffect(), Math.clamp(x.getDuration(), 1, 1200), x.getAmplifier()), p);
            blessing = " and **" + x.getEffect().value().getDisplayName().getString() + "**";
            break;
        }
        glow(p, t, SoundEvents.ITEM_PICKUP, .6f);
        say(p, "**MINE:** " + loot.entrySet().stream().filter(x -> x.getValue() >= .1).map(x -> "{++" + Math.round(x.getValue() * 10) / 10.0 + " " + word(x.getKey()) + "}").reduce((a, b) -> a + ", " + b).orElse("not much")
            + ", {++" + mana + " Mana}" + blessing + " for 30 seconds.");
        tell(t, "{-Your strength was stolen for 30 seconds.}");
        return true;
    }
    private static String word(Holder<Attribute> a) { return a.equals(Attributes.MAX_HEALTH) ? "health" : a.equals(Attributes.ATTACK_DAMAGE) ? "damage" : "armor"; }

    private static boolean lust(ServerPlayer p) {
        var t = foe(p);
        if (t == null) return false;
        if (kind(t) == DemonKind.KINDNESS) return Demon.refuse(p, "{-Their heart cannot be moved.}");
        if (!takes(p, t)) return true;
        int ticks = (int) seconds(p) * 40;
        if (t instanceof Mob m) DemonArts.swear(m, p, ticks);
        else {
            t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks / 2, 3), p);
            t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks / 2, 1), p);
        }
        ((ServerLevel) p.level()).sendParticles(ParticleTypes.HEART, t.getX(), t.getY() + t.getBbHeight() + .3, t.getZ(), 7, .3, .2, .3, 0);
        glow(p, t, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, .8f);
        say(p, t.getName().getString() + (t instanceof Mob ? " **loves you**. {+It fights for you for " + ticks / 20 + " seconds.}" : " **cannot bring themselves to hurt you**."));
        tell(t, "{-You cannot bring yourself to hurt " + p.getScoreboardName() + ".}");
        return true;
    }

    private static boolean envy(ServerPlayer p) {
        var t = Abilities.aimed(p, REACH);
        if (t == null) return Demon.refuse(p, "**Look at whoever has what you want.**");
        if (barred(t)) { takes(p, t); return true; }
        var copy = new HashMap<Holder<Attribute>, Double>();
        for (var stat : Shifts.BODY) if (t.getAttribute(stat) != null)
            copy.put(stat, Math.clamp(t.getAttributeValue(stat) - p.getAttributeValue(stat), 0, (stat.equals(Attributes.MAX_HEALTH) ? 8 : 2) * (1 + Demon.tier(p))));
        // Their size, too: from a chicken's to a ravager's.
        copy.put(Attributes.SCALE, Math.clamp(t.getBbHeight() / 1.8, .4, 1.6) - p.getAttributeValue(Attributes.SCALE));
        Shifts.put("envy", p, 1200, copy);
        var gifts = new java.util.ArrayList<String>();
        if (t.fireImmune()) gift(p, MobEffects.FIRE_RESISTANCE, "fire immunity", gifts);
        if (t.canBreatheUnderwater()) gift(p, MobEffects.WATER_BREATHING, "water breathing", gifts);
        if (Undeath.is(t) || t instanceof Enemy) gift(p, MobEffects.NIGHT_VISION, "night eyes", gifts);
        if (t.getAttribute(Attributes.FLYING_SPEED) != null || t.isNoGravity()) gift(p, MobEffects.SLOW_FALLING, "light feet", gifts);
        if (t.getAttribute(Attributes.MOVEMENT_SPEED) != null && t.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) >= .3) gift(p, MobEffects.SPEED, "speed", gifts);
        for (var x : t.getActiveEffects()) if (x.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) p.addEffect(new MobEffectInstance(x.getEffect(), Math.clamp(x.getDuration(), 1, 1200), x.getAmplifier()), p);
        glow(p, p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1f);
        say(p, "Anything **" + t.getName().getString() + "** can do, you can do: {+its size, health, damage and armor}" + (gifts.isEmpty() ? "" : ", {+" + String.join(", ", gifts) + "}") + " for 60 seconds.");
        return true;
    }
    private static void gift(ServerPlayer p, Holder<MobEffect> what, String name, List<String> said) { p.addEffect(new MobEffectInstance(what, 1200, 0), p); said.add(name); }

    private static boolean gluttony(ServerPlayer p) {
        var t = p.isShiftKeyDown() ? p : foe(p);
        if (t == null) return false;
        if (t != p && !takes(p, t)) return true;
        int effects = 0;
        for (var x : List.copyOf(t.getActiveEffects())) if ((t == p) == (x.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) && t.removeEffect(x.getEffect())) effects++;
        int mana = t == p ? 0 : Demon.steal(t, 40 + 10 * Demon.tier(p));
        int spirit = t == p ? 0 : eternia.life.Souls.of(t).drain(20 * Demon.tier(p));
        if (effects + mana + spirit == 0) return Demon.refuse(p, t == p ? "Nothing on you to eat." : "{-There is no magic on it to eat.}");
        PlayerPoints.restoreMana(p, mana + 15 * effects + spirit / 2);
        p.getFoodData().eat(2 + 2 * effects, .6f);
        if (spirit > 0) Demon.feed(p, spirit / 2);
        glow(p, t, SoundEvents.PLAYER_BURP, .7f);
        say(p, "**BURP.** You ate **" + effects + "** effect" + (effects == 1 ? "" : "s") + ", **" + mana + "** Mana and **" + spirit + "** Tao.");
        return true;
    }

    private static boolean wrath(ServerPlayer p) {
        int n = 0;
        for (var t : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), x -> x.isAlive() && x instanceof Enemy)) { t.setTarget(p); if (t.getTarget() == p) n++; }
        anger(p, 3 + n);
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, RAGE_TICKS, 0), p);
        glow(p, p, SoundEvents.RAVAGER_ROAR, .8f);
        say(p, "**" + n + "** monsters come for you. {+Rage " + rage(p) + "/" + RAGE_MAX + "}: every blow you take makes you {+hit harder}.");
        return true;
    }

    private static boolean sloth(ServerPlayer p) {
        var first = foe(p);
        if (first == null) return false;
        int stop = 40 + 10 * Demon.tier(p), n = 0;
        for (var t : p.level().getEntitiesOfClass(LivingEntity.class, first.getBoundingBox().inflate(4), x -> x == first || near(p, 24).contains(x))) {
            if (barred(t)) { takes(p, t); continue; }
            t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 2), p);
            t.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 200, 1), p);
            if (!Demon.resists(p, t, false)) {
                // Stopped outright: legs, arms and spells.
                t.addEffect(new MobEffectInstance(Status.PARALYSIS, stop, 0), p);
                seal(t, stop);
                if (t instanceof Mob m) { m.setTarget(null); CALMED.put(m, m.level().getGameTime() + stop); }
                tell(t, "{-Five more minutes...}");
                n++;
            }
            glow(p, t, SoundEvents.PHANTOM_AMBIENT, .5f);
        }
        say(p, "**" + n + "** stopped for " + stop / 20 + " seconds. {+Everyone near is slowed for 10.}");
        return true;
    }

    /** Launch test only. */
    static boolean calm(LivingEntity e) { return on(CALMED, e); }
    static void clear() { for (var p : List.copyOf(LENT.keySet())) back(p); WARDS.clear(); SEALS.clear(); BARRIERS.clear(); CALMED.clear(); ANGER.clear(); Shifts.clear(); }
}
