package eternia.boss;

import eternia.model.Assets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/** Launch test, high above spawn: Rentfree's art, its three homes, how it loses and finds them, and its defeat. */
public final class BossTest {
    private BossTest() {}
    private static void check(boolean ok, String what) { if (!ok) throw new IllegalStateException(what); }
    private static final int R = 22;

    public static String test(ServerLevel w) {
        BlockPos at = w.getRespawnData().pos().atY(230);
        w.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 1);
        floor(w, at, Blocks.SMOOTH_STONE); clear(w, at);
        try { return run(w, at); }
        catch (Exception e) { return "bosses FAILED: " + e; }
        finally { clear(w, at); floor(w, at, Blocks.AIR); }
    }
    private static void floor(ServerLevel w, BlockPos at, Block b) { for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) w.setBlock(at.offset(x, -1, z), b.defaultBlockState(), Block.UPDATE_CLIENTS); }
    private static void clear(ServerLevel w, BlockPos at) { for (var e : w.getEntities((net.minecraft.world.entity.Entity) null, new AABB(at).inflate(60, 30, 60), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard(); }

    private static String run(ServerLevel w, BlockPos at) {
        var clips = Assets.animations("eternia", "boss/rentfree"); var empty = Assets.animations("eternia", "boss/vacancy");
        for (var m : Rentfree.Move.values()) check(m.clip == null || clips.containsKey(m.clip), "no clip " + m.clip);
        for (String c : new String[]{"idle", "walk", "death"}) check(clips.containsKey(c), "no clip " + c);
        for (Home h : Home.values()) check(clips.containsKey("wear_" + h.id) && (h == Home.NONE || clips.containsKey("tuck_" + h.id) && empty.containsKey(h.id)), "no pose for the " + h.id);
        var biomes = w.registryAccess().lookupOrThrow(Registries.BIOME);
        check(biomes.getOrThrow(Biomes.BEACH).is(Tags.Biomes.IS_BEACH) && !biomes.getOrThrow(Biomes.PLAINS).is(Tags.Biomes.IS_BEACH), "beaches are not beaches");

        Rentfree c = Bosses.arrive(w, Vec3.atBottomCenterOf(at)); check(c != null, "it did not come");
        check(c.home() != Home.NONE && c.spares(w).size() == 2 && c.spares(w).stream().noneMatch(v -> v.home() == c.home()), "it brought " + c.spares(w).size() + " spare homes");
        for (int i = 0; i < 80; i++) c.tick();
        check(c.getTarget() == null && c.now() == Rentfree.Move.NONE, "it picked a fight");

        // Blows land on the house first, then the house comes down.
        LivingEntity foe = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND); foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); foe.setHealth(1000); ((net.minecraft.world.entity.Mob) foe).setNoAi(true);
        foe.snapTo(at.getX() + .5, at.getY(), at.getZ() + 4.5, 0, 0); w.addFreshEntity(foe);
        c.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0); var blow = w.damageSources().mobAttack(foe);
        c.hurtServer(w, blow, 30);
        check(c.getHealth() == c.getMaxHealth() && Math.abs(c.solid() - (Rentfree.WALLS - 30)) < 2, "a blow of 30 left " + c.getHealth() + " health and " + c.solid() + " of the house");
        double hurt = 0; Rentfree.Move used = null;
        for (int i = 0; i < 200 && hurt == 0; i++) { c.tick(); hurt = foe.getMaxHealth() - foe.getHealth(); if (c.now() != Rentfree.Move.NONE) used = c.now(); }
        check(hurt > 3 && hurt < 12, "its " + used + " took " + hurt);
        c.damageCooldownTime = 0; c.hurtServer(w, blow, 500);
        check(c.home() == Home.NONE && c.now() == Rentfree.Move.EVICTED && c.getHealth() == c.getMaxHealth(), "the house stood, or the blow went through it");
        c.damageCooldownTime = 0; c.hurtServer(w, blow, 20);
        check(Math.abs(c.getMaxHealth() - c.getHealth() - 30) < 2, "a soft crab lost " + (c.getMaxHealth() - c.getHealth()) + " to a blow of 20");

        // It runs for a new home.
        int ticks = 0; while (c.home() == Home.NONE && ticks++ < 400) c.tick();
        check(c.home() != Home.NONE && c.spares(w).size() == 1, "it found no home in " + ticks + " ticks, spares " + c.spares(w).size());
        // Smash the last one and break its own: nowhere left to go.
        Vacancy last = c.spares(w).getFirst(); last.hurtServer(w, blow, 60); check(last.isRemoved() && c.spares(w).isEmpty(), "a smashed home stood");
        c.damageCooldownTime = 0; c.hurtServer(w, blow, 500);
        for (int i = 0; i < 160; i++) c.tick();
        check(c.home() == Home.NONE, "it found a home that was not there");

        // A home goes round whoever hides in it, however big they are.
        Vacancy round = Bosses.VACANCY.get().create(w, EntitySpawnReason.EVENT); round.snapTo(foe.position()); w.addFreshEntity(round); round.wear(foe, 40);
        check(round.modelScale() > 1.4f, "a home of size " + round.modelScale() + " round an iron golem"); round.discard();

        // Left alone it starts over.
        foe.discard(); for (int i = 0; i < 1000; i++) c.tick();
        check(c.home() != Home.NONE && c.getHealth() == c.getMaxHealth() && c.spares(w).size() == 2, "it did not settle down: " + c.home() + ", " + c.getHealth() + " health, " + c.spares(w).size() + " spares");
        c.gather(3); check(Math.abs(c.getMaxHealth() - Rentfree.HEALTH * 2.2) < 1 && c.getHealth() == c.getMaxHealth(), "three players make it " + c.getMaxHealth());
        c.settle(w);
        // A friend who joins late makes it tougher, once, and it stays as hurt as it was. Whoever only watches does not count.
        var one = eternia.dev.Mock.join(w, "crab1", at.getX() + 3, at.getY(), at.getZ()); var two = eternia.dev.Mock.join(w, "crab2", at.getX() - 3, at.getY(), at.getZ());
        try {
            c.provoke(one); check(c.getMaxHealth() == Rentfree.HEALTH, "someone who only watches made it " + c.getMaxHealth());
            c.evict(w); c.setHealth(c.getMaxHealth() * .6f); float share = c.getHealth() / c.getMaxHealth(); check(share < .7f, "it was not hurt"); c.provoke(two); c.provoke(one); c.provoke(two);
            check(Math.abs(c.getMaxHealth() - Rentfree.HEALTH * 1.6) < 1 && Math.abs(c.getHealth() / c.getMaxHealth() - share) < .01, "a late friend made it " + c.getHealth() + " of " + c.getMaxHealth());
        } finally { eternia.dev.Mock.leave(one); eternia.dev.Mock.leave(two); }
        c.damageCooldownTime = 0; c.hurtServer(w, w.damageSources().genericKill(), Float.MAX_VALUE);
        for (int i = 0; i < 70 && !c.isRemoved(); i++) c.tick();
        check(c.isRemoved() && w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(20), e -> e.getItem().is(Bosses.MOBILE_HOME.get())).stream().mapToInt(e -> e.getItem().getCount()).sum() == 2, "it did not leave a Mobile Home for each of the two");
        return "bosses OK (Rentfree found a new home in " + ticks + " ticks)";
    }
}
