package eternia.forage;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.*;

/**
 * In-world foraging (GOD/Noxys, 22 Dec): the same hands-on feel as crystal mining, no screen. Right-click a ripe plant
 * with an empty hand and its pickable parts glow on the plant itself. Aim at one and right-click to pick it; each one
 * breathes brighter and dimmer, and picking it at its brightest is a clean pick with a chance of a bonus. Grabbing at
 * empty air disturbs the plant: three fumbles and the rest drop off unpicked. Picked items pop out toward the player.
 * Plants come from /eternia/registry/forage.json, so Eternia's own plants are data only.
 */
public final class Foraging {
    private Foraging() {}

    record Yield(String item, int min, int max) {}
    record Plant(String id, List<String> blocks, String ready, int spots, int glow, List<Yield> yields, String bonus, double bonusChance, String after, boolean prickly) {}
    static final List<Plant> PLANTS = new ArrayList<>();

    static final class Session {
        final BlockPos pos; final Plant plant; final float[] spots; final ServerLevel level; final List<ItemStack> pending = new ArrayList<>(); int picked, misses, gathered; long started, last;
        Session(ServerLevel level, BlockPos pos, Plant plant, float[] spots, long now) { this.level=level; this.pos = pos; this.plant = plant; this.spots = spots; this.started = now; }
        int count() { return spots.length / 4; }
        boolean done() { return Integer.bitCount(picked) >= count(); }
        boolean nativeFlora() { return plant.after().equals("age=0") && plant.blocks().getFirst().startsWith("eternia:"); }
    }
    static final Map<UUID, Session> SESSIONS = new HashMap<>();
    static final int FUMBLES = 3;
    static final double PICK_RADIUS = .13, REACH = 5;

