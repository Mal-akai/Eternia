package eternia.unique;

import static eternia.unique.Cataclysms.*;
import static eternia.unique.LastLaws.*;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.power.Stats;
import eternia.power.Vfx.Theme;
import eternia.vfx.SpellFx;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import eternia.power.Vfx;

/** Fun Size (nobody is big near it) and Event Horizon (everything falls in). */
final class Sizes {
    private Sizes() {}
    static final String TINY = "path_shrink_transcendent", HOLE = "path_absorb_transcendent";
    private static final int VIOLET = 0xc7a8ff, VOID = 0x8a6cff;
    static final double CAP = 10;

    static void skills(Map<String, Uniques.Skill> out) {
        put(out, TINY, Theme.SPACE, Sizes::funSize, Sizes::pocket, Sizes::noBigDeal, Sizes::squish, Sizes::nothing);
        put(out, HOLE, Theme.GRAVITY, Sizes::gulp, Sizes::bottomless, Sizes::vacuum, Sizes::dibs, Sizes::horizon);
    }

    // ---- Fun Size ----

    static boolean small(LivingEntity e) { return Rule.lent(e, Attributes.SCALE, "tiny") < 0; }
    /** The mighty keep their size: their bodies are part of how they fight. */
    private static void shrink(LivingEntity e, double to, int ticks) { if (!Uniques.boss(e)) Rule.part(e, Attributes.SCALE, "tiny", to - 1, ticks); }
    private static void cap(LivingIncomingDamageEvent e) { if (e.getAmount() > CAP) e.setAmount((float) CAP); }

