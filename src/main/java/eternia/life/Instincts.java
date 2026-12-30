package eternia.life;

import eternia.creature.Beast;
import eternia.evolution.Evolution;
import java.util.EnumSet;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Simple instincts that make creatures behave like living things instead of mindless mobs (GOD/Noxys, 26 Dec 2026).
 * They sit on top of a creature's own behaviour:
 * <ul>
 * <li><b>Hunger:</b> predators hunt about once a day and leave prey alone when full.</li>
 * <li><b>Herds:</b> hurt one and those near it scatter too. Prey runs when something starts hunting it.</li>
 * <li><b>Memory:</b> an animal you hurt keeps its distance from you for two days, unless you sneak or offer it food.</li>
 * <li><b>Fear of death:</b> a badly hurt monster with a mind breaks off, calls its kind, and comes back.</li>
 * <li><b>Seasoned undead</b> have learnt to stay out of the sun.</li>
 * </ul>
 * Nothing scans the area every tick: a hungry predator looks for prey once every five seconds, and the rest wait for
 * something to happen to them. Creatures driven by Minecraft's newer "brain" system have no goals to add to: piglins
 * and hoglins have their own instincts in {@link Tribes}, villagers in {@link Folk}, the rest (goats, wardens) only grow.
 */
public final class Instincts {
    private Instincts() {}

    static final TagKey<EntityType<?>> PREDATORS = Growth.tag("predators"), PREY = Growth.tag("prey"), MINDLESS = Growth.tag("mindless");
    static final long GRUDGE = 2 * LifeStory.DAY;
    static final double HERD = 10, SMELL = 14;

    /** Not saved: fear passes when the area unloads. */
    static final Supplier<AttachmentType<Mind>> MIND = Souls.ATTACHMENTS.register("instincts", () -> AttachmentType.builder(Mind::new).build());

