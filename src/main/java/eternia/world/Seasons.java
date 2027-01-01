package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Random;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Living World, first slice (#22; GOD/Noxys, 23 Dec: "snow build up and seasons and water level rises... i want to
 * feel like the world is alive and moving and breathing").
 *
 * The overworld runs a four-season calendar on the real-world clock: each season lasts DAYS real days (GOD/Noxys,
 * 23 Dec: "i want winter to last 7 real life days on the server"), whether or not anyone is online. Each place has an effective temperature: its biome, its height and the
 * season. Around players, the world is sampled a few columns a tick (never whole chunks, never unloaded ones):
 * - cold and precipitating: snow piles up layer by layer (deeper the colder it is) and still water freezes;
 * - warm: snow melts back a layer at a time and ice that the cold made thaws;
 * - long rain: ponds and rivers swell by filling dips next to them, and dry weather lets them recede again;
 * - crops rest in winter and grow faster in spring;
 * - natural forests slowly reseed open grass beside them.
 * Only natural ground is touched: nothing is placed on or next to built blocks, and water and ice that Eternia added
 * are remembered so recession and thaw take back only those. Every rate is provisional (delegated to Claude).
 */
public final class Seasons {
    private Seasons() {}

    public enum Season { SPRING, SUMMER, AUTUMN, WINTER }
    /** Real days in each season (GOD/Noxys). A year is four seasons: 28 real days. */
    public static final int DAYS = 7;
    static final long REAL_DAY = 24L * 3600 * 1000;
    /** Temperature change per season: winter makes temperate plains snowy, deserts never freeze. */
    static final float[] OFFSET = {0f, .25f, -.2f, -.72f};
    static final float FREEZE = .15f;
    /** Columns sampled per player per tick, and how far out. */
    static final int SAMPLES = 3, RANGE = 56;
    static final Random RNG = new Random();

    /** Saved state: calendar offset (for admin and tests), rain streak, and the blocks Eternia itself added. */
    public static final class State extends SavedData {
        static final SavedDataType<State> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "living_world"), State::new,
            CompoundTag.CODEC.xmap(State::load, State::save), null);
        long offsetDays, epoch, turned, climateEnd, lastSeason = Long.MIN_VALUE; int wetTicks;
        String climate = ""; public boolean disasters = true, skillWeather = true, wreckBuilds = false, powers = true;
        final java.util.LinkedHashMap<Long, SoilMoisture.Cell> soil = new java.util.LinkedHashMap<>();
        final java.util.List<Volcanoes.Site> volcanoes = new java.util.ArrayList<>();
        final java.util.List<Influences.Influence> influences = new java.util.ArrayList<>();
        final java.util.Set<Long> eroded = new java.util.LinkedHashSet<>();
        final java.util.Set<Long> flood = new java.util.LinkedHashSet<>(), ice = new java.util.HashSet<>(), dried = new java.util.LinkedHashSet<>();
        static State load(CompoundTag t) {
            State s = new State();
            s.offsetDays = t.getLongOr("offset", 0); s.epoch = t.getLongOr("epoch", 0); s.wetTicks = t.getIntOr("wet", 0);
            s.climate = t.getStringOr("climate", ""); s.climateEnd = t.getLongOr("climateEnd", 0); s.disasters = t.getBooleanOr("disasters", true); s.skillWeather = t.getBooleanOr("skillWeather", true);
            s.lastSeason = t.getLongOr("lastSeason", Long.MIN_VALUE);
            for (long l : t.getLongArray("eroded").orElse(new long[0])) if(s.eroded.size()<8192) s.eroded.add(l);
            for (long l : t.getLongArray("dried").orElse(new long[0])) s.dried.add(l);
            s.wreckBuilds = t.getBooleanOr("wreckBuilds", false); s.powers = t.getBooleanOr("powers", true); s.turned = t.getLongOr("turned", 0); Volcanoes.load(t.getListOrEmpty("volcanoes"), s.volcanoes);
            Influences.load(t.getListOrEmpty("influences"), s.influences);
            SoilMoisture.load(t.getListOrEmpty("soil"), s.soil);
            for (long l : t.getLongArray("flood").orElse(new long[0])) s.flood.add(l);
            for (long l : t.getLongArray("ice").orElse(new long[0])) s.ice.add(l);
            return s;
        }
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putLong("offset", offsetDays); t.putLong("epoch", epoch); t.putInt("wet", wetTicks);
            t.putString("climate", climate); t.putLong("climateEnd", climateEnd); t.putBoolean("disasters", disasters); t.putBoolean("skillWeather", skillWeather); t.putLong("lastSeason", lastSeason);
            t.putLongArray("eroded",eroded.stream().mapToLong(Long::longValue).toArray());
            t.putLongArray("dried", dried.stream().mapToLong(Long::longValue).toArray());
            t.putBoolean("wreckBuilds", wreckBuilds); t.putBoolean("powers", powers); t.putLong("turned", turned); t.put("volcanoes", Volcanoes.save(volcanoes));
            t.put("influences", Influences.save(influences));
            t.put("soil", SoilMoisture.save(soil));
            t.putLongArray("flood", flood.stream().mapToLong(Long::longValue).toArray());
            t.putLongArray("ice", ice.stream().mapToLong(Long::longValue).toArray());
            return t;
        }
    }
    public static State state(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(State.TYPE); }

    /** Real milliseconds since this world's calendar began (it starts in spring the first time the world loads). */
    static long elapsed(ServerLevel l) {
        State st = state(l);
        if (st.epoch == 0) { st.epoch = System.currentTimeMillis(); st.setDirty(); }
        return System.currentTimeMillis() - st.epoch + st.offsetDays * REAL_DAY;
    }
    static long realDays(ServerLevel l) { return Math.floorDiv(System.currentTimeMillis() - state(l).epoch, REAL_DAY); }
    public static long day(ServerLevel l) { return Math.floorDiv(elapsed(l), REAL_DAY); }
    public static Season season(ServerLevel l) { return Season.values()[(int) Math.floorMod(day(l) / DAYS, 4)]; }
    /** 0..1 through the current season, for gradual transitions. */
    public static double progress(ServerLevel l) {
        return Math.floorMod(elapsed(l), DAYS * REAL_DAY) / (double) (DAYS * REAL_DAY);
    }

    /** Effective temperature: biome, height above the sea and the season, blended into the next season late on. */
    public static float temperature(ServerLevel l, BlockPos pos) {
        float base = Loaded.biome(l, pos).value().getBaseTemperature();
        float height = Math.max(0, pos.getY() - 80) * .00125f;
        if (l.dimension() != Level.OVERWORLD) return base - height;
        int s = season(l).ordinal();
        double p = progress(l), blend = Math.max(0, (p - .75) / .25);
        float off = Disasters.seasonOffset(l, (float) (OFFSET[s] * (1 - blend) + OFFSET[(s + 1) % 4] * blend));
        float t=base-height+off+Influences.heat(l,pos);
        return eternia.city.Capital.enabled(l)?eternia.city.CityPlan.mild(t,pos.getX(),pos.getZ()):t;
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent e) ->
            e.registrar("1").playToClient(SeasonSync.TYPE, SeasonSync.CODEC, (m, c) -> SeasonClient.receive(m)));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) sync(p.level().getServer().overworld(), p); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> { SeasonClock.SERVER.clear(); SeasonClock.serverOffset = 0; SeasonClock.serverCapital=false; });
        NeoForge.EVENT_BUS.addListener(Seasons::tick);
        NeoForge.EVENT_BUS.addListener(Seasons::crops);
        NeoForge.EVENT_BUS.addListener(Seasons::commands);
    }

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        State st = state(l);
        long index = Math.floorDiv(day(l), DAYS);
        if (index != st.lastSeason) { boolean first = st.lastSeason == Long.MIN_VALUE; st.lastSeason = index; st.setDirty(); if (!first) Disasters.roll(l, season(l)); }
        if (l.getGameTime() % 100 == 0) { sync(l, null); Influences.expire(l); }
        boolean raining = l.isRaining();
        st.wetTicks = Math.max(0, Math.min(24000 * 3, st.wetTicks + (raining ? 1 : -2)));
        if (l.getGameTime() % 200 == 0) st.setDirty();
        var players = l.players();
        if (players.isEmpty()) return;
        int start = (int) Math.floorMod(l.getGameTime(), players.size());
        // At most 24 columns per world tick, shared across players in rotation.
        for (int i = 0; i < Math.min(8, players.size()); i++) {
            ServerPlayer p = players.get((start+i)%players.size());
            if (p.isSpectator()) continue;
            for (int k = 0; k < SAMPLES; k++) column(l, st, p.blockPosition().offset(RNG.nextInt(RANGE * 2 + 1) - RANGE, 0, RNG.nextInt(RANGE * 2 + 1) - RANGE), raining);
        }
    }

    /** Shares the season's temperature shift with vanilla (server side) and with every client (or one joining player). */
    static void sync(ServerLevel l, ServerPlayer only) {
        if (SeasonClock.SERVER.isEmpty())
            l.registryAccess().lookupOrThrow(Registries.BIOME).listElements()
                .filter(h -> h.is(net.minecraft.tags.BiomeTags.IS_OVERWORLD)).forEach(h -> SeasonClock.SERVER.add(h.value()));
        int s = season(l).ordinal();
        double p = progress(l), blend = Math.max(0, (p - .75) / .25);
        float off = Disasters.seasonOffset(l, (float) (OFFSET[s] * (1 - blend) + OFFSET[(s + 1) % 4] * blend));
        SeasonClock.serverOffset = off;
        SeasonClock.serverCapital=eternia.city.Capital.enabled(l);
        int climate = Disasters.climate(l).ordinal();
        int dayOf = (int) Math.floorMod(day(l), DAYS) + 1;
        long left = climate == 0 ? 0 : state(l).climateEnd - elapsed(l);
        int activity = (Disasters.QUAKES.isEmpty() ? 0 : 1) | (Volcanoes.ERUPTIONS.isEmpty() ? 0 : 2);
        for (ServerPlayer pl : only != null ? java.util.List.of(only) : l.getServer().getPlayerList().getPlayers()) {
            var plate = Disasters.plate(l, pl.getBlockX(), pl.getBlockZ());
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(pl, new SeasonSync(off, s, (float) p, climate, dayOf, left,
                plate.boundary().ordinal(), (int) plate.edge(), activity, influenceLine(l, pl.blockPosition()),
                Exposure.level(pl) | Exposure.at(l, pl.blockPosition()).ordinal() << 4 | (Exposure.exposed(pl) == Exposure.Kind.NONE ? 0 : 1 << 6),
                pl.level()==l ? Math.round(SoilMoisture.read(l,pl.blockPosition())*100) : -1,pl.level()==l&&SeasonClock.serverCapital));
        }
    }

    static String influenceLine(ServerLevel l, BlockPos p) {
        var i = Influences.strongest(l, p);
        if (i == null) return eternia.city.Capital.warm(l,p)?"Avalon geothermal reservoir warms and humidifies the land.":"";
        String does = i.heat() < -.3f ? "holds the land cold" : i.heat() > .3f ? (i.wet() < -.3f ? "parches the land" : "warms the land") : i.wet() > .3f ? "brings rain" : i.wet() < -.3f ? "dries the land" : "stirs the air";
        String s = Character.toUpperCase(i.label().charAt(0)) + i.label().substring(1) + " " + does + " here.";
        return s.length() > 120 ? s.substring(0, 120) : s;
    }

    /** One sampled column: snow, ice, water and growth, all bounded to a block or two. */
    static void column(ServerLevel l, State st, BlockPos near, boolean raining) {
        if (!Loaded.at(l, near)) return;
        BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, near);   // first air above the surface
        if (RNG.nextInt(8)==0) SoilMoisture.sample(l,top);
        float localWet = Influences.wet(l, top);
        if (localWet > .3f) raining = true; else if (localWet < -.3f) raining = false;
        BlockPos ground = top.below();
        float t = temperature(l, top);
        boolean open = l.canSeeSky(top);
        BlockState at = l.getBlockState(top), under = l.getBlockState(ground);
        boolean cold = t < FREEZE;
        if (Disasters.column(l, st, top, ground, open)) return;
        if (open && at.isAir() && RNG.nextInt(120)==0 && soilCycle(l,st,ground,under,t)) return;
        // Cold only because of an ice skill: SkillWeather does the work there, because it puts everything back.
        if (cold && t - Influences.skillHeat(l, top) >= FREEZE) return;
        if (cold && LocalHeat.heatedPath(l, ground)) cold = false;
        if (cold && (under.is(Blocks.WATER) || under.is(Blocks.ICE)) && LocalHeat.vent(l, ground)) cold = false;
        // Snow piles up while it snows, deeper in harder cold; melts back in warmth.
        if (at.is(Blocks.SNOW)) {
            int layers = at.getValue(SnowLayerBlock.LAYERS);
            int max = t < -.4f ? 5 : t < -.1f ? 3 : 2;
            if (cold && raining && open && layers < max && RNG.nextInt(3) == 0) l.setBlockAndUpdate(top, at.setValue(SnowLayerBlock.LAYERS, layers + 1));
            else if (!cold && RNG.nextInt(raining ? 2 : 4) == 0)
                l.setBlockAndUpdate(top, layers > 1 ? at.setValue(SnowLayerBlock.LAYERS, layers - 1) : Blocks.AIR.defaultBlockState());
            return;
        }
        if (cold && raining && open && at.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(l, top) && !under.is(Blocks.ICE)) {
            if (natural(l, ground)) l.setBlockAndUpdate(top, Blocks.SNOW.defaultBlockState());
            return;
        }
        // Still surface water freezes in the cold; ice the cold made thaws in warmth.
        if (under.is(Blocks.WATER) && under.getFluidState().isSource() && cold && open && at.isAir() && natural(l,ground)) {
            l.setBlockAndUpdate(ground, Blocks.ICE.defaultBlockState()); st.ice.add(ground.asLong()); st.setDirty(); return;
        }
        // Ice thaws when it warms if the cold made it: recorded by us, or in a place that is never frozen without winter.
        if (under.is(Blocks.ICE) && !cold && natural(l, ground)
            && (st.ice.remove(ground.asLong()) || l.getBiome(ground).value().getBaseTemperature() > FREEZE + .1f)) {
            l.setBlockAndUpdate(ground, Blocks.WATER.defaultBlockState()); st.setDirty(); return;
        }
        if (!cold) hydrology(l, st, ground, raining);
        if (under.is(Blocks.GRASS_BLOCK) && at.isAir() && open) succession(l, top, t);
        if (at.isAir() && open && Flora.soil(under)) Flora.column(l, top);
    }

    /** Only our own drought-scoured soil is restored; natural coarse dirt is not blanket-replaced. */
    static boolean soilCycle(ServerLevel l,State st,BlockPos ground,BlockState under,float temp){
        long key=ground.asLong();
        float moisture=SoilMoisture.sample(l,ground);
        if(st.eroded.contains(key)){
            if(!under.is(Blocks.COARSE_DIRT)){st.eroded.remove(key);st.setDirty();return false;}
            if(moisture>.62f&&temp>FREEZE&&natural(l,ground)){
                if(l.setBlockAndUpdate(ground,Blocks.GRASS_BLOCK.defaultBlockState())){st.eroded.remove(key);st.setDirty();return true;}
            }
        }else if(st.eroded.size()<8192&&under.is(Blocks.GRASS_BLOCK)&&moisture<.16f&&temp>1f&&natural(l,ground)){
            if(l.setBlockAndUpdate(ground,Blocks.COARSE_DIRT.defaultBlockState())){st.eroded.add(key);st.setDirty();return true;}
        }
        return false;
    }

    /** Long rain fills natural dips beside surface water; dry spells take back only what rain added. */
    static void hydrology(ServerLevel l, State st, BlockPos ground, boolean raining) {
        if (raining && (st.wetTicks > 6000 || Influences.wet(l, ground) > .6f) && st.flood.size() < 4096) {
            BlockState g = l.getBlockState(ground);
            if (!(g.is(BlockTags.DIRT) || g.is(Blocks.GRASS_BLOCK) || g.is(Blocks.SAND) || g.is(Blocks.GRAVEL) || g.is(Blocks.MUD))) return;
            BlockPos dip = ground.above();
            if (!l.getBlockState(dip).isAir() && !l.getBlockState(dip).canBeReplaced()) return;
            int waterSides = 0, walls = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (!Loaded.at(l, dip.relative(d))) return;
                BlockState n = l.getBlockState(dip.relative(d));
                if (n.getFluidState().is(Fluids.WATER) && n.getFluidState().isSource()) waterSides++;
                else if (!n.isAir() && !n.canBeReplaced()) walls++;
            }
            // Only the shallow edge of existing water, in a dip of natural ground, ever floods.
            if (waterSides >= 1 && waterSides + walls >= 3 && natural(l, ground)) {
                l.setBlockAndUpdate(dip, Blocks.WATER.defaultBlockState()); st.flood.add(dip.asLong()); st.setDirty();
            }
        } else if (!raining && st.wetTicks == 0 && !st.flood.isEmpty() && RNG.nextInt(4) == 0) {
            // Recede: take back a few of the oldest flooded edges (anywhere loaded).
            // Rotate unloaded and still-wet sites to avoid stalling all other recovery.
            for (int n = 0, limit=Math.min(4,st.flood.size()); n<limit; n++) {
                var it=st.flood.iterator(); long id=it.next(); it.remove(); BlockPos p=BlockPos.of(id);
                if (!Loaded.at(l, p) || Influences.wet(l,p)>.3f) {st.flood.add(id);continue;}
                if (l.getBlockState(p).is(Blocks.WATER) && natural(l,p)) l.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                st.setDirty();
            }
        }
    }

    /** Forest edges creep outward: a sapling on open grass that has a natural tree close by, rarely and never near builds. */
    static void succession(ServerLevel l, BlockPos top, float t) {
        Season s = season(l);
        if (t < FREEZE || Influences.wet(l, top) < -.5f || RNG.nextInt(s == Season.SPRING ? 40 : 120) != 0) return;
        if (l.getMaxLocalRawBrightness(top) < 9 || !natural(l, top.below())) return;
        BlockState sapling = null;
        int logs = 0;
        for (BlockPos q : BlockPos.betweenClosed(top.offset(-5, -1, -5), top.offset(5, 6, 5))) {
            if (!Loaded.at(l, q)) return;
            BlockState b = l.getBlockState(q);
            if (b.is(BlockTags.SAPLINGS)) return;                        // already seeded here
            if (b.is(BlockTags.LOGS) && q.distManhattan(top) <= 3) return;  // too close to a trunk
            if (b.is(Blocks.OAK_LEAVES)) sapling = Blocks.OAK_SAPLING.defaultBlockState();
            else if (b.is(Blocks.BIRCH_LEAVES)) sapling = Blocks.BIRCH_SAPLING.defaultBlockState();
            else if (b.is(Blocks.SPRUCE_LEAVES)) sapling = Blocks.SPRUCE_SAPLING.defaultBlockState();
            else if (b.is(Blocks.DARK_OAK_LEAVES)) sapling = Blocks.DARK_OAK_SAPLING.defaultBlockState();
            else if (b.is(Blocks.ACACIA_LEAVES)) sapling = Blocks.ACACIA_SAPLING.defaultBlockState();
            else if (b.is(Blocks.JUNGLE_LEAVES)) sapling = Blocks.JUNGLE_SAPLING.defaultBlockState();
            else if (b.is(Blocks.CHERRY_LEAVES)) sapling = Blocks.CHERRY_SAPLING.defaultBlockState();
            if (b.is(BlockTags.LOGS)) logs++;
        }
        if (sapling != null && logs >= 3 && sapling.canSurvive(l, top)) l.setBlockAndUpdate(top, sapling);
    }

    static final TagKey<Block> BUILT = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("eternia", "built"));
    /** No built block (planks, bricks, glass, fences, beds, rails, crafted stone...) within three blocks. */
    public static boolean natural(ServerLevel l, BlockPos pos) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 3, 3))) {
            if (!Loaded.at(l, q)) return false;
            BlockState b=l.getBlockState(q);
            if (b.hasBlockEntity() || b.is(BUILT)) return false;
        }
        return true;
    }

    static void crops(CropGrowEvent.Pre e) {
        if (!(e.getLevel() instanceof ServerLevel l) || l.dimension() != Level.OVERWORLD) return;
        if (e.getState().is(Blocks.SWEET_BERRY_BUSH)) return;
        if(eternia.city.Capital.warm(l,e.getPos())){if(RNG.nextInt(3)==0)e.setResult(CropGrowEvent.Pre.Result.GROW);return;}
        Season s = season(l);
        float t = temperature(l, e.getPos());
        var climate = Disasters.climate(l);
        if (t < FREEZE || s == Season.WINTER && RNG.nextInt(4) != 0
            || (climate == Disasters.Climate.HEATWAVE || climate == Disasters.Climate.DROUGHT) && RNG.nextInt(2) == 0) e.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        else if (s == Season.SPRING && RNG.nextInt(3) == 0) e.setResult(CropGrowEvent.Pre.Result.GROW);
    }

    public static Component describe(ServerLevel l, BlockPos pos) {
        Season s = season(l);
        float t = temperature(l, pos);
        String feel = t < -.4 ? "bitter cold" : t < FREEZE ? "freezing" : t < .5 ? "cool" : t < 1.0 ? "mild" : t < 1.5 ? "warm" : "hot";
        long d = Math.floorMod(day(l), DAYS) + 1;
        var climate = Disasters.climate(l);
        return Component.literal(name(s) + " • day " + d + "/" + DAYS + (climate == Disasters.Climate.NONE ? "" : " • " + climate.title) + " • " + feel + " here"
            + (state(l).wetTicks > 6000 ? " • waters are high" : "")).withColor(color(s));
    }
    static String name(Season s) { return s.name().charAt(0) + s.name().substring(1).toLowerCase(); }
    static int color(Season s) { return switch (s) { case SPRING -> 0x9ee07a; case SUMMER -> 0xffd060; case AUTUMN -> 0xe08a3a; case WINTER -> 0xbfe8f4; }; }

    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(literal("season")
            .executes(c -> { var p = c.getSource().getPlayerOrException(); c.getSource().sendSuccess(() -> describe(p.level(), p.blockPosition()), false); return 1; })
            .then(literal("set").requires(src -> src.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                .then(argument("season", com.mojang.brigadier.arguments.StringArgumentType.word())
                    .suggests((c, b) -> { for (Season s : Season.values()) b.suggest(s.name().toLowerCase()); return b.buildFuture(); })
                    .executes(c -> {
                        Season want = Season.valueOf(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "season").toUpperCase());
                        ServerLevel l = c.getSource().getLevel().getServer().overworld();
                        State st = state(l);
                        elapsed(l);
                        st.offsetDays = Math.floorMod(want.ordinal() * DAYS - realDays(l), 4L * DAYS); st.setDirty();
                        c.getSource().sendSuccess(() -> Component.literal("Season set to " + name(want)), true);
                        return 1;
                    }))));
    }

    /** Smoke test: the calendar turns, winter freezes temperate ground, snow piles and melts, built ground is left alone. */
    public static String test(ServerPlayer p) {
        ServerLevel l = p.level().getServer().overworld();
        State st = state(l);
        long saved = st.offsetDays;
        elapsed(l);
        StringBuilder b = new StringBuilder("living world:");
        BlockPos pos = p.blockPosition();
        for (Season s : Season.values()) {
            st.offsetDays = Math.floorMod(s.ordinal() * DAYS - realDays(l), 4L * DAYS);
            b.append(' ').append(season(l) == s ? name(s) : "WRONG").append(String.format(" %.2f", temperature(l, pos)));
        }
        // The same spot must be clearly colder in winter than in summer.
        st.offsetDays = Math.floorMod(Season.SUMMER.ordinal() * DAYS - realDays(l), 4L * DAYS);
        float summer = temperature(l, pos);
        st.offsetDays = Math.floorMod(Season.WINTER.ordinal() * DAYS - realDays(l), 4L * DAYS);
        boolean winterCold = temperature(l, pos) < summer - .9f;
        // Snow on a clean stone pad, then melt.
        BlockPos pad = pos.offset(30, 40, 30);
        l.setBlockAndUpdate(pad, Blocks.STONE.defaultBlockState());
        BlockPos top = pad.above();
        l.setBlockAndUpdate(top, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2));
        st.offsetDays = Math.floorMod(Season.SUMMER.ordinal() * DAYS - realDays(l), 4L * DAYS);
        int before = l.getBlockState(top).getValue(SnowLayerBlock.LAYERS);
        for (int i = 0; i < 40 && l.getBlockState(top).is(Blocks.SNOW); i++) column(l, st, top, false);
        boolean melted = !l.getBlockState(top).is(Blocks.SNOW) || l.getBlockState(top).getValue(SnowLayerBlock.LAYERS) < before;
        // Built ground: planks beside the pad mean no new snow and no sapling.
        l.setBlockAndUpdate(pad.east(), Blocks.OAK_PLANKS.defaultBlockState());
        boolean guarded = !natural(l, pad);
        l.setBlockAndUpdate(pad.east(), Blocks.AIR.defaultBlockState());
        l.setBlockAndUpdate(top, Blocks.AIR.defaultBlockState()); l.setBlockAndUpdate(pad, Blocks.AIR.defaultBlockState());
        st.offsetDays = saved;
        sync(l, null);
        var biome = l.getBiome(pos).value();
        float keep = SeasonClock.serverOffset;
        SeasonClock.serverOffset = -3f; boolean snowsCold = biome.coldEnoughToSnow(pos, l.getSeaLevel());
        SeasonClock.serverOffset = 3f; boolean snowsWarm = biome.coldEnoughToSnow(pos, l.getSeaLevel());
        SeasonClock.serverOffset = keep;
        b.append(" | vanilla biome hook ").append(snowsCold && !snowsWarm ? "on" : "OFF (" + snowsCold + "/" + snowsWarm + ")");
        return b.append(" | winter freezes temperate ground ").append(winterCold).append(", snow melted in summer ").append(melted)
            .append(", built ground protected ").append(guarded).toString();
    }
}
