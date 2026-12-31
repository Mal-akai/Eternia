package eternia.rewards;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rewards that hook new players fast (asked for by Noxys, 23 Dec 2026): loot satchels to open, Fate Caches to
 * gamble on, a starter satchel, a daily login streak, satchel drops from monsters, and 50 one-of-a-kind reward
 * relics that are creative/admin only.
 * PROVISIONAL BALANCE: drop rates, upgrade odds and loot contents are first playtest values.
 */
public final class Rewards {
    private Rewards() {}

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");

    /** Satchel tiers, weakest first. */
    public enum Tier {
        COMMON(ChatFormatting.WHITE, .12f), UNCOMMON(ChatFormatting.GREEN, .09f), RARE(ChatFormatting.AQUA, .06f),
        EPIC(ChatFormatting.LIGHT_PURPLE, .04f), LEGENDARY(ChatFormatting.GOLD, .02f), MYTHIC(ChatFormatting.RED, 0f);
        public final ChatFormatting color; public final float upgrade;
        Tier(ChatFormatting color, float upgrade) { this.color = color; this.upgrade = upgrade; }
        public String title() { return name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT); }
        public Tier next() { return this == MYTHIC ? MYTHIC : values()[ordinal() + 1]; }
    }

    public static final Map<Tier, DeferredItem<SatchelItem>> SATCHELS = new LinkedHashMap<>();
    static {
        for (Tier t : Tier.values()) {
            Rarity r = t.ordinal() >= 3 ? Rarity.EPIC : t.ordinal() == 2 ? Rarity.RARE : t.ordinal() == 1 ? Rarity.UNCOMMON : Rarity.COMMON;
            SATCHELS.put(t, ITEMS.registerItem(t.name().toLowerCase(java.util.Locale.ROOT) + "_satchel", p -> new SatchelItem(p, t, false), () -> new Item.Properties().rarity(r).stacksTo(16)));
        }
    }
    public static final DeferredItem<SatchelItem> STARTER = ITEMS.registerItem("starter_satchel", p -> new SatchelItem(p, Tier.UNCOMMON, true), () -> new Item.Properties().rarity(Rarity.UNCOMMON).stacksTo(1));

    public static final DeferredBlock<FateCache> FATE_CACHE = BLOCKS.registerBlock("fate_cache", FateCache::new,
        () -> BlockBehaviour.Properties.of().strength(.6f).sound(SoundType.AMETHYST).lightLevel(s -> 7));
    public static final DeferredItem<BlockItem> FATE_CACHE_ITEM = ITEMS.registerSimpleBlockItem("fate_cache", FATE_CACHE, () -> new Item.Properties().rarity(Rarity.RARE));

    /** The 50 reward relics: ten finishes × five forms. Ids are reward_<finish>_<form>. */
    static final String[] FINISHES = {"gilded", "silver", "bronze", "crimson", "azure", "verdant", "violet", "obsidian", "frostbound", "sunforged"};
    static final String[] FORMS = {"crown", "medal", "chalice", "heart", "sigil"};
    public static final List<DeferredItem<Item>> RELICS = new ArrayList<>();
    static {
        for (String f : FINISHES) for (String form : FORMS)
            RELICS.add(ITEMS.registerItem("reward_" + f + "_" + form, RewardRelic::new, () -> new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant()));
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register("rewards", () -> CreativeModeTab.builder()
            .title(Component.literal("Eternia • Rewards"))
            .icon(() -> new ItemStack(SATCHELS.get(Tier.LEGENDARY).get()))
            .displayItems((params, out) -> {
                out.accept(STARTER.get());
                SATCHELS.values().forEach(s -> out.accept(s.get()));
                out.accept(FATE_CACHE_ITEM.get());
                RELICS.forEach(r -> out.accept(r.get()));
            }).build());
        TABS.register(bus);
        NeoForge.EVENT_BUS.addListener(Rewards::drops);
        NeoForge.EVENT_BUS.addListener(Rewards::login);
        NeoForge.EVENT_BUS.addListener(Rewards::playerTick);
        NeoForge.EVENT_BUS.addListener(Rewards::broke);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { FateCache.tick(e.getServer()); placeWild(e.getServer().overworld()); });
        NeoForge.EVENT_BUS.addListener(Rewards::newChunk);
    }

    static ResourceKey<LootTable> table(String path) { return ResourceKey.create(Registries.LOOT_TABLE, Identifier.fromNamespaceAndPath("eternia", path)); }

    public static ItemStack satchel(Tier t) { return new ItemStack(SATCHELS.get(t).get()); }

    // ---- monsters drop satchels and Fate Caches -----------------------------------------------------------

    static void drops(LivingDropsEvent e) {
        if (!(e.getEntity().level() instanceof ServerLevel l) || !(e.getSource().getEntity() instanceof Player)) return;
        if (!(e.getEntity() instanceof Enemy) || !(e.getEntity() instanceof Mob m)) return;
        EntitySpawnReason why = m.getSpawnType();
        if (why == EntitySpawnReason.SPAWNER || why == EntitySpawnReason.TRIAL_SPAWNER) return;
        int tier = m instanceof eternia.creature.Beast b ? b.def.tier() : 0;
        ItemStack drop = roll(m.getRandom().nextFloat(), tier);
        if (!drop.isEmpty()) e.getDrops().add(new net.minecraft.world.entity.item.ItemEntity(l, m.getX(), m.getY() + .5, m.getZ(), drop));
    }

    /** What one monster kill drops, if anything. {@code r} is uniform in [0,1); tougher creatures drop more and better. */
    static ItemStack roll(float r, int tier) {
        float scale = 1 + tier * .75f;
        if (r < .0006f * scale) return satchel(Tier.EPIC);
        if (r < .004f * scale) return satchel(Tier.RARE);
        if (r < .016f * scale) return satchel(Tier.UNCOMMON);
        if (r < .032f * scale) return new ItemStack(FATE_CACHE_ITEM.get());
        if (r < .07f * scale) return satchel(Tier.COMMON);
        return ItemStack.EMPTY;
    }

    // ---- starter satchel and the daily streak ------------------------------------------------------------

    /**
     * A player's reward claims. They live in the part of the player data that NeoForge carries over on death, so dying
     * can't reopen a claim or reset a streak. Older builds kept them beside it; those are moved over here.
     */
    static CompoundTag claims(ServerPlayer p) {
        CompoundTag all = p.getPersistentData(), kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        all.put(Player.PERSISTED_NBT_TAG, kept);
        for (String key : List.of("eternia_starter_given", "eternia_daily_day", "eternia_daily_streak")) {
            var old = all.get(key);
            if (old == null) continue;
            if (!kept.contains(key)) kept.put(key, old);
            all.remove(key);
        }
        return kept;
    }

    /** Called when a new soul leaves the White Room for the first time. */
    public static void starter(ServerPlayer p) {
        CompoundTag d = claims(p);
        if (d.getBooleanOr("eternia_starter_given", false)) return;
        d.putBoolean("eternia_starter_given", true);
        give(p, new ItemStack(STARTER.get()));
        p.sendSystemMessage(Component.literal("A Starter Satchel waits in your pack. Right-click it to open it!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    static void login(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) daily(p); }

    static void playerTick(PlayerTickEvent.Post e) { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 1200 == 0) daily(p); }

    /** Tier for the n-th day of a streak (1-based). The streak repeats every 7 days, and day 7 is Epic. */
    public static Tier dailyTier(int streak) {
        int day = (streak - 1) % 7 + 1;
        return day == 7 ? Tier.EPIC : day >= 5 ? Tier.RARE : day >= 3 ? Tier.UNCOMMON : Tier.COMMON;
    }

    /** New streak value after a login on {@code today}, given the last claimed day (-1 when never). */
    public static int streak(long last, long today, int streak) { return last == today - 1 ? streak + 1 : 1; }

    static void daily(ServerPlayer p) {
        if (eternia.creation.WhiteRoom.in(p)) return;
        CompoundTag d = claims(p);
        long today = LocalDate.now().toEpochDay(), last = d.getLongOr("eternia_daily_day", -1L);
        if (last == today) return;
        int s = streak(last, today, d.getIntOr("eternia_daily_streak", 0));
        d.putLong("eternia_daily_day", today);
        d.putInt("eternia_daily_streak", s);
        Tier t = dailyTier(s);
        give(p, satchel(t));
        p.sendSystemMessage(Component.literal("Daily reward, day " + s + " of your streak: a " + t.title() + " Satchel!").withStyle(t.color, ChatFormatting.BOLD)
            .append(Component.literal(s % 7 == 0 ? "" : "  Come back tomorrow for day " + (s + 1) + (dailyTier(s + 1) != t ? " (" + dailyTier(s + 1).title() + ")" : "") + ".").withStyle(ChatFormatting.GRAY)));
    }

    public static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.spawnAtLocation((ServerLevel) p.level(), s); }

    static void broke(BreakBlockEvent e) {
        if (e.getState().is(FATE_CACHE.get()) && e.getPlayer() instanceof ServerPlayer p && e.getLevel() instanceof ServerLevel l)
            FateCache.open(l, e.getPos(), p);
    }

    // ---- Fate Caches in the wild ---------------------------------------------------------------------------------

    static final java.util.ArrayDeque<long[]> FRESH = new java.util.ArrayDeque<>();

    /** New overworld chunks queue a placement check; it runs a moment later on the server thread. */
    static void newChunk(net.neoforged.neoforge.event.level.ChunkEvent.Load e) {
        if (!e.isNewChunk() || !(e.getLevel() instanceof ServerLevel l) || l.dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        synchronized (FRESH) { FRESH.add(new long[]{e.getChunk().getPos().x(), e.getChunk().getPos().z()}); }
    }

    /**
     * About 1 in 36 new chunks gets a Fate Cache sitting on natural ground; about 1 in 5 gets one set into a cave
     * floor. The choice depends only on the world seed and the chunk, so it never changes.
     */
    static void placeWild(ServerLevel l) {
        // The neighbours are not asked: at the edge of new land they may not be made yet, and the server would wait for them.
        final int QUIET = net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE;
        for (int n = 0; n < 8; n++) {
            long[] c; synchronized (FRESH) { c = FRESH.poll(); }
            if (c == null) return;
            int cx = (int) c[0], cz = (int) c[1];
            if (!eternia.world.Loaded.chunk(l, cx, cz)) continue;
            java.util.Random r = new java.util.Random(l.getSeed() ^ cx * 341873128712L ^ cz * 132897987541L ^ 0xFA7EL);
            if (r.nextInt(36) == 0) {
                int x = (cx << 4) + r.nextInt(16), z = (cz << 4) + r.nextInt(16);
                int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos at = new BlockPos(x, y, z);
                var below = l.getBlockState(at.below());
                if ((l.getBlockState(at).canBeReplaced() && l.getBlockState(at).getFluidState().isEmpty())
                    && (below.is(net.minecraft.tags.BlockTags.DIRT) || below.is(net.minecraft.tags.BlockTags.SAND) || below.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)))
                    l.setBlock(at, FATE_CACHE.get().defaultBlockState(), QUIET);
            }
            if (r.nextInt(5) == 0) {
                int x = (cx << 4) + r.nextInt(16), z = (cz << 4) + r.nextInt(16);
                for (int y = 30 - r.nextInt(70); y > l.getMinY() + 8; y--) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (l.getBlockState(at).isAir() && l.getBlockState(at.below()).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)) {
                        l.setBlock(at.below(), FATE_CACHE.get().defaultBlockState(), QUIET);
                        break;
                    }
                }
            }
        }
    }

    // ---- CI --------------------------------------------------------------------------------------------------

    public static String test(ServerPlayer p) {
        StringBuilder out = new StringBuilder("rewards:");
        StringBuilder per = new StringBuilder();
        for (Tier t : Tier.values()) { int n = SatchelItem.open(p, t, false, false); per.append(t.title()).append(' ').append(n < 0 ? "upgraded" : n + " stacks").append(", "); }
        out.append(' ').append(per).append("Starter ").append(SatchelItem.open(p, Tier.UNCOMMON, true, false)).append(" stacks");
        int[] hits = new int[6];
        java.util.Random r = new java.util.Random(3);
        for (int i = 0; i < 100_000; i++) { ItemStack s = roll(r.nextFloat(), 0); if (!s.isEmpty()) hits[s.getItem() == FATE_CACHE_ITEM.get() ? 5 : ((SatchelItem) s.getItem()).tier.ordinal()]++; }
        out.append(String.format("; per 1000 monster kills: %.0f common, %.0f uncommon, %.1f rare, %.1f epic satchels, %.0f fate caches",
            hits[0] / 100.0, hits[1] / 100.0, hits[2] / 100.0, hits[3] / 100.0, hits[5] / 100.0));
        StringBuilder week = new StringBuilder();
        for (int s = 1; s <= 8; s++) week.append(dailyTier(s).title().charAt(0));
        out.append("; daily streak days 1-8 ").append(week).append(", a missed day resets to ").append(streak(10, 13, 5));
        out.append("; fate cache outcomes: ").append(FateCache.testAll((ServerLevel) p.level(), p));
        out.append("; reward relics ").append(RELICS.size());
        return out.toString();
    }

    /** Launch test: neither the daily satchel nor the starter satchel can be claimed again by dying. CI requires "daily OK". */
    public static String dailyTest(ServerLevel l) {
        var id = new com.mojang.authlib.GameProfile(java.util.UUID.fromString("e7e12a1a-0000-4000-8000-00000000da11"), "DailyTester");
        ServerPlayer p = new net.neoforged.neoforge.common.util.FakePlayer(l, id);
        starter(p);
        daily(p);
        int first = count(p);
        daily(p);
        int again = count(p) - first;
        ServerPlayer reborn = new net.neoforged.neoforge.common.util.FakePlayer(l, id);
        reborn.restoreFrom(p, false); // what the server does when a dead player respawns
        int carried = count(reborn);
        starter(reborn);
        daily(reborn);
        int extra = count(reborn) - carried;
        int streak = claims(reborn).getIntOr("eternia_daily_streak", 0);
        // A player saved by an older build, who claimed yesterday on day 3 of a streak.
        ServerPlayer old = new net.neoforged.neoforge.common.util.FakePlayer(l, id);
        old.getPersistentData().putBoolean("eternia_starter_given", true);
        old.getPersistentData().putLong("eternia_daily_day", LocalDate.now().toEpochDay() - 1);
        old.getPersistentData().putInt("eternia_daily_streak", 3);
        starter(old);
        daily(old);
        int moved = count(old), day = claims(old).getIntOr("eternia_daily_streak", 0);
        return (first == 2 && again == 0 && extra == 0 && streak == 1 && moved == 1 && day == 4 ? "daily OK: " : "daily FAILED: ") + first + " satchels on the first day, " + again + " more on asking again, " + extra + " more after dying (streak " + streak + "); an older save goes from day 3 to day " + day + " with " + moved + " satchel";
    }

    static int count(ServerPlayer p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) n += p.getInventory().getItem(i).getCount();
        return n;
    }
}
