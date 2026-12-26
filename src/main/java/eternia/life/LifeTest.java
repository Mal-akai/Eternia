package eternia.life;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Launch test: creatures that grow by living and eating, and their instincts. CI requires "living souls OK". */
public final class LifeTest {
    private LifeTest() {}

    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }

    private static Mob put(ServerLevel w, BlockPos at, String id) {
        var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElseThrow();
        Mob m = (Mob) ((EntityType<?>) type).create(w, EntitySpawnReason.NATURAL);
        m.snapTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 0);
        m.getPersistentData().putInt("eternia_awakened", -1);   // no lucky champions in the test
        m.addTag("eternia_life_test");
        check(w.addFreshEntity(m), id + " could not be placed");
        return m;
    }

    /** Pretends {@code days} passed while this creature's area was unloaded. */
    private static void away(Mob m, double days) {
        var s = Growth.story(m);
        long t = (long) (days * LifeStory.DAY);
        m.setData(Growth.STORY, new LifeStory(s.born(), s.lived(), s.seen() - t, s.eaten(), s.meals(), s.fedAt() - t, s.slayer(), s.grudge(), s.grudgeUntil()));
        Growth.settle(m);
    }
    private static void fresh(Mob m) {
        var s = Growth.story(m);
        m.setData(Growth.STORY, new LifeStory(s.born(), 0, s.seen(), 0, 0, s.seen(), false, java.util.Optional.empty(), 0));
        Growth.settle(m);
    }

    public static String test(ServerLevel w) {
        var chunk = net.minecraft.world.level.ChunkPos.containing(w.getRespawnData().pos());
        BlockPos o = new BlockPos(chunk.getMinBlockX(), 260, chunk.getMinBlockZ());
        AABB area = new AABB(Vec3.atLowerCornerOf(o), Vec3.atLowerCornerOf(o.offset(16, 8, 16))).inflate(4);
        try {
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) w.setBlock(o.offset(x, 0, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);

            // Growing by living, in one step after a long absence.
            Mob wolf = put(w, o.offset(3, 0, 3), "minecraft:wolf");
            fresh(wolf);
            int born = Growth.story(wolf).born(), before = Souls.creature(wolf).capacity();
            float health = wolf.getMaxHealth();
            away(wolf, 16);
            check(before == born && Math.abs(Souls.creature(wolf).capacity() - born * 2) <= 1, "16 days did not double a wolf: " + born + " to " + Souls.creature(wolf).capacity());
            check(Math.abs(wolf.getMaxHealth() - health * 1.5) < 0.1, "an old wolf is no tougher: " + health + " to " + wolf.getMaxHealth());
            int once = Souls.creature(wolf).capacity();
            Growth.settle(wolf);
            check(Souls.creature(wolf).capacity() == once, "growth was counted twice");
            away(wolf, 100000);
            check(Souls.creature(wolf).capacity() == born * 3, "an animal grew past its cap");

            // Hunger: a full predator ignores prey, a hungry one hunts, and a kill feeds it.
            fresh(wolf);
            Mob sheep = put(w, o.offset(6, 0, 3), "minecraft:sheep");
            wolf.setTarget(sheep);
            check(wolf.getTarget() == null, "a full wolf still hunts");
            away(wolf, 1);
            for (int i = 0; i < 220 && wolf.getTarget() == null; i++) { wolf.setOnGround(true); wolf.tick(); }
            check(wolf.getTarget() == sheep, "a hungry wolf does not hunt");
            check(Instincts.afraid(sheep), "the sheep does not notice it is hunted");
            int room = Souls.creature(wolf).capacity(), prize = Souls.creature(sheep).current();
            long sun = GaiaSun.get(w.getServer()).tao();
            sheep.hurtServer(w, w.damageSources().mobAttack(wolf), 1e6f);
            int gain = Souls.creature(wolf).capacity() - room, share = (int) (prize * Extraction.PREY.efficiency);
            // Souls are rolled: a big sheep can be more than a small wolf has room for before its cap.
            int fits = Math.min(share, Growth.story(wolf).born() * 3 - room);
            check(Math.abs(gain - fits) <= 1 && Growth.story(wolf).meals() == 1 && !Growth.story(wolf).hungry(w.getGameTime()), "a meal of " + prize + " Tao gave " + gain);
            check(GaiaSun.get(w.getServer()).tao() - sun >= prize - share, "the rest of the sheep's Tao was lost");
            check(Souls.creature(sheep).current() == 0, "a dead sheep still holds Tao");

            // Saved with the creature.
            var problems = net.minecraft.util.ProblemReporter.DISCARDING;
            var out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(problems, w.registryAccess());
            wolf.saveWithoutId(out);
            Mob copy = (Mob) wolf.getType().create(w, EntitySpawnReason.LOAD);
            copy.load(net.minecraft.world.level.storage.TagValueInput.create(problems, w.registryAccess(), out.buildResult()));
            check(Growth.story(copy).equals(Growth.story(wolf)) && Souls.creature(copy).equals(Souls.creature(wolf)) && copy.getMaxHealth() == wolf.getMaxHealth(), "a saved wolf forgets its life");

            // Herds scatter together, and remember.
            Mob a = put(w, o.offset(8, 0, 8), "minecraft:cow"), b = put(w, o.offset(10, 0, 8), "minecraft:cow");
            Mob husk = put(w, o.offset(8, 0, 12), "minecraft:husk");
            Vec3 stood = b.position();
            a.hurtServer(w, w.damageSources().mobAttack(husk), 1);
            check(Instincts.afraid(a) && Instincts.afraid(b), "the herd did not take fright");
            // A frightened animal tries random places until one is on this small stage, so give it time.
            for (int i = 0; i < 400 && b.position().distanceTo(stood) <= 1.5; i++) { b.setOnGround(true); b.tick(); }
            check(b.position().distanceTo(stood) > 1.5, "a frightened cow stood still");

            // A dying spider breaks off once; the undead never do.
            Mob spider = put(w, o.offset(2, 0, 12), "minecraft:spider");
            for (Mob m : List.of(spider, husk)) { m.setHealth(m.getMaxHealth() * 0.35f); m.hurtServer(w, w.damageSources().mobAttack(wolf), m.getMaxHealth() * 0.1f); }
            check(Instincts.afraid(spider) && !Instincts.afraid(husk), "fear of death is wrong: spider " + Instincts.afraid(spider) + ", husk " + Instincts.afraid(husk));

            // A seasoned monster stays in the world, a new one does not count, and there is a limit.
            check(!Growth.kept(w, husk), "a new husk is already kept");
            fresh(husk); away(husk, 9);
            check(Growth.kept(w, husk), "a seasoned husk can despawn");
            husk.discard();
            check(!Growth.kept(w, husk), "a kept husk was not let go");
            int kept = 0;
            for (int i = 0; i < Growth.KEEP + 4; i++) { Mob z = put(w, o.offset(14, 0, 14), "minecraft:husk"); away(z, 9); if (Growth.kept(w, z)) kept++; }
            check(kept == Growth.KEEP, "kept " + kept + " seasoned monsters");

            long t = System.nanoTime();
            for (int i = 0; i < 10000; i++) Growth.settle(wolf);
            return "living souls OK, one update takes " + (System.nanoTime() - t) / 10000 + " ns";
        } catch (Exception ex) {
            eternia.dev.Smoke.LOG.error("living souls", ex);
            return "living souls FAILED: " + ex.getMessage();
        } finally {
            w.getEntitiesOfClass(Entity.class, area.inflate(16), e -> e.entityTags().contains("eternia_life_test") || e instanceof net.minecraft.world.entity.item.ItemEntity || e instanceof net.minecraft.world.entity.ExperienceOrb).forEach(Entity::discard);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) w.setBlock(o.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
        }
    }
}
