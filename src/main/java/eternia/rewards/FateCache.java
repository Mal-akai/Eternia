package eternia.rewards;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * The Fate Cache: an ancient weathered stone that turns up half-buried in the wild, in caves and among ruins.
 * Break it and fate decides. <b>High risk, high reward</b> (GOD/Noxys, 23 Dec 2026): about half the time you win big,
 * and about half the time fate tries to kill you or makes a fool of you. Nothing here breaks terrain or anyone's builds.
 * <ul>
 * <li><b>Jackpot</b>: Legendary or Mythic satchels, fully enchanted gear, a treasure geyser, a flood of XP, a Sacred
 * Relic.</li>
 * <li><b>Doom</b>: launched to the moon (a water bucket in your hand, if you're lucky), a legendary beast, a Warden
 * waking, a creeper ring, an anvil storm, a raid party, a blast that hurts but never breaks blocks.</li>
 * <li><b>Pranks</b>: shrunk to a few inches or grown into a giant, swapped places with a mob, a fake death screen,
 * a shuffled inventory, a random teleport, a sky full of chickens.</li>
 * </ul>
 * PROVISIONAL BALANCE: weights below are first playtest values.
 */
public final class FateCache extends Block {
    public FateCache(Properties p) { super(p); }

    enum Kind { JACKPOT, DOOM, PRANK }
    interface Outcome { void run(ServerLevel l, BlockPos at, ServerPlayer p); }
    record Fate(String name, String line, Kind kind, int weight, Outcome run) {}

    /** Delayed effects: {game time, task}. */
    record Later(long at, Runnable task) {}
    static final List<Later> LATER = Collections.synchronizedList(new ArrayList<>());
    static void later(ServerLevel l, int ticks, Runnable r) { LATER.add(new Later(l.getGameTime() + ticks, r)); }

    static final Identifier SCALE = Identifier.fromNamespaceAndPath("eternia", "fate_scale");

    static final List<Fate> FATES = List.of(
        // ---- jackpots ----
        new Fate("mythic", "FORTUNE'S FAVOURITE! A Mythic Satchel!", Kind.JACKPOT, 3, (l, at, p) -> spill(l, at, Rewards.satchel(Rewards.Tier.MYTHIC))),
        new Fate("legendary", "JACKPOT! A Legendary Satchel!", Kind.JACKPOT, 7, (l, at, p) -> spill(l, at, Rewards.satchel(Rewards.Tier.LEGENDARY))),
        new Fate("epic_pair", "Two Epic Satchels!", Kind.JACKPOT, 9, (l, at, p) -> { spill(l, at, Rewards.satchel(Rewards.Tier.EPIC)); spill(l, at, Rewards.satchel(Rewards.Tier.EPIC)); }),
        new Fate("god_gear", "Fate forges you a god's armour!", Kind.JACKPOT, 8, (l, at, p) -> { for (ItemStack s : loot(l, p, "fate/god_gear")) spill(l, at, s); }),
        new Fate("geyser", "A TREASURE GEYSER!", Kind.JACKPOT, 8, (l, at, p) -> geyser(l, at, p)),
        new Fate("xp_flood", "A flood of experience!", Kind.JACKPOT, 6, (l, at, p) -> { for (int i = 0; i < 40; i++) l.addFreshEntity(new ExperienceOrb(l, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 20 + l.getRandom().nextInt(20))); }),
        new Fate("relic", "A SACRED RELIC answers your call!", Kind.JACKPOT, 2, (l, at, p) -> { for (ItemStack s : loot(l, p, "fate/relic")) spill(l, at, s); }),
        new Fate("immortal", "Fate makes you nearly immortal... for now.", Kind.JACKPOT, 5, (l, at, p) -> { spill(l, at, new ItemStack(Items.TOTEM_OF_UNDYING)); spill(l, at, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2)); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 2)); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1200, 1)); }),
        // ---- doom ----
        new Fate("moon", "TO THE MOON!", Kind.DOOM, 7, (l, at, p) -> moon(l, p)),
        new Fate("beast", "Something ANCIENT answers instead...", Kind.DOOM, 6, (l, at, p) -> beast(l, at, p)),
        new Fate("warden", "You woke something in the deep. RUN.", Kind.DOOM, 3, (l, at, p) -> { p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0)); BlockPos q = ring(l, at, 1, 6).get(0); later(l, 40, () -> mob(l, EntityTypes.WARDEN, q)); }),
        new Fate("creepers", "Ssssssss... (all around you)", Kind.DOOM, 6, (l, at, p) -> { for (BlockPos q : ring(l, at, 4, 4)) mob(l, EntityTypes.CREEPER, q); }),
        new Fate("anvils", "It's raining anvils!", Kind.DOOM, 5, (l, at, p) -> { for (int i = 0; i < 9; i++) FallingBlockEntity.fall(l, p.blockPosition().offset(i % 3 - 1, 14 + i, i / 3 - 1), Blocks.ANVIL.defaultBlockState()); }),
        new Fate("raid", "A raiding party crashes the party!", Kind.DOOM, 5, (l, at, p) -> { var q = ring(l, at, 5, 6); mob(l, EntityTypes.RAVAGER, q.get(0)); for (int i = 1; i < 5; i++) mob(l, i % 2 == 0 ? EntityTypes.VINDICATOR : EntityTypes.PILLAGER, q.get(i)); }),
        new Fate("blasts", "The ground is hissing...", Kind.DOOM, 5, (l, at, p) -> { for (int i = 0; i < 4; i++) { BlockPos q = p.blockPosition().offset(l.getRandom().nextInt(5) - 2, 0, l.getRandom().nextInt(5) - 2); fuse(l, q, 30 + i * 12); } }),
        new Fate("cursed", "CURSED.", Kind.DOOM, 4, (l, at, p) -> { p.addEffect(new MobEffectInstance(MobEffects.WITHER, 140, 1)); p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 140, 0)); p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 2)); p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 400, 2)); }),
        // ---- pranks ----
        new Fate("tiny", "Fate shrinks you down to size.", Kind.PRANK, 5, (l, at, p) -> scale(l, p, -.75, 1200)),
        new Fate("giant", "Fate makes you ENORMOUS.", Kind.PRANK, 4, (l, at, p) -> scale(l, p, 1.6, 1200)),
        new Fate("swap", "Wait... whose body is this?", Kind.PRANK, 4, (l, at, p) -> swap(l, p)),
        new Fate("fake_death", "", Kind.PRANK, 4, (l, at, p) -> fakeDeath(l, p)),
        new Fate("shuffle", "Your pack has been... reorganised.", Kind.PRANK, 4, (l, at, p) -> shuffle(p)),
        new Fate("elsewhere", "Fate sends you somewhere else entirely.", Kind.PRANK, 4, (l, at, p) -> elsewhere(l, p)),
        new Fate("chickens", "It's raining chickens!", Kind.PRANK, 4, (l, at, p) -> { for (int i = 0; i < 16; i++) mob(l, EntityTypes.CHICKEN, at.offset(l.getRandom().nextInt(9) - 4, 10 + l.getRandom().nextInt(6), l.getRandom().nextInt(9) - 4)); }),
        new Fate("bees", "Bees. Angry ones.", Kind.PRANK, 3, (l, at, p) -> { for (BlockPos q : ring(l, at, 6, 3)) { var b = mob(l, EntityTypes.BEE, q.above(2)); if (b instanceof Mob m) m.setTarget(p); } }),
        new Fate("pink", "Everything is pink now. Everything.", Kind.PRANK, 3, (l, at, p) -> { for (BlockPos q : ring(l, at, 10, 4)) { var s = mob(l, EntityTypes.SHEEP, q); if (s instanceof net.minecraft.world.entity.animal.sheep.Sheep sh) sh.setColor(net.minecraft.world.item.DyeColor.PINK); } })
    );

    static void open(ServerLevel l, BlockPos at, ServerPlayer p) {
        int total = FATES.stream().mapToInt(Fate::weight).sum(), r = l.getRandom().nextInt(total);
        Fate pick = FATES.get(0);
        for (Fate f : FATES) { r -= f.weight; if (r < 0) { pick = f; break; } }
        run(l, at, p, pick);
    }

    static void run(ServerLevel l, BlockPos at, ServerPlayer p, Fate f) {
        boolean good = f.kind == Kind.JACKPOT;
        l.sendParticles(good ? ParticleTypes.TOTEM_OF_UNDYING : f.kind == Kind.DOOM ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.WITCH, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 40, .5, .5, .5, .25);
        l.playSound(null, at, good ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : f.kind == Kind.DOOM ? SoundEvents.WITHER_SPAWN : SoundEvents.WITCH_CELEBRATE, SoundSource.BLOCKS, good ? 1f : .6f, good ? 1f : 1.3f);
        if (!f.line.isEmpty()) {
            ChatFormatting c = good ? ChatFormatting.GOLD : f.kind == Kind.DOOM ? ChatFormatting.DARK_RED : ChatFormatting.LIGHT_PURPLE;
            SatchelItem.title(p, Component.literal(good ? "JACKPOT" : f.kind == Kind.DOOM ? "DOOM" : "PRANKED").withStyle(c, ChatFormatting.BOLD), Component.literal(f.line).withStyle(c));
            p.sendSystemMessage(Component.literal("Fate Cache: " + f.line).withStyle(c, ChatFormatting.BOLD));
        }
        if (f.name.equals("mythic") || f.name.equals("relic"))
            l.getServer().getPlayerList().broadcastSystemMessage(Component.literal("★ Fate smiled on " + p.getName().getString() + ": " + f.line).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        f.run.run(l, at, p);
    }

    static void tick(MinecraftServer server) {
        if (LATER.isEmpty()) return;
        long now = server.overworld().getGameTime();
        List<Later> due = new ArrayList<>();
        synchronized (LATER) { for (Iterator<Later> it = LATER.iterator(); it.hasNext(); ) { Later t = it.next(); if (t.at <= now) { due.add(t); it.remove(); } } }
        for (Later t : due) try { t.task.run(); } catch (RuntimeException ignored) {}
    }

    // ---- the outcomes ------------------------------------------------------------------------------------------

    static void geyser(ServerLevel l, BlockPos at, ServerPlayer p) {
        for (int wave = 0; wave < 5; wave++) later(l, wave * 6, () -> {
            for (ItemStack s : loot(l, p, "fate/geyser")) {
                ItemEntity e = new ItemEntity(l, at.getX() + .5, at.getY() + .6, at.getZ() + .5, s);
                e.setDeltaMovement((l.getRandom().nextDouble() - .5) * .4, .8 + l.getRandom().nextDouble() * .5, (l.getRandom().nextDouble() - .5) * .4);
                e.setDefaultPickUpDelay(); l.addFreshEntity(e);
            }
            l.sendParticles(ParticleTypes.FIREWORK, at.getX() + .5, at.getY() + 1, at.getZ() + .5, 20, .2, 1, .2, .1);
            l.playSound(null, at, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, 1f, 1f);
        });
    }

    /** Launched sky-high. Half the time fate hands you a water bucket on the way up: land it in water or else. */
    static void moon(ServerLevel l, ServerPlayer p) {
        boolean bucket = l.getRandom().nextBoolean();
        p.setDeltaMovement(0, 5.5, 0);
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        l.playSound(null, p.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 2f, .6f);
        l.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY(), p.getZ(), 3, .3, .1, .3, 0);
        later(l, 30, () -> {
            if (bucket) { Rewards.give(p, new ItemStack(Items.WATER_BUCKET)); p.sendSystemMessage(Component.literal("Fate hands you a water bucket. Good luck.").withStyle(ChatFormatting.AQUA), true); }
            else p.sendSystemMessage(Component.literal("...and fate forgot your parachute.").withStyle(ChatFormatting.DARK_RED), true);
        });
    }

    /** A real Eternia creature of tier 3 or 4 rises from the cache. */
    static void beast(ServerLevel l, BlockPos at, ServerPlayer p) {
        String[] pool = {"barkmaul", "quillwing", "sap_warden", "sourglass", "slateback", "pyre_antler", "glacier_ram", "scree_hunter", "storm_lattice"};
        String id = pool[l.getRandom().nextInt(pool.length)];
        var h = eternia.creature.Creatures.BEASTS.get(id);
        if (h == null) { mob(l, EntityTypes.RAVAGER, ring(l, at, 1, 4).get(0)); return; }
        var e = mob(l, h.get(), ring(l, at, 1, 4).get(0));
        if (e instanceof Mob m) m.setTarget(p);
        l.playSound(null, at, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, .7f, 1.3f);
    }

    static void fuse(ServerLevel l, BlockPos q, int ticks) {
        for (int i = 0; i < ticks; i += 6) later(l, i, () -> { l.sendParticles(ParticleTypes.SMOKE, q.getX() + .5, q.getY() + .3, q.getZ() + .5, 5, .1, .1, .1, .01); l.playSound(null, q, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, .4f, 1.6f); });
        later(l, ticks, () -> l.explode(null, q.getX() + .5, q.getY() + .5, q.getZ() + .5, 3f, Level.ExplosionInteraction.NONE));
    }

    static void scale(ServerLevel l, ServerPlayer p, double amount, int ticks) {
        var a = p.getAttribute(Attributes.SCALE);
        if (a == null) return;
        a.addOrUpdateTransientModifier(new AttributeModifier(SCALE, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        l.playSound(null, p.blockPosition(), amount < 0 ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1f, amount < 0 ? 1.8f : .6f);
        later(l, ticks, () -> { var b = p.getAttribute(Attributes.SCALE); if (b != null) b.removeModifier(SCALE); p.sendSystemMessage(Component.literal("You feel like yourself again.").withStyle(ChatFormatting.GRAY), true); });
    }

    static void swap(ServerLevel l, ServerPlayer p) {
        List<Mob> mobs = l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.isAlive());
        if (mobs.isEmpty()) { var m = mob(l, EntityTypes.PIG, ring(l, p.blockPosition(), 1, 12).get(0)); if (m instanceof Mob mm) mobs = List.of(mm); else return; }
        Mob m = mobs.get(l.getRandom().nextInt(mobs.size()));
        Vec3 a = p.position(), b = m.position();
        p.teleportTo(b.x, b.y, b.z); m.teleportTo(a.x, a.y, a.z);
        l.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, 1f);
    }

    static void fakeDeath(ServerLevel l, ServerPlayer p) {
        SatchelItem.title(p, Component.literal("You died!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), Component.literal("Score: 0"));
        l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_DEATH, SoundSource.PLAYERS, 1f, 1f);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
        later(l, 60, () -> {
            SatchelItem.title(p, Component.literal("...just kidding").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), Component.literal("Fate has a sense of humour."));
            Rewards.give(p, new ItemStack(Items.CAKE));
        });
    }

    static void shuffle(ServerPlayer p) {
        var inv = p.getInventory();
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < 36; i++) items.add(inv.getItem(i));
        Collections.shuffle(items, new java.util.Random(p.getRandom().nextLong()));
        for (int i = 0; i < 36; i++) inv.setItem(i, items.get(i));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1f, .8f);
    }

    /** A random spot on solid ground up to 400 blocks away, never into water or lava. */
    static void elsewhere(ServerLevel l, ServerPlayer p) {
        for (int tries = 0; tries < 12; tries++) {
            int x = p.getBlockX() + l.getRandom().nextInt(801) - 400, z = p.getBlockZ() + l.getRandom().nextInt(801) - 400;
            l.getChunk(x >> 4, z >> 4);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            var below = l.getBlockState(new BlockPos(x, y - 1, z));
            if (y <= l.getMinY() + 1 || !below.getFluidState().isEmpty() || !below.isSolid()) continue;
            p.teleportTo(x + .5, y, z + .5);
            l.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1f, .7f);
            return;
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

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

    static Entity mob(ServerLevel l, EntityType<?> type, BlockPos at) {
        var e = type.create(l, EntitySpawnReason.TRIGGERED);
        if (e == null) return null;
        e.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, l.getRandom().nextFloat() * 360, 0);
        l.addFreshEntity(e);
        return e;
    }

    /** {@code n} standable spots in a ring of radius {@code r} around {@code at}. */
    static List<BlockPos> ring(ServerLevel l, BlockPos at, int n, int r) {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + l.getRandom().nextDouble() * .5;
            int x = at.getX() + (int) Math.round(Math.cos(a) * r), z = at.getZ() + (int) Math.round(Math.sin(a) * r);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            out.add(new BlockPos(x, Math.max(y, at.getY()), z));
        }
        return out;
    }

    /** CI: runs every outcome once near the test player, then tidies up and restores the player. */
    static String testAll(ServerLevel l, ServerPlayer p) {
        BlockPos at = p.blockPosition().offset(0, 0, -40);
        Vec3 home = p.position();
        int ok = 0;
        List<String> failed = new ArrayList<>();
        for (Fate f : FATES) {
            try { f.run.run(l, at, p); ok++; } catch (RuntimeException ex) { failed.add(f.name + " (" + ex.getClass().getSimpleName() + ")"); }
            p.teleportTo(home.x, home.y, home.z); p.setDeltaMovement(Vec3.ZERO);
        }
        // Run the delayed parts now, then clear what was spawned and restore the player.
        List<Later> pending; synchronized (LATER) { pending = new ArrayList<>(LATER); LATER.clear(); }
        for (Later t : pending) try { t.task.run(); } catch (RuntimeException ignored) {}
        LATER.clear();
        var box = new net.minecraft.world.phys.AABB(at).inflate(48, 40, 48).minmax(new net.minecraft.world.phys.AABB(BlockPos.containing(home)).inflate(48, 40, 48));
        l.getEntitiesOfClass(Entity.class, box, e -> !(e instanceof net.minecraft.world.entity.player.Player)).forEach(Entity::discard);
        p.removeAllEffects(); p.setHealth(p.getMaxHealth()); p.teleportTo(home.x, home.y, home.z);
        var s = p.getAttribute(Attributes.SCALE); if (s != null) s.removeModifier(SCALE);
        int all = FATES.stream().mapToInt(Fate::weight).sum();
        long j = FATES.stream().filter(f -> f.kind == Kind.JACKPOT).mapToInt(Fate::weight).sum(), d = FATES.stream().filter(f -> f.kind == Kind.DOOM).mapToInt(Fate::weight).sum();
        return ok + "/" + FATES.size() + " ran" + (failed.isEmpty() ? "" : ", failed " + failed) + String.format(", %d%% jackpot, %d%% doom, %d%% prank", 100 * j / all, 100 * d / all, 100 - 100 * j / all - 100 * d / all);
    }
}
