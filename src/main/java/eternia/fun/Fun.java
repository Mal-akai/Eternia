package eternia.fun;

import eternia.creation.Creation;
import eternia.creation.WhiteRoom;
import eternia.rewards.Rewards;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Fun that needs no knowledge and no trigger (GOD/Noxys, 29 Dec 2026: "surface level content for the kiddos", "shiney
 * keys to dangle in their face"): things that come to the player or that anyone would poke. Goldie and the balloon
 * present turn up by themselves, boing shrooms stand in the open, the Gobbler takes tokens for prizes, kills in a row
 * are cheered, and {@link Coach} says which button to press when it matters. Rules: docs/INSTANT_FUN.md.
 * Art, loot tables and names come from tools/generate_fun.py. All numbers are provisional.
 */
public final class Fun {
    private Fun() {}

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "eternia");
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");

    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("eternia", path); }
    private static ResourceKey<EntityType<?>> entity(String path) { return ResourceKey.create(Registries.ENTITY_TYPE, id(path)); }

    public static final DeferredHolder<EntityType<?>, EntityType<Goldie>> GOLDIE = ENTITIES.register("goldie", () ->
        EntityType.Builder.<Goldie>of(Goldie::new, MobCategory.MISC).sized(.9f, 1f).noSave().fireImmune().clientTrackingRange(8).build(entity("goldie")));
    public static final DeferredHolder<EntityType<?>, EntityType<Present>> PRESENT = ENTITIES.register("present", () ->
        EntityType.Builder.<Present>of(Present::new, MobCategory.MISC).sized(1f, 1.2f).noSave().fireImmune().clientTrackingRange(8).build(entity("present")));

    /** The four caps, lowest first in a patch. */
    static final Map<String, DeferredBlock<BoingShroom>> CAPS = new LinkedHashMap<>();
    static {
        for (String c : List.of("red", "blue", "violet", "sun")) CAPS.put(c, BLOCKS.registerBlock("boing_" + c, BoingShroom::new, () -> BlockBehaviour.Properties.of().strength(.6f).sound(SoundType.SLIME_BLOCK).lightLevel(s -> 9)));
        CAPS.forEach((c, b) -> ITEMS.registerSimpleBlockItem("boing_" + c, b, Item.Properties::new));
    }
    static final DeferredBlock<Block> STEM = BLOCKS.registerSimpleBlock("boing_stem", () -> BlockBehaviour.Properties.of().strength(.6f).sound(SoundType.STEM));
    static final DeferredBlock<Gobbler> GOBBLER = BLOCKS.registerBlock("gobbler", Gobbler::new, () -> BlockBehaviour.Properties.of().strength(1.5f).sound(SoundType.COPPER).lightLevel(s -> 10).noOcclusion());
    static final DeferredItem<BlockItem> GOBBLER_ITEM = ITEMS.registerSimpleBlockItem("gobbler", GOBBLER, () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    static { ITEMS.registerSimpleBlockItem("boing_stem", STEM, Item.Properties::new); }

    public static final DeferredItem<Item> TOKEN = ITEMS.registerItem("lucky_token", p -> new Noted(p, "**Feed it to a Gobbler** for a prize."), () -> new Item.Properties().rarity(Rarity.UNCOMMON));
    static final DeferredItem<PartyPopper> POPPER = ITEMS.registerItem("party_popper", PartyPopper::new, () -> new Item.Properties().stacksTo(16));
    /** The Minikins, commonest first, with the Gobbler tier each comes from. */
    static final Map<String, Integer> MINIKINS = new LinkedHashMap<>();
    static final Map<String, DeferredItem<Item>> MINIKIN_ITEMS = new LinkedHashMap<>();
    static final java.util.Set<String> ORIGINAL_KINS = new java.util.LinkedHashSet<>();
    static final java.util.Set<String> WOODLAND_KINS = new java.util.LinkedHashSet<>();
    static {
        String[][] tiers = {{"goldie", "bitey", "bones", "shroom"}, {"barkmaul", "slime", "bee"}, {"vampire", "dragon"}, {"baron", "halo"}, {"one"}};
        for (int t=0;t<tiers.length;t++) for(String k:tiers[t]) kin(k,t,false);
        String[] woodland={"sprout","raven","stag","ohmen","aurelith"};
        for (int t=0;t<woodland.length;t++) kin(woodland[t],t,true);
    }
    private static void kin(String k,int t,boolean woodland) {
        Rarity r=t>=3?Rarity.EPIC:t==2?Rarity.RARE:t==1?Rarity.UNCOMMON:Rarity.COMMON;
        MINIKINS.put(k,t);
        (woodland?WOODLAND_KINS:ORIGINAL_KINS).add(k);
        String set=woodland?"Woodland series: collect all **5** for an **Epic Satchel**.":"Original series: collect all **12** for a **Mythic Satchel**.";
        MINIKIN_ITEMS.put(k,ITEMS.registerItem("minikin_"+k,p->new Noted(p,"**Minikin.** "+set+" Craft any **3** into **2 Lucky Tokens**."),()->new Item.Properties().rarity(r)));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus);
        TABS.register("fun", () -> CreativeModeTab.builder().title(Component.literal("Eternia • Fun")).icon(() -> new ItemStack(GOBBLER_ITEM.get()))
            .displayItems((params, out) -> ITEMS.getEntries().forEach(i -> out.accept(i.get()))).build());
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> { e.put(GOLDIE.get(), Goldie.attributes().build()); e.put(PRESENT.get(), LivingEntity.createLivingAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 16).build()); });
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(Cheer.TYPE, Cheer.CODEC, (m, c) -> FunClient.cheer(m));
            r.playToClient(Coach.Hint.TYPE, Coach.Hint.CODEC, (m, c) -> FunClient.hint(m));
            r.playToClient(Gobbler.Sync.TYPE, Gobbler.Sync.CODEC, (m, c) -> GobblerScreen.receive(m));
            r.playToServer(Gobbler.Pull.TYPE, Gobbler.Pull.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) Gobbler.pull(p); });
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) { BoingShroom.tick(p); if (p.tickCount % 20 == 0) second(p); } });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { Gobbler.tick(e.getServer()); BoingPatch.tick(e.getServer().overworld()); SurprisePatch.tick(e.getServer().overworld()); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) Gobbler.deliver(p); });
        NeoForge.EVENT_BUS.addListener(BoingPatch::newChunk);
        NeoForge.EVENT_BUS.addListener(SurprisePatch::newChunk);
        NeoForge.EVENT_BUS.addListener(BoingShroom::land);
        NeoForge.EVENT_BUS.addListener(Fun::commands);
        eternia.playtest.TestMenu.add("World", "Balloon present", "Floats down in front of you.", "fun call present", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("World", "First present", "The one with a Gobbler in it.", "fun call first_present", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("World", "Goldie", "The golden pig. Hit her 8 times.", "fun call goldie", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("World", "Boing shrooms", "A patch 10 blocks ahead.", "fun call shrooms", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("World","Petal cache","A small flower-ring treasure cache.","fun call petals",eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("World","Wish cairn","A little lantern cairn with a chest.","fun call cairn",eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("Me", "Start the coach over", "All key tips show again.", "fun tips on", eternia.playtest.TestMenu.CLOSE);
        Streak.register();
        Coach.register();
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) FunClient.install(bus);
    }

    /** What this package remembers about a player. Kept through death. */
    static CompoundTag data(ServerPlayer p) {
        CompoundTag all = p.getPersistentData(), kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        all.put(Player.PERSISTED_NBT_TAG, kept);
        CompoundTag mine = kept.getCompoundOrEmpty("eternia_fun");
        kept.put("eternia_fun", mine);
        return mine;
    }

    /** Out in the world as a finished character, not in a menu room and not watching. */
    static boolean playing(ServerPlayer p) { return p.isAlive() && !p.isSpectator() && !Creation.pending(p) && !WhiteRoom.in(p); }

    // ---- visits: a present or Goldie every quarter of an hour or so --------------------------------------------------

    /** Seconds in the overworld before the first visit, and the shortest and longest wait after that. */
    static final int FIRST = 60, SHORT = 600, LONG = 1080;

    private static void second(ServerPlayer p) {
        if (!playing(p) || p.level().dimension() != Level.OVERWORLD) return;
        var d = data(p);
        int wait = d.getIntOr("wait", FIRST) - 1;
        // Due, but under a roof or beside someone else's visit: try again in a few seconds.
        if (wait <= 0) wait = visit(p, d.getIntOr("visits", 0)) ? SHORT + p.getRandom().nextInt(LONG - SHORT + 1) : 5;
        d.putInt("wait", wait);
    }

    /** Sends the next visitor, a present first and then turn and turn about. False when there is no good spot now. */
    static boolean visit(ServerPlayer p, int n) {
        var l = (ServerLevel) p.level();
        if (!l.canSeeSky(p.blockPosition().above()) || p.isInWater() || p.isPassenger() || p.isFallFlying()) return false;
        if (!l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(48), e -> e instanceof Goldie || e instanceof Present).isEmpty()) return false;
        if (n % 2 == 0 ? !Present.send(p, n == 0) : !Goldie.send(p)) return false;
        data(p).putInt("visits", n + 1);
        return true;
    }

    /** Open, dry ground in front of the player, or null. */
    static BlockPos ground(ServerPlayer p, int near, int far) {
        var l = (ServerLevel) p.level();
        for (int i = 0; i < 24; i++) {
            // In view first; anywhere around the player if that fails.
            double turn = Math.toRadians(p.getYRot() + (p.getRandom().nextDouble() - .5) * (i < 12 ? 70 : 360)), far1 = near + p.getRandom().nextDouble() * (far - near);
            int x = (int) Math.floor(p.getX() - Math.sin(turn) * far1), z = (int) Math.floor(p.getZ() + Math.cos(turn) * far1);
            if (!eternia.world.Loaded.chunk(l, x >> 4, z >> 4)) continue;
            var at = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
            var below = l.getBlockState(at.below());
            if (Math.abs(at.getY() - p.getY()) <= 8 && below.getFluidState().isEmpty() && below.isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP)) return at;
        }
        return null;
    }

    // ---- shared show ------------------------------------------------------------------------------------------------

    private static final Block[] PAPER = {Blocks.CONCRETE.red(), Blocks.CONCRETE.yellow(), Blocks.CONCRETE.blue(), Blocks.CONCRETE.lime(), Blocks.CONCRETE.purple(), Blocks.CONCRETE.white()};

    /** Coloured scraps that fly up and rain down. */
    public static void confetti(ServerLevel l, Vec3 at, int scraps) {
        for (Block b : PAPER) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b.defaultBlockState()), at.x, at.y, at.z, scraps / PAPER.length + 1, .3, .3, .3, .35);
        l.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, scraps / 5, .1, .1, .1, .18);
    }

    static List<ItemStack> loot(ServerLevel l, ServerPlayer p, String path) {
        var table = l.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id("fun/" + path)));
        return table.getRandomItems(new LootParams.Builder(l).withParameter(LootContextParams.ORIGIN, p.position()).withOptionalParameter(LootContextParams.THIS_ENTITY, p)
            .withLuck(p.getLuck()).create(LootContextParamSets.CHEST));
    }

    /** Throws loot in the air so it rains down round the spot. */
    static void fountain(ServerLevel l, Vec3 at, List<ItemStack> loot, double up) {
        for (var s : loot) {
            if (s.isEmpty()) continue;
            var e = new ItemEntity(l, at.x, at.y, at.z, s);
            e.setDeltaMovement((l.getRandom().nextDouble() - .5) * .25, up + l.getRandom().nextDouble() * .15, (l.getRandom().nextDouble() - .5) * .25);
            e.setPickUpDelay(12);
            l.addFreshEntity(e);
        }
    }

    /** Big words on the player's screen. */
    public static Item minikin(String kind) { return MINIKIN_ITEMS.get(kind).get(); }
    /** Something nice from above, or a golden pig to chase, near this player (eternia.admin events). */
    public static boolean present(ServerPlayer p) { return Present.send(p, false); }
    public static boolean goldie(ServerPlayer p) { return Goldie.send(p); }
    public static void cheer(ServerPlayer p, String title, String line, int color) { if (p.connection != null) PacketDistributor.sendToPlayer(p, new Cheer(title, line, color)); }

    // ---- commands ---------------------------------------------------------------------------------------------------

    private static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("fun");
        var tips = Commands.literal("tips");
        for (boolean on : new boolean[]{true, false}) tips.then(Commands.literal(on ? "on" : "off").executes(c -> {
            data(c.getSource().getPlayerOrException()).putBoolean("quiet", !on);
            c.getSource().sendSuccess(() -> eternia.text.Emphasis.CHAT.of(on ? "**Tips are on.** They start over." : "**Tips are off.** Type **/fun tips on** to get them back."), false);
            if (on) Coach.forget(c.getSource().getPlayerOrException());
            return 1;
        }));
        root.then(tips);
        var admin = Commands.literal("call").requires(c -> c.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
        admin.then(Commands.literal("goldie").executes(c -> Goldie.send(c.getSource().getPlayerOrException()) ? 1 : 0));
        admin.then(Commands.literal("present").executes(c -> Present.send(c.getSource().getPlayerOrException(), false) ? 1 : 0));
        admin.then(Commands.literal("first_present").executes(c -> Present.send(c.getSource().getPlayerOrException(), true) ? 1 : 0));
        admin.then(Commands.literal("shrooms").executes(c -> {
            var p = c.getSource().getPlayerOrException();
            return BoingPatch.build((ServerLevel) p.level(), p.blockPosition().relative(p.getDirection(), 10), p.getRandom().nextLong()) ? 1 : 0;
        }));
        for (var kind : SurprisePatch.Kind.values()) admin.then(Commands.literal(kind.loot).executes(c -> {
            var p=c.getSource().getPlayerOrException(); var pos=ground(p,8,14);
            return pos!=null && SurprisePatch.build((ServerLevel)p.level(),pos,kind,p.getRandom().nextLong())?1:0;
        }));
        root.then(admin);
        e.getDispatcher().register(root);
    }

    static void sound(ServerLevel l, Vec3 at, net.minecraft.sounds.SoundEvent s, float volume, float pitch) { l.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch); }
    static void give(ServerPlayer p, ItemStack s) { Rewards.give(p, s); }
    static void pop(ServerLevel l, Vec3 at) { sound(l, at, SoundEvents.FIREWORK_ROCKET_BLAST, 1.2f, 1.2f); sound(l, at, SoundEvents.FIREWORK_ROCKET_TWINKLE, .9f, 1.1f); }
}
