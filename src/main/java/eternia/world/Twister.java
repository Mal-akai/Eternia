package eternia.world;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.SpellFx;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * Whirlwinds made by a wind skill shot into the right sky ({@link SkyScience}). A tornado wanders off the way its maker
 * looked, spins monsters (and players its maker may fight) up into the air and flings them. It rips up trees, plants and
 * loose ground on its way and leaves a scar. Like every disaster it takes nothing within three blocks of anything built,
 * and it obeys the mob griefing rule and protected places. Its maker, allies, animals, villagers and anything under a
 * roof are left alone. A dust devil only looks the part.
 */
public final class Twister {
    private Twister() {}
    static final int LASTS = 500, DUST_LASTS = 240, MOST = 3, REACH = 10, HIGH = 14;
    /** How far out it tears, blocks looked at every second tick, and how deep the scar is in the middle. */
    static final int WIDE = 7, PICKS = 14, DEEP = 3;
    static final float SIZE = 1.5f;
    static final double SPEED = .1;
    static final float DAMAGE = 4;
    /** True while a tornado breaks a block, so that its maker does not train or spend anything by it. */
    public static boolean tearing;
    /** Blocks torn up since the game started, for the launch test. */
    public static int torn;

    private record One(java.util.UUID maker, ServerLevel level, Vec3 from, float yaw, SpellFx fx, int[] age,
                       /** The ground of each column before the tornado came, and the leaves it took: only real trees have those. */
                       it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap before, it.unimi.dsi.fastutil.longs.LongOpenHashSet leaves) {
        One(java.util.UUID maker, ServerLevel level, Vec3 from, float yaw, SpellFx fx, int age) {
            this(maker, level, from, yaw, fx, new int[]{age}, new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap(), new it.unimi.dsi.fastutil.longs.LongOpenHashSet());
        }
    }
    private static final List<One> ALL = new ArrayList<>();

    /** Where a whirlwind is after some ticks, from its starting point. The client works out the same path by itself. */
    public static Vec3 path(double t, float yaw) {
        double a = Math.toRadians(yaw), along = t * SPEED, side = Math.sin(t * .025) * 3;
        return new Vec3(-Math.sin(a) * along + Math.cos(a) * side, 0, Math.cos(a) * along + Math.sin(a) * side);
    }