    private static boolean funSize(ServerPlayer p, double power) {
        var t = pick(p, 24);
        if (t == null) return nobody(p);
        double less = Uniques.boss(t) ? .8 : .6; int ticks = Uniques.ticks(10, power);
        shrink(t, .3, ticks); fx(p, t.position(), SpellFx.SHATTER, VIOLET, 2, 24, 0, Vfx.Theme.GRAVITY); sound(p, t.position(), SoundEvents.PUFFER_FISH_BLOW_OUT, 1.2f, 1.7f);
        Rule.start(new Rule(p, TINY + "_1", 0, ticks) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (from == t) e.setAmount((float) (e.getAmount() * less)); }
        });
        return true;
    }
    private static boolean pocket(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(15, power);
        for (var e : Laws.company(p, 8)) {
            shrink(e, .35, ticks); Rule.lend(e, Stats.DODGE, "pocket", 30, AttributeModifier.Operation.ADD_VALUE, ticks);
            fx(p, e.position(), SpellFx.WARD, VIOLET, 1.2, 24, 0, Vfx.Theme.GRAVITY);
        }
        sound(p, p.position(), SoundEvents.PUFFER_FISH_BLOW_OUT, 1, 2); return true;
    }
    private static boolean noBigDeal(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power);
        fx(p, p.position(), SpellFx.FIELD, VIOLET, 12, ticks, 0, Vfx.Theme.GRAVITY);
        Rule.start(new Rule(p, TINY + "_3", 12, ticks) { @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (in(who)) cap(e); } });
        Laws.tell(p.level(), p.position(), 14, "No blow here can do more than " + (int) CAP + " damage"); return true;
    }
    private static boolean squish(ServerPlayer p, double power) {
        var at = spot(p, 24);
        fx(p, at, SpellFx.PILLAR, VIOLET, 3, 14, 8, Vfx.Theme.GRAVITY); fx(p, at, SpellFx.FRACTURE, VIOLET, 5, 24, 0, Vfx.Theme.GRAVITY); sound(p, at, SoundEvents.SLIME_BLOCK_BREAK, 1.6f, .5f); shake(p, at, 20, 1, 10);
        for (var e : Rule.foes(p, at, 5)) { blow(p, e, (small(e) ? 26 : 13) * power, Element.SPACE); if (e.isAlive()) slow(e, 40, 2); }
        return true;
    }
    private static boolean nothing(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power);
        fx(p, p.position(), SpellFx.DOME, VIOLET, 14, ticks, 0, Vfx.Theme.GRAVITY); sound(p, p.position(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.5f, 1.6f);
        Laws.tell(p.level(), p.position(), 18, "Everyone is tiny! No blow does more than " + (int) CAP + ", until everything grows back");
        Rule.start(new Rule(p, TINY + "_5", 14, ticks) {
            { tick(); }
            @Override void tick() { for (var e : everyone()) shrink(e, .25, 15); }
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) { if (in(who)) cap(e); }
            @Override void end(boolean over) {
                if (!over) return;
                fx(by, at, SpellFx.FLASH, 0xffffff, 6, 8, 0, Vfx.Theme.GRAVITY); fx(by, at, SpellFx.RING, VIOLET, 14, 16, 0, Vfx.Theme.GRAVITY); shake(by, at, 30, 1.6, 14); sound(by, at, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 1.3f);
                for (var e : foes()) { blow(by, e, 24 * power, Element.SPACE); if (e.isAlive()) away(e, at, 1.1, .6); }
            }
        });
        return true;
    }

    // ---- Event Horizon ----

    private static void swirl(ServerPlayer p, Vec3 at, double r, int life) { fx(p, at.add(0, .2, 0), SpellFx.VORTEX, VOID, r, life, 0, Vfx.Theme.GRAVITY); }

    private static boolean gulp(ServerPlayer p, double power) {
        int n = 0;
        for (var shot : Laws.shots(p.level(), p.position(), 12)) if (shot.getOwner() != p) { shot.discard(); n++; }
        for (var e : Laws.company(p, 12)) if (e.isOnFire()) { e.clearFire(); n++; }
        var hit = strike(p, p.position(), 8, 8 * power, Element.DARKNESS);
        p.heal((float) Math.min(12, 2 * (n + hit.size()) * power));
        swirl(p, p.position(), 8, 24); sound(p, p.position(), SoundEvents.GENERIC_DRINK.value(), 1.6f, .5f);
        return n + hit.size() > 0 || Uniques.refuse(p, "Nothing here to swallow");
    }
    private static boolean bottomless(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power); fx(p, p.position(), SpellFx.AURA, VOID, 2, ticks, 0, Vfx.Theme.GRAVITY);
        Rule.start(new Rule(p, HOLE + "_2", 0, ticks) {
            @Override void incoming(LivingIncomingDamageEvent e, LivingEntity who, LivingEntity from) {
                if (who != by || from == null || !Hit.read(e.getSource()).magical() && !e.getSource().is(net.neoforged.neoforge.common.Tags.DamageTypes.IS_MAGIC)) return;
                float half = e.getAmount() / 2; e.setAmount(half);
                eternia.artisans.PlayerPoints.restoreStamina(by, Math.round(half * 2)); Laws.puff(by, net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, 10);
            }
        });
        return true;
    }
    private static boolean vacuum(ServerPlayer p, double power) {
        var l = p.level(); int things = 0;
        for (var i : l.getEntitiesOfClass(ItemEntity.class, new AABB(p.position(), p.position()).inflate(20), i -> !i.isRemoved())) { i.setNoPickUpDelay(); i.teleportTo(p.getX(), p.getY() + .3, p.getZ()); things++; }
        for (var o : l.getEntitiesOfClass(ExperienceOrb.class, new AABB(p.position(), p.position()).inflate(20))) { o.teleportTo(p.getX(), p.getY() + .3, p.getZ()); things++; }
        var foes = strike(p, p.position(), 16, 6 * power, Element.SPACE, e -> { if (!Uniques.boss(e)) { var d = p.position().subtract(e.position()); toss(e, d.x * .16, .3, d.z * .16); } });
        if (things + foes.size() == 0) return Uniques.refuse(p, "Nothing here to pull in");
        swirl(p, p.position(), 16, 26); sound(p, p.position(), SoundEvents.BREEZE_INHALE, 1.6f, .6f); return true;
    }
    private static final class Dibs extends Rule {
        private boolean passing;
        Dibs(ServerPlayer p, int ticks) { super(p, HOLE + "_4", 12, ticks); }
        @Override void heal(LivingHealEvent e) {
            if (passing || e.getAmount() <= 0 || !in(e.getEntity())) return;
            LivingEntity first = null; double near = Double.MAX_VALUE;
            for (var o : everyone()) { double d = o.position().distanceToSqr(at); if (d < near) { near = d; first = o; } }
            if (first == null || first == e.getEntity()) return;
            float n = e.getAmount(); e.setCanceled(true); passing = true;
            try { first.heal(n); } finally { passing = false; }
            Laws.puff(first, net.minecraft.core.particles.ParticleTypes.HEART, 1);
        }
    }
    private static boolean dibs(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(10, power); swirl(p, p.position(), 12, ticks);
        Rule.start(new Dibs(p, ticks)); Laws.tell(p.level(), p.position(), 14, "All healing here goes to whoever stands nearest the middle"); return true;
    }
    private static final class Horizon extends Rule {
        final double power; final Map<UUID, LivingEntity> caught = new HashMap<>();
        Horizon(ServerPlayer p, int ticks, double power) { super(p, HOLE + "_5", 14, ticks); this.power = power; }
        @Override void tick() {
            if (level.getGameTime() % 3 == 0) for (var shot : Laws.shots(level, at, r)) shot.discard();
            for (var e : everyone()) if (!Uniques.boss(e)) caught.put(e.getUUID(), e);
            for (var e : java.util.List.copyOf(caught.values())) {
                double d = e.position().distanceTo(at);
                if (!e.isAlive() || e.isRemoved() || e.level() != level || d > r + 16 || quiet(e)) { caught.remove(e.getUUID()); continue; }   // whoever teleports away has escaped
                if (d > r - .5 && now() % 4 == 0) { var in = at.subtract(e.position()).normalize(); e.setDeltaMovement(in.x * .9, .25, in.z * .9); Weight.moved(e); }
            }
            if (!beat(0, 20)) return;
            sound(by, at, SoundEvents.WARDEN_HEARTBEAT, 2, .5f);
            for (var e : everyone()) if (e.position().distanceTo(at) <= 5) { if (e == by) price(by, 3); else if (foe(by, e)) blow(by, e, 6 * power, Element.SPACE); }
        }
    }
    private static boolean horizon(ServerPlayer p, double power) {
        int ticks = Uniques.ticks(12, power);
        swirl(p, p.position(), 14, ticks); fx(p, p.position().add(0, 2.5, 0), SpellFx.SPHERE, 0x1b1030, 1.6, ticks, 0, Vfx.Theme.GRAVITY); fx(p, p.position(), SpellFx.FIELD, VOID, 14, ticks, 0, Vfx.Theme.GRAVITY);
        Rule.start(new Horizon(p, ticks, power)); Laws.tell(p.level(), p.position(), 18, "Nobody walks out of here. Stay away from the middle"); return true;
    }
}
