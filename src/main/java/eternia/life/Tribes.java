package eternia.life;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Instincts for piglins and hoglins (GOD/Noxys, 26 Dec 2026). Minecraft runs them on a "brain" of memories instead of
 * goals, so these work by changing what they remember, and everything they already do keeps working.
 * <ul>
 * <li><b>Hunger:</b> piglins hunt hoglins about once a day instead of every couple of minutes, and the tribe shares the
 * meat. Pork picked up off the ground fills them too.</li>
 * <li><b>Herds:</b> hurt a young hoglin and every grown one nearby comes for you.</li>
 * <li><b>Fear of death:</b> both run once when badly hurt.</li>
 * <li><b>Memory:</b> one that ran from a player remembers them for two days. Alone it keeps away; with two or more of its
 * kind it attacks, and gold armour no longer helps. Gold for a piglin, or crimson fungus for a hoglin, settles it.</li>
 * </ul>
 * Piglin brutes are left as they are: they fear nothing and want nothing.
 */
final class Tribes {
    private Tribes() {}

    static final double SHARE = 12, GUARD = 16, WARY = 12;
    static final int COURAGE = 2;
    private static final float FLEEING = 1.3f;

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post e) -> {
            if (e.getEntity() instanceof PathfinderMob m && has(m) && m.isAlive() && !m.isNoAi() && m.level() instanceof ServerLevel w) tick(w, m);
        });
    }

    static boolean has(LivingEntity e) { return e instanceof Piglin || e instanceof Hoglin; }

    /** Knows from the first moment whether it is hungry, so a newly loaded tribe does not start a hunt it has no need for. */
    static void joined(ServerLevel w, PathfinderMob m) { if (m instanceof Piglin p) appetite(w, p); }

    static void tick(ServerLevel w, PathfinderMob m) {
        if ((m.tickCount + m.getId()) % 20 == 0) {
            if (m instanceof Piglin p) appetite(w, p);
            remember(w, m);
        }
        if (Instincts.afraid(m)) run(m, FLEEING);
    }

    /** Hunting waits until a piglin is hungry; eating pork counts as a meal, without any Tao. */
    private static void appetite(ServerLevel w, Piglin p) {
        var s = Growth.story(p);
        if (s.unwritten()) return;
        long now = w.getGameTime();
        var brain = p.getBrain();
        if (s.hungry(now)) {
            if (!brain.hasMemoryValue(MemoryModuleType.ATE_RECENTLY)) return;
            p.setData(Growth.STORY, s.sharing(now));
            s = Growth.story(p);
        }
        brain.setMemoryWithExpiry(MemoryModuleType.HUNTED_RECENTLY, true, Math.max(20, s.fedAt() + LifeStory.DAY - now));
    }

    /** A hoglin feeds everyone who is near when it falls; only the killer takes its Tao. */
    static void feast(ServerLevel w, Mob hunter, LivingEntity prey) {
        if (!(hunter instanceof Piglin) || !(prey instanceof Hoglin)) return;
        long now = w.getGameTime();
        for (var p : w.getEntitiesOfClass(Piglin.class, prey.getBoundingBox().inflate(SHARE), LivingEntity::isAlive)) {
            var s = Growth.story(p);
            if (!s.unwritten()) p.setData(Growth.STORY, s.sharing(now));
        }
    }

    private static void remember(ServerLevel w, PathfinderMob m) {
        var s = Growth.story(m);
        if (s.grudge().isEmpty()) return;
        var brain = m.getBrain();
        // A piglin admiring gold has been paid, whoever threw it.
        if (!s.resents(s.grudge().get(), w.getGameTime()) || m instanceof Piglin && brain.hasMemoryValue(MemoryModuleType.ADMIRING_ITEM)) { m.setData(Growth.STORY, s.forgiving()); return; }
        if (!m.isBaby() && !Instincts.afraid(m) && w.getPlayerByUUID(s.grudge().get()) instanceof ServerPlayer p) meet(w, m, p);
    }

    /** It sees the player it once ran from. */
    static void meet(ServerLevel w, PathfinderMob m, ServerPlayer p) {
        var brain = m.getBrain();
        if (!Instincts.survival(p) || p.isShiftKeyDown() || p.distanceToSqr(m) > WARY * WARY) return;
        if (m instanceof Hoglin h && (h.isFood(p.getMainHandItem()) || h.isFood(p.getOffhandItem()))) return;
        if (friends(m) < COURAGE) Instincts.frighten(m, p.position(), 60);
        else if (m instanceof Piglin && !brain.hasMemoryValue(MemoryModuleType.ANGRY_AT) && Sensor.isEntityAttackable(w, m, p))
            brain.setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, p.getUUID(), 600L);
        // Hoglins already charge any player they see.
    }

    /** Grown ones of its kind it can see, as Minecraft's own senses last counted them. */
    static int friends(PathfinderMob m) {
        List<?> seen = m instanceof Piglin ? m.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_ADULT_PIGLINS).orElse(List.of())
            : m.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_ADULT_HOGLINS).orElse(List.of());
        return seen.size();
    }

    static void hurt(ServerLevel w, PathfinderMob m, LivingEntity foe) {
        long now = w.getGameTime();
        if (m.isBaby()) { if (m instanceof Hoglin) guard(w, m, foe); return; }   // the young already run by themselves
        if (m.getHealth() >= m.getMaxHealth() * 0.3f || m.getHealth() >= foe.getHealth()) return;
        var mind = m.getData(Instincts.MIND);
        if (now < mind.nerveUntil) return;
        mind.nerveUntil = now + 600;
        Instincts.frighten(m, foe.position(), 120);
        if (Instincts.survival(foe)) { var s = Growth.story(m); if (!s.unwritten()) m.setData(Growth.STORY, s.resenting(foe.getUUID(), now + Instincts.GRUDGE)); }
    }

    private static void guard(ServerLevel w, PathfinderMob young, LivingEntity foe) {
        if (foe instanceof Hoglin) return;
        for (var h : w.getEntitiesOfClass(Hoglin.class, young.getBoundingBox().inflate(GUARD), h -> h.isAdult() && !Instincts.afraid(h) && Sensor.isEntityAttackableIgnoringLineOfSight(w, h, foe))) {
            var brain = h.getBrain();
            brain.eraseMemory(MemoryModuleType.PACIFIED);
            brain.eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
            brain.setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, foe, 200L);
        }
    }

    /** Drops the fight and walks away from the threat; {@link Instincts} keeps it from picking a new fight meanwhile. */
    static void run(PathfinderMob m, float speed) {
        var brain = m.getBrain();
        brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
        var going = brain.getMemory(MemoryModuleType.WALK_TARGET);
        if (going.isPresent() && going.get().getSpeedModifier() == speed) return;
        var threat = m.getData(Instincts.MIND).threat;
        var to = threat == null ? null : DefaultRandomPos.getPosAway(m, 16, 7, threat);
        if (to != null) brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(to, speed, 0));
    }
}
