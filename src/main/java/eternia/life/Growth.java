package eternia.life;

import eternia.text.Voice;
import eternia.dragonkind.InfernoDragon;
import eternia.mythical.MythicalBeast;
import eternia.evolution.Evolution;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Creatures grow by themselves (GOD/Noxys, 26 Dec 2026): from living, and from the Tao of what they kill. A stronger
 * soul makes a stronger, slightly bigger body and a better prize. The numbers are only worked out when a creature is
 * loaded, when it eats, and once a minute; see {@link LifeStory} for the rules.
 */
public final class Growth {
    private Growth() {}

    public static final Supplier<AttachmentType<LifeStory>> STORY = Souls.ATTACHMENTS.register("life_story",
        () -> AttachmentType.builder(() -> LifeStory.UNWRITTEN).serialize(LifeStory.CODEC, s -> !s.unwritten()).copyOnDeath().build());

    /** Things with no appetite: golems and other constructs never eat what they kill. */
    static final TagKey<EntityType<?>> NEVER_EATS = tag("never_eats");
    static TagKey<EntityType<?>> tag(String id) { return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("eternia", id)); }

    static final int CHECK = 1200;
    /** Share of a slain player's Tao capacity the killer grows by. The player loses nothing extra: death costs are a separate, open rule. */
    static final double PLAYER_MEAL = 0.15;
    /** How many seasoned monsters per dimension are kept from despawning. */
    public static final int KEEP = 16;
    private static final Map<ResourceKey<Level>, Set<UUID>> KEPT = new HashMap<>();
    private static final Identifier BODY = Identifier.fromNamespaceAndPath("eternia", "grown_body");

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, (EntityJoinLevelEvent e) -> { if (!e.isCanceled() && e.getLevel() instanceof ServerLevel && e.getEntity() instanceof Mob m) settle(m); });
        bus.addListener((EntityTickEvent.Post e) -> {
            var x = e.getEntity();
            if ((x.tickCount + x.getId()) % CHECK == 0 && x instanceof Mob m && m.isAlive() && m.level() instanceof ServerLevel) { settle(m); Evolution.hunger(m); }
        });
        bus.addListener(EventPriority.LOWEST, Growth::died);
        bus.addListener((EntityLeaveLevelEvent e) -> { if (e.getLevel() instanceof ServerLevel w) release(w, e.getEntity().getUUID()); });
        bus.addListener((MobDespawnEvent e) -> {
            var m = e.getEntity();
            // Peaceful still clears monsters away.
            if (m.level() instanceof ServerLevel w && w.getDifficulty() != Difficulty.PEACEFUL && kept(w, m)) e.setResult(MobDespawnEvent.Result.DENY);
        });
        bus.addListener((ServerStoppedEvent e) -> KEPT.clear());
    }

    public static boolean kept(ServerLevel w, Mob m) { var s = KEPT.get(w.dimension()); return s != null && s.contains(m.getUUID()); }
    private static void release(ServerLevel w, UUID id) { var s = KEPT.get(w.dimension()); if (s != null) s.remove(id); }

    /** Nanoseconds one look for a rival takes, for the launch test. */
    public static long rivalCost(net.minecraft.world.entity.PathfinderMob m) { long t = System.nanoTime(); for (int i = 0; i < 10000; i++) Rivals.rival(m); return (System.nanoTime() - t) / 10000; }
    static Set<UUID> holders(ServerLevel w) { return KEPT.getOrDefault(w.dimension(), Set.of()); }
    /** Whether {@code m} deserves one of the places: it is seasoned, has killed a player, or died a person and rose. */
    static boolean contender(Mob m) {
        if (!(m instanceof Enemy)) return false;
        var s = story(m);
        return !s.unwritten() && (s.slayer() || growth(m) >= LifeStory.SEASONED || Evolution.risen(m));
    }
    /** A creature that changes form keeps its place. */
    public static void handOver(ServerLevel w, Mob from, Mob to) {
        var s = KEPT.get(w.dimension());
        if (s != null && s.remove(from.getUUID()) && to instanceof Enemy) s.add(to.getUUID());
    }

    static double cap(LivingEntity e) {
        if (e instanceof InfernoDragon) return LifeStory.NO_CAP;
        // Living does not make a commoner stronger; someone born for more has a monster's room to grow.
        if (Folk.is(e)) return Folk.common(e) ? 1 : LifeStory.MONSTER_CAP;
        return e instanceof Enemy ? LifeStory.MONSTER_CAP : LifeStory.ANIMAL_CAP;
    }

    private static boolean ages(CreatureSoul s) { return s.origin() != CreatureSoul.Origin.SPAWNER && s.origin() != CreatureSoul.Origin.COMMAND; }
    private static boolean young(LivingEntity e) { return e instanceof AgeableMob a && a.isBaby(); }

    public static LifeStory story(LivingEntity e) { return e.getData(STORY); }
    public static double growth(LivingEntity e) { return story(e).growth(cap(e), ages(Souls.creature(e))); }

    /** Brings a creature's soul and body up to date with the time that has passed. */
    public static void settle(Mob m) {
        long now = m.level().getGameTime();
        CreatureSoul soul = Souls.creature(m);
        if (soul.unbounded()) return;
        LifeStory was = story(m);
        if (was.unwritten()) {
            // A wild grown animal has already lived a while (up to 16 days, mostly less), and each wakes up hungry at its own time.
            var r = new Random(m.getUUID().getLeastSignificantBits());
            double age = r.nextDouble();
            long lived = m instanceof Animal && !young(m) && ages(soul) ? (long) (age * age * 16 * LifeStory.DAY) : 0;
            was = new LifeStory(soul.capacity(), lived, now, 0, 0, now - r.nextInt((int) LifeStory.DAY), false, java.util.Optional.empty(), 0);
        }
        LifeStory is = was.until(now);
        boolean ages = ages(soul);
        int capacity = is.capacity(cap(m), ages, young(m));
        // What it held rises with it; what it lost comes back slowly.
        double gained = Math.max(0, capacity - soul.capacity()) + (ages ? capacity * LifeStory.RECOVERY * (is.lived() - was.lived()) / LifeStory.DAY : 0);
        int current = (int) Math.min(capacity, Math.round(soul.current() + (ages ? gained : 0)));
        m.setData(STORY, is);
        if (capacity != soul.capacity() || current != soul.current()) m.setData(Souls.CREATURE, soul.withCapacity(capacity).withCurrent(current));
        body(m, is.growth(cap(m), ages));
        if (contender(m) && !m.isPersistenceRequired() && m.level() instanceof ServerLevel w && w.getEntity(m.getId()) == m) {
            var kept = KEPT.computeIfAbsent(w.dimension(), k -> new HashSet<>());
            if (kept.size() < KEEP) kept.add(m.getUUID());
        }
    }

    /** A creature Eternia gives its own growth, or a boss: its soul grows, its body does not. */
    static boolean special(LivingEntity e) {
        return e instanceof InfernoDragon || e instanceof MythicalBeast || eternia.boss.Bosses.is(e) || e instanceof eternia.boss.Henchman || e instanceof eternia.mimic.Mimic
            || e.getAttributeBaseValue(Attributes.MAX_HEALTH) >= 300;
    }

    private static void body(Mob m, double growth) {
        if (special(m)) return;
        Folk.body(m);
        double g = growth - 1;
        var health = m.getAttribute(Attributes.MAX_HEALTH);
        var old = health == null ? null : health.getModifier(BODY);
        // Skip changes too small to notice, so attributes are not resent every minute.
        if (Math.abs((old == null ? 0 : old.amount()) - g * 0.5) < 0.02) return;
        float share = m.getHealth() / Math.max(1, m.getMaxHealth());
        mod(m, Attributes.MAX_HEALTH, g * 0.5);
        mod(m, Attributes.ATTACK_DAMAGE, g * 0.25);
        mod(m, Attributes.SCALE, Math.min(0.2, g * 0.08));
        if (m.isAlive()) m.setHealth(m.getMaxHealth() * share);
    }

    private static void mod(Mob m, Holder<Attribute> a, double amount) {
        var inst = m.getAttribute(a);
        if (inst != null) inst.addOrReplacePermanentModifier(new AttributeModifier(BODY, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    private static void died(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getEntity().level() instanceof ServerLevel w)) return;
        release(w, e.getEntity().getUUID());   // its place is free at once, so whoever killed it can take it
        if (e.getSource().getEntity() instanceof Mob hunter && hunter != e.getEntity() && hunter.isAlive()) eat(w, hunter, e.getEntity());
    }

    /** {@code hunter} takes in part of the Tao of what it killed and grows by that much; the rest leaves with the soul. */
    static void eat(ServerLevel w, Mob hunter, LivingEntity prey) {
        if (hunter.typeHolder().is(NEVER_EATS)) return;
        settle(hunter);
        long now = w.getGameTime();
        int got;
        Tribes.feast(w, hunter, prey);
        if (prey instanceof ServerPlayer p) {
            got = (int) (Souls.of(p).capacity() * PLAYER_MEAL);
            if (hunter instanceof Enemy && !eternia.boss.Bosses.is(hunter) && !(hunter instanceof eternia.boss.Henchman)) Voice.DANGER.say("It feeds on your death", Component.empty().append(hunter.getDisplayName()).append(" has grown stronger.")).to(p);
        } else {
            got = Souls.take(prey, hunter instanceof InfernoDragon ? Extraction.SOUL_DEVOURING : Extraction.PREY);
        }
        // Mythical beasts and other authored souls keep the capacity they were given.
        if (Souls.creature(hunter).unbounded()) return;
        hunter.setData(STORY, story(hunter).fed(got, now, prey instanceof ServerPlayer));
        // A growing soul makes room for its meal; a full-grown one can only refill.
        settle(hunter);
        var soul = Souls.creature(hunter);
        int kept = Math.min(got, Math.max(0, soul.capacity() - soul.current()));
        hunter.setData(Souls.CREATURE, soul.withCurrent(soul.current() + kept));
        if (!(prey instanceof ServerPlayer)) GaiaSun.get(w.getServer()).overflow(got - kept);
        if (special(hunter)) return;
        hunter.heal(4);
        w.sendParticles(ParticleTypes.SOUL, prey.getX(), prey.getY() + prey.getBbHeight() * 0.5, prey.getZ(), 6, 0.2, 0.2, 0.2, 0.02);
        if (hunter.typeHolder().is(Instincts.PREDATORS)) hunter.playSound(SoundEvents.GENERIC_EAT.value(), 0.8f, 0.8f);
    }

    /** What a trained eye reads off a soul beyond its strength; empty for an ordinary one. */
    public static String describe(LivingEntity e) {
        if (!(e instanceof Mob)) return "";
        var s = story(e);
        if (s.unwritten()) return "";
        String fed = s.meals() >= 10 ? "fat with the Tao of its prey" : s.meals() >= 3 ? "a practised hunter" : "";
        String age = young(e) ? "still young" : s.lived() >= 16 * LifeStory.DAY ? "very old" : s.lived() >= 6 * LifeStory.DAY ? "old" : "";
        String out = age.isEmpty() ? fed : fed.isEmpty() ? age : age + ", " + fed;
        String past = Evolution.describe((Mob) e);
        if (Folk.is(e)) { String born = eternia.folk.Being.of(e).called() + ", " + Folk.birth(e).read; out = out.isEmpty() ? born : born + ", " + out; }
        if (!past.isEmpty()) out = out.isEmpty() ? past : past + ", " + out;
        if (s.slayer()) out = out.isEmpty() ? "it has killed a player" : out + ", and it has killed a player";
        return out;
    }
}
