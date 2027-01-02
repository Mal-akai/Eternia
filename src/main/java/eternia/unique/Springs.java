package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Status;
import eternia.power.Vfx.Theme;
import eternia.progress.Might;
import eternia.progress.Progress;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import eternia.power.Vfx;

/** Wellspring and Return to Grace (what was lost comes back), Impact Sanctuary and Weightless World (soft landings), Breath of Peace, Bountiful Harvest. */
final class Springs {
    private Springs() {}
    static final String WELL = "path_restore_mythic", GRACE = "path_restore_transcendent", PAD = "path_cushion_mythic", FLOAT = "path_cushion_transcendent", PEACE = "path_breathe_mythic", FEAST = "path_nourish_mythic";
    private static final int WATER = 0x7fd8ff, GOLD = 0xffe6a0, PINK = 0xffb0d8, SKY = 0xd8ecff, MINT = 0xa8f0c8, LEAF = 0x9be36b;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, WELL, Theme.WATER, Springs::refill, Springs::secondWind, Springs::fountain, Springs::getWell, Springs::wellspring);
        put(out, GRACE, Theme.HEALING, Springs::savePoint, Springs::factorySettings, Springs::doOver, Springs::mulligan, Springs::grace);
        put(out, PAD, Theme.PHYSICAL, Springs::bounceHouse, Springs::airbag, Springs::trampoline, Springs::pillowFight, Springs::softSpot);
        put(out, FLOAT, Theme.WIND, Springs::balloon, Springs::moonWalk, Springs::rubberWorld, Springs::cloudNine, Springs::weightless);
        put(out, PEACE, Theme.WIND, Springs::exhale, Springs::bigLungs, Springs::yawn, Springs::countToTen, Springs::peace);
        put(out, FEAST, Theme.HEALING, Springs::foodFight, Springs::secondHelping, Springs::harvestHome, Springs::leftovers, Springs::feast);
    }
    private static void stamina(LivingEntity e, int n) { if (e instanceof ServerPlayer o) eternia.artisans.PlayerPoints.restoreStamina(o, n); }
    private static boolean falls(LivingIncomingDamageEvent e) { return e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL); }

    // ---- Wellspring ----

    private static boolean refill(ServerPlayer p, double power) {
        for (var e : Laws.company(p, 11)) { e.heal((float) (7 * power)); stamina(e, 20); e.clearFire(); fx(p, e.position(), SpellFx.MEND, WATER, 1.6, 26, 0, Vfx.Theme.WATER); }
        sound(p, p.position(), SoundEvents.BOTTLE_FILL, 1.6f, 1); return true;
    }
    private static boolean secondWind(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.AURA, WATER, 1.6, 60, 0, Vfx.Theme.WATER);
        Rule.start(new Rule(p, WELL + "_2", 0, Uniques.ticks(20, power)) {
            private double owed;
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (who == by && from != null) owed += e.getHealthDamage() * .5; }
            @Override void tick() { if (!beat(0, 20) || owed < .1) return; double n = Math.max(.5, owed * .3); n = Math.min(n, owed); owed -= n; by.heal((float) n); }
            @Override void end(boolean over) { if (over && owed > 0) by.heal((float) owed); }
        });
        return say(p, "Half of what they take from you comes back");
    }
    private static boolean fountain(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(20, power); fx(p, p.position(), SpellFx.FIELD, WATER, 6, ticks, 0, Vfx.Theme.WATER); fx(p, p.position(), SpellFx.PILLAR, WATER, .7, ticks, 4, Vfx.Theme.WATER); sound(p, p.position(), SoundEvents.BUCKET_EMPTY, 1.6f, .9f);
        int grown = p.mayBuild() ? eternia.world.Cataclysm.grow(p, 6, 12) : 0;
        Rule.start(new Rule(p, WELL + "_3", 6, ticks) {
            @Override void tick() {
                if (!beat(0, 20)) return;
                level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + .4, at.z, 40, 2.4, .3, 2.4, .1);
                for (var e : friends()) { e.heal((float) (1.5 * power)); stamina(e, 2); e.clearFire(); }
                for (var e : foes()) if (eternia.race.Undeath.is(e)) blow(by, e, 4 * power, Element.WATER);
            }
        });
        return say(p, grown == 0 ? "The well is open" : "The well is open, and " + s(grown, "plant drinks", "plants drink"));
    }
    private static boolean getWell(ServerPlayer p, double power) {
        var all = Laws.company(p, 12); int n = 0; for (var e : all) { n += strip(e, false); fx(p, e.position(), SpellFx.MEND, MINT, 1.4, 30, 0, Vfx.Theme.HEALING); }
        sound(p, p.position(), SoundEvents.HONEY_DRINK.value(), 1.4f, 1.2f);
        Rule.start(new Rule(p, WELL + "_4", 0, Uniques.ticks(15, power)) { @Override void heal(LivingHealEvent e) { if (all.contains(e.getEntity())) e.setAmount(e.getAmount() * 1.4f); } });
        return say(p, (n == 0 ? "All" : s(n, "bad effect", "bad effects") + " gone, and all") + " healing works 40% better for 15 seconds");
    }
    private static boolean wellspring(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.WAVE, WATER, 13, 40, 0, Vfx.Theme.WATER); fx(p, p.position(), SpellFx.FIELD, WATER, 13, ticks, 0, Vfx.Theme.WATER); sound(p, p.position(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.4f, .7f);
        Rule.start(new Rule(p, WELL + "_5", 13, ticks) {
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                fx(by, at, SpellFx.WAVE, WATER, r, 20, 0, Vfx.Theme.WATER);
                for (var e : friends()) { e.heal((float) (2.5 * power)); stamina(e, 3); e.clearFire(); }
                for (var e : foes()) { blow(by, e, 5 * power, Element.WATER); slow(e, 30, 1); }
            }
        });
        return true;
    }

    // ---- Return to Grace ----

    private static boolean savePoint(ServerPlayer p, double power) {
        var was = new HashMap<LivingEntity, Float>(); for (var e : Laws.company(p, 10)) { was.put(e, e.getHealth()); fx(p, e.position(), SpellFx.ZONE, GOLD, 1.2, 60, 0, Vfx.Theme.LIGHT); }
        sound(p, p.position(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 1.2f, 1.6f);
        Rule.start(new Rule(p, GRACE + "_1", 0, 160) {
            @Override void end(boolean over) {
                if (!over) return;
                was.forEach((e, n) -> { if (e.isAlive() && e.level() == level && e.getHealth() < n) { e.setHealth(Math.min(n, e.getMaxHealth())); fx(by, e.position(), SpellFx.MEND, GOLD, 1.6, 30, 0, Vfx.Theme.LIGHT); } }); sound(by, by.position(), SoundEvents.PLAYER_LEVELUP, 1, 1.4f);
            }
        });
        return say(p, "Saved. In 8 seconds you get this health back");
    }
    private static boolean factorySettings(ServerPlayer p, double power) {
        var t = pick(p, 24);
        if (t == null) return nobody(p);
        int n = strip(t, true) + strip(t, false); t.setAbsorptionAmount(0); fx(p, t.position(), SpellFx.DISPEL, GOLD, 2, 24, 0, Vfx.Theme.LIGHT); sound(p, t.position(), SoundEvents.BEACON_DEACTIVATE, 1.4f, 1.6f);
        blow(p, t, 17 * power, Element.LIGHT); return say(p, n == 0 ? "It was plain already" : s(n, "effect", "effects") + " reset");
    }
    private static boolean doOver(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, GOLD, 13, ticks, 0, Vfx.Theme.LIGHT);
        Rule.start(new Rule(p, GRACE + "_3", 13, ticks) {
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) {
                float n = e.getHealthDamage(); if (from == null || !in(who) || Uniques.boss(who) || n < who.getMaxHealth() * .25) return;
                Laws.later(by, 30, () -> { if (who.isAlive()) { who.heal(n); fx(by, who.position(), SpellFx.MEND, GOLD, 1.6, 24, 0, Vfx.Theme.LIGHT); } });
            }
        });
        Laws.tell(p.level(), p.position(), 15, "Big blows don't count here: take a quarter at once, and it comes back"); return true;
    }
    private static boolean mulligan(ServerPlayer p, double power) {
        Progress.hurry(p, 30 * 20); price(p, p.getMaxHealth() * .25);
        fx(p, p.position(), SpellFx.RESONATE, GOLD, 3, 30, 0, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.UI_LOOM_TAKE_RESULT, 1.4f, 1.4f); return say(p, "Everything else is ready 30 seconds sooner");
    }
    private static boolean grace(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.DOME, GOLD, 14, ticks, 0, Vfx.Theme.LIGHT); fx(p, p.position(), SpellFx.PILLAR, 0xffffff, 3, 30, 20, Vfx.Theme.LIGHT); sound(p, p.position(), SoundEvents.TOTEM_USE, 1, .8f);
        for (var e : Laws.company(p, 14)) { strip(e, false); e.heal((float) (e.getMaxHealth() * Math.min(1, .7 * power))); }
        strike(p, p.position(), 14, 20 * power, Element.LIGHT);
        Rule.start(new Rule(p, GRACE + "_5", 14, ticks) {
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) {
                float n = e.getHealthDamage() * .5f; if (from == null || !in(who) || Uniques.boss(who)) return;
                Laws.later(by, 60, () -> { if (who.isAlive()) { who.heal(n); Laws.puff(who, ParticleTypes.HEART, 2); } });
            }
        });
        Laws.tell(p.level(), p.position(), 18, "Half of every wound here closes again after 3 seconds. Everyone's"); return true;
    }

    // ---- Impact Sanctuary ----

    private static void fling(LivingEntity e, double x, double y, double z) { e.setDeltaMovement(x, y, z); Weight.moved(e); e.fallDistance = 0; }
    private static boolean bounceHouse(ServerPlayer p, double power) {
        var c = spot(p, 24); int ticks = Uniques.ticks(8, power); fx(p, c, SpellFx.FIELD, PINK, 5, ticks, 0, Vfx.Theme.WIND); fx(p, c, SpellFx.WARD, PINK, 5, ticks, 0, Vfx.Theme.WIND); sound(p, c, SoundEvents.SLIME_BLOCK_PLACE, 1.6f, .8f);
        Rule.start(new Rule(p, PAD + "_1", 5, ticks) {
            { at = c; }
            @Override void tick() { if (beat(0, 20)) { sound(by, at, SoundEvents.SLIME_JUMP, 1.4f, 1); for (var e : foes()) { blow(by, e, 4 * power, Element.NONE); if (e.isAlive()) toss(e, 0, Uniques.boss(e) ? .2 : .75, 0); } } }
        });
        return true;
    }
    private static boolean airbag(ServerPlayer p, double power) {
        Rule.start(new Rule(p, PAD + "_2", 0, 30 * 20) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (who != by || done || e.getAmount() < 6) return;
                done = true; e.setAmount(e.getAmount() * .15f); fx(by, by.position(), SpellFx.WARD, PINK, 3, 12, 0, Vfx.Theme.WIND); sound(by, by.position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1.6f, .7f);
                Laws.later(by, 1, () -> strike(by, by.position(), 5, 9 * power, Element.NONE, o -> away(o, by.position(), 1.3, .4)));
            }
        });
        return say(p, "The next hard blow or fall meets an airbag");
    }
    private static boolean trampoline(ServerPlayer p, double power) {
        var all = Laws.company(p, 8); int ticks = Uniques.ticks(20, power);
        for (var e : all) { var v = e instanceof ServerPlayer o ? o.getKnownMovement() : e.getDeltaMovement(); fling(e, v.x * 2, 1.3, v.z * 2); Rule.lend(e, Attributes.BOUNCINESS, "trampoline", .85, AttributeModifier.Operation.ADD_VALUE, ticks); }
        fx(p, p.position(), SpellFx.RING, PINK, 6, 16, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.SLIME_JUMP, 1.8f, .6f);
        Rule.start(new Rule(p, PAD + "_3", 0, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (falls(e) && all.contains(who)) e.setCanceled(true); } });
        return true;
    }
    private static boolean pillowFight(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.IMBUE, PINK, 1.6, 40, 0, Vfx.Theme.WIND);
        Rule.start(new Rule(p, PAD + "_4", 0, Uniques.ticks(12, power)) {
            private boolean busy;
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) {
                if (busy || from != by || !foe(by, who) || !beat(0, 5)) return;
                sound(by, who.position(), SoundEvents.WOOL_HIT, 1.6f, .7f); Laws.puff(who, ParticleTypes.CLOUD, 8);
                Laws.later(by, 1, () -> { if (!Laws.gone(who, by)) away(who, by.position(), Uniques.boss(who) ? .4 : 1.7, .5); });
                Laws.later(by, 16, () -> { if (Laws.gone(who, by) || quiet(who)) return; busy = true; try { blow(by, who, 6 * power, Element.NONE); fx(by, who.position(), SpellFx.FRACTURE, PINK, 1.6, 16, 0, Vfx.Theme.EARTH); } finally { busy = false; } });
            }
        });
        return say(p, "Feathers everywhere: your blows send them flying");
    }
    private static boolean softSpot(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(13, power); fx(p, p.position(), SpellFx.DOME, PINK, 12, ticks, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.SLIME_BLOCK_PLACE, 2, .5f);
        strike(p, p.position(), 12, 10 * power, Element.NONE, e -> away(e, p.position(), 1, .4));
        Rule.start(new Rule(p, PAD + "_5", 12, ticks) {
            private boolean back;
            { follows = true; }
            @Override void tick() { if (beat(0, 20)) fx(by, at, SpellFx.FIELD, PINK, r, 24, 0, Vfx.Theme.WIND); }
            @Override void soak(LivingDamageEvent.Pre e, LivingEntity who, LivingEntity from) {
                if (back || !in(who) || foe(by, who)) return;
                float half = e.getNewDamage() / 2; e.setNewDamage(half);
                if (from == null || !foe(by, from)) return;
                Laws.later(by, 1, () -> { if (Laws.gone(from, by) || quiet(from)) return; back = true; try { from.damageCooldownTime = 0; Might.exact(() -> from.hurtServer(level, by.damageSources().indirectMagic(by, by), half)); if (from.isAlive() && from.distanceTo(who) < 5) away(from, who.position(), Uniques.boss(from) ? .2 : .9, .25); } finally { back = false; } });
            }
        });
        return true;
    }

    // ---- Weightless World ----

    private static boolean balloon(ServerPlayer p, double power) {
        var t = pick(p, 24);
        if (t == null) return nobody(p);
        sound(p, t.position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1.4f, 1.4f); fx(p, middle(t), SpellFx.SPHERE, PINK, 1, 50, 0, Vfx.Theme.WIND);
        if (!Uniques.boss(t)) effect(t, MobEffects.LEVITATION, 2.5, 4);
        Laws.later(p, 50, () -> { if (Laws.gone(t, p) || Rule.quiet(t)) return; t.removeEffect(MobEffects.LEVITATION); sound(p, t.position(), SoundEvents.CHICKEN_EGG, 2, .6f); fx(p, middle(t), SpellFx.SHATTER, PINK, 2, 14, 0, Vfx.Theme.WIND); blow(p, t, 17 * power, Element.WIND); if (t.isAlive()) toss(t, 0, -1.2, 0); });
        return true;
    }
    private static boolean moonWalk(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(15, power); fx(p, p.position(), SpellFx.FIELD, SKY, 14, ticks, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BEACON_AMBIENT, 2, 1.8f);
        Rule.start(new Rule(p, FLOAT + "_2", 14, ticks) {
            { tick(); }
            @Override void tick() { for (var e : everyone()) if (!Uniques.boss(e)) { Rule.part(e, Attributes.GRAVITY, "moon", -.75, 8); Rule.part(e, Attributes.JUMP_STRENGTH, "moon", .4, 8); } }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (falls(e) && in(who)) e.setCanceled(true); }
        });
        Laws.tell(p.level(), p.position(), 16, "Small steps for you: everything here weighs a quarter"); return true;
    }
    private static boolean rubberWorld(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.FIELD, PINK, 13, ticks, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.SLIME_BLOCK_PLACE, 2, 1.2f);
        Rule.start(new Rule(p, FLOAT + "_3", 13, ticks) {
            { tick(); }
            @Override void tick() { for (var e : everyone()) Rule.lend(e, Attributes.BOUNCINESS, "rubber", .8, AttributeModifier.Operation.ADD_VALUE, 8); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (!in(who)) return; if (falls(e)) { e.setCanceled(true); return; }
                if (from == null) return;
                e.setAmount(e.getAmount() * .5f); if (from.distanceTo(who) > 5) return;
                Laws.later(by, 1, () -> { if (who.isAlive() && from.isAlive()) { away(who, from.position(), Uniques.boss(who) ? .2 : 1.1, .4); away(from, who.position(), Uniques.boss(from) ? .2 : 1.1, .4); } });
            }
        });
        Laws.tell(p.level(), p.position(), 15, "Everyone is made of rubber: half damage, and both fly apart"); return true;
    }
    private static boolean cloudNine(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); var all = Laws.company(p, 8); fx(p, p.position().add(0, 1, 0), SpellFx.CLOUD, 0xffffff, 6, 50, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BREEZE_JUMP, 1.6f, 1.2f);
        for (var e : all) { effect(e, MobEffects.SLOW_FALLING, ticks / 20.0, 1); fling(e, 0, 1.15, 0); }
        Rule.start(new Rule(p, FLOAT + "_4", 0, ticks) { @Override void tick() { if (beat(0, 20)) for (var e : all) if (e.isAlive() && e.level() == level && !e.onGround()) { e.heal((float) (2 * power)); Laws.puff(e, ParticleTypes.CLOUD, 2); } } });
        return true;
    }
    private static boolean weightless(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(9, power); fx(p, p.position(), SpellFx.DOME, SKY, 14, ticks, 0, Vfx.Theme.WIND); fx(p, p.position(), SpellFx.FIELD, SKY, 14, ticks, 0, Vfx.Theme.WIND); fx(p, p.position(), SpellFx.VORTEX, SKY, 14, 60, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BEACON_POWER_SELECT, 2, 1.8f);
        Rule.start(new Rule(p, FLOAT + "_5", 14, ticks) {
            private final Set<UUID> up = new HashSet<>();
            { lift(); }
            private void lift() { for (var e : everyone()) { if (Uniques.boss(e)) continue; Rule.part(e, Attributes.GRAVITY, "float", -.97, 8); if (e.onGround() && beatOf(e)) { e.setDeltaMovement(e.getDeltaMovement().x, .28, e.getDeltaMovement().z); Weight.moved(e); } } }
            private boolean beatOf(LivingEntity e) { return e != by && up.add(e.getUUID()); }
            @Override void tick() { lift(); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (!in(who)) return; if (falls(e)) e.setCanceled(true); else if (from != null) e.setAmount(e.getAmount() * .4f); }
            @Override void end(boolean over) {
                for (var e : everyone()) Rule.back(e, "float");
                if (!over) return;
                fx(by, at, SpellFx.FRACTURE, SKY, 14, 40, 0, Vfx.Theme.EARTH); shake(by, at, 40, 2.2, 16); sound(by, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 2, .6f); by.fallDistance = 0; effect(by, MobEffects.SLOW_FALLING, 3, 1);
                for (var e : foes()) { if (e.isAlive()) toss(e, 0, -1.8, 0); blow(by, e, 28 * power, Element.WIND); }
            }
        });
        Laws.tell(p.level(), p.position(), 18, "Nothing weighs anything, and no blow has weight. Until it all comes down"); return true;
    }

    // ---- Breath of Peace ----

    private static boolean exhale(ServerPlayer p, double power) {
        for (var e : Laws.company(p, 10)) { e.heal((float) (6 * power)); e.setAirSupply(e.getMaxAirSupply()); }
        strike(p, p.position(), 8, 7 * power, Element.WIND, e -> away(e, p.position(), 1, .3)); fx(p, p.position(), SpellFx.RING, MINT, 10, 20, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BREEZE_INHALE, 1.4f, .8f); return true;
    }
    private static boolean bigLungs(ServerPlayer p, double power) {
        for (var e : Laws.company(p, 12)) { effect(e, MobEffects.WATER_BREATHING, 300, 1); effect(e, MobEffects.DOLPHINS_GRACE, 60, 1); e.removeEffect(MobEffects.POISON); e.setAirSupply(e.getMaxAirSupply()); fx(p, e.position(), SpellFx.MEND, MINT, 1.2, 24, 0, Vfx.Theme.HEALING); }
        sound(p, p.position(), SoundEvents.PLAYER_BREATH, 1.6f, .7f); return say(p, "Five minutes of breath under water");
    }
    private static boolean yawn(ServerPlayer p, double power) {
        var all = Rule.foes(p, p.position(), 11);
        if (all.isEmpty()) return Uniques.refuse(p, "Nobody here to make sleepy");
        int ticks = Uniques.ticks(6, power); fx(p, p.position(), SpellFx.FADE, MINT, 9, 40, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.CAT_PURREOW_BABY.value(), 2, .5f);
        for (var e : all) if (Uniques.boss(e)) slow(e, ticks, 1); else { Laws.hold(e, ticks); if (e instanceof Mob m) Uniques.forget(m); }
        Rule.start(new Rule(p, PEACE + "_3", 0, ticks) {
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (all.contains(who)) Laws.unhold(who); }
            @Override void tick() { if (beat(0, 20)) for (var e : all) if (e.isAlive() && e.hasEffect(Status.PARALYSIS)) level.sendParticles(ParticleTypes.NOTE, e.getX(), e.getY() + e.getBbHeight() + .4, e.getZ(), 1, .2, .1, .2, 0); }
        });
        return say(p, s(all.size(), "foe", "foes") + " can't keep their eyes open");
    }
    private static boolean countToTen(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.ZONE, MINT, 2, 60, 0, Vfx.Theme.WIND);
        Rule.start(new Rule(p, PEACE + "_4", 0, 201) {
            private int n;
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (from != null && (who == by || from == by)) { done = true; say(by, "You lost count at " + n); } }
            @Override void tick() { if (done || !beat(0, 20)) return; n++; by.heal((float) (by.getMaxHealth() * .06 * power)); stamina(by, 5); say(by, n + "..."); if (n == 10) { strip(by, false); done = true; say(by, "Ten. All good"); } }
        });
        return true;
    }
    private static boolean peace(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.DOME, MINT, 13, ticks, 0, Vfx.Theme.WIND); sound(p, p.position(), SoundEvents.BELL_RESONATE, 1.6f, 1.2f);
        strike(p, p.position(), 13, 10 * power, Element.WIND);
        Rule.start(new Rule(p, PEACE + "_5", 13, ticks) {
            private final Set<UUID> angry = new HashSet<>();
            { calm(); }
            private boolean calmed(LivingEntity e) { return e instanceof Mob m && !Uniques.boss(m) && !angry.contains(m.getUUID()) && foe(by, m) && in(m); }
            private void calm() { for (var e : everyone()) if (calmed(e) && ((Mob) e).getTarget() != null) Uniques.forget((Mob) e); }
            @Override void target(LivingChangeTargetEvent e) { if (calmed(e.getEntity())) e.setCanceled(true); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from != null && calmed(from) && !foe(by, who)) e.setCanceled(true); }
            @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (from != null && !foe(by, from)) angry.add(who.getUUID()); }
            @Override void tick() { if (!beat(0, 20)) return; calm(); for (var e : friends()) e.heal((float) (2 * power)); fx(by, at, SpellFx.FIELD, MINT, r, 24, 0, Vfx.Theme.WIND); }
        });
        return say(p, "Peace, as long as nobody on your side breaks it");
    }

    // ---- Bountiful Harvest ----

    private static boolean foodFight(ServerPlayer p, double power) {
        var t = pick(p, 22);
        if (t == null) return nobody(p);
        fx(p, middle(t), SpellFx.SHATTER, 0xffe0b0, 1.6, 16, 0, Vfx.Theme.EARTH); sound(p, t.position(), SoundEvents.SLIME_BLOCK_BREAK, 1.6f, .8f); blow(p, t, 13 * power, Element.NONE);
        if (t.isAlive()) { slow(t, 60, 1); blind(t, 2); } p.getFoodData().eat(2, .5f); return true;
    }
    private static boolean secondHelping(ServerPlayer p, double power) {
        for (var e : Laws.company(p, 12)) { e.heal((float) (5 * power)); effect(e, MobEffects.HEALTH_BOOST, 180, 1); if (e instanceof ServerPlayer o) o.getFoodData().eat(10, .8f); fx(p, e.position(), SpellFx.MEND, LEAF, 1.6, 30, 0, Vfx.Theme.HEALING); }
        sound(p, p.position(), SoundEvents.PLAYER_BURP, 1.4f, .8f); return say(p, "Everybody is full, with 2 extra hearts for 3 minutes");
    }
    /** Ripe crops nearby are brought in and sown again. One seed of each goes back into the ground. */
    private static boolean harvestHome(ServerPlayer p, double power) {
        var l = p.level(); int n = 0;
        if (p.mayBuild()) for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-9, -3, -9), p.blockPosition().offset(9, 3, 9))) {
            if (n >= 96 || !eternia.world.Loaded.at(l, q)) continue;
            var s = l.getBlockState(q); if (!(s.getBlock() instanceof net.minecraft.world.level.block.CropBlock c) || !c.isMaxAge(s) || !l.mayInteract(p, q)) continue;
            var at = q.immutable(); if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.block.BreakBlockEvent(l, at, s, p)).isCanceled()) continue;
            var seed = s.getCloneItemStack(l, at, false); boolean sown = false;
            for (var d : Block.getDrops(s, l, at, null, p, p.getMainHandItem())) { if (!sown && d.is(seed.getItem())) { d.shrink(1); sown = true; } if (!d.isEmpty()) p.getInventory().placeItemBackInInventory(d, net.minecraft.util.Prediction.SERVER_ONLY); }
            l.setBlock(at, sown ? c.getStateForAge(0) : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); n++;
        }
        if (n == 0) return Uniques.refuse(p, "No ripe crops within 9 blocks");
        fx(p, p.position(), SpellFx.FIELD, LEAF, 9, 40, 0, Vfx.Theme.HEALING); sound(p, p.position(), SoundEvents.CROP_BREAK, 2, .8f); return say(p, s(n, "crop", "crops") + " brought in, and sown again");
    }
    private static boolean leftovers(ServerPlayer p, double power) {
        fx(p, p.position(), SpellFx.IMBUE, LEAF, 1.4, 40, 0, Vfx.Theme.HEALING);
        Rule.start(new Rule(p, FEAST + "_4", 16, 90 * 20) {
            { follows = true; }
            @Override void dies(LivingDeathEvent e) {
                if (e.getSource().getEntity() != by || !foe(by, e.getEntity())) return;
                for (var o : friends()) { o.heal((float) (3 * power)); stamina(o, 6); if (o instanceof ServerPlayer f) f.getFoodData().eat(3, .6f); Laws.puff(o, ParticleTypes.HEART, 2); }
            }
        });
        return say(p, "Every foe you bring down feeds your friends");
    }
    private static boolean feast(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(14, power); fx(p, p.position(), SpellFx.FIELD, LEAF, 13, ticks, 0, Vfx.Theme.HEALING); sound(p, p.position(), SoundEvents.BONE_MEAL_USE, 2, .7f); if (p.mayBuild()) eternia.world.Cataclysm.grow(p, 10, 24);
        Rule.start(new Rule(p, FEAST + "_5", 13, ticks) {
            { follows = true; }
            @Override void tick() {
                if (!beat(0, 20)) return;
                double taken = 0;
                for (var e : foes()) { float was = e.getHealth(); blow(by, e, 5 * power, Element.EARTH); taken += Math.max(0, was - Math.max(0, e.getHealth())); fx(by, e.position(), SpellFx.BIND, LEAF, 1.2, 18, 0, Vfx.Theme.HEALING); }
                var mine = friends(); if (mine.isEmpty()) return;
                for (var e : mine) { e.heal((float) Math.min(4, .5 + taken * .4 / mine.size())); stamina(e, 2); if (e instanceof ServerPlayer o && now() % 60 < 20) o.getFoodData().eat(1, .5f); }
            }
        });
        return true;
    }
}
