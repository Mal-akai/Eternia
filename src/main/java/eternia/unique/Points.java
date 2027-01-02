package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Status;
import eternia.power.Vfx.Theme;
import eternia.progress.Crafts;
import eternia.progress.Might;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import eternia.power.Vfx;

/** One Mind and Single Point (one thing at a time), Silent Advance (nobody rushes you) and Wind of Relief (fresh air). */
final class Points {
    private Points() {}
    static final String MIND = "path_focus_mythic", POINT = "path_focus_transcendent", STROLL = "path_still_mythic", WIND = "path_disperse_mythic";
    private static final int GOLD = 0xffd45a, RAY = 0xfff0a0, ICE = 0xbfe6ff, AIR = 0xd6f5ee;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, MIND, Theme.LIGHT, Points::prize, Points::groupChat, Points::deepBreath, Points::inTheZone, Points::oneMind);
        put(out, POINT, Theme.LIGHT, Points::pew, Points::tunnelVision, Points::magnifier, Points::pointBlank, Points::singlePoint);
        put(out, STROLL, Theme.ICE, Points::dontBlink, Points::statue, Points::slowMotion, Points::unhurried, Points::advance);
        put(out, WIND, Theme.WIND, Points::blowItOff, Points::freshAir, Points::catchABreeze, Points::spreadThin, Points::relief);
    }

    // ---- One Mind ----

    private static boolean prize(ServerPlayer p, double power) {
        var t = pick(p, 32);
        if (t == null) return nobody(p);
        int ticks = Uniques.ticks(15, power); effect(t, MobEffects.GLOWING, ticks / 20.0, 1); fx(p, middle(t), SpellFx.MARK, GOLD, 1.2, 60, 0, Vfx.Theme.LIGHT); blow(p, t, 6 * power, Element.LIGHT);
        Rule.start(new Rule(p, MIND + "_1", 0, ticks) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from == by && who != by) e.setAmount(e.getAmount() * (who == t ? 1.3f : .75f)); }
            @Override void tick() { if (!t.isAlive()) done = true; }
        });
        return say(p, "All eyes on " + Laws.name(t));
    }
    private static boolean groupChat(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.RESONATE, GOLD, 4, 30, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1.6f, 1.2f);
        Rule.start(new Rule(p, MIND + "_2", 24, Uniques.ticks(20, power)) {
            private LivingEntity it;
            { follows = true; }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from == by && who != by && it != who) { it = who; effect(who, MobEffects.GLOWING, 4, 1); }
                else if (who == it && from != null && from != by && in(from) && Laws.friend(by, from)) e.setAmount(e.getAmount() * 1.3f);
                else if (who == it && from == by && !friends().stream().allMatch(f -> f == by)) e.setAmount(e.getAmount() * 1.15f);
            }
        });
        return say(p, "Friends hit whatever you hit a third harder");
    }
    private static boolean deepBreath(ServerPlayer p, double power) {
        Rule.start(new Rule(p, MIND + "_3", 0, Uniques.ticks(20, power)) {
            private long since = now(); private int told;
            private int full() { return (int) Math.min(5, (now() - since) / 20); }
            @Override void tick() { int n = full(); if (n > told) { say(by, "Breathing in: +" + n * 20 + "%"); fx(by, by.position(), SpellFx.AURA, GOLD, .8 + n * .2, 20, 0, Vfx.Theme.LIGHT); } told = n; }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from == by && who != by && !done) { int n = full(); done = true; e.setAmount(e.getAmount() * (1 + .2f * n)); if (n > 2) { fx(by, middle(who), SpellFx.STRIKE, GOLD, 1 + n * .3, 14, 0, Vfx.Theme.LIGHT); sound(by, who.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.4f, .6f); } }
            }
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (who == by && from != null) { since = now(); told = 0; say(by, "That knocked the breath out of you"); } }
        });
        return say(p, "Breathe in. The longer, the harder your next blow");
    }
    private static boolean inTheZone(ServerPlayer p, double power) {
        Crafts.heat(p, 5); effect(p, MobEffects.HASTE, 120, 2); strip(p, false);
        fx(p, p.position(), SpellFx.AURA, GOLD, 1.4, 60, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1, 1.8f); return say(p, "In the zone: dig fast, and forge your next piece 5 ranks better");
    }
    private static boolean oneMind(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(15, power); fx(p, p.position(), SpellFx.FIELD, GOLD, 16, ticks, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.6f, 1.4f); strike(p, p.position(), 16, 10 * power, Element.LIGHT);
        Rule.start(new Rule(p, MIND + "_5", 16, ticks) {
            { follows = true; }
            private LivingEntity last; private int streak;
            /** Everyone counts one blow after another on the same foe; the streak is the group's, not one person's. */
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from == null || from != by && !Laws.friend(by, from) || !in(from) || !foe(by, who)) return;
                if (who == last) { if (beat(0, 5)) streak = Math.min(6, streak + 1); } else { last = who; streak = 0; }
                e.setAmount(e.getAmount() * (1.1f + .08f * streak));
            }
            @Override boolean refuses(MobEffectEvent.Applicable e) { var w = e.getEffectInstance().getEffect(); return (w.is(MobEffects.BLINDNESS) || w.is(MobEffects.NAUSEA) || w.is(MobEffects.DARKNESS)) && in(e.getEntity()) && !foe(by, e.getEntity()); }
        });
        return say(p, "One mind: stay on one foe");
    }

    // ---- Single Point ----

    private static void ray(ServerPlayer p, double far, double thick, int life) {
        var from = p.getEyePosition(); var way = p.getLookAngle();
        SpellFx.spawn(p.level(), from.add(way).subtract(0, .3, 0), SpellFx.BEAM, RAY, (float) thick, life, way, (float) far, Vfx.Theme.LIGHT);
    }
    private static boolean pew(ServerPlayer p, double power) {
        var t = pick(p, 40); ray(p, t == null ? 40 : t.distanceTo(p), .25, 8); sound(p, p.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4f, 2);
        if (t != null) blow(p, t, 15 * power, Element.LIGHT);
        return true;
    }
    private static boolean tunnelVision(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, RAY, 14, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, POINT + "_2", 14, ticks) {
            private final Map<UUID, LivingEntity> only = new HashMap<>();
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from == null || !in(who)) return;
                var it = only.get(from.getUUID()); if (it == null || !it.isAlive() || it.level() != level) { only.put(from.getUUID(), who); return; }
                if (it != who) { if (Uniques.boss(from)) e.setAmount(e.getAmount() / 2); else e.setCanceled(true); }
            }
        });
        Laws.tell(p.level(), p.position(), 16, "Tunnel vision: you can only hurt the first one you hit"); return true;
    }
    private static boolean magnifier(ServerPlayer p, double power) {
        var c = spot(p, 28); var l = p.level(); boolean sun = l.canSeeSky(BlockPos.containing(c).above()) && l.isBrightOutside() && !l.isRaining();
        fx(p, c.add(0, 6, 0), SpellFx.ZONE, ICE, 2.5, 90, 0, Vfx.Theme.LIGHT); fx(p, c, SpellFx.PILLAR, sun ? 0xffffff : RAY, sun ? 1.6 : .8, 90, 6, Vfx.Theme.LIGHT); sound(p, c, SoundEvents.FIRE_AMBIENT, 2, 1.4f);
        repeat(p, 5, 10, 8, () -> { l.sendParticles(ParticleTypes.FLAME, c.x, c.y + .3, c.z, 14, .8, .2, .8, .02); strike(p, c, 3.5, (sun ? 6 : 3) * power, Element.FIRE, e -> e.igniteForSeconds(4)); });
        return say(p, sun ? "The sun does the work: double" : "No sun here, so it burns half as hot");
    }
    private static boolean pointBlank(ServerPlayer p, double power) {
        var t = pick(p, 18);
        if (t == null) return nobody(p);
        double d = Math.max(0, t.distanceTo(p) - 2.5), n = 30 - 22 * Math.min(1, d / 14); ray(p, t.distanceTo(p), .3 + n / 40, 10);
        fx(p, middle(t), SpellFx.FLASH, RAY, n / 12, 8, 0, Vfx.Theme.LIGHT); sound(p, t.position(), SoundEvents.FIREWORK_ROCKET_BLAST, 1.6f, .7f); blow(p, t, n * power, Element.LIGHT); if (t.isAlive() && n > 24) away(t, p.position(), 1, .3); return true;
    }
    private static boolean singlePoint(ServerPlayer p, double power) {
        fx(p, p.getEyePosition().add(p.getLookAngle().scale(1.2)).subtract(0, .3, 0), SpellFx.SPHERE, RAY, .5, 60, 0, Vfx.Theme.LIGHT); fx(p, p.position(), SpellFx.VORTEX, GOLD, 6, 60, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 2, .6f); say(p, "Hold still for 3 seconds. Every blow on you costs it a fifth");
        Rule.start(new Rule(p, POINT + "_5", 0, 60) {
            private double left = 1;
            { slow(by, 60, 3); }
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (who == by && from != null) { left = Math.max(.2, left - .2); say(by, "The point slips: " + Math.round(left * 100) + "%"); } }
            @Override void end(boolean over) {
                if (!over) return;
                Vec3 from = by.getEyePosition(), way = by.getLookAngle(); var hit = new HashSet<UUID>();
                ray(by, 48, 1.4 * left + .3, 24); shake(by, by.position(), 40, 2.4 * left, 16); sound(by, by.position(), SoundEvents.WARDEN_SONIC_BOOM, 2.4f, 1.3f);
                for (double d = 1; d <= 48; d += 1.5) for (var e : Rule.foes(by, from.add(way.scale(d)).subtract(0, 1, 0), 2.2)) if (hit.add(e.getUUID())) { blow(by, e, 46 * left * power * (hit.size() == 1 ? 1 : .5), Element.LIGHT); fx(by, middle(e), SpellFx.FLASH, 0xffffff, 3, 8, 0, Vfx.Theme.LIGHT); }
            }
        });
        return true;
    }

    // ---- Silent Advance ----

    private static boolean dontBlink(ServerPlayer p, double power) {
        var t = pick(p, 20);
        if (t == null) return nobody(p);
        var back = Vec3.directionFromRotation(0, t.getYRot()); var from = p.position(); boolean went = false;
        for (double d : new double[]{1.6, 1.2, 2.2}) {
            var to = t.position().subtract(back.scale(d + t.getBbWidth() / 2));
            if (Rule.foes(p, to, .1).isEmpty() && p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(to)) && !p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(to.subtract(0, 1.2, 0)))) {
                fx(p, from, SpellFx.FADE, ICE, 2, 24, 0, Vfx.Theme.SPACE); p.teleportTo(p.level(), to.x, to.y, to.z, Set.of(), t.getYRot(), 10, true); went = true; break;
            }
        }
        if (!went) return Uniques.refuse(p, "No room behind them");
        sound(p, t.position(), SoundEvents.STONE_PLACE, 1.4f, .6f); blow(p, t, 11 * power, Element.ICE); if (t.isAlive()) { if (Uniques.boss(t)) slow(t, 40, 2); else Laws.hold(t, 40); } return true;
    }
    static boolean still(ServerPlayer p) { return p.getKnownMovement().horizontalDistanceSqr() < .0009; }
    private static boolean statue(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.FROST, ICE, 1.6, 40, 0, Vfx.Theme.EARTH);
        Rule.start(new Rule(p, STROLL + "_2", 0, Uniques.ticks(12, power)) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == by && still(by)) { e.setAmount(e.getAmount() * .3f); sound(by, by.position(), SoundEvents.STONE_HIT, 1, .8f); } }
            @Override void target(LivingChangeTargetEvent e) { if (e.getNewAboutToBeSetTarget() == by && still(by) && !Uniques.boss(e.getEntity()) && e.getEntity().distanceTo(by) > 3) e.setCanceled(true); }
        });
        return say(p, "Don't move, and hardly anything hurts");
    }
    private static boolean slowMotion(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.FIELD, ICE, 12, ticks, 0, Vfx.Theme.SPACE); sound(p, p.position(), SoundEvents.BEACON_DEACTIVATE, 1.4f, .5f);
        Rule.start(new Rule(p, STROLL + "_3", 12, ticks) {
            private final Map<UUID, Long> struck = new HashMap<>(); private final Set<UUID> slowed = new HashSet<>();
            { follows = true; }
            @Override void tick() {
                for (var e : foes()) { double n = Uniques.boss(e) ? -.25 : -.5; Rule.part(e, Attributes.MOVEMENT_SPEED, "slowmo", n, 8); Rule.part(e, Attributes.ATTACK_SPEED, "slowmo", n, 8); }
                for (var s : Laws.shots(level, at, r)) if (s.getOwner() != by && slowed.add(s.getUUID())) { s.setDeltaMovement(s.getDeltaMovement().scale(.4)); s.needsSync = true; }
            }
            /** A creature swings by its own clock, not by an attribute: every other blow of its comes too late. */
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (who != by || !(from instanceof Mob) || !in(from) || Uniques.boss(from)) return;
                if (now() - struck.getOrDefault(from.getUUID(), -100L) < 40) e.setCanceled(true); else struck.put(from.getUUID(), now());
            }
        });
        return true;
    }
    private static boolean unhurried(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(20, power); Rule.lend(p, Attributes.KNOCKBACK_RESISTANCE, "calm", 1, AttributeModifier.Operation.ADD_VALUE, ticks); Rule.lend(p, Attributes.STEP_HEIGHT, "calm", .6, AttributeModifier.Operation.ADD_VALUE, ticks);
        Laws.unhold(p); fx(p, p.position(), SpellFx.AURA, ICE, 1.4, 60, 0, Vfx.Theme.SPACE);
        Rule.start(new Rule(p, STROLL + "_4", 0, ticks) {
            @Override boolean refuses(MobEffectEvent.Applicable e) { var w = e.getEffectInstance().getEffect(); return e.getEntity() == by && (w.is(MobEffects.SLOWNESS) || w.is(Status.PARALYSIS) || w.is(Status.WEIGHED) || w.is(Status.BURDENED) || w.is(MobEffects.LEVITATION)); }
            @Override void end(boolean over) { Rule.back(by, "calm"); }
        });
        return say(p, "Nothing holds, slows or pushes you");
    }
    private static boolean advance(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, ICE, 14, ticks, 0, Vfx.Theme.SPACE); sound(p, p.position(), SoundEvents.WARDEN_HEARTBEAT, 2, .5f);
        Rule.start(new Rule(p, STROLL + "_5", 14, ticks) {
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 10)) return;
                boolean calm = !by.isSprinting();
                if (beat(1, 20)) for (var e : foes()) blow(by, e, (calm ? 6 : 3) * power, Element.ICE);
                if (calm) for (var e : foes()) { chill(e, 30); if (Uniques.boss(e)) slow(e, 20, 1); else Laws.hold(e, 14); }
            }
        });
        return say(p, "Walk, don't run. Nobody moves while you do");
    }

    // ---- Wind of Relief ----

    private static boolean blowItOff(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.RING, AIR, 10, 14, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.6f, .9f);
        for (var s : Laws.shots(p.level(), p.position(), 10)) if (s.getOwner() != p) Laws.drop(s);
        strike(p, p.position(), 10, 9 * power, Element.WIND, e -> away(e, p.position(), 1.5, .5));
        for (var e : Laws.company(p, 10)) e.clearFire();
        return true;
    }
    private static boolean freshAir(ServerPlayer p, double power) {
        int n = 0; fx(p, p.position(), SpellFx.MEND, AIR, 12, 30, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BREEZE_INHALE, 1.4f, 1.5f);
        for (var e : Laws.company(p, 12)) {
            n += strip(e, false); e.heal((float) (6 * power)); e.setAirSupply(e.getMaxAirSupply());
            if (e instanceof ServerPlayer o && eternia.world.Exposure.level(o) > 0) { eternia.world.Exposure.set(o, eternia.world.Exposure.level(o) - 1); n++; }
        }
        for (var c : p.level().getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, new net.minecraft.world.phys.AABB(p.position(), p.position()).inflate(12))) { c.discard(); n++; }
        return say(p, n == 0 ? "Ah, fresh air" : s(n, "bad thing", "bad things") + " blown away");
    }
    private static boolean catchABreeze(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); var up = Laws.company(p, 8);
        for (var e : up) { effect(e, MobEffects.SLOW_FALLING, ticks / 20.0, 1); e.setDeltaMovement(e.getDeltaMovement().x, 1.25, e.getDeltaMovement().z); Weight.moved(e); e.fallDistance = 0; }
        fx(p, p.position(), SpellFx.VORTEX, AIR, 6, 30, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BREEZE_JUMP, 1.6f, .8f);
        Rule.start(new Rule(p, WIND + "_3", 0, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (up.contains(who) && !who.onGround()) e.setAmount(e.getAmount() * .7f); } });
        return true;
    }
    private static boolean spreadThin(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.WARD, AIR, 1.8, 60, 0, Vfx.Theme.WIND);
        Rule.start(new Rule(p, WIND + "_4", 0, Uniques.ticks(12, power)) {
            @Override void soak(LivingDamageEvent.Pre e, LivingEntity who, LivingEntity from) {
                if (who != by || from == null) return;
                var near = foes(by, by.position(), 9).stream().limit(4).toList(); if (near.isEmpty()) return;
                float part = e.getNewDamage() * .4f; e.setNewDamage(e.getNewDamage() - part);
                Laws.later(by, 1, () -> { for (var o : near) if (!Laws.gone(o, by)) { o.damageCooldownTime = 0; Might.exact(() -> o.hurtServer(level, by.damageSources().indirectMagic(by, by), part / near.size())); Laws.puff(o, ParticleTypes.GUST, 1); } });
            }
        });
        return say(p, "Blows on you are spread over everyone near");
    }
    private static boolean relief(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.VORTEX, AIR, 12, ticks, 0, Vfx.Theme.WIND); fx(p, p.position(), SpellFx.FIELD, AIR, 12, ticks, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BREEZE_CHARGE, 2, .6f);
        for (var e : Laws.company(p, 12)) strip(e, false);
        Rule.start(new Rule(p, WIND + "_5", 12, ticks) {
            { follows = true; }
            @Override void tick() {
                for (var s : Laws.shots(level, at, r)) if (s.getOwner() instanceof LivingEntity o && foe(by, o)) Laws.drop(s);
                if (!beat(0, 20)) return;
                for (var e : foes()) { blow(by, e, 5 * power, Element.WIND); if (e.isAlive()) away(e, at, .8, .25); }
                for (var e : Laws.company(by, r)) e.heal(1.5f);
            }
            @Override boolean refuses(MobEffectEvent.Applicable e) { return in(e.getEntity()) && !foe(by, e.getEntity()) && e.getEffectInstance().getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL; }
        });
        return true;
    }
}
