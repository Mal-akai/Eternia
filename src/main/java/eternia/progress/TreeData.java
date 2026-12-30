package eternia.progress;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * The soul tree, read from {@code eternia/registry/soul_tree.json}. Content lives in that file, not in code,
 * so new nodes, branches, costs and effects can be authored (by Aristotle or anyone) without programming.
 * The same file is read on the server (rules) and the client (screen).
 */
public final class TreeData {
    private TreeData() {}

    public record Mod(Identifier attribute, double amount, AttributeModifier.Operation operation) {}
    public record Branch(String id, String name, int color) {}
    public record Node(String id, String name, String description, String branch, int cost, int x, int y,
                       List<String> requires, List<Mod> modifiers, String ability, String perk, double amount, int minTao) {}

    public static final Map<String, Branch> BRANCHES = new LinkedHashMap<>();
    public static final Map<String, Node> NODES = new LinkedHashMap<>();
    public static int columns = 1, rows = 1;

    static { load(); }

    private static void load() {
        try (var in = TreeData.class.getResourceAsStream("/eternia/registry/soul_tree.json")) {
            if (in == null) return;
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var b : root.getAsJsonArray("branches")) {
                var o = b.getAsJsonObject();
                BRANCHES.put(o.get("id").getAsString(), new Branch(o.get("id").getAsString(), o.get("name").getAsString(),
                    (int) Long.parseLong(o.get("color").getAsString().replace("#", ""), 16) | 0xff000000));
            }
            for (var n : root.getAsJsonArray("nodes")) {
                var o = n.getAsJsonObject();
                var mods = new ArrayList<Mod>();
                if (o.has("modifiers")) for (var m : o.getAsJsonArray("modifiers")) {
                    var mo = m.getAsJsonObject();
                    mods.add(new Mod(Identifier.parse(mo.get("attribute").getAsString()), mo.get("amount").getAsDouble(),
                        switch (mo.has("operation") ? mo.get("operation").getAsString() : "add_value") {
                            case "add_multiplied_base" -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
                            case "add_multiplied_total" -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
                            default -> AttributeModifier.Operation.ADD_VALUE;
                        }));
                }
                var req = new ArrayList<String>();
                if (o.has("requires")) for (var r : o.getAsJsonArray("requires")) req.add(r.getAsString());
                var node = new Node(o.get("id").getAsString(), o.get("name").getAsString(),
                    o.has("description") ? o.get("description").getAsString() : "", o.get("branch").getAsString(),
                    o.get("cost").getAsInt(), o.get("x").getAsInt(), o.get("y").getAsInt(), List.copyOf(req), List.copyOf(mods),
                    o.has("ability") ? o.get("ability").getAsString() : null,
                    o.has("perk") ? o.get("perk").getAsString() : null, o.has("amount") ? o.get("amount").getAsDouble() : 0,
                    o.has("minTao") ? o.get("minTao").getAsInt() : 0);
                NODES.put(node.id(), node);
                columns = Math.max(columns, node.x() + 1);
                rows = Math.max(rows, node.y() + 1);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Eternia: bad soul_tree.json: " + e.getMessage(), e);
        }
    }

    /** True if every prerequisite of {@code node} is in {@code owned}. */
    public static boolean available(Node node, java.util.Collection<String> owned) {
        return owned.containsAll(node.requires());
    }

    /** What the owned nodes add to one of Eternia's own stats. */
    public static int stat(java.util.Collection<String> owned, String stat) {
        double sum = 0;
        for (String id : owned) { var n = NODES.get(id); if (n != null) for (var m : n.modifiers()) if (m.attribute().getNamespace().equals("eternia") && m.attribute().getPath().equals(stat)) sum += m.amount(); }
        return (int) Math.round(sum);
    }

    /** Sum of a soul perk ("tao_max", "tao_regen", "open_nth") over the owned nodes. */
    public static double perk(java.util.Collection<String> owned, String perk) {
        double sum = 0;
        for (String id : owned) { var n = NODES.get(id); if (n != null && perk.equals(n.perk())) sum += n.amount(); }
        return sum;
    }
}
