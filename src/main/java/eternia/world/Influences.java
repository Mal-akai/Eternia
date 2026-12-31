package eternia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * Environmental influences (#22 phase 2): one shared service through which dragons, powers and events shape local
 * climate. Each influence is keyed by its source, covers a circle, shifts temperature and wetness, and lasts until a
 * set time on the real clock unless its source keeps renewing it. A frost dragon that stays in its territory keeps
 * winter there; when it leaves or dies the land thaws back over the following hours. Opposing influences add up
 * (bounded), so no single caster simply overwrites another, and removing one never touches the others or the season.
 */
public final class Influences {
    private Influences() {}

    public record Influence(String key, String label, long x, long z, int radius, float heat, float wet, long until) {
        boolean covers(BlockPos p) { long dx = p.getX() - x, dz = p.getZ() - z; return dx * dx + dz * dz <= (long) radius * radius; }
        /** Strongest at the centre, half strength at the edge. */
        float weight(BlockPos p) { double d = Math.sqrt(Math.pow(p.getX() - x, 2) + Math.pow(p.getZ() - z, 2)); return (float) (1 - .5 * d / Math.max(1, radius)); }
    }

    static List<Influence> list(ServerLevel l) { return Seasons.state(l).influences; }

    /** Adds or renews an influence (same key replaces the old one). Duration is real milliseconds. */
    public static void sustain(ServerLevel l, String key, String label, BlockPos at, int radius, float heat, float wet, long ms) {
        var st = Seasons.state(l);
        st.influences.removeIf(i -> i.key().equals(key));
        if (st.influences.size() >= 256) st.influences.remove(0);
        st.influences.add(new Influence(key, label, at.getX(), at.getZ(), radius, Math.max(-2, Math.min(2, heat)), Math.max(-1, Math.min(1, wet)), System.currentTimeMillis() + ms));
        st.setDirty();
    }

    public static void remove(ServerLevel l, String key) {
        var st = Seasons.state(l);
        if (st.influences.removeIf(i -> i.key().equals(key))) st.setDirty();
    }

    static void expire(ServerLevel l) {
        var st = Seasons.state(l);
        long now = System.currentTimeMillis();
        if (st.influences.removeIf(i -> i.until() < now)) st.setDirty();
    }

    /** Sum of heat shifts at a place (bounded). */
    public static float heat(ServerLevel l, BlockPos p) {
        float h = 0;
        for (Influence i : list(l)) if (i.covers(p)) h += i.heat() * i.weight(p);
        return Math.max(-2, Math.min(2, h));
    }

    /** The part of {@link #heat} that comes from skills (see {@link SkillWeather}). */
    static float skillHeat(ServerLevel l, BlockPos p) {
        float all = 0, rest = 0;
        for (Influence i : list(l)) if (i.covers(p)) { float h = i.heat() * i.weight(p); all += h; if (!i.key().startsWith("skill:")) rest += h; }
        return Math.max(-2, Math.min(2, all)) - Math.max(-2, Math.min(2, rest));
    }

    /** Sum of wetness at a place: above zero acts like rain and long rain, below zero like drought. */
    public static float wet(ServerLevel l, BlockPos p) {
        float w = 0;
        for (Influence i : list(l)) if (i.covers(p)) w += i.wet() * i.weight(p);
        return Math.max(-1, Math.min(1, w));
    }

    /** The climate as this place feels it: a machine or a rite that works against a drought or a hard winter takes it away here. */
    public static Disasters.Climate felt(ServerLevel l, BlockPos p) {
        var c = Disasters.climate(l); float h = heat(l, p), w = wet(l, p);
        boolean eased = switch (c) { case DROUGHT -> w > .25; case HEATWAVE -> h < -.4 || w > .25; case COLD_SNAP, LONG_WINTER, YEAR_WITHOUT_SUMMER -> h > .4; case DELUGE -> w < -.25; default -> false; };
        return eased ? Disasters.Climate.NONE : c;
    }

    /** The strongest influence here, for the Codex. */
    public static Influence strongest(ServerLevel l, BlockPos p) {
        Influence best = null; float score = 0;
        for (Influence i : list(l)) if (i.covers(p)) {
            float s = (Math.abs(i.heat()) + Math.abs(i.wet())) * i.weight(p);
            if (s > score) { score = s; best = i; }
        }
        return best;
    }

    static ListTag save(List<Influence> all) {
        ListTag t = new ListTag();
        for (Influence i : all) {
            CompoundTag c = new CompoundTag();
            c.putString("k", i.key()); c.putString("l", i.label()); c.putLong("x", i.x()); c.putLong("z", i.z());
            c.putInt("r", i.radius()); c.putFloat("h", i.heat()); c.putFloat("w", i.wet()); c.putLong("u", i.until());
            t.add(c);
        }
        return t;
    }

    static void load(ListTag t, List<Influence> into) {
        for (int n = 0; n < t.size(); n++) {
            CompoundTag c = t.getCompoundOrEmpty(n);
            into.add(new Influence(c.getStringOr("k", ""), c.getStringOr("l", ""), c.getLongOr("x", 0), c.getLongOr("z", 0),
                c.getIntOr("r", 8), c.getFloatOr("h", 0), c.getFloatOr("w", 0), c.getLongOr("u", 0)));
        }
    }
}
