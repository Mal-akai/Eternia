package eternia.settle;

import eternia.economy.Money;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;

/** What the city page may know without asking the server: names, prices and what a building costs. */
public final class Shown {
    private Shown() {}
    public static final String[] STUFF = {"wood", "stone", "food", "metal"};
    public static final int CLAIM = Rules.CLAIM;
    public record Kind(String id, String title, String icon, int stage, String gives, int[] cost, String guard, String way) {}
    public static List<Kind> kinds(String land) {
        var out = new ArrayList<Kind>();
        for (var k : Rules.KINDS.values()) { var c = Plans.get(k.id(), land).cost(); out.add(new Kind(k.id(), k.title(), k.icon(), k.stage(), k.gives(), new int[] {c.getOrDefault(Stuff.WOOD, 0), c.getOrDefault(Stuff.STONE, 0), c.getOrDefault(Stuff.FOOD, 0), c.getOrDefault(Stuff.METAL, 0)}, k.guard(), k.way())); }
        return out;
    }
    public static ItemStack icon(String id) { return new ItemStack(Rules.item(id)); }
    public static String icon(String stuff, String land) { return stuff.equals("wood") ? "minecraft:" + Draft.Palette.of(land).wood() + "_log" : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(Stuff.of(stuff).icon()).toString(); }
    public static String title(String stuff) { return Stuff.of(stuff).title(); }
    public static String stage(int n) { return Rules.STAGES.get(n).title(); }
    public static int sixteen(String stuff) { return 16 * Stuff.of(stuff).worth(); }
    /** A lot, what it costs and what Veyr pays for it. */
    public static int[] prices(int i) { var k = Stuff.values()[i]; return new int[] {k.lot, k.buy, k.sell}; }
    public static String coins(long copper) { return Money.format(copper); }
}