    static final class Mind {
        boolean set;
        Vec3 threat;
        long afraidUntil, nerveUntil;
        /** Whom a villager who can fight is fighting. */
        LivingEntity foe;
        long angryUntil;
        int blow;
    }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, Instincts::joined);
        bus.addListener(Instincts::hurt);
        bus.addListener(Instincts::targeting);
        bus.addListener(Instincts::offered);
        Tribes.register();
    }

    private static void joined(EntityJoinLevelEvent e) {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel) || !(e.getEntity() instanceof PathfinderMob m) || Growth.special(m)) return;
        var mind = m.getData(MIND);
        if (Tribes.has(m)) { mind.set = true; Tribes.joined((ServerLevel) e.getLevel(), m); return; }   // a brain, not goals
        if (m instanceof net.minecraft.world.entity.npc.villager.Villager) { mind.set = true; return; }   // see Folk
        if (mind.set || m.goalSelector.getAvailableGoals().isEmpty()) return;
        mind.set = true;
        if (!m.typeHolder().is(MINDLESS)) m.goalSelector.addGoal(0, new Fear(m));
        if (m instanceof Enemy) Rivals.instil(m);
        if (hunts(m) || Evolution.feeds(m)) m.targetSelector.addGoal(5, new Hunt(m));
        if (m instanceof Enemy && m.typeHolder().is(EntityTypeTags.BURN_IN_DAYLIGHT)) m.goalSelector.addGoal(2, new Shade(m));
    }

    static boolean owned(LivingEntity e) { return e instanceof TamableAnimal t && t.isTame(); }
    static boolean hunts(LivingEntity e) { return e.typeHolder().is(PREDATORS); }
    /** Runs rather than fights. */
    static boolean timid(LivingEntity e) { return !owned(e) && !Tribes.has(e) && !hunts(e) && (e instanceof Animal || e instanceof Beast b && b.def.passive()); }
    static boolean survival(LivingEntity p) { return p instanceof ServerPlayer s && s.isAlive() && !s.isCreative() && !s.isSpectator(); }

    /** Sends {@code m} running from {@code from}. */
    static void frighten(PathfinderMob m, Vec3 from, int ticks) {
        if (m.typeHolder().is(MINDLESS) || owned(m) || m.isLeashed() || m.isPassenger() || !m.hasData(MIND)) return;
        var mind = m.getData(MIND);
        mind.threat = from;
        mind.afraidUntil = m.level().getGameTime() + ticks;
    }
    /** Kept going by magic or by simple urges: there is no mind to read. */
    public static boolean mindless(LivingEntity m) { return m.typeHolder().is(MINDLESS); }
    public static boolean hungry(LivingEntity m) { var s = Growth.story(m); return !s.unwritten() && s.hungry(m.level().getGameTime()); }
    /** Whether it still holds what this player did against them. */
    public static boolean resents(LivingEntity m, LivingEntity who) { var s = Growth.story(m); return m.level().getGameTime() < s.grudgeUntil() && s.grudge().filter(who.getUUID()::equals).isPresent(); }
    public static boolean afraid(Mob m) { return m.hasData(MIND) && m.level().getGameTime() < m.getData(MIND).afraidUntil; }

    private static void hurt(LivingDamageEvent.Post e) {
        if (!(e.getEntity() instanceof PathfinderMob m) || !(m.level() instanceof ServerLevel w) || !m.isAlive()) return;
        if (!(e.getSource().getEntity() instanceof LivingEntity foe) || foe == m || Growth.special(m)) return;
        long now = w.getGameTime();
        if (Tribes.has(m)) Tribes.hurt(w, m, foe);
        else if (m instanceof net.minecraft.world.entity.npc.villager.Villager v) Folk.hurt(w, v, foe);
        else if (timid(m)) {
            if (survival(foe)) { var s = Growth.story(m); if (!s.unwritten()) m.setData(Growth.STORY, s.resenting(foe.getUUID(), now + GRUDGE)); }
            boolean calm = !afraid(m);
            frighten(m, foe.position(), 100);
            if (calm) for (var kin : w.getEntitiesOfClass(PathfinderMob.class, m.getBoundingBox().inflate(HERD), k -> k != m && k.getType() == m.getType() && !afraid(k)))
                frighten(kin, foe.position(), 80 + w.getRandom().nextInt(40));
        } else if (m instanceof Enemy && m.hasData(MIND) && !m.typeHolder().is(MINDLESS) && m.getHealth() < m.getMaxHealth() * 0.3f && m.getHealth() < foe.getHealth()) {
            var mind = m.getData(MIND);
            if (now < mind.nerveUntil) return;   // it has already run once; now it fights
            mind.nerveUntil = now + 600;
            frighten(m, foe.position(), 120);
            w.sendParticles(ParticleTypes.SPLASH, m.getX(), m.getEyeY() + 0.3, m.getZ(), 8, 0.2, 0.1, 0.2, 0.1);
            if (foe instanceof ServerPlayer p && !survival(p)) return;
            for (var friend : w.getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(16), k -> k != m && k.getType() == m.getType() && k.getTarget() == null && !afraid(k)))
                friend.setTarget(foe);
        }
    }

    /** A full predator lets prey walk by. Revenge, players and owners' orders are untouched. */
    private static void targeting(LivingChangeTargetEvent e) {
        var prey = e.getNewAboutToBeSetTarget();
        if (prey != null && e.getEntity() instanceof Mob t && Tribes.has(t) && afraid(t)) { e.setCanceled(true); return; }
        if (prey == null || !(e.getEntity() instanceof Mob m) || !hunts(m) || owned(m) || !prey.typeHolder().is(PREY)) return;
        if (m.getLastHurtByMob() == prey) return;
        var s = Growth.story(m);
        if (!s.unwritten() && !s.hungry(m.level().getGameTime())) e.setCanceled(true);
        else if (prey != m.getTarget() && prey instanceof PathfinderMob p && m.distanceToSqr(p) < 64) frighten(p, m.position(), 100);
    }

    /** Offering an animal its food makes up for hurting it. */
    private static void offered(PlayerInteractEvent.EntityInteract e) {
        if (e.getTarget() instanceof Animal a && a.level() instanceof ServerLevel && a.isFood(e.getItemStack())) {
            var s = Growth.story(a);
            if (s.grudge().isPresent()) a.setData(Growth.STORY, s.forgiving());
        }
    }

    /** Runs from whatever frightened it, or from a player it remembers. */
    static final class Fear extends Goal {
        private final PathfinderMob m;
        Fear(PathfinderMob m) { this.m = m; setFlags(EnumSet.of(Flag.MOVE)); }
        @Override public boolean canUse() {
            if ((m.tickCount + m.getId()) % 20 == 0) remember();
            return afraid(m);
        }
        private void remember() {
            var s = Growth.story(m);
            if (s.grudge().isEmpty() || !timid(m) || !(m.level() instanceof ServerLevel w)) return;
            if (!s.resents(s.grudge().get(), w.getGameTime())) { m.setData(Growth.STORY, s.forgiving()); return; }
            if (!(w.getPlayerByUUID(s.grudge().get()) instanceof ServerPlayer p) || !survival(p) || p.isShiftKeyDown() || p.distanceToSqr(m) > 64) return;
            if (m instanceof Animal a && (a.isFood(p.getMainHandItem()) || a.isFood(p.getOffhandItem()))) return;
            frighten(m, p.position(), 60);
        }
        @Override public boolean canContinueToUse() { return afraid(m); }
        @Override public void start() { run(); }
        @Override public void tick() { if (m.getNavigation().isDone()) run(); }
        @Override public void stop() { m.getNavigation().stop(); }
        private void run() {
            Vec3 threat = m.getData(MIND).threat;
            Vec3 to = threat == null ? null : DefaultRandomPos.getPosAway(m, 16, 7, threat);
            if (to != null) m.getNavigation().moveTo(to.x, to.y, to.z, 1.4);
        }
    }

    /** A hungry predator looks for something weaker than itself to eat. */
    static final class Hunt extends Goal {
        private final PathfinderMob m;
        private LivingEntity prey;
        private int left;
        Hunt(PathfinderMob m) { this.m = m; setFlags(EnumSet.of(Flag.TARGET)); }
        @Override public boolean canUse() {
            if ((m.tickCount + m.getId()) % 100 != 0 || m.getTarget() != null || m.isBaby() || owned(m) || afraid(m)) return false;
            if (!(m.level() instanceof ServerLevel w) || !Growth.story(m).hungry(w.getGameTime())) return false;
            // Ordinary zombies leave animals alone, or no farm would last the night.
            if (!hunts(m) && !Growth.kept(w, m)) return false;
            prey = null;
            double best = SMELL * SMELL;
            for (var x : w.getEntitiesOfClass(PathfinderMob.class, m.getBoundingBox().inflate(SMELL, 5, SMELL), x -> fair(x))) {
                double d = x.distanceToSqr(m);
                if (d < best && m.hasLineOfSight(x)) { best = d; prey = x; }
            }
            return prey != null;
        }
        /** Never someone's animal, its own kind, or anything stronger than itself. */
        private boolean fair(PathfinderMob x) {
            return x != m && x.isAlive() && x.getType() != m.getType() && x.typeHolder().is(PREY) && !owned(x) && !x.isLeashed() && !x.hasCustomName()
                && x.getMaxHealth() <= m.getMaxHealth() * 1.5 && m.canAttack(x);
        }
        @Override public void start() { left = 400; m.setTarget(prey); if (prey instanceof PathfinderMob p) frighten(p, m.position(), 100); }
        @Override public boolean canContinueToUse() { return m.getTarget() == prey && prey.isAlive() && --left > 0 && prey.distanceToSqr(m) < 900; }
        @Override public void stop() { if (m.getTarget() == prey) m.setTarget(null); prey = null; }
    }

    /** Undead that have survived long enough know what the sun does. */
    static final class Shade extends FleeSunGoal {
        private final PathfinderMob m;
        Shade(PathfinderMob m) { super(m, 1.1); this.m = m; }
        @Override public boolean canUse() {
            return (m.tickCount + m.getId()) % 20 == 0 && m.level() instanceof ServerLevel w && Growth.contender(m)
                && w.isBrightOutside() && w.canSeeSky(m.blockPosition()) && setWantedPos();
        }
    }
}
