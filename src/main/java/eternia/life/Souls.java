package eternia.life;

import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Entry point for souls on any living entity. {@code Souls.of(entity)} gives the shared {@link SoulView}
 * whether it is a player (core journal) or a creature (saved {@link CreatureSoul} attachment).
 * Server-side only: souls are authoritative state.
 */
public final class Souls {
    private Souls() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    public static final Supplier<AttachmentType<CreatureSoul>> CREATURE = ATTACHMENTS.register("creature_soul",
        () -> AttachmentType.builder(() -> CreatureSoul.UNBORN).serialize(CreatureSoul.CODEC, s -> !s.unborn()).build());

    /**
     * Share of a dead creature's current Tao its killer captures; the rest returns to the area's ambient reservoir.
     * PROVISIONAL BALANCE. Canon: kills transfer existing energy; spent energy is never created from nothing.
     */
    public static final double KILL_CAPTURE = 0.35;

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        NeoForge.EVENT_BUS.addListener(Souls::spawned);
    }

    public static SoulView of(LivingEntity e) {
        if (e instanceof ServerPlayer p) return eternia.artisans.PlayerSouls.of(p);
        return new SoulView() {
            public int capacity() { return creature(e).capacity(); }
            public int current() { return creature(e).current(); }
            public float potential() { return creature(e).potential(); }
            public int drain(int amount) {
                CreatureSoul s = creature(e);
                int taken = Math.max(0, Math.min(amount, s.current()));
                if (taken > 0) e.setData(CREATURE, s.withCurrent(s.current() - taken));
                return taken;
            }
            public int receive(int amount, boolean overflow) {
                CreatureSoul s = creature(e);
                int room = overflow ? Integer.MAX_VALUE / 4 - s.current() : Math.max(0, s.capacity() - s.current());
                int added = Math.max(0, Math.min(amount, room));
                if (added > 0) e.setData(CREATURE, s.withCurrent(s.current() + added));
                return added;
            }
        };
    }

    /** The creature's soul, created on first use (origin unknown if it predates this system). */
    public static CreatureSoul creature(LivingEntity e) {
        CreatureSoul s = e.getData(CREATURE);
        if (!s.unborn()) return s;
        s = CreatureSoul.roll(typical(e), CreatureSoul.Origin.OTHER, seed(e));
        e.setData(CREATURE, s);
        return s;
    }

    static int typical(LivingEntity e) {
        var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
        return SoulProfiles.typical(key.toString(), e.getMaxHealth());
    }

    private static long seed(LivingEntity e) {
        return e.getUUID().getMostSignificantBits() ^ Long.rotateLeft(e.getUUID().getLeastSignificantBits(), 17);
    }

    /** Records how a creature came into the world; spawner- and command-made creatures start with a small reserve. */
    private static void spawned(FinalizeSpawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer || event.getEntity().level().isClientSide()) return;
        LivingEntity e = event.getEntity();
        if (!e.getData(CREATURE).unborn()) return;
        e.setData(CREATURE, CreatureSoul.roll(typical(e), origin(event.getSpawnType().name()), seed(e)));
    }

    static CreatureSoul.Origin origin(String reason) {
        return switch (reason) {
            case "NATURAL", "CHUNK_GENERATION", "STRUCTURE", "PATROL", "EVENT" -> CreatureSoul.Origin.NATURAL;
            case "SPAWNER", "TRIAL_SPAWNER" -> CreatureSoul.Origin.SPAWNER;
            case "BREEDING" -> CreatureSoul.Origin.BRED;
            case "COMMAND", "SPAWN_ITEM_USE", "DISPENSER" -> CreatureSoul.Origin.COMMAND;
            default -> CreatureSoul.Origin.OTHER;
        };
    }

    /** How a dead soul's current Tao divides: {killer, area}. Always sums to {@code current}. */
    public static int[] split(int current, double capture, double antiFarm) {
        int total = Math.max(0, current);
        int killer = (int) Math.floor(total * Math.max(0, Math.min(1, capture)) * Math.max(0, Math.min(1, antiFarm)));
        return new int[]{killer, total - killer};
    }

    /**
     * Death of a creature killed by a player: the player captures part of the creature's actual current Tao
     * (reduced by the anti-farm ledger), the rest returns to the area. The creature's reserve is emptied, so a
     * soul cannot be harvested twice. Returns the Tao the player received.
     */
    public static int harvestKill(LivingEntity victim, ServerPlayer killer) {
        CreatureSoul s = creature(victim);
        if (s.current() <= 0) return 0;
        String type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
        int offered = (int) Math.floor(s.current() * KILL_CAPTURE);
        int afterFarm = offered <= 0 ? 0 : eternia.artisans.PlayerSouls.harvest(killer, type, offered);
        int[] parts = new int[]{afterFarm, s.current() - afterFarm};
        victim.setData(CREATURE, s.withCurrent(0));
        int got = of(killer).receive(parts[0], true);
        int unplaced = parts[0] - got;
        if (victim.level() instanceof ServerLevel level) eternia.artisans.PlayerSouls.depositAmbient(level, victim.blockPosition(), parts[1] + unplaced);
        return got;
    }
}
