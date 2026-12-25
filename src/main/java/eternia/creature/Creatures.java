package eternia.creature;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Eternia's creatures, registered under the "eternia" namespace. Client rendering lives in CreaturesClient. */
public final class Creatures {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");
    static final DeferredRegister.Items EGGS = DeferredRegister.createItems("eternia");
    static final DeferredRegister<net.minecraft.world.item.CreativeModeTab> TABS = DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, "eternia");
    static final java.util.List<net.neoforged.neoforge.registries.DeferredItem<net.minecraft.world.item.Item>> EGG_ITEMS = new java.util.ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<RigTest>> RIG_TEST =
        ENTITIES.registerEntityType("rig_test", RigTest::new, MobCategory.CREATURE, b -> b.sized(1.0f, 1.4f));

    public static final DeferredHolder<EntityType<?>, EntityType<GrayboxDragon>> GRAYBOX_DRAGON =
        ENTITIES.registerEntityType("graybox_dragon", GrayboxDragon::new, MobCategory.CREATURE, b -> b.sized(2.4f, 2.2f));

    /** Look sample of the heavy fire dragon; see {@link SlagbackDragon}. */
    public static final DeferredHolder<EntityType<?>, EntityType<SlagbackDragon>> SLAGBACK_DRAGON =
        ENTITIES.registerEntityType("slagback_dragon", SlagbackDragon::new, MobCategory.CREATURE, b -> b.sized(3.6f, 3.4f).fireImmune());

    /** The living-world roster (issue #16), one entity type and spawn egg per species in creatures.json. */
    public static final Map<String, DeferredHolder<EntityType<?>, EntityType<Beast>>> BEASTS = new LinkedHashMap<>();
    static {
        for (Roster.Def d : Roster.ALL.values()) {
            var holder = ENTITIES.registerEntityType(d.id(), Beast::new, MobCategory.valueOf(d.category()), b -> {
                b.sized(d.width(), d.height()).clientTrackingRange(d.tier() >= 4 ? 12 : 8);
                if (!d.realm().equals("overworld") || d.has("hit:fire") || d.has("burn")) b.fireImmune();
                return b;
            });
            BEASTS.put(d.id(), holder);
            EGG_ITEMS.add(EGGS.registerItem(d.id() + "_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(holder.get()))));
        }
    }

    public Creatures(IEventBus bus) {
        ENTITIES.register(bus);
        EGGS.register(bus);
        TABS.register("creatures", () -> net.minecraft.world.item.CreativeModeTab.builder()
            .title(net.minecraft.network.chat.Component.literal("Eternia • Creatures"))
            .icon(() -> new net.minecraft.world.item.ItemStack(EGG_ITEMS.get(0).get()))
            .displayItems((params, out) -> EGG_ITEMS.forEach(e -> out.accept(e.get()))).build());
        TABS.register(bus);
        eternia.vfx.SpellFx.register(bus);
        bus.addListener(Creatures::attributes);
        bus.addListener(Creatures::placements);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) CreaturesClient.install(bus);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(RIG_TEST.get(), RigTest.attributes().build());
        event.put(GRAYBOX_DRAGON.get(), GrayboxDragon.attributes().build());
        event.put(SLAGBACK_DRAGON.get(), GrayboxDragon.attributes().build());
        for (var e : BEASTS.entrySet()) event.put(e.getValue().get(), Beast.attributes(Roster.ALL.get(e.getKey())).build());
    }

    /** Where each species may appear: on ground for walkers, in water for swimmers; hunters only in the dark on the surface. */
    private static void placements(RegisterSpawnPlacementsEvent event) {
        for (var e : BEASTS.entrySet()) {
            Roster.Def d = Roster.ALL.get(e.getKey());
            event.register(e.getValue().get(), d.swims() ? SpawnPlacementTypes.NO_RESTRICTIONS : SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (type, level, reason, pos, random) -> {
                    if (d.swims()) return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER);
                    BlockPos below = pos.below();
                    if (!level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) return false;
                    if (d.aggressive()) {
                        if (level.getDifficulty() == Difficulty.PEACEFUL) return false;
                        if (d.realm().equals("overworld") && level.getMaxLocalRawBrightness(pos) > 7) return false;
                    }
                    // Rare elites: most rolls are refused so they stay single and uncommon.
                    return d.tier() < 4 || random.nextInt(d.tier() == 4 ? 3 : 6) == 0;
                }, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }
}
