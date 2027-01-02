package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Vfx.Theme;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import eternia.power.Vfx;

/** Inviolable Threshold and Hallowed Ground (a line and what is holy), Unbroken Legion and Eternal Bastion (walls), Wandering Haven and Mountain Sanctuary (a roof). */
final class Havens {
    private Havens() {}
    static final String LINE = "path_ward_mythic", HOLY = "path_ward_transcendent", LEGION = "path_fortify_mythic", BASTION = "path_fortify_transcendent", HAVEN = "path_shelter_mythic", MOUNTAIN = "path_shelter_transcendent";
    private static final int BLUE = 0x7fb8ff, GOLD = 0xffe08a, RED = 0xff7a5a, STONE = 0xc9b79a, WARM = 0xffc27a, ROCK = 0xa79c8c, LINE_OF_STONE = 0xffb060;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, LINE, Theme.LIGHT, Havens::doNotDisturb, Havens::welcomeMat, Havens::password, Havens::membersOnly, Havens::threshold);
        put(out, HOLY, Theme.LIGHT, Havens::holyWater, Havens::otherCheek, Havens::downIsDown, Havens::amen, Havens::hallowed);
        put(out, LEGION, Theme.PHYSICAL, Havens::shieldsUp, Havens::holdTheLine, Havens::banner, Havens::coverMe, Havens::legion);
        put(out, BASTION, Theme.EARTH, Havens::brick, Havens::standYourGround, Havens::siege, Havens::drawbridge, Havens::bastion);
        put(out, HAVEN, Theme.HEALING, Havens::blanketFort, Havens::myRoof, Havens::knockKnock, Havens::leaveTheLightOn, Havens::haven);
        put(out, MOUNTAIN, Theme.EARTH, Havens::rockfall, Havens::caveRules, Havens::thickWalls, Havens::stoneSoup, Havens::mountain);
        var light = out.get(HAVEN + "_4"); out.put(HAVEN + "_4", new Uniques.Skill(light.theme(), light.effect(), Havens::goHome));
    }
    private static boolean projectile(LivingIncomingDamageEvent e) { return e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE); }
    /** Someone who isn't walking. Creatures push each other about a little, players barely move the needle. */
    static boolean standing(LivingEntity e) { return (e instanceof ServerPlayer p ? p.getKnownMovement() : e.getDeltaMovement()).horizontalDistanceSqr() < .0009; }

    // ---- Inviolable Threshold ----

    private static boolean doNotDisturb(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(8, power); fx(p, p.position(), SpellFx.WARD, BLUE, 4, ticks, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.SHIELD_BLOCK.value(), 1.4f, .7f);
        Rule.start(new Rule(p, LINE + "_1", 4, ticks) {
            { follows = true; }
            @Override void tick() { if (beat(0, 10)) for (var e : foes()) { blow(by, e, 4 * power, Element.LIGHT); if (e.isAlive()) away(e, at, Uniques.boss(e) ? .3 : 1.1, .25); } }
        });
        return true;
    }
    private static boolean welcomeMat(ServerPlayer p, double power) {
        var c = spot(p, 24); fx(p, c, SpellFx.ZONE, BLUE, 2.4, 160, 0, Vfx.Theme.LIGHT); sound(p, c, SoundEvents.WOOL_PLACE, 1.4f, .7f);
        Rule.start(new Rule(p, LINE + "_2", 2.4, 60 * 20) {
            { at = c; }
            @Override void tick() {
                if (beat(1, 140)) fx(by, at, SpellFx.ZONE, BLUE, 2.4, 160, 0, Vfx.Theme.LIGHT);
                if (age() < 10) return;
                var in = foes(); if (in.isEmpty()) return;
                done = true; fx(by, at, SpellFx.PILLAR, BLUE, 2.4, 16, 8, Vfx.Theme.LIGHT); sound(by, at, SoundEvents.TRIDENT_THUNDER.value(), .7f, 1.6f);
                for (var e : in) { blow(by, e, 20 * power, Element.LIGHT); if (!e.isAlive()) continue; if (Uniques.boss(e)) slow(e, 60, 2); else Laws.hold(e, 60); }
            }
        });
        return say(p, "The mat is out. It waits for a minute");
    }
    private static boolean password(ServerPlayer p, double power) {
        var left = new HashSet<LivingEntity>(Laws.company(p, 12)); var clean = new HashSet<>(left);
        for (var e : left) fx(p, e.position(), SpellFx.WARD, BLUE, 1.2, 40, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1.2f, 1.2f);
        Rule.start(new Rule(p, LINE + "_3", 0, 30 * 20) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && e.getAmount() >= 5 && left.remove(who)) { e.setCanceled(true); fx(by, who.position(), SpellFx.DISPEL, BLUE, 1.6, 14, 0, Vfx.Theme.LIGHT); sound(by, who.position(), SoundEvents.SHIELD_BLOCK.value(), 1, 1.3f); } }
            @Override boolean refuses(MobEffectEvent.Applicable e) { return e.getEffectInstance().getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL && clean.remove(e.getEntity()); }
        });
        return say(p, "The next big blow and the next bad effect stay outside");
    }
    /** A ring foes can't step into. Whoever is in it already is shown out. */
    private static class Line extends Rule {
        Line(ServerPlayer p, String id, double r, int ticks) { super(p, id, r, ticks); }
        @Override void tick() {
            for (var e : foes()) { if (Uniques.boss(e)) continue; var d = e.position().subtract(at).multiply(1, 0, 1); d = d.lengthSqr() < .01 ? new Vec3(0, 0, 1) : d.normalize(); e.setDeltaMovement(d.x * .55, Math.min(.2, e.getDeltaMovement().y), d.z * .55); Weight.moved(e); }
            for (var s : Laws.shots(level, at, r)) if (s.getOwner() instanceof LivingEntity o && foe(by, o) && !in(o)) Laws.drop(s);
        }
    }
    private static boolean membersOnly(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); fx(p, p.position(), SpellFx.FIELD, BLUE, 6, ticks, 0, Vfx.Theme.LIGHT); fx(p, p.position(), SpellFx.WARD, BLUE, 6, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Line(p, LINE + "_4", 6, ticks)); return say(p, "Friends only. Foes and their shots stay outside");
    }
    private static boolean threshold(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.DOME, BLUE, 9, ticks, 0, Vfx.Theme.LIGHT); fx(p, p.position(), SpellFx.FIELD, BLUE, 9, ticks, 0, Vfx.Theme.LIGHT); fx(p, p.position(), SpellFx.RING, BLUE, 11, 16, 0, Vfx.Theme.LIGHT); shake(p, p.position(), 24, 1, 12); sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 1.8f, .7f);
        strike(p, p.position(), 11, 18 * power, Element.LIGHT, e -> away(e, p.position(), 1.6, .5));
        Rule.start(new Line(p, LINE + "_5", 9, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(who) && !foe(by, who) && foe(by, from)) { if (in(from) || Uniques.boss(from)) e.setAmount(e.getAmount() / 2); else e.setCanceled(true); } } });
        return true;
    }

    // ---- Hallowed Ground ----

    private static double holy(LivingEntity e, double n) { return eternia.race.Undeath.is(e) ? n * 2 : n; }
    private static boolean holyWater(ServerPlayer p, double power) {
        var c = spot(p, 24); fx(p, c, SpellFx.WAVE, GOLD, 5, 24, 0, Vfx.Theme.LIGHT); sound(p, c, SoundEvents.SPLASH_POTION_BREAK, 1.6f, .8f);
        for (var e : Rule.foes(p, c, 5)) blow(p, e, holy(e, 11 * power), Element.LIGHT);
        for (var e : Laws.around(p.level(), c, 5)) if (e == p || Laws.friend(p, e)) { e.heal((float) (6 * power)); e.clearFire(); }
        return true;
    }
    private static boolean otherCheek(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, GOLD, 13, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, HOLY + "_2", 13, ticks) {
            private final Map<UUID, Long> hit = new HashMap<>();
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(who) && now() - hit.getOrDefault(who.getUUID(), -100L) < 30) e.setCanceled(true); }
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (from != null && in(who)) hit.put(who.getUUID(), now()); }
        });
        Laws.tell(p.level(), p.position(), 15, "Whoever was hit here can't be hit again for a second and a half"); return true;
    }
    private static boolean downIsDown(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, GOLD, 13, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, HOLY + "_3", 13, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(who) && who.getHealth() < who.getMaxHealth() * .3) { e.setCanceled(true); Laws.puff(who, ParticleTypes.END_ROD, 4); } } });
        Laws.tell(p.level(), p.position(), 15, "Nobody hits anyone here who is almost down"); return true;
    }
    private static boolean amen(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.DISPEL, GOLD, 13, 24, 0, Vfx.Theme.LIGHT); fx(p, p.position().add(0, 6, 0), SpellFx.PILLAR, GOLD, 2, 20, 10, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BELL_BLOCK, 2, 1.2f); int n = 0;
        for (var e : Laws.company(p, 13)) n += strip(e, false);
        for (var e : Rule.foes(p, p.position(), 13)) {
            boolean dead = eternia.race.Undeath.is(e); blow(p, e, holy(e, 9 * power), Element.LIGHT); if (!e.isAlive() || !dead || Uniques.boss(e)) continue;
            away(e, p.position(), 1.3, .4); if (e instanceof Mob m) Uniques.forget(m); effect(e, MobEffects.WEAKNESS, 8, 2);
        }
        return n == 0 || say(p, s(n, "bad effect", "bad effects") + " lifted");
    }
    private static boolean hallowed(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.DOME, GOLD, 14, ticks, 0, Vfx.Theme.LIGHT); fx(p, p.position(), SpellFx.FIELD, 0xffffff, 14, ticks, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 2, .8f);
        Rule.start(new Rule(p, HOLY + "_5", 14, ticks) {
            @Override void dies(LivingDeathEvent e) { var who = e.getEntity(); if (!in(who) && (who.level() != level || who.position().distanceTo(at) > r || quiet(who))) return; e.setCanceled(true); who.setHealth(1); Laws.puff(who, ParticleTypes.END_ROD, 12); }
            @Override void tick() { if (beat(0, 20)) for (var e : foes()) if (e.getHealth() > 3) blow(by, e, holy(e, 5 * power), Element.LIGHT); }
            @Override void end(boolean over) { if (!over) return; fx(by, at, SpellFx.RING, GOLD, 14, 16, 0, Vfx.Theme.LIGHT); sound(by, at, SoundEvents.BELL_BLOCK, 3, .6f); for (var e : foes()) blow(by, e, holy(e, 20 * power), Element.LIGHT); }
        });
        Laws.tell(p.level(), p.position(), 18, "Nobody dies on hallowed ground, for as long as it lasts"); return true;
    }

    // ---- Unbroken Legion ----

    private static boolean shieldsUp(ServerPlayer p, double power) {
        for (var e : Laws.company(p, 10)) { effect(e, MobEffects.ABSORPTION, 15, 2); fx(p, e.position(), SpellFx.WARD, RED, 1.3, 30, 0, Vfx.Theme.PHYSICAL); }
        strike(p, p.position(), 5, 8 * power, Element.NONE, e -> away(e, p.position(), .8, .25)); sound(p, p.position(), SoundEvents.SHIELD_BLOCK.value(), 1.8f, .8f); return true;
    }
    private static boolean holdTheLine(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.FIELD, RED, 9, 40, 0, Vfx.Theme.PHYSICAL);
        Rule.start(new Rule(p, LEGION + "_2", 9, Uniques.ticks(15, power)) {
            { follows = true; }
            @Override void tick() { for (var e : friends()) Rule.lend(e, Attributes.KNOCKBACK_RESISTANCE, "line", 1, AttributeModifier.Operation.ADD_VALUE, 8); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from == null || !in(who) || foe(by, who)) return; e.setAmount((float) (e.getAmount() * (1 - Math.min(.45, .2 + .05 * (friends().size() - 1))))); }
        });
        return say(p, "Stay close: every friend makes the line stronger");
    }
    private static boolean banner(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(20, power); var c = p.position(); fx(p, c, SpellFx.PILLAR, RED, .5, ticks, 6, Vfx.Theme.PHYSICAL); fx(p, c, SpellFx.FIELD, RED, 11, ticks, 0, Vfx.Theme.PHYSICAL); sound(p, c, SoundEvents.RAID_HORN.value(), 24, 1.2f);
        Rule.start(new Rule(p, LEGION + "_3", 11, ticks) {
            @Override void tick() { if (beat(0, 20)) for (var e : friends()) effect(e, MobEffects.SPEED, 1.6, 1); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(from) && !foe(by, from)) e.setAmount(e.getAmount() * 1.2f); }
        });
        return true;
    }
    private static boolean coverMe(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.WARD, RED, 2, 60, 0, Vfx.Theme.PHYSICAL);
        Rule.start(new Rule(p, LEGION + "_4", 12, Uniques.ticks(12, power)) {
            private boolean taking;
            { follows = true; }
            @Override void soak(LivingDamageEvent.Pre e, LivingEntity who, LivingEntity from) {
                if (from == null) return;
                if (who == by) { if (!taking) e.setNewDamage(e.getNewDamage() * .75f); return; }
                if (!in(who) || foe(by, who)) return;
                float half = e.getNewDamage() * .6f; e.setNewDamage(e.getNewDamage() - half); Laws.puff(who, ParticleTypes.ENCHANTED_HIT, 5);
                Laws.later(by, 1, () -> { taking = true; try { price(by, half * .7); } finally { taking = false; } });
            }
        });
        return say(p, "You step in front of your friends");
    }
    private static boolean legion(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(15, power); fx(p, p.position(), SpellFx.DOME, RED, 12, ticks, 0, Vfx.Theme.PHYSICAL); fx(p, p.position(), SpellFx.RING, RED, 10, 16, 0, Vfx.Theme.PHYSICAL); shake(p, p.position(), 24, 1.2, 12); sound(p, p.position(), SoundEvents.RAID_HORN.value(), 32, .9f);
        strike(p, p.position(), 10, 14 * power, Element.NONE, e -> away(e, p.position(), 1, .3));
        Rule.start(new Rule(p, LEGION + "_5", 12, ticks) {
            private final Map<UUID, Long> told = new HashMap<>();
            @Override void tick() { if (beat(0, 20)) fx(by, at, SpellFx.FIELD, RED, r, 24, 0, Vfx.Theme.PHYSICAL); for (var e : friends()) Rule.lend(e, Attributes.KNOCKBACK_RESISTANCE, "legion", 1, AttributeModifier.Operation.ADD_VALUE, 8); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (from == null || !in(who) || foe(by, who)) return;
                e.setAmount(e.getAmount() * .65f);
                if (!foe(by, from) || now() - told.getOrDefault(from.getUUID(), -100L) < 10) return;
                told.put(from.getUUID(), now()); int n = Math.min(5, friends().size());
                Laws.later(by, 1, () -> { if (!Laws.gone(from, by) && !quiet(from)) { blow(by, from, (4 + 2 * n) * power, Element.NONE); fx(by, middle(from), SpellFx.STRIKE, RED, 1.2, 10, 0, Vfx.Theme.PHYSICAL); } });
            }
        });
        return true;
    }

    // ---- Eternal Bastion ----

    private static boolean brick(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(20, power); fx(p, p.position(), SpellFx.FRACTURE, STONE, 2, 30, 0, Vfx.Theme.EARTH); sound(p, p.position(), SoundEvents.STONE_PLACE, 1.4f, .6f);
        Rule.start(new Rule(p, BASTION + "_1", 0, ticks) {
            private int bricks;
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (who != by || from == null) return;
                e.setAmount(e.getAmount() * (1 - .1f * bricks));
                if (bricks < 6 && beat(0, 5)) { bricks++; sound(by, by.position(), SoundEvents.STONE_PLACE, 1, .6f + bricks * .1f); say(by, "Brick " + bricks + " of 6"); Rule.part(by, Attributes.MOVEMENT_SPEED, "brick", -.05 * bricks, ticks); }
            }
            @Override void end(boolean over) { Rule.back(by, "brick"); }
        });
        return say(p, "Every blow puts another brick in the wall");
    }
    private static boolean standYourGround(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, STONE, 13, ticks, 0, Vfx.Theme.EARTH);
        Rule.start(new Rule(p, BASTION + "_2", 13, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(who)) e.setAmount(e.getAmount() * (standing(who) ? .5f : 1.15f)); } });
        Laws.tell(p.level(), p.position(), 15, "Whoever stands still takes half here. Whoever moves takes more"); return true;
    }
    private static boolean siege(ServerPlayer p, double power) {
        var c = spot(p, 32); fx(p, c, SpellFx.ZONE, RED, 5, 30, 0, Vfx.Theme.PHYSICAL); sound(p, p.position(), SoundEvents.CROSSBOW_SHOOT, 1.6f, .5f); fx(p, c, SpellFx.METEOR, STONE, 2.4, 24, 18, Vfx.Theme.EARTH);
        Laws.later(p, 22, () -> { fx(p, c, SpellFx.FRACTURE, STONE, 6, 40, 0, Vfx.Theme.EARTH); fx(p, c, SpellFx.SHATTER, STONE, 5, 20, 0, Vfx.Theme.EARTH); shake(p, c, 32, 1.8, 14); sound(p, c, SoundEvents.GENERIC_EXPLODE.value(), 1.6f, .7f); strike(p, c, 5, 24 * power, Element.EARTH, e -> away(e, c, .9, .4)); });
        return true;
    }
    private static boolean drawbridge(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.WARD, STONE, 10, ticks, 0, Vfx.Theme.EARTH); fx(p, p.position(), SpellFx.FIELD, STONE, 10, ticks, 0, Vfx.Theme.EARTH); sound(p, p.position(), SoundEvents.IRON_DOOR_CLOSE, 2, .5f);
        Rule.start(new Rule(p, BASTION + "_4", 10, ticks) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(who) != in(from)) { if (Uniques.boss(from)) e.setAmount(e.getAmount() / 2); else e.setCanceled(true); Laws.puff(who, ParticleTypes.ENCHANTED_HIT, 6); } }
        });
        Laws.tell(p.level(), p.position(), 16, "The bridge is up: nothing hurts across this line, in or out"); return true;
    }
    static final class Wall extends Rule {
        double left; final double power;
        Wall(ServerPlayer p, int ticks, double power) { super(p, BASTION + "_5", 13, ticks); this.power = power; left = 120 * power; }
        @Override void soak(LivingDamageEvent.Pre e, LivingEntity who, LivingEntity from) {
            if (from == null || !in(who) || left <= 0) return;
            double n = Math.min(left, e.getNewDamage()); left -= n; e.setNewDamage((float) (e.getNewDamage() - n)); Laws.puff(who, ParticleTypes.ENCHANTED_HIT, 5);
            if (left <= 0) { done = true; Laws.tell(level, at, r + 4, "The wall is down!"); }
        }
        @Override void tick() { if (beat(0, 40)) say(by, "The wall holds: " + Math.round(left)); }
        @Override void end(boolean over) {
            if (!over) return;
            fx(by, at, SpellFx.FRACTURE, STONE, 13, 40, 0, Vfx.Theme.EARTH); fx(by, at, SpellFx.SHATTER, STONE, 9, 24, 0, Vfx.Theme.EARTH); shake(by, at, 40, 2.2, 18); sound(by, at, SoundEvents.GENERIC_EXPLODE.value(), 2.4f, .6f);
            for (var e : foes()) { blow(by, e, 26 * power, Element.EARTH); if (e.isAlive()) away(e, at, 1.1, .5); }
        }
    }
    private static boolean bastion(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.DOME, STONE, 13, ticks, 0, Vfx.Theme.EARTH); fx(p, p.position(), SpellFx.FIELD, LINE_OF_STONE, 13, ticks, 0, Vfx.Theme.EARTH); fx(p, p.position(), SpellFx.WARD, STONE, 13, ticks, 0, Vfx.Theme.EARTH); sound(p, p.position(), SoundEvents.IRON_DOOR_CLOSE, 2.4f, .4f); shake(p, p.position(), 30, 1, 16);
        Rule.start(new Wall(p, ticks, power)); Laws.tell(p.level(), p.position(), 18, "One wall for everyone here, foes too. When it falls, foes had better be gone"); return true;
    }

    // ---- Wandering Haven ----

    private static boolean blanketFort(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.WARD, WARM, 7, ticks, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.WOOL_PLACE, 1.6f, .8f);
        Rule.start(new Rule(p, HAVEN + "_1", 7, ticks) { { follows = true; } @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(who) && !foe(by, who)) e.setAmount(e.getAmount() * .7f); } });
        return true;
    }
    /** Nobody under it is tired by heat or cold ({@link eternia.world.Exposure}). */
    private static final class Roof extends Rule { Roof(ServerPlayer p) { super(p, HAVEN + "_2", 20, 5 * 60 * 20); follows = true; } boolean over(ServerPlayer o) { return o.level() == level && o.position().distanceTo(at) <= r && (o == by || !foe(by, o)); } }
    static boolean roofed(ServerPlayer p) { for (var x : Rule.ALL) if (x instanceof Roof f && f.over(p)) return true; return false; }
    private static boolean myRoof(ServerPlayer p, double power) {
        int n = 0;
        for (var e : Laws.company(p, 20)) if (e instanceof ServerPlayer o) { if (eternia.world.Exposure.level(o) > 0) { eternia.world.Exposure.set(o, eternia.world.Exposure.level(o) - 1); n++; } o.clearFire(); }
        Rule.start(new Roof(p)); fx(p, p.position(), SpellFx.MEND, WARM, 8, 40, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.CAMPFIRE_CRACKLE, 2, 1);
        return say(p, "Heat and cold don't tire anyone near you for 5 minutes" + (n > 0 ? ", and " + s(n, "friend feels", "friends feel") + " better already" : ""));
    }
    private static boolean knockKnock(ServerPlayer p, double power) {
        var way = flat(p); var c = p.position().add(way.scale(4)); int[] n = {0};
        fx(p, c, SpellFx.RUSH, WARM, 3, 14, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.6f, .7f);
        strike(p, c, 5, 13 * power, Element.NONE, e -> { n[0]++; if (e.position().subtract(p.position()).dot(way) > -1) { if (Uniques.boss(e)) toss(e, way.x * .5, .2, way.z * .5); else toss(e, way.x * 1.9, .5, way.z * 1.9); } });
        return n[0] > 0 || say(p, "Nobody at the door");
    }
    private static final class Lamp extends Rule {
        Lamp(ServerPlayer p) { super(p, HAVEN + "_4", 0, 10 * 60 * 20); }
        @Override void tick() { if (level.getGameTime() % 20 == 0) level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + .5, at.z, 3, .1, .4, .1, .005); }
        @Override void end(boolean over) { if (over) say(by, "The light you left on went out"); }
    }
    private static boolean leaveTheLightOn(ServerPlayer p, double power) {
        Rule.start(new Lamp(p)); fx(p, p.position(), SpellFx.ZONE, WARM, 1.6, 60, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.LANTERN_PLACE, 1.4f, 1);
        return say(p, "The light stays on here for 10 minutes. Press again to come home");
    }
    /** A second press goes home, for free and once. Not out of a fight that has just begun, and not from the other end of the world. */
    private static boolean goHome(ServerPlayer p) {
        var lamp = Rule.of(p, Lamp.class);
        if (lamp == null || lamp.age() < 20) return false;
        if (p.position().distanceTo(lamp.at) > 256) { say(p, "Too far from your light: " + Math.round(p.position().distanceTo(lamp.at)) + " blocks, 256 at most"); return true; }
        if (!p.isCreative() && p.tickCount - p.getLastHurtByMobTimestamp() < 60 && p.getLastHurtByMob() != null) { say(p, "Someone is holding you up. Wait 3 seconds after a blow"); return true; }
        if (Uniques.muted(p) != null || Rule.quiet(p)) return false;
        fx(p, p.position(), SpellFx.FADE, WARM, 2, 24, 0, Vfx.Theme.LIGHT); p.stopRiding(); p.teleportTo(p.level(), lamp.at.x, lamp.at.y, lamp.at.z, Set.of(), p.getYRot(), p.getXRot(), true); p.fallDistance = 0;
        fx(p, lamp.at, SpellFx.MEND, WARM, 2, 30, 0, Vfx.Theme.LIGHT); sound(p, lamp.at, SoundEvents.WOODEN_DOOR_OPEN, 1.4f, 1); lamp.done = false; Rule.ALL.remove(lamp); say(p, "Home"); return true;
    }
    private static boolean haven(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.DOME, WARM, 11, ticks, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.BEACON_ACTIVATE, 1.6f, 1.1f);
        Rule.start(new Rule(p, HAVEN + "_5", 11, ticks) {
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                fx(by, at, SpellFx.FIELD, WARM, r, 24, 0, Vfx.Theme.LIGHT);
                for (var e : friends()) e.heal(1.5f);
                for (var e : foes()) { blow(by, e, 5 * power, Element.LIGHT); if (e instanceof Mob m && Workers.fights(m) && !Uniques.boss(m) && m.getTarget() != by) Uniques.hunt(m, by); }
            }
            /** They have to come through whoever keeps the house. */
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from == null || !in(who) || foe(by, who)) return; if (who == by) e.setAmount(e.getAmount() * .6f); else if (Uniques.boss(from)) e.setAmount(e.getAmount() / 2); else e.setCanceled(true); }
        });
        return true;
    }

    // ---- Mountain Sanctuary ----

    private static boolean rockfall(ServerPlayer p, double power) {
        var c = spot(p, 28); fx(p, c, SpellFx.FIELD, ROCK, 5, 80, 0, Vfx.Theme.EARTH);
        repeat(p, 2, 12, 6, () -> { double a = p.getRandom().nextDouble() * 6.283, d = p.getRandom().nextDouble() * 2.5; var q = c.add(Math.cos(a) * d, 0, Math.sin(a) * d); fx(p, q, SpellFx.STONE, ROCK, 1.2, 12, 3, Vfx.Theme.EARTH); fx(p, q, SpellFx.FRACTURE, ROCK, 2.4, 24, 0, Vfx.Theme.EARTH); sound(p, q, SoundEvents.STONE_BREAK, 1.6f, .5f); shake(p, q, 14, .5, 5); strike(p, q, 4, 4.5 * power, Element.EARTH, e -> slow(e, 30, 1)); });
        return true;
    }
    private static boolean caveRules(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.DOME, ROCK, 13, ticks, 0, Vfx.Theme.EARTH); sound(p, p.position(), SoundEvents.AMBIENT_CAVE.value(), 2, 1);
        Rule.start(new Rule(p, MOUNTAIN + "_2", 13, ticks) {
            { tick(); }
            @Override void tick() { for (var s : Laws.shots(level, at, r)) Laws.drop(s); for (var e : everyone()) if (!Uniques.boss(e)) { Rule.part(e, Attributes.GRAVITY, "cave", 1.5, 8); Rule.part(e, Attributes.JUMP_STRENGTH, "cave", -.3, 8); } }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (in(who) && (projectile(e) || e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL))) e.setCanceled(true); }
        });
        Laws.tell(p.level(), p.position(), 15, "Low ceiling: nobody flies, jumps high or shoots in here"); return true;
    }
    private static boolean thickWalls(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, ROCK, 13, ticks, 0, Vfx.Theme.EARTH);
        Rule.start(new Rule(p, MOUNTAIN + "_3", 13, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && in(who) && from.distanceTo(who) > 5) e.setAmount(e.getAmount() * .4f); } });
        Laws.tell(p.level(), p.position(), 15, "Anything from more than 5 blocks away does 60% less here"); return true;
    }
    private static boolean stoneSoup(ServerPlayer p, double power) {
        for (var e : Laws.company(p, 12)) {
            e.heal((float) (8 * power)); fx(p, e.position(), SpellFx.MEND, WARM, 1.6, 30, 0, Vfx.Theme.LIGHT);
            if (e instanceof ServerPlayer o) { o.getFoodData().eat(8, .8f); eternia.artisans.PlayerPoints.restoreStamina(o, 20); if (eternia.world.Exposure.level(o) > 0) eternia.world.Exposure.set(o, eternia.world.Exposure.level(o) - 1); }
        }
        sound(p, p.position(), SoundEvents.GENERIC_DRINK.value(), 1.4f, .7f); return say(p, "Everyone brought something. It's soup now");
    }
    private static boolean mountain(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.DOME, ROCK, 14, ticks, 0, Vfx.Theme.EARTH); fx(p, p.position(), SpellFx.FIELD, LINE_OF_STONE, 14, ticks, 0, Vfx.Theme.EARTH); fx(p, p.position(), SpellFx.FRACTURE, ROCK, 14, ticks, 0, Vfx.Theme.EARTH); shake(p, p.position(), 40, 1.6, 24); sound(p, p.position(), SoundEvents.WARDEN_EMERGE, 1.6f, .6f);
        Rule.start(new Rule(p, MOUNTAIN + "_5", 14, ticks) {
            { lean(); }
            private void lean() { for (var e : everyone()) { Rule.part(e, Attributes.MOVEMENT_SPEED, "mountain", Uniques.boss(e) ? -.2 : -.4, 8); Rule.lend(e, Attributes.KNOCKBACK_RESISTANCE, "mountain", 1, AttributeModifier.Operation.ADD_VALUE, 8); } }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && from != by && in(who)) e.setAmount(e.getAmount() * .6f); else if (from == by && in(who) && !falling) e.setAmount(e.getAmount() * .6f); }
            private boolean falling;
            @Override void tick() { lean(); if (beat(0, 20)) { falling = true; try { for (var e : foes()) blow(by, e, 6 * power, Element.EARTH); } finally { falling = false; } } }
            @Override void end(boolean over) {
                if (!over) return;
                falling = true; fx(by, at, SpellFx.RING, ROCK, 14, 18, 0, Vfx.Theme.EARTH); shake(by, at, 48, 2.4, 20); sound(by, at, SoundEvents.GENERIC_EXPLODE.value(), 2, .5f);
                for (var e : foes()) { blow(by, e, 18 * power, Element.EARTH); if (e.isAlive()) toss(e, 0, .7, 0); }
            }
        });
        Laws.tell(p.level(), p.position(), 18, "The mountain is over us: everyone is slow, and every blow does 40% less"); return true;
    }
}
