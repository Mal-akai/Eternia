package eternia.progress;

import com.google.gson.JsonObject;
import eternia.artisans.PlayerPoints;
import eternia.artisans.PlayerWord;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Ability packages (GOD's directive #55, Aristotle's catalog #56 {@code ability_packages.json}): an Ability is a package
 * of related Skills. At creation the player picks one package; it starts with its first skill and the rest unlock with
 * mastery (using the package's skills). The latent Word is never named. PROVISIONAL: mastery thresholds.
 */
public final class Packages {
    private Packages() {}

    /** One package skill: the cast it uses and its unlock tier. */
    public record Skill(String id, String name, String cast, int tier) {
        public PowerRarity.Rating rarity(){return PowerRarity.skill(id);}
        public PowerAuthority.Entry authority(){return PowerAuthority.skill(id);}
    }
    public record Pack(String id, String name, String description, String word, List<Skill> skills) {
        public PowerRarity.Rating rarity(){return PowerRarity.ability(id);}
        public PowerAuthority.Entry authority(){return PowerAuthority.ability(id);}
    }
    public static final Map<String, Pack> ALL = new LinkedHashMap<>();
    /** Mastery (package skill uses) needed for each tier. */
    static final int[] TIER_AT = {0, 25, 100, 250, 500};

    static {
        var root = eternia.word.SpecPowers.readPublic("/eternia/registry/ability_packages.json");
        if (root.has("packages")) for (var el : root.getAsJsonArray("packages")) {
            var o = el.getAsJsonObject();
            var sys = o.getAsJsonObject("systemus");
            if (sys == null) continue;
            String fuel = sys.has("fuel") ? sys.get("fuel").getAsString() : "MANA";
            var skills = new ArrayList<Skill>();
            for (var se : sys.getAsJsonArray("skills")) {
                var s = se.getAsJsonObject();
                int tier = s.has("unlock") ? s.getAsJsonObject("unlock").get("tier").getAsInt() : 0;
                String cast = s.has("castId") ? s.get("castId").getAsString() : s.get("id").getAsString();
                if (!s.has("castId") && s.has("do")) register(s, fuel);
                skills.add(new Skill(s.get("id").getAsString(), s.get("name").getAsString(), cast, tier));
            }
            String desc = o.has("description") ? o.get("description").getAsString()
                : "A family of related skills: " + String.join(", ", skills.stream().map(Skill::name).toList()) + ".";
            ALL.put(o.get("id").getAsString(), new Pack(o.get("id").getAsString(), o.get("name").getAsString(), desc,
                o.has("sourceWord") ? o.get("sourceWord").getAsString() : "", skills));
        }
        Campaign.install();
    }

    /** Registers a package-only skill as a castable ability. */
    static void register(JsonObject s, String fuel) {
        var cast = eternia.word.SpecPowers.cast(s, true, s.get("id").getAsString(), fuel.equalsIgnoreCase("STAMINA"));
        String id = s.get("id").getAsString();
        if (Abilities.ALL.containsKey(id)) return;
        Abilities.ALL.put(id, new Ability(id, s.get("name").getAsString(), s.has("desc") ? s.get("desc").getAsString() : "",
            Ability.Fuel.valueOf(fuel.toUpperCase(Locale.ROOT)), s.get("cost").getAsInt(), s.get("cd").getAsInt() * 20, p -> cast.apply(p, false)));
    }

    /** A package is usable if its first skill exists. */
    static boolean usable(Pack p) { return !p.skills().isEmpty() && Abilities.ALL.containsKey(p.skills().get(0).cast()); }

    /** Preserve catalog order for the index sent back by the client. Never pad with unrelated gifts. */
    public static List<Pack> offers(ServerPlayer p) {
        if (PlayerPoints.journal(p).getBooleanOr("campaignOffers",false))
            return ALL.values().stream().filter(pk -> pk.id().startsWith("campaign_") && !pk.id().equals("campaign_origin")).toList();
        String word = PlayerWord.key(p);
        return ALL.values().stream().filter(pk -> pk.word().equals(word) && !pk.id().equals("campaign_aion") && usable(pk)).toList();
    }

    /**
     * The single ability offered for this roll (GOD/Noxys, 23 Dec 2026): a soul sees three abilities in all, one
     * per roll, never a pick of three each time. The choice among the Word's paths is fixed by the soul and the roll.
     */
    public static Pack offer(ServerPlayer p) {
        var all = offers(p);
        if (all.isEmpty()) return null;
        int roll = PlayerPoints.journal(p).getIntOr("creationRerolls", 0);
        long h = p.getUUID().getLeastSignificantBits() ^ p.getUUID().getMostSignificantBits() * 31 ^ roll * 0x9E3779B97F4A7C15L;
        return all.get((int) Math.floorMod(h, (long) all.size()));
    }

    /** The ability's rarity label, e.g. "Legendary", or "Unrated". */
    public static String rarity(Pack pack) { return PowerRarity.label(PowerRarity.ability(pack.id())).replace(" (draft)", ""); }

    /** One paragraph per technique, in acquisition order. Use the registered cast for actual costs and effects. */
    public static String preview(Pack pack) {
        var lines = new ArrayList<String>();
        for (var skill : pack.skills()) {
            var a = Abilities.ALL.get(skill.cast());
            if (a == null || skill.tier() < 0 || skill.tier() >= TIER_AT.length) continue;
            String when = skill.tier() == 0 ? "At birth" : TIER_AT[skill.tier()] + " successful casts";
            String effect = a.description().split(" \\(Systemus gift", 2)[0];
            String seconds = java.math.BigDecimal.valueOf(a.cooldownTicks()).divide(java.math.BigDecimal.valueOf(20))
                .stripTrailingZeros().toPlainString();
            lines.add(when + "  /  " + a.name() + "\n" + Campaign.price(skill.cast(),skill.tier()) + " ch" + (a.cost()==0 ? "" : " + " + a.cost() + " " + a.fuel()) + "   ·   " + seconds
                + "s cooldown\n" + effect.replace('\n', ' '));
        }
        if (pack.id().equals("campaign_origin")) lines.add("A soul trial can awaken Personal Space. The game master confirms the trial.");
        if (!pack.id().startsWith("campaign_")) lines.add("Backlash • " + TableRules.backlash(pack.word()));
        return String.join("\n\n", lines);
    }

    public static Pack owned(ServerPlayer p) { return ALL.get(PlayerPoints.journal(p).getStringOr("package", "")); }

    public static void choose(ServerPlayer p, Pack pack) { PlayerPoints.journal(p).putString("package", pack.id()); PlayerPoints.save(p); }

    public static int mastery(ServerPlayer p) { return PlayerPoints.journal(p).getIntOr("packageMastery", 0); }

    public static int tier(ServerPlayer p) { return tierAt(mastery(p)); }

    /** The tier reached at a mastery count (also used by the client). */
    public static int tierAt(int m) {
        int t = 0;
        for (int i = 0; i < TIER_AT.length; i++) if (m >= TIER_AT[i]) t = i;
        return t;
    }

    /** Casts the player has from their package. */
    public static List<String> skills(ServerPlayer p) {
        var pack = owned(p);
        var out = new ArrayList<String>();
        if (pack == null) return out;
        int t = tier(p);
        for (var s : pack.skills()) if (s.tier() <= t && Abilities.ALL.containsKey(s.cast()) && !out.contains(s.cast())) out.add(s.cast());
        return out;
    }

    /** Called after a successful cast: a package skill grows mastery and may unlock the next skill. */
    static void used(ServerPlayer p, String cast) {
        var pack = owned(p);
        if (pack == null || pack.skills().stream().noneMatch(s -> s.cast().equals(cast))) return;
        int before = tier(p);
        var d = PlayerPoints.journal(p);
        d.putInt("packageMastery", mastery(p) + 1);
        PlayerPoints.save(p);
        int after = tier(p);
        if (after > before) {
            for (var s : pack.skills()) if (s.tier() == after && Abilities.ALL.containsKey(s.cast())) {
                p.sendSystemMessage(Component.literal("SYSTEMUS • " + pack.name() + " grows: you learned " + s.name() + " [" + PowerRarity.label(s.rarity()) + "].").withColor(0xffce71));
                Progress.autoSlot(p, s.cast());
            }
            Progress.sync(p);
        }
    }

    /** Launch-test: catalog size, usable packages, and a full unlock run on {@code p}. */
    public static String test(ServerPlayer p) {
        long usable = ALL.values().stream().filter(Packages::usable).count();
        long casts = ALL.values().stream().flatMap(x -> x.skills().stream()).filter(s -> Abilities.ALL.containsKey(s.cast())).count();
        var offers = offers(p);
        if (offers.isEmpty()) return "packages: none offered";
        var before = owned(p);
        choose(p, offers.get(0));
        int start = skills(p).size();
        PlayerPoints.journal(p).putInt("packageMastery", 1000);
        int all = skills(p).size();
        PlayerPoints.journal(p).putInt("packageMastery", 0);
        PlayerPoints.journal(p).putString("package", before == null ? "" : before.id());
        return "packages: " + ALL.size() + " loaded, " + usable + " usable, " + casts + " executable skills; offered "
            + offers.stream().map(Pack::name).toList() + "; " + offers.get(0).name() + " starts with " + start + " skill(s), mastered " + all;
    }
}
