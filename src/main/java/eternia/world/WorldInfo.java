package eternia.world;

import net.minecraft.client.Minecraft;

/** Plain-language reading of the Living World for the Codex World page (client side, from the synced season). */
public final class WorldInfo {
    private WorldInfo() {}
    static final String[] SEASONS = {"Spring", "Summer", "Autumn", "Winter"};
    static final String[] NEXT_HINT = {
        "Summer brings heat. A heatwave or a drought may come with it.",
        "Autumn cools the land. Droughts, deluges and cold snaps are possible.",
        "Winter brings snow and ice. Some winters refuse to end.",
        "Spring thaws the land. Deluges and late cold snaps are possible."};

    public static String season() { return SEASONS[Math.floorMod(SeasonClock.clientSeason, 4)]; }
    public static int seasonColor() {
        return switch (Math.floorMod(SeasonClock.clientSeason, 4)) { case 0 -> 0xff9ee07a; case 1 -> 0xffffd060; case 2 -> 0xffe08a3a; default -> 0xffbfe8f4; };
    }
    public static String day() { return "Day " + SeasonClock.clientDay + " of " + Seasons.DAYS + " (each day is a real day)"; }
    public static String next() {
        int left = Seasons.DAYS - SeasonClock.clientDay + 1;
        return SEASONS[Math.floorMod(SeasonClock.clientSeason + 1, 4)] + " begins in about " + left + (left == 1 ? " day." : " days.");
    }
    public static String nextHint() { return NEXT_HINT[Math.floorMod(SeasonClock.clientSeason, 4)]; }

    public static String climate() {
        var all = Disasters.Climate.values();
        var c = all[Math.max(0, Math.min(all.length - 1, SeasonClock.clientClimate))];
        if (c == Disasters.Climate.NONE) return "";
        long hours = SeasonClock.clientClimateLeft / 3_600_000L;
        String left = hours >= 48 ? (hours / 24) + " more days" : hours + " more hours";
        return c.title + ": " + Disasters.warning(c) + " About " + left + ".";
    }

    /** How the air feels where the player stands: biome, height and season, as vanilla now sees it. */
    public static String here() {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return "";
        var pos = mc.player.blockPosition();
        var biome = mc.level.getBiome(pos).value();
        float t = biome.getBaseTemperature() - Math.max(0, pos.getY() - 80) * .00125f + SeasonClock.clientOffset;
        String feel = t < -.4 ? "Bitter cold" : t < Seasons.FREEZE ? "Freezing: snow settles and water ices over" : t < .5 ? "Cool" : t < 1.0 ? "Mild" : t < 1.5 ? "Warm" : "Hot";
        return "Approx. " + Math.round((t - Seasons.FREEZE) * 25) + "°C · " + feel + " here.";
    }

    public static String soil() {
        int wet=SeasonClock.clientSoil;
        return wet<0?"":"Soil moisture: "+wet+"% ("+(wet<25?"parched":wet<45?"dry":wet<75?"moist":"saturated")+").";
    }
    public static String influence() { return SeasonClock.clientInfluence; }

    /** Extreme weather where you stand and whether it is reaching you. Empty when the weather is ordinary. */
    public static String exposure() {
        int b = SeasonClock.clientBody, kind = b >> 4 & 3;
        boolean reaching = (b & 64) != 0;
        if (kind == 1) return reaching ? "The cold here is extreme and you are exposed. Shelter, a fire, or warm leather clothing will protect you."
            : "The cold here is extreme, but you are protected for now.";
        if (kind == 2) return reaching ? "The heat here is extreme. Shade or water will protect you, and metal armour makes it worse."
            : "The heat here is extreme, but you are protected for now.";
        return "";
    }

    /** Exhaustion level, 0 to 6. */
    public static int exhaustion() { return SeasonClock.clientBody & 15; }

    public static String ground() {
        int f = SeasonClock.clientFault, edge = SeasonClock.clientFaultEdge;
        return switch (f) {
            case 1 -> "You stand where two plates collide. Earthquakes are common, and mountains here can wake as volcanoes.";
            case 2 -> "You stand where two plates pull apart. Earthquakes and fissures are common.";
            case 3 -> "You stand where two plates grind past each other. Earthquakes are frequent.";
            default -> "Stable ground. The nearest fault is about " + Math.max(0, edge - 40) + " blocks away.";
        };
    }

    public static String activity() {
        int a = SeasonClock.clientActivity;
        if ((a & 2) != 0) return "A volcano is erupting nearby.";
        if ((a & 1) != 0) return "The ground is shaking.";
        return "";
    }
}
