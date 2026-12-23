package eternia.progress;

/** Pure tabletop arithmetic. A roll is one-based. */
public final class TableRules {
    private TableRules() {}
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
    public static int shortRest(int risk, int d4) { return Math.max(0, risk - d4); }
    public static boolean crisis(boolean believedOwnCreation, int wisdomRoll) {
        return believedOwnCreation && wisdomRoll < 15;
    }
}
