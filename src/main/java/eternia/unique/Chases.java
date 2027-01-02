package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Vfx.Theme;
import eternia.progress.Might;
import eternia.vfx.SpellFx;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import eternia.power.Vfx;

/** Tag, You're It (nobody gets away from you) and Inevitable (some things are only a matter of time, for everyone). */
final class Chases {
    private Chases() {}
    static final String TAG = "path_mark_mythic", FATE = "path_mark_transcendent";
    private static final int RED = 0xff5a4a, BLOOD = 0xd02a3a;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, TAG, Theme.PHYSICAL, Chases::tag, Chases::takeBacks, Chases::fanMail, Chases::trophy, Chases::openSeason);
        put(out, FATE, Theme.DARK, Chases::saveTheDate, Chases::wanted, Chases::potato, Chases::payLater, Chases::inevitable);
    }

    // ---- Branded Pursuit ----

    /** Those you are after. One foe from the first skill, or all those of Open Season. */
    private static final class Tagged extends Rule {
        final Map<UUID, LivingEntity> who = new LinkedHashMap<>();
        Tagged(ServerPlayer p, int ticks) { super(p, TAG + "_1", 0, ticks); }
        @Override void tick() {
            who.values().removeIf(e -> e.isRemoved() || e.level() != level);
            if (who.isEmpty()) { done = true; return; }
            if (!beat(0, 20)) return;
            for (var e : who.values()) effect(e, MobEffects.GLOWING, 1.6, 1);
            if (who.size() == 1) { var e = who.values().iterator().next(); if (e.distanceTo(by) > 12) say(by, Laws.name(e) + ": " + Math.round(e.distanceTo(by)) + " blocks " + way(by, e)); }
        }
        @Override void incoming(LivingIncomingDamageEvent e, LivingEntity v, LivingEntity from) { if (from == by && who.containsKey(v.getUUID())) e.setAmount(e.getAmount() * 1.2f); }
        @Override void dies(LivingDeathEvent e) {
            if (who.remove(e.getEntity().getUUID()) == null || !holds(by, TAG + "_5")) return;
            by.heal(6); effect(by, MobEffects.SPEED, 5, 2); fx(by, by.position(), SpellFx.MEND, RED, 1.4, 20, 0, Vfx.Theme.PHYSICAL);
        }
    }
    private static String way(ServerPlayer p, LivingEntity e) {
        double a = Math.toDegrees(Math.atan2(e.getX() - p.getX(), -(e.getZ() - p.getZ())));
        return List.of("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west").get(Math.floorMod((int) Math.round(a / 45), 8));
    }
    private static LivingEntity mark(ServerPlayer p) { var t = Rule.of(p, Tagged.class); return t == null ? null : t.who.values().stream().filter(LivingEntity::isAlive).min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null); }
    private static boolean tag(ServerPlayer p, double power) {
        var t = pick(p, 40);
        if (t == null) return nobody(p);
        Rule.start(new Tagged(p, Uniques.ticks(60, power))).who.put(t.getUUID(), t);
        fx(p, t.position(), SpellFx.MARK, RED, 1.6, 40, 0, Vfx.Theme.PHYSICAL); sound(p, t.position(), SoundEvents.ARROW_HIT_PLAYER, 1, .7f); return true;
    }
    private static boolean takeBacks(ServerPlayer p, double power) {
        var t = mark(p);
        if (t == null) return Uniques.refuse(p, "Tag someone first");
        if (t.distanceTo(p) > 48) return Uniques.refuse(p, "Your mark is more than 48 blocks away");
        var d = t.position().subtract(p.position()); double far = d.horizontalDistance();
        p.setDeltaMovement(d.x * .13, Math.min(1.3, .35 + far * .022 + Math.max(0, d.y) * .05), d.z * .13); Weight.moved(p); p.fallDistance = 0;
        fx(p, p.position(), SpellFx.RUSH, RED, 1.6, 16, 0, Vfx.Theme.PHYSICAL); sound(p, p.position(), SoundEvents.RAVAGER_ROAR, .8f, 1.6f);
        Rule.start(new Rule(p, TAG + "_2", 0, 80) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == by && e.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)) e.setCanceled(true); }
            @Override void tick() {
                if (age() < 3 || !t.isAlive() || t.distanceTo(by) > 3.5) return;
                done = true; blow(by, t, 12 * power, Element.NONE); slow(t, 60, 2); by.setDeltaMovement(Vec3.ZERO); Weight.moved(by); fx(by, middle(t), SpellFx.STRIKE, RED, 1.6, 12, 0, Vfx.Theme.PHYSICAL);
            }
        });
        return true;
    }
    private static boolean fanMail(ServerPlayer p, double power) {
        Rule.start(new Rule(p, TAG + "_3", 0, Uniques.ticks(20, power)) {
            @Override void tick() {
                for (var shot : Laws.shots(level, by.position(), 56)) {
                    if (shot.getOwner() != by || shot instanceof AbstractArrow a && a.onGround()) continue;
                    var v = shot.getDeltaMovement(); double speed = v.length();
                    if (speed < .2) continue;
                    var t = mark(by); if (t == null || t.distanceTo(shot) > 48) t = Rule.foes(by, shot.position(), 12).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(shot))).orElse(null);
                    if (t == null) continue;
                    var to = middle(t).subtract(shot.position()).normalize(); shot.setDeltaMovement(v.normalize().scale(.65).add(to.scale(.35)).normalize().scale(speed)); shot.needsSync = true;
                }
            }
        });
        return say(p, "Everything you shoot finds its way");
    }
    private static boolean trophy(ServerPlayer p, double power) {
        Rule.start(new Rule(p, TAG + "_4", 0, 90 * 20) {
            @Override void drops(LivingDropsEvent e) {
                var t = Rule.of(by, Tagged.class); var v = e.getEntity();
                if (v instanceof ServerPlayer || !(e.getSource().getEntity() == by) || !(t != null && t.who.containsKey(v.getUUID()) || last.remove(v.getUUID()))) return;
                var more = new ArrayList<ItemEntity>();
                for (var d : e.getDrops()) if (eternia.hunt.Parts.is(d.getItem())) more.add(new ItemEntity(level, d.getX(), d.getY(), d.getZ(), d.getItem().copyWithCount(1)));
                if (more.isEmpty()) return;
                e.getDrops().addAll(more); done = true; say(by, "A trophy! " + s(more.size(), "extra part", "extra parts"));
            }
            /** The mark is taken off a creature the moment it dies, just before it drops anything. */
            final Set<UUID> last = new HashSet<>();
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { var t = Rule.of(by, Tagged.class); if (from == by && t != null && t.who.containsKey(who.getUUID())) last.add(who.getUUID()); }
        });
        fx(p, p.position(), SpellFx.IMBUE, RED, 1.6, 40, 0, Vfx.Theme.PHYSICAL); return say(p, "The next mark you bring down gives one more of every part");
    }
    private static boolean openSeason(ServerPlayer p, double power) {
        var all = Rule.foes(p, p.position(), 20).stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).limit(8).toList();
        if (all.isEmpty()) return Uniques.refuse(p, "Nobody here to hunt");
        int ticks = Uniques.ticks(20, power); var t = Rule.start(new Tagged(p, ticks));
        Rule.start(new Rule(p, TAG + "_5", 0, ticks) {});
        for (var e : all) { t.who.put(e.getUUID(), e); blow(p, e, 10 * power, Element.NONE); fx(p, e.position(), SpellFx.MARK, RED, 1.6, 40, 0, Vfx.Theme.PHYSICAL); }
        sound(p, p.position(), SoundEvents.RAID_HORN.value(), 24, 1); return true;
    }

    // ---- Inevitable Hunt ----

    private static boolean saveTheDate(ServerPlayer p, double power) {
        var t = pick(p, 24);
        if (t == null) return nobody(p);
        fx(p, t.position().add(0, t.getBbHeight() + .4, 0), SpellFx.MARK, BLOOD, 1, 100, 0, Vfx.Theme.PHYSICAL); sound(p, t.position(), SoundEvents.BELL_BLOCK, 1.4f, .5f);
        if (t instanceof ServerPlayer o) say(o, "You have a date in 5 seconds");
        Laws.later(p, 100, () -> { if (t.isAlive() && t.level() == p.level() && !Rule.quiet(t)) { fx(p, t.position(), SpellFx.STRIKE, BLOOD, 2, 14, 0, Vfx.Theme.PHYSICAL); sound(p, t.position(), SoundEvents.WITHER_HURT, 1, .6f); blow(p, t, 25 * power, Element.DARKNESS); } });
        return true;
    }
    private static boolean wanted(ServerPlayer p, double power) {
        var t = pick(p, 24);
        if (t == null) return nobody(p);
        fx(p, t.position(), SpellFx.MARK, 0xffce71, 2, 60, 0, Vfx.Theme.LIGHT); sound(p, t.position(), SoundEvents.RAID_HORN.value(), 16, 1.4f);
        Rule.start(new Rule(p, FATE + "_2", 16, Uniques.ticks(12, power)) {
            final Set<Mob> hired = new HashSet<>();
            @Override void tick() {
                if (!t.isAlive() || t.level() != level) { done = true; return; }
                at = t.position();
                if (!beat(0, 10)) return;
                effect(t, MobEffects.GLOWING, 1, 1);
                for (var e : everyone()) if (e instanceof Mob m && m != t && Workers.fights(m) && !Uniques.boss(m)) { hired.add(m); if (m.getTarget() != t) Uniques.hunt(m, t); }
            }
            @Override void end(boolean over) { for (var m : hired) if (m.isAlive() && m.getTarget() == t) Uniques.forget(m); }
        });
        return true;
    }
    static final class Potato extends Rule {
        LivingEntity it; long since;
        Potato(ServerPlayer p, LivingEntity first, int ticks) { super(p, FATE + "_3", 14, ticks); pass(first); }
        private void pass(LivingEntity to) {
            it = to; since = now(); Laws.tell(level, at, r + 4, to == by ? by.getName().getString() + " has the hot potato!" : Laws.name(to) + " has the hot potato!");
            sound(by, to.position(), SoundEvents.ITEM_PICKUP, 1.4f, .6f);
        }
        @Override void tick() {
            if (!it.isAlive() || it.level() != level) { var next = everyone().stream().filter(e -> e == by || foe(by, e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(it))).orElse(null); if (next == null) { done = true; it = null; return; } pass(next); }
            if (level.getGameTime() % 5 == 0) level.sendParticles(ParticleTypes.FLAME, it.getX(), it.getY() + it.getBbHeight() + .5, it.getZ(), 5, .15, .15, .15, .01);
        }
        @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (who == it && from != null) e.setAmount(e.getAmount() * 1.4f); }
        /** Whoever has it and lands a blow is rid of it. Half a second later at the earliest, or it would bounce in one exchange. */
        @Override void dealt(LivingDamageEvent.Post e, LivingEntity who, LivingEntity from) { if (from != null && from == it && who.isAlive() && now() - since >= 10 && (who == by || foe(by, who))) pass(who); }
        @Override void end(boolean over) {
            if (!over || it == null || !it.isAlive()) return;
            fx(by, it.position(), SpellFx.FLAME, 0xff7a24, 3, 20, 0, Vfx.Theme.FIRE); sound(by, it.position(), SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 1.2f);
            if (it == by) price(by, 14); else blow(by, it, 26, Element.FIRE);
        }
    }
    private static boolean potato(ServerPlayer p, double power) {
        var t = pick(p, 14); if (t == null) t = Rule.foes(p, p.position(), 14).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
        if (t == null) return Uniques.refuse(p, "Nobody to play with");
        Rule.start(new Potato(p, t, Uniques.ticks(12, power))); return true;
    }
    private static final class Tab extends Rule {
        final Map<UUID, LivingEntity> who = new HashMap<>(); final Map<UUID, Float> owed = new HashMap<>();
        private boolean paying;
        Tab(ServerPlayer p, int ticks) { super(p, FATE + "_4", 13, ticks); }
        @Override void soak(LivingDamageEvent.Pre e, LivingEntity v, LivingEntity from) {
            if (paying || !in(v)) return;
            who.put(v.getUUID(), v); owed.merge(v.getUUID(), e.getNewDamage(), Float::sum); e.setNewDamage(0); Laws.puff(v, ParticleTypes.ENCHANTED_HIT, 5);
        }
        @Override void end(boolean over) {
            paying = true; fx(by, at, SpellFx.RING, BLOOD, r, 14, 0, Vfx.Theme.PHYSICAL); sound(by, at, SoundEvents.BELL_RESONATE, 1.6f, .6f);
            owed.forEach((id, n) -> {
                var v = who.get(id);
                if (!v.isAlive() || v.level() != level) return;
                v.damageCooldownTime = 0;
                // Armour has had its say already. A foe's own bill is what the caster is thanked for.
                Might.exact(() -> v.hurtServer(level, v != by && foe(by, v) ? by.damageSources().indirectMagic(by, by) : v.damageSources().magic(), n * .85f));
                v.damageCooldownTime = 0; fx(by, v.position(), SpellFx.STRIKE, BLOOD, 1.6, 12, 0, Vfx.Theme.PHYSICAL);
            });
        }
    }
    private static boolean payLater(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(7, power); fx(p, p.position(), SpellFx.FIELD, BLOOD, 13, ticks, 0, Vfx.Theme.PHYSICAL);
        Rule.start(new Tab(p, ticks)); Laws.tell(p.level(), p.position(), 15, "Nothing hurts yet. It all goes on the tab"); return true;
    }
    private static boolean inevitable(ServerPlayer p, double power) {
        var all = Rule.foes(p, p.position(), 16);
        if (all.isEmpty()) return Uniques.refuse(p, "Nobody here has a date with you");
        sound(p, p.position(), SoundEvents.BELL_BLOCK, 3, .4f); Laws.tell(p.level(), p.position(), 20, "It is only a matter of time. 8 seconds");
        for (var e : all) fx(p, e.position().add(0, e.getBbHeight() + .4, 0), SpellFx.MARK, BLOOD, 1.2, 160, 0, Vfx.Theme.PHYSICAL);
        Rule.start(new Rule(p, FATE + "_5", 0, 160) {
            @Override void tick() { if (beat(0, 20)) sound(by, by.position(), SoundEvents.NOTE_BLOCK_HAT.value(), 2, age() > 100 ? 1.4f : .8f); }
            @Override void end(boolean over) {
                if (!over) return;
                boolean fell = false;
                for (var e : all) {
                    if (!e.isAlive()) { fell = true; continue; }
                    if (e.level() != level || quiet(e)) continue;
                    fx(by, e.position(), SpellFx.STRIKE, BLOOD, 2.4, 14, 0, Vfx.Theme.PHYSICAL); blow(by, e, Math.max(12, Math.min(34, e.getMaxHealth() * .35)) * power, Element.DARKNESS); fell |= !e.isAlive();
                }
                if (!fell) { price(by, by.getMaxHealth() * .3); say(by, "Nobody kept the date, so you did"); }
            }
        });
        return true;
    }
}
