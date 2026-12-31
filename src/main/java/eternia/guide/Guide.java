package eternia.guide;

import com.eternia.dungeons.DungeonClearLedger;
import com.eternia.dungeons.DungeonRarity;
import com.mojang.serialization.Codec;
import eternia.artisans.PlayerPoints;
import eternia.progress.Packages;
import eternia.progress.Progress;
import eternia.text.Emphasis;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Follows a player through the {@link Quest} steps. A step ticks itself off when the game sees it happen, in any order;
 * a player can also tick one by hand. Most steps are read from what the player has or is, so old characters start where
 * they are. The rest are told by {@link #mark} at the moment they happen.
 */
public final class Guide {
    private Guide() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /** Finished step ids and the monster count ("kills:4"), split by commas. Kept on death; only its owner is told. */
    private static final Supplier<AttachmentType<String>> DATA = ATTACHMENTS.register("guide",
        () -> AttachmentType.builder(() -> "").serialize(Codec.STRING.fieldOf("done")).copyOnDeath().sync((holder, to) -> holder == to, ByteBufCodecs.STRING_UTF8).build());

    /** Client to server: the player ticks off a step by hand. */
    public record Tick(String id) implements CustomPacketPayload {
        public static final Type<Tick> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "guide_tick"));
        @Override public Type<Tick> type() { return TYPE; }
        static final StreamCodec<io.netty.buffer.ByteBuf, Tick> CODEC = ByteBufCodecs.stringUtf8(32).map(Tick::new, Tick::id);
    }

    /** Steps the player's own state shows. Steps without an entry here are in {@link #MARKED}. */
    private static final Map<String, Predicate<ServerPlayer>> CHECKS = new LinkedHashMap<>();
    /** Steps some other system reports with {@link #mark}. */
    private static final Set<String> MARKED = Set.of("satchel", "eat", "hunt", "block", "job", "paid", "raven", "enchant", "forge", "big", "soul", "evolve", "dragon");
    static {
        CHECKS.put("born", p -> !eternia.creation.Creation.pending(p));
        CHECKS.put("armour", p -> worn(p, EquipmentSlot.HEAD) && worn(p, EquipmentSlot.CHEST));
        CHECKS.put("power", p -> (journal(p, "lessonMask") & 3) == 3 || journal(p, "packageMastery") > 0);
        // Characters from before the lessons have no first scroll; they have read plenty.
        CHECKS.put("scroll", p -> made(p) && (lesson(p).isEmpty() || PlayerPoints.skills(p).contains(lesson(p))));
        CHECKS.put("key", p -> made(p) && (lesson(p).isEmpty() || journal(p, "lessonMask") == 7));
        CHECKS.put("tools", p -> has(p, s -> s.is(ItemTags.PICKAXES)));
        CHECKS.put("sleep", p -> p.getStats().getValue(Stats.CUSTOM.get(Stats.SLEEP_IN_BED)) > 0);
        CHECKS.put("iron", p -> has(p, s -> s.is(net.minecraft.world.item.Items.IRON_INGOT)));
        // A background and a body each give one rank for free.
        CHECKS.put("rank", p -> ranks(journal(p, "body"), 8) > 2);
        CHECKS.put("ready", p -> worn(p, EquipmentSlot.HEAD) && worn(p, EquipmentSlot.CHEST) && worn(p, EquipmentSlot.LEGS) && worn(p, EquipmentSlot.FEET));
        CHECKS.put("enter", p -> p.level().dimension().identifier().getNamespace().equals("eternia_dungeons") || clears(p, 0) > 0);
        CHECKS.put("clear", p -> clears(p, 0) > 0);
        CHECKS.put("crystal", p -> has(p, s -> item(s, "eternia_artisans:uncut") || item(s, "eternia_artisans:gem")));
        CHECKS.put("dust", p -> has(p, s -> id(s).endsWith("_mana_crystal_dust")));
        CHECKS.put("ink", p -> has(p, s -> id(s).startsWith("eternia_artisans:") && id(s).endsWith("magic_ink")));
        CHECKS.put("spell", p -> PlayerPoints.skills(p).stream().anyMatch(s -> s.startsWith("spell_")));
        CHECKS.put("circuit", p -> journal(p, "circuits") != 0);
        CHECKS.put("science", p -> !PlayerPoints.journal(p).getStringOr("sciKnown", "").isEmpty());
        CHECKS.put("ten", p -> Packages.level(p) >= 10 || eternia.mythic.Mythic.rank(p) >= 2);
        CHECKS.put("mythril", p -> has(p, s -> item(s, "eternia:magisteel_ingot")));
        CHECKS.put("harder", p -> clears(p, 1) > 0);
        CHECKS.put("boss", p -> has(p, s -> item(s, "eternia:mobile_home")));
        CHECKS.put("camp", p -> eternia.settle.Settle.stage(p) >= 0);
        CHECKS.put("village", p -> eternia.settle.Settle.stage(p) >= 1);
        CHECKS.put("nether", p -> p.level().dimension() == net.minecraft.world.level.Level.NETHER);
        CHECKS.put("end", p -> p.level().dimension() == net.minecraft.world.level.Level.END);
        CHECKS.put("ascend", PlayerPoints::ascended);
        CHECKS.put("labyrinth", p -> clears(p, DungeonRarity.LEGENDARY.ordinal()) > 0);
    }

    private static boolean made(ServerPlayer p) { return !eternia.creation.Creation.pending(p); }
    private static int journal(ServerPlayer p, String key) { return PlayerPoints.journal(p).getIntOr(key, 0); }
    private static String lesson(ServerPlayer p) { return PlayerPoints.journal(p).getStringOr("firstLesson", ""); }
    private static int ranks(int mask, int stats) { int n = 0; for (int i = 0; i < stats; i++) n += mask >>> 4 * i & 15; return n; }
    private static boolean worn(ServerPlayer p, EquipmentSlot slot) { return !p.getItemBySlot(slot).isEmpty(); }
    private static String id(ItemStack s) { return BuiltInRegistries.ITEM.getKey(s.getItem()).toString(); }
    private static boolean item(ItemStack s, String id) { return !s.isEmpty() && id(s).equals(id); }
    private static boolean has(ServerPlayer p, Predicate<ItemStack> what) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = p.getInventory().getItem(i); if (!s.isEmpty() && what.test(s)) return true; }
        return false;
    }
    /** Dungeons cleared with a key of this rarity or better. */
    private static int clears(ServerPlayer p, int from) { return DungeonClearLedger.clears(p.level().getServer(), p.getUUID(), from); }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToServer(Tick.TYPE, Tick.CODEC,
            (m, c) -> { if (c.player() instanceof ServerPlayer p && Quest.of(m.id()) != null) mark(p, m.id()); }));
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 0) look(p); });
        NeoForge.EVENT_BUS.addListener((LivingEntityUseItemEvent.Finish e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getItem().has(DataComponents.FOOD)) mark(p, "eat"); });
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() instanceof Enemy) slain(p, e.getEntity()); });
    }

    static void slain(ServerPlayer p, net.minecraft.world.entity.LivingEntity foe) {
        if (foe.getMaxHealth() >= Quest.BIG) mark(p, "big");
        if (foe instanceof eternia.dragonkind.InfernoDragon) mark(p, "dragon");
        if (done(p).contains("hunt")) return;
        int n = kills(p) + 1;
        if (n >= Quest.KILLS) { mark(p, "hunt"); return; }
        var kept = new LinkedHashSet<>(done(p));
        kept.removeIf(s -> s.startsWith("kills:"));
        kept.add("kills:" + n);
        p.setData(DATA, String.join(",", kept));
    }

    /** Finished steps of a player. Works on both sides; a client only knows its own. */
    public static Set<String> done(Player p) { return new LinkedHashSet<>(Arrays.asList(p.getData(DATA).split(","))); }
    public static int kills(Player p) { for (String s : done(p)) if (s.startsWith("kills:")) return Integer.parseInt(s.substring(6)); return 0; }
    /** For the launch test: how many ways a step is watched, how many steps are, and a fresh start. */
    static int watched(String id) { return (CHECKS.containsKey(id) ? 1 : 0) + (MARKED.contains(id) ? 1 : 0); }
    static int watched() { return CHECKS.size() + MARKED.size(); }
    public static void forget(ServerPlayer p) { p.removeData(DATA); }
    /** The first step not done yet, or null at the end of the guide. */
    public static Quest next(Set<String> done) { return Quest.ALL.stream().filter(q -> !done.contains(q.id())).findFirst().orElse(null); }

    /** Ticks off every step the player's state shows. */
    static void look(ServerPlayer p) {
        if (p.isSpectator() || !p.isAlive()) return;
        var done = done(p);
        finish(p, CHECKS.entrySet().stream().filter(c -> !done.contains(c.getKey()) && c.getValue().test(p)).map(Map.Entry::getKey).toList());
    }

    /** Some system saw this step happen. */
    public static void mark(ServerPlayer p, String id) { if (!done(p).contains(id)) finish(p, List.of(id)); }

    private static void finish(ServerPlayer p, List<String> steps) {
        if (steps.isEmpty()) return;
        var done = done(p);
        done.remove("");
        done.addAll(steps);
        if (done.contains("hunt")) done.removeIf(s -> s.startsWith("kills:"));
        p.setData(DATA, String.join(",", done));
        // One message, however many steps an old character finishes at once.
        var last = Quest.of(steps.getLast());
        var next = next(done);
        p.sendSystemMessage(Emphasis.CHAT.of((steps.size() == 1 ? "{+Done: " + last.title() + "!} " : "{+" + steps.size() + " guide steps done!} ")
            + (next == null ? "**You finished the whole guide!**" : "Next: **" + next.title() + "**. Press "))
            .append(next == null ? Component.empty() : Component.keybind("key.eternia.character").withStyle(net.minecraft.ChatFormatting.BOLD))
            .append(next == null ? "" : " and click Guide."));
        p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, .5f, 1.4f);
    }
}