    public static void register(IEventBus bus) {
        load();
        bus.addListener(Foraging::network);
        NeoForge.EVENT_BUS.addListener(Foraging::click);
        NeoForge.EVENT_BUS.addListener(Foraging::tick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> SESSIONS.remove(e.getEntity().getUUID()));
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) ForageClient.install();
    }

    static void network(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToClient(ForageState.TYPE, ForageState.CODEC, (m, c) -> ForageClient.receive(m));
    }

    static void load() {
        PLANTS.clear();
        JsonObject root = eternia.word.SpecPowers.readPublic("/eternia/registry/forage.json");
        if (root == null || !root.has("plants")) return;
        for (var el : root.getAsJsonArray("plants")) {
            var o = el.getAsJsonObject();
            List<String> blocks = new ArrayList<>();
            for (var b : o.getAsJsonArray("blocks")) blocks.add(b.getAsString());
            List<Yield> ys = new ArrayList<>();
            for (var y : o.getAsJsonArray("yield")) { var yo = y.getAsJsonObject(); ys.add(new Yield(yo.get("item").getAsString(), yo.get("min").getAsInt(), yo.get("max").getAsInt())); }
            var bonus = o.has("bonus") ? o.getAsJsonObject("bonus") : null;
            PLANTS.add(new Plant(o.get("id").getAsString(), blocks, o.has("ready") ? o.get("ready").getAsString() : "",
                Math.max(1, Math.min(8, o.get("spots").getAsInt())), Integer.parseInt(o.get("glow").getAsString().substring(1), 16), ys,
                bonus == null ? "" : bonus.get("item").getAsString(), bonus == null ? 0 : bonus.get("chance").getAsDouble(),
                o.has("after") ? o.get("after").getAsString() : "keep", o.has("prickly") && o.get("prickly").getAsBoolean()));
        }
    }

    static boolean matches(String spec, BlockState state) {
        if (spec.startsWith("#")) return state.is(TagKey.create(Registries.BLOCK, Identifier.parse(spec.substring(1))));
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString().equals(spec);
    }

    static String value(BlockState state, String prop) {
        Property<?> p = state.getBlock().getStateDefinition().getProperty(prop);
        return p == null ? null : state.getValue(p).toString();
    }

    public static Plant plantFor(BlockState state) {
        for (Plant p : PLANTS) {
            if (p.blocks().stream().noneMatch(b -> matches(b, state))) continue;
            if (!p.ready().isEmpty()) {
                String[] kv = p.ready().split("=");
                if (!kv[1].equals(value(state, kv[0]))) continue;
            }
            return p;
        }
        return null;
    }

    /** Spots spread through the plant's own visible shape, each with its own breathing phase. */
    static float[] spots(ServerLevel level, BlockPos pos, BlockState state, Plant plant) {
        var shape = state.getShape(level, pos);
        var box = shape.isEmpty() ? new net.minecraft.world.phys.AABB(.2, 0, .2, .8, .8, .8) : shape.bounds();
        Random r = new Random(pos.asLong() * 31 + level.getGameTime() / 20);
        float[] out = new float[plant.spots() * 4];
        for (int i = 0; i < plant.spots(); i++) {
            out[i * 4] = (float) (box.minX + (box.maxX - box.minX) * (.15 + .7 * r.nextDouble()));
            out[i * 4 + 1] = (float) (box.minY + (box.maxY - box.minY) * (.3 + .6 * r.nextDouble()));
            out[i * 4 + 2] = (float) (box.minZ + (box.maxZ - box.minZ) * (.15 + .7 * r.nextDouble()));
            out[i * 4 + 3] = (float) (r.nextDouble() * Math.PI * 2);
        }
        return out;
    }

    /** Brightness 0..1 of a spot at a game tick; both sides compute it the same way. */
    public static double ripeness(float phase, long gameTime) {
        return .5 + .5 * Math.sin(gameTime * .12 + phase);
    }

    static void click(RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getHand() != InteractionHand.MAIN_HAND) return;
        ServerLevel level = p.level();
        BlockPos pos = e.getPos();
        Session s = SESSIONS.get(p.getUUID());
        if (s != null && s.level==level && s.pos.equals(pos)) { e.setCanceled(true); pick(p, s); return; }
        if (!p.getMainHandItem().isEmpty()) return;
        BlockState state = level.getBlockState(pos);
        Plant plant = plantFor(state);
        if (plant == null) return;
        e.setCanceled(true);
        if(SESSIONS.entrySet().stream().anyMatch(entry->!entry.getKey().equals(p.getUUID()) && entry.getValue().level==level && entry.getValue().pos.equals(pos))) {
            p.sendOverlayMessage(Component.literal("Someone is already foraging this plant.")); return;
        }
        if(s!=null)end(p,s,s.picked!=0);
        start(p, pos, state, plant);
    }

    public static Session start(ServerPlayer p, BlockPos pos, BlockState state, Plant plant) {
        ServerLevel level = p.level();
        Session s = new Session(level, pos, plant, spots(level, pos, state, plant), level.getGameTime());
        SESSIONS.put(p.getUUID(), s);
        level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_HIT, SoundSource.PLAYERS, .7f, 1.1f);
        send(p, s, true);
        p.sendOverlayMessage(Component.literal("Foraging • pick the glowing parts • brightest = clean pick").withColor(plant.glow()));
        return s;
    }

    /** One grab along the player's own eye ray. Returns the index picked, or -1 for a fumble. */
    public static int pick(ServerPlayer p, Session s) {
        ServerLevel level = p.level();
        long now = level.getGameTime();
        if (now - s.last < 3) return -2;
        s.last = now;
        if (!plantStillThere(level, s)) { end(p, s, false); return -2; }
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
        int best = -1; double bestD = PICK_RADIUS;
        for (int i = 0; i < s.count(); i++) {
            if ((s.picked & 1 << i) != 0) continue;
            Vec3 c = new Vec3(s.pos.getX() + s.spots[i * 4], s.pos.getY() + s.spots[i * 4 + 1], s.pos.getZ() + s.spots[i * 4 + 2]);
            Vec3 to = c.subtract(eye);
            double along = to.dot(look);
            if (along < 0 || along > REACH) continue;
            double d = to.subtract(look.scale(along)).length();
            if (d < bestD) { bestD = d; best = i; }
        }
        if (best < 0) {
            s.misses++;
            level.playSound(null, s.pos, SoundEvents.AZALEA_LEAVES_STEP, SoundSource.PLAYERS, .8f, .7f);
            if (s.plant.prickly()) p.hurtServer(level, level.damageSources().sweetBerryBush(), .5f);
            if (s.misses >= FUMBLES) {
                p.sendOverlayMessage(Component.literal("The plant shook loose • rest lost").withColor(0xd08a6a));
                end(p, s, true);
            } else send(p, s, true);
            return -1;
        }
        s.picked |= 1 << best;
        boolean clean = ripeness(s.spots[best * 4 + 3], now) > .8;
        Vec3 at = new Vec3(s.pos.getX() + s.spots[best * 4], s.pos.getY() + s.spots[best * 4 + 1], s.pos.getZ() + s.spots[best * 4 + 2]);
        BlockState state = level.getBlockState(s.pos);
        for (Yield y : s.plant.yields()) {
            int n = y.min() + level.getRandom().nextInt(Math.max(1, y.max() - y.min() + 1));
            if (n > 0) { var item=stack(y.item(),state,n); if(s.nativeFlora()) s.pending.add(item); else pop(level,p,at,item); }
            s.gathered += n;
        }
        if (clean && !s.plant.bonus().isEmpty() && level.getRandom().nextDouble() < s.plant.bonusChance()) {
            pop(level, p, at, stack(s.plant.bonus(), state, 1)); s.gathered++;
        }
        level.playSound(null, s.pos, clean ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.PLAYERS, .8f, clean ? 1.5f : 1.1f);
        if (s.done()) end(p, s, true); else send(p, s, true);
        return best;
    }

    static boolean plantStillThere(ServerLevel level, Session s) {
        return level==s.level && eternia.world.Loaded.at(level, s.pos) && plantFor(level.getBlockState(s.pos))==s.plant;
    }

    static ItemStack stack(String id, BlockState state, int n) {
        Item item = id.equals("self") ? state.getBlock().asItem() : BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        return new ItemStack(item, n);
    }

    static void pop(ServerLevel level, ServerPlayer p, Vec3 at, ItemStack stack) {
        if (stack.isEmpty()) return;
        var e = new ItemEntity(level, at.x, at.y, at.z, stack);
        Vec3 v = p.getEyePosition().subtract(at).normalize().scale(.22);
        e.setDeltaMovement(v.x, .18, v.z);
        e.setPickUpDelay(4);
        level.addFreshEntity(e);
    }

    /** Ends a session. When the plant was worked (picked out or shaken loose), it takes its after-state. */
    static void end(ServerPlayer p, Session s, boolean worked) {
        SESSIONS.remove(p.getUUID());
        ServerLevel level = s.level;
        if (plantStillThere(level,s) && worked && (Integer.bitCount(s.picked)>0 || s.misses>=FUMBLES)) {
            BlockState state = level.getBlockState(s.pos);
            String after = s.plant.after();
            if (after.equals("remove")) level.destroyBlock(s.pos, false, p);
            else if (after.contains("=")) set(level, s.pos, state, after);
            else if (after.equals("reset_age")) set(level, s.pos, state, "age=0");
            if(s.nativeFlora() && level!=null && !plantStillThere(level,s))
                for(ItemStack item:s.pending)pop(level,p,Vec3.atCenterOf(s.pos),item);
        }
        PacketDistributor.sendToPlayer(p, new ForageState(s.pos.asLong(), s.plant.glow(), s.spots, s.picked, s.misses, false, s.gathered));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void set(ServerLevel level, BlockPos pos, BlockState state, String kv) {
        String[] a = kv.split("=");
        Property p = state.getBlock().getStateDefinition().getProperty(a[0]);
        if (p == null) return;
        var v = p.getValue(a[1]);
        if (v.isPresent()) level.setBlockAndUpdate(pos, state.setValue(p, (Comparable) v.get()));
    }

    static void send(ServerPlayer p, Session s, boolean active) {
        PacketDistributor.sendToPlayer(p, new ForageState(s.pos.asLong(), s.plant.glow(), s.spots, s.picked, s.misses, active, s.gathered));
    }

    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        Session s = SESSIONS.get(p.getUUID());
        if (s == null) return;
        ServerLevel level = p.level();
        if (!s.pos.closerToCenterThan(p.position(), 6) || level.getGameTime() - s.started > 20 * 60 || !plantStillThere(level, s)) end(p, s, false);
    }

    /** Real aimed harvest of a native plant, including abandonment and a repeated end/reload-state check. */
    public static void testNative(ServerPlayer p,BlockPos pos){
        var level=p.level();var mature=level.getBlockState(pos);
        var plant=plantFor(mature);
        if(plant==null||!plant.after().equals("age=0"))throw new IllegalStateException("Native forage not registered: "+mature);
        var bounds=new net.minecraft.world.phys.AABB(pos).inflate(3);
        var item=mature.getBlock().asItem();
        java.util.function.Supplier<java.util.List<ItemEntity>> drops=()->level.getEntitiesOfClass(ItemEntity.class,bounds,e->e.getItem().is(item));
        int initial=drops.get().size();
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        for(boolean complete:new boolean[]{false,true}){
            Session s=start(p,pos,mature,plant);
            for(int i=0;i<(complete?s.count():1);i++){
                int spot=0;while((s.picked&(1<<spot))!=0)spot++;
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                    new Vec3(pos.getX()+s.spots[spot*4],pos.getY()+s.spots[spot*4+1],pos.getZ()+s.spots[spot*4+2]));
                s.last=-100;
                if(pick(p,s)<0)throw new IllegalStateException("Could not pick native "+plant.id());
            }
            if(!complete){
                end(p,s,false);
                if(drops.get().size()!=initial||!level.getBlockState(pos).equals(mature))throw new IllegalStateException("Abandoned native harvest paid out "+plant.id());
            }else{
                if(drops.get().size()!=initial+s.count()||plantFor(level.getBlockState(pos))!=null)
                    throw new IllegalStateException("Native harvest failed to reset once "+plant.id());
                // Serializing the actual reset block state is what a saved chunk persists; no session owns a payout now.
                var ops=level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
                var codec=net.minecraft.world.level.block.state.BlockState.CODEC;
                var reset=codec.parse(ops,codec.encodeStart(ops,level.getBlockState(pos)).getOrThrow()).getOrThrow();
                level.setBlockAndUpdate(pos,reset);end(p,s,true);
                if(drops.get().size()!=initial+s.count()||plantFor(reset)!=null)throw new IllegalStateException("Native harvest paid twice "+plant.id());
                drops.get().forEach(ItemEntity::discard);
            }
        }
    }

    /** Smoke test: a ripe berry bush, one aimed pick at a spot and one grab at air. */
    public static String test(ServerPlayer p) {
        ServerLevel level = p.level();
        BlockPos pos = BlockPos.containing(p.position()).relative(net.minecraft.core.Direction.fromYRot(p.getYRot()), 2);
        level.setBlockAndUpdate(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        BlockState bush = Blocks.SWEET_BERRY_BUSH.defaultBlockState();
        set(level, pos, bush, "age=3");
        bush = level.getBlockState(pos);
        Plant plant = plantFor(bush);
        if (plant == null) return "forage: no plant for ripe berry bush (" + PLANTS.size() + " plants loaded)";
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Session s = start(p, pos, bush, plant);
        StringBuilder b = new StringBuilder("forage: " + PLANTS.size() + " plants, " + plant.id() + " " + s.count() + " spots;");
        Vec3 c = new Vec3(pos.getX() + s.spots[0], pos.getY() + s.spots[1], pos.getZ() + s.spots[2]);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c);
        s.last = -100;
        int got = pick(p, s);
        b.append(" aimed pick -> ").append(got).append(", gathered ").append(s.gathered);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, p.getEyePosition().add(0, 5, 0));
        s.last = -100;
        int miss = pick(p, s);
        b.append("; grab at air -> ").append(miss == -1 ? "fumble " + s.misses + "/" + FUMBLES : "unexpected " + miss);
        return b.toString();
    }
}
