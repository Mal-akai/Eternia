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
        String word = PlayerWord.key(p);
        return ALL.values().stream().filter(pk -> pk.word().equals(word) && usable(pk)).toList();
    }

    /** What one roll offers: an ability package, or a Mythic ability (exactly one of the two is set). */
    public record Offer(Pack pack, eternia.mythic.Mythic.Power mythic) {
        public String id() { return pack != null ? pack.id() : mythic.id(); }
        public String name() { return pack != null ? pack.name() : mythic.name(); }
        /** The skill it starts with. */
        public String first() { return pack != null ? pack.skills().get(0).cast() : mythic.skills().get(0).id(); }
        public String preview() { return pack != null ? Packages.preview(pack) : eternia.mythic.Mythic.preview(mythic); }
        public String rarity() { return PowerRarity.label(PowerRarity.ability(id())).replace(" (draft)", ""); }
    }
    private static Offer resolve(String id) {
        var pack = ALL.get(id); var mythic = eternia.mythic.Mythic.ALL.get(id);
        return pack != null && usable(pack) ? new Offer(pack, null) : mythic != null ? new Offer(null, mythic) : null;
    }

    /**
     * The single ability offered for this roll (GOD/Noxys, 23 Dec 2026): a soul sees three abilities in all, one
     * per roll. The rarity is rolled first ({@link BirthOdds}), then an ability of that rarity, and the soul's hidden
     * Word follows the ability. The result is saved, so logging out never rolls again.
     */
    public static Offer offer(ServerPlayer p) {
        var j = PlayerPoints.journal(p);
        int roll = j.getIntOr("creationRerolls", 0) + 1;
        var saved = resolve(j.getStringOr("offer", ""));
        if (saved != null && j.getIntOr("offerRoll", 0) == roll) return saved;
        // A soul that already knows its Word keeps it; anyone else gets the Word of the ability they roll.
        boolean fixed = PlayerWord.stage(p) > 0 || eternia.word.Words.known(p);
        var made = roll(p, 1 + java.util.concurrent.ThreadLocalRandom.current().nextInt(100), fixed);
        if (made == null) return null;
        j.putString("offer", made.id());
        j.putInt("offerRoll", roll);
        j.putString("offersSeen", j.getStringOr("offersSeen", "") + made.id() + ",");
        PlayerPoints.save(p);
        return made;
    }

    static Offer roll(ServerPlayer p, int d100, boolean fixed) {
        var seen = java.util.Set.of(PlayerPoints.journal(p).getStringOr("offersSeen", "").split(","));
        String word = PlayerWord.key(p);
        var taken = PlayerWord.takenByOthers(p);
        var pool = new java.util.EnumMap<PowerRarity, List<Offer>>(PowerRarity.class);
        for (var pk : ALL.values()) {
            if (pk.rarity() == null || !usable(pk) || seen.contains(pk.id())) continue;
            if (fixed ? !pk.word().equals(word) : taken.contains(pk.word()) || !PlayerWord.rollable(pk.word())) continue;
            pool.computeIfAbsent(pk.rarity().rarity(), k -> new ArrayList<>()).add(new Offer(pk, null));
        }
        for (var w : eternia.mythic.Mythic.ALL.values())
            if (!seen.contains(w.id()) && eternia.mythic.Mythic.held(p) != w) pool.computeIfAbsent(PowerRarity.MYTHIC, k -> new ArrayList<>()).add(new Offer(null, w));
        var rarity = BirthOdds.settle(BirthOdds.on(d100), pool.keySet());
        if (rarity == null) return offers(p).stream().findFirst().map(pk -> new Offer(pk, null)).orElse(null);   // every Word is held
        var from = pool.get(rarity);
        var made = from.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(from.size()));
        if (made.pack() != null && !fixed) PlayerWord.become(p, made.pack().word());
        return made;
    }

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
            lines.add(when + "  /  " + a.name() + "\n" + a.cost() + " " + a.fuel() + "   ·   " + seconds
                + "s cooldown\n" + effect.replace('\n', ' '));
        }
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
        // The birth roll: which rarity each d100 result really gives this soul, and that no package is left unrated.
        var gives = new java.util.EnumMap<PowerRarity, Integer>(PowerRarity.class);
        String word = PlayerWord.key(p);
        for (int d = 1; d <= 100; d++) gives.merge(PowerRarity.ability(roll(p, d, false).id()).rarity(), 1, Integer::sum);
        PlayerWord.become(p, word);
        long unrated = ALL.values().stream().filter(x -> x.rarity() == null).count();
        return "birth roll " + (gives.getOrDefault(PowerRarity.MYTHIC, 0) == 5 && unrated == 0 ? "passed" : "FAILED") + " " + gives + ", " + unrated + " unrated; packages: " + ALL.size() + " loaded, " + usable + " usable, " + casts + " executable skills; offered "
            + offers.stream().map(Pack::name).toList() + "; " + offers.get(0).name() + " starts with " + start + " skill(s), mastered " + all;
    }
}
