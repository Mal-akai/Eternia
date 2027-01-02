package eternia.life;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.EventHooks;

/** Launch test: villagers as common people, the few born strong, and what they remember. CI requires "common folk OK". */
public final class FolkTest {
    private FolkTest() {}
    private static final String TAG = "eternia_folk_test";

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static <T extends Mob> T place(ServerLevel w, T m, BlockPos at) {
        m.snapTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 0);
        m.getPersistentData().putInt("eternia_awakened", -1);
        m.addTag(TAG);
        check(w.addFreshEntity(m), "could not place " + m);
        return m;
    }
    private static Villager born(ServerLevel w, BlockPos at, float potential) {
        var v = EntityTypes.VILLAGER.create(w, EntitySpawnReason.NATURAL);
        v.setData(Souls.CREATURE, new CreatureSoul(UUID.randomUUID(), Math.round(100 * potential), Math.round(100 * potential), potential, CreatureSoul.Origin.NATURAL, false, false));
        eternia.folk.Being.set(v, eternia.folk.Being.kin("human", "", new int[] {10, 10, 10, 10, 10, 10}, 1));
        return place(w, v, at);
    }
    private static void live(Mob m) { m.setOnGround(true); m.tickCount++; m.tick(); EventHooks.fireEntityTickPost(m); }
    private static void clear(ServerLevel w, AABB area) {
        w.getEntitiesOfClass(Entity.class, area, e -> e.entityTags().contains(TAG) || e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb).forEach(Entity::discard);
    }

    public static String test(ServerLevel w) {
        var chunk = net.minecraft.world.level.ChunkPos.containing(w.getRespawnData().pos());
        BlockPos o = new BlockPos(chunk.getMinBlockX(), 260, chunk.getMinBlockZ());
        AABB area = new AABB(Vec3.atLowerCornerOf(o), Vec3.atLowerCornerOf(o.offset(16, 8, 16))).inflate(20);
        try {
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 4; y++)
                if (y == 0 || x == 0 || z == 0 || x == 15 || z == 15) w.setBlock(o.offset(x, y, z), Blocks.STONE.defaultBlockState(), 2);

            // The body of an untrained player, for life; the few born for more are far stronger.
            var peasant = born(w, o.offset(4, 0, 4), 1);
            check(peasant.getMaxHealth() == 20 && peasant.getAttributeValue(Attributes.ATTACK_DAMAGE) == 1 && Folk.common(peasant), "a commoner has " + peasant.getMaxHealth() + " health");
            var s = Growth.story(peasant);
            peasant.setData(Growth.STORY, new LifeStory(s.born(), 0, s.seen() - 64 * LifeStory.DAY, 0, 0, s.fedAt(), false, s.grudge(), 0));
            Growth.settle(peasant);
            check(peasant.getMaxHealth() == 20 && Souls.creature(peasant).capacity() == 100, "a commoner got stronger by growing old");
            var gifted = born(w, o.offset(11, 0, 11), 4);
            var hero = born(w, o.offset(12, 0, 4), 12);
            check(gifted.getMaxHealth() == 30 && gifted.getHealth() == 30 && gifted.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4 && hero.getMaxHealth() == 60 && hero.getAttributeValue(Attributes.ATTACK_DAMAGE) == 8,
                "the gifted have " + gifted.getMaxHealth() + " health and heroes " + hero.getMaxHealth());
            check(Growth.describe(hero).contains("hero"), "Soul Sight reads a hero as " + Growth.describe(hero));
            hero.discard();

            // Hurt one: it runs, the others hear who did it, and the gifted one comes.
            ServerPlayer p = FakePlayerFactory.get(w, new com.mojang.authlib.GameProfile(UUID.fromString("e7e12a1a-0000-4000-8000-00000000b0a5"), "FolkTester"));
            p.snapTo(o.getX() + 2.5, o.getY() + 1, o.getZ() + 2.5, 0, 0);
            p.setHealth(p.getMaxHealth());
            var other = born(w, o.offset(6, 0, 4), 1);
            peasant.hurtServer(w, w.damageSources().playerAttack(p), 1);
            check(Instincts.afraid(peasant) && Instincts.afraid(other) && other.getPlayerReputation(p) == -10, "nobody was warned");
            check(gifted.getData(Instincts.MIND).foe == p, "the gifted one looks away");
            gifted.getData(Instincts.MIND).foe = null;
            double before = peasant.distanceTo(p);
            for (int i = 0; i < 115 && peasant.distanceTo(p) <= before + 2; i++) live(peasant);
            check(peasant.distanceTo(p) > before + 2, "the commoner did not get away: " + before + " to " + peasant.distanceTo(p));

            // A bad name keeps them away and can be mended; a rescue is remembered.
            p.snapTo(other.getX() - 2, other.getY(), other.getZ(), 0, 0);
            check(!Folk.wary(other, p), "one blow to a neighbour already scares them");
            other.getGossips().add(p.getUUID(), GossipType.MAJOR_NEGATIVE, 25);
            check(Folk.wary(other, p) && other.getPlayerReputation(p) <= Folk.HATED, "they stand by a murderer");
            for (int i = 0; i < 5; i++) Folk.amends(other, p.getUUID());
            check(other.getPlayerReputation(p) == 0 && !Folk.wary(other, p), "emeralds left a name of " + other.getPlayerReputation(p));
            var zombie = place(w, EntityTypes.HUSK.create(w, EntitySpawnReason.NATURAL), o.offset(8, 0, 4));
            zombie.setTarget(other);
            zombie.hurtServer(w, w.damageSources().playerAttack(p), 1e6f);
            check(other.getPlayerReputation(p) == 5, "a rescue is worth " + other.getPlayerReputation(p));

            // The gifted fight what others run from, and grow from it.
            var foe = place(w, EntityTypes.HUSK.create(w, EntitySpawnReason.NATURAL), o.offset(8, 0, 11));
            foe.setNoAi(true); foe.setHealth(9);
            int tao = Souls.creature(gifted).capacity();
            for (int i = 0; i < 400 && foe.isAlive(); i++) { live(gifted); live(foe); }
            check(!foe.isAlive() && Souls.creature(gifted).capacity() > tao, "the gifted one did not win: husk at " + foe.getHealth() + ", " + gifted.distanceTo(foe) + " blocks away");

            other.getData(Instincts.MIND).afraidUntil = 0;
            long t = System.nanoTime();
            for (int i = 0; i < 10000; i++) { other.tickCount++; Folk.tick(w, other); }
            return "common folk OK, one tick takes " + (System.nanoTime() - t) / 10000 + " ns";
        } catch (Exception ex) {
            eternia.dev.Smoke.LOG.error("common folk", ex);
            return "common folk FAILED: " + ex.getMessage();
        } finally {
            clear(w, area);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 4; y++) w.setBlock(o.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
