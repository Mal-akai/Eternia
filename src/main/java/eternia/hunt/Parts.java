package eternia.hunt;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Monster parts and elemental motes, read from eternia/registry/monster_parts.json. Their names are provisional and
 * live in that file; tools/generate_creatures.py writes the drops from it and tools/generate_hunts.py the art,
 * names and recipes.
 */
public final class Parts {
    private Parts() {}

    public record Drop(String creature, int min, int max, float chance) {}
    public record Def(String id, String rarity, List<Drop> drops, String makes) {}

    static final Map<String, Def> ALL = load();
    static final Map<String, DeferredItem<Item>> ITEMS = new LinkedHashMap<>();

    /** A part taken from a creature, as smiths and bounties want them. */
    public static boolean is(net.minecraft.world.item.ItemStack s) { return s.getItem() instanceof PartItem || eternia.boss.Spoils.boss(s) != null; }
    static void register() {
        for (Def d : ALL.values())
            ITEMS.put(d.id(), Hunts.ITEMS.registerItem(d.id(), p -> new PartItem(p, d),
                () -> new Item.Properties().rarity(Rarity.valueOf(d.rarity().toUpperCase(Locale.ROOT)))));
    }

    static JsonObject registry(String file) {
        try (var in = Parts.class.getResourceAsStream("/eternia/registry/" + file)) {
            if (in == null) throw new IllegalStateException("missing " + file);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("Eternia: bad " + file + ": " + e.getMessage(), e);
        }
    }

    private static Map<String, Def> load() {
        var out = new LinkedHashMap<String, Def>();
        for (var el : registry("monster_parts.json").getAsJsonArray("parts")) {
            var o = el.getAsJsonObject();
            var drops = new ArrayList<Drop>();
            for (var x : o.getAsJsonArray("drops")) {
                var d = x.getAsJsonObject();
                drops.add(new Drop(d.get("creature").getAsString(), d.get("min").getAsInt(), d.get("max").getAsInt(), d.get("chance").getAsFloat()));
            }
            String id = o.get("id").getAsString();
            out.put(id, new Def(id, o.get("rarity").getAsString(), List.copyOf(drops), o.has("makes") ? o.get("makes").getAsString() : ""));
        }
        return out;
    }

    /** A part's tooltip names the creatures that carry it, so a recipe always tells you what to hunt. */
    static final class PartItem extends Item {
        final Def def;
        PartItem(Properties p, Def def) { super(p); this.def = def; }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
            var from = Component.literal("From: ");
            for (int i = 0; i < def.drops().size(); i++) {
                if (i > 0) from.append(", ");
                from.append(Component.translatable("entity.eternia." + def.drops().get(i).creature()));
            }
            lines.accept(from.withStyle(ChatFormatting.GRAY));
            if (!def.makes().isEmpty()) lines.accept(Component.literal("Makes: ").append(Component.translatable("item.eternia." + def.makes())).withStyle(ChatFormatting.BLUE));
            super.appendHoverText(stack, context, display, lines, flag);
        }
    }
}
