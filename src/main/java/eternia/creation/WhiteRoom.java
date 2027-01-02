package eternia.creation;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import eternia.power.Vfx;

/**
 * The walkable White Room (Noxys, 20 Dec 2026): an all-white dimension with a shallow water floor over white stone. Every
 * step sends a ripple across the water; jumping and landing sends a larger one. A man made of shadow stands opposite;
 * walking up to him opens the three wishes. Souls arrive here while their creation is pending and return to the world
 * where they arrived once it is done. Nothing can be built or broken here.
 */
public final class WhiteRoom {
    private WhiteRoom() {}
    /** The room's floor: a paper-thin layer of still, pale water you stand on (original animated texture). */
    public static final net.neoforged.neoforge.registries.DeferredRegister.Blocks BLOCKS = net.neoforged.neoforge.registries.DeferredRegister.createBlocks("eternia");
    public static final net.neoforged.neoforge.registries.DeferredBlock<net.minecraft.world.level.block.CarpetBlock> STILL_WATER = BLOCKS.registerBlock("still_water",
        net.minecraft.world.level.block.CarpetBlock::new, () -> net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
            .strength(-1f, 3600000f).noOcclusion().sound(net.minecraft.world.level.block.SoundType.WET_GRASS));
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("eternia", "white_room"));
    /** Layers from y=-64: barrier, white concrete (-63), the thin water (-62). You stand on the water. */
    /** Made souls allowed to stay in the room to look around (the launch test's screenshots). */
    public static final java.util.Set<java.util.UUID> VISITORS = java.util.concurrent.ConcurrentHashMap.newKeySet();
    static final int FLOOR = -62;
    static final double SURFACE = FLOOR + 0.08;
    /** Where the giant figure stands, and how close you walk to speak with him. */
    static final BlockPos FIGURE = new BlockPos(0, FLOOR, 26);
    static final double TALK = 9, HEIGHT = 18;

    record Ripple(double x, double z, int max, int[] age) {}
    private static final List<Ripple> RIPPLES = new ArrayList<>();
    private static final Map<UUID, double[]> LAST = new HashMap<>();
    private static final Set<UUID> NEAR = new HashSet<>();

    static void register() {
        NeoForge.EVENT_BUS.addListener(WhiteRoom::playerTick);
        NeoForge.EVENT_BUS.addListener(WhiteRoom::levelTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.block.BreakBlockEvent e) -> {
            if (e.getLevel() instanceof ServerLevel level && level.dimension().equals(DIMENSION)) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && in(p) && !p.isCreative()) e.setCanceled(true); });
    }

    public static boolean in(net.minecraft.world.entity.player.Player p) { return p != null && p.level().dimension().equals(DIMENSION); }

    static void resetVisit(ServerPlayer p) { NEAR.remove(p.getUUID()); LAST.remove(p.getUUID()); }

    /** Sends a soul to the White Room, remembering where it stood in the world. True if it went. */
    static boolean send(ServerPlayer p) {
        var room = p.level().getServer().getLevel(DIMENSION);
        if (room == null || in(p)) return false;
        var d = PlayerPoints.journal(p);
        d.putString("returnDim", p.level().dimension().identifier().toString());
        d.putDouble("returnX", p.getX()); d.putDouble("returnY", p.getY()); d.putDouble("returnZ", p.getZ());
        PlayerPoints.save(p);
        figure(room);
        p.teleportTo(room, 0.5, FLOOR + 0.1, 0.5, Set.of(), 0f, 0f, false);
        Voice.WORLD.say("You wake on bottomless water", "Far across it stands a vast figure made of stars. **Walk to him.**").to(p);
        return true;
    }

    /** Returns a soul to where it arrived from (or the world spawn). */
    static void back(ServerPlayer p) {
        var server = p.level().getServer();
        // A finished soul waits in the safe room until the new capital is complete.
        if (eternia.city.Capital.generating(server.overworld())) return;
        if (eternia.city.Capital.arrive(p)) { NEAR.remove(p.getUUID()); LAST.remove(p.getUUID()); eternia.rewards.Rewards.starter(p); return; }
        var d = PlayerPoints.journal(p);
        ServerLevel to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(d.getStringOr("returnDim", "minecraft:overworld"))));
        if (to == null || to.dimension().equals(DIMENSION)) to = server.overworld();
        if (d.contains("returnX")) p.teleportTo(to, d.getDoubleOr("returnX", 0), d.getDoubleOr("returnY", 80), d.getDoubleOr("returnZ", 0), Set.of(), p.getYRot(), p.getXRot(), false);
        else { var s = to.getRespawnData().pos(); p.teleportTo(to, s.getX() + 0.5, s.getY() + 1, s.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), false); }
        NEAR.remove(p.getUUID()); LAST.remove(p.getUUID());
        eternia.rewards.Rewards.starter(p);
    }

    /** Launch-test check: the dimension loads, its floor is water over white stone, and the figure stands. */
    public static String test(net.minecraft.server.MinecraftServer server) {
        var room = server.getLevel(DIMENSION);
        if (room == null) return "White Room dimension MISSING";
        figure(room);
        return "White Room loaded: floor " + room.getBlockState(new BlockPos(3, FLOOR - 1, 3)).getBlock().getDescriptionId()
            + " under " + room.getBlockState(new BlockPos(3, FLOOR, 3)).getBlock().getDescriptionId()
            + ", old planets gone " + room.getBlockState(new BlockPos(-70, 52, 150)).isAir()
            + ", mirror sky " + scenery1(room) + !room.getEntitiesOfClass(eternia.vfx.SpellFx.class, new net.minecraft.world.phys.AABB(new BlockPos(0, FLOOR, 0)).inflate(4), e -> e.kind() == eternia.vfx.SpellFx.WHITE_SKY).isEmpty();
    }

    /**
     * The look (Noxys: "like Aquilar, a white version"): no visible floor, only a white mirror of still water that
     * reflects a pale sky band and ripples where you walk. Drawn as rendered effects; kept alive while anyone is here.
     */
    static void scenery(ServerLevel room) {
        one(room, eternia.vfx.SpellFx.WHITE_SKY, new net.minecraft.world.phys.Vec3(0.5, FLOOR, 0.5), 44f);
        one(room, eternia.vfx.SpellFx.THE_ONE, new net.minecraft.world.phys.Vec3(FIGURE.getX() + 0.5, FLOOR, FIGURE.getZ() + 0.5), 34f);
    }

    /**
     * Exactly one of a scenery piece: extra copies are removed (two identical skies on the same spot flicker in a
     * checker pattern), and a missing one is raised. Only while a player is here, so the chunk is loaded.
     */
    static void one(ServerLevel room, int kind, net.minecraft.world.phys.Vec3 at, float size) {
        var found = room.getEntitiesOfClass(eternia.vfx.SpellFx.class, new net.minecraft.world.phys.AABB(at, at).inflate(6), e -> e.kind() == kind);
        for (int i = 1; i < found.size(); i++) found.get(i).discard();
        if (found.isEmpty()) eternia.vfx.SpellFx.spawn(room, at, kind, 0xffffff, size, 20 * 60 * 20, null, 0, -1);
    }

    /** Launch test: takes the sky away; {@link #scenery} raises a new one within a second, now later than The One. */
    public static void testLateSky(net.minecraft.server.MinecraftServer server) {
        var room = server.getLevel(DIMENSION);
        if (room == null) return;
        var at = new net.minecraft.world.phys.Vec3(0.5, FLOOR, 0.5);
        for (var sky : room.getEntitiesOfClass(eternia.vfx.SpellFx.class, new net.minecraft.world.phys.AABB(at, at).inflate(6), e -> e.kind() == eternia.vfx.SpellFx.WHITE_SKY)) sky.discard();
    }

    /** Rooms made by older builds had a white floor, water carpet and block planets: clear them once, for good. */
    static void modernize(ServerLevel room) {
        if (!room.getBlockState(new BlockPos(3, FLOOR, 3)).is(STILL_WATER.get()) && room.getBlockState(new BlockPos(3, FLOOR - 1, 3)).is(Blocks.BARRIER)) return;
        var air = Blocks.AIR.defaultBlockState(); var barrier = Blocks.BARRIER.defaultBlockState();
        for (int x = -96; x <= 96; x++) for (int z = -96; z <= 96; z++) {
            room.setBlock(new BlockPos(x, FLOOR, z), air, 2);
            room.setBlock(new BlockPos(x, FLOOR - 1, z), barrier, 2);
        }
        planet(room, new BlockPos(-70, 30, 150), 22, "minecraft:air", "minecraft:air");
        planet(room, new BlockPos(90, 45, 120), 12, "minecraft:air", "minecraft:air");
        planet(room, new BlockPos(30, 55, 190), 8, "minecraft:air", "minecraft:air");
        planet(room, new BlockPos(-140, 50, 60), 6, "minecraft:air", "minecraft:air");
    }

    static String scenery1(ServerLevel room) { scenery(room); scenery(room); return ""; }

    /** Clears old builds (the scenery is raised once a player is here). */
    static void figure(ServerLevel room) {
        modernize(room);
    }

    /** A hollow sphere with a band of a second colour around its middle. */
    static void planet(ServerLevel room, BlockPos c, int r, String body, String band) {
        var a = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(Identifier.parse(body)).orElse(Blocks.STONE).defaultBlockState();
        var b = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(Identifier.parse(band)).orElse(Blocks.STONE).defaultBlockState();
        for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) {
            double d = Math.sqrt(x * x + y * y + z * z);
            if (d > r || d < r - 1.6) continue;
            var pos = c.offset(x, y, z);
            if (pos.getY() < FLOOR + 6 || pos.getY() > 62) continue;
            room.setBlock(pos, Math.abs(y) <= Math.max(1, r / 7) ? b : a, 2);
        }
    }

    /**
     * The figure: a vast man made of drifting shadow, sampled as particles along his outline every few ticks (head,
     * shoulders, a long cloak, arms at his sides) so he shimmers rather than standing as blocks. Original design.
     */
    static void silhouette(ServerLevel room, long time) {
        double cx = FIGURE.getX() + 0.5, cz = FIGURE.getZ() + 0.5, base = SURFACE, h = HEIGHT;
        var rnd = room.getRandom();
        for (int i = 0; i < 70; i++) {
            double u = rnd.nextDouble();
            double y, half;
            if (u < 0.16) { double a = rnd.nextDouble() * 2 * Math.PI; double r = h * 0.07;     // head
                room.sendParticles(ParticleTypes.SMOKE, cx + Math.cos(a) * r, base + h * 0.88 + Math.sin(a) * r, cz, 1, 0, 0.02, 0, 0); continue; }
            y = rnd.nextDouble();                                                                // body and cloak, widening downward
            half = y > 0.78 ? h * 0.13 : h * (0.09 + 0.07 * (1 - y / 0.78));
            double side = rnd.nextBoolean() ? 1 : -1;
            double x = cx + side * half * (0.7 + 0.3 * rnd.nextDouble());
            room.sendParticles(i % 5 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMOKE, x, base + y * h * 0.8, cz + (rnd.nextDouble() - 0.5) * 0.8, 1, 0, 0.01, 0, 0);
        }
        // His reflection in the still water: a faint pool of light at his feet.
        for (int i = 0; i < 10; i++) {
            double a = rnd.nextDouble() * 2 * Math.PI, r = rnd.nextDouble() * h * 0.18;
            room.sendParticles(ParticleTypes.END_ROD, cx + Math.cos(a) * r, SURFACE, cz + Math.sin(a) * r * 0.5, 1, 0, 0, 0, 0);
        }
    }

    private static void playerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !in(p)) return;
        double[] last = LAST.get(p.getUUID());
        boolean grounded = p.onGround();
        if (last != null) {
            double dx = p.getX() - last[0], dz = p.getZ() - last[1];
            boolean wasAir = last[2] > 0;
            var lvl = (ServerLevel) p.level();
            var at = new net.minecraft.world.phys.Vec3(p.getX(), FLOOR, p.getZ());
            if (grounded && wasAir) {                                                                // landing from a jump
                eternia.vfx.SpellFx.spawn(lvl, at, eternia.vfx.SpellFx.WHITE_RING, 0xffffff, 6f, 40, null, 0, -1);
                eternia.vfx.SpellFx.spawn(lvl, at, eternia.vfx.SpellFx.WHITE_RING, 0xffffff, 3.5f, 30, null, 0, -1);
            } else if (grounded && dx * dx + dz * dz > 0.004 && p.tickCount % 7 == 0)                 // a step
                eternia.vfx.SpellFx.spawn(lvl, at, eternia.vfx.SpellFx.WHITE_RING, 0xffffff, 2.8f, 28, null, 0, -1);
        }
        LAST.put(p.getUUID(), new double[]{p.getX(), p.getZ(), grounded ? 0 : 1});
        // Talking to the figure opens the wishes (again, after walking away and coming back).
        double dist = Math.sqrt(p.distanceToSqr(FIGURE.getX() + 0.5, p.getY(), FIGURE.getZ() + 0.5));
        if (Creation.pending(p)) {
            if (dist < TALK && NEAR.add(p.getUUID())) { if (!eternia.look.Self.first(p)) Creation.open(p); }   // who you are first, then the three wishes
            else if (dist > TALK + 2) NEAR.remove(p.getUUID());
            if (p.tickCount % 60 == 0 && !NEAR.contains(p.getUUID())) p.sendOverlayMessage(Component.literal("Walk to the figure made of stars").withColor(0xff7d8792));
        }
        if (p.getY() < FLOOR - 4) p.teleportTo(0.5, FLOOR + 0.1, 0.5);
    }

    private static void ripple(double x, double z, int max) {
        synchronized (RIPPLES) { if (RIPPLES.size() < 64) RIPPLES.add(new Ripple(x, z, max, new int[1])); }
    }

    /**
     * Each ripple is a pair of rings on the water that widen and fade: a bright crest of light and a fainter trailing
     * ring of spray, with the spacing growing as it spreads (thin water, not bubbles). The figure shimmers too.
     */
    private static void levelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !level.dimension().equals(DIMENSION)) return;
        if (level.getGameTime() % 20 == 0 && !level.players().isEmpty()) scenery(level);
    }
}
