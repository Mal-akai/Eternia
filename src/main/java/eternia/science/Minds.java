package eternia.science;

import eternia.life.Instincts;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;

/** The Mind Scanner: what a creature feels, what it fears, and whether it is about to attack. It reads what its mind is really doing. */
final class Minds {
    private Minds() {}
    static final double RANGE = 24;

    private static boolean doing(Mob m, Class<? extends Goal> kind) {
        return m.goalSelector.getAvailableGoals().stream().anyMatch(g -> g.isRunning() && kind.isInstance(g.getGoal()));
    }
    private static String name(LivingEntity e, LivingEntity reader) { return e == reader ? "you" : e.getName().getString(); }

    /** Whom this one wants to hurt, or null. A player's thoughts are not goals, so for them it is whoever they fought in the last ten seconds. */
    static LivingEntity wants(LivingEntity e) {
        if (e instanceof Mob m) return m.getTarget() != null && m.getTarget().isAlive() ? m.getTarget() : null;
        return e.getLastHurtMob() != null && e.tickCount - e.getLastHurtMobTimestamp() < 200 && e.getLastHurtMob().isAlive() ? e.getLastHurtMob() : null;
    }

    static String feeling(LivingEntity e, LivingEntity reader) {
        if (e.isSleeping()) return "Asleep and dreaming";
        var prey = wants(e);
        if (e instanceof Creeper c && c.getSwellDir() > 0) return "{-About to blow itself up!}";
        if (e instanceof Mob m && (Instincts.afraid(m) || doing(m, PanicGoal.class))) return "{+Terrified}, only wants to get away";
        if (prey != null) return e.distanceTo(prey) < 4 ? "{-Attacking " + name(prey, reader) + " right now!}" : "{-Wants to hurt " + name(prey, reader) + "}";
        if (e instanceof Player p) return p.isUsingItem() ? "Busy with **" + p.getUseItem().getHoverName().getString() + "**" : p.getHealth() < p.getMaxHealth() * .3 ? "In pain" : p.isShiftKeyDown() ? "Trying not to be noticed" : "Calm";
        var m = (Mob) e;
        if (doing(m, AvoidEntityGoal.class)) return "{+Uneasy}, something it fears is close";
        if (doing(m, FleeSunGoal.class)) return "{+Afraid} of the daylight";
        if (Instincts.mindless(m)) return "No feelings at all";
        if (Instincts.resents(m, reader)) return "{-Has not forgiven you}";
        if (m instanceof Animal a && a.isInLove() || doing(m, BreedGoal.class)) return "In love";
        if (doing(m, TemptGoal.class)) return "Wants what you are holding";
        if (m instanceof TamableAnimal t && t.isOwnedBy(reader)) return "{+Loves you}";
        if (Instincts.hungry(m)) return "Hungry";
        return m.getNavigation().isInProgress() ? "Calm, wandering" : "Calm";
    }

    private static String kind(Class<?> c) {
        if (Player.class.isAssignableFrom(c)) return "players";
        for (var t : BuiltInRegistries.ENTITY_TYPE) if (t.getBaseClass() == c) return t.getDescription().getString();
        return c.getSimpleName().replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase(java.util.Locale.ROOT);
    }
    static List<String> fears(LivingEntity e) {
        var out = new ArrayList<String>();
        if (e.typeHolder().is(EntityTypeTags.BURN_IN_DAYLIGHT)) out.add("daylight");
        if (e.isSensitiveToWater()) out.add("water");
        if (e instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin || e instanceof net.minecraft.world.entity.monster.hoglin.Hoglin) out.add("soul fire or warped fungus");
        if (e instanceof Mob m) for (var g : m.goalSelector.getAvailableGoals()) if (g.getGoal() instanceof AvoidEntityGoal<?> a) { String n = kind(a.avoidClass); if (!out.contains(n)) out.add(n); }
        return out.size() > 4 ? out.subList(0, 4) : out;
    }

    static String read(LivingEntity e, LivingEntity reader) {
        var fears = fears(e);
        return "**" + e.getName().getString() + "** • " + feeling(e, reader) + (fears.isEmpty() ? "" : " • fears **" + String.join(", ", fears) + "**");
    }

    // ---- warnings ----

    static List<LivingEntity> threats(ServerPlayer p) {
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(RANGE), e -> e != p && e.isAlive() && !e.isSpectator() && e.distanceTo(p) <= RANGE && wants(e) == p)
            .stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(p))).toList();
    }
    static String side(ServerPlayer p, LivingEntity e) {
        double turn = Math.toDegrees(Math.atan2(-(e.getX() - p.getX()), e.getZ() - p.getZ())) - p.getYRot();
        turn = ((turn + 180) % 360 + 360) % 360 - 180;
        return Math.abs(turn) < 45 ? "ahead" : Math.abs(turn) > 135 ? "behind you" : turn > 0 ? "to your right" : "to your left";
    }
    /** Twice a second while it is in the hand: anything nearby that means you harm, through walls too. */
    static void warn(ServerPlayer p) {
        if (p.tickCount % 10 != 0 || !p.getMainHandItem().is(Science.SCANNER.get()) && !p.getOffhandItem().is(Science.SCANNER.get())) return;
        var all = threats(p);
        if (all.isEmpty()) return;
        var e = all.getFirst();
        p.sendOverlayMessage(Emphasis.CHAT.of("{-" + (all.size() == 1 ? "One mind wants" : all.size() + " minds want") + " to hurt you.} **" + e.getName().getString() + "**, **" + Math.round(e.distanceTo(p)) + " blocks " + side(p, e) + "**"));
    }
}
