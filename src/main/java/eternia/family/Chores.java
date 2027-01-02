package eternia.family;

import eternia.family.Kin.Person;
import eternia.folk.Citizen;
import eternia.world.Loaded;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Work around the home: wood, fish and cooking; the fields are in {@link Work}. Each call is one second of work. PROVISIONAL times and distances. */
final class Chores {
    private Chores() {}
    static final int REACH = 12, CATCH = 40, MEAL = 8;
    static final Set<String> ALL = Set.of("farm", "chop", "fish", "cook");

    /** What they are on their way to or busy with, how long they have been walking and working, and where they could not get to. */
    private static final class Task { String job = ""; BlockPos at; int walked, worked; final Set<BlockPos> bad = new HashSet<>(); }
    private static final Map<Citizen, Task> TASKS = new WeakHashMap<>();

    /** What is in their hand while they work: the rod always, an axe only when they have nothing of their own. */
    static ItemStack tool(Person c, ItemStack own) { return c.job.equals("fish") ? new ItemStack(Items.FISHING_ROD) : c.job.equals("chop") && own.isEmpty() ? new ItemStack(Items.IRON_AXE) : own; }

    /** One second of work. False when there is nothing to do. */
    static boolean work(ServerLevel l, Citizen b, Person c) {
        if (!ALL.contains(c.job)) return false;
        if (Mood.of(c.mood) == Mood.MISERABLE) { grumble(b, "I can't. Not today."); return false; }
        if (c.job.equals("farm")) return Work.farm(l, b, c);
        var t = TASKS.computeIfAbsent(b, x -> new Task()); if (!t.job.equals(c.job)) { t.job = c.job; t.at = null; t.bad.clear(); }
        if (t.at == null || !right(l, t.at, c.job)) {
            t.walked = t.worked = 0; t.at = null;
            if (b.tickCount % 100 < 20) t.at = find(l, b, c, t.bad);
            if (t.at == null) { if (b.tickCount % 2400 < 20) t.bad.clear(); grumble(b, switch (c.job) { case "chop" -> "No trees here."; case "fish" -> "I need some water."; default -> "I need a fire, and a chest of raw food next to it."; }); return false; }
        }
        double reach = c.job.equals("fish") ? 20 : 9;
        if (b.distanceToSqr(Vec3.atCenterOf(t.at)) > reach) {
            if (++t.walked > 30) { t.bad.add(t.at); t.at = null; return false; }
            if (b.getNavigation().isDone() || t.walked % 5 == 1) b.getNavigation().moveTo(t.at.getX() + .5, t.at.getY() + (c.job.equals("fish") ? 1 : 0), t.at.getZ() + .5, 1);
            return true;
        }
        b.getNavigation().stop(); b.getLookControl().setLookAt(Vec3.atCenterOf(t.at)); t.worked++;
        float turn = (float) Math.toDegrees(Math.atan2(t.at.getZ() + .5 - b.getZ(), t.at.getX() + .5 - b.getX())) - 90; b.setYRot(turn); b.setYBodyRot(turn);
        switch (c.job) { case "chop" -> chop(l, b, c, t); case "fish" -> fish(l, b, c, t); default -> cook(l, b, c, t); }
        return true;
    }
    private static void grumble(Citizen b, String line) { if (b.getRandom().nextInt(40) == 0 && b.bubble().isEmpty()) b.call(line, 70); }

    private static boolean right(ServerLevel l, BlockPos q, String job) {
        return switch (job) { case "chop" -> l.getBlockState(q).is(BlockTags.LOGS); case "fish" -> water(l, q); default -> fire(l.getBlockState(q)); };
    }
    private static BlockPos find(ServerLevel l, Citizen b, Person c, Set<BlockPos> bad) {
        var near = new ArrayList<BlockPos>(); int down = c.job.equals("fish") ? 6 : 3;
        for (var q : BlockPos.betweenClosed(c.home.offset(-REACH, -down, -REACH), c.home.offset(REACH, 4, REACH))) {
            if (!Loaded.at(l, q)) continue; var st = l.getBlockState(q); if (st.isAir()) continue;
            if (switch (c.job) { case "chop" -> st.is(BlockTags.LOGS) && soil(l.getBlockState(q.below())); case "fish" -> water(l, q); default -> fire(st); } && !bad.contains(q)) near.add(q.immutable());
        }
        near.sort(java.util.Comparator.comparingDouble(q -> b.distanceToSqr(Vec3.atCenterOf(q))));
        for (var q : near) if (switch (c.job) { case "chop" -> !tree(l, q).isEmpty(); case "fish" -> true; default -> raw(l, q) != null; }) return q;
        return null;
    }

