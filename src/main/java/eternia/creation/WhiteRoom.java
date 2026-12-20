package eternia.creation;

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

/**
 * The walkable White Room (Noxys, 20 Dec 2026): an all-white dimension with a shallow water floor over white stone. Every
 * step sends a ripple across the water; jumping and landing sends a larger one. A man made of shadow stands opposite;
 * walking up to him opens the three wishes. Souls arrive here while their creation is pending and return to the world
 * where they arrived once it is done. Nothing can be built or broken here.
 */
public final class WhiteRoom {
    private WhiteRoom() {}
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("eternia", "white_room"));
    /** Layers from y=-64: barrier, white concrete (-63), water (-62). You stand in the water on the concrete. */
    static final int FLOOR = -62;
    static final BlockPos FIGURE = new BlockPos(0, FLOOR, 10);
    static final double TALK = 4.5;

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

    static boolean in(net.minecraft.world.entity.player.Player p) { return p != null && p.level().dimension().equals(DIMENSION); }

    /** Sends a soul to the White Room, remembering where it stood in the world. True if it went. */
    static boolean send(ServerPlayer p) {
        var room = p.level().getServer().getLevel(DIMENSION);
        if (room == null || in(p)) return false;
        var d = PlayerPoints.journal(p);
        d.putString("returnDim", p.level().dimension().identifier().toString());
        d.putDouble("returnX", p.getX()); d.putDouble("returnY", p.getY()); d.putDouble("returnZ", p.getZ());
        PlayerPoints.save(p);
        figure(room);
        p.teleportTo(room, 0.5, FLOOR, 0.5, Set.of(), 0f, 0f, false);
        p.sendSystemMessage(Component.literal("You wake standing on water that has no bottom. Opposite you, a man made of shadow waits. Walk to him.").withColor(0xffeee6cd));
        return true;
    }

    /** Returns a soul to where it arrived from (or the world spawn). */
    static void back(ServerPlayer p) {
        var server = p.level().getServer();
        var d = PlayerPoints.journal(p);
        ServerLevel to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(d.getStringOr("returnDim", "minecraft:overworld"))));
        if (to == null || to.dimension().equals(DIMENSION)) to = server.overworld();
        if (d.contains("returnX")) p.teleportTo(to, d.getDoubleOr("returnX", 0), d.getDoubleOr("returnY", 80), d.getDoubleOr("returnZ", 0), Set.of(), p.getYRot(), p.getXRot(), false);
        else { var s = to.getRespawnData().pos(); p.teleportTo(to, s.getX() + 0.5, s.getY() + 1, s.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), false); }
        NEAR.remove(p.getUUID()); LAST.remove(p.getUUID());
    }

    /** Launch-test check: the dimension loads, its floor is water over white stone, and the figure stands. */
    public static String test(net.minecraft.server.MinecraftServer server) {
        var room = server.getLevel(DIMENSION);
        if (room == null) return "White Room dimension MISSING";
        figure(room);
        return "White Room loaded: floor " + room.getBlockState(new BlockPos(3, FLOOR - 1, 3)).getBlock().getDescriptionId()
            + " under " + room.getBlockState(new BlockPos(3, FLOOR, 3)).getBlock().getDescriptionId()
            + ", figure head " + room.getBlockState(FIGURE.above(4)).getBlock().getDescriptionId();
    }

    /** Builds the shadowed figure (obsidian, a little taller than a person) if it is not there yet. */
    static void figure(ServerLevel room) {
        var black = Blocks.OBSIDIAN.defaultBlockState();
        if (room.getBlockState(FIGURE.above(4)).is(Blocks.OBSIDIAN)) return;
        int[][] shape = {{-1, 0}, {1, 0}, {-1, 1}, {1, 1}, {-1, 2}, {0, 2}, {1, 2}, {-1, 3}, {0, 3}, {1, 3}, {-2, 2}, {2, 2}, {-2, 3}, {2, 3}, {0, 4}};
        for (int[] s : shape) room.setBlock(FIGURE.offset(s[0], s[1], 0), black, 3);
    }

    private static void playerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !in(p)) return;
        double[] last = LAST.get(p.getUUID());
        boolean grounded = p.onGround() || p.isInWater();
        if (last != null) {
            double dx = p.getX() - last[0], dz = p.getZ() - last[1];
            boolean wasAir = last[2] > 0;
            if (grounded && wasAir) ripple(p.getX(), p.getZ(), 26);                                 // landing from a jump
            else if (grounded && dx * dx + dz * dz > 0.004 && p.tickCount % 6 == 0) ripple(p.getX(), p.getZ(), 14); // a step
        }
        LAST.put(p.getUUID(), new double[]{p.getX(), p.getZ(), grounded ? 0 : 1});
        // Talking to the figure opens the wishes (again, after walking away and coming back).
        double dist = Math.sqrt(p.distanceToSqr(FIGURE.getX() + 0.5, FLOOR, FIGURE.getZ() + 0.5));
        if (Creation.pending(p)) {
            if (dist < TALK && NEAR.add(p.getUUID())) Creation.open(p);
            else if (dist > TALK + 2) NEAR.remove(p.getUUID());
            if (p.tickCount % 60 == 0 && !NEAR.contains(p.getUUID())) p.sendOverlayMessage(Component.literal("Walk to the man made of shadow").withColor(0xff7d8792));
        }
        if (p.getY() < FLOOR - 4) p.teleportTo(0.5, FLOOR, 0.5);
    }

    private static void ripple(double x, double z, int max) {
        synchronized (RIPPLES) { if (RIPPLES.size() < 64) RIPPLES.add(new Ripple(x, z, max, new int[1])); }
    }

    /** Each ripple is a ring of small splashes on the water that widens and fades. */
    private static void levelTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !level.dimension().equals(DIMENSION)) return;
        synchronized (RIPPLES) {
            RIPPLES.removeIf(r -> ++r.age()[0] > r.max());
            for (var r : RIPPLES) {
                if (r.age()[0] % 2 != 0) continue;
                double radius = 0.4 + r.age()[0] * 0.32;
                int points = 8 + (int) (radius * 7);
                for (int i = 0; i < points; i++) {
                    double a = i * 2 * Math.PI / points;
                    level.sendParticles(ParticleTypes.BUBBLE_POP, r.x() + Math.cos(a) * radius, FLOOR + 0.95, r.z() + Math.sin(a) * radius, 1, 0, 0, 0, 0);
                }
            }
        }
    }
}
