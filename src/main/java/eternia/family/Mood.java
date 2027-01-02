package eternia.family;

import eternia.family.Kin.Person;
import net.minecraft.util.RandomSource;

/** How a relative feels, from 0 to 100. Every Minecraft day something small happens to them; what the family does for them counts more. PROVISIONAL numbers (Claude's draft). */
public enum Mood {
    MISERABLE("miserable", 0, -2), SAD("sad", 20, -1), FINE("fine", 40, 0), HAPPY("happy", 65, 1), OVERJOYED("overjoyed", 88, 2);
    public final String word; final int from;
    /** What it adds to the d20 of a journey. */
    final int roll;
    Mood(String word, int from, int roll) { this.word = word; this.from = from; this.roll = roll; }
    static Mood of(int n) { var m = MISERABLE; for (var x : values()) if (n >= x.from) m = x; return m; }

    private record Event(String what, int by) {}
    private static final Event[] DAYS = {
        new Event("I slept like a stone", 12), new Event("I found a coin in my shoe", 9), new Event("a cat sat on me, on purpose", 14), new Event("somebody said my hair looks good", 10), new Event("I dreamed that I could fly", 11), new Event("the bread came out perfect", 8),
        new Event("nothing happened, and it was lovely", 5), new Event("I lost a sock", -7), new Event("I slept badly", -10), new Event("a goose looked at me", -9), new Event("it is one of those days", -12), new Event("I stubbed the same toe twice", -11), new Event("I said 'you too' to the baker's 'enjoy your bread'", -8)};
    private static final Event[] SMALL = {new Event("I saw a VERY big snail", 13), new Event("I am taller than yesterday", 11), new Event("I had two breakfasts", 12), new Event("I made a friend. It is a stick", 9), new Event("my stick broke", -10), new Event("I had to wash", -9), new Event("there is a monster under the bed and it snores", -8)};

    /** A new day: back towards the middle, and whatever today brings. */
    static void day(Person c, long today, RandomSource r) {
        if (c.felt == today) return;
        boolean first = c.felt < 0; c.felt = today; if (first) { c.why = ""; return; }
        if (!c.grown() && c.talked >= 0 && c.talked < today - 3) { c.why = "I missed you"; c.mood = Math.max(0, c.mood - 12); return; }
        var of = c.teen() ? DAYS : SMALL; var e = of[r.nextInt(of.length)];
        c.why = e.what; c.mood = Math.clamp(c.mood + (55 - c.mood) / 4 + e.by, 0, 100);
    }
    static void add(Person c, int n, String why) { c.mood = Math.clamp(c.mood + n, 0, 100); if (!why.isEmpty()) c.why = why; }
}
