package eternia.admin;

import eternia.admin.Trail.Change;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * Puts back what the {@link Trail} remembers: blocks with what was in them, and items taken from chests. A few
 * milliseconds per tick, so the server keeps running. A place that somebody else changed since is left alone.
 */
final class Undo {
    private Undo() {}
    private static final long BUDGET = 12_000_000L;
    /** No pushing neighbours, no drops, no "placed" effects. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_ON_PLACE;

    private static final class Job {
        List<Change> blocks, items; boolean back; Consumer<String> say; List<Change> did = new ArrayList<>();
        int at, step, done, left, moved, lost;
    }
    private static final ArrayDeque<Job> JOBS = new ArrayDeque<>();
    private static List<Change> last = List.of();

    static boolean busy() { return !JOBS.isEmpty(); }
    static boolean canRedo() { return !last.isEmpty(); }
    static void clear() { JOBS.clear(); last = List.of(); }

    /** @param found newest first, as {@link Trail#find} gives them */
    static void undo(List<Change> found, Consumer<String> say) { JOBS.add(job(found, true, say)); }
    static boolean redo(Consumer<String> say) {
        if (last.isEmpty()) return false;
        var again = new ArrayList<>(last); again.sort(java.util.Comparator.comparingLong(c -> c.id));
        last = List.of();
        JOBS.add(job(again, false, say)); return true;
    }
    private static Job job(List<Change> found, boolean back, Consumer<String> say) {
        var j = new Job(); j.back = back; j.say = say; j.blocks = new ArrayList<>(); j.items = new ArrayList<>();
        // One chunk after another, and the right order within each.
        var chunks = new LinkedHashMap<List<Object>, List<Change>>();
        for (var c : found) if (c.items()) j.items.add(c); else chunks.computeIfAbsent(List.of(c.dim, BlockPos.getX(c.pos) >> 4, BlockPos.getZ(c.pos) >> 4), k -> new ArrayList<>()).add(c);
        chunks.values().forEach(j.blocks::addAll);
        return j;
    }

    static void tick(MinecraftServer s) {
        var j = JOBS.peek(); if (j == null) return;
        long until = System.nanoTime() + BUDGET;
        do {
            if (j.step == 0) { if (j.at < j.blocks.size()) { block(s, j, j.blocks.get(j.at++)); continue; } j.step = 1; j.at = 0; }
            if (j.step == 1) { if (j.at < j.did.size()) { settle(s, j.did.get(j.at++)); continue; } items(s, j); }
            JOBS.remove();
            if (j.back) last = j.did;
            j.say.accept(said(j)); return;
        } while (System.nanoTime() < until);
    }
    /** Launch test: all of it, now. */
    static void finish(MinecraftServer s) { while (busy()) tick(s); }

    private static String said(Job j) {
        String t = "**" + j.done + (j.done == 1 ? " block**" : " blocks**") + (j.back ? " {+put back}" : " {+changed again}");
        if (j.moved > 0) t += (j.back ? ", and **" : ", and took **") + j.moved + (j.moved == 1 ? " item**" : " items**") + (j.back ? " into chests" : " out again");
        t += ".";
        if (j.left > 0) t += " **" + j.left + "** " + (j.left == 1 ? "was" : "were") + " changed by others since, so I left " + (j.left == 1 ? "it" : "them") + ".";
        if (j.lost > 0) t += " {-" + j.lost + " items did not fit} or their chest is gone.";
        return t;
    }

