package eternia.settle;

import eternia.text.Emphasis;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The Builder's Wand. It shows where a building will stand, and it builds by itself: hold a block in the other hand and
 * click two corners, and the space between them fills up, paid from the City Store.
 */
public final class Wand extends Item {
    /** How far away a building can be placed, the most blocks one fill sets, and its longest side. */
    static final double REACH = 40; static final int FILL = 512, LONG = 32;
    static final String KEY = "eterniaWand";
    Wand(Properties p) { super(p); }

    public static CompoundTag read(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty(KEY); }
    static void write(ItemStack s, CompoundTag t) { CustomData.update(DataComponents.CUSTOM_DATA, s, d -> d.put(KEY, t)); }
    /** Makes the wand hold a building, "copy", or nothing. */
    static void hold(ItemStack s, String plan, String title, String land, CompoundTag drawn) {
        var t = new CompoundTag();
        if (!plan.isEmpty()) { t.putString("plan", plan); t.putString("title", title); t.putString("land", land); if (drawn != null) t.put("drawn", drawn); }
        write(s, t);
    }
    /** The drawing a wand holds, on either side; null for none. */
    public static Plans.Plan plan(CompoundTag t) {
        String id = t.getStringOr("plan", "");
        return Plans.has(id) ? Plans.get(id, t.getStringOr("land", "meadow")) : t.contains("drawn") ? Copies.read(id, t.getCompoundOrEmpty("drawn")) : null;
    }
    static BlockHitResult aim(Player p) { return p.pick(REACH, 1, false) instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK ? h : null; }
    /** Where a building would stand that this player points at, and how it is turned: its front looks at them. */
    public static BlockPos spot(Player p) { var h = aim(p); return h == null ? null : Ground.under(p.level(), h.getBlockPos()); }
    public static int turn(Player p) { return Ground.turn(p.getDirection().getOpposite()); }

    static void say(Player p, String text) { p.sendOverlayMessage(Emphasis.CHAT.of(text)); }

    @Override public InteractionResult useOn(UseOnContext c) { return c.getPlayer() == null ? InteractionResult.PASS : act(c.getPlayer(), c.getItemInHand(), c.getHand()); }
    @Override public InteractionResult use(Level level, Player p, InteractionHand hand) { return act(p, p.getItemInHand(hand), hand); }

