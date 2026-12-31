package eternia.folk;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eternia.economy.Money;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** Everything people say, sell and ask for: eternia/registry/folk.json. */
final class Lines {
    private Lines() {}
    static final JsonObject ALL = read();
    static final List<String> TEMPERS = List.copyOf(ALL.getAsJsonObject("tempers").keySet());

    /** How far a friendship goes: the points it needs and what it is called. */
    record Level(int at, String title, String line) {}
    static final List<Level> LEVELS = array(ALL, "levels").asList().stream().map(JsonElement::getAsJsonObject)
        .map(o -> new Level(o.get("at").getAsInt(), text(o, "title"), text(o, "line"))).toList();

    /** Something a person asks for: things to bring, or words to carry to someone with the role {@code to}. */
    record Favour(String id, List<String> roles, String item, int count, String to, int coins, String ask, String thanks, String reply) {
        boolean isTo(Persona who) { return carries() && (to.equals(who.role()) || who.story() != null && to.equals(who.story().id())); }
        boolean carries() { return !to.isEmpty(); }
        boolean wants(ItemStack s) { return !carries() && matches(item, s); }
        String what() { return count + " " + (item.startsWith("#") ? item.substring(item.indexOf(':') + 1).replace('_', ' ') : new ItemStack(Lines.item(item)).getHoverName().getString()); }
    }
    static final List<Favour> FAVOURS = array(ALL, "favours").asList().stream().map(JsonElement::getAsJsonObject).map(Lines::favour).toList();
    static Favour favour(JsonObject o) {
        return new Favour(text(o, "id"), strings(o, "roles"), text(o, "item"), o.has("count") ? o.get("count").getAsInt() : 0, text(o, "to"), o.get("coins").getAsInt(), text(o, "ask"), text(o, "thanks"), text(o, "reply"));
    }
    static Favour favour(String id) { return FAVOURS.stream().filter(f -> f.id.equals(id)).findFirst().orElse(null); }

    private static JsonObject read() {
        try (var in = Lines.class.getResourceAsStream("/eternia/registry/folk.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) { throw new IllegalStateException("folk.json", e); }
    }
    private static JsonArray array(JsonObject o, String key) { return o != null && o.has(key) ? o.getAsJsonArray(key) : new JsonArray(); }
    static String text(JsonObject o, String key) { return o != null && o.has(key) ? o.get(key).getAsString() : ""; }
    static List<String> strings(JsonObject o, String key) { return array(o, key).asList().stream().map(JsonElement::getAsString).toList(); }
    /** The object at this path, or null. */
    static JsonObject at(String... path) { var o = ALL; for (String s : path) { if (o == null || !o.has(s)) return null; o = o.getAsJsonObject(s); } return o; }
    static String pick(List<String> from, RandomSource r) { return from.isEmpty() ? "" : from.get(r.nextInt(from.size())); }

    static JsonObject role(String id) { var o = at("roles", id); return o != null ? o : at("roles", "resident"); }
    static JsonObject temper(String id) { var o = at("tempers", id); return o != null ? o : at("tempers", "cheerful"); }
    static List<List<String>> lists(String key) { return array(ALL, key).asList().stream().map(e -> e.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList()).toList(); }

    static Item item(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)); }
    static boolean matches(String want, ItemStack s) {
        return !s.isEmpty() && (want.startsWith("#") ? s.is(TagKey.create(Registries.ITEM, Identifier.parse(want.substring(1)))) : BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(want));
    }

    /** A shelf, from lines such as "16 minecraft:wheat > 1 silver x4": what you pay, what you get and how often a day. */
    static List<MerchantOffer> trades(String role) {
        var out = new ArrayList<MerchantOffer>();
        for (String line : strings(at("roles", role), "trades")) {
            String[] sides = line.split(" > "), get = sides[1].split(" "), pay = sides[0].split(" ");
            var cost = goods(pay[1], Integer.parseInt(pay[0]));
            out.add(new MerchantOffer(new ItemCost(cost.getItem(), cost.getCount()), goods(get[1], Integer.parseInt(get[0])), Integer.parseInt(get[2].substring(1)), 0, 0f));
        }
        return out;
    }
    private static ItemStack goods(String id, int n) {
        if (Money.Coin.from(id) != null) return new ItemStack(Money.item(Money.Coin.from(id)), n);
        if (id.startsWith("potion:")) return PotionContents.createItemStack(Items.POTION, BuiltInRegistries.POTION.get(Identifier.withDefaultNamespace(id.substring(7))).orElseThrow());
        var i = item(id);
        if (i == Items.AIR) throw new IllegalStateException("folk.json sells " + id + ", which does not exist");
        return new ItemStack(i, n);
    }
}
