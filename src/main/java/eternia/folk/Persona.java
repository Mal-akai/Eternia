package eternia.folk;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;

/**
 * Who someone is. {@code key} is what players' friendships are kept under, {@code kin} someone they live with. A citizen
 * of Veyr keeps theirs; a villager's follows from their id, so nothing has to be saved and every village has one at once.
 */
public record Persona(String key, String name, String temper, String role, String kin, boolean village) {
    static final String[] LEISURE = {"inn", "theatre", "garden", "plaza"};

    String title() { var c = story(); if (c != null) return c.title(); var h = village ? null : Cast.member(key); if (h != null) return "Member of " + h.name(); return village ? switch (role) { case "resident" -> "Villager"; case "child" -> "Child"; default -> Lines.text(Lines.role(role), "title").replace("Master ", "").replace("Huntsman and Trainer", "Fletcher"); } : Lines.text(Lines.role(this), "title"); }

    /** The part they play in Veyr's story, or null. */
    Cast story() { return village ? null : Cast.at(key); }
    /** What they say of this kind: their own words if they have some, else those of their trade. */
    List<String> lines(String kind) { var c = story(); var own = c == null ? List.<String>of() : c.own(kind); return own.isEmpty() ? Lines.strings(village ? Lines.role(role) : Lines.role(this), kind) : own; }
    /** Where they live: "ordel" or another drawn city, or "veyr" for everyone else. Their places begin with the name of their city. */
    String city() { return city(key); }
    /** Which city the owner of this key lives in. Villagers count for Veyr here; ask {@link #village} first. */
    static String city(String key) { for (String city : Lines.CITIES.keySet()) if (key.startsWith(city + "_")) return city; return "veyr"; }

    static Persona of(AbstractVillager v) {
        if (v instanceof Citizen c) return c.who();
        UUID id = v.getUUID();
        var r = RandomSource.create(id.getMostSignificantBits() ^ id.getLeastSignificantBits());
        String role = "resident", race = Being.seen(v).race(), people = race.equals("elf") || race.equals("halfling") ? race : "human";
        if (v.isBaby()) role = "child";
        else if (v instanceof Villager w) {
            var job = BuiltInRegistries.VILLAGER_PROFESSION.getKey(w.getVillagerData().profession().value());
            var known = Lines.at("professions");
            if (job != null && known.has(job.getPath())) role = known.get(job.getPath()).getAsString();
        }
        return new Persona(id.toString(), v.hasCustomName() ? v.getCustomName().getString() : name(r, people) + " " + Lines.pick(Lines.strings(Lines.at("names"), "family"), r),
            Lines.TEMPERS.get(r.nextInt(Lines.TEMPERS.size())), role, name(r, people), true);
    }
    static String name(RandomSource r, String people) { return Lines.pick(Lines.strings(Lines.at("names"), people), r); }
    public String first() { return name.startsWith("King ") ? name : name.split(" ")[0]; }

    /** Fills in the names a line leaves open. */
    String say(String line, String you) { return line.replace("{you}", you).replace("{me}", first()).replace("{kin}", kin.isEmpty() ? "my neighbour" : kin); }
    /** Something in their temper. People with a story say what is theirs to say: always if they have plenty of it, else mostly. */
    String line(String from, RandomSource r, String you) {
        var c = story(); var own = c == null ? List.<String>of() : c.own(from);
        if (!own.isEmpty() && (own.size() > 3 || from.equals("hello") || r.nextInt(3) > 0)) return say(Lines.pick(own, r), you);
        return say(Lines.pick(Lines.strings(Lines.temper(temper), from), r), you);
    }
    List<String> likes() { return Lines.strings(Lines.temper(temper), "gifts"); }
}