    private static InteractionResult act(Player who, ItemStack wand, InteractionHand hand) {
        if (!(who instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        var l = p.level(); var t = read(wand);
        var s = Settlements.mine(l, p.getUUID(), p.blockPosition());
        if (s == null || l.dimension() != Level.OVERWORLD) { say(p, "{-You have no settlement yet.} Craft a **City Banner** and plant it."); return InteractionResult.CONSUME; }
        if (p.isShiftKeyDown()) { if (t.isEmpty()) Desk.open(p, s, "build"); else { hold(wand, "", "", "", null); say(p, "The wand is empty. **Sneak + right-click** again for the list of buildings."); } return InteractionResult.CONSUME; }
        String id = t.getStringOr("plan", "");
        if (id.isEmpty() || id.equals("copy")) { corner(p, s, wand, t, id.equals("copy")); return InteractionResult.CONSUME; }
        var at = spot(p);
        if (at == null) { say(p, "Point at the **ground**."); return InteractionResult.CONSUME; }
        String no = Desk.place(p, s, id, at, turn(p));
        if (no != null) { say(p, no); l.playSound(null, p.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, .6f, 1); return InteractionResult.CONSUME; }
        hold(wand, "", "", "", null);
        say(p, "{+Planned.} Your builders start as soon as the store has what they need.");
        l.playSound(null, at, SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 1, 1);
        return InteractionResult.CONSUME;
    }

    /** The first corner is kept in the wand; the second one does the work. */
    private static void corner(ServerPlayer p, Settlement s, ItemStack wand, CompoundTag t, boolean copy) {
        var other = p.getOffhandItem(); var h = aim(p);
        if (!copy && !(other.getItem() instanceof BlockItem)) { Desk.open(p, s, "build"); return; }
        if (h == null) { say(p, "Point at a **block**."); return; }
        var at = copy ? h.getBlockPos() : p.level().getBlockState(h.getBlockPos()).canBeReplaced() ? h.getBlockPos() : h.getBlockPos().relative(h.getDirection());
        if (!s.near(at, 0)) { say(p, "{-Outside your land.}"); return; }
        if (!t.contains("a")) { t.putLong("a", at.asLong()); write(wand, t); say(p, copy ? "First corner set. Now the **opposite corner**, up at the roof." : "First corner set. Now click the **opposite corner**."); return; }
        var a = BlockPos.of(t.getLongOr("a", 0)); t.remove("a"); write(wand, t);
        int x = Math.abs(a.getX() - at.getX()) + 1, y = Math.abs(a.getY() - at.getY()) + 1, z = Math.abs(a.getZ() - at.getZ()) + 1;
        if (copy) {
            if (x > Copies.SIDE || y > Copies.SIDE || z > Copies.SIDE) { say(p, "{-Too big.} It can copy up to **16 blocks** each way."); return; }
            if (x < 3 || y < 3 || z < 3) { say(p, "{-Too small} for a building."); return; }
            String no = Desk.copy(p, s, a, at); hold(wand, "", "", "", null); say(p, no != null ? no : "{+Copied.} It is on the **Build** page now.");
            return;
        }
        fill(p, s, a, at, ((BlockItem) other.getItem()).getBlock().defaultBlockState(), x * y * z, Math.max(x, Math.max(y, z)));
    }
    static int fill(ServerPlayer p, Settlement s, BlockPos a, BlockPos b, BlockState want, int all, int longest) {
        var l = p.level(); var stuff = Stuff.of(want);
        if (stuff == null || !want.isCollisionShapeFullBlock(l, a) || l.isOutsideBuildHeight(a) || l.isOutsideBuildHeight(b)) { say(p, "{-That can't be built from the store.} Hold **planks, logs, stone or bricks**."); return 0; }
        if (all > FILL || longest > LONG) { say(p, "{-Too big.} At most **" + FILL + " blocks**, and " + LONG + " in a row."); return 0; }
        int n = 0, cost = Stuff.cost(want);
        for (var q : BlockPos.betweenClosed(BlockPos.min(a, b), BlockPos.max(a, b))) {
            var now = l.getBlockState(q);
            if (!now.canBeReplaced() || !eternia.world.Loaded.at(l, q) || !l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(q)).isEmpty()) continue;
            if (s.has(stuff) < cost && !p.isCreative()) break;
            if (!p.isCreative()) s.add(stuff, -cost);
            l.setBlock(q, want, Block.UPDATE_ALL); n++;
        }
        if (n > 0) l.playSound(null, b, want.getSoundType(l, b, p).getPlaceSound(), SoundSource.BLOCKS, 1, .8f);
        say(p, (n == 0 ? "{-Nothing was built.}" : "{+" + n + " blocks} built.") + (cost > 1 ? " **" + cost + " " + stuff.id() + "** each." : "") + " The store has **" + (int) s.has(stuff) + " " + stuff.id() + "** left.");
        return n;
    }

    @Override public Component getName(ItemStack s) { String t = read(s).getStringOr("title", ""); return t.isEmpty() ? super.getName(s) : Component.literal("Builder's Wand: " + t); }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        for (String line : read(s).isEmpty() ? List.of("**Right-click** for the list of buildings.", "**Walls and floors:** hold a block in your **other hand** and click two corners.", "The **City Store** pays for all of it.")
            : List.of("**Right-click the ground** to place it. The door faces you.", "**Sneak + right-click** to put the plan away.")) out.accept(Emphasis.CHAT.of(line));
    }
}
