package eternia.rewards;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The Fate Cache: break it and fate decides. Most outcomes are good (loot, satchels, XP, gear), some are just fun
 * (chickens raining, a cake party), and some are traps (a monster ring, a fused blast that hurts but never breaks
 * blocks, an anvil from the sky). Nothing an outcome does destroys terrain or other players' builds.
 * PROVISIONAL BALANCE: weights below are first playtest values.
 */
public final class FateCache extends Block {
    public FateCache(Properties p) { super(p); }

    interface Outcome { void run(ServerLevel l, BlockPos at, ServerPlayer p); }
    record Fate(String name, String line, int weight, boolean good, Outcome run) {}

    static final List<Fate> FATES = List.of(
        new Fate("satchel", "Fate smiles: a satchel!", 14, true, (l, at, p) -> spill(l, at, Rewards.satchel(l.getRandom().nextFloat() < .25f ? Rewards.Tier.RARE : Rewards.Tier.UNCOMMON))),
        new Fate("burst", "A burst of treasure!", 12, true, (l, at, p) -> { for (ItemStack s : loot(l, p, "fate/burst")) spill(l, at, s); }),
        new Fate("xp", "A fountain of experience!", 9, true, (l, at, p) -> { for (int i = 0; i < 18; i++) l.addFreshEntity(new ExperienceOrb(l, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 6 + l.getRandom().nextInt(8))); }),
        new Fate("gear", "Fate arms you!", 9, true, (l, at, p) -> { for (ItemStack s : loot(l, p, "fate/gear")) spill(l, at, s); }),
        new Fate("diamond_rain", "It's raining diamonds!", 4, true, (l, at, p) -> rain(l, at, () -> new ItemStack(l.getRandom().nextInt(4) == 0 ? Items.DIAMOND : Items.EMERALD), 10)),
        new Fate("feast", "A feast for a hero!", 6, true, (l, at, p) -> { spill(l, at, new ItemStack(Items.GOLDEN_APPLE, 2)); spill(l, at, new ItemStack(Items.COOKED_BEEF, 12)); spill(l, at, new ItemStack(Items.CAKE)); }),
        new Fate("companion", "A loyal companion finds you!", 4, true, (l, at, p) -> tame(l, at, p)),
        new Fate("key", "A key, humming with a dungeon inside it!", 4, true, (l, at, p) -> spill(l, at, new ItemStack(l.getRandom().nextInt(4) == 0 ? com.eternia.dungeons.DungeonItems.UNCOMMON.get() : com.eternia.dungeons.DungeonItems.COMMON.get()))),
        new Fate("double", "Two more Fate Caches! Dare you?", 4, true, (l, at, p) -> spill(l, at, new ItemStack(Rewards.FATE_CACHE_ITEM.get(), 2))),
        new Fate("chickens", "It's raining chickens!", 5, false, (l, at, p) -> { for (int i = 0; i < 10; i++) mob(l, EntityTypes.CHICKEN, at.offset(l.getRandom().nextInt(7) - 3, 8 + l.getRandom().nextInt(4), l.getRandom().nextInt(7) - 3)); }),
        new Fate("party", "Party time!", 5, false, (l, at, p) -> { spill(l, at, new ItemStack(Items.CAKE)); spill(l, at, new ItemStack(Items.FIREWORK_ROCKET, 8)); for (int i = 0; i < 5; i++) mob(l, EntityTypes.FIREWORK_ROCKET, at.offset(l.getRandom().nextInt(5) - 2, 1, l.getRandom().nextInt(5) - 2)); }),
        new Fate("pig", "A pig. With a saddle. Why not?", 3, false, (l, at, p) -> { mob(l, EntityTypes.PIG, at); spill(l, at, new ItemStack(Items.SADDLE)); spill(l, at, new ItemStack(Items.CARROT_ON_A_STICK)); }),
        new Fate("ambush", "AMBUSH! Fate wants a fight.", 7, false, (l, at, p) -> ring(l, at, l.getRandom().nextBoolean() ? EntityTypes.ZOMBIE : EntityTypes.SKELETON, 5)),
        new Fate("blast", "Something is hissing...", 5, false, (l, at, p) -> BLASTS.add(new long[]{at.asLong(), l.getGameTime() + 50, l.dimension().identifier().hashCode()})),
        new Fate("anvil", "Look up!", 4, false, (l, at, p) -> FallingBlockEntity.fall(l, p.blockPosition().above(12), Blocks.ANVIL.defaultBlockState())),
        new Fate("webs", "Webbed! And something is coming...", 4, false, (l, at, p) -> { for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-1, 0, -1), p.blockPosition().offset(1, 1, 1))) if (l.getBlockState(q).isAir()) l.setBlock(q, Blocks.COBWEB.defaultBlockState(), 3); ring(l, at, EntityTypes.CAVE_SPIDER, 3); }),
        new Fate("lightning", "The sky answers!", 3, false, (l, at, p) -> { var b = EntityTypes.LIGHTNING_BOLT.create(l, EntitySpawnReason.TRIGGERED); if (b != null) { b.snapTo(Vec3.atBottomCenterOf(at.offset(2, 0, 0))); l.addFreshEntity(b); } }),
        new Fate("launch", "Up you go!", 3, false, (l, at, p) -> { p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 2)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0)); })
    );

    /** Fused blasts waiting to go off: {pos, game time, dimension hash}. */
    static final List<long[]> BLASTS = new ArrayList<>();

    static void open(ServerLevel l, BlockPos at, ServerPlayer p) {
        int total = FATES.stream().mapToInt(Fate::weight).sum(), r = l.getRandom().nextInt(total);
        Fate pick = FATES.get(0);
        for (Fate f : FATES) { r -= f.weight; if (r < 0) { pick = f; break; } }
        run(l, at, p, pick);
    }

    static void run(ServerLevel l, BlockPos at, ServerPlayer p, Fate f) {
        l.sendParticles(f.good ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.WITCH, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 30, .4, .4, .4, .2);
        l.playSound(null, at, f.good ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.WITCH_CELEBRATE, SoundSource.BLOCKS, 1.2f, f.good ? 1.2f : .9f);
        p.sendSystemMessage(Component.literal("Fate Cache: " + f.line).withStyle(f.good ? ChatFormatting.GOLD : ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
        f.run.run(l, at, p);
    }

    static void tick(MinecraftServer server) {
        if (BLASTS.isEmpty()) return;
        for (Iterator<long[]> it = BLASTS.iterator(); it.hasNext(); ) {
            long[] b = it.next();
            for (ServerLevel l : server.getAllLevels()) {
                if (l.dimension().identifier().hashCode() != (int) b[2]) continue;
                BlockPos at = BlockPos.of(b[0]);
                if (l.getGameTime() < b[1]) {
                    if (l.getGameTime() % 5 == 0) { l.sendParticles(ParticleTypes.SMOKE, at.getX() + .5, at.getY() + .6, at.getZ() + .5, 4, .1, .1, .1, .01); l.playSound(null, at, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, .5f, 1.5f); }
                    continue;
                }
                l.explode(null, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 2.6f, Level.ExplosionInteraction.NONE);
            }
            if (server.overworld().getGameTime() >= b[1]) it.remove();
        }
    }

    static List<ItemStack> loot(ServerLevel l, ServerPlayer p, String path) {
        var table = l.getServer().reloadableRegistries().getLootTable(Rewards.table(path));
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(l).withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, p.position())
            .withOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, p).withLuck(p.getLuck())
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        return table.getRandomItems(params);
    }

    static void spill(ServerLevel l, BlockPos at, ItemStack s) {
        if (s.isEmpty()) return;
        ItemEntity e = new ItemEntity(l, at.getX() + .5, at.getY() + .6, at.getZ() + .5, s);
        e.setDeltaMovement((l.getRandom().nextDouble() - .5) * .3, .35 + l.getRandom().nextDouble() * .2, (l.getRandom().nextDouble() - .5) * .3);
        e.setDefaultPickUpDelay();
        l.addFreshEntity(e);
    }

    static void rain(ServerLevel l, BlockPos at, java.util.function.Supplier<ItemStack> what, int n) {
        for (int i = 0; i < n; i++) {
            ItemEntity e = new ItemEntity(l, at.getX() + .5 + l.getRandom().nextInt(7) - 3, at.getY() + 9 + l.getRandom().nextInt(4), at.getZ() + .5 + l.getRandom().nextInt(7) - 3, what.get());
            l.addFreshEntity(e);
        }
    }

    static net.minecraft.world.entity.Entity mob(ServerLevel l, EntityType<?> type, BlockPos at) {
        var e = type.create(l, EntitySpawnReason.TRIGGERED);
        if (e == null) return null;
        e.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, l.getRandom().nextFloat() * 360, 0);
        l.addFreshEntity(e);
        return e;
    }

    static void ring(ServerLevel l, BlockPos at, EntityType<?> type, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            BlockPos q = at.offset((int) Math.round(Math.cos(a) * 4), 0, (int) Math.round(Math.sin(a) * 4));
            int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q.getX(), q.getZ());
            mob(l, type, new BlockPos(q.getX(), Math.max(y, at.getY()), q.getZ()));
        }
    }

    static void tame(ServerLevel l, BlockPos at, ServerPlayer p) {
        var e = mob(l, l.getRandom().nextBoolean() ? EntityTypes.WOLF : EntityTypes.CAT, at);
        if (e instanceof net.minecraft.world.entity.TamableAnimal t) t.tame(p);
    }

    /** CI: runs every outcome once, far from anything, and reports how many ran cleanly. */
    static String testAll(ServerLevel l, ServerPlayer p) {
        BlockPos at = p.blockPosition().offset(0, 0, -40);
        int ok = 0;
        List<String> failed = new ArrayList<>();
        for (Fate f : FATES) {
            try { f.run.run(l, at, p); ok++; } catch (RuntimeException ex) { failed.add(f.name + " (" + ex.getClass().getSimpleName() + ")"); }
        }
        // Clear the mess: webs, spawned mobs and dropped items near the test spot.
        for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-1, 0, -1), p.blockPosition().offset(1, 1, 1))) if (l.getBlockState(q).is(Blocks.COBWEB)) l.removeBlock(q, false);
        var box = new net.minecraft.world.phys.AABB(at).inflate(12, 20, 12);
        int good = (int) FATES.stream().filter(Fate::good).mapToInt(Fate::weight).sum(), all = FATES.stream().mapToInt(Fate::weight).sum();
        l.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box, e -> !(e instanceof net.minecraft.world.entity.player.Player) && !(e instanceof net.minecraft.world.entity.TamableAnimal)).forEach(net.minecraft.world.entity.Entity::discard);
        p.removeEffect(MobEffects.LEVITATION);
        return ok + "/" + FATES.size() + " ran" + (failed.isEmpty() ? "" : ", failed " + failed) + ", " + Math.round(100.0 * good / all) + "% good";
    }
}
