package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Vfx.Theme;
import eternia.race.Undeath;
import eternia.vfx.SpellFx;
import eternia.world.Cataclysm;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import eternia.power.Vfx;

/** Rise and Shine (dawn is a shield) and Supernova (a star goes out, and takes everyone near along). */
final class Glows {
    private Glows() {}
    static final String DAWN = "path_emit_mythic", NOVA = "path_emit_transcendent";
    private static final int GOLD = 0xffe08a, WHITE = 0xfff6da, SUN = 0xffb347;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, DAWN, Theme.LIGHT, Glows::rise, Glows::shield, Glows::nightLight, Glows::sunscreen, Glows::noon);
        put(out, NOVA, Theme.LIGHT, Glows::tooBright, Glows::flare, Glows::solarPanel, Glows::overexposed, Glows::nova);
    }
    /** Light is twice as bad for the undead. */
    private static double sear(LivingEntity e, double n) { return Undeath.is(e) ? n * 2 : n; }

    // ---- Dawn Shield ----

    private static boolean rise(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.RING, GOLD, 9, 16, 0, Vfx.Theme.LIGHT); fx(p, p.position().add(0, 1, 0), SpellFx.FLASH, WHITE, 4, 8, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.4f, 1.5f);
        for (var e : Rule.foes(p, p.position(), 9)) { blow(p, e, sear(e, 10 * power), Element.LIGHT); if (e.isAlive()) blind(e, 3 * power); }
        return true;
    }
    private static boolean shield(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.WARD, GOLD, 2, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, DAWN + "_2", 0, ticks) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (who != by || from == null) return;
                e.setAmount(e.getAmount() * .7f);
                if (from.distanceTo(by) > 16 || !beat(0, 5)) return;
                fx(by, middle(from), SpellFx.FLASH, WHITE, 1.5, 6, 0, Vfx.Theme.LIGHT); effect(from, MobEffects.BLINDNESS, 2, 1); blow(by, from, sear(from, 4 * power), Element.LIGHT);
            }
        });
        return true;
    }
    private static final class NightLight extends Rule { NightLight(ServerPlayer p, int ticks) { super(p, DAWN + "_3", 40, ticks); follows = true; } }
    private static boolean nightLight(ServerPlayer p, double power) {
        int ticks = 5 * 60 * 20;
        effect(p, MobEffects.NIGHT_VISION, ticks / 20.0, 1); fx(p, p.position(), SpellFx.AURA, GOLD, 1.6, 60, 0, Vfx.Theme.LIGHT);
        Rule.start(new NightLight(p, ticks)); return say(p, "For 5 minutes no monster appears within 40 blocks of you");
    }
    /** Monsters don't come out of the dark near a night light. The ones a spawner or a person makes still do. */
    static void spawns(MobSpawnEvent.PositionCheck e) {
        if (Rule.ALL.isEmpty() || !(e.getEntity() instanceof Enemy) || e.getSpawnType() != net.minecraft.world.entity.EntitySpawnReason.NATURAL) return;
        for (var x : Rule.ALL) if (x instanceof NightLight && x.level == e.getLevel().getLevel() && x.at.distanceToSqr(e.getX(), e.getY(), e.getZ()) <= x.r * x.r) { e.setResult(MobSpawnEvent.PositionCheck.Result.FAIL); return; }
    }
    private static final class Shade extends Rule {
        final Set<UUID> who;
        Shade(ServerPlayer p, int ticks, Set<UUID> who) { super(p, DAWN + "_4", 0, ticks); this.who = who; }
    }
    static boolean shaded(LivingEntity e) { for (var x : Rule.ALL) if (x instanceof Shade s && s.who.contains(e.getUUID())) return true; return false; }
    private static boolean sunscreen(ServerPlayer p, double power) {
        var all = Laws.company(p, 12);
        for (var e : all) { e.heal((float) (6 * power)); e.removeEffect(MobEffects.BLINDNESS); e.removeEffect(MobEffects.DARKNESS); fx(p, e.position(), SpellFx.MEND, GOLD, 1.6, 26, 0, Vfx.Theme.LIGHT); }
        Rule.start(new Shade(p, 5 * 60 * 20, all.stream().map(LivingEntity::getUUID).collect(Collectors.toSet()))); return true;
    }
    private static boolean noon(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position().add(0, 7, 0), SpellFx.SPHERE, SUN, 1.6, ticks, 0, Vfx.Theme.LIGHT);
        var rule = Rule.start(new Rule(p, DAWN + "_5", 14, ticks) {
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                for (var e : foes()) { fx(by, e.position(), SpellFx.PILLAR, GOLD, .5, 10, 14, Vfx.Theme.LIGHT); blow(by, e, sear(e, 5 * power), Element.LIGHT); }
                fx(by, at, SpellFx.RING, GOLD, r, 14, 0, Vfx.Theme.LIGHT);
            }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == by && from != null) e.setAmount(e.getAmount() * .8f); }
        });
        return rule != null;
    }

    // ---- Supernova ----

    private static boolean looks(LivingEntity e, Vec3 at) { var d = at.subtract(e.getEyePosition()); return d.lengthSqr() < 1 || e.getLookAngle().dot(d.normalize()) > .6; }
    private static boolean tooBright(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(8, power); fx(p, p.position().add(0, 1, 0), SpellFx.SPHERE, WHITE, 1.4, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, NOVA + "_1", 12, ticks) {
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                for (var e : everyone()) {
                    if (e == by || !looks(e, by.getEyePosition())) continue;
                    if (e instanceof ServerPlayer || foe(by, e)) effect(e, MobEffects.BLINDNESS, 1.5, 1);   // friends should look away too
                    if (foe(by, e)) { blow(by, e, sear(e, 5 * power), Element.LIGHT); if (e instanceof Mob m && !Uniques.boss(e)) Uniques.forget(m); }
                }
            }
        });
        return say(p, "Whoever looks at you goes blind, friends too");
    }
    private static boolean flare(ServerPlayer p, double power) {
        Vec3 from = p.getEyePosition(), way = p.getLookAngle(); var done = new java.util.HashSet<UUID>();
        SpellFx.spawn(p.level(), from.add(way).subtract(0, .3, 0), SpellFx.BEAM, SUN, .8f, 16, way, 26, Vfx.Theme.FIRE); sound(p, from, SoundEvents.FIRECHARGE_USE, 1.4f, .6f); shake(p, from, 16, .7, 8);
        for (double d = 1; d <= 26; d += 1.5) for (var e : Rule.foes(p, from.add(way.scale(d)).subtract(0, 1, 0), 2))
            if (done.add(e.getUUID())) { blow(p, e, sear(e, 16 * power), Element.LIGHT); e.igniteForSeconds(4); }
        return true;
    }
    private static boolean solarPanel(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, GOLD, 10, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, NOVA + "_3", 10, ticks) {
            @Override void tick() {
                if (!beat(0, 20)) return;
                for (var e : friends()) if (e instanceof ServerPlayer o) { boolean sky = level.canSeeSky(o.blockPosition().above()) && level.isBrightOutside() && !level.isRaining(); PlayerPoints.restoreStamina(o, sky ? 6 : 3); }
            }
        });
        return true;
    }
    private static boolean overexposed(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.FIELD, WHITE, 12, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, NOVA + "_4", 12, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (in(who)) e.setAmount(e.getAmount() * 1.35f); } });
        Laws.tell(p.level(), p.position(), 14, "Everyone here takes a third more damage"); return true;
    }
    private static boolean nova(ServerPlayer p, double power) {
        var c = p.position();
        fx(p, c.add(0, 1, 0), SpellFx.SPHERE, SUN, 2.4, 60, 0, Vfx.Theme.FIRE); shake(p, c, 40, 1, 60); sound(p, c, SoundEvents.BEACON_POWER_SELECT, 2, .5f);
        Laws.tell(p.level(), c, 32, "A star is going out. 3 seconds!");
        Rule.start(new Rule(p, NOVA + "_5", 16, 60) {
            { follows = true; }
            @Override void end(boolean over) {
                if (!over) return;
                fx(by, at.add(0, 1, 0), SpellFx.FLASH, 0xffffff, 16, 12, 0, Vfx.Theme.FIRE); fx(by, at, SpellFx.DOME, SUN, 16, 24, 0, Vfx.Theme.FIRE); fx(by, at, SpellFx.RING, WHITE, 18, 20, 0, Vfx.Theme.LIGHT); fx(by, at, SpellFx.PILLAR, WHITE, 5, 30, 60, Vfx.Theme.LIGHT);
                shake(by, at, 64, 3, 30); sound(by, at, SoundEvents.GENERIC_EXPLODE.value(), 4, .5f);
                for (var e : foes()) { double near = 1 - .5 * Math.min(1, e.position().distanceTo(at) / r); blow(by, e, sear(e, 40 * power * near), Element.LIGHT); if (e.isAlive()) { e.igniteForSeconds(5); away(e, at, 1.2, .6); } }
                price(by, by.getHealth() - by.getMaxHealth() / 4);
                if (!level.isBrightOutside()) work(by, Cataclysm.morning(by), "The night is over.");
            }
        });
        return true;
    }
}
