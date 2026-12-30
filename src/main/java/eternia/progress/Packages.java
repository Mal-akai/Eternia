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
 * Abilities and their Skills. {@code word_abilities.json} names the Abilities (approved by GOD/Noxys, 24 Dec
 * 2026). A Word has one or several; each holds the skills of its packages (all of the Word's, unless it lists some) in Aristotle's catalog, {@code ability_packages.json}. A soul is
 * born with the first skill and the rest open as the ability levels up ({@link AbilityLevel}). The latent Word is never
 * named. PROVISIONAL: the order skills unlock in.
 */
public final class Packages {
    private Packages() {}

    /** One package skill: the cast it uses and its unlock tier. */
    public record Skill(String id, String name, String cast, int tier) {
        public PowerRarity.Rating rarity(){return PowerRarity.skill(id);}
        public PowerAuthority.Entry authority(){return PowerAuthority.skill(id);}
    }
    /** What an ability does with its element. Only a battery stores, and a battery never creates what it stores. */
    public enum Build {
        /** Emission and control are the lesser forms, at Rare and Epic; generation and manipulation start at Unique. */
        EMITTER("Emission"), CONTROLLER("Control"), BATTERY("Living battery"), GENERATOR("Generation"), MANIPULATOR("Manipulation"),
        /** What generation, manipulation and living batteries evolve into (GOD/Noxys, 24 Dec 2026). */
        EMBODIMENT("Embodiment"), LORDSHIP("Lordship"), VESSEL("Living vessel"),
        /** Unique builds with rules of their own ({@link eternia.unique}). */
        DIVISION("Division"), BINDING("Contracts"),
        /** What those two evolve into. */
        COMPANY("Company"), COURT("Court"),
        SUPPORT("Support"), BODY("Body"), MIND("Mind"), SENSE("Sense"), CURSE("Curse");
        public final String label;
        Build(String label) { this.label = label; }
    }
    public record Pack(String id, String name, String description, String word, Build build, List<Skill> skills, Builds.Rules rules, int form, Passive passive) {
        Pack(String id, String name, String description, String word, Build build, List<Skill> skills, Builds.Rules rules) { this(id, name, description, word, build, skills, rules, 0, null); }
        public PowerRarity.Rating rarity(){return PowerRarity.ability(id);}
        public PowerAuthority.Entry authority(){return PowerAuthority.ability(id);}
    }
    /** The abilities, by id. */
    public static final Map<String, Pack> ALL = new LinkedHashMap<>();
    /** The catalog's packages. Their skills belong to {@link #ALL}; characters made before 24 Dec 2026 saved one of these. */
    static final Map<String, Pack> CATALOG = new LinkedHashMap<>();
    /** Entries of {@link #ALL} that are skills rather than abilities (GOD/Noxys, 24 Dec 2026): never rolled, never evolving. */
    static final java.util.Set<String> SKILLS = new java.util.HashSet<>();
    /** Abilities that take the place of their Word's old packages without using their skills. */
    static final java.util.Set<String> NEW = new java.util.HashSet<>();
    /** Evolved abilities, by "id@form". Each form keeps the skills of the one before, already open, and adds its own. */
    static final Map<String, Pack> FORMS = new LinkedHashMap<>();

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
            CATALOG.put(o.get("id").getAsString(), new Pack(o.get("id").getAsString(), o.get("name").getAsString(), desc,
                o.has("sourceWord") ? o.get("sourceWord").getAsString() : "", null, skills, Builds.Rules.NONE));
        }
        var abilities = eternia.word.SpecPowers.readPublic("/eternia/registry/word_abilities.json");
        var entries = new ArrayList<JsonObject>();
        if (abilities.has("abilities")) for (var el : abilities.getAsJsonArray("abilities")) entries.add(el.getAsJsonObject());
        entries.sort(java.util.Comparator.comparing(o -> !o.has("skill")));   // skills first, since abilities teach them
        for (var o : entries) {
            String word = o.get("sourceWord").getAsString();
            var only = new ArrayList<String>();
            if (o.has("packages")) for (var id : o.getAsJsonArray("packages")) only.add(id.getAsString());
            var packs = CATALOG.values().stream().filter(x -> only.isEmpty() ? x.word().equals(word) : only.contains(x.id())).toList();
            ALL.put(o.get("id").getAsString(), new Pack(o.get("id").getAsString(), o.get("name").getAsString(), o.get("description").getAsString(),
                word, Build.valueOf(o.get("build").getAsString()), learn(o.has("skills") ? own(o.getAsJsonArray("skills")) : gather(packs), o), Builds.Rules.read(o.getAsJsonObject("rules"))));
            if (o.has("replaces")) NEW.add(o.get("id").getAsString());
            if (o.has("skill") && o.get("skill").getAsBoolean()) SKILLS.add(o.get("id").getAsString());
            if (o.has("evolves")) evolve(ALL.get(o.get("id").getAsString()), o.getAsJsonArray("evolves"));
        }
        // Additional named paths reuse the real catalog casts. Keep stable skill IDs
        // so editing the catalog order cannot change a saved character.
        var index = new LinkedHashMap<String, Skill>();
        for (var old : CATALOG.values()) for (var skill : old.skills()) index.put(skill.id(), skill);
        var paths = eternia.word.SpecPowers.readPublic("/eternia/registry/gift_paths.json");
        for (var el : paths.getAsJsonArray("paths")) {
            var path = el.getAsJsonObject();
            String id = path.get("id").getAsString(), word = path.get("word").getAsString();
            var listed = path.getAsJsonArray("skills");
            // A path with skills of its own (eternia.unique.Laws) writes them out; the others name catalog skills.
            boolean written = listed.get(0).isJsonObject();
            var skills = written ? own(listed) : new ArrayList<Skill>();
            if (!written) for (var key : listed) {
                var skill = java.util.Objects.requireNonNull(index.get(key.getAsString()), id);
                int rank = Math.min((skills.size() + 1) / 2, AbilityLevel.LAST_TIER);
                skills.add(new Skill(skill.id(), skill.name(), skill.cast(), rank));
            }
            ALL.put(id, new Pack(id, path.get("name").getAsString(), path.get("description").getAsString(), word,
                Build.valueOf(path.get("build").getAsString()), skills, Builds.Rules.read(path.getAsJsonObject("rules"))));
        }
    }

    private static void evolve(Pack from, com.google.gson.JsonArray forms) {
        String id = from.id();
        for (var el : forms) {
            var o = el.getAsJsonObject();
            var skills = new ArrayList<Skill>();
            for (var s : from.skills()) skills.add(new Skill(s.id(), s.name(), s.cast(), 0));
            int tier = 0;
            for (var se : o.getAsJsonArray("skills")) {   // at levels 10 and 50
                var s = se.getAsJsonObject();
                register(s, "MANA");
                skills.add(new Skill(s.get("id").getAsString(), s.get("name").getAsString(), s.get("id").getAsString(), 1 + 2 * tier++));
            }
            int form = from.form() + 1;
            from = new Pack(id + "@" + form, o.get("name").getAsString(), from.description(), from.word(), Build.valueOf(o.get("build").getAsString()),
                skills, from.rules(), form, o.has("passive") ? Passive.valueOf(o.get("passive").getAsString()) : null);
            FORMS.put(from.id(), from);
        }
    }

    /** What this ability becomes at level 100, or null. */
    static Pack next(Pack pack) { return FORMS.get(pack.id().split("@")[0] + "@" + (pack.form() + 1)); }

    /** At level 100 the ability becomes its next form: every skill stays, the level starts again at 1. */
    static boolean evolve(ServerPlayer p) {
        var pack = owned(p);
        var next = pack == null || level(p) < AbilityLevel.MAX ? null : next(pack);
        if (next == null) return false;
        var j = PlayerPoints.journal(p);
        j.putInt("abilityForm", next.form());
        j.putInt("packageMastery", 0);
        PlayerPoints.save(p);
        p.sendSystemMessage(Component.literal("SYSTEMUS • " + pack.name() + " has evolved into " + next.name() + "."
            + (next.passive() == null ? "" : " " + next.passive().text)).withColor(0xffce71));
        p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.2f);
        Progress.sync(p);
        eternia.guide.Guide.mark(p, "evolve");
        return true;
    }

    /** Adds the skills this ability teaches from the powers that are skills, spread over levels 10 to 75. */
    private static List<Skill> learn(List<Skill> skills, JsonObject o) {
        if (!o.has("learns")) return skills;
        var ids = o.getAsJsonArray("learns");
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i).getAsString();
            int tier = 1 + i * AbilityLevel.LAST_TIER / ids.size();
            SKILLS.stream().flatMap(x -> ALL.get(x).skills().stream()).filter(s -> s.id().equals(id)).findFirst()
                .ifPresent(s -> skills.add(new Skill(s.id(), s.name(), s.cast(), tier)));
        }
        return skills;
    }

    /** Skills written for one ability: the first at birth, then one at each milestone. */
    private static ArrayList<Skill> own(com.google.gson.JsonArray written) {
        var out = new ArrayList<Skill>();
        for (var el : written) {
            var s = el.getAsJsonObject();
            register(s, "MANA");
            out.add(new Skill(s.get("id").getAsString(), s.get("name").getAsString(), s.get("id").getAsString(), Math.min(out.size(), AbilityLevel.LAST_TIER)));
        }
        return out;
    }

    /**
     * One ability's skills out of its Word's packages: the first package's first skill at birth, then every package's
     * first skill, second skill and so on, two to a tier. A Word with more skills than that leaves the rest at the last tier.
     */
    static List<Skill> gather(List<Pack> packs) {
        var out = new ArrayList<Skill>();
        int most = packs.stream().mapToInt(x -> x.skills().size()).max().orElse(0);
        for (int depth = 0; depth < most; depth++) for (var pack : packs) {
            if (depth >= pack.skills().size()) continue;
            var s = pack.skills().get(depth);
            if (out.stream().anyMatch(x -> x.cast().equals(s.cast()))) continue;
            out.add(new Skill(s.id(), s.name(), s.cast(), Math.min((out.size() + 1) / 2, AbilityLevel.LAST_TIER)));
        }
        return out;
    }

    /** Registers a package-only skill as a castable ability. */
    static void register(JsonObject s, String fuel) {
        String id = s.get("id").getAsString();
        if (Abilities.ALL.containsKey(id)) return;
        java.util.function.Predicate<ServerPlayer> own = p -> eternia.unique.Uniques.cast(id, p);   // "native": what it does is code
        var data = s.has("native") ? null : eternia.word.SpecPowers.cast(s, true, id, fuel.equalsIgnoreCase("STAMINA"));
        String facts = eternia.word.SkillText.of(s), written = s.has("desc") ? s.get("desc").getAsString() : "";
        Abilities.ALL.put(id, new Ability(id, s.get("name").getAsString(), facts.isEmpty() ? written : facts,
            Ability.Fuel.valueOf(fuel.toUpperCase(Locale.ROOT)), s.get("cost").getAsInt(), s.get("cd").getAsInt() * 20, p -> data == null ? own.test(p) : data.apply(p, false)));
    }

    /** A package is usable if its first skill exists. */
    /** True for entries that are skills, not abilities. */
    public static boolean isSkill(String id) { return SKILLS.contains(id); }
    static boolean usable(Pack p) { return !p.skills().isEmpty() && Abilities.ALL.containsKey(p.skills().get(0).cast()); }

    /** What this soul's own Word gives: its ability, or the catalog's packages while the Word still waits for its sheet. */
    public static List<Pack> offers(ServerPlayer p) {
        String word = PlayerWord.key(p);
        var own = ALL.values().stream().filter(pk -> pk.word().equals(word) && usable(pk)).toList();
        return !own.isEmpty() ? own : CATALOG.values().stream().filter(pk -> pk.word().equals(word) && usable(pk)).toList();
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
    /** An ability, or one of the catalog's packages for a character or saved offer that names one. */
    static Pack byId(String id) { return ALL.containsKey(id) ? ALL.get(id) : FORMS.getOrDefault(id, CATALOG.get(id)); }

    static Offer resolve(String id) {
        var pack = byId(id); var mythic = eternia.mythic.Mythic.ALL.get(id);
        return pack != null && usable(pack) ? new Offer(pack, null) : mythic != null ? new Offer(null, mythic) : null;
    }

    /** First card for older callers and saves. */
    public static Offer offer(ServerPlayer p) {
        return GiftRolls.current(p).stream().findFirst().orElse(null);
    }

    static Offer roll(ServerPlayer p, int d100, boolean fixed) {
        var seen = new java.util.HashSet<>(java.util.Arrays.asList(PlayerPoints.journal(p).getStringOr("offersSeen", "").split(",")));
        String word = PlayerWord.key(p);
        var taken = PlayerWord.takenByOthers(p);
        var pool = new java.util.EnumMap<PowerRarity, List<Offer>>(PowerRarity.class);
        for (var pk : ALL.values()) {
            if (pk.rarity() == null || !usable(pk) || seen.contains(pk.id())) continue;
            // Someone who already knows a Word that only gives a skill still gets it, since there is nothing else to give.
            if (SKILLS.contains(pk.id()) && (!fixed || ALL.values().stream().anyMatch(x -> x.word().equals(word) && !SKILLS.contains(x.id())))) continue;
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

    /**
     * What a player reads before choosing: what the ability is, where it is strong and weak, its first skill in full, and
     * what every later skill does with the level that opens it. Marked up for {@link eternia.text.Emphasis}.
     */
    public static String preview(Pack pack) {
        var lines = new ArrayList<String>();
        lines.add(pack.description());
        double might = Might.rarity(pack);
        if (might > 0) lines.add("{+" + PowerRarity.ability(pack.id().split("@")[0]).rarity().label() + ": +" + Might.percent(might) + "% damage on its skills.}");
        String rules = pack.rules().text();
        if (!rules.isEmpty()) lines.add(rules.replaceAll("(?m)^(Weaker: .+|Price: .+)$", "{-$1}").replaceAll("(?m)^(Stronger: .+)$", "{+$1}"));
        String buffs = Buffs.preview(pack);
        if (!buffs.isEmpty()) lines.add(buffs);
        var later = new ArrayList<String>();
        for (var skill : pack.skills().stream().sorted(java.util.Comparator.comparingInt(Skill::tier)).toList()) {
            // Use the registered cast for actual costs and effects.
            var a = Abilities.ALL.get(skill.cast());
            if (a == null || skill.tier() < 0 || skill.tier() > AbilityLevel.LAST_TIER) continue;
            String effect = a.description().split(" \\(Systemus gift", 2)[0].replace('\n', ' ');
            if (skill.tier() > 0) { later.add("**Level " + AbilityLevel.MILESTONES[skill.tier()] + ": " + a.name() + "**\n" + effect); continue; }
            String seconds = java.math.BigDecimal.valueOf(a.cooldownTicks()).divide(java.math.BigDecimal.valueOf(20))
                .stripTrailingZeros().toPlainString();
            String fuel = a.fuel().name().charAt(0) + a.fuel().name().substring(1).toLowerCase(Locale.ROOT);
            lines.add("**You start with: " + a.name() + "**\n" + effect + "\nCosts " + a.cost() + " " + fuel + ", ready again after " + seconds + " seconds.");
        }
        if (!later.isEmpty()) lines.add("**LEARNED AS IT LEVELS UP**\n" + String.join("\n", later));
        return String.join("\n\n", lines);
    }

    private static boolean holds(Pack ability, Pack old) {
        return ability.skills().stream().anyMatch(s -> s.cast().equals(old.skills().get(0).cast()));
    }

    /** The player's ability. A character made with one of the old packages has the ability that now holds its skills. */
    public static Pack owned(ServerPlayer p) {
        var base = born(p);
        int form = PlayerPoints.journal(p).getIntOr("abilityForm", 0);
        return base == null || form == 0 ? base : FORMS.getOrDefault(base.id() + "@" + form, base);
    }
    /** The ability as it was before any evolution. */
    private static Pack born(ServerPlayer p) {
        var saved = byId(PlayerPoints.journal(p).getStringOr("package", ""));
        return saved == null || ALL.containsKey(saved.id()) ? saved
            : ALL.values().stream().filter(x -> !x.id().startsWith("path_") && x.word().equals(saved.word()) && holds(x, saved)).findFirst()
            // An ability made new for this Word doesn't hold the old skills; the character keeps them beside it (see skills).
            .or(() -> ALL.values().stream().filter(x -> x.word().equals(saved.word()) && NEW.contains(x.id())).findFirst()).orElse(saved);
    }

    public static void choose(ServerPlayer p, Pack pack) { PlayerPoints.journal(p).putString("package", pack.id()); PlayerPoints.journal(p).putInt("abilityForm", 0); PlayerPoints.save(p); }

    public static int mastery(ServerPlayer p) { return PlayerPoints.journal(p).getIntOr("packageMastery", 0); }

    static int tier(ServerPlayer p) { return AbilityLevel.tier(mastery(p)); }
    /** The ability's level, 1 to 100. */
    public static int level(ServerPlayer p) { return AbilityLevel.of(mastery(p)); }

    /** Casts the player has from their package. */
    public static List<String> skills(ServerPlayer p) {
        var pack = owned(p);
        var out = new ArrayList<String>();
        if (pack == null) return out;
        int t = tier(p);
        // An old package's skills stay unlocked at the mastery they always needed, whatever the ability's own order is.
        var old = CATALOG.get(PlayerPoints.journal(p).getStringOr("package", ""));
        for (var from : old == null || old == pack ? List.of(pack) : List.of(old, pack)) for (var s : from.skills())
            if (s.tier() <= t && Abilities.ALL.containsKey(s.cast()) && !out.contains(s.cast())) out.add(s.cast());
        return out;
    }

    /** Called after a successful cast: using an ability's skill levels the ability and may open new skills. */
    static void used(ServerPlayer p, String cast) {
        var pack = owned(p);
        if (pack == null || pack.skills().stream().noneMatch(s -> s.cast().equals(cast))) return;
        int before = tier(p), was = level(p);
        var had = skills(p);
        var d = PlayerPoints.journal(p);
        d.putInt("packageMastery", mastery(p) + (Mastery.human(p) ? MasteryRules.HUMAN : 1));   // humans learn faster
        PlayerPoints.save(p);
        int after = tier(p), level = level(p);
        if (level > was) p.sendOverlayMessage(Component.literal(pack.name() + " is now level " + level).withColor(0xffce71));
        if (level == AbilityLevel.MAX && was < level)
            p.sendSystemMessage(Component.literal("SYSTEMUS • " + pack.name() + " has reached level 100." + (next(pack) == null ? "" : " It can evolve into " + next(pack).name() + ": open Skills in the Codex.")).withColor(0xffce71));
        if (after > before) {
            for (String learned : skills(p)) if (!had.contains(learned)) {
                p.sendSystemMessage(Component.literal("SYSTEMUS • " + pack.name() + " is level " + level + ": you learned " + Abilities.ALL.get(learned).name() + " [" + PowerRarity.label(PowerRarity.skill(learned)) + "].").withColor(0xffce71));
                Progress.autoSlot(p, learned);
            }
            Progress.sync(p);
        }
        if (after > before || level == AbilityLevel.MAX && was < level) Buffs.say(p, pack.name() + " now always gives you:");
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
        // A character made with an old package keeps that package's first skill and now has the whole ability.
        boolean kept = CATALOG.values().stream().filter(x -> usable(x) && ALL.values().stream().anyMatch(y -> !y.id().startsWith("path_") && y.word().equals(x.word()))).allMatch(x -> {
            PlayerPoints.journal(p).putInt("packageMastery", 0);
            choose(p, x);
            return ALL.containsValue(owned(p)) && skills(p).contains(x.skills().get(0).cast()) && owned(p).skills().size() >= x.skills().size();
        });
        PlayerPoints.journal(p).putInt("packageMastery", 0);
        PlayerPoints.journal(p).putString("package", before == null ? "" : before.id());
        // The birth roll: which rarity each d100 result really gives this soul, and that no package is left unrated.
        var gives = new java.util.EnumMap<PowerRarity, Integer>(PowerRarity.class);
        String word = PlayerWord.key(p);
        int skillsRolled = 0;
        for (int d = 1; d <= 100; d++) {
            var made = roll(p, d, false);
            if (SKILLS.contains(made.id())) skillsRolled++;
            gives.merge(PowerRarity.ability(made.id()).rarity(), 1, Integer::sum);
        }
        PlayerWord.become(p, word);
        long unrated = ALL.values().stream().filter(x -> x.rarity() == null).count();
        return "birth roll " + (gives.getOrDefault(PowerRarity.MYTHIC, 0) == 5 && skillsRolled == 0 && SKILLS.size() == 16 && unrated == 0 && kept && usable == ALL.size() ? "passed" : "FAILED") + " " + gives + ", " + unrated + " unrated, " + skillsRolled + " of " + SKILLS.size() + " skills rolled, old characters " + (kept ? "kept" : "LOST") + " their skills; abilities: " + ALL.size() + " loaded, " + usable + " usable, " + casts + " executable skills; offered "
            + offers.stream().map(Pack::name).toList() + "; " + offers.get(0).name() + " starts with " + start + " skill(s), mastered " + all;
    }
}
