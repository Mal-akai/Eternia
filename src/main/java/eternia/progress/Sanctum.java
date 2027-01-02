package eternia.progress;

import eternia.text.Voice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import eternia.power.Vfx;

/**
 * Soul Sanctum as a pocket dimension (Noxys, 20 Dec 2026: "the White Room is The One's Soul Sanctum"; inspired by the
 * pull-into-a-dimension idea he liked, built as our own framework). Activating it pulls the caster and up to four foes
 * near them into the caster's personal arena in {@code eternia:sanctum}, themed by the caster's soul affinity. Inside,
 * the caster strikes half again as hard; the edge holds everyone in. After the duration, or once every foe is dead,
 * everyone alive returns to exactly where they were. A player who logs out inside is returned when they come back.
 * The Magika Mana Zone will reuse this. PROVISIONAL numbers.
 */
public final class Sanctum {
    private Sanctum() {}
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("eternia", "sanctum"));
    static final int RADIUS = 14, FLOOR = 0, DURATION = 400, SPACING = 512;

    /** Where something came from. */
    record Origin(UUID id, boolean player, ResourceKey<Level> dim, double x, double y, double z, float yaw, float pitch) {}
    /** Creatures are copied when they change dimension (same UUID), so look them up each time. */
    static LivingEntity find(ServerLevel level, UUID id) { return level.getEntity(id) instanceof LivingEntity l ? l : null; }
    /** An open sanctum. */
    record Session(UUID owner, BlockPos centre, String affinity, List<Origin> inside, long[] ends) {}
    private static final Map<UUID, Session> OPEN = new HashMap<>();
    private static int next;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) rescue(p);
        });
    }

    /** Opens the caster's sanctum. False if they are already in one, or there is no room. */
    static boolean open(ServerPlayer p) {
        var server = p.level().getServer();
        var room = server.getLevel(DIMENSION);
        if (room == null || OPEN.containsKey(p.getUUID()) || p.level().dimension().equals(DIMENSION) || p.level().dimension().equals(eternia.creation.WhiteRoom.DIMENSION)) return false;
        String affinity = eternia.artisans.PlayerWord.affinity(eternia.artisans.PlayerWord.held(p)).toLowerCase(java.util.Locale.ROOT);
        BlockPos centre = new BlockPos((next++ % 64) * SPACING, FLOOR, 0);
        build(room, centre, affinity);
        var inside = new ArrayList<Origin>(); var bodies = new ArrayList<LivingEntity>();
        inside.add(origin(p)); bodies.add(p);
        for (LivingEntity e : Abilities.foes(p, 9)) { if (inside.size() >= 5) break; inside.add(origin(e)); bodies.add(e); }
        var session = new Session(p.getUUID(), centre, affinity, inside, new long[]{room.getGameTime() + DURATION});
        OPEN.put(p.getUUID(), session);
        // Pull everyone in: the caster at the centre, foes around them facing inward.
        for (int i = 0; i < inside.size(); i++) {
            var o = inside.get(i); var body = bodies.get(i);
            double a = i * 2 * Math.PI / Math.max(1, inside.size() - 1), r = i == 0 ? 0 : 6;
            double x = centre.getX() + 0.5 + Math.cos(a) * r, z = centre.getZ() + 0.5 + Math.sin(a) * r;
            remember(body, o);
            body.teleportTo(room, x, FLOOR + 1, z, Set.of(), body.getYRot(), body.getXRot(), false);
        }
        p.addEffect(new MobEffectInstance(eternia.power.Status.SOUL_SANCTUM, DURATION, 0));
        // The look (Noxys's reference): a galaxy all around and a black mirror floor that ripples where you move.
        var mid = new net.minecraft.world.phys.Vec3(centre.getX() + 0.5, FLOOR + 1, centre.getZ() + 0.5);
        eternia.vfx.SpellFx.spawn(room, mid, eternia.vfx.SpellFx.SKY, 0xffffff, 110f, DURATION + 40, null, 0, -1);
        eternia.vfx.SpellFx.spawn(room, mid, eternia.vfx.SpellFx.MIRROR, 0xffffff, 48f, DURATION + 40, null, 0, -1);
        eternia.vfx.SpellFx.spawn(room, mid, eternia.vfx.SpellFx.RING, eternia.power.Vfx.color(eternia.power.Vfx.theme("", affinity)), RADIUS * 2f, 30, null, 0, Vfx.Theme.LIGHT);
        room.playSound(null, centre, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 0.5f);
        Voice.SOUL.say("Your Soul Sanctum opens", "**" + (inside.size() - 1) + "** drawn in with you. Here, the rules are yours.").to(p);
        return true;
    }

    static Origin origin(LivingEntity e) {
        return new Origin(e.getUUID(), e instanceof ServerPlayer, e.level().dimension(), e.getX(), e.getY(), e.getZ(), e.getYRot(), e.getXRot());
    }

    /** Players remember where to return in their journal, in case they log out inside. */
    static void remember(LivingEntity body, Origin o) {
        if (!(body instanceof ServerPlayer p)) return;
        var d = eternia.artisans.PlayerPoints.journal(p);
        d.putString("sanctumDim", o.dim().identifier().toString());
        d.putDouble("sanctumX", o.x()); d.putDouble("sanctumY", o.y()); d.putDouble("sanctumZ", o.z());
        eternia.artisans.PlayerPoints.save(p);
    }

    private static void tick(net.minecraft.server.MinecraftServer server) {
        var room = server.getLevel(DIMENSION);
        if (room == null || OPEN.isEmpty()) return;
        long now = room.getGameTime();
        for (var s : new ArrayList<>(OPEN.values())) {
            boolean foesLeft = s.inside().stream().skip(1).anyMatch(o -> { var e = find(room, o.id()); return e != null && e.isAlive(); });
            var owner = find(room, s.owner());
            boolean ownerHere = owner != null && owner.isAlive() && !(owner instanceof ServerPlayer sp && sp.hasDisconnected());
            if (now >= s.ends()[0] || !foesLeft || !ownerHere) { close(server, s); continue; }
            // Hold everyone inside the circle, and let the edge shimmer.
            for (var o : s.inside()) {
                var e = find(room, o.id());
                if (e == null || !e.isAlive()) continue;
                double dx = e.getX() - (s.centre().getX() + 0.5), dz = e.getZ() - (s.centre().getZ() + 0.5);
                if (dx * dx + dz * dz > (RADIUS - 1) * (RADIUS - 1) || e.getY() < FLOOR - 3)
                    e.teleportTo(room, s.centre().getX() + 0.5, FLOOR + 1, s.centre().getZ() + 0.5, Set.of(), e.getYRot(), e.getXRot(), false);
            }
            if (now % 4 == 0) for (var o : s.inside()) {    // ripples spread from anything moving on the mirror
                var e = find(room, o.id());
                if (e == null || !e.isAlive() || e.getDeltaMovement().horizontalDistanceSqr() < 0.0015) continue;
                eternia.vfx.SpellFx.spawn(room, new net.minecraft.world.phys.Vec3(e.getX(), FLOOR + 1.03, e.getZ()), eternia.vfx.SpellFx.RING, 0x6fb8ff, 2.6f, 22, null, 0, Vfx.Theme.LIGHT);
            }
            if (now % 5 == 0) {
                var theme = eternia.power.Vfx.theme("", s.affinity());
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12 + now * 0.02;
                    room.sendParticles(theme == Vfx.Theme.PHYSICAL ? ParticleTypes.END_ROD : particle(theme),
                        s.centre().getX() + 0.5 + Math.cos(a) * RADIUS, FLOOR + 1.2, s.centre().getZ() + 0.5 + Math.sin(a) * RADIUS, 1, 0, 0.3, 0, 0.01);
                }
            }
        }
    }

    static net.minecraft.core.particles.SimpleParticleType particle(eternia.power.Vfx.Theme t) {
        return switch (t) { case FIRE -> ParticleTypes.FLAME; case ICE -> ParticleTypes.SNOWFLAKE; case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
            case WATER -> ParticleTypes.SPLASH; case WIND -> ParticleTypes.CLOUD; case DARK -> ParticleTypes.SOUL_FIRE_FLAME; case SOUND -> ParticleTypes.NOTE;
            default -> ParticleTypes.END_ROD; };
    }

    /** Ends a sanctum: everyone alive returns to where they were. */
    static void close(net.minecraft.server.MinecraftServer server, Session s) {
        OPEN.remove(s.owner());
        var room = server.getLevel(DIMENSION);
        for (var o : s.inside()) {
            var e = room == null ? null : find(room, o.id());
            if (e == null || !e.isAlive()) continue;
            var to = server.getLevel(o.dim());
            if (to == null) to = server.overworld();
            e.teleportTo(to, o.x(), o.y(), o.z(), Set.of(), o.yaw(), o.pitch(), false);
            if (e instanceof ServerPlayer p) { var d = eternia.artisans.PlayerPoints.journal(p); d.remove("sanctumDim"); eternia.artisans.PlayerPoints.save(p); }
        }
        var owner = server.getPlayerList().getPlayer(s.owner());
        if (owner != null) owner.removeEffect(eternia.power.Status.SOUL_SANCTUM);
    }

    /** A player who logged out inside a sanctum is returned when they log back in. */
    static void rescue(ServerPlayer p) {
        if (!p.level().dimension().equals(DIMENSION)) return;
        var d = eternia.artisans.PlayerPoints.journal(p);
        var server = p.level().getServer();
        ServerLevel to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(d.getStringOr("sanctumDim", "minecraft:overworld"))));
        if (to == null || to.dimension().equals(DIMENSION)) to = server.overworld();
        if (d.contains("sanctumX")) p.teleportTo(to, d.getDoubleOr("sanctumX", 0), d.getDoubleOr("sanctumY", 80), d.getDoubleOr("sanctumZ", 0), Set.of(), p.getYRot(), p.getXRot(), false);
        else { var sp = to.getRespawnData().pos(); p.teleportTo(to, sp.getX() + 0.5, sp.getY() + 1, sp.getZ() + 0.5, Set.of(), p.getYRot(), p.getXRot(), false); }
        d.remove("sanctumDim"); eternia.artisans.PlayerPoints.save(p);
    }

    /** The arena: a round floor themed by the soul's affinity, a rim, and open sky above. */
    static void build(ServerLevel room, BlockPos c, String affinity) {
        BlockState[] palette = palette(affinity);
        for (int x = -RADIUS - 1; x <= RADIUS + 1; x++) for (int z = -RADIUS - 1; z <= RADIUS + 1; z++) {
            double d = Math.sqrt(x * x + z * z);
            var pos = c.offset(x, FLOOR - c.getY(), z);
            for (int y = 1; y <= 6; y++) room.setBlock(pos.above(y), Blocks.AIR.defaultBlockState(), 2);
            if (d > RADIUS + 0.5) continue;
            boolean rim = d > RADIUS - 1;
            // An invisible floor: the mirror is drawn over it (see open). The rim keeps the affinity's blocks as the edge.
            room.setBlock(pos, rim ? palette[2] : Blocks.BARRIER.defaultBlockState(), 2);
        }
    }

    static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.parse(id)).orElse(Blocks.STONE).defaultBlockState();
    }

    /** Floor, accent, rim (and an optional thin top layer) for each affinity. Original combinations of vanilla blocks. */
    static BlockState[] palette(String a) {
        return switch (a) {
            case "fire" -> new BlockState[]{block("minecraft:basalt"), block("minecraft:magma_block"), block("minecraft:blackstone")};
            case "ice" -> new BlockState[]{block("minecraft:packed_ice"), block("minecraft:blue_ice"), block("minecraft:snow_block")};
            case "water", "light" -> new BlockState[]{block("minecraft:white_concrete"), block("minecraft:white_concrete"), block("minecraft:quartz_block"), eternia.creation.WhiteRoom.STILL_WATER.get().defaultBlockState()};
            case "earth" -> new BlockState[]{block("minecraft:moss_block"), block("minecraft:mossy_cobblestone"), block("minecraft:stone_bricks")};
            case "air" -> new BlockState[]{block("minecraft:white_concrete"), block("minecraft:light_blue_concrete"), block("minecraft:quartz_block")};
            case "lightning" -> new BlockState[]{block("minecraft:smooth_stone"), block("minecraft:gold_block"), block("minecraft:yellow_concrete")};
            case "darkness" -> new BlockState[]{block("minecraft:blackstone"), block("minecraft:crying_obsidian"), block("minecraft:polished_blackstone")};
            case "sound", "thunder" -> new BlockState[]{block("minecraft:purpur_block"), block("minecraft:amethyst_block"), block("minecraft:purpur_pillar")};
            case "psychic" -> new BlockState[]{block("minecraft:amethyst_block"), block("minecraft:purpur_block"), block("minecraft:crying_obsidian")};
            case "acid", "poison" -> new BlockState[]{block("minecraft:green_concrete"), block("minecraft:slime_block"), block("minecraft:moss_block")};
            default -> new BlockState[]{block("minecraft:smooth_quartz"), block("minecraft:quartz_bricks"), block("minecraft:quartz_block")};
        };
    }

    /** Launch-test: open a sanctum with whatever is near, report who went in, then close it and report who came back. */
    public static String testOpen(ServerPlayer p) {
        var server = p.level().getServer();
        var from = p.level().dimension();
        if (!open(p)) return "sanctum did not open";
        var s = OPEN.get(p.getUUID());
        String inside = "caster in " + p.level().dimension().identifier() + ", " + (s.inside().size() - 1) + " foes drawn in";
        close(server, s);
        return inside + "; after closing caster back in " + p.level().dimension().identifier() + " (same as before: " + p.level().dimension().equals(from) + ")";
    }

    /** Launch-test check. */
    public static String test(net.minecraft.server.MinecraftServer server) {
        var room = server.getLevel(DIMENSION);
        if (room == null) return "Sanctum dimension MISSING";
        build(room, new BlockPos(63 * SPACING, FLOOR, 0), "fire");
        return "Sanctum loaded: floor " + room.getBlockState(new BlockPos(63 * SPACING + 3, FLOOR, 2)).getBlock().getDescriptionId() + ", rim " + room.getBlockState(new BlockPos(63 * SPACING + RADIUS, FLOOR, 0)).getBlock().getDescriptionId();
    }
}
