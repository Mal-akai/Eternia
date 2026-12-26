package eternia.life;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;

/** Launch test: piglins and hoglins hunt when hungry, share, guard their young, run once and hold grudges. CI requires "tribes OK". */
public final class TribeTest {
    private TribeTest() {}
    private static final String TAG = "eternia_tribe_test";

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static PathfinderMob put(ServerLevel w, BlockPos at, String id) {
        var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElseThrow();
        var m = (PathfinderMob) ((EntityType<?>) type).create(w, EntitySpawnReason.NATURAL);
        m.snapTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 0);
        m.getPersistentData().putInt("eternia_awakened", -1);
        if (m instanceof Piglin p) p.setImmuneToZombification(true);
        if (m instanceof Hoglin h) h.setImmuneToZombification(true);
        m.addTag(TAG);
        check(w.addFreshEntity(m), id + " could not be placed");
        return m;
    }

    /** Real ticks, with the events the instincts listen to. */
    private static void live(int ticks, PathfinderMob... all) {
        for (int i = 0; i < ticks; i++) for (var m : all) if (m.isAlive()) { m.setOnGround(true); m.tickCount++; m.tick(); EventHooks.fireEntityTickPost(m); }
    }
    private static void fed(PathfinderMob m, long at) {
        var s = Growth.story(m);
        m.setData(Growth.STORY, new LifeStory(s.born(), 0, s.seen(), 0, 0, at, false, Optional.empty(), 0));
        Growth.settle(m);
    }
    private static void clear(ServerLevel w, AABB area) {
        w.getEntitiesOfClass(Entity.class, area, e -> e.entityTags().contains(TAG) || e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb).forEach(Entity::discard);
    }

    public static String test(ServerLevel w) {
        var chunk = net.minecraft.world.level.ChunkPos.containing(w.getRespawnData().pos());
        BlockPos o = new BlockPos(chunk.getMinBlockX(), 260, chunk.getMinBlockZ());
        AABB area = new AABB(Vec3.atLowerCornerOf(o), Vec3.atLowerCornerOf(o.offset(16, 8, 16))).inflate(20);
        long now = w.getGameTime();
        try {
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 4; y++)
                if (y == 0 || x == 0 || z == 0 || x == 15 || z == 15) w.setBlock(o.offset(x, y, z), Blocks.STONE.defaultBlockState(), 2);

            // Hunger decides when piglins hunt; the tribe shares the kill.
            var hunter = put(w, o.offset(4, 0, 4), "minecraft:piglin");
            var mate = put(w, o.offset(6, 0, 4), "minecraft:piglin");
            var prey = put(w, o.offset(5, 0, 8), "minecraft:hoglin");
            fed(hunter, now); fed(mate, now);
            live(80, hunter, mate);
            check(!hunter.getBrain().hasMemoryValue(MemoryModuleType.ANGRY_AT) && !mate.getBrain().hasMemoryValue(MemoryModuleType.ANGRY_AT), "full piglins went hunting");
            for (var p : new PathfinderMob[]{hunter, mate}) { fed(p, now - LifeStory.DAY); p.getBrain().eraseMemory(MemoryModuleType.HUNTED_RECENTLY); }
            live(120, hunter, mate);
            check(hunter.getBrain().hasMemoryValue(MemoryModuleType.ANGRY_AT) || mate.getBrain().hasMemoryValue(MemoryModuleType.ANGRY_AT), "hungry piglins do not hunt");
            prey.hurtServer(w, w.damageSources().mobAttack(hunter), 1e6f);
            check(Growth.story(hunter).meals() == 1 && Growth.story(mate).meals() == 0, "the kill went to the wrong piglin");
            check(!Growth.story(hunter).hungry(now) && !Growth.story(mate).hungry(now), "the tribe did not share the meat");
            fed(mate, now - LifeStory.DAY);
            mate.getBrain().setMemoryWithExpiry(MemoryModuleType.ATE_RECENTLY, true, 200L);
            live(20, mate);
            check(!Growth.story(mate).hungry(now), "pork does not fill a piglin");
            clear(w, area);

            // A dying one runs once and does not fight while it runs.
            ServerPlayer p = FakePlayerFactory.get(w, new com.mojang.authlib.GameProfile(java.util.UUID.fromString("e7e12a1a-0000-4000-8000-00000000b0a4"), "TribeTester"));
            p.snapTo(o.getX() + 2.5, o.getY() + 1, o.getZ() + 2.5, 0, 0);
            p.setHealth(p.getMaxHealth());
            for (String id : new String[]{"minecraft:piglin", "minecraft:hoglin"}) {
                var m = put(w, o.offset(4, 0, 4), id);
                p.snapTo(o.getX() + 2.5, o.getY() + 1, o.getZ() + 2.5, 0, 0);
                m.setBaby(false);
                live(1, m);
                m.setHealth(m.getMaxHealth() * 0.35f);
                m.hurtServer(w, w.damageSources().playerAttack(p), m.getMaxHealth() * 0.1f);
                check(m.isAlive() && Instincts.afraid(m), "a dying " + id + " does not run");
                double before = m.distanceTo(p);
                for (int i = 0; i < 110 && m.distanceTo(p) <= before + 2; i++) live(1, m);   // the walls block some ways out
                check(m.distanceTo(p) > before + 2, id + " did not get away: " + before + " to " + m.distanceTo(p));
                check(!m.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET), id + " fights while it runs");
                check(Growth.story(m).resents(p.getUUID(), now), id + " forgot who hurt it");
                // Meeting them again: alone it backs off, with friends it does not.
                p.snapTo(m.getX() + (m.getX() > o.getX() + 8 ? -4 : 4), m.getY(), m.getZ(), 0, 0);
                m.getData(Instincts.MIND).afraidUntil = 0;
                Tribes.meet(w, m, p);
                check(Instincts.afraid(m), "a lone " + id + " is not wary");
                m.getData(Instincts.MIND).afraidUntil = 0;
                m.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
                var a = put(w, m.blockPosition().offset(m.getX() > o.getX() + 8 ? -2 : 2, -1, 0), id); var b = put(w, m.blockPosition().offset(0, -1, m.getZ() > o.getZ() + 8 ? -2 : 2), id);
                a.setBaby(false); b.setBaby(false);
                live(45, m);
                check(Tribes.friends(m) == 2, id + " sees " + Tribes.friends(m) + " friends");
                Tribes.meet(w, m, p);
                check(!Instincts.afraid(m), id + " hides behind its friends");
                clear(w, area);
            }

            // Hurt the young and the herd comes.
            var baby = put(w, o.offset(4, 0, 4), "minecraft:hoglin"); baby.setBaby(true);
            var adult = put(w, o.offset(12, 0, 12), "minecraft:hoglin"); adult.setBaby(false);
            var foe = put(w, o.offset(5, 0, 4), "minecraft:husk");
            baby.hurtServer(w, w.damageSources().mobAttack(foe), 1);
            check(adult.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == foe, "the herd leaves its young alone");

            long t = System.nanoTime();
            for (int i = 0; i < 10000; i++) Tribes.tick(w, adult);
            return "tribes OK, one tick takes " + (System.nanoTime() - t) / 10000 + " ns";
        } catch (Exception ex) {
            eternia.dev.Smoke.LOG.error("tribes", ex);
            return "tribes FAILED: " + ex.getMessage();
        } finally {
            clear(w, area);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 4; y++) w.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
