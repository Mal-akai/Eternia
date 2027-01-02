package eternia.progress;

import eternia.text.Voice;
import eternia.power.Vfx;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Awakened creatures (content batch, 20 Dec): some hostile creatures are born with an awakened soul. They are
 * tougher, hit harder, carry an element and a rank, glow with it, and drop skill books and experience.
 * The early grind's reason to hunt. PROVISIONAL: chances and numbers are playtest values.
 */
public final class Awakened {
    private Awakened() {}

    /** Rank: name, chance out of 1000 per hostile spawn, what it adds to health and damage (0.5 is +50%), book drop chance. */
    record Rank(String name, int chance, double health, double damage, double speed, float book, int xp, int color) {}
    static final List<Rank> RANKS = List.of(
        new Rank("Awakened", 60, 0.5, 0.25, 0.05, 0.25f, 20, 0x9fd7ff),
        new Rank("Ascendant", 15, 1.5, 0.5, 0.10, 0.6f, 60, 0xffce71),
        new Rank("Sovereign", 3, 4.0, 1.0, 0.15, 1.0f, 200, 0xff6a6a));
    static final String[] ELEMENTS = {"FIRE", "ICE", "LIGHTNING", "WATER", "EARTH", "WIND", "LIGHT", "DARK"};
    static final String TAG = "eternia_awakened", ELEMENT = "eternia_awakened_element";

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Awakened::join);
        NeoForge.EVENT_BUS.addListener(Awakened::death);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 10 == 0) for (var level : e.getServer().getAllLevels()) aura(level);
        });
    }

    static void join(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getLevel() instanceof ServerLevel level) || !(e.getEntity() instanceof Mob m) || !(m instanceof Enemy) || m instanceof eternia.mythical.MythicalBeast || eternia.boss.Bosses.is(m) || m instanceof eternia.boss.Henchman) return; // a mythical beast has its own soul
        var data = m.getPersistentData();
        if (data.contains(TAG)) return;
        int roll = level.getRandom().nextInt(1000), acc = 0;
        for (int i = RANKS.size() - 1; i >= 0; i--) {
            acc += RANKS.get(i).chance();
            if (roll < acc) { awaken(m, i, ELEMENTS[level.getRandom().nextInt(ELEMENTS.length)]); return; }
        }
        data.putInt(TAG, -1);
    }

    /** Turns {@code m} into an awakened creature of rank index {@code r}. */
    public static void awaken(Mob m, int r, String element) {
        var rank = RANKS.get(r);
        m.getPersistentData().putInt(TAG, r);
        m.getPersistentData().putString(ELEMENT, element);
        mod(m, Attributes.MAX_HEALTH, "health", rank.health());
        mod(m, Attributes.ATTACK_DAMAGE, "damage", rank.damage());
        mod(m, Attributes.MOVEMENT_SPEED, "speed", rank.speed());
        m.setHealth(m.getMaxHealth());
        String el = element.charAt(0) + element.substring(1).toLowerCase();
        m.setCustomName(Component.literal(rank.name() + " " + el + " ").withColor(rank.color()).append(m.getType().getDescription()));
        m.setCustomNameVisible(r > 0);
        m.setPersistenceRequired();
        if (element.equals("FIRE")) m.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, -1, 0));
    }

    static void mod(Mob m, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, String id, double amount) {
        var inst = m.getAttribute(a);
        if (inst == null) return;
        var key = Identifier.fromNamespaceAndPath("eternia", "awakened_" + id);
        inst.removeModifier(key);
        inst.addPermanentModifier(new AttributeModifier(key, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    /** A creature that changes form keeps its rank and never gets a second roll; one cured or risen from the dead leaves its rank behind. */
    public static void carry(Mob from, Mob to) {
        if (!from.getPersistentData().contains(TAG)) return;
        int r = rank(from);
        if (r >= 0 && to instanceof Enemy && !from.isDeadOrDying()) { awaken(to, r, from.getPersistentData().getStringOr(ELEMENT, "FIRE")); return; }
        if (r >= 0) { to.setCustomName(null); to.setCustomNameVisible(false); }
        to.getPersistentData().putInt(TAG, -1);
    }

    /** Keeps a creature that is about to appear an ordinary one: it gets no roll. */
    public static void ordinary(Mob m) { m.getPersistentData().putInt(TAG, -1); }

    public static int rank(Mob m) { return m.getPersistentData().getIntOr(TAG, -1); }

    static void aura(ServerLevel level) {
        for (var p : level.players()) for (var m : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), x -> rank(x) >= 0)) {
            var theme = Vfx.Theme.valueOf(m.getPersistentData().getStringOr(ELEMENT, "TAO"));
            int r = rank(m);
            level.sendParticles(Vfx.particle(theme), m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 2 + r * 3,
                m.getBbWidth() * 0.6, m.getBbHeight() * 0.4, m.getBbWidth() * 0.6, 0.01);
        }
    }

    static void death(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Mob m) || !(m.level() instanceof ServerLevel level)) return;
        int r = rank(m);
        if (r < 0) return;
        var rank = RANKS.get(r);
        var killer = e.getSource().getEntity() instanceof ServerPlayer sp ? sp : null;
        if (level.getRandom().nextFloat() < rank.book()) {
            var pool = Skills.universal();
            m.spawnAtLocation(level, Skills.book(pool.get(level.getRandom().nextInt(pool.size()))));
        }
        level.addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(level, m.getX(), m.getY(), m.getZ(), rank.xp()));
        level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + 1, m.getZ(), 20 + r * 20, 0.5, 0.8, 0.5, 0.05);
        if (killer != null && r > 0) Voice.SOUL.say("An awakened soul goes out", "You defeated **" + rank.name().toLowerCase() + "** soul.").to(killer);
    }

    /** Launch-test: awaken a zombie at every rank. */
    public static String test(ServerLevel level, net.minecraft.core.BlockPos at) {
        var sb = new StringBuilder();
        for (int i = 0; i < RANKS.size(); i++) {
            var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse("minecraft:zombie")).orElse(null);
            var z = type == null ? null : type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND) instanceof Mob mob ? mob : null;
            if (z == null) return "zombie not created";
            z.setPos(at.getX() + 0.5, at.getY() + 60, at.getZ() + 0.5);
            awaken(z, i, ELEMENTS[i]);
            sb.append(RANKS.get(i).name()).append(" health ").append((int) z.getMaxHealth()).append("; ");
            z.discard();
        }
        return "awakened creatures: " + sb;
    }
}