    // ---- wood ----

    private static boolean soil(BlockState s) { return s.is(BlockTags.SUBSTRATE_OVERWORLD) || s.is(BlockTags.DIRT); }
    /** The logs of the tree that stands here; empty for anything that somebody built. */
    static Set<BlockPos> tree(ServerLevel l, BlockPos foot) {
        var st = l.getBlockState(foot); if (!st.is(BlockTags.LOGS) || !soil(l.getBlockState(foot.below())) || eternia.city.Capital.zone(l, foot)) return Set.of();
        var logs = new LinkedHashSet<BlockPos>(); var open = new ArrayDeque<BlockPos>(); int leaves = 0; open.add(foot.immutable()); logs.add(foot.immutable());
        while (!open.isEmpty()) {
            var q = open.poll();
            for (var d : Direction.values()) {
                var n = q.relative(d); var s = l.getBlockState(n);
                if (s.getBlock() instanceof LeavesBlock) { if (s.getValue(LeavesBlock.PERSISTENT)) return Set.of(); leaves++; }
                else if (!s.is(st.getBlock()) && !soil(s) && !s.canBeReplaced() && !s.is(BlockTags.BEEHIVES) && !s.getCollisionShape(l, n).isEmpty() && !(d == Direction.DOWN && q.getY() == foot.getY())) return Set.of();   // a wall, a ladder, a roof
            }
            for (var n : BlockPos.betweenClosed(q.offset(-1, 0, -1), q.offset(1, 1, 1))) if (!logs.contains(n) && Loaded.at(l, n) && l.getBlockState(n).is(st.getBlock())) {
                if (logs.size() >= 96 || Math.abs(n.getX() - foot.getX()) > 7 || Math.abs(n.getZ() - foot.getZ()) > 7) return Set.of();
                var at = n.immutable(); logs.add(at); open.add(at);
            }
        }
        return logs.size() >= 3 && leaves >= 5 ? logs : Set.of();
    }
    private static void chop(ServerLevel l, Citizen b, Person c, Task t) {
        b.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        var st = l.getBlockState(t.at); l.playSound(null, t.at, st.getSoundType().getHitSound(), SoundSource.BLOCKS, .8f, .8f);
        if (t.worked % 4 != 0) return;
        var logs = tree(l, t.at); if (logs.isEmpty()) { t.bad.add(t.at); t.at = null; return; }
        if (t.worked < logs.size()) return;
        fell(l, c, t.at, logs); t.at = null;
    }
    static void fell(ServerLevel l, Person c, BlockPos foot, Set<BlockPos> logs) {
        var st = l.getBlockState(foot); var id = BuiltInRegistries.BLOCK.getKey(st.getBlock()); var sapling = BuiltInRegistries.BLOCK.getOptional(id.withPath(id.getPath().replace("_log", "_sapling"))).orElse(Blocks.AIR);
        for (var q : logs) { var s = l.getBlockState(q); for (var drop : Block.getDrops(s, l, q, null)) keep(l, c, q, drop); l.levelEvent(2001, q, Block.getId(s)); l.setBlock(q, Blocks.AIR.defaultBlockState(), 3); }
        if (sapling != st.getBlock()) for (var q : logs) if (q.getY() == foot.getY() && soil(l.getBlockState(q.below())) && sapling.defaultBlockState().canSurvive(l, q)) l.setBlock(q, sapling.defaultBlockState(), 3);
        Kin.of(l.getServer()).setDirty();
    }
    private static void keep(ServerLevel l, Person c, BlockPos at, ItemStack what) { if (!c.pack(l.getServer(), what)) Block.popResource(l, at, what); }

    // ---- fish ----

