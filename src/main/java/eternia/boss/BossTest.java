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
        w.waitForEntities(net.minecraft.world.level.ChunkPos.containing(at), 2);
        floor(w, at, Blocks.SMOOTH_STONE); clear(w, at);
        try { var said = new java.util.ArrayList<String>(); said.add(run(w, at)); BossSpec.each(b -> { clear(w, at); try { said.add(kind(w, at, b)); } catch (Exception e) { LOG.error(b.id, e); said.add("boss " + b.id + " FAILED: " + e); } }); clear(w, at); try { said.add(LandBossTest.test(w, at)); } catch (Exception e) { LOG.error("land bosses", e); said.add("land bosses FAILED: " + e); } said.add(HighTest.test(w)); clear(w, at); floor(w, at, Blocks.STONE); try { said.add(Letter.test(w, at)); } catch (Exception e) { LOG.error("boss letter", e); said.add("boss letter FAILED: " + e); } try { clear(w, at); said.add(Rush.test(w, at)); } catch (Exception e) { LOG.error("boss rush", e); said.add("boss rush FAILED: " + e); } clear(w, at); try { said.add(HenchTest.test(w, at)); } catch (Exception e) { LOG.error("henchmen", e); said.add("henchmen FAILED: " + e); } return String.join("; ", said); }
        catch (Exception e) { return "bosses FAILED: " + e; }
        finally { clear(w, at); floor(w, at, Blocks.AIR); }
    }
    private static void floor(ServerLevel w, BlockPos at, Block b) { for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) w.setBlock(at.offset(x, -1, z), b.defaultBlockState(), Block.UPDATE_CLIENTS); }
    private static void clear(ServerLevel w, BlockPos at) { for (var e : w.getEntities((net.minecraft.world.entity.Entity) null, new AABB(at).inflate(60, 30, 60), x -> !(x instanceof net.minecraft.world.entity.player.Player))) e.discard(); }

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static boolean there(String path) { return BossTest.class.getResource(path) != null; }
    private static void pool(ServerLevel w, BlockPos at, boolean full) {
        for (int y = -1; y < 9; y++) for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            boolean wall = Math.abs(x) == R || Math.abs(z) == R || y < 0; w.setBlock(at.offset(x, y, z), (wall ? y < 0 || full ? Blocks.SMOOTH_STONE : Blocks.AIR : full ? Blocks.WATER : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
    /** What every boss made from a {@link BossSpec} must do: its files are there, it is calm until hit, every move works, it can be stunned, it starts over, and it leaves its loot. */
    private static String kind(ServerLevel w, BlockPos at, BossSpec spec) {
        if (spec.swims) pool(w, at, true); try { return kind2(w, at, spec); } finally { if (spec.swims) pool(w, at, false); }
    }
    private static String kind2(ServerLevel w, BlockPos at, BossSpec spec) {
        check(spec.page().indexOf("null") < 0, "its Codex page is not finished"); check(spec.place == null || spec.title != null && spec.words.contains("{way}"), "its message does not say where it is");
        String lang; try (var in = BossTest.class.getResourceAsStream("/assets/eternia_boss_" + spec.id + "/lang/en_us.json")) { check(in != null, "it has no names, run its script in tools/"); lang = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8); } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        check(lang.contains("\"entity.eternia." + spec.id + "\""), "it has no name");
        for (var i : spec.items) { String id = i.getId().getPath(); check(lang.contains("\"item.eternia." + id + "\""), id + " has no name"); check(there("/assets/eternia/items/" + id + ".json") && there("/assets/eternia/models/item/" + id + ".json"), id + " has no picture"); }

        Vec3 mid = Vec3.atBottomCenterOf(at).add(0, spec.swims ? 3 : 0, 0); Boss c = Bosses.arrive(w, mid, spec); check(c != null, "it did not come");
        var clips = Assets.animations("eternia", "boss/" + spec.id);
        for (String k : new String[]{"idle", "walk", "arrive", "stunned", "death"}) check(clips.containsKey(k), "no clip " + k);
        for (Boss.Move m : c.moves()) check(clips.containsKey(m.id()), "no clip for its move " + m.id());
        for (int i = 0; i < 120; i++) turn(c);
        check(c.getTarget() == null && c.now() == Boss.NONE, "it picked a fight, or is stuck in " + c.now());

        LivingEntity foe = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND); foe.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000); foe.setHealth(1000); ((net.minecraft.world.entity.Mob) foe).setNoAi(true); foe.setNoGravity(spec.swims);
        foe.snapTo(mid.x, mid.y, mid.z + 4.5, 0, 0); w.addFreshEntity(foe); var blow = w.damageSources().mobAttack(foe);
        c.snapTo(mid.x, mid.y, mid.z, 0, 0); c.hurtServer(w, blow, 10); for (int i = 0; i < 12; i++) turn(c);
        check(c.getTarget() == foe, "a blow does not bother it");
        // Each move by itself, in case the fight below never picks one.
        var does = new StringBuilder();
        for (Boss.Move m : c.moves()) {
            c.calm(); for (Prop p : c.props(w)) p.discard(); c.snapTo(mid.x, mid.y, mid.z, 0, 0); c.setDeltaMovement(Vec3.ZERO); foe.snapTo(mid.x, mid.y, mid.z + 3.6, 0, 0); foe.setHealth(1000); foe.damageCooldownTime = 0; c.hurtServer(w, blow, .1f); c.setHealth(c.getMaxHealth()); c.begin(m);
            for (int i = 0; i < m.ticks() + 30; i++) { if (c.now() == m || c.now() == Boss.NONE) foe.snapTo(foe.getX(), mid.y, foe.getZ(), 0, 0); turn(c); if (foe.damageCooldownTime > 0) foe.damageCooldownTime--; if (c.now() == Boss.NONE) c.wait = 20; }
            does.append(' ').append(m.id()).append(' ').append(Math.round(1000 - foe.getHealth()));
        }
        // A fight of a minute as it picks it.
        c.calm(); for (Prop p : c.props(w)) p.discard(); c.begin(Boss.NONE); c.snapTo(mid.x, mid.y, mid.z, 0, 0); foe.snapTo(mid.x, mid.y, mid.z + 4, 0, 0); foe.setHealth(1000); var used = new java.util.TreeSet<String>(); 
        for (int i = 0; i < 1200; i++) { turn(c); if (foe.damageCooldownTime > 0) foe.damageCooldownTime--; if (i % 30 == 0) { c.damageCooldownTime = 0; c.hurtServer(w, blow, 3); } if (c.getHealth() < c.getMaxHealth() * .4f) c.setHealth(c.getMaxHealth() * .5f); if (c.now() != Boss.NONE) used.add(c.now().id()); if (foe.position().distanceTo(mid) > 12) foe.snapTo(mid.x, mid.y, mid.z + 2, 0, 0); foe.setDeltaMovement(Vec3.ZERO); }
        float took = 1000 - foe.getHealth(); check(took > 10, "in a minute it did " + took + " with " + used); check(took < 900, "in a minute it did " + took);

        c.calm(); c.begin(Boss.NONE); c.stun(60); check(c.stunned(), "it can't be stunned"); float was = c.getHealth(); c.damageCooldownTime = 0; c.hurtServer(w, blow, 10); check(was - c.getHealth() > 10, "stunned, a blow of 10 did " + (was - c.getHealth()));
        c.gather(3); check(Math.abs(c.getMaxHealth() - c.alone() * 2.2) < 1, "three players make it " + c.getMaxHealth());
        foe.discard(); for (int i = 0; i < 1000; i++) turn(c);
        check(c.getHealth() == c.getMaxHealth() && Math.abs(c.getMaxHealth() - c.alone()) < 1 && c.getTarget() == null && c.props(w).isEmpty(), "it did not settle down: " + c.getHealth() + " of " + c.getMaxHealth() + ", " + c.props(w).size() + " props, " + c.position().subtract(mid) + " from its place, after " + c.getTarget() + ", " + c.now());

        var one = eternia.dev.Mock.join(w, "boss1", mid.x + 4, mid.y, mid.z); var two = eternia.dev.Mock.join(w, "boss2", mid.x - 4, mid.y, mid.z);
        var idle = new StringBuilder();
        try {
            // Every item that does something does it, and every weapon strikes.
            c.snapTo(mid.x, mid.y, mid.z + 18, 0, 0);
            var wall = BlockPos.containing(mid.x + 4, mid.y + 1.6, mid.z - 9); w.setBlockAndUpdate(wall, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());      // something solid to look at
            for (var i : spec.items) {
                LivingEntity dummy = EntityTypes.IRON_GOLEM.create(w, EntitySpawnReason.COMMAND); ((net.minecraft.world.entity.Mob) dummy).setNoAi(true); dummy.setNoGravity(true); dummy.snapTo(mid.x + 4, mid.y, mid.z - 2.5, 0, 0); w.addFreshEntity(dummy);
                one.snapTo(mid.x + 4, mid.y, mid.z + .2, 180, 0); one.setYHeadRot(180); one.setOnGround(true); one.setHealth(10); var stack = i.get().getDefaultInstance(); one.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                if (i.get() instanceof BossItem it && it.useful()) { if (it.use(w, one, net.minecraft.world.InteractionHand.MAIN_HAND) != net.minecraft.world.InteractionResult.SUCCESS) idle.append(' ').append(i.getId().getPath()); }
                else if (i.get() instanceof BossItem.Weapon weapon) { float before = dummy.getHealth(); weapon.strike(one, dummy, true); one.attack(dummy); check(dummy.getHealth() < before, i.getId().getPath() + " does nothing"); }
                dummy.discard(); one.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); one.removeAllEffects(); one.setDeltaMovement(Vec3.ZERO);
            }
            w.removeBlock(wall, false); check(idle.isEmpty(), "these items did nothing:" + idle); c.snapTo(mid.x, mid.y, mid.z, 0, 0);
            c.provoke(one); c.provoke(two); c.damageCooldownTime = 0; c.hurtServer(w, w.damageSources().genericKill(), Float.MAX_VALUE); for (int i = 0; i < 90 && !c.isRemoved(); i++) turn(c); }
        finally { eternia.dev.Mock.leave(one); eternia.dev.Mock.leave(two); }
        check(c.isRemoved(), "it does not die");
        var left = w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(at).inflate(20), e -> true); int prizes = left.stream().filter(e -> e.getItem().getRarity() == net.minecraft.world.item.Rarity.EPIC && spec.items.stream().anyMatch(i -> e.getItem().is(i.get()))).mapToInt(e -> e.getItem().getCount()).sum();
        check(prizes == 2, "two fighters got " + prizes + " special items"); check(left.stream().map(e -> e.getItem().getItem()).distinct().count() >= 4, "it leaves hardly anything");
        return "boss " + spec.id + " OK (a minute: " + Math.round(took) + " with " + used + ", each:" + does + ")";
    }
    /** One tick, as the world does it. */
    private static void turn(Boss c) { c.setOldPosAndRot(); c.tickCount++; c.tick(); }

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
