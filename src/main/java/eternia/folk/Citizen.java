package eternia.folk;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Someone who lives in Veyr or Ordel, in a human body. Once a second they look round and
 * decide, and walking follows the streets from corner to corner. Where nobody is near, they are simply put where they
 * would be by now. Who they are is a {@link Persona}, how they look a {@link Look}, what they say {@link Lines}.
 */
public final class Citizen extends AbstractVillager {
    /** The town they live in: finds places and the way there. Set by the city, so that this package knows no layout. */
    public interface Town {
        /** Where {@code who} goes for this kind of place (home, work, market, inn, theatre, garden, plaza, play, patrol), or null. */
        BlockPos place(ServerLevel l, Citizen who, String kind, int turn);
        List<BlockPos> route(ServerLevel l, BlockPos from, BlockPos to);
        /** False when this citizen has no place here any more: then they leave. */
        boolean keeps(ServerLevel l, Citizen who);
        /** What a player can ask this person because of the town they are in: an id, the words and a hint for each. */
        default List<String[]> asks(ServerPlayer p, Citizen who) { return List.of(); }
        /** The answer to one of them, or null when the talk ends there. */
        default String answer(ServerPlayer p, Citizen who, String id) { return null; }
        /** What is new in this town, or null for what everyone says. */
        default String news(ServerPlayer p, Citizen who) { return null; }
        /** True for someone who shares their home with a family of the town, or cannot leave it for another reason. */
        default boolean taken(Citizen who) { return true; }
    }
    public static Town town;

