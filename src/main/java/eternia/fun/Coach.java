package eternia.fun;

import eternia.artisans.PlayerPoints;
import eternia.combat.Swordplay;
import eternia.guide.Guide;
import eternia.rewards.Rewards;
import eternia.rewards.SatchelItem;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Says which button to press at the moment it helps ("most people have no idea you can parry with swords"). One short
 * line with the player's own key. A tip goes away for good once the player has done it, or after three tries.
 *
 * <p>To teach something new, add a {@link Tip}, and call {@link #did} where the game sees the player do it.
 */
public final class Coach {
    private Coach() {}

    /** Server to client: the key to draw, what it does, and for how long. {@code done}: the player just did it. */
    public record Hint(String key, String text, int ticks, boolean done) implements CustomPacketPayload {
        public static final Type<Hint> TYPE = new Type<>(Fun.id("hint"));
        static final StreamCodec<RegistryFriendlyByteBuf, Hint> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Hint::key, ByteBufCodecs.STRING_UTF8, Hint::text, ByteBufCodecs.VAR_INT, Hint::ticks, ByteBufCodecs.BOOL, Hint::done, Hint::new);
        @Override public Type<Hint> type() { return TYPE; }
    }

    /** {@code guide}: the beginner guide's step that proves the player knows it already, or "". */
    record Tip(String id, String key, String text, String guide, Predicate<ServerPlayer> now) {}

    static final int TIMES = 3, SHOW = 120, QUIET = 300, AGAIN = 1200;

    /** In order of urgency: the first that fits is shown. */
    static final java.util.List<Tip> TIPS = java.util.List.of(
        new Tip("wall", "key.eternia.sword_stab", "**HOLD** to slide down the wall!", "", p -> sword(p) && !p.onGround() && p.fallDistance > 3 && Swordplay.wall(p) != null),
        new Tip("ground", "key.eternia.sword_stab", "**HOLD** to dig in. You won't get {-thrown}!", "", p -> sword(p) && p.tickCount - state(p).thrown < 20),
        new Tip("eat", "key.use", "**HOLD FOOD** and **HOLD** this to heal!", "eat", p -> p.getHealth() < p.getMaxHealth() * .4f && p.canEat(false) && has(p, s -> s.has(DataComponents.FOOD))),
        new Tip("guard", "key.use", "**HOLD** to {+BLOCK}!", "", p -> blocker(p) && threat(p, true)),
        new Tip("parry", "key.use", "Press **JUST BEFORE** the hit to {+PARRY}!", "", p -> blocker(p) && done(p, "guard") && threat(p, false)),
        new Tip("power", "key.eternia.ability_1", "Use your {+SUPER POWER}!", "power", p -> threat(p, true)),
        new Tip("cache", "key.attack", "**BREAK IT!** Treasure... or {-trouble}?", "", Coach::seesCache),
        new Tip("satchel", "key.use", "**HOLD THE SATCHEL** and press this. {+Free loot!}", "", p -> has(p, s -> s.getItem() instanceof SatchelItem)),
        new Tip("scroll", "key.use", "**HOLD THE SCROLL** and press this. {+New skill!}", "scroll", p -> has(p, s -> id(s).equals("eternia:skill_book"))),
        new Tip("gobbler", "key.use", "**PUT DOWN** the Gobbler and {+feed it}!", "", p -> has(p, s -> s.is(Fun.GOBBLER_ITEM.get()))),
        new Tip("rank", "key.eternia.character", "**You can get STRONGER!** Click {+Character}.", "rank", p -> PlayerPoints.freeRanks(p) > 0),
        new Tip("dungeon", "key.use", "**HOLD THE KEY** and hold this. {+Open a dungeon!}", "enter", p -> has(p, s -> id(s).equals("eternia_dungeons:dungeon_key_common")) && p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).has(DataComponents.EQUIPPABLE)));

    /** Not saved: when tips were last shown, and when the player was last thrown. */
    static final class State { int quietUntil, thrown = -1000; final Map<String, Integer> last = new java.util.HashMap<>(); }
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();
    static State state(ServerPlayer p) { return STATES.computeIfAbsent(p, k -> new State()); }

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 5 == 0 && p.tickCount > 100) look(p); });
        NeoForge.EVENT_BUS.addListener((LivingKnockBackEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && e.getStrength() > .3f && !p.isBlocking()) state(p).thrown = p.tickCount; });
        NeoForge.EVENT_BUS.addListener((LivingShieldBlockEvent e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || !e.getBlocked() || e.getBlockedDamage() <= 0) return;
            // Blocked in the first moments after raising it: that is the parry.
            if (done(p, "guard") && p.getTicksUsingItem() <= 11) did(p, "parry");
            did(p, "guard");
        });
        NeoForge.EVENT_BUS.addListener((BreakBlockEvent e) -> { if (e.getPlayer() instanceof ServerPlayer p && e.getState().is(Rewards.FATE_CACHE.get())) did(p, "cache"); });
    }

    private static void look(ServerPlayer p) {
        var stance = Swordplay.stance(p);
        if (stance == Swordplay.Stance.GROUND) did(p, "ground"); else if (stance == Swordplay.Stance.WALL) did(p, "wall");
        var s = state(p);
        if (p.tickCount < s.quietUntil || Fun.data(p).getBooleanOr("quiet", false) || !Fun.playing(p) || p.isCreative()) return;
        var next = pick(p);
        if (next == null) return;
        s.quietUntil = p.tickCount + QUIET;
        s.last.put(next.id, p.tickCount);
        var tips = tips(p);
        tips.putInt(next.id, tips.getIntOr(next.id, 0) + 1);
        PacketDistributor.sendToPlayer(p, new Hint(next.key, next.text, SHOW, false));
    }

    /** The tip that fits this moment, or null. */
    static Tip pick(ServerPlayer p) {
        var s = state(p);
        for (var t : TIPS) {
            if (tips(p).getIntOr(t.id, 0) >= TIMES || p.tickCount - s.last.getOrDefault(t.id, -AGAIN) < AGAIN || !t.now.test(p)) continue;
            if (t.guide.isEmpty() || !Guide.done(p).contains(t.guide)) return t;
        }
        return null;
    }

    private static net.minecraft.nbt.CompoundTag tips(ServerPlayer p) {
        var d = Fun.data(p);
        var t = d.getCompoundOrEmpty("tips");
        d.put("tips", t);
        return t;
    }
    static void forget(ServerPlayer p) { Fun.data(p).remove("tips"); STATES.remove(p); }
    static boolean done(ServerPlayer p, String id) { return tips(p).getIntOr(id, 0) > TIMES; }

    /** The player did it, so the tip is never needed again. Praised once, if it had been taught. */
    public static void did(ServerPlayer p, String id) {
        var tips = tips(p);
        int shown = tips.getIntOr(id, 0);
        if (shown > TIMES) return;
        tips.putInt(id, 100);
        if (shown > 0 && p.connection != null) PacketDistributor.sendToPlayer(p, new Hint("", "{+NICE!}", 30, true));
    }

    // ---- what is going on -------------------------------------------------------------------------------------------

    private static boolean sword(ServerPlayer p) { return p.getMainHandItem().is(ItemTags.SWORDS); }
    private static boolean blocker(ServerPlayer p) {
        var off = p.getOffhandItem();
        return off.has(DataComponents.BLOCKS_ATTACKS) && !off.is(ItemTags.SWORDS) || p.getMainHandItem().has(DataComponents.BLOCKS_ATTACKS) && (off.isEmpty() || off.is(ItemTags.SWORDS));
    }
    /** A monster is after the player: at arm's length, or (if {@code far}) shooting from further off. */
    private static boolean threat(ServerPlayer p, boolean far) {
        return !p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(far ? 14 : 5), m -> m.getTarget() == p && (m instanceof RangedAttackMob || m.distanceTo(p) < 5) && m.hasLineOfSight(p)).isEmpty();
    }
    private static boolean seesCache(ServerPlayer p) {
        return p.pick(7, 1, false) instanceof BlockHitResult hit && p.level().getBlockState(hit.getBlockPos()).is(Rewards.FATE_CACHE.get());
    }
    private static String id(ItemStack s) { return BuiltInRegistries.ITEM.getKey(s.getItem()).toString(); }
    private static boolean has(ServerPlayer p, Predicate<ItemStack> what) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = p.getInventory().getItem(i); if (!s.isEmpty() && what.test(s)) return true; }
        return false;
    }
}
