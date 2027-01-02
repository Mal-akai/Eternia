package eternia.folk;

import java.util.List;
import net.minecraft.util.RandomSource;

/** Makes people up: a name, a temper, a body and clothes that fit what they do. The same place in the same world always gives the same person. */
public final class Folks {
    private Folks() {}

    /** Goes up when the people of Veyr change, so that a city which is already there changes with them. */
    public static final int EDITION = 2;

    public static void dress(Citizen c, long seed, String slot, String role, String name, String family, int seat) {
        c.edition = EDITION;
        if (Cast.at(slot) instanceof Cast s) { c.become(new Persona(slot, s.name(), s.temper(), s.role(), s.kin(), false), s.look(), s.size(), true); Being.city(c, s.look().ears() ? "elf" : s.size() < .85 ? "halfling" : "human"); return; }
        String city = Persona.city(slot);
        int after = Relatives.rules == null ? 0 : Relatives.rules.left(c, slot);   // how many people with this place have married and left
        seed += after * 7919L;
        var r = RandomSource.create(seed ^ slot.hashCode() * 0x9E3779B97F4A7C15L);
        var home = RandomSource.create(seed ^ (family.isEmpty() ? slot : family).hashCode() * 0xC2B2AE3D27D4EB4FL);
        r.nextInt(); home.nextInt();
        // A family shares its people and its name.
        int kind = home.nextInt(100);
        String people = kind < 12 ? "elf" : kind < 24 ? "halfling" : "human";
        boolean child = role.equals("child"), elf = people.equals("elf"), guard = role.endsWith("guard") || role.equals("captain");
        if (guard && people.equals("halfling")) people = "human";
        var families = Lines.strings(city.equals("veyr") ? Lines.at("names") : Lines.CITIES.get(city), "family");
        String last = Lines.pick(families, home);
        var kin = new String[] {Persona.name(home, people), Persona.name(home, people), Persona.name(home, people)};
        for (int i = 0; i < 9 && (kin[1].equals(kin[0]) || kin[2].equals(kin[0]) || kin[2].equals(kin[1])); i++) { kin[1] = Persona.name(home, people); kin[2] = Persona.name(home, people); }
        while (Cast.named(kin[0] + " " + last) || Cast.named(kin[1] + " " + last) || Cast.named(kin[2] + " " + last)) last = Lines.pick(families, home);
        String first = family.isEmpty() ? Persona.name(r, people) : kin[Math.clamp(seat, 0, 2)];
        while (Cast.named(first + " " + last)) first = Persona.name(r, people);   // there is only one of each
        if (after > 0) { first = Persona.name(r, people); name = ""; }
        String full = name.isEmpty() ? first + " " + last : name.contains(" ") ? name : name + " " + last;
        String temper = switch (role) { case "trainer", "captain" -> "brave"; case "seneschal" -> "proud"; case "ragged" -> "dreamy"; case "banker" -> "greedy"; case "healer" -> "cheerful"; default -> Lines.TEMPERS.get(r.nextInt(Lines.TEMPERS.size())); };
        String suit = switch (role) {
            case "ragged" -> "patched"; case "child" -> r.nextBoolean() ? "tunic" : "gown";
            case "guard" -> "guard"; case "royalguard" -> "royalguard"; case "captain" -> "royalguard"; case "seneschal" -> "regal"; case "monarch" -> "king"; case "househead" -> "robe"; case "official", "deputy" -> "clerk"; case "envoy", "elder" -> "doublet";
            case "housefolk" -> trade(Cast.member(slot)); case "harbourmaster" -> "sailor";
            case "courtmage", "archivist", "bookseller", "mapmaker", "mage" -> "scholar"; case "registrar", "banker", "jeweller" -> "clerk"; case "keeper", "trainer", "woodcutter" -> "hunter"; case "smith", "quarrier", "miner", "engineer", "armourer", "potter" -> "smith";
            case "innkeeper", "baker", "butcher", "greengrocer", "teaseller" -> "aproned"; case "healer", "apothecary" -> "healer"; case "farmer", "gardener" -> "farmer"; case "sailor", "fishmonger" -> "sailor";
            case "merchant", "trader", "tailor", "toymaker", "lampmaker" -> "merchant"; case "storyteller" -> "doublet"; case "florist" -> "gown"; default -> r.nextInt(5) < 2 ? "gown" : "tunic"; };
        if (city.equals("ordel")) suit = river(role, suit, r); else if (city.equals("thessa")) suit = sea(role, suit, r); else if (city.equals("keldran")) suit = hills(role, suit, r); else if (city.equals("harth")) suit = road(role, suit, r); else if (city.equals("serevan")) suit = pass(role, suit, r);
        // The city's guards wear its terracotta, the palace's its blue.
        int dye = role.equals("guard") ? 0 : role.equals("royalguard") ? 2 : role.equals("captain") ? 7 : role.equals("seneschal") ? 5 : Cast.member(slot) instanceof Cast.House h ? h.dye() : -1;
        if (city.equals("ordel")) dye = role.equals("guard") ? 12 : RIVER[r.nextInt(RIVER.length)]; else if (city.equals("thessa")) dye = role.equals("guard") ? 13 : SEA[r.nextInt(SEA.length)]; else if (city.equals("keldran")) dye = role.equals("guard") ? 4 : HILLS[r.nextInt(HILLS.length)]; else if (city.equals("harth")) dye = role.equals("guard") ? 1 : WOOD[r.nextInt(WOOD.length)]; else if (city.equals("serevan")) dye = role.equals("guard") ? 12 : SNOW[r.nextInt(SNOW.length)];
        var look = Look.roll(r, suit, dye, elf, child, !child && r.nextInt(6) == 0);
        if (suit.equals("ballgown") || suit.equals("gown")) look = new Look(look.skin(), new int[] {2, 3, 5}[r.nextInt(3)], look.colour(), look.eyes(), 0, look.suit(), look.dye(), look.ears(), 0);
        if (Cast.member(slot) instanceof Cast.House h) look = new Look(look.skin(), look.hair(), look.colour(), look.eyes(), look.beard(), look.suit(), look.dye(), look.ears(), Cast.badge(h.id()));
        if (role.equals("trainer")) look = new Look(3, 4, 6, 3, 2, look.suit(), 1, false, 0);   // Garran, grey and weathered
        double size = child ? .55 + r.nextInt(12) / 100.0 : (people.equals("halfling") ? .72 : elf ? 1.04 : .95) + r.nextInt(7) / 100.0;
        String other = family.isEmpty() || family.startsWith("old_") ? kin[1] : kin[seat == 0 ? 1 : 0];
        c.become(new Persona(after > 0 ? slot + "~" + after : slot, full, temper, role, other, false), look, size, !Citizen.ROAMS.contains(role) || role.equals("storyteller"));
        // One in four was born with something rare to look at. Children can get it from them.
        c.genes(r.nextInt(4) == 0 ? eternia.look.Gene.roll(r) : 0);
        Being.city(c, people);
    }
    /** Slate blue, faded green, cream and russet: what Ordel's dyers have. */
    private static final int[] RIVER = {1, 2, 6, 8, 9, 10, 12, 0, 1, 12};
    /** Ordel dresses for rain: every second coat is oilcloth, and nobody wears a uniform but the watch. */
    private static String river(String role, String usual, RandomSource r) {
        return switch (role) {
            case "guard" -> "riverwatch"; case "official" -> "sash"; case "wagoner", "porter", "weigher", "boatwright" -> "oilcoat"; case "miller", "cook", "dairymaid", "greengrocer" -> "aproned";
            case "seedkeeper" -> "farmer"; case "wheelwright", "mason" -> "smith"; case "teacher" -> "scholar"; case "resident", "gardener", "tailor" -> r.nextInt(2) == 0 ? "oilcoat" : usual; default -> usual;
        };
    }
    /** Indigo, sea green, salt white and one red cap. */
    private static final int[] SEA = {2, 13, 13, 6, 14, 9, 9, 15, 10, 7};
    /** Thessa wears stripes, short coats with brass buttons, and aprons with too many pockets. */
    private static String sea(String role, String usual, RandomSource r) {
        return switch (role) {
            case "guard" -> "signal"; case "sailor", "porter" -> r.nextInt(4) == 0 ? "sailor" : "deckhand"; case "official", "broker" -> "coat"; case "shipwright", "ropemaker", "sailmaker", "cooper", "cook" -> "aproned"; case "glassblower", "mason" -> "smith"; case "lightkeeper" -> "oilcoat";
            case "chandler" -> "merchant"; case "teacher" -> "scholar"; case "weigher" -> "deckhand"; case "resident" -> switch (r.nextInt(4)) { case 0 -> "deckhand"; case 1 -> "coat"; default -> usual; }; default -> usual;
        };
    }
    /** Rust, ochre, moss, soot and undyed wool: colours that hide the smoke. */
    private static final int[] HILLS = {0, 0, 4, 8, 8, 10, 1, 7, 9, 4};
    /** Keldran wears leather that sparks bounce off, everything with a patch, and the rescue watch a rope across the chest. */
    private static String hills(String role, String usual, RandomSource r) {
        return switch (role) {
            case "guard" -> "rescue"; case "smith", "founder", "collier", "nailer", "finisher", "grinder", "coppersmith" -> "forgecoat"; case "miner" -> r.nextInt(4) == 0 ? "patched" : "forgecoat"; case "apprentice" -> r.nextBoolean() ? "aproned" : "forgecoat";
            case "carpenter", "leatherworker", "cook", "miller" -> "aproned"; case "mason", "wheelwright" -> "smith"; case "teacher", "archivist", "assayer" -> "scholar"; case "wagoner", "porter", "weigher" -> r.nextBoolean() ? "oilcoat" : "coat";
            case "resident" -> switch (r.nextInt(4)) { case 0 -> "forgecoat"; case 1 -> "patched"; default -> usual; }; default -> usual;
        };
    }
    /** Fern, rust, ochre, cream and bark, and now and then a plum. */
    private static final int[] WOOD = {1, 1, 0, 0, 4, 9, 8, 7, 15, 3};
    /** Harth owns two coats each: one for the rain and one for the hearing. */
    private static String road(String role, String usual, RandomSource r) {
        return switch (role) {
            case "guard" -> "waykeeper"; case "wagoner", "courier", "merchant" -> "roadcoat"; case "porter" -> r.nextInt(3) == 0 ? "roadcoat" : "tunic"; case "official" -> "sash"; case "forester" -> "hunter"; case "beekeeper" -> "farmer"; case "farmer" -> r.nextInt(5) < 2 ? "farmer" : r.nextInt(2) == 0 ? "aproned" : "tunic";
            case "saddler", "joiner", "sawyer", "charburner", "wheelwright", "mason" -> "smith"; case "preserver", "cook", "lampmaker" -> "aproned"; case "teacher" -> "scholar"; case "weigher" -> "clerk";
            case "gardener" -> r.nextInt(3) == 0 ? "farmer" : "tunic"; case "resident", "tailor" -> r.nextInt(5) < 2 ? "roadcoat" : usual; default -> usual;
        };
    }
    /** Deep blue, burgundy, slate, undyed wool, and one yellow scarf that everybody borrows. */
    private static final int[] SNOW = {2, 2, 7, 7, 12, 10, 13, 9, 3, 4};
    /** Serevan wears wool, and more wool over it, with sheepskin at the cuffs; the Watch has the same coat in slate blue. */
    private static String pass(String role, String usual, RandomSource r) {
        return switch (role) {
            case "guard" -> "passwatch"; case "wagoner", "merchant", "toolwright" -> "roadcoat"; case "porter", "herder" -> r.nextInt(3) == 0 ? "patched" : "winterwool"; case "official" -> "sash"; case "farmer" -> r.nextInt(3) == 0 ? "farmer" : "winterwool"; case "gardener", "keeper", "elder", "child" -> "winterwool";
            case "cook", "lampmaker" -> "aproned"; case "mason", "wheelwright" -> "smith"; case "teacher" -> "scholar"; case "weigher" -> "clerk"; case "resident", "tailor" -> r.nextInt(5) < 3 ? "winterwool" : usual; default -> usual;
        };
    }
    /** Members of a house dress for its work, not in a uniform. */
    private static String trade(Cast.House h) {
        return h == null ? "clerk" : switch (h.id()) { case "bastion" -> "hunter"; case "lantern" -> "scholar"; case "mercy" -> "healer"; case "hearth" -> "aproned"; case "anvil" -> "smith"; case "arch" -> "tunic"; case "horizon" -> "coat"; default -> "clerk"; };
    }
}
