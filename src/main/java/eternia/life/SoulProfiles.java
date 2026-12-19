package eternia.life;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Species-typical soul capacity, from the packaged table eternia/registry/creature_souls.json
 * (entity id -> typical maximum Tao). Unlisted creatures fall back to a size-based estimate, since health is
 * a loose indicator of how much a body can hold. One table for every creature, dragons and future races included.
 *
 * PROVISIONAL BALANCE: table values and the fallback ratio are placeholders until species are authored.
 */
public final class SoulProfiles {
    private SoulProfiles() {}
    /** Fallback: typical capacity per point of maximum health for creatures not in the table. */
    public static final double TAO_PER_HEALTH = 5.0;
    private static final Map<String, Integer> TABLE = load();

    public static int typical(String entityId, float maxHealth) {
        Integer v = TABLE.get(entityId);
        return v != null ? v : (int) Math.max(1, Math.round(maxHealth * TAO_PER_HEALTH));
    }

    public static boolean listed(String entityId) { return TABLE.containsKey(entityId); }

    private static Map<String, Integer> load() {
        var out = new HashMap<String, Integer>();
        var in = SoulProfiles.class.getClassLoader().getResourceAsStream("eternia/registry/creature_souls.json");
        if (in == null) return Map.copyOf(out);
        try (var r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("typical_tao");
            for (var e : root.entrySet()) out.put(e.getKey(), Math.max(1, e.getValue().getAsInt()));
        } catch (Exception e) {
            throw new IllegalStateException("Eternia: invalid creature_souls.json", e);
        }
        return Map.copyOf(out);
    }
}
