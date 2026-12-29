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
        () -> AttachmentType.builder(() -> CreatureSoul.UNBORN).serialize(CreatureSoul.CODEC, s -> !s.unborn()).copyOnDeath().build());

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        NeoForge.EVENT_BUS.addListener(Souls::spawned);
        Growth.register();
        Instincts.register();
        Folk.register(bus);
        eternia.evolution.Evolution.register();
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
        s = roll(e, CreatureSoul.Origin.OTHER);
        e.setData(CREATURE, s);
        return s;
    }

    private static CreatureSoul roll(LivingEntity e, CreatureSoul.Origin origin) {
        return Folk.is(e) ? CreatureSoul.rollPerson(typical(e), origin, seed(e)) : CreatureSoul.roll(typical(e), origin, seed(e));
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
        if (event.getEntity().level().isClientSide()) return;
        LivingEntity e = event.getEntity();
        if (!e.getData(CREATURE).unborn()) return;
        e.setData(CREATURE, roll(e, origin(event.getSpawnType().name())));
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

    /**
     * Extracts energy from a dying creature for {@code taker} using {@code method}. The taker gains the extracted
     * part (anti-farm applied for players); everything else, including anything the taker could not hold, leaves
     * with the soul to Gaia's artificial sun. The creature's reserve is emptied so it can never be harvested twice;
     * its identity is untouched. Returns the Tao the taker received.
     */
    public static int extract(LivingEntity victim, LivingEntity taker, Extraction method) {
        CreatureSoul s = creature(victim);
        int available = s.current();
        if (available <= 0) return 0;
        int offered = (int) Math.floor(available * method.efficiency);
        if (offered > 0 && method.antiFarm && taker instanceof ServerPlayer p) {
            String type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString();
            offered = eternia.artisans.PlayerSouls.harvest(p, type, offered);
            // What a ghoul takes counts in full, even when Systemus lets its soul hold only 10 of it.
            eternia.race.Undeath.absorbed(p, offered);
        }
        victim.setData(CREATURE, s.withCurrent(0));
        int got = offered > 0 ? of(taker).receive(offered, true) : 0;
        if (victim.level() instanceof ServerLevel level) GaiaSun.get(level.getServer()).receive(available - got);
        return got;
    }

    /** Takes {@code method}'s share from a dead creature for a creature that ate it; the rest leaves with the soul. */
    static int take(LivingEntity victim, Extraction method) {
        CreatureSoul s = creature(victim);
        if (s.current() <= 0) return 0;
        int[] split = method.split(s.current(), 1);
        victim.setData(CREATURE, s.withCurrent(0));
        if (victim.level() instanceof ServerLevel level) GaiaSun.get(level.getServer()).receive(split[1]);
        return split[0];
    }

    /** Ordinary kill by a player: the automatic partial Tao gain. */
    public static int harvestKill(LivingEntity victim, ServerPlayer killer) { return extract(victim, killer, Extraction.ORDINARY_KILL); }
}
