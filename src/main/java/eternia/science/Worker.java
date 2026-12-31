package eternia.science;

import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A golem with orders. Twice a second it looks round, decides and acts, as any robot does. Its iron body is its battery:
 * the same 80 Mana a Mana Battery holds. When that runs low it goes to stand by a battery and fills up.
 */
public final class Worker extends AbstractGolem {
    /** Watts while it works and while it stands, blocks it can reach, and how far from its orders it looks for things. */
    static final double WORKS = 200, IDLES = 10, REACH = 3.2, LOW = .15;
    static final int FIELD = 6, GUARD = 16, SIDE = 16, SLOTS = 9;

    enum Job {
        FARM("Farm", "the middle of the field", "the chest for the harvest"), GUARD("Guard", "the place to guard"), CARRY("Carry", "the chest to take from", "the chest to fill"),
        BUILD("Build", "the chest with materials", "one corner of what to copy", "the opposite corner", "where the lowest north-west corner goes");
        final String title; final String[] marks;
        Job(String title, String... marks) { this.title = title; this.marks = marks; }
    }
    record Orders(Job job, List<BlockPos> marks) {
        static final Orders NONE = new Orders(Job.FARM, List.of());
        boolean ready() { return marks.size() == job.marks.length; }
        CompoundTag write() { var t = new CompoundTag(); t.putInt("job", job.ordinal()); t.putLongArray("marks", marks.stream().mapToLong(BlockPos::asLong).toArray()); return t; }
        static Orders read(CompoundTag t) {
            var out = new ArrayList<BlockPos>();
            for (long n : t.getLongArray("marks").orElse(new long[0])) out.add(BlockPos.of(n));
            var job = Job.values()[Math.clamp(t.getIntOr("job", 0), 0, Job.values().length - 1)];
            return new Orders(job, out.size() > job.marks.length ? List.of() : List.copyOf(out));
        }
    }

    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(Worker.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> SWING = SynchedEntityData.defineId(Worker.class, EntityDataSerializers.INT);
    final SimpleContainer hold = new SimpleContainer(SLOTS);
    Orders orders = Orders.NONE;
    double energy;
    String owner = "", status = "No orders yet";
    private int cell, passes, stuck;
    private boolean charging;
    /** Client: when its arm last came down. */
    float arm;

    public Worker(EntityType<? extends Worker> type, Level level) { super(type, level); }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ARMOR, 10).add(Attributes.MOVEMENT_SPEED, .28).add(Attributes.STEP_HEIGHT, 1.1)
            .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.KNOCKBACK_RESISTANCE, .8).add(Attributes.FOLLOW_RANGE, 48);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(AWAKE, false); b.define(SWING, 0); }
    boolean awake() { return entityData.get(AWAKE); }
    @Override protected void registerGoals() { goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.FloatGoal(this)); }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) { super.onSyncedDataUpdated(key); if (SWING.equals(key)) arm = 10; }
    @Override public void tick() {
        super.tick();
        if (arm > 0) arm--;
        if (level() instanceof ServerLevel l && isAlive() && tickCount % 10 == 0 && !isNoAi()) think(l);
    }
    private void swing() { entityData.set(SWING, entityData.get(SWING) + 1); }

    // ---- deciding ----

    /** Half a second of work. */
    void think(ServerLevel l) {
        if (Stars.Dormancy.sleeps(this)) { status = "{-Asleep in an Anti-Energy Field}"; entityData.set(AWAKE, false); getNavigation().stop(); setTarget(null); return; }
        boolean busy = energy > 0 && orders.ready();
        double watts = busy && !charging ? WORKS : IDLES, had = energy;
        energy = Math.max(0, energy - watts / 2);
        ManaField.of(l).toLand(l, blockPosition(), Math.max(0, Packs.mana(had) - Packs.mana(energy)));
        if (entityData.get(AWAKE) != energy > 0) entityData.set(AWAKE, energy > 0);
        feed(l);
        if (energy <= 0) { status = "{-Out of power}"; getNavigation().stop(); setTarget(null); return; }
        if (!orders.ready()) { status = "No orders yet"; return; }
        if (energy < Packs.FULL * LOW) charging = true;
        if (energy > Packs.FULL * .95) charging = false;
        if (charging) {
            var pack = battery(l);
            if (pack != null) { status = "Charging at a **Mana Battery**"; near(pack, 2); return; }
            charging = false;   // none about, so it works on until it stops
        }
        for (var q : orders.marks) if (!eternia.world.Loaded.at(l, q)) { status = "Waiting: that place is too far away"; return; }
        switch (orders.job) { case FARM -> farm(l); case GUARD -> guard(l); case CARRY -> carry(l); case BUILD -> build(l); }
        if (energy < Packs.FULL * LOW) status += " • {-low power}";
    }
    /** Fills up from a battery within 3 blocks. */
    private void feed(ServerLevel l) {
        if (energy > Packs.FULL * .98) return;
        var works = Works.of(l);
        for (var q : BlockPos.betweenClosed(blockPosition().offset(-3, -2, -3), blockPosition().offset(3, 2, 3))) {
            if (!l.getBlockState(q).is(Science.BATTERY.get()) || works.pack(q) < 100) continue;
            double n = Math.min(Math.min(Packs.CHARGE * 2, works.pack(q)), (Packs.FULL - energy) / Packs.KEEPS);
            works.pack(q, works.pack(q) - n);
            energy += n * Packs.KEEPS;
            l.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1, getZ(), 4, .3, .4, .3, .05);
            return;
        }
    }
    private BlockPos battery(ServerLevel l) {
        BlockPos best = null;
        var from = blockPosition();
        for (var q : BlockPos.betweenClosed(from.offset(-SIDE, -4, -SIDE), from.offset(SIDE, 4, SIDE)))
            if (eternia.world.Loaded.at(l, q) && l.getBlockState(q).is(Science.BATTERY.get()) && Works.of(l).pack(q) > Packs.FULL * .05 && (best == null || q.distSqr(from) < best.distSqr(from))) best = q.immutable();
        return best;
    }
    /** Walks there. True once it is within reach. */
    private boolean near(BlockPos at, double reach) {
        double flat = Math.hypot(at.getX() + .5 - getX(), at.getZ() + .5 - getZ());
        if (flat <= reach && Math.abs(at.getY() - getY()) <= reach + 1) { stuck = 0; getNavigation().stop(); getLookControl().setLookAt(Vec3.atCenterOf(at)); return true; }
        if (getNavigation().isDone()) { stuck++; getNavigation().moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 1); }
        return false;
    }
    private boolean cut() { return stuck > 10; }

    // ---- boxes ----

    private Container box(ServerLevel l, BlockPos at) { return net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(l, at); }
    static ItemStack store(Container out, ItemStack s) {
        for (int round = 0; round < 2; round++) for (int i = 0; i < out.getContainerSize() && !s.isEmpty(); i++) {
            var has = out.getItem(i);
            if (round == 0 ? !ItemStack.isSameItemSameComponents(has, s) : !has.isEmpty() || !out.canPlaceItem(i, s)) continue;
            if (round == 1) { out.setItem(i, s.split(Math.min(s.getMaxStackSize(), out.getMaxStackSize()))); continue; }
            int n = Math.min(s.getCount(), Math.min(has.getMaxStackSize(), out.getMaxStackSize()) - has.getCount());
            if (n > 0) { has.grow(n); s.shrink(n); }
        }
        out.setChanged();
        return s;
    }
    /** Puts everything it holds in a chest. True when its hands are empty. */
    private boolean empty(ServerLevel l, BlockPos chest) {
        if (hold.isEmpty()) return true;
        var out = box(l, chest);
        if (out == null) { status = "{-The chest is gone}"; return false; }
        if (!near(chest, REACH)) { status = cut() ? "{-Can't get to the chest}" : "Bringing things to the chest"; return false; }
        for (int i = 0; i < SLOTS; i++) hold.setItem(i, store(out, hold.getItem(i)));
        swing();
        if (!hold.isEmpty()) status = "{-The chest is full}";
        return hold.isEmpty();
    }

    // ---- jobs ----

    private boolean unloading;
    private void farm(ServerLevel l) {
        BlockPos middle = orders.marks.get(0), chest = orders.marks.get(1), ripe = null;
        int free = 0;
        for (int i = 0; i < SLOTS; i++) if (hold.getItem(i).isEmpty()) free++;
        for (var q : BlockPos.betweenClosed(middle.offset(-FIELD, -1, -FIELD), middle.offset(FIELD, 2, FIELD)))
            if (l.getBlockState(q).getBlock() instanceof CropBlock c && c.isMaxAge(l.getBlockState(q)) && (ripe == null || q.distSqr(blockPosition()) < ripe.distSqr(blockPosition()))) ripe = q.immutable();
        if (free < 3) unloading = true;
        if (unloading || ripe == null && !hold.isEmpty()) { unloading = !empty(l, chest); return; }
        if (ripe == null) { status = "{+Waiting for the crops to grow}"; near(middle, 3); return; }
        status = "Harvesting";
        if (near(ripe, REACH)) reap(l, ripe);
        else if (cut()) status = "{-Can't get to a crop}";
    }
    /** Cuts one ripe crop, plants one of its seeds and keeps the rest. */
    void reap(ServerLevel l, BlockPos at) {
        var s = l.getBlockState(at);
        var crop = (CropBlock) s.getBlock();
        var seed = s.getCloneItemStack(l, at, false).getItem();
        boolean sown = false;
        for (var drop : Block.getDrops(s, l, at, null)) {
            if (!sown && drop.is(seed)) { drop.shrink(1); sown = true; }
            var rest = drop.isEmpty() ? drop : store(hold, drop);
            if (!rest.isEmpty()) Block.popResource(l, at, rest);
        }
        l.levelEvent(2001, at, Block.getId(s));
        l.setBlock(at, sown ? crop.getStateForAge(0) : Blocks.AIR.defaultBlockState(), 3);
        swing();
    }

    private void guard(ServerLevel l) {
        var post = orders.marks.get(0);
        var middle = Vec3.atCenterOf(post);
        var foe = getTarget();
        if (foe == null || !foe.isAlive() || foe.distanceToSqr(middle) > (GUARD + 6) * (GUARD + 6)) {
            foe = l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(post).inflate(GUARD), e -> e instanceof Enemy && !(e instanceof Creeper) && e.isAlive() && hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);   // creepers are better left alone
            setTarget(foe);
        }
        if (foe == null) { status = "{+All quiet}"; near(post, 2); return; }
        status = "{-Fighting " + foe.getName().getString() + "}";
        getLookControl().setLookAt(foe);
        if (distanceTo(foe) < 2.4 + foe.getBbWidth() / 2) { getNavigation().stop(); if (tickCount % 20 == 0) { swing(); doHurtTarget(l, foe); } }
        else getNavigation().moveTo(foe, 1.25);
    }

    private void carry(ServerLevel l) {
        BlockPos from = orders.marks.get(0), to = orders.marks.get(1);
        if (!hold.isEmpty()) { status = "Carrying"; empty(l, to); return; }
        var in = box(l, from);
        if (in == null) { status = "{-The first chest is gone}"; return; }
        if (in.isEmpty()) { status = "{+Waiting for more to carry}"; near(from, REACH); return; }
        status = "Fetching";
        if (!near(from, REACH)) { if (cut()) status = "{-Can't get to the chest}"; return; }
        for (int i = 0, n = 0; i < in.getContainerSize() && n < SLOTS; i++) if (!in.getItem(i).isEmpty()) hold.setItem(n++, in.removeItemNoUpdate(i));
        in.setChanged();
        swing();
    }

    /** How many of its item one block takes: 0 for the second half of a door or bed, -1 for what it can't build. */
    static int price(BlockState s) {
        var item = s.getBlock().asItem();
        if (item == Items.AIR || !s.getFluidState().isEmpty() && !s.hasProperty(BlockStateProperties.WATERLOGGED)) return -1;
        for (var p : s.getProperties()) if (List.of("age", "layers", "candles", "pickles", "eggs", "flower_amount", "segment_amount", "level", "honey_level", "charges", "hatch", "moisture").contains(p.getName())) return -1;
        if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) return 0;
        if (s.hasProperty(BlockStateProperties.BED_PART) && s.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD) return 0;
        return s.hasProperty(BlockStateProperties.SLAB_TYPE) && s.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1;
    }
    private static boolean first(ServerLevel l, BlockPos at, BlockState s) {
        if (price(s) != 0) return true;
        var other = s.hasProperty(BlockStateProperties.BED_PART) ? at.relative(s.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite()) : at.below();
        return l.getBlockState(other).is(s.getBlock());
    }
    private static BlockState dry(BlockState s) { return s.hasProperty(BlockStateProperties.WATERLOGGED) ? s.setValue(BlockStateProperties.WATERLOGGED, false) : s; }

    void build(ServerLevel l) {
        BlockPos chest = orders.marks.get(0), a = orders.marks.get(1), b = orders.marks.get(2), to = orders.marks.get(3), low = BlockPos.min(a, b);
        int wide = Math.abs(a.getX() - b.getX()) + 1, high = Math.abs(a.getY() - b.getY()) + 1, deep = Math.abs(a.getZ() - b.getZ()) + 1, all = wide * high * deep;
        for (int looked = 0; cell < all && looked < 512; cell++, looked++) {
            int x = cell % wide, z = cell / wide % deep, y = cell / wide / deep;
            var want = dry(l.getBlockState(low.offset(x, y, z)));
            var at = to.offset(x, y, z);
            var now = l.getBlockState(at);
            int cost = want.isAir() ? -1 : price(want);
            if (cost < 0 || now.is(want.getBlock()) || !now.canBeReplaced() || !want.canSurvive(l, at) || !first(l, at, want)) continue;
            status = "Building, **" + 100 * cell / all + "%**";
            var item = want.getBlock().asItem();
            if (hold.countItem(item) < cost) { fetch(l, chest, item, cost); return; }
            if (!l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at)).isEmpty() && !want.getCollisionShape(l, at).isEmpty()) {
                if (getBoundingBox().intersects(new net.minecraft.world.phys.AABB(at))) getNavigation().moveTo(to.getX() - 1.5, to.getY(), to.getZ() - 1.5, 1); else status = "{-Someone is in the way}";
                return;
            }
            double flat = Math.hypot(at.getX() + .5 - getX(), at.getZ() + .5 - getZ());
            if (flat > 4.5 && !(cut() && flat < 24)) { near(new BlockPos(at.getX(), to.getY(), at.getZ()), 4.5); return; }
            stuck = 0;
            getLookControl().setLookAt(Vec3.atCenterOf(at));
            Works.take(hold, item, cost);
            l.setBlock(at, want, 3);
            l.playSound(null, at, want.getSoundType(l, at, this).getPlaceSound(), SoundSource.BLOCKS, 1, .9f);
            l.sendParticles(ParticleTypes.GLOW, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 4, .4, .4, .4, 0);
            swing();
            cell++;
            return;
        }
        if (cell < all) return;
        if (passes < 2) { passes++; cell = 0; return; }   // torches and doors can only go up once the walls are there
        if (empty(l, chest)) { status = "{+Finished building}"; near(chest, 3); }
    }
    private void fetch(ServerLevel l, BlockPos chest, Item item, int n) {
        String name = new ItemStack(item).getHoverName().getString();
        var in = box(l, chest);
        if (in == null) { status = "{-The chest is gone}"; return; }
        if (!near(chest, REACH)) { status = cut() ? "{-Can't get to the chest}" : "Fetching " + name; return; }
        if (in.countItem(item) + hold.countItem(item) < n) { status = "{-Needs " + name + "} in the chest"; return; }
        int free = -1;
        for (int i = 0; i < SLOTS && free < 0; i++) if (hold.getItem(i).isEmpty()) free = i;
        if (free < 0) { empty(l, chest); return; }
        for (int i = 0; i < in.getContainerSize(); i++) if (in.getItem(i).is(item)) { hold.setItem(free, in.removeItemNoUpdate(i)); break; }
        in.setChanged();
        swing();
    }

    // ---- its owner ----

    void order(Orders o) { orders = o; cell = passes = stuck = 0; unloading = charging = false; setTarget(null); getNavigation().stop(); }
    private static void say(Player p, String text) { p.sendOverlayMessage(Emphasis.CHAT.of(text)); }
    @Override protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(level() instanceof ServerLevel l)) return InteractionResult.SUCCESS;
        var held = p.getItemInHand(hand);
        boolean mine = owner.equals(p.getStringUUID()) || p.isCreative();
        if (!mine) { say(p, "{-It only listens to whoever built it.}"); return InteractionResult.CONSUME; }
        if (held.is(Science.TABLET.get())) {
            var o = Tablet.read(held);
            String no = !o.ready() ? "{-The orders are not finished.} Next: mark **" + o.job.marks[o.marks.size()] + "**." : o.job == Job.BUILD ? Tablet.size(o) : null;
            if (no != null) { say(p, no); return InteractionResult.CONSUME; }
            order(o);
            say(p, "{+New orders:} **" + o.job.title + "**" + (energy < 1 ? ". {-It needs power:} use a **Mana Battery** on it" : ""));
            l.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 1, 1.4f);
            return InteractionResult.CONSUME;
        }
        if (held.getItem() instanceof Packs.Pack) {
            double n = Math.min(Packs.joules(held), Packs.FULL - energy);
            Packs.joules(held, Packs.joules(held) - n);
            energy += n;
            say(p, "{+Charged.} It has " + Packs.charge(energy) + " power.");
            return InteractionResult.CONSUME;
        }
        if (held.isEmpty() && p.isShiftKeyDown()) {
            Containers.dropContents(l, this, hold);
            p.getInventory().placeItemBackInInventory(Packs.joules(new ItemStack(Science.WORKER_ITEM.get()), energy), net.minecraft.util.Prediction.SERVER_ONLY);
            discard();
            return InteractionResult.CONSUME;
        }
        say(p, "**" + (orders.ready() ? orders.job.title : "Golem") + "** • " + status + " • power " + Packs.charge(energy));
        return InteractionResult.CONSUME;
    }
    @Override protected void dropCustomDeathLoot(ServerLevel l, DamageSource s, boolean player) {
        super.dropCustomDeathLoot(l, s, player);
        Containers.dropContents(l, this, hold);
        spawnAtLocation(l, new ItemStack(Items.IRON_INGOT, 12));
        ManaField.of(l).toLand(l, blockPosition(), Packs.mana(energy));
        energy = 0;
    }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.COPPER_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.COPPER_GOLEM_DEATH; }
    @Override public boolean requiresCustomPersistence() { return true; }
    @Override protected int decreaseAirSupply(int n) { return n; }
    @Override public boolean canBeLeashed() { return true; }

    @Override protected void addAdditionalSaveData(ValueOutput o) {
        super.addAdditionalSaveData(o);
        o.store("orders", CompoundTag.CODEC, orders.write());
        o.putDouble("energy", energy); o.putString("owner", owner); o.putInt("cell", cell); o.putInt("passes", passes);
        hold.storeAsItemList(o.list("hold", ItemStack.CODEC));
    }
    @Override protected void readAdditionalSaveData(ValueInput i) {
        super.readAdditionalSaveData(i);
        orders = Orders.read(i.read("orders", CompoundTag.CODEC).orElse(new CompoundTag()));
        energy = i.getDoubleOr("energy", 0); owner = i.getStringOr("owner", ""); cell = i.getIntOr("cell", 0); passes = i.getIntOr("passes", 0);
        hold.fromItemList(i.listOrEmpty("hold", ItemStack.CODEC));
    }

    // ---- items ----

    /** Sets a golem down. */
    static final class Kit extends Item {
        Kit(Properties p) { super(p); }
        @Override public InteractionResult useOn(UseOnContext c) {
            if (!(c.getLevel() instanceof ServerLevel l) || c.getPlayer() == null) return InteractionResult.SUCCESS;
            var at = c.getClickedPos().relative(c.getClickedFace());
            var g = Science.WORKER.get().create(l, EntitySpawnReason.SPAWN_ITEM_USE);
            g.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, c.getRotation() + 180, 0);
            if (!l.noCollision(g)) { say(c.getPlayer(), "{-No room here.}"); return InteractionResult.FAIL; }
            g.owner = c.getPlayer().getStringUUID();
            g.energy = Packs.joules(c.getItemInHand());
            l.addFreshEntity(g);
            c.getItemInHand().consume(1, c.getPlayer());
            say(c.getPlayer(), g.energy < 1 ? "It needs **power** and **orders**. Use a charged **Mana Battery** on it, then an **Order Tablet**." : "Use an **Order Tablet** on it to give it orders.");
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            for (String line : List.of("Farms, guards, carries or builds on your **orders**.", "**1.** Put it down. **2.** Use a charged **Mana Battery** on it. **3.** Use an **Order Tablet** on it.",
                "Put a **Mana Battery on a cable** near it and it charges itself.", "**Sneak + right-click** with an empty hand to pick it up.")) out.accept(Emphasis.CHAT.of(line));
        }
    }

    /** Written orders: a job and the places it needs. */
    static final class Tablet extends Item {
        Tablet(Properties p) { super(p); }
        static Orders read(ItemStack s) { return Orders.read(s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompoundOrEmpty("eterniaOrders")); }
        static void write(ItemStack s, Orders o) { CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.put("eterniaOrders", o.write())); }
        static String size(Orders o) {
            BlockPos a = o.marks.get(1), b = o.marks.get(2), low = BlockPos.min(a, b), high = BlockPos.max(a, b), to = o.marks.get(3), top = to.offset(high.subtract(low));
            if (high.getX() - low.getX() >= SIDE || high.getY() - low.getY() >= SIDE || high.getZ() - low.getZ() >= SIDE) return "{-Too big.} It can copy up to **" + SIDE + " blocks** each way.";
            if (to.distSqr(low) > 96 * 96 || o.marks.get(0).distSqr(to) > 48 * 48) return "{-Too far apart.} Keep the chest within **48 blocks** and the copy within **96**.";
            return to.getX() <= high.getX() && top.getX() >= low.getX() && to.getY() <= high.getY() && top.getY() >= low.getY() && to.getZ() <= high.getZ() && top.getZ() >= low.getZ() ? "{-The copy would be inside the original.}" : null;
        }
        static String next(Orders o) { return o.ready() ? "{+Orders ready.} Use the tablet on your **golem**." : "**" + o.job.title + ":** now click **" + o.job.marks[o.marks.size()] + "**"; }
        /** One more place, or a fresh start if the last orders were finished. */
        static Orders mark(Orders o, BlockPos at) {
            var marks = new ArrayList<>(o.ready() ? List.<BlockPos>of() : o.marks);
            marks.add(at.immutable());
            return new Orders(o.job, List.copyOf(marks));
        }
        private static boolean chest(Orders o) { int i = o.ready() ? 0 : o.marks.size(); return o.job.marks[i].contains("chest"); }
        @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
            if (!(level instanceof ServerLevel l)) return InteractionResult.SUCCESS;
            var s = p.getItemInHand(hand);
            var o = read(s);
            o = new Orders(Job.values()[(o.job.ordinal() + 1) % Job.values().length], List.of());
            write(s, o);
            say(p, next(o));
            l.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, .7f, 1.3f);
            return InteractionResult.SUCCESS;
        }
        /** Called before the block gets the click, so that chests stay shut. */
        static String click(ServerPlayer p, ItemStack s, BlockPos at, net.minecraft.core.Direction face) {
            var o = read(s);
            if (chest(o)) { if (net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(p.level(), at) == null) return "{-That is no chest.} Click **" + o.job.marks[o.ready() ? 0 : o.marks.size()] + "**."; }
            else if (o.job == Job.GUARD || o.job == Job.BUILD && !o.ready() && o.marks.size() == 3 && !p.level().getBlockState(at).canBeReplaced()) at = at.relative(face);
            else if (o.job == Job.FARM && !(p.level().getBlockState(at).getBlock() instanceof CropBlock)) at = at.above();
            o = mark(o, at);
            write(s, o);
            p.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + .5, at.getY() + .7, at.getZ() + .5, 8, .4, .4, .4, 0);
            p.level().playSound(null, at, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.PLAYERS, .7f, 1.5f);
            return next(o);
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            for (String line : List.of(next(read(s)), "**Right-click the air** to change the job: Farm, Guard, Carry, Build.", "**Right-click blocks** to mark places, then **right-click your golem**.")) out.accept(Emphasis.CHAT.of(line));
        }
    }
}
