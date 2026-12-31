package eternia.folk;

import java.util.List;
import net.minecraft.util.RandomSource;

/** Makes people up: a name, a temper, a body and clothes that fit what they do. The same place in the same world always gives the same person. */
public final class Folks {
    private Folks() {}

    public static String principalName(String slot) { return Lines.text(Lines.at("principals", slot), "name"); }
    public static String principalHouse(String slot) { return Lines.text(Lines.at("principals", slot), "house"); }
    private static Look principalLook(com.google.gson.JsonObject p) {
        var a = p.getAsJsonArray("look");
        return new Look(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(),
            a.get(4).getAsInt(), Look.suit(a.get(5).getAsString()), a.get(6).getAsInt(), a.get(7).getAsBoolean());
    }
    private static boolean reserved(String full, String slot) {
        var all = Lines.at("principals");
        return all.entrySet().stream().anyMatch(e -> !e.getKey().equals(slot) && Lines.text(e.getValue().getAsJsonObject(), "name").equals(full));
    }
    /** Refresh a principal saved before the named cast arrived, or a legacy hereditary manor slot.
     * No new entity, no new friendship key; no effect on ordinary residents. */
    public static boolean reconcile(Citizen c, long seed, String slot, String role, String name, String family, int seat) {
        var p = Lines.at("principals", slot);
        boolean change = !c.who().role().equals(role) || (p != null && (!c.who().name().equals(principalName(slot)) || c.look() != principalLook(p).pack())) || reserved(c.who().name(), slot);
        if (change) dress(c, seed, slot, role, name, family, seat);
        return change;
    }
    public static void dress(Citizen c, long seed, String slot, String role, String name, String family, int seat) {
        var authored = Lines.at("principals", slot);
        if (authored != null) {
            c.become(new Persona(slot, principalName(slot), Lines.text(authored, "temper"), role, "", false),
                principalLook(authored), authored.get("size").getAsDouble(), true);
            return;
        }
        var r = RandomSource.create(seed ^ slot.hashCode() * 0x9E3779B97F4A7C15L);
        var home = RandomSource.create(seed ^ (family.isEmpty() ? slot : family).hashCode() * 0xC2B2AE3D27D4EB4FL);
        r.nextInt(); home.nextInt();
        // A family shares its people and its name.
        int kind = home.nextInt(100);
        String people = kind < 12 ? "elf" : kind < 24 ? "halfling" : "human";
        boolean child = role.equals("child"), noble = role.equals("noble") || family.startsWith("house"), elf = people.equals("elf"), guard = role.endsWith("guard") || role.equals("captain");
        if (guard && people.equals("halfling")) people = "human";
        String last = noble ? "of House " + Lines.strings(Lines.at("names"), "house").get(Math.floorMod(number(family), 8)) : Lines.pick(Lines.strings(Lines.at("names"), "family"), home);
        var kin = new String[] {Persona.name(home, people), Persona.name(home, people), Persona.name(home, people)};
        for (int i = 0; i < 9 && (kin[1].equals(kin[0]) || kin[2].equals(kin[0]) || kin[2].equals(kin[1])); i++) { kin[1] = Persona.name(home, people); kin[2] = Persona.name(home, people); }
        String first = family.isEmpty() ? Persona.name(r, people) : kin[Math.clamp(seat, 0, 2)];
        String full = name.isEmpty() ? first + " " + last : name.contains(" ") ? name : name + " " + last;
        // A procedural person never accidentally shares a principal's complete name.
        if (reserved(full, slot)) full = first + " of Hearthward";
        String temper = switch (role) { case "trainer", "captain" -> "brave"; case "seneschal" -> "proud"; case "ragged" -> "dreamy"; case "banker" -> "greedy"; case "healer" -> "cheerful"; default -> Lines.TEMPERS.get(r.nextInt(Lines.TEMPERS.size())); };
        if (role.equals("noble") && r.nextInt(3) == 0) temper = "proud";
        String suit = switch (role) {
            case "ragged" -> "patched"; case "child" -> noble ? r.nextBoolean() ? "ballgown" : "doublet" : r.nextBoolean() ? "tunic" : "gown";
            case "guard" -> "guard"; case "royalguard" -> "royalguard"; case "captain" -> "royalguard"; case "house_member" -> "clerk"; case "noble" -> r.nextBoolean() ? "doublet" : "ballgown"; case "seneschal" -> "regal";
            case "courtmage", "archivist", "bookseller", "mapmaker" -> "scholar"; case "registrar", "banker", "jeweller" -> "clerk"; case "keeper", "trainer" -> "hunter"; case "smith", "armourer", "potter" -> "smith";
            case "innkeeper", "baker", "butcher", "greengrocer", "teaseller" -> "aproned"; case "healer", "apothecary" -> "healer"; case "farmer", "gardener" -> "farmer"; case "sailor", "fishmonger" -> "sailor";
            case "merchant", "tailor", "toymaker", "lampmaker" -> "merchant"; case "storyteller" -> "doublet"; case "florist" -> "gown"; default -> r.nextInt(5) < 2 ? "gown" : "tunic"; };
        // The city's guards wear its terracotta, the palace's its blue.
        int dye = role.equals("guard") ? 0 : role.equals("royalguard") ? 2 : role.equals("captain") ? 7 : role.equals("seneschal") ? 5 : noble ? Math.floorMod(number(family) * 5, 9) : -1;
        var look = Look.roll(r, suit, dye, elf, child, !child && r.nextInt(6) == 0);
        if (suit.equals("ballgown") || suit.equals("gown")) look = new Look(look.skin(), new int[] {2, 3, 5}[r.nextInt(3)], look.colour(), look.eyes(), 0, look.suit(), look.dye(), look.ears());
        if (role.equals("trainer")) look = new Look(3, 4, 6, 3, 2, look.suit(), 1, false);   // Garran, grey and weathered
        double size = child ? .55 + r.nextInt(12) / 100.0 : (people.equals("halfling") ? .72 : elf ? 1.04 : .95) + r.nextInt(7) / 100.0;
        String other = family.isEmpty() || family.startsWith("old_") ? kin[1] : kin[seat == 0 ? 1 : 0];
        c.become(new Persona(slot, full, temper, role, other, false), look, size, !Citizen.ROAMS.contains(role) || role.equals("storyteller"));
    }
    private static int number(String s) { int n = 0; for (char ch : s.toCharArray()) if (Character.isDigit(ch)) n = n * 10 + ch - '0'; return n; }
}
