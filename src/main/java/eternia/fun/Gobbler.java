package eternia.fun;

import eternia.rewards.Rewards;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Gobbler, a goblin-headed prize machine ("players love gambling and gachas"). One Lucky Token, one prize, never
 * nothing. The odds are on its screen; the first pull is Rare or better, and an Epic or better comes at the latest on
 * the 20th pull after the last one. Tokens are only ever found by playing. The server picks the prize before the reel moves.
 */
final class Gobbler extends Block {
    static final String[] TIERS = {"common", "uncommon", "rare", "epic", "legendary"};
    /** Out of 1000. */
    static final int[] ODDS = {550, 270, 135, 40, 5};
    static final int PITY = 20, STRIP = 36, STOP = 31, SPIN = 80;
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 16, 15);

    /** Server to client: the machine as it stands, and when {@code strip} is not empty, a spin that stops at {@link #STOP}. */
    record Sync(int tokens, int left, boolean first, List<String> kins, List<ItemStack> strip, List<Integer> tiers) implements CustomPacketPayload {
        static final Type<Sync> TYPE = new Type<>(Fun.id("gobbler"));
        @Override public Type<Sync> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.of((b, s) -> {
            b.writeVarInt(s.tokens); b.writeVarInt(s.left); b.writeBoolean(s.first); b.writeUtf(String.join(",", s.kins));
            b.writeVarInt(s.strip.size());
            for (int i = 0; i < s.strip.size(); i++) { ItemStack.OPTIONAL_STREAM_CODEC.encode(b, s.strip.get(i)); b.writeVarInt(s.tiers.get(i)); }
        }, b -> {
            int tokens = b.readVarInt(), left = b.readVarInt(); boolean first = b.readBoolean();
            var kins = List.of(b.readUtf().split(",")); int n = b.readVarInt();
            var strip = new ArrayList<ItemStack>(); var tiers = new ArrayList<Integer>();
            for (int i = 0; i < n; i++) { strip.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(b)); tiers.add(b.readVarInt()); }
            return new Sync(tokens, left, first, kins, strip, tiers);
        });
    }
    /** Client to server: another token goes in. */
    record Pull() implements CustomPacketPayload {
        static final Type<Pull> TYPE = new Type<>(Fun.id("gobbler_pull"));
        static final StreamCodec<RegistryFriendlyByteBuf, Pull> CODEC = StreamCodec.unit(new Pull());
        @Override public Type<Pull> type() { return TYPE; }
    }

    Gobbler(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection().getOpposite()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) { return SHAPE; }
    @Override protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            AT.put(p.getUUID(), pos.immutable());
            Coach.did(p, "gobbler");
            Fun.sound((ServerLevel) level, net.minecraft.world.phys.Vec3.atCenterOf(pos), SoundEvents.PLAYER_BURP, .8f, 1.5f);
            sync(p, List.of(), List.of());
        }
        return InteractionResult.SUCCESS;
    }

    // ---- pulling ----------------------------------------------------------------------------------------------------

    private record Prize(ServerPlayer p, ItemStack item, int tier, long at) {}
    private static final Map<UUID, BlockPos> AT = new ConcurrentHashMap<>();
    /** Decided and paid for, still spinning on the player's screen. */
    private static final Map<UUID, Prize> SPINNING = new ConcurrentHashMap<>();

    static Set<String> kins(ServerPlayer p) { var s = new LinkedHashSet<>(Arrays.asList(Fun.data(p).getStringOr("minikins", "").split(","))); s.remove(""); return s; }
    private static int dry(ServerPlayer p) { return Fun.data(p).getIntOr("dry", 0); }
    private static boolean first(ServerPlayer p) { return !Fun.data(p).getBooleanOr("pulled", false); }

    private static void sync(ServerPlayer p, List<ItemStack> strip, List<Integer> tiers) {
        if (p.connection != null) PacketDistributor.sendToPlayer(p, new Sync(p.getInventory().countItem(Fun.TOKEN.get()), PITY - dry(p), first(p), List.copyOf(kins(p)), strip, tiers));
    }

    static int roll(int r) { int t = 0; while (r >= ODDS[t]) r -= ODDS[t++]; return t; }
    /** The tier of the next pull, given a roll of 0 to 999, the pulls since the last Epic and whether it is the first ever. */
    static int tier(int r, int dry, boolean first) { return Math.max(roll(r), dry + 1 >= PITY ? 3 : first ? 2 : 0); }

    static void pull(ServerPlayer p) {
        BlockPos at = AT.get(p.getUUID());
        if (at == null || !Fun.playing(p) || !p.level().getBlockState(at).is(Fun.GOBBLER.get()) || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(at)) > 64) return;
        if (SPINNING.containsKey(p.getUUID())) return;
        if (!pay(p)) { sync(p, List.of(), List.of()); return; }
        spin(p);
    }

    private static boolean pay(ServerPlayer p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(Fun.TOKEN.get())) { inv.removeItem(i, 1); return true; }
        return false;
    }

    static ItemStack prize(ServerPlayer p, int tier) {
        var loot = Fun.loot((ServerLevel) p.level(), p, "gobbler/" + TIERS[tier]);
        return loot.isEmpty() ? new ItemStack(net.minecraft.world.item.Items.COOKIE, 8) : loot.getFirst();
    }

    static void spin(ServerPlayer p) {
        var l = (ServerLevel) p.level();
        var d = Fun.data(p);
        int tier = tier(p.getRandom().nextInt(1000), dry(p), first(p));
        d.putInt("dry", tier >= 3 ? 0 : dry(p) + 1);
        d.putBoolean("pulled", true);
        // The rest of the reel is rolled with the real odds, so it never pretends that a big win was close.
        var strip = new ArrayList<ItemStack>(); var tiers = new ArrayList<Integer>();
        for (int i = 0; i < STRIP; i++) { int t = i == STOP ? tier : roll(p.getRandom().nextInt(1000)); tiers.add(t); strip.add(prize(p, t)); }
        SPINNING.put(p.getUUID(), new Prize(p, strip.get(STOP).copy(), tier, l.getGameTime() + SPIN));
        Fun.sound(l, p.position(), SoundEvents.GENERIC_EAT.value(), 1f, .7f);
        sync(p, strip, tiers);
    }

    static void tick(MinecraftServer server) {
        if (SPINNING.isEmpty()) return;
        long now = server.overworld().getGameTime();
        for (var s : List.copyOf(SPINNING.values())) if (s.at <= now) deliver(s.p);
    }

    /** Hands over a prize whose reel has stopped, or whose player is leaving. */
    static void deliver(ServerPlayer p) {
        var s = SPINNING.remove(p.getUUID());
        if (s == null) return;
        // A death while the reel ran: the prize goes to the body the player has now.
        var now = p.level().getServer().getPlayerList().getPlayer(p.getUUID());
        if (now != null) p = now;
        var l = (ServerLevel) p.level();
        String kin = BuiltInRegistries.ITEM.getKey(s.item.getItem()).getPath();
        String name = s.item.getHoverName().getString();
        Fun.give(p, s.item);
        if (s.tier >= 2) Fun.confetti(l, p.position().add(0, 1.5, 0), 30 * s.tier);
        Fun.sound(l, p.position(), s.tier >= 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, s.tier >= 3 ? 1f : .5f, 1.2f);
        if (s.tier >= 4) l.getServer().getPlayerList().broadcastSystemMessage(Component.literal("★ The Gobbler gave " + p.getScoreboardName() + " a legendary prize: " + name + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        if (kin.startsWith("minikin_")) collect(p, kin.substring(8));
        sync(p, List.of(), List.of());
    }

    static void collect(ServerPlayer p, String kin) {
        if (!Fun.MINIKINS.containsKey(kin)) return;
        var have=kins(p);
        boolean original=have.containsAll(Fun.ORIGINAL_KINS), woodland=have.containsAll(Fun.WOODLAND_KINS);
        if (!have.add(kin)) return;
        Fun.data(p).putString("minikins",String.join(",",have));
        long count=have.stream().filter(Fun.MINIKINS::containsKey).count();
        p.sendSystemMessage(Emphasis.CHAT.of("{+New Minikin!} You have **"+count+" of "+Fun.MINIKINS.size()+"**."));
        // Existing complete original sets are already paid. Adding an expansion figure never pays that reward again.
        if (!original && have.containsAll(Fun.ORIGINAL_KINS)) {
            Fun.give(p,Rewards.satchel(Rewards.Tier.MYTHIC));
            Fun.cheer(p,"ORIGINAL SET!","All 12 original Minikins! {+A Mythic Satchel is yours!}",0xb684de);
            p.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("★ "+p.getScoreboardName()+" collected all 12 original Minikins!").withStyle(ChatFormatting.LIGHT_PURPLE,ChatFormatting.BOLD),false);
        }
        if (!woodland && have.containsAll(Fun.WOODLAND_KINS)) {
            Fun.give(p,Rewards.satchel(Rewards.Tier.EPIC));
            Fun.cheer(p,"WOODLAND SET!","All 5 woodland Minikins! {+An Epic Satchel is yours!}",0x8fcf84);
        }
    }
}
