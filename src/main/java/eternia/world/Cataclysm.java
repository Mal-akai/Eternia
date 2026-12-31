package eternia.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * What abilities may do to the living world ({@code eternia.unique.Cataclysms}): real earthquakes and volcanoes, a new
 * season, weather that stays in one place, growing plants. The engines are the ones behind the natural disasters, so
 * builds stay safe in the same way. Here are the limits for players: never near the city or a safe zone, one great work
 * per player every {@link #REST} minutes and one quake at a time, and an operator can switch it off
 * (/disaster powers false). PROVISIONAL: every number.
 */
public final class Cataclysm {
    private Cataclysm() {}
    /** Real minutes between two great works of one player, and between two turns of the whole world's season. */
    public static final int REST = 20, SEASON_REST = 60;
    static final int VOLCANO = 5, QUAKE = 6;
    private static final String LAST = "greatWorkAt";

    /** Why the land can't be moved here now, or null if it can. {@code reach}: how far from the place it will be felt in the ground. */
    public static String refusal(ServerPlayer p, BlockPos at, int reach) {
        ServerLevel l = p.level();
        if (l.dimension() != Level.OVERWORLD) return "only the Overworld answers to this";
        if (!Seasons.state(l).powers || !p.mayBuild()) return "this world does not allow it";
        if (eternia.city.Capital.intersects(l, at, reach) || eternia.death.Zones.safeWithin(l, Vec3.atCenterOf(at), reach)) return "a safe place is too close";
        long left = eternia.artisans.PlayerPoints.journal(p).getLongOr(LAST, 0) + REST * 60_000L - System.currentTimeMillis();
        if (left > 0 && !p.isCreative()) return "the world needs " + (left / 60_000 + 1) + " more minutes of rest from you";
        return null;
    }
    private static void done(ServerPlayer p) {
        eternia.artisans.PlayerPoints.journal(p).putLong(LAST, System.currentTimeMillis()); eternia.artisans.PlayerPoints.save(p);
    }
    private static BlockPos ahead(ServerPlayer p, int blocks) {
        Vec3 d = Vec3.directionFromRotation(0, p.getYRot()).scale(blocks);
        return p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.blockPosition().offset((int) d.x, 0, (int) d.z)).below();
    }
    private static String quakeRefusal(ServerPlayer p, BlockPos at, int reach) {
        String no = refusal(p, at, reach);
        return no != null ? no : !Disasters.QUAKES.isEmpty() || !Upheaval.JOBS.isEmpty() ? "the ground is already moving" : null;
    }

    /** Tears the land open ahead of this player. Returns why not, or null once it has begun. */
    public static String quake(ServerPlayer p) {
        BlockPos at = ahead(p, 45);
        String no = quakeRefusal(p, at, 200);
        if (no != null) return no;
        Disasters.quake(p.level(), at, QUAKE, Disasters.Fault.SPLIT, true);
        done(p); return null;
    }
    /** Raises a volcano ahead of this player, or wakes the one that is already near. */
    public static String volcano(ServerPlayer p) {
        ServerLevel l = p.level(); BlockPos at = ahead(p, 90);
        String no = quakeRefusal(p, at, 160);
        if (no != null) return no;
        var old = Volcanoes.nearest(l, at, Volcanoes.APART);
        if (old != null) Volcanoes.wake(l, old.at, old.size, 400, true);
        else Disasters.quake(l, at, VOLCANO, Disasters.Fault.VOLCANO, true);
        done(p); return null;
    }
    /** Turns the season of the whole world. */
    public static String season(ServerPlayer p, Seasons.Season want) {
        ServerLevel l = p.level(); var st = Seasons.state(l);
        String no = refusal(p, p.blockPosition(), 0);
        if (no != null) return no;
        var climate = Disasters.climate(l);
        boolean endless = climate == Disasters.Climate.LONG_WINTER || climate == Disasters.Climate.YEAR_WITHOUT_SUMMER;
        if (Seasons.season(l) == want && !(endless && want != Seasons.Season.WINTER)) return "it is " + Seasons.name(want).toLowerCase() + " already";
        long left = st.turned + SEASON_REST * 60_000L - System.currentTimeMillis();
        if (left > 0 && !p.isCreative()) return "the seasons were turned not long ago (" + (left / 60_000 + 1) + " minutes left)";
        if (endless && want != Seasons.Season.WINTER) Disasters.begin(l, Disasters.Climate.NONE);
        NatureControl.setSeason(l, want);
        st.turned = System.currentTimeMillis(); st.setDirty();
        for (ServerPlayer o : l.getServer().getPlayerList().getPlayers()) o.sendSystemMessage(Component.literal(p.getName().getString() + " has turned the world to " + Seasons.name(want).toLowerCase() + ".").withColor(Seasons.color(want)));
        done(p); return null;
    }
    /** Night turns into morning, as if everyone had slept. */
    public static String morning(ServerPlayer p) {
        ServerLevel l = p.level(); String no = refusal(p, p.blockPosition(), 0);
        if (no != null) return no;
        var clock = l.dimensionType().defaultClock();
        if (l.isBrightOutside() || clock.isEmpty()) return "it is day already";
        l.getServer().clockManager().moveToTimeMarker(clock.get(), net.minecraft.world.clock.ClockTimeMarkers.WAKE_UP_FROM_SLEEP);
        for (ServerPlayer o : l.getServer().getPlayerList().getPlayers()) o.sendSystemMessage(Component.literal(p.getName().getString() + " has made the sun come up early.").withColor(0xffe27a));
        done(p); return null;
    }
    /** A star that really falls near this player, as the ones at night do. */
    public static String star(ServerPlayer p) {
        String no = refusal(p, p.blockPosition(), 48);
        if (no != null) return no;
        if (!eternia.forging.Starfall.call(p)) return "no star finds open ground here";
        done(p); return null;
    }

    /**
     * Weather of its own around a place for some minutes: snow lies or melts, plants grow or wither by it. The key starts
     * with "skill:", so it never tires anyone out (see {@link Exposure#at}). One per player: a new one replaces the old.
     */
    public static String local(ServerPlayer p, String label, float heat, float wet, int radius, int minutes) {
        ServerLevel l = p.level();
        if (l.dimension() != Level.OVERWORLD) return "This place has no seasons";
        if (!Seasons.state(l).skillWeather) return "This world does not allow weather from skills";
        Influences.sustain(l, "skill:" + p.getUUID() + ":season", label, p.blockPosition(), radius, heat, wet, minutes * 60_000L);
        Seasons.sync(l, null);
        return null;
    }

    /** Crops, saplings, stems and wild plants round a place grow a stage. Returns how many. */
    public static int grow(ServerPlayer p, int radius, int most) {
        ServerLevel l = p.level(); var found = new ArrayList<BlockPos>();
        for (BlockPos q : BlockPos.betweenClosed(p.blockPosition().offset(-radius, -3, -radius), p.blockPosition().offset(radius, 3, radius)))
            if (Loaded.at(l, q) && plant(l, q) && l.mayInteract(p, q)) found.add(q.immutable());
        java.util.Collections.shuffle(found, Seasons.RNG);
        List<BlockPos> some = found.subList(0, Math.min(most, found.size()));
        for (BlockPos q : some) {
            var s = l.getBlockState(q);
            if (!Flora.ripen(l, q) && s.getBlock() instanceof BonemealableBlock b) b.performBonemeal(l, l.getRandom(), q, s, net.minecraft.world.level.block.BonemealSource.INTERACTION);
        }
        return some.size();
    }
    private static boolean plant(ServerLevel l, BlockPos q) {
        var s = l.getBlockState(q); var b = s.getBlock();
        return Flora.ripens(s) || (b instanceof CropBlock || b instanceof SaplingBlock || b instanceof StemBlock) && b instanceof BonemealableBlock m && m.isValidBonemealTarget(l, q, s, net.minecraft.world.level.block.BonemealSource.INTERACTION);
    }
    /** A random tick for the plants near a player, at the pace of {@code more} times the usual growth. */
    public static void tend(ServerPlayer p, double more) {
        ServerLevel l = p.level(); var r = l.getRandom();
        // Minecraft picks 3 of 4,096 blocks a tick, so each block of this 11 x 11 x 3 box about once in 68 seconds.
        double picks = 11 * 11 * 3 * 3 / 4096.0 * 20 * more;
        for (int i = (int) picks + (r.nextDouble() < picks % 1 ? 1 : 0); i > 0; i--) {
            BlockPos q = p.blockPosition().offset(r.nextInt(11) - 5, r.nextInt(3) - 1, r.nextInt(11) - 5);
            if (Loaded.at(l, q) && plant(l, q)) l.getBlockState(q).randomTick(l, q, r);
        }
    }
    /** One ripe wild plant of a random kind that finds a place here. */
    public static void bloom(ServerPlayer p) {
        var kinds = Flora.Kind.values();
        if (p.mayBuild() && p.level().dimension() == Level.OVERWORLD) Flora.sample(p.level(), p.blockPosition(), kinds[Seasons.RNG.nextInt(kinds.length)]);
    }
    /** Puts the great works of a player back to rested. Launch test only. */
    static void rested(ServerPlayer p) { eternia.artisans.PlayerPoints.journal(p).remove(LAST); }
}