    public static void start(ServerPlayer p, Vec3 at, boolean dust) {
        ServerLevel l = p.level();
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);
        if (!dust) {
            ALL.removeIf(o -> { if (o.maker.equals(p.getUUID())) { o.fx.discard(); return true; } return false; });
            if (ALL.size() >= MOST) return;
        }
        SpellFx fx = SpellFx.spawn(l, at, SpellFx.TORNADO, dust ? 0xb8a382 : 0x7a7f88, dust ? .35f : SIZE, dust ? DUST_LASTS : LASTS, look, 0, -1);
        if (!dust) ALL.add(new One(p.getUUID(), l, at, fx.getYRot(), fx, 0));
        l.playSound(null, BlockPos.containing(at), SoundEvents.BREEZE_WHIRL, SoundSource.WEATHER, dust ? .5f : 1.5f, dust ? 1.3f : .6f);
    }

    static void tick(ServerLevel l) {
        if (ALL.isEmpty()) return;
        ALL.removeIf(o -> o.level == l && (++o.age[0] > LASTS - 40 || o.fx.isRemoved()));
        boolean busy = l.getServer().getAverageTickTimeNanos() > SkillWeather.BUSY * 1e6;
        for (One o : ALL) if (o.level == l && o.age[0] > 30 && o.age[0] % 2 == 0) {
            spin(o);
            var maker = l.getServer().getPlayerList().getPlayer(o.maker);
            if (maker != null && maker.level() == l && maker.mayBuild() && l.getGameRules().get(GameRules.MOB_GRIEFING)) tear(o, maker, maker.gameMode.getGameModeForPlayer(), busy ? PICKS / 4 : PICKS);
        }
    }

    private static void spin(One o) {
        Vec3 c = o.from.add(path(o.age[0], o.yaw));
        BlockPos column = BlockPos.containing(c);
        if (!Loaded.at(o.level, column)) return;
        double ground = o.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
        var maker = o.level.getServer().getPlayerList().getPlayer(o.maker);
        if (o.age[0] % 40 == 0) o.level.playSound(null, column.atY((int) ground), SoundEvents.BREEZE_WHIRL, SoundSource.WEATHER, 1.2f, .6f);
        for (LivingEntity e : o.level.getEntitiesOfClass(LivingEntity.class, new AABB(c.x - REACH, ground - 3, c.z - REACH, c.x + REACH, ground + HIGH + 6, c.z + REACH), x -> takes(o, maker, x))) {
            double dx = e.getX() - c.x, dz = e.getZ() - c.z, r = Math.max(.5, Math.sqrt(dx * dx + dz * dz));
            if (r > REACH) continue;
            double pull = r > 2.5 ? -.16 : .05, turn = .5, lift = e.getY() < ground + HIGH ? .24 : -.02;
            Vec3 v = new Vec3((dx * pull - dz * turn) / r, 0, (dz * pull + dx * turn) / r);
            double hold = 1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            Vec3 now = e.getDeltaMovement();
            e.setDeltaMovement(now.x * .6 + v.x * hold, Math.min(.7, now.y + lift * hold), now.z * .6 + v.z * hold);
            if (e.getY() > ground + HIGH - 3 && Seasons.RNG.nextInt(12) == 0) e.setDeltaMovement(dx / r * 1.3 * hold, .35, dz / r * 1.3 * hold);   // flung out
            e.fallDistance = 0;
            if (e instanceof ServerPlayer t) eternia.progress.Abilities.launch(t); else e.needsSync = true;
            if (o.age[0] % 20 == 0 && maker != null) { var src = maker.damageSources().indirectMagic(maker, maker); Hit.of(src).element(Element.WIND); e.hurtServer(o.level, src, DAMAGE); }
        }
    }

    private static boolean takes(One o, ServerPlayer maker, LivingEntity e) {
        if (!e.isAlive() || e.isSpectator() || e.getBbHeight() > 4 || e.getUUID().equals(o.maker) || o.level.getHeight(Heightmap.Types.MOTION_BLOCKING, e.getBlockX(), e.getBlockZ()) > e.getY() + 1) return false;
        if (e instanceof ServerPlayer t) return maker != null && !t.isCreative() && !maker.isAlliedTo(t) && maker.canHarmPlayer(t);
        return e instanceof Enemy && (maker == null || !maker.isAlliedTo(e));
    }

    private static final TagKey<Block> LOOSE = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("eternia", "tornado_takes"));

    /** Looks at a few columns under the funnel and takes the top of each: plants, then leaves, then trunks, then ground. */
    private static void tear(One o, ServerPlayer maker, GameType mode, int picks) {
        ServerLevel l = o.level; Vec3 c = o.from.add(path(o.age[0], o.yaw));
        for (int i = 0; i < picks; i++) {
            double r = WIDE * Math.sqrt(Seasons.RNG.nextDouble()), a = Seasons.RNG.nextDouble() * Math.PI * 2;
            BlockPos at = BlockPos.containing(c.x + Math.cos(a) * r, 0, c.z + Math.sin(a) * r);
            if (!Loaded.at(l, at)) continue;
            BlockPos top = l.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, at).below(), q = top;
            BlockState s = l.getBlockState(q);
            boolean leaf = leaf(s), log = s.is(BlockTags.LOGS);
            if (leaf || log) {   // three at a time, so a tree comes down before the funnel has passed
                for (int k = 0; k < 3 && (leaf(s) || s.is(BlockTags.LOGS) && tree(o, q)); k++, q = q.below(), s = l.getBlockState(q)) {
                    if (!take(o, maker, mode, q, s)) break;
                    if (leaf(s)) o.leaves.add(q.asLong());
                }
            } else if (s.getFluidState().isEmpty() && (s.is(BlockTags.REPLACEABLE) || s.is(BlockTags.FLOWERS) || s.is(Blocks.SNOW))) {
                take(o, maker, mode, q, s);
            } else if (s.is(LOOSE)) {
                int was = o.before.computeIfAbsent(at.asLong(), k -> top.getY());
                double edge = r + (Math.floorMod(Disasters.hash(at.getX(), at.getZ(), 7), 100) / 100.0 - .5) * 2;   // ragged
                if (was - q.getY() < DEEP * (1 - edge / (WIDE - 1.5)) && dry(l, q)) take(o, maker, mode, q, s);
            }
        }
    }
    /** Grown leaves, not ones a player placed. */
    private static boolean leaf(BlockState s) { return s.is(BlockTags.LEAVES) && s.hasProperty(BlockStateProperties.PERSISTENT) && !s.getValue(BlockStateProperties.PERSISTENT); }
    /** A trunk is a tree's if grown leaves are, or were, close to it. A cabin of logs has none. */
    private static boolean tree(One o, BlockPos log) {
        for (BlockPos q : BlockPos.betweenClosed(log.offset(-2, -1, -2), log.offset(2, 7, 2))) if (o.leaves.contains(q.asLong()) || leaf(o.level.getBlockState(q))) return true;
        return false;
    }
    /** Water or lava beside a hole would pour into it. */
    private static boolean dry(ServerLevel l, BlockPos q) {
        for (Direction d : Direction.values()) if (!l.getFluidState(q.relative(d)).isEmpty()) return false;
        return true;
    }
    private static boolean take(One o, ServerPlayer maker, GameType mode, BlockPos q, BlockState s) {
        ServerLevel l = o.level;
        if (s.hasBlockEntity() || !l.mayInteract(maker, q) || !Seasons.natural(l, q)) return false;
        tearing = true;
        try { if (CommonHooks.fireBlockBreak(l, mode, maker, q, s).isCanceled() || l.getBlockState(q) != s) return false; }
        finally { tearing = false; }
        l.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL); torn++;
        if (Seasons.RNG.nextInt(30) == 0) l.levelEvent(2001, q, Block.getId(s));   // the sound and crumbs of only a few
        return true;
    }

    static void clear() { for (One o : ALL) o.fx.discard(); ALL.clear(); }

    /** Milliseconds a second the tearing took in the launch test. */
    static double cost;

    /** Launch test: spins a monster up, leaves a cow and a sheltered monster on the ground, and tears up only what is wild. */
    static List<String> test(ServerPlayer p, BlockPos c) {
        ServerLevel l = p.level().getServer().overworld();
        var wrong = new ArrayList<String>();
        var husk = mob(l, "husk", c.offset(3, 0, 0)); var cow = mob(l, "cow", c.offset(-3, 0, 0)); var hidden = mob(l, "husk", c.offset(0, 0, 4));
        l.setBlock(c.offset(0, 3, 4), Blocks.STONE.defaultBlockState(), 2);
        One o = new One(p.getUUID(), l, Vec3.atBottomCenterOf(c), 0, new SpellFx(SpellFx.TYPE.get(), l), 31);
        for (int i = 0; i < 5; i++) spin(o);
        if (husk.getDeltaMovement().y < .3) wrong.add("the tornado did not lift a monster");
        if (cow.getDeltaMovement().y > .1) wrong.add("the tornado took a cow");
        if (hidden.getDeltaMovement().y > .1) wrong.add("the tornado took a monster under a roof");
        l.setBlock(c.offset(0, 3, 4), Blocks.AIR.defaultBlockState(), 2);
        // A grown tree and the grass go; planks, a post of logs, and the ground beside them stay.
        BlockPos trunk = c.offset(-1, 0, -1), post = c.offset(3, 0, -3), planks = c.offset(-5, 0, 4);
        for (int y = 0; y < 4; y++) { l.setBlock(trunk.above(y), Blocks.OAK_LOG.defaultBlockState(), 2); l.setBlock(post.above(y), Blocks.OAK_LOG.defaultBlockState(), 2); }
        l.setBlock(trunk.above(4), Blocks.OAK_LEAVES.defaultBlockState(), 2);
        l.setBlock(planks, Blocks.OAK_PLANKS.defaultBlockState(), 2);
        int from = torn; long start = System.nanoTime();
        for (int i = 0; i < 160; i++) tear(o, p, GameType.SURVIVAL, PICKS);
        cost = (System.nanoTime() - start) / 1e6 / 16;   // 160 rounds are 320 ticks, 16 seconds; enough that no column is missed by chance
        if (torn - from < 20) wrong.add("the tornado tore up only " + (torn - from) + " blocks");
        if (!l.getBlockState(trunk).isAir()) wrong.add("the tornado left a tree standing");
        if (!l.getBlockState(post).is(Blocks.OAK_LOG)) wrong.add("the tornado took a post of logs");
        if (!l.getBlockState(planks).is(Blocks.OAK_PLANKS) || l.getBlockState(planks.offset(2, -1, 0)).isAir()) wrong.add("the tornado took ground beside a build");
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-9, -2, -9), c.offset(9, 4, 9))) {
            BlockState s = q.getY() >= c.getY() ? Blocks.AIR.defaultBlockState() : q.getY() < c.getY() - 1 ? Blocks.DIRT.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
            if (l.getBlockState(q) != s && !(q.getY() == c.getY() - 1 && l.getBlockState(q).is(Blocks.WATER)) && !(q.getX() == c.getX() - 5 && q.getZ() == c.getZ() - 5)) l.setBlock(q, s, 2);
        }
        for (var e : List.of(husk, cow, hidden)) e.discard();
        return wrong;
    }
    private static LivingEntity mob(ServerLevel l, String id, BlockPos at) {
        var e = (LivingEntity) net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id)).create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        e.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
        l.addFreshEntity(e);
        return e;
    }
}