    private static void block(MinecraftServer s, Job j, Change c) {
        if (c.undone == j.back) return;
        var l = s.getLevel(c.dim); if (l == null) { j.left++; return; }
        var at = c.at(); var is = l.getBlockState(at);
        var want = j.back ? c.from : c.to;
        if (!still(is, j.back ? c.to : c.from)) { j.left++; return; }
        l.setBlock(at, want, QUIET);
        if (j.back && c.tag != null) {
            var be = l.getBlockEntity(at);
            if (be != null) { be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, l.registryAccess(), c.tag)); be.setChanged(); l.sendBlockUpdated(at, want, want, 3); }
        }
        Trail.undone(c, j.back); j.did.add(c); j.done++;
    }
    /** Whether the place is as this change left it. Grass that spread, water that ran in and fire make no difference. */
    private static boolean still(BlockState is, BlockState left) {
        if (is.getBlock() == left.getBlock()) return !(is.getBlock() instanceof SlabBlock) || is.getValue(SlabBlock.TYPE) == left.getValue(SlabBlock.TYPE);
        boolean bare = is.isAir() || is.getBlock() instanceof LiquidBlock || is.getBlock() instanceof BaseFireBlock;
        if (bare && (left.isAir() || left.getBlock() instanceof LiquidBlock || left.getBlock() instanceof BaseFireBlock)) return true;
        return is.is(BlockTags.SUBSTRATE_OVERWORLD) && left.is(BlockTags.SUBSTRATE_OVERWORLD);
    }
    /** Fences join up again, water starts to run, and what hung on a block that is gone falls off. */
    private static void settle(MinecraftServer s, Change c) {
        var l = s.getLevel(c.dim); if (l == null) return;
        var at = c.at(); var is = l.getBlockState(at); var fits = Block.updateFromNeighbourShapes(is, l, at);
        if (fits != is && !fits.isAir()) l.setBlock(at, fits, QUIET);
        l.getBlockState(at).updateNeighbourShapes(l, at, Block.UPDATE_CLIENTS);
        l.updateNeighborsAt(at, is.getBlock());
        if (!is.getFluidState().isEmpty()) l.scheduleTick(at, is.getFluidState().getType(), 5);
    }

    private static void items(MinecraftServer s, Job j) {
        // Someone who took ten and put back four owes six.
        var owed = new ArrayList<Change>(); var net = new ArrayList<int[]>();
        next: for (var c : j.items) {
            if (c.undone == j.back) continue;
            Trail.undone(c, j.back); j.did.add(c);
            for (int i = 0; i < owed.size(); i++) { var o = owed.get(i); if (o.pos == c.pos && o.dim == c.dim && ItemStack.isSameItemSameComponents(o.item, c.item)) { net.get(i)[0] += c.count; continue next; } }
            owed.add(c); net.add(new int[] {c.count});
        }
        for (int i = 0; i < owed.size(); i++) {
            int n = net.get(i)[0]; if (n <= 0) continue;
            var c = owed.get(i); var l = s.getLevel(c.dim);
            int did = l != null && l.getBlockEntity(c.at()) instanceof Container box ? j.back ? put(box, c.item, n) : take(box, c.item, n) : 0;
            j.moved += did; if (j.back) j.lost += n - did;
        }
    }
    private static int put(Container box, ItemStack what, int n) {
        int left = n, most = Math.min(what.getMaxStackSize(), box.getMaxStackSize());
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < box.getContainerSize() && left > 0; i++) {
            var in = box.getItem(i);
            if (pass == 0 && !in.isEmpty() && ItemStack.isSameItemSameComponents(in, what) && in.getCount() < most) { int add = Math.min(left, most - in.getCount()); in.grow(add); left -= add; }
            else if (pass == 1 && in.isEmpty() && box.canPlaceItem(i, what)) { int add = Math.min(left, most); box.setItem(i, what.copyWithCount(add)); left -= add; }
        }
        box.setChanged(); return n - left;
    }
    private static int take(Container box, ItemStack what, int n) {
        int left = n;
        for (int i = 0; i < box.getContainerSize() && left > 0; i++) { var in = box.getItem(i); if (!in.isEmpty() && ItemStack.isSameItemSameComponents(in, what)) left -= box.removeItem(i, left).getCount(); }
        box.setChanged(); return n - left;
    }
}
