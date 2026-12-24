package eternia.rewards;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/**
 * Launch test: loot gives the amounts, enchantments and data it is written with. Minecraft 26.3 reads "modifier" and
 * "condition" and silently ignores the older "functions" and "conditions", so nothing else reports that mistake.
 * CI requires "loot OK".
 */
public final class LootTest {
    private LootTest() {}

    public static String test(ServerLevel w) {
        var bad = new ArrayList<String>();
        int tables = 0;
        // Creature tables (entities/) are generated and checked with the hunting content.
        for (var e : w.getServer().getResourceManager().listResources("loot_table", id -> id.getNamespace().startsWith("eternia") && id.getPath().endsWith(".json") && !id.getPath().contains("/entities/")).entrySet()) {
            tables++;
            try (var in = e.getValue().openAsReader()) { if (old(JsonParser.parseReader(in))) bad.add(e.getKey() + " uses keys 26.3 ignores"); }
            catch (Exception ex) { bad.add(e.getKey() + " " + ex); }
        }
        var starter = roll(w, "eternia:satchels/starter", 1);
        expect(bad, "starter arrows", starter, s -> is(s, "minecraft:arrow") && s.getCount() == 24);
        expect(bad, "starter bread", starter, s -> is(s, "minecraft:bread") && s.getCount() == 16);
        expect(bad, "starter blade", starter, s -> is(s, "minecraft:iron_sword") && s.isEnchanted() && s.getHoverName().getString().equals("Adventurer's Blade"));
        for (String tier : new String[]{"common", "uncommon", "rare", "epic", "legendary", "mythic"}) {
            var loot = roll(w, "eternia:satchels/" + tier, 40);
            expect(bad, tier + " satchel stacks", loot, s -> s.getCount() > 1);
            expect(bad, tier + " satchel enchantments", loot, ItemStack::isEnchanted);
        }
        expect(bad, "Fate Cache gear", roll(w, "eternia:fate/god_gear", 1), ItemStack::isEnchanted);
        for (String t : new String[]{"skill_manual_basic", "skill_manual_advanced"})
            for (ItemStack s : roll(w, "eternia:chests/" + t, 40)) if (data(s, "skill").isEmpty()) { bad.add(t + " gave a blank scroll"); break; }
        var sites = new ArrayList<ItemStack>();
        for (String t : new String[]{"camp", "crypt", "crypt_vault", "den", "labyrinth", "labyrinth_vault", "tower", "vault"}) {
            var loot = roll(w, "eternia:sites/" + t, 60);
            expect(bad, t + " chest stacks", loot, s -> s.getCount() > 1);
            sites.addAll(loot);
        }
        for (int i = 1; i <= 3; i++) { int n = i; expect(bad, "key fragment " + n, sites, s -> s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr("eternia_fragment", 0) == n); }
        for (String t : new String[]{"common", "uncommon", "rare", "epic", "legendary", "mythic", "transcendent", "master"})
            if (roll(w, "eternia_artisans:cutting/" + t, 1).isEmpty()) bad.add("cutting/" + t + " gives nothing");
        return (bad.isEmpty() ? "loot OK: " : "loot FAILED " + bad + ": ") + tables + " tables read";
    }

    private static boolean old(JsonElement e) {
        if (e.isJsonArray()) { for (var x : e.getAsJsonArray()) if (old(x)) return true; return false; }
        if (!e.isJsonObject()) return false;
        var o = e.getAsJsonObject();
        if (o.has("function") || o.has("conditions") || o.has("functions") && !(o.has("type") && o.get("type").getAsString().equals("minecraft:sequence"))) return true;
        for (Map.Entry<String, JsonElement> x : o.entrySet()) if (old(x.getValue())) return true;
        return false;
    }

    private static List<ItemStack> roll(ServerLevel w, String table, int times) {
        var params = new LootParams.Builder(w).withParameter(LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO).create(LootContextParamSets.CHEST);
        var t = w.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(table)));
        var out = new ArrayList<ItemStack>();
        for (int i = 0; i < times; i++) out.addAll(t.getRandomItems(params));
        return out;
    }

    private static String data(ItemStack s, String key) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(key, ""); }
    private static boolean is(ItemStack s, String id) { return BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(id); }
    private static void expect(List<String> bad, String what, List<ItemStack> loot, Predicate<ItemStack> ok) { if (loot.stream().noneMatch(ok)) bad.add(what); }
}
