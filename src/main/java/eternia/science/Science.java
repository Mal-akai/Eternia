package eternia.science;

import eternia.artisans.Ambient;
import eternia.text.Emphasis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Eternia's technology: Mana as a force of nature, the research tree, and what it lets players build. Rules: docs/SCIENCE.md. */
public final class Science {
    private Science() {}
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");
    static final DeferredBlock<Block> DESK = BLOCKS.registerBlock("research_desk", Block::new,
        () -> BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD).noOcclusion());
    static final DeferredBlock<BarMagnet> MAGNET = BLOCKS.registerBlock("bar_magnet", BarMagnet::new,
        () -> BlockBehaviour.Properties.of().strength(3f, 6f).sound(SoundType.METAL).noOcclusion());
    static final DeferredItem<BlockItem> DESK_ITEM = ITEMS.registerSimpleBlockItem(DESK), MAGNET_ITEM = ITEMS.registerSimpleBlockItem(MAGNET);
    private static BlockBehaviour.Properties wood() { return BlockBehaviour.Properties.of().strength(2f).sound(SoundType.WOOD).noOcclusion(); }
    private static BlockBehaviour.Properties metal() { return BlockBehaviour.Properties.of().strength(3f, 6f).sound(SoundType.METAL).noOcclusion(); }
    static final DeferredBlock<Machines.Shaft> SHAFT = BLOCKS.registerBlock("drive_shaft", Machines.Shaft::new, Science::metal);
    static final DeferredBlock<Block> GEARBOX = BLOCKS.registerBlock("gearbox", Block::new, Science::wood);
    static final DeferredBlock<Machines.Wheel> WIND = BLOCKS.registerBlock("wind_wheel", p -> new Machines.Wheel(p, false), Science::wood);
    static final DeferredBlock<Machines.Wheel> WATER = BLOCKS.registerBlock("water_wheel", p -> new Machines.Wheel(p, true), Science::wood);
    static final DeferredBlock<Machines.Boiler> BOILER = BLOCKS.registerBlock("steam_boiler", Machines.Boiler::new, Science::metal);
    static final DeferredBlock<Machines.Pump> PUMP = BLOCKS.registerBlock("mana_pump", Machines.Pump::new, Science::metal);
    static final DeferredBlock<Machines.Lathe> LATHE = BLOCKS.registerBlock("lathe", Machines.Lathe::new, Science::metal);
    static final DeferredBlock<Block> WARD = BLOCKS.registerBlock("iron_ward", Block::new,
        () -> BlockBehaviour.Properties.of().strength(5f, 9f).sound(SoundType.METAL));
    static final DeferredBlock<Machines.Hoist> HOIST = BLOCKS.registerBlock("hoist", Machines.Hoist::new, Science::metal);
    static final DeferredBlock<Machines.Cannon> CANNON = BLOCKS.registerBlock("cannon", Machines.Cannon::new, Science::metal);
    static final DeferredBlock<net.minecraft.world.level.block.RailBlock> RAIL = BLOCKS.registerBlock("fast_rail", net.minecraft.world.level.block.RailBlock::new,
        () -> BlockBehaviour.Properties.of().noCollision().strength(.7f).sound(SoundType.METAL));
    static final DeferredBlock<Grid.Cable> CABLE = BLOCKS.registerBlock("copper_cable", Grid.Cable::new,
        () -> BlockBehaviour.Properties.of().strength(.4f).sound(SoundType.WOOL).noOcclusion());
    static final DeferredBlock<Grid.Generator> GENERATOR = BLOCKS.registerBlock("arcana_generator", Grid.Generator::new, Science::metal);
    static final DeferredBlock<Grid.Electromagnet> ELECTROMAGNET = BLOCKS.registerBlock("electromagnet", Grid.Electromagnet::new, Science::metal);
    static final DeferredBlock<Grid.Refinery> REFINERY = BLOCKS.registerBlock("arcane_refinery", Grid.Refinery::new, Science::metal);
    static final DeferredBlock<Grid.Coil> COIL = BLOCKS.registerBlock("arc_coil", Grid.Coil::new, Science::metal);
    static final DeferredBlock<Packs.Battery> BATTERY = BLOCKS.registerBlock("mana_battery", Packs.Battery::new,
        () -> metal().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    static final DeferredBlock<Computer> COMPUTER = BLOCKS.registerBlock("rune_computer", Computer::new, () -> metal().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    private static BlockBehaviour.Properties heavy() { return metal().strength(6f, 1200f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE); }
    static final DeferredBlock<Block> URANIUM_ORE = BLOCKS.registerBlock("uranium_ore", Block::new, () -> BlockBehaviour.Properties.of().strength(4f, 3f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)),
        GRAPHITE = BLOCKS.registerBlock("graphite_block", Block::new, () -> BlockBehaviour.Properties.of().strength(2f).requiresCorrectToolForDrops().sound(SoundType.BASALT));
    static final DeferredBlock<Atom.Reactor> REACTOR = BLOCKS.registerBlock("atomic_reactor", Atom.Reactor::new, () -> heavy().lightLevel(s -> 7));
    static final DeferredBlock<Atom.Bomb> BOMB = BLOCKS.registerBlock("atom_bomb", Atom.Bomb::new, Science::heavy);
    static final DeferredBlock<Block> STAR = BLOCKS.registerBlock("star_metal_block", StarMetal::new, () -> metal().randomTicks().strength(6f, 12f).requiresCorrectToolForDrops().lightLevel(s -> 5));
    static final DeferredBlock<Neutrino.Bomb> NEUTRINO = BLOCKS.registerBlock("neutrino_bomb", Neutrino.Bomb::new, Science::heavy);
    static final DeferredBlock<Pads> PAD = BLOCKS.registerBlock("teleport_pad", Pads::new, () -> metal().lightLevel(s -> 6));
    static final DeferredBlock<Fields.Saturator> SATURATOR = BLOCKS.registerBlock("oversaturation_field", Fields.Saturator::new, Science::metal);
    static final DeferredBlock<Ring.Smasher> SMASHER = BLOCKS.registerBlock("particle_smasher", Ring.Smasher::new, Science::metal);
    static final DeferredBlock<Ring.Pipe> PIPE = BLOCKS.registerBlock("beam_pipe", Ring.Pipe::new, Science::metal);
    static final DeferredBlock<Ring.Fusion> FUSION = BLOCKS.registerBlock("fusion_reactor", Ring.Fusion::new, () -> heavy().lightLevel(s -> 9));
    static final DeferredBlock<Fields.Pacifier> PACIFIER = BLOCKS.registerBlock("pacifying_field", Fields.Pacifier::new, Science::metal);
    static final DeferredBlock<Fields.Foundry> FOUNDRY = BLOCKS.registerBlock("star_metal_foundry", Fields.Foundry::new, Science::metal);
    static final DeferredBlock<Reader> READER = BLOCKS.registerBlock("soul_reader", Reader::new, Science::metal);
    static final DeferredBlock<Garden.Forge> NTH_FORGE = BLOCKS.registerBlock("nth_forge", Garden.Forge::new, () -> heavy().lightLevel(s -> 8));
    static final DeferredBlock<Garden.Core> CORE = BLOCKS.registerBlock("garden_core", Garden.Core::new, () -> metal().lightLevel(s -> 12));
    static final DeferredBlock<Garden.Nullifier> NULLIFIER = BLOCKS.registerBlock("nullifying_field", Garden.Nullifier::new, Science::metal);
    static final DeferredBlock<Garden.Decayer> DECAYER = BLOCKS.registerBlock("decaying_field", Garden.Decayer::new, Science::metal);
    static final DeferredBlock<Reader.Deep> NTH_READER = BLOCKS.registerBlock("nth_reader", Reader.Deep::new, () -> metal().lightLevel(s -> 5));
    static final DeferredBlock<Stars.Emitter> EMITTER = BLOCKS.registerBlock("hard_light_emitter", Stars.Emitter::new, () -> metal().lightLevel(s -> 6));
    static final DeferredBlock<Stars.HardLight> HARD_LIGHT = BLOCKS.registerBlock("hard_light", Stars.HardLight::new, () -> BlockBehaviour.Properties.of().strength(3f, 60f).sound(SoundType.AMETHYST).noOcclusion().noLootTable()
        .lightLevel(s -> 9).isSuffocating((s, l, q) -> false).isRedstoneConductor((s, l, q) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
    static final DeferredBlock<Stars.Engine> ENGINE = BLOCKS.registerBlock("star_engine", Stars.Engine::new, () -> heavy().lightLevel(s -> 8));
    static final DeferredBlock<Stars.Dormancy> DORMANCY = BLOCKS.registerBlock("anti_energy_field", Stars.Dormancy::new, Science::metal);
    static final DeferredBlock<Second> SECOND = BLOCKS.registerBlock("second_self", Second::new, () -> heavy().lightLevel(s -> 5));
    static final DeferredBlock<Stars.Singularity> SINGULARITY = BLOCKS.registerBlock("singularity_bomb", Stars.Singularity::new, Science::heavy);
    static final DeferredBlock<Landworks.Weather> WEATHER = BLOCKS.registerBlock("weather_machine", Landworks.Weather::new, () -> heavy().noOcclusion().lightLevel(s -> 6));
    static final DeferredBlock<Landworks.Shaper> SHAPER = BLOCKS.registerBlock("land_shaper", Landworks.Shaper::new, () -> heavy().noOcclusion().lightLevel(s -> 8));
    static final DeferredBlock<Landworks.Tap> TAP = BLOCKS.registerBlock("volcano_tap", Landworks.Tap::new, () -> heavy().noOcclusion().lightLevel(s -> 5));
    static final DeferredBlock<Automation.Rig> RIG = BLOCKS.registerBlock("drill_rig", Automation.Rig::new, () -> heavy().noOcclusion());
    static final DeferredBlock<Automation.Blower> BLOWER = BLOCKS.registerBlock("blower", Automation.Blower::new, () -> metal().noOcclusion());
    static final DeferredBlock<Automation.ArcFurnace> ARC_FURNACE = BLOCKS.registerBlock("arc_furnace", Automation.ArcFurnace::new, () -> heavy().noOcclusion().lightLevel(s -> s.getValue(Automation.Maker.LIT) ? 14 : 0));
    static final DeferredBlock<Automation.Assembler> ASSEMBLER = BLOCKS.registerBlock("assembler", Automation.Assembler::new, () -> metal().noOcclusion().lightLevel(s -> s.getValue(Automation.Maker.LIT) ? 7 : 0));
    static final DeferredBlock<Automation.Tube> TUBE = BLOCKS.registerBlock("air_tube", Automation.Tube::new, () -> BlockBehaviour.Properties.of().strength(.4f).sound(SoundType.GLASS).noOcclusion());
    static final DeferredItem<Item> PART = ITEMS.registerItem("xenari_part", p -> new Xenari.Part(p.stacksTo(16)));
    static final DeferredItem<Stars.Mirror> MIRROR = ITEMS.registerItem("sun_mirror", p -> new Stars.Mirror(p.stacksTo(16)));
    static final DeferredItem<Stars.Blade> LIGHT_BLADE = ITEMS.registerItem("light_blade", p -> new Stars.Blade(p.stacksTo(1).attributes(net.minecraft.world.item.component.ItemAttributeModifiers.builder()
        .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 17, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
        .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED, new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND).build())));
    static final DeferredItem<Craft.Kit> STARSHIP_ITEM = ITEMS.registerItem("starship", p -> new Craft.Kit(p.stacksTo(1), Science::star, 4,
        "Seats **6**. Put **Heavy Hydrogen in its hold** (sneak and right-click).", "**W A S D** flies, **Jump** up, **Sprint** down. Climb to **420** to reach **the world of the Xenari**."));
    public static Block nthForge() { return NTH_FORGE.get(); }
    static final DeferredBlock<Lab> LAB = BLOCKS.registerBlock("gene_lab", Lab::new, Science::metal);
    static final DeferredItem<SoulJar> JAR = ITEMS.registerItem("soul_jar", p -> new SoulJar(p.stacksTo(1)));
    static final DeferredItem<BlockItem> NEUTRINO_ITEM = ITEMS.registerSimpleBlockItem(NEUTRINO), FUSION_ITEM = ITEMS.registerSimpleBlockItem(FUSION);
    static final DeferredItem<Item> DEUTERIUM = ITEMS.registerSimpleItem("heavy_hydrogen", () -> new Item.Properties().stacksTo(16));
    static final DeferredItem<Lab.Syringe> SYRINGE = ITEMS.registerItem("syringe", p -> new Lab.Syringe(p.stacksTo(1)));
    static final DeferredItem<Lab.Serum> SERUM = ITEMS.registerItem("gene_serum", p -> new Lab.Serum(p.stacksTo(1)));
    static final DeferredItem<BlockItem> GRAPHITE_ITEM = ITEMS.registerSimpleBlockItem(GRAPHITE), URANIUM_ORE_ITEM = ITEMS.registerSimpleBlockItem(URANIUM_ORE), REACTOR_ITEM = ITEMS.registerSimpleBlockItem(REACTOR), BOMB_ITEM = ITEMS.registerSimpleBlockItem(BOMB, () -> new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> URANIUM = ITEMS.registerSimpleItem("raw_uranium"), ENRICHED = ITEMS.registerSimpleItem("enriched_uranium"), ROD_ITEM = ITEMS.registerSimpleItem("fuel_rod", () -> new Item.Properties().stacksTo(16)),
        SPENT_ROD = ITEMS.registerSimpleItem("spent_fuel_rod", () -> new Item.Properties().stacksTo(16)), GEIGER = ITEMS.registerSimpleItem("geiger_counter", () -> new Item.Properties().stacksTo(1));
    static final DeferredItem<Packs.Pack> BATTERY_ITEM = ITEMS.registerItem("mana_battery", p -> new Packs.Pack(BATTERY.get(), p.stacksTo(1).useBlockDescriptionPrefix()));
    private static final net.minecraft.tags.TagKey<Block> DRILLS = net.minecraft.tags.BlockTags.create(net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "mineable/power_drill"));
    static final DeferredItem<Packs.Drill> DRILL = ITEMS.registerItem("power_drill", p -> new Packs.Drill(p.tool(new net.minecraft.world.item.ToolMaterial(
        net.minecraft.tags.BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1500, 12, 2, 10, Suit.PLATE.repairIngredient()), DRILLS, 2, -2.8f, 0)));
    static final DeferredItem<Coilgun> COILGUN = ITEMS.registerItem("coilgun", p -> new Coilgun(p.durability(500)));
    static final DeferredItem<Jammer.Breaker> BREAKER = ITEMS.registerItem("spell_breaker", p -> new Jammer.Breaker(p.stacksTo(1)));
    private static DeferredItem<Suit.Plate> exo(String name, net.minecraft.world.item.equipment.ArmorType t) { return ITEMS.registerItem("exo_" + name, p -> new Suit.Plate(p.humanoidArmor(Suit.PLATE, t))); }
    static final java.util.List<DeferredItem<Suit.Plate>> EXO = java.util.List.of(exo("helmet", net.minecraft.world.item.equipment.ArmorType.HELMET), exo("chestplate", net.minecraft.world.item.equipment.ArmorType.CHESTPLATE),
        exo("leggings", net.minecraft.world.item.equipment.ArmorType.LEGGINGS), exo("boots", net.minecraft.world.item.equipment.ArmorType.BOOTS));
    static final DeferredItem<Garden.Phase> PHASE = ITEMS.registerItem("phase_chestplate", p -> new Garden.Phase(p.humanoidArmor(new net.minecraft.world.item.equipment.ArmorMaterial(60, Suit.PLATE.defense(), 15,
        Suit.PLATE.equipSound(), 2, .05f, Suit.PLATE.repairIngredient(), net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia", "phase"))), net.minecraft.world.item.equipment.ArmorType.CHESTPLATE)));
    static final DeferredItem<Worker.Kit> WORKER_ITEM = ITEMS.registerItem("rune_golem", p -> new Worker.Kit(p.stacksTo(1)));
    static final DeferredItem<Worker.Tablet> TABLET = ITEMS.registerItem("order_tablet", p -> new Worker.Tablet(p.stacksTo(1)));
    static final DeferredItem<Item> BOLT = ITEMS.registerSimpleItem("iron_bolt"), IRON_SHOT = ITEMS.registerSimpleItem("iron_shot"), COPPER_SHOT = ITEMS.registerSimpleItem("copper_shot"),
        BALL = ITEMS.registerSimpleItem("cannonball", () -> new Item.Properties().stacksTo(16));
    static final DeferredItem<Guns.Repeater> REPEATER = ITEMS.registerItem("repeating_crossbow", p -> new Guns.Repeater(p.durability(500)));
    static final DeferredItem<Guns.Rifle> RIFLE = ITEMS.registerItem("rifle", p -> new Guns.Rifle(p.durability(400)));
    static final DeferredItem<Craft.Kit> AIRSHIP_ITEM = ITEMS.registerItem("airship", p -> new Craft.Kit(p.stacksTo(1), Science::ship, 6,
        "Seats **4**. Put **coal in its hold** (sneak and right-click).", "**Jump** burns to rise, **Sprint** vents to sink, **W A S D** steers."));
    static final DeferredItem<Craft.Kit> CAR_ITEM = ITEMS.registerItem("car", p -> new Craft.Kit(p.stacksTo(1), Science::car, 2,
        "Seats **4**. Put **coal in its boot** (sneak and right-click).", "**W A S D** drives, **Jump** brakes. **Roads are faster than grass**, and ice is slippery."));
    static final DeferredItem<Craft.Kit> BIKE_ITEM = ITEMS.registerItem("motorbike", p -> new Craft.Kit(p.stacksTo(1), Science::bike, 2,
        "Seats **2**. Put **coal in its bags** (sneak and right-click).", "**W A S D** drives, **Jump** brakes. Quicker off the mark than a car, and turns tighter."));
    static final DeferredItem<Craft.Kit> BOAT_ITEM = ITEMS.registerItem("motorboat", p -> new Craft.Kit(p.stacksTo(1), Science::boat, 1,
        "Seats **3**. Put **coal in its locker** (sneak and right-click).", "**W A S D** drives. It goes one and a half times as fast as a rowing boat."));
    static final DeferredItem<Arcs.Gauntlet> GAUNTLET = ITEMS.registerItem("arc_gauntlet", p -> new Arcs.Gauntlet(p.durability(600)));
    static final DeferredItem<Item> SCANNER = ITEMS.registerSimpleItem("mind_scanner", () -> new Item.Properties().stacksTo(1));
    private static net.minecraft.world.entity.EntityType<Airship> ship() { return AIRSHIP.get(); }
    private static net.minecraft.world.entity.EntityType<Motor> car() { return CAR.get(); }
    private static net.minecraft.world.entity.EntityType<Motor> bike() { return BIKE.get(); }
    private static net.minecraft.world.entity.EntityType<Motor> boat() { return BOAT.get(); }
    private static net.minecraft.world.entity.EntityType<Starship> star() { return STARSHIP.get(); }
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");
    static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<Airship>> AIRSHIP =
        ENTITIES.<Airship>registerEntityType("airship", Airship::new, net.minecraft.world.entity.MobCategory.MISC, b -> b.sized(2.6f, 1.1f).clientTrackingRange(12).updateInterval(2));
    private static net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<Motor>> motor(String name, Motor.Kind kind, float wide, float high) {
        return ENTITIES.<Motor>registerEntityType(name, (t, l) -> new Motor(t, l, kind), net.minecraft.world.entity.MobCategory.MISC, b -> b.sized(wide, high).clientTrackingRange(12).updateInterval(1));
    }
    static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<Motor>>
        CAR = motor("car", Motor.Kind.CAR, 1.9f, 1.3f), BIKE = motor("motorbike", Motor.Kind.BIKE, .9f, 1.1f), BOAT = motor("motorboat", Motor.Kind.BOAT, 1.8f, .7f);
    static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<Worker>> WORKER =
        ENTITIES.<Worker>registerEntityType("rune_golem", Worker::new, net.minecraft.world.entity.MobCategory.MISC, b -> b.sized(.9f, 1.7f).clientTrackingRange(10));
    static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<Starship>> STARSHIP =
        ENTITIES.<Starship>registerEntityType("starship", Starship::new, net.minecraft.world.entity.MobCategory.MISC, b -> b.sized(3f, 1.8f).clientTrackingRange(16).updateInterval(1));
    static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<Xenari>> XENARI =
        ENTITIES.<Xenari>registerEntityType("xenari", Xenari::new, net.minecraft.world.entity.MobCategory.CREATURE, b -> b.sized(.6f, 2.3f).eyeHeight(2.05f).clientTrackingRange(10));
    private static final java.util.List<DeferredItem<BlockItem>> MACHINES = java.util.stream.Stream.of(SHAFT, GEARBOX, WIND, WATER, BOILER, PUMP, LATHE, WARD, HOIST, RAIL, CANNON, GENERATOR, CABLE, ELECTROMAGNET, REFINERY, COIL, COMPUTER, STAR, FOUNDRY, PACIFIER, READER, LAB, PAD, SATURATOR, SMASHER, PIPE, NTH_FORGE, CORE, NULLIFIER, DECAYER, NTH_READER, EMITTER, ENGINE, DORMANCY, SECOND, SINGULARITY, WEATHER, SHAPER, TAP, RIG, BLOWER, TUBE, ARC_FURNACE, ASSEMBLER).map(ITEMS::registerSimpleBlockItem).toList();
    static final DeferredItem<Item> PARTS = ITEMS.registerSimpleItem("machine_parts");
    static final DeferredItem<Item> LENS = ITEMS.registerSimpleItem("scholars_lens", () -> new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> GAUGE = ITEMS.registerSimpleItem("mana_gauge", () -> new Item.Properties().stacksTo(1));

    public static void register(IEventBus bus) {
        TABS.register("science", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.science"))
            .icon(() -> new ItemStack(GAUGE.get())).displayItems((params, out) -> {
                out.accept(DESK_ITEM.get()); out.accept(PARTS.get()); out.accept(MAGNET_ITEM.get()); MACHINES.forEach(m -> out.accept(m.get())); out.accept(BATTERY_ITEM.get()); out.accept(LENS.get()); out.accept(GAUGE.get());
                for (var i : java.util.List.of(REPEATER, BOLT, RIFLE, IRON_SHOT, COPPER_SHOT, BALL, GAUNTLET, SCANNER, DRILL, COILGUN, BREAKER, EXO.get(0), EXO.get(1), EXO.get(2), EXO.get(3), WORKER_ITEM, TABLET, URANIUM_ORE_ITEM, URANIUM, ENRICHED, GRAPHITE_ITEM, ROD_ITEM, SPENT_ROD, REACTOR_ITEM, GEIGER, BOMB_ITEM, SYRINGE, FUSION_ITEM, DEUTERIUM, NEUTRINO_ITEM, JAR, PHASE, MIRROR, LIGHT_BLADE, PART, STARSHIP_ITEM, CAR_ITEM, BIKE_ITEM, BOAT_ITEM, AIRSHIP_ITEM)) out.accept(i.get());
            }).build());
        BLOCKS.register(bus); ITEMS.register(bus); TABS.register(bus); ENTITIES.register(bus);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) ScienceClient.install(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e) -> { e.put(WORKER.get(), Worker.attributes().build()); e.put(XENARI.get(), Xenari.attributes().build()); });
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e) -> e.register(XENARI.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (t, l, why, at, r) -> l.getBlockState(at.below()).isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP), net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(ScienceSync.TYPE, ScienceSync.CODEC, (m, c) -> eternia.codex.SciencePanel.receive(m));
            r.playToServer(ScienceSync.Ask.TYPE, ScienceSync.Ask.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) Research.ask(p, m); });
        });
        var game = NeoForge.EVENT_BUS;
        game.addListener(Research::tick);
        game.addListener((net.neoforged.neoforge.event.tick.PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.isAlive()) { Minds.warn(p); Suit.tick(p); Second.tick(p); if (p.tickCount % 20 == 0 && !eternia.dev.Mock.is(p)) { Voids.second(p); Atom.second(p); SoulJar.second(p); Stars.weigh(p); Research.earns(p); } } });
        game.addListener(Packs::dig);
        game.addListener(Jammer::hurt);
        game.addListener(Fields.Pacifier::hurt);
        game.addListener(Garden.Nullifier::hurt);
        game.addListener(net.neoforged.bus.api.EventPriority.LOW, Stars.Blade::hurt);
        game.addListener(net.neoforged.bus.api.EventPriority.LOW, Garden.Phase::hurt);
        game.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { Lab.settle(p); if (!e.isEndConquered() && !eternia.dev.Mock.is(p)) Second.died(p); } });
        game.addListener(Shots::found);
        game.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p)) { Research.sync(p, false); Lab.settle(p); } });
        game.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel l) ManaField.of(l).turn(l, l.getGameTime());
            if (e.getLevel() instanceof ServerLevel l) { Shots.tick(l); Atom.step(l); }
        });
        game.addListener(Wards::hurt);
        game.addListener(Guns::hurt);
        game.addListener(Guns::gone);
        game.addListener(Transport::cart);
        game.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.isAlive() && !eternia.dev.Mock.is(p) && (e.getSource().getEntity() instanceof net.minecraft.world.entity.monster.Phantom || e.getSource().getEntity() instanceof net.minecraft.world.entity.monster.Vex)) Research.quest(p, "s5");
            if (e.getEntity() instanceof ServerPlayer p && p.isAlive() && e.getSource().getEntity() instanceof net.minecraft.world.entity.monster.Creeper && !eternia.dev.Mock.is(p)) Research.quest(p, "w2");
            if (e.getSource().getEntity() instanceof ServerPlayer p && p != e.getEntity() && !eternia.dev.Mock.is(p) && Jammer.casting(e.getEntity())) Research.quest(p, "f4");
        });
        game.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> ScienceCommand.register(e.getDispatcher()));
        game.addListener((net.neoforged.neoforge.event.entity.living.LivingDeathEvent e) -> {
            if (e.getSource().getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p) && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType()).toString().equals("eternia:mistkite"))
                Research.quest(p, "p2");
            if (e.getSource().getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p)) switch (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType()).toString()) {
                case "eternia:gloam_spinner" -> Research.quest(p, "b6");
                case "eternia:dawn_colossus" -> Research.quest(p, "p6");
                default -> {}
            }
            if (e.getSource().getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p) && e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow a
                && (a.getPersistentData().getBooleanOr("eterniaBolt", false) || a.getWeaponItem() != null && a.getWeaponItem().is(net.minecraft.world.item.Items.CROSSBOW)) && p.distanceTo(e.getEntity()) >= 30)
                Research.quest(p, "w1");
            var source = e.getSource();
            if (e.getEntity() instanceof net.minecraft.world.entity.monster.Enemy && e.getEntity().isInWaterOrRain() && e.getEntity().level() instanceof ServerLevel l) {
                if (source.is(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT)) Research.nearby(l, e.getEntity().blockPosition(), "w3");
                else if (source.getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p) && (source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC) || source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC))) Research.quest(p, "w3");
            }
        });
        game.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.world.entity.animal.golem.IronGolem g && g.isPlayerCreated() && g.tickCount < 2 && !e.loadedFromDisk() && e.getLevel() instanceof ServerLevel l) Research.nearby(l, g.blockPosition(), "s4");
            if (!(e.getEntity() instanceof net.minecraft.world.entity.LightningBolt b) || !(e.getLevel() instanceof ServerLevel l)) return;
            var at = BlockPos.containing(b.getX(), b.getY() - 1e-6, b.getZ());
            if (eternia.world.Loaded.at(l, at) && l.getBlockState(at).getBlock() instanceof net.minecraft.world.level.block.LightningRodBlock) Research.nearby(l, at, "p3");
        });
        game.addListener((net.neoforged.neoforge.event.entity.living.MobEffectEvent.Added e) -> {
            if (e.getEntity() != e.getEffectSource() && e.getEffectInstance().is(net.minecraft.world.effect.MobEffects.WEAKNESS)
                && (e.getEffectSource() instanceof ServerPlayer p ? p : e.getEffectSource() instanceof net.minecraft.world.entity.projectile.Projectile x && x.getOwner() instanceof ServerPlayer o ? o : null) instanceof ServerPlayer by && !eternia.dev.Mock.is(by)) Research.quest(by, "f5");
        });
        game.addListener((net.neoforged.neoforge.event.entity.living.LivingConversionEvent.Post e) -> {
            if (e.getEntity() instanceof net.minecraft.world.entity.monster.zombie.ZombieVillager && e.getOutcome() instanceof net.minecraft.world.entity.npc.villager.Villager && e.getEntity().level() instanceof ServerLevel l) Research.cured(l, e.getEntity().blockPosition());
        });
        game.addListener((net.neoforged.neoforge.event.level.block.BreakBlockEvent e) -> { if (e.getPlayer() instanceof ServerPlayer p && !p.isCreative() && e.getState().is(URANIUM_ORE.get())) Research.uranium(p); });
        game.addListener(Science::use);
        game.addListener(Science::look);
        game.addListener(Science::air);
    }

    private static void tell(ServerPlayer p, String text) { p.sendOverlayMessage(Emphasis.CHAT.of(text)); }
    private static String number(double n) { return n < 10 && n > 0 ? String.format(java.util.Locale.ROOT, "%.1f", n) : Long.toString(Math.round(n)); }

    private static void use(PlayerInteractEvent.RightClickBlock e) {
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        var l = e.getLevel();
        var at = e.getPos();
        var state = l.getBlockState(at);
        var held = e.getItemStack();
        boolean desk = state.is(DESK.get()) && !e.getEntity().isShiftKeyDown(), tool = held.is(LENS.get()) || held.is(GAUGE.get()), fill = held.is(GAUNTLET.get()) && Metals.capacity(state) > 0 && !e.getEntity().isShiftKeyDown();
        boolean spell = state.is(COMPUTER.get()) && !Computer.scroll(held).isEmpty(), tablet = held.is(TABLET.get());
        boolean lab = state.is(LAB.get()) && (held.is(SYRINGE.get()) || held.is(net.minecraft.world.item.Items.AMETHYST_BLOCK) || held.is(net.minecraft.world.item.Items.GOLDEN_CARROT) || held.is(net.minecraft.world.item.Items.ECHO_SHARD));
        boolean bomb = state.getBlock() instanceof Atom.Bomb && held.isEmpty();
        boolean drink = held.isEmpty() && e.getEntity().isShiftKeyDown() && Metals.capacity(state) > 0;
        // An empty hand asks a machine how it is doing. A boiler also takes a bucket of water. Anything else is placed as usual.
        var machine = state.getBlock() instanceof Machines.Working w && (held.isEmpty() || w instanceof Landworks.Paged && !e.getEntity().isShiftKeyDown() || w instanceof Machines.Boiler && held.is(net.minecraft.world.item.Items.WATER_BUCKET)) ? w : null;
        boolean phase = held.isEmpty() && e.getEntity().isShiftKeyDown() && !(machine instanceof Pads) && Garden.Phase.worn(e.getEntity());
        boolean show = state.is(ASSEMBLER.get()) && !held.isEmpty() && !e.getEntity().isShiftKeyDown() && e.getFace() != null && e.getFace().getAxis().isHorizontal();
        if (!show && !phase && !desk && !tool && !drink && !fill && !spell && !tablet && !bomb && !lab && machine == null) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
        if (show) { tell(p, Automation.Assembler.learn(p.level(), at, held, Works.of(p.level()))); return; }
        if (phase) { String said = Garden.Phase.step(p); if (said != null) tell(p, said); return; }
        if (machine instanceof Pads && p.isShiftKeyDown()) { tell(p, Pads.link(p, at, Works.of(p.level()))); return; }
        if (machine != null && p.isShiftKeyDown()) { String said = machine.sneak(p, state, at); if (said != null) { tell(p, said); return; } }
        if (machine instanceof Landworks.Paged) { eternia.land.Lands.open(p, at); return; }
        if (machine != null) { tell(p, Machines.use(p, machine, state, at)); return; }
        if (lab) { tell(p, Lab.load(p, held, at)); return; }
        if (bomb) { tell(p, Atom.Bomb.use(p, at, state)); return; }
        if (desk) { Research.sync(p, true); return; }
        if (spell) { tell(p, Computer.load(p, held, at)); return; }
        if (tablet) { tell(p, Worker.Tablet.click(p, held, at, e.getFace() == null ? net.minecraft.core.Direction.UP : e.getFace())); return; }
        if (fill) { tell(p, Arcs.Gauntlet.fill(p, held, at)); return; }
        if (held.is(LENS.get())) { tell(p, metal(p.level(), at)); return; }
        if (held.is(GAUGE.get())) { tell(p, Metals.capacity(state) > 0 ? charge(p.level(), at) : land(p)); return; }
        int got = ManaField.of(p.level()).drink(p, at);
        if (got > 0) tell(p, "{+You drew " + got + " Mana} from the iron.");
        else if (ManaField.held(p.level(), at) >= 1) tell(p, "Your **Mana is full**.");
    }

    /** What a lens sees in a block. */
    static String metal(ServerLevel l, BlockPos at) {
        var s = l.getBlockState(at);
        double cap = Metals.capacity(s), good = Metals.conducts(s);
        if (cap > 0) return "**Ferromagnetic.** Holds up to **" + number(cap) + " Mana** and leaks it slowly. " + (ManaField.held(l, at) >= .5 ? "{+It is glowing.}" : "It is dark.");
        if (good > 0) return "**Conductor.** Carries arcana and stores none. **" + Math.round(good * 100) + "%** as good as copper.";
        if (s.getBlock() instanceof BarMagnet) return "**Magnet.** The **white end (−)** pulls Mana in. The **red end (+)** pushes it away.";
        return "This does **nothing** with Mana.";
    }
    static String charge(ServerLevel l, BlockPos at) {
        double cap = Metals.capacity(l.getBlockState(at)), held = ManaField.held(l, at), pull = ManaField.pull(l, at);
        String why = Metals.hot(l, at) ? "{-Too hot to hold any.}" : pull > .05 ? "{+A south pole is filling it.}" : pull < -.05 ? "{-A north pole is emptying it.}" : held > 0 ? "It is leaking." : "It is empty.";
        return "**" + number(held) + " of " + number(cap) + " Mana.** " + why;
    }
    private static String land(ServerPlayer p) {
        String out = "The land here holds **" + Ambient.land(p.level(), p.blockPosition()) + " of " + Ambient.landCap() + " Mana**.";
        var to = ManaField.of(p.level()).strongest(p.blockPosition());
        if (to == null) return out;
        int dx = to.getX() - p.getBlockX(), dz = to.getZ() - p.getBlockZ();
        String way = (Math.abs(dz) * 2 < Math.abs(dx) ? "" : dz > 0 ? "south" : "north") + (Math.abs(dx) * 2 < Math.abs(dz) ? "" : dx > 0 ? "east" : "west");
        return out + " The needle points **" + (dx == 0 && dz == 0 ? to.getY() > p.getBlockY() ? "up" : "down" : way) + "**.";
    }
    private static void air(PlayerInteractEvent.RightClickItem e) {
        boolean geiger = e.getItemStack().is(GEIGER.get());
        if (!geiger && !e.getItemStack().is(GAUGE.get())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getEntity() instanceof ServerPlayer p) tell(p, geiger ? Atom.counter(p) : land(p));
    }
    private static void look(PlayerInteractEvent.EntityInteract e) {
        boolean mind = e.getItemStack().is(SCANNER.get()), blood = e.getItemStack().is(SYRINGE.get());
        if (!mind && !blood && !e.getItemStack().is(LENS.get()) || !(e.getTarget() instanceof LivingEntity seen)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (blood) tell(p, Lab.Syringe.draw(p, e.getItemStack(), seen));
        else if (mind) tell(p, Minds.read(seen, p));
        else {
            Research.studied(p, seen);
            tell(p, "**" + seen.getName().getString() + "** • **" + number(seen.getHealth()) + " of " + number(seen.getMaxHealth()) + " health** • " + seen.getArmorValue() + " armour");
        }
    }
    /** An arc from a place to an enemy and on to the ones beside it, each a little weaker: what an Arc Tower does. */
    public static void arc(ServerLevel l, net.minecraft.world.phys.Vec3 from, net.minecraft.world.entity.LivingEntity first, double damage, int most, java.util.function.Predicate<net.minecraft.world.entity.LivingEntity> next) { Arcs.strike(l, from, first, damage, Arcs.Tip.LIGHTNING, l.damageSources().lightningBolt(), most, next); }
    /** Whether a player has researched something of the technology tree. */
    /** For the launch test. */
    public static net.minecraft.world.level.block.state.BlockState shaper() { return SHAPER.get().defaultBlockState(); }
    public static net.minecraft.world.level.block.state.BlockState weatherer() { return WEATHER.get().defaultBlockState(); }
    /** Watts a machine used in the last second. */
    public static double running(ServerLevel l, BlockPos at) { return Works.of(l).watts(at); }
    public static boolean knows(ServerPlayer p, String id) { return Research.knows(p, id); }
}
