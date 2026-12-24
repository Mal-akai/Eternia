package eternia.progress;

/** Pure tabletop arithmetic. A roll is one-based. */
public final class TableRules {
    private TableRules() {}
    public static String backlash(String word) {
        return switch(word) {
            case "HIDE","REVEAL","UNCOVER","SENSE","MARK","LURE","SILENCE","HUNT","GUIDE" -> "Exposed";
            case "HASTEN","FREEZE","SLOW","BIND","STILL","PIVOT","SURGE","GLIDE","COOL","BALANCE","QUAKE" -> "Rooted";
            case "GROW","NOURISH","RESTORE","MEND","PURIFY","ENDURE","BLOOM","ABSORB","BREATHE","HEAT" -> "Spent";
            case "SHAPE","TEMPER","FORTIFY","SEVER","CORRODE","SPLIT","DISSOLVE","PIERCE","GATHER","SHRINK" -> "Unsteady hands";
            case "FOCUS","RADIATE","ECHO","REFLECT","RESONATE","KINDLE","THUNDER","ROAR","EMIT","DISRUPT" -> "Afterimage";
            case "PUSH","PULL","REPEL","PROPEL","LIFT","CUSHION","EXHALE","RELEASE","DISPERSE" -> "Weightless";
            default -> "Guard down";
        };
    }
    public static int threshold(int risk) {
        return risk >= 10 ? 20 : risk >= 9 ? 12 : risk >= 7 ? 8 : risk >= 5 ? 5 : risk >= 3 ? 3 : 1;
    }
    public record Result(int charges, int risk, boolean backlash) {}
    public static Result spend(int charges, int risk, int cost, int stress, int roll) {
        if (cost < 1 || charges < cost || roll < 1 || roll > 20) throw new IllegalArgumentException();
        int next = Math.min(10, risk + stress);
        boolean backlash = roll <= threshold(next);
        return new Result(charges - cost, backlash ? Math.max(0, next - 3) : next, backlash);
    }
    public static Result overclock(int charges,int risk,int cost,int stress) {
        if (charges<0 || charges>=cost) throw new IllegalArgumentException();
        return new Result(0,Math.min(10,risk+stress+2)-3,true);
    }
    public static int shortRest(int risk, int d4) { return Math.max(0, risk - d4); }
    public static boolean crisis(boolean believedOwnCreation, int wisdomRoll) {
        return believedOwnCreation && wisdomRoll < 15;
    }
}
