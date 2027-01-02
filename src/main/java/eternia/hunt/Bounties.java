package eternia.hunt;

import eternia.text.Voice;
import eternia.rewards.Rewards;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Guild quests (eternia/registry/bounties.json), read on a bounty board or from the {@link Ravens raven}. Every player has
 * one daily quest per slot, drawn from the world seed, the player and the Minecraft day. Unaccepted and paid quests
 * change each day; an accepted one stays until it is paid or given up. The last slot tells the Guild's tales, letter by
 * letter, as the player's Guild rank allows, and one is a price on a boss near the player's level ({@link eternia.boss.Spoils#wanted}). Deeds count once a quest is accepted (kills never from spawners, like satchel
 * drops); deliveries are handed over with the proof. Each quest pays a satchel, ordinary minted coins and Guild points.
 * PROVISIONAL BALANCE: quests, counts, ranks and rewards are first playtest values.
 */
public final class Bounties {
    private Bounties() {}

    static final String[] SLOTS = {"common", "uncommon", "rare", "epic", "story", "boss"};
    static final int STORY = 4, BOSS = 5;
    /** LOCKED is only ever shown, for a tale that needs a higher rank or has no next letter. */
    static final int OFFERED = 0, ACTIVE = 1, PAID = 2, SENT = 3, LOCKED = 4;
    static final int DAY = 24000;
    static final String[] RANKS = {"F", "E", "D", "C", "B", "A", "S"};
    /** Guild points each rank needs. */
    static final int[] NEEDS = {0, 4, 12, 30, 60, 110, 180};
    /** Guild points for a quest, by reward tier. */
    private static final int[] POINTS = {1, 2, 4, 8, 12, 12};

    record Goal(String id, String slot, String kind, String name, List<Identifier> targets, String item, int count, Rewards.Tier reward, String letter, String words, String tale, int rank) {
        boolean hunt() { return kind.equals("hunt"); }
        boolean deliver() { return kind.equals("deliver"); }
        boolean boss() { return kind.equals("boss"); }
        /** A boss is a hard day's work: it pays twice what another quest of its tier does. */
        int worth() { return boss() ? 2 : 1; }
        int points() { return POINTS[reward.ordinal()] * worth(); }
        boolean wants(ItemStack s) {
            if (item.equals("boss:material")) return deliver() && eternia.boss.Spoils.material(s);
            if (item.equals("boss:trophy")) return deliver() && eternia.boss.Spoils.trophy(s);
            return deliver() && (item.startsWith("#") ? s.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.parse(item.substring(1))))
                : BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(item));
        }
        /** What to do, in words: "Slay 2: Cliff_Sail, Scree_Hunter" or "Deliver 3 Barkmaul Hide". */
        String task() {
            if (!words.isEmpty()) return words;
            if (hunt()) return "Slay " + count + ": " + String.join(", ", targets.stream().map(t -> BuiltInRegistries.ENTITY_TYPE.getValue(t).getDescription().getString()).toList());
            String what = switch (item) { case "boss:material" -> "materials from any boss"; case "boss:trophy" -> "trophy of a boss"; case "#eternia:motes" -> "elemental motes of any kind"; case "#eternia:apex_parts" -> "trophies (from any boss, or a Pyre Antler, Delta Maw, Storm Lattice, Dune Crown or Sky Mantle)";
                default -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item))).getHoverName().getString(); };
            return "Deliver " + count + " " + what;
        }
        /** For "explore": whether the player stands in the place. A biome tag, "dim:id", "above:y" or "below:y". */
        boolean here(ServerPlayer p) {
            var l = p.level();
            if (item.startsWith("#")) return l.getBiome(p.blockPosition()).is(biome());
            String rest = item.substring(item.indexOf(':') + 1);
            if (item.startsWith("dim:")) return l.dimension().identifier().toString().equals(rest);
            if (l.dimension() != net.minecraft.world.level.Level.OVERWORLD) return false;
            return item.startsWith("above:") ? p.getY() > Integer.parseInt(rest) : p.getY() < Integer.parseInt(rest);
        }
        net.minecraft.tags.TagKey<net.minecraft.world.level.biome.Biome> biome() { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BIOME, Identifier.parse(item.substring(1))); }
        net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> blocks() { return net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, Identifier.parse(item.substring(1))); }
    }

    static final Map<String, Goal> ALL = load();
    /** The tales' letters in the order they are told. */
    static final List<Goal> TALES = ALL.values().stream().filter(g -> g.slot().equals("story")).toList();

    private static Map<String, Goal> load() {
        var out = new LinkedHashMap<String, Goal>();
        for (var el : Parts.registry("bounties.json").getAsJsonArray("bounties")) {
            var o = el.getAsJsonObject();
            var targets = new ArrayList<Identifier>();
            if (o.has("targets")) for (var t : o.getAsJsonArray("targets")) targets.add(Identifier.parse(t.getAsString()));
            String id = o.get("id").getAsString();
            out.put(id, new Goal(id, o.get("slot").getAsString(), o.get("kind").getAsString(), o.get("name").getAsString(), List.copyOf(targets),
                text(o, "item"), o.get("count").getAsInt(), Rewards.Tier.valueOf(o.get("reward").getAsString().toUpperCase(Locale.ROOT)), text(o, "letter"), text(o, "task"),
                o.has("tale") ? o.get("tale").getAsString() + ", letter " + o.get("part").getAsInt() + " of " + o.get("parts").getAsInt() : "", o.has("rank") ? o.get("rank").getAsInt() : 0));
        }
        return out;
    }
    /** The price on a boss. Made from its {@link eternia.boss.BossSpec}, so every new boss has one. */
    private static Goal price(String id) {
        var b = eternia.boss.Spoils.spec(id); if (b == null) return null;
        return BOSSES.computeIfAbsent(id, k -> new Goal("boss:" + k, "boss", "boss", "Wanted: " + b.name, List.of(), "", 1, eternia.boss.Spoils.pays(b), WANTED[Math.floorMod(k.hashCode(), WANTED.length)].formatted(b.epithet),
            "Beat **" + b.name + "**, level **" + b.level() + "**. Lives in: **" + b.lives() + "**. Everyone who fights is paid.", "", 0));
    }
    private static final Map<String, Goal> BOSSES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final String[] WANTED = {"They call it “%s”. We call it a hole in the budget.", "“%s” was seen again. The witness is fine, apart from the screaming.", "The Guild pays double for “%s”. That should tell you something.",
        "Three hunters went after “%s”. Two came back. The third got lost, but still.", "Description of “%s”: big, angry, hard to miss. Please don't miss.", "“%s” ate our last poster. This one is laminated."};
    private static String text(com.google.gson.JsonObject o, String key) { return o.has(key) ? o.get(key).getAsString() : ""; }

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /** The player's quests: the day they were drawn, then goal, state and progress per slot; "tale" letters finished, "esteem" (Guild points) and the raven's part ({@link Ravens}). Kept on death. */
    static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("bounties",
        () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC.fieldOf("bounties")).copyOnDeath().build());

    public static void forget(ServerPlayer p) { p.removeData(DATA); Ravens.gone(p); }

    static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(BountySync.TYPE, BountySync.CODEC, (m, c) -> BountyScreen.receive(m));
            r.playToServer(BountyAction.TYPE, BountyAction.CODEC, Bounties::action);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Bounties::slain);   // last, so a prevented death never counts
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (ItemFishedEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) did(p, "fish", g -> true); });
        NeoForge.EVENT_BUS.addListener((TradeWithVillagerEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) did(p, "trade", g -> true); });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (BabyEntitySpawnEvent e) -> { if (e.getCausedByPlayer() instanceof ServerPlayer p) did(p, "breed", g -> true); });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (BreakBlockEvent e) -> { if (e.getPlayer() instanceof ServerPlayer p) mined(p, e.getState()); });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 0 && p.hasData(DATA) && Ravens.can(p)) did(p, "explore", g -> g.here(p)); });
    }

    static long today(ServerPlayer p) { return p.level().getServer().overworld().getGameTime() / DAY; }

    static Goal goal(CompoundTag d, int slot) { String id = d.getStringOr("goal" + slot, ""); return id.startsWith("boss:") ? price(id.substring(5)) : ALL.get(id); }
    /** The boss this player took a price for and has not beaten yet, or "". */
    public static String wanted(ServerPlayer p) {
        if (!p.hasData(DATA)) return ""; var d = p.getData(DATA); Goal g = goal(d, BOSS);
        return g != null && d.getIntOr("state" + BOSS, OFFERED) == ACTIVE && d.getIntOr("have" + BOSS, 0) < 1 ? g.id().substring(5) : "";
    }
    /** This player fought a boss that fell, whoever struck last. */
    public static void beat(ServerPlayer p, String boss) { did(p, "boss", g -> g.id().equals("boss:" + boss)); }

    /** The player's quests, with a new day's drawn first where they are due. */
    static CompoundTag board(ServerPlayer p) {
        CompoundTag d = p.getData(DATA);
        long day = today(p);
        boolean fresh = d.getLongOr("day", -1L) != day;
        for (int i = 0; i < SLOTS.length; i++) {
            if (i == STORY) continue;
            Goal old = goal(d, i);
            int state = d.getIntOr("state" + i, OFFERED);
            if (old != null && (!fresh || state == ACTIVE || state == SENT)) continue;
            put(d, i, draw(p, day, i, old), OFFERED, 0);
        }
        int told = d.getIntOr("tale", 0), state = d.getIntOr("state" + STORY, OFFERED);
        if (goal(d, STORY) == null || state != ACTIVE && state != SENT) {
            Goal next = told < TALES.size() && TALES.get(told).rank() <= rank(d) ? TALES.get(told) : null;
            if (next != null) put(d, STORY, next, OFFERED, 0);
            else { d.remove("goal" + STORY); d.putInt("state" + STORY, OFFERED); d.putInt("have" + STORY, 0); }
        }
        d.putLong("day", day);
        return d;
    }

    static int rank(CompoundTag d) { int e = d.getIntOr("esteem", 0), r = 0; while (r + 1 < NEEDS.length && e >= NEEDS[r + 1]) r++; return r; }
    /** For other systems: this player's Guild rank, 0 (F) to 6 (S), and its letter. */
    public static int rankOf(ServerPlayer p) { return rank(p.getData(DATA)); }
    public static int esteem(ServerPlayer p) { return p.getData(DATA).getIntOr("esteem", 0); }
    public static String rankName(int rank) { return RANKS[rank]; }
    /** Guild points for a good deed that was no quest. */
    public static void esteem(ServerPlayer p, int points) { esteem(p, board(p), points); }
    /** Coins grow 10% with every Guild rank, and House Measure adds its part. */
    static int coins(ServerPlayer p, CompoundTag d, Goal g) { return eternia.economy.Money.bountyValue(g.reward().ordinal()) * g.worth() * (100 + 10 * rank(d) + eternia.folk.Civic.craft(p, "")) / 100; }

    static void put(CompoundTag d, int slot, Goal g, int state, int have) { d.putString("goal" + slot, g.id()); d.putInt("state" + slot, state); d.putInt("have" + slot, have); }

    /** Picks a slot's goal for a day, never the same one twice in a row. */
    static Goal draw(ServerPlayer p, long day, int slot, Goal last) {
        if (slot == BOSS) {
            var all = eternia.boss.Spoils.wanted(p); if (all.size() > 1 && last != null) all.removeIf(b -> last.id().equals("boss:" + b.id));
            return price(all.get(new Random(p.getUUID().hashCode() * 341873128712L ^ day * 132897987541L ^ p.level().getServer().overworld().getSeed()).nextInt(all.size())).id);
        }
        var pool = ALL.values().stream().filter(g -> g.slot().equals(SLOTS[slot]) && g != last).toList();
        var r = new Random(((ServerPlayer) p).level().getServer().overworld().getSeed() ^ p.getUUID().hashCode() * 341873128712L ^ day * 132897987541L ^ slot * 42317861L);
        r.nextInt();
        return pool.get(r.nextInt(pool.size()));
    }

    static int have(ServerPlayer p, CompoundTag d, int slot, Goal g) {
        if (d.getIntOr("state" + slot, OFFERED) == PAID) return g.count();
        if (d.getIntOr("state" + slot, OFFERED) == SENT) return g.count();
        if (!g.deliver()) return Math.min(g.count(), d.getIntOr("have" + slot, 0));
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize() && n < g.count(); i++) { ItemStack s = p.getInventory().getItem(i); if (g.wants(s)) n += s.getCount(); }
        return Math.min(g.count(), n);
    }

    /** Shows the quest page. {@code pos} is the board, or null when the raven brings it. */
    static void open(ServerPlayer p, BlockPos pos) {
        CompoundTag d = board(p);
        if (pos != null && Ravens.owned(d) && !d.getBooleanOr("fresh", false) && !Ravens.carries(p)) {
            Rewards.give(p, new ItemStack(Ravens.WHISTLE.get()));
            Voice.GUILD.say("Lost your whistle?", "It happens. Here is **a new Raven Whistle**. The bird never liked the old one.").to(p);
        }
        var rows = new ArrayList<BountySync.Row>();
        for (int i = 0; i < SLOTS.length; i++) {
            Goal g = goal(d, i);
            if (g == null) {
                int told = d.getIntOr("tale", 0);
                boolean over = told >= TALES.size();
                String need = over ? "" : RANKS[TALES.get(told).rank()];
                rows.add(new BountySync.Row(over ? "No more tales yet" : "A new tale", over ? "You finished every tale!" : "Reach **Guild rank " + need + "** to read it.",
                    over ? "The Guild is writing down what you did. It needs more ink." : "This letter is sealed. The wax says: for rank " + need + " only.", "", 0, 0, 0, LOCKED, 0, 1));
                continue;
            }
            rows.add(new BountySync.Row(g.name(), g.task(), g.letter(), g.tale(), g.reward().ordinal(), coins(p, d, g), g.points(), d.getIntOr("state" + i, OFFERED), have(p, d, i, g), g.count()));
        }
        int left = (int) ((DAY - p.level().getServer().overworld().getGameTime() % DAY) / 20), rank = rank(d);
        PacketDistributor.sendToPlayer(p, new BountySync(pos == null ? BlockPos.ZERO : pos, pos == null, left, Ravens.owned(d), Ravens.secondsAway(p, d), Ravens.name(d),
            rank, d.getIntOr("esteem", 0), rank + 1 < NEEDS.length ? NEEDS[rank + 1] : 0, rows));
    }

    private static void action(BountyAction a, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) return;
        if (a.raven() ? !Ravens.owned(board(p)) || !Ravens.can(p)
            : !eternia.world.Loaded.at(p.level(), a.pos()) || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(a.pos())) > 100 || !p.level().getBlockState(a.pos()).is(Hunts.BOARD.get())) return;
        if (a.kind() == BountyAction.CLAIM && a.raven()) Ravens.send(p, board(p), a.slot());
        else act(p, a.slot(), a.kind());
        open(p, a.raven() ? null : a.pos());
    }

    /** Applies one action at a board. Returns whether anything changed. */
    static boolean act(ServerPlayer p, int slot, int kind) {
        if (slot < 0 || slot >= SLOTS.length) return false;
        CompoundTag d = board(p);
        Goal g = goal(d, slot);
        if (g == null) return false;
        int state = d.getIntOr("state" + slot, OFFERED);
        switch (kind) {
            case BountyAction.ACCEPT -> { if (state != OFFERED) return false; put(d, slot, g, ACTIVE, 0); eternia.guide.Guide.mark(p, "job"); if (g.boss()) { var b = eternia.boss.Spoils.spec(g.id().substring(5)); Voice.GUILD.say(g.name(), "Go to: **" + b.lives() + "**. Our scouts chase it your way, so {+it turns up sooner}. Bring friends: {+everyone who fights is paid}.").to(p); } }
            case BountyAction.ABANDON -> { if (state != ACTIVE) return false; put(d, slot, g, OFFERED, 0); }
            case BountyAction.CLAIM -> {
                if (!pack(p, d, slot)) return false;
                pay(p, d, slot);
                p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, 1.2f);
            }
            default -> { return false; }
        }
        return true;
    }

    /** Whether some quest that is not a delivery is finished and waits to be told. */
    static boolean finished(ServerPlayer p, CompoundTag d) {
        for (int i = 0; i < SLOTS.length; i++) { Goal g = goal(d, i); if (g != null && !g.deliver() && d.getIntOr("state" + i, OFFERED) == ACTIVE && have(p, d, i, g) >= g.count()) return true; }
        return false;
    }

    /** Hands in the proof of a finished quest (and a delivery's items). It must be paid next, now or by the raven. */
    static boolean pack(ServerPlayer p, CompoundTag d, int slot) {
        if (slot < 0 || slot >= SLOTS.length) return false;
        Goal g = goal(d, slot);
        if (g == null || d.getIntOr("state" + slot, OFFERED) != ACTIVE || have(p, d, slot, g) < g.count()) return false;
        if (g.deliver()) take(p, g::wants, g.count());
        put(d, slot, g, SENT, 0);
        return true;
    }

    /** The reward of a quest whose proof was handed in. */
    static void pay(ServerPlayer p, CompoundTag d, int slot) {
        Goal g = goal(d, slot);
        if (g == null || d.getIntOr("state" + slot, OFFERED) != SENT) return;
        put(d, slot, g, PAID, 0);
        eternia.guide.Guide.mark(p, "paid");
        Rewards.give(p, Rewards.satchel(g.reward()));
        int pay = coins(p, d, g), points = g.points();
        eternia.economy.Money.reward(p, pay);
        Voice.GUILD.say("Paid: " + g.name(), "Clean work. Enclosed: **" + eternia.economy.Money.format(pay) + "**, a **" + g.reward().title() + " Satchel** and {++" + points + (points == 1 ? " Guild point}." : " Guild points}.")).to(p);
        if (slot == STORY) d.putInt("tale", d.getIntOr("tale", 0) + 1);
        esteem(p, d, points);
        if (slot == STORY) {   // the next letter comes at once
            board(p);
            Goal next = goal(d, STORY);
            Voice.GUILD.say(next != null ? "The tale goes on" : "The end of the tale", next != null ? "Your next quest: **" + next.name() + "**." : "{+You finished it.} They will tell this one in the hall.").to(p);
        }
        Ravens.earn(p, d);
    }

    /** Adds Guild points. A new rank gives a satchel, better coins and a faster raven, and may open the next tale. */
    static void esteem(ServerPlayer p, CompoundTag d, int points) {
        int before = rank(d);
        d.putInt("esteem", d.getIntOr("esteem", 0) + points);
        int now = rank(d);
        for (int r = before + 1; r <= now; r++) Rewards.give(p, Rewards.satchel(Rewards.Tier.values()[Math.min(4, 1 + r / 2)]));
        if (now == before) return;
        eternia.fun.Fun.cheer(p, "GUILD RANK " + RANKS[now] + "!", "Quests pay {+" + now * 10 + "% more coins}" + (Ravens.owned(d) ? " and your raven is **faster**." : "."), 0x6fe08a);
        Voice.GUILD.say("You are rank " + RANKS[now] + "!", "Signed and sealed. Every quest now pays {++" + now * 10 + "% coins}" + (Ravens.owned(d) ? ", your raven is back in **" + Ravens.trip(d) / 20 + " seconds**," : "") + " and a **satchel** is enclosed.").to(p);
        board(p);
    }

    /** Playtest: new daily quests now, and every quest finished. */
    static void redraw(ServerPlayer p) {
        CompoundTag d = board(p);
        for (int i = 0; i < SLOTS.length; i++) if (i != STORY && d.getIntOr("state" + i, OFFERED) != SENT) { put(d, i, draw(p, p.getRandom().nextLong(), i, goal(d, i)), OFFERED, 0); }
    }
    static int finishAll(ServerPlayer p) {
        CompoundTag d = board(p);
        int n = 0;
        for (int i = 0; i < SLOTS.length; i++) {
            Goal g = goal(d, i);
            int state = d.getIntOr("state" + i, OFFERED);
            if (g == null || state == PAID || state == SENT) continue;
            put(d, i, g, ACTIVE, g.count());
            if (g.deliver()) for (var item : BuiltInRegistries.ITEM) { var s = new ItemStack(item, 1); if (g.wants(s)) { s.setCount(Math.min(g.count(), s.getMaxStackSize())); int left = g.count(); while (left > 0) { var part = s.copyWithCount(Math.min(left, s.getMaxStackSize())); left -= part.getCount(); Rewards.give(p, part); } break; } }
            n++;
        }
        return n;
    }

    private static void take(ServerPlayer p, Predicate<ItemStack> what, int n) {
        for (int i = 0; i < p.getInventory().getContainerSize() && n > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!what.test(s)) continue;
            int k = Math.min(n, s.getCount());
            s.shrink(k); n -= k;
        }
        p.getInventory().setChanged();
    }

    private static void slain(LivingDeathEvent e) { if (e.getSource().getEntity() instanceof ServerPlayer p) credit(p, e.getEntity()); }

    static void credit(ServerPlayer p, LivingEntity dead) {
        if (dead instanceof Mob m && (m.getSpawnType() == EntitySpawnReason.SPAWNER || m.getSpawnType() == EntitySpawnReason.TRIAL_SPAWNER)) return;
        if (!p.hasData(DATA)) return;
        Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
        did(p, "hunt", g -> g.targets().contains(type));
    }

    private static void mined(ServerPlayer p, net.minecraft.world.level.block.state.BlockState ore) {
        if (p.isCreative() || !p.hasData(DATA)) return;
        // Ore that comes out whole could be put down and mined again.
        var silk = p.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH);
        if (p.getMainHandItem().getEnchantmentLevel(silk) > 0) return;
        did(p, "mine", g -> ore.is(g.blocks()));
    }

    /** A dungeon was beaten with a key of this rarity (0 is Common). */
    public static void cleared(ServerPlayer p, int rarity) { did(p, "clear", g -> rarity >= com.eternia.dungeons.DungeonRarity.valueOf(g.item().toUpperCase(Locale.ROOT)).ordinal()); }

    /** Counts one deed for every accepted quest of this kind that it fits. */
    static void did(ServerPlayer p, String kind, Predicate<Goal> fits) {
        if (!p.hasData(DATA)) return;
        CompoundTag d = p.getData(DATA);
        for (int i = 0; i < SLOTS.length; i++) {
            Goal g = goal(d, i);
            int have = d.getIntOr("have" + i, 0);
            if (g == null || !g.kind().equals(kind) || d.getIntOr("state" + i, OFFERED) != ACTIVE || have >= g.count() || !fits.test(g)) continue;
            d.putInt("have" + i, ++have);
            boolean done = have >= g.count();
            String then = !done ? "" : !Ravens.owned(d) ? ". Return to a bounty board for your reward!" : Ravens.home(d) ? ". Your raven tells the Guild!" : ". Your raven tells the Guild when it is back!";
            p.sendOverlayMessage(Component.literal(g.name() + ": " + have + "/" + g.count() + then).withStyle(done ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
            if (done) p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .6f, .9f);
        }
    }
}
