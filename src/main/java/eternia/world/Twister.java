package eternia.world;

import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.SpellFx;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Whirlwinds made by a wind skill shot into the right sky ({@link SkyScience}). A tornado wanders off the way its maker
 * looked, spins monsters (and players its maker may fight) up into the air and lets them fall. It never breaks a block,
 * and leaves its maker, allies, animals, villagers and anything under a roof alone. A dust devil only looks the part.
 */
public final class Twister {
    private Twister() {}
    static final int LASTS = 500, DUST_LASTS = 240, MOST = 3, REACH = 8;
    static final double SPEED = .06;
    static final float DAMAGE = 2;

    private record One(java.util.UUID maker, ServerLevel level, Vec3 from, float yaw, SpellFx fx, int[] age) {}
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
        SpellFx fx = SpellFx.spawn(l, at, SpellFx.TORNADO, dust ? 0xb8a382 : 0x7a7f88, dust ? .35f : 1, dust ? DUST_LASTS : LASTS, look, 0, -1);
        if (!dust) ALL.add(new One(p.getUUID(), l, at, fx.getYRot(), fx, new int[1]));
        l.playSound(null, BlockPos.containing(at), SoundEvents.BREEZE_WHIRL, SoundSource.WEATHER, dust ? .5f : 1.5f, dust ? 1.3f : .6f);
    }

    static void tick(ServerLevel l) {
        if (ALL.isEmpty()) return;
        ALL.removeIf(o -> o.level == l && (++o.age[0] > LASTS - 40 || o.fx.isRemoved()));
        for (One o : ALL) if (o.level == l && o.age[0] > 30 && o.age[0] % 2 == 0) spin(o);
    }

    private static void spin(One o) {
        Vec3 c = o.from.add(path(o.age[0], o.yaw));
        BlockPos column = BlockPos.containing(c);
        if (!o.level.isLoaded(column)) return;
        double ground = o.level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
        var maker = o.level.getServer().getPlayerList().getPlayer(o.maker);
        if (o.age[0] % 40 == 0) o.level.playSound(null, column.atY((int) ground), SoundEvents.BREEZE_WHIRL, SoundSource.WEATHER, 1.2f, .6f);
        for (LivingEntity e : o.level.getEntitiesOfClass(LivingEntity.class, new AABB(c.x - REACH, ground - 3, c.z - REACH, c.x + REACH, ground + 14, c.z + REACH), x -> takes(o, maker, x))) {
            double dx = e.getX() - c.x, dz = e.getZ() - c.z, r = Math.max(.5, Math.sqrt(dx * dx + dz * dz));
            if (r > REACH) continue;
            double pull = r > 2.5 ? -.16 : .05, turn = .34, lift = e.getY() < ground + 7 ? .2 : -.02;
            Vec3 v = new Vec3((dx * pull - dz * turn) / r, 0, (dz * pull + dx * turn) / r);
            double hold = 1 - e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            Vec3 now = e.getDeltaMovement();
            e.setDeltaMovement(now.x * .6 + v.x * hold, Math.min(.55, now.y + lift * hold), now.z * .6 + v.z * hold);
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

    static void clear() { for (One o : ALL) o.fx.discard(); ALL.clear(); }

    /** Launch test: spins a monster up, leaves a cow and a sheltered monster on the ground, and breaks no block. */
    static List<String> test(ServerPlayer p, BlockPos c) {
        ServerLevel l = p.level().getServer().overworld();
        var wrong = new ArrayList<String>();
        var husk = mob(l, "husk", c.offset(3, 0, 0)); var cow = mob(l, "cow", c.offset(-3, 0, 0)); var hidden = mob(l, "husk", c.offset(0, 0, 4));
        l.setBlock(c.offset(0, 3, 4), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
        One o = new One(p.getUUID(), l, Vec3.atBottomCenterOf(c), 0, new SpellFx(SpellFx.TYPE.get(), l), new int[]{31});
        for (int i = 0; i < 5; i++) spin(o);
        if (husk.getDeltaMovement().y < .3) wrong.add("the tornado did not lift a monster");
        if (cow.getDeltaMovement().y > .1) wrong.add("the tornado took a cow");
        if (hidden.getDeltaMovement().y > .1) wrong.add("the tornado took a monster under a roof");
        l.setBlock(c.offset(0, 3, 4), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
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
