package eternia.creation;

import java.util.List;

/** Shared White Room choices. Only the server resolves grants. The three ranks and skills are playtest tuning. */
public final class FirstBreath {
    private FirstBreath() {}
    public record Kind(String id, String name, int rank, String passive, String story) {
        public String innate() { return "birth_" + id; }
    }
    public static final List<Kind> KINDS = List.of(
        new Kind("human", "Humankind", 6, "{++3 accuracy}\n{++3% critical chance}",
            "Your hands are empty. The other two reflections have claws. You are the first to pick up a stone.\n\nHumans adapt quickly. Their potential is open-ended and the path to a True Soul comes more easily to them."),
        new Kind("demon", "Demonkind", 0, "{++7.5% speed}\n{++2 dodge}",
            "Your reflection opens its eyes before you do. It looks past you, toward the movement beneath the water.\n\nDemonkind learned to take Tao from prey. Your first advantage is controlling when a pursuit begins and ends."),
        new Kind("dragon", "Dragonkind", 3, "{++6 armor}",
            "You feel the air move before you hear the wings. High above you, an older dragon crosses the sun.\n\nYou begin young. A downbeat can carry you across a gap. Sustained flight and an elder’s strength are still beyond you."),
        new Kind("beast", "Beastkind", 1, "{+Higher jumps}\n{+Falls hurt less}",
            "You smell the water before you see it. Your reflection has your face, and ears that turn on their own.\n\nBeastkind are half animal and half human from birth. Two natures share one body, and they seldom argue about when to run.")
    );

    /** The three skills a new soul tries once each: its body's technique, its gift and its background's scroll. */
    public static int mark(int before, String race, String gift, String scroll, String cast) {
        if (scroll.isEmpty() || cast.isEmpty()) return before;
        return before | (cast.equals("birth_"+race) ? 1 : cast.equals(gift) ? 2 : cast.equals(scroll) ? 4 : 0);
    }
    public static String reward(String race) {
        return switch (race) {
            case "human" -> "field_knock";
            case "dragon" -> "field_kiln";
            case "demon" -> "field_switchback";
            case "beast" -> "field_trail";
            default -> "";
        };
    }

    public record Seal(Kind kind, String memory) {}
    static Kind kind(String id) { return KINDS.stream().filter(k -> k.id().equals(id)).findFirst().orElse(null); }
    public static String encode(Kind kind, String memory, int rolls) { return kind.id()+"|"+memory+"|"+rolls; }
    public static Seal decode(String value, int rolls) {
        if (value == null || value.length() > 96) return null;
        String[] fields = value.split("[|]", -1);
        if (fields.length != 3 || fields[1].isEmpty() || !Integer.toString(rolls).equals(fields[2])) return null;
        Kind kind = kind(fields[0]);
        return kind == null ? null : new Seal(kind, fields[1]);
    }

    /** Launch check (Claude): every body and reward points at real abilities, seals round-trip, the wheel adds up, and trying all three skills pays exactly once in any cast order. */
    public static String selfTest() {
        StringBuilder bad = new StringBuilder();
        int seals = 0;
        for (Kind k : KINDS) {
            if (!eternia.progress.Abilities.ALL.containsKey("birth_" + k.id())) bad.append(" no birth_").append(k.id());
            String reward = reward(k.id());
            if (!eternia.progress.Abilities.ALL.containsKey(reward)) bad.append(" no reward ").append(reward);
            Seal s = decode(encode(k, "hearth_guard", 1), 1);
            if (s == null || s.kind() != k || !s.memory().equals("hearth_guard")) bad.append(" seal ").append(k.id());
            else seals++;
            if (decode(encode(k, "hearth_guard", 1), 0) != null) bad.append(" stale seal accepted ").append(k.id());
            if (eternia.race.Lineage.wheel(k.id()).stream().mapToInt(eternia.race.Lineage.Slice::percent).sum() != 100) bad.append(" wheel ").append(k.id());
            String[] casts = {"birth_" + k.id(), "gift_x", "scroll_x"};
            int[][] orders = {{0,1,2},{0,2,1},{1,0,2},{1,2,0},{2,0,1},{2,1,0}};
            for (int[] o : orders) {
                int m = 0, rewards = 0;
                for (int step = 0; step < 5; step++) {
                    int before = m;
                    if (before == 7) continue;
                    m = mark(m, k.id(), "gift_x", "scroll_x", casts[o[step % 3]]);
                    if (m == 7 && before != 7) rewards++;
                }
                if (rewards != 1) bad.append(" reward paid ").append(rewards).append("x for ").append(k.id());
            }
        }
        return "first breath: " + KINDS.size() + " bodies, " + seals + " seals round-trip" + (bad.length() == 0 ? ", reward pays once in all orders, all ids real" : " PROBLEMS:" + bad);
    }
}