    public static final int STAND = 0, SIT = 1, CHAT = 2, WAVE = 3;
    static final double FAR = 64, WALK = 1, RUN = 1.45;
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    /** What they were born with and could not choose, see {@link eternia.look.Gene}. */
    private static final EntityDataAccessor<Integer> GENES = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> BUBBLE = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.STRING);
    /** The number of a character that somebody made in the admin panel, or empty for everyone else. See {@link MadeFolk}. */
    private static final EntityDataAccessor<String> MADE = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.STRING);
    /** The number of somebody's spouse or child, or empty for everyone else. See {@link Relatives}. */
    private static final EntityDataAccessor<String> KIN = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.STRING);
    /** What a relative's race shows on them, such as "dragon:fire" or "demon", or empty. */
    private static final EntityDataAccessor<String> MARKS = SynchedEntityData.defineId(Citizen.class, EntityDataSerializers.STRING);
    /** People who can always be found at their place, day and night, because players need them. The others have a day of their own. */
    static final java.util.Set<String> ROAMS = java.util.Set.of("resident", "ragged", "child", "elder", "gardener", "sweeper", "porter", "sailor", "farmer", "storyteller", "woodcutter", "quarrier", "miner", "engineer", "mage", "apprentice");

    /** People who hold a thing because it is theirs, not to work with it. */
    private static final java.util.Set<String> IDLE_HANDS = java.util.Set.of("monarch", "househead", "deputy", "official", "envoy", "elder", "harbourmaster", "captain", "housefolk", "wagoner", "weigher");

    /** Trades whose work is a stroke of the hand. Nobody swings a book, a loaf or a fishing rod at the air. */
    private static final java.util.Set<String> STROKES = java.util.Set.of("smith", "farmer", "gardener", "sweeper", "butcher");
    /** How long a wave takes, up and down again. */
    public static final int WAVING = 34;

    private Persona who = new Persona("", "Someone", "cheerful", "resident", "", false);
    /** The place in the town's list this person fills, or empty for one who only stands about. */
    public String slot = "";
    /** Which {@link Folks#EDITION} of the city's people made them. */
    public int edition;
    public BlockPos home = BlockPos.ZERO, work = BlockPos.ZERO;

    private final Deque<BlockPos> route = new ArrayDeque<>();
    private String plan = "";
    private BlockPos goal;
    private int late, misses, bubbleLeft, waveLeft, restock = -1;
    private BlockPos stoodAt;
    /** Everyone who has this person's page open, and how many more ticks each of them is waited for. Several can talk at once. */
    private final Map<ServerPlayer, Integer> talkers = new java.util.LinkedHashMap<>();
    /** The one who was answered last. */
    private ServerPlayer facing;
    private long greetAt;
    private List<String> script = List.of();
    private Citizen partner;
    private int step;
    private static final Map<UUID, Long> GREETED = new HashMap<>();

    public Citizen(EntityType<? extends Citizen> type, Level level) { super(type, level); getNavigation().setCanOpenDoors(true); }
    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, .23).add(Attributes.STEP_HEIGHT, 1).add(Attributes.FOLLOW_RANGE, 32);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(LOOK, 0); b.define(GENES, 0); b.define(ACT, STAND); b.define(BUBBLE, ""); b.define(MADE, ""); b.define(KIN, ""); b.define(MARKS, ""); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6, .05f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---- who they are ----

    public Persona who() { return who; }
    public int look() { return entityData.get(LOOK); }
    public int genes() { return entityData.get(GENES); }
    public void genes(int genes) { entityData.set(GENES, genes); }
    /** Look and genes in one: what their skin is painted from. */
    public long face() { return look() & 0xffffffffL | (long) genes() << 32; }
    public int act() { return entityData.get(ACT); }
    /** For the picture run: how long they have been trying to reach the next corner, in ticks. */
    public int late() { return route.isEmpty() ? 0 : late + misses * 1000; }
    public String busy() { return (talking() ? "talk " : "") + (partner != null ? "gossip " : "") + act(); }
    public String way() { return plan + (route.isEmpty() ? "" : ">" + route.peek().toShortString().replace(" ", "")); }
    public String bubble() { return entityData.get(BUBBLE); }
    /** On a player's screen: when they last changed what they do, and when they last said something, in their own ticks. */
    public int actAt = -1000, spokeAt = -1000;
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACT.equals(key)) actAt = tickCount;
        if (BUBBLE.equals(key) && !bubble().isEmpty()) spokeAt = tickCount;
    }
    private void act(int a) { if (act() != a) entityData.set(ACT, a); }

    /** Makes them this person. {@code size} is their height next to a grown human. */
    public void become(Persona p, Look look, double size, boolean named) {
        who = p;
        entityData.set(LOOK, look.pack());
        getAttribute(Attributes.SCALE).setBaseValue(size);
        setCustomName(Component.literal(named ? p.name() + ", " + p.title() : p.name()));
        setCustomNameVisible(named);
        setPersistenceRequired();
        String holds = p.story() == null ? "" : p.story().holds();
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(!holds.isEmpty() ? Lines.item(holds) : switch (p.role()) {
            case "guard", "royalguard" -> Items.IRON_SPEAR; case "woodcutter" -> Items.IRON_AXE; case "quarrier", "miner" -> Items.IRON_PICKAXE; case "builder" -> Items.IRON_SHOVEL; case "trader" -> Items.WRITABLE_BOOK; case "engineer" -> Items.SPYGLASS; case "mage" -> Items.BLAZE_ROD; case "captain" -> Items.IRON_SWORD; case "smith" -> Items.MACE; case "farmer" -> Items.IRON_HOE; case "sailor" -> Items.FISHING_ROD;
            case "gardener" -> Items.SHEARS; case "sweeper" -> Items.BRUSH; case "baker" -> Items.BREAD; case "archivist", "bookseller", "courtmage" -> Items.BOOK; case "registrar", "seneschal" -> Items.WRITABLE_BOOK;
            case "trainer" -> Items.BOW; case "butcher" -> Items.IRON_AXE; case "florist" -> Items.POPPY; case "innkeeper", "cook" -> Items.BOWL; case "miller" -> Items.WHEAT; case "mason" -> Items.BRICK; case "wheelwright", "boatwright", "shipwright" -> Items.IRON_AXE; case "glassblower" -> Items.GLASS_BOTTLE; case "ropemaker" -> Items.LEAD; case "chandler" -> Items.COMPASS; case "broker" -> Items.MAP; case "lightkeeper" -> Items.LANTERN; case "teacher" -> Items.BOOK; case "wagoner" -> Items.LEAD; case "seedkeeper" -> Items.WHEAT_SEEDS; case "apothecary" -> Items.GLASS_BOTTLE; case "carpenter" -> Items.STICK; case "nailer" -> Items.IRON_NUGGET; case "leatherworker" -> Items.LEATHER; case "grinder" -> Items.FLINT; case "founder" -> Items.IRON_INGOT; case "collier" -> Items.CHARCOAL; case "coppersmith" -> Items.COPPER_INGOT; case "finisher" -> Items.BRUSH; default -> Items.AIR; }));
        getOffers().clear();   // another trade, another shelf
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }
    public String made() { return entityData.get(MADE); }
    /** Makes them a character from the admin panel. {@code version} goes up when they are changed there. */
    void play(String id, String name, String title, int look, double size, ItemStack hand, int version) {
        who = new Persona("made_" + id, name, "cheerful", "resident", "", false); edition = version;
        entityData.set(MADE, id); entityData.set(LOOK, look);
        getAttribute(Attributes.SCALE).setBaseValue(size);
        setCustomName(Component.literal(title.isEmpty() ? name : name + ", " + title)); setCustomNameVisible(true);
        setPersistenceRequired(); setItemSlot(EquipmentSlot.MAINHAND, hand); setDropChance(EquipmentSlot.MAINHAND, 0);
    }
    public String kin() { return entityData.get(KIN); }
    public String marks() { return entityData.get(MARKS); }
    /** Makes them somebody's relative. What they do all day is decided by {@link Relatives#rules}. */
    public void relate(int id, String name, String temper, boolean child, String partner, int look, int genes, double size, String marks) {
        who = new Persona("kin_" + id, name, temper, child ? "child" : "resident", partner, false); slot = "";
        entityData.set(KIN, "" + id); entityData.set(LOOK, look); genes(genes); entityData.set(MARKS, marks);
        getAttribute(Attributes.SCALE).setBaseValue(size);
        setCustomName(Component.literal(who.first())); setCustomNameVisible(true); setPersistenceRequired(); setDropChance(EquipmentSlot.MAINHAND, 0);
    }
    /** Gets up, out of a bed or a chair. */
    public void up() { if (isSleeping() || act() == SIT) stand(); }
    /** Goes to a bed close by, or sits down on a chair. */
    public void rest(ServerLevel l) { if (!isSleeping() && act() != SIT && !bed(l)) seat(l); }
    /** Walks about near this place. */
    public void roam(ServerLevel l, BlockPos around, int reach, double speed) { goal = around; stroll(l, reach, speed); }
    /** Sinks to the ground, and stays there until {@link #up}. */
    public void sink() { stoodAt = blockPosition(); getNavigation().stop(); act(SIT); }

    /** What a made character does all day: stands where they were put, and calls out to whoever comes near. */
    private void stand(ServerLevel l, String call) {
        if (call.isEmpty() || bubbleLeft > 0 || l.getGameTime() < greetAt || !(l.getNearestPlayer(this, 7) instanceof ServerPlayer p) || p.isSpectator()) return;
        greetAt = l.getGameTime() + 400; say(who.say(call, Talk.you(p)), 90); getLookControl().setLookAt(p, 60, 30);
    }
    /** Looks again where to be: the town calls when somebody's work or home has moved. */
    public void recall() { plan = ""; }
    /** One stroke of work at this place, for a town that builds. */
    public void strike(BlockPos at) { getLookControl().setLookAt(net.minecraft.world.phys.Vec3.atCenterOf(at)); swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true); }
    public void tell(String line) { if (!talking()) say(line, 70); }
    /** What they do in a practice fight, see {@link eternia.combat.Spar}. */
    public void spar(int act) { if (isSleeping() || act() == SIT) stand(); partner = null; route.clear(); act(act); }
    /** Words over their head, whatever they are doing. */
    public void call(String line, int ticks) { say(line, ticks); }
    boolean roams() { return ROAMS.contains(who.role()); }
    boolean sells() { return Lines.at("roles", who.role()) != null && !Lines.strings(Lines.role(who), "trades").isEmpty(); }

    @Override protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putString("key", who.key()); out.putString("name", who.name()); out.putString("temper", who.temper()); out.putString("role", who.role()); out.putString("kin", who.kin());
        out.putString("slot", slot); out.putInt("look", look()); out.putInt("genes", genes()); out.store("home", BlockPos.CODEC, home); out.store("work", BlockPos.CODEC, work); out.putInt("restock", restock); out.putInt("edition", edition); out.putString("made", made()); out.putString("relative", kin()); out.putString("marks", marks());
    }
    @Override protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        who = new Persona(in.getStringOr("key", getStringUUID()), in.getStringOr("name", "Someone"), in.getStringOr("temper", "cheerful"), in.getStringOr("role", "resident"), in.getStringOr("kin", ""), false);
        slot = in.getStringOr("slot", ""); entityData.set(LOOK, in.getIntOr("look", 0)); genes(in.getIntOr("genes", 0));
        home = in.read("home", BlockPos.CODEC).orElse(blockPosition()); work = in.read("work", BlockPos.CODEC).orElse(blockPosition()); restock = in.getIntOr("restock", -1); edition = in.getIntOr("edition", 0); entityData.set(MADE, in.getStringOr("made", "")); entityData.set(KIN, in.getStringOr("relative", "")); entityData.set(MARKS, in.getStringOr("marks", ""));
        setNoGravity(false);
    }

    // ---- their day ----

    @Override protected void customServerAiStep(ServerLevel l) {
        super.customServerAiStep(l);
        if (bubbleLeft > 0 && --bubbleLeft == 0) entityData.set(BUBBLE, "");
        if (waveLeft > 0 && --waveLeft == 0 && act() == WAVE) act(STAND);
        if (eternia.combat.Spar.tick(this)) { eternia.combat.Spar.settle(this); return; }
        if (talking()) { attend(); return; }
        if (!made().isEmpty()) { if ((tickCount + getId()) % 20 == 0 && MadeFolk.check(l, this) instanceof String call) stand(l, call); return; }
        if (!kin().isEmpty()) { Relatives.rules.tick(l, this, (tickCount + getId()) % 20 == 0); return; }
        if (isTrading()) { getNavigation().stop(); getLookControl().setLookAt(getTradingPlayer(), 30, 30); return; }
        if (!route.isEmpty() && tickCount % 5 == 0) walk(l);
        if ((tickCount + getId()) % 20 == 0) think(l);
    }

    private void attend() {
        getNavigation().stop();
        talkers.replaceAll((p, left) -> left - 1);
        talkers.entrySet().removeIf(t -> t.getKey().isRemoved() || !t.getKey().isAlive() || t.getKey().level() != level() || t.getKey().distanceToSqr(this) > 49 || t.getValue() <= 0);
        if (!talking()) { facing = null; if (act() == CHAT) act(STAND); return; }
        if (!talkers.containsKey(facing)) facing = talkers.keySet().iterator().next();
        if (act() != SIT && !isSleeping()) { act(CHAT); getLookControl().setLookAt(facing, 30, 30); }
    }
    public boolean talking() { return !talkers.isEmpty(); }
    void talkTo(ServerPlayer p) { talkers.put(p, 1200); facing = p; script = List.of(); entityData.set(BUBBLE, ""); }
    void goodbye(ServerPlayer p) { if (talkers.remove(p) != null && !talking() && act() != SIT && act() < eternia.combat.Spar.READY && !isSleeping()) { if (Bonds.level(p, who.key()) > 0) { act(WAVE); waveLeft = WAVING; } else act(STAND); } }

    /** What they are doing at this hour. The offset keeps the whole street from moving at once. */
    static String plan(String role, long clock, int offset, boolean rain) {
        if (!ROAMS.contains(role)) return "work";
        int t = (int) Math.floorMod(clock + offset, 24000L);
        if (role.equals("child")) return t < 1200 || t > 11800 ? "home" : rain ? "home" : "play";
        if (role.equals("ragged")) return t > 13500 ? "home" : t < 7000 ? "market" : "plaza";
        if (t < 1000 || t > 14500) return "home";
        if (t < 5500) return "work";
        if (t < 7000) return "market";
        if (t < 10500) return "work";
        return rain ? "inn" : "leisure";
    }

    private void think(ServerLevel l) {
        if (town == null || slot.isEmpty()) { idle(l, "work"); greet(l); return; }   // someone of an old city: stays at their place
        if ((tickCount + getId()) % 100 < 20 && !town.keeps(l, this)) { discard(); return; }
        int offset = Math.floorMod(who.key().hashCode(), 1600) - 800;
        long clock = l.getOverworldClockTime();
        int turn = (int) (clock / 24000) + (who.role().equals("guard") ? (int) (clock / 1500) : 0);
        String now = plan(who.role(), clock, offset, l.isRaining());
        if (who.role().equals("guard") && slot.contains("patrol")) now = "patrol";
        if (now.equals("leisure")) now = Persona.LEISURE[Math.floorMod(who.key().hashCode() / 7 + turn, Persona.LEISURE.length)];
        if (!(now + turn).equals(plan) || goal == null) {
            var to = town.place(l, this, now, turn);
            plan = now + turn;
            if (to != null && !to.equals(goal)) { 
                boolean there = !roams() && distanceToSqr(to.getX() + .5, to.getY(), to.getZ() + .5) < 81;   // just woken up at their place
                goal = to; stand(); route.clear(); late = misses = 0;
                if (!there) route.addAll(town.route(l, blockPosition(), to));
            }
            if (goal == null) goal = blockPosition();
        }
        boolean lonely = l.getNearestPlayer(this, FAR) == null;
        if (!route.isEmpty() || distanceToSqr(goal.getX() + .5, goal.getY(), goal.getZ() + .5) > 100 && act() != SIT && !isSleeping()) {
            if (lonely) { if (eternia.world.Loaded.column(l, goal)) { put(goal); route.clear(); } }
            else if (route.isEmpty()) route.addAll(town.route(l, blockPosition(), goal));
            greet(l);
            return;
        }
        if (!lonely) greet(l);
        if (!lonely || now.equals("home")) idle(l, now);
    }

    private void walk(ServerLevel l) {
        var next = route.peek();
        double dx = next.getX() + .5 - getX(), dz = next.getZ() + .5 - getZ();
        if (dx * dx + dz * dz < (route.size() > 1 ? 5 : 1.6) && Math.abs(next.getY() - getY()) < 3) { route.poll(); late = 0; getNavigation().stop(); if (route.isEmpty()) return; next = route.peek(); }
        late += 5;
        if (late % 80 == 0) getNavigation().stop();   // look for another way round
        if (late > 120 && route.size() == 1 && dx * dx + dz * dz < 9 && Math.abs(next.getY() - getY()) < 2) { route.clear(); late = 0; getNavigation().stop(); return; }   // close enough: someone else stands there
        if (late > 300) {   // something is in the way
            late = 0; misses++;
            if (misses > 1 || l.getNearestPlayer(this, 12) == null) { if (eternia.world.Loaded.column(l, next)) put(next); misses = 0; }
            else getNavigation().stop();
        }
        if (getNavigation().isDone() && eternia.world.Loaded.column(l, next)) getNavigation().moveTo(next.getX() + .5, next.getY(), next.getZ() + .5, who.role().equals("child") ? RUN : WALK);
    }
    private void put(BlockPos p) { stand(); snapTo(p.getX() + .5, p.getY(), p.getZ() + .5, getYRot(), 0); getNavigation().stop(); }

    /** Gets up from a seat or a bed. */
    private void stand() {
        if (isSleeping()) stopSleeping();
        if (act() == SIT) { setNoGravity(false); if (stoodAt != null) snapTo(stoodAt.getX() + .5, stoodAt.getY(), stoodAt.getZ() + .5, getYRot(), 0); }
        stoodAt = null;
        act(STAND);
    }

    // ---- once they are there ----

    private void idle(ServerLevel l, String now) {
        if (partner != null) { converse(l); return; }
        if (isSleeping()) return;
        var r = getRandom();
        switch (now) {
            case "home" -> { if (l.isDarkOutside() && !bed(l) && act() != SIT) seat(l); }
            case "inn", "theatre", "garden" -> { if (act() != SIT && !seat(l) && r.nextInt(6) == 0) stroll(l, 4, WALK); }
            case "play" -> {
                stroll(l, 7, RUN);
                if (r.nextInt(12) == 0) say(Lines.pick(who.lines("work"), r), 50);
                return;
            }
            case "work" -> {
                if (who.role().equals("monarch") && (act() == SIT || seat(l, s -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().equals("royal_throne"), BlockPos.betweenClosed(work.offset(-6, -1, -8), work.offset(6, 6, 8))))) { if (r.nextInt(30) == 0) say(Lines.pick(who.lines("work"), r), 70); break; }
                if (roams() ? r.nextInt(4) == 0 : r.nextInt(14) == 0) stroll(l, roams() ? 5 : 2, WALK);
                if (r.nextInt(5) == 0 && STROKES.contains(who.role()) && getNavigation().isDone() && !getMainHandItem().isEmpty()) {
                    swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
                    if (who.role().equals("smith")) { playSound(SoundEvents.ANVIL_LAND, .15f, 1.4f + r.nextFloat() * .3f); }
                }
                if (r.nextInt(45) == 0) say(Lines.pick(who.lines("work"), r), 70);
            }
            default -> { if (r.nextInt(5) == 0) stroll(l, 7, WALK); }
        }
        if (r.nextInt(18) == 0) gossip(l);
    }
    private void stroll(ServerLevel l, int reach, double speed) {
        if (act() == SIT || !getNavigation().isDone()) return;
        var at = goal == null ? work : goal;
        var to = clear(l, at.offset(getRandom().nextInt(reach * 2 + 1) - reach, 0, getRandom().nextInt(reach * 2 + 1) - reach));
        if (to != null) getNavigation().moveTo(to.getX() + .5, to.getY(), to.getZ() + .5, speed);
    }
    /** The spot itself, or one a step higher or lower, with ground below (no table or counter) and room to stand; or null. */
    public static BlockPos clear(ServerLevel l, BlockPos p) {
        for (int dy : new int[] {0, 1, -1}) {
            var q = p.above(dy);
            if (l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getFluidState(q).isEmpty() && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty() && !l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty()
                && !eternia.building.Building.furniture(l.getBlockState(q.below()), l, q.below())) return q;
        }
        return null;
    }
    private static boolean seat(BlockState s) {
        if (s.getBlock() instanceof StairBlock) return s.getValue(BlockStateProperties.HALF) == Half.BOTTOM;
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        return id.endsWith("settee") || id.endsWith("bench") || id.endsWith("stool") || id.endsWith("chair");
    }
    private boolean seat(ServerLevel l) {
        var r = getRandom(); var near = new java.util.ArrayList<BlockPos>();
        for (int i = 0; i < 24; i++) near.add(blockPosition().offset(r.nextInt(9) - 4, r.nextInt(3) - 1, r.nextInt(9) - 4));
        return seat(l, Citizen::seat, near);
    }
    /** Sits down on the first of these places that is a free seat of this kind. */
    private boolean seat(ServerLevel l, java.util.function.Predicate<BlockState> kind, Iterable<BlockPos> places) {
        for (var place : places) {
            var q = place.immutable();
            var s = l.getBlockState(q);
            if (!kind.test(s) || !l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty() || !l.getEntitiesOfClass(Citizen.class, new net.minecraft.world.phys.AABB(q), c -> c != this).isEmpty()) continue;
            stoodAt = blockPosition();
            getNavigation().stop(); setNoGravity(true); setDeltaMovement(0, 0, 0);
            var face = s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.getValue(BlockStateProperties.HORIZONTAL_FACING) : net.minecraft.core.Direction.SOUTH;
            if (s.getBlock() instanceof StairBlock || s.is(eternia.building.Building.block("ivory_settee"))) face = face.getOpposite();
            snapTo(q.getX() + .5, q.getY() + .5, q.getZ() + .5, face.toYRot(), 0);
            setYBodyRot(face.toYRot()); setYHeadRot(face.toYRot());
            act(SIT);
            return true;
        }
        return false;
    }
    private boolean bed(ServerLevel l) {
        for (var q : BlockPos.betweenClosed(blockPosition().offset(-8, -1, -8), blockPosition().offset(8, 5, 8))) {
            var s = l.getBlockState(q);
            if (s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD && !s.getValue(BedBlock.OCCUPIED)) { stand(); getNavigation().stop(); return startSleeping(q.immutable()); }
        }
        return false;
    }
    /** Sitting people hang where the seat holds them. */
    @Override public boolean isPushable() { return made().isEmpty() && act() != SIT && super.isPushable(); }
    @Override public void travel(net.minecraft.world.phys.Vec3 v) { if (act() == SIT) setDeltaMovement(0, 0, 0); else super.travel(v); }

    // ---- talk ----

    void say(String line, int ticks) { entityData.set(BUBBLE, line.replaceAll("\\*\\*|\\{[+-]|}", "")); bubbleLeft = ticks; }

    /** A few words with whoever stands close, when a player is there to hear them. */
    private void gossip(ServerLevel l) {
        if (l.getNearestPlayer(this, 18) == null) return;
        for (var c : l.getEntitiesOfClass(Citizen.class, getBoundingBox().inflate(4, 1, 4), c -> c != this && c.made().isEmpty() && c.kin().isEmpty() && c.act() < eternia.combat.Spar.READY && c.partner == null && !c.talking() && c.route.isEmpty() && !c.isSleeping() && !c.isTrading())) {
            var all = Lines.lists("exchanges", who.city());
            script = all.get(getRandom().nextInt(all.size())); step = 0; partner = c; c.partner = this; c.script = List.of(); c.step = 0;
            converse(l);
            return;
        }
    }
    private void converse(ServerLevel l) {
        if (partner.isRemoved() || partner.partner != this || partner.talking() || distanceToSqr(partner) > 64 || ++step > 30) { var p = partner; partner = null; if (p.partner == this) p.partner = null; if (act() == CHAT) act(STAND); return; }
        getNavigation().stop();
        getLookControl().setLookAt(partner, 30, 30);
        if (script.isEmpty()) return;   // the other one leads
        int line = (step - 1) / 3;
        if (line >= script.size()) { step = 99; return; }
        if ((step - 1) % 3 != 0) return;
        var speaker = line % 2 == 0 ? this : partner;
        speaker.say(script.get(line), 58);
        if (speaker.act() != SIT) speaker.act(CHAT);
        var other = speaker == this ? partner : this;
        if (other.act() == CHAT) other.act(STAND);
    }

    /** Notices a player walking by: what they are, how they look, or that they are a friend. */
    private void greet(ServerLevel l) {
        long now = l.getGameTime();
        if (now < greetAt || bubbleLeft > 0 || isSleeping() || !(l.getNearestPlayer(this, 6) instanceof ServerPlayer p) || p.isSpectator() || p.isInvisible() || !hasLineOfSight(p)) return;
        if (GREETED.getOrDefault(p.getUUID(), 0L) > now) return;
        GREETED.put(p.getUUID(), now + 90);
        greetAt = now + 1200 + getRandom().nextInt(1200);
        say(Talk.notice(p, this), 80);
        if (Bonds.level(p, who.key()) > 0 && route.isEmpty() && act() == STAND) { act(WAVE); waveLeft = WAVING; getLookControl().setLookAt(p, 60, 30); }
    }
    static void forget(UUID p) { GREETED.remove(p); }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || act() >= eternia.combat.Spar.READY && eternia.combat.Clash.practising(player)) return InteractionResult.PASS;   // in a practice fight the button raises the guard. Everybody else can still talk to them
        if (player instanceof ServerPlayer p) Talk.open(p, this);
        return InteractionResult.SUCCESS;
    }

    // ---- trade and the rest of a body ----

    /** Another player at the counter, or null. Opening the shelves for a second one would shut them for both. */
    Player serving(ServerPlayer than) { return isTrading() && getTradingPlayer() != than ? getTradingPlayer() : null; }
    /** Shelves fill up again every morning, and friends pay less. */
    void trade(ServerPlayer p) {
        if (serving(p) != null) return;
        int day = (int) Bonds.today(p);
        var all = getOffers();
        if (all.isEmpty()) all.addAll(Lines.trades(Lines.role(who)));
        if (restock != day) { restock = day; all.forEach(MerchantOffer::resetUses); }
        int level = Bonds.level(p, who.key());
        for (var o : all) { o.resetSpecialPriceDiff(); if (level >= 2 && o.getBaseCostA().getCount() > 2) o.addToSpecialPriceDiff(-Math.max(1, Math.round(o.getBaseCostA().getCount() * (level >= 3 ? .2f : .1f)))); }
        talkers.remove(p);
        setTradingPlayer(p);
        openTradingScreen(p, Component.literal(who.name()), 1);
    }
    @Override protected void updateTrades(ServerLevel l) { }
    @Override protected void rewardTradeXp(MerchantOffer o) { }
    @Override public boolean showProgressBar() { return false; }
    @Override public AgeableMob getBreedOffspring(ServerLevel l, AgeableMob partner) { return null; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PLAYER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
    /** Nobody can be harmed in Veyr, but a slap is remembered. */
    @Override public boolean hurtServer(ServerLevel l, DamageSource s, float damage) {
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(l, s, damage);
        if (!kin().isEmpty() && Relatives.rules.fights(this, s)) return super.hurtServer(l, s, damage);
        return false;
    }
    void slapped(ServerPlayer p) {
        if (!kin().isEmpty() || bubbleLeft > 40 || act() >= eternia.combat.Spar.READY) return;
        if (isSleeping()) stand();
        say(getRandom().nextBoolean() ? "Hey! What was that for?!" : "Guards! GUARDS!", 60);
        if (!p.isCreative() && Bonds.points(p, who.key()) > 0) Bonds.add(p, who.key(), -2);
    }
}
