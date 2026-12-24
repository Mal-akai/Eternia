package eternia.unique;

import eternia.power.Status;
import eternia.power.Vfx;
import eternia.power.Vfx.Theme;
import eternia.progress.Abilities;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Heavyweight: weight is only ever moved. What leaves one thing is on another at that moment, and goes back when the
 * holder lets go. One thing is held at a time, so weight can't be saved up.
 */
final class Weight {
    private Weight() {}
    static final String ID = "power_heavyweight";
    static final TagKey<EntityType<?>> WEIGHTLESS = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("eternia", "weightless"));
    private static final Identifier WALK = Identifier.fromNamespaceAndPath("eternia", "wrong_way_down");
    static final double RANGE = 16, SHARE = 7;

    enum Kind { FLOAT, GROUND, WALL, EVERYBODY }
    /** What a player is carrying. {@code drop}: how hard it lands on them if they never let go. */
    private record Hold(Kind kind, long until, float drop, List<LivingEntity> others, Vec3 wall, Direction side) {}
    private static final Map<UUID, Hold> HELD = new HashMap<>();

    static void skills(Map<String, Uniques.Skill> out) {
        out.put(ID + "_1", new Uniques.Skill(Theme.GRAVITY, Weight::lift, p -> release(p, Kind.FLOAT)));
        out.put(ID + "_2", new Uniques.Skill(Theme.GRAVITY, Weight::putDown));
        out.put(ID + "_3", new Uniques.Skill(Theme.GRAVITY, Weight::root, p -> release(p, Kind.GROUND)));
        out.put(ID + "_4", new Uniques.Skill(Theme.GRAVITY, Weight::wall, p -> release(p, Kind.WALL)));
        out.put(ID + "_5", new Uniques.Skill(Theme.GRAVITY, Weight::everybody, p -> release(p, Kind.EVERYBODY)));
    }

    /** Size and armour. A person is about 7, a cow 11, an iron golem 53. */
    static double of(LivingEntity e) {
        if (e.typeHolder().is(WEIGHTLESS)) return 0;
        return e.getBbWidth() * e.getBbWidth() * e.getBbHeight() * 10 + e.getArmorValue() / 2.0;
    }
    static boolean holding(ServerPlayer p, Kind k) { var h = HELD.get(p.getUUID()); return h != null && h.kind == k; }
    private static long until(ServerPlayer p, double seconds, double power) { return Uniques.now(p.level()) + Uniques.ticks(seconds, power); }
    private static int carried(double weight) { return Math.min(3, (int) (weight / 15)); }

    private static boolean lift(ServerPlayer p, double power) {
        var t = Abilities.aimed(p, RANGE);
        if (t == null) return false;
        double w = of(t);
        if (w <= 0) return Uniques.refuse(p, "It has no weight to take");
        if (Doubles.is(t) || t instanceof ServerPlayer o && !p.canHarmPlayer(o) && !p.isAlliedTo(o)) return Uniques.refuse(p, "You can't lift that");
        letGo(p);
        int time = Uniques.ticks(8, power);
        Uniques.effect(t, Status.WEIGHTLESS, time, 0);
        t.setDeltaMovement(t.getDeltaMovement().add(0, 0.08, 0)); moved(t);
        Uniques.effect(p, Status.BURDENED, time, carried(w));
        HELD.put(p.getUUID(), new Hold(Kind.FLOAT, until(p, 8, power), (float) Math.min(10, w * 0.2), List.of(t), null, null));
        return true;
    }

    /** The heaviest thing near the target gives up its weight for a moment; with nothing else there, you do. */
    private static boolean putDown(ServerPlayer p, double power) {
        var t = Abilities.target(p, RANGE);
        if (t == null) return false;
        if (of(t) <= 0) return Uniques.refuse(p, "Weight can't settle on it");
        LivingEntity from = p;
        for (var e : t.level().getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(8), e -> e.isAlive() && e != t && !e.isSpectator() && !Doubles.is(e))) if (of(e) > of(from)) from = e;
        double w = of(from);
        int time = Uniques.ticks(4, power);
        Uniques.effect(from, Status.WEIGHTLESS, 40, 0);
        Uniques.effect(p, Status.BURDENED, 40, carried(w));
        Uniques.effect(t, Status.WEIGHED, time, 0);
        t.hurtServer(p.level(), p.damageSources().indirectMagic(p, p), (float) Math.min(14, 2 + w * 0.2));
        Uniques.say(p, "The weight of " + (from == p ? "your own body" : from.getName().getString()) + " lands on " + t.getName().getString());
        return true;
    }

    private static boolean root(ServerPlayer p, double power) {
        if (!p.onGround()) return Uniques.refuse(p, "There is no ground under you to borrow from");
        letGo(p);
        int time = Uniques.ticks(8, power);
        Uniques.effect(p, Status.STEADFAST, time, 0); Uniques.effect(p, MobEffects.RESISTANCE, time, 1); Uniques.effect(p, Status.BURDENED, time, 2);
        HELD.put(p.getUUID(), new Hold(Kind.GROUND, until(p, 8, power), 3, List.of(), null, null));
        return true;
    }

    private static boolean wall(ServerPlayer p, double power) {
        Vec3 eye = p.getEyePosition();
        var hit = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(10)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() != HitResult.Type.BLOCK) return Uniques.refuse(p, "Look at a wall or ceiling within ten blocks");
        if (hit.getDirection() == Direction.UP) return Uniques.refuse(p, "That way is already down");
        letGo(p);
        HELD.put(p.getUUID(), new Hold(Kind.WALL, until(p, 8, power), 0, List.of(), hit.getLocation(), hit.getDirection()));
        var fly = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (fly != null) fly.addOrUpdateTransientModifier(new AttributeModifier(WALK, 1, AttributeModifier.Operation.ADD_VALUE));
        p.getAbilities().flying = true; p.onUpdateAbilities();
        fall(p, hit.getDirection(), 0.8);
        return true;
    }
    private static void fall(ServerPlayer p, Direction side, double speed) { p.setDeltaMovement(side.getUnitVec3().scale(-speed)); Abilities.launch(p); }

    private static boolean everybody(ServerPlayer p, double power) {
        if (!p.onGround()) return Uniques.refuse(p, "There is no ground under you to borrow from");
        var foes = Abilities.foes(p, SHARE).stream().filter(e -> of(e) > 0 && !Doubles.is(e)).toList();
        if (foes.isEmpty()) return Uniques.refuse(p, "Nobody here to share it between");
        letGo(p);
        HELD.put(p.getUUID(), new Hold(Kind.EVERYBODY, until(p, 5, power), 4, foes, null, null));
        pin(p, foes);
        return true;
    }
    /** Up to four can't move at all; the ground's weight split between more only slows them. */
    private static void pin(ServerPlayer p, List<LivingEntity> foes) {
        Uniques.effect(p, Status.WEIGHED, 8, 1);
        for (var e : foes) if (e.isAlive()) Uniques.effect(e, Status.WEIGHED, 8, foes.size() <= 4 ? 1 : 0);
    }

    private static boolean release(ServerPlayer p, Kind k) {
        if (!holding(p, k)) return false;
        letGo(p); Uniques.say(p, "You let go");
        return true;
    }
    /** Everything goes back where it came from. */
    static void letGo(ServerPlayer p) {
        var h = HELD.remove(p.getUUID());
        if (h == null) return;
        for (var e : h.others) { e.removeEffect(Status.WEIGHTLESS); if (h.kind == Kind.EVERYBODY) e.removeEffect(Status.WEIGHED); }
        p.removeEffect(Status.BURDENED);
        if (h.kind == Kind.EVERYBODY) p.removeEffect(Status.WEIGHED);
        if (h.kind == Kind.GROUND) { p.removeEffect(Status.STEADFAST); p.removeEffect(MobEffects.RESISTANCE); }
        if (h.kind == Kind.WALL) {
            var fly = p.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            if (fly != null) fly.removeModifier(WALK);
            if (!p.isCreative() && !p.isSpectator()) p.getAbilities().flying = false;
            p.onUpdateAbilities();
        }
    }

    static void tick(ServerPlayer p) {
        var h = HELD.get(p.getUUID());
        if (h != null) {
            boolean gone = !p.isAlive() || p.isSpectator() || h.kind == Kind.FLOAT && (!h.others.get(0).isAlive() || h.others.get(0).level() != p.level())
                || h.kind == Kind.GROUND && !p.onGround() || h.kind == Kind.EVERYBODY && h.others.stream().noneMatch(LivingEntity::isAlive);
            if (gone) letGo(p);
            else if (Uniques.now(p.level()) >= h.until) {
                letGo(p);
                if (h.drop > 0) {
                    p.hurtServer(p.level(), p.damageSources().magic(), h.drop);
                    Uniques.effect(p, MobEffects.SLOWNESS, 60, 1);
                    Uniques.say(p, "You held on too long, and it dropped on you");
                }
            }
            else if (h.kind == Kind.EVERYBODY) pin(p, h.others);
            else if (h.kind == Kind.WALL) {
                double away = p.getBoundingBox().getCenter().subtract(h.wall).dot(h.side.getUnitVec3());
                if (away > 11 || away < -1) letGo(p);
                else { if (!p.getAbilities().flying) { p.getAbilities().flying = true; p.onUpdateAbilities(); } if (away > 1.4 && p.tickCount % 4 == 0) fall(p, h.side, 0.5); }
            }
        }
        if (p.tickCount % 10 == 0 && p.isShiftKeyDown() && Uniques.holds(p, ID)) {
            var t = Vfx.aimed(p, RANGE);
            if (t != null) Uniques.say(p, t.getName().getString() + ": " + (of(t) <= 0 ? "no weight at all" : "weighs " + Math.round(of(t)) + ", you weigh " + Math.round(of(p))));
        }
    }

    static void incoming(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().is(DamageTypeTags.IS_FALL) && Uniques.holds(p, ID)) e.setCanceled(true);
    }
    static void moved(LivingEntity e) { if (e instanceof ServerPlayer o) Abilities.launch(o); else e.needsSync = true; }
}
