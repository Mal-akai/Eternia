package eternia.creation;

import java.util.List;

/** Shared White Room choices. Only the server resolves grants. The three ranks and skills are playtest tuning. */
public final class FirstBreath {
    private FirstBreath() {}
    public record Answer(String label, String outcome, String scroll, String lesson) {}
    public record Kind(String id, String name, int rank, String passive, String story,
                       String scene, List<Answer> answers) {
        public String innate() { return "birth_" + id; }
    }
    public static final List<Kind> KINDS = List.of(
        new Kind("human", "Humankind", 6, "Keen eye  •  +1 accuracy, +1% crit\nLast charge • Recover 12 stamina",
            "Your hands are empty. The other two reflections have claws. You are the first to pick up a stone.\n\nHumans adapt quickly. Their potential is open-ended and the path to a True Soul comes more easily to them.",
            "A dragon passes over the camp. The river has taken the bridge. Three fires are still burning on the far bank. What do you do?",
            List.of(
                new Answer("Light a signal", "A fourth flame answers. You cross together at the ford.", "field_rally", "Stay close. Stand Together protects you and nearby players, even strangers."),
                new Answer("Dive for the rope", "You find the rope caught around a root and pull it taut.", "field_dive", "Use Pearl Diver before submerging. Your swimming boost ends before your air runs out."),
                new Answer("Cut new steps", "You mark a path along the cliff. The last walker leaves a torch at each turn.", "field_quarry", "Use Quarry Rhythm from a secure ledge. The first three seconds slow you down."))),
        new Kind("demon", "Demonkind", 0, "Quick blood  •  +5% speed, +0.5 dodge\nLast charge • Speed II for 4s",
            "Your reflection opens its eyes before you do. It looks past you, toward the movement beneath the water.\n\nDemonkind learned to take Tao from prey. Your first advantage is controlling when a pursuit begins and ends.",
            "Your quarry runs into a hollow of black reeds. Another set of footsteps follows yours. How do you turn the hunt?",
            List.of(
                new Answer("Mark the reeds", "Two shapes flare in the dark. One stands exactly where your reflection should be.", "field_trail", "Use Foxfire Trail facing the rustle. The outlines fade before your night vision does."),
                new Answer("Break sight", "You hear a lunge behind you. By the time it lands, you are already gone.", "field_veil", "Smoke Screen gives a brief opening. Move before the blindness ends."),
                new Answer("Hold the ford", "The water stiffens around a pursuing foot. A second is enough.", "field_rime", "Rime Trap needs a target within seven blocks. It slows a pursuer without building a wall."))),
        new Kind("dragon", "Dragonkind", 3, "Young scales  •  +1 armor\nLast charge • Resistance for 4s",
            "You feel the air move before you hear the wings. High above you, an older dragon crosses the sun.\n\nYou begin young. A downbeat can carry you across a gap. Sustained flight and an elder’s strength are still beyond you.",
            "The ledge under your nest splits. The smallest of your clutch is still on the other side. Where do you put your weight?",
            List.of(
                new Answer("Catch the fall", "You drop beneath the others. The air holds for a breath longer than it should.", "field_catch", "Cast Catch the Wind near falling companions, then use First Downbeat to reach a ledge."),
                new Answer("Clear a landing", "Your wings drive the scavengers back. A patch of bare stone opens below.", "field_break", "Thunderclap pushes a cone ahead of you. Face away from your landing spot."),
                new Answer("Take the impact", "You fold around the smallest hatchling and roll along the shale.", "field_tuck", "Tuck and Roll gives a short brace and a longer slow fall. Time it near the ground.")))
    );

    public static int mark(int before, String race, String gift, String lesson, String cast) {
        if (lesson.isEmpty() || cast.isEmpty()) return before;
        return before | (cast.equals("birth_"+race) ? 1 : cast.equals(gift) ? 2 : cast.equals(lesson) ? 4 : 0);
    }
    public static String reward(String race) {
        return switch (race) {
            case "human" -> "field_knock";
            case "dragon" -> "field_kiln";
            case "demon" -> "field_switchback";
            default -> "";
        };
    }

    public record Seal(Kind kind, Answer answer, String memory) {}
    public static String encode(Kind kind, int answer, String memory, int rolls) {
        return kind.id()+"|"+answer+"|"+memory+"|"+rolls;
    }
    public static Seal decode(String value, int rolls) {
        if (value == null || value.length() > 96) return null;
        String[] fields = value.split("[|]", -1);
        if (fields.length != 4 || fields[2].isEmpty() || !Integer.toString(rolls).equals(fields[3])) return null;
        for (Kind kind : KINDS) if (kind.id().equals(fields[0])) {
            for (int i = 0; i < kind.answers().size(); i++)
                if (Integer.toString(i).equals(fields[1])) return new Seal(kind, kind.answers().get(i), fields[2]);
        }
        return null;
    }

    /** Launch check (Claude): every body, answer and reward points at real abilities, seals round-trip, and the first lesson pays exactly once in any cast order. */
    public static String selfTest() {
        StringBuilder bad = new StringBuilder();
        int seals = 0;
        for (Kind k : KINDS) {
            if (!eternia.progress.Abilities.ALL.containsKey("birth_" + k.id())) bad.append(" no birth_").append(k.id());
            String reward = reward(k.id());
            if (!eternia.progress.Abilities.ALL.containsKey(reward)) bad.append(" no reward ").append(reward);
            for (int a = 0; a < k.answers().size(); a++) {
                Answer ans = k.answers().get(a);
                Seal s = decode(encode(k, a, "hearth_guard", 1), 1);
                if (s == null || s.kind() != k || s.answer() != ans) bad.append(" seal ").append(k.id()).append(a);
                else seals++;
                if (decode(encode(k, a, "hearth_guard", 1), 0) != null) bad.append(" stale seal accepted ").append(k.id());
                if (!eternia.progress.Abilities.ALL.containsKey(ans.scroll())) bad.append(" no lesson ").append(ans.scroll());
            }
            String[] casts = {"birth_" + k.id(), "gift_x", "lesson_x"};
            int[][] orders = {{0,1,2},{0,2,1},{1,0,2},{1,2,0},{2,0,1},{2,1,0}};
            for (int[] o : orders) {
                int m = 0, rewards = 0;
                for (int step = 0; step < 5; step++) {
                    int before = m;
                    if (before == 7) continue;
                    m = mark(m, k.id(), "gift_x", "lesson_x", casts[o[step % 3]]);
                    if (m == 7 && before != 7) rewards++;
                }
                if (rewards != 1) bad.append(" lesson paid ").append(rewards).append("x for ").append(k.id());
            }
        }
        return "first breath: " + KINDS.size() + " bodies, " + seals + " seals round-trip" + (bad.length() == 0 ? ", lesson pays once in all orders, all ids real" : " PROBLEMS:" + bad);
    }
}