    private static boolean water(ServerLevel l, BlockPos q) {
        if (!l.getFluidState(q).is(FluidTags.WATER) || !l.getFluidState(q).isSource() || !l.getBlockState(q.above()).isAir()) return false;
        for (var d : Direction.Plane.HORIZONTAL) if (!Loaded.at(l, q.relative(d)) || !l.getFluidState(q.relative(d)).is(FluidTags.WATER)) return false;
        return true;
    }
    private static void fish(ServerLevel l, Citizen b, Person c, Task t) {
        if (t.worked == 1) { b.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true); l.playSound(null, b.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, .5f, .9f); }
        l.sendParticles(ParticleTypes.BUBBLE, t.at.getX() + .5, t.at.getY() + .95, t.at.getZ() + .5, 2, .15, 0, .15, 0);
        if (t.worked < CATCH) return;
        b.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true); l.sendParticles(ParticleTypes.SPLASH, t.at.getX() + .5, t.at.getY() + 1, t.at.getZ() + .5, 12, .2, .1, .2, 0); l.playSound(null, t.at, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, .5f, 1);
        for (var x : caught(l, c, t.at)) keep(l, c, b.blockPosition(), x);
        t.worked = 0; Kin.of(l.getServer()).setDirty();
    }
    static List<ItemStack> caught(ServerLevel l, Person c, BlockPos at) {
        var in = new LootParams.Builder(l).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(at)).withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD)).withLuck(eternia.look.Trait.LUCKY.in(c.traits) ? 1 : 0).create(LootContextParamSets.FISHING);
        return l.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(in);
    }

    // ---- the kitchen ----

    private static boolean fire(BlockState s) { return s.getBlock() instanceof AbstractFurnaceBlock || s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT); }
    private record Raw(BaseContainerBlockEntity box, int slot, ItemStack out) {}
    /** The next raw food in a chest or barrel within 3 blocks of this fire. */
    private static Raw raw(ServerLevel l, BlockPos fire) {
        for (var q : BlockPos.betweenClosed(fire.offset(-3, -1, -3), fire.offset(3, 2, 3))) {
            if (!Loaded.at(l, q) || !l.getBlockState(q).hasBlockEntity() || !(l.getBlockEntity(q) instanceof BaseContainerBlockEntity box) || box instanceof AbstractFurnaceBlockEntity || box instanceof RandomizableContainerBlockEntity r && r.getLootTable() != null) continue;
            for (int i = 0; i < box.getContainerSize(); i++) {
                var x = box.getItem(i); if (x.isEmpty() || !x.getComponentsPatch().isEmpty()) continue;
                var in = new SingleRecipeInput(x.copyWithCount(1)); var recipe = l.getServer().getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, l); if (recipe.isEmpty()) continue;
                var out = recipe.get().value().assemble(in); if (out.has(DataComponents.FOOD)) return new Raw(box, i, out);
            }
        }
        return null;
    }
    private static void cook(ServerLevel l, Citizen b, Person c, Task t) {
        l.sendParticles(ParticleTypes.SMOKE, t.at.getX() + .5, t.at.getY() + 1.1, t.at.getZ() + .5, 2, .2, .1, .2, 0);
        if (t.worked % 3 == 0) { b.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true); l.playSound(null, t.at, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, .6f, 1); }
        if (t.worked < MEAL) return;
        t.worked = 0; if (!meal(l, c, t.at)) t.at = null;
    }
    /** Cooks one thing. It goes back into the same chest, or into their bag when that is full. */
    static boolean meal(ServerLevel l, Person c, BlockPos fire) {
        var r = raw(l, fire); if (r == null) return false;
        r.box.getItem(r.slot).shrink(1); var out = r.out.copy();
        for (int i = 0; i < r.box.getContainerSize() && !out.isEmpty(); i++) { var x = r.box.getItem(i); if (ItemStack.isSameItemSameComponents(x, out)) { int n = Math.min(out.getCount(), x.getMaxStackSize() - x.getCount()); if (n > 0) { x.grow(n); out.shrink(n); } } }
        for (int i = 0; i < r.box.getContainerSize() && !out.isEmpty(); i++) if (r.box.getItem(i).isEmpty()) { r.box.setItem(i, out.copy()); out.setCount(0); }
        r.box.setChanged(); if (!out.isEmpty()) keep(l, c, fire.above(), out);
        return true;
    }
}
